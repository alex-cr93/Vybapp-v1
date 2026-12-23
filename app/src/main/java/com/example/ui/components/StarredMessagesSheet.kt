package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.StarredMessage
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StarredAmberTint = Color(0xFFF59E0B)

/**
 * Clean frosted-glass bottom sheet displaying cloud-synced starred messages,
 * either filtered for a specific chat or across all chats from Profile/Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarredMessagesSheet(
    title: String,
    subtitle: String?,
    messages: List<StarredMessage>,
    showChatBadge: Boolean,
    onSelectMessage: (StarredMessage) -> Unit,
    onUnstar: (StarredMessage) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val dateFormatter = remember { SimpleDateFormat("d MMM · HH:mm", Locale.forLanguageTag("es-CR")) }

    VybActionBottomSheet(
        onDismissRequest = onDismiss,
        showNeonBottomGlow = false
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .testTag("starred_messages_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = StarredAmberTint,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("starred_messages_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar mensajes destacados",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 16.dp)
                        .testTag("starred_messages_empty"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onSurface.copy(
                            alpha = if (vybColors.isDark) 0.08f else 0.06f
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.StarOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = "Sin mensajes destacados",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Mantén presionado cualquier mensaje en un chat y elige Destacar mensaje para guardarlo aquí.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(
                        items = messages,
                        key = { it.messageId.ifBlank { it.id } }
                    ) { item ->
                        val dateLabel = remember(item.messageCreatedAtMs, item.starredAt) {
                            val millis = item.messageCreatedAtMs
                                .takeIf { it > 0L }
                                ?: item.starredAt?.toDate()?.time
                                ?: 0L
                            if (millis > 0L) dateFormatter.format(Date(millis)) else ""
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(
                                alpha = if (vybColors.isDark) 0.64f else 0.80f
                            ),
                            border = BorderStroke(
                                0.85.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(
                                    alpha = if (vybColors.isDark) 0.36f else 0.55f
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectMessage(item) }
                                .testTag("starred_message_item_${item.messageId.ifBlank { item.id }}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.senderName.ifBlank { "Usuario" },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (showChatBadge && item.chatTitle.isNotBlank()) {
                                            Text(
                                                text = "· ${item.chatTitle}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.previewText.ifBlank { "Mensaje" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (dateLabel.isNotBlank()) {
                                        Text(
                                            text = dateLabel,
                                            style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                            color = vybColors.secondaryText
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onUnstar(item) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("starred_message_remove_${item.messageId.ifBlank { item.id }}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Quitar mensaje de destacados",
                                        tint = StarredAmberTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier
                                        .padding(end = 6.dp)
                                        .size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
