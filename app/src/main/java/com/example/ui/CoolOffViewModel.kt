package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.CoolOffRepository
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettings
import com.example.data.UserSettingsRepository
import com.example.domain.CartImportItem
import com.example.domain.CartImportParser
import com.example.domain.CoolOffBackup
import com.example.domain.CoolOffCalculators
import com.example.domain.SatireCopy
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

enum class ArchiveFilter(val labelDe: String, val labelEn: String) {
  ALL("Alle", "All"),
  SKIPPED("Abgewehrt", "Skipped"),
  BOUGHT("Gekauft", "Bought");

  val label: String
    get() = label(Locale.getDefault())

  fun label(locale: Locale = Locale.getDefault()): String =
    if (locale.language.equals("de", ignoreCase = true)) labelDe else labelEn
}

data class CategorySummary(
  val category: ImpulseCategory,
  val savedCents: Long,
  val boughtCents: Long,
  val itemCount: Int,
)

sealed interface VaultEvent {
  data class ShowMessage(val text: String, val undoItem: CoolOffItem? = null) : VaultEvent
}

data class CoolOffUiState(
  val items: List<CoolOffItem> = emptyList(),
  val settings: UserSettings = UserSettings(),
  val nowMillis: Long = System.currentTimeMillis(),
  val archiveFilter: ArchiveFilter = ArchiveFilter.ALL,
  val archiveSearchQuery: String = "",
  val isLoaded: Boolean = false,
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
    get() {
      val base = when (archiveFilter) {
        ArchiveFilter.ALL -> (skippedItems + boughtItems)
          .sortedByDescending { it.decidedAtMillis ?: it.createdAtMillis }
        ArchiveFilter.SKIPPED -> skippedItems
        ArchiveFilter.BOUGHT -> boughtItems
      }
      val q = archiveSearchQuery.trim()
      if (q.isEmpty()) return base
      return base.filter {
        it.title.contains(q, ignoreCase = true) ||
          it.note.contains(q, ignoreCase = true) ||
          it.itemCategory.label.contains(q, ignoreCase = true) ||
          it.itemMood.label.contains(q, ignoreCase = true)
      }
    }

  val resistanceStreak: Int
    get() = (skippedItems + boughtItems)
      .sortedWith(
        compareByDescending<CoolOffItem> { it.decidedAtMillis ?: it.createdAtMillis }
          .thenByDescending { it.id },
      )
      .takeWhile { it.itemStatus == ItemStatus.SKIPPED }
      .size

  val totalSavedCents: Long
    get() = skippedItems.sumOf { it.priceCents }

  val totalBoughtCents: Long
    get() = boughtItems.sumOf { it.priceCents }

  val pendingValueCents: Long
    get() = items.filter { it.itemStatus == ItemStatus.COOLING }.sumOf { it.priceCents }

  val totalSavedMinutes: Long
    get() = CoolOffCalculators.workMinutesFor(totalSavedCents, settings.hourlyWageCents)

  val resistanceRatePercent: Int
    get() {
      val totalDecided = skippedItems.size + boughtItems.size
      if (totalDecided == 0) return 0
      return ((skippedItems.size * 100.0) / totalDecided).roundToInt()
    }

  val topTriggerMood: ImpulseMood?
    get() = items
      .groupingBy { it.itemMood }
      .eachCount()
      .maxByOrNull { it.value }
      ?.key

  val regretCount: Int
    get() = boughtItems.count { it.itemReflection == ReflectionAnswer.NO }

  val gladlySkippedCount: Int
    get() = skippedItems.count { it.itemReflection == ReflectionAnswer.NO }

  val categoryBreakdown: List<CategorySummary>
    get() = ImpulseCategory.entries
      .map { cat ->
        val matching = items.filter { it.itemCategory == cat && it.itemStatus != ItemStatus.COOLING }
        CategorySummary(
          category = cat,
          savedCents = matching.filter { it.itemStatus == ItemStatus.SKIPPED }.sumOf { it.priceCents },
          boughtCents = matching.filter { it.itemStatus == ItemStatus.BOUGHT }.sumOf { it.priceCents },
          itemCount = matching.size,
        )
      }
      .filter { it.itemCount > 0 }
      .sortedWith(
        compareByDescending<CategorySummary> { it.savedCents }
          .thenByDescending { it.boughtCents },
      )
}

