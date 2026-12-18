package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import android.widget.Toast
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.asImageBitmap
import com.example.core.ResolvedMediaInfo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.core.BitmapMemoryCache
import com.example.core.MediaUtils
import com.example.data.model.Post
import com.example.data.model.PublicUser
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.data.model.VybConstants
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FeedShimmerSkeleton
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybLogoBadge
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.ZoomableMediaLightbox
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.PostCommentsModalSheet
import com.example.ui.components.VybPostCard
import com.example.ui.components.vybCoachmarkTarget
import com.example.ui.components.resolveVisibleUserStatus
import com.example.ui.components.sharePostExternally
import com.example.ui.components.statusRingColorFor
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybLikeGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.theme.VybPink
import com.example.ui.theme.VybSkyBlue
import com.example.ui.theme.VybViolet
import com.example.ui.viewmodel.FeedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeFeedScreen(
    feedViewModel: FeedViewModel,
    currentUser: PublicUser,
    privateAreaLabel: String?,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onUpdateQuickStatus: (String) -> Unit = {},
    onReplyToStoryAuthor: (authorId: String, authorName: String, authorAvatar: String?, replyText: String) -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    val storiesState by feedViewModel.storiesState.collectAsStateWithLifecycle()
    val postsState by feedViewModel.filteredPostsState.collectAsStateWithLifecycle()
    val searchQuery by feedViewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedHashtag by feedViewModel.selectedHashtag.collectAsStateWithLifecycle()
    val bookmarks by feedViewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val uploadProgress by feedViewModel.uploadProgress.collectAsStateWithLifecycle()
    val uploadStageLabel by feedViewModel.uploadStageLabel.collectAsStateWithLifecycle()
    val publishError by feedViewModel.publishError.collectAsStateWithLifecycle()
    val comments by feedViewModel.commentsState.collectAsStateWithLifecycle()
    val authorProfiles by feedViewModel.authorProfiles.collectAsStateWithLifecycle()
    val hasAddedContacts by feedViewModel.hasAddedContacts.collectAsStateWithLifecycle()
    val recentMediaUris by feedViewModel.recentComposerMediaUris.collectAsStateWithLifecycle()
    val canLoadMoreFeedPosts by feedViewModel.canLoadMoreFeedPosts.collectAsStateWithLifecycle()
    val isLoadingMoreFeedPosts by feedViewModel.isLoadingMoreFeedPosts.collectAsStateWithLifecycle()

    var showSearchBar by remember { mutableStateOf(false) }
    var quickPostText by remember { mutableStateOf("") }
    var showCreatePostModal by remember { mutableStateOf(false) }
    var showCreateStoryModal by remember { mutableStateOf(false) }
    var activeStoryIndex by remember { mutableStateOf<Int?>(null) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var pendingDeletePost by remember { mutableStateOf<Post?>(null) }
    var pendingDeleteComment by remember { mutableStateOf<Pair<String, com.example.data.model.PostComment>?>(null) }
    var lightboxMedia by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        // VYB brand header harmonized with active Light / AMOLED mode & global theme
        val headerBgBrush = if (vybColors.hasCustomBackground) {
            vybColors.customHeaderScrimBrush
        } else {
            vybColors.headerSurfaceBrush
        }
        val headerInk = MaterialTheme.colorScheme.onBackground
        val headerSubInk = vybColors.secondaryText

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBgBrush)
                .testTag("vyb_fixed_brand_header"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isExpanded) 1040.dp else 720.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        VybLogoBadge(size = 42.dp, useActiveTheme = false)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "VYB",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = headerInk
                            )
                            Text(
                                text = "Conecta · Comparte · Vibra",
                                style = MaterialTheme.typography.bodySmall,
                                color = headerSubInk
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        IconButton(
                            onClick = { showSearchBar = !showSearchBar },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(vybColors.tileSurface)
                                .border(1.dp, vybColors.hairlineBorder, CircleShape)
                                .testTag("feed_search_toggle")
                        ) {
                            Icon(
                                imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                                contentDescription = "Buscar publicaciones",
                                tint = headerInk
                            )
                        }
                        IconButton(
                            onClick = { showCreateStoryModal = true },
                            modifier = Modifier
                                .size(48.dp)
                                .vybCoachmarkTarget("home_camera_story")
                                .clip(CircleShape)
                                .background(vybColors.accentBrush)
                                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                .testTag("feed_create_story_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = "Subir foto o historia",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }

        // Collapsible search bar sits cleanly below the fixed brand header over the global background
        Surface(
            color = if (vybColors.hasCustomBackground) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isExpanded) 1040.dp else 720.dp)
                    .fillMaxWidth()
            ) {
                AnimatedVisibility(visible = showSearchBar || !selectedHashtag.isNullOrBlank()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = feedViewModel::setSearchQuery,
                            placeholder = { Text("Filtrar por texto, autor o #etiqueta") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(
                                        onClick = { feedViewModel.setSearchQuery("") },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Limpiar")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("feed_search_input")
                        )
                        selectedHashtag?.let { tag ->
                            Spacer(Modifier.height(6.dp))
                            AssistChip(
                                onClick = { feedViewModel.selectHashtag(null) },
                                label = { Text("#$tag  ✕") }
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
            }
            }
        }

        if (uploadProgress != null) {
            LinearProgressIndicator(
                progress = { uploadProgress ?: 0f },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val activeStories = (storiesState as? UiState.Success)?.data ?: emptyList()

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = if (isExpanded) 1040.dp else 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = 104.dp)
            ) {
                // Horizontal Stories Bar
                item(key = "stories_bar", contentType = "stories_bar") {
                    Surface(
                        color = if (vybColors.hasCustomBackground) {
                            MaterialTheme.colorScheme.surface.copy(alpha = if (vybColors.isDark) 0.84f else 0.90f)
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                item(key = "add_story_tile", contentType = "add_story") {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clickable { showCreateStoryModal = true }
                                            .testTag("add_story_button")
                                    ) {
                                        Box(modifier = Modifier.size(64.dp)) {
                                            VybAvatar(
                                                avatarUrl = currentUser.avatarUrl,
                                                displayName = currentUser.displayName,
                                                size = 64.dp,
                                                showGradientRing = true
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(vybColors.accentBrush)
                                                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Filled.Add,
                                                    contentDescription = "Subir historia",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Tu historia",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                itemsIndexed(
                                    items = activeStories,
                                    key = { _, s -> s.id },
                                    contentType = { _, _ -> "story_item" }
                                ) { idx, story ->
                                    val isUnseen = currentUser.userId !in story.viewerUids
                                    val liveAuthor = authorProfiles[story.authorId]
                                    val resolvedAvatar = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: story.authorAvatarUrl
                                    val resolvedName = liveAuthor?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(74.dp)
                                            .clickable {
                                                feedViewModel.markStoryViewed(story)
                                                activeStoryIndex = idx
                                            }
                                    ) {
                                        VybAvatar(
                                            avatarUrl = resolvedAvatar,
                                            displayName = resolvedName,
                                            size = 64.dp,
                                            showGradientRing = isUnseen
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = resolvedName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isUnseen) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isUnseen) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                vybColors.secondaryText
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                        }
                    }
                }

                // Quick Wall Composer
                item(key = "quick_composer", contentType = "quick_composer") {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
                            border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .vybCoachmarkTarget("home_post_composer")
                        ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                VybAvatar(
                                    avatarUrl = currentUser.avatarUrl,
                                    displayName = currentUser.displayName,
                                    size = 40.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                OutlinedTextField(
                                    value = quickPostText,
                                    onValueChange = { quickPostText = it },
                                    placeholder = { Text("¿Qué estás creando o compartiendo hoy?") },
                                    maxLines = 3,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_post_input")
                                )
                                Spacer(Modifier.width(8.dp))
                                val canSendQuick = quickPostText.isNotBlank() && uploadProgress == null
                                IconButton(
                                    onClick = {
                                        feedViewModel.publishPost(
                                            context = context,
                                            author = currentUser,
                                            text = quickPostText,
                                            tagsRaw = "",
                                            mediaUri = null,
                                            reportToSnackbar = true,
                                            onSuccess = { quickPostText = "" }
                                        )
                                    },
                                    enabled = canSendQuick,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .graphicsLayer { alpha = if (canSendQuick) 1f else 0.45f }
                                        .clip(CircleShape)
                                        .background(
                                            if (canSendQuick) vybColors.accentBrush
                                            else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                        .testTag("quick_post_send")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Publicar",
                                        tint = if (canSendQuick) Color.White else vybColors.secondaryText
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { showCreatePostModal = true },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Filled.PermMedia, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Foto, video y etiquetas")
                                }
                            }
                        }
                        }
                    }
                }

                // Feed Posts
                when (val state = postsState) {
                    is UiState.Loading -> {
                        item {
                            FeedShimmerSkeleton()
                        }
                    }
                    is UiState.Error -> {
                        item {
                            EmptyStateView(
                                title = "No se pudo cargar el muro",
                                subtitle = state.message,
                                actionLabel = "Reintentar",
                                onAction = { feedViewModel.refreshFeed() }
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            val hasFilter = searchQuery.isNotBlank() || !selectedHashtag.isNullOrBlank()
                            item {
                                EmptyStateView(
                                    title = when {
                                        hasFilter -> "Sin resultados en tu red"
                                        !hasAddedContacts -> "Solo visible para tus contactos"
                                        else -> "Tu muro está listo para vibrar"
                                    },
                                    subtitle = when {
                                        hasFilter -> "Ninguna publicación tuya o de tus contactos agregados coincide con la búsqueda."
                                        !hasAddedContacts -> "Aún no tienes contactos agregados ni publicaciones propias. Agrega contactos en VYB para ver sus publicaciones e historias, o comparte la primera."
                                        else -> "Aún no hay publicaciones tuyas ni de tus contactos agregados. Comparte la primera idea, foto o video."
                                    },
                                    illustration = if (!hasAddedContacts && !hasFilter) {
                                        EmptyIllustrationKind.CONTACTS
                                    } else {
                                        EmptyIllustrationKind.MEDIA
                                    },
                                    actionLabel = if (hasFilter) null else "Crear publicación",
                                    onAction = if (hasFilter) null else {
                                        { showCreatePostModal = true }
                                    }
                                )
                            }
                        } else {
                            val sharePostAction: (Post) -> Unit = { targetPost ->
                                sharePostExternally(context, targetPost) {
                                    feedViewModel.sharePost(targetPost.id)
                                }
                            }

                            if (isExpanded) {
                                items(
                                    items = state.data.chunked(2),
                                    key = { row -> row.first().id },
                                    contentType = { "post_grid_row" }
                                ) { rowPosts ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 6.dp)
                                            .animateItem(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        rowPosts.forEach { post ->
                                            val liveAuthor = authorProfiles[post.authorId]
                                                ?: if (post.authorId == currentUser.userId) currentUser else null
                                            val authorAvatarOverride = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() }
                                            val authorStatus = resolveVisibleUserStatus(liveAuthor)
                                            VybPostCard(
                                                post = post,
                                                currentUserId = currentUser.userId,
                                                authorAvatarUrlOverride = authorAvatarOverride,
                                                authorStatus = authorStatus,
                                                isBookmarked = post.id in bookmarks,
                                                onReact = { reactionKey ->
                                                    feedViewModel.togglePostReaction(post, reactionKey)
                                                },
                                                onComment = {
                                                    activeCommentsPost = post
                                                    feedViewModel.openComments(post.id)
                                                },
                                                onShare = { sharePostAction(post) },
                                                onBookmark = { feedViewModel.toggleBookmark(post.id) },
                                                onDeletePost = { pendingDeletePost = post },
                                                onTagClick = { tag -> feedViewModel.selectHashtag(tag) },
                                                onMediaClick = {
                                                    lightboxMedia = Triple(post.mediaType, post.mediaPreviewData, post.mediaId)
                                                },
                                                outerPadding = PaddingValues(0.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowPosts.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(
                                    items = state.data,
                                    key = { it.id },
                                    contentType = { "post_card" }
                                ) { post ->
                                    val liveAuthor = authorProfiles[post.authorId]
                                        ?: if (post.authorId == currentUser.userId) currentUser else null
                                    val authorAvatarOverride = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() }
                                    val authorStatus = resolveVisibleUserStatus(liveAuthor)
                                    VybPostCard(
                                        post = post,
                                        currentUserId = currentUser.userId,
                                        authorAvatarUrlOverride = authorAvatarOverride,
                                        authorStatus = authorStatus,
                                        isBookmarked = post.id in bookmarks,
                                        onReact = { reactionKey ->
                                            feedViewModel.togglePostReaction(post, reactionKey)
                                        },
                                        onComment = {
                                            activeCommentsPost = post
                                            feedViewModel.openComments(post.id)
                                        },
                                        onShare = { sharePostAction(post) },
                                        onBookmark = { feedViewModel.toggleBookmark(post.id) },
                                        onDeletePost = { pendingDeletePost = post },
                                        onTagClick = { tag -> feedViewModel.selectHashtag(tag) },
                                        onMediaClick = {
                                            lightboxMedia = Triple(post.mediaType, post.mediaPreviewData, post.mediaId)
                                        },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }

                            if (canLoadMoreFeedPosts) {
                                item(key = "load_more_posts_btn", contentType = "pagination_control") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = { feedViewModel.loadMoreFeedPosts() },
                                            enabled = !isLoadingMoreFeedPosts,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("load_more_posts_button")
                                        ) {
                                            if (isLoadingMoreFeedPosts) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Cargando publicaciones...")
                                            } else {
                                                Text("Cargar más publicaciones")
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
    }

    if (showCreatePostModal) {
        val mentionCandidates = remember(authorProfiles, currentUser) {
            (authorProfiles.values.toList() + currentUser)
                .filter { it.username.isNotBlank() }
                .distinctBy { it.username.lowercase() }
        }
        CreatePostBottomSheet(
            defaultLocation = privateAreaLabel ?: currentUser.locationLabel.orEmpty(),
            recentMediaUris = recentMediaUris,
            mentionCandidates = mentionCandidates,
            uploadProgress = uploadProgress,
            uploadStageLabel = uploadStageLabel,
            publishError = publishError,
            onClearError = feedViewModel::clearPublishError,
            onRememberMediaUri = feedViewModel::rememberComposerMediaUri,
            onDismiss = {
                feedViewModel.clearPublishError()
                showCreatePostModal = false
            },
            onPublish = { text, tags, uri, locationLabel ->
                feedViewModel.publishPost(
                    context = context,
                    author = currentUser,
                    text = text,
                    tagsRaw = tags,
                    mediaUri = uri,
                    locationLabel = locationLabel
                ) {
                    showCreatePostModal = false
                }
            }
        )
    }

    if (showCreateStoryModal) {
        CreateStoryBottomSheet(
            defaultLocation = privateAreaLabel ?: currentUser.locationLabel.orEmpty(),
            recentMediaUris = recentMediaUris,
            uploadProgress = uploadProgress,
            uploadStageLabel = uploadStageLabel,
            publishError = publishError,
            onClearError = feedViewModel::clearPublishError,
            onRememberMediaUri = feedViewModel::rememberComposerMediaUri,
            onDismiss = {
                feedViewModel.clearPublishError()
                showCreateStoryModal = false
            },
            onPublish = { uri, caption, loc ->
                feedViewModel.publishStory(context, currentUser, uri, caption, loc) {
                    showCreateStoryModal = false
                }
            }
        )
    }

    val storyList = (storiesState as? UiState.Success)?.data ?: emptyList()
    activeStoryIndex?.let { index ->
        if (index in storyList.indices) {
            StoryViewerDialog(
                stories = storyList,
                startIndex = index,
                currentUserId = currentUser.userId,
                authorProfiles = authorProfiles,
                onViewed = { feedViewModel.markStoryViewed(it) },
                loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
                loadViewers = { story -> feedViewModel.loadStoryViewers(story.viewerUids, story.authorId) },
                onEditCaption = { story, updatedCaption, done ->
                    feedViewModel.updateStoryCaption(story, updatedCaption, done)
                },
                onDeleteStory = { story ->
                    feedViewModel.deleteStory(story) {
                        if (storyList.size <= 1) {
                            activeStoryIndex = null
                        } else {
                            activeStoryIndex = index.coerceAtMost(storyList.size - 2)
                        }
                    }
                },
                onReply = { story, text ->
                    activeStoryIndex = null
                    val liveAuthor = authorProfiles[story.authorId]
                    val resolvedName = liveAuthor?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName
                    val resolvedAvatar = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: story.authorAvatarUrl
                    onReplyToStoryAuthor(story.authorId, resolvedName, resolvedAvatar, text)
                },
                onDismiss = { activeStoryIndex = null }
            )
        }
    }

    activeCommentsPost?.let { post ->
        PostCommentsModalSheet(
            post = post,
            comments = comments,
            currentUserId = currentUser.userId,
            onDismiss = {
                activeCommentsPost = null
                feedViewModel.openComments(null)
            },
            onSendComment = { text, onSent ->
                feedViewModel.addComment(post.id, currentUser, text, onSent)
            },
            onRequestDeleteComment = { comment ->
                pendingDeleteComment = post.id to comment
            }
        )
    }

    lightboxMedia?.let { (type, preview, mediaId) ->
        ZoomableMediaLightbox(
            mediaType = type,
            previewDataUri = preview,
            mediaId = mediaId,
            loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
            onDismiss = { lightboxMedia = null }
        )
    }

    pendingDeletePost?.let { postToDelete ->
        com.example.ui.components.VybConfirmDialog(
            title = "Eliminar publicación",
            message = "¿Deseas eliminar esta publicación por completo? Sus comentarios también se borrarán.",
            confirmText = "Eliminar",
            icon = Icons.Filled.DeleteOutline,
            isDestructive = true,
            confirmTestTag = "confirm_delete_post_button",
            onConfirm = {
                pendingDeletePost = null
                if (activeCommentsPost?.id == postToDelete.id) {
                    activeCommentsPost = null
                    feedViewModel.openComments(null)
                }
                feedViewModel.deletePost(postToDelete)
            },
            onDismiss = { pendingDeletePost = null }
        )
    }

    pendingDeleteComment?.let { (postId, commentToDelete) ->
        com.example.ui.components.VybConfirmDialog(
            title = "Eliminar comentario",
            message = "¿Deseas eliminar este comentario?",
            confirmText = "Eliminar",
            icon = Icons.Filled.DeleteOutline,
            isDestructive = true,
            confirmTestTag = "confirm_delete_comment_button",
            onConfirm = {
                pendingDeleteComment = null
                feedViewModel.deleteComment(postId, commentToDelete)
            },
            onDismiss = { pendingDeleteComment = null }
        )
    }
}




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

    LaunchedEffect(showViewersSheet, story.id, externalViewerUids) {
        if (showViewersSheet && isMyStory) {
            viewersLoading = true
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
        onViewed(story)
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
                if (story.mediaType == "video") {
                    val f = videoFile
                    if (f != null) {
                        val exo = remember(f) {
                            ExoPlayer.Builder(context).build().apply {
                                setMediaItem(MediaItem.fromUri(f.toURI().toString()))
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
                            factory = { ctx -> PlayerView(ctx).apply { player = exo; useController = false } },
                            onRelease = { pv -> pv.player = null },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.align(Alignment.Center)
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
                            modifier = Modifier.weight(1f).height(3.dp).clip(CircleShape)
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
                        Surface(
                            onClick = { if (isMyStory) showViewersSheet = true },
                            enabled = isMyStory,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = if (isMyStory) 0.56f else 0.36f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = if (isMyStory) 0.32f else 0.18f)),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("story_viewers_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Visibility,
                                    contentDescription = if (isMyStory) "Ver quién vio la historia" else "Vistas",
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
                        top = 36.dp,
                        bottom = if (isMyStory) 36.dp else 20.dp,
                        start = 16.dp,
                        end = 16.dp
                    )
            ) {
                val captionText = story.caption?.trim().orEmpty()
                if (captionText.isNotBlank()) {
                    val captionScrollState = rememberScrollState()
                    val canToggleExpand = captionHasOverflow || isCaptionExpanded
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xB80E1018),
                                        Color(0xCC0A0B12)
                                    )
                                )
                            )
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
                    Spacer(Modifier.height(if (isMyStory) 8.dp else 16.dp))
                }
                if (!isMyStory) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = replyText,
                            onValueChange = { replyText = it },
                            placeholder = {
                                Text(
                                    "Responder por mensaje directo...",
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color.White,
                                focusedBorderColor = Color.White.copy(alpha = 0.85f),
                                unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                                focusedContainerColor = Color.White.copy(alpha = 0.14f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("story_reply_input")
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                if (replyText.isNotBlank()) onReply(story, replyText)
                            },
                            enabled = replyText.isNotBlank(),
                            modifier = Modifier
                                .size(48.dp)
                                .background(LocalVybColors.current.accentBrush, CircleShape)
                                .testTag("story_reply_send_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar respuesta",
                                tint = Color.White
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
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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
        AlertDialog(
            onDismissRequest = { if (!isSavingCaption) showEditCaptionDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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


