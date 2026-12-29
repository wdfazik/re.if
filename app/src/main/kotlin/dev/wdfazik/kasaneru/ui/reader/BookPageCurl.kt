package dev.wdfazik.kasaneru.ui.reader

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/** Realistic light novel / trade paperback page proportion (width / height ≈ 1 : 1.47). */
internal const val BOOK_PAGE_ASPECT_RATIO = 0.68f

private val PageTurnEasing = CubicBezierEasing(0.22f, 0.78f, 0.24f, 1.0f)

internal enum class CurlDirection {
  NONE,
  FORWARD,
  BACKWARD,
}

internal class BookCurlController {
  private val _commands = MutableSharedFlow<Int>(extraBufferCapacity = 4)
  val commands: SharedFlow<Int> = _commands

  fun turnNext() {
    _commands.tryEmit(1)
  }

  fun turnPrev() {
    _commands.tryEmit(-1)
  }
}

@Immutable
internal data class CurlGeometry(
  val frontPolygon: List<Offset>,
  val underPolygon: List<Offset>,
  val backPolygon: List<Offset>,
  val normal: Offset,
  val foldMid: Offset,
  val flapDepth: Float,
  val backOrigin: Offset,
  val backRotationDeg: Float,
  val edgeFade: Float,
)

/**
 * Clips a convex polygon [poly] against the half-plane `x * nx + y * ny <= c`
 * (when [keepLessOrEqual] is true) or `x * nx + y * ny >= c` (when false)
 * using exact Sutherland–Hodgman clipping.
 */
internal fun clipPolygonHalfPlane(
  poly: List<Offset>,
  nx: Float,
  ny: Float,
  c: Float,
  keepLessOrEqual: Boolean,
): List<Offset> {
  if (poly.isEmpty()) return emptyList()
  val out = ArrayList<Offset>(poly.size + 2)
  val eps = 1e-4f

  fun signedDist(p: Offset): Float = p.x * nx + p.y * ny - c
  fun isInside(d: Float): Boolean = if (keepLessOrEqual) d <= eps else d >= -eps

  var prev = poly.last()
  var prevDist = signedDist(prev)
  var prevIn = isInside(prevDist)

  for (curr in poly) {
    val currDist = signedDist(curr)
    val currIn = isInside(currDist)
    if (currIn != prevIn) {
      val denom = prevDist - currDist
      if (abs(denom) > 1e-6f) {
        val t = (prevDist / denom).coerceIn(0f, 1f)
        out.add(
          Offset(
            x = prev.x + (curr.x - prev.x) * t,
            y = prev.y + (curr.y - prev.y) * t,
          ),
        )
      }
    }
    if (currIn) {
      out.add(curr)
    }
    prev = curr
    prevDist = currDist
    prevIn = currIn
  }
  return out
}

/**
 * Reflects every vertex of [poly] across the line `x * nx + y * ny = c`,
 * where `(nx, ny)` is a unit normal.
 */
internal fun reflectPolygonAcrossLine(
  poly: List<Offset>,
  nx: Float,
  ny: Float,
  c: Float,
): List<Offset> = poly.map { p ->
  val d = p.x * nx + p.y * ny - c
  Offset(
    x = p.x - 2f * d * nx,
    y = p.y - 2f * d * ny,
  )
}

/**
 * Computes exact fold-line geometry, clipped polygons, and a pure rotation+translation
 * transform (`det = +1`) for the reverse side of a curling book page.
 *
 * @param width Page width in px (> 0)
 * @param height Page height in px (> 0)
 * @param progress Normalized turn progress: 0 = flat front, 1 = completely turned to under page
 * @param rawTiltRad Signed corner-lift angle in radians (positive = bottom-right corner curl,
 *   negative = top-right corner curl, 0 = vertical cylindrical turn)
 */
