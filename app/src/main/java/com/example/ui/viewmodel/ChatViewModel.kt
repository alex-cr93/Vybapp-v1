package com.example.ui.viewmodel

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.LocationHelper
import com.example.core.MediaUtils
import com.example.core.MessageUnlockEvaluator
import com.example.core.OfflineMessageOutboxStore
import com.example.core.QueuedTextMessage
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.DirectoryEntry
import com.example.data.model.LiveLocationShare
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.core.formatVoiceDuration
import com.example.data.model.DisappearingDurationOption
import com.example.data.model.SinpeProfile
import com.example.data.model.StarredMessage
import com.example.data.model.StructuredChatSummary
import com.example.data.model.UiState
import com.example.data.model.VybConstants
import com.example.data.model.VybNote
import com.example.data.repository.ChatRepository
import com.example.data.repository.UserRepository
import com.example.data.repository.VybNoteRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "ChatViewModel"

enum class ChatFilter(val label: String) {
    ALL("Todos"),
    UNREAD("No leídos"),
    DIRECT("Directos"),
    GROUP("Grupos")
}

enum class MessageDeliveryStatus {
    SENT,
    DELIVERED,
    READ
}

@Immutable
data class DevicePhoneContact(
    val name: String,
    val displayPhone: String,
    val rawPhone: String,
    val canonicalPhoneKey: String,
    val lookupKeys: List<String>
)

