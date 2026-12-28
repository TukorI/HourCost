package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.domain.SupporterThemeStyle

private fun lightSchemeFor(style: SupporterThemeStyle): ColorScheme {
  val (primary, onPrimary, primaryContainer, onPrimaryContainer) = when (style) {
    SupporterThemeStyle.GRAPHITE -> Quad(
      GraphitePrimaryLight,
      Color.White,
      GraphiteContainerLight,
      OnGraphiteContainerLight,
    )
    SupporterThemeStyle.SAGE -> Quad(
      SagePrimaryLight,
      Color.White,
      SageContainerLight,
      OnSageContainerLight,
    )
    SupporterThemeStyle.COBALT -> Quad(
      CobaltPrimaryLight,
      Color.White,
      CobaltContainerLight,
      OnCobaltContainerLight,
    )
    SupporterThemeStyle.AMBER -> Quad(
      AmberPrimaryLight,
      Color.White,
      AmberContainerLight,
      OnAmberContainerLight,
    )
  }

  return lightColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = TimerAmberLight,
    onSecondary = Color.White,
    secondaryContainer = TimerAmberContainerLight,
    onSecondaryContainer = OnTimerAmberContainerLight,
    tertiary = SavedEmeraldLight,
    onTertiary = Color.White,
    tertiaryContainer = SavedEmeraldContainerLight,
    onTertiaryContainer = OnSavedEmeraldContainerLight,
    background = StudioBg,
    onBackground = StudioInk,
    surface = StudioSurface,
    onSurface = StudioInk,
    surfaceVariant = StudioSurfaceMuted,
    onSurfaceVariant = StudioInkMuted,
    surfaceContainerLowest = StudioSurface,
    surfaceContainerLow = StudioBg,
    surfaceContainer = StudioSurfaceMuted,
    surfaceContainerHigh = StudioSurfaceHigh,
    outline = StudioOutline,
    outlineVariant = StudioOutlineVariant,
    error = SpentRoseLight,
    errorContainer = SpentRoseContainerLight,
    onErrorContainer = OnSpentRoseContainerLight,
  )
}

private fun darkSchemeFor(style: SupporterThemeStyle): ColorScheme {
  val (primary, onPrimary, primaryContainer, onPrimaryContainer) = when (style) {
    SupporterThemeStyle.GRAPHITE -> Quad(
      GraphitePrimaryDark,
      Color(0xFF0F172A),
      GraphiteContainerDark,
      OnGraphiteContainerDark,
    )
    SupporterThemeStyle.SAGE -> Quad(
      SagePrimaryDark,
      Color(0xFF042F2E),
      SageContainerDark,
      OnSageContainerDark,
    )
    SupporterThemeStyle.COBALT -> Quad(
      CobaltPrimaryDark,
      Color(0xFF172554),
      CobaltContainerDark,
      OnCobaltContainerDark,
    )
    SupporterThemeStyle.AMBER -> Quad(
      AmberPrimaryDark,
      Color(0xFF451A03),
      AmberContainerDark,
      OnAmberContainerDark,
    )
  }

  return darkColorScheme(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = TimerAmberDark,
    onSecondary = Color(0xFF451A03),
    secondaryContainer = TimerAmberContainerDark,
    onSecondaryContainer = OnTimerAmberContainerDark,
    tertiary = SavedEmeraldDark,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = SavedEmeraldContainerDark,
    onTertiaryContainer = OnSavedEmeraldContainerDark,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianInkMuted,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = SpentRoseDark,
    errorContainer = SpentRoseContainerDark,
    onErrorContainer = OnSpentRoseContainerDark,
  )
}

private data class Quad(
  val primary: Color,
  val onPrimary: Color,
  val container: Color,
  val onContainer: Color,
)

val CoolOffShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun CoolOffTheme(
  themeStyle: SupporterThemeStyle = SupporterThemeStyle.GRAPHITE,
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = if (darkTheme) darkSchemeFor(themeStyle) else lightSchemeFor(themeStyle),
    typography = Typography,
    shapes = CoolOffShapes,
    content = content,
  )
}
