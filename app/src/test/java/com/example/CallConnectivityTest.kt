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
}
