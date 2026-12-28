package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CoolOffItem
import com.example.data.CoolOffRepository
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettings
import com.example.data.UserSettingsRepository
import com.example.domain.CoolOffBackup
import com.example.domain.CoolOffCalculators
import com.example.domain.SharedPurchaseDraft
import com.example.notifications.CoolOffReminderScheduler
import com.example.widget.CoolOffWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ArchiveFilter(val label: String) {
  ALL("Alle"),
  SKIPPED("Verzichtet"),
  BOUGHT("Gekauft"),
}

sealed interface VaultEvent {
  data class ShowMessage(val text: String, val undoItem: CoolOffItem? = null) : VaultEvent
}

data class CoolOffUiState(
  val items: List<CoolOffItem> = emptyList(),
  val settings: UserSettings = UserSettings(),
  val nowMillis: Long = System.currentTimeMillis(),
  val archiveFilter: ArchiveFilter = ArchiveFilter.ALL,
) {
  val readyItems: List<CoolOffItem>
    get() = items
      .filter { it.isReady(nowMillis) }
      .sortedBy { it.unlockAtMillis }

  val coolingItems: List<CoolOffItem>
    get() = items
      .filter { it.itemStatus == ItemStatus.COOLING && !it.isReady(nowMillis) }
      .sortedBy { it.unlockAtMillis }

  val reflectionDueItems: List<CoolOffItem>
    get() = items
      .filter { it.isDueForReflection(nowMillis) }
      .sortedBy { it.decidedAtMillis ?: it.createdAtMillis }

  val skippedItems: List<CoolOffItem>
    get() = items
      .filter { it.itemStatus == ItemStatus.SKIPPED }
      .sortedByDescending { it.decidedAtMillis ?: it.createdAtMillis }

  val boughtItems: List<CoolOffItem>
    get() = items
      .filter { it.itemStatus == ItemStatus.BOUGHT }
      .sortedByDescending { it.decidedAtMillis ?: it.createdAtMillis }

  val filteredArchive: List<CoolOffItem>
    get() = when (archiveFilter) {
      ArchiveFilter.ALL -> (skippedItems + boughtItems)
        .sortedByDescending { it.decidedAtMillis ?: it.createdAtMillis }
      ArchiveFilter.SKIPPED -> skippedItems
      ArchiveFilter.BOUGHT -> boughtItems
    }

  val totalSavedCents: Long
    get() = skippedItems.sumOf { it.priceCents }

  val totalBoughtCents: Long
    get() = boughtItems.sumOf { it.priceCents }

  val pendingValueCents: Long
    get() = items.filter { it.itemStatus == ItemStatus.COOLING }.sumOf { it.priceCents }

  val totalSavedMinutes: Long
    get() = skippedItems.sumOf {
      CoolOffCalculators.workMinutesFor(it.priceCents, settings.hourlyWageCents)
    }

  val resistanceRatePercent: Int
    get() {
      val totalDecided = skippedItems.size + boughtItems.size
      if (totalDecided == 0) return 0
      return ((skippedItems.size * 100f) / totalDecided).toInt()
    }

  val topTriggerMood: ImpulseMood?
    get() = items
      .filter { it.itemStatus != ItemStatus.BOUGHT }
      .groupingBy { it.itemMood }
      .eachCount()
      .maxByOrNull { it.value }
      ?.key

  val regretCount: Int
    get() = boughtItems.count { it.itemReflection == ReflectionAnswer.NO }

  val gladlySkippedCount: Int
    get() = skippedItems.count { it.itemReflection == ReflectionAnswer.NO }
}

