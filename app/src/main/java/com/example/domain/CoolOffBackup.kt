package com.example.domain

import com.example.data.CoolOffItem
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettings
import org.json.JSONArray
import org.json.JSONObject

data class CoolOffBackupPayload(
  val settings: UserSettings?,
  val items: List<CoolOffItem>,
)

object CoolOffBackup {
  private const val SCHEMA_VERSION = 1

  fun encodeJson(items: List<CoolOffItem>, settings: UserSettings): String {
    val root = JSONObject().apply {
      put("app", "HourCost")
      put("schemaVersion", SCHEMA_VERSION)
      put("exportedAtMillis", System.currentTimeMillis())
      put(
        "settings",
        JSONObject().apply {
          put("hourlyWageCents", settings.hourlyWageCents)
          put("useFreeIncomeMode", settings.useFreeIncomeMode)
          put("monthlyNetCents", settings.monthlyNetCents)
          put("monthlyFixedCostsCents", settings.monthlyFixedCostsCents)
          put("weeklyWorkHours", settings.weeklyWorkHours)
          put("dailyCommuteMinutes", settings.dailyCommuteMinutes)
          put("workDaysPerWeek", settings.workDaysPerWeek)
          put("defaultCooldownHours", settings.defaultCooldownHours)
          put("currencySymbol", settings.currencySymbol)
          put("savingsGoalName", settings.savingsGoalName)
          put("savingsGoalCents", settings.savingsGoalCents)
          put("discreetMode", settings.discreetMode)
          put("notificationsEnabled", settings.notificationsEnabled)
          put("isSupporter", settings.isSupporter)
          put("themeStyle", settings.themeStyle.name)
          put("budgetMode", settings.budgetMode)
          put("autoCooldownByPrice", settings.autoCooldownByPrice)
          put("appLockEnabled", settings.appLockEnabled)
        },
      )
      put(
        "items",
        JSONArray().apply {
          items.forEach { item ->
            put(
              JSONObject().apply {
                put("title", item.title)
                put("priceCents", item.priceCents)
                put("category", item.category)
                put("mood", item.mood)
                put("note", item.note)
                put("sourceUrl", item.sourceUrl)
                put("cooldownHours", item.cooldownHours)
                put("createdAtMillis", item.createdAtMillis)
                put("unlockAtMillis", item.unlockAtMillis)
                put("status", item.status)
                if (item.decidedAtMillis != null) put("decidedAtMillis", item.decidedAtMillis)
                put("reflectionAnswer", item.reflectionAnswer)
                if (item.reflectedAtMillis != null) put("reflectedAtMillis", item.reflectedAtMillis)
                put("isSubscription", item.isSubscription)
              },
            )
          }
        },
      )
    }
    return root.toString(2)
  }

