package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.domain.SharedPurchaseDraft
import com.example.ui.components.AddItemSheet
import com.example.ui.components.CartImportSheet
import com.example.ui.components.ItemDetailSheet
import com.example.ui.screens.ArchiveScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SettingsSection
import com.example.ui.screens.VaultScreen
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class CoolOffTab(
  @StringRes val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
) {
  VAULT(R.string.nav_vault, Icons.Rounded.HourglassTop, Icons.Outlined.HourglassEmpty, "nav_vault"),
  ARCHIVE(R.string.nav_archive, Icons.Rounded.History, Icons.Outlined.History, "nav_archive"),
  SETTINGS(R.string.nav_settings, Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_settings"),
}

@Composable
fun CoolOffApp(viewModel: CoolOffViewModel) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val pendingDraft by viewModel.pendingDraft.collectAsStateWithLifecycle()
  val pendingCartImport by viewModel.pendingCartImport.collectAsStateWithLifecycle()
  val pendingOpenAdd by viewModel.pendingOpenAdd.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  val undoLabel = stringResource(R.string.action_undo)
  val browserFailedMsg = stringResource(R.string.toast_browser_failed)

  var currentTab by rememberSaveable { mutableStateOf(CoolOffTab.VAULT) }
  var requestedSettingsSection by rememberSaveable { mutableStateOf<SettingsSection?>(null) }
  var settingsSectionNonce by rememberSaveable { mutableIntStateOf(0) }
  var showAddSheet by rememberSaveable { mutableStateOf(false) }
  var showCartImportSheet by rememberSaveable { mutableStateOf(false) }
  var activeDraft by remember { mutableStateOf<SharedPurchaseDraft?>(null) }
  var activeCartRawText by remember { mutableStateOf<String?>(null) }
  var draftNonce by rememberSaveable { mutableIntStateOf(0) }
  var cartImportNonce by rememberSaveable { mutableIntStateOf(0) }
  var selectedItemId by rememberSaveable { mutableStateOf<Long?>(null) }

  fun openSettingsSection(section: SettingsSection) {
    requestedSettingsSection = section
    settingsSectionNonce += 1
    currentTab = CoolOffTab.SETTINGS
  }

  val selectedItem: CoolOffItem? = remember(selectedItemId, uiState.items) {
    selectedItemId?.let { id -> uiState.items.firstOrNull { it.id == id } }
  }

  LaunchedEffect(pendingDraft) {
    val draft = pendingDraft
    if (draft != null) {
      activeDraft = draft
      draftNonce += 1
      currentTab = CoolOffTab.VAULT
      selectedItemId = null
      showCartImportSheet = false
      showAddSheet = true
      viewModel.consumePendingDraft()
    }
  }

  LaunchedEffect(pendingCartImport) {
    val rawCart = pendingCartImport
    if (!rawCart.isNullOrBlank()) {
      activeCartRawText = rawCart
      cartImportNonce += 1
      currentTab = CoolOffTab.VAULT
      selectedItemId = null
      showAddSheet = false
      showCartImportSheet = true
      viewModel.consumePendingCartImport()
    }
  }

  LaunchedEffect(pendingOpenAdd) {
    if (pendingOpenAdd) {
      activeDraft = null
      currentTab = CoolOffTab.VAULT
      selectedItemId = null
      showCartImportSheet = false
      showAddSheet = true
      viewModel.consumePendingOpenAdd()
    }
  }

  LaunchedEffect(undoLabel) {
    viewModel.events.collectLatest { event ->
      when (event) {
        is VaultEvent.ShowMessage -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          val result = snackbarHostState.showSnackbar(
            message = event.text,
            actionLabel = if (event.undoItem != null) undoLabel else null,
            duration = SnackbarDuration.Short,
          )
          if (result == SnackbarResult.ActionPerformed && event.undoItem != null) {
            val prev = event.undoItem
            if (viewModel.uiState.value.items.any { it.id == prev.id }) {
              viewModel.undoDecision(prev)
            } else {
              viewModel.restoreDeletedItem(prev)
            }
          }
        }
      }
    }
  }

  if (currentTab != CoolOffTab.VAULT) {
    BackHandler { currentTab = CoolOffTab.VAULT }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      floatingActionButton = {
        if (currentTab == CoolOffTab.VAULT && !useNavRail) {
          ExtendedFloatingActionButton(
            onClick = {
              activeDraft = null
              showAddSheet = true
            },
            icon = {
              Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_chill_impulse),
              )
            },
            text = { Text(stringResource(R.string.fab_chill)) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("fab_park_item"),
          )
        }
      },
      bottomBar = {
        if (!useNavRail) {
          Column {
            HorizontalDivider(
              thickness = 0.5.dp,
              color = MaterialTheme.colorScheme.outlineVariant,
            )
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
              tonalElevation = 0.dp,
            ) {
              CoolOffTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val tabLabel = stringResource(tab.labelRes)
                NavigationBarItem(
                  selected = selected,
                  onClick = {
                    if (tab == CoolOffTab.SETTINGS) requestedSettingsSection = null
                    currentTab = tab
                  },
                  icon = {
                    Icon(
                      imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                      contentDescription = tabLabel,
                    )
                  },
                  label = { Text(tabLabel) },
                  modifier = Modifier.testTag(tab.testTag),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (useNavRail) {
          NavigationRail(
            containerColor = MaterialTheme.colorScheme.surface,
            modifier = Modifier.windowInsetsPadding(WindowInsets(0)),
            header = {
              FloatingActionButton(
                onClick = {
                  activeDraft = null
                  showAddSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                  .padding(top = 8.dp, bottom = 12.dp)
                  .testTag("rail_fab_park_item"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = stringResource(R.string.cd_chill_impulse),
                )
              }
            },
          ) {
            CoolOffTab.entries.forEach { tab ->
              val selected = currentTab == tab
              val tabLabel = stringResource(tab.labelRes)
              NavigationRailItem(
                selected = selected,
                onClick = {
                  if (tab == CoolOffTab.SETTINGS) requestedSettingsSection = null
                  currentTab = tab
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tabLabel,
                  )
                },
                label = { Text(tabLabel) },
                modifier = Modifier.testTag(tab.testTag),
              )
            }
          }
          Spacer(modifier = Modifier.width(4.dp))
        }

        Box(modifier = Modifier.weight(1f)) {
          Crossfade(targetState = currentTab, label = "cooloff_tab_switch") { tab ->
            when (tab) {
              CoolOffTab.VAULT -> VaultScreen(
                uiState = uiState,
                onParkNew = {
                  activeDraft = null
                  showAddSheet = true
                },
                onItemClick = { selectedItemId = it.id },
                onSkipItem = {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  viewModel.markSkipped(it)
                },
                onBuyItem = { viewModel.markBought(it) },
                onReflectItem = { item, answer ->
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  viewModel.saveReflection(item, answer)
                },
                onToggleDiscreet = { viewModel.toggleDiscreetMode() },
                onOpenSettings = { openSettingsSection(SettingsSection.INCOME) },
                onDismissSetupBanner = { viewModel.dismissSetupBanner() },
              )
              CoolOffTab.ARCHIVE -> ArchiveScreen(
                uiState = uiState,
                onSelectFilter = { viewModel.setArchiveFilter(it) },
                onSearchQueryChange = { viewModel.setArchiveSearchQuery(it) },
                onItemClick = { selectedItemId = it.id },
                onOpenSettings = { openSettingsSection(SettingsSection.SUPPORTER) },
                onShowToast = { msg ->
                  scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                  }
                },
              )
              CoolOffTab.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onSaveHourlyWage = { viewModel.updateHourlyWage(it) },
                onSaveFreeIncomeProfile = { net, fixed, weekly, commute, days ->
                  viewModel.saveFreeIncomeProfile(net, fixed, weekly, commute, days)
                },
                onSaveBudgetProfile = { net, fixed ->
                  viewModel.saveBudgetProfile(net, fixed)
                },
                onSelectDefaultCooldown = { viewModel.updateDefaultCooldown(it) },
                onSelectCurrency = { viewModel.updateCurrency(it) },
                onSaveGoal = { name, target -> viewModel.updateSavingsGoal(name, target) },
                onSetDiscreetMode = { viewModel.setDiscreetMode(it) },
                onSetNotificationsEnabled = { viewModel.setNotificationsEnabled(it) },
                onSetAutoCooldownByPrice = { viewModel.setAutoCooldownByPrice(it) },
                onSetAppLockEnabled = { viewModel.setAppLockEnabled(it) },
                onUnlockSupporter = { viewModel.unlockSupporter() },
                onSelectThemeStyle = { viewModel.selectThemeStyle(it) },
                buildExportCsv = { viewModel.buildExportCsv() },
                buildExportJson = { viewModel.buildExportJson() },
                onImportBackupJson = { viewModel.importBackupJson(it) },
                onOpenCartImport = {
                  activeCartRawText = null
                  showCartImportSheet = true
                },
                onShowToast = { msg ->
                  scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                  }
                },
                requestedSection = requestedSettingsSection,
                sectionRequestNonce = settingsSectionNonce,
              )
            }
          }
        }
      }
    }
  }

  if (showAddSheet) {
    AddItemSheet(
      settings = uiState.settings,
      initialDraft = activeDraft,
      draftNonce = draftNonce,
      onDismiss = {
        showAddSheet = false
        activeDraft = null
      },
      onOpenCartImport = {
        showAddSheet = false
        activeDraft = null
        activeCartRawText = null
        showCartImportSheet = true
      },
      onConfirm = { title, cents, category, mood, cooldownHours, note, sourceUrl, isSubscription ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        viewModel.parkNewItem(
          title = title,
          priceCents = cents,
          category = category,
          mood = mood,
          cooldownHours = cooldownHours,
          note = note,
          sourceUrl = sourceUrl,
          isSubscription = isSubscription,
        )
        showAddSheet = false
        activeDraft = null
      },
    )
  }

  if (showCartImportSheet) {
    CartImportSheet(
      settings = uiState.settings,
      initialRawText = activeCartRawText,
      importNonce = cartImportNonce,
      onDismiss = {
        showCartImportSheet = false
        activeCartRawText = null
      },
      onConfirmImport = { items, cooldownHours, mood ->
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.parkMultipleItems(items, cooldownHours, mood)
        showCartImportSheet = false
        activeCartRawText = null
      },
      onShowToast = { msg ->
        scope.launch {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
      },
    )
  }

  selectedItem?.let { item ->
    ItemDetailSheet(
      item = item,
      nowMillis = uiState.nowMillis,
      settings = uiState.settings,
      onDismiss = { selectedItemId = null },
      onSaveEdit = { title, priceCents, category, mood, sourceUrl, note, isSubscription ->
        viewModel.updateParkedItem(
          item = item,
          newTitle = title,
          newPriceCents = priceCents,
          newCategory = category,
          newMood = mood,
          newSourceUrl = sourceUrl,
          newNote = note,
          newIsSubscription = isSubscription,
        )
      },
      onSkip = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        viewModel.markSkipped(item)
        selectedItemId = null
      },
      onBuy = {
        viewModel.markBought(item)
        selectedItemId = null
      },
      onExtend24h = {
        viewModel.extendCooldown(item, 24)
        selectedItemId = null
      },
      onMoveBackToCooling = {
        if (item.itemStatus != ItemStatus.COOLING) {
          viewModel.moveBackToCooling(item, 24)
          selectedItemId = null
        }
      },
      onDelete = {
        viewModel.deleteItem(item)
        selectedItemId = null
      },
      onOpenLinkFailed = {
        scope.launch {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(
            message = browserFailedMsg,
            duration = SnackbarDuration.Short,
          )
        }
      },
    )
  }
}
