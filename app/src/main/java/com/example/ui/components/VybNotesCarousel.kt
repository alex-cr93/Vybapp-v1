package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.PublicUser
import com.example.data.model.VybNote
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybMagenta
import com.example.ui.theme.VybViolet

private val NOTE_MOOD_PRESETS = listOf("✨", "🔥", "🎧", "☕", "🌴", "💻", "🎉", "💭", "🚀", "😎")

private val NOTE_REACTION_PRESETS = listOf(
    "pura_vida" to "🤙 Pura vida",
    "buena_vibra" to "✨ Buena vibra",
    "que_rajado" to "🔥 Qué rajado",
    "que_chiva" to "🎉 Qué chiva",
    "de_una" to "⚡ De una"
)

/**
 * Horizontal Instagram-style 24-hour "Notas VYB" strip placed at the top of the Chats inbox.
 */
@Composable
fun VybNotesStrip(
    currentUser: PublicUser,
    notes: List<VybNote>,
    onClickOwnNote: (VybNote?) -> Unit,
    onClickContactNote: (VybNote) -> Unit,
    modifier: Modifier = Modifier
) {
    val myNote = remember(notes, currentUser.userId) {
        notes.firstOrNull { it.userId == currentUser.userId || it.id == currentUser.userId }
    }
    val contactNotes = remember(notes, currentUser.userId) {
        notes.filter { it.userId != currentUser.userId && it.id != currentUser.userId }
    }

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vyb_notes_strip"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "own_note_slot") {
            VybNoteBubbleItem(
                displayName = "Tu nota",
                avatarUrl = currentUser.avatarUrl,
                note = myNote,
                isOwnSlot = true,
                onClick = { onClickOwnNote(myNote) }
            )
        }
        items(contactNotes, key = { it.userId.ifBlank { it.id } }) { note ->
            VybNoteBubbleItem(
                displayName = note.authorName.substringBefore(' ').ifBlank { note.authorUsername },
                avatarUrl = note.authorAvatarUrl,
                note = note,
                isOwnSlot = false,
                onClick = { onClickContactNote(note) }
            )
        }
    }
}

