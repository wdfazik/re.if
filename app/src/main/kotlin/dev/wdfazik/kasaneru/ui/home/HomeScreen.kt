package dev.wdfazik.kasaneru.ui.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.wdfazik.kasaneru.data.CatalogResponse
import dev.wdfazik.kasaneru.data.ChapterKind
import dev.wdfazik.kasaneru.data.ChapterMeta
import dev.wdfazik.kasaneru.data.ChapterProgress
import dev.wdfazik.kasaneru.data.HomeFilter
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.ParagraphBookmark
import dev.wdfazik.kasaneru.data.computeChapterNumbers
import dev.wdfazik.kasaneru.data.minutesForWords
import dev.wdfazik.kasaneru.data.minutesLabelRu
import dev.wdfazik.kasaneru.data.pluralRu
import dev.wdfazik.kasaneru.ui.HomeUiState
import dev.wdfazik.kasaneru.ui.components.AboutDialog
import dev.wdfazik.kasaneru.ui.components.ChapterTitleText
import dev.wdfazik.kasaneru.ui.components.ExpressiveLoadingIndicator
import dev.wdfazik.kasaneru.ui.components.JapaneseTitleText
import dev.wdfazik.kasaneru.ui.components.KasaneruIcons
import dev.wdfazik.kasaneru.ui.components.LiquidGlassIsland
import dev.wdfazik.kasaneru.ui.components.QuoteCardSheet
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import dev.wdfazik.kasaneru.ui.theme.KasaneruExpressiveShapes
import dev.wdfazik.kasaneru.ui.theme.KasaneruExtendedShapes
import dev.wdfazik.kasaneru.ui.theme.KasaneruMotion
import dev.wdfazik.kasaneru.ui.theme.rememberExpressivePressShape
import dev.wdfazik.kasaneru.ui.theme.rememberExpressiveSelectableShape
import dev.wdfazik.kasaneru.ui.theme.rememberPressProgress
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val ChapterRowShapeSingle = RoundedCornerShape(16.dp)
private val ChapterRowShapeFirst = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
private val ChapterRowShapeMiddle = RoundedCornerShape(4.dp)
private val ChapterRowShapeLast = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
private val ChapterBadgeShapeInProgress = RoundedCornerShape(12.dp)
private val ChapterBadgeShapeIdle = RoundedCornerShape(8.dp)

private enum class HomeBodyState {
  LOADING,
  ERROR,
  READY,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
  state: HomeUiState,
  activeRoute: IfRoute,
  baseUrl: String,
  readingWpm: Int = 200,
  progressMap: Map<String, ChapterProgress>,
  bookmarks: List<ParagraphBookmark>,
  lastChapterId: String?,
  events: SharedFlow<String>,
  onSelectRoute: (IfRoute) -> Unit,
  onOpenChapter: (chapterId: String, jumpToParagraph: Int, searchQuery: String) -> Unit,
  onRefresh: () -> Unit,
  onDownloadAll: () -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onFilterChange: (HomeFilter) -> Unit,
  onToggleSort: () -> Unit,
  onSetChapterDone: (String, Boolean) -> Unit,
  onResetChapterProgress: (String) -> Unit,
  onDownloadSingleChapter: (ChapterMeta) -> Unit,
  onDeleteSingleChapterCache: (ChapterMeta) -> Unit,
  onRemoveBookmark: (String, Int) -> Unit,
  onRestoreBookmark: (ParagraphBookmark) -> Unit,
  ostEnabled: Boolean = false,
  ostPlaying: Boolean = false,
  onOpenOstSettings: () -> Unit = {},
  onOpenSettings: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val layoutDir = LocalLayoutDirection.current
  val reducedMotion = LocalReducedMotion.current

  var showAbout by rememberSaveable { mutableStateOf(false) }
  var showSearch by rememberSaveable { mutableStateOf(false) }
  var showOverflowMenu by remember { mutableStateOf(false) }
  var actionTargetChapter by remember { mutableStateOf<ChapterMeta?>(null) }
  var quoteCardTarget by remember { mutableStateOf<ParagraphBookmark?>(null) }
  var lastChapterFilter by rememberSaveable { mutableStateOf(HomeFilter.ALL) }
  var topHeaderHeightPx by remember { mutableIntStateOf(0) }
  var bottomDockHeightPx by remember { mutableIntStateOf(0) }

  val chaptersListState = rememberSaveable(activeRoute, saver = LazyListState.Saver) { LazyListState() }
  val bookmarksListState = rememberSaveable(activeRoute, saver = LazyListState.Saver) { LazyListState() }
  val isBookmarksTab = state.filter == HomeFilter.BOOKMARKS
  val searchActive = showSearch || state.searchQuery.isNotEmpty()
  val keyboardController = LocalSoftwareKeyboardController.current

  val closeSearch = {
    keyboardController?.hide()
    if (state.searchQuery.isNotEmpty()) onSearchQueryChange("")
    showSearch = false
  }

  BackHandler(enabled = searchActive) {
    closeSearch()
  }

  LaunchedEffect(activeRoute) {
    showSearch = false
    actionTargetChapter = null
  }

  LaunchedEffect(state.filter) {
    if (state.filter != HomeFilter.BOOKMARKS) {
      lastChapterFilter = state.filter
    }
  }

  LaunchedEffect(events) {
    events.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  val dl = state.downloadProgress
  val allCached = remember(state.catalog, state.cachedIds) {
    state.catalog != null &&
      state.catalog.chapters.isNotEmpty() &&
      state.catalog.chapters.all { it.id in state.cachedIds }
  }
  val primaryColor = MaterialTheme.colorScheme.primary
  val appBarTitle = remember(primaryColor, activeRoute) {
    buildAnnotatedString {
      withStyle(SpanStyle(color = primaryColor)) { append("Re:") }
      append("IF · ${activeRoute.displayName}")
    }
  }
  val pullToRefreshState = rememberPullToRefreshState()

  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val fastScaleSpec = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  val defaultFadeSpec = KasaneruMotion.defaultEffects<Float>(reducedMotion)

  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val bottomSystemInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
  val bottomSystemInsetDp = bottomSystemInsets.asPaddingValues().calculateBottomPadding()
  val fallbackTopInset = statusBarTop + 92.dp
  val measuredTopInset = if (topHeaderHeightPx > 0) {
    with(density) { topHeaderHeightPx.toDp() }
  } else {
    fallbackTopInset
  }
  val dockContentHeightDp = if (bottomDockHeightPx > 0) {
    with(density) { bottomDockHeightPx.toDp() }
  } else {
    74.dp
  }
  val measuredBottomInset = bottomSystemInsetDp + dockContentHeightDp
  val surfaceColor = MaterialTheme.colorScheme.surface

  Scaffold(
    containerColor = surfaceColor,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(
          start = innerPadding.calculateStartPadding(layoutDir),
          end = innerPadding.calculateEndPadding(layoutDir),
        ),
    ) {
      PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        state = pullToRefreshState,
        indicator = {
          PullToRefreshDefaults.LoadingIndicator(
            state = pullToRefreshState,
            isRefreshing = state.isRefreshing,
            modifier = Modifier
              .align(Alignment.TopCenter)
              .padding(top = measuredTopInset),
          )
        },
        modifier = Modifier.fillMaxSize(),
      ) {
        val bodyState = when {
          state.isLoading && state.catalog == null -> HomeBodyState.LOADING
          state.catalog == null -> HomeBodyState.ERROR
          else -> HomeBodyState.READY
        }

        AnimatedContent(
          targetState = bodyState,
          transitionSpec = {
            fadeIn(animationSpec = defaultFadeSpec) togetherWith fadeOut(animationSpec = fastFadeSpec)
          },
          label = "homeBodyStateTransition",
        ) { targetBody ->
          when (targetBody) {
            HomeBodyState.LOADING -> {
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .padding(top = measuredTopInset, bottom = measuredBottomInset)
                  .semantics { contentDescription = "Загрузка оглавления" },
                contentAlignment = Alignment.Center,
              ) {
                ExpressiveLoadingIndicator(size = 56.dp)
              }
            }
            HomeBodyState.ERROR -> {
              ErrorEmptyState(
                message = state.error ?: "Не удалось загрузить оглавление",
                bottomInset = measuredBottomInset,
                reducedMotion = reducedMotion,
                onRetry = onRefresh,
              )
            }
            HomeBodyState.READY -> {
              val catalog = state.catalog
              if (catalog != null) {
                AdaptiveHomeLayout(
                  catalog = catalog,
                  activeRoute = activeRoute,
                  readingWpm = readingWpm,
                  chaptersListState = chaptersListState,
                  bookmarksListState = bookmarksListState,
                  state = state,
                  bookmarks = bookmarks,
                  progressMap = progressMap,
                  lastChapterId = lastChapterId,
                  topInset = measuredTopInset,
                  bottomInset = measuredBottomInset,
                  reducedMotion = reducedMotion,
                  onFilterChange = onFilterChange,
                  onToggleSort = onToggleSort,
                  onOpenChapter = onOpenChapter,
                  onLongPressChapter = { actionTargetChapter = it },
                  onCopyBookmark = { snippet ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Re:IF quote", snippet))
                    scope.launch { snackbarHostState.showSnackbar("Цитата скопирована") }
                  },
                  onShareBookmark = { bm ->
                    val text = "«${bm.snippet.trim()}»\n— Re:Zero · ${activeRoute.tagEn}, ${bm.chapterTitle}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, text)
                    }
                    runCatching { context.startActivity(Intent.createChooser(intent, "Поделиться цитатой")) }
                  },
                  onOpenQuoteCard = { bm -> quoteCardTarget = bm },
                  onRemoveBookmark = { bm ->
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
                )
              }
            }
          }
        }
      }

