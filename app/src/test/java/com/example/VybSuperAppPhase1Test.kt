package com.example

import com.example.core.ChatFolderRecord
import com.example.data.model.AiTargetLanguage
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.DisappearingDurationOption
import com.example.data.model.Post
import com.example.data.model.Story
import com.example.data.model.VybNote
import com.example.data.repository.AiRepository
import com.example.ui.screens.computeTrendingHashtags
import com.google.firebase.Timestamp
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class VybSuperAppPhase1Test : BaseRobolectricTest() {

    @Test
    fun chatGroupAdminAndAnnouncementModeRules() {
        val groupChat = Chat(
            id = "grp_1",
            chatType = "group",
            createdBy = "owner_uid",
            adminUids = listOf("mod_uid"),
            onlyAdminsCanSend = true,
            pinnedMessageId = "msg_42",
            pinnedMessagePreview = "Reunión hoy a las 7pm"
        )
        assertTrue(groupChat.isGroupAdmin("owner_uid"))
        assertTrue(groupChat.isGroupAdmin("mod_uid"))
        assertFalse(groupChat.isGroupAdmin("regular_uid"))

        assertTrue(groupChat.canUserSendMessages("owner_uid"))
        assertTrue(groupChat.canUserSendMessages("mod_uid"))
        assertFalse(groupChat.canUserSendMessages("regular_uid"))
        assertTrue(groupChat.hasPinnedMessage())

        val openGroup = groupChat.copy(onlyAdminsCanSend = false)
        assertTrue(openGroup.canUserSendMessages("regular_uid"))
    }

    @Test
    fun chatMessageStructuredReplyAndDisappearingExpiry() {
        val now = 1_750_000_000_000L
        val activeMsg = ChatMessage(
            id = "m1",
            text = "Listo, nos vemos ahí",
            replyToMessageId = "m0",
            replyToSenderName = "Sofía",
            replyToPreview = "¿Confirmamos para las 8?",
            expiresAt = Timestamp(Date(now + 60_000L))
        )
        assertTrue(activeMsg.hasStructuredReply())
        assertFalse(activeMsg.isDisappearingExpired(now))

        val expiredMsg = activeMsg.copy(expiresAt = Timestamp(Date(now - 1_000L)))
        assertTrue(expiredMsg.isDisappearingExpired(now))

        val plainMsg = ChatMessage(id = "m2", text = "Hola")
        assertFalse(plainMsg.hasStructuredReply())
        assertFalse(plainMsg.isDisappearingExpired(now))
    }

    @Test
    fun disappearingDurationOptionResolvesValidAndFallbackDurations() {
        assertEquals(DisappearingDurationOption.OFF, DisappearingDurationOption.fromSeconds(0L))
        assertEquals(DisappearingDurationOption.HOURS_24, DisappearingDurationOption.fromSeconds(86_400L))
        assertEquals(DisappearingDurationOption.DAYS_7, DisappearingDurationOption.fromSeconds(604_800L))
        assertEquals(DisappearingDurationOption.DAYS_90, DisappearingDurationOption.fromSeconds(7_776_000L))
        assertEquals(DisappearingDurationOption.OFF, DisappearingDurationOption.fromSeconds(999L))
    }

    @Test
    fun vybNoteActiveRespectsTextAndExpiry() {
        val now = 1_750_000_000_000L
        val valid = VybNote(
            id = "u1",
            userId = "u1",
            text = "Café en Escalante",
            expiresAt = Timestamp(Date(now + 3_600_000L))
        )
        assertTrue(valid.isActive(now))
        assertFalse(valid.copy(text = "   ").isActive(now))
        assertFalse(valid.copy(expiresAt = Timestamp(Date(now - 500L))).isActive(now))
    }

    @Test
    fun storyInteractivePollDetection() {
        val storyWithPoll = Story(
            id = "s1",
            pollQuestion = "¿Playa o montaña?",
            pollOptions = listOf("Playa", "Montaña")
        )
        assertTrue(storyWithPoll.hasInteractivePoll())
        assertFalse(storyWithPoll.copy(pollOptions = listOf("Solo una")).hasInteractivePoll())
        assertFalse(Story(id = "s2").hasInteractivePoll())
    }

    @Test
    fun aiRepositoryParsesTranslationVoiceAndCopilotJson() {
        val translationJson = JSONObject(
            """{"idiomaDetectado":"Inglés","traduccion":"¡Nos vemos mañana en el café!"}"""
        )
        val tr = AiRepository.parseTranslationJson(
            json = translationJson,
            originalText = "See you tomorrow at the cafe!",
            targetLanguage = AiTargetLanguage.SPANISH
        )
        assertEquals("Inglés", tr.detectedLanguage)
        assertEquals("¡Nos vemos mañana en el café!", tr.translatedText)
        assertEquals(AiTargetLanguage.SPANISH, tr.targetLanguage)

        val voiceJson = JSONObject(
            """{"transcripcion":"Mae, te paso el SINPE de 12500 colones en un toque.","resumen":"Enviará SINPE de ₡12,500 pronto","idioma":"Español"}"""
        )
        val vt = AiRepository.parseVoiceTranscriptionJson(voiceJson)
        assertTrue(vt.transcript.contains("12500"))
        assertEquals("Enviará SINPE de ₡12,500 pronto", vt.summaryLine)
        assertEquals("Español", vt.detectedLanguage)

        val copilotJson = JSONObject(
            """
            {
              "respuestasRapidas": ["¡De una, pura vida!", "Perfecto, ahí nos vemos", "Te confirmo en 10 min"],
              "acciones": [
                {"tipo": "sinpe", "titulo": "Cena grupal", "detalle": "Dividir cuenta", "montoColones": 15000, "cuando": ""},
                {"tipo": "event", "titulo": "Café en Escalante", "detalle": "Reunión", "montoColones": 0, "cuando": "Mañana 4pm"},
                {"tipo": "unknown_kind", "titulo": "Enviar PDF", "detalle": "Mandar cotización", "montoColones": 0, "cuando": ""}
              ]
            }
            """.trimIndent()
        )
        val copilot = AiRepository.parseChatCopilotJson(copilotJson)
        assertEquals(3, copilot.smartReplies.size)
        assertEquals(3, copilot.actions.size)
        assertEquals("sinpe", copilot.actions[0].kind)
        assertEquals(15000L, copilot.actions[0].amountColones)
        assertEquals("event", copilot.actions[1].kind)
        assertEquals("Mañana 4pm", copilot.actions[1].whenLabel)
        assertEquals("task", copilot.actions[2].kind)
        assertNull(copilot.actions[2].amountColones)
    }

    @Test
    fun computeTrendingHashtagsRanksDescendingAndNormalizes() {
        val posts = listOf(
            Post(id = "p1", hashtags = listOf("#PuraVida", "vyb", "cafe")),
            Post(id = "p2", hashtags = listOf("puravida", "#VYB")),
            Post(id = "p3", hashtags = listOf("puravida"))
        )
        val trending = computeTrendingHashtags(posts)
        assertEquals("puravida" to 3, trending[0])
        assertEquals("vyb" to 2, trending[1])
        assertEquals("cafe" to 1, trending[2])
    }

    @Test
    fun chatFolderRecordDefaultsAndMembership() {
        val folder = ChatFolderRecord(
            id = "f1",
            name = "VIP",
            emoji = "⭐",
            chatIds = setOf("c1", "c2")
        )
        assertEquals("⭐", folder.emoji)
        assertTrue("c1" in folder.chatIds)
    }
}
