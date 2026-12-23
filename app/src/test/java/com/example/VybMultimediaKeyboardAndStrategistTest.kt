package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.core.CustomStickerRecord
import com.example.core.GiphyRepository
import com.example.data.model.ThemeMode
import com.example.ui.components.ChatUnicodeEmojiPanel
import com.example.ui.components.VybIntegratedKeyboard
import com.example.ui.components.VybMultimediaTab
import com.example.ui.screens.resolveStrategistOptionAccent
import com.example.ui.theme.VYBTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun `multimedia panel updates dynamic Spanish search placeholders across Emojis GIFs and Stickers tabs`() {
        var activeTab by mutableStateOf(VybMultimediaTab.EMOJIS)
        var createClicked = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                ChatUnicodeEmojiPanel(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    customStickers = listOf(
                        CustomStickerRecord(
                            id = "stk_test_1",
                            label = "risa viral",
                            filePath = "/tmp/fake.mp4",
                            isVideo = true,
                            hasSound = true,
                            durationSec = 3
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

        composeRule.onNodeWithTag("multimedia_tab_stickers").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Buscar stickers...").assertIsDisplayed()
        composeRule.onNodeWithTag("sticker_create_button").assertIsDisplayed().performClick()
        assertTrue(createClicked)
        composeRule.onNodeWithTag("sticker_item_stk_test_1").assertIsDisplayed()
    }

    @Test
    fun `giphyRepository parses trending and search JSON payloads cleanly`() {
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
    fun `vybIntegratedKeyboard renders number row quick tabs shift symbols enter and bottom controls`() {
        var typed by mutableStateOf("")
        var openedTab: VybMultimediaTab? = null
        var sentCount = 0
        var switchedToSystem = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                VybIntegratedKeyboard(
                    hasDraftText = typed.isNotBlank(),
                    onInsertText = { typed += it },
                    onBackspace = { if (typed.isNotEmpty()) typed = typed.dropLast(1) },
                    onEnterOrSend = { sentCount++ },
                    onOpenMultimediaTab = { openedTab = it },
                    onSwitchToSystemKeyboard = { switchedToSystem = true },
                    onHideKeyboard = {}
                )
            }
        }

        // Number row 1-0 present
        composeRule.onNodeWithTag("vyb_kb_number_row").assertIsDisplayed()
        composeRule.onNodeWithTag("vyb_kb_key_1").performClick()
        composeRule.onNodeWithTag("vyb_kb_key_0").performClick()
        assertEquals("10", typed)

        // Initial Shift is active for sentence-start uppercase -> typing H then lowercases next letter
        composeRule.onNodeWithTag("vyb_kb_key_H").performClick()
        composeRule.onNodeWithTag("vyb_kb_key_o").performClick()
        assertEquals("10Ho", typed)

        // Symbols toggle (?123 -> ABC)
        composeRule.onNodeWithTag("vyb_kb_symbols").performClick()
        composeRule.onNodeWithText("ABC").assertIsDisplayed()
        composeRule.onNodeWithTag("vyb_kb_symbols").performClick()
        composeRule.onNodeWithText("?123").assertIsDisplayed()

        // Adaptive Enter sends when draft is non-empty
        composeRule.onNodeWithTag("vyb_kb_enter").performClick()
        assertEquals(1, sentCount)

        // Quick-access tabs (Emojis / GIFs / Stickers)
        composeRule.onNodeWithTag("vyb_kb_tab_gifs").performClick()
        assertEquals(VybMultimediaTab.GIFS, openedTab)
        composeRule.onNodeWithTag("vyb_kb_tab_stickers").performClick()
        assertEquals(VybMultimediaTab.STICKERS, openedTab)

        // Bottom bar preserves keyboard icon (left) and backspace (right)
        composeRule.onNodeWithTag("vyb_kb_bottom_keyboard_button").performClick()
        assertTrue(switchedToSystem)
        composeRule.onNodeWithTag("vyb_kb_bottom_backspace_button").performClick()
        assertEquals("10H", typed)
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
