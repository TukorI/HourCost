package com.example.domain

import com.example.data.CoolOffItem
import java.text.DateFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

import com.example.data.ImpulseCategory

data class SharedPurchaseDraft(
  val title: String = "",
  val priceInput: String = "",
  val url: String = "",
  val suggestedCategory: ImpulseCategory? = null,
  val humorComment: String = "",
  val wasTitleShortened: Boolean = false,
  val missingPriceFromShare: Boolean = false,
)

object CoolOffCalculators {

  private fun isGerman(locale: Locale): Boolean = locale.language.equals("de", ignoreCase = true)

  private val urlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
  private val priceNumberPattern =
    """(?:\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?|\d+(?:[.,](?:\d{1,2}|[-–—]))?)"""
  private val priceRegex = Regex(
    """(?:(?:€|\$|(?<![a-zA-Z])(?:EUR|EURO|USD|CHF)(?![a-zA-Z])|(?<![a-zA-Z])(?:Preis|Price)\s*:)\s*($priceNumberPattern))|(?:($priceNumberPattern)\s*(?:€|\$|(?<![a-zA-Z])(?:EUR|EURO|USD|CHF)(?![a-zA-Z])))""",
    RegexOption.IGNORE_CASE,
  )

  fun formatMoney(
    cents: Long,
    currencySymbol: String,
    locale: Locale = Locale.getDefault(),
  ): String {
    val value = cents / 100.0
    val format = NumberFormat.getNumberInstance(locale).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
    return "${format.format(value)} $currencySymbol"
  }

  fun formatMoneyWholeIfClean(
    cents: Long,
    currencySymbol: String,
    locale: Locale = Locale.getDefault(),
  ): String {
    val format = NumberFormat.getNumberInstance(locale).apply {
      val hasCents = abs(cents % 100L) != 0L
      minimumFractionDigits = if (hasCents) 2 else 0
      maximumFractionDigits = if (hasCents) 2 else 0
    }
    return "${format.format(cents / 100.0)} $currencySymbol"
  }

