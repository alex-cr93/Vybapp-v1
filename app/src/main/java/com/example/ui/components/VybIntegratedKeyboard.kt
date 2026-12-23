package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.North
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class VybShiftState {
    OFF,
    SHIFT_ONCE,
    CAPS_LOCK
}

private enum class VybKeyboardLayoutMode {
    LETTERS,
    SYMBOLS,
    ACCENTS
}

private val VYB_NUMBER_ROW = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
private val VYB_LETTERS_ROW_1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
private val VYB_LETTERS_ROW_2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ")
private val VYB_LETTERS_ROW_3 = listOf("z", "x", "c", "v", "b", "n", "m")

private val VYB_SYMBOLS_ROW_1 = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
private val VYB_SYMBOLS_ROW_2 = listOf("*", "\"", "'", ":", ";", "!", "?", "¿", "¡", "%")
private val VYB_SYMBOLS_ROW_3 = listOf("=", "~", "^", "[", "]", "{", "}")

private val VYB_ACCENTS_ROW_1 = listOf("á", "é", "í", "ó", "ú", "ü", "ñ", "€", "£", "₡")
private val VYB_ACCENTS_ROW_2 = listOf("¿", "¡", "«", "»", "°", "•", "·", "|", "\\", "…")
private val VYB_ACCENTS_ROW_3 = listOf("<", ">", "×", "÷", "±", "✓", "★")

/**
 * Modernized dark minimalist VYB integrated keyboard:
 * - Compact top quick-access strip: Emojis | GIFs | Stickers + System Keyboard switch + Dismiss.
 * - Permanent 1–0 number row with clean spacing and rounded graphite keys.
 * - High-contrast action keys: Shift (lower/upper/caps), Backspace (grapheme-safe with hold-to-repeat),
 *   ?123 / ABC / Accents toggle, and Adaptive Enter/Send in VYB electric blue.
 * - Bottom utility bar preserving Keyboard icon (left) and Backspace (right).
 */
