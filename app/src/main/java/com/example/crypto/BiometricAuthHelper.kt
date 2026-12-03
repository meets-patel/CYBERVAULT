package com.example.crypto

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

data class BiometricCapabilities(
    val canAuthenticate: Boolean,
    val hasFingerprintHardware: Boolean,
    val hasFaceHardware: Boolean,
    val statusMessage: String
)

object BiometricAuthHelper {

    fun checkCapabilities(context: Context): BiometricCapabilities {
        val biometricManager = BiometricManager.from(context)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK
        val result = biometricManager.canAuthenticate(authenticators)

        val pm = context.packageManager
        val hasFingerprint = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
        val hasFace = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.hasSystemFeature(PackageManager.FEATURE_FACE)
        } else {
            false
        }

        val message = when (result) {
            BiometricManager.BIOMETRIC_SUCCESS -> "Biometric hardware enrolled and ready"
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "No biometric sensor detected on this device"
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Biometric sensor temporarily unavailable"
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Enroll fingerprint or face in Android Settings"
            else -> "Biometric authentication unavailable"
        }

        return BiometricCapabilities(
            canAuthenticate = result == BiometricManager.BIOMETRIC_SUCCESS,
            hasFingerprintHardware = hasFingerprint,
            hasFaceHardware = hasFace,
            statusMessage = message
        )
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String = "Unlock CyberVault",
        subtitle: String = "Verify biometric identity to unwrap your AES-256 vault key",
        negativeButtonText: String = "Use Master Password",
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                onSuccess()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                    errorCode != BiometricPrompt.ERROR_USER_CANCELED
                ) {
                    onError(errString.toString())
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                onError("Biometric not recognized. Try again.")
            }
        }

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setNegativeButtonText(negativeButtonText)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.BIOMETRIC_WEAK
            )
            .build()

        BiometricPrompt(activity, executor, callback).authenticate(promptInfo)
    }
}
