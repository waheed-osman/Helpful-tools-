package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
  primary = DarkTealPrimary,
  onPrimary = DarkTealOnPrimary,
  primaryContainer = DarkTealPrimaryContainer,
  onPrimaryContainer = DarkTealOnPrimaryContainer,
  secondary = DarkAmberSecondary,
  onSecondary = DarkAmberOnSecondary,
  secondaryContainer = DarkAmberSecondaryContainer,
  onSecondaryContainer = DarkAmberOnSecondaryContainer,
  tertiary = DarkSageTertiary,
  onTertiary = DarkSageOnTertiary,
  tertiaryContainer = DarkSageTertiaryContainer,
  onTertiaryContainer = DarkSageOnTertiaryContainer,
  background = DarkSlateBackground,
  onBackground = DarkInkOnBackground,
  surface = DarkSlateSurface,
  onSurface = DarkInkOnBackground,
  surfaceVariant = DarkSlateSurfaceVariant,
  onSurfaceVariant = DarkInkOnSurfaceVariant,
  outline = DarkOutline,
  error = CoralError,
  errorContainer = CoralErrorContainer,
)

private val LightColorScheme = lightColorScheme(
  primary = TealPrimary,
  onPrimary = TealOnPrimary,
  primaryContainer = TealPrimaryContainer,
  onPrimaryContainer = TealOnPrimaryContainer,
  secondary = AmberSecondary,
  onSecondary = AmberOnSecondary,
  secondaryContainer = AmberSecondaryContainer,
  onSecondaryContainer = AmberOnSecondaryContainer,
  tertiary = SageTertiary,
  onTertiary = SageOnTertiary,
  tertiaryContainer = SageTertiaryContainer,
  onTertiaryContainer = SageOnTertiaryContainer,
  background = SandBackground,
  onBackground = InkOnBackground,
  surface = SandSurface,
  onSurface = InkOnBackground,
  surfaceVariant = SandSurfaceVariant,
  onSurfaceVariant = InkOnSurfaceVariant,
  outline = SandOutline,
  error = CoralError,
  errorContainer = CoralErrorContainer,
)

val AppShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun DailyMateTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = AppShapes,
    content = content,
  )
}
