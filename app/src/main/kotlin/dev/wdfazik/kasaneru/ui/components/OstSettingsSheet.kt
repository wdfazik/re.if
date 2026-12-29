package dev.wdfazik.kasaneru.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.wdfazik.kasaneru.data.OstPlaybackState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.wdfazik.kasaneru.data.OstPosition
import dev.wdfazik.kasaneru.data.OstPrefs
import dev.wdfazik.kasaneru.data.OstTrack
import dev.wdfazik.kasaneru.ui.theme.KasaneruEmphasizedTypography
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

private val CROSSFADE_OPTIONS = listOf(0f, 1.5f, 2.5f, 4.5f)

private fun formatDurationMs(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val min = totalSec / 60L
  val sec = totalSec % 60L
  return "$min:${sec.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OstSettingsSheet(
  ostPrefs: OstPrefs,
  ostState: OstPlaybackState,
  ostPositionFlow: StateFlow<OstPosition>,
  onUpdatePrefs: ((OstPrefs) -> OstPrefs) -> Unit,
  onPreviewVolume: (Float) -> Unit,
  onResetPrefs: () -> Unit,
  onTogglePlayPause: () -> Unit,
  onStepTrack: (Int) -> Unit,
  onSelectTrack: (String) -> Unit,
  onSeekTo: (Long) -> Unit,
  onReturnToAuto: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberBottomSheetState(
    SheetValue.Hidden,
    setOf(SheetValue.Hidden, SheetValue.Expanded),
  )
  val scrollState = rememberScrollState()
  var tracklistExpanded by rememberSaveable { mutableStateOf(false) }
  var volumeDraft by remember(ostPrefs.volume) { mutableFloatStateOf(ostPrefs.volume) }

  val currentTrack = ostState.currentTrack
  val modeLabel = when {
    !ostPrefs.enabled -> "Выкл"
    ostState.isManualOverride -> "Вручную"
    ostPrefs.autoSwitch -> "Авто по сюжету"
    else -> "Ручной режим"
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(scrollState)
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "Саундтрек · OST",
            style = KasaneruEmphasizedTypography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
          )
          Surface(
            shape = CircleShape,
            color = if (ostPrefs.enabled && ostPrefs.autoSwitch && !ostState.isManualOverride) {
              MaterialTheme.colorScheme.primaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHigh
            },
          ) {
            Text(
              text = modeLabel,
              style = MaterialTheme.typography.labelSmall,
              color = if (ostPrefs.enabled && ostPrefs.autoSwitch && !ostState.isManualOverride) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant
              },
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        IconButton(onClick = onDismiss) {
          Icon(KasaneruIcons.Close, contentDescription = "Закрыть")
        }
      }

      // Now Playing Card
      val isLightTheme = MaterialTheme.colorScheme.surface.luminance() >= 0.5f
      val cardContainerColor = if (isLightTheme) {
        MaterialTheme.colorScheme.surfaceContainerLowest
      } else {
        MaterialTheme.colorScheme.surfaceContainer
      }
      Surface(
        shape = MaterialTheme.shapes.large,
        color = cardContainerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = if (ostState.isPlaying) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
              },
              modifier = Modifier.size(40.dp),
            ) {
              Icon(
                imageVector = if (ostPrefs.enabled) KasaneruIcons.MusicNote else KasaneruIcons.MusicOff,
                contentDescription = null,
                tint = if (ostState.isPlaying) {
                  MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.padding(9.dp),
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = currentTrack?.let { "${it.num} — ${it.title}" } ?: "Трек не выбран",
                style = KasaneruEmphasizedTypography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (!ostPrefs.enabled) {
                  "Саундтрек выключен"
                } else {
                  ostState.currentScene.ifBlank { currentTrack?.subtitle ?: "Kasaneru · Greed IF" }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          // Isolated seek bar: 500ms position ticks ONLY recompose this tiny section, never the whole sheet
          OstSeekSection(
            ostPositionFlow = ostPositionFlow,
            enabled = ostPrefs.enabled && currentTrack != null,
            onSeekTo = onSeekTo,
          )

          // Transport controls
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            IconButton(onClick = { onStepTrack(-1) }) {
              Icon(KasaneruIcons.SkipPrevious, contentDescription = "Предыдущий трек")
            }
            Spacer(Modifier.width(12.dp))
            FilledIconButton(
              onClick = onTogglePlayPause,
              modifier = Modifier.size(48.dp),
              colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
            ) {
              Icon(
                imageVector = if (ostState.isPlaying) KasaneruIcons.Pause else KasaneruIcons.PlayArrow,
                contentDescription = if (ostState.isPlaying) "Пауза" else "Воспроизвести",
              )
            }
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = { onStepTrack(1) }) {
              Icon(KasaneruIcons.SkipNext, contentDescription = "Следующий трек")
            }
          }

          if (ostState.isManualOverride && ostPrefs.enabled) {
            FilledTonalButton(
              onClick = onReturnToAuto,
              shapes = ButtonDefaults.shapes(),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Вернуть автосмену по сюжету")
            }
          }
        }
      }

      // Master enable toggle
      OstToggleRow(
        title = "Включить саундтрек",
        subtitle = "Музыкальное сопровождение во время чтения Kasaneru",
        checked = ostPrefs.enabled,
        onCheckedChange = { enabled -> onUpdatePrefs { it.copy(enabled = enabled) } },
      )

      // Volume slider
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = if (volumeDraft > 0.01f && ostPrefs.enabled) KasaneruIcons.VolumeUp else KasaneruIcons.VolumeOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "Громкость",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "${(volumeDraft * 100f).roundToInt()}%",
            style = KasaneruEmphasizedTypography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        Slider(
          value = volumeDraft,
          onValueChange = { v ->
            volumeDraft = v
            onPreviewVolume(v)
          },
          onValueChangeFinished = {
            onUpdatePrefs { it.copy(volume = volumeDraft) }
          },
          valueRange = 0f..1f,
          enabled = ostPrefs.enabled,
          colors = SliderDefaults.colors(
            inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
          ),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      // Crossfade selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Плавный переход (кроссфейд)",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        val closestCrossfade = CROSSFADE_OPTIONS.minByOrNull { kotlin.math.abs(it - ostPrefs.crossfadeSec) } ?: 2.5f
        ConnectedButtonGroup(
          items = CROSSFADE_OPTIONS,
          selectedItem = closestCrossfade,
          labelFor = { sec -> if (sec <= 0f) "Выкл" else "${sec.toString().removeSuffix(".0")} с" },
          onSelect = { sec -> onUpdatePrefs { it.copy(crossfadeSec = sec) } },
          showSelectedCheckmark = false,
        )
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OstToggleRow(
        title = "Автосмена по сюжету",
        subtitle = "Подбирает нужный трек для каждой главы и сцены",
        checked = ostPrefs.autoSwitch,
        onCheckedChange = { v -> onUpdatePrefs { it.copy(autoSwitch = v) } },
      )

      OstToggleRow(
        title = "Повтор трека сцены",
        subtitle = "Зацикливает текущий трек, пока вы читаете сцену",
        checked = ostPrefs.loopTrack,
        onCheckedChange = { v -> onUpdatePrefs { it.copy(loopTrack = v) } },
      )

      OstToggleRow(
        title = "Пауза в фоне",
        subtitle = "Приостанавливает музыку при сворачивании приложения",
        checked = ostPrefs.pauseInBackground,
        onCheckedChange = { v -> onUpdatePrefs { it.copy(pauseInBackground = v) } },
      )

      OstToggleRow(
        title = "Уведомлять о смене трека",
        subtitle = "Короткая подсказка при переходе к новой теме",
        checked = ostPrefs.notifyOnChange,
        onCheckedChange = { v -> onUpdatePrefs { it.copy(notifyOnChange = v) } },
      )

      // Expandable Tracklist
      val tracks = ostState.catalog.tracks
      Surface(
        shape = MaterialTheme.shapes.large,
        color = cardContainerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { tracklistExpanded = !tracklistExpanded }
              .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Все треки саундтрека",
                style = KasaneruEmphasizedTypography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
              ) {
                Text(
                  text = tracks.size.toString(),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            Icon(
              imageVector = if (tracklistExpanded) KasaneruIcons.KeyboardArrowUp else KasaneruIcons.KeyboardArrowDown,
              contentDescription = if (tracklistExpanded) "Свернуть список треков" else "Показать список треков",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          val reducedMotion = dev.wdfazik.kasaneru.ui.theme.LocalReducedMotion.current
          AnimatedVisibility(
            visible = tracklistExpanded,
            enter = expandVertically(
              animationSpec = dev.wdfazik.kasaneru.ui.theme.KasaneruMotion.defaultSpatial(reducedMotion),
            ) + fadeIn(
              animationSpec = dev.wdfazik.kasaneru.ui.theme.KasaneruMotion.defaultEffects(reducedMotion),
            ),
            exit = shrinkVertically(
              animationSpec = dev.wdfazik.kasaneru.ui.theme.KasaneruMotion.fastSpatial(reducedMotion),
            ) + fadeOut(
              animationSpec = dev.wdfazik.kasaneru.ui.theme.KasaneruMotion.fastEffects(reducedMotion),
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .padding(bottom = 8.dp),
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              Spacer(Modifier.height(4.dp))
              tracks.forEach { track ->
                OstTrackRow(
                  track = track,
                  isActive = track.id == currentTrack?.id,
                  isPlaying = track.id == currentTrack?.id && ostState.isPlaying,
                  onClick = { onSelectTrack(track.id) },
                )
              }
            }
          }
        }
      }

      // Footer buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = onResetPrefs,
          shapes = ButtonDefaults.shapes(),
        ) {
          Text("Сбросить")
        }
        Spacer(Modifier.width(10.dp))
        Button(
          onClick = onDismiss,
          shapes = ButtonDefaults.shapes(),
        ) {
          Text("Готово")
        }
      }
    }
  }
}

