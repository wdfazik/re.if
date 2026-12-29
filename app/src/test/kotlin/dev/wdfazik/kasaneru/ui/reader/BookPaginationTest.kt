package dev.wdfazik.kasaneru.ui.reader

import androidx.compose.ui.text.AnnotatedString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private class FixedLineBookTextMeasurer(
  private val charsPerLine: Int = 20,
  private val lineHeightPx: Int = 30,
) : BookTextMeasurer {
  override fun measureProse(
    text: AnnotatedString,
    indented: Boolean,
    useDropCap: Boolean,
    maxWidthPx: Int,
  ): MeasuredTextLines {
    val len = text.length.coerceAtLeast(1)
    val lines = ((len + charsPerLine - 1) / charsPerLine).coerceAtLeast(1)
    val ends = IntArray(lines) { i -> ((i + 1) * charsPerLine).coerceAtMost(text.length) }
    val bottoms = IntArray(lines) { i -> (i + 1) * lineHeightPx }
    return MeasuredTextLines(
      lineCount = lines,
      lineEndChars = ends,
      lineBottomsPx = bottoms,
      totalHeightPx = lines * lineHeightPx,
    )
  }
}

class BookPaginationTest {

  private fun proseParagraph(text: String) = ClassifiedParagraph(
    raw = text,
    plainText = text,
    baseFormatted = AnnotatedString(text),
    itemType = ReaderItemType.PROSE,
    image = null,
    sectionNumber = "",
    isDialogue = text.startsWith("—"),
  )

  private fun sectionParagraph(num: String) = ClassifiedParagraph(
    raw = "— $num —",
    plainText = "— $num —",
    baseFormatted = AnnotatedString("— $num —"),
    itemType = ReaderItemType.SECTION_NUMBER,
    image = null,
    sectionNumber = num,
    isDialogue = false,
  )

  @Test
  fun splitsLongParagraphCleanlyAcrossMultiplePagesWithoutLosingCharacters() {
    val longText = "А".repeat(120) // 6 lines of 20 chars -> 180px total
    val paragraphs = listOf(proseParagraph(longText))
    val metrics = BookLayoutMetrics(
      contentWidthPx = 400,
      contentHeightPx = 220,
      paragraphGapPx = 12,
      headerHeightPx = 120,
      sceneBreakHeightPx = 30,
      sectionNumberHeightPx = 50,
      endingMarkerHeightPx = 50,
      footerHeightPx = 140,
      minBodyAfterSectionPx = 60,
      safetyMarginPx = 0,
    )

    val pages = paginateChapter(
      paragraphs = paragraphs,
      firstNarrativeIndex = 0,
      firstLineIndent = true,
      metrics = metrics,
      measurer = FixedLineBookTextMeasurer(charsPerLine = 20, lineHeightPx = 30),
    )

    val slices = pages.flatMap { it.blocks }.filterIsInstance<BookPageBlock.ProseSlice>()
    assertTrue("Expected paragraph to split into multiple slices", slices.size >= 2)
    assertTrue(slices.first().isFirstSlice)
    assertTrue(slices.first().useDropCap)
    assertFalse(slices[1].isFirstSlice)
    assertFalse(slices[1].useDropCap)
    assertTrue(slices.last().isLastSlice)

    val reconstructed = slices.joinToString("") { longText.substring(it.startChar, it.endChar) }
    assertEquals(longText, reconstructed)
  }

  @Test
  fun avoidsOrphanSectionNumberAtBottomOfPage() {
    val paragraphs = listOf(
      proseParagraph("Б".repeat(40)), // 2 lines = 60px
      sectionParagraph("2"),
      proseParagraph("В".repeat(40)), // 2 lines = 60px
    )
    val metrics = BookLayoutMetrics(
      contentWidthPx = 400,
      contentHeightPx = 240,
      paragraphGapPx = 10,
      headerHeightPx = 100,
      sceneBreakHeightPx = 30,
      sectionNumberHeightPx = 50,
      endingMarkerHeightPx = 50,
      footerHeightPx = 120,
      minBodyAfterSectionPx = 60,
      safetyMarginPx = 0,
    )

    val pages = paginateChapter(
      paragraphs = paragraphs,
      firstNarrativeIndex = 0,
      firstLineIndent = false,
      metrics = metrics,
      measurer = FixedLineBookTextMeasurer(charsPerLine = 20, lineHeightPx = 30),
    )

    // Section 2 should move to the next page together with paragraph 2 instead of sitting alone on page 0
    val sectionPage = findPageForParagraph(pages, 1)
    val bodyAfterSectionPage = findPageForParagraph(pages, 2)
    assertEquals(sectionPage, bodyAfterSectionPage)
    assertTrue(sectionPage >= 1)
  }

  @Test
  fun bookProgressForPageScalesFromZeroToOne() {
    assertEquals(1f, bookProgressForPage(0, 1), 0.0001f)
    assertEquals(0f, bookProgressForPage(0, 5), 0.0001f)
    assertEquals(0.5f, bookProgressForPage(2, 5), 0.0001f)
    assertEquals(1f, bookProgressForPage(4, 5), 0.0001f)
  }
}
