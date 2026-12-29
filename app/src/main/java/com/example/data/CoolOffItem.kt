package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Locale

enum class ItemStatus {
  COOLING,
  SKIPPED,
  BOUGHT;

  companion object {
    fun fromRaw(raw: String): ItemStatus = entries.firstOrNull { it.name == raw } ?: COOLING
  }
}

enum class ReflectionAnswer {
  NONE,
  YES,
  NO;

  companion object {
    fun fromRaw(raw: String): ReflectionAnswer = entries.firstOrNull { it.name == raw } ?: NONE
  }
}

enum class ImpulseCategory(val labelDe: String, val labelEn: String) {
  TECH("Technik", "Tech"),
  MODE("Mode & Style", "Fashion"),
  HOME("Wohnen", "Home"),
  HOBBY("Hobby", "Hobby"),
  SONSTIGES("Sonstiges", "Other");

  fun label(locale: Locale = Locale.getDefault()): String =
    if (locale.language.equals("de", ignoreCase = true)) labelDe else labelEn

  val label: String
    get() = label(Locale.getDefault())

  companion object {
    fun fromRaw(raw: String): ImpulseCategory = entries.firstOrNull { it.name == raw } ?: SONSTIGES
  }
}

enum class ImpulseMood(
  val labelDe: String,
  val hintDe: String,
  val labelEn: String,
  val hintEn: String,
) {
  ANGEBOT(
    labelDe = "Rabatt-Rausch",
    hintDe = "„Nur noch 2 auf Lager! (Sicher doch)“",
    labelEn = "Discount Hype",
    hintEn = "“Only 2 left in stock! (Sure thing)”",
  ),
  BELOHNUNG(
    labelDe = "Selbstbelohnung",
    hintDe = "„Ich habe heute schließlich geatmet“",
    labelEn = "Treat Yourself",
    hintEn = "“I survived today, so clearly I need this”",
  ),
  STRESS(
    labelDe = "Dopamin-Loch",
    hintDe = "„Frust-Shopping statt Spaziergang“",
    labelEn = "Dopamine Slump",
    hintEn = "“Retail therapy instead of a walk”",
  ),
  NEUGIER(
    labelDe = "Gadget-Wahn",
    hintDe = "„Löst Probleme, die ich vorher nicht hatte“",
    labelEn = "Shiny Gadget",
    hintEn = "“Solves a problem I didn't have 5 minutes ago”",
  ),
  BEDUERFNIS(
    labelDe = "Echtes Bedürfnis",
    hintDe = "„Brauche ich wirklich (oder rede ich mir das ein?)“",
    labelEn = "Genuine Need",
    hintEn = "“I truly need it (or am I just convincing myself?)”",
  );

  fun label(locale: Locale = Locale.getDefault()): String =
    if (locale.language.equals("de", ignoreCase = true)) labelDe else labelEn

  fun hint(locale: Locale = Locale.getDefault()): String =
    if (locale.language.equals("de", ignoreCase = true)) hintDe else hintEn

  val label: String
    get() = label(Locale.getDefault())

  val hint: String
    get() = hint(Locale.getDefault())

  companion object {
    fun fromRaw(raw: String): ImpulseMood = entries.firstOrNull { it.name == raw } ?: NEUGIER
  }
}

@Entity(tableName = "cooling_items")
data class CoolOffItem(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val priceCents: Long,
  val category: String = ImpulseCategory.SONSTIGES.name,
  val mood: String = ImpulseMood.NEUGIER.name,
  val note: String = "",
  val sourceUrl: String = "",
  val cooldownHours: Int = 72,
  val createdAtMillis: Long = System.currentTimeMillis(),
  val unlockAtMillis: Long = createdAtMillis + cooldownHours * 3_600_000L,
  val status: String = ItemStatus.COOLING.name,
  val decidedAtMillis: Long? = null,
  val reflectionAnswer: String = ReflectionAnswer.NONE.name,
  val reflectedAtMillis: Long? = null,
  val isSubscription: Boolean = false,
) {
  val itemStatus: ItemStatus
    get() = ItemStatus.fromRaw(status)

  val itemCategory: ImpulseCategory
    get() = ImpulseCategory.fromRaw(category)

  val itemMood: ImpulseMood
    get() = ImpulseMood.fromRaw(mood)

  val itemReflection: ReflectionAnswer
    get() = ReflectionAnswer.fromRaw(reflectionAnswer)

  val monthlyPriceCents: Long
    get() = if (isSubscription) kotlin.math.round(priceCents / 12.0).toLong() else priceCents

  fun isReady(nowMillis: Long): Boolean =
    itemStatus == ItemStatus.COOLING && nowMillis >= unlockAtMillis

  fun isDueForReflection(nowMillis: Long): Boolean {
    if (itemStatus == ItemStatus.COOLING) return false
    if (itemReflection != ReflectionAnswer.NONE) return false
    val decided = decidedAtMillis ?: return false
    return (nowMillis - decided) >= REFLECTION_DELAY_MILLIS
  }

  companion object {
    const val REFLECTION_DELAY_MILLIS: Long = 7L * 24L * 3_600_000L
  }
}
