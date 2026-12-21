package dev.wdfazik.kasaneru.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import dev.wdfazik.kasaneru.data.IfRoute
import dev.wdfazik.kasaneru.data.OstCatalog
import dev.wdfazik.kasaneru.data.OstCue
import dev.wdfazik.kasaneru.data.OstPlaybackState
import dev.wdfazik.kasaneru.data.OstPosition
import dev.wdfazik.kasaneru.data.OstPrefs
import dev.wdfazik.kasaneru.data.OstTrack
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Single-threaded background audio actor for Re:IF Kasaneru OST.
 *
 * All MediaPlayer IPC (`prepare`, `start`, `pause`, `setVolume`, `release`), asset I/O,
 * and crossfade loops execute strictly on `Dispatchers.IO.limitedParallelism(1)` —
 * zero Main-thread blocking and zero Binder-thread races.
 *
 * Playback position ([position]) is polled ONLY while a UI collector (e.g. `OstSettingsSheet`)
 * is actively subscribed (`subscriptionCount > 0`), eliminating idle 2 Hz UI recompositions.
 */
class OstPlayerManager(
  context: Context,
  private val onTrackChangedToast: (String) -> Unit = {},
) {
  private val appContext = context.applicationContext
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
  private val mainHandler = Handler(Looper.getMainLooper())

  @OptIn(ExperimentalCoroutinesApi::class)
  private val playerDispatcher = Dispatchers.IO.limitedParallelism(1)
  private val scope = CoroutineScope(
    SupervisorJob() + playerDispatcher + CoroutineExceptionHandler { _, _ -> },
  )
  private val json = Json { ignoreUnknownKeys = true }

  private val audioAttributes = AudioAttributes.Builder()
    .setUsage(AudioAttributes.USAGE_MEDIA)
    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
    .build()

  private var audioFocusRequest: AudioFocusRequest? = null
  private var duckFactor: Float = 1f
  private var liveVolumeOverride: Float? = null

  private var catalog: OstCatalog = OstCatalog()
  private var trackByIdMap: Map<String, OstTrack> = emptyMap()
  private var prefs: OstPrefs = OstPrefs()
  private var activeRoute: IfRoute = IfRoute.GREED

  private var activePlayer: MediaPlayer? = null
  private var fadingPlayer: MediaPlayer? = null
  private var fadeJob: Job? = null
  private var cueDebounceJob: Job? = null

  private var activeTrackId: String? = null
  private var activeScene: String = ""
  private var desiredTrackId: String? = null
  private var desiredScene: String = ""
  private var currentChapterId: String? = null
  private var currentParagraphIndex: Int = 0
  private var pendingHomeVisible: Boolean = false

  private var userPaused: Boolean = false
  private var manualOverride: Boolean = false
  private var pausedByBackground: Boolean = false
  private var pausedByFocusLoss: Boolean = false
  private var isInBackground: Boolean = false

  private val _state = MutableStateFlow(OstPlaybackState())
  val state: StateFlow<OstPlaybackState> = _state.asStateFlow()

  private val _position = MutableStateFlow(OstPosition())
  val position: StateFlow<OstPosition> = _position.asStateFlow()

  private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { change ->
    scope.launch {
      when (change) {
        AudioManager.AUDIOFOCUS_LOSS,
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
        -> {
          if (isActuallyPlaying()) {
            pausedByFocusLoss = true
            pauseInternal()
          }
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          duckFactor = 0.28f
          applyCurrentVolume()
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          duckFactor = 1f
          if (pausedByFocusLoss && prefs.enabled && !userPaused && !isInBackground && activeRoute == IfRoute.GREED) {
            pausedByFocusLoss = false
            resumeInternal()
          } else {
            applyCurrentVolume()
          }
        }
      }
    }
  }

  init {
    scope.launch {
      catalog = loadCatalog()
      trackByIdMap = catalog.tracks.associateBy { it.id }
      publishState()
      if (pendingHomeVisible && currentChapterId == null) {
        pendingHomeVisible = false
        handleHomeVisible()
      }
    }
    scope.launch {
      _position.subscriptionCount
        .map { it > 0 }
        .distinctUntilChanged()
        .collectLatest { hasSubscribers ->
          if (!hasSubscribers) return@collectLatest
          while (isActive) {
            publishPosition()
            delay(500L)
          }
        }
    }
  }

  private fun loadCatalog(): OstCatalog = runCatching {
    appContext.assets.open("ost/ost.json").bufferedReader(Charsets.UTF_8).use { reader ->
      json.decodeFromString(OstCatalog.serializer(), reader.readText())
    }
  }.getOrDefault(OstCatalog())

  private fun trackById(id: String?): OstTrack? =
    if (id.isNullOrBlank()) null else trackByIdMap[id]

  private fun effectiveVolume(): Float {
    if (!prefs.enabled) return 0f
    val base = liveVolumeOverride ?: prefs.volume
    return (base * duckFactor).coerceIn(0f, 1f)
  }

  private fun isActuallyPlaying(): Boolean =
    runCatching { activePlayer?.isPlaying == true }.getOrDefault(false)

  fun previewVolume(volume: Float) {
    scope.launch {
      liveVolumeOverride = volume.coerceIn(0f, 1f)
      if (fadeJob?.isActive != true) {
        applyCurrentVolume()
      }
    }
  }

  fun applyPrefs(next: OstPrefs) {
    scope.launch {
      val prev = prefs
      prefs = next
      liveVolumeOverride = null

      runCatching { activePlayer?.isLooping = next.loopTrack }
      if (fadeJob?.isActive != true) {
        applyCurrentVolume()
      }

      if (prev.enabled && !next.enabled) {
        stopAll()
      } else if (!prev.enabled && next.enabled && activeRoute == IfRoute.GREED && !isInBackground) {
        userPaused = false
        val target = desiredTrackId ?: activeTrackId ?: catalog.homeTrack
        if (target.isNotBlank()) {
          playTrack(target, scene = desiredScene.ifBlank { activeScene }, immediate = false, fromUser = true)
        }
      }

      if (!prev.autoSwitch && next.autoSwitch && manualOverride) {
        manualOverride = false
        syncCurrentContext(immediate = false)
      }

      publishState()
    }
  }

  fun onRouteChanged(route: IfRoute) {
    scope.launch {
      if (activeRoute == route) return@launch
      activeRoute = route
      cueDebounceJob?.cancel()
      if (route != IfRoute.GREED) {
        stopAll()
      } else if (prefs.enabled && !userPaused && !isInBackground) {
        syncCurrentContext(immediate = false)
      }
      publishState()
    }
  }

  fun onHomeVisible() {
    scope.launch {
      handleHomeVisible()
    }
  }

  private fun handleHomeVisible() {
    currentChapterId = null
    currentParagraphIndex = 0
    cueDebounceJob?.cancel()
    val homeTrack = trackById(catalog.homeTrack)
    if (homeTrack == null) {
      pendingHomeVisible = true
      return
    }
    desiredTrackId = homeTrack.id
    desiredScene = homeTrack.subtitle.ifBlank { "Главная страница" }

    if (activeRoute != IfRoute.GREED || !prefs.autoSwitch || manualOverride) {
      publishState()
      return
    }
    if (activeTrackId != homeTrack.id || (!isActuallyPlaying() && prefs.enabled && !userPaused)) {
      playTrack(homeTrack.id, scene = desiredScene, immediate = activeTrackId == null, notify = false)
    } else if (activeScene != desiredScene) {
      activeScene = desiredScene
      publishState()
    }
  }

  fun onChapterParagraphChanged(chapterId: String, paragraphIndex: Int) {
    scope.launch {
      val chapterChanged = currentChapterId != chapterId
      currentChapterId = chapterId
      currentParagraphIndex = paragraphIndex.coerceAtLeast(0)
      if (chapterChanged) {
        manualOverride = false
      }
      if (activeRoute != IfRoute.GREED) return@launch

      val cue = resolveCue(chapterId, currentParagraphIndex) ?: return@launch
      // Fast early-return: zero IPC, zero coroutine churn, zero recomposition while reading inside the same cue
      if (!chapterChanged && cue.track == desiredTrackId && cue.scene == desiredScene) return@launch

      desiredTrackId = cue.track
      desiredScene = cue.scene

      if (!prefs.autoSwitch || manualOverride) return@launch

      if (!chapterChanged && cue.track == activeTrackId && cue.scene == activeScene && isActuallyPlaying()) {
        return@launch
      }

      cueDebounceJob?.cancel()
      cueDebounceJob = scope.launch {
        if (!chapterChanged) delay(450L)
        if (activeRoute != IfRoute.GREED || !prefs.autoSwitch || manualOverride) return@launch
        val settledCue = resolveCue(chapterId, currentParagraphIndex) ?: return@launch
        if (settledCue.track != activeTrackId) {
          playTrack(
            trackId = settledCue.track,
            scene = settledCue.scene,
            immediate = activeTrackId == null,
            notify = !chapterChanged && isActuallyPlaying(),
          )
        } else {
          if (!isActuallyPlaying() && prefs.enabled && !userPaused && !isInBackground) {
            playTrack(settledCue.track, scene = settledCue.scene, immediate = true, notify = false)
          } else if (settledCue.scene.isNotBlank() && settledCue.scene != activeScene) {
            activeScene = settledCue.scene
            publishState()
          }
        }
      }
    }
  }

  private fun resolveCue(chapterId: String, paragraphIndex: Int): OstCue? {
    val cues = catalog.cues[chapterId].orEmpty()
    if (cues.isEmpty()) return null
    var active = cues.first()
    for (cue in cues) {
      if (cue.p <= paragraphIndex) {
        active = cue
      } else {
        break
      }
    }
    return active
  }

  private fun syncCurrentContext(immediate: Boolean) {
    val chId = currentChapterId
    if (chId != null) {
      val cue = resolveCue(chId, currentParagraphIndex)
      if (cue != null) {
        desiredTrackId = cue.track
        desiredScene = cue.scene
        playTrack(cue.track, scene = cue.scene, immediate = immediate, notify = false)
        return
      }
    }
    val home = trackById(catalog.homeTrack) ?: return
    desiredTrackId = home.id
    desiredScene = home.subtitle
    playTrack(home.id, scene = desiredScene, immediate = immediate, notify = false)
  }

  fun togglePlayPause() {
    scope.launch {
      if (activeRoute != IfRoute.GREED) return@launch
      if (!prefs.enabled) return@launch
      if (isActuallyPlaying()) {
        userPaused = true
        pauseInternal()
      } else {
        userPaused = false
        val target = desiredTrackId ?: activeTrackId ?: catalog.homeTrack
        if (activePlayer != null && activeTrackId == target) {
          resumeInternal()
        } else if (target.isNotBlank()) {
          playTrack(target, scene = desiredScene.ifBlank { activeScene }, immediate = true, fromUser = true)
        }
      }
    }
  }

  fun selectTrack(trackId: String) {
    scope.launch {
      val track = trackById(trackId) ?: return@launch
      manualOverride = true
      userPaused = false
      playTrack(track.id, scene = track.subtitle, immediate = false, fromUser = true)
    }
  }

  fun stepTrack(delta: Int) {
    scope.launch {
      stepTrackInternal(delta)
    }
  }

  private fun stepTrackInternal(delta: Int) {
    val list = catalog.tracks
    if (list.isEmpty()) return
    val idx = list.indexOfFirst { it.id == (activeTrackId ?: desiredTrackId) }
    val nextIdx = if (idx < 0) 0 else ((idx + delta) % list.size + list.size) % list.size
    val next = list[nextIdx]
    manualOverride = true
    userPaused = false
    playTrack(next.id, scene = next.subtitle, immediate = false, fromUser = true)
  }

  fun seekTo(positionMs: Long) {
    scope.launch {
      val player = activePlayer ?: return@launch
      val dur = runCatching { player.duration.toLong() }.getOrDefault(0L)
      if (dur <= 0L) return@launch
      val clamped = positionMs.coerceIn(0L, dur)
      runCatching { player.seekTo(clamped.toInt()) }
      publishPosition()
    }
  }

  fun returnToAutoSwitch() {
    scope.launch {
      manualOverride = false
      if (activeRoute == IfRoute.GREED && prefs.enabled) {
        syncCurrentContext(immediate = false)
      } else {
        publishState()
      }
    }
  }

  fun onAppBackgrounded() {
    scope.launch {
      isInBackground = true
      if (!prefs.pauseInBackground) return@launch
      if (isActuallyPlaying()) {
        pausedByBackground = true
        pauseInternal()
      }
    }
  }

  fun onAppForegrounded() {
    scope.launch {
      isInBackground = false
      if (pausedByBackground) {
        pausedByBackground = false
        if (prefs.enabled && !userPaused && activeRoute == IfRoute.GREED) {
          resumeInternal()
        }
      }
    }
  }

  private fun requestAudioFocus(): Boolean = runCatching {
    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
      .setAudioAttributes(audioAttributes)
      .setAcceptsDelayedFocusGain(false)
      .setOnAudioFocusChangeListener(focusChangeListener, mainHandler)
      .build()
    audioFocusRequest = req
    audioManager.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
  }.getOrDefault(false)

  private fun abandonAudioFocus() {
    audioFocusRequest?.let { req ->
      runCatching { audioManager.abandonAudioFocusRequest(req) }
    }
    audioFocusRequest = null
  }

  private fun createPlayerForTrack(track: OstTrack): MediaPlayer? = runCatching {
    val player = MediaPlayer()
    player.setAudioAttributes(audioAttributes)
    appContext.assets.openFd(track.assetPath).use { afd ->
      player.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
    }
    player.isLooping = prefs.loopTrack
    player.setOnCompletionListener { completed ->
      scope.launch {
        if (completed === activePlayer && !prefs.loopTrack && prefs.enabled) {
          stepTrackInternal(1)
        }
      }
    }
    player.prepare()
    player
  }.getOrNull()

  private fun playTrack(
    trackId: String,
    scene: String = "",
    immediate: Boolean = false,
    notify: Boolean = false,
    fromUser: Boolean = false,
  ) {
    val track = trackById(trackId) ?: return
    val resolvedScene = scene.ifBlank { track.subtitle }

    if (!prefs.enabled || activeRoute != IfRoute.GREED || isInBackground) {
      activeTrackId = track.id
      activeScene = resolvedScene
      publishState()
      return
    }
    if (userPaused && !fromUser) {
      activeTrackId = track.id
      activeScene = resolvedScene
      publishState()
      return
    }
    if (fromUser) userPaused = false

    val sameTrack = activeTrackId == track.id && activePlayer != null
    if (sameTrack) {
      activeScene = resolvedScene
      if (!isActuallyPlaying()) {
        resumeInternal()
      } else {
        publishState()
      }
      return
    }

    if (!requestAudioFocus()) {
      activeTrackId = track.id
      activeScene = resolvedScene
      publishState()
      return
    }

    val newPlayer = createPlayerForTrack(track) ?: return
    val wasPlaying = isActuallyPlaying()
    cancelFade()

    val oldPlayer = activePlayer

    activePlayer = newPlayer
    activeTrackId = track.id
    activeScene = resolvedScene

    if (wasPlaying && oldPlayer != null && prefs.crossfadeSec > 0f && !immediate) {
      fadingPlayer = oldPlayer
      newPlayer.setVolume(0f, 0f)
      runCatching { newPlayer.start() }

      val durationMs = (prefs.crossfadeSec * 1000f).toLong().coerceAtLeast(100L)
      val startMs = System.currentTimeMillis()
      fadeJob = scope.launch {
        while (isActive) {
          val elapsed = System.currentTimeMillis() - startMs
          val t = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
          val vol = effectiveVolume()
          val easeIn = (sin(t * PI * 0.5) * vol).toFloat().coerceIn(0f, 1f)
          val easeOut = (cos(t * PI * 0.5) * vol).toFloat().coerceIn(0f, 1f)
          runCatching { newPlayer.setVolume(easeIn, easeIn) }
          runCatching { oldPlayer.setVolume(easeOut, easeOut) }
          if (t >= 1f) break
          delay(40L)
        }
        releasePlayer(oldPlayer)
        if (fadingPlayer === oldPlayer) fadingPlayer = null
        val finalVol = effectiveVolume()
        runCatching { newPlayer.setVolume(finalVol, finalVol) }
      }
    } else {
      releasePlayer(oldPlayer)
      val vol = effectiveVolume()
      runCatching {
        newPlayer.setVolume(vol, vol)
        newPlayer.start()
      }
    }

    publishState()
    publishPosition()

    if (notify && prefs.notifyOnChange) {
      onTrackChangedToast("♪ ${track.num} · ${track.title}")
    }
  }

  private fun pauseInternal() {
    cancelFade()
    runCatching { activePlayer?.pause() }
    publishState()
    publishPosition()
  }

  private fun resumeInternal() {
    val player = activePlayer ?: return
    if (!requestAudioFocus()) return
    val vol = effectiveVolume()
    runCatching {
      player.setVolume(vol, vol)
      player.start()
    }
    publishState()
    publishPosition()
  }

  private fun stopAll() {
    cancelFade()
    releasePlayer(activePlayer)
    activePlayer = null
    abandonAudioFocus()
    publishState()
    publishPosition()
  }

  private fun cancelFade() {
    fadeJob?.cancel()
    fadeJob = null
    releasePlayer(fadingPlayer)
    fadingPlayer = null
  }

  private fun applyCurrentVolume() {
    val vol = effectiveVolume()
    runCatching { activePlayer?.setVolume(vol, vol) }
  }

  private fun releasePlayer(player: MediaPlayer?) {
    if (player == null) return
    runCatching {
      if (player.isPlaying) player.stop()
      player.reset()
      player.release()
    }
  }

  private fun publishState() {
    val track = trackById(activeTrackId) ?: trackById(desiredTrackId) ?: trackById(catalog.homeTrack)
    val playing = isActuallyPlaying() && prefs.enabled
    _state.update {
      it.copy(
        catalog = catalog,
        currentTrack = track,
        currentScene = activeScene.ifBlank { track?.subtitle.orEmpty() },
        isPlaying = playing,
        isManualOverride = manualOverride,
      )
    }
  }

  private fun publishPosition() {
    val track = trackById(activeTrackId) ?: trackById(desiredTrackId) ?: trackById(catalog.homeTrack)
    val player = activePlayer
    val pos = if (player != null) runCatching { player.currentPosition.toLong() }.getOrDefault(0L) else 0L
    val dur = if (player != null) {
      runCatching { player.duration.toLong() }.getOrDefault(0L).takeIf { it > 0L }
        ?: ((track?.duration ?: 0) * 1000L)
    } else {
      (track?.duration ?: 0) * 1000L
    }
    _position.value = OstPosition(
      positionMs = pos.coerceAtLeast(0L),
      durationMs = dur.coerceAtLeast(0L),
    )
  }

  fun release() {
    scope.launch(NonCancellable) {
      cueDebounceJob?.cancel()
      stopAll()
      scope.cancel()
    }
  }
}
