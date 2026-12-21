package dev.wdfazik.kasaneru.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.wdfazik.kasaneru.audio.OstPlayerManager
import dev.wdfazik.kasaneru.data.CatalogResponse
import dev.wdfazik.kasaneru.data.ChapterContent
import dev.wdfazik.kasaneru.data.ChapterMeta
import dev.wdfazik.kasaneru.data.ChapterProgress
import dev.wdfazik.kasaneru.data.HomeFilter
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.KasaneruRepository
import dev.wdfazik.kasaneru.data.NewChaptersWorker
import dev.wdfazik.kasaneru.data.OstPlaybackState
import dev.wdfazik.kasaneru.data.OstPrefs
import dev.wdfazik.kasaneru.data.ParagraphBookmark
import dev.wdfazik.kasaneru.data.PrefsStore
import dev.wdfazik.kasaneru.data.ReaderPrefs
import dev.wdfazik.kasaneru.data.humanizeErrorRu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import androidx.compose.runtime.Immutable
import dev.wdfazik.kasaneru.data.OstPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Immutable
data class HomeUiState(
  val isLoading: Boolean = true,
  val isRefreshing: Boolean = false,
  val catalog: CatalogResponse? = null,
  val fromCache: Boolean = false,
  val cachedIds: Set<String> = emptySet(),
  val downloadProgress: Pair<Int, Int>? = null,
  val searchQuery: String = "",
  val textSearchMatchIds: Set<String> = emptySet(),
  val filter: HomeFilter = HomeFilter.ALL,
  val newestFirst: Boolean = false,
  val error: String? = null,
)

