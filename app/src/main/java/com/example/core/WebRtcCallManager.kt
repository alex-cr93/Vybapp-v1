package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpParameters
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

private const val TAG = "WebRtcCallManager"
private const val DEFAULT_PEER_KEY = "default_peer"

data class IceServerDescriptor(
    val uri: String,
    val username: String? = null,
    val credential: String? = null
)

data class CaptureResolutionChoice(
    val width: Int,
    val height: Int,
    val fps: Int
)

data class CallMediaQualityProfile(
    val transport: NetworkTransport,
    val isGroupCall: Boolean,
    val videoMaxBitrateBps: Int,
    val videoMinBitrateBps: Int,
    val videoMaxFramerate: Int,
    val videoScaleResolutionDownBy: Double,
    val preferMaintainFramerate: Boolean,
    val audioMaxBitrateBps: Int
)

enum class CallSignalLevel {
    EXCELLENT,
    GOOD,
    FAIR,
    POOR
}

data class CallQualityTelemetry(
    val level: CallSignalLevel,
    val isHdVideo: Boolean,
    val transport: NetworkTransport,
    val rttMs: Int? = null,
    val packetLossPercent: Double = 0.0,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val fps: Int = 0
)

class WebRtcCallManager(
    private val context: Context,
    private val onLocalIceCandidate: (peerKey: String, candidate: IceCandidate) -> Unit,
    private val onConnectionStateChanged: (peerKey: String, state: PeerConnection.PeerConnectionState) -> Unit,
    private val onIceConnectionStateChanged: (peerKey: String, state: PeerConnection.IceConnectionState) -> Unit = { _, _ -> },
    private val onError: (message: String) -> Unit = {}
) {
    val eglBase: EglBase = EglBase.create()
    private val audioManager: AudioManager? = runCatching {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()
    private var audioFocusRequest: AudioFocusRequest? = null
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL

    private var factory: PeerConnectionFactory? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var localVideoSource: VideoSource? = null
    private var localAudioSource: AudioSource? = null
    private var localVideoTrack: VideoTrack? = null
    private var localAudioTrack: AudioTrack? = null

    private var localRenderer: SurfaceViewRenderer? = null

    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private val lastStatsPacketTotals = ConcurrentHashMap<String, Pair<Long, Long>>()
    private val remoteRenderers = ConcurrentHashMap<String, SurfaceViewRenderer>()
    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val iceLock = Any()
    private val peerHasRemoteDesc = ConcurrentHashMap<String, Boolean>()
    private val peerPendingIce = ConcurrentHashMap<String, MutableList<IceCandidate>>()

    @Volatile
    private var isInitialized = false
    @Volatile
    private var isReleased = false
    @Volatile
    private var isVideoCallEnabled = false
    @Volatile
    private var configuredHasTurn = false
    @Volatile
    private var activeQualityProfile: CallMediaQualityProfile = resolveMediaQualityProfile(
        transport = NetworkTransport.OTHER,
        isGroupCall = false
    )
    private var rtcConfig: PeerConnection.RTCConfiguration? = null

    fun isReady(): Boolean = isInitialized && !isReleased && factory != null

    fun hasConfiguredTurnServers(): Boolean = configuredHasTurn

    fun updateNetworkQuality(
        transport: NetworkTransport,
        isGroupCall: Boolean = activeQualityProfile.isGroupCall
    ) {
        val nextProfile = resolveMediaQualityProfile(transport = transport, isGroupCall = isGroupCall)
        val changed = nextProfile != activeQualityProfile
        activeQualityProfile = nextProfile
        if (isReleased || !isInitialized) return
        if (changed) {
            Log.d(
                TAG,
                "Adaptive call quality -> transport=$transport group=$isGroupCall " +
                    "videoMax=${nextProfile.videoMaxBitrateBps / 1000}kbps@${nextProfile.videoMaxFramerate}fps " +
                    "audioMax=${nextProfile.audioMaxBitrateBps / 1000}kbps"
            )
        }
        peerConnections.values.forEach { pc ->
            applyQualityProfileToPeerConnection(pc, nextProfile)
        }
    }

    fun initialize(
        enableVideo: Boolean,
        initialTransport: NetworkTransport = NetworkTransport.OTHER,
        isGroupCall: Boolean = false
    ): Boolean {
        if (isReleased) return false
        if (isInitialized) {
            updateNetworkQuality(initialTransport, isGroupCall)
            return factory != null
        }
        return try {
            isVideoCallEnabled = enableVideo
            activeQualityProfile = resolveMediaQualityProfile(
                transport = initialTransport,
                isGroupCall = isGroupCall
            )
            synchronized(iceLock) {
                peerHasRemoteDesc.clear()
                peerPendingIce.clear()
            }

            requestCommunicationAudioFocus()

            PeerConnectionFactory.initialize(
                PeerConnectionFactory.InitializationOptions.builder(context.applicationContext)
                    .setEnableInternalTracer(false)
                    .createInitializationOptions()
            )

            val encoderFactory = DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true)
            val decoderFactory = DefaultVideoDecoderFactory(eglBase.eglBaseContext)

            val createdFactory = PeerConnectionFactory.builder()
                .setVideoEncoderFactory(encoderFactory)
                .setVideoDecoderFactory(decoderFactory)
                .createPeerConnectionFactory()
            factory = createdFactory

            val descriptors = parseIceServerDescriptors(
                turnUrlsRaw = BuildConfig.TURN_SERVER_URLS,
                turnUsername = BuildConfig.TURN_USERNAME,
                turnCredential = BuildConfig.TURN_CREDENTIAL
            )
            configuredHasTurn = hasTurnServer(descriptors)
            val iceServers = prioritizeIceServers(descriptors).toPeerConnectionIceServers()
            rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
                bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
                rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
                iceTransportsType = PeerConnection.IceTransportsType.ALL
                tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
                candidateNetworkPolicy = PeerConnection.CandidateNetworkPolicy.ALL
                iceCandidatePoolSize = 4
            }

            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                optional.add(MediaConstraints.KeyValuePair("googTypingNoiseDetection", "true"))
                optional.add(MediaConstraints.KeyValuePair("googAudioMirroring", "false"))
            }
            localAudioSource = createdFactory.createAudioSource(audioConstraints)
            localAudioTrack = createdFactory.createAudioTrack("vyb_audio_track", localAudioSource)?.apply {
                setEnabled(true)
            }

            if (enableVideo) {
                startLocalVideoTrack()
            }
            setSpeakerphone(enableVideo)
            isInitialized = true
            true
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            isInitialized = false
            factory = null
            Log.e(TAG, "WebRTC initialization failed (${t.javaClass.simpleName}): ${t.message}", t)
            onError("No se pudo inicializar el motor de audio y video.")
            false
        }
    }

    private fun ensurePeerConnection(peerKey: String): PeerConnection? {
        if (isReleased) return null
        peerConnections[peerKey]?.let { return it }
        val f = factory ?: return null
        val cfg = rtcConfig ?: return null
        val pc = f.createPeerConnection(
            cfg,
            object : PeerConnection.Observer {
                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (isReleased) return
                    candidate?.let { onLocalIceCandidate(peerKey, it) }
                }

                override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                    if (isReleased) return
                    newState?.let {
                        Log.d(TAG, "Peer[$peerKey] connectionState=$it")
                        onConnectionStateChanged(peerKey, it)
                    }
                }

                override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                    if (isReleased) return
                    newState?.let {
                        Log.d(TAG, "Peer[$peerKey] iceConnectionState=$it")
                        onIceConnectionStateChanged(peerKey, it)
                    }
                }

                override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                    handleRemoteTrack(peerKey, receiver?.track())
                }

                override fun onTrack(transceiver: RtpTransceiver?) {
                    handleRemoteTrack(peerKey, transceiver?.receiver?.track())
                }

                override fun onSignalingChange(p0: PeerConnection.SignalingState?) {}
                override fun onIceConnectionReceivingChange(p0: Boolean) {}
                override fun onIceGatheringChange(p0: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidatesRemoved(p0: Array<out IceCandidate>?) {}
                override fun onAddStream(p0: MediaStream?) {}
                override fun onRemoveStream(p0: MediaStream?) {}
                override fun onDataChannel(p0: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
            }
        ) ?: return null

        localAudioTrack?.let { pc.addTrack(it, listOf("vyb_stream")) }
        localVideoTrack?.let { pc.addTrack(it, listOf("vyb_stream")) }
        applyQualityProfileToPeerConnection(pc, activeQualityProfile)
        peerConnections[peerKey] = pc
        return pc
    }

    private fun applyQualityProfileToPeerConnection(
        pc: PeerConnection,
        profile: CallMediaQualityProfile
    ) {
        if (isReleased) return
        runCatching {
            val senders = pc.senders ?: return
            for (sender in senders) {
                val trackKind = sender.track()?.kind() ?: continue
                val params = sender.parameters ?: continue
                val encodings = params.encodings ?: continue
                if (encodings.isEmpty()) continue
                when (trackKind) {
                    "video" -> {
                        params.degradationPreference = if (profile.preferMaintainFramerate) {
                            RtpParameters.DegradationPreference.MAINTAIN_FRAMERATE
                        } else {
                            RtpParameters.DegradationPreference.BALANCED
                        }
                        for (encoding in encodings) {
                            encoding.maxBitrateBps = profile.videoMaxBitrateBps
                            encoding.minBitrateBps = profile.videoMinBitrateBps
                            encoding.maxFramerate = profile.videoMaxFramerate
                            encoding.scaleResolutionDownBy = profile.videoScaleResolutionDownBy
                        }
                        sender.setParameters(params)
                    }
                    "audio" -> {
                        for (encoding in encodings) {
                            encoding.maxBitrateBps = profile.audioMaxBitrateBps
                        }
                        sender.setParameters(params)
                    }
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to apply adaptive RTP parameters: ${e.message}")
        }
    }

    private fun handleRemoteTrack(peerKey: String, track: org.webrtc.MediaStreamTrack?) {
        if (isReleased || track == null) return
        when (track) {
            is AudioTrack -> {
                runCatching { track.setEnabled(true) }
            }
            is VideoTrack -> {
                runCatching { track.setEnabled(true) }
                _remoteVideoTracks.update { current ->
                    if (current[peerKey] === track) current else current + (peerKey to track)
                }
                remoteRenderers[peerKey]?.let { renderer ->
                    runCatching { track.addSink(renderer) }
                }
            }
        }
    }

    fun removePeer(peerKey: String) {
        val track = _remoteVideoTracks.value[peerKey]
        remoteRenderers.remove(peerKey)?.let { renderer ->
            runCatching { track?.removeSink(renderer) }
        }
        _remoteVideoTracks.update { it - peerKey }
        disposePeerConnectionOnly(peerKey)
    }

    /**
     * Rebuilds a PeerConnection cleanly for retry/glare recovery while keeping attached renderers.
     */
    fun resetPeerConnectionForRetry(peerKey: String = DEFAULT_PEER_KEY) {
        val track = _remoteVideoTracks.value[peerKey]
        remoteRenderers[peerKey]?.let { renderer ->
            runCatching { track?.removeSink(renderer) }
        }
        _remoteVideoTracks.update { it - peerKey }
        disposePeerConnectionOnly(peerKey)
    }

    private fun disposePeerConnectionOnly(peerKey: String) {
        synchronized(iceLock) {
            peerHasRemoteDesc.remove(peerKey)
            peerPendingIce.remove(peerKey)
        }
        peerConnections.remove(peerKey)?.let { pc ->
            runCatching {
                pc.close()
                pc.dispose()
            }
        }
    }

    private fun startLocalVideoTrack() {
        val f = factory ?: return
        if (localVideoTrack != null) return
        val (capturer, captureFormat) = createCameraCapturerWithBestFormat() ?: return
        videoCapturer = capturer
        surfaceTextureHelper = SurfaceTextureHelper.create("VybCaptureThread", eglBase.eglBaseContext)
        localVideoSource = f.createVideoSource(capturer.isScreencast)
        capturer.initialize(surfaceTextureHelper, context.applicationContext, localVideoSource?.capturerObserver)
        try {
            Log.d(
                TAG,
                "Starting native HD camera capture: ${captureFormat.width}x${captureFormat.height}@${captureFormat.fps}fps"
            )
            capturer.startCapture(captureFormat.width, captureFormat.height, captureFormat.fps)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start HD camera capture, retrying 1280x720@30: ${e.message}")
            runCatching { capturer.startCapture(1280, 720, 30) }
        }
        localVideoTrack = f.createVideoTrack("vyb_video_track", localVideoSource)?.apply {
            setEnabled(true)
        }
        localVideoTrack?.let { track ->
            peerConnections.values.forEach { pc ->
                runCatching { pc.addTrack(track, listOf("vyb_stream")) }
                applyQualityProfileToPeerConnection(pc, activeQualityProfile)
            }
            localRenderer?.let { runCatching { track.addSink(it) } }
        }
    }

    private fun createCameraCapturerWithBestFormat(): Pair<CameraVideoCapturer, CaptureResolutionChoice>? {
        val enumerator = Camera2Enumerator(context.applicationContext)
        val devices = enumerator.deviceNames
        val orderedDevices = devices.filter { enumerator.isFrontFacing(it) } +
            devices.filter { !enumerator.isFrontFacing(it) }
        for (name in orderedDevices) {
            val capturer = enumerator.createCapturer(name, null) ?: continue
            val supportedFormats = runCatching {
                enumerator.getSupportedFormats(name).orEmpty().map { fmt ->
                    CaptureResolutionChoice(
                        width = fmt.width,
                        height = fmt.height,
                        fps = (fmt.framerate.max / 1000).coerceAtLeast(15)
                    )
                }
            }.getOrDefault(emptyList())
            val chosen = selectBestHdCaptureResolution(supportedFormats)
            return capturer to chosen
        }
        return null
    }

    fun attachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) {
            localVideoTrack?.let { track -> runCatching { track.addSink(renderer) } }
            return
        }
        localRenderer?.let { prev -> runCatching { localVideoTrack?.removeSink(prev) } }
        localRenderer = renderer
        localVideoTrack?.let { track -> runCatching { track.addSink(renderer) } }
    }

    fun detachLocalRenderer(renderer: SurfaceViewRenderer) {
        if (localRenderer === renderer) {
            localRenderer = null
        }
        localVideoTrack?.let { track -> runCatching { track.removeSink(renderer) } }
    }

    fun attachRemoteRenderer(renderer: SurfaceViewRenderer, peerKey: String = DEFAULT_PEER_KEY) {
        val previous = remoteRenderers[peerKey]
        val track = _remoteVideoTracks.value[peerKey]
        if (previous === renderer) {
            track?.let { runCatching { it.addSink(renderer) } }
            return
        }
        if (previous != null) {
            runCatching { track?.removeSink(previous) }
        }
        remoteRenderers[peerKey] = renderer
        track?.let { runCatching { it.addSink(renderer) } }
    }

    fun detachRemoteRenderer(renderer: SurfaceViewRenderer, peerKey: String = DEFAULT_PEER_KEY) {
        val current = remoteRenderers[peerKey]
        if (current === renderer) {
            remoteRenderers.remove(peerKey)
        }
        _remoteVideoTracks.value[peerKey]?.let { track ->
            runCatching { track.removeSink(renderer) }
        }
    }

    fun createOffer(
        peerKey: String = DEFAULT_PEER_KEY,
        iceRestart: Boolean = false,
        onFailure: (String) -> Unit = {},
        onOfferCreated: (String) -> Unit
    ) {
        val existingPc = peerConnections[peerKey]
        if (existingPc != null) {
            val state = runCatching { existingPc.connectionState() }.getOrNull()
            val sigState = runCatching { existingPc.signalingState() }.getOrNull()
            if (state == PeerConnection.PeerConnectionState.CLOSED ||
                (iceRestart && (state == PeerConnection.PeerConnectionState.FAILED ||
                    sigState == PeerConnection.SignalingState.CLOSED))
            ) {
                resetPeerConnectionForRetry(peerKey)
            }
        }
        val pc = ensurePeerConnection(peerKey)
        if (pc == null) {
            val msg = "No se pudo preparar el canal de llamada."
            onError(msg)
            onFailure(msg)
            return
        }
        val constraints = buildSdpMediaConstraints(
            enableVideo = isVideoCallEnabled,
            iceRestart = iceRestart
        )
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(desc: SessionDescription?) {
                if (isReleased || desc == null) return
                val tunedSdp = enhanceSdpForMediaQuality(desc.description, activeQualityProfile)
                val tunedDesc = SessionDescription(desc.type, tunedSdp)
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        if (!isReleased) {
                            applyQualityProfileToPeerConnection(pc, activeQualityProfile)
                            onOfferCreated(tunedDesc.description)
                        }
                    }

                    override fun onSetFailure(error: String?) {
                        Log.w(TAG, "setLocalDescription(offer) failed for $peerKey: $error")
                        val msg = "No se pudo preparar la señal de llamada."
                        onError(msg)
                        onFailure(msg)
                    }
                }, tunedDesc)
            }

            override fun onCreateFailure(error: String?) {
                Log.w(TAG, "createOffer failed for $peerKey: $error")
                val msg = "No se pudo iniciar la negociación de llamada."
                onError(msg)
                onFailure(msg)
            }
        }, constraints)
    }

    fun handleRemoteOfferAndCreateAnswer(
        offerSdp: String,
        peerKey: String = DEFAULT_PEER_KEY,
        onFailure: (String) -> Unit = {},
        onAnswerCreated: (String) -> Unit
    ) {
        val existing = peerConnections[peerKey]
        if (existing != null) {
            val sigState = runCatching { existing.signalingState() }.getOrNull()
            val connState = runCatching { existing.connectionState() }.getOrNull()
            val iceState = runCatching { existing.iceConnectionState() }.getOrNull()
            if (sigState != PeerConnection.SignalingState.STABLE ||
                connState == PeerConnection.PeerConnectionState.CLOSED ||
                connState == PeerConnection.PeerConnectionState.FAILED ||
                connState == PeerConnection.PeerConnectionState.DISCONNECTED ||
                iceState == PeerConnection.IceConnectionState.FAILED ||
                iceState == PeerConnection.IceConnectionState.DISCONNECTED
            ) {
                Log.d(TAG, "Resetting Peer[$peerKey] before applying remote offer (sig=$sigState, conn=$connState, ice=$iceState)")
                resetPeerConnectionForRetry(peerKey)
            }
        }
        val pc = ensurePeerConnection(peerKey)
        if (pc == null) {
            val msg = "No se pudo preparar el canal para contestar la llamada."
            onError(msg)
            onFailure(msg)
            return
        }
        val remoteDesc = SessionDescription(SessionDescription.Type.OFFER, offerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                if (isReleased) return
                flushPendingRemoteIceCandidates(peerKey, pc)
                val constraints = buildSdpMediaConstraints(
                    enableVideo = isVideoCallEnabled,
                    iceRestart = false
                )
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(desc: SessionDescription?) {
                        if (isReleased || desc == null) return
                        val tunedSdp = enhanceSdpForMediaQuality(desc.description, activeQualityProfile)
                        val tunedDesc = SessionDescription(desc.type, tunedSdp)
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() {
                                if (!isReleased) {
                                    applyQualityProfileToPeerConnection(pc, activeQualityProfile)
                                    onAnswerCreated(tunedDesc.description)
                                }
                            }

                            override fun onSetFailure(error: String?) {
                                Log.w(TAG, "setLocalDescription(answer) failed for $peerKey: $error")
                                val msg = "No se pudo confirmar la respuesta de llamada."
                                onError(msg)
                                onFailure(msg)
                            }
                        }, tunedDesc)
                    }

                    override fun onCreateFailure(error: String?) {
                        Log.w(TAG, "createAnswer failed for $peerKey: $error")
                        val msg = "No se pudo generar respuesta de llamada."
                        onError(msg)
                        onFailure(msg)
                    }
                }, constraints)
            }

            override fun onSetFailure(error: String?) {
                Log.w(TAG, "setRemoteDescription(offer) failed for $peerKey: $error")
                val msg = "No se pudo procesar la oferta de conexión."
                onError(msg)
                onFailure(msg)
            }
        }, remoteDesc)
    }

    fun setRemoteAnswer(answerSdp: String, peerKey: String = DEFAULT_PEER_KEY) {
        val pc = peerConnections[peerKey] ?: return
        if (pc.signalingState() != PeerConnection.SignalingState.HAVE_LOCAL_OFFER) {
            Log.d(TAG, "Skipping setRemoteAnswer for $peerKey in state ${pc.signalingState()}")
            return
        }
        val remoteDesc = SessionDescription(SessionDescription.Type.ANSWER, answerSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                if (!isReleased) {
                    applyQualityProfileToPeerConnection(pc, activeQualityProfile)
                    flushPendingRemoteIceCandidates(peerKey, pc)
                }
            }

            override fun onSetFailure(error: String?) {
                Log.w(TAG, "setRemoteDescription(answer) failed for $peerKey: $error")
                onError("No se pudo aplicar la respuesta de conexión.")
            }
        }, remoteDesc)
    }

    fun addRemoteIceCandidate(
        sdpMid: String,
        sdpMLineIndex: Int,
        sdpCandidate: String,
        peerKey: String = DEFAULT_PEER_KEY
    ) {
        if (isReleased) return
        val candidate = IceCandidate(sdpMid, sdpMLineIndex, sdpCandidate)
        val pc = peerConnections[peerKey]
        val shouldQueue = synchronized(iceLock) {
            if (peerHasRemoteDesc[peerKey] != true || pc == null) {
                peerPendingIce.getOrPut(peerKey) { mutableListOf() }.add(candidate)
                true
            } else {
                false
            }
        }
        if (!shouldQueue) {
            runCatching { pc?.addIceCandidate(candidate) }
                .onFailure { Log.w(TAG, "addIceCandidate failed for $peerKey: ${it.message}") }
        }
    }

    private fun flushPendingRemoteIceCandidates(peerKey: String, pc: PeerConnection) {
        val queued = synchronized(iceLock) {
            peerHasRemoteDesc[peerKey] = true
            val list = peerPendingIce[peerKey]
            val copy = list?.toList().orEmpty()
            list?.clear()
            copy
        }
        queued.forEach { candidate ->
            runCatching { pc.addIceCandidate(candidate) }
                .onFailure { Log.w(TAG, "Flushing queued ICE candidate failed: ${it.message}") }
        }
    }

    fun setMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setVideoEnabled(enabled: Boolean) {
        if (enabled) {
            isVideoCallEnabled = true
        }
        if (enabled && localVideoTrack == null) {
            startLocalVideoTrack()
        } else {
            localVideoTrack?.setEnabled(enabled)
        }
    }

    fun switchCamera(onDone: (Boolean) -> Unit = {}) {
        videoCapturer?.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
            override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                onDone(isFrontCamera)
            }

            override fun onCameraSwitchError(errorDescription: String?) {
                Log.w(TAG, "Switch camera error: $errorDescription")
            }
        })
    }

    private fun requestCommunicationAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            previousAudioMode = am.mode
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_VOICE_CALL,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        }.onFailure { e ->
            Log.w(TAG, "Failed to request audio focus: ${e.message}")
        }
    }

    fun setSpeakerphone(enabled: Boolean) {
        try {
            val am = audioManager ?: return
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val devices = am.availableCommunicationDevices
                val targetDevice = if (enabled) {
                    devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                } else {
                    devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
                        ?: devices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                }
                if (targetDevice != null) {
                    am.setCommunicationDevice(targetDevice)
                } else if (!enabled) {
                    am.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = enabled
            }
        } catch (e: Exception) {
            Log.w(TAG, "Speakerphone toggle failed: ${e.message}")
        }
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        try {
            localRenderer?.let { r -> runCatching { localVideoTrack?.removeSink(r) } }
            remoteRenderers.forEach { (key, renderer) ->
                _remoteVideoTracks.value[key]?.let { track -> runCatching { track.removeSink(renderer) } }
            }
            localRenderer = null
            remoteRenderers.clear()
            _remoteVideoTracks.value = emptyMap()
            runCatching { videoCapturer?.stopCapture() }
            runCatching { videoCapturer?.dispose() }
            videoCapturer = null
            runCatching { surfaceTextureHelper?.dispose() }
            surfaceTextureHelper = null
            runCatching { localVideoTrack?.dispose() }
            localVideoTrack = null
            runCatching { localAudioTrack?.dispose() }
            localAudioTrack = null
            runCatching { localVideoSource?.dispose() }
            localVideoSource = null
            runCatching { localAudioSource?.dispose() }
            localAudioSource = null
            peerConnections.values.forEach { pc ->
                runCatching {
                    pc.close()
                    pc.dispose()
                }
            }
            peerConnections.clear()
            lastStatsPacketTotals.clear()
            runCatching { factory?.dispose() }
            factory = null
            restoreAudioState()
            runCatching { eglBase.release() }
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing WebRTC resources: ${e.message}")
        } finally {
            synchronized(iceLock) {
                peerHasRemoteDesc.clear()
                peerPendingIce.clear()
            }
            isInitialized = false
        }
    }

    private fun restoreAudioState() {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = false
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
            am.mode = if (previousAudioMode == AudioManager.MODE_IN_COMMUNICATION) {
                AudioManager.MODE_NORMAL
            } else {
                previousAudioMode
            }
        }.onFailure { e ->
            Log.w(TAG, "Error restoring audio routing: ${e.message}")
        }
    }

    fun sampleCallQualityStats(
        isVideoCall: Boolean,
        onResult: (CallQualityTelemetry?) -> Unit
    ) {
        if (!isInitialized) {
            onResult(null)
            return
        }
        val entry = peerConnections.entries.firstOrNull()
        if (entry == null) {
            onResult(null)
            return
        }
        val peerKey = entry.key
        val pc = entry.value
        val transport = activeQualityProfile.transport
        runCatching {
            pc.getStats { report ->
                val statsMap = report?.statsMap
                if (statsMap.isNullOrEmpty()) {
                    onResult(null)
                    return@getStats
                }
                var bestRttMs: Int? = null
                var totalReceived = 0L
                var totalLost = 0L
                var videoWidth = 0
                var videoHeight = 0
                var videoFps = 0
                var outboundWidth = 0
                var outboundHeight = 0
                var outboundFps = 0

                statsMap.values.forEach { stat ->
                    val members = stat.members ?: return@forEach
                    when (stat.type) {
                        "candidate-pair" -> {
                            val state = members["state"] as? String
                            val nominated = members["nominated"] as? Boolean == true
                            if (state == "succeeded" || nominated) {
                                val rttSec = (members["currentRoundTripTime"] as? Number)?.toDouble()
                                if (rttSec != null && rttSec >= 0.0 && rttSec < 10.0) {
                                    val ms = (rttSec * 1000.0).toInt()
                                    if (bestRttMs == null || nominated) {
                                        bestRttMs = ms
                                    }
                                }
                            }
                        }
                        "inbound-rtp" -> {
                            val received = (members["packetsReceived"] as? Number)?.toLong() ?: 0L
                            val lost = (members["packetsLost"] as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                            totalReceived += received
                            totalLost += lost

                            val kind = (members["kind"] ?: members["mediaType"]) as? String
                            if (kind == "video") {
                                val w = (members["frameWidth"] as? Number)?.toInt() ?: 0
                                val h = (members["frameHeight"] as? Number)?.toInt() ?: 0
                                val fps = (members["framesPerSecond"] as? Number)?.toInt() ?: 0
                                if (h > videoHeight || w > videoWidth) {
                                    videoWidth = w
                                    videoHeight = h
                                }
                                if (fps > videoFps) videoFps = fps
                            }
                        }
                        "outbound-rtp" -> {
                            val kind = (members["kind"] ?: members["mediaType"]) as? String
                            if (kind == "video") {
                                val w = (members["frameWidth"] as? Number)?.toInt() ?: 0
                                val h = (members["frameHeight"] as? Number)?.toInt() ?: 0
                                val fps = (members["framesPerSecond"] as? Number)?.toInt() ?: 0
                                if (h > outboundHeight || w > outboundWidth) {
                                    outboundWidth = w
                                    outboundHeight = h
                                }
                                if (fps > outboundFps) outboundFps = fps
                            }
                        }
                    }
                }

                val prevTotals = lastStatsPacketTotals[peerKey]
                lastStatsPacketTotals[peerKey] = totalReceived to totalLost
                val deltaReceived = if (prevTotals != null && totalReceived >= prevTotals.first) {
                    totalReceived - prevTotals.first
                } else {
                    totalReceived
                }
                val deltaLost = if (prevTotals != null && totalLost >= prevTotals.second) {
                    totalLost - prevTotals.second
                } else {
                    totalLost
                }
                val packetLossPercent = if (deltaReceived + deltaLost > 0L) {
                    (deltaLost.toDouble() / (deltaReceived + deltaLost).toDouble()) * 100.0
                } else {
                    0.0
                }

                val resolvedW = if (videoWidth > 0) videoWidth else outboundWidth
                val resolvedH = if (videoHeight > 0) videoHeight else outboundHeight
                val resolvedFps = if (videoFps > 0) videoFps else outboundFps

                onResult(
                    classifyCallSignalQuality(
                        rttMs = bestRttMs,
                        packetLossPercent = packetLossPercent,
                        videoWidth = resolvedW,
                        videoHeight = resolvedH,
                        fps = resolvedFps,
                        isVideoCall = isVideoCall,
                        transport = transport
                    )
                )
            }
        }.onFailure {
            onResult(null)
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {
            Log.w(TAG, "SDP create failure: $p0")
        }
        override fun onSetFailure(p0: String?) {
            Log.w(TAG, "SDP set failure: $p0")
        }
    }

    companion object {
        fun classifyCallSignalQuality(
            rttMs: Int?,
            packetLossPercent: Double,
            videoWidth: Int,
            videoHeight: Int,
            fps: Int,
            isVideoCall: Boolean,
            transport: NetworkTransport
        ): CallQualityTelemetry {
            val isHdVideo = isVideoCall && (videoHeight >= 720 || videoWidth >= 1200)
            val level = when {
                packetLossPercent >= 6.0 ||
                    (rttMs != null && rttMs >= 320) ||
                    (isVideoCall && videoHeight in 1..299) ||
                    (isVideoCall && fps in 1..10) -> CallSignalLevel.POOR
                packetLossPercent >= 2.5 ||
                    (rttMs != null && rttMs >= 180) ||
                    (isVideoCall && fps in 11..17) -> CallSignalLevel.FAIR
                packetLossPercent < 1.0 &&
                    (rttMs == null || rttMs <= 85) &&
                    (!isVideoCall || videoHeight == 0 || (videoHeight >= 720 && (fps == 0 || fps >= 24))) -> CallSignalLevel.EXCELLENT
                else -> CallSignalLevel.GOOD
            }
            return CallQualityTelemetry(
                level = level,
                isHdVideo = isHdVideo,
                transport = transport,
                rttMs = rttMs,
                packetLossPercent = packetLossPercent,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                fps = fps
            )
        }
        val DEFAULT_STUN_URLS: List<String> = listOf(
            "stun:stun.relay.metered.ca:80",
            "stun:stun.l.google.com:19302",
            "stun:stun1.l.google.com:19302",
            "stun:stun2.l.google.com:19302",
            "stun:stun3.l.google.com:19302",
            "stun:stun4.l.google.com:19302"
        )

        fun buildSdpMediaConstraints(
            enableVideo: Boolean,
            iceRestart: Boolean = false
        ): MediaConstraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "OfferToReceiveVideo",
                    if (enableVideo) "true" else "false"
                )
            )
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }

        fun resolveMediaQualityProfile(
            transport: NetworkTransport,
            isGroupCall: Boolean
        ): CallMediaQualityProfile = when {
            isGroupCall && transport == NetworkTransport.WIFI -> CallMediaQualityProfile(
                transport = transport,
                isGroupCall = true,
                videoMaxBitrateBps = 750_000,
                videoMinBitrateBps = 150_000,
                videoMaxFramerate = 24,
                videoScaleResolutionDownBy = 1.25,
                preferMaintainFramerate = true,
                audioMaxBitrateBps = 36_000
            )
            isGroupCall -> CallMediaQualityProfile(
                transport = transport,
                isGroupCall = true,
                videoMaxBitrateBps = 450_000,
                videoMinBitrateBps = 120_000,
                videoMaxFramerate = 20,
                videoScaleResolutionDownBy = 1.5,
                preferMaintainFramerate = true,
                audioMaxBitrateBps = 28_000
            )
            transport == NetworkTransport.WIFI -> CallMediaQualityProfile(
                transport = transport,
                isGroupCall = false,
                videoMaxBitrateBps = 2_000_000,
                videoMinBitrateBps = 350_000,
                videoMaxFramerate = 30,
                videoScaleResolutionDownBy = 1.0,
                preferMaintainFramerate = false,
                audioMaxBitrateBps = 48_000
            )
            transport == NetworkTransport.CELLULAR -> CallMediaQualityProfile(
                transport = transport,
                isGroupCall = false,
                videoMaxBitrateBps = 900_000,
                videoMinBitrateBps = 180_000,
                videoMaxFramerate = 30,
                videoScaleResolutionDownBy = 1.0,
                preferMaintainFramerate = true,
                audioMaxBitrateBps = 32_000
            )
            else -> CallMediaQualityProfile(
                transport = transport,
                isGroupCall = false,
                videoMaxBitrateBps = 1_400_000,
                videoMinBitrateBps = 250_000,
                videoMaxFramerate = 30,
                videoScaleResolutionDownBy = 1.0,
                preferMaintainFramerate = true,
                audioMaxBitrateBps = 40_000
            )
        }

        /**
         * Selects the closest native landscape HD (1280x720@30) capture format supported by Camera2.
         * Passing landscape sensor dimensions avoids Android Camera2 falling back to blurry 640x480.
         */
        fun selectBestHdCaptureResolution(
            supportedFormats: List<CaptureResolutionChoice>,
            targetWidth: Int = 1280,
            targetHeight: Int = 720,
            targetFps: Int = 30
        ): CaptureResolutionChoice {
            val valid = supportedFormats.filter { it.width in 320..1920 && it.height in 240..1080 }
            if (valid.isEmpty()) {
                return CaptureResolutionChoice(targetWidth, targetHeight, targetFps)
            }
            val best = valid.minWith(
                compareBy<CaptureResolutionChoice>(
                    { fmt -> if (fmt.width >= fmt.height) 0 else 1 },
                    { fmt -> if (fmt.fps >= 24) 0 else 1 },
                    { fmt -> abs(fmt.width - targetWidth) + abs(fmt.height - targetHeight) },
                    { fmt -> abs(fmt.fps.coerceAtMost(targetFps) - targetFps) }
                )
            )
            return CaptureResolutionChoice(
                width = best.width,
                height = best.height,
                fps = best.fps.coerceIn(15, targetFps)
            )
        }

        private val OPUS_RTPMAP_REGEX = Regex("^a=rtpmap:(\\d+)\\s+opus/48000(?:/\\d+)?$", RegexOption.IGNORE_CASE)

        /**
         * Optimizes Opus SDP parameters with in-band FEC (packet loss recovery on 4G/5G),
         * disabled DTX clipping, low framing latency, and adaptive average voice bitrate.
         */
        fun enhanceSdpForMediaQuality(
            sdp: String,
            profile: CallMediaQualityProfile
        ): String {
            if (sdp.isBlank()) return sdp
            val lineSeparator = if (sdp.contains("\r\n")) "\r\n" else "\n"
            val lines = sdp.split("\r\n", "\n").toMutableList()
            var opusPayloadType: String? = null
            var opusRtpmapIndex = -1

            for (i in lines.indices) {
                val match = OPUS_RTPMAP_REGEX.matchEntire(lines[i].trim())
                if (match != null) {
                    opusPayloadType = match.groupValues[1]
                    opusRtpmapIndex = i
                    break
                }
            }
            if (opusPayloadType == null || opusRtpmapIndex < 0) return sdp

            val desiredParams = linkedMapOf(
                "minptime" to "10",
                "useinbandfec" to "1",
                "usedtx" to "0",
                "maxaveragebitrate" to profile.audioMaxBitrateBps.toString()
            )
            val fmtpPrefix = "a=fmtp:$opusPayloadType "
            val existingFmtpIndex = lines.indexOfFirst { it.startsWith(fmtpPrefix, ignoreCase = true) }
            if (existingFmtpIndex >= 0) {
                val existingRaw = lines[existingFmtpIndex].substring(fmtpPrefix.length).trim()
                val merged = linkedMapOf<String, String>()
                existingRaw.split(';').forEach { token ->
                    val cleaned = token.trim()
                    if (cleaned.isNotEmpty()) {
                        val eq = cleaned.indexOf('=')
                        if (eq > 0) {
                            merged[cleaned.substring(0, eq).trim().lowercase()] =
                                cleaned.substring(eq + 1).trim()
                        } else {
                            merged[cleaned.lowercase()] = ""
                        }
                    }
                }
                desiredParams.forEach { (k, v) -> merged[k] = v }
                val serialized = merged.entries.joinToString(";") { (k, v) ->
                    if (v.isEmpty()) k else "$k=$v"
                }
                lines[existingFmtpIndex] = "$fmtpPrefix$serialized"
            } else {
                val serialized = desiredParams.entries.joinToString(";") { (k, v) -> "$k=$v" }
                lines.add(opusRtpmapIndex + 1, "$fmtpPrefix$serialized")
            }
            return lines.joinToString(lineSeparator)
        }

        fun hasTurnServer(descriptors: List<IceServerDescriptor>): Boolean =
            descriptors.any {
                it.uri.startsWith("turn:", ignoreCase = true) ||
                    it.uri.startsWith("turns:", ignoreCase = true)
            }

        /**
         * Places TURN relays ahead of STUN servers (preferring TCP/TLS relays first for mobile
         * carrier NAT traversal, followed by UDP TURN and STUN fallbacks).
         */
        fun prioritizeIceServers(descriptors: List<IceServerDescriptor>): List<IceServerDescriptor> {
            val tcpOrTlsTurn = mutableListOf<IceServerDescriptor>()
            val udpTurn = mutableListOf<IceServerDescriptor>()
            val stunOnly = mutableListOf<IceServerDescriptor>()
            descriptors.forEach { desc ->
                val lower = desc.uri.trim().lowercase()
                when {
                    lower.startsWith("turns:") ||
                        (lower.startsWith("turn:") && lower.contains("transport=tcp")) ->
                        tcpOrTlsTurn.add(desc)
                    lower.startsWith("turn:") ->
                        udpTurn.add(desc)
                    else ->
                        stunOnly.add(desc)
                }
            }
            return tcpOrTlsTurn + udpTurn + stunOnly
        }

        private val BARE_HOST_PORT_REGEX = Regex("^[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}:\\d{2,5}$")

        fun parseIceServerDescriptors(
            turnUrlsRaw: String,
            turnUsername: String,
            turnCredential: String
        ): List<IceServerDescriptor> {
            val result = mutableListOf<IceServerDescriptor>()
            DEFAULT_STUN_URLS.forEach { stunUri ->
                result.add(IceServerDescriptor(uri = stunUri))
            }

            val cleanUser = turnUsername.trim().takeIf { it.isNotBlank() }
            val cleanPass = turnCredential.trim().takeIf { it.isNotBlank() }
            val customUris = turnUrlsRaw
                .split(',', ';', '\n')
                .map { it.trim() }
                .mapNotNull { raw ->
                    when {
                        raw.startsWith("turn:", ignoreCase = true) ||
                            raw.startsWith("turns:", ignoreCase = true) ||
                            raw.startsWith("stun:", ignoreCase = true) ||
                            raw.startsWith("stuns:", ignoreCase = true) -> raw
                        cleanUser != null && cleanPass != null && BARE_HOST_PORT_REGEX.matches(raw) ->
                            "turn:$raw"
                        else -> null
                    }
                }
                .distinct()

            val expandedTurnUris = linkedSetOf<String>()
            customUris.forEach { uri ->
                val isTurn = uri.startsWith("turn:", ignoreCase = true) ||
                    uri.startsWith("turns:", ignoreCase = true)
                if (isTurn) {
                    if (expandedTurnUris.add(uri)) {
                        result.add(
                            IceServerDescriptor(
                                uri = uri,
                                username = cleanUser,
                                credential = cleanPass
                            )
                        )
                    }
                    // For bare turn:host:port (like ExpressTURN), also add TCP fallback for strict 4G/5G NATs.
                    if (uri.startsWith("turn:", ignoreCase = true) && !uri.contains("?transport=", ignoreCase = true)) {
                        val tcpUri = if (uri.contains('?')) "$uri&transport=tcp" else "$uri?transport=tcp"
                        if (expandedTurnUris.add(tcpUri)) {
                            result.add(
                                IceServerDescriptor(
                                    uri = tcpUri,
                                    username = cleanUser,
                                    credential = cleanPass
                                )
                            )
                        }
                    }
                } else if (result.none { it.uri.equals(uri, ignoreCase = true) }) {
                    result.add(IceServerDescriptor(uri = uri))
                }
            }
            return result
        }

        private fun List<IceServerDescriptor>.toPeerConnectionIceServers(): List<PeerConnection.IceServer> =
            map { desc ->
                val builder = PeerConnection.IceServer.builder(desc.uri)
                if (!desc.username.isNullOrBlank()) {
                    builder.setUsername(desc.username)
                }
                if (!desc.credential.isNullOrBlank()) {
                    builder.setPassword(desc.credential)
                }
                builder.createIceServer()
            }

        fun buildIceServers(
            turnUrlsRaw: String,
            turnUsername: String,
            turnCredential: String
        ): List<PeerConnection.IceServer> =
            parseIceServerDescriptors(turnUrlsRaw, turnUsername, turnCredential)
                .toPeerConnectionIceServers()
    }
}
