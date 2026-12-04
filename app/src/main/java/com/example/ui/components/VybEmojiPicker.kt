package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class VybEmojiCategory(
    val label: String,
    val emojis: List<String>
)

private val VYB_EMOJI_CATEGORIES = listOf(
    VybEmojiCategory(
        label = "Populares",
        emojis = listOf(
            "🔥", "❤️", "😂", "🙌", "😍", "🤙", "👏", "✨",
            "🤩", "😎", "🥳", "💯", "🫶", "🙏", "🎉", "💪",
            "😁", "🤣", "🥰", "😮", "😢", "😡", "👀", "⚡"
        )
    ),
    VybEmojiCategory(
        label = "Caras",
        emojis = listOf(
            "😀", "😃", "😄", "😅", "😊", "😉", "😌", "😘",
            "😜", "🤪", "🤔", "🤭", "🤗", "😴", "🤯", "🥹",
            "😬", "🫠", "🫡", "🤠", "😇", "🤫", "🤐", "🥳"
        )
    ),
    VybEmojiCategory(
        label = "Gestos",
        emojis = listOf(
            "👍", "👎", "👌", "✌️", "🤞", "🤟", "🤘", "🤙",
            "👋", "🤝", "👏", "🙌", "🫶", "🙏", "💪", "🫡",
            "👀", "💅", "🎉", "🎊", "🎈", "🏆", "⭐", "🌟"
        )
    ),
    VybEmojiCategory(
        label = "Pura Vida",
        emojis = listOf(
            "🇨🇷", "🌴", "🌊", "☀️", "☕", "🥑", "🌮", "🍕",
            "🍔", "🍦", "🎶", "🎧", "📸", "🎬", "⚽", "🏀",
            "🚗", "✈️", "🏖️", "🌋", "🦥", "🦋", "🌺", "💚"
        )
    )
)

@Composable
fun VybEmojiPickerPanel(
    visible: Boolean,
    onEmojiSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableIntStateOf(0) }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(),
        exit = shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vyb_emoji_picker_panel")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    itemsIndexed(VYB_EMOJI_CATEGORIES) { idx, cat ->
                        val isSelected = selectedCategory == idx
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = idx },
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            label = {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            },
                            modifier = Modifier.heightIn(min = 34.dp)
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val activeEmojis = VYB_EMOJI_CATEGORIES[selectedCategory].emojis
                    items(activeEmojis) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEmojiSelected(emoji) }
                                .testTag("emoji_cell_$emoji"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = emoji,
                                fontSize = 22.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
