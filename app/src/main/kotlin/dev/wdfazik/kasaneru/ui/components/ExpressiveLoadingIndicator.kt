package dev.wdfazik.kasaneru.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion

/**
 * Native Material 3 Expressive Loading Indicator (material3 1.5.0).
 *
 * Delegates directly to official [LoadingIndicator] / [ContainedLoadingIndicator].
 * When [LocalReducedMotion] is active (`ANIMATOR_DURATION_SCALE == 0f`), renders a calm,
 * static indicator (no strobing `tween` loop) with indeterminate progress semantics.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingIndicator(
  modifier: Modifier = Modifier,
  contained: Boolean = false,
  size: Dp = 48.dp,
  indicatorColor: Color = if (contained) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    MaterialTheme.colorScheme.primary
  },
  containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
) {
  if (LocalReducedMotion.current) {
    val staticMod = modifier
      .size(size)
      .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
    if (contained) {
      ContainedLoadingIndicator(
        progress = { 0.5f },
        modifier = staticMod,
        containerColor = containerColor,
        indicatorColor = indicatorColor,
      )
    } else {
      LoadingIndicator(
        progress = { 0.5f },
        modifier = staticMod,
        color = indicatorColor,
      )
    }
    return
  }

  if (contained) {
    ContainedLoadingIndicator(
      modifier = modifier.size(size),
      containerColor = containerColor,
      indicatorColor = indicatorColor,
    )
  } else {
    LoadingIndicator(
      modifier = modifier.size(size),
      color = indicatorColor,
    )
  }
}
