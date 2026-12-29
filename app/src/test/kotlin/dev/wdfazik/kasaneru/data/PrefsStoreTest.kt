package dev.wdfazik.kasaneru.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class InMemoryPreferencesDataStore : DataStore<Preferences> {
  private val state = MutableStateFlow(emptyPreferences())
  private val mutex = Mutex()

  override val data: Flow<Preferences> = state

  override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
    mutex.withLock {
      val updated = transform(state.value)
      state.value = updated
      updated
    }
}

class PrefsStoreTest {

  private lateinit var store: PrefsStore

  @Before
  fun setUp() {
    store = PrefsStore(InMemoryPreferencesDataStore())
  }

  @Test
  fun normalizeBaseUrlHandlesCaseInsensitiveSchemesAndBlank() {
    assertEquals(
      "https://example.com/books/",
      PrefsStore.normalizeBaseUrl("HTTPS://example.com/books"),
    )
    assertEquals(
      "https://example.com/books/",
      PrefsStore.normalizeBaseUrl("Http://example.com/books/"),
    )
    assertEquals(
      DEFAULT_BASE_URL,
      PrefsStore.normalizeBaseUrl("   "),
    )
  }

  @Test
  fun updatePrefsReturnsAtomicOldAndNewAndClampsBounds() = runTest {
    val (oldPrefs, newPrefs) = store.updatePrefs {
      it.copy(
        fontSizeSp = 99f,
        immersiveMode = true,
        tapZonePaging = true,
        baseUrl = "HTTPS://custom.example.org/kasaneru",
      )
    }
    assertEquals(19f, oldPrefs.fontSizeSp, 0.001f)
    assertEquals(28f, newPrefs.fontSizeSp, 0.001f)
    assertTrue(newPrefs.immersiveMode)
    assertTrue(newPrefs.tapZonePaging)
    assertEquals("https://custom.example.org/kasaneru/", newPrefs.baseUrl)
  }

  @Test
  fun progressClampingStickyDoneAndReset() = runTest {
    store.saveProgress("ch-1", 1.5f, 10, 0)
    val afterFinish = store.progressMap.first()["ch-1"]
    assertNotNull(afterFinish)
    assertEquals(1f, afterFinish!!.pct, 0.001f)
    assertTrue(afterFinish.done)

    // Reading earlier in an already-finished chapter keeps done = true
    store.saveProgress("ch-1", 0.35f, 3, 20)
    val midReread = store.progressMap.first()["ch-1"]!!
    assertEquals(0.35f, midReread.pct, 0.001f)
    assertTrue(midReread.done)

    store.resetChapterProgress("ch-1", clearDone = true)
    assertFalse("ch-1" in store.progressMap.first())
  }

  @Test
  fun bookmarksToggleRemoveRestoreAndBackupRoundTrip() = runTest {
    val added = store.toggleBookmark("ch-1", "Глава 1", 4, "*Важная* цитата.")
    assertTrue(added)
    assertEquals(1, store.bookmarks.first().size)
    assertEquals("Важная цитата.", store.bookmarks.first().first().snippet)

    val removed = store.removeBookmark("ch-1", 4)
    assertNotNull(removed)
    assertTrue(store.bookmarks.first().isEmpty())

    store.restoreBookmark(removed!!)
    assertEquals(1, store.bookmarks.first().size)

    store.saveProgress("ch-1", 0.5f, 4, 0)
    val backupJson = store.exportBackupJson()

    // Import into a fresh store
    val store2 = PrefsStore(InMemoryPreferencesDataStore())
    val summary = store2.importBackupJson(backupJson)
    assertEquals(1, summary.chaptersCount)
    assertEquals(1, summary.bookmarksCount)
    assertEquals("ch-1", store2.lastChapterId.first())
    assertEquals("Важная цитата.", store2.bookmarks.first().first().snippet)
  }

  @Test
  fun knownChapterIdsAreScopedPerBaseUrl() = runTest {
    val urlA = "https://example.com/a/"
    val urlB = "https://example.com/b/"
    store.recordKnownChapters(urlA, setOf("ch-1", "ch-2"))
    store.recordKnownChapters(urlB, setOf("ch-99"))

    assertEquals(setOf("ch-1", "ch-2"), store.getKnownChapterIds(urlA))
    assertEquals(setOf("ch-99"), store.getKnownChapterIds(urlB))
  }

