package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.domain.CoolOffCalculators
import com.example.domain.SupporterThemeStyle
import com.example.notifications.CoolOffReminderScheduler
import com.example.ui.CoolOffUiState
import com.example.ui.components.SupporterSettingsCard
import com.example.ui.theme.MonoMediumStyle
import java.util.Locale

private val defaultCooldownChoices = listOf(24, 48, 72, 168, 336, 720)
private val currencyChoices = listOf("€", "CHF", "$")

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
  onSelectDefaultCooldown: (Int) -> Unit,
  onSelectCurrency: (String) -> Unit,
  onSaveGoal: (String, Long) -> Unit,
  onSetDiscreetMode: (Boolean) -> Unit,
  onSetNotificationsEnabled: (Boolean) -> Unit,
  onUnlockSupporter: () -> Unit,
  onSelectThemeStyle: (SupporterThemeStyle) -> Unit,
  buildExportCsv: () -> String,
  buildExportJson: () -> String,
  onImportBackupJson: (String) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val settings = uiState.settings
  val context = LocalContext.current

  var wageText by rememberSaveable(settings.hourlyWageCents) {
    mutableStateOf(
      String.format(Locale.getDefault(), "%.2f", settings.hourlyWageCents / 100.0),
    )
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
      if (settings.weeklyWorkHours % 1.0 == 0.0) settings.weeklyWorkHours.toInt().toString()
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

  val previewFreeWage = remember(
    monthlyNetText,
    fixedCostsText,
    weeklyHoursText,
    commuteMinutesText,
    workDaysText,
  ) {
    val net = CoolOffCalculators.parsePriceToCents(monthlyNetText) ?: return@remember null
    val fixed = if (fixedCostsText.isBlank()) {
      0L
    } else {
      CoolOffCalculators.parsePriceToCents(fixedCostsText) ?: return@remember null
    }
    val wk = weeklyHoursText.replace(',', '.').toDoubleOrNull() ?: return@remember null
    val commute = if (commuteMinutesText.isBlank()) {
      0
    } else {
      commuteMinutesText.trim().toIntOrNull()?.takeIf { it in 0..360 } ?: return@remember null
    }
    val days = if (workDaysText.isBlank()) {
      5
    } else {
      workDaysText.trim().toIntOrNull()?.takeIf { it in 1..7 } ?: return@remember null
    }
    CoolOffCalculators.computeFreeHourlyWageCents(net, fixed, wk, commute, days)
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  var hasNotificationPermission by remember {
    mutableStateOf(CoolOffReminderScheduler.hasNotificationPermission(context))
  }
  DisposableEffect(lifecycleOwner, context) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        hasNotificationPermission = CoolOffReminderScheduler.hasNotificationPermission(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    hasNotificationPermission = granted
    if (granted) {
      onSetNotificationsEnabled(true)
    } else {
      onSetNotificationsEnabled(false)
      onShowToast(context.getString(R.string.toast_notif_denied))
    }
  }

  val exportCsvLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("text/csv"),
  ) { uri ->
    if (uri != null) {
      runCatching {
        val stream = context.contentResolver.openOutputStream(uri)
          ?: error("Failed to open output stream")
        stream.use { it.write(buildExportCsv().toByteArray(Charsets.UTF_8)) }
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
        val stream = context.contentResolver.openOutputStream(uri)
          ?: error("Failed to open output stream")
        stream.use { it.write(buildExportJson().toByteArray(Charsets.UTF_8)) }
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
        context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
          it.readText()
        } ?: error("Empty file")
      }.onSuccess { content ->
        onImportBackupJson(content)
      }.onFailure {
        onShowToast(context.getString(R.string.toast_import_failed))
      }
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "settings_header") {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }

    item(key = "wage_card") {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Calculate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(
                if (settings.useFreeIncomeMode) R.string.settings_wage_free_title else R.string.settings_wage_direct_title,
              ),
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(
              R.string.settings_wage_example,
              settings.currencySymbol,
              CoolOffCalculators.formatWorkTime(10_000L, settings.hourlyWageCents),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
          )

          Spacer(modifier = Modifier.height(12.dp))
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

          Spacer(modifier = Modifier.height(14.dp))
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = stringResource(R.string.settings_honest_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.settings_honest_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = monthlyNetText,
                  onValueChange = { monthlyNetText = it },
                  label = { Text(stringResource(R.string.settings_net_label)) },
                  placeholder = { Text("2500") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("free_net_input"),
                )
                OutlinedTextField(
                  value = fixedCostsText,
                  onValueChange = { fixedCostsText = it },
                  label = { Text(stringResource(R.string.settings_fixed_label)) },
                  placeholder = { Text("1350") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier
                    .weight(1f)
                    .testTag("free_fixed_input"),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                  value = weeklyHoursText,
                  onValueChange = { weeklyHoursText = it },
                  label = { Text(stringResource(R.string.settings_weekly_hours_label), maxLines = 1) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = workDaysText,
                  onValueChange = { workDaysText = it },
                  label = { Text(stringResource(R.string.settings_work_days_label), maxLines = 1) },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.weight(1f),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              OutlinedTextField(
                value = commuteMinutesText,
                onValueChange = { commuteMinutesText = it },
                label = { Text(stringResource(R.string.settings_commute_label), maxLines = 1) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
              )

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

              Spacer(modifier = Modifier.height(10.dp))
              FilledTonalButton(
                onClick = {
                  val net = CoolOffCalculators.parsePriceToCents(monthlyNetText)
                  val wk = weeklyHoursText.replace(',', '.').toDoubleOrNull()
                  if (net == null || net <= 0L || wk == null || wk <= 0.0 || wk > 168.0) {
                    onShowToast(context.getString(R.string.toast_invalid_net_hours))
                    return@FilledTonalButton
                  }
                  val fixed = if (fixedCostsText.isBlank()) {
                    0L
                  } else {
                    CoolOffCalculators.parsePriceToCents(fixedCostsText) ?: run {
                      onShowToast(context.getString(R.string.toast_invalid_fixed))
                      return@FilledTonalButton
                    }
                  }
                  val commute = if (commuteMinutesText.isBlank()) {
                    0
                  } else {
                    commuteMinutesText.trim().toIntOrNull()?.takeIf { it in 0..360 } ?: run {
                      onShowToast(context.getString(R.string.toast_invalid_commute))
                      return@FilledTonalButton
                    }
                  }
                  val days = if (workDaysText.isBlank()) {
                    5
                  } else {
                    workDaysText.trim().toIntOrNull()?.takeIf { it in 1..7 } ?: run {
                      onShowToast(context.getString(R.string.toast_invalid_days))
                      return@FilledTonalButton
                    }
                  }
                  onSaveFreeIncomeProfile(net, fixed, wk, commute, days)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .testTag("save_free_income_button"),
              ) {
                Text(stringResource(R.string.settings_apply_honest_cta))
              }
            }
          }
        }
      }
    }

    item(key = "supporter_card") {
      SupporterSettingsCard(
        settings = settings,
        totalSavedCents = uiState.totalSavedCents,
        onUnlockSupporter = onUnlockSupporter,
        onSelectThemeStyle = onSelectThemeStyle,
        onShowToast = onShowToast,
        modifier = Modifier.widthIn(max = 640.dp),
      )
    }

    item(key = "preferences_card") {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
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

          Spacer(modifier = Modifier.height(6.dp))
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

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = stringResource(R.string.settings_default_cooldown),
            style = MaterialTheme.typography.titleSmall,
          )
          Spacer(modifier = Modifier.height(8.dp))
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

          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.settings_currency),
            style = MaterialTheme.typography.titleSmall,
          )
          Spacer(modifier = Modifier.height(8.dp))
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
    }

    item(key = "goal_card") {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Flag,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.settings_goal_title),
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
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
              val parsedCents = if (goalTargetText.isBlank()) {
                0L
              } else {
                CoolOffCalculators.parsePriceToCents(goalTargetText)
              }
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
    }

    item(key = "export_card") {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.Lock,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.settings_data_title),
              style = MaterialTheme.typography.titleMedium,
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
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
              Icon(
                imageVector = Icons.Outlined.Download,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
              )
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
              Icon(
                imageVector = Icons.Outlined.Upload,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
              )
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
            Icon(
              imageVector = Icons.Outlined.Download,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.settings_export_csv))
          }
        }
      }
    }
  }
}
