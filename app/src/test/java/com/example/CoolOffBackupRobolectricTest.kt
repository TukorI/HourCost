package com.example

import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettings
import com.example.domain.CoolOffBackup
import com.example.domain.SupporterThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CoolOffBackupRobolectricTest {

  @Test
  fun jsonBackup_roundTripsItemsAndSettings() {
    val settings = UserSettings(
      hourlyWageCents = 850L,
      useFreeIncomeMode = true,
      monthlyNetCents = 240_000L,
      monthlyFixedCostsCents = 110_000L,
      weeklyWorkHours = 38.5,
      dailyCommuteMinutes = 40,
      workDaysPerWeek = 5,
      savingsGoalName = "Sommerurlaub",
      savingsGoalCents = 100_000L,
      discreetMode = true,
      isSupporter = true,
      themeStyle = SupporterThemeStyle.SAGE,
      autoCooldownByPrice = true,
      appLockEnabled = true,
    )
    val items = listOf(
      CoolOffItem(
        id = 7L,
        title = "Kaffeemühle",
        priceCents = 18_900L,
        status = ItemStatus.SKIPPED.name,
        decidedAtMillis = 1_700_000_000_000L,
        reflectionAnswer = ReflectionAnswer.NO.name,
        isSubscription = true,
      )
    )
    val json = CoolOffBackup.encodeJson(items, settings)
    val decoded = CoolOffBackup.decodeJson(json).getOrThrow()

    assertEquals(850L, decoded.settings?.hourlyWageCents)
    assertEquals("Sommerurlaub", decoded.settings?.savingsGoalName)
    assertEquals(true, decoded.settings?.discreetMode)
    assertEquals(true, decoded.settings?.isSupporter)
    assertEquals(SupporterThemeStyle.SAGE, decoded.settings?.themeStyle)
    assertEquals(true, decoded.settings?.autoCooldownByPrice)
    assertEquals(true, decoded.settings?.appLockEnabled)
    assertEquals(1, decoded.items.size)
    assertEquals(0L, decoded.items.first().id)
    assertEquals("Kaffeemühle", decoded.items.first().title)
    assertEquals(ReflectionAnswer.NO, decoded.items.first().itemReflection)
    assertEquals(true, decoded.items.first().isSubscription)
  }

  @Test
  fun jsonBackup_resetsLockedThemeWhenNotSupporter() {
    val raw = """
      {
        "schemaVersion": 1,
        "settings": {
          "hourlyWageCents": 1800,
          "isSupporter": false,
          "themeStyle": "COBALT"
        },
        "items": []
      }
    """.trimIndent()
    val decoded = CoolOffBackup.decodeJson(raw).getOrThrow()
    assertEquals(false, decoded.settings?.isSupporter)
    assertEquals(SupporterThemeStyle.GRAPHITE, decoded.settings?.themeStyle)
  }

  @Test
  fun jsonBackup_rejectsUnrelatedJsonAndSanitizesCorruptItems() {
    val invalid = CoolOffBackup.decodeJson("""{"hello": "world"}""")
    org.junit.Assert.assertTrue(invalid.isFailure)

    val sanitized = CoolOffBackup.decodeJson(
      """
      {
        "items": [
          {
            "title": "Zu teuer",
            "priceCents": 999999999999
          },
          {
            "title": "Kaputte Zeit",
            "priceCents": 5000,
            "cooldownHours": 24,
            "createdAtMillis": 1700000000000,
            "unlockAtMillis": 1600000000000
          }
        ]
      }
      """.trimIndent(),
    ).getOrThrow()

    assertEquals(1, sanitized.items.size)
    val item = sanitized.items.first()
    assertEquals("Kaputte Zeit", item.title)
    assertEquals(1700000000000L + 24L * 3_600_000L, item.unlockAtMillis)
  }
}
