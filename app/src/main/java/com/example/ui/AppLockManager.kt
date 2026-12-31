package com.example.ui

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.PowerManager
import androidx.core.content.ContextCompat

/**
 * Zero-dependency device authentication helper (Biometrics + PIN/Pattern/Password)
 * supporting API 24 through API 37+.
 */
object AppLockManager {
  private const val PREFS_NAME = "hourcost_lock_prefs"
  private const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
  const val BACKGROUND_LOCK_GRACE_MILLIS = 15_000L

  fun isLockEnabledFast(context: Context): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_APP_LOCK_ENABLED, false)

  fun syncLockFlag(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_APP_LOCK_ENABLED, enabled)
      .apply()
  }

  fun canAuthenticate(context: Context): Boolean {
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    if (km?.isDeviceSecure == true) return true
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bm = context.getSystemService(BiometricManager::class.java)
      val status = bm?.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_WEAK or
          BiometricManager.Authenticators.DEVICE_CREDENTIAL,
      )
      if (status == BiometricManager.BIOMETRIC_SUCCESS) return true
    }
    return false
  }

  fun isScreenOff(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return pm?.isInteractive == false
  }

  fun authenticate(
    activity: Activity,
    title: String,
    subtitle: String,
    onLaunchLegacyIntent: (Intent) -> Unit,
    onSuccess: () -> Unit,
    onError: (String?) -> Unit,
  ): CancellationSignal? {
    if (!canAuthenticate(activity)) {
      onSuccess()
      return null
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val signal = CancellationSignal()
      val result = runCatching {
        val builder = BiometricPrompt.Builder(activity)
          .setTitle(title)
          .setSubtitle(subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          builder.setAllowedAuthenticators(
            BiometricManager.Authenticators.BIOMETRIC_WEAK or
              BiometricManager.Authenticators.DEVICE_CREDENTIAL,
          )
        } else {
          @Suppress("DEPRECATION")
          builder.setDeviceCredentialAllowed(true)
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val callback = object : BiometricPrompt.AuthenticationCallback() {
          override fun onAuthenticationSucceeded(authResult: BiometricPrompt.AuthenticationResult) {
            onSuccess()
          }

          override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            val isUserCancel = errorCode == BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED ||
              errorCode == BiometricPrompt.BIOMETRIC_ERROR_CANCELED
            onError(if (isUserCancel) null else errString.toString())
          }
        }
        builder.build().authenticate(signal, executor, callback)
      }
      if (result.isFailure) {
        onError(result.exceptionOrNull()?.localizedMessage)
        return null
      }
      return signal
    } else {
      val km = activity.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
      @Suppress("DEPRECATION")
      val confirmIntent = km?.createConfirmDeviceCredentialIntent(title, subtitle)
      if (confirmIntent != null) {
        onLaunchLegacyIntent(confirmIntent)
      } else {
        onSuccess()
      }
      return null
    }
  }
}
