package com.omoide.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val OmoideMonochromeColorScheme = darkColorScheme(
  primary = OmoideWhite,
  onPrimary = OmoideBlack,
  primaryContainer = OmoideSurfaceElevated,
  onPrimaryContainer = OmoideWhite,
  secondary = OmoidePaperMono,
  onSecondary = OmoideBlack,
  secondaryContainer = OmoideTileEmpty,
  onSecondaryContainer = OmoideTextSecondary,
  tertiary = OmoideSlateMono,
  onTertiary = OmoideWhite,
  background = OmoideBlack,
  onBackground = OmoideTextPrimary,
  surface = OmoideSurfaceDark,
  onSurface = OmoideTextPrimary,
  surfaceVariant = OmoideTileEmpty,
  onSurfaceVariant = OmoideTextSecondary,
  outline = OmoideDivider,
  error = OmoideWhite,
  onError = OmoideBlack,
)

@Composable
fun OmoideTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = OmoideMonochromeColorScheme,
    typography = Typography,
    content = content,
  )
}
