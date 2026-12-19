package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.core.NotificationHelper
import com.example.core.PreferencesStore
import com.example.core.VybInstantAlertsService
import com.example.data.model.Story
import com.example.ui.components.computeWaveformSeekFraction
import com.example.ui.components.generateVoiceWaveformAmplitudes
import com.example.ui.screens.buildStoryWallContactGroups
import com.example.ui.screens.filterStoryWallContactGroups
import com.example.ui.screens.resolveStaggeredStoryHeightDp
import com.google.firebase.Timestamp
import java.util.Date
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VybUiAndPushFixesTest {

    @Test
    fun storiesWall_groupsByContactAndOrdersUnseenNewestFirstThenSeenNewestFirst() {
        val nowMs = 1_750_000_000_000L
        val futureExp = Timestamp(Date(nowMs + 12 * 3600_000L))
        val stories = listOf(
            // Current user's own story should be excluded from contact cards (handled by "Tu historia")
            Story(
                id = "s_me",
                authorId = "me",
                authorName = "Yo",
                active = true,
                expiresAt = futureExp,
                createdAt = Timestamp(Date(nowMs - 60_000L))
            ),
            // Seen newer contact
            Story(
                id = "s_seen_new",
                authorId = "u_seen_new",
                authorName = "Sofía",
                authorUsername = "sofia",
                viewerUids = listOf("me"),
                active = true,
                expiresAt = futureExp,
                createdAt = Timestamp(Date(nowMs - 120_000L))
            ),
            // Unseen older contact
            Story(
                id = "s_unseen_old",
                authorId = "u_unseen_old",
                authorName = "Mateo",
                authorUsername = "mateo",
                viewerUids = emptyList(),
                active = true,
                expiresAt = futureExp,
                createdAt = Timestamp(Date(nowMs - 600_000L))
            ),
            // Unseen newer contact with 2 stories (first seen, second unseen)
            Story(
                id = "s_unseen_new_1",
                authorId = "u_unseen_new",
                authorName = "Camila",
                authorUsername = "camilav",
                viewerUids = listOf("me"),
                active = true,
                expiresAt = futureExp,
                createdAt = Timestamp(Date(nowMs - 900_000L))
            ),
            Story(
                id = "s_unseen_new_2",
                authorId = "u_unseen_new",
                authorName = "Camila",
                authorUsername = "camilav",
                viewerUids = emptyList(),
                active = true,
                expiresAt = futureExp,
                createdAt = Timestamp(Date(nowMs - 180_000L))
            ),
            // Seen older contact
            Story(
                id = "s_seen_old",
                authorId = "u_seen_old",
                authorName = "Diego",
                authorUsername = "diego",
                viewerUids = listOf("me"),
                active = true,
                expiresAt = futureExp,
                createdAt = Timestamp(Date(nowMs - 1_200_000L))
            )
        )

        val groups = buildStoryWallContactGroups(stories, currentUserId = "me", nowMs = nowMs)
        assertEquals(
            listOf("u_unseen_new", "u_unseen_old", "u_seen_new", "u_seen_old"),
            groups.map { it.authorId }
        )
        assertTrue(groups[0].hasUnseen)
        assertEquals(2, groups[0].stories.size)
        assertEquals(1, groups[0].firstUnseenIndex)
        assertEquals("s_unseen_new_2", groups[0].coverStory.id)
        assertFalse(groups[2].hasUnseen)
        assertFalse(groups[3].hasUnseen)
    }

    @Test
    fun storiesWall_filtersContactsByNameOrUsernameAndVariesStaggeredHeights() {
        val nowMs = 1_750_000_000_000L
        val futureExp = Timestamp(Date(nowMs + 12 * 3600_000L))
        val groups = buildStoryWallContactGroups(
            stories = listOf(
                Story(id = "s1", authorId = "u1", authorName = "Valentina Solís", authorUsername = "valesolis", active = true, expiresAt = futureExp, createdAt = Timestamp(Date(nowMs - 10_000L))),
                Story(id = "s2", authorId = "u2", authorName = "Andrés Rojas", authorUsername = "arojas", active = true, expiresAt = futureExp, createdAt = Timestamp(Date(nowMs - 20_000L)))
            ),
            currentUserId = "me",
            nowMs = nowMs
        )

        assertEquals(1, filterStoryWallContactGroups(groups, "@vales").size)
        assertEquals("u1", filterStoryWallContactGroups(groups, "Valentina").first().authorId)
        assertEquals(2, filterStoryWallContactGroups(groups, "   ").size)
        assertNotEquals(resolveStaggeredStoryHeightDp(0), resolveStaggeredStoryHeightDp(1))
    }

    @Test
    fun voiceWaveformAmplitudes_areDeterministicOrganicAndBounded() {
        val barsA1 = generateVoiceWaveformAmplitudes("msg_voice_001", barCount = 32)
        val barsA2 = generateVoiceWaveformAmplitudes("msg_voice_001", barCount = 32)
        val barsB = generateVoiceWaveformAmplitudes("msg_voice_999", barCount = 32)

        assertEquals(32, barsA1.size)
        assertEquals(barsA1, barsA2)
        assertNotEquals(barsA1, barsB)
        assertTrue(barsA1.all { it in 0.18f..1.0f })
        assertTrue(barsA1.distinct().size > 10)
    }

    @Test
    fun voiceWaveformSeekFraction_clampsBoundsAndHandlesZeroWidth() {
        assertEquals(0f, computeWaveformSeekFraction(50f, 0f), 0.0001f)
        assertEquals(0f, computeWaveformSeekFraction(-12f, 200f), 0.0001f)
        assertEquals(0.5f, computeWaveformSeekFraction(100f, 200f), 0.0001f)
        assertEquals(1f, computeWaveformSeekFraction(250f, 200f), 0.0001f)
    }

    @Test
    fun extractNavTarget_parsesRawFcmSystemTrayChatExtras() {
        val intent = Intent().apply {
            putExtra("chatId", "chat_abc_123")
            putExtra("channelType", "chat")
        }
        val target = NotificationHelper.extractNavTarget(intent)
        assertNotNull(target)
        assertEquals("chat_abc_123", target?.targetChatId)
        assertFalse(target?.openRequestsTab == true)
        assertFalse(target?.openCallsTab == true)
    }

    @Test
    fun extractNavTarget_parsesRawFcmSystemTrayCallAndRequestExtras() {
        val callIntent = Intent().apply {
            putExtra("openCalls", "true")
            putExtra("channelType", "call")
        }
        val callTarget = NotificationHelper.extractNavTarget(callIntent)
        assertNotNull(callTarget)
        assertTrue(callTarget?.openCallsTab == true)

        val reqIntent = Intent().apply {
            putExtra("type", "request")
        }
        val reqTarget = NotificationHelper.extractNavTarget(reqIntent)
        assertNotNull(reqTarget)
        assertTrue(reqTarget?.openRequestsTab == true)
    }

    @Test
    fun ensureChannels_registersAllHighImportanceNotificationChannels() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        NotificationHelper.ensureChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val expectedIds = listOf(
            NotificationHelper.CHANNEL_CHAT,
            NotificationHelper.CHANNEL_BUZZ,
            NotificationHelper.CHANNEL_CALL,
            NotificationHelper.CHANNEL_SINPE,
            NotificationHelper.CHANNEL_REQUEST
        )
        expectedIds.forEach { channelId ->
            val channel = nm.getNotificationChannel(channelId)
            assertNotNull("Expected notification channel $channelId to be registered", channel)
            assertEquals(
                "Channel $channelId must use IMPORTANCE_HIGH for instant wake delivery",
                NotificationManager.IMPORTANCE_HIGH,
                channel.importance
            )
        }

        val statusChannel = nm.getNotificationChannel(NotificationHelper.CHANNEL_CONNECTION_STATUS)
        assertNotNull("Expected silent instant connection channel to be registered", statusChannel)
        assertEquals(
            "Instant connection status channel must stay silent (IMPORTANCE_MIN)",
            NotificationManager.IMPORTANCE_MIN,
            statusChannel.importance
        )
        assertFalse(statusChannel.canShowBadge())
    }

    @Test
    fun instantBackgroundAlerts_guardAndPreferencePersistCorrectly() = runBlocking {
        assertTrue(VybInstantAlertsService.shouldRunService(enabled = true, hasAuthenticatedUser = true, hasNotificationPermission = true))
        assertFalse(VybInstantAlertsService.shouldRunService(enabled = false, hasAuthenticatedUser = true, hasNotificationPermission = true))
        assertFalse(VybInstantAlertsService.shouldRunService(enabled = true, hasAuthenticatedUser = false, hasNotificationPermission = true))
        assertFalse(VybInstantAlertsService.shouldRunService(enabled = true, hasAuthenticatedUser = true, hasNotificationPermission = false))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = PreferencesStore(context)
        assertTrue(prefs.isInstantBackgroundAlertsEnabled())
        prefs.setInstantBackgroundAlertsEnabled(false)
        assertFalse(prefs.isInstantBackgroundAlertsEnabled())
        prefs.setInstantBackgroundAlertsEnabled(true)
        assertTrue(prefs.isInstantBackgroundAlertsEnabled())
    }

    @Test
    fun bipPerChatLimitAndProcessedDeduplication_preventHistoricalVibration() {
        val nowMs = 1_765_440_000_000L
        val todayKey = com.example.ui.viewmodel.ChatViewModel.currentDateKey(nowMs)
        val chatFresh = com.example.data.model.Chat(
            id = "chat_a",
            participantUids = listOf("u1", "u2")
        )
        assertEquals(
            3,
            com.example.ui.viewmodel.ChatViewModel.remainingDailyBuzzCountForChat(
                chat = chatFresh,
                currentUid = "u1",
                nowMillis = nowMs
            )
        )
        val chatMaxed = chatFresh.copy(
            buzzCounts = mapOf("u1" to 3L),
            buzzDates = mapOf("u1" to todayKey)
        )
        assertEquals(
            0,
            com.example.ui.viewmodel.ChatViewModel.remainingDailyBuzzCountForChat(
                chat = chatMaxed,
                currentUid = "u1",
                nowMillis = nowMs
            )
        )
        val chatYesterdayMaxed = chatFresh.copy(
            buzzCounts = mapOf("u1" to 3L),
            buzzDates = mapOf("u1" to "2020-01-01")
        )
        assertEquals(
            3,
            com.example.ui.viewmodel.ChatViewModel.remainingDailyBuzzCountForChat(
                chat = chatYesterdayMaxed,
                currentUid = "u1",
                nowMillis = nowMs
            )
        )

        val freshIncomingBuzz = com.example.data.model.ChatMessage(
            id = "b_fresh",
            chatId = "chat_a",
            senderId = "u2",
            messageType = "buzz",
            text = "Bip",
            buzzProcessedBy = listOf("u2"),
            createdAt = com.google.firebase.Timestamp(java.util.Date(nowMs - 5_000L))
        )
        assertTrue(
            com.example.ui.viewmodel.ChatViewModel.shouldTriggerBuzzAlert(
                message = freshIncomingBuzz,
                currentUid = "u1",
                nowMillis = nowMs
            )
        )
        // Once processed in Firestore, reopening the chat must NEVER vibrate again
        assertFalse(
            com.example.ui.viewmodel.ChatViewModel.shouldTriggerBuzzAlert(
                message = freshIncomingBuzz.copy(buzzProcessedBy = listOf("u2", "u1")),
                currentUid = "u1",
                nowMillis = nowMs
            )
        )
        // Old historical buzz from days ago must NEVER vibrate even if legacy doc lacked buzzProcessedBy
        val oldHistoricalBuzz = freshIncomingBuzz.copy(
            id = "b_old",
            createdAt = com.google.firebase.Timestamp(java.util.Date(nowMs - 86_400_000L * 5))
        )
        assertFalse(
            com.example.ui.viewmodel.ChatViewModel.shouldTriggerBuzzAlert(
                message = oldHistoricalBuzz,
                currentUid = "u1",
                nowMillis = nowMs
            )
        )
    }

    @Test
    fun onboardingPrefs_persistsFirstLaunchCompletionViaSharedPreferences() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.ui.components.VybOnboardingPrefs.reset(context)
        assertFalse(com.example.ui.components.VybOnboardingPrefs.isCompleted(context))

        com.example.ui.components.VybOnboardingPrefs.markCompleted(context)
        assertTrue(com.example.ui.components.VybOnboardingPrefs.isCompleted(context))
        assertTrue(
            com.example.ui.components.VybOnboardingCards.any { card ->
                card.body.contains("3 Bips", ignoreCase = true)
            }
        )
        assertEquals("chats", com.example.ui.components.VybOnboardingCards.first().routeKey)
        assertTrue(
            com.example.ui.components.VybOnboardingCards.any { card ->
                card.routeKey == "historias" && card.title.contains("Muro de Historias", ignoreCase = true)
            }
        )
        assertFalse(
            com.example.ui.components.VybOnboardingCards.any { card ->
                card.title.contains("feed", ignoreCase = true) || card.body.contains("publicaciones", ignoreCase = true)
            }
        )
    }

    @Test
    fun incomingCallFullScreenIntent_andAutoAcceptExtractionWork() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val lockscreenIntent = NotificationHelper.buildIncomingCallIntent(
            context = context,
            callId = "call_999",
            callerName = "Alex",
            callerAvatar = null,
            callType = "video",
            isGroupCall = false,
            groupTitle = null
        )
        assertEquals(IncomingCallActivity::class.java.name, lockscreenIntent.component?.className)
        assertEquals("call_999", lockscreenIntent.getStringExtra(NotificationHelper.EXTRA_CALL_ID))
        assertEquals("video", lockscreenIntent.getStringExtra(NotificationHelper.EXTRA_CALL_TYPE))

        val acceptMainIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(NotificationHelper.EXTRA_ACCEPT_CALL_ID, "call_999")
        }
        val target = NotificationHelper.extractNavTarget(acceptMainIntent)
        assertNotNull(target)
        assertTrue(target?.openCallsTab == true)
        assertEquals("call_999", target?.acceptCallId)
    }

    @Test
    fun vybStoriesIcons_haveExact24DpThreeCardFanFilledAndOutlinedVariants() {
        val filled = com.example.ui.components.VybStoriesIcons.Filled
        val outlined = com.example.ui.components.VybStoriesIcons.Outlined

        assertEquals(24f, filled.viewportWidth)
        assertEquals(24f, filled.viewportHeight)
        assertEquals(24f, outlined.viewportWidth)
        assertEquals(24f, outlined.viewportHeight)
        assertEquals(3, filled.root.size)
        assertEquals(3, outlined.root.size)
        assertTrue(filled.name != outlined.name)
    }

    @Test
    fun chatAutoScrollCommand_scrollsToBottomOnSendEvenAtPageCapAndPreservesHistoryPagination() {
        // Initial open jumps directly to bottom
        assertEquals(
            com.example.ui.screens.ChatAutoScrollCommand.JUMP_TO_BOTTOM,
            com.example.ui.screens.resolveChatAutoScrollCommand(
                chatId = "chat_1",
                initialScrolledChatId = null,
                prevLastMessageId = null,
                newLastMessageId = "msg_50",
                newLastMessageSenderId = "peer",
                currentUserId = "me",
                pendingForceScrollToBottom = false,
                isNearBottom = false
            )
        )

        // Sending own message when at 50-message page cap (newLastMessageId changes, scrolled up)
        assertEquals(
            com.example.ui.screens.ChatAutoScrollCommand.ANIMATE_TO_BOTTOM,
            com.example.ui.screens.resolveChatAutoScrollCommand(
                chatId = "chat_1",
                initialScrolledChatId = "chat_1",
                prevLastMessageId = "msg_50",
                newLastMessageId = "msg_51",
                newLastMessageSenderId = "me",
                currentUserId = "me",
                pendingForceScrollToBottom = false,
                isNearBottom = false
            )
        )

        // Explicit pending send triggers immediate animation to bottom
        assertEquals(
            com.example.ui.screens.ChatAutoScrollCommand.ANIMATE_TO_BOTTOM,
            com.example.ui.screens.resolveChatAutoScrollCommand(
                chatId = "chat_1",
                initialScrolledChatId = "chat_1",
                prevLastMessageId = "msg_50",
                newLastMessageId = "msg_50",
                newLastMessageSenderId = "peer",
                currentUserId = "me",
                pendingForceScrollToBottom = true,
                isNearBottom = false
            )
        )

        // Loading older messages at top keeps lastMessageId identical -> must NOT jump back down
        assertEquals(
            com.example.ui.screens.ChatAutoScrollCommand.NONE,
            com.example.ui.screens.resolveChatAutoScrollCommand(
                chatId = "chat_1",
                initialScrolledChatId = "chat_1",
                prevLastMessageId = "msg_50",
                newLastMessageId = "msg_50",
                newLastMessageSenderId = "peer",
                currentUserId = "me",
                pendingForceScrollToBottom = false,
                isNearBottom = false
            )
        )

        // Incoming peer message follows when near bottom, stays put when reading old history
        assertEquals(
            com.example.ui.screens.ChatAutoScrollCommand.ANIMATE_TO_BOTTOM,
            com.example.ui.screens.resolveChatAutoScrollCommand(
                chatId = "chat_1",
                initialScrolledChatId = "chat_1",
                prevLastMessageId = "msg_50",
                newLastMessageId = "msg_51",
                newLastMessageSenderId = "peer",
                currentUserId = "me",
                pendingForceScrollToBottom = false,
                isNearBottom = true
            )
        )
        assertEquals(
            com.example.ui.screens.ChatAutoScrollCommand.NONE,
            com.example.ui.screens.resolveChatAutoScrollCommand(
                chatId = "chat_1",
                initialScrolledChatId = "chat_1",
                prevLastMessageId = "msg_50",
                newLastMessageId = "msg_51",
                newLastMessageSenderId = "peer",
                currentUserId = "me",
                pendingForceScrollToBottom = false,
                isNearBottom = false
            )
        )

        // Bottom anchor index calculation accounts for load-older header + bottom sentinel
        assertEquals(51, com.example.ui.screens.computeChatBottomScrollIndex(52, 50, true))
        assertEquals(51, com.example.ui.screens.computeChatBottomScrollIndex(0, 50, true))
        assertEquals(10, com.example.ui.screens.computeChatBottomScrollIndex(0, 10, false))
    }
}
