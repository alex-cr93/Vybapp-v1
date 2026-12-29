package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.core.BitmapMemoryCache
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicUser
import com.example.data.model.Story
import com.example.data.model.UiState
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VybActionBottomSheet
import com.example.ui.components.VybAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybMagenta
import com.example.ui.theme.VybViolet

enum class VybSocialHubTab(val label: String, val testTag: String) {
    STORIES("Historias", "social_tab_stories"),
    FEED("Feed", "social_tab_feed"),
    DISCOVER("Descubrir", "social_tab_discover")
}

private val POST_QUICK_REACTIONS = listOf(
    "pura_vida" to "🤙",
    "buena_vibra" to "✨",
    "que_rajado" to "🔥",
    "que_chiva" to "🎉",
    "de_una" to "⚡"
)

fun computeTrendingHashtags(posts: List<Post>): List<Pair<String, Int>> {
    return posts
        .flatMap { it.hashtags }
        .map { it.trim().lowercase().removePrefix("#") }
        .filter { it.isNotBlank() }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(12)
        .map { it.key to it.value }
}

@Composable
fun VybSocialHubTabBar(
    selectedTab: VybSocialHubTab,
    onSelectTab: (VybSocialHubTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(vybColors.glassSurface)
            .border(0.85.dp, vybColors.hairlineBorder, RoundedCornerShape(16.dp))
            .padding(4.dp)
            .testTag("social_hub_tab_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        VybSocialHubTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .then(
                        if (selected) Modifier.background(vybColors.accentBrush)
                        else Modifier
                    )
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 8.dp)
                    .testTag(tab.testTag)
            ) {
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else vybColors.secondaryText,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun VybSocialFeedSection(
    postsState: UiState<List<Post>>,
    currentUser: PublicUser,
    authorProfiles: Map<String, PublicUser>,
    bookmarkedPostIds: Set<String>,
    selectedHashtag: String?,
    canLoadMore: Boolean,
    isLoadingMore: Boolean,
    onSelectHashtag: (String?) -> Unit,
    onOpenCreatePost: () -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleReaction: (Post, String) -> Unit,
    onToggleBookmark: (String) -> Unit,
    onOpenComments: (Post) -> Unit,
    onDeletePost: (Post) -> Unit,
    onMessageAuthor: (authorId: String, authorName: String, authorAvatar: String?) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    when (postsState) {
        UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                EmptyStateView(
                    title = "No se pudo cargar el Feed",
                    subtitle = postsState.message
                )
            }
        }
        is UiState.Success -> {
            val posts = postsState.data
            val trending = remember(posts) { computeTrendingHashtags(posts) }
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .testTag("social_feed_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "feed_quick_composer_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = vybColors.glassCardSurface,
                        border = BorderStroke(0.9.dp, vybColors.hairlineBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenCreatePost)
                            .testTag("feed_quick_composer_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VybAvatar(
                                avatarUrl = currentUser.avatarUrl,
                                displayName = currentUser.displayName,
                                size = 40.dp
                            )
                            Text(
                                text = "¿Qué quieres compartir hoy en tu Feed?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = vybColors.secondaryText,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(vybColors.accentBrush)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Nueva publicación",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (trending.isNotEmpty() || selectedHashtag != null) {
                    item(key = "feed_trending_hashtags") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (selectedHashtag != null) {
                                item(key = "clear_tag") {
                                    FilterChip(
                                        selected = true,
                                        onClick = { onSelectHashtag(null) },
                                        label = { Text("#$selectedHashtag ✕") }
                                    )
                                }
                            }
                            items(trending, key = { it.first }) { (tag, count) ->
                                if (tag != selectedHashtag) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { onSelectHashtag(tag) },
                                        label = { Text("#$tag · $count") }
                                    )
                                }
                            }
                        }
                    }
                }

                if (posts.isEmpty()) {
                    item(key = "feed_empty") {
                        EmptyStateView(
                            title = if (selectedHashtag != null) "Sin publicaciones con #$selectedHashtag" else "Tu Feed Social está listo",
                            subtitle = "Comparte fotos, momentos, ideas o música con tus contactos en VYB.",
                            illustration = EmptyIllustrationKind.MEDIA,
                            actionLabel = "Crear primera publicación",
                            onAction = onOpenCreatePost
                        )
                    }
                } else {
                    items(posts, key = { it.id }) { post ->
                        VybSocialPostCard(
                            post = post,
                            currentUserId = currentUser.userId,
                            liveAuthor = authorProfiles[post.authorId],
                            isBookmarked = post.id in bookmarkedPostIds,
                            onSelectHashtag = onSelectHashtag,
                            onToggleLike = { onToggleLike(post) },
                            onToggleReaction = { key -> onToggleReaction(post, key) },
                            onToggleBookmark = { onToggleBookmark(post.id) },
                            onOpenComments = { onOpenComments(post) },
                            onDelete = { onDeletePost(post) },
                            onMessageAuthor = {
                                val resolvedName = authorProfiles[post.authorId]?.displayName?.ifBlank { null }
                                    ?: post.authorName
                                val resolvedAvatar = authorProfiles[post.authorId]?.avatarUrl ?: post.authorAvatarUrl
                                onMessageAuthor(post.authorId, resolvedName, resolvedAvatar)
                            }
                        )
                    }

                    if (canLoadMore) {
                        item(key = "load_more_posts") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    enabled = !isLoadingMore,
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                    }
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

@Composable
private fun VybSocialPostCard(
    post: Post,
    currentUserId: String,
    liveAuthor: PublicUser?,
    isBookmarked: Boolean,
    onSelectHashtag: (String) -> Unit,
    onToggleLike: () -> Unit,
    onToggleReaction: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenComments: () -> Unit,
    onDelete: () -> Unit,
    onMessageAuthor: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val authorName = liveAuthor?.displayName?.takeIf { it.isNotBlank() } ?: post.authorName.ifBlank { "Usuario VYB" }
    val authorUsername = liveAuthor?.username?.takeIf { it.isNotBlank() } ?: post.authorUsername
    val authorAvatar = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: post.authorAvatarUrl
    val isLiked = currentUserId in post.likedBy
    val isOwn = post.authorId == currentUserId

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = vybColors.glassCardSurface,
        border = BorderStroke(0.9.dp, vybColors.hairlineBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("social_post_card_${post.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Author Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                VybAvatar(avatarUrl = authorAvatar, displayName = authorName, size = 42.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = authorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (post.authorVerified || liveAuthor?.verified == true) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verificado",
                                tint = VybElectricBlue,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("@$authorUsername · ")
                            append(formatRelativeTime(post.createdAt))
                            if (!post.locationLabel.isNullOrBlank()) {
                                append(" · ${post.locationLabel}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isOwn) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar publicación",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    IconButton(onClick = onMessageAuthor, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = "Enviar mensaje",
                            tint = VybElectricBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Text
            if (post.text.isNotBlank()) {
                Text(
                    text = post.text,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Hashtags
            if (post.hashtags.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(post.hashtags.distinct().take(6)) { tag ->
                        val clean = tag.trim().removePrefix("#")
                        if (clean.isNotBlank()) {
                            Text(
                                text = "#$clean",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = VybElectricBlue,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectHashtag(clean) }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Media preview
            if (post.mediaType != "none" && !post.mediaPreviewData.isNullOrBlank()) {
                val bmp by produceState<ImageBitmap?>(
                    initialValue = BitmapMemoryCache.getCached(post.mediaPreviewData, maxDim = 960, highQuality = true),
                    key1 = post.mediaPreviewData
                ) {
                    value = value ?: BitmapMemoryCache.decodeDataUriCached(post.mediaPreviewData, maxDim = 960, highQuality = true)
                }
                val ratio = (post.mediaAspectRatio ?: 1.25).toFloat().coerceIn(0.75f, 1.78f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .heightIn(max = 320.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    bmp?.let { previewBitmap ->
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Multimedia de la publicación",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (post.mediaType == "video") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Video",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }

            // Quick Costa Rican reactions row
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(POST_QUICK_REACTIONS) { (key, emoji) ->
                    val voters = post.reactions[key].orEmpty()
                    val active = currentUserId in voters
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else vybColors.glassSurface,
                        border = BorderStroke(
                            0.8.dp,
                            if (active) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                        ),
                        modifier = Modifier.clickable { onToggleReaction(key) }
                    ) {
                        Text(
                            text = if (voters.isNotEmpty()) "$emoji ${voters.size}" else emoji,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.6.dp, color = vybColors.hairlineBorder)

            // Action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleLike)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Me gusta",
                            tint = if (isLiked) VybMagenta else vybColors.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = post.likedBy.size.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLiked) VybMagenta else vybColors.secondaryText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenComments)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("post_comments_btn_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = "Comentarios",
                            tint = vybColors.secondaryText,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = post.commentsCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = vybColors.secondaryText
                        )
                    }
                }

                IconButton(onClick = onToggleBookmark, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Guardar publicación",
                        tint = if (isBookmarked) VybViolet else vybColors.secondaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VybDiscoverSection(
    posts: List<Post>,
    storyGroups: List<StoryWallContactGroup>,
    onSelectHashtagAndOpenFeed: (String) -> Unit,
    onOpenStoryGroup: (StoryWallContactGroup) -> Unit,
    onMessageCreator: (uid: String, name: String, avatar: String?) -> Unit,
    onOpenCreatePost: () -> Unit,
    onOpenCreateStory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val trendingTags = remember(posts) { computeTrendingHashtags(posts) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("social_discover_list"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "discover_creator_studio_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                VybElectricBlue.copy(alpha = 0.25f),
                                VybViolet.copy(alpha = 0.25f),
                                VybMagenta.copy(alpha = 0.22f)
                            )
                        )
                    )
                    .border(1.dp, VybViolet.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = VybElectricBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "VYB Social Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "Explora tendencias en tiempo real, historias con encuestas interactivas y publicaciones de tu red.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenCreatePost,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Publicar en Feed")
                        }
                        OutlinedButton(
                            onClick = onOpenCreateStory,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Subir Historia")
                        }
                    }
                }
            }
        }

        item(key = "discover_trending_header") {
            Text(
                text = "Tendencias ahora",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (trendingTags.isEmpty()) {
            item(key = "discover_default_tags") {
                val starterTags = listOf("puravida", "vyb", "costarica", "musica", "planes", "cafe")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(starterTags) { tag ->
                        FilterChip(
                            selected = false,
                            onClick = { onSelectHashtagAndOpenFeed(tag) },
                            leadingIcon = {
                                Icon(Icons.Filled.Tag, null, modifier = Modifier.size(15.dp))
                            },
                            label = { Text(tag) }
                        )
                    }
                }
            }
        } else {
            items(trendingTags.take(6), key = { "trend_${it.first}" }) { (tag, count) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vybColors.glassCardSurface,
                    border = BorderStroke(0.85.dp, vybColors.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectHashtagAndOpenFeed(tag) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = VybElectricBlue
                            )
                            Text(
                                text = "$count ${if (count == 1) "publicación" else "publicaciones"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = VybMagenta,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (storyGroups.isNotEmpty()) {
            item(key = "discover_active_creators_header") {
                Text(
                    text = "Activos ahora en Historias",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(storyGroups.take(10), key = { "creator_${it.authorId}" }) { group ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vybColors.glassCardSurface,
                    border = BorderStroke(0.85.dp, vybColors.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenStoryGroup(group) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VybAvatar(
                            avatarUrl = group.avatarUrl,
                            displayName = group.displayName,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = group.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "@${group.username} · ${group.stories.size} ${if (group.stories.size == 1) "historia" else "historias"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                        OutlinedButton(
                            onClick = { onMessageCreator(group.authorId, group.displayName, group.avatarUrl) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Mensaje")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybPostComposerSheet(
    privateAreaLabel: String?,
    onDismiss: () -> Unit,
    onPublish: (text: String, tagsRaw: String, mediaUri: Uri?, locationLabel: String?) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var text by remember { mutableStateOf("") }
    var tags by remember { mutableStateOf("") }
    var includeLocation by remember { mutableStateOf(!privateAreaLabel.isNullOrBlank()) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    VybActionBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("vyb_post_composer_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nueva publicación en Feed",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 800) text = it },
                label = { Text("Comparte tu momento, idea o anuncio") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_composer_text_input")
            )

            OutlinedTextField(
                value = tags,
                onValueChange = { if (it.length <= 120) tags = it },
                label = { Text("Hashtags (opcional)") },
                placeholder = { Text("#puravida #vyb #costarica") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Vista previa",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    IconButton(
                        onClick = { selectedUri = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Quitar", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        mediaPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (selectedUri == null) "Foto / Video" else "Cambiar")
                }
                if (!privateAreaLabel.isNullOrBlank()) {
                    FilterChip(
                        selected = includeLocation,
                        onClick = { includeLocation = !includeLocation },
                        leadingIcon = { Icon(Icons.Filled.LocationOn, null, modifier = Modifier.size(15.dp)) },
                        label = { Text(privateAreaLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }

            Button(
                onClick = {
                    onPublish(
                        text.trim(),
                        tags.trim(),
                        selectedUri,
                        if (includeLocation) privateAreaLabel else null
                    )
                    onDismiss()
                },
                enabled = text.trim().isNotBlank() || selectedUri != null,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("post_composer_publish_button")
            ) {
                Text("Publicar ahora")
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybPostCommentsSheet(
    post: Post,
    comments: List<PostComment>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit,
    onDeleteComment: (PostComment) -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }

    VybActionBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .testTag("post_comments_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Comentarios (${comments.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Text(
                            text = "Sé la primera persona en comentar esta publicación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }
                } else {
                    items(comments, key = { it.id }) { comment ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            VybAvatar(
                                avatarUrl = comment.authorAvatarUrl,
                                displayName = comment.authorName,
                                size = 32.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${comment.authorName} · ${formatRelativeTime(comment.createdAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (comment.authorId == currentUserId || post.authorId == currentUserId) {
                                IconButton(
                                    onClick = { onDeleteComment(comment) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Eliminar comentario",
                                        tint = vybColors.secondaryText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 400) draft = it },
                    placeholder = { Text("Escribe un comentario...") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val clean = draft.trim()
                        if (clean.isNotEmpty()) {
                            onAddComment(clean)
                            draft = ""
                        }
                    },
                    enabled = draft.trim().isNotEmpty(),
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(vybColors.accentBrush)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Comentar",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

/**
 * Interactive Poll & Music Track sticker overlays rendered inside StoryViewerDialog.
 */
@Composable
fun StoryInteractiveStickersOverlay(
    story: Story,
    currentUserId: String,
    onVoteOption: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!story.musicTrackLabel.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(0.9.dp, VybMagenta.copy(alpha = 0.65f)),
                modifier = Modifier.testTag("story_music_sticker")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = VybMagenta,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = story.musicTrackLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (story.hasInteractivePoll()) {
            val options = story.pollOptions.orEmpty()
            val votesMap = story.pollVotes.orEmpty()
            val totalVotes = votesMap.values.sumOf { it.size }
            val userHasVoted = votesMap.values.any { currentUserId in it }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.68f),
                border = BorderStroke(1.dp, VybViolet.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_poll_sticker")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Poll,
                            contentDescription = null,
                            tint = VybElectricBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = story.pollQuestion.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    options.forEachIndexed { idx, optionLabel ->
                        val voters = votesMap[idx.toString()].orEmpty()
                        val votedThis = currentUserId in voters
                        val fraction = if (totalVotes > 0) voters.size.toFloat() / totalVotes.toFloat() else 0f
                        val animatedFraction by animateFloatAsState(targetValue = fraction, label = "story_poll_$idx")
                        val pct = (fraction * 100f).toInt()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (votedThis) VybElectricBlue.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
                            border = BorderStroke(
                                1.dp,
                                if (votedThis) VybElectricBlue else Color.White.copy(alpha = 0.22f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onVoteOption(idx) }
                                .testTag("story_poll_opt_$idx")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = optionLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (votedThis) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (userHasVoted) {
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (votedThis) VybElectricBlue else Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }
                                if (userHasVoted) {
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { animatedFraction },
                                        color = if (votedThis) VybElectricBlue else VybViolet,
                                        trackColor = Color.White.copy(alpha = 0.15f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                        }
                    }
                    if (totalVotes > 0) {
                        Text(
                            text = "$totalVotes ${if (totalVotes == 1) "voto" else "votos"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }
    }
}
