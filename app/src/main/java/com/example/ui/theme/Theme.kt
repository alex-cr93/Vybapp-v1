package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

@Immutable
data class VybGlobalThemePalette(
    val presetKey: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val linkAccent: Color,
    val accentColors: List<Color>,
    val senderBubbleColors: List<Color>
) {
    val accentBrush: Brush
        get() = Brush.linearGradient(accentColors)

    val senderBubbleBrush: Brush
        get() = Brush.linearGradient(senderBubbleColors)
}

fun resolveGlobalThemeAccents(
    presetKey: String?,
    isDark: Boolean
): VybGlobalThemePalette {
    val normalized = presetKey?.trim()?.lowercase().orEmpty()
    return when (normalized) {
        "neon_indigo" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "neon_indigo",
                primary = VybElectricBlue,
                secondary = VybVibeVioletDeep,
                tertiary = Color(0xFF9333EA),
                primaryContainer = Color(0xFF182458),
                onPrimaryContainer = Color(0xFFE0EAFF),
                secondaryContainer = Color(0xFF2D1966),
                onSecondaryContainer = Color(0xFFF1E8FF),
                tertiaryContainer = Color(0xFF211C54),
                onTertiaryContainer = Color(0xFFE4E7FF),
                linkAccent = Color(0xFF7AA2FF),
                accentColors = listOf(VybElectricBlue, VybIndigo, VybVibeVioletDeep),
                senderBubbleColors = listOf(VybElectricBlue, VybIndigo, VybVibeVioletDeep)
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "neon_indigo",
                primary = VybElectricBlue,
                secondary = VybVibeVioletDeep,
                tertiary = VybIndigo,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondaryContainer = Color(0xFFEDE9FE),
                onSecondaryContainer = Color(0xFF3B0764),
                tertiaryContainer = Color(0xFFE0E7FF),
                onTertiaryContainer = Color(0xFF1E1B4B),
                linkAccent = VybElectricBlueDeep,
                accentColors = listOf(VybElectricBlue, VybVibeVioletDeep),
                senderBubbleColors = listOf(VybElectricBlue, VybIndigo, VybVibeVioletDeep)
            )
        }

        "sunset_coral" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "sunset_coral",
                primary = Color(0xFFE05A6D),
                secondary = Color(0xFFE67A5C),
                tertiary = Color(0xFFC04D88),
                primaryContainer = Color(0xFF4B1D29),
                onPrimaryContainer = Color(0xFFFFE4E8),
                secondaryContainer = Color(0xFF4A2424),
                onSecondaryContainer = Color(0xFFFFEDE6),
                tertiaryContainer = Color(0xFF461A36),
                onTertiaryContainer = Color(0xFFFCE7F3),
                linkAccent = Color(0xFFF48A99),
                accentColors = listOf(Color(0xFFD14F5F), Color(0xFFDC6E56), Color(0xFFB54379)),
                senderBubbleColors = listOf(Color(0xFFB23A4E), Color(0xFFC95449), Color(0xFF96336B))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "sunset_coral",
                primary = Color(0xFFC74255),
                secondary = Color(0xFFC95B42),
                tertiary = Color(0xFFA4356B),
                primaryContainer = Color(0xFFFDE8EC),
                onPrimaryContainer = Color(0xFF6A1727),
                secondaryContainer = Color(0xFFFCECE6),
                onSecondaryContainer = Color(0xFF6B2314),
                tertiaryContainer = Color(0xFFFBE6F0),
                onTertiaryContainer = Color(0xFF5A1438),
                linkAccent = Color(0xFFB8374A),
                accentColors = listOf(Color(0xFFD14F5F), Color(0xFFDC6E56), Color(0xFFB54379)),
                senderBubbleColors = listOf(Color(0xFFC74255), Color(0xFFD25C47), Color(0xFFA83A70))
            )
        }

        "berry_violet" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "berry_violet",
                primary = Color(0xFF8B5CF6),
                secondary = Color(0xFFA855F7),
                tertiary = Color(0xFF6366F1),
                primaryContainer = Color(0xFF32186B),
                onPrimaryContainer = Color(0xFFEFE7FF),
                secondaryContainer = Color(0xFF3E1A66),
                onSecondaryContainer = Color(0xFFF5E8FF),
                tertiaryContainer = Color(0xFF231F66),
                onTertiaryContainer = Color(0xFFE0E7FF),
                linkAccent = Color(0xFFB794F6),
                accentColors = listOf(Color(0xFF6D28D9), Color(0xFF8B35C9), Color(0xFF4F46E5)),
                senderBubbleColors = listOf(Color(0xFF5B21B6), Color(0xFF7E22CE), Color(0xFF4338CA))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "berry_violet",
                primary = Color(0xFF6D28D9),
                secondary = Color(0xFF8B35C9),
                tertiary = Color(0xFF4F46E5),
                primaryContainer = Color(0xFFEDE9FE),
                onPrimaryContainer = Color(0xFF3B0764),
                secondaryContainer = Color(0xFFF3E8FF),
                onSecondaryContainer = Color(0xFF4C1D95),
                tertiaryContainer = Color(0xFFE0E7FF),
                onTertiaryContainer = Color(0xFF1E1B4B),
                linkAccent = Color(0xFF5B21B6),
                accentColors = listOf(Color(0xFF6D28D9), Color(0xFF8B35C9), Color(0xFF4F46E5)),
                senderBubbleColors = listOf(Color(0xFF6D28D9), Color(0xFF8B35C9), Color(0xFF4F46E5))
            )
        }

        "tropical_aqua" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "tropical_aqua",
                primary = Color(0xFF14B8A6),
                secondary = Color(0xFF0EA5E9),
                tertiary = Color(0xFF3B82F6),
                primaryContainer = Color(0xFF0E3B3E),
                onPrimaryContainer = Color(0xFFCCFBF1),
                secondaryContainer = Color(0xFF0C3554),
                onSecondaryContainer = Color(0xFFE0F2FE),
                tertiaryContainer = Color(0xFF172B5E),
                onTertiaryContainer = Color(0xFFDBEAFE),
                linkAccent = Color(0xFF5EEAD4),
                accentColors = listOf(Color(0xFF0E747A), Color(0xFF0284C7), Color(0xFF2563EB)),
                senderBubbleColors = listOf(Color(0xFF0F686E), Color(0xFF0A70A3), Color(0xFF1D4ED8))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "tropical_aqua",
                primary = Color(0xFF0E747A),
                secondary = Color(0xFF0284C7),
                tertiary = Color(0xFF2563EB),
                primaryContainer = Color(0xFFD8F5F3),
                onPrimaryContainer = Color(0xFF083B3F),
                secondaryContainer = Color(0xFFE0F2FE),
                onSecondaryContainer = Color(0xFF074469),
                tertiaryContainer = Color(0xFFDBEAFE),
                onTertiaryContainer = Color(0xFF1E3A8A),
                linkAccent = Color(0xFF0B656A),
                accentColors = listOf(Color(0xFF0E747A), Color(0xFF0284C7), Color(0xFF2563EB)),
                senderBubbleColors = listOf(Color(0xFF0E747A), Color(0xFF0284C7), Color(0xFF2563EB))
            )
        }

        "golden_hour" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "golden_hour",
                primary = Color(0xFFD97736),
                secondary = Color(0xFFE06E4B),
                tertiary = Color(0xFFC4496D),
                primaryContainer = Color(0xFF4B2710),
                onPrimaryContainer = Color(0xFFFFEDD5),
                secondaryContainer = Color(0xFF4C221A),
                onSecondaryContainer = Color(0xFFFFE4DC),
                tertiaryContainer = Color(0xFF4A192D),
                onTertiaryContainer = Color(0xFFFCE7F3),
                linkAccent = Color(0xFFF3A261),
                accentColors = listOf(Color(0xFFC2641E), Color(0xFFD1623D), Color(0xFFB33E5D)),
                senderBubbleColors = listOf(Color(0xFFA95115), Color(0xFFBC5032), Color(0xFF993251))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "golden_hour",
                primary = Color(0xFFB85A18),
                secondary = Color(0xFFC25332),
                tertiary = Color(0xFFA63454),
                primaryContainer = Color(0xFFFCEADB),
                onPrimaryContainer = Color(0xFF5E2B07),
                secondaryContainer = Color(0xFFFCE8E2),
                onSecondaryContainer = Color(0xFF632211),
                tertiaryContainer = Color(0xFFFBE5EC),
                onTertiaryContainer = Color(0xFF5E142A),
                linkAccent = Color(0xFFA34C10),
                accentColors = listOf(Color(0xFFC2641E), Color(0xFFD1623D), Color(0xFFB33E5D)),
                senderBubbleColors = listOf(Color(0xFFB85A18), Color(0xFFC95836), Color(0xFFA83757))
            )
        }

        "aurora_indigo" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "aurora_indigo",
                primary = Color(0xFF3B82F6),
                secondary = Color(0xFF6366F1),
                tertiary = Color(0xFF7C3AED),
                primaryContainer = Color(0xFF162B66),
                onPrimaryContainer = Color(0xFFDBEAFE),
                secondaryContainer = Color(0xFF232066),
                onSecondaryContainer = Color(0xFFE0E7FF),
                tertiaryContainer = Color(0xFF2E1A66),
                onTertiaryContainer = Color(0xFFEDE9FE),
                linkAccent = Color(0xFF7CB2FF),
                accentColors = listOf(Color(0xFF2563EB), Color(0xFF4338CA), Color(0xFF6D28D9)),
                senderBubbleColors = listOf(Color(0xFF1E40AF), Color(0xFF3730A3), Color(0xFF5B21B6))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "aurora_indigo",
                primary = Color(0xFF2563EB),
                secondary = Color(0xFF4338CA),
                tertiary = Color(0xFF6D28D9),
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondaryContainer = Color(0xFFE0E7FF),
                onSecondaryContainer = Color(0xFF1E1B4B),
                tertiaryContainer = Color(0xFFEDE9FE),
                onTertiaryContainer = Color(0xFF3B0764),
                linkAccent = Color(0xFF1D4ED8),
                accentColors = listOf(Color(0xFF2563EB), Color(0xFF4338CA), Color(0xFF6D28D9)),
                senderBubbleColors = listOf(Color(0xFF2563EB), Color(0xFF4338CA), Color(0xFF6D28D9))
            )
        }

        "rose_velvet" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "rose_velvet",
                primary = Color(0xFFD9467A),
                secondary = Color(0xFFC048A4),
                tertiary = Color(0xFF9333EA),
                primaryContainer = Color(0xFF4A142C),
                onPrimaryContainer = Color(0xFFFCE7F3),
                secondaryContainer = Color(0xFF41184A),
                onSecondaryContainer = Color(0xFFF5D0FE),
                tertiaryContainer = Color(0xFF33185E),
                onTertiaryContainer = Color(0xFFEDE9FE),
                linkAccent = Color(0xFFF472A8),
                accentColors = listOf(Color(0xFFAD265B), Color(0xFFC2366F), Color(0xFF7E2FA8)),
                senderBubbleColors = listOf(Color(0xFF941F4E), Color(0xFFA82C60), Color(0xFF6D2594))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "rose_velvet",
                primary = Color(0xFFA82256),
                secondary = Color(0xFF9E2B7A),
                tertiary = Color(0xFF7A29A0),
                primaryContainer = Color(0xFFFCE4EE),
                onPrimaryContainer = Color(0xFF5B0F2E),
                secondaryContainer = Color(0xFFF7E5F5),
                onSecondaryContainer = Color(0xFF4E1159),
                tertiaryContainer = Color(0xFFF2E6FA),
                onTertiaryContainer = Color(0xFF3F1061),
                linkAccent = Color(0xFF961D4B),
                accentColors = listOf(Color(0xFFAD265B), Color(0xFFC2366F), Color(0xFF7E2FA8)),
                senderBubbleColors = listOf(Color(0xFFA82256), Color(0xFFBC336A), Color(0xFF7E2FA8))
            )
        }

        "classic_vyb" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "classic_vyb",
                primary = Color(0xFF3B82F6),
                secondary = Color(0xFF64748B),
                tertiary = Color(0xFF60A5FA),
                primaryContainer = Color(0xFF172544),
                onPrimaryContainer = Color(0xFFDBEAFE),
                secondaryContainer = Color(0xFF1E2430),
                onSecondaryContainer = Color(0xFFE2E8F0),
                tertiaryContainer = Color(0xFF1A2A4A),
                onTertiaryContainer = Color(0xFFE0F2FE),
                linkAccent = Color(0xFF93C5FD),
                accentColors = listOf(Color(0xFF2563EB), Color(0xFF3B82F6), Color(0xFF475569)),
                senderBubbleColors = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF334155))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "classic_vyb",
                primary = Color(0xFF1D4ED8),
                secondary = Color(0xFF475569),
                tertiary = Color(0xFF2563EB),
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF1E3A8A),
                secondaryContainer = Color(0xFFE2E8F0),
                onSecondaryContainer = Color(0xFF1E293B),
                tertiaryContainer = Color(0xFFE0F2FE),
                onTertiaryContainer = Color(0xFF0C4A6E),
                linkAccent = Color(0xFF1D4ED8),
                accentColors = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF475569)),
                senderBubbleColors = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF334155))
            )
        }

        "solar_yellow" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "solar_yellow",
                primary = Color(0xFFD97706),
                secondary = Color(0xFFEAB308),
                tertiary = Color(0xFFF59E0B),
                primaryContainer = Color(0xFF422A06),
                onPrimaryContainer = Color(0xFFFEF3C7),
                secondaryContainer = Color(0xFF3F3108),
                onSecondaryContainer = Color(0xFFFEF9C3),
                tertiaryContainer = Color(0xFF452809),
                onTertiaryContainer = Color(0xFFFFEDD5),
                linkAccent = Color(0xFFFACC15),
                accentColors = listOf(Color(0xFFD97706), Color(0xFFEAB308), Color(0xFFCA8A04)),
                senderBubbleColors = listOf(Color(0xFFB45309), Color(0xFFCA8A04), Color(0xFFA16207))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "solar_yellow",
                primary = Color(0xFFB45309),
                secondary = Color(0xFFCA8A04),
                tertiary = Color(0xFFD97706),
                primaryContainer = Color(0xFFFEF3C7),
                onPrimaryContainer = Color(0xFF5C2D05),
                secondaryContainer = Color(0xFFFEF9C3),
                onSecondaryContainer = Color(0xFF543C04),
                tertiaryContainer = Color(0xFFFFEDD5),
                onTertiaryContainer = Color(0xFF6B2F08),
                linkAccent = Color(0xFF92400E),
                accentColors = listOf(Color(0xFFD97706), Color(0xFFEAB308), Color(0xFFCA8A04)),
                senderBubbleColors = listOf(Color(0xFFB45309), Color(0xFFCA8A04), Color(0xFFA16207))
            )
        }

        "emerald_green" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "emerald_green",
                primary = Color(0xFF10B981),
                secondary = Color(0xFF059669),
                tertiary = Color(0xFF14B8A6),
                primaryContainer = Color(0xFF0A382B),
                onPrimaryContainer = Color(0xFFD1FAE5),
                secondaryContainer = Color(0xFF0B3529),
                onSecondaryContainer = Color(0xFFA7F3D0),
                tertiaryContainer = Color(0xFF0C3634),
                onTertiaryContainer = Color(0xFFCCFBF1),
                linkAccent = Color(0xFF34D399),
                accentColors = listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF0D9488)),
                senderBubbleColors = listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF0F766E))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "emerald_green",
                primary = Color(0xFF059669),
                secondary = Color(0xFF047857),
                tertiary = Color(0xFF0D9488),
                primaryContainer = Color(0xFFD1FAE5),
                onPrimaryContainer = Color(0xFF064E3B),
                secondaryContainer = Color(0xFFA7F3D0),
                onSecondaryContainer = Color(0xFF065F46),
                tertiaryContainer = Color(0xFFCCFBF1),
                onTertiaryContainer = Color(0xFF115E59),
                linkAccent = Color(0xFF047857),
                accentColors = listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF0D9488)),
                senderBubbleColors = listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF0F766E))
            )
        }

        "crimson_red" -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "crimson_red",
                primary = Color(0xFFEF4444),
                secondary = Color(0xFFDC2626),
                tertiary = Color(0xFFE11D48),
                primaryContainer = Color(0xFF4B1117),
                onPrimaryContainer = Color(0xFFFEE2E2),
                secondaryContainer = Color(0xFF47121E),
                onSecondaryContainer = Color(0xFFFFE4E6),
                tertiaryContainer = Color(0xFF4A1424),
                onTertiaryContainer = Color(0xFFFCE7F3),
                linkAccent = Color(0xFFF87171),
                accentColors = listOf(Color(0xFFDC2626), Color(0xFFEF4444), Color(0xFFBE123C)),
                senderBubbleColors = listOf(Color(0xFFB91C1C), Color(0xFFDC2626), Color(0xFF9F1239))
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "crimson_red",
                primary = Color(0xFFDC2626),
                secondary = Color(0xFFB91C1C),
                tertiary = Color(0xFFBE123C),
                primaryContainer = Color(0xFFFEE2E2),
                onPrimaryContainer = Color(0xFF7F1D1D),
                secondaryContainer = Color(0xFFFFE4E6),
                onSecondaryContainer = Color(0xFF881337),
                tertiaryContainer = Color(0xFFFCE7F3),
                onTertiaryContainer = Color(0xFF831843),
                linkAccent = Color(0xFFB91C1C),
                accentColors = listOf(Color(0xFFDC2626), Color(0xFFEF4444), Color(0xFFBE123C)),
                senderBubbleColors = listOf(Color(0xFFB91C1C), Color(0xFFDC2626), Color(0xFF9F1239))
            )
        }

        // Default palette resolves to VYB's signature solid Azul Eléctrico Puro (Pure Electric Blue)
        else -> if (isDark) {
            VybGlobalThemePalette(
                presetKey = "default",
                primary = VybElectricPrimary,
                secondary = VybElectricDeep,
                tertiary = VybElectricDark,
                primaryContainer = Color(0xFF102454),
                onPrimaryContainer = Color(0xFFDBEAFE),
                secondaryContainer = Color(0xFF12214A),
                onSecondaryContainer = Color(0xFFD6E6FF),
                tertiaryContainer = Color(0xFF101C40),
                onTertiaryContainer = Color(0xFFCEE0FF),
                linkAccent = VybElectricLuminous,
                accentColors = listOf(VybElectricPrimary, VybElectricPrimary),
                senderBubbleColors = listOf(VybElectricDeep, VybElectricDeep)
            )
        } else {
            VybGlobalThemePalette(
                presetKey = "default",
                primary = VybElectricDeep,
                secondary = VybElectricPrimary,
                tertiary = VybElectricDark,
                primaryContainer = Color(0xFFDBEAFE),
                onPrimaryContainer = Color(0xFF172554),
                secondaryContainer = Color(0xFFE0ECFF),
                onSecondaryContainer = Color(0xFF1E3A8A),
                tertiaryContainer = Color(0xFFE8F1FF),
                onTertiaryContainer = Color(0xFF1E3A8A),
                linkAccent = VybElectricDeep,
                accentColors = listOf(VybElectricDeep, VybElectricDeep),
                senderBubbleColors = listOf(VybElectricDeep, VybElectricDeep)
            )
        }
    }
}

