package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.SupporterThemeStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

private val Context.coolOffDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "cooloff_settings")

data class UserSettings(
  val hourlyWageCents: Long = 1800L,
  val useFreeIncomeMode: Boolean = false,
  val monthlyNetCents: Long = 0L,
  val monthlyFixedCostsCents: Long = 0L,
  val weeklyWorkHours: Double = 40.0,
  val dailyCommuteMinutes: Int = 0,
  val workDaysPerWeek: Int = 5,
  val defaultCooldownHours: Int = 72,
  val currencySymbol: String = "€",
  val savingsGoalName: String = "",
  val savingsGoalCents: Long = 0L,
  val setupBannerDismissed: Boolean = false,
  val discreetMode: Boolean = false,
  val notificationsEnabled: Boolean = true,
  val isSupporter: Boolean = false,
  val themeStyle: SupporterThemeStyle = SupporterThemeStyle.GRAPHITE,
  val budgetMode: Boolean = false,
  val autoCooldownByPrice: Boolean = false,
  val appLockEnabled: Boolean = false,
) {
  val freeMonthlyBudgetCents: Long
    get() = (monthlyNetCents - monthlyFixedCostsCents).coerceAtLeast(0L)
}

class UserSettingsRepository(context: Context) {
  private val appContext: Context = context.applicationContext

  private object Keys {
    val HOURLY_WAGE_CENTS = longPreferencesKey("hourly_wage_cents")
    val USE_FREE_INCOME_MODE = booleanPreferencesKey("use_free_income_mode")
    val MONTHLY_NET_CENTS = longPreferencesKey("monthly_net_cents")
    val MONTHLY_FIXED_COSTS_CENTS = longPreferencesKey("monthly_fixed_costs_cents")
    val WEEKLY_WORK_HOURS_TENTHS = intPreferencesKey("weekly_work_hours_tenths")
    val DAILY_COMMUTE_MINUTES = intPreferencesKey("daily_commute_minutes")
    val WORK_DAYS_PER_WEEK = intPreferencesKey("work_days_per_week")
    val DEFAULT_COOLDOWN_HOURS = intPreferencesKey("default_cooldown_hours")
    val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
    val SAVINGS_GOAL_NAME = stringPreferencesKey("savings_goal_name")
    val SAVINGS_GOAL_CENTS = longPreferencesKey("savings_goal_cents")
    val SETUP_BANNER_DISMISSED = booleanPreferencesKey("setup_banner_dismissed")
    val DISCREET_MODE = booleanPreferencesKey("discreet_mode")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val IS_SUPPORTER = booleanPreferencesKey("is_supporter")
    val THEME_STYLE = stringPreferencesKey("theme_style")
    val BUDGET_MODE = booleanPreferencesKey("budget_mode")
    val AUTO_COOLDOWN_BY_PRICE = booleanPreferencesKey("auto_cooldown_by_price")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
  }

  val settingsFlow: Flow<UserSettings> =
    appContext.coolOffDataStore.data.map { prefs ->
      val isSupporter = prefs[Keys.IS_SUPPORTER] ?: false
      val rawStyle = SupporterThemeStyle.fromRaw(prefs[Keys.THEME_STYLE] ?: "")
      val effectiveStyle = if (rawStyle.requiresSupporter && !isSupporter) {
        SupporterThemeStyle.GRAPHITE
      } else {
        rawStyle
      }
      UserSettings(
        hourlyWageCents = (prefs[Keys.HOURLY_WAGE_CENTS] ?: 1800L).coerceAtLeast(100L),
        useFreeIncomeMode = prefs[Keys.USE_FREE_INCOME_MODE] ?: false,
        monthlyNetCents = (prefs[Keys.MONTHLY_NET_CENTS] ?: 0L).coerceAtLeast(0L),
        monthlyFixedCostsCents = (prefs[Keys.MONTHLY_FIXED_COSTS_CENTS] ?: 0L).coerceAtLeast(0L),
        weeklyWorkHours = ((prefs[Keys.WEEKLY_WORK_HOURS_TENTHS] ?: 400) / 10.0).coerceIn(0.0, 168.0),
        dailyCommuteMinutes = (prefs[Keys.DAILY_COMMUTE_MINUTES] ?: 0).coerceIn(0, 360),
        workDaysPerWeek = (prefs[Keys.WORK_DAYS_PER_WEEK] ?: 5).coerceIn(1, 7),
        defaultCooldownHours = (prefs[Keys.DEFAULT_COOLDOWN_HOURS] ?: 72).coerceIn(1, 720),
        currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "€",
        savingsGoalName = prefs[Keys.SAVINGS_GOAL_NAME] ?: "",
        savingsGoalCents = (prefs[Keys.SAVINGS_GOAL_CENTS] ?: 0L).coerceAtLeast(0L),
        setupBannerDismissed = prefs[Keys.SETUP_BANNER_DISMISSED] ?: false,
        discreetMode = prefs[Keys.DISCREET_MODE] ?: false,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        isSupporter = isSupporter,
        themeStyle = effectiveStyle,
        budgetMode = prefs[Keys.BUDGET_MODE] ?: false,
        autoCooldownByPrice = prefs[Keys.AUTO_COOLDOWN_BY_PRICE] ?: false,
        appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
      )
    }

