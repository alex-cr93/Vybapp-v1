package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.StarBorder
import com.example.ui.components.VybGlassAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BitmapMemoryCache
import com.example.core.formatVoicePlaybackSpeed
import com.example.data.model.ChatMessage
import com.example.data.model.SavedContact
import com.example.ui.components.VoiceNoteWaveform
import com.example.ui.components.VybAvatar
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle

internal enum class RecentMediaFilter(val label: String) {
    ALL("Todos"),
    PHOTOS("Fotos"),
    VIDEOS("Vídeos"),
    AUDIO("Audio"),
    DOCS("Docs")
}

@Composable
internal fun SpotlightQuickActionsCard(
    message: ChatMessage,
    canDeleteForEveryone: Boolean,
    canCopyText: Boolean,
    canForward: Boolean = false,
    isStarred: Boolean = false,
    isPinned: Boolean = false,
    onToggleStar: (() -> Unit)? = null,
    onTogglePin: (() -> Unit)? = null,
    onTranslate: (() -> Unit)? = null,
    onReply: () -> Unit,
    onForward: () -> Unit = {},
    onCopy: () -> Unit,
    onDeleteForMe: () -> Unit,
    onRequestDeleteForEveryone: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val entranceScale = remember(message.id) { Animatable(0.93f) }
    val entranceAlpha = remember(message.id) { Animatable(0f) }
    LaunchedEffect(message.id) {
        entranceAlpha.animateTo(1f, animationSpec = spring(stiffness = Spring.StiffnessMedium))
    }
    LaunchedEffect(message.id) {
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
            alpha = if (vybColors.isDark) 0.94f else 0.96f
        ),
        border = BorderStroke(1.dp, vybColors.glassBorderBrush),
        tonalElevation = 0.dp,
        shadowElevation = if (vybColors.isDark) 14.dp else 10.dp,
        modifier = Modifier
            .widthIn(min = 240.dp, max = 300.dp)
            .graphicsLayer {
                scaleX = entranceScale.value
                scaleY = entranceScale.value
                alpha = entranceAlpha.value
            }
            .testTag("message_floating_menu")
    ) {
        val neutralIconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.86f)
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            FloatingMenuActionRow(
                icon = Icons.AutoMirrored.Filled.Reply,
                title = "Responder",
                subtitle = null,
                tint = neutralIconTint,
                testTag = "menu_action_reply",
                onClick = onReply
            )
            if (canForward) {
                FloatingMenuActionRow(
                    icon = Icons.AutoMirrored.Filled.Forward,
                    title = "Reenviar",
                    subtitle = null,
                    tint = neutralIconTint,
                    testTag = "menu_action_forward",
                    onClick = onForward
                )
            }
            if (canCopyText) {
                FloatingMenuActionRow(
                    icon = Icons.Filled.ContentCopy,
                    title = "Copiar texto",
                    subtitle = null,
                    tint = neutralIconTint,
                    testTag = "menu_action_copy",
                    onClick = onCopy
                )
            }
            if (onTranslate != null) {
                FloatingMenuActionRow(
                    icon = Icons.Filled.Translate,
                    title = "Traducir con IA",
                    subtitle = null,
                    tint = MaterialTheme.colorScheme.primary,
                    testTag = "menu_action_translate",
                    onClick = onTranslate
                )
            }
            if (onTogglePin != null) {
                FloatingMenuActionRow(
                    icon = Icons.Filled.PushPin,
                    title = if (isPinned) "Desfijar mensaje" else "Fijar en el chat",
                    subtitle = null,
                    tint = if (isPinned) MaterialTheme.colorScheme.primary else neutralIconTint,
                    testTag = "menu_action_pin",
                    onClick = onTogglePin
                )
            }
            if (onToggleStar != null) {
                FloatingMenuActionRow(
                    icon = if (isStarred) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    title = if (isStarred) "Quitar de destacados" else "Destacar mensaje",
                    subtitle = null,
                    tint = if (isStarred) Color(0xFFF59E0B) else neutralIconTint,
                    testTag = "menu_action_star",
                    onClick = onToggleStar
                )
            }
            HorizontalDivider(
                thickness = 0.75.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
            )
            FloatingMenuActionRow(
                icon = Icons.Filled.DeleteOutline,
                title = "Eliminar para mí",
                subtitle = "Se oculta solo en este dispositivo",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                testTag = "menu_action_delete_me",
                onClick = onDeleteForMe
            )
            if (canDeleteForEveryone) {
                FloatingMenuActionRow(
                    icon = Icons.Filled.DeleteForever,
                    title = "Eliminar para ambos",
                    subtitle = "Nadie podrá leer el contenido original",
                    tint = MaterialTheme.colorScheme.error,
                    testTag = "menu_action_delete_both",
                    onClick = onRequestDeleteForEveryone
                )
            }
        }
    }
}

