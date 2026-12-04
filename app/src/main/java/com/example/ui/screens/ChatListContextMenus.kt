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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.AlertDialog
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
import com.example.ui.components.VybAvatar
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
    onTogglePin: () -> Unit = {},
    onToggleMute: () -> Unit = {}
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isGroup = chat.chatType == "group"
    val isGroupCreator = isGroup && (chat.createdBy.isBlank() || chat.createdBy == currentUser.userId)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("chat_context_menu_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Clean Contact Header Card (no verified badge)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            ChatContextActionItem(
                icon = Icons.AutoMirrored.Filled.Chat,
                title = "Abrir chat",
                subtitle = "Entrar directamente a la conversación",
                iconTint = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                testTag = "chat_ctx_open",
                onClick = {
                    onDismiss()
                    onOpenChat()
                }
            )

            ChatContextActionItem(
                icon = Icons.Filled.Bolt,
                title = "Enviar un Bip",
                subtitle = if (remainingBuzzes > 0) {
                    "Disponibles hoy: $remainingBuzzes/2"
                } else {
                    "Ya usaste tus 2 bips diarios"
                },
                iconTint = if (remainingBuzzes > 0) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                iconContainerColor = if (remainingBuzzes > 0) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                enabled = remainingBuzzes > 0,
                testTag = "chat_ctx_buzz",
                onClick = {
                    onDismiss()
                    onSendBuzz()
                }
            )

            ChatContextActionItem(
                icon = Icons.Filled.PushPin,
                title = if (isPinned) "Desfijar conversación" else "Fijar conversación",
                subtitle = if (isPinned) {
                    "Volver al orden cronológico normal"
                } else {
                    "Mantener este chat siempre arriba"
                },
                iconTint = MaterialTheme.colorScheme.primary,
                iconContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                testTag = "chat_ctx_pin",
                onClick = {
                    onDismiss()
                    onTogglePin()
                }
            )

            ChatContextActionItem(
                icon = if (isMuted) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                title = if (isMuted) "Activar notificaciones" else "Silenciar",
                subtitle = if (isMuted) {
                    "Volver a recibir avisos de este chat"
                } else {
                    "Silenciar alertas sonoras de esta conversación"
                },
                iconTint = MaterialTheme.colorScheme.tertiary,
                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                testTag = "chat_ctx_mute",
                onClick = {
                    onDismiss()
                    onToggleMute()
                }
            )

            ChatContextActionItem(
                icon = Icons.Filled.Block,
                title = "Bloquear",
                subtitle = if (isGroup) {
                    "Elegir un integrante o bloquear por @usuario / +506"
                } else {
                    "Bloquear contacto o número +506"
                },
                iconTint = MaterialTheme.colorScheme.error,
                iconContainerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                testTag = "chat_ctx_block",
                onClick = {
                    onDismiss()
                    onRequestBlock()
                }
            )

            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                modifier = Modifier.padding(vertical = 2.dp)
            )

            if (isGroup) {
                ChatContextActionItem(
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    title = "Salir del grupo",
                    subtitle = "Dejarás de recibir mensajes y ubicación",
                    iconTint = MaterialTheme.colorScheme.onErrorContainer,
                    iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                    isDestructive = true,
                    testTag = "chat_ctx_leave_group",
                    onClick = {
                        onDismiss()
                        onRequestLeaveGroup()
                    }
                )
                if (isGroupCreator) {
                    ChatContextActionItem(
                        icon = Icons.Filled.DeleteForever,
                        title = "Eliminar grupo",
                        subtitle = "Borra el grupo para todos los integrantes",
                        iconTint = MaterialTheme.colorScheme.onErrorContainer,
                        iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                        isDestructive = true,
                        testTag = "chat_ctx_delete_group",
                        onClick = {
                            onDismiss()
                            onRequestDeleteGroup()
                        }
                    )
                }
            } else {
                ChatContextActionItem(
                    icon = Icons.Filled.DeleteOutline,
                    title = "Eliminar",
                    subtitle = "Eliminar conversación de tu cuenta",
                    iconTint = MaterialTheme.colorScheme.onErrorContainer,
                    iconContainerColor = MaterialTheme.colorScheme.errorContainer,
                    isDestructive = true,
                    testTag = "chat_ctx_delete",
                    onClick = {
                        onDismiss()
                        onRequestDeleteDirectChat()
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ChatContextActionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    iconContainerColor: Color,
    testTag: String,
    enabled: Boolean = true,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val containerColor = if (isDestructive) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (isDestructive) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    }
    val titleColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        isDestructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = if (isDestructive) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(0.75.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconContainerColor,
                modifier = Modifier.size(38.dp)
            ) {
                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = subtitleColor
                )
            }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bloquear contacto o número") },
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("chat_block_direct_peer_button")
                    ) {
                        Icon(
                            imageVector = if (isBlocked) Icons.Filled.CheckCircle else Icons.Filled.Block,
                            contentDescription = null,
                            tint = if (isBlocked) vybColors.sinpeEmerald else MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBlocked) "Desbloquear a $peerName" else "Bloquear a $peerName",
                            color = if (isBlocked) vybColors.sinpeEmerald else MaterialTheme.colorScheme.error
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
                            shape = RoundedCornerShape(12.dp),
                            color = vybColors.nestedSurface,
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
                                        color = if (isBlocked) vybColors.sinpeEmerald else MaterialTheme.colorScheme.error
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
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("chat_ctx_block_identifier_submit")
            ) {
                Text("Bloquear número / @", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
