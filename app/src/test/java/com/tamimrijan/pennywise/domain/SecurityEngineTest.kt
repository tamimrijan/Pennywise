package com.tamimrijan.pennywise.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.tamimrijan.pennywise.security.SecurityRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class SecurityEngineTest {

    @Test
    fun pinValidation_acceptsOnlyFourDigitsByDefault() {
        assertTrue(SecurityEngine.isValidPin("1234"))
        assertTrue(SecurityEngine.isValidPin("0000"))
        assertFalse(SecurityEngine.isValidPin("123"))
        assertFalse(SecurityEngine.isValidPin("12345"))
        assertFalse(SecurityEngine.isValidPin("12a4"))
        assertFalse(SecurityEngine.isValidPin(""))
    }

    @Test
    fun hashAndVerify_usesUniqueSaltAndConstantTimeComparison() {
        val rec1 = SecurityEngine.hashPin("4829")
        val rec2 = SecurityEngine.hashPin("4829")

        assertNotEquals("Salts must be unique", rec1.saltBase64, rec2.saltBase64)
        assertNotEquals("Salted hashes must differ", rec1.hashBase64, rec2.hashBase64)
        assertFalse(rec1.hashBase64.contains("4829"))

        assertTrue(SecurityEngine.verifyPinHash("4829", rec1))
        assertTrue(SecurityEngine.verifyPinHash("4829", rec2))
        assertFalse(SecurityEngine.verifyPinHash("4820", rec1))
        assertFalse(SecurityEngine.verifyPinHash("0000", rec1))
    }

    @Test
    fun bruteForceCooldown_escalatesProgressivelyWithoutDataLoss() {
        assertEquals(0L, SecurityEngine.computeCooldownSeconds(1))
        assertEquals(0L, SecurityEngine.computeCooldownSeconds(4))
        assertEquals(30L, SecurityEngine.computeCooldownSeconds(5))
        assertEquals(60L, SecurityEngine.computeCooldownSeconds(6))
        assertEquals(120L, SecurityEngine.computeCooldownSeconds(7))
        assertEquals(300L, SecurityEngine.computeCooldownSeconds(8))
        assertEquals(300L, SecurityEngine.computeCooldownSeconds(15))
    }

    @Test
    fun backgroundTimeout_enforcesThirtySecondRuleAndClockRollback() {
        val t0 = 1_700_000_000_000L

        assertFalse(SecurityEngine.shouldLockAfterBackground(null, t0, 30))
        assertFalse(SecurityEngine.shouldLockAfterBackground(t0, t0 + 29_999L, 30))
        assertTrue(SecurityEngine.shouldLockAfterBackground(t0, t0 + 30_000L, 30))
        assertTrue(SecurityEngine.shouldLockAfterBackground(t0, t0 + 60_000L, 30))
        assertTrue(SecurityEngine.shouldLockAfterBackground(t0, t0 + 1L, 0))
        assertTrue(SecurityEngine.shouldLockAfterBackground(t0, t0 - 5_000L, 30))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityRepositoryTest {

    @Test
    fun repository_enforcesFourDigitPinLockoutRecoveryAndKeepsPinWhenBiometricDisabled() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        ctx.getSharedPreferences("pennywise_security", Context.MODE_PRIVATE).edit().clear().commit()

        val repo = SecurityRepository(ctx)
        assertFalse(repo.config.value.pinConfigured)
        assertEquals(4, repo.config.value.pinLength)
        assertEquals(30, repo.config.value.lockTimeoutSeconds)

        repo.setNewPin("2583")
        repo.setBiometricEnabled(true)
        assertTrue(repo.config.value.pinConfigured)
        assertEquals(4, repo.config.value.pinLength)
        assertTrue(repo.config.value.biometricEnabled)

        // Plaintext PIN must never be stored in SharedPreferences
        val rawPrefs = ctx.getSharedPreferences("pennywise_security", Context.MODE_PRIVATE).all
        assertTrue(rawPrefs.values.none { it.toString().contains("2583") })

        // Disabling fingerprint must never disable App PIN
        repo.setBiometricEnabled(false)
        assertFalse(repo.config.value.biometricEnabled)
        assertTrue(repo.config.value.pinConfigured)

        // 5 incorrect attempts trigger 30s lockout
        val now = 1_750_000_000_000L
        repeat(4) { attempt ->
            val outcome = repo.verifyPin("1111", now + attempt * 1000L)
            assertTrue(outcome is PinVerifyOutcome.Incorrect)
            assertEquals(0L, (outcome as PinVerifyOutcome.Incorrect).lockoutSeconds)
        }
        val fifth = repo.verifyPin("1111", now + 5_000L)
        assertTrue(fifth is PinVerifyOutcome.Incorrect)
        assertEquals(30L, (fifth as PinVerifyOutcome.Incorrect).lockoutSeconds)

        // Attempt during cooldown is blocked even with correct PIN
        val blocked = repo.verifyPin("2583", now + 10_000L)
        assertTrue(blocked is PinVerifyOutcome.LockedOut)
        assertEquals(25L, (blocked as PinVerifyOutcome.LockedOut).remainingSeconds)

        // After cooldown expires, correct PIN succeeds and resets failed attempts
        val unlocked = repo.verifyPin("2583", now + 36_000L)
        assertEquals(PinVerifyOutcome.Success, unlocked)
        assertEquals(0, repo.config.value.failedAttempts)

        // Recovery PIN reset replaces old PIN cleanly
        repo.setNewPin("7418")
        assertTrue(repo.verifyPin("2583", now + 40_000L) is PinVerifyOutcome.Incorrect)
        assertEquals(PinVerifyOutcome.Success, repo.verifyPin("7418", now + 41_000L))
    }
}
