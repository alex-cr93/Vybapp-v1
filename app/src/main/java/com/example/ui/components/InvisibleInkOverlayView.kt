package com.example.ui.components

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Native Android Custom View that renders a frosted-glass + soft particle overlay
 * for VYB "Tinta invisible" messages.
 *
 * - ACTION_DOWN / ACTION_MOVE: carves a soft circular reveal window (PorterDuff.Mode.CLEAR +
 *   RadialGradient feathering) at exact finger coordinates while claiming touch events from
 *   scrollable ancestors.
 * - ACTION_UP / ACTION_CANCEL: smoothly restores the frosted layer over 250 ms via ValueAnimator.
 * - First appearance: plays a subtle diagonal shimmer sweep once to indicate touchability.
 */
class InvisibleInkOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private data class FrostParticle(
        val nx: Float,
        val ny: Float,
        val radiusDp: Float,
        val baseAlpha: Int,
        val driftPhase: Float,
        val driftAmpDp: Float
    )

    private data class TrailSpot(
        val x: Float,
        val y: Float,
        val strength: Float
    )

    private val density = resources.displayMetrics.density
    private val cornerRadiusPx = 12f * density
    private val baseRevealRadiusPx = 42f * density
    private val boundsRect = RectF()

    private var messageKey: String = ""
    private var isMineBubble: Boolean = false
    private var isDarkTheme: Boolean = true
    private var quickPreviewRevealed: Boolean = false

    private var isTouching: Boolean = false
    private var touchX: Float = -1f
    private var touchY: Float = -1f
    private var revealStrength: Float = 0f
    private var quickPreviewCoverAlpha: Float = 1f
    private var shimmerProgress: Float = -1f
    private var driftPhase: Float = 0f

    private val trailSpots = ArrayList<TrailSpot>(MAX_TRAIL_POINTS)
    private var particles: List<FrostParticle> = emptyList()

    private val veilBasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val frostHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val frostBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 0.9f * density
    }
    private val particlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val clearCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }
    private val featherErasePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }

    private var restoreAnimator: ValueAnimator? = null
    private var shimmerAnimator: ValueAnimator? = null
    private var quickPreviewAnimator: ValueAnimator? = null
    private var driftAnimator: ValueAnimator? = null

    private var cachedWidth: Int = 0
    private var cachedHeight: Int = 0
    private var frostGradientShader: Shader? = null

    init {
        isClickable = true
        isFocusable = true
        contentDescription = "Mensaje con tinta invisible, desliza el dedo para leer"
        setLayerType(LAYER_TYPE_HARDWARE, null)
        regenerateParticles(42)
    }

    fun configure(
        messageId: String,
        isMine: Boolean,
        darkTheme: Boolean,
        previewRevealed: Boolean,
        allowInitialShimmer: Boolean = true
    ) {
        val keyChanged = messageKey != messageId
        val themeChanged = isMineBubble != isMine || isDarkTheme != darkTheme
        messageKey = messageId
        isMineBubble = isMine
        isDarkTheme = darkTheme

        if (keyChanged) {
            regenerateParticles(messageId.hashCode())
            resetTouchImmediate()
        }
        if (themeChanged || keyChanged) {
            updateThemePaints()
            rebuildFrostGradient()
        }

        if (quickPreviewRevealed != previewRevealed) {
            quickPreviewRevealed = previewRevealed
            animateQuickPreview(previewRevealed)
        } else if (keyChanged) {
            quickPreviewRevealed = previewRevealed
            quickPreviewCoverAlpha = if (previewRevealed) 0f else 1f
        }

        if (allowInitialShimmer && messageId.isNotBlank() && !previewRevealed && SHIMMER_SHOWN_IDS.add(messageId)) {
            post { playInitialShimmer() }
        }
        invalidate()
    }

    fun getCurrentRevealStrengthForTest(): Float = revealStrength

    fun isCurrentlyTouchingForTest(): Boolean = isTouching

    private fun regenerateParticles(seed: Int) {
        val rng = Random(seed)
        val list = ArrayList<FrostParticle>(PARTICLE_COUNT)
        for (i in 0 until PARTICLE_COUNT) {
            list += FrostParticle(
                nx = rng.nextFloat(),
                ny = rng.nextFloat(),
                radiusDp = 1.0f + rng.nextFloat() * 1.9f,
                baseAlpha = 44 + rng.nextInt(96),
                driftPhase = rng.nextFloat() * (Math.PI * 2.0).toFloat(),
                driftAmpDp = 1.2f + rng.nextFloat() * 2.4f
            )
        }
        particles = list
    }

    private fun updateThemePaints() {
        when {
            isMineBubble -> {
                // Outgoing blue-violet gradient bubble (both AMOLED dark & light)
                veilBasePaint.color = Color.argb(244, 34, 62, 138)
                frostBorderPaint.color = Color.argb(66, 219, 234, 254)
                particlePaint.color = Color.rgb(224, 242, 254)
            }
            isDarkTheme -> {
                // Incoming bubble on AMOLED Dark
                veilBasePaint.color = Color.argb(246, 24, 32, 48)
                frostBorderPaint.color = Color.argb(56, 148, 163, 184)
                particlePaint.color = Color.rgb(203, 213, 225)
            }
            else -> {
                // Incoming bubble on Light Mode
                veilBasePaint.color = Color.argb(246, 226, 234, 247)
                frostBorderPaint.color = Color.argb(95, 148, 163, 184)
                particlePaint.color = Color.rgb(71, 85, 105)
            }
        }
    }

    private fun rebuildFrostGradient() {
        if (cachedWidth <= 0 || cachedHeight <= 0) {
            frostGradientShader = null
            return
        }
        val colors = when {
            isMineBubble -> intArrayOf(
                Color.argb(72, 191, 219, 254),
                Color.argb(26, 147, 197, 253),
                Color.argb(54, 196, 181, 253)
            )
            isDarkTheme -> intArrayOf(
                Color.argb(46, 148, 163, 184),
                Color.argb(18, 96, 165, 250),
                Color.argb(38, 129, 140, 248)
            )
            else -> intArrayOf(
                Color.argb(110, 255, 255, 255),
                Color.argb(42, 191, 219, 254),
                Color.argb(85, 255, 255, 255)
            )
        }
        frostGradientShader = LinearGradient(
            0f,
            0f,
            cachedWidth.toFloat(),
            cachedHeight.toFloat(),
            colors,
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        frostHighlightPaint.shader = frostGradientShader
    }

    private fun playInitialShimmer() {
        if (!isAttachedToWindow) return
        shimmerAnimator?.cancel()
        shimmerAnimator = ValueAnimator.ofFloat(-0.35f, 1.35f).apply {
            duration = SHIMMER_DURATION_MS
            startDelay = 180L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                shimmerProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    shimmerProgress = -1f
                    invalidate()
                }
            })
            start()
        }
    }

    private fun animateQuickPreview(revealed: Boolean) {
        quickPreviewAnimator?.cancel()
        val target = if (revealed) 0f else 1f
        quickPreviewAnimator = ValueAnimator.ofFloat(quickPreviewCoverAlpha, target).apply {
            duration = 220L
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                quickPreviewCoverAlpha = anim.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun startGentleDrift() {
        if (driftAnimator?.isRunning == true) return
        driftAnimator = ValueAnimator.ofFloat(0f, (Math.PI * 2.0).toFloat()).apply {
            duration = 4600L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.RESTART
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                if (quickPreviewCoverAlpha > 0.02f) {
                    driftPhase = anim.animatedValue as Float
                    invalidate()
                }
            }
            start()
        }
    }

    private fun resetTouchImmediate() {
        restoreAnimator?.cancel()
        isTouching = false
        touchX = -1f
        touchY = -1f
        revealStrength = 0f
        trailSpots.clear()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startGentleDrift()
    }

    override fun onDetachedFromWindow() {
        restoreAnimator?.cancel()
        shimmerAnimator?.cancel()
        quickPreviewAnimator?.cancel()
        driftAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cachedWidth = w
        cachedHeight = h
        boundsRect.set(0f, 0f, w.toFloat(), h.toFloat())
        rebuildFrostGradient()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (quickPreviewRevealed) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                restoreAnimator?.cancel()
                isTouching = true
                touchX = event.x
                touchY = event.y
                revealStrength = 1f
                trailSpots.clear()
                trailSpots.add(TrailSpot(touchX, touchY, 1f))
                invalidate()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isTouching) {
                    parent?.requestDisallowInterceptTouchEvent(true)
                    restoreAnimator?.cancel()
                    isTouching = true
                    revealStrength = 1f
                }
                val newX = event.x
                val newY = event.y
                if (trailSpots.isEmpty() ||
                    hypot(newX - trailSpots.last().x, newY - trailSpots.last().y) >= 8f * density
                ) {
                    // Decay existing trail points softly so recent strokes stay legible briefly
                    for (i in trailSpots.indices) {
                        val spot = trailSpots[i]
                        trailSpots[i] = spot.copy(strength = (spot.strength * 0.84f).coerceAtLeast(0.18f))
                    }
                    if (trailSpots.size >= MAX_TRAIL_POINTS) {
                        trailSpots.removeAt(0)
                    }
                    trailSpots.add(TrailSpot(newX, newY, 1f))
                }
                touchX = newX
                touchY = newY
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (isTouching) {
                    isTouching = false
                    startRestoreFadeAnimation()
                }
                if (event.actionMasked == MotionEvent.ACTION_UP) {
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun startRestoreFadeAnimation() {
        restoreAnimator?.cancel()
        val startVal = revealStrength.coerceIn(0f, 1f)
        restoreAnimator = ValueAnimator.ofFloat(startVal, 0f).apply {
            duration = RESTORE_FADE_DURATION_MS
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                revealStrength = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (!isTouching) {
                        revealStrength = 0f
                        trailSpots.clear()
                        touchX = -1f
                        touchY = -1f
                        invalidate()
                    }
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (quickPreviewCoverAlpha <= 0.01f) return

        val layerAlpha = (quickPreviewCoverAlpha * 255f).toInt().coerceIn(0, 255)
        val saveCount = canvas.saveLayerAlpha(0f, 0f, w, h, layerAlpha)

        // 1. Frosted glass base + subtle frost sheen gradient
        canvas.drawRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, veilBasePaint)
        if (frostGradientShader != null) {
            canvas.drawRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, frostHighlightPaint)
        }

        // 2. Soft drifting frost particles clipped inside the rounded bubble text box
        for (p in particles) {
            val dx = sin(driftPhase + p.driftPhase) * p.driftAmpDp * density
            val dy = cos(driftPhase * 0.85f + p.driftPhase) * p.driftAmpDp * density
            val cx = (p.nx * w + dx).coerceIn(3f * density, max(3f * density, w - 3f * density))
            val cy = (p.ny * h + dy).coerceIn(3f * density, max(3f * density, h - 3f * density))
            val pulse = 0.72f + 0.28f * sin(driftPhase * 1.4f + p.driftPhase)
            particlePaint.alpha = (p.baseAlpha * pulse).toInt().coerceIn(18, 175)
            canvas.drawCircle(cx, cy, p.radiusDp * density, particlePaint)
        }

        // 3. Subtle one-shot diagonal shimmer sweep on first appearance
        if (shimmerProgress in -0.35f..1.35f) {
            val bandWidth = max(w * 0.34f, 44f * density)
            val cx = shimmerProgress * (w + bandWidth) - bandWidth * 0.5f
            val shimmerColor = if (isDarkTheme || isMineBubble) {
                Color.argb(68, 255, 255, 255)
            } else {
                Color.argb(128, 255, 255, 255)
            }
            shimmerPaint.shader = LinearGradient(
                cx - bandWidth * 0.5f,
                0f,
                cx + bandWidth * 0.5f,
                h * 0.6f,
                intArrayOf(Color.TRANSPARENT, shimmerColor, Color.TRANSPARENT),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, shimmerPaint)
        }

        // 4. Delicate glass rim
        canvas.drawRoundRect(boundsRect, cornerRadiusPx, cornerRadiusPx, frostBorderPaint)

        // 5. Real-time circular reveal mask (PorterDuff.Mode.CLEAR core + soft RadialGradient feather)
        if (revealStrength > 0.01f && touchX >= 0f && touchY >= 0f) {
            val dynamicRadius = min(max(baseRevealRadiusPx, min(w, h) * 0.58f), 68f * density)
            val activeRadius = dynamicRadius * (0.45f + 0.55f * revealStrength)

            // Draw trailing reveal strokes first with softer radius
            for (spot in trailSpots) {
                val spotStrength = (spot.strength * revealStrength).coerceIn(0f, 1f)
                if (spotStrength <= 0.04f) continue
                val spotRadius = activeRadius * (0.58f + 0.36f * spotStrength)
                drawFeatheredRevealCircle(canvas, spot.x, spot.y, spotRadius, spotStrength)
            }

            // Draw primary finger lens with crisp CLEAR center when touching + feathered ring
            if (revealStrength > 0.72f) {
                canvas.drawCircle(touchX, touchY, activeRadius * 0.34f, clearCorePaint)
            }
            drawFeatheredRevealCircle(canvas, touchX, touchY, activeRadius, revealStrength)
        }

        canvas.restoreToCount(saveCount)
    }

    private fun drawFeatheredRevealCircle(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        strength: Float
    ) {
        if (radius <= 1f) return
        val centerAlpha = (255f * strength).toInt().coerceIn(0, 255)
        val midAlpha = (210f * strength).toInt().coerceIn(0, 255)
        featherErasePaint.shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                Color.argb(centerAlpha, 0, 0, 0),
                Color.argb(midAlpha, 0, 0, 0),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, radius, featherErasePaint)
    }

    companion object {
        const val RESTORE_FADE_DURATION_MS = 250L
        private const val SHIMMER_DURATION_MS = 950L
        private const val PARTICLE_COUNT = 44
        private const val MAX_TRAIL_POINTS = 10
        private val SHIMMER_SHOWN_IDS: MutableSet<String> =
            Collections.newSetFromMap(ConcurrentHashMap<String, Boolean>())
    }
}
