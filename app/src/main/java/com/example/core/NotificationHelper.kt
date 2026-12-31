package com.example.core

import android.Manifest
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.IncomingCallActivity
import com.example.MainActivity
import com.example.R
import com.example.data.model.CallSession

data class NotificationNavTarget(
    val targetChatId: String? = null,
    val openRequestsTab: Boolean = false,
    val openCallsTab: Boolean = false,
    val acceptCallId: String? = null,
    val acceptCallIsVideo: Boolean = false
)

object ActiveChatTracker {
    @Volatile
    var isAppForeground: Boolean = false

    @Volatile
    var activeChatId: String? = null
}

object NotificationHelper {
    const val CHANNEL_CHAT = "vyb_messages_channel"
    const val CHANNEL_BUZZ = "vyb_buzz_channel"
    const val CHANNEL_CALL = "vyb_calls_ring_v2_channel"
    const val CHANNEL_SINPE = "vyb_sinpe_channel"
    const val CHANNEL_REQUEST = "vyb_request_channel"
    private const val LEGACY_CHANNEL_CONNECTION_STATUS = "vyb_connection_status_channel"
    const val CHANNEL_CONNECTION_STATUS = "vyb_connection_status_silent_v2"
    const val NOTIFICATION_ID_INSTANT_SERVICE = 41001

    const val EXTRA_TARGET_CHAT_ID = "vyb_extra_target_chat_id"
    const val EXTRA_OPEN_REQUESTS = "vyb_extra_open_requests"
    const val EXTRA_OPEN_CALLS = "vyb_extra_open_calls"
    const val EXTRA_NOTIFICATION_ID = "vyb_extra_notification_id"
    const val EXTRA_CHAT_TITLE = "vyb_extra_chat_title"
    const val EXTRA_ORIGINAL_BODY = "vyb_extra_original_body"
    const val EXTRA_SENDER_UID = "vyb_extra_sender_uid"
    const val EXTRA_CALL_ID = "vyb_extra_call_id"
    const val EXTRA_CALLER_NAME = "vyb_extra_caller_name"
    const val EXTRA_CALLER_AVATAR = "vyb_extra_caller_avatar"
    const val EXTRA_CALL_TYPE = "vyb_extra_call_type"
    const val EXTRA_IS_GROUP_CALL = "vyb_extra_is_group_call"
    const val EXTRA_GROUP_TITLE = "vyb_extra_group_title"
    const val EXTRA_ACCEPT_CALL_ID = "vyb_extra_accept_call_id"
    const val ACTION_DIRECT_REPLY = "com.example.ACTION_NOTIFICATION_REPLY"
    const val ACTION_DECLINE_CALL = "com.example.ACTION_NOTIFICATION_DECLINE_CALL"
    const val KEY_TEXT_REPLY = "vyb_key_text_reply"

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun shouldNotifyChatMessage(
        chatId: String?,
        mutedChatIds: Set<String>,
        soundEnabled: Boolean,
        isAppForeground: Boolean,
        activeVisibleChatId: String?
    ): Boolean {
        if (!soundEnabled) return false
        if (!chatId.isNullOrBlank() && chatId in mutedChatIds) return false
        if (isAppForeground && !chatId.isNullOrBlank() && activeVisibleChatId == chatId) return false
        return true
    }

