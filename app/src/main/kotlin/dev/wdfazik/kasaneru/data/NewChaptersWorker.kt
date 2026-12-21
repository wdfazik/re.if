package dev.wdfazik.kasaneru.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dev.wdfazik.kasaneru.MainActivity
import dev.wdfazik.kasaneru.R
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

class NewChaptersWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val prefsStore = PrefsStore(applicationContext)
    val prefs = prefsStore.prefs.first()
    if (!prefs.notifyNewChapters) return Result.success()

    val repository = KasaneruRepository(applicationContext)
    var anySuccess = false

    for (route in IfRoute.entries) {
      val baseUrl = prefs.baseUrlFor(route)
      val knownBefore = prefsStore.getKnownChapterIds(baseUrl)
      try {
        val result = repository.fetchCatalogFromNetwork(baseUrl)
        if (result.fromCache) continue
        anySuccess = true
        val catalog = result.catalog
        val currentIds = catalog.chapters.map { it.id }.toSet()
        if (knownBefore.isNotEmpty()) {
          val newChapters = catalog.chapters.filter { it.id !in knownBefore }
          if (newChapters.isNotEmpty()) {
            postNewChapterNotification(route, newChapters)
          }
        }
        prefsStore.recordKnownChapters(baseUrl, currentIds)
      } catch (e: CancellationException) {
        throw e
      } catch (_: Exception) {
        // Continue checking the other IF route even if one fails.
      }
    }

    return when {
      anySuccess -> Result.success()
      runAttemptCount >= 3 -> Result.failure()
      else -> Result.retry()
    }
  }

  private fun postNewChapterNotification(route: IfRoute, newChapters: List<ChapterMeta>) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        applicationContext,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val channelId = CHANNEL_ID
    val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val channel = NotificationChannel(
      channelId,
      "Новые главы Re:IF",
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = "Уведомления о выходе новых глав Kasaneru и Ayamatsu"
    }
    manager.createNotificationChannel(channel)

    val intent = Intent(applicationContext, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_ROUTE_ID, route.id)
      if (newChapters.size == 1) {
        putExtra(EXTRA_CHAPTER_ID, newChapters.first().id)
      }
    }
    val pendingIntent = PendingIntent.getActivity(
      applicationContext,
      route.ordinal + 1,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val title = if (newChapters.size == 1) {
      "Новая глава ${route.displayName} (${route.sinNameRu})"
    } else {
      "Новые главы ${route.displayName} (${newChapters.size})"
    }
    val body = if (newChapters.size == 1) {
      val ch = newChapters.first()
      listOfNotNull(ch.label.takeIf { it.isNotBlank() }, "«${ch.title}»").joinToString(" · ")
    } else {
      newChapters.joinToString(", ") { "«${it.title}»" }
    }

    val notification = NotificationCompat.Builder(applicationContext, channelId)
      .setSmallIcon(R.drawable.ic_stat_kasaneru)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID_BASE + route.ordinal, notification)
  }

  companion object {
    const val EXTRA_CHAPTER_ID = "extra_chapter_id"
    const val EXTRA_ROUTE_ID = "extra_route_id"
    private const val WORK_NAME = "kasaneru_new_chapters_check"
    private const val CHANNEL_ID = "kasaneru_chapters"
    private const val NOTIFICATION_ID_BASE = 1001

    fun syncSchedule(context: Context, enabled: Boolean) {
      val wm = WorkManager.getInstance(context)
      if (!enabled) {
        wm.cancelUniqueWork(WORK_NAME)
        return
      }
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
      val request = PeriodicWorkRequestBuilder<NewChaptersWorker>(12, TimeUnit.HOURS)
        .setConstraints(constraints)
        .setInitialDelay(12, TimeUnit.HOURS)
        .build()
      wm.enqueueUniquePeriodicWork(
        WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }
  }
}
