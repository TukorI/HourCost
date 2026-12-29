package com.example

import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.domain.CoolOffCalculators
import com.example.domain.SatireCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class CoolOffCalculatorsTest {

  @Test
  fun parsePriceToCents_handlesGermanAndUsFormats() {
    assertEquals(12990L, CoolOffCalculators.parsePriceToCents("129,90"))
    assertEquals(12990L, CoolOffCalculators.parsePriceToCents("€ 129.90"))
    assertEquals(12990L, CoolOffCalculators.parsePriceToCents("129,90\u00A0€"))
    assertEquals(124950L, CoolOffCalculators.parsePriceToCents("1.249,50 €"))
    assertEquals(120000L, CoolOffCalculators.parsePriceToCents("1.200"))
    assertEquals(1250000L, CoolOffCalculators.parsePriceToCents("12.500 €"))
    assertEquals(120000L, CoolOffCalculators.parsePriceToCents("1,200"))
    assertEquals(50L, CoolOffCalculators.parsePriceToCents("0.500"))
    assertEquals(25L, CoolOffCalculators.parsePriceToCents("0,250"))
    assertEquals(4900L, CoolOffCalculators.parsePriceToCents("49,-"))
    assertEquals(4900L, CoolOffCalculators.parsePriceToCents("49,– €"))
    assertEquals(4900L, CoolOffCalculators.parsePriceToCents("49"))
    assertEquals(null, CoolOffCalculators.parsePriceToCents(""))
  }

  @Test
  fun formatWorkTime_calculatesCorrectHoursAndMinutesInGermanAndEnglish() {
    assertEquals("5 Std.", CoolOffCalculators.formatWorkTime(9_000L, 1_800L, Locale.GERMANY))
    assertEquals("1 Std. 30 Min.", CoolOffCalculators.formatWorkTime(2_700L, 1_800L, Locale.GERMANY))
    assertEquals("30 Min.", CoolOffCalculators.formatWorkTime(900L, 1_800L, Locale.GERMANY))

    assertEquals("5h", CoolOffCalculators.formatWorkTime(9_000L, 1_800L, Locale.US))
    assertEquals("1h 30m", CoolOffCalculators.formatWorkTime(2_700L, 1_800L, Locale.US))
    assertEquals("30 min", CoolOffCalculators.formatWorkTime(900L, 1_800L, Locale.US))
  }

  @Test
  fun formatCooldownLabel_supports14And30DaysInGermanAndEnglish() {
    assertEquals("24 Std.", CoolOffCalculators.formatCooldownLabel(24, Locale.GERMANY))
    assertEquals("72 Std.", CoolOffCalculators.formatCooldownLabel(72, Locale.GERMANY))
    assertEquals("7 Tage", CoolOffCalculators.formatCooldownLabel(168, Locale.GERMANY))
    assertEquals("14 Tage", CoolOffCalculators.formatCooldownLabel(336, Locale.GERMANY))
    assertEquals("30 Tage", CoolOffCalculators.formatCooldownLabel(720, Locale.GERMANY))

    assertEquals("24h", CoolOffCalculators.formatCooldownLabel(24, Locale.US))
    assertEquals("72h", CoolOffCalculators.formatCooldownLabel(72, Locale.US))
    assertEquals("7 days", CoolOffCalculators.formatCooldownLabel(168, Locale.US))
    assertEquals("14 days", CoolOffCalculators.formatCooldownLabel(336, Locale.US))
    assertEquals("30 days", CoolOffCalculators.formatCooldownLabel(720, Locale.US))
  }

  @Test
  fun subscriptionItem_computesMonthlyPriceAndRoast() {
    val sub = CoolOffItem(
      id = 1L,
      title = "Streaming Bundle",
      priceCents = 1499L * 12L,
      isSubscription = true,
    )
    assertEquals(17988L, sub.priceCents)
    assertEquals(1499L, sub.monthlyPriceCents)
    assertTrue(SatireCopy.workTimeRoast(600L, isSubscription = true, locale = Locale.GERMANY).contains("Jahr"))
    assertTrue(SatireCopy.workTimeRoast(600L, isSubscription = true, locale = Locale.US).contains("year"))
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

    assertNull(
      CoolOffCalculators.computeFreeHourlyWageCents(
        monthlyNetCents = 250_000L,
        monthlyFixedCostsCents = 100_000L,
        weeklyWorkHours = 200.0,
        dailyCommuteMinutes = 0,
        workDaysPerWeek = 5,
      )
    )
  }

  @Test
  fun normalizeExternalUrl_addsHttpsAndBlocksUnsafeSchemes() {
    assertEquals("https://example.com/item", CoolOffCalculators.normalizeExternalUrl("example.com/item"))
    assertEquals("https://shop.de/a", CoolOffCalculators.normalizeExternalUrl("https://shop.de/a"))
    assertNull(CoolOffCalculators.normalizeExternalUrl("javascript:alert(1)"))
    assertNull(CoolOffCalculators.normalizeExternalUrl("file:///etc/passwd"))
    assertNull(CoolOffCalculators.normalizeExternalUrl("   "))
  }

  @Test
  fun uiStateStats_roundAccuratelyAndIncludeBoughtTriggers() {
    val items = listOf(
      CoolOffItem(id = 1L, title = "A", priceCents = 100L, mood = com.example.data.ImpulseMood.NEUGIER.name, status = ItemStatus.SKIPPED.name),
      CoolOffItem(id = 2L, title = "B", priceCents = 100L, mood = com.example.data.ImpulseMood.ANGEBOT.name, status = ItemStatus.SKIPPED.name),
      CoolOffItem(id = 3L, title = "C", priceCents = 100L, mood = com.example.data.ImpulseMood.ANGEBOT.name, status = ItemStatus.BOUGHT.name),
    )
    val state = com.example.ui.CoolOffUiState(
      items = items,
      settings = com.example.data.UserSettings(hourlyWageCents = 1800L),
    )
    assertEquals(67, state.resistanceRatePercent)
    assertEquals(com.example.data.ImpulseMood.ANGEBOT, state.topTriggerMood)
    assertEquals(7L, state.totalSavedMinutes)
  }

  @Test
  fun discreetMode_masksMonetaryAmounts() {
    assertEquals("•••• €", CoolOffCalculators.formatMoneyDiscreet(12_990L, "€", discreet = true, locale = Locale.GERMANY))
    assertEquals("129,90 €", CoolOffCalculators.formatMoneyDiscreet(12_990L, "€", discreet = false, locale = Locale.GERMANY))
    assertEquals("129.90 $", CoolOffCalculators.formatMoneyDiscreet(12_990L, "$", discreet = false, locale = Locale.US))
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

    val thousandsDraft = CoolOffCalculators.parseSharedText(
      "MacBook Air 1.299 € https://shop.example/macbook"
    )
    assertEquals("MacBook Air", thousandsDraft.title)
    assertEquals("1.299", thousandsDraft.priceInput)
    assertEquals(129900L, CoolOffCalculators.parsePriceToCents(thousandsDraft.priceInput))

    val urlPriceDraft = CoolOffCalculators.parseSharedText(
      "Kaffeekanne https://shop.example/search?q=999EUR 39,90 €"
    )
    assertEquals("39,90", urlPriceDraft.priceInput)
    assertEquals("https://shop.example/search?q=999EUR", urlPriceDraft.url)
  }

  @Test
  fun parseSharedText_handlesAmazonGeizhalsAndIdealoLinks() {
    val amazonApp = CoolOffCalculators.parseSharedText(
      "Schau dir dieses Produkt bei Amazon an: Sony WH-1000XM5 Kopfhörer https://amzn.eu/d/01abcDEF"
    )
    assertEquals("Sony WH-1000XM5 Kopfhörer", amazonApp.title)
    assertEquals("https://amzn.eu/d/01abcDEF", amazonApp.url)

    val amazonBrowser = CoolOffCalculators.parseSharedText(
      "Anker 737 Powerbank : Amazon.de: Elektronik & Foto - https://www.amazon.de/dp/B09VPHVT2Z"
    )
    assertEquals("Anker 737 Powerbank", amazonBrowser.title)

    val amazonUrlOnly = CoolOffCalculators.parseSharedText(
      "https://www.amazon.de/Sony-WH-1000XM5-Kabellose-Kopfh%C3%B6rer/dp/B09XS7JWHH/ref=sr_1_3"
    )
    assertEquals("Sony WH 1000XM5 Kabellose Kopfhörer", amazonUrlOnly.title)

    val amazonShortOnlyDe = CoolOffCalculators.parseSharedText("https://amzn.eu/d/01abcDEF", Locale.GERMANY)
    assertEquals("Amazon-Produkt", amazonShortOnlyDe.title)

    val amazonShortOnlyEn = CoolOffCalculators.parseSharedText("https://amzn.eu/d/01abcDEF", Locale.US)
    assertEquals("Amazon item", amazonShortOnlyEn.title)

    val geizhalsShare = CoolOffCalculators.parseSharedText(
      "Apple MacBook Air 13\" M3 ab € 1.099,00 | Geizhals Österreich https://geizhals.at/apple-macbook-air-13-m3-a3136723.html"
    )
    assertEquals("Apple MacBook Air 13\" M3", geizhalsShare.title)
    assertEquals("1.099,00", geizhalsShare.priceInput)
    assertEquals("https://geizhals.at/apple-macbook-air-13-m3-a3136723.html", geizhalsShare.url)

    val geizhalsUrlOnly = CoolOffCalculators.parseSharedText(
      "https://geizhals.de/sony-wh-1000xm5-schwarz-a2732848.html"
    )
    assertEquals("Sony Wh 1000xm5 Schwarz", geizhalsUrlOnly.title)

    val idealoShare = CoolOffCalculators.parseSharedText(
      "Sony WH-1000XM5 ab 279,00 € | Preisvergleich bei idealo.de https://www.idealo.de/preisvergleich/OffersOfProduct/201944835_-wh-1000xm5-sony.html"
    )
    assertEquals("Sony WH-1000XM5", idealoShare.title)
    assertEquals("279,00", idealoShare.priceInput)

    val idealoUrlOnly = CoolOffCalculators.parseSharedText(
      "https://www.idealo.at/preisvergleich/OffersOfProduct/201944835_-wh-1000xm5-sony.html"
    )
    assertEquals("Wh 1000xm5 Sony", idealoUrlOnly.title)
  }

  @Test
  fun discreetMode_masksWorkTimeAndHours() {
    assertEquals("•• Std.", CoolOffCalculators.formatWorkTimeDiscreet(9_000L, 1_800L, discreet = true, locale = Locale.GERMANY))
    assertEquals("5 Std.", CoolOffCalculators.formatWorkTimeDiscreet(9_000L, 1_800L, discreet = false, locale = Locale.GERMANY))
    assertEquals("••h", CoolOffCalculators.formatWorkTimeDiscreet(9_000L, 1_800L, discreet = true, locale = Locale.US))
    assertEquals("5h", CoolOffCalculators.formatWorkTimeDiscreet(9_000L, 1_800L, discreet = false, locale = Locale.US))
    assertEquals("••h", CoolOffCalculators.formatWorkHoursCompactDiscreet(120L, discreet = true))
  }

  @Test
  fun backupFilterNewItems_preventsDuplicateImports() {
    val existing = listOf(
      CoolOffItem(id = 1L, title = "Kopfhörer", priceCents = 19900L, createdAtMillis = 1000L, status = ItemStatus.SKIPPED.name),
    )
    val imported = listOf(
      CoolOffItem(id = 0L, title = " kopfhörer ", priceCents = 19900L, createdAtMillis = 1000L, status = ItemStatus.SKIPPED.name),
      CoolOffItem(id = 0L, title = "Rucksack", priceCents = 8900L, createdAtMillis = 2000L, status = ItemStatus.COOLING.name),
      CoolOffItem(id = 0L, title = "Rucksack", priceCents = 8900L, createdAtMillis = 2000L, status = ItemStatus.COOLING.name),
    )
    val unique = com.example.domain.CoolOffBackup.filterNewItems(imported, existing)
    assertEquals(1, unique.size)
    assertEquals("Rucksack", unique.first().title)
  }

  @Test
  fun buildCsvExport_escapesQuotesNeutralizesFormulasAndIncludesSubscriptionAndReflection() {
    val items = listOf(
      CoolOffItem(
        id = 1L,
        title = "Lampe \"Nord\"",
        priceCents = 4500L,
        isSubscription = true,
        note = "-30% Rabatt =SUM(A1)",
        reflectionAnswer = ReflectionAnswer.NO.name,
        createdAtMillis = 1_700_000_000_000L,
      )
    )
    val csv = CoolOffCalculators.buildCsvExport(items, 1800L, "€")
    assertTrue(csv.startsWith("id,title,price,currency,is_subscription"))
    assertTrue(csv.contains(",true,"))
    assertTrue(csv.contains("reflection_answer,reflected_at"))
    assertTrue(csv.contains("\"Lampe \"\"Nord\"\"\""))
    assertTrue(csv.contains("\"'-30% Rabatt =SUM(A1)\""))
    assertTrue(csv.contains(",NO,"))
    assertTrue(csv.contains("150"))
  }

  @Test
  fun productHumor_shortensNoisyAmazonTitleAndGeneratesRoasts() {
    val noisy = "Sony WH-1000XM5 Kabellose Noise-Cancelling Over-Ear-Kopfhörer, bis zu 30 Stunden Akkulaufzeit, Bluetooth, Schwarz, inkl. Case | Amazon.de https://amzn.eu/d/01abcDEF"
    val draft = CoolOffCalculators.parseSharedText(noisy, Locale.GERMANY)
    assertTrue(draft.wasTitleShortened)
    assertTrue(draft.missingPriceFromShare)
    assertTrue(draft.title.length <= 46)
    assertEquals(com.example.data.ImpulseCategory.TECH, draft.suggestedCategory)
    assertTrue(draft.humorComment.contains("Kopfhörer"))

    val sneakers = com.example.domain.ProductHumor.analyzeProduct("Nike Air Max Sneaker", "", Locale.US)
    assertEquals(com.example.data.ImpulseCategory.MODE, sneakers.category)
    assertTrue(sneakers.roast.contains("shoes"))

    val lego = com.example.domain.ProductHumor.analyzeProduct("LEGO Star Wars Set", "", Locale.GERMANY)
    assertEquals(com.example.data.ImpulseCategory.HOBBY, lego.category)
    assertTrue(lego.roast.contains("Bauen"))
  }

  @Test
  fun partTimeTenHoursAndBudgetMode_calculateAccurately() {
    val partTimeWage = CoolOffCalculators.computeFreeHourlyWageCents(
      monthlyNetCents = 90_000L,
      monthlyFixedCostsCents = 45_000L,
      weeklyWorkHours = 10.0,
      dailyCommuteMinutes = 30,
      workDaysPerWeek = 2,
    )
    assertEquals(944L, partTimeWage)

    val budgetHourly = CoolOffCalculators.computeBudgetEquivalentHourlyCents(
      monthlyNetCents = 56_300L,
      monthlyFixedCostsCents = 15_000L,
    )
    assertEquals(258L, budgetHourly)

    val hintDe = CoolOffCalculators.formatBudgetShareHint(10_325L, 41_300L, Locale.GERMANY)
    assertEquals("25 % vom Monatsbudget (≈ 7,5 Tage)", hintDe)

    val hintEn = CoolOffCalculators.formatBudgetShareHint(10_325L, 41_300L, Locale.US)
    assertEquals("25% of monthly budget (≈ 7.5 days)", hintEn)

    assertNull(CoolOffCalculators.computeBudgetEquivalentHourlyCents(50_000L, 60_000L))
  }

  @Test
  fun parseSharedText_handlesAdditionalPriceFormats() {
    val euroWord = CoolOffCalculators.parseSharedText("Kaffeemaschine 79,90 Euro https://shop.de/kaffee")
    assertEquals("79,90", euroWord.priceInput)
    assertFalse(euroWord.missingPriceFromShare)

    val dashCents = CoolOffCalculators.parseSharedText("Buch Preis: 24,- € https://shop.de/buch")
    assertEquals("24,-", dashCents.priceInput)
    assertEquals(2400L, CoolOffCalculators.parsePriceToCents(dashCents.priceInput))
  }

  @Test
  fun cartImportParser_parsesCsvWithSemicolonAndQuantities() {
    val csv = """
      Produktname;Menge;Einzelpreis;URL
      "Sony WH-1000XM5 Kopfhörer, schwarz";1;279,00 €;https://shop.de/xm5
      "USB-C Kabel";2;12,50 €;https://shop.de/cable
      Gesamtsumme;;304,00 €;
    """.trimIndent()
    val result = com.example.domain.CartImportParser.parse(csv, Locale.GERMANY)
    assertEquals(com.example.domain.CartImportFormat.CSV, result.format)
    assertEquals(2, result.items.size)
    assertEquals(27900L, result.items[0].totalPriceCents)
    assertEquals(com.example.data.ImpulseCategory.TECH, result.items[0].category)
    assertEquals(2, result.items[1].quantity)
    assertEquals(2500L, result.items[1].totalPriceCents)
  }

  @Test
  fun cartImportParser_parsesJsonIncludingShopifyCents() {
    val shopifyJson = """
      {
        "items": [
          {
            "product_title": "Nike Air Max Sneaker",
            "quantity": 1,
            "final_price": 13999,
            "final_line_price": 13999,
            "url": "https://store.example/sneaker"
          },
          {
            "product_title": "Coffee Mug",
            "quantity": 2,
            "final_price": 1500,
            "final_line_price": 3000
          }
        ]
      }
    """.trimIndent()
    val result = com.example.domain.CartImportParser.parse(shopifyJson, Locale.US)
    assertEquals(com.example.domain.CartImportFormat.JSON, result.format)
    assertEquals(2, result.items.size)
    assertEquals(13999L, result.items[0].totalPriceCents)
    assertEquals(com.example.data.ImpulseCategory.MODE, result.items[0].category)
    assertEquals(2, result.items[1].quantity)
    assertEquals(3000L, result.items[1].totalPriceCents)
  }

  @Test
  fun cartImportParser_parsesCopiedTextAndMultilineCart() {
    val pasted = """
      2x Logitech G Pro Wireless - 119,90 € https://shop.de/mouse
      Espresso Tasse
      19,50 €
      Zwischensumme: 259,30 €
    """.trimIndent()
    val result = com.example.domain.CartImportParser.parse(pasted, Locale.GERMANY)
    assertEquals(com.example.domain.CartImportFormat.TEXT, result.format)
    assertEquals(2, result.items.size)
    assertEquals(2, result.items[0].quantity)
    assertEquals(23980L, result.items[0].totalPriceCents)
    assertEquals(1950L, result.items[1].totalPriceCents)
    assertTrue(com.example.domain.CartImportParser.isLikelyCartShare(pasted, Locale.GERMANY))
  }

  @Test
  fun cartImportParser_readStreamBounded_capsOutput() {
    val payload = "A".repeat(200)
    val bounded = com.example.domain.CartImportParser.readStreamBounded(
      payload.byteInputStream(Charsets.UTF_8),
      maxBytes = 64,
    )
    assertEquals(64, bounded.length)
  }

  @Test
  fun cartImportParser_handlesCurrencyWordBoundariesCsvSubstringsAndTrailingCommas() {
    val shared = CoolOffCalculators.parseSharedText("Europapier 12 https://shop.de/block")
    assertEquals("", shared.priceInput)
    assertTrue(shared.missingPriceFromShare)

    val csv = """
      Bezeichnung;Stückzahl;Einzelpreis (inkl. MwSt.)
      "Kaffeemühle";2;45,50 €
    """.trimIndent()
    val csvResult = com.example.domain.CartImportParser.parse(csv, Locale.GERMANY)
    assertEquals(com.example.domain.CartImportFormat.CSV, csvResult.format)
    assertEquals(1, csvResult.items.size)
    assertEquals(2, csvResult.items[0].quantity)
    assertEquals(9100L, csvResult.items[0].totalPriceCents)

    val json = """
      {
        "items": [
          {"name": "Desk Lamp", "price": "39.99", "qty": 1,},
        ],
      }
    """.trimIndent()
    val jsonResult = com.example.domain.CartImportParser.parse(json, Locale.US)
    assertEquals(com.example.domain.CartImportFormat.JSON, jsonResult.format)
    assertEquals(1, jsonResult.items.size)
    assertEquals(3999L, jsonResult.items[0].totalPriceCents)

    val freeText = "Europapier 12\nUSB Hub 29,99 EUR"
    val textResult = com.example.domain.CartImportParser.parse(freeText, Locale.GERMANY)
    assertEquals(1, textResult.items.size)
    assertEquals(2999L, textResult.items[0].totalPriceCents)
  }
}
