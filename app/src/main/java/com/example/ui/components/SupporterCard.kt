package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.domain.SupporterConfig
import com.example.domain.SupporterThemeStyle
import com.example.ui.theme.MonoBadgeStyle

@Composable
fun SupporterSettingsCard(
  settings: UserSettings,
  totalSavedCents: Long,
  onUnlockSupporter: () -> Unit,
  onSelectThemeStyle: (SupporterThemeStyle) -> Unit,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
  showOuterCard: Boolean = true,
) {
  val context = LocalContext.current
  val uriHandler = LocalUriHandler.current

  val coffeePriceCents = 350L
  val coffeeWorkTime = CoolOffCalculators.formatWorkTimeDiscreet(
    coffeePriceCents,
    settings.hourlyWageCents,
    settings.discreetMode,
  )
  val coffeePriceFormatted = CoolOffCalculators.formatMoney(coffeePriceCents, settings.currencySymbol)
  val savedFormatted = CoolOffCalculators.formatMoneyWholeDiscreet(
    totalSavedCents,
    settings.currencySymbol,
    settings.discreetMode,
  )
  val netGainCents = totalSavedCents - coffeePriceCents
  val absNetGainFormatted = CoolOffCalculators.formatMoneyWholeDiscreet(
    kotlin.math.abs(netGainCents),
    settings.currencySymbol,
    settings.discreetMode,
  )

  val contentBody: @Composable () -> Unit = {
    Column(modifier = if (showOuterCard) Modifier.padding(18.dp) else Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = if (settings.isSupporter) Icons.Rounded.Verified else Icons.Outlined.Coffee,
            contentDescription = null,
            tint = if (settings.isSupporter) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.supporter_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (settings.isSupporter) {
            MaterialTheme.colorScheme.tertiaryContainer
          } else {
            MaterialTheme.colorScheme.surfaceVariant
          },
        ) {
          Text(
            text = stringResource(
              if (settings.isSupporter) R.string.supporter_badge_unlocked else R.string.supporter_badge_foss,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = if (settings.isSupporter) {
              MaterialTheme.colorScheme.onTertiaryContainer
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Spacer(modifier = Modifier.height(10.dp))

      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = stringResource(R.string.supporter_coffee_heading),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(6.dp))

          if (totalSavedCents > 0L) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.supporter_saved_row),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "+$savedFormatted",
                style = MonoBadgeStyle,
                color = MaterialTheme.colorScheme.tertiary,
              )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(R.string.supporter_coffee_row),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "-$coffeePriceFormatted ($coffeeWorkTime)",
                style = MonoBadgeStyle,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = stringResource(
                  if (netGainCents >= 0L) R.string.supporter_net_profit else R.string.supporter_until_profit,
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (settings.discreetMode) {
                  absNetGainFormatted
                } else if (netGainCents >= 0L) {
                  "+$absNetGainFormatted"
                } else {
                  "-$absNetGainFormatted"
                },
                style = MonoBadgeStyle,
                fontWeight = FontWeight.Bold,
                color = if (netGainCents >= 0L) {
                  MaterialTheme.colorScheme.tertiary
                } else {
                  MaterialTheme.colorScheme.secondary
                },
              )
            }
          } else {
            Text(
              text = stringResource(
                R.string.supporter_zero_pitch,
                coffeePriceFormatted,
                coffeeWorkTime,
                settings.currencySymbol,
              ),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = stringResource(R.string.supporter_quote),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Text(
        text = stringResource(R.string.supporter_palette_heading),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(8.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SupporterThemeStyle.entries.forEach { style ->
          val selected = settings.themeStyle == style
          val locked = style.requiresSupporter && !settings.isSupporter
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
              MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            },
            border = BorderStroke(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 56.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { onSelectThemeStyle(style) }
              .testTag("theme_swatch_${style.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(Color(style.swatchArgb))
                  .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                if (selected) {
                  Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(R.string.cd_theme_active),
                    tint = Color.White,
                    modifier = Modifier.size(13.dp),
                  )
                } else if (locked) {
                  Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = stringResource(R.string.cd_theme_locked),
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(11.dp),
                  )
                }
              }
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = style.label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))
      Button(
        onClick = {
          runCatching { uriHandler.openUri(SupporterConfig.BUY_ME_A_COFFEE_URL) }
            .onFailure { onShowToast(context.getString(R.string.toast_browser_failed)) }
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("donate_bmc_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Coffee,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.supporter_donate_cta, coffeePriceFormatted))
      }

      if (!settings.isSupporter) {
        Spacer(modifier = Modifier.height(8.dp))
        FilledTonalButton(
          onClick = onUnlockSupporter,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("unlock_supporter_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(stringResource(R.string.supporter_honor_cta))
        }
      } else {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.supporter_thank_you),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.tertiary,
        )
      }
    }
  }

  if (showOuterCard) {
    Card(
      modifier = modifier.fillMaxWidth(),
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(
        width = 1.dp,
        color = if (settings.isSupporter) {
          MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
        } else {
          MaterialTheme.colorScheme.outlineVariant
        },
      ),
      elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
      contentBody()
    }
  } else {
    Box(modifier = modifier.fillMaxWidth()) {
      contentBody()
    }
  }
}