internal fun computeCurlGeometry(
  width: Float,
  height: Float,
  progress: Float,
  rawTiltRad: Float,
): CurlGeometry {
  val p = progress.coerceIn(0f, 1f)
  val clampedTilt = rawTiltRad.coerceIn(-0.42f, 0.42f)
  // Taper tilt smoothly to 0 as the page reaches the left spine (p -> 1) so the sheet never tears from binding
  val effectiveTilt = clampedTilt * (1f - p).coerceIn(0f, 1f).pow(1.35f)
  val nx = cos(effectiveTilt)
  val ny = sin(effectiveTilt)

  val dMax = width * nx + max(0f, height * ny)
  val dMin = min(0f, height * ny)
  val c = dMax * (1f - p) + dMin * p

  val rect = listOf(
    Offset(0f, 0f),
    Offset(width, 0f),
    Offset(width, height),
    Offset(0f, height),
  )

  val frontPoly = clipPolygonHalfPlane(rect, nx, ny, c, keepLessOrEqual = true)
  val underPoly = clipPolygonHalfPlane(rect, nx, ny, c, keepLessOrEqual = false)
  val reflectedBack = reflectPolygonAcrossLine(underPoly, nx, ny, c)
  // Clip the curled back flap cleanly at the left book spine (x >= 0), while allowing subtle top/bottom curl lift
  val backPoly = clipPolygonHalfPlane(reflectedBack, nx = -1f, ny = 0f, c = 0f, keepLessOrEqual = true)

  // Compute midpoint of the fold segment intersecting the page rectangle
  val foldPoints = frontPoly.filter { pt -> abs(pt.x * nx + pt.y * ny - c) < 0.75f }
  val foldMid = if (foldPoints.size >= 2) {
    Offset(
      x = (foldPoints.first().x + foldPoints.last().x) * 0.5f,
      y = (foldPoints.first().y + foldPoints.last().y) * 0.5f,
    )
  } else {
    Offset(x = (c * nx).coerceIn(0f, width), y = height * 0.5f)
  }

  // Exact rigid transform M = R_L o R_x (pure rotation by 2*effectiveTilt + translation, determinant = +1)
  val d0 = width * nx - c
  val backOrigin = Offset(
    x = width - 2f * d0 * nx,
    y = -2f * d0 * ny,
  )
  val backRotationDeg = Math.toDegrees(2.0 * effectiveTilt).toFloat()
  val edgeFade = sin(PI * p).toFloat().coerceIn(0f, 1f)
  val flapDepth = (dMax - c).coerceAtLeast(1f)

  return CurlGeometry(
    frontPolygon = frontPoly,
    underPolygon = underPoly,
    backPolygon = backPoly,
    normal = Offset(nx, ny),
    foldMid = foldMid,
    flapDepth = flapDepth,
    backOrigin = backOrigin,
    backRotationDeg = backRotationDeg,
    edgeFade = edgeFade,
  )
}

private fun List<Offset>.toPath(): Path {
  val path = Path()
  if (size >= 3) {
    path.moveTo(this[0].x, this[0].y)
    for (i in 1 until size) {
      path.lineTo(this[i].x, this[i].y)
    }
    path.close()
  }
  return path
}

/**
 * Physical book stage with realistic ~1:1.47 page aspect ratio, stacked page edges,
 * spine gutter curvature, interactive finger-following page curl with real reverse-side text,
 * and multi-layered dynamic shadows.
 */