      // Subtle top fade behind floating M3 header pills (cached per surfaceColor)
      val topScrimBrush = remember(surfaceColor) {
        Brush.verticalGradient(
          colorStops = arrayOf(
            0.00f to surfaceColor.copy(alpha = 0.94f),
            0.42f to surfaceColor.copy(alpha = 0.68f),
            0.78f to surfaceColor.copy(alpha = 0.24f),
            1.00f to Color.Transparent,
          ),
        )
      }
      Box(
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .height(measuredTopInset + 10.dp)
          .background(topScrimBrush),
      )

      // Floating Liquid Glass Top Islands
      HomeTopGlassHeader(
        appBarTitle = appBarTitle,
        activeRoute = activeRoute,
        downloadProgress = dl,
        reducedMotion = reducedMotion,
        onSelectRoute = onSelectRoute,
        modifier = Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .onSizeChanged { if (topHeaderHeightPx != it.height) topHeaderHeightPx = it.height },
      )

      // Subtle bottom fade behind floating M3 bottom dock / search bar extending all the way to the bottom edge
      val bottomScrimBrush = remember(surfaceColor) {
        Brush.verticalGradient(
          colorStops = arrayOf(
            0.00f to Color.Transparent,
            0.30f to surfaceColor.copy(alpha = 0.45f),
            0.70f to surfaceColor.copy(alpha = 0.86f),
            1.00f to surfaceColor.copy(alpha = 0.96f),
          ),
        )
      }
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .height(measuredBottomInset + 18.dp)
          .background(bottomScrimBrush),
      )

      // Bottom chrome stack: lifts smoothly above navigation bar AND software keyboard (IME)
      Column(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .fillMaxWidth()
          .windowInsetsPadding(bottomSystemInsets),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 8.dp),
          )
          HomeJumpToTopButton(
            activeListState = if (isBookmarksTab) bookmarksListState else chaptersListState,
            hasCatalog = state.catalog != null && !searchActive,
            reducedMotion = reducedMotion,
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(bottom = 10.dp),
          )
        }

        AnimatedContent(
          targetState = searchActive,
          transitionSpec = {
            ((fadeIn(animationSpec = fastFadeSpec) + scaleIn(animationSpec = fastScaleSpec, initialScale = 0.96f)) togetherWith
              (fadeOut(animationSpec = fastFadeSpec) + scaleOut(animationSpec = fastScaleSpec, targetScale = 0.96f)))
              .using(SizeTransform(clip = false))
          },
          modifier = Modifier
            .fillMaxWidth()
            .onSizeChanged { if (bottomDockHeightPx != it.height) bottomDockHeightPx = it.height },
          label = "homeBottomChromeMode",
        ) { isSearchMode ->
          if (isSearchMode) {
            BottomSearchBar(
              query = state.searchQuery,
              reducedMotion = reducedMotion,
              onQueryChange = onSearchQueryChange,
              onClose = closeSearch,
              modifier = Modifier.fillMaxWidth(),
            )
          } else {
            HomeBottomGlassDock(
              isBookmarksSelected = isBookmarksTab,
              bookmarksCount = bookmarks.size,
              activeRoute = activeRoute,
              searchActive = false,
              ostEnabled = ostEnabled,
              ostPlaying = ostPlaying,
              hasCatalogChapters = state.catalog != null && state.catalog.chapters.isNotEmpty(),
              allCached = allCached,
              isDownloading = dl != null,
              showOverflowMenu = showOverflowMenu,
              reducedMotion = reducedMotion,
              onSelectChapters = { onFilterChange(lastChapterFilter) },
              onSelectBookmarks = { onFilterChange(HomeFilter.BOOKMARKS) },
              onToggleSearch = { showSearch = true },
              onOpenOstSettings = onOpenOstSettings,
              onOpenSettings = onOpenSettings,
              onOpenOverflowMenu = { showOverflowMenu = true },
              onDismissOverflowMenu = { showOverflowMenu = false },
              onDownloadAll = {
                showOverflowMenu = false
                onDownloadAll()
              },
              onRefresh = {
                showOverflowMenu = false
                onRefresh()
              },
              onShowAbout = {
                showOverflowMenu = false
                showAbout = true
              },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      }
    }
  }

  if (showAbout) {
    AboutDialog(
      route = activeRoute,
      baseUrl = baseUrl,
      onDismiss = { showAbout = false },
    )
  }

  val target = actionTargetChapter
  if (target != null) {
    ChapterActionsSheet(
      chapter = target,
      progress = progressMap[target.id],
      isCached = target.id in state.cachedIds,
      baseUrl = baseUrl,
      onToggleDone = { done ->
        onSetChapterDone(target.id, done)
        actionTargetChapter = null
      },
      onResetProgress = {
        onResetChapterProgress(target.id)
        actionTargetChapter = null
      },
      onDownloadOffline = {
        onDownloadSingleChapter(target)
        actionTargetChapter = null
      },
      onDeleteCache = {
        onDeleteSingleChapterCache(target)
        actionTargetChapter = null
      },
      onDismiss = { actionTargetChapter = null },
    )
  }

  val cardTarget = quoteCardTarget
  if (cardTarget != null) {
    QuoteCardSheet(
      quote = cardTarget.snippet,
      chapterTitle = cardTarget.chapterTitle,
      route = activeRoute,
      onDismiss = { quoteCardTarget = null },
    )
  }
}

@Composable
private fun HomeJumpToTopButton(
  activeListState: LazyListState,
  hasCatalog: Boolean,
  reducedMotion: Boolean,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val showJumpToTop by remember(activeListState) {
    derivedStateOf { activeListState.firstVisibleItemIndex >= 4 }
  }
  val fastScaleSpec = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)

  AnimatedVisibility(
    visible = showJumpToTop && hasCatalog,
    enter = scaleIn(animationSpec = fastScaleSpec, initialScale = 0.72f) + fadeIn(animationSpec = fastFadeSpec),
    exit = scaleOut(animationSpec = fastScaleSpec, targetScale = 0.72f) + fadeOut(animationSpec = fastFadeSpec),
    modifier = modifier,
  ) {
    LiquidGlassIsland(
      shape = CircleShape,
      elevation = 6.dp,
      modifier = Modifier.size(44.dp),
    ) {
      IconButton(
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          scope.launch {
            if (reducedMotion) {
              activeListState.scrollToItem(0)
            } else {
              activeListState.animateScrollToItem(0)
            }
          }
        },
        modifier = Modifier.fillMaxSize(),
      ) {
        Icon(
          imageVector = KasaneruIcons.VerticalAlignTop,
          contentDescription = "Наверх",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun HomeTopGlassHeader(
  appBarTitle: androidx.compose.ui.text.AnnotatedString,
  activeRoute: IfRoute,
  downloadProgress: Pair<Int, Int>?,
  reducedMotion: Boolean,
  onSelectRoute: (IfRoute) -> Unit,
  modifier: Modifier = Modifier,
) {
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val dlExpandSpec = KasaneruMotion.defaultSpatial<IntSize>(reducedMotion)
  val dlShrinkSpec = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)

  BoxWithConstraints(
    modifier = modifier
      .statusBarsPadding()
      .padding(horizontal = 16.dp, vertical = 6.dp),
  ) {
    val isWide = maxWidth >= 560.dp

    Column(
      modifier = Modifier.fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (isWide) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            BrandGlassPill(
              appBarTitle = appBarTitle,
              fastFadeSpec = fastFadeSpec,
            )
            DownloadProgressGlassPill(
              downloadProgress = downloadProgress,
              reducedMotion = reducedMotion,
              dlExpandSpec = dlExpandSpec,
              dlShrinkSpec = dlShrinkSpec,
              fastFadeSpec = fastFadeSpec,
            )
          }
          LiquidGlassRouteSwitcher(
            activeRoute = activeRoute,
            reducedMotion = reducedMotion,
            onSelectRoute = onSelectRoute,
            modifier = Modifier.width(300.dp),
          )
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          BrandGlassPill(
            appBarTitle = appBarTitle,
            fastFadeSpec = fastFadeSpec,
          )
          DownloadProgressGlassPill(
            downloadProgress = downloadProgress,
            reducedMotion = reducedMotion,
            dlExpandSpec = dlExpandSpec,
            dlShrinkSpec = dlShrinkSpec,
            fastFadeSpec = fastFadeSpec,
            modifier = Modifier.padding(start = 8.dp),
          )
        }
        LiquidGlassRouteSwitcher(
          activeRoute = activeRoute,
          reducedMotion = reducedMotion,
          onSelectRoute = onSelectRoute,
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp),
        )
      }
    }
  }
}

