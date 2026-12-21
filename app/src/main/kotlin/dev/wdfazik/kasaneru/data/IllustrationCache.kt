package dev.wdfazik.kasaneru.data

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Memory + atomic disk cache for chapter illustrations.
 * - Byte-bounded in-memory [LruCache] (capped at 32 MB or 1/8th heap) prevents OOM & scroll flicker.
 * - Uses hardware bitmaps on API 28+ (`ALLOCATOR_HARDWARE`) for zero-copy GPU rendering.
 * - File-backed decoding eliminates double-buffered `ByteArray` heap spikes.
 * - In-flight request deduplication coalesces rapid scroll requests for the same URL.
 * - Caches image aspect ratios so evicted images reserve exact layout height without scroll jumps.
 */
object IllustrationCache {
  private const val MAX_DIM_PX = 2048
  private const val MAX_DISK_BYTES = 30L * 1024L * 1024L
  private const val MAX_DOWNLOAD_BYTES = 20 * 1024 * 1024

  private val maxMemoryKb: Int = run {
    val heapEighthKb = (Runtime.getRuntime().maxMemory() / 8L / 1024L).toInt()
    min(heapEighthKb.coerceAtLeast(8 * 1024), 32 * 1024)
  }

  private val memoryCache = object : LruCache<String, ImageBitmap>(maxMemoryKb) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
      ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).toInt().coerceAtLeast(1)
  }

  private val aspectRatios = ConcurrentHashMap<String, Float>()
  private val inFlight = ConcurrentHashMap<String, CompletableDeferred<ImageBitmap?>>()

  fun peekMemory(url: String): ImageBitmap? = memoryCache.get(url)

  fun peekAspectRatio(url: String): Float? = aspectRatios[url]

  fun clearMemory() {
    memoryCache.evictAll()
  }

  suspend fun load(
    context: Context,
    url: String,
    forceRefresh: Boolean = false,
  ): ImageBitmap? {
    if (!forceRefresh) {
      memoryCache.get(url)?.let { return it }
      inFlight[url]?.let { existing ->
        return existing.await()
      }
    }

    val deferred = CompletableDeferred<ImageBitmap?>()
    if (!forceRefresh) {
      val prev = inFlight.putIfAbsent(url, deferred)
      if (prev != null) return prev.await()
    }

    return try {
      val result = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()
        val digest = sha256Hex12(url)
        val cacheDir = File(context.cacheDir, "illustrations").apply { mkdirs() }
        val cacheFile = File(cacheDir, "$digest.img")

        val hasDiskCache = !forceRefresh && cacheFile.isFile && cacheFile.length() > 0L
        if (hasDiskCache) {
          runCatching { cacheFile.setLastModified(System.currentTimeMillis()) }
        } else {
          val downloaded = downloadBytes(url) ?: return@withContext null
          if (downloaded.isEmpty()) return@withContext null
          writeAtomically(cacheFile, downloaded)
          trimDiskCache(cacheDir)
        }

        currentCoroutineContext().ensureActive()
        val decoded = decodeBoundedFromFile(cacheFile) ?: run {
          if (hasDiskCache) runCatching { cacheFile.delete() }
          return@withContext null
        }

        if (decoded.width > 0 && decoded.height > 0) {
          aspectRatios[url] = (decoded.width.toFloat() / decoded.height.toFloat()).coerceIn(0.45f, 2.2f)
        }
        memoryCache.put(url, decoded)
        decoded
      }
      deferred.complete(result)
      result
    } catch (e: CancellationException) {
      deferred.cancel(e)
      throw e
    } catch (t: Throwable) {
      deferred.complete(null)
      null
    } finally {
      inFlight.remove(url, deferred)
    }
  }

  private fun sha256Hex12(input: String): String {
    val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
    val hex = CharArray(24)
    val digits = "0123456789abcdef"
    for (i in 0 until 12) {
      val v = bytes[i].toInt() and 0xFF
      hex[i * 2] = digits[v ushr 4]
      hex[i * 2 + 1] = digits[v and 0x0F]
    }
    return String(hex)
  }

  private suspend fun downloadBytes(url: String): ByteArray? {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
      requestMethod = "GET"
      instanceFollowRedirects = true
      connectTimeout = 10_000
      readTimeout = 20_000
      setRequestProperty("Accept", "image/webp,image/*,*/*")
      setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) ReIFAndroid/1.0")
    }
    val cancelHandle = currentCoroutineContext().job.invokeOnCompletion { cause ->
      if (cause is CancellationException) {
        runCatching { conn.disconnect() }
      }
    }
    return try {
      currentCoroutineContext().ensureActive()
      if (conn.responseCode !in 200..299) return null
      val declaredLen = conn.contentLengthLong
      if (declaredLen > MAX_DOWNLOAD_BYTES) return null
      conn.inputStream.use { stream ->
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        var total = 0
        while (true) {
          currentCoroutineContext().ensureActive()
          val n = stream.read(buf)
          if (n <= 0) break
          total += n
          if (total > MAX_DOWNLOAD_BYTES) return null
          out.write(buf, 0, n)
        }
        out.toByteArray()
      }
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      null
    } finally {
      cancelHandle.dispose()
      conn.disconnect()
    }
  }

  private fun writeAtomically(target: File, bytes: ByteArray) {
    val parent = target.parentFile ?: return
    parent.mkdirs()
    val tmp = runCatching { File.createTempFile(target.name, ".tmp", parent) }.getOrNull() ?: return
    try {
      tmp.writeBytes(bytes)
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
      }
    } catch (_: Exception) {
      // Ignore best-effort cache write failures
    } finally {
      if (tmp.exists()) tmp.delete()
    }
  }

  private fun trimDiskCache(cacheDir: File) {
    runCatching {
      val files = cacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
      var totalBytes = files.sumOf { it.length() }
      if (totalBytes <= MAX_DISK_BYTES) return
      val oldestFirst = files.sortedBy { it.lastModified() }
      for (file in oldestFirst) {
        if (totalBytes <= MAX_DISK_BYTES * 8 / 10) break
        val len = file.length()
        if (file.delete()) {
          totalBytes -= len
        }
      }
    }
  }

  private fun decodeBoundedFromFile(file: File): ImageBitmap? = runCatching {
    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val source = ImageDecoder.createSource(file)
      ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_HARDWARE
        val maxDim = max(info.size.width, info.size.height)
        if (maxDim > MAX_DIM_PX) {
          val scale = MAX_DIM_PX.toFloat() / maxDim.toFloat()
          decoder.setTargetSize(
            (info.size.width * scale).roundToInt().coerceAtLeast(1),
            (info.size.height * scale).roundToInt().coerceAtLeast(1),
          )
        }
      }
    } else {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(file.path, bounds)
      var sampleSize = 1
      val maxDim = max(bounds.outWidth, bounds.outHeight)
      while (maxDim > 0 && (maxDim / sampleSize) > MAX_DIM_PX) {
        sampleSize *= 2
      }
      val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      BitmapFactory.decodeFile(file.path, opts)
    }
    bitmap?.asImageBitmap()
  }.getOrNull()
}
