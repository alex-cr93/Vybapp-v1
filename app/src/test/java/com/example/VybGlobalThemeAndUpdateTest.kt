package com.example

import com.example.core.AppUpdateManager
import com.example.ui.components.ChatWallpaperPreset
import com.example.ui.components.ProfileGradientPreset
import com.example.ui.components.statusRingColorFor
import com.example.ui.components.statusTextColorFor
import com.example.ui.theme.resolveGlobalThemeAccents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VybGlobalThemeAndUpdateTest {

    @Test
    fun globalThemeAccents_resolveDistinctPalettesForAllPresetsInLightAndDark() {
        val lightPrimaries = mutableSetOf<Long>()
        val darkPrimaries = mutableSetOf<Long>()

        ProfileGradientPreset.entries.forEach { preset ->
            val light = resolveGlobalThemeAccents(preset.key, isDark = false)
            val dark = resolveGlobalThemeAccents(preset.key, isDark = true)
            assertTrue("Preset ${preset.key} light accentColors should have >= 2 stops", light.accentColors.size >= 2)
            assertTrue("Preset ${preset.key} dark accentColors should have >= 2 stops", dark.accentColors.size >= 2)
            assertTrue("Preset ${preset.key} senderBubbleColors should have >= 2 stops", light.senderBubbleColors.size >= 2)
            lightPrimaries.add(light.primary.value.toLong())
            darkPrimaries.add(dark.primary.value.toLong())
        }

        // Multiple presets yield distinct primary accents
        assertTrue("Expected distinct light primary accents across presets", lightPrimaries.size >= 5)
        assertTrue("Expected distinct dark primary accents across presets", darkPrimaries.size >= 5)

        // Unknown / null keys fall back cleanly to default palette
        val fallback = resolveGlobalThemeAccents("non_existent_key", isDark = true)
        val defaultDark = resolveGlobalThemeAccents(null, isDark = true)
        assertEquals(defaultDark.primary, fallback.primary)
        assertEquals(defaultDark.accentColors, fallback.accentColors)
    }

    @Test
    fun statusColors_areDistinctAndImmutableAcrossAllStatuses() {
        val statuses = listOf(
            "Disponible",
            "En foco",
            "En camino",
            "En casa",
            "En clase",
            "Libre hoy"
        )
        val ringColors = statuses.map { status ->
            val color = statusRingColorFor(status)
            assertNotNull("Status $status should have a non-null ring color", color)
            color!!
        }
        assertEquals("Every status must preserve its own unique ring color", statuses.size, ringColors.toSet().size)

        statuses.forEach { status ->
            val lightText = statusTextColorFor(status, isDark = false)
            val darkText = statusTextColorFor(status, isDark = true)
            assertNotEquals("Text color for $status should adapt between light and dark", lightText, darkText)
        }
    }

    @Test
    fun chatWallpaperPreset_resolvesKnownKeysAndDefaultsToVybSignature() {
        assertEquals(ChatWallpaperPreset.VYB_SIGNATURE, ChatWallpaperPreset.fromKey(null))
        assertEquals(ChatWallpaperPreset.VYB_SIGNATURE, ChatWallpaperPreset.fromKey(""))
        assertEquals(ChatWallpaperPreset.VYB_SIGNATURE, ChatWallpaperPreset.fromKey("unknown_wallpaper"))

        ChatWallpaperPreset.entries.forEach { preset ->
            assertEquals(preset, ChatWallpaperPreset.fromKey(preset.key))
        }
    }

    @Test
    fun apkInstallerValidation_rejectsInvalidFilesAndAcceptsValidApk() {
        val missingFile = File(System.getProperty("java.io.tmpdir"), "vyb_does_not_exist_12345.apk")
        missingFile.delete()
        assertNotNull(AppUpdateManager.validateApkFileForInstall(missingFile))

        val emptyApk = File.createTempFile("vyb_empty_test_", ".apk")
        try {
            assertNotNull(AppUpdateManager.validateApkFileForInstall(emptyApk))

            emptyApk.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x14, 0x00))
            assertNull(AppUpdateManager.validateApkFileForInstall(emptyApk))
        } finally {
            emptyApk.delete()
        }

        val wrongExt = File.createTempFile("vyb_not_apk_", ".txt")
        try {
            wrongExt.writeText("hello")
            assertNotNull(AppUpdateManager.validateApkFileForInstall(wrongExt))
        } finally {
            wrongExt.delete()
        }
    }
}
