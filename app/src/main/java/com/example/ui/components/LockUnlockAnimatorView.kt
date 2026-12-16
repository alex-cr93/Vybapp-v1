package com.example.ui.components

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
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
 * Uses native Android animators (zero WebView):
 * - triggerUnlockPop(): smoothly lifts and slightly rotates the padlock shackle over ~300 ms
 *   accompanied by a refined scale/tilt pop over 450 ms.
 * - triggerLockedShake(): crisp ~250 ms horizontal shake when tapped before unlock time.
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
    private var shackleOpenProgress: Float = 0f
    private var isReadyPulseEnabled: Boolean = false
    private var lastUnlockTriggerState: Boolean = false
    private var lastShakeNonce: Int = 0

    private var unlockAnimator: ObjectAnimator? = null
    private var shackleLiftAnimator: ValueAnimator? = null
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
        val tintLum = (0.299f * Color.red(tintColor) + 0.587f * Color.green(tintColor) + 0.114f * Color.blue(tintColor)) / 255f
        keyholeColor = if (Color.alpha(badgeBgColor) >= 220) {
            badgeBgColor
        } else if (tintLum > 0.55f) {
            Color.argb(235, 15, 23, 42)
        } else {
            Color.argb(235, 248, 250, 252)
        }
        bodyPaint.color = iconTintColor
        shacklePaint.color = iconTintColor
        keyholePaint.color = keyholeColor

        if (isUnlocking && !lastUnlockTriggerState) {
            lastUnlockTriggerState = true
            triggerUnlockPop()
        } else if (!isUnlocking && lastUnlockTriggerState) {
            lastUnlockTriggerState = false
            showOpenShackle = false
            shackleOpenProgress = 0f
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
        shackleLiftAnimator?.cancel()

        showOpenShackle = true
        shackleOpenProgress = 0f
        invalidate()

        // Step 1: Smoothly lift the padlock arch upward with a slight rotational swing (~300 ms)
        shackleLiftAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = SHACKLE_LIFT_DURATION_MS
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { anim ->
                shackleOpenProgress = (anim.animatedValue as Float).coerceIn(0f, 1f)
                invalidate()
            }
            start()
        }

        val scaleKf0 = Keyframe.ofFloat(0f, 1f)
        val scaleKf1 = Keyframe.ofFloat(0.42f, 1.18f)
        val scaleKf2 = Keyframe.ofFloat(0.76f, 0.96f)
        val scaleKf3 = Keyframe.ofFloat(1f, 1f)

        val rotKf0 = Keyframe.ofFloat(0f, 0f)
        val rotKf1 = Keyframe.ofFloat(0.42f, -12f)
        val rotKf2 = Keyframe.ofFloat(0.76f, 6f)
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
                    shackleOpenProgress = 1f
                    invalidate()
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
        val sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.09f)
        val sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.09f)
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
        shackleLiftAnimator?.cancel()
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
        shackleLiftAnimator?.cancel()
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
        val inner = side * 0.78f
        val cx = w * 0.5f
        val cy = h * 0.5f

        val strokeW = (inner * 0.122f).coerceAtLeast(1.75f * density)
        shacklePaint.strokeWidth = strokeW

        // Padlock body (rounded rectangle centered with generous top headroom for shackle lift)
        val bodyW = inner * 0.64f
        val bodyH = inner * 0.46f
        val bodyLeft = cx - bodyW * 0.5f
        val bodyTop = cy + inner * 0.08f
        val bodyCorner = inner * 0.13f
        bodyRect.set(bodyLeft, bodyTop, bodyLeft + bodyW, bodyTop + bodyH)

        // Padlock shackle with smooth upward lift and gentle pivot rotation inside safe bounds
        val shackleW = bodyW * 0.56f
        val shackleLeft = cx - shackleW * 0.5f
        val shackleRight = cx + shackleW * 0.5f
        val archTop = bodyTop - inner * 0.34f
        val archBottom = bodyTop + inner * 0.04f

        val openT = if (showOpenShackle) shackleOpenProgress.coerceIn(0f, 1f) else 0f
        val liftY = inner * 0.13f * openT
        val shiftX = inner * 0.035f * openT
        val rightArmShorten = inner * 0.13f * openT
        val shackleAngleDeg = -15f * openT

        val curLeft = shackleLeft + shiftX
        val curRight = shackleRight + shiftX
        val curTop = archTop - liftY

        shacklePath.reset()
        shacklePath.moveTo(curLeft, archBottom - liftY * 0.35f)
        shacklePath.lineTo(curLeft, curTop + shackleW * 0.5f)
        shackleRect.set(curLeft, curTop, curRight, curTop + shackleW)
        shacklePath.arcTo(shackleRect, 180f, 180f, false)
        shacklePath.lineTo(curRight, archBottom - liftY - rightArmShorten)

        canvas.save()
        if (openT > 0.001f) {
            canvas.rotate(shackleAngleDeg, curLeft, bodyTop)
        }
        canvas.drawPath(shacklePath, shacklePaint)
        canvas.restore()

        canvas.drawRoundRect(bodyRect, bodyCorner, bodyCorner, bodyPaint)

        // Keyhole dot + clean rounded stem
        val keyholeR = inner * 0.072f
        val keyholeY = bodyTop + bodyH * 0.42f
        canvas.drawCircle(cx, keyholeY, keyholeR, keyholePaint)
        canvas.drawRoundRect(
            cx - keyholeR * 0.46f,
            keyholeY,
            cx + keyholeR * 0.46f,
            keyholeY + inner * 0.13f,
            keyholeR * 0.46f,
            keyholeR * 0.46f,
            keyholePaint
        )
    }

    companion object {
        const val SHACKLE_LIFT_DURATION_MS = 300L
        const val UNLOCK_POP_DURATION_MS = 450L
        const val LOCKED_SHAKE_DURATION_MS = 250L
    }
}
