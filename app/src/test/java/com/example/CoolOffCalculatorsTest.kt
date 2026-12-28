package com.example

import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.domain.CoolOffCalculators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoolOffCalculatorsTest {

  @Test
  fun parsePriceToCents_handlesGermanAndUsFormats() {
    assertEquals(12990L, CoolOffCalculators.parsePriceToCents("129,90"))
    assertEquals(12990L, CoolOffCalculators.parsePriceToCents("€ 129.90"))
    assertEquals(12990L, CoolOffCalculators.parsePriceToCents("129,90\u00A0€"))
    assertEquals(124950L, CoolOffCalculators.parsePriceToCents("1.249,50 €"))
    assertEquals(4900L, CoolOffCalculators.parsePriceToCents("49"))
    assertEquals(null, CoolOffCalculators.parsePriceToCents(""))
  }

  @Test
  fun formatWorkTime_calculatesCorrectHoursAndMinutes() {
    assertEquals("5 Std.", CoolOffCalculators.formatWorkTime(9_000L, 1_800L))
    assertEquals("1 Std. 30 Min.", CoolOffCalculators.formatWorkTime(2_700L, 1_800L))
    assertEquals("30 Min.", CoolOffCalculators.formatWorkTime(900L, 1_800L))
  }

  @Test
  fun computeFreeHourlyWage_accountsForFixedCostsAndCommute() {
    val freeWage = CoolOffCalculators.computeFreeHourlyWageCents(
      monthlyNetCents = 250_000L,
      monthlyFixedCostsCents = 120_000L,
      weeklyWorkHours = 40.0,
      dailyCommuteMinutes = 60,
      workDaysPerWeek = 5,
    )
    assertEquals(667L, freeWage)

    assertNull(
      CoolOffCalculators.computeFreeHourlyWageCents(
        monthlyNetCents = 150_000L,
        monthlyFixedCostsCents = 160_000L,
        weeklyWorkHours = 40.0,
        dailyCommuteMinutes = 0,
        workDaysPerWeek = 5,
      )
    )
  }

  @Test
  fun discreetMode_masksMonetaryAmounts() {
    assertEquals("•••• €", CoolOffCalculators.formatMoneyDiscreet(12_990L, "€", discreet = true))
    assertEquals("129,90 €", CoolOffCalculators.formatMoneyDiscreet(12_990L, "€", discreet = false))
    assertEquals("••• €", CoolOffCalculators.formatMoneyWholeDiscreet(12_000L, "€", discreet = true))
  }

  @Test
  fun isDueForReflection_triggersOnlyAfterSevenDaysWithoutAnswer() {
    val decidedAt = 1_700_000_000_000L
    val skippedItem = CoolOffItem(
      id = 1L,
      title = "Jacke",
      priceCents = 9900L,
      status = ItemStatus.SKIPPED.name,
      decidedAtMillis = decidedAt,
    )
    assertFalse(skippedItem.isDueForReflection(decidedAt + 6L * 24L * 3_600_000L))
    assertTrue(skippedItem.isDueForReflection(decidedAt + 7L * 24L * 3_600_000L))
    assertFalse(
      skippedItem.copy(reflectionAnswer = ReflectionAnswer.NO.name)
        .isDueForReflection(decidedAt + 10L * 24L * 3_600_000L)
    )
  }

  @Test
  fun parseSharedText_extractsTitlePriceAndUrl() {
    val draft = CoolOffCalculators.parseSharedText(
      "Sony WH-1000XM5 Kopfhörer - 279,00 € https://example.com/sony-xm5"
    )
    assertEquals("Sony WH-1000XM5 Kopfhörer", draft.title)
    assertEquals("279,00", draft.priceInput)
    assertEquals("https://example.com/sony-xm5", draft.url)

    val prefixDraft = CoolOffCalculators.parseSharedText(
      "Espresso Tasse € 24,50 https://shop.example/mug"
    )
    assertEquals("Espresso Tasse", prefixDraft.title)
    assertEquals("24,50", prefixDraft.priceInput)
    assertEquals("https://shop.example/mug", prefixDraft.url)
  }

  @Test
  fun buildCsvExport_escapesQuotesAndIncludesHeader() {
    val items = listOf(
      CoolOffItem(
        id = 1L,
        title = "Lampe \"Nord\"",
        priceCents = 4500L,
        note = "Brauche ich sie?",
        createdAtMillis = 1_700_000_000_000L,
      )
    )
    val csv = CoolOffCalculators.buildCsvExport(items, 1800L, "€")
    assertTrue(csv.startsWith("id,title,price,currency"))
    assertTrue(csv.contains("\"Lampe \"\"Nord\"\"\""))
    assertTrue(csv.contains("150"))
  }
}
