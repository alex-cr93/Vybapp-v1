package com.example.ui.screens

import android.media.MediaMetadataRetriever
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.BitmapMemoryCache
import com.example.data.model.PublicUser
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StoriesWallShimmerSkeleton
import com.example.ui.components.VybAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVybColors
import com.example.ui.viewmodel.FeedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Grouped contact stories model for a single card on the 2-column Masonry Stories Wall.
 */
@Immutable
data class StoryWallContactGroup(
    val authorId: String,
    val displayName: String,
    val username: String,
    val avatarUrl: String?,
    val stories: List<Story>,
    val coverStory: Story,
    val hasUnseen: Boolean,
    val firstUnseenIndex: Int,
    val latestTimestampMs: Long
)

/**
 * Groups non-expired stories by contact author (excluding currentUserId) and sorts them:
 * 1) Unseen contacts first (newest -> oldest)
 * 2) Seen contacts at the end (newest -> oldest)
 */
fun buildStoryWallContactGroups(
    stories: List<Story>,
    currentUserId: String,
    authorProfiles: Map<String, PublicUser> = emptyMap(),
    nowMs: Long = System.currentTimeMillis()
): List<StoryWallContactGroup> {
    val active = stories.filter { story ->
        story.active &&
            story.authorId.isNotBlank() &&
            story.authorId != currentUserId &&
            (story.expiresAt == null || story.expiresAt.toDate().time > nowMs)
    }
    return active
        .groupBy { it.authorId }
        .map { (authorId, authorStories) ->
            val chronological = authorStories.sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            val latest = chronological.last()
            val liveProfile = authorProfiles[authorId]
            val resolvedName = liveProfile?.displayName?.takeIf { it.isNotBlank() }
                ?: latest.authorName.ifBlank { "Usuario VYB" }
            val resolvedUsername = liveProfile?.username?.takeIf { it.isNotBlank() }
                ?: latest.authorUsername
            val resolvedAvatar = liveProfile?.avatarUrl?.takeIf { it.isNotBlank() }
                ?: latest.authorAvatarUrl
            val firstUnseen = chronological.indexOfFirst { story ->
                currentUserId.isBlank() || currentUserId !in story.viewerUids
            }
            val hasUnseen = firstUnseen >= 0
            StoryWallContactGroup(
                authorId = authorId,
                displayName = resolvedName,
                username = resolvedUsername,
                avatarUrl = resolvedAvatar,
                stories = chronological,
                coverStory = latest,
                hasUnseen = hasUnseen,
                firstUnseenIndex = if (hasUnseen) firstUnseen else 0,
                latestTimestampMs = latest.createdAt?.toDate()?.time ?: 0L
            )
        }
        .sortedWith(
            compareByDescending<StoryWallContactGroup> { it.hasUnseen }
                .thenByDescending { it.latestTimestampMs }
        )
}

/**
 * Filters grouped contact stories by display name, @username, or caption text.
 */
fun filterStoryWallContactGroups(
    groups: List<StoryWallContactGroup>,
    query: String
): List<StoryWallContactGroup> {
    val clean = query.trim().lowercase().removePrefix("@")
    if (clean.isEmpty()) return groups
    return groups.filter { group ->
        group.displayName.lowercase().contains(clean) ||
            group.username.lowercase().contains(clean) ||
            group.stories.any { it.caption?.lowercase()?.contains(clean) == true }
    }
}

/**
 * Deterministic staggered card heights creating a lively asymmetric 2-column masonry rhythm
 * right after the slightly more compact "Tu historia" card.
 */
fun resolveStaggeredStoryHeightDp(index: Int): Dp {
    val pattern = intArrayOf(266, 232, 276, 224, 254, 240)
    return pattern[index.coerceAtLeast(0) % pattern.size].dp
}

private val YOUR_STORY_CARD_HEIGHT = 204.dp

