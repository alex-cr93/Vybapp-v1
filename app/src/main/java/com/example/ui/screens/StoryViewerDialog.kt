package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Visibility
import com.example.ui.components.VybGlassAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.core.BitmapMemoryCache
import com.example.data.model.PublicUser
import com.example.data.model.Story
import com.example.ui.components.VybAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.FeedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StoryViewerDialog(
    stories: List<Story>,
    startIndex: Int,
    currentUserId: String,
    authorProfiles: Map<String, PublicUser> = emptyMap(),
    onViewed: (Story) -> Unit,
    loadFullMediaFile: suspend (String) -> File?,
    loadViewers: suspend (Story) -> List<PublicUser>,
    onEditCaption: (Story, String, () -> Unit) -> Unit,
    onDeleteStory: (Story) -> Unit,
    onReply: (Story, String) -> Unit,
    onMessageViewer: (PublicUser) -> Unit = {},
    onReportStory: ((Story) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    if (stories.isEmpty()) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    var currentIndex by remember { mutableIntStateOf(startIndex.coerceIn(0, stories.lastIndex)) }
    LaunchedEffect(stories.size) {
        if (stories.isEmpty()) {
            onDismiss()
        } else if (currentIndex > stories.lastIndex) {
            currentIndex = stories.lastIndex
        }
    }
    var isPaused by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showViewersSheet by remember { mutableStateOf(false) }
    var viewersLoading by remember { mutableStateOf(false) }
    var loadedViewers by remember { mutableStateOf<List<PublicUser>>(emptyList()) }
    var showEditCaptionDialog by remember { mutableStateOf(false) }
    var editCaptionDraft by remember { mutableStateOf("") }
    var isSavingCaption by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }
    var replyText by remember { mutableStateOf("") }
    val story = stories.getOrNull(currentIndex) ?: stories.last()
    val isMyStory = story.authorId == currentUserId
    val canEditCaption = isMyStory && FeedViewModel.canEditStoryCaption(story)
    var isCaptionExpanded by remember(story.id) { mutableStateOf(false) }
    var captionHasOverflow by remember(story.id) { mutableStateOf(false) }
    val externalViewerUids = remember(story.viewerUids, story.authorId) {
        story.viewerUids.filter { it.isNotBlank() && it != story.authorId }.distinct()
    }
    var videoFile by remember { mutableStateOf<File?>(null) }
    var fullResStoryBitmap by remember(story.id) { mutableStateOf<ImageBitmap?>(null) }
    var isVideoReady by remember(story.id) { mutableStateOf(story.mediaType != "video") }
    var storyStepIncrement by remember(story.id) { mutableStateOf(0.01f) }
    var isDraggingDown by remember { mutableStateOf(false) }
    val dragOffsetY = remember { Animatable(0f) }
    val viewerScope = rememberCoroutineScope()
    val dismissThresholdPx = with(LocalDensity.current) { 120.dp.toPx() }
    val context = LocalContext.current
    val vybColors = LocalVybColors.current

    val previewViewerUsers = remember(externalViewerUids, loadedViewers, authorProfiles) {
        if (loadedViewers.isNotEmpty()) {
            loadedViewers.take(3)
        } else {
            externalViewerUids.take(3).mapNotNull { authorProfiles[it] }
        }
    }

    LaunchedEffect(story.id, externalViewerUids, isMyStory) {
        if (isMyStory && externalViewerUids.isNotEmpty()) {
            loadedViewers = loadViewers(story)
        } else if (!isMyStory || externalViewerUids.isEmpty()) {
            loadedViewers = emptyList()
        }
    }

    LaunchedEffect(showViewersSheet, story.id, externalViewerUids) {
        if (showViewersSheet && isMyStory) {
            viewersLoading = loadedViewers.isEmpty() && externalViewerUids.isNotEmpty()
            loadedViewers = loadViewers(story)
            viewersLoading = false
        }
    }

    LaunchedEffect(story.id, story.mediaId, story.mediaType) {
        fullResStoryBitmap = null
        if (story.mediaType != "video" && !story.mediaId.isNullOrBlank()) {
            val file = loadFullMediaFile(story.mediaId)
            if (file != null) {
                fullResStoryBitmap = BitmapMemoryCache.decodeFileCached(
                    file = file,
                    maxDim = 2160,
                    highQuality = true
                )
            }
        }
    }

    LaunchedEffect(currentIndex, story.id) {
        progress = 0f
        videoFile = null
        isVideoReady = story.mediaType != "video"
        storyStepIncrement = 0.01f
        if (!isMyStory && currentUserId.isNotBlank() && currentUserId !in story.viewerUids) {
            onViewed(story)
        }
        if (story.mediaType == "video" && !story.mediaId.isNullOrBlank()) {
            val loaded = loadFullMediaFile(story.mediaId)
            videoFile = loaded
            if (loaded == null) {
                isVideoReady = true
            }
        } else if (story.mediaType == "video") {
            isVideoReady = true
        }
        while (progress < 1f) {
            delay(50L)
            val isOverlayOpen = isPaused || isDraggingDown || dragOffsetY.value > 2f ||
                showDeleteConfirm || showMoreMenu || showViewersSheet || showEditCaptionDialog ||
                isCaptionExpanded
            if (isVideoReady && !isOverlayOpen && replyText.isEmpty()) {
                progress += storyStepIncrement
            }
        }
        if (currentIndex < stories.lastIndex) {
            currentIndex++
        } else {
            onDismiss()
        }
    }

    val liveStoryAuthor = authorProfiles[story.authorId]
    val resolvedAuthorName = liveStoryAuthor?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName
    val resolvedAuthorAvatar = liveStoryAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: story.authorAvatarUrl

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }
        BackHandler(onBack = onDismiss)

        val dragFraction = (dragOffsetY.value / (dismissThresholdPx * 2.4f)).coerceIn(0f, 1f)
        val backdropAlpha = (1f - dragFraction * 0.65f).coerceIn(0.25f, 1f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = backdropAlpha))
                .pointerInput(currentIndex, dismissThresholdPx) {
                    detectVerticalDragGestures(
                        onDragStart = { isDraggingDown = true },
                        onDragCancel = {
                            isDraggingDown = false
                            viewerScope.launch {
                                dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        },
                        onDragEnd = {
                            isDraggingDown = false
                            if (dragOffsetY.value >= dismissThresholdPx) {
                                onDismiss()
                            } else {
                                viewerScope.launch {
                                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        },
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount > 0f || dragOffsetY.value > 0f) {
                                change.consume()
                                val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                viewerScope.launch { dragOffsetY.snapTo(next) }
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationY = dragOffsetY.value
                        val scale = 1f - (dragFraction * 0.08f)
                        scaleX = scale
                        scaleY = scale
                    }
                    .background(Color.Black)
                    .pointerInput(currentIndex) {
                        detectTapGestures(
                            onLongPress = { isPaused = true },
                            onPress = {
                                tryAwaitRelease()
                                isPaused = false
                            },
                            onTap = { offset ->
                                if (offset.x < size.width * 0.3f && currentIndex > 0) {
                                    currentIndex--
                                } else if (offset.x > size.width * 0.7f) {
                                    if (currentIndex < stories.lastIndex) currentIndex++ else onDismiss()
                                }
                            }
                        )
                    }
                    .testTag("story_viewer_surface")
            ) {
                val isTextOnlyStory = story.mediaType != "video" &&
                    story.mediaId.isNullOrBlank() &&
                    story.mediaPreviewData.isNullOrBlank()

                if (story.mediaType == "video") {
                    val f = videoFile
                    if (f != null) {
                        val exo = remember(f) {
                            ExoPlayer.Builder(context).build().apply {
                                setMediaItem(MediaItem.fromUri(Uri.fromFile(f)))
                                prepare()
                                playWhenReady = true
                            }
                        }
                        DisposableEffect(exo) {
                            val listener = object : Player.Listener {
                                override fun onPlaybackStateChanged(playbackState: Int) {
                                    if (playbackState == Player.STATE_READY) {
                                        val durMs = exo.duration.takeIf { it > 0L }?.coerceIn(5000L, 15000L) ?: 5000L
                                        storyStepIncrement = (50f / durMs.toFloat()).coerceIn(0.0033f, 0.01f)
                                        isVideoReady = true
                                    }
                                }

                                override fun onPlayerError(error: PlaybackException) {
                                    isVideoReady = true
                                }
                            }
                            exo.addListener(listener)
                            onDispose {
                                exo.removeListener(listener)
                                runCatching {
                                    exo.stop()
                                    exo.clearVideoSurface()
                                    exo.release()
                                }
                            }
                        }
                        AndroidView(
                            factory = { ctx ->
                                (LayoutInflater.from(ctx).inflate(
                                    R.layout.vyb_texture_player_fit_view,
                                    null,
                                    false
                                ) as PlayerView).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                    player = exo
                                    useController = false
                                }
                            },
                            update = { pv ->
                                if (pv.player !== exo) {
                                    pv.player = exo
                                }
                            },
                            onRelease = { pv -> pv.player = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                } else if (isTextOnlyStory) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(vybColors.accentBrush)
                            .padding(horizontal = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = story.caption?.trim().orEmpty().ifBlank { resolvedAuthorName },
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.35f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 6f
                                )
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    val cachedStoryBmp = remember(story.mediaPreviewData) {
                        BitmapMemoryCache.getCached(story.mediaPreviewData, maxDim = 1080, highQuality = true)
                    }
                    val previewBmp by produceState(initialValue = cachedStoryBmp, key1 = story.mediaPreviewData) {
                        value = BitmapMemoryCache.decodeDataUriCached(
                            dataUri = story.mediaPreviewData,
                            maxDim = 1080,
                            highQuality = true
                        )
                    }
                    val displayBmp = fullResStoryBitmap ?: previewBmp
                    if (displayBmp != null) {
                        Image(
                            bitmap = displayBmp,
                            contentDescription = "Historia de ${story.authorName}",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                // Progress bars & author header with smooth dark gradient scrim for bright photos
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.76f),
                                    Color.Black.copy(alpha = 0.40f),
                                    Color.Transparent
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(top = 10.dp, bottom = 22.dp, start = 14.dp, end = 14.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        stories.forEachIndexed { idx, _ ->
                            val p = when {
                                idx < currentIndex -> 1f
                                idx == currentIndex -> progress
                                else -> 0f
                            }
                            LinearProgressIndicator(
                                progress = { p },
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.34f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                                    .clip(CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            VybAvatar(
                                avatarUrl = resolvedAuthorAvatar,
                                displayName = resolvedAuthorName,
                                size = 38.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = resolvedAuthorName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatRelativeTime(story.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                    if (!story.locationLabel.isNullOrBlank()) {
                                        Text(
                                            text = " · ${story.locationLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color.White.copy(alpha = 0.88f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isMyStory) {
                                Surface(
                                    onClick = {},
                                    enabled = false,
                                    shape = RoundedCornerShape(999.dp),
                                    color = vybColors.callGlassDockSurface,
                                    border = BorderStroke(0.9.dp, vybColors.callGlassBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("story_viewers_count_badge")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Visibility,
                                            contentDescription = "Vistas",
                                            tint = Color.White.copy(alpha = 0.94f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = "${externalViewerUids.size}",
                                            style = MaterialTheme.typography.labelMedium.merge(VybMonoTabularStyle),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            if (isMyStory) {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("story_more_menu_button")
                                ) {
                                    Icon(
                                        Icons.Filled.MoreVert,
                                        contentDescription = "Opciones de la historia",
                                        tint = Color.White
                                    )
                                }
                                if (showMoreMenu) {
                                    com.example.ui.components.VybActionBottomSheet(
                                        onDismissRequest = { showMoreMenu = false }
                                    ) {
                                        com.example.ui.components.VybSheetCategoryLabel(title = "Opciones de historia")
                                        if (canEditCaption) {
                                            com.example.ui.components.VybSheetActionRow(
                                                icon = Icons.Filled.Edit,
                                                label = "Editar comentario o texto",
                                                iconTint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.testTag("story_edit_caption_option"),
                                                onClick = {
                                                    showMoreMenu = false
                                                    editCaptionDraft = story.caption.orEmpty()
                                                    showEditCaptionDialog = true
                                                }
                                            )
                                            com.example.ui.components.VybSheetSectionDivider()
                                        }
                                        com.example.ui.components.VybSheetCategoryLabel(
                                            title = "Gestión de la historia",
                                            isDanger = false
                                        )
                                        com.example.ui.components.VybSheetActionRow(
                                            icon = Icons.Filled.DeleteOutline,
                                            label = "Eliminar historia",
                                            isDestructive = true,
                                            modifier = Modifier.testTag("story_delete_button"),
                                            onClick = {
                                                showMoreMenu = false
                                                showDeleteConfirm = true
                                            }
                                        )
                                    }
                                }
                            } else if (onReportStory != null) {
                                IconButton(
                                    onClick = { onReportStory(story) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("story_report_button")
                                ) {
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Filled.Flag,
                                        contentDescription = "Reportar historia",
                                        tint = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Elevated Caption + Direct Reply Bar with generous system-bar clearance & high-contrast scrim
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.48f),
                                    Color.Black.copy(alpha = 0.82f)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(
                            top = 32.dp,
                            bottom = 52.dp,
                            start = 16.dp,
                            end = 16.dp
                        )
                ) {
                    val captionText = story.caption?.trim().orEmpty()
                    if (captionText.isNotBlank() && !isTextOnlyStory) {
                        val captionScrollState = rememberScrollState()
                        val canToggleExpand = captionHasOverflow || isCaptionExpanded
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = vybColors.callGlassDockSurface,
                            border = BorderStroke(0.9.dp, vybColors.callGlassBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (canToggleExpand) {
                                        Modifier.clickable { isCaptionExpanded = !isCaptionExpanded }
                                    } else {
                                        Modifier
                                    }
                                )
                                .testTag("story_caption_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (isCaptionExpanded) {
                                                Modifier
                                                    .heightIn(max = 220.dp)
                                                    .verticalScroll(captionScrollState)
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Text(
                                        text = captionText,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.Medium,
                                            lineHeight = 22.sp,
                                            shadow = Shadow(
                                                color = Color.Black.copy(alpha = 0.72f),
                                                offset = Offset(0f, 1.5f),
                                                blurRadius = 4f
                                            )
                                        ),
                                        color = Color.White,
                                        maxLines = if (isCaptionExpanded) Int.MAX_VALUE else 4,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = true,
                                        onTextLayout = { result ->
                                            if (!isCaptionExpanded && result.hasVisualOverflow) {
                                                captionHasOverflow = true
                                            }
                                        },
                                        modifier = Modifier.testTag("story_caption_text")
                                    )
                                }
                                if (canToggleExpand) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (isCaptionExpanded) "Ver menos" else "Ver más",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White.copy(alpha = 0.86f)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(if (isMyStory) 12.dp else 16.dp))
                    }
                    if (isMyStory) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            com.example.ui.components.VybViewersPill(
                                viewCount = externalViewerUids.size,
                                previewViewers = previewViewerUsers,
                                onClick = { showViewersSheet = true },
                                emptyLabel = "Sin vistas aún",
                                testTagName = "story_viewers_button"
                            )
                        }
                    } else {
                        val quickPrivateReactions = remember {
                            listOf(
                                Triple("pura_vida", "🤙", "Pura Vida"),
                                Triple("vibra", "✨", "Vibra"),
                                Triple("rajado", "🔥", "Rajado"),
                                Triple("chiva", "🙌", "Chiva")
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 10.dp)
                                .testTag("story_private_reactions_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            quickPrivateReactions.forEach { (key, emoji, label) ->
                                Surface(
                                    onClick = {
                                        onReply(story, "$emoji $label")
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = vybColors.callGlassDockSurface,
                                    border = BorderStroke(0.9.dp, vybColors.callGlassBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("story_quick_reaction_$key")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                        val canSendReply = replyText.trim().isNotEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vybColors.callGlassDockSurface,
                                border = BorderStroke(
                                    width = if (canSendReply) 1.15.dp else 0.9.dp,
                                    color = if (canSendReply) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                                    } else {
                                        vybColors.callGlassBorder
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (replyText.isEmpty()) {
                                        Text(
                                            text = "Comentar historia...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White.copy(alpha = 0.62f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = replyText,
                                        onValueChange = { replyText = it.take(500) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                        keyboardActions = KeyboardActions(
                                            onSend = {
                                                val clean = replyText.trim()
                                                if (clean.isNotEmpty()) {
                                                    replyText = ""
                                                    onReply(story, "💬 Sobre tu historia: $clean")
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("story_reply_input")
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    val clean = replyText.trim()
                                    if (clean.isNotEmpty()) {
                                        replyText = ""
                                        onReply(story, "💬 Sobre tu historia: $clean")
                                    }
                                },
                                enabled = canSendReply,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canSendReply) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            Color(0xB3141822)
                                        }
                                    )
                                    .testTag("story_reply_send_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Enviar comentario al chat",
                                    tint = if (canSendReply) Color.White else Color.White.copy(alpha = 0.45f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet && isMyStory) {
        val viewersSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showViewersSheet = false },
            sheetState = viewersSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("story_viewers_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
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
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Visto por ${externalViewerUids.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Contactos que ya abrieron tu historia",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)

                when {
                    viewersLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(28.dp))
                        }
                    }
                    loadedViewers.isEmpty() -> {
                        Text(
                            text = "Aún nadie ha visto esta historia.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 24.dp)
                        )
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = loadedViewers,
                                key = { it.userId.ifBlank { it.id } }
                            ) { viewer ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(
                                        0.75.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        VybAvatar(
                                            avatarUrl = viewer.avatarUrl,
                                            displayName = viewer.displayName,
                                            size = 40.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = viewer.displayName.ifBlank { "Usuario VYB" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (viewer.username.isNotBlank()) {
                                                Text(
                                                    text = "@${viewer.username}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        val viewerUid = viewer.userId.ifBlank { viewer.id }
                                        if (viewerUid.isNotBlank() && viewerUid != currentUserId) {
                                            Surface(
                                                onClick = {
                                                    showViewersSheet = false
                                                    onMessageViewer(viewer)
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                border = BorderStroke(
                                                    0.75.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("story_viewer_dm_$viewerUid")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                                        contentDescription = "Enviar mensaje a ${viewer.displayName.ifBlank { "Usuario VYB" }}",
                                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Mensaje",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer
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
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showEditCaptionDialog && canEditCaption) {
        VybGlassAlertDialog(
            onDismissRequest = { if (!isSavingCaption) showEditCaptionDialog = false },
            title = { Text("Editar comentario de historia") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Disponible durante los primeros 60 minutos desde la publicación.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = editCaptionDraft,
                        onValueChange = { editCaptionDraft = it.take(300) },
                        label = { Text("Texto o comentario") },
                        placeholder = { Text("Agrega o actualiza el texto...") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("story_edit_caption_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingCaption,
                    onClick = {
                        isSavingCaption = true
                        onEditCaption(story, editCaptionDraft) {
                            isSavingCaption = false
                            showEditCaptionDialog = false
                        }
                    },
                    modifier = Modifier.testTag("story_edit_caption_save_button")
                ) {
                    Text(if (isSavingCaption) "Guardando..." else "Guardar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isSavingCaption,
                    onClick = { showEditCaptionDialog = false }
                ) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteConfirm) {
        com.example.ui.components.VybConfirmDialog(
            title = "Eliminar historia",
            message = "¿Deseas eliminar esta historia? Dejará de ser visible para tus contactos.",
            confirmText = "Eliminar",
            icon = Icons.Filled.DeleteOutline,
            isDestructive = true,
            confirmTestTag = "story_confirm_delete_button",
            onConfirm = {
                showDeleteConfirm = false
                onDeleteStory(story)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}
