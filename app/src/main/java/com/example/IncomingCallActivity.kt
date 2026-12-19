package com.example

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.example.core.CallSoundManager
import com.example.core.FirebaseInitStatus
import com.example.core.NotificationHelper
import com.example.core.PreferencesStore
import com.example.core.StartupCrashGuard
import com.example.data.repository.CallRepository
import com.example.ui.components.VybAvatar
import com.example.ui.theme.VYBTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Dedicated full-screen incoming call activity displayed over the lockscreen when a call
 * arrives while the device is locked or the screen is off (handled locally via FullScreenIntent
 * without Cloud Functions).
 */
class IncomingCallActivity : ComponentActivity() {

    private var callId: String = ""
    private var callerName: String = "Contacto VYB"
    private var callerAvatar: String? = null
    private var callType: String = "voice"
    private var isGroupCall: Boolean = false
    private var groupTitle: String? = null
    private var notificationId: Int = 0

    private val callTitleState = mutableStateOf("Llamada entrante")
    private val callSubtitleState = mutableStateOf("Llamada de voz VYB")
    private val isBusyState = mutableStateOf(false)

    private var callDocListener: ListenerRegistration? = null
    private var callSoundManager: CallSoundManager? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        configureLockscreenWindow()
        super.onCreate(savedInstanceState)

        applyCallIntent(intent)
        if (callId.isBlank()) {
            finish()
            return
        }

        acquireBriefScreenWakeLock()
        startRingtoneIfAllowed()
        observeCallCancellation()

        setContent {
            VYBTheme {
                IncomingCallLockscreenContent(
                    callerName = callTitleState.value,
                    callerAvatar = callerAvatar,
                    subtitle = callSubtitleState.value,
                    isVideo = callType == "video",
                    isGroupCall = isGroupCall,
                    isBusy = isBusyState.value,
                    onAccept = { handleAcceptCall() },
                    onDecline = { handleDeclineCall() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyCallIntent(intent)
        observeCallCancellation()
    }

    private fun configureLockscreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    @Suppress("DEPRECATION")
    private fun acquireBriefScreenWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (!pm.isInteractive) {
                wakeLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "vyb:incoming_call_wake"
                ).apply {
                    setReferenceCounted(false)
                    acquire(10_000L)
                }
            }
        }
    }

    private fun applyCallIntent(source: Intent?) {
        callId = source?.getStringExtra(NotificationHelper.EXTRA_CALL_ID).orEmpty().trim()
        callerName = source?.getStringExtra(NotificationHelper.EXTRA_CALLER_NAME)
            ?.takeIf { it.isNotBlank() } ?: "Contacto VYB"
        callerAvatar = source?.getStringExtra(NotificationHelper.EXTRA_CALLER_AVATAR)
            ?.takeIf { it.isNotBlank() }
        callType = source?.getStringExtra(NotificationHelper.EXTRA_CALL_TYPE)
            ?.takeIf { it == "video" } ?: "voice"
        isGroupCall = source?.getBooleanExtra(NotificationHelper.EXTRA_IS_GROUP_CALL, false) == true
        groupTitle = source?.getStringExtra(NotificationHelper.EXTRA_GROUP_TITLE)
            ?.takeIf { it.isNotBlank() }
        notificationId = source?.getIntExtra(
            NotificationHelper.EXTRA_NOTIFICATION_ID,
            callId.hashCode()
        ) ?: callId.hashCode()

        callTitleState.value = if (isGroupCall) {
            groupTitle ?: "Llamada grupal · $callerName"
        } else {
            callerName
        }
        callSubtitleState.value = when {
            isGroupCall && callType == "video" -> "Videollamada grupal VYB · $callerName"
            isGroupCall -> "Llamada grupal VYB · $callerName"
            callType == "video" -> "Videollamada entrante VYB"
            else -> "Llamada de voz entrante VYB"
        }
    }

    private fun startRingtoneIfAllowed() {
        lifecycleScope.launch {
            val (soundOk, callAlertsOk) = runCatching {
                PreferencesStore(applicationContext).getAlertPreferences()
            }.getOrDefault(true to true)
            if (soundOk && callAlertsOk && !isFinishing && !isDestroyed) {
                callSoundManager = CallSoundManager(applicationContext).also { mgr ->
                    mgr.startIncomingRingtone(allowSound = true, allowVibrate = true)
                }
            }
        }
    }

