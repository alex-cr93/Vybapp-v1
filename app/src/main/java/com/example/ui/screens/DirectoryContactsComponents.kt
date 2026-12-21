package com.example.ui.screens

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.DirectoryEntry
import com.example.data.model.SavedContact
import com.example.data.repository.UserRepository
import com.example.ui.components.VybAvatar
import com.example.ui.components.formatCostaRicaPhone
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.DevicePhoneContact

internal data class VybDirectoryContactItem(
    val uid: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String?,
    val formattedPhone: String?,
    val rawPhone: String?,
    val canonicalPhoneKey: String?,
    val agendaName: String?,
    val isSavedContact: Boolean,
    val directoryEntry: DirectoryEntry? = null
)

internal data class DirectorySplitResult(
    val onVybContacts: List<VybDirectoryContactItem>,
    val inviteDeviceContacts: List<DevicePhoneContact>
)

internal fun buildDirectorySections(
    savedContacts: List<SavedContact>,
    deviceContacts: List<DevicePhoneContact>,
    matchedByPhoneKey: Map<String, DirectoryEntry>,
    currentUserId: String
): DirectorySplitResult {
    val byUid = linkedMapOf<String, VybDirectoryContactItem>()
    val savedPhoneToUid = mutableMapOf<String, String>()

    // 1. Seed with all saved VYB contacts
    for (c in savedContacts) {
        if (c.contactUid.isBlank() || c.contactUid == currentUserId) continue
        val canonical = UserRepository.extractCanonicalPhoneKey(c.sinpePhone)
        val formatted = formatCostaRicaPhone(c.sinpePhone?.takeIf { it.isNotBlank() })
            ?: c.sinpePhone?.takeIf { it.isNotBlank() }
        byUid[c.contactUid] = VybDirectoryContactItem(
            uid = c.contactUid,
            displayName = c.displayName,
            username = c.username,
            avatarUrl = c.avatarUrl,
            formattedPhone = formatted,
            rawPhone = c.sinpePhone,
            canonicalPhoneKey = canonical,
            agendaName = null,
            isSavedContact = true
        )
        if (canonical != null) {
            savedPhoneToUid[canonical] = c.contactUid
        }
        UserRepository.buildPhoneLookupDigits(c.sinpePhone).forEach { key ->
            savedPhoneToUid.putIfAbsent(key, c.contactUid)
        }
    }

    // 2. Classify every device contact: already on VYB vs invite-only
    val inviteOnly = mutableListOf<DevicePhoneContact>()
    for (device in deviceContacts) {
        val matchedSavedUid = savedPhoneToUid[device.canonicalPhoneKey]
            ?: device.lookupKeys.firstNotNullOfOrNull { savedPhoneToUid[it] }

        if (matchedSavedUid != null) {
            val existing = byUid[matchedSavedUid]
            if (existing != null && existing.agendaName == null) {
                byUid[matchedSavedUid] = existing.copy(
                    agendaName = device.name,
                    formattedPhone = existing.formattedPhone ?: device.displayPhone,
                    rawPhone = existing.rawPhone ?: device.rawPhone,
                    canonicalPhoneKey = existing.canonicalPhoneKey ?: device.canonicalPhoneKey
                )
            }
            continue
        }

        val matchedDirectoryEntry = matchedByPhoneKey[device.canonicalPhoneKey]
            ?: device.lookupKeys.firstNotNullOfOrNull { matchedByPhoneKey[it] }

        if (matchedDirectoryEntry != null) {
            if (matchedDirectoryEntry.uid == currentUserId) {
                continue
            }
            val existing = byUid[matchedDirectoryEntry.uid]
            if (existing == null) {
                byUid[matchedDirectoryEntry.uid] = VybDirectoryContactItem(
                    uid = matchedDirectoryEntry.uid,
                    displayName = matchedDirectoryEntry.displayName.ifBlank { device.name },
                    username = matchedDirectoryEntry.username,
                    avatarUrl = matchedDirectoryEntry.avatarUrl,
                    formattedPhone = device.displayPhone,
                    rawPhone = device.rawPhone,
                    canonicalPhoneKey = device.canonicalPhoneKey,
                    agendaName = device.name,
                    isSavedContact = false,
                    directoryEntry = matchedDirectoryEntry
                )
            } else if (existing.agendaName == null) {
                byUid[matchedDirectoryEntry.uid] = existing.copy(agendaName = device.name)
            }
        } else {
            inviteOnly.add(device)
        }
    }

    val sortedOnVyb = byUid.values.sortedBy { UserRepository.stripAccents(it.displayName) }
    val sortedInvite = inviteOnly.sortedBy { UserRepository.stripAccents(it.name) }
    return DirectorySplitResult(
        onVybContacts = sortedOnVyb,
        inviteDeviceContacts = sortedInvite
    )
}

internal fun filterVybContactsLocal(
    items: List<VybDirectoryContactItem>,
    query: String
): List<VybDirectoryContactItem> {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return items
    return items.filter { item ->
        UserRepository.textMatchesQuery(item.displayName, trimmed) ||
            UserRepository.textMatchesQuery(item.username, trimmed) ||
            UserRepository.textMatchesQuery(item.agendaName, trimmed) ||
            UserRepository.phoneMatchesQuery(
                contactRawPhone = item.rawPhone ?: item.formattedPhone,
                contactCanonicalKey = item.canonicalPhoneKey,
                query = trimmed
            )
    }
}

