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

  @Test
  fun parsePriceToCents_handlesEuroUsdAndCompactBudgetFormatting() {
    assertEquals(7990L, CoolOffCalculators.parsePriceToCents("79,90 Euro"))
    assertEquals(7990L, CoolOffCalculators.parsePriceToCents("79,90 EURO"))
    assertEquals(2999L, CoolOffCalculators.parsePriceToCents("29.99 USD"))
    assertEquals(4500L, CoolOffCalculators.parsePriceToCents("45 chf"))

    assertEquals("25 % Budget", CoolOffCalculators.formatBudgetShareCompact(10_000L, 40_000L, discreet = false, locale = Locale.GERMANY))
    assertEquals("25% budget", CoolOffCalculators.formatBudgetShareCompact(10_000L, 40_000L, discreet = false, locale = Locale.US))
    assertEquals("•• % Budget", CoolOffCalculators.formatBudgetShareCompact(10_000L, 40_000L, discreet = true, locale = Locale.GERMANY))
    assertNull(CoolOffCalculators.formatBudgetShareCompact(10_000L, 0L, discreet = false, locale = Locale.GERMANY))
  }

  @Test
  fun productHumor_avoidsSubstringFalsePositivesAndRespectsSpecificRuleOrder() {
    val suitcase = com.example.domain.ProductHumor.analyzeProduct("Samsonite Suitcase", "", Locale.US)
    assertEquals("bag", suitcase.tag)
    assertEquals(com.example.data.ImpulseCategory.MODE, suitcase.category)

    val switchOled = com.example.domain.ProductHumor.analyzeProduct("Nintendo Switch OLED", "", Locale.GERMANY)
    assertEquals("gaming", switchOled.tag)
    assertEquals(com.example.data.ImpulseCategory.HOBBY, switchOled.category)

    val networkSwitch = com.example.domain.ProductHumor.analyzeProduct("TP-Link 8-Port Network Switch", "", Locale.US)
    assertEquals("gadget", networkSwitch.tag)
    assertEquals(com.example.data.ImpulseCategory.TECH, networkSwitch.category)
    assertFalse(networkSwitch.roast.contains("€"))

    val tripod = com.example.domain.ProductHumor.analyzeProduct("Water Resistant Content Creator Tripod", "", Locale.US)
    assertTrue(tripod.tag != "fitness")

    val ergonomicThing = com.example.domain.ProductHumor.analyzeProduct("Praktischer Magnetischer Halter", "", Locale.GERMANY)
    assertTrue(ergonomicThing.tag != "decor")

    val coatedPan = com.example.domain.ProductHumor.analyzeProduct("Non-Stick Coated Cast Iron Pan", "", Locale.US)
    assertTrue(coatedPan.tag != "clothing")
  }

  @Test
  fun cartImportParser_handlesDualSalePricesUrlBeforeTitleAndCsvFooter() {
    val saleLine = "Sony WH-1000XM5 249,00 € 399,00 €"
    val saleResult = com.example.domain.CartImportParser.parse(saleLine, Locale.GERMANY)
    assertEquals(1, saleResult.items.size)
    assertEquals(24900L, saleResult.items[0].totalPriceCents)
    assertFalse(saleResult.items[0].title.contains("399"))

    val urlFirst = """
      https://shop.de/sony-xm5
      Sony WH-1000XM5
      279,00 €
    """.trimIndent()
    val urlFirstResult = com.example.domain.CartImportParser.parse(urlFirst, Locale.GERMANY)
    assertEquals(1, urlFirstResult.items.size)
    assertEquals("https://shop.de/sony-xm5", urlFirstResult.items[0].url)
    assertEquals(27900L, urlFirstResult.items[0].totalPriceCents)

    val csvWithFooter = """
      Produkt;Preis
      Kaffeemühle;49,90 €
      Milchkanne;19,90 €
      Hinweis: Alle Preise inkl. MwSt.
    """.trimIndent()
    val csvResult = com.example.domain.CartImportParser.parse(csvWithFooter, Locale.GERMANY)
    assertEquals(com.example.domain.CartImportFormat.CSV, csvResult.format)
    assertEquals(2, csvResult.items.size)
  }

  @Test
  fun recommendedCooldownHoursForPrice_appliesPriceTiers() {
    assertEquals(24, CoolOffCalculators.recommendedCooldownHoursForPrice(999L))
    assertEquals(24, CoolOffCalculators.recommendedCooldownHoursForPrice(2_999L))
    assertEquals(72, CoolOffCalculators.recommendedCooldownHoursForPrice(3_000L))
    assertEquals(72, CoolOffCalculators.recommendedCooldownHoursForPrice(14_999L))
    assertEquals(168, CoolOffCalculators.recommendedCooldownHoursForPrice(15_000L))
    assertEquals(168, CoolOffCalculators.recommendedCooldownHoursForPrice(49_999L))
    assertEquals(336, CoolOffCalculators.recommendedCooldownHoursForPrice(50_000L))
    assertEquals(336, CoolOffCalculators.recommendedCooldownHoursForPrice(250_000L))
  }

  @Test
  fun formatElapsedSinceParked_formatsHoursAndDaysInDeAndEn() {
    val base = 1_700_000_000_000L
    assertEquals("vor < 1 Std.", CoolOffCalculators.formatElapsedSinceParked(base, base + 20 * 60_000L, Locale.GERMANY))
    assertEquals("< 1h ago", CoolOffCalculators.formatElapsedSinceParked(base, base + 20 * 60_000L, Locale.US))
    assertEquals("vor 5 Std.", CoolOffCalculators.formatElapsedSinceParked(base, base + 5 * 3_600_000L, Locale.GERMANY))
    assertEquals("5h ago", CoolOffCalculators.formatElapsedSinceParked(base, base + 5 * 3_600_000L, Locale.US))
    assertEquals("vor 1 Tag", CoolOffCalculators.formatElapsedSinceParked(base, base + 24 * 3_600_000L, Locale.GERMANY))
    assertEquals("1 day ago", CoolOffCalculators.formatElapsedSinceParked(base, base + 24 * 3_600_000L, Locale.US))
    assertEquals("vor 4 Tagen", CoolOffCalculators.formatElapsedSinceParked(base, base + 96 * 3_600_000L, Locale.GERMANY))
    assertEquals("4 days ago", CoolOffCalculators.formatElapsedSinceParked(base, base + 96 * 3_600_000L, Locale.US))
  }

  @Test
  fun wrappedSummary_computesPeriodMetricsBestStreakAndBiggestSkip() {
    val cal = java.util.Calendar.getInstance()
    cal.set(2026, java.util.Calendar.DECEMBER, 15, 12, 0, 0)
    val dec2026 = cal.timeInMillis
    cal.set(2026, java.util.Calendar.NOVEMBER, 10, 12, 0, 0)
    val nov2026 = cal.timeInMillis
    cal.set(2025, java.util.Calendar.JUNE, 5, 12, 0, 0)
    val jun2025 = cal.timeInMillis

    val items = listOf(
      CoolOffItem(
        id = 1L,
        title = "Old Headphones",
        priceCents = 25_000L,
        category = com.example.data.ImpulseCategory.TECH.name,
        mood = com.example.data.ImpulseMood.ANGEBOT.name,
        status = ItemStatus.SKIPPED.name,
        createdAtMillis = jun2025,
        decidedAtMillis = jun2025,
      ),
      CoolOffItem(
        id = 2L,
        title = "Impulse Jacket",
        priceCents = 9_000L,
        category = com.example.data.ImpulseCategory.MODE.name,
        mood = com.example.data.ImpulseMood.STRESS.name,
        status = ItemStatus.BOUGHT.name,
        createdAtMillis = nov2026,
        decidedAtMillis = nov2026,
      ),
      CoolOffItem(
        id = 3L,
        title = "Espresso Grinder",
        priceCents = 18_000L,
        category = com.example.data.ImpulseCategory.HOME.name,
        mood = com.example.data.ImpulseMood.ANGEBOT.name,
        status = ItemStatus.SKIPPED.name,
        createdAtMillis = dec2026 - 86_400_000L,
        decidedAtMillis = dec2026 - 86_400_000L,
      ),
      CoolOffItem(
        id = 4L,
        title = "Mechanical Keyboard",
        priceCents = 12_000L,
        category = com.example.data.ImpulseCategory.TECH.name,
        mood = com.example.data.ImpulseMood.NEUGIER.name,
        status = ItemStatus.SKIPPED.name,
        createdAtMillis = dec2026,
        decidedAtMillis = dec2026,
      ),
      CoolOffItem(
        id = 5L,
        title = "Still Cooling Watch",
        priceCents = 40_000L,
        status = ItemStatus.COOLING.name,
        createdAtMillis = dec2026,
      ),
    )
    val settings = com.example.data.UserSettings(hourlyWageCents = 2_000L, currencySymbol = "€")

    val monthWrap = com.example.domain.WrappedSummary.compute(
      items = items,
      settings = settings,
      period = com.example.domain.WrappedPeriod.MONTH,
      nowMillis = dec2026,
      locale = Locale.GERMANY,
    )
    assertEquals(2, monthWrap.skippedCount)
    assertEquals(0, monthWrap.boughtCount)
    assertEquals(30_000L, monthWrap.savedCents)
    assertEquals(900L, monthWrap.savedMinutes)
    assertEquals(100, monthWrap.resistanceRatePercent)
    assertEquals(2, monthWrap.bestStreak)
    assertEquals("Espresso Grinder", monthWrap.biggestSkipTitle)
    assertEquals(18_000L, monthWrap.biggestSkipCents)

    val yearWrap = com.example.domain.WrappedSummary.compute(
      items = items,
      settings = settings,
      period = com.example.domain.WrappedPeriod.YEAR,
      nowMillis = dec2026,
      locale = Locale.US,
    )
    assertEquals(2, yearWrap.skippedCount)
    assertEquals(1, yearWrap.boughtCount)
    assertEquals(67, yearWrap.resistanceRatePercent)
    assertEquals(2, yearWrap.bestStreak)
    assertEquals("2026", yearWrap.periodLabel)

    val allWrap = com.example.domain.WrappedSummary.compute(
      items = items,
      settings = settings,
      period = com.example.domain.WrappedPeriod.ALL_TIME,
      nowMillis = dec2026,
      locale = Locale.US,
    )
    assertEquals(3, allWrap.skippedCount)
    assertEquals(1, allWrap.boughtCount)
    assertEquals(55_000L, allWrap.savedCents)
    assertEquals(75, allWrap.resistanceRatePercent)
    assertEquals("Old Headphones", allWrap.biggestSkipTitle)
    assertEquals(com.example.data.ImpulseMood.ANGEBOT, allWrap.topTriggerMood)
  }

  @Test
  fun productHumor_categorizesAccessoriesBooksAndAvoidsAdditionalFalsePositives() {
    val phoneCase = com.example.domain.ProductHumor.analyzeProduct("iPhone 15 Hülle", "", Locale.GERMANY)
    assertEquals("gadget_accessory", phoneCase.tag)
    assertEquals(com.example.data.ImpulseCategory.TECH, phoneCase.category)

    val airpodsCase = com.example.domain.ProductHumor.analyzeProduct("AirPods Case Leder", "", Locale.US)
    assertEquals("gadget_accessory", airpodsCase.tag)
    assertEquals(com.example.data.ImpulseCategory.TECH, airpodsCase.category)

    val screenProtector = com.example.domain.ProductHumor.analyzeProduct("Galaxy S24 Schutzfolie", "", Locale.GERMANY)
    assertEquals("gadget_accessory", screenProtector.tag)
    assertEquals(com.example.data.ImpulseCategory.TECH, screenProtector.category)

    val paperback = com.example.domain.ProductHumor.analyzeProduct("Taschenbuch Roman", "", Locale.GERMANY)
    assertEquals("book", paperback.tag)
    assertEquals(com.example.data.ImpulseCategory.HOBBY, paperback.category)

    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Schallplatte Vinyl", "", Locale.GERMANY).tag != "clothing")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Lichtschalter", "", Locale.GERMANY).tag != "clothing")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Komposter Garten", "", Locale.GERMANY).tag != "decor")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Romantik Kerze", "", Locale.GERMANY).tag != "book")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Laser Entfernungsmesser", "", Locale.GERMANY).tag != "kitchen")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Schuhregal Holz", "", Locale.GERMANY).tag != "shoes")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Nike Hoodie", "", Locale.US).tag != "shoes")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Adidas Rucksack", "", Locale.GERMANY).tag != "shoes")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Fahrradmantel 28 Zoll", "", Locale.GERMANY).tag != "clothing")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("Eiscreme Maschine", "", Locale.GERMANY).tag != "beauty")
    assertTrue(com.example.domain.ProductHumor.analyzeProduct("LED Controller", "", Locale.US).tag != "gaming")

    val watchDe = com.example.domain.ProductHumor.analyzeProduct("Apple Watch Series 10", "", Locale.GERMANY)
    assertFalse(watchDe.roast.contains("€"))
    val gadgetDe = com.example.domain.ProductHumor.analyzeProduct("USB-C Dockingstation", "", Locale.GERMANY)
    assertFalse(gadgetDe.roast.contains("€"))
  }

  @Test
  fun cartImportParser_keepsTaxNoteRowsProductNamesFixesCentsAndResetsPendingQty() {
    val csvWithTaxCol = """
      Artikel;Preis;Hinweis
      "Steuer-Software 2026";39,99 €;inkl. MwSt.
      "Rabatt-Bundle USB Kabel";14,99 €;19% VAT
      Gesamtsumme;54,98 €;
    """.trimIndent()
    val csvResult = com.example.domain.CartImportParser.parse(csvWithTaxCol, Locale.GERMANY)
    assertEquals(com.example.domain.CartImportFormat.CSV, csvResult.format)
    assertEquals(2, csvResult.items.size)
    assertEquals("Steuer-Software 2026", csvResult.items[0].title)
    assertEquals("Rabatt-Bundle USB Kabel", csvResult.items[1].title)

    val jsonCents = """
      {
        "items": [
          {"title": "Valid Item", "price_cents": "1999.00", "quantity": 1},
          {"title": "Negative Refund", "price_cents": -500, "quantity": 1}
        ]
      }
    """.trimIndent()
    val jsonResult = com.example.domain.CartImportParser.parse(jsonCents, Locale.US)
    assertEquals(com.example.domain.CartImportFormat.JSON, jsonResult.format)
    assertEquals(2, jsonResult.items.size)
    assertEquals(1999L, jsonResult.items[0].totalPriceCents)
    assertTrue(jsonResult.items[0].selected)
    assertEquals(0L, jsonResult.items[1].totalPriceCents)
    assertFalse(jsonResult.items[1].selected)

    val abandonedQty = """
      3x
      1x Maus 19,90 €
    """.trimIndent()
    val qtyResult = com.example.domain.CartImportParser.parse(abandonedQty, Locale.GERMANY)
    assertEquals(1, qtyResult.items.size)
    assertEquals(1, qtyResult.items[0].quantity)
    assertEquals(1990L, qtyResult.items[0].totalPriceCents)
  }

  @Test
  fun uiStateTopTriggerMood_matchesWrappedSummaryOnDecidedItemsAndFallsBackWhenEmpty() {
    val decidedAndCooling = listOf(
      CoolOffItem(id = 1L, title = "A", priceCents = 1000L, mood = com.example.data.ImpulseMood.STRESS.name, status = ItemStatus.SKIPPED.name),
      CoolOffItem(id = 2L, title = "B", priceCents = 1000L, mood = com.example.data.ImpulseMood.ANGEBOT.name, status = ItemStatus.COOLING.name),
      CoolOffItem(id = 3L, title = "C", priceCents = 1000L, mood = com.example.data.ImpulseMood.ANGEBOT.name, status = ItemStatus.COOLING.name),
    )
    val state = com.example.ui.CoolOffUiState(items = decidedAndCooling)
    val wrapped = com.example.domain.WrappedSummary.compute(
      items = decidedAndCooling,
      settings = state.settings,
      period = com.example.domain.WrappedPeriod.ALL_TIME,
    )
    assertEquals(wrapped.topTriggerMood, state.topTriggerMood)
    assertEquals(com.example.data.ImpulseMood.STRESS, state.topTriggerMood)

    val coolingOnly = listOf(
      CoolOffItem(id = 1L, title = "X", priceCents = 1000L, mood = com.example.data.ImpulseMood.BELOHNUNG.name, status = ItemStatus.COOLING.name),
    )
    val coolingOnlyState = com.example.ui.CoolOffUiState(items = coolingOnly)
    assertEquals(com.example.data.ImpulseMood.BELOHNUNG, coolingOnlyState.topTriggerMood)
  }
}
