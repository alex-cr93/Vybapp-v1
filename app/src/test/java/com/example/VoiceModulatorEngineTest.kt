package com.example

import android.content.Context
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.PreferencesStore
import com.example.core.VoiceEffectId
import com.example.core.VoiceModulatorEngine
import com.example.data.model.ThemeMode
import com.example.ui.components.VoiceEffectFloatingGlassMenu
import com.example.ui.components.VoiceEffectWavesButton
import com.example.ui.theme.VYBTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class VoiceModulatorEngineTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    private fun buildTestSpeechSignal(sampleRate: Int = 22_050, durationSec: Float = 0.35f): FloatArray {
        val count = (sampleRate * durationSec).toInt()
        return FloatArray(count) { i ->
            val t = i.toDouble() / sampleRate
            val env = sin(PI * i / count).coerceAtLeast(0.05)
            val fundamental = 0.55 * sin(2.0 * PI * 185.0 * t)
            val harmonic2 = 0.25 * sin(2.0 * PI * 370.0 * t)
            val harmonic3 = 0.12 * sin(2.0 * PI * 740.0 * t)
            ((fundamental + harmonic2 + harmonic3) * env).toFloat()
        }
    }

    @Test
    fun `voiceEffectId defines canonical 9 profiles and safely falls back to original`() {
        val ids = VoiceEffectId.entries.map { it.id }
        assertEquals(
            listOf("original", "mujer", "hombre", "locutor", "robot", "ardilla", "alien", "megafono", "eco"),
            ids
        )
        assertFalse(VoiceEffectId.ORIGINAL.isEffectActive)
        VoiceEffectId.entries.filter { it != VoiceEffectId.ORIGINAL }.forEach { effect ->
            assertTrue("${effect.id} should report active", effect.isEffectActive)
            assertEquals(effect, VoiceEffectId.fromId(effect.id))
            assertEquals(effect, VoiceEffectId.fromId(effect.name))
        }
        assertEquals(VoiceEffectId.ORIGINAL, VoiceEffectId.fromId(null))
        assertEquals(VoiceEffectId.ORIGINAL, VoiceEffectId.fromId(""))
        assertEquals(VoiceEffectId.ORIGINAL, VoiceEffectId.fromId("unknown_fx"))
    }

    @Test
    fun `semitonesToPitchRatio matches acoustic pitch intervals`() {
        val mujerRatio = VoiceModulatorEngine.semitonesToPitchRatio(4.5f)
        val hombreRatio = VoiceModulatorEngine.semitonesToPitchRatio(-4.5f)
        val ardillaRatio = VoiceModulatorEngine.semitonesToPitchRatio(9.0f)

        assertTrue("Mujer +4.5st should raise pitch (~1.297)", mujerRatio in 1.28f..1.32f)
        assertTrue("Hombre -4.5st should lower pitch (~0.771)", hombreRatio in 0.75f..0.79f)
        assertTrue("Ardilla +9st should raise pitch strongly (~1.682)", ardillaRatio in 1.66f..1.71f)
    }

    @Test
    fun `all 9 voice presets produce finite bounded non-silent audio`() {
        val sampleRate = 22_050
        val signal = buildTestSpeechSignal(sampleRate = sampleRate)

        VoiceEffectId.entries.forEach { effect ->
            val out = VoiceModulatorEngine.processSamples(signal, sampleRate, effect)
            assertTrue("${effect.id} output must not be empty", out.isNotEmpty())

            var maxAbs = 0f
            for (s in out) {
                assertTrue("${effect.id} contains non-finite sample", s.isFinite())
                val a = abs(s)
                assertTrue("${effect.id} exceeded safety limiter: $a", a <= 0.99f)
                if (a > maxAbs) maxAbs = a
            }
            assertTrue("${effect.id} output became silent (peak=$maxAbs)", maxAbs > 0.05f)
        }
    }

    @Test
    fun `eco preset appends damped feedback delay tail`() {
        val sampleRate = 22_050
        val signal = buildTestSpeechSignal(sampleRate = sampleRate, durationSec = 0.25f)
        val echoed = VoiceModulatorEngine.processSamples(signal, sampleRate, VoiceEffectId.ECO)

        assertTrue(
            "ECO output (${echoed.size}) should extend beyond input (${signal.size}) for delay tail",
            echoed.size > signal.size
        )
    }

    @Test
    fun `wav write and read round-trip preserves sample rate and waveform`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tempWav = File(context.cacheDir, "test_voice_roundtrip_${System.nanoTime()}.wav")
        try {
            val sampleRate = 22_050
            val input = buildTestSpeechSignal(sampleRate = sampleRate, durationSec = 0.1f)
            VoiceModulatorEngine.writeWavPcm(tempWav, input, sampleRate)
            assertTrue(tempWav.exists() && tempWav.length() > 44L)

            val (decoded, decodedRate) = VoiceModulatorEngine.readWavPcm(tempWav)
            assertEquals(sampleRate, decodedRate)
            assertEquals(input.size, decoded.size)
            for (i in input.indices step 25) {
                assertEquals(input[i], decoded[i], 0.01f)
            }
        } finally {
            tempWav.delete()
        }
    }

    @Test
    fun `preferencesStore persists selected voice effect until reset to original`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PreferencesStore(context)

        store.setSelectedVoiceEffect(VoiceEffectId.ORIGINAL)
        assertEquals(VoiceEffectId.ORIGINAL, store.selectedVoiceEffect.first())

        store.setSelectedVoiceEffect(VoiceEffectId.ROBOT)
        assertEquals(VoiceEffectId.ROBOT, store.selectedVoiceEffect.first())

        store.setSelectedVoiceEffect(VoiceEffectId.ALIEN)
        assertEquals(VoiceEffectId.ALIEN, store.selectedVoiceEffect.first())

        store.setSelectedVoiceEffect(VoiceEffectId.ORIGINAL)
        assertEquals(VoiceEffectId.ORIGINAL, store.selectedVoiceEffect.first())
    }

    @Test
    fun `voiceEffectWavesButton shows active badge only when effect is active and meets touch target`() {
        var clickedCount = 0
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                VoiceEffectWavesButton(
                    selectedEffect = VoiceEffectId.ORIGINAL,
                    isExpanded = false,
                    isProcessing = false,
                    enabled = true,
                    onClick = { clickedCount++ },
                    testTagName = "chat_voice_effects_button"
                )
            }
        }

        composeRule.onNodeWithTag("chat_voice_effects_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .assertContentDescriptionContains("Selector de efectos de voz", substring = true)
            .performClick()
        assertEquals(1, clickedCount)
        composeRule.onNodeWithTag("chat_voice_effects_button_active_badge", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun `voiceEffectWavesButton displays active badge dot for modulated preset`() {
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.LIGHT) {
                VoiceEffectWavesButton(
                    selectedEffect = VoiceEffectId.LOCUTOR,
                    isExpanded = false,
                    isProcessing = false,
                    enabled = true,
                    onClick = {},
                    testTagName = "chat_voice_effects_button"
                )
            }
        }

        composeRule.onNodeWithTag("chat_voice_effects_button")
            .assertIsDisplayed()
            .assertContentDescriptionContains("Locutor", substring = true)
        composeRule.onNodeWithTag("chat_voice_effects_button_active_badge", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `voiceEffectFloatingGlassMenu renders all 9 options and triggers selection and close`() {
        var picked: VoiceEffectId? = null
        var closed = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                VoiceEffectFloatingGlassMenu(
                    selectedEffect = VoiceEffectId.ORIGINAL,
                    isProcessing = false,
                    isPreviewMode = false,
                    onSelectEffect = { picked = it },
                    onClose = { closed = true }
                )
            }
        }

        composeRule.onNodeWithTag("voice_effects_floating_menu").assertIsDisplayed()
        VoiceEffectId.entries.forEach { effect ->
            composeRule.onNodeWithTag("voice_effect_option_${effect.id}").assertIsDisplayed()
        }

        composeRule.onNodeWithTag("voice_effect_option_ardilla").performClick()
        assertEquals(VoiceEffectId.ARDILLA, picked)

        composeRule.onNodeWithTag("voice_effects_menu_close").performClick()
        assertTrue(closed)
    }
}
