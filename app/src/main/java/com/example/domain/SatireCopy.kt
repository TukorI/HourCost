package com.example.domain

import java.util.Locale

object SatireCopy {

  private fun isGerman(locale: Locale): Boolean = locale.language.equals("de", ignoreCase = true)

  fun workTimeRoast(
    workMinutes: Long,
    isSubscription: Boolean = false,
    locale: Locale = Locale.getDefault(),
  ): String {
    if (isGerman(locale)) {
      if (isSubscription) {
        return when {
          workMinutes <= 0L -> "Gratis-Probeabo? Der Klassiker vor der vergessenen Kündigung."
          workMinutes <= 180L -> "Klingt monatlich winzig – frisst aber jedes Jahr still deine Lebenszeit."
          workMinutes <= 960L -> "Ein ganzes Abo-Jahr kostet dich mehr als nur Kleingeld. Wirklich jeden Monat wert?"
          else -> "Abo-Falle erkannt: Jedes Jahr ein kleiner Kurzurlaub – nur für wiederkehrende Abbuchungen."
        }
      }
      return when {
        workMinutes <= 0L -> "Gratis? Da steckt bestimmt irgendwo ein Abo dahinter."
        workMinutes < 30L -> "Klingt harmlos – genau so füllen sich Schubladen mit Kleinkram."
        workMinutes <= 120L -> "So lange arbeitest du dafür. Der Dopamin-Kick hält etwa 4 Minuten."
        workMinutes <= 480L -> "Ein halber bis ganzer Arbeitstag im Tausch gegen ein Paket an der Tür."
        workMinutes <= 1440L -> "Mehrere Tage deines Lebens für etwas, das „jetzt aber wirklich“ alles ändert."
        else -> "Dafür schuftest du eine kleine Ewigkeit. Werbe-Algorithmen applaudieren bereits."
      }
    } else {
      if (isSubscription) {
        return when {
          workMinutes <= 0L -> "Free trial? Classic trap right before you forget to cancel."
          workMinutes <= 180L -> "Looks tiny per month — quietly eats your life hours every single year."
          workMinutes <= 960L -> "A full year of recurring charges adds up fast. Worth it every month?"
          else -> "Subscription trap alert: a mini vacation's worth of work hours every year."
        }
      }
      return when {
        workMinutes <= 0L -> "Free? There is definitely a subscription hiding somewhere."
        workMinutes < 30L -> "Sounds harmless — that's how junk drawers are born."
        workMinutes <= 120L -> "That's how long you work for it. The dopamine hit lasts about 4 minutes."
        workMinutes <= 480L -> "Half to a full workday traded for a cardboard box at your door."
        workMinutes <= 1440L -> "Multiple days of your life for something that will “totally change everything”."
        else -> "You'll grind an eternity for this. Ad algorithms are already applauding."
      }
    }
  }

  fun heroSubtitle(
    totalSavedMinutes: Long,
    discreetMode: Boolean,
    locale: Locale = Locale.getDefault(),
  ): String = if (isGerman(locale)) {
    when {
      discreetMode -> "Inkognito aktiv · Niemand sieht, wie vernünftig du bist."
      totalSavedMinutes > 0L ->
        "= ${CoolOffCalculators.formatWorkHoursCompact(totalSavedMinutes, locale)} Lebenszeit vor dem Konsum gerettet"
      else -> "Dein Kontostand dankt es dir gleich. Die Online-Shops eher weniger."
    }
  } else {
    when {
      discreetMode -> "Incognito active · Nobody sees how sensible you are."
      totalSavedMinutes > 0L ->
        "= ${CoolOffCalculators.formatWorkHoursCompact(totalSavedMinutes, locale)} of life rescued from impulse buys"
      else -> "Your bank account will thank you soon. Online shops, not so much."
    }
  }

  fun parkToast(
    cooldownLabel: String,
    seed: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val variants = if (isGerman(locale)) {
      listOf(
        "Für $cooldownLabel kaltgestellt. Erst mal durchatmen, Geldbeutel!",
        "Ab ins Eisfach für $cooldownLabel – lass den Hype mal abkühlen.",
        "Für $cooldownLabel auf Eis gelegt. Wenn es echte Liebe ist, wartet es.",
      )
    } else {
      listOf(
        "Put on ice for $cooldownLabel. Take a breather, wallet!",
        "Into the freezer for $cooldownLabel — let the hype cool down.",
        "Chilling for $cooldownLabel. If it's true love, it'll still wait.",
      )
    }
    return variants[(kotlin.math.abs(seed) % variants.size).toInt()]
  }

  fun skipToast(
    savedFormatted: String,
    seed: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val variants = if (isGerman(locale)) {
      listOf(
        "$savedFormatted gerettet! Ein Online-Shop weint gerade leise.",
        "$savedFormatted gespart – 1:0 für deinen Verstand gegen das Marketing.",
        "Stark geblieben! $savedFormatted bleiben schön auf deinem Konto.",
        "$savedFormatted behalten. Dein Zukunfts-Ich klopft dir auf die Schulter.",
      )
    } else {
      listOf(
        "Saved $savedFormatted! An online store is quietly weeping right now.",
        "Kept $savedFormatted — 1:0 for your brain against marketing.",
        "Stayed strong! $savedFormatted stays safely in your account.",
        "$savedFormatted rescued. Future-you just gave you a high five.",
      )
    }
    return variants[(kotlin.math.abs(seed) % variants.size).toInt()]
  }

  fun buyToast(
    seed: Long,
    locale: Locale = Locale.getDefault(),
  ): String {
    val variants = if (isGerman(locale)) {
      listOf(
        "Gekauft! Wehe, das Ding verstaubt bald. Realitätscheck in 7 Tagen.",
        "Na gut, gegönnt – in 7 Tagen fragen wir gnadenlos nach!",
        "Als gekauft verbucht. In 7 Tagen prüfen wir, ob die große Liebe hält.",
      )
    } else {
      listOf(
        "Bought! Better not gather dust. Reality check in 7 days.",
        "Alright, treat yourself — we'll follow up mercilessly in 7 days!",
        "Logged as bought. In 7 days we'll see if the spark lasted.",
      )
    }
    return variants[(kotlin.math.abs(seed) % variants.size).toInt()]
  }
}
