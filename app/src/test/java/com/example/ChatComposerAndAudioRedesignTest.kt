package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode
import com.example.ui.components.ChatUnicodeEmojiPanel
import com.example.ui.components.EmojiSearchCatalog
import com.example.ui.components.SendLongPressQuickMenu
import com.example.ui.components.deleteLastGraphemeCluster
import com.example.ui.screens.AudioMessageContent
import com.example.ui.theme.VYBTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ChatComposerAndAudioRedesignTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `deleteLastGraphemeCluster removes simple and compound Unicode emojis safely`() {
        assertEquals("Hola ", deleteLastGraphemeCluster("Hola 😀"))
        assertEquals("Hola", deleteLastGraphemeCluster("Hola🇨🇷"))
        assertEquals("🇺🇸", deleteLastGraphemeCluster("🇺🇸🇨🇷"))
        assertEquals("Test ", deleteLastGraphemeCluster("Test 👨‍👩‍👧‍👦"))
        assertEquals("Ok ", deleteLastGraphemeCluster("Ok 👍🏽"))
        assertEquals("Amor ", deleteLastGraphemeCluster("Amor ❤️"))
        assertEquals("Num ", deleteLastGraphemeCluster("Num 1️⃣"))
        assertEquals("ab", deleteLastGraphemeCluster("abc"))
        assertEquals("", deleteLastGraphemeCluster(""))
    }

    @Test
    fun `sendLongPressQuickMenu exposes Bomb Message presets and custom trigger`() {
        var sentBombSec: Int? = null
        var openedCustom = false
        var selectedLocked = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                SendLongPressQuickMenu(
                    visible = true,
                    selectedBombSec = null,
                    onDismiss = {},
                    onSelectBombDurationAndSend = { sentBombSec = it },
                    onOpenCustomBombDialog = { openedCustom = true },
                    onSelectLockedMessage = { selectedLocked = true }
                )
            }
        }

        composeRule.onNodeWithTag("send_long_press_menu").assertIsDisplayed()
        composeRule.onNodeWithTag("send_menu_bomb_5s").assertIsDisplayed()
        composeRule.onNodeWithTag("send_menu_bomb_15s").assertIsDisplayed().performClick()
        assertEquals(15, sentBombSec)

        composeRule.onNodeWithTag("send_menu_bomb_30s").assertIsDisplayed()
        composeRule.onNodeWithTag("send_menu_bomb_60s").assertIsDisplayed()
        composeRule.onNodeWithTag("send_menu_bomb_custom").assertIsDisplayed().performClick()
        assertTrue(openedCustom)

        composeRule.onNodeWithTag("send_menu_locked_message").assertIsDisplayed().performClick()
        assertTrue(selectedLocked)
    }

    @Test
    fun `emojiSearchCatalog matches Spanish English accented and multi-word queries`() {
        assertTrue("🔥" in EmojiSearchCatalog.search("fuego"))
        assertTrue("🔥" in EmojiSearchCatalog.search("fire"))
        assertTrue("❤️" in EmojiSearchCatalog.search("corazón"))
        assertTrue("❤️" in EmojiSearchCatalog.search("corazon"))
        assertTrue("💙" in EmojiSearchCatalog.search("corazon azul"))
        assertTrue("🇨🇷" in EmojiSearchCatalog.search("costa rica"))
        assertTrue("😂" in EmojiSearchCatalog.search("risa"))
        assertTrue("☕" in EmojiSearchCatalog.search("café"))
        assertTrue("🍕" in EmojiSearchCatalog.search("pizza"))
        assertTrue(EmojiSearchCatalog.search("").isEmpty())
        assertTrue(EmojiSearchCatalog.search("zzzzzznotanemoji").isEmpty())
    }

    @Test
    fun `chatUnicodeEmojiPanel removes Unicode text and supports instant bilingual search with bottom controls`() {
        var switchedToKeyboard = false
        var backspaced = false
        var pickedEmoji: String? = null

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.LIGHT) {
                ChatUnicodeEmojiPanel(
                    onEmojiSelected = { pickedEmoji = it },
                    onBackspace = { backspaced = true },
                    onSwitchToKeyboard = { switchedToKeyboard = true }
                )
            }
        }

        composeRule.onNodeWithTag("chat_unicode_emoji_panel").assertIsDisplayed()
        composeRule.onNodeWithText("Emojis Unicode").assertDoesNotExist()

        val searchBounds = composeRule.onNodeWithTag("emoji_panel_search_input")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val bottomBarBounds = composeRule.onNodeWithTag("emoji_panel_bottom_bar")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Search bar should sit above the bottom utility bar",
            searchBounds.bottom < bottomBarBounds.top
        )

        // Type Spanish query -> filtered grid appears and tapping inserts emoji
        composeRule.onNodeWithTag("emoji_panel_search_input").performTextInput("fuego")
        composeRule.onNodeWithTag("emoji_search_results_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("emoji_search_item_🔥")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertEquals("🔥", pickedEmoji)

        // Clear search button has accessible 48dp target and restores full picker
        composeRule.onNodeWithTag("emoji_search_clear_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        composeRule.onNodeWithTag("chat_emoji_picker_view").assertIsDisplayed()
        assertFalse(EmojiSearchCatalog.search("heart").isEmpty())

        composeRule.onNodeWithTag("emoji_panel_keyboard_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(switchedToKeyboard)

        composeRule.onNodeWithTag("emoji_panel_backspace_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(backspaced)
    }

    @Test
    fun `compact audioMessageContent renders waveform play speed and sender avatar with mic badge for sent audio`() {
        var playToggled = false
        var speedCycled = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                AudioMessageContent(
                    seedKey = "audio_compact_1",
                    isMine = true,
                    isPlaying = true,
                    isLoading = false,
                    progress = 0.45f,
                    durationLabel = "0:06 / 0:14",
                    senderAvatarUrl = null,
                    senderName = "Carlos",
                    playbackSpeed = 1.5f,
                    onCycleSpeed = { speedCycled = true },
                    onTogglePlay = { playToggled = true },
                    onSeek = {}
                )
            }
        }

        composeRule.onNodeWithTag("voice_play_button_audio_compact_1")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(playToggled)

        val waveformBounds = composeRule.onNodeWithTag("voice_waveform_audio_compact_1")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("voice_speed_button_audio_compact_1")
            .assertIsDisplayed()
            .performClick()
        assertTrue(speedCycled)

        val avatarBounds = composeRule.onNodeWithTag("voice_sender_avatar_audio_compact_1")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("voice_sender_mic_badge_audio_compact_1")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("voice_sender_playing_wave_audio_compact_1")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("voice_sender_mic_icon_audio_compact_1")
            .assertDoesNotExist()
        assertTrue(
            "Sender avatar should appear to the right of the waveform",
            avatarBounds.left >= waveformBounds.right
        )
    }

    @Test
    fun `received audioMessageContent transitions cleanly between mic icon and green playing wave`() {
        var playing by mutableStateOf(false)

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.LIGHT) {
                AudioMessageContent(
                    seedKey = "audio_received_1",
                    isMine = false,
                    isPlaying = playing,
                    isLoading = false,
                    progress = if (playing) 0.35f else 0f,
                    durationLabel = "0:12",
                    senderAvatarUrl = null,
                    senderName = "Sofía",
                    playbackSpeed = 1.0f,
                    onCycleSpeed = {},
                    onTogglePlay = { playing = !playing },
                    onSeek = {}
                )
            }
        }

        val waveformBounds = composeRule.onNodeWithTag("voice_waveform_audio_received_1")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        val avatarBounds = composeRule.onNodeWithTag("voice_sender_avatar_audio_received_1")
            .assertIsDisplayed()
            .fetchSemanticsNode().boundsInRoot
        composeRule.onNodeWithTag("voice_sender_mic_badge_audio_received_1")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("voice_sender_mic_icon_audio_received_1")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("voice_sender_playing_wave_audio_received_1")
            .assertDoesNotExist()
        assertTrue(
            "Received audio sender avatar should appear to the right of the waveform",
            avatarBounds.left >= waveformBounds.right
        )

        // Start playback -> animated green wave replaces static mic icon
        composeRule.onNodeWithTag("voice_play_button_audio_received_1").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_sender_playing_wave_audio_received_1")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("voice_sender_mic_icon_audio_received_1")
            .assertDoesNotExist()

        // Pause / finish playback -> static mic icon returns automatically
        composeRule.onNodeWithTag("voice_play_button_audio_received_1").performClick()
        composeRule.mainClock.advanceTimeBy(300L)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("voice_sender_mic_icon_audio_received_1")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("voice_sender_playing_wave_audio_received_1")
            .assertDoesNotExist()
    }
}
