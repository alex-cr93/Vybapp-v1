package com.example

import com.example.core.BitmapMemoryCache
import com.example.core.OfflineMessageOutboxStore
import com.example.core.QueuedTextMessage
import com.example.ui.viewmodel.ActiveCallUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class VybReliabilityImprovementsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun offlineOutbox_persistsOrdersUpdatesAndRemovesMessages() {
        val file = File(tempFolder.root, "outbox_test.json")
        val store = OfflineMessageOutboxStore(file)

        val second = QueuedTextMessage(
            localId = "msg-2",
            chatId = "chat-1",
            senderId = "u1",
            senderName = "Ana",
            text = "Segundo mensaje",
            createdAtMillis = 2000L
        )
        val first = QueuedTextMessage(
            localId = "msg-1",
            chatId = "chat-1",
            senderId = "u1",
            senderName = "Ana",
            text = "Primer mensaje",
            createdAtMillis = 1000L
        )

        store.enqueue(second)
        store.enqueue(first)

        // Reload via fresh store instance to verify disk durability and chronological ordering.
        val reloaded = OfflineMessageOutboxStore(file).loadAll()
        assertEquals(listOf("msg-1", "msg-2"), reloaded.map { it.localId })
        assertEquals(QueuedTextMessage.STATUS_PENDING, reloaded[0].status)

        store.updateStatus("msg-1", QueuedTextMessage.STATUS_FAILED, incrementAttempt = true)
        val afterUpdate = OfflineMessageOutboxStore(file).loadAll()
        val updatedFirst = afterUpdate.first { it.localId == "msg-1" }
        assertEquals(QueuedTextMessage.STATUS_FAILED, updatedFirst.status)
        assertEquals(1, updatedFirst.attemptCount)

        store.remove("msg-1")
        val afterRemove = OfflineMessageOutboxStore(file).loadAll()
        assertEquals(listOf("msg-2"), afterRemove.map { it.localId })
    }

    @Test
    fun offlineOutbox_detectsTransientNetworkFailuresOnly() {
        assertTrue(OfflineMessageOutboxStore.isNetworkOrTransientFailure(UnknownHostException("offline")))
        assertTrue(OfflineMessageOutboxStore.isNetworkOrTransientFailure(SocketTimeoutException("timed out")))
        assertTrue(OfflineMessageOutboxStore.isNetworkOrTransientFailure(IOException("broken pipe")))
        assertTrue(
            OfflineMessageOutboxStore.isNetworkOrTransientFailure(
                RuntimeException("wrapped", IllegalStateException("Client is offline"))
            )
        )
        assertFalse(
            OfflineMessageOutboxStore.isNetworkOrTransientFailure(
                IllegalArgumentException("Validation failed")
            )
        )
        assertFalse(OfflineMessageOutboxStore.isNetworkOrTransientFailure(null))
    }

    @Test
    fun bitmapMemoryCache_trimDiskMediaCache_evictsOldestMediaFilesAndPreservesOthers() {
        val dir = tempFolder.newFolder("media_cache")

        val unrelated = File(dir, "other_cache.dat").apply {
            writeBytes(ByteArray(500))
            setLastModified(1_000L)
        }
        val oldest = File(dir, "vyb_media_old.jpg").apply {
            writeBytes(ByteArray(400))
            setLastModified(2_000L)
        }
        val middle = File(dir, "vyb_media_mid.mp4").apply {
            writeBytes(ByteArray(400))
            setLastModified(3_000L)
        }
        val newest = File(dir, "vyb_media_new.m4a").apply {
            writeBytes(ByteArray(400))
            setLastModified(4_000L)
        }

        // Total vyb_media_* bytes = 1200. Trimming to 850 should evict only the oldest file (400 bytes).
        val deletedCount = BitmapMemoryCache.trimDiskMediaCache(dir, maxBytes = 850L)

        assertEquals(1, deletedCount)
        assertFalse(oldest.exists())
        assertTrue(middle.exists())
        assertTrue(newest.exists())
        assertTrue(unrelated.exists())
    }

    @Test
    fun activeCallUiState_defaultsNotMinimizedAndSupportsMinimizedToggle() {
        val initial = ActiveCallUiState()
        assertFalse(initial.isMinimized)

        val minimized = initial.copy(isMinimized = true)
        assertTrue(minimized.isMinimized)

        val restored = minimized.copy(isMinimized = false)
        assertFalse(restored.isMinimized)
    }

    @Test
    fun notificationAvatarLoader_extractsCleanInitialsForFallbackAvatar() {
        assertEquals("LM", com.example.core.NotificationAvatarLoader.extractInitials("Lourdes Miturn"))
        assertEquals("A", com.example.core.NotificationAvatarLoader.extractInitials("Ana"))
        assertEquals("V", com.example.core.NotificationAvatarLoader.extractInitials("   "))
        assertEquals("V", com.example.core.NotificationAvatarLoader.extractInitials(null))
    }

    @Test
    fun bombMessages_leaveNoTraceInChatPreviewOrMessageList() {
        val legacyDestroyedChat = com.example.data.model.Chat(
            id = "c1",
            participantUids = listOf("u1", "u2"),
            lastMessageText = "💣 Mensaje autodestruido",
            lastMessageSenderId = "u2"
        )
        assertEquals(
            "",
            com.example.ui.viewmodel.ChatViewModel.resolveVisibleLastMessage(legacyDestroyedChat, "u1")
        )

        val live = listOf(
            com.example.data.model.ChatMessage(id = "m1", messageType = "text", text = "Hola"),
            com.example.data.model.ChatMessage(id = "m2", messageType = "bomb_destroyed_ghost", text = "")
        )
        val filtered = com.example.ui.viewmodel.ChatViewModel.mergeMessagesWithBombTombstones(
            liveMessages = live,
            tombstones = listOf(
                com.example.data.model.ChatMessage(id = "m3", messageType = "bomb_destroyed_ghost", text = "")
            )
        )
        assertEquals(listOf("m1"), filtered.map { it.id })
    }
}
