package com.example

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.core.CallSoundManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CallSoundManagerTest {

    @Test
    fun managedAudioTrack_concurrentRequestStopAndReleaseOnceNeverThrows() {
        val sampleRate = 16_000
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(3200)
        val rawTrack = AudioTrack.Builder()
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
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        val managed = CallSoundManager.ManagedAudioTrack(rawTrack)
        managed.startPlayback()

        val failure = AtomicReference<Throwable?>(null)
        val startGate = CountDownLatch(1)
        val doneGate = CountDownLatch(2)
        val executor = Executors.newFixedThreadPool(2)

        executor.execute {
            try {
                startGate.await(2, TimeUnit.SECONDS)
                repeat(20) { managed.requestStop() }
            } catch (t: Throwable) {
                failure.compareAndSet(null, t)
            } finally {
                doneGate.countDown()
            }
        }
        executor.execute {
            try {
                startGate.await(2, TimeUnit.SECONDS)
                repeat(20) { managed.releaseOnce() }
            } catch (t: Throwable) {
                failure.compareAndSet(null, t)
            } finally {
                doneGate.countDown()
            }
        }

        startGate.countDown()
        assertTrue(doneGate.await(5, TimeUnit.SECONDS))
        executor.shutdownNow()
        assertNull("Concurrent stop/release must never throw", failure.get())
        assertEquals(-1, managed.writeChunk(ShortArray(160), 0, 160))
    }

    @Test
    fun startOutgoingRingbackAndRapidStopAll_handlesRepeatedTransitionsSafely() {
        val context = RuntimeEnvironment.getApplication()
        val manager = CallSoundManager(context)
        val uncaught = AtomicReference<Throwable?>(null)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
            uncaught.compareAndSet(null, throwable)
        }

        try {
            repeat(10) {
                manager.startOutgoingRingback(allowSound = true)
                Thread.sleep(15)
                manager.stopAll()
                manager.playEndTone(allowSound = true)
                Thread.sleep(10)
                manager.stopAll()
            }
            Thread.sleep(80)
        } finally {
            manager.stopAll()
            Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        }

        assertNull("Rapid outgoing ringback/stop transitions must never crash", uncaught.get())
    }
}
