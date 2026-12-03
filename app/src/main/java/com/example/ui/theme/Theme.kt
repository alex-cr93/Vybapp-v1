package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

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
    val missedAccent: Color
) {
    val electricBlue: Color get() = steelBlue
    val sinpeEmerald: Color get() = sageGreen
    val sinpeContainer: Color get() = sageContainer
    val sinpeOnContainer: Color get() = sageOnContainer
}

val LocalVybColors = staticCompositionLocalOf {
    VybExtendedColors(
        isDark = true,
        hairlineBorder = AmoledBorder,
        sageGreen = VybSageGreen,
        sageContainer = VybSageTintDark,
        sageOnContainer = Color(0xFFB7DEC9),
        steelBlue = VybElectricBlue,
        deepViolet = VybDeepViolet,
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

private val VybLightColorScheme = lightColorScheme(
    primary = VybElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = VybDeepIndigo,
    secondary = VybDeepViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = VybIndigo,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = LightSubtleSurface,
    surfaceContainer = LightNestedSurface,
    surfaceContainerHigh = LightSurfaceVariant,
    surfaceContainerHighest = Color(0xFFDCE3F2),
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = VybErrorLight,
    onError = Color.White
)

private val VybAmoledDarkColorScheme = darkColorScheme(
    primary = VybElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF172759),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = VybDeepViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF2B1A5E),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = VybIndigo,
    onTertiary = Color.White,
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
    outline = AmoledBorder,
    outlineVariant = AmoledBorder,
    error = VybErrorDark,
    onError = Color.White
)

val VybShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VYBTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.AMOLED -> true
    }

    val colorScheme = if (useDark) VybAmoledDarkColorScheme else VybLightColorScheme
    val extendedColors = if (useDark) {
        VybExtendedColors(
            isDark = true,
            hairlineBorder = AmoledBorder,
            sageGreen = VybSageGreen,
            sageContainer = VybSageTintDark,
            sageOnContainer = Color(0xFFB7DEC9),
            steelBlue = VybElectricBlue,
            deepViolet = VybDeepViolet,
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
    } else {
        VybExtendedColors(
            isDark = false,
            hairlineBorder = LightBorder,
            sageGreen = VybSageGreenDark,
            sageContainer = VybSageTintLight,
            sageOnContainer = VybSageGreenDark,
            steelBlue = VybElectricBlue,
            deepViolet = VybDeepViolet,
            subtleSurface = LightSubtleSurface,
            nestedSurface = LightNestedSurface,
            secondaryText = LightTextSecondary,
            chatCanvas = LightChatCanvas,
            incomingBubbleBg = LightSurface,
            incomingBubbleBorder = LightIncomingBubbleBorder,
            senderBubbleBorder = Color(0x3DFFFFFF),
            cardElevationDp = 1.dp,
            linkAccent = LightLinkAccent,
            missedAccent = VybErrorLight
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !useDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(LocalVybColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VybTypography,
            shapes = VybShapes,
            content = content
        )
    }
}
