package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// VYB Exact App Logo Palette (Electric Blues & Deep Violets over Matte AMOLED — ZERO NEON)
val VybElectricBlue = Color(0xFF2563EB)
val VybElectricBlueDeep = Color(0xFF1D4ED8)
val VybSkyBlue = Color(0xFF3B82F6)
val VybIndigo = Color(0xFF4338CA)
val VybDeepViolet = Color(0xFF6D28D9)
val VybViolet = Color(0xFF5B21B6)
val VybDeepIndigo = Color(0xFF0A1028) // Exact launcher background core

// Subtle Semantic Accents
val VybMutedAmber = Color(0xFFC29B61)
val VybSoftCoral = Color(0xFFE05A5A)
val VybSageGreenDark = Color(0xFF4F7566)
val VybSageGreen = Color(0xFF6B9080)
val VybSageTintLight = Color(0xFFEDF4F1)
val VybSageTintDark = Color(0xFF15221D)

// Backwards-compatible aliases mapped strictly to Logo Electric Blue & Deep Violet
val VybSteelBlue = VybElectricBlue
val VybSteelBlueDeep = VybElectricBlueDeep
val VybSteelBlueSoft = VybSkyBlue
val VybSlateAccent = VybDeepViolet
val VybMagenta = VybDeepViolet
val VybPink = VybSoftCoral
val MatteSteelBlue = VybElectricBlue
val MatteSageGreen = VybSageGreen
val MatteAmber = VybMutedAmber

val SinpeEmeraldDark = VybSageGreenDark
val SinpeEmeraldBright = VybSageGreen
val SinpeEmeraldTintLight = VybSageTintLight
val SinpeEmeraldTintDark = VybSageTintDark

// Light Mode Clean Matte Surfaces & Hairlines
val LightCanvas = Color(0xFFF3F4F6)
val LightChatCanvas = Color(0xFFECEEF2)
val LightSurface = Color(0xFFFFFFFF)
val LightSubtleSurface = Color(0xFFF8F9FB)
val LightNestedSurface = Color(0xFFEDF0F5)
val LightSurfaceVariant = Color(0xFFE6EAF0)
val LightBorder = Color(0xFFD2D7E0)
val LightIncomingBubbleBorder = Color(0xFFC8CFD9)
val LightTextPrimary = Color(0xFF111318)
val LightTextSecondary = Color(0xFF5B6270)

// True AMOLED Dark Mode Matte Charcoal Surfaces (#000000 Canvas -> #141414 Card -> #181A1F Nested -> #262930 Border)
val AmoledCanvas = Color(0xFF000000)
val DarkChatCanvas = Color(0xFF000000)
val AmoledSurface = Color(0xFF141414)
val DarkSubtleSurface = Color(0xFF0D0E11)
val DarkNestedSurface = Color(0xFF181A1F)
val AmoledSurfaceVariant = Color(0xFF181A1F)
val AmoledBorder = Color(0xFF262930)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFF9CA3AF)

// Status & Contrast-Safe Accent Tokens
val VybErrorLight = Color(0xFFC94A4A)
val VybErrorDark = VybSoftCoral
val LightLinkAccent = VybElectricBlue
val DarkLinkAccent = Color(0xFF60A5FA)

val VybGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricBlue, VybDeepViolet)
)

val VybSenderBubbleBrush = Brush.linearGradient(
    colors = listOf(VybElectricBlue, VybIndigo, VybDeepViolet)
)

val VybLikeGradientBrush = Brush.linearGradient(
    colors = listOf(VybSoftCoral, Color(0xFFC94A4A))
)

val VybBadgeGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricBlue, VybViolet)
)
