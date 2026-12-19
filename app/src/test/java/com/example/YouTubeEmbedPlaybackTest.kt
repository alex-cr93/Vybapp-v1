package com.example

import com.example.ui.components.buildYouTubeEmbedHtml
import com.example.ui.components.buildYouTubeEmbedOrigin
import com.example.ui.components.classifyYouTubeError
import com.example.ui.components.isAllowedYouTubeSubframeUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YouTubeEmbedPlaybackTest {

    @Test
    fun buildYouTubeEmbedOrigin_buildsHttpsAppIdentityOrigin() {
        assertEquals(
            "https://com.aistudio.vyb.krxmvp",
            buildYouTubeEmbedOrigin("com.aistudio.vyb.krxmvp")
        )
        assertEquals("https://vyb.app", buildYouTubeEmbedOrigin("   "))
    }

    @Test
    fun buildYouTubeEmbedHtml_includesStrictReferrerPolicyAndAppOrigin() {
        val origin = buildYouTubeEmbedOrigin("com.aistudio.vyb.krxmvp")
        val html = buildYouTubeEmbedHtml("dQw4w9WgXcQ", origin)

        assertTrue(html.contains("""<meta name="referrer" content="strict-origin-when-cross-origin" />"""))
        assertTrue(html.contains("""referrerpolicy="strict-origin-when-cross-origin""""))
        assertTrue(html.contains("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertTrue(html.contains("origin=https%3A%2F%2Fcom.aistudio.vyb.krxmvp"))
        assertTrue(html.contains("widget_referrer=https%3A%2F%2Fcom.aistudio.vyb.krxmvp"))
        assertTrue(html.contains("VybPlayerBridge.onPlayerError"))
    }

    @Test
    fun isAllowedYouTubeSubframeUrl_allowsGoogleAndYouTubeEmbedDomainsOnly() {
        assertTrue(isAllowedYouTubeSubframeUrl("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertTrue(isAllowedYouTubeSubframeUrl("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertTrue(isAllowedYouTubeSubframeUrl("https://consent.youtube.com/m?continue=1"))
        assertTrue(isAllowedYouTubeSubframeUrl("https://rr2---sn-abc.googlevideo.com/videoplayback"))
        assertTrue(isAllowedYouTubeSubframeUrl("about:blank"))

        assertFalse(isAllowedYouTubeSubframeUrl("https://evil.example.com/phish"))
        assertFalse(isAllowedYouTubeSubframeUrl("javascript:alert(1)"))
    }

    @Test
    fun classifyYouTubeError_detectsEmbedRestrictedAndConfigErrors() {
        val err150 = classifyYouTubeError(150)
        assertTrue(err150.isEmbedRestricted)

        val err101 = classifyYouTubeError(101)
        assertTrue(err101.isEmbedRestricted)

        val err153 = classifyYouTubeError(153)
        assertTrue(err153.isEmbedRestricted)

        val err100 = classifyYouTubeError(100)
        assertFalse(err100.isEmbedRestricted)
    }
}
