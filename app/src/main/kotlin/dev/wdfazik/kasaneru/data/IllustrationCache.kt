package dev.wdfazik.kasaneru.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import android.util.Log
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.math.max
import kotlin.math.min

sealed interface IllustrationLoadResult {
  data class Success(val bitmap: ImageBitmap) : IllustrationLoadResult
  data class Failure(val reasonRu: String) : IllustrationLoadResult
}

/**
 * Memory + atomic disk cache for chapter illustrations.
 * - Downloads run on a dedicated application-level IO scope so brief LazyColumn scroll-outs
 *   do not abort in-flight downloads.
 * - Handles multi-hop & cross-protocol redirects plus transient-network retry.
 * - Multi-tier subsampled decoding (ImageDecoder -> BitmapFactory ARGB_8888 -> RGB_565)
 *   prevents OOM on high-resolution illustrations across all OEMs.
 */
object IllustrationCache {
  private const val TAG = "IllustrationCache"
  private const val MAX_DIM_PX = 2800
  private const val MAX_DISK_BYTES = 160L * 1024L * 1024L
  private const val MAX_DOWNLOAD_BYTES = 64L * 1024L * 1024L
  private const val MAX_REDIRECTS = 5

  private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  private val maxMemoryKb: Int = run {
    val heapSixthKb = (Runtime.getRuntime().maxMemory() / 6L / 1024L).toInt()
    min(heapSixthKb.coerceAtLeast(12 * 1024), 48 * 1024)
  }

  private val memoryCache = object : LruCache<String, ImageBitmap>(maxMemoryKb) {
    override fun sizeOf(key: String, value: ImageBitmap): Int =
      ((value.width.toLong() * value.height.toLong() * 4L) / 1024L).toInt().coerceAtLeast(1)
  }

  private val aspectRatios = ConcurrentHashMap<String, Float>()
  private val inFlight = ConcurrentHashMap<String, Deferred<IllustrationLoadResult>>()

  fun peekMemory(url: String): ImageBitmap? = memoryCache.get(url)

  fun peekAspectRatio(url: String): Float? = aspectRatios[url]

  fun clearMemory() {
    memoryCache.evictAll()
  }

  suspend fun load(
    context: Context,
    url: String,
    forceRefresh: Boolean = false,
  ): ImageBitmap? = when (val res = loadResult(context, url, forceRefresh)) {
    is IllustrationLoadResult.Success -> res.bitmap
    is IllustrationLoadResult.Failure -> null
  }

  suspend fun loadResult(
    context: Context,
    url: String,
    forceRefresh: Boolean = false,
  ): IllustrationLoadResult {
    if (!forceRefresh) {
      memoryCache.get(url)?.let { return IllustrationLoadResult.Success(it) }
      inFlight[url]?.let { existing ->
        return existing.await()
      }
    }

    val appContext = context.applicationContext
    val job = ioScope.async {
      loadInternal(appContext, url, forceRefresh)
    }

    val activeJob = if (forceRefresh) {
      inFlight[url] = job
      job
    } else {
      val prev = inFlight.putIfAbsent(url, job)
      if (prev != null) {
        job.cancel()
        prev
      } else {
        job
      }
    }

    activeJob.invokeOnCompletion {
      inFlight.remove(url, activeJob)
    }

    return activeJob.await()
  }

