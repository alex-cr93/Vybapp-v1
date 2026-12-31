package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates a deterministic, natural-looking voice amplitude envelope (values in [0.18f, 1.0f])
 * seeded by [seedKey] so every voice note keeps its own crisp, organic vocal silhouette.
 */
internal fun generateVoiceWaveformAmplitudes(
    seedKey: String,
    barCount: Int = 36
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
        val edgeEnvelope = sin(t * PI.toFloat()).coerceAtLeast(0.24f)
        val syllable = 0.52f + 0.32f * sin(t * 12.0f + phrasePhase1) +
            0.20f * sin(t * 25.0f + phrasePhase2)
        val microDetail = 0.66f + nextFloat() * 0.54f
        (edgeEnvelope * syllable * microDetail).coerceIn(0.18f, 1.0f)
    }

    // Gentle 3-tap smoothing for refined, stylized peaks
    return List(safeCount) { i ->
        val prev = raw[(i - 1).coerceAtLeast(0)]
        val curr = raw[i]
        val next = raw[(i + 1).coerceAtMost(safeCount - 1)]
        (prev * 0.18f + curr * 0.64f + next * 0.18f).coerceIn(0.18f, 1.0f)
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
 * Compact, crisp voice-note waveform with fine stylized bars, fluid interpolated playhead sweep,
 * dual-harmonic living motion during playback, and tactile tap/drag scrubbing.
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
    barCount: Int = 36,
    touchHeight: Dp = 30.dp,
    visualHeight: Dp = 19.dp,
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

    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
        label = "vyb_voice_smooth_progress"
    )
    val displayProgress = if (isScrubbing) scrubFraction else animatedProgress

    val playEnergy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "vyb_voice_play_energy"
    )

    val animationsActive = LocalVybAnimationsActive.current
    val wavePhase = if (animationsActive && (isPlaying || playEnergy > 0.01f)) {
        val infiniteTransition = rememberInfiniteTransition(label = "vyb_voice_wave_pulse")
        val phase by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = LinearEasing),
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
                        if (abs(fraction - lastDispatchedSeek) >= 0.02f) {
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
        val minBarHeightPx = (maxBarHeightPx * 0.19f).coerceAtLeast(2.4.dp.toPx())
        val centerY = size.height / 2f

        val slotWidth = size.width / count.toFloat()
        // Finer, sharper stylized pill strokes
        val barWidth = (slotWidth * 0.44f).coerceIn(1.75.dp.toPx(), 2.45.dp.toPx())
        val cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val exactProgressIndex = displayProgress * count.toFloat()

        for (i in 0 until count) {
            val baseAmp = amplitudes[i]
            val distFromHead = abs(i.toFloat() - exactProgressIndex)

            val liveRipple = if (playEnergy > 0.01f) {
                val headFocus = exp((-distFromHead * distFromHead) / 11f)
                val primaryWave = sin(wavePhase + i * 0.48f)
                val harmonicWave = cos(wavePhase * 1.6f - i * 0.29f)
                val fluidMotion = (primaryWave * 0.65f + harmonicWave * 0.35f) *
                    (0.055f + 0.19f * headFocus)
                val headLift = 0.08f * headFocus
                (fluidMotion + headLift) * playEnergy
            } else if (isScrubbing && distFromHead < 1.35f) {
                0.15f * (1f - distFromHead / 1.35f)
            } else {
                0f
            }

            val animatedAmp = (baseAmp + liveRipple).coerceIn(0.16f, 1.0f)
            val barHeight = (minBarHeightPx + (maxBarHeightPx - minBarHeightPx) * animatedAmp)
                .coerceIn(minBarHeightPx, maxBarHeightPx)

            val left = i * slotWidth + (slotWidth - barWidth) / 2f
            val top = centerY - barHeight / 2f

            val barCoverage = (exactProgressIndex - i.toFloat()).coerceIn(0f, 1f)
            val barColor = when {
                barCoverage >= 0.99f -> activeBarColor
                barCoverage <= 0.01f -> inactiveBarColor
                else -> lerp(inactiveBarColor, activeBarColor, barCoverage)
            }

            // Crisp soft halo around the active playhead bar
            if ((playEnergy > 0.05f || isScrubbing) && distFromHead < 0.85f) {
                val glowAlpha = (if (isScrubbing) 0.28f else 0.22f * playEnergy) *
                    (1f - distFromHead / 0.85f)
                drawRoundRect(
                    color = activeBarColor.copy(alpha = glowAlpha),
                    topLeft = Offset(left - 1.25.dp.toPx(), top - 1.75.dp.toPx()),
                    size = Size(barWidth + 2.5.dp.toPx(), barHeight + 3.5.dp.toPx()),
                    cornerRadius = CornerRadius(
                        (barWidth + 2.5.dp.toPx()) / 2f,
                        (barWidth + 2.5.dp.toPx()) / 2f
                    )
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
