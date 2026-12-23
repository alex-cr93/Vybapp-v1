package com.example

import com.example.core.WebRtcCallManager
import com.example.data.repository.CallRepository
import com.example.data.repository.IceCandidatePayload
import com.example.ui.viewmodel.CallConnectionPhase
import com.example.ui.viewmodel.CallViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.webrtc.PeerConnection

class CallConnectivityTest {

    @Test
    fun parseIceServerDescriptors_includesDefaultStunPoolWhenTurnUnconfigured() {
        val servers = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = "",
            turnUsername = "",
            turnCredential = ""
        )

        assertEquals(WebRtcCallManager.DEFAULT_STUN_URLS.size, servers.size)
        assertTrue(servers.all { it.uri.startsWith("stun:") })
        assertTrue(servers.all { it.username == null && it.credential == null })
    }

    @Test
    fun parseIceServerDescriptors_parsesMultipleTurnUrlsWithCredentialsAndFiltersInvalid() {
        val servers = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = "turn:relay.example.com:3478?transport=udp, turns:relay.example.com:443?transport=tcp ; invalid-url\n",
            turnUsername = "vyb_user",
            turnCredential = "vyb_secret"
        )

        val turnServers = servers.filter { it.uri.startsWith("turn") }
        assertEquals(2, turnServers.size)
        assertEquals("turn:relay.example.com:3478?transport=udp", turnServers[0].uri)
        assertEquals("vyb_user", turnServers[0].username)
        assertEquals("vyb_secret", turnServers[0].credential)
        assertEquals("turns:relay.example.com:443?transport=tcp", turnServers[1].uri)
        assertEquals("vyb_user", turnServers[1].username)
        assertEquals("vyb_secret", turnServers[1].credential)
        assertTrue(servers.none { it.uri == "invalid-url" })
    }

    @Test
    fun parseIceServerDescriptors_deduplicatesExistingStunUrl() {
        val servers = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = "stun:stun.l.google.com:19302, stun:custom.stun.example.org:3478",
            turnUsername = "ignored_for_stun",
            turnCredential = "ignored_for_stun"
        )

        assertEquals(WebRtcCallManager.DEFAULT_STUN_URLS.size + 1, servers.size)
        val customStun = servers.last()
        assertEquals("stun:custom.stun.example.org:3478", customStun.uri)
        assertNull(customStun.username)
        assertNull(customStun.credential)
    }

    @Test
    fun sortIceCandidatesChronologically_ordersByTimestampAndPlacesUnstampedLast() {
        val candidates = listOf(
            IceCandidatePayload("c3", "u1", "u2", "0", 0, "cand3", createdAtMillis = 0L),
            IceCandidatePayload("c2", "u1", "u2", "0", 0, "cand2", createdAtMillis = 2000L),
            IceCandidatePayload("c1", "u1", "u2", "0", 0, "cand1", createdAtMillis = 1000L),
            IceCandidatePayload("c0", "u1", "u2", "0", 0, "cand0", createdAtMillis = 0L)
        )

        val sorted = CallRepository.sortIceCandidatesChronologically(candidates)

        assertEquals(listOf("c1", "c2", "c0", "c3"), sorted.map { it.id })
    }

    @Test
    fun resolvePeerIceTransition_handlesConnectingConnectedReconnectingAndRetryCap() {
        val checking = CallViewModel.resolvePeerIceTransition(
            currentPhase = CallConnectionPhase.RINGING,
            iceState = PeerConnection.IceConnectionState.CHECKING,
            reconnectAttempt = 0
        )
        assertEquals(CallConnectionPhase.CONNECTING, checking.nextPhase)
        assertFalse(checking.shouldTriggerIceRestart)

        val connected = CallViewModel.resolvePeerIceTransition(
            currentPhase = CallConnectionPhase.RECONNECTING,
            iceState = PeerConnection.IceConnectionState.CONNECTED,
            reconnectAttempt = 1
        )
        assertEquals(CallConnectionPhase.CONNECTED, connected.nextPhase)
        assertEquals(0, connected.nextReconnectAttempt)
        assertFalse(connected.shouldTriggerIceRestart)

        val disconnected = CallViewModel.resolvePeerIceTransition(
            currentPhase = CallConnectionPhase.CONNECTED,
            iceState = PeerConnection.IceConnectionState.DISCONNECTED,
            reconnectAttempt = 0
        )
        assertEquals(CallConnectionPhase.RECONNECTING, disconnected.nextPhase)
        assertEquals(1, disconnected.nextReconnectAttempt)
        assertFalse(disconnected.shouldTriggerIceRestart)

        val firstFail = CallViewModel.resolvePeerIceTransition(
            currentPhase = CallConnectionPhase.CONNECTING,
            iceState = PeerConnection.IceConnectionState.FAILED,
            reconnectAttempt = 0,
            maxReconnectAttempts = 2
        )
        assertEquals(CallConnectionPhase.RECONNECTING, firstFail.nextPhase)
        assertTrue(firstFail.shouldTriggerIceRestart)
        assertEquals(1, firstFail.nextReconnectAttempt)

        val exhaustedFail = CallViewModel.resolvePeerIceTransition(
            currentPhase = CallConnectionPhase.RECONNECTING,
            iceState = PeerConnection.IceConnectionState.FAILED,
            reconnectAttempt = 2,
            maxReconnectAttempts = 2
        )
        assertEquals(CallConnectionPhase.FAILED, exhaustedFail.nextPhase)
        assertFalse(exhaustedFail.shouldTriggerIceRestart)
        assertEquals(2, exhaustedFail.nextReconnectAttempt)
    }

    @Test
    fun buildSdpMediaConstraints_matchesVoiceVsVideoAndIceRestart() {
        val voiceConstraints = WebRtcCallManager.buildSdpMediaConstraints(enableVideo = false, iceRestart = false)
        assertTrue(voiceConstraints.mandatory.any { it.key == "OfferToReceiveAudio" && it.value == "true" })
        assertTrue(voiceConstraints.mandatory.any { it.key == "OfferToReceiveVideo" && it.value == "false" })
        assertFalse(voiceConstraints.mandatory.any { it.key == "IceRestart" })

        val videoRestartConstraints = WebRtcCallManager.buildSdpMediaConstraints(enableVideo = true, iceRestart = true)
        assertTrue(videoRestartConstraints.mandatory.any { it.key == "OfferToReceiveAudio" && it.value == "true" })
        assertTrue(videoRestartConstraints.mandatory.any { it.key == "OfferToReceiveVideo" && it.value == "true" })
        assertTrue(videoRestartConstraints.mandatory.any { it.key == "IceRestart" && it.value == "true" })
    }

    @Test
    fun hasTurnServerAndDefaultStunFallback_detectsRelayAvailability() {
        val stunOnly = WebRtcCallManager.parseIceServerDescriptors("", "", "")
        assertFalse(WebRtcCallManager.hasTurnServer(stunOnly))
        assertTrue(stunOnly.any { it.uri == "stun:stun.l.google.com:19302" })
        assertTrue(stunOnly.none { it.uri.contains("cloudflare", ignoreCase = true) })

        val withTurn = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = "turns:relay.example.com:443?transport=tcp",
            turnUsername = "u",
            turnCredential = "p"
        )
        assertTrue(WebRtcCallManager.hasTurnServer(withTurn))

        val noTurnMsg = CallViewModel.buildCallFailureMessage(hasTurnConfigured = false)
        assertTrue(noTurnMsg.contains("TURN", ignoreCase = true))
        val withTurnMsg = CallViewModel.buildCallFailureMessage(hasTurnConfigured = true)
        assertFalse(withTurnMsg.contains("TURN", ignoreCase = true))
    }

    @Test
    fun sanitizeOutgoingCallFields_enforcesFirestoreSchemaLimits() {
        val longName = "A".repeat(90)
        val oversizedAvatar = "data:image/jpeg;base64," + "x".repeat(CallRepository.MAX_CALL_AVATAR_LENGTH + 50)
        val sanitized = CallRepository.sanitizeOutgoingCallFields(
            callerName = "   ",
            callerAvatar = oversizedAvatar,
            calleeName = longName,
            calleeAvatar = "  https://example.com/avatar.jpg  ",
            callType = "voice"
        )

        assertEquals("Usuario VYB", sanitized.callerName)
        assertNull(sanitized.callerAvatar)
        assertEquals(CallRepository.MAX_CALL_NAME_LENGTH, sanitized.calleeName.length)
        assertEquals("https://example.com/avatar.jpg", sanitized.calleeAvatar)
        assertEquals("audio", sanitized.callType)

        val videoSanitized = CallRepository.sanitizeOutgoingCallFields(
            callerName = "Ana",
            callerAvatar = "",
            calleeName = "Luis",
            calleeAvatar = null,
            callType = "VIDEO"
        )
        assertEquals("Ana", videoSanitized.callerName)
        assertNull(videoSanitized.callerAvatar)
        assertEquals("video", videoSanitized.callType)
    }

    @Test
    fun expressTurnSupport_normalizesBareHostPortAndAddsTcpFallback() {
        val descriptors = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = "free.expressturn.com:3478",
            turnUsername = "et_user",
            turnCredential = "et_pass"
        )
        val turnEntries = descriptors.filter { it.uri.startsWith("turn:", ignoreCase = true) }
        assertEquals(
            listOf(
                "turn:free.expressturn.com:3478",
                "turn:free.expressturn.com:3478?transport=tcp"
            ),
            turnEntries.map { it.uri }
        )
        assertTrue(turnEntries.all { it.username == "et_user" && it.credential == "et_pass" })
        assertTrue(WebRtcCallManager.hasTurnServer(descriptors))

        val prioritized = WebRtcCallManager.prioritizeIceServers(descriptors)
        assertEquals("turn:free.expressturn.com:3478?transport=tcp", prioritized[0].uri)
        assertEquals("turn:free.expressturn.com:3478", prioritized[1].uri)
        assertTrue(prioritized.drop(2).all { it.uri.startsWith("stun:") })
    }

    @Test
    fun connectivitySwitchAndSignalingBackoff_handleWifiToCellularHandoffsCleanly() {
        val wifi = com.example.core.NetworkStatusSnapshot(
            isOnline = true,
            transport = com.example.core.NetworkTransport.WIFI,
            networkHandle = 101L
        )
        val lte = com.example.core.NetworkStatusSnapshot(
            isOnline = true,
            transport = com.example.core.NetworkTransport.CELLULAR,
            networkHandle = 202L
        )
        val offline = com.example.core.NetworkStatusSnapshot(
            isOnline = false,
            transport = com.example.core.NetworkTransport.NONE,
            networkHandle = 0L
        )

        assertFalse(com.example.core.ConnectivityObserver.didActiveNetworkSwitch(null, wifi))
        assertFalse(com.example.core.ConnectivityObserver.didActiveNetworkSwitch(wifi, wifi))
        assertFalse(com.example.core.ConnectivityObserver.didActiveNetworkSwitch(wifi, offline))
        assertTrue(com.example.core.ConnectivityObserver.didActiveNetworkSwitch(wifi, lte))
        assertTrue(com.example.core.ConnectivityObserver.didActiveNetworkSwitch(offline, lte))

        assertEquals(
            com.example.core.NetworkTransport.CELLULAR,
            com.example.core.ConnectivityObserver.resolveTransport(
                hasWifi = false,
                hasCellular = true,
                hasEthernet = false,
                hasVpn = false,
                hasInternet = true
            )
        )

        var attempts = 0
        val retryResult = kotlinx.coroutines.runBlocking {
            CallViewModel.retrySignalingWithBackoff(maxAttempts = 3, initialDelayMs = 1L) {
                attempts += 1
                if (attempts < 3) Result.failure(IllegalStateException("transient handoff"))
                else Result.success("ok")
            }
        }
        assertTrue(retryResult.isSuccess)
        assertEquals("ok", retryResult.getOrNull())
        assertEquals(3, attempts)
    }

    @Test
    fun adaptiveMediaQualityProfile_balancesSharpHdOnWifiAndSmoothStabilityOnCellular() {
        val wifiDirect = WebRtcCallManager.resolveMediaQualityProfile(
            transport = com.example.core.NetworkTransport.WIFI,
            isGroupCall = false
        )
        assertEquals(2_000_000, wifiDirect.videoMaxBitrateBps)
        assertEquals(30, wifiDirect.videoMaxFramerate)
        assertFalse(wifiDirect.preferMaintainFramerate)
        assertEquals(48_000, wifiDirect.audioMaxBitrateBps)

        val lteDirect = WebRtcCallManager.resolveMediaQualityProfile(
            transport = com.example.core.NetworkTransport.CELLULAR,
            isGroupCall = false
        )
        assertEquals(900_000, lteDirect.videoMaxBitrateBps)
        assertEquals(30, lteDirect.videoMaxFramerate)
        assertTrue(lteDirect.preferMaintainFramerate)
        assertEquals(32_000, lteDirect.audioMaxBitrateBps)

        val wifiGroup = WebRtcCallManager.resolveMediaQualityProfile(
            transport = com.example.core.NetworkTransport.WIFI,
            isGroupCall = true
        )
        val lteGroup = WebRtcCallManager.resolveMediaQualityProfile(
            transport = com.example.core.NetworkTransport.CELLULAR,
            isGroupCall = true
        )
        assertTrue(wifiGroup.videoMaxBitrateBps < wifiDirect.videoMaxBitrateBps)
        assertTrue(lteGroup.videoMaxBitrateBps < lteDirect.videoMaxBitrateBps)
        assertTrue(lteGroup.videoScaleResolutionDownBy >= wifiGroup.videoScaleResolutionDownBy)
    }

    @Test
    fun selectBestHdCaptureResolution_picksNativeLandscape720pOverLowResAndClampsFps() {
        val formats = listOf(
            com.example.core.CaptureResolutionChoice(640, 480, 30),
            com.example.core.CaptureResolutionChoice(720, 1280, 30),
            com.example.core.CaptureResolutionChoice(1280, 720, 60),
            com.example.core.CaptureResolutionChoice(1920, 1080, 30)
        )
        val chosen = WebRtcCallManager.selectBestHdCaptureResolution(formats)
        assertEquals(1280, chosen.width)
        assertEquals(720, chosen.height)
        assertEquals(30, chosen.fps)

        val fallback = WebRtcCallManager.selectBestHdCaptureResolution(emptyList())
        assertEquals(1280, fallback.width)
        assertEquals(720, fallback.height)
        assertEquals(30, fallback.fps)
    }

    @Test
    fun enhanceSdpForMediaQuality_enablesOpusFecAndAdaptiveVoiceBitrateWithoutDuplicates() {
        val wifiProfile = WebRtcCallManager.resolveMediaQualityProfile(
            transport = com.example.core.NetworkTransport.WIFI,
            isGroupCall = false
        )
        val lteProfile = WebRtcCallManager.resolveMediaQualityProfile(
            transport = com.example.core.NetworkTransport.CELLULAR,
            isGroupCall = false
        )
        val sampleSdp = listOf(
            "v=0",
            "m=audio 9 UDP/TLS/RTP/SAVPF 111",
            "a=rtpmap:111 opus/48000/2",
            "a=fmtp:111 minptime=10;useinbandfec=0;stereo=0",
            "m=video 9 UDP/TLS/RTP/SAVPF 96"
        ).joinToString("\r\n")

        val tunedWifi = WebRtcCallManager.enhanceSdpForMediaQuality(sampleSdp, wifiProfile)
        assertTrue(tunedWifi.contains("a=fmtp:111 "))
        assertTrue(tunedWifi.contains("useinbandfec=1"))
        assertTrue(tunedWifi.contains("usedtx=0"))
        assertTrue(tunedWifi.contains("maxaveragebitrate=48000"))
        assertTrue(tunedWifi.contains("stereo=0"))
        assertEquals(1, Regex("useinbandfec=").findAll(tunedWifi).count())

        val sdpWithoutFmtp = listOf(
            "v=0",
            "m=audio 9 UDP/TLS/RTP/SAVPF 111",
            "a=rtpmap:111 opus/48000/2"
        ).joinToString("\r\n")
        val tunedLte = WebRtcCallManager.enhanceSdpForMediaQuality(sdpWithoutFmtp, lteProfile)
        assertTrue(tunedLte.contains("a=fmtp:111 minptime=10;useinbandfec=1;usedtx=0;maxaveragebitrate=32000"))
    }

    @Test
    fun chatScrollToBottomHelpers_showWhenScrolledUpCountOnlyNewIncomingAndFormatBadge() {
        assertFalse(com.example.ui.screens.shouldShowScrollToBottomButton(totalItemsCount = 20, lastVisibleItemIndex = 19, visibleMessagesCount = 19))
        assertFalse(com.example.ui.screens.shouldShowScrollToBottomButton(totalItemsCount = 20, lastVisibleItemIndex = 17, visibleMessagesCount = 19))
        assertTrue(com.example.ui.screens.shouldShowScrollToBottomButton(totalItemsCount = 20, lastVisibleItemIndex = 12, visibleMessagesCount = 19))
        assertFalse(com.example.ui.screens.shouldShowScrollToBottomButton(totalItemsCount = 1, lastVisibleItemIndex = 0, visibleMessagesCount = 0))

        val olderAndCurrent = listOf(
            com.example.data.model.ChatMessage(id = "m_old", senderId = "peer"),
            com.example.data.model.ChatMessage(id = "m1", senderId = "peer"),
            com.example.data.model.ChatMessage(id = "m2", senderId = "me")
        )
        // Prepended older messages must NOT increment unread counter
        assertEquals(
            0,
            com.example.ui.screens.countNewIncomingMessagesWhileScrolledUp(
                previousLastMessageId = "m2",
                currentMessages = olderAndCurrent,
                currentUserId = "me",
                isNearBottom = false
            )
        )

        val withNewIncoming = olderAndCurrent + listOf(
            com.example.data.model.ChatMessage(id = "m3", senderId = "peer"),
            com.example.data.model.ChatMessage(id = "m4", senderId = "me"),
            com.example.data.model.ChatMessage(id = "m5", senderId = "peer", deletedForEveryone = true),
            com.example.data.model.ChatMessage(id = "m6", senderId = "peer")
        )
        assertEquals(
            2,
            com.example.ui.screens.countNewIncomingMessagesWhileScrolledUp(
                previousLastMessageId = "m2",
                currentMessages = withNewIncoming,
                currentUserId = "me",
                isNearBottom = false
            )
        )
        assertEquals(
            0,
            com.example.ui.screens.countNewIncomingMessagesWhileScrolledUp(
                previousLastMessageId = "m2",
                currentMessages = withNewIncoming,
                currentUserId = "me",
                isNearBottom = true
            )
        )

        assertNull(com.example.ui.screens.formatScrollToBottomBadgeCount(0))
        assertEquals("3", com.example.ui.screens.formatScrollToBottomBadgeCount(3))
        assertEquals("99", com.example.ui.screens.formatScrollToBottomBadgeCount(99))
        assertEquals("99+", com.example.ui.screens.formatScrollToBottomBadgeCount(120))
    }
}





