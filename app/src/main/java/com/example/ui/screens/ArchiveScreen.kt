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
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.ReflectionAnswer
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.ui.ArchiveFilter
import com.example.ui.CategorySummary
import com.example.ui.CoolOffUiState
import com.example.ui.components.WrappedShareSheet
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
  onShowToast: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  var showWrappedSheet by rememberSaveable { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "archive_header") {
      Text(
        text = stringResource(R.string.archive_title),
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
              label = stringResource(R.string.archive_stat_saved),
              value = CoolOffCalculators.formatMoneyWholeDiscreet(
                uiState.totalSavedCents,
                uiState.settings.currencySymbol,
                uiState.settings.discreetMode,
              ),
              sub = stringResource(
                R.string.archive_stat_saved_sub,
                uiState.skippedItems.size,
                CoolOffCalculators.formatWorkHoursCompactDiscreet(
                  uiState.totalSavedMinutes,
                  uiState.settings.discreetMode,
                ),
              ),
              accent = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.weight(1f),
            )
            SummaryStatTile(
              label = stringResource(R.string.archive_stat_bought),
              value = CoolOffCalculators.formatMoneyWholeDiscreet(
                uiState.totalBoughtCents,
                uiState.settings.currencySymbol,
                uiState.settings.discreetMode,
              ),
              sub = stringResource(R.string.archive_stat_bought_sub, uiState.boughtItems.size),
              accent = MaterialTheme.colorScheme.primary,
              modifier = Modifier.weight(1f),
            )
          }

          if (uiState.gladlySkippedCount > 0 || uiState.regretCount > 0) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = stringResource(
                R.string.archive_reflection_summary,
                uiState.gladlySkippedCount,
                uiState.regretCount,
              ),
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
                  text = stringResource(R.string.archive_top_trigger, mood.label, mood.hint),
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

    val hasAnyDecided = uiState.skippedItems.isNotEmpty() || uiState.boughtItems.isNotEmpty()

    if (hasAnyDecided) {
      item(key = "wrapped_share_entry") {
        Card(
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth(),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
          elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.archive_wrapped_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = stringResource(R.string.archive_wrapped_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            FilledTonalButton(
              onClick = { showWrappedSheet = true },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("archive_open_wrapped_button"),
            ) {
              Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(stringResource(R.string.archive_wrapped_cta))
            }
          }
        }
      }

      item(key = "archive_search") {
        OutlinedTextField(
          value = uiState.archiveSearchQuery,
          onValueChange = onSearchQueryChange,
          placeholder = { Text(stringResource(R.string.archive_search_placeholder)) },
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
                  contentDescription = stringResource(R.string.cd_clear_search),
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
              text = when {
                uiState.archiveSearchQuery.isNotBlank() ->
                  stringResource(R.string.archive_empty_search_title, uiState.archiveSearchQuery)
                hasAnyDecided ->
                  stringResource(R.string.archive_empty_filter_title, uiState.archiveFilter.label)
                else ->
                  stringResource(R.string.archive_empty_title)
              },
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = when {
                uiState.archiveSearchQuery.isNotBlank() ->
                  stringResource(R.string.archive_empty_search_body)
                hasAnyDecided ->
                  stringResource(R.string.archive_empty_filter_body)
                else ->
                  stringResource(R.string.archive_empty_body)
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
          settings = uiState.settings,
          onClick = { onItemClick(item) },
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }
  }

  if (showWrappedSheet) {
    WrappedShareSheet(
      items = uiState.items,
      settings = uiState.settings,
      nowMillis = uiState.nowMillis,
      onDismiss = { showWrappedSheet = false },
      onShareError = onShowToast,
    )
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
          text = stringResource(R.string.archive_cat_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (isSupporter) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = stringResource(if (isSupporter) R.string.badge_supporter else R.string.badge_extra),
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
            text = stringResource(R.string.archive_cat_locked),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
          )
          TextButton(
            onClick = onOpenSettings,
            modifier = Modifier.heightIn(min = 48.dp),
          ) {
            Text(stringResource(R.string.archive_cat_unlock))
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
          val savedPart = stringResource(
            R.string.archive_cat_saved,
            CoolOffCalculators.formatMoneyWholeDiscreet(row.savedCents, currencySymbol, discreet),
          )
          val boughtPart = if (row.boughtCents > 0L) {
            stringResource(
              R.string.archive_cat_bought_suffix,
              CoolOffCalculators.formatMoneyWholeDiscreet(row.boughtCents, currencySymbol, discreet),
            ).trimStart(' ', '·')
          } else {
            null
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Text(
              text = "${row.category.label} (${row.itemCount})",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text = savedPart,
                style = MonoBadgeStyle,
                color = if (row.savedCents > 0L) {
                  MaterialTheme.colorScheme.tertiary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
              )
              if (boughtPart != null) {
                Text(
                  text = boughtPart,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                )
              }
            }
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
  settings: UserSettings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hourlyWageCents = settings.hourlyWageCents
  val currencySymbol = settings.currencySymbol
  val discreet = settings.discreetMode
  val skipped = item.itemStatus == ItemStatus.SKIPPED
  val badgeBg = if (skipped) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant
  val badgeFg = if (skipped) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant

  val reflectionTag = when {
    item.itemReflection == ReflectionAnswer.NONE -> null
    skipped && item.itemReflection == ReflectionAnswer.NO -> stringResource(R.string.archive_tag_not_missed)
    skipped && item.itemReflection == ReflectionAnswer.YES -> stringResource(R.string.archive_tag_missed)
    !skipped && item.itemReflection == ReflectionAnswer.YES -> stringResource(R.string.archive_tag_worth_it)
    else -> stringResource(R.string.archive_tag_regret)
  }

  val effortLabel = if (settings.budgetMode && settings.freeMonthlyBudgetCents > 0L) {
    val basisCents = if (item.isSubscription) item.monthlyPriceCents else item.priceCents
    CoolOffCalculators.formatBudgetShareCompact(basisCents, settings.freeMonthlyBudgetCents, discreet)
      ?: CoolOffCalculators.formatWorkTimeDiscreet(item.priceCents, hourlyWageCents, discreet)
  } else {
    CoolOffCalculators.formatWorkTimeDiscreet(item.priceCents, hourlyWageCents, discreet)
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
          contentDescription = stringResource(if (skipped) R.string.cd_skipped else R.string.cd_bought),
          tint = badgeFg,
          modifier = Modifier
            .padding(10.dp)
            .size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (item.isSubscription) {
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = stringResource(R.string.badge_sub_year),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
              )
            }
          }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = buildString {
            append(CoolOffCalculators.formatDateShort(item.decidedAtMillis ?: item.createdAtMillis))
            append(" · ")
            append(effortLabel)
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
          text = stringResource(R.string.eco_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = if (skippedCount == 0) {
          stringResource(R.string.eco_empty)
        } else {
          stringResource(R.string.eco_body, skippedCount, co2Kg, plasticGrams)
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
          title = stringResource(R.string.trophy_minimalist),
          unlocked = skippedCount >= 1,
          modifier = Modifier.weight(1f),
        )
        TrophyBadge(
          title = stringResource(R.string.trophy_dopamine_boss),
          unlocked = streak >= 3 || totalSavedCents >= 50_00L,
          modifier = Modifier.weight(1f),
        )
        TrophyBadge(
          title = stringResource(R.string.trophy_ad_immune),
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
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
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
        style = MaterialTheme.typography.labelMedium.copy(
          fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp),
          letterSpacing = androidx.compose.ui.unit.TextUnit(0f, androidx.compose.ui.unit.TextUnitType.Sp),
        ),
        fontWeight = FontWeight.SemiBold,
        color = if (unlocked) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
