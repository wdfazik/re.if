package dev.wdfazik.kasaneru.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Native Material Design 3 Expressive 8-step [Shapes] scale (material3 1.5.0).
 * Prefer referencing `MaterialTheme.shapes.*` across screens rather than ad-hoc corner radii,
 * and obey optical roundness (`inner = outer - padding`) for nested containers.
 */
val KasaneruShapes = Shapes(
  extraSmall = RoundedCornerShape(4.dp),
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(12.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(28.dp),
  largeIncreased = RoundedCornerShape(20.dp),
  extraLargeIncreased = RoundedCornerShape(32.dp),
  extraExtraLarge = RoundedCornerShape(48.dp),
)

/**
 * Full-round and partial-top corner tokens (`CornerExtraLargeTop`, `CornerLargeIncreasedTop`)
 * for bottom sheets, search bars, and floating docks.
 */
object KasaneruExtendedShapes {
  val full: CornerBasedShape = CircleShape
  val largeTop: CornerBasedShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
  val largeIncreasedTop: CornerBasedShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
  val extraLargeTop: CornerBasedShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
}

/**
 * M3 Expressive geometric [MaterialShapes] badges for completed & special chapters.
 * `RoundedPolygon.toShape()` is internally memoized by Compose Material 3.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object KasaneruExpressiveShapes {
  @Composable
  fun completedBadgeShape(): Shape = MaterialShapes.SoftBurst.toShape()

  @Composable
  fun prologueBadgeShape(): Shape = MaterialShapes.Diamond.toShape()

  @Composable
  fun specialBadgeShape(): Shape = MaterialShapes.Clover4Leaf.toShape()
}
