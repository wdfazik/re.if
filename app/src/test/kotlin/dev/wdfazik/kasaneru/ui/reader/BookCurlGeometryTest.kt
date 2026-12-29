package dev.wdfazik.kasaneru.ui.reader

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class BookCurlGeometryTest {

  private fun polygonArea(poly: List<Offset>): Float {
    if (poly.size < 3) return 0f
    var sum = 0f
    for (i in poly.indices) {
      val a = poly[i]
      val b = poly[(i + 1) % poly.size]
      sum += a.x * b.y - b.x * a.y
    }
    return abs(sum) * 0.5f
  }

  @Test
  fun curlBoundariesMatchFullFrontAtZeroAndFullUnderAtOne() {
    val w = 400f
    val h = 600f
    val fullArea = w * h

    val start = computeCurlGeometry(w, h, progress = 0f, rawTiltRad = 0.25f)
    assertEquals(fullArea, polygonArea(start.frontPolygon), 2f)
    assertTrue(polygonArea(start.underPolygon) < 1f)
    assertEquals(0f, start.edgeFade, 0.001f)

    val end = computeCurlGeometry(w, h, progress = 1f, rawTiltRad = 0.25f)
    assertTrue(polygonArea(end.frontPolygon) < 1f)
    assertEquals(fullArea, polygonArea(end.underPolygon), 2f)
    assertEquals(0f, end.edgeFade, 0.001f)
    assertEquals(0f, end.backRotationDeg, 0.001f)
  }

  @Test
  fun midTurnConservesPageAreaAndClampsBackFlapAtLeftSpine() {
    val w = 400f
    val h = 600f
    val fullArea = w * h

    for (p in listOf(0.15f, 0.35f, 0.50f, 0.72f, 0.90f)) {
      val geom = computeCurlGeometry(w, h, progress = p, rawTiltRad = 0.28f)
      val frontA = polygonArea(geom.frontPolygon)
      val underA = polygonArea(geom.underPolygon)
      assertEquals("Front + under must equal page area at p=$p", fullArea, frontA + underA, 4f)
      assertTrue("Edge fade must be positive mid-turn at p=$p", geom.edgeFade > 0.2f)
      assertTrue("Back flap must be clipped to spine x >= 0", geom.backPolygon.all { it.x >= -0.01f })
    }
  }

  @Test
  fun verticalFoldTransformAlignsBackPageUprightAtFoldCrease() {
    val w = 400f
    val h = 600f
    // At progress = 0.25 with zero tilt, fold line is at x = 300
    val geom = computeCurlGeometry(w, h, progress = 0.25f, rawTiltRad = 0f)
    assertEquals(0f, geom.backRotationDeg, 0.001f)
    // Right edge (W=400) reflects to 2*300 - 400 = 200 -> backOrigin.x = 200
    assertEquals(200f, geom.backOrigin.x, 0.5f)
    assertEquals(0f, geom.backOrigin.y, 0.5f)
  }
}
