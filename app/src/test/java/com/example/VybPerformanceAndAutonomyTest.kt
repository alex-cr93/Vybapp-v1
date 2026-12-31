package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.core.LocationHelper
import com.example.core.StickerCreatorEngine
import com.example.data.model.ChatMessage
import com.example.data.model.ThemeMode
import com.example.ui.components.LocalVybAnimationsActive
import com.example.ui.components.VybRoundedSquareAvatar
import com.example.ui.components.rememberVybShimmerBrush
import com.example.ui.components.shouldRunVybAmbientAnimations
import com.example.ui.screens.resolveChatMessageContentType
import com.example.ui.theme.VYBTheme
import com.google.android.gms.location.Priority
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VybPerformanceAndAutonomyTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `ambient animations pause automatically when backgrounded in power saver or animator scale zero`() {
        assertTrue(
            shouldRunVybAmbientAnimations(
                isLifecycleResumed = true,
                isPowerSaveMode = false,
                animatorDurationScale = 1f
            )
        )
        assertFalse(
            shouldRunVybAmbientAnimations(
                isLifecycleResumed = false,
                isPowerSaveMode = false,
                animatorDurationScale = 1f
            )
        )
        assertFalse(
            shouldRunVybAmbientAnimations(
                isLifecycleResumed = true,
                isPowerSaveMode = true,
                animatorDurationScale = 1f
            )
        )
        assertFalse(
            shouldRunVybAmbientAnimations(
                isLifecycleResumed = true,
                isPowerSaveMode = false,
                animatorDurationScale = 0f
            )
        )
    }

    @Test
    fun `adaptive GPS lowers priority and stretches interval when power saver or low battery is active`() {
        val normal = LocationHelper.resolveAdaptiveLocationConfig(
            isPowerSaveMode = false,
            batteryPercent = 78,
            requestedIntervalMs = 8_000L
        )
        assertEquals(Priority.PRIORITY_HIGH_ACCURACY, normal.priority)
        assertEquals(8_000L, normal.intervalMs)
        assertEquals(10f, normal.minUpdateDistanceMeters)

        val powerSave = LocationHelper.resolveAdaptiveLocationConfig(
            isPowerSaveMode = true,
            batteryPercent = 80,
            requestedIntervalMs = 8_000L
        )
        assertEquals(Priority.PRIORITY_BALANCED_POWER_ACCURACY, powerSave.priority)
        assertTrue(powerSave.intervalMs >= 25_000L)
        assertEquals(20f, powerSave.minUpdateDistanceMeters)

        val lowBattery = LocationHelper.resolveAdaptiveLocationConfig(
            isPowerSaveMode = false,
            batteryPercent = 18,
            requestedIntervalMs = 8_000L
        )
        assertEquals(Priority.PRIORITY_BALANCED_POWER_ACCURACY, lowBattery.priority)
        assertTrue(lowBattery.intervalMs >= 25_000L)
    }

    @Test
    fun `live location write filter skips stationary jitter and publishes on movement or heartbeat`() {
        val baseLat = 9.9281
        val baseLng = -84.0907
        val t0 = 100_000L

        // Same spot 5s later -> skip redundant Firestore write
        assertFalse(
            LocationHelper.shouldPublishLiveLocationUpdate(
                lastLat = baseLat,
                lastLng = baseLng,
                lastPublishedMs = t0,
                newLat = baseLat + 0.00001, // ~1.1m jitter
                newLng = baseLng,
                nowMs = t0 + 5_000L
            )
        )

        // Moved ~22 meters -> publish immediately
        assertTrue(
            LocationHelper.shouldPublishLiveLocationUpdate(
                lastLat = baseLat,
                lastLng = baseLng,
                lastPublishedMs = t0,
                newLat = baseLat + 0.0002,
                newLng = baseLng,
                nowMs = t0 + 5_000L
            )
        )

        // Stationary but heartbeat window elapsed (25s) -> publish freshness update
        assertTrue(
            LocationHelper.shouldPublishLiveLocationUpdate(
                lastLat = baseLat,
                lastLng = baseLng,
                lastPublishedMs = t0,
                newLat = baseLat,
                newLng = baseLng,
                nowMs = t0 + 25_000L
            )
        )
    }

    @Test
    fun `chat message contentType distinguishes gifs stickers videos images bombs and text for slot reuse`() {
        val gifMsg = ChatMessage(
            id = "m1",
            messageType = "media",
            mediaType = "image",
            documentName = StickerCreatorEngine.TAG_GIF
        )
        val imgStickerMsg = ChatMessage(
            id = "m2",
            messageType = "media",
            mediaType = "image",
            documentName = StickerCreatorEngine.TAG_STICKER_IMAGE
        )
        val vidStickerMsg = ChatMessage(
            id = "m3",
            messageType = "media",
            mediaType = "video",
            documentName = StickerCreatorEngine.TAG_STICKER_VIDEO_SOUND
        )
        val photoMsg = ChatMessage(id = "m4", messageType = "media", mediaType = "image")
        val bombTextMsg = ChatMessage(id = "m5", messageType = "text", bombDurationSec = 10)
        val deletedMsg = ChatMessage(id = "m6", messageType = "text", deletedForEveryone = true)

        assertEquals("media_gif", resolveChatMessageContentType(gifMsg))
        assertEquals("media_sticker_img", resolveChatMessageContentType(imgStickerMsg))
        assertEquals("media_sticker_vid", resolveChatMessageContentType(vidStickerMsg))
        assertEquals("media_image", resolveChatMessageContentType(photoMsg))
        assertEquals("bomb_text", resolveChatMessageContentType(bombTextMsg))
        assertEquals("deleted", resolveChatMessageContentType(deletedMsg))
    }

    @Test
    fun `avatar ring and shimmer render cleanly when ambient animations are paused`() {
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                CompositionLocalProvider(LocalVybAnimationsActive provides false) {
                    val staticBrush = rememberVybShimmerBrush()
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(staticBrush)
                            .testTag("paused_shimmer_box")
                    ) {
                        VybRoundedSquareAvatar(
                            avatarUrl = null,
                            displayName = "Thiago",
                            statusText = "En linea",
                            size = 52.dp,
                            modifier = Modifier.testTag("paused_status_avatar")
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("paused_shimmer_box").assertIsDisplayed()
        composeRule.onNodeWithTag("paused_status_avatar").assertIsDisplayed()
    }
}
