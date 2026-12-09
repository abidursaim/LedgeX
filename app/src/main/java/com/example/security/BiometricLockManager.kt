package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricSupportStatus(val label: String, val canUseLock: Boolean) {
  BIOMETRIC_AND_DEVICE("Face Unlock / Fingerprint & PIN Ready", true),
  DEVICE_CREDENTIAL_ONLY("Device PIN / Pattern Ready", true),
  NONE_ENROLLED("No Face, Fingerprint, or PIN Enrolled", false),
  UNAVAILABLE("Biometric / Lock Unavailable on Device", false),
}

object BiometricLockManager {

  tailrec fun Context.findFragmentActivity(): FragmentActivity? =
    when (this) {
      is FragmentActivity -> this
      is ContextWrapper -> baseContext.findFragmentActivity()
      else -> null
    }

  fun checkSupport(context: Context): BiometricSupportStatus {
    val biometricManager = BiometricManager.from(context)
    val biometricResult =
      biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK)
    if (biometricResult == BiometricManager.BIOMETRIC_SUCCESS) {
      return BiometricSupportStatus.BIOMETRIC_AND_DEVICE
    }

    val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    if (keyguard?.isDeviceSecure == true) {
      return BiometricSupportStatus.DEVICE_CREDENTIAL_ONLY
    }

    return when (biometricResult) {
      BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricSupportStatus.NONE_ENROLLED
      else -> BiometricSupportStatus.UNAVAILABLE
    }
  }

  fun authenticate(
    activity: FragmentActivity,
    title: String = "Unlock LedgeX",
    subtitle: String = "Use Face Unlock, Fingerprint, or Device PIN",
    description: String = "Verify your identity to access your private portfolio.",
    onSuccess: () -> Unit,
    onCancel: () -> Unit = {},
    onError: (String) -> Unit,
  ) {
    val support = checkSupport(activity)
    if (!support.canUseLock) {
      onError("Set up Face Unlock, Fingerprint, or a Screen Lock PIN in Android Settings first.")
      return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt =
      BiometricPrompt(
        activity,
        executor,
        object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            onSuccess()
          }

          override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            super.onAuthenticationError(errorCode, errString)
            if (
              errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                errorCode == BiometricPrompt.ERROR_CANCELED
            ) {
              onCancel()
            } else {
              onError(errString.toString().ifBlank { "Biometric authentication failed" })
            }
          }
        },
      )

    val promptInfo =
      try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setDescription(description)
            .setConfirmationRequired(false)
            .setAllowedAuthenticators(
              BiometricManager.Authenticators.BIOMETRIC_WEAK or
                BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()
        } else {
          @Suppress("DEPRECATION")
          BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setDescription(description)
            .setConfirmationRequired(false)
            .setDeviceCredentialAllowed(true)
            .build()
        }
      } catch (_: IllegalArgumentException) {
        BiometricPrompt.PromptInfo.Builder()
          .setTitle(title)
          .setSubtitle(subtitle)
          .setDescription(description)
          .setConfirmationRequired(false)
          .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
          .setNegativeButtonText("Cancel")
          .build()
      }

    try {
      prompt.authenticate(promptInfo)
    } catch (e: Exception) {
      onError(e.localizedMessage ?: "Unable to open lock prompt. Tap Unlock to try again.")
    }
  }
}
