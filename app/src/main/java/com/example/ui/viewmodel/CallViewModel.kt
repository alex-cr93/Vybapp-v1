package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.CallLogOutcome
import com.example.core.CallQualityTelemetry
import com.example.core.ConnectivityObserver
import com.example.core.NetworkStatusSnapshot
import com.example.core.NetworkTransport
import com.example.core.WebRtcCallManager
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.PublicUser
import com.example.data.model.UiState
import com.example.data.repository.CallRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.UserRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack

private const val TAG = "CallViewModel"

enum class CallHistoryFilter(val label: String) {
    ALL("Todas"),
    MISSED("Perdidas")
}

enum class CallConnectionPhase {
    IDLE,
    RINGING,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    FAILED
}

data class IceTransitionDecision(
    val nextPhase: CallConnectionPhase,
    val shouldTriggerIceRestart: Boolean = false,
    val nextReconnectAttempt: Int = 0
)

data class ActiveCallUiState(
    val session: CallSession? = null,
    val isIncoming: Boolean = false,
    val isConnected: Boolean = false,
    val connectionPhase: CallConnectionPhase = CallConnectionPhase.IDLE,
    val reconnectAttempt: Int = 0,
    val maxReconnectAttempts: Int = CallViewModel.MAX_RECONNECT_ATTEMPTS,
    val isMuted: Boolean = false,
    val isVideoEnabled: Boolean = true,
    val isSpeakerOn: Boolean = false,
    val isFrontCamera: Boolean = true,
    val isMinimized: Boolean = false,
    val durationSeconds: Long = 0L,
    val callQuality: CallQualityTelemetry? = null,
    val errorMessage: String? = null
)

