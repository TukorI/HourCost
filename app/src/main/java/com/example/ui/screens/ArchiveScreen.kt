package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.domain.CoolOffCalculators
import com.example.ui.ArchiveFilter
import com.example.ui.CoolOffUiState
import com.example.ui.theme.MonoMediumStyle

@Composable
fun ArchiveScreen(
  uiState: CoolOffUiState,
  onSelectFilter: (ArchiveFilter) -> Unit,
  onItemClick: (CoolOffItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "archive_header") {
      Text(
        text = "Entscheidungen",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .padding(horizontal = 4.dp, vertical = 2.dp),
      )
    }

    item(key = "archive_summary") {
      Card(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SummaryStatTile(
              label = "Verzichtet",
              value = CoolOffCalculators.formatMoneyWholeDiscreet(
                uiState.totalSavedCents,
                uiState.settings.currencySymbol,
                uiState.settings.discreetMode,
              ),
              sub = "${uiState.skippedItems.size} Impuls-Siege",
              accent = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
              label = "Gekauft",
              value = CoolOffCalculators.formatMoneyWholeDiscreet(
                uiState.totalBoughtCents,
                uiState.settings.currencySymbol,
                uiState.settings.discreetMode,
              ),
              sub = "${uiState.boughtItems.size} bewusst gewählt",
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
          }

          if (uiState.gladlySkippedCount > 0 || uiState.regretCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "7-Tage-Check: ${uiState.gladlySkippedCount}× nicht vermisst · ${uiState.regretCount}× eher Fehlkauf",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          uiState.topTriggerMood?.let { mood ->
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Psychology,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Häufigster Trigger: ${mood.label} (${mood.hint})",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
              }
            }
          }
        }
      }
    }

    item(key = "archive_filters") {
      Row(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ArchiveFilter.entries.forEach { filter ->
          FilterChip(
            selected = uiState.archiveFilter == filter,
            onClick = { onSelectFilter(filter) },
            label = { Text(filter.label) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("archive_filter_${filter.name.lowercase()}"),
          )
        }
      }
    }

    if (uiState.filteredArchive.isEmpty()) {
      item(key = "archive_empty") {
        Card(
          modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Icon(
              imageVector = Icons.Outlined.History,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Noch keine abgeschlossenen Entscheidungen.",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "Sobald ein Wunsch abgekühlt ist, siehst du hier deine Bilanz.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(items = uiState.filteredArchive, key = { "arch_${it.id}" }) { item ->
        ArchiveItemRow(
          item = item,
          hourlyWageCents = uiState.settings.hourlyWageCents,
          currencySymbol = uiState.settings.currencySymbol,
          discreet = uiState.settings.discreetMode,
          onClick = { onItemClick(item) },
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }
  }
}

@Composable
private fun SummaryStatTile(
  label: String,
  value: String,
  sub: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = sub,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ArchiveItemRow(
  item: CoolOffItem,
  hourlyWageCents: Long,
  currencySymbol: String,
  discreet: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val skipped = item.itemStatus == ItemStatus.SKIPPED
  val badgeBg = if (skipped) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant
  val badgeFg = if (skipped) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

  val reflectionTag = when {
    item.itemReflection == ReflectionAnswer.NONE -> null
    skipped && item.itemReflection == ReflectionAnswer.NO -> "Nicht vermisst"
    skipped && item.itemReflection == ReflectionAnswer.YES -> "Etwas vermisst"
    !skipped && item.itemReflection == ReflectionAnswer.YES -> "Lohnte sich"
    else -> "Eher Fehlkauf"
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(shape = CircleShape, color = badgeBg) {
        Icon(
          imageVector = if (skipped) Icons.Rounded.Check else Icons.Rounded.ShoppingBag,
          contentDescription = if (skipped) "Verzichtet" else "Gekauft",
          tint = badgeFg,
          modifier = Modifier
            .padding(10.dp)
            .size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = buildString {
            append(CoolOffCalculators.formatDateShort(item.decidedAtMillis ?: item.createdAtMillis))
            append(" · ")
            append(CoolOffCalculators.formatWorkTime(item.priceCents, hourlyWageCents))
            if (reflectionTag != null) {
              append(" · ")
              append(reflectionTag)
            }
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = (if (skipped && !discreet) "+ " else "") +
          CoolOffCalculators.formatMoneyWholeDiscreet(item.priceCents, currencySymbol, discreet),
        style = MonoMediumStyle,
        fontWeight = FontWeight.SemiBold,
        color = if (skipped) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
