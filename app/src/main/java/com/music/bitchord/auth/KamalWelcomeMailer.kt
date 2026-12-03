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
 * Dispatches branded Welcome / Welcome Back HTML emails with Kamal's wordmark,
 * under-development & anti-tampering disclaimers, and support contact info.
 *
 * Free open-source delivery targets supported out of the box:
 * 1. [BuildConfig.KAMAL_EMAIL_WEBHOOK_URL] -> Kamal's Go SMTP backend (`/api/welcome-email`
 *    in `backend/mailer`, e.g. Gmail SMTP App Password or Brevo free SMTP on Render) OR
 *    the free Google Apps Script Gmail relay (`backend/tools/apps_script_mailer.gs`).
 * 2. [BuildConfig.RESEND_API_KEY] -> optional Resend REST fallback.
 */
object KamalWelcomeMailer {

    private const val TAG = "KamalMailer"
    private const val SUPPORT_EMAIL = "miragemaverick28@gmail.com"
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
                "Email dispatch skipped for $event ($email): configure KAMAL_EMAIL_WEBHOOK_URL " +
                    "(Go SMTP backend or Google Apps Script) or RESEND_API_KEY.",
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

                // Disable automatic POST->GET redirect following for Google Apps Script 302s;
                // Apps Script executes doPost(e) before returning 302 to googleusercontent.
                val client = Http.transportClient.newBuilder()
                    .followRedirects(false)
                    .build()

                client.newCall(request).execute().use { resp ->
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
        val heading = if (isSignUp) "Welcome to Kamal, $safeName" else "Welcome back to Kamal, $safeName"
        val lead = if (isSignUp) {
            "Your Kamal profile ($safeEmail) is now active. Thank you for joining an ad-free, lavender-crafted music listening experience."
        } else {
            "We noticed a new sign-in to your Kamal profile ($safeEmail). Jump right back into your rotation."
        }
        return """
            <!doctype html>
            <html lang="en">
            <head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"></head>
            <body style="margin:0;padding:32px 16px;background-color:#090612;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;color:#F5F3FF;">
              <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="max-width:520px;margin:0 auto;background-color:#130E24;border:1px solid #2E244D;border-radius:20px;overflow:hidden;">
                <tr>
                  <td style="padding:32px 28px 18px;text-align:center;background:linear-gradient(135deg,#1D1438 0%,#0E091B 100%);">
                    <div style="font-size:32px;font-weight:800;letter-spacing:-0.6px;color:#A78BFA;">Kamal</div>
                    <div style="margin-top:6px;font-size:11px;letter-spacing:1.8px;text-transform:uppercase;color:#9F96B8;">Audio Client</div>
                  </td>
                </tr>
                <tr>
                  <td style="padding:26px 28px;">
                    <h1 style="margin:0 0 12px;font-size:22px;line-height:1.3;color:#FFFFFF;">$heading</h1>
                    <p style="margin:0 0 18px;font-size:15px;line-height:1.6;color:#C9C1E0;">$lead</p>
                    <div style="padding:14px 16px;border-radius:12px;background-color:#1B1433;border:1px solid #35295B;font-size:13px;line-height:1.55;color:#B5ACCF;">
                      <strong style="color:#EDE9FE;">Notice &amp; Restrictions:</strong> Kamal is currently under active development. Any attempt to reverse-engineer or modify this application to bypass upstream provider restrictions is strictly prohibited.
                    </div>
                  </td>
                </tr>
                <tr>
                  <td style="padding:18px 28px 26px;border-top:1px solid #282040;font-size:12px;line-height:1.6;color:#8E84AA;">
                    <div>If this activity wasn&rsquo;t you, contact support immediately at <a href="mailto:$SUPPORT_EMAIL" style="color:#C4B5FD;text-decoration:none;">$SUPPORT_EMAIL</a>.</div>
                    <div style="margin-top:8px;">&copy; Kamal &middot; Independent Third-Party Music Client</div>
                  </td>
                </tr>
              </table>
            </body>
            </html>
        """.trimIndent()
    }
}
