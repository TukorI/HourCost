package com.example.ui

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import android.content.res.Resources
import com.example.notifications.CoolOffReminderScheduler
import com.example.widget.CoolOffWidgetProvider
import java.util.Locale

enum class AppLanguage(val tag: String) {
  SYSTEM(""),
  GERMAN("de"),
  ENGLISH("en");

  companion object {
    fun fromTag(tag: String): AppLanguage = entries.firstOrNull {
      it.tag.equals(tag.trim(), ignoreCase = true)
    } ?: SYSTEM
  }
}

object LanguageManager {
  private const val PREFS_NAME = "hourcost_locale"
  private const val KEY_LANGUAGE_TAG = "language_tag"
  private val initialSystemLocale: Locale = Locale.getDefault()

  private fun currentSystemLocale(): Locale {
    val locales = Resources.getSystem().configuration.locales
    return if (!locales.isEmpty) locales[0] else initialSystemLocale
  }

  fun getSavedLanguage(context: Context): AppLanguage {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val localeManager = context.getSystemService(LocaleManager::class.java)
      val appLocales = localeManager?.applicationLocales
      if (appLocales != null && !appLocales.isEmpty) {
        val tag = appLocales[0].language
        return AppLanguage.fromTag(tag)
      }
      return AppLanguage.SYSTEM
    }
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return AppLanguage.fromTag(prefs.getString(KEY_LANGUAGE_TAG, "").orEmpty())
  }

  fun resolveLocale(context: Context): Locale {
    val saved = getSavedLanguage(context)
    return if (saved == AppLanguage.SYSTEM) {
      currentSystemLocale()
    } else {
      Locale.forLanguageTag(saved.tag)
    }
  }

  /**
   * Returns a ConfigurationContext pinned to the user's selected in-app language.
   * Safe to use from applicationContext (ViewModel toasts, WorkManager, AppWidgetProvider)
   * on all API levels, including immediately after switching language on API 33+.
   */
  fun localizedContext(base: Context): Context {
    val targetLocale = resolveLocale(base)
    val config = Configuration(base.resources.configuration)
    config.setLocale(targetLocale)
    return base.createConfigurationContext(config)
  }

  fun wrapContext(base: Context): Context {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
    val targetLocale = resolveLocale(base)
    Locale.setDefault(targetLocale)
    val config = Configuration(base.resources.configuration)
    config.setLocale(targetLocale)
    return base.createConfigurationContext(config)
  }

  fun applyLanguage(activity: Activity, language: AppLanguage) {
    val current = getSavedLanguage(activity)
    if (current == language) return

    activity.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_LANGUAGE_TAG, language.tag)
      .apply()

    val targetLocale = if (language == AppLanguage.SYSTEM) {
      currentSystemLocale()
    } else {
      Locale.forLanguageTag(language.tag)
    }
    Locale.setDefault(targetLocale)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val localeManager = activity.getSystemService(LocaleManager::class.java)
      val list = if (language == AppLanguage.SYSTEM) {
        LocaleList.getEmptyLocaleList()
      } else {
        LocaleList.forLanguageTags(language.tag)
      }
      localeManager?.applicationLocales = list
      CoolOffReminderScheduler.ensureChannel(activity)
      CoolOffWidgetProvider.requestRefresh(activity)
    } else {
      CoolOffReminderScheduler.ensureChannel(activity)
      CoolOffWidgetProvider.requestRefresh(activity)
      activity.recreate()
    }
  }
}
