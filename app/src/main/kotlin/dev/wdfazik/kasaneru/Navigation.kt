package dev.wdfazik.kasaneru

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.ui.KasaneruViewModel
import dev.wdfazik.kasaneru.ui.components.OstSettingsSheet
import dev.wdfazik.kasaneru.ui.components.SettingsSheet
import dev.wdfazik.kasaneru.ui.home.HomeScreen
import dev.wdfazik.kasaneru.ui.reader.ReaderScreen
import dev.wdfazik.kasaneru.ui.theme.KasaneruMotion
import dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private fun reducedMotionFadeTransition(): ContentTransform =
  fadeIn(
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationShort3,
      delayMillis = 40,
      easing = KasaneruMotion.StandardEasing,
    ),
  ) togetherWith fadeOut(
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationShort2,
      easing = KasaneruMotion.StandardEasing,
    ),
  )

/**
 * M3 Forward & Backward (Shared-Axis X) transition for hierarchical Home <-> Reader navigation.
 * Uses clean fades (exiting screen fades out before entering screen reaches full opacity)
 * paired with a subtle partial-width horizontal slide and Emphasized decelerate/accelerate curves.
 */
private fun hierarchicalForwardTransition(): ContentTransform =
  (slideInHorizontally(
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationMedium2,
      easing = KasaneruMotion.EmphasizedDecelerateEasing,
    ),
    initialOffsetX = { fullWidth -> (fullWidth * 0.12f).toInt() },
  ) + fadeIn(
    animationSpec = tween(
      durationMillis = 220,
      delayMillis = 70,
      easing = KasaneruMotion.EmphasizedDecelerateEasing,
    ),
  )) togetherWith (slideOutHorizontally(
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationShort4,
      easing = KasaneruMotion.EmphasizedAccelerateEasing,
    ),
    targetOffsetX = { fullWidth -> -(fullWidth * 0.08f).toInt() },
  ) + fadeOut(
    animationSpec = tween(
      durationMillis = 120,
      easing = KasaneruMotion.EmphasizedAccelerateEasing,
    ),
  ))

private fun hierarchicalBackwardTransition(): ContentTransform =
  (slideInHorizontally(
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationMedium2,
      easing = KasaneruMotion.EmphasizedDecelerateEasing,
    ),
    initialOffsetX = { fullWidth -> -(fullWidth * 0.10f).toInt() },
  ) + fadeIn(
    animationSpec = tween(
      durationMillis = 220,
      delayMillis = 60,
      easing = KasaneruMotion.EmphasizedDecelerateEasing,
    ),
  )) togetherWith (slideOutHorizontally(
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationShort4,
      easing = KasaneruMotion.EmphasizedAccelerateEasing,
    ),
    targetOffsetX = { fullWidth -> (fullWidth * 0.12f).toInt() },
  ) + fadeOut(
    animationSpec = tween(
      durationMillis = 120,
      easing = KasaneruMotion.EmphasizedAccelerateEasing,
    ),
  ))

private fun predictiveBackTransition(): ContentTransform =
  (fadeIn(
    animationSpec = tween(
      durationMillis = 240,
      delayMillis = 60,
      easing = KasaneruMotion.EmphasizedDecelerateEasing,
    ),
  ) + scaleIn(
    initialScale = 0.96f,
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationMedium2,
      easing = KasaneruMotion.EmphasizedDecelerateEasing,
    ),
  )) togetherWith (scaleOut(
    targetScale = 0.92f,
    animationSpec = tween(
      durationMillis = KasaneruMotion.DurationShort4,
      easing = KasaneruMotion.EmphasizedAccelerateEasing,
    ),
  ) + fadeOut(
    animationSpec = tween(
      durationMillis = 130,
      easing = KasaneruMotion.EmphasizedAccelerateEasing,
    ),
  ))

/**
 * M3 Lateral transition for peer chapter-to-chapter navigation (`Reader(A)` -> `Reader(B)`).
 * Per M3 Transitions guidance: peer content slides in unison horizontally with NO fade and NO parallax.
 */
/**
 * M3 Lateral transition for peer chapter-to-chapter navigation (`Reader(A)` -> `Reader(B)`).
 * Per M3 Transitions guidance: peer content slides in unison horizontally with NO fade and NO parallax,
 * driven by the Standard spatial spring for natural interruptible motion.
 */
private fun lateralChapterTransition(direction: Int): ContentTransform {
  val sign = if (direction >= 0) 1 else -1
  val lateralSpring = KasaneruMotion.standardDefaultSpatial<androidx.compose.ui.unit.IntOffset>()
  return slideInHorizontally(
    animationSpec = lateralSpring,
    initialOffsetX = { fullWidth -> fullWidth * sign },
  ) togetherWith slideOutHorizontally(
    animationSpec = lateralSpring,
    targetOffsetX = { fullWidth -> -fullWidth * sign },
  )
}

