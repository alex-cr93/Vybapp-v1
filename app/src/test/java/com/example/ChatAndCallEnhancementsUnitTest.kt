package com.example

import androidx.compose.ui.graphics.Color
import com.example.core.CallLogMessageCodec
import com.example.core.CallLogOutcome
import com.example.core.CallSignalLevel
import com.example.core.NetworkTransport
import com.example.core.VybQrCodeGenerator
import com.example.core.WebRtcCallManager
import com.example.core.formatVoicePlaybackSpeed
import com.example.core.nextVoicePlaybackSpeed
import com.example.core.normalizeVoicePlaybackSpeed
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.ui.components.buildHighlightedSearchAnnotatedString
import com.example.ui.components.extractSharedLinksFromMessages
import com.example.ui.components.findInChatSearchMatchIndices
import com.example.ui.viewmodel.ChatViewModel
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ChatAndCallEnhancementsUnitTest {

    @Test
    fun inChatSearch_matchesAccentInsensitiveNewestFirstAndSkipsHiddenItems() {
        val callLogText = CallLogMessageCodec.encode(
            isVideo = false,
            outcome = CallLogOutcome.ENDED,
            durationSeconds = 42L,
            callerUid = "u1"
        )
        val messages = listOf(
            ChatMessage(id = "m0", text = "Nos vemos en el café mañana"),
            ChatMessage(id = "m1", text = "Este mensaje borrado tenia cafe", deletedForEveryone = true),
            ChatMessage(
                id = "m2",
                text = "Mensaje bloqueado sobre cafe",
                unlockConfig = MessageUnlockConfig(
                    type = MessageUnlockType.TIME,
                    unlockTimestamp = System.currentTimeMillis() + 60_000L,
                    isUnlocked = false
                )
            ),
            ChatMessage(id = "m3", text = callLogText),
            ChatMessage(id = "m4", messageType = "document", documentName = "Factura_Cafe_2026.pdf"),
            ChatMessage(id = "m5", text = "CAFE listo para llevar")
        )

        val matches = findInChatSearchMatchIndices(messages, "café")
        assertEquals(listOf(5, 4, 0), matches)
        assertTrue(findInChatSearchMatchIndices(messages, "   ").isEmpty())
    }

    @Test
    fun inChatSearch_highlightsAccentInsensitiveSpanCorrectly() {
        val annotated = buildHighlightedSearchAnnotatedString(
            text = "Reunión rápida en San José",
            query = "jose",
            highlightBackground = Color.Yellow,
            highlightTextColor = Color.Black
        )
        assertEquals("Reunión rápida en San José", annotated.text)
        assertEquals(1, annotated.spanStyles.size)
        val span = annotated.spanStyles.first()
        assertEquals("José", annotated.text.substring(span.start, span.end))
    }

    @Test
    fun extractSharedLinks_deduplicatesAndOrdersNewestFirst() {
        val messages = listOf(
            ChatMessage(id = "m0", senderName = "Ana", text = "Mira https://example.com/uno."),
            ChatMessage(id = "m1", senderName = "Luis", text = "Borrado https://deleted.com/x", deletedForEveryone = true),
            ChatMessage(id = "m2", senderName = "Sofia", text = "Links: https://vyb.app/docs y https://vyb.app/docs")
        )
        val links = extractSharedLinksFromMessages(messages)
        assertEquals(2, links.size)
        assertEquals("https://vyb.app/docs", links[0].url)
        assertEquals("vyb.app", links[0].hostLabel)
        assertEquals("https://example.com/uno", links[1].url)
        assertEquals("example.com", links[1].hostLabel)
    }

    @Test
    fun liveTypingIndicator_formatsDirectAndGroupAndExpiresStaleEntries() {
        val nowMs = 1_750_000_000_000L
        val freshTs = Timestamp(Date(nowMs - 2_000L))
        val staleTs = Timestamp(Date(nowMs - 15_000L))

        val directTyping = Chat(
            id = "c_direct",
            chatType = "direct",
            participantUids = listOf("me", "peer1"),
            participantNames = mapOf("me" to "Yo", "peer1" to "Carlos"),
            typingStatus = mapOf("me" to "typing", "peer1" to "typing"),
            typingUpdatedAt = mapOf("me" to freshTs, "peer1" to freshTs)
        )
        val resolvedDirect = ChatViewModel.resolveActiveTypingIndicator(directTyping, "me", nowMs)
        assertNotNull(resolvedDirect)
        assertEquals("Escribiendo...", resolvedDirect?.label)
        assertFalse(resolvedDirect?.isRecording ?: true)

        val groupRecording = Chat(
            id = "c_group",
            chatType = "group",
            participantUids = listOf("me", "peer1", "peer2"),
            participantNames = mapOf("me" to "Yo", "peer1" to "Carlos", "peer2" to "Ana"),
            typingStatus = mapOf("peer1" to "typing", "peer2" to "recording"),
            typingUpdatedAt = mapOf("peer1" to freshTs, "peer2" to freshTs)
        )
        val resolvedGroup = ChatViewModel.resolveActiveTypingIndicator(groupRecording, "me", nowMs)
        assertNotNull(resolvedGroup)
        assertEquals("Ana está grabando audio...", resolvedGroup?.label)
        assertTrue(resolvedGroup?.isRecording ?: false)

        val staleChat = directTyping.copy(typingUpdatedAt = mapOf("peer1" to staleTs))
        assertNull(ChatViewModel.resolveActiveTypingIndicator(staleChat, "me", nowMs))
    }

    @Test
    fun canForwardMessage_blocksEphemeralLockedDeletedAndSystemMessages() {
        assertTrue(ChatViewModel.canForwardMessage(ChatMessage(id = "t1", messageType = "text", text = "Hola")))
        assertTrue(ChatViewModel.canForwardMessage(ChatMessage(id = "img1", messageType = "media", mediaType = "image")))
        assertFalse(ChatViewModel.canForwardMessage(ChatMessage(id = "del1", messageType = "text", text = "x", deletedForEveryone = true)))
        assertFalse(ChatViewModel.canForwardMessage(ChatMessage(id = "bomb1", messageType = "text", text = "x", bombDurationSec = 10L)))
        assertFalse(ChatViewModel.canForwardMessage(ChatMessage(id = "buzz1", messageType = "buzz", text = "Bip")))
        assertFalse(
            ChatViewModel.canForwardMessage(
                ChatMessage(
                    id = "lock1",
                    messageType = "text",
                    text = "secreto",
                    unlockConfig = MessageUnlockConfig(
                        type = MessageUnlockType.TIME,
                        unlockTimestamp = System.currentTimeMillis() + 60_000L,
                        isUnlocked = false
                    )
                )
            )
        )
    }

    @Test
    fun callSignalClassifier_scoresHdWifiGoodCellularFairAndPoorAccurately() {
        val hdWifi = WebRtcCallManager.classifyCallSignalQuality(
            rttMs = 38,
            packetLossPercent = 0.2,
            videoWidth = 1280,
            videoHeight = 720,
            fps = 30,
            isVideoCall = true,
            transport = NetworkTransport.WIFI
        )
        assertEquals(CallSignalLevel.EXCELLENT, hdWifi.level)
        assertTrue(hdWifi.isHdVideo)

        val stableCellular = WebRtcCallManager.classifyCallSignalQuality(
            rttMs = 115,
            packetLossPercent = 1.1,
            videoWidth = 854,
            videoHeight = 480,
            fps = 24,
            isVideoCall = true,
            transport = NetworkTransport.CELLULAR
        )
        assertEquals(CallSignalLevel.GOOD, stableCellular.level)
        assertFalse(stableCellular.isHdVideo)

        val fairCall = WebRtcCallManager.classifyCallSignalQuality(
            rttMs = 210,
            packetLossPercent = 3.0,
            videoWidth = 640,
            videoHeight = 360,
            fps = 15,
            isVideoCall = true,
            transport = NetworkTransport.CELLULAR
        )
        assertEquals(CallSignalLevel.FAIR, fairCall.level)

        val poorCall = WebRtcCallManager.classifyCallSignalQuality(
            rttMs = 420,
            packetLossPercent = 8.5,
            videoWidth = 320,
            videoHeight = 240,
            fps = 8,
            isVideoCall = true,
            transport = NetworkTransport.CELLULAR
        )
        assertEquals(CallSignalLevel.POOR, poorCall.level)
    }

    @Test
    fun qrCodeGenerator_producesValidIsoMatrixWithFinderPatterns() {
        val matrix = VybQrCodeGenerator.encode("https://vyb.app/@alexander")
        assertTrue(matrix.size >= 21 && (matrix.size - 21) % 4 == 0)
        // Top-left 7x7 finder outer border is dark and inner 5x5 ring is light
        for (i in 0..6) {
            assertTrue(matrix[0][i])
            assertTrue(matrix[6][i])
            assertTrue(matrix[i][0])
            assertTrue(matrix[i][6])
        }
        assertFalse(matrix[1][1])
        assertTrue(matrix[3][3])
        // Top-right and bottom-left finder centers are dark
        val n = matrix.size
        assertTrue(matrix[3][n - 4])
        assertTrue(matrix[n - 4][3])
    }

    @Test
    fun voicePlaybackSpeed_cyclesAndFormatsCleanly() {
        assertEquals(1.0f, normalizeVoicePlaybackSpeed(0.5f), 0.001f)
        assertEquals(1.5f, normalizeVoicePlaybackSpeed(1.5f), 0.001f)
        assertEquals(2.0f, normalizeVoicePlaybackSpeed(2.5f), 0.001f)

        assertEquals(1.5f, nextVoicePlaybackSpeed(1.0f), 0.001f)
        assertEquals(2.0f, nextVoicePlaybackSpeed(1.5f), 0.001f)
        assertEquals(1.0f, nextVoicePlaybackSpeed(2.0f), 0.001f)

        assertEquals("1x", formatVoicePlaybackSpeed(1.0f))
        assertEquals("1.5x", formatVoicePlaybackSpeed(1.5f))
        assertEquals("2x", formatVoicePlaybackSpeed(2.0f))
    }
}