  private suspend fun loadInternal(
    appContext: Context,
    url: String,
    forceRefresh: Boolean,
  ): IllustrationLoadResult {
    return try {
      val digest = sha256Hex12(url)
      val cacheDir = File(appContext.cacheDir, "illustrations").apply { mkdirs() }
      val cacheFile = File(cacheDir, "$digest.img")

      var hasDiskCache = !forceRefresh && cacheFile.isFile && cacheFile.length() > 0L
      if (hasDiskCache) {
        runCatching { cacheFile.setLastModified(System.currentTimeMillis()) }
      } else {
        val downloadError = downloadWithRetry(url, cacheFile)
        if (downloadError != null) {
          return IllustrationLoadResult.Failure(downloadError)
        }
        trimDiskCache(cacheDir, keepFile = cacheFile)
      }

      var decoded = decodeBoundedFromFile(cacheFile)
      if (decoded == null && hasDiskCache) {
        // Cached file may be truncated or corrupt — re-download once.
        runCatching { cacheFile.delete() }
        hasDiskCache = false
        val downloadError = downloadWithRetry(url, cacheFile)
        if (downloadError != null) {
          return IllustrationLoadResult.Failure(downloadError)
        }
        trimDiskCache(cacheDir, keepFile = cacheFile)
        decoded = decodeBoundedFromFile(cacheFile)
      }

      if (decoded == null) {
        runCatching { cacheFile.delete() }
        Log.w(TAG, "Failed to decode illustration from $url")
        return IllustrationLoadResult.Failure("Не удалось декодировать изображение")
      }

      if (decoded.width > 0 && decoded.height > 0) {
        aspectRatios[url] = (decoded.width.toFloat() / decoded.height.toFloat()).coerceIn(0.45f, 2.5f)
      }
      memoryCache.put(url, decoded)
      IllustrationLoadResult.Success(decoded)
    } catch (e: CancellationException) {
      throw e
    } catch (t: Throwable) {
      Log.w(TAG, "Unexpected error loading illustration: $url", t)
      IllustrationLoadResult.Failure(humanizeImageError(t))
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

  private suspend fun downloadWithRetry(url: String, target: File): String? {
    var lastError: String? = null
    for (attempt in 0..1) {
      val err = downloadToFileAtomically(url, target)
      if (err == null) return null
      lastError = err
      if (attempt == 0) delay(450L)
    }
    return lastError
  }

  /** Returns null on success, or a localized Russian error message on failure. */
  private suspend fun downloadToFileAtomically(url: String, target: File): String? {
    val parent = target.parentFile ?: return "Нет доступа к кэшу"
    parent.mkdirs()
    val tmp = runCatching { File.createTempFile(target.name, ".tmp", parent) }.getOrNull()
      ?: return "Не удалось создать временный файл"

    var currentUrl = url
    var conn: HttpURLConnection? = null
    return try {
      var redirects = 0
      var code = -1
      while (true) {
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        conn?.disconnect()
        val opened = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          instanceFollowRedirects = false
          connectTimeout = 15_000
          readTimeout = 45_000
          useCaches = false
          setRequestProperty("Accept", "image/webp,image/png,image/jpeg,image/*,*/*")
          setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) ReIFAndroid/1.0")
        }
        conn = opened
        code = opened.responseCode
        if (code in 300..399) {
          val location = opened.getHeaderField("Location")
          if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
            return "Слишком много перенаправлений (HTTP $code)"
          }
          currentUrl = URL(URL(currentUrl), location).toString()
          redirects += 1
          continue
        }
        break
      }

      val activeConn = conn ?: return "Ошибка соединения"
      if (code !in 200..299) {
        Log.w(TAG, "HTTP $code downloading $currentUrl")
        return "Сервер вернул ошибку HTTP $code"
      }
      val declaredLen = activeConn.contentLengthLong
      if (declaredLen > MAX_DOWNLOAD_BYTES) {
        return "Иллюстрация слишком большая (${declaredLen / (1024 * 1024)} МБ)"
      }

      var total = 0L
      activeConn.inputStream.use { stream ->
        tmp.outputStream().use { out ->
          val buf = ByteArray(32 * 1024)
          while (true) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            val n = stream.read(buf)
            if (n <= 0) break
            total += n
            if (total > MAX_DOWNLOAD_BYTES) {
              return "Иллюстрация превышает лимит размера"
            }
            out.write(buf, 0, n)
          }
          out.flush()
        }
      }
      if (total <= 0L) return "Получен пустой файл иллюстрации"