internal fun filterDeviceContactsLocal(
    items: List<DevicePhoneContact>,
    query: String
): List<DevicePhoneContact> {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return items
    return items.filter { contact ->
        UserRepository.textMatchesQuery(contact.name, trimmed) ||
            UserRepository.phoneMatchesQuery(
                contactRawPhone = contact.rawPhone,
                contactCanonicalKey = contact.canonicalPhoneKey,
                query = trimmed
            )
    }
}

internal fun shareVybInvite(context: Context, contactName: String? = null) {
    val greeting = if (!contactName.isNullOrBlank()) "¡Hola $contactName! " else "¡Hola! "
    val body = "${greeting}Te invito a descargar y unirte a VYB para chatear, hacer llamadas y compartir momentos juntos."
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Únete a VYB")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Invitar a VYB"))
    }
}

@Composable
internal fun DirectorySectionHeader(
    title: String,
    count: Int,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = vybColors.secondaryText
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        ) {
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
internal fun DeviceSyncBannerCard(
    hasPermission: Boolean,
    totalSyncedCount: Int,
    isLoading: Boolean,
    isMatchingDirectory: Boolean,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vybColors.nestedSurface,
        border = BorderStroke(1.dp, vybColors.hairlineBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PhoneAndroid,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasPermission) "Agenda sincronizada" else "Contactos de tu teléfono",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        isLoading -> "Leyendo los números de tu teléfono..."
                        isMatchingDirectory -> "$totalSyncedCount números · Actualizando tu agenda VYB..."
                        hasPermission -> "$totalSyncedCount contactos en tu teléfono"
                        else -> "Conecta tu agenda para agregar automáticamente a quienes ya usan VYB"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = vybColors.secondaryText
                )
            }
            if (hasPermission) {
                FilledTonalButton(
                    onClick = onActionClick,
                    enabled = !isLoading && !isMatchingDirectory,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("directory_sync_phone_contacts_button")
                ) {
                    if (isLoading || isMatchingDirectory) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Actualizar agenda",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isLoading || isMatchingDirectory) "Actualizando" else "Actualizar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            } else {
                FilledTonalButton(
                    onClick = onActionClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("directory_sync_phone_contacts_button")
                ) {
                    Text("Sincronizar", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
internal fun VybRegisteredContactRow(
    item: VybDirectoryContactItem,
    onOpenProfile: () -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val showAgendaSubtitle = !item.agendaName.isNullOrBlank() &&
        UserRepository.stripAccents(item.agendaName) != UserRepository.stripAccents(item.displayName)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenChat)
            .testTag("vyb_contact_row_${item.uid}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VybAvatar(
                avatarUrl = item.avatarUrl,
                displayName = item.displayName,
                size = 44.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        if (item.username.isNotBlank()) {
                            append("@${item.username}")
                        }
                        if (!item.formattedPhone.isNullOrBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(item.formattedPhone)
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showAgendaSubtitle) {
                    Text(
                        text = "En tu agenda: ${item.agendaName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FilledTonalButton(
                onClick = onOpenChat,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("vyb_contact_chat_btn_${item.uid}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Chat,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Chatear", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun DeviceInviteContactRow(
    contact: DevicePhoneContact,
    onInviteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val initial = contact.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vybColors.nestedSurface,
        border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("device_invite_row_${contact.canonicalPhoneKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = contact.displayPhone,
                    style = MaterialTheme.typography.bodySmall.merge(VybMonoTabularStyle),
                    color = vybColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = onInviteClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("device_invite_btn_${contact.canonicalPhoneKey}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Invitar",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
internal fun GlobalDirectoryResultCard(
    entry: DirectoryEntry,
    isAlreadyContact: Boolean,
    onOpenProfile: () -> Unit,
    onSaveContact: () -> Unit,
    onStartChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_directory_result_${entry.uid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenProfile)
            ) {
                VybAvatar(avatarUrl = entry.avatarUrl, displayName = entry.displayName, size = 44.dp)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${entry.username}",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAlreadyContact) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "En agenda",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartChat,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .heightIn(min = 48.dp)
                        .testTag("start_direct_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddComment,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Chatear",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!isAlreadyContact) {
                    OutlinedButton(
                        onClick = onSaveContact,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, vybColors.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("directory_save_contact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun DirectorySearchEmptyCard(
    query: String,
    onSearchByUsername: () -> Unit,
    onInviteToVyb: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = vybColors.nestedSurface,
        border = BorderStroke(1.dp, vybColors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("directory_search_empty_state")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.SearchOff,
                        contentDescription = null,
                        tint = vybColors.secondaryText,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Text(
                text = "No encontramos usuarios con \"$query\"",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "No hubo coincidencias en tus contactos ni en el directorio global de VYB. Prueba buscar por su @usuario exacto o envíale una invitación.",
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSearchByUsername,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("directory_empty_search_username_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AlternateEmail,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Buscar @usuario",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onInviteToVyb,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("directory_empty_invite_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Invitar a VYB",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun DirectoryGlobalErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Reintentar", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
