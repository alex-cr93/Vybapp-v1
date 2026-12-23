package com.example.ui.components

import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.emoji2.emojipicker.EmojiPickerView
import com.example.ui.theme.LocalVybColors

/**
 * Deletes the last complete Unicode extended grapheme cluster (including ZWJ sequences,
 * skin-tone modifiers, variation selectors, keycap sequences, tag sequences, combining marks,
 * CRLF pairs, and regional indicator flags) deterministically across all JDK & Android versions.
 */
internal fun deleteLastGraphemeCluster(text: String): String {
    if (text.isEmpty()) return text
    var index = text.length

    // 1. Handle CRLF (\r\n) as a single grapheme cluster
    if (index >= 2 && text[index - 1] == '\n' && text[index - 2] == '\r') {
        return text.substring(0, index - 2)
    }

    val lastCp = Character.codePointBefore(text, index)

    // 2. Handle Regional Indicator flag pairs (e.g., 🇨🇷, 🇺🇸🇨🇷)
    if (isRegionalIndicator(lastCp)) {
        var riStart = index
        var riCount = 0
        while (riStart > 0) {
            val cp = Character.codePointBefore(text, riStart)
            if (isRegionalIndicator(cp)) {
                riStart -= Character.charCount(cp)
                riCount++
            } else {
                break
            }
        }
        val toRemove = if (riCount >= 2 && riCount % 2 == 0) 2 else 1
        var cut = index
        repeat(toRemove) {
            val cp = Character.codePointBefore(text, cut)
            cut -= Character.charCount(cp)
        }
        return text.substring(0, cut)
    }

    // 3. Handle Emoji Tag Sequences (e.g., subdivision flags ending in U+E007F)
    if (lastCp == 0xE007F) {
        index -= Character.charCount(lastCp)
        while (index > 0) {
            val cp = Character.codePointBefore(text, index)
            if (cp in 0xE0020..0xE007E) {
                index -= Character.charCount(cp)
            } else {
                break
            }
        }
        if (index > 0) {
            val baseCp = Character.codePointBefore(text, index)
            index -= Character.charCount(baseCp)
        }
        return text.substring(0, index)
    }

    // 4. Consume trailing extenders/modifiers, base code point, and any preceding ZWJ chain
    while (index > 0) {
        while (index > 0) {
            val cp = Character.codePointBefore(text, index)
            if (isGraphemeExtender(cp)) {
                index -= Character.charCount(cp)
            } else {
                break
            }
        }
        if (index > 0) {
            val baseCp = Character.codePointBefore(text, index)
            index -= Character.charCount(baseCp)
        }
        // If preceded by Zero Width Joiner (U+200D), consume ZWJ and continue walking back
        if (index > 0 && Character.codePointBefore(text, index) == 0x200D) {
            index -= 1 // U+200D is 1 UTF-16 char
        } else {
            break
        }
    }

    return text.substring(0, index.coerceAtLeast(0))
}

private fun isRegionalIndicator(cp: Int): Boolean = cp in 0x1F1E6..0x1F1FF

private fun isGraphemeExtender(cp: Int): Boolean {
    if (cp == 0xFE0E || cp == 0xFE0F || cp == 0x20E3) return true
    if (cp in 0x1F3FB..0x1F3FF) return true // Fitzpatrick skin tone modifiers
    return when (Character.getType(cp)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true
        else -> false
    }
}

/**
 * Keyboard-style bottom panel anchored directly beneath the chat input capsule.
 * Hosts Jetpack's official [EmojiPickerView] providing full standard Unicode emoji coverage
 * organized by official categories, recents, sticky variants, directional & multi-person emoji.
 */
@Composable
fun ChatUnicodeEmojiPanel(
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onSwitchToKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val latestOnEmojiSelected = rememberUpdatedState(onEmojiSelected)
    val panelSurfaceColor = if (vybColors.isDark) {
        MaterialTheme.colorScheme.surfaceContainerLowest
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val panelSurfaceArgb = panelSurfaceColor.toArgb()

    Surface(
        color = panelSurfaceColor,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .testTag("chat_unicode_emoji_panel")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(
                    alpha = if (vybColors.isDark) 0.35f else 0.65f
                )
            )
            // Compact themed utility header: switch back to keyboard + backspace
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onSwitchToKeyboard,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("emoji_panel_keyboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = "Volver al teclado",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(
                        alpha = if (vybColors.isDark) 0.16f else 0.10f
                    ),
                    border = BorderStroke(
                        0.75.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                    )
                ) {
                    Text(
                        text = "Emojis Unicode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onBackspace,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("emoji_panel_backspace_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Borrar último carácter o emoji",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
                    .background(panelSurfaceColor)
            ) {
                AndroidView(
                    factory = { ctx ->
                        val themedContext = ContextThemeWrapper(
                            ctx,
                            if (vybColors.isDark) {
                                androidx.appcompat.R.style.Theme_AppCompat
                            } else {
                                androidx.appcompat.R.style.Theme_AppCompat_Light
                            }
                        )
                        runCatching {
                            EmojiPickerView(themedContext).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                emojiGridColumns = 9
                                setBackgroundColor(panelSurfaceArgb)
                                setOnEmojiPickedListener { emojiViewItem ->
                                    latestOnEmojiSelected.value(emojiViewItem.emoji)
                                }
                            }
                        }.getOrElse {
                            View(themedContext).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(panelSurfaceArgb)
                            }
                        }
                    },
                    update = { view ->
                        view.setBackgroundColor(panelSurfaceArgb)
                        if (view is EmojiPickerView) {
                            view.setOnEmojiPickedListener { emojiViewItem ->
                                latestOnEmojiSelected.value(emojiViewItem.emoji)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("chat_emoji_picker_view")
                )
            }
        }
    }
}
