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
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.CoroutineExceptionHandler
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

    /**
     * Thread-safe single-owner guard around an [AudioTrack].
     *
     * External threads (e.g. [stopAll] on Main) may call [requestStop] to immediately
     * unblock any in-flight blocking [writeChunk] without destroying the native C++ pointer.
     * Only the owning playback coroutine calls [releaseOnce] in its teardown after exiting
     * the write loop, preventing Android 17+ native use-after-release IllegalStateExceptions.
     */
    internal class ManagedAudioTrack(private val track: AudioTrack) {
        private val stateLock = Any()

        @Volatile
        private var stopRequested: Boolean = false
        private var released: Boolean = false

        private fun safeState(): Int = try {
            track.state
        } catch (_: Throwable) {
            AudioTrack.STATE_UNINITIALIZED
        }

        private fun safePlayState(): Int = try {
            track.playState
        } catch (_: Throwable) {
            AudioTrack.PLAYSTATE_STOPPED
        }

        fun isInitialized(): Boolean = synchronized(stateLock) {
            !released && safeState() == AudioTrack.STATE_INITIALIZED
        }

        fun startPlayback(): Boolean = synchronized(stateLock) {
            if (stopRequested || released) return false
            if (safeState() != AudioTrack.STATE_INITIALIZED) return false
            return try {
                track.play()
                true
            } catch (_: Throwable) {
                false
            }
        }

        fun writeChunk(data: ShortArray, offset: Int, count: Int): Int {
            if (stopRequested || released) return -1
            return try {
                track.write(data, offset, count)
            } catch (_: Throwable) {
                -1
            }
        }

        /**
         * Safely stops/pauses playback from any thread to unblock [writeChunk] without
         * calling native [AudioTrack.release].
         */
        fun requestStop() {
            stopRequested = true
            synchronized(stateLock) {
                if (released) return
                stopIfInitializedLocked()
            }
        }

        /**
         * Must be invoked exclusively by the owning coroutine after all [writeChunk] calls
         * have returned. Idempotent and guaranteed to call native [AudioTrack.release] at most once.
         */
        fun releaseOnce() {
            stopRequested = true
            synchronized(stateLock) {
                if (released) return
                released = true
                stopIfInitializedLocked()
                try {
                    track.release()
                } catch (_: Throwable) {
                    // Ignore native teardown races
                }
            }
        }

        private fun stopIfInitializedLocked() {
            if (safeState() != AudioTrack.STATE_INITIALIZED) return
            val playState = safePlayState()
            if (playState == AudioTrack.PLAYSTATE_PLAYING) {
                try {
                    track.pause()
                } catch (_: Throwable) {
                    // Track may already be stopping/stopped on OEM audio HALs
                }
                try {
                    track.flush()
                } catch (_: Throwable) {
                }
            }
            if (playState != AudioTrack.PLAYSTATE_STOPPED) {
                try {
                    track.stop()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private val appContext = context.applicationContext
    private val soundExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed call sound coroutine error: ${throwable.message}")
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + soundExceptionHandler)

    @Volatile
    private var activeMode: ActiveSoundMode = ActiveSoundMode.NONE
    private val sessionSeq = AtomicLong(0L)

    private var ringtone: Ringtone? = null
    private var mediaPlayer: MediaPlayer? = null
    private var incomingLoopJob: Job? = null
    private var ringbackJob: Job? = null
    private var endToneJob: Job? = null

    private val activeRingbackTrack = AtomicReference<ManagedAudioTrack?>(null)
    private val activeEndToneTrack = AtomicReference<ManagedAudioTrack?>(null)
    private val fallbackToneStopRequested = AtomicBoolean(false)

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
        val mySession = sessionSeq.incrementAndGet()
        activeMode = ActiveSoundMode.INCOMING_RINGTONE

        val ringerMode = audioManager()?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        if (allowSound && ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            incomingLoopJob = scope.launch {
                val uri = runCatching {
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                }.getOrNull()

                var startedWithMediaPlayer = false
                if (uri != null && sessionSeq.get() == mySession) {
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
                                if (activeMode == ActiveSoundMode.INCOMING_RINGTONE && sessionSeq.get() == mySession) {
                                    runCatching {
                                        player.seekTo(0)
                                        player.start()
                                    }
                                }
                            }
                            prepare()
                            start()
                        }
                        if (sessionSeq.get() == mySession) {
                            mediaPlayer = mp
                            startedWithMediaPlayer = true
                        } else {
                            runCatching {
                                if (mp.isPlaying) mp.stop()
                                mp.release()
                            }
                        }
                    }.onFailure { e ->
                        Log.w(TAG, "MediaPlayer ringtone fallback to Ringtone: ${e.message}")
                    }
                }

                if (!startedWithMediaPlayer && uri != null && sessionSeq.get() == mySession) {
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
                while (isActive && activeMode == ActiveSoundMode.INCOMING_RINGTONE && sessionSeq.get() == mySession) {
                    delay(850L)
                    if (sessionSeq.get() != mySession) break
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
     * Uses a single-owner [ManagedAudioTrack] so WebRTC mode transitions and rapid [stopAll] calls
     * never race with native teardown.
     */
    fun startOutgoingRingback(allowSound: Boolean) {
        if (!allowSound) {
            stopAll()
            return
        }
        if (activeMode == ActiveSoundMode.OUTGOING_RINGBACK) return
        stopAll()
        val mySession = sessionSeq.incrementAndGet()
        activeMode = ActiveSoundMode.OUTGOING_RINGBACK
        fallbackToneStopRequested.set(false)

        ringbackJob = scope.launch(Dispatchers.IO) {
            val playedWithTrack = playContinuousRingbackWithAudioTrack(mySession)
            if (!playedWithTrack && isStillOutgoingRingback(mySession)) {
                playContinuousRingbackWithToneGenerator(mySession)
            }
        }
    }

    private suspend fun isStillOutgoingRingback(mySession: Long): Boolean {
        return coroutineContext[Job]?.isActive == true &&
            activeMode == ActiveSoundMode.OUTGOING_RINGBACK &&
            sessionSeq.get() == mySession
    }

    private suspend fun playContinuousRingbackWithAudioTrack(mySession: Long): Boolean {
        if (!isStillOutgoingRingback(mySession)) return true

        val sampleRate = 16_000
        val toneSamples = buildDualTonePcm(
            sampleRate = sampleRate,
            durationMs = 1500,
            freq1Hz = 440.0,
            freq2Hz = 480.0,
            amplitude = 0.24
        )
        val silenceChunk = ShortArray(sampleRate / 10) // 100ms chunks for responsive cancellation
        val minBufBytes = try {
            AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        } catch (_: Throwable) {
            -1
        }
        if (minBufBytes <= 0) return false
        val bufferBytes = minBufBytes.coerceAtLeast(silenceChunk.size * 2) * 2

        val rawTrack = try {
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (t: Throwable) {
            Log.w(TAG, "AudioTrack ringback build failed: ${t.message}")
            return false
        }

        val managedTrack = ManagedAudioTrack(rawTrack)
        if (!managedTrack.isInitialized()) {
            managedTrack.releaseOnce()
            return false
        }

        // Publish handle before starting so stopAll() can unblock writeChunk() safely
        activeRingbackTrack.set(managedTrack)

        var succeeded = true
        try {
            if (!isStillOutgoingRingback(mySession) || !managedTrack.startPlayback()) {
                succeeded = !isStillOutgoingRingback(mySession)
            } else {
                val writeChunkSize = 1600 // 100ms
                var failedWrite = false
                while (isStillOutgoingRingback(mySession) && !failedWrite) {
                    var offset = 0
                    while (offset < toneSamples.size && isStillOutgoingRingback(mySession)) {
                        val count = (toneSamples.size - offset).coerceAtMost(writeChunkSize)
                        val written = managedTrack.writeChunk(toneSamples, offset, count)
                        if (written < 0) {
                            failedWrite = true
                            break
                        }
                        offset += count
                    }
                    if (failedWrite || !isStillOutgoingRingback(mySession)) break

                    // 2.5 seconds silence cadence between rings (25 x 100ms chunks)
                    for (step in 0 until 25) {
                        if (!isStillOutgoingRingback(mySession)) break
                        val written = managedTrack.writeChunk(silenceChunk, 0, silenceChunk.size)
                        if (written < 0) {
                            failedWrite = true
                            break
                        }
                    }
                }
                if (failedWrite && isStillOutgoingRingback(mySession)) {
                    succeeded = false
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "AudioTrack ringback interrupted: ${t.message}")
            succeeded = !isStillOutgoingRingback(mySession)
        } finally {
            activeRingbackTrack.compareAndSet(managedTrack, null)
            managedTrack.releaseOnce()
        }
        return succeeded
    }

    private suspend fun playContinuousRingbackWithToneGenerator(mySession: Long) {
        while (isStillOutgoingRingback(mySession) && !fallbackToneStopRequested.get()) {
            val tg = try {
                ToneGenerator(AudioManager.STREAM_VOICE_CALL, 65)
            } catch (_: Throwable) {
                break
            }
            try {
                try {
                    tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1500)
                } catch (_: Throwable) {
                    break
                }
                var elapsed = 0L
                while (elapsed < 1600L && isStillOutgoingRingback(mySession) && !fallbackToneStopRequested.get()) {
                    delay(100L)
                    elapsed += 100L
                }
            } finally {
                try {
                    tg.stopTone()
                } catch (_: Throwable) {
                }
                try {
                    tg.release()
                } catch (_: Throwable) {
                }
            }
            var silenceElapsed = 0L
            while (silenceElapsed < 2300L && isStillOutgoingRingback(mySession) && !fallbackToneStopRequested.get()) {
                delay(100L)
                silenceElapsed += 100L
            }
        }
    }

    fun playEndTone(allowSound: Boolean) {
        stopAll()
        if (!allowSound) return
        val mySession = sessionSeq.incrementAndGet()
        activeMode = ActiveSoundMode.END_TONE

        endToneJob = scope.launch(Dispatchers.IO) {
            val played = playShortEndToneWithAudioTrack(mySession)
            if (!played && sessionSeq.get() == mySession && activeMode == ActiveSoundMode.END_TONE) {
                val tg = try {
                    ToneGenerator(AudioManager.STREAM_VOICE_CALL, 55)
                } catch (_: Throwable) {
                    null
                }
                if (tg != null) {
                    try {
                        try {
                            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 220)
                        } catch (_: Throwable) {
                        }
                        delay(260L)
                    } finally {
                        try {
                            tg.stopTone()
                        } catch (_: Throwable) {
                        }
                        try {
                            tg.release()
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
            if (activeMode == ActiveSoundMode.END_TONE && sessionSeq.get() == mySession) {
                activeMode = ActiveSoundMode.NONE
            }
        }
    }

    private suspend fun playShortEndToneWithAudioTrack(mySession: Long): Boolean {
        if (sessionSeq.get() != mySession || activeMode != ActiveSoundMode.END_TONE) return true
        val sampleRate = 16_000
        val beep = buildDualTonePcm(
            sampleRate = sampleRate,
            durationMs = 220,
            freq1Hz = 480.0,
            freq2Hz = 360.0,
            amplitude = 0.22
        )
        val minBuf = try {
            AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
        } catch (_: Throwable) {
            -1
        }
        if (minBuf <= 0) return false
        val bufferBytes = minBuf.coerceAtLeast(beep.size * 2)

        val rawTrack = try {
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
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
        } catch (_: Throwable) {
            return false
        }

        val managedTrack = ManagedAudioTrack(rawTrack)
        if (!managedTrack.isInitialized()) {
            managedTrack.releaseOnce()
            return false
        }
        activeEndToneTrack.set(managedTrack)

        return try {
            val written = managedTrack.writeChunk(beep, 0, beep.size)
            if (written > 0 && sessionSeq.get() == mySession && managedTrack.startPlayback()) {
                delay(260L)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        } finally {
            activeEndToneTrack.compareAndSet(managedTrack, null)
            managedTrack.releaseOnce()
        }
    }

    fun stopAll() {
        sessionSeq.incrementAndGet()
        activeMode = ActiveSoundMode.NONE
        fallbackToneStopRequested.set(true)

        // Signal tracks to stop/unblock write() safely WITHOUT calling native release() from this thread.
        // The owning IO coroutines call releaseOnce() cleanly after exiting their write loops.
        activeRingbackTrack.getAndSet(null)?.requestStop()
        activeEndToneTrack.getAndSet(null)?.requestStop()

        incomingLoopJob?.cancel()
        incomingLoopJob = null

        ringbackJob?.cancel()
        ringbackJob = null

        endToneJob?.cancel()
        endToneJob = null

        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Throwable) {
            }
            try {
                mp.release()
            } catch (_: Throwable) {
            }
        }

        val r = ringtone
        ringtone = null
        if (r != null) {
            try {
                r.stop()
            } catch (_: Throwable) {
            }
        }

        try {
            vibrator()?.cancel()
        } catch (_: Throwable) {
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
