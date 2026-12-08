package com.example.ui.components

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator

/**
 * Native Android Custom View for the VYB "Mensaje con llave" padlock micro-animation.
 *
 * Uses Android's native ObjectAnimator + Keyframe / PropertyValuesHolder (zero WebView):
 * - triggerUnlockPop(): exact 3-keyframe unlockPop (scale 1 -> 1.22 -> 0.95 -> 1,
 *   rotation 0° -> -14° -> +8° -> 0° over 450 ms) while flipping from closed to open shackle.
 * - triggerLockedShake(): subtle horizontal shake via ObjectAnimator when tapped while locked.
 */
class LockUnlockAnimatorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val bodyRect = RectF()
    private val shackleRect = RectF()
    private val shacklePath = Path()

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }
    private val shacklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = Color.WHITE
    }
    private val keyholePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.argb(180, 15, 23, 42)
    }

    private var iconTintColor: Int = Color.WHITE
    private var keyholeColor: Int = Color.argb(180, 15, 23, 42)
    private var showOpenShackle: Boolean = false
    private var isReadyPulseEnabled: Boolean = false
    private var lastUnlockTriggerState: Boolean = false
    private var lastShakeNonce: Int = 0

    private var unlockAnimator: ObjectAnimator? = null
    private var shakeAnimator: ObjectAnimator? = null
    private var readyPulseAnimator: ObjectAnimator? = null

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun configure(
        isUnlocking: Boolean,
        isReadyForReceiver: Boolean,
        tintColor: Int,
        badgeBgColor: Int,
        shakeNonce: Int
    ) {
        val visualChanged = iconTintColor != tintColor || keyholeColor != badgeBgColor
        iconTintColor = tintColor
        keyholeColor = badgeBgColor
        bodyPaint.color = iconTintColor
        shacklePaint.color = iconTintColor
        keyholePaint.color = keyholeColor

        if (isUnlocking && !lastUnlockTriggerState) {
            lastUnlockTriggerState = true
            triggerUnlockPop()
        } else if (!isUnlocking && lastUnlockTriggerState) {
            lastUnlockTriggerState = false
            showOpenShackle = false
            resetTransforms()
        }

        if (shakeNonce != lastShakeNonce) {
            lastShakeNonce = shakeNonce
            if (shakeNonce > 0 && !isUnlocking) {
                triggerLockedShake()
            }
        }

        val shouldPulse = isReadyForReceiver && !isUnlocking
        if (isReadyPulseEnabled != shouldPulse) {
            isReadyPulseEnabled = shouldPulse
            if (shouldPulse) {
                startReadyPulse()
            } else {
                stopReadyPulse()
            }
        }

        if (visualChanged) {
            invalidate()
        }
    }

    fun triggerUnlockPop(onCompleted: (() -> Unit)? = null) {
        stopReadyPulse()
        shakeAnimator?.cancel()
        unlockAnimator?.cancel()

        showOpenShackle = true
        invalidate()

        val scaleKf0 = Keyframe.ofFloat(0f, 1f)
        val scaleKf1 = Keyframe.ofFloat(0.40f, 1.22f)
        val scaleKf2 = Keyframe.ofFloat(0.75f, 0.95f)
        val scaleKf3 = Keyframe.ofFloat(1f, 1f)

        val rotKf0 = Keyframe.ofFloat(0f, 0f)
        val rotKf1 = Keyframe.ofFloat(0.40f, -14f)
        val rotKf2 = Keyframe.ofFloat(0.75f, 8f)
        val rotKf3 = Keyframe.ofFloat(1f, 0f)

        val scaleXHolder = PropertyValuesHolder.ofKeyframe(View.SCALE_X, scaleKf0, scaleKf1, scaleKf2, scaleKf3)
        val scaleYHolder = PropertyValuesHolder.ofKeyframe(View.SCALE_Y, scaleKf0, scaleKf1, scaleKf2, scaleKf3)
        val rotHolder = PropertyValuesHolder.ofKeyframe(View.ROTATION, rotKf0, rotKf1, rotKf2, rotKf3)

        unlockAnimator = ObjectAnimator.ofPropertyValuesHolder(
            this,
            scaleXHolder,
            scaleYHolder,
            rotHolder
        ).apply {
            duration = UNLOCK_POP_DURATION_MS
            interpolator = AccelerateDecelerateInterpolator()
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onCompleted?.invoke()
                }
            })
            start()
        }
    }

    fun triggerLockedShake() {
        if (unlockAnimator?.isRunning == true) return
        shakeAnimator?.cancel()
        val d = 5.5f * density
        shakeAnimator = ObjectAnimator.ofFloat(
            this,
            View.TRANSLATION_X,
            0f, -d, d, -d * 0.65f, d * 0.65f, 0f
        ).apply {
            duration = LOCKED_SHAKE_DURATION_MS
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    fun isUnlockAnimRunningForTest(): Boolean = unlockAnimator?.isRunning == true

    fun isUnlockedIconForTest(): Boolean = showOpenShackle

    private fun startReadyPulse() {
        if (!isAttachedToWindow) return
        if (readyPulseAnimator?.isRunning == true) return
        val sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.10f)
        val sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.10f)
        readyPulseAnimator = ObjectAnimator.ofPropertyValuesHolder(this, sx, sy).apply {
            duration = 880L
            repeatCount = ObjectAnimator.INFINITE
            repeatMode = ObjectAnimator.REVERSE
            interpolator = AccelerateDecelerateInterpolator()
            start()
        }
    }

    private fun stopReadyPulse() {
        readyPulseAnimator?.cancel()
        readyPulseAnimator = null
        if (unlockAnimator?.isRunning != true) {
            scaleX = 1f
            scaleY = 1f
        }
    }

    private fun resetTransforms() {
        unlockAnimator?.cancel()
        shakeAnimator?.cancel()
        scaleX = 1f
        scaleY = 1f
        rotation = 0f
        translationX = 0f
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isReadyPulseEnabled && unlockAnimator?.isRunning != true) {
            startReadyPulse()
        }
    }

    override fun onDetachedFromWindow() {
        unlockAnimator?.cancel()
        shakeAnimator?.cancel()
        readyPulseAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        pivotX = w * 0.5f
        pivotY = h * 0.5f
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val side = minOf(w, h)
        val cx = w * 0.5f
        val cy = h * 0.5f

        val strokeW = (side * 0.115f).coerceAtLeast(1.8f * density)
        shacklePaint.strokeWidth = strokeW

        // Padlock body (rounded rectangle)
        val bodyW = side * 0.62f
        val bodyH = side * 0.44f
        val bodyLeft = cx - bodyW * 0.5f
        val bodyTop = cy + side * 0.02f
        val bodyCorner = side * 0.12f
        bodyRect.set(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH)

        // Padlock shackle (closed vs open right leg lifted)
        val shackleW = bodyW * 0.56f
        val shackleLeft = cx - shackleW * 0.5f
        val shackleRight = cx + shackleW * 0.5f
        val archTop = bodyTop - side * 0.34f
        val archBottom = bodyTop + side * 0.04f

        shacklePath.reset()
        if (!showOpenShackle) {
            shacklePath.moveTo(shackleLeft, archBottom)
            shacklePath.lineTo(shackleLeft, archTop + shackleW * 0.5f)
            shackleRect.set(shackleLeft, archTop, shackleRight, archTop + shackleW)
            shacklePath.arcTo(shackleRect, 180f, 180f, false)
            shacklePath.lineTo(shackleRight, archBottom)
        } else {
            // Open shackle shifted slightly up-right with right arm unlocked above body
            val lift = side * 0.11f
            val openLeft = shackleLeft + side * 0.06f
            val openRight = shackleRight + side * 0.06f
            shacklePath.moveTo(openLeft, archBottom)
            shacklePath.lineTo(openLeft, archTop - lift + shackleW * 0.5f)
            shackleRect.set(openLeft, archTop - lift, openRight, archTop - lift + shackleW)
            shacklePath.arcTo(shackleRect, 180f, 180f, false)
            shacklePath.lineTo(openRight, bodyTop - side * 0.11f)
        }

        canvas.drawPath(shacklePath, shacklePaint)
        canvas.drawRoundRect(bodyRect, bodyCorner, bodyCorner, bodyPaint)

        // Keyhole dot + tiny stem
        val keyholeR = side * 0.065f
        val keyholeY = bodyTop + bodyH * 0.44f
        canvas.drawCircle(cx, keyholeY, keyholeR, keyholePaint)
        canvas.drawRoundRect(
            cx - keyholeR * 0.45f,
            keyholeY,
            cx + keyholeR * 0.45f,
            keyholeY + side * 0.12f,
            keyholeR * 0.45f,
            keyholeR * 0.45f,
            keyholePaint
        )
    }

    companion object {
        const val UNLOCK_POP_DURATION_MS = 450L
        const val LOCKED_SHAKE_DURATION_MS = 280L
    }
}