@Composable
fun StoriesWallScreen(
    feedViewModel: FeedViewModel,
    currentUser: PublicUser,
    privateAreaLabel: String?,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onReplyToStoryAuthor: (authorId: String, authorName: String, authorAvatar: String?, replyText: String) -> Unit,
    onMessageStoryViewer: (viewerUid: String, viewerName: String, viewerAvatar: String?) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    val storiesState by feedViewModel.storiesState.collectAsStateWithLifecycle()
    val postsState by feedViewModel.filteredPostsState.collectAsStateWithLifecycle()
    val bookmarkedPostIds by feedViewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val selectedHashtag by feedViewModel.selectedHashtag.collectAsStateWithLifecycle()
    val commentsState by feedViewModel.commentsState.collectAsStateWithLifecycle()
    val canLoadMoreFeedPosts by feedViewModel.canLoadMoreFeedPosts.collectAsStateWithLifecycle()
    val isLoadingMoreFeedPosts by feedViewModel.isLoadingMoreFeedPosts.collectAsStateWithLifecycle()
    val authorProfiles by feedViewModel.authorProfiles.collectAsStateWithLifecycle()
    val recentMediaUris by feedViewModel.recentComposerMediaUris.collectAsStateWithLifecycle()
    val uploadProgress by feedViewModel.uploadProgress.collectAsStateWithLifecycle()
    val uploadStageLabel by feedViewModel.uploadStageLabel.collectAsStateWithLifecycle()
    val publishError by feedViewModel.publishError.collectAsStateWithLifecycle()

    var selectedHubTab by remember { mutableStateOf(VybSocialHubTab.STORIES) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateStoryModal by remember { mutableStateOf(false) }
    var showCreatePostModal by remember { mutableStateOf(false) }
    var activeCommentsPost by remember { mutableStateOf<com.example.data.model.Post?>(null) }
    var viewerPayload by remember { mutableStateOf<Pair<List<Story>, Int>?>(null) }
    var quickCommentGroup by remember { mutableStateOf<StoryWallContactGroup?>(null) }

    val allStories = (storiesState as? UiState.Success)?.data ?: emptyList()
    val allPosts = (postsState as? UiState.Success)?.data ?: emptyList()
    val nowMs = System.currentTimeMillis()
    val myStories = remember(allStories, currentUser.userId) {
        allStories
            .filter { story ->
                story.active &&
                    story.authorId == currentUser.userId &&
                    (story.expiresAt == null || story.expiresAt.toDate().time > nowMs)
            }
            .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
    }
    val contactGroups = remember(allStories, currentUser.userId, authorProfiles) {
        buildStoryWallContactGroups(
            stories = allStories,
            currentUserId = currentUser.userId,
            authorProfiles = authorProfiles
        )
    }
    val filteredContactGroups = remember(contactGroups, searchQuery) {
        filterStoryWallContactGroups(contactGroups, searchQuery)
    }

    val headerBgBrush = if (vybColors.hasCustomBackground) {
        vybColors.customHeaderScrimBrush
    } else {
        vybColors.headerSurfaceBrush
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top editorial brand header ("VYB" gradient + "Muro de Historias" + Camera+ & Search)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBgBrush)
                    .testTag("stories_wall_header"),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = if (isExpanded) 1080.dp else 720.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "VYB",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    brush = vybColors.horizontalAccentBrush,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.4.sp,
                                    fontSize = 15.sp
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = when (selectedHubTab) {
                                    VybSocialHubTab.STORIES -> "Muro de Historias"
                                    VybSocialHubTab.FEED -> "Feed Social"
                                    VybSocialHubTab.DISCOVER -> "Descubrir"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("stories_wall_title")
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    if (selectedHubTab == VybSocialHubTab.FEED) {
                                        showCreatePostModal = true
                                    } else {
                                        showCreateStoryModal = true
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(vybColors.accentBrush)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    .testTag("stories_wall_camera_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddAPhoto,
                                    contentDescription = if (selectedHubTab == VybSocialHubTab.FEED) "Crear publicación" else "Crear y subir historia",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    showSearchBar = !showSearchBar
                                    if (!showSearchBar) {
                                        searchQuery = ""
                                        feedViewModel.setSearchQuery("")
                                    }
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(vybColors.glassSurface)
                                    .border(0.9.dp, vybColors.glassBorderBrush, CircleShape)
                                    .testTag("stories_wall_search_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showSearchBar) Icons.Filled.Close else Icons.Filled.Search,
                                    contentDescription = if (showSearchBar) "Cerrar búsqueda" else "Buscar historias",
                                    tint = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showSearchBar,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                searchQuery = it
                                feedViewModel.setSearchQuery(it)
                            },
                            placeholder = {
                                Text(
                                    text = if (selectedHubTab == VybSocialHubTab.FEED) {
                                        "Buscar publicaciones o #hashtags..."
                                    } else {
                                        "Buscar contactos con historias activas..."
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = vybColors.secondaryText
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            searchQuery = ""
                                            feedViewModel.setSearchQuery("")
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("stories_wall_search_clear")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Limpiar búsqueda"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = vybColors.glassBorderHighlight,
                                focusedContainerColor = vybColors.glassSurface,
                                unfocusedContainerColor = vybColors.glassSurface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                .testTag("stories_wall_search_input")
                        )
                    }

                    VybSocialHubTabBar(
                        selectedTab = selectedHubTab,
                        onSelectTab = { selectedHubTab = it }
                    )
                    HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                }
            }

            if (uploadProgress != null) {
                LinearProgressIndicator(
                    progress = { uploadProgress ?: 0f },
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stories_wall_upload_progress")
                )
            }

            // Social Hub content: Stories Wall / Social Feed / Discover
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                when (selectedHubTab) {
                    VybSocialHubTab.FEED -> {
                        VybSocialFeedSection(
                            postsState = postsState,
                            currentUser = currentUser,
                            authorProfiles = authorProfiles,
                            bookmarkedPostIds = bookmarkedPostIds,
                            selectedHashtag = selectedHashtag,
                            canLoadMore = canLoadMoreFeedPosts,
                            isLoadingMore = isLoadingMoreFeedPosts,
                            onSelectHashtag = { tag -> feedViewModel.selectHashtag(tag) },
                            onOpenCreatePost = { showCreatePostModal = true },
                            onToggleLike = { post -> feedViewModel.toggleLike(post) },
                            onToggleReaction = { post, key -> feedViewModel.togglePostReaction(post, key) },
                            onToggleBookmark = { postId -> feedViewModel.toggleBookmark(postId) },
                            onOpenComments = { post ->
                                activeCommentsPost = post
                                feedViewModel.openComments(post.id)
                            },
                            onDeletePost = { post -> feedViewModel.deletePost(post) },
                            onMessageAuthor = { uid, name, avatar ->
                                onMessageStoryViewer(uid, name, avatar)
                            },
                            onLoadMore = { feedViewModel.loadMoreFeedPosts() },
                            modifier = Modifier.widthIn(max = if (isExpanded) 860.dp else 720.dp)
                        )
                    }
                    VybSocialHubTab.DISCOVER -> {
                        VybDiscoverSection(
                            posts = allPosts,
                            storyGroups = contactGroups,
                            onSelectHashtagAndOpenFeed = { tag ->
                                feedViewModel.selectHashtag(tag)
                                selectedHubTab = VybSocialHubTab.FEED
                            },
                            onOpenStoryGroup = { group ->
                                viewerPayload = group.stories to group.firstUnseenIndex
                            },
                            onMessageCreator = { uid, name, avatar ->
                                onMessageStoryViewer(uid, name, avatar)
                            },
                            onOpenCreatePost = { showCreatePostModal = true },
                            onOpenCreateStory = { showCreateStoryModal = true },
                            modifier = Modifier.widthIn(max = if (isExpanded) 860.dp else 720.dp)
                        )
                    }
                    VybSocialHubTab.STORIES -> when (storiesState) {
                    UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            StoriesWallShimmerSkeleton(
                                modifier = Modifier
                                    .widthIn(max = if (isExpanded) 1080.dp else 720.dp)
                                    .fillMaxWidth()
                            )
                        }
                    }

                    is UiState.Error -> {
                        val errMsg = (storiesState as UiState.Error).message
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateView(
                                title = "No se pudieron cargar las historias",
                                subtitle = errMsg,
                                illustration = EmptyIllustrationKind.MEDIA
                            )
                        }
                    }

                    is UiState.Success -> {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(if (isExpanded) 3 else 2),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 12.dp,
                                bottom = 136.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalItemSpacing = 12.dp,
                            modifier = Modifier
                                .widthIn(max = if (isExpanded) 1080.dp else 720.dp)
                                .fillMaxSize()
                                .testTag("stories_masonry_grid")
                        ) {
                            // 1. Fixed top-left card: "Tu historia"
                            item(key = "your_story_fixed_card") {
                                YourStoryMasonryCard(
                                    currentUser = currentUser,
                                    myStories = myStories,
                                    loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
                                    onOpenOwnStory = {
                                        if (myStories.isNotEmpty()) {
                                            viewerPayload = myStories to 0
                                        } else {
                                            showCreateStoryModal = true
                                        }
                                    },
                                    onAddNewStory = { showCreateStoryModal = true }
                                )
                            }

                            // 2 & 3. Contact story cards (Unseen newest->oldest, then Seen newest->oldest)
                            itemsIndexed(
                                items = filteredContactGroups,
                                key = { _, group -> "story_contact_${group.authorId}" }
                            ) { index, group ->
                                ContactStoryMasonryCard(
                                    group = group,
                                    cardHeight = resolveStaggeredStoryHeightDp(index),
                                    loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
                                    onClick = {
                                        viewerPayload = group.stories to group.firstUnseenIndex
                                    },
                                    onQuickComment = {
                                        quickCommentGroup = group
                                    }
                                )
                            }

                            // Empty search results or empty contacts hint spanning full width
                            if (searchQuery.isNotBlank() && filteredContactGroups.isEmpty()) {
                                item(
                                    key = "stories_search_empty",
                                    span = StaggeredGridItemSpan.FullLine
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = vybColors.glassCardSurface,
                                        border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp)
                                            .testTag("stories_wall_search_empty")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 22.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "Sin historias para \"$searchQuery\"",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "No hay contactos con historias activas que coincidan con tu búsqueda.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = vybColors.secondaryText,
                                                textAlign = TextAlign.Center
                                            )
                                            Button(
                                                onClick = { searchQuery = "" },
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            ) {
                                                Text("Limpiar búsqueda", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            } else if (searchQuery.isBlank() && contactGroups.isEmpty()) {
                                item(
                                    key = "stories_contacts_empty_hint",
                                    span = StaggeredGridItemSpan.FullLine
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(22.dp),
                                        color = vybColors.glassCardSurface,
                                        border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 6.dp)
                                            .testTag("stories_wall_empty_contacts")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "Aún no hay historias de tus contactos",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "Cuando tus contactos compartan fotos o videos de 24 horas aparecerán aquí en tu muro.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = vybColors.secondaryText,
                                                textAlign = TextAlign.Center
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
            },
            onPublishWithStickers = { uri, caption, loc, music, pollQ, pollOpts ->
                feedViewModel.publishStory(
                    context = context,
                    author = currentUser,
                    mediaUri = uri,
                    caption = caption,
                    locationLabel = loc,
                    onSuccess = { showCreateStoryModal = false },
                    musicTrackLabel = music,
                    pollQuestion = pollQ,
                    pollOptions = pollOpts
                )
            }
        )
    }

    if (showCreatePostModal) {
        VybPostComposerSheet(
            privateAreaLabel = privateAreaLabel ?: currentUser.locationLabel,
            onDismiss = { showCreatePostModal = false },
            onPublish = { postText, tagsRaw, mediaUri, locLabel ->
                feedViewModel.publishPost(
                    context = context,
                    author = currentUser,
                    text = postText,
                    tagsRaw = tagsRaw,
                    mediaUri = mediaUri,
                    locationLabel = locLabel,
                    reportToSnackbar = true,
                    onSuccess = { selectedHubTab = VybSocialHubTab.FEED }
                )
            }
        )
    }

    activeCommentsPost?.let { targetPost ->
        VybPostCommentsSheet(
            post = targetPost,
            comments = commentsState,
            currentUserId = currentUser.userId,
            onDismiss = {
                activeCommentsPost = null
                feedViewModel.openComments(null)
            },
            onAddComment = { commentText ->
                feedViewModel.addComment(targetPost.id, currentUser, commentText)
            },
            onDeleteComment = { comment ->
                feedViewModel.deleteComment(targetPost.id, comment)
            }
        )
    }

    viewerPayload?.let { (stories, startIndex) ->
        StoryViewerDialog(
            stories = stories,
            startIndex = startIndex,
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
                    val remaining = stories.filterNot { it.id == story.id }
                    viewerPayload = if (remaining.isEmpty()) {
                        null
                    } else {
                        remaining to startIndex.coerceAtMost(remaining.lastIndex)
                    }
                }
            },
            onReply = { story, text ->
                viewerPayload = null
                val liveAuthor = authorProfiles[story.authorId]
                val resolvedName = liveAuthor?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName
                val resolvedAvatar = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: story.authorAvatarUrl
                onReplyToStoryAuthor(story.authorId, resolvedName, resolvedAvatar, text)
            },
            onMessageViewer = { viewer ->
                viewerPayload = null
                val targetUid = viewer.userId.ifBlank { viewer.id }
                if (targetUid.isNotBlank()) {
                    onMessageStoryViewer(
                        targetUid,
                        viewer.displayName.ifBlank { "Usuario VYB" },
                        viewer.avatarUrl
                    )
                }
            },
            onVotePoll = { story, optIdx ->
                feedViewModel.voteStoryPoll(story, optIdx)
            },
            onDismiss = { viewerPayload = null }
        )
    }

    quickCommentGroup?.let { targetGroup ->
        QuickStoryCommentBottomSheet(
            group = targetGroup,
            onSendComment = { commentText ->
                val clean = commentText.trim()
                if (clean.isNotEmpty()) {
                    quickCommentGroup = null
                    val liveAuthor = authorProfiles[targetGroup.authorId]
                    val resolvedName = liveAuthor?.displayName?.takeIf { it.isNotBlank() } ?: targetGroup.displayName
                    val resolvedAvatar = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: targetGroup.avatarUrl
                    onReplyToStoryAuthor(
                        targetGroup.authorId,
                        resolvedName,
                        resolvedAvatar,
                        "💬 Sobre tu historia: $clean"
                    )
                }
            },
            onDismiss = { quickCommentGroup = null }
        )
    }
}

