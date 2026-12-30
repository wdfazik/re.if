package dev.wdfazik.kasaneru.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import dev.wdfazik.kasaneru.data.TitleEchoVariant
import dev.wdfazik.kasaneru.data.formatChapterTitle
import dev.wdfazik.kasaneru.data.formatJapaneseTitle
import dev.wdfazik.kasaneru.data.hasFracturedTitle
import dev.wdfazik.kasaneru.data.hasKatakana
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion
import dev.wdfazik.kasaneru.ui.theme.LocalTitleEchoColor

private val ConvergenceEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Isolated, zero-recomposition Composable for fractured chapter titles («Отзвук Петли»):
 * - Precomputes the styled [AnnotatedString] ONCE per `(title, colors, variant)` — never re-runs
 *   regex or triggers `MultiParagraph` text relayout per frame!
 * - For [TitleEchoVariant.Header] with `settleOnEnter = true`, runs a silky 720ms one-shot
 *   monotonic convergence exclusively in the GPU layer phase (`Modifier.graphicsLayer`),
 *   reaching true 0-FPS idle afterwards.
 */
@Composable
fun ChapterTitleText(
  title: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
  textAlign: TextAlign? = null,
  maxLines: Int = Int.MAX_VALUE,
  overflow: TextOverflow = TextOverflow.Clip,
  animate: Boolean = true,
  variant: TitleEchoVariant = TitleEchoVariant.Toc,
  settleOnEnter: Boolean = variant == TitleEchoVariant.Header,
) {
  val reducedMotion = LocalReducedMotion.current
  val hasFracture = remember(title) { hasFracturedTitle(title) }
  val seal = LocalTitleEchoColor.current
  val accent = MaterialTheme.colorScheme.primary
  val styled = remember(title, color, seal, accent, variant) {
    formatChapterTitle(
      title = title,
      baseColor = color,
      sealColor = seal,
      accentColor = accent,
      phase = 0f,
      settleProgress = 1f,
      variant = variant,
    )
  }

  val runEntrance = animate && settleOnEnter && hasFracture && !reducedMotion
  val entranceModifier = if (runEntrance) {
    val progress = remember(title) { Animatable(0f) }
    LaunchedEffect(title) {
      progress.snapTo(0f)
      progress.animateTo(1f, tween(durationMillis = 720, easing = ConvergenceEasing))
    }
    Modifier.graphicsLayer {
      val p = progress.value
      alpha = 0.56f + 0.44f * p
      translationY = (1f - p) * 6f
    }
  } else {
    Modifier
  }

  Text(
    text = styled,
    style = style,
    color = color,
    textAlign = textAlign,
    maxLines = maxLines,
    overflow = overflow,
    modifier = modifier.then(entranceModifier),
  )
}

/** Isolated, zero-recomposition Composable for Japanese chapter subtitles with katakana echo. */
@Composable
fun JapaneseTitleText(
  japanese: String,
  style: TextStyle,
  color: Color,
  modifier: Modifier = Modifier,
  letterSpacing: TextUnit = TextUnit.Unspecified,
  textAlign: TextAlign? = null,
  animate: Boolean = true,
  variant: TitleEchoVariant = TitleEchoVariant.Toc,
  settleOnEnter: Boolean = variant == TitleEchoVariant.Header,
) {
  val reducedMotion = LocalReducedMotion.current
  val hasKana = remember(japanese) { hasKatakana(japanese) }
  val seal = LocalTitleEchoColor.current
  val styled = remember(japanese, seal, variant) {
    formatJapaneseTitle(
      japanese = japanese,
      sealColor = seal,
      phase = 0f,
      settleProgress = 1f,
      variant = variant,
    )
  }

  val runEntrance = animate && settleOnEnter && hasKana && !reducedMotion
  val entranceModifier = if (runEntrance) {
    val progress = remember(japanese) { Animatable(0f) }
    LaunchedEffect(japanese) {
      progress.snapTo(0f)
      progress.animateTo(1f, tween(durationMillis = 780, easing = ConvergenceEasing))
    }
    Modifier.graphicsLayer {
      val p = progress.value
      alpha = 0.56f + 0.44f * p
      translationY = (1f - p) * 4f
    }
  } else {
    Modifier
  }

  Text(
    text = styled,
    style = style,
    color = color,
    letterSpacing = letterSpacing,
    textAlign = textAlign,
    modifier = modifier.then(entranceModifier),
  )
}
