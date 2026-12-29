package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.domain.CoolOffCalculators
import com.example.ui.ArchiveFilter
import com.example.ui.CategorySummary
import com.example.ui.CoolOffUiState
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.MonoMediumStyle
import kotlin.math.roundToInt

@Composable
fun ArchiveScreen(
  uiState: CoolOffUiState,
  onSelectFilter: (ArchiveFilter) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onItemClick: (CoolOffItem) -> Unit,
  onOpenSettings: () -> Unit,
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
        text = "Deine Bilanz",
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
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SummaryStatTile(
              label = "Abgewehrt",
              value = CoolOffCalculators.formatMoneyWholeDiscreet(
                uiState.totalSavedCents,
                uiState.settings.currencySymbol,
                uiState.settings.discreetMode,
              ),
              sub = "${uiState.skippedItems.size} Siege · ${CoolOffCalculators.formatWorkHoursCompactDiscreet(uiState.totalSavedMinutes, uiState.settings.discreetMode)}",
              accent = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
              label = "Gegönnt",
              value = CoolOffCalculators.formatMoneyWholeDiscreet(
                uiState.totalBoughtCents,
                uiState.settings.currencySymbol,
                uiState.settings.discreetMode,
              ),
              sub = "${uiState.boughtItems.size}× nachgegeben",
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
          }

          if (uiState.gladlySkippedCount > 0 || uiState.regretCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Beichtstuhl-Bilanz: ${uiState.gladlySkippedCount}× gar nicht vermisst · ${uiState.regretCount}× als Fehlkauf entlarvt",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          uiState.topTriggerMood?.let { mood ->
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Psychology,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = "Dein Endgegner: ${mood.label} – ${mood.hint}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
        }
      }
    }

    if (uiState.categoryBreakdown.isNotEmpty()) {
      item(key = "category_breakdown") {
        CategoryBreakdownCard(
          isSupporter = uiState.settings.isSupporter,
          breakdown = uiState.categoryBreakdown,
          currencySymbol = uiState.settings.currencySymbol,
          discreet = uiState.settings.discreetMode,
          onOpenSettings = onOpenSettings,
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }

    item(key = "trophy_eco_bilanz") {
      AntiConsumerismTrophyCard(
        skippedCount = uiState.skippedItems.size,
        totalSavedCents = uiState.totalSavedCents,
        streak = uiState.resistanceStreak,
        modifier = Modifier.widthIn(max = 640.dp),
      )
    }

    if (uiState.skippedItems.isNotEmpty() || uiState.boughtItems.isNotEmpty()) {
      item(key = "archive_search") {
        OutlinedTextField(
          value = uiState.archiveSearchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text("Siege & Fehlkäufe durchsuchen …") },
          singleLine = true,
          leadingIcon = {
            Icon(
              imageVector = Icons.Outlined.Search,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          },
          trailingIcon = {
            if (uiState.archiveSearchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(
                  imageVector = Icons.Outlined.Close,
                  contentDescription = "Suche leeren",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .testTag("archive_search_input"),
        )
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
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
              modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = if (uiState.archiveSearchQuery.isNotBlank()) {
                "Keine Treffer für „${uiState.archiveSearchQuery}“"
              } else {
                "Noch keine Urteile gefällt."
              },
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = if (uiState.archiveSearchQuery.isNotBlank()) {
                "Entweder hast du das nie gewollt – oder du hast es erfolgreich verdrängt."
              } else {
                "Sobald dein erster Wunsch aufgetaut ist, startet hier deine Ruhmeshalle."
              },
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
private fun CategoryBreakdownCard(
  isSupporter: Boolean,
  breakdown: List<CategorySummary>,
  currencySymbol: String,
  discreet: Boolean,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Wo dein Geld fast gelandet wäre",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (isSupporter) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = if (isSupporter) "SUPPORTER" else "EXTRA",
            style = MaterialTheme.typography.labelSmall,
            color = if (isSupporter) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
          )
        }
      }

      if (!isSupporter) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Entlarve deine teuerste Schwachstelle nach Kategorie.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = onOpenSettings,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text("Freischalten")
          }
        }
      } else {
        val maxSaved = breakdown.maxOfOrNull { it.savedCents }?.coerceAtLeast(1L) ?: 1L
        Spacer(modifier = Modifier.height(10.dp))
        breakdown.forEachIndexed { idx, row ->
          val fraction = if (row.savedCents <= 0L) {
            0f
          } else {
            (row.savedCents.toFloat() / maxSaved.toFloat()).coerceIn(0.06f, 1f)
          }
          if (idx > 0) Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${row.category.label} (${row.itemCount})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = buildString {
                append("Gespart: ")
                append(CoolOffCalculators.formatMoneyWholeDiscreet(row.savedCents, currencySymbol, discreet))
                if (row.boughtCents > 0L) {
                  append(" · Gekauft: ")
                  append(CoolOffCalculators.formatMoneyWholeDiscreet(row.boughtCents, currencySymbol, discreet))
                }
              },
              style = MonoBadgeStyle,
              color = if (row.savedCents > 0L) {
                MaterialTheme.colorScheme.tertiary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
            )
          }
          Spacer(modifier = Modifier.height(4.dp))
          LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp)),
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SummaryStatTile(
  label: String,
  value: String,
  sub: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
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
    skipped && item.itemReflection == ReflectionAnswer.NO -> "Null vermisst"
    skipped && item.itemReflection == ReflectionAnswer.YES -> "Etwas vermisst"
    !skipped && item.itemReflection == ReflectionAnswer.YES -> "War es wert"
    else -> "Klassischer Fehlkauf"
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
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
            append(CoolOffCalculators.formatWorkTimeDiscreet(item.priceCents, hourlyWageCents, discreet))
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

@Composable
private fun AntiConsumerismTrophyCard(
  skippedCount: Int,
  totalSavedCents: Long,
  streak: Int,
  modifier: Modifier = Modifier,
) {
  val co2Kg = (totalSavedCents / 100.0 * 0.14).roundToInt().coerceAtLeast(if (skippedCount > 0) 1 else 0)
  val plasticGrams = (skippedCount * 180).coerceAtLeast(0)

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Outlined.Eco,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Umwelt- & Anti-Konsum-Karma",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = if (skippedCount == 0) {
          "Noch 0 Impulskäufe abgewehrt. Sobald du das erste Plastik-Wunder im Eisfach besiegst, zählt hier dein CO₂- & Müll-Konto mit."
        } else {
          "Durch $skippedCount abgewehrte Impulskäufe hast du dem Planeten ca. $co2Kg kg CO₂ und ${plasticGrams} g Verpackungsplastik (und dir ein volles Regal) erspart."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TrophyBadge(
          title = "Minimalist",
          unlocked = skippedCount >= 1,
          modifier = Modifier.weight(1f),
        )
        TrophyBadge(
          title = "Dopamin-Boss",
          unlocked = streak >= 3 || totalSavedCents >= 50_00L,
          modifier = Modifier.weight(1f),
        )
        TrophyBadge(
          title = "Werbe-Immun",
          unlocked = skippedCount >= 5,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun TrophyBadge(
  title: String,
  unlocked: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = if (unlocked) {
      MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.8f)
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    },
    border = BorderStroke(
      width = 1.dp,
      color = if (unlocked) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
    ),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Outlined.EmojiEvents,
        contentDescription = null,
        tint = if (unlocked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.size(18.dp),
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = if (unlocked) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
