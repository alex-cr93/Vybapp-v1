package com.example.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.example.R
import com.example.data.model.Chat
import com.example.data.model.PublicUser
import com.example.data.repository.CallRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.FeedRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class NotificationReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            NotificationHelper.ACTION_DECLINE_CALL -> {
                handleDeclineCall(context, intent)
                return
            }
            NotificationHelper.ACTION_DIRECT_REPLY -> Unit
            else -> return
        }
        val replyText = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(NotificationHelper.KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            ?.take(4000)
            ?: return

        val chatId = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_CHAT_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return
        val notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, chatId.hashCode())
        val chatTitle = intent.getStringExtra(NotificationHelper.EXTRA_CHAT_TITLE).orEmpty().ifBlank { "Chat VYB" }
        val originalBody = intent.getStringExtra(NotificationHelper.EXTRA_ORIGINAL_BODY)
        val extraSenderUid = intent.getStringExtra(NotificationHelper.EXTRA_SENDER_UID)?.takeIf { it.isNotBlank() }

        if (replyText.isBlank()) return

        val appContext = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            var resolvedPeerUid: String? = extraSenderUid
            var peerAvatarBitmap: android.graphics.Bitmap? = null
            try {
                val completed = withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    if (StartupCrashGuard.ensureFirebaseInitialized(appContext) !is FirebaseInitStatus.Ready) {
                        NotificationHelper.showRepliedConfirmation(
                            context = appContext,
                            notificationId = notificationId,
                            chatId = chatId,
                            chatTitle = chatTitle,
                            originalBody = originalBody,
                            replyText = replyText,
                            failedReason = "Abre VYB para enviar tu respuesta.",
                            senderAvatarBitmap = null,
                            senderUid = resolvedPeerUid
                        )
                        return@withTimeoutOrNull
                    }

                    val uid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                    if (uid.isNullOrBlank()) {
                        peerAvatarBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                            context = appContext,
                            avatarUrl = null,
                            displayName = chatTitle,
                            senderUid = resolvedPeerUid
                        )
                        NotificationHelper.showRepliedConfirmation(
                            context = appContext,
                            notificationId = notificationId,
                            chatId = chatId,
                            chatTitle = chatTitle,
                            originalBody = originalBody,
                            replyText = replyText,
                            failedReason = "Inicia sesión en VYB para responder.",
                            senderAvatarBitmap = peerAvatarBitmap,
                            senderUid = resolvedPeerUid
                        )
                        return@withTimeoutOrNull
                    }

                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(dbId)
                    val chatSnap = db.collection("chats").document(chatId).get().await()
                    val chat = chatSnap.toObject(Chat::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    val userSnap = db.collection("users_public").document(uid).get().await()
                    val sender = userSnap.toObject(PublicUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PublicUser(userId = uid, displayName = "Usuario VYB", username = "usuario")

                    resolvedPeerUid = extraSenderUid ?: chat?.participantUids?.firstOrNull { it != uid }
                    val peerAvatarUrl = resolvedPeerUid?.let { chat?.participantAvatars?.get(it) }
                    peerAvatarBitmap = NotificationAvatarLoader.loadNotificationAvatarBitmap(
                        context = appContext,
                        avatarUrl = peerAvatarUrl,
                        displayName = chatTitle,
                        senderUid = resolvedPeerUid
                    )

                    if (chat == null || uid !in chat.participantUids) {
                        NotificationHelper.showRepliedConfirmation(
                            context = appContext,
                            notificationId = notificationId,
                            chatId = chatId,
                            chatTitle = chatTitle,
                            originalBody = originalBody,
                            replyText = replyText,
                            failedReason = "Esta conversación ya no está disponible.",
                            senderAvatarBitmap = peerAvatarBitmap,
                            senderUid = resolvedPeerUid
                        )
                        return@withTimeoutOrNull
                    }

                    val chatRepo = ChatRepository(db, FeedRepository(db))
                    val res = chatRepo.sendTextMessage(chat = chat, sender = sender, text = replyText)
                    if (res.isSuccess) {
                        NotificationHelper.showRepliedConfirmation(
                            context = appContext,
                            notificationId = notificationId,
                            chatId = chatId,
                            chatTitle = chatTitle,
                            originalBody = originalBody,
                            replyText = replyText,
                            senderAvatarBitmap = peerAvatarBitmap,
                            senderUid = resolvedPeerUid
                        )
                    } else {
                        NotificationHelper.showRepliedConfirmation(
                            context = appContext,
                            notificationId = notificationId,
                            chatId = chatId,
                            chatTitle = chatTitle,
                            originalBody = originalBody,
                            replyText = replyText,
                            failedReason = "No se pudo enviar la respuesta. Reintenta en la app.",
                            senderAvatarBitmap = peerAvatarBitmap,
                            senderUid = resolvedPeerUid
                        )
                    }
                }
                if (completed == null) {
                    NotificationHelper.showRepliedConfirmation(
                        context = appContext,
                        notificationId = notificationId,
                        chatId = chatId,
                        chatTitle = chatTitle,
                        originalBody = originalBody,
                        replyText = replyText,
                        failedReason = "Tiempo de espera agotado. Reintenta desde VYB.",
                        senderAvatarBitmap = peerAvatarBitmap,
                        senderUid = resolvedPeerUid
                    )
                }
            } catch (_: Exception) {
                NotificationHelper.showRepliedConfirmation(
                    context = appContext,
                    notificationId = notificationId,
                    chatId = chatId,
                    chatTitle = chatTitle,
                    originalBody = originalBody,
                    replyText = replyText,
                    failedReason = "Sin conexión para enviar tu respuesta.",
                    senderAvatarBitmap = peerAvatarBitmap,
                    senderUid = resolvedPeerUid
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun handleDeclineCall(context: Context, intent: Intent) {
        val callId = intent.getStringExtra(NotificationHelper.EXTRA_CALL_ID)
            ?.takeIf { it.isNotBlank() } ?: return
        val isGroup = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_GROUP_CALL, false)
        val notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, callId.hashCode())
        val appContext = context.applicationContext
        NotificationHelper.cancelNotification(appContext, notificationId)
        NotificationHelper.cancelIncomingCallNotifications(appContext, callId)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(BROADCAST_TIMEOUT_MS) {
                    if (StartupCrashGuard.ensureFirebaseInitialized(appContext) is FirebaseInitStatus.Ready) {
                        val repo = CallRepository(appContext)
                        if (isGroup) {
                            repo.declineGroupCall(callId)
                        } else {
                            repo.updateCallStatus(callId, "rejected", 0L)
                        }
                    }
                }
            } catch (_: Exception) {
                // Best-effort decline from notification action
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val BROADCAST_TIMEOUT_MS = 8_500L
    }
}
