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
import java.text.BreakIterator

/**
 * Deletes the last complete Unicode grapheme cluster (including ZWJ sequences,
 * skin-tone modifiers, and regional indicator flags) without corrupting UTF-16 pairs.
 */
internal fun deleteLastGraphemeCluster(text: String): String {
    if (text.isEmpty()) return text
    val iterator = BreakIterator.getCharacterInstance()
    iterator.setText(text)
    val end = iterator.last()
    val prev = iterator.previous()
    return if (prev != BreakIterator.DONE && prev >= 0 && prev < end) {
        text.substring(0, prev)
    } else {
        text.dropLast(1)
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
