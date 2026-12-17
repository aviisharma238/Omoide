package com.omoide.app.core.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class AudioPlaybackState(
  val activeId: String? = null,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
) {
  val progress: Float
    get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
}

class OmoidePlayerController(
  context: Context,
  private val scope: CoroutineScope,
) {
  private val appContext = context.applicationContext
  private var exoPlayer: ExoPlayer? = null
  private var tickerJob: Job? = null
  private var isSimulatedDemo = false

  private val _state = MutableStateFlow(AudioPlaybackState())
  val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

  private fun ensurePlayer(): ExoPlayer {
    return exoPlayer ?: ExoPlayer.Builder(appContext).build().apply {
      addListener(object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
          if (playbackState == Player.STATE_ENDED && !isSimulatedDemo) {
            _state.value = _state.value.copy(isPlaying = false, positionMs = 0L)
          }
        }
      })
      exoPlayer = this
    }
  }

  fun togglePlay(id: String, source: String, durationHintMs: Long) {
    val cur = _state.value
    if (cur.activeId == id) {
      if (cur.isPlaying) {
        pause()
      } else {
        resume()
      }
      return
    }

    stop()
    if (source.startsWith("demo://")) {
      isSimulatedDemo = true
      _state.value = AudioPlaybackState(
        activeId = id,
        isPlaying = true,
        positionMs = 0L,
        durationMs = durationHintMs.coerceAtLeast(10_000L),
      )
      startProgressLoop()
      return
    }

    isSimulatedDemo = false
    val uri = if (source.startsWith("/")) Uri.fromFile(File(source)) else Uri.parse(source)
    val player = ensurePlayer()
    player.setMediaItem(MediaItem.fromUri(uri))
    player.prepare()
    player.play()
    _state.value = AudioPlaybackState(
      activeId = id,
      isPlaying = true,
      positionMs = 0L,
      durationMs = durationHintMs.coerceAtLeast(1_000L),
    )
    startProgressLoop()
  }

  fun seekToFraction(id: String, fraction: Float) {
    val cur = _state.value
    if (cur.activeId != id) return
    val targetMs = (cur.durationMs * fraction.coerceIn(0f, 1f)).toLong()
    if (!isSimulatedDemo) {
      exoPlayer?.seekTo(targetMs)
    }
    _state.value = cur.copy(positionMs = targetMs)
  }

  private fun pause() {
    if (!isSimulatedDemo) {
      exoPlayer?.pause()
    }
    _state.value = _state.value.copy(isPlaying = false)
    tickerJob?.cancel()
    tickerJob = null
  }

  private fun resume() {
    if (!isSimulatedDemo) {
      exoPlayer?.play()
    }
    _state.value = _state.value.copy(isPlaying = true)
    startProgressLoop()
  }

  fun stop() {
    tickerJob?.cancel()
    tickerJob = null
    exoPlayer?.stop()
    isSimulatedDemo = false
    _state.value = AudioPlaybackState()
  }

  fun release() {
    stop()
    exoPlayer?.release()
    exoPlayer = null
  }

  private fun startProgressLoop() {
    tickerJob?.cancel()
    tickerJob = scope.launch(Dispatchers.Main) {
      while (isActive && _state.value.isPlaying) {
        val cur = _state.value
        if (isSimulatedDemo) {
          val next = cur.positionMs + 150L
          if (next >= cur.durationMs) {
            _state.value = cur.copy(isPlaying = false, positionMs = 0L)
            break
          } else {
            _state.value = cur.copy(positionMs = next)
          }
        } else {
          val p = exoPlayer ?: break
          val dur = p.duration.takeIf { it > 0L } ?: cur.durationMs
          _state.value = cur.copy(
            positionMs = p.currentPosition.coerceAtLeast(0L),
            durationMs = dur,
            isPlaying = p.isPlaying,
          )
        }
        delay(150L)
      }
    }
  }
}

fun formatDurationMinLabel(durationMs: Long): String {
  val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
  val mins = totalSeconds / 60L
  val secs = totalSeconds % 60L
  return "%d:%02d MIN".format(mins, secs)
}
