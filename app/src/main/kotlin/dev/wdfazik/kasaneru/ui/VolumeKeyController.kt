package dev.wdfazik.kasaneru.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Simple controller allowing ReaderScreen to intercept hardware Volume Up / Volume Down
 * keys for one-handed page scrolling when enabled in preferences.
 */
class VolumeKeyController {
  var onVolumePage: ((forward: Boolean) -> Boolean)? = null

  fun dispatch(forward: Boolean): Boolean = onVolumePage?.invoke(forward) ?: false
  fun isIntercepting(): Boolean = onVolumePage != null
}

val LocalVolumeKeyController = staticCompositionLocalOf { VolumeKeyController() }
