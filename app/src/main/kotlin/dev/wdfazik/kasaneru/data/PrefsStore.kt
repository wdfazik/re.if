package dev.wdfazik.kasaneru.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.SetSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
  name = "kasaneru_prefs",
  corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)
private val SNIPPET_STRIP_RE = Regex("\\*{1,3}([^*]+)\\*{1,3}")
private val SCHEME_PREFIX_RE = Regex("^https?://", RegexOption.IGNORE_CASE)

data class BackupRestoreSummary(
  val chaptersCount: Int,
  val bookmarksCount: Int,
)

class PrefsStore internal constructor(
  private val dataStore: DataStore<Preferences>,
) {
  constructor(context: Context) : this(context.dataStore)

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
  }
  private val compactJson = Json { ignoreUnknownKeys = true }
  private val progressMapSerializer = MapSerializer(String.serializer(), ChapterProgress.serializer())
  private val bookmarksSerializer = ListSerializer(ParagraphBookmark.serializer())
  private val knownByUrlSerializer = MapSerializer(String.serializer(), SetSerializer(String.serializer()))

  private object Keys {
    val ACTIVE_ROUTE = stringPreferencesKey("active_route")
    val THEME = stringPreferencesKey("theme")
    val SEPIA_ACCENT = stringPreferencesKey("sepia_accent")
    val READING_MODE = stringPreferencesKey("reading_mode")
    val FONT = stringPreferencesKey("font")
    val FONT_SIZE = floatPreferencesKey("font_size")
    val LINE_HEIGHT = floatPreferencesKey("line_height")
    val PARAGRAPH_SPACING = floatPreferencesKey("paragraph_spacing")
    val HORIZONTAL_PADDING = floatPreferencesKey("horizontal_padding")
    val JUSTIFY_TEXT = booleanPreferencesKey("justify_text")
    val FIRST_LINE_INDENT = booleanPreferencesKey("first_line_indent")
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val VOLUME_KEY_PAGING = booleanPreferencesKey("volume_key_paging")
    val TAP_ZONE_PAGING = booleanPreferencesKey("tap_zone_paging")
    val IMMERSIVE_MODE = booleanPreferencesKey("immersive_mode")
    val NOTIFY_NEW_CHAPTERS = booleanPreferencesKey("notify_new_chapters")
    val READING_WPM = intPreferencesKey("reading_wpm")
    val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
    val AUTO_SCROLL_SPEED = floatPreferencesKey("auto_scroll_speed")
    val BASE_URL = stringPreferencesKey("base_url")
    val PRIDE_BASE_URL = stringPreferencesKey("pride_base_url")
    val PROGRESS_MAP = stringPreferencesKey("progress_map")
    val PRIDE_PROGRESS_MAP = stringPreferencesKey("pride_progress_map")
    val BOOKMARKS_LIST = stringPreferencesKey("bookmarks_list")
    val PRIDE_BOOKMARKS_LIST = stringPreferencesKey("pride_bookmarks_list")
    val KNOWN_CHAPTER_IDS = stringSetPreferencesKey("known_chapter_ids")
    val KNOWN_CHAPTER_IDS_BY_URL = stringPreferencesKey("known_chapter_ids_by_url")
    val LAST_CHAPTER = stringPreferencesKey("last_chapter")
    val PRIDE_LAST_CHAPTER = stringPreferencesKey("pride_last_chapter")
    val OST_ENABLED = booleanPreferencesKey("ost_enabled")
    val OST_VOLUME = floatPreferencesKey("ost_volume")
    val OST_AUTO_SWITCH = booleanPreferencesKey("ost_auto_switch")
    val OST_CROSSFADE_SEC = floatPreferencesKey("ost_crossfade_sec")
    val OST_LOOP_TRACK = booleanPreferencesKey("ost_loop_track")
    val OST_PAUSE_BACKGROUND = booleanPreferencesKey("ost_pause_background")
    val OST_NOTIFY_CHANGE = booleanPreferencesKey("ost_notify_change")
  }

  private fun progressKey(route: IfRoute) = when (route) {
    IfRoute.GREED -> Keys.PROGRESS_MAP
    IfRoute.PRIDE -> Keys.PRIDE_PROGRESS_MAP
  }

  private fun bookmarksKey(route: IfRoute) = when (route) {
    IfRoute.GREED -> Keys.BOOKMARKS_LIST
    IfRoute.PRIDE -> Keys.PRIDE_BOOKMARKS_LIST
  }

  private fun lastChapterKey(route: IfRoute) = when (route) {
    IfRoute.GREED -> Keys.LAST_CHAPTER
    IfRoute.PRIDE -> Keys.PRIDE_LAST_CHAPTER
  }

  private val safeData: Flow<Preferences> = dataStore.data.catch { e ->
    if (e is IOException) emit(emptyPreferences()) else throw e
  }

  private fun prefsFrom(p: Preferences): ReaderPrefs = ReaderPrefs(
    activeRoute = IfRoute.fromIdOrNull(p[Keys.ACTIVE_ROUTE]) ?: IfRoute.GREED,
    theme = p[Keys.THEME]?.let { runCatching { ReaderTheme.valueOf(it) }.getOrNull() }
      ?: ReaderTheme.NIGHT,
    sepiaAccent = p[Keys.SEPIA_ACCENT]?.let { runCatching { SepiaAccent.valueOf(it) }.getOrNull() }
      ?: SepiaAccent.ROUTE,
    readingMode = p[Keys.READING_MODE]?.let { runCatching { ReadingMode.valueOf(it) }.getOrNull() }
      ?: ReadingMode.SCROLL,
    font = p[Keys.FONT]?.let { runCatching { ReaderFont.valueOf(it) }.getOrNull() }
      ?: ReaderFont.SERIF,
    fontSizeSp = p[Keys.FONT_SIZE] ?: 19f,
    lineHeightMultiplier = p[Keys.LINE_HEIGHT] ?: 1.60f,
    paragraphSpacingMultiplier = p[Keys.PARAGRAPH_SPACING] ?: 1.25f,
    horizontalPaddingDp = p[Keys.HORIZONTAL_PADDING] ?: 22f,
    justifyText = p[Keys.JUSTIFY_TEXT] ?: false,
    firstLineIndent = p[Keys.FIRST_LINE_INDENT] ?: false,
    keepScreenOn = p[Keys.KEEP_SCREEN_ON] ?: true,
    volumeKeyPaging = p[Keys.VOLUME_KEY_PAGING] ?: false,
    tapZonePaging = p[Keys.TAP_ZONE_PAGING] ?: false,
    immersiveMode = p[Keys.IMMERSIVE_MODE] ?: false,
    notifyNewChapters = p[Keys.NOTIFY_NEW_CHAPTERS] ?: true,
    readingWpm = (p[Keys.READING_WPM] ?: 200).coerceIn(120, 400),
    readerBrightness = p[Keys.READER_BRIGHTNESS] ?: -1f,
    autoScrollSpeedPxPerSec = (p[Keys.AUTO_SCROLL_SPEED] ?: 56f).coerceIn(24f, 180f),
    baseUrl = normalizeBaseUrl(p[Keys.BASE_URL] ?: GREED_DEFAULT_BASE_URL, GREED_DEFAULT_BASE_URL),
    prideBaseUrl = normalizeBaseUrl(p[Keys.PRIDE_BASE_URL] ?: PRIDE_DEFAULT_BASE_URL, PRIDE_DEFAULT_BASE_URL),
  )

  private fun writePrefsInto(p: androidx.datastore.preferences.core.MutablePreferences, next: ReaderPrefs) {
    p[Keys.ACTIVE_ROUTE] = next.activeRoute.id
    p[Keys.THEME] = next.theme.name
    p[Keys.SEPIA_ACCENT] = next.sepiaAccent.name
    p[Keys.READING_MODE] = next.readingMode.name
    p[Keys.FONT] = next.font.name
    p[Keys.FONT_SIZE] = next.fontSizeSp.coerceIn(14f, 28f)
    p[Keys.LINE_HEIGHT] = next.lineHeightMultiplier.coerceIn(1.35f, 2.2f)
    p[Keys.PARAGRAPH_SPACING] = next.paragraphSpacingMultiplier.coerceIn(0.6f, 2.2f)
    p[Keys.HORIZONTAL_PADDING] = next.horizontalPaddingDp.coerceIn(14f, 44f)
    p[Keys.JUSTIFY_TEXT] = next.justifyText
    p[Keys.FIRST_LINE_INDENT] = next.firstLineIndent
    p[Keys.KEEP_SCREEN_ON] = next.keepScreenOn
    p[Keys.VOLUME_KEY_PAGING] = next.volumeKeyPaging
    p[Keys.TAP_ZONE_PAGING] = next.tapZonePaging
    p[Keys.IMMERSIVE_MODE] = next.immersiveMode
    p[Keys.NOTIFY_NEW_CHAPTERS] = next.notifyNewChapters
    p[Keys.READING_WPM] = next.readingWpm.coerceIn(120, 400)
    p[Keys.READER_BRIGHTNESS] = if (next.readerBrightness < 0f) -1f else next.readerBrightness.coerceIn(0.02f, 1f)
    p[Keys.AUTO_SCROLL_SPEED] = next.autoScrollSpeedPxPerSec.coerceIn(24f, 180f)
    p[Keys.BASE_URL] = normalizeBaseUrl(next.baseUrl, GREED_DEFAULT_BASE_URL)
    p[Keys.PRIDE_BASE_URL] = normalizeBaseUrl(next.prideBaseUrl, PRIDE_DEFAULT_BASE_URL)
  }

  val prefs: Flow<ReaderPrefs> = safeData
    .map(::prefsFrom)
    .distinctUntilChanged()
    .flowOn(Dispatchers.Default)

  private fun ostPrefsFrom(p: Preferences): OstPrefs = OstPrefs(
    enabled = p[Keys.OST_ENABLED] ?: true,
    volume = (p[Keys.OST_VOLUME] ?: 0.45f).coerceIn(0f, 1f),
    autoSwitch = p[Keys.OST_AUTO_SWITCH] ?: true,
    crossfadeSec = (p[Keys.OST_CROSSFADE_SEC] ?: 2.5f).coerceIn(0f, 6f),
    loopTrack = p[Keys.OST_LOOP_TRACK] ?: true,
    pauseInBackground = p[Keys.OST_PAUSE_BACKGROUND] ?: true,
    notifyOnChange = p[Keys.OST_NOTIFY_CHANGE] ?: true,
  )

  private fun writeOstPrefsInto(p: androidx.datastore.preferences.core.MutablePreferences, next: OstPrefs) {
    p[Keys.OST_ENABLED] = next.enabled
    p[Keys.OST_VOLUME] = next.volume.coerceIn(0f, 1f)
    p[Keys.OST_AUTO_SWITCH] = next.autoSwitch
    p[Keys.OST_CROSSFADE_SEC] = next.crossfadeSec.coerceIn(0f, 6f)
    p[Keys.OST_LOOP_TRACK] = next.loopTrack
    p[Keys.OST_PAUSE_BACKGROUND] = next.pauseInBackground
    p[Keys.OST_NOTIFY_CHANGE] = next.notifyOnChange
  }

  val ostPrefs: Flow<OstPrefs> = safeData
    .map(::ostPrefsFrom)
    .distinctUntilChanged()
    .flowOn(Dispatchers.Default)

  suspend fun updateOstPrefs(transform: (OstPrefs) -> OstPrefs): OstPrefs {
    var result = OstPrefs()
    dataStore.edit { p ->
      val next = transform(ostPrefsFrom(p))
      writeOstPrefsInto(p, next)
      result = ostPrefsFrom(p)
    }
    return result
  }

  suspend fun resetOstPrefs(): OstPrefs = updateOstPrefs { OstPrefs() }

  fun progressMapFor(route: IfRoute): Flow<Map<String, ChapterProgress>> = safeData
    .map { it[progressKey(route)] }
    .distinctUntilChanged()
    .map { raw ->
      if (raw == null) return@map emptyMap()
      runCatching { compactJson.decodeFromString(progressMapSerializer, raw) }.getOrDefault(emptyMap())
    }
    .flowOn(Dispatchers.Default)

  fun bookmarksFor(route: IfRoute): Flow<List<ParagraphBookmark>> = safeData
    .map { it[bookmarksKey(route)] }
    .distinctUntilChanged()
    .map { raw ->
      if (raw == null) return@map emptyList()
      runCatching { compactJson.decodeFromString(bookmarksSerializer, raw) }.getOrDefault(emptyList())
    }
    .flowOn(Dispatchers.Default)

  fun lastChapterIdFor(route: IfRoute): Flow<String?> = safeData
    .map { it[lastChapterKey(route)] }
    .distinctUntilChanged()

  val progressMap: Flow<Map<String, ChapterProgress>> = progressMapFor(IfRoute.GREED)
  val bookmarks: Flow<List<ParagraphBookmark>> = bookmarksFor(IfRoute.GREED)
  val lastChapterId: Flow<String?> = lastChapterIdFor(IfRoute.GREED)

  suspend fun getKnownChapterIds(baseUrl: String): Set<String> {
    val norm = normalizeBaseUrl(baseUrl)
    val p = safeData.first()
    val byUrl = p[Keys.KNOWN_CHAPTER_IDS_BY_URL]?.let { raw ->
      runCatching { compactJson.decodeFromString(knownByUrlSerializer, raw) }.getOrNull()
    }
    if (byUrl != null && norm in byUrl) {
      return byUrl[norm].orEmpty()
    }
    if (norm == normalizeBaseUrl(DEFAULT_BASE_URL)) {
      return p[Keys.KNOWN_CHAPTER_IDS].orEmpty()
    }
    return emptySet()
  }

  suspend fun recordKnownChapters(baseUrl: String, ids: Set<String>) {
    if (ids.isEmpty()) return
    val norm = normalizeBaseUrl(baseUrl)
    withContext(Dispatchers.Default) {
      dataStore.edit { p ->
        val currentMap = p[Keys.KNOWN_CHAPTER_IDS_BY_URL]?.let { raw ->
          runCatching { compactJson.decodeFromString(knownByUrlSerializer, raw) }.getOrNull()
        }?.toMutableMap() ?: mutableMapOf()
        val existing = currentMap[norm]
          ?: if (norm == normalizeBaseUrl(DEFAULT_BASE_URL)) p[Keys.KNOWN_CHAPTER_IDS].orEmpty() else emptySet()
        if (norm in currentMap && ids.all { it in existing }) return@edit
        currentMap[norm] = existing + ids
        p[Keys.KNOWN_CHAPTER_IDS_BY_URL] = compactJson.encodeToString(knownByUrlSerializer, currentMap)
      }
    }
  }

  /** Atomically updates preferences and returns `(oldPrefs, newPrefs)`. */
  suspend fun updatePrefs(transform: (ReaderPrefs) -> ReaderPrefs): Pair<ReaderPrefs, ReaderPrefs> {
    var oldPrefs = ReaderPrefs()
    var newPrefs = ReaderPrefs()
    dataStore.edit { p ->
      val current = prefsFrom(p)
      oldPrefs = current
      val next = transform(current)
      writePrefsInto(p, next)
      newPrefs = prefsFrom(p)
    }
    return oldPrefs to newPrefs
  }

  suspend fun resetReaderStyle() {
    updatePrefs { current ->
      ReaderPrefs(
        activeRoute = current.activeRoute,
        readingMode = current.readingMode,
        notifyNewChapters = current.notifyNewChapters,
        baseUrl = current.baseUrl,
        prideBaseUrl = current.prideBaseUrl,
      )
    }
  }

  suspend fun saveProgress(
    chapterId: String,
    pct: Float,
    itemIndex: Int,
    itemOffset: Int,
    route: IfRoute = IfRoute.GREED,
  ) {
    val clamped = pct.coerceIn(0f, 1f)
    val pKey = progressKey(route)
    val lKey = lastChapterKey(route)
    withContext(Dispatchers.Default) {
      dataStore.edit { p ->
        val map = p[pKey]?.let {
          runCatching { compactJson.decodeFromString(progressMapSerializer, it) }.getOrNull()
        }?.toMutableMap() ?: mutableMapOf()
        val prev = map[chapterId]
        map[chapterId] = ChapterProgress(
          pct = clamped,
          itemIndex = itemIndex.coerceAtLeast(0),
          itemOffset = itemOffset.coerceAtLeast(0),
          done = (prev?.done == true) || clamped >= 0.98f,
          updatedAt = System.currentTimeMillis(),
        )
        p[pKey] = compactJson.encodeToString(progressMapSerializer, map)
        p[lKey] = chapterId
      }
    }
  }

  suspend fun setChapterDone(
    chapterId: String,
    done: Boolean,
    route: IfRoute = IfRoute.GREED,
  ) {
    val pKey = progressKey(route)
    dataStore.edit { p ->
      val map = p[pKey]?.let {
        runCatching { compactJson.decodeFromString(progressMapSerializer, it) }.getOrNull()
      }?.toMutableMap() ?: mutableMapOf()
      val prev = map[chapterId]
      map[chapterId] = ChapterProgress(
        pct = if (done) 1f else 0f,
        itemIndex = if (done) (prev?.itemIndex ?: 0) else 0,
        itemOffset = 0,
        done = done,
        updatedAt = System.currentTimeMillis(),
      )
      p[pKey] = compactJson.encodeToString(progressMapSerializer, map)
    }
  }

  suspend fun resetChapterProgress(
    chapterId: String,
    clearDone: Boolean = false,
    route: IfRoute = IfRoute.GREED,
  ) {
    val pKey = progressKey(route)
    dataStore.edit { p ->
      val map = p[pKey]?.let {
        runCatching { compactJson.decodeFromString(progressMapSerializer, it) }.getOrNull()
      }?.toMutableMap() ?: mutableMapOf()
      if (clearDone) {
        map.remove(chapterId)
      } else {
        val prev = map[chapterId]
        map[chapterId] = ChapterProgress(
          pct = 0f,
          itemIndex = 0,
          itemOffset = 0,
          done = prev?.done ?: false,
          updatedAt = System.currentTimeMillis(),
        )
      }
      p[pKey] = compactJson.encodeToString(progressMapSerializer, map)
    }
  }

  /** Toggles a paragraph bookmark; returns true if added, false if removed. */
  suspend fun toggleBookmark(
    chapterId: String,
    chapterTitle: String,
    paragraphIndex: Int,
    paragraphText: String,
    route: IfRoute = IfRoute.GREED,
  ): Boolean {
    var added = false
    val bKey = bookmarksKey(route)
    val cleanSnippet = SNIPPET_STRIP_RE.replace(paragraphText, "$1").trim().let {
      if (it.length > 220) it.take(217).trimEnd() + "…" else it
    }
    dataStore.edit { p ->
      val list = p[bKey]?.let {
        runCatching { compactJson.decodeFromString(bookmarksSerializer, it) }.getOrNull()
      }?.toMutableList() ?: mutableListOf()

      val existingIdx = list.indexOfFirst {
        it.chapterId == chapterId && it.paragraphIndex == paragraphIndex
      }
      if (existingIdx >= 0) {
        list.removeAt(existingIdx)
        added = false
      } else {
        list.add(
          0,
          ParagraphBookmark(
            chapterId = chapterId,
            chapterTitle = chapterTitle,
            paragraphIndex = paragraphIndex,
            snippet = cleanSnippet,
            createdAt = System.currentTimeMillis(),
          ),
        )
        added = true
      }
      p[bKey] = compactJson.encodeToString(bookmarksSerializer, list)
    }
    return added
  }

  suspend fun updateBookmarkNote(
    chapterId: String,
    chapterTitle: String,
    paragraphIndex: Int,
    paragraphText: String,
    note: String,
    route: IfRoute = IfRoute.GREED,
  ) {
    val bKey = bookmarksKey(route)
    val cleanNote = note.trim().take(400)
    val cleanSnippet = SNIPPET_STRIP_RE.replace(paragraphText, "$1").trim().let {
      if (it.length > 220) it.take(217).trimEnd() + "…" else it
    }
    dataStore.edit { p ->
      val list = p[bKey]?.let {
        runCatching { compactJson.decodeFromString(bookmarksSerializer, it) }.getOrNull()
      }?.toMutableList() ?: mutableListOf()

      val existingIdx = list.indexOfFirst {
        it.chapterId == chapterId && it.paragraphIndex == paragraphIndex
      }
      if (existingIdx >= 0) {
        list[existingIdx] = list[existingIdx].copy(note = cleanNote)
      } else {
        list.add(
          0,
          ParagraphBookmark(
            chapterId = chapterId,
            chapterTitle = chapterTitle,
            paragraphIndex = paragraphIndex,
            snippet = cleanSnippet,
            createdAt = System.currentTimeMillis(),
            note = cleanNote,
          ),
        )
      }
      p[bKey] = compactJson.encodeToString(bookmarksSerializer, list)
    }
  }

  suspend fun removeBookmark(
    chapterId: String,
    paragraphIndex: Int,
    route: IfRoute = IfRoute.GREED,
  ): ParagraphBookmark? {
    var removed: ParagraphBookmark? = null
    val bKey = bookmarksKey(route)
    dataStore.edit { p ->
      val list = p[bKey]?.let {
        runCatching { compactJson.decodeFromString(bookmarksSerializer, it) }.getOrNull()
      }?.toMutableList() ?: return@edit
      val idx = list.indexOfFirst { it.chapterId == chapterId && it.paragraphIndex == paragraphIndex }
      if (idx >= 0) {
        removed = list.removeAt(idx)
        p[bKey] = compactJson.encodeToString(bookmarksSerializer, list)
      }
    }
    return removed
  }

  suspend fun restoreBookmark(
    bookmark: ParagraphBookmark,
    route: IfRoute = IfRoute.GREED,
  ) {
    val bKey = bookmarksKey(route)
    dataStore.edit { p ->
      val list = p[bKey]?.let {
        runCatching { compactJson.decodeFromString(bookmarksSerializer, it) }.getOrNull()
      }?.toMutableList() ?: mutableListOf()
      if (list.none { it.chapterId == bookmark.chapterId && it.paragraphIndex == bookmark.paragraphIndex }) {
        list.add(0, bookmark)
        list.sortByDescending { it.createdAt }
        p[bKey] = compactJson.encodeToString(bookmarksSerializer, list)
      }
    }
  }

  private fun readRouteBackup(p: Preferences, route: IfRoute): RouteBackupData {
    val progress = p[progressKey(route)]?.let {
      runCatching { compactJson.decodeFromString(progressMapSerializer, it) }.getOrNull()
    }.orEmpty()
    val savedBookmarks = p[bookmarksKey(route)]?.let {
      runCatching { compactJson.decodeFromString(bookmarksSerializer, it) }.getOrNull()
    }.orEmpty()
    return RouteBackupData(
      progressMap = progress,
      bookmarks = savedBookmarks,
      lastChapterId = p[lastChapterKey(route)],
    )
  }

  suspend fun exportBackupJson(): String {
    val p = safeData.first()
    val greed = readRouteBackup(p, IfRoute.GREED)
    val pride = readRouteBackup(p, IfRoute.PRIDE)
    val backup = KasaneruBackup(
      version = 2,
      exportedAt = System.currentTimeMillis(),
      progressMap = greed.progressMap,
      bookmarks = greed.bookmarks,
      lastChapterId = greed.lastChapterId,
      routes = mapOf(
        IfRoute.GREED.id to greed,
        IfRoute.PRIDE.id to pride,
      ),
      prefs = prefsFrom(p),
    )
    return json.encodeToString(KasaneruBackup.serializer(), backup)
  }

  private fun sanitizeProgressMap(raw: Map<String, ChapterProgress>): Map<String, ChapterProgress> =
    raw.mapValues { (_, p) ->
      val safePct = if (p.pct.isFinite()) p.pct.coerceIn(0f, 1f) else 0f
      p.copy(
        pct = safePct,
        itemIndex = p.itemIndex.coerceAtLeast(0),
        itemOffset = p.itemOffset.coerceAtLeast(0),
      )
    }

  private fun sanitizeBookmarks(raw: List<ParagraphBookmark>): List<ParagraphBookmark> =
    raw.filter { it.chapterId.isNotBlank() && it.paragraphIndex >= 0 }

  suspend fun importBackupJson(raw: String): BackupRestoreSummary {
    val backup = compactJson.decodeFromString(KasaneruBackup.serializer(), raw)
    var chaptersCount = 0
    var bookmarksCount = 0
    dataStore.edit { p ->
      if (backup.routes.isNotEmpty()) {
        for (route in IfRoute.entries) {
          val data = backup.routes[route.id] ?: continue
          val safeProgress = sanitizeProgressMap(data.progressMap)
          val safeBookmarks = sanitizeBookmarks(data.bookmarks)
          p[progressKey(route)] = compactJson.encodeToString(progressMapSerializer, safeProgress)
          p[bookmarksKey(route)] = compactJson.encodeToString(bookmarksSerializer, safeBookmarks)
          if (data.lastChapterId != null) {
            p[lastChapterKey(route)] = data.lastChapterId
          } else {
            p.remove(lastChapterKey(route))
          }
          chaptersCount += safeProgress.size
          bookmarksCount += safeBookmarks.size
        }
      } else {
        // Legacy v1 backup: restore into Greed IF
        val safeProgress = sanitizeProgressMap(backup.progressMap)
        val safeBookmarks = sanitizeBookmarks(backup.bookmarks)
        p[Keys.PROGRESS_MAP] = compactJson.encodeToString(progressMapSerializer, safeProgress)
        p[Keys.BOOKMARKS_LIST] = compactJson.encodeToString(bookmarksSerializer, safeBookmarks)
        if (backup.lastChapterId != null) {
          p[Keys.LAST_CHAPTER] = backup.lastChapterId
        } else {
          p.remove(Keys.LAST_CHAPTER)
        }
        chaptersCount = safeProgress.size
        bookmarksCount = safeBookmarks.size
      }
      backup.prefs?.let { importedPrefs ->
        writePrefsInto(p, importedPrefs)
      }
    }
    return BackupRestoreSummary(
      chaptersCount = chaptersCount,
      bookmarksCount = bookmarksCount,
    )
  }

  companion object {
    fun normalizeBaseUrl(raw: String, fallback: String = DEFAULT_BASE_URL): String {
      val trimmed = raw.trim()
        .substringBefore('#')
        .substringBefore('?')
        .ifEmpty { fallback }
      val withoutScheme = trimmed
        .replaceFirst(SCHEME_PREFIX_RE, "")
        .trimStart('/')
      val validHost = withoutScheme.isNotEmpty() && !withoutScheme.contains("://")
      val fallbackHost = fallback.replaceFirst(SCHEME_PREFIX_RE, "").trimStart('/')
      val withHttps = "https://${if (validHost) withoutScheme else fallbackHost}"
      return if (withHttps.endsWith("/")) withHttps else "$withHttps/"
    }
  }
}
