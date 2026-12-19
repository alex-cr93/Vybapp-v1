package com.example.core

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.ChatRequest
import com.example.data.model.PrivateUser
import com.example.data.repository.ChatRepository
import com.example.ui.viewmodel.ChatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "VybInstantAlertsService"

/**
 * Lightweight on-device foreground service (remoteMessaging) that listens in real time to
 * Firestore for incoming messages, calls, and chat requests while VYB is minimized or the
 * screen is off — delivering instant notifications on the free Firebase Spark plan without
 * requiring Cloud Functions or external push servers.
 */
class VybInstantAlertsService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var activeUid: String? = null
    private var privateUserListener: ListenerRegistration? = null
    private var chatsListener: ListenerRegistration? = null
    private var callsListener: ListenerRegistration? = null
    private var requestsListener: ListenerRegistration? = null

    @Volatile
    private var soundEnabled: Boolean = true

    @Volatile
    private var callAlertsEnabled: Boolean = true

    @Volatile
    private var sinpeAlertsEnabled: Boolean = true

    @Volatile
    private var blockedUids: Set<String> = emptySet()

    private var chatsHydrated: Boolean = false
    private val seenChatTimestamps = mutableMapOf<String, Long>()

    private var requestsHydrated: Boolean = false
    private val seenRequestIds = mutableSetOf<String>()

    private val activeRingingCallIds = mutableSetOf<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PAUSE_FROM_NOTIFICATION -> {
                serviceScope.launch {
                    runCatching {
                        PreferencesStore(applicationContext).setInstantBackgroundAlertsEnabled(false)
                    }
                    stopSelfCleanly()
                }
                return START_NOT_STICKY
            }
            ACTION_STOP -> {
                stopSelfCleanly()
                return START_NOT_STICKY
            }
        }

        if (!promoteToForeground()) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        if (StartupCrashGuard.ensureFirebaseInitialized(applicationContext) !is FirebaseInitStatus.Ready) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (uid.isNullOrBlank() || !NotificationHelper.hasNotificationPermission(applicationContext)) {
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        val prefs = PreferencesStore(applicationContext)
        serviceScope.launch {
            val enabled = runCatching { prefs.isInstantBackgroundAlertsEnabled() }.getOrDefault(true)
            if (!enabled) {
                stopSelfCleanly()
                return@launch
            }
            val (cachedSound, cachedCalls) = runCatching { prefs.getAlertPreferences() }.getOrDefault(true to true)
            soundEnabled = cachedSound
            callAlertsEnabled = cachedCalls
            attachListenersIfNeeded(uid)
        }

        return START_STICKY
    }

    private fun promoteToForeground(): Boolean {
        return runCatching {
            val pauseIntent = Intent(applicationContext, VybInstantAlertsService::class.java).apply {
                action = ACTION_PAUSE_FROM_NOTIFICATION
            }
            val pausePendingIntent = PendingIntent.getService(
                applicationContext,
                NotificationHelper.NOTIFICATION_ID_INSTANT_SERVICE + 1,
                pauseIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationHelper.buildInstantConnectionNotification(
                context = applicationContext,
                pausePendingIntent = pausePendingIntent
            )
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NotificationHelper.NOTIFICATION_ID_INSTANT_SERVICE,
                notification,
                serviceType
            )
            markRunning(true)
            true
        }.onFailure { err ->
            Log.w(TAG, "Unable to enter foreground for instant alerts: ${err.javaClass.simpleName}")
        }.getOrDefault(false)
    }

    @Synchronized
    private fun attachListenersIfNeeded(uid: String) {
        if (activeUid == uid && chatsListener != null && callsListener != null && requestsListener != null) {
            return
        }
        detachListeners()
        activeUid = uid
        chatsHydrated = false
        seenChatTimestamps.clear()
        requestsHydrated = false
        seenRequestIds.clear()
        activeRingingCallIds.clear()

        val db = runCatching {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull() ?: return

        val prefs = PreferencesStore(applicationContext)
        val chatRepo = ChatRepository(applicationContext)

        privateUserListener = db.collection("users_private")
            .document(uid)
            .addSnapshotListener { snap, error ->
                if (error != null || snap == null) return@addSnapshotListener
                val priv = runCatching {
                    snap.toObject(PrivateUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }.getOrNull() ?: return@addSnapshotListener
                soundEnabled = priv.soundEnabled
                callAlertsEnabled = priv.callAlertsEnabled
                sinpeAlertsEnabled = priv.sinpeAlertsEnabled
                blockedUids = priv.blockedUids.toSet()
                serviceScope.launch {
                    runCatching { prefs.setAlertPreferences(priv.soundEnabled, priv.callAlertsEnabled) }
                }
            }

        chatsListener = db.collection("chats")
            .whereArrayContains("participantUids", uid)
            .limit(30)
            .addSnapshotListener { snaps, error ->
                if (error != null || snaps == null) return@addSnapshotListener
                val chats = snaps.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }.filter { uid !in it.hiddenForUids }

                if (!chatsHydrated) {
                    chats.forEach { chat ->
                        val ts = chat.lastMessageAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L
                        if (ts > 0L) seenChatTimestamps[chat.id] = ts
                    }
                    chatsHydrated = true
                    return@addSnapshotListener
                }

                serviceScope.launch {
                    val mutedChatIds = runCatching { prefs.getMutedChatIds() }.getOrDefault(emptySet())
                    val totalUnread = chats.sumOf { chat ->
                        if (chat.id in mutedChatIds) 0L else (chat.unreadCounts[uid] ?: 0L).coerceAtLeast(0L)
                    }.toInt().coerceIn(0, 999)
                    runCatching { prefs.setUnreadBadgeCount(totalUnread) }

                    chats.forEach { chat ->
                        val unread = chat.unreadCounts[uid] ?: 0L
                        val tsMillis = chat.lastMessageAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L
                        val prevTs = seenChatTimestamps[chat.id] ?: 0L
                        if (tsMillis > prevTs) {
                            seenChatTimestamps[chat.id] = tsMillis
                            val senderId = chat.lastMessageSenderId
                            if (unread > 0L && senderId != uid && senderId !in blockedUids) {
                                runCatching { chatRepo.acknowledgeChatDelivered(chat.id) }
                                val isBillSplit = chat.lastMessageText.contains("Dividir cuenta", ignoreCase = true) ||
                                    chat.lastMessageText.contains("Cuenta compartida", ignoreCase = true) ||
                                    chat.lastMessageText.contains("₡")
                                val isBuzz = ChatViewModel.isBuzzPreviewText(chat.lastMessageText)
                                val channelAllowed = if (isBillSplit) sinpeAlertsEnabled && soundEnabled else soundEnabled
                                val allowed = NotificationHelper.shouldNotifyChatMessage(
                                    chatId = chat.id,
                                    mutedChatIds = mutedChatIds,
                                    soundEnabled = channelAllowed,
                                    isAppForeground = ActiveChatTracker.isAppForeground,
                                    activeVisibleChatId = ActiveChatTracker.activeChatId
                                )
                                if (allowed) {
                                    val eventKey = "msg_${chat.id}_$tsMillis"
                                    val isNew = runCatching { prefs.markEventNotifiedIfNew(eventKey) }.getOrDefault(true)
                                    if (isNew) {
                                        val title = ChatViewModel.resolveChatDisplayTitle(chat, uid)
                                        val isGroup = chat.chatType == "group"
                                        val senderDisplayName = senderId?.let { chat.participantNames[it] }
                                            ?.takeIf { it.isNotBlank() }
                                            ?: title
                                        val senderAvatarUrl = senderId?.let { chat.participantAvatars[it] }
                                            ?.takeIf { it.isNotBlank() }
                                            ?: ChatViewModel.resolvePeerAvatar(chat, uid)
                                        val avatarBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                                            context = applicationContext,
                                            avatarUrl = senderAvatarUrl,
                                            displayName = senderDisplayName,
                                            senderUid = senderId
                                        )
                                        val body = when {
                                            isBuzz -> "$title te envió un bip"
                                            else -> chat.lastMessageText.ifBlank { "Tienes un mensaje nuevo" }
                                        }
                                        NotificationHelper.showNotification(
                                            context = applicationContext,
                                            channelType = when {
                                                isBillSplit -> "sinpe"
                                                isBuzz -> "buzz"
                                                else -> "chat"
                                            },
                                            title = title,
                                            body = body,
                                            notificationId = eventKey.hashCode(),
                                            targetChatId = chat.id,
                                            unreadCount = totalUnread.coerceAtLeast(1),
                                            senderAvatarBitmap = avatarBitmap,
                                            senderName = senderDisplayName,
                                            senderUid = senderId,
                                            isGroupConversation = isGroup
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

        callsListener = db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .limit(10)
            .addSnapshotListener { snaps, error ->
                if (error != null || snaps == null) return@addSnapshotListener
                val calls = snaps.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                val currentlyRingingIds = mutableSetOf<String>()
                calls.forEach { call ->
                    val isIncoming = NotificationHelper.isIncomingCallForUser(call, uid)
                    if (isIncoming && call.callerId !in blockedUids) {
                        currentlyRingingIds.add(call.id)
                        val shouldWakeLockscreenOrNotify = !ActiveChatTracker.isAppForeground ||
                            NotificationHelper.isDeviceLockedOrScreenOff(applicationContext)
                        if (callAlertsEnabled && shouldWakeLockscreenOrNotify) {
                            serviceScope.launch {
                                val eventKey = "call_${call.id}"
                                val isNew = runCatching { prefs.markEventNotifiedIfNew(eventKey) }.getOrDefault(true)
                                if (isNew) {
                                    val callerBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                                        context = applicationContext,
                                        avatarUrl = call.callerAvatar,
                                        displayName = call.callerName,
                                        senderUid = call.callerId
                                    )
                                    NotificationHelper.showIncomingCallNotification(
                                        context = applicationContext,
                                        callId = call.id,
                                        callerName = call.callerName,
                                        callerAvatar = call.callerAvatar,
                                        callType = call.callType,
                                        isGroupCall = call.groupCall,
                                        groupTitle = call.groupTitle,
                                        callerAvatarBitmap = callerBitmap
                                    )
                                }
                            }
                        }
                    }
                }
                val endedIds = activeRingingCallIds - currentlyRingingIds
                endedIds.forEach { endedCallId ->
                    NotificationHelper.cancelNotification(applicationContext, endedCallId.hashCode())
                }
                activeRingingCallIds.clear()
                activeRingingCallIds.addAll(currentlyRingingIds)
            }

        requestsListener = db.collection("chat_requests")
            .whereArrayContains("participantUids", uid)
            .limit(20)
            .addSnapshotListener { snaps, error ->
                if (error != null || snaps == null) return@addSnapshotListener
                val requests = snaps.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(ChatRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }.getOrNull()
                }
                if (!requestsHydrated) {
                    requests.forEach { seenRequestIds.add(it.id) }
                    requestsHydrated = true
                    return@addSnapshotListener
                }
                requests.forEach { req ->
                    if (req.id !in seenRequestIds) {
                        seenRequestIds.add(req.id)
                        if (req.toUid == uid && req.status == "pending" && soundEnabled && req.fromUid !in blockedUids) {
                            serviceScope.launch {
                                val eventKey = "req_${req.id}"
                                val isNew = runCatching { prefs.markEventNotifiedIfNew(eventKey) }.getOrDefault(true)
                                if (isNew && !ActiveChatTracker.isAppForeground) {
                                    val reqBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                                        context = applicationContext,
                                        avatarUrl = req.fromAvatarUrl,
                                        displayName = req.fromName,
                                        senderUid = req.fromUid
                                    )
                                    NotificationHelper.showNotification(
                                        context = applicationContext,
                                        channelType = "request",
                                        title = "Nueva solicitud de chat",
                                        body = "${req.fromName} (@${req.fromUsername}) quiere chatear contigo",
                                        notificationId = req.id.hashCode(),
                                        openRequestsTab = true,
                                        senderAvatarBitmap = reqBitmap,
                                        senderName = req.fromName,
                                        senderUid = req.fromUid
                                    )
                                }
                            }
                        }
                    }
                }
            }
    }

    @Synchronized
    private fun detachListeners() {
        runCatching { privateUserListener?.remove() }
        runCatching { chatsListener?.remove() }
        runCatching { callsListener?.remove() }
        runCatching { requestsListener?.remove() }
        privateUserListener = null
        chatsListener = null
        callsListener = null
        requestsListener = null
        activeUid = null
    }

    private fun stopSelfCleanly() {
        detachListeners()
        markRunning(false)
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        stopSelf()
    }

    override fun onDestroy() {
        detachListeners()
        markRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.ACTION_START_INSTANT_ALERTS"
        const val ACTION_STOP = "com.example.ACTION_STOP_INSTANT_ALERTS"
        const val ACTION_PAUSE_FROM_NOTIFICATION = "com.example.ACTION_PAUSE_INSTANT_ALERTS"

        private val _isRunningFlow = MutableStateFlow(false)
        val isRunningFlow: StateFlow<Boolean> = _isRunningFlow.asStateFlow()

        val isRunning: Boolean
            get() = _isRunningFlow.value

        private fun markRunning(running: Boolean) {
            _isRunningFlow.value = running
        }

        fun shouldRunService(
            enabled: Boolean,
            hasAuthenticatedUser: Boolean,
            hasNotificationPermission: Boolean
        ): Boolean = enabled && hasAuthenticatedUser && hasNotificationPermission

        fun syncServiceState(
            context: Context,
            enabled: Boolean,
            isAppInForeground: Boolean
        ) {
            val hasUser = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
            val hasPerm = NotificationHelper.hasNotificationPermission(context)
            if (!shouldRunService(enabled, hasUser, hasPerm)) {
                stop(context)
                return
            }
            // Android 12–17 prohibits calling startForegroundService while already in background.
            if (isAppInForeground) {
                start(context)
            }
        }

        fun start(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                val intent = Intent(appContext, VybInstantAlertsService::class.java).apply {
                    action = ACTION_START
                }
                ContextCompat.startForegroundService(appContext, intent)
            }.onFailure { err ->
                Log.w(TAG, "Deferred instant alerts service start: ${err.javaClass.simpleName}")
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, VybInstantAlertsService::class.java))
            }
            markRunning(false)
        }
    }
}
