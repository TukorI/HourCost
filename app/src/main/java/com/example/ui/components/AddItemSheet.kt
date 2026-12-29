package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.domain.SatireCopy
import com.example.domain.SharedPurchaseDraft
import com.example.ui.theme.MonoLargeStyle

private val cooldownOptions = listOf(24, 48, 72, 168)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemSheet(
  settings: UserSettings,
  initialDraft: SharedPurchaseDraft? = null,
  draftNonce: Int = 0,
  onDismiss: () -> Unit,
  onConfirm: (
    title: String,
    priceCents: Long,
    category: ImpulseCategory,
    mood: ImpulseMood,
    cooldownHours: Int,
    note: String,
    sourceUrl: String,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by rememberSaveable { mutableStateOf(initialDraft?.title ?: "") }
  var priceInput by rememberSaveable { mutableStateOf(initialDraft?.priceInput ?: "") }
  var sourceUrl by rememberSaveable { mutableStateOf(initialDraft?.url ?: "") }
  var note by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf(ImpulseCategory.TECH) }
  var mood by rememberSaveable { mutableStateOf(ImpulseMood.ANGEBOT) }
  var cooldownHours by rememberSaveable(settings.defaultCooldownHours) {
    mutableIntStateOf(settings.defaultCooldownHours)
  }
  var appliedDraftNonce by rememberSaveable { mutableIntStateOf(draftNonce) }

  LaunchedEffect(draftNonce, initialDraft) {
    val draft = initialDraft
    if (draft != null && draftNonce != appliedDraftNonce) {
      title = draft.title
      priceInput = draft.priceInput
      sourceUrl = draft.url
      note = ""
      appliedDraftNonce = draftNonce
    }
  }

  val parsedCents = remember(priceInput) { CoolOffCalculators.parsePriceToCents(priceInput) }
  val isValid = title.trim().isNotEmpty() && parsedCents != null && parsedCents > 0L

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
            text = "Impuls kaltstellen",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Erst ab ins Eisfach, bevor dein Kontostand wieder weint.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Schließen",
            modifier = Modifier.size(22.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Welches „Must-have“ lockt gerade?") },
        placeholder = { Text("z. B. 140-€-Thermobecher, Profi-Mixer, Sneaker Nr. 9 …") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("add_title_input"),
      )

      Spacer(modifier = Modifier.height(12.dp))
      OutlinedTextField(
        value = priceInput,
        onValueChange = { priceInput = it },
        label = { Text("Preis (${settings.currencySymbol})") },
        placeholder = { Text("129,90") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("add_price_input"),
      )

      AnimatedVisibility(visible = parsedCents != null && parsedCents > 0L) {
        val cents = parsedCents ?: 0L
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
              Text(
                text = CoolOffCalculators.formatWorkTime(cents, settings.hourlyWageCents),
                style = MonoLargeStyle,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              val hoursPerWorkDay = if (settings.useFreeIncomeMode) {
                (settings.weeklyWorkHours / settings.workDaysPerWeek.coerceIn(1, 7)).coerceIn(1.0, 16.0)
              } else {
                8.0
              }
              Text(
                text = "${CoolOffCalculators.formatWorkDaysHint(cents, settings.hourlyWageCents, hoursPerWorkDay)} bei ${CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol)}/Std.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
              )
              Spacer(modifier = Modifier.height(3.dp))
              Text(
                text = SatireCopy.workTimeRoast(workMinutes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(18.dp))
      Text(
        text = "Wie lange soll das Dopamin abkühlen?",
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
        cooldownOptions.forEach { hours ->
          FilterChip(
            selected = cooldownHours == hours,
            onClick = { cooldownHours = hours },
            label = { Text(CoolOffCalculators.formatCooldownLabel(hours)) },
            modifier = Modifier.heightIn(min = 48.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = "Welcher Konsum-Teufel flüstert dir gerade ins Ohr?",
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
        text = "Kategorie",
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
            onClick = { category = cat },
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
        label = { Text("Link (optional)") },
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
        label = { Text("Notiz an dein vernünftigeres Zukunfts-Ich (optional)") },
        placeholder = { Text("z. B. Löst das ein echtes Problem oder nur Langeweile?") },
        maxLines = 3,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(20.dp))
      Button(
        onClick = {
          val cents = parsedCents ?: return@Button
          onConfirm(title, cents, category, mood, cooldownHours, note, sourceUrl)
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
        Text("Für ${CoolOffCalculators.formatCooldownLabel(cooldownHours)} kaltstellen")
      }
    }
  }
}
