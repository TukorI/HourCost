package com.example.domain

object SatireCopy {

  fun workTimeRoast(workMinutes: Long): String = when {
    workMinutes <= 0L -> "Gratis? Da steckt bestimmt irgendwo ein Abo dahinter."
    workMinutes < 30L -> "Klingt harmlos – genau so füllen sich Schubladen mit Kleinkram."
    workMinutes <= 120L -> "So lange arbeitest du dafür. Der Dopamin-Kick hält etwa 4 Minuten."
    workMinutes <= 480L -> "Ein halber bis ganzer Arbeitstag im Tausch gegen ein Paket an der Tür."
    workMinutes <= 1440L -> "Mehrere Tage deines Lebens für etwas, das „jetzt aber wirklich“ alles ändert."
    else -> "Dafür schuftest du eine kleine Ewigkeit. Werbe-Algorithmen applaudieren bereits."
  }

  fun heroSubtitle(
    totalSavedMinutes: Long,
    discreetMode: Boolean,
  ): String = when {
    discreetMode -> "Inkognito aktiv · Niemand sieht, wie vernünftig du bist."
    totalSavedMinutes > 0L ->
      "= ${CoolOffCalculators.formatWorkHoursCompact(totalSavedMinutes)} Lebenszeit vor dem Konsum gerettet"
    else -> "Dein Kontostand dankt es dir gleich. Die Online-Shops eher weniger."
  }

  fun parkToast(cooldownLabel: String, seed: Long): String {
    val variants = listOf(
      "Für $cooldownLabel kaltgestellt. Erst mal durchatmen, Geldbeutel!",
      "Ab ins Eisfach für $cooldownLabel – lass den Hype mal abkühlen.",
      "Für $cooldownLabel auf Eis gelegt. Wenn es echte Liebe ist, wartet es.",
    )
    return variants[(kotlin.math.abs(seed) % variants.size).toInt()]
  }

  fun skipToast(savedFormatted: String, seed: Long): String {
    val variants = listOf(
      "$savedFormatted gerettet! Ein Online-Shop weint gerade leise.",
      "$savedFormatted gespart – 1:0 für deinen Verstand gegen das Marketing.",
      "Stark geblieben! $savedFormatted bleiben schön auf deinem Konto.",
      "$savedFormatted behalten. Dein Zukunfts-Ich klopft dir auf die Schulter.",
    )
    return variants[(kotlin.math.abs(seed) % variants.size).toInt()]
  }

  fun buyToast(seed: Long): String {
    val variants = listOf(
      "Gekauft! Wehe, das Ding verstaubt bald. Realitätscheck in 7 Tagen.",
      "Na gut, gegönnt – in 7 Tagen fragen wir gnadenlos nach!",
      "Als gekauft verbucht. In 7 Tagen prüfen wir, ob die große Liebe hält.",
    )
    return variants[(kotlin.math.abs(seed) % variants.size).toInt()]
  }
}
