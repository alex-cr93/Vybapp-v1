package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AiModelChoice
import com.example.data.model.ChatMessage
import com.example.data.model.PrivateLocationInfo
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.ThemeMode
import com.example.data.repository.UserRepository
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VybRoundedSquareAvatar
import com.example.ui.screens.BillSplitChatCard
import com.example.ui.screens.ProfileSettingsNavigator
import com.example.ui.screens.ProfileSettingsPage
import com.example.ui.theme.VYBTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class VybOverhaulAndBugfixTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `deduplicateContacts removes duplicate uids and normalized phone duplicates keeping richest record`() {
        val raw = listOf(
            SavedContact(
                id = "doc_old",
                contactUid = "uid_ana",
                displayName = "Ana",
                username = "ana_cr",
                sinpePhone = "8888-7777"
            ),
            SavedContact(
                id = "uid_ana",
                contactUid = "uid_ana",
                displayName = "Ana Sofía",
                username = "ana_cr",
                sinpePhone = "+506 8888-7777",
                avatarUrl = "https://example.com/ana.jpg"
            ),
            SavedContact(
                id = "doc_phone_dup",
                contactUid = "uid_ana_legacy",
                displayName = "Ana Duplicada",
                username = "ana_old",
                sinpePhone = "50688887777"
            ),
            SavedContact(
                id = "uid_luis",
                contactUid = "uid_luis",
                displayName = "Luis",
                username = "luis_cr",
                sinpePhone = "8765-4321"
            )
        )

        val deduped = UserRepository.deduplicateContacts(raw)
        assertEquals(2, deduped.size)
        val ana = deduped.first { it.contactUid == "uid_ana" }
        assertEquals("Ana Sofía", ana.displayName)
        assertEquals(1, deduped.count { it.contactUid == "uid_luis" })
    }

    @Test
    fun `BillSplitChatCard renders standalone bill split with zero banking or SINPE buttons`() {
        var settledToggled = false
        val splitMsg = ChatMessage(
            id = "m_split_1",
            chatId = "chat_1",
            senderId = "u_other",
            senderName = "Ana Sofía",
            messageType = "bill_split",
            billSplitTitle = "Cena en Escazú",
            billSplitTotal = 33000L,
            billSplitIncludeService = true,
            billSplitServiceAmount = 3000L,
            billSplitCount = 3L,
            billSplitPerPerson = 11000L,
            billSplitSettledUids = listOf("u_other")
        )
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                BillSplitChatCard(
                    message = splitMsg,
                    currentUserId = "u_me",
                    onToggleSettled = { settledToggled = true },
                    onOpenReceiptPreview = {}
                )
            }
        }

        composeRule.onNodeWithText("Cena en Escazú").assertIsDisplayed()
        composeRule.onAllNodesWithText("SINPE", substring = true, ignoreCase = true).assertCountEquals(0)
        composeRule.onAllNodesWithText("BAC", substring = true, ignoreCase = true).assertCountEquals(0)
        composeRule.onNodeWithTag("bill_split_toggle_settled_m_split_1").assertIsDisplayed().performClick()
        assertTrue(settledToggled)
    }

    @Test
    fun `VybRoundedSquareAvatar renders rounded square identity with dynamic status ring and initials`() {
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                VybRoundedSquareAvatar(
                    avatarUrl = null,
                    displayName = "Mateo Solís",
                    statusText = "En foco",
                    isVerified = true,
                    modifier = Modifier.testTag("test_rounded_square_avatar")
                )
            }
        }

        composeRule.onNodeWithTag("test_rounded_square_avatar").assertIsDisplayed()
        composeRule.onNodeWithText("MS").assertIsDisplayed()
    }

    @Test
    fun `Settings list renders VYB brand footer with version and Buscar actualizaciones button`() {
        val publicUser = PublicUser(
            userId = "u1",
            displayName = "Mateo",
            username = "mateo_cr"
        )
        val privateUser = PrivateUser(userId = "u1", phone = "88887777")

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                ProfileSettingsNavigator(
                    currentPage = ProfileSettingsPage.LIST,
                    onSelectPage = {},
                    onCloseSettings = {},
                    publicUser = publicUser,
                    privateUser = privateUser,
                    formattedPhone = "+506 8888-7777",
                    themeMode = ThemeMode.AMOLED,
                    onSelectThemeMode = {},
                    privateLocationEnabled = false,
                    privateLocation = PrivateLocationInfo(9.86, -83.92, "Cartago, Costa Rica", emptyList()),
                    onEnablePrivateLocation = {},
                    onDisablePrivateLocation = {},
                    aiModel = AiModelChoice.LITE,
                    onSelectAiModel = {},
                    onUpdatePrivacySettings = { _, _, _, _, _ -> },
                    onUpdateLiveLocationPrivacy = { _, _, _ -> },
                    blockedProfiles = emptyList(),
                    blockedPhones = emptyList(),
                    onUnblockUser = {},
                    onUnblockPhone = {},
                    onBlockByIdentifier = { _, cb -> cb(true, "") },
                    onOpenPasswordModal = {},
                    onSignOut = {},
                    isExpanded = false
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag("settings_brand_footer"))
        composeRule.onNodeWithTag("settings_brand_footer").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_current_version_label").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_check_updates_button").assertIsDisplayed()
        composeRule.onNodeWithText("VYB — Conecta · Comparte · Vibra").assertIsDisplayed()
        composeRule.onNodeWithText("Buscar actualizaciones").assertIsDisplayed()
        composeRule.onAllNodesWithTag("settings_update_available_banner").assertCountEquals(0)
    }

    @Test
    fun `EmptyStateView renders custom illustration variants without crashing`() {
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                EmptyStateView(
                    title = "Sin llamadas todavía",
                    subtitle = "Inicia una llamada desde tus chats.",
                    illustration = EmptyIllustrationKind.CALLS
                )
            }
        }

        composeRule.onNodeWithText("Sin llamadas todavía").assertIsDisplayed()
    }
}
