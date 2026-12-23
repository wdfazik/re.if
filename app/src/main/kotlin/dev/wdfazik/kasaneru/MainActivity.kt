package dev.wdfazik.kasaneru

import android.content.ComponentCallbacks2
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.IllustrationCache
import dev.wdfazik.kasaneru.data.NewChaptersWorker
import dev.wdfazik.kasaneru.data.ReaderTheme
import dev.wdfazik.kasaneru.data.SepiaAccent
import dev.wdfazik.kasaneru.ui.KasaneruViewModel
import dev.wdfazik.kasaneru.ui.LocalVolumeKeyController
import dev.wdfazik.kasaneru.ui.VolumeKeyController
import dev.wdfazik.kasaneru.ui.theme.KasaneruTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class MainActivity : ComponentActivity() {
  private val viewModel: KasaneruViewModel by viewModels()
  private val volumeKeyController = VolumeKeyController()
  private val pendingDeepLinkChapterId = MutableStateFlow<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    extractDeepLink(intent)
    enableEdgeToEdge()
    setContent {
      val themeConfig by remember(viewModel) {
        viewModel.prefs.map { Triple(it.theme, it.activeRoute, it.sepiaAccent) }.distinctUntilChanged()
      }.collectAsStateWithLifecycle(initialValue = Triple(ReaderTheme.NIGHT, IfRoute.GREED, SepiaAccent.ROUTE))
      val deepLinkChapterId by pendingDeepLinkChapterId.collectAsStateWithLifecycle()
      CompositionLocalProvider(LocalVolumeKeyController provides volumeKeyController) {
        KasaneruTheme(
          readerTheme = themeConfig.first,
          route = themeConfig.second,
          sepiaAccent = themeConfig.third,
        ) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
          ) {
            MainNavigation(
              viewModel = viewModel,
              pendingDeepLinkChapterId = deepLinkChapterId,
              onConsumeDeepLink = { pendingDeepLinkChapterId.value = null },
            )
          }
        }
      }
    }
  }

  override fun onStart() {
    super.onStart()
    viewModel.onAppForegrounded()
  }

  override fun onStop() {
    super.onStop()
    viewModel.onAppBackgrounded()
  }

  @Suppress("DEPRECATION")
  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
      IllustrationCache.clearMemory()
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractDeepLink(intent)
  }

  private fun extractDeepLink(intent: Intent?) {
    val routeId = intent?.getStringExtra(NewChaptersWorker.EXTRA_ROUTE_ID)
    IfRoute.fromIdOrNull(routeId)?.let { route ->
      viewModel.selectRoute(route)
      intent?.removeExtra(NewChaptersWorker.EXTRA_ROUTE_ID)
    }
    val chapterId = intent?.getStringExtra(NewChaptersWorker.EXTRA_CHAPTER_ID)
    if (!chapterId.isNullOrBlank()) {
      pendingDeepLinkChapterId.value = chapterId
      intent.removeExtra(NewChaptersWorker.EXTRA_CHAPTER_ID)
    }
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
    when (keyCode) {
      KeyEvent.KEYCODE_VOLUME_DOWN -> if (volumeKeyController.dispatch(forward = true)) return true
      KeyEvent.KEYCODE_VOLUME_UP -> if (volumeKeyController.dispatch(forward = false)) return true
    }
    return super.onKeyDown(keyCode, event)
  }

  override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
    if ((keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) &&
      volumeKeyController.isIntercepting()
    ) {
      return true
    }
    return super.onKeyUp(keyCode, event)
  }
}
