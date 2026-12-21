package com.example

import com.example.ui.components.ProfileGradientPreset
import com.example.ui.components.YouTubeLinkParser
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybElectricDeep
import com.example.ui.theme.VybElectricPrimary
import com.example.ui.theme.resolveGlobalThemeAccents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeAndVybVibeUnitTest {

    @Test
    fun parsesYouTubeMusicAndStandardUrlsCleanly() {
        val ytMusic = YouTubeLinkParser.extractFirst(
            "Escucha esta rola https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=abc123"
        )
        assertNotNull(ytMusic)
        assertEquals("dQw4w9WgXcQ", ytMusic!!.videoId)
        assertTrue(ytMusic.isYouTubeMusic)
        assertEquals("YouTube Music", ytMusic.sourceLabel)
        assertEquals("Escucha esta rola", ytMusic.accompanyingText)

        val shortUrl = YouTubeLinkParser.extractFirst("https://youtu.be/9bZkp7q19f0?t=12")
        assertNotNull(shortUrl)
        assertEquals("9bZkp7q19f0", shortUrl!!.videoId)
        assertFalse(shortUrl.isYouTubeMusic)
        assertEquals("YouTube", shortUrl.sourceLabel)
        assertEquals("", shortUrl.accompanyingText)

        val shortsUrl = YouTubeLinkParser.extractFirst("Mira https://www.youtube.com/shorts/abcdefghijk")
        assertNotNull(shortsUrl)
        assertEquals("abcdefghijk", shortsUrl!!.videoId)
        assertEquals("Mira", shortsUrl.accompanyingText)

        assertNull(YouTubeLinkParser.extractFirst("Hola, nos vemos a las 8"))
        assertNull(YouTubeLinkParser.extractFirst("https://example.com/watch?v=dQw4w9WgXcQ"))
    }

    @Test
    fun vybVibeIsDefaultPaletteAndNeonIndigoIsPreserved() {
        val defaultDark = resolveGlobalThemeAccents(presetKey = null, isDark = true)
        assertEquals("default", defaultDark.presetKey)
        assertEquals(VybElectricPrimary, defaultDark.primary)
        assertEquals(listOf(VybElectricPrimary, VybElectricPrimary), defaultDark.accentColors)
        assertEquals(listOf(VybElectricDeep, VybElectricDeep), defaultDark.senderBubbleColors)

        val explicitVibeLight = resolveGlobalThemeAccents(presetKey = "vyb_vibe", isDark = false)
        assertEquals("default", explicitVibeLight.presetKey)
        assertEquals(VybElectricDeep, explicitVibeLight.primary)
        assertEquals(listOf(VybElectricDeep, VybElectricDeep), explicitVibeLight.accentColors)
        assertEquals(listOf(VybElectricDeep, VybElectricDeep), explicitVibeLight.senderBubbleColors)

        val neonIndigo = resolveGlobalThemeAccents(presetKey = "neon_indigo", isDark = true)
        assertEquals("neon_indigo", neonIndigo.presetKey)
        assertEquals(VybElectricBlue, neonIndigo.primary)

        assertEquals(ProfileGradientPreset.DEFAULT, ProfileGradientPreset.fromKey("vyb_vibe"))
        assertEquals("Azul Eléctrico", ProfileGradientPreset.DEFAULT.label)
        assertEquals(ProfileGradientPreset.NEON_INDIGO, ProfileGradientPreset.fromKey("neon_indigo"))
    }
}
