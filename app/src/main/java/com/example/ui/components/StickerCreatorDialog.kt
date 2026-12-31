package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.core.CustomStickerRecord
import com.example.core.MediaUtils
import com.example.core.StickerCreatorEngine
import com.example.ui.screens.buildCompatibleStickerExoPlayer
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToLong

private enum class StickerSaveAction {
    SAVE_ONLY,
    SAVE_AND_SEND
}

/**
 * In-app VYB Sticker Creator dialog allowing users to convert any picked clip (with optional sound,
 * trimmed up to 6s) or transparent image into a reusable VYB sticker.
 * All heavy processing runs asynchronously on [Dispatchers.IO] after releasing the preview decoder
 * so the UI never freezes.
 */
@OptIn(UnstableApi::class)
@Composable
fun StickerCreatorDialog(
    sourceUri: Uri,
    onDismiss: () -> Unit,
    onStickerCreated: (record: CustomStickerRecord, sendImmediately: Boolean) -> Unit,
    createStickerOverride: (
        suspend (isVideo: Boolean, label: String, startMs: Long, endMs: Long, keepSound: Boolean) -> Result<CustomStickerRecord>
    )? = null
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val scope = rememberCoroutineScope()

    var isVideo by remember(sourceUri) { mutableStateOf(false) }
    var totalDurationMs by remember(sourceUri) { mutableLongStateOf(6_000L) }
    var inspecting by remember(sourceUri) { mutableStateOf(true) }

    var startSec by remember(sourceUri) { mutableStateOf(0f) }
    var endSec by remember(sourceUri) { mutableStateOf(6f) }
    var keepSound by remember(sourceUri) { mutableStateOf(true) }
    var stickerLabel by remember(sourceUri) { mutableStateOf("") }
    var savingAction by remember { mutableStateOf<StickerSaveAction?>(null) }
    val isSaving = savingAction != null
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(sourceUri) {
        inspecting = true
        val info = runCatching { MediaUtils.inspectMediaUri(context, sourceUri) }.getOrNull()
        isVideo = info?.isVideo == true
        if (isVideo) {
            val dur = withContext(Dispatchers.IO) {
                MediaUtils.readVideoDurationMs(context, sourceUri)
            }.coerceAtLeast(1_000L)
            totalDurationMs = dur
            startSec = 0f
            endSec = (dur / 1000f).coerceIn(1f, 6f)
        }
        inspecting = false
    }

    var preferSoftwarePreview by remember(sourceUri) { mutableStateOf(false) }

    val previewPlayer = remember(sourceUri, isVideo, preferSoftwarePreview) {
        if (!isVideo) null
        else runCatching {
            buildCompatibleStickerExoPlayer(
                context = context,
                preferSoftwareDecoder = preferSoftwarePreview
            ).apply {
                repeatMode = Player.REPEAT_MODE_ONE
                playWhenReady = true
            }
        }.getOrNull()
    }

    DisposableEffect(previewPlayer) {
        val player = previewPlayer
        val listener = if (player != null) {
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    if (!preferSoftwarePreview) {
                        preferSoftwarePreview = true
                    }
                }
            }.also { player.addListener(it) }
        } else {
            null
        }
        onDispose {
            if (player != null) {
                if (listener != null) runCatching { player.removeListener(listener) }
                runCatching { player.release() }
            }
        }
    }

    LaunchedEffect(previewPlayer, sourceUri, startSec, endSec, isVideo, isSaving) {
        val player = previewPlayer ?: return@LaunchedEffect
        if (isSaving) return@LaunchedEffect
        val startMs = (startSec * 1000f).roundToLong().coerceAtLeast(0L)
        val endMs = (endSec * 1000f).roundToLong()
            .coerceAtLeast(startMs + StickerCreatorEngine.MIN_VIDEO_STICKER_DURATION_MS)
        val item = MediaItem.Builder()
            .setUri(sourceUri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs)
                    .setEndPositionMs(endMs)
                    .build()
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.playWhenReady = true
    }

    LaunchedEffect(previewPlayer, keepSound) {
        previewPlayer?.volume = if (keepSound) 1f else 0f
    }

    val cardBg = if (vybColors.isDark) Color(0xFF14161F) else MaterialTheme.colorScheme.surface
    val cardBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (vybColors.isDark) 0.45f else 0.7f)

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(1.dp, cardBorder),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("sticker_creator_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = VybStickerIcon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Crear sticker",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isVideo && keepSound) "Sticker con sonido" else "Sticker",
                                style = MaterialTheme.typography.labelMedium,
                                color = vybColors.secondaryText
                            )
                        }
                    }

                    IconButton(
                        onClick = { if (!isSaving) onDismiss() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sticker_creator_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar creador de stickers",
                            tint = vybColors.secondaryText
                        )
                    }
                }

                // Live Preview
                Box(
                    modifier = Modifier
                        .size(196.dp)
                        .align(Alignment.CenterHorizontally)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (vybColors.isDark) Color(0xFF0A0C12) else MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        inspecting -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 2.5.dp
                            )
                        }
                        isVideo && previewPlayer != null -> {
                            AndroidView(
                                factory = { ctx ->
                                    (LayoutInflater.from(ctx).inflate(R.layout.vyb_texture_player_view, null, false) as PlayerView).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT
                                        )
                                        player = previewPlayer
                                        useController = false
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                        setShutterBackgroundColor(AndroidColor.TRANSPARENT)
                                    }
                                },
                                update = { view ->
                                    if (view.player !== previewPlayer) view.player = previewPlayer
                                },
                                onRelease = { view -> view.player = null },
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                                    .size(30.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (keepSound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = if (keepSound) "Con sonido" else "Sin sonido",
                                        tint = if (keepSound) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.72f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        else -> {
                            AsyncImage(
                                model = sourceUri,
                                contentDescription = "Vista previa del sticker",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            )
                        }
                    }
                }

                // Trim & sound controls for animated clips
                if (isVideo && !inspecting) {
                    val maxSec = (totalDurationMs / 1000f).coerceAtLeast(1f)
                    if (maxSec > 1.2f) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val selectedDuration = (endSec - startSec).coerceIn(1f, 6f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Duración del sticker (máx. 6 s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vybColors.secondaryText
                                )
                                Text(
                                    text = String.format("%.1f s", selectedDuration),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            RangeSlider(
                                value = startSec..endSec.coerceAtMost(maxSec),
                                onValueChange = { range ->
                                    var newStart = range.start.coerceIn(0f, (maxSec - 1f).coerceAtLeast(0f))
                                    var newEnd = range.endInclusive.coerceIn(newStart + 1f, maxSec)
                                    if (newEnd - newStart > 6f) {
                                        if (newStart != startSec) {
                                            newEnd = (newStart + 6f).coerceAtMost(maxSec)
                                        } else {
                                            newStart = (newEnd - 6f).coerceAtLeast(0f)
                                        }
                                    }
                                    startSec = newStart
                                    endSec = newEnd
                                },
                                valueRange = 0f..maxSec,
                                enabled = !isSaving,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sticker_creator_trim_slider")
                            )
                        }
                    }

                    // Sound toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (vybColors.isDark) Color(0xFF1A1E2B) else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (keepSound) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                    contentDescription = null,
                                    tint = if (keepSound) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (keepSound) "Con sonido" else "Sin sonido",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "En el chat se toca para activar o silenciar el audio",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vybColors.secondaryText
                                    )
                                }
                            }
                            Switch(
                                checked = keepSound,
                                enabled = !isSaving,
                                onCheckedChange = { keepSound = it },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("sticker_creator_sound_switch")
                            )
                        }
                    }
                }

                // Optional tag / name input
                OutlinedTextField(
                    value = stickerLabel,
                    onValueChange = { if (it.length <= 40) stickerLabel = it },
                    enabled = !isSaving,
                    singleLine = true,
                    label = { Text("Nombre o etiqueta (opcional)") },
                    placeholder = { Text("Ej. risa, saludo, sorpresa...") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sticker_creator_label_input")
                )

                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("sticker_creator_error_text")
                    )
                }

                // Async non-blocking save flow on Dispatchers.IO
                fun performSave(action: StickerSaveAction) {
                    if (isSaving || inspecting) return
                    savingAction = action
                    errorMessage = null

                    // Release preview hardware decoder immediately before Media3 export begins
                    runCatching {
                        previewPlayer?.playWhenReady = false
                        previewPlayer?.stop()
                        previewPlayer?.clearMediaItems()
                    }

                    val sendNow = action == StickerSaveAction.SAVE_AND_SEND
                    val startMs = (startSec * 1000f).roundToLong().coerceAtLeast(0L)
                    val endMs = (endSec * 1000f).roundToLong().coerceAtLeast(startMs + 1_000L)
                    val clipIsVideo = isVideo
                    val labelSnapshot = stickerLabel
                    val soundSnapshot = keepSound

                    scope.launch {
                        val result = try {
                            withContext(Dispatchers.IO) {
                                if (createStickerOverride != null) {
                                    createStickerOverride(
                                        clipIsVideo,
                                        labelSnapshot,
                                        startMs,
                                        endMs,
                                        soundSnapshot
                                    )
                                } else if (clipIsVideo) {
                                    StickerCreatorEngine.createVideoSticker(
                                        context = context.applicationContext,
                                        sourceUri = sourceUri,
                                        label = labelSnapshot,
                                        startMs = startMs,
                                        endMs = endMs,
                                        keepSound = soundSnapshot
                                    )
                                } else {
                                    StickerCreatorEngine.createImageSticker(
                                        context = context.applicationContext,
                                        sourceUri = sourceUri,
                                        label = labelSnapshot
                                    )
                                }
                            }
                        } catch (t: Throwable) {
                            Result.failure(t)
                        }

                        result.onSuccess { record ->
                            savingAction = null
                            onStickerCreated(record, sendNow)
                        }.onFailure { ex ->
                            savingAction = null
                            errorMessage = ex.message ?: "No se pudo guardar el sticker."
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { performSave(StickerSaveAction.SAVE_ONLY) },
                        enabled = !isSaving && !inspecting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sticker_creator_save_only_button")
                    ) {
                        if (savingAction == StickerSaveAction.SAVE_ONLY) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("sticker_creator_saving_indicator")
                            )
                        } else {
                            Text(
                                text = "Guardar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Button(
                        onClick = { performSave(StickerSaveAction.SAVE_AND_SEND) },
                        enabled = !isSaving && !inspecting,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("sticker_creator_save_send_button")
                    ) {
                        if (savingAction == StickerSaveAction.SAVE_AND_SEND) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier
                                    .size(18.dp)
                                    .testTag("sticker_creator_saving_indicator")
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Guardar y enviar",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}
