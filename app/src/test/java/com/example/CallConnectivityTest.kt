package com.example

import com.example.core.CloudflareTurnClient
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
        assertTrue(stunOnly.any { it.uri == "stun:stun.cloudflare.com:3478" })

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
    fun parseCloudflareIceServersJson_parsesRealtimeTurnResponseAndMergesCleanly() {
        val sampleResponse = """
            {
              "iceServers": [
                {
                  "urls": [
                    "stun:stun.cloudflare.com:3478",
                    "stun:stun.cloudflare.com:53"
                  ]
                },
                {
                  "urls": [
                    "turn:turn.cloudflare.com:3478?transport=udp",
                    "turn:turn.cloudflare.com:3478?transport=tcp",
                    "turns:turn.cloudflare.com:443?transport=tcp"
                  ],
                  "username": "cf_ephemeral_user",
                  "credential": "cf_ephemeral_pass"
                }
              ]
            }
        """.trimIndent()

        val parsed = CloudflareTurnClient.parseCloudflareIceServersJson(sampleResponse)
        assertEquals(5, parsed.size)
        assertTrue(WebRtcCallManager.hasTurnServer(parsed))
        val turnRelays = parsed.filter { it.uri.startsWith("turn") }
        assertEquals(3, turnRelays.size)
        assertTrue(turnRelays.all { it.username == "cf_ephemeral_user" && it.credential == "cf_ephemeral_pass" })
        assertTrue(parsed.filter { it.uri.startsWith("stun:") }.all { it.username == null && it.credential == null })

        val base = WebRtcCallManager.parseIceServerDescriptors("", "", "")
        val merged = WebRtcCallManager.mergeIceServerDescriptors(base, parsed)
        assertTrue(WebRtcCallManager.hasTurnServer(merged))
        assertEquals(1, merged.count { it.uri == "stun:stun.cloudflare.com:3478" })

        assertTrue(CloudflareTurnClient.parseCloudflareIceServersJson("not-json").isEmpty())
        assertTrue(CloudflareTurnClient.isDynamicTurnConfigured(proxyUrl = "", keyId = "key123", apiToken = "tok456"))
        assertTrue(CloudflareTurnClient.isDynamicTurnConfigured(proxyUrl = "https://turn.example.workers.dev", keyId = "", apiToken = ""))
        assertFalse(CloudflareTurnClient.isDynamicTurnConfigured(proxyUrl = "", keyId = "onlyKey", apiToken = ""))
    }

    @Test
    fun cloudflareTurnHardening_buildsUserAgentPrioritizesDynamicTurnAndFiltersStaleStaticTurn() {
        assertEquals("VYB-Android/1.3.1", CloudflareTurnClient.buildUserAgent("1.3.1"))
        assertEquals("VYB-Android/1.3.1", CloudflareTurnClient.buildUserAgent("   "))

        val baseWithStaleCloudflare = WebRtcCallManager.parseIceServerDescriptors(
            turnUrlsRaw = "turn:turn.cloudflare.com:3478?transport=udp, turns:turn.cloudflare.com:443?transport=tcp",
            turnUsername = "expired_static_user",
            turnCredential = "expired_static_pass"
        )
        val freshDynamic = CloudflareTurnClient.parseCloudflareIceServersJson(
            """
            {
              "iceServers": [
                {
                  "urls": [
                    "turn:turn.cloudflare.com:3478?transport=udp",
                    "turns:turn.cloudflare.com:443?transport=tcp"
                  ],
                  "username": "fresh_ephemeral_user",
                  "credential": "fresh_ephemeral_pass"
                }
              ]
            }
            """.trimIndent()
        )

        val mergedSuccess = WebRtcCallManager.mergeIceServerDescriptors(
            baseDescriptors = baseWithStaleCloudflare,
            dynamicDescriptors = freshDynamic,
            skipStaticCloudflareTurn = false
        )
        assertTrue(mergedSuccess.first().uri.startsWith("turn"))
        assertEquals("fresh_ephemeral_user", mergedSuccess.first().username)
        assertTrue(mergedSuccess.none { it.username == "expired_static_user" })
        assertTrue(WebRtcCallManager.hasTurnServer(mergedSuccess))

        val mergedOnAuthError = WebRtcCallManager.mergeIceServerDescriptors(
            baseDescriptors = baseWithStaleCloudflare,
            dynamicDescriptors = emptyList(),
            skipStaticCloudflareTurn = true
        )
        assertTrue(mergedOnAuthError.none { it.uri.contains("turn.cloudflare.com", ignoreCase = true) })
        assertFalse(WebRtcCallManager.hasTurnServer(mergedOnAuthError))

        val authErrorMsg = CallViewModel.buildCallFailureMessage(
            hasTurnConfigured = false,
            turnAuthFailed = true
        )
        assertTrue(authErrorMsg.contains("Cloudflare", ignoreCase = true))
        assertTrue(authErrorMsg.contains("token", ignoreCase = true))
    }

    @Test
    fun meteredTurnSupport_detectsGetMethodParsesMeteredJsonAndPrioritizesStaticMetered() {
        assertEquals(
            "GET",
            CloudflareTurnClient.resolveHttpMethod("https://vybapp.metered.live/api/v1/turn/credentials?apiKey=test123")
        )
        assertEquals(
            "POST",
            CloudflareTurnClient.resolveHttpMethod("https://rtc.live.cloudflare.com/v1/turn/keys/abc/credentials/generate-ice-servers")
        )

        val meteredJson = """
            [
              { "urls": "stun:stun.relay.metered.ca:80" },
              { "urls": "turn:global.relay.metered.ca:80", "username": "m_user", "credential": "m_pass" },
              { "urls": "turn:global.relay.metered.ca:80?transport=tcp", "username": "m_user", "credential": "m_pass" },
              { "urls": "turn:global.relay.metered.ca:443", "username": "m_user", "credential": "m_pass" },
              { "urls": "turns:global.relay.metered.ca:443?transport=tcp", "username": "m_user", "credential": "m_pass" }
            ]
        """.trimIndent()
        val parsed = CloudflareTurnClient.parseCloudflareIceServersJson(meteredJson)
        assertEquals(5, parsed.size)
        assertTrue(WebRtcCallManager.hasTurnServer(parsed))
        assertNull(parsed.first { it.uri.startsWith("stun:") }.username)
        val turnRelays = parsed.filter { it.uri.startsWith("turn") }
        assertEquals(4, turnRelays.size)
        assertTrue(turnRelays.all { it.username == "m_user" && it.credential == "m_pass" })

        assertTrue(
            CloudflareTurnClient.shouldPreferStaticNonCloudflareTurn(
                proxyUrl = "",
                staticTurnUrls = "turn:global.relay.metered.ca:80,turns:global.relay.metered.ca:443?transport=tcp",
                staticUsername = "m_user",
                staticCredential = "m_pass"
            )
        )
        assertFalse(
            CloudflareTurnClient.shouldPreferStaticNonCloudflareTurn(
                proxyUrl = "https://vybapp.metered.live/api/v1/turn/credentials?apiKey=test123",
                staticTurnUrls = "turn:global.relay.metered.ca:80",
                staticUsername = "m_user",
                staticCredential = "m_pass"
            )
        )
        assertFalse(
            CloudflareTurnClient.shouldPreferStaticNonCloudflareTurn(
                proxyUrl = "",
                staticTurnUrls = "turn:turn.cloudflare.com:3478",
                staticUsername = "cf_old",
                staticCredential = "cf_old"
            )
        )
    }

    @Test
    fun expressTurnSupport_normalizesBareHostPortAddsTcpFallbackAndSkipsCloudflare() {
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
        assertTrue(
            CloudflareTurnClient.shouldPreferStaticNonCloudflareTurn(
                proxyUrl = "",
                staticTurnUrls = "free.expressturn.com:3478",
                staticUsername = "et_user",
                staticCredential = "et_pass"
            )
        )
    }
}



