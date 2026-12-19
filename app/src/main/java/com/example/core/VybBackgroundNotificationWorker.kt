package com.example.core

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.ChatRequest
import com.example.data.model.PrivateUser
import com.example.ui.viewmodel.ChatViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class VybBackgroundNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!NotificationHelper.hasNotificationPermission(applicationContext)) {
            return Result.success()
        }
        if (StartupCrashGuard.ensureFirebaseInitialized(applicationContext) !is FirebaseInitStatus.Ready) {
            return Result.success()
        }
        val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull() ?: return Result.success()
        val prefs = PreferencesStore(applicationContext)

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)

            val privateSnap = db.collection("users_private").document(uid).get().await()
            val privateUser = privateSnap.toObject(
                PrivateUser::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val soundEnabled = privateUser?.soundEnabled != false
            val callAlertsEnabled = privateUser?.callAlertsEnabled != false
            prefs.setAlertPreferences(soundEnabled = soundEnabled, callAlertsEnabled = callAlertsEnabled)
            val mutedChatIds = prefs.getMutedChatIds()

            // 1. Check unread messages & shared bill splits
            val chatSnaps = db.collection("chats")
                .whereArrayContains("participantUids", uid)
                .limit(25)
                .get()
                .await()

            val chatRepo = com.example.data.repository.ChatRepository(applicationContext)
            val chatsList = chatSnaps.documents.mapNotNull { doc ->
                doc.toObject(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }.filter { uid !in it.hiddenForUids }

            val totalUnreadCount = chatsList.sumOf { chat ->
                if (chat.id in mutedChatIds) 0L else (chat.unreadCounts[uid] ?: 0L).coerceAtLeast(0L)
            }.toInt().coerceIn(0, 999)
            prefs.setUnreadBadgeCount(totalUnreadCount)
            if (totalUnreadCount == 0) {
                NotificationHelper.updateLauncherBadgeCount(applicationContext, 0)
            }

            chatsList.forEach { chat ->
                val unread = chat.unreadCounts[uid] ?: 0L
                val tsMillis = chat.lastMessageAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L
                if (unread > 0L && chat.lastMessageSenderId != uid && tsMillis > 0L) {
                    runCatching { chatRepo.acknowledgeChatDelivered(chat.id) }
                    val isBillSplit = chat.lastMessageText.contains("Dividir cuenta", ignoreCase = true) ||
                        chat.lastMessageText.contains("Cuenta compartida", ignoreCase = true) ||
                        chat.lastMessageText.contains("₡")
                    val isBuzz = ChatViewModel.isBuzzPreviewText(chat.lastMessageText)
                    val allowed = NotificationHelper.shouldNotifyChatMessage(
                        chatId = chat.id,
                        mutedChatIds = mutedChatIds,
                        soundEnabled = soundEnabled,
                        isAppForeground = ActiveChatTracker.isAppForeground,
                        activeVisibleChatId = ActiveChatTracker.activeChatId
                    )
                    if (allowed) {
                        val eventKey = "msg_${chat.id}_$tsMillis"
                        if (prefs.markEventNotifiedIfNew(eventKey)) {
                            val title = ChatViewModel.resolveChatDisplayTitle(chat, uid)
                            val isGroup = chat.chatType == "group"
                            val senderUid = chat.lastMessageSenderId
                            val senderDisplayName = senderUid?.let { chat.participantNames[it] }
                                ?.takeIf { it.isNotBlank() }
                                ?: title
                            val senderAvatarUrl = senderUid?.let { chat.participantAvatars[it] }
                                ?.takeIf { it.isNotBlank() }
                                ?: ChatViewModel.resolvePeerAvatar(chat, uid)
                            val avatarBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                                context = applicationContext,
                                avatarUrl = senderAvatarUrl,
                                displayName = senderDisplayName,
                                senderUid = senderUid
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
                                unreadCount = totalUnreadCount.coerceAtLeast(1),
                                senderAvatarBitmap = avatarBitmap,
                                senderName = senderDisplayName,
                                senderUid = senderUid,
                                isGroupConversation = isGroup
                            )
                        }
                    }
                }
            }

            // 2. Check incoming pending chat requests
            if (soundEnabled) {
                val reqSnaps = db.collection("chat_requests")
                    .whereArrayContains("participantUids", uid)
                    .limit(20)
                    .get()
                    .await()
                reqSnaps.documents.forEach { doc ->
                    val req = doc.toObject(ChatRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@forEach
                    if (req.toUid == uid && req.status == "pending") {
                        val eventKey = "req_${req.id}"
                        if (prefs.markEventNotifiedIfNew(eventKey)) {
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

            // 3. Check incoming ringing direct & group calls
            if (callAlertsEnabled) {
                val callSnaps = db.collection("calls")
                    .whereArrayContains("participantUids", uid)
                    .limit(10)
                    .get()
                    .await()
                callSnaps.documents.forEach { doc ->
                    val call = doc.toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: return@forEach
                    if (NotificationHelper.isIncomingCallForUser(call, uid)) {
                        val eventKey = "call_${call.id}"
                        if (prefs.markEventNotifiedIfNew(eventKey)) {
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

            prefs.setLastBgSyncEpochMs(System.currentTimeMillis())
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
