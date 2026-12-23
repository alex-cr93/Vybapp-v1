package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// VYB Signature Solid Brand Accent — Azul Eléctrico Puro (Pure Electric Blue)
val VybElectricPrimary = Color(0xFF2563EB)
val VybElectricDeep = Color(0xFF1D4ED8)
val VybElectricDark = Color(0xFF1E40AF)
val VybElectricLuminous = Color(0xFF60A5FA)

// Legacy Steel Blue Constants (preserved for optional compatibility)
val VybSteelPrimary = Color(0xFF3B82C4)
val VybSteelDeep = Color(0xFF255C96)
val VybSteelDark = Color(0xFF1E4E8C)
val VybSteelLuminous = Color(0xFF7CB4EC)

// Optional / Legacy Crimson & Petrol Constants
val VybCrimson = Color(0xFFD92D42)
val VybCrimsonDeep = Color(0xFFBE123C)
val VybCrimsonDark = Color(0xFF9F1239)
val VybCrimsonLuminous = Color(0xFFFB7185)

// Optional / Legacy Petrol Constants
val VybPetrol = Color(0xFF0D9488)
val VybPetrolDeep = Color(0xFF0F766E)
val VybPetrolDark = Color(0xFF115E59)
val VybPetrolLuminous = Color(0xFF2DD4BF)

// Optional / Legacy Vibe Palette Constants (kept for optional presets & compatibility)
val VybVibeCoral = Color(0xFFFF7A3D)
val VybVibeMagenta = Color(0xFFF43F8E)
val VybVibeViolet = Color(0xFF8B5CF6)
val VybVibeCoralDeep = Color(0xFFE65C26)
val VybVibeMagentaDeep = Color(0xFFD62976)
val VybVibeVioletDeep = Color(0xFF7C3AED)

// Secondary / Optional Electric Blue & Neon Violet Accents
val VybElectricBlue = Color(0xFF3B5BFF)
val VybElectricBlueDeep = Color(0xFF2545E8)
val VybSkyBlue = Color(0xFF538BFF)
val VybIndigo = Color(0xFF5642F5)
val VybDeepViolet = VybVibeVioletDeep
val VybViolet = VybVibeViolet
val VybNeonViolet = VybVibeViolet
val VybDeepIndigo = Color(0xFF141824) // Exact launcher background core

// Subtle Semantic Accents
val VybMutedAmber = Color(0xFFF59E0B)
val VybSoftCoral = Color(0xFFEF4444)
val VybDangerRed = Color(0xFFEF4444)
val VybOnlineGreen = Color(0xFF22C55E)
val VybSageGreenDark = Color(0xFF15803D)
val VybSageGreen = Color(0xFF22C55E)
val VybSageTintLight = Color(0xFFEDF7F0)
val VybSageTintDark = Color(0xFF10281C)

// Backwards-compatible aliases
val VybSteelBlue = VybElectricPrimary
val VybSteelBlueDeep = VybElectricDeep
val VybSteelBlueSoft = VybElectricLuminous
val VybSlateAccent = VybElectricDark
val VybMagenta = VybVibeMagenta
val VybPink = VybDangerRed
val MatteSteelBlue = VybElectricPrimary
val MatteSageGreen = VybSageGreen
val MatteAmber = VybMutedAmber

val SinpeEmeraldDark = VybSageGreenDark
val SinpeEmeraldBright = VybSageGreen
val SinpeEmeraldTintLight = VybSageTintLight
val SinpeEmeraldTintDark = VybSageTintDark

// Light Mode Cool-Tinted Editorial Surfaces & High-Contrast Ink (#F1F5FC canvas, #FAFCFF surface, #0F172A ink)
val LightCanvas = Color(0xFFF1F5FC)
val LightChatCanvas = Color(0xFFEDF2FA)
val LightSurface = Color(0xFFFAFCFF)
val LightSubtleSurface = Color(0xFFF5F8FE)
val LightNestedSurface = Color(0xFFEAF0FA)
val LightSurfaceVariant = Color(0xFFE6EEFA)
val LightBorder = Color(0xFFC8D5EC)
val LightIncomingBubbleBorder = Color(0xFFC8D5EC)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// Dark Mode / AMOLED Obsidian Surfaces (#0A0A0F canvas -> #14141C card -> #1A1A24 elevated)
val AmoledCanvas = Color(0xFF0A0A0F)
val DarkChatCanvas = Color(0xFF000000)
val AmoledSurfaceLowest = Color(0xFF0E0E15)
val DarkSubtleSurface = Color(0xFF12121A)
val AmoledSurface = Color(0xFF14141C)
val DarkNestedSurface = Color(0xFF1A1A24)
val AmoledSurfaceVariant = Color(0xFF232332)
val AmoledBorder = Color(0xFF262634)
val DarkNeonBorder = Color(0xFF35354A)
val DarkTextPrimary = Color(0xFFF8F9FC)
val DarkTextSecondary = Color(0xFF9CA3B8)

// Status & Contrast-Safe Accent Tokens
val VybErrorLight = Color(0xFFDC2626)
val VybErrorDark = VybDangerRed
val LightLinkAccent = VybElectricDeep
val DarkLinkAccent = VybElectricLuminous

val VybGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricPrimary, VybElectricPrimary)
)

val VybNeonPillBrush = Brush.horizontalGradient(
    colors = listOf(VybElectricPrimary, VybElectricPrimary)
)

val VybSenderBubbleBrush = Brush.linearGradient(
    colors = listOf(VybElectricDeep, VybElectricDeep)
)

val VybLikeGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricPrimary, VybElectricDeep)
)

val VybBadgeGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricPrimary, VybElectricDeep)
)

// Header & Brand Badge Solid Electric Blue Tokens
val VybBrandCobaltDeep = VybElectricDeep
val VybBrandCobaltMid = VybElectricPrimary
val VybBrandElectricViolet = VybElectricDark

val VybFixedBrandHeaderBrush = Brush.linearGradient(
    colors = listOf(VybElectricDeep, VybElectricPrimary)
)

val VybDarkHeaderBackdropBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF111119), Color(0xFF0A0A0F))
)
