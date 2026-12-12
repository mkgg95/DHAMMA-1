package com.dhammaaudiopro.data.local

import android.util.Base64
import com.dhammaaudiopro.data.model.AdminAccountSummary
import com.dhammaaudiopro.data.model.AdminSession
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class LocalAuthResult<out T> {
    data class Success<T>(val data: T) : LocalAuthResult<T>()
    data class Locked(val remainingSeconds: Long, val message: String) : LocalAuthResult<Nothing>()
    data class Error(val message: String) : LocalAuthResult<Nothing>()
}

/**
 * Offline-first Standalone Admin Authentication manager backed by local Room DB + PBKDF2-HMAC-SHA256.
 * - Zero hardcoded default passwords or recovery codes in source or APK.
 * - Enforces one-time primary admin setup when 0 admin accounts exist.
 * - Rate-limits consecutive failed login/recovery attempts with exponential lockout.
 * - Persists only salted PBKDF2 hashes in Room `admin_accounts` and encrypted short-lived token in `AdminSessionStore`.
 */
class LocalAdminAuthManager(
    private val db: DhammaDatabase,
    private val sessionStore: AdminSessionStore,
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val dao = db.adminAccountDao()
    private val rng = SecureRandom()

    suspend fun needsInitialSetup(): Boolean = withContext(Dispatchers.IO) {
        dao.countAccounts() == 0
    }

    suspend fun getAccountSummary(): AdminAccountSummary? = withContext(Dispatchers.IO) {
        val acc = dao.getPrimaryAccount() ?: return@withContext null
        AdminAccountSummary(
            username = acc.username,
            role = acc.role,
            sessionTimeoutMinutes = acc.sessionTimeoutMinutes,
            optionalSyncEndpointUrl = acc.optionalSyncEndpointUrl,
            createdAt = acc.createdAt,
            lastLoginAt = acc.lastLoginAt
        )
    }

    suspend fun createPrimaryAdmin(
        username: String,
        password: String,
        sessionTimeoutMinutes: Int = 30
    ): LocalAuthResult<Pair<AdminSession, String>> = withContext(Dispatchers.IO) {
        if (dao.countAccounts() > 0) {
            return@withContext LocalAuthResult.Error("Admin Account ရှိပြီးသား ဖြစ်ပါသည် — Login ဖြင့် ဝင်ရောက်ပါ")
        }
        val cleanUser = username.trim()
        if (cleanUser.length < 3 || cleanUser.length > 48) {
            return@withContext LocalAuthResult.Error("Admin Username သည် အနည်းဆုံး စာလုံး ၃ လုံး ရှိရပါမည်")
        }
        val passError = validatePasswordStrength(password)
        if (passError != null) {
            return@withContext LocalAuthResult.Error(passError)
        }

        val now = nowProvider()
        val timeout = sessionTimeoutMinutes.coerceIn(5, 1440)
        val recoveryCode = generateRecoveryCode()
        val passwordHash = hashSecret(password)
        val recoveryHash = hashSecret(normalizeRecoveryCode(recoveryCode))

        val entity = AdminAccountEntity(
            id = PRIMARY_ADMIN_ID,
            username = cleanUser,
            passwordHash = passwordHash,
            recoveryCodeHash = recoveryHash,
            role = "ADMIN",
            failedAttempts = 0,
            lockedUntilEpochMs = 0L,
            sessionTimeoutMinutes = timeout,
            optionalSyncEndpointUrl = sessionStore.getOptionalSyncEndpointUrl(),
            createdAt = now,
            updatedAt = now,
            lastLoginAt = now
        )
        dao.upsertAccount(entity)

        val session = issueLocalSession(entity, now)
        LocalAuthResult.Success(session to recoveryCode)
    }

    suspend fun login(
        username: String,
        password: String
    ): LocalAuthResult<AdminSession> = withContext(Dispatchers.IO) {
        val acc = dao.getPrimaryAccount()
            ?: return@withContext LocalAuthResult.Error("Admin Account မရှိသေးပါ — ပထမဆုံး Account သတ်မှတ်ပါ")

        val now = nowProvider()
        if (acc.lockedUntilEpochMs > now) {
            val remainingSec = ((acc.lockedUntilEpochMs - now) / 1000L).coerceAtLeast(1L)
            return@withContext LocalAuthResult.Locked(
                remainingSeconds = remainingSec,
                message = "မှားယွင်းမှု များပြားသဖြင့် ${remainingSec} စက္ကန့် စောင့်ဆိုင်းပါ"
            )
        }

        val cleanUser = username.trim()
        val userMatches = constantTimeEquals(
            cleanUser.lowercase().toByteArray(Charsets.UTF_8),
            acc.username.lowercase().toByteArray(Charsets.UTF_8)
        )
        val passMatches = verifySecret(password, acc.passwordHash)

        if (!userMatches || !passMatches) {
            val nextFailures = acc.failedAttempts + 1
            val lockUntil = computeLockoutExpiry(nextFailures, now)
            dao.updateRateLimit(acc.id, nextFailures, lockUntil, now)
            if (lockUntil > now) {
                val sec = ((lockUntil - now) / 1000L).coerceAtLeast(1L)
                return@withContext LocalAuthResult.Locked(
                    remainingSeconds = sec,
                    message = "စကားဝှက် မှားယွင်းမှု ${nextFailures} ကြိမ် ဖြစ်ပွားသဖြင့် ${sec} စက္ကန့် ခေတ္တပိတ်ထားပါသည်"
                )
            }
            return@withContext LocalAuthResult.Error(
                "Username သို့မဟုတ် Password မှားယွင်းနေပါသည် (ကျန်ရှိ အကြိမ် ${(MAX_FREE_ATTEMPTS - nextFailures).coerceAtLeast(1)})"
            )
        }

        dao.markLoginSuccess(acc.id, now, now)
        val refreshed = acc.copy(failedAttempts = 0, lockedUntilEpochMs = 0L, lastLoginAt = now, updatedAt = now)
        LocalAuthResult.Success(issueLocalSession(refreshed, now))
    }

    suspend fun verifyActiveSession(): AdminSession? = withContext(Dispatchers.IO) {
        val now = nowProvider()
        val saved = sessionStore.getSavedSessionMetadata(now) ?: return@withContext null
        val acc = dao.getPrimaryAccount()
        if (acc == null || !acc.username.equals(saved.username, ignoreCase = true)) {
            sessionStore.clearSession(keepSyncUrl = true)
            return@withContext null
        }
        if (saved.expiresAtEpochMs in 1..now) {
            sessionStore.clearSession(keepSyncUrl = true)
            return@withContext null
        }
        saved.copy(
            sessionTimeoutMinutes = acc.sessionTimeoutMinutes,
            optionalSyncEndpointUrl = acc.optionalSyncEndpointUrl.ifBlank { saved.optionalSyncEndpointUrl }
        )
    }

    suspend fun touchSessionActivity(): AdminSession? = withContext(Dispatchers.IO) {
        val active = verifyActiveSession() ?: return@withContext null
        val token = sessionStore.getToken(nowProvider()) ?: return@withContext null
        val now = nowProvider()
        val nextSession = active.copy(expiresAtEpochMs = now + active.sessionTimeoutMinutes * 60_000L)
        sessionStore.saveSession(token, nextSession)
        nextSession
    }

    fun logout() {
        sessionStore.clearSession(keepSyncUrl = true)
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String
    ): LocalAuthResult<String> = withContext(Dispatchers.IO) {
        verifyActiveSession()
            ?: return@withContext LocalAuthResult.Error("Admin Session သက်တမ်းကုန်ဆုံးနေပါသည် — ထပ်မံ Login ဝင်ပါ")
        val acc = dao.getPrimaryAccount()
            ?: return@withContext LocalAuthResult.Error("Admin Account မတွေ့ရှိပါ")
        if (!verifySecret(currentPassword, acc.passwordHash)) {
            return@withContext LocalAuthResult.Error("လက်ရှိ Password မှားယွင်းနေပါသည်")
        }
        val passError = validatePasswordStrength(newPassword)
        if (passError != null) {
            return@withContext LocalAuthResult.Error(passError)
        }

        val now = nowProvider()
        val nextRecovery = generateRecoveryCode()
        dao.updateCredentials(
            id = acc.id,
            passwordHash = hashSecret(newPassword),
            recoveryCodeHash = hashSecret(normalizeRecoveryCode(nextRecovery)),
            updatedAt = now
        )
        LocalAuthResult.Success(nextRecovery)
    }

    suspend fun recoverPasswordWithCode(
        username: String,
        recoveryCode: String,
        newPassword: String
    ): LocalAuthResult<Pair<AdminSession, String>> = withContext(Dispatchers.IO) {
        val acc = dao.getPrimaryAccount()
            ?: return@withContext LocalAuthResult.Error("Admin Account မရှိသေးပါ")
        val now = nowProvider()
        if (acc.lockedUntilEpochMs > now) {
            val remainingSec = ((acc.lockedUntilEpochMs - now) / 1000L).coerceAtLeast(1L)
            return@withContext LocalAuthResult.Locked(
                remainingSeconds = remainingSec,
                message = "မှားယွင်းမှု များပြားသဖြင့် ${remainingSec} စက္ကန့် စောင့်ဆိုင်းပါ"
            )
        }

        val cleanUser = username.trim()
        val userOk = cleanUser.equals(acc.username, ignoreCase = true)
        val codeOk = verifySecret(normalizeRecoveryCode(recoveryCode), acc.recoveryCodeHash)
        if (!userOk || !codeOk) {
            val nextFailures = acc.failedAttempts + 1
            val lockUntil = computeLockoutExpiry(nextFailures, now)
            dao.updateRateLimit(acc.id, nextFailures, lockUntil, now)
            return@withContext LocalAuthResult.Error("Username သို့မဟုတ် Recovery Code မှားယွင်းနေပါသည်")
        }

        val passError = validatePasswordStrength(newPassword)
        if (passError != null) {
            return@withContext LocalAuthResult.Error(passError)
        }

        val nextRecovery = generateRecoveryCode()
        dao.updateCredentials(
            id = acc.id,
            passwordHash = hashSecret(newPassword),
            recoveryCodeHash = hashSecret(normalizeRecoveryCode(nextRecovery)),
            updatedAt = now
        )
        dao.markLoginSuccess(acc.id, now, now)
        val updated = acc.copy(
            failedAttempts = 0,
            lockedUntilEpochMs = 0L,
            lastLoginAt = now,
            updatedAt = now
        )
        val session = issueLocalSession(updated, now)
        LocalAuthResult.Success(session to nextRecovery)
    }

    suspend fun updateAdminPreferences(
        timeoutMinutes: Int,
        optionalSyncEndpointUrl: String
    ): LocalAuthResult<AdminSession> = withContext(Dispatchers.IO) {
        val active = verifyActiveSession()
            ?: return@withContext LocalAuthResult.Error("Admin Session သက်တမ်းကုန်ဆုံးနေပါသည်")
        val acc = dao.getPrimaryAccount()
            ?: return@withContext LocalAuthResult.Error("Admin Account မတွေ့ရှိပါ")
        val cleanUrl = optionalSyncEndpointUrl.trim().trimEnd('/')
        if (cleanUrl.isNotEmpty()) {
            val lower = cleanUrl.lowercase()
            val isLoopback = lower.startsWith("http://127.0.0.1") || lower.startsWith("http://localhost")
            if (!lower.startsWith("https://") && !isLoopback) {
                return@withContext LocalAuthResult.Error("Optional Sync URL သည် HTTPS လိပ်စာ ဖြစ်ရပါမည်")
            }
        }
        val cleanTimeout = timeoutMinutes.coerceIn(5, 1440)
        val now = nowProvider()
        dao.updatePreferences(acc.id, cleanTimeout, cleanUrl, now)
        sessionStore.saveOptionalSyncEndpointUrl(cleanUrl)
        val token = sessionStore.getToken(now) ?: generateSessionToken()
        val nextSession = active.copy(
            expiresAtEpochMs = now + cleanTimeout * 60_000L,
            sessionTimeoutMinutes = cleanTimeout,
            optionalSyncEndpointUrl = cleanUrl
        )
        sessionStore.saveSession(token, nextSession)
        LocalAuthResult.Success(nextSession)
    }

    private fun issueLocalSession(acc: AdminAccountEntity, now: Long): AdminSession {
        val expires = now + acc.sessionTimeoutMinutes.coerceIn(5, 1440) * 60_000L
        val session = AdminSession(
            username = acc.username,
            email = acc.username,
            role = acc.role,
            expiresAtEpochMs = expires,
            sessionTimeoutMinutes = acc.sessionTimeoutMinutes,
            optionalSyncEndpointUrl = acc.optionalSyncEndpointUrl
        )
        sessionStore.saveSession(generateSessionToken(), session)
        return session
    }

    private fun validatePasswordStrength(password: String): String? {
        if (password.length < 8) {
            return "Password သည် အနည်းဆုံး စာလုံး ၈ လုံး ရှိရပါမည်"
        }
        if (password.all { it.isWhitespace() }) {
            return "မှန်ကန်သော Password ထည့်သွင်းပါ"
        }
        return null
    }

    private fun computeLockoutExpiry(failures: Int, now: Long): Long {
        if (failures < MAX_FREE_ATTEMPTS) return 0L
        val penaltyStep = (failures - MAX_FREE_ATTEMPTS).coerceAtMost(2)
        val lockSeconds = when (penaltyStep) {
            0 -> 60L
            1 -> 300L
            else -> 900L
        }
        return now + lockSeconds * 1000L
    }

    private fun hashSecret(secret: String): String {
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val dk = pbkdf2(secret.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val dkB64 = Base64.encodeToString(dk, Base64.NO_WRAP)
        return "pbkdf2$$PBKDF2_ITERATIONS$$saltB64$$dkB64"
    }

    private fun verifySecret(candidate: String, storedHash: String): Boolean {
        val parts = storedHash.split('$')
        if (parts.size != 4 || parts[0] != "pbkdf2") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = runCatching { Base64.decode(parts[2], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = pbkdf2(candidate.toCharArray(), salt, iterations, expected.size * 8)
        return constantTimeEquals(actual, expected)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, keyBits)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean = MessageDigest.isEqual(a, b)

    private fun generateSessionToken(): String {
        val bytes = ByteArray(24).also { rng.nextBytes(it) }
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP)
    }

    private fun generateRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        fun block(len: Int) = buildString(len) {
            repeat(len) { append(alphabet[rng.nextInt(alphabet.length)]) }
        }
        return "DHAMMA-${block(4)}-${block(4)}"
    }

    private fun normalizeRecoveryCode(raw: String): String =
        raw.trim().uppercase()

    companion object {
        private const val PRIMARY_ADMIN_ID = "primary_admin"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val PBKDF2_KEY_BITS = 256
        private const val MAX_FREE_ATTEMPTS = 5
    }
}