@Composable
private fun VybNoteBubbleItem(
    displayName: String,
    avatarUrl: String?,
    note: VybNote?,
    isOwnSlot: Boolean,
    onClick: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val hasNote = note != null && note.text.isNotBlank()
    val ringBrush = if (hasNote) {
        Brush.linearGradient(listOf(VybElectricBlue, VybViolet, VybMagenta))
    } else {
        Brush.linearGradient(
            listOf(
                vybColors.glassBorderHighlight,
                vybColors.glassBorderHighlight.copy(alpha = 0.5f)
            )
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag(if (isOwnSlot) "vyb_note_own_bubble" else "vyb_note_bubble_${note?.userId.orEmpty()}")
    ) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = Modifier.height(94.dp)
        ) {
            // Avatar with gradient ring
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .border(2.dp, ringBrush, CircleShape)
                    .padding(3.dp)
            ) {
                VybAvatar(
                    avatarUrl = avatarUrl,
                    displayName = displayName,
                    size = 56.dp
                )
            }

            // Floating speech cloud above avatar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (hasNote) vybColors.glassCardSurface else vybColors.glassSurface,
                border = BorderStroke(
                    width = 0.9.dp,
                    color = if (hasNote) VybViolet.copy(alpha = 0.55f) else vybColors.hairlineBorder
                ),
                shadowElevation = if (hasNote) 4.dp else 1.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(min = 56.dp, max = 84.dp)
                    .offset(y = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (hasNote && note != null) {
                        val headline = buildString {
                            if (!note.moodEmoji.isNullOrBlank()) {
                                append(note.moodEmoji)
                                append(' ')
                            }
                            append(note.text)
                        }
                        Text(
                            text = headline,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (!note.musicTrackLabel.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MusicNote,
                                    contentDescription = null,
                                    tint = VybMagenta,
                                    modifier = Modifier.size(9.dp)
                                )
                                Text(
                                    text = note.musicTrackLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = vybColors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "¿Qué hay?",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Plus badge for own empty note
            if (isOwnSlot && !hasNote) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-6).dp, y = (-2).dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(vybColors.accentBrush)
                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Crear nota VYB",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (hasNote) FontWeight.SemiBold else FontWeight.Normal,
            color = if (hasNote) MaterialTheme.colorScheme.onBackground else vybColors.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybNoteComposerSheet(
    existingNote: VybNote?,
    onDismiss: () -> Unit,
    onPublish: (text: String, moodEmoji: String?, musicTrackLabel: String?) -> Unit,
    onDelete: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember(existingNote) { mutableStateOf(existingNote?.text.orEmpty()) }
    var selectedMood by remember(existingNote) { mutableStateOf(existingNote?.moodEmoji ?: "✨") }
    var musicTrack by remember(existingNote) { mutableStateOf(existingNote?.musicTrackLabel.orEmpty()) }

    VybActionBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("vyb_note_composer_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Tu Nota VYB (24h)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Comparte un pensamiento rápido, estado o canción con tus contactos durante 24 horas.",
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(NOTE_MOOD_PRESETS) { emoji ->
                    val selected = selectedMood == emoji
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else vybColors.glassSurface,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.8.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable { selectedMood = emoji }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 80) text = it },
                label = { Text("¿En qué andas hoy?") },
                placeholder = { Text("Ej: Café en Barrio Escalante ☕") },
                supportingText = { Text("${text.length}/80") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = vybColors.hairlineBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vyb_note_text_input")
            )

            OutlinedTextField(
                value = musicTrack,
                onValueChange = { if (it.length <= 100) musicTrack = it },
                label = { Text("Canción o vibra actual (opcional)") },
                placeholder = { Text("Ej: Mora - Tuyo") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = VybMagenta
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existingNote != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("vyb_note_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Borrar")
                    }
                }
                Button(
                    onClick = {
                        onPublish(
                            text.trim(),
                            selectedMood.takeIf { it.isNotBlank() },
                            musicTrack.trim().takeIf { it.isNotBlank() }
                        )
                        onDismiss()
                    },
                    enabled = text.trim().isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("vyb_note_publish_button")
                ) {
                    Text(if (existingNote != null) "Actualizar nota" else "Publicar nota")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybNoteDetailSheet(
    note: VybNote,
    currentUserId: String,
    onDismiss: () -> Unit,
    onReact: (reactionKey: String) -> Unit,
    onSendDirectReply: (replyText: String) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var replyDraft by remember { mutableStateOf("") }

    VybActionBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("vyb_note_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VybAvatar(
                    avatarUrl = note.authorAvatarUrl,
                    displayName = note.authorName,
                    size = 48.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = note.authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "@${note.authorUsername} · Nota 24h",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vybColors.glassCardSurface,
                border = BorderStroke(1.dp, VybViolet.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = buildString {
                            if (!note.moodEmoji.isNullOrBlank()) {
                                append(note.moodEmoji)
                                append(' ')
                            }
                            append(note.text)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!note.musicTrackLabel.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = VybMagenta,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = note.musicTrackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = VybMagenta
                            )
                        }
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NOTE_REACTION_PRESETS) { (key, label) ->
                    val voters = note.reactions[key].orEmpty()
                    val reacted = currentUserId in voters
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (reacted) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else vybColors.glassSurface,
                        border = BorderStroke(
                            1.dp,
                            if (reacted) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                        ),
                        modifier = Modifier.clickable { onReact(key) }
                    ) {
                        Text(
                            text = if (voters.isNotEmpty()) "$label · ${voters.size}" else label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = replyDraft,
                    onValueChange = { replyDraft = it },
                    placeholder = { Text("Responder a la nota de ${note.authorName.substringBefore(' ')}...") },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val clean = replyDraft.trim()
                        if (clean.isNotEmpty()) {
                            onSendDirectReply("💬 Sobre tu nota \"${note.text.take(40)}\": $clean")
                            onDismiss()
                        }
                    },
                    enabled = replyDraft.trim().isNotEmpty(),
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(vybColors.accentBrush)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar respuesta",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
