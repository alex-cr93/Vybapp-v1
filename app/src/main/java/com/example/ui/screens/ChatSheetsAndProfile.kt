package com.example.ui.screens

import android.Manifest
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PermissionDenialBottomSheet
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import com.example.data.model.Chat
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.SinpeVisibility
import com.example.data.model.UiState
import com.example.data.repository.UserRepository
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PostCommentsModalSheet
import com.example.ui.components.ProfileBackgroundPreset
import com.example.ui.components.ProfileFullScreenBackground
import com.example.ui.components.ProfileGradientPreset
import com.example.ui.components.ProfileMediaCoverBanner
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.resolveVisibleUserStatus
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybPostCard
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.VybRoundedSquareAvatar
import com.example.ui.components.ZoomableMediaLightbox
import com.example.ui.components.formatCostaRicaPhone
import com.example.ui.components.sharePostExternally
import com.example.data.model.ThemeMode
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VYBTheme
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.FeedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GroupMemberSelection(
    val uid: String,
    val displayName: String,
    val username: String = "",
    val avatarUrl: String? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactProfileSheet(
    contactUid: String,
    fallbackName: String,
    fallbackUsername: String? = null,
    fallbackAvatar: String? = null,
    currentUser: PublicUser,
    chatViewModel: ChatViewModel,
    feedViewModel: FeedViewModel,
    isBlocked: Boolean = false,
    onToggleBlock: (uid: String, displayName: String, currentlyBlocked: Boolean) -> Unit = { _, _, _ -> },
    onDismiss: () -> Unit,
    onOpenDirectChat: (uid: String, name: String, avatar: String?) -> Unit,
    onStartCall: (uid: String, name: String, avatar: String?, isVideo: Boolean) -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val peerProfiles by chatViewModel.peerProfiles.collectAsStateWithLifecycle()
    val bookmarks by feedViewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val comments by feedViewModel.commentsState.collectAsStateWithLifecycle()
    val allowedAuthorIds by feedViewModel.allowedAuthorIds.collectAsStateWithLifecycle()
    val canViewContactPosts = contactUid in allowedAuthorIds

    val postsFlow = remember(contactUid) { feedViewModel.observePostsForAuthor(contactUid) }
    val contactPosts by postsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

    LaunchedEffect(contactUid) {
        chatViewModel.ensureObservingPublicProfile(contactUid)
        feedViewModel.ensureObservingAuthor(contactUid)
    }

    val liveProfile = if (contactUid == currentUser.userId) currentUser else peerProfiles[contactUid]
    val displayName = liveProfile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Usuario VYB" }
    val username = liveProfile?.username?.takeIf { it.isNotBlank() } ?: fallbackUsername.orEmpty()
    val avatarUrl = liveProfile?.avatarUrl?.takeIf { it.isNotBlank() } ?: fallbackAvatar
    val quickStatus = resolveVisibleUserStatus(
        user = liveProfile,
        isSavedContact = canViewContactPosts,
        isSelf = contactUid == currentUser.userId
    )
    val bio = liveProfile?.bio?.takeIf { it.isNotBlank() }
    val locationLabel = liveProfile?.locationLabel?.takeIf { it.isNotBlank() }

    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var pendingDeletePost by remember { mutableStateOf<Post?>(null) }
    var pendingDeleteComment by remember { mutableStateOf<Pair<String, PostComment>?>(null) }
    var lightboxMedia by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }
    var showBlockConfirmDialog by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val contactBgPreset = remember(liveProfile?.profileBackgroundPreset, liveProfile?.profileBackgroundUrl) {
        val parsed = ProfileBackgroundPreset.fromKey(liveProfile?.profileBackgroundPreset)
        if (parsed == ProfileBackgroundPreset.CUSTOM && liveProfile?.profileBackgroundUrl.isNullOrBlank()) {
            ProfileBackgroundPreset.DEFAULT
        } else parsed
    }
    val hasCustomContactBg = contactBgPreset != ProfileBackgroundPreset.DEFAULT
    val contactGradientPreset = remember(liveProfile?.profileGradientPreset) {
        ProfileGradientPreset.fromKey(liveProfile?.profileGradientPreset)
    }
    val contactCardBg = MaterialTheme.colorScheme.surface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        VYBTheme(
            themeMode = if (vybColors.isDark) ThemeMode.AMOLED else ThemeMode.LIGHT,
            gradientPresetKey = liveProfile?.profileGradientPreset,
            backgroundPresetKey = liveProfile?.profileBackgroundPreset,
            backgroundUrl = liveProfile?.profileBackgroundUrl
        ) {
        val visitedColors = LocalVybColors.current
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (hasCustomContactBg) {
                ProfileFullScreenBackground(
                    backgroundPresetKey = liveProfile?.profileBackgroundPreset,
                    backgroundUrl = liveProfile?.profileBackgroundUrl,
                    isDark = visitedColors.isDark,
                    modifier = Modifier.matchParentSize()
                )
            }
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .testTag("contact_profile_sheet"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = contactCardBg),
                        border = BorderStroke(1.dp, vybColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                ProfileMediaCoverBanner(
                                    coverPhotoUrl = liveProfile?.coverPhotoUrl,
                                    coverVideoMediaId = liveProfile?.coverVideoMediaId,
                                    loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
                                    blendTargetColor = contactCardBg,
                                    isDark = vybColors.isDark,
                                    height = 148.dp,
                                    topCornerRadius = 24.dp,
                                    editable = false
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 98.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = contactCardBg,
                                        modifier = Modifier.padding(2.dp)
                                    ) {
                                        VybRoundedSquareAvatar(
                                            avatarUrl = avatarUrl,
                                            displayName = displayName,
                                            size = 86.dp,
                                            cornerRadius = 22.dp,
                                            showGradientRing = true,
                                            statusText = quickStatus,
                                            modifier = Modifier.padding(3.dp)
                                        )
                                    }
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (quickStatus != null) {
                                    UserStatusBadge(
                                        status = quickStatus,
                                        modifier = Modifier.testTag("contact_profile_status")
                                    )
                                }
                                if (username.isNotBlank()) {
                                    Text(
                                        text = "@$username",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                    )
                                }
                                if (bio != null) {
                                    Text(
                                        text = bio,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                // Visited profile stats & location strip styled with user's gradient palette
                                val usesGradient = contactGradientPreset.isGradientStyled
                                val primaryInk = if (usesGradient) Color.White else MaterialTheme.colorScheme.onSurface
                                val secondaryInk = if (usesGradient) Color.White.copy(alpha = 0.84f) else vybColors.secondaryText
                                val tileBorder = if (usesGradient) {
                                    BorderStroke(1.dp, contactGradientPreset.borderColor(vybColors.isDark))
                                } else {
                                    BorderStroke(1.dp, vybColors.hairlineBorder)
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .padding(top = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (usesGradient) Color.Transparent else vybColors.nestedSurface,
                                        border = tileBorder,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(
                                                    if (usesGradient) {
                                                        Modifier.background(contactGradientPreset.cardBrush(vybColors.isDark))
                                                    } else Modifier
                                                )
                                                .padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            val postsDisplay = if (canViewContactPosts && contactPosts.isNotEmpty()) {
                                                contactPosts.size
                                            } else {
                                                (liveProfile?.postsCount ?: 0L).toInt()
                                            }
                                            Text(
                                                text = postsDisplay.toString(),
                                                style = MaterialTheme.typography.titleMedium.merge(VybMonoTabularStyle),
                                                fontWeight = FontWeight.Bold,
                                                color = primaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "Posts",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = secondaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (usesGradient) Color.Transparent else vybColors.nestedSurface,
                                        border = tileBorder,
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .then(
                                                    if (usesGradient) {
                                                        Modifier.background(contactGradientPreset.cardBrush(vybColors.isDark))
                                                    } else Modifier
                                                )
                                                .padding(horizontal = 8.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = locationLabel ?: "Costa Rica",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryInk,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.LocationOn,
                                                    contentDescription = null,
                                                    tint = if (usesGradient) Color.White else vybColors.sageGreen,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Ubicación",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = secondaryInk,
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

                if (contactUid != currentUser.userId) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenDirectChat(contactUid, displayName, avatarUrl)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("contact_profile_message_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Mensaje", color = Color.White)
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onStartCall(contactUid, displayName, avatarUrl, false)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("contact_profile_voice_call_button")
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = "Llamada de voz", modifier = Modifier.size(18.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    onDismiss()
                                    onStartCall(contactUid, displayName, avatarUrl, true)
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("contact_profile_video_call_button")
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = "Videollamada", modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (isBlocked) {
                                    onToggleBlock(contactUid, displayName, true)
                                } else {
                                    showBlockConfirmDialog = true
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isBlocked) vybColors.sinpeEmerald.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("contact_profile_block_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = if (isBlocked) vybColors.sinpeEmerald else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isBlocked) "Desbloquear contacto" else "Bloquear contacto",
                                color = if (isBlocked) vybColors.sinpeEmerald else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                item {
                    HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Publicaciones (${contactPosts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (contactPosts.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = if (canViewContactPosts) "Sin publicaciones recientes" else "Publicaciones solo para contactos",
                            subtitle = if (canViewContactPosts) {
                                "$displayName aún no ha compartido publicaciones visibles."
                            } else {
                                "Agrega a $displayName como contacto en VYB para ver sus publicaciones e historias."
                            },
                            illustration = EmptyIllustrationKind.MEDIA
                        )
                    }
                } else {
                    items(contactPosts, key = { it.id }) { post ->
                        VybPostCard(
                            post = post,
                            currentUserId = currentUser.userId,
                            authorAvatarUrlOverride = avatarUrl,
                            authorStatus = quickStatus,
                            isBookmarked = post.id in bookmarks,
                            onReact = { reactionKey ->
                                feedViewModel.togglePostReaction(post, reactionKey)
                            },
                            onComment = {
                                activeCommentsPost = post
                                feedViewModel.openComments(post.id)
                            },
                            onShare = {
                                sharePostExternally(context, post) {
                                    feedViewModel.sharePost(post.id)
                                }
                            },
                            onBookmark = { feedViewModel.toggleBookmark(post.id) },
                            onDeletePost = { pendingDeletePost = post },
                            onTagClick = { },
                            onMediaClick = {
                                lightboxMedia = Triple(post.mediaType, post.mediaPreviewData, post.mediaId)
                            },
                            outerPadding = PaddingValues(0.dp)
                        )
                    }
                }
            }
        }
        }
    }

    if (showBlockConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showBlockConfirmDialog = false },
            title = { Text("Bloquear a $displayName") },
            text = { Text("Esta persona aparecerá en Configuración > Contactos Bloqueados y podrás desbloquearla cuando quieras.") },
            confirmButton = {
                Button(
                    onClick = {
                        showBlockConfirmDialog = false
                        onToggleBlock(contactUid, displayName, false)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Bloquear", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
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
        AlertDialog(
            onDismissRequest = { pendingDeletePost = null },
            title = { Text("Eliminar publicación") },
            text = { Text("¿Deseas eliminar esta publicación por completo?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeletePost = null
                        feedViewModel.deletePost(postToDelete)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePost = null }) { Text("Cancelar") }
            }
        )
    }

    pendingDeleteComment?.let { (postId, comment) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteComment = null },
            title = { Text("Eliminar comentario") },
            text = { Text("¿Deseas eliminar este comentario?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteComment = null
                        feedViewModel.deleteComment(postId, comment)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteComment = null }) { Text("Cancelar") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactsAndGroupSheet(
    chatViewModel: ChatViewModel,
    currentUser: PublicUser,
    contacts: List<SavedContact>,
    onOpenContactProfile: (uid: String, name: String, username: String?, avatar: String?) -> Unit = { _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vybColors = LocalVybColors.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    val lookupState by chatViewModel.lookupResult.collectAsStateWithLifecycle()
    val directoryState by chatViewModel.directoryState.collectAsStateWithLifecycle()

    val uniqueContacts = remember(contacts) {
        UserRepository.deduplicateContacts(contacts)
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Contactos, 1 = Crear Grupo
    var searchInput by remember { mutableStateOf("") }
    var groupTitle by remember { mutableStateOf("") }
    var groupUserQuery by remember { mutableStateOf("") }
    var selectedMembers by remember { mutableStateOf<Map<String, GroupMemberSelection>>(emptyMap()) }
    var hasContactsPermission by remember {
        mutableStateOf(PermissionHelper.hasPermission(context, Manifest.permission.READ_CONTACTS))
    }
    var showContactsDenialSheet by remember { mutableStateOf(false) }

    // Auto-load complete device phonebook on open when READ_CONTACTS is already granted
    LaunchedEffect(hasContactsPermission) {
        if (hasContactsPermission) {
            chatViewModel.syncDeviceContacts(context, forceRefresh = false)
        }
    }

    // Debounced automatic global directory lookup while typing (instant local filter always runs)
    LaunchedEffect(searchInput, activeTab) {
        if (activeTab != 0) return@LaunchedEffect
        val trimmed = searchInput.trim()
        if (trimmed.isBlank()) {
            chatViewModel.clearDirectorySearch()
            return@LaunchedEffect
        }
        val cleanLength = trimmed.removePrefix("@").filter { it.isLetterOrDigit() }.length
        if (cleanLength < 2) return@LaunchedEffect
        delay(380L)
        if (directoryState.lastSearchedQuery != trimmed || directoryState.searchState == null) {
            chatViewModel.searchDirectoryUnified(trimmed)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            chatViewModel.clearDirectorySearch()
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted) {
            scope.launch { PermissionHelper.recordGranted(context, Manifest.permission.READ_CONTACTS) }
            chatViewModel.syncDeviceContacts(context, forceRefresh = true)
        } else {
            scope.launch {
                val showSheet = PermissionHelper.recordDenialAndCheckShouldShowSheet(
                    context = context,
                    permission = Manifest.permission.READ_CONTACTS
                )
                if (showSheet) {
                    showContactsDenialSheet = true
                }
            }
        }
    }

    val triggerExplicitSearch: () -> Unit = {
        val trimmed = searchInput.trim()
        keyboardController?.hide()
        if (trimmed.isNotBlank()) {
            chatViewModel.searchDirectoryUnified(trimmed)
        } else {
            chatViewModel.clearDirectorySearch()
        }
    }

    // Complete split: "Ya están en VYB" vs "Contactos de tu teléfono / Invitar a VYB" (zero caps!)
    val splitSections = remember(
        uniqueContacts,
        directoryState.deviceContacts,
        directoryState.matchedByPhoneKey,
        currentUser.userId
    ) {
        buildDirectorySections(
            savedContacts = uniqueContacts,
            deviceContacts = directoryState.deviceContacts,
            matchedByPhoneKey = directoryState.matchedByPhoneKey,
            currentUserId = currentUser.userId
        )
    }

    val isSearchActive = searchInput.isNotBlank()
    val filteredOnVyb = remember(splitSections.onVybContacts, searchInput) {
        filterVybContactsLocal(splitSections.onVybContacts, searchInput)
    }
    val filteredInviteContacts = remember(splitSections.inviteDeviceContacts, searchInput) {
        filterDeviceContactsLocal(splitSections.inviteDeviceContacts, searchInput)
    }

    val localMatchCount = filteredOnVyb.size + filteredInviteContacts.size
    val localVybUidSet = remember(filteredOnVyb) {
        filteredOnVyb.map { it.uid }.toSet()
    }
    val rawGlobalResults = (directoryState.searchState as? UiState.Success)?.data.orEmpty()
    val displayedGlobalResults = remember(rawGlobalResults, localVybUidSet, localMatchCount) {
        if (localMatchCount == 0) {
            rawGlobalResults
        } else {
            rawGlobalResults.filter { it.uid !in localVybUidSet }
        }
    }
    val isGlobalSearching = directoryState.searchState is UiState.Loading
    val showTopProgressBar = isGlobalSearching ||
        directoryState.isLoadingDeviceContacts ||
        directoryState.isMatchingDirectory

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(0.90f)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Pinned top controls (Header + Tab switcher + Unified Search bar)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Directorio y Contactos",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar")
                        }
                    }

                    // Segmented M3 Pill Toggle: Contactos vs Crear Grupo
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isContactsSelected = activeTab == 0
                            Surface(
                                onClick = { activeTab = 0 },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isContactsSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tab_contacts_directory")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Contactos",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isContactsSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                            Surface(
                                onClick = { activeTab = 1 },
                                shape = RoundedCornerShape(12.dp),
                                color = if (!isContactsSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tab_create_group")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Crear Grupo",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (!isContactsSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (activeTab == 0) {
                        // Unified Search Bar (instant local filtering + global VYB lookup)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = vybColors.nestedSurface,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSearchActive) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    } else {
                                        vybColors.hairlineBorder
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = if (isSearchActive) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            vybColors.secondaryText
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (searchInput.isEmpty()) {
                                            Text(
                                                text = "Nombre, @usuario o teléfono...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = vybColors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = searchInput,
                                            onValueChange = { next ->
                                                searchInput = next
                                                if (next.isBlank()) {
                                                    chatViewModel.clearDirectorySearch()
                                                }
                                            },
                                            singleLine = true,
                                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(
                                                onSearch = { triggerExplicitSearch() }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRequester(searchFocusRequester)
                                                .testTag("directory_search_input")
                                        )
                                    }
                                    if (searchInput.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                searchInput = ""
                                                chatViewModel.clearDirectorySearch()
                                            },
                                            modifier = Modifier.testTag("directory_search_clear_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Limpiar búsqueda",
                                                tint = vybColors.secondaryText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { triggerExplicitSearch() },
                                enabled = searchInput.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("directory_search_button")
                            ) {
                                if (isGlobalSearching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Buscar", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (showTopProgressBar) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.5.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)

                if (activeTab == 0) {
                    if (showContactsDenialSheet) {
                        PermissionDenialBottomSheet(
                            feature = PermissionFeature.CONTACTS,
                            onDismiss = { showContactsDenialSheet = false },
                            onOpenSettings = {
                                showContactsDenialSheet = false
                                PermissionHelper.openAppSettings(context)
                            }
                        )
                    }

                    // Single fluid LazyColumn rendering ALL contacts without truncation
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("directory_contacts_lazy_list"),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Sync status or one-tap permission card
                        item(key = "device_sync_banner") {
                            DeviceSyncBannerCard(
                                hasPermission = hasContactsPermission,
                                totalSyncedCount = directoryState.deviceContacts.size,
                                isLoading = directoryState.isLoadingDeviceContacts,
                                isMatchingDirectory = directoryState.isMatchingDirectory,
                                onActionClick = {
                                    if (PermissionHelper.hasPermission(context, Manifest.permission.READ_CONTACTS)) {
                                        hasContactsPermission = true
                                        chatViewModel.syncDeviceContacts(context, forceRefresh = true)
                                    } else {
                                        contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                    }
                                }
                            )
                        }

                        if (!isSearchActive) {
                            // BROWSE MODE: Section 1 — "Ya están en VYB"
                            item(key = "header_on_vyb") {
                                DirectorySectionHeader(
                                    title = "Ya están en VYB",
                                    count = splitSections.onVybContacts.size,
                                    subtitle = "Contactos guardados y amistades de tu agenda en VYB"
                                )
                            }

                            if (splitSections.onVybContacts.isEmpty()) {
                                item(key = "empty_on_vyb") {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = vybColors.nestedSurface,
                                        border = BorderStroke(1.dp, vybColors.hairlineBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (directoryState.isLoadingDeviceContacts || directoryState.isMatchingDirectory) {
                                                "Buscando quién de tu agenda ya tiene cuenta en VYB..."
                                            } else {
                                                "Aún no tienes contactos en VYB. Busca arriba por nombre, @usuario o teléfono."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = vybColors.secondaryText,
                                            modifier = Modifier.padding(14.dp)
                                        )
                                    }
                                }
                            } else {
                                items(
                                    items = splitSections.onVybContacts,
                                    key = { "vyb_${it.uid}" }
                                ) { item ->
                                    VybRegisteredContactRow(
                                        item = item,
                                        onOpenProfile = {
                                            onOpenContactProfile(
                                                item.uid,
                                                item.displayName,
                                                item.username,
                                                item.avatarUrl
                                            )
                                        },
                                        onOpenChat = {
                                            if (!item.isSavedContact && item.directoryEntry != null) {
                                                chatViewModel.saveContact(item.directoryEntry)
                                            }
                                            chatViewModel.startDirectChat(
                                                currentUser = currentUser,
                                                peerUid = item.uid,
                                                peerName = item.displayName,
                                                peerAvatar = item.avatarUrl
                                            )
                                            onDismiss()
                                        }
                                    )
                                }
                            }

                            // BROWSE MODE: Section 2 — "Contactos de tu teléfono / Invitar a VYB"
                            if (hasContactsPermission || splitSections.inviteDeviceContacts.isNotEmpty()) {
                                item(key = "header_invite_device") {
                                    DirectorySectionHeader(
                                        title = "Contactos de tu teléfono · Invitar a VYB",
                                        count = splitSections.inviteDeviceContacts.size,
                                        subtitle = "Recorre toda tu agenda e invita a quienes aún no están en VYB",
                                        modifier = Modifier.padding(top = 6.dp)
                                    )
                                }

                                if (splitSections.inviteDeviceContacts.isEmpty() && !directoryState.isLoadingDeviceContacts) {
                                    item(key = "empty_invite_device") {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = vybColors.nestedSurface,
                                            border = BorderStroke(1.dp, vybColors.hairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Todos los números detectados en tu agenda ya están en VYB o no se encontraron números locales.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = vybColors.secondaryText,
                                                modifier = Modifier.padding(14.dp)
                                            )
                                        }
                                    }
                                } else {
                                    items(
                                        items = splitSections.inviteDeviceContacts,
                                        key = { "invite_${it.canonicalPhoneKey}" }
                                    ) { contact ->
                                        DeviceInviteContactRow(
                                            contact = contact,
                                            onInviteClick = { shareVybInvite(context, contact.name) }
                                        )
                                    }
                                }
                            }
                        } else {
                            // ACTIVE SEARCH MODE: Section 1 — "En tus contactos"
                            if (localMatchCount > 0) {
                                item(key = "search_header_local") {
                                    DirectorySectionHeader(
                                        title = "En tus contactos",
                                        count = localMatchCount,
                                        subtitle = "Coincidencias instantáneas en VYB y en tu teléfono"
                                    )
                                }

                                items(
                                    items = filteredOnVyb,
                                    key = { "search_vyb_${it.uid}" }
                                ) { item ->
                                    VybRegisteredContactRow(
                                        item = item,
                                        onOpenProfile = {
                                            onOpenContactProfile(
                                                item.uid,
                                                item.displayName,
                                                item.username,
                                                item.avatarUrl
                                            )
                                        },
                                        onOpenChat = {
                                            if (!item.isSavedContact && item.directoryEntry != null) {
                                                chatViewModel.saveContact(item.directoryEntry)
                                            }
                                            chatViewModel.startDirectChat(
                                                currentUser = currentUser,
                                                peerUid = item.uid,
                                                peerName = item.displayName,
                                                peerAvatar = item.avatarUrl
                                            )
                                            onDismiss()
                                        }
                                    )
                                }

                                items(
                                    items = filteredInviteContacts,
                                    key = { "search_invite_${it.canonicalPhoneKey}" }
                                ) { contact ->
                                    DeviceInviteContactRow(
                                        contact = contact,
                                        onInviteClick = { shareVybInvite(context, contact.name) }
                                    )
                                }
                            }

                            // ACTIVE SEARCH MODE: Section 2 — "Resultados en VYB"
                            item(key = "search_header_global") {
                                DirectorySectionHeader(
                                    title = "Resultados en VYB",
                                    count = displayedGlobalResults.size,
                                    subtitle = if (isGlobalSearching) {
                                        "Consultando directorio global..."
                                    } else {
                                        "Directorio global por @usuario, nombre o teléfono"
                                    },
                                    modifier = Modifier.padding(top = if (localMatchCount > 0) 6.dp else 0.dp)
                                )
                            }

                            when (val state = directoryState.searchState) {
                                UiState.Loading -> {
                                    item(key = "global_loading") {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = vybColors.nestedSurface,
                                            border = BorderStroke(1.dp, vybColors.hairlineBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Text(
                                                    text = "Buscando \"${searchInput.trim()}\" en VYB...",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = vybColors.secondaryText
                                                )
                                            }
                                        }
                                    }
                                }
                                is UiState.Error -> {
                                    item(key = "global_error") {
                                        DirectoryGlobalErrorCard(
                                            message = state.message,
                                            onRetry = { triggerExplicitSearch() }
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    if (displayedGlobalResults.isNotEmpty()) {
                                        items(
                                            items = displayedGlobalResults,
                                            key = { "global_${it.uid}" }
                                        ) { found ->
                                            val isAlreadySaved = remember(uniqueContacts, found.uid) {
                                                uniqueContacts.any { it.contactUid == found.uid }
                                            }
                                            GlobalDirectoryResultCard(
                                                entry = found,
                                                isAlreadyContact = isAlreadySaved,
                                                onOpenProfile = {
                                                    onOpenContactProfile(
                                                        found.uid,
                                                        found.displayName,
                                                        found.username,
                                                        found.avatarUrl
                                                    )
                                                },
                                                onSaveContact = { chatViewModel.saveContact(found) },
                                                onStartChat = {
                                                    if (!isAlreadySaved) {
                                                        chatViewModel.saveContact(found)
                                                    }
                                                    chatViewModel.startDirectChat(
                                                        currentUser = currentUser,
                                                        peerUid = found.uid,
                                                        peerName = found.displayName,
                                                        peerAvatar = found.avatarUrl
                                                    )
                                                    onDismiss()
                                                },
                                                onSendRequest = {
                                                    chatViewModel.sendChatRequest(
                                                        currentUser = currentUser,
                                                        target = found,
                                                        note = "",
                                                        onSent = { onDismiss() }
                                                    )
                                                }
                                            )
                                        }
                                    } else if (localMatchCount == 0) {
                                        item(key = "global_and_local_empty") {
                                            DirectorySearchEmptyCard(
                                                query = searchInput.trim(),
                                                onSearchByUsername = {
                                                    val clean = searchInput.trim().removePrefix("@")
                                                    searchInput = "@$clean"
                                                    runCatching { searchFocusRequester.requestFocus() }
                                                },
                                                onInviteToVyb = { shareVybInvite(context) }
                                            )
                                        }
                                    } else {
                                        item(key = "global_no_extra") {
                                            Text(
                                                text = "No se encontraron usuarios adicionales fuera de tus contactos.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = vybColors.secondaryText,
                                                modifier = Modifier.padding(vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                null -> {
                                    if (localMatchCount == 0) {
                                        item(key = "global_hint_press_search") {
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = vybColors.nestedSurface,
                                                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = "Presiona \"Buscar\" para consultar en el directorio global de VYB.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = vybColors.secondaryText,
                                                    modifier = Modifier.padding(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "directory_bottom_spacer") {
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                } else {
                    // TAB 1: Crear Grupo (preserved intact with clean scrolling)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = groupTitle,
                            onValueChange = { groupTitle = it.take(60) },
                            label = { Text("Nombre del grupo") },
                            placeholder = { Text("Ej. Viaje a Guanacaste") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_title_input"),
                            shape = RoundedCornerShape(16.dp)
                        )

                        if (selectedMembers.isNotEmpty()) {
                            Text(
                                text = "Integrantes seleccionados (${selectedMembers.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedMembers.values.forEach { member ->
                                    InputChip(
                                        selected = true,
                                        onClick = { selectedMembers = selectedMembers - member.uid },
                                        label = { Text(member.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = "Quitar integrante",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = groupUserQuery,
                                onValueChange = { groupUserQuery = it },
                                label = { Text("Agregar por @usuario o teléfono") },
                                placeholder = { Text("@usuario") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (groupUserQuery.isNotBlank()) {
                                            keyboardController?.hide()
                                            chatViewModel.lookupUserExact(groupUserQuery)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("group_user_search_input")
                            )
                            IconButton(
                                onClick = {
                                    keyboardController?.hide()
                                    chatViewModel.lookupUserExact(groupUserQuery)
                                },
                                enabled = groupUserQuery.isNotBlank(),
                                modifier = Modifier.testTag("group_user_search_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Buscar usuario para el grupo")
                            }
                        }

                        when (val l = lookupState) {
                            UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                            is UiState.Error -> Text(l.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                            is UiState.Success -> {
                                val found = l.data
                                if (found == null) {
                                    Text(
                                        "No encontramos ninguna cuenta con ese dato.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vybColors.secondaryText
                                    )
                                } else if (found.uid != currentUser.userId) {
                                    val alreadySelected = found.uid in selectedMembers
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = vybColors.nestedSurface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            VybAvatar(avatarUrl = found.avatarUrl, displayName = found.displayName, size = 38.dp)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(found.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text("@${found.username}", style = MaterialTheme.typography.labelSmall, color = vybColors.secondaryText)
                                            }
                                            TextButton(
                                                onClick = {
                                                    selectedMembers = if (alreadySelected) {
                                                        selectedMembers - found.uid
                                                    } else {
                                                        selectedMembers + (
                                                            found.uid to GroupMemberSelection(
                                                                uid = found.uid,
                                                                displayName = found.displayName,
                                                                username = found.username,
                                                                avatarUrl = found.avatarUrl
                                                            )
                                                        )
                                                    }
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("group_lookup_toggle_button")
                                            ) {
                                                Text(if (alreadySelected) "Quitar" else "Agregar")
                                            }
                                        }
                                    }
                                }
                            }
                            null -> {}
                        }

                        Text("Tus contactos en VYB (puedes elegir varios):", style = MaterialTheme.typography.labelLarge)
                        if (splitSections.onVybContacts.isEmpty()) {
                            EmptyStateView(
                                title = "Sin contactos en VYB",
                                subtitle = "Busca personas arriba por @usuario o teléfono para sumarlas al grupo.",
                                illustration = EmptyIllustrationKind.CONTACTS
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                splitSections.onVybContacts.forEach { c ->
                                    val checked = c.uid in selectedMembers
                                    val toggleMember = {
                                        selectedMembers = if (checked) {
                                            selectedMembers - c.uid
                                        } else {
                                            selectedMembers + (
                                                c.uid to GroupMemberSelection(
                                                    uid = c.uid,
                                                    displayName = c.displayName,
                                                    username = c.username,
                                                    avatarUrl = c.avatarUrl
                                                )
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = if (checked) {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            width = if (checked) 1.25.dp else 0.75.dp,
                                            color = if (checked) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { toggleMember() }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 58.dp)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { toggleMember() }
                                            )
                                            VybAvatar(avatarUrl = c.avatarUrl, displayName = c.displayName, size = 40.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = c.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "@${c.username}",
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

                        VybPrimaryGradientButton(
                            text = if (selectedMembers.isEmpty()) {
                                "Crear chat grupal"
                            } else {
                                "Crear chat grupal (${selectedMembers.size + 1} integrantes)"
                            },
                            enabled = groupTitle.isNotBlank() && selectedMembers.isNotEmpty(),
                            onClick = {
                                val members = selectedMembers.values.map {
                                    Triple(it.uid, it.displayName, it.avatarUrl)
                                }
                                chatViewModel.createGroupChatWithMembers(currentUser, groupTitle, members)
                                onDismiss()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            testTag = "create_group_submit_button"
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupInfoMembersSheet(
    chat: Chat,
    currentUser: PublicUser,
    chatViewModel: ChatViewModel,
    onOpenMemberProfile: (uid: String, name: String, username: String?, avatar: String?) -> Unit,
    onGroupExited: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val peerProfiles by chatViewModel.peerProfiles.collectAsStateWithLifecycle()
    val contacts by chatViewModel.contactsState.collectAsStateWithLifecycle()
    val lookupState by chatViewModel.lookupResult.collectAsStateWithLifecycle()

    var searchInput by remember { mutableStateOf("") }
    var pendingMembers by remember { mutableStateOf<Map<String, GroupMemberSelection>>(emptyMap()) }
    var showLeaveGroupConfirm by remember { mutableStateOf(false) }
    var showDeleteGroupConfirm by remember { mutableStateOf(false) }
    val existingUids = remember(chat.participantUids) { chat.participantUids.toSet() }
    val availableContacts = remember(contacts, existingUids) {
        contacts.filter { it.contactUid !in existingUids }
    }

    LaunchedEffect(chat.participantUids) {
        chat.participantUids.filter { it != currentUser.userId }.forEach { uid ->
            chatViewModel.ensureObservingPublicProfile(uid)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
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
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("group_info_members_sheet"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VybAvatar(
                        avatarUrl = null,
                        displayName = chat.title ?: "Grupo VYB",
                        size = 52.dp,
                        showGradientRing = true
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chat.title?.takeIf { it.isNotBlank() } ?: "Grupo VYB",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${chat.participantUids.size} participantes",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                Text("Integrantes actuales", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chat.participantUids.forEach { uid ->
                        val isMe = uid == currentUser.userId
                        val profile = if (isMe) currentUser else peerProfiles[uid]
                        val name = profile?.displayName?.takeIf { it.isNotBlank() }
                            ?: chat.participantNames[uid]
                            ?: "Usuario VYB"
                        val avatar = profile?.avatarUrl?.takeIf { it.isNotBlank() }
                            ?: chat.participantAvatars[uid]
                        val status = resolveVisibleUserStatus(
                            user = profile,
                            isSavedContact = true,
                            isSelf = isMe
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (!isMe) {
                                        Modifier
                                            .clickable {
                                                onDismiss()
                                                onOpenMemberProfile(uid, name, profile?.username, avatar)
                                            }
                                            .testTag("group_member_row_$uid")
                                    } else Modifier
                                )
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VybAvatar(
                                avatarUrl = avatar,
                                displayName = name,
                                size = 40.dp,
                                statusText = status,
                                isVerified = profile?.verified == true
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMe) "$name (Tú)" else name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                profile?.username?.takeIf { it.isNotBlank() }?.let { uname ->
                                    Text(
                                        text = "@$uname",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vybColors.secondaryText
                                    )
                                }
                            }
                            if (!status.isNullOrBlank()) {
                                UserStatusBadge(status = status)
                            }
                            if (!isMe) {
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Ver perfil de $name",
                                    tint = vybColors.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Agregar participantes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                if (pendingMembers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pendingMembers.values.forEach { member ->
                            InputChip(
                                selected = true,
                                onClick = { pendingMembers = pendingMembers - member.uid },
                                label = { Text(member.displayName) },
                                trailingIcon = {
                                    Icon(Icons.Filled.Close, contentDescription = "Quitar", modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchInput,
                        onValueChange = { searchInput = it },
                        label = { Text("Buscar por @usuario o +506") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("group_add_search_input")
                    )
                    IconButton(
                        onClick = { chatViewModel.lookupUserExact(searchInput) },
                        enabled = searchInput.isNotBlank(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("group_add_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = "Buscar para agregar al grupo")
                    }
                }

                when (val l = lookupState) {
                    UiState.Loading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    is UiState.Error -> Text(l.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    is UiState.Success -> {
                        val found = l.data
                        if (found != null && found.uid !in existingUids) {
                            val selected = found.uid in pendingMembers
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = vybColors.nestedSurface,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VybAvatar(avatarUrl = found.avatarUrl, displayName = found.displayName, size = 36.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(found.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text("@${found.username}", style = MaterialTheme.typography.labelSmall, color = vybColors.secondaryText)
                                    }
                                    TextButton(
                                        onClick = {
                                            pendingMembers = if (selected) {
                                                pendingMembers - found.uid
                                            } else {
                                                pendingMembers + (
                                                    found.uid to GroupMemberSelection(
                                                        uid = found.uid,
                                                        displayName = found.displayName,
                                                        username = found.username,
                                                        avatarUrl = found.avatarUrl
                                                    )
                                                )
                                            }
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text(if (selected) "Quitar" else "Agregar")
                                    }
                                }
                            }
                        } else if (found != null && found.uid in existingUids) {
                            Text(
                                "${found.displayName} ya es integrante de este grupo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                    null -> {}
                }

                if (availableContacts.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        availableContacts.forEach { c ->
                            val checked = c.contactUid in pendingMembers
                            val toggle = {
                                pendingMembers = if (checked) {
                                    pendingMembers - c.contactUid
                                } else {
                                    pendingMembers + (
                                        c.contactUid to GroupMemberSelection(
                                            uid = c.contactUid,
                                            displayName = c.displayName,
                                            username = c.username,
                                            avatarUrl = c.avatarUrl
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { toggle() },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(checked = checked, onCheckedChange = { toggle() })
                                VybAvatar(avatarUrl = c.avatarUrl, displayName = c.displayName, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(c.displayName, style = MaterialTheme.typography.bodyMedium)
                                    Text("@${c.username}", style = MaterialTheme.typography.labelSmall, color = vybColors.secondaryText)
                                }
                            }
                        }
                    }
                }

                if (pendingMembers.isNotEmpty()) {
                    VybPrimaryGradientButton(
                        text = "Agregar al grupo (${pendingMembers.size})",
                        onClick = {
                            val list = pendingMembers.values.map { Triple(it.uid, it.displayName, it.avatarUrl) }
                            chatViewModel.addGroupParticipants(chat.id, list) {
                                pendingMembers = emptyMap()
                                chatViewModel.clearLookup()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "group_add_members_confirm_button"
                    )
                }

                HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)
                Text("Gestión del grupo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                OutlinedButton(
                    onClick = { showLeaveGroupConfirm = true },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("group_leave_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Salir del grupo",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (chat.createdBy == currentUser.userId) {
                    Button(
                        onClick = { showDeleteGroupConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("group_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Eliminar grupo para todos", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showLeaveGroupConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveGroupConfirm = false },
            title = { Text("Salir del grupo") },
            text = { Text("¿Deseas salir de \"${chat.title ?: "Grupo VYB"}\"? Ya no recibirás mensajes ni alertas de este grupo.") },
            confirmButton = {
                Button(
                    onClick = {
                        showLeaveGroupConfirm = false
                        chatViewModel.leaveGroup(chat.id, currentUser.displayName) {
                            onDismiss()
                            onGroupExited()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Salir", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLeaveGroupConfirm = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDeleteGroupConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteGroupConfirm = false },
            title = { Text("Eliminar grupo") },
            text = { Text("Se eliminará el grupo \"${chat.title ?: "Grupo VYB"}\" junto con todos sus mensajes para todos los integrantes. Esta acción no se puede deshacer.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteGroupConfirm = false
                        chatViewModel.deleteGroup(chat.id) {
                            onDismiss()
                            onGroupExited()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar grupo", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteGroupConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}
