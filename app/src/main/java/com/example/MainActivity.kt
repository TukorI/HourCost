package com.example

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
import com.example.ui.theme.CoolOffTheme
import com.example.widget.CoolOffWidgetProvider

class MainActivity : ComponentActivity() {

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
    if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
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
      }
      intent.removeExtra(Intent.EXTRA_SUBJECT)
      intent.removeExtra(Intent.EXTRA_TEXT)
      intent.action = Intent.ACTION_MAIN
      return
    }
    if (intent.getBooleanExtra(CoolOffWidgetProvider.EXTRA_OPEN_ADD, false)) {
      viewModel.requestOpenAddFromWidget()
      intent.removeExtra(CoolOffWidgetProvider.EXTRA_OPEN_ADD)
    }
  }
}
