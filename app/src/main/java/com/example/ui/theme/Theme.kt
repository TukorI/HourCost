package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CoolOffDarkColors = darkColorScheme(
  primary = SlateNavyPrimaryDark,
  onPrimary = Color(0xFF0A202D),
  primaryContainer = SlateNavyContainerDark,
  onPrimaryContainer = OnSlateNavyContainerDark,
  secondary = FrostAmberDark,
  onSecondary = Color(0xFF331B00),
  secondaryContainer = FrostAmberContainerDark,
  onSecondaryContainer = OnFrostAmberContainerDark,
  tertiary = SavedEucalyptusDark,
  onTertiary = Color(0xFF062619),
  tertiaryContainer = SavedEucalyptusContainerDark,
  onTertiaryContainer = OnSavedEucalyptusContainerDark,
  background = MidnightBg,
  onBackground = MidnightInk,
  surface = MidnightSurface,
  onSurface = MidnightInk,
  surfaceVariant = MidnightSurfaceHigh,
  onSurfaceVariant = MidnightInkMuted,
  surfaceContainerLowest = MidnightBg,
  surfaceContainerLow = MidnightSurface,
  surfaceContainer = MidnightSurfaceHigh,
  surfaceContainerHigh = MidnightSurfaceHighest,
  outline = MidnightOutline,
  outlineVariant = MidnightOutlineVariant,
  error = SpentTerracottaDark,
  errorContainer = SpentTerracottaContainerDark,
  onErrorContainer = OnSpentTerracottaContainerDark,
)

private val CoolOffLightColors = lightColorScheme(
  primary = SlateNavyPrimary,
  onPrimary = Color.White,
  primaryContainer = SlateNavyContainer,
  onPrimaryContainer = OnSlateNavyContainer,
  secondary = FrostAmberSecondary,
  onSecondary = Color.White,
  secondaryContainer = FrostAmberContainer,
  onSecondaryContainer = OnFrostAmberContainer,
  tertiary = SavedEucalyptusTertiary,
  onTertiary = Color.White,
  tertiaryContainer = SavedEucalyptusContainer,
  onTertiaryContainer = OnSavedEucalyptusContainer,
  background = VaultAlabaster,
  onBackground = VaultInk,
  surface = VaultSurfaceWhite,
  onSurface = VaultInk,
  surfaceVariant = VaultSurfaceMuted,
  onSurfaceVariant = VaultInkMuted,
  surfaceContainerLowest = VaultSurfaceWhite,
  surfaceContainerLow = VaultAlabaster,
  surfaceContainer = VaultSurfaceMuted,
  surfaceContainerHigh = VaultSurfaceHigh,
  outline = VaultOutline,
  outlineVariant = VaultOutlineVariant,
  error = SpentTerracottaError,
  errorContainer = SpentTerracottaContainer,
  onErrorContainer = OnSpentTerracottaContainer,
)

val CoolOffShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CoolOffTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = if (darkTheme) CoolOffDarkColors else CoolOffLightColors,
    typography = Typography,
    shapes = CoolOffShapes,
    content = content,
  )
}
