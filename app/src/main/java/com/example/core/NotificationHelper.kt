package com.example.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.example.MainActivity
import com.example.R
import com.example.data.model.CallSession

data class NotificationNavTarget(
    val targetChatId: String? = null,
    val openRequestsTab: Boolean = false,
    val openCallsTab: Boolean = false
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
    const val CHANNEL_CONNECTION_STATUS = "vyb_connection_status_channel"
    const val NOTIFICATION_ID_INSTANT_SERVICE = 41001

    const val EXTRA_TARGET_CHAT_ID = "vyb_extra_target_chat_id"
    const val EXTRA_OPEN_REQUESTS = "vyb_extra_open_requests"
    const val EXTRA_OPEN_CALLS = "vyb_extra_open_calls"
    const val EXTRA_NOTIFICATION_ID = "vyb_extra_notification_id"
    const val EXTRA_CHAT_TITLE = "vyb_extra_chat_title"
    const val EXTRA_ORIGINAL_BODY = "vyb_extra_original_body"
    const val ACTION_DIRECT_REPLY = "com.example.ACTION_NOTIFICATION_REPLY"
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

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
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
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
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
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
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
                        "Conexión instantánea VYB",
                        NotificationManager.IMPORTANCE_MIN
                    ).apply {
                        description = "Mantiene la recepción instantánea de mensajes, llamadas y solicitudes en segundo plano sin sonido"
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
            .setSmallIcon(R.drawable.ic_vyb_notification)
            .setContentTitle("VYB conectado")
            .setContentText("Escuchando mensajes, llamadas y solicitudes")
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_vyb_notification,
                "Pausar",
                pausePendingIntent
            )
            .build()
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
        unreadCount: Int = 1
    ) {
        if (!hasNotificationPermission(context)) return

        ensureChannels(context)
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
            if (!targetChatId.isNullOrBlank()) {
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
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_vyb_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(category)
            .setPriority(if (isIncomingCall) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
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
                    R.drawable.ic_vyb_notification,
                    "Abrir llamada",
                    pendingIntent
                )
        }

        val supportsQuickReply = !targetChatId.isNullOrBlank() &&
            (channelType == "chat" || channelType == "sinpe" || channelType == "buzz")

        if (supportsQuickReply) {
            val chatId = targetChatId!!
            val mePerson = Person.Builder().setName("Tú").build()
            val peerPerson = Person.Builder().setName(title.ifBlank { "Contacto VYB" }).build()
            val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
                .setConversationTitle(title)
                .addMessage(body, System.currentTimeMillis(), peerPerson)
            builder.setStyle(messagingStyle)

            val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
                .setLabel("Responder...")
                .build()

            val replyIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
                action = ACTION_DIRECT_REPLY
                putExtra(EXTRA_TARGET_CHAT_ID, chatId)
                putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                putExtra(EXTRA_CHAT_TITLE, title)
                putExtra(EXTRA_ORIGINAL_BODY, body)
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
                R.drawable.ic_vyb_notification,
                "Responder",
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(true)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .build()

            builder.addAction(replyAction)
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(body))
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
        failedReason: String? = null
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

        val mePerson = Person.Builder().setName("Tú").build()
        val peerPerson = Person.Builder().setName(chatTitle.ifBlank { "Contacto VYB" }).build()
        val now = System.currentTimeMillis()
        val style = NotificationCompat.MessagingStyle(mePerson)
            .setConversationTitle(chatTitle)
        if (!originalBody.isNullOrBlank()) {
            style.addMessage(originalBody, now - 1000L, peerPerson)
        }
        if (failedReason == null) {
            style.addMessage(replyText, now, mePerson)
        } else {
            style.addMessage(failedReason, now, mePerson)
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_CHAT)
            .setSmallIcon(R.drawable.ic_vyb_notification)
            .setContentTitle(chatTitle)
            .setContentText(failedReason ?: "Tú: $replyText")
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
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
        val openCalls = extraFlagTrue(EXTRA_OPEN_CALLS) ||
            extraFlagTrue("openCalls") ||
            fcmType == "call"

        if (chatId == null && !openRequests && !openCalls) return null
        return NotificationNavTarget(
            targetChatId = chatId,
            openRequestsTab = openRequests,
            openCallsTab = openCalls
        )
    }
}
