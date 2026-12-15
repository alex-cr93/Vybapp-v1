package com.example.ui.screens

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.core.LocationHelper
import com.example.core.MediaUtils
import com.example.core.PermissionDenialBottomSheet
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import com.example.core.ResolvedMediaInfo
import com.example.data.model.PublicUser
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybIndigo
import com.example.ui.theme.VybSageGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun extractActiveMentionToken(text: String): String? {
    val match = Regex("(?:^|\\s)@([a-zA-Z0-9._]{0,30})$").find(text) ?: return null
    return match.groupValues[1]
}

internal fun applyMentionSelection(text: String, username: String): String {
    val cleanUser = username.trim().removePrefix("@")
    if (cleanUser.isBlank()) return text
    return text.replace(Regex("(^|\\s)@[a-zA-Z0-9._]{0,30}$"), "$1@$cleanUser ")
}

internal fun extractInlineHashtagsCsv(text: String): String =
    Regex("#([\\p{L}\\p{N}_]{2,30})")
        .findAll(text)
        .map { it.groupValues[1].lowercase() }
        .distinct()
        .take(8)
        .joinToString(",")

private fun hasAnyLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

/**
 * Google Play-compliant quick-pick strip loader:
 * Uses zero broad storage permissions — combines recently picked URIs, app-private camera
 * captures in cacheDir, and (on Android 10+) app-owned MediaStore entries.
 */
private suspend fun loadPlayCompliantQuickMediaUris(
    context: Context,
    recentSavedUris: List<String>
): List<Uri> = withContext(Dispatchers.IO) {
    val result = linkedSetOf<Uri>()

    recentSavedUris.forEach { raw ->
        runCatching {
            val uri = Uri.parse(raw)
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use {
                result.add(uri)
            }
        }
    }

    runCatching {
        val authority = "${context.packageName}.fileprovider"
        context.cacheDir.listFiles()
            ?.filter { file ->
                file.isFile && file.length() > 0L && (
                    file.name.startsWith("vyb_camera_") ||
                        file.extension.lowercase() in setOf("jpg", "jpeg", "png", "webp")
                    )
            }
            ?.sortedByDescending { it.lastModified() }
            ?.take(8)
            ?.forEach { file ->
                runCatching {
                    result.add(FileProvider.getUriForFile(context, authority, file))
                }
            }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching {
            val projection = arrayOf(MediaStore.Images.Media._ID)
            val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                var count = 0
                while (cursor.moveToNext() && count < 10) {
                    val id = cursor.getLong(idCol)
                    result.add(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id))
                    count++
                }
            }
        }
    }

    result.take(12).toList()
}

