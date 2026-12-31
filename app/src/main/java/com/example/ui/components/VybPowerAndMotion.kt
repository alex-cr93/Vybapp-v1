package com.example.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Transparent global signal indicating whether continuous/ambient UI animations and inline
 * looping video stickers should actively animate. Automatically turns `false` when the app
 * is paused/backgrounded, when Android Power Saver mode is enabled, or when OS animator scale
 * is disabled — preserving VYB's visual design while cutting idle GPU/CPU drain.
 */
val LocalVybAnimationsActive = compositionLocalOf { true }

/**
 * Pure decision helper for whether continuous ambient animations should tick.
 */
internal fun shouldRunVybAmbientAnimations(
    isLifecycleResumed: Boolean,
    isPowerSaveMode: Boolean,
    animatorDurationScale: Float
): Boolean = isLifecycleResumed && !isPowerSaveMode && animatorDurationScale > 0f

/**
 * Observes [Lifecycle.Event.ON_RESUME]/[Lifecycle.Event.ON_PAUSE] together with Android's
 * system Power Saver state and animator duration scale without adding any user-facing toggles.
 */
@Composable
fun rememberVybAnimationsActive(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var isPowerSaveMode by remember(context) {
        mutableStateOf(queryPowerSaveMode(context))
    }
    var animatorScale by remember(context) {
        mutableStateOf(queryAnimatorDurationScale(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isResumed = true
                    isPowerSaveMode = queryPowerSaveMode(context)
                    animatorScale = queryAnimatorDurationScale(context)
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    isResumed = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val powerReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                    isPowerSaveMode = queryPowerSaveMode(context)
                }
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        val receiverRegistered = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(powerReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(powerReceiver, filter)
            }
            true
        }.getOrDefault(false)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (receiverRegistered) {
                runCatching { context.unregisterReceiver(powerReceiver) }
            }
        }
    }

    return shouldRunVybAmbientAnimations(
        isLifecycleResumed = isResumed,
        isPowerSaveMode = isPowerSaveMode,
        animatorDurationScale = animatorScale
    )
}

internal fun queryPowerSaveMode(context: Context): Boolean {
    return runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isPowerSaveMode == true
    }.getOrDefault(false)
}

private fun queryAnimatorDurationScale(context: Context): Float {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }.getOrDefault(1f)
}

/**
 * Lightweight viewport visibility modifier that tracks whether a composable's bounds intersect
 * the active window, allowing off-screen list items to pause animations or video playback.
 */
@Composable
fun Modifier.trackViewportVisibility(
    onVisibleChanged: (Boolean) -> Unit
): Modifier {
    val view = LocalView.current
    var lastVisible by remember { mutableStateOf<Boolean?>(null) }
    return this.onGloballyPositioned { coords ->
        if (!coords.isAttached) {
            if (lastVisible != false) {
                lastVisible = false
                onVisibleChanged(false)
            }
            return@onGloballyPositioned
        }
        val bounds = coords.boundsInWindow()
        val windowW = view.width.toFloat()
        val windowH = view.height.toFloat()
        val visible = if (windowW <= 0f || windowH <= 0f) {
            true
        } else {
            bounds.width > 0f &&
                bounds.height > 0f &&
                bounds.right > 0f &&
                bounds.left < windowW &&
                bounds.bottom > 0f &&
                bounds.top < windowH
        }
        if (lastVisible != visible) {
            lastVisible = visible
            onVisibleChanged(visible)
        }
    }
}
