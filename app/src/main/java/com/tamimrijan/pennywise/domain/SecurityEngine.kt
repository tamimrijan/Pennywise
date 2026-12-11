package com.tamimrijan.pennywise.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class SecurityConfig(
    val pinConfigured: Boolean = false,
    val pinLength: Int = SecurityEngine.PIN_LENGTH,
    val biometricEnabled: Boolean = false,
    val lockTimeoutSeconds: Int = 30,
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L
)

data class PinHashRecord(
    val saltBase64: String,
    val hashBase64: String,
    val iterations: Int = SecurityEngine.PBKDF2_ITERATIONS
)

sealed interface PinVerifyOutcome {
    data object Success : PinVerifyOutcome
    data class LockedOut(val remainingSeconds: Long) : PinVerifyOutcome
    data class Incorrect(val failedAttempts: Int, val lockoutSeconds: Long) : PinVerifyOutcome
}

object SecurityEngine {
    const val PIN_LENGTH = 4
    const val PBKDF2_ITERATIONS = 120_000
    private const val SALT_BYTES = 16
    private const val HASH_BITS = 256
    private const val FREE_ATTEMPTS_BEFORE_LOCKOUT = 5

    private val secureRandom = SecureRandom()

    fun isValidPin(pin: String, expectedLength: Int = PIN_LENGTH): Boolean =
        pin.length == expectedLength && pin.all { it in '0'..'9' }

    fun hashPin(pin: String): PinHashRecord {
        require(isValidPin(pin, PIN_LENGTH)) { "App PIN must be exactly $PIN_LENGTH digits." }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val hash = deriveKey(pin, salt, PBKDF2_ITERATIONS)
        val enc = Base64.getEncoder()
        return PinHashRecord(
            saltBase64 = enc.encodeToString(salt),
            hashBase64 = enc.encodeToString(hash),
            iterations = PBKDF2_ITERATIONS
        )
    }

    fun verifyPinHash(pin: String, record: PinHashRecord, expectedLength: Int = PIN_LENGTH): Boolean {
        if (!isValidPin(pin, expectedLength)) return false
        return runCatching {
            val dec = Base64.getDecoder()
            val salt = dec.decode(record.saltBase64)
            val expected = dec.decode(record.hashBase64)
            val actual = deriveKey(pin, salt, record.iterations.coerceAtLeast(10_000))
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    /**
     * Progressive brute-force cooldown:
     * 1-4 failures: 0s
     * 5th failure: 30s
     * 6th failure: 60s
     * 7th failure: 120s
     * 8+ failures: 300s (5 minutes)
     * Never deletes user financial data.
     */
    fun computeCooldownSeconds(failedAttempts: Int): Long = when {
        failedAttempts < FREE_ATTEMPTS_BEFORE_LOCKOUT -> 0L
        failedAttempts == 5 -> 30L
        failedAttempts == 6 -> 60L
        failedAttempts == 7 -> 120L
        else -> 300L
    }

    fun remainingLockoutSeconds(lockoutUntilMillis: Long, nowMillis: Long): Long {
        if (lockoutUntilMillis <= nowMillis) return 0L
        return ((lockoutUntilMillis - nowMillis) + 999L) / 1000L
    }

    /**
     * Determines whether the app must re-lock after returning from the background.
     * Defaults to a 30-second timeout; handles clock rollback safely by locking.
     */
    fun shouldLockAfterBackground(
        backgroundedAtMillis: Long?,
        nowMillis: Long,
        timeoutSeconds: Int
    ): Boolean {
        if (backgroundedAtMillis == null) return false
        if (timeoutSeconds <= 0) return true
        val elapsedMillis = nowMillis - backgroundedAtMillis
        if (elapsedMillis < 0L) return true // Clock rollback protection
        return elapsedMillis >= timeoutSeconds * 1000L
    }

    private fun deriveKey(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, HASH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