@Immutable
data class DirectoryContactsUiState(
    val deviceContacts: List<DevicePhoneContact> = emptyList(),
    val matchedByPhoneKey: Map<String, DirectoryEntry> = emptyMap(),
    val isLoadingDeviceContacts: Boolean = false,
    val isMatchingDirectory: Boolean = false,
    val hasLoadedDeviceContacts: Boolean = false,
    val searchState: UiState<List<DirectoryEntry>>? = null,
    val lastSearchedQuery: String = ""
)

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val userRepository: UserRepository,
    private val currentUserId: String,
    private val outboxStore: OfflineMessageOutboxStore? = null,
    private val vybNoteRepository: VybNoteRepository? = null
) : ViewModel() {

    private val _chatSearch = MutableStateFlow("")
    val chatSearch: StateFlow<String> = _chatSearch.asStateFlow()

    private val _chatFilter = MutableStateFlow(ChatFilter.ALL)
    val chatFilter: StateFlow<ChatFilter> = _chatFilter.asStateFlow()

    private val _selectedChatId = MutableStateFlow<String?>(null)
    val selectedChatId: StateFlow<String?> = _selectedChatId.asStateFlow()

    private val _lookupResult = MutableStateFlow<UiState<DirectoryEntry?>?>(null)
    val lookupResult: StateFlow<UiState<DirectoryEntry?>?> = _lookupResult.asStateFlow()

    private val _directoryState = MutableStateFlow(DirectoryContactsUiState())
    val directoryState: StateFlow<DirectoryContactsUiState> = _directoryState.asStateFlow()
    private var directorySearchJob: Job? = null
    private var deviceContactsSyncJob: Job? = null
    private val checkedDevicePhoneKeys = mutableSetOf<String>()

    private val _unlockCheckLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val unlockCheckLocation: StateFlow<Pair<Double, Double>?> = _unlockCheckLocation.asStateFlow()

    private val _isCheckingUnlockLocation = MutableStateFlow(false)
    val isCheckingUnlockLocation: StateFlow<Boolean> = _isCheckingUnlockLocation.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSendingAudio = MutableStateFlow(false)
    val isSendingAudio: StateFlow<Boolean> = _isSendingAudio.asStateFlow()

    private val _sinpeConfettiTrigger = MutableStateFlow(0)
    val sinpeConfettiTrigger: StateFlow<Int> = _sinpeConfettiTrigger.asStateFlow()

    private val _optimisticBuzzByChat = MutableStateFlow<Map<String, Pair<String, Int>>>(emptyMap())
    val optimisticBuzzByChat: StateFlow<Map<String, Pair<String, Int>>> = _optimisticBuzzByChat.asStateFlow()
    private val inFlightBuzzProcessedIds = mutableSetOf<String>()

    private val _peerProfiles = MutableStateFlow<Map<String, PublicUser>>(emptyMap())
    val peerProfiles: StateFlow<Map<String, PublicUser>> = _peerProfiles.asStateFlow()
    private val peerObserverJobs = mutableMapOf<String, Job>()

    private val _peerSinpeProfiles = MutableStateFlow<Map<String, SinpeProfile?>>(emptyMap())
    val peerSinpeProfiles: StateFlow<Map<String, SinpeProfile?>> = _peerSinpeProfiles.asStateFlow()
    private val peerSinpeObserverJobs = mutableMapOf<String, Job>()

    private val triggeringBombIds = mutableSetOf<String>()
    private val explodingBombIds = mutableSetOf<String>()
    private val lastLiveBombsByChat = mutableMapOf<String, Map<String, ChatMessage>>()
    private val _explodedBombTombstones = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val cachedMessagesByChat = ConcurrentHashMap<String, List<ChatMessage>>()
    private val liveLocationTrackerJobs = mutableMapOf<String, Job>()
    private val ackedChatDeliveryMillis = mutableMapOf<String, Long>()
    private val ackedMessageReceiptKeys = mutableSetOf<String>()
    private var lastTypingChatId: String? = null
    private var lastTypingStatusSent: String = "idle"
    private var lastTypingSentAtMs: Long = 0L
    private var typingIdleJob: Job? = null

    private val _isStartingLiveLocation = MutableStateFlow(false)
    val isStartingLiveLocation: StateFlow<Boolean> = _isStartingLiveLocation.asStateFlow()

    private val _olderMessagesByChat = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())
    private val _exhaustedOlderMessagesChats = MutableStateFlow<Set<String>>(emptySet())
    private val _isLoadingOlderMessages = MutableStateFlow(false)
    val isLoadingOlderMessages: StateFlow<Boolean> = _isLoadingOlderMessages.asStateFlow()

    private val _isNetworkOnline = MutableStateFlow(true)
    val isNetworkOnline: StateFlow<Boolean> = _isNetworkOnline.asStateFlow()

    private val _pendingOutbox = MutableStateFlow<List<QueuedTextMessage>>(
        outboxStore?.loadAll().orEmpty()
    )
    val pendingOutboxByChat: StateFlow<Map<String, List<QueuedTextMessage>>> = _pendingOutbox
        .map { items -> items.groupBy { it.chatId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    private var outboxFlushJob: Job? = null
    private var lastKnownSender: PublicUser? = null
    private val togglingStarIds = mutableSetOf<String>()

    val starredMessages: StateFlow<List<StarredMessage>> =
        if (currentUserId.isBlank()) {
            flowOf(emptyList())
        } else {
            chatRepository.observeStarredMessages(currentUserId)
                .catch { err ->
                    Log.w(TAG, "Error observing starred messages: ${err.message}")
                    emit(emptyList())
                }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val starredMessageIds: StateFlow<Set<String>> = starredMessages
        .map { list -> list.mapTo(HashSet(list.size)) { it.messageId.ifBlank { it.id } } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    fun toggleStarMessage(chat: Chat, chatTitle: String, message: ChatMessage) {
        val msgId = message.id.trim()
        if (currentUserId.isBlank() || msgId.isBlank()) return
        if (!togglingStarIds.add(msgId)) return
        val currentlyStarred = msgId in starredMessageIds.value
        viewModelScope.launch {
            try {
                val res = if (currentlyStarred) {
                    chatRepository.unstarMessage(currentUserId, msgId)
                } else {
                    val item = StarredMessage(
                        id = msgId,
                        messageId = msgId,
                        chatId = chat.id,
                        chatTitle = chatTitle.trim().ifBlank { chat.title ?: "Chat" }.take(80),
                        senderId = message.senderId.ifBlank { currentUserId },
                        senderName = message.senderName.ifBlank {
                            chat.participantNames[message.senderId] ?: "Usuario"
                        }.take(60),
                        previewText = buildStarredPreviewText(message),
                        messageType = message.messageType.ifBlank { "text" },
                        messageCreatedAtMs = (message.createdAt?.toDate()?.time ?: System.currentTimeMillis()).coerceAtLeast(0L)
                    )
                    chatRepository.starMessage(currentUserId, item)
                }
                if (res.isSuccess) {
                    _actionMessage.value = if (currentlyStarred) {
                        "Quitado de mensajes destacados"
                    } else {
                        "Mensaje destacado"
                    }
                } else {
                    _errorMessage.value = "No se pudo actualizar destacados."
                }
            } finally {
                togglingStarIds.remove(msgId)
            }
        }
    }

    fun unstarMessage(messageId: String) {
        val msgId = messageId.trim()
        if (currentUserId.isBlank() || msgId.isBlank()) return
        if (!togglingStarIds.add(msgId)) return
        viewModelScope.launch {
            try {
                val res = chatRepository.unstarMessage(currentUserId, msgId)
                if (res.isSuccess) {
                    _actionMessage.value = "Quitado de mensajes destacados"
                } else {
                    _errorMessage.value = "No se pudo quitar de destacados."
                }
            } finally {
                togglingStarIds.remove(msgId)
            }
        }
    }

    private fun buildStarredPreviewText(message: ChatMessage): String {
        val trimmed = message.text.trim()
        if (trimmed.isNotBlank() && message.messageType == "text") {
            return trimmed.take(300)
        }
        return when {
            message.messageType == "media" && message.mediaType == "audio" -> {
                val sec = (message.audioDurationSec ?: 1L).toInt().coerceAtLeast(1)
                "Nota de voz (${formatVoiceDuration(sec)})"
            }
            message.messageType == "media" && message.mediaType == "video" -> {
                trimmed.ifBlank { "Video" }
            }
            message.messageType == "media" -> {
                trimmed.ifBlank { "Foto" }
            }
            message.messageType == "document" -> {
                "Documento: ${message.documentName?.ifBlank { null } ?: "Archivo"}"
            }
            message.messageType == "location" -> {
                "Ubicación: ${message.locationLabel?.ifBlank { null } ?: "Compartida"}"
            }
            message.messageType == "contact" -> {
                "Contacto: ${message.sharedContactName?.ifBlank { null } ?: "VYB"}"
            }
            message.messageType == "poll" -> {
                "Encuesta: ${message.pollQuestion?.ifBlank { null } ?: trimmed.ifBlank { "Votación" }}"
            }
            trimmed.isNotBlank() -> trimmed
            else -> "Mensaje"
        }.take(300)
    }

    fun onConnectivityChanged(isOnline: Boolean) {
        val wasOffline = !_isNetworkOnline.value
        _isNetworkOnline.value = isOnline
        if (isOnline && (wasOffline || _pendingOutbox.value.any { it.status != QueuedTextMessage.STATUS_SENDING })) {
            flushPendingOutbox()
        }
    }

    fun retryQueuedMessage(localId: String) {
        val target = _pendingOutbox.value.firstOrNull { it.localId == localId } ?: return
        updateOutboxItemStatus(localId, QueuedTextMessage.STATUS_PENDING, incrementAttempt = false)
        flushPendingOutbox(onlyLocalId = target.localId)
    }

    fun cancelQueuedMessage(localId: String) {
        val updated = outboxStore?.remove(localId)
            ?: _pendingOutbox.value.filterNot { it.localId == localId }
        _pendingOutbox.value = updated
    }

    fun flushPendingOutbox(onlyLocalId: String? = null) {
        if (!_isNetworkOnline.value) return
        if (onlyLocalId == null && outboxFlushJob?.isActive == true) return
        val job = viewModelScope.launch {
            val snapshot = _pendingOutbox.value
                .filter { item ->
                    if (onlyLocalId != null) item.localId == onlyLocalId
                    else item.status != QueuedTextMessage.STATUS_SENDING
                }
                .sortedBy { it.createdAtMillis }
            if (snapshot.isEmpty()) return@launch

            val liveChats = (rawChatsState.value as? UiState.Success)?.data.orEmpty().associateBy { it.id }
            snapshot.forEach { item ->
                if (!_isNetworkOnline.value) return@launch
                val chat = liveChats[item.chatId] ?: return@forEach
                val sender = lastKnownSender?.takeIf { it.userId == item.senderId }
                    ?: PublicUser(
                        userId = item.senderId,
                        displayName = item.senderName,
                        avatarUrl = item.senderAvatar
                    )
                updateOutboxItemStatus(item.localId, QueuedTextMessage.STATUS_SENDING, incrementAttempt = true)
                val res = chatRepository.sendTextMessage(
                    chat = chat,
                    sender = sender,
                    text = item.text,
                    bombDurationSec = item.bombDurationSec,
                    unlockConfig = null
                )
                if (res.isSuccess) {
                    val updated = outboxStore?.remove(item.localId)
                        ?: _pendingOutbox.value.filterNot { it.localId == item.localId }
                    _pendingOutbox.value = updated
                } else {
                    val isTransient = OfflineMessageOutboxStore.isNetworkOrTransientFailure(res.exceptionOrNull())
                    val nextStatus = if (isTransient && !_isNetworkOnline.value) {
                        QueuedTextMessage.STATUS_PENDING
                    } else {
                        QueuedTextMessage.STATUS_FAILED
                    }
                    updateOutboxItemStatus(item.localId, nextStatus, incrementAttempt = false)
                }
            }
        }
        if (onlyLocalId == null) {
            outboxFlushJob = job
        }
    }

    private fun enqueueOfflineTextMessage(
        chat: Chat,
        sender: PublicUser,
        text: String,
        bombDurationSec: Int?,
        initialStatus: String
    ) {
        val queued = QueuedTextMessage(
            localId = "outbox_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}",
            chatId = chat.id,
            senderId = sender.userId,
            senderName = sender.displayName,
            senderAvatar = sender.avatarUrl,
            text = text,
            bombDurationSec = bombDurationSec,
            createdAtMillis = System.currentTimeMillis(),
            status = initialStatus
        )
        val updated = outboxStore?.enqueue(queued)
            ?: (_pendingOutbox.value + queued).sortedBy { it.createdAtMillis }
        _pendingOutbox.value = updated
    }

    private fun updateOutboxItemStatus(
        localId: String,
        status: String,
        incrementAttempt: Boolean
    ) {
        val updated = outboxStore?.updateStatus(localId, status, incrementAttempt)
            ?: _pendingOutbox.value.map { item ->
                if (item.localId == localId) {
                    item.copy(
                        status = status,
                        attemptCount = if (incrementAttempt) item.attemptCount + 1 else item.attemptCount
                    )
                } else {
                    item
                }
            }
        _pendingOutbox.value = updated
    }

    val rawChatsState: StateFlow<UiState<List<Chat>>> = chatRepository.observeChats(currentUserId)
        .map<List<Chat>, UiState<List<Chat>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing chats", root)
            emit(UiState.Error(formatFirestoreMessage(root, "No se pudieron cargar los chats.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val contactsState: StateFlow<List<SavedContact>> = userRepository.observeContacts(currentUserId)
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeVybNotes: StateFlow<List<VybNote>> = if (vybNoteRepository == null || currentUserId.isBlank()) {
        MutableStateFlow(emptyList())
    } else {
        contactsState
            .map { contacts ->
                buildSet {
                    add(currentUserId)
                    contacts.forEach { if (it.contactUid.isNotBlank()) add(it.contactUid) }
                }
            }
            .flatMapLatest { authorUids ->
                vybNoteRepository.observeActiveNotesForAuthors(authorUids)
            }
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val filteredChatsState: StateFlow<UiState<List<Chat>>> = combine(
        rawChatsState,
        _chatSearch,
        _chatFilter,
        _peerProfiles,
        contactsState
    ) { state, query, filter, peerProfilesMap, contacts ->
        when (state) {
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val qNoAt = q.removePrefix("@")
                val contactsByUid = contacts.associateBy { it.contactUid }
                val filtered = state.data.filter { chat ->
                    val matchesType = when (filter) {
                        ChatFilter.ALL -> true
                        ChatFilter.UNREAD -> (chat.unreadCounts[currentUserId] ?: 0L) > 0L
                        ChatFilter.DIRECT -> chat.chatType == "direct"
                        ChatFilter.GROUP -> chat.chatType == "group"
                    }
                    if (!matchesType) return@filter false
                    if (q.isBlank()) return@filter true

                    val peerUid = if (chat.chatType == "direct") {
                        resolvePeerUid(chat, currentUserId)
                    } else null
                    val livePeer = peerUid?.let { peerProfilesMap[it] }
                    val savedPeer = peerUid?.let { contactsByUid[it] }

                    val displayTitle = (livePeer?.displayName?.takeIf { it.isNotBlank() }
                        ?: resolveChatDisplayTitle(chat, currentUserId)).lowercase()
                    val peerUsername = (livePeer?.username?.takeIf { it.isNotBlank() }
                        ?: savedPeer?.username.orEmpty()).lowercase()
                    val participantNamesMatch = chat.participantNames.values.any {
                        it.lowercase().contains(q)
                    }
                    val participantUsernamesMatch = chat.participantUids.any { uid ->
                        val u = (peerProfilesMap[uid]?.username ?: contactsByUid[uid]?.username).orEmpty().lowercase()
                        u.isNotBlank() && (u.contains(qNoAt) || "@$u".contains(q))
                    }

                    displayTitle.contains(q) ||
                        chat.lastMessageText.lowercase().contains(q) ||
                        (peerUsername.isNotBlank() && (peerUsername.contains(qNoAt) || "@$peerUsername".contains(q))) ||
                        participantNamesMatch ||
                        participantUsernamesMatch
                }
                UiState.Success(filtered)
            }
            else -> state
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val totalUnreadCount: StateFlow<Long> = rawChatsState
        .map { state ->
            if (state is UiState.Success) {
                state.data.sumOf { it.unreadCounts[currentUserId] ?: 0L }
            } else 0L
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

    val selectedChat: StateFlow<Chat?> = combine(rawChatsState, _selectedChatId) { state, chatId ->
        if (state is UiState.Success && chatId != null) {
            state.data.firstOrNull { it.id == chatId }
        } else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                combine(
                    chatRepository.observeMessages(chatId, currentUserId, pageSize = 50L),
                    _olderMessagesByChat.map { it[chatId].orEmpty() },
                    _explodedBombTombstones.map { it[chatId].orEmpty() }
                ) { liveMessages, olderMessages, _ ->
                    val currentLiveById = liveMessages.associateBy { it.id }
                    lastLiveBombsByChat[chatId] = currentLiveById.filterValues { it.bombDurationSec != null }
                    val mergedOlderAndLive = buildMap<String, ChatMessage> {
                        olderMessages.forEach { put(it.id, it) }
                        liveMessages.forEach { put(it.id, it) }
                    }.values
                        .filterNot { it.messageType == "bomb_destroyed_ghost" }
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                    cachedMessagesByChat[chatId] = mergedOlderAndLive
                    UiState.Success(mergedOlderAndLive) as UiState<List<ChatMessage>>
                }
                    .onStart {
                        cachedMessagesByChat[chatId]?.let { cached ->
                            emit(UiState.Success(cached))
                        }
                    }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        val cached = cachedMessagesByChat[chatId]
                        if (cached != null) {
                            emit(UiState.Success(cached))
                        } else {
                            emit(UiState.Error(formatFirestoreMessage(root, "Error al cargar mensajes.")))
                        }
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val canLoadOlderMessages: StateFlow<Boolean> = combine(
        _selectedChatId,
        messagesState,
        _exhaustedOlderMessagesChats
    ) { chatId, state, exhausted ->
        if (chatId.isNullOrBlank() || chatId in exhausted) {
            false
        } else {
            val msgs = (state as? UiState.Success)?.data.orEmpty()
            msgs.size >= 50 && msgs.any { it.createdAt != null }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    fun loadOlderMessages() {
        val chatId = _selectedChatId.value ?: return
        if (_isLoadingOlderMessages.value || chatId in _exhaustedOlderMessagesChats.value) return
        val currentMsgs = (messagesState.value as? UiState.Success)?.data.orEmpty()
        val oldestTs = currentMsgs.mapNotNull { it.createdAt }.minByOrNull { it.seconds * 1_000_000_000L + it.nanoseconds }
            ?: return
        val watermark = selectedChat.value?.clearedBeforeAt?.get(currentUserId)
        viewModelScope.launch {
            _isLoadingOlderMessages.value = true
            try {
                val res = chatRepository.fetchOlderMessages(
                    chatId = chatId,
                    uid = currentUserId,
                    beforeTimestamp = oldestTs,
                    watermark = watermark,
                    pageSize = 50L
                )
                val fetched = res.getOrNull().orEmpty()
                if (fetched.size < 50) {
                    _exhaustedOlderMessagesChats.update { it + chatId }
                }
                if (fetched.isNotEmpty()) {
                    _olderMessagesByChat.update { curr ->
                        val merged = ((curr[chatId].orEmpty()) + fetched)
                            .distinctBy { it.id }
                            .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        curr + (chatId to merged)
                    }
                }
            } finally {
                _isLoadingOlderMessages.value = false
            }
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeLiveLocations: StateFlow<List<LiveLocationShare>> = _selectedChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                chatRepository.observeChatLiveLocations(chatId, currentUserId)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    init {
        viewModelScope.launch {
            rawChatsState.collect { state ->
                if (state is UiState.Success) {
                    val peerIds = state.data
                        .flatMap { it.participantUids }
                        .filter { it.isNotBlank() && it != currentUserId }
                        .toSet()

                    peerIds.forEach { peerUid ->
                        ensureObservingPublicProfile(peerUid)
                    }
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        peerObserverJobs.values.forEach { it.cancel() }
        peerObserverJobs.clear()
        peerSinpeObserverJobs.values.forEach { it.cancel() }
        peerSinpeObserverJobs.clear()
        liveLocationTrackerJobs.values.forEach { it.cancel() }
        liveLocationTrackerJobs.clear()
    }

    fun setChatSearch(q: String) {
        _chatSearch.value = q
    }

    fun setChatFilter(filter: ChatFilter) {
        _chatFilter.value = filter
    }

    fun openChat(chatId: String?, sendReadReceipt: Boolean = true) {
        _selectedChatId.value = chatId
        if (chatId != null) {
            val chat = (rawChatsState.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
            if (chat != null) {
                viewModelScope.launch { chatRepository.markChatRead(chat, sendReadReceipt) }
            }
        }
    }

    fun markChatRead(chat: Chat, sendReadReceipt: Boolean = true) {
        viewModelScope.launch { chatRepository.markChatRead(chat, sendReadReceipt) }
    }

    fun acknowledgeChatsDelivered(chats: List<Chat>) {
        if (currentUserId.isBlank()) return
        chats.forEach { chat ->
            val msgTs = chat.lastMessageAt ?: return@forEach
            if (chat.lastMessageSenderId == currentUserId) return@forEach
            val lastDelivered = chat.lastDeliveredAt[currentUserId]
            val needsAck = lastDelivered == null ||
                lastDelivered.seconds < msgTs.seconds ||
                (lastDelivered.seconds == msgTs.seconds && lastDelivered.nanoseconds < msgTs.nanoseconds)
            if (!needsAck) return@forEach
            val tsMillis = msgTs.seconds * 1000L + msgTs.nanoseconds / 1_000_000L
            val prevAcked = ackedChatDeliveryMillis[chat.id] ?: -1L
            if (tsMillis <= prevAcked) return@forEach
            ackedChatDeliveryMillis[chat.id] = tsMillis
            viewModelScope.launch {
                chatRepository.acknowledgeChatDelivered(chat.id)
            }
        }
    }

    fun acknowledgeMessagesInOpenChat(
        chat: Chat,
        messages: List<ChatMessage>,
        readReceiptsEnabled: Boolean
    ) {
        if (currentUserId.isBlank()) return
        val pendingIds = messages.mapNotNull { msg ->
            if (msg.id.isBlank() || msg.senderId == currentUserId || msg.deletedForEveryone == true) {
                return@mapNotNull null
            }
            val needsDelivery = currentUserId !in msg.deliveredTo
            val needsRead = readReceiptsEnabled && currentUserId !in msg.readBy
            if (!needsDelivery && !needsRead) return@mapNotNull null
            val cacheKey = "${msg.id}_$readReceiptsEnabled"
            if (!ackedMessageReceiptKeys.add(cacheKey)) return@mapNotNull null
            msg.id
        }
        if (pendingIds.isNotEmpty()) {
            viewModelScope.launch {
                chatRepository.acknowledgeMessagesRead(
                    chatId = chat.id,
                    messageIds = pendingIds,
                    sendReadReceipt = readReceiptsEnabled
                )
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun lookupUserExact(query: String) {
        viewModelScope.launch {
            _lookupResult.value = UiState.Loading
            val res = userRepository.lookupDirectoryExact(query)
            if (res.isSuccess) {
                _lookupResult.value = UiState.Success(res.getOrNull())
            } else {
                _lookupResult.value = UiState.Error(
                    res.exceptionOrNull()?.localizedMessage ?: "No se pudo buscar el contacto."
                )
            }
        }
    }

    fun clearLookup() {
        _lookupResult.value = null
    }

    /**
     * Reads the complete device phonebook (no artificial 40-item limit), normalizes all
     * numbers across formats (+506, spaces, dashes, parentheses, international codes),
     * cross-references them against the VYB directory, and automatically saves any newly
     * matched VYB users into the user's persistent VYB agenda (`users/{uid}/contacts`).
     */
    fun syncDeviceContacts(
        context: Context,
        forceRefresh: Boolean = false,
        blockedUids: Set<String> = emptySet()
    ) {
        val current = _directoryState.value
        if (!forceRefresh && (current.hasLoadedDeviceContacts || current.isLoadingDeviceContacts)) {
            return
        }
        val appContext = context.applicationContext
        deviceContactsSyncJob?.cancel()
        deviceContactsSyncJob = viewModelScope.launch {
            _directoryState.update { it.copy(isLoadingDeviceContacts = true) }
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val deduped = linkedMapOf<String, DevicePhoneContact>()
                    appContext.contentResolver.query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        arrayOf(
                            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER
                        ),
                        null,
                        null,
                        "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
                    )?.use { cursor ->
                        val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                        val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                        while (cursor.moveToNext()) {
                            val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty().trim() else ""
                            val rawNum = if (numIdx >= 0) cursor.getString(numIdx).orEmpty().trim() else ""
                            if (name.isBlank() || rawNum.isBlank()) continue
                            val canonicalKey = UserRepository.extractCanonicalPhoneKey(rawNum) ?: continue
                            if (canonicalKey in deduped) continue
                            val lookupKeys = UserRepository.buildPhoneLookupDigits(rawNum)
                            val formattedDisplay = UserRepository.formatCrPhone(rawNum) ?: rawNum
                            deduped[canonicalKey] = DevicePhoneContact(
                                name = name,
                                displayPhone = formattedDisplay,
                                rawPhone = rawNum,
                                canonicalPhoneKey = canonicalKey,
                                lookupKeys = lookupKeys
                            )
                        }
                    }
                    deduped.values.sortedBy { UserRepository.stripAccents(it.name) }
                }.getOrDefault(emptyList())
            }

            if (forceRefresh) {
                checkedDevicePhoneKeys.clear()
            }

            _directoryState.update { state ->
                state.copy(
                    deviceContacts = loaded,
                    matchedByPhoneKey = if (forceRefresh) emptyMap() else state.matchedByPhoneKey,
                    isLoadingDeviceContacts = false,
                    hasLoadedDeviceContacts = true
                )
            }

            val keysToLookup = loaded
                .flatMap { it.lookupKeys }
                .distinct()
                .filter { forceRefresh || it !in checkedDevicePhoneKeys }

            if (keysToLookup.isNotEmpty()) {
                _directoryState.update { it.copy(isMatchingDirectory = true) }
                val matchRes = userRepository.matchDevicePhonesInDirectory(keysToLookup)
                if (matchRes.isSuccess) {
                    checkedDevicePhoneKeys.addAll(keysToLookup)
                    val matched = matchRes.getOrNull().orEmpty()
                    val deviceByLookupKey = buildMap<String, DevicePhoneContact> {
                        loaded.forEach { contact ->
                            putIfAbsent(contact.canonicalPhoneKey, contact)
                            contact.lookupKeys.forEach { key -> putIfAbsent(key, contact) }
                        }
                    }

                    // Auto-persist every newly discovered VYB user into users/{uid}/contacts
                    val existingSavedUids = contactsState.value.map { it.contactUid }.toSet()
                    val newlyDiscovered = linkedMapOf<String, DirectoryEntry>()
                    matched.forEach { (phoneKey, entry) ->
                        if (entry.uid.isBlank() ||
                            entry.uid == currentUserId ||
                            entry.uid in blockedUids ||
                            entry.uid in existingSavedUids ||
                            entry.uid in newlyDiscovered
                        ) {
                            return@forEach
                        }
                        val deviceContact = deviceByLookupKey[phoneKey]
                        val enrichedPhone = entry.phone?.takeIf { it.isNotBlank() }
                            ?: deviceContact?.displayPhone
                            ?: deviceContact?.rawPhone
                        val enrichedName = entry.displayName.takeIf { it.isNotBlank() }
                            ?: deviceContact?.name
                            ?: "Contacto VYB"
                        newlyDiscovered[entry.uid] = entry.copy(
                            displayName = enrichedName,
                            phone = enrichedPhone
                        )
                    }

                    var addedCount = 0
                    for (entry in newlyDiscovered.values) {
                        val saveRes = userRepository.saveContact(entry)
                        if (saveRes.isSuccess) {
                            addedCount += 1
                        }
                    }

                    _directoryState.update { state ->
                        state.copy(
                            matchedByPhoneKey = state.matchedByPhoneKey + matched,
                            isMatchingDirectory = false
                        )
                    }

                    if (forceRefresh) {
                        _actionMessage.value = when {
                            addedCount == 1 -> "Agenda actualizada · 1 contacto nuevo en VYB."
                            addedCount > 1 -> "Agenda actualizada · $addedCount contactos nuevos en VYB."
                            else -> "Agenda actualizada · Tus contactos están al día."
                        }
                    }
                } else {
                    _directoryState.update { it.copy(isMatchingDirectory = false) }
                    if (forceRefresh) {
                        _errorMessage.value = "No se pudo actualizar la agenda en este momento."
                    }
                }
            } else if (forceRefresh) {
                _actionMessage.value = "Agenda actualizada · No se encontraron números nuevos."
            }
        }
    }

    /**
     * Executes a cancellable global VYB directory query supporting normalized phone numbers,
     * @usernames, and display-name tokens.
     */
    fun searchDirectoryUnified(query: String) {
        val trimmed = query.trim()
        directorySearchJob?.cancel()
        if (trimmed.isBlank()) {
            _directoryState.update {
                it.copy(searchState = null, lastSearchedQuery = "")
            }
            return
        }
        directorySearchJob = viewModelScope.launch {
            _directoryState.update {
                it.copy(
                    searchState = UiState.Loading,
                    lastSearchedQuery = trimmed
                )
            }
            val res = userRepository.searchDirectoryUnified(trimmed)
            if (res.isSuccess) {
                val results = res.getOrNull().orEmpty()
                    .filter { it.uid != currentUserId }
                _directoryState.update {
                    it.copy(
                        searchState = UiState.Success(results),
                        lastSearchedQuery = trimmed
                    )
                }
            } else {
                _directoryState.update {
                    it.copy(
                        searchState = UiState.Error(
                            res.exceptionOrNull()?.localizedMessage ?: "No se pudo consultar el directorio."
                        ),
                        lastSearchedQuery = trimmed
                    )
                }
            }
        }
    }

    fun clearDirectorySearch() {
        directorySearchJob?.cancel()
        _directoryState.update {
            it.copy(searchState = null, lastSearchedQuery = "")
        }
        _lookupResult.value = null
    }

    fun saveContact(entry: DirectoryEntry) {
        viewModelScope.launch {
            val res = userRepository.saveContact(entry)
            if (res.isSuccess) {
                val label = entry.displayName.takeIf { it.isNotBlank() } ?: "@${entry.username}"
                _actionMessage.value = "$label guardado en tu agenda."
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo guardar."
            }
        }
    }

    fun saveContactFromChatPeer(
        peerUid: String,
        displayName: String,
        username: String?,
        avatarUrl: String?
    ) {
        if (peerUid.isBlank() || peerUid == currentUserId) return
        val livePeer = _peerProfiles.value[peerUid]
        val resolvedName = livePeer?.displayName?.takeIf { it.isNotBlank() }
            ?: displayName.takeIf { it.isNotBlank() }
            ?: "Contacto VYB"
        val resolvedUsername = livePeer?.username?.takeIf { it.isNotBlank() }
            ?: username?.takeIf { it.isNotBlank() }
            ?: "vyb_${peerUid.take(6)}"
        val resolvedAvatar = livePeer?.avatarUrl?.takeIf { it.isNotBlank() } ?: avatarUrl
        saveContact(
            DirectoryEntry(
                uid = peerUid,
                displayName = resolvedName,
                username = resolvedUsername,
                avatarUrl = resolvedAvatar
            )
        )
    }

    fun removeContact(contactUid: String) {
        viewModelScope.launch {
            val res = userRepository.removeContact(contactUid)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar."
            }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            val res = chatRepository.deleteChat(chatId)
            if (res.isSuccess) {
                lastLiveBombsByChat.remove(chatId)
                cachedMessagesByChat.remove(chatId)
                _explodedBombTombstones.update { it - chatId }
                if (_selectedChatId.value == chatId) {
                    _selectedChatId.value = null
                }
                _actionMessage.value = "Conversación eliminada."
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el chat."
            }
        }
    }

    fun startDirectChat(
        currentUser: PublicUser,
        peerUid: String,
        peerName: String,
        peerAvatar: String?,
        initialMessage: String? = null,
        onOpened: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.getOrCreateDirectChatModel(currentUser, peerUid, peerName, peerAvatar)
            if (res.isSuccess) {
                val realChat = res.getOrThrow()
                _chatFilter.value = ChatFilter.ALL
                _selectedChatId.value = realChat.id
                if (!initialMessage.isNullOrBlank()) {
                    val sendRes = chatRepository.sendTextMessage(realChat, currentUser, initialMessage)
                    if (sendRes.isFailure) {
                        _errorMessage.value = sendRes.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar el mensaje inicial."
                    }
                }
                onOpened(realChat.id)
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al abrir chat."
            }
        }
    }

    fun ensureObservingPublicProfile(peerUid: String) {
        if (peerUid.isBlank() || peerUid == currentUserId) return
        if (peerObserverJobs[peerUid]?.isActive == true) return
        val job = viewModelScope.launch {
            try {
                userRepository.observePublicProfile(peerUid)
                    .catch { error ->
                        if (error is CancellationException) throw error
                        emit(null)
                    }
                    .collect { profile ->
                        if (profile != null) {
                            _peerProfiles.update { it + (peerUid to profile) }
                        }
                    }
            } finally {
                peerObserverJobs.remove(peerUid)
            }
        }
        peerObserverJobs[peerUid] = job
    }

    fun createGroupChat(
        currentUser: PublicUser,
        title: String,
        contacts: List<SavedContact>,
        onCreated: (String) -> Unit = {}
    ) {
        createGroupChatWithMembers(
            currentUser = currentUser,
            title = title,
            members = contacts.map { Triple(it.contactUid, it.displayName, it.avatarUrl) },
            onCreated = onCreated
        )
    }

    fun createGroupChatWithMembers(
        currentUser: PublicUser,
        title: String,
        members: List<Triple<String, String, String?>>,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.createGroupChat(currentUser, title, members)
            if (res.isSuccess) {
                val id = res.getOrThrow()
                _chatFilter.value = ChatFilter.ALL
                _selectedChatId.value = id
                onCreated(id)
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al crear grupo."
            }
        }
    }

    fun addGroupParticipants(
        chatId: String,
        members: List<Triple<String, String, String?>>,
        onDone: () -> Unit = {}
    ) {
        if (members.isEmpty()) return
        viewModelScope.launch {
            val res = chatRepository.addGroupParticipants(chatId, members)
            if (res.isSuccess) {
                _actionMessage.value = if (members.size == 1) {
                    "${members.first().second} se unió al grupo."
                } else {
                    "Se agregaron ${members.size} integrantes al grupo."
                }
                onDone()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudieron agregar integrantes."
            }
        }
    }

    fun leaveGroup(chatId: String, actorName: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            liveLocationTrackerJobs.remove(chatId)?.cancel()
            val res = chatRepository.leaveGroup(chatId, actorName)
            if (res.isSuccess) {
                lastLiveBombsByChat.remove(chatId)
                cachedMessagesByChat.remove(chatId)
                _explodedBombTombstones.update { it - chatId }
                if (_selectedChatId.value == chatId) {
                    _selectedChatId.value = null
                }
                _actionMessage.value = "Saliste del grupo."
                onDone()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo salir del grupo."
            }
        }
    }

    fun deleteGroup(chatId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            liveLocationTrackerJobs.remove(chatId)?.cancel()
            val res = chatRepository.deleteGroup(chatId)
            if (res.isSuccess) {
                lastLiveBombsByChat.remove(chatId)
                cachedMessagesByChat.remove(chatId)
                _explodedBombTombstones.update { it - chatId }
                if (_selectedChatId.value == chatId) {
                    _selectedChatId.value = null
                }
                _actionMessage.value = "Grupo eliminado permanentemente."
                onDone()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el grupo."
            }
        }
    }

    fun startLiveLocationSharing(
        context: Context,
        chat: Chat,
        sender: PublicUser,
        durationMin: Int
    ) {
        viewModelScope.launch {
            _isStartingLiveLocation.value = true
            try {
                val helper = LocationHelper(context)
                val locResult = helper.fetchPrivateLocation()
                if (locResult.isFailure) {
                    _errorMessage.value = locResult.exceptionOrNull()?.localizedMessage
                        ?: "Activa el GPS para compartir tu ubicación en tiempo real."
                    return@launch
                }
                val info = locResult.getOrThrow()
                val startRes = chatRepository.startLiveLocationShare(
                    chat = chat,
                    sender = sender,
                    latitude = info.latitude,
                    longitude = info.longitude,
                    accuracyMeters = 15.0,
                    durationMin = durationMin
                )
                if (startRes.isFailure) {
                    _errorMessage.value = startRes.exceptionOrNull()?.localizedMessage
                        ?: "No se pudo iniciar la ubicación en tiempo real."
                    return@launch
                }
                val expiresAt = startRes.getOrThrow()
                _actionMessage.value = "Compartiendo ubicación en vivo (${durationMin} min)."

                liveLocationTrackerJobs.remove(chat.id)?.cancel()
                val trackerJob = viewModelScope.launch {
                    try {
                        helper.observeLiveLocationUpdates(intervalMs = 5000L)
                            .catch { /* keep quiet if GPS pauses temporarily */ }
                            .collect { location ->
                                val nowMs = System.currentTimeMillis()
                                if (nowMs >= expiresAt.toDate().time) {
                                    chatRepository.stopLiveLocationShare(chat.id)
                                    liveLocationTrackerJobs.remove(chat.id)?.cancel()
                                    return@collect
                                }
                                chatRepository.updateLiveLocationCoordinates(
                                    chat = chat,
                                    sender = sender,
                                    latitude = location.latitude,
                                    longitude = location.longitude,
                                    accuracyMeters = if (location.hasAccuracy()) location.accuracy.toDouble() else null,
                                    expiresAt = expiresAt
                                )
                            }
                    } finally {
                        liveLocationTrackerJobs.remove(chat.id)
                    }
                }
                liveLocationTrackerJobs[chat.id] = trackerJob
            } finally {
                _isStartingLiveLocation.value = false
            }
        }
    }

    fun stopLiveLocationSharing(chatId: String) {
        liveLocationTrackerJobs.remove(chatId)?.cancel()
        viewModelScope.launch {
            val res = chatRepository.stopLiveLocationShare(chatId)
            if (res.isSuccess) {
                _actionMessage.value = "Dejaste de compartir tu ubicación en vivo."
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo detener la ubicación en vivo."
            }
        }
    }

    fun sendMessageOrCommand(
        chat: Chat,
        sender: PublicUser,
        senderPhone: String?,
        rawText: String,
        bombDurationSec: Int? = null,
        senderBank: String? = null,
        unlockConfig: MessageUnlockConfig? = null,
        replyToMessage: ChatMessage? = null,
        onMentionAssistant: (String) -> Unit
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return

        if (unlockConfig == null && (
                trimmed.startsWith("@asistente", ignoreCase = true) ||
                    trimmed.startsWith("@vyb", ignoreCase = true)
                )
        ) {
            val prompt = trimmed.substringAfter(" ", "").ifBlank { "Resume este chat por favor." }
            onMentionAssistant(prompt)
            return
        }

        if (unlockConfig == null) {
            val splitRegex = Regex("^/(?:dividir|cobrar)\\s+(\\d+)(?:\\s+por\\s+(.+))?$", RegexOption.IGNORE_CASE)
            val match = splitRegex.matchEntire(trimmed)
            if (match != null) {
                val amount = match.groupValues[1].toLongOrNull() ?: 0L
                val reason = match.groupValues.getOrNull(2)?.ifBlank { "Cuenta compartida" } ?: "Cuenta compartida"
                if (amount > 0L) {
                    sendBillSplit(
                        chat = chat,
                        sender = sender,
                        title = reason,
                        subtotalColones = amount,
                        includeServiceTenPercent = false,
                        splitCount = chat.participantUids.size.coerceAtLeast(2)
                    )
                    return
                }
            }
        }

        lastKnownSender = sender
        val resolvedBomb = if (unlockConfig != null) null else bombDurationSec

        if (unlockConfig == null && !_isNetworkOnline.value) {
            enqueueOfflineTextMessage(
                chat = chat,
                sender = sender,
                text = trimmed,
                bombDurationSec = resolvedBomb,
                initialStatus = QueuedTextMessage.STATUS_PENDING
            )
            return
        }

        viewModelScope.launch {
            val res = chatRepository.sendTextMessage(
                chat = chat,
                sender = sender,
                text = trimmed,
                bombDurationSec = resolvedBomb,
                unlockConfig = unlockConfig,
                replyToMessage = replyToMessage
            )
            if (res.isFailure) {
                val err = res.exceptionOrNull()
                if (unlockConfig == null && OfflineMessageOutboxStore.isNetworkOrTransientFailure(err)) {
                    enqueueOfflineTextMessage(
                        chat = chat,
                        sender = sender,
                        text = trimmed,
                        bombDurationSec = resolvedBomb,
                        initialStatus = if (_isNetworkOnline.value) {
                            QueuedTextMessage.STATUS_FAILED
                        } else {
                            QueuedTextMessage.STATUS_PENDING
                        }
                    )
                } else {
                    _errorMessage.value = err?.localizedMessage ?: "Error al enviar mensaje."
                }
            }
        }
    }

    fun sendMediaAttachment(
        context: Context,
        chat: Chat,
        sender: PublicUser,
        uri: Uri,
        caption: String? = null,
        bombDurationSec: Int? = null,
        isHd: Boolean = false,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prep = MediaUtils.prepareMediaPayload(context, uri, isHd = isHd)
            if (prep.isFailure) {
                _errorMessage.value = prep.exceptionOrNull()?.localizedMessage ?: "No se pudo adjuntar."
                onResult(false)
                return@launch
            }
            val res = chatRepository.sendMediaMessage(chat, sender, prep.getOrThrow(), caption, bombDurationSec)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al enviar multimedia."
                onResult(false)
            } else {
                onResult(true)
            }
        }
    }

    fun sendGifAttachment(
        chat: Chat,
        sender: PublicUser,
        gif: com.example.core.GiphyGifItem,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.sendGifMessage(
                chat = chat,
                sender = sender,
                gifUrl = gif.fullUrl,
                aspectRatio = gif.aspectRatio.toDouble(),
                title = gif.title
            )
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al enviar GIF."
                onResult(false)
            } else {
                onResult(true)
            }
        }
    }

    fun sendCustomSticker(
        chat: Chat,
        sender: PublicUser,
        record: com.example.core.CustomStickerRecord,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val payload = com.example.core.StickerCreatorEngine.prepareStickerUploadPayload(record)
            if (payload == null) {
                _errorMessage.value = "No se pudo preparar el sticker para enviar."
                onResult(false)
                return@launch
            }
            val res = chatRepository.sendStickerMessage(
                chat = chat,
                sender = sender,
                payload = payload,
                isVideo = record.isVideo,
                hasSound = record.hasSound,
                durationSec = record.durationSec,
                label = record.label
            )
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al enviar sticker."
                onResult(false)
            } else {
                onResult(true)
            }
        }
    }

    /**
     * Handles GIFs and static/animated transparent stickers inserted directly from external keyboards
     * such as Gboard and Samsung Keyboard via Android Rich Content APIs.
     */
    fun sendExternalRichMediaUri(
        context: Context,
        chat: Chat,
        sender: PublicUser,
        uri: Uri,
        declaredMimeType: String? = null,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val rawBytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }.getOrNull()
            }
            if (rawBytes == null || rawBytes.isEmpty() || rawBytes.size > MediaUtils.MAX_MEDIA_BYTES) {
                _errorMessage.value = "No se pudo leer el contenido del teclado externo."
                onResult(false)
                return@launch
            }

            val detectedMime = (
                MediaUtils.inferMimeFromSignature(rawBytes)
                    ?: declaredMimeType
                    ?: context.contentResolver.getType(uri)
                    ?: "image/png"
                ).lowercase(java.util.Locale.ROOT)

            val res = when {
                detectedMime == "image/gif" -> {
                    val preview = com.example.core.StickerCreatorEngine.encodeSmallImageToDataUri(rawBytes, "image/gif")
                        ?: com.example.core.StickerCreatorEngine.buildTransparentThumbnailDataUri(rawBytes)
                    val payload = com.example.core.EncodedMediaPayload(
                        mimeType = "image/gif",
                        previewDataUri = preview,
                        fullBytes = rawBytes,
                        aspectRatio = 1.2,
                        isVideo = false
                    )
                    chatRepository.sendLocalGifMessage(chat, sender, payload)
                }

                detectedMime == "image/webp" || detectedMime == "image/png" -> {
                    val preview = com.example.core.StickerCreatorEngine.encodeSmallImageToDataUri(rawBytes, detectedMime)
                        ?: com.example.core.StickerCreatorEngine.buildTransparentThumbnailDataUri(rawBytes)
                    val payload = com.example.core.EncodedMediaPayload(
                        mimeType = detectedMime,
                        previewDataUri = preview,
                        fullBytes = rawBytes,
                        aspectRatio = 1.0,
                        isVideo = false
                    )
                    chatRepository.sendStickerMessage(
                        chat = chat,
                        sender = sender,
                        payload = payload,
                        isVideo = false,
                        hasSound = false,
                        label = "Sticker"
                    )
                }

                detectedMime.startsWith("video/") -> {
                    val durationSec = (kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        MediaUtils.readVideoDurationMs(context, uri)
                    } / 1000L).toInt().coerceIn(1, 300)
                    val payload = com.example.core.EncodedMediaPayload(
                        mimeType = detectedMime,
                        previewDataUri = null,
                        fullBytes = rawBytes,
                        aspectRatio = 1.0,
                        isVideo = true
                    )
                    chatRepository.sendStickerMessage(
                        chat = chat,
                        sender = sender,
                        payload = payload,
                        isVideo = true,
                        hasSound = true,
                        durationSec = durationSec,
                        label = "Sticker con sonido"
                    )
                }

                else -> {
                    val prep = MediaUtils.prepareMediaPayload(context, uri, isHd = false)
                    if (prep.isFailure) {
                        Result.failure(prep.exceptionOrNull() ?: IllegalStateException("Formato no compatible"))
                    } else {
                        chatRepository.sendMediaMessage(chat, sender, prep.getOrThrow(), caption = null)
                    }
                }
            }

            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar el sticker o GIF."
                onResult(false)
            } else {
                onResult(true)
            }
        }
    }

    fun sendVoiceMessage(
        chat: Chat,
        sender: PublicUser,
        audioFile: File,
        durationSec: Int,
        bombDurationSec: Int? = null,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSendingAudio.value = true
            try {
                val prep = MediaUtils.prepareAudioPayload(audioFile)
                if (prep.isFailure) {
                    _errorMessage.value = prep.exceptionOrNull()?.localizedMessage ?: "No se pudo procesar la nota de voz."
                    return@launch
                }
                val res = chatRepository.sendAudioMessage(chat, sender, prep.getOrThrow(), durationSec, bombDurationSec)
                if (res.isSuccess) {
                    runCatching { audioFile.delete() }
                    onSent()
                } else {
                    _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al enviar nota de voz."
                }
            } finally {
                _isSendingAudio.value = false
            }
        }
    }

    fun setTypingStatus(chatId: String, status: String) {
        if (chatId.isBlank()) return
        val normalized = when (status) {
            "typing", "recording", "idle" -> status
            else -> "idle"
        }
        val now = System.currentTimeMillis()
        val sameChat = lastTypingChatId == chatId
        val sameStatus = sameChat && lastTypingStatusSent == normalized

        if (normalized == "idle") {
            typingIdleJob?.cancel()
            typingIdleJob = null
            if (sameStatus) return
            lastTypingChatId = chatId
            lastTypingStatusSent = "idle"
            lastTypingSentAtMs = now
            viewModelScope.launch {
                chatRepository.updateTypingStatus(chatId, "idle")
            }
            return
        }

        // Schedule auto-idle fallback if user stops typing/recording without closing chat
        typingIdleJob?.cancel()
        typingIdleJob = viewModelScope.launch {
            delay(if (normalized == "recording") 8_500L else 4_500L)
            if (lastTypingChatId == chatId && lastTypingStatusSent != "idle") {
                lastTypingStatusSent = "idle"
                lastTypingSentAtMs = System.currentTimeMillis()
                chatRepository.updateTypingStatus(chatId, "idle")
            }
        }

        // Throttle repeated heartbeats of the same status to at most once every 3.5 seconds
        if (sameStatus && (now - lastTypingSentAtMs) < 3_500L) {
            return
        }
        lastTypingChatId = chatId
        lastTypingStatusSent = normalized
        lastTypingSentAtMs = now
        viewModelScope.launch {
            chatRepository.updateTypingStatus(chatId, normalized)
        }
    }

    fun forwardMessageToChats(
        sourceMessage: ChatMessage,
        targetChats: List<Chat>,
        sender: PublicUser,
        onDone: (successCount: Int, failureCount: Int) -> Unit = { _, _ -> }
    ) {
        if (targetChats.isEmpty()) {
            onDone(0, 0)
            return
        }
        viewModelScope.launch {
            var ok = 0
            var fail = 0
            targetChats.distinctBy { it.id }.forEach { target ->
                val res = chatRepository.forwardMessage(sourceMessage, target, sender)
                if (res.isSuccess) {
                    ok++
                } else {
                    fail++
                }
            }
            if (ok > 0 && fail == 0) {
                _actionMessage.value = if (ok == 1) {
                    "Mensaje reenviado"
                } else {
                    "Mensaje reenviado a $ok chats"
                }
            } else if (ok > 0) {
                _actionMessage.value = "Reenviado a $ok chats ($fail fallaron)"
            } else {
                _errorMessage.value = "No se pudo reenviar el mensaje."
            }
            onDone(ok, fail)
        }
    }

    fun sendDocumentAttachment(
        context: Context,
        chat: Chat,
        sender: PublicUser,
        uri: Uri,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val prep = MediaUtils.prepareDocumentPayload(context, uri)
            if (prep.isFailure) {
                _errorMessage.value = prep.exceptionOrNull()?.localizedMessage ?: "No se pudo leer el documento."
                onResult(false)
                return@launch
            }
            val res = chatRepository.sendDocumentMessage(chat, sender, prep.getOrThrow())
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar el documento."
                onResult(false)
            } else {
                onResult(true)
            }
        }
    }

    fun sendLocationAttachment(
        chat: Chat,
        sender: PublicUser,
        latitude: Double,
        longitude: Double,
        label: String
    ) {
        viewModelScope.launch {
            val res = chatRepository.sendLocationMessage(chat, sender, latitude, longitude, label)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo compartir la ubicación."
            }
        }
    }

    fun sendContactAttachment(
        chat: Chat,
        sender: PublicUser,
        contact: SavedContact
    ) {
        viewModelScope.launch {
            val res = chatRepository.sendContactMessage(chat, sender, contact)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo compartir el contacto."
            }
        }
    }

    fun sendPoll(
        chat: Chat,
        sender: PublicUser,
        question: String,
        options: List<String>,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.sendPollMessage(chat, sender, question, options)
            if (res.isSuccess) {
                onSent()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo crear la encuesta."
            }
        }
    }

    fun votePollOption(chatId: String, messageId: String, optionIndex: Int) {
        viewModelScope.launch {
            val res = chatRepository.votePollOption(chatId, messageId, optionIndex)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo registrar tu voto."
            }
        }
    }

    fun openDocumentAttachment(
        context: Context,
        message: ChatMessage,
        loadFullMediaFile: suspend (String) -> File?,
        onStatus: (Boolean) -> Unit = {}
    ) {
        val mediaId = message.mediaId
        if (mediaId.isNullOrBlank()) {
            _errorMessage.value = "El documento no está disponible."
            return
        }
        viewModelScope.launch {
            onStatus(true)
            try {
                val downloaded = loadFullMediaFile(mediaId)
                if (downloaded == null || !downloaded.exists()) {
                    _errorMessage.value = "No se pudo descargar el documento."
                    return@launch
                }
                val bytes = withContext(Dispatchers.IO) { downloaded.readBytes() }
                val mime = message.documentMimeType ?: "application/octet-stream"
                val shareable = MediaUtils.writeShareableDocumentFile(
                    context = context,
                    mediaId = mediaId,
                    mimeType = mime,
                    bytes = bytes,
                    preferredName = message.documentName
                )
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    shareable
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    _errorMessage.value = "No tienes una aplicación instalada para abrir este archivo (${message.documentName ?: "documento"})."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "No se pudo abrir el documento."
            } finally {
                onStatus(false)
            }
        }
    }

    fun editMessage(
        chatId: String,
        message: ChatMessage,
        newText: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.editTextMessage(chatId, message, newText)
            if (res.isSuccess) {
                _actionMessage.value = "Mensaje editado."
                onDone()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo editar el mensaje."
            }
        }
    }

    fun deleteMessageForEveryone(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            val res = chatRepository.deleteMessageForEveryone(chatId, message)
            if (res.isSuccess) {
                _actionMessage.value = "Mensaje eliminado para ambos."
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar el mensaje."
            }
        }
    }

    fun transformMessageUnlockConfig(
        chatId: String,
        message: ChatMessage,
        unlockConfig: MessageUnlockConfig,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.transformUnreadMessageUnlockConfig(chatId, message, unlockConfig)
            if (res.isSuccess) {
                _actionMessage.value = "Llave aplicada al mensaje."
                onDone()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo transformar el mensaje (puede que ya haya sido leído)."
            }
        }
    }

    fun unlockLockedMessage(
        chatId: String,
        message: ChatMessage,
        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.unlockLockedMessage(chatId, message)
            if (res.isSuccess) {
                onResult(true)
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "Todavía no se cumplen las condiciones para abrir este mensaje."
                onResult(false)
            }
        }
    }

    fun refreshForegroundLocationForUnlock(
        context: Context,
        silent: Boolean = false,
        onResolved: (Pair<Double, Double>?) -> Unit = {}
    ) {
        if (_isCheckingUnlockLocation.value) return
        viewModelScope.launch {
            _isCheckingUnlockLocation.value = true
            try {
                val res = LocationHelper(context).fetchPrivateLocation()
                if (res.isSuccess) {
                    val info = res.getOrThrow()
                    val coords = info.latitude to info.longitude
                    _unlockCheckLocation.value = coords
                    onResolved(coords)
                } else {
                    if (!silent) {
                        _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                            ?: "Activa el GPS para comprobar tu ubicación."
                    }
                    onResolved(null)
                }
            } finally {
                _isCheckingUnlockLocation.value = false
            }
        }
    }

    fun triggerBombMessage(chatId: String, messageId: String) {
        if (!triggeringBombIds.add(messageId)) return
        viewModelScope.launch {
            val res = chatRepository.triggerBombMessage(chatId, messageId)
            if (res.isFailure) {
                triggeringBombIds.remove(messageId)
            }
        }
    }

    fun markBombExplodedTombstone(chatId: String, message: ChatMessage) {
        if (chatId.isBlank() || message.id.isBlank()) return
        val sanitized = ChatMessage(
            id = message.id,
            chatId = chatId,
            participantUids = message.participantUids,
            senderId = message.senderId,
            senderName = message.senderName,
            messageType = "bomb_destroyed_ghost",
            text = "",
            bombDurationSec = message.bombDurationSec,
            bombTriggeredAt = message.bombTriggeredAt,
            createdAt = message.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        _explodedBombTombstones.update { current ->
            val list = current[chatId].orEmpty()
            if (list.any { it.id == sanitized.id }) current
            else current + (chatId to (list + sanitized))
        }
    }

    fun explodeBombMessage(
        chatId: String,
        message: ChatMessage,
        delayMs: Long = 0L,
        cacheDir: File? = null
    ) {
        com.example.core.BitmapMemoryCache.evictAllForMedia(
            dataUri = message.mediaPreviewData,
            mediaId = message.mediaId,
            cacheDir = cacheDir
        )
        if (!explodingBombIds.add(message.id)) return
        viewModelScope.launch {
            if (delayMs > 0L) {
                delay(delayMs)
            }
            val res = chatRepository.explodeBombMessage(chatId, message)
            if (res.isFailure) {
                explodingBombIds.remove(message.id)
            }
        }
    }

    fun sendSinpeCard(
        chat: Chat,
        sender: PublicUser,
        senderPhone: String?,
        totalAmount: Long,
        splitCount: Int,
        reason: String,
        senderBank: String? = null
    ) {
        viewModelScope.launch {
            val res = chatRepository.sendSinpeCardMessage(
                chat = chat,
                sender = sender,
                senderPhone = senderPhone,
                totalAmount = totalAmount,
                splitCount = splitCount,
                reason = reason,
                senderBank = senderBank
            )
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al generar cobro SINPE."
            }
        }
    }

    fun authorizeSinpePayment(chatId: String, message: ChatMessage) {
        toggleBillSplitSettled(chatId, message)
    }

    fun sendBillSplit(
        chat: Chat,
        sender: PublicUser,
        title: String,
        subtotalColones: Long,
        includeServiceTenPercent: Boolean,
        splitCount: Int,
        itemBreakdown: List<String> = emptyList(),
        receiptPreviewData: String? = null,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = chatRepository.sendBillSplitMessage(
                chat = chat,
                sender = sender,
                title = title,
                subtotalColones = subtotalColones,
                includeServiceTenPercent = includeServiceTenPercent,
                splitCount = splitCount,
                itemBreakdown = itemBreakdown,
                receiptPreviewData = receiptPreviewData
            )
            if (res.isSuccess) {
                onSent()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo crear la división de cuenta."
            }
        }
    }

    fun toggleBillSplitSettled(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            val res = chatRepository.toggleBillSplitSettled(chatId, message)
            if (res.isSuccess) {
                if (res.getOrDefault(false)) {
                    _actionMessage.value = "Tu parte quedó marcada como saldada."
                }
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo actualizar el estado de la cuenta."
            }
        }
    }

    fun sendBuzz(
        chat: Chat,
        sender: PublicUser,
        currentPrivateUser: PrivateUser? = null,
        onSent: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val today = currentDateKey()
            val currentMessages = if (selectedChatId.value == chat.id) {
                (messagesState.value as? UiState.Success)?.data ?: emptyList()
            } else {
                emptyList()
            }
            val priorOptimistic = _optimisticBuzzByChat.value[chat.id]
                ?.takeIf { it.first == today }?.second ?: 0
            val usedBeforeSend = usedDailyBuzzCountForChat(
                chat = chat,
                messages = currentMessages,
                currentUid = currentUserId,
                optimisticUsedToday = priorOptimistic
            )
            val res = chatRepository.sendBuzzMessage(chat, sender)
            if (res.isSuccess) {
                val nextUsed = (usedBeforeSend + 1).coerceAtMost(MAX_BUZZ_PER_DAY.toInt())
                _optimisticBuzzByChat.value = _optimisticBuzzByChat.value + (chat.id to (today to nextUsed))
                onSent()
            } else {
                val msg = res.exceptionOrNull()?.localizedMessage ?: "No se pudo enviar el bip."
                if (msg.contains("3 bips", ignoreCase = true) ||
                    msg.contains("2 bips", ignoreCase = true) ||
                    msg.contains("zumbidos", ignoreCase = true)
                ) {
                    _optimisticBuzzByChat.value = _optimisticBuzzByChat.value +
                        (chat.id to (today to MAX_BUZZ_PER_DAY.toInt()))
                }
                _errorMessage.value = msg
            }
        }
    }

    fun markBuzzMessagesProcessed(chatId: String, messageIds: List<String>) {
        val pending = messageIds.filter { id ->
            id.isNotBlank() && inFlightBuzzProcessedIds.add("$chatId:$id")
        }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            val res = chatRepository.markBuzzMessagesProcessed(chatId, pending)
            if (res.isFailure) {
                pending.forEach { inFlightBuzzProcessedIds.remove("$chatId:$it") }
            }
        }
    }

    fun shareAiSummary(chat: Chat, sender: PublicUser, summary: StructuredChatSummary) {
        viewModelScope.launch {
            val res = chatRepository.shareAiSummaryMessage(chat, sender, summary)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Error al compartir resumen."
            }
        }
    }

    fun pinMessage(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            val res = chatRepository.pinMessage(chatId, message)
            if (res.isSuccess) {
                _actionMessage.value = "Mensaje fijado en la conversación"
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo fijar el mensaje."
            }
        }
    }

    fun unpinMessage(chatId: String) {
        viewModelScope.launch {
            val res = chatRepository.unpinMessage(chatId)
            if (res.isSuccess) {
                _actionMessage.value = "Mensaje desfijado"
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo desfijar el mensaje."
            }
        }
    }

    fun setDisappearingDuration(chatId: String, option: DisappearingDurationOption) {
        viewModelScope.launch {
            val res = chatRepository.setDisappearingDuration(chatId, option.durationSec)
            if (res.isSuccess) {
                _actionMessage.value = if (option == DisappearingDurationOption.OFF) {
                    "Mensajes temporales desactivados"
                } else {
                    "Mensajes temporales: ${option.label}"
                }
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo actualizar los mensajes temporales."
            }
        }
    }

    fun updateGroupControls(
        chatId: String,
        groupDescription: String? = null,
        onlyAdminsCanSend: Boolean? = null,
        adminUids: List<String>? = null,
        regenerateInviteCode: Boolean = false
    ) {
        viewModelScope.launch {
            val newCode = if (regenerateInviteCode) chatRepository.generateGroupInviteCode() else null
            val res = chatRepository.updateGroupControls(
                chatId = chatId,
                groupDescription = groupDescription,
                onlyAdminsCanSend = onlyAdminsCanSend,
                adminUids = adminUids,
                inviteCode = newCode
            )
            if (res.isSuccess) {
                _actionMessage.value = if (regenerateInviteCode) {
                    "Código de invitación actualizado"
                } else {
                    "Ajustes del grupo guardados"
                }
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudieron actualizar los ajustes del grupo."
            }
        }
    }

    fun syncMutedChatIds(mutedIds: Set<String>) {
        viewModelScope.launch {
            userRepository.syncMutedChatIds(mutedIds)
        }
    }

    fun syncArchivedChatIds(archivedIds: Set<String>) {
        viewModelScope.launch {
            userRepository.syncArchivedChatIds(archivedIds)
        }
    }

    fun syncLockedChatIds(lockedIds: Set<String>) {
        viewModelScope.launch {
            userRepository.syncLockedChatIds(lockedIds)
        }
    }

    fun syncHideNotificationPreviews(hide: Boolean) {
        viewModelScope.launch {
            userRepository.syncHideNotificationPreviews(hide)
        }
    }

    fun publishVybNote(
        author: PublicUser,
        text: String,
        moodEmoji: String? = null,
        musicTrackLabel: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        val repo = vybNoteRepository ?: return
        viewModelScope.launch {
            val res = repo.publishNote(
                author = author,
                text = text,
                moodEmoji = moodEmoji,
                musicTrackLabel = musicTrackLabel
            )
            if (res.isSuccess) {
                _actionMessage.value = "Nota VYB publicada por 24h"
                onSuccess()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo publicar tu nota."
            }
        }
    }

    fun deleteOwnVybNote(onSuccess: () -> Unit = {}) {
        val repo = vybNoteRepository ?: return
        viewModelScope.launch {
            val res = repo.deleteOwnNote()
            if (res.isSuccess) {
                _actionMessage.value = "Nota eliminada"
                onSuccess()
            } else {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo eliminar tu nota."
            }
        }
    }

    fun toggleVybNoteReaction(note: VybNote, reactionKey: String) {
        val repo = vybNoteRepository ?: return
        viewModelScope.launch {
            val res = repo.toggleNoteReaction(note, reactionKey)
            if (res.isFailure) {
                _errorMessage.value = res.exceptionOrNull()?.localizedMessage ?: "No se pudo reaccionar a la nota."
            }
        }
    }

    private fun formatFirestoreMessage(error: Throwable, fallback: String): String {
        val raw = error.localizedMessage ?: error.message ?: ""
        return when {
            raw.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Sin permisos para abrir esta sección. Inicia sesión de nuevo o revisa tu conexión."
            raw.contains("UNAVAILABLE", ignoreCase = true) || raw.contains("network", ignoreCase = true) ->
                "Sin conexión estable. Reintentando automáticamente..."
            raw.isNotBlank() -> raw
            else -> fallback
        }
    }

    @Immutable
    data class MessageGroupingMeta(
        val showDateDivider: Boolean,
        val dateLabel: String,
        val dayKey: String,
        val isGroupedWithPrevious: Boolean,
        val isGroupedWithNext: Boolean,
        val topSpacingDp: Int
    )

    companion object {
        const val MAX_BUZZ_PER_DAY = 3L
        const val RECENT_BUZZ_ALERT_WINDOW_MS = 120_000L

        val costaRicaTimeZone: TimeZone = TimeZone.getTimeZone("America/Costa_Rica")

        fun currentDateKey(nowMillis: Long = System.currentTimeMillis()): String =
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                timeZone = costaRicaTimeZone
            }.format(java.util.Date(nowMillis))

        fun countBuzzesSentTodayByUser(
            messages: List<ChatMessage>,
            currentUid: String,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            if (currentUid.isBlank()) return 0
            val today = currentDateKey(nowMillis)
            return messages.count { msg ->
                msg.messageType == "buzz" &&
                    msg.senderId == currentUid &&
                    msg.deletedForEveryone != true &&
                    (msg.createdAt == null || currentDateKey(msg.createdAt.toDate().time) == today)
            }
        }

        fun usedDailyBuzzCountForChat(
            chat: Chat,
            messages: List<ChatMessage> = emptyList(),
            currentUid: String = "",
            optimisticUsedToday: Int = 0,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            if (currentUid.isBlank()) return 0
            val today = currentDateKey(nowMillis)
            val fromChat = if (chat.buzzDates[currentUid] == today) {
                (chat.buzzCounts[currentUid] ?: 0L).toInt().coerceAtLeast(0)
            } else {
                0
            }
            val fromMessages = countBuzzesSentTodayByUser(messages, currentUid, nowMillis)
            return maxOf(fromChat, fromMessages, optimisticUsedToday.coerceAtLeast(0))
                .coerceIn(0, MAX_BUZZ_PER_DAY.toInt())
        }

        fun remainingDailyBuzzCountForChat(
            chat: Chat,
            messages: List<ChatMessage> = emptyList(),
            currentUid: String = "",
            optimisticUsedToday: Int = 0,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            val used = usedDailyBuzzCountForChat(
                chat = chat,
                messages = messages,
                currentUid = currentUid,
                optimisticUsedToday = optimisticUsedToday,
                nowMillis = nowMillis
            )
            return (MAX_BUZZ_PER_DAY.toInt() - used).coerceIn(0, MAX_BUZZ_PER_DAY.toInt())
        }

        /**
         * Determines whether an incoming Bip message should trigger vibration/shake for [currentUid].
         * Returns false if the user already processed it in Firestore, already read it historically,
         * sent it themselves, or if it is older than [RECENT_BUZZ_ALERT_WINDOW_MS].
         */
        fun shouldTriggerBuzzAlert(
            message: ChatMessage,
            currentUid: String,
            nowMillis: Long = System.currentTimeMillis()
        ): Boolean {
            if (currentUid.isBlank()) return false
            if (message.messageType != "buzz" || message.deletedForEveryone == true) return false
            if (message.senderId == currentUid) return false
            if (currentUid in message.buzzProcessedBy) return false
            if (currentUid in message.readBy) return false
            val createdAtMs = message.createdAt?.toDate()?.time ?: return true
            return (nowMillis - createdAtMs) in -30_000L..RECENT_BUZZ_ALERT_WINDOW_MS
        }

        fun usedDailyBuzzCount(
            privateUser: PrivateUser?,
            messages: List<ChatMessage> = emptyList(),
            currentUid: String = "",
            optimisticUsedToday: Int = 0,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            val today = currentDateKey(nowMillis)
            val fromPrivate = if (privateUser?.buzzDailyDate == today) {
                privateUser.buzzDailyCount.toInt().coerceAtLeast(0)
            } else {
                0
            }
            val fromMessages = countBuzzesSentTodayByUser(messages, currentUid, nowMillis)
            return maxOf(fromPrivate, fromMessages, optimisticUsedToday.coerceAtLeast(0))
                .coerceIn(0, MAX_BUZZ_PER_DAY.toInt())
        }

        fun remainingDailyBuzzCount(privateUser: PrivateUser?): Int {
            val today = currentDateKey()
            val used = if (privateUser?.buzzDailyDate == today) privateUser.buzzDailyCount else 0L
            return (MAX_BUZZ_PER_DAY - used).coerceIn(0L, MAX_BUZZ_PER_DAY).toInt()
        }

        fun remainingDailyBuzzCount(
            privateUser: PrivateUser?,
            messages: List<ChatMessage>,
            currentUid: String,
            optimisticUsedToday: Int = 0,
            nowMillis: Long = System.currentTimeMillis()
        ): Int {
            val used = usedDailyBuzzCount(
                privateUser = privateUser,
                messages = messages,
                currentUid = currentUid,
                optimisticUsedToday = optimisticUsedToday,
                nowMillis = nowMillis
            )
            return (MAX_BUZZ_PER_DAY.toInt() - used).coerceIn(0, MAX_BUZZ_PER_DAY.toInt())
        }

        fun computeMessageGroupingMeta(
            messages: List<ChatMessage>,
            index: Int,
            nowMillis: Long = System.currentTimeMillis()
        ): MessageGroupingMeta {
            val current = messages[index]
            val prev = messages.getOrNull(index - 1)
            val next = messages.getOrNull(index + 1)

            val currentDayKey = com.example.ui.components.chatMessageDayKey(current.createdAt, nowMillis)
            val prevDayKey = prev?.let { com.example.ui.components.chatMessageDayKey(it.createdAt, nowMillis) }
            val nextDayKey = next?.let { com.example.ui.components.chatMessageDayKey(it.createdAt, nowMillis) }

            val showDateDivider = prev == null || prevDayKey != currentDayKey
            val isGroupedWithPrevious = prev != null && !showDateDivider && prev.senderId == current.senderId
            val isGroupedWithNext = next != null && nextDayKey == currentDayKey && next.senderId == current.senderId
            val topSpacingDp = when {
                showDateDivider -> 0
                isGroupedWithPrevious -> 4
                else -> 12
            }
            return MessageGroupingMeta(
                showDateDivider = showDateDivider,
                dateLabel = com.example.ui.components.formatChatDateDivider(current.createdAt, nowMillis),
                dayKey = currentDayKey,
                isGroupedWithPrevious = isGroupedWithPrevious,
                isGroupedWithNext = isGroupedWithNext,
                topSpacingDp = topSpacingDp
            )
        }

        fun isBuzzPreviewText(rawText: String?): Boolean {
            val clean = rawText?.trim().orEmpty()
            return clean.equals("Bip", ignoreCase = true) ||
                clean == "⚡ ¡Bip!" ||
                clean.equals("Zumbido", ignoreCase = true) ||
                clean == "⚡ ¡Zumbido!"
        }

        fun resolveVisibleLastMessage(chat: Chat, currentUid: String): String {
            val watermark = chat.clearedBeforeAt[currentUid]
            val lastAt = chat.lastMessageAt
            if (watermark != null && lastAt != null) {
                val isBeforeOrEqual = lastAt.seconds < watermark.seconds ||
                    (lastAt.seconds == watermark.seconds && lastAt.nanoseconds <= watermark.nanoseconds)
                if (isBeforeOrEqual) return "Conversación vacía"
            }
            val raw = chat.lastMessageText
            return when {
                raw.contains("Mensaje autodestruido", ignoreCase = true) -> ""
                isBuzzPreviewText(raw) ->
                    if (chat.lastMessageSenderId == currentUid) "Enviaste un bip" else "Te envió un bip"
                else -> raw
            }
        }

        fun resolveChatDisplayTitle(chat: Chat, currentUid: String): String {
            if (chat.chatType == "group" && !chat.title.isNullOrBlank()) return chat.title
            val peerUid = chat.participantUids.firstOrNull { it != currentUid }
            return peerUid?.let { chat.participantNames[it] } ?: chat.title ?: "Chat VYB"
        }

        fun resolveAiSummaryHeaderTopic(
            aiSummaryTopic: String?,
            chat: Chat,
            currentUid: String
        ): String {
            val cleanTopic = aiSummaryTopic?.trim()?.takeIf { it.isNotBlank() }
            return cleanTopic ?: resolveChatDisplayTitle(chat, currentUid)
        }

        fun resolvePeerUid(chat: Chat, currentUid: String): String? =
            chat.participantUids.firstOrNull { it != currentUid }

        fun resolvePeerAvatar(chat: Chat, currentUid: String): String? {
            val peerUid = resolvePeerUid(chat, currentUid) ?: return null
            return chat.participantAvatars[peerUid]
        }

        private fun isTimestampAtOrAfter(candidate: Timestamp?, target: Timestamp?): Boolean {
            if (candidate == null || target == null) return false
            return candidate.seconds > target.seconds ||
                (candidate.seconds == target.seconds && candidate.nanoseconds >= target.nanoseconds)
        }

        fun resolveChatLastMessageStatus(
            chat: Chat,
            currentUid: String,
            readReceiptsEnabled: Boolean
        ): MessageDeliveryStatus {
            val msgTs = chat.lastMessageAt ?: return MessageDeliveryStatus.SENT
            val otherParticipants = chat.participantUids.filter { it != currentUid }
            if (otherParticipants.isEmpty()) return MessageDeliveryStatus.SENT

            if (readReceiptsEnabled) {
                val isRead = otherParticipants.any { peerUid ->
                    val peerUnread = chat.unreadCounts[peerUid] ?: 0L
                    peerUnread == 0L && isTimestampAtOrAfter(chat.lastReadAt[peerUid], msgTs)
                }
                if (isRead) return MessageDeliveryStatus.READ
            }

            val isDelivered = otherParticipants.any { peerUid ->
                isTimestampAtOrAfter(chat.lastDeliveredAt[peerUid], msgTs) ||
                    isTimestampAtOrAfter(chat.lastReadAt[peerUid], msgTs)
            }
            return if (isDelivered) MessageDeliveryStatus.DELIVERED else MessageDeliveryStatus.SENT
        }

        fun resolveMessageDeliveryStatus(
            chat: Chat,
            message: ChatMessage,
            currentUid: String,
            readReceiptsEnabled: Boolean
        ): MessageDeliveryStatus {
            val otherParticipants = chat.participantUids.filter { it != currentUid }
            if (otherParticipants.isEmpty()) return MessageDeliveryStatus.SENT

            val msgTs = message.createdAt
            if (readReceiptsEnabled) {
                val readByPeer = otherParticipants.any { it in message.readBy } ||
                    (msgTs != null && otherParticipants.any { peerUid ->
                        val peerUnread = chat.unreadCounts[peerUid] ?: 0L
                        peerUnread == 0L && isTimestampAtOrAfter(chat.lastReadAt[peerUid], msgTs)
                    })
                if (readByPeer) return MessageDeliveryStatus.READ
            }

            val deliveredToPeer = otherParticipants.any { it in message.deliveredTo } ||
                (msgTs != null && otherParticipants.any { peerUid ->
                    isTimestampAtOrAfter(chat.lastDeliveredAt[peerUid], msgTs) ||
                        isTimestampAtOrAfter(chat.lastReadAt[peerUid], msgTs)
                })
            return if (deliveredToPeer) MessageDeliveryStatus.DELIVERED else MessageDeliveryStatus.SENT
        }

        fun isMessageReadByPeer(
            chat: Chat,
            messageCreatedAt: com.google.firebase.Timestamp?,
            currentUid: String,
            readReceiptsEnabled: Boolean
        ): Boolean {
            if (!readReceiptsEnabled) return false
            val msgTs = messageCreatedAt ?: return false
            val otherParticipants = chat.participantUids.filter { it != currentUid }
            if (otherParticipants.isEmpty()) return false
            return otherParticipants.any { peerUid ->
                val peerUnread = chat.unreadCounts[peerUid] ?: 0L
                peerUnread == 0L && isTimestampAtOrAfter(chat.lastReadAt[peerUid], msgTs)
            }
        }

        const val EDIT_WINDOW_SECONDS = 3600L

        fun canEditMessage(
            message: ChatMessage,
            currentUid: String,
            nowSeconds: Long = System.currentTimeMillis() / 1000L
        ): Boolean {
            if (message.senderId != currentUid) return false
            if (message.messageType != "text") return false
            if (message.deletedForEveryone == true) return false
            if (message.bombDurationSec != null) return false
            val createdSec = message.createdAt?.seconds ?: return true
            val elapsed = (nowSeconds - createdSec).coerceAtLeast(0L)
            return elapsed <= EDIT_WINDOW_SECONDS
        }

        fun remainingEditMinutes(
            message: ChatMessage,
            nowSeconds: Long = System.currentTimeMillis() / 1000L
        ): Int {
            val createdSec = message.createdAt?.seconds ?: return 60
            val remainingSec = (EDIT_WINDOW_SECONDS - (nowSeconds - createdSec).coerceAtLeast(0L)).coerceAtLeast(0L)
            return ((remainingSec + 59L) / 60L).toInt().coerceIn(0, 60)
        }

        fun mergeMessagesWithBombTombstones(
            liveMessages: List<ChatMessage>,
            tombstones: List<ChatMessage>
        ): List<ChatMessage> {
            // Exploded bomb messages disappear completely without leaving ghost tombstones.
            return liveMessages
                .filterNot { it.messageType == "bomb_destroyed_ghost" }
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

        const val TYPING_FRESHNESS_MS = 9_500L

        data class TypingIndicatorUi(
            val label: String,
            val isRecording: Boolean
        )

        fun resolveActiveTypingIndicator(
            chat: Chat,
            currentUid: String,
            nowMillis: Long = System.currentTimeMillis()
        ): TypingIndicatorUi? {
            val activeEntries = chat.typingStatus.entries.mapNotNull { (uid, rawStatus) ->
                if (uid == currentUid) return@mapNotNull null
                if (rawStatus != "typing" && rawStatus != "recording") return@mapNotNull null
                val updatedTs = chat.typingUpdatedAt[uid] ?: return@mapNotNull null
                val ageMs = nowMillis - updatedTs.toDate().time
                if (ageMs < -60_000L || ageMs > TYPING_FRESHNESS_MS) return@mapNotNull null
                uid to rawStatus
            }
            if (activeEntries.isEmpty()) return null

            val recordingEntries = activeEntries.filter { it.second == "recording" }
            val isRecording = recordingEntries.isNotEmpty()
            val primaryEntries = if (isRecording) recordingEntries else activeEntries

            if (chat.chatType != "group") {
                return TypingIndicatorUi(
                    label = if (isRecording) "Grabando audio..." else "Escribiendo...",
                    isRecording = isRecording
                )
            }
            if (primaryEntries.size == 1) {
                val actorName = chat.participantNames[primaryEntries.first().first]
                    ?.trim()
                    ?.substringBefore(' ')
                    ?.takeIf { it.isNotBlank() }
                    ?: "Alguien"
                return TypingIndicatorUi(
                    label = if (isRecording) {
                        "$actorName está grabando audio..."
                    } else {
                        "$actorName está escribiendo..."
                    },
                    isRecording = isRecording
                )
            }
            return TypingIndicatorUi(
                label = if (isRecording) {
                    "${primaryEntries.size} personas grabando audio..."
                } else {
                    "${primaryEntries.size} personas escribiendo..."
                },
                isRecording = isRecording
            )
        }

        fun canForwardMessage(message: ChatMessage): Boolean {
            if (message.deletedForEveryone == true) return false
            if (message.bombDurationSec != null) return false
            if (message.unlockConfig?.isActiveLocked() == true) return false
            if (message.messageType in setOf("buzz", "sinpe", "bill_split", "ai_summary")) return false
            if (message.messageType == "text" && com.example.core.CallLogMessageCodec.parse(message.text) != null) {
                return false
            }
            return true
        }
    }
}
