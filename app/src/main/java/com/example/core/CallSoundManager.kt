package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val TAG = "CallSoundManager"

class CallSoundManager(private val context: Context) {

    private enum class ActiveSoundMode {
        NONE,
        INCOMING_RINGTONE,
        OUTGOING_RINGBACK,
        END_TONE
    }

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var activeMode: ActiveSoundMode = ActiveSoundMode.NONE

    private var ringtone: Ringtone? = null
    private var mediaPlayer: MediaPlayer? = null
    private var incomingLoopJob: Job? = null
    private var ringbackJob: Job? = null
    private var endToneJob: Job? = null
    private var activeAudioTrack: AudioTrack? = null
    private var fallbackToneGenerator: ToneGenerator? = null

    private fun audioManager(): AudioManager? =
        runCatching { appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()

    private fun vibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    /**
     * Continuously loops the device's incoming ringtone and vibration until [stopAll] is invoked
     * (answered, declined, or hung up). Idempotent if already playing incoming ringtone.
     */
    fun startIncomingRingtone(allowSound: Boolean, allowVibrate: Boolean) {
        if (activeMode == ActiveSoundMode.INCOMING_RINGTONE) return
        stopAll()
        activeMode = ActiveSoundMode.INCOMING_RINGTONE

        val ringerMode = audioManager()?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        if (allowSound && ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            incomingLoopJob = scope.launch {
                val uri = runCatching {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }.getOrNull()

                var startedWithMediaPlayer = false
                if (uri != null) {
                    runCatching {
                        val mp = MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                    .build()
                            )
                            setDataSource(appContext, uri)
                            isLooping = true
                            setOnCompletionListener { player ->
                                if (activeMode == ActiveSoundMode.INCOMING_RINGTONE) {
                                    runCatching {
                                        player.seekTo(0)
                                        player.start()
                                    }
                                }
                            }
                            prepare()
                            start()
                        }
                        mediaPlayer = mp
                        startedWithMediaPlayer = true
                    }.onFailure { e ->
                        Log.w(TAG, "MediaPlayer ringtone fallback to Ringtone: ${e.message}")
                    }
                }

                if (!startedWithMediaPlayer && uri != null) {
                    runCatching {
                        val r = RingtoneManager.getRingtone(appContext, uri)
                        if (r != null) {
                            r.audioAttributes = AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                r.isLooping = true
                            }
                            r.play()
                            ringtone = r
                        }
                    }.onFailure { e ->
                        Log.w(TAG, "Unable to start Ringtone fallback: ${e.message}")
                    }
                }

                // Watchdog ensures short OEM ringtones never stop early while the call is still ringing
                while (isActive && activeMode == ActiveSoundMode.INCOMING_RINGTONE) {
                    delay(850L)
                    val mp = mediaPlayer
                    if (mp != null) {
                        runCatching {
                            if (!mp.isPlaying) {
                                mp.seekTo(0)
                                mp.start()
                            }
                        }
                    } else {
                        val r = ringtone
                        if (r != null) {
                            runCatching {
                                if (!r.isPlaying) {
                                    r.play()
                                }
                            }
                        }
                    }
                }
            }
        }

        if (allowVibrate && ringerMode != AudioManager.RINGER_MODE_SILENT) {
            runCatching {
                val vib = vibrator()
                if (vib?.hasVibrator() == true) {
                    val pattern = longArrayOf(0L, 650L, 950L)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(pattern, 0)
                    }
                }
            }.onFailure { e ->
                Log.w(TAG, "Unable to start call vibration: ${e.message}")
            }
        }
    }

    /**
     * Continuously plays a standard dual-tone outgoing ringback (440 Hz + 480 Hz, 1.5s on / 2.5s off)
     * on the voice communication audio track until answered, rejected, or hung up.
     * Uses AudioTrack so WebRTC's MODE_IN_COMMUNICATION never preempts or silences the tone.
     */
    fun startOutgoingRingback(allowSound: Boolean) {
        if (!allowSound) {
            stopAll()
            return
        }
        if (activeMode == ActiveSoundMode.OUTGOING_RINGBACK) return
        stopAll()
        activeMode = ActiveSoundMode.OUTGOING_RINGBACK

        ringbackJob = scope.launch(Dispatchers.IO) {
            val playedWithTrack = playContinuousRingbackWithAudioTrack()
            if (!playedWithTrack && isActive && activeMode == ActiveSoundMode.OUTGOING_RINGBACK) {
                playContinuousRingbackWithToneGenerator()
            }
        }
    }

    private suspend fun playContinuousRingbackWithAudioTrack(): Boolean {
        val sampleRate = 16_000
        val toneSamples = buildDualTonePcm(
            sampleRate = sampleRate,
            durationMs = 1500,
            freq1Hz = 440.0,
            freq2Hz = 480.0,
            amplitude = 0.24
        )
        val silenceChunk = ShortArray(sampleRate / 10) // 100ms chunks for responsive cancellation
        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(silenceChunk.size * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return false

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            return false
        }

        activeAudioTrack = track
        return try {
            track.play()
            val writeChunkSize = 1600 // 100ms
            while (coroutineContext[Job]?.isActive == true && activeMode == ActiveSoundMode.OUTGOING_RINGBACK) {
                var offset = 0
                while (offset < toneSamples.size &&
                    coroutineContext[Job]?.isActive == true &&
                    activeMode == ActiveSoundMode.OUTGOING_RINGBACK
                ) {
                    val count = (toneSamples.size - offset).coerceAtMost(writeChunkSize)
                    val written = track.write(toneSamples, offset, count)
                    if (written < 0) return false
                    offset += count
                }
                // 2.5 seconds silence cadence between rings (25 x 100ms chunks)
                repeat(25) {
                    if (coroutineContext[Job]?.isActive != true || activeMode != ActiveSoundMode.OUTGOING_RINGBACK) {
                        return true
                    }
                    val written = track.write(silenceChunk, 0, silenceChunk.size)
                    if (written < 0) return false
                }
            }
            true
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack ringback interrupted: ${e.message}")
            false
        } finally {
            runCatching {
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
            if (activeAudioTrack === track) {
                activeAudioTrack = null
            }
        }
    }

    private suspend fun playContinuousRingbackWithToneGenerator() {
        while (coroutineContext[Job]?.isActive == true && activeMode == ActiveSoundMode.OUTGOING_RINGBACK) {
            val tg = runCatching { ToneGenerator(AudioManager.STREAM_VOICE_CALL, 65) }.getOrNull()
                ?: break
            fallbackToneGenerator = tg
            try {
                runCatching { tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1500) }
                delay(1600L)
            } finally {
                runCatching {
                    tg.stopTone()
                    tg.release()
                }
                if (fallbackToneGenerator === tg) {
                    fallbackToneGenerator = null
                }
            }
            delay(2300L)
        }
    }

    fun playEndTone(allowSound: Boolean) {
        stopAll()
        if (!allowSound) return
        activeMode = ActiveSoundMode.END_TONE

        endToneJob = scope.launch(Dispatchers.IO) {
            val played = runCatching {
                val sampleRate = 16_000
                val beep = buildDualTonePcm(
                    sampleRate = sampleRate,
                    durationMs = 220,
                    freq1Hz = 480.0,
                    freq2Hz = 360.0,
                    amplitude = 0.22
                )
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(beep.size * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                try {
                    if (track.state == AudioTrack.STATE_INITIALIZED) {
                        track.write(beep, 0, beep.size)
                        track.play()
                        delay(260L)
                        true
                    } else {
                        false
                    }
                } finally {
                    runCatching {
                        track.stop()
                        track.release()
                    }
                }
            }.getOrDefault(false)

            if (!played) {
                val tg = runCatching { ToneGenerator(AudioManager.STREAM_VOICE_CALL, 55) }.getOrNull()
                if (tg != null) {
                    try {
                        runCatching { tg.startTone(ToneGenerator.TONE_PROP_BEEP, 220) }
                        delay(260L)
                    } finally {
                        runCatching {
                            tg.stopTone()
                            tg.release()
                        }
                    }
                }
            }
            if (activeMode == ActiveSoundMode.END_TONE) {
                activeMode = ActiveSoundMode.NONE
            }
        }
    }

    fun stopAll() {
        activeMode = ActiveSoundMode.NONE

        incomingLoopJob?.cancel()
        incomingLoopJob = null

        ringbackJob?.cancel()
        ringbackJob = null

        endToneJob?.cancel()
        endToneJob = null

        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null

        runCatching {
            ringtone?.stop()
        }
        ringtone = null

        runCatching {
            activeAudioTrack?.let { track ->
                track.pause()
                track.flush()
                track.stop()
                track.release()
            }
        }
        activeAudioTrack = null

        runCatching {
            fallbackToneGenerator?.stopTone()
            fallbackToneGenerator?.release()
        }
        fallbackToneGenerator = null

        runCatching {
            vibrator()?.cancel()
        }
    }

    private fun buildDualTonePcm(
        sampleRate: Int,
        durationMs: Int,
        freq1Hz: Double,
        freq2Hz: Double,
        amplitude: Double
    ): ShortArray {
        val totalSamples = (sampleRate * durationMs) / 1000
        val fadeSamples = (sampleRate * 20) / 1000 // 20ms smooth ramp to eliminate audio clicks
        val out = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate.toDouble()
            val envelope = when {
                i < fadeSamples -> 0.5 * (1.0 - cos(PI * i / fadeSamples))
                i > totalSamples - fadeSamples -> 0.5 * (1.0 - cos(PI * (totalSamples - i) / fadeSamples))
                else -> 1.0
            }
            val wave = 0.5 * (sin(2.0 * PI * freq1Hz * t) + sin(2.0 * PI * freq2Hz * t))
            val sample = (wave * envelope * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }
}
