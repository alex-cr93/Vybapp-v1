package com.example

import com.example.core.LocationAutocompleteHelper
import com.example.core.NotificationHelper
import com.example.data.model.AiModelChoice
import com.example.data.model.ChatMessage
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PublicUser
import com.example.data.model.Story
import com.example.data.repository.FeedRepository
import com.example.ui.screens.formatPeerPresenceLabel
import com.example.ui.screens.isPeerOnlineVisible
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.FeedViewModel
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class VybUxAndIntegrationsUnitTest {

    @Test
    fun storyCaptionEditWindow_allowedWithin60MinAndBlockedAfter() {
        val nowMs = 1_700_000_000_000L
        val freshStory = Story(
            id = "s1",
            authorId = "u1",
            createdAt = Timestamp(Date(nowMs - 20L * 60L * 1000L))
        )
        val expiredStory = Story(
            id = "s2",
            authorId = "u1",
            createdAt = Timestamp(Date(nowMs - 61L * 60L * 1000L))
        )

        assertTrue(FeedViewModel.canEditStoryCaption(freshStory, nowMs))
        assertFalse(FeedViewModel.canEditStoryCaption(expiredStory, nowMs))
    }

    @Test
    fun peerPresenceLabel_respectsOnlineLastSeenAndGranularPrivacy() {
        val nowMs = System.currentTimeMillis()
        val onlinePeer = PublicUser(
            userId = "p1",
            displayName = "Ana",
            username = "ana",
            isOnline = true,
            lastSeenAt = Timestamp(Date(nowMs - 10_000L)),
            presenceVisible = true,
            onlineStatusVisibility = PrivacyVisibility.EVERYONE.key,
            lastSeenVisibility = PrivacyVisibility.EVERYONE.key
        )
        assertEquals("En línea", formatPeerPresenceLabel(onlinePeer, isSavedContact = false))
        assertTrue(isPeerOnlineVisible(onlinePeer, isSavedContact = false))

        val contactsOnlyOnline = onlinePeer.copy(
            onlineStatusVisibility = PrivacyVisibility.CONTACTS.key,
            lastSeenVisibility = PrivacyVisibility.CONTACTS.key
        )
        assertEquals("En línea", formatPeerPresenceLabel(contactsOnlyOnline, isSavedContact = true))
        assertNull(formatPeerPresenceLabel(contactsOnlyOnline, isSavedContact = false))
        assertTrue(isPeerOnlineVisible(contactsOnlyOnline, isSavedContact = true))
        assertFalse(isPeerOnlineVisible(contactsOnlyOnline, isSavedContact = false))

        val onlineHiddenLastSeenVisible = onlinePeer.copy(
            onlineStatusVisibility = PrivacyVisibility.NOBODY.key,
            lastSeenVisibility = PrivacyVisibility.EVERYONE.key
        )
        assertFalse(isPeerOnlineVisible(onlineHiddenLastSeenVisible, isSavedContact = true))
        val fallbackLastSeen = formatPeerPresenceLabel(onlineHiddenLastSeenVisible, isSavedContact = true)
        assertNotNull(fallbackLastSeen)
        assertTrue(fallbackLastSeen!!.startsWith("Última vez"))

        val offlinePeer = PublicUser(
            userId = "p2",
            displayName = "Luis",
            username = "luis",
            isOnline = false,
            lastSeenAt = Timestamp(Date(nowMs - 15 * 60_000L)),
            presenceVisible = true
        )
        val offlineLabel = formatPeerPresenceLabel(offlinePeer)
        assertNotNull(offlineLabel)
        assertTrue(offlineLabel!!.startsWith("Última vez"))

        val nobodyPeer = onlinePeer.copy(
            onlineStatusVisibility = PrivacyVisibility.NOBODY.key,
            lastSeenVisibility = PrivacyVisibility.NOBODY.key
        )
        assertNull(formatPeerPresenceLabel(nobodyPeer, isSavedContact = true))

        val legacyHiddenPeer = onlinePeer.copy(presenceVisible = false)
        assertNull(formatPeerPresenceLabel(legacyHiddenPeer, isSavedContact = true))
    }

    @Test
    fun postCustomReactions_addSwitchToggleOffAndRejectInvalidKeys() {
        val afterAdd = FeedRepository.computeUpdatedPostReactions(
            existing = emptyMap(),
            uid = "u1",
            reactionKey = "pura_vida"
        )
        assertEquals(mapOf("pura_vida" to listOf("u1")), afterAdd)

        val afterOtherUser = FeedRepository.computeUpdatedPostReactions(
            existing = afterAdd,
            uid = "u2",
            reactionKey = "pura_vida"
        )
        assertEquals(mapOf("pura_vida" to listOf("u1", "u2")), afterOtherUser)

        val afterSwitch = FeedRepository.computeUpdatedPostReactions(
            existing = afterOtherUser,
            uid = "u1",
            reactionKey = "que_rajado"
        )
        assertEquals(
            mapOf("pura_vida" to listOf("u2"), "que_rajado" to listOf("u1")),
            afterSwitch
        )

        val afterToggleOff = FeedRepository.computeUpdatedPostReactions(
            existing = afterSwitch,
            uid = "u1",
            reactionKey = "que_rajado"
        )
        assertEquals(mapOf("pura_vida" to listOf("u2")), afterToggleOff)

        val afterInvalid = FeedRepository.computeUpdatedPostReactions(
            existing = afterToggleOff,
            uid = "u1",
            reactionKey = "not_a_valid_key"
        )
        assertEquals(afterToggleOff, afterInvalid)
    }

    @Test
    fun filterVisibleStories_respectsAuthorGranularStoriesVisibility() {
        val ownStory = Story(id = "s_me", authorId = "me")
        val everyoneStory = Story(id = "s_all", authorId = "u_all")
        val contactsStory = Story(id = "s_contacts", authorId = "u_contacts")
        val nobodyStory = Story(id = "s_nobody", authorId = "u_nobody")

        val profiles = mapOf(
            "me" to PublicUser(userId = "me", storiesVisibility = PrivacyVisibility.NOBODY.key),
            "u_all" to PublicUser(userId = "u_all", storiesVisibility = PrivacyVisibility.EVERYONE.key),
            "u_contacts" to PublicUser(userId = "u_contacts", storiesVisibility = PrivacyVisibility.CONTACTS.key),
            "u_nobody" to PublicUser(userId = "u_nobody", storiesVisibility = PrivacyVisibility.NOBODY.key)
        )

        val visibleForSavedContact = FeedViewModel.filterVisibleStories(
            stories = listOf(ownStory, everyoneStory, contactsStory, nobodyStory),
            allowedAuthorIds = setOf("me", "u_all", "u_contacts", "u_nobody"),
            currentUserId = "me",
            authorProfiles = profiles
        )
        assertEquals(listOf("s_me", "s_all", "s_contacts"), visibleForSavedContact.map { it.id })
    }

    @Test
    fun locationAutocomplete_matchesAccentInsensitiveCostaRicaAndLatAm() {
        val crMatches = LocationAutocompleteHelper.searchLocal("escazu")
        assertTrue(crMatches.any { it.fullLabel.contains("Escazú") })

        val sjMatches = LocationAutocompleteHelper.searchLocal("san jose")
        assertTrue(sjMatches.any { it.fullLabel.contains("San José") })

        val latamMatches = LocationAutocompleteHelper.searchLocal("medellin")
        assertTrue(latamMatches.any { it.fullLabel.contains("Medellín") })

        assertTrue(LocationAutocompleteHelper.searchLocal("a").isEmpty())
    }

    @Test
    fun assistantViewModel_blocksGeminiCallsWithoutLinkedGoogleAccount() {
        val vm = AssistantViewModel(isGoogleLinkedProvider = { false })
        vm.generateToneVariants(AiModelChoice.LITE, "Hola, nos vemos hoy?")
        assertEquals(
            "Vincula tu cuenta de Google para activar las funciones de Gemini IA.",
            vm.uiState.value.errorMessage
        )
        assertFalse(vm.uiState.value.isToolLoading)

        vm.clearError()
        vm.summarizeMessages(
            AiModelChoice.LITE,
            listOf(ChatMessage(id = "m1", senderName = "Ana", text = "Hola a todos"))
        )
        assertEquals(
            "Vincula tu cuenta de Google para activar las funciones de Gemini IA.",
            vm.uiState.value.errorMessage
        )
    }

    @Test
    fun notificationCallChannel_usesUpgradedRingtoneChannelId() {
        assertEquals("vyb_calls_ring_v2_channel", NotificationHelper.CHANNEL_CALL)
    }
}
