package com.example

import com.example.core.MediaUtils
import com.example.data.model.PublicUser
import com.example.ui.components.ProfileBackgroundPreset
import com.example.ui.components.ProfileGradientPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VybProfileCustomizationTest {

    @Test
    fun backgroundPresets_resolveKnownAndFallbackSafely() {
        assertEquals(ProfileBackgroundPreset.DEFAULT, ProfileBackgroundPreset.fromKey(null))
        assertEquals(ProfileBackgroundPreset.DEFAULT, ProfileBackgroundPreset.fromKey(""))
        assertEquals(ProfileBackgroundPreset.DEFAULT, ProfileBackgroundPreset.fromKey("unknown_style"))
        assertEquals(ProfileBackgroundPreset.AURORA_MIST, ProfileBackgroundPreset.fromKey("aurora_mist"))
        assertEquals(ProfileBackgroundPreset.PACIFIC_DUSK, ProfileBackgroundPreset.fromKey("PACIFIC_DUSK"))
        assertEquals(ProfileBackgroundPreset.CUSTOM, ProfileBackgroundPreset.fromKey("custom"))

        // Curated gallery presets should exclude CUSTOM (which is triggered via Photo Picker)
        assertFalse(ProfileBackgroundPreset.CUSTOM in ProfileBackgroundPreset.selectablePresets)
        assertTrue(ProfileBackgroundPreset.selectablePresets.size >= 6)
        ProfileBackgroundPreset.entries.forEach { preset ->
            assertTrue("Dark palette must have >= 2 stops for ${preset.key}", preset.darkColors.size >= 2)
            assertTrue("Light palette must have >= 2 stops for ${preset.key}", preset.lightColors.size >= 2)
        }
    }

    @Test
    fun gradientPresets_resolveAndExposeContrastStyledFlag() {
        assertEquals(ProfileGradientPreset.DEFAULT, ProfileGradientPreset.fromKey(null))
        assertEquals(ProfileGradientPreset.DEFAULT, ProfileGradientPreset.fromKey("invalid"))
        assertFalse(ProfileGradientPreset.DEFAULT.isGradientStyled)

        assertEquals(ProfileGradientPreset.SUNSET_CORAL, ProfileGradientPreset.fromKey("sunset_coral"))
        assertTrue(ProfileGradientPreset.SUNSET_CORAL.isGradientStyled)
        assertEquals(ProfileGradientPreset.BERRY_VIOLET, ProfileGradientPreset.fromKey("BERRY_VIOLET"))
        assertTrue(ProfileGradientPreset.BERRY_VIOLET.isGradientStyled)

        val nonDefaultPresets = ProfileGradientPreset.entries.filter { it != ProfileGradientPreset.DEFAULT }
        assertTrue(nonDefaultPresets.size >= 5)
        nonDefaultPresets.forEach { palette ->
            assertTrue(palette.isGradientStyled)
            assertTrue(palette.darkCardColors.size >= 2)
            assertTrue(palette.lightCardColors.size >= 2)
        }
    }

    @Test
    fun coverVideoDurationClamp_enforcesTenSecondLimit() {
        assertEquals(10_000L, MediaUtils.clampCoverVideoDurationMs(45_000L))
        assertEquals(10_000L, MediaUtils.clampCoverVideoDurationMs(10_001L))
        assertEquals(10_000L, MediaUtils.clampCoverVideoDurationMs(10_000L))
        assertEquals(6_500L, MediaUtils.clampCoverVideoDurationMs(6_500L))
        assertEquals(1_000L, MediaUtils.clampCoverVideoDurationMs(400L))
        assertEquals(10_000L, MediaUtils.clampCoverVideoDurationMs(0L))
        assertEquals(10_000L, MediaUtils.clampCoverVideoDurationMs(-2_000L))
    }

    @Test
    fun publicUser_customizationFieldsDefaultNullAndPreserveValues() {
        val defaultUser = PublicUser(userId = "u1", displayName = "Test", username = "test_user")
        assertNull(defaultUser.coverVideoMediaId)
        assertNull(defaultUser.profileBackgroundPreset)
        assertNull(defaultUser.profileBackgroundUrl)
        assertNull(defaultUser.profileGradientPreset)

        val styledUser = defaultUser.copy(
            coverVideoMediaId = "cov_1234567890",
            profileBackgroundPreset = "aurora_mist",
            profileBackgroundUrl = "data:image/jpeg;base64,/9j/4AAQ",
            profileGradientPreset = "sunset_coral"
        )
        assertEquals("cov_1234567890", styledUser.coverVideoMediaId)
        assertEquals("aurora_mist", styledUser.profileBackgroundPreset)
        assertEquals("data:image/jpeg;base64,/9j/4AAQ", styledUser.profileBackgroundUrl)
        assertEquals("sunset_coral", styledUser.profileGradientPreset)
    }
}
