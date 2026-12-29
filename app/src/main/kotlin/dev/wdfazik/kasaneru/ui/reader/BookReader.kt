package dev.wdfazik.kasaneru.ui.reader

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLocaleList
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wdfazik.kasaneru.data.ChapterImageSpec
import dev.wdfazik.kasaneru.data.ChapterMeta
import dev.wdfazik.kasaneru.data.ReaderPrefs
import dev.wdfazik.kasaneru.data.TitleEchoVariant
import dev.wdfazik.kasaneru.data.applyParagraphDecorations
import dev.wdfazik.kasaneru.data.formatNumberRu
import dev.wdfazik.kasaneru.data.minutesForWords
import dev.wdfazik.kasaneru.data.minutesLabelRu
import dev.wdfazik.kasaneru.data.pluralRu
import dev.wdfazik.kasaneru.ui.components.ChapterTitleText
import dev.wdfazik.kasaneru.ui.components.ExpressiveLoadingIndicator
import dev.wdfazik.kasaneru.ui.components.JapaneseTitleText
import dev.wdfazik.kasaneru.ui.components.KasaneruIcons
import dev.wdfazik.kasaneru.ui.components.LiquidGlassIsland
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import dev.wdfazik.kasaneru.ui.theme.KasaneruMotion
import dev.wdfazik.kasaneru.ui.theme.KasaneruSerifFontFamily
import dev.wdfazik.kasaneru.ui.theme.readerFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private val BookRunningHeaderHeight = 26.dp
private val BookRunningFooterHeight = 24.dp
private val BookContentVerticalPadding = 6.dp
private val BookSceneBreakHeight = 36.dp
private val BookSectionNumberHeight = 52.dp
private val BookEndingMarkerHeight = 58.dp
private val BookFooterTwoCardsHeight = 216.dp
private val BookFooterOneCardHeight = 148.dp

internal data class BookPageSectionMarker(
  val label: String,
  val pageIndex: Int,
)

/**
 * Full Book Mode reading experience:
 * - Leaves permanent space at the top for the always-visible Top Bar
 * - Renders a real paperback-proportioned page (~1:1.47) centered on a calm desk backdrop
 * - Supports live finger-following 3D page curls with real text on the reverse side and shadows
 * - Anchors a compact, always-available Book Navigation & Scrubber Dock at the bottom
 */
