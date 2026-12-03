package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// VYB Exact App Logo Palette (Royal Electric Blues & Deep Violets over AMOLED — ZERO NEON)
val VybElectricBlue = Color(0xFF2563EB)
val VybElectricBlueDeep = Color(0xFF1D4ED8)
val VybSkyBlue = Color(0xFF3B82F6)
val VybIndigo = Color(0xFF4338CA)
val VybDeepViolet = Color(0xFF6D28D9)
val VybViolet = Color(0xFF5B21B6)
val VybDeepIndigo = Color(0xFF0A1028) // Exact launcher background core

// Subtle Semantic Accents
val VybMutedAmber = Color(0xFFC7A064)
val VybSoftCoral = Color(0xFFE05A5A)
val VybSageGreenDark = Color(0xFF4F7566)
val VybSageGreen = Color(0xFF5FA687)
val VybSageTintLight = Color(0xFFEDF4F1)
val VybSageTintDark = Color(0xFF12231D)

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

// Light Mode Clean Cool Surfaces & Hairlines
val LightCanvas = Color(0xFFF4F6FB)
val LightChatCanvas = Color(0xFFECEFF7)
val LightSurface = Color(0xFFFFFFFF)
val LightSubtleSurface = Color(0xFFF7F8FC)
val LightNestedSurface = Color(0xFFEEF1F9)
val LightSurfaceVariant = Color(0xFFE5EAF5)
val LightBorder = Color(0xFFD2D8E8)
val LightIncomingBubbleBorder = Color(0xFFC7CFE2)
val LightTextPrimary = Color(0xFF0F1320)
val LightTextSecondary = Color(0xFF586075)

// True AMOLED Dark Mode with Material 3 Subtle Blue-Violet Tonal Elevation
// #000000 Canvas -> #0B0E17 Lowest -> #111522 Surface -> #161B2C High -> #1D2338 Highest
val AmoledCanvas = Color(0xFF000000)
val DarkChatCanvas = Color(0xFF000000)
val AmoledSurfaceLowest = Color(0xFF090B12)
val DarkSubtleSurface = Color(0xFF0D101B)
val AmoledSurface = Color(0xFF111522)
val DarkNestedSurface = Color(0xFF161B2C)
val AmoledSurfaceVariant = Color(0xFF1D2338)
val AmoledBorder = Color(0xFF252D45)
val DarkTextPrimary = Color(0xFFF8FAFF)
val DarkTextSecondary = Color(0xFF9AA4BC)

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