@Composable
internal fun ComposerExpandableMediaDrawer(
    recentSavedUris: List<String>,
    selectedUri: Uri?,
    isBusy: Boolean,
    onSelectUri: (Uri) -> Unit,
    onOpenPhotoPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    var expanded by remember { mutableStateOf(false) }
    val quickUris by produceState<List<Uri>>(
        initialValue = emptyList(),
        key1 = recentSavedUris
    ) {
        value = loadPlayCompliantQuickMediaUris(context, recentSavedUris)
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (dragAmount < -18f) expanded = true
                    else if (dragAmount > 18f) expanded = false
                }
            }
            .testTag("composer_expandable_media_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tactile drag handle + expandable header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isBusy) { expanded = !expanded }
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Fotos recientes",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                            contentDescription = if (expanded) "Contraer fotos recientes" else "Desplegar más fotos",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    TextButton(
                        onClick = onOpenPhotoPicker,
                        enabled = !isBusy,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("composer_drawer_photo_picker_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Ver toda la galería",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (expanded) {
                if (quickUris.isNotEmpty()) {
                    val rows = remember(quickUris) { quickUris.chunked(4) }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowUris ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowUris.forEach { uri ->
                                    QuickMediaThumbnailTile(
                                        uri = uri,
                                        isSelected = selectedUri?.toString() == uri.toString(),
                                        enabled = !isBusy,
                                        onClick = { onSelectUri(uri) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                }
                                repeat(4 - rowUris.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                FilledTonalButton(
                    onClick = onOpenPhotoPicker,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("composer_drawer_open_full_picker")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PermMedia,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Explorar todas las fotos y videos",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("composer_quick_media_strip")
                ) {
                    items(items = quickUris, key = { it.toString() }) { uri ->
                        QuickMediaThumbnailTile(
                            uri = uri,
                            isSelected = selectedUri?.toString() == uri.toString(),
                            enabled = !isBusy,
                            onClick = { onSelectUri(uri) }
                        )
                    }
                    item(key = "quick_tile_more_photos") {
                        QuickMediaActionTile(
                            icon = Icons.Filled.AddPhotoAlternate,
                            label = "Más fotos",
                            tint = MaterialTheme.colorScheme.primary,
                            enabled = !isBusy,
                            onClick = onOpenPhotoPicker
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMediaActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vybColors.nestedSurface,
        border = BorderStroke(1.dp, vybColors.hairlineBorder),
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickMediaThumbnailTile(
    uri: Uri,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.size(72.dp)
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val previewBmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = uri) {
        value = MediaUtils.loadComposerPreviewBitmap(context, uri)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(vybColors.nestedSurface)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val bmp = previewBmp
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Foto reciente",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Filled.PermMedia,
                contentDescription = "Archivo reciente",
                tint = vybColors.secondaryText,
                modifier = Modifier.size(22.dp)
            )
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Seleccionado",
                    tint = Color.White,
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

@Composable
internal fun ComposerMediaActionPills(
    enabled: Boolean,
    onGalleryClick: () -> Unit,
    onCameraClick: () -> Unit,
    onFilesClick: () -> Unit,
    galleryTestTag: String = "post_picker_gallery_button",
    cameraTestTag: String = "post_picker_camera_button",
    filesTestTag: String = "post_picker_files_button"
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        StyledMediaActionPill(
            icon = Icons.Filled.PermMedia,
            label = "Galería",
            accent = MaterialTheme.colorScheme.primary,
            enabled = enabled,
            onClick = onGalleryClick,
            modifier = Modifier
                .weight(1f)
                .testTag(galleryTestTag)
        )
        StyledMediaActionPill(
            icon = Icons.Filled.CameraAlt,
            label = "Cámara",
            accent = MaterialTheme.colorScheme.secondary,
            enabled = enabled,
            onClick = onCameraClick,
            modifier = Modifier
                .weight(1f)
                .testTag(cameraTestTag)
        )
        StyledMediaActionPill(
            icon = Icons.Filled.FolderOpen,
            label = "Archivos",
            accent = VybSageGreen,
            enabled = enabled,
            onClick = onFilesClick,
            modifier = Modifier
                .weight(1f)
                .testTag(filesTestTag)
        )
    }
}

@Composable
private fun StyledMediaActionPill(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = vybColors.nestedSurface,
        border = BorderStroke(1.dp, vybColors.hairlineBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ComposerGpsLocationPill(
    locationLabel: String,
    isDetecting: Boolean,
    isEditing: Boolean,
    enabled: Boolean,
    onLocationChange: (String) -> Unit,
    onToggleEdit: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onDetectGps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current

    Column(modifier = modifier.fillMaxWidth()) {
        if (isEditing) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = locationLabel,
                    onValueChange = { onLocationChange(it.take(100)) },
                    label = { Text("Ubicación") },
                    placeholder = { Text("Ej. Cartago, Costa Rica") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = vybColors.sageGreen
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("composer_location_edit_input")
                )
                IconButton(
                    onClick = { onToggleEdit(false) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Guardar ubicación",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        } else if (isDetecting) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(1.dp, vybColors.hairlineBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = vybColors.sageGreen
                    )
                    Text(
                        text = "Detectando ubicación por GPS...",
                        style = MaterialTheme.typography.labelMedium,
                        color = vybColors.secondaryText
                    )
                }
            }
        } else if (locationLabel.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vybColors.sageGreen.copy(alpha = if (vybColors.isDark) 0.14f else 0.10f),
                border = BorderStroke(1.dp, vybColors.sageGreen.copy(alpha = 0.35f)),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("composer_location_pill")
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(enabled = enabled) { onToggleEdit(true) }
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = vybColors.sageGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = locationLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar ubicación",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = onRemove,
                        enabled = enabled,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("composer_location_remove")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Quitar ubicación",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(enabled = enabled, onClick = onDetectGps)
                    .testTag("composer_detect_gps_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = null,
                        tint = vybColors.sageGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Detectar ubicación GPS",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
internal fun SelectedMediaPreviewCard(
    uri: Uri,
    isBusy: Boolean,
    onRemove: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val mediaInfo by produceState<ResolvedMediaInfo?>(initialValue = null, key1 = uri) {
        value = MediaUtils.inspectMediaUri(context, uri)
    }
    val previewBmp by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = uri) {
        value = MediaUtils.loadComposerPreviewBitmap(context, uri)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = vybColors.nestedSurface),
        border = BorderStroke(1.dp, vybColors.hairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val bmp = previewBmp
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Vista previa seleccionada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = if (mediaInfo?.isVideo == true) Icons.Filled.Videocam else Icons.Filled.PermMedia,
                        contentDescription = null,
                        tint = vybColors.linkAccent
                    )
                }
                if (mediaInfo?.isVideo == true) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mediaInfo?.displayName ?: "Archivo listo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val info = mediaInfo
                val subtitle = buildString {
                    append(if (info?.isVideo == true) "Video (se optimizará a MP4 HD)" else "Imagen")
                    if (info != null && info.sizeBytes > 0L) {
                        append(" · ")
                        append(MediaUtils.formatByteSize(info.sizeBytes))
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isBusy) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Quitar archivo",
                        tint = vybColors.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
internal fun InlineModalErrorBanner(
    error: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = !error.isNullOrBlank()) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar error",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreatePostBottomSheet(
    defaultLocation: String,
    recentMediaUris: List<String>,
    mentionCandidates: List<PublicUser> = emptyList(),
    uploadProgress: Float?,
    uploadStageLabel: String?,
    publishError: String?,
    onClearError: () -> Unit,
    onRememberMediaUri: (Uri) -> Unit,
    onDismiss: () -> Unit,
    onPublish: (text: String, tagsRaw: String, mediaUri: Uri?, locationLabel: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationHelper = remember(context) { LocationHelper(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var text by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var showCameraChoice by remember { mutableStateOf(false) }
    var pendingCaptureVideo by remember { mutableStateOf(false) }

    val activeMentionToken = remember(text) { extractActiveMentionToken(text) }
    val filteredMentionCandidates = remember(activeMentionToken, mentionCandidates) {
        val token = activeMentionToken ?: return@remember emptyList()
        mentionCandidates
            .filter { it.username.isNotBlank() }
            .distinctBy { it.username.lowercase() }
            .filter { user ->
                token.isBlank() ||
                    user.username.contains(token, ignoreCase = true) ||
                    user.displayName.contains(token, ignoreCase = true)
            }
            .take(8)
    }

    var locationLabel by remember { mutableStateOf(defaultLocation) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var isEditingLocation by remember { mutableStateOf(false) }
    var userClearedLocation by remember { mutableStateOf(false) }

    fun fetchGpsLocation() {
        if (!hasAnyLocationPermission(context)) return
        scope.launch {
            isDetectingGps = true
            val res = locationHelper.fetchPrivateLocation()
            isDetectingGps = false
            res.onSuccess { info ->
                if (!userClearedLocation && info.areaLabel.isNotBlank()) {
                    locationLabel = info.areaLabel
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (hasAnyLocationPermission(context)) {
            fetchGpsLocation()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            userClearedLocation = false
            fetchGpsLocation()
        } else {
            isEditingLocation = true
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onClearError()
            selectedUri = uri
            onRememberMediaUri(uri)
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onClearError()
            selectedUri = uri
            onRememberMediaUri(uri)
        }
    }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok) {
            onClearError()
            selectedUri = tempCameraUri
            tempCameraUri?.let(onRememberMediaUri)
        }
    }

    val captureVideo = rememberLauncherForActivityResult(
        ActivityResultContracts.CaptureVideo()
    ) { ok ->
        if (ok) {
            onClearError()
            selectedUri = tempCameraUri
            tempCameraUri?.let(onRememberMediaUri)
        }
    }

    var showCameraDenialSheet by remember { mutableStateOf(false) }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { PermissionHelper.recordGranted(context, Manifest.permission.CAMERA) }
            if (pendingCaptureVideo) {
                val uri = MediaUtils.createTempCameraVideoUri(context)
                tempCameraUri = uri
                captureVideo.launch(uri)
            } else {
                val uri = MediaUtils.createTempCameraUri(context)
                tempCameraUri = uri
                takePicture.launch(uri)
            }
        } else {
            scope.launch {
                if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, Manifest.permission.CAMERA)) {
                    showCameraDenialSheet = true
                } else {
                    Toast.makeText(context, "Activa el permiso de cámara para capturar.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showCameraDenialSheet) {
        PermissionDenialBottomSheet(
            feature = PermissionFeature.CAMERA,
            onDismiss = { showCameraDenialSheet = false },
            onOpenSettings = {
                showCameraDenialSheet = false
                PermissionHelper.openAppSettings(context)
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (uploadProgress == null) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Nueva publicación",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { if (uploadProgress == null) onDismiss() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                    }
                }

                Spacer(Modifier.height(8.dp))

                ComposerGpsLocationPill(
                    locationLabel = locationLabel,
                    isDetecting = isDetectingGps,
                    isEditing = isEditingLocation,
                    enabled = uploadProgress == null,
                    onLocationChange = { locationLabel = it },
                    onToggleEdit = { isEditingLocation = it },
                    onRemove = {
                        userClearedLocation = true
                        locationLabel = ""
                        isEditingLocation = false
                    },
                    onDetectGps = {
                        userClearedLocation = false
                        if (hasAnyLocationPermission(context)) {
                            fetchGpsLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        onClearError()
                        text = it.take(2000)
                    },
                    label = { Text("¿Qué quieres compartir?") },
                    placeholder = { Text("Escribe algo... usa @ para mencionar amigos") },
                    minLines = 3,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_composer_text_input")
                )

                AnimatedVisibility(
                    visible = activeMentionToken != null && filteredMentionCandidates.isNotEmpty(),
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .testTag("post_mention_suggestions_bar")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AlternateEmail,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Mencionar personas",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    items = filteredMentionCandidates,
                                    key = { it.userId.ifBlank { it.username } }
                                ) { candidate ->
                                    Surface(
                                        onClick = {
                                            text = applyMentionSelection(text, candidate.username)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .heightIn(min = 40.dp)
                                            .testTag("mention_chip_${candidate.username}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            VybAvatar(
                                                avatarUrl = candidate.avatarUrl,
                                                displayName = candidate.displayName,
                                                size = 24.dp
                                            )
                                            Column {
                                                Text(
                                                    text = candidate.displayName.ifBlank { candidate.username },
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "@${candidate.username}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Top quick actions: Galería, Cámara, Archivos
                ComposerMediaActionPills(
                    enabled = uploadProgress == null,
                    onGalleryClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    onCameraClick = { showCameraChoice = true },
                    onFilesClick = { documentPicker.launch(arrayOf("image/*", "video/*")) }
                )

                if (selectedUri != null) {
                    Spacer(Modifier.height(12.dp))
                    SelectedMediaPreviewCard(
                        uri = selectedUri!!,
                        isBusy = uploadProgress != null,
                        onRemove = {
                            onClearError()
                            selectedUri = null
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Bottom expandable recent photos drawer (zero-permission Photo Picker)
                ComposerExpandableMediaDrawer(
                    recentSavedUris = recentMediaUris,
                    selectedUri = selectedUri,
                    isBusy = uploadProgress != null,
                    onSelectUri = { uri ->
                        onClearError()
                        selectedUri = uri
                    },
                    onOpenPhotoPicker = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                )

                InlineModalErrorBanner(error = publishError, onDismiss = onClearError)

                if (uploadProgress != null) {
                    Spacer(Modifier.height(12.dp))
                    if (!uploadStageLabel.isNullOrBlank()) {
                        Text(
                            text = uploadStageLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = uploadProgress == null,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    VybPrimaryGradientButton(
                        text = "Publicar",
                        enabled = (text.isNotBlank() || selectedUri != null) && uploadProgress == null,
                        isLoading = uploadProgress != null,
                        onClick = {
                            onPublish(
                                text,
                                extractInlineHashtagsCsv(text),
                                selectedUri,
                                locationLabel.trim().takeIf { it.isNotBlank() }
                            )
                        },
                        modifier = Modifier
                            .width(146.dp)
                            .testTag("post_publish_button")
                    )
                }
            }
        }
    }

    if (showCameraChoice) {
        AlertDialog(
            onDismissRequest = { showCameraChoice = false },
            title = { Text("Capturar con cámara") },
            text = { Text("Elige si deseas tomar una fotografía o grabar un video.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCameraChoice = false
                        pendingCaptureVideo = false
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tomar foto")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCameraChoice = false
                        pendingCaptureVideo = true
                        cameraPermission.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Grabar video")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CreateStoryBottomSheet(
    defaultLocation: String,
    recentMediaUris: List<String>,
    uploadProgress: Float?,
    uploadStageLabel: String?,
    publishError: String?,
    onClearError: () -> Unit,
    onRememberMediaUri: (Uri) -> Unit,
    onDismiss: () -> Unit,
    onPublish: (uri: Uri, caption: String, location: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val locationHelper = remember(context) { LocationHelper(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var caption by remember { mutableStateOf("") }
    var locationLabel by remember { mutableStateOf(defaultLocation) }
    var isDetectingGps by remember { mutableStateOf(false) }
    var isEditingLocation by remember { mutableStateOf(false) }
    var userClearedLocation by remember { mutableStateOf(false) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    fun fetchGpsLocation() {
        if (!hasAnyLocationPermission(context)) return
        scope.launch {
            isDetectingGps = true
            val res = locationHelper.fetchPrivateLocation()
            isDetectingGps = false
            res.onSuccess { info ->
                if (!userClearedLocation && info.areaLabel.isNotBlank()) {
                    locationLabel = info.areaLabel
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (hasAnyLocationPermission(context)) {
            fetchGpsLocation()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            userClearedLocation = false
            fetchGpsLocation()
        } else {
            isEditingLocation = true
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onClearError()
            selectedUri = uri
            onRememberMediaUri(uri)
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onClearError()
            selectedUri = uri
            onRememberMediaUri(uri)
        }
    }

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        if (ok) {
            onClearError()
            selectedUri = tempCameraUri
            tempCameraUri?.let(onRememberMediaUri)
        }
    }

    var showStoryCameraDenialSheet by remember { mutableStateOf(false) }

    val cameraPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { PermissionHelper.recordGranted(context, Manifest.permission.CAMERA) }
            val uri = MediaUtils.createTempCameraUri(context)
            tempCameraUri = uri
            takePicture.launch(uri)
        } else {
            scope.launch {
                if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, Manifest.permission.CAMERA)) {
                    showStoryCameraDenialSheet = true
                } else {
                    Toast.makeText(context, "Activa el permiso de cámara para capturar.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (showStoryCameraDenialSheet) {
        PermissionDenialBottomSheet(
            feature = PermissionFeature.CAMERA,
            onDismiss = { showStoryCameraDenialSheet = false },
            onOpenSettings = {
                showStoryCameraDenialSheet = false
                PermissionHelper.openAppSettings(context)
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = { if (uploadProgress == null) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier
                    .widthIn(max = 580.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crear historia (24 h)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { if (uploadProgress == null) onDismiss() },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                    }
                }

                Spacer(Modifier.height(8.dp))

                ComposerGpsLocationPill(
                    locationLabel = locationLabel,
                    isDetecting = isDetectingGps,
                    isEditing = isEditingLocation,
                    enabled = uploadProgress == null,
                    onLocationChange = { locationLabel = it },
                    onToggleEdit = { isEditingLocation = it },
                    onRemove = {
                        userClearedLocation = true
                        locationLabel = ""
                        isEditingLocation = false
                    },
                    onDetectGps = {
                        userClearedLocation = false
                        if (hasAnyLocationPermission(context)) {
                            fetchGpsLocation()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    }
                )

                Spacer(Modifier.height(14.dp))

                // Top quick actions: Galería, Cámara, Archivos
                ComposerMediaActionPills(
                    enabled = uploadProgress == null,
                    onGalleryClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    onCameraClick = { cameraPermission.launch(Manifest.permission.CAMERA) },
                    onFilesClick = { documentPicker.launch(arrayOf("image/*", "video/*")) },
                    galleryTestTag = "story_picker_gallery_button",
                    cameraTestTag = "story_picker_camera_button",
                    filesTestTag = "story_picker_files_button"
                )

                if (selectedUri != null) {
                    Spacer(Modifier.height(12.dp))
                    SelectedMediaPreviewCard(
                        uri = selectedUri!!,
                        isBusy = uploadProgress != null,
                        onRemove = {
                            onClearError()
                            selectedUri = null
                        }
                    )
                }

                InlineModalErrorBanner(error = publishError, onDismiss = onClearError)

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(300) },
                    label = { Text("Texto o descripción") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))

                // Bottom expandable recent photos drawer (zero-permission Photo Picker)
                ComposerExpandableMediaDrawer(
                    recentSavedUris = recentMediaUris,
                    selectedUri = selectedUri,
                    isBusy = uploadProgress != null,
                    onSelectUri = { uri ->
                        onClearError()
                        selectedUri = uri
                    },
                    onOpenPhotoPicker = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    }
                )

                if (uploadProgress != null) {
                    Spacer(Modifier.height(12.dp))
                    if (!uploadStageLabel.isNullOrBlank()) {
                        Text(
                            text = uploadStageLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    LinearProgressIndicator(progress = { uploadProgress }, modifier = Modifier.fillMaxWidth())
                }

                Spacer(Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = uploadProgress == null,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Cancelar") }
                    Spacer(Modifier.width(8.dp))
                    VybPrimaryGradientButton(
                        text = "Subir historia",
                        enabled = selectedUri != null && uploadProgress == null,
                        isLoading = uploadProgress != null,
                        onClick = { selectedUri?.let { onPublish(it, caption, locationLabel) } },
                        modifier = Modifier
                            .width(156.dp)
                            .testTag("story_publish_button")
                    )
                }
            }
        }
    }
}