@Composable
internal fun BookReaderView(
  chapterId: String,
  eyebrow: String,
  title: String,
  japanese: String,
  kindPrefix: String,
  words: Int,
  classifiedParagraphs: List<ClassifiedParagraph>,
  firstNarrativeIndex: Int,
  sectionMarkers: List<ChapterSectionMarker>,
  bookmarkedIndices: Set<Int>,
  prefs: ReaderPrefs,
  activeSearchNeedle: String,
  currentPageIndex: Int,
  preScrubPage: Int,
  searchOpen: Boolean,
  reducedMotion: Boolean,
  prevChapter: ChapterMeta?,
  nextChapter: ChapterMeta?,
  chapterNumbers: Map<String, Int?>,
  cachedIds: Set<String>,
  upcomingLabel: String?,
  curlController: BookCurlController,
  onPagesComputed: (List<BookPage>) -> Unit,
  onCommitPage: (Int) -> Unit,
  onScrubPage: (Int) -> Unit,
  onRememberScrubAnchor: (Int) -> Unit,
  onReturnToAnchor: () -> Unit,
  onQuickCycleTheme: () -> Unit,
  onOpenParagraphActions: (Int) -> Unit,
  onToggleBookmark: (Int, String) -> Unit,
  onOpenLightbox: (ChapterImageSpec, ImageBitmap) -> Unit,
  onOpenNextChapter: () -> Unit,
  onOpenPrevChapter: () -> Unit,
  onBackToToc: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val fontFamilyResolver = LocalFontFamilyResolver.current
  val layoutDirection = LocalLayoutDirection.current
  val localeList = LocalLocaleList.current
  val textFont = readerFontFamily(prefs.font)
  val onSurfaceColor = MaterialTheme.colorScheme.onSurface
  val accentColor = MaterialTheme.colorScheme.primary
  val highlightBg = MaterialTheme.colorScheme.primaryContainer
  val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer

  val bookHorizPadDp: Dp = remember(prefs.horizontalPaddingDp) {
    (prefs.horizontalPaddingDp * 0.78f).coerceIn(14f, 28f).dp
  }
  val bookGutterExtraDp = 5.dp
  val paragraphGapDp = with(density) {
    (prefs.fontSizeSp * prefs.paragraphSpacingMultiplier * 0.86f).sp.toDp().coerceIn(6.dp, 26.dp)
  }

  val baseParagraphStyle = remember(
    textFont,
    prefs.fontSizeSp,
    prefs.lineHeightMultiplier,
    prefs.justifyText,
  ) {
    TextStyle(
      fontFamily = textFont,
      fontSize = prefs.fontSizeSp.sp,
      lineHeight = (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp,
      textAlign = if (prefs.justifyText) TextAlign.Justify else TextAlign.Start,
      lineBreak = LineBreak.Simple,
      hyphens = Hyphens.None,
    )
  }
  val indentedParagraphStyle = remember(baseParagraphStyle, prefs.firstLineIndent, prefs.fontSizeSp) {
    if (prefs.firstLineIndent) {
      baseParagraphStyle.copy(textIndent = TextIndent(firstLine = (prefs.fontSizeSp * 1.35f).sp))
    } else {
      baseParagraphStyle
    }
  }

  var measuredPageSize by remember { mutableStateOf(IntSize.Zero) }
  var pages by remember(chapterId) { mutableStateOf<List<BookPage>>(emptyList()) }
  val latestOnPagesComputed by rememberUpdatedState(onPagesComputed)

  // Title styles used to accurately measure the chapter header height on Page 0
  val headerTitleStyle = if (title.length > 26) {
    KasaneruEmphasizedTypography.titleLarge
  } else {
    KasaneruEmphasizedTypography.headlineSmall
  }
  val headerEyebrowStyle = MaterialTheme.typography.labelSmall
  val headerJapaneseStyle = MaterialTheme.typography.bodyMedium
  val headerMetaStyle = MaterialTheme.typography.bodySmall

  LaunchedEffect(
    chapterId,
    classifiedParagraphs,
    measuredPageSize,
    textFont,
    prefs.fontSizeSp,
    prefs.lineHeightMultiplier,
    prefs.paragraphSpacingMultiplier,
    prefs.horizontalPaddingDp,
    prefs.justifyText,
    prefs.firstLineIndent,
    title,
    japanese,
    eyebrow,
  ) {
    if (measuredPageSize.width <= 0 || measuredPageSize.height <= 0 || classifiedParagraphs.isEmpty()) {
      return@LaunchedEffect
    }

    val startPadPx = with(density) { (bookHorizPadDp + bookGutterExtraDp).toPx().roundToInt() }
    val endPadPx = with(density) { bookHorizPadDp.toPx().roundToInt() }
    val topAreaPx = with(density) { (BookRunningHeaderHeight + BookContentVerticalPadding).toPx().roundToInt() }
    val bottomAreaPx = with(density) { (BookRunningFooterHeight + BookContentVerticalPadding).toPx().roundToInt() }
    val contentW = (measuredPageSize.width - startPadPx - endPadPx).coerceAtLeast(100)
    val contentH = (measuredPageSize.height - topAreaPx - bottomAreaPx).coerceAtLeast(140)
    val gapPx = with(density) { paragraphGapDp.toPx().roundToInt().coerceAtLeast(4) }
    val lineHeightPx = with(density) { (prefs.fontSizeSp * prefs.lineHeightMultiplier).sp.toPx().roundToInt() }
    val sceneH = with(density) { BookSceneBreakHeight.toPx().roundToInt() }
    val sectionH = with(density) { BookSectionNumberHeight.toPx().roundToInt() }
    val endingH = with(density) { BookEndingMarkerHeight.toPx().roundToInt() }
    val footerH = with(density) {
      val hasBothCards = nextChapter != null || upcomingLabel != null
      (if (hasBothCards) BookFooterTwoCardsHeight else BookFooterOneCardHeight).toPx().roundToInt()
    }
    val safetyPx = with(density) { 8.dp.toPx().roundToInt() }

    val computed = withContext(Dispatchers.Default) {
      // Dedicated TextMeasurer with cacheSize = 0 is thread-safe on Dispatchers.Default
      val tm = TextMeasurer(
        defaultFontFamilyResolver = fontFamilyResolver,
        defaultDensity = density,
        defaultLayoutDirection = layoutDirection,
        defaultLocaleList = localeList,
        cacheSize = 0,
      )
      val headerTitleH = tm.measure(
        text = title,
        style = headerTitleStyle,
        constraints = Constraints(maxWidth = contentW),
      ).size.height
      val headerEyebrowH = tm.measure(
        text = eyebrow.uppercase(),
        style = headerEyebrowStyle,
        constraints = Constraints(maxWidth = contentW),
      ).size.height
      val headerJpH = if (japanese.isNotBlank()) {
        tm.measure(
          text = japanese,
          style = headerJapaneseStyle,
          constraints = Constraints(maxWidth = contentW),
        ).size.height + with(density) { 6.dp.toPx().roundToInt() }
      } else 0
      val headerMetaH = tm.measure(
        text = "$kindPrefix · 15 минут · 3 000 слов",
        style = headerMetaStyle,
        constraints = Constraints(maxWidth = contentW),
      ).size.height
      val headerExtrasPx = with(density) { 54.dp.toPx().roundToInt() }
      val totalHeaderH = headerTitleH + headerEyebrowH + headerJpH + headerMetaH + headerExtrasPx

      val metrics = BookLayoutMetrics(
        contentWidthPx = contentW,
        contentHeightPx = contentH,
        paragraphGapPx = gapPx,
        headerHeightPx = totalHeaderH,
        sceneBreakHeightPx = sceneH,
        sectionNumberHeightPx = sectionH,
        endingMarkerHeightPx = endingH,
        footerHeightPx = footerH,
        minBodyAfterSectionPx = lineHeightPx * 2 + gapPx,
        safetyMarginPx = safetyPx,
      )
      val bookMeasurer = ComposeBookTextMeasurer(
        textMeasurer = tm,
        density = density,
        baseStyle = baseParagraphStyle,
        indentedStyle = indentedParagraphStyle,
        fontSizeSp = prefs.fontSizeSp,
      )
      paginateChapter(
        paragraphs = classifiedParagraphs,
        firstNarrativeIndex = firstNarrativeIndex,
        firstLineIndent = prefs.firstLineIndent,
        metrics = metrics,
        measurer = bookMeasurer,
      )
    }
    pages = computed
    latestOnPagesComputed(computed)
  }

  val totalPages = pages.size
  val safePageIndex = if (totalPages > 0) currentPageIndex.coerceIn(0, totalPages - 1) else 0

  val pageSectionMarkers = remember(pages, sectionMarkers) {
    if (pages.isEmpty() || sectionMarkers.isEmpty()) emptyList()
    else sectionMarkers.map { marker ->
      val paraIdx = (marker.itemIndex - 1).coerceAtLeast(0)
      BookPageSectionMarker(
        label = marker.label,
        pageIndex = findPageForParagraph(pages, paraIdx),
      )
    }
  }

  val endingLeftBrush = remember(accentColor) {
    Brush.horizontalGradient(listOf(Color.Transparent, accentColor.copy(alpha = 0.65f)))
  }
  val endingRightBrush = remember(accentColor) {
    Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.65f), Color.Transparent))
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .statusBarsPadding()
      // Dedicated permanent top slot so the always-visible Top Bar never covers the book page
      .padding(top = 60.dp),
  ) {
    // Center stage: real paperback-proportioned book resting on the reading surface
    Box(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
      contentAlignment = Alignment.Center,
    ) {
      BookCurlStage(
        currentPageIndex = safePageIndex,
        totalPages = totalPages,
        hasNextChapter = nextChapter != null,
        hasPrevChapter = prevChapter != null,
        reducedMotion = reducedMotion,
        controller = curlController,
        onPageSizeMeasured = { size -> measuredPageSize = size },
        onCommitPage = onCommitPage,
        onTurnPastLastPage = onOpenNextChapter,
        onTurnBeforeFirstPage = onOpenPrevChapter,
        renderPage = { pageIdx, isReverseSide ->
          val page = pages.getOrNull(pageIdx)
          if (page != null) {
            BookPageSurface(
              page = page,
              totalPages = totalPages,
              isReverseSide = isReverseSide,
              eyebrow = eyebrow,
              title = title,
              japanese = japanese,
              kindPrefix = kindPrefix,
              words = words,
              readingWpm = prefs.readingWpm,
              classifiedParagraphs = classifiedParagraphs,
              bookmarkedIndices = bookmarkedIndices,
              baseParagraphStyle = baseParagraphStyle,
              indentedParagraphStyle = indentedParagraphStyle,
              fontSizeSp = prefs.fontSizeSp,
              paragraphGapDp = paragraphGapDp,
              horizPadDp = bookHorizPadDp,
              gutterExtraDp = bookGutterExtraDp,
              onSurfaceColor = onSurfaceColor,
              accentColor = accentColor,
              activeSearchNeedle = activeSearchNeedle,
              highlightBg = highlightBg,
              highlightFg = highlightFg,
              endingLeftBrush = endingLeftBrush,
              endingRightBrush = endingRightBrush,
              prevChapter = prevChapter,
              nextChapter = nextChapter,
              chapterNumbers = chapterNumbers,
              cachedIds = cachedIds,
              upcomingLabel = upcomingLabel,
              reducedMotion = reducedMotion,
              onOpenParagraphActions = onOpenParagraphActions,
              onToggleBookmark = onToggleBookmark,
              onOpenLightbox = onOpenLightbox,
              onOpenNextChapter = onOpenNextChapter,
              onOpenPrevChapter = onOpenPrevChapter,
              onBackToToc = onBackToToc,
            )
          }
        },
        modifier = Modifier.fillMaxSize(),
      )

      if (pages.isEmpty()) {
        ExpressiveLoadingIndicator(size = 40.dp)
      }
    }

    // Persistent compact Book Navigation & Page Scrubber Bar (yields bottom space when Search bar is open)
    if (!searchOpen) {
      BookBottomDock(
        currentPageIndex = safePageIndex,
        totalPages = totalPages,
        totalWords = words,
        readingWpm = prefs.readingWpm,
        sectionMarkers = pageSectionMarkers,
        preScrubPage = preScrubPage,
        hasPrevChapter = prevChapter != null,
        hasNextChapter = nextChapter != null,
        reducedMotion = reducedMotion,
        onPrevPage = { curlController.turnPrev() },
        onNextPage = { curlController.turnNext() },
        onRememberAnchor = onRememberScrubAnchor,
        onScrubToPage = onScrubPage,
        onReturnToAnchor = onReturnToAnchor,
        onQuickCycleTheme = onQuickCycleTheme,
      )
    } else {
      Spacer(
        modifier = Modifier
          .navigationBarsPadding()
          .height(74.dp),
      )
    }
  }
}

