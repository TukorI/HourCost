package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.CoolOffItem
import com.example.data.UserSettings
import com.example.domain.CoolOffCalculators
import com.example.domain.SupporterThemeStyle
import com.example.domain.WrappedPeriod
import com.example.domain.WrappedSummary
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.MonoMediumStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private data class WrappedPalette(
  val bgTop: Int,
  val bgBottom: Int,
  val cardSurface: Int,
  val accent: Int,
  val accentSecondary: Int,
  val composeBase: Color,
  val composeAccent: Color,
)

private fun paletteFor(style: SupporterThemeStyle): WrappedPalette = when (style) {
  SupporterThemeStyle.GRAPHITE -> WrappedPalette(
    bgTop = 0xFF0F172A.toInt(),
    bgBottom = 0xFF020617.toInt(),
    cardSurface = 0xFF1E293B.toInt(),
    accent = 0xFF34D399.toInt(),
    accentSecondary = 0xFFF59E0B.toInt(),
    composeBase = Color(0xFF0F172A),
    composeAccent = Color(0xFF34D399),
  )
  SupporterThemeStyle.SAGE -> WrappedPalette(
    bgTop = 0xFF0B2F2D.toInt(),
    bgBottom = 0xFF041C1B.toInt(),
    cardSurface = 0xFF134E4A.toInt(),
    accent = 0xFF5EEAD4.toInt(),
    accentSecondary = 0xFFFBBF24.toInt(),
    composeBase = Color(0xFF0B2F2D),
    composeAccent = Color(0xFF5EEAD4),
  )
  SupporterThemeStyle.COBALT -> WrappedPalette(
    bgTop = 0xFF0F1E46.toInt(),
    bgBottom = 0xFF07112B.toInt(),
    cardSurface = 0xFF1E3A8A.toInt(),
    accent = 0xFF60A5FA.toInt(),
    accentSecondary = 0xFF34D399.toInt(),
    composeBase = Color(0xFF0F1E46),
    composeAccent = Color(0xFF60A5FA),
  )
  SupporterThemeStyle.AMBER -> WrappedPalette(
    bgTop = 0xFF27180D.toInt(),
    bgBottom = 0xFF140B05.toInt(),
    cardSurface = 0xFF422714.toInt(),
    accent = 0xFFFBBF24.toInt(),
    accentSecondary = 0xFF34D399.toInt(),
    composeBase = Color(0xFF27180D),
    composeAccent = Color(0xFFFBBF24),
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappedShareSheet(
  items: List<CoolOffItem>,
  settings: UserSettings,
  nowMillis: Long,
  onDismiss: () -> Unit,
  onShareError: (String) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  var selectedPeriod by rememberSaveable { mutableStateOf(WrappedPeriod.ALL_TIME) }
  var hideAmounts by rememberSaveable(settings.discreetMode) { mutableStateOf(settings.discreetMode) }
  var isRendering by remember { mutableStateOf(false) }

  val summary = remember(items, settings, selectedPeriod, nowMillis) {
    WrappedSummary.compute(
      items = items,
      settings = settings,
      period = selectedPeriod,
      nowMillis = nowMillis,
    )
  }
  val palette = remember(settings.themeStyle) { paletteFor(settings.themeStyle) }

  val isGerman = Locale.getDefault().language.equals("de", ignoreCase = true)
  val resistancePctText = if (isGerman) {
    "${summary.resistanceRatePercent} %"
  } else {
    "${summary.resistanceRatePercent}%"
  }
  val heroHeadline = if (hideAmounts) {
    resistancePctText
  } else {
    CoolOffCalculators.formatMoneyWholeIfClean(summary.savedCents, summary.currencySymbol)
  }
  val heroSubtitle = if (hideAmounts) {
    stringResource(R.string.wrapped_hero_sub_anon, summary.skippedCount, summary.totalDecidedCount)
  } else {
    stringResource(
      R.string.wrapped_hero_sub_money,
      CoolOffCalculators.formatWorkHoursCompact(summary.savedMinutes),
      summary.skippedCount,
    )
  }

  val metric1Label = stringResource(R.string.wrapped_metric_resistance)
  val metric1Value = resistancePctText
  val metric2Label = stringResource(R.string.wrapped_metric_streak)
  val metric2Value = "${summary.bestStreak}×"
  val metric3Label = stringResource(R.string.wrapped_metric_skipped)
  val metric3Value = "${summary.skippedCount} / ${summary.totalDecidedCount}"
  val metric4Label = stringResource(R.string.wrapped_metric_co2)
  val metric4Value = if (summary.co2Kg > 0) "≈ ${summary.co2Kg} kg" else "0 kg"

  val triggerLine = summary.topTriggerMood?.let {
    stringResource(R.string.wrapped_top_trigger_line, it.label)
  }
  val biggestSkipLine = summary.biggestSkipTitle?.let { title ->
    if (hideAmounts) {
      stringResource(R.string.wrapped_biggest_skip_anon, title)
    } else {
      stringResource(
        R.string.wrapped_biggest_skip_money,
        title,
        CoolOffCalculators.formatMoneyWholeIfClean(summary.biggestSkipCents, summary.currencySymbol),
      )
    }
  }
  val footerText = stringResource(R.string.wrapped_footer_tagline)
  val shareChooserTitle = stringResource(R.string.wrapped_share_chooser_title)
  val shareErrorMsg = stringResource(R.string.toast_wrapped_share_failed)
  val eyebrowText = stringResource(R.string.wrapped_card_eyebrow, summary.periodLabel.uppercase())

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
            text = stringResource(R.string.wrapped_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = stringResource(R.string.wrapped_sheet_subtitle),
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

      Spacer(modifier = Modifier.height(12.dp))
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          WrappedPeriod.MONTH to R.string.wrapped_period_month,
          WrappedPeriod.YEAR to R.string.wrapped_period_year,
          WrappedPeriod.ALL_TIME to R.string.wrapped_period_all,
        ).forEach { (period, labelRes) ->
          FilterChip(
            selected = selectedPeriod == period,
            onClick = { selectedPeriod = period },
            label = { Text(stringResource(labelRes)) },
            modifier = Modifier
              .heightIn(min = 48.dp)
              .testTag("wrapped_period_${period.name.lowercase()}"),
          )
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .clickable { hideAmounts = !hideAmounts },
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Outlined.VisibilityOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.wrapped_hide_amounts_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = stringResource(R.string.wrapped_hide_amounts_sub),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Spacer(modifier = Modifier.width(8.dp))
          Switch(
            checked = hideAmounts,
            onCheckedChange = { hideAmounts = it },
            modifier = Modifier.testTag("wrapped_hide_amounts_switch"),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      // Live card preview matching exported PNG layout
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .testTag("wrapped_preview_card"),
        shape = RoundedCornerShape(20.dp),
        color = palette.composeBase,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(palette.composeAccent),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = eyebrowText,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.72f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }

          Spacer(modifier = Modifier.height(10.dp))
          Text(
            text = heroHeadline,
            style = MaterialTheme.typography.displayLarge,
            color = palette.composeAccent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = heroSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
          )

          Spacer(modifier = Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WrappedPreviewTile(metric1Label, metric1Value, Modifier.weight(1f))
            WrappedPreviewTile(metric2Label, metric2Value, Modifier.weight(1f))
          }
          Spacer(modifier = Modifier.height(8.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            WrappedPreviewTile(metric3Label, metric3Value, Modifier.weight(1f))
            WrappedPreviewTile(metric4Label, metric4Value, Modifier.weight(1f))
          }

          if (biggestSkipLine != null || triggerLine != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color.White.copy(alpha = 0.08f),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                biggestSkipLine?.let {
                  Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                triggerLine?.let {
                  Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = footerText,
            style = MonoBadgeStyle,
            color = Color.White.copy(alpha = 0.55f),
          )
        }
      }

      if (summary.totalDecidedCount == 0) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = stringResource(R.string.wrapped_period_empty_hint),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Spacer(modifier = Modifier.height(18.dp))
      Button(
        onClick = {
          if (isRendering) return@Button
          isRendering = true
          scope.launch {
            val result = withContext(Dispatchers.IO) {
              renderAndPrepareWrappedPng(
                context = context,
                palette = palette,
                eyebrow = eyebrowText,
                heroHeadline = heroHeadline,
                heroSubtitle = heroSubtitle,
                metrics = listOf(
                  metric1Label to metric1Value,
                  metric2Label to metric2Value,
                  metric3Label to metric3Value,
                  metric4Label to metric4Value,
                ),
                biggestSkipLine = biggestSkipLine,
                triggerLine = triggerLine,
                footerText = footerText,
              )
            }
            isRendering = false
            result.onSuccess { uri ->
              val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
              }
              runCatching {
                context.startActivity(Intent.createChooser(shareIntent, shareChooserTitle))
              }.onFailure {
                onShareError(shareErrorMsg)
              }
            }.onFailure {
              onShareError(shareErrorMsg)
            }
          }
        },
        enabled = !isRendering && summary.totalDecidedCount > 0,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp)
          .testTag("wrapped_share_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Share,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.wrapped_share_cta))
      }
    }
  }
}

@Composable
private fun WrappedPreviewTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(12.dp),
    color = Color.White.copy(alpha = 0.08f),
  ) {
    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.65f),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = value,
        style = MonoMediumStyle,
        fontWeight = FontWeight.SemiBold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

