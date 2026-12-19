package com.example.ui.components

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.core.VoicePlaybackManager
import com.example.core.formatVoiceDuration
import com.example.data.model.SpectrumMemory
import com.example.data.model.SpectrumMemoryType
import com.example.data.model.SpectrumTimelineLogic
import com.example.data.model.SpectrumVisibility
import com.example.reactions.ReactionCatalog
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun EspectroMemoryViewerDialog(
    memories: List<SpectrumMemory>,
    initialIndex: Int = 0,
    titleOverride: String? = null,
    autoAdvanceSlideshow: Boolean = false,
    currentUid: String,
    isOwner: Boolean,
    loadMediaFile: suspend (String) -> Result<File>,
    onRegisterView: (SpectrumMemory) -> Unit,
    onToggleReaction: (memoryId: String, reactionKey: String) -> Unit,
    onUpdateMetadata: (SpectrumMemory, SpectrumVisibility, String?, String?) -> Unit,
    onDeleteMemory: (SpectrumMemory) -> Unit,
    onDismiss: () -> Unit
) {
    if (memories.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }

    var currentIndex by remember(memories) {
        mutableIntStateOf(initialIndex.coerceIn(0, memories.lastIndex))
    }
    val memory = memories.getOrElse(currentIndex) { memories.first() }
    val memoryType = memory.resolvedType()
    val accentColor = memoryType.accentColor()

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var burstReactionLabel by remember { mutableStateOf<String?>(null) }
    var burstReactionKey by remember { mutableStateOf<String?>(null) }
    var slideProgress by remember(currentIndex) { mutableFloatStateOf(0f) }

    LaunchedEffect(memory.id) {
        onRegisterView(memory)
    }

    LaunchedEffect(burstReactionLabel) {
        if (burstReactionLabel != null) {
            delay(1300L)
            burstReactionLabel = null
            burstReactionKey = null
        }
    }

    // Auto-advance photos in slideshow / month presentation mode
    LaunchedEffect(currentIndex, autoAdvanceSlideshow, memoryType) {
        if (autoAdvanceSlideshow && memoryType == SpectrumMemoryType.PHOTO) {
            val totalSteps = 55
            for (step in 1..totalSteps) {
                delay(100L)
                slideProgress = step.toFloat() / totalSteps.toFloat()
            }
            if (currentIndex < memories.lastIndex) {
                currentIndex += 1
            } else {
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("espectro_memory_viewer")
        ) {
            // 1. Main Media Stage
            when (memoryType) {
                SpectrumMemoryType.PHOTO -> FullscreenPhotoStage(
                    memory = memory,
                    loadMediaFile = loadMediaFile,
                    modifier = Modifier.fillMaxSize()
                )

                SpectrumMemoryType.MOMENT -> FullscreenMomentPlayerStage(
                    memory = memory,
                    loadMediaFile = loadMediaFile,
                    onProgressChanged = { slideProgress = it },
                    onCompleted = {
                        if (autoAdvanceSlideshow) {
                            if (currentIndex < memories.lastIndex) {
                                currentIndex += 1
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                SpectrumMemoryType.AUDIO -> FullscreenAudioStage(
                    memory = memory,
                    loadMediaFile = loadMediaFile,
                    onProgressChanged = { slideProgress = it },
                    onCompleted = {
                        if (autoAdvanceSlideshow) {
                            if (currentIndex < memories.lastIndex) {
                                currentIndex += 1
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 2. Left / Right subtle tap zones for multi-item day stacks or month presentations
            if (memories.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.56f)
                        .align(Alignment.Center)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.24f)
                            .fillMaxHeight()
                            .testTag("espectro_viewer_prev_zone")
                            .clickable {
                                if (currentIndex > 0) currentIndex -= 1
                            }
                    )
                    Spacer(Modifier.weight(0.52f))
                    Box(
                        modifier = Modifier
                            .weight(0.24f)
                            .fillMaxHeight()
                            .testTag("espectro_viewer_next_zone")
                            .clickable {
                                if (currentIndex < memories.lastIndex) {
                                    currentIndex += 1
                                } else {
                                    onDismiss()
                                }
                            }
                    )
                }
            }

            // 3. Top Overlay: Segmented bars + Date/Chapter + Owner controls + Close
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Segmented top bars (always shown for day stacks & month presentations)
                if (memories.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("espectro_viewer_segments"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        memories.forEachIndexed { idx, _ ->
                            val fill = when {
                                idx < currentIndex -> 1f
                                idx == currentIndex -> if (autoAdvanceSlideshow || memoryType != SpectrumMemoryType.PHOTO) {
                                    slideProgress.coerceIn(0.08f, 1f)
                                } else {
                                    1f
                                }
                                else -> 0f
                            }
                            LinearProgressIndicator(
                                progress = { fill },
                                color = accentColor,
                                trackColor = Color.White.copy(alpha = 0.28f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accentColor.copy(alpha = 0.24f),
                                border = BorderStroke(0.75.dp, accentColor)
                            ) {
                                Text(
                                    text = memoryType.singularLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = titleOverride ?: "${memory.day} ${SpectrumTimelineLogic.spanishMonthFull(memory.month)} ${memory.year}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (memory.isRestricted()) {
                                Icon(
                                    imageVector = if (memory.resolvedVisibility() == SpectrumVisibility.PRIVATE) {
                                        Icons.Filled.Lock
                                    } else {
                                        Icons.Filled.Group
                                    },
                                    contentDescription = memory.resolvedVisibility().label,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        if (!memory.chapterTitle.isNullOrBlank()) {
                            Text(
                                text = memory.chapterTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (isOwner) {
                            IconButton(
                                onClick = { showEditDialog = true },
                                modifier = Modifier.testTag("espectro_viewer_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Editar recuerdo",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("espectro_viewer_delete_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Eliminar recuerdo",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("espectro_viewer_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar visor",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Reaction burst toast overlay (spring-popped, ZERO numeric counts)
            AnimatedVisibility(
                visible = burstReactionLabel != null,
                enter = fadeIn() + scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = fadeOut() + scaleOut(targetScale = 0.88f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 120.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, accentColor)
                ) {
                    Text(
                        text = burstReactionLabel.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                    )
                }
            }

            // 4. Bottom Overlay: Views/Plays counter ONLY + 7 Official VYB Animated Reactions (NO numbers, NO notes)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // View / play counter ONLY (strictly no reaction counts)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("espectro_viewer_views_counter")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(15.dp)
                    )
                    val viewsCount = memory.viewCount.coerceAtLeast(1L)
                    val unitLabel = when (memoryType) {
                        SpectrumMemoryType.PHOTO -> if (viewsCount == 1L) "vista" else "vistas"
                        SpectrumMemoryType.MOMENT, SpectrumMemoryType.AUDIO ->
                            if (viewsCount == 1L) "reproducción" else "reproducciones"
                    }
                    Text(
                        text = "$viewsCount $unitLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium
                    )
                }

                // 7 Official Animated VYB Reactions Bar — strictly NO numbers beside icons
                OfficialVybReactionsBarNoCounts(
                    reactionsMap = memory.reactions,
                    currentUid = currentUid,
                    accentColor = accentColor,
                    recentlyTappedKey = burstReactionKey,
                    onReact = { reactionKey, label ->
                        burstReactionKey = reactionKey
                        burstReactionLabel = label
                        onToggleReaction(memory.id, reactionKey)
                    }
                )
            }
        }
    }

    if (showEditDialog) {
        EditSpectrumMemoryDialog(
            memory = memory,
            onDismiss = { showEditDialog = false },
            onSave = { visibility, chapter ->
                onUpdateMetadata(memory, visibility, null, chapter)
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Eliminar recuerdo", fontWeight = FontWeight.Bold) },
            text = { Text("¿Deseas eliminar este recuerdo de tu Espectro VYB? Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteMemory(memory)
                        if (memories.size <= 1) {
                            onDismiss()
                        } else if (currentIndex >= memories.lastIndex) {
                            currentIndex = (currentIndex - 1).coerceAtLeast(0)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun OfficialVybReactionsBarNoCounts(
    reactionsMap: Map<String, List<String>>,
    currentUid: String,
    accentColor: Color,
    recentlyTappedKey: String?,
    onReact: (reactionKey: String, label: String) -> Unit
) {
    val allReactions = remember { ReactionCatalog.getAll() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("espectro_official_reactions_bar")
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            items(allReactions, key = { it.key }) { reaction ->
                val isSelectedByMe = remember(reactionsMap, currentUid, reaction.key) {
                    reactionsMap[reaction.key]?.contains(currentUid) == true
                }
                val isBursting = recentlyTappedKey == reaction.key
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val scale by animateFloatAsState(
                    targetValue = when {
                        isPressed -> 0.84f
                        isBursting -> 1.34f
                        isSelectedByMe -> 1.14f
                        else -> 1f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = if (isPressed) Spring.StiffnessHigh else Spring.StiffnessMediumLow
                    ),
                    label = "vyb_reaction_scale_${reaction.key}"
                )
                val liftPx by animateFloatAsState(
                    targetValue = with(density) {
                        when {
                            isBursting -> (-6).dp.toPx()
                            isSelectedByMe -> (-2).dp.toPx()
                            else -> 0f
                        }
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "vyb_reaction_lift_${reaction.key}"
                )
                val tiltDeg by animateFloatAsState(
                    targetValue = when {
                        isPressed -> -7f
                        isBursting -> 8f
                        else -> 0f
                    },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "vyb_reaction_tilt_${reaction.key}"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onReact(reaction.key, reaction.label)
                        }
                        .testTag("espectro_reaction_${reaction.key}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationY = liftPx,
                                rotationZ = tiltDeg
                            )
                            .clip(CircleShape)
                            .background(
                                if (isSelectedByMe) accentColor.copy(alpha = 0.34f) else Color.Transparent
                            )
                            .border(
                                width = if (isSelectedByMe) 1.5.dp else 0.dp,
                                color = if (isSelectedByMe) accentColor else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = reaction.drawableResId),
                            contentDescription = reaction.label,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenPhotoStage(
    memory: SpectrumMemory,
    loadMediaFile: suspend (String) -> Result<File>,
    modifier: Modifier = Modifier
) {
    val posterBitmap = rememberMemoryPosterBitmap(memory.previewDataUri)
    val fullBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = memory.mediaId) {
        val mediaId = memory.mediaId ?: return@produceState
        val file = loadMediaFile(mediaId).getOrNull() ?: return@produceState
        value = withContext(Dispatchers.IO) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                var sample = 1
                val maxDim = maxOf(opts.outWidth, opts.outHeight)
                while (maxDim / sample > 1920) sample *= 2
                BitmapFactory.decodeFile(
                    file.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )?.asImageBitmap()
            }.getOrNull()
        }
    }

    var scale by remember(memory.id) { mutableFloatStateOf(1f) }
    var offset by remember(memory.id) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier.pointerInput(memory.id) {
            detectTransformGestures { _, pan, zoom, _ ->
                val newScale = (scale * zoom).coerceIn(1f, 3.5f)
                scale = newScale
                offset = if (newScale > 1f) {
                    Offset(
                        (offset.x + pan.x).coerceIn(-420f, 420f),
                        (offset.y + pan.y).coerceIn(-420f, 420f)
                    )
                } else {
                    Offset.Zero
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        val displayed = fullBitmap ?: posterBitmap
        if (displayed != null) {
            Image(
                bitmap = displayed,
                contentDescription = memory.caption ?: "Foto del Espectro VYB",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )
        } else {
            CircularProgressIndicator(color = SpectrumPhotoViolet)
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun FullscreenMomentPlayerStage(
    memory: SpectrumMemory,
    loadMediaFile: suspend (String) -> Result<File>,
    onProgressChanged: (Float) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val posterBitmap = rememberMemoryPosterBitmap(memory.previewDataUri)
    val videoFile by produceState<File?>(initialValue = null, key1 = memory.mediaId) {
        value = memory.mediaId?.let { loadMediaFile(it).getOrNull() }
    }

    var isPlaying by remember(memory.id) { mutableStateOf(true) }
    var positionMs by remember(memory.id) { mutableLongStateOf(0L) }
    var durationMs by remember(memory.id) {
        mutableLongStateOf((memory.durationSec.coerceAtLeast(1) * 1000L))
    }

    val exoPlayer = remember(videoFile) {
        videoFile?.takeIf { it.exists() }?.let { file ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(file.toURI().toString()))
                repeatMode = Player.REPEAT_MODE_OFF
                playWhenReady = true
                prepare()
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    isPlaying = false
                    onCompleted()
                }
            }
        }
        exoPlayer?.addListener(listener)
        onDispose {
            exoPlayer?.removeListener(listener)
            runCatching {
                exoPlayer?.stop()
                exoPlayer?.clearVideoSurface()
                exoPlayer?.release()
            }
        }
    }

    LaunchedEffect(exoPlayer) {
        val player = exoPlayer ?: return@LaunchedEffect
        while (isActive) {
            val dur = player.duration.takeIf { it > 0L } ?: durationMs
            val pos = player.currentPosition.coerceAtLeast(0L)
            durationMs = dur
            positionMs = pos
            isPlaying = player.isPlaying
            onProgressChanged((pos.toFloat() / dur.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f))
            delay(150L)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (posterBitmap != null) {
            Image(
                bitmap = posterBitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (exoPlayer != null) {
            AndroidView(
                factory = { ctx ->
                    (LayoutInflater.from(ctx).inflate(R.layout.vyb_texture_player_view, null, false) as PlayerView).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) view.player = exoPlayer
                },
                onRelease = { view -> view.player = null },
                modifier = Modifier.fillMaxSize()
            )

            // Video scrubber & play/pause bar positioned cleanly above bottom reactions bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 148.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                            exoPlayer.playWhenReady = true
                        } else {
                            exoPlayer.playWhenReady = !exoPlayer.isPlaying
                        }
                    },
                    modifier = Modifier.testTag("espectro_moment_play_pause")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pausar Momento" else "Reproducir Momento",
                        tint = Color.White
                    )
                }
                Slider(
                    value = (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f),
                    onValueChange = { fraction ->
                        val target = (durationMs * fraction).toLong().coerceIn(0L, durationMs)
                        positionMs = target
                        exoPlayer.seekTo(target)
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = SpectrumMomentMagenta,
                        activeTrackColor = SpectrumMomentMagenta,
                        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${formatVoiceDuration((positionMs / 1000L).toInt())} / ${formatVoiceDuration((durationMs / 1000L).toInt())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        } else {
            CircularProgressIndicator(color = SpectrumMomentMagenta)
        }
    }
}

@Composable
private fun FullscreenAudioStage(
    memory: SpectrumMemory,
    loadMediaFile: suspend (String) -> Result<File>,
    onProgressChanged: (Float) -> Unit,
    onCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerManager = remember { VoicePlaybackManager() }
    val audioFile by produceState<File?>(initialValue = null, key1 = memory.mediaId) {
        value = memory.mediaId?.let { loadMediaFile(it).getOrNull() }
    }
    var isPlaying by remember(memory.id) { mutableStateOf(false) }
    var progress by remember(memory.id) { mutableFloatStateOf(0f) }
    var currentSec by remember(memory.id) { mutableIntStateOf(0) }
    var durationSec by remember(memory.id) { mutableIntStateOf(memory.durationSec.coerceAtLeast(1)) }

    LaunchedEffect(audioFile, memory.id) {
        val file = audioFile ?: return@LaunchedEffect
        playerManager.play(
            key = memory.id,
            file = file,
            onPreparedDurationMs = { durMs ->
                durationSec = (durMs / 1000).coerceAtLeast(1)
                isPlaying = true
            },
            onCompleted = {
                isPlaying = false
                progress = 1f
                onCompleted()
            },
            onError = { isPlaying = false }
        )
    }

    LaunchedEffect(isPlaying, memory.id) {
        while (isActive && isPlaying) {
            val pos = playerManager.currentPositionMs()
            val dur = playerManager.durationMs().coerceAtLeast(1)
            val frac = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
            progress = frac
            currentSec = pos / 1000
            onProgressChanged(frac)
            delay(120L)
        }
    }

    DisposableEffect(Unit) {
        onDispose { playerManager.stop() }
    }

    Box(
        modifier = modifier
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        SpectrumAudioCyan.copy(alpha = 0.28f),
                        Color(0xFF06131A),
                        Color.Black
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SpectrumAudioCyan.copy(alpha = 0.18f),
                border = BorderStroke(2.dp, SpectrumAudioCyan),
                modifier = Modifier.size(116.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = SpectrumAudioCyan,
                        modifier = Modifier.size(54.dp)
                    )
                }
            }

            AnimatedAudioEqualizerBars(
                isPlaying = isPlaying,
                barColor = SpectrumAudioCyan,
                barCount = 22,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        val file = audioFile ?: return@Surface
                        if (isPlaying) {
                            playerManager.stop()
                            isPlaying = false
                        } else {
                            playerManager.play(
                                key = memory.id,
                                file = file,
                                initialSeekFraction = if (progress >= 0.98f) 0f else progress,
                                onPreparedDurationMs = { durMs ->
                                    durationSec = (durMs / 1000).coerceAtLeast(1)
                                    isPlaying = true
                                },
                                onCompleted = {
                                    isPlaying = false
                                    progress = 1f
                                    onCompleted()
                                }
                            )
                        }
                    },
                    shape = CircleShape,
                    color = SpectrumAudioCyan,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("espectro_audio_viewer_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (audioFile == null) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar audio" else "Reproducir audio",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Slider(
                        value = progress,
                        onValueChange = { frac ->
                            progress = frac
                            val targetMs = playerManager.seekToFraction(frac)
                            currentSec = targetMs / 1000
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = SpectrumAudioCyan,
                            activeTrackColor = SpectrumAudioCyan,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatVoiceDuration(currentSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = formatVoiceDuration(durationSec),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditSpectrumMemoryDialog(
    memory: SpectrumMemory,
    onDismiss: () -> Unit,
    onSave: (SpectrumVisibility, String?) -> Unit
) {
    var visibility by remember(memory.id) { mutableStateOf(memory.resolvedVisibility()) }
    var chapter by remember(memory.id) { mutableStateOf(memory.chapterTitle.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar recuerdo", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = chapter,
                    onValueChange = { if (it.length <= 60) chapter = it },
                    label = { Text("Capítulo sobre la onda (opcional)") },
                    placeholder = { Text("Ej. Escapada al mar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Privacidad",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                SpectrumVisibility.entries.forEach { option ->
                    val selected = visibility == option
                    Surface(
                        onClick = { visibility = option },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = when (option) {
                                    SpectrumVisibility.PUBLIC -> Icons.Filled.Public
                                    SpectrumVisibility.CLOSE_CIRCLE -> Icons.Filled.Group
                                    SpectrumVisibility.PRIVATE -> Icons.Filled.Lock
                                },
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        visibility,
                        chapter.trim().takeIf { it.isNotBlank() }
                    )
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
