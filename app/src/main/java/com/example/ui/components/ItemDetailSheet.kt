package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.domain.SatireCopy
import com.example.ui.theme.MonoLargeStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private const val MAX_EDIT_CENTS = 100_000_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailSheet(
  item: CoolOffItem,
  nowMillis: Long,
  settings: UserSettings,
  onDismiss: () -> Unit,
  onSaveEdit: (
    title: String,
    priceCents: Long,
    category: ImpulseCategory,
    mood: ImpulseMood,
    sourceUrl: String,
    note: String,
    isSubscription: Boolean,
  ) -> Unit,
  onSkip: () -> Unit,
  onBuy: () -> Unit,
  onExtend24h: () -> Unit,
  onMoveBackToCooling: () -> Unit,
  onDelete: () -> Unit,
  onOpenLinkFailed: () -> Unit = {},
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val uriHandler = LocalUriHandler.current
  val remaining = (item.unlockAtMillis - nowMillis).coerceAtLeast(0L)
  val isReady = item.isReady(nowMillis)
  val progress = if (item.itemStatus == ItemStatus.COOLING) {
    CoolOffCalculators.coolingProgress(item.createdAtMillis, item.unlockAtMillis, nowMillis)
  } else {
    1f
  }

  fun initialEditPriceString(): String {
    val displayCents = if (item.isSubscription) item.monthlyPriceCents else item.priceCents
    return String.format(Locale.getDefault(), "%.2f", displayCents / 100.0)
  }

  var isEditing by rememberSaveable(item.id) { mutableStateOf(false) }
  var editTitle by rememberSaveable(item.id, item.title) { mutableStateOf(item.title) }
  var editIsSubscription by rememberSaveable(item.id, item.isSubscription) {
    mutableStateOf(item.isSubscription)
  }
  var editPrice by rememberSaveable(item.id, item.priceCents, item.isSubscription) {
    mutableStateOf(initialEditPriceString())
  }
  var editCategory by rememberSaveable(item.id, item.category) { mutableStateOf(item.itemCategory) }
  var editMood by rememberSaveable(item.id, item.mood) { mutableStateOf(item.itemMood) }
  var editUrl by rememberSaveable(item.id, item.sourceUrl) { mutableStateOf(item.sourceUrl) }
  var editNote by rememberSaveable(item.id, item.note) { mutableStateOf(item.note) }
  var showEarlyBuyConfirm by rememberSaveable(item.id) { mutableStateOf(false) }
  var todayPriceInput by rememberSaveable(item.id, item.priceCents) { mutableStateOf("") }

  fun resetEditFields() {
    editTitle = item.title
    editIsSubscription = item.isSubscription
    editPrice = initialEditPriceString()
    editCategory = item.itemCategory
    editMood = item.itemMood
    editUrl = item.sourceUrl
    editNote = item.note
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 22.dp)
        .padding(bottom = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
          ) {
            Text(
              text = "${item.itemCategory.label} · ${item.itemMood.label}",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
          }
          if (item.isSubscription) {
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = stringResource(R.string.badge_sub_year),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
              )
            }
          }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(
            onClick = {
              if (isEditing) {
                resetEditFields()
                isEditing = false
              } else {
                isEditing = true
              }
            },
            modifier = Modifier.testTag("detail_edit_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Edit,
              contentDescription = stringResource(R.string.cd_edit_item),
              tint = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
          }
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("detail_delete_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.Delete,
              contentDescription = stringResource(R.string.cd_delete_item),
              tint = MaterialTheme.colorScheme.error,
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }

      AnimatedVisibility(visible = isEditing) {
        val parsedEditCents = CoolOffCalculators.parsePriceToCents(editPrice)
        val effectiveEditCents = parsedEditCents
          ?.takeIf { it > 0L }
          ?.let { if (editIsSubscription) it * 12L else it }
          ?.takeIf { it in 1L..MAX_EDIT_CENTS }
        val editValid = editTitle.trim().isNotEmpty() && effectiveEditCents != null
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 6.dp),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = stringResource(R.string.detail_edit_heading),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = editTitle,
              onValueChange = { editTitle = it },
              label = { Text(stringResource(R.string.detail_field_title)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = editPrice,
              onValueChange = { editPrice = it },
              label = {
                Text(
                  stringResource(
                    if (editIsSubscription) R.string.add_field_price_sub_label else R.string.add_field_price_label,
                    settings.currencySymbol,
                  ),
                )
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable { editIsSubscription = !editIsSubscription }
                .padding(horizontal = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Autorenew,
                contentDescription = null,
                tint = if (editIsSubscription) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.add_sub_toggle_title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              Switch(
                checked = editIsSubscription,
                onCheckedChange = { editIsSubscription = it },
                modifier = Modifier.testTag("detail_edit_subscription_switch"),
              )
            }
            AnimatedVisibility(visible = editIsSubscription && parsedEditCents != null && parsedEditCents > 0L && effectiveEditCents != null) {
              val monthly = parsedEditCents ?: 0L
              val annual = effectiveEditCents ?: 0L
              if (monthly > 0L && annual > 0L) {
                Text(
                  text = stringResource(
                    R.string.add_sub_annual_preview,
                    CoolOffCalculators.formatMoney(annual, settings.currencySymbol),
                    CoolOffCalculators.formatMoney(monthly, settings.currencySymbol),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.padding(top = 2.dp, start = 4.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.add_category_heading),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ImpulseCategory.entries.forEach { cat ->
                FilterChip(
                  selected = editCategory == cat,
                  onClick = { editCategory = cat },
                  label = { Text(cat.label) },
                  modifier = Modifier.heightIn(min = 48.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = stringResource(R.string.detail_field_trigger),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              ImpulseMood.entries.forEach { option ->
                FilterChip(
                  selected = editMood == option,
                  onClick = { editMood = option },
                  label = { Text(option.label) },
                  modifier = Modifier.heightIn(min = 48.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = editUrl,
              onValueChange = { editUrl = it },
              label = { Text(stringResource(R.string.add_link_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
              value = editNote,
              onValueChange = { editNote = it },
              label = { Text(stringResource(R.string.detail_field_note)) },
              maxLines = 2,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(
                onClick = {
                  resetEditFields()
                  isEditing = false
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp),
              ) {
                Text(stringResource(R.string.action_cancel))
              }
              Button(
                onClick = {
                  val cents = effectiveEditCents ?: return@Button
                  onSaveEdit(
                    editTitle,
                    cents,
                    editCategory,
                    editMood,
                    editUrl,
                    editNote,
                    editIsSubscription,
                  )
                  isEditing = false
                },
                enabled = editValid,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 48.dp)
                  .testTag("detail_save_edit_button"),
              ) {
                Text(stringResource(R.string.action_save))
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      FrostCountdownRing(
        progress = progress,
        ringSize = 160.dp,
        strokeWidth = 8.dp,
        isReady = isReady || item.itemStatus == ItemStatus.SKIPPED,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          when (item.itemStatus) {
            ItemStatus.COOLING -> {
              Text(
                text = stringResource(if (isReady) R.string.detail_ring_thawed else R.string.detail_ring_ice),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = if (isReady) "00:00:00" else CoolOffCalculators.formatCountdown(remaining),
                style = MonoLargeStyle,
                color = if (isReady) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
              )
            }
            ItemStatus.SKIPPED -> {
              Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(34.dp),
              )
              Text(
                text = stringResource(R.string.detail_ring_saved),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
            ItemStatus.BOUGHT -> {
              Icon(
                imageVector = Icons.Rounded.ShoppingBag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(30.dp),
              )
              Text(
                text = stringResource(R.string.detail_ring_bought),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = item.title,
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = CoolOffCalculators.formatMoneyDiscreet(
          item.priceCents,
          settings.currencySymbol,
          settings.discreetMode,
        ),
        style = MonoLargeStyle,
        color = MaterialTheme.colorScheme.primary,
      )
      if (item.isSubscription && !settings.discreetMode) {
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = stringResource(
            R.string.detail_sub_breakdown,
            CoolOffCalculators.formatMoney(item.monthlyPriceCents, settings.currencySymbol),
            CoolOffCalculators.formatMoney(item.priceCents, settings.currencySymbol),
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.secondary,
          textAlign = TextAlign.Center,
        )
      }
      Spacer(modifier = Modifier.height(4.dp))
      val budgetShareLine = if (!settings.discreetMode && settings.budgetMode && settings.freeMonthlyBudgetCents > 0L) {
        val basisCents = if (item.isSubscription) item.monthlyPriceCents else item.priceCents
        CoolOffCalculators.formatBudgetShareHint(basisCents, settings.freeMonthlyBudgetCents)
      } else {
        null
      }
      val hoursPerWorkDay = if (settings.useFreeIncomeMode && !settings.budgetMode && settings.weeklyWorkHours >= 1.0) {
        (settings.weeklyWorkHours / settings.workDaysPerWeek.coerceIn(1, 7)).coerceIn(1.0, 16.0)
      } else {
        8.0
      }
      val workDaysSuffix = if (settings.discreetMode || settings.budgetMode) {
        ""
      } else {
        CoolOffCalculators.formatWorkDaysOptional(
          item.priceCents,
          settings.hourlyWageCents,
          hoursPerWorkDay,
        )?.let { " · $it" } ?: ""
      }
      Text(
        text = budgetShareLine ?: stringResource(
          if (item.isSubscription) R.string.detail_life_time_sub else R.string.detail_life_time,
          CoolOffCalculators.formatWorkTimeDiscreet(
            item.priceCents,
            settings.hourlyWageCents,
            settings.discreetMode,
          ),
          workDaysSuffix,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      if (!settings.discreetMode) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = SatireCopy.workTimeRoast(
            CoolOffCalculators.workMinutesFor(item.priceCents, settings.hourlyWageCents),
            isSubscription = item.isSubscription,
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          textAlign = TextAlign.Center,
        )
      }

      if (item.itemStatus == ItemStatus.COOLING && isReady && !isEditing) {
        Spacer(modifier = Modifier.height(14.dp))
        val elapsedText = CoolOffCalculators.formatElapsedSinceParked(item.createdAtMillis, nowMillis)
        val parsedTodayCents = remember(todayPriceInput) {
          CoolOffCalculators.parsePriceToCents(todayPriceInput)?.takeIf { it > 0L }
        }
        val effectiveTodayCents = remember(parsedTodayCents, item.isSubscription) {
          val raw = parsedTodayCents ?: return@remember null
          val total = if (item.isSubscription) raw * 12L else raw
          total.takeIf { it in 1L..MAX_EDIT_CENTS }
        }
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.30f)),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                imageVector = Icons.Outlined.LocalOffer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = stringResource(R.string.detail_price_check_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (item.itemMood == ImpulseMood.ANGEBOT) {
                stringResource(R.string.detail_price_check_deal_sub, elapsedText)
              } else {
                stringResource(R.string.detail_price_check_parked_sub, elapsedText)
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
              value = todayPriceInput,
              onValueChange = { todayPriceInput = it },
              label = {
                Text(
                  stringResource(
                    if (item.isSubscription) R.string.detail_price_check_sub_label else R.string.detail_price_check_label,
                    settings.currencySymbol,
                  ),
                )
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("detail_price_check_input"),
            )
            if (effectiveTodayCents != null) {
              val delta = effectiveTodayCents - item.priceCents
              val pct = ((abs(delta).toDouble() / item.priceCents.coerceAtLeast(1L).toDouble()) * 100.0).roundToInt()
              val formattedDiff = CoolOffCalculators.formatMoney(abs(delta), settings.currencySymbol)
              Spacer(modifier = Modifier.height(8.dp))
              val verdictColor = when {
                delta < 0L -> MaterialTheme.colorScheme.tertiary
                delta > 0L -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              }
              Text(
                text = when {
                  delta < 0L -> stringResource(R.string.detail_price_check_cheaper, formattedDiff, pct)
                  delta > 0L -> stringResource(R.string.detail_price_check_pricier, formattedDiff, pct)
                  else -> stringResource(R.string.detail_price_check_same)
                },
                style = MaterialTheme.typography.bodySmall,
                color = verdictColor,
              )
              if (delta != 0L) {
                Spacer(modifier = Modifier.height(8.dp))
                FilledTonalButton(
                  onClick = {
                    onSaveEdit(
                      item.title,
                      effectiveTodayCents,
                      item.itemCategory,
                      item.itemMood,
                      item.sourceUrl,
                      item.note,
                      item.isSubscription,
                    )
                    todayPriceInput = ""
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("detail_price_check_apply_button"),
                ) {
                  Text(stringResource(R.string.detail_price_check_apply))
                }
              }
            }
          }
        }
      }

      if (item.note.isNotBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = stringResource(R.string.detail_note_heading),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = stringResource(R.string.detail_note_quoted, item.note),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      val safeUrl = remember(item.sourceUrl) { CoolOffCalculators.normalizeExternalUrl(item.sourceUrl) }
      if (safeUrl != null) {
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
          onClick = {
            runCatching { uriHandler.openUri(safeUrl) }
              .onFailure { onOpenLinkFailed() }
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.detail_open_link))
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(14.dp))

      if (item.itemStatus == ItemStatus.COOLING) {
        Button(
          onClick = onSkip,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("detail_skip_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.detail_skip_cta))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = onExtend24h,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("detail_extend_button"),
          ) {
            Icon(
              imageVector = Icons.Outlined.MoreTime,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.detail_extend_cta))
          }
          OutlinedButton(
            onClick = {
              if (isReady) onBuy() else showEarlyBuyConfirm = true
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("detail_buy_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.ShoppingBag,
              contentDescription = null,
              modifier = Modifier.size(17.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.action_buy))
          }
        }
      } else {
        FilledTonalButton(
          onClick = onMoveBackToCooling,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp),
        ) {
          Icon(
            imageVector = Icons.Outlined.MoreTime,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.detail_rechill_cta))
        }
      }
    }
  }

  if (showEarlyBuyConfirm) {
    val budgetCompact = if (settings.budgetMode && settings.freeMonthlyBudgetCents > 0L) {
      val basisCents = if (item.isSubscription) item.monthlyPriceCents else item.priceCents
      CoolOffCalculators.formatBudgetShareCompact(
        basisCents,
        settings.freeMonthlyBudgetCents,
        settings.discreetMode,
      )
    } else {
      null
    }
    val workTime = CoolOffCalculators.formatWorkTimeDiscreet(
      item.priceCents,
      settings.hourlyWageCents,
      settings.discreetMode,
    )
    AlertDialog(
      onDismissRequest = { showEarlyBuyConfirm = false },
      title = { Text(stringResource(R.string.early_buy_title)) },
      text = {
        Text(
          if (budgetCompact != null) {
            stringResource(
              R.string.early_buy_body_budget,
              item.title,
              CoolOffCalculators.formatShortRemaining(remaining),
              budgetCompact,
            )
          } else {
            stringResource(
              R.string.early_buy_body,
              item.title,
              CoolOffCalculators.formatShortRemaining(remaining),
              workTime,
            )
          },
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            showEarlyBuyConfirm = false
            onBuy()
          },
          modifier = Modifier.testTag("confirm_early_buy_button"),
        ) {
          Text(stringResource(R.string.early_buy_confirm))
        }
      },
      dismissButton = {
        Button(
          onClick = {
            showEarlyBuyConfirm = false
          },
        ) {
          Text(stringResource(R.string.early_buy_dismiss))
        }
      },
    )
  }
}