private fun renderAndPrepareWrappedPng(
  context: Context,
  palette: WrappedPalette,
  eyebrow: String,
  heroHeadline: String,
  heroSubtitle: String,
  metrics: List<Pair<String, String>>,
  biggestSkipLine: String?,
  triggerLine: String?,
  footerText: String,
): Result<android.net.Uri> = runCatching {
  val width = 1080
  val height = 1350
  val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
  try {
    val canvas = Canvas(bitmap)

    // Background vertical gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        0f,
        height.toFloat(),
        palette.bgTop,
        palette.bgBottom,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Subtle decorative accent glow ring top-right
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.accent
      alpha = 26
      style = Paint.Style.FILL
    }
    canvas.drawCircle(width - 120f, 150f, 260f, glowPaint)

    // Outer framed card
    val pad = 72f
    val cardRect = RectF(pad, pad, width - pad, height - pad)
    val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(30, 255, 255, 255)
      style = Paint.Style.FILL
    }
    val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(48, 255, 255, 255)
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }
    canvas.drawRoundRect(cardRect, 48f, 48f, cardFill)
    canvas.drawRoundRect(cardRect, 48f, 48f, cardBorder)

    val contentLeft = pad + 56f
    val contentRight = width - pad - 56f
    val contentWidth = contentRight - contentLeft

    // Eyebrow dot + label
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
    canvas.drawCircle(contentLeft + 12f, pad + 92f, 12f, dotPaint)

    val eyebrowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(190, 255, 255, 255)
      textSize = 32f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      letterSpacing = 0.08f
    }
    val ellipsizedEyebrow = TextUtils.ellipsize(eyebrow, eyebrowPaint, contentWidth - 44f, TextUtils.TruncateAt.END).toString()
    canvas.drawText(ellipsizedEyebrow, contentLeft + 40f, pad + 103f, eyebrowPaint)

    // Hero headline
    val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.accent
      textSize = 128f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    // Scale down headline if very long so it always fits crisply
    while (heroPaint.measureText(heroHeadline) > contentWidth && heroPaint.textSize > 64f) {
      heroPaint.textSize -= 6f
    }
    canvas.drawText(heroHeadline, contentLeft, pad + 270f, heroPaint)

    // Hero subtitle
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(225, 255, 255, 255)
      textSize = 40f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val ellipsizedSub = TextUtils.ellipsize(heroSubtitle, subPaint, contentWidth, TextUtils.TruncateAt.END).toString()
    canvas.drawText(ellipsizedSub, contentLeft, pad + 345f, subPaint)

    // 2x2 metric grid
    val tileGap = 28f
    val tileWidth = (contentWidth - tileGap) / 2f
    val tileHeight = 190f
    val gridTop = pad + 420f
    val tileBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(26, 255, 255, 255)
    }
    val tileLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(175, 255, 255, 255)
      textSize = 30f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val tileValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.WHITE
      textSize = 56f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
    }

    metrics.take(4).forEachIndexed { idx, (label, value) ->
      val col = idx % 2
      val row = idx / 2
      val left = contentLeft + col * (tileWidth + tileGap)
      val top = gridTop + row * (tileHeight + tileGap)
      val rect = RectF(left, top, left + tileWidth, top + tileHeight)
      canvas.drawRoundRect(rect, 32f, 32f, tileBgPaint)
      val safeLabel = TextUtils.ellipsize(label, tileLabelPaint, tileWidth - 56f, TextUtils.TruncateAt.END).toString()
      val safeVal = TextUtils.ellipsize(value, tileValPaint, tileWidth - 56f, TextUtils.TruncateAt.END).toString()
      canvas.drawText(safeLabel, left + 28f, top + 66f, tileLabelPaint)
      canvas.drawText(safeVal, left + 28f, top + 144f, tileValPaint)
    }

    // Highlight box (biggest skip + top trigger)
    val highlightTop = gridTop + 2 * tileHeight + tileGap + 36f
    if (biggestSkipLine != null || triggerLine != null) {
      val boxHeight = if (biggestSkipLine != null && triggerLine != null) 210f else 128f
      val boxRect = RectF(contentLeft, highlightTop, contentRight, highlightTop + boxHeight)
      canvas.drawRoundRect(boxRect, 32f, 32f, tileBgPaint)

      val highlightMainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textSize = 34f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
      val highlightSecPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.argb(200, 255, 255, 255)
        textSize = 32f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      }
      var lineY = highlightTop + 74f
      biggestSkipLine?.let { line ->
        val safeLine = TextUtils.ellipsize(line, highlightMainPaint, contentWidth - 64f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(safeLine, contentLeft + 32f, lineY, highlightMainPaint)
        lineY += 76f
      }
      triggerLine?.let { line ->
        val safeLine = TextUtils.ellipsize(line, highlightSecPaint, contentWidth - 64f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(safeLine, contentLeft + 32f, lineY, highlightSecPaint)
      }
    }

    // Footer branding
    val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = AndroidColor.argb(150, 255, 255, 255)
      textSize = 30f
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
    }
    canvas.drawText(footerText, contentLeft, height - pad - 56f, footerPaint)

    val outDir = File(context.cacheDir, "shared_wrapped").apply { mkdirs() }
    val outFile = File(outDir, "hourcost_wrapped_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { stream ->
      check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "PNG compression failed" }
    }
    outDir.listFiles()
      ?.sortedByDescending { it.lastModified() }
      ?.drop(3)
      ?.forEach { old -> runCatching { old.delete() } }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  } finally {
    bitmap.recycle()
  }
}