@Composable
fun MainNavigation(
  viewModel: KasaneruViewModel,
  pendingDeepLinkChapterId: String? = null,
  onConsumeDeepLink: () -> Unit = {},
) {
  val backStack = rememberNavBackStack(Home)
  val activeRoute by remember(viewModel) {
    viewModel.prefs.map { it.activeRoute }.distinctUntilChanged()
  }.collectAsStateWithLifecycle(initialValue = IfRoute.GREED)
  val reducedMotion = LocalReducedMotion.current
  var showSettings by rememberSaveable { mutableStateOf(false) }
  var showOstSheet by rememberSaveable { mutableStateOf(false) }

  val currentDest = backStack.lastOrNull()
  LaunchedEffect(currentDest, activeRoute) {
    if (currentDest == Home) {
      viewModel.onOstHomeVisible()
    }
  }

  // 0 = hierarchical (Home -> Reader), +1 = lateral next chapter, -1 = lateral previous chapter
  var lateralChapterDirection by remember { mutableIntStateOf(0) }

  LaunchedEffect(pendingDeepLinkChapterId) {
    val targetId = pendingDeepLinkChapterId
    if (!targetId.isNullOrBlank()) {
      lateralChapterDirection = 0
      val dest = Reader(targetId)
      if (backStack.lastOrNull() != dest) {
        while (backStack.size > 1) {
          backStack.removeLastOrNull()
        }
        backStack.add(dest)
      }
      onConsumeDeepLink()
    }
  }

  NavDisplay(
    backStack = backStack,
    onBack = {
      lateralChapterDirection = 0
      if (backStack.size > 1) {
        backStack.removeLastOrNull()
      }
    },
    transitionSpec = {
      when {
        reducedMotion -> reducedMotionFadeTransition()
        lateralChapterDirection != 0 -> lateralChapterTransition(lateralChapterDirection)
        else -> hierarchicalForwardTransition()
      }
    },
    popTransitionSpec = {
      if (reducedMotion) {
        reducedMotionFadeTransition()
      } else {
        hierarchicalBackwardTransition()
      }
    },
    predictivePopTransitionSpec = {
      if (reducedMotion) {
        reducedMotionFadeTransition()
      } else {
        predictiveBackTransition()
      }
    },
    entryProvider = entryProvider {
      entry<Home> {
        val homeState by viewModel.homeState.collectAsStateWithLifecycle()
        val homePrefs by remember(viewModel) {
          viewModel.prefs.map { Triple(it.activeRoute, it.activeBaseUrl, it.readingWpm) }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(
          initialValue = Triple(
            viewModel.prefs.value.activeRoute,
            viewModel.prefs.value.activeBaseUrl,
            viewModel.prefs.value.readingWpm,
          ),
        )
        val progressMap by viewModel.progressMap.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val lastChapterId by viewModel.lastChapterId.collectAsStateWithLifecycle()
        val ostEnabled by viewModel.ostEnabled.collectAsStateWithLifecycle()
        val ostPlaying by viewModel.ostPlaying.collectAsStateWithLifecycle()

        HomeScreen(
          state = homeState,
          activeRoute = homePrefs.first,
          baseUrl = homePrefs.second,
          readingWpm = homePrefs.third,
          progressMap = progressMap,
          bookmarks = bookmarks,
          lastChapterId = lastChapterId,
          events = viewModel.events,
          onSelectRoute = viewModel::selectRoute,
          onOpenChapter = { id, jumpIdx, searchQuery ->
            lateralChapterDirection = 0
            val dest = Reader(id, jumpIdx, searchQuery)
            if (backStack.lastOrNull() != dest) {
              backStack.add(dest)
            }
          },
          onRefresh = { viewModel.refreshCatalog(initial = false) },
          onDownloadAll = viewModel::downloadAllChapters,
          onSearchQueryChange = viewModel::setSearchQuery,
          onFilterChange = viewModel::setFilter,
          onToggleSort = viewModel::toggleSortOrder,
          onSetChapterDone = viewModel::setChapterDone,
          onResetChapterProgress = { id -> viewModel.resetChapterProgress(id, clearDone = true) },
          onDownloadSingleChapter = viewModel::downloadSingleChapter,
          onDeleteSingleChapterCache = viewModel::deleteSingleChapterCache,
          onRemoveBookmark = viewModel::removeBookmark,
          onRestoreBookmark = viewModel::restoreBookmark,
          ostEnabled = ostEnabled,
          ostPlaying = ostPlaying,
          onOpenOstSettings = { showOstSheet = true },
          onOpenSettings = { showSettings = true },
        )
      }
      entry<Reader> { key ->
        val readerState by viewModel.readerState.collectAsStateWithLifecycle()
        val prefs by viewModel.prefs.collectAsStateWithLifecycle()
        val catalogAndCached by remember(viewModel) {
          viewModel.homeState.map { it.catalog to it.cachedIds }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(
          initialValue = viewModel.homeState.value.catalog to viewModel.homeState.value.cachedIds,
        )
        val chapterBookmarks by remember(viewModel, key.chapterId) {
          viewModel.bookmarks.map { list -> list.filter { it.chapterId == key.chapterId } }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val ostEnabled by viewModel.ostEnabled.collectAsStateWithLifecycle()
        val ostPlaying by viewModel.ostPlaying.collectAsStateWithLifecycle()

        ReaderScreen(
          chapterId = key.chapterId,
          jumpToParagraph = key.jumpToParagraph,
          initialSearchQuery = key.initialSearchQuery,
          state = readerState,
          catalog = catalogAndCached.first,
          progressMapProvider = { viewModel.progressMap.value },
          cachedIds = catalogAndCached.second,
          prefs = prefs,
          chapterBookmarks = chapterBookmarks,
          isOverlayOpen = showSettings || showOstSheet,
          events = viewModel.events,
          onLoadChapter = viewModel::loadChapter,
          onPrefetchChapter = viewModel::prefetchChapter,
          onSaveProgress = viewModel::saveProgress,
          onResetProgress = { id -> viewModel.resetChapterProgress(id) },
          onToggleBookmark = viewModel::toggleParagraphBookmark,
          onUpdateBookmarkNote = viewModel::updateBookmarkNote,
          onRemoveBookmark = viewModel::removeBookmark,
          onRestoreBookmark = viewModel::restoreBookmark,
          onQuickCycleTheme = viewModel::quickCycleTheme,
          onSetReadingMode = { mode ->
            viewModel.updatePrefs { it.copy(readingMode = mode) }
          },
          onUpdateAutoScrollSpeed = { speed ->
            viewModel.updatePrefs { it.copy(autoScrollSpeedPxPerSec = speed) }
          },
          onBack = {
            lateralChapterDirection = 0
            if (backStack.size > 1) {
              backStack.removeLastOrNull()
            }
          },
          onOpenChapter = { nextId ->
            val chapters = catalogAndCached.first?.chapters.orEmpty()
            val curIdx = chapters.indexOfFirst { it.id == key.chapterId }
            val nextIdx = chapters.indexOfFirst { it.id == nextId }
            lateralChapterDirection = if (curIdx >= 0 && nextIdx >= 0 && nextIdx < curIdx) -1 else 1
            if (backStack.size > 1) {
              backStack.removeLastOrNull()
            }
            backStack.add(Reader(nextId))
          },
          ostEnabled = ostEnabled,
          ostPlaying = ostPlaying,
          onOpenOstSettings = { showOstSheet = true },
          onVisibleParagraphChanged = viewModel::onOstChapterParagraphChanged,
          onOpenSettings = { showSettings = true },
        )
      }
    },
  )

  if (showSettings) {
    val prefs by viewModel.prefs.collectAsStateWithLifecycle()
    SettingsSheet(
      prefs = prefs,
      onUpdatePrefs = viewModel::updatePrefs,
      onResetStyle = viewModel::resetReaderStyle,
      onExportBackup = viewModel::exportBackupJson,
      onImportBackup = viewModel::importBackupJson,
      onBackupMessage = viewModel::showMessage,
      onDismiss = { showSettings = false },
    )
  }

  if (showOstSheet) {
    val ostPrefs by viewModel.ostPrefs.collectAsStateWithLifecycle()
    val ostState by viewModel.ostState.collectAsStateWithLifecycle()
    OstSettingsSheet(
      ostPrefs = ostPrefs,
      ostState = ostState,
      ostPositionFlow = viewModel.ostPosition,
      onUpdatePrefs = viewModel::updateOstPrefs,
      onPreviewVolume = viewModel::previewOstVolume,
      onResetPrefs = viewModel::resetOstPrefs,
      onTogglePlayPause = viewModel::toggleOstPlayPause,
      onStepTrack = viewModel::stepOstTrack,
      onSelectTrack = viewModel::selectOstTrack,
      onSeekTo = viewModel::seekOstTo,
      onReturnToAuto = viewModel::returnOstToAutoSwitch,
      onDismiss = { showOstSheet = false },
    )
  }
}
