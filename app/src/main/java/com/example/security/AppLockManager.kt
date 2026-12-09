package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AppLockSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class GeneratedPinCredentials(
    val pinHash: String,
    val pinSalt: String,
    val recoveryCodePlain: String,
    val recoveryHash: String,
    val recoverySalt: String,
)

data class GeneratedPatternCredentials(
    val patternHash: String,
    val patternSalt: String,
    val recoveryCodePlain: String,
    val recoveryHash: String,
    val recoverySalt: String,
)

data class LockoutEvaluation(
    val isLockedOut: Boolean,
    val remainingSeconds: Long,
)

object AppLockManager {
    const val FREE_ATTEMPTS_BEFORE_LOCKOUT = 5
    private const val BASE_LOCKOUT_MILLIS = 30_000L
    private const val MAX_LOCKOUT_MILLIS = 5 * 60_000L
    private const val PBKDF2_ITERATIONS = 10_000
    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        if (hex.length % 2 != 0) return ByteArray(0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }

    private fun constantTimeEqualHex(a: String, b: String): Boolean {
        if (a.isEmpty() || a.length != b.length) return false
        return MessageDigest.isEqual(a.toByteArray(Charsets.UTF_8), b.toByteArray(Charsets.UTF_8))
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    private fun generateRecoveryCode(): String {
        val randomBytes = ByteArray(8)
        secureRandom.nextBytes(randomBytes)
        val chars = randomBytes.map { b ->
            RECOVERY_ALPHABET[(b.toInt() and 0xFF) % RECOVERY_ALPHABET.length]
        }
        return "KBN-${chars.subList(0, 4).joinToString("")}-${chars.subList(4, 8).joinToString("")}"
    }

    private fun normalizeRecoveryCode(raw: String): String =
        PersianFormatters.toLatinDigits(raw)
            .uppercase()
            .replace("-", "")
            .replace(" ", "")
            .trim()

    private suspend fun hashSecret(secret: String, saltHex: String): String =
        withContext(Dispatchers.Default) {
            val saltBytes = hexToBytes(saltHex)
            val spec = PBEKeySpec(secret.toCharArray(), saltBytes, PBKDF2_ITERATIONS, 256)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            try {
                bytesToHex(factory.generateSecret(spec).encoded)
            } finally {
                spec.clearPassword()
            }
        }

    fun isValidPinFormat(pin: stringAlias): Boolean {
        val normalized = PersianFormatters.toLatinDigits(pin.trim())
        return normalized.length in 4..8 && normalized.all { it in '0'..'9' }
    }

    fun isValidPatternNodes(nodes: List<Int>): Boolean {
        if (nodes.size < 4 || nodes.size > 9) return false
        if (nodes.any { it !in 0..8 }) return false
        return nodes.distinct().size == nodes.size
    }

    private fun serializePatternNodes(nodes: List<Int>): String =
        nodes.joinToString("-")

    suspend fun createPinCredentials(pin: String): GeneratedPinCredentials {
        val normalizedPin = PersianFormatters.toLatinDigits(pin.trim())
        require(isValidPinFormat(normalizedPin)) { "کد پین باید بین ۴ تا ۸ رقم باشد." }

        val pinSalt = generateSaltHex()
        val pinHash = hashSecret(normalizedPin, pinSalt)

        val recoveryPlain = generateRecoveryCode()
        val recoverySalt = generateSaltHex()
        val recoveryHash = hashSecret(normalizeRecoveryCode(recoveryPlain), recoverySalt)

        return GeneratedPinCredentials(
            pinHash = pinHash,
            pinSalt = pinSalt,
            recoveryCodePlain = recoveryPlain,
            recoveryHash = recoveryHash,
            recoverySalt = recoverySalt,
        )
    }

    suspend fun createPatternCredentials(nodes: List<Int>): GeneratedPatternCredentials {
        require(isValidPatternNodes(nodes)) { "الگو باید حداقل ۴ نقطه متمایز داشته باشد." }

        val patternSalt = generateSaltHex()
        val patternHash = hashSecret(serializePatternNodes(nodes), patternSalt)

        val recoveryPlain = generateRecoveryCode()
        val recoverySalt = generateSaltHex()
        val recoveryHash = hashSecret(normalizeRecoveryCode(recoveryPlain), recoverySalt)

        return GeneratedPatternCredentials(
            patternHash = patternHash,
            patternSalt = patternSalt,
            recoveryCodePlain = recoveryPlain,
            recoveryHash = recoveryHash,
            recoverySalt = recoverySalt,
        )
    }

    suspend fun verifyPin(pin: String, settings: AppLockSettings): Boolean {
        if (!settings.hasPinConfigured) return false
        val normalized = PersianFormatters.toLatinDigits(pin.trim())
        if (!isValidPinFormat(normalized)) return false
        val actual = hashSecret(normalized, settings.pinSalt)
        return constantTimeEqualHex(settings.pinHash, actual)
    }

    suspend fun verifyPattern(nodes: List<Int>, settings: AppLockSettings): Boolean {
        if (!settings.hasPatternConfigured) return false
        if (!isValidPatternNodes(nodes)) return false
        val actual = hashSecret(serializePatternNodes(nodes), settings.patternSalt)
        return constantTimeEqualHex(settings.patternHash, actual)
    }

    suspend fun verifyRecoveryCode(inputCode: String, settings: AppLockSettings): Boolean {
        if (settings.recoveryHash.isBlank() || settings.recoverySalt.isBlank()) return false
        val normalized = normalizeRecoveryCode(inputCode)
        if (normalized.length < 8) return false
        val actual = hashSecret(normalized, settings.recoverySalt)
        return constantTimeEqualHex(settings.recoveryHash, actual)
    }

    fun recordFailedAttempt(
        settings: AppLockSettings,
        nowMillis: Long = System.currentTimeMillis(),
    ): AppLockSettings {
        val nextAttempts = settings.failedAttempts + 1
        val nextLockoutUntil = if (nextAttempts >= FREE_ATTEMPTS_BEFORE_LOCKOUT) {
            val exponent = (nextAttempts - FREE_ATTEMPTS_BEFORE_LOCKOUT).coerceAtMost(4)
            val duration = (BASE_LOCKOUT_MILLIS shl exponent).coerceAtMost(MAX_LOCKOUT_MILLIS)
            maxOf(settings.lockoutUntilMillis, nowMillis + duration)
        } else {
            settings.lockoutUntilMillis
        }
        return settings.copy(
            failedAttempts = nextAttempts,
            lockoutUntilMillis = nextLockoutUntil,
        )
    }

    fun resetFailedAttempts(settings: AppLockSettings): AppLockSettings =
        settings.copy(failedAttempts = 0, lockoutUntilMillis = 0L)

    fun evaluateLockout(
        settings: AppLockSettings,
        nowMillis: Long = System.currentTimeMillis(),
    ): LockoutEvaluation {
        val remainingMillis = settings.lockoutUntilMillis - nowMillis
        if (remainingMillis <= 0L) {
            return LockoutEvaluation(isLockedOut = false, remainingSeconds = 0L)
        }
        val remainingSeconds = (remainingMillis + 999L) / 1000L
        return LockoutEvaluation(isLockedOut = true, remainingSeconds = remainingSeconds)
    }

    fun shouldLockOnResume(
        lastBackgroundMillis: Long,
        nowMillis: Long,
        settings: AppLockSettings,
    ): Boolean {
        if (!settings.isEnabled || !settings.hasActiveCredentialConfigured) return false
        if (lastBackgroundMillis <= 0L) return true
        val elapsed = maxOf(0L, nowMillis - lastBackgroundMillis)
        val threshold = maxOf(0, settings.lockTimeoutSeconds) * 1000L
        return elapsed >= threshold
    }
}

private typealias stringAlias = String

object BiometricLockHelper {
    private const val ALLOWED_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun canUseBiometric(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return manager.canAuthenticate(ALLOWED_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        if (!canUseBiometric(activity)) {
            onError("احراز هویت بیومتریک روی این دستگاه فعال یا در دسترس نیست.")
            return
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString().ifBlank { "احراز هویت بیومتریک ناموفق بود." })
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("اثر انگشت یا چهره شناسایی نشد. دوباره تلاش کنید.")
                }
            },
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("بازگشایی قفل کاربان")
            .setSubtitle("برای ورود از اثر انگشت یا احراز هویت بیومتریک استفاده کنید")
            .setNegativeButtonText("ورود با کد پین")
            .setAllowedAuthenticators(ALLOWED_AUTHENTICATORS)
            .build()

        prompt.authenticate(promptInfo)
    }
}
