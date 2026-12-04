package com.example

import com.example.core.NotificationHelper
import com.example.core.describeAppCheckMode
import com.example.data.model.PublicUser
import com.example.ui.components.VYB_EMOJI_CATEGORIES
import com.example.ui.screens.applyMentionSelection
import com.example.ui.screens.extractActiveMentionToken
import com.example.ui.screens.extractInlineHashtagsCsv
import com.example.ui.screens.parseQuotedReplyText
import com.example.ui.theme.DarkChatCanvas
import com.example.ui.theme.LightChatCanvas
import com.example.ui.theme.LightSurface
import com.example.ui.theme.AmoledSurface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VybRedesignAndFixesTest {

    @Test
    fun quotedReplyParser_separatesQuotedContextFromPrimaryReplyText() {
        val raw = "↩ Carlos: Nos vemos a las 7pm en Escazú\n¡De fijo! Ya salgo para allá"
        val parsed = parseQuotedReplyText(raw)
        assertNotNull("Expected quoted reply to be parsed", parsed)
        assertEquals("Carlos", parsed?.senderName)
        assertEquals("Nos vemos a las 7pm en Escazú", parsed?.quotedSnippet)
        assertEquals("¡De fijo! Ya salgo para allá", parsed?.bodyText)
    }

    @Test
    fun quotedReplyParser_returnsNullForRegularMessages() {
        assertNull(parseQuotedReplyText("Hola pura vida, todo bien?"))
        assertNull(parseQuotedReplyText("↩ Sin salto de linea"))
    }

    @Test
    fun mentionAndHashtagHelpers_extractTokensAndInsertCleanly() {
        assertEquals("and", extractActiveMentionToken("Vamos al cine con @and"))
        assertEquals("", extractActiveMentionToken("Hola @"))
        assertNull(extractActiveMentionToken("Correo test@correo.com"))
        assertNull(extractActiveMentionToken("Sin menciones"))

        val replaced = applyMentionSelection("Vamos con @and", "andres_cr")
        assertEquals("Vamos con @andres_cr ", replaced)

        val csv = extractInlineHashtagsCsv("Atardecer en #Jacó #PuraVida #jacó #CR2026!")
        assertEquals("jacó,puravida,cr2026", csv)
    }

    @Test
    fun emojiCatalog_containsFullStandardCategoriesAndBroadCoverage() {
        assertTrue(
            "Expected at least 10 complete Unicode emoji categories",
            VYB_EMOJI_CATEGORIES.size >= 10
        )
        val totalEmojis = VYB_EMOJI_CATEGORIES.sumOf { it.emojis.size }
        assertTrue(
            "Expected rich Unicode emoji catalog (>= 400 emojis), got $totalEmojis",
            totalEmojis >= 400
        )
        assertTrue(VYB_EMOJI_CATEGORIES.any { it.label == "Banderas" && it.emojis.contains("🇨🇷") })
    }

    @Test
    fun profileModelAndThemeTokens_supportCoverPhotoAndDistinctLightDarkPalettes() {
        val user = PublicUser(
            userId = "u1",
            displayName = "Sofía",
            username = "sofia_cr",
            coverPhotoUrl = "data:image/jpeg;base64,/9j/4AAQSkZJRg=="
        )
        assertNotNull(user.coverPhotoUrl)
        assertNotEquals(LightChatCanvas, DarkChatCanvas)
        assertNotEquals(LightSurface, AmoledSurface)
    }

    @Test
    fun notificationsAndAppCheckHelpers_handleBadgeSyncAndDiagnostics() {
        val context = RuntimeEnvironment.getApplication()
        NotificationHelper.ensureChannels(context)
        NotificationHelper.showNotification(
            context = context,
            title = "Nuevo mensaje",
            body = "Pura vida, ya llegué",
            channelType = "chat",
            notificationId = 4242,
            targetChatId = "dm_1_2",
            unreadCount = 3
        )
        NotificationHelper.updateLauncherBadgeCount(context, 3)
        NotificationHelper.updateLauncherBadgeCount(context, 0)

        val mode = describeAppCheckMode(context)
        assertTrue(mode.isNotBlank())
    }
}
