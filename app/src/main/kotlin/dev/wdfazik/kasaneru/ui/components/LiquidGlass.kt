package dev.wdfazik.kasaneru.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Material Design 3 Expressive floating container (opaque tonal surface).
 *
 * Uses a solid `surfaceContainerHigh` fill (no glass translucency or sheen gradients),
 * M3 Level-2 soft elevation shadow, and a subtle `outlineVariant` hairline so floating
 * islands stay crisp and legible over any scrolling content across Night, OLED, Paper,
 * Sepia, and System Dynamic themes.
 */
@Composable
fun LiquidGlassIsland(
  modifier: Modifier = Modifier,
  shape: Shape = CircleShape,
  elevation: Dp = 3.dp,
  @Suppress("UNUSED_PARAMETER") tintAlpha: Float? = null,
  containerColor: Color = Color.Unspecified,
  contentAlignment: Alignment = Alignment.Center,
  content: @Composable BoxScope.() -> Unit,
) {
  val colorScheme = MaterialTheme.colorScheme
  val surfaceColor = colorScheme.surface
  val isDark = remember(surfaceColor) { surfaceColor.luminance() < 0.5f }
  val resolvedContainerColor = if (containerColor != Color.Unspecified) {
    containerColor
  } else if (isDark) {
    colorScheme.surfaceContainerHigh
  } else {
    colorScheme.surfaceContainerLowest
  }
  val outlineVariant = colorScheme.outlineVariant
  val border = remember(outlineVariant, isDark) {
    BorderStroke(
      width = 1.dp,
      color = outlineVariant.copy(alpha = if (isDark) 0.72f else 0.78f),
    )
  }
  val clampedElevation = elevation.coerceAtMost(4.dp)

  Surface(
    modifier = modifier,
    shape = shape,
    color = resolvedContainerColor,
    contentColor = colorScheme.onSurface,
    shadowElevation = clampedElevation,
    border = border,
  ) {
    Box(
      contentAlignment = contentAlignment,
      content = content,
    )
  }
}
