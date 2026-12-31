package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.CoolOffDatabase
import com.example.data.ItemStatus
import com.example.data.UserSettingsRepository
import com.example.domain.CoolOffCalculators
import com.example.ui.LanguageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CoolOffWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        updateAllWidgets(context, appWidgetManager, appWidgetIds)
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val EXTRA_OPEN_ADD = "com.example.EXTRA_OPEN_ADD"

    fun requestRefresh(context: Context) {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val component = ComponentName(appContext, CoolOffWidgetProvider::class.java)
      val ids = manager.getAppWidgetIds(component)
      if (ids.isEmpty()) return
      CoroutineScope(Dispatchers.IO).launch {
        runCatching { updateAllWidgets(appContext, manager, ids) }
      }
    }

    private suspend fun updateAllWidgets(
      context: Context,
      manager: AppWidgetManager,
      ids: IntArray,
    ) {
      val locContext = LanguageManager.localizedContext(context)
      val items = CoolOffDatabase.getInstance(context).coolOffDao().getAllItemsOnce()
      val settings = UserSettingsRepository(context).settingsFlow.first()

      val savedCents = items.filter { it.itemStatus == ItemStatus.SKIPPED }.sumOf { it.priceCents }
      val now = System.currentTimeMillis()
      val readyCount = items.count { it.isReady(now) }
      val coolingCount = items.count { it.itemStatus == ItemStatus.COOLING && !it.isReady(now) }

      val hideWidgetAmount = settings.discreetMode || settings.appLockEnabled
      val savedDisplay = CoolOffCalculators.formatMoneyDiscreet(
        savedCents,
        settings.currencySymbol,
        hideWidgetAmount,
      )
      val eyebrowText = locContext.getString(R.string.widget_eyebrow)
      val parkButtonText = locContext.getString(R.string.widget_park_cta)
      val statusLine = when {
        readyCount > 0 && coolingCount > 0 ->
          locContext.getString(R.string.widget_status_ready_and_cooling, readyCount, coolingCount)
        readyCount > 0 ->
          locContext.getString(R.string.widget_status_ready_only, readyCount)
        coolingCount > 0 ->
          locContext.getString(R.string.widget_status_cooling_only, coolingCount)
        else ->
          locContext.getString(R.string.widget_empty_status)
      }

      val openAppIntent = PendingIntent.getActivity(
        context,
        201,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      val quickParkIntent = PendingIntent.getActivity(
        context,
        202,
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
          putExtra(EXTRA_OPEN_ADD, true)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

      ids.forEach { widgetId ->
        val views = RemoteViews(context.packageName, R.layout.widget_cooloff).apply {
          setTextViewText(R.id.widget_eyebrow, eyebrowText)
          setTextViewText(R.id.widget_saved_value, savedDisplay)
          setTextViewText(R.id.widget_status_line, statusLine)
          setTextViewText(R.id.widget_park_button, parkButtonText)
          setOnClickPendingIntent(R.id.widget_root, openAppIntent)
          setOnClickPendingIntent(R.id.widget_park_button, quickParkIntent)
        }
        manager.updateAppWidget(widgetId, views)
      }
    }
  }
}
