package com.example

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.CustomStickerRecord
import com.example.core.GiphyLoadResult
import com.example.core.GiphyRepository
import com.example.core.StickerCreatorEngine
import com.example.data.model.ThemeMode
import com.example.ui.components.ChatUnicodeEmojiPanel
import com.example.ui.components.StickerCreatorDialog
import com.example.ui.components.VybMultimediaTab
import com.example.ui.screens.resolveStrategistOptionAccent
import com.example.ui.theme.VYBTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VybMultimediaKeyboardAndStrategistTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `spanish emoji panel shows recents header with zero placeholder text when empty and displays recents when populated`() {
        var recents by mutableStateOf<List<String>>(emptyList())

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                ChatUnicodeEmojiPanel(
                    recentEmojis = recents,
                    onEmojiSelected = { emoji -> recents = listOf(emoji) + recents.filterNot { it == emoji } },
                    onBackspace = {},
                    onSwitchToKeyboard = {}
                )
            }
        }

        // Always visible Spanish recents header, zero English or empty placeholder text
        composeRule.onNodeWithTag("emoji_recents_header").assertIsDisplayed()
        composeRule.onNodeWithText("Uso de emojis recientes").assertIsDisplayed()
        composeRule.onNodeWithText("You haven't used any emojis yet", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Caritas y emociones").assertIsDisplayed()

        // Using an emoji populates it under "Uso de emojis recientes"
        composeRule.onNodeWithTag("emoji_item_😀").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("emoji_recent_item_😀").assertIsDisplayed()
    }

    @Test
    fun `multimedia panel updates dynamic Spanish search placeholders and hides default sticker labels`() {
        var activeTab by mutableStateOf(VybMultimediaTab.EMOJIS)
        var createClicked = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                ChatUnicodeEmojiPanel(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    customStickers = listOf(
                        CustomStickerRecord(
                            id = "stk_custom_1",
                            label = "risa viral",
                            filePath = "/tmp/fake1.mp4",
                            isVideo = true,
                            hasSound = true,
                            durationSec = 3
                        ),
                        CustomStickerRecord(
                            id = "stk_blank_2",
                            label = "",
                            filePath = "/tmp/fake2.mp4",
                            isVideo = true,
                            hasSound = false,
                            durationSec = 2
                        ),
                        CustomStickerRecord(
                            id = "stk_legacy_3",
                            label = "Sticker de video",
                            filePath = "/tmp/fake3.mp4",
                            isVideo = true,
                            hasSound = false,
                            durationSec = 2
                        )
                    ),
                    giphyRepository = GiphyRepository(apiKeyProvider = { "" }),
                    onEmojiSelected = {},
                    onRequestCreateSticker = { createClicked = true },
                    onBackspace = {},
                    onSwitchToKeyboard = {}
                )
            }
        }

        composeRule.onNodeWithText("Buscar emojis...").assertIsDisplayed()

        composeRule.onNodeWithTag("multimedia_tab_gifs").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Buscar GIFs...").assertIsDisplayed()
        // Never mentions Secrets panel in runtime UI; shows clean error + Retry button
        composeRule.onNodeWithText("Secrets", substring = true, ignoreCase = true).assertDoesNotExist()
        composeRule.onNodeWithTag("gif_panel_error").assertIsDisplayed()
        composeRule.onNodeWithTag("gif_panel_retry_button").assertIsDisplayed()

        composeRule.onNodeWithTag("multimedia_tab_stickers").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Buscar stickers...").assertIsDisplayed()
        composeRule.onNodeWithText("Video / Foto", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Sticker de video", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("sticker_create_button").assertIsDisplayed().performClick()
        assertTrue(createClicked)

        // Custom label is shown ONLY for stk_custom_1; blank and legacy default labels stay icon-only
        composeRule.onNodeWithTag("sticker_item_stk_custom_1").assertIsDisplayed()
        composeRule.onNodeWithTag("sticker_item_label_stk_custom_1", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("risa viral", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("sticker_item_stk_blank_2").assertIsDisplayed()
        composeRule.onNodeWithTag("sticker_item_label_stk_blank_2", useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithTag("sticker_item_stk_legacy_3").assertIsDisplayed()
        composeRule.onNodeWithTag("sticker_item_label_stk_legacy_3", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `giphyRepository returns clean Spanish error without Secrets text when key is blank and parses JSON cleanly`() {
        val repoWithoutKey = GiphyRepository(apiKeyProvider = { "" })
        val result = runBlocking { repoWithoutKey.fetchTrending() }
        assertTrue(result is GiphyLoadResult.Error)
        val errorMsg = (result as GiphyLoadResult.Error).message
        assertFalse(errorMsg.contains("Secrets", ignoreCase = true))

        val sampleJson = """
            {
              "data": [
                {
                  "id": "abc123",
                  "title": "Happy Dance",
                  "images": {
                    "fixed_width": {
                      "url": "https://media.giphy.com/media/abc123/200w.gif",
                      "webp": "https://media.giphy.com/media/abc123/200w.webp",
                      "width": "200",
                      "height": "150"
                    },
                    "fixed_width_small": {
                      "url": "https://media.giphy.com/media/abc123/100w.gif",
                      "webp": "https://media.giphy.com/media/abc123/100w.webp",
                      "width": "100",
                      "height": "75"
                    }
                  }
                }
              ]
            }
        """.trimIndent()

        val parsed = GiphyRepository.parseGiphyResponse(sampleJson)
        assertEquals(1, parsed.size)
        assertEquals("abc123", parsed[0].id)
        assertEquals("Happy Dance", parsed[0].title)
        assertEquals("https://media.giphy.com/media/abc123/100w.webp", parsed[0].previewUrl)
        assertEquals("https://media.giphy.com/media/abc123/200w.webp", parsed[0].fullUrl)
        assertTrue(parsed[0].aspectRatio > 1.3f)
    }

    @Test
    fun `stickerCreatorEngine displayLabelOrNull strips legacy defaults and keeps user custom labels`() {
        assertNull(StickerCreatorEngine.displayLabelOrNull(""))
        assertNull(StickerCreatorEngine.displayLabelOrNull("   "))
        assertNull(StickerCreatorEngine.displayLabelOrNull("Sticker de video"))
        assertNull(StickerCreatorEngine.displayLabelOrNull("Mi sticker"))
        assertNull(StickerCreatorEngine.displayLabelOrNull("Sticker"))
        assertEquals("fuego", StickerCreatorEngine.displayLabelOrNull("  fuego  "))
    }

    @Test
    fun `stickerCreatorDialog Guardar executes async save shows spinner and delivers saved sticker`() {
        val gate = CompletableDeferred<Result<CustomStickerRecord>>()
        var savedRecord: CustomStickerRecord? = null
        var sentFlag: Boolean? = null

        val expected = CustomStickerRecord(
            id = "stk_saved_1",
            label = "",
            filePath = "/tmp/saved.webp",
            isVideo = false,
            hasSound = false,
            durationSec = 0
        )

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                StickerCreatorDialog(
                    sourceUri = Uri.parse("content://vyb.test/sample.png"),
                    onDismiss = {},
                    onStickerCreated = { record, sendImmediately ->
                        savedRecord = record
                        sentFlag = sendImmediately
                    },
                    createStickerOverride = { _, _, _, _, _ ->
                        gate.await()
                    }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sticker de video", substring = true).assertDoesNotExist()
        composeRule.onNodeWithTag("sticker_creator_save_only_button").assertIsDisplayed().performClick()

        // While async save is running, spinner is shown and dialog does not freeze
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sticker_creator_saving_indicator").assertIsDisplayed()

        // Complete async save -> callback fires with sendImmediately = false
        gate.complete(Result.success(expected))
        composeRule.waitUntil(timeoutMillis = 5_000L) { savedRecord != null }

        assertEquals(expected, savedRecord)
        assertEquals(false, sentFlag)
    }

    @Test
    fun `strategist strategies receive distinct non-colliding colors in dark and light themes`() {
        val darkDesapego = resolveStrategistOptionAccent("desapego", 0, isDark = true)
        val darkInversion = resolveStrategistOptionAccent("inversion", 1, isDark = true)
        val darkLimite = resolveStrategistOptionAccent("limite", 2, isDark = true)

        assertNotEquals(darkDesapego, darkInversion)
        assertNotEquals(darkDesapego, darkLimite)
        assertNotEquals(darkInversion, darkLimite)

        val lightDesapego = resolveStrategistOptionAccent("desapego", 0, isDark = false)
        val lightInversion = resolveStrategistOptionAccent("inversion", 1, isDark = false)
        val lightLimite = resolveStrategistOptionAccent("limite", 2, isDark = false)

        assertNotEquals(lightDesapego, lightInversion)
        assertNotEquals(lightDesapego, lightLimite)
        assertNotEquals(lightInversion, lightLimite)
    }
}
