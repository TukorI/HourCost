package com.example

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CoolOffDatabase
import com.example.data.CoolOffRepository
import com.example.data.UserSettingsRepository
import com.example.notifications.CoolOffReminderScheduler
import com.example.ui.AppLockManager
import com.example.ui.CoolOffApp
import com.example.ui.CoolOffViewModel
import com.example.ui.LanguageManager
import com.example.ui.components.AppLockOverlay
import com.example.ui.theme.CoolOffTheme
import com.example.widget.CoolOffWidgetProvider

class MainActivity : ComponentActivity() {

  private var isAppLocked by mutableStateOf(false)
  private var lockErrorMessage by mutableStateOf<String?>(null)
  private var backgroundedAtRealtime: Long? = null
  private var isAuthenticating: Boolean = false
  private var authCancellation: CancellationSignal? = null

  private val legacyCredentialLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult(),
  ) { result ->
    isAuthenticating = false
    if (result.resultCode == Activity.RESULT_OK) {
      isAppLocked = false
      lockErrorMessage = null
    }
  }

  override fun attachBaseContext(newBase: Context) {
    super.attachBaseContext(LanguageManager.wrapContext(newBase))
  }

  private val viewModel: CoolOffViewModel by viewModels {
    val db = CoolOffDatabase.getInstance(applicationContext)
    CoolOffViewModel.Factory(
      appContext = applicationContext,
      repository = CoolOffRepository(db.coolOffDao()),
      settingsRepository = UserSettingsRepository(applicationContext),
    )
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    isAppLocked = if (
      savedInstanceState != null &&
      savedInstanceState.getLong(STATE_PROCESS_TOKEN, -1L) == PROCESS_TOKEN
    ) {
      savedInstanceState.getBoolean(STATE_IS_LOCKED, false)
    } else {
      AppLockManager.isLockEnabledFast(this) && AppLockManager.canAuthenticate(this)
    }
    enableEdgeToEdge()
    CoolOffReminderScheduler.ensureChannel(this)
    CoolOffWidgetProvider.requestRefresh(this)
    handleIncomingIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      CoolOffTheme(themeStyle = uiState.settings.themeStyle) {
        if (isAppLocked) {
          AppLockOverlay(
            errorMessage = lockErrorMessage,
            onUnlockClick = { triggerUnlockPrompt() },
          )
        } else {
          CoolOffApp(viewModel = viewModel)
        }
      }
    }
  }

  override fun onSaveInstanceState(outState: Bundle) {
    super.onSaveInstanceState(outState)
    outState.putBoolean(STATE_IS_LOCKED, isAppLocked)
    outState.putLong(STATE_PROCESS_TOKEN, PROCESS_TOKEN)
  }

  override fun onStart() {
    super.onStart()
    val lockActive = AppLockManager.isLockEnabledFast(this) && AppLockManager.canAuthenticate(this)
    if (!lockActive) {
      isAppLocked = false
      lockErrorMessage = null
      backgroundedAtRealtime = null
      return
    }
    val bgAt = backgroundedAtRealtime
    if (bgAt != null && (SystemClock.elapsedRealtime() - bgAt) >= AppLockManager.BACKGROUND_LOCK_GRACE_MILLIS) {
      isAppLocked = true
    }
    backgroundedAtRealtime = null
    if (isAppLocked && !isAuthenticating) {
      window.decorView.post {
        if (isAppLocked && !isAuthenticating && !isFinishing && !isDestroyed) {
          triggerUnlockPrompt()
        }
      }
    }
  }

  override fun onStop() {
    super.onStop()
    if (!isAuthenticating && !isChangingConfigurations && AppLockManager.isLockEnabledFast(this) && AppLockManager.canAuthenticate(this)) {
      if (AppLockManager.isScreenOff(this)) {
        isAppLocked = true
        backgroundedAtRealtime = null
      } else {
        backgroundedAtRealtime = SystemClock.elapsedRealtime()
      }
    }
  }

  override fun onDestroy() {
    authCancellation?.cancel()
    authCancellation = null
    super.onDestroy()
  }

  private fun triggerUnlockPrompt() {
    if (isAuthenticating) return
    isAuthenticating = true
    lockErrorMessage = null
    authCancellation?.cancel()
    authCancellation = AppLockManager.authenticate(
      activity = this,
      title = getString(R.string.lock_prompt_title),
      subtitle = getString(R.string.lock_prompt_subtitle),
      onLaunchLegacyIntent = { legacyIntent ->
        runCatching { legacyCredentialLauncher.launch(legacyIntent) }
          .onFailure {
            isAuthenticating = false
            lockErrorMessage = it.localizedMessage
          }
      },
      onSuccess = {
        isAuthenticating = false
        isAppLocked = false
        lockErrorMessage = null
      },
      onError = { err ->
        isAuthenticating = false
        lockErrorMessage = err
      },
    )
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIncomingIntent(intent)
  }

  private fun handleIncomingIntent(intent: Intent?) {
    if (intent == null) return
    if (intent.action == Intent.ACTION_SEND) {
      val mimeType = intent.type.orEmpty()
      if (mimeType.startsWith("text/") || mimeType.equals("application/json", ignoreCase = true)) {
        val sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT)?.trim().orEmpty()
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val streamUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
          intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
        } else {
          @Suppress("DEPRECATION")
          intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

        val isStructuredFile = mimeType.equals("text/csv", ignoreCase = true) ||
          mimeType.equals("text/comma-separated-values", ignoreCase = true) ||
          mimeType.equals("text/tab-separated-values", ignoreCase = true) ||
          mimeType.equals("application/json", ignoreCase = true)

        if (streamUri != null && (sharedText.isBlank() || isStructuredFile)) {
          val content = runCatching {
            contentResolver.openInputStream(streamUri)?.use { stream ->
              com.example.domain.CartImportParser.readStreamBounded(stream, 512 * 1024)
            }.orEmpty()
          }.getOrNull()
          if (!content.isNullOrBlank()) {
            viewModel.receiveSharedCartContent(content)
          } else {
            val fallback = when {
              sharedSubject.isNotEmpty() && sharedText.isNotEmpty() && !sharedText.contains(sharedSubject, ignoreCase = true) ->
                "$sharedSubject - $sharedText"
              sharedText.isNotEmpty() -> sharedText
              else -> sharedSubject
            }
            if (fallback.isNotBlank()) {
              viewModel.receiveSharedText(fallback)
            }
          }
        } else {
          val combined = when {
            sharedSubject.isNotEmpty() && sharedText.isNotEmpty() && !sharedText.contains(sharedSubject, ignoreCase = true) ->
              "$sharedSubject - $sharedText"
            sharedText.isNotEmpty() -> sharedText
            else -> sharedSubject
          }
          if (combined.isNotBlank()) {
            viewModel.receiveSharedText(combined)
          }
        }
        intent.removeExtra(Intent.EXTRA_SUBJECT)
        intent.removeExtra(Intent.EXTRA_TEXT)
        intent.removeExtra(Intent.EXTRA_STREAM)
        intent.action = Intent.ACTION_MAIN
        return
      }
    }
    if (intent.getBooleanExtra(CoolOffWidgetProvider.EXTRA_OPEN_ADD, false)) {
      viewModel.requestOpenAddFromWidget()
      intent.removeExtra(CoolOffWidgetProvider.EXTRA_OPEN_ADD)
    }
  }

  companion object {
    private const val STATE_IS_LOCKED = "state_is_app_locked"
    private const val STATE_PROCESS_TOKEN = "state_process_token"
    private val PROCESS_TOKEN: Long = System.nanoTime()
  }
}