      moveFileSafely(tmp, target)
      null
    } catch (e: CancellationException) {
      throw e
    } catch (t: Throwable) {
      Log.w(TAG, "Download error for $url", t)
      humanizeImageError(t)
    } finally {
      conn?.disconnect()
      if (tmp.exists()) tmp.delete()
    }
  }

  private fun moveFileSafely(source: File, target: File) {
    try {
      Files.move(
        source.toPath(),
        target.toPath(),
        StandardCopyOption.REPLACE_EXISTING,
        StandardCopyOption.ATOMIC_MOVE,
      )
    } catch (_: AtomicMoveNotSupportedException) {
      Files.move(
        source.toPath(),
        target.toPath(),
        StandardCopyOption.REPLACE_EXISTING,
      )
    } catch (_: Exception) {
      if (target.exists()) target.delete()
      if (!source.renameTo(target)) {
        source.copyTo(target, overwrite = true)
      }
    }
  }

  private fun trimDiskCache(cacheDir: File, keepFile: File) {
    runCatching {
      val files = cacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
      var totalBytes = files.sumOf { it.length() }
      if (totalBytes <= MAX_DISK_BYTES) return
      val oldestFirst = files.filter { it.absolutePath != keepFile.absolutePath }.sortedBy { it.lastModified() }
      for (file in oldestFirst) {
        if (totalBytes <= MAX_DISK_BYTES * 8 / 10) break
        val len = file.length()
        if (file.delete()) {
          totalBytes -= len
        }
      }
    }
  }

  private fun computeSampleSize(width: Int, height: Int, maxDimPx: Int): Int {
    val maxDim = max(width, height)
    if (maxDim <= maxDimPx || maxDim <= 0) return 1
    var sample = 1
    while ((maxDim / sample) > maxDimPx) {
      sample *= 2
    }
    return sample
  }

  private fun decodeBoundedFromFile(file: File): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { BitmapFactory.decodeFile(file.path, bounds) }
    val origW = bounds.outWidth
    val origH = bounds.outHeight
    val sampleSize = computeSampleSize(origW, origH, MAX_DIM_PX)

    // Tier 1: API 28+ ImageDecoder with scanline subsampling (never allocates full uncompressed PNG).
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val decoded = runCatching {
        val source = ImageDecoder.createSource(file)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
          decoder.allocator = ImageDecoder.ALLOCATOR_HARDWARE
          val decSample = computeSampleSize(info.size.width, info.size.height, MAX_DIM_PX)
          if (decSample > 1) {
            decoder.setTargetSampleSize(decSample)
          }
        }
      }.onFailure { err ->
        Log.w(TAG, "ImageDecoder failed (${file.name}), falling back to BitmapFactory", err)
      }.getOrNull()
      if (decoded != null && decoded.width > 0 && decoded.height > 0) {
        return decoded.asImageBitmap()
      }
    }

    // Tier 2: BitmapFactory ARGB_8888 with power-of-2 inSampleSize.
    val bfArgb = runCatching {
      BitmapFactory.decodeFile(
        file.path,
        BitmapFactory.Options().apply {
          inSampleSize = sampleSize
          inPreferredConfig = Bitmap.Config.ARGB_8888
        },
      )
    }.onFailure { err ->
      Log.w(TAG, "BitmapFactory ARGB_8888 failed (${file.name})", err)
    }.getOrNull()
    if (bfArgb != null && bfArgb.width > 0 && bfArgb.height > 0) {
      return bfArgb.asImageBitmap()
    }

    // Tier 3: Emergency low-memory fallback (RGB_565 at 2x subsampling).
    val bfLowMem = runCatching {
      BitmapFactory.decodeFile(
        file.path,
        BitmapFactory.Options().apply {
          inSampleSize = (sampleSize * 2).coerceAtLeast(2)
          inPreferredConfig = Bitmap.Config.RGB_565
        },
      )
    }.onFailure { err ->
      Log.w(TAG, "BitmapFactory RGB_565 fallback failed (${file.name})", err)
    }.getOrNull()
    return bfLowMem?.takeIf { it.width > 0 && it.height > 0 }?.asImageBitmap()
  }

  private fun humanizeImageError(t: Throwable): String = when (t) {
    is UnknownHostException -> "Нет подключения к сети"
    is SocketTimeoutException -> "Превышено время ожидания загрузки"
    is SSLException -> "Ошибка защищённого соединения (HTTPS)"
    is IOException -> "Ошибка сети при загрузке иллюстрации"
    is OutOfMemoryError -> "Недостаточно памяти для открытия иллюстрации"
    else -> "Не удалось загрузить иллюстрацию"
  }
}
