package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// VYB Vibe Signature Brand Gradient (Coral Orange -> Magenta Pink -> Violet)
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
val VybSteelBlue = VybVibeMagenta
val VybSteelBlueDeep = VybVibeMagentaDeep
val VybSteelBlueSoft = VybVibeCoral
val VybSlateAccent = VybVibeViolet
val VybMagenta = VybVibeMagenta
val VybPink = VybDangerRed
val MatteSteelBlue = VybVibeMagenta
val MatteSageGreen = VybSageGreen
val MatteAmber = VybMutedAmber

val SinpeEmeraldDark = VybSageGreenDark
val SinpeEmeraldBright = VybSageGreen
val SinpeEmeraldTintLight = VybSageTintLight
val SinpeEmeraldTintDark = VybSageTintDark

// Light Mode Clean Editorial Surfaces & High-Contrast Ink (#F6F7FB canvas, #FFFFFF cards, #111827 ink)
val LightCanvas = Color(0xFFF6F7FB)
val LightChatCanvas = Color(0xFFF2F4F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSubtleSurface = Color(0xFFF8F9FC)
val LightNestedSurface = Color(0xFFEEF0F6)
val LightSurfaceVariant = Color(0xFFE5E8F0)
val LightBorder = Color(0xFFE5E7EB)
val LightIncomingBubbleBorder = Color(0xFFDCE0EA)
val LightTextPrimary = Color(0xFF111827)
val LightTextSecondary = Color(0xFF4B5563)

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
val LightLinkAccent = Color(0xFFD62976)
val DarkLinkAccent = Color(0xFFFF7AA8)

val VybGradientBrush = Brush.linearGradient(
    colors = listOf(VybVibeCoral, VybVibeMagenta, VybVibeViolet)
)

val VybNeonPillBrush = Brush.horizontalGradient(
    colors = listOf(VybVibeCoral, VybVibeMagenta, VybVibeViolet)
)

val VybSenderBubbleBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFE25532), Color(0xFFD42C79), Color(0xFF7C3AED))
)

val VybLikeGradientBrush = Brush.linearGradient(
    colors = listOf(VybVibeCoral, VybVibeMagenta)
)

val VybBadgeGradientBrush = Brush.linearGradient(
    colors = listOf(VybVibeMagenta, VybVibeViolet)
)

// Header & Brand Badge Gradients
val VybBrandCobaltDeep = Color(0xFFD9532F)
val VybBrandCobaltMid = Color(0xFFC92872)
val VybBrandElectricViolet = Color(0xFF7436DE)

val VybFixedBrandHeaderBrush = Brush.linearGradient(
    colors = listOf(VybBrandCobaltDeep, VybBrandCobaltMid, VybBrandElectricViolet)
)

val VybDarkHeaderBackdropBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF111119), Color(0xFF0A0A0F))
)
