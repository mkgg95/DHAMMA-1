package com.dhammaaudiopro.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.dhammaaudiopro.data.model.AdminSession
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores short-lived local Admin session metadata and an AES-GCM encrypted session token
 * (encrypted via AndroidKeyStore when hardware/KeyStore is available, or held in-memory in
 * headless JVM unit tests). Passwords and recovery codes are NEVER stored here, and NO
 * website server base URL is referenced or defaulted.
 */
class AdminSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var memoryToken: String? = null

    fun saveSession(token: String, session: AdminSession) {
        memoryToken = token
        val editor = prefs.edit()
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_ROLE, session.role)
            .putLong(KEY_EXPIRES_AT, session.expiresAtEpochMs)
            .putInt(KEY_TIMEOUT_MINUTES, session.sessionTimeoutMinutes)

        if (session.optionalSyncEndpointUrl.isNotBlank()) {
            editor.putString(KEY_OPTIONAL_SYNC_URL, session.optionalSyncEndpointUrl.trim().trimEnd('/'))
        } else {
            editor.remove(KEY_OPTIONAL_SYNC_URL)
        }

        val encrypted = encryptTokenWithKeystore(token)
        if (encrypted != null) {
            editor.putString(KEY_ENC_TOKEN, encrypted)
        } else {
            editor.remove(KEY_ENC_TOKEN)
        }
        editor.apply()
    }

    fun getToken(nowEpochMs: Long = System.currentTimeMillis()): String? {
        val expires = getExpiresAt()
        if (expires > 0L && nowEpochMs > expires) {
            clearSession(keepSyncUrl = true)
            return null
        }
        memoryToken?.takeIf { it.isNotBlank() }?.let { return it }
        val enc = prefs.getString(KEY_ENC_TOKEN, null) ?: return null
        val decrypted = decryptTokenWithKeystore(enc)
        if (decrypted.isNullOrBlank()) {
            clearSession(keepSyncUrl = true)
            return null
        }
        memoryToken = decrypted
        return decrypted
    }

    fun getSavedSessionMetadata(nowEpochMs: Long = System.currentTimeMillis()): AdminSession? {
        val username = prefs.getString(KEY_USERNAME, null)?.takeIf { it.isNotBlank() } ?: return null
        val expires = getExpiresAt()
        if (expires > 0L && nowEpochMs > expires) {
            clearSession(keepSyncUrl = true)
            return null
        }
        val token = getToken(nowEpochMs) ?: return null
        if (token.isBlank()) return null
        return AdminSession(
            username = username,
            email = username,
            role = prefs.getString(KEY_ROLE, "ADMIN").orEmpty().ifBlank { "ADMIN" },
            expiresAtEpochMs = expires,
            sessionTimeoutMinutes = prefs.getInt(KEY_TIMEOUT_MINUTES, 30).coerceIn(5, 1440),
            optionalSyncEndpointUrl = getOptionalSyncEndpointUrl()
        )
    }

    fun getExpiresAt(): Long = prefs.getLong(KEY_EXPIRES_AT, 0L)

    fun getOptionalSyncEndpointUrl(): String =
        prefs.getString(KEY_OPTIONAL_SYNC_URL, "")
            ?.trim()
            ?.trimEnd('/')
            .orEmpty()

    fun saveOptionalSyncEndpointUrl(url: String) {
        val clean = url.trim().trimEnd('/')
        prefs.edit().apply {
            if (clean.isBlank()) remove(KEY_OPTIONAL_SYNC_URL)
            else putString(KEY_OPTIONAL_SYNC_URL, clean)
        }.apply()
    }

    fun clearSession(keepSyncUrl: Boolean = true) {
        memoryToken = null
        val syncUrl = if (keepSyncUrl) getOptionalSyncEndpointUrl() else ""
        prefs.edit()
            .remove(KEY_ENC_TOKEN)
            .remove(KEY_USERNAME)
            .remove(KEY_ROLE)
            .remove(KEY_EXPIRES_AT)
            .remove(KEY_TIMEOUT_MINUTES)
            .apply {
                if (keepSyncUrl && syncUrl.isNotBlank()) {
                    putString(KEY_OPTIONAL_SYNC_URL, syncUrl)
                } else {
                    remove(KEY_OPTIONAL_SYNC_URL)
                }
            }
            .apply()
    }

    fun clearAll() {
        memoryToken = null
        prefs.edit().clear().apply()
    }

    private fun getOrCreateAesKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return@runCatching existing

        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        kg.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        kg.generateKey()
    }.getOrNull()

    private fun encryptTokenWithKeystore(plain: String): String? = runCatching {
        val key = getOrCreateAesKey() ?: return null
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipherText, Base64.NO_WRAP)
        "$ivB64:$ctB64"
    }.getOrNull()

    private fun decryptTokenWithKeystore(packed: String): String? = runCatching {
        val parts = packed.split(':')
        if (parts.size != 2) return null
        val key = getOrCreateAesKey() ?: return null
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val ct = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrNull()

    companion object {
        private const val PREFS_NAME = "dhamma_admin_session_store"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "dhamma_admin_standalone_aes_key"
        private const val AES_GCM_TRANSFORM = "AES/GCM/NoPadding"
        private const val KEY_ENC_TOKEN = "enc_token"
        private const val KEY_USERNAME = "admin_username"
        private const val KEY_ROLE = "admin_role"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_TIMEOUT_MINUTES = "session_timeout_minutes"
        private const val KEY_OPTIONAL_SYNC_URL = "optional_sync_endpoint_url"
    }
}
