package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.CoolOffDatabase
import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettingsRepository
import com.example.ui.LanguageManager
import com.example.widget.CoolOffWidgetProvider
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object CoolOffReminderScheduler {
  const val CHANNEL_ID = "cooloff_reminders"
  private const val KEY_ITEM_ID = "item_id"
  private const val KEY_KIND = "kind"
  private const val KIND_UNLOCK = "unlock"
  private const val KIND_REFLECT = "reflect"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val locContext = LanguageManager.localizedContext(context)
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      val channel = NotificationChannel(
        CHANNEL_ID,
        locContext.getString(R.string.notif_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = locContext.getString(R.string.notif_channel_desc)
      }
      manager.createNotificationChannel(channel)
    }
  }

  fun scheduleUnlockReminder(context: Context, itemId: Long, unlockAtMillis: Long) {
    val delayMs = (unlockAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
    val data = Data.Builder()
      .putLong(KEY_ITEM_ID, itemId)
      .putString(KEY_KIND, KIND_UNLOCK)
      .build()
    val request = OneTimeWorkRequestBuilder<CoolOffReminderWorker>()
      .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
      .setInputData(data)
      .build()
    WorkManager.getInstance(context.applicationContext)
      .enqueueUniqueWork("unlock_$itemId", ExistingWorkPolicy.REPLACE, request)
  }

  fun scheduleReflectionReminder(
    context: Context,
    itemId: Long,
    delayMillis: Long = CoolOffItem.REFLECTION_DELAY_MILLIS,
  ) {
    val data = Data.Builder()
      .putLong(KEY_ITEM_ID, itemId)
      .putString(KEY_KIND, KIND_REFLECT)
      .build()
    val request = OneTimeWorkRequestBuilder<CoolOffReminderWorker>()
      .setInitialDelay(delayMillis.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
      .setInputData(data)
      .build()
    WorkManager.getInstance(context.applicationContext)
      .enqueueUniqueWork("reflect_$itemId", ExistingWorkPolicy.REPLACE, request)
  }

  fun cancelForItem(context: Context, itemId: Long) {
    val wm = WorkManager.getInstance(context.applicationContext)
    wm.cancelUniqueWork("unlock_$itemId")
    wm.cancelUniqueWork("reflect_$itemId")
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  internal fun showNotification(
    context: Context,
    notificationId: Int,
    title: String,
    text: String,
    isPrivate: Boolean = false,
    hideContent: Boolean = false,
  ) {
    if (!hasNotificationPermission(context)) return
    ensureChannel(context)
    val locContext = LanguageManager.localizedContext(context)
    val genericTitle = locContext.getString(R.string.app_name)
    val genericBody = locContext.getString(R.string.notif_private_body)
    val displayedTitle = if (hideContent) genericTitle else title
    val displayedText = if (hideContent) genericBody else text

    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val builder = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_cooloff)
      .setContentTitle(displayedTitle)
      .setContentText(displayedText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(displayedText))
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)

    if (isPrivate) {
      val publicNotification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_cooloff)
        .setContentTitle(genericTitle)
        .setContentText(genericBody)
        .setAutoCancel(true)
        .setPriority(NotificationCompat.PRIORITY_DEFAULT)
        .build()
      builder
        .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
        .setPublicVersion(publicNotification)
    }

    val manager = context.getSystemService(NotificationManager::class.java) ?: return
    manager.notify(notificationId, builder.build())
  }
}

class CoolOffReminderWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val itemId = inputData.getLong("item_id", -1L)
    val kind = inputData.getString("kind") ?: return Result.success()
    if (itemId <= 0L) return Result.success()

    val item = CoolOffDatabase.getInstance(applicationContext).coolOffDao().getById(itemId)
      ?: return Result.success()
    val settings = UserSettingsRepository(applicationContext).settingsFlow.first()
    if (!settings.notificationsEnabled) return Result.success()
    val now = System.currentTimeMillis()
    val locContext = LanguageManager.localizedContext(applicationContext)

    val hideContent = settings.discreetMode
    val isPrivate = settings.appLockEnabled || settings.discreetMode

    when (kind) {
      "unlock" -> {
        if (item.itemStatus == ItemStatus.COOLING && (now + 60_000L) >= item.unlockAtMillis) {
          CoolOffWidgetProvider.requestRefresh(applicationContext)
          CoolOffReminderScheduler.showNotification(
            context = applicationContext,
            notificationId = itemId.toInt(),
            title = locContext.getString(R.string.notif_unlock_title, item.title),
            text = locContext.getString(R.string.notif_unlock_body),
            isPrivate = isPrivate,
            hideContent = hideContent,
          )
        }
      }
      "reflect" -> {
        if (
          item.itemStatus != ItemStatus.COOLING &&
          item.itemReflection == ReflectionAnswer.NONE &&
          item.isDueForReflection(now + 60_000L)
        ) {
          val prompt = if (item.itemStatus == ItemStatus.BOUGHT) {
            locContext.getString(R.string.notif_reflect_bought, item.title)
          } else {
            locContext.getString(R.string.notif_reflect_skipped, item.title)
          }
          CoolOffReminderScheduler.showNotification(
            context = applicationContext,
            notificationId = (itemId + 100_000L).toInt(),
            title = locContext.getString(R.string.notif_reflect_title),
            text = prompt,
            isPrivate = isPrivate,
            hideContent = hideContent,
          )
        }
      }
    }
    return Result.success()
  }
}
