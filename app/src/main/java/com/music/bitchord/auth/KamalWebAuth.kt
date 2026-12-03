package com.music.bitchord.auth

import android.content.Context
import android.util.Patterns
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.DebugLog
import com.music.bitchord.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class KamalWebUser(
    val email: String,
    val displayName: String,
    val sessionToken: String = "",
    val createdAtMs: Long = 0L,
    val lastLoginAtMs: Long = 0L,
)

sealed interface KamalWebAuthResult {
    data class Success(val user: KamalWebUser) : KamalWebAuthResult
    data class Error(val message: String) : KamalWebAuthResult
}

sealed interface KamalWebResetResult {
    data class Success(val message: String, val user: KamalWebUser? = null) : KamalWebResetResult
    data class Error(val message: String) : KamalWebResetResult
}

/**
 * Web-backed account authentication client for Kamal.
 *
 * Sign up, log in, session verification, and emailed 6-digit password reset codes
 * all execute over HTTPS against Kamal's web service ([BuildConfig.KAMAL_EMAIL_WEBHOOK_URL]),
 * persisting the active verified session locally via [EncryptedPrefs].
 */
object KamalWebAuth {

    private const val TAG = "KamalWebAuth"
    private const val PREF_NAME = "kamal_web_auth"
    private const val PLAIN_PREF_NAME = "kamal_web_auth_plain"
    private const val KEY_ACTIVE_USER = "active_web_user_json"
    private const val KEY_REMEMBER_SESSION = "remember_web_session"
    private const val KEY_CUSTOM_BASE_URL = "custom_web_base_url"

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    private data class AuthRequest(
        val action: String,
        val token: String = "",
        val name: String = "",
        val email: String = "",
        val password: String = "",
        val sessionToken: String = "",
        val code: String = "",
        val newPassword: String = "",
    )

    @Serializable
    private data class AuthResponse(
        val ok: Boolean = false,
        val error: String? = null,
        val message: String? = null,
        val user: KamalWebUser? = null,
    )

    fun baseUrl(context: Context? = null): String {
        val custom = context?.let {
            EncryptedPrefs.open(it, PREF_NAME, PLAIN_PREF_NAME)
                .getString(KEY_CUSTOM_BASE_URL, null)
                ?.trim()
                ?.takeIf(String::isNotEmpty)
        }
        return custom ?: BuildConfig.KAMAL_EMAIL_WEBHOOK_URL.trim()
    }

    fun webLoginPortalUrl(context: Context): String {
        val base = baseUrl(context)
        if (base.isEmpty()) return ""
        val sep = if ('?' in base) '&' else '?'
        return "${base}${sep}action=login&redirect=kamal://auth"
    }

    fun studioUrl(context: Context): String {
        val base = baseUrl(context)
        if (base.isEmpty()) return ""
        val sep = if ('?' in base) '&' else '?'
        return "${base}${sep}action=studio"
    }

    fun activeUser(context: Context): KamalWebUser? {
        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        val raw = prefs.getString(KEY_ACTIVE_USER, null) ?: return null
        return runCatching { json.decodeFromString<KamalWebUser>(raw) }.getOrNull()
    }

    fun saveSession(context: Context, user: KamalWebUser, rememberMe: Boolean = true) {
        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        prefs.edit()
            .putString(KEY_ACTIVE_USER, json.encodeToString(user))
            .putBoolean(KEY_REMEMBER_SESSION, rememberMe)
            .apply()
    }

    fun signOut(context: Context) {
        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        prefs.edit()
            .remove(KEY_ACTIVE_USER)
            .putBoolean(KEY_REMEMBER_SESSION, false)
            .apply()
    }

    suspend fun signUp(
        context: Context,
        displayName: String,
        rawEmail: String,
        password: String,
    ): KamalWebAuthResult {
        val name = displayName.trim()
        val email = rawEmail.trim().lowercase()
        if (name.isEmpty()) return KamalWebAuthResult.Error("Please enter your name.")
        if (!isValidEmail(email)) return KamalWebAuthResult.Error("Please enter a valid email address.")
        if (password.length < 6) return KamalWebAuthResult.Error("Password must be at least 6 characters.")

        val resp = postAuth(
            context = context,
            request = AuthRequest(
                action = "signup",
                token = BuildConfig.KAMAL_MAIL_TOKEN.trim(),
                name = name,
                email = email,
                password = password,
            ),
        )
        if (!resp.ok) {
            return KamalWebAuthResult.Error(resp.error ?: "Could not create account on Kamal web.")
        }
        val user = resp.user
            ?: return KamalWebAuthResult.Error("Web auth endpoint returned an incomplete response. Please update the Apps Script deployment.")
        saveSession(context, user, rememberMe = true)
        return KamalWebAuthResult.Success(user)
    }

