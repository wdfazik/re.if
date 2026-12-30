package dev.wdfazik.kasaneru.ui.reader

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text as semanticsText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextIndent
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import dev.wdfazik.kasaneru.data.CatalogResponse
import dev.wdfazik.kasaneru.data.ChapterImageSpec
import dev.wdfazik.kasaneru.data.ChapterMeta
import dev.wdfazik.kasaneru.data.ChapterProgress
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.IllustrationCache
import dev.wdfazik.kasaneru.data.IllustrationLoadResult
import dev.wdfazik.kasaneru.data.ParagraphBookmark
import dev.wdfazik.kasaneru.data.ReaderPrefs
import dev.wdfazik.kasaneru.data.ReadingMode
import dev.wdfazik.kasaneru.data.TitleEchoVariant
import dev.wdfazik.kasaneru.data.computeChapterNumbers
import dev.wdfazik.kasaneru.data.countWords
import dev.wdfazik.kasaneru.data.extractSectionNumber
import dev.wdfazik.kasaneru.data.formatChapterTitle
import dev.wdfazik.kasaneru.data.formatNumberRu
import dev.wdfazik.kasaneru.data.isDialogue
import dev.wdfazik.kasaneru.data.isEndingMarker
import dev.wdfazik.kasaneru.data.isSceneBreak
import dev.wdfazik.kasaneru.data.isSectionNumber
import dev.wdfazik.kasaneru.data.minutesForWords
import dev.wdfazik.kasaneru.data.minutesLabelRu
import dev.wdfazik.kasaneru.data.applyParagraphDecorations
import dev.wdfazik.kasaneru.data.parseBaseInlineFormatting
import dev.wdfazik.kasaneru.data.parseImageLine
import dev.wdfazik.kasaneru.data.pluralRu
import dev.wdfazik.kasaneru.ui.LocalVolumeKeyController
import dev.wdfazik.kasaneru.ui.ReaderUiState
import dev.wdfazik.kasaneru.ui.components.ChapterTitleText
import dev.wdfazik.kasaneru.ui.components.ExpressiveLoadingIndicator
import dev.wdfazik.kasaneru.ui.components.JapaneseTitleText
import dev.wdfazik.kasaneru.ui.components.KasaneruIcons
import dev.wdfazik.kasaneru.ui.components.LiquidGlassIsland
import dev.wdfazik.kasaneru.ui.components.QuoteCardSheet
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import dev.wdfazik.kasaneru.ui.theme.KasaneruExtendedShapes
import dev.wdfazik.kasaneru.ui.theme.KasaneruMotion
import dev.wdfazik.kasaneru.ui.theme.KasaneruSerifFontFamily
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion
import dev.wdfazik.kasaneru.ui.theme.LocalTitleEchoColor
import dev.wdfazik.kasaneru.ui.theme.readerFontFamily
import dev.wdfazik.kasaneru.ui.theme.rememberExpressivePressShape
import dev.wdfazik.kasaneru.ui.theme.rememberExpressiveSelectableShape
import dev.wdfazik.kasaneru.ui.theme.rememberPressProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private val ReaderMaxMeasure = 680.dp

private enum class ReaderBodyState {
  LOADING,
  ERROR,
  READY,
}

private fun shareQuote(context: Context, route: IfRoute, quote: String, chapterTitle: String) {
  val text = "«${quote.trim()}»\n— Re:Zero · ${route.tagEn}, $chapterTitle"
  val intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, text)
  }
  runCatching {
    context.startActivity(Intent.createChooser(intent, "Поделиться цитатой"))
  }
}

internal fun formatReadingStatus(progress: Float, totalWords: Int, wpm: Int = 200): Pair<Int, String> {
  val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
  val pctInt = (safeProgress * 100f).roundToInt().coerceIn(0, 100)
  val remainingWords = ((1f - safeProgress) * totalWords.coerceAtLeast(0)).roundToInt().coerceAtLeast(0)
  val safeWpm = wpm.coerceIn(100, 500)
  val remainingMin = if (remainingWords < 40) 0 else max(1, (remainingWords / safeWpm.toDouble()).roundToInt())
  val label = if (pctInt >= 99 || remainingMin == 0) {
    "$pctInt% · конец главы"
  } else {
    "$pctInt% · осталось ≈ $remainingMin мин"
  }
  return pctInt to label
}

@Composable
private fun rememberSmoothReadingProgress(
  listState: LazyListState,
  totalParagraphs: Int,
): State<Float> = remember(listState, totalParagraphs) {
  derivedStateOf {
    if (totalParagraphs <= 0) return@derivedStateOf 0f
    val info = listState.layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return@derivedStateOf 0f
    if (!listState.canScrollBackward) return@derivedStateOf 0f
    val scrolledPastTop = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 64
    if (!listState.canScrollForward && scrolledPastTop) return@derivedStateOf 1f

    val lastParagraphIndex = totalParagraphs
    val lastParaVisible = visible.asReversed().firstOrNull { it.index == lastParagraphIndex }
    val viewportEnd = info.viewportEndOffset
    if (scrolledPastTop && lastParaVisible != null && lastParaVisible.offset + lastParaVisible.size <= viewportEnd) {
      return@derivedStateOf 1f
    }

    val first = visible.first()
    val last = visible.last()

    val firstScrolledPx = (-first.offset).coerceAtLeast(0).toFloat()
    val topFractional = first.index + (firstScrolledPx / first.size.coerceAtLeast(1)).coerceIn(0f, 1f)

    val lastVisiblePx = (viewportEnd - last.offset).coerceIn(0, last.size).toFloat()
    val bottomFractional = (last.index + (lastVisiblePx / last.size.coerceAtLeast(1)).coerceIn(0f, 1f))
      .coerceAtMost((lastParagraphIndex + 1).toFloat())

    val visibleSpan = (bottomFractional - topFractional).coerceAtLeast(0.5f)
    val scrollableSpan = ((lastParagraphIndex + 1).toFloat() - visibleSpan).coerceAtLeast(0.001f)

    (topFractional / scrollableSpan).coerceIn(0f, 1f)
  }
}

