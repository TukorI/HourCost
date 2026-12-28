package com.example.ui.components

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreTime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CoolOffItem
import com.example.data.ItemStatus
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.ui.theme.MonoLargeStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItemDetailSheet(
  item: CoolOffItem,
  nowMillis: Long,
  settings: UserSettings,
  onDismiss: () -> Unit,
  onSkip: () -> Unit,
  onBuy: () -> Unit,
  onExtend24h: () -> Unit,
  onMoveBackToCooling: () -> Unit,
  onDelete: () -> Unit,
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
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("detail_delete_button"),
        ) {
          Icon(
            imageVector = Icons.Outlined.Delete,
            contentDescription = "Eintrag löschen",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      FrostCountdownRing(
        progress = progress,
        ringSize = 166.dp,
        strokeWidth = 9.dp,
        isReady = isReady || item.itemStatus == ItemStatus.SKIPPED,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          when (item.itemStatus) {
            ItemStatus.COOLING -> {
              Text(
                text = if (isReady) "BEREIT" else "NOCH",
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
                text = "VERZICHTET",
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
                text = "GEKAUFT",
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
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "= ${CoolOffCalculators.formatWorkTime(item.priceCents, settings.hourlyWageCents)} · ${CoolOffCalculators.formatWorkDaysHint(item.priceCents, settings.hourlyWageCents)}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )

      if (item.note.isNotBlank()) {
        Spacer(modifier = Modifier.height(14.dp))
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Text(
              text = "Notiz an dein zukünftiges Ich",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text = "„${item.note}“",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }

      if (item.sourceUrl.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
          onClick = {
            runCatching { uriHandler.openUri(item.sourceUrl) }
          },
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Produktlink öffnen")
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Spacer(modifier = Modifier.height(14.dp))

      if (item.itemStatus == ItemStatus.COOLING) {
        Button(
          onClick = onSkip,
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
          Text("Doch verzichten & sparen")
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = onExtend24h,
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
            Text("+24 Std.")
          }
          OutlinedButton(
            onClick = onBuy,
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
            Text("Kaufen")
          }
        }
      } else {
        FilledTonalButton(
          onClick = onMoveBackToCooling,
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
          Text("Wieder 24 Std. abkühlen")
        }
      }
    }
  }
}
