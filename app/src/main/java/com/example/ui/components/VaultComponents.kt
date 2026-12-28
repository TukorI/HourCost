package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.ImpulseCategory
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.MonoMediumStyle

fun categoryIcon(category: ImpulseCategory): ImageVector = when (category) {
  ImpulseCategory.TECH -> Icons.Outlined.Devices
  ImpulseCategory.MODE -> Icons.Outlined.Checkroom
  ImpulseCategory.HOME -> Icons.Outlined.Home
  ImpulseCategory.HOBBY -> Icons.Outlined.SportsEsports
  ImpulseCategory.SONSTIGES -> Icons.Outlined.AcUnit
}

@Composable
fun FrostCountdownRing(
  progress: Float,
  modifier: Modifier = Modifier,
  ringSize: Dp = 58.dp,
  strokeWidth: Dp = 4.5.dp,
  isReady: Boolean = false,
  centerContent: @Composable () -> Unit,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
    label = "frost_arc_progress",
  )
  val trackColor = MaterialTheme.colorScheme.outlineVariant
  val activeColor = if (isReady) {
    MaterialTheme.colorScheme.tertiary
  } else {
    MaterialTheme.colorScheme.secondary
  }
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)

  Box(
    modifier = modifier.size(ringSize),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(size.width - strokePx, size.height - strokePx)
      drawArc(
        color = trackColor,
        startAngle = -90f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      // Subtle clock-face anchor ticks
      val center = Offset(size.width / 2f, size.height / 2f)
      val outerR = size.minDimension / 2f - strokePx * 1.6f
      val innerR = outerR - 3.dp.toPx()
      if (outerR > innerR && ringSize >= 90.dp) {
        for (i in 0 until 12) {
          val rad = Math.toRadians((i * 30.0) - 90.0)
          val start = Offset(
            (center.x + innerR * kotlin.math.cos(rad)).toFloat(),
            (center.y + innerR * kotlin.math.sin(rad)).toFloat(),
          )
          val end = Offset(
            (center.x + outerR * kotlin.math.cos(rad)).toFloat(),
            (center.y + outerR * kotlin.math.sin(rad)).toFloat(),
          )
          drawLine(
            color = tickColor,
            start = start,
            end = end,
            strokeWidth = if (i % 3 == 0) 1.6.dp.toPx() else 1.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
      }
      drawArc(
        color = activeColor,
        startAngle = -90f,
        sweepAngle = 360f * animatedProgress,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    centerContent()
  }
}

@Composable
fun HeroSavingsCard(
  totalSavedCents: Long,
  totalSavedMinutes: Long,
  pendingValueCents: Long,
  coolingCount: Int,
  resistanceRate: Int,
  settings: UserSettings,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val primary = MaterialTheme.colorScheme.primary
  val accentTint = MaterialTheme.colorScheme.tertiary
  val gradient = Brush.linearGradient(
    colors = listOf(primary, primary.copy(alpha = 0.88f), accentTint.copy(alpha = 0.82f)),
  )

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(26.dp),
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .background(gradient)
        .padding(22.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Rounded.Savings,
              contentDescription = null,
              tint = Color.White.copy(alpha = 0.88f),
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "DURCH ABKÜHLEN GESPART",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.82f),
            )
          }
          Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
              .clip(CircleShape)
              .clickable(onClick = onOpenSettings)
              .testTag("hero_wage_chip"),
          ) {
            Row(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = "Stundenlohn anpassen",
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "${CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol)}/h",
                style = MonoBadgeStyle,
                color = Color.White,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = CoolOffCalculators.formatMoneyDiscreet(
            totalSavedCents,
            settings.currencySymbol,
            settings.discreetMode,
          ),
          style = MaterialTheme.typography.displayLarge,
          color = Color.White,
          modifier = Modifier.testTag("hero_saved_total"),
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = when {
            settings.discreetMode -> "Diskret-Modus aktiv · Beträge ausgeblendet"
            totalSavedMinutes > 0L ->
              "= ${CoolOffCalculators.formatWorkHoursCompact(totalSavedMinutes)} zurückgewonnene Lebenszeit"
            else -> "Jede 72h-Pause verwandelt Preise in echte Arbeitszeit."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.88f),
        )

        Spacer(modifier = Modifier.height(18.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HeroMetricPill(
            label = "Im Tresor",
            value = "$coolingCount · ${CoolOffCalculators.formatMoneyWholeDiscreet(pendingValueCents, settings.currencySymbol, settings.discreetMode)}",
            modifier = Modifier.weight(1f),
          )
          HeroMetricPill(
            label = "Abwehrquote",
            value = "$resistanceRate %",
            modifier = Modifier.weight(0.72f),
          )
        }

        if (settings.savingsGoalCents > 0L && settings.savingsGoalName.isNotBlank()) {
          val goalProgress = (totalSavedCents.toFloat() / settings.savingsGoalCents.toFloat()).coerceIn(0f, 1f)
          val pct = (goalProgress * 100f).toInt()
          Spacer(modifier = Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Ziel: ${settings.savingsGoalName}",
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.9f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "$pct % · ${CoolOffCalculators.formatMoneyWholeDiscreet(settings.savingsGoalCents, settings.currencySymbol, settings.discreetMode)}",
              style = MonoBadgeStyle,
              color = Color.White.copy(alpha = 0.9f),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { goalProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.secondaryContainer,
            trackColor = Color.White.copy(alpha = 0.22f),
          )
        }
      }
    }
  }
}