@Composable
private fun YourStoryMasonryCard(
    currentUser: PublicUser,
    myStories: List<Story>,
    loadFullMediaFile: suspend (String) -> File?,
    onOpenOwnStory: () -> Unit,
    onAddNewStory: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val hasActiveStory = myStories.isNotEmpty()
    val latestOwnStory = myStories.lastOrNull()
    val cardShape = RoundedCornerShape(20.dp)

    Surface(
        shape = cardShape,
        color = vybColors.glassCardSurface,
        border = BorderStroke(
            width = if (hasActiveStory) 1.5.dp else 0.9.dp,
            brush = if (hasActiveStory) vybColors.horizontalAccentBrush else vybColors.glassBorderBrush
        ),
        tonalElevation = if (vybColors.isDark) 0.dp else 2.dp,
        shadowElevation = if (vybColors.isDark) 0.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(YOUR_STORY_CARD_HEIGHT)
            .clip(cardShape)
            .clickable(onClick = onOpenOwnStory)
            .testTag("your_story_card")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (latestOwnStory != null) {
                StoryCardBackdropMedia(
                    story = latestOwnStory,
                    fallbackTitle = currentUser.displayName,
                    loadFullMediaFile = loadFullMediaFile
                )
            } else {
                // Stylized active-theme gradient backdrop when no active story exists yet
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(vybColors.accentBrush)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    center = Offset(120f, 120f),
                                    radius = 420f
                                )
                            )
                    )
                }
            }

            // Bottom dark scrim for guaranteed crisp white text contrast
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.42f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            // Top-left avatar + white circular "+" badge (48dp touch area when user already has active story)
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(54.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onAddNewStory)
                    .testTag("your_story_add_plus_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(44.dp)) {
                    VybAvatar(
                        avatarUrl = currentUser.avatarUrl,
                        displayName = currentUser.displayName,
                        size = 42.dp,
                        showStoryRing = hasActiveStory,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .border(
                                width = if (hasActiveStory) 0.dp else 2.dp,
                                color = Color.White.copy(alpha = 0.92f),
                                shape = CircleShape
                            )
                    )
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.5.dp, Color.Black.copy(alpha = 0.12f)),
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Añadir historia",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Optional active story count badge top-right
            if (myStories.size > 1) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.46f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${myStories.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Bottom-left text: "Tu historia" bold white + "Añadir historia" directly below
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Text(
                    text = "Tu historia",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Añadir historia",
                    style = MaterialTheme.typography.bodySmall.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.50f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    ),
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ContactStoryMasonryCard(
    group: StoryWallContactGroup,
    cardHeight: Dp,
    loadFullMediaFile: suspend (String) -> File?,
    onClick: () -> Unit,
    onQuickComment: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val cardShape = RoundedCornerShape(20.dp)
    val neutralSeenRingColor = Color(0xFFB4BAC6).copy(alpha = 0.72f)

    Surface(
        shape = cardShape,
        color = vybColors.glassCardSurface,
        border = BorderStroke(
            width = 0.9.dp,
            brush = vybColors.glassBorderBrush
        ),
        tonalElevation = if (vybColors.isDark) 0.dp else 2.dp,
        shadowElevation = if (vybColors.isDark) 0.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(cardHeight)
            .clip(cardShape)
            .clickable(onClick = onClick)
            .testTag("story_contact_card_${group.authorId}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Full-bleed crisp photo or video frame (or active-theme gradient for text-only stories)
            StoryCardBackdropMedia(
                story = group.coverStory,
                fallbackTitle = group.displayName,
                loadFullMediaFile = loadFullMediaFile
            )

            // Subtle top dark gradient scrim for crisp contrast on bright or dark photos
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.70f),
                                Color.Black.copy(alpha = 0.34f),
                                Color.Transparent
                            )
                        )
                    )
            )

            // Top-left avatar + name + relative time
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 38.dp, top = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .then(
                            if (group.hasUnseen) {
                                Modifier.border(
                                    width = 2.5.dp,
                                    brush = vybColors.horizontalAccentBrush,
                                    shape = CircleShape
                                )
                            } else {
                                Modifier.border(
                                    width = 1.75.dp,
                                    color = neutralSeenRingColor,
                                    shape = CircleShape
                                )
                            }
                        )
                        .padding(3.dp)
                        .testTag(
                            if (group.hasUnseen) {
                                "story_ring_unseen_${group.authorId}"
                            } else {
                                "story_ring_seen_${group.authorId}"
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    VybAvatar(
                        avatarUrl = group.avatarUrl,
                        displayName = group.displayName,
                        size = 38.dp
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = group.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.65f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 4f
                        )
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatRelativeTime(group.coverStory.createdAt),
                    style = MaterialTheme.typography.labelSmall.copy(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.55f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    ),
                    color = Color.White.copy(alpha = 0.86f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Multi-story count pill top-right
            if (group.stories.size > 1) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${group.stories.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // Subtle bottom gradient scrim so quick-comment action stays legible on bright photos
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.42f)
                            )
                        )
                    )
            )

            // Quick comment button bottom-left (48dp touch target, sends straight to direct chat)
            IconButton(
                onClick = onQuickComment,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(4.dp)
                    .size(48.dp)
                    .testTag("story_card_comment_${group.authorId}")
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.56f),
                    border = BorderStroke(0.85.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Comentar historia de ${group.displayName}",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Clean video indicator pill bottom-right (no raw filenames)
            if (group.coverStory.mediaType == "video") {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.54f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(28.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Historia en video",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickStoryCommentBottomSheet(
    group: StoryWallContactGroup,
    onSendComment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentDraft by remember(group.authorId) { mutableStateOf("") }
    val canSend = commentDraft.trim().isNotEmpty()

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
                .navigationBarsPadding()
                .imePadding()
                .padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 20.dp)
                .testTag("story_wall_quick_comment_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VybAvatar(
                    avatarUrl = group.avatarUrl,
                    displayName = group.displayName,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Comentar historia · va directo al chat",
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (canSend) 1.25.dp else 1.dp,
                        color = if (canSend) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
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
                        if (commentDraft.isEmpty()) {
                            Text(
                                text = "Comentar historia...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = vybColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it.take(500) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (commentDraft.trim().isNotEmpty()) {
                                        onSendComment(commentDraft)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("story_wall_quick_comment_input")
                        )
                    }
                }

                IconButton(
                    onClick = { onSendComment(commentDraft) },
                    enabled = canSend,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (canSend) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .testTag("story_wall_quick_comment_send")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Enviar comentario al chat",
                        tint = if (canSend) Color.White else vybColors.secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Renders full-bleed centerCrop story media preview (photo or video frame) with zero filenames
 * and zero stretched crops. Falls back cleanly to the active theme gradient + centered caption
 * for text-only stories.
 */
@Composable
private fun StoryCardBackdropMedia(
    story: Story,
    fallbackTitle: String,
    loadFullMediaFile: suspend (String) -> File?
) {
    val vybColors = LocalVybColors.current
    val cachedPreview = remember(story.mediaPreviewData) {
        BitmapMemoryCache.getCached(story.mediaPreviewData, maxDim = 900, highQuality = true)
    }
    val previewBmp by produceState(initialValue = cachedPreview, key1 = story.mediaPreviewData) {
        value = BitmapMemoryCache.decodeDataUriCached(
            dataUri = story.mediaPreviewData,
            maxDim = 900,
            highQuality = true
        )
    }
    var upgradedBmp by remember(story.id, story.mediaId) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(story.id, story.mediaId, story.mediaType, previewBmp == null) {
        val mediaId = story.mediaId
        if (mediaId.isNullOrBlank()) return@LaunchedEffect
        if (story.mediaType != "video") {
            val file = loadFullMediaFile(mediaId)
            if (file != null) {
                upgradedBmp = BitmapMemoryCache.decodeFileCached(
                    file = file,
                    maxDim = 1080,
                    highQuality = true
                )
            }
        } else if (previewBmp == null) {
            val file = loadFullMediaFile(mediaId)
            if (file != null) {
                upgradedBmp = extractVideoFrameBitmap(file)
            }
        }
    }

    val displayBmp = upgradedBmp ?: previewBmp
    if (displayBmp != null) {
        Image(
            bitmap = displayBmp,
            contentDescription = "Vista previa de historia de $fallbackTitle",
            contentScale = ContentScale.Crop,
            filterQuality = FilterQuality.High,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        // Active-theme gradient with centered caption for text-only stories or loading backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(vybColors.accentBrush)
                .padding(start = 14.dp, end = 14.dp, top = 92.dp, bottom = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            val textBody = story.caption?.trim().orEmpty()
            if (textBody.isNotBlank()) {
                Text(
                    text = textBody,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.35f),
                            offset = Offset(0f, 1f),
                            blurRadius = 3f
                        )
                    ),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private suspend fun extractVideoFrameBitmap(videoFile: File): ImageBitmap? = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(videoFile.absolutePath)
        val frame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            ?: retriever.frameAtTime
        frame?.asImageBitmap()
    } catch (_: Exception) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}
