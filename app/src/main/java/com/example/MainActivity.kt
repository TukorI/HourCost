package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.CoolOffDatabase
import com.example.data.CoolOffRepository
import com.example.data.UserSettingsRepository
import com.example.notifications.CoolOffReminderScheduler
import com.example.ui.CoolOffApp
import com.example.ui.CoolOffViewModel
import com.example.ui.LanguageManager
import com.example.ui.theme.CoolOffTheme
import com.example.widget.CoolOffWidgetProvider

class MainActivity : ComponentActivity() {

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
    enableEdgeToEdge()
    CoolOffReminderScheduler.ensureChannel(this)
    handleIncomingIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()
      CoolOffTheme(themeStyle = uiState.settings.themeStyle) {
        CoolOffApp(viewModel = viewModel)
      }
    }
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
        val combined = when {
          sharedSubject.isNotEmpty() && sharedText.isNotEmpty() && !sharedText.contains(sharedSubject, ignoreCase = true) ->
            "$sharedSubject - $sharedText"
          sharedText.isNotEmpty() -> sharedText
          else -> sharedSubject
        }
        if (combined.isNotBlank()) {
          viewModel.receiveSharedText(combined)
        } else {
          val streamUri = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, android.net.Uri::class.java)
          } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
          }
          if (streamUri != null) {
            runCatching {
              contentResolver.openInputStream(streamUri)?.use { stream ->
                com.example.domain.CartImportParser.readStreamBounded(stream, 512 * 1024)
              }.orEmpty()
            }.getOrNull()?.takeIf { it.isNotBlank() }?.let { content ->
              viewModel.receiveSharedCartContent(content)
            }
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
}
