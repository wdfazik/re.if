package dev.wdfazik.kasaneru.ui.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderStatusTest {

  @Test
  fun formatReadingStatus_clampsInvalidAndBoundaryProgress() {
    val (nanPct, nanLabel) = formatReadingStatus(Float.NaN, 1000)
    assertEquals(0, nanPct)
    assertTrue(nanLabel.startsWith("0%"))

    val (negPct, _) = formatReadingStatus(-0.5f, 1000)
    assertEquals(0, negPct)

    val (overPct, overLabel) = formatReadingStatus(1.8f, 1000)
    assertEquals(100, overPct)
    assertEquals("100% · конец главы", overLabel)
  }

  @Test
  fun formatReadingStatus_handlesZeroWordsAndMidProgress() {
    val (zeroWordsPct, zeroWordsLabel) = formatReadingStatus(0.5f, 0)
    assertEquals(50, zeroWordsPct)
    assertEquals("50% · конец главы", zeroWordsLabel)

    val (midPct, midLabel) = formatReadingStatus(0.5f, 2000)
    assertEquals(50, midPct)
    assertEquals("50% · осталось ≈ 5 мин", midLabel)

    val (fastPct, fastLabel) = formatReadingStatus(0.5f, 2000, wpm = 400)
    assertEquals(50, fastPct)
    assertEquals("50% · осталось ≈ 3 мин", fastLabel)
  }
}