  suspend fun updateHourlyWageCents(cents: Long) {
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.HOURLY_WAGE_CENTS] = cents.coerceAtLeast(100L)
      prefs[Keys.USE_FREE_INCOME_MODE] = false
      prefs[Keys.BUDGET_MODE] = false
      prefs[Keys.SETUP_BANNER_DISMISSED] = true
    }
  }

  suspend fun updateFreeIncomeProfile(
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
    weeklyWorkHours: Double,
    dailyCommuteMinutes: Int,
    workDaysPerWeek: Int,
    computedHourlyCents: Long,
  ) {
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.USE_FREE_INCOME_MODE] = true
      prefs[Keys.BUDGET_MODE] = false
      prefs[Keys.MONTHLY_NET_CENTS] = monthlyNetCents.coerceAtLeast(0L)
      prefs[Keys.MONTHLY_FIXED_COSTS_CENTS] = monthlyFixedCostsCents.coerceAtLeast(0L)
      prefs[Keys.WEEKLY_WORK_HOURS_TENTHS] = (weeklyWorkHours * 10.0).roundToInt().coerceIn(10, 1680)
      prefs[Keys.DAILY_COMMUTE_MINUTES] = dailyCommuteMinutes.coerceIn(0, 360)
      prefs[Keys.WORK_DAYS_PER_WEEK] = workDaysPerWeek.coerceIn(1, 7)
      prefs[Keys.HOURLY_WAGE_CENTS] = computedHourlyCents.coerceAtLeast(100L)
      prefs[Keys.SETUP_BANNER_DISMISSED] = true
    }
  }

  suspend fun updateBudgetProfile(
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
    equivalentHourlyCents: Long,
  ) {
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.USE_FREE_INCOME_MODE] = true
      prefs[Keys.BUDGET_MODE] = true
      prefs[Keys.MONTHLY_NET_CENTS] = monthlyNetCents.coerceAtLeast(0L)
      prefs[Keys.MONTHLY_FIXED_COSTS_CENTS] = monthlyFixedCostsCents.coerceAtLeast(0L)
      prefs[Keys.WEEKLY_WORK_HOURS_TENTHS] = 0
      prefs[Keys.DAILY_COMMUTE_MINUTES] = 0
      prefs[Keys.HOURLY_WAGE_CENTS] = equivalentHourlyCents.coerceAtLeast(100L)
      prefs[Keys.SETUP_BANNER_DISMISSED] = true
    }
  }

  suspend fun updateDefaultCooldownHours(hours: Int) {
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.DEFAULT_COOLDOWN_HOURS] = hours.coerceIn(1, 720)
    }
  }

  suspend fun setAutoCooldownByPrice(enabled: Boolean) {
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.AUTO_COOLDOWN_BY_PRICE] = enabled
    }
  }

  suspend fun setAppLockEnabled(enabled: Boolean) {
    com.example.ui.AppLockManager.syncLockFlag(appContext, enabled)
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.APP_LOCK_ENABLED] = enabled
    }
  }

  suspend fun updateCurrencySymbol(symbol: String) {
    appContext.coolOffDataStore.edit { prefs -> prefs[Keys.CURRENCY_SYMBOL] = symbol }
  }

  suspend fun updateSavingsGoal(name: String, targetCents: Long) {
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.SAVINGS_GOAL_NAME] = name.trim()
      prefs[Keys.SAVINGS_GOAL_CENTS] = targetCents.coerceAtLeast(0L)
    }
  }

  suspend fun setDiscreetMode(enabled: Boolean) {
    appContext.coolOffDataStore.edit { prefs -> prefs[Keys.DISCREET_MODE] = enabled }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    appContext.coolOffDataStore.edit { prefs -> prefs[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun unlockSupporter() {
    appContext.coolOffDataStore.edit { prefs -> prefs[Keys.IS_SUPPORTER] = true }
  }

  suspend fun updateThemeStyle(style: SupporterThemeStyle) {
    appContext.coolOffDataStore.edit { prefs -> prefs[Keys.THEME_STYLE] = style.name }
  }

  suspend fun dismissSetupBanner() {
    appContext.coolOffDataStore.edit { prefs -> prefs[Keys.SETUP_BANNER_DISMISSED] = true }
  }

  suspend fun restoreSettings(settings: UserSettings) {
    val safeAppLock = settings.appLockEnabled && com.example.ui.AppLockManager.canAuthenticate(appContext)
    com.example.ui.AppLockManager.syncLockFlag(appContext, safeAppLock)
    appContext.coolOffDataStore.edit { prefs ->
      prefs[Keys.HOURLY_WAGE_CENTS] = settings.hourlyWageCents.coerceAtLeast(100L)
      prefs[Keys.USE_FREE_INCOME_MODE] = settings.useFreeIncomeMode
      prefs[Keys.MONTHLY_NET_CENTS] = settings.monthlyNetCents.coerceAtLeast(0L)
      prefs[Keys.MONTHLY_FIXED_COSTS_CENTS] = settings.monthlyFixedCostsCents.coerceAtLeast(0L)
      prefs[Keys.WEEKLY_WORK_HOURS_TENTHS] = (settings.weeklyWorkHours * 10.0).roundToInt().coerceIn(0, 1680)
      prefs[Keys.DAILY_COMMUTE_MINUTES] = settings.dailyCommuteMinutes.coerceIn(0, 360)
      prefs[Keys.WORK_DAYS_PER_WEEK] = settings.workDaysPerWeek.coerceIn(1, 7)
      prefs[Keys.DEFAULT_COOLDOWN_HOURS] = settings.defaultCooldownHours.coerceIn(1, 720)
      prefs[Keys.CURRENCY_SYMBOL] = settings.currencySymbol
      prefs[Keys.SAVINGS_GOAL_NAME] = settings.savingsGoalName
      prefs[Keys.SAVINGS_GOAL_CENTS] = settings.savingsGoalCents.coerceAtLeast(0L)
      prefs[Keys.DISCREET_MODE] = settings.discreetMode
      prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
      prefs[Keys.IS_SUPPORTER] = settings.isSupporter
      prefs[Keys.THEME_STYLE] = settings.themeStyle.name
      prefs[Keys.BUDGET_MODE] = settings.budgetMode
      prefs[Keys.AUTO_COOLDOWN_BY_PRICE] = settings.autoCooldownByPrice
      prefs[Keys.APP_LOCK_ENABLED] = safeAppLock
      prefs[Keys.SETUP_BANNER_DISMISSED] = true
    }
  }
}

class CoolOffRepository(private val dao: CoolOffDao) {
  val allItems: Flow<List<CoolOffItem>> = dao.observeAllItems()

  suspend fun getAllItemsOnce(): List<CoolOffItem> = dao.getAllItemsOnce()

  suspend fun addItem(item: CoolOffItem): Long = dao.insertItem(item)

  suspend fun importItems(items: List<CoolOffItem>): List<Long> =
    dao.insertAll(items)

  suspend fun updateItem(item: CoolOffItem) = dao.updateItem(item)

  suspend fun deleteItem(item: CoolOffItem) = dao.deleteItem(item)

  suspend fun decide(id: Long, status: ItemStatus, nowMillis: Long = System.currentTimeMillis()) {
    dao.updateDecision(id, status.name, if (status == ItemStatus.COOLING) null else nowMillis)
  }

  suspend fun saveReflection(
    id: Long,
    answer: ReflectionAnswer,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    dao.updateReflection(id, answer.name, nowMillis)
  }

  suspend fun restoreCooling(
    id: Long,
    hours: Int,
    nowMillis: Long = System.currentTimeMillis(),
  ) {
    val current = dao.getById(id) ?: return
    val safeHours = hours.coerceIn(1, 720)
    val updated = current.copy(
      status = ItemStatus.COOLING.name,
      decidedAtMillis = null,
      reflectionAnswer = ReflectionAnswer.NONE.name,
      reflectedAtMillis = null,
      createdAtMillis = nowMillis,
      unlockAtMillis = nowMillis + safeHours * 3_600_000L,
      cooldownHours = safeHours,
    )
    dao.updateItem(updated)
  }

  suspend fun extendCooldown(id: Long, extraHours: Int, nowMillis: Long = System.currentTimeMillis()) {
    val current = dao.getById(id) ?: return
    val safeExtra = extraHours.coerceIn(1, 720)
    val alreadyThawed = current.unlockAtMillis <= nowMillis
    val base = maxOf(current.unlockAtMillis, nowMillis)
    val updated = current.copy(
      status = ItemStatus.COOLING.name,
      decidedAtMillis = null,
      reflectionAnswer = ReflectionAnswer.NONE.name,
      reflectedAtMillis = null,
      createdAtMillis = if (alreadyThawed) nowMillis else current.createdAtMillis,
      unlockAtMillis = base + safeExtra * 3_600_000L,
      cooldownHours = if (alreadyThawed) safeExtra else (current.cooldownHours + safeExtra).coerceAtMost(720),
    )
    dao.updateItem(updated)
  }
}
