package com.dhammaaudiopro.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.dhammaaudiopro.data.model.AdminSession
import com.dhammaaudiopro.data.remote.DhammaWebsiteApi
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores only short-lived server-issued Admin Bearer session metadata.
 * Passwords are NEVER persisted on device. The Bearer token is AES-GCM encrypted
 * via AndroidKeyStore when hardware/keystore is available and kept in memory only
 * if KeyStore is unavailable (e.g., headless Robolectric JVM tests).
 */
class AdminSessionStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    @Volatile
    private var memoryToken: String? = null

    fun saveSession(token: String, session: AdminSession) {
        memoryToken = token
        val editor = prefs.edit()
            .putString(KEY_EMAIL, session.email)
            .putString(KEY_ROLE, session.role)
            .putLong(KEY_EXPIRES_AT, session.expiresAtEpochMs)
            .putString(KEY_BASE_URL, session.serverBaseUrl.ifBlank { DhammaWebsiteApi.BASE_URL })

        val encrypted = encryptTokenWithKeystore(token)
        if (encrypted != null) {
            editor.putString(KEY_ENC_TOKEN, encrypted)
        } else {
            editor.remove(KEY_ENC_TOKEN)
        }
        editor.apply()
    }

    fun getToken(): String? {
        memoryToken?.takeIf { it.isNotBlank() }?.let { return it }
        val enc = prefs.getString(KEY_ENC_TOKEN, null) ?: return null
        val decrypted = decryptTokenWithKeystore(enc)
        if (decrypted.isNullOrBlank()) {
            clearSession(keepServerUrl = true)
            return null
        }
        if (System.currentTimeMillis() > getExpiresAt() && getExpiresAt() > 0L) {
            clearSession(keepServerUrl = true)
            return null
        }
        memoryToken = decrypted
        return decrypted
    }

    fun getSavedSessionMetadata(): AdminSession? {
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf { it.isNotBlank() } ?: return null
        val token = getToken() ?: return null
        if (token.isBlank()) return null
        val expires = getExpiresAt()
        if (expires > 0L && System.currentTimeMillis() > expires) {
            clearSession(keepServerUrl = true)
            return null
        }
        return AdminSession(
            email = email,
            role = prefs.getString(KEY_ROLE, "ADMIN").orEmpty().ifBlank { "ADMIN" },
            expiresAtEpochMs = expires,
            serverBaseUrl = getServerBaseUrl()
        )
    }

    fun getExpiresAt(): Long = prefs.getLong(KEY_EXPIRES_AT, 0L)

    fun getServerBaseUrl(): String =
        prefs.getString(KEY_BASE_URL, DhammaWebsiteApi.BASE_URL)
            ?.trim()
            ?.trimEnd('/')
            ?.ifBlank { DhammaWebsiteApi.BASE_URL }
            ?: DhammaWebsiteApi.BASE_URL

    fun saveServerBaseUrl(url: String) {
        val clean = url.trim().trimEnd('/').ifBlank { DhammaWebsiteApi.BASE_URL }
        prefs.edit().putString(KEY_BASE_URL, clean).apply()
    }

    fun clearSession(keepServerUrl: Boolean = true) {
        memoryToken = null
        val savedUrl = if (keepServerUrl) getServerBaseUrl() else DhammaWebsiteApi.BASE_URL
        prefs.edit()
            .remove(KEY_ENC_TOKEN)
            .remove(KEY_EMAIL)
            .remove(KEY_ROLE)
            .remove(KEY_EXPIRES_AT)
            .apply()
        if (keepServerUrl) {
            saveServerBaseUrl(savedUrl)
        } else {
            prefs.edit().remove(KEY_BASE_URL).apply()
        }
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
        private const val KEY_ALIAS = "dhamma_admin_session_aes_key"
        private const val AES_GCM_TRANSFORM = "AES/GCM/NoPadding"
        private const val KEY_ENC_TOKEN = "enc_token"
        private const val KEY_EMAIL = "admin_email"
        private const val KEY_ROLE = "admin_role"
        private const val KEY_EXPIRES_AT = "expires_at"
        private const val KEY_BASE_URL = "server_base_url"
    }
}
