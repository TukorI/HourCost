package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.CartImportParser
import com.example.domain.CoolOffCalculators
import com.example.domain.SupporterThemeStyle
import com.example.notifications.CoolOffReminderScheduler
import com.example.ui.AppLanguage
import com.example.ui.AppLockManager
import com.example.ui.CoolOffUiState
import com.example.ui.LanguageManager
import com.example.ui.components.SupporterSettingsCard
import com.example.ui.theme.MonoMediumStyle
import java.util.Locale

private val defaultCooldownChoices = listOf(24, 48, 72, 168, 336, 720)
private val currencyChoices = listOf("€", "CHF", "$")

enum class SettingsSection { INCOME, APP, GOAL, BACKUP, SUPPORTER }
private enum class IncomeInputMode { QUICK, WORK, BUDGET }

private tailrec fun Context.findActivity(): Activity? = when (this) {
  is Activity -> this
  is ContextWrapper -> baseContext.findActivity()
  else -> null
}

@Composable
fun SettingsScreen(
  uiState: CoolOffUiState,
  onSaveHourlyWage: (Long) -> Unit,
  onSaveFreeIncomeProfile: (
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
    weeklyWorkHours: Double,
    dailyCommuteMinutes: Int,
    workDaysPerWeek: Int,
  ) -> Unit,
  onSaveBudgetProfile: (
    monthlyNetCents: Long,
    monthlyFixedCostsCents: Long,
  ) -> Unit,
  onSelectDefaultCooldown: (Int) -> Unit,
  onSelectCurrency: (String) -> Unit,
  onSaveGoal: (String, Long) -> Unit,
  onSetDiscreetMode: (Boolean) -> Unit,
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onSetAutoCooldownByPrice: (Boolean) -> Unit = {},
  onSetAppLockEnabled: (Boolean) -> Unit = {},
  onUnlockSupporter: () -> Unit,
  onSelectThemeStyle: (SupporterThemeStyle) -> Unit,
  buildExportCsv: () -> String,
  buildExportJson: () -> String,
  onImportBackupJson: (String) -> Unit,
  onOpenCartImport: () -> Unit = {},
  onShowToast: (String) -> Unit,
  requestedSection: SettingsSection? = null,
  sectionRequestNonce: Int = 0,
  modifier: Modifier = Modifier,
) {
  val settings = uiState.settings
  val context = LocalContext.current

  // Start with requested section (or Income for first-time setup); otherwise keep all sections cleanly folded.
  var expandedSection by rememberSaveable {
    mutableStateOf(requestedSection ?: if (!settings.setupBannerDismissed) SettingsSection.INCOME else null)
  }
  var appliedSectionNonce by rememberSaveable { mutableIntStateOf(sectionRequestNonce) }
  LaunchedEffect(sectionRequestNonce, requestedSection) {
    if (sectionRequestNonce != appliedSectionNonce) {
      requestedSection?.let { expandedSection = it }
      appliedSectionNonce = sectionRequestNonce
    }
  }
  var incomeMode by rememberSaveable(settings.budgetMode, settings.useFreeIncomeMode) {
    mutableStateOf(
      when {
        settings.budgetMode -> IncomeInputMode.BUDGET
        settings.useFreeIncomeMode -> IncomeInputMode.WORK
        else -> IncomeInputMode.QUICK
      },
    )
  }
  var selectedLanguage by remember {
    mutableStateOf(LanguageManager.getSavedLanguage(context))
  }

  var wageText by rememberSaveable(settings.hourlyWageCents) {
    mutableStateOf(String.format(Locale.getDefault(), "%.2f", settings.hourlyWageCents / 100.0))
  }
  var monthlyNetText by rememberSaveable(settings.monthlyNetCents) {
    mutableStateOf(
      if (settings.monthlyNetCents <= 0L) ""
      else if (settings.monthlyNetCents % 100L == 0L) (settings.monthlyNetCents / 100L).toString()
      else String.format(Locale.getDefault(), "%.2f", settings.monthlyNetCents / 100.0),
    )
  }
  var fixedCostsText by rememberSaveable(settings.monthlyFixedCostsCents) {
    mutableStateOf(
      if (settings.monthlyFixedCostsCents <= 0L) ""
      else if (settings.monthlyFixedCostsCents % 100L == 0L) (settings.monthlyFixedCostsCents / 100L).toString()
      else String.format(Locale.getDefault(), "%.2f", settings.monthlyFixedCostsCents / 100.0),
    )
  }
  var weeklyHoursText by rememberSaveable(settings.weeklyWorkHours) {
    mutableStateOf(
      if (settings.weeklyWorkHours <= 0.0) ""
      else if (settings.weeklyWorkHours % 1.0 == 0.0) settings.weeklyWorkHours.toInt().toString()
      else String.format(Locale.getDefault(), "%.1f", settings.weeklyWorkHours),
    )
  }
  var commuteMinutesText by rememberSaveable(settings.dailyCommuteMinutes) {
    mutableStateOf(if (settings.dailyCommuteMinutes > 0) settings.dailyCommuteMinutes.toString() else "0")
  }
  var workDaysText by rememberSaveable(settings.workDaysPerWeek) {
    mutableStateOf(settings.workDaysPerWeek.toString())
  }
  var goalName by rememberSaveable(settings.savingsGoalName) { mutableStateOf(settings.savingsGoalName) }
  var goalTargetText by rememberSaveable(settings.savingsGoalCents) {
    mutableStateOf(
      if (settings.savingsGoalCents <= 0L) ""
      else if (settings.savingsGoalCents % 100L == 0L) (settings.savingsGoalCents / 100L).toString()
      else String.format(Locale.getDefault(), "%.2f", settings.savingsGoalCents / 100.0),
    )
  }

  val previewFreeWage = remember(monthlyNetText, fixedCostsText, weeklyHoursText, commuteMinutesText, workDaysText) {
    val net = CoolOffCalculators.parsePriceToCents(monthlyNetText) ?: return@remember null
    val fixed = if (fixedCostsText.isBlank()) 0L else CoolOffCalculators.parsePriceToCents(fixedCostsText) ?: return@remember null
    val wk = weeklyHoursText.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0.0 } ?: return@remember null
    val commute = if (commuteMinutesText.isBlank()) 0 else commuteMinutesText.trim().toIntOrNull()?.takeIf { it in 0..360 } ?: return@remember null
    val days = if (workDaysText.isBlank()) 5 else workDaysText.trim().toIntOrNull()?.takeIf { it in 1..7 } ?: return@remember null
    CoolOffCalculators.computeFreeHourlyWageCents(net, fixed, wk, commute, days)
  }

  val previewFreeBudgetCents = remember(monthlyNetText, fixedCostsText) {
    val net = CoolOffCalculators.parsePriceToCents(monthlyNetText) ?: return@remember null
    val fixed = if (fixedCostsText.isBlank()) 0L else CoolOffCalculators.parsePriceToCents(fixedCostsText) ?: return@remember null
    if (net <= 0L) null else net - fixed
  }
  val workHoursParsed = remember(weeklyHoursText) {
    if (weeklyHoursText.isBlank()) 0.0
    else weeklyHoursText.trim().replace(',', '.').toDoubleOrNull()
  }
  val isWorkModeBudgetFallback = workHoursParsed == 0.0

  val lifecycleOwner = LocalLifecycleOwner.current
  var hasNotificationPermission by remember {
    mutableStateOf(CoolOffReminderScheduler.hasNotificationPermission(context))
  }
  var canUseDeviceLock by remember {
    mutableStateOf(AppLockManager.canAuthenticate(context))
  }
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = CoolOffReminderScheduler.hasNotificationPermission(context)
        canUseDeviceLock = AppLockManager.canAuthenticate(context)
        selectedLanguage = LanguageManager.getSavedLanguage(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted
    onSetNotificationsEnabled(granted)
    if (!granted) onShowToast(context.getString(R.string.toast_notif_denied))
  }

  val exportCsvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv"),
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use {
          it.write(buildExportCsv().toByteArray(Charsets.UTF_8))
        } ?: error("Failed to open output stream")
      }.onSuccess {
        onShowToast(context.getString(R.string.toast_csv_saved))
      }.onFailure {
        onShowToast(context.getString(R.string.toast_csv_failed))
      }
    }
  }

  val exportJsonLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openOutputStream(uri)?.use {
          it.write(buildExportJson().toByteArray(Charsets.UTF_8))
        } ?: error("Failed to open output stream")
      }.onSuccess {
        onShowToast(context.getString(R.string.toast_json_saved))
      }.onFailure {
        onShowToast(context.getString(R.string.toast_json_failed))
      }
    }
  }

  val importJsonLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          CartImportParser.readStreamBounded(stream, 2 * 1024 * 1024)
        } ?: error("Empty file")
      }.onSuccess { content ->
        onImportBackupJson(content)
      }.onFailure {
        onShowToast(context.getString(R.string.toast_import_failed))
      }
    }
  }

  val perMonthUnit = stringResource(R.string.unit_per_month)
  val incomeSummary = when {
    settings.discreetMode -> "•••"
    settings.budgetMode && settings.freeMonthlyBudgetCents > 0L ->
      "${CoolOffCalculators.formatMoneyWholeIfClean(settings.freeMonthlyBudgetCents, settings.currencySymbol)}$perMonthUnit"
    settings.budgetMode ->
      stringResource(R.string.settings_budget_zero_summary, settings.currencySymbol)
    else -> "${CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol)}/h"
  }
  val langLabel = when (selectedLanguage) {
    AppLanguage.SYSTEM -> stringResource(R.string.settings_lang_system)
    AppLanguage.GERMAN -> stringResource(R.string.settings_lang_de)
    AppLanguage.ENGLISH -> stringResource(R.string.settings_lang_en)
  }
  val cooldownSummary = if (settings.autoCooldownByPrice) {
    stringResource(R.string.settings_auto_cooldown_short)
  } else {
    CoolOffCalculators.formatCooldownLabel(settings.defaultCooldownHours)
  }
  val appSummary = "$langLabel · $cooldownSummary · ${settings.currencySymbol}"
  val goalSummary = if (settings.savingsGoalName.isNotBlank() && settings.savingsGoalCents > 0L) {
    if (settings.discreetMode) {
      settings.savingsGoalName
    } else {
      "${settings.savingsGoalName} · ${CoolOffCalculators.formatMoneyWholeIfClean(settings.savingsGoalCents, settings.currencySymbol)}"
    }
  } else {
    stringResource(R.string.settings_sec_goal_empty)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "settings_header") {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 4.dp),
      )
    }

    // 1. Income & Budget
    item(key = "sec_income") {
      SettingsAccordionSection(
        title = stringResource(R.string.settings_sec_income),
        summary = incomeSummary,
        icon = Icons.Rounded.Calculate,
        expanded = expandedSection == SettingsSection.INCOME,
        onToggle = {
          expandedSection = if (expandedSection == SettingsSection.INCOME) null else SettingsSection.INCOME
        },
        testTag = "section_income",
        modifier = Modifier.widthIn(max = 640.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = incomeMode == IncomeInputMode.QUICK,
            onClick = { incomeMode = IncomeInputMode.QUICK },
            label = {
              Text(
                text = stringResource(R.string.settings_mode_quick),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp),
          )
          FilterChip(
            selected = incomeMode == IncomeInputMode.WORK,
            onClick = {
              incomeMode = IncomeInputMode.WORK
              if (weeklyHoursText.isBlank()) weeklyHoursText = "10"
            },
            label = {
              Text(
                text = stringResource(R.string.settings_mode_work),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp),
          )
          FilterChip(
            selected = incomeMode == IncomeInputMode.BUDGET,
            onClick = { incomeMode = IncomeInputMode.BUDGET },
            label = {
              Text(
                text = stringResource(R.string.settings_mode_budget),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        when (incomeMode) {
          IncomeInputMode.QUICK -> {
            val previewQuickWageCents = remember(wageText, settings.hourlyWageCents) {
              CoolOffCalculators.parsePriceToCents(wageText)?.takeIf { it >= 100L }
                ?: settings.hourlyWageCents
            }
            Text(
              text = stringResource(
                R.string.settings_wage_example,
                settings.currencySymbol,
                CoolOffCalculators.formatWorkTimeDiscreet(10_000L, previewQuickWageCents, settings.discreetMode),
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OutlinedTextField(
                value = wageText,
                onValueChange = { wageText = it },
                label = { Text(stringResource(R.string.settings_direct_wage_label, settings.currencySymbol)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                  .weight(1f)
                  .testTag("settings_wage_input"),
              )
              Button(
                onClick = {
                  val cents = CoolOffCalculators.parsePriceToCents(wageText)
                  if (cents != null && cents >= 100L) {
                    onSaveHourlyWage(cents)
                  } else {
                    onShowToast(context.getString(R.string.toast_invalid_wage, settings.currencySymbol))
                  }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                  .heightIn(min = 52.dp)
                  .testTag("settings_save_wage_button"),
              ) {
                Text(stringResource(R.string.settings_set_cta))
              }
            }
          }

          IncomeInputMode.WORK -> {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = weeklyHoursText == "40",
                onClick = {
                  if (monthlyNetText.isBlank()) monthlyNetText = "2400"
                  if (fixedCostsText.isBlank()) fixedCostsText = "1200"
                  weeklyHoursText = "40"
                  workDaysText = "5"
                  commuteMinutesText = "45"
                },
                label = { Text(stringResource(R.string.settings_preset_fulltime)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("preset_fulltime"),
              )
              FilterChip(
                selected = weeklyHoursText == "10",
                onClick = {
                  if (monthlyNetText.isBlank()) monthlyNetText = "900"
                  if (fixedCostsText.isBlank()) fixedCostsText = "450"
                  weeklyHoursText = "10"
                  workDaysText = "2"
                  commuteMinutesText = "30"
                },
                label = { Text(stringResource(R.string.settings_preset_parttime)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("preset_parttime"),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.settings_guide_work),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = monthlyNetText,
                onValueChange = { monthlyNetText = it },
                label = { Text(stringResource(R.string.settings_net_label), maxLines = 1) },
                placeholder = { Text("1800") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("free_net_input"),
              )
              OutlinedTextField(
                value = fixedCostsText,
                onValueChange = { fixedCostsText = it },
                label = { Text(stringResource(R.string.settings_fixed_label), maxLines = 1) },
                placeholder = { Text("900") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("free_fixed_input"),
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = weeklyHoursText,
                onValueChange = { weeklyHoursText = it },
                label = { Text(stringResource(R.string.settings_weekly_hours_label), maxLines = 1) },
                placeholder = { Text("10") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("free_weekly_hours_input"),
              )
              OutlinedTextField(
                value = workDaysText,
                onValueChange = { workDaysText = it.filter { ch -> ch.isDigit() }.take(1) },
                label = { Text(stringResource(R.string.settings_work_days_label), maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = commuteMinutesText,
              onValueChange = { commuteMinutesText = it.filter { ch -> ch.isDigit() }.take(3) },
              label = { Text(stringResource(R.string.settings_commute_label), maxLines = 1) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              modifier = Modifier.fillMaxWidth(),
            )
            if (isWorkModeBudgetFallback) {
              previewFreeBudgetCents?.let { freeBudget ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = if (freeBudget > 0L) {
                    stringResource(
                      R.string.settings_budget_preview,
                      CoolOffCalculators.formatMoneyWholeIfClean(freeBudget, settings.currencySymbol),
                      settings.currencySymbol,
                      CoolOffCalculators.formatBudgetShareHint(5_000L, freeBudget).orEmpty(),
                    )
                  } else {
                    stringResource(R.string.settings_budget_tight_preview, settings.currencySymbol)
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = if (freeBudget > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                )
              }
            } else {
              previewFreeWage?.let { previewCents ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = stringResource(
                    R.string.settings_free_preview,
                    CoolOffCalculators.formatMoneyWholeIfClean(previewCents, settings.currencySymbol),
                    settings.currencySymbol,
                    CoolOffCalculators.formatWorkTime(12_000L, previewCents),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              if (previewFreeBudgetCents != null && previewFreeBudgetCents <= 0L) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                  text = stringResource(R.string.settings_budget_tight_preview, settings.currencySymbol),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.tertiary,
                )
              }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
              onClick = {
                val net = CoolOffCalculators.parsePriceToCents(monthlyNetText)
                if (net == null || net <= 0L) {
                  onShowToast(context.getString(R.string.toast_budget_invalid))
                  return@FilledTonalButton
                }
                val fixed = if (fixedCostsText.isBlank()) 0L else CoolOffCalculators.parsePriceToCents(fixedCostsText) ?: run {
                  onShowToast(context.getString(R.string.toast_invalid_fixed))
                  return@FilledTonalButton
                }
                val wk = workHoursParsed
                if (wk == null || wk < 0.0 || wk > 168.0) {
                  onShowToast(context.getString(R.string.toast_invalid_net_hours))
                  return@FilledTonalButton
                }
                // Automatically switch to Budget Mode when hours are 0 (as promised by label "0=Budget")
                // or when fixed costs leave no positive hourly margin.
                if (wk == 0.0 || net <= fixed) {
                  incomeMode = IncomeInputMode.BUDGET
                  onSaveBudgetProfile(net, fixed)
                  return@FilledTonalButton
                }
                val commute = if (commuteMinutesText.isBlank()) 0 else commuteMinutesText.trim().toIntOrNull()?.takeIf { it in 0..360 } ?: run {
                  onShowToast(context.getString(R.string.toast_invalid_commute))
                  return@FilledTonalButton
                }
                val days = if (workDaysText.isBlank()) 5 else workDaysText.trim().toIntOrNull()?.takeIf { it in 1..7 } ?: run {
                  onShowToast(context.getString(R.string.toast_invalid_days))
                  return@FilledTonalButton
                }
                onSaveFreeIncomeProfile(net, fixed, wk, commute, days)
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("save_free_income_button"),
            ) {
              Text(
                stringResource(
                  if (isWorkModeBudgetFallback || (previewFreeBudgetCents != null && previewFreeBudgetCents <= 0L)) {
                    R.string.settings_apply_budget_cta
                  } else {
                    R.string.settings_apply_honest_cta
                  },
                ),
              )
            }
          }

          IncomeInputMode.BUDGET -> {
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = monthlyNetText == "934",
                onClick = {
                  monthlyNetText = "934"
                  fixedCostsText = "550"
                },
                label = { Text(stringResource(R.string.settings_preset_student)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("preset_student"),
              )
              FilterChip(
                selected = monthlyNetText == "563",
                onClick = {
                  monthlyNetText = "563"
                  fixedCostsText = "150"
                },
                label = { Text(stringResource(R.string.settings_preset_budget)) },
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .testTag("preset_budget"),
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = stringResource(R.string.settings_guide_budget),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = monthlyNetText,
                onValueChange = { monthlyNetText = it },
                label = { Text(stringResource(R.string.settings_net_budget_label), maxLines = 1) },
                placeholder = { Text("563") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("free_net_input"),
              )
              OutlinedTextField(
                value = fixedCostsText,
                onValueChange = { fixedCostsText = it },
                label = { Text(stringResource(R.string.settings_fixed_label), maxLines = 1) },
                placeholder = { Text("150") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("free_fixed_input"),
              )
            }
            previewFreeBudgetCents?.let { freeBudget ->
              Spacer(modifier = Modifier.height(10.dp))
              Text(
                text = if (freeBudget > 0L) {
                  stringResource(
                    R.string.settings_budget_preview,
                    CoolOffCalculators.formatMoneyWholeIfClean(freeBudget, settings.currencySymbol),
                    settings.currencySymbol,
                    CoolOffCalculators.formatBudgetShareHint(5_000L, freeBudget).orEmpty(),
                  )
                } else {
                  stringResource(R.string.settings_budget_tight_preview, settings.currencySymbol)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (freeBudget > 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
              onClick = {
                val net = CoolOffCalculators.parsePriceToCents(monthlyNetText)
                if (net == null || net <= 0L) {
                  onShowToast(context.getString(R.string.toast_budget_invalid))
                  return@FilledTonalButton
                }
                val fixed = if (fixedCostsText.isBlank()) 0L else CoolOffCalculators.parsePriceToCents(fixedCostsText) ?: run {
                  onShowToast(context.getString(R.string.toast_invalid_fixed))
                  return@FilledTonalButton
                }
                onSaveBudgetProfile(net, fixed)
              },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("save_free_income_button"),
            ) {
              Text(stringResource(R.string.settings_apply_budget_cta))
            }
          }
        }
      }
    }

    // 2. Language & App
    item(key = "sec_app") {
      SettingsAccordionSection(
        title = stringResource(R.string.settings_sec_app),
        summary = appSummary,
        icon = Icons.Outlined.Translate,
        expanded = expandedSection == SettingsSection.APP,
        onToggle = {
          expandedSection = if (expandedSection == SettingsSection.APP) null else SettingsSection.APP
        },
        testTag = "section_app",
        modifier = Modifier.widthIn(max = 640.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_language_heading),
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          listOf(
            AppLanguage.SYSTEM to R.string.settings_lang_system,
            AppLanguage.GERMAN to R.string.settings_lang_de,
            AppLanguage.ENGLISH to R.string.settings_lang_en,
          ).forEach { (lang, labelRes) ->
            FilterChip(
              selected = selectedLanguage == lang,
              onClick = {
                selectedLanguage = lang
                context.findActivity()?.let { activity ->
                  LanguageManager.applyLanguage(activity, lang)
                }
              },
              label = { Text(stringResource(labelRes)) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("lang_chip_${lang.name.lowercase(Locale.ROOT)}"),
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.settings_sec_app),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.settings_version_label, "1.4.0"),
            style = MonoMediumStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = stringResource(R.string.settings_sec_app),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text = stringResource(R.string.settings_version_label, "1.4.0"),
            style = MonoMediumStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          val notificationsEffectivelyOn = settings.notificationsEnabled && hasNotificationPermission
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_notif_title),
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = stringResource(
                if (settings.notificationsEnabled && !hasNotificationPermission) {
                  R.string.settings_notif_missing_perm
                } else {
                  R.string.settings_notif_body
                },
              ),
              style = MaterialTheme.typography.bodySmall,
              color = if (settings.notificationsEnabled && !hasNotificationPermission) {
                MaterialTheme.colorScheme.secondary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
          Switch(
            checked = notificationsEffectivelyOn,
            onCheckedChange = { enable ->
              if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !CoolOffReminderScheduler.hasNotificationPermission(context)
              ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                onSetNotificationsEnabled(enable)
              }
            },
            modifier = Modifier.testTag("notifications_switch"),
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.VisibilityOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_incognito_title),
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = stringResource(R.string.settings_incognito_body),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = settings.discreetMode,
            onCheckedChange = onSetDiscreetMode,
            modifier = Modifier.testTag("discreet_mode_switch"),
          )
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.Fingerprint,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_app_lock_title),
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = stringResource(
                if (canUseDeviceLock) R.string.settings_app_lock_body else R.string.settings_app_lock_unavailable,
              ),
              style = MaterialTheme.typography.bodySmall,
              color = if (canUseDeviceLock) {
                MaterialTheme.colorScheme.onSurfaceVariant
              } else {
                MaterialTheme.colorScheme.secondary
              },
            )
          }
          Switch(
            checked = settings.appLockEnabled && canUseDeviceLock,
            onCheckedChange = { enable ->
              if (enable && !canUseDeviceLock) {
                onShowToast(context.getString(R.string.toast_app_lock_unavailable))
              } else {
                onSetAppLockEnabled(enable)
              }
            },
            modifier = Modifier.testTag("app_lock_switch"),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.settings_default_cooldown),
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          defaultCooldownChoices.forEach { hours ->
            FilterChip(
              selected = settings.defaultCooldownHours == hours,
              onClick = { onSelectDefaultCooldown(hours) },
              label = { Text(CoolOffCalculators.formatCooldownLabel(hours)) },
              modifier = Modifier.heightIn(min = 48.dp),
            )
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.AutoAwesome,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.settings_auto_cooldown_title),
              style = MaterialTheme.typography.titleSmall,
            )
            Text(
              text = stringResource(R.string.settings_auto_cooldown_body, settings.currencySymbol),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = settings.autoCooldownByPrice,
            onCheckedChange = onSetAutoCooldownByPrice,
            modifier = Modifier.testTag("auto_cooldown_switch"),
          )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.settings_currency),
          style = MaterialTheme.typography.titleSmall,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          currencyChoices.forEach { symbol ->
            FilterChip(
              selected = settings.currencySymbol == symbol,
              onClick = { onSelectCurrency(symbol) },
              label = { Text(symbol, style = MonoMediumStyle) },
              modifier = Modifier.heightIn(min = 48.dp),
            )
          }
        }
      }
    }

    // 3. Savings Goal
    item(key = "sec_goal") {
      SettingsAccordionSection(
        title = stringResource(R.string.settings_sec_goal),
        summary = goalSummary,
        icon = Icons.Rounded.Flag,
        expanded = expandedSection == SettingsSection.GOAL,
        onToggle = {
          expandedSection = if (expandedSection == SettingsSection.GOAL) null else SettingsSection.GOAL
        },
        testTag = "section_goal",
        modifier = Modifier.widthIn(max = 640.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_goal_body),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
          value = goalName,
          onValueChange = { goalName = it },
          label = { Text(stringResource(R.string.settings_goal_name_label)) },
          placeholder = { Text(stringResource(R.string.settings_goal_name_placeholder)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
          value = goalTargetText,
          onValueChange = { goalTargetText = it },
          label = { Text(stringResource(R.string.settings_goal_target_label, settings.currencySymbol)) },
          placeholder = { Text("800") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(
          onClick = {
            val trimmedName = goalName.trim()
            val parsedCents = if (goalTargetText.isBlank()) 0L else CoolOffCalculators.parsePriceToCents(goalTargetText)
            if (parsedCents == null) {
              onShowToast(context.getString(R.string.toast_invalid_goal_amount))
            } else if (trimmedName.isNotEmpty() && parsedCents <= 0L) {
              onShowToast(context.getString(R.string.toast_invalid_goal_positive, settings.currencySymbol))
            } else if (trimmedName.isEmpty() && parsedCents > 0L) {
              onShowToast(context.getString(R.string.toast_invalid_goal_name))
            } else {
              onSaveGoal(trimmedName, parsedCents)
            }
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("settings_save_goal_button"),
        ) {
          Text(stringResource(R.string.settings_goal_save_cta))
        }
      }
    }

    // 4. Backup & Export
    item(key = "sec_backup") {
      SettingsAccordionSection(
        title = stringResource(R.string.settings_sec_backup),
        summary = stringResource(R.string.settings_sec_backup_sub),
        icon = Icons.Outlined.Lock,
        expanded = expandedSection == SettingsSection.BACKUP,
        onToggle = {
          expandedSection = if (expandedSection == SettingsSection.BACKUP) null else SettingsSection.BACKUP
        },
        testTag = "section_backup",
        modifier = Modifier.widthIn(max = 640.dp),
      ) {
        Text(
          text = stringResource(R.string.settings_data_body),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = { exportJsonLauncher.launch("hourcost_backup.json") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("export_json_button"),
          ) {
            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_export_json), maxLines = 1)
          }
          OutlinedButton(
            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain")) },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("import_json_button"),
          ) {
            Icon(Icons.Outlined.Upload, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_import_json), maxLines = 1)
          }
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
          onClick = { exportCsvLauncher.launch("hourcost_export.csv") },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("export_csv_button"),
        ) {
          Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.settings_export_csv))
        }
        Spacer(modifier = Modifier.height(8.dp))
        FilledTonalButton(
          onClick = onOpenCartImport,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("settings_import_cart_button"),
        ) {
          Icon(Icons.Rounded.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.settings_import_cart_cta))
        }
      }
    }

    // 5. Coffee & Supporter
    item(key = "sec_supporter") {
      val supporterBadge = stringResource(
        if (settings.isSupporter) R.string.supporter_badge_unlocked else R.string.supporter_badge_foss,
      )
      SettingsAccordionSection(
        title = stringResource(R.string.settings_sec_supporter),
        summary = supporterBadge,
        icon = Icons.Outlined.LocalCafe,
        expanded = expandedSection == SettingsSection.SUPPORTER,
        onToggle = {
          expandedSection = if (expandedSection == SettingsSection.SUPPORTER) null else SettingsSection.SUPPORTER
        },
        testTag = "section_supporter",
        modifier = Modifier.widthIn(max = 640.dp),
      ) {
        SupporterSettingsCard(
          settings = settings,
          totalSavedCents = uiState.totalSavedCents,
          onUnlockSupporter = onUnlockSupporter,
          onSelectThemeStyle = onSelectThemeStyle,
          onShowToast = onShowToast,
          showOuterCard = false,
        )
      }
    }
  }
}

@Composable
private fun SettingsAccordionSection(
  title: String,
  summary: String,
  icon: ImageVector,
  expanded: Boolean,
  onToggle: () -> Unit,
  testTag: String,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = 1.dp,
      color = if (expanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 64.dp)
          .clip(RoundedCornerShape(18.dp))
          .clickable(onClick = onToggle)
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (expanded) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (expanded) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier
              .padding(8.dp)
              .size(19.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      AnimatedVisibility(
        visible = expanded,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
        ) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          Spacer(modifier = Modifier.height(12.dp))
          content()
        }
      }
    }
  }
}
