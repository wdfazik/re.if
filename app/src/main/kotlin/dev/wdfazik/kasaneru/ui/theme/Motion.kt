package dev.wdfazik.kasaneru.ui.theme

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Observes system animator duration scale so reduced-motion accessibility updates live.
 * Prefer reading [LocalReducedMotion.current] inside [KasaneruTheme] instead of calling this directly.
 */
@Composable
fun rememberReducedMotion(): Boolean {
  val context = LocalContext.current
  fun readReducedMotion(): Boolean = runCatching {
    Settings.Global.getFloat(
      context.contentResolver,
      Settings.Global.ANIMATOR_DURATION_SCALE,
      1f,
    ) == 0f
  }.getOrDefault(false)

  var reduced by remember(context) { mutableStateOf(readReducedMotion()) }

  DisposableEffect(context) {
    val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
    val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        reduced = readReducedMotion()
      }
    }
    if (uri != null) {
      runCatching {
        context.contentResolver.registerContentObserver(uri, false, observer)
      }
    }
    reduced = readReducedMotion()
    onDispose {
      runCatching { context.contentResolver.unregisterContentObserver(observer) }
    }
  }

  return reduced
}

/**
 * Centralized Material 3 Expressive motion physics & transition tokens backed directly by
 * native `MaterialTheme.motionScheme` (material3 1.5.0).
 *
 * - Spatial springs (`*Spatial`): animate position, size, rotation, and corner radius.
 * - Effects springs (`*Effects`): animate color and opacity (damping = 1.0, never overshoot).
 * - Legacy transition tokens: strictly for full-screen navigation transitions per M3 Transitions guidance.
 */
object KasaneruMotion {
  private val standardScheme = MotionScheme.standard()

  // M3 Transitions legacy easing & duration tokens (used for full-screen NavDisplay transitions)
  val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
  val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
  val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

  const val DurationShort2 = 100
  const val DurationShort3 = 150
  const val DurationShort4 = 200
  const val DurationMedium2 = 300
  const val DurationMedium4 = 400

  @Composable
  fun <T> defaultSpatial(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reducedMotion) { if (reducedMotion) snap() else scheme.defaultSpatialSpec() }
  }

  @Composable
  fun <T> fastSpatial(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reducedMotion) { if (reducedMotion) snap() else scheme.fastSpatialSpec() }
  }

  @Composable
  fun <T> slowSpatial(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reducedMotion) { if (reducedMotion) snap() else scheme.slowSpatialSpec() }
  }

  @Composable
  fun <T> defaultEffects(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reducedMotion) { if (reducedMotion) snap() else scheme.defaultEffectsSpec() }
  }

  @Composable
  fun <T> fastEffects(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reducedMotion) { if (reducedMotion) snap() else scheme.fastEffectsSpec() }
  }

  @Composable
  fun <T> slowEffects(reducedMotion: Boolean = false): FiniteAnimationSpec<T> {
    val scheme = MaterialTheme.motionScheme
    return remember(scheme, reducedMotion) { if (reducedMotion) snap() else scheme.slowEffectsSpec() }
  }

  /**
   * Native Standard-scheme spatial springs for Level-3 per-element overrides
   * where expressive bounce would impair readability or clip lateral bounds.
   */
  fun <T> standardDefaultSpatial(): FiniteAnimationSpec<T> =
    standardScheme.defaultSpatialSpec()

  fun <T> standardFastSpatial(): FiniteAnimationSpec<T> =
    standardScheme.fastSpatialSpec()

  fun <T> standardFastEffects(): FiniteAnimationSpec<T> =
    standardScheme.fastEffectsSpec()

  val smoothProgressSpringSpec: FiniteAnimationSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow,
    visibilityThreshold = 0.0002f,
  )

  /**
   * Critically-damped smooth progress tracking spring (no bounce).
   */
  fun smoothProgressSpring(): FiniteAnimationSpec<Float> = smoothProgressSpringSpec
}

/**
 * M3 Expressive press shape-morph helper.
 * Morphs corner radius toward a sharper pressed radius using `fastSpatialSpec()` and springs back on release.
 * Automatically disables shape morphing when system reduced motion is enabled.
 */
@Composable
fun rememberExpressivePressShape(
  interactionSource: InteractionSource,
  restingRadius: Dp,
  pressedRadius: Dp = 8.dp,
  reducedMotion: Boolean = LocalReducedMotion.current,
): Shape {
  if (reducedMotion) return remember(restingRadius) { RoundedCornerShape(restingRadius.coerceAtLeast(0.dp)) }
  val isPressed by interactionSource.collectIsPressedAsState()
  val target = if (isPressed) pressedRadius else restingRadius
  val radius by animateDpAsState(
    targetValue = target,
    animationSpec = KasaneruMotion.fastSpatial(false),
    label = "expressivePressCorner",
  )
  return RoundedCornerShape(radius.coerceAtLeast(0.dp))
}

@Composable
fun rememberExpressiveSelectableShape(
  selected: Boolean,
  interactionSource: InteractionSource,
  unselectedRadius: Dp = 24.dp,
  selectedRadius: Dp = 10.dp,
  pressedRadius: Dp = 6.dp,
  reducedMotion: Boolean = LocalReducedMotion.current,
): Shape {
  val resting = if (selected) selectedRadius else unselectedRadius
  if (reducedMotion) return remember(resting) { RoundedCornerShape(resting.coerceAtLeast(0.dp)) }
  val isPressed by interactionSource.collectIsPressedAsState()
  val target = if (isPressed) pressedRadius else resting
  val radius by animateDpAsState(
    targetValue = target,
    animationSpec = KasaneruMotion.fastSpatial(false),
    label = "expressiveSelectCorner",
  )
  return RoundedCornerShape(radius.coerceAtLeast(0.dp))
}

@Composable
fun rememberPressProgress(
  interactionSource: InteractionSource,
  reducedMotion: Boolean = LocalReducedMotion.current,
): State<Dp> {
  if (reducedMotion) return remember { mutableStateOf(0.dp) }
  val isPressed by interactionSource.collectIsPressedAsState()
  return animateDpAsState(
    targetValue = if (isPressed) 3.dp else 0.dp,
    animationSpec = KasaneruMotion.fastSpatial(false),
    label = "expressivePressOffset",
  )
}
