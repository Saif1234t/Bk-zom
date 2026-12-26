package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val StudioDarkColorScheme = darkColorScheme(
  primary = StudioAmber,
  onPrimary = StudioOnAmber,
  primaryContainer = StudioAmberContainer,
  onPrimaryContainer = StudioAmber,
  secondary = StudioEmerald,
  onSecondary = StudioObsidian,
  secondaryContainer = StudioEmeraldContainer,
  onSecondaryContainer = StudioEmerald,
  tertiary = StudioAlabaster,
  onTertiary = StudioObsidian,
  background = StudioObsidian,
  onBackground = StudioAlabaster,
  surface = StudioGraphite,
  onSurface = StudioAlabaster,
  surfaceVariant = StudioElevated,
  onSurfaceVariant = StudioMist,
  outline = StudioOutline,
  outlineVariant = StudioOutlineSubtle,
  error = StudioCoral,
  onError = StudioObsidian,
  errorContainer = StudioCoralContainer,
  onErrorContainer = StudioCoral,
)

private val StudioShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AdasatiTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = StudioDarkColorScheme,
    typography = StudioTypography,
    shapes = StudioShapes,
    content = content,
  )
}
