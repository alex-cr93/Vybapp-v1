package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Unarchive
import com.example.ui.components.VybGlassAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Chat
import com.example.data.model.PublicUser
import com.example.ui.components.VybActionBottomSheet
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybSheetActionRow
import com.example.ui.components.VybSheetCategoryLabel
import com.example.ui.components.VybSheetSectionDivider
import com.example.ui.components.VybSheetToggleRow
import com.example.ui.theme.LocalVybColors
import com.example.ui.viewmodel.ChatViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListContextMenuSheet(
    chat: Chat,
    chatTitle: String,
    peerAvatar: String?,
    currentUser: PublicUser,
    remainingBuzzes: Int,
    onDismiss: () -> Unit,
    onOpenChat: () -> Unit,
    onSendBuzz: () -> Unit,
    onRequestBlock: () -> Unit,
    onRequestDeleteDirectChat: () -> Unit,
    onRequestLeaveGroup: () -> Unit,
    onRequestDeleteGroup: () -> Unit,
    isPinned: Boolean = false,
    isMuted: Boolean = false,
    isArchived: Boolean = false,
    isLocked: Boolean = false,
    onTogglePin: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onToggleLock: () -> Unit = {}
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isGroup = chat.chatType == "group"
    val isGroupCreator = isGroup && (chat.createdBy.isBlank() || chat.createdBy == currentUser.userId)
    val isBuzzLocked = remainingBuzzes <= 0

    VybActionBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .testTag("chat_context_menu_sheet")
        ) {
            // Contact / Group Header Row (matches Dark Premium + Neon contextual header)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VybAvatar(avatarUrl = peerAvatar, displayName = chatTitle, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chatTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGroup) {
                            "Grupo · ${chat.participantUids.size} participantes"
                        } else {
                            "Opciones de conversación"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            VybSheetSectionDivider()

            VybSheetCategoryLabel(title = "Conversación")

            VybSheetActionRow(
                icon = Icons.AutoMirrored.Filled.Chat,
                label = "Abrir chat",
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("chat_ctx_open"),
                onClick = {
                    onDismiss()
                    onOpenChat()
                }
            )

            VybSheetActionRow(
                icon = if (!isBuzzLocked) Icons.Filled.Bolt else Icons.Filled.Lock,
                label = "Bip",
                subtitle = if (isBuzzLocked) "Bloqueado por hoy" else null,
                iconTint = if (!isBuzzLocked) MaterialTheme.colorScheme.secondary else vybColors.secondaryText,
                enabled = !isBuzzLocked,
                modifier = Modifier.testTag("chat_ctx_buzz"),
                onClick = {
                    onDismiss()
                    onSendBuzz()
                }
            )

            VybSheetSectionDivider()

            VybSheetCategoryLabel(title = "Preferencias")

            VybSheetToggleRow(
                icon = if (isMuted) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive,
                label = "Silenciar notificaciones",
                checked = isMuted,
                onCheckedChange = {
                    onToggleMute()
                },
                modifier = Modifier.testTag("chat_ctx_mute")
            )

            VybSheetActionRow(
                icon = Icons.Filled.PushPin,
                label = if (isPinned) "Desfijar chat" else "Fijar chat",
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("chat_ctx_pin"),
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )

            VybSheetActionRow(
                icon = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                label = if (isArchived) "Desarchivar chat" else "Archivar chat",
                iconTint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.testTag("chat_ctx_archive"),
                onClick = {
                    onDismiss()
                    onToggleArchive()
                }
            )

            VybSheetActionRow(
                icon = Icons.Filled.Lock,
                label = if (isLocked) "Quitar protección del chat" else "Proteger chat con PIN",
                subtitle = if (isLocked) "Volverá a tu bandeja principal" else "Ocúltalo en la bóveda protegida",
                iconTint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("chat_ctx_lock"),
                onClick = {
                    onDismiss()
                    onToggleLock()
                }
            )

            VybSheetSectionDivider()

            VybSheetCategoryLabel(title = "Gestión de la conversación", isDanger = false)

            if (isGroup) {
                VybSheetActionRow(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    label = "Salir del grupo",
                    isDestructive = true,
                    modifier = Modifier.testTag("chat_ctx_leave_group"),
                    onClick = {
                        onDismiss()
                        onRequestLeaveGroup()
                    }
                )
                if (isGroupCreator) {
                    VybSheetActionRow(
                        icon = Icons.Filled.DeleteForever,
                        label = "Eliminar grupo",
                        isDestructive = true,
                        modifier = Modifier.testTag("chat_ctx_delete_group"),
                        onClick = {
                            onDismiss()
                            onRequestDeleteGroup()
                        }
                    )
                }
            } else {
                VybSheetActionRow(
                    icon = Icons.Filled.DeleteOutline,
                    label = "Eliminar chat",
                    isDestructive = true,
                    modifier = Modifier.testTag("chat_ctx_delete"),
                    onClick = {
                        onDismiss()
                        onRequestDeleteDirectChat()
                    }
                )
            }

            VybSheetActionRow(
                icon = Icons.Filled.Block,
                label = "Bloquear usuario",
                isDestructive = true,
                modifier = Modifier.testTag("chat_ctx_block"),
                onClick = {
                    onDismiss()
                    onRequestBlock()
                }
            )

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
fun ChatListBlockContactDialog(
    chat: Chat,
    currentUid: String,
    peerProfiles: Map<String, PublicUser>,
    blockedUids: List<String>,
    onBlockUser: (uid: String, displayName: String) -> Unit,
    onUnblockUser: (uid: String) -> Unit,
    onBlockByIdentifier: (query: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val otherUids = remember(chat, currentUid) {
        chat.participantUids.filter { it != currentUid }
    }
    val directPeerUid = if (chat.chatType == "direct") {
        ChatViewModel.resolvePeerUid(chat, currentUid)
    } else null

    var identifierInput by remember { mutableStateOf("") }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    VybGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Bloquear contacto o número",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (directPeerUid != null) {
                    val peerName = peerProfiles[directPeerUid]?.displayName
                        ?: chat.participantNames[directPeerUid]
                        ?: "Contacto VYB"
                    val isBlocked = directPeerUid in blockedUids
                    OutlinedButton(
                        onClick = {
                            if (isBlocked) {
                                onUnblockUser(directPeerUid)
                            } else {
                                onBlockUser(directPeerUid, peerName)
                            }
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isBlocked) vybColors.sinpeEmerald.copy(alpha = 0.5f)
                            else vybColors.destructiveRed.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_block_direct_peer_button")
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Filled.CheckCircle else Icons.Filled.Block,
                            contentDescription = null,
                            tint = if (isBlocked) vybColors.sinpeEmerald else vybColors.destructiveRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBlocked) "Desbloquear a $peerName" else "Bloquear a $peerName",
                            color = if (isBlocked) vybColors.sinpeEmerald else vybColors.destructiveRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else if (otherUids.isNotEmpty()) {
                    Text(
                        text = "Participantes del grupo:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    otherUids.forEach { uid ->
                        val name = peerProfiles[uid]?.displayName ?: chat.participantNames[uid] ?: "Usuario VYB"
                        val isBlocked = uid in blockedUids
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = vybColors.tileSurface,
                            border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = {
                                        if (isBlocked) onUnblockUser(uid) else onBlockUser(uid, name)
                                    },
                                    modifier = Modifier.testTag("chat_block_group_member_$uid")
                                ) {
                                    Text(
                                        text = if (isBlocked) "Desbloquear" else "Bloquear",
                                        color = if (isBlocked) vybColors.sinpeEmerald else vybColors.destructiveRed,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                Text(
                    text = "También puedes bloquear por @usuario o teléfono +506:",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText
                )
                OutlinedTextField(
                    value = identifierInput,
                    onValueChange = {
                        identifierInput = it
                        feedbackMsg = null
                    },
                    label = { Text("@usuario o +506 8888 8888") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_ctx_block_identifier_input")
                )
                feedbackMsg?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = identifierInput.trim().isNotEmpty() && !isBusy,
                onClick = {
                    isBusy = true
                    onBlockByIdentifier(identifierInput.trim()) { ok, msg ->
                        isBusy = false
                        feedbackMsg = msg
                        if (ok) {
                            onDismiss()
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = vybColors.destructiveRed),
                modifier = Modifier.testTag("chat_ctx_block_identifier_submit")
            ) {
                Text("Bloquear número / @", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = vybColors.secondaryText)
            }
        }
    )
}

