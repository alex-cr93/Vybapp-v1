package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    AMOLED("AMOLED")
}

enum class AiModelChoice(
    val modelId: String,
    val fallbackModelId: String,
    val label: String,
    val subtitle: String
) {
    LITE(
        modelId = "gemini-3.5-flash-lite",
        fallbackModelId = "gemini-4-hydrogen",
        label = "Ligero",
        subtitle = "Respuestas rápidas para conversaciones y notas"
    ),
    STANDARD(
        modelId = "gemini-4-hydrogen",
        fallbackModelId = "gemini-3.5-flash-lite",
        label = "Estándar",
        subtitle = "Respuestas más completas para resúmenes y facturas"
    )
}

@Immutable
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    @Immutable
    data class Success<T>(val data: T) : UiState<T>
    @Immutable
    data class Error(val message: String) : UiState<Nothing>
}

object VybConstants {
    val SINPE_BANKS = listOf(
        "BAC Credomatic",
        "BCR (Banco de Costa Rica)",
        "Banco Nacional",
        "Banco Popular",
        "Scotiabank",
        "Davivienda",
        "Promerica",
        "Lafise",
        "BCT",
        "Coopenae",
        "Mucap"
    )

    val QUICK_STATUSES = listOf(
        "Disponible",
        "En foco",
        "En camino",
        "En casa",
        "En clase",
        "Libre hoy"
    )

    const val ASSISTANT_CHAT_ID = "vyb_assistant_local"
    const val MAX_BUZZ_PER_DAY = 3L
    const val MAX_GROUP_LIVE_LOCATION_SHARERS = 15
}

enum class LiveLocationScope(
    val key: String,
    val label: String,
    val shortBadge: String,
    val description: String
) {
    ALL_CHATS(
        key = "all_chats",
        label = "Todos mis chats y grupos",
        shortBadge = "Todos los chats",
        description = "Puedes compartir tu ubicación en vivo directamente en chats individuales y grupos."
    ),
    CONTACTS_ONLY(
        key = "contacts_only",
        label = "Solo contactos guardados",
        shortBadge = "Solo contactos",
        description = "Permite compartir ubicación en vivo en chats directos con tus contactos o grupos con confirmación."
    ),
    ASK_EACH_TIME(
        key = "ask_each_time",
        label = "Preguntar cada vez",
        shortBadge = "Preguntar antes",
        description = "Muestra una confirmación de privacidad y duración antes de transmitir tu GPS en vivo."
    ),
    NOBODY(
        key = "nobody",
        label = "Desactivado (Nadie)",
        shortBadge = "Oculto",
        description = "Bloquea la transmisión de ubicación en tiempo real; solo tú puedes activarla cambiando este ajuste."
    );

    companion object {
        fun fromKey(raw: String?): LiveLocationScope =
            entries.firstOrNull { it.key == raw } ?: CONTACTS_ONLY
    }
}

enum class SinpeVisibility(
    val key: String,
    val label: String,
    val shortBadge: String,
    val description: String
) {
    CONTACTS_ONLY(
        key = "contacts_only",
        label = "Solo contactos aceptados",
        shortBadge = "Solo contactos",
        description = "Tu banco y número SINPE solo son visibles para contactos guardados o solicitudes aceptadas."
    ),
    EVERYONE(
        key = "everyone",
        label = "Todos en VYB",
        shortBadge = "Público",
        description = "Cualquier usuario que te busque en el directorio podrá ver tu banco y número SINPE."
    ),
    HIDDEN(
        key = "hidden",
        label = "Oculto",
        shortBadge = "Oculto",
        description = "Nadie verá tu banco ni tu teléfono SINPE en tu perfil o directorio; solo cuando envíes un cobro."
    );

    companion object {
        fun fromKey(raw: String?): SinpeVisibility =
            entries.firstOrNull { it.key == raw } ?: CONTACTS_ONLY
    }
}

