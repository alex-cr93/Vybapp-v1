package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates a deterministic, natural-looking voice amplitude envelope (values in [0.18f, 1.0f])
 * seeded by [seedKey] so every voice note keeps its own realistic vocal silhouette.
 */
internal fun generateVoiceWaveformAmplitudes(
    seedKey: String,
    barCount: Int = 34
): List<Float> {
    val safeCount = barCount.coerceIn(8, 72)
    var state = seedKey.hashCode().toLong() * 6364136223846793005L + 1442695040888963407L
    fun nextFloat(): Float {
        state = state * 6364136223846793005L + 1442695040888963407L
        val bits = ((state ushr 33) and 0x7FFFFFFFL).toFloat()
        return bits / 0x7FFFFFFFL.toFloat()
    }

    val phrasePhase1 = nextFloat() * 2f * PI.toFloat()
    val phrasePhase2 = nextFloat() * 2f * PI.toFloat()
    val raw = FloatArray(safeCount) { i ->
        val t = if (safeCount > 1) i.toFloat() / (safeCount - 1) else 0.5f
        // Soft start/end taper like real speech onset and release
        val edgeEnvelope = sin(t * PI.toFloat()).coerceAtLeast(0.28f)
        // Multi-syllable modulation
        val syllable = 0.55f + 0.30f * sin(t * 11.5f + phrasePhase1) +
            0.18f * sin(t * 23.0f + phrasePhase2)
        val microJitter = 0.72f + nextFloat() * 0.48f
        (edgeEnvelope * syllable * microJitter).coerceIn(0.18f, 1.0f)
    }

    // Light 3-tap smoothing so neighboring bars curve organically without harsh noise
    return List(safeCount) { i ->
        val prev = raw[(i - 1).coerceAtLeast(0)]
        val curr = raw[i]
        val next = raw[(i + 1).coerceAtMost(safeCount - 1)]
        (prev * 0.22f + curr * 0.56f + next * 0.22f).coerceIn(0.18f, 1.0f)
    }
}

/**
 * Converts a horizontal touch coordinate into a normalized [0f, 1f] seek fraction.
 */
internal fun computeWaveformSeekFraction(touchX: Float, widthPx: Float): Float {
    if (widthPx <= 0f) return 0f
    return (touchX / widthPx).coerceIn(0f, 1f)
}

/**
 * Interactive, organic voice-note waveform with live animated playback ripple
 * and tactile tap/drag scrubbing. Keeps a 48dp minimum touch target for accessibility.
 */
@Composable
fun VoiceNoteWaveform(
    seedKey: String,
    progress: Float,
    isPlaying: Boolean,
    activeBarColor: Color,
    inactiveBarColor: Color,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 32,
    touchHeight: Dp = 48.dp,
    visualHeight: Dp = 26.dp,
    enabled: Boolean = true
) {
    val amplitudes = remember(seedKey, barCount) {
        generateVoiceWaveformAmplitudes(seedKey = seedKey, barCount = barCount)
    }
    var isScrubbing by remember(seedKey) { mutableStateOf(false) }
    var scrubFraction by remember(seedKey) { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }
    var lastDispatchedSeek by remember(seedKey) { mutableFloatStateOf(-1f) }
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestEnabled by rememberUpdatedState(enabled)

    val displayProgress = if (isScrubbing) scrubFraction else progress.coerceIn(0f, 1f)

    val wavePhase = if (isPlaying) {
        val infiniteTransition = rememberInfiniteTransition(label = "vyb_voice_wave_pulse")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vyb_voice_wave_phase"
        )
        phase
    } else {
        0f
    }

    val percentLabel = (displayProgress * 100f).roundToInt().coerceIn(0, 100)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(touchHeight)
            .semantics {
                contentDescription = "Forma de onda de nota de voz, $percentLabel por ciento reproducido. Toca o desliza para adelantar o retroceder."
            }
            .pointerInput(seedKey, enabled) {
                if (!latestEnabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = computeWaveformSeekFraction(offset.x, size.width.toFloat())
                    scrubFraction = fraction
                    latestOnSeek(fraction)
                }
            }
            .pointerInput(seedKey, enabled) {
                if (!latestEnabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        isScrubbing = true
                        val fraction = computeWaveformSeekFraction(startOffset.x, size.width.toFloat())
                        scrubFraction = fraction
                        lastDispatchedSeek = fraction
                        latestOnSeek(fraction)
                    },
                    onDragEnd = {
                        isScrubbing = false
                        latestOnSeek(scrubFraction)
                    },
                    onDragCancel = {
                        isScrubbing = false
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = computeWaveformSeekFraction(change.position.x, size.width.toFloat())
                        scrubFraction = fraction
                        if (abs(fraction - lastDispatchedSeek) >= 0.025f) {
                            lastDispatchedSeek = fraction
                            latestOnSeek(fraction)
                        }
                    }
                )
            }
    ) {
        val count = amplitudes.size
        if (count <= 0 || size.width <= 0f || size.height <= 0f) return@Canvas

        val maxBarHeightPx = visualHeight.toPx().coerceAtMost(size.height)
        val minBarHeightPx = (maxBarHeightPx * 0.22f).coerceAtLeast(3.dp.toPx())
        val centerY = size.height / 2f

        val slotWidth = size.width / count.toFloat()
        val barWidth = (slotWidth * 0.56f).coerceIn(2.dp.toPx(), 4.2.dp.toPx())
        val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val exactProgressIndex = displayProgress * count.toFloat()

        for (i in 0 until count) {
            val baseAmp = amplitudes[i]
            val distFromHead = abs(i.toFloat() - exactProgressIndex)

            // Subtle living vocal pulse concentrated near the active playhead while playing
            val liveRipple = if (isPlaying) {
                val headInfluence = exp((-distFromHead * distFromHead) / 14f)
                val gentleWave = sin(wavePhase + i * 0.58f) * (0.06f + 0.16f * headInfluence)
                gentleWave
            } else if (isScrubbing && distFromHead < 1.2f) {
                0.14f
            } else {
                0f
            }

            val animatedAmp = (baseAmp + liveRipple).coerceIn(0.18f, 1.0f)
            val barHeight = (minBarHeightPx + (maxBarHeightPx - minBarHeightPx) * animatedAmp)
                .coerceIn(minBarHeightPx, maxBarHeightPx)

            val left = i * slotWidth + (slotWidth - barWidth) / 2f
            val top = centerY - barHeight / 2f

            val barCoverage = (exactProgressIndex - i.toFloat()).coerceIn(0f, 1f)
            val barColor = when {
                barCoverage >= 0.99f -> activeBarColor
                barCoverage <= 0.01f -> inactiveBarColor
                else -> androidx.compose.ui.graphics.lerp(inactiveBarColor, activeBarColor, barCoverage)
            }

            // Soft highlight behind the active playhead bar while playing or scrubbing
            if ((isPlaying || isScrubbing) && distFromHead < 0.75f) {
                drawRoundRect(
                    color = activeBarColor.copy(alpha = 0.24f),
                    topLeft = Offset(left - 1.5.dp.toPx(), top - 2.dp.toPx()),
                    size = Size(barWidth + 3.dp.toPx(), barHeight + 4.dp.toPx()),
                    cornerRadius = CornerRadius((barWidth + 3.dp.toPx()) / 2f, (barWidth + 3.dp.toPx()) / 2f)
                )
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = cornerRadius
            )
        }
    }
}
