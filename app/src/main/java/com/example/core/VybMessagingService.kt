package com.example.core

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.repository.ChatRepository
import com.example.data.repository.UserRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

private const val TAG = "VybMessagingService"

class VybMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        val appContext = applicationContext
        serviceScope.launch {
            val prefs = PreferencesStore(appContext)
            prefs.setFcmToken(token)
            val signedIn = runCatching {
                StartupCrashGuard.ensureFirebaseInitialized(appContext) is FirebaseInitStatus.Ready &&
                    Firebase.auth.currentUser != null
            }.getOrDefault(false)
            if (signedIn) {
                runCatching {
                    UserRepository(appContext).saveFcmToken(token)
                }.onFailure { err ->
                    Log.w(TAG, "Deferred FCM token sync: ${err.localizedMessage}")
                }
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val appContext = applicationContext
        NotificationHelper.ensureChannels(appContext)

        val data = remoteMessage.data
        val notif = remoteMessage.notification
        val rawType = (data["channelType"] ?: data["type"] ?: "chat").trim().lowercase()
        val callId = data["callId"]?.takeIf { it.isNotBlank() }

        // Silent cancellation push when caller hangs up or callee rejects while app is closed
        if (rawType == "call_cancel" && callId != null) {
            NotificationHelper.cancelIncomingCallNotifications(appContext, callId)
            return
        }

        val channelType = when (rawType) {
            "call", "sinpe", "request", "buzz" -> rawType
            else -> "chat"
        }
        val targetChatId = data["chatId"]?.takeIf { it.isNotBlank() }
        val messageId = data["messageId"]?.takeIf { it.isNotBlank() }
        val openRequests = data["openRequests"] == "true" || channelType == "request"
        val openCalls = data["openCalls"] == "true" || channelType == "call"

        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: notif?.title?.takeIf { it.isNotBlank() }
            ?: data["senderName"]?.takeIf { it.isNotBlank() }
            ?: when {
                rawType == "live_location" -> "Ubicación en tiempo real"
                channelType == "call" -> "Llamada entrante VYB"
                channelType == "sinpe" -> "Cuenta compartida"
                channelType == "request" -> "Nueva solicitud de chat"
                channelType == "buzz" -> "Nuevo bip en VYB"
                else -> "Nuevo mensaje en VYB"
            }

        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: notif?.body?.takeIf { it.isNotBlank() }
            ?: data["text"]?.takeIf { it.isNotBlank() }
            ?: when {
                rawType == "live_location" -> "Compartió su ubicación en tiempo real."
                channelType == "buzz" -> "Te envió un bip"
                channelType == "call" -> "Tienes una llamada entrante en VYB."
                else -> "Tienes un mensaje nuevo en VYB."
            }

        val senderId = data["senderId"]?.takeIf { it.isNotBlank() }
        val currentUid = runCatching {
            if (StartupCrashGuard.ensureFirebaseInitialized(appContext) is FirebaseInitStatus.Ready) {
                Firebase.auth.currentUser?.uid
            } else {
                null
            }
        }.getOrNull()
        if (senderId != null && senderId == currentUid) {
            return
        }

        val eventKey = when {
            channelType == "call" && callId != null -> "call_$callId"
            else -> data["eventId"]?.takeIf { it.isNotBlank() }
                ?: messageId?.let { "msg_${targetChatId.orEmpty()}_$it" }
                ?: "fcm_${remoteMessage.messageId ?: "${channelType}_${targetChatId.orEmpty()}_${remoteMessage.sentTime}_${body.hashCode()}"}"
        }

        runBlocking(Dispatchers.IO) {
            val prefs = PreferencesStore(appContext)
            val mutedChatIds = runCatching {
                withTimeoutOrNull(400L) { prefs.getMutedChatIds() }
            }.getOrNull().orEmpty()
            val (soundEnabled, callAlertsEnabled) = runCatching {
                withTimeoutOrNull(400L) { prefs.getAlertPreferences() }
            }.getOrNull() ?: (true to true)

            val allowedByPrefs = when (channelType) {
                "call" -> callAlertsEnabled
                "request" -> soundEnabled
                else -> NotificationHelper.shouldNotifyChatMessage(
                    chatId = targetChatId,
                    mutedChatIds = mutedChatIds,
                    soundEnabled = soundEnabled,
                    isAppForeground = ActiveChatTracker.isAppForeground,
                    activeVisibleChatId = ActiveChatTracker.activeChatId
                )
            }

            if (allowedByPrefs && NotificationHelper.hasNotificationPermission(appContext)) {
                val shouldNotify = runCatching {
                    withTimeoutOrNull(350L) { prefs.markEventNotifiedIfNew(eventKey) }
                }.getOrNull() ?: true

                if (shouldNotify) {
                    val serverUnread = data["unreadCount"]?.toIntOrNull()?.takeIf { it > 0 }
                    val resolvedUnreadCount = if (channelType == "call") {
                        1
                    } else if (serverUnread != null) {
                        runCatching { withTimeoutOrNull(250L) { prefs.setUnreadBadgeCount(serverUnread) } }
                        serverUnread
                    } else {
                        runCatching { withTimeoutOrNull(250L) { prefs.incrementUnreadBadgeCount() } }
                            .getOrNull() ?: 1
                    }
                    val rawSenderAvatar = data["senderAvatar"]?.takeIf { it.isNotBlank() }
                        ?: data["senderAvatarUrl"]?.takeIf { it.isNotBlank() }
                        ?: data["avatarUrl"]?.takeIf { it.isNotBlank() }
                        ?: notif?.imageUrl?.toString()?.takeIf { it.isNotBlank() }
                    val senderDisplayName = data["senderName"]?.takeIf { it.isNotBlank() } ?: title
                    val isGroup = data["isGroup"] == "true" || data["chatType"] == "group"
                    val avatarBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                        context = appContext,
                        avatarUrl = rawSenderAvatar,
                        displayName = senderDisplayName,
                        senderUid = senderId
                    )
                    if (channelType == "call" && callId != null) {
                        val isVideoCall = data["isVideo"] == "true" ||
                            data["callType"].equals("video", ignoreCase = true)
                        val isGroupCall = data["isGroupCall"] == "true" ||
                            data["groupCall"] == "true"
                        val groupTitle = data["groupTitle"]?.takeIf { it.isNotBlank() }
                        NotificationHelper.showIncomingCallNotification(
                            context = appContext,
                            callId = callId,
                            callerName = senderDisplayName,
                            callerAvatar = rawSenderAvatar,
                            callType = if (isVideoCall) "video" else "voice",
                            isGroupCall = isGroupCall,
                            groupTitle = groupTitle,
                            callerAvatarBitmap = avatarBitmap
                        )
                    } else {
                        NotificationHelper.showNotification(
                            context = appContext,
                            channelType = channelType,
                            title = title,
                            body = body,
                            notificationId = eventKey.hashCode(),
                            targetChatId = targetChatId,
                            openRequestsTab = openRequests,
                            openCallsTab = openCalls,
                            unreadCount = resolvedUnreadCount,
                            senderAvatarBitmap = avatarBitmap,
                            senderName = senderDisplayName,
                            senderUid = senderId,
                            isGroupConversation = isGroup
                        )
                    }
                }
            }
        }

        // Fire-and-forget delivery ACK off the notification hot path so onMessageReceived never blocks on network I/O
        if (targetChatId != null &&
            channelType in setOf("chat", "sinpe", "buzz") &&
            currentUid != null
        ) {
            serviceScope.launch {
                withTimeoutOrNull(3_000L) {
                    runCatching {
                        ChatRepository(appContext).acknowledgeChatDelivered(
                            chatId = targetChatId,
                            messageIds = listOfNotNull(messageId)
                        )
                    }.onFailure { err ->
                        Log.w(TAG, "Push delivery ACK skipped: ${err.localizedMessage}")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

object PushNotificationRegistrar {
    private const val PERIODIC_WORK_NAME = "vyb_bg_push_sync"
    private const val EXPEDITED_WORK_NAME = "vyb_bg_push_immediate"

    suspend fun syncFcmToken(
        context: Context,
        userRepository: UserRepository,
        preferencesStore: PreferencesStore
    ): String? {
        return runCatching {
            val messaging = FirebaseMessaging.getInstance()
            messaging.isAutoInitEnabled = true
            val token = messaging.token.await()
            if (token.isNotBlank()) {
                preferencesStore.setFcmToken(token)
                userRepository.saveFcmToken(token)
                token
            } else {
                null
            }
        }.onFailure { err ->
            Log.w(TAG, "FCM token unavailable yet (enable FCM in Firebase Console if needed): ${err.localizedMessage}")
        }.getOrNull()
    }

    fun scheduleBackgroundSync(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<VybBackgroundNotificationWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
    }

    fun triggerExpeditedSync(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            // Standard WorkRequest avoids IllegalStateException (missing getForegroundInfo)
            // and Android 14+ MissingForegroundServiceTypeException on SystemForegroundService.
            val request = OneTimeWorkRequestBuilder<VybBackgroundNotificationWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    EXPEDITED_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
        }
    }
}
