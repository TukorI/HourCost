package com.example.domain

import java.util.Locale

object SupporterConfig {
  const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/tukori"
}

enum class SupporterThemeStyle(
  val labelDe: String,
  val labelEn: String,
  val swatchArgb: Long,
  val requiresSupporter: Boolean,
) {
  GRAPHITE("Graphit", "Graphite", 0xFF0F172A, requiresSupporter = false),
  SAGE("Salbei", "Sage", 0xFF0F766E, requiresSupporter = true),
  COBALT("Ozean", "Ocean", 0xFF1D4ED8, requiresSupporter = true),
  AMBER("Kupfer", "Copper", 0xFFB45309, requiresSupporter = true);

  fun label(locale: Locale = Locale.getDefault()): String =
    if (locale.language.equals("de", ignoreCase = true)) labelDe else labelEn

  val label: String
    get() = label(Locale.getDefault())

  companion object {
    fun fromRaw(raw: String): SupporterThemeStyle =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GRAPHITE
  }
}
