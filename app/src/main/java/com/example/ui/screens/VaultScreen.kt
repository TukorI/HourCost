package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.ReflectionAnswer
import com.example.ui.CoolOffUiState
import com.example.ui.components.CoolingItemCard
import com.example.ui.components.EmptyVaultHero
import com.example.ui.components.HeroSavingsCard
import com.example.ui.components.ReadyDecisionCard
import com.example.ui.components.ReflectionCheckCard
import com.example.ui.components.SetupWageBanner

@Composable
fun VaultScreen(
  uiState: CoolOffUiState,
  onParkNew: () -> Unit,
  onItemClick: (CoolOffItem) -> Unit,
  onSkipItem: (CoolOffItem) -> Unit,
  onBuyItem: (CoolOffItem) -> Unit,
  onReflectItem: (CoolOffItem, ReflectionAnswer) -> Unit,
  onToggleDiscreet: () -> Unit,
  onOpenSettings: () -> Unit,
  onDismissSetupBanner: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val hasActiveVault = uiState.readyItems.isNotEmpty() ||
    uiState.coolingItems.isNotEmpty() ||
    uiState.reflectionDueItems.isNotEmpty()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "vault_header") {
      Row(
        modifier = Modifier
          .widthIn(max = 640.dp)
          .fillMaxWidth()
          .padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (uiState.settings.isSupporter) {
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
              Text(
                text = stringResource(R.string.badge_supporter),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }
          }
        }
        IconButton(
          onClick = onToggleDiscreet,
          modifier = Modifier.testTag("toggle_discreet_button"),
        ) {
          Icon(
            imageVector = if (uiState.settings.discreetMode) {
              Icons.Outlined.VisibilityOff
            } else {
              Icons.Outlined.Visibility
            },
            contentDescription = if (uiState.settings.discreetMode) {
              stringResource(R.string.cd_show_amounts)
            } else {
              stringResource(R.string.cd_hide_amounts)
            },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    item(key = "hero_savings") {
      HeroSavingsCard(
        totalSavedCents = uiState.totalSavedCents,
        totalSavedMinutes = uiState.totalSavedMinutes,
        pendingValueCents = uiState.pendingValueCents,
        coolingCount = uiState.readyItems.size + uiState.coolingItems.size,
        resistanceRate = uiState.resistanceRatePercent,
        resistanceStreak = uiState.resistanceStreak,
        settings = uiState.settings,
        onOpenSettings = onOpenSettings,
        modifier = Modifier.widthIn(max = 640.dp),
      )
    }

    if (uiState.isLoaded && !uiState.settings.setupBannerDismissed) {
      item(key = "setup_wage_banner") {
        SetupWageBanner(
          hourlyWageCents = uiState.settings.hourlyWageCents,
          currencySymbol = uiState.settings.currencySymbol,
          discreetMode = uiState.settings.discreetMode,
          onConfigure = onOpenSettings,
          onDismiss = onDismissSetupBanner,
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }

    if (uiState.reflectionDueItems.isNotEmpty()) {
      item(key = "reflection_section_label") {
        Text(
          text = stringResource(R.string.section_reflection, uiState.reflectionDueItems.size),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(start = 4.dp, top = 6.dp),
        )
      }
      items(items = uiState.reflectionDueItems, key = { "refl_${it.id}" }) { item ->
        ReflectionCheckCard(
          item = item,
          settings = uiState.settings,
          onAnswerYes = { onReflectItem(item, ReflectionAnswer.YES) },
          onAnswerNo = { onReflectItem(item, ReflectionAnswer.NO) },
          onClick = { onItemClick(item) },
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }

    if (uiState.readyItems.isNotEmpty()) {
      item(key = "ready_section_label") {
        Text(
          text = stringResource(R.string.section_ready, uiState.readyItems.size),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.tertiary,
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(start = 4.dp, top = 6.dp),
        )
      }
      items(items = uiState.readyItems, key = { "ready_${it.id}" }) { item ->
        ReadyDecisionCard(
          item = item,
          settings = uiState.settings,
          onSkip = { onSkipItem(item) },
          onBuy = { onBuyItem(item) },
          onClick = { onItemClick(item) },
          nowMillis = uiState.nowMillis,
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }

    if (uiState.coolingItems.isNotEmpty()) {
      item(key = "cooling_section_label") {
        Text(
          text = stringResource(R.string.section_cooling, uiState.coolingItems.size),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxWidth()
            .padding(start = 4.dp, top = 6.dp),
        )
      }
      items(items = uiState.coolingItems, key = { "cooling_${it.id}" }) { item ->
        CoolingItemCard(
          item = item,
          nowMillis = uiState.nowMillis,
          settings = uiState.settings,
          onClick = { onItemClick(item) },
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }

    if (uiState.isLoaded && !hasActiveVault) {
      item(key = "empty_vault") {
        Spacer(modifier = Modifier.height(4.dp))
        EmptyVaultHero(
          settings = uiState.settings,
          onParkFirst = onParkNew,
          modifier = Modifier.widthIn(max = 640.dp),
        )
      }
    }
  }
}
