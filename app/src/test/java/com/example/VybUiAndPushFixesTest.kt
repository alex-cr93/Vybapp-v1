package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.core.NotificationHelper
import com.example.core.PreferencesStore
import com.example.core.VybInstantAlertsService
import com.example.ui.components.computeWaveformSeekFraction
import com.example.ui.components.generateVoiceWaveformAmplitudes
import com.example.ui.components.resolveFeedCapsuleReaction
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
    fun feedCapsuleReaction_prefersUserOwnReactionOverHigherVotedReaction() {
        val reactions = mapOf(
            "que_chiva" to listOf("u2", "u3", "u4"),
            "buena_vibra" to listOf("u1")
        )
        val state = resolveFeedCapsuleReaction(
            reactions = reactions,
            likedBy = listOf("u2"),
            currentUserId = "u1"
        )
        assertEquals("buena_vibra", state.myReaction?.key)
        assertEquals("buena_vibra", state.displayReaction?.key)
        assertEquals(4, state.totalCount)
    }

    @Test
    fun feedCapsuleReaction_fallsBackToTopReactionWhenUserHasNotReacted() {
        val reactions = mapOf(
            "pura_vida" to listOf("u2"),
            "que_rajado" to listOf("u3", "u4", "u5")
        )
        val state = resolveFeedCapsuleReaction(
            reactions = reactions,
            likedBy = listOf("u6"),
            currentUserId = "u1"
        )
        assertNull(state.myReaction)
        assertEquals("que_rajado", state.displayReaction?.key)
        assertEquals(5, state.totalCount)
    }

    @Test
    fun feedCapsuleReaction_returnsNullDisplayReactionWhenEmpty() {
        val state = resolveFeedCapsuleReaction(
            reactions = emptyMap(),
            likedBy = emptyList(),
            currentUserId = "u1"
        )
        assertNull(state.myReaction)
        assertNull(state.displayReaction)
        assertEquals(0, state.totalCount)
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
}