@Immutable
data class VybExtendedColors(
    val isDark: Boolean,
    val hairlineBorder: Color,
    val sageGreen: Color,
    val sageContainer: Color,
    val sageOnContainer: Color,
    val steelBlue: Color,
    val deepViolet: Color,
    val subtleSurface: Color,
    val nestedSurface: Color,
    val secondaryText: Color,
    val chatCanvas: Color,
    val incomingBubbleBg: Color,
    val incomingBubbleBorder: Color,
    val senderBubbleBorder: Color,
    val cardElevationDp: Dp,
    val linkAccent: Color,
    val missedAccent: Color,
    val activeGradientPresetKey: String = "default",
    val activeBackgroundPresetKey: String = "default",
    val hasCustomBackground: Boolean = false,
    val accentColors: List<Color> = listOf(VybElectricPrimary, VybElectricPrimary),
    val senderBubbleColors: List<Color> = listOf(VybElectricDeep, VybElectricDeep)
) {
    val electricBlue: Color get() = steelBlue
    val sinpeEmerald: Color get() = sageGreen
    val sinpeContainer: Color get() = sageContainer
    val sinpeOnContainer: Color get() = sageOnContainer
    val sheetSurface: Color get() = if (isDark) Color(0xFF12121A) else LightSurface
    val tileSurface: Color get() = if (isDark) DarkNestedSurface else LightNestedSurface
    val navBarSurface: Color get() = if (isDark) Color(0xFF0C0C12) else LightSurface
    val glassSurface: Color
        get() = if (isDark) {
            if (hasCustomBackground) Color(0xCC12141E) else Color(0xDC131622)
        } else {
            if (hasCustomBackground) Color(0xE8FAFCFF) else Color(0xF0FAFCFF)
        }
    val glassCardSurface: Color
        get() = if (isDark) {
            if (hasCustomBackground) Color(0xC9131624) else Color(0xEB141825)
        } else {
            if (hasCustomBackground) Color(0xE8FAFCFF) else Color(0xF2FAFCFF)
        }
    val glassNavContainer: Color
        get() = if (isDark) {
            if (hasCustomBackground) Color(0xE0111420) else Color(0xED131624)
        } else {
            Color(0xF5FAFCFF)
        }
    val glassNavActivePill: Color
        get() = accentColors.first().copy(alpha = if (isDark) 0.22f else 0.14f)
    val glassBorderHighlight: Color
        get() = if (isDark) Color(0x2EFFFFFF) else Color(0xB3FFFFFF)
    val glassBorderBrush: Brush
        get() = Brush.verticalGradient(
            colors = listOf(
                glassBorderHighlight,
                hairlineBorder.copy(alpha = if (isDark) 0.55f else 0.92f)
            )
        )
    val glassPillSurface: Color
        get() = if (isDark) Color(0xCC1A1F30) else Color(0xEBE6EEFA)
    val callGlassDockSurface: Color
        get() = Color(0xDD11141F)
    val callGlassBorder: Color
        get() = Color(0x30FFFFFF)
    val neonBorder: Color get() = if (isDark) DarkNeonBorder else LightBorder
    val destructiveRed: Color get() = if (isDark) VybErrorDark else VybErrorLight
    val accentBrush: Brush get() = Brush.linearGradient(accentColors)
    val horizontalAccentBrush: Brush get() = Brush.horizontalGradient(accentColors)
    val neonGlowBrush: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(
                accentColors.first().copy(alpha = if (isDark) 0.34f else 0.16f),
                accentColors.last().copy(alpha = if (isDark) 0.42f else 0.18f)
            )
        )
    val senderBubbleBrush: Brush get() = Brush.linearGradient(senderBubbleColors)
    val brandHeaderColors: List<Color>
        get() {
            val depthInk = Color(0xFF0A0A12)
            return accentColors.map { stop -> lerp(stop, depthInk, 0.22f) }
        }
    val brandHeaderBrush: Brush get() = Brush.linearGradient(brandHeaderColors)
    val statusBarSurface: Color
        get() {
            val base = if (isDark) DarkSubtleSurface else LightCanvas
            val tintAlpha = if (isDark) 0.08f else 0.035f
            return lerp(base, accentColors.first(), tintAlpha)
        }
    val headerSurfaceBrush: Brush
        get() {
            val topColor = statusBarSurface
            val bottomColor = if (isDark) AmoledCanvas else LightCanvas
            return Brush.verticalGradient(colors = listOf(topColor, bottomColor))
        }
    val customHeaderScrimBrush: Brush
        get() = if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    statusBarSurface.copy(alpha = 0.94f),
                    Color(0xE00A0A0F),
                    Color(0xBA0A0A0F)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    statusBarSurface.copy(alpha = 0.96f),
                    Color(0xEEF1F5FC),
                    Color(0xDCF1F5FC)
                )
            )
        }
}

