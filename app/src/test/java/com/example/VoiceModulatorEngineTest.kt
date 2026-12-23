package com.example

import com.example.core.VoiceEffectProfile
import com.example.core.VoiceModulatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class VoiceModulatorEngineTest {

    private fun generateSyntheticVoiceWave(sampleRate: Int = 44_100, durationSec: Float = 0.6f): FloatArray {
        val count = (sampleRate * durationSec).toInt()
        return FloatArray(count) { i ->
            val t = i.toDouble() / sampleRate
            // Fundamental + speech harmonics around 170 Hz
            val raw = 0.45 * sin(2.0 * PI * 170.0 * t) +
                0.25 * sin(2.0 * PI * 340.0 * t) +
                0.15 * sin(2.0 * PI * 680.0 * t)
            raw.toFloat()
        }
    }

    @Test
    fun allNineProfilesProduceFiniteBoundedNonSilentAudio() {
        val sampleRate = 44_100
        val input = generateSyntheticVoiceWave(sampleRate = sampleRate, durationSec = 0.6f)
        assertEquals(9, VoiceEffectProfile.entries.size)

        for (profile in VoiceEffectProfile.entries) {
            val output = VoiceModulatorEngine.processSamples(input, sampleRate, profile)
            assertTrue("${profile.id} produced empty audio", output.size > sampleRate / 4)

            var maxAbs = 0f
            for (sample in output) {
                assertFalse("${profile.id} produced NaN/Infinite sample", !sample.isFinite())
                assertTrue("${profile.id} exceeded safe limiter bounds: $sample", abs(sample) <= 0.99f)
                val a = abs(sample)
                if (a > maxAbs) maxAbs = a
            }
            assertTrue("${profile.id} produced near-silent audio ($maxAbs)", maxAbs > 0.1f)
        }
    }

    @Test
    fun echoProfileAddsNaturalReverbTail() {
        val sampleRate = 44_100
        val input = generateSyntheticVoiceWave(sampleRate = sampleRate, durationSec = 0.5f)
        val echoOut = VoiceModulatorEngine.processSamples(input, sampleRate, VoiceEffectProfile.ECHO)
        assertTrue("Echo should extend output slightly for reverb tail", echoOut.size > input.size)
    }

    @Test
    fun wavRoundTripPreservesSampleRateAndSignal() {
        val sampleRate = 44_100
        val input = generateSyntheticVoiceWave(sampleRate = sampleRate, durationSec = 0.25f)
        val tempWav = File.createTempFile("vyb_mod_test_", ".wav")
        try {
            VoiceModulatorEngine.writeWavPcm(tempWav, input, sampleRate)
            val (decoded, decodedRate) = VoiceModulatorEngine.readWavPcm(tempWav)
            assertEquals(sampleRate, decodedRate)
            assertEquals(input.size, decoded.size)
            var maxDiff = 0f
            for (i in input.indices) {
                val diff = abs(input[i] - decoded[i])
                if (diff > maxDiff) maxDiff = diff
            }
            assertTrue("16-bit PCM quantization error should be tiny ($maxDiff)", maxDiff < 0.001f)
        } finally {
            tempWav.delete()
        }
    }
}