  fun formatMoneyDiscreet(
    cents: Long,
    currencySymbol: String,
    discreet: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String = if (discreet) "•••• $currencySymbol" else formatMoney(cents, currencySymbol, locale)

  fun formatMoneyWholeDiscreet(
    cents: Long,
    currencySymbol: String,
    discreet: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String = if (discreet) "••• $currencySymbol" else formatMoneyWholeIfClean(cents, currencySymbol, locale)

  fun computeFreeHourlyWageCents(
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
    weeklyWorkHours: Double,
    dailyCommuteMinutes: Int,
    workDaysPerWeek: Int,
  ): Long? {
    if (monthlyNetCents <= 0L || !weeklyWorkHours.isFinite() || weeklyWorkHours <= 0.0 || weeklyWorkHours > 168.0) {
      return null
    }
    val freeMonthly = monthlyNetCents - monthlyFixedCostsCents.coerceAtLeast(0L)
    if (freeMonthly <= 0L) return null
    val safeCommute = dailyCommuteMinutes.coerceIn(0, 360)
    val safeDays = workDaysPerWeek.coerceIn(1, 7)
    val weeklyCommuteHours = (safeCommute * safeDays) / 60.0
    val monthlyTotalHours = (weeklyWorkHours + weeklyCommuteHours) * 4.3333
    if (monthlyTotalHours <= 0.0) return null
    return (freeMonthly / monthlyTotalHours).roundToLong().coerceAtLeast(100L)
  }

  /**
   * For users without hourly work (e.g., students on BAföG, jobseekers/Bürgergeld, allowance).
   * Converts the remaining free monthly budget into an equivalent hourly rate based on 30 days × ~5.33 waking discretionary hours (~160h/month)
   * so existing time comparisons keep working smoothly alongside explicit budget percentages.
   */
  fun computeBudgetEquivalentHourlyCents(
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
  ): Long? {
    val freeMonthly = monthlyNetCents - monthlyFixedCostsCents.coerceAtLeast(0L)
    if (monthlyNetCents <= 0L || freeMonthly <= 0L) return null
    return (freeMonthly / 160.0).roundToLong().coerceAtLeast(100L)
  }

  fun formatBudgetShareHint(
    priceCents: Long,
    freeMonthlyBudgetCents: Long,
    locale: Locale = Locale.getDefault(),
  ): String? {
    if (priceCents <= 0L || freeMonthlyBudgetCents <= 0L) return null
    val pct = (priceCents.toDouble() / freeMonthlyBudgetCents.toDouble()) * 100.0
    val days = (priceCents.toDouble() / (freeMonthlyBudgetCents.toDouble() / 30.0))
    val pctText = if (pct >= 10.0) String.format(locale, "%.0f", pct) else String.format(locale, "%.1f", pct)
    val daysText = String.format(locale, "%.1f", days)
    return if (isGerman(locale)) {
      "$pctText % vom Monatsbudget (≈ $daysText Tage)"
    } else {
      "$pctText% of monthly budget (≈ $daysText days)"
    }
  }

  fun formatBudgetShareCompact(
    priceCents: Long,
    freeMonthlyBudgetCents: Long,
    discreet: Boolean = false,
    locale: Locale = Locale.getDefault(),
  ): String? {
    if (priceCents <= 0L || freeMonthlyBudgetCents <= 0L) return null
    val de = isGerman(locale)
    if (discreet) return if (de) "•• % Budget" else "••% budget"
    val pct = (priceCents.toDouble() / freeMonthlyBudgetCents.toDouble()) * 100.0
    val pctText = if (pct >= 10.0) String.format(locale, "%.0f", pct) else String.format(locale, "%.1f", pct)
    return if (de) "$pctText % Budget" else "$pctText% budget"
  }

  private val dotThousandsRegex = Regex("""^[1-9]\d{0,2}(?:\.\d{3})+$""")
  private val commaThousandsRegex = Regex("""^[1-9]\d{0,2}(?:,\d{3})+$""")
  private val trailingDashCentsRegex = Regex("""[.,][-–—]$""")

  fun parsePriceToCents(raw: String): Long? {
    val cleaned = raw
      .replace("€", "")
      .replace("$", "")
      .replace("EURO", "", ignoreCase = true)
      .replace("EUR", "", ignoreCase = true)
      .replace("USD", "", ignoreCase = true)
      .replace("CHF", "", ignoreCase = true)
      .replace(Regex("""\s+"""), "")
      .trim()
      .replace(trailingDashCentsRegex, "")
    if (cleaned.isEmpty()) return null

    val normalized = when {
      cleaned.contains(",") && cleaned.contains(".") -> {
        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')
        if (lastComma > lastDot) {
          cleaned.replace(".", "").replace(",", ".")
        } else {
          cleaned.replace(",", "")
        }
      }
      dotThousandsRegex.matches(cleaned) -> cleaned.replace(".", "")
      commaThousandsRegex.matches(cleaned) -> cleaned.replace(",", "")
      cleaned.contains(",") -> cleaned.replace(",", ".")
      else -> cleaned
    }
    val parsed = normalized.toDoubleOrNull() ?: return null
    if (!parsed.isFinite() || parsed < 0.0 || parsed > 1_000_000.0) return null
    return (parsed * 100.0).roundToLong()
  }

  fun workMinutesFor(priceCents: Long, hourlyWageCents: Long): Long {
    if (priceCents <= 0L || hourlyWageCents <= 0L) return 0L
    return ((priceCents.toDouble() / hourlyWageCents.toDouble()) * 60.0).roundToLong()
  }

  fun formatWorkTime(
    priceCents: Long,
    hourlyWageCents: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val totalMinutes = workMinutesFor(priceCents, hourlyWageCents)
    val de = isGerman(locale)
    if (totalMinutes <= 0L) return if (de) "0 Min." else "0 min"
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (de) {
      when {
        hours == 0L -> "$mins Min."
        mins == 0L -> "$hours Std."
        else -> "$hours Std. $mins Min."
      }
    } else {
      when {
        hours == 0L -> "$mins min"
        mins == 0L -> "${hours}h"
        else -> "${hours}h ${mins}m"
      }
    }
  }

  fun formatWorkTimeDiscreet(
    priceCents: Long,
    hourlyWageCents: Long,
    discreet: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String = if (discreet) {
    if (isGerman(locale)) "•• Std." else "••h"
  } else {
    formatWorkTime(priceCents, hourlyWageCents, locale)
  }

  fun formatWorkHoursCompact(
    totalMinutes: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    if (totalMinutes <= 0L) return if (isGerman(locale)) "0 Std." else "0h"
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
      hours == 0L -> "${mins}m"
      mins == 0L -> "${hours}h"
      else -> "${hours}h ${mins}m"
    }
  }

  fun formatWorkHoursCompactDiscreet(
    totalMinutes: Long,
    discreet: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String = if (discreet) "••h" else formatWorkHoursCompact(totalMinutes, locale)

  fun formatWorkDaysHint(
    priceCents: Long,
    hourlyWageCents: Long,
    hoursPerWorkDay: Double = 8.0,
    locale: Locale = Locale.getDefault(),
  ): String {
    val safeHoursPerDay = hoursPerWorkDay.coerceIn(1.0, 16.0)
    val hours = workMinutesFor(priceCents, hourlyWageCents) / 60.0
    val days = hours / safeHoursPerDay
    val formatted = String.format(locale, "%.1f", days)
    return if (isGerman(locale)) {
      if (days >= 1.0) "≈ $formatted Arbeitstage" else "≈ ${formatWorkTime(priceCents, hourlyWageCents, locale)} Arbeit"
    } else {
      if (days >= 1.0) "≈ $formatted workdays" else "≈ ${formatWorkTime(priceCents, hourlyWageCents, locale)} of work"
    }
  }

  fun formatWorkDaysOptional(
    priceCents: Long,
    hourlyWageCents: Long,
    hoursPerWorkDay: Double = 8.0,
    locale: Locale = Locale.getDefault(),
  ): String? {
    val safeHoursPerDay = hoursPerWorkDay.coerceIn(1.0, 16.0)
    val hours = workMinutesFor(priceCents, hourlyWageCents) / 60.0
    val days = hours / safeHoursPerDay
    if (days < 1.0) return null
    val formatted = String.format(locale, "%.1f", days)
    return if (isGerman(locale)) "≈ $formatted Arbeitstage" else "≈ $formatted workdays"
  }

  fun normalizeExternalUrl(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase(Locale.ROOT)
    return when {
      lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
      lower.contains("://") || lower.startsWith("javascript:") || lower.startsWith("file:") -> null
      else -> "https://$trimmed"
    }
  }

  fun formatCountdown(remainingMillis: Long): String {
    val clamped = remainingMillis.coerceAtLeast(0L)
    val totalSeconds = clamped / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
  }

  fun formatShortRemaining(
    remainingMillis: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val de = isGerman(locale)
    if (remainingMillis <= 0L) return if (de) "Bereit" else "Ready"
    val totalMinutes = remainingMillis / 60_000L
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val mins = totalMinutes % 60L
    val daySuffix = if (de) "T" else "d"
    return when {
      days > 0L -> "${days}$daySuffix ${hours}h"
      hours > 0L -> "${hours}h ${mins}m"
      else -> "${mins.coerceAtLeast(1L)}m"
    }
  }

  fun coolingProgress(createdAtMillis: Long, unlockAtMillis: Long, nowMillis: Long): Float {
    val duration = (unlockAtMillis - createdAtMillis).coerceAtLeast(1L)
    val elapsed = (nowMillis - createdAtMillis).coerceIn(0L, duration)
    return (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
  }

  fun formatDateShort(
    epochMillis: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val formatter = if (isGerman(locale)) {
      SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    } else {
      DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    }
    return formatter.format(Date(epochMillis))
  }

  private val sharePrefixRegex = Regex(
    """^(?:(?:schau|sieh)\s+dir\s+(?:dieses\s+produkt|das)\s+(?:bei|auf)\s+(?:amazon(?:\.[a-z.]+)?|geizhals(?:\.[a-z.]+)?|idealo(?:\.[a-z.]+)?)\s+an\s*[:!–-]*\s*|check\s+(?:this\s+out|out\s+this\s+product)\s+(?:at|on)\s+amazon\s*[:!–-]*\s*|amazon\.[a-z.]+\s*[:–-]\s*)""",
    RegexOption.IGNORE_CASE,
  )
  private val shareSuffixRegex = Regex(
    """\s*(?:[:|–-]\s*(?:amazon\.[a-z.]+.*|geizhals(?:\s+(?:österreich|deutschland|eu))?(?:\.[a-z.]+)?.*|(?:preisvergleich\s+bei\s+)?idealo\.[a-z.]+.*))$""",
    RegexOption.IGNORE_CASE,
  )
  private val trailingPriceLeadInRegex = Regex(
    """\s+(?:ab|für|nur|preis|bei|from|for)$""",
    RegexOption.IGNORE_CASE,
  )
  private val lowercaseConnectorWords = setOf("und", "mit", "für", "von", "bei", "im", "in", "am", "an", "der", "die", "das", "zu", "zum", "zur", "and", "with", "for", "of", "the")

  fun parseSharedText(
    rawText: String,
    locale: Locale = Locale.getDefault(),
  ): SharedPurchaseDraft {
    val urlMatch = urlRegex.find(rawText)?.value?.trimEnd('.', ',', ';', ')', ']', '>', '"', '\'') ?: ""
    val withoutUrl = if (urlMatch.isNotEmpty()) rawText.replace(urlMatch, "") else rawText
    val priceResult = priceRegex.find(withoutUrl)
    val priceMatch = priceResult?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() } ?: ""
    val withoutPrice = if (priceResult != null) withoutUrl.replaceFirst(priceResult.value, "") else withoutUrl

    var cleanTitle = withoutPrice
      .replace("\n", " ")
      .replace(Regex("""\s+"""), " ")
      .trim()
      .replace(sharePrefixRegex, "")
      .replace(shareSuffixRegex, "")
      .trim('-', '–', '—', '|', ':', '!')
      .trim()

    if (priceResult != null) {
      cleanTitle = cleanTitle.replace(trailingPriceLeadInRegex, "").trim()
    }
    val rawTitleBeforeShorten = cleanTitle
    val shortened = ProductHumor.shortenProductTitle(cleanTitle)
    val wasShortened = shortened.isNotEmpty() && shortened.length + 3 < rawTitleBeforeShorten.length

    val fallbackTitle = if (shortened.isEmpty() && urlMatch.isNotEmpty()) {
      extractTitleFromUrl(urlMatch, locale)
    } else {
      shortened
    }
    val insight = ProductHumor.analyzeProduct(fallbackTitle, urlMatch, locale)
    return SharedPurchaseDraft(
      title = fallbackTitle,
      priceInput = priceMatch,
      url = urlMatch,
      suggestedCategory = if (insight.tag != "generic") insight.category else null,
      humorComment = insight.roast,
      wasTitleShortened = wasShortened,
      missingPriceFromShare = urlMatch.isNotEmpty() && priceMatch.isEmpty(),
    )
  }

  internal fun extractTitleFromUrl(
    url: String,
    locale: Locale = Locale.getDefault(),
  ): String {
    val withoutScheme = url
      .removePrefix("https://")
      .removePrefix("http://")
      .removePrefix("www.")
    val host = withoutScheme.substringBefore('/').substringBefore('?').lowercase(Locale.ROOT)
    val path = withoutScheme.substringAfter('/', "").substringBefore('?').substringBefore('#')
    val segments = path.split('/').filter { it.isNotBlank() }

    val rawSlug: String? = when {
      host.contains("amazon.") -> {
        val dpIdx = segments.indexOfFirst { it.equals("dp", ignoreCase = true) }
        val gpIdx = segments.indexOfFirst { it.equals("gp", ignoreCase = true) }
        val slugCandidate = when {
          dpIdx > 0 -> segments[dpIdx - 1]
          gpIdx > 0 -> segments[gpIdx - 1]
          else -> null
        }
        slugCandidate?.takeIf { !it.equals("product", ignoreCase = true) && it.length > 2 }
      }
      host.contains("geizhals.") -> {
        val productSeg = segments.lastOrNull { it.endsWith(".html", ignoreCase = true) }
        productSeg
          ?.replace(Regex("""-a\d+\.html$""", RegexOption.IGNORE_CASE), "")
          ?.removeSuffix(".html")
          ?.takeIf { it.length > 2 }
      }
      host.contains("idealo.") -> {
        val offersIdx = segments.indexOfFirst { it.equals("OffersOfProduct", ignoreCase = true) }
        val productSeg = if (offersIdx >= 0 && offersIdx + 1 < segments.size) {
          segments[offersIdx + 1]
        } else {
          null
        }
        productSeg
          ?.replace(Regex("""^\d+[_-]+"""), "")
          ?.replace(Regex("""\.html$""", RegexOption.IGNORE_CASE), "")
          ?.takeIf { it.length > 2 }
      }
      else -> null
    }

    if (!rawSlug.isNullOrBlank()) {
      val decoded = runCatching { java.net.URLDecoder.decode(rawSlug, "UTF-8") }.getOrDefault(rawSlug)
      val readable = decoded
        .replace('-', ' ')
        .replace('_', ' ')
        .replace(Regex("""\s+"""), " ")
        .trim()
      if (readable.isNotEmpty()) {
        return readable
          .split(' ')
          .mapIndexed { idx, word ->
            val lower = word.lowercase(locale)
            when {
              word.any { it.isUpperCase() } -> word
              idx > 0 && lower in lowercaseConnectorWords -> lower
              else -> word.replaceFirstChar { it.titlecase(locale) }
            }
          }
          .joinToString(" ")
          .take(80)
      }
    }

    val de = isGerman(locale)
    return when {
      host == "amzn.eu" || host == "amzn.to" || host.contains("amazon.") ->
        if (de) "Amazon-Produkt" else "Amazon item"
      host.contains("geizhals.") || host == "gzhls.at" ->
        if (de) "Geizhals-Produkt" else "Geizhals item"
      host.contains("idealo.") ->
        if (de) "Idealo-Produkt" else "Idealo item"
      else -> host.take(40)
    }
  }

  fun formatCooldownLabel(
    hours: Int,
    locale: Locale = Locale.getDefault(),
  ): String = if (isGerman(locale)) {
    when {
      hours % 24 == 0 && hours >= 96 -> "${hours / 24} Tage"
      else -> "$hours Std."
    }
  } else {
    when {
      hours % 24 == 0 && hours >= 96 -> "${hours / 24} days"
      else -> "${hours}h"
    }
  }

  /**
   * Price-tiered automatic cooldown rule:
   * < 30 -> 24h, < 150 -> 72h, < 500 -> 7 days (168h), >= 500 -> 14 days (336h).
   */
  fun recommendedCooldownHoursForPrice(priceCents: Long): Int = when {
    priceCents < 3_000L -> 24
    priceCents < 15_000L -> 72
    priceCents < 50_000L -> 168
    else -> 336
  }

  fun formatElapsedSinceParked(
    createdAtMillis: Long,
    nowMillis: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val elapsedMillis = (nowMillis - createdAtMillis).coerceAtLeast(0L)
    val totalHours = elapsedMillis / 3_600_000L
    val days = totalHours / 24L
    val de = isGerman(locale)
    return when {
      days >= 2L -> if (de) "vor $days Tagen" else "$days days ago"
      days == 1L -> if (de) "vor 1 Tag" else "1 day ago"
      totalHours >= 1L -> if (de) "vor $totalHours Std." else "${totalHours}h ago"
      else -> if (de) "vor < 1 Std." else "< 1h ago"
    }
  }

  fun buildCsvExport(items: List<CoolOffItem>, hourlyWageCents: Long, currencySymbol: String): String {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val header = "id,title,price,currency,is_subscription,work_minutes,category,mood,status,cooldown_hours,created_at,decided_at,reflection_answer,reflected_at,url,note"
    val rows = items.map { item ->
      val priceDecimal = String.format(Locale.US, "%.2f", item.priceCents / 100.0)
      val mins = workMinutesFor(item.priceCents, hourlyWageCents)
      val created = dateFormat.format(Date(item.createdAtMillis))
      val decided = item.decidedAtMillis?.let { dateFormat.format(Date(it)) } ?: ""
      val reflected = item.reflectedAtMillis?.let { dateFormat.format(Date(it)) } ?: ""
      listOf(
        item.id.toString(),
        csvCell(item.title),
        priceDecimal,
        csvCell(currencySymbol),
        item.isSubscription.toString(),
        mins.toString(),
        item.category,
        item.mood,
        item.status,
        item.cooldownHours.toString(),
        csvCell(created),
        csvCell(decided),
        item.reflectionAnswer,
        csvCell(reflected),
        csvCell(item.sourceUrl),
        csvCell(item.note),
      ).joinToString(",")
    }
    return (listOf(header) + rows).joinToString("\n")
  }

  private fun csvCell(value: String): String {
    val neutralized = if (
      value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')
    ) {
      "'$value"
    } else {
      value
    }
    val escaped = neutralized.replace("\"", "\"\"")
    return "\"$escaped\""
  }
}