    private fun observeCallCancellation() {
        runCatching { callDocListener?.remove() }
        callDocListener = null
        if (callId.isBlank()) return
        if (StartupCrashGuard.ensureFirebaseInitialized(applicationContext) !is FirebaseInitStatus.Ready) {
            return
        }
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull().orEmpty()
        runCatching {
            val dbId = getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            callDocListener = db.collection("calls").document(callId)
                .addSnapshotListener { snap, error ->
                    if (error != null) return@addSnapshotListener
                    if (snap == null || !snap.exists()) {
                        dismissAndFinish()
                        return@addSnapshotListener
                    }
                    val status = snap.getString("status").orEmpty()
                    val declinedUids = (snap.get("declinedUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val activeUids = (snap.get("activeParticipantUids") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val shouldDismiss = status in setOf("ended", "rejected", "missed") ||
                        (!isGroupCall && status == "active") ||
                        (uid.isNotBlank() && uid in declinedUids) ||
                        (isGroupCall && uid.isNotBlank() && uid in activeUids)
                    if (shouldDismiss) {
                        dismissAndFinish()
                    }
                }
        }
    }

    private fun handleAcceptCall() {
        if (isBusyState.value) return
        isBusyState.value = true
        stopSoundAndCleanup()
        NotificationHelper.cancelNotification(applicationContext, notificationId)

        val launchMainIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(NotificationHelper.EXTRA_OPEN_CALLS, true)
            putExtra(NotificationHelper.EXTRA_ACCEPT_CALL_ID, callId)
            putExtra(NotificationHelper.EXTRA_CALL_TYPE, callType)
        }

        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && km != null && km.isKeyguardLocked) {
            km.requestDismissKeyguard(
                this,
                object : KeyguardManager.KeyguardDismissCallback() {
                    override fun onDismissSucceeded() {
                        startActivity(launchMainIntent)
                        finish()
                    }

                    override fun onDismissCancelled() {
                        isBusyState.value = false
                    }

                    override fun onDismissError() {
                        startActivity(launchMainIntent)
                        finish()
                    }
                }
            )
        } else {
            startActivity(launchMainIntent)
            finish()
        }
    }

    private fun handleDeclineCall() {
        if (isBusyState.value) return
        isBusyState.value = true
        stopSoundAndCleanup()
        NotificationHelper.cancelNotification(applicationContext, notificationId)
        val targetCallId = callId
        val targetIsGroup = isGroupCall
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching {
                if (StartupCrashGuard.ensureFirebaseInitialized(applicationContext) is FirebaseInitStatus.Ready) {
                    val repo = CallRepository(applicationContext)
                    if (targetIsGroup) {
                        repo.declineGroupCall(targetCallId)
                    } else {
                        repo.updateCallStatus(targetCallId, "rejected", 0L)
                    }
                }
            }
            runOnUiThread {
                finishAndRemoveTaskSafe()
            }
        }
    }

    private fun dismissAndFinish() {
        stopSoundAndCleanup()
        NotificationHelper.cancelNotification(applicationContext, notificationId)
        finishAndRemoveTaskSafe()
    }

    private fun finishAndRemoveTaskSafe() {
        if (!isFinishing && !isDestroyed) {
            runCatching { finishAndRemoveTask() }.onFailure { finish() }
        }
    }

    private fun stopSoundAndCleanup() {
        runCatching { callSoundManager?.stopAll() }
        runCatching { callDocListener?.remove() }
        callDocListener = null
        runCatching {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        stopSoundAndCleanup()
        super.onDestroy()
    }
}

@Composable
private fun IncomingCallLockscreenContent(
    callerName: String,
    callerAvatar: String?,
    subtitle: String,
    isVideo: Boolean,
    isGroupCall: Boolean,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "incoming_call_pulse")
    val outerScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_outer_scale"
    )
    val outerAlpha by pulseTransition.animateFloat(
        initialValue = 0.36f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_outer_alpha"
    )

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0A1024),
            Color(0xFF141B3A),
            Color(0xFF0B0E1D)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag("lockscreen_incoming_call_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top call type pill
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isGroupCall -> Icons.Filled.Groups
                            isVideo -> Icons.Filled.Videocam
                            else -> Icons.Filled.Call
                        },
                        contentDescription = null,
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }

            // Center caller avatar + pulsing rings + name
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(188.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(156.dp)
                            .scale(outerScale)
                            .alpha(outerAlpha)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6))
                    )
                    Box(
                        modifier = Modifier
                            .size(134.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    )
                    VybAvatar(
                        avatarUrl = callerAvatar,
                        displayName = callerName,
                        size = 112.dp
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = callerName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Llamando por VYB...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.74f)
                    )
                }
            }

            // Bottom Accept / Decline circular action buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFEF4444),
                        shadowElevation = 10.dp
                    ) {
                        IconButton(
                            onClick = onDecline,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("lockscreen_call_decline")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "Rechazar llamada",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = "Rechazar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }

                Spacer(Modifier.width(24.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF22C55E),
                        shadowElevation = 10.dp
                    ) {
                        IconButton(
                            onClick = onAccept,
                            enabled = !isBusy,
                            modifier = Modifier
                                .size(72.dp)
                                .testTag("lockscreen_call_accept")
                        ) {
                            Icon(
                                imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                                contentDescription = "Aceptar llamada",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = "Aceptar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}