@Composable
private fun BookPageSurface(
  page: BookPage,
  totalPages: Int,
  isReverseSide: Boolean,
  eyebrow: String,
  title: String,
  japanese: String,
  kindPrefix: String,
  words: Int,
  readingWpm: Int,
  classifiedParagraphs: List<ClassifiedParagraph>,
  bookmarkedIndices: Set<Int>,
  baseParagraphStyle: TextStyle,
  indentedParagraphStyle: TextStyle,
  fontSizeSp: Float,
  paragraphGapDp: Dp,
  horizPadDp: Dp,
  gutterExtraDp: Dp,
  onSurfaceColor: Color,
  accentColor: Color,
  activeSearchNeedle: String,
  highlightBg: Color,
  highlightFg: Color,
  endingLeftBrush: Brush,
  endingRightBrush: Brush,
  prevChapter: ChapterMeta?,
  nextChapter: ChapterMeta?,
  chapterNumbers: Map<String, Int?>,
  cachedIds: Set<String>,
  upcomingLabel: String?,
  reducedMotion: Boolean,
  onOpenParagraphActions: (Int) -> Unit,
  onToggleBookmark: (Int, String) -> Unit,
  onOpenLightbox: (ChapterImageSpec, ImageBitmap) -> Unit,
  onOpenNextChapter: () -> Unit,
  onOpenPrevChapter: () -> Unit,
  onBackToToc: () -> Unit,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val startPad = if (isReverseSide) horizPadDp else horizPadDp + gutterExtraDp
  val endPad = if (isReverseSide) horizPadDp + gutterExtraDp else horizPadDp
  val reverseAlpha = if (isReverseSide) 0.78f else 1f
  val containerHighlight = MaterialTheme.colorScheme.primaryContainer

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(start = startPad, end = endPad)
      .graphicsLayer { alpha = reverseAlpha },
  ) {
    // Subtle book running header (like a real published novel)
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(BookRunningHeaderHeight),
      contentAlignment = if (isReverseSide) Alignment.BottomStart else Alignment.BottomEnd,
    ) {
      if (page.pageIndex > 0) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = KasaneruSerifFontFamily,
            fontSize = 10.sp,
            fontStyle = FontStyle.Italic,
          ),
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Spacer(Modifier.height(BookContentVerticalPadding))

    // Main paginated page content
    Column(
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(paragraphGapDp),
    ) {
      page.blocks.forEach { block ->
        when (block) {
          is BookPageBlock.ChapterHeader -> {
            BookChapterHeader(
              eyebrow = eyebrow,
              title = title,
              japanese = japanese,
              kindPrefix = kindPrefix,
              words = words,
              readingWpm = readingWpm,
              onSurfaceColor = onSurfaceColor,
              reducedMotion = reducedMotion || isReverseSide,
            )
          }

          is BookPageBlock.SceneBreak -> {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(BookSceneBreakHeight)
                .clearAndSetSemantics {},
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "✳",
                color = accentColor,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
              )
            }
          }

          is BookPageBlock.SectionNumber -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(BookSectionNumberHeight)
                .semantics(mergeDescendants = true) { heading() },
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              HorizontalDivider(
                modifier = Modifier.width(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
              )
              Text(
                text = block.label,
                style = MaterialTheme.typography.headlineSmall,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 14.dp),
              )
              HorizontalDivider(
                modifier = Modifier.width(34.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
              )
            }
          }

          is BookPageBlock.EndingMarker -> {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(BookEndingMarkerHeight)
                .semantics(mergeDescendants = true) { heading() },
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(1.dp)
                  .background(endingLeftBrush),
              )
              Box(
                modifier = Modifier
                  .size(5.dp)
                  .graphicsLayer { rotationZ = 45f }
                  .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)),
              )
              Text(
                text = "КОНЕЦ",
                style = MaterialTheme.typography.titleLarge,
                letterSpacing = 6.sp,
                color = accentColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(start = 6.dp),
              )
              Box(
                modifier = Modifier
                  .size(5.dp)
                  .graphicsLayer { rotationZ = 45f }
                  .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)),
              )
              Box(
                modifier = Modifier
                  .weight(1f)
                  .height(1.dp)
                  .background(endingRightBrush),
              )
            }
          }

          is BookPageBlock.Illustration -> {
            val maxHeightDp = with(density) { block.maxHeightPx.toDp() }
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeightDp),
              contentAlignment = Alignment.Center,
            ) {
              ChapterIllustration(
                spec = block.spec,
                onOpenLightbox = { img ->
                  if (!isReverseSide) onOpenLightbox(block.spec, img)
                },
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          is BookPageBlock.ProseSlice -> {
            val para = classifiedParagraphs.getOrNull(block.paragraphIndex) ?: return@forEach
            val safeStart = block.startChar.coerceIn(0, para.baseFormatted.length)
            val safeEnd = block.endChar.coerceIn(safeStart, para.baseFormatted.length)
            val baseSlice = remember(para.baseFormatted, safeStart, safeEnd) {
              if (safeStart == 0 && safeEnd == para.baseFormatted.length) {
                para.baseFormatted
              } else {
                para.baseFormatted.subSequence(safeStart, safeEnd)
              }
            }
            val formatted = remember(baseSlice, activeSearchNeedle, highlightBg, highlightFg) {
              if (activeSearchNeedle.isNotEmpty()) {
                applyParagraphDecorations(
                  base = baseSlice,
                  highlightQuery = activeSearchNeedle,
                  highlightBackground = highlightBg,
                  highlightForeground = highlightFg,
                )
              } else {
                baseSlice
              }
            }
            val isBookmarked = !isReverseSide && block.paragraphIndex in bookmarkedIndices
            val textColor = if (para.isDialogue || isBookmarked) {
              onSurfaceColor
            } else {
              onSurfaceColor.copy(alpha = 0.88f)
            }
            val sliceStyle = if (block.useDropCap || !block.isFirstSlice) {
              baseParagraphStyle
            } else {
              indentedParagraphStyle
            }

            // Zero-height-impact bookmark decoration + long-press paragraph actions
            val sliceModifier = Modifier
              .fillMaxWidth()
              .then(
                if (isBookmarked) {
                  Modifier.drawBehind {
                    val padH = 6.dp.toPx()
                    val padV = 2.dp.toPx()
                    drawRoundRect(
                      color = containerHighlight.copy(alpha = 0.28f),
                      topLeft = Offset(-padH, -padV),
                      size = Size(size.width + padH * 2f, size.height + padV * 2f),
                      cornerRadius = CornerRadius(6.dp.toPx()),
                    )
                    drawRect(
                      color = accentColor,
                      topLeft = Offset(-padH, -padV),
                      size = Size(2.5.dp.toPx(), size.height + padV * 2f),
                    )
                  }
                } else {
                  Modifier
                },
              )
              .then(
                if (!isReverseSide) {
                  Modifier
                    .semantics(mergeDescendants = true) {
                      customActions = listOf(
                        CustomAccessibilityAction(
                          label = if (isBookmarked) "Удалить закладку" else "Добавить закладку",
                          action = {
                            onToggleBookmark(block.paragraphIndex, para.raw)
                            true
                          },
                        ),
                        CustomAccessibilityAction(
                          label = "Действия с абзацем",
                          action = {
                            onOpenParagraphActions(block.paragraphIndex)
                            true
                          },
                        ),
                      )
                    }
                    .pointerInput(block.paragraphIndex) {
                      detectTapGestures(
                        onLongPress = {
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          onOpenParagraphActions(block.paragraphIndex)
                        },
                      )
                    }
                } else {
                  Modifier
                },
              )

            if (block.useDropCap) {
              DropCapParagraph(
                text = formatted,
                textStyle = sliceStyle,
                textColor = textColor,
                accentColor = accentColor,
                fontSizeSp = fontSizeSp,
                modifier = sliceModifier,
              )
            } else {
              Text(
                text = formatted,
                style = sliceStyle,
                color = textColor,
                modifier = sliceModifier,
              )
            }
          }

          is BookPageBlock.ChapterFooter -> {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .semantics(mergeDescendants = true) { heading() },
              ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                  text = "КОНЕЦ ГЛАВЫ",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
              }

              if (nextChapter != null) {
                val nextNum = chapterNumbers[nextChapter.id]
                val nextEta = if (nextChapter.words > 0) {
                  " · ≈ ${minutesLabelRu(minutesForWords(nextChapter.words, readingWpm))}"
                } else ""
                val nextOffline = if (nextChapter.id in cachedIds) " · офлайн" else ""
                PagerCard(
                  direction = "Следующая · ${nextChapter.kindDisplay(nextNum)}$nextEta$nextOffline",
                  title = nextChapter.title,
                  isForward = true,
                  emphasized = true,
                  reducedMotion = reducedMotion || isReverseSide,
                  onClick = { if (!isReverseSide) onOpenNextChapter() },
                )
              } else {
                OutlinedCard(
                  modifier = Modifier.fillMaxWidth(),
                  shape = MaterialTheme.shapes.large,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                  ) {
                    Text(
                      text = "СЛЕДУЮЩАЯ ГЛАВА",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = upcomingLabel ?: "Скоро",
                      style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              if (prevChapter != null) {
                val prevNum = chapterNumbers[prevChapter.id]
                PagerCard(
                  direction = "Предыдущая · ${prevChapter.kindDisplay(prevNum)}",
                  title = prevChapter.title,
                  isForward = false,
                  emphasized = false,
                  reducedMotion = reducedMotion || isReverseSide,
                  onClick = { if (!isReverseSide) onOpenPrevChapter() },
                )
              } else {
                PagerCard(
                  direction = "Вернуться",
                  title = "К оглавлению",
                  isForward = false,
                  emphasized = false,
                  reducedMotion = reducedMotion || isReverseSide,
                  onClick = { if (!isReverseSide) onBackToToc() },
                )
              }
            }
          }
        }
      }
    }

    Spacer(Modifier.height(BookContentVerticalPadding))

    // Classic book page number folio printed at the bottom of the paper leaf
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(BookRunningFooterHeight)
        .clearAndSetSemantics {},
      contentAlignment = Alignment.TopCenter,
    ) {
      val pageNumText = if (totalPages > 0) "— ${page.pageIndex + 1} —" else ""
      Text(
        text = pageNumText,
        style = MaterialTheme.typography.labelSmall.copy(
          fontFamily = KasaneruSerifFontFamily,
          fontSize = 11.sp,
          letterSpacing = 1.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
      )
    }
  }
}

