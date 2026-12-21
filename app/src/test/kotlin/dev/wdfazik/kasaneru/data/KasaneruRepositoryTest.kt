package dev.wdfazik.kasaneru.data

import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class KasaneruRepositoryTest {

  private lateinit var tempDir: java.io.File

  @Before
  fun setUp() {
    tempDir = Files.createTempDirectory("kasaneru_repo_test").toFile()
  }

  @After
  fun tearDown() {
    tempDir.deleteRecursively()
  }

  @Test
  fun dirForBaseUrlDoesNotCollideForLongSharedPrefixes() {
    val repo = KasaneruRepository(tempDir) { "" }
    val dirA = repo.dirForBaseUrl("https://wdfazik.github.io/rezero.kasaneru/mirror-alpha/")
    val dirB = repo.dirForBaseUrl("https://wdfazik.github.io/rezero.kasaneru/mirror-beta/")
    assertNotEquals(dirA.name, dirB.name)
  }

  @Test
  fun fetchCatalogCachesAndFallsBackOffline() = runTest {
    var shouldFail = false
    val catalogJson = """
      {
        "arcs": [{"id": "arc1", "title": "Пролог", "japanese": "序章"}],
        "chapters": [{"id": "ch-1", "title": "Глава 1", "file": "ch-1.json", "words": 2}]
      }
    """.trimIndent()
    val repo = KasaneruRepository(tempDir) {
      if (shouldFail) throw IOException("offline")
      catalogJson
    }

    val online = repo.fetchCatalogFromNetwork(DEFAULT_BASE_URL)
    assertFalse(online.fromCache)
    assertEquals(1, online.catalog.chapters.size)

    val peeked = repo.peekCachedCatalog(DEFAULT_BASE_URL)
    assertNotNull(peeked)
    assertTrue(peeked!!.fromCache)

    shouldFail = true
    val fallback = repo.fetchCatalogFromNetwork(DEFAULT_BASE_URL)
    assertTrue(fallback.fromCache)
    assertEquals("ch-1", fallback.catalog.chapters.first().id)
  }

  @Test
  fun loadChapterUsesCacheDetectsStalenessAndSupportsSearchAndDelete() = runTest {
    var fetchCount = 0
    var chapterJson = """
      {
        "id": "ch-1",
        "title": "Глава 1",
        "paragraphs": ["Привет, *Субару*!", "Второй абзац."]
      }
    """.trimIndent()
    val repo = KasaneruRepository(tempDir) {
      fetchCount++
      chapterJson
    }

    val meta = ChapterMeta(id = "ch-1", title = "Глава 1", file = "ch-1.json", words = 4)
    val (first, fromCache1) = repo.loadChapter(DEFAULT_BASE_URL, meta)
    assertFalse(fromCache1)
    assertEquals(1, fetchCount)
    assertEquals(2, first.resolvedParagraphs().size)

    // Fresh cache hit: no network call
    val (_, fromCache2) = repo.loadChapter(DEFAULT_BASE_URL, meta)
    assertTrue(fromCache2)
    assertEquals(1, fetchCount)

    // Full-text search strips markdown and is case-insensitive
    assertEquals(setOf("ch-1"), repo.searchCachedChapters(DEFAULT_BASE_URL, "субару"))
    assertEquals(emptySet<String>(), repo.searchCachedChapters(DEFAULT_BASE_URL, "с"))

    // Word count mismatch in catalog triggers refresh
    chapterJson = """
      {
        "id": "ch-1",
        "title": "Глава 1",
        "paragraphs": ["Привет, *Субару*!", "Второй абзац.", "Третий."]
      }
    """.trimIndent()
    val updatedMeta = meta.copy(words = 5)
    val (refreshed, fromCache3) = repo.loadChapter(DEFAULT_BASE_URL, updatedMeta)
    assertFalse(fromCache3)
    assertEquals(2, fetchCount)
    assertEquals(3, refreshed.resolvedParagraphs().size)
    assertEquals(setOf("ch-1"), repo.searchCachedChapters(DEFAULT_BASE_URL, "третий"))

    // Delete removes cache and search index
    val remaining = repo.deleteChapterCache(DEFAULT_BASE_URL, "ch-1")
    assertTrue(remaining.isEmpty())
    assertEquals(emptySet<String>(), repo.searchCachedChapters(DEFAULT_BASE_URL, "третий"))
  }

  @Test
  fun downloadAllChaptersSkipsFreshCacheAndCountsFailures() = runTest {
    val fetchedUrls = java.util.Collections.synchronizedList(mutableListOf<String>())
    val repo = KasaneruRepository(tempDir) { url ->
      fetchedUrls.add(url)
      when {
        url.endsWith("ch-1.json") -> """{"id":"ch-1","title":"One","paragraphs":["Hello world"]}"""
        url.endsWith("ch-2.json") -> throw IOException("HTTP 500")
        else -> """{"id":"ch-3","title":"Three","paragraphs":["Third chapter"]}"""
      }
    }

    val ch1 = ChapterMeta(id = "ch-1", title = "One", file = "ch-1.json", words = 2)
    val ch2 = ChapterMeta(id = "ch-2", title = "Two", file = "ch-2.json", words = 2)
    val ch3 = ChapterMeta(id = "ch-3", title = "Three", file = "ch-3.json", words = 2)

    // Pre-cache ch-1
    repo.loadChapter(DEFAULT_BASE_URL, ch1)
    assertEquals(1, fetchedUrls.size)

    val maxDone = java.util.concurrent.atomic.AtomicInteger(0)
    val lastTotal = java.util.concurrent.atomic.AtomicInteger(0)
    val summary = repo.downloadAllChapters(DEFAULT_BASE_URL, listOf(ch1, ch2, ch3)) { done, total ->
      maxDone.accumulateAndGet(done, ::maxOf)
      lastTotal.set(total)
    }

    assertEquals(3, maxDone.get())
    assertEquals(3, lastTotal.get())
    assertEquals(1, summary.failedCount)
    assertEquals(setOf("ch-1", "ch-3"), summary.cachedIds)
    // ch-1 was already fresh in cache, so only ch-2 and ch-3 were fetched during downloadAll
    assertEquals(3, fetchedUrls.size)
  }
}
