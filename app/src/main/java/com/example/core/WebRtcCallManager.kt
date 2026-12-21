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
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "WebRtcCallManager"
private const val DEFAULT_PEER_KEY = "default_peer"

data class IceServerDescriptor(
    val uri: String,
    val username: String? = null,
    val credential: String? = null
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
    private var rtcConfig: PeerConnection.RTCConfiguration? = null

    fun isReady(): Boolean = isInitialized && !isReleased && factory != null

    fun hasConfiguredTurnServers(): Boolean = configuredHasTurn

    fun initialize(
        enableVideo: Boolean,
        dynamicIceServers: List<IceServerDescriptor> = emptyList()
    ): Boolean {
        if (isReleased) return false
        if (isInitialized) return factory != null
        return try {
            isVideoCallEnabled = enableVideo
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

            val staticDescriptors = parseIceServerDescriptors(
                turnUrlsRaw = BuildConfig.TURN_SERVER_URLS,
                turnUsername = BuildConfig.TURN_USERNAME,
                turnCredential = BuildConfig.TURN_CREDENTIAL
            )
            val dynamicAuthFailed = dynamicIceServers.isEmpty() &&
                CloudflareTurnClient.lastStatus() == CloudflareTurnStatus.AUTH_ERROR
            val descriptors = mergeIceServerDescriptors(
                baseDescriptors = staticDescriptors,
                dynamicDescriptors = dynamicIceServers,
                skipStaticCloudflareTurn = dynamicAuthFailed
            )
            configuredHasTurn = hasTurnServer(descriptors)
            val iceServers = descriptors.toPeerConnectionIceServers()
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
        peerConnections[peerKey] = pc
        return pc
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
        val capturer = createCameraCapturer() ?: return
        videoCapturer = capturer
        surfaceTextureHelper = SurfaceTextureHelper.create("VybCaptureThread", eglBase.eglBaseContext)
        localVideoSource = f.createVideoSource(capturer.isScreencast)
        capturer.initialize(surfaceTextureHelper, context.applicationContext, localVideoSource?.capturerObserver)
        try {
            capturer.startCapture(720, 1280, 30)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start camera capture: ${e.message}")
        }
        localVideoTrack = f.createVideoTrack("vyb_video_track", localVideoSource)?.apply {
            setEnabled(true)
        }
        localVideoTrack?.let { track ->
            peerConnections.values.forEach { pc ->
                runCatching { pc.addTrack(track, listOf("vyb_stream")) }
            }
            localRenderer?.let { runCatching { track.addSink(it) } }
        }
    }

    private fun createCameraCapturer(): CameraVideoCapturer? {
        val enumerator = Camera2Enumerator(context.applicationContext)
        val devices = enumerator.deviceNames
        for (name in devices) {
            if (enumerator.isFrontFacing(name)) {
                enumerator.createCapturer(name, null)?.let { return it }
            }
        }
        for (name in devices) {
            if (!enumerator.isFrontFacing(name)) {
                enumerator.createCapturer(name, null)?.let { return it }
            }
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
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        if (!isReleased) {
                            onOfferCreated(desc.description)
                        }
                    }

                    override fun onSetFailure(error: String?) {
                        Log.w(TAG, "setLocalDescription(offer) failed for $peerKey: $error")
                        val msg = "No se pudo preparar la señal de llamada."
                        onError(msg)
                        onFailure(msg)
                    }
                }, desc)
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
            if (sigState != PeerConnection.SignalingState.STABLE ||
                connState == PeerConnection.PeerConnectionState.CLOSED ||
                connState == PeerConnection.PeerConnectionState.FAILED
            ) {
                Log.d(TAG, "Resetting Peer[$peerKey] before applying remote offer (sig=$sigState, conn=$connState)")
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
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() {
                                if (!isReleased) {
                                    onAnswerCreated(desc.description)
                                }
                            }

                            override fun onSetFailure(error: String?) {
                                Log.w(TAG, "setLocalDescription(answer) failed for $peerKey: $error")
                                val msg = "No se pudo confirmar la respuesta de llamada."
                                onError(msg)
                                onFailure(msg)
                            }
                        }, desc)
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
        val DEFAULT_STUN_URLS: List<String> = listOf(
            "stun:stun.relay.metered.ca:80",
            "stun:stun.l.google.com:19302",
            "stun:stun1.l.google.com:19302",
            "stun:stun2.l.google.com:19302",
            "stun:stun3.l.google.com:19302",
            "stun:stun4.l.google.com:19302",
            "stun:stun.cloudflare.com:3478"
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

        fun hasTurnServer(descriptors: List<IceServerDescriptor>): Boolean =
            descriptors.any {
                it.uri.startsWith("turn:", ignoreCase = true) ||
                    it.uri.startsWith("turns:", ignoreCase = true)
            }

        fun isCloudflareTurnUri(uri: String): Boolean {
            val lower = uri.trim().lowercase()
            return (lower.startsWith("turn:") || lower.startsWith("turns:")) &&
                lower.contains("cloudflare.com")
        }

        fun mergeIceServerDescriptors(
            baseDescriptors: List<IceServerDescriptor>,
            dynamicDescriptors: List<IceServerDescriptor>,
            skipStaticCloudflareTurn: Boolean = false
        ): List<IceServerDescriptor> {
            val hasDynamicCloudflareTurn = dynamicDescriptors.any { isCloudflareTurnUri(it.uri) }
            val filteredBase = if (hasDynamicCloudflareTurn || skipStaticCloudflareTurn) {
                baseDescriptors.filterNot { isCloudflareTurnUri(it.uri) }
            } else {
                baseDescriptors
            }
            if (dynamicDescriptors.isEmpty()) return filteredBase

            val dynamicTurn = dynamicDescriptors.filter {
                it.uri.startsWith("turn:", ignoreCase = true) ||
                    it.uri.startsWith("turns:", ignoreCase = true)
            }
            val dynamicStun = dynamicDescriptors.filterNot {
                it.uri.startsWith("turn:", ignoreCase = true) ||
                    it.uri.startsWith("turns:", ignoreCase = true)
            }
            val ordered = dynamicTurn + filteredBase + dynamicStun
            val combined = mutableListOf<IceServerDescriptor>()
            val seen = mutableSetOf<String>()
            ordered.forEach { desc ->
                val key = "${desc.uri.trim().lowercase()}|${desc.username.orEmpty()}"
                if (seen.add(key)) {
                    combined.add(desc)
                }
            }
            return combined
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
