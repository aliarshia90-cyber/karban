package com.example.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.domain.jalali.PersianFormatters
import com.example.domain.model.AppLockSettings
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class GeneratedPinCredentials(
    val pinHash: String,
    val pinSalt: String,
    val recoveryCodePlain: String,
    val recoveryHash: String,
    val recoverySalt: String
)

object AppLockManager {

    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val RECOVERY_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    private val secureRandom = SecureRandom()

    fun isValidPinFormat(pin: String): Boolean {
        val normalized = PersianFormatters.toLatinDigits(pin.trim())
        return normalized.length in 4..8 && normalized.all { it.isDigit() }
    }

    fun createPinCredentials(pin: String): GeneratedPinCredentials {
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
            recoverySalt = recoverySalt
        )
    }

    fun verifyPin(pin: String, settings: AppLockSettings): Boolean {
        if (!settings.hasPinConfigured) return false
        val normalized = PersianFormatters.toLatinDigits(pin.trim())
        if (!isValidPinFormat(normalized)) return false
        val expected = hexToBytes(settings.pinHash)
        val actual = hexToBytes(hashSecret(normalized, settings.pinSalt))
        return expected.isNotEmpty() && MessageDigest.isEqual(expected, actual)
    }

    fun verifyRecoveryCode(inputCode: String, settings: AppLockSettings): Boolean {
        if (settings.recoveryHash.isBlank() || settings.recoverySalt.isBlank()) return false
        val normalized = normalizeRecoveryCode(inputCode)
        if (normalized.length < 8) return false
        val expected = hexToBytes(settings.recoveryHash)
        val actual = hexToBytes(hashSecret(normalized, settings.recoverySalt))
        return expected.isNotEmpty() && MessageDigest.isEqual(expected, actual)
    }

    fun shouldLockOnResume(
        lastBackgroundMillis: Long,
        nowMillis: Long,
        settings: AppLockSettings
    ): Boolean {
        if (!settings.isEnabled || !settings.hasPinConfigured) return false
        if (lastBackgroundMillis <= 0L) return true
        val elapsedMillis = (nowMillis - lastBackgroundMillis).coerceAtLeast(0L)
        val thresholdMillis = settings.lockTimeoutSeconds.coerceAtLeast(0) * 1000L
        return elapsedMillis >= thresholdMillis
    }

    private fun generateRecoveryCode(): String {
        val chars = CharArray(8) {
            RECOVERY_ALPHABET[secureRandom.nextInt(RECOVERY_ALPHABET.length)]
        }
        val part1 = String(chars, 0, 4)
        val part2 = String(chars, 4, 4)
        return "KBN-$part1-$part2"
    }

    private fun normalizeRecoveryCode(raw: String): String {
        return PersianFormatters.toLatinDigits(raw)
            .uppercase()
            .replace("-", "")
            .replace(" ", "")
            .trim()
    }

    private fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytesToHex(bytes)
    }

    private fun hashSecret(secret: String, saltHex: String): String {
        val spec = PBEKeySpec(
            secret.toCharArray(),
            hexToBytes(saltHex),
            PBKDF2_ITERATIONS,
            KEY_LENGTH_BITS
        )
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            bytesToHex(factory.generateSecret(spec).encoded)
        } finally {
            spec.clearPassword()
        }
    }

    private fun bytesToHex(bytes: ByteArray): String =
        bytes.joinToString("") { "%02x".format(it) }

    private fun hexToBytes(hex: String): ByteArray {
        if (hex.length % 2 != 0) return ByteArray(0)
        return ByteArray(hex.length / 2) { i ->
            hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
    }
}

object BiometricLockHelper {

    fun canUseBiometric(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun launchBiometricPrompt(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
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
                        onError("احراز هویت بیومتریک ناموفق بود.")
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("اثر انگشت یا بیومتریک تایید نشد.")
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("ورود امن به کاربان")
            .setSubtitle("برای بازگشایی قفل برنامه از اثر انگشت یا بیومتریک استفاده کنید")
            .setNegativeButtonText("استفاده از کد پین")
            .build()

        prompt.authenticate(promptInfo)
    }
}
