package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

private const val MOD_TAG = "VoiceModulatorEngine"
private const val DEFAULT_SAMPLE_RATE = 44_100
private const val MAX_RECORD_DURATION_MS = 120_000L

/**
 * Canonical 9 voice effect presets for VYB local voice notes:
 * 'original' + 8 on-device DSP presets.
 */
enum class VoiceEffectId(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String
) {
    ORIGINAL("original", "Original", "Original", "Sin efecto"),
    MUJER("mujer", "Mujer", "Mujer", "Voz aguda natural"),
    HOMBRE("hombre", "Hombre", "Hombre", "Voz grave natural"),
    LOCUTOR("locutor", "Locutor", "Locutor", "EQ y presencia"),
    ROBOT("robot", "Robot", "Robot", "Modulación metálica"),
    ARDILLA("ardilla", "Ardilla", "Ardilla", "Agudo divertido"),
    ALIEN("alien", "Alien", "Alien", "Modulación sci-fi"),
    MEGAFONO("megafono", "Megáfono", "Megáfono", "Paso banda y drive"),
    ECO("eco", "Eco", "Eco", "Delay con feedback");

    val isEffectActive: Boolean
        get() = this != ORIGINAL

    companion object {
        fun fromId(raw: String?): VoiceEffectId {
            val clean = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == clean || it.name.lowercase() == clean } ?: ORIGINAL
        }
    }
}

data class VoiceModulationResult(
    val outputFile: File,
    val appliedEffect: VoiceEffectId,
    val degradedToOriginal: Boolean = false
)

/**
 * Captures 16-bit mono PCM audio into a temporary WAV file on-device with deterministic
 * resource cleanup so [VoiceModulatorEngine] can process and re-process effects without
 * generational quality loss or AudioRecord/stream memory leaks.
 */
class PcmVoiceRecorderSession(private val context: Context) {
    private val isRecording = AtomicBoolean(false)
    private var audioRecord: AudioRecord? = null
    private var recordThread: Thread? = null
    private var outputWavFile: File? = null
    private var startedAtMs: Long = 0L
    private var totalPcmBytesWritten: Long = 0L

    @SuppressLint("MissingPermission")
    fun start(): Result<File> {
        cancel()
        return try {
            val voiceDir = File(context.cacheDir, "voice").apply { mkdirs() }
            val wavFile = File(voiceDir, "vyb_raw_${System.currentTimeMillis()}.wav")

            val minBuf = AudioRecord.getMinBufferSize(
                DEFAULT_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuf <= 0) {
                return Result.failure(IllegalStateException("Buffer de micrófono no disponible."))
            }
            val bufferSize = max(minBuf * 2, 8192)
            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                DEFAULT_SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return Result.failure(IllegalStateException("No se pudo inicializar el micrófono."))
            }

            outputWavFile = wavFile
            audioRecord = recorder
            totalPcmBytesWritten = 0L
            startedAtMs = System.currentTimeMillis()
            isRecording.set(true)

            recorder.startRecording()

            val thread = Thread({
                writePcmStreamLoop(recorder, wavFile, bufferSize)
            }, "vyb-pcm-voice-recorder").apply {
                priority = Thread.NORM_PRIORITY + 1
                start()
            }
            recordThread = thread
            Result.success(wavFile)
        } catch (e: Exception) {
            Log.e(MOD_TAG, "Failed to start PCM voice recording", e)
            cancel()
            Result.failure(e)
        }
    }

    private fun writePcmStreamLoop(recorder: AudioRecord, wavFile: File, bufferSize: Int) {
        val readBuffer = ByteArray(bufferSize)
        var bytesWritten = 0L
        try {
            BufferedOutputStream(FileOutputStream(wavFile), bufferSize).use { out ->
                out.write(ByteArray(44)) // Reserved RIFF/WAVE header patched on finalize
                while (isRecording.get()) {
                    if (System.currentTimeMillis() - startedAtMs >= MAX_RECORD_DURATION_MS) {
                        isRecording.set(false)
                        break
                    }
                    val read = recorder.read(readBuffer, 0, readBuffer.size)
                    if (read > 0) {
                        out.write(readBuffer, 0, read)
                        bytesWritten += read
                    } else if (read < 0) {
                        break
                    }
                }
                out.flush()
            }
            totalPcmBytesWritten = bytesWritten
            if (bytesWritten > 0L && wavFile.exists()) {
                patchWavHeader(wavFile, bytesWritten, DEFAULT_SAMPLE_RATE)
            }
        } catch (e: Exception) {
            Log.e(MOD_TAG, "Error writing PCM stream", e)
        }
    }

    fun stopAndFinalize(): Pair<File, Int>? {
        val wavFile = outputWavFile
        val elapsedSec = (((System.currentTimeMillis() - startedAtMs) + 500L) / 1000L)
            .toInt()
            .coerceIn(1, 300)

        stopRecorderAndJoin()
        outputWavFile = null

        return if (wavFile != null && wavFile.exists() && wavFile.length() > 44L && totalPcmBytesWritten > 0L) {
            wavFile to elapsedSec
        } else {
            runCatching { wavFile?.delete() }
            null
        }
    }

    fun cancel() {
        val wavFile = outputWavFile
        stopRecorderAndJoin()
        outputWavFile = null
        runCatching { wavFile?.delete() }
    }

    private fun stopRecorderAndJoin() {
        isRecording.set(false)
        val rec = audioRecord
        audioRecord = null
        if (rec != null) {
            runCatching {
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
            }
        }
        val thread = recordThread
        recordThread = null
        if (thread != null && thread !== Thread.currentThread()) {
            runCatching { thread.join(1_500L) }
        }
        if (rec != null) {
            runCatching { rec.release() }
        }
    }

    private fun patchWavHeader(wavFile: File, pcmByteCount: Long, sampleRate: Int) {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt((36L + pcmByteCount).toInt())
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmByteCount.toInt())
        }.array()

        RandomAccessFile(wavFile, "rw").use { raf ->
            raf.seek(0L)
            raf.write(header)
        }
    }
}

