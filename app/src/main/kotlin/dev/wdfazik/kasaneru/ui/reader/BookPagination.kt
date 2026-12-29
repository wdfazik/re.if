package dev.wdfazik.kasaneru.ui.reader

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import dev.wdfazik.kasaneru.data.ChapterImageSpec
import dev.wdfazik.kasaneru.ui.theme.KasaneruSerifFontFamily
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

internal enum class ReaderItemType {
  SCENE_BREAK,
  SECTION_NUMBER,
  ENDING_MARKER,
  IMAGE,
  PROSE,
}

@Immutable
internal data class ChapterSectionMarker(
  val label: String,
  val itemIndex: Int,
)

@Immutable
internal data class ClassifiedParagraph(
  val raw: String,
  val plainText: String,
  val baseFormatted: AnnotatedString,
  val itemType: ReaderItemType,
  val image: ChapterImageSpec?,
  val sectionNumber: String,
  val isDialogue: Boolean,
) {
  val isSceneBreak: Boolean get() = itemType == ReaderItemType.SCENE_BREAK
  val isSectionNumber: Boolean get() = itemType == ReaderItemType.SECTION_NUMBER
  val isEndingMarker: Boolean get() = itemType == ReaderItemType.ENDING_MARKER
}

@Immutable
internal sealed interface BookPageBlock {
  val paragraphIndex: Int

  @Immutable
  data object ChapterHeader : BookPageBlock {
    override val paragraphIndex: Int = -1
  }

  @Immutable
  data class ProseSlice(
    override val paragraphIndex: Int,
    val startChar: Int,
    val endChar: Int,
    val isFirstSlice: Boolean,
    val isLastSlice: Boolean,
    val useDropCap: Boolean,
    val measuredHeightPx: Int,
  ) : BookPageBlock

  @Immutable
  data class SceneBreak(
    override val paragraphIndex: Int,
  ) : BookPageBlock

  @Immutable
  data class SectionNumber(
    override val paragraphIndex: Int,
    val label: String,
  ) : BookPageBlock

  @Immutable
  data class EndingMarker(
    override val paragraphIndex: Int,
  ) : BookPageBlock

  @Immutable
  data class Illustration(
    override val paragraphIndex: Int,
    val spec: ChapterImageSpec,
    val maxHeightPx: Int,
  ) : BookPageBlock

  @Immutable
  data object ChapterFooter : BookPageBlock {
    override val paragraphIndex: Int = Int.MAX_VALUE
  }
}

@Immutable
internal data class BookPage(
  val pageIndex: Int,
  val blocks: List<BookPageBlock>,
  val firstParagraphIndex: Int,
  val lastParagraphIndex: Int,
)

internal data class MeasuredTextLines(
  val lineCount: Int,
  val lineEndChars: IntArray,
  val lineBottomsPx: IntArray,
  val totalHeightPx: Int,
)

internal interface BookTextMeasurer {
  fun measureProse(
    text: AnnotatedString,
    indented: Boolean,
    useDropCap: Boolean,
    maxWidthPx: Int,
  ): MeasuredTextLines
}

internal data class BookLayoutMetrics(
  val contentWidthPx: Int,
  val contentHeightPx: Int,
  val paragraphGapPx: Int,
  val headerHeightPx: Int,
  val sceneBreakHeightPx: Int,
  val sectionNumberHeightPx: Int,
  val endingMarkerHeightPx: Int,
  val footerHeightPx: Int,
  val minBodyAfterSectionPx: Int,
  val safetyMarginPx: Int = 6,
)

