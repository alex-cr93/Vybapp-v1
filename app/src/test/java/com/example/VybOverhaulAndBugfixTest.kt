package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AiModelChoice
import com.example.data.model.PrivateLocationInfo
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.SinpeVisibility
import com.example.data.model.ThemeMode
import com.example.data.repository.UserRepository
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InlineSinpeQuickCard
import com.example.ui.components.SinpeBankAppHelper
import com.example.ui.components.SinpeCard
import com.example.ui.screens.ProfileSettingsNavigator
import com.example.ui.screens.ProfileSettingsPage
import com.example.ui.theme.VYBTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
                sinpePhone = "8888-7777",
                sinpeBank = ""
            ),
            SavedContact(
                id = "uid_ana",
                contactUid = "uid_ana",
                displayName = "Ana Sofía",
                username = "ana_cr",
                sinpePhone = "+506 8888-7777",
                sinpeBank = "BAC Credomatic",
                avatarUrl = "https://example.com/ana.jpg"
            ),
            SavedContact(
                id = "doc_phone_dup",
                contactUid = "uid_ana_legacy",
                displayName = "Ana Duplicada",
                username = "ana_old",
                sinpePhone = "50688887777",
                sinpeBank = ""
            ),
            SavedContact(
                id = "uid_luis",
                contactUid = "uid_luis",
                displayName = "Luis",
                username = "luis_cr",
                sinpePhone = "8765-4321",
                sinpeBank = "Banco Nacional"
            )
        )

        val deduped = UserRepository.deduplicateContacts(raw)
        assertEquals(2, deduped.size)
        val ana = deduped.first { it.contactUid == "uid_ana" }
        assertEquals("BAC Credomatic", ana.sinpeBank)
        assertEquals("Ana Sofía", ana.displayName)
        assertEquals(1, deduped.count { it.contactUid == "uid_luis" })
    }

    @Test
    fun `SinpeBankAppHelper parses SINPE messages and ignores regular text`() {
        val parsed = SinpeBankAppHelper.extractSinpeInfoFromText(
            "Maes me pasan el SINPE de ₡12,500 al +506 8888-7777 por el almuerzo"
        )
        assertNotNull(parsed)
        assertEquals("+506 8888-7777", parsed?.formattedPhone)
        assertEquals(12500L, parsed?.amountColones)

        val plain = SinpeBankAppHelper.extractSinpeInfoFromText(
            "Pura vida, nos vemos mañana a las 4 en Cartago"
        )
        assertNull(plain)
    }

    @Test
    fun `SinpeCard and InlineSinpeQuickCard display copy number and open bank app actions`() {
        val sinpeMsg = com.example.data.model.ChatMessage(
            id = "m_sinpe_1",
            chatId = "chat_1",
            senderId = "u_other",
            senderName = "Ana Sofía",
            messageType = "sinpe",
            sinpeAmount = 15000L,
            sinpePerPerson = 15000L,
            sinpeSplitCount = 1L,
            sinpeReason = "Cena en Escazú",
            sinpeRecipientUid = "u_other",
            sinpeRecipientName = "Ana Sofía",
            sinpeRecipientBank = "BAC Credomatic",
            sinpeRecipientPhone = "+506 8888-7777",
            sinpeStatus = "pending"
        )
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                androidx.compose.foundation.layout.Column {
                    SinpeCard(
                        message = sinpeMsg,
                        currentUserId = "u_me",
                        onAuthorizePayment = {}
                    )
                    val info = SinpeBankAppHelper.extractSinpeInfoFromText("Sinpe ₡5000 al 8765-4321")!!
                    InlineSinpeQuickCard(
                        parsed = info,
                        senderName = "Ana Sofía"
                    )
                }
            }
        }

        composeRule.onNodeWithTag("sinpe_copy_data_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sinpe_open_bank_button").assertIsDisplayed()
        composeRule.onNodeWithTag("sinpe_confirm_payment_button").assertIsDisplayed()
        composeRule.onNodeWithTag("inline_sinpe_quick_card").assertIsDisplayed()
    }

    @Test
    fun `Settings list renders VYB brand footer with slogan and version`() {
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
                    formattedSinpePhone = "+506 8888-7777",
                    effectiveSinpeVisibility = SinpeVisibility.CONTACTS_ONLY,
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
                    onUpdateSinpeVisibility = {},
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
        composeRule.onNodeWithText("VYB — Conecta · Comparte · Vibra").assertIsDisplayed()
        composeRule.onNodeWithText("Versión 1.0.0").assertIsDisplayed()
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