@Composable
private fun OstToggleRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .toggleable(
        value = checked,
        role = Role.Switch,
        onValueChange = onCheckedChange,
      )
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = null,
    )
  }
}

@Composable
private fun OstTrackRow(
  track: OstTrack,
  isActive: Boolean,
  isPlaying: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = if (isActive) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
      Color.Transparent
    },
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.medium)
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = if (isPlaying) "♪" else track.num,
        style = KasaneruEmphasizedTypography.labelMedium,
        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = track.title,
          style = MaterialTheme.typography.bodyMedium,
          color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (track.subtitle.isNotBlank()) {
          Text(
            text = track.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Text(
        text = formatDurationMs(track.duration * 1000L),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun OstSeekSection(
  ostPositionFlow: StateFlow<OstPosition>,
  enabled: Boolean,
  onSeekTo: (Long) -> Unit,
) {
  val pos by ostPositionFlow.collectAsStateWithLifecycle()
  val durationMs = pos.durationMs.coerceAtLeast(1L)
  var dragging by remember { mutableStateOf(false) }
  var dragFraction by remember { mutableFloatStateOf(0f) }
  val displayFraction = if (dragging) {
    dragFraction
  } else {
    (pos.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
  }
  val displayPosMs = if (dragging) (dragFraction * durationMs).toLong() else pos.positionMs

  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Slider(
      value = displayFraction,
      onValueChange = { frac ->
        dragging = true
        dragFraction = frac
      },
      onValueChangeFinished = {
        dragging = false
        onSeekTo((dragFraction * durationMs).toLong())
      },
      enabled = enabled,
      colors = SliderDefaults.colors(
        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
      ),
      modifier = Modifier.fillMaxWidth(),
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = formatDurationMs(displayPosMs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = formatDurationMs(pos.durationMs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