internal class ComposeBookTextMeasurer(
  private val textMeasurer: TextMeasurer,
  private val density: Density,
  private val baseStyle: TextStyle,
  private val indentedStyle: TextStyle,
  private val fontSizeSp: Float,
) : BookTextMeasurer {

  private val dropCapStyle: TextStyle by lazy {
    val capRatio = 0.68f
    val lhSp = if (baseStyle.lineHeight.isSp) {
      baseStyle.lineHeight.value.coerceIn(fontSizeSp * 1.25f, fontSizeSp * 1.95f)
    } else {
      fontSizeSp * 1.60f
    }
    val dropFontSizeSp = ((lhSp + fontSizeSp * capRatio) / capRatio)
      .coerceIn(fontSizeSp * 3.05f, fontSizeSp * 3.85f)
    TextStyle(
      fontFamily = KasaneruSerifFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = dropFontSizeSp.sp,
      lineHeight = dropFontSizeSp.sp,
      platformStyle = PlatformTextStyle(includeFontPadding = false),
      lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Top,
        trim = LineHeightStyle.Trim.Both,
      ),
    )
  }

  override fun measureProse(
    text: AnnotatedString,
    indented: Boolean,
    useDropCap: Boolean,
    maxWidthPx: Int,
  ): MeasuredTextLines {
    val safeWidth = maxWidthPx.coerceAtLeast(1)
    val plain = text.text
    if (useDropCap && plain.length >= 2 && plain[0].isLetterOrDigit()) {
      return measureDropCap(text, safeWidth)
    }
    val style = if (indented) indentedStyle else baseStyle
    val result = textMeasurer.measure(
      text = text,
      style = style,
      constraints = Constraints(maxWidth = safeWidth),
      softWrap = true,
    )
    val count = result.lineCount.coerceAtLeast(1)
    val ends = IntArray(count) { i -> result.getLineEnd(i, visibleEnd = true).coerceIn(0, text.length) }
    val bottoms = IntArray(count) { i -> ceil(result.getLineBottom(i)).toInt().coerceAtLeast(1) }
    return MeasuredTextLines(
      lineCount = count,
      lineEndChars = ends,
      lineBottomsPx = bottoms,
      totalHeightPx = max(result.size.height, bottoms.last()),
    )
  }

  private fun measureDropCap(text: AnnotatedString, maxWidthPx: Int): MeasuredTextLines {
    val firstChar = text.text.substring(0, 1)
    val restText = text.subSequence(1, text.length)
    val dropResult = textMeasurer.measure(
      text = AnnotatedString(firstChar),
      style = dropCapStyle,
      maxLines = 1,
      softWrap = false,
    )
    val glyphLeft = dropResult.getLineLeft(0)
    val glyphRight = dropResult.getLineRight(0)
    val dropVisualWidth = ceil((glyphRight - glyphLeft).coerceAtLeast(dropResult.size.width.toFloat())).toInt()
    val gapPx = with(density) { (fontSizeSp * 0.28f).sp.toPx().roundToInt().coerceAtLeast(6) }
    val sideX = (dropVisualWidth + gapPx).coerceAtMost((maxWidthPx * 0.48f).roundToInt())
    val sideWidthPx = (maxWidthPx - sideX).coerceAtLeast(1)

    val sideResult = textMeasurer.measure(
      text = restText,
      style = baseStyle,
      constraints = Constraints(maxWidth = sideWidthPx),
      maxLines = 2,
      softWrap = true,
    )

    val anchorLine = if (sideResult.lineCount >= 2) 1 else 0
    val rawDropY = sideResult.getLineBaseline(anchorLine) - dropResult.firstBaseline
    val topPad = (-rawDropY).coerceAtLeast(0f)
    val dropY = rawDropY + topPad
    val sideY = topPad

    val endsList = mutableListOf<Int>()
    val bottomsList = mutableListOf<Int>()
    for (i in 0 until sideResult.lineCount) {
      // +1 because restText starts at index 1 of original text
      val charEnd = (sideResult.getLineEnd(i, visibleEnd = true) + 1).coerceIn(1, text.length)
      val lineBottom = ceil(sideY + sideResult.getLineBottom(i)).toInt()
      val effectiveBottom = if (i == sideResult.lineCount - 1) {
        max(lineBottom, ceil(dropY + dropResult.size.height).toInt())
      } else {
        lineBottom
      }
      endsList.add(charEnd)
      bottomsList.add(effectiveBottom)
    }

    var totalHeight = bottomsList.lastOrNull() ?: ceil(dropY + dropResult.size.height).toInt()
    if (sideResult.lineCount >= 2) {
      var belowStart = sideResult.getLineEnd(1, visibleEnd = true)
      while (belowStart < restText.length && restText[belowStart] == ' ') {
        belowStart += 1
      }
      if (belowStart < restText.length) {
        val belowResult = textMeasurer.measure(
          text = restText.subSequence(belowStart, restText.length),
          style = baseStyle,
          constraints = Constraints(maxWidth = maxWidthPx),
          softWrap = true,
        )
        val belowY = sideY + sideResult.getLineBottom(1)
        for (i in 0 until belowResult.lineCount) {
          val charEnd = (belowStart + 1 + belowResult.getLineEnd(i, visibleEnd = true)).coerceIn(1, text.length)
          val lineBottom = ceil(belowY + belowResult.getLineBottom(i)).toInt()
          endsList.add(charEnd)
          bottomsList.add(lineBottom)
        }
        totalHeight = max(totalHeight, ceil(belowY + belowResult.size.height).toInt())
      }
    }

    return MeasuredTextLines(
      lineCount = endsList.size.coerceAtLeast(1),
      lineEndChars = endsList.toIntArray(),
      lineBottomsPx = bottomsList.toIntArray(),
      totalHeightPx = totalHeight.coerceAtLeast(1),
    )
  }
}

