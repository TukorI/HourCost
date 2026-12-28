package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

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

enum class ImpulseCategory(val label: String) {
  TECH("Technik"),
  MODE("Mode & Style"),
  HOME("Wohnen"),
  HOBBY("Hobby"),
  SONSTIGES("Sonstiges");

  companion object {
    fun fromRaw(raw: String): ImpulseCategory = entries.firstOrNull { it.name == raw } ?: SONSTIGES
  }
}

enum class ImpulseMood(val label: String, val hint: String) {
  ANGEBOT("Rabatt-Rausch", "„Nur noch 2 auf Lager! (Sicher doch)“"),
  BELOHNUNG("Selbstbelohnung", "„Ich habe heute schließlich geatmet“"),
  STRESS("Dopamin-Loch", "„Frust-Shopping statt Spaziergang“"),
  NEUGIER("Gadget-Wahn", "„Löst Probleme, die ich vorher nicht hatte“"),
  BEDUERFNIS("Echtes Bedürfnis", "„Brauche ich wirklich (oder rede ich mir das ein?)“");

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
) {
  val itemStatus: ItemStatus
    get() = ItemStatus.fromRaw(status)

  val itemCategory: ImpulseCategory
    get() = ImpulseCategory.fromRaw(category)

  val itemMood: ImpulseMood
    get() = ImpulseMood.fromRaw(mood)

  val itemReflection: ReflectionAnswer
    get() = ReflectionAnswer.fromRaw(reflectionAnswer)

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
