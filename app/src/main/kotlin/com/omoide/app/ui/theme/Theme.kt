package com.omoide.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val OmoideDarkColorScheme = darkColorScheme(
  primary = OmoideAccentOrange,
  onPrimary = OmoideTextPrimary,
  primaryContainer = OmoideSurfaceElevated,
  onPrimaryContainer = OmoideTextPrimary,
  secondary = OmoideAccentCobalt,
  onSecondary = OmoideTextPrimary,
  secondaryContainer = OmoideTileEmpty,
  onSecondaryContainer = OmoideTextSecondary,
  tertiary = OmoideStampCream,
  background = OmoideBlack,
  onBackground = OmoideTextPrimary,
  surface = OmoideSurfaceDark,
  onSurface = OmoideTextPrimary,
  surfaceVariant = OmoideTileEmpty,
  onSurfaceVariant = OmoideTextSecondary,
  outline = OmoideDivider,
  error = OmoideError,
  onError = OmoideTextPrimary,
)

@Composable
fun OmoideTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = OmoideDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
