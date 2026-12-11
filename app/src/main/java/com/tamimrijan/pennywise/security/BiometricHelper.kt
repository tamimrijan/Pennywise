package com.tamimrijan.pennywise.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    UNAVAILABLE
}

object BiometricHelper {

    fun checkBiometricAvailability(context: Context): BiometricAvailability {
        val bm = BiometricManager.from(context)
        val result = bm.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return when (result) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    fun isDeviceCredentialAvailable(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val res = BiometricManager.from(context)
                .canAuthenticate(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            if (res == BiometricManager.BIOMETRIC_SUCCESS) return true
        }
        return km?.isDeviceSecure == true
    }

    /**
     * Triggers Android's official BiometricPrompt for fingerprint/biometric verification.
     * Negative button lets the user switch immediately to their 6-digit Pennywise App PIN.
     */
    fun showBiometricPrompt(
        activity: FragmentActivity,
        title: String = "Unlock Pennywise",
        subtitle: String = "Use fingerprint to continue",
        negativeButtonText: String = "Use App PIN",
        onSuccess: () -> Unit,
        onErrorOrCancel: (String?) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val userCancelled = errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    onErrorOrCancel(if (userCancelled) null else errString.toString())
                }

                override fun onAuthenticationFailed() {
                    // System prompt displays retry feedback automatically
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        prompt.authenticate(info)
    }

    /**
     * Official Android Device Credential verification for Forgot PIN recovery.
     * Uses BiometricPrompt(DEVICE_CREDENTIAL) on API 30+ and KeyguardManager fallback on API 26-29.
     */
    fun showDeviceCredentialRecovery(
        activity: FragmentActivity,
        onLaunchLegacyIntent: (Intent) -> Unit,
        onSuccess: () -> Unit,
        onErrorOrCancel: (String?) -> Unit
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val executor = ContextCompat.getMainExecutor(activity)
            val prompt = BiometricPrompt(
                activity,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        val userCancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                            errorCode == BiometricPrompt.ERROR_CANCELED
                        onErrorOrCancel(if (userCancelled) null else errString.toString())
                    }
                }
            )
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle("Verify phone screen lock")
                .setSubtitle("Confirm your device PIN, pattern, or password to reset your Pennywise App PIN")
                .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                .build()
            prompt.authenticate(info)
        } else {
            val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            @Suppress("DEPRECATION")
            val intent = km?.createConfirmDeviceCredentialIntent(
                "Verify phone screen lock",
                "Confirm your device PIN, pattern, or password to reset your Pennywise App PIN"
            )
            if (intent != null) {
                onLaunchLegacyIntent(intent)
            } else {
                onErrorOrCancel("Set up a phone screen lock in Android Settings to use PIN recovery.")
            }
        }
    }
}
