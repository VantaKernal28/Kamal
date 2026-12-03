package com.music.bitchord.auth

import com.music.bitchord.BuildConfig
import com.music.bitchord.data.DebugLog
import com.music.bitchord.data.Http
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Dispatches branded Welcome / Welcome Back HTML emails with Kamal's full dark-lavender UI,
 * logo, Kamal Email (`kamalmusic.support@gmail.com`), under-development & anti-tampering
 * disclaimers, and support contact info.
 */
object KamalWelcomeMailer {

    private const val TAG = "KamalMailer"
    private const val SUPPORT_EMAIL = "kamalmusic.support@gmail.com"
    private const val LOGO_URL = "https://raw.githubusercontent.com/VantaKernal28/Kamal/main/Logo.png"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val json = Json { encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Serializable
    private data class WebhookPayload(
        val to: String,
        val name: String,
        val event: String,
        val subject: String,
        val html: String,
        val token: String = "",
    )

    @Serializable
    private data class ResendPayload(
        val from: String,
        val to: List<String>,
        val subject: String,
        val html: String,
    )

    fun sendWelcomeOnSignUp(email: String, displayName: String) {
        sendAsync(
            email = email,
            displayName = displayName,
            event = "signup",
            subject = "Welcome to Kamal",
            isSignUp = true,
        )
    }

    fun sendWelcomeBackOnLogin(email: String, displayName: String) {
        sendAsync(
            email = email,
            displayName = displayName,
            event = "login",
            subject = "Welcome back to Kamal",
            isSignUp = false,
        )
    }

    private fun sendAsync(
        email: String,
        displayName: String,
        event: String,
        subject: String,
        isSignUp: Boolean,
    ) {
        val html = buildEmailHtml(
            recipientEmail = email,
            displayName = displayName.ifBlank { "Listener" },
            isSignUp = isSignUp,
        )
        val webhook = BuildConfig.KAMAL_EMAIL_WEBHOOK_URL.trim()
        val mailToken = BuildConfig.KAMAL_MAIL_TOKEN.trim()
        val resendKey = BuildConfig.RESEND_API_KEY.trim()

        if (webhook.isEmpty() && resendKey.isEmpty()) {
            DebugLog.d(
                TAG,
                "Email dispatch skipped for $event ($email): configure KAMAL_EMAIL_WEBHOOK_URL or RESEND_API_KEY.",
            )
            return
        }

        scope.launch {
            runCatching {
                val request = if (webhook.isNotEmpty()) {
                    val body = json.encodeToString(
                        WebhookPayload(
                            to = email,
                            name = displayName,
                            event = event,
                            subject = subject,
                            html = html,
                            token = mailToken,
                        ),
                    ).toRequestBody(JSON_MEDIA)
                    Request.Builder()
                        .url(webhook)
                        .apply {
                            if (mailToken.isNotEmpty()) {
                                header("X-Kamal-Mail-Token", mailToken)
                            }
                        }
                        .post(body)
                        .build()
                } else {
                    val body = json.encodeToString(
                        ResendPayload(
                            from = BuildConfig.RESEND_FROM_EMAIL.ifBlank { "Kamal <onboarding@resend.dev>" },
                            to = listOf(email),
                            subject = subject,
                            html = html,
                        ),
                    ).toRequestBody(JSON_MEDIA)
                    Request.Builder()
                        .url("https://api.resend.com/emails")
                        .header("Authorization", "Bearer $resendKey")
                        .post(body)
                        .build()
                }

                Http.transportClient.newCall(request).execute().use { resp ->
                    val ok = resp.isSuccessful || (webhook.isNotEmpty() && resp.code in 301..303)
                    if (!ok) {
                        DebugLog.w(TAG, "Welcome mail HTTP ${resp.code} for $email")
                    } else {
                        DebugLog.d(TAG, "Dispatched '$subject' email to $email")
                    }
                }
            }.onFailure { err ->
                DebugLog.w(TAG, "Failed to dispatch '$subject' email to $email", err)
            }
        }
    }

    private fun escapeHtml(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    fun buildEmailHtml(
        recipientEmail: String,
        displayName: String,
        isSignUp: Boolean,
    ): String {
        val safeName = escapeHtml(displayName)
        val safeEmail = escapeHtml(recipientEmail)
        val badge = if (isSignUp) "NEW ACCOUNT CREATED" else "NEW SIGN-IN"
        val heading = if (isSignUp) "Welcome to Kamal, $safeName" else "Welcome back to Kamal, $safeName"
        val lead = if (isSignUp) {
            "Your Kamal profile is ready. Step into an ad-free, lavender-crafted YouTube Music and Spotify listening experience."
        } else {
            "We noticed a fresh sign-in to your Kamal account. Your sessions and preferences are ready where you left them."
        }
        return """
            <!doctype html>
            <html lang="en">
            <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
            <body style="margin:0;padding:36px 16px;background-color:#090612;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#F5F3FF;">
              <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:540px;margin:0 auto;background-color:#120D22;border:1px solid #322656;border-radius:24px;overflow:hidden;">
                <tr>
                  <td style="padding:36px 32px 24px;text-align:center;background:radial-gradient(circle at 50% 20%,#2D1B59 0%,#120D22 75%);border-bottom:1px solid #261D42;">
                    <img src="$LOGO_URL" alt="Kamal" width="168" style="display:block;margin:0 auto 14px;max-width:168px;height:auto;" />
                    <span style="display:inline-block;padding:5px 14px;border-radius:999px;background-color:#221840;border:1px solid #4A3880;font-size:10.5px;font-weight:700;letter-spacing:1.6px;color:#C4B5FD;">$badge</span>
                  </td>
                </tr>
                <tr>
                  <td style="padding:30px 32px 24px;">
                    <h1 style="margin:0 0 12px;font-size:24px;line-height:1.3;font-weight:700;color:#FFFFFF;">$heading</h1>
                    <p style="margin:0 0 22px;font-size:15px;line-height:1.65;color:#C8C0DF;">$lead</p>

                    <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="margin-bottom:22px;background-color:#19122E;border:1px solid #2E234E;border-radius:16px;">
                      <tr>
                        <td style="padding:16px 18px;font-size:13px;line-height:1.7;color:#B5ACCF;">
                          <div><strong style="color:#EDE9FE;">Account Email:</strong> <span style="color:#FFFFFF;">$safeEmail</span></div>
                          <div><strong style="color:#EDE9FE;">Kamal Support Email:</strong> <a href="mailto:$SUPPORT_EMAIL" style="color:#C4B5FD;text-decoration:none;">$SUPPORT_EMAIL</a></div>
                        </td>
                      </tr>
                    </table>

                    <div style="padding:15px 18px;border-radius:14px;background-color:#1A1330;border:1px solid #3A2C63;font-size:12.5px;line-height:1.6;color:#B5ACCF;">
                      <div style="font-size:11px;font-weight:700;letter-spacing:1.3px;text-transform:uppercase;color:#C4B5FD;margin-bottom:6px;">Developer Notice &amp; Restrictions</div>
                      Kamal is currently under active development. Any attempt to reverse-engineer or modify this application to bypass upstream provider restrictions is strictly prohibited.
                    </div>
                  </td>
                </tr>
                <tr>
                  <td style="padding:20px 32px 28px;background-color:#0E0A1A;border-top:1px solid #261D42;font-size:12px;line-height:1.65;color:#8E84AA;">
                    <div>If this sign-in wasn&rsquo;t made by you, please secure your device and contact Kamal Support immediately at <a href="mailto:$SUPPORT_EMAIL" style="color:#C4B5FD;text-decoration:none;">$SUPPORT_EMAIL</a>.</div>
                    <div style="margin-top:10px;color:#6E648C;">&copy; Kamal &middot; Independent Third-Party Music Client &middot; Not affiliated with Google LLC, YouTube Music, or Spotify AB.</div>
                  </td>
                </tr>
              </table>
            </body>
            </html>
        """.trimIndent()
    }
}