  @Test
  fun greedAndPrideProgressBookmarksAndBackupStayIsolated() = runTest {
    store.saveProgress("chapter-01", 0.4f, 5, 0, IfRoute.GREED)
    store.saveProgress("chapter-01", 0.8f, 12, 0, IfRoute.PRIDE)
    store.toggleBookmark("chapter-01", "Жадность 1", 2, "Цитата Жадности", IfRoute.GREED)
    store.toggleBookmark("chapter-01", "Гордыня 1", 9, "Цитата Гордыни", IfRoute.PRIDE)

    assertEquals(0.4f, store.progressMapFor(IfRoute.GREED).first()["chapter-01"]!!.pct, 0.001f)
    assertEquals(0.8f, store.progressMapFor(IfRoute.PRIDE).first()["chapter-01"]!!.pct, 0.001f)
    assertEquals("Цитата Жадности", store.bookmarksFor(IfRoute.GREED).first().single().snippet)
    assertEquals("Цитата Гордыни", store.bookmarksFor(IfRoute.PRIDE).first().single().snippet)

    val backupJson = store.exportBackupJson()
    val fresh = PrefsStore(InMemoryPreferencesDataStore())
    val summary = fresh.importBackupJson(backupJson)
    assertEquals(2, summary.chaptersCount)
    assertEquals(2, summary.bookmarksCount)
    assertEquals(0.8f, fresh.progressMapFor(IfRoute.PRIDE).first()["chapter-01"]!!.pct, 0.001f)
    assertEquals("Цитата Гордыни", fresh.bookmarksFor(IfRoute.PRIDE).first().single().snippet)
  }

  @Test
  fun importBackupSanitizesNegativeIndicesAndInvalidPct() = runTest {
    val raw = """
      {
        "version": 2,
        "routes": {
          "greed": {
            "progressMap": {
              "chapter-01": { "pct": 2.5, "itemIndex": -7, "itemOffset": -40, "done": false }
            },
            "bookmarks": [
              { "chapterId": "chapter-01", "chapterTitle": "Глава 1", "paragraphIndex": -1, "snippet": "Bad" },
              { "chapterId": "chapter-01", "chapterTitle": "Глава 1", "paragraphIndex": 3, "snippet": "Good" }
            ]
          }
        }
      }
    """.trimIndent()
    val store = PrefsStore(InMemoryPreferencesDataStore())
    val summary = store.importBackupJson(raw)
    assertEquals(1, summary.chaptersCount)
    assertEquals(1, summary.bookmarksCount)
    val saved = store.progressMapFor(IfRoute.GREED).first()["chapter-01"]!!
    assertEquals(1f, saved.pct, 0.001f)
    assertEquals(0, saved.itemIndex)
    assertEquals(0, saved.itemOffset)
    assertEquals(3, store.bookmarksFor(IfRoute.GREED).first().single().paragraphIndex)
  }

  @Test
  fun normalizeBaseUrlStripsQueryFragmentAndRejectsMalformedSchemes() {
    assertEquals(
      "https://example.com/books/",
      PrefsStore.normalizeBaseUrl("https://example.com/books?foo=1#bar"),
    )
    assertEquals(
      DEFAULT_BASE_URL,
      PrefsStore.normalizeBaseUrl("ftp://malicious.example.com/path"),
    )
  }

  @Test
  fun bookmarkNotePersistsAcrossUpdateAndBackupRoundTrip() = runTest {
    val store = PrefsStore(InMemoryPreferencesDataStore())
    store.updateBookmarkNote(
      chapterId = "chapter-02",
      chapterTitle = "Глава 2",
      paragraphIndex = 5,
      paragraphText = "— Почему же любовь всегда угасает?",
      note = "Ключевой момент петли",
      route = IfRoute.GREED,
    )
    val saved = store.bookmarksFor(IfRoute.GREED).first().single()
    assertEquals("Ключевой момент петли", saved.note)

    val backup = store.exportBackupJson()
    val restored = PrefsStore(InMemoryPreferencesDataStore())
    restored.importBackupJson(backup)
    assertEquals("Ключевой момент петли", restored.bookmarksFor(IfRoute.GREED).first().single().note)
  }

  @Test
  fun readingModePersistsSurvivesStyleResetAndBackupRoundTrip() = runTest {
    assertEquals(ReadingMode.SCROLL, store.prefs.first().readingMode)

    store.updatePrefs { it.copy(readingMode = ReadingMode.BOOK, fontSizeSp = 24f) }
    assertEquals(ReadingMode.BOOK, store.prefs.first().readingMode)

    // Resetting typography style should preserve the chosen reading mode
    store.resetReaderStyle()
    assertEquals(ReadingMode.BOOK, store.prefs.first().readingMode)
    assertEquals(19f, store.prefs.first().fontSizeSp, 0.001f)

    val backup = store.exportBackupJson()
    val fresh = PrefsStore(InMemoryPreferencesDataStore())
    fresh.importBackupJson(backup)
    assertEquals(ReadingMode.BOOK, fresh.prefs.first().readingMode)
  }
}
