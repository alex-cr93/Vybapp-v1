package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ChatFolderRecord
import com.example.data.model.Chat
import com.example.data.model.DisappearingDurationOption
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybViolet
import java.util.UUID

/**
 * Sticky pinned message banner at the top of ChatRoomScreen.
 * Tapping jumps and highlights the pinned message in the timeline.
 */
@Composable
fun PinnedMessageBanner(
    senderName: String,
    previewText: String,
    onJumpToMessage: () -> Unit,
    onUnpin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vybColors.glassCardSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, VybElectricBlue.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onJumpToMessage)
            .testTag("pinned_message_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(VybElectricBlue)
            )
            Icon(
                imageVector = Icons.Filled.PushPin,
                contentDescription = null,
                tint = VybElectricBlue,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Mensaje fijado · $senderName",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VybElectricBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onUnpin,
                modifier = Modifier
                    .size(32.dp)
                    .testTag("unpin_message_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Desfijar mensaje",
                    tint = vybColors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * Interactive quoted reply card embedded inside a ChatMessage bubble.
 * Tapping jumps smoothly to the referenced original message.
 */
@Composable
fun StructuredReplyQuoteCard(
    senderName: String,
    previewText: String,
    isFromMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (isFromMe) Color.White else VybElectricBlue
    val bgColor = if (isFromMe) {
        Color.Black.copy(alpha = 0.22f)
    } else {
        VybElectricBlue.copy(alpha = 0.11f)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("structured_reply_quote")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = senderName.ifBlank { "Contacto" },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = if (isFromMe) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * WhatsApp-style Archived chats banner at the top of the Chats inbox.
 */
@Composable
fun ArchivedChatsBannerRow(
    archivedCount: Int,
    showingArchived: Boolean,
    onToggleShowArchived: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (archivedCount <= 0 && !showingArchived) return
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (showingArchived) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else vybColors.glassSurface,
        border = BorderStroke(
            0.9.dp,
            if (showingArchived) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else vybColors.hairlineBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onToggleShowArchived)
            .testTag("archived_chats_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (showingArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (showingArchived) "Viendo archivados · Toca para volver" else "Archivados",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            ) {
                Text(
                    text = archivedCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
    }
}

/**
 * Custom folders strip (Telegram/WhatsApp Lists style) allowing users to filter inbox by custom folders.
 */
@Composable
fun ChatFoldersStrip(
    folders: List<ChatFolderRecord>,
    selectedFolderId: String?,
    onSelectFolder: (String?) -> Unit,
    onCreateFolderClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_folders_strip"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(folders, key = { it.id }) { folder ->
            val selected = selectedFolderId == folder.id
            FilterChip(
                selected = selected,
                onClick = { onSelectFolder(if (selected) null else folder.id) },
                label = {
                    Text(
                        text = "${folder.emoji} ${folder.name} (${folder.chatIds.size})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("chat_folder_chip_${folder.id}")
            )
        }
        item(key = "add_folder_chip") {
            FilterChip(
                selected = false,
                onClick = onCreateFolderClick,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Nueva carpeta") },
                modifier = Modifier.testTag("add_chat_folder_chip")
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateChatFolderSheet(
    availableChats: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSaveFolder: (ChatFolderRecord) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var emoji by remember { mutableStateOf("📁") }
    var selectedChatIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val folderEmojis = listOf("📁", "💼", "👨‍👩‍👧‍👦", "🔥", "🎮", "💸", "⭐", "📚")

    VybActionBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("create_chat_folder_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Crear carpeta de chats",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(folderEmojis) { item ->
                    val chosen = emoji == item
                    Surface(
                        shape = CircleShape,
                        color = if (chosen) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else vybColors.glassSurface,
                        border = BorderStroke(1.dp, if (chosen) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder),
                        modifier = Modifier
                            .size(38.dp)
                            .clickable { emoji = item }
                    ) {
                        Box(contentAlignment = Alignment.Center) { Text(item, fontSize = 17.sp) }
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 24) name = it },
                label = { Text("Nombre de la carpeta") },
                placeholder = { Text("Ej: Trabajo, Familia, VIP") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (availableChats.isNotEmpty()) {
                Text(
                    text = "Selecciona conversaciones (${selectedChatIds.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = vybColors.secondaryText
                )
                availableChats.take(25).forEach { (chatId, title) ->
                    val checked = chatId in selectedChatIds
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedChatIds = if (checked) selectedChatIds - chatId else selectedChatIds + chatId
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Folder,
                                contentDescription = null,
                                tint = if (checked) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (checked) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Seleccionado",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            Button(
                onClick = {
                    onSaveFolder(
                        ChatFolderRecord(
                            id = "folder_${UUID.randomUUID().toString().take(8)}",
                            name = name.trim(),
                            emoji = emoji,
                            chatIds = selectedChatIds
                        )
                    )
                    onDismiss()
                },
                enabled = name.trim().isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar carpeta")
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisappearingMessagesSheet(
    currentDurationSec: Long,
    onDismiss: () -> Unit,
    onSelectOption: (DisappearingDurationOption) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val active = DisappearingDurationOption.fromSeconds(currentDurationSec)

    VybActionBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("disappearing_messages_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = null,
                    tint = VybViolet,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Mensajes temporales",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Los mensajes nuevos desaparecerán automáticamente al vencerse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            DisappearingDurationOption.entries.forEach { option ->
                val isSelected = option == active
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) VybViolet.copy(alpha = 0.16f) else vybColors.glassSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) VybViolet else vybColors.hairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectOption(option)
                            onDismiss()
                        }
                        .testTag("disappearing_opt_${option.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Activo",
                                tint = VybViolet
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupControlsSheet(
    chat: Chat,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSaveControls: (description: String, onlyAdminsCanSend: Boolean, adminUids: List<String>) -> Unit,
    onRegenerateInviteCode: () -> Unit,
    onCopyInviteCode: (String) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isAdmin = chat.isGroupAdmin(currentUserId)
    var description by remember(chat.id, chat.groupDescription) { mutableStateOf(chat.groupDescription.orEmpty()) }
    var onlyAdmins by remember(chat.id, chat.onlyAdminsCanSend) { mutableStateOf(chat.onlyAdminsCanSend) }
    var adminSet by remember(chat.id, chat.adminUids) {
        mutableStateOf((chat.adminUids + chat.createdBy).filter { it.isNotBlank() }.toSet())
    }

    VybActionBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("group_controls_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AdminPanelSettings,
                    contentDescription = null,
                    tint = VybElectricBlue,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Controles del grupo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isAdmin) "Eres administrador de este grupo" else "Solo los administradores pueden editar ajustes",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 300) description = it },
                enabled = isAdmin,
                label = { Text("Descripción del grupo") },
                placeholder = { Text("Reglas, propósito o enlaces útiles del grupo...") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = vybColors.glassSurface,
                border = BorderStroke(0.9.dp, vybColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Modo anuncios (solo admins)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Solo los administradores podrán enviar mensajes en este grupo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                    Switch(
                        checked = onlyAdmins,
                        onCheckedChange = { if (isAdmin) onlyAdmins = it },
                        enabled = isAdmin
                    )
                }
            }

            // Group invite code block
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = vybColors.glassCardSurface,
                border = BorderStroke(1.dp, VybElectricBlue.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Link,
                            contentDescription = null,
                            tint = VybElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Código de invitación del grupo",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    val code = chat.inviteCode?.takeIf { it.isNotBlank() }
                    Text(
                        text = code ?: "Sin código generado todavía",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (code != null) VybElectricBlue else vybColors.secondaryText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (code != null) {
                            OutlinedButton(
                                onClick = { onCopyInviteCode("https://vyb.app/join/$code") },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Copiar enlace")
                            }
                        }
                        if (isAdmin) {
                            OutlinedButton(
                                onClick = onRegenerateInviteCode,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (code != null) "Rotar código" else "Generar código")
                            }
                        }
                    }
                }
            }

            // Admin promotion toggles
            if (isAdmin && chat.participantUids.size > 1) {
                Text(
                    text = "Administradores",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = vybColors.secondaryText
                )
                chat.participantUids.forEach { uid ->
                    val name = chat.participantNames[uid].orEmpty().ifBlank { "Miembro" }
                    val isCreator = uid == chat.createdBy
                    val isMemberAdmin = uid in adminSet || isCreator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when {
                                    isCreator -> "Creador del grupo"
                                    isMemberAdmin -> "Administrador"
                                    else -> "Participante"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMemberAdmin) VybElectricBlue else vybColors.secondaryText
                            )
                        }
                        if (!isCreator) {
                            Switch(
                                checked = isMemberAdmin,
                                onCheckedChange = { promote ->
                                    adminSet = if (promote) adminSet + uid else adminSet - uid
                                }
                            )
                        }
                    }
                }
            }

            if (isAdmin) {
                Button(
                    onClick = {
                        onSaveControls(description.trim(), onlyAdmins, adminSet.toList())
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Guardar cambios del grupo")
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
