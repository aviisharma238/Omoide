package com.omoide.app.core.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricHelper {

  fun authenticate(
    activity: FragmentActivity?,
    title: String = "Unlock Omoide Memory",
    subtitle: String = "Verify your identity to open locked content",
    onSuccess: () -> Unit,
    onError: (String) -> Unit = {},
  ) {
    if (activity == null) {
      onSuccess()
      return
    }
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
      BiometricManager.Authenticators.BIOMETRIC_WEAK or
      BiometricManager.Authenticators.DEVICE_CREDENTIAL

    val manager = BiometricManager.from(activity)
    if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
      // Emulator or device with no screen lock configured: allow seamless fallback
      onSuccess()
      return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          onSuccess()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          onError(errString.toString())
        }
      },
    )

    val info = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setAllowedAuthenticators(authenticators)
      .build()

    prompt.authenticate(info)
  }
}