/**
 * Deterministic, line-accurate pagination engine that splits a chapter's classified paragraphs
 * into discrete physical book pages that fit within [metrics.contentWidthPx] x [metrics.contentHeightPx].
 */
internal fun paginateChapter(
  paragraphs: List<ClassifiedParagraph>,
  firstNarrativeIndex: Int,
  firstLineIndent: Boolean,
  metrics: BookLayoutMetrics,
  measurer: BookTextMeasurer,
): List<BookPage> {
  val usableHeight = (metrics.contentHeightPx - metrics.safetyMarginPx).coerceAtLeast(80)
  val pages = mutableListOf<BookPage>()
  var currentBlocks = mutableListOf<BookPageBlock>()
  var usedHeight = 0

  fun flushPage() {
    if (currentBlocks.isEmpty()) return
    val realIndices = currentBlocks.mapNotNull { block ->
      val idx = block.paragraphIndex
      if (idx in paragraphs.indices) idx else null
    }
    val firstIdx = realIndices.firstOrNull() ?: if (pages.isEmpty()) 0 else paragraphs.lastIndex.coerceAtLeast(0)
    val lastIdx = realIndices.lastOrNull() ?: firstIdx
    pages.add(
      BookPage(
        pageIndex = pages.size,
        blocks = currentBlocks.toList(),
        firstParagraphIndex = firstIdx,
        lastParagraphIndex = lastIdx,
      ),
    )
    currentBlocks = mutableListOf()
    usedHeight = 0
  }

  fun gapBeforeNext(): Int = if (currentBlocks.isEmpty()) 0 else metrics.paragraphGapPx

  // Page 0 always begins with the editorial chapter header
  currentBlocks.add(BookPageBlock.ChapterHeader)
  usedHeight = metrics.headerHeightPx.coerceAtMost(usableHeight)

  for (idx in paragraphs.indices) {
    val para = paragraphs[idx]
    when (para.itemType) {
      ReaderItemType.SCENE_BREAK -> {
        val needed = gapBeforeNext() + metrics.sceneBreakHeightPx
        if (currentBlocks.isNotEmpty() && usedHeight + needed > usableHeight) {
          flushPage()
        }
        // Avoid leading a fresh page with an orphan scene break
        if (currentBlocks.isNotEmpty()) {
          usedHeight += gapBeforeNext() + metrics.sceneBreakHeightPx
          currentBlocks.add(BookPageBlock.SceneBreak(idx))
        }
      }

      ReaderItemType.SECTION_NUMBER -> {
        val neededWithBody = gapBeforeNext() + metrics.sectionNumberHeightPx + metrics.minBodyAfterSectionPx
        if (currentBlocks.isNotEmpty() && usedHeight + neededWithBody > usableHeight) {
          flushPage()
        }
        usedHeight += gapBeforeNext() + metrics.sectionNumberHeightPx
        currentBlocks.add(BookPageBlock.SectionNumber(idx, para.sectionNumber))
      }

      ReaderItemType.ENDING_MARKER -> {
        val needed = gapBeforeNext() + metrics.endingMarkerHeightPx
        if (currentBlocks.isNotEmpty() && usedHeight + needed > usableHeight) {
          flushPage()
        }
        usedHeight += gapBeforeNext() + metrics.endingMarkerHeightPx
        currentBlocks.add(BookPageBlock.EndingMarker(idx))
      }

      ReaderItemType.IMAGE -> {
        val spec = para.image ?: continue
        val preferredHeight = (metrics.contentWidthPx * 1.12f).roundToInt().coerceAtMost(usableHeight)
        val remaining = usableHeight - usedHeight - gapBeforeNext()
        if (currentBlocks.isNotEmpty() && remaining < (preferredHeight * 0.72f).roundToInt()) {
          flushPage()
        }
        val avail = (usableHeight - usedHeight - gapBeforeNext()).coerceAtLeast((usableHeight * 0.55f).roundToInt())
        val finalHeight = preferredHeight.coerceAtMost(avail)
        usedHeight += gapBeforeNext() + finalHeight
        currentBlocks.add(BookPageBlock.Illustration(idx, spec, finalHeight))
      }

      ReaderItemType.PROSE -> {
        val fullText = para.baseFormatted
        if (fullText.isEmpty()) continue
        val isDropCapPara = idx == firstNarrativeIndex
        var charOffset = 0
        var isFirstSlice = true

        while (charOffset < fullText.length) {
          val sliceText = if (charOffset == 0) fullText else fullText.subSequence(charOffset, fullText.length)
          val applyDropCap = isDropCapPara && isFirstSlice
          val applyIndent = firstLineIndent && isFirstSlice && !applyDropCap
          val measured = measurer.measureProse(
            text = sliceText,
            indented = applyIndent,
            useDropCap = applyDropCap,
            maxWidthPx = metrics.contentWidthPx,
          )
          val gap = gapBeforeNext()
          val available = usableHeight - usedHeight - gap

          if (measured.totalHeightPx <= available) {
            currentBlocks.add(
              BookPageBlock.ProseSlice(
                paragraphIndex = idx,
                startChar = charOffset,
                endChar = fullText.length,
                isFirstSlice = isFirstSlice,
                isLastSlice = true,
                useDropCap = applyDropCap,
                measuredHeightPx = measured.totalHeightPx,
              ),
            )
            usedHeight += gap + measured.totalHeightPx
            charOffset = fullText.length
          } else {
            // Find how many complete lines fit in available space
            var fittingLines = 0
            for (lineIdx in 0 until measured.lineCount) {
              if (measured.lineBottomsPx[lineIdx] <= available) {
                fittingLines = lineIdx + 1
              } else {
                break
              }
            }

            // Keep a drop-cap paragraph's opening 2 lines together so the drop cap is never clipped
            val minLinesNeeded = if (applyDropCap && measured.lineCount >= 2) 2 else 1

            if (fittingLines < minLinesNeeded) {
              if (currentBlocks.isNotEmpty()) {
                flushPage()
                continue
              } else {
                // Fresh page can't even fit minLinesNeeded (extreme font size): force at least 1 line
                fittingLines = minLinesNeeded.coerceAtMost(measured.lineCount).coerceAtLeast(1)
              }
            }

            val localEndChar = measured.lineEndChars[fittingLines - 1].coerceAtLeast(1)
            val absEnd = (charOffset + localEndChar).coerceAtMost(fullText.length)
            val sliceHeight = measured.lineBottomsPx[fittingLines - 1]
            val reachedEnd = absEnd >= fullText.length

            currentBlocks.add(
              BookPageBlock.ProseSlice(
                paragraphIndex = idx,
                startChar = charOffset,
                endChar = absEnd,
                isFirstSlice = isFirstSlice,
                isLastSlice = reachedEnd,
                useDropCap = applyDropCap,
                measuredHeightPx = sliceHeight,
              ),
            )
            usedHeight += gap + sliceHeight

            var nextStart = absEnd
            while (nextStart < fullText.length && fullText[nextStart] == ' ') {
              nextStart += 1
            }
            if (nextStart <= charOffset) {
              // Guard against infinite loop on pathological constraints
              charOffset = fullText.length
            } else {
              charOffset = nextStart
            }
            isFirstSlice = false
            if (charOffset < fullText.length) {
              flushPage()
            }
          }
        }
      }
    }
  }

  // Place chapter footer (Next / Previous chapter navigation cards)
  val footerNeeded = gapBeforeNext() + metrics.footerHeightPx
  if (currentBlocks.isNotEmpty() && usedHeight + footerNeeded > usableHeight) {
    flushPage()
  }
  currentBlocks.add(BookPageBlock.ChapterFooter)
  flushPage()

  return pages
}

internal fun findPageForParagraph(pages: List<BookPage>, paragraphIndex: Int): Int {
  if (pages.isEmpty()) return 0
  if (paragraphIndex < 0) return 0
  val exact = pages.indexOfFirst { page ->
    page.blocks.any { it.paragraphIndex == paragraphIndex }
  }
  if (exact >= 0) return exact
  val fallback = pages.indexOfLast { it.firstParagraphIndex <= paragraphIndex }
  return if (fallback >= 0) fallback else 0
}

internal fun bookProgressForPage(pageIndex: Int, totalPages: Int): Float {
  if (totalPages <= 1) return 1f
  return (pageIndex.coerceIn(0, totalPages - 1).toFloat() / (totalPages - 1).toFloat()).coerceIn(0f, 1f)
}
