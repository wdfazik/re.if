package dev.wdfazik.kasaneru.data

import android.content.Context
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.Base64
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

data class CatalogLoadResult(
  val catalog: CatalogResponse,
  val fromCache: Boolean,
  val cachedChapterIds: Set<String>,
)

data class DownloadSummary(
  val cachedIds: Set<String>,
  val failedCount: Int,
)

class KasaneruRepository internal constructor(
  private val rootCacheDir: File,
  private val httpFetcher: suspend (String) -> String = ::defaultHttpGet,
) {
  constructor(context: Context) : this(File(context.noBackupFilesDir, "chapters_cache"))

  private val json = Json { ignoreUnknownKeys = true }
  private val writeMutex = Mutex()
  private val dirCache = java.util.concurrent.ConcurrentHashMap<String, File>()
  private val searchCacheLock = Any()
  private val searchTextCache = object : LinkedHashMap<String, String>(64, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean = size > 128
  }

  internal fun dirForBaseUrl(baseUrl: String): File {
    val norm = PrefsStore.normalizeBaseUrl(baseUrl)
    return dirCache.getOrPut(norm) {
      val digest = MessageDigest.getInstance("SHA-256").digest(norm.toByteArray(Charsets.UTF_8))
      val hex = CharArray(24)
      val digits = "0123456789abcdef"
      for (i in 0 until 12) {
        val v = digest[i].toInt() and 0xFF
        hex[i * 2] = digits[v ushr 4]
        hex[i * 2 + 1] = digits[v and 0x0F]
      }
      File(rootCacheDir, String(hex)).apply { mkdirs() }
    }
  }

  private fun indexCacheFile(baseUrl: String): File = File(dirForBaseUrl(baseUrl), "index.json")

  private fun encodeId(id: String): String =
    Base64.getUrlEncoder().withoutPadding().encodeToString(id.toByteArray(Charsets.UTF_8))

  private fun decodeId(encoded: String): String? = runCatching {
    String(Base64.getUrlDecoder().decode(encoded), Charsets.UTF_8)
  }.getOrNull()

  private fun chapterCacheFile(baseUrl: String, id: String): File =
    File(dirForBaseUrl(baseUrl), "ch_${encodeId(id)}.json")

  private fun searchCacheKey(dir: File, id: String): String = "${dir.name}:$id"

  private fun cachedChapterIdsSync(baseUrl: String): Set<String> {
    val files = dirForBaseUrl(baseUrl).listFiles() ?: return emptySet()
    return files.mapNotNull { file ->
      val name = file.name
      if (name.startsWith("ch_") && name.endsWith(".json") && file.length() > 0L) {
        decodeId(name.removePrefix("ch_").removeSuffix(".json"))
      } else null
    }.toSet()
  }

  suspend fun cachedChapterIds(baseUrl: String): Set<String> = withContext(Dispatchers.IO) {
    cachedChapterIdsSync(baseUrl)
  }

  suspend fun deleteChapterCache(baseUrl: String, chapterId: String): Set<String> =
    withContext(Dispatchers.IO) {
      val norm = PrefsStore.normalizeBaseUrl(baseUrl)
      val dir = dirForBaseUrl(norm)
      writeMutex.withLock {
        chapterCacheFile(norm, chapterId).delete()
        synchronized(searchCacheLock) { searchTextCache.remove(searchCacheKey(dir, chapterId)) }
      }
      cachedChapterIdsSync(norm)
    }

  /** Full-text search across offline-cached chapters (returns matching chapter IDs). */
  suspend fun searchCachedChapters(baseUrl: String, query: String): Set<String> =
    withContext(Dispatchers.IO) {
      val needle = query.trim()
      if (needle.length < 2) return@withContext emptySet()
      val norm = PrefsStore.normalizeBaseUrl(baseUrl)
      val dir = dirForBaseUrl(norm)
      val files = dir.listFiles() ?: return@withContext emptySet()
      val matches = mutableSetOf<String>()
      for (file in files) {
        currentCoroutineContext().ensureActive()
        val name = file.name
        if (!name.startsWith("ch_") || !name.endsWith(".json")) continue
        val id = decodeId(name.removePrefix("ch_").removeSuffix(".json")) ?: continue
        val cacheKey = searchCacheKey(dir, id)
        val searchableText = synchronized(searchCacheLock) { searchTextCache[cacheKey] } ?: run {
          val content = runCatching {
            json.decodeFromString<ChapterContent>(file.readText(Charsets.UTF_8))
          }.getOrNull() ?: return@run null
          val plain = content.resolvedParagraphs().joinToString("\n") { stripInlineMarkers(it) }
          synchronized(searchCacheLock) { searchTextCache[cacheKey] = plain }
          plain
        } ?: continue
        if (searchableText.contains(needle, ignoreCase = true)) {
          matches.add(id)
        }
      }
      matches
    }

  private suspend fun writeAtomically(target: File, content: String) {
    writeMutex.withLock {
      target.parentFile?.mkdirs()
      val tmp = File.createTempFile(target.name, ".tmp", target.parentFile)
      tmp.writeText(content, Charsets.UTF_8)
      try {
        Files.move(
          tmp.toPath(),
          target.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
          StandardCopyOption.ATOMIC_MOVE,
        )
      } catch (_: AtomicMoveNotSupportedException) {
        Files.move(
          tmp.toPath(),
          target.toPath(),
          StandardCopyOption.REPLACE_EXISTING,
        )
      } finally {
        if (tmp.exists()) tmp.delete()
      }
    }
  }

  private fun readCachedCatalogOrNull(baseUrl: String): CatalogResponse? {
    val file = indexCacheFile(baseUrl)
    if (!file.isFile) return null
    return try {
      json.decodeFromString<CatalogResponse>(file.readText(Charsets.UTF_8))
    } catch (_: Exception) {
      null
    }
  }

  /** Fast disk-only catalog read for instant Stale-While-Revalidate cold start. */
  suspend fun peekCachedCatalog(baseUrl: String): CatalogLoadResult? = withContext(Dispatchers.IO) {
    val cached = readCachedCatalogOrNull(baseUrl) ?: return@withContext null
    CatalogLoadResult(
      catalog = cached,
      fromCache = true,
      cachedChapterIds = cachedChapterIdsSync(baseUrl),
    )
  }

  suspend fun fetchCatalogFromNetwork(baseUrl: String): CatalogLoadResult =
    withContext(Dispatchers.IO) {
      val norm = PrefsStore.normalizeBaseUrl(baseUrl)
      val url = "${norm}data/chapters/index.json"
      try {
        val body = httpFetcher(url)
        val parsed = json.decodeFromString<CatalogResponse>(body)
        writeAtomically(indexCacheFile(norm), body)
        CatalogLoadResult(parsed, fromCache = false, cachedChapterIds = cachedChapterIdsSync(norm))
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        val cached = readCachedCatalogOrNull(norm)
        if (cached != null) {
          CatalogLoadResult(cached, fromCache = true, cachedChapterIds = cachedChapterIdsSync(norm))
        } else {
          throw e
        }
      }
    }

  suspend fun loadChapter(
    baseUrl: String,
    meta: ChapterMeta,
    forceRefresh: Boolean = false,
  ): Pair<ChapterContent, Boolean> = withContext(Dispatchers.IO) {
    val norm = PrefsStore.normalizeBaseUrl(baseUrl)
    val dir = dirForBaseUrl(norm)
    val cacheFile = chapterCacheFile(norm, meta.id)

    val cachedContent: ChapterContent? = if (!forceRefresh && cacheFile.isFile) {
      try {
        json.decodeFromString<ChapterContent>(cacheFile.readText(Charsets.UTF_8))
      } catch (_: Exception) {
        null
      }
    } else null

    val isStaleAgainstMeta = cachedContent != null && (
      (meta.words > 0 && countWords(cachedContent.resolvedParagraphs()) != meta.words) ||
        (meta.title.isNotBlank() && cachedContent.title.isNotBlank() && cachedContent.title != meta.title)
      )

    if (!forceRefresh && cachedContent != null && !isStaleAgainstMeta) {
      return@withContext cachedContent to true
    }

    val encodedFile = meta.fileName.split("/").joinToString("/") { segment ->
      URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
    }
    val url = "${norm}data/chapters/$encodedFile"
    try {
      val body = httpFetcher(url)
      val parsed = json.decodeFromString<ChapterContent>(body)
      writeAtomically(cacheFile, body)
      synchronized(searchCacheLock) { searchTextCache.remove(searchCacheKey(dir, meta.id)) }
      parsed to false
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val fallback = cachedContent ?: if (cacheFile.isFile) {
        runCatching { json.decodeFromString<ChapterContent>(cacheFile.readText(Charsets.UTF_8)) }.getOrNull()
      } else null
      if (fallback != null) {
        fallback to true
      } else {
        throw e
      }
    }
  }

  suspend fun downloadAllChapters(
    baseUrl: String,
    chapters: List<ChapterMeta>,
    onProgress: (done: Int, total: Int) -> Unit,
  ): DownloadSummary = withContext(Dispatchers.IO) {
    val total = chapters.size
    val doneCount = AtomicInteger(0)
    val failedCount = AtomicInteger(0)
    val semaphore = Semaphore(3)

    coroutineScope {
      chapters.map { meta ->
        async {
          semaphore.withPermit {
            try {
              loadChapter(baseUrl, meta, forceRefresh = false)
            } catch (e: CancellationException) {
              throw e
            } catch (_: Exception) {
              failedCount.incrementAndGet()
            } finally {
              onProgress(doneCount.incrementAndGet(), total)
            }
          }
        }
      }.awaitAll()
    }

    DownloadSummary(cachedIds = cachedChapterIdsSync(baseUrl), failedCount = failedCount.get())
  }

  companion object {
    internal suspend fun defaultHttpGet(urlString: String): String = withContext(Dispatchers.IO) {
      val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8_000
        readTimeout = 12_000
        useCaches = false
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "KasaneruAndroid/1.2")
      }
      val cancelHandle = currentCoroutineContext().job.invokeOnCompletion { cause ->
        if (cause is CancellationException) {
          runCatching { conn.disconnect() }
        }
      }
      try {
        currentCoroutineContext().ensureActive()
        val code = conn.responseCode
        if (code !in 200..299) {
          throw IOException("HTTP $code при загрузке $urlString")
        }
        conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
      } finally {
        cancelHandle.dispose()
        conn.disconnect()
      }
    }
  }
}
