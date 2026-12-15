package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
  primary = JudicialIndigoDark,
  onPrimary = Color(0xFF0A1B36),
  primaryContainer = JudicialIndigoContainerDark,
  onPrimaryContainer = JudicialIndigoDark,
  secondary = AshokaEmeraldDark,
  onSecondary = Color(0xFF072618),
  secondaryContainer = AshokaEmeraldContainerDark,
  onSecondaryContainer = AshokaEmeraldDark,
  tertiary = CautionAmberDark,
  error = RiskCrimsonDark,
  errorContainer = RiskCrimsonContainerDark,
  background = InkCanvasDark,
  onBackground = InkPrimaryDark,
  surface = SurfaceCardDark,
  onSurface = InkPrimaryDark,
  surfaceVariant = SurfaceMutedDark,
  onSurfaceVariant = InkSecondaryDark,
  outline = HairlineDark,
  outlineVariant = HairlineDark,
)

private val LightColorScheme = lightColorScheme(
  primary = JudicialIndigo,
  onPrimary = Color.White,
  primaryContainer = JudicialIndigoLight,
  onPrimaryContainer = JudicialIndigo,
  secondary = AshokaEmerald,
  onSecondary = Color.White,
  secondaryContainer = AshokaEmeraldSoft,
  onSecondaryContainer = AshokaEmerald,
  tertiary = CautionAmber,
  error = RiskCrimson,
  errorContainer = RiskCrimsonSoft,
  background = PaperCanvasLight,
  onBackground = InkPrimaryLight,
  surface = SurfaceCardLight,
  onSurface = InkPrimaryLight,
  surfaceVariant = SurfaceMutedLight,
  onSurfaceVariant = InkSecondaryLight,
  outline = HairlineLight,
  outlineVariant = HairlineLight,
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content,
  )
}