val LocalVybColors = staticCompositionLocalOf {
    VybExtendedColors(
        isDark = true,
        hairlineBorder = AmoledBorder,
        sageGreen = VybSageGreen,
        sageContainer = VybSageTintDark,
        sageOnContainer = Color(0xFFB7DEC9),
        steelBlue = VybElectricPrimary,
        deepViolet = VybElectricDeep,
        subtleSurface = DarkSubtleSurface,
        nestedSurface = DarkNestedSurface,
        secondaryText = DarkTextSecondary,
        chatCanvas = DarkChatCanvas,
        incomingBubbleBg = AmoledSurface,
        incomingBubbleBorder = AmoledBorder,
        senderBubbleBorder = Color(0x28FFFFFF),
        cardElevationDp = 0.dp,
        linkAccent = DarkLinkAccent,
        missedAccent = VybErrorDark
    )
}

private fun buildVybLightColorScheme(palette: VybGlobalThemePalette) = lightColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.primaryContainer,
    onPrimaryContainer = palette.onPrimaryContainer,
    secondary = palette.secondary,
    onSecondary = Color.White,
    secondaryContainer = palette.secondaryContainer,
    onSecondaryContainer = palette.onSecondaryContainer,
    tertiary = palette.tertiary,
    onTertiary = Color.White,
    tertiaryContainer = palette.tertiaryContainer,
    onTertiaryContainer = palette.onTertiaryContainer,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSubtleSurface,
    surfaceContainer = LightNestedSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDCE6F6),
    outline = Color(0xFFB4C4E0),
    outlineVariant = LightBorder,
    inverseSurface = Color(0xFF14141C),
    inverseOnSurface = Color(0xFFF8F9FC),
    inversePrimary = palette.linkAccent,
    error = VybErrorLight,
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private fun buildVybAmoledDarkColorScheme(palette: VybGlobalThemePalette) = darkColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.primaryContainer,
    onPrimaryContainer = palette.onPrimaryContainer,
    secondary = palette.secondary,
    onSecondary = Color.White,
    secondaryContainer = palette.secondaryContainer,
    onSecondaryContainer = palette.onSecondaryContainer,
    tertiary = palette.tertiary,
    onTertiary = Color.White,
    tertiaryContainer = palette.tertiaryContainer,
    onTertiaryContainer = palette.onTertiaryContainer,
    background = AmoledCanvas,
    onBackground = DarkTextPrimary,
    surface = AmoledSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = AmoledSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = AmoledSurfaceLowest,
    surfaceContainerLow = DarkSubtleSurface,
    surfaceContainer = AmoledSurface,
    surfaceContainerHigh = DarkNestedSurface,
    surfaceContainerHighest = AmoledSurfaceVariant,
    outline = DarkNeonBorder,
    outlineVariant = AmoledBorder,
    inverseSurface = Color(0xFFF6F7FB),
    inverseOnSurface = Color(0xFF111827),
    inversePrimary = palette.primary,
    error = VybErrorDark,
    onError = Color.White,
    errorContainer = Color(0xFF3F151A),
    onErrorContainer = Color(0xFFFECACA)
)

val VybShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VYBTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    gradientPresetKey: String? = null,
    backgroundPresetKey: String? = null,
    backgroundUrl: String? = null,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.AMOLED -> true
    }

    val normalizedBgKey = backgroundPresetKey?.trim()?.lowercase().orEmpty().ifBlank { "default" }
    val resolvedHasCustomBg = when (normalizedBgKey) {
        "default" -> false
        "custom" -> !backgroundUrl.isNullOrBlank()
        else -> true
    }

    val palette = resolveGlobalThemeAccents(
        presetKey = gradientPresetKey,
        isDark = useDark
    )
    val colorScheme = if (useDark) {
        buildVybAmoledDarkColorScheme(palette)
    } else {
        buildVybLightColorScheme(palette)
    }
    val extendedColors = if (useDark) {
        VybExtendedColors(
            isDark = true,
            hairlineBorder = AmoledBorder,
            sageGreen = VybSageGreen,
            sageContainer = VybSageTintDark,
            sageOnContainer = Color(0xFFB7DEC9),
            steelBlue = palette.primary,
            deepViolet = palette.secondary,
            subtleSurface = DarkSubtleSurface,
            nestedSurface = DarkNestedSurface,
            secondaryText = DarkTextSecondary,
            chatCanvas = DarkChatCanvas,
            incomingBubbleBg = AmoledSurface,
            incomingBubbleBorder = AmoledBorder,
            senderBubbleBorder = Color(0x33FFFFFF),
            cardElevationDp = 0.dp,
            linkAccent = palette.linkAccent,
            missedAccent = VybErrorDark,
            activeGradientPresetKey = palette.presetKey,
            activeBackgroundPresetKey = if (resolvedHasCustomBg) normalizedBgKey else "default",
            hasCustomBackground = resolvedHasCustomBg,
            accentColors = palette.accentColors,
            senderBubbleColors = palette.senderBubbleColors
        )
    } else {
        VybExtendedColors(
            isDark = false,
            hairlineBorder = LightBorder,
            sageGreen = VybSageGreenDark,
            sageContainer = VybSageTintLight,
            sageOnContainer = VybSageGreenDark,
            steelBlue = palette.primary,
            deepViolet = palette.secondary,
            subtleSurface = LightSubtleSurface,
            nestedSurface = LightNestedSurface,
            secondaryText = LightTextSecondary,
            chatCanvas = LightChatCanvas,
            incomingBubbleBg = LightSurface,
            incomingBubbleBorder = LightIncomingBubbleBorder,
            senderBubbleBorder = Color(0x40FFFFFF),
            cardElevationDp = 1.dp,
            linkAccent = palette.linkAccent,
            missedAccent = VybErrorLight,
            activeGradientPresetKey = palette.presetKey,
            activeBackgroundPresetKey = if (resolvedHasCustomBg) normalizedBgKey else "default",
            hasCustomBackground = resolvedHasCustomBg,
            accentColors = palette.accentColors,
            senderBubbleColors = palette.senderBubbleColors
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VybTypography,
        shapes = VybShapes
    ) {
        CompositionLocalProvider(
            LocalVybColors provides extendedColors,
            LocalContentColor provides colorScheme.onBackground,
            content = content
        )
    }
}