class CallViewModel(
    private val callRepository: CallRepository,
    private val userRepository: UserRepository,
    private val currentUserId: String,
    private val chatRepository: ChatRepository? = null
) : ViewModel() {

    private val _activeCall = MutableStateFlow(ActiveCallUiState())
    val activeCall: StateFlow<ActiveCallUiState> = _activeCall.asStateFlow()

    private val _peerProfiles = MutableStateFlow<Map<String, PublicUser>>(emptyMap())
    val peerProfiles: StateFlow<Map<String, PublicUser>> = _peerProfiles.asStateFlow()
    private val peerObserverJobs = mutableMapOf<String, Job>()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private var webRtcManager: WebRtcCallManager? = null
    private var callDocJob: Job? = null
    private var signalJob: Job? = null
    private var iceJob: Job? = null
    private var remoteTracksJob: Job? = null
    private var timerJob: Job? = null
    private var qualityStatsJob: Job? = null
    private var ringingTimeoutJob: Job? = null
    private var connectionWatchdogJob: Job? = null
    private var disconnectGraceJob: Job? = null
    private var networkRecoveryJob: Job? = null
    private var lastNetworkSnapshot: NetworkStatusSnapshot? = null

    private val processedCandidateIds = mutableSetOf<String>()
    private val processedSignalKeys = mutableSetOf<String>()
    private val connectedMeshPeers = mutableSetOf<String>()
    private val liveConnectedPeers = mutableSetOf<String>()
    private val peerReconnectAttempts = mutableMapOf<String, Int>()
    private val dismissedIncomingGroupCallIds = mutableSetOf<String>()
    private val localIceLock = Any()

    private var answerApplied = false
    private var directOfferAnswered = false
    private var pendingDirectOfferAnswer = false
    private var directReconnectAttempt = 0
    private var directRestartInFlight = false
    @Volatile
    private var callSessionGeneration = 0L

    private val _historyRetryTrigger = MutableStateFlow(0)
    private val _olderCalls = MutableStateFlow<List<CallSession>>(emptyList())
    private val _hasMoreCalls = MutableStateFlow(true)
    private val _isLoadingMoreCalls = MutableStateFlow(false)
    val isLoadingMoreCalls: StateFlow<Boolean> = _isLoadingMoreCalls.asStateFlow()

    fun minimizeCall() {
        _activeCall.update { current ->
            if (current.session != null && !current.isIncoming) {
                current.copy(isMinimized = true)
            } else {
                current
            }
        }
    }

    fun restoreCall() {
        _activeCall.update { current ->
            if (current.isMinimized) current.copy(isMinimized = false) else current
        }
    }

    /**
     * Reacts silently to Wi-Fi <-> Cellular handoffs or restored internet so calls recover
     * automatically on the new active network without requiring manual "Reintentar" taps.
     */
    fun onNetworkStatusChanged(snapshot: NetworkStatusSnapshot) {
        val previous = lastNetworkSnapshot
        lastNetworkSnapshot = snapshot
        if (snapshot.isOnline) {
            webRtcManager?.updateNetworkQuality(
                transport = snapshot.transport,
                isGroupCall = _activeCall.value.session?.groupCall == true
            )
        }
        if (!ConnectivityObserver.didActiveNetworkSwitch(previous, snapshot)) return

        if (callHistoryState.value is UiState.Error) {
            retryCallHistory()
        }

        val current = _activeCall.value
        val session = current.session ?: return
        if (session.id.isBlank() || current.isIncoming) return
        if (webRtcManager?.isReady() != true) return

        val attemptGen = callSessionGeneration
        networkRecoveryJob?.cancel()
        networkRecoveryJob = viewModelScope.launch {
            // Brief settle delay so Android updates default route sockets for the new transport (e.g. LTE).
            delay(NETWORK_SWITCH_SETTLE_MS)
            if (attemptGen != callSessionGeneration) return@launch
            val latest = _activeCall.value
            val latestSession = latest.session ?: return@launch
            if (latestSession.id != session.id || latest.isIncoming || webRtcManager?.isReady() != true) {
                return@launch
            }

            if (latestSession.groupCall) {
                val activeRemotePeers = latestSession.activeParticipantUids.filter { it != currentUserId }
                if (activeRemotePeers.isEmpty()) return@launch
                Log.d(TAG, "Silent group call recovery after network switch -> ${snapshot.transport}")
                _activeCall.update { it.copy(errorMessage = null) }
                activeRemotePeers.forEach { peerUid ->
                    if (currentUserId < peerUid) {
                        webRtcManager?.resetPeerConnectionForRetry(peerUid)
                        triggerGroupPeerIceRestart(latestSession.id, latestSession.participantUids, peerUid)
                    }
                }
                return@launch
            }

            Log.d(TAG, "Silent direct call recovery after network switch -> ${snapshot.transport} (phase=${latest.connectionPhase})")
            directRestartInFlight = false
            directReconnectAttempt = 0
            val pendingOffer = latestSession.offerSdp
            if (pendingDirectOfferAnswer && !directOfferAnswered && !pendingOffer.isNullOrBlank()) {
                _activeCall.update { it.copy(errorMessage = null) }
                answerDirectOffer(latestSession.id, pendingOffer)
                return@launch
            }
            if (latest.connectionPhase in listOf(
                    CallConnectionPhase.CONNECTING,
                    CallConnectionPhase.CONNECTED,
                    CallConnectionPhase.RECONNECTING,
                    CallConnectionPhase.FAILED
                )
            ) {
                _activeCall.update { state ->
                    state.copy(
                        connectionPhase = if (state.connectionPhase == CallConnectionPhase.CONNECTED) {
                            CallConnectionPhase.CONNECTED
                        } else {
                            CallConnectionPhase.CONNECTING
                        },
                        errorMessage = null
                    )
                }
                webRtcManager?.resetPeerConnectionForRetry()
                triggerDirectIceRestart(latestSession.id, forceAsCurrentUser = true)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val callHistoryState: StateFlow<UiState<List<CallSession>>> =
        _historyRetryTrigger
            .flatMapLatest {
                combine(
                    callRepository.observeCalls(currentUserId, pageSize = CallRepository.CALLS_PAGE_SIZE),
                    _olderCalls
                ) { liveCalls, olderCalls ->
                    val merged = buildMap<String, CallSession> {
                        olderCalls.forEach { put(it.id, it) }
                        liveCalls.forEach { put(it.id, it) }
                    }.values.sortedByDescending { it.createdAt?.seconds ?: 0L }
                    UiState.Success(merged) as UiState<List<CallSession>>
                }
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        val root = fsError ?: error
                        Log.w(TAG, "Error observing call history", root)
                        emit(UiState.Error(formatCallHistoryError(root)))
                    }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val canLoadMoreCalls: StateFlow<Boolean> = combine(
        callHistoryState,
        _hasMoreCalls
    ) { state, hasMore ->
        if (!hasMore) false
        else {
            val calls = (state as? UiState.Success)?.data.orEmpty()
            calls.size >= CallRepository.CALLS_PAGE_SIZE.toInt() && calls.any { it.createdAt != null }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    fun loadMoreCalls() {
        if (_isLoadingMoreCalls.value || !_hasMoreCalls.value) return
        val currentCalls = (callHistoryState.value as? UiState.Success)?.data.orEmpty()
        val oldestTs = currentCalls.mapNotNull { it.createdAt }
            .minByOrNull { it.seconds * 1_000_000_000L + it.nanoseconds }
            ?: return
        viewModelScope.launch {
            _isLoadingMoreCalls.value = true
            try {
                val fetched = callRepository.fetchOlderCalls(
                    uid = currentUserId,
                    beforeTimestamp = oldestTs,
                    pageSize = CallRepository.CALLS_PAGE_SIZE
                ).getOrNull().orEmpty()
                if (fetched.size < CallRepository.CALLS_PAGE_SIZE.toInt()) {
                    _hasMoreCalls.value = false
                }
                if (fetched.isNotEmpty()) {
                    _olderCalls.update { curr ->
                        (curr + fetched)
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    }
                }
            } finally {
                _isLoadingMoreCalls.value = false
            }
        }
    }

    val activeGroupCallByChatId: StateFlow<Map<String, CallSession>> = callHistoryState
        .map { state ->
            if (state is UiState.Success) {
                state.data
                    .mapNotNull { call ->
                        val cid = call.chatId?.takeIf { it.isNotBlank() }
                        if (call.groupCall && cid != null && call.status in listOf("ringing", "active")) {
                            cid to call
                        } else {
                            null
                        }
                    }
                    .groupBy({ it.first }, { it.second })
                    .mapValues { (_, list) -> list.first() }
            } else {
                emptyMap()
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    fun retryCallHistory() {
        _olderCalls.value = emptyList()
        _hasMoreCalls.value = true
        _historyRetryTrigger.value = _historyRetryTrigger.value + 1
    }

    init {
        viewModelScope.launch {
            callHistoryState.collect { state ->
                if (state is UiState.Success) {
                    val peerIds = state.data
                        .flatMap { call ->
                            if (call.groupCall) {
                                call.participantUids
                            } else {
                                listOf(if (call.callerId == currentUserId) call.calleeId else call.callerId)
                            }
                        }
                        .filter { it.isNotBlank() && it != currentUserId }
                        .toSet()

                    peerIds.forEach { peerUid ->
                        if (peerObserverJobs[peerUid]?.isActive != true) {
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
                    }

                    if (_activeCall.value.session == null) {
                        val incoming = state.data.firstOrNull { call ->
                            if (call.groupCall) {
                                call.status == "ringing" &&
                                    call.callerId != currentUserId &&
                                    currentUserId !in call.declinedUids &&
                                    currentUserId !in call.activeParticipantUids &&
                                    call.id !in dismissedIncomingGroupCallIds
                            } else {
                                call.calleeId == currentUserId && call.status == "ringing"
                            }
                        }
                        if (incoming != null) {
                            _activeCall.value = ActiveCallUiState(
                                session = incoming,
                                isIncoming = true,
                                connectionPhase = CallConnectionPhase.RINGING,
                                isVideoEnabled = incoming.callType == "video",
                                isSpeakerOn = incoming.callType == "video"
                            )
                            observeIncomingRingingState(incoming.id)
                        }
                    }
                }
            }
        }
    }

    private fun observeIncomingRingingState(callId: String) {
        callDocJob?.cancel()
        signalJob?.cancel()
        iceJob?.cancel()

        callDocJob = viewModelScope.launch {
            callRepository.observeCallDocument(callId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing incoming ringing call $callId", error)
                }
                .collect { doc ->
                    if (doc == null) {
                        if (_activeCall.value.isIncoming && _activeCall.value.session?.id == callId) {
                            cleanupWebRtc()
                            _activeCall.value = ActiveCallUiState()
                        }
                        return@collect
                    }
                    if (!_activeCall.value.isIncoming) return@collect
                    _activeCall.update { it.copy(session = doc) }
                    val endedOrTaken = doc.status in listOf("ended", "rejected", "missed") ||
                        (!doc.groupCall && doc.status == "active") ||
                        (doc.groupCall && currentUserId in doc.declinedUids)
                    if (endedOrTaken) {
                        cleanupWebRtc()
                        _activeCall.value = ActiveCallUiState()
                    }
                }
        }
    }

    fun startOutgoingCall(
        context: Context,
        caller: PublicUser,
        calleeUid: String,
        calleeName: String,
        calleeAvatar: String?,
        isVideo: Boolean
    ) {
        if (_activeCall.value.session != null) return
        resetSignalingState()

        val tempParticipants = listOf(currentUserId, calleeUid)
        var createdCallId: String? = null
        val pendingLocalIce = mutableListOf<IceCandidate>()

        val manager = WebRtcCallManager(
            context = context,
            onLocalIceCandidate = { _, candidate ->
                val cid = synchronized(localIceLock) {
                    val currentId = createdCallId
                    if (currentId == null) {
                        pendingLocalIce.add(candidate)
                    }
                    currentId
                }
                if (cid != null) {
                    viewModelScope.launch {
                        callRepository.pushIceCandidate(
                            callId = cid,
                            participantUids = tempParticipants,
                            sdpMid = candidate.sdpMid ?: "",
                            sdpMLineIndex = candidate.sdpMLineIndex,
                            sdpCandidate = candidate.sdp,
                            targetUid = calleeUid
                        )
                    }
                }
            },
            onConnectionStateChanged = { _, state ->
                handleDirectPeerConnectionState(state)
            },
            onIceConnectionStateChanged = { _, iceState ->
                handleDirectIceState(iceState)
            },
            onError = { msg ->
                _activeCall.update { it.copy(errorMessage = msg) }
            }
        )
        val attemptGen = callSessionGeneration
        _activeCall.value = ActiveCallUiState(
            session = CallSession(
                callerId = currentUserId,
                callerName = caller.displayName,
                callerAvatar = caller.avatarUrl,
                calleeId = calleeUid,
                calleeName = calleeName,
                calleeAvatar = calleeAvatar,
                participantUids = tempParticipants,
                callType = if (isVideo) "video" else "audio",
                status = "ringing"
            ),
            isIncoming = false,
            connectionPhase = CallConnectionPhase.RINGING,
            isVideoEnabled = isVideo,
            isSpeakerOn = isVideo
        )

        viewModelScope.launch {
            if (attemptGen != callSessionGeneration) {
                manager.release()
                return@launch
            }
            val initialized = manager.initialize(
                enableVideo = isVideo,
                initialTransport = lastNetworkSnapshot?.transport ?: NetworkTransport.OTHER,
                isGroupCall = false
            )
            if (!initialized) {
                manager.release()
                _activeCall.update {
                    it.copy(
                        connectionPhase = CallConnectionPhase.FAILED,
                        errorMessage = "No se pudo iniciar el micrófono o la cámara. Verifica los permisos e intenta de nuevo."
                    )
                }
                return@launch
            }
            webRtcManager = manager
            observeManagerRemoteTracks(manager)

            manager.createOffer(
                onFailure = { errMsg ->
                    if (attemptGen == callSessionGeneration) {
                        _activeCall.update {
                            it.copy(
                                connectionPhase = CallConnectionPhase.FAILED,
                                errorMessage = errMsg
                            )
                        }
                        cleanupWebRtc()
                    }
                }
            ) { offerSdp ->
                viewModelScope.launch {
                    if (attemptGen != callSessionGeneration) return@launch
                    val res = retrySignalingWithBackoff {
                        callRepository.createOutgoingCall(
                            caller = caller,
                            calleeUid = calleeUid,
                            calleeName = calleeName,
                            calleeAvatar = calleeAvatar,
                            callType = if (isVideo) "video" else "audio",
                            offerSdp = offerSdp
                        )
                    }
                    if (res.isSuccess) {
                        val callId = res.getOrThrow()
                        if (attemptGen != callSessionGeneration) {
                            // User cancelled while createOutgoingCall was in flight — prevent zombie ringing doc.
                            callRepository.updateCallStatus(callId, "missed", 0L)
                            return@launch
                        }
                        val buffered = synchronized(localIceLock) {
                            createdCallId = callId
                            val copy = pendingLocalIce.toList()
                            pendingLocalIce.clear()
                            copy
                        }
                        _activeCall.update { current ->
                            current.copy(session = current.session?.copy(id = callId, offerSdp = offerSdp))
                        }
                        // Start listening for callee's answer and ICE immediately before flushing local ICE concurrently.
                        observeDirectCallSignaling(callId)
                        startRingingTimeout(callId, isGroup = false)
                        buffered.forEach { candidate ->
                            viewModelScope.launch {
                                callRepository.pushIceCandidate(
                                    callId = callId,
                                    participantUids = tempParticipants,
                                    sdpMid = candidate.sdpMid ?: "",
                                    sdpMLineIndex = candidate.sdpMLineIndex,
                                    sdpCandidate = candidate.sdp,
                                    targetUid = calleeUid
                                )
                            }
                        }
                    } else if (attemptGen == callSessionGeneration) {
                        _activeCall.update {
                            it.copy(
                                connectionPhase = CallConnectionPhase.FAILED,
                                errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Error al llamar."
                            )
                        }
                        cleanupWebRtc()
                    }
                }
            }
        }
    }

    fun startOutgoingGroupCall(
        context: Context,
        caller: PublicUser,
        chat: Chat,
        isVideo: Boolean
    ) {
        if (_activeCall.value.session != null) return
        val existingActive = activeGroupCallByChatId.value[chat.id]
        if (existingActive != null) {
            joinGroupCall(context, existingActive)
            return
        }

        val participants = (listOf(currentUserId) + chat.participantUids).distinct().take(20)
        if (participants.size < 2) return
        val title = chat.title?.takeIf { it.isNotBlank() } ?: "Grupo VYB"

        resetSignalingState()

        var createdCallId: String? = null
        val pendingLocalIce = mutableListOf<Pair<String, IceCandidate>>()

        val manager = WebRtcCallManager(
            context = context,
            onLocalIceCandidate = { peerUid, candidate ->
                val cid = synchronized(localIceLock) {
                    val currentId = createdCallId
                    if (currentId == null) {
                        pendingLocalIce.add(peerUid to candidate)
                    }
                    currentId
                }
                if (cid != null) {
                    viewModelScope.launch {
                        callRepository.pushIceCandidate(
                            callId = cid,
                            participantUids = participants,
                            sdpMid = candidate.sdpMid ?: "",
                            sdpMLineIndex = candidate.sdpMLineIndex,
                            sdpCandidate = candidate.sdp,
                            targetUid = peerUid
                        )
                    }
                }
            },
            onConnectionStateChanged = { peerUid, state ->
                handleGroupPeerConnectionState(peerUid, state)
            },
            onIceConnectionStateChanged = { peerUid, iceState ->
                handleGroupPeerIceState(peerUid, iceState)
            },
            onError = { msg ->
                _activeCall.update { it.copy(errorMessage = msg) }
            }
        )
        val attemptGen = callSessionGeneration
        _activeCall.value = ActiveCallUiState(
            session = CallSession(
                callerId = currentUserId,
                callerName = caller.displayName,
                callerAvatar = caller.avatarUrl,
                calleeId = chat.id,
                calleeName = title,
                participantUids = participants,
                callType = if (isVideo) "video" else "audio",
                status = "ringing",
                groupCall = true,
                chatId = chat.id,
                groupTitle = title,
                activeParticipantUids = listOf(currentUserId)
            ),
            isIncoming = false,
            connectionPhase = CallConnectionPhase.RINGING,
            isVideoEnabled = isVideo,
            isSpeakerOn = isVideo
        )

        viewModelScope.launch {
            if (attemptGen != callSessionGeneration) {
                manager.release()
                return@launch
            }
            val initialized = manager.initialize(
                enableVideo = isVideo,
                initialTransport = lastNetworkSnapshot?.transport ?: NetworkTransport.OTHER,
                isGroupCall = true
            )
            if (!initialized) {
                manager.release()
                _activeCall.update {
                    it.copy(
                        connectionPhase = CallConnectionPhase.FAILED,
                        errorMessage = "No se pudo iniciar el micrófono o la cámara para la llamada grupal."
                    )
                }
                return@launch
            }
            webRtcManager = manager
            observeManagerRemoteTracks(manager)

            val res = callRepository.createGroupCall(
                caller = caller,
                chatId = chat.id,
                groupTitle = title,
                participantUids = participants,
                callType = if (isVideo) "video" else "audio"
            )
            if (res.isSuccess) {
                val callId = res.getOrThrow()
                if (attemptGen != callSessionGeneration) {
                    callRepository.leaveOrEndGroupCall(callId, 0L)
                    return@launch
                }
                val buffered = synchronized(localIceLock) {
                    createdCallId = callId
                    val copy = pendingLocalIce.toList()
                    pendingLocalIce.clear()
                    copy
                }
                _activeCall.update { current ->
                    current.copy(session = current.session?.copy(id = callId))
                }
                observeGroupCallSignaling(callId, participants)
                startRingingTimeout(callId, isGroup = true)
                buffered.forEach { (peerUid, cand) ->
                    viewModelScope.launch {
                        callRepository.pushIceCandidate(
                            callId = callId,
                            participantUids = participants,
                            sdpMid = cand.sdpMid ?: "",
                            sdpMLineIndex = cand.sdpMLineIndex,
                            sdpCandidate = cand.sdp,
                            targetUid = peerUid
                        )
                    }
                }
            } else if (attemptGen == callSessionGeneration) {
                _activeCall.update {
                    it.copy(
                        connectionPhase = CallConnectionPhase.FAILED,
                        errorMessage = res.exceptionOrNull()?.localizedMessage ?: "Error al iniciar llamada grupal."
                    )
                }
                cleanupWebRtc()
            }
        }
    }

    fun joinGroupCall(context: Context, session: CallSession) {
        val callId = session.id
        if (callId.isBlank()) return
        val isVideo = session.callType == "video"
        resetSignalingState()
        dismissedIncomingGroupCallIds.remove(callId)

        val manager = WebRtcCallManager(
            context = context,
            onLocalIceCandidate = { peerUid, candidate ->
                viewModelScope.launch {
                    callRepository.pushIceCandidate(
                        callId = callId,
                        participantUids = session.participantUids,
                        sdpMid = candidate.sdpMid ?: "",
                        sdpMLineIndex = candidate.sdpMLineIndex,
                        sdpCandidate = candidate.sdp,
                        targetUid = peerUid
                    )
                }
            },
            onConnectionStateChanged = { peerUid, state ->
                handleGroupPeerConnectionState(peerUid, state)
            },
            onIceConnectionStateChanged = { peerUid, iceState ->
                handleGroupPeerIceState(peerUid, iceState)
            },
            onError = { msg ->
                _activeCall.update { it.copy(errorMessage = msg) }
            }
        )
        val attemptGen = callSessionGeneration
        val hasOtherActive = session.activeParticipantUids.any { it != currentUserId }
        _activeCall.value = ActiveCallUiState(
            session = session.copy(
                activeParticipantUids = (session.activeParticipantUids + currentUserId).distinct()
            ),
            isIncoming = false,
            isConnected = false,
            connectionPhase = if (hasOtherActive) CallConnectionPhase.CONNECTING else CallConnectionPhase.RINGING,
            isVideoEnabled = isVideo,
            isSpeakerOn = isVideo
        )

        viewModelScope.launch {
            if (attemptGen != callSessionGeneration) {
                manager.release()
                return@launch
            }
            val initialized = manager.initialize(
                enableVideo = isVideo,
                initialTransport = lastNetworkSnapshot?.transport ?: NetworkTransport.OTHER,
                isGroupCall = true
            )
            if (!initialized) {
                manager.release()
                _activeCall.update {
                    it.copy(
                        connectionPhase = CallConnectionPhase.FAILED,
                        errorMessage = "No se pudo inicializar audio o video para unirte a la llamada."
                    )
                }
                return@launch
            }
            webRtcManager = manager
            observeManagerRemoteTracks(manager)

            callRepository.joinGroupCall(callId)
            observeGroupCallSignaling(callId, session.participantUids)
        }
    }

    fun acceptIncomingCallById(context: Context, callId: String) {
        if (callId.isBlank()) return
        val current = _activeCall.value
        if (current.session?.id == callId) {
            if (current.isIncoming) {
                acceptIncomingCall(context)
            }
            return
        }
        viewModelScope.launch {
            val fetched = callRepository.fetchCallById(callId).getOrNull() ?: return@launch
            val isStillJoinable = fetched.status == "ringing" ||
                (fetched.groupCall && fetched.status == "active")
            if (!isStillJoinable) return@launch
            if (fetched.groupCall) {
                joinGroupCall(context, fetched)
            } else {
                _activeCall.value = ActiveCallUiState(
                    session = fetched,
                    isIncoming = true,
                    connectionPhase = CallConnectionPhase.RINGING,
                    isVideoEnabled = fetched.callType == "video",
                    isSpeakerOn = fetched.callType == "video"
                )
                acceptIncomingCall(context)
            }
        }
    }

    fun acceptIncomingCall(context: Context) {
        val session = _activeCall.value.session ?: return
        if (session.groupCall) {
            joinGroupCall(context, session)
            return
        }
        val isVideo = session.callType == "video"
        resetSignalingState()

        val peerUid = if (session.callerId == currentUserId) session.calleeId else session.callerId
        val manager = WebRtcCallManager(
            context = context,
            onLocalIceCandidate = { _, candidate ->
                viewModelScope.launch {
                    callRepository.pushIceCandidate(
                        callId = session.id,
                        participantUids = session.participantUids,
                        sdpMid = candidate.sdpMid ?: "",
                        sdpMLineIndex = candidate.sdpMLineIndex,
                        sdpCandidate = candidate.sdp,
                        targetUid = peerUid
                    )
                }
            },
            onConnectionStateChanged = { _, state ->
                handleDirectPeerConnectionState(state)
            },
            onIceConnectionStateChanged = { _, iceState ->
                handleDirectIceState(iceState)
            },
            onError = { msg ->
                _activeCall.update { it.copy(errorMessage = msg) }
            }
        )
        val attemptGen = callSessionGeneration
        _activeCall.update {
            it.copy(
                isIncoming = false,
                isConnected = false,
                connectionPhase = CallConnectionPhase.CONNECTING,
                reconnectAttempt = 0,
                isVideoEnabled = isVideo,
                isSpeakerOn = isVideo,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            if (attemptGen != callSessionGeneration) {
                manager.release()
                return@launch
            }
            val initialized = manager.initialize(
                enableVideo = isVideo,
                initialTransport = lastNetworkSnapshot?.transport ?: NetworkTransport.OTHER,
                isGroupCall = false
            )
            if (!initialized) {
                manager.release()
                _activeCall.update {
                    it.copy(
                        isIncoming = false,
                        isConnected = false,
                        connectionPhase = CallConnectionPhase.FAILED,
                        isVideoEnabled = isVideo,
                        isSpeakerOn = isVideo,
                        errorMessage = "No se pudo iniciar el micrófono o la cámara para contestar."
                    )
                }
                return@launch
            }
            webRtcManager = manager
            observeManagerRemoteTracks(manager)

            val offerSdp = session.offerSdp
            if (!offerSdp.isNullOrBlank()) {
                answerDirectOffer(session.id, offerSdp)
            } else {
                pendingDirectOfferAnswer = true
                val freshOffer = callRepository.fetchCallById(session.id).getOrNull()?.offerSdp
                if (attemptGen == callSessionGeneration &&
                    !freshOffer.isNullOrBlank() &&
                    pendingDirectOfferAnswer &&
                    !directOfferAnswered
                ) {
                    answerDirectOffer(session.id, freshOffer)
                }
            }
            observeDirectCallSignaling(session.id)
            startConnectionWatchdog(session.id)
        }
    }

    private fun answerDirectOffer(callId: String, offerSdp: String) {
        if (directOfferAnswered) return
        val manager = webRtcManager ?: return
        val attemptGen = callSessionGeneration
        directOfferAnswered = true
        pendingDirectOfferAnswer = false
        manager.handleRemoteOfferAndCreateAnswer(
            offerSdp = offerSdp,
            onFailure = { errMsg ->
                if (attemptGen == callSessionGeneration) {
                    directOfferAnswered = false
                    _activeCall.update {
                        it.copy(
                            connectionPhase = CallConnectionPhase.FAILED,
                            errorMessage = errMsg
                        )
                    }
                }
            }
        ) { answerSdp ->
            viewModelScope.launch {
                if (attemptGen != callSessionGeneration) return@launch
                val res = retrySignalingWithBackoff {
                    callRepository.answerCall(callId, answerSdp)
                }
                if (res.isFailure) {
                    Log.w(TAG, "Failed to publish answerCall for $callId after retries", res.exceptionOrNull())
                    directOfferAnswered = false
                    pendingDirectOfferAnswer = true
                    _activeCall.update {
                        it.copy(
                            connectionPhase = CallConnectionPhase.FAILED,
                            errorMessage = "No se pudo confirmar la llamada. Toca Reintentar."
                        )
                    }
                }
            }
        }
    }

    fun retryCallConnection() {
        val state = _activeCall.value
        val session = state.session ?: return
        if (session.id.isBlank() || state.isIncoming) return
        if (webRtcManager?.isReady() != true) {
            _activeCall.update {
                it.copy(
                    connectionPhase = CallConnectionPhase.FAILED,
                    errorMessage = "El motor de llamada no está activo. Cuelga y vuelve a llamar."
                )
            }
            return
        }
        directReconnectAttempt = 0
        directRestartInFlight = false
        peerReconnectAttempts.clear()
        _activeCall.update {
            it.copy(
                connectionPhase = CallConnectionPhase.RECONNECTING,
                reconnectAttempt = 1,
                errorMessage = null
            )
        }
        if (session.groupCall) {
            val activeRemotePeers = session.activeParticipantUids.filter { it != currentUserId }
            activeRemotePeers.forEach { peerUid ->
                if (currentUserId < peerUid) {
                    webRtcManager?.resetPeerConnectionForRetry(peerUid)
                    triggerGroupPeerIceRestart(session.id, session.participantUids, peerUid)
                }
            }
        } else {
            webRtcManager?.resetPeerConnectionForRetry()
            triggerDirectIceRestart(session.id, forceAsCurrentUser = true)
        }
    }

    fun rejectOrEndCall() {
        val state = _activeCall.value
        val session = state.session
        val duration = state.durationSeconds
        val callId = session?.id

        if (session?.groupCall == true && !callId.isNullOrBlank()) {
            if (state.isIncoming && session.status == "ringing") {
                dismissedIncomingGroupCallIds.add(callId)
                cleanupWebRtc()
                _activeCall.value = ActiveCallUiState()
                viewModelScope.launch {
                    callRepository.declineGroupCall(callId)
                }
            } else {
                cleanupWebRtc()
                _activeCall.value = ActiveCallUiState()
                viewModelScope.launch {
                    val endedStatus = callRepository.leaveOrEndGroupCall(callId, duration).getOrNull()
                    if (endedStatus != null) {
                        val logOutcome = when (endedStatus) {
                            "missed" -> if (session.callerId == currentUserId) CallLogOutcome.CANCELLED else CallLogOutcome.MISSED
                            else -> CallLogOutcome.ENDED
                        }
                        persistCallLogToChat(
                            session = session,
                            callId = callId,
                            outcome = logOutcome,
                            durationSeconds = if (logOutcome == CallLogOutcome.ENDED) duration else 0L
                        )
                    }
                }
            }
            return
        }

        val finalStatus = when {
            session == null -> "ended"
            state.isIncoming && session.status == "ringing" -> "rejected"
            !state.isIncoming && session.status == "ringing" -> "missed"
            else -> "ended"
        }
        val chatLogOutcome = when {
            session == null -> CallLogOutcome.ENDED
            state.isIncoming && session.status == "ringing" -> CallLogOutcome.REJECTED
            !state.isIncoming && session.status == "ringing" -> CallLogOutcome.CANCELLED
            else -> CallLogOutcome.ENDED
        }

        cleanupWebRtc()
        _activeCall.value = ActiveCallUiState()

        if (session != null && session.id.isNotBlank()) {
            val nonBlankCallId = session.id
            viewModelScope.launch {
                callRepository.updateCallStatus(nonBlankCallId, finalStatus, duration)
                persistCallLogToChat(
                    session = session,
                    callId = nonBlankCallId,
                    outcome = chatLogOutcome,
                    durationSeconds = if (chatLogOutcome == CallLogOutcome.ENDED) duration else 0L
                )
            }
        }
    }

    fun toggleMute() {
        val next = !_activeCall.value.isMuted
        webRtcManager?.setMuted(next)
        _activeCall.update { it.copy(isMuted = next) }
    }

    fun toggleVideo() {
        val next = !_activeCall.value.isVideoEnabled
        webRtcManager?.setVideoEnabled(next)
        _activeCall.update { it.copy(isVideoEnabled = next) }
    }

    fun toggleSpeaker() {
        val next = !_activeCall.value.isSpeakerOn
        webRtcManager?.setSpeakerphone(next)
        _activeCall.update { it.copy(isSpeakerOn = next) }
    }

    fun switchCamera() {
        webRtcManager?.switchCamera { isFront ->
            _activeCall.update { it.copy(isFrontCamera = isFront) }
        }
    }

    fun attachRenderers(local: SurfaceViewRenderer?, remote: SurfaceViewRenderer?) {
        local?.let { webRtcManager?.attachLocalRenderer(it) }
        remote?.let { webRtcManager?.attachRemoteRenderer(it) }
    }

    fun attachLocalRenderer(local: SurfaceViewRenderer?) {
        local?.let { webRtcManager?.attachLocalRenderer(it) }
    }

    fun detachLocalRenderer(local: SurfaceViewRenderer?) {
        local?.let { webRtcManager?.detachLocalRenderer(it) }
    }

    fun attachRemoteRenderer(remote: SurfaceViewRenderer?) {
        remote?.let { webRtcManager?.attachRemoteRenderer(it) }
    }

    fun detachRemoteRenderer(remote: SurfaceViewRenderer?) {
        remote?.let { webRtcManager?.detachRemoteRenderer(it) }
    }

    fun attachRemoteRendererForPeer(peerUid: String, renderer: SurfaceViewRenderer) {
        webRtcManager?.attachRemoteRenderer(renderer, peerUid)
    }

    fun detachRemoteRendererForPeer(peerUid: String, renderer: SurfaceViewRenderer) {
        webRtcManager?.detachRemoteRenderer(renderer, peerUid)
    }

    fun getEglContext() = webRtcManager?.eglBase?.eglBaseContext

    private fun observeManagerRemoteTracks(manager: WebRtcCallManager) {
        remoteTracksJob?.cancel()
        remoteTracksJob = viewModelScope.launch {
            manager.remoteVideoTracks.collect { tracks ->
                _remoteVideoTracks.value = tracks
            }
        }
    }

    private fun handleDirectPeerConnectionState(state: PeerConnection.PeerConnectionState) {
        when (state) {
            PeerConnection.PeerConnectionState.CONNECTING -> {
                _activeCall.update { current ->
                    if (current.connectionPhase == CallConnectionPhase.CONNECTED ||
                        current.connectionPhase == CallConnectionPhase.RECONNECTING
                    ) {
                        current
                    } else {
                        current.copy(connectionPhase = CallConnectionPhase.CONNECTING)
                    }
                }
            }
            PeerConnection.PeerConnectionState.CONNECTED -> {
                markDirectCallConnected()
            }
            PeerConnection.PeerConnectionState.DISCONNECTED -> {
                scheduleDirectDisconnectRecovery()
            }
            PeerConnection.PeerConnectionState.FAILED -> {
                val callId = _activeCall.value.session?.id.orEmpty()
                if (callId.isNotBlank()) {
                    handleDirectFailureWithAutoRetry(callId)
                }
            }
            else -> Unit
        }
    }

    private fun handleDirectIceState(iceState: PeerConnection.IceConnectionState) {
        val current = _activeCall.value
        val decision = resolvePeerIceTransition(
            currentPhase = current.connectionPhase,
            iceState = iceState,
            reconnectAttempt = directReconnectAttempt,
            maxReconnectAttempts = MAX_RECONNECT_ATTEMPTS
        )
        when (iceState) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> {
                markDirectCallConnected()
            }
            PeerConnection.IceConnectionState.CHECKING -> {
                _activeCall.update { state ->
                    if (state.connectionPhase == CallConnectionPhase.CONNECTED ||
                        state.connectionPhase == CallConnectionPhase.RECONNECTING
                    ) {
                        state
                    } else {
                        state.copy(connectionPhase = decision.nextPhase)
                    }
                }
            }
            PeerConnection.IceConnectionState.DISCONNECTED -> {
                scheduleDirectDisconnectRecovery()
            }
            PeerConnection.IceConnectionState.FAILED -> {
                val callId = current.session?.id.orEmpty()
                if (callId.isNotBlank()) {
                    handleDirectFailureWithAutoRetry(callId)
                }
            }
            else -> Unit
        }
    }

    private fun markDirectCallConnected() {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        connectionWatchdogJob?.cancel()
        connectionWatchdogJob = null
        disconnectGraceJob?.cancel()
        disconnectGraceJob = null
        directReconnectAttempt = 0
        directRestartInFlight = false
        _activeCall.update {
            it.copy(
                isConnected = true,
                connectionPhase = CallConnectionPhase.CONNECTED,
                reconnectAttempt = 0,
                errorMessage = null
            )
        }
        startTimerIfNeeded()
    }

    private fun scheduleDirectDisconnectRecovery() {
        val callId = _activeCall.value.session?.id.orEmpty()
        if (callId.isBlank()) return
        _activeCall.update { state ->
            if (state.connectionPhase == CallConnectionPhase.IDLE ||
                state.connectionPhase == CallConnectionPhase.RINGING
            ) {
                state
            } else {
                state.copy(
                    connectionPhase = CallConnectionPhase.RECONNECTING,
                    reconnectAttempt = directReconnectAttempt.coerceAtLeast(1)
                )
            }
        }
        if (disconnectGraceJob?.isActive == true) return
        disconnectGraceJob = viewModelScope.launch {
            delay(DISCONNECT_GRACE_MS)
            val latest = _activeCall.value
            if (latest.session?.id == callId && latest.connectionPhase == CallConnectionPhase.RECONNECTING) {
                handleDirectFailureWithAutoRetry(callId)
            }
        }
    }

    private fun handleDirectFailureWithAutoRetry(callId: String) {
        if (directRestartInFlight) return
        if (directReconnectAttempt < MAX_RECONNECT_ATTEMPTS) {
            directReconnectAttempt += 1
            val shouldHardResetPeer = directReconnectAttempt >= 2
            _activeCall.update {
                it.copy(
                    connectionPhase = CallConnectionPhase.RECONNECTING,
                    reconnectAttempt = directReconnectAttempt,
                    errorMessage = null
                )
            }
            if (shouldHardResetPeer) {
                webRtcManager?.resetPeerConnectionForRetry()
            }
            triggerDirectIceRestart(
                callId = callId,
                forceAsCurrentUser = shouldHardResetPeer
            )
        } else {
            connectionWatchdogJob?.cancel()
            connectionWatchdogJob = null
            disconnectGraceJob?.cancel()
            disconnectGraceJob = null
            val hasTurn = webRtcManager?.hasConfiguredTurnServers() == true
            _activeCall.update {
                it.copy(
                    connectionPhase = CallConnectionPhase.FAILED,
                    errorMessage = buildCallFailureMessage(hasTurnConfigured = hasTurn)
                )
            }
        }
    }

    private fun triggerDirectIceRestart(callId: String, forceAsCurrentUser: Boolean) {
        val session = _activeCall.value.session ?: return
        val isCaller = session.callerId == currentUserId
        if (!isCaller && !forceAsCurrentUser) {
            // Callee waits briefly for caller's ICE restart offer; if none arrives, callee initiates fallback restart.
            startConnectionWatchdog(callId, allowCalleeFallbackRestart = true)
            return
        }
        val peerUid = if (isCaller) session.calleeId else session.callerId
        val participants = session.participantUids.ifEmpty { listOf(session.callerId, session.calleeId) }
        val manager = webRtcManager ?: return
        val attemptGen = callSessionGeneration
        directRestartInFlight = true
        Log.d(TAG, "Triggering direct ICE restart attempt=$directReconnectAttempt for call=$callId")
        manager.createOffer(
            iceRestart = true,
            onFailure = { errMsg ->
                directRestartInFlight = false
                if (attemptGen == callSessionGeneration) {
                    _activeCall.update {
                        it.copy(
                            connectionPhase = CallConnectionPhase.FAILED,
                            errorMessage = errMsg
                        )
                    }
                }
            }
        ) { restartOfferSdp ->
            viewModelScope.launch {
                if (attemptGen != callSessionGeneration) {
                    directRestartInFlight = false
                    return@launch
                }
                val res = retrySignalingWithBackoff {
                    callRepository.upsertPeerSignal(
                        callId = callId,
                        participantUids = participants,
                        toUid = peerUid,
                        type = "offer",
                        sdp = restartOfferSdp
                    )
                }
                directRestartInFlight = false
                if (res.isFailure) {
                    Log.w(TAG, "Failed to send ICE restart offer for $callId", res.exceptionOrNull())
                }
                startConnectionWatchdog(callId)
            }
        }
    }

    private fun startConnectionWatchdog(
        callId: String,
        allowCalleeFallbackRestart: Boolean = false
    ) {
        connectionWatchdogJob?.cancel()
        connectionWatchdogJob = viewModelScope.launch {
            delay(if (allowCalleeFallbackRestart) CALLEE_FALLBACK_WATCHDOG_MS else CONNECTING_WATCHDOG_MS)
            val current = _activeCall.value
            val sess = current.session ?: return@launch
            if (sess.id != callId || current.connectionPhase == CallConnectionPhase.CONNECTED) {
                return@launch
            }
            if (sess.status == "active" || current.connectionPhase == CallConnectionPhase.CONNECTING ||
                current.connectionPhase == CallConnectionPhase.RECONNECTING
            ) {
                if (allowCalleeFallbackRestart && directReconnectAttempt < MAX_RECONNECT_ATTEMPTS) {
                    directReconnectAttempt += 1
                    _activeCall.update {
                        it.copy(
                            connectionPhase = CallConnectionPhase.RECONNECTING,
                            reconnectAttempt = directReconnectAttempt,
                            errorMessage = null
                        )
                    }
                    webRtcManager?.resetPeerConnectionForRetry()
                    triggerDirectIceRestart(callId, forceAsCurrentUser = true)
                } else {
                    handleDirectFailureWithAutoRetry(callId)
                }
            }
        }
    }

    private fun handleGroupPeerConnectionState(peerUid: String, state: PeerConnection.PeerConnectionState) {
        when (state) {
            PeerConnection.PeerConnectionState.CONNECTED -> markGroupPeerConnected(peerUid)
            PeerConnection.PeerConnectionState.DISCONNECTED -> markGroupPeerReconnecting(peerUid)
            PeerConnection.PeerConnectionState.FAILED -> handleGroupPeerFailed(peerUid)
            else -> Unit
        }
    }

    private fun handleGroupPeerIceState(peerUid: String, iceState: PeerConnection.IceConnectionState) {
        when (iceState) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> markGroupPeerConnected(peerUid)
            PeerConnection.IceConnectionState.CHECKING -> {
                _activeCall.update { current ->
                    if (current.isConnected || current.connectionPhase == CallConnectionPhase.RECONNECTING) {
                        current
                    } else {
                        current.copy(connectionPhase = CallConnectionPhase.CONNECTING)
                    }
                }
            }
            PeerConnection.IceConnectionState.DISCONNECTED -> markGroupPeerReconnecting(peerUid)
            PeerConnection.IceConnectionState.FAILED -> handleGroupPeerFailed(peerUid)
            else -> Unit
        }
    }

    private fun markGroupPeerConnected(peerUid: String) {
        liveConnectedPeers.add(peerUid)
        peerReconnectAttempts.remove(peerUid)
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        _activeCall.update {
            it.copy(
                isConnected = true,
                connectionPhase = CallConnectionPhase.CONNECTED,
                reconnectAttempt = 0,
                errorMessage = null
            )
        }
        startTimerIfNeeded()
    }

    private fun markGroupPeerReconnecting(peerUid: String) {
        liveConnectedPeers.remove(peerUid)
        val hasOtherLive = liveConnectedPeers.isNotEmpty()
        if (!hasOtherLive) {
            _activeCall.update {
                if (it.connectionPhase == CallConnectionPhase.IDLE) it
                else it.copy(
                    connectionPhase = CallConnectionPhase.RECONNECTING,
                    reconnectAttempt = (peerReconnectAttempts[peerUid] ?: 0).coerceAtLeast(1)
                )
            }
        }
    }

    private fun handleGroupPeerFailed(peerUid: String) {
        liveConnectedPeers.remove(peerUid)
        val session = _activeCall.value.session ?: return
        val attempts = peerReconnectAttempts[peerUid] ?: 0
        if (attempts < MAX_RECONNECT_ATTEMPTS) {
            val nextAttempt = attempts + 1
            peerReconnectAttempts[peerUid] = nextAttempt
            if (liveConnectedPeers.isEmpty()) {
                _activeCall.update {
                    it.copy(
                        connectionPhase = CallConnectionPhase.RECONNECTING,
                        reconnectAttempt = nextAttempt
                    )
                }
            }
            if (currentUserId < peerUid) {
                triggerGroupPeerIceRestart(session.id, session.participantUids, peerUid)
            }
        } else if (liveConnectedPeers.isEmpty()) {
            _activeCall.update {
                it.copy(
                    connectionPhase = CallConnectionPhase.FAILED,
                    errorMessage = "Conexión grupal interrumpida. Toca Reintentar."
                )
            }
        }
    }

    private fun triggerGroupPeerIceRestart(
        callId: String,
        participantUids: List<String>,
        peerUid: String
    ) {
        webRtcManager?.createOffer(peerKey = peerUid, iceRestart = true) { restartOfferSdp ->
            viewModelScope.launch {
                callRepository.upsertPeerSignal(
                    callId = callId,
                    participantUids = participantUids,
                    toUid = peerUid,
                    type = "offer",
                    sdp = restartOfferSdp
                )
            }
        }
    }

    private fun observeDirectCallSignaling(callId: String) {
        callDocJob?.cancel()
        signalJob?.cancel()
        iceJob?.cancel()

        callDocJob = viewModelScope.launch {
            callRepository.observeCallDocument(callId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing call document $callId", error)
                    _activeCall.update {
                        it.copy(errorMessage = "Problema al sincronizar estado de llamada.")
                    }
                }
                .collect { doc ->
                    if (doc == null) return@collect
                    _activeCall.update { it.copy(session = doc) }

                    // Deferred offer answer if callee accepted before offerSdp was hydrated
                    if (pendingDirectOfferAnswer && !directOfferAnswered && !doc.offerSdp.isNullOrBlank()) {
                        answerDirectOffer(callId, doc.offerSdp)
                    }

                    if (doc.status == "active") {
                        ringingTimeoutJob?.cancel()
                        ringingTimeoutJob = null
                        _activeCall.update { state ->
                            if (state.connectionPhase == CallConnectionPhase.RINGING) {
                                state.copy(connectionPhase = CallConnectionPhase.CONNECTING)
                            } else {
                                state
                            }
                        }
                        if (connectionWatchdogJob == null && _activeCall.value.connectionPhase != CallConnectionPhase.CONNECTED) {
                            startConnectionWatchdog(callId)
                        }
                        val ans = doc.answerSdp
                        if (!answerApplied && doc.callerId == currentUserId && !ans.isNullOrBlank()) {
                            answerApplied = true
                            webRtcManager?.setRemoteAnswer(ans)
                        }
                    } else if (doc.status in listOf("ended", "rejected", "missed")) {
                        cleanupWebRtc()
                        _activeCall.value = ActiveCallUiState()
                    }
                }
        }

        // Observe /signals subcollection for 1:1 ICE restart / renegotiation offers & answers
        signalJob = viewModelScope.launch {
            callRepository.observePeerSignals(callId, currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing direct peer signals for $callId", error)
                }
                .collect { signals ->
                    val currentState = _activeCall.value
                    if (currentState.isIncoming) return@collect
                    val participants = currentState.session?.participantUids.orEmpty()

                    signals.forEach { sig ->
                        if (sig.toUid != currentUserId || sig.fromUid == currentUserId) return@forEach
                        val signalVersionKey = "${sig.id}_${sig.type}_${sig.sdp.hashCode()}"
                        if (!processedSignalKeys.add(signalVersionKey)) return@forEach

                        when (sig.type) {
                            "offer" -> {
                                Log.d(TAG, "Applying direct ICE restart offer from ${sig.fromUid}")
                                webRtcManager?.handleRemoteOfferAndCreateAnswer(sig.sdp) { answerSdp ->
                                    viewModelScope.launch {
                                        retrySignalingWithBackoff {
                                            callRepository.upsertPeerSignal(
                                                callId = callId,
                                                participantUids = participants,
                                                toUid = sig.fromUid,
                                                type = "answer",
                                                sdp = answerSdp
                                            )
                                        }
                                    }
                                }
                            }
                            "answer" -> {
                                Log.d(TAG, "Applying direct ICE restart answer from ${sig.fromUid}")
                                webRtcManager?.setRemoteAnswer(sig.sdp)
                            }
                        }
                    }
                }
        }

        iceJob = viewModelScope.launch {
            callRepository.observeIceCandidates(callId, currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.e(TAG, "Error observing ICE candidates for direct call $callId", error)
                    _activeCall.update {
                        it.copy(errorMessage = "No se pudieron recibir datos de red de la llamada.")
                    }
                }
                .collect { candidates ->
                    if (_activeCall.value.isIncoming || webRtcManager == null) return@collect
                    candidates.forEach { cand ->
                        if (cand.senderId != currentUserId && processedCandidateIds.add(cand.id)) {
                            webRtcManager?.addRemoteIceCandidate(
                                cand.sdpMid,
                                cand.sdpMLineIndex,
                                cand.sdpCandidate
                            )
                        }
                    }
                }
        }
    }

    private fun observeGroupCallSignaling(callId: String, fallbackParticipants: List<String>) {
        callDocJob?.cancel()
        signalJob?.cancel()
        iceJob?.cancel()

        callDocJob = viewModelScope.launch {
            callRepository.observeCallDocument(callId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing group call document $callId", error)
                }
                .collect { doc ->
                    if (doc == null) return@collect
                    val currentState = _activeCall.value
                    _activeCall.update { it.copy(session = doc) }

                    if (doc.status in listOf("ended", "rejected", "missed")) {
                        cleanupWebRtc()
                        _activeCall.value = ActiveCallUiState()
                        return@collect
                    }

                    if (doc.activeParticipantUids.size >= 2 || doc.status == "active") {
                        ringingTimeoutJob?.cancel()
                        ringingTimeoutJob = null
                    }

                    // If we are joined in this group call, reconcile WebRTC mesh peers
                    if (!currentState.isIncoming && currentUserId in doc.activeParticipantUids) {
                        val activeRemotePeers = doc.activeParticipantUids
                            .filter { it != currentUserId }
                            .toSet()

                        if (activeRemotePeers.isNotEmpty() &&
                            currentState.connectionPhase == CallConnectionPhase.RINGING
                        ) {
                            _activeCall.update { it.copy(connectionPhase = CallConnectionPhase.CONNECTING) }
                        }

                        // Remove disconnected peers
                        val departed = connectedMeshPeers.filter { it !in activeRemotePeers }
                        departed.forEach { goneUid ->
                            connectedMeshPeers.remove(goneUid)
                            liveConnectedPeers.remove(goneUid)
                            peerReconnectAttempts.remove(goneUid)
                            webRtcManager?.removePeer(goneUid)
                        }

                        // Deterministic glare-free mesh: lower UID creates offer to higher UID
                        val meshParticipants = doc.participantUids.ifEmpty { fallbackParticipants }
                        activeRemotePeers.forEach { peerUid ->
                            if (connectedMeshPeers.add(peerUid) && currentUserId < peerUid) {
                                webRtcManager?.createOffer(peerKey = peerUid) { offerSdp ->
                                    viewModelScope.launch {
                                        callRepository.upsertPeerSignal(
                                            callId = callId,
                                            participantUids = meshParticipants,
                                            toUid = peerUid,
                                            type = "offer",
                                            sdp = offerSdp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
        }

        signalJob = viewModelScope.launch {
            callRepository.observePeerSignals(callId, currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.w(TAG, "Error observing group peer signals for $callId", error)
                }
                .collect { signals ->
                    val currentState = _activeCall.value
                    if (currentState.isIncoming) return@collect
                    val participants = currentState.session?.participantUids.orEmpty()
                        .ifEmpty { fallbackParticipants }

                    signals.forEach { sig ->
                        if (sig.toUid != currentUserId || sig.fromUid == currentUserId) return@forEach
                        val signalVersionKey = "${sig.id}_${sig.type}_${sig.sdp.hashCode()}"
                        if (!processedSignalKeys.add(signalVersionKey)) return@forEach

                        connectedMeshPeers.add(sig.fromUid)
                        when (sig.type) {
                            "offer" -> {
                                webRtcManager?.handleRemoteOfferAndCreateAnswer(
                                    offerSdp = sig.sdp,
                                    peerKey = sig.fromUid
                                ) { answerSdp ->
                                    viewModelScope.launch {
                                        callRepository.upsertPeerSignal(
                                            callId = callId,
                                            participantUids = participants,
                                            toUid = sig.fromUid,
                                            type = "answer",
                                            sdp = answerSdp
                                        )
                                    }
                                }
                            }
                            "answer" -> {
                                webRtcManager?.setRemoteAnswer(sig.sdp, peerKey = sig.fromUid)
                            }
                        }
                    }
                }
        }

        iceJob = viewModelScope.launch {
            callRepository.observeIceCandidates(callId, currentUserId)
                .catch { error ->
                    if (error is CancellationException) throw error
                    Log.e(TAG, "Error observing ICE candidates for group call $callId", error)
                    _activeCall.update {
                        it.copy(errorMessage = "No se pudieron recibir datos de red de la llamada grupal.")
                    }
                }
                .collect { candidates ->
                    if (_activeCall.value.isIncoming || webRtcManager == null) return@collect
                    candidates.forEach { cand ->
                        val forUs = cand.senderId != currentUserId &&
                            (cand.targetUid == null || cand.targetUid == currentUserId)
                        if (forUs && processedCandidateIds.add(cand.id)) {
                            webRtcManager?.addRemoteIceCandidate(
                                sdpMid = cand.sdpMid,
                                sdpMLineIndex = cand.sdpMLineIndex,
                                sdpCandidate = cand.sdpCandidate,
                                peerKey = cand.senderId
                            )
                        }
                    }
                }
        }
    }

    private fun startRingingTimeout(callId: String, isGroup: Boolean) {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = viewModelScope.launch {
            delay(60_000L)
            val current = _activeCall.value
            val timedOutSession = current.session
            if (timedOutSession?.id == callId && !current.isConnected && timedOutSession.status == "ringing") {
                cleanupWebRtc()
                _activeCall.value = ActiveCallUiState()
                if (isGroup) {
                    val endedStatus = callRepository.leaveOrEndGroupCall(callId, 0L).getOrNull()
                    if (endedStatus != null) {
                        persistCallLogToChat(
                            session = timedOutSession,
                            callId = callId,
                            outcome = CallLogOutcome.MISSED,
                            durationSeconds = 0L
                        )
                    }
                } else {
                    callRepository.updateCallStatus(callId, "missed", 0L)
                    persistCallLogToChat(
                        session = timedOutSession,
                        callId = callId,
                        outcome = CallLogOutcome.MISSED,
                        durationSeconds = 0L
                    )
                }
            }
        }
    }

    private suspend fun persistCallLogToChat(
        session: CallSession,
        callId: String,
        outcome: CallLogOutcome,
        durationSeconds: Long
    ) {
        val repo = chatRepository ?: return
        runCatching {
            repo.recordCallLogMessage(
                callId = callId,
                session = session,
                outcome = outcome,
                durationSeconds = durationSeconds
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to persist call log message for callId=$callId", err)
        }
    }

    private fun startTimerIfNeeded() {
        if (timerJob == null) {
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1000L)
                    _activeCall.update { it.copy(durationSeconds = it.durationSeconds + 1L) }
                }
            }
        }
        startQualityStatsPolling()
    }

    private fun startQualityStatsPolling() {
        if (qualityStatsJob != null) return
        qualityStatsJob = viewModelScope.launch {
            while (true) {
                val state = _activeCall.value
                if (state.connectionPhase == CallConnectionPhase.CONNECTED && webRtcManager != null) {
                    val isVideoActive = state.session?.callType == "video" && state.isVideoEnabled
                    webRtcManager?.sampleCallQualityStats(isVideoCall = isVideoActive) { telemetry ->
                        _activeCall.update { current ->
                            if (current.connectionPhase == CallConnectionPhase.CONNECTED) {
                                current.copy(callQuality = telemetry)
                            } else {
                                current
                            }
                        }
                    }
                } else if (state.callQuality != null) {
                    _activeCall.update { it.copy(callQuality = null) }
                }
                delay(2_500L)
            }
        }
    }

    private fun resetSignalingState() {
        callSessionGeneration += 1L
        answerApplied = false
        directOfferAnswered = false
        pendingDirectOfferAnswer = false
        directReconnectAttempt = 0
        directRestartInFlight = false
        processedCandidateIds.clear()
        processedSignalKeys.clear()
        connectedMeshPeers.clear()
        liveConnectedPeers.clear()
        peerReconnectAttempts.clear()
        connectionWatchdogJob?.cancel()
        connectionWatchdogJob = null
        disconnectGraceJob?.cancel()
        disconnectGraceJob = null
        qualityStatsJob?.cancel()
        qualityStatsJob = null
    }

    private fun cleanupWebRtc() {
        ringingTimeoutJob?.cancel()
        ringingTimeoutJob = null
        connectionWatchdogJob?.cancel()
        connectionWatchdogJob = null
        disconnectGraceJob?.cancel()
        disconnectGraceJob = null
        networkRecoveryJob?.cancel()
        networkRecoveryJob = null
        callDocJob?.cancel()
        callDocJob = null
        signalJob?.cancel()
        signalJob = null
        iceJob?.cancel()
        iceJob = null
        remoteTracksJob?.cancel()
        remoteTracksJob = null
        timerJob?.cancel()
        timerJob = null
        qualityStatsJob?.cancel()
        qualityStatsJob = null
        resetSignalingState()
        _remoteVideoTracks.value = emptyMap()
        webRtcManager?.release()
        webRtcManager = null
    }

    override fun onCleared() {
        super.onCleared()
        peerObserverJobs.values.forEach { it.cancel() }
        peerObserverJobs.clear()
        cleanupWebRtc()
    }

    companion object {
        const val MAX_RECONNECT_ATTEMPTS = 3
        private const val CONNECTING_WATCHDOG_MS = 7_500L
        private const val CALLEE_FALLBACK_WATCHDOG_MS = 4_500L
        private const val DISCONNECT_GRACE_MS = 2_500L
        private const val NETWORK_SWITCH_SETTLE_MS = 350L

        suspend fun <T> retrySignalingWithBackoff(
            maxAttempts: Int = 3,
            initialDelayMs: Long = 500L,
            block: suspend () -> Result<T>
        ): Result<T> {
            var lastResult: Result<T>? = null
            var delayMs = initialDelayMs
            repeat(maxAttempts.coerceAtLeast(1)) { attempt ->
                val result = block()
                if (result.isSuccess) return result
                lastResult = result
                if (attempt < maxAttempts - 1) {
                    delay(delayMs)
                    delayMs = (delayMs * 2L).coerceAtMost(2_000L)
                }
            }
            return lastResult ?: Result.failure(IllegalStateException("Operación de señalización fallida."))
        }

        fun buildCallFailureMessage(hasTurnConfigured: Boolean): String =
            if (hasTurnConfigured) {
                "No se pudo conectar la llamada. Revisa tu señal o toca Reintentar conexión."
            } else {
                "No se pudo conectar entre redes distintas (Wi-Fi / datos móviles). Configura un servidor TURN en Secretos para cruzar redes móviles o toca Reintentar."
            }

        fun resolvePeerIceTransition(
            currentPhase: CallConnectionPhase,
            iceState: PeerConnection.IceConnectionState,
            reconnectAttempt: Int,
            maxReconnectAttempts: Int = MAX_RECONNECT_ATTEMPTS
        ): IceTransitionDecision = when (iceState) {
            PeerConnection.IceConnectionState.NEW,
            PeerConnection.IceConnectionState.CHECKING -> IceTransitionDecision(
                nextPhase = if (currentPhase == CallConnectionPhase.RECONNECTING) {
                    CallConnectionPhase.RECONNECTING
                } else {
                    CallConnectionPhase.CONNECTING
                },
                shouldTriggerIceRestart = false,
                nextReconnectAttempt = reconnectAttempt
            )
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> IceTransitionDecision(
                nextPhase = CallConnectionPhase.CONNECTED,
                shouldTriggerIceRestart = false,
                nextReconnectAttempt = 0
            )
            PeerConnection.IceConnectionState.DISCONNECTED -> IceTransitionDecision(
                nextPhase = CallConnectionPhase.RECONNECTING,
                shouldTriggerIceRestart = false,
                nextReconnectAttempt = reconnectAttempt.coerceAtLeast(1)
            )
            PeerConnection.IceConnectionState.FAILED -> {
                if (reconnectAttempt < maxReconnectAttempts) {
                    IceTransitionDecision(
                        nextPhase = CallConnectionPhase.RECONNECTING,
                        shouldTriggerIceRestart = true,
                        nextReconnectAttempt = reconnectAttempt + 1
                    )
                } else {
                    IceTransitionDecision(
                        nextPhase = CallConnectionPhase.FAILED,
                        shouldTriggerIceRestart = false,
                        nextReconnectAttempt = reconnectAttempt
                    )
                }
            }
            PeerConnection.IceConnectionState.CLOSED -> IceTransitionDecision(
                nextPhase = CallConnectionPhase.IDLE,
                shouldTriggerIceRestart = false,
                nextReconnectAttempt = 0
            )
        }

        fun filterCalls(calls: List<CallSession>, filter: CallHistoryFilter): List<CallSession> =
            when (filter) {
                CallHistoryFilter.ALL -> calls
                CallHistoryFilter.MISSED -> calls.filter { it.status == "missed" }
            }

        fun resolvePeerAvatar(livePeer: PublicUser?, fallbackAvatar: String?): String? =
            if (livePeer != null) {
                livePeer.avatarUrl?.takeIf { it.isNotBlank() }
            } else {
                fallbackAvatar?.takeIf { it.isNotBlank() }
            }

        fun formatCallHistoryError(error: Throwable): String {
            val raw = error.localizedMessage ?: error.message ?: ""
            return when {
                (error is FirebaseFirestoreException &&
                    error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) ||
                    raw.contains("PERMISSION_DENIED", ignoreCase = true) ||
                    raw.contains("insufficient permissions", ignoreCase = true) ->
                    "No se pudo verificar el permiso de tu historial de llamadas. Revisa tu sesión e intenta de nuevo."
                (error is FirebaseFirestoreException &&
                    error.code == FirebaseFirestoreException.Code.UNAVAILABLE) ||
                    raw.contains("UNAVAILABLE", ignoreCase = true) ||
                    raw.contains("network", ignoreCase = true) ->
                    "Sin conexión estable para cargar tus llamadas. Revisa tu internet y reintenta."
                error is IllegalStateException && raw.isNotBlank() -> raw
                else -> "No pudimos cargar tu historial de llamadas en este momento. Intenta nuevamente."
            }
        }
    }
}
