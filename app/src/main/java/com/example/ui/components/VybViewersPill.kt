package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.model.PublicUser

/**
 * WhatsApp-style frosted dark bottom-left viewers pill showing up to 3 overlapping circular
 * avatars alongside "Visto por N" (or "Sin vistas" when count == 0).
 * Used consistently in both StoryViewerDialog and EspectroMemoryViewerDialog.
 */
@Composable
fun VybViewersPill(
    viewCount: Int,
    previewViewers: List<PublicUser>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    emptyLabel: String = "Sin vistas aún",
    testTagName: String = "vyb_viewers_pill"
) {
    val pillBackground = Color(0xCC12151C)
    val avatarRingColor = Color(0xFF12151C)
    val maxPreviewAvatars = if (compact) 2 else 3
    val visibleAvatars = previewViewers.take(maxPreviewAvatars)
    val placeholderCount = if (visibleAvatars.isEmpty() && viewCount > 0) {
        viewCount.coerceAtMost(maxPreviewAvatars)
    } else {
        0
    }
    val avatarSize: Dp = 24.dp
    val overlapStep: Dp = 15.dp
    val shownSlots = if (visibleAvatars.isNotEmpty()) visibleAvatars.size else placeholderCount

    if (viewCount <= 0) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = CircleShape,
            color = pillBackground,
            border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.20f)),
            modifier = modifier
                .size(48.dp)
                .testTag(testTagName)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = emptyLabel,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        return
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        color = pillBackground,
        border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 11.dp else 13.dp,
                vertical = 9.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            if (shownSlots > 0) {
                val stackWidth = avatarSize + overlapStep * (shownSlots - 1)
                Box(
                    modifier = Modifier
                        .width(stackWidth)
                        .size(height = avatarSize, width = stackWidth),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (visibleAvatars.isNotEmpty()) {
                        visibleAvatars.forEachIndexed { index, user ->
                            Box(
                                modifier = Modifier
                                    .offset(x = overlapStep * index)
                                    .zIndex((visibleAvatars.size - index).toFloat())
                                    .size(avatarSize)
                                    .clip(CircleShape)
                                    .background(avatarRingColor)
                                    .border(1.8.dp, avatarRingColor, CircleShape)
                                    .padding(1.5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                VybAvatar(
                                    avatarUrl = user.avatarUrl,
                                    displayName = user.displayName.ifBlank { "Usuario VYB" },
                                    size = avatarSize - 3.dp
                                )
                            }
                        }
                    } else {
                        repeat(placeholderCount) { index ->
                            Box(
                                modifier = Modifier
                                    .offset(x = overlapStep * index)
                                    .zIndex((placeholderCount - index).toFloat())
                                    .size(avatarSize)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2B3142))
                                    .border(1.8.dp, avatarRingColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.80f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = if (compact) "$viewCount" else "Visto por $viewCount",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
