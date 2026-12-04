package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.core.BitmapMemoryCache
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.reactions.ReactionCatalog
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybLikeGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.theme.VybPink
import com.example.ui.theme.VybSkyBlue
import com.example.ui.theme.VybViolet
import kotlinx.coroutines.launch

fun sharePostExternally(context: Context, post: Post, onShared: () -> Unit = {}) {
    onShared()
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "${post.authorName} (@${post.authorUsername}) en VYB:\n${post.text}"
        )
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Compartir publicación"))
    }.onFailure {
        Toast.makeText(
            context,
            "No hay una aplicación disponible para compartir.",
            Toast.LENGTH_SHORT
        ).show()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VybPostCard(
    post: Post,
    currentUserId: String,
    authorAvatarUrlOverride: String? = null,
    authorStatus: String? = null,
    isBookmarked: Boolean,
    onReact: (String) -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onBookmark: () -> Unit,
    onDeletePost: () -> Unit,
    onTagClick: (String) -> Unit,
    onMediaClick: () -> Unit,
    onAuthorClick: (() -> Unit)? = null,
    outerPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val allCatalogReactions = remember { ReactionCatalog.getAll() }
    var showReactionPicker by remember(post.id) { mutableStateOf(false) }

    val activeReactionEntries = remember(post.reactions) {
        allCatalogReactions.mapNotNull { item ->
            val uids = post.reactions[item.key].orEmpty().distinct()
            if (uids.isEmpty()) null else item to uids
        }
    }
    val myActiveReaction = remember(post.reactions, currentUserId) {
        allCatalogReactions.firstOrNull { item ->
            currentUserId in post.reactions[item.key].orEmpty()
        }
    }
    val totalReactionsCount = remember(post.reactions, post.likedBy) {
        val reactionUids = post.reactions.values.flatten().toSet()
        val legacyOnlyCount = post.likedBy.count { it !in reactionUids }
        post.reactions.values.sumOf { it.distinct().size } + legacyOnlyCount
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
        border = BorderStroke(1.dp, vybColors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .padding(outerPadding)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onAuthorClick != null) {
                                Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onAuthorClick() }
                            } else Modifier
                        )
                ) {
                    VybAvatar(
                        avatarUrl = authorAvatarUrlOverride ?: post.authorAvatarUrl,
                        displayName = post.authorName,
                        size = 44.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = post.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (!authorStatus.isNullOrBlank()) {
                                UserStatusBadge(
                                    status = authorStatus,
                                    modifier = Modifier.testTag("post_author_status_${post.id}")
                                )
                            }
                        }
                        Text(
                            text = "@${post.authorUsername} · ${formatRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                        if (!post.locationLabel.isNullOrBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = vybColors.sinpeEmerald,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = post.locationLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vybColors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (post.authorId == currentUserId) {
                    IconButton(
                        onClick = onDeletePost,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("post_delete_button_${post.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Eliminar publicación",
                            tint = vybColors.secondaryText
                        )
                    }
                }
                IconButton(
                    onClick = onBookmark,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("post_bookmark_button_${post.id}")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Guardar publicación",
                        tint = if (isBookmarked) vybColors.linkAccent else vybColors.secondaryText
                    )
                }
            }

            if (post.text.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(text = post.text, style = MaterialTheme.typography.bodyLarge)
            }

            if (post.hashtags.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    post.hashtags.forEach { tag ->
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = vybColors.linkAccent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onTagClick(tag) }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (post.mediaType != "none") {
                Spacer(Modifier.height(12.dp))
                val ratio = (post.mediaAspectRatio ?: 1.33).toFloat().coerceIn(0.6f, 2.2f)
                val cachedBmp = remember(post.mediaPreviewData) {
                    BitmapMemoryCache.getCached(post.mediaPreviewData, maxDim = 720)
                }
                val previewBmp by produceState(initialValue = cachedBmp, key1 = post.mediaPreviewData) {
                    value = BitmapMemoryCache.decodeDataUriCached(post.mediaPreviewData, maxDim = 720)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .clip(RoundedCornerShape(16.dp))
                        .background(vybColors.nestedSurface)
                        .clickable { onMediaClick() },
                    contentAlignment = Alignment.Center
                ) {
                    val currentPreviewBmp = previewBmp
                    if (currentPreviewBmp != null) {
                        Image(
                            bitmap = currentPreviewBmp,
                            contentDescription = "Multimedia de la publicación",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (post.mediaType == "video") {
                        Icon(
                            imageVector = Icons.Filled.PlayCircleFilled,
                            contentDescription = "Reproducir video",
                            tint = Color.White,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }

            if (activeReactionEntries.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("post_reactions_summary_${post.id}")
                ) {
                    activeReactionEntries.forEach { (item, uids) ->
                        val selectedByMe = currentUserId in uids
                        Surface(
                            onClick = { onReact(item.key) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedByMe) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = if (selectedByMe) 1.dp else 0.75.dp,
                                color = if (selectedByMe) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                }
                            ),
                            modifier = Modifier.testTag("post_reaction_chip_${post.id}_${item.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = item.drawableResId),
                                    contentDescription = item.label,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${uids.size}",
                                    style = MaterialTheme.typography.labelMedium.merge(VybMonoTabularStyle),
                                    fontWeight = if (selectedByMe) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selectedByMe) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showReactionPicker,
                enter = fadeIn(tween(150)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(150))
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("post_reaction_picker_bar_${post.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        allCatalogReactions.forEach { item ->
                            val isSelected = myActiveReaction?.key == item.key
                            val shortLabel = remember(item.key) {
                                when (item.key) {
                                    "pura_vida" -> "Pura vida"
                                    "buena_vibra" -> "Vibra"
                                    "que_rajado" -> "Rajado"
                                    "que_chiva" -> "Chiva"
                                    "de_una" -> "De una"
                                    "que_aguevado" -> "Agüevado"
                                    "que_chicha" -> "Chicha"
                                    else -> item.label
                                }
                            }
                            Surface(
                                onClick = {
                                    showReactionPicker = false
                                    onReact(item.key)
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                border = if (isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 56.dp)
                                    .testTag("post_reaction_option_${post.id}_${item.key}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = item.drawableResId),
                                        contentDescription = item.label,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
            Spacer(Modifier.height(10.dp))

            val reactionActiveBrush = remember(vybColors.isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        VybElectricBlue.copy(alpha = if (vybColors.isDark) 0.34f else 0.18f),
                        VybViolet.copy(alpha = if (vybColors.isDark) 0.34f else 0.18f)
                    )
                )
            }
            val reactionIdleBrush = remember(vybColors.isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        VybViolet.copy(alpha = if (vybColors.isDark) 0.16f else 0.08f),
                        VybElectricBlue.copy(alpha = if (vybColors.isDark) 0.14f else 0.08f)
                    )
                )
            }
            val commentPillBrush = remember(vybColors.isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        VybElectricBlue.copy(alpha = if (vybColors.isDark) 0.22f else 0.11f),
                        VybViolet.copy(alpha = if (vybColors.isDark) 0.16f else 0.08f)
                    )
                )
            }
            val sharePillBrush = remember(vybColors.isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        VybSkyBlue.copy(alpha = if (vybColors.isDark) 0.20f else 0.11f),
                        VybElectricBlue.copy(alpha = if (vybColors.isDark) 0.16f else 0.08f)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PostReactionTriggerPill(
                    selectedDrawableRes = myActiveReaction?.drawableResId ?: R.drawable.pura_vida,
                    isActive = myActiveReaction != null || showReactionPicker,
                    countText = "$totalReactionsCount",
                    contentDescription = myActiveReaction?.let { "Reacción: ${it.label}" } ?: "Reaccionar a la publicación",
                    backgroundBrush = if (myActiveReaction != null || showReactionPicker) reactionActiveBrush else reactionIdleBrush,
                    borderColor = if (myActiveReaction != null || showReactionPicker) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    contentTint = if (myActiveReaction != null || showReactionPicker) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    onClick = { showReactionPicker = !showReactionPicker },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("post_reaction_pill_${post.id}")
                )

                PostActionPill(
                    icon = Icons.Filled.ChatBubbleOutline,
                    countText = "${post.commentsCount}",
                    contentDescription = "Comentarios",
                    backgroundBrush = commentPillBrush,
                    borderColor = VybElectricBlue.copy(alpha = 0.34f),
                    contentTint = if (vybColors.isDark) VybSkyBlue else VybElectricBlue,
                    emphasisPop = false,
                    onClick = onComment,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("post_comment_pill_${post.id}")
                )

                PostActionPill(
                    icon = Icons.Filled.Share,
                    countText = "${post.shareCount}",
                    contentDescription = "Compartir",
                    backgroundBrush = sharePillBrush,
                    borderColor = VybSkyBlue.copy(alpha = 0.34f),
                    contentTint = if (vybColors.isDark) Color(0xFFC4B5FD) else VybViolet,
                    emphasisPop = false,
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("post_share_pill_${post.id}")
                )
            }
        }
    }
}

@Composable
private fun PostReactionTriggerPill(
    selectedDrawableRes: Int,
    isActive: Boolean,
    countText: String,
    contentDescription: String,
    backgroundBrush: Brush,
    borderColor: Color,
    contentTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val animatedBorder by animateColorAsState(
        targetValue = borderColor,
        animationSpec = tween(200),
        label = "post_reaction_border"
    )
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(if (isActive) 1.2.dp else 0.9.dp, animatedBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clip(RoundedCornerShape(999.dp))
            .background(backgroundBrush)
            .clickable {
                scope.launch {
                    scaleAnim.snapTo(0.92f)
                    scaleAnim.animateTo(
                        1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = selectedDrawableRes),
                contentDescription = contentDescription,
                alpha = if (isActive) 1f else 0.78f,
                modifier = Modifier.size(21.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = countText,
                style = MaterialTheme.typography.labelLarge.merge(VybMonoTabularStyle),
                fontWeight = FontWeight.SemiBold,
                color = contentTint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PostActionPill(
    icon: ImageVector,
    countText: String,
    contentDescription: String,
    backgroundBrush: Brush,
    borderColor: Color,
    contentTint: Color,
    emphasisPop: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val scaleAnim = remember { Animatable(1f) }
    val animatedTint by animateColorAsState(
        targetValue = contentTint,
        animationSpec = tween(220),
        label = "post_pill_tint"
    )
    val animatedBorder by animateColorAsState(
        targetValue = borderColor,
        animationSpec = tween(220),
        label = "post_pill_border"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Transparent,
        border = BorderStroke(0.9.dp, animatedBorder),
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(999.dp))
            .clickable {
                scope.launch {
                    scaleAnim.snapTo(0.88f)
                    if (emphasisPop) {
                        scaleAnim.animateTo(
                            targetValue = 1.06f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(backgroundBrush)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = animatedTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelLarge.merge(VybMonoTabularStyle),
                    color = animatedTint,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCommentsModalSheet(
    post: Post,
    comments: List<PostComment>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSendComment: (text: String, onSuccess: () -> Unit) -> Unit,
    onRequestDeleteComment: (PostComment) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    val keyboardController = LocalSoftwareKeyboardController.current
    var newComment by remember { mutableStateOf("") }
    var showEmojiPicker by remember { mutableStateOf(false) }

    LaunchedEffect(comments.size) {
        if (comments.isNotEmpty()) {
            listState.animateScrollToItem(comments.lastIndex)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outlineVariant) },
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("post_comments_modal_sheet")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Comentarios en vivo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = "${comments.size}",
                            style = MaterialTheme.typography.labelMedium.merge(VybMonoTabularStyle),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Spacer(Modifier.height(10.dp))

                if (comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sé la primera persona en comentar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .heightIn(min = 120.dp, max = 300.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(
                            items = comments,
                            key = { it.id },
                            contentType = { "comment_item" }
                        ) { comment ->
                            val canDeleteComment = comment.authorId == currentUserId || post.authorId == currentUserId
                            Row(verticalAlignment = Alignment.Top) {
                                VybAvatar(
                                    avatarUrl = comment.authorAvatarUrl,
                                    displayName = comment.authorName,
                                    size = 36.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${comment.authorName} @${comment.authorUsername}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = formatRelativeTime(comment.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (canDeleteComment) {
                                                IconButton(
                                                    onClick = { onRequestDeleteComment(comment) },
                                                    modifier = Modifier
                                                        .size(48.dp)
                                                        .testTag("comment_delete_button_${comment.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.DeleteOutline,
                                                        contentDescription = "Eliminar comentario",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (showEmojiPicker) 8.dp else 12.dp)
                ) {
                    IconButton(
                        onClick = {
                            showEmojiPicker = !showEmojiPicker
                            if (showEmojiPicker) {
                                keyboardController?.hide()
                            } else {
                                keyboardController?.show()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("comment_emoji_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (showEmojiPicker) Icons.Filled.Keyboard else Icons.Filled.EmojiEmotions,
                            contentDescription = if (showEmojiPicker) "Mostrar teclado" else "Elegir emoji",
                            tint = if (showEmojiPicker) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedTextField(
                        value = newComment,
                        onValueChange = {
                            newComment = it.take(500)
                        },
                        placeholder = { Text("Escribe un comentario...") },
                        maxLines = 3,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_text_input")
                    )
                    IconButton(
                        onClick = {
                            val toSend = newComment.trim()
                            if (toSend.isNotBlank()) {
                                onSendComment(toSend) {
                                    newComment = ""
                                    showEmojiPicker = false
                                }
                            }
                        },
                        enabled = newComment.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (newComment.isNotBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                }
                            )
                            .testTag("comment_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar comentario",
                            tint = if (newComment.isNotBlank()) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                VybEmojiPickerPanel(
                    visible = showEmojiPicker,
                    onEmojiSelected = { emoji ->
                        if (newComment.length + emoji.length <= 500) {
                            newComment += emoji
                        }
                    },
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }
        }
    }
}