@Composable
private fun BottomReadingStatusBar(
  progressProvider: () -> Float,
  totalWords: Int,
  readingWpm: Int,
  onShowChrome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pctInt by remember(progressProvider) {
    derivedStateOf {
      val p = progressProvider()
      if (p.isFinite()) (p.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100) else 0
    }
  }
  val statusLabel = remember(pctInt, totalWords, readingWpm) {
    formatReadingStatus(pctInt / 100f, totalWords, readingWpm).second
  }

  Column(
    modifier = modifier
      .fillMaxWidth()
      .background(MaterialTheme.colorScheme.surface)
      .clickable(
        onClickLabel = "Показать панель чтения",
        onClick = onShowChrome,
      )
      .navigationBarsPadding()
      .semantics(mergeDescendants = true) {
        contentDescription = "Прогресс чтения: $statusLabel. Нажмите, чтобы показать панель управления."
      },
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    LinearProgressIndicator(
      progress = progressProvider,
      modifier = Modifier
        .fillMaxWidth()
        .height(2.5.dp)
        .clearAndSetSemantics {},
      color = MaterialTheme.colorScheme.primary,
      trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
      strokeCap = StrokeCap.Butt,
      gapSize = 0.dp,
      drawStopIndicator = {},
    )
    Row(
      modifier = Modifier
        .widthIn(max = ReaderMaxMeasure)
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.End,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = statusLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun ReaderScreen(
  chapterId: String,
  jumpToParagraph: Int,
  initialSearchQuery: String = "",
  state: ReaderUiState,
  catalog: CatalogResponse?,
  progressMapProvider: () -> Map<String, ChapterProgress> = { emptyMap() },
  cachedIds: Set<String> = emptySet(),
  prefs: ReaderPrefs,
  chapterBookmarks: List<ParagraphBookmark>,
  isOverlayOpen: Boolean,
  events: SharedFlow<String>,
  onLoadChapter: (String, Boolean) -> Unit,
  onPrefetchChapter: (ChapterMeta) -> Unit = {},
  onSaveProgress: (String, Float, Int, Int) -> Unit,
  onResetProgress: (String) -> Unit,
  onToggleBookmark: (chapterId: String, chapterTitle: String, paragraphIndex: Int, paragraphText: String) -> Unit,
  onUpdateBookmarkNote: (chapterId: String, chapterTitle: String, paragraphIndex: Int, paragraphText: String, note: String) -> Unit = { _, _, _, _, _ -> },
  onRemoveBookmark: (chapterId: String, paragraphIndex: Int) -> Unit,
  onRestoreBookmark: (ParagraphBookmark) -> Unit,
  onQuickCycleTheme: () -> Unit = {},
  onSetReadingMode: (ReadingMode) -> Unit = {},
  onUpdateAutoScrollSpeed: (Float) -> Unit = {},
  onBack: () -> Unit,
  onOpenChapter: (String) -> Unit,
  ostEnabled: Boolean = false,
  ostPlaying: Boolean = false,
  onOpenOstSettings: () -> Unit = {},
  onVisibleParagraphChanged: (chapterId: String, paragraphIndex: Int) -> Unit = { _, _ -> },
  onOpenSettings: () -> Unit,
) {
  val context = LocalContext.current
  val view = LocalView.current
  val haptics = LocalHapticFeedback.current
  val reducedMotion = LocalReducedMotion.current
  val volumeController = LocalVolumeKeyController.current
  val keyboardController = LocalSoftwareKeyboardController.current
  val searchFocusRequester = remember { FocusRequester() }
  val touchExplorationEnabled = remember(context) {
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    am?.isTouchExplorationEnabled == true
  }
  val listState = rememberSaveable(chapterId, saver = LazyListState.Saver) { LazyListState() }
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  val isBookMode = prefs.readingMode == ReadingMode.BOOK
  var chromeVisible by rememberSaveable(chapterId) { mutableStateOf(true) }
  val effectiveChromeVisible = if (isBookMode) true else chromeVisible
  var restoredKey by rememberSaveable { mutableStateOf<String?>(null) }
  var explicitlyCompleted by remember(chapterId) { mutableStateOf(false) }
  var showBookmarksSheet by rememberSaveable { mutableStateOf(false) }
  var showTocSheet by rememberSaveable { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var preScrubAnchor by remember { mutableIntStateOf(-1) }
  val scrubChannel = remember(chapterId) { Channel<Int>(Channel.CONFLATED) }
  var selectedParagraphIndex by remember { mutableStateOf<Int?>(null) }
  var lightboxImage by remember { mutableStateOf<Pair<ChapterImageSpec, ImageBitmap>?>(null) }
  var quoteCardText by remember { mutableStateOf<String?>(null) }
  var autoScrollActive by remember(chapterId) { mutableStateOf(false) }
  var autoScrollPlaying by remember(chapterId) { mutableStateOf(false) }

  // Book mode state (pages, current page, anchor paragraph for re-pagination & mode switches)
  var bookPages by remember(chapterId) { mutableStateOf<List<BookPage>>(emptyList()) }
  var bookPageIndex by rememberSaveable(chapterId) { mutableIntStateOf(0) }
  var bookPreScrubPage by remember(chapterId) { mutableIntStateOf(-1) }
  var bookAnchorParagraph by remember(chapterId) { mutableIntStateOf(-1) }
  val bookCurlController = remember(chapterId) { BookCurlController() }
  var previousReadingMode by remember(chapterId) { mutableStateOf(prefs.readingMode) }

  LaunchedEffect(scrubChannel, listState) {
    var lastScrolled = -1
    scrubChannel.receiveAsFlow().collect { targetItem ->
      if (targetItem != lastScrolled) {
        lastScrolled = targetItem
        listState.scrollToItem(targetItem, 0)
      }
    }
  }

  // In-chapter search state (bridged from Home full-text search when initialSearchQuery is provided)
  var searchOpen by rememberSaveable(chapterId, initialSearchQuery) {
    mutableStateOf(initialSearchQuery.isNotBlank())
  }
  var inChapterQuery by rememberSaveable(chapterId, initialSearchQuery) {
    mutableStateOf(initialSearchQuery)
  }
  var activeMatchIndex by remember(chapterId, inChapterQuery) { mutableIntStateOf(0) }

  val bookmarksByIndex = remember(chapterBookmarks) {
    chapterBookmarks.associateBy { it.paragraphIndex }
  }
  val bookmarkedIndices = remember(bookmarksByIndex) { bookmarksByIndex.keys }

  DisposableEffect(prefs.keepScreenOn, autoScrollPlaying) {
    val previous = view.keepScreenOn
    if (prefs.keepScreenOn || autoScrollPlaying) {
      view.keepScreenOn = true
    }
    onDispose {
      view.keepScreenOn = previous
    }
  }

  // In-reader brightness override (automatically restores system brightness on exit)
  DisposableEffect(prefs.readerBrightness) {
    val window = (view.context as? ComponentActivity)?.window
    val previousBrightness = window?.attributes?.screenBrightness
      ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    if (window != null) {
      val params = window.attributes
      params.screenBrightness = if (prefs.readerBrightness < 0f) {
        WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
      } else {
        prefs.readerBrightness.coerceIn(0.02f, 1f)
      }
      window.attributes = params
    }
    onDispose {
      if (window != null) {
        val params = window.attributes
        params.screenBrightness = previousBrightness
        window.attributes = params
      }
    }
  }

  // Stop auto-scroll and keep top chrome visible whenever entering Book mode
  LaunchedEffect(isBookMode) {
    if (isBookMode) {
      chromeVisible = true
      autoScrollActive = false
      autoScrollPlaying = false
    }
  }

  // Hands-free auto-scroll loop using frame-accurate delta scrolling (Scroll mode only)
  val latestAutoScrollSpeed by rememberUpdatedState(prefs.autoScrollSpeedPxPerSec)
  val autoScrollBlocked = isBookMode || isOverlayOpen || showBookmarksSheet || showTocSheet ||
    selectedParagraphIndex != null || lightboxImage != null || quoteCardText != null
  LaunchedEffect(autoScrollActive, autoScrollPlaying, autoScrollBlocked) {
    if (!autoScrollActive || !autoScrollPlaying || autoScrollBlocked) return@LaunchedEffect
    var lastFrameNanos = 0L
    while (true) {
      val deltaPx = withFrameNanos { frameNanos ->
        val dt = if (lastFrameNanos == 0L) 0f else ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
        lastFrameNanos = frameNanos
        latestAutoScrollSpeed * dt
      }
      if (!listState.canScrollForward) {
        autoScrollPlaying = false
        break
      }
      if (!listState.isScrollInProgress && deltaPx > 0f) {
        listState.dispatchRawDelta(deltaPx)
      }
    }
  }

  // True immersive fullscreen mode when enabled and reader chrome is hidden (Scroll mode only)
  DisposableEffect(prefs.immersiveMode, effectiveChromeVisible, isBookMode) {
    val window = (view.context as? ComponentActivity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    if (controller != null) {
      controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
      if (!isBookMode && prefs.immersiveMode && !effectiveChromeVisible) {
        controller.hide(WindowInsetsCompat.Type.systemBars())
      } else {
        controller.show(WindowInsetsCompat.Type.systemBars())
      }
    }
    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
    }
  }

  val scrollByPage = remember(listState, reducedMotion, scope, isBookMode, bookCurlController) {
    { forward: Boolean ->
      if (isBookMode) {
        if (forward) bookCurlController.turnNext() else bookCurlController.turnPrev()
      } else {
        val viewportPx = (listState.layoutInfo.viewportEndOffset - listState.layoutInfo.viewportStartOffset)
          .coerceAtLeast(300)
        val delta = viewportPx * 0.84f * if (forward) 1f else -1f
        chromeVisible = false
        scope.launch {
          listState.animateScrollBy(
            value = delta,
            animationSpec = if (reducedMotion) snap() else KasaneruMotion.standardDefaultSpatial(),
          )
        }
      }
    }
  }

  // Volume key one-handed page scrolling (M3 Expressive Level-3 override: Standard spatial spring)
  val shouldInterceptVolume = prefs.volumeKeyPaging && !isOverlayOpen && !showBookmarksSheet && !showTocSheet && selectedParagraphIndex == null && lightboxImage == null && quoteCardText == null
  DisposableEffect(shouldInterceptVolume, scrollByPage) {
    if (shouldInterceptVolume) {
      volumeController.onVolumePage = { forward ->
        scrollByPage(forward)
        true
      }
    } else {
      volumeController.onVolumePage = null
    }
    onDispose {
      volumeController.onVolumePage = null
    }
  }

  LaunchedEffect(events) {
    events.collect { msg -> snackbarHostState.showSnackbar(msg) }
  }

  LaunchedEffect(chapterId, prefs.activeRoute, prefs.activeBaseUrl) {
    preScrubAnchor = -1
    onLoadChapter(chapterId, false)
  }

  LaunchedEffect(searchOpen) {
    if (searchOpen) {
      runCatching {
        searchFocusRequester.requestFocus()
        keyboardController?.show()
      }
    }
  }

  BackHandler(enabled = searchOpen) {
    keyboardController?.hide()
    searchOpen = false
    inChapterQuery = ""
  }

  val classifiedParagraphs by produceState<List<ClassifiedParagraph>>(
    initialValue = emptyList(),
    key1 = state.chapterId,
    key2 = state.paragraphs,
  ) {
    if (state.chapterId != chapterId || state.paragraphs.isEmpty()) {
      value = emptyList()
      return@produceState
    }
    val source = state.paragraphs
    value = withContext(Dispatchers.Default) {
      source.map { line ->
        val sceneBreak = isSceneBreak(line)
        val sectionNumMatch = !sceneBreak && isSectionNumber(line)
        val endingMatch = !sceneBreak && !sectionNumMatch && isEndingMarker(line)
        val imageSpec = if (!sceneBreak && !sectionNumMatch && !endingMatch) parseImageLine(line) else null
        val itemType = when {
          sceneBreak -> ReaderItemType.SCENE_BREAK
          sectionNumMatch -> ReaderItemType.SECTION_NUMBER
          endingMatch -> ReaderItemType.ENDING_MARKER
          imageSpec != null -> ReaderItemType.IMAGE
          else -> ReaderItemType.PROSE
        }
        val baseFormatted = if (itemType == ReaderItemType.PROSE) {
          parseBaseInlineFormatting(line)
        } else {
          AnnotatedString(line)
        }
        ClassifiedParagraph(
          raw = line,
          plainText = baseFormatted.text,
          baseFormatted = baseFormatted,
          itemType = itemType,
          image = imageSpec,
          sectionNumber = if (sectionNumMatch) extractSectionNumber(line) else "",
          isDialogue = itemType == ReaderItemType.PROSE && isDialogue(line),
        )
      }
    }
  }

  val isReadyForChapter = !state.isLoading && state.chapterId == chapterId && classifiedParagraphs.isNotEmpty()
  val totalParagraphs = classifiedParagraphs.size
  val readingProgressState = rememberSmoothReadingProgress(listState, totalParagraphs)

  // Notify OST manager of the current visible paragraph only when Greed OST is active
  val latestOnVisibleParagraphChanged by rememberUpdatedState(onVisibleParagraphChanged)
  LaunchedEffect(chapterId, isReadyForChapter, isBookMode, listState, ostEnabled, prefs.activeRoute) {
    if (!isReadyForChapter || !ostEnabled || prefs.activeRoute != IfRoute.GREED) return@LaunchedEffect
    if (isBookMode) {
      snapshotFlow {
        bookPages.getOrNull(bookPageIndex)?.firstParagraphIndex ?: 0
      }.distinctUntilChanged().collect { paraIdx ->
        latestOnVisibleParagraphChanged(chapterId, paraIdx)
      }
    } else {
      snapshotFlow {
        val info = listState.layoutInfo
        val triggerY = (info.viewportEndOffset - info.viewportStartOffset) * 0.35f
        val visible = info.visibleItemsInfo
        val picked = visible.lastOrNull { it.offset <= triggerY } ?: visible.firstOrNull()
        ((picked?.index ?: 1) - 1).coerceAtLeast(0)
      }.distinctUntilChanged().collect { paraIdx ->
        latestOnVisibleParagraphChanged(chapterId, paraIdx)
      }
    }
  }

  val sectionMarkers = remember(classifiedParagraphs) {
    classifiedParagraphs.mapIndexedNotNull { idx, p ->
      if (p.isSectionNumber) ChapterSectionMarker(label = p.sectionNumber, itemIndex = idx + 1) else null
    }
  }

  val searchMatchParagraphs = remember(classifiedParagraphs, inChapterQuery, searchOpen) {
    val needle = inChapterQuery.trim()
    if (!searchOpen || needle.length < 2) emptyList()
    else classifiedParagraphs.mapIndexedNotNull { idx, p ->
      if (!p.isSceneBreak && !p.isSectionNumber && !p.isEndingMarker && p.image == null &&
        p.plainText.contains(needle, ignoreCase = true)
      ) idx else null
    }
  }

  val jumpToSearchMatch = remember(listState, totalParagraphs, reducedMotion, scope, isBookMode) {
    { paragraphIdx: Int ->
      if (isBookMode) {
        if (bookPreScrubPage < 0) bookPreScrubPage = bookPageIndex
        bookAnchorParagraph = paragraphIdx
        if (bookPages.isNotEmpty()) {
          bookPageIndex = findPageForParagraph(bookPages, paragraphIdx)
        }
      } else {
        if (preScrubAnchor < 0) preScrubAnchor = listState.firstVisibleItemIndex
        val targetItem = (paragraphIdx + 1).coerceIn(1, totalParagraphs.coerceAtLeast(1))
        scope.launch {
          if (reducedMotion) {
            listState.scrollToItem(targetItem, 0)
          } else {
            listState.animateScrollToItem(targetItem, 0)
          }
        }
      }
    }
  }

  val latestSearchOpen by rememberUpdatedState(searchOpen)
  val hideChromeNestedScroll = remember(touchExplorationEnabled) {
    object : NestedScrollConnection {
      private var downwardAcc = 0f
      override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
      ): Offset {
        if (touchExplorationEnabled || latestSearchOpen) {
          downwardAcc = 0f
          return Offset.Zero
        }
        if (consumed.y < -2f) {
          downwardAcc += -consumed.y
          if (downwardAcc > 56f && chromeVisible) {
            chromeVisible = false
            downwardAcc = 0f
          }
        } else if (consumed.y > 4f) {
          downwardAcc = 0f
        }
        return Offset.Zero
      }
    }
  }

  // Restore scroll position or jump directly to a bookmarked / searched paragraph
  val sessionKey = "$chapterId:$jumpToParagraph:$initialSearchQuery"
  var progressSaveUnlocked by remember(sessionKey) {
    mutableStateOf(jumpToParagraph < 0 && initialSearchQuery.isBlank())
  }
  LaunchedEffect(listState, sessionKey) {
    if (!progressSaveUnlocked) {
      snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
        if (scrolling) progressSaveUnlocked = true
      }
    }
  }
  LaunchedEffect(searchOpen, searchMatchParagraphs) {
    if (searchOpen && searchMatchParagraphs.isNotEmpty() && inChapterQuery.trim().length >= 2) {
      activeMatchIndex = 0
      jumpToSearchMatch(searchMatchParagraphs.first())
    }
  }
  // Preserve exact paragraph position when switching between Scroll and Book modes mid-chapter
  LaunchedEffect(prefs.readingMode, isReadyForChapter) {
    if (!isReadyForChapter) return@LaunchedEffect
    val prev = previousReadingMode
    if (prev == prefs.readingMode) return@LaunchedEffect
    previousReadingMode = prefs.readingMode
    if (prefs.readingMode == ReadingMode.BOOK) {
      val scrollPara = (listState.firstVisibleItemIndex - 1).coerceAtLeast(0)
      bookAnchorParagraph = scrollPara
      if (bookPages.isNotEmpty()) {
        bookPageIndex = findPageForParagraph(bookPages, scrollPara)
      }
    } else {
      val bookPara = bookPages.getOrNull(bookPageIndex)?.firstParagraphIndex
        ?: bookAnchorParagraph.coerceAtLeast(0)
      val targetItem = if (bookPageIndex == 0) 0 else (bookPara + 1).coerceIn(0, totalParagraphs)
      listState.scrollToItem(targetItem, 0)
    }
  }

  LaunchedEffect(isReadyForChapter, sessionKey, isBookMode, bookPages.isNotEmpty()) {
    if (!isReadyForChapter || restoredKey == sessionKey) return@LaunchedEffect
    if (isBookMode && bookPages.isEmpty()) return@LaunchedEffect

    restoredKey = sessionKey
    if (isBookMode) {
      if (jumpToParagraph >= 0) {
        val prior = state.initialProgress
        val priorPage = if (prior != null && (prior.itemIndex > 0 || prior.pct > 0.02f)) {
          val p = if (prior.itemIndex > 0) {
            findPageForParagraph(bookPages, (prior.itemIndex - 1).coerceAtLeast(0))
          } else {
            (prior.pct * (bookPages.size - 1).coerceAtLeast(0)).roundToInt().coerceIn(0, bookPages.lastIndex)
          }
          bookPreScrubPage = p
          p
        } else -1
        bookAnchorParagraph = jumpToParagraph
        bookPageIndex = findPageForParagraph(bookPages, jumpToParagraph)
        if (prior != null && priorPage >= 0) {
          val pctInt = (prior.pct * 100).roundToInt().coerceIn(1, 100)
          val result = snackbarHostState.showSnackbar(
            message = "Перешли к закладке",
            actionLabel = "К месту чтения ($pctInt%)",
            duration = SnackbarDuration.Short,
          )
          if (result == SnackbarResult.ActionPerformed) {
            bookPageIndex = priorPage
            bookAnchorParagraph = bookPages.getOrNull(priorPage)?.firstParagraphIndex ?: 0
            progressSaveUnlocked = true
          }
        }
      } else if (initialSearchQuery.isNotBlank() && searchMatchParagraphs.isNotEmpty()) {
        val prior = state.initialProgress
        if (prior != null && (prior.itemIndex > 0 || prior.pct > 0.02f)) {
          bookPreScrubPage = findPageForParagraph(bookPages, (prior.itemIndex - 1).coerceAtLeast(0))
        }
        activeMatchIndex = 0
        val targetPara = searchMatchParagraphs.first()
        bookAnchorParagraph = targetPara
        bookPageIndex = findPageForParagraph(bookPages, targetPara)
      } else {
        val saved = state.initialProgress
        if (saved != null && saved.pct < 0.98f && (saved.itemIndex > 0 || saved.pct > 0.02f)) {
          val targetPage = if (saved.itemIndex > 0) {
            findPageForParagraph(bookPages, (saved.itemIndex - 1).coerceAtLeast(0))
          } else {
            (saved.pct * (bookPages.size - 1).coerceAtLeast(0)).roundToInt().coerceIn(0, bookPages.lastIndex)
          }
          bookPageIndex = targetPage
          bookAnchorParagraph = bookPages.getOrNull(targetPage)?.firstParagraphIndex ?: 0
          val pctInt = (saved.pct * 100).roundToInt().coerceAtLeast(1)
          val result = snackbarHostState.showSnackbar(
            message = "Продолжаем с $pctInt%",
            actionLabel = "С начала",
            duration = SnackbarDuration.Short,
          )
          if (result == SnackbarResult.ActionPerformed) {
            onResetProgress(chapterId)
            bookPageIndex = 0
            bookAnchorParagraph = 0
          }
        } else {
          bookPageIndex = 0
          bookAnchorParagraph = 0
        }
      }
      return@LaunchedEffect
    }

    if (jumpToParagraph >= 0) {
      val prior = state.initialProgress
      if (prior != null && (prior.itemIndex > 0 || prior.pct > 0.02f)) {
        preScrubAnchor = prior.itemIndex.coerceIn(0, totalParagraphs)
      }
      val targetItem = (jumpToParagraph + 1).coerceIn(1, totalParagraphs)
      listState.scrollToItem(targetItem, 0)
      if (!touchExplorationEnabled) chromeVisible = false
      if (prior != null && prior.itemIndex > 0) {
        val pctInt = (prior.pct * 100).roundToInt().coerceIn(1, 100)
        val result = snackbarHostState.showSnackbar(
          message = "Перешли к закладке",
          actionLabel = "К месту чтения ($pctInt%)",
          duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
          listState.scrollToItem(prior.itemIndex.coerceIn(0, totalParagraphs), prior.itemOffset.coerceAtLeast(0))
          progressSaveUnlocked = true
        }
      }
    } else if (initialSearchQuery.isNotBlank() && searchMatchParagraphs.isNotEmpty()) {
      val prior = state.initialProgress
      if (prior != null && (prior.itemIndex > 0 || prior.pct > 0.02f)) {
        preScrubAnchor = prior.itemIndex.coerceIn(0, totalParagraphs)
      }
      activeMatchIndex = 0
      val targetItem = (searchMatchParagraphs.first() + 1).coerceIn(1, totalParagraphs)
      listState.scrollToItem(targetItem, 0)
      chromeVisible = true
    } else {
      val saved = state.initialProgress
      if (saved != null && saved.pct < 0.98f && (saved.itemIndex > 0 || saved.itemOffset > 0)) {
        val targetIndex = saved.itemIndex.coerceIn(0, totalParagraphs)
        listState.scrollToItem(targetIndex, saved.itemOffset.coerceAtLeast(0))
        if (!touchExplorationEnabled) chromeVisible = false
        val pctInt = (saved.pct * 100).roundToInt().coerceAtLeast(1)
        val result = snackbarHostState.showSnackbar(
          message = "Продолжаем с $pctInt%",
          actionLabel = "С начала",
          duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) {
          onResetProgress(chapterId)
          listState.scrollToItem(0, 0)
        }
      } else {
        listState.scrollToItem(0, 0)
      }
    }
  }

  val latestSaveProgress by rememberUpdatedState(onSaveProgress)
  val latestProgressSaveUnlocked by rememberUpdatedState(progressSaveUnlocked)
  val flushProgressNow = remember(chapterId, sessionKey, listState, readingProgressState, isBookMode) {
    {
      if (!explicitlyCompleted && latestProgressSaveUnlocked && restoredKey == sessionKey) {
        if (isBookMode) {
          val pagesNow = bookPages
          if (pagesNow.isNotEmpty()) {
            val safeIdx = bookPageIndex.coerceIn(0, pagesNow.lastIndex)
            val pct = bookProgressForPage(safeIdx, pagesNow.size)
            val itemIdx = if (safeIdx == 0) 0 else (pagesNow[safeIdx].firstParagraphIndex + 1)
            latestSaveProgress(chapterId, pct, itemIdx, 0)
          }
        } else if (listState.layoutInfo.totalItemsCount > 1) {
          latestSaveProgress(
            chapterId,
            readingProgressState.value,
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset,
          )
        }
      }
    }
  }

  val latestFlushProgress by rememberUpdatedState(flushProgressNow)
  LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
    latestFlushProgress()
  }
  DisposableEffect(chapterId) {
    onDispose { latestFlushProgress() }
  }

  // Persist reading progress automatically in Scroll mode
  LaunchedEffect(isReadyForChapter, sessionKey, isBookMode) {
    if (!isReadyForChapter || isBookMode) return@LaunchedEffect
    var emittedInitial = false
    snapshotFlow { listState.isScrollInProgress }
      .filter { !it }
      .collect {
        if (restoredKey == sessionKey && latestProgressSaveUnlocked) {
          val pct = readingProgressState.value
          val idx = listState.firstVisibleItemIndex
          val offset = listState.firstVisibleItemScrollOffset
          if (emittedInitial || idx > 0 || offset > 0 || pct > 0.01f) {
            latestSaveProgress(chapterId, pct, idx, offset)
          }
          emittedInitial = true
        }
      }
  }

  // Persist reading progress automatically in Book mode as pages turn
  LaunchedEffect(isReadyForChapter, sessionKey, isBookMode, bookPageIndex, bookPages.size) {
    if (!isReadyForChapter || !isBookMode || bookPages.isEmpty()) return@LaunchedEffect
    if (restoredKey == sessionKey && latestProgressSaveUnlocked) {
      val safeIdx = bookPageIndex.coerceIn(0, bookPages.lastIndex)
      val pct = bookProgressForPage(safeIdx, bookPages.size)
      val itemIdx = if (safeIdx == 0) 0 else (bookPages[safeIdx].firstParagraphIndex + 1)
      if (safeIdx > 0 || pct > 0.01f) {
        latestSaveProgress(chapterId, pct, itemIdx, 0)
      }
    }
  }

  val chapters = catalog?.chapters.orEmpty()
  val chapterNumbers = remember(chapters) { computeChapterNumbers(chapters) }
  val currentNumber = chapterNumbers[chapterId]
  val currentIndex = remember(chapters, chapterId) { chapters.indexOfFirst { it.id == chapterId } }
  val prevChapter = if (currentIndex > 0) chapters[currentIndex - 1] else null
  val nextChapter = if (currentIndex >= 0) chapters.getOrNull(currentIndex + 1) else null

  // Silent prefetch of the next chapter once reading progress reaches 75% (terminates after firing)
  LaunchedEffect(nextChapter?.id, isReadyForChapter, isBookMode) {
    val upcoming = nextChapter ?: return@LaunchedEffect
    if (!isReadyForChapter) return@LaunchedEffect
    snapshotFlow {
      if (isBookMode) {
        bookPages.isNotEmpty() && bookProgressForPage(bookPageIndex, bookPages.size) >= 0.75f
      } else {
        readingProgressState.value >= 0.75f
      }
    }.first { it }
    onPrefetchChapter(upcoming)
  }

  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  val title = state.content?.title ?: state.meta?.title ?: chapterId
  val onSurfaceColor = MaterialTheme.colorScheme.onSurface
  val sealColor = LocalTitleEchoColor.current
  val accentColor = MaterialTheme.colorScheme.primary
  val styledTitle = remember(title, onSurfaceColor, sealColor, accentColor) {
    formatChapterTitle(title, onSurfaceColor, sealColor, accentColor)
  }

  val hasSectionPills = sectionMarkers.isNotEmpty()
  val defaultFadeSpec = KasaneruMotion.defaultEffects<Float>(reducedMotion)
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val fastScaleSpec = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  val chromeEnterSlideSpec = KasaneruMotion.defaultSpatial<IntOffset>(reducedMotion)
  val chromeExitSlideSpec = KasaneruMotion.fastSpatial<IntOffset>(reducedMotion)
  val fastSizeSpec = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)

  Scaffold(
    snackbarHost = {
      val snackbarBottomPadding by animateDpAsState(
        targetValue = when {
          isBookMode -> 108.dp
          effectiveChromeVisible -> if (hasSectionPills) 144.dp else 96.dp
          else -> 28.dp
        },
        animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
        label = "snackbarChromeOffset",
      )
      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
          .imePadding()
          .padding(bottom = snackbarBottomPadding.coerceAtLeast(16.dp)),
      )
    },
    containerColor = MaterialTheme.colorScheme.surface,
  ) { _ ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(if (isBookMode) Modifier else Modifier.nestedScroll(hideChromeNestedScroll))
        .focusable()
        .onPreviewKeyEvent { event ->
          if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
          if (searchOpen || isOverlayOpen || showBookmarksSheet || showTocSheet || selectedParagraphIndex != null || lightboxImage != null || quoteCardText != null) {
            if (event.key == Key.Escape) {
              searchOpen = false
              inChapterQuery = ""
              return@onPreviewKeyEvent true
            }
            return@onPreviewKeyEvent false
          }
          when (event.key) {
            Key.Spacebar -> { scrollByPage(!event.isShiftPressed); true }
            Key.PageDown, Key.J -> { scrollByPage(true); true }
            Key.PageUp, Key.K -> { scrollByPage(false); true }
            Key.DirectionRight -> { if (isBookMode) { scrollByPage(true); true } else false }
            Key.DirectionLeft -> { if (isBookMode) { scrollByPage(false); true } else false }
            Key.Slash -> { chromeVisible = true; searchOpen = true; true }
            Key.B -> { showBookmarksSheet = true; true }
            Key.T -> { if (chapters.size > 1) showTocSheet = true; true }
            Key.Escape -> {
              if (autoScrollActive) {
                autoScrollActive = false
                autoScrollPlaying = false
              } else if (!isBookMode) {
                chromeVisible = false
              }
              true
            }
            else -> false
          }
        },
    ) {
      val bodyState = when {
        state.isLoading || state.chapterId != chapterId || (state.paragraphs.isNotEmpty() && classifiedParagraphs.isEmpty()) -> ReaderBodyState.LOADING
        state.error != null && state.paragraphs.isEmpty() -> ReaderBodyState.ERROR
        else -> ReaderBodyState.READY
      }

      AnimatedContent(
        targetState = bodyState,
        transitionSpec = {
          fadeIn(animationSpec = defaultFadeSpec) togetherWith fadeOut(animationSpec = fastFadeSpec)
        },
        label = "readerBodyStateTransition",
      ) { currentBody ->
        when (currentBody) {
          ReaderBodyState.LOADING -> {
            Box(
              modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Загрузка главы" },
              contentAlignment = Alignment.Center,
            ) {
              ExpressiveLoadingIndicator(size = 56.dp)
            }
          }
          ReaderBodyState.ERROR -> {
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp)
                .padding(top = statusBarTop + 64.dp, bottom = navBarBottom + 24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
            ) {
              Icon(
                imageVector = KasaneruIcons.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(48.dp),
              )
              Spacer(Modifier.height(16.dp))
              Text(
                text = "Не удалось загрузить главу",
                style = KasaneruEmphasizedTypography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
              )
              Spacer(Modifier.height(8.dp))
              Text(
                text = state.error.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
              Spacer(Modifier.height(20.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                  onClick = onBack,
                  shapes = ButtonDefaults.shapes(),
                ) {
                  Text("К оглавлению")
                }
                FilledTonalButton(
                  onClick = { onLoadChapter(chapterId, true) },
                  shapes = ButtonDefaults.shapes(),
                ) {
                  Icon(KasaneruIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Повторить", style = KasaneruEmphasizedTypography.labelLarge)
                }
              }
            }
          }
          ReaderBodyState.READY -> {
            val textFont = readerFontFamily(prefs.font)
            val words = remember(state.meta, state.paragraphs) {
              state.meta?.words?.takeIf { it > 0 } ?: countWords(state.paragraphs)
            }
            val firstNarrativeIndex = remember(classifiedParagraphs) {
              classifiedParagraphs.indexOfFirst {
                !it.isSceneBreak && !it.isSectionNumber && !it.isEndingMarker && it.image == null && !it.isDialogue
              }
            }
            val label = state.meta?.label?.ifBlank { state.content?.subtitle.orEmpty() }
              ?: state.content?.subtitle.orEmpty()
            val kindPrefix = state.meta?.kindDisplay(currentNumber)
              ?: if (chapterId.startsWith("prologue", ignoreCase = true) || label.startsWith("Пролог", ignoreCase = true)) {
                "Пролог"
              } else {
                "Глава ${currentNumber ?: ""}".trim()
              }
            val eyebrow = label.ifBlank { kindPrefix }
            val japanese = state.content?.japanese?.ifBlank { state.meta?.japanese.orEmpty() }
              ?: state.meta?.japanese.orEmpty()

            val density = LocalDensity.current
            val paragraphGapDp = with(density) {
              (prefs.fontSizeSp * prefs.paragraphSpacingMultiplier).sp.toDp()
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
            val activeSearchNeedle = if (searchOpen && inChapterQuery.trim().length >= 2) inChapterQuery.trim() else ""
            val highlightBg = MaterialTheme.colorScheme.primaryContainer
            val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer
            val endingLeftBrush = remember(accentColor) {
              Brush.horizontalGradient(listOf(Color.Transparent, accentColor.copy(alpha = 0.65f)))
            }
            val endingRightBrush = remember(accentColor) {
              Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.65f), Color.Transparent))
            }

            val shouldRevealHeader = !reducedMotion &&
              jumpToParagraph < 0 &&
              initialSearchQuery.isBlank() &&
              (state.initialProgress == null || state.initialProgress.pct <= 0.03f)

            val handleReaderTap = remember(prefs.tapZonePaging, listState, scrollByPage) {
              { offsetY: Float ->
                val viewportHeight = listState.layoutInfo.viewportSize.height
                if (prefs.tapZonePaging && viewportHeight > 0) {
                  val ratio = offsetY / viewportHeight.toFloat()
                  when {
                    ratio < 0.25f -> { scrollByPage(false); Unit }
                    ratio > 0.70f -> { scrollByPage(true); Unit }
                    else -> chromeVisible = !chromeVisible
                  }
                } else {
                  chromeVisible = !chromeVisible
                }
              }
            }

            val readerBottomSystemInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
            val readerBottomInsetDp = readerBottomSystemInsets.asPaddingValues().calculateBottomPadding()

            Box(modifier = Modifier.fillMaxSize()) {
              if (isBookMode) {
                BookReaderView(
                  chapterId = chapterId,
                  eyebrow = eyebrow,
                  title = title,
                  japanese = japanese,
                  kindPrefix = kindPrefix,
                  words = words,
                  classifiedParagraphs = classifiedParagraphs,
                  firstNarrativeIndex = firstNarrativeIndex,
                  sectionMarkers = sectionMarkers,
                  bookmarkedIndices = bookmarkedIndices,
                  prefs = prefs,
                  activeSearchNeedle = activeSearchNeedle,
                  currentPageIndex = bookPageIndex,
                  preScrubPage = bookPreScrubPage,
                  searchOpen = searchOpen,
                  reducedMotion = reducedMotion,
                  prevChapter = prevChapter,
                  nextChapter = nextChapter,
                  chapterNumbers = chapterNumbers,
                  cachedIds = cachedIds,
                  upcomingLabel = catalog?.upcoming,
                  curlController = bookCurlController,
                  onPagesComputed = { computedPages ->
                    bookPages = computedPages
                    if (computedPages.isNotEmpty() && restoredKey == sessionKey) {
                      if (bookAnchorParagraph >= 0) {
                        bookPageIndex = findPageForParagraph(computedPages, bookAnchorParagraph)
                      } else {
                        bookPageIndex = bookPageIndex.coerceIn(0, computedPages.lastIndex)
                      }
                    }
                  },
                  onCommitPage = { nextPage ->
                    progressSaveUnlocked = true
                    bookPageIndex = nextPage
                    bookAnchorParagraph = bookPages.getOrNull(nextPage)?.firstParagraphIndex ?: 0
                  },
                  onScrubPage = { targetPage ->
                    progressSaveUnlocked = true
                    bookPageIndex = targetPage
                    bookAnchorParagraph = bookPages.getOrNull(targetPage)?.firstParagraphIndex ?: 0
                  },
                  onRememberScrubAnchor = { anchor ->
                    if (bookPreScrubPage < 0) bookPreScrubPage = anchor
                  },
                  onReturnToAnchor = {
                    val anchor = bookPreScrubPage
                    bookPreScrubPage = -1
                    if (anchor >= 0 && bookPages.isNotEmpty()) {
                      val safeAnchor = anchor.coerceIn(0, bookPages.lastIndex)
                      bookPageIndex = safeAnchor
                      bookAnchorParagraph = bookPages.getOrNull(safeAnchor)?.firstParagraphIndex ?: 0
                    }
                  },
                  onQuickCycleTheme = onQuickCycleTheme,
                  onOpenParagraphActions = { idx -> selectedParagraphIndex = idx },
                  onToggleBookmark = { idx, raw -> onToggleBookmark(chapterId, title, idx, raw) },
                  onOpenLightbox = { spec, img -> lightboxImage = spec to img },
                  onOpenNextChapter = {
                    val upcoming = nextChapter
                    if (upcoming != null) {
                      explicitlyCompleted = true
                      onSaveProgress(chapterId, 1f, totalParagraphs, 0)
                      onOpenChapter(upcoming.id)
                    }
                  },
                  onOpenPrevChapter = {
                    val prev = prevChapter
                    if (prev != null) {
                      flushProgressNow()
                      onOpenChapter(prev.id)
                    }
                  },
                  onBackToToc = {
                    flushProgressNow()
                    onBack()
                  },
                  modifier = Modifier.fillMaxSize(),
                )
              } else {
                LazyColumn(
                  state = listState,
                  modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .pointerInput(handleReaderTap) {
                      detectTapGestures(onTap = { pos -> handleReaderTap(pos.y) })
                    },
                  contentPadding = PaddingValues(
                    start = prefs.horizontalPaddingDp.dp,
                    end = prefs.horizontalPaddingDp.dp,
                    top = statusBarTop + 72.dp,
                    bottom = readerBottomInsetDp + if (searchOpen) 88.dp else if (hasSectionPills) 156.dp else 112.dp,
                  ),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(paragraphGapDp),
                ) {
                item(key = "chapter-header", contentType = "chapter-header") {
                  EditorialChapterHeader(
                    chapterId = chapterId,
                    eyebrow = eyebrow,
                    title = title,
                    japanese = japanese,
                    kindPrefix = kindPrefix,
                    words = words,
                    readingWpm = prefs.readingWpm,
                    onSurfaceColor = onSurfaceColor,
                    animateEntrance = shouldRevealHeader,
                    reducedMotion = reducedMotion,
                  )
                }

                // Chapter paragraphs with bounded readable measure and zero-overhead unbookmarked path
                itemsIndexed(
                  items = classifiedParagraphs,
                  key = { idx, _ -> "p-$idx" },
                  contentType = { _, para -> para.itemType },
                ) { idx, para ->
                  if (para.isSceneBreak) {
                    Text(
                      text = "✳",
                      color = MaterialTheme.colorScheme.primary,
                      fontSize = 18.sp,
                      textAlign = TextAlign.Center,
                      modifier = Modifier
                        .widthIn(max = ReaderMaxMeasure)
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                        .clearAndSetSemantics {},
                    )
                  } else if (para.isSectionNumber) {
                    Row(
                      modifier = Modifier
                        .widthIn(max = ReaderMaxMeasure)
                        .fillMaxWidth()
                        .padding(
                          top = if (idx == 0) 0.dp else 28.dp,
                          bottom = 10.dp,
                        )
                        .semantics(mergeDescendants = true) { heading() },
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.Center,
                    ) {
                      HorizontalDivider(
                        modifier = Modifier.width(40.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                      )
                      Text(
                        text = para.sectionNumber,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                      )
                      HorizontalDivider(
                        modifier = Modifier.width(40.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                      )
                    }
                  } else if (para.isEndingMarker) {
                    Row(
                      modifier = Modifier
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .padding(top = 36.dp, bottom = 18.dp)
                        .semantics(mergeDescendants = true) { heading() },
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                      Box(
                        modifier = Modifier
                          .weight(1f)
                          .height(1.dp)
                          .background(endingLeftBrush),
                      )
                      Box(
                        modifier = Modifier
                          .size(6.dp)
                          .graphicsLayer { rotationZ = 45f }
                          .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.85f)),
                      )
                      Text(
                        text = "КОНЕЦ",
                        style = MaterialTheme.typography.headlineMedium,
                        letterSpacing = 7.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(start = 7.dp),
                      )
                      Box(
                        modifier = Modifier
                          .size(6.dp)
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
                  } else if (para.image != null) {
                    ChapterIllustration(
                      spec = para.image,
                      onOpenLightbox = { img -> lightboxImage = para.image to img },
                      modifier = Modifier
                        .widthIn(max = ReaderMaxMeasure)
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    )
                  } else {
                    val useDropCap = idx == firstNarrativeIndex
                    val isBookmarked = idx in bookmarkedIndices
                    val hasNote = if (isBookmarked) bookmarksByIndex[idx]?.note?.isNotBlank() == true else false
                    ProseParagraphItem(
                      index = idx,
                      para = para,
                      useDropCap = useDropCap,
                      isBookmarked = isBookmarked,
                      hasNote = hasNote,
                      textStyle = if (useDropCap) baseParagraphStyle else indentedParagraphStyle,
                      fontSizeSp = prefs.fontSizeSp,
                      accentColor = accentColor,
                      activeSearchNeedle = activeSearchNeedle,
                      highlightBg = highlightBg,
                      highlightFg = highlightFg,
                      tapZonePaging = prefs.tapZonePaging,
                      reducedMotion = reducedMotion,
                      listState = listState,
                      onToggleChrome = { chromeVisible = !chromeVisible },
                      onHandleTapZone = handleReaderTap,
                      onToggleBookmark = { onToggleBookmark(chapterId, title, idx, para.raw) },
                      onOpenParagraphActions = { selectedParagraphIndex = idx },
                    )
                  }
                }

                item(key = "chapter-footer", contentType = "chapter-footer") {
                  Column(
                    modifier = Modifier
                      .widthIn(max = ReaderMaxMeasure)
                      .fillMaxWidth()
                      .padding(top = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(12.dp),
                      modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { heading() },
                    ) {
                      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                      Text(
                        text = "КОНЕЦ ГЛАВЫ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }

                    Spacer(Modifier.height(4.dp))

                    if (nextChapter != null) {
                      val nextNum = chapterNumbers[nextChapter.id]
                      val nextEta = if (nextChapter.words > 0) {
                        " · ≈ ${minutesLabelRu(minutesForWords(nextChapter.words, prefs.readingWpm))}"
                      } else ""
                      val nextOffline = if (nextChapter.id in cachedIds) " · офлайн" else ""
                      val nextDir = "Следующая · ${nextChapter.kindDisplay(nextNum)}$nextEta$nextOffline"
                      PagerCard(
                        direction = nextDir,
                        title = nextChapter.title,
                        isForward = true,
                        emphasized = true,
                        reducedMotion = reducedMotion,
                        onClick = {
                          explicitlyCompleted = true
                          onSaveProgress(chapterId, 1f, totalParagraphs, 0)
                          onOpenChapter(nextChapter.id)
                        },
                      )
                    } else {
                      OutlinedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                      ) {
                        Column(
                          modifier = Modifier.padding(18.dp),
                          verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                          Text(
                            text = "СЛЕДУЮЩАЯ ГЛАВА",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          Text(
                            text = catalog?.upcoming ?: "Скоро",
                            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                      }
                    }

                    if (prevChapter != null) {
                      val prevNum = chapterNumbers[prevChapter.id]
                      val prevDir = "Предыдущая · ${prevChapter.kindDisplay(prevNum)}"
                      PagerCard(
                        direction = prevDir,
                        title = prevChapter.title,
                        isForward = false,
                        emphasized = false,
                        reducedMotion = reducedMotion,
                        onClick = {
                          flushProgressNow()
                          onOpenChapter(prevChapter.id)
                        },
                      )
                    } else {
                      PagerCard(
                        direction = "Вернуться",
                        title = "К оглавлению",
                        isForward = false,
                        emphasized = false,
                        reducedMotion = reducedMotion,
                        onClick = {
                          flushProgressNow()
                          onBack()
                        },
                      )
                    }
                  }
                }
              }
              }

              // Bottom area: search bar (above IME), compact status bar, or unified scrubber dock
              val showScrubberDock = !isBookMode && chromeVisible && totalParagraphs > 2 && !searchOpen
              Box(
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .fillMaxWidth(),
              ) {
                androidx.compose.animation.AnimatedVisibility(
                  visible = !isBookMode && !showScrubberDock && !searchOpen,
                  enter = fadeIn(animationSpec = defaultFadeSpec),
                  exit = fadeOut(animationSpec = fastFadeSpec),
                  modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                  BottomReadingStatusBar(
                    progressProvider = { readingProgressState.value },
                    totalWords = words,
                    readingWpm = prefs.readingWpm,
                    onShowChrome = { chromeVisible = true },
                  )
                }

                // Bottom IME-aware in-chapter search bar (lifts cleanly above software keyboard)
                androidx.compose.animation.AnimatedVisibility(
                  visible = searchOpen,
                  enter = if (reducedMotion) {
                    fadeIn(animationSpec = fastFadeSpec)
                  } else {
                    slideInVertically(animationSpec = chromeEnterSlideSpec) { it } + fadeIn(animationSpec = fastFadeSpec)
                  },
                  exit = if (reducedMotion) {
                    fadeOut(animationSpec = fastFadeSpec)
                  } else {
                    slideOutVertically(animationSpec = chromeExitSlideSpec) { it } + fadeOut(animationSpec = fastFadeSpec)
                  },
                  modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(readerBottomSystemInsets)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                  Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                  ) {
                    Row(
                      modifier = Modifier.widthIn(max = 580.dp),
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      LiquidGlassIsland(
                        shape = CircleShape,
                        elevation = 8.dp,
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 54.dp),
                      ) {
                        Row(
                          modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 6.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                          OutlinedTextField(
                            value = inChapterQuery,
                            onValueChange = { q ->
                              inChapterQuery = q
                              activeMatchIndex = 0
                            },
                            placeholder = {
                              Text(
                                text = "Поиск по тексту главы…",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                              )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                              onSearch = {
                                keyboardController?.hide()
                                if (searchMatchParagraphs.isNotEmpty()) {
                                  val safeIdx = activeMatchIndex.coerceIn(0, searchMatchParagraphs.lastIndex)
                                  jumpToSearchMatch(searchMatchParagraphs[safeIdx])
                                }
                              },
                            ),
                            shape = KasaneruExtendedShapes.full,
                            colors = OutlinedTextFieldDefaults.colors(
                              unfocusedContainerColor = Color.Transparent,
                              focusedContainerColor = Color.Transparent,
                              unfocusedBorderColor = Color.Transparent,
                              focusedBorderColor = Color.Transparent,
                            ),
                            trailingIcon = {
                              if (inChapterQuery.isNotEmpty()) {
                                IconButton(onClick = { inChapterQuery = "" }) {
                                  Icon(
                                    imageVector = KasaneruIcons.Close,
                                    contentDescription = "Очистить поиск",
                                    modifier = Modifier.size(18.dp),
                                  )
                                }
                              }
                            },
                            modifier = Modifier
                              .weight(1f)
                              .focusRequester(searchFocusRequester),
                          )
                          val matchCount = searchMatchParagraphs.size
                          val safeActive = if (matchCount > 0) activeMatchIndex.coerceIn(0, matchCount - 1) else 0
                          if (inChapterQuery.trim().length >= 2) {
                            Text(
                              text = if (matchCount > 0) "${safeActive + 1}/$matchCount" else "0",
                              style = MaterialTheme.typography.labelMedium,
                              color = if (matchCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                              modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .semantics {
                                  liveRegion = LiveRegionMode.Polite
                                  contentDescription = if (matchCount > 0) {
                                    "Совпадение ${safeActive + 1} из $matchCount"
                                  } else {
                                    "Совпадений не найдено"
                                  }
                                },
                            )
                          }
                          IconButton(
                            enabled = matchCount > 0,
                            onClick = {
                              if (matchCount > 0) {
                                val prev = if (safeActive <= 0) matchCount - 1 else safeActive - 1
                                activeMatchIndex = prev
                                jumpToSearchMatch(searchMatchParagraphs[prev])
                              }
                            },
                            modifier = Modifier.size(38.dp),
                          ) {
                            Icon(
                              imageVector = KasaneruIcons.KeyboardArrowUp,
                              contentDescription = "Предыдущее совпадение",
                            )
                          }
                          IconButton(
                            enabled = matchCount > 0,
                            onClick = {
                              if (matchCount > 0) {
                                val next = (safeActive + 1) % matchCount
                                activeMatchIndex = next
                                jumpToSearchMatch(searchMatchParagraphs[next])
                              }
                            },
                            modifier = Modifier.size(38.dp),
                          ) {
                            Icon(
                              imageVector = KasaneruIcons.KeyboardArrowDown,
                              contentDescription = "Следующее совпадение",
                            )
                          }
                        }
                      }

                      LiquidGlassIsland(
                        shape = CircleShape,
                        elevation = 8.dp,
                        modifier = Modifier.size(54.dp),
                      ) {
                        IconButton(
                          onClick = {
                            keyboardController?.hide()
                            searchOpen = false
                            inChapterQuery = ""
                          },
                          modifier = Modifier.fillMaxSize(),
                        ) {
                          Icon(
                            imageVector = KasaneruIcons.Close,
                            contentDescription = "Закрыть поиск по главе",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                          )
                        }
                      }
                    }
                  }
                }

                // Native M3E 1.5.0 HorizontalFloatingToolbar for Hands-Free Auto-Scroll
                androidx.compose.animation.AnimatedVisibility(
                  visible = !isBookMode && autoScrollActive && !showScrubberDock && !searchOpen,
                  enter = if (reducedMotion) fadeIn(animationSpec = fastFadeSpec) else slideInVertically(animationSpec = chromeEnterSlideSpec) { it } + fadeIn(animationSpec = fastFadeSpec),
                  exit = if (reducedMotion) fadeOut(animationSpec = fastFadeSpec) else slideOutVertically(animationSpec = chromeExitSlideSpec) { it } + fadeOut(animationSpec = fastFadeSpec),
                  modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 36.dp),
                ) {
                  HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                  ) {
                    IconButton(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateAutoScrollSpeed((prefs.autoScrollSpeedPxPerSec - 14f).coerceIn(24f, 180f))
                      },
                    ) {
                      Icon(KasaneruIcons.Remove, contentDescription = "Медленнее")
                    }
                    IconButton(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        autoScrollPlaying = !autoScrollPlaying
                      },
                    ) {
                      Icon(
                        imageVector = if (autoScrollPlaying) KasaneruIcons.Pause else KasaneruIcons.PlayArrow,
                        contentDescription = if (autoScrollPlaying) "Пауза автопрокрутки" else "Возобновить автопрокрутку",
                      )
                    }
                    IconButton(
                      onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUpdateAutoScrollSpeed((prefs.autoScrollSpeedPxPerSec + 14f).coerceIn(24f, 180f))
                      },
                    ) {
                      Icon(KasaneruIcons.Add, contentDescription = "Быстрее")
                    }
                    IconButton(
                      onClick = {
                        autoScrollPlaying = false
                        autoScrollActive = false
                      },
                    ) {
                      Icon(KasaneruIcons.Close, contentDescription = "Выключить автопрокрутку")
                    }
                  }
                }

                androidx.compose.animation.AnimatedVisibility(
                  visible = showScrubberDock,
                  enter = if (reducedMotion) {
                    fadeIn(animationSpec = fastFadeSpec)
                  } else {
                    slideInVertically(animationSpec = chromeEnterSlideSpec) { it } + fadeIn(animationSpec = fastFadeSpec)
                  },
                  exit = if (reducedMotion) {
                    fadeOut(animationSpec = fastFadeSpec)
                  } else {
                    slideOutVertically(animationSpec = chromeExitSlideSpec) { it } + fadeOut(animationSpec = fastFadeSpec)
                  },
                  modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                  ChapterScrubberDock(
                    listState = listState,
                    totalParagraphs = totalParagraphs,
                    totalWords = words,
                    readingWpm = prefs.readingWpm,
                    progressProvider = { readingProgressState.value },
                    sectionMarkers = sectionMarkers,
                    preScrubAnchor = preScrubAnchor,
                    reducedMotion = reducedMotion,
                    onQuickCycleTheme = onQuickCycleTheme,
                    onRememberAnchor = { anchor ->
                      if (preScrubAnchor < 0) preScrubAnchor = anchor
                    },
                    onJumpToItem = { targetItem, onDone ->
                      if (onDone == null) {
                        scrubChannel.trySend(targetItem)
                      } else {
                        scope.launch {
                          try {
                            listState.scrollToItem(targetItem, 0)
                          } finally {
                            onDone()
                          }
                        }
                      }
                    },
                    onReturnToAnchor = {
                      val anchor = preScrubAnchor
                      preScrubAnchor = -1
                      if (anchor >= 0) {
                        scope.launch {
                          if (reducedMotion) {
                            listState.scrollToItem(anchor, 0)
                          } else {
                            listState.animateScrollToItem(anchor, 0)
                          }
                        }
                      }
                    },
                  )
                }
              }
            }
          }
        }
      }

      // Persistent top status-bar gradient scrim in Scroll mode (stays visible when floating TopAppBar is open
      // so scrolling chapter text never mixes with the system status bar icons)
      val surfaceColor = MaterialTheme.colorScheme.surface
      val showTopStatusScrim = !isBookMode && (!prefs.immersiveMode || effectiveChromeVisible)
      val topScrimHeight by animateDpAsState(
        targetValue = if (effectiveChromeVisible) statusBarTop + 68.dp else statusBarTop + 24.dp,
        animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
        label = "readerTopScrimHeight",
      )
      val topScrimBrush = remember(surfaceColor, effectiveChromeVisible) {
        if (effectiveChromeVisible) {
          Brush.verticalGradient(
            colorStops = arrayOf(
              0.00f to surfaceColor,
              0.42f to surfaceColor.copy(alpha = 0.94f),
              0.74f to surfaceColor.copy(alpha = 0.56f),
              1.00f to Color.Transparent,
            ),
          )
        } else {
          Brush.verticalGradient(
            colorStops = arrayOf(
              0.00f to surfaceColor,
              0.55f to surfaceColor.copy(alpha = 0.90f),
              1.00f to Color.Transparent,
            ),
          )
        }
      }
      AnimatedVisibility(
        visible = showTopStatusScrim,
        enter = fadeIn(animationSpec = defaultFadeSpec),
        exit = fadeOut(animationSpec = fastFadeSpec),
        modifier = Modifier.align(Alignment.TopCenter),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(topScrimHeight)
            .background(topScrimBrush),
        )
      }

      // Floating TopAppBar with M3 Expressive spatial slide + clean effects fade (permanently visible in Book mode)
      AnimatedVisibility(
        visible = effectiveChromeVisible,
        enter = if (reducedMotion) {
          fadeIn(animationSpec = fastFadeSpec)
        } else {
          slideInVertically(animationSpec = chromeEnterSlideSpec) { -it } + fadeIn(animationSpec = fastFadeSpec)
        },
        exit = if (reducedMotion) {
          fadeOut(animationSpec = fastFadeSpec)
        } else {
          slideOutVertically(animationSpec = chromeExitSlideSpec) { -it } + fadeOut(animationSpec = fastFadeSpec)
        },
        modifier = Modifier.align(Alignment.TopCenter),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 12.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          // Floating Liquid Glass Top Islands (Back pill + optional Chapter title pill + Actions pill)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            LiquidGlassIsland(
              shape = CircleShape,
              elevation = 6.dp,
              modifier = Modifier.size(44.dp),
            ) {
              IconButton(
                onClick = {
                  flushProgressNow()
                  onBack()
                },
                modifier = Modifier.fillMaxSize(),
              ) {
                Icon(
                  imageVector = KasaneruIcons.ArrowBack,
                  contentDescription = "К оглавлению",
                  modifier = Modifier.size(21.dp),
                )
              }
            }

            ReaderTopTitlePill(
              listState = listState,
              styledTitle = styledTitle,
              canOpenToc = chapters.size > 1,
              alwaysShow = isBookMode,
              reducedMotion = reducedMotion,
              onOpenToc = { showTocSheet = true },
              modifier = Modifier.weight(1f),
            )

            LiquidGlassIsland(
              shape = CircleShape,
              elevation = 6.dp,
              modifier = Modifier.height(44.dp),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxHeight()
                  .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
              ) {
                val hasBookmarks = chapterBookmarks.isNotEmpty()
                val bookmarkIconTint by animateColorAsState(
                  targetValue = if (hasBookmarks) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  animationSpec = KasaneruMotion.fastEffects(reducedMotion),
                  label = "readerTopBookmarkTint",
                )

                IconButton(
                  onClick = {
                    searchOpen = !searchOpen
                    if (!searchOpen) {
                      inChapterQuery = ""
                    }
                  },
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(
                    imageVector = if (searchOpen) KasaneruIcons.Close else KasaneruIcons.Search,
                    contentDescription = if (searchOpen) "Закрыть поиск по главе" else "Поиск по главе",
                    tint = if (searchOpen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }

                if (prefs.activeRoute == IfRoute.GREED) {
                  val ostTint by animateColorAsState(
                    targetValue = when {
                      ostPlaying -> MaterialTheme.colorScheme.primary
                      !ostEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                      else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
                    label = "readerTopOstTint",
                  )
                  IconButton(
                    onClick = onOpenOstSettings,
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(
                      imageVector = if (ostEnabled) KasaneruIcons.MusicNote else KasaneruIcons.MusicOff,
                      contentDescription = if (ostPlaying) "Саундтрек играет — открыть настройки" else "Настройки саундтрека",
                      tint = ostTint,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }

                IconButton(
                  onClick = { showBookmarksSheet = true },
                  modifier = Modifier.size(40.dp),
                ) {
                  BadgedBox(
                    badge = {
                      androidx.compose.animation.AnimatedVisibility(
                        visible = hasBookmarks,
                        enter = scaleIn(animationSpec = fastScaleSpec, initialScale = 0.5f) +
                          fadeIn(animationSpec = fastFadeSpec),
                        exit = scaleOut(animationSpec = fastScaleSpec, targetScale = 0.5f) +
                          fadeOut(animationSpec = fastFadeSpec),
                      ) {
                        Badge(
                          containerColor = MaterialTheme.colorScheme.primary,
                          contentColor = MaterialTheme.colorScheme.onPrimary,
                          modifier = Modifier.clearAndSetSemantics {},
                        ) {
                          AnimatedContent(
                            targetState = chapterBookmarks.size.coerceAtLeast(1),
                            transitionSpec = {
                              fadeIn(animationSpec = fastFadeSpec) togetherWith fadeOut(animationSpec = fastFadeSpec)
                            },
                            label = "readerBookmarkBadgeCount",
                          ) { count ->
                            Text(count.toString())
                          }
                        }
                      }
                    },
                  ) {
                    Icon(
                      imageVector = if (hasBookmarks) KasaneruIcons.Bookmark else KasaneruIcons.BookmarkBorder,
                      contentDescription = if (hasBookmarks) {
                        "Закладки в главе: ${chapterBookmarks.size}"
                      } else {
                        "Закладки в главе"
                      },
                      tint = bookmarkIconTint,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }

                IconButton(
                  onClick = onOpenSettings,
                  modifier = Modifier.size(40.dp),
                ) {
                  Icon(
                    imageVector = KasaneruIcons.Tune,
                    contentDescription = "Настройки чтения",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                  )
                }

                Box(
                  modifier = Modifier.fillMaxHeight(),
                  contentAlignment = Alignment.Center,
                ) {
                  IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.size(40.dp),
                  ) {
                    Icon(
                      imageVector = KasaneruIcons.MoreVert,
                      contentDescription = "Дополнительные действия",
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                  DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false },
                  ) {
                    DropdownMenuItem(
                      text = {
                        Text(if (isBookMode) "Режим «Свиток»" else "Режим «Книга»")
                      },
                      leadingIcon = {
                        Icon(
                          imageVector = if (isBookMode) KasaneruIcons.ViewStream else KasaneruIcons.AutoStories,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      },
                      onClick = {
                        showOverflowMenu = false
                        onSetReadingMode(if (isBookMode) ReadingMode.SCROLL else ReadingMode.BOOK)
                      },
                    )
                    if (chapters.size > 1) {
                      DropdownMenuItem(
                        text = { Text("Содержание глав") },
                        leadingIcon = {
                          Icon(
                            imageVector = KasaneruIcons.AutoStories,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        },
                        onClick = {
                          showOverflowMenu = false
                          showTocSheet = true
                        },
                      )
                    }
                    if (!isBookMode) {
                      DropdownMenuItem(
                        text = { Text(if (autoScrollActive) "Выключить автопрокрутку" else "Автопрокрутка") },
                        leadingIcon = {
                          Icon(
                            imageVector = if (autoScrollActive) KasaneruIcons.Pause else KasaneruIcons.PlayArrow,
                            contentDescription = null,
                            tint = if (autoScrollActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        },
                        onClick = {
                          showOverflowMenu = false
                          if (autoScrollActive) {
                            autoScrollActive = false
                            autoScrollPlaying = false
                          } else {
                            autoScrollActive = true
                            autoScrollPlaying = true
                            chromeVisible = false
                          }
                        },
                      )
                    }
                    DropdownMenuItem(
                      text = { Text("Обновить текст главы") },
                      leadingIcon = {
                        Icon(
                          imageVector = KasaneruIcons.Refresh,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      },
                      onClick = {
                        showOverflowMenu = false
                        onLoadChapter(chapterId, true)
                      },
                    )
                    DropdownMenuItem(
                      text = { Text("Открыть главу на сайте") },
                      leadingIcon = {
                        Icon(
                          imageVector = KasaneruIcons.OpenInBrowser,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      },
                      onClick = {
                        showOverflowMenu = false
                        val webUrl = "${prefs.activeBaseUrl.trimEnd('/')}/chapter.html?id=${Uri.encode(chapterId)}"
                        runCatching {
                          context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl)))
                        }
                      },
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  if (showBookmarksSheet) {
    ChapterBookmarksSheet(
      bookmarks = chapterBookmarks,
      reducedMotion = reducedMotion,
      onJumpToParagraph = { pIdx ->
        showBookmarksSheet = false
        if (isBookMode) {
          if (bookPreScrubPage < 0) bookPreScrubPage = bookPageIndex
          bookAnchorParagraph = pIdx
          if (bookPages.isNotEmpty()) {
            bookPageIndex = findPageForParagraph(bookPages, pIdx)
          }
        } else {
          chromeVisible = false
          val targetIdx = (pIdx + 1).coerceIn(1, totalParagraphs.coerceAtLeast(1))
          scope.launch {
            if (reducedMotion) {
              listState.scrollToItem(targetIdx, 0)
            } else {
              listState.animateScrollToItem(targetIdx, 0)
            }
          }
        }
      },
      onCopyQuote = { quote ->
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Re:IF quote", quote))
        scope.launch { snackbarHostState.showSnackbar("Цитата скопирована") }
      },
      onShareQuote = { quote -> shareQuote(context, prefs.activeRoute, quote, title) },
      onOpenQuoteCard = { quote ->
        showBookmarksSheet = false
        quoteCardText = quote
      },
      onDeleteBookmark = { bm ->
        onRemoveBookmark(bm.chapterId, bm.paragraphIndex)
        scope.launch {
          val res = snackbarHostState.showSnackbar(
            message = "Закладка удалена",
            actionLabel = "Отменить",
            duration = SnackbarDuration.Short,
          )
          if (res == SnackbarResult.ActionPerformed) {
            onRestoreBookmark(bm)
          }
        }
      },
      onDismiss = { showBookmarksSheet = false },
    )
  }

  val activeParaIdx = selectedParagraphIndex
  val activePara = activeParaIdx?.let { classifiedParagraphs.getOrNull(it) }
  if (activeParaIdx != null && activePara != null) {
    val existingBm = chapterBookmarks.find { it.paragraphIndex == activeParaIdx }
    ParagraphActionSheet(
      paragraphIndex = activeParaIdx,
      plainText = activePara.plainText,
      isBookmarked = existingBm != null,
      existingNote = existingBm?.note.orEmpty(),
      reducedMotion = reducedMotion,
      onToggleBookmark = {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        selectedParagraphIndex = null
        if (existingBm != null) {
          onRemoveBookmark(chapterId, activeParaIdx)
          scope.launch {
            val res = snackbarHostState.showSnackbar(
              message = "Закладка удалена",
              actionLabel = "Отменить",
              duration = SnackbarDuration.Short,
            )
            if (res == SnackbarResult.ActionPerformed) {
              onRestoreBookmark(existingBm)
            }
          }
        } else {
          onToggleBookmark(chapterId, title, activeParaIdx, activePara.raw)
        }
      },
      onSaveNote = { noteText ->
        selectedParagraphIndex = null
        onUpdateBookmarkNote(chapterId, title, activeParaIdx, activePara.raw, noteText)
      },
      onOpenQuoteCard = {
        selectedParagraphIndex = null
        quoteCardText = activePara.plainText
      },
      onCopyParagraph = {
        selectedParagraphIndex = null
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val attributed = "«${activePara.plainText.trim()}»\n— Re:Zero · ${prefs.activeRoute.tagEn}, $title"
        cm.setPrimaryClip(ClipData.newPlainText("Re:IF quote", attributed))
        scope.launch { snackbarHostState.showSnackbar("Цитата скопирована") }
      },
      onShareParagraph = {
        selectedParagraphIndex = null
        shareQuote(context, prefs.activeRoute, activePara.plainText, title)
      },
      onDismiss = { selectedParagraphIndex = null },
    )
  }

  if (showTocSheet && chapters.isNotEmpty()) {
    ChapterTocSheet(
      chapters = chapters,
      chapterNumbers = chapterNumbers,
      progressMap = progressMapProvider(),
      cachedIds = cachedIds,
      currentChapterId = chapterId,
      onSelectChapter = { targetId ->
        showTocSheet = false
        if (targetId != chapterId) {
          flushProgressNow()
          onOpenChapter(targetId)
        }
      },
      onDismiss = { showTocSheet = false },
    )
  }

  val cardQuote = quoteCardText
  if (cardQuote != null) {
    QuoteCardSheet(
      quote = cardQuote,
      chapterTitle = title,
      route = prefs.activeRoute,
      onDismiss = { quoteCardText = null },
    )
  }

  val activeLightbox = lightboxImage
  if (activeLightbox != null) {
    IllustrationLightboxDialog(
      spec = activeLightbox.first,
      image = activeLightbox.second,
      onDismiss = { lightboxImage = null },
    )
  }
}

/**
 * Isolated title pill so scrolling past item 0 only recomposes this pill instead of ReaderScreen root.
 */
@Composable
private fun ReaderTopTitlePill(
  listState: LazyListState,
  styledTitle: AnnotatedString,
  canOpenToc: Boolean,
  alwaysShow: Boolean = false,
  reducedMotion: Boolean,
  onOpenToc: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val showTitleInTopBar by remember(listState, alwaysShow) {
    derivedStateOf { alwaysShow || listState.firstVisibleItemIndex > 0 }
  }
  val defaultFadeSpec = KasaneruMotion.defaultEffects<Float>(reducedMotion)
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)
  Box(
    modifier = modifier,
    contentAlignment = Alignment.CenterStart,
  ) {
    androidx.compose.animation.AnimatedVisibility(
      visible = showTitleInTopBar,
      enter = fadeIn(animationSpec = defaultFadeSpec),
      exit = fadeOut(animationSpec = fastFadeSpec),
    ) {
      LiquidGlassIsland(
        shape = CircleShape,
        elevation = 5.dp,
        modifier = Modifier.height(44.dp),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .then(
              if (canOpenToc) {
                Modifier.clickable(
                  onClickLabel = "Открыть содержание",
                  onClick = onOpenToc,
                )
              } else {
                Modifier
              },
            )
            .padding(horizontal = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = styledTitle,
            style = KasaneruEmphasizedTypography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

/**
 * High-performance prose paragraph item: zero animation or wrapper overhead for unbookmarked
 * paragraphs (99%+ of a chapter), and draw-phase highlight animation without text re-wrapping
 * when bookmarked.
 */
@Composable
private fun ProseParagraphItem(
  index: Int,
  para: ClassifiedParagraph,
  useDropCap: Boolean,
  isBookmarked: Boolean,
  hasNote: Boolean,
  textStyle: TextStyle,
  fontSizeSp: Float,
  accentColor: Color,
  activeSearchNeedle: String,
  highlightBg: Color,
  highlightFg: Color,
  tapZonePaging: Boolean,
  reducedMotion: Boolean,
  listState: LazyListState,
  onToggleChrome: () -> Unit,
  onHandleTapZone: (Float) -> Unit,
  onToggleBookmark: () -> Unit,
  onOpenParagraphActions: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val latestTapZonePaging by rememberUpdatedState(tapZonePaging)
  val latestOnToggleChrome by rememberUpdatedState(onToggleChrome)
  val latestOnHandleTapZone by rememberUpdatedState(onHandleTapZone)
  val latestOnToggleBookmark by rememberUpdatedState(onToggleBookmark)
  val latestOnOpenParagraphActions by rememberUpdatedState(onOpenParagraphActions)

  val formatted = remember(
    para.baseFormatted,
    activeSearchNeedle,
    highlightBg,
    highlightFg,
  ) {
    if (activeSearchNeedle.isNotEmpty()) {
      applyParagraphDecorations(
        base = para.baseFormatted,
        highlightQuery = activeSearchNeedle,
        highlightBackground = highlightBg,
        highlightForeground = highlightFg,
      )
    } else {
      para.baseFormatted
    }
  }

  val textColor = if (para.isDialogue || isBookmarked) {
    MaterialTheme.colorScheme.onSurface
  } else {
    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
  }

  val interactionModifier = Modifier
    .semantics(mergeDescendants = true) {
      customActions = listOf(
        CustomAccessibilityAction(
          label = "Переключить панель чтения",
          action = {
            latestOnToggleChrome()
            true
          },
        ),
        CustomAccessibilityAction(
          label = if (isBookmarked) "Удалить закладку" else "Добавить закладку",
          action = {
            latestOnToggleBookmark()
            true
          },
        ),
        CustomAccessibilityAction(
          label = "Действия с абзацем",
          action = {
            latestOnOpenParagraphActions()
            true
          },
        ),
      )
    }
    .pointerInput(index) {
      detectTapGestures(
        onTap = { pos ->
          if (!latestTapZonePaging) {
            latestOnToggleChrome()
          } else {
            val info = listState.layoutInfo
            val itemInfo = info.visibleItemsInfo.find { it.index == index + 1 }
            val viewportY = (itemInfo?.offset ?: 0) + info.beforeContentPadding + pos.y
            latestOnHandleTapZone(viewportY)
          }
        },
        onLongPress = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          latestOnOpenParagraphActions()
        },
      )
    }

  var everBookmarked by remember { mutableStateOf(isBookmarked) }
  if (isBookmarked && !everBookmarked) everBookmarked = true

  if (!isBookmarked && !everBookmarked) {
    val baseMod = Modifier
      .widthIn(max = ReaderMaxMeasure)
      .fillMaxWidth()
      .then(interactionModifier)
    if (useDropCap) {
      DropCapParagraph(
        text = formatted,
        textStyle = textStyle,
        textColor = textColor,
        accentColor = accentColor,
        fontSizeSp = fontSizeSp,
        modifier = baseMod,
      )
    } else {
      Text(
        text = formatted,
        style = textStyle,
        color = textColor,
        modifier = baseMod,
      )
    }
    return
  }

  val effectsProgress by animateFloatAsState(
    targetValue = if (isBookmarked) 1f else 0f,
    animationSpec = KasaneruMotion.defaultEffects(reducedMotion),
    label = "bookmarkEffectsProgress",
  )
  val alphaFraction = effectsProgress.coerceIn(0f, 1f)
  val showDecoration = isBookmarked || alphaFraction > 0.002f
  val containerColor = MaterialTheme.colorScheme.primaryContainer
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val fastSizeSpec = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)

  Column(
    modifier = Modifier
      .widthIn(max = ReaderMaxMeasure)
      .fillMaxWidth()
      .then(
        if (showDecoration) {
          Modifier
            .clip(MaterialTheme.shapes.medium)
            .drawBehind {
              drawRect(color = containerColor.copy(alpha = 0.34f * alphaFraction))
              val lineEnd = size.height * alphaFraction
              if (lineEnd > 0.5f) {
                drawRect(
                  color = accentColor.copy(alpha = alphaFraction),
                  size = Size(3.dp.toPx(), lineEnd),
                )
              }
            }
            .then(
              if (isBookmarked) {
                Modifier.padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 12.dp)
              } else {
                Modifier
              },
            )
        } else {
          Modifier
        },
      )
      .then(interactionModifier),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    androidx.compose.animation.AnimatedVisibility(
      visible = isBookmarked,
      enter = expandVertically(animationSpec = fastSizeSpec) + fadeIn(animationSpec = fastFadeSpec),
      exit = shrinkVertically(animationSpec = fastSizeSpec) + fadeOut(animationSpec = fastFadeSpec),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (hasNote) {
          Icon(
            imageVector = KasaneruIcons.EditNote,
            contentDescription = "Есть заметка",
            tint = accentColor,
            modifier = Modifier
              .padding(end = 4.dp)
              .size(14.dp),
          )
        }
        Icon(
          imageVector = KasaneruIcons.Bookmark,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
          text = "Закладка · абз. ${index + 1}",
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
        )
      }
    }

    if (useDropCap) {
      DropCapParagraph(
        text = formatted,
        textStyle = textStyle,
        textColor = textColor,
        accentColor = accentColor,
        fontSizeSp = fontSizeSp,
        modifier = Modifier.fillMaxWidth(),
      )
    } else {
      Text(
        text = formatted,
        style = textStyle,
        color = textColor,
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

private class DropCapLayoutCache {
  var keyWidth: Int = -1
  var dropResult: TextLayoutResult? = null
  var sideResult: TextLayoutResult? = null
  var belowResult: TextLayoutResult? = null
  var dropX: Float = 0f
  var dropY: Float = 0f
  var sideX: Float = 0f
  var sideY: Float = 0f
  var belowY: Float = 0f
  var totalHeight: Int = 1
}

/**
 * True editorial floated 2-line drop cap (matching the website's `3.4em` `::first-letter` float).
 * Measures the display serif initial and wraps the first 2 lines beside it with exact
 * Line-2 baseline alignment, then flows the remaining paragraph full-width underneath.
 */
@Composable
internal fun DropCapParagraph(
  text: AnnotatedString,
  textStyle: TextStyle,
  textColor: Color,
  accentColor: Color,
  fontSizeSp: Float,
  modifier: Modifier = Modifier,
) {
  val plain = text.text
  if (plain.length < 2 || !plain[0].isLetterOrDigit()) {
    Text(
      text = text,
      style = textStyle,
      color = textColor,
      modifier = modifier,
    )
    return
  }

  val textMeasurer = rememberTextMeasurer()
  val firstChar = remember(plain) { plain.substring(0, 1) }
  val restText = remember(text) { text.subSequence(1, text.length) }
  val firstCharBg = remember(text) {
    text.spanStyles.firstOrNull {
      it.start == 0 && it.end > 0 && it.item.background != Color.Unspecified
    }?.item?.background ?: Color.Unspecified
  }

  val bodyStyle = remember(textStyle, textColor) { textStyle.copy(color = textColor) }
  val dropCapStyle = remember(fontSizeSp, textStyle.lineHeight, accentColor, firstCharBg) {
    // Compute exact 2-line cap height: top of line 1 caps to baseline of line 2 (~3.4x body size).
    val capRatio = 0.68f
    val lhSp = if (textStyle.lineHeight.isSp) {
      textStyle.lineHeight.value.coerceIn(fontSizeSp * 1.25f, fontSizeSp * 1.95f)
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
      color = accentColor,
      background = firstCharBg,
      platformStyle = PlatformTextStyle(includeFontPadding = false),
      lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Top,
        trim = LineHeightStyle.Trim.Both,
      ),
    )
  }

  val cache = remember(text, bodyStyle, dropCapStyle) { DropCapLayoutCache() }

  Layout(
    content = {},
    modifier = modifier
      .semantics { semanticsText = text }
      .drawBehind {
        val drop = cache.dropResult ?: return@drawBehind
        val side = cache.sideResult ?: return@drawBehind
        drawText(
          textLayoutResult = drop,
          topLeft = Offset(cache.dropX, cache.dropY),
        )
        drawText(
          textLayoutResult = side,
          topLeft = Offset(cache.sideX, cache.sideY),
        )
        cache.belowResult?.let { below ->
          drawText(
            textLayoutResult = below,
            topLeft = Offset(0f, cache.belowY),
          )
        }
      },
  ) { _, constraints ->
    val maxWidthPx = constraints.maxWidth.coerceAtLeast(1)
    if (cache.keyWidth != maxWidthPx || cache.dropResult == null) {
      val dropResult = textMeasurer.measure(
        text = AnnotatedString(firstChar),
        style = dropCapStyle,
        maxLines = 1,
        softWrap = false,
      )
      val glyphLeft = dropResult.getLineLeft(0)
      val glyphRight = dropResult.getLineRight(0)
      val dropVisualWidth = ceil((glyphRight - glyphLeft).coerceAtLeast(dropResult.size.width.toFloat())).toInt()
      val gapPx = (fontSizeSp * 0.28f).sp.toPx().roundToInt().coerceAtLeast(6)
      val sideX = (dropVisualWidth + gapPx).coerceAtMost((maxWidthPx * 0.48f).roundToInt())
      val sideWidthPx = (maxWidthPx - sideX).coerceAtLeast(1)

      val sideResult = textMeasurer.measure(
        text = restText,
        style = bodyStyle,
        constraints = Constraints(maxWidth = sideWidthPx),
        maxLines = 2,
        softWrap = true,
      )

      val anchorLine = if (sideResult.lineCount >= 2) 1 else 0
      val rawDropY = sideResult.getLineBaseline(anchorLine) - dropResult.firstBaseline
      val topPad = (-rawDropY).coerceAtLeast(0f)
      val dropY = rawDropY + topPad
      val sideY = topPad

      val belowResult: TextLayoutResult?
      val belowY: Float
      if (sideResult.lineCount >= 2) {
        var belowStart = sideResult.getLineEnd(1, visibleEnd = true)
        while (belowStart < restText.length && restText[belowStart] == ' ') {
          belowStart += 1
        }
        if (belowStart < restText.length) {
          belowResult = textMeasurer.measure(
            text = restText.subSequence(belowStart, restText.length),
            style = bodyStyle,
            constraints = Constraints(maxWidth = maxWidthPx),
            softWrap = true,
          )
          belowY = sideY + sideResult.getLineBottom(1)
        } else {
          belowResult = null
          belowY = 0f
        }
      } else {
        belowResult = null
        belowY = 0f
      }

      val bottomPx = if (belowResult != null) {
        belowY + belowResult.size.height
      } else {
        max(sideY + sideResult.size.height.toFloat(), dropY + dropResult.size.height.toFloat())
      }

      cache.keyWidth = maxWidthPx
      cache.dropResult = dropResult
      cache.sideResult = sideResult
      cache.belowResult = belowResult
      cache.dropX = -glyphLeft
      cache.dropY = dropY
      cache.sideX = sideX.toFloat()
      cache.sideY = sideY
      cache.belowY = belowY
      cache.totalHeight = ceil(bottomPx).toInt().coerceAtLeast(1)
    }
    layout(maxWidthPx, cache.totalHeight) {}
  }
}

/**
 * Hero Moment #2: Cohesive primary-axis editorial entrance for the chapter header.
 * Uses `slowSpatial` for vertical settle and `defaultEffects` (zero overshoot) for opacity.
 */
@Composable
private fun EditorialChapterHeader(
  chapterId: String,
  eyebrow: String,
  title: String,
  japanese: String,
  kindPrefix: String,
  words: Int,
  readingWpm: Int,
  onSurfaceColor: Color,
  animateEntrance: Boolean,
  reducedMotion: Boolean,
) {
  val density = LocalDensity.current
  val initialShiftPx = remember(density) { with(density) { 14.dp.toPx() } }
  val offsetAnim = remember(chapterId) { Animatable(if (animateEntrance) initialShiftPx else 0f) }
  val alphaAnim = remember(chapterId) { Animatable(if (animateEntrance) 0f else 1f) }
  val spatialSettleSpec = KasaneruMotion.slowSpatial<Float>(reducedMotion)
  val effectsFadeSpec = KasaneruMotion.slowEffects<Float>(reducedMotion)

  LaunchedEffect(chapterId, animateEntrance) {
    if (animateEntrance) {
      launch { offsetAnim.animateTo(0f, animationSpec = spatialSettleSpec) }
      launch { alphaAnim.animateTo(1f, animationSpec = effectsFadeSpec) }
    } else {
      offsetAnim.snapTo(0f)
      alphaAnim.snapTo(1f)
    }
  }

  Column(
    modifier = Modifier
      .widthIn(max = ReaderMaxMeasure)
      .fillMaxWidth()
      .padding(top = 8.dp, bottom = 24.dp)
      .graphicsLayer {
        translationY = offsetAnim.value
        alpha = alphaAnim.value.coerceIn(0f, 1f)
      },
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = eyebrow.uppercase(),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
      textAlign = TextAlign.Center,
    )
    val titleStyle = if (title.length > 26) {
      KasaneruEmphasizedTypography.headlineSmall
    } else {
      KasaneruEmphasizedTypography.headlineMedium
    }
    ChapterTitleText(
      title = title,
      style = titleStyle,
      color = onSurfaceColor,
      textAlign = TextAlign.Center,
      animate = !reducedMotion,
      variant = TitleEchoVariant.Header,
      settleOnEnter = true,
      modifier = Modifier.semantics { heading() },
    )
    if (japanese.isNotBlank()) {
      JapaneseTitleText(
        japanese = japanese,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 3.sp,
        textAlign = TextAlign.Center,
        animate = !reducedMotion,
        variant = TitleEchoVariant.Header,
        settleOnEnter = true,
      )
    }
    val metaLine = buildString {
      if (kindPrefix.isNotBlank()) {
        append("$kindPrefix · ")
      }
      append(minutesLabelRu(minutesForWords(words, readingWpm)))
      append(" · ${formatNumberRu(words)} ${pluralRu(words, "слово", "слова", "слов")}")
    }
    Text(
      text = metaLine,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(8.dp))
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .fillMaxWidth(0.55f)
        .clearAndSetSemantics {},
    ) {
      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
      Text(text = "◇", color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
      HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ChapterScrubberDock(
  listState: LazyListState,
  totalParagraphs: Int,
  totalWords: Int,
  readingWpm: Int,
  progressProvider: () -> Float,
  sectionMarkers: List<ChapterSectionMarker>,
  preScrubAnchor: Int,
  reducedMotion: Boolean,
  onQuickCycleTheme: () -> Unit,
  onRememberAnchor: (Int) -> Unit,
  onJumpToItem: (Int, (() -> Unit)?) -> Unit,
  onReturnToAnchor: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val currentItem by remember(listState, totalParagraphs) {
    derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, totalParagraphs) }
  }
  var dragging by remember { mutableStateOf(false) }
  val sliderState = remember(totalParagraphs) {
    SliderState(
      currentItem.toFloat().coerceIn(0f, totalParagraphs.toFloat().coerceAtLeast(1f)),
      0,
      0f..totalParagraphs.toFloat().coerceAtLeast(1f),
    )
  }
  LaunchedEffect(currentItem, dragging) {
    if (!dragging) {
      sliderState.value = currentItem.toFloat().coerceIn(0f, totalParagraphs.toFloat().coerceAtLeast(1f))
    }
  }
  val displayIdx = (if (dragging) sliderState.value.roundToInt() else currentItem).coerceIn(0, totalParagraphs)

  val pctInt by remember(dragging, displayIdx, totalParagraphs, progressProvider) {
    derivedStateOf {
      val displayProgress = if (dragging && totalParagraphs > 0) {
        (displayIdx.toFloat() / totalParagraphs.toFloat()).coerceIn(0f, 1f)
      } else {
        progressProvider()
      }
      if (displayProgress.isFinite()) (displayProgress.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100) else 0
    }
  }
  val statusLabel = remember(pctInt, totalWords, readingWpm) {
    formatReadingStatus(pctInt / 100f, totalWords, readingWpm).second
  }
  val activeSection = remember(sectionMarkers, displayIdx) {
    sectionMarkers.lastOrNull { it.itemIndex <= displayIdx }
  }
  var lastHapticSectionIndex by remember { mutableIntStateOf(-1) }
  LaunchedEffect(dragging, activeSection?.itemIndex) {
    val secIdx = activeSection?.itemIndex ?: -1
    if (dragging && secIdx != lastHapticSectionIndex) {
      lastHapticSectionIndex = secIdx
      if (secIdx >= 0) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
      }
    } else if (!dragging) {
      lastHapticSectionIndex = secIdx
    }
  }

  val showReturnAction = preScrubAnchor >= 0 && preScrubAnchor != currentItem
  val fastFade = KasaneruMotion.fastEffects<Float>(reducedMotion)

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = 12.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    LiquidGlassIsland(
      shape = RoundedCornerShape(28.dp),
      elevation = 8.dp,
      modifier = Modifier
        .widthIn(max = ReaderMaxMeasure)
        .fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
        // Unified status + paragraph / return row (stabilized height prevents 32dp vertical jump)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 40.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (activeSection != null) {
              "Раздел ${activeSection.label} · $statusLabel"
            } else {
              statusLabel
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )

          AnimatedContent(
            targetState = showReturnAction,
            transitionSpec = {
              fadeIn(animationSpec = fastFade) togetherWith fadeOut(animationSpec = fastFade)
            },
            label = "scrubberTrailingActionTransition",
          ) { canReturn ->
            if (canReturn) {
              TextButton(
                onClick = onReturnToAnchor,
                shapes = ButtonDefaults.shapes(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
              ) {
                Text("Назад", style = KasaneruEmphasizedTypography.labelLarge)
              }
            } else {
              Text(
                text = if (displayIdx == 0) "Титул" else "абз. $displayIdx/$totalParagraphs",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Scrubber row with section tick marks pinned along the track
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = {
              onRememberAnchor(currentItem)
              onJumpToItem(0, null)
            },
          ) {
            Icon(
              imageVector = KasaneruIcons.VerticalAlignTop,
              contentDescription = "В начало главы",
              modifier = Modifier.size(20.dp),
            )
          }

          Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
          ) {
            Slider(
              state = sliderState,
              colors = SliderDefaults.colors(
                inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
              ),
              onValueChange = { v ->
                if (!dragging) {
                  dragging = true
                  onRememberAnchor(currentItem)
                }
                sliderState.value = v
                onJumpToItem(v.roundToInt().coerceIn(0, totalParagraphs), null)
              },
              onValueChangeFinished = {
                val finalTarget = sliderState.value.roundToInt().coerceIn(0, totalParagraphs)
                onJumpToItem(finalTarget) { dragging = false }
              },
              modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = "Быстрая перемотка по абзацам" },
            )

            // Pinned visual ticks on the slider track showing where each section starts
            if (sectionMarkers.isNotEmpty() && totalParagraphs > 0) {
              val tickColor = MaterialTheme.colorScheme.onPrimaryContainer
              val tickActiveColor = MaterialTheme.colorScheme.primary
              Canvas(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(14.dp)
                  .padding(horizontal = 10.dp)
                  .align(Alignment.BottomCenter),
              ) {
                val trackWidth = size.width
                val yCenter = size.height * 0.55f
                sectionMarkers.forEach { marker ->
                  val fraction = (marker.itemIndex.toFloat() / totalParagraphs.toFloat()).coerceIn(0f, 1f)
                  val x = trackWidth * fraction
                  val isCurrent = activeSection?.itemIndex == marker.itemIndex
                  drawCircle(
                    color = if (isCurrent) tickActiveColor else tickColor.copy(alpha = 0.55f),
                    radius = if (isCurrent) 3.dp.toPx() else 2.dp.toPx(),
                    center = Offset(x, yCenter),
                  )
                }
              }
            }
          }

          IconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onQuickCycleTheme()
            },
          ) {
            Icon(
              imageVector = KasaneruIcons.Contrast,
              contentDescription = "Быстро сменить тему оформления",
              modifier = Modifier.size(20.dp),
            )
          }
        }

        // Pinned section quick-jump chips when the chapter has numbered sections
        if (sectionMarkers.isNotEmpty()) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState())
              .selectableGroup()
              .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            SectionJumpPill(
              label = "Титул",
              selected = activeSection == null,
              reducedMotion = reducedMotion,
              onClick = {
                onRememberAnchor(currentItem)
                onJumpToItem(0, null)
              },
            )
            sectionMarkers.forEach { marker ->
              SectionJumpPill(
                label = "Раздел ${marker.label}",
                selected = activeSection?.itemIndex == marker.itemIndex,
                reducedMotion = reducedMotion,
                onClick = {
                  onRememberAnchor(currentItem)
                  onJumpToItem(marker.itemIndex, null)
                },
              )
            }
          }
        }
      }
    }
    }
  }
}

@Composable
private fun SectionJumpPill(
  label: String,
  selected: Boolean,
  reducedMotion: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val pillShape = rememberExpressiveSelectableShape(
    selected = selected,
    interactionSource = interactionSource,
    unselectedRadius = 18.dp,
    selectedRadius = 9.dp,
    pressedRadius = 6.dp,
    reducedMotion = reducedMotion,
  )
  val containerColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceContainer
    },
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "sectionPillBg",
  )
  val textColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    },
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "sectionPillFg",
  )

  Box(
    modifier = Modifier
      .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
      .clip(pillShape)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        role = Role.Tab,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = pillShape,
      color = containerColor,
      border = if (selected) {
        null
      } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
      },
      modifier = Modifier.defaultMinSize(minHeight = 36.dp),
    ) {
      Box(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          style = if (selected) KasaneruEmphasizedTypography.labelMedium else MaterialTheme.typography.labelMedium,
          color = textColor,
          maxLines = 1,
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ParagraphActionSheet(
  paragraphIndex: Int,
  plainText: String,
  isBookmarked: Boolean,
  existingNote: String,
  reducedMotion: Boolean,
  onToggleBookmark: () -> Unit,
  onSaveNote: (String) -> Unit,
  onOpenQuoteCard: () -> Unit,
  onCopyParagraph: () -> Unit,
  onShareParagraph: () -> Unit,
  onDismiss: () -> Unit,
) {
  var noteDraft by remember(paragraphIndex, existingNote) { mutableStateOf(existingNote) }
  var showNoteEditor by remember(paragraphIndex, existingNote) { mutableStateOf(existingNote.isNotBlank()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    shape = KasaneruExtendedShapes.extraLargeTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Абзац ${paragraphIndex + 1}",
        style = KasaneruEmphasizedTypography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.semantics { heading() },
      )
      Text(
        text = plainText,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
      )
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      FilledTonalButton(
        onClick = onToggleBookmark,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = if (isBookmarked) KasaneruIcons.Bookmark else KasaneruIcons.BookmarkBorder,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (isBookmarked) "Удалить из закладок" else "Добавить в закладки",
          style = KasaneruEmphasizedTypography.labelLarge,
        )
      }

      if (!showNoteEditor) {
        OutlinedButton(
          onClick = { showNoteEditor = true },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = KasaneruIcons.EditNote,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text("Добавить заметку к абзацу")
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = noteDraft,
            onValueChange = { if (it.length <= 400) noteDraft = it },
            label = { Text("Личная заметка") },
            placeholder = { Text("Теория, номер петли или впечатление…") },
            minLines = 2,
            maxLines = 4,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            FilledTonalButton(
              onClick = { onSaveNote(noteDraft) },
              shapes = ButtonDefaults.shapes(),
            ) {
              Text("Сохранить заметку", style = KasaneruEmphasizedTypography.labelLarge)
            }
          }
        }
      }

      OutlinedButton(
        onClick = onOpenQuoteCard,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = KasaneruIcons.ImageCard,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text("Оформить карточку цитаты")
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onCopyParagraph,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = KasaneruIcons.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Копировать", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onShareParagraph,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = KasaneruIcons.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text("Поделиться", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterBookmarksSheet(
  bookmarks: List<ParagraphBookmark>,
  reducedMotion: Boolean,
  onJumpToParagraph: (Int) -> Unit,
  onCopyQuote: (String) -> Unit,
  onShareQuote: (String) -> Unit,
  onOpenQuoteCard: (String) -> Unit,
  onDeleteBookmark: (ParagraphBookmark) -> Unit,
  onDismiss: () -> Unit,
) {
  val accent = MaterialTheme.colorScheme.primary
  val fastFade = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val itemFadeSpec = if (reducedMotion) null else KasaneruMotion.fastEffects<Float>(false)
  val itemPlacementSpec = if (reducedMotion) null else KasaneruMotion.defaultSpatial<IntOffset>(false)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    shape = KasaneruExtendedShapes.extraLargeTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Закладки в главе",
        style = KasaneruEmphasizedTypography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
      )

      AnimatedContent(
        targetState = bookmarks.isEmpty(),
        transitionSpec = {
          fadeIn(animationSpec = fastFade) togetherWith fadeOut(animationSpec = fastFade)
        },
        label = "chapterBookmarksEmptyTransition",
      ) { isEmpty ->
        if (isEmpty) {
          Text(
            text = "В этой главе пока нет закладок. Удерживайте любой абзац пальцем, чтобы выделить его и добавить сюда.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp),
          )
        } else {
          val sortedBookmarks = remember(bookmarks) { bookmarks.sortedBy { it.paragraphIndex } }
          LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            items(sortedBookmarks, key = { it.key }) { bm ->
              val itemInteraction = remember { MutableInteractionSource() }
              val itemShape = rememberExpressivePressShape(
                interactionSource = itemInteraction,
                restingRadius = 14.dp,
                pressedRadius = 8.dp, // 28dp sheet - 20dp padding = 8dp optical roundness
                reducedMotion = reducedMotion,
              )

              Card(
                onClick = { onJumpToParagraph(bm.paragraphIndex) },
                interactionSource = itemInteraction,
                shape = itemShape,
                colors = CardDefaults.cardColors(
                  containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .animateItem(
                    fadeInSpec = itemFadeSpec,
                    placementSpec = itemPlacementSpec,
                    fadeOutSpec = itemFadeSpec,
                  ),
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                      drawRect(
                        color = accent,
                        size = Size(3.dp.toPx(), size.height),
                      )
                    }
                    .padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 4.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text(
                    text = "Абзац ${bm.paragraphIndex + 1}",
                    style = KasaneruEmphasizedTypography.labelMedium,
                    color = accent,
                  )
                  Text(
                    text = bm.snippet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                  )
                  if (bm.note.isNotBlank()) {
                    Surface(
                      color = MaterialTheme.colorScheme.surfaceContainerHigh,
                      shape = MaterialTheme.shapes.small,
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                      ) {
                        Icon(
                          imageVector = KasaneruIcons.EditNote,
                          contentDescription = "Заметка",
                          tint = accent,
                          modifier = Modifier.size(15.dp),
                        )
                        Text(
                          text = bm.note,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    IconButton(onClick = { onOpenQuoteCard(bm.snippet) }) {
                      Icon(
                        imageVector = KasaneruIcons.ImageCard,
                        contentDescription = "Карточка цитаты",
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    IconButton(onClick = { onCopyQuote(bm.snippet) }) {
                      Icon(
                        imageVector = KasaneruIcons.ContentCopy,
                        contentDescription = "Скопировать цитату",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    IconButton(onClick = { onShareQuote(bm.snippet) }) {
                      Icon(
                        imageVector = KasaneruIcons.Share,
                        contentDescription = "Поделиться цитатой",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = { onDeleteBookmark(bm) }) {
                      Icon(
                        imageVector = KasaneruIcons.DeleteOutline,
                        contentDescription = "Удалить закладку",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun PagerCard(
  direction: String,
  title: String,
  isForward: Boolean,
  emphasized: Boolean,
  reducedMotion: Boolean,
  onClick: () -> Unit,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val cardShape = rememberExpressivePressShape(
    interactionSource = interactionSource,
    restingRadius = if (emphasized) 20.dp else 16.dp,
    pressedRadius = 10.dp,
    reducedMotion = reducedMotion,
  )
  val pressShift by rememberPressProgress(interactionSource, reducedMotion)
  val arrowShift = if (isForward) pressShift else -pressShift

  if (emphasized) {
    Card(
      onClick = onClick,
      interactionSource = interactionSource,
      modifier = Modifier.fillMaxWidth(),
      shape = cardShape,
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      ),
    ) {
      PagerCardContent(
        direction = direction,
        title = title,
        isForward = isForward,
        arrowOffsetX = arrowShift,
        directionColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        titleColor = MaterialTheme.colorScheme.onPrimaryContainer,
        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
  } else {
    OutlinedCard(
      onClick = onClick,
      interactionSource = interactionSource,
      modifier = Modifier.fillMaxWidth(),
      shape = cardShape,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      colors = CardDefaults.outlinedCardColors(
        containerColor = MaterialTheme.colorScheme.surface,
      ),
    ) {
      PagerCardContent(
        direction = direction,
        title = title,
        isForward = isForward,
        arrowOffsetX = arrowShift,
        directionColor = MaterialTheme.colorScheme.onSurfaceVariant,
        titleColor = MaterialTheme.colorScheme.onSurface,
        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PagerCardContent(
  direction: String,
  title: String,
  isForward: Boolean,
  arrowOffsetX: androidx.compose.ui.unit.Dp,
  directionColor: Color,
  titleColor: Color,
  iconTint: Color,
) {
  val seal = LocalTitleEchoColor.current
  val accent = MaterialTheme.colorScheme.primary
  val styledTitle = remember(title, titleColor, seal, accent) {
    formatChapterTitle(title, titleColor, seal, accent)
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 18.dp, vertical = 16.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (!isForward) {
      Icon(
        imageVector = KasaneruIcons.ArrowBack,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier
          .size(20.dp)
          .offset(x = arrowOffsetX),
      )
    }
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = direction.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = directionColor,
      )
      Text(
        text = styledTitle,
        style = KasaneruEmphasizedTypography.chapterItemTitle,
        color = titleColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
    if (isForward) {
      Icon(
        imageVector = KasaneruIcons.ArrowForward,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier
          .size(20.dp)
          .offset(x = arrowOffsetX),
      )
    }
  }
}

@Composable
internal fun ChapterIllustration(
  spec: ChapterImageSpec,
  onOpenLightbox: (ImageBitmap) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var bitmap by remember(spec.url) { mutableStateOf(IllustrationCache.peekMemory(spec.url)) }
  val cachedAspectRatio = remember(spec.url) { IllustrationCache.peekAspectRatio(spec.url) }
  var errorMessage by remember(spec.url) { mutableStateOf<String?>(null) }
  var retryNonce by remember(spec.url) { mutableIntStateOf(0) }

  LaunchedEffect(spec.url, retryNonce) {
    if (retryNonce == 0 && bitmap != null) return@LaunchedEffect
    errorMessage = null
    when (
      val res = IllustrationCache.loadResult(
        context = context,
        url = spec.url,
        forceRefresh = retryNonce > 0,
      )
    ) {
      is IllustrationLoadResult.Success -> {
        bitmap = res.bitmap
      }
      is IllustrationLoadResult.Failure -> {
        errorMessage = res.reasonRu
      }
    }
  }

  val img = bitmap
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    when {
      img != null -> {
        val ratio = (img.width.toFloat() / img.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2.5f)
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(ratio)
            .clickable(
              onClickLabel = "Открыть иллюстрацию на весь экран",
              onClick = { onOpenLightbox(img) },
            ),
        ) {
          Image(
            bitmap = img,
            contentDescription = spec.alt.ifBlank { "Иллюстрация. Нажмите, чтобы увеличить" },
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxSize(),
          )
          Surface(
            color = Color.Black.copy(alpha = 0.62f),
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(10.dp),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = KasaneruIcons.ZoomIn,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "Увеличить",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.92f),
              )
            }
          }
        }
      }
      errorMessage != null -> {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp, horizontal = 16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = errorMessage ?: "Не удалось загрузить иллюстрацию",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          TextButton(onClick = { retryNonce += 1 }) {
            Icon(
              imageVector = KasaneruIcons.Refresh,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text("Повторить")
          }
        }
      }
      else -> {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .then(
              if (cachedAspectRatio != null) {
                Modifier.aspectRatio(cachedAspectRatio)
              } else {
                Modifier.height(220.dp)
              },
            )
            .semantics { contentDescription = "Загрузка иллюстрации" },
          contentAlignment = Alignment.Center,
        ) {
          ExpressiveLoadingIndicator(size = 36.dp)
        }
      }
    }
  }
}

@Composable
private fun IllustrationLightboxDialog(
  spec: ChapterImageSpec,
  image: ImageBitmap,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val reducedMotion = LocalReducedMotion.current
  val scope = rememberCoroutineScope()
  val scaleAnim = remember { Animatable(1f) }
  val offsetXAnim = remember { Animatable(0f) }
  val offsetYAnim = remember { Animatable(0f) }
  var containerSize by remember { mutableStateOf(IntSize.Zero) }
  var controlsVisible by remember { mutableStateOf(true) }

  val minScale = 1f
  val maxScale = 5f
  val doubleTapScale = 2.75f

  fun clampOffset(targetScale: Float, rawX: Float, rawY: Float): Offset {
    if (targetScale <= 1.01f || containerSize.width <= 0 || containerSize.height <= 0) {
      return Offset.Zero
    }
    val cw = containerSize.width.toFloat()
    val ch = containerSize.height.toFloat()
    val imgRatio = image.width.toFloat() / image.height.coerceAtLeast(1).toFloat()
    val containerRatio = cw / ch
    val fittedW: Float
    val fittedH: Float
    if (imgRatio > containerRatio) {
      fittedW = cw
      fittedH = cw / imgRatio
    } else {
      fittedH = ch
      fittedW = ch * imgRatio
    }
    val maxX = ((fittedW * targetScale - cw) / 2f).coerceAtLeast(0f)
    val maxY = ((fittedH * targetScale - ch) / 2f).coerceAtLeast(0f)
    return Offset(
      x = rawX.coerceIn(-maxX, maxX),
      y = rawY.coerceIn(-maxY, maxY),
    )
  }

  val zoomAnimSpec = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  fun animateToTransform(targetScale: Float, targetOffset: Offset) {
    val clampedScale = targetScale.coerceIn(minScale, maxScale)
    val clamped = clampOffset(clampedScale, targetOffset.x, targetOffset.y)
    scope.launch { scaleAnim.animateTo(clampedScale, zoomAnimSpec) }
    scope.launch { offsetXAnim.animateTo(clamped.x, zoomAnimSpec) }
    scope.launch { offsetYAnim.animateTo(clamped.y, zoomAnimSpec) }
  }

  val pctInt by remember {
    derivedStateOf { (scaleAnim.value * 100f).roundToInt().coerceIn(100, 500) }
  }
  val isZoomed by remember {
    derivedStateOf { scaleAnim.value > 1.04f }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.96f))
        .onSizeChanged { containerSize = it }
        .pointerInput(image) {
          detectTapGestures(
            onTap = { controlsVisible = !controlsVisible },
            onDoubleTap = { tapOffset ->
              if (scaleAnim.value > 1.15f) {
                animateToTransform(1f, Offset.Zero)
              } else {
                val cx = containerSize.width / 2f
                val cy = containerSize.height / 2f
                val ox = tapOffset.x - cx
                val oy = tapOffset.y - cy
                val nextOffset = Offset(
                  x = -ox * (doubleTapScale - 1f),
                  y = -oy * (doubleTapScale - 1f),
                )
                animateToTransform(doubleTapScale, nextOffset)
              }
            },
          )
        }
        .pointerInput(image) {
          detectTransformGestures { centroid, pan, zoom, _ ->
            val oldScale = scaleAnim.value
            val newScale = (oldScale * zoom).coerceIn(minScale, maxScale)
            val cx = containerSize.width / 2f
            val cy = containerSize.height / 2f
            val ratio = newScale / oldScale.coerceAtLeast(0.01f)
            val ox = centroid.x - cx
            val oy = centroid.y - cy
            val rawX = ox - (ox - offsetXAnim.value) * ratio + pan.x
            val rawY = oy - (oy - offsetYAnim.value) * ratio + pan.y
            val clamped = clampOffset(newScale, rawX, rawY)
            scope.launch {
              scaleAnim.snapTo(newScale)
              offsetXAnim.snapTo(clamped.x)
              offsetYAnim.snapTo(clamped.y)
            }
          }
        },
    ) {
      Image(
        bitmap = image,
        contentDescription = spec.alt.ifBlank { "Иллюстрация" },
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .align(Alignment.Center)
          .graphicsLayer {
            scaleX = scaleAnim.value
            scaleY = scaleAnim.value
            translationX = offsetXAnim.value
            translationY = offsetYAnim.value
          },
      )

      val hudFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)

      // Top bar: zoom controls + open original + close
      AnimatedVisibility(
        visible = controlsVisible,
        enter = fadeIn(animationSpec = hudFadeSpec),
        exit = fadeOut(animationSpec = hudFadeSpec),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .background(
              Brush.verticalGradient(
                listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent),
              ),
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            color = Color.Black.copy(alpha = 0.62f),
            shape = CircleShape,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 4.dp),
            ) {
              IconButton(
                onClick = {
                  val target = (scaleAnim.value / 1.5f).coerceAtLeast(minScale)
                  val ratio = target / scaleAnim.value.coerceAtLeast(0.01f)
                  animateToTransform(
                    target,
                    Offset(offsetXAnim.value * ratio, offsetYAnim.value * ratio),
                  )
                },
                enabled = isZoomed,
                modifier = Modifier.size(38.dp),
              ) {
                Icon(
                  imageVector = KasaneruIcons.Remove,
                  contentDescription = "Уменьшить",
                  tint = if (isZoomed) Color.White else Color.White.copy(alpha = 0.35f),
                  modifier = Modifier.size(18.dp),
                )
              }
              TextButton(
                onClick = { animateToTransform(1f, Offset.Zero) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                modifier = Modifier.height(36.dp),
              ) {
                Text(
                  text = "$pctInt%",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                )
              }
              IconButton(
                onClick = {
                  val target = (scaleAnim.value * 1.5f).coerceAtMost(maxScale)
                  val ratio = target / scaleAnim.value.coerceAtLeast(0.01f)
                  animateToTransform(
                    target,
                    Offset(offsetXAnim.value * ratio, offsetYAnim.value * ratio),
                  )
                },
                enabled = scaleAnim.value < maxScale - 0.05f,
                modifier = Modifier.size(38.dp),
              ) {
                Icon(
                  imageVector = KasaneruIcons.Add,
                  contentDescription = "Увеличить",
                  tint = if (scaleAnim.value < maxScale - 0.05f) Color.White else Color.White.copy(alpha = 0.35f),
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              color = Color.Black.copy(alpha = 0.62f),
              shape = CircleShape,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
              IconButton(
                onClick = {
                  runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(spec.url)))
                  }
                },
                modifier = Modifier.size(40.dp),
              ) {
                Icon(
                  imageVector = KasaneruIcons.OpenInBrowser,
                  contentDescription = "Открыть оригинал в браузере",
                  tint = Color.White,
                  modifier = Modifier.size(19.dp),
                )
              }
            }
            Surface(
              color = Color.Black.copy(alpha = 0.62f),
              shape = CircleShape,
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            ) {
              IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp),
              ) {
                Icon(
                  imageVector = KasaneruIcons.Close,
                  contentDescription = "Закрыть просмотр иллюстрации",
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }

      // Bottom caption & gesture hint
      AnimatedVisibility(
        visible = controlsVisible,
        enter = fadeIn(animationSpec = hudFadeSpec),
        exit = fadeOut(animationSpec = hudFadeSpec),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 16.dp),
      ) {
        Surface(
          color = Color.Black.copy(alpha = 0.68f),
          shape = MaterialTheme.shapes.medium,
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            if (spec.alt.isNotBlank()) {
              Text(
                text = spec.alt,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                textAlign = TextAlign.Center,
              )
            }
            Text(
              text = if (isZoomed) {
                "Двойное нажатие — сбросить масштаб"
              } else {
                "Двойное нажатие или сведение пальцев — масштаб"
              },
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.68f),
              textAlign = TextAlign.Center,
            )
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterTocSheet(
  chapters: List<ChapterMeta>,
  chapterNumbers: Map<String, Int?>,
  progressMap: Map<String, ChapterProgress>,
  cachedIds: Set<String>,
  currentChapterId: String,
  onSelectChapter: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val initialTocIndex = remember(chapters, currentChapterId) {
    val idx = chapters.indexOfFirst { it.id == currentChapterId }
    if (idx > 1) (idx - 2).coerceAtLeast(0) else 0
  }
  val tocListState = rememberLazyListState(initialFirstVisibleItemIndex = initialTocIndex)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    shape = KasaneruExtendedShapes.extraLargeTop,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Содержание",
        style = KasaneruEmphasizedTypography.headlineSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
      )
      LazyColumn(
        state = tocListState,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        items(chapters, key = { "toc-${it.id}" }, contentType = { "toc-item" }) { ch ->
          val isCurrent = ch.id == currentChapterId
          val num = chapterNumbers[ch.id]
          val progress = progressMap[ch.id]
          val isDone = progress != null && (progress.done || progress.pct >= 0.98f)
          val pctInt = progress?.pct?.takeIf { !isDone && it > 0.02f }?.let { (it * 100f).roundToInt() }
          val isCached = ch.id in cachedIds

          Surface(
            onClick = { onSelectChapter(ch.id) },
            shape = MaterialTheme.shapes.medium,
            color = if (isCurrent) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              Color.Transparent
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = num?.toString()?.padStart(2, '0') ?: "◇",
                style = if (isCurrent) KasaneruEmphasizedTypography.labelLarge else MaterialTheme.typography.labelLarge,
                color = if (isCurrent) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
              )
              Text(
                text = ch.title,
                style = if (isCurrent) KasaneruEmphasizedTypography.titleMedium else MaterialTheme.typography.titleMedium,
                color = if (isCurrent) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurface
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                if (isCached) {
                  Icon(
                    imageVector = KasaneruIcons.CloudDone,
                    contentDescription = "Сохранено офлайн",
                    tint = if (isCurrent) {
                      MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                    } else {
                      MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp),
                  )
                }
                if (isDone) {
                  Icon(
                    imageVector = KasaneruIcons.Check,
                    contentDescription = "Прочитана",
                    tint = if (isCurrent) {
                      MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                      MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(16.dp),
                  )
                } else if (pctInt != null) {
                  Text(
                    text = "$pctInt%",
                    style = KasaneruEmphasizedTypography.labelSmall,
                    color = if (isCurrent) {
                      MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                      MaterialTheme.colorScheme.primary
                    },
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
