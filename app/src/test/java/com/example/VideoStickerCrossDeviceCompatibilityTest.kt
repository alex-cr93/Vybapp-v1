package com.example

import android.content.Context
import android.graphics.Bitmap
import android.view.LayoutInflater
import android.view.TextureView
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.media3.ui.PlayerView
import androidx.test.core.app.ApplicationProvider
import com.example.core.CustomStickerRecord
import com.example.core.MediaUtils
import com.example.core.StickerCreatorEngine
import com.example.data.model.ChatMessage
import com.example.data.model.ThemeMode
import com.example.ui.components.LocalVybAnimationsActive
import com.example.ui.screens.ChatVideoSoundStickerMessageContent
import com.example.ui.screens.buildCompatibleStickerExoPlayer
import com.example.ui.theme.VYBTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class VideoStickerCrossDeviceCompatibilityTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `vyb_texture_player_view inflates with TextureView surface for cross-device LazyColumn compatibility`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val playerView = LayoutInflater.from(context)
            .inflate(R.layout.vyb_texture_player_view, null, false) as PlayerView
        assertTrue(
            "Video sticker PlayerView must use TextureView rather than SurfaceView",
            playerView.videoSurfaceView is TextureView
        )
    }

    @Test
    fun `compatible sticker ExoPlayer builds cleanly in both hardware and software-preferred modes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val hwPlayer = buildCompatibleStickerExoPlayer(context, preferSoftwareDecoder = false)
        val swPlayer = buildCompatibleStickerExoPlayer(context, preferSoftwareDecoder = true)
        try {
            assertNotNull(hwPlayer)
            assertNotNull(swPlayer)
        } finally {
            hwPlayer.release()
            swPlayer.release()
        }
    }

    @Test
    fun `prepareStickerUploadPayload re-encodes oversized PNG preview into compact JPEG data URI`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "test_video_stickers").apply { mkdirs() }
        val videoFile = File(dir, "clip_1.mp4").apply {
            writeBytes(ByteArray(1024) { (it % 127).toByte() })
        }

        // Create an intentionally large high-entropy PNG (> 180k base64 chars) that previously produced null previewDataUri
        val bmp = Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888)
        for (y in 0 until 480) {
            for (x in 0 until 480) {
                bmp.setPixel(x, y, (0xFF000000.toInt()) or (((x * 37 + y * 91) and 0xFFFFFF)))
            }
        }
        val previewFile = File(dir, "clip_1_preview.png")
        previewFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        val record = CustomStickerRecord(
            id = "stk_test_1",
            label = "Test",
            filePath = videoFile.absolutePath,
            previewPath = previewFile.absolutePath,
            mimeType = "video/mp4",
            isVideo = true,
            hasSound = true,
            durationSec = 4,
            createdAtMs = 1L
        )

        val payload = StickerCreatorEngine.prepareStickerUploadPayload(record)
        assertNotNull("Upload payload should be built", payload)
        assertEquals("video/mp4", payload!!.mimeType)
        val preview = payload.previewDataUri
        assertNotNull("Video sticker must always carry a compact preview thumbnail across devices", preview)
        assertTrue(preview!!.startsWith("data:image/"))
        assertTrue(preview.length <= MediaUtils.MAX_PREVIEW_DATA_URI_CHARS)
    }

    @Test
    fun `writeTempMediaFile writes atomically and findCachedTempMediaFile resolves cached clip`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mediaId = "med_atomic_test_${System.nanoTime()}"
        val bytes = ByteArray(2048) { (it and 0xFF).toByte() }

        val written = MediaUtils.writeTempMediaFile(
            context = context,
            mediaId = mediaId,
            mimeType = "video/mp4",
            bytes = bytes
        )
        assertTrue(written.exists())
        assertEquals(bytes.size.toLong(), written.length())
        assertTrue(written.name.endsWith(".mp4"))

        val cached = MediaUtils.findCachedTempMediaFile(context, mediaId)
        assertNotNull(cached)
        assertEquals(written.absolutePath, cached!!.absolutePath)
    }

    @Test
    fun `video sticker shows retry affordance when download fails and retries on tap`() {
        val loadAttempts = AtomicInteger(0)
        val tinyPreviewDataUri = run {
            val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, baos)
            bmp.recycle()
            StickerCreatorEngine.encodeSmallImageToDataUri(baos.toByteArray(), "image/jpeg")
        }

        val msg = ChatMessage(
            id = "m_vid_retry",
            messageType = "media",
            mediaType = "video",
            mediaId = "med_missing_once",
            mediaPreviewData = tinyPreviewDataUri,
            documentName = StickerCreatorEngine.TAG_STICKER_VIDEO_SOUND,
            text = "Sticker con sonido"
        )

        composeRule.setContent {
            VYBTheme {
                CompositionLocalProvider(LocalVybAnimationsActive provides true) {
                    ChatVideoSoundStickerMessageContent(
                        msg = msg,
                        isMine = false,
                        isSoundPlaying = false,
                        isSpotlightPreview = false,
                        loadFullMediaFile = {
                            loadAttempts.incrementAndGet()
                            null
                        },
                        onToggleSound = {},
                        onDoubleTap = {},
                        onLongPress = {},
                        timestampContent = { Text("12:00") }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        assertEquals(1, loadAttempts.get())
        composeRule.onNodeWithTag("msg_video_sticker_m_vid_retry").assertIsDisplayed()
        composeRule.onNodeWithTag("video_sticker_retry_badge_m_vid_retry", useUnmergedTree = true)
            .assertIsDisplayed()

        // Tapping the sticker retries downloading the clip (combinedClickable waits past double-tap timeout)
        composeRule.onNodeWithTag("msg_video_sticker_m_vid_retry").performClick()
        composeRule.mainClock.advanceTimeBy(500L)
        composeRule.waitForIdle()
        assertEquals(2, loadAttempts.get())
    }
}