/**
 * 100% on-device offline DSP audio processor for VYB voice notes.
 * Runs on [Dispatchers.Default], exports compatible MPEG-4 AAC (.m4a) audio,
 * cleans up MediaCodec/MediaMuxer handles in finally blocks, and safely degrades
 * to [VoiceEffectId.ORIGINAL] if an effect or codec operation fails on a device.
 */
object VoiceModulatorEngine {

    /**
     * Converts semitone shift to linear pitch ratio: 2^(semitones / 12).
     */
    fun semitonesToPitchRatio(semitones: Float): Float = 2.0.pow(semitones / 12.0).toFloat()

    suspend fun processWavToM4a(
        sourceWavFile: File,
        outputM4aFile: File,
        effect: VoiceEffectId
    ): Result<VoiceModulationResult> = withContext(Dispatchers.Default) {
        try {
            val (rawSamples, sampleRate) = readWavPcm(sourceWavFile)
            if (rawSamples.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("El audio grabado está vacío."))
            }

            var appliedEffect = effect
            var degraded = false
            val processed = try {
                processSamples(rawSamples, sampleRate, effect)
            } catch (dspError: Exception) {
                Log.w(MOD_TAG, "DSP failed for ${effect.id}, degrading safely to original: ${dspError.message}")
                appliedEffect = VoiceEffectId.ORIGINAL
                degraded = effect != VoiceEffectId.ORIGINAL
                processSamples(rawSamples, sampleRate, VoiceEffectId.ORIGINAL)
            }

            val pcm16 = floatToPcm16(processed)
            outputM4aFile.parentFile?.mkdirs()
            if (outputM4aFile.exists()) {
                runCatching { outputM4aFile.delete() }
            }

            val encodedM4a = encodePcm16ToAacM4a(
                pcmSamples = pcm16,
                sampleRate = sampleRate,
                outputFile = outputM4aFile
            )
            if (encodedM4a && outputM4aFile.exists() && outputM4aFile.length() > 0L) {
                Result.success(
                    VoiceModulationResult(
                        outputFile = outputM4aFile,
                        appliedEffect = appliedEffect,
                        degradedToOriginal = degraded
                    )
                )
            } else {
                // Safe fallback to WAV if device MediaCodec AAC encoder is unavailable
                val fallbackWav = File(
                    outputM4aFile.parentFile,
                    outputM4aFile.nameWithoutExtension + ".wav"
                )
                writeWavPcm(fallbackWav, processed, sampleRate)
                Result.success(
                    VoiceModulationResult(
                        outputFile = fallbackWav,
                        appliedEffect = appliedEffect,
                        degradedToOriginal = degraded
                    )
                )
            }
        } catch (e: Exception) {
            Log.e(MOD_TAG, "Voice modulation pipeline failed (${effect.id}), falling back to source", e)
            if (sourceWavFile.exists() && sourceWavFile.length() > 44L) {
                Result.success(
                    VoiceModulationResult(
                        outputFile = sourceWavFile,
                        appliedEffect = VoiceEffectId.ORIGINAL,
                        degradedToOriginal = effect != VoiceEffectId.ORIGINAL
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    /**
     * Pure Kotlin offline DSP pipeline — deterministic and JVM unit-testable.
     */
    fun processSamples(
        input: FloatArray,
        sampleRate: Int,
        effect: VoiceEffectId
    ): FloatArray {
        if (input.isEmpty()) return FloatArray(0)
        val safeRate = sampleRate.coerceIn(8_000, 48_000)
        val clean = removeDcOffset(input)

        val transformed = when (effect) {
            VoiceEffectId.ORIGINAL -> clean

            VoiceEffectId.MUJER -> {
                // +4.5 semitones pitch/formant lift with WSOLA duration preservation + gentle brightness
                val ratio = semitonesToPitchRatio(4.5f)
                val pitched = pitchShiftWsola(clean, safeRate, pitchFactor = ratio, tempoFactor = 1.0f)
                val hp = applyBiquad(pitched, BiquadCoeffs.highPass(safeRate, freq = 125f, q = 0.707f))
                val air = applyBiquad(hp, BiquadCoeffs.highShelf(safeRate, freq = 3100f, gainDb = 2.6f))
                applySoftCompressor(air, safeRate, thresholdDb = -16f, ratio = 2.5f, makeupGain = 1.15f)
            }

            VoiceEffectId.HOMBRE -> {
                // -4.5 semitones pitch/formant drop with WSOLA duration preservation + warm chest resonance
                val ratio = semitonesToPitchRatio(-4.5f)
                val pitched = pitchShiftWsola(clean, safeRate, pitchFactor = ratio, tempoFactor = 1.0f)
                val rumble = applyBiquad(pitched, BiquadCoeffs.highPass(safeRate, freq = 65f, q = 0.707f))
                val chest = applyBiquad(rumble, BiquadCoeffs.peaking(safeRate, freq = 155f, q = 0.9f, gainDb = 3.8f))
                val clarity = applyBiquad(chest, BiquadCoeffs.peaking(safeRate, freq = 2400f, q = 1.1f, gainDb = 1.5f))
                applySoftCompressor(clarity, safeRate, thresholdDb = -16f, ratio = 2.8f, makeupGain = 1.18f)
            }

            VoiceEffectId.LOCUTOR -> {
                // Broadcast EQ + soft dynamic compressor
                val hp = applyBiquad(clean, BiquadCoeffs.highPass(safeRate, freq = 85f, q = 0.707f))
                val warmth = applyBiquad(hp, BiquadCoeffs.peaking(safeRate, freq = 175f, q = 0.85f, gainDb = 4.2f))
                val deMud = applyBiquad(warmth, BiquadCoeffs.peaking(safeRate, freq = 420f, q = 1.4f, gainDb = -2.2f))
                val presence = applyBiquad(deMud, BiquadCoeffs.highShelf(safeRate, freq = 3200f, gainDb = 3.8f))
                applySoftCompressor(presence, safeRate, thresholdDb = -18f, ratio = 4.2f, makeupGain = 1.65f)
            }

            VoiceEffectId.ROBOT -> {
                // Ring modulation + short metallic comb resonator + subtle quantization grit
                val shaped = applyBiquad(clean, BiquadCoeffs.highPass(safeRate, freq = 160f, q = 0.707f))
                val ring = applyRingModulator(shaped, safeRate, carrierHz = 56f, harmonicMix = 0.35f, wet = 0.78f)
                val metallic = applyMetallicComb(ring, safeRate, delayMs = 6.4f, feedback = 0.56f, wet = 0.52f)
                applyBitGrit(metallic, levels = 48f, wet = 0.22f)
            }

            VoiceEffectId.ARDILLA -> {
                // +9 semitones classic playful pitch lift preserving intelligibility
                val ratio = semitonesToPitchRatio(9.0f)
                val pitched = pitchShiftWsola(clean, safeRate, pitchFactor = ratio, tempoFactor = 1.06f)
                val hp = applyBiquad(pitched, BiquadCoeffs.highPass(safeRate, freq = 180f, q = 0.707f))
                applyBiquad(hp, BiquadCoeffs.peaking(safeRate, freq = 2900f, q = 1.0f, gainDb = 3.0f))
            }

            VoiceEffectId.ALIEN -> {
                // Subtle pitch shift + LFO-modulated short delay + swept sci-fi ring modulation
                val pitchRatio = semitonesToPitchRatio(2.2f)
                val pitched = pitchShiftWsola(clean, safeRate, pitchFactor = pitchRatio, tempoFactor = 1.0f)
                val modulatedDelay = applyLfoVibratoChorus(
                    pitched,
                    safeRate,
                    lfoHz = 5.4f,
                    minDelayMs = 4.5f,
                    maxDelayMs = 12.5f,
                    wet = 0.62f
                )
                val swept = applySweptRingMod(
                    modulatedDelay,
                    safeRate,
                    baseHz = 60f,
                    sweepDepthHz = 26f,
                    lfoHz = 3.1f,
                    wet = 0.55f
                )
                applyMetallicComb(swept, safeRate, delayMs = 11.0f, feedback = 0.44f, wet = 0.36f)
            }

            VoiceEffectId.MEGAFONO -> {
                // Bandpass filter + soft saturation
                val hp = applyBiquad(clean, BiquadCoeffs.highPass(safeRate, freq = 520f, q = 0.85f))
                val lp = applyBiquad(hp, BiquadCoeffs.lowPass(safeRate, freq = 2650f, q = 0.85f))
                val nasal = applyBiquad(lp, BiquadCoeffs.peaking(safeRate, freq = 1350f, q = 1.4f, gainDb = 6.0f))
                val driven = applyMegaphoneDrive(nasal, drive = 3.6f)
                applyBiquad(driven, BiquadCoeffs.lowPass(safeRate, freq = 3100f, q = 0.707f))
            }

            VoiceEffectId.ECO -> {
                // Clean vocal with damped feedback delay echo
                val clear = applyBiquad(clean, BiquadCoeffs.highPass(safeRate, freq = 90f, q = 0.707f))
                applyFeedbackEcho(clear, safeRate, delayMs = 155f, feedback = 0.46f, wet = 0.48f)
            }
        }

        return normalizeAndLimit(transformed)
    }

    private fun removeDcOffset(samples: FloatArray): FloatArray {
        var mean = 0.0
        for (s in samples) mean += s
        mean /= samples.size.coerceAtLeast(1)
        val out = FloatArray(samples.size)
        val offset = mean.toFloat()
        for (i in samples.indices) {
            val v = samples[i] - offset
            out[i] = if (v.isFinite()) v else 0f
        }
        return out
    }

    private fun pitchShiftWsola(
        input: FloatArray,
        sampleRate: Int,
        pitchFactor: Float,
        tempoFactor: Float = 1.0f
    ): FloatArray {
        val safePitch = pitchFactor.coerceIn(0.5f, 2.2f)
        val stretchFactor = (safePitch / tempoFactor).coerceIn(0.45f, 2.4f)
        val stretched = timeStretchWsola(input, sampleRate, stretchFactor)
        return resampleLinear(stretched, ratio = safePitch)
    }

    private fun timeStretchWsola(input: FloatArray, sampleRate: Int, stretchFactor: Float): FloatArray {
        if (input.size < 2048 || abs(stretchFactor - 1.0f) < 0.02f) return input.copyOf()

        val windowSize = (sampleRate / 28).coerceIn(512, 2048) and 0x7FFFFFFE
        val synthesisHop = windowSize / 2
        val analysisHop = max(64, (synthesisHop / stretchFactor).roundToInt())
        val searchRange = (sampleRate / 220).coerceIn(64, 220)

        val hann = FloatArray(windowSize) { i ->
            (0.5 * (1.0 - cos(2.0 * PI * i / (windowSize - 1)))).toFloat()
        }

        val targetLength = max(windowSize, (input.size * stretchFactor).roundToInt())
        val output = FloatArray(targetLength + windowSize)
        val norm = FloatArray(targetLength + windowSize)

        var outPos = 0
        var nominalInPos = 0
        var prevBestInPos = 0

        while (outPos + windowSize < output.size && nominalInPos + windowSize < input.size) {
            val bestInPos = if (outPos == 0) {
                0
            } else {
                val naturalRef = (prevBestInPos + synthesisHop).coerceIn(0, input.size - windowSize)
                val minCand = (nominalInPos - searchRange).coerceAtLeast(0)
                val maxCand = (nominalInPos + searchRange).coerceAtMost(input.size - windowSize)
                findBestCorrelationOffset(
                    input = input,
                    refStart = naturalRef,
                    minCand = minCand,
                    maxCand = maxCand,
                    compareLen = synthesisHop
                )
            }

            for (i in 0 until windowSize) {
                val w = hann[i]
                output[outPos + i] += input[bestInPos + i] * w
                norm[outPos + i] += w
            }

            prevBestInPos = bestInPos
            outPos += synthesisHop
            nominalInPos += analysisHop
        }

        val finalLen = min(targetLength, outPos + synthesisHop).coerceAtLeast(1)
        val result = FloatArray(finalLen)
        for (i in 0 until finalLen) {
            val n = norm[i]
            result[i] = if (n > 1e-4f) output[i] / n else 0f
        }
        return result
    }

    private fun findBestCorrelationOffset(
        input: FloatArray,
        refStart: Int,
        minCand: Int,
        maxCand: Int,
        compareLen: Int
    ): Int {
        if (minCand >= maxCand) return minCand
        val stride = 4
        var bestPos = minCand
        var bestScore = Float.NEGATIVE_INFINITY

        var cand = minCand
        while (cand <= maxCand) {
            var corr = 0f
            var energy = 1e-6f
            var i = 0
            while (i < compareLen) {
                val a = input[refStart + i]
                val b = input[cand + i]
                corr += a * b
                energy += b * b
                i += stride
            }
            val score = corr / sqrt(energy)
            if (score > bestScore) {
                bestScore = score
                bestPos = cand
            }
            cand += 2
        }
        return bestPos
    }

    private fun resampleLinear(input: FloatArray, ratio: Float): FloatArray {
        if (input.size < 2) return input.copyOf()
        val outLen = max(1, (input.size / ratio).roundToInt())
        val out = FloatArray(outLen)
        val maxIdx = input.size - 1
        for (i in 0 until outLen) {
            val srcPos = i * ratio
            val idx0 = srcPos.toInt().coerceIn(0, maxIdx)
            val idx1 = min(idx0 + 1, maxIdx)
            val frac = srcPos - idx0
            out[i] = input[idx0] + (input[idx1] - input[idx0]) * frac
        }
        return out
    }

    private fun applyRingModulator(
        input: FloatArray,
        sampleRate: Int,
        carrierHz: Float,
        harmonicMix: Float,
        wet: Float
    ): FloatArray {
        val out = FloatArray(input.size)
        val twoPiOverSr = (2.0 * PI) / sampleRate
        val dry = 1f - wet
        for (i in input.indices) {
            val phase = i * twoPiOverSr * carrierHz
            val carrier = (sin(phase) + harmonicMix * sin(phase * 2.0)).toFloat() / (1f + harmonicMix)
            val x = input[i]
            out[i] = x * dry + (x * carrier * 1.45f) * wet
        }
        return out
    }

    private fun applySweptRingMod(
        input: FloatArray,
        sampleRate: Int,
        baseHz: Float,
        sweepDepthHz: Float,
        lfoHz: Float,
        wet: Float
    ): FloatArray {
        val out = FloatArray(input.size)
        val dry = 1f - wet
        var carrierPhase = 0.0
        val twoPiOverSr = (2.0 * PI) / sampleRate
        for (i in input.indices) {
            val lfo = sin(i * twoPiOverSr * lfoHz)
            val instFreq = baseHz + sweepDepthHz * lfo
            carrierPhase += twoPiOverSr * instFreq
            val carrier = sin(carrierPhase).toFloat()
            val x = input[i]
            out[i] = x * dry + (x * carrier * 1.35f) * wet
        }
        return out
    }

    private fun applyMetallicComb(
        input: FloatArray,
        sampleRate: Int,
        delayMs: Float,
        feedback: Float,
        wet: Float
    ): FloatArray {
        val delaySamples = max(16, (sampleRate * delayMs / 1000f).roundToInt())
        val out = FloatArray(input.size)
        val buf = FloatArray(delaySamples)
        var ptr = 0
        val dry = 1f - wet
        for (i in input.indices) {
            val delayed = buf[ptr]
            val x = input[i]
            val next = (x + delayed * feedback).coerceIn(-1.5f, 1.5f)
            buf[ptr] = next
            ptr = (ptr + 1) % delaySamples
            out[i] = x * dry + delayed * wet
        }
        return out
    }

    private fun applyBitGrit(input: FloatArray, levels: Float, wet: Float): FloatArray {
        val out = FloatArray(input.size)
        val dry = 1f - wet
        for (i in input.indices) {
            val x = input[i]
            val q = (x * levels).roundToInt() / levels
            out[i] = x * dry + q * wet
        }
        return out
    }

    private fun applyLfoVibratoChorus(
        input: FloatArray,
        sampleRate: Int,
        lfoHz: Float,
        minDelayMs: Float,
        maxDelayMs: Float,
        wet: Float
    ): FloatArray {
        val minSamp = max(8f, sampleRate * minDelayMs / 1000f)
        val maxSamp = max(minSamp + 8f, sampleRate * maxDelayMs / 1000f)
        val midSamp = (minSamp + maxSamp) * 0.5f
        val depthSamp = (maxSamp - minSamp) * 0.5f
        val ringSize = (maxSamp.toInt() + 16).coerceAtLeast(64)
        val ring = FloatArray(ringSize)
        val out = FloatArray(input.size)
        val twoPiOverSr = (2.0 * PI) / sampleRate
        val dry = 1f - wet
        var writeIdx = 0

        for (i in input.indices) {
            val x = input[i]
            ring[writeIdx] = x
            val delay = midSamp + depthSamp * sin(i * twoPiOverSr * lfoHz).toFloat()
            var readPos = writeIdx - delay
            while (readPos < 0f) readPos += ringSize
            val idx0 = readPos.toInt() % ringSize
            val idx1 = (idx0 + 1) % ringSize
            val frac = readPos - readPos.toInt()
            val delayed = ring[idx0] + (ring[idx1] - ring[idx0]) * frac
            out[i] = x * dry + delayed * wet
            writeIdx = (writeIdx + 1) % ringSize
        }
        return out
    }

    private fun applyMegaphoneDrive(input: FloatArray, drive: Float): FloatArray {
        val out = FloatArray(input.size)
        val normScale = 1f / tanh(drive.toDouble()).toFloat().coerceAtLeast(0.5f)
        for (i in input.indices) {
            val x = input[i] * drive + 0.08f
            val clipped = (tanh(x.toDouble()) - tanh(0.08)).toFloat() * normScale
            out[i] = clipped
        }
        return out
    }

    private fun applyFeedbackEcho(
        input: FloatArray,
        sampleRate: Int,
        delayMs: Float,
        feedback: Float,
        wet: Float
    ): FloatArray {
        val delaySamples = max(64, (sampleRate * delayMs / 1000f).roundToInt())
        val tailSamples = (delaySamples * 3).coerceAtMost(sampleRate)
        val out = FloatArray(input.size + tailSamples)
        val delayBuf = FloatArray(delaySamples)
        var ptr = 0
        var lpState = 0f
        val dampingAlpha = 0.30f

        for (i in out.indices) {
            val dry = if (i < input.size) input[i] else 0f
            val delayed = delayBuf[ptr]
            lpState += dampingAlpha * (delayed - lpState)
            delayBuf[ptr] = (dry + lpState * feedback).coerceIn(-1.4f, 1.4f)
            ptr = (ptr + 1) % delaySamples
            out[i] = dry * 0.88f + lpState * wet
        }
        return out
    }

    private fun applySoftCompressor(
        input: FloatArray,
        sampleRate: Int,
        thresholdDb: Float,
        ratio: Float,
        makeupGain: Float
    ): FloatArray {
        val out = FloatArray(input.size)
        val attackCoeff = exp(-1.0 / (sampleRate * 0.006)).toFloat()
        val releaseCoeff = exp(-1.0 / (sampleRate * 0.090)).toFloat()
        var env = 0f

        for (i in input.indices) {
            val level = abs(input[i])
            env = if (level > env) {
                attackCoeff * env + (1f - attackCoeff) * level
            } else {
                releaseCoeff * env + (1f - releaseCoeff) * level
            }
            val envDb = (20.0 * ln(max(env, 1e-5f).toDouble()) / ln(10.0)).toFloat()
            val gainDb = if (envDb > thresholdDb) {
                (thresholdDb + (envDb - thresholdDb) / ratio) - envDb
            } else {
                0f
            }
            val linearGain = 10.0.pow(gainDb / 20.0).toFloat() * makeupGain
            out[i] = input[i] * linearGain
        }
        return out
    }

    private fun normalizeAndLimit(input: FloatArray): FloatArray {
        var peak = 0f
        for (s in input) {
            if (s.isFinite()) {
                val a = abs(s)
                if (a > peak) peak = a
            }
        }
        val gain = when {
            peak < 1e-4f -> 1f
            peak < 0.72f -> (0.86f / peak).coerceAtMost(3.2f)
            peak > 0.96f -> 0.92f / peak
            else -> 1f
        }
        val out = FloatArray(input.size)
        for (i in input.indices) {
            val raw = if (input[i].isFinite()) input[i] * gain else 0f
            out[i] = if (abs(raw) > 0.85f) {
                (tanh(raw.toDouble()) * 0.98).toFloat()
            } else {
                raw
            }.coerceIn(-0.98f, 0.98f)
        }
        return out
    }

    private data class BiquadCoeffs(
        val b0: Float,
        val b1: Float,
        val b2: Float,
        val a1: Float,
        val a2: Float
    ) {
        companion object {
            fun highPass(sampleRate: Int, freq: Float, q: Float): BiquadCoeffs {
                val w0 = 2.0 * PI * freq.coerceIn(20f, sampleRate * 0.45f) / sampleRate
                val cosW = cos(w0)
                val alpha = sin(w0) / (2.0 * q)
                val a0 = 1.0 + alpha
                return BiquadCoeffs(
                    b0 = ((1.0 + cosW) / 2.0 / a0).toFloat(),
                    b1 = (-(1.0 + cosW) / a0).toFloat(),
                    b2 = ((1.0 + cosW) / 2.0 / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun lowPass(sampleRate: Int, freq: Float, q: Float): BiquadCoeffs {
                val w0 = 2.0 * PI * freq.coerceIn(20f, sampleRate * 0.45f) / sampleRate
                val cosW = cos(w0)
                val alpha = sin(w0) / (2.0 * q)
                val a0 = 1.0 + alpha
                return BiquadCoeffs(
                    b0 = ((1.0 - cosW) / 2.0 / a0).toFloat(),
                    b1 = ((1.0 - cosW) / a0).toFloat(),
                    b2 = ((1.0 - cosW) / 2.0 / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha) / a0).toFloat()
                )
            }

            fun peaking(sampleRate: Int, freq: Float, q: Float, gainDb: Float): BiquadCoeffs {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq.coerceIn(20f, sampleRate * 0.45f) / sampleRate
                val cosW = cos(w0)
                val alpha = sin(w0) / (2.0 * q)
                val a0 = 1.0 + alpha / a
                return BiquadCoeffs(
                    b0 = ((1.0 + alpha * a) / a0).toFloat(),
                    b1 = (-2.0 * cosW / a0).toFloat(),
                    b2 = ((1.0 - alpha * a) / a0).toFloat(),
                    a1 = (-2.0 * cosW / a0).toFloat(),
                    a2 = ((1.0 - alpha / a) / a0).toFloat()
                )
            }

            fun highShelf(sampleRate: Int, freq: Float, gainDb: Float): BiquadCoeffs {
                val a = 10.0.pow(gainDb / 40.0)
                val w0 = 2.0 * PI * freq.coerceIn(20f, sampleRate * 0.45f) / sampleRate
                val cosW = cos(w0)
                val sinW = sin(w0)
                val alpha = sinW / 2.0 * sqrt((a + 1.0 / a) * (1.0 / 0.85 - 1.0) + 2.0)
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                val a0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
                return BiquadCoeffs(
                    b0 = (a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha) / a0).toFloat(),
                    b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW) / a0).toFloat(),
                    b2 = (a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat(),
                    a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW) / a0).toFloat(),
                    a2 = (((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha) / a0).toFloat()
                )
            }
        }
    }

    private fun applyBiquad(input: FloatArray, c: BiquadCoeffs): FloatArray {
        val out = FloatArray(input.size)
        var x1 = 0f
        var x2 = 0f
        var y1 = 0f
        var y2 = 0f
        for (i in input.indices) {
            val x0 = input[i]
            val y0 = c.b0 * x0 + c.b1 * x1 + c.b2 * x2 - c.a1 * y1 - c.a2 * y2
            x2 = x1
            x1 = x0
            y2 = y1
            y1 = if (y0.isFinite()) y0 else 0f
            out[i] = y1
        }
        return out
    }

    fun readWavPcm(wavFile: File): Pair<FloatArray, Int> {
        val bytes = FileInputStream(wavFile).use { it.readBytes() }
        if (bytes.size <= 44) return FloatArray(0) to DEFAULT_SAMPLE_RATE
        val header = ByteBuffer.wrap(bytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        val channels = header.getShort(22).toInt().coerceAtLeast(1)
        val sampleRate = header.getInt(24).coerceIn(8_000, 48_000)

        var dataOffset = 44
        var dataSize = bytes.size - 44
        var pos = 12
        while (pos + 8 <= bytes.size) {
            val chunkId = String(bytes, pos, 4, Charsets.US_ASCII)
            val chunkSize = ByteBuffer.wrap(bytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (chunkId == "data") {
                dataOffset = pos + 8
                dataSize = min(chunkSize.coerceAtLeast(0), bytes.size - dataOffset)
                break
            }
            if (chunkSize <= 0) break
            pos += 8 + chunkSize
        }

        val totalShorts = dataSize / 2
        val frameCount = totalShorts / channels
        val samples = FloatArray(frameCount)
        val dataBuf = ByteBuffer.wrap(bytes, dataOffset, frameCount * channels * 2)
            .order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frameCount) {
            var sum = 0f
            for (ch in 0 until channels) {
                sum += dataBuf.short / 32768f
            }
            samples[i] = sum / channels
        }
        return samples to sampleRate
    }

    fun writeWavPcm(wavFile: File, samples: FloatArray, sampleRate: Int = DEFAULT_SAMPLE_RATE) {
        val pcm16 = floatToPcm16(samples)
        val pcmBytes = pcm16.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + pcmBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmBytes)
        }.array()

        val pcmBuffer = ByteBuffer.allocate(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm16) {
            pcmBuffer.putShort(s)
        }
        wavFile.parentFile?.mkdirs()
        FileOutputStream(wavFile).use { fos ->
            fos.write(header)
            fos.write(pcmBuffer.array())
        }
    }

    private fun floatToPcm16(samples: FloatArray): ShortArray {
        val out = ShortArray(samples.size)
        for (i in samples.indices) {
            val clamped = samples[i].coerceIn(-1f, 1f)
            out[i] = (clamped * 32767f).roundToInt().coerceIn(-32768, 32767).toShort()
        }
        return out
    }

    private fun encodePcm16ToAacM4a(
        pcmSamples: ShortArray,
        sampleRate: Int,
        outputFile: File
    ): Boolean {
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        return try {
            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                sampleRate,
                1
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, 64_000)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()

            val pcmByteBuf = ByteBuffer.allocate(pcmSamples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            for (s in pcmSamples) pcmByteBuf.putShort(s)
            val pcmBytes = pcmByteBuf.array()

            var inputOffset = 0
            var inputDone = false
            var outputDone = false
            var totalSamplesQueued = 0L

            while (!outputDone) {
                if (!inputDone) {
                    val inIndex = codec.dequeueInputBuffer(10_000L)
                    if (inIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inIndex)
                        if (inputBuffer != null) {
                            inputBuffer.clear()
                            val remaining = pcmBytes.size - inputOffset
                            if (remaining <= 0) {
                                val ptsUs = (totalSamplesQueued * 1_000_000L) / sampleRate
                                codec.queueInputBuffer(
                                    inIndex,
                                    0,
                                    0,
                                    ptsUs,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                inputDone = true
                            } else {
                                val chunkBytes = min(remaining, inputBuffer.capacity()) and 0x7FFFFFFE
                                inputBuffer.put(pcmBytes, inputOffset, chunkBytes)
                                val ptsUs = (totalSamplesQueued * 1_000_000L) / sampleRate
                                codec.queueInputBuffer(inIndex, 0, chunkBytes, ptsUs, 0)
                                inputOffset += chunkBytes
                                totalSamplesQueued += (chunkBytes / 2)
                            }
                        }
                    }
                }

                var draining = true
                while (draining) {
                    val outIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            draining = false
                        }
                        outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(codec.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIndex >= 0 -> {
                            val outBuffer = codec.getOutputBuffer(outIndex)
                            val isConfig = (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                            if (!isConfig && bufferInfo.size > 0 && outBuffer != null && muxerStarted && trackIndex >= 0) {
                                outBuffer.position(bufferInfo.offset)
                                outBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuffer, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                outputDone = true
                                draining = false
                            }
                        }
                    }
                }
            }
            muxerStarted
        } catch (e: Exception) {
            Log.w(MOD_TAG, "MediaCodec AAC export failed, falling back to WAV: ${e.message}")
            runCatching { outputFile.delete() }
            false
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }
}
