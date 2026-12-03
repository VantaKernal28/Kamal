package com.music.bitchord.auth

import android.content.Context
import android.util.Base64
import android.util.Patterns
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@Serializable
data class KamalLocalAccount(
    val email: String,
    val displayName: String,
    val saltBase64: String,
    val passwordHashBase64: String,
    val createdAtMs: Long,
    val lastLoginAtMs: Long,
)

sealed interface KamalAuthResult {
    data class Success(val account: KamalLocalAccount) : KamalAuthResult
    data class Error(val message: String) : KamalAuthResult
}

/**
 * Local encrypted credential store for Kamal accounts using [EncryptedPrefs]
 * and salted PBKDF2-HMAC-SHA256 password hashing.
 */
object KamalLocalAuth {

    private const val PREF_NAME = "kamal_local_auth"
    private const val PLAIN_PREF_NAME = "kamal_local_auth_plain"
    private const val KEY_ACCOUNTS = "accounts_json"
    private const val KEY_ACTIVE_EMAIL = "active_email"
    private const val KEY_REMEMBER_SESSION = "remember_session"
    private const val PBKDF2_ITERATIONS = 10_000
    private const val HASH_BITS = 256

    private val json = Json { ignoreUnknownKeys = true }
    private val rng = SecureRandom()

    @Synchronized
    fun signUp(
        context: Context,
        displayName: String,
        rawEmail: String,
        password: String,
    ): KamalAuthResult {
        val name = displayName.trim()
        val email = normalizeEmail(rawEmail)
        if (name.isEmpty()) return KamalAuthResult.Error("Please enter your name.")
        if (!isValidEmail(email)) return KamalAuthResult.Error("Please enter a valid email address.")
        if (password.length < 6) return KamalAuthResult.Error("Password must be at least 6 characters.")

        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        val accounts = loadAccounts(prefs).toMutableMap()
        if (accounts.containsKey(email)) {
            return KamalAuthResult.Error("An account with this email already exists. Log in instead.")
        }

        val salt = ByteArray(16).also(rng::nextBytes)
        val hash = hashPassword(password, salt)
        val now = System.currentTimeMillis()
        val account = KamalLocalAccount(
            email = email,
            displayName = name,
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            passwordHashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            createdAtMs = now,
            lastLoginAtMs = now,
        )
        accounts[email] = account
        saveAccounts(prefs, accounts)
        prefs.edit()
            .putString(KEY_ACTIVE_EMAIL, email)
            .putBoolean(KEY_REMEMBER_SESSION, true)
            .apply()
        return KamalAuthResult.Success(account)
    }

    @Synchronized
    fun logIn(
        context: Context,
        rawEmail: String,
        password: String,
        rememberMe: Boolean,
    ): KamalAuthResult {
        val email = normalizeEmail(rawEmail)
        if (!isValidEmail(email)) return KamalAuthResult.Error("Please enter a valid email address.")
        if (password.isEmpty()) return KamalAuthResult.Error("Please enter your password.")

        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        val accounts = loadAccounts(prefs).toMutableMap()
        val existing = accounts[email]
            ?: return KamalAuthResult.Error("No Kamal account found for $email.")

        val salt = Base64.decode(existing.saltBase64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(existing.passwordHashBase64, Base64.NO_WRAP)
        val actualHash = hashPassword(password, salt)
        if (!MessageDigest.isEqual(expectedHash, actualHash)) {
            return KamalAuthResult.Error("Incorrect password. Please try again.")
        }

        val updated = existing.copy(lastLoginAtMs = System.currentTimeMillis())
        accounts[email] = updated
        saveAccounts(prefs, accounts)
        prefs.edit()
            .putString(KEY_ACTIVE_EMAIL, email)
            .putBoolean(KEY_REMEMBER_SESSION, rememberMe)
            .apply()
        return KamalAuthResult.Success(updated)
    }

    @Synchronized
    fun resetPassword(
        context: Context,
        rawEmail: String,
        newPassword: String,
    ): KamalAuthResult {
        val email = normalizeEmail(rawEmail)
        if (!isValidEmail(email)) return KamalAuthResult.Error("Please enter a valid email address.")
        if (newPassword.length < 6) return KamalAuthResult.Error("New password must be at least 6 characters.")

        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        val accounts = loadAccounts(prefs).toMutableMap()
        val existing = accounts[email]
            ?: return KamalAuthResult.Error("No Kamal account found for $email.")

        val salt = ByteArray(16).also(rng::nextBytes)
        val hash = hashPassword(newPassword, salt)
        val updated = existing.copy(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            passwordHashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
        )
        accounts[email] = updated
        saveAccounts(prefs, accounts)
        return KamalAuthResult.Success(updated)
    }

    fun activeAccount(context: Context): KamalLocalAccount? {
        val prefs = EncryptedPrefs.open(context, PREF_NAME, PLAIN_PREF_NAME)
        val email = prefs.getString(KEY_ACTIVE_EMAIL, null) ?: return null
        return loadAccounts(prefs)[email]
    }

    private fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    private fun isValidEmail(email: String): Boolean =
        email.isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email).matches()

    private fun loadAccounts(prefs: android.content.SharedPreferences): Map<String, KamalLocalAccount> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, KamalLocalAccount>>(raw) }
            .getOrDefault(emptyMap())
    }

    private fun saveAccounts(
        prefs: android.content.SharedPreferences,
        accounts: Map<String, KamalLocalAccount>,
    ) {
        prefs.edit().putString(KEY_ACCOUNTS, json.encodeToString(accounts)).apply()
    }

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
