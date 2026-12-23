package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File

private const val TAG = "VoiceAudioManager"

class VoiceRecorderSession(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun start(): Result<File> {
        stopInternal(deleteFile = true)
        return try {
            val voiceDir = File(context.cacheDir, "voice").apply { mkdirs() }
            val file = File(voiceDir, "vyb_voice_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(64000)
                setMaxDuration(120_000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            outputFile = file
            startedAtMs = System.currentTimeMillis()
            Result.success(file)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            stopInternal(deleteFile = true)
            Result.failure(e)
        }
    }

    fun stopAndFinalize(): Pair<File, Int>? {
        val file = outputFile
        val elapsedSec = (((System.currentTimeMillis() - startedAtMs) + 500L) / 1000L)
            .toInt()
            .coerceIn(1, 300)
        val rec = recorder
        recorder = null
        outputFile = null
        if (rec != null) {
            try {
                rec.stop()
            } catch (e: Exception) {
                Log.w(TAG, "Recorder stop failed cleanly: ${e.message}")
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
        }
        return if (file != null && file.exists() && file.length() > 0L) {
            file to elapsedSec
        } else {
            runCatching { file?.delete() }
            null
        }
    }

    fun cancel() {
        stopInternal(deleteFile = true)
    }

    private fun stopInternal(deleteFile: Boolean) {
        val rec = recorder
        recorder = null
        if (rec != null) {
            try {
                rec.stop()
            } catch (_: Exception) {
            }
            try {
                rec.release()
            } catch (_: Exception) {
            }
        }
        if (deleteFile) {
            runCatching { outputFile?.delete() }
        }
        outputFile = null
    }
}

class VoicePlaybackManager {
    private var player: MediaPlayer? = null
    private var currentSpeed: Float = 1.0f
    var activeKey: String? = null
        private set

    fun play(
        key: String,
        file: File,
        initialSeekFraction: Float = 0f,
        playbackSpeed: Float = currentSpeed,
        onPreparedDurationMs: (Int) -> Unit = {},
        onCompleted: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        stop()
        val safeSpeed = normalizeVoicePlaybackSpeed(playbackSpeed)
        currentSpeed = safeSpeed
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stop()
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    stop()
                    onError("No se pudo reproducir el audio.")
                    true
                }
                prepare()
                val safeDuration = duration.coerceAtLeast(1000)
                onPreparedDurationMs(safeDuration)
                val clampedFraction = initialSeekFraction.coerceIn(0f, 0.98f)
                if (clampedFraction > 0.01f) {
                    seekTo((safeDuration * clampedFraction).toInt().coerceIn(0, safeDuration))
                }
                if (safeSpeed != 1.0f) {
                    runCatching {
                        playbackParams = playbackParams.setSpeed(safeSpeed)
                    }.onFailure { err ->
                        Log.w(TAG, "Playback speed $safeSpeed not supported before start: ${err.message}")
                    }
                }
                start()
            }
            player = mp
            activeKey = key
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play audio", e)
            stop()
            onError("No se pudo reproducir el audio.")
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = normalizeVoicePlaybackSpeed(speed)
        currentSpeed = safeSpeed
        val mp = player ?: return
        runCatching {
            if (mp.isPlaying) {
                mp.playbackParams = mp.playbackParams.setSpeed(safeSpeed)
            }
        }.onFailure { err ->
            Log.w(TAG, "Live playback speed update failed: ${err.message}")
        }
    }

    fun seekToFraction(fraction: Float): Int {
        val mp = player ?: return 0
        return try {
            val total = mp.duration.coerceAtLeast(1)
            val targetMs = (total * fraction.coerceIn(0f, 1f)).toInt().coerceIn(0, total)
            mp.seekTo(targetMs)
            targetMs
        } catch (e: Exception) {
            Log.w(TAG, "Seek failed: ${e.message}")
            currentPositionMs()
        }
    }

    fun currentPositionMs(): Int = try {
        player?.currentPosition ?: 0
    } catch (_: Exception) {
        0
    }

    fun durationMs(): Int = try {
        player?.duration ?: 0
    } catch (_: Exception) {
        0
    }

    fun isPlaying(): Boolean = try {
        player?.isPlaying == true
    } catch (_: Exception) {
        false
    }

    fun stop() {
        val mp = player
        player = null
        activeKey = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }
}

fun normalizeVoicePlaybackSpeed(speed: Float): Float = when {
    speed >= 1.75f -> 2.0f
    speed >= 1.25f -> 1.5f
    else -> 1.0f
}

fun nextVoicePlaybackSpeed(current: Float): Float = when (normalizeVoicePlaybackSpeed(current)) {
    1.0f -> 1.5f
    1.5f -> 2.0f
    else -> 1.0f
}

fun formatVoicePlaybackSpeed(speed: Float): String = when (normalizeVoicePlaybackSpeed(speed)) {
    1.5f -> "1.5x"
    2.0f -> "2x"
    else -> "1x"
}

fun formatVoiceDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}