class CoolOffViewModel(
  private val appContext: Context,
  private val repository: CoolOffRepository,
  private val settingsRepository: UserSettingsRepository,
) : ViewModel() {

  private val nowFlow = MutableStateFlow(System.currentTimeMillis())
  private val archiveFilterFlow = MutableStateFlow(ArchiveFilter.ALL)

  private val _pendingDraft = MutableStateFlow<SharedPurchaseDraft?>(null)
  val pendingDraft: StateFlow<SharedPurchaseDraft?> = _pendingDraft.asStateFlow()

  private val _pendingOpenAdd = MutableStateFlow(false)
  val pendingOpenAdd: StateFlow<Boolean> = _pendingOpenAdd.asStateFlow()

  private val _events = MutableSharedFlow<VaultEvent>(extraBufferCapacity = 4)
  val events: SharedFlow<VaultEvent> = _events.asSharedFlow()

  val uiState: StateFlow<CoolOffUiState> = combine(
    repository.allItems,
    settingsRepository.settingsFlow,
    nowFlow,
    archiveFilterFlow,
  ) { items, settings, now, filter ->
    CoolOffUiState(
      items = items,
      settings = settings,
      nowMillis = now,
      archiveFilter = filter,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = CoolOffUiState(),
  )

  init {
    viewModelScope.launch {
      while (true) {
        nowFlow.value = System.currentTimeMillis()
        delay(1000L)
      }
    }
  }

  fun setArchiveFilter(filter: ArchiveFilter) {
    archiveFilterFlow.value = filter
  }

  fun receiveSharedText(rawText: String) {
    val draft = CoolOffCalculators.parseSharedText(rawText)
    if (draft.title.isNotBlank() || draft.url.isNotBlank()) {
      _pendingDraft.value = draft
    }
  }

  fun consumePendingDraft() {
    _pendingDraft.value = null
  }

  fun requestOpenAddFromWidget() {
    _pendingOpenAdd.value = true
  }

  fun consumePendingOpenAdd() {
    _pendingOpenAdd.value = false
  }

  fun parkNewItem(
    title: String,
    priceCents: Long,
    category: ImpulseCategory,
    mood: ImpulseMood,
    cooldownHours: Int,
    note: String,
    sourceUrl: String,
  ) {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty() || priceCents <= 0L) return
    val now = System.currentTimeMillis()
    val safeHours = cooldownHours.coerceIn(1, 720)
    val item = CoolOffItem(
      title = trimmedTitle,
      priceCents = priceCents,
      category = category.name,
      mood = mood.name,
      note = note.trim(),
      sourceUrl = sourceUrl.trim(),
      cooldownHours = safeHours,
      createdAtMillis = now,
      unlockAtMillis = now + safeHours * 3_600_000L,
      status = ItemStatus.COOLING.name,
    )
    viewModelScope.launch {
      val insertedId = repository.addItem(item)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(appContext, insertedId, item.unlockAtMillis)
      }
      nowFlow.value = System.currentTimeMillis()
      CoolOffWidgetProvider.requestRefresh(appContext)
      val label = CoolOffCalculators.formatCooldownLabel(safeHours)
      _events.emit(VaultEvent.ShowMessage("Für $label im Tresor geparkt"))
    }
  }

  fun markSkipped(item: CoolOffItem) {
    viewModelScope.launch {
      repository.decide(item.id, ItemStatus.SKIPPED)
      CoolOffReminderScheduler.cancelForItem(appContext, item.id)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleReflectionReminder(appContext, item.id)
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
      val saved = CoolOffCalculators.formatMoneyWholeDiscreet(
        item.priceCents,
        uiState.value.settings.currencySymbol,
        uiState.value.settings.discreetMode,
      )
      _events.emit(VaultEvent.ShowMessage("$saved gespart — stark widerstanden!", undoItem = item))
    }
  }

  fun markBought(item: CoolOffItem) {
    viewModelScope.launch {
      repository.decide(item.id, ItemStatus.BOUGHT)
      CoolOffReminderScheduler.cancelForItem(appContext, item.id)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleReflectionReminder(appContext, item.id)
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(VaultEvent.ShowMessage("Als gekauft markiert · Reue-Check in 7 Tagen", undoItem = item))
    }
  }

  fun saveReflection(item: CoolOffItem, answer: ReflectionAnswer) {
    viewModelScope.launch {
      repository.saveReflection(item.id, answer)
      val message = when {
        item.itemStatus == ItemStatus.SKIPPED && answer == ReflectionAnswer.NO ->
          "Gut gespürt — du vermisst es nicht!"
        item.itemStatus == ItemStatus.SKIPPED && answer == ReflectionAnswer.YES ->
          "Notiert — falls es wichtig bleibt, kannst du es bewusst neu prüfen."
        item.itemStatus == ItemStatus.BOUGHT && answer == ReflectionAnswer.YES ->
          "Schön — ein bewusster Kauf, der sich lohnt."
        else -> "Notiert — wertvolle Erkenntnis für deinen nächsten Impuls."
      }
      _events.emit(VaultEvent.ShowMessage(message))
    }
  }

  fun undoDecision(previousItem: CoolOffItem) {
    viewModelScope.launch {
      repository.updateItem(previousItem)
      if (previousItem.itemStatus == ItemStatus.COOLING && uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(
          appContext,
          previousItem.id,
          previousItem.unlockAtMillis,
        )
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun moveBackToCooling(item: CoolOffItem, hours: Int = 24) {
    viewModelScope.launch {
      val newUnlock = System.currentTimeMillis() + hours * 3_600_000L
      repository.restoreCooling(item.id, newUnlock)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(appContext, item.id, newUnlock)
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(VaultEvent.ShowMessage("Wieder für $hours Std. geparkt"))
    }
  }

  fun extendCooldown(item: CoolOffItem, extraHours: Int = 24) {
    viewModelScope.launch {
      val base = maxOf(item.unlockAtMillis, System.currentTimeMillis())
      val newUnlock = base + extraHours * 3_600_000L
      repository.extendCooldown(item.id, extraHours)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(appContext, item.id, newUnlock)
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(VaultEvent.ShowMessage("+$extraHours Std. länger abgekühlt"))
    }
  }

  fun deleteItem(item: CoolOffItem) {
    viewModelScope.launch {
      repository.deleteItem(item)
      CoolOffReminderScheduler.cancelForItem(appContext, item.id)
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(VaultEvent.ShowMessage("Eintrag entfernt", undoItem = item))
    }
  }

  fun restoreDeletedItem(item: CoolOffItem) {
    viewModelScope.launch {
      repository.addItem(item)
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun updateHourlyWage(cents: Long) {
    viewModelScope.launch {
      settingsRepository.updateHourlyWageCents(cents)
      _events.emit(VaultEvent.ShowMessage("Stundenlohn aktualisiert"))
    }
  }

  fun saveFreeIncomeProfile(
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
    weeklyWorkHours: Double,
    dailyCommuteMinutes: Int,
    workDaysPerWeek: Int,
  ) {
    val freeHourly = CoolOffCalculators.computeFreeHourlyWageCents(
      monthlyNetCents = monthlyNetCents,
      monthlyFixedCostsCents = monthlyFixedCostsCents,
      weeklyWorkHours = weeklyWorkHours,
      dailyCommuteMinutes = dailyCommuteMinutes,
      workDaysPerWeek = workDaysPerWeek,
    )
    if (freeHourly == null) {
      viewModelScope.launch {
        _events.emit(VaultEvent.ShowMessage("Bitte Netto > Fixkosten und Wochenstunden prüfen"))
      }
      return
    }
    viewModelScope.launch {
      settingsRepository.updateFreeIncomeProfile(
        monthlyNetCents = monthlyNetCents,
        monthlyFixedCostsCents = monthlyFixedCostsCents,
        weeklyWorkHours = weeklyWorkHours,
        dailyCommuteMinutes = dailyCommuteMinutes,
        workDaysPerWeek = workDaysPerWeek,
        computedHourlyCents = freeHourly,
      )
      val formatted = CoolOffCalculators.formatMoneyWholeIfClean(
        freeHourly,
        uiState.value.settings.currencySymbol,
      )
      _events.emit(VaultEvent.ShowMessage("Freier Stundenlohn gespeichert: $formatted/Std."))
    }
  }

  fun updateDefaultCooldown(hours: Int) {
    viewModelScope.launch { settingsRepository.updateDefaultCooldownHours(hours) }
  }

  fun updateCurrency(symbol: String) {
    viewModelScope.launch {
      settingsRepository.updateCurrencySymbol(symbol)
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun updateSavingsGoal(name: String, targetCents: Long) {
    viewModelScope.launch {
      settingsRepository.updateSavingsGoal(name, targetCents)
      _events.emit(VaultEvent.ShowMessage("Sparziel gespeichert"))
    }
  }

  fun toggleDiscreetMode() {
    val next = !uiState.value.settings.discreetMode
    viewModelScope.launch {
      settingsRepository.setDiscreetMode(next)
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun setDiscreetMode(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setDiscreetMode(enabled)
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setNotificationsEnabled(enabled)
      val items = repository.getAllItemsOnce()
      if (enabled) {
        items.filter { it.itemStatus == ItemStatus.COOLING && it.unlockAtMillis > System.currentTimeMillis() }
          .forEach { CoolOffReminderScheduler.scheduleUnlockReminder(appContext, it.id, it.unlockAtMillis) }
      } else {
        items.forEach { CoolOffReminderScheduler.cancelForItem(appContext, it.id) }
      }
      _events.emit(
        VaultEvent.ShowMessage(
          if (enabled) "Lokale Erinnerungen aktiviert" else "Erinnerungen pausiert"
        )
      )
    }
  }

  fun dismissSetupBanner() {
    viewModelScope.launch { settingsRepository.dismissSetupBanner() }
  }

  fun buildExportCsv(): String {
    val state = uiState.value
    return CoolOffCalculators.buildCsvExport(
      items = state.items,
      hourlyWageCents = state.settings.hourlyWageCents,
      currencySymbol = state.settings.currencySymbol,
    )
  }

  fun buildExportJson(): String {
    val state = uiState.value
    return CoolOffBackup.encodeJson(state.items, state.settings)
  }

  fun importBackupJson(rawJson: String) {
    viewModelScope.launch {
      CoolOffBackup.decodeJson(rawJson).onSuccess { payload ->
        payload.settings?.let { settingsRepository.restoreSettings(it) }
        if (payload.items.isNotEmpty()) {
          repository.importItems(payload.items)
        }
        CoolOffWidgetProvider.requestRefresh(appContext)
        _events.emit(
          VaultEvent.ShowMessage("${payload.items.size} Einträge aus Backup importiert")
        )
      }.onFailure {
        _events.emit(VaultEvent.ShowMessage("Backup-Datei konnte nicht gelesen werden"))
      }
    }
  }

  class Factory(
    private val appContext: Context,
    private val repository: CoolOffRepository,
    private val settingsRepository: UserSettingsRepository,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return CoolOffViewModel(appContext, repository, settingsRepository) as T
    }
  }
}
