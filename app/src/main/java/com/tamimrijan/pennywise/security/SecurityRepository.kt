package com.tamimrijan.pennywise.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.core.content.edit
import com.tamimrijan.pennywise.domain.PinHashRecord
import com.tamimrijan.pennywise.domain.PinVerifyOutcome
import com.tamimrijan.pennywise.domain.SecurityConfig
import com.tamimrijan.pennywise.domain.SecurityEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Persists Pennywise App PIN verifier (salted 120k-iteration PBKDF2-HMAC-SHA256)
 * wrapped with an Android Keystore AES-256-GCM key whenever hardware/OS Keystore is available.
 * Never stores the PIN in plaintext and never stores any biometric data.
 */
class SecurityRepository(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<SecurityConfig> = _config.asStateFlow()

    @Synchronized
    fun setNewPin(pin: String) {
        val hashRecord = SecurityEngine.hashPin(pin)
        val serialized = "${hashRecord.iterations}|${hashRecord.saltBase64}|${hashRecord.hashBase64}"
        val wrapped = wrapWithKeystore(serialized)
        prefs.edit(commit = true) {
            putString(KEY_PIN_RECORD, wrapped)
            putBoolean(KEY_PIN_CONFIGURED, true)
            putInt(KEY_PIN_LENGTH, SecurityEngine.PIN_LENGTH)
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL, 0L)
        }
        _config.value = loadConfig()
    }

    @Synchronized
    fun verifyPin(pin: String, nowMillis: Long = System.currentTimeMillis()): PinVerifyOutcome {
        val current = loadConfig()
        val remaining = SecurityEngine.remainingLockoutSeconds(current.lockoutUntilMillis, nowMillis)
        if (remaining > 0L) {
            return PinVerifyOutcome.LockedOut(remaining)
        }

        val raw = prefs.getString(KEY_PIN_RECORD, null)
            ?: return PinVerifyOutcome.Incorrect(1, 0L)
        val unwrapped = unwrapWithKeystore(raw)
            ?: return PinVerifyOutcome.Incorrect(1, 0L)
        val parts = unwrapped.split("|")
        if (parts.size != 3) return PinVerifyOutcome.Incorrect(1, 0L)

        val record = PinHashRecord(
            iterations = parts[0].toIntOrNull() ?: SecurityEngine.PBKDF2_ITERATIONS,
            saltBase64 = parts[1],
            hashBase64 = parts[2]
        )

        return if (SecurityEngine.verifyPinHash(pin, record, current.pinLength)) {
            prefs.edit(commit = true) {
                putInt(KEY_FAILED_ATTEMPTS, 0)
                putLong(KEY_LOCKOUT_UNTIL, 0L)
            }
            _config.value = loadConfig()
            PinVerifyOutcome.Success
        } else {
            val nextFailed = current.failedAttempts + 1
            val cooldownSec = SecurityEngine.computeCooldownSeconds(nextFailed)
            val lockoutUntil = if (cooldownSec > 0L) nowMillis + cooldownSec * 1000L else 0L
            prefs.edit(commit = true) {
                putInt(KEY_FAILED_ATTEMPTS, nextFailed)
                putLong(KEY_LOCKOUT_UNTIL, lockoutUntil)
            }
            _config.value = loadConfig()
            PinVerifyOutcome.Incorrect(nextFailed, cooldownSec)
        }
    }

    @Synchronized
    fun resetLockoutOnBiometricSuccess() {
        prefs.edit(commit = true) {
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKOUT_UNTIL, 0L)
        }
        _config.value = loadConfig()
    }

    @Synchronized
    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit(commit = true) {
            putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
        }
        _config.value = loadConfig()
    }

    @Synchronized
    fun setLockTimeoutSeconds(seconds: Int) {
        prefs.edit(commit = true) {
            putInt(KEY_LOCK_TIMEOUT_SEC, seconds.coerceAtLeast(0))
        }
        _config.value = loadConfig()
    }

    private fun loadConfig(): SecurityConfig {
        val configured = prefs.getBoolean(KEY_PIN_CONFIGURED, false) &&
            !prefs.getString(KEY_PIN_RECORD, null).isNullOrBlank()
        val storedLength = if (configured && !prefs.contains(KEY_PIN_LENGTH)) {
            // Preserve backward compatibility for pre-v2.3.0 6-digit PINs until migrated
            6
        } else {
            prefs.getInt(KEY_PIN_LENGTH, SecurityEngine.PIN_LENGTH)
        }
        return SecurityConfig(
            pinConfigured = configured,
            pinLength = storedLength,
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            lockTimeoutSeconds = prefs.getInt(KEY_LOCK_TIMEOUT_SEC, 30),
            failedAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0),
            lockoutUntilMillis = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        )
    }

    private fun wrapWithKeystore(plain: String): String {
        return runCatching {
            val key = getOrCreateKeystoreKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val enc = Base64.getEncoder()
            "KS1:${enc.encodeToString(iv)}:${enc.encodeToString(ciphertext)}"
        }.getOrElse {
            // Fallback for non-Keystore JVM test environments: still 120k-iteration salted PBKDF2
            "RAW:$plain"
        }
    }

    private fun unwrapWithKeystore(stored: String): String? {
        if (stored.startsWith("RAW:")) return stored.removePrefix("RAW:")
        if (!stored.startsWith("KS1:")) return stored
        return runCatching {
            val parts = stored.split(":")
            if (parts.size != 3) return null
            val dec = Base64.getDecoder()
            val iv = dec.decode(parts[1])
            val ciphertext = dec.decode(parts[2])
            val key = getOrCreateKeystoreKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        gen.init(spec)
        return gen.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "pennywise_security"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "pennywise_pin_wrap_key"
        private const val KEY_PIN_RECORD = "pin_record"
        private const val KEY_PIN_CONFIGURED = "pin_configured"
        private const val KEY_PIN_LENGTH = "pin_length"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_LOCK_TIMEOUT_SEC = "lock_timeout_sec"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "lockout_until"
    }
}
