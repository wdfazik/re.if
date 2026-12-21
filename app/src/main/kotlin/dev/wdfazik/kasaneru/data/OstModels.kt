package dev.wdfazik.kasaneru.data

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class OstTrack(
  val id: String,
  val num: String,
  val title: String,
  val subtitle: String = "",
  val file: String,
  val duration: Int = 0,
) {
  /** Asset path relative to `app/src/main/assets/`. */
  val assetPath: String
    get() = "ost/${file.substringAfterLast('/')}"
}

@Immutable
@Serializable
data class OstCue(
  val p: Int,
  val track: String,
  val scene: String = "",
)

@Immutable
@Serializable
data class OstCatalog(
  val homeTrack: String = "",
  val tracks: List<OstTrack> = emptyList(),
  val cues: Map<String, List<OstCue>> = emptyMap(),
)

@Immutable
@Serializable
data class OstPrefs(
  val enabled: Boolean = true,
  val volume: Float = 0.45f,
  val autoSwitch: Boolean = true,
  val crossfadeSec: Float = 2.5f,
  val loopTrack: Boolean = true,
  val pauseInBackground: Boolean = true,
  val notifyOnChange: Boolean = true,
)

@Immutable
data class OstPlaybackState(
  val catalog: OstCatalog = OstCatalog(),
  val currentTrack: OstTrack? = null,
  val currentScene: String = "",
  val isPlaying: Boolean = false,
  val isManualOverride: Boolean = false,
)

@Immutable
data class OstPosition(
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
)