@Composable
private fun HeroMetricPill(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.13f),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.72f),
        maxLines = 1,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MonoMediumStyle,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun SetupWageBanner(
  hourlyWageCents: Long,
  currencySymbol: String,
  onConfigure: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Dein Stundenlohn als Maßstab",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "Aktuell ${CoolOffCalculators.formatMoneyWholeIfClean(hourlyWageCents, currencySymbol)}/Std. netto. Passe ihn an für echte Lebenszeit.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
        )
      }
      FilledTonalButton(
        onClick = onConfigure,
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("setup_wage_button"),
      ) {
        Text("Setzen")
      }
      IconButton(onClick = onDismiss) {
        Icon(
          imageVector = Icons.Outlined.Close,
          contentDescription = "Hinweis schließen",
          tint = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
fun ReadyDecisionCard(
  item: CoolOffItem,
  settings: UserSettings,
  onSkip: () -> Unit,
  onBuy: () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("ready_item_card_${item.id}"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.HourglassTop,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = "ABGEKÜHLT · BEREIT",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
        Spacer(modifier = Modifier.weight(1f))
        Text(
          text = CoolOffCalculators.formatMoneyDiscreet(
            item.priceCents,
            settings.currencySymbol,
            settings.discreetMode,
          ),
          style = MonoMediumStyle,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = item.title,
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = "Kostet ${CoolOffCalculators.formatWorkTime(item.priceCents, settings.hourlyWageCents)} Arbeit · Trigger: ${item.itemMood.label}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = onSkip,
          modifier = Modifier
            .weight(1.25f)
            .heightIn(min = 48.dp)
            .testTag("ready_skip_button_${item.id}"),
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
          Spacer(modifier = Modifier.width(6.dp))
          Text("Verzichten", maxLines = 1)
        }
        OutlinedButton(
          onClick = onBuy,
          modifier = Modifier
            .weight(0.95f)
            .heightIn(min = 48.dp)
            .testTag("ready_buy_button_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.ShoppingBag,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Kaufen", maxLines = 1)
        }
      }
    }
  }
}

@Composable
fun CoolingItemCard(
  item: CoolOffItem,
  nowMillis: Long,
  settings: UserSettings,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val remaining = (item.unlockAtMillis - nowMillis).coerceAtLeast(0L)
  val progress = CoolOffCalculators.coolingProgress(item.createdAtMillis, item.unlockAtMillis, nowMillis)
  val workTime = CoolOffCalculators.formatWorkTime(item.priceCents, settings.hourlyWageCents)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("cooling_item_card_${item.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FrostCountdownRing(
        progress = progress,
        ringSize = 62.dp,
        strokeWidth = 4.5.dp,
      ) {
        Icon(
          imageVector = categoryIcon(item.itemCategory),
          contentDescription = item.itemCategory.label,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
      }

      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = CoolOffCalculators.formatCountdown(remaining),
            style = MonoBadgeStyle,
            color = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text = " · ${item.itemMood.label}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
          Text(
            text = "= $workTime Lebenszeit",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      Spacer(modifier = Modifier.width(10.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = CoolOffCalculators.formatMoneyWholeDiscreet(
            item.priceCents,
            settings.currencySymbol,
            settings.discreetMode,
          ),
          style = MonoMediumStyle,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = CoolOffCalculators.formatShortRemaining(remaining),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun EmptyVaultHero(
  settings: UserSettings,
  onParkFirst: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val previewPainter = if (LocalInspectionMode.current) {
    painterResource(R.drawable.img_vault_calm_1798465710638)
  } else {
    null
  }
  val exampleTime = CoolOffCalculators.formatWorkTime(12_000L, settings.hourlyWageCents)

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      AsyncImage(
        model = R.drawable.img_vault_calm_1798465710638,
        contentDescription = "Ruhige Sanduhr auf warmem Leinentisch",
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(16f / 10f)
          .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
      )
      Column(modifier = Modifier.padding(20.dp)) {
        Text(
          text = "Dein Tresor ist angenehm leer.",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Bevor du impulsiv kaufst, parke den Wunsch hier. ${CoolOffCalculators.formatMoneyWholeIfClean(12_000L, settings.currencySymbol)} kosten dich aktuell $exampleTime Arbeit — nach 72 Stunden siehst du klarer.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Tipp: Du kannst Produktlinks direkt aus dem Browser über „Teilen → HourCost“ hierher schicken.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
          onClick = onParkFirst,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .testTag("empty_park_first_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("Ersten Wunsch parken")
        }
      }
    }
  }
}

@Composable
fun ReflectionCheckCard(
  item: CoolOffItem,
  settings: UserSettings,
  onAnswerYes: () -> Unit,
  onAnswerNo: () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bought = item.itemStatus == com.example.data.ItemStatus.BOUGHT
  val question = if (bought) {
    "War „${item.title}“ das Geld wirklich wert?"
  } else {
    "Vermisst du „${item.title}“ nach 7 Tagen überhaupt?"
  }
  val yesLabel = if (bought) "Ja, lohnt sich" else "Ja, etwas"
  val noLabel = if (bought) "Eher Fehlkauf" else "Nein, gar nicht"

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("reflection_card_${item.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
    ),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "7-TAGE REUE-CHECK",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        )
        Text(
          text = CoolOffCalculators.formatMoneyWholeDiscreet(
            item.priceCents,
            settings.currencySymbol,
            settings.discreetMode,
          ),
          style = MonoBadgeStyle,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = question,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onAnswerNo,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("reflection_no_${item.id}"),
        ) {
          Text(noLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          onClick = onAnswerYes,
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("reflection_yes_${item.id}"),
        ) {
          Text(yesLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}