class CoolOffViewModel(
  private val appContext: Context,
  private val repository: CoolOffRepository,
  private val settingsRepository: UserSettingsRepository,
) : ViewModel() {

  private val nowFlow = MutableStateFlow(System.currentTimeMillis())
  private val archiveFilterFlow = MutableStateFlow(ArchiveFilter.ALL)
  private val archiveSearchFlow = MutableStateFlow("")

  private val _pendingDraft = MutableStateFlow<SharedPurchaseDraft?>(null)
  val pendingDraft: StateFlow<SharedPurchaseDraft?> = _pendingDraft.asStateFlow()

  private val _pendingCartImport = MutableStateFlow<String?>(null)
  val pendingCartImport: StateFlow<String?> = _pendingCartImport.asStateFlow()

  private val _pendingOpenAdd = MutableStateFlow(false)
  val pendingOpenAdd: StateFlow<Boolean> = _pendingOpenAdd.asStateFlow()

  private val _events = MutableSharedFlow<VaultEvent>(extraBufferCapacity = 4)
  val events: SharedFlow<VaultEvent> = _events.asSharedFlow()

  val uiState: StateFlow<CoolOffUiState> = combine(
    repository.allItems,
    settingsRepository.settingsFlow,
    nowFlow,
    archiveFilterFlow,
    archiveSearchFlow,
  ) { items, settings, now, filter, searchQuery ->
    CoolOffUiState(
      items = items,
      settings = settings,
      nowMillis = now,
      archiveFilter = filter,
      archiveSearchQuery = searchQuery,
      isLoaded = true,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000L),
    initialValue = CoolOffUiState(),
  )

  init {
    viewModelScope.launch {
      repository.allItems.collectLatest { items ->
        var previousReadyIds = items
          .filter { it.isReady(System.currentTimeMillis()) }
          .map { it.id }
          .toSet()
        while (true) {
          val now = System.currentTimeMillis()
          nowFlow.value = now
          val currentReadyIds = items
            .filter { it.isReady(now) }
            .map { it.id }
            .toSet()
          if (currentReadyIds != previousReadyIds) {
            previousReadyIds = currentReadyIds
            CoolOffWidgetProvider.requestRefresh(appContext)
          }
          val hasActiveCountdown = items.any {
            it.itemStatus == ItemStatus.COOLING && !it.isReady(now)
          }
          delay(if (hasActiveCountdown) 1_000L else 60_000L)
        }
      }
    }
  }

  fun setArchiveFilter(filter: ArchiveFilter) {
    archiveFilterFlow.value = filter
  }

  fun setArchiveSearchQuery(query: String) {
    archiveSearchFlow.value = query
  }

  fun receiveSharedText(rawText: String) {
    if (CartImportParser.isLikelyCartShare(rawText)) {
      _pendingCartImport.value = rawText
      return
    }
    val draft = CoolOffCalculators.parseSharedText(rawText)
    if (draft.title.isNotBlank() || draft.url.isNotBlank()) {
      _pendingDraft.value = draft
    }
  }

  fun receiveSharedCartContent(rawContent: String) {
    if (rawContent.isNotBlank()) {
      _pendingCartImport.value = rawContent
    }
  }

  fun consumePendingDraft() {
    _pendingDraft.value = null
  }

  fun consumePendingCartImport() {
    _pendingCartImport.value = null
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
    isSubscription: Boolean = false,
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
      isSubscription = isSubscription,
    )
    viewModelScope.launch {
      val insertedId = repository.addItem(item)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(appContext, insertedId, item.unlockAtMillis)
      }
      nowFlow.value = System.currentTimeMillis()
      CoolOffWidgetProvider.requestRefresh(appContext)
      val label = CoolOffCalculators.formatCooldownLabel(safeHours)
      _events.emit(VaultEvent.ShowMessage(SatireCopy.parkToast(label, insertedId)))
    }
  }

  fun parkMultipleItems(
    items: List<CartImportItem>,
    cooldownHours: Int,
    mood: ImpulseMood = ImpulseMood.ANGEBOT,
  ) {
    val validItems = items.filter { it.title.isNotBlank() && it.totalPriceCents > 0L }
    if (validItems.isEmpty()) return
    val now = System.currentTimeMillis()
    val safeHours = cooldownHours.coerceIn(1, 720)
    val entities = validItems.map { cartItem ->
      val displayTitle = if (cartItem.quantity > 1) {
        "${cartItem.quantity}× ${cartItem.title.trim()}"
      } else {
        cartItem.title.trim()
      }
      CoolOffItem(
        title = displayTitle,
        priceCents = cartItem.totalPriceCents,
        category = cartItem.category.name,
        mood = mood.name,
        note = cartItem.humorComment.take(160),
        sourceUrl = cartItem.url.trim(),
        cooldownHours = safeHours,
        createdAtMillis = now,
        unlockAtMillis = now + safeHours * 3_600_000L,
        status = ItemStatus.COOLING.name,
        isSubscription = false,
      )
    }
    viewModelScope.launch {
      val insertedIds = repository.importItems(entities)
      if (uiState.value.settings.notificationsEnabled) {
        entities.zip(insertedIds).forEach { (entity, newId) ->
          CoolOffReminderScheduler.scheduleUnlockReminder(appContext, newId, entity.unlockAtMillis)
        }
      }
      nowFlow.value = System.currentTimeMillis()
      CoolOffWidgetProvider.requestRefresh(appContext)
      val label = CoolOffCalculators.formatCooldownLabel(safeHours)
      val message = if (entities.size == 1) {
        appContext.getString(R.string.toast_cart_imported_single, label)
      } else {
        appContext.getString(R.string.toast_cart_imported, entities.size, label)
      }
      _events.emit(VaultEvent.ShowMessage(message))
    }
  }

  fun updateParkedItem(
    item: CoolOffItem,
    newTitle: String,
    newPriceCents: Long,
    newCategory: ImpulseCategory,
    newMood: ImpulseMood,
    newSourceUrl: String,
    newNote: String,
    newIsSubscription: Boolean = item.isSubscription,
  ) {
    val trimmed = newTitle.trim()
    if (trimmed.isEmpty() || newPriceCents <= 0L) return
    viewModelScope.launch {
      repository.updateItem(
        item.copy(
          title = trimmed,
          priceCents = newPriceCents,
          category = newCategory.name,
          mood = newMood.name,
          sourceUrl = newSourceUrl.trim(),
          note = newNote.trim(),
          isSubscription = newIsSubscription,
        ),
      )
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_item_updated)))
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
      _events.emit(VaultEvent.ShowMessage(SatireCopy.skipToast(saved, item.id), undoItem = item))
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
      _events.emit(VaultEvent.ShowMessage(SatireCopy.buyToast(item.id), undoItem = item))
    }
  }

  fun saveReflection(item: CoolOffItem, answer: ReflectionAnswer) {
    viewModelScope.launch {
      repository.saveReflection(item.id, answer)
      val message = when {
        item.itemStatus == ItemStatus.SKIPPED && answer == ReflectionAnswer.NO ->
          appContext.getString(R.string.toast_reflect_skipped_no)
        item.itemStatus == ItemStatus.SKIPPED && answer == ReflectionAnswer.YES ->
          appContext.getString(R.string.toast_reflect_skipped_yes)
        item.itemStatus == ItemStatus.BOUGHT && answer == ReflectionAnswer.YES ->
          appContext.getString(R.string.toast_reflect_bought_yes)
        else -> appContext.getString(R.string.toast_reflect_bought_no)
      }
      _events.emit(VaultEvent.ShowMessage(message))
    }
  }

  fun undoDecision(previousItem: CoolOffItem) {
    viewModelScope.launch {
      repository.updateItem(previousItem)
      CoolOffReminderScheduler.cancelForItem(appContext, previousItem.id)
      if (uiState.value.settings.notificationsEnabled) {
        val now = System.currentTimeMillis()
        if (previousItem.itemStatus == ItemStatus.COOLING && previousItem.unlockAtMillis > now) {
          CoolOffReminderScheduler.scheduleUnlockReminder(
            appContext,
            previousItem.id,
            previousItem.unlockAtMillis,
          )
        } else if (
          previousItem.itemStatus != ItemStatus.COOLING &&
          previousItem.itemReflection == ReflectionAnswer.NONE
        ) {
          val decided = previousItem.decidedAtMillis ?: now
          val remainingDelay = (decided + CoolOffItem.REFLECTION_DELAY_MILLIS) - now
          if (remainingDelay > 0L) {
            CoolOffReminderScheduler.scheduleReflectionReminder(
              appContext,
              previousItem.id,
              remainingDelay,
            )
          }
        }
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun moveBackToCooling(item: CoolOffItem, hours: Int = 24) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val safeHours = hours.coerceIn(1, 720)
      val newUnlock = now + safeHours * 3_600_000L
      repository.restoreCooling(item.id, safeHours, now)
      CoolOffReminderScheduler.cancelForItem(appContext, item.id)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(appContext, item.id, newUnlock)
      }
      nowFlow.value = System.currentTimeMillis()
      CoolOffWidgetProvider.requestRefresh(appContext)
      val label = CoolOffCalculators.formatCooldownLabel(safeHours)
      _events.emit(
        VaultEvent.ShowMessage(appContext.getString(R.string.toast_moved_back_cooling, label)),
      )
    }
  }

  fun extendCooldown(item: CoolOffItem, extraHours: Int = 24) {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val safeExtra = extraHours.coerceIn(1, 720)
      val base = maxOf(item.unlockAtMillis, now)
      val newUnlock = base + safeExtra * 3_600_000L
      repository.extendCooldown(item.id, safeExtra, now)
      if (uiState.value.settings.notificationsEnabled) {
        CoolOffReminderScheduler.scheduleUnlockReminder(appContext, item.id, newUnlock)
      }
      nowFlow.value = System.currentTimeMillis()
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(
        VaultEvent.ShowMessage(appContext.getString(R.string.toast_extended_cooling, safeExtra)),
      )
    }
  }

  fun deleteItem(item: CoolOffItem) {
    viewModelScope.launch {
      repository.deleteItem(item)
      CoolOffReminderScheduler.cancelForItem(appContext, item.id)
      CoolOffWidgetProvider.requestRefresh(appContext)
      _events.emit(
        VaultEvent.ShowMessage(appContext.getString(R.string.toast_deleted), undoItem = item),
      )
    }
  }

  fun restoreDeletedItem(item: CoolOffItem) {
    viewModelScope.launch {
      val restoredId = repository.addItem(item)
      if (uiState.value.settings.notificationsEnabled) {
        val now = System.currentTimeMillis()
        if (item.itemStatus == ItemStatus.COOLING && item.unlockAtMillis > now) {
          CoolOffReminderScheduler.scheduleUnlockReminder(appContext, restoredId, item.unlockAtMillis)
        } else if (
          item.itemStatus != ItemStatus.COOLING &&
          item.itemReflection == ReflectionAnswer.NONE
        ) {
          val decided = item.decidedAtMillis ?: now
          val remainingDelay = (decided + CoolOffItem.REFLECTION_DELAY_MILLIS) - now
          if (remainingDelay > 0L) {
            CoolOffReminderScheduler.scheduleReflectionReminder(appContext, restoredId, remainingDelay)
          }
        }
      }
      CoolOffWidgetProvider.requestRefresh(appContext)
    }
  }

  fun updateHourlyWage(cents: Long) {
    viewModelScope.launch {
      settingsRepository.updateHourlyWageCents(cents)
      _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_wage_updated)))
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
        _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_free_wage_invalid)))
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
      _events.emit(
        VaultEvent.ShowMessage(appContext.getString(R.string.toast_free_wage_saved, formatted)),
      )
    }
  }

  fun saveBudgetProfile(
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
  ) {
    if (monthlyNetCents <= 0L) {
      viewModelScope.launch {
        _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_budget_invalid)))
      }
      return
    }
    val safeFixed = monthlyFixedCostsCents.coerceAtLeast(0L)
    val freeBudget = (monthlyNetCents - safeFixed).coerceAtLeast(0L)
    val isTightBudget = monthlyNetCents <= safeFixed
    val equivalentHourly = CoolOffCalculators.computeBudgetEquivalentHourlyCents(
      monthlyNetCents = monthlyNetCents,
      monthlyFixedCostsCents = safeFixed,
    ) ?: 100L // Tight/deficit budget floor: 1 €/h equivalent so every purchase clearly shows high cost
    viewModelScope.launch {
      settingsRepository.updateBudgetProfile(
        monthlyNetCents = monthlyNetCents,
        monthlyFixedCostsCents = safeFixed,
        equivalentHourlyCents = equivalentHourly,
      )
      val message = if (isTightBudget) {
        appContext.getString(R.string.toast_budget_tight_saved)
      } else {
        val formattedBudget = CoolOffCalculators.formatMoneyWholeIfClean(
          freeBudget,
          uiState.value.settings.currencySymbol,
        )
        appContext.getString(R.string.toast_budget_saved, formattedBudget)
      }
      _events.emit(VaultEvent.ShowMessage(message))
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
      val message = if (name.isBlank() || targetCents <= 0L) {
        appContext.getString(R.string.toast_goal_removed)
      } else {
        appContext.getString(R.string.toast_goal_saved)
      }
      _events.emit(VaultEvent.ShowMessage(message))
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
      val now = System.currentTimeMillis()
      if (enabled) {
        items.forEach { item ->
          if (item.itemStatus == ItemStatus.COOLING && item.unlockAtMillis > now) {
            CoolOffReminderScheduler.scheduleUnlockReminder(appContext, item.id, item.unlockAtMillis)
          } else if (
            item.itemStatus != ItemStatus.COOLING &&
            item.itemReflection == ReflectionAnswer.NONE
          ) {
            val decided = item.decidedAtMillis ?: now
            val remainingDelay = (decided + CoolOffItem.REFLECTION_DELAY_MILLIS) - now
            if (remainingDelay > 0L) {
              CoolOffReminderScheduler.scheduleReflectionReminder(appContext, item.id, remainingDelay)
            }
          }
        }
      } else {
        items.forEach { CoolOffReminderScheduler.cancelForItem(appContext, it.id) }
      }
      _events.emit(
        VaultEvent.ShowMessage(
          appContext.getString(
            if (enabled) R.string.toast_notif_enabled else R.string.toast_notif_paused,
          ),
        ),
      )
    }
  }

  fun unlockSupporter() {
    viewModelScope.launch {
      settingsRepository.unlockSupporter()
      _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_supporter_unlocked)))
    }
  }

  fun selectThemeStyle(style: com.example.domain.SupporterThemeStyle) {
    val currentSettings = uiState.value.settings
    if (style.requiresSupporter && !currentSettings.isSupporter) {
      viewModelScope.launch {
        _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_theme_locked)))
      }
      return
    }
    viewModelScope.launch {
      settingsRepository.updateThemeStyle(style)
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
        val notificationsActive = payload.settings?.notificationsEnabled
          ?: uiState.value.settings.notificationsEnabled
        val existingItems = repository.getAllItemsOnce()
        val uniqueNewItems = CoolOffBackup.filterNewItems(payload.items, existingItems)
        val skippedDuplicates = payload.items.size - uniqueNewItems.size

        if (uniqueNewItems.isNotEmpty()) {
          val insertedIds = repository.importItems(uniqueNewItems)
          if (notificationsActive) {
            val now = System.currentTimeMillis()
            uniqueNewItems.zip(insertedIds).forEach { (item, newId) ->
              if (item.itemStatus == ItemStatus.COOLING && item.unlockAtMillis > now) {
                CoolOffReminderScheduler.scheduleUnlockReminder(appContext, newId, item.unlockAtMillis)
              } else if (
                item.itemStatus != ItemStatus.COOLING &&
                item.itemReflection == ReflectionAnswer.NONE
              ) {
                val decided = item.decidedAtMillis ?: now
                val remainingDelay = (decided + CoolOffItem.REFLECTION_DELAY_MILLIS) - now
                if (remainingDelay > 0L) {
                  CoolOffReminderScheduler.scheduleReflectionReminder(appContext, newId, remainingDelay)
                }
              }
            }
          }
        }
        if (!notificationsActive) {
          existingItems.forEach { CoolOffReminderScheduler.cancelForItem(appContext, it.id) }
        }
        nowFlow.value = System.currentTimeMillis()
        CoolOffWidgetProvider.requestRefresh(appContext)
        val message = when {
          uniqueNewItems.isEmpty() && skippedDuplicates > 0 ->
            appContext.getString(R.string.toast_import_all_dups, skippedDuplicates)
          skippedDuplicates > 0 ->
            appContext.getString(R.string.toast_import_with_dups, uniqueNewItems.size, skippedDuplicates)
          else ->
            appContext.getString(R.string.toast_import_success, uniqueNewItems.size)
        }
        _events.emit(VaultEvent.ShowMessage(message))
      }.onFailure {
        _events.emit(VaultEvent.ShowMessage(appContext.getString(R.string.toast_backup_unreadable)))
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