@Composable
internal fun BookCurlStage(
  currentPageIndex: Int,
  totalPages: Int,
  hasNextChapter: Boolean,
  hasPrevChapter: Boolean,
  reducedMotion: Boolean,
  controller: BookCurlController,
  onPageSizeMeasured: (IntSize) -> Unit,
  onCommitPage: (Int) -> Unit,
  onTurnPastLastPage: () -> Unit,
  onTurnBeforeFirstPage: () -> Unit,
  renderPage: @Composable (pageIndex: Int, isReverseSide: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val viewConfig = LocalViewConfiguration.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  val colorScheme = MaterialTheme.colorScheme
  val isDark = remember(colorScheme.surface) { colorScheme.surface.luminance() < 0.5f }
  val deskColor = remember(colorScheme, isDark) {
    if (isDark) colorScheme.surfaceContainerLowest else colorScheme.surfaceDim
  }
  val pagePaperColor = remember(colorScheme, isDark) {
    if (isDark) colorScheme.surfaceContainerLow else colorScheme.surfaceBright
  }
  val backPaperTint = remember(colorScheme, isDark) {
    if (isDark) colorScheme.surfaceContainer else colorScheme.surfaceContainerHigh
  }
  val stackEdgeColor = remember(colorScheme, isDark) {
    if (isDark) colorScheme.surfaceContainerHigh else colorScheme.surfaceContainer
  }
  val outlineColor = colorScheme.outlineVariant

  val latestCurrentPage by rememberUpdatedState(currentPageIndex)
  val latestTotalPages by rememberUpdatedState(totalPages)
  val latestHasNextChapter by rememberUpdatedState(hasNextChapter)
  val latestHasPrevChapter by rememberUpdatedState(hasPrevChapter)
  val latestReducedMotion by rememberUpdatedState(reducedMotion)
  val latestOnCommitPage by rememberUpdatedState(onCommitPage)
  val latestOnTurnPastLast by rememberUpdatedState(onTurnPastLastPage)
  val latestOnTurnBeforeFirst by rememberUpdatedState(onTurnBeforeFirstPage)

  var curlDirection by remember { mutableStateOf(CurlDirection.NONE) }
  val curlProgress = remember { Animatable(0f) }
  var rawTiltRad by remember { mutableFloatStateOf(0.24f) }
  var activeAnimJob by remember { mutableStateOf<Job?>(null) }

  val frontLayer = rememberGraphicsLayer()
  val underLayer = rememberGraphicsLayer()
  val backLayer = rememberGraphicsLayer()

  // Pick which page index is printed on the reverse side of a turning sheet so all 3 visible faces are distinct
  fun backPageIndexFor(frontIdx: Int): Int {
    val total = latestTotalPages
    if (total <= 1) return 0
    return when {
      frontIdx > 0 -> frontIdx - 1
      total >= 3 -> 2
      else -> 0
    }
  }

  fun startAnimatedTurn(delta: Int, startTiltRad: Float = 0.24f) {
    val cur = latestCurrentPage
    val total = latestTotalPages
    if (total <= 0) return

    if (delta > 0 && cur >= total - 1) {
      if (latestHasNextChapter) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnTurnPastLast()
      }
      return
    }
    if (delta < 0 && cur <= 0) {
      if (latestHasPrevChapter) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnTurnBeforeFirst()
      }
      return
    }

    val targetPage = (cur + delta).coerceIn(0, total - 1)
    if (targetPage == cur) return

    if (latestReducedMotion) {
      activeAnimJob?.cancel()
      curlDirection = CurlDirection.NONE
      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      latestOnCommitPage(targetPage)
      return
    }

    activeAnimJob?.cancel()
    activeAnimJob = scope.launch {
      try {
        rawTiltRad = startTiltRad
        if (delta > 0) {
          curlDirection = CurlDirection.FORWARD
          curlProgress.snapTo(0.01f)
          curlProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 390, easing = PageTurnEasing),
          )
        } else {
          curlDirection = CurlDirection.BACKWARD
          curlProgress.snapTo(0.99f)
          curlProgress.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 390, easing = PageTurnEasing),
          )
        }
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        latestOnCommitPage(targetPage)
      } finally {
        curlDirection = CurlDirection.NONE
        curlProgress.snapTo(0f)
      }
    }
  }

  LaunchedEffect(controller) {
    controller.commands.collect { delta ->
      startAnimatedTurn(delta, startTiltRad = if (delta > 0) 0.25f else 0.20f)
    }
  }

  // Cancel any in-flight curl cleanly if totalPages changes (e.g., font size changed mid-turn)
  LaunchedEffect(totalPages) {
    activeAnimJob?.cancel()
    curlDirection = CurlDirection.NONE
    curlProgress.snapTo(0f)
  }

  BoxWithConstraints(
    modifier = modifier
      .fillMaxSize()
      .background(deskColor),
    contentAlignment = Alignment.Center,
  ) {
    val stageMarginH = 16.dp
    val stageMarginV = 10.dp
    val availW = (maxWidth - stageMarginH * 2).coerceAtMost(520.dp).coerceAtLeast(180.dp)
    val availH = (maxHeight - stageMarginV * 2).coerceAtLeast(240.dp)

    val widthFromHeight = availH * BOOK_PAGE_ASPECT_RATIO
    val pageWidthDp: Dp = minOf(availW, widthFromHeight).coerceAtLeast(180.dp)
    val pageHeightDp: Dp = (pageWidthDp / BOOK_PAGE_ASPECT_RATIO).coerceAtLeast(240.dp)

    val pageWidthPx = with(density) { pageWidthDp.toPx().roundToInt().coerceAtLeast(1) }
    val pageHeightPx = with(density) { pageHeightDp.toPx().roundToInt().coerceAtLeast(1) }

    LaunchedEffect(pageWidthPx, pageHeightPx) {
      onPageSizeMeasured(IntSize(pageWidthPx, pageHeightPx))
    }

    val remainingRatio = if (totalPages > 1) {
      1f - (currentPageIndex.toFloat() / (totalPages - 1).toFloat()).coerceIn(0f, 1f)
    } else 0f
    val stackThicknessDp = (2.dp + 4.dp * remainingRatio)

    // Physical book wrapper (slightly larger than page to hold stacked page edges & ambient drop shadow)
    Box(
      modifier = Modifier.size(
        width = pageWidthDp + stackThicknessDp + 4.dp,
        height = pageHeightDp + 6.dp,
      ),
      contentAlignment = Alignment.TopStart,
    ) {
      // Backdrop physical book drop shadow + stacked paper edge thickness (right & bottom)
      Canvas(modifier = Modifier.fillMaxSize()) {
        val w = pageWidthDp.toPx()
        val h = pageHeightDp.toPx()
        val cornerPx = 4.dp.toPx()
        val stackPx = stackThicknessDp.toPx()

        // Ambient soft drop shadow beneath the whole book
        val shadowBaseAlpha = if (isDark) 0.42f else 0.16f
        for (i in 3 downTo 1) {
          val spread = (i * 4.5f).dp.toPx()
          val offsetY = (i * 2.2f).dp.toPx()
          val offsetX = (i * 1.1f).dp.toPx()
          drawRoundRect(
            color = Color.Black.copy(alpha = shadowBaseAlpha / (i + 0.6f)),
            topLeft = Offset(offsetX - spread * 0.25f, offsetY),
            size = Size(w + stackPx + spread * 0.65f, h + 3.dp.toPx() + spread * 0.45f),
            cornerRadius = CornerRadius(cornerPx + spread * 0.3f),
          )
        }

        // Stacked paper sheets along the right fore-edge and bottom edge
        val sheets = if (remainingRatio > 0.55f) 3 else if (remainingRatio > 0.15f) 2 else 1
        for (s in sheets downTo 1) {
          val step = (stackPx / sheets) * s
          val bottomStep = (2.8.dp.toPx() / sheets) * s
          val sheetColor = if (s % 2 == 0) stackEdgeColor else pagePaperColor
          drawRoundRect(
            color = sheetColor,
            topLeft = Offset(2.dp.toPx(), bottomStep),
            size = Size(w - 2.dp.toPx() + step, h),
            cornerRadius = CornerRadius(cornerPx),
          )
          drawRoundRect(
            color = outlineColor.copy(alpha = if (isDark) 0.48f else 0.65f),
            topLeft = Offset(2.dp.toPx(), bottomStep),
            size = Size(w - 2.dp.toPx() + step, h),
            cornerRadius = CornerRadius(cornerPx),
            style = Stroke(width = 0.75.dp.toPx()),
          )
        }
      }

      val isCurling = curlDirection != CurlDirection.NONE
      val frontIdx: Int
      val underIdx: Int
      val backIdx: Int
      when (curlDirection) {
        CurlDirection.FORWARD -> {
          frontIdx = currentPageIndex
          underIdx = (currentPageIndex + 1).coerceAtMost((totalPages - 1).coerceAtLeast(0))
          backIdx = backPageIndexFor(frontIdx)
        }
        CurlDirection.BACKWARD -> {
          frontIdx = (currentPageIndex - 1).coerceAtLeast(0)
          underIdx = currentPageIndex
          backIdx = backPageIndexFor(frontIdx)
        }
        CurlDirection.NONE -> {
          frontIdx = currentPageIndex
          underIdx = (currentPageIndex + 1).coerceAtMost((totalPages - 1).coerceAtLeast(0))
          backIdx = backPageIndexFor(currentPageIndex)
        }
      }

      val pageCornerShape = remember {
        RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 5.dp, bottomEnd = 5.dp)
      }

      // Main page container (exact real-book aspect ratio)
      Box(
        modifier = Modifier
          .size(width = pageWidthDp, height = pageHeightDp)
          .pointerInput(pageWidthPx, pageHeightPx) {
            val touchSlop = viewConfig.touchSlop
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              val downPos = down.position
              val downTime = down.uptimeMillis
              var dragMode = CurlDirection.NONE
              var totalDx = 0f
              var totalDy = 0f
              var lockedHorizontal = false
              var cancelledAsVertical = false
              val velocityTracker = VelocityTracker()
              velocityTracker.addPosition(down.uptimeMillis, down.position)

              while (true) {
                val event = awaitPointerEvent(PointerEventPass.Main)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  // Pointer lifted
                  if (lockedHorizontal && dragMode != CurlDirection.NONE) {
                    val velocityX = velocityTracker.calculateVelocity().x
                    val p = curlProgress.value
                    val commit = when (dragMode) {
                      CurlDirection.FORWARD -> p > 0.24f || velocityX < -650f
                      CurlDirection.BACKWARD -> p < 0.76f || velocityX > 650f
                      CurlDirection.NONE -> false
                    }
                    val capturedMode = dragMode
                    activeAnimJob?.cancel()
                    activeAnimJob = scope.launch {
                      try {
                        val cur = latestCurrentPage
                        val total = latestTotalPages
                        if (commit) {
                          val target = if (capturedMode == CurlDirection.FORWARD) 1f else 0f
                          val remaining = abs(target - curlProgress.value).coerceIn(0.05f, 1f)
                          val dur = (340 * remaining).roundToInt().coerceIn(130, 360)
                          curlProgress.animateTo(target, tween(dur, easing = PageTurnEasing))
                          val nextIdx = if (capturedMode == CurlDirection.FORWARD) {
                            (cur + 1).coerceAtMost((total - 1).coerceAtLeast(0))
                          } else {
                            (cur - 1).coerceAtLeast(0)
                          }
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          latestOnCommitPage(nextIdx)
                        } else {
                          val rest = if (capturedMode == CurlDirection.FORWARD) 0f else 1f
                          val remaining = abs(rest - curlProgress.value).coerceIn(0.05f, 1f)
                          val dur = (260 * remaining).roundToInt().coerceIn(110, 280)
                          curlProgress.animateTo(rest, tween(dur, easing = PageTurnEasing))
                        }
                      } catch (_: CancellationException) {
                        // Interrupted by another gesture
                      } finally {
                        curlDirection = CurlDirection.NONE
                        curlProgress.snapTo(0f)
                      }
                    }
                  } else if (
                    !lockedHorizontal &&
                    !cancelledAsVertical &&
                    !change.isConsumed &&
                    abs(totalDx) < touchSlop &&
                    abs(totalDy) < touchSlop &&
                    (change.uptimeMillis - downTime) < viewConfig.longPressTimeoutMillis
                  ) {
                    // Quick tap on left/right edge zone turns the page smoothly
                    val ratioX = downPos.x / pageWidthPx.toFloat().coerceAtLeast(1f)
                    val tapTilt = (((downPos.y / pageHeightPx.toFloat()) - 0.5f) * 0.45f).coerceIn(-0.28f, 0.28f)
                    when {
                      ratioX >= 0.70f -> startAnimatedTurn(+1, startTiltRad = if (abs(tapTilt) < 0.08f) 0.22f else tapTilt)
                      ratioX <= 0.30f -> startAnimatedTurn(-1, startTiltRad = if (abs(tapTilt) < 0.08f) 0.18f else tapTilt)
                    }
                  }
                  break
                }

                val delta = change.positionChange()
                if (delta != Offset.Zero) {
                  totalDx += delta.x
                  totalDy += delta.y
                  velocityTracker.addPosition(change.uptimeMillis, change.position)

                  if (!lockedHorizontal && !cancelledAsVertical) {
                    if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy) * 1.15f) {
                      val cur = latestCurrentPage
                      val total = latestTotalPages
                      val dragSpanInit = (pageWidthPx * 0.86f).coerceAtLeast(1f)
                      if (totalDx < 0f) {
                        if (cur < total - 1) {
                          activeAnimJob?.cancel()
                          lockedHorizontal = true
                          dragMode = CurlDirection.FORWARD
                          rawTiltRad = (((downPos.y / pageHeightPx.toFloat()) - 0.5f) * 0.56f).coerceIn(-0.34f, 0.34f)
                          val initP = (-totalDx / dragSpanInit).coerceIn(0.005f, 0.995f)
                          scope.launch(start = CoroutineStart.UNDISPATCHED) { curlProgress.snapTo(initP) }
                          curlDirection = CurlDirection.FORWARD
                        } else if (latestHasNextChapter && abs(totalDx) > pageWidthPx * 0.28f) {
                          cancelledAsVertical = true
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          latestOnTurnPastLast()
                        }
                      } else if (totalDx > 0f) {
                        if (cur > 0) {
                          activeAnimJob?.cancel()
                          lockedHorizontal = true
                          dragMode = CurlDirection.BACKWARD
                          rawTiltRad = (((downPos.y / pageHeightPx.toFloat()) - 0.5f) * 0.50f).coerceIn(-0.32f, 0.32f)
                          val initP = (1f - totalDx / dragSpanInit).coerceIn(0.005f, 0.995f)
                          scope.launch(start = CoroutineStart.UNDISPATCHED) { curlProgress.snapTo(initP) }
                          curlDirection = CurlDirection.BACKWARD
                        } else if (latestHasPrevChapter && abs(totalDx) > pageWidthPx * 0.28f) {
                          cancelledAsVertical = true
                          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                          latestOnTurnBeforeFirst()
                        }
                      }
                    } else if (abs(totalDy) > touchSlop * 1.5f && abs(totalDy) > abs(totalDx)) {
                      cancelledAsVertical = true
                    }
                  }

                  if (lockedHorizontal && dragMode != CurlDirection.NONE) {
                    change.consume()
                    val dragSpan = (pageWidthPx * 0.86f).coerceAtLeast(1f)
                    val targetProgress = when (dragMode) {
                      CurlDirection.FORWARD -> (-totalDx / dragSpan).coerceIn(0.005f, 0.995f)
                      CurlDirection.BACKWARD -> (1f - totalDx / dragSpan).coerceIn(0.005f, 0.995f)
                      CurlDirection.NONE -> 0f
                    }
                    // Tilt smoothly tracks vertical finger position for authentic corner-grab control
                    val fingerTilt = (((change.position.y / pageHeightPx.toFloat()) - 0.5f) * 0.62f)
                      .coerceIn(-0.36f, 0.36f)
                    rawTiltRad = rawTiltRad * 0.72f + fingerTilt * 0.28f
                    scope.launch(start = CoroutineStart.UNDISPATCHED) { curlProgress.snapTo(targetProgress) }
                  }
                }
              }
            }
          },
      ) {
        if (totalPages > 0) {
          // Offscreen record slots for underPage & backPage (recorded only during active curl or kept warm for zero-jank first frame)
          if (isCurling) {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(pageCornerShape)
                .drawWithContent {
                  underLayer.record {
                    this@drawWithContent.drawContent()
                  }
                },
            ) {
              BookSheetChrome(
                paperColor = pagePaperColor,
                outlineColor = outlineColor,
                isDark = isDark,
                isReverseSide = false,
              ) {
                renderPage(underIdx, false)
              }
            }

            Box(
              modifier = Modifier
                .fillMaxSize()
                .clip(pageCornerShape)
                .drawWithContent {
                  backLayer.record {
                    this@drawWithContent.drawContent()
                  }
                },
            ) {
              BookSheetChrome(
                paperColor = pagePaperColor,
                outlineColor = outlineColor,
                isDark = isDark,
                isReverseSide = true,
              ) {
                renderPage(backIdx, true)
              }
            }
          }

          // Primary page slot: draws directly when idle (preserving all native Compose taps/long-presses!),
          // and records into frontLayer during an active curl so BookCurlCanvas composites all 3 layers.
          Box(
            modifier = Modifier
              .fillMaxSize()
              .clip(pageCornerShape)
              .drawWithContent {
                if (isCurling) {
                  frontLayer.record {
                    this@drawWithContent.drawContent()
                  }
                } else {
                  drawContent()
                }
              },
          ) {
            BookSheetChrome(
              paperColor = pagePaperColor,
              outlineColor = outlineColor,
              isDark = isDark,
              isReverseSide = false,
            ) {
              renderPage(frontIdx, false)
            }
          }

          // 3D Page-Curl Compositor Canvas (active only while turning!)
          if (isCurling) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val geom = computeCurlGeometry(
                width = size.width,
                height = size.height,
                progress = curlProgress.value,
                rawTiltRad = rawTiltRad,
              )
              drawCurledPage(
                geom = geom,
                frontLayer = frontLayer,
                underLayer = underLayer,
                backLayer = backLayer,
                pagePaperColor = pagePaperColor,
                backPaperTint = backPaperTint,
                outlineColor = outlineColor,
                isDark = isDark,
              )
            }
          }
        }
      }
    }
  }
}