@Composable
private fun BrandGlassPill(
  appBarTitle: androidx.compose.ui.text.AnnotatedString,
  fastFadeSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float>,
  modifier: Modifier = Modifier,
) {
  LiquidGlassIsland(
    shape = CircleShape,
    elevation = 5.dp,
    modifier = modifier.height(34.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxHeight()
        .padding(horizontal = 14.dp),
      contentAlignment = Alignment.Center,
    ) {
      AnimatedContent(
        targetState = appBarTitle,
        transitionSpec = {
          fadeIn(animationSpec = fastFadeSpec) togetherWith fadeOut(animationSpec = fastFadeSpec)
        },
        label = "homeAppBarRouteTitle",
      ) { titleText ->
        Text(
          text = titleText,
          style = KasaneruEmphasizedTypography.titleSmall,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun DownloadProgressGlassPill(
  downloadProgress: Pair<Int, Int>?,
  reducedMotion: Boolean,
  dlExpandSpec: androidx.compose.animation.core.FiniteAnimationSpec<IntSize>,
  dlShrinkSpec: androidx.compose.animation.core.FiniteAnimationSpec<IntSize>,
  fastFadeSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float>,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = downloadProgress != null,
    enter = expandHorizontally(animationSpec = dlExpandSpec) + fadeIn(animationSpec = fastFadeSpec),
    exit = shrinkHorizontally(animationSpec = dlShrinkSpec) + fadeOut(animationSpec = fastFadeSpec),
    modifier = modifier,
  ) {
    val currentDl = downloadProgress ?: (0 to 1)
    val dlFraction = currentDl.first.toFloat() / currentDl.second.coerceAtLeast(1).toFloat()
    val smoothProgressState = animateFloatAsState(
      targetValue = dlFraction,
      animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
      label = "bulkDownloadProgress",
    )
    LiquidGlassIsland(
      shape = CircleShape,
      elevation = 4.dp,
      modifier = Modifier.height(34.dp),
    ) {
      Row(
        modifier = Modifier
          .padding(horizontal = 10.dp)
          .fillMaxHeight()
          .semantics(mergeDescendants = true) {
            contentDescription = "Скачивание глав: ${currentDl.first} из ${currentDl.second}"
          },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        CircularProgressIndicator(
          progress = { smoothProgressState.value.coerceIn(0f, 1f) },
          modifier = Modifier.size(16.dp),
          trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
          strokeWidth = 2.dp,
        )
        Text(
          text = "${currentDl.first}/${currentDl.second}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
private fun LiquidGlassRouteSwitcher(
  activeRoute: IfRoute,
  reducedMotion: Boolean,
  onSelectRoute: (IfRoute) -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val routes = IfRoute.entries
  val selectedIndex = routes.indexOf(activeRoute).coerceAtLeast(0)
  val indicatorIndexState = animateFloatAsState(
    targetValue = selectedIndex.toFloat(),
    animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
    label = "routeIndicatorSlide",
  )
  val indicatorColorState = animateColorAsState(
    targetValue = MaterialTheme.colorScheme.primary,
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "routeIndicatorBg",
  )

  LiquidGlassIsland(
    shape = CircleShape,
    elevation = 5.dp,
    modifier = modifier.height(40.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxSize()
        .padding(3.dp)
        .drawBehind {
          val count = routes.size.coerceAtLeast(1)
          val segWidth = size.width / count
          val x = indicatorIndexState.value * segWidth
          val r = size.height / 2f
          drawRoundRect(
            color = indicatorColorState.value,
            topLeft = Offset(x, 0f),
            size = Size(segWidth, size.height),
            cornerRadius = CornerRadius(r, r),
          )
        }
        .selectableGroup(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      routes.forEach { route ->
        val selected = route == activeRoute
        val interactionSource = remember { MutableInteractionSource() }
        val contentColor by animateColorAsState(
          targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          animationSpec = KasaneruMotion.fastEffects(reducedMotion),
          label = "routePillFg",
        )

        val baseStyle = if (selected) {
          KasaneruEmphasizedTypography.labelLarge
        } else {
          MaterialTheme.typography.labelLarge
        }
        val centeredLabelStyle = remember(baseStyle) {
          baseStyle.copy(
            lineHeight = 14.sp,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(
              alignment = LineHeightStyle.Alignment.Center,
              trim = LineHeightStyle.Trim.Both,
            ),
          )
        }

        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(CircleShape)
            .selectable(
              selected = selected,
              interactionSource = interactionSource,
              indication = LocalIndication.current,
              role = Role.RadioButton,
              onClick = {
                if (!selected) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  onSelectRoute(route)
                }
              },
            ),
          contentAlignment = Alignment.Center,
        ) {
          Row(
            modifier = Modifier
              .padding(horizontal = 10.dp)
              .offset(y = (-0.5).dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
          ) {
            Text(
              text = route.sinNameRu,
              style = centeredLabelStyle,
              color = contentColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "·",
              style = centeredLabelStyle,
              color = contentColor.copy(alpha = 0.75f),
              maxLines = 1,
            )
            Text(
              text = route.sealKanji,
              style = centeredLabelStyle,
              color = contentColor,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HomeBottomGlassDock(
  isBookmarksSelected: Boolean,
  bookmarksCount: Int,
  activeRoute: IfRoute,
  searchActive: Boolean,
  ostEnabled: Boolean,
  ostPlaying: Boolean,
  hasCatalogChapters: Boolean,
  allCached: Boolean,
  isDownloading: Boolean,
  showOverflowMenu: Boolean,
  reducedMotion: Boolean,
  onSelectChapters: () -> Unit,
  onSelectBookmarks: () -> Unit,
  onToggleSearch: () -> Unit,
  onOpenOstSettings: () -> Unit,
  onOpenSettings: () -> Unit,
  onOpenOverflowMenu: () -> Unit,
  onDismissOverflowMenu: () -> Unit,
  onDownloadAll: () -> Unit,
  onRefresh: () -> Unit,
  onShowAbout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val fastFadeSpec = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val fastScaleSpec = KasaneruMotion.fastSpatial<Float>(reducedMotion)

  Box(
    modifier = modifier
      .padding(horizontal = 12.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier.widthIn(max = 520.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // Left Liquid Glass Island: Navigation Destinations (Оглавление / Закладки)
      // Draw-phase flush sliding pill indicator (zero BoxWithConstraints, zero per-frame relayout!)
      val navIndicatorColorState = animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primaryContainer,
        animationSpec = KasaneruMotion.fastEffects(reducedMotion),
        label = "dockNavIndicatorBg",
      )
      val navIndicatorIndexState = animateFloatAsState(
        targetValue = if (isBookmarksSelected) 1f else 0f,
        animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
        label = "dockNavIndicatorSlide",
      )
      LiquidGlassIsland(
        shape = CircleShape,
        elevation = 8.dp,
        modifier = Modifier
          .weight(1f)
          .widthIn(min = 156.dp, max = 236.dp)
          .height(54.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(4.dp)
            .drawBehind {
              val tabWidth = size.width / 2f
              val x = navIndicatorIndexState.value * tabWidth
              val r = size.height / 2f
              drawRoundRect(
                color = navIndicatorColorState.value,
                topLeft = Offset(x, 0f),
                size = Size(tabWidth, size.height),
                cornerRadius = CornerRadius(r, r),
              )
            }
            .selectableGroup(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          DockNavDestinationItem(
            label = "Оглавление",
            icon = KasaneruIcons.AutoStories,
            selected = !isBookmarksSelected,
            badgeCount = 0,
            reducedMotion = reducedMotion,
            onClick = {
              if (isBookmarksSelected) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectChapters()
              }
            },
            modifier = Modifier.weight(1f),
          )
          DockNavDestinationItem(
            label = "Закладки",
            icon = if (isBookmarksSelected) KasaneruIcons.Bookmark else KasaneruIcons.BookmarkBorder,
            selected = isBookmarksSelected,
            badgeCount = bookmarksCount,
            reducedMotion = reducedMotion,
            onClick = {
              if (!isBookmarksSelected) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSelectBookmarks()
              }
            },
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Right Liquid Glass Island: Quick Actions (Search, OST, Settings, Overflow)
      LiquidGlassIsland(
        shape = CircleShape,
        elevation = 8.dp,
        modifier = Modifier.height(54.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxHeight()
            .padding(horizontal = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
          val searchBg by animateColorAsState(
            targetValue = if (searchActive) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              Color.Transparent
            },
            animationSpec = KasaneruMotion.fastEffects(reducedMotion),
            label = "dockSearchBg",
          )
          val searchTint by animateColorAsState(
            targetValue = if (searchActive) {
              MaterialTheme.colorScheme.onPrimaryContainer
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
            animationSpec = KasaneruMotion.fastEffects(reducedMotion),
            label = "dockSearchTint",
          )

          DockActionIconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onToggleSearch()
            },
            containerColor = searchBg,
          ) {
            AnimatedContent(
              targetState = searchActive,
              transitionSpec = {
                (scaleIn(animationSpec = fastScaleSpec, initialScale = 0.72f) + fadeIn(animationSpec = fastFadeSpec)) togetherWith
                  (scaleOut(animationSpec = fastScaleSpec, targetScale = 0.72f) + fadeOut(animationSpec = fastFadeSpec))
              },
              label = "searchToggleIconMorph",
            ) { isSearchOpen ->
              Icon(
                imageVector = if (isSearchOpen) KasaneruIcons.Close else KasaneruIcons.Search,
                contentDescription = if (isSearchOpen) "Закрыть поиск" else "Поиск по главам и закладкам",
                tint = searchTint,
                modifier = Modifier.size(21.dp),
              )
            }
          }

          if (activeRoute == IfRoute.GREED) {
            val ostBg by animateColorAsState(
              targetValue = if (ostPlaying) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                Color.Transparent
              },
              animationSpec = KasaneruMotion.fastEffects(reducedMotion),
              label = "dockOstBg",
            )
            val ostTint by animateColorAsState(
              targetValue = when {
                ostPlaying -> MaterialTheme.colorScheme.onPrimaryContainer
                !ostEnabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
              animationSpec = KasaneruMotion.fastEffects(reducedMotion),
              label = "homeOstIconTint",
            )
            DockActionIconButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenOstSettings()
              },
              containerColor = ostBg,
            ) {
              Icon(
                imageVector = if (ostEnabled) KasaneruIcons.MusicNote else KasaneruIcons.MusicOff,
                contentDescription = if (ostPlaying) "Саундтрек играет — открыть настройки" else "Настройки саундтрека",
                tint = ostTint,
                modifier = Modifier.size(21.dp),
              )
            }
          }

          DockActionIconButton(
            onClick = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onOpenSettings()
            },
          ) {
            Icon(
              imageVector = KasaneruIcons.Tune,
              contentDescription = "Настройки чтения",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(21.dp),
            )
          }

          Box {
            DockActionIconButton(
              onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenOverflowMenu()
              },
            ) {
              Icon(
                imageVector = KasaneruIcons.MoreVert,
                contentDescription = "Дополнительные действия",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(21.dp),
              )
            }
            DropdownMenu(
              expanded = showOverflowMenu,
              onDismissRequest = onDismissOverflowMenu,
            ) {
              if (hasCatalogChapters) {
                DropdownMenuItem(
                  text = {
                    Text(
                      if (allCached) "Все главы сохранены офлайн" else "Скачать все главы",
                    )
                  },
                  leadingIcon = {
                    Icon(
                      imageVector = if (allCached) KasaneruIcons.CloudDone else KasaneruIcons.CloudDownload,
                      contentDescription = null,
                      tint = if (allCached) {
                        MaterialTheme.colorScheme.primary
                      } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                      },
                    )
                  },
                  enabled = !isDownloading,
                  onClick = onDownloadAll,
                )
              }
              DropdownMenuItem(
                text = { Text("Обновить оглавление") },
                leadingIcon = {
                  Icon(
                    imageVector = KasaneruIcons.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onClick = onRefresh,
              )
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              DropdownMenuItem(
                text = { Text("О проекте") },
                leadingIcon = {
                  Icon(
                    imageVector = KasaneruIcons.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                },
                onClick = onShowAbout,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DockNavDestinationItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  badgeCount: Int,
  reducedMotion: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val contentColor by animateColorAsState(
    targetValue = if (selected) {
      MaterialTheme.colorScheme.onPrimaryContainer
    } else {
      MaterialTheme.colorScheme.onSurfaceVariant
    },
    animationSpec = KasaneruMotion.fastEffects(reducedMotion),
    label = "dockNavItemFg",
  )

  Column(
    modifier = modifier
      .fillMaxHeight()
      .clip(CircleShape)
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        role = Role.Tab,
        onClick = onClick,
      )
      .padding(horizontal = 8.dp, vertical = 4.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    BadgedBox(
      badge = {
        if (badgeCount > 0) {
          Badge(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ) {
            Text(
              text = if (badgeCount > 99) "99+" else badgeCount.toString(),
              style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
            )
          }
        }
      },
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(19.dp),
      )
    }
    Text(
      text = label,
      style = if (selected) {
        KasaneruEmphasizedTypography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp)
      } else {
        MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp)
      },
      color = contentColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun DockActionIconButton(
  onClick: () -> Unit,
  containerColor: Color = Color.Transparent,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = Modifier
      .size(width = 40.dp, height = 44.dp)
      .clip(CircleShape)
      .background(containerColor)
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    content()
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdaptiveHomeLayout(
  catalog: CatalogResponse,
  activeRoute: IfRoute,
  readingWpm: Int,
  chaptersListState: LazyListState,
  bookmarksListState: LazyListState,
  state: HomeUiState,
  bookmarks: List<ParagraphBookmark>,
  progressMap: Map<String, ChapterProgress>,
  lastChapterId: String?,
  topInset: Dp,
  bottomInset: Dp,
  reducedMotion: Boolean,
  onFilterChange: (HomeFilter) -> Unit,
  onToggleSort: () -> Unit,
  onOpenChapter: (String, Int, String) -> Unit,
  onLongPressChapter: (ChapterMeta) -> Unit,
  onCopyBookmark: (String) -> Unit,
  onShareBookmark: (ParagraphBookmark) -> Unit,
  onOpenQuoteCard: (ParagraphBookmark) -> Unit,
  onRemoveBookmark: (ParagraphBookmark) -> Unit,
) {
  val chapters = catalog.chapters
  val cachedCount = remember(chapters, state.cachedIds) {
    chapters.count { it.id in state.cachedIds }
  }

  val bannerExpand = KasaneruMotion.defaultSpatial<IntSize>(reducedMotion)
  val bannerShrink = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)
  val bannerFadeIn = KasaneruMotion.defaultEffects<Float>(reducedMotion)
  val bannerFadeOut = KasaneruMotion.fastEffects<Float>(reducedMotion)

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp
    val isMedium = maxWidth >= 600.dp && !isExpanded
    val horizontalPadding = if (isMedium || isExpanded) 24.dp else 16.dp

    if (isExpanded) {
      // Expanded window (>= 840dp): Two-pane supporting layout
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
      ) {
        // Left sticky pane: Book overview & Continue reading hero
        Column(
          modifier = Modifier
            .width(340.dp)
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(top = topInset + 8.dp, bottom = bottomInset + 24.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AnimatedVisibility(
            visible = state.fromCache,
            enter = expandVertically(animationSpec = bannerExpand) + fadeIn(animationSpec = bannerFadeIn),
            exit = shrinkVertically(animationSpec = bannerShrink) + fadeOut(animationSpec = bannerFadeOut),
          ) {
            OfflineNoticeBanner()
          }
          if (chapters.isNotEmpty()) {
            ContinueReadingCard(
              route = activeRoute,
              readingWpm = readingWpm,
              chapters = chapters,
              progressMap = progressMap,
              lastChapterId = lastChapterId,
              cachedCount = cachedCount,
              reducedMotion = reducedMotion,
              onOpenChapter = { id -> onOpenChapter(id, -1, "") },
            )
          }
        }

        // Right primary pane: Filters and grouped list
        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxHeight(),
        ) {
          CatalogListPane(
            catalog = catalog,
            activeRoute = activeRoute,
            readingWpm = readingWpm,
            chaptersListState = chaptersListState,
            bookmarksListState = bookmarksListState,
            state = state,
            bookmarks = bookmarks,
            progressMap = progressMap,
            lastChapterId = lastChapterId,
            cachedCount = cachedCount,
            showHeroInline = false,
            showOfflineBannerInline = false,
            horizontalPadding = 0.dp,
            topInset = topInset,
            bottomInset = bottomInset,
            reducedMotion = reducedMotion,
            onFilterChange = onFilterChange,
            onToggleSort = onToggleSort,
            onOpenChapter = onOpenChapter,
            onLongPressChapter = onLongPressChapter,
            onCopyBookmark = onCopyBookmark,
            onShareBookmark = onShareBookmark,
            onOpenQuoteCard = onOpenQuoteCard,
            onRemoveBookmark = onRemoveBookmark,
            modifier = Modifier
              .weight(1f)
              .widthIn(max = 760.dp),
          )
        }
      }
    } else {
      // Compact (< 600dp) & Medium (600-839dp): Single column, bounded readable width on Medium
      Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        CatalogListPane(
          catalog = catalog,
          activeRoute = activeRoute,
          readingWpm = readingWpm,
          chaptersListState = chaptersListState,
          bookmarksListState = bookmarksListState,
          state = state,
          bookmarks = bookmarks,
          progressMap = progressMap,
          lastChapterId = lastChapterId,
          cachedCount = cachedCount,
          showHeroInline = true,
          showOfflineBannerInline = true,
          horizontalPadding = horizontalPadding,
          topInset = topInset,
          bottomInset = bottomInset,
          reducedMotion = reducedMotion,
          onFilterChange = onFilterChange,
          onToggleSort = onToggleSort,
          onOpenChapter = onOpenChapter,
          onLongPressChapter = onLongPressChapter,
          onCopyBookmark = onCopyBookmark,
          onShareBookmark = onShareBookmark,
          onOpenQuoteCard = onOpenQuoteCard,
          onRemoveBookmark = onRemoveBookmark,
          modifier = Modifier
            .weight(1f)
            .then(if (isMedium) Modifier.widthIn(max = 720.dp) else Modifier.fillMaxWidth()),
        )
      }
    }
  }
}

@Composable
private fun BottomSearchBar(
  query: String,
  reducedMotion: Boolean,
  onQueryChange: (String) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val exitFade = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val clearScale = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current

  LaunchedEffect(Unit) {
    runCatching {
      focusRequester.requestFocus()
      keyboardController?.show()
    }
  }

  Box(
    modifier = modifier
      .padding(horizontal = 12.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      modifier = Modifier.widthIn(max = 560.dp),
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
        OutlinedTextField(
          value = query,
          onValueChange = onQueryChange,
          placeholder = {
            Text(
              text = "Поиск по главам и закладкам",
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          },
          leadingIcon = {
            Icon(
              imageVector = KasaneruIcons.Search,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
          },
          trailingIcon = {
            androidx.compose.animation.AnimatedVisibility(
              visible = query.isNotEmpty(),
              enter = scaleIn(animationSpec = clearScale, initialScale = 0.6f) + fadeIn(animationSpec = exitFade),
              exit = scaleOut(animationSpec = clearScale, targetScale = 0.6f) + fadeOut(animationSpec = exitFade),
            ) {
              IconButton(onClick = { onQueryChange("") }) {
                Icon(
                  imageVector = KasaneruIcons.Close,
                  contentDescription = "Очистить поиск",
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
          shape = KasaneruExtendedShapes.full,
          colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = Color.Transparent,
            focusedContainerColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = Color.Transparent,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester),
        )
      }

      LiquidGlassIsland(
        shape = CircleShape,
        elevation = 8.dp,
        modifier = Modifier.size(54.dp),
      ) {
        IconButton(
          onClick = onClose,
          modifier = Modifier.fillMaxSize(),
        ) {
          Icon(
            imageVector = KasaneruIcons.Close,
            contentDescription = "Закрыть поиск",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun OfflineNoticeBanner(modifier: Modifier = Modifier) {
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer,
    shape = MaterialTheme.shapes.medium,
    modifier = modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Icon(
        imageVector = KasaneruIcons.CloudOff,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = "Офлайн-режим: открыта сохранённая копия. Потяните вниз, чтобы обновить.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
    }
  }
}

@Composable
private fun CatalogListPane(
  catalog: CatalogResponse,
  activeRoute: IfRoute,
  readingWpm: Int,
  chaptersListState: LazyListState,
  bookmarksListState: LazyListState,
  state: HomeUiState,
  bookmarks: List<ParagraphBookmark>,
  progressMap: Map<String, ChapterProgress>,
  lastChapterId: String?,
  cachedCount: Int,
  showHeroInline: Boolean,
  showOfflineBannerInline: Boolean,
  horizontalPadding: Dp,
  topInset: Dp,
  bottomInset: Dp,
  reducedMotion: Boolean,
  onFilterChange: (HomeFilter) -> Unit,
  onToggleSort: () -> Unit,
  onOpenChapter: (String, Int, String) -> Unit,
  onLongPressChapter: (ChapterMeta) -> Unit,
  onCopyBookmark: (String) -> Unit,
  onShareBookmark: (ParagraphBookmark) -> Unit,
  onOpenQuoteCard: (ParagraphBookmark) -> Unit,
  onRemoveBookmark: (ParagraphBookmark) -> Unit,
  modifier: Modifier = Modifier,
) {
  val chapters = catalog.chapters
  val chapterNumbers = remember(catalog) { computeChapterNumbers(chapters) }
  val numberedCount = remember(chapters) { chapters.count { it.resolvedKind == ChapterKind.CHAPTER } }
  val bookmarksCountByChapter = remember(bookmarks) {
    bookmarks.groupingBy { it.chapterId }.eachCount()
  }

  val query = state.searchQuery.trim()
  val unreadProgressKey = if (state.filter == HomeFilter.UNREAD) progressMap else Unit
  val filteredChapters = remember(
    chapters,
    query,
    state.textSearchMatchIds,
    state.filter,
    state.newestFirst,
    unreadProgressKey,
  ) {
    val base = chapters.filter { ch ->
      val unreadMatch = if (state.filter == HomeFilter.UNREAD) {
        val p = progressMap[ch.id]
        p == null || (!p.done && p.pct < 0.98f)
      } else true

      val queryMatch = if (query.isEmpty()) {
        true
      } else {
        ch.title.contains(query, ignoreCase = true) ||
          ch.label.contains(query, ignoreCase = true) ||
          ch.japanese.contains(query, ignoreCase = true) ||
          ch.id in state.textSearchMatchIds
      }
      unreadMatch && queryMatch
    }
    if (state.newestFirst) base.asReversed() else base
  }

  val filteredBookmarks = remember(bookmarks, query) {
    if (query.isEmpty()) bookmarks
    else bookmarks.filter {
      it.snippet.contains(query, ignoreCase = true) ||
        it.chapterTitle.contains(query, ignoreCase = true) ||
        it.note.contains(query, ignoreCase = true)
    }
  }

  val isBookmarksTab = state.filter == HomeFilter.BOOKMARKS

  // M3 Expressive Top-Level Fade-Through for bottom navigation destinations (Оглавление <-> Закладки):
  // clean effects-spring crossfade without misleading lateral slide.
  val topLevelEnterFade = KasaneruMotion.defaultEffects<Float>(reducedMotion)
  val topLevelExitFade = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val itemFadeSpec = if (reducedMotion) null else KasaneruMotion.fastEffects<Float>(false)
  val itemPlacementSpec = if (reducedMotion) null else KasaneruMotion.defaultSpatial<IntOffset>(false)

  AnimatedContent(
    targetState = isBookmarksTab,
    modifier = modifier
      .fillMaxSize()
      .clipToBounds(),
    transitionSpec = {
      fadeIn(animationSpec = topLevelEnterFade) togetherWith fadeOut(animationSpec = topLevelExitFade)
    },
    label = "homeTopLevelFadeThrough",
  ) { showingBookmarks ->
    if (showingBookmarks) {
      BookmarksTabList(
        listState = bookmarksListState,
        filteredBookmarks = filteredBookmarks,
        query = query,
        showOfflineBannerInline = showOfflineBannerInline && state.fromCache,
        horizontalPadding = horizontalPadding,
        topInset = topInset,
        bottomInset = bottomInset,
        reducedMotion = reducedMotion,
        itemFadeSpec = itemFadeSpec,
        itemPlacementSpec = itemPlacementSpec,
        onOpenChapter = onOpenChapter,
        onCopyBookmark = onCopyBookmark,
        onShareBookmark = onShareBookmark,
        onOpenQuoteCard = onOpenQuoteCard,
        onRemoveBookmark = onRemoveBookmark,
      )
    } else {
      ChaptersTabList(
        listState = chaptersListState,
        catalog = catalog,
        activeRoute = activeRoute,
        readingWpm = readingWpm,
        state = state,
        chapters = chapters,
        filteredChapters = filteredChapters,
        chapterNumbers = chapterNumbers,
        numberedCount = numberedCount,
        bookmarksCountByChapter = bookmarksCountByChapter,
        progressMap = progressMap,
        lastChapterId = lastChapterId,
        cachedCount = cachedCount,
        query = query,
        showHeroInline = showHeroInline,
        showOfflineBannerInline = showOfflineBannerInline,
        horizontalPadding = horizontalPadding,
        topInset = topInset,
        bottomInset = bottomInset,
        reducedMotion = reducedMotion,
        itemFadeSpec = itemFadeSpec,
        itemPlacementSpec = itemPlacementSpec,
        onFilterChange = onFilterChange,
        onToggleSort = onToggleSort,
        onOpenChapter = onOpenChapter,
        onLongPressChapter = onLongPressChapter,
      )
    }
  }
}

@Composable
private fun BookmarksTabList(
  listState: LazyListState,
  filteredBookmarks: List<ParagraphBookmark>,
  query: String,
  showOfflineBannerInline: Boolean,
  horizontalPadding: Dp,
  topInset: Dp,
  bottomInset: Dp,
  reducedMotion: Boolean,
  itemFadeSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float>?,
  itemPlacementSpec: androidx.compose.animation.core.FiniteAnimationSpec<IntOffset>?,
  onOpenChapter: (String, Int, String) -> Unit,
  onCopyBookmark: (String) -> Unit,
  onShareBookmark: (ParagraphBookmark) -> Unit,
  onOpenQuoteCard: (ParagraphBookmark) -> Unit,
  onRemoveBookmark: (ParagraphBookmark) -> Unit,
) {
  LazyColumn(
    state = listState,
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = horizontalPadding,
      end = horizontalPadding,
      top = topInset + 8.dp,
      bottom = bottomInset + 24.dp,
    ),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (showOfflineBannerInline) {
      item(key = "offline-banner-bm", contentType = "offline-banner") {
        OfflineNoticeBanner(
          modifier = Modifier.animateItem(
            fadeInSpec = itemFadeSpec,
            placementSpec = itemPlacementSpec,
            fadeOutSpec = itemFadeSpec,
          ),
        )
      }
    }

    if (filteredBookmarks.isEmpty()) {
      item(key = "empty-bookmarks", contentType = "empty") {
        OutlinedCard(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (query.isEmpty()) "Закладок пока нет" else "Ничего не найдено",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = if (query.isEmpty()) {
                "Удерживайте любой понравившийся абзац во время чтения главы — он выделится и появится здесь."
              } else {
                "Попробуйте изменить поисковый запрос."
              },
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(filteredBookmarks, key = { it.key }, contentType = { "bookmark-card" }) { bm ->
        BookmarkCard(
          bookmark = bm,
          reducedMotion = reducedMotion,
          onOpen = { onOpenChapter(bm.chapterId, bm.paragraphIndex, "") },
          onCopy = { onCopyBookmark(bm.snippet) },
          onShare = { onShareBookmark(bm) },
          onOpenQuoteCard = { onOpenQuoteCard(bm) },
          onDelete = { onRemoveBookmark(bm) },
          modifier = Modifier.animateItem(
            fadeInSpec = itemFadeSpec,
            placementSpec = itemPlacementSpec,
            fadeOutSpec = itemFadeSpec,
          ),
        )
      }
    }
  }
}

@Composable
private fun ChaptersTabList(
  listState: LazyListState,
  catalog: CatalogResponse,
  activeRoute: IfRoute,
  readingWpm: Int,
  state: HomeUiState,
  chapters: List<ChapterMeta>,
  filteredChapters: List<ChapterMeta>,
  chapterNumbers: Map<String, Int?>,
  numberedCount: Int,
  bookmarksCountByChapter: Map<String, Int>,
  progressMap: Map<String, ChapterProgress>,
  lastChapterId: String?,
  cachedCount: Int,
  query: String,
  showHeroInline: Boolean,
  showOfflineBannerInline: Boolean,
  horizontalPadding: Dp,
  topInset: Dp,
  bottomInset: Dp,
  reducedMotion: Boolean,
  itemFadeSpec: androidx.compose.animation.core.FiniteAnimationSpec<Float>?,
  itemPlacementSpec: androidx.compose.animation.core.FiniteAnimationSpec<IntOffset>?,
  onFilterChange: (HomeFilter) -> Unit,
  onToggleSort: () -> Unit,
  onOpenChapter: (String, Int, String) -> Unit,
  onLongPressChapter: (ChapterMeta) -> Unit,
) {
  val arcsById = remember(catalog.arcs) { catalog.arcs.associateBy { it.id } }
  val useArcGroups = remember(arcsById, filteredChapters) {
    arcsById.isNotEmpty() && filteredChapters.any { it.arc in arcsById }
  }
  val groupedArcChapters = remember(useArcGroups, arcsById, filteredChapters) {
    if (!useArcGroups) emptyList()
    else buildList<Pair<dev.wdfazik.kasaneru.data.ArcInfo?, List<ChapterMeta>>> {
      var currentArcId: String? = null
      var currentList = mutableListOf<ChapterMeta>()
      for (ch in filteredChapters) {
        val arcKey = ch.arc.takeIf { it in arcsById }
        if (currentList.isNotEmpty() && arcKey != currentArcId) {
          add(currentArcId?.let { arcsById[it] } to currentList)
          currentList = mutableListOf()
        }
        currentArcId = arcKey
        currentList.add(ch)
      }
      if (currentList.isNotEmpty()) {
        add(currentArcId?.let { arcsById[it] } to currentList)
      }
    }
  }

  // 0.dp base spacing so grouped M3 Expressive chapter tiles can use crisp 2.dp inner gaps,
  // while top-level cards maintain 12.dp bottom spacing.
  LazyColumn(
    state = listState,
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(
      start = horizontalPadding,
      end = horizontalPadding,
      top = topInset + 8.dp,
      bottom = bottomInset + 24.dp,
    ),
  ) {
    if (showOfflineBannerInline && state.fromCache) {
      item(key = "offline-banner", contentType = "offline-banner") {
        OfflineNoticeBanner(
          modifier = Modifier
            .padding(bottom = 12.dp)
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
        )
      }
    }

    if (showHeroInline && chapters.isNotEmpty() && query.isEmpty()) {
      item(key = "hero-card", contentType = "hero-card") {
        ContinueReadingCard(
          route = activeRoute,
          readingWpm = readingWpm,
          chapters = chapters,
          progressMap = progressMap,
          lastChapterId = lastChapterId,
          cachedCount = cachedCount,
          reducedMotion = reducedMotion,
          onOpenChapter = { id -> onOpenChapter(id, -1, "") },
          modifier = Modifier
            .padding(bottom = 12.dp)
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
        )
      }
    }

    if (chapters.isNotEmpty()) {
      item(key = "chapter-filters-row", contentType = "filters") {
        ChapterFilterControlsRow(
          unreadSelected = state.filter == HomeFilter.UNREAD,
          newestFirst = state.newestFirst,
          showSortChip = chapters.size > 1,
          reducedMotion = reducedMotion,
          onToggleUnread = {
            onFilterChange(if (state.filter == HomeFilter.UNREAD) HomeFilter.ALL else HomeFilter.UNREAD)
          },
          onToggleSort = onToggleSort,
          modifier = Modifier
            .padding(bottom = 12.dp)
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
        )
      }
    }

    if (chapters.isEmpty()) {
      item(key = "empty-chapters", contentType = "empty") {
        OutlinedCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Text(
            text = "Главы скоро появятся. Потяните вниз, чтобы проверить обновления.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else if (filteredChapters.isEmpty()) {
      item(key = "no-filter-matches", contentType = "empty") {
        OutlinedCard(
          modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (query.isNotEmpty()) {
                "По запросу «$query» глав не найдено"
              } else {
                "Все доступные главы прочитаны"
              },
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (query.isNotEmpty() && cachedCount < chapters.size) {
              Text(
                text = "Поиск по тексту ищет только среди скачанных глав (офлайн $cachedCount из ${chapters.size}).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (state.filter == HomeFilter.UNREAD) {
              TextButton(
                onClick = { onFilterChange(HomeFilter.ALL) },
              ) {
                Text("Показать все главы")
              }
            }
          }
        }
      }
    } else {
      // M3 Expressive Grouped Chapter List (grouped by Arc when catalog defines arcs)
      if (useArcGroups) {
        groupedArcChapters.forEachIndexed { groupIdx, (arcInfo, groupChapters) ->
          if (arcInfo != null) {
            val doneInArc = groupChapters.count { ch ->
              val p = progressMap[ch.id]
              p != null && (p.done || p.pct >= 0.98f)
            }
            item(key = "arc-header-${arcInfo.id}", contentType = "arc-header") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = if (groupIdx == 0) 4.dp else 14.dp, bottom = 8.dp, start = 4.dp, end = 4.dp)
                  .semantics(mergeDescendants = true) { heading() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    text = arcInfo.title,
                    style = KasaneruEmphasizedTypography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (arcInfo.japanese.isNotBlank()) {
                    Text(
                      text = arcInfo.japanese,
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                Text(
                  text = "$doneInArc / ${groupChapters.size}",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (doneInArc == groupChapters.size && groupChapters.isNotEmpty()) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.semantics {
                    contentDescription = "Прочитано $doneInArc из ${groupChapters.size}"
                  },
                )
              }
            }
          }

          val groupTotal = groupChapters.size
          itemsIndexed(
            items = groupChapters,
            key = { _, ch -> "ch-${ch.id}" },
            contentType = { _, _ -> "chapter-row" },
          ) { idx, chapter ->
            val isFirst = idx == 0
            val isLast = idx == groupTotal - 1
            val matchedInText = query.isNotEmpty() && chapter.id in state.textSearchMatchIds
            ChapterListRow(
              number = chapterNumbers[chapter.id],
              chapter = chapter,
              readingWpm = readingWpm,
              progress = progressMap[chapter.id],
              isCached = chapter.id in state.cachedIds,
              bookmarkCount = bookmarksCountByChapter[chapter.id] ?: 0,
              matchedInText = matchedInText,
              isFirstInGroup = isFirst,
              isLastInGroup = isLast,
              reducedMotion = reducedMotion,
              onClick = { onOpenChapter(chapter.id, -1, if (matchedInText) query else "") },
              onLongClick = { onLongPressChapter(chapter) },
              modifier = Modifier
                .padding(bottom = if (isLast) 12.dp else 2.dp)
                .animateItem(
                  fadeInSpec = itemFadeSpec,
                  placementSpec = itemPlacementSpec,
                  fadeOutSpec = itemFadeSpec,
                ),
            )
          }
        }
      } else {
        val totalCount = filteredChapters.size
        itemsIndexed(
          items = filteredChapters,
          key = { _, ch -> "ch-${ch.id}" },
          contentType = { _, _ -> "chapter-row" },
        ) { idx, chapter ->
          val isFirst = idx == 0
          val isLast = idx == totalCount - 1
          val matchedInText = query.isNotEmpty() && chapter.id in state.textSearchMatchIds
          ChapterListRow(
            number = chapterNumbers[chapter.id],
            chapter = chapter,
            readingWpm = readingWpm,
            progress = progressMap[chapter.id],
            isCached = chapter.id in state.cachedIds,
            bookmarkCount = bookmarksCountByChapter[chapter.id] ?: 0,
            matchedInText = matchedInText,
            isFirstInGroup = isFirst,
            isLastInGroup = isLast,
            reducedMotion = reducedMotion,
            onClick = { onOpenChapter(chapter.id, -1, if (matchedInText) query else "") },
            onLongClick = { onLongPressChapter(chapter) },
            modifier = Modifier
              .padding(bottom = if (isLast) 12.dp else 2.dp)
              .animateItem(
                fadeInSpec = itemFadeSpec,
                placementSpec = itemPlacementSpec,
                fadeOutSpec = itemFadeSpec,
              ),
          )
        }
      }
    }

    val upcoming = catalog.upcoming
    if (!upcoming.isNullOrBlank() && query.isEmpty() && state.filter == HomeFilter.ALL) {
      item(key = "upcoming", contentType = "upcoming") {
        OutlinedCard(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(
              fadeInSpec = itemFadeSpec,
              placementSpec = itemPlacementSpec,
              fadeOutSpec = itemFadeSpec,
            ),
          shape = MaterialTheme.shapes.large,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
          ),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Text(
              text = (numberedCount + 1).toString().padStart(2, '0'),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "СКОРО",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = upcoming,
                style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ChapterFilterControlsRow(
  unreadSelected: Boolean,
  newestFirst: Boolean,
  showSortChip: Boolean,
  reducedMotion: Boolean,
  onToggleUnread: () -> Unit,
  onToggleSort: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val unreadInteraction = remember { MutableInteractionSource() }
  val sortInteraction = remember { MutableInteractionSource() }
  val unreadShape = rememberExpressiveSelectableShape(
    selected = unreadSelected,
    interactionSource = unreadInteraction,
    unselectedRadius = 20.dp,
    selectedRadius = 10.dp,
    pressedRadius = 6.dp,
    reducedMotion = reducedMotion,
  )
  val sortShape = rememberExpressivePressShape(
    interactionSource = sortInteraction,
    restingRadius = 20.dp,
    pressedRadius = 8.dp,
    reducedMotion = reducedMotion,
  )
  val sortIconRotation by animateFloatAsState(
    targetValue = if (newestFirst && !reducedMotion) 180f else 0f,
    animationSpec = KasaneruMotion.fastSpatial(reducedMotion),
    label = "sortIconRotation",
  )
  val checkScale = KasaneruMotion.fastSpatial<Float>(reducedMotion)
  val fastFade = KasaneruMotion.fastEffects<Float>(reducedMotion)
  val chipSizeSpring = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    FilterChip(
      selected = unreadSelected,
      onClick = onToggleUnread,
      interactionSource = unreadInteraction,
      shape = unreadShape,
      label = { Text("Непрочитанные") },
      leadingIcon = if (unreadSelected) {
        {
          Icon(
            imageVector = KasaneruIcons.Check,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
        }
      } else null,
    )

    if (showSortChip) {
      AssistChip(
        onClick = onToggleSort,
        interactionSource = sortInteraction,
        shape = sortShape,
        label = {
          AnimatedContent(
            targetState = newestFirst,
            transitionSpec = {
              (fadeIn(animationSpec = fastFade) togetherWith fadeOut(animationSpec = fastFade))
                .using(SizeTransform(clip = false) { _, _ -> chipSizeSpring })
            },
            label = "sortChipLabel",
          ) { isNewest ->
            Text(if (isNewest) "Сначала новые" else "По порядку")
          }
        },
        leadingIcon = {
          Icon(
            imageVector = KasaneruIcons.SwapVert,
            contentDescription = null,
            modifier = Modifier
              .size(16.dp)
              .graphicsLayer { rotationZ = sortIconRotation },
          )
        },
      )
    }
  }
}

@Composable
private fun BookmarkCard(
  bookmark: ParagraphBookmark,
  reducedMotion: Boolean,
  onOpen: () -> Unit,
  onCopy: () -> Unit,
  onShare: () -> Unit,
  onOpenQuoteCard: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = MaterialTheme.colorScheme.primary
  val cardInteraction = remember { MutableInteractionSource() }
  val cardShape = rememberExpressivePressShape(
    interactionSource = cardInteraction,
    restingRadius = 16.dp,
    pressedRadius = 10.dp,
    reducedMotion = reducedMotion,
  )

  Card(
    onClick = onOpen,
    interactionSource = cardInteraction,
    modifier = modifier.fillMaxWidth(),
    shape = cardShape,
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
        .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = KasaneruIcons.Bookmark,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "${bookmark.chapterTitle} · абзац ${bookmark.paragraphIndex + 1}",
          style = KasaneruEmphasizedTypography.labelMedium,
          color = accent,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Text(
        text = bookmark.snippet,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )

      if (bookmark.note.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = KasaneruIcons.EditNote,
              contentDescription = "Заметка",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .padding(top = 1.dp)
                .size(16.dp),
            )
            Text(
              text = bookmark.note,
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
        IconButton(onClick = onOpenQuoteCard) {
          Icon(
            imageVector = KasaneruIcons.ImageCard,
            contentDescription = "Карточка цитаты",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onCopy) {
          Icon(
            imageVector = KasaneruIcons.ContentCopy,
            contentDescription = "Скопировать цитату",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        IconButton(onClick = onShare) {
          Icon(
            imageVector = KasaneruIcons.Share,
            contentDescription = "Поделиться цитатой",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(Modifier.width(8.dp))
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = KasaneruIcons.DeleteOutline,
            contentDescription = "Удалить закладку",
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChapterActionsSheet(
  chapter: ChapterMeta,
  progress: ChapterProgress?,
  isCached: Boolean,
  baseUrl: String,
  onToggleDone: (Boolean) -> Unit,
  onResetProgress: () -> Unit,
  onDownloadOffline: () -> Unit,
  onDeleteCache: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isDone = progress != null && (progress.done || progress.pct >= 0.98f)
  val hasProgress = progress != null && (progress.pct > 0.01f || progress.done)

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
        .padding(bottom = 16.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        if (chapter.label.isNotBlank()) {
          Text(
            text = chapter.label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Text(
          text = chapter.title,
          style = KasaneruEmphasizedTypography.headlineSmall,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.semantics { heading() },
        )
      }

      HorizontalDivider(
        modifier = Modifier.padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
      )

      ActionMenuItem(
        icon = KasaneruIcons.CheckCircle,
        label = if (isDone) "Снять отметку «Прочитана»" else "Отметить прочитанной",
        onClick = { onToggleDone(!isDone) },
      )

      if (!isCached) {
        ActionMenuItem(
          icon = KasaneruIcons.CloudDownload,
          label = "Скачать для чтения без сети",
          onClick = onDownloadOffline,
        )
      }

      ActionMenuItem(
        icon = KasaneruIcons.OpenInBrowser,
        label = "Открыть главу на сайте",
        onClick = {
          val webUrl = "${baseUrl.trimEnd('/')}/chapter.html?id=${Uri.encode(chapter.id)}"
          runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))) }
          onDismiss()
        },
      )

      if (hasProgress || isCached) {
        HorizontalDivider(
          modifier = Modifier.padding(vertical = 8.dp),
          color = MaterialTheme.colorScheme.outlineVariant,
        )
      }

      if (hasProgress) {
        ActionMenuItem(
          icon = KasaneruIcons.Refresh,
          label = "Сбросить прогресс чтения",
          destructive = true,
          onClick = onResetProgress,
        )
      }

      if (isCached) {
        ActionMenuItem(
          icon = KasaneruIcons.DeleteOutline,
          label = "Удалить из офлайн-кэша",
          destructive = true,
          onClick = onDeleteCache,
        )
      }
    }
  }
}

@Composable
private fun ActionMenuItem(
  icon: ImageVector,
  label: String,
  destructive: Boolean = false,
  onClick: () -> Unit,
) {
  val iconTint = if (destructive) {
    MaterialTheme.colorScheme.error
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }
  val textColor = if (destructive) {
    MaterialTheme.colorScheme.error
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  Surface(
    onClick = onClick,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = Modifier
      .fillMaxWidth()
      .defaultMinSize(minHeight = 56.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(24.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodyLarge,
        color = textColor,
      )
    }
  }
}

/**
 * Hero Moment #1: Expressive "Continue Reading" card.
 * Combines 28dp containment (`extraLarge`), animated progress, and a pill CTA button (`24.dp`)
 * that morphs to `8.dp` (`28dp - 20dp` optical roundness) with a directional arrow nudge on press.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ContinueReadingCard(
  route: IfRoute,
  readingWpm: Int,
  chapters: List<ChapterMeta>,
  progressMap: Map<String, ChapterProgress>,
  lastChapterId: String?,
  cachedCount: Int,
  reducedMotion: Boolean,
  onOpenChapter: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalWords = remember(chapters) { chapters.sumOf { it.words } }
  val totalMinutes = minutesForWords(totalWords, readingWpm)

  val lastIndex = lastChapterId?.let { id -> chapters.indexOfFirst { it.id == id } } ?: -1
  val lastMeta = if (lastIndex >= 0) chapters[lastIndex] else null
  val lastProgress = lastMeta?.let { progressMap[it.id] }

  val isFinished = lastProgress != null && (lastProgress.pct >= 0.98f || (lastProgress.done && lastProgress.pct <= 0.02f))
  val (targetChapter, ctaText, progressPct) = when {
    lastMeta != null && isFinished -> {
      val next = chapters.getOrNull(lastIndex + 1)
      if (next != null) {
        Triple(next, "Следующая глава", 0f)
      } else {
        Triple(lastMeta, "Перечитать главу", 0f)
      }
    }
    lastMeta != null && lastProgress != null -> {
      val label = if (lastProgress.pct > 0.02f) {
        "Продолжить · ${(lastProgress.pct * 100).roundToInt()}%"
      } else {
        "Продолжить чтение"
      }
      Triple(lastMeta, label, lastProgress.pct)
    }
    else -> Triple(chapters.first(), "Начать чтение", 0f)
  }

  val showHeroProgress = progressPct in 0.02f..0.99f
  val smoothProgress by animateFloatAsState(
    targetValue = if (showHeroProgress) progressPct else 0f,
    animationSpec = KasaneruMotion.defaultSpatial(reducedMotion),
    label = "heroReadingProgress",
  )
  val ctaInteraction = remember { MutableInteractionSource() }
  val arrowOffset by rememberPressProgress(ctaInteraction, reducedMotion)
  val progressExpand = KasaneruMotion.fastSpatial<IntSize>(reducedMotion)
  val defaultFade = KasaneruMotion.defaultEffects<Float>(reducedMotion)
  val fastFade = KasaneruMotion.fastEffects<Float>(reducedMotion)

  ElevatedCard(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.extraLarge,
    colors = CardDefaults.elevatedCardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = KasaneruIcons.AutoStories,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "ФАНАТСКИЙ ПЕРЕВОД · ${route.tagEn.uppercase()}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }

        Surface(
          color = MaterialTheme.colorScheme.tertiaryContainer,
          shape = MaterialTheme.shapes.small, // 28dp outer - 20dp padding = 8dp (shapes.small)
          modifier = Modifier.clearAndSetSemantics {},
        ) {
          Text(
            text = route.sealKanji,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = route.subtitleRu,
        style = KasaneruEmphasizedTypography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.semantics { heading() },
      )

      Text(
        text = route.leadRu,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      val countText = remember(chapters) {
        val prologues = chapters.count { it.isPrologue }
        val mainCount = chapters.size - prologues
        buildList {
          if (prologues > 0) add("$prologues ${pluralRu(prologues, "пролог", "пролога", "прологов")}")
          if (mainCount > 0) add("$mainCount ${pluralRu(mainCount, "глава", "главы", "глав")}")
        }.joinToString(" и ").ifEmpty { "0 глав" }
      }
      val completedCount = remember(chapters, progressMap) {
        chapters.count { ch ->
          val p = progressMap[ch.id]
          p != null && (p.done || p.pct >= 0.98f)
        }
      }
      val remainingWords = remember(chapters, progressMap) {
        chapters.sumOf { ch ->
          val p = progressMap[ch.id]
          when {
            p == null -> ch.words
            p.done || p.pct >= 0.98f -> 0
            else -> ((1f - p.pct) * ch.words).roundToInt().coerceAtLeast(0)
          }
        }
      }

      Text(
        text = "$countText · ≈ ${minutesLabelRu(totalMinutes)} · офлайн $cachedCount/${chapters.size}",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (completedCount > 0) {
        val progressSummary = if (completedCount >= chapters.size) {
          "Все главы прочитаны (${chapters.size}/${chapters.size})"
        } else {
          "Прочитано $completedCount из ${chapters.size} · осталось ≈ ${minutesLabelRu(minutesForWords(remainingWords, readingWpm))}"
        }
        Text(
          text = progressSummary,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      if (lastMeta != null) {
        Text(
          text = "Текущая глава: «${targetChapter.title}»",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }

      AnimatedVisibility(
        visible = showHeroProgress,
        enter = expandVertically(animationSpec = progressExpand) + fadeIn(animationSpec = fastFade),
        exit = shrinkVertically(animationSpec = progressExpand) + fadeOut(animationSpec = fastFade),
      ) {
        val pctInt = (progressPct * 100).roundToInt()
        LinearWavyProgressIndicator(
          progress = { smoothProgress.coerceIn(0f, 1f) },
          trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
          amplitude = { if (reducedMotion) 0f else 1f },
          wavelength = WavyProgressIndicatorDefaults.LinearDeterminateWavelength,
          waveSpeed = if (reducedMotion) 0.dp else WavyProgressIndicatorDefaults.LinearDeterminateWavelength,
          modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Прогресс главы: $pctInt%" },
        )
      }

      Button(
        onClick = { onOpenChapter(targetChapter.id) },
        shapes = ButtonDefaults.shapes(),
        interactionSource = ctaInteraction,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 16.dp),
      ) {
        AnimatedContent(
          targetState = ctaText,
          transitionSpec = {
            fadeIn(animationSpec = defaultFade) togetherWith fadeOut(animationSpec = fastFade)
          },
          modifier = Modifier.weight(1f, fill = false),
          label = "heroCtaLabel",
        ) { label ->
          Text(
            text = label,
            style = KasaneruEmphasizedTypography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
          imageVector = KasaneruIcons.ArrowForward,
          contentDescription = null,
          modifier = Modifier
            .size(18.dp)
            .offset(x = arrowOffset),
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ChapterListRow(
  number: Int?,
  chapter: ChapterMeta,
  readingWpm: Int,
  progress: ChapterProgress?,
  isCached: Boolean,
  bookmarkCount: Int,
  matchedInText: Boolean,
  isFirstInGroup: Boolean,
  isLastInGroup: Boolean,
  reducedMotion: Boolean,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val onSurface = MaterialTheme.colorScheme.onSurface
  val isDone = progress != null && (progress.done || progress.pct >= 0.98f)
  val pct = when {
    isDone -> 1f
    progress != null && progress.pct > 0.02f -> progress.pct
    else -> 0f
  }
  val inProgress = !isDone && pct > 0.02f
  val statusText = when {
    isDone -> "Прочитана"
    inProgress -> "Прочитано ${(pct * 100).roundToInt()}%"
    else -> "Не начата"
  }

  val rowShape = when {
    isFirstInGroup && isLastInGroup -> ChapterRowShapeSingle
    isFirstInGroup -> ChapterRowShapeFirst
    isLastInGroup -> ChapterRowShapeLast
    else -> ChapterRowShapeMiddle
  }

  val badgeContainerColor = when {
    inProgress -> MaterialTheme.colorScheme.primaryContainer
    isDone -> MaterialTheme.colorScheme.secondaryContainer
    else -> MaterialTheme.colorScheme.surfaceContainerHigh
  }
  val badgeShape = when {
    isDone -> KasaneruExpressiveShapes.completedBadgeShape()
    chapter.resolvedKind == ChapterKind.PROLOGUE || chapter.resolvedKind == ChapterKind.INTERLUDE ->
      KasaneruExpressiveShapes.prologueBadgeShape()
    chapter.resolvedKind == ChapterKind.SPECIAL || chapter.resolvedKind == ChapterKind.AFTERWORD ->
      KasaneruExpressiveShapes.specialBadgeShape()
    inProgress -> ChapterBadgeShapeInProgress
    else -> ChapterBadgeShapeIdle
  }
  val upperLabel = remember(chapter.label) { chapter.label.uppercase() }
  val readingTimeLabel = remember(chapter.words, readingWpm) {
    if (chapter.words > 0) minutesLabelRu(minutesForWords(chapter.words, readingWpm)) else ""
  }

  Surface(
    shape = rowShape,
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .combinedClickable(
          onClickLabel = "Открыть главу",
          onLongClickLabel = "Действия с главой",
          onClick = onClick,
          onLongClick = {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongClick()
          },
        )
        .semantics(mergeDescendants = true) {},
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .padding(top = 2.dp)
            .size(36.dp)
            .clip(badgeShape)
            .background(badgeContainerColor),
          contentAlignment = Alignment.Center,
        ) {
          if (isDone) {
            Icon(
              imageVector = KasaneruIcons.Check,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(18.dp),
            )
          } else {
            val badgeSymbol = number?.toString()?.padStart(2, '0') ?: when (chapter.resolvedKind) {
              ChapterKind.PROLOGUE -> "◇"
              ChapterKind.INTERLUDE -> "◈"
              ChapterKind.SPECIAL -> "■"
              ChapterKind.AFTERWORD -> "❖"
              ChapterKind.CHAPTER -> "◇"
            }
            Text(
              text = badgeSymbol,
              style = if (inProgress) KasaneruEmphasizedTypography.labelLarge else MaterialTheme.typography.labelLarge,
              color = when {
                inProgress -> MaterialTheme.colorScheme.onPrimaryContainer
                number == null -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = if (number == null) Modifier.clearAndSetSemantics {} else Modifier,
            )
          }
        }

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          if (upperLabel.isNotBlank()) {
            Text(
              text = upperLabel,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          ChapterTitleText(
            title = chapter.title,
            style = KasaneruEmphasizedTypography.chapterItemTitle,
            color = onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            animate = false,
          )
          if (chapter.japanese.isNotBlank()) {
            JapaneseTitleText(
              japanese = chapter.japanese,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              animate = false,
            )
          }

          Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (readingTimeLabel.isNotEmpty()) {
              Text(
                text = readingTimeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
            Text(
              text = statusText,
              style = MaterialTheme.typography.bodySmall,
              color = if (inProgress) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              maxLines = 1,
            )
            if (bookmarkCount > 0) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.clearAndSetSemantics {
                  contentDescription = "Закладок: $bookmarkCount"
                },
              ) {
                Icon(
                  imageVector = KasaneruIcons.Bookmark,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = bookmarkCount.toString(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }
            }
            if (isCached) {
              Icon(
                imageVector = KasaneruIcons.CloudDone,
                contentDescription = "Сохранено офлайн",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
              )
            }
          }

          if (matchedInText) {
            Text(
              text = "Найдено совпадение в тексте главы",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(top = 2.dp),
            )
          }
        }

        Icon(
          imageVector = KasaneruIcons.ArrowForward,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier
            .padding(top = 10.dp)
            .size(18.dp),
        )
      }

      if (inProgress) {
        LinearProgressIndicator(
          progress = { pct.coerceIn(0f, 1f) },
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 64.dp, end = 16.dp, bottom = 10.dp)
            .height(3.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .clearAndSetSemantics {},
          trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
          strokeCap = StrokeCap.Round,
          gapSize = 0.dp,
          drawStopIndicator = {},
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ErrorEmptyState(
  message: String,
  bottomInset: Dp,
  reducedMotion: Boolean,
  onRetry: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(horizontal = 32.dp)
      .padding(top = 32.dp, bottom = bottomInset + 32.dp),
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
      text = "Не удалось загрузить оглавление",
      style = KasaneruEmphasizedTypography.titleLarge,
      color = MaterialTheme.colorScheme.onSurface,
      textAlign = TextAlign.Center,
      modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = message,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(20.dp))
    FilledTonalButton(
      onClick = onRetry,
      shapes = ButtonDefaults.shapes(),
    ) {
      Icon(KasaneruIcons.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text("Повторить", style = KasaneruEmphasizedTypography.labelLarge)
    }
  }
}
