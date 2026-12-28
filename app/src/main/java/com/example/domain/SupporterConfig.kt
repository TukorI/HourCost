package com.example.domain

object SupporterConfig {
  // Replace with your personal Buy Me a Coffee link before publishing a release.
  const val BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/hourcost"
}

enum class SupporterThemeStyle(
  val label: String,
  val swatchArgb: Long,
  val requiresSupporter: Boolean,
) {
  GRAPHITE("Graphit", 0xFF0F172A, requiresSupporter = false),
  SAGE("Salbei", 0xFF0F766E, requiresSupporter = true),
  COBALT("Ozean", 0xFF1D4ED8, requiresSupporter = true),
  AMBER("Kupfer", 0xFFB45309, requiresSupporter = true);

  companion object {
    fun fromRaw(raw: String): SupporterThemeStyle =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GRAPHITE
  }
}