/**
 * Wraps each book page's content with the paper surface color, subtle left spine-gutter curvature shadow,
 * and delicate paper border.
 */
@Composable
private fun BookSheetChrome(
  paperColor: Color,
  outlineColor: Color,
  isDark: Boolean,
  isReverseSide: Boolean,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(paperColor),
  ) {
    content()

    // Spine gutter curvature shadow (on the left for front pages, on the right for reverse pages!)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val gutterWidth = 22.dp.toPx()
      val gutterPeakAlpha = if (isDark) 0.30f else 0.14f
      if (!isReverseSide) {
        drawRect(
          brush = Brush.horizontalGradient(
            colorStops = arrayOf(
              0.0f to Color.Black.copy(alpha = gutterPeakAlpha),
              0.32f to Color.Black.copy(alpha = gutterPeakAlpha * 0.42f),
              1.0f to Color.Transparent,
            ),
            startX = 0f,
            endX = gutterWidth,
          ),
          size = Size(gutterWidth, size.height),
        )
        // Subtle inner binding crease highlight
        drawLine(
          color = Color.White.copy(alpha = if (isDark) 0.05f else 0.35f),
          start = Offset(2.dp.toPx(), 0f),
          end = Offset(2.dp.toPx(), size.height),
          strokeWidth = 1.dp.toPx(),
        )
      } else {
        drawRect(
          brush = Brush.horizontalGradient(
            colorStops = arrayOf(
              0.0f to Color.Transparent,
              0.68f to Color.Black.copy(alpha = gutterPeakAlpha * 0.42f),
              1.0f to Color.Black.copy(alpha = gutterPeakAlpha),
            ),
            startX = size.width - gutterWidth,
            endX = size.width,
          ),
          topLeft = Offset(size.width - gutterWidth, 0f),
          size = Size(gutterWidth, size.height),
        )
      }

      // Crisp paper perimeter border
      drawRect(
        color = outlineColor.copy(alpha = if (isDark) 0.45f else 0.62f),
        style = Stroke(width = 1.dp.toPx()),
      )
    }
  }
}

