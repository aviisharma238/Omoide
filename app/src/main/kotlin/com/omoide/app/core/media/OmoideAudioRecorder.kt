package com.omoide.app.core.media

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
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
import java.util.UUID
import kotlin.math.max

data class RecordingState(
  val isRecording: Boolean = false,
  val elapsedMs: Long = 0L,
  val liveAmplitudes: List<Float> = emptyList(),
)

class OmoideAudioRecorder(private val context: Context) {

  private var recorder: MediaRecorder? = null
  private var outputFile: File? = null
  private var startedAtMs: Long = 0L
  private var tickerJob: Job? = null
  private val rawSamples = mutableListOf<Float>()

  private val _state = MutableStateFlow(RecordingState())
  val state: StateFlow<RecordingState> = _state.asStateFlow()

  fun start(scope: CoroutineScope): Boolean {
    stopSilently()
    val dir = File(context.filesDir, "audio_memos").apply { mkdirs() }
    val file = File(dir, "memo_${UUID.randomUUID()}.m4a")
    val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      MediaRecorder(context)
    } else {
      @Suppress("DEPRECATION")
      MediaRecorder()
    }

    return runCatching {
      rec.setAudioSource(MediaRecorder.AudioSource.MIC)
      rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
      rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
      rec.setAudioEncodingBitRate(96_000)
      rec.setAudioSamplingRate(44_100)
      rec.setOutputFile(file.absolutePath)
      rec.prepare()
      rec.start()

      recorder = rec
      outputFile = file
      startedAtMs = System.currentTimeMillis()
      rawSamples.clear()
      _state.value = RecordingState(isRecording = true, elapsedMs = 0L, liveAmplitudes = emptyList())

      tickerJob = scope.launch(Dispatchers.Default) {
        while (isActive) {
          val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
          val normalized = (amp / 18_000f).coerceIn(0.14f, 1f)
          synchronized(rawSamples) { rawSamples.add(normalized) }
          val elapsed = System.currentTimeMillis() - startedAtMs
          val preview = synchronized(rawSamples) { rawSamples.takeLast(28) }
          _state.value = RecordingState(
            isRecording = true,
            elapsedMs = elapsed,
            liveAmplitudes = preview,
          )
          delay(75L)
        }
      }
      true
    }.getOrElse {
      runCatching { rec.release() }
      runCatching { file.delete() }
      recorder = null
      outputFile = null
      _state.value = RecordingState()
      false
    }
  }

  fun stopAndFinish(): RecordedMemoResult? {
    tickerJob?.cancel()
    tickerJob = null
    val rec = recorder ?: return null
    val file = outputFile ?: return null
    val elapsed = max(1000L, System.currentTimeMillis() - startedAtMs)

    runCatching { rec.stop() }
    runCatching { rec.release() }
    recorder = null
    outputFile = null

    val samples = synchronized(rawSamples) { rawSamples.toList() }
    _state.value = RecordingState()

    if (!file.exists() || file.length() == 0L) return null
    return RecordedMemoResult(
      filePath = file.absolutePath,
      durationMs = elapsed,
      amplitudes = downsampleAmplitudes(samples, targetBars = 28),
    )
  }

  fun cancel() {
    val file = outputFile
    stopSilently()
    runCatching { file?.delete() }
  }

  private fun stopSilently() {
    tickerJob?.cancel()
    tickerJob = null
    recorder?.let {
      runCatching { it.stop() }
      runCatching { it.release() }
    }
    recorder = null
    outputFile = null
    _state.value = RecordingState()
  }
}

data class RecordedMemoResult(
  val filePath: String,
  val durationMs: Long,
  val amplitudes: List<Float>,
)

fun downsampleAmplitudes(samples: List<Float>, targetBars: Int = 28): List<Float> {
  if (samples.isEmpty()) return List(targetBars) { 0.25f }
  if (samples.size <= targetBars) return samples
  val step = samples.size.toFloat() / targetBars
  return List(targetBars) { i ->
    val from = (i * step).toInt().coerceIn(0, samples.lastIndex)
    val to = (((i + 1) * step).toInt()).coerceIn(from + 1, samples.size)
    samples.subList(from, to).average().toFloat().coerceIn(0.15f, 1f)
  }
}