@Immutable
data class ReaderUiState(
  val chapterId: String = "",
  val isLoading: Boolean = true,
  val meta: ChapterMeta? = null,
  val content: ChapterContent? = null,
  val paragraphs: List<String> = emptyList(),
  val initialProgress: ChapterProgress? = null,
  val fromCache: Boolean = false,
  val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class KasaneruViewModel(application: Application) : AndroidViewModel(application) {
  private val prefsStore = PrefsStore(application)
  private val repository = KasaneruRepository(application)

  private var catalogJob: Job? = null
  private var loadChapterJob: Job? = null
  private var downloadJob: Job? = null
  private var searchJob: Job? = null
  private var lastSavedProgressKey: String? = null

  val prefs: StateFlow<ReaderPrefs> = prefsStore.prefs.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = ReaderPrefs(),
  )

  private val activeRouteFlow = prefs.map { it.activeRoute }.distinctUntilChanged()

  val progressMap: StateFlow<Map<String, ChapterProgress>> = activeRouteFlow
    .flatMapLatest { route -> prefsStore.progressMapFor(route) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyMap(),
    )

  val bookmarks: StateFlow<List<ParagraphBookmark>> = activeRouteFlow
    .flatMapLatest { route -> prefsStore.bookmarksFor(route) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = emptyList(),
    )

  val lastChapterId: StateFlow<String?> = activeRouteFlow
    .flatMapLatest { route -> prefsStore.lastChapterIdFor(route) }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = null,
    )

  private val _homeState = MutableStateFlow(HomeUiState())
  val homeState: StateFlow<HomeUiState> = _homeState.asStateFlow()

  private val _readerState = MutableStateFlow(ReaderUiState())
  val readerState: StateFlow<ReaderUiState> = _readerState.asStateFlow()

  private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val events: SharedFlow<String> = _events.asSharedFlow()

  private val ostManager = OstPlayerManager(application) { toast ->
    _events.tryEmit(toast)
  }

  val ostPrefs: StateFlow<OstPrefs> = prefsStore.ostPrefs.stateIn(
    scope = viewModelScope,
    started = SharingStarted.Eagerly,
    initialValue = OstPrefs(),
  )

  val ostState: StateFlow<OstPlaybackState> = ostManager.state
  val ostPosition: StateFlow<OstPosition> = ostManager.position
  val ostPlaying: StateFlow<Boolean> = ostManager.state
    .map { it.isPlaying }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.Eagerly, false)
  val ostEnabled: StateFlow<Boolean> = ostPrefs
    .map { it.enabled }
    .distinctUntilChanged()
    .stateIn(viewModelScope, SharingStarted.Eagerly, true)

  init {
    refreshCatalog(initial = true)
    viewModelScope.launch {
      val initialPrefs = prefsStore.prefs.first()
      withContext(Dispatchers.IO) {
        NewChaptersWorker.syncSchedule(getApplication(), initialPrefs.notifyNewChapters)
      }
    }
    viewModelScope.launch {
      ostPrefs.collect { ostManager.applyPrefs(it) }
    }
    viewModelScope.launch {
      activeRouteFlow.collect { ostManager.onRouteChanged(it) }
    }
  }

  fun selectRoute(route: IfRoute) {
    viewModelScope.launch {
      val current = prefsStore.prefs.first()
      if (current.activeRoute == route) return@launch
      updatePrefs { it.copy(activeRoute = route) }
    }
  }

  fun refreshCatalog(initial: Boolean = false) {
    catalogJob?.cancel()
    catalogJob = viewModelScope.launch {
      val currentPrefs = prefsStore.prefs.first()
      val baseUrl = currentPrefs.activeBaseUrl

      if (initial && _homeState.value.catalog == null) {
        val cached = repository.peekCachedCatalog(baseUrl)
        if (cached != null) {
          _homeState.update {
            it.copy(
              isLoading = false,
              isRefreshing = false,
              catalog = cached.catalog,
              fromCache = true,
              cachedIds = cached.cachedChapterIds,
              error = null,
            )
          }
        }
      }

      _homeState.update {
        it.copy(
          isLoading = initial && it.catalog == null,
          isRefreshing = !initial,
          error = null,
        )
      }

      try {
        val res = repository.fetchCatalogFromNetwork(baseUrl)
        prefsStore.recordKnownChapters(baseUrl, res.catalog.chapters.map { it.id }.toSet())
        _homeState.update {
          it.copy(
            isLoading = false,
            isRefreshing = false,
            catalog = res.catalog,
            fromCache = res.fromCache,
            cachedIds = res.cachedChapterIds,
            error = null,
          )
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _homeState.update { current ->
          current.copy(
            isLoading = false,
            isRefreshing = false,
            error = if (current.catalog == null) humanizeErrorRu(e) else null,
          )
        }
        if (!initial && _homeState.value.catalog != null) {
          _events.tryEmit(humanizeErrorRu(e))
        }
      }
    }
  }

  fun setSearchQuery(query: String) {
    _homeState.update {
      it.copy(
        searchQuery = query,
        textSearchMatchIds = if (query.trim().length < 2) emptySet() else it.textSearchMatchIds,
      )
    }
    searchJob?.cancel()
    if (query.trim().length >= 2) {
      searchJob = viewModelScope.launch {
        delay(180)
        val baseUrl = prefsStore.prefs.first().activeBaseUrl
        val matches = repository.searchCachedChapters(baseUrl, query)
        _homeState.update { it.copy(textSearchMatchIds = matches) }
      }
    }
  }

  fun setFilter(filter: HomeFilter) {
    _homeState.update { it.copy(filter = filter) }
  }

  fun toggleSortOrder() {
    _homeState.update { it.copy(newestFirst = !it.newestFirst) }
  }

  fun downloadAllChapters() {
    val chapters = _homeState.value.catalog?.chapters ?: return
    if (chapters.isEmpty()) return
    if (downloadJob?.isActive == true) return

    val allCached = chapters.all { it.id in _homeState.value.cachedIds }
    if (allCached) {
      _events.tryEmit("Все главы уже сохранены для чтения без сети")
      return
    }

    _homeState.update { it.copy(downloadProgress = 0 to chapters.size) }
    downloadJob = viewModelScope.launch {
      try {
        val baseUrl = prefsStore.prefs.first().activeBaseUrl
        val summary = repository.downloadAllChapters(baseUrl, chapters) { done, total ->
          _homeState.update { it.copy(downloadProgress = done to total) }
        }
        _homeState.update { it.copy(downloadProgress = null, cachedIds = summary.cachedIds) }
        if (summary.failedCount == 0) {
          _events.tryEmit("Все главы сохранены для чтения без сети")
        } else {
          _events.tryEmit("Не удалось скачать глав: ${summary.failedCount}. Проверьте сеть.")
        }
      } catch (e: CancellationException) {
        _homeState.update { it.copy(downloadProgress = null) }
        throw e
      }
    }
  }

  fun downloadSingleChapter(meta: ChapterMeta) {
    viewModelScope.launch {
      val baseUrl = prefsStore.prefs.first().activeBaseUrl
      try {
        repository.loadChapter(baseUrl, meta, forceRefresh = true)
        val ids = repository.cachedChapterIds(baseUrl)
        if (baseUrl == prefsStore.prefs.first().activeBaseUrl) {
          _homeState.update { it.copy(cachedIds = ids) }
        }
        _events.tryEmit("Глава «${meta.title}» сохранена офлайн")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _events.tryEmit(humanizeErrorRu(e))
      }
    }
  }

  fun deleteSingleChapterCache(meta: ChapterMeta) {
    viewModelScope.launch {
      val baseUrl = prefsStore.prefs.first().activeBaseUrl
      val remaining = repository.deleteChapterCache(baseUrl, meta.id)
      if (baseUrl == prefsStore.prefs.first().activeBaseUrl) {
        _homeState.update { it.copy(cachedIds = remaining) }
      }
      _events.tryEmit("Глава «${meta.title}» удалена из офлайн-кэша")
    }
  }

  fun setChapterDone(chapterId: String, done: Boolean) {
    viewModelScope.launch {
      val route = prefsStore.prefs.first().activeRoute
      prefsStore.setChapterDone(chapterId, done, route)
      _events.tryEmit(if (done) "Глава отмечена прочитанной" else "Отметка «Прочитана» снята")
    }
  }

  fun loadChapter(chapterId: String, forceRefresh: Boolean = false) {
    val existing = _readerState.value
    if (!forceRefresh && existing.chapterId == chapterId && !existing.isLoading && existing.paragraphs.isNotEmpty()) {
      val latestSaved = progressMap.value[chapterId] ?: existing.initialProgress
      if (latestSaved != existing.initialProgress) {
        _readerState.update { it.copy(initialProgress = latestSaved) }
      }
      return
    }

    loadChapterJob?.cancel()
    loadChapterJob = viewModelScope.launch {
      val cachedMeta = _homeState.value.catalog?.chapters?.find { it.id == chapterId }
      _readerState.value = ReaderUiState(
        chapterId = chapterId,
        isLoading = true,
        meta = cachedMeta,
      )

      val currentPrefs = prefsStore.prefs.first()
      val route = currentPrefs.activeRoute
      val baseUrl = currentPrefs.activeBaseUrl
      val initialSaved = prefsStore.progressMapFor(route).first()[chapterId]

      val catalog = _homeState.value.catalog
        ?: repository.peekCachedCatalog(baseUrl)?.catalog
        ?: try {
          repository.fetchCatalogFromNetwork(baseUrl).catalog
        } catch (e: CancellationException) {
          throw e
        } catch (_: Exception) {
          null
        }

      if (catalog != null && _homeState.value.catalog == null) {
        val ids = repository.cachedChapterIds(baseUrl)
        _homeState.update {
          it.copy(
            isLoading = false,
            catalog = catalog,
            cachedIds = ids,
          )
        }
      }

      val meta = catalog?.chapters?.find { it.id == chapterId }
        ?: ChapterMeta(id = chapterId, title = chapterId)

      _readerState.value = ReaderUiState(
        chapterId = chapterId,
        isLoading = true,
        meta = meta,
        initialProgress = initialSaved,
      )

      try {
        val (content, fromCache) = repository.loadChapter(baseUrl, meta, forceRefresh = forceRefresh)
        val initialParagraphs = withContext(Dispatchers.Default) { content.resolvedParagraphs() }
        _readerState.value = ReaderUiState(
          chapterId = chapterId,
          isLoading = false,
          meta = meta,
          content = content,
          paragraphs = initialParagraphs,
          initialProgress = initialSaved,
          fromCache = fromCache,
          error = null,
        )
        if (!fromCache || chapterId !in _homeState.value.cachedIds) {
          _homeState.update { it.copy(cachedIds = it.cachedIds + chapterId) }
        }
        if (forceRefresh) {
          _events.tryEmit(
            if (fromCache) "Не удалось обновить главу — показана сохранённая копия" else "Текст главы обновлён",
          )
        } else if (fromCache) {
          // Stale-While-Revalidate: silently refresh cached chapter in background
          // so edits or newly added illustrations appear without manual refresh.
          try {
            val (freshContent, freshFromCache) = repository.loadChapter(baseUrl, meta, forceRefresh = true)
            if (!freshFromCache) {
              val freshParagraphs = withContext(Dispatchers.Default) { freshContent.resolvedParagraphs() }
              if (freshParagraphs != initialParagraphs || freshContent.title != content.title) {
                _readerState.update { cur ->
                  if (cur.chapterId == chapterId) {
                    cur.copy(
                      content = freshContent,
                      paragraphs = freshParagraphs,
                      fromCache = false,
                    )
                  } else cur
                }
              }
            }
          } catch (e: CancellationException) {
            throw e
          } catch (_: Exception) {
            // Silent background SWR failure: cached chapter stays visible.
          }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _readerState.value = ReaderUiState(
          chapterId = chapterId,
          isLoading = false,
          meta = meta,
          initialProgress = initialSaved,
          error = humanizeErrorRu(e),
        )
      }
    }
  }

  /** Silently pre-caches the upcoming chapter once the user nears the end of the current one. */
  fun prefetchChapter(meta: ChapterMeta) {
    viewModelScope.launch {
      try {
        val baseUrl = prefsStore.prefs.first().activeBaseUrl
        if (meta.id in _homeState.value.cachedIds) return@launch
        repository.loadChapter(baseUrl, meta, forceRefresh = false)
        val ids = repository.cachedChapterIds(baseUrl)
        if (baseUrl == prefsStore.prefs.first().activeBaseUrl) {
          _homeState.update { it.copy(cachedIds = ids) }
        }
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Silent best-effort prefetch.
      }
    }
  }

  fun saveProgress(chapterId: String, pct: Float, itemIndex: Int, itemOffset: Int) {
    val clamped = if (pct.isFinite()) pct.coerceIn(0f, 1f) else 0f
    val safeIndex = itemIndex.coerceAtLeast(0)
    val safeOffset = itemOffset.coerceAtLeast(0)
    val capturedRoute = prefs.value.activeRoute
    val dedupKey = "${capturedRoute.id}:$chapterId:$safeIndex:$safeOffset:${(clamped * 1000f).roundToInt()}"
    if (dedupKey == lastSavedProgressKey) return
    lastSavedProgressKey = dedupKey
    viewModelScope.launch {
      withContext(NonCancellable) {
        prefsStore.saveProgress(chapterId, clamped, safeIndex, safeOffset, capturedRoute)
      }
    }
  }

  fun resetChapterProgress(chapterId: String, clearDone: Boolean = false) {
    lastSavedProgressKey = null
    _readerState.update { cur ->
      if (cur.chapterId == chapterId) {
        cur.copy(
          initialProgress = if (clearDone) null else ChapterProgress(
            pct = 0f,
            itemIndex = 0,
            itemOffset = 0,
            done = cur.initialProgress?.done ?: false,
            updatedAt = System.currentTimeMillis(),
          ),
        )
      } else cur
    }
    viewModelScope.launch {
      val route = prefs.value.activeRoute
      prefsStore.resetChapterProgress(chapterId, clearDone = clearDone, route = route)
      if (clearDone) {
        _events.tryEmit("Прогресс главы сброшен")
      }
    }
  }

  fun toggleParagraphBookmark(
    chapterId: String,
    chapterTitle: String,
    paragraphIndex: Int,
    paragraphText: String,
  ) {
    viewModelScope.launch {
      val route = prefsStore.prefs.first().activeRoute
      val added = prefsStore.toggleBookmark(chapterId, chapterTitle, paragraphIndex, paragraphText, route)
      _events.tryEmit(if (added) "Закладка на абзац добавлена" else "Закладка удалена")
    }
  }

  fun removeBookmark(chapterId: String, paragraphIndex: Int) {
    viewModelScope.launch {
      val route = prefsStore.prefs.first().activeRoute
      prefsStore.removeBookmark(chapterId, paragraphIndex, route)
    }
  }

  fun restoreBookmark(bookmark: ParagraphBookmark) {
    viewModelScope.launch {
      val route = prefsStore.prefs.first().activeRoute
      prefsStore.restoreBookmark(bookmark, route)
    }
  }

  fun updateBookmarkNote(
    chapterId: String,
    chapterTitle: String,
    paragraphIndex: Int,
    paragraphText: String,
    note: String,
  ) {
    viewModelScope.launch {
      val route = prefsStore.prefs.first().activeRoute
      prefsStore.updateBookmarkNote(chapterId, chapterTitle, paragraphIndex, paragraphText, note, route)
      _events.tryEmit(if (note.isBlank()) "Заметка очищена" else "Заметка сохранена")
    }
  }

  fun quickCycleTheme() {
    val cycle = listOf(
      dev.wdfazik.kasaneru.data.ReaderTheme.NIGHT,
      dev.wdfazik.kasaneru.data.ReaderTheme.OLED,
      dev.wdfazik.kasaneru.data.ReaderTheme.PAPER,
      dev.wdfazik.kasaneru.data.ReaderTheme.SEPIA,
    )
    viewModelScope.launch {
      val current = prefsStore.prefs.first().theme
      val idx = cycle.indexOf(current)
      val next = if (idx >= 0) cycle[(idx + 1) % cycle.size] else cycle.first()
      prefsStore.updatePrefs { it.copy(theme = next) }
      _events.tryEmit("Тема: ${next.titleRu}")
    }
  }

  suspend fun exportBackupJson(): String = prefsStore.exportBackupJson()

  suspend fun importBackupJson(raw: String): Result<String> = try {
    val summary = prefsStore.importBackupJson(raw)
    val updatedPrefs = prefsStore.prefs.first()
    NewChaptersWorker.syncSchedule(getApplication(), updatedPrefs.notifyNewChapters)
    refreshCatalog(initial = true)
    val msg = "Восстановлено глав: ${summary.chaptersCount}, закладок: ${summary.bookmarksCount}"
    _events.tryEmit(msg)
    Result.success(msg)
  } catch (e: CancellationException) {
    throw e
  } catch (_: Exception) {
    val msg = "Не удалось прочитать файл резервной копии"
    _events.tryEmit(msg)
    Result.failure(IllegalArgumentException(msg))
  }

  fun updatePrefs(transform: (ReaderPrefs) -> ReaderPrefs) {
    viewModelScope.launch {
      val (oldPrefs, newPrefs) = prefsStore.updatePrefs(transform)
      val sourceChanged = oldPrefs.activeRoute != newPrefs.activeRoute ||
        oldPrefs.activeBaseUrl != newPrefs.activeBaseUrl
      if (sourceChanged) {
        val activeChapterId = _readerState.value.chapterId
        val urlChangedSameRoute = oldPrefs.activeRoute == newPrefs.activeRoute &&
          oldPrefs.activeBaseUrl != newPrefs.activeBaseUrl
        loadChapterJob?.cancel()
        downloadJob?.cancel()
        searchJob?.cancel()
        _homeState.update {
          it.copy(
            isLoading = true,
            catalog = null,
            fromCache = false,
            cachedIds = emptySet(),
            downloadProgress = null,
            searchQuery = if (oldPrefs.activeRoute != newPrefs.activeRoute) "" else it.searchQuery,
            textSearchMatchIds = emptySet(),
            error = null,
          )
        }
        _readerState.value = ReaderUiState()
        refreshCatalog(initial = true)
        if (urlChangedSameRoute && activeChapterId.isNotBlank()) {
          loadChapter(activeChapterId, forceRefresh = true)
        }
      }
      if (oldPrefs.notifyNewChapters != newPrefs.notifyNewChapters) {
        withContext(Dispatchers.IO) {
          NewChaptersWorker.syncSchedule(getApplication(), newPrefs.notifyNewChapters)
        }
      }
    }
  }

  fun showMessage(message: String) {
    _events.tryEmit(message)
  }

  fun resetReaderStyle() {
    viewModelScope.launch {
      prefsStore.resetReaderStyle()
    }
  }

  fun updateOstPrefs(transform: (OstPrefs) -> OstPrefs) {
    viewModelScope.launch {
      prefsStore.updateOstPrefs(transform)
    }
  }

  fun resetOstPrefs() {
    viewModelScope.launch {
      prefsStore.resetOstPrefs()
    }
  }

  fun onOstHomeVisible() = ostManager.onHomeVisible()

  fun onOstChapterParagraphChanged(chapterId: String, paragraphIndex: Int) =
    ostManager.onChapterParagraphChanged(chapterId, paragraphIndex)

  fun toggleOstPlayPause() {
    if (!ostPrefs.value.enabled) {
      updateOstPrefs { it.copy(enabled = true) }
    } else {
      ostManager.togglePlayPause()
    }
  }

  fun selectOstTrack(trackId: String) {
    if (!ostPrefs.value.enabled) {
      updateOstPrefs { it.copy(enabled = true) }
    }
    ostManager.selectTrack(trackId)
  }

  fun stepOstTrack(delta: Int) {
    if (!ostPrefs.value.enabled) {
      updateOstPrefs { it.copy(enabled = true) }
    }
    ostManager.stepTrack(delta)
  }

  fun previewOstVolume(volume: Float) = ostManager.previewVolume(volume)

  fun seekOstTo(positionMs: Long) = ostManager.seekTo(positionMs)

  fun returnOstToAutoSwitch() {
    if (!ostPrefs.value.autoSwitch) {
      updateOstPrefs { it.copy(autoSwitch = true) }
    }
    ostManager.returnToAutoSwitch()
  }

  fun onAppForegrounded() = ostManager.onAppForegrounded()

  fun onAppBackgrounded() = ostManager.onAppBackgrounded()

  override fun onCleared() {
    ostManager.release()
    super.onCleared()
  }
}
