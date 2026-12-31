package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.UserSettings
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.example.domain.CoolOffCalculators
import com.example.domain.ProductHumor
import com.example.domain.SatireCopy
import com.example.domain.SharedPurchaseDraft
import com.example.ui.theme.MonoLargeStyle
import java.util.Locale

private val cooldownOptions = listOf(24, 48, 72, 168, 336, 720)
private const val MAX_ITEM_CENTS = 100_000_000L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemSheet(
  settings: UserSettings,
  initialDraft: SharedPurchaseDraft? = null,
  draftNonce: Int = 0,
  onDismiss: () -> Unit,
  onOpenCartImport: (() -> Unit)? = null,
  onConfirm: (
    title: String,
    priceCents: Long,
    category: ImpulseCategory,
    mood: ImpulseMood,
    cooldownHours: Int,
    note: String,
    sourceUrl: String,
    isSubscription: Boolean,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by rememberSaveable { mutableStateOf(initialDraft?.title ?: "") }
  var priceInput by rememberSaveable { mutableStateOf(initialDraft?.priceInput ?: "") }
  var isSubscription by rememberSaveable { mutableStateOf(false) }
  var sourceUrl by rememberSaveable { mutableStateOf(initialDraft?.url ?: "") }
  var note by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf(initialDraft?.suggestedCategory ?: ImpulseCategory.TECH) }
  var userPickedCategory by rememberSaveable { mutableStateOf(initialDraft?.suggestedCategory != null) }
  var mood by rememberSaveable { mutableStateOf(ImpulseMood.ANGEBOT) }
  var cooldownHours by rememberSaveable(settings.defaultCooldownHours) {
    mutableIntStateOf(settings.defaultCooldownHours)
  }
  var useCustomDays by rememberSaveable(settings.defaultCooldownHours) {
    mutableStateOf(settings.defaultCooldownHours !in cooldownOptions)
  }
  var customDaysInput by rememberSaveable(settings.defaultCooldownHours) {
    mutableStateOf((settings.defaultCooldownHours / 24).coerceIn(1, 30).toString())
  }
  var userPickedCooldown by rememberSaveable { mutableStateOf(false) }
  var appliedDraftNonce by rememberSaveable { mutableIntStateOf(draftNonce) }
  var showShortenedHint by rememberSaveable { mutableStateOf(initialDraft?.wasTitleShortened == true) }
  var showMissingPriceHint by rememberSaveable { mutableStateOf(initialDraft?.missingPriceFromShare == true) }
  val priceFocusRequester = remember { FocusRequester() }

  LaunchedEffect(draftNonce, initialDraft) {
    val draft = initialDraft
    if (draft != null && draftNonce != appliedDraftNonce) {
      title = draft.title
      priceInput = draft.priceInput
      sourceUrl = draft.url
      draft.suggestedCategory?.let { category = it }
      userPickedCategory = draft.suggestedCategory != null
      userPickedCooldown = false
      note = ""
      showShortenedHint = draft.wasTitleShortened
      showMissingPriceHint = draft.missingPriceFromShare
      appliedDraftNonce = draftNonce
    }
  }

  LaunchedEffect(showMissingPriceHint) {
    if (showMissingPriceHint && priceInput.isBlank()) {
      runCatching { priceFocusRequester.requestFocus() }
    }
  }

  val productInsight = remember(title, sourceUrl) {
    if (title.trim().length >= 3 || sourceUrl.isNotBlank()) {
      ProductHumor.analyzeProduct(title.trim(), sourceUrl.trim())
    } else {
      null
    }
  }

  LaunchedEffect(productInsight?.tag, productInsight?.category) {
    if (!userPickedCategory && productInsight != null && productInsight.tag != "generic") {
      category = productInsight.category
    }
  }

  val parsedInputCents = remember(priceInput) { CoolOffCalculators.parsePriceToCents(priceInput) }
  val effectiveCents = remember(parsedInputCents, isSubscription) {
    val raw = parsedInputCents ?: return@remember null
    if (raw <= 0L) return@remember null
    val total = if (isSubscription) raw * 12L else raw
    total.takeIf { it in 1L..MAX_ITEM_CENTS }
  }
  val isAutoCooldownActive = settings.autoCooldownByPrice && !userPickedCooldown && effectiveCents != null
  LaunchedEffect(effectiveCents, settings.autoCooldownByPrice, settings.defaultCooldownHours, userPickedCooldown) {
    if (settings.autoCooldownByPrice && !userPickedCooldown) {
      val cents = effectiveCents
      if (cents != null) {
        cooldownHours = CoolOffCalculators.recommendedCooldownHoursForPrice(cents)
        useCustomDays = false
      } else {
        cooldownHours = settings.defaultCooldownHours
        useCustomDays = settings.defaultCooldownHours !in cooldownOptions
      }
    }
  }
  val customDaysValid = remember(customDaysInput) {
    customDaysInput.trim().toIntOrNull()?.takeIf { it in 1..30 }
  }
  val effectiveCooldownHours = if (useCustomDays) {
    customDaysValid?.times(24)
  } else {
    cooldownHours
  }
  val isValid = title.trim().isNotEmpty() &&
    effectiveCents != null &&
    effectiveCooldownHours != null

  val decimalHint = if (Locale.getDefault().language.equals("de", ignoreCase = true)) {
    if (isSubscription) "14,99" else "129,90"
  } else {
    if (isSubscription) "14.99" else "129.90"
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
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.add_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.add_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = stringResource(R.string.action_close),
            modifier = Modifier.size(22.dp),
          )
        }
      }

      if (onOpenCartImport != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onOpenCartImport() }
            .testTag("add_open_cart_import_button"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ShoppingCart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.add_import_cart_cta),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      OutlinedTextField(
        value = title,
        onValueChange = {
          title = it
          showShortenedHint = false
        },
        label = { Text(stringResource(R.string.add_field_title_label)) },
        placeholder = { Text(stringResource(R.string.add_field_title_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("add_title_input"),
      )

      AnimatedVisibility(visible = showShortenedHint) {
        Text(
          text = stringResource(R.string.add_shortened_title_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.padding(top = 4.dp, start = 4.dp),
        )
      }

      AnimatedVisibility(visible = productInsight != null && productInsight.roast.isNotBlank()) {
        val insight = productInsight
        if (insight != null && insight.roast.isNotBlank()) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 8.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f)),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
              if (insight.tag != "generic") {
                Text(
                  text = stringResource(R.string.add_detected_roast_label, insight.category.label.uppercase()),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f),
                )
                Spacer(modifier = Modifier.height(2.dp))
              }
              Text(
                text = insight.roast,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = priceInput,
        onValueChange = {
          priceInput = it
          if (it.isNotBlank()) showMissingPriceHint = false
        },
        label = {
          Text(
            stringResource(
              if (isSubscription) R.string.add_field_price_sub_label else R.string.add_field_price_label,
              settings.currencySymbol,
            ),
          )
        },
        placeholder = { Text(decimalHint) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
          .fillMaxWidth()
          .focusRequester(priceFocusRequester)
          .testTag("add_price_input"),
      )

      AnimatedVisibility(visible = showMissingPriceHint && priceInput.isBlank()) {
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        ) {
          Text(
            text = stringResource(R.string.add_missing_price_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isSubscription) {
          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        },
        border = BorderStroke(
          width = 1.dp,
          color = if (isSubscription) {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
          } else {
            MaterialTheme.colorScheme.outlineVariant
          },
        ),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .clickable { isSubscription = !isSubscription },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.Autorenew,
            contentDescription = null,
            tint = if (isSubscription) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.add_sub_toggle_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.add_sub_toggle_sub),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Switch(
            checked = isSubscription,
            onCheckedChange = { isSubscription = it },
            modifier = Modifier.testTag("add_subscription_switch"),
          )
        }
      }

      AnimatedVisibility(visible = effectiveCents != null) {
        val cents = effectiveCents ?: 0L
        val monthlyCents = parsedInputCents ?: 0L
        val workMinutes = CoolOffCalculators.workMinutesFor(cents, settings.hourlyWageCents)
        Surface(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Outlined.HourglassEmpty,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              if (isSubscription && monthlyCents > 0L) {
                Text(
                  text = stringResource(
                    R.string.add_sub_annual_preview,
                    CoolOffCalculators.formatMoney(cents, settings.currencySymbol),
                    CoolOffCalculators.formatMoney(monthlyCents, settings.currencySymbol),
                  ),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Spacer(modifier = Modifier.height(2.dp))
              }
              val budgetBasisCents = if (isSubscription && monthlyCents > 0L) monthlyCents else cents
              val budgetImpact = if (settings.budgetMode) {
                CoolOffCalculators.formatBudgetShareHint(budgetBasisCents, settings.freeMonthlyBudgetCents)
              } else {
                null
              }
              if (budgetImpact != null) {
                Text(
                  text = stringResource(R.string.add_budget_impact_line, budgetImpact),
                  style = MonoLargeStyle,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              } else if (settings.budgetMode) {
                Text(
                  text = CoolOffCalculators.formatWorkTime(cents, settings.hourlyWageCents),
                  style = MonoLargeStyle,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Text(
                  text = stringResource(
                    R.string.add_tight_budget_line,
                    settings.currencySymbol,
                    CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
              } else {
                Text(
                  text = CoolOffCalculators.formatWorkTime(cents, settings.hourlyWageCents),
                  style = MonoLargeStyle,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                val hoursPerWorkDay = if (settings.useFreeIncomeMode && settings.weeklyWorkHours >= 1.0) {
                  (settings.weeklyWorkHours / settings.workDaysPerWeek.coerceIn(1, 7)).coerceIn(1.0, 16.0)
                } else {
                  8.0
                }
                Text(
                  text = stringResource(
                    R.string.add_work_days_line,
                    CoolOffCalculators.formatWorkDaysHint(cents, settings.hourlyWageCents, hoursPerWorkDay),
                    CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol),
                  ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                )
              }
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = SatireCopy.workTimeRoast(workMinutes, isSubscription = isSubscription),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.add_cooldown_heading),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (isAutoCooldownActive) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.tertiaryContainer,
          ) {
            Text(
              text = stringResource(R.string.add_auto_cooldown_badge),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        cooldownOptions.forEach { hours ->
          FilterChip(
            selected = !useCustomDays && cooldownHours == hours,
            onClick = {
              useCustomDays = false
              cooldownHours = hours
              userPickedCooldown = true
            },
            label = { Text(CoolOffCalculators.formatCooldownLabel(hours)) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("cooldown_preset_$hours"),
          )
        }
        FilterChip(
          selected = useCustomDays,
          onClick = {
            useCustomDays = true
            userPickedCooldown = true
          },
          label = { Text(stringResource(R.string.add_custom_days_chip)) },
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("cooldown_custom_chip"),
        )
      }

      AnimatedVisibility(visible = useCustomDays) {
        OutlinedTextField(
          value = customDaysInput,
          onValueChange = { input ->
            customDaysInput = input.filter { it.isDigit() }.take(2)
          },
          label = { Text(stringResource(R.string.add_custom_days_label)) },
          placeholder = { Text("10") },
          isError = customDaysValid == null,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("add_custom_days_input"),
        )
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.add_mood_heading),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ImpulseMood.entries.forEach { option ->
          FilterChip(
            selected = mood == option,
            onClick = { mood = option },
            label = { Text(option.label) },
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = mood.hint,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.add_category_heading),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ImpulseCategory.entries.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = {
              category = cat
              userPickedCategory = true
            },
            leadingIcon = {
              Icon(
                imageVector = categoryIcon(cat),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = { Text(cat.label) },
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      OutlinedTextField(
        value = sourceUrl,
        onValueChange = { sourceUrl = it },
        label = { Text(stringResource(R.string.add_link_label)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Outlined.Link,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(10.dp))
      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text(stringResource(R.string.add_note_label)) },
        placeholder = { Text(stringResource(R.string.add_note_placeholder)) },
        maxLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(20.dp))
      val ctaDuration = CoolOffCalculators.formatCooldownLabel(effectiveCooldownHours ?: cooldownHours)
      Button(
        onClick = {
          val cents = effectiveCents ?: return@Button
          val hours = effectiveCooldownHours ?: return@Button
          onConfirm(title, cents, category, mood, hours, note, sourceUrl, isSubscription)
        },
        enabled = isValid,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .testTag("add_confirm_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.AcUnit,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.add_confirm_cta, ctaDuration))
      }
    }
  }
}