private fun DrawScope.drawCurledPage(
  geom: CurlGeometry,
  frontLayer: GraphicsLayer,
  underLayer: GraphicsLayer,
  backLayer: GraphicsLayer,
  pagePaperColor: Color,
  backPaperTint: Color,
  outlineColor: Color,
  isDark: Boolean,
) {
  val underPath = geom.underPolygon.toPath()
  val frontPath = geom.frontPolygon.toPath()
  val backPath = geom.backPolygon.toPath()
  val fade = geom.edgeFade
  val nx = geom.normal.x
  val ny = geom.normal.y

  // 1. Underneath page (revealed on the peeled side) + directional cast shadow from the curling sheet
  if (geom.underPolygon.size >= 3) {
    clipPath(underPath) {
      drawLayer(underLayer)

      if (fade > 0.005f) {
        val shadowLen = size.width * (0.07f + 0.16f * fade)
        val underShadowPeak = (if (isDark) 0.56f else 0.36f) * fade
        val start = geom.foldMid
        val end = Offset(start.x + nx * shadowLen, start.y + ny * shadowLen)
        drawRect(
          brush = Brush.linearGradient(
            colorStops = arrayOf(
              0.0f to Color.Black.copy(alpha = underShadowPeak),
              0.28f to Color.Black.copy(alpha = underShadowPeak * 0.48f),
              0.68f to Color.Black.copy(alpha = underShadowPeak * 0.14f),
              1.0f to Color.Transparent,
            ),
            start = start,
            end = end,
          ),
        )
      }
    }
  }

  // 2. Remaining flat front page + floating penumbra drop shadow cast by the curled-over flap
  if (geom.frontPolygon.size >= 3) {
    clipPath(frontPath) {
      drawLayer(frontLayer)

      if (geom.backPolygon.size >= 3 && fade > 0.005f) {
        val dropBase = (if (isDark) 0.30f else 0.17f) * fade
        val passes = arrayOf(
          24.dp.toPx() to dropBase * 0.20f,
          14.dp.toPx() to dropBase * 0.35f,
          7.dp.toPx() to dropBase * 0.55f,
          3.dp.toPx() to dropBase * 0.80f,
        )
        for ((strokeW, alpha) in passes) {
          drawPath(
            path = backPath,
            color = Color.Black.copy(alpha = alpha),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
          )
        }
      }
    }
  }

  // 3. Curled reverse side of the sheet with real printed text + cylindrical 3D lighting & crease shadow
  if (geom.backPolygon.size >= 3) {
    clipPath(backPath) {
      // Solid opaque paper backing so the curled leaf is never see-through
      drawRect(color = pagePaperColor)

      // Rigid rotation+translation (det = +1) renders actual upright reverse-side page text
      withTransform({
        translate(left = geom.backOrigin.x, top = geom.backOrigin.y)
        rotate(degrees = geom.backRotationDeg, pivot = Offset.Zero)
      }) {
        drawLayer(backLayer)
      }

      // Subtle paper-back tonal tint so the reverse face feels authentically distinct
      drawRect(color = backPaperTint.copy(alpha = if (isDark) 0.18f else 0.14f))

      // Cylindrical arch shading: deep inner fold crease -> specular light arch -> soft outer edge shadow
      if (fade > 0.005f) {
        val curlSpan = geom.flapDepth.coerceIn(36f, size.width * 0.92f)
        val start = geom.foldMid
        val end = Offset(start.x - nx * curlSpan, start.y - ny * curlSpan)
        val creaseAlpha = (if (isDark) 0.44f else 0.28f) * fade
        val highlightAlpha = (if (isDark) 0.11f else 0.28f) * fade
        val outerEdgeAlpha = (if (isDark) 0.26f else 0.15f) * fade
        val highlightColor = if (isDark) Color(0xFFEAE6DC) else Color.White

        drawRect(
          brush = Brush.linearGradient(
            colorStops = arrayOf(
              0.00f to Color.Black.copy(alpha = creaseAlpha),
              0.09f to Color.Black.copy(alpha = creaseAlpha * 0.28f),
              0.26f to highlightColor.copy(alpha = highlightAlpha),
              0.56f to Color.Transparent,
              0.86f to Color.Black.copy(alpha = outerEdgeAlpha * 0.55f),
              1.00f to Color.Black.copy(alpha = outerEdgeAlpha),
            ),
            start = start,
            end = end,
          ),
        )
      }
    }

    // Crisp outer paper-edge outline along the curled flap
    drawPath(
      path = backPath,
      color = outlineColor.copy(alpha = (if (isDark) 0.55f else 0.70f) * fade.coerceAtLeast(0.25f)),
      style = Stroke(width = 0.85.dp.toPx(), join = StrokeJoin.Round),
    )
  }
}
