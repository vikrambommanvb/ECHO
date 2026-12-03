package com.echo.app.features.capture

import android.content.Context
import android.media.MediaPlayer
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

data class RecordingState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    val amplitudes: List<Float> = emptyList(),
    val outputPath: String? = null,
    val error: String? = null,
)

data class PlaybackState(
    val activePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

/**
 * Records local .m4a (AAC) voice notes in app-private storage (no transcription)
 * and provides playback with progress/scrubber state.
 */
class VoiceAudioManager(private val context: Context) {
    private val scope = CoroutineScope(Dispatchers.Main.immediate)

    private val _recordingState = MutableStateFlow(RecordingState())
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var recordJob: Job? = null
    private var recordingStartMs: Long = 0L
    private var currentFile: File? = null

    private var player: MediaPlayer? = null
    private var playJob: Job? = null

    fun startRecording(): Boolean {
        stopPlayback()
        discardRecording()

        val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
        val file = File(dir, "echo_${UUID.randomUUID()}.m4a")
        currentFile = file

        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            recordingStartMs = System.currentTimeMillis()
            _recordingState.value = RecordingState(
                isRecording = true,
                elapsedMs = 0L,
                amplitudes = emptyList(),
                outputPath = file.absolutePath,
                error = null,
            )

            recordJob?.cancel()
            recordJob = scope.launch {
                while (isActive && _recordingState.value.isRecording) {
                    val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                    val normalized = (amp / 32767f).coerceIn(0.05f, 1f)
                    val elapsed = System.currentTimeMillis() - recordingStartMs
                    val nextAmps = (_recordingState.value.amplitudes + normalized).takeLast(48)
                    _recordingState.value = _recordingState.value.copy(
                        elapsedMs = elapsed,
                        amplitudes = nextAmps,
                    )
                    delay(65L)
                }
            }
            true
        } catch (t: Throwable) {
            runCatching { file.delete() }
            currentFile = null
            recorder = null
            _recordingState.value = RecordingState(
                isRecording = false,
                error = t.message ?: "Unable to start microphone",
            )
            false
        }
    }

    fun finishRecording(): Pair<String, Long>? {
        recordJob?.cancel()
        val elapsed = (System.currentTimeMillis() - recordingStartMs).coerceAtLeast(500L)
        val path = currentFile?.absolutePath
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        _recordingState.value = RecordingState()
        return if (path != null && File(path).exists()) {
            currentFile = null
            path to elapsed
        } else {
            null
        }
    }

    fun discardRecording() {
        recordJob?.cancel()
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile?.let { file ->
            runCatching { file.delete() }
        }
        currentFile = null
        _recordingState.value = RecordingState()
    }

    fun togglePlay(path: String) {
        val current = _playbackState.value
        if (current.activePath == path && player != null) {
            if (current.isPlaying) {
                runCatching { player?.pause() }
                playJob?.cancel()
                _playbackState.value = current.copy(isPlaying = false)
            } else {
                runCatching { player?.start() }
                startProgressLoop()
                _playbackState.value = current.copy(isPlaying = true)
            }
            return
        }

        stopPlayback()
        val file = File(path)
        if (!file.exists()) return

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    playJob?.cancel()
                    _playbackState.value = _playbackState.value.copy(
                        isPlaying = false,
                        positionMs = 0L,
                    )
                }
                start()
            }
            player = mp
            _playbackState.value = PlaybackState(
                activePath = path,
                isPlaying = true,
                positionMs = 0L,
                durationMs = mp.duration.toLong().coerceAtLeast(1L),
            )
            startProgressLoop()
        }
    }

    fun seekTo(positionMs: Long) {
        val mp = player ?: return
        val clamped = positionMs.coerceIn(0L, _playbackState.value.durationMs).toInt()
        runCatching { mp.seekTo(clamped) }
        _playbackState.value = _playbackState.value.copy(positionMs = clamped.toLong())
    }

    fun stopPlayback() {
        playJob?.cancel()
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _playbackState.value = PlaybackState()
    }

    private fun startProgressLoop() {
        playJob?.cancel()
        playJob = scope.launch {
            while (isActive) {
                val mp = player ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = playing,
                    positionMs = pos,
                )
                if (!playing) break
                delay(80L)
            }
        }
    }
}