  fun decodeJson(rawJson: String): Result<CoolOffBackupPayload> = runCatching {
    val root = JSONObject(rawJson)
    require(root.has("items") || root.has("settings")) { "Keine gültige HourCost-Backupdatei" }
    val settingsObj = root.optJSONObject("settings")
    val parsedSettings = settingsObj?.let { s ->
      val parsedIsSupporter = s.optBoolean("isSupporter", false)
      val rawTheme = SupporterThemeStyle.fromRaw(s.optString("themeStyle", ""))
      val safeTheme = if (rawTheme.requiresSupporter && !parsedIsSupporter) {
        SupporterThemeStyle.GRAPHITE
      } else {
        rawTheme
      }
      val rawWeeklyHours = s.optDouble("weeklyWorkHours", 40.0)
      val budgetMode = s.optBoolean("budgetMode", false)
      val minHours = if (budgetMode) 0.0 else 1.0
      val safeWeeklyHours = if (rawWeeklyHours.isFinite()) rawWeeklyHours.coerceIn(minHours, 168.0) else 40.0
      UserSettings(
        hourlyWageCents = s.optLong("hourlyWageCents", 1800L).coerceAtLeast(100L),
        useFreeIncomeMode = s.optBoolean("useFreeIncomeMode", false),
        monthlyNetCents = s.optLong("monthlyNetCents", 0L).coerceAtLeast(0L),
        monthlyFixedCostsCents = s.optLong("monthlyFixedCostsCents", 0L).coerceAtLeast(0L),
        weeklyWorkHours = safeWeeklyHours,
        dailyCommuteMinutes = s.optInt("dailyCommuteMinutes", 0).coerceIn(0, 360),
        workDaysPerWeek = s.optInt("workDaysPerWeek", 5).coerceIn(1, 7),
        defaultCooldownHours = s.optInt("defaultCooldownHours", 72).coerceIn(1, 720),
        currencySymbol = s.optString("currencySymbol", "€").ifBlank { "€" },
        savingsGoalName = s.optString("savingsGoalName", ""),
        savingsGoalCents = s.optLong("savingsGoalCents", 0L).coerceAtLeast(0L),
        setupBannerDismissed = true,
        discreetMode = s.optBoolean("discreetMode", false),
        notificationsEnabled = s.optBoolean("notificationsEnabled", true),
        isSupporter = parsedIsSupporter,
        themeStyle = safeTheme,
        budgetMode = budgetMode,
        autoCooldownByPrice = s.optBoolean("autoCooldownByPrice", false),
        appLockEnabled = s.optBoolean("appLockEnabled", false),
      )
    }

    val itemsArray = root.optJSONArray("items") ?: JSONArray()
    val parsedItems = buildList {
      for (i in 0 until itemsArray.length()) {
        val obj = itemsArray.optJSONObject(i) ?: continue
        val title = obj.optString("title", "").trim()
        val priceCents = obj.optLong("priceCents", 0L)
        if (title.isEmpty() || priceCents <= 0L || priceCents > 100_000_000L) continue
        val created = obj.optLong("createdAtMillis", System.currentTimeMillis()).coerceAtLeast(0L)
        val cooldown = obj.optInt("cooldownHours", 72).coerceIn(1, 720)
        val rawUnlock = obj.optLong("unlockAtMillis", created + cooldown * 3_600_000L)
        val safeUnlock = if (rawUnlock > created) rawUnlock else created + cooldown * 3_600_000L
        val parsedStatus = ItemStatus.fromRaw(obj.optString("status", ""))
        val isCooling = parsedStatus == ItemStatus.COOLING
        val decidedAt = if (!isCooling && obj.has("decidedAtMillis") && !obj.isNull("decidedAtMillis")) {
          obj.optLong("decidedAtMillis")
        } else {
          null
        }
        val parsedReflection = if (isCooling) {
          ReflectionAnswer.NONE
        } else {
          ReflectionAnswer.fromRaw(obj.optString("reflectionAnswer", ""))
        }
        val reflectedAt = if (
          !isCooling &&
          parsedReflection != ReflectionAnswer.NONE &&
          obj.has("reflectedAtMillis") &&
          !obj.isNull("reflectedAtMillis")
        ) {
          obj.optLong("reflectedAtMillis")
        } else {
          null
        }
        add(
          CoolOffItem(
            id = 0L, // Generate fresh local ID to avoid colliding with existing items on import
            title = title,
            priceCents = priceCents,
            category = ImpulseCategory.fromRaw(obj.optString("category", "")).name,
            mood = ImpulseMood.fromRaw(obj.optString("mood", "")).name,
            note = obj.optString("note", ""),
            sourceUrl = obj.optString("sourceUrl", ""),
            cooldownHours = cooldown,
            createdAtMillis = created,
            unlockAtMillis = safeUnlock,
            status = parsedStatus.name,
            decidedAtMillis = decidedAt,
            reflectionAnswer = parsedReflection.name,
            reflectedAtMillis = reflectedAt,
            isSubscription = obj.optBoolean("isSubscription", false),
          ),
        )
      }
    }

    CoolOffBackupPayload(settings = parsedSettings, items = parsedItems)
  }

  fun filterNewItems(
    imported: List<CoolOffItem>,
    existing: List<CoolOffItem>,
  ): List<CoolOffItem> {
    val seenKeys = existing.mapTo(mutableSetOf()) { dedupKey(it) }
    val uniqueNew = mutableListOf<CoolOffItem>()
    for (item in imported) {
      val key = dedupKey(item)
      if (seenKeys.add(key)) {
        uniqueNew.add(item)
      }
    }
    return uniqueNew
  }

  private fun dedupKey(item: CoolOffItem): String =
    "${item.title.trim().lowercase(java.util.Locale.ROOT)}|${item.priceCents}|${item.createdAtMillis}|${item.status}"
}
