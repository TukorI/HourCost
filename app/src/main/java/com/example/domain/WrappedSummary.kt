package com.example.domain

import com.example.data.CoolOffItem
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.UserSettings
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class WrappedPeriod {
  MONTH,
  YEAR,
  ALL_TIME,
}

data class WrappedSummary(
  val period: WrappedPeriod,
  val periodLabel: String,
  val savedCents: Long,
  val savedMinutes: Long,
  val skippedCount: Int,
  val boughtCount: Int,
  val resistanceRatePercent: Int,
  val bestStreak: Int,
  val topTriggerMood: ImpulseMood?,
  val topSavedCategory: ImpulseCategory?,
  val biggestSkipTitle: String?,
  val biggestSkipCents: Long,
  val co2Kg: Int,
  val plasticGrams: Int,
  val currencySymbol: String,
) {
  val totalDecidedCount: Int
    get() = skippedCount + boughtCount

  companion object {
    fun compute(
      items: List<CoolOffItem>,
      settings: UserSettings,
      period: WrappedPeriod,
      nowMillis: Long = System.currentTimeMillis(),
      locale: Locale = Locale.getDefault(),
    ): WrappedSummary {
      val de = locale.language.equals("de", ignoreCase = true)
      val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
      val targetYear = nowCal.get(Calendar.YEAR)
      val targetMonth = nowCal.get(Calendar.MONTH)

      val periodLabel = when (period) {
        WrappedPeriod.MONTH -> SimpleDateFormat("MMMM yyyy", locale).format(Date(nowMillis))
        WrappedPeriod.YEAR -> targetYear.toString()
        WrappedPeriod.ALL_TIME -> if (de) "Gesamtbilanz" else "All-Time"
      }

      val decidedInPeriod = items
        .filter { it.itemStatus != ItemStatus.COOLING }
        .filter { item ->
          when (period) {
            WrappedPeriod.ALL_TIME -> true
            WrappedPeriod.YEAR -> {
              val cal = Calendar.getInstance().apply {
                timeInMillis = item.decidedAtMillis ?: item.createdAtMillis
              }
              cal.get(Calendar.YEAR) == targetYear
            }
            WrappedPeriod.MONTH -> {
              val cal = Calendar.getInstance().apply {
                timeInMillis = item.decidedAtMillis ?: item.createdAtMillis
              }
              cal.get(Calendar.YEAR) == targetYear && cal.get(Calendar.MONTH) == targetMonth
            }
          }
        }
        .sortedWith(
          compareBy<CoolOffItem> { it.decidedAtMillis ?: it.createdAtMillis }
            .thenBy { it.id },
        )

      val skipped = decidedInPeriod.filter { it.itemStatus == ItemStatus.SKIPPED }
      val bought = decidedInPeriod.filter { it.itemStatus == ItemStatus.BOUGHT }

      val savedCents = skipped.sumOf { it.priceCents }
      val savedMinutes = CoolOffCalculators.workMinutesFor(savedCents, settings.hourlyWageCents)
      val totalDecided = skipped.size + bought.size
      val resistanceRate = if (totalDecided == 0) {
        0
      } else {
        ((skipped.size * 100.0) / totalDecided).roundToInt()
      }

      var bestStreak = 0
      var runningStreak = 0
      for (item in decidedInPeriod) {
        if (item.itemStatus == ItemStatus.SKIPPED) {
          runningStreak += 1
          if (runningStreak > bestStreak) bestStreak = runningStreak
        } else {
          runningStreak = 0
        }
      }

      val topTrigger = decidedInPeriod
        .groupingBy { it.itemMood }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key

      val topSavedCategory = skipped
        .groupBy { it.itemCategory }
        .mapValues { (_, list) -> list.sumOf { it.priceCents } }
        .maxByOrNull { it.value }
        ?.key

      val biggestSkip = skipped.maxByOrNull { it.priceCents }
      val co2Kg = (savedCents / 100.0 * 0.14)
        .roundToInt()
        .coerceAtLeast(if (skipped.isNotEmpty()) 1 else 0)
      val plasticGrams = (skipped.size * 180).coerceAtLeast(0)

      return WrappedSummary(
        period = period,
        periodLabel = periodLabel,
        savedCents = savedCents,
        savedMinutes = savedMinutes,
        skippedCount = skipped.size,
        boughtCount = bought.size,
        resistanceRatePercent = resistanceRate,
        bestStreak = bestStreak,
        topTriggerMood = topTrigger,
        topSavedCategory = topSavedCategory,
        biggestSkipTitle = biggestSkip?.title,
        biggestSkipCents = biggestSkip?.priceCents ?: 0L,
        co2Kg = co2Kg,
        plasticGrams = plasticGrams,
        currencySymbol = settings.currencySymbol,
      )
    }
  }
}
