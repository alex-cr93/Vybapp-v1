package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// VYB Brand Accent Tokens (Electric Royal Blue -> Indigo, iOS-inspired clean aesthetic)
val VybSkyBlue = Color(0xFF38BDF8)
val VybElectricBlue = Color(0xFF2563EB)
val VybIndigo = Color(0xFF4F46E5)
val VybViolet = Color(0xFF6366F1)
val VybMagenta = Color(0xFFD946EF)
val VybPink = Color(0xFFEC4899)
val VybDeepIndigo = Color(0xFF0A1028)

// SINPE Móvil, Online "Disponible" & Live Location Emerald Tokens
val SinpeEmeraldDark = Color(0xFF059669)
val SinpeEmeraldBright = Color(0xFF10B981)
val SinpeEmeraldTintLight = Color(0xFFECFDF5)
val SinpeEmeraldTintDark = Color(0xFF062E24)

// Light Mode Soft Tonal Surfaces & Hairlines (4-tier separation: Canvas -> Subtle -> White Surface -> Nested Tile)
val LightCanvas = Color(0xFFEEF3FB)
val LightChatCanvas = Color(0xFFE2ECFB)
val LightSurface = Color(0xFFFFFFFF)
val LightSubtleSurface = Color(0xFFF6F9FF)
val LightNestedSurface = Color(0xFFE7EFFC)
val LightSurfaceVariant = Color(0xFFE5EDF9)
val LightBorder = Color(0xFFC0D1EA)
val LightIncomingBubbleBorder = Color(0xFFB3C8E8)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)

// True AMOLED Dark Mode Tonal Surfaces (4-tier separation: #000000 Canvas -> #0B0D12 Subtle -> #111318 Surface -> #181C24 Nested)
val AmoledCanvas = Color(0xFF000000)
val DarkChatCanvas = Color(0xFF000000)
val AmoledSurface = Color(0xFF111318)
val DarkSubtleSurface = Color(0xFF0B0D12)
val DarkNestedSurface = Color(0xFF181C24)
val AmoledSurfaceVariant = Color(0xFF151922)
val AmoledBorder = Color(0xFF1F2430)
val DarkTextPrimary = Color(0xFFFFFFFF)
val DarkTextSecondary = Color(0xFF9CA3AF)

// Status & Contrast-Safe Accent Tokens
val VybErrorLight = Color(0xFFDC2626)
val VybErrorDark = Color(0xFFEF4444) // Soft coral red for missed calls & alerts
val LightLinkAccent = Color(0xFF2563EB)
val DarkLinkAccent = Color(0xFF60A5FA)

val VybGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricBlue, VybIndigo)
)

val VybSenderBubbleBrush = Brush.linearGradient(
    colors = listOf(VybElectricBlue, VybIndigo)
)

val VybLikeGradientBrush = Brush.linearGradient(
    colors = listOf(VybPink, VybIndigo)
)

val VybBadgeGradientBrush = Brush.linearGradient(
    colors = listOf(VybElectricBlue, VybIndigo, VybViolet)
)