@Composable
private fun BookChapterHeader(
  eyebrow: String,
  title: String,
  japanese: String,
  kindPrefix: String,
  words: Int,
  readingWpm: Int,
  onSurfaceColor: Color,
  reducedMotion: Boolean,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 4.dp, bottom = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = eyebrow.uppercase(),
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.Center,
    )
    val titleStyle = if (title.length > 26) {
      KasaneruEmphasizedTypography.titleLarge
    } else {
      KasaneruEmphasizedTypography.headlineSmall
    }
    ChapterTitleText(
      title = title,
      style = titleStyle,
      color = onSurfaceColor,
      textAlign = TextAlign.Center,
      animate = !reducedMotion,
      variant = TitleEchoVariant.Header,
      settleOnEnter = false,
      modifier = Modifier.semantics { heading() },
    )
    if (japanese.isNotBlank()) {
      JapaneseTitleText(
        japanese = japanese,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 2.5.sp,
        textAlign = TextAlign.Center,
        animate = !reducedMotion,
        variant = TitleEchoVariant.Header,
        settleOnEnter = false,
      )
    }
    val metaLine = buildString {
      if (kindPrefix.isNotBlank()) append("$kindPrefix · ")
      append(minutesLabelRu(minutesForWords(words, readingWpm)))
      append(" · ${formatNumberRu(words)} ${pluralRu(words, "слово", "слова", "слов")}")
    }
    Text(
      text = metaLine,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(2.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier
        .fillMaxWidth(0.55f)
        .clearAndSetSemantics {},
    ) {
      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
      Text(text = "◇", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BookBottomDock(
  currentPageIndex: Int,
  totalPages: Int,
  totalWords: Int,
  readingWpm: Int,
  sectionMarkers: List<BookPageSectionMarker>,
  preScrubPage: Int,
  hasPrevChapter: Boolean,
  hasNextChapter: Boolean,
  reducedMotion: Boolean,
  onPrevPage: () -> Unit,
  onNextPage: () -> Unit,
  onRememberAnchor: (Int) -> Unit,
  onScrubToPage: (Int) -> Unit,
  onReturnToAnchor: () -> Unit,
  onQuickCycleTheme: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val maxPage = (totalPages - 1).coerceAtLeast(1)
  var dragging by remember { mutableStateOf(false) }
  val sliderState = remember(maxPage) {
    SliderState(
      currentPageIndex.toFloat().coerceIn(0f, maxPage.toFloat()),
      0,
      0f..maxPage.toFloat(),
    )
  }
  LaunchedEffect(currentPageIndex, dragging, maxPage) {
    if (!dragging) {
      sliderState.value = currentPageIndex.toFloat().coerceIn(0f, maxPage.toFloat())
    }
  }

  val displayPage = if (dragging) {
    sliderState.value.roundToInt().coerceIn(0, (totalPages - 1).coerceAtLeast(0))
  } else {
    currentPageIndex
  }
  val progress = bookProgressForPage(displayPage, totalPages)
  val statusLabel = remember(progress, totalWords, readingWpm) {
    formatReadingStatus(progress, totalWords, readingWpm).second
  }
  val activeSection = remember(sectionMarkers, displayPage) {
    sectionMarkers.lastOrNull { it.pageIndex <= displayPage }
  }
  val showReturnAction = preScrubPage >= 0 && preScrubPage != currentPageIndex
  val fastFade = KasaneruMotion.fastEffects<Float>(reducedMotion)

  var lastHapticSectionPage by remember { mutableIntStateOf(-1) }
  LaunchedEffect(dragging, activeSection?.pageIndex) {
    val secPage = activeSection?.pageIndex ?: -1
    if (dragging && secPage != lastHapticSectionPage) {
      lastHapticSectionPage = secPage
      if (secPage >= 0) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    } else if (!dragging) {
      lastHapticSectionPage = secPage
    }
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
      .padding(horizontal = 12.dp, vertical = 8.dp),
    contentAlignment = Alignment.Center,
  ) {
    LiquidGlassIsland(
      shape = RoundedCornerShape(24.dp),
      elevation = 6.dp,
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        // Status row: Page counter + section + ETA + quick Return or Theme button
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .defaultMinSize(minHeight = 32.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          val pageSummary = buildString {
            if (activeSection != null) append("Раздел ${activeSection.label} · ")
            if (totalPages > 0) append("Стр. ${displayPage + 1} из $totalPages · ")
            append(statusLabel)
          }
          Text(
            text = pageSummary,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )

          AnimatedContent(
            targetState = showReturnAction,
            transitionSpec = {
              fadeIn(animationSpec = fastFade) togetherWith fadeOut(animationSpec = fastFade)
            },
            label = "bookReturnActionTransition",
          ) { canReturn ->
            if (canReturn) {
              TextButton(
                onClick = onReturnToAnchor,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp),
              ) {
                Text("Назад", style = KasaneruEmphasizedTypography.labelMedium)
              }
            } else {
              IconButton(
                onClick = {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onQuickCycleTheme()
                },
                modifier = Modifier.size(32.dp),
              ) {
                Icon(
                  imageVector = KasaneruIcons.Contrast,
                  contentDescription = "Быстро сменить тему оформления",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }

        // Page turn arrows + interactive scrubber slider with section ticks
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          val canGoPrev = currentPageIndex > 0 || hasPrevChapter
          IconButton(
            onClick = onPrevPage,
            enabled = canGoPrev,
            modifier = Modifier.size(38.dp),
          ) {
            Icon(
              imageVector = KasaneruIcons.ChevronLeft,
              contentDescription = if (currentPageIndex > 0) "Предыдущая страница" else "Предыдущая глава",
              tint = if (canGoPrev) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
              modifier = Modifier.size(22.dp),
            )
          }

          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Slider(
              state = sliderState,
              enabled = totalPages > 1,
              colors = SliderDefaults.colors(
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
              ),
              onValueChange = { v ->
                if (!dragging) {
                  dragging = true
                  onRememberAnchor(currentPageIndex)
                }
                sliderState.value = v
                val target = v.roundToInt().coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                onScrubToPage(target)
              },
              onValueChangeFinished = {
                val target = sliderState.value.roundToInt().coerceIn(0, (totalPages - 1).coerceAtLeast(0))
                onScrubToPage(target)
                dragging = false
              },
              modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Переход по страницам главы" },
            )

            if (sectionMarkers.isNotEmpty() && totalPages > 1) {
              val tickColor = MaterialTheme.colorScheme.onPrimaryContainer
              val tickActiveColor = MaterialTheme.colorScheme.primary
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(12.dp)
                  .padding(horizontal = 10.dp)
                  .align(Alignment.BottomCenter),
              ) {
                val trackW = size.width
                val yCenter = size.height * 0.55f
                sectionMarkers.forEach { marker ->
                  val frac = (marker.pageIndex.toFloat() / (totalPages - 1).toFloat()).coerceIn(0f, 1f)
                  val isCurrent = activeSection?.pageIndex == marker.pageIndex
                  drawCircle(
                    color = if (isCurrent) tickActiveColor else tickColor.copy(alpha = 0.52f),
                    radius = if (isCurrent) 2.8.dp.toPx() else 1.9.dp.toPx(),
                    center = Offset(trackW * frac, yCenter),
                  )
                }
              }
            }
          }

          val canGoNext = (totalPages > 0 && currentPageIndex < totalPages - 1) || hasNextChapter
          IconButton(
            onClick = onNextPage,
            enabled = canGoNext,
            modifier = Modifier.size(38.dp),
          ) {
            Icon(
              imageVector = KasaneruIcons.ChevronRight,
              contentDescription = if (currentPageIndex < totalPages - 1) "Следующая страница" else "Следующая глава",
              tint = if (canGoNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }
    }
  }
}
