package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.ImpulseCategory
import com.example.data.ImpulseMood
import com.example.data.ItemStatus
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.domain.SatireCopy
import com.example.domain.SupporterThemeStyle
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.MonoMediumStyle
import java.util.Locale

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
  ringSize: Dp = 56.dp,
  strokeWidth: Dp = 3.8.dp,
  isReady: Boolean = false,
  centerContent: @Composable () -> Unit,
) {
  val animatedProgress by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(dampingRatio = 0.82f, stiffness = 220f),
    label = "frost_arc_progress",
  )
  val trackColor = MaterialTheme.colorScheme.outlineVariant
  val activeColor = if (isReady) {
    MaterialTheme.colorScheme.tertiary
  } else {
    MaterialTheme.colorScheme.secondary
  }
  val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)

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
  resistanceStreak: Int,
  settings: UserSettings,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cardBase = when (settings.themeStyle) {
    SupporterThemeStyle.GRAPHITE -> Color(0xFF0F172A)
    SupporterThemeStyle.SAGE -> Color(0xFF0B2F2D)
    SupporterThemeStyle.COBALT -> Color(0xFF0F1E46)
    SupporterThemeStyle.AMBER -> Color(0xFF27180D)
  }

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = cardBase,
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
    ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.hero_eyebrow),
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.72f),
            )
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White.copy(alpha = 0.10f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            modifier = Modifier
              .clip(RoundedCornerShape(12.dp))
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
                contentDescription = stringResource(R.string.cd_adjust_wage),
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              val perMonthUnit = stringResource(R.string.unit_per_month)
              Text(
                text = when {
                  settings.discreetMode && settings.budgetMode -> "•••$perMonthUnit"
                  settings.discreetMode -> "•••/h"
                  settings.budgetMode -> "${CoolOffCalculators.formatMoneyWholeIfClean(settings.freeMonthlyBudgetCents, settings.currencySymbol)}$perMonthUnit"
                  else -> "${CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol)}/h"
                },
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
          text = SatireCopy.heroSubtitle(totalSavedMinutes, settings.discreetMode),
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.78f),
        )

        Spacer(modifier = Modifier.height(18.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HeroMetricPill(
            label = stringResource(R.string.hero_metric_cooling),
            value = "$coolingCount · ${CoolOffCalculators.formatMoneyWholeDiscreet(pendingValueCents, settings.currencySymbol, settings.discreetMode)}",
            modifier = Modifier.weight(1f),
          )
          HeroMetricPill(
            label = stringResource(R.string.hero_metric_resistance),
            value = if (resistanceStreak >= 2) {
              stringResource(R.string.hero_streak_format, resistanceRate, resistanceStreak)
            } else {
              stringResource(R.string.hero_rate_format, resistanceRate)
            },
            modifier = Modifier.weight(1f),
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
              text = stringResource(R.string.hero_real_goal, settings.savingsGoalName),
              style = MaterialTheme.typography.labelMedium,
              color = Color.White.copy(alpha = 0.88f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            val isGerman = Locale.getDefault().language.equals("de", ignoreCase = true)
            val pctLabel = if (settings.discreetMode) {
              if (isGerman) "•• %" else "••%"
            } else {
              if (isGerman) "$pct %" else "$pct%"
            }
            Text(
              text = "$pctLabel · ${CoolOffCalculators.formatMoneyWholeDiscreet(settings.savingsGoalCents, settings.currencySymbol, settings.discreetMode)}",
              style = MonoBadgeStyle,
              color = Color.White.copy(alpha = 0.88f),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          LinearProgressIndicator(
            progress = { goalProgress },
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.tertiary,
            trackColor = Color.White.copy(alpha = 0.14f),
          )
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
    color = Color.White.copy(alpha = 0.08f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
  ) {
    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.65f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MonoMediumStyle.copy(fontSize = androidx.compose.ui.unit.TextUnit(13.5f, androidx.compose.ui.unit.TextUnitType.Sp)),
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
  discreetMode: Boolean = false,
  onConfigure: () -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
      ) {
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.padding(top = 2.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Tune,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier
              .padding(7.dp)
              .size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.setup_wage_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(3.dp))
          val wageDisplay = if (discreetMode) {
            "•••"
          } else {
            CoolOffCalculators.formatMoneyWholeIfClean(hourlyWageCents, currencySymbol)
          }
          Text(
            text = stringResource(R.string.setup_wage_body, wageDisplay),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.cd_dismiss_hint),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Spacer(modifier = Modifier.height(10.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        StepBadge(stringResource(R.string.setup_step_1), Modifier.weight(1f))
        StepBadge(stringResource(R.string.setup_step_2), Modifier.weight(1f))
        StepBadge(stringResource(R.string.setup_step_3), Modifier.weight(1f))
      }
      Spacer(modifier = Modifier.height(12.dp))
      Button(
        onClick = onConfigure,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(end = 10.dp)
          .heightIn(min = 48.dp)
          .testTag("setup_wage_button"),
      ) {
        Text(stringResource(R.string.setup_wage_cta))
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
  nowMillis: Long = System.currentTimeMillis(),
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("ready_item_card_${item.id}"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.40f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.tertiaryContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.HourglassTop,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = stringResource(R.string.ready_badge),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
          }
        }
        if (item.isSubscription) {
          Spacer(modifier = Modifier.width(6.dp))
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = stringResource(R.string.badge_sub_year),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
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
      val readyBudgetCompact = if (settings.budgetMode && settings.freeMonthlyBudgetCents > 0L) {
        val basisCents = if (item.isSubscription) item.monthlyPriceCents else item.priceCents
        CoolOffCalculators.formatBudgetShareCompact(
          basisCents,
          settings.freeMonthlyBudgetCents,
          settings.discreetMode,
        )
      } else {
        null
      }
      Text(
        text = if (readyBudgetCompact != null) {
          stringResource(R.string.ready_budget_mood, readyBudgetCompact, item.itemMood.label)
        } else {
          stringResource(
            R.string.ready_work_mood,
            CoolOffCalculators.formatWorkTimeDiscreet(
              item.priceCents,
              settings.hourlyWageCents,
              settings.discreetMode,
            ),
            item.itemMood.label,
          )
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(4.dp))
      val elapsedText = CoolOffCalculators.formatElapsedSinceParked(item.createdAtMillis, nowMillis)
      Text(
        text = if (item.itemMood == ImpulseMood.ANGEBOT) {
          stringResource(R.string.ready_deal_reminder, elapsedText)
        } else {
          stringResource(R.string.ready_parked_elapsed, elapsedText)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = stringResource(R.string.ready_prompt),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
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
          shape = RoundedCornerShape(14.dp),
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
          Text(stringResource(R.string.action_skip), maxLines = 1)
        }
        OutlinedButton(
          onClick = onBuy,
          modifier = Modifier
            .weight(0.95f)
            .heightIn(min = 48.dp)
            .testTag("ready_buy_button_${item.id}"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ShoppingBag,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_buy), maxLines = 1)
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
  val workTime = CoolOffCalculators.formatWorkTimeDiscreet(item.priceCents, settings.hourlyWageCents, settings.discreetMode)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("cooling_item_card_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FrostCountdownRing(
        progress = progress,
        ringSize = 56.dp,
        strokeWidth = 3.8.dp,
      ) {
        Icon(
          imageVector = categoryIcon(item.itemCategory),
          contentDescription = item.itemCategory.label,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(21.dp),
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
            modifier = Modifier.size(13.dp),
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
        Spacer(modifier = Modifier.height(6.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          val coolingBudgetCompact = if (settings.budgetMode && settings.freeMonthlyBudgetCents > 0L) {
            val basisCents = if (item.isSubscription) item.monthlyPriceCents else item.priceCents
            CoolOffCalculators.formatBudgetShareCompact(
              basisCents,
              settings.freeMonthlyBudgetCents,
              settings.discreetMode,
            )
          } else {
            null
          }
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.weight(1f, fill = false),
          ) {
            Text(
              text = if (coolingBudgetCompact != null) {
                if (item.isSubscription) {
                  stringResource(R.string.cooling_budget_badge_sub, coolingBudgetCompact)
                } else {
                  coolingBudgetCompact
                }
              } else {
                stringResource(
                  if (item.isSubscription) R.string.cooling_work_badge_sub else R.string.cooling_work_badge,
                  workTime,
                )
              },
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          if (item.isSubscription) {
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = stringResource(R.string.badge_sub_year),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
              )
            }
          }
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
  val exampleTime = CoolOffCalculators.formatWorkTimeDiscreet(
    12_000L,
    settings.hourlyWageCents,
    settings.discreetMode,
  )
  val examplePrice = CoolOffCalculators.formatMoneyWholeIfClean(12_000L, settings.currencySymbol)
  val wageHintDisplay = if (settings.discreetMode) {
    "•••"
  } else {
    CoolOffCalculators.formatMoneyWholeIfClean(settings.hourlyWageCents, settings.currencySymbol)
  }
  val secondaryAccent = MaterialTheme.colorScheme.secondary
  val tertiaryAccent = MaterialTheme.colorScheme.tertiary
  val outlineColor = MaterialTheme.colorScheme.outlineVariant

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier.size(54.dp),
            contentAlignment = Alignment.Center,
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val stroke = 3.5.dp.toPx()
              val inset = stroke / 2f
              val arcSize = Size(size.width - stroke, size.height - stroke)
              drawArc(
                color = outlineColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke),
              )
              drawArc(
                color = secondaryAccent,
                startAngle = -90f,
                sweepAngle = 235f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
              )
              drawCircle(
                color = tertiaryAccent,
                radius = 4.dp.toPx(),
                center = Offset(size.width / 2f, size.height / 2f),
              )
            }
          }
          Spacer(modifier = Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.empty_eyebrow),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
              text = "$examplePrice → $exampleTime",
              style = MonoMediumStyle,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            val isGerman = Locale.getDefault().language.equals("de", ignoreCase = true)
            val emptySubText = when {
              settings.discreetMode && settings.budgetMode ->
                stringResource(R.string.empty_example_sub_budget, if (isGerman) "•• % Budget" else "••% budget")
              settings.discreetMode -> stringResource(R.string.empty_example_sub, wageHintDisplay)
              settings.budgetMode && settings.freeMonthlyBudgetCents > 0L -> {
                CoolOffCalculators.formatBudgetShareHint(12_000L, settings.freeMonthlyBudgetCents)?.let { hint ->
                  stringResource(R.string.empty_example_sub_budget, hint)
                } ?: stringResource(R.string.empty_example_sub_tight, settings.currencySymbol)
              }
              settings.budgetMode -> stringResource(R.string.empty_example_sub_tight, settings.currencySymbol)
              else -> stringResource(R.string.empty_example_sub, wageHintDisplay)
            }
            Text(
              text = emptySubText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(16.dp))
      Text(
        text = stringResource(R.string.empty_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.empty_body),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(14.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        StepBadge(stringResource(R.string.empty_step_1), Modifier.weight(1f))
        StepBadge(stringResource(R.string.empty_step_2), Modifier.weight(1f))
        StepBadge(stringResource(R.string.empty_step_3), Modifier.weight(1f))
      }

      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onParkFirst,
        shape = RoundedCornerShape(14.dp),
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
        Text(stringResource(R.string.empty_cta))
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = stringResource(R.string.empty_pro_tip),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun StepBadge(text: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(10.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
    )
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
  val bought = item.itemStatus == ItemStatus.BOUGHT
  val question = if (bought) {
    stringResource(R.string.reflection_q_bought, item.title)
  } else {
    stringResource(R.string.reflection_q_skipped, item.title)
  }
  val yesLabel = stringResource(if (bought) R.string.reflection_yes_bought else R.string.reflection_yes_skipped)
  val noLabel = stringResource(if (bought) R.string.reflection_no_bought else R.string.reflection_no_skipped)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("reflection_card_${item.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = stringResource(R.string.reflection_badge),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Text(
          text = CoolOffCalculators.formatMoneyWholeDiscreet(
            item.priceCents,
            settings.currencySymbol,
            settings.discreetMode,
          ),
          style = MonoBadgeStyle,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = question,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onAnswerNo,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .testTag("reflection_no_${item.id}"),
        ) {
          Text(noLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
          onClick = onAnswerYes,
          shape = RoundedCornerShape(12.dp),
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