    suspend fun logIn(
        context: Context,
        rawEmail: String,
        password: String,
        rememberMe: Boolean,
    ): KamalWebAuthResult {
        val email = rawEmail.trim().lowercase()
        if (!isValidEmail(email)) return KamalWebAuthResult.Error("Please enter a valid email address.")
        if (password.isEmpty()) return KamalWebAuthResult.Error("Please enter your password.")

        val resp = postAuth(
            context = context,
            request = AuthRequest(
                action = "login",
                token = BuildConfig.KAMAL_MAIL_TOKEN.trim(),
                email = email,
                password = password,
            ),
        )
        if (!resp.ok) {
            return KamalWebAuthResult.Error(resp.error ?: "Unable to log in with Kamal web.")
        }
        val user = resp.user
            ?: return KamalWebAuthResult.Error("Web auth endpoint returned an incomplete response. Please update the Apps Script deployment.")
        saveSession(context, user, rememberMe = rememberMe)
        return KamalWebAuthResult.Success(user)
    }

    suspend fun requestPasswordReset(
        context: Context,
        rawEmail: String,
    ): KamalWebResetResult {
        val email = rawEmail.trim().lowercase()
        if (!isValidEmail(email)) return KamalWebResetResult.Error("Please enter a valid email address.")

        val resp = postAuth(
            context = context,
            request = AuthRequest(
                action = "reset_request",
                token = BuildConfig.KAMAL_MAIL_TOKEN.trim(),
                email = email,
            ),
        )
        return if (resp.ok) {
            KamalWebResetResult.Success(resp.message ?: "Verification code sent to $email.")
        } else {
            KamalWebResetResult.Error(resp.error ?: "Could not send password reset code.")
        }
    }

    suspend fun confirmPasswordReset(
        context: Context,
        rawEmail: String,
        code: String,
        newPassword: String,
    ): KamalWebResetResult {
        val email = rawEmail.trim().lowercase()
        val cleanCode = code.trim()
        if (!isValidEmail(email)) return KamalWebResetResult.Error("Please enter a valid email address.")
        if (cleanCode.length < 4) return KamalWebResetResult.Error("Enter the 6-digit code sent to your email.")
        if (newPassword.length < 6) return KamalWebResetResult.Error("New password must be at least 6 characters.")

        val resp = postAuth(
            context = context,
            request = AuthRequest(
                action = "reset_confirm",
                token = BuildConfig.KAMAL_MAIL_TOKEN.trim(),
                email = email,
                code = cleanCode,
                newPassword = newPassword,
            ),
        )
        if (!resp.ok) {
            return KamalWebResetResult.Error(resp.error ?: "Password reset failed.")
        }
        resp.user?.let { saveSession(context, it, rememberMe = true) }
        return KamalWebResetResult.Success(
            message = resp.message ?: "Password updated.",
            user = resp.user,
        )
    }

    suspend fun verifyActiveSession(context: Context): KamalWebUser? {
        val current = activeUser(context) ?: return null
        if (current.sessionToken.isBlank()) return current

        val resp = postAuth(
            context = context,
            request = AuthRequest(
                action = "session_check",
                token = BuildConfig.KAMAL_MAIL_TOKEN.trim(),
                email = current.email,
                sessionToken = current.sessionToken,
            ),
        )
        if (resp.ok && resp.user != null) {
            saveSession(context, resp.user, rememberMe = true)
            return resp.user
        }
        return current
    }

    private suspend fun postAuth(
        context: Context,
        request: AuthRequest,
    ): AuthResponse = withContext(Dispatchers.IO) {
        val endpoint = baseUrl(context)
        if (endpoint.isEmpty()) {
            return@withContext AuthResponse(ok = false, error = "Kamal web endpoint URL is not configured.")
        }

        val mailToken = BuildConfig.KAMAL_MAIL_TOKEN.trim()
        val payload = json.encodeToString(request).toRequestBody(JSON_MEDIA)
        val req = Request.Builder()
            .url(endpoint)
            .apply {
                if (mailToken.isNotEmpty()) header("X-Kamal-Mail-Token", mailToken)
            }
            .post(payload)
            .build()

        runCatching {
            Http.transportClient.newCall(req).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@runCatching AuthResponse(
                        ok = false,
                        error = "Server error HTTP ${resp.code}. Please try again.",
                    )
                }
                if (rawBody.trimStart().startsWith("<")) {
                    return@runCatching AuthResponse(
                        ok = false,
                        error = "Web auth service needs the latest script deployment.",
                    )
                }
                json.decodeFromString<AuthResponse>(rawBody)
            }
        }.getOrElse { err ->
            DebugLog.w(TAG, "Web auth call failed for ${request.action}", err)
            AuthResponse(
                ok = false,
                error = "Could not reach Kamal web server. Check your internet connection.",
            )
        }
    }

    private fun isValidEmail(email: String): Boolean =
        email.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()
}
