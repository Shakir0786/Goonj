package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.example.data.PinCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

data class PlaybackState(
    val activeAudioId: String? = null,
    val isPlaying: Boolean = false,
    val progressFraction: Float = 0f,
    val elapsedSec: Int = 0,
    val totalSec: Int = 0,
)

data class RecordingState(
    val isRecording: Boolean = false,
    val isSynthFallback: Boolean = false,
    val elapsedSec: Int = 0,
    val maxSec: Int = 30,
    val filePath: String? = null,
    val liveAmplitudes: List<Float> = emptyList(),
    val errorMessage: String? = null,
)

/**
 * Handles real microphone recording (MediaRecorder -> .m4a),
 * real file playback (MediaPlayer), and synthesized melodic soundscapes (AudioTrack)
 * so every seeded voice pin plays pleasant real audio out of the box.
 */
class GoonjAudioEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private var recordingJob: Job? = null
    private var currentSynthSeed: Int = 0

    private val recordingsDir = File(context.applicationContext.filesDir, "goonj_recordings").apply {
        mkdirs()
    }

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _recordingState = MutableStateFlow(RecordingState())
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    fun togglePlay(
        audioId: String,
        filePath: String?,
        durationSec: Int,
        category: PinCategory,
    ) {
        val current = _playbackState.value
        if (current.activeAudioId == audioId && current.isPlaying) {
            stopPlayback()
            return
        }
        stopPlayback()
        startPlayback(audioId, filePath, durationSec.coerceAtLeast(1), category)
    }

    fun seekTo(audioId: String, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val current = _playbackState.value
        if (current.activeAudioId != audioId) return
        mediaPlayer?.let { mp ->
            val targetMs = (mp.duration * clamped).toInt().coerceIn(0, mp.duration)
            runCatching { mp.seekTo(targetMs) }
        }
        _playbackState.value = current.copy(
            progressFraction = clamped,
            elapsedSec = (current.totalSec * clamped).toInt(),
        )
    }

    private fun startPlayback(
        audioId: String,
        filePath: String?,
        durationSec: Int,
        category: PinCategory,
    ) {
        val hasRealFile = !filePath.isNullOrBlank() && File(filePath).exists()
        if (hasRealFile) {
            playRealFile(audioId, filePath!!, durationSec, category)
        } else {
            playSynthesizedClip(audioId, durationSec, category)
        }
    }

    private fun playRealFile(
        audioId: String,
        filePath: String,
        fallbackDurationSec: Int,
        category: PinCategory,
    ) {
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(filePath)
                prepare()
                start()
            }
            mediaPlayer = mp
            val realDurationSec = (mp.duration / 1000).coerceAtLeast(1).coerceAtLeast(fallbackDurationSec.coerceAtMost(1))
            val totalMs = mp.duration.coerceAtLeast(1000)
            _playbackState.value = PlaybackState(
                activeAudioId = audioId,
                isPlaying = true,
                progressFraction = 0f,
                elapsedSec = 0,
                totalSec = (totalMs / 1000).coerceAtLeast(realDurationSec),
            )
            mp.setOnCompletionListener {
                stopPlayback()
            }
            playbackJob = scope.launch {
                while (isActive && mediaPlayer != null) {
                    val activeMp = mediaPlayer ?: break
                    val playing = runCatching { activeMp.isPlaying }.getOrDefault(false)
                    if (!playing) break
                    val pos = runCatching { activeMp.currentPosition }.getOrDefault(0)
                    _playbackState.value = _playbackState.value.copy(
                        progressFraction = (pos.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f),
                        elapsedSec = (pos / 1000).coerceAtLeast(0),
                    )
                    delay(80L)
                }
            }
        } catch (_: Exception) {
            playSynthesizedClip(audioId, fallbackDurationSec, category)
        }
    }

    private fun playSynthesizedClip(
        audioId: String,
        durationSec: Int,
        category: PinCategory,
    ) {
        val sampleRate = 22050
        val totalMs = durationSec.coerceIn(3, 30) * 1000L
        _playbackState.value = PlaybackState(
            activeAudioId = audioId,
            isPlaying = true,
            progressFraction = 0f,
            elapsedSec = 0,
            totalSec = (totalMs / 1000L).toInt(),
        )
        currentSynthSeed = audioId.hashCode()

        playbackJob = scope.launch(Dispatchers.Default) {
            val startTime = System.currentTimeMillis()
            val chunkSamples = sampleRate / 10 // 100ms chunks
            val bufferSize = maxOf(
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                ),
                chunkSamples * 2,
            )
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                    .apply { play() }
            }.getOrNull()

            audioTrack = track
            val samples = ShortArray(chunkSamples)
            var sampleCursor = 0L
            val ratios = category.chordRatios

            while (isActive) {
                val elapsedMs = System.currentTimeMillis() - startTime
                if (elapsedMs >= totalMs) break

                val fraction = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
                scope.launch {
                    if (_playbackState.value.activeAudioId == audioId) {
                        _playbackState.value = _playbackState.value.copy(
                            progressFraction = fraction,
                            elapsedSec = (elapsedMs / 1000L).toInt(),
                        )
                    }
                }

                if (track != null) {
                    val notesCount = ratios.size
                    for (i in 0 until chunkSamples) {
                        val t = (sampleCursor + i).toDouble() / sampleRate.toDouble()
                        // Gentle warm arpeggiated ambient chime reflecting each pin category
                        val stepIndex = ((t * 2.2) + abs(currentSynthSeed % 5)).toInt() % notesCount
                        val noteLocalT = (t * 2.2) % 1.0
                        val env = kotlin.math.exp(-3.4 * noteLocalT) * (1.0 - kotlin.math.exp(-32.0 * noteLocalT))
                        val f1 = category.baseFreqHz * ratios[stepIndex]
                        val f2 = category.baseFreqHz * ratios[(stepIndex + 1) % notesCount] * 0.5
                        val voice = 0.65 * sin(2.0 * PI * f1 * t) + 0.25 * sin(2.0 * PI * f2 * t)
                        val masterFade = if (fraction < 0.05f) fraction / 0.05f else if (fraction > 0.9f) (1f - fraction) / 0.1f else 1f
                        val value = (voice * env * masterFade * 7000.0).toInt().coerceIn(-32000, 32000)
                        samples[i] = value.toShort()
                    }
                    sampleCursor += chunkSamples
                    runCatching { track.write(samples, 0, samples.size) }
                } else {
                    delay(100L)
                }
            }

            runCatching {
                track?.stop()
                track?.release()
            }
            if (audioTrack === track) audioTrack = null
            scope.launch {
                if (_playbackState.value.activeAudioId == audioId) {
                    _playbackState.value = PlaybackState()
                }
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        _playbackState.value = PlaybackState()
    }

    fun startRecording(maxSec: Int, useSynthFallback: Boolean = false) {
        stopPlayback()
        stopRecordingInternal(clearState = false)

        if (useSynthFallback) {
            startSynthRecording(maxSec)
            return
        }

        val file = File(recordingsDir, "goonj_${System.currentTimeMillis()}.m4a")
        try {
            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96_000)
                setAudioSamplingRate(44_100)
                setOutputFile(file.absolutePath)
                setMaxDuration(maxSec * 1000)
                prepare()
                start()
            }
            mediaRecorder = recorder
            _recordingState.value = RecordingState(
                isRecording = true,
                isSynthFallback = false,
                elapsedSec = 0,
                maxSec = maxSec,
                filePath = file.absolutePath,
                liveAmplitudes = emptyList(),
                errorMessage = null,
            )
            val startTime = System.currentTimeMillis()
            recordingJob = scope.launch {
                while (isActive && mediaRecorder != null) {
                    val elapsedMs = System.currentTimeMillis() - startTime
                    val elapsedSec = (elapsedMs / 1000L).toInt()
                    val rawAmp = runCatching { mediaRecorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = (rawAmp.toFloat() / 22_000f).coerceIn(0.14f, 1.0f)
                    val updatedBars = (_recordingState.value.liveAmplitudes + normalized).takeLast(32)
                    _recordingState.value = _recordingState.value.copy(
                        elapsedSec = elapsedSec.coerceAtMost(maxSec),
                        liveAmplitudes = updatedBars,
                    )
                    if (elapsedSec >= maxSec) {
                        stopRecording()
                        break
                    }
                    delay(120L)
                }
            }
        } catch (e: Exception) {
            runCatching { file.delete() }
            startSynthRecording(maxSec, fallbackNotice = "Mic unavailable — using Studio Synth mode.")
        }
    }

    private fun startSynthRecording(maxSec: Int, fallbackNotice: String? = null) {
        _recordingState.value = RecordingState(
            isRecording = true,
            isSynthFallback = true,
            elapsedSec = 0,
            maxSec = maxSec,
            filePath = null,
            liveAmplitudes = emptyList(),
            errorMessage = fallbackNotice,
        )
        val startTime = System.currentTimeMillis()
        recordingJob = scope.launch {
            var tick = 0
            while (isActive) {
                val elapsedSec = ((System.currentTimeMillis() - startTime) / 1000L).toInt()
                val synthAmp = (0.35f + 0.45f * abs(sin(tick * 0.65)).toFloat() +
                    0.18f * abs(sin(tick * 1.9)).toFloat()).coerceIn(0.18f, 0.98f)
                val updatedBars = (_recordingState.value.liveAmplitudes + synthAmp).takeLast(32)
                _recordingState.value = _recordingState.value.copy(
                    elapsedSec = elapsedSec.coerceAtMost(maxSec),
                    liveAmplitudes = updatedBars,
                )
                tick++
                if (elapsedSec >= maxSec) {
                    stopRecording()
                    break
                }
                delay(120L)
            }
        }
    }

    fun stopRecording() {
        val current = _recordingState.value
        recordingJob?.cancel()
        recordingJob = null
        val recorder = mediaRecorder
        mediaRecorder = null
        if (recorder != null) {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
        val finalDuration = current.elapsedSec.coerceAtLeast(1)
        val validPath = current.filePath?.takeIf { File(it).exists() && File(it).length() > 0L }
        _recordingState.value = current.copy(
            isRecording = false,
            elapsedSec = finalDuration,
            filePath = validPath,
            liveAmplitudes = current.liveAmplitudes.ifEmpty {
                listOf(0.32f, 0.56f, 0.78f, 0.49f, 0.85f, 0.62f, 0.44f, 0.73f, 0.89f, 0.51f, 0.68f, 0.42f)
            },
        )
    }

    fun resetRecording() {
        stopRecordingInternal(clearState = true)
    }

    private fun stopRecordingInternal(clearState: Boolean) {
        recordingJob?.cancel()
        recordingJob = null
        mediaRecorder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        mediaRecorder = null
        if (clearState) {
            _recordingState.value = RecordingState()
        }
    }

    fun release() {
        stopPlayback()
        stopRecordingInternal(clearState = true)
    }
}