@Composable
fun VybIntegratedKeyboard(
    hasDraftText: Boolean,
    onInsertText: (String) -> Unit,
    onBackspace: () -> Unit,
    onEnterOrSend: () -> Unit,
    onOpenMultimediaTab: (VybMultimediaTab) -> Unit,
    onSwitchToSystemKeyboard: () -> Unit,
    onHideKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnBackspace = rememberUpdatedState(onBackspace)

    var shiftState by remember { mutableStateOf(VybShiftState.SHIFT_ONCE) }
    var layoutMode by remember { mutableStateOf(VybKeyboardLayoutMode.LETTERS) }

    // Palette tuned strictly to VYB's obsidian + midnight graphite + electric blue visual language
    val panelBg = if (vybColors.isDark) Color(0xFF090B10) else MaterialTheme.colorScheme.surfaceContainerLow
    val keyBg = if (vybColors.isDark) Color(0xFF1A1E2B) else MaterialTheme.colorScheme.surface
    val numberKeyBg = if (vybColors.isDark) Color(0xFF141824) else MaterialTheme.colorScheme.surfaceContainerHigh
    val actionKeyBg = if (vybColors.isDark) Color(0xFF283044) else MaterialTheme.colorScheme.secondaryContainer
    val keyBorder = if (vybColors.isDark) Color(0xFF2E364D).copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val actionKeyBorder = if (vybColors.isDark) Color(0xFF3E4A68).copy(alpha = 0.78f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val keyTextColor = if (vybColors.isDark) Color(0xFFF3F6FC) else MaterialTheme.colorScheme.onSurface
    val numberTextColor = if (vybColors.isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant
    val actionTextColor = if (vybColors.isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSecondaryContainer
    val primaryBlue = MaterialTheme.colorScheme.primary
    val dividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (vybColors.isDark) 0.28f else 0.55f)

    fun handleCharacterTap(raw: String) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val output = if (layoutMode == VybKeyboardLayoutMode.LETTERS && shiftState != VybShiftState.OFF) {
            raw.uppercase()
        } else {
            raw
        }
        onInsertText(output)
        if (layoutMode == VybKeyboardLayoutMode.LETTERS && shiftState == VybShiftState.SHIFT_ONCE) {
            shiftState = VybShiftState.OFF
        }
    }

    fun handleShiftTap() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        shiftState = when (shiftState) {
            VybShiftState.OFF -> VybShiftState.SHIFT_ONCE
            VybShiftState.SHIFT_ONCE -> VybShiftState.CAPS_LOCK
            VybShiftState.CAPS_LOCK -> VybShiftState.OFF
        }
    }

    val shiftBg by animateColorAsState(
        targetValue = when (shiftState) {
            VybShiftState.OFF -> actionKeyBg
            VybShiftState.SHIFT_ONCE -> primaryBlue.copy(alpha = 0.85f)
            VybShiftState.CAPS_LOCK -> primaryBlue
        },
        animationSpec = tween(140),
        label = "vyb_shift_bg"
    )
    val enterBg by animateColorAsState(
        targetValue = if (hasDraftText) primaryBlue else actionKeyBg,
        animationSpec = tween(160),
        label = "vyb_enter_bg"
    )

    Surface(
        color = panelBg,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("vyb_integrated_keyboard")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.75.dp, color = dividerColor)

            // Compact top quick-access strip: Emojis | GIFs | Stickers + System Keyboard + Hide
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 6.dp)
                    .testTag("vyb_kb_quick_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    QuickAccessPillButton(
                        icon = Icons.Filled.Mood,
                        label = "Emojis",
                        contentDesc = "Abrir emojis",
                        isDark = vybColors.isDark,
                        testTag = "vyb_kb_tab_emojis",
                        onClick = { onOpenMultimediaTab(VybMultimediaTab.EMOJIS) }
                    )
                    QuickAccessPillButton(
                        icon = Icons.Filled.GifBox,
                        label = "GIFs",
                        contentDesc = "Abrir GIFs",
                        isDark = vybColors.isDark,
                        testTag = "vyb_kb_tab_gifs",
                        onClick = { onOpenMultimediaTab(VybMultimediaTab.GIFS) }
                    )
                    QuickAccessPillButton(
                        icon = VybStickerIcon,
                        label = "Stickers",
                        contentDesc = "Abrir stickers",
                        isDark = vybColors.isDark,
                        testTag = "vyb_kb_tab_stickers",
                        onClick = { onOpenMultimediaTab(VybMultimediaTab.STICKERS) }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSwitchToSystemKeyboard,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vyb_kb_system_switch")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Usar teclado del sistema (Gboard / Samsung)",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onHideKeyboard,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("vyb_kb_hide_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardHide,
                            contentDescription = "Ocultar teclado",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Key Rows Container
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 0: Permanent 1–0 number row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("vyb_kb_number_row"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    VYB_NUMBER_ROW.forEach { digit ->
                        VybKeyCap(
                            label = digit,
                            bgColor = numberKeyBg,
                            borderColor = keyBorder.copy(alpha = 0.45f),
                            textColor = numberTextColor,
                            heightDp = 36,
                            fontSizeSp = 15,
                            fontWeight = FontWeight.Medium,
                            testTag = "vyb_kb_key_$digit",
                            contentDesc = "Número $digit",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onInsertText(digit)
                            }
                        )
                    }
                }

                val row1 = when (layoutMode) {
                    VybKeyboardLayoutMode.LETTERS -> VYB_LETTERS_ROW_1
                    VybKeyboardLayoutMode.SYMBOLS -> VYB_SYMBOLS_ROW_1
                    VybKeyboardLayoutMode.ACCENTS -> VYB_ACCENTS_ROW_1
                }
                val row2 = when (layoutMode) {
                    VybKeyboardLayoutMode.LETTERS -> VYB_LETTERS_ROW_2
                    VybKeyboardLayoutMode.SYMBOLS -> VYB_SYMBOLS_ROW_2
                    VybKeyboardLayoutMode.ACCENTS -> VYB_ACCENTS_ROW_2
                }
                val row3 = when (layoutMode) {
                    VybKeyboardLayoutMode.LETTERS -> VYB_LETTERS_ROW_3
                    VybKeyboardLayoutMode.SYMBOLS -> VYB_SYMBOLS_ROW_3
                    VybKeyboardLayoutMode.ACCENTS -> VYB_ACCENTS_ROW_3
                }

                // Row 1
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row1.forEach { ch ->
                        val shown = if (layoutMode == VybKeyboardLayoutMode.LETTERS && shiftState != VybShiftState.OFF) {
                            ch.uppercase()
                        } else ch
                        VybKeyCap(
                            label = shown,
                            bgColor = keyBg,
                            borderColor = keyBorder,
                            textColor = keyTextColor,
                            testTag = "vyb_kb_key_$shown",
                            contentDesc = "Tecla $shown",
                            onClick = { handleCharacterTap(ch) }
                        )
                    }
                }

                // Row 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    row2.forEach { ch ->
                        val shown = if (layoutMode == VybKeyboardLayoutMode.LETTERS && shiftState != VybShiftState.OFF) {
                            ch.uppercase()
                        } else ch
                        VybKeyCap(
                            label = shown,
                            bgColor = keyBg,
                            borderColor = keyBorder,
                            textColor = keyTextColor,
                            testTag = "vyb_kb_key_$shown",
                            contentDesc = "Tecla $shown",
                            onClick = { handleCharacterTap(ch) }
                        )
                    }
                }

                // Row 3: High-contrast Shift / Accents + Letters + High-contrast Backspace
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (layoutMode == VybKeyboardLayoutMode.LETTERS) {
                        val isShiftActive = shiftState != VybShiftState.OFF
                        VybActionKeyCap(
                            weight = 1.45f,
                            bgColor = shiftBg,
                            borderColor = if (isShiftActive) primaryBlue else actionKeyBorder,
                            contentDesc = when (shiftState) {
                                VybShiftState.OFF -> "Activar mayúsculas"
                                VybShiftState.SHIFT_ONCE -> "Bloquear mayúsculas"
                                VybShiftState.CAPS_LOCK -> "Desactivar mayúsculas"
                            },
                            testTag = "vyb_kb_shift",
                            onClick = { handleShiftTap() }
                        ) {
                            Icon(
                                imageVector = if (shiftState == VybShiftState.CAPS_LOCK) {
                                    Icons.Filled.KeyboardCapslock
                                } else {
                                    Icons.Filled.North
                                },
                                contentDescription = null,
                                tint = if (isShiftActive) Color.White else actionTextColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {
                        val nextLabel = if (layoutMode == VybKeyboardLayoutMode.SYMBOLS) "áéí" else "=\\<"
                        VybActionKeyCap(
                            weight = 1.45f,
                            bgColor = actionKeyBg,
                            borderColor = actionKeyBorder,
                            contentDesc = if (layoutMode == VybKeyboardLayoutMode.SYMBOLS) "Ver acentos y símbolos extra" else "Ver símbolos principales",
                            testTag = "vyb_kb_accents_toggle",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                layoutMode = if (layoutMode == VybKeyboardLayoutMode.SYMBOLS) {
                                    VybKeyboardLayoutMode.ACCENTS
                                } else {
                                    VybKeyboardLayoutMode.SYMBOLS
                                }
                            }
                        ) {
                            Text(
                                text = nextLabel,
                                color = actionTextColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    row3.forEach { ch ->
                        val shown = if (layoutMode == VybKeyboardLayoutMode.LETTERS && shiftState != VybShiftState.OFF) {
                            ch.uppercase()
                        } else ch
                        VybKeyCap(
                            label = shown,
                            bgColor = keyBg,
                            borderColor = keyBorder,
                            textColor = keyTextColor,
                            testTag = "vyb_kb_key_$shown",
                            contentDesc = "Tecla $shown",
                            onClick = { handleCharacterTap(ch) }
                        )
                    }

                    // High-contrast Backspace with hold-to-repeat + clickable accessibility
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = actionKeyBg,
                        border = BorderStroke(0.85.dp, actionKeyBorder),
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .weight(1.45f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Borrar",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnBackspace.value()
                                }
                            )
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    val repeatJob = scope.launch {
                                        delay(380L)
                                        while (true) {
                                            latestOnBackspace.value()
                                            delay(65L)
                                        }
                                    }
                                    waitForUpOrCancellation()
                                    repeatJob.cancel()
                                }
                            }
                            .semantics { contentDescription = "Borrar carácter" }
                            .testTag("vyb_kb_backspace")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = null,
                                tint = actionTextColor,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Row 4: ?123 / ABC | Comma | Spacebar | Period | Adaptive Enter / Send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VybActionKeyCap(
                        weight = 1.55f,
                        bgColor = actionKeyBg,
                        borderColor = actionKeyBorder,
                        contentDesc = if (layoutMode == VybKeyboardLayoutMode.LETTERS) "Cambiar a números y símbolos" else "Volver a letras",
                        testTag = "vyb_kb_symbols",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            layoutMode = if (layoutMode == VybKeyboardLayoutMode.LETTERS) {
                                VybKeyboardLayoutMode.SYMBOLS
                            } else {
                                VybKeyboardLayoutMode.LETTERS
                            }
                        }
                    ) {
                        Text(
                            text = if (layoutMode == VybKeyboardLayoutMode.LETTERS) "?123" else "ABC",
                            color = actionTextColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    VybKeyCap(
                        label = ",",
                        bgColor = actionKeyBg.copy(alpha = 0.85f),
                        borderColor = keyBorder,
                        textColor = keyTextColor,
                        weight = 0.85f,
                        testTag = "vyb_kb_key_comma",
                        contentDesc = "Coma",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInsertText(",")
                        }
                    )

                    // Spacebar
                    VybActionKeyCap(
                        weight = 4.2f,
                        bgColor = keyBg,
                        borderColor = keyBorder,
                        contentDesc = "Espacio",
                        testTag = "vyb_kb_space",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInsertText(" ")
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SpaceBar,
                                contentDescription = null,
                                tint = vybColors.secondaryText.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "espacio",
                                style = MaterialTheme.typography.labelMedium,
                                color = vybColors.secondaryText.copy(alpha = 0.8f)
                            )
                        }
                    }

                    VybKeyCap(
                        label = ".",
                        bgColor = actionKeyBg.copy(alpha = 0.85f),
                        borderColor = keyBorder,
                        textColor = keyTextColor,
                        weight = 0.85f,
                        testTag = "vyb_kb_key_period",
                        contentDesc = "Punto",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInsertText(".")
                        }
                    )

                    // Adaptive Enter / Send key
                    VybActionKeyCap(
                        weight = 1.65f,
                        bgColor = enterBg,
                        borderColor = if (hasDraftText) primaryBlue else actionKeyBorder,
                        contentDesc = if (hasDraftText) "Enviar mensaje" else "Salto de línea",
                        testTag = "vyb_kb_enter",
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEnterOrSend()
                        }
                    ) {
                        Icon(
                            imageVector = if (hasDraftText) {
                                Icons.AutoMirrored.Filled.Send
                            } else {
                                Icons.AutoMirrored.Filled.KeyboardReturn
                            },
                            contentDescription = null,
                            tint = if (hasDraftText) Color.White else actionTextColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            HorizontalDivider(thickness = 0.65.dp, color = dividerColor)

            // Bottom utility bar preserving keyboard icon (left) and backspace (right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 6.dp)
                    .testTag("vyb_kb_bottom_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onSwitchToSystemKeyboard,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vyb_kb_bottom_keyboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = "Cambiar a teclado del sistema",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Text(
                    text = "VYB",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.4.sp,
                    color = vybColors.secondaryText.copy(alpha = 0.6f)
                )

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBackspace()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("vyb_kb_bottom_backspace_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Borrar último carácter o emoji",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickAccessPillButton(
    icon: ImageVector,
    label: String,
    contentDesc: String,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val pillBg = if (isDark) Color(0xFF151924) else MaterialTheme.colorScheme.surfaceContainerHigh
    val contentColor = if (isDark) Color(0xFFDCE3F0) else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 3.dp)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag)
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = pillBg,
            tonalElevation = 0.dp,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
            modifier = Modifier.height(32.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun RowScope.VybKeyCap(
    label: String,
    bgColor: Color,
    borderColor: Color,
    textColor: Color,
    testTag: String,
    contentDesc: String,
    weight: Float = 1f,
    heightDp: Int = 44,
    fontSizeSp: Int = 18,
    fontWeight: FontWeight = FontWeight.Medium,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(0.75.dp, borderColor),
        tonalElevation = 0.dp,
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                color = textColor,
                fontSize = fontSizeSp.sp,
                fontWeight = fontWeight,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RowScope.VybActionKeyCap(
    weight: Float,
    bgColor: Color,
    borderColor: Color,
    contentDesc: String,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(0.85.dp, borderColor),
        tonalElevation = 0.dp,
        modifier = Modifier
            .weight(weight)
            .minimumInteractiveComponentSize()
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}