@Composable
internal fun FloatingMenuActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(21.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachmentOptionsSheet(
    recentMessages: List<ChatMessage>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onPickPhotos: () -> Unit,
    onPickVideos: () -> Unit,
    onOpenSystemGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onPickMusic: () -> Unit,
    onPickDocument: () -> Unit,
    onShareLocation: () -> Unit,
    onPickContact: () -> Unit,
    onCreatePoll: () -> Unit,
    onSelectRecentMedia: (ChatMessage) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mediaFilter by remember { mutableStateOf(RecentMediaFilter.ALL) }

    fun ChatMessage.isAudioItem(): Boolean {
        if (messageType == "audio") return true
        if (messageType != "document") return false
        val mime = documentMimeType.orEmpty().lowercase()
        val name = documentName.orEmpty().lowercase()
        return mime.startsWith("audio/") ||
            name.endsWith(".mp3") || name.endsWith(".m4a") ||
            name.endsWith(".wav") || name.endsWith(".ogg") ||
            name.endsWith(".aac") || name.endsWith(".flac")
    }

    val recentItems = remember(recentMessages, mediaFilter) {
        recentMessages
            .asReversed()
            .filter { msg ->
                if (msg.deletedForEveryone == true) return@filter false
                val isPhoto = msg.messageType == "media" && msg.mediaType == "image"
                val isVideo = msg.messageType == "media" && msg.mediaType == "video"
                val isAudio = msg.isAudioItem()
                val isDoc = msg.messageType == "document" && !isAudio
                when (mediaFilter) {
                    RecentMediaFilter.ALL -> isPhoto || isVideo || isAudio || isDoc
                    RecentMediaFilter.PHOTOS -> isPhoto
                    RecentMediaFilter.VIDEOS -> isVideo
                    RecentMediaFilter.AUDIO -> isAudio
                    RecentMediaFilter.DOCS -> isDoc
                }
            }
    }

    com.example.ui.components.VybActionBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        showNeonBottomGlow = true,
        modifier = Modifier.testTag("chat_attachment_sheet")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Compartir en VYB",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Elige el tipo de contenido o un archivo reciente",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar panel de compartir",
                            tint = vybColors.secondaryText
                        )
                    }
                }

                if (isBusy) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentTileButton(
                            icon = Icons.Filled.PhotoLibrary,
                            label = "Fotos",
                            tint = Color(0xFF3B82F6),
                            testTag = "attach_photos",
                            onClick = onPickPhotos,
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentTileButton(
                            icon = Icons.Filled.VideoLibrary,
                            label = "Vídeos",
                            tint = Color(0xFF8B5CF6),
                            testTag = "attach_videos",
                            onClick = onPickVideos,
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentTileButton(
                            icon = Icons.Filled.CameraAlt,
                            label = "Cámara",
                            tint = Color(0xFFEC4899),
                            testTag = "attach_camera",
                            onClick = onOpenCamera,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentTileButton(
                            icon = Icons.Filled.MusicNote,
                            label = "Música",
                            tint = Color(0xFFA855F7),
                            testTag = "attach_music",
                            onClick = onPickMusic,
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentTileButton(
                            icon = Icons.Filled.Description,
                            label = "Documentos",
                            tint = Color(0xFF6366F1),
                            testTag = "attach_document",
                            onClick = onPickDocument,
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentTileButton(
                            icon = Icons.Filled.LocationOn,
                            label = "Ubicación",
                            tint = Color(0xFF22C55E),
                            testTag = "attach_location",
                            onClick = onShareLocation,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AttachmentTileButton(
                            icon = Icons.Filled.Contacts,
                            label = "Contactos",
                            tint = Color(0xFF0EA5E9),
                            testTag = "attach_contact",
                            onClick = onPickContact,
                            modifier = Modifier.weight(1f)
                        )
                        AttachmentTileButton(
                            icon = Icons.Filled.Poll,
                            label = "Encuestas",
                            tint = Color(0xFFF59E0B),
                            testTag = "attach_poll",
                            onClick = onCreatePoll,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = vybColors.hairlineBorder.copy(alpha = 0.72f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Archivos recientes",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = onOpenSystemGallery,
                        modifier = Modifier.testTag("attach_full_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PermMedia,
                            contentDescription = null,
                            tint = vybColors.linkAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Galería completa",
                            color = vybColors.linkAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RecentMediaFilter.entries) { f ->
                        val selected = mediaFilter == f
                        val pillShape = RoundedCornerShape(999.dp)
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(pillShape)
                                .clickable { mediaFilter = f }
                                .testTag("recent_filter_${f.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .then(
                                        if (selected) {
                                            Modifier.background(vybColors.accentBrush)
                                        } else {
                                            Modifier
                                                .background(vybColors.glassPillSurface)
                                                .border(
                                                    width = 0.85.dp,
                                                    brush = vybColors.glassBorderBrush,
                                                    shape = pillShape
                                                )
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = f.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else vybColors.secondaryText
                                )
                            }
                        }
                    }
                }

                if (recentItems.isEmpty()) {
                    Surface(
                        onClick = {
                            when (mediaFilter) {
                                RecentMediaFilter.AUDIO -> onPickMusic()
                                RecentMediaFilter.DOCS -> onPickDocument()
                                else -> onOpenSystemGallery()
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = vybColors.glassCardSurface,
                        border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(vybColors.accentBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (mediaFilter) {
                                        RecentMediaFilter.AUDIO -> Icons.Filled.MusicNote
                                        RecentMediaFilter.DOCS -> Icons.Filled.Description
                                        else -> Icons.Filled.PermMedia
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sin archivos recientes (${mediaFilter.label})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = when (mediaFilter) {
                                        RecentMediaFilter.AUDIO -> "Toca para elegir un archivo de música"
                                        RecentMediaFilter.DOCS -> "Toca para seleccionar un documento"
                                        else -> "Toca para explorar fotos y vídeos"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vybColors.secondaryText
                                )
                            }
                        }
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("attach_recent_media_grid")
                    ) {
                        items(recentItems.take(16), key = { it.id }) { itemMsg ->
                            val isAudio = itemMsg.isAudioItem()
                            val isDoc = itemMsg.messageType == "document" && !isAudio
                            if (isAudio || isDoc) {
                                Surface(
                                    onClick = { onSelectRecentMedia(itemMsg) },
                                    shape = RoundedCornerShape(18.dp),
                                    color = vybColors.glassCardSurface,
                                    border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                                    modifier = Modifier
                                        .width(126.dp)
                                        .height(104.dp)
                                        .testTag("recent_media_tile_${itemMsg.id}")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(
                                                    (if (isAudio) Color(0xFFA855F7) else Color(0xFF6366F1))
                                                        .copy(alpha = 0.22f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isAudio) Icons.Filled.MusicNote else Icons.Filled.Description,
                                                contentDescription = null,
                                                tint = if (isAudio) Color(0xFFC084FC) else Color(0xFF818CF8),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = itemMsg.documentName?.ifBlank { null }
                                                    ?: if (itemMsg.messageType == "audio") "Nota de voz" else "Archivo",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isAudio) "Audio" else "Documento",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText
                                            )
                                        }
                                    }
                                }
                            } else {
                                val preview = itemMsg.mediaPreviewData
                                val cachedBmp = remember(preview) {
                                    preview?.let { BitmapMemoryCache.getCached(it, maxDim = 360) }
                                }
                                val thumbBmp by produceState(initialValue = cachedBmp, key1 = preview) {
                                    value = preview?.let { BitmapMemoryCache.decodeDataUriCached(it, maxDim = 360) }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(vybColors.tileSurface)
                                        .border(0.8.dp, vybColors.hairlineBorder, RoundedCornerShape(16.dp))
                                        .clickable { onSelectRecentMedia(itemMsg) }
                                        .testTag("recent_media_tile_${itemMsg.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = thumbBmp
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = itemMsg.text.ifBlank { "Archivo multimedia reciente" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (itemMsg.mediaType == "video") Icons.Filled.PlayCircleFilled else Icons.Filled.PhotoLibrary,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    if (itemMsg.mediaType == "video") {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Vídeo",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AttachmentTileButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val vybColors = LocalVybColors.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        color = vybColors.glassCardSurface,
        border = BorderStroke(
            width = 0.85.dp,
            brush = vybColors.glassBorderBrush
        ),
        modifier = modifier
            .heightIn(min = 96.dp)
            .alpha(if (enabled) 1f else 0.52f)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                tint.copy(alpha = if (vybColors.isDark) 0.95f else 0.90f),
                                tint.copy(alpha = if (vybColors.isDark) 0.68f else 0.72f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(23.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ContactShareDialog(
    contacts: List<SavedContact>,
    onSelectContact: (SavedContact) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    VybGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compartir contacto", fontWeight = FontWeight.Bold) },
        text = {
            if (contacts.isEmpty()) {
                Text(
                    text = "Aún no tienes contactos guardados. Búscalos primero desde el ícono de Contactos en la pantalla principal de Chats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(contacts, key = { it.contactUid }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectContact(contact) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VybAvatar(
                                avatarUrl = contact.avatarUrl,
                                displayName = contact.displayName,
                                size = 40.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "@${contact.username}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vybColors.secondaryText
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
internal fun PollCreateDialog(
    onCreatePoll: (question: String, options: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(listOf("", "")) }
    val validOptions = options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    val isValid = question.trim().isNotBlank() && validOptions.size >= 2

    VybGlassAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva encuesta") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(240) },
                    label = { Text("Pregunta") },
                    placeholder = { Text("Ej. ¿A qué hora nos vemos?") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input")
                )
                options.forEachIndexed { idx, opt ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = opt,
                            onValueChange = { value ->
                                options = options.toMutableList().also { it[idx] = value.take(80) }
                            },
                            label = { Text("Opción ${idx + 1}") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (options.size > 2) {
                            IconButton(
                                onClick = {
                                    options = options.toMutableList().also { it.removeAt(idx) }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Quitar opción")
                            }
                        }
                    }
                }
                if (options.size < 6) {
                    TextButton(
                        onClick = { options = options + "" },
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Agregar opción")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreatePoll(question, validOptions) },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("poll_send_button")
            ) {
                Text("Publicar encuesta", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
internal fun AudioMessageContent(
    seedKey: String,
    isMine: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    durationLabel: String,
    senderAvatarUrl: String? = null,
    senderName: String = "",
    playbackSpeed: Float = 1.0f,
    onCycleSpeed: (() -> Unit)? = null,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit
) {
    val vybColors = LocalVybColors.current
    val contentTint = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val subTint = if (isMine) Color.White.copy(alpha = 0.82f) else vybColors.secondaryText
    val pillColor = if (isMine) Color.White.copy(alpha = 0.22f) else vybColors.linkAccent.copy(alpha = 0.14f)
    val iconTint = if (isMine) Color.White else vybColors.linkAccent
    val inactiveWaveColor = if (isMine) {
        Color.White.copy(alpha = 0.34f)
    } else if (vybColors.isDark) {
        Color.White.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val speedLabel = formatVoicePlaybackSpeed(playbackSpeed)
    val isBoostedSpeed = playbackSpeed > 1.05f
    val idleBadgeBg = if (isMine) Color.White else vybColors.linkAccent
    val playingNeutralBadgeBg = if (vybColors.isDark) {
        MaterialTheme.colorScheme.surface
    } else {
        Color.White
    }
    val badgeBgColor by animateColorAsState(
        targetValue = if (isPlaying) playingNeutralBadgeBg else idleBadgeBg,
        animationSpec = tween(durationMillis = 220),
        label = "voice_avatar_badge_bg"
    )
    val activeWaveGreen = if (vybColors.isDark) vybColors.sageGreen else Color(0xFF10B981)
    val micBadgeIconTint = if (isMine) vybColors.senderBubbleColors.first() else Color.White
    val micBadgeBorder = if (isMine) {
        vybColors.senderBubbleColors.first()
    } else if (vybColors.isDark) {
        Color(0xFF13192A)
    } else {
        Color.White
    }

    Row(
        modifier = Modifier.widthIn(min = 216.dp, max = 268.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePlay,
            enabled = !isLoading,
            modifier = Modifier
                .size(48.dp)
                .testTag("voice_play_button_$seedKey")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(pillColor)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = iconTint,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(17.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar nota de voz" else "Reproducir nota de voz",
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(2.dp))
        Column(modifier = Modifier.weight(1f)) {
            VoiceNoteWaveform(
                seedKey = seedKey,
                progress = progress,
                isPlaying = isPlaying,
                activeBarColor = iconTint,
                inactiveBarColor = inactiveWaveColor,
                onSeek = onSeek,
                barCount = 28,
                touchHeight = 28.dp,
                visualHeight = 19.dp,
                enabled = !isLoading,
                modifier = Modifier.testTag("voice_waveform_$seedKey")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = iconTint.copy(alpha = 0.84f),
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = durationLabel,
                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle).copy(
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp
                    ),
                    color = if (isPlaying) contentTint else subTint,
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        if (onCycleSpeed != null) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onCycleSpeed)
                    .semantics {
                        contentDescription = "Velocidad de nota de voz $speedLabel, tocar para cambiar"
                    }
                    .testTag("voice_speed_button_$seedKey"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        isMine && isBoostedSpeed -> Color.White.copy(alpha = 0.28f)
                        isMine -> Color.White.copy(alpha = 0.16f)
                        isBoostedSpeed -> vybColors.linkAccent.copy(alpha = 0.18f)
                        else -> MaterialTheme.colorScheme.onSurface.copy(
                            alpha = if (vybColors.isDark) 0.10f else 0.07f
                        )
                    },
                    border = BorderStroke(
                        0.75.dp,
                        when {
                            isMine -> Color.White.copy(alpha = if (isBoostedSpeed) 0.45f else 0.22f)
                            isBoostedSpeed -> vybColors.linkAccent.copy(alpha = 0.42f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                        }
                    )
                ) {
                    Text(
                        text = speedLabel,
                        style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle).copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = if (isMine) Color.White else if (isBoostedSpeed) vybColors.linkAccent else contentTint,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .size(40.dp)
                .testTag("voice_sender_avatar_$seedKey"),
            contentAlignment = Alignment.Center
        ) {
            VybAvatar(
                avatarUrl = senderAvatarUrl,
                displayName = senderName.ifBlank { "Usuario" },
                size = 38.dp
            )
            Surface(
                shape = CircleShape,
                color = badgeBgColor,
                border = BorderStroke(1.5.dp, micBadgeBorder),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(17.dp)
                    .testTag("voice_sender_mic_badge_$seedKey")
            ) {
                Crossfade(
                    targetState = isPlaying,
                    animationSpec = tween(durationMillis = 220),
                    label = "voice_avatar_badge_crossfade"
                ) { playing ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playing) {
                            VoiceAvatarPlayingWaveIndicator(
                                barColor = activeWaveGreen,
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = "Reproduciendo nota de voz"
                                    }
                                    .testTag("voice_sender_playing_wave_$seedKey")
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = "Nota de voz",
                                tint = micBadgeIconTint,
                                modifier = Modifier
                                    .size(10.dp)
                                    .testTag("voice_sender_mic_icon_$seedKey")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceAvatarPlayingWaveIndicator(
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "voice_avatar_wave_transition")
    val bar1 by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 410, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_avatar_wave_bar_1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.36f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(130)
        ),
        label = "voice_avatar_wave_bar_2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 450, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(240)
        ),
        label = "voice_avatar_wave_bar_3"
    )

    Canvas(modifier = modifier.size(10.dp)) {
        val strokePx = 1.8.dp.toPx()
        val usableHeight = (size.height - strokePx).coerceAtLeast(1f)
        val centerY = size.height / 2f
        val xPositions = floatArrayOf(size.width * 0.2f, size.width * 0.5f, size.width * 0.8f)
        val levels = floatArrayOf(bar1, bar2, bar3)

        for (i in 0 until 3) {
            val halfBar = (usableHeight * levels[i] * 0.5f).coerceAtLeast(0.6f)
            drawLine(
                color = barColor,
                start = Offset(xPositions[i], centerY - halfBar),
                end = Offset(xPositions[i], centerY + halfBar),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}
