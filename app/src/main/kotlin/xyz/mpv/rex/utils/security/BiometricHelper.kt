package xyz.mpv.rex.utils.security

import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Helper for checking biometric availability and showing BiometricPrompt
 * for fingerprint, face, or device credential authentication.
 */
object BiometricHelper {

  /**
   * Returns true if the device supports fingerprint/face biometric authentication
   * and has at least one biometric enrolled.
   */
  fun canAuthenticateWithBiometrics(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val result = manager.canAuthenticate(
      Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK
    )
    return result == BiometricManager.BIOMETRIC_SUCCESS
  }

  /**
   * Returns true if the device has either biometrics or a screen lock (PIN/pattern/password).
   */
  fun canAuthenticateWithDeviceCredential(context: Context): Boolean {
    val manager = BiometricManager.from(context)
    val result = manager.canAuthenticate(
      Authenticators.BIOMETRIC_STRONG or
        Authenticators.BIOMETRIC_WEAK or
        Authenticators.DEVICE_CREDENTIAL
    )
    return result == BiometricManager.BIOMETRIC_SUCCESS
  }

  /**
   * Shows a biometric prompt (fingerprint / face).
   * Calls [onSuccess] on authentication success, [onError] on fatal error/cancel.
   */
  fun showBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeButtonText: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit = {},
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
          onError(errString.toString())
        }
      },
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setNegativeButtonText(negativeButtonText)
      .setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK)
      .build()

    prompt.authenticate(promptInfo)
  }

  /**
   * Shows a device credential prompt (Fingerprint / Face / System PIN / Pattern / Password)
   * used for passcode recovery.
   */
  fun showDeviceCredentialPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    onSuccess: () -> Unit,
    onError: (String) -> Unit = {},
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
          onError(errString.toString())
        }
      },
    )

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setAllowedAuthenticators(
        Authenticators.BIOMETRIC_STRONG or
          Authenticators.BIOMETRIC_WEAK or
          Authenticators.DEVICE_CREDENTIAL
      )
      .build()

    prompt.authenticate(promptInfo)
  }
}