    fun isIncomingCallForUser(call: CallSession, currentUid: String): Boolean {
        if (currentUid.isBlank()) return false
        return if (call.groupCall) {
            currentUid in call.participantUids &&
                call.callerId != currentUid &&
                currentUid !in call.declinedUids &&
                currentUid !in call.activeParticipantUids &&
                call.status in setOf("ringing", "active")
        } else {
            call.calleeId == currentUid && call.status == "ringing"
        }
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(true)
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val fallbackIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(batteryIntent)
        }.onFailure {
            runCatching { context.startActivity(fallbackIntent) }
        }
    }

    fun isDeviceLockedOrScreenOff(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val screenOff = pm != null && !pm.isInteractive
        val locked = km != null && km.isKeyguardLocked
        return screenOff || locked
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        return runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return true
            nm.canUseFullScreenIntent()
        }.getOrDefault(true)
    }

    fun openFullScreenIntentSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(
                Settings.ACTION_APP_NOTIFICATION_SETTINGS
            ).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { runCatching { context.startActivity(fallback) } }
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            runCatching { nm.deleteNotificationChannel(LEGACY_CHANNEL_CONNECTION_STATUS) }
            val defaultSound = runCatching {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }.getOrNull()
            val callRingtone = runCatching {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }.getOrNull() ?: defaultSound
            val msgAudioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val callAudioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            nm.createNotificationChannels(
                listOf(
                    NotificationChannel(
                        CHANNEL_CHAT,
                        "Mensajes de chat",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Notificaciones push de mensajes directos y grupales"
                        enableLights(true)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 180L, 90L, 180L)
                        setShowBadge(true)
                        if (defaultSound != null) setSound(defaultSound, msgAudioAttrs)
                        lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                    },
                    NotificationChannel(
                        CHANNEL_BUZZ,
                        "Alertas Bip",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Alertas instantáneas tipo Bip en VYB"
                        enableLights(true)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 260L, 80L, 260L, 80L, 320L)
                        setShowBadge(true)
                        if (defaultSound != null) setSound(defaultSound, msgAudioAttrs)
                        lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                    },
                    NotificationChannel(
                        CHANNEL_CALL,
                        "Llamadas entrantes",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Alertas de llamadas de voz y videollamadas VYB en tiempo real"
                        enableLights(true)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 500L, 300L, 500L, 300L, 500L)
                        setShowBadge(true)
                        if (callRingtone != null) setSound(callRingtone, callAudioAttrs)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    },
                    NotificationChannel(
                        CHANNEL_SINPE,
                        "Cuentas compartidas",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Divisiones de cuentas y actualizaciones en tus chats"
                        enableLights(true)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 220L, 100L, 220L)
                        setShowBadge(true)
                        if (defaultSound != null) setSound(defaultSound, msgAudioAttrs)
                        lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                    },
                    NotificationChannel(
                        CHANNEL_REQUEST,
                        "Solicitudes de chat",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Nuevas solicitudes de conexión en VYB"
                        enableLights(true)
                        enableVibration(true)
                        vibrationPattern = longArrayOf(0L, 180L, 90L, 180L)
                        setShowBadge(true)
                        if (defaultSound != null) setSound(defaultSound, msgAudioAttrs)
                        lockscreenVisibility = Notification.VISIBILITY_PRIVATE
                    },
                    NotificationChannel(
                        CHANNEL_CONNECTION_STATUS,
                        "Servicio en segundo plano",
                        NotificationManager.IMPORTANCE_MIN
                    ).apply {
                        description = "Conexión silenciosa para recibir mensajes y llamadas al instante sin iconos en la barra de estado"
                        enableLights(false)
                        enableVibration(false)
                        setSound(null, null)
                        setShowBadge(false)
                        lockscreenVisibility = Notification.VISIBILITY_SECRET
                    }
                )
            )
        }
    }

    fun buildInstantConnectionNotification(
        context: Context,
        pausePendingIntent: PendingIntent
    ): Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID_INSTANT_SERVICE,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_CONNECTION_STATUS)
            .setSmallIcon(R.drawable.ic_stat_vyb)
            .setColor(ContextCompat.getColor(context, R.color.vyb_brand_accent))
            .setContentTitle("VYB")
            .setContentText("Alertas instantáneas activas")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_stat_vyb,
                "Pausar",
                pausePendingIntent
            )
            .build()
    }

    fun buildIncomingCallIntent(
        context: Context,
        callId: String,
        callerName: String,
        callerAvatar: String?,
        callType: String,
        isGroupCall: Boolean,
        groupTitle: String?,
        notificationId: Int = callId.hashCode()
    ): Intent = Intent(context, IncomingCallActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_SINGLE_TOP or
            Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_CALL_ID, callId)
        putExtra(EXTRA_CALLER_NAME, callerName)
        if (!callerAvatar.isNullOrBlank()) {
            putExtra(EXTRA_CALLER_AVATAR, callerAvatar)
        }
        putExtra(EXTRA_CALL_TYPE, callType)
        putExtra(EXTRA_IS_GROUP_CALL, isGroupCall)
        if (!groupTitle.isNullOrBlank()) {
            putExtra(EXTRA_GROUP_TITLE, groupTitle)
        }
        putExtra(EXTRA_NOTIFICATION_ID, notificationId)
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        callerName: String,
        callerAvatar: String? = null,
        callType: String = "voice",
        isGroupCall: Boolean = false,
        groupTitle: String? = null,
        callerAvatarBitmap: Bitmap? = null
    ) {
        if (callId.isBlank() || !hasNotificationPermission(context)) return
        ensureChannels(context)
        val notificationId = callId.hashCode()
        val displayTitle = if (isGroupCall) {
            groupTitle?.takeIf { it.isNotBlank() }?.let { "Llamada grupal: $it" }
                ?: "Llamada grupal de $callerName"
        } else {
            callerName.ifBlank { "Contacto VYB" }
        }
        val displayBody = if (callType == "video") "Videollamada entrante VYB" else "Llamada de voz entrante VYB"
        val resolvedCallerAvatar = callerAvatarBitmap
            ?: NotificationAvatarLoader.createInitialsAvatarBitmap(displayTitle)

        val fullScreenIntent = buildIncomingCallIntent(
            context = context,
            callId = callId,
            callerName = callerName,
            callerAvatar = callerAvatar,
            callType = callType,
            isGroupCall = isGroupCall,
            groupTitle = groupTitle,
            notificationId = notificationId
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            ("fullscreen_call_$callId").hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_CALLS, true)
            putExtra(EXTRA_ACCEPT_CALL_ID, callId)
        }
        val acceptPendingIntent = PendingIntent.getActivity(
            context,
            ("accept_call_$callId").hashCode(),
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
            action = ACTION_DECLINE_CALL
            putExtra(EXTRA_CALL_ID, callId)
            putExtra(EXTRA_IS_GROUP_CALL, isGroupCall)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            ("decline_call_$callId").hashCode(),
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callRingtone = runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) }.getOrNull()
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, CHANNEL_CALL)
            .setSmallIcon(R.drawable.ic_stat_vyb)
            .setLargeIcon(resolvedCallerAvatar)
            .setColor(ContextCompat.getColor(context, R.color.vyb_brand_accent))
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(callRingtone)
            .setVibrate(longArrayOf(0L, 500L, 300L, 500L, 300L, 500L))
            .setOngoing(true)
            .setAutoCancel(true)
            .setTimeoutAfter(60_000L)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(R.drawable.ic_stat_vyb, "Rechazar", declinePendingIntent)
            .addAction(R.drawable.ic_stat_vyb, "Aceptar", acceptPendingIntent)
            .build()
            .apply {
                flags = flags or android.app.Notification.FLAG_INSISTENT
            }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun showNotification(
        context: Context,
        channelType: String,
        title: String,
        body: String,
        notificationId: Int,
        targetChatId: String? = null,
        openRequestsTab: Boolean = false,
        openCallsTab: Boolean = false,
        unreadCount: Int = 1,
        senderAvatarBitmap: Bitmap? = null,
        senderName: String? = null,
        senderUid: String? = null,
        isGroupConversation: Boolean = false,
        redactPreview: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return

        ensureChannels(context)
        val shouldRedact = redactPreview && channelType != "call"
        val effectiveTitle = if (shouldRedact) "VYB" else title
        val effectiveBody = if (shouldRedact) {
            when (channelType) {
                "buzz" -> "Nuevo bip protegido"
                "sinpe" -> "Actualización protegida"
                "request" -> "Nueva solicitud protegida"
                else -> "Nuevo mensaje protegido"
            }
        } else {
            body
        }
        val resolvedPeerName = if (shouldRedact) {
            "VYB"
        } else {
            senderName?.takeIf { it.isNotBlank() }
                ?: effectiveTitle.ifBlank { "Contacto VYB" }
        }
        val resolvedAvatarBitmap = if (shouldRedact) {
            null
        } else {
            senderAvatarBitmap
                ?: NotificationAvatarLoader.createInitialsAvatarBitmap(resolvedPeerName)
        }
        val channelId = when (channelType) {
            "call" -> CHANNEL_CALL
            "sinpe" -> CHANNEL_SINPE
            "request" -> CHANNEL_REQUEST
            "buzz" -> CHANNEL_BUZZ
            else -> CHANNEL_CHAT
        }
        val category = when (channelType) {
            "call" -> NotificationCompat.CATEGORY_CALL
            else -> NotificationCompat.CATEGORY_MESSAGE
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!shouldRedact && !targetChatId.isNullOrBlank()) {
                putExtra(EXTRA_TARGET_CHAT_ID, targetChatId)
            }
            if (openRequestsTab) {
                putExtra(EXTRA_OPEN_REQUESTS, true)
            }
            if (openCallsTab) {
                putExtra(EXTRA_OPEN_CALLS, true)
            }
        }
        val requestCode = "${channelType}_${targetChatId.orEmpty()}_$notificationId".hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isIncomingCall = channelType == "call"
        val alertSound = if (isIncomingCall) {
            runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) }.getOrNull()
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } else {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val publicLockscreenVersion = if (!isIncomingCall) {
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_stat_vyb)
                .setColor(ContextCompat.getColor(context, R.color.vyb_brand_accent))
                .setContentTitle("VYB")
                .setContentText("Nuevo mensaje protegido")
                .setNumber(unreadCount.coerceAtLeast(1))
                .build()
        } else {
            null
        }
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_vyb)
            .apply {
                if (resolvedAvatarBitmap != null) setLargeIcon(resolvedAvatarBitmap)
                if (publicLockscreenVersion != null) setPublicVersion(publicLockscreenVersion)
            }
            .setColor(ContextCompat.getColor(context, R.color.vyb_brand_accent))
            .setContentTitle(effectiveTitle)
            .setContentText(effectiveBody)
            .setCategory(category)
            .setPriority(if (isIncomingCall) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setVisibility(
                if (isIncomingCall) NotificationCompat.VISIBILITY_PUBLIC
                else NotificationCompat.VISIBILITY_PRIVATE
            )
            .setSound(alertSound)
            .setVibrate(
                when (channelType) {
                    "call" -> longArrayOf(0L, 500L, 300L, 500L, 300L, 500L)
                    "buzz" -> longArrayOf(0L, 260L, 80L, 260L, 80L, 320L)
                    else -> longArrayOf(0L, 180L, 90L, 180L)
                }
            )
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setNumber(unreadCount.coerceAtLeast(1))
            .setBadgeIconType(NotificationCompat.BADGE_ICON_SMALL)
            .setContentIntent(pendingIntent)

        if (isIncomingCall) {
            builder
                .setFullScreenIntent(pendingIntent, true)
                .setTimeoutAfter(45_000L)
                .addAction(
                    R.drawable.ic_stat_vyb,
                    "Abrir llamada",
                    pendingIntent
                )
        }

        val supportsQuickReply = !shouldRedact &&
            !targetChatId.isNullOrBlank() &&
            (channelType == "chat" || channelType == "sinpe" || channelType == "buzz")

        if (supportsQuickReply && resolvedAvatarBitmap != null) {
            val chatId = targetChatId!!
            val mePerson = Person.Builder().setName("Tú").build()
            val peerIcon = IconCompat.createWithBitmap(resolvedAvatarBitmap)
            val peerPerson = Person.Builder()
                .setName(resolvedPeerName)
                .apply {
                    if (!senderUid.isNullOrBlank()) setKey(senderUid)
                }
                .setIcon(peerIcon)
                .build()
            val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            messagingStyle.isGroupConversation = isGroupConversation
            if (isGroupConversation && effectiveTitle.isNotBlank()) {
                messagingStyle.conversationTitle = effectiveTitle
            }
            messagingStyle.addMessage(effectiveBody, System.currentTimeMillis(), peerPerson)
            builder.setStyle(messagingStyle)

            val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
                .setLabel("Responder...")
                .build()

            val replyIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
                action = ACTION_DIRECT_REPLY
                putExtra(EXTRA_TARGET_CHAT_ID, chatId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_CHAT_TITLE, effectiveTitle)
                putExtra(EXTRA_ORIGINAL_BODY, effectiveBody)
                if (!senderUid.isNullOrBlank()) {
                    putExtra(EXTRA_SENDER_UID, senderUid)
                }
            }
            val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
            val replyPendingIntent = PendingIntent.getBroadcast(
                context,
                ("reply_${chatId}_$notificationId").hashCode(),
                replyIntent,
                replyFlags
            )

            val replyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_stat_vyb,
                "Responder",
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(true)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .build()

            builder.addAction(replyAction)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(effectiveBody))
        }

        val chatTag = targetChatId?.takeIf { it.isNotBlank() }?.let { "chat_$it" }
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            if (chatTag != null) {
                nm.notify(chatTag, notificationId, builder.build())
            } else {
                nm.notify(notificationId, builder.build())
            }
        }
        if (channelType != "call") {
            updateLauncherBadgeCount(context, unreadCount.coerceAtLeast(1))
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(notificationId)
        }
    }

    fun cancelIncomingCallNotifications(context: Context, callId: String) {
        if (callId.isBlank()) return
        cancelNotification(context, callId.hashCode())
        cancelNotification(context, "call_$callId".hashCode())
        cancelNotificationsByTag(context, "call_$callId")
    }

    fun cancelNotificationsByTag(context: Context, tag: String) {
        if (tag.isBlank()) return
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            nm.activeNotifications
                .filter { it.tag == tag }
                .forEach { nm.cancel(it.tag, it.id) }
        }
    }

    fun cancelNotificationsForChat(context: Context, chatId: String) {
        if (chatId.isBlank()) return
        val expectedTag = "chat_$chatId"
        cancelNotificationsByTag(context, expectedTag)
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            nm.cancel(chatId.hashCode())
        }
    }

    /**
     * Synchronizes the numeric unread badge on the external launcher icon across
     * standard Android 8+ NotificationManager badges and major OEM launchers
     * (Samsung, Xiaomi, Sony, LG, HTC). Clears chat notifications when count == 0.
     */
    fun updateLauncherBadgeCount(context: Context, unreadCount: Int) {
        val safeCount = unreadCount.coerceIn(0, 999)
        val appContext = context.applicationContext
        val packageName = appContext.packageName
        val launcherClass = MainActivity::class.java.name

        if (safeCount == 0) {
            runCatching {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.activeNotifications
                    ?.filter { statusBarNotif ->
                        val ch = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            statusBarNotif.notification.channelId
                        } else {
                            null
                        }
                        ch == CHANNEL_CHAT || ch == CHANNEL_BUZZ || ch == CHANNEL_SINPE || ch == CHANNEL_REQUEST
                    }
                    ?.forEach { nm.cancel(it.tag, it.id) }
            }
        }

        // Standard OEM launcher badge broadcast (Samsung / LG / generic launchers)
        runCatching {
            val badgeIntent = Intent("android.intent.action.BADGE_COUNT_UPDATE").apply {
                putExtra("badge_count", safeCount)
                putExtra("badge_count_package_name", packageName)
                putExtra("badge_count_class_name", launcherClass)
            }
            appContext.sendBroadcast(badgeIntent)
        }
        // Sony / Xperia / compatible launchers
        runCatching {
            val sonyIntent = Intent("com.sonyericsson.home.action.UPDATE_BADGE").apply {
                putExtra("com.sonyericsson.home.intent.extra.badge.PACKAGE_NAME", packageName)
                putExtra("com.sonyericsson.home.intent.extra.badge.ACTIVITY_NAME", launcherClass)
                putExtra("com.sonyericsson.home.intent.extra.badge.MESSAGE", if (safeCount > 0) safeCount.toString() else "")
                putExtra("com.sonyericsson.home.intent.extra.badge.SHOW_MESSAGE", safeCount > 0)
            }
            appContext.sendBroadcast(sonyIntent)
        }
    }

    fun showRepliedConfirmation(
        context: Context,
        notificationId: Int,
        chatId: String,
        chatTitle: String,
        originalBody: String?,
        replyText: String,
        failedReason: String? = null,
        senderAvatarBitmap: Bitmap? = null,
        senderUid: String? = null
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_CHAT_ID, chatId)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            ("open_${chatId}_$notificationId").hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val peerName = chatTitle.ifBlank { "Contacto VYB" }
        val resolvedAvatarBitmap = senderAvatarBitmap
            ?: NotificationAvatarLoader.createInitialsAvatarBitmap(peerName)
        val peerIcon = IconCompat.createWithBitmap(resolvedAvatarBitmap)

        val mePerson = Person.Builder().setName("Tú").build()
        val peerPerson = Person.Builder()
            .setName(peerName)
            .apply {
                if (!senderUid.isNullOrBlank()) setKey(senderUid)
            }
            .setIcon(peerIcon)
            .build()
        val now = System.currentTimeMillis()
        val style = NotificationCompat.MessagingStyle(mePerson)
        if (!originalBody.isNullOrBlank()) {
            style.addMessage(originalBody, now - 1000L, peerPerson)
        }
        if (failedReason == null) {
            style.addMessage(replyText, now, mePerson)
        } else {
            style.addMessage(failedReason, now, mePerson)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_stat_vyb)
            .setLargeIcon(resolvedAvatarBitmap)
            .setColor(ContextCompat.getColor(context, R.color.vyb_brand_accent))
            .setContentTitle(chatTitle)
            .setContentText(failedReason ?: "Tú: $replyText")
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        val chatTag = chatId.takeIf { it.isNotBlank() }?.let { "chat_$it" }
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            if (chatTag != null) {
                nm.notify(chatTag, notificationId, notification)
            } else {
                nm.notify(notificationId, notification)
            }
        }
    }

    fun extractNavTarget(intent: Intent?): NotificationNavTarget? {
        if (intent == null) return null
        val extras = intent.extras
        val chatId = intent.getStringExtra(EXTRA_TARGET_CHAT_ID)?.takeIf { it.isNotBlank() }
            ?: intent.getStringExtra("chatId")?.takeIf { it.isNotBlank() }
            ?: extras?.getString("chatId")?.takeIf { it.isNotBlank() }
        val fcmType = (intent.getStringExtra("channelType")
            ?: intent.getStringExtra("type")
            ?: extras?.getString("channelType")
            ?: extras?.getString("type"))
            ?.trim()
            ?.lowercase()

        fun extraFlagTrue(key: String): Boolean {
            if (intent.getBooleanExtra(key, false)) return true
            val strVal = intent.getStringExtra(key) ?: extras?.getString(key)
            return strVal.equals("true", ignoreCase = true)
        }

        val openRequests = extraFlagTrue(EXTRA_OPEN_REQUESTS) ||
            extraFlagTrue("openRequests") ||
            fcmType == "request"
        val acceptCallId = intent.getStringExtra(EXTRA_ACCEPT_CALL_ID)?.takeIf { it.isNotBlank() }
        val acceptCallIsVideo = intent.getStringExtra(EXTRA_CALL_TYPE).equals("video", ignoreCase = true)
        val openCalls = extraFlagTrue(EXTRA_OPEN_CALLS) ||
            extraFlagTrue("openCalls") ||
            fcmType == "call" ||
            acceptCallId != null

        if (chatId == null && !openRequests && !openCalls) return null
        return NotificationNavTarget(
            targetChatId = chatId,
            openRequestsTab = openRequests,
            openCallsTab = openCalls,
            acceptCallId = acceptCallId,
            acceptCallIsVideo = acceptCallIsVideo
        )
    }
}