enum class PrivacyVisibility(
    val key: String,
    val label: String
) {
    EVERYONE("everyone", "Todos"),
    CONTACTS("contacts", "Solo contactos"),
    NOBODY("nobody", "Nadie");

    companion object {
        fun fromKey(raw: String?, fallback: PrivacyVisibility = EVERYONE): PrivacyVisibility =
            entries.firstOrNull { it.key == raw } ?: fallback
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class PublicUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val coverPhotoUrl: String? = null,
    val coverVideoMediaId: String? = null,
    val profileBackgroundPreset: String? = null,
    val profileBackgroundUrl: String? = null,
    val profileGradientPreset: String? = null,
    val quickStatus: String = "Disponible",
    val locationLabel: String? = null,
    val bio: String? = null,
    val sinpeBank: String = "",
    val sinpeVisibility: String = SinpeVisibility.CONTACTS_ONLY.key,
    val verified: Boolean = false,
    val postsCount: Long = 0L,
    val isOnline: Boolean? = null,
    val lastSeenAt: Timestamp? = null,
    val presenceVisible: Boolean? = null,
    val lastSeenVisibility: String? = null,
    val onlineStatusVisibility: String? = null,
    val storiesVisibility: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String? = null,
    val phone: String? = null,
    val phoneNumber: String? = null,
    val linkedProviders: List<String> = emptyList(),
    val sinpeBank: String = "",
    val sinpeVisibility: String = SinpeVisibility.HIDDEN.key,
    val blockedUids: List<String> = emptyList(),
    val blockedPhones: List<String> = emptyList(),
    val liveLocationScope: String = LiveLocationScope.CONTACTS_ONLY.key,
    val liveLocationDurationMin: Long = 60L,
    val liveLocationShowDistance: Boolean = true,
    val readReceipts: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val lastSeenVisibility: String = PrivacyVisibility.EVERYONE.key,
    val onlineStatusVisibility: String = PrivacyVisibility.EVERYONE.key,
    val storiesVisibility: String = PrivacyVisibility.CONTACTS.key,
    val soundEnabled: Boolean = true,
    val callAlertsEnabled: Boolean = true,
    val sinpeAlertsEnabled: Boolean = true,
    val fcmToken: String? = null,
    val hasPasswordAuth: Boolean? = null,
    val authEmail: String? = null,
    val buzzDailyDate: String? = null,
    val buzzDailyCount: Long = 0L,
    val savedPostIds: List<String> = emptyList(),
    val chatWallpaperPreset: String? = null,
    val chatWallpaperUrl: String? = null,
    val closeCircleUids: List<String> = emptyList(),
    val mutedChatIds: List<String> = emptyList(),
    val archivedChatIds: List<String> = emptyList(),
    val lockedChatIds: List<String> = emptyList(),
    val hideNotificationPreviews: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class SinpeProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val visibility: String = SinpeVisibility.CONTACTS_ONLY.key,
    val sinpeBank: String = "",
    val sinpePhone: String? = null,
    val approvedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class DirectoryEntry(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val sinpeBank: String = "",
    val sinpeVisibility: String = SinpeVisibility.CONTACTS_ONLY.key,
    val phone: String? = null,
    val entryType: String = "username",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class SavedContact(
    @DocumentId val id: String = "",
    val contactUid: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarUrl: String? = null,
    val sinpeBank: String = "",
    val sinpePhone: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String? = null,
    val authorVerified: Boolean = false,
    val mediaType: String = "image",
    val mediaId: String? = null,
    val mediaPreviewData: String? = null,
    val caption: String? = null,
    val locationLabel: String? = null,
    val musicTrackLabel: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String>? = null,
    val pollVotes: Map<String, List<String>>? = null,
    val viewerUids: List<String> = emptyList(),
    val active: Boolean = true,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun hasInteractivePoll(): Boolean =
        !pollQuestion.isNullOrBlank() && (pollOptions?.size ?: 0) >= 2
}

@Keep
@Immutable
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String? = null,
    val authorVerified: Boolean = false,
    val text: String = "",
    val hashtags: List<String> = emptyList(),
    val locationLabel: String? = null,
    val mediaType: String = "none",
    val mediaId: String? = null,
    val mediaPreviewData: String? = null,
    val mediaAspectRatio: Double? = null,
    val likedBy: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap(),
    val commentsCount: Long = 0L,
    val shareCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String? = null,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class Chat(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val participantAvatars: Map<String, String> = emptyMap(),
    val chatType: String = "direct",
    val title: String? = null,
    val groupDescription: String? = null,
    val adminUids: List<String> = emptyList(),
    val onlyAdminsCanSend: Boolean = false,
    val inviteCode: String? = null,
    val disappearingDurationSec: Long = 0L,
    val pinnedMessageId: String? = null,
    val pinnedMessagePreview: String? = null,
    val pinnedMessageSenderName: String? = null,
    val pinnedByUid: String? = null,
    val pinnedAt: Timestamp? = null,
    val lastMessageText: String = "",
    val lastMessageSenderId: String? = null,
    val unreadCounts: Map<String, Long> = emptyMap(),
    val lastDeliveredAt: Map<String, Timestamp> = emptyMap(),
    val lastReadAt: Map<String, Timestamp> = emptyMap(),
    val buzzCounts: Map<String, Long> = emptyMap(),
    val buzzDates: Map<String, String> = emptyMap(),
    val hiddenForUids: List<String> = emptyList(),
    val clearedBeforeAt: Map<String, Timestamp> = emptyMap(),
    val liveLocationUids: List<String> = emptyList(),
    val typingStatus: Map<String, String> = emptyMap(),
    val typingUpdatedAt: Map<String, Timestamp> = emptyMap(),
    val createdBy: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isGroupAdmin(uid: String): Boolean {
        if (uid.isBlank() || chatType != "group") return false
        return createdBy == uid || uid in adminUids
    }

    fun canUserSendMessages(uid: String): Boolean {
        if (chatType != "group" || !onlyAdminsCanSend) return true
        return isGroupAdmin(uid)
    }

    fun hasPinnedMessage(): Boolean =
        !pinnedMessageId.isNullOrBlank() && !pinnedMessagePreview.isNullOrBlank()
}

@Keep
@Immutable
@IgnoreExtraProperties
data class LiveLocationShare(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val participantUids: List<String> = emptyList(),
    val displayName: String = "",
    val avatarUrl: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val accuracyMeters: Double? = null,
    val active: Boolean = true,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val messageType: String = "text",
    val text: String = "",
    val mediaId: String? = null,
    val mediaType: String? = null,
    val mediaPreviewData: String? = null,
    val mediaAspectRatio: Double? = null,
    val audioDurationSec: Long? = null,
    val sinpeAmount: Long? = null,
    val sinpePerPerson: Long? = null,
    val sinpeReason: String? = null,
    val sinpeRecipientUid: String? = null,
    val sinpeRecipientName: String? = null,
    val sinpeRecipientPhone: String? = null,
    val sinpeRecipientBank: String? = null,
    val sinpeSplitCount: Long? = null,
    val sinpeStatus: String? = null,
    val sinpePaidByUids: List<String>? = null,
    val billSplitTotal: Long? = null,
    val billSplitPerPerson: Long? = null,
    val billSplitTitle: String? = null,
    val billSplitIncludeService: Boolean? = null,
    val billSplitServiceAmount: Long? = null,
    val billSplitItems: List<String>? = null,
    val billSplitCount: Long? = null,
    val billSplitStatus: String? = null,
    val billSplitSettledUids: List<String>? = null,
    val billSplitReceiptPreview: String? = null,
    val aiSummaryTopic: String? = null,
    val aiSummaryMain: String? = null,
    val aiSummaryDecisions: List<String>? = null,
    val aiSummaryTasks: List<String>? = null,
    val documentName: String? = null,
    val documentMimeType: String? = null,
    val documentSizeBytes: Long? = null,
    val locationLat: Double? = null,
    val locationLng: Double? = null,
    val locationLabel: String? = null,
    val sharedContactUid: String? = null,
    val sharedContactName: String? = null,
    val sharedContactUsername: String? = null,
    val sharedContactAvatarUrl: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String>? = null,
    val pollVotes: Map<String, List<String>>? = null,
    val editedAt: Timestamp? = null,
    val deletedForEveryone: Boolean? = null,
    val forwarded: Boolean? = null,
    val bombDurationSec: Long? = null,
    val bombTriggeredAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToPreview: String? = null,
    val replyToType: String? = null,
    val unlockConfig: MessageUnlockConfig? = null,
    val reactions: Map<String, List<String>> = emptyMap(),
    val deliveredTo: List<String> = emptyList(),
    val readBy: List<String> = emptyList(),
    val buzzProcessedBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasStructuredReply(): Boolean =
        !replyToMessageId.isNullOrBlank() && !replyToPreview.isNullOrBlank()

    fun isDisappearingExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val exp = expiresAt ?: return false
        return exp.toDate().time <= nowMs
    }
}

object MessageUnlockType {
    const val NONE = "NONE"
    const val TIME = "TIME"
    const val LOCATION = "LOCATION"
    const val TIME_AND_LOCATION = "TIME_AND_LOCATION"
}

@Keep
@Immutable
@IgnoreExtraProperties
data class MessageUnlockConfig(
    val type: String = MessageUnlockType.NONE,
    val unlockTimestamp: Long? = null,
    val targetLat: Double? = null,
    val targetLng: Double? = null,
    val radiusMeters: Int? = null,
    val targetLabel: String? = null,
    @field:PropertyName("isUnlocked")
    @get:PropertyName("isUnlocked")
    val isUnlocked: Boolean = false
) {
    fun isKeyLocked(): Boolean =
        type == MessageUnlockType.TIME ||
            type == MessageUnlockType.LOCATION ||
            type == MessageUnlockType.TIME_AND_LOCATION

    fun isActiveLocked(): Boolean = isKeyLocked() && !isUnlocked

    fun requiresTime(): Boolean =
        type == MessageUnlockType.TIME || type == MessageUnlockType.TIME_AND_LOCATION

    fun requiresLocation(): Boolean =
        type == MessageUnlockType.LOCATION || type == MessageUnlockType.TIME_AND_LOCATION

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("type", type)
        put("isUnlocked", isUnlocked)
        if (requiresTime() && unlockTimestamp != null) {
            put("unlockTimestamp", unlockTimestamp)
        }
        if (requiresLocation() && targetLat != null && targetLng != null) {
            put("targetLat", targetLat)
            put("targetLng", targetLng)
            put("radiusMeters", (radiusMeters ?: 100).coerceIn(25, 5000))
            targetLabel?.trim()?.takeIf { it.isNotBlank() }?.let {
                put("targetLabel", it.take(80))
            }
        }
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class ChatRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val fromUsername: String = "",
    val fromAvatarUrl: String? = null,
    val fromSinpeBank: String? = null,
    val toUid: String = "",
    val toName: String = "",
    val toUsername: String = "",
    val toAvatarUrl: String? = null,
    val participantUids: List<String> = emptyList(),
    val status: String = "pending",
    val note: String? = null,
    val chatId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerId: String = "",
    val callerName: String = "",
    val callerAvatar: String? = null,
    val calleeId: String = "",
    val calleeName: String = "",
    val calleeAvatar: String? = null,
    val participantUids: List<String> = emptyList(),
    val callType: String = "audio",
    val status: String = "ringing",
    val offerSdp: String? = null,
    val answerSdp: String? = null,
    val durationSeconds: Long = 0L,
    val groupCall: Boolean = false,
    val chatId: String? = null,
    val groupTitle: String? = null,
    val activeParticipantUids: List<String> = emptyList(),
    val declinedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class StructuredChatSummary(
    val mainPoint: String,
    val decisions: List<String>,
    val pendingTasks: List<String>,
    val topic: String = ""
)

@Immutable
data class ToneVariants(
    val formal: String,
    val casual: String,
    val direct: String
)

@Immutable
data class ScannedReceipt(
    val merchant: String,
    val concept: String,
    val totalColones: Long,
    val suggestedPeople: Int
)

@Immutable
data class AssistantChatEntry(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampLabel: String,
    val isStreaming: Boolean = false
)

@Immutable
data class PrivateLocationInfo(
    val latitude: Double,
    val longitude: Double,
    val areaLabel: String,
    val suggestions: List<String>
)

@Immutable
data class StrategistOption(
    val tipo: String,
    val enfoque: String,
    val respuesta: String,
    val estrategia: String
)

@Immutable
data class StrategistAnalysis(
    val analisis: String,
    val opciones: List<StrategistOption>
)

@Keep
@Immutable
@IgnoreExtraProperties
data class StarredMessage(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val chatId: String = "",
    val chatTitle: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val previewText: String = "",
    val messageType: String = "text",
    val messageCreatedAtMs: Long = 0L,
    @ServerTimestamp val starredAt: Timestamp? = null
)

@Keep
@Immutable
@IgnoreExtraProperties
data class VybNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorUsername: String = "",
    val authorAvatarUrl: String? = null,
    val text: String = "",
    val moodEmoji: String? = null,
    val musicTrackLabel: String? = null,
    val reactions: Map<String, List<String>> = emptyMap(),
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isActive(nowMs: Long = System.currentTimeMillis()): Boolean {
        if (text.isBlank()) return false
        val exp = expiresAt ?: return true
        return exp.toDate().time > nowMs
    }
}

enum class DisappearingDurationOption(
    val durationSec: Long,
    val label: String,
    val shortBadge: String,
    val description: String
) {
    OFF(0L, "Desactivado", "Off", "Los mensajes permanecen en el historial normal."),
    HOURS_24(86_400L, "24 horas", "24h", "Los nuevos mensajes desaparecen automáticamente a las 24 horas."),
    DAYS_7(604_800L, "7 días", "7d", "Los nuevos mensajes desaparecen automáticamente a los 7 días."),
    DAYS_90(7_776_000L, "90 días", "90d", "Los nuevos mensajes desaparecen automáticamente a los 90 días.");

    companion object {
        fun fromSeconds(seconds: Long): DisappearingDurationOption =
            entries.firstOrNull { it.durationSec == seconds } ?: OFF
    }
}

enum class AiTargetLanguage(val code: String, val label: String, val flag: String) {
    SPANISH("es", "Español", "🇨🇷"),
    ENGLISH("en", "English", "🇺🇸"),
    PORTUGUESE("pt", "Português", "🇧🇷"),
    FRENCH("fr", "Français", "🇫🇷"),
    GERMAN("de", "Deutsch", "🇩🇪"),
    ITALIAN("it", "Italiano", "🇮🇹"),
    JAPANESE("ja", "日本語", "🇯🇵")
}

enum class DraftRewriteMode(val key: String, val label: String, val instruction: String) {
    POLISH("polish", "Mejorar redacción", "Corrige ortografía y haz el mensaje claro, natural y fluido sin cambiar su sentido."),
    SHORTER("shorter", "Más breve", "Acorta el mensaje al grano manteniendo la amabilidad y toda la información clave."),
    WARMER("warmer", "Más cercano", "Reescribe el mensaje con tono cálido, cercano y buena vibra."),
    ENGLISH("english", "Traducir a inglés", "Traduce el borrador a un inglés natural y moderno listo para enviar.")
}

@Immutable
data class AiTranslationResult(
    val originalText: String,
    val detectedLanguage: String,
    val targetLanguage: AiTargetLanguage,
    val translatedText: String
)

@Immutable
data class AiVoiceTranscription(
    val transcript: String,
    val summaryLine: String,
    val detectedLanguage: String = "Español"
)

@Immutable
data class ExtractedChatAction(
    val kind: String, // "sinpe", "event", "task"
    val title: String,
    val detail: String,
    val amountColones: Long? = null,
    val whenLabel: String? = null
)

@Immutable
data class ChatCopilotSuggestions(
    val smartReplies: List<String>,
    val actions: List<ExtractedChatAction>
)
