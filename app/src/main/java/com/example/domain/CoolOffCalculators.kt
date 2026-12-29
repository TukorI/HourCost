package com.example.domain

import com.example.data.CoolOffItem
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

data class SharedPurchaseDraft(
  val title: String = "",
  val priceInput: String = "",
  val url: String = "",
)

object CoolOffCalculators {

  private val urlRegex = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
  private val priceNumberPattern =
    """(?:\d{1,3}(?:[.,]\d{3})+(?:[.,]\d{1,2})?|\d+(?:[.,]\d{1,2})?)"""
  private val priceRegex = Regex(
    """(?:(?:€|EUR|\$|CHF)\s*($priceNumberPattern))|(?:($priceNumberPattern)\s*(?:€|EUR|\$|CHF))""",
    RegexOption.IGNORE_CASE,
  )

  fun formatMoney(cents: Long, currencySymbol: String): String {
    val value = cents / 100.0
    val format = NumberFormat.getNumberInstance(Locale.GERMANY).apply {
      minimumFractionDigits = 2
      maximumFractionDigits = 2
    }
    return "${format.format(value)} $currencySymbol"
  }

  fun formatMoneyWholeIfClean(cents: Long, currencySymbol: String): String {
    val format = NumberFormat.getNumberInstance(Locale.GERMANY).apply {
      val hasCents = abs(cents % 100L) != 0L
      minimumFractionDigits = if (hasCents) 2 else 0
      maximumFractionDigits = if (hasCents) 2 else 0
    }
    return "${format.format(cents / 100.0)} $currencySymbol"
  }

  fun formatMoneyDiscreet(cents: Long, currencySymbol: String, discreet: Boolean): String =
    if (discreet) "•••• $currencySymbol" else formatMoney(cents, currencySymbol)

  fun formatMoneyWholeDiscreet(cents: Long, currencySymbol: String, discreet: Boolean): String =
    if (discreet) "••• $currencySymbol" else formatMoneyWholeIfClean(cents, currencySymbol)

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

  private val dotThousandsRegex = Regex("""^[1-9]\d{0,2}(?:\.\d{3})+$""")
  private val commaThousandsRegex = Regex("""^[1-9]\d{0,2}(?:,\d{3})+$""")
  private val trailingDashCentsRegex = Regex("""[.,][-–—]$""")

  fun parsePriceToCents(raw: String): Long? {
    val cleaned = raw
      .replace("€", "")
      .replace("CHF", "")
      .replace("$", "")
      .replace("EUR", "", ignoreCase = true)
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

  fun formatWorkTime(priceCents: Long, hourlyWageCents: Long): String {
    val totalMinutes = workMinutesFor(priceCents, hourlyWageCents)
    if (totalMinutes <= 0L) return "0 Min."
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
      hours == 0L -> "$mins Min."
      mins == 0L -> "$hours Std."
      else -> "$hours Std. $mins Min."
    }
  }

  fun formatWorkTimeDiscreet(priceCents: Long, hourlyWageCents: Long, discreet: Boolean): String =
    if (discreet) "•• Std." else formatWorkTime(priceCents, hourlyWageCents)

  fun formatWorkHoursCompact(totalMinutes: Long): String {
    if (totalMinutes <= 0L) return "0 Std."
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
      hours == 0L -> "${mins}m"
      mins == 0L -> "${hours}h"
      else -> "${hours}h ${mins}m"
    }
  }

  fun formatWorkHoursCompactDiscreet(totalMinutes: Long, discreet: Boolean): String =
    if (discreet) "••h" else formatWorkHoursCompact(totalMinutes)

  fun formatWorkDaysHint(
    priceCents: Long,
    hourlyWageCents: Long,
    hoursPerWorkDay: Double = 8.0,
  ): String {
    val safeHoursPerDay = hoursPerWorkDay.coerceIn(1.0, 16.0)
    val hours = workMinutesFor(priceCents, hourlyWageCents) / 60.0
    val days = hours / safeHoursPerDay
    val formatted = String.format(Locale.GERMANY, "%.1f", days)
    return if (days >= 1.0) "≈ $formatted Arbeitstage" else "≈ ${formatWorkTime(priceCents, hourlyWageCents)} Arbeit"
  }

  fun formatWorkDaysOptional(
    priceCents: Long,
    hourlyWageCents: Long,
    hoursPerWorkDay: Double = 8.0,
  ): String? {
    val safeHoursPerDay = hoursPerWorkDay.coerceIn(1.0, 16.0)
    val hours = workMinutesFor(priceCents, hourlyWageCents) / 60.0
    val days = hours / safeHoursPerDay
    if (days < 1.0) return null
    val formatted = String.format(Locale.GERMANY, "%.1f", days)
    return "≈ $formatted Arbeitstage"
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

  fun formatShortRemaining(remainingMillis: Long): String {
    if (remainingMillis <= 0L) return "Bereit"
    val totalMinutes = remainingMillis / 60_000L
    val days = totalMinutes / (24L * 60L)
    val hours = (totalMinutes % (24L * 60L)) / 60L
    val mins = totalMinutes % 60L
    return when {
      days > 0L -> "${days}T ${hours}h"
      hours > 0L -> "${hours}h ${mins}m"
      else -> "${mins.coerceAtLeast(1L)}m"
    }
  }

  fun coolingProgress(createdAtMillis: Long, unlockAtMillis: Long, nowMillis: Long): Float {
    val duration = (unlockAtMillis - createdAtMillis).coerceAtLeast(1L)
    val elapsed = (nowMillis - createdAtMillis).coerceIn(0L, duration)
    return (elapsed.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
  }

  fun formatDateShort(epochMillis: Long): String {
    val formatter = SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY)
    return formatter.format(Date(epochMillis))
  }

  fun parseSharedText(rawText: String): SharedPurchaseDraft {
    val urlMatch = urlRegex.find(rawText)?.value?.trimEnd('.', ',', ';', ')') ?: ""
    val withoutUrl = if (urlMatch.isNotEmpty()) rawText.replace(urlMatch, "") else rawText
    val priceResult = priceRegex.find(withoutUrl)
    val priceMatch = priceResult?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() } ?: ""
    val withoutPrice = if (priceResult != null) withoutUrl.replace(priceResult.value, "") else withoutUrl
    val cleanTitle = withoutPrice
      .replace("\n", " ")
      .replace(Regex("""\s+"""), " ")
      .trim()
      .trim('-', '–', '|', ':')
      .trim()
      .take(80)

    val fallbackTitle = if (cleanTitle.isEmpty() && urlMatch.isNotEmpty()) {
      urlMatch
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .substringBefore('/')
        .take(40)
    } else {
      cleanTitle
    }
    return SharedPurchaseDraft(title = fallbackTitle, priceInput = priceMatch, url = urlMatch)
  }

  fun formatCooldownLabel(hours: Int): String = when {
    hours % 24 == 0 && hours >= 48 -> "${hours / 24} Tage"
    hours == 24 -> "24 Std."
    else -> "$hours Std."
  }

  fun buildCsvExport(items: List<CoolOffItem>, hourlyWageCents: Long, currencySymbol: String): String {
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val header = "id,title,price,currency,work_minutes,category,mood,status,cooldown_hours,created_at,decided_at,reflection_answer,reflected_at,url,note"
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
