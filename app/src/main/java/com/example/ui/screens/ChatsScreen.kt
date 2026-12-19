package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.withFrameNanos
import com.example.ui.components.ActiveComposeUnlockModeBar
import com.example.ui.components.InvisibleInkTextContainer
import com.example.ui.components.LockUnlockAnimatorView
import com.example.ui.components.LockedMessageCapsuleContent
import com.example.ui.components.LockedMessageConfigSheet
import com.example.ui.components.SendLongPressFirstTimeTooltip
import com.example.ui.components.SendLongPressQuickMenu
import com.example.ui.components.VybEmojiPickerPanel
import com.example.ui.components.VybLiquidGlassMenu
import com.example.ui.components.computeSpotlightVerticalPlacement
import com.example.ui.components.vybCoachmarkTarget
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.core.BitmapMemoryCache
import com.example.core.CallLogMessageCodec
import com.example.core.LocationHelper
import com.example.core.MediaUtils
import com.example.core.MessageUnlockEvaluator
import com.example.core.PermissionDenialBottomSheet
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import com.example.core.PreferencesStore
import com.example.core.VoicePlaybackManager
import com.example.core.VoiceRecorderSession
import com.example.core.formatVoiceDuration
import com.example.reactions.ReactionBadgesView
import com.example.reactions.ReactionCatalog
import com.example.reactions.ReactionFirestoreHelper
import com.example.reactions.ReactionFloatingBarController
import com.example.data.model.AiModelChoice
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.ChatRequest
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.Story
import com.example.data.model.StructuredChatSummary
import com.example.data.model.UiState
import com.example.ui.components.COSTA_RICA_TIME_ZONE
import com.example.ui.components.CallLogEventCard
import com.example.ui.components.ChatListShimmerSkeleton
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.ChatWallpaperPattern
import com.example.ui.components.ChatWallpaperPickerSheet
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.resolveVisibleUserStatus
import com.example.ui.components.VoiceNoteWaveform
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybBombIndicatorRow
import com.example.ui.components.VybBombMessageContainer
import com.example.ui.components.VybBombVisualStage
import com.example.ui.components.VybLogoBadge
import com.example.ui.components.VybMusicShareBottomSheet
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.YouTubeInlineChatCard
import com.example.ui.components.YouTubeLinkParser
import com.example.ui.components.ZoomableMediaLightbox
import com.example.ui.components.formatMessageTime
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.resolveBombUiRemainingSeconds
import com.example.ui.components.resolveBombVisualStage
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.theme.VybPink
import com.example.ui.theme.VybSenderBubbleBrush
import com.example.ui.theme.VybTimestampBubbleStyle
import com.example.ui.theme.VybTimestampListStyle
import com.example.ui.theme.VybViolet
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.ChatFilter
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.FeedViewModel
import com.example.ui.viewmodel.MessageDeliveryStatus
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    chatViewModel: ChatViewModel,
    feedViewModel: FeedViewModel,
    assistantViewModel: AssistantViewModel,
    aiModelChoice: AiModelChoice,
    onSelectModelChoice: (AiModelChoice) -> Unit,
    privateAreaLabel: String?,
    currentUser: PublicUser,
    privateUser: PrivateUser?,
    isSavingChatWallpaper: Boolean = false,
    onSelectChatWallpaperPreset: (String) -> Unit = {},
    onSelectChatGradientPreset: (String) -> Unit = {},
    onUploadChatWallpaperPhoto: (Uri) -> Unit = {},
    blockedUids: List<String> = privateUser?.blockedUids ?: emptyList(),
    onBlockUser: (uid: String, displayName: String) -> Unit = { _, _ -> },
    onUnblockUser: (uid: String) -> Unit = {},
    onBlockByIdentifier: (query: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    loadFullMediaFile: suspend (String) -> File?,
    onOpenAssistant: (tab: AssistantToolTab, prompt: String?, draft: String, chat: Chat?, messages: List<ChatMessage>) -> Unit,
    onStartCall: (calleeUid: String, calleeName: String, calleeAvatar: String?, isVideo: Boolean) -> Unit,
    activeGroupCallByChatId: Map<String, CallSession> = emptyMap(),
    onStartGroupCall: (chat: Chat, isVideo: Boolean) -> Unit = { _, _ -> },
    onJoinGroupCall: (CallSession) -> Unit = {},
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val selectedChat by chatViewModel.selectedChat.collectAsStateWithLifecycle()
    val messagesState by chatViewModel.messagesState.collectAsStateWithLifecycle()
    val storiesState by feedViewModel.storiesState.collectAsStateWithLifecycle()
    val storyAuthorProfiles by feedViewModel.authorProfiles.collectAsStateWithLifecycle()
    var inspectedContact by remember { mutableStateOf<GroupMemberSelection?>(null) }
    var viewingStoryAuthorId by remember { mutableStateOf<String?>(null) }

    val activeStoriesByAuthor = remember(storiesState) {
        val nowMs = System.currentTimeMillis()
        val raw = (storiesState as? UiState.Success)?.data.orEmpty()
        raw.filter { story ->
            story.authorId.isNotBlank() &&
                (story.expiresAt == null || story.expiresAt.toDate().time > nowMs)
        }.groupBy { it.authorId }
    }
    val activeStoryAuthorIds = activeStoriesByAuthor.keys

    val openAuthorStory: (String) -> Unit = { authorUid ->
        if (authorUid.isNotBlank() && !activeStoriesByAuthor[authorUid].isNullOrEmpty()) {
            viewingStoryAuthorId = authorUid
        }
    }

    val readReceiptsEnabled = privateUser?.readReceipts != false
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    val openContactProfile: (String, String, String?, String?) -> Unit = { uid, name, username, avatar ->
        if (uid.isNotBlank() && uid != currentUser.userId) {
            inspectedContact = GroupMemberSelection(
                uid = uid,
                displayName = name,
                username = username.orEmpty(),
                avatarUrl = avatar
            )
        }
    }

    if (isExpanded) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(380.dp)
                    .fillMaxHeight()
            ) {
                ChatListView(
                    chatViewModel = chatViewModel,
                    currentUser = currentUser,
                    privateUser = privateUser,
                    readReceiptsEnabled = readReceiptsEnabled,
                    selectedChatId = selectedChat?.id,
                    blockedUids = blockedUids,
                    onBlockUser = onBlockUser,
                    onUnblockUser = onUnblockUser,
                    onBlockByIdentifier = onBlockByIdentifier,
                    onOpenContactProfile = openContactProfile,
                    activeStoryAuthorIds = activeStoryAuthorIds,
                    onOpenAuthorStory = openAuthorStory,
                    isMediumScreen = false
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(0.75.dp)
                    .background(vybColors.hairlineBorder)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(vybColors.chatCanvas),
                contentAlignment = Alignment.Center
            ) {
                val chat = selectedChat
                if (chat != null) {
                    BackHandler { chatViewModel.openChat(null) }
                    ChatRoomScreen(
                        chat = chat,
                        messagesState = messagesState,
                        currentUser = currentUser,
                        privateUser = privateUser,
                        isSavingChatWallpaper = isSavingChatWallpaper,
                        onSelectChatWallpaperPreset = onSelectChatWallpaperPreset,
                        onSelectChatGradientPreset = onSelectChatGradientPreset,
                        onUploadChatWallpaperPhoto = onUploadChatWallpaperPhoto,
                        chatViewModel = chatViewModel,
                        assistantViewModel = assistantViewModel,
                        aiModelChoice = aiModelChoice,
                        onSelectModelChoice = onSelectModelChoice,
                        privateAreaLabel = privateAreaLabel,
                        loadFullMediaFile = loadFullMediaFile,
                        onBack = { chatViewModel.openChat(null) },
                        onStartCall = onStartCall,
                        activeGroupCall = activeGroupCallByChatId[chat.id],
                        onStartGroupCall = onStartGroupCall,
                        onJoinGroupCall = onJoinGroupCall,
                        onOpenContactProfile = openContactProfile,
                        activeStoryAuthorIds = activeStoryAuthorIds,
                        onOpenAuthorStory = openAuthorStory,
                        showBackButton = false
                    )
                } else {
                    ChatWallpaperBackground(
                        presetKey = privateUser?.chatWallpaperPreset,
                        wallpaperUrl = privateUser?.chatWallpaperUrl,
                        isDark = vybColors.isDark
                    )
                    EmptyStateView(
                        title = "Selecciona un chat",
                        subtitle = "Elige una conversación de la lista o busca contactos para empezar a vibrar.",
                        illustration = EmptyIllustrationKind.CHATS,
                        modifier = Modifier.padding(24.dp)
                    )
                }
            }
        }
    } else {
        val persistedChatListState = rememberLazyListState()
        AnimatedContent(
            targetState = selectedChat != null,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffsetX = { (it * 0.22f).toInt() }
                    ) + fadeIn(tween(180, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                targetOffsetX = { -(it * 0.08f).toInt() }
                            ) + fadeOut(tween(140))
                        )
                } else {
                    (slideInHorizontally(
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        initialOffsetX = { -(it * 0.08f).toInt() }
                    ) + fadeIn(tween(170, easing = FastOutSlowInEasing)))
                        .togetherWith(
                            slideOutHorizontally(
                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                targetOffsetX = { (it * 0.22f).toInt() }
                            ) + fadeOut(tween(130))
                        )
                }
            },
            label = "chats_list_room_transition"
        ) { inRoom ->
            val chat = selectedChat
            if (inRoom && chat != null) {
                BackHandler { chatViewModel.openChat(null) }
                ChatRoomScreen(
                    chat = chat,
                    messagesState = messagesState,
                    currentUser = currentUser,
                    privateUser = privateUser,
                    isSavingChatWallpaper = isSavingChatWallpaper,
                    onSelectChatWallpaperPreset = onSelectChatWallpaperPreset,
                    onSelectChatGradientPreset = onSelectChatGradientPreset,
                    onUploadChatWallpaperPhoto = onUploadChatWallpaperPhoto,
                    chatViewModel = chatViewModel,
                    assistantViewModel = assistantViewModel,
                    aiModelChoice = aiModelChoice,
                    onSelectModelChoice = onSelectModelChoice,
                    privateAreaLabel = privateAreaLabel,
                    loadFullMediaFile = loadFullMediaFile,
                    onBack = { chatViewModel.openChat(null) },
                    onStartCall = onStartCall,
                    activeGroupCall = activeGroupCallByChatId[chat.id],
                    onStartGroupCall = onStartGroupCall,
                    onJoinGroupCall = onJoinGroupCall,
                    onOpenContactProfile = openContactProfile,
                    activeStoryAuthorIds = activeStoryAuthorIds,
                    onOpenAuthorStory = openAuthorStory,
                    showBackButton = true
                )
            } else {
                ChatListView(
                    chatViewModel = chatViewModel,
                    currentUser = currentUser,
                    privateUser = privateUser,
                    readReceiptsEnabled = readReceiptsEnabled,
                    selectedChatId = null,
                    blockedUids = blockedUids,
                    onBlockUser = onBlockUser,
                    onUnblockUser = onUnblockUser,
                    onBlockByIdentifier = onBlockByIdentifier,
                    onOpenContactProfile = openContactProfile,
                    activeStoryAuthorIds = activeStoryAuthorIds,
                    onOpenAuthorStory = openAuthorStory,
                    isMediumScreen = widthSizeClass == WindowWidthSizeClass.Medium,
                    listState = persistedChatListState
                )
            }
        }
    }

    viewingStoryAuthorId?.let { targetAuthorId ->
        val authorStories = activeStoriesByAuthor[targetAuthorId].orEmpty()
        if (authorStories.isNotEmpty()) {
            StoryViewerDialog(
                stories = authorStories,
                startIndex = 0,
                currentUserId = currentUser.userId,
                authorProfiles = storyAuthorProfiles,
                onViewed = { feedViewModel.markStoryViewed(it) },
                loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
                loadViewers = { story -> feedViewModel.loadStoryViewers(story.viewerUids, story.authorId) },
                onEditCaption = { story, updatedCaption, done ->
                    feedViewModel.updateStoryCaption(story, updatedCaption, done)
                },
                onDeleteStory = { story ->
                    feedViewModel.deleteStory(story) {
                        if (authorStories.size <= 1) {
                            viewingStoryAuthorId = null
                        }
                    }
                },
                onReply = { story, text ->
                    viewingStoryAuthorId = null
                    val liveAuthor = storyAuthorProfiles[story.authorId]
                    val resolvedName = liveAuthor?.displayName?.takeIf { it.isNotBlank() } ?: story.authorName
                    val resolvedAvatar = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() } ?: story.authorAvatarUrl
                    chatViewModel.startDirectChat(
                        currentUser = currentUser,
                        peerUid = story.authorId,
                        peerName = resolvedName,
                        peerAvatar = resolvedAvatar,
                        initialMessage = text
                    )
                },
                onDismiss = { viewingStoryAuthorId = null }
            )
        } else {
            LaunchedEffect(targetAuthorId) { viewingStoryAuthorId = null }
        }
    }

    inspectedContact?.let { target ->
        ContactProfileSheet(
            contactUid = target.uid,
            fallbackName = target.displayName,
            fallbackUsername = target.username.takeIf { it.isNotBlank() },
            fallbackAvatar = target.avatarUrl,
            currentUser = currentUser,
            chatViewModel = chatViewModel,
            feedViewModel = feedViewModel,
            isBlocked = target.uid in blockedUids,
            onToggleBlock = { uid, name, currentlyBlocked ->
                if (currentlyBlocked) {
                    onUnblockUser(uid)
                } else {
                    onBlockUser(uid, name)
                }
            },
            onDismiss = { inspectedContact = null },
            onOpenDirectChat = { uid, name, avatar ->
                chatViewModel.startDirectChat(
                    currentUser = currentUser,
                    peerUid = uid,
                    peerName = name,
                    peerAvatar = avatar
                )
            },
            onStartCall = onStartCall
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatListView(
    chatViewModel: ChatViewModel,
    currentUser: PublicUser,
    privateUser: PrivateUser? = null,
    readReceiptsEnabled: Boolean,
    selectedChatId: String? = null,
    blockedUids: List<String> = emptyList(),
    onBlockUser: (uid: String, displayName: String) -> Unit = { _, _ -> },
    onUnblockUser: (uid: String) -> Unit = {},
    onBlockByIdentifier: (query: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onOpenContactProfile: (uid: String, name: String, username: String?, avatar: String?) -> Unit = { _, _, _, _ -> },
    activeStoryAuthorIds: Set<String> = emptySet(),
    onOpenAuthorStory: (String) -> Unit = {},
    isMediumScreen: Boolean = false,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context) }
    val pinnedChatIds by prefsStore.pinnedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val mutedChatIds by prefsStore.mutedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val vybColors = LocalVybColors.current
    val haptic = LocalHapticFeedback.current
    val chatsState by chatViewModel.filteredChatsState.collectAsStateWithLifecycle()
    val requestsState by chatViewModel.chatRequestsState.collectAsStateWithLifecycle()
    val incomingPending by chatViewModel.incomingPendingRequests.collectAsStateWithLifecycle()
    val busyRequestIds by chatViewModel.busyRequestIds.collectAsStateWithLifecycle()
    val searchQuery by chatViewModel.chatSearch.collectAsStateWithLifecycle()
    val chatFilter by chatViewModel.chatFilter.collectAsStateWithLifecycle()
    val contacts by chatViewModel.contactsState.collectAsStateWithLifecycle()
    val peerProfiles by chatViewModel.peerProfiles.collectAsStateWithLifecycle()

    var showContactsSheet by remember { mutableStateOf(false) }
    var showAllPendingRequests by remember { mutableStateOf(false) }
    var contextMenuChat by remember { mutableStateOf<Chat?>(null) }
    var blockTargetChat by remember { mutableStateOf<Chat?>(null) }
    var deleteDirectConfirmChat by remember { mutableStateOf<Chat?>(null) }
    var leaveGroupConfirmChat by remember { mutableStateOf<Chat?>(null) }
    var deleteGroupConfirmChat by remember { mutableStateOf<Chat?>(null) }

    LaunchedEffect(Unit) {
        if (chatFilter != ChatFilter.ALL) {
            chatViewModel.setChatFilter(ChatFilter.ALL)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header dynamically synchronized with Light / AMOLED mode and active global theme
        val headerBgBrush = if (vybColors.hasCustomBackground) {
            vybColors.customHeaderScrimBrush
        } else {
            vybColors.headerSurfaceBrush
        }
        val headerTitleColor = MaterialTheme.colorScheme.onBackground
        val headerSubtitleColor = vybColors.secondaryText
        val searchBgColor = if (vybColors.hasCustomBackground) {
            if (vybColors.isDark) Color(0xCC141422) else Color(0xF2FFFFFF)
        } else {
            vybColors.tileSurface
        }
        val searchBorderColor = vybColors.hairlineBorder
        val searchTextColor = MaterialTheme.colorScheme.onSurface
        val searchPlaceholderColor = vybColors.secondaryText
        val searchIconColor = vybColors.secondaryText

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBgBrush)
                .testTag("chats_header_container"),
            contentAlignment = Alignment.TopCenter
        ) {
            CompositionLocalProvider(LocalContentColor provides headerTitleColor) {
            Column(
                modifier = Modifier
                    .then(if (isMediumScreen) Modifier.widthIn(max = 720.dp) else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Chats",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = headerTitleColor
                        )
                        Text(
                            text = "Tus conversaciones",
                            style = MaterialTheme.typography.bodySmall,
                            color = headerSubtitleColor
                        )
                    }
                    IconButton(
                        onClick = { showContactsSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .vybCoachmarkTarget("chats_contacts_button")
                            .clip(CircleShape)
                            .background(searchBgColor)
                            .border(
                                width = 1.dp,
                                color = searchBorderColor,
                                shape = CircleShape
                            )
                            .testTag("chats_contacts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Contacts,
                            contentDescription = "Contactos, solicitudes y grupos",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // Sleek rounded search bar
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = searchBgColor,
                    border = BorderStroke(1.dp, searchBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = searchIconColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Buscar nombre, @usuario o mensaje...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = searchPlaceholderColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { chatViewModel.setChatSearch(it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = searchTextColor
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chats_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { chatViewModel.setChatSearch("") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = searchIconColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
            }
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = vybColors.hairlineBorder
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxHeight()
                .then(if (isMediumScreen) Modifier.widthIn(max = 720.dp) else Modifier)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (chatFilter == ChatFilter.REQUESTS) {
                when (val reqState = requestsState) {
                    UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            EmptyStateView(
                                title = "No se pudieron cargar las solicitudes",
                                subtitle = reqState.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        val q = searchQuery.trim().lowercase()
                        val filteredReqs = reqState.data.filter { req ->
                            q.isBlank() ||
                                req.fromName.lowercase().contains(q) ||
                                req.fromUsername.lowercase().contains(q) ||
                                req.toName.lowercase().contains(q) ||
                                req.toUsername.lowercase().contains(q)
                        }
                        val received = filteredReqs.filter { it.toUid == currentUser.userId }
                        val sent = filteredReqs.filter { it.fromUid == currentUser.userId }

                        if (filteredReqs.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = "No tienes solicitudes pendientes",
                                    subtitle = "Busca amigos por @usuario o teléfono +506 para enviarles una solicitud de chat.",
                                    actionLabel = "Buscar contactos",
                                    onAction = { showContactsSheet = true }
                                )
                            }
                        } else {
                            if (received.isNotEmpty()) {
                                item(key = "header_received_requests") {
                                    Text(
                                        text = "Recibidas (${received.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = vybColors.secondaryText,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                                items(received, key = { "in_${it.id}" }) { req ->
                                    ChatRequestCard(
                                        request = req,
                                        currentUserId = currentUser.userId,
                                        isBusy = req.id in busyRequestIds,
                                        onAccept = { chatViewModel.acceptRequest(req, currentUser) },
                                        onReject = { chatViewModel.rejectRequest(req) },
                                        onDelete = { chatViewModel.deleteRequest(req) },
                                        onOpenChat = { chatId -> chatViewModel.openChat(chatId, readReceiptsEnabled) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                            if (sent.isNotEmpty()) {
                                item(key = "header_sent_requests") {
                                    Text(
                                        text = "Enviadas (${sent.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = vybColors.secondaryText,
                                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 2.dp)
                                    )
                                }
                                items(sent, key = { "out_${it.id}" }) { req ->
                                    ChatRequestCard(
                                        request = req,
                                        currentUserId = currentUser.userId,
                                        isBusy = req.id in busyRequestIds,
                                        onAccept = {},
                                        onReject = {},
                                        onDelete = { chatViewModel.deleteRequest(req) },
                                        onOpenChat = { chatId -> chatViewModel.openChat(chatId, readReceiptsEnabled) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Quick incoming requests preview banner
                if (incomingPending.isNotEmpty()) {
                    item(key = "incoming_requests_banner") {
                        val firstReq = incomingPending.first()
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("incoming_requests_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Filled.MarkChatUnread,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (incomingPending.size == 1) "1 solicitud de chat" else "${incomingPending.size} solicitudes de chat",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (incomingPending.size > 1) {
                                        TextButton(
                                            onClick = { showAllPendingRequests = !showAllPendingRequests },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (showAllPendingRequests) "Ocultar" else "Ver todas")
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    VybAvatar(
                                        avatarUrl = firstReq.fromAvatarUrl,
                                        displayName = firstReq.fromName,
                                        size = 40.dp
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(firstReq.fromName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "@${firstReq.fromUsername} quiere chatear contigo",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = vybColors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { chatViewModel.acceptRequest(firstReq, currentUser) },
                                        enabled = firstReq.id !in busyRequestIds,
                                        colors = ButtonDefaults.buttonColors(containerColor = vybColors.sageGreen),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("banner_accept_request")
                                    ) {
                                        Text("Aceptar", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                    OutlinedButton(
                                        onClick = { chatViewModel.rejectRequest(firstReq) },
                                        enabled = firstReq.id !in busyRequestIds,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("banner_reject_request")
                                    ) {
                                        Text("Rechazar")
                                    }
                                    IconButton(
                                        onClick = { chatViewModel.deleteRequest(firstReq) },
                                        enabled = firstReq.id !in busyRequestIds,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("banner_delete_request")
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Eliminar solicitud",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (showAllPendingRequests && incomingPending.size > 1) {
                        items(incomingPending.drop(1), key = { "extra_in_${it.id}" }) { req ->
                            ChatRequestCard(
                                request = req,
                                currentUserId = currentUser.userId,
                                isBusy = req.id in busyRequestIds,
                                onAccept = { chatViewModel.acceptRequest(req, currentUser) },
                                onReject = { chatViewModel.rejectRequest(req) },
                                onDelete = { chatViewModel.deleteRequest(req) },
                                onOpenChat = { chatId -> chatViewModel.openChat(chatId, readReceiptsEnabled) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }

                when (val state = chatsState) {
                    UiState.Loading -> {
                        item {
                            ChatListShimmerSkeleton()
                        }
                    }
                    is UiState.Error -> {
                        item {
                            EmptyStateView(
                                title = "Error al cargar chats",
                                subtitle = state.message
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (state.data.isEmpty()) {
                            item {
                                EmptyStateView(
                                    title = if (searchQuery.isNotBlank()) {
                                        "Sin coincidencias"
                                    } else {
                                        "Aún no tienes chats activos"
                                    },
                                    subtitle = if (searchQuery.isNotBlank()) {
                                        "No encontramos chats con \"$searchQuery\" por nombre, @usuario o texto."
                                    } else {
                                        "Busca a tus amigos por @usuario o número +506 para chatear al instante."
                                    },
                                    illustration = EmptyIllustrationKind.CHATS,
                                    actionLabel = if (searchQuery.isNotBlank()) null else "Buscar contactos",
                                    onAction = if (searchQuery.isNotBlank()) null else {
                                        { showContactsSheet = true }
                                    }
                                )
                            }
                        } else {
                            val orderedChats = state.data.sortedByDescending { it.id in pinnedChatIds }
                            items(
                                items = orderedChats,
                                key = { it.id },
                                contentType = { it.chatType }
                            ) { chat ->
                                val isPinned = chat.id in pinnedChatIds
                                val isMuted = chat.id in mutedChatIds
                                val peerUid = if (chat.chatType == "direct") {
                                    ChatViewModel.resolvePeerUid(chat, currentUser.userId)
                                } else {
                                    null
                                }
                                val livePeer = peerUid?.let { peerProfiles[it] }
                                val isPeerSavedContact = peerUid != null && contacts.any { it.contactUid == peerUid }
                                val isPeerOnline = isPeerOnlineVisible(livePeer, isSavedContact = isPeerSavedContact)
                                val displayTitle = livePeer?.displayName?.takeIf { it.isNotBlank() }
                                    ?: ChatViewModel.resolveChatDisplayTitle(chat, currentUser.userId)
                                val peerAvatar = livePeer?.avatarUrl?.takeIf { it.isNotBlank() }
                                    ?: ChatViewModel.resolvePeerAvatar(chat, currentUser.userId)
                                val unread = chat.unreadCounts[currentUser.userId] ?: 0L
                                val visibleLastMessage = ChatViewModel.resolveVisibleLastMessage(chat, currentUser.userId)
                                val isLastFromMe = chat.lastMessageSenderId == currentUser.userId &&
                                    visibleLastMessage != "Conversación vacía" &&
                                    chat.lastMessageText.isNotBlank()
                                val lastMsgStatus = if (isLastFromMe) {
                                    ChatViewModel.resolveChatLastMessageStatus(
                                        chat = chat,
                                        currentUid = currentUser.userId,
                                        readReceiptsEnabled = readReceiptsEnabled
                                    )
                                } else {
                                    MessageDeliveryStatus.SENT
                                }
                                val listCheckColor by animateColorAsState(
                                    targetValue = when (lastMsgStatus) {
                                        MessageDeliveryStatus.READ -> Color(0xFF38BDF8)
                                        MessageDeliveryStatus.DELIVERED -> vybColors.secondaryText.copy(alpha = 0.78f)
                                        MessageDeliveryStatus.SENT -> vybColors.secondaryText.copy(alpha = 0.58f)
                                    },
                                    animationSpec = tween(220),
                                    label = "chat_list_read_check"
                                )
                                val isSelected = selectedChatId != null && chat.id == selectedChatId

                                Card(
                                    shape = RoundedCornerShape(22.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = when {
                                            isSelected -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            isPinned -> MaterialTheme.colorScheme.surfaceContainerHigh
                                            else -> MaterialTheme.colorScheme.surfaceContainer
                                        }
                                    ),
                                    elevation = CardDefaults.cardElevation(
                                        defaultElevation = if (isSelected) 0.dp else vybColors.cardElevationDp
                                    ),
                                    border = BorderStroke(
                                        if (isSelected) 1.5.dp else 0.75.dp,
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isPinned -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                            else -> vybColors.hairlineBorder
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .combinedClickable(
                                            onClick = { chatViewModel.openChat(chat.id, readReceiptsEnabled) },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                contextMenuChat = chat
                                            }
                                        )
                                        .testTag("chat_item_${chat.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val peerHasActiveStory = peerUid != null && peerUid in activeStoryAuthorIds
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    if (peerHasActiveStory) {
                                                        Modifier
                                                            .clickable { onOpenAuthorStory(peerUid!!) }
                                                            .testTag("chat_list_story_avatar_${chat.id}")
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            VybAvatar(
                                                avatarUrl = peerAvatar,
                                                displayName = displayTitle,
                                                size = 50.dp,
                                                showStoryRing = peerHasActiveStory
                                            )
                                        }
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = displayTitle,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = if (unread > 0L) FontWeight.Bold else FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    val visiblePeerStatus = resolveVisibleUserStatus(
                                                        user = livePeer,
                                                        isSavedContact = isPeerOnline
                                                    )
                                                    if (visiblePeerStatus != null) {
                                                        UserStatusBadge(
                                                            status = visiblePeerStatus,
                                                            modifier = Modifier.testTag("chat_peer_status_${chat.id}")
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    if (isLastFromMe) {
                                                        Icon(
                                                            imageVector = if (lastMsgStatus == MessageDeliveryStatus.SENT) {
                                                                Icons.Filled.Done
                                                            } else {
                                                                Icons.Filled.DoneAll
                                                            },
                                                            contentDescription = when (lastMsgStatus) {
                                                                MessageDeliveryStatus.READ -> "Leído"
                                                                MessageDeliveryStatus.DELIVERED -> "Entregado"
                                                                MessageDeliveryStatus.SENT -> "Enviado"
                                                            },
                                                            tint = listCheckColor,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = formatRelativeTime(chat.lastMessageAt),
                                                        style = VybTimestampListStyle,
                                                        color = if (unread > 0L) {
                                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
                                                        } else {
                                                            vybColors.secondaryText.copy(alpha = 0.72f)
                                                        }
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = visibleLastMessage.ifBlank { "Sin mensajes todavía" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = if (unread > 0L) MaterialTheme.colorScheme.onSurface else vybColors.secondaryText,
                                                    fontWeight = if (unread > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (isPinned) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PushPin,
                                                        contentDescription = "Conversación fijada",
                                                        tint = MaterialTheme.colorScheme.secondary,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .testTag("chat_pinned_badge_${chat.id}")
                                                    )
                                                }
                                                if (isMuted) {
                                                    Icon(
                                                        imageVector = Icons.Filled.NotificationsOff,
                                                        contentDescription = "Conversación silenciada",
                                                        tint = vybColors.secondaryText,
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .testTag("chat_muted_badge_${chat.id}")
                                                    )
                                                }
                                                if (unread > 0L) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(23.dp)
                                                            .clip(CircleShape)
                                                            .background(com.example.ui.theme.VybBadgeGradientBrush),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = unread.coerceAtMost(99L).toString(),
                                                            style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color.White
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
        }
        }
    }

    if (showContactsSheet) {
        ContactsAndGroupSheet(
            chatViewModel = chatViewModel,
            currentUser = currentUser,
            contacts = contacts,
            onOpenContactProfile = onOpenContactProfile,
            onDismiss = {
                chatViewModel.clearLookup()
                showContactsSheet = false
            }
        )
    }

    contextMenuChat?.let { targetChat ->
        val ctxPeerUid = if (targetChat.chatType == "direct") {
            ChatViewModel.resolvePeerUid(targetChat, currentUser.userId)
        } else null
        val ctxLivePeer = ctxPeerUid?.let { peerProfiles[it] }
        val ctxTitle = ctxLivePeer?.displayName?.takeIf { it.isNotBlank() }
            ?: ChatViewModel.resolveChatDisplayTitle(targetChat, currentUser.userId)
        val ctxAvatar = ctxLivePeer?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: ChatViewModel.resolvePeerAvatar(targetChat, currentUser.userId)
        val optimisticBuzzByChat by chatViewModel.optimisticBuzzByChat.collectAsStateWithLifecycle()
        val todayKey = ChatViewModel.currentDateKey()
        val optimisticUsed = optimisticBuzzByChat[targetChat.id]?.takeIf { it.first == todayKey }?.second ?: 0
        val remainingBuzzes = ChatViewModel.remainingDailyBuzzCountForChat(
            chat = targetChat,
            messages = emptyList(),
            currentUid = currentUser.userId,
            optimisticUsedToday = optimisticUsed
        )

        ChatListContextMenuSheet(
            chat = targetChat,
            chatTitle = ctxTitle,
            peerAvatar = ctxAvatar,
            currentUser = currentUser,
            remainingBuzzes = remainingBuzzes,
            isPinned = targetChat.id in pinnedChatIds,
            isMuted = targetChat.id in mutedChatIds,
            onTogglePin = {
                scope.launch {
                    val pinned = prefsStore.togglePinnedChat(targetChat.id)
                    Toast.makeText(
                        context,
                        if (pinned) "Conversación fijada" else "Conversación desfijada",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onToggleMute = {
                scope.launch {
                    val muted = prefsStore.toggleMutedChat(targetChat.id)
                    Toast.makeText(
                        context,
                        if (muted) "Conversación silenciada" else "Notificaciones activadas",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { contextMenuChat = null },
            onOpenChat = { chatViewModel.openChat(targetChat.id, readReceiptsEnabled) },
            onSendBuzz = {
                chatViewModel.sendBuzz(
                    chat = targetChat,
                    sender = currentUser,
                    currentPrivateUser = privateUser
                )
            },
            onRequestBlock = { blockTargetChat = targetChat },
            onRequestDeleteDirectChat = { deleteDirectConfirmChat = targetChat },
            onRequestLeaveGroup = { leaveGroupConfirmChat = targetChat },
            onRequestDeleteGroup = { deleteGroupConfirmChat = targetChat }
        )
    }

    blockTargetChat?.let { targetChat ->
        ChatListBlockContactDialog(
            chat = targetChat,
            currentUid = currentUser.userId,
            peerProfiles = peerProfiles,
            blockedUids = blockedUids,
            onBlockUser = onBlockUser,
            onUnblockUser = onUnblockUser,
            onBlockByIdentifier = onBlockByIdentifier,
            onDismiss = { blockTargetChat = null }
        )
    }

    deleteDirectConfirmChat?.let { targetChat ->
        com.example.ui.components.VybConfirmDialog(
            title = "Eliminar conversación",
            message = "Este chat y todo su historial se borrarán de tu cuenta.",
            confirmText = "Eliminar",
            icon = Icons.Filled.DeleteOutline,
            isDestructive = true,
            onConfirm = {
                deleteDirectConfirmChat = null
                chatViewModel.deleteChat(targetChat.id)
            },
            onDismiss = { deleteDirectConfirmChat = null }
        )
    }

    leaveGroupConfirmChat?.let { targetChat ->
        com.example.ui.components.VybConfirmDialog(
            title = "Salir del grupo",
            message = "Dejarás de recibir mensajes y ubicación en vivo de este grupo.",
            confirmText = "Salir",
            isDestructive = true,
            onConfirm = {
                leaveGroupConfirmChat = null
                chatViewModel.leaveGroup(targetChat.id, currentUser.displayName)
            },
            onDismiss = { leaveGroupConfirmChat = null }
        )
    }

    deleteGroupConfirmChat?.let { targetChat ->
        com.example.ui.components.VybConfirmDialog(
            title = "Eliminar grupo",
            message = "El grupo se eliminará permanentemente para todos sus integrantes.",
            confirmText = "Eliminar grupo",
            icon = Icons.Filled.DeleteForever,
            isDestructive = true,
            onConfirm = {
                deleteGroupConfirmChat = null
                chatViewModel.deleteGroup(targetChat.id)
            },
            onDismiss = { deleteGroupConfirmChat = null }
        )
    }
}

@Composable
private fun ChatRequestCard(
    request: ChatRequest,
    currentUserId: String,
    isBusy: Boolean,
    onAccept: () -> Unit,
    onReject: () -> Unit,
    onDelete: () -> Unit,
    onOpenChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isIncoming = request.toUid == currentUserId
    val peerName = if (isIncoming) request.fromName else request.toName
    val peerUsername = if (isIncoming) request.fromUsername else request.toUsername
    val peerAvatar = if (isIncoming) request.fromAvatarUrl else request.toAvatarUrl

    val statusText = when (request.status) {
        "accepted" -> "Aceptada"
        "rejected" -> "Rechazada"
        else -> if (isIncoming) "Pendiente" else "Enviada"
    }
    val statusColor = when (request.status) {
        "accepted" -> vybColors.sinpeEmerald
        "rejected" -> MaterialTheme.colorScheme.error
        else -> vybColors.linkAccent
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
        border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_request_card_${request.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                VybAvatar(avatarUrl = peerAvatar, displayName = peerName, size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peerName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@$peerUsername · ${formatRelativeTime(request.updatedAt ?: request.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            request.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = "“$note”",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isIncoming && request.status == "pending") {
                    Button(
                        onClick = onAccept,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = vybColors.sinpeEmerald),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("accept_request_${request.id}")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(Modifier.width(4.dp))
                        Text("Aceptar", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("reject_request_${request.id}")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Rechazar")
                    }
                } else if (request.status == "accepted" && !request.chatId.isNullOrBlank()) {
                    Button(
                        onClick = { onOpenChat(request.chatId) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Abrir chat")
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }

                OutlinedButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("delete_request_${request.id}")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Eliminar solicitud",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

private enum class VoiceDraftStage {
    IDLE,
    RECORDING,
    PREVIEW
}

private enum class SpotlightMode {
    REACTION,
    MENU
}

private enum class RecentMediaFilter(val label: String) {
    ALL("Todos"),
    PHOTOS("Fotos"),
    VIDEOS("Vídeos"),
    AUDIO("Audio"),
    DOCS("Docs")
}

private data class InChatAiLaunchState(
    val mode: InChatAiMode,
    val prompt: String? = null,
    val draft: String = ""
)

internal enum class ChatAutoScrollCommand {
    NONE,
    JUMP_TO_BOTTOM,
    ANIMATE_TO_BOTTOM
}

internal fun resolveChatAutoScrollCommand(
    chatId: String,
    initialScrolledChatId: String?,
    prevLastMessageId: String?,
    newLastMessageId: String?,
    newLastMessageSenderId: String?,
    currentUserId: String,
    pendingForceScrollToBottom: Boolean,
    isNearBottom: Boolean
): ChatAutoScrollCommand {
    if (newLastMessageId == null) return ChatAutoScrollCommand.NONE
    if (initialScrolledChatId != chatId) return ChatAutoScrollCommand.JUMP_TO_BOTTOM
    if (pendingForceScrollToBottom) return ChatAutoScrollCommand.ANIMATE_TO_BOTTOM
    if (newLastMessageId != prevLastMessageId) {
        if (newLastMessageSenderId == currentUserId || isNearBottom) {
            return ChatAutoScrollCommand.ANIMATE_TO_BOTTOM
        }
    }
    return ChatAutoScrollCommand.NONE
}

internal fun computeChatBottomScrollIndex(
    totalItemsCount: Int,
    visibleMessagesCount: Int,
    hasLoadOlderHeader: Boolean
): Int {
    if (totalItemsCount > 0) return (totalItemsCount - 1).coerceAtLeast(0)
    if (visibleMessagesCount <= 0) return 0
    val headerCount = if (hasLoadOlderHeader) 1 else 0
    // +1 for chat_bottom_anchor sentinel at the end of LazyColumn
    return (headerCount + visibleMessagesCount).coerceAtLeast(0)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun ChatRoomScreen(
    chat: Chat,
    messagesState: UiState<List<ChatMessage>>,
    currentUser: PublicUser,
    privateUser: PrivateUser?,
    isSavingChatWallpaper: Boolean = false,
    onSelectChatWallpaperPreset: (String) -> Unit = {},
    onSelectChatGradientPreset: (String) -> Unit = {},
    onUploadChatWallpaperPhoto: (Uri) -> Unit = {},
    chatViewModel: ChatViewModel,
    assistantViewModel: AssistantViewModel,
    aiModelChoice: AiModelChoice,
    onSelectModelChoice: (AiModelChoice) -> Unit,
    privateAreaLabel: String?,
    loadFullMediaFile: suspend (String) -> File?,
    onBack: () -> Unit,
    onStartCall: (calleeUid: String, calleeName: String, calleeAvatar: String?, isVideo: Boolean) -> Unit,
    activeGroupCall: CallSession? = null,
    onStartGroupCall: (chat: Chat, isVideo: Boolean) -> Unit = { _, _ -> },
    onJoinGroupCall: (CallSession) -> Unit = {},
    onOpenContactProfile: (uid: String, name: String, username: String?, avatar: String?) -> Unit = { _, _, _, _ -> },
    activeStoryAuthorIds: Set<String> = emptySet(),
    onOpenAuthorStory: (String) -> Unit = {},
    showBackButton: Boolean = true
) {
    val context = LocalContext.current
    val rootView = LocalView.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val vybColors = LocalVybColors.current
    val reactionBarController = remember(context) { ReactionFloatingBarController(context) }
    val reactionFirestoreHelper = remember(context) { ReactionFirestoreHelper(context) }
    val peerProfiles by chatViewModel.peerProfiles.collectAsStateWithLifecycle()
    val savedContacts by chatViewModel.contactsState.collectAsStateWithLifecycle()
    val activeLiveLocations by chatViewModel.activeLiveLocations.collectAsStateWithLifecycle()
    val isStartingLiveLocation by chatViewModel.isStartingLiveLocation.collectAsStateWithLifecycle()
    val canLoadOlderMessages by chatViewModel.canLoadOlderMessages.collectAsStateWithLifecycle()
    val isLoadingOlderMessages by chatViewModel.isLoadingOlderMessages.collectAsStateWithLifecycle()
    val peerUid = ChatViewModel.resolvePeerUid(chat, currentUser.userId)
    val livePeer = peerUid?.let { peerProfiles[it] }
    val title = livePeer?.displayName?.takeIf { it.isNotBlank() }
        ?: ChatViewModel.resolveChatDisplayTitle(chat, currentUser.userId)
    val peerAvatar = livePeer?.avatarUrl?.takeIf { it.isNotBlank() }
        ?: ChatViewModel.resolvePeerAvatar(chat, currentUser.userId)

    val roomPrefsStore = remember(context) { PreferencesStore(context) }
    val hiddenMessageIds by roomPrefsStore.hiddenMessageIds.collectAsStateWithLifecycle(initialValue = emptySet())

    var messageDraft by remember { mutableStateOf("") }
    var selectedBombSec by remember { mutableStateOf<Int?>(null) }
    var showBombTimerPicker by remember { mutableStateOf(false) }
    var showCustomBombDialog by remember { mutableStateOf(false) }
    var editingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var replyToMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var confirmDeleteMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var inChatAiState by remember { mutableStateOf<InChatAiLaunchState?>(null) }
    var showStrategistSheet by remember(chat.id) { mutableStateOf(false) }
    val savedPrivateSummaries = remember(currentUser.userId) {
        mutableStateMapOf<String, StructuredChatSummary>()
    }

    var spotlightTarget by remember { mutableStateOf<Pair<ChatMessage, SpotlightMode>?>(null) }
    var spotlightAnchorBounds by remember { mutableStateOf<Rect?>(null) }
    var roomRootTopInWindow by remember { mutableFloatStateOf(0f) }

    var showBillSplitterSheet by remember { mutableStateOf(false) }
    var receiptPreviewLightboxData by remember { mutableStateOf<String?>(null) }
    var permissionDenialFeature by remember { mutableStateOf<PermissionFeature?>(null) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showMusicShareSheet by remember { mutableStateOf(false) }
    var activeYouTubeMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    var showLiveLocationMapSheet by remember { mutableStateOf(false) }
    var pendingLiveDurationMin by remember { mutableStateOf<Int?>(null) }
    var pendingStaticLocationShare by remember { mutableStateOf(false) }
    var showContactShareDialog by remember { mutableStateOf(false) }
    var showPollCreateDialog by remember { mutableStateOf(false) }
    var showChatOptionsMenu by remember { mutableStateOf(false) }
    var showChatWallpaperSheet by remember { mutableStateOf(false) }
    var showDeleteChatDialog by remember { mutableStateOf(false) }
    val chatWallpaperPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadChatWallpaperPhoto(uri)
        }
    }
    var showGroupMembersSheet by remember { mutableStateOf(false) }
    var activeLightboxMsgId by remember { mutableStateOf<String?>(null) }
    var pendingMediaUri by remember { mutableStateOf<Uri?>(null) }
    var pendingMediaCaption by remember { mutableStateOf("") }
    var pendingMediaBombSec by remember { mutableStateOf<Int?>(null) }
    var pendingMediaIsHd by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isSendingMediaDraft by remember { mutableStateOf(false) }
    var isSendingAttachmentAction by remember { mutableStateOf(false) }
    var downloadingDocIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val readReceiptsEnabled = privateUser?.readReceipts != false
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val visibleMessages = remember(messages, hiddenMessageIds) {
        if (hiddenMessageIds.isEmpty()) messages else messages.filterNot { it.id in hiddenMessageIds }
    }
    var sendScrollRequestSeq by remember(chat.id) { mutableIntStateOf(0) }
    var pendingForceScrollToBottom by remember(chat.id) { mutableStateOf(false) }
    fun requestScrollToBottomAfterSend() {
        pendingForceScrollToBottom = true
        sendScrollRequestSeq += 1
    }
    val optimisticBuzzByChat by chatViewModel.optimisticBuzzByChat.collectAsStateWithLifecycle()
    val todayKey = ChatViewModel.currentDateKey()
    val optimisticUsedToday = optimisticBuzzByChat[chat.id]?.takeIf { it.first == todayKey }?.second ?: 0
    val remainingBuzzes = ChatViewModel.remainingDailyBuzzCountForChat(
        chat = chat,
        messages = messages,
        currentUid = currentUser.userId,
        optimisticUsedToday = optimisticUsedToday
    )
    val roomShakeX = remember { Animatable(0f) }
    val roomShakeY = remember { Animatable(0f) }
    val roomShakeRot = remember { Animatable(0f) }
    val buzzFlashAlpha = remember { Animatable(0f) }
    var locallyProcessedBuzzIds by remember(chat.id) { mutableStateOf<Set<String>>(emptySet()) }

    var voiceStage by remember { mutableStateOf(VoiceDraftStage.IDLE) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var previewAudioFile by remember { mutableStateOf<File?>(null) }
    var previewDurationSec by remember { mutableIntStateOf(0) }
    val recorderSession = remember(context) { VoiceRecorderSession(context.applicationContext) }
    val playbackManager = remember { VoicePlaybackManager() }
    var activePlaybackKey by remember { mutableStateOf<String?>(null) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var playbackPositionSec by remember { mutableIntStateOf(0) }
    var downloadingAudioIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSendingAudio by chatViewModel.isSendingAudio.collectAsStateWithLifecycle()

    val canDeleteChat = currentUser.userId in chat.participantUids

    fun startRecordingSession() {
        playbackManager.stop()
        activePlaybackKey = null
        if (recorderSession.start().isSuccess) {
            recordingSeconds = 0
            voiceStage = VoiceDraftStage.RECORDING
        } else {
            Toast.makeText(context, "No se pudo iniciar la grabación de audio.", Toast.LENGTH_SHORT).show()
        }
    }

    fun finishRecordingToPreview() {
        val result = recorderSession.stopAndFinalize()
        if (result != null) {
            previewAudioFile = result.first
            previewDurationSec = result.second
            voiceStage = VoiceDraftStage.PREVIEW
        } else {
            voiceStage = VoiceDraftStage.IDLE
            Toast.makeText(context, "La grabación fue muy corta o no se guardó.", Toast.LENGTH_SHORT).show()
        }
    }

    fun toggleAudioPlayback(key: String, file: File, initialSeekFraction: Float = 0f) {
        if (activePlaybackKey == key) {
            playbackManager.stop()
            activePlaybackKey = null
            playbackProgress = 0f
            playbackPositionSec = 0
        } else {
            val clampedStart = initialSeekFraction.coerceIn(0f, 0.98f)
            playbackProgress = clampedStart
            playbackPositionSec = 0
            playbackManager.play(
                key = key,
                file = file,
                initialSeekFraction = clampedStart,
                onPreparedDurationMs = { durationMs ->
                    playbackPositionSec = ((durationMs * clampedStart) / 1000f).toInt().coerceAtLeast(0)
                },
                onCompleted = {
                    activePlaybackKey = null
                    playbackProgress = 0f
                    playbackPositionSec = 0
                },
                onError = { msg ->
                    activePlaybackKey = null
                    playbackProgress = 0f
                    playbackPositionSec = 0
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            )
            if (playbackManager.activeKey == key) {
                activePlaybackKey = key
            }
        }
    }

    fun seekAudioPlayback(key: String, file: File, fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        if (activePlaybackKey == key) {
            val targetMs = playbackManager.seekToFraction(clamped)
            playbackProgress = clamped
            playbackPositionSec = (targetMs / 1000).coerceAtLeast(0)
        } else {
            toggleAudioPlayback(key = key, file = file, initialSeekFraction = clamped)
        }
    }

    fun toggleMessageReaction(msg: ChatMessage, reactionKey: String) {
        reactionFirestoreHelper.toggleReaction(
            chat.id,
            msg.id,
            currentUser.userId,
            reactionKey,
            msg.reactions,
            object : ReactionFirestoreHelper.ReactionCallback {
                override fun onSuccess(added: Boolean) {}
                override fun onError(errorMessage: String) {
                    Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    fun shareCurrentLocation() {
        if (isSendingAttachmentAction) return
        scope.launch {
            isSendingAttachmentAction = true
            try {
                val res = LocationHelper(context).fetchPrivateLocation()
                if (res.isSuccess) {
                    val info = res.getOrThrow()
                    chatViewModel.sendLocationAttachment(
                        chat = chat,
                        sender = currentUser,
                        latitude = info.latitude,
                        longitude = info.longitude,
                        label = info.areaLabel
                    )
                    showAttachmentSheet = false
                } else {
                    Toast.makeText(
                        context,
                        res.exceptionOrNull()?.localizedMessage ?: "No se pudo obtener tu ubicación.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                isSendingAttachmentAction = false
            }
        }
    }

    DisposableEffect(chat.id) {
        onDispose {
            reactionBarController.dismiss()
            recorderSession.cancel()
            playbackManager.stop()
            runCatching { previewAudioFile?.delete() }
        }
    }

    BackHandler(enabled = spotlightTarget != null) {
        reactionBarController.dismiss()
        spotlightTarget = null
    }

    LaunchedEffect(voiceStage) {
        if (voiceStage == VoiceDraftStage.RECORDING) {
            while (voiceStage == VoiceDraftStage.RECORDING) {
                delay(1000L)
                recordingSeconds += 1
                if (recordingSeconds >= 120) {
                    finishRecordingToPreview()
                    break
                }
            }
        }
    }

    LaunchedEffect(activePlaybackKey) {
        val key = activePlaybackKey ?: return@LaunchedEffect
        while (activePlaybackKey == key) {
            if (playbackManager.isPlaying()) {
                val dur = playbackManager.durationMs().coerceAtLeast(1)
                val pos = playbackManager.currentPositionMs().coerceAtLeast(0)
                playbackProgress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
                playbackPositionSec = pos / 1000
            } else if (playbackManager.activeKey == null) {
                activePlaybackKey = null
                playbackProgress = 0f
                playbackPositionSec = 0
                break
            }
            delay(120L)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { PermissionHelper.recordGranted(context, Manifest.permission.RECORD_AUDIO) }
            startRecordingSession()
        } else {
            scope.launch {
                if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, Manifest.permission.RECORD_AUDIO)) {
                    permissionDenialFeature = PermissionFeature.MICROPHONE
                } else {
                    Toast.makeText(
                        context,
                        "Necesitamos permiso de micrófono para grabar notas de voz.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingMediaUri = uri
            pendingMediaCaption = ""
            pendingMediaBombSec = selectedBombSec
            pendingMediaIsHd = false
            selectedBombSec = null
            showBombTimerPicker = false
            showAttachmentSheet = false
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { captured ->
        val camUri = pendingCameraUri
        pendingCameraUri = null
        if (captured && camUri != null) {
            pendingMediaUri = camUri
            pendingMediaCaption = ""
            pendingMediaBombSec = selectedBombSec
            pendingMediaIsHd = false
            selectedBombSec = null
            showBombTimerPicker = false
            showAttachmentSheet = false
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch { PermissionHelper.recordGranted(context, Manifest.permission.CAMERA) }
            val outUri = MediaUtils.createTempCameraUri(context)
            pendingCameraUri = outUri
            cameraLauncher.launch(outUri)
        } else {
            scope.launch {
                if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, Manifest.permission.CAMERA)) {
                    permissionDenialFeature = PermissionFeature.CAMERA
                } else {
                    Toast.makeText(
                        context,
                        "Necesitamos permiso de cámara para tomar fotos.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            isSendingAttachmentAction = true
            chatViewModel.sendDocumentAttachment(
                context = context,
                chat = chat,
                sender = currentUser,
                uri = uri,
                onResult = { success ->
                    isSendingAttachmentAction = false
                    if (success) {
                        showAttachmentSheet = false
                    }
                }
            )
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            PermissionHelper.hasAnyLocationPermission(context)
        val liveMin = pendingLiveDurationMin
        val doStatic = pendingStaticLocationShare
        pendingLiveDurationMin = null
        pendingStaticLocationShare = false
        if (granted) {
            scope.launch {
                PermissionHelper.recordGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
                PermissionHelper.recordGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            if (liveMin != null) {
                chatViewModel.startLiveLocationSharing(
                    context = context,
                    chat = chat,
                    sender = currentUser,
                    durationMin = liveMin
                )
            } else if (doStatic) {
                shareCurrentLocation()
            }
        } else {
            scope.launch {
                if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, Manifest.permission.ACCESS_FINE_LOCATION)) {
                    permissionDenialFeature = PermissionFeature.LOCATION
                } else {
                    Toast.makeText(
                        context,
                        "Necesitamos permiso de ubicación para compartir tu punto en el mapa.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    fun requestLocationPermissionAndExecute(liveDurationMin: Int?) {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            if (liveDurationMin != null) {
                chatViewModel.startLiveLocationSharing(
                    context = context,
                    chat = chat,
                    sender = currentUser,
                    durationMin = liveDurationMin
                )
            } else {
                shareCurrentLocation()
            }
        } else {
            pendingLiveDurationMin = liveDurationMin
            pendingStaticLocationShare = liveDurationMin == null
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // --- Tinta Invisible & Mensaje con Llave state & foreground verification ---
    val haptics = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val sendTooltipDismissed by roomPrefsStore.sendLongPressTooltipDismissed
        .collectAsStateWithLifecycle(initialValue = true)
    var showSendQuickMenu by remember(chat.id) { mutableStateOf(false) }
    var showLockedConfigSheetForSend by remember(chat.id) { mutableStateOf(false) }
    var armedComposeUnlockConfig by remember(chat.id) { mutableStateOf<MessageUnlockConfig?>(null) }
    val senderQuickPreviewIds = remember(chat.id) { mutableStateMapOf<String, Boolean>() }
    val unlockingMessageIds = remember(chat.id) { mutableStateMapOf<String, Boolean>() }
    val unlockCheckLocation by chatViewModel.unlockCheckLocation.collectAsStateWithLifecycle()
    val isCheckingUnlockLocation by chatViewModel.isCheckingUnlockLocation.collectAsStateWithLifecycle()
    var unlockClockNowMs by remember(chat.id) { mutableLongStateOf(System.currentTimeMillis()) }
    var pendingUnlockTapMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }

    fun dismissSoftKeyboardImmediate() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(rootView.windowToken, 0)
    }

    fun dismissSendTooltipPermanently() {
        if (!sendTooltipDismissed) {
            scope.launch { roomPrefsStore.dismissSendLongPressTooltip() }
        }
    }

    val hasActiveTimeLock = remember(messages) {
        messages.any { it.unlockConfig?.isActiveLocked() == true && it.unlockConfig.requiresTime() }
    }
    val hasActiveLocationLockForReceiver = remember(messages, currentUser.userId) {
        messages.any {
            it.senderId != currentUser.userId &&
                it.unlockConfig?.isActiveLocked() == true &&
                it.unlockConfig.requiresLocation()
        }
    }

    LaunchedEffect(chat.id, hasActiveTimeLock) {
        if (!hasActiveTimeLock) return@LaunchedEffect
        while (hasActiveTimeLock) {
            unlockClockNowMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    // Silently verify foreground GPS on chat open if permission is already granted
    LaunchedEffect(chat.id, hasActiveLocationLockForReceiver) {
        if (!hasActiveLocationLockForReceiver) return@LaunchedEffect
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            chatViewModel.refreshForegroundLocationForUnlock(context, silent = true)
        }
    }

    fun executeUnlockAttempt(targetMsg: ChatMessage, coords: Pair<Double, Double>?) {
        val cfg = targetMsg.unlockConfig ?: return
        if (!cfg.isActiveLocked()) return
        val nowMs = System.currentTimeMillis()
        unlockClockNowMs = nowMs
        val eval = MessageUnlockEvaluator.evaluate(
            config = cfg,
            nowMs = nowMs,
            currentLat = coords?.first,
            currentLng = coords?.second
        )
        if (eval.canUnlockNow) {
            if (unlockingMessageIds[targetMsg.id] == true) return
            unlockingMessageIds[targetMsg.id] = true
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                delay(LockUnlockAnimatorView.UNLOCK_POP_DURATION_MS)
                chatViewModel.unlockLockedMessage(chat.id, targetMsg) { success ->
                    if (!success) {
                        unlockingMessageIds.remove(targetMsg.id)
                    } else {
                        scope.launch {
                            delay(250L)
                            unlockingMessageIds.remove(targetMsg.id)
                        }
                    }
                }
            }
        } else {
            Toast.makeText(
                context,
                MessageUnlockEvaluator.formatBlockedFeedback(cfg, eval),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val unlockLocationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            PermissionHelper.hasAnyLocationPermission(context)
        val pendingMsg = pendingUnlockTapMessage
        pendingUnlockTapMessage = null
        if (granted) {
            scope.launch {
                PermissionHelper.recordGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
                PermissionHelper.recordGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            chatViewModel.refreshForegroundLocationForUnlock(context, silent = false) { coords ->
                if (pendingMsg != null) {
                    executeUnlockAttempt(pendingMsg, coords)
                }
            }
        } else {
            Toast.makeText(
                context,
                "Activa el permiso de ubicación para comprobar si estás en el lugar.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleTapLockedCapsule(targetMsg: ChatMessage) {
        val cfg = targetMsg.unlockConfig ?: return
        if (!cfg.isActiveLocked()) return
        if (targetMsg.senderId == currentUser.userId) {
            val current = senderQuickPreviewIds[targetMsg.id] == true
            senderQuickPreviewIds[targetMsg.id] = !current
            return
        }
        val nowMs = System.currentTimeMillis()
        unlockClockNowMs = nowMs
        if (cfg.requiresLocation()) {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            if (!hasPerm) {
                pendingUnlockTapMessage = targetMsg
                unlockLocationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
                return
            }
            val currentEval = MessageUnlockEvaluator.evaluate(
                config = cfg,
                nowMs = nowMs,
                currentLat = unlockCheckLocation?.first,
                currentLng = unlockCheckLocation?.second
            )
            if (currentEval.canUnlockNow) {
                executeUnlockAttempt(targetMsg, unlockCheckLocation)
            } else {
                chatViewModel.refreshForegroundLocationForUnlock(context, silent = false) { freshCoords ->
                    executeUnlockAttempt(targetMsg, freshCoords ?: unlockCheckLocation)
                }
            }
        } else {
            executeUnlockAttempt(targetMsg, unlockCheckLocation)
        }
    }

    fun sendDraftWithOptionalUnlock(unlockConfig: MessageUnlockConfig?) {
        showAttachmentSheet = false
        showBombTimerPicker = false
        showSendQuickMenu = false
        val rawInput = messageDraft
        val editTarget = editingMessage
        if (editTarget != null && unlockConfig == null) {
            if (rawInput.isNotBlank()) {
                chatViewModel.editMessage(chat.id, editTarget, rawInput) {
                    editingMessage = null
                    messageDraft = ""
                }
            }
            return
        }
        if (rawInput.isBlank()) return
        val effectiveUnlockConfig = unlockConfig ?: armedComposeUnlockConfig
        if (effectiveUnlockConfig != null) {
            dismissSendTooltipPermanently()
        }
        val replyPrefix = replyToMessage?.let { target ->
            val cleanBase = parseQuotedReplyText(target.text)?.bodyText ?: target.text
            val snippet = MessageUnlockEvaluator.maskedReplySnippet(target, cleanBase)
            "↩ ${target.senderName.ifBlank { "Contacto" }}: \"$snippet\"\n"
        }.orEmpty()
        val txt = replyPrefix + rawInput
        replyToMessage = null
        val bomb = if (effectiveUnlockConfig != null) null else selectedBombSec
        selectedBombSec = null
        armedComposeUnlockConfig = null
        messageDraft = ""
        requestScrollToBottomAfterSend()
        chatViewModel.sendMessageOrCommand(
            chat = chat,
            sender = currentUser,
            senderPhone = privateUser?.phone,
            rawText = txt,
            bombDurationSec = bomb,
            senderBank = "",
            unlockConfig = effectiveUnlockConfig,
            onMentionAssistant = { prompt ->
                assistantViewModel.clearTools()
                inChatAiState = InChatAiLaunchState(
                    mode = InChatAiMode.QUICK_CHAT,
                    prompt = prompt
                )
            }
        )
    }

    val listState = rememberLazyListState()

    suspend fun playBuzzShake() = coroutineScope {
        launch {
            buzzFlashAlpha.snapTo(0.82f)
            buzzFlashAlpha.animateTo(0f, tween(220, easing = FastOutSlowInEasing))
        }
        val impulses = listOf(
            Triple(16f, -4f, 0.95f),
            Triple(-16f, 4f, -0.95f),
            Triple(11f, -3f, 0.65f),
            Triple(-8f, 2f, -0.45f),
            Triple(0f, 0f, 0f)
        )
        impulses.forEach { (tx, ty, rot) ->
            launch { roomShakeX.animateTo(tx, tween(32, easing = FastOutSlowInEasing)) }
            launch { roomShakeRot.animateTo(rot, tween(32, easing = FastOutSlowInEasing)) }
            roomShakeY.animateTo(ty, tween(32, easing = FastOutSlowInEasing))
        }
    }

    fun requestSendBuzz() {
        showAttachmentSheet = false
        showBombTimerPicker = false
        if (remainingBuzzes <= 0) {
            Toast.makeText(
                context,
                "Ya usaste tus 3 bips de hoy en este chat.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        requestScrollToBottomAfterSend()
        chatViewModel.sendBuzz(
            chat = chat,
            sender = currentUser,
            currentPrivateUser = privateUser,
            onSent = {
                triggerMessengerBuzzVibration(context)
                scope.launch { playBuzzShake() }
            }
        )
    }

    fun isListNearBottom(): Boolean {
        val layoutInfo = listState.layoutInfo
        val total = layoutInfo.totalItemsCount
        if (total <= 1) return true
        val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: return true
        return lastVisibleIndex >= total - 3
    }

    suspend fun scrollChatToBottom(animate: Boolean) {
        withFrameNanos { }
        val targetIndex = computeChatBottomScrollIndex(
            totalItemsCount = listState.layoutInfo.totalItemsCount,
            visibleMessagesCount = visibleMessages.size,
            hasLoadOlderHeader = canLoadOlderMessages && visibleMessages.isNotEmpty()
        )
        if (animate) {
            listState.animateScrollToItem(targetIndex)
        } else {
            listState.scrollToItem(targetIndex)
        }
    }

    var initialScrolledChatId by remember { mutableStateOf<String?>(null) }
    var prevLastMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    val lastVisibleMessage = visibleMessages.lastOrNull()
    val lastVisibleMessageId = lastVisibleMessage?.id

    // Immediate scroll kick as soon as the user taps Send (even while scrolled far up or at 50-msg page cap)
    LaunchedEffect(chat.id, sendScrollRequestSeq) {
        if (sendScrollRequestSeq > 0 && visibleMessages.isNotEmpty()) {
            scrollChatToBottom(animate = true)
        }
    }

    // Reliable bottom auto-scroll on initial open, local optimistic send, and Firebase snapshot updates
    LaunchedEffect(chat.id, lastVisibleMessageId, visibleMessages.size, canLoadOlderMessages) {
        if (visibleMessages.isEmpty()) return@LaunchedEffect
        val cmd = resolveChatAutoScrollCommand(
            chatId = chat.id,
            initialScrolledChatId = initialScrolledChatId,
            prevLastMessageId = prevLastMessageId,
            newLastMessageId = lastVisibleMessageId,
            newLastMessageSenderId = lastVisibleMessage?.senderId,
            currentUserId = currentUser.userId,
            pendingForceScrollToBottom = pendingForceScrollToBottom,
            isNearBottom = isListNearBottom()
        )
        val prevId = prevLastMessageId
        when (cmd) {
            ChatAutoScrollCommand.JUMP_TO_BOTTOM -> {
                initialScrolledChatId = chat.id
                prevLastMessageId = lastVisibleMessageId
                pendingForceScrollToBottom = false
                scrollChatToBottom(animate = false)
            }
            ChatAutoScrollCommand.ANIMATE_TO_BOTTOM -> {
                val arrivedNewLastMsg = lastVisibleMessageId != prevId
                prevLastMessageId = lastVisibleMessageId
                if (arrivedNewLastMsg) {
                    pendingForceScrollToBottom = false
                }
                scrollChatToBottom(animate = true)
            }
            ChatAutoScrollCommand.NONE -> {
                prevLastMessageId = lastVisibleMessageId
            }
        }
    }

    // Keep the newest message fully visible above the composer when the soft keyboard (IME) opens/expands
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var prevImeBottomPx by remember(chat.id) { mutableIntStateOf(0) }
    LaunchedEffect(chat.id, imeBottomPx) {
        val imeExpanded = imeBottomPx > prevImeBottomPx
        prevImeBottomPx = imeBottomPx
        if (imeExpanded && visibleMessages.isNotEmpty() && (isListNearBottom() || pendingForceScrollToBottom)) {
            scrollChatToBottom(animate = false)
        }
    }

    // Persist buzzProcessedBy in Firestore so old Bips NEVER re-trigger vibration on chat reopen
    LaunchedEffect(messagesState, messages, chat.id, currentUser.userId) {
        if (messagesState !is UiState.Success) return@LaunchedEffect
        val unprocessedBuzzes = messages.filter { msg ->
            msg.messageType == "buzz" &&
                msg.deletedForEveryone != true &&
                msg.senderId != currentUser.userId &&
                currentUser.userId !in msg.buzzProcessedBy &&
                msg.id !in locallyProcessedBuzzIds
        }
        if (unprocessedBuzzes.isEmpty()) return@LaunchedEffect

        val idsToMark = unprocessedBuzzes.map { it.id }
        locallyProcessedBuzzIds = locallyProcessedBuzzIds + idsToMark
        chatViewModel.markBuzzMessagesProcessed(chat.id, idsToMark)

        val newestFreshBuzz = unprocessedBuzzes.lastOrNull { msg ->
            ChatViewModel.shouldTriggerBuzzAlert(msg, currentUser.userId)
        }
        if (newestFreshBuzz != null) {
            triggerMessengerBuzzVibration(context)
            playBuzzShake()
        }
    }

    LaunchedEffect(
        chat.id,
        messages,
        chat.unreadCounts[currentUser.userId],
        readReceiptsEnabled
    ) {
        val unread = chat.unreadCounts[currentUser.userId] ?: 0L
        val lastFromPeer = messages.lastOrNull()?.let { it.senderId != currentUser.userId } == true
        val needsReceipt = readReceiptsEnabled && !chat.lastReadAt.containsKey(currentUser.userId)
        if (unread > 0L || lastFromPeer || needsReceipt) {
            chatViewModel.markChatRead(chat, sendReadReceipt = readReceiptsEnabled)
        }
        chatViewModel.acknowledgeMessagesInOpenChat(
            chat = chat,
            messages = messages,
            readReceiptsEnabled = readReceiptsEnabled
        )
    }

    // Recipient automatically confirms reading armed bomb messages once rendered in the open chat
    LaunchedEffect(messages, chat.id, currentUser.userId) {
        messages.forEach { msg ->
            if (msg.bombDurationSec != null &&
                msg.bombTriggeredAt == null &&
                msg.deletedForEveryone != true &&
                msg.senderId != currentUser.userId
            ) {
                chatViewModel.triggerBombMessage(chat.id, msg.id)
            }
        }
    }

    LaunchedEffect(voiceStage) {
        if (voiceStage != VoiceDraftStage.IDLE) {
            showAttachmentSheet = false
            showBombTimerPicker = false
            pendingMediaUri = null
        }
    }

    val isSpotlightActive = spotlightTarget != null
    val spotlightProgress by animateFloatAsState(
        targetValue = if (isSpotlightActive) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "spotlight_progress"
    )
    val contentBlurRadius = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && spotlightProgress > 0.02f) {
        (18f * spotlightProgress).dp
    } else {
        0.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                roomRootTopInWindow = coords.positionInWindow().y
            }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (contentBlurRadius > 0.dp) Modifier.blur(contentBlurRadius) else Modifier)
            .graphicsLayer {
                translationX = roomShakeX.value
                translationY = roomShakeY.value
                rotationZ = roomShakeRot.value
            }
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top bar dynamically harmonized with Light/AMOLED mode & active global theme
        val chatRoomHeaderBrush = if (vybColors.hasCustomBackground) {
            vybColors.customHeaderScrimBrush
        } else {
            vybColors.headerSurfaceBrush
        }
        val chatRoomHeaderInk = MaterialTheme.colorScheme.onSurface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(chatRoomHeaderBrush)
                .testTag("chat_room_header_container")
        ) {
            CompositionLocalProvider(LocalContentColor provides chatRoomHeaderInk) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver a chats",
                            tint = chatRoomHeaderInk,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.width(8.dp))
                }

                val peerHasActiveStory = chat.chatType == "direct" &&
                    peerUid != null &&
                    peerUid in activeStoryAuthorIds

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            when {
                                peerHasActiveStory -> onOpenAuthorStory(peerUid!!)
                                chat.chatType == "group" -> showGroupMembersSheet = true
                                peerUid != null -> onOpenContactProfile(peerUid, title, livePeer?.username, peerAvatar)
                            }
                        }
                        .testTag(
                            if (peerHasActiveStory) "chat_room_header_story_avatar" else "chat_room_header_avatar"
                        )
                ) {
                    VybAvatar(
                        avatarUrl = peerAvatar,
                        displayName = title,
                        size = 38.dp,
                        showStoryRing = peerHasActiveStory
                    )
                }

                val presenceSubtitle = remember(
                    chat.chatType,
                    chat.participantUids.size,
                    livePeer?.isOnline,
                    livePeer?.lastSeenAt,
                    livePeer?.presenceVisible,
                    livePeer?.onlineStatusVisibility,
                    livePeer?.lastSeenVisibility,
                    savedContacts
                ) {
                    if (chat.chatType == "group") {
                        "${chat.participantUids.size} participantes · Toca para ver"
                    } else {
                        val isPeerSavedContact = peerUid != null && savedContacts.any { it.contactUid == peerUid }
                        formatPeerPresenceLabel(livePeer, isSavedContact = isPeerSavedContact)
                    }
                }
                val isDirectPeerOnline = chat.chatType == "direct" &&
                    isPeerOnlineVisible(
                        peer = livePeer,
                        isSavedContact = peerUid != null && savedContacts.any { it.contactUid == peerUid }
                    )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (chat.chatType == "group") {
                                showGroupMembersSheet = true
                            } else if (peerUid != null) {
                                onOpenContactProfile(peerUid, title, livePeer?.username, peerAvatar)
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("chat_room_header_profile"),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = chatRoomHeaderInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("chat_room_header_title")
                    )
                    if (!presenceSubtitle.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isDirectPeerOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(vybColors.sageGreen)
                                )
                            }
                            Text(
                                text = presenceSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = if (isDirectPeerOnline) vybColors.sageGreen else vybColors.secondaryText,
                                fontWeight = if (isDirectPeerOnline) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 2200,
                                        initialDelayMillis = 1200
                                    )
                                    .testTag("chat_room_presence_label")
                            )
                        }
                    }
                }

                if (chat.chatType == "direct" && peerUid != null) {
                    IconButton(
                        onClick = { onStartCall(peerUid, title, peerAvatar, false) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Llamada de voz",
                            tint = chatRoomHeaderInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = { onStartCall(peerUid, title, peerAvatar, true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Videollamada",
                            tint = chatRoomHeaderInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                } else if (chat.chatType == "group") {
                    IconButton(
                        onClick = { onStartGroupCall(chat, false) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("group_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Llamada grupal de voz",
                            tint = chatRoomHeaderInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = { onStartGroupCall(chat, true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("group_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Videollamada grupal",
                            tint = chatRoomHeaderInk,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { showChatOptionsMenu = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_options_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Herramientas y opciones del chat",
                        tint = chatRoomHeaderInk,
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (showChatOptionsMenu) {
                    val isBuzzLocked = remainingBuzzes <= 0
                    VybLiquidGlassMenu(
                        onDismissRequest = { showChatOptionsMenu = false },
                        contentTestTag = "chat_options_dropdown"
                    ) { dismissAnimated ->
                        com.example.ui.components.VybSheetCategoryLabel(title = "Acción rápida")

                        com.example.ui.components.VybSheetActionRow(
                            icon = if (!isBuzzLocked) Icons.Filled.Bolt else Icons.Filled.Lock,
                            label = "Bip",
                            iconTint = if (!isBuzzLocked) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                            enabled = !isBuzzLocked,
                            modifier = Modifier.testTag("chat_menu_buzz"),
                            onClick = {
                                dismissAnimated { requestSendBuzz() }
                            }
                        )

                        com.example.ui.components.VybSheetSectionDivider()
                        com.example.ui.components.VybSheetCategoryLabel(title = "Pagos e inteligencia")

                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.AutoMirrored.Filled.CallSplit,
                            label = "Dividir cuenta",
                            iconTint = vybColors.sageGreen,
                            modifier = Modifier.testTag("chat_menu_bill_split"),
                            onClick = {
                                dismissAnimated { showBillSplitterSheet = true }
                            }
                        )
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.DocumentScanner,
                            label = "Escanear factura",
                            iconTint = Color(0xFFF59E0B),
                            modifier = Modifier.testTag("chat_menu_receipt"),
                            onClick = {
                                dismissAnimated {
                                    assistantViewModel.clearTools()
                                    inChatAiState = InChatAiLaunchState(mode = InChatAiMode.RECEIPT)
                                }
                            }
                        )
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.Tune,
                            label = "Tono IA",
                            iconTint = vybColors.linkAccent,
                            modifier = Modifier.testTag("chat_menu_tone"),
                            onClick = {
                                dismissAnimated {
                                    assistantViewModel.clearTools()
                                    inChatAiState = InChatAiLaunchState(
                                        mode = InChatAiMode.TONE,
                                        draft = messageDraft
                                    )
                                }
                            }
                        )
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.AutoAwesome,
                            label = "Resumen IA",
                            iconTint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("chat_menu_summary"),
                            onClick = {
                                dismissAnimated {
                                    assistantViewModel.clearTools()
                                    inChatAiState = InChatAiLaunchState(mode = InChatAiMode.SUMMARY)
                                }
                            }
                        )

                        com.example.ui.components.VybSheetSectionDivider()
                        com.example.ui.components.VybSheetCategoryLabel(title = "Personalización")

                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Outlined.Wallpaper,
                            label = "Color y fondo del chat",
                            iconTint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("chat_menu_wallpaper"),
                            onClick = {
                                dismissAnimated { showChatWallpaperSheet = true }
                            }
                        )

                        if (canDeleteChat) {
                            com.example.ui.components.VybSheetSectionDivider()
                            com.example.ui.components.VybSheetCategoryLabel(
                                title = "Gestión de la conversación",
                                isDanger = false
                            )
                            com.example.ui.components.VybSheetActionRow(
                                icon = Icons.Filled.DeleteOutline,
                                label = "Eliminar conversación",
                                isDestructive = true,
                                modifier = Modifier.testTag("chat_delete_menu_item"),
                                onClick = {
                                    dismissAnimated { showDeleteChatDialog = true }
                                }
                            )
                        }
                    }
                }
            }
            }
        }
        HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)

        // Active joinable group call banner
        AnimatedVisibility(
            visible = chat.chatType == "group" && activeGroupCall != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            val activeSession = activeGroupCall
            if (activeSession != null) {
                val activeCount = activeSession.activeParticipantUids.size.coerceAtLeast(1)
                Surface(
                    color = vybColors.sageGreen.copy(alpha = if (vybColors.isDark) 0.22f else 0.14f),
                    border = BorderStroke(0.75.dp, vybColors.sageGreen.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("group_active_call_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(vybColors.sageGreen)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeSession.callType == "video") "Videollamada grupal en curso" else "Llamada grupal en curso",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = vybColors.sageGreen
                            )
                            Text(
                                text = "$activeCount ${if (activeCount == 1) "persona" else "personas"} en sala · Iniciada por ${activeSession.callerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onJoinGroupCall(activeSession) },
                            colors = ButtonDefaults.buttonColors(containerColor = vybColors.sageGreen),
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("group_join_call_button")
                        ) {
                            Text("Unirse", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = activeLiveLocations.isNotEmpty(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            LiveLocationActiveBanner(
                activeShares = activeLiveLocations,
                currentUid = currentUser.userId,
                isGroup = chat.chatType == "group",
                onOpenMap = { showLiveLocationMapSheet = true }
            )
        }

        // Messages list over customizable VYB global chat wallpaper (default VYB signature pattern)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(vybColors.chatCanvas)
        ) {
            ChatWallpaperBackground(
                presetKey = privateUser?.chatWallpaperPreset,
                wallpaperUrl = privateUser?.chatWallpaperUrl,
                isDark = vybColors.isDark,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
            val groupingMetas = remember(visibleMessages, todayKey) {
                List(visibleMessages.size) { i -> ChatViewModel.computeMessageGroupingMeta(visibleMessages, i) }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 780.dp)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.Top
            ) {
            if (messagesState is UiState.Loading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (messagesState is UiState.Error) {
                item {
                    EmptyStateView(
                        title = "No se pudieron cargar los mensajes",
                        subtitle = messagesState.message,
                        illustration = EmptyIllustrationKind.CHATS
                    )
                }
            } else if (visibleMessages.isEmpty()) {
                item(key = "chat_empty_state", contentType = "empty_state") {
                    EmptyStateView(
                        title = "Conversación lista",
                        subtitle = "Envía tu primer mensaje o comparte una foto en esta conversación.",
                        illustration = EmptyIllustrationKind.CHATS
                    )
                }
            }

            if (canLoadOlderMessages && visibleMessages.isNotEmpty()) {
                item(key = "load_older_messages_btn", contentType = "pagination_control") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = { chatViewModel.loadOlderMessages() },
                            enabled = !isLoadingOlderMessages,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("load_older_messages_button")
                        ) {
                            if (isLoadingOlderMessages) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Cargando mensajes...")
                            } else {
                                Text("Cargar mensajes anteriores")
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = visibleMessages,
                key = { _, msg -> msg.id },
                contentType = { _, msg -> msg.messageType }
            ) { index, msg ->
                val isMine = msg.senderId == currentUser.userId
                val groupMeta = groupingMetas[index]

                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (groupMeta.showDateDivider) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = if (index == 0) 2.dp else 12.dp,
                                    bottom = 8.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = vybColors.subtleSurface.copy(alpha = 0.88f),
                                border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                                modifier = Modifier.testTag("chat_date_divider_${groupMeta.dayKey}")
                            ) {
                                Text(
                                    text = groupMeta.dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = vybColors.secondaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    } else if (groupMeta.topSpacingDp > 0) {
                        Spacer(Modifier.height(groupMeta.topSpacingDp.dp))
                    }

                    val callLogEvent = remember(msg.id, msg.text, msg.messageType) {
                        if (msg.messageType == "text") CallLogMessageCodec.parse(msg.text) else null
                    }
                    if (callLogEvent != null && msg.deletedForEveryone != true) {
                        CallLogEventCard(
                            event = callLogEvent,
                            viewerUid = currentUser.userId,
                            timeLabel = formatMessageTime(msg.createdAt),
                            messageId = msg.id,
                            onReturnCall = { callbackIsVideo ->
                                if (chat.chatType == "group") {
                                    onStartGroupCall(chat, callbackIsVideo)
                                } else if (peerUid != null) {
                                    onStartCall(peerUid, title, peerAvatar, callbackIsVideo)
                                }
                            }
                        )
                    } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        if (msg.deletedForEveryone == true) {
                            DeletedMessageTombBubble(
                                isMine = isMine,
                                createdAt = msg.createdAt,
                                modifier = Modifier.testTag("msg_deleted_${msg.id}")
                            )
                        } else {
                            var bubbleBoundsInWindow by remember(msg.id) { mutableStateOf<Rect?>(null) }
                            val isHiddenUnderSpotlight = spotlightTarget?.first?.id == msg.id
                            val openReactionSpotlight: () -> Unit = {
                                bubbleBoundsInWindow?.let { rect ->
                                    dismissSoftKeyboardImmediate()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    spotlightAnchorBounds = rect
                                    spotlightTarget = msg to SpotlightMode.REACTION
                                }
                            }
                            val openMenuSpotlight: () -> Unit = {
                                bubbleBoundsInWindow?.let { rect ->
                                    dismissSoftKeyboardImmediate()
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    reactionBarController.dismiss()
                                    spotlightAnchorBounds = rect
                                    spotlightTarget = msg to SpotlightMode.MENU
                                }
                            }
                            val hasActiveReactions = remember(msg.reactions, currentUser.userId) {
                                ReactionCatalog.getOrderedActiveEntries(
                                    msg.reactions,
                                    currentUser.userId
                                ).isNotEmpty()
                            }

                            val swipeOffsetX = remember(msg.id) { Animatable(0f) }
                            var swipeTriggered by remember(msg.id) { mutableStateOf(false) }
                            val maxSwipePx = with(density) { 68.dp.toPx() }
                            val triggerSwipePx = with(density) { 46.dp.toPx() }

                            Column(
                                horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
                                modifier = Modifier
                                    .alpha(if (isHiddenUnderSpotlight) 0f else 1f)
                                    .pointerInput(msg.id) {
                                        detectHorizontalDragGestures(
                                            onDragEnd = {
                                                swipeTriggered = false
                                                scope.launch {
                                                    swipeOffsetX.animateTo(
                                                        0f,
                                                        spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    )
                                                }
                                            },
                                            onDragCancel = {
                                                swipeTriggered = false
                                                scope.launch { swipeOffsetX.animateTo(0f) }
                                            },
                                            onHorizontalDrag = { _, dragAmount ->
                                                val next = (swipeOffsetX.value + dragAmount).coerceIn(0f, maxSwipePx)
                                                scope.launch { swipeOffsetX.snapTo(next) }
                                                if (next >= triggerSwipePx && !swipeTriggered) {
                                                    swipeTriggered = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    editingMessage = null
                                                    replyToMessage = msg
                                                }
                                            }
                                        )
                                    }
                                    .graphicsLayer {
                                        translationX = swipeOffsetX.value
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.onGloballyPositioned { coords ->
                                        val pos = coords.positionInWindow()
                                        bubbleBoundsInWindow = Rect(
                                            pos.x.roundToInt(),
                                            pos.y.roundToInt(),
                                            (pos.x + coords.size.width).roundToInt(),
                                            (pos.y + coords.size.height).roundToInt()
                                        )
                                    }
                                ) {
                                    VybBombMessageContainer(
                                        chatId = chat.id,
                                        message = msg,
                                        isMine = isMine,
                                        onVaporizeStarted = {
                                            if (activeLightboxMsgId == msg.id) {
                                                activeLightboxMsgId = null
                                            }
                                            chatViewModel.explodeBombMessage(
                                                chatId = chat.id,
                                                message = msg,
                                                delayMs = 0L,
                                                cacheDir = context.cacheDir
                                            )
                                        },
                                        onTriggeredExpired = {
                                            if (activeLightboxMsgId == msg.id) {
                                                activeLightboxMsgId = null
                                            }
                                            chatViewModel.explodeBombMessage(
                                                chatId = chat.id,
                                                message = msg,
                                                delayMs = 0L,
                                                cacheDir = context.cacheDir
                                            )
                                        },
                                        onDoubleTap = openReactionSpotlight,
                                        onLongPress = openMenuSpotlight
                                    ) { bombStage, remainingBombSecFloat, _ ->
                                        ChatMessageBubbleBody(
                                            msg = msg,
                                            chat = chat,
                                            isMine = isMine,
                                            currentUser = currentUser,
                                            groupMeta = groupMeta,
                                            bombStage = bombStage,
                                            remainingBombSecFloat = remainingBombSecFloat,
                                            readReceiptsEnabled = readReceiptsEnabled,
                                            activePlaybackKey = activePlaybackKey,
                                            playbackPositionSec = playbackPositionSec,
                                            playbackProgress = playbackProgress,
                                            downloadingAudioIds = downloadingAudioIds,
                                            downloadingDocIds = downloadingDocIds,
                                            isSpotlightPreview = false,
                                            activeYouTubeMessageId = activeYouTubeMessageId,
                                            onToggleYouTubePlay = { targetId ->
                                                if (targetId != null && activePlaybackKey != null) {
                                                    playbackManager.stop()
                                                    activePlaybackKey = null
                                                    playbackProgress = 0f
                                                    playbackPositionSec = 0
                                                }
                                                activeYouTubeMessageId = targetId
                                            },
                                            loadFullMediaFile = loadFullMediaFile,
                                            onToggleAudioPlay = { audioMsg ->
                                                activeYouTubeMessageId = null
                                                val mediaId = audioMsg.mediaId
                                                if (mediaId.isNullOrBlank()) {
                                                    Toast.makeText(context, "Audio no disponible.", Toast.LENGTH_SHORT).show()
                                                } else if (activePlaybackKey == audioMsg.id) {
                                                    playbackManager.stop()
                                                    activePlaybackKey = null
                                                    playbackProgress = 0f
                                                    playbackPositionSec = 0
                                                } else {
                                                    val cachedFile = File(context.cacheDir, "vyb_media_${mediaId}.m4a")
                                                    if (cachedFile.exists() && cachedFile.length() > 0L) {
                                                        toggleAudioPlayback(audioMsg.id, cachedFile)
                                                    } else {
                                                        scope.launch {
                                                            downloadingAudioIds = downloadingAudioIds + mediaId
                                                            val downloaded = loadFullMediaFile(mediaId)
                                                            downloadingAudioIds = downloadingAudioIds - mediaId
                                                            if (downloaded != null) {
                                                                toggleAudioPlayback(audioMsg.id, downloaded)
                                                            } else {
                                                                Toast.makeText(context, "No se pudo descargar la nota de voz.", Toast.LENGTH_SHORT).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onSeekAudio = { audioMsg, fraction ->
                                                val mediaId = audioMsg.mediaId
                                                if (activePlaybackKey == audioMsg.id) {
                                                    val targetMs = playbackManager.seekToFraction(fraction)
                                                    playbackProgress = fraction.coerceIn(0f, 1f)
                                                    playbackPositionSec = (targetMs / 1000).coerceAtLeast(0)
                                                } else if (!mediaId.isNullOrBlank()) {
                                                    val cachedFile = File(context.cacheDir, "vyb_media_${mediaId}.m4a")
                                                    if (cachedFile.exists() && cachedFile.length() > 0L) {
                                                        seekAudioPlayback(audioMsg.id, cachedFile, fraction)
                                                    } else {
                                                        scope.launch {
                                                            downloadingAudioIds = downloadingAudioIds + mediaId
                                                            val downloaded = loadFullMediaFile(mediaId)
                                                            downloadingAudioIds = downloadingAudioIds - mediaId
                                                            if (downloaded != null) {
                                                                seekAudioPlayback(audioMsg.id, downloaded, fraction)
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            onOpenMediaLightbox = { activeLightboxMsgId = it.id },
                                            onDoubleTapBubble = openReactionSpotlight,
                                            onLongPressBubble = openMenuSpotlight,
                                            onToggleBillSplitSettled = { chatViewModel.toggleBillSplitSettled(chat.id, it) },
                                            onOpenReceiptPreview = { preview -> receiptPreviewLightboxData = preview },
                                            onOpenDocument = { docMsg ->
                                                chatViewModel.openDocumentAttachment(
                                                    context = context,
                                                    message = docMsg,
                                                    loadFullMediaFile = loadFullMediaFile,
                                                    onStatus = { loading ->
                                                        downloadingDocIds = if (loading) {
                                                            downloadingDocIds + (docMsg.mediaId ?: docMsg.id)
                                                        } else {
                                                            downloadingDocIds - (docMsg.mediaId ?: docMsg.id)
                                                        }
                                                    }
                                                )
                                            },
                                            onOpenLocation = { lat, lng, label ->
                                                val encoded = Uri.encode(label)
                                                val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
                                                val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
                                                try {
                                                    context.startActivity(mapIntent)
                                                } catch (_: Exception) {
                                                    Toast.makeText(context, "No hay aplicación de mapas instalada.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            onOpenSharedContactChat = { uid, name, avatar ->
                                                chatViewModel.startDirectChat(
                                                    currentUser = currentUser,
                                                    peerUid = uid,
                                                    peerName = name,
                                                    peerAvatar = avatar
                                                )
                                            },
                                            onVotePoll = { optionIdx ->
                                                chatViewModel.votePollOption(chat.id, msg.id, optionIdx)
                                            },
                                            unlockNowMs = unlockClockNowMs,
                                            unlockUserCoords = unlockCheckLocation,
                                            isCheckingUnlockLocation = isCheckingUnlockLocation,
                                            isUnlockingAnimation = unlockingMessageIds[msg.id] == true,
                                            isSenderQuickPreviewVisible = senderQuickPreviewIds[msg.id] == true,
                                            onToggleSenderQuickPreview = {
                                                val curr = senderQuickPreviewIds[msg.id] == true
                                                senderQuickPreviewIds[msg.id] = !curr
                                            },
                                            onTapLockedCapsule = { handleTapLockedCapsule(msg) }
                                        )
                                    }
                                }
                                if (hasActiveReactions) {
                                    AndroidView(
                                        factory = { ctx -> ReactionBadgesView(ctx) },
                                        update = { badgesView ->
                                            badgesView.bindReactions(
                                                msg.reactions,
                                                currentUser.userId,
                                                isMine,
                                                vybColors.isDark
                                            ) { clickedReaction ->
                                                toggleMessageReaction(msg, clickedReaction.key)
                                            }
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = 8.dp)
                                            .offset(y = (-5).dp)
                                            .widthIn(max = 300.dp)
                                            .testTag("msg_reactions_${msg.id}")
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }
            if (visibleMessages.isNotEmpty()) {
                item(key = "chat_bottom_anchor", contentType = "bottom_anchor") {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .testTag("chat_bottom_anchor")
                    )
                }
            }
            }
            }
        }

        // Inline edit banner when editing an existing message
        AnimatedVisibility(
            visible = editingMessage != null && voiceStage == VoiceDraftStage.IDLE,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            editingMessage?.let { target ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 780.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = null,
                                tint = vybColors.linkAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Editando mensaje · te quedan ${ChatViewModel.remainingEditMinutes(target)} min",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vybColors.linkAccent,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = target.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vybColors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingMessage = null
                                    messageDraft = ""
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cancelar edición",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Inline swipe-to-reply banner
        AnimatedVisibility(
            visible = replyToMessage != null && editingMessage == null && voiceStage == VoiceDraftStage.IDLE,
            enter = fadeIn(tween(150)) + expandVertically(),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            replyToMessage?.let { target ->
                Surface(
                    color = vybColors.nestedSurface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = 780.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Reply,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Respondiendo a ${target.senderName.ifBlank { "mensaje" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = MessageUnlockEvaluator.maskedReplySnippet(
                                        target,
                                        target.text.ifBlank { "Contenido multimedia" }
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vybColors.secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { replyToMessage = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cancelar respuesta",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pre-send image/video preview with inline Bomb Timer selector
        AnimatedVisibility(
            visible = pendingMediaUri != null && editingMessage == null && voiceStage == VoiceDraftStage.IDLE,
            enter = fadeIn(tween(160)) + slideInVertically { it / 3 } + expandVertically(
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
            ),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            pendingMediaUri?.let { mediaUri ->
                val isVideoDraft = remember(mediaUri) {
                    context.contentResolver.getType(mediaUri)?.startsWith("video/") == true
                }
                PendingMediaDraftBar(
                    uri = mediaUri,
                    isVideo = isVideoDraft,
                    isHd = pendingMediaIsHd,
                    onToggleHd = { pendingMediaIsHd = !pendingMediaIsHd },
                    caption = pendingMediaCaption,
                    onCaptionChange = { pendingMediaCaption = it.take(400) },
                    selectedBombSec = pendingMediaBombSec,
                    onSelectBombSec = { pendingMediaBombSec = it },
                    onOpenCustomBomb = { showCustomBombDialog = true },
                    isSending = isSendingMediaDraft,
                    onCancel = {
                        pendingMediaUri = null
                        pendingMediaCaption = ""
                        pendingMediaBombSec = null
                        pendingMediaIsHd = false
                    },
                    onSend = {
                        if (!isSendingMediaDraft) {
                            isSendingMediaDraft = true
                            val bomb = pendingMediaBombSec
                            val sendHd = !isVideoDraft && pendingMediaIsHd
                            val captionText = pendingMediaCaption.trim().takeIf { it.isNotBlank() }
                            requestScrollToBottomAfterSend()
                            chatViewModel.sendMediaAttachment(
                                context = context,
                                chat = chat,
                                sender = currentUser,
                                uri = mediaUri,
                                caption = captionText,
                                bombDurationSec = bomb,
                                isHd = sendHd,
                                onResult = { success ->
                                    isSendingMediaDraft = false
                                    if (success) {
                                        pendingMediaUri = null
                                        pendingMediaCaption = ""
                                        pendingMediaBombSec = null
                                        pendingMediaIsHd = false
                                    }
                                }
                            )
                        }
                    }
                )
            }
        }

        // Compact floating Bomb Timer panel directly above the composer text input
        AnimatedVisibility(
            visible = showBombTimerPicker && pendingMediaUri == null && editingMessage == null && voiceStage == VoiceDraftStage.IDLE,
            enter = fadeIn(tween(160)) + slideInVertically { it / 3 } + expandVertically(
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
            ),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            BombTimerSelectorBar(
                selectedSeconds = selectedBombSec,
                onSelectSeconds = { chosen ->
                    selectedBombSec = chosen
                    showBombTimerPicker = false
                },
                onOpenCustomPicker = { showCustomBombDialog = true },
                onClose = { showBombTimerPicker = false }
            )
        }

        // Active pre-typing mode banner (Tinta invisible or Mensaje con llave armed before typing)
        AnimatedVisibility(
            visible = armedComposeUnlockConfig != null && editingMessage == null && pendingMediaUri == null && voiceStage == VoiceDraftStage.IDLE,
            enter = fadeIn(tween(160)) + slideInVertically { it / 3 } + expandVertically(
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
            ),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            armedComposeUnlockConfig?.let { armedCfg ->
                ActiveComposeUnlockModeBar(
                    config = armedCfg,
                    onClear = { armedComposeUnlockConfig = null }
                )
            }
        }

        // First-time dismissible hint floating cleanly above Send
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            SendLongPressFirstTimeTooltip(
                visible = !sendTooltipDismissed &&
                    !showSendQuickMenu &&
                    messageDraft.isNotBlank() &&
                    armedComposeUnlockConfig == null &&
                    editingMessage == null &&
                    pendingMediaUri == null &&
                    voiceStage == VoiceDraftStage.IDLE,
                onDismiss = { dismissSendTooltipPermanently() }
            )
        }

        HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)

        // Input row or voice recorder bar with fluid AnimatedContent transition
        Surface(color = vybColors.subtleSurface) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
            AnimatedContent(
                targetState = voiceStage,
                transitionSpec = {
                    (fadeIn(tween(180)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(130)) + slideOutVertically { it / 3 })
                },
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth(),
                label = "voice_stage_transition"
            ) { stage ->
            when (stage) {
                VoiceDraftStage.IDLE -> {
                    val plusRotation by animateFloatAsState(
                        targetValue = if (showAttachmentSheet) 45f else 0f,
                        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
                        label = "plus_rotation"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                showBombTimerPicker = false
                                showAttachmentSheet = true
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_tools_plus_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = if (showAttachmentSheet) "Cerrar menú adjunto" else "Adjuntar archivos y opciones",
                                tint = if (showAttachmentSheet) vybColors.linkAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.rotate(plusRotation)
                            )
                        }
                        if (editingMessage == null && pendingMediaUri == null) {
                            val isBombArmed = selectedBombSec != null
                            val bombBg = when {
                                isBombArmed -> Color(0xFF4F46E5).copy(alpha = if (vybColors.isDark) 0.28f else 0.14f)
                                showBombTimerPicker -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else -> Color.Transparent
                            }
                            val bombStrokeColor = when {
                                isBombArmed -> if (vybColors.isDark) Color(0xFF93C5FD) else Color(0xFF3730A3)
                                showBombTimerPicker -> vybColors.linkAccent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            val bombSparkColor = when {
                                isBombArmed -> Color(0xFFF97316)
                                showBombTimerPicker -> Color(0xFFF97316)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = bombBg,
                                    border = when {
                                        isBombArmed -> BorderStroke(
                                            1.dp,
                                            Color(0xFF4F46E5).copy(alpha = 0.65f)
                                        )
                                        showBombTimerPicker -> BorderStroke(
                                            0.75.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        )
                                        else -> null
                                    },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            showAttachmentSheet = false
                                            showBombTimerPicker = !showBombTimerPicker
                                        }
                                        .testTag("chat_bomb_toggle_button"),
                                    content = {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            MinimalBombIcon(
                                                bodyStrokeColor = bombStrokeColor,
                                                sparkColor = bombSparkColor,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                )
                                selectedBombSec?.let { secs ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(0xFF4F46E5),
                                        border = BorderStroke(1.dp, vybColors.subtleSurface),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 2.dp, y = (-1).dp)
                                            .testTag("chat_bomb_active_badge")
                                    ) {
                                        Text(
                                            text = "${secs}s",
                                            style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle).copy(
                                                fontSize = 9.sp,
                                                lineHeight = 11.sp
                                            ),
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                        val showStrategistButton = messageDraft.isEmpty() && editingMessage == null && pendingMediaUri == null
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            OutlinedTextField(
                                value = messageDraft,
                                onValueChange = {
                                    messageDraft = it
                                    if (showAttachmentSheet) showAttachmentSheet = false
                                },
                                placeholder = {
                                    Text(
                                        text = when {
                                            editingMessage != null -> "Edita tu mensaje..."
                                            armedComposeUnlockConfig?.isInvisibleInk() == true -> "Mensaje con tinta invisible..."
                                            armedComposeUnlockConfig?.isKeyLocked() == true -> "Mensaje con llave..."
                                            selectedBombSec != null -> "Mensaje bomba (${selectedBombSec}s)..."
                                            else -> "Escribe un mensaje..."
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(end = if (showStrategistButton) 40.dp else 0.dp)
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    cursorColor = MaterialTheme.colorScheme.primary,
                                    focusedPlaceholderColor = vybColors.secondaryText,
                                    unfocusedPlaceholderColor = vybColors.secondaryText,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = if (vybColors.isDark) Color(0xFF14141C) else MaterialTheme.colorScheme.surface,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = vybColors.hairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_message_input"),
                                shape = RoundedCornerShape(22.dp),
                                maxLines = 4
                            )
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showStrategistButton,
                                enter = fadeIn(tween(180)) + scaleIn(
                                    initialScale = 0.8f,
                                    animationSpec = tween(180)
                                ),
                                exit = fadeOut(tween(140)) + scaleOut(
                                    targetScale = 0.8f,
                                    animationSpec = tween(140)
                                ),
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 2.dp)
                            ) {
                                val strategistCd = stringResource(R.string.strategist_open_cd)
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showAttachmentSheet = false
                                        showBombTimerPicker = false
                                        showSendQuickMenu = false
                                        assistantViewModel.clearStrategist()
                                        showStrategistSheet = true
                                    },
                                    modifier = Modifier.testTag("chat_strategist_button")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                vybColors.accentColors.first().copy(
                                                    alpha = if (vybColors.isDark) 0.14f else 0.10f
                                                )
                                            )
                                            .border(
                                                width = 0.9.dp,
                                                brush = vybColors.accentBrush,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ChessKnightIcon(
                                            strokeColor = MaterialTheme.colorScheme.onSurface,
                                            accentBrush = vybColors.accentBrush,
                                            strokeWidthDp = 1.7f,
                                            contentDesc = strategistCd,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        val baseViewConfig = LocalViewConfiguration.current
                        val sendLongPressConfig = remember(baseViewConfig) {
                            object : ViewConfiguration by baseViewConfig {
                                override val longPressTimeoutMillis: Long = 400L
                            }
                        }
                        val triggerSendLongPressMenu: () -> Unit = {
                            if (editingMessage == null && messageDraft.isNotBlank()) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                dismissSendTooltipPermanently()
                                showAttachmentSheet = false
                                showBombTimerPicker = false
                                showSendQuickMenu = true
                            }
                        }
                        val startVoiceNoteWithPermission: () -> Unit = {
                            showAttachmentSheet = false
                            showBombTimerPicker = false
                            showSendQuickMenu = false
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                startRecordingSession()
                            } else {
                                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                        LaunchedEffect(messageDraft.isBlank()) {
                            if (messageDraft.isBlank() && showSendQuickMenu) {
                                showSendQuickMenu = false
                            }
                        }
                        Box(contentAlignment = Alignment.Center) {
                            SendLongPressQuickMenu(
                                visible = showSendQuickMenu && editingMessage == null && messageDraft.isNotBlank(),
                                onDismiss = { showSendQuickMenu = false },
                                onSelectLockedMessage = {
                                    dismissSendTooltipPermanently()
                                    if (messageDraft.isNotBlank()) {
                                        showLockedConfigSheetForSend = true
                                    }
                                },
                                onSelectInvisibleInk = {
                                    dismissSendTooltipPermanently()
                                    if (messageDraft.isNotBlank()) {
                                        val inkConfig = MessageUnlockConfig(
                                            type = MessageUnlockType.INVISIBLE_INK,
                                            isUnlocked = false
                                        )
                                        sendDraftWithOptionalUnlock(inkConfig)
                                    }
                                }
                            )
                            CompositionLocalProvider(LocalViewConfiguration provides sendLongPressConfig) {
                                AnimatedContent(
                                    targetState = messageDraft.isNotBlank() || editingMessage != null,
                                    transitionSpec = {
                                        fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                                    },
                                    label = "send_or_mic"
                                ) { hasText ->
                                    if (hasText) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(vybColors.accentBrush)
                                                .combinedClickable(
                                                    enabled = messageDraft.isNotBlank(),
                                                    onClick = { sendDraftWithOptionalUnlock(null) },
                                                    onLongClick = triggerSendLongPressMenu
                                                )
                                                .testTag("chat_send_button")
                                        ) {
                                            Icon(
                                                imageVector = if (editingMessage != null) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
                                                contentDescription = if (editingMessage != null) "Guardar edición" else "Enviar mensaje (mantén presionado para opciones)",
                                                tint = Color.White
                                            )
                                        }
                                    } else {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .background(vybColors.accentBrush)
                                                .combinedClickable(
                                                    onClick = startVoiceNoteWithPermission,
                                                    onLongClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        startVoiceNoteWithPermission()
                                                    }
                                                )
                                                .testTag("chat_mic_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.Mic,
                                                contentDescription = "Grabar nota de voz",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                VoiceDraftStage.RECORDING -> {
                    val recPulse = rememberInfiniteTransition(label = "rec_dot_pulse")
                    val dotScale by recPulse.animateFloat(
                        initialValue = 0.85f,
                        targetValue = 1.3f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(550),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "rec_dot_scale"
                    )
                    val dotAlpha by recPulse.animateFloat(
                        initialValue = 0.55f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(550),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "rec_dot_alpha"
                    )
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = vybColors.subtleSurface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .scale(dotScale)
                                    .alpha(dotAlpha)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Grabando nota de voz...",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${formatVoiceDuration(recordingSeconds)} / 2:00",
                                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                    color = vybColors.secondaryText
                                )
                            }
                            IconButton(
                                onClick = {
                                    recorderSession.cancel()
                                    voiceStage = VoiceDraftStage.IDLE
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("voice_cancel_button")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Cancelar grabación",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            IconButton(
                                onClick = { finishRecordingToPreview() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.error)
                                    .testTag("voice_stop_button")
                            ) {
                                Icon(
                                    Icons.Filled.Stop,
                                    contentDescription = "Detener y previsualizar",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                VoiceDraftStage.PREVIEW -> {
                    val previewFile = previewAudioFile
                    val isPreviewPlaying = activePlaybackKey == "__preview__"
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = vybColors.subtleSurface,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    if (previewFile != null) {
                                        toggleAudioPlayback("__preview__", previewFile)
                                    }
                                },
                                enabled = previewFile != null && !isSendingAudio,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("voice_preview_play_button")
                            ) {
                                Icon(
                                    imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPreviewPlaying) "Pausar vista previa" else "Escuchar vista previa",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedBombSec != null) "Vista previa · Bomba ${selectedBombSec}s" else "Vista previa",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isPreviewPlaying) {
                                            "${formatVoiceDuration(playbackPositionSec)} / ${formatVoiceDuration(previewDurationSec)}"
                                        } else {
                                            formatVoiceDuration(previewDurationSec)
                                        },
                                        style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                        color = vybColors.secondaryText
                                    )
                                }
                                VoiceNoteWaveform(
                                    seedKey = previewFile?.name ?: "voice_preview_$previewDurationSec",
                                    progress = if (isPreviewPlaying) playbackProgress else 0f,
                                    isPlaying = isPreviewPlaying,
                                    activeBarColor = MaterialTheme.colorScheme.primary,
                                    inactiveBarColor = if (vybColors.isDark) {
                                        Color.White.copy(alpha = 0.24f)
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                                    },
                                    onSeek = { fraction ->
                                        if (previewFile != null) {
                                            seekAudioPlayback("__preview__", previewFile, fraction)
                                        }
                                    },
                                    barCount = 28,
                                    touchHeight = 48.dp,
                                    visualHeight = 22.dp,
                                    enabled = previewFile != null && !isSendingAudio,
                                    modifier = Modifier.testTag("voice_preview_waveform")
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (isPreviewPlaying) {
                                        playbackManager.stop()
                                        activePlaybackKey = null
                                    }
                                    runCatching { previewAudioFile?.delete() }
                                    previewAudioFile = null
                                    previewDurationSec = 0
                                    voiceStage = VoiceDraftStage.IDLE
                                },
                                enabled = !isSendingAudio,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("voice_discard_button")
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Descartar audio",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (previewFile != null && !isSendingAudio) {
                                        if (isPreviewPlaying) {
                                            playbackManager.stop()
                                            activePlaybackKey = null
                                        }
                                        val bomb = selectedBombSec
                                        requestScrollToBottomAfterSend()
                                        chatViewModel.sendVoiceMessage(
                                            chat = chat,
                                            sender = currentUser,
                                            audioFile = previewFile,
                                            durationSec = previewDurationSec,
                                            bombDurationSec = bomb,
                                            onSent = {
                                                selectedBombSec = null
                                                previewAudioFile = null
                                                previewDurationSec = 0
                                                voiceStage = VoiceDraftStage.IDLE
                                            }
                                        )
                                    }
                                },
                                enabled = previewFile != null && !isSendingAudio,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(vybColors.accentBrush)
                                    .testTag("voice_send_button")
                            ) {
                                if (isSendingAudio) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Enviar nota de voz",
                                        tint = Color.White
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

    // iOS / WhatsApp-style Spotlight Overlay for Reaction & Options
    val activeSpotlight = spotlightTarget
    val rawBounds = spotlightAnchorBounds
    if (activeSpotlight != null && rawBounds != null) {
        val targetMsg = activeSpotlight.first
        val mode = activeSpotlight.second
        val isMineTarget = targetMsg.senderId == currentUser.userId
        val myActiveReactionKey = remember(targetMsg.reactions, currentUser.userId) {
            ReactionCatalog.getOrderedActiveEntries(targetMsg.reactions, currentUser.userId)
                .firstOrNull { it.isSelectedByCurrentUser }
                ?.reaction?.key
        }
        val spotlightBubbleScale by animateFloatAsState(
            targetValue = 1.03f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
            label = "spotlight_bubble_scale"
        )
        val dismissSpotlight: () -> Unit = {
            reactionBarController.dismiss()
            spotlightTarget = null
        }
        BackHandler(enabled = true) {
            dismissSpotlight()
        }
        val showReactionsBar = mode == SpotlightMode.REACTION
        val showMenuCard = mode == SpotlightMode.MENU

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    (if (vybColors.isDark) Color(0xB8030712) else Color(0x8A0F172A))
                        .copy(alpha = (if (vybColors.isDark) 0.72f else 0.54f) * spotlightProgress)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissSpotlight
                )
                .testTag("chat_spotlight_overlay")
        ) {
            val statusTopPx = WindowInsets.statusBars.getTop(density)
            val navBottomPx = WindowInsets.navigationBars.getBottom(density)
            val safeTopPx = statusTopPx + with(density) { (if (showReactionsBar) 132.dp else 16.dp).roundToPx() }
            val containerHeightPx = with(density) { maxHeight.roundToPx() }
            val safeBottomPx = (containerHeightPx - navBottomPx - with(density) { 16.dp.roundToPx() })
                .coerceAtLeast(safeTopPx + 1)
            val gapPx = with(density) { 10.dp.roundToPx() }
            val rawRelTopPx = (rawBounds.top - roomRootTopInWindow).roundToInt()
            val initialBubbleHeightPx = rawBounds.height().coerceAtLeast(with(density) { 48.dp.roundToPx() })

            val canDeleteForEveryone = targetMsg.senderId == currentUser.userId && targetMsg.deletedForEveryone != true
            val isLockedOrHiddenForReceiver = targetMsg.senderId != currentUser.userId && (
                targetMsg.unlockConfig?.isActiveLocked() == true ||
                    targetMsg.unlockConfig?.isInvisibleInk() == true
                )
            val canCopyText = targetMsg.text.isNotBlank() &&
                targetMsg.deletedForEveryone != true &&
                !isLockedOrHiddenForReceiver

            val estimatedMenuDp = 24 + 52 +
                (if (canCopyText) 52 else 0) +
                68 +
                (if (canDeleteForEveryone) 68 else 0)
            val estimatedMenuPx = with(density) { estimatedMenuDp.dp.roundToPx() }

            var measuredBubbleHeightPx by remember(targetMsg.id, mode) {
                mutableIntStateOf(initialBubbleHeightPx)
            }
            var measuredMenuHeightPx by remember(targetMsg.id, mode) {
                mutableIntStateOf(estimatedMenuPx)
            }

            val placement = computeSpotlightVerticalPlacement(
                anchorTopPx = rawRelTopPx,
                bubbleHeightPx = measuredBubbleHeightPx,
                menuHeightPx = measuredMenuHeightPx,
                gapPx = gapPx,
                safeTopPx = safeTopPx,
                safeBottomPx = safeBottomPx,
                showMenu = showMenuCard
            )

            LaunchedEffect(targetMsg.id, mode, placement.bubbleTopPx, measuredBubbleHeightPx) {
                if (showReactionsBar) {
                    val liftedTopInWindow = roomRootTopInWindow.roundToInt() + placement.bubbleTopPx
                    val liftedBounds = Rect(
                        rawBounds.left,
                        liftedTopInWindow,
                        rawBounds.right,
                        liftedTopInWindow + measuredBubbleHeightPx
                    )
                    val cornerInsetPx = with(density) { 22.dp.roundToPx() }
                    val badgeDropPx = with(density) { 8.dp.roundToPx() }
                    val halfBadgePx = with(density) { 16.dp.roundToPx() }
                    val destCenterX = if (isMineTarget) {
                        rawBounds.right - cornerInsetPx
                    } else {
                        rawBounds.left + cornerInsetPx
                    }
                    val destCenterY = rawBounds.bottom + badgeDropPx
                    val flightDestBounds = Rect(
                        destCenterX - halfBadgePx,
                        destCenterY - halfBadgePx,
                        destCenterX + halfBadgePx,
                        destCenterY + halfBadgePx
                    )
                    delay(45L)
                    reactionBarController.showAboveAnchor(
                        rootView,
                        liftedBounds,
                        vybColors.isDark,
                        myActiveReactionKey,
                        flightDestBounds,
                        false,
                        { selectedReaction ->
                            toggleMessageReaction(targetMsg, selectedReaction.key)
                            spotlightTarget = null
                        },
                        {
                            if (spotlightTarget?.first?.id == targetMsg.id &&
                                spotlightTarget?.second == SpotlightMode.REACTION
                            ) {
                                spotlightTarget = null
                            }
                        }
                    )
                } else {
                    reactionBarController.dismiss()
                }
            }

            val spotlightRemSecFloat = targetMsg.bombDurationSec?.let { dur ->
                resolveBombUiRemainingSeconds(
                    isTriggered = targetMsg.bombTriggeredAt != null,
                    triggeredAtSec = targetMsg.bombTriggeredAt?.seconds,
                    durationSec = dur
                )
            } ?: 0f
            val spotlightBombStage = resolveBombVisualStage(
                isTriggered = targetMsg.bombTriggeredAt != null,
                remainingSec = spotlightRemSecFloat
            )

            @Composable
            fun SpotlightBubblePreview() {
                Box(
                    modifier = Modifier
                        .onSizeChanged { size ->
                            if (size.height > 0) measuredBubbleHeightPx = size.height
                        }
                        .graphicsLayer {
                            scaleX = spotlightBubbleScale
                            scaleY = spotlightBubbleScale
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    VybBombMessageContainer(
                        chatId = chat.id,
                        message = targetMsg,
                        isMine = isMineTarget,
                        isSpotlightPreview = true,
                        onVaporizeStarted = {},
                        onTriggeredExpired = {},
                        onDoubleTap = {},
                        onLongPress = {}
                    ) { _, _, _ ->
                        ChatMessageBubbleBody(
                            msg = targetMsg,
                            chat = chat,
                            isMine = isMineTarget,
                            currentUser = currentUser,
                            groupMeta = ChatViewModel.MessageGroupingMeta(
                                showDateDivider = false,
                                dateLabel = "",
                                dayKey = "",
                                isGroupedWithPrevious = false,
                                isGroupedWithNext = false,
                                topSpacingDp = 0
                            ),
                            bombStage = spotlightBombStage,
                            remainingBombSecFloat = spotlightRemSecFloat,
                            readReceiptsEnabled = readReceiptsEnabled,
                            activePlaybackKey = null,
                            playbackPositionSec = 0,
                            playbackProgress = 0f,
                            downloadingAudioIds = emptySet(),
                            downloadingDocIds = emptySet(),
                            isSpotlightPreview = true,
                            loadFullMediaFile = loadFullMediaFile,
                            onToggleAudioPlay = {},
                            onOpenMediaLightbox = {},
                            onDoubleTapBubble = {},
                            onLongPressBubble = {},
                            onToggleBillSplitSettled = {},
                            onOpenReceiptPreview = {},
                            onOpenDocument = {},
                            onOpenLocation = { _, _, _ -> },
                            onOpenSharedContactChat = { _, _, _ -> },
                            onVotePoll = {},
                            unlockNowMs = unlockClockNowMs,
                            unlockUserCoords = unlockCheckLocation,
                            isCheckingUnlockLocation = false,
                            isUnlockingAnimation = false,
                            isSenderQuickPreviewVisible = senderQuickPreviewIds[targetMsg.id] == true,
                            onToggleSenderQuickPreview = {},
                            onTapLockedCapsule = {}
                        )
                    }
                }
            }

            @Composable
            fun SpotlightMenuBlock() {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.92f),
                    exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f)
                ) {
                    Box(
                        modifier = Modifier.onSizeChanged { size ->
                            if (size.height > 0) measuredMenuHeightPx = size.height
                        }
                    ) {
                        SpotlightQuickActionsCard(
                            message = targetMsg,
                            canDeleteForEveryone = canDeleteForEveryone,
                            canCopyText = canCopyText,
                            onReply = {
                                editingMessage = null
                                replyToMessage = targetMsg
                                spotlightTarget = null
                            },
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Mensaje VYB", targetMsg.text))
                                Toast.makeText(context, "Mensaje copiado", Toast.LENGTH_SHORT).show()
                                spotlightTarget = null
                            },
                            onDeleteForMe = {
                                val idToHide = targetMsg.id
                                spotlightTarget = null
                                scope.launch {
                                    roomPrefsStore.hideMessageForMe(idToHide)
                                }
                                Toast.makeText(context, "Mensaje eliminado para ti", Toast.LENGTH_SHORT).show()
                            },
                            onRequestDeleteForEveryone = {
                                confirmDeleteMsg = targetMsg
                                spotlightTarget = null
                            }
                        )
                    }
                }
            }

            val groupColumnModifier = if (placement.requiresScroll) {
                val safeHeightDp = with(density) { (safeBottomPx - safeTopPx).toDp() }
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, safeTopPx) }
                    .heightIn(max = safeHeightDp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 4.dp)
            } else {
                Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(0, placement.groupTopPx) }
                    .padding(horizontal = 14.dp)
            }

            Column(
                horizontalAlignment = if (isMineTarget) Alignment.End else Alignment.Start,
                modifier = groupColumnModifier
            ) {
                if (showMenuCard && placement.placeMenuAboveBubble) {
                    SpotlightMenuBlock()
                    Spacer(Modifier.height(10.dp))
                    SpotlightBubblePreview()
                } else {
                    SpotlightBubblePreview()
                    if (showMenuCard) {
                        Spacer(Modifier.height(10.dp))
                        SpotlightMenuBlock()
                    }
                }
            }
        }
    }

        // Smooth theme-tinted expanding ripple during Bip pulse (GPU-lightweight)
        if (buzzFlashAlpha.value > 0.01f) {
            val bipPulseAccent = MaterialTheme.colorScheme.primary
            Canvas(modifier = Modifier.fillMaxSize()) {
                val a = buzzFlashAlpha.value
                val progress = (1f - a).coerceIn(0f, 1f)
                val center = Offset(size.width * 0.5f, size.height * 0.46f)
                val maxR = size.maxDimension * 0.56f
                drawCircle(
                    color = bipPulseAccent.copy(alpha = 0.24f * a),
                    radius = maxR * (0.24f + 0.76f * progress),
                    center = center,
                    style = Stroke(width = 2.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.20f * a),
                    radius = maxR * (0.14f + 0.50f * progress),
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }

        if (showLiveLocationMapSheet) {
            LiveLocationChatMapSheet(
                chat = chat,
                chatTitle = title,
                currentUid = currentUser.userId,
                privateUser = privateUser,
                savedContacts = savedContacts,
                activeShares = activeLiveLocations,
                isStarting = isStartingLiveLocation,
                onStartSharing = { durationMin ->
                    requestLocationPermissionAndExecute(durationMin)
                },
                onStopSharing = {
                    chatViewModel.stopLiveLocationSharing(chat.id)
                },
                onSendStaticLocation = {
                    showLiveLocationMapSheet = false
                    requestLocationPermissionAndExecute(null)
                },
                onDismiss = { showLiveLocationMapSheet = false }
            )
        }

        if (showLockedConfigSheetForSend) {
            LockedMessageConfigSheet(
                isTransformMode = false,
                onDismiss = { showLockedConfigSheetForSend = false },
                onConfirm = { unlockConfig ->
                    showLockedConfigSheetForSend = false
                    dismissSendTooltipPermanently()
                    if (messageDraft.isNotBlank()) {
                        sendDraftWithOptionalUnlock(unlockConfig)
                    }
                }
            )
        }
    }

    // Global Chat Color & Wallpaper Picker Sheet triggered from chat 3-dot menu
    if (showChatWallpaperSheet) {
        ChatWallpaperPickerSheet(
            currentPresetKey = privateUser?.chatWallpaperPreset,
            currentWallpaperUrl = privateUser?.chatWallpaperUrl,
            isSaving = isSavingChatWallpaper,
            onSelectPreset = onSelectChatWallpaperPreset,
            onPickCustomPhoto = {
                chatWallpaperPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showChatWallpaperSheet = false },
            currentGradientPresetKey = currentUser.profileGradientPreset,
            onSelectGradientPreset = onSelectChatGradientPreset
        )
    }

    // Material 3 bottom attachment sheet ('+' button)
    if (showAttachmentSheet) {
        AttachmentOptionsSheet(
            recentMessages = messages,
            isBusy = isSendingAttachmentAction,
            onDismiss = { showAttachmentSheet = false },
            onPickPhotos = {
                mediaPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickVideos = {
                mediaPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                )
            },
            onOpenSystemGallery = {
                mediaPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onOpenCamera = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    val outUri = MediaUtils.createTempCameraUri(context)
                    pendingCameraUri = outUri
                    cameraLauncher.launch(outUri)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onPickMusic = {
                showAttachmentSheet = false
                showMusicShareSheet = true
            },
            onPickDocument = {
                documentPicker.launch(arrayOf("*/*"))
            },
            onShareLocation = {
                showAttachmentSheet = false
                showLiveLocationMapSheet = true
            },
            onPickContact = {
                showAttachmentSheet = false
                showContactShareDialog = true
            },
            onCreatePoll = {
                showAttachmentSheet = false
                showPollCreateDialog = true
            },
            onSelectRecentMedia = { recentMsg ->
                showAttachmentSheet = false
                if (recentMsg.messageType == "media") {
                    activeLightboxMsgId = recentMsg.id
                } else {
                    Toast.makeText(
                        context,
                        recentMsg.documentName?.ifBlank { null }
                            ?: recentMsg.text.ifBlank { "Archivo reciente en este chat" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    if (showMusicShareSheet) {
        VybMusicShareBottomSheet(
            onSendYouTubeLink = { musicMessage ->
                showMusicShareSheet = false
                requestScrollToBottomAfterSend()
                chatViewModel.sendMessageOrCommand(
                    chat = chat,
                    sender = currentUser,
                    senderPhone = privateUser?.phone,
                    rawText = musicMessage,
                    senderBank = "",
                    onMentionAssistant = {}
                )
            },
            onPickLocalAudioFile = {
                documentPicker.launch(arrayOf("audio/*"))
            },
            onDismiss = { showMusicShareSheet = false }
        )
    }

    if (showContactShareDialog) {
        ContactShareDialog(
            contacts = savedContacts,
            onSelectContact = { contact ->
                showContactShareDialog = false
                requestScrollToBottomAfterSend()
                chatViewModel.sendContactAttachment(chat, currentUser, contact)
            },
            onDismiss = { showContactShareDialog = false }
        )
    }

    if (showPollCreateDialog) {
        PollCreateDialog(
            onCreatePoll = { question, options ->
                requestScrollToBottomAfterSend()
                chatViewModel.sendPoll(
                    chat = chat,
                    sender = currentUser,
                    question = question,
                    options = options,
                    onSent = { showPollCreateDialog = false }
                )
            },
            onDismiss = { showPollCreateDialog = false }
        )
    }

    confirmDeleteMsg?.let { targetMsg ->
        com.example.ui.components.VybConfirmDialog(
            title = "Eliminar para ambos",
            message = "¿Deseas eliminar este mensaje para ambos usuarios? Se borrará el contenido y ninguno podrá leerlo.",
            confirmText = "Eliminar para todos",
            icon = Icons.Filled.DeleteOutline,
            isDestructive = true,
            onConfirm = {
                chatViewModel.deleteMessageForEveryone(chat.id, targetMsg)
                confirmDeleteMsg = null
            },
            onDismiss = { confirmDeleteMsg = null }
        )
    }

    if (showCustomBombDialog) {
        CustomBombSecondsDialog(
            initialSeconds = (if (pendingMediaUri != null) pendingMediaBombSec else selectedBombSec) ?: 20,
            onConfirm = { secs ->
                if (pendingMediaUri != null) {
                    pendingMediaBombSec = secs
                } else {
                    selectedBombSec = secs
                }
                showCustomBombDialog = false
            },
            onDismiss = { showCustomBombDialog = false }
        )
    }

    // Compact in-chat AI bottom sheet (zero redirection, zero tab strip)
    inChatAiState?.let { launchState ->
        InChatAiSheet(
            mode = launchState.mode,
            assistantViewModel = assistantViewModel,
            modelChoice = aiModelChoice,
            onSelectModelChoice = onSelectModelChoice,
            messages = messages,
            initialDraft = launchState.draft,
            initialPrompt = launchState.prompt,
            privateAreaLabel = privateAreaLabel,
            savedSummary = savedPrivateSummaries[chat.id],
            onSaveLocalSummary = { summary ->
                savedPrivateSummaries[chat.id] = summary
            },
            onShareSummary = { summary ->
                savedPrivateSummaries[chat.id] = summary
                chatViewModel.shareAiSummary(chat, currentUser, summary)
            },
            onPutToneInDraft = { text ->
                messageDraft = text
            },
            onSendTextToChat = { text ->
                val bomb = selectedBombSec
                selectedBombSec = null
                requestScrollToBottomAfterSend()
                chatViewModel.sendMessageOrCommand(
                    chat = chat,
                    sender = currentUser,
                    senderPhone = privateUser?.phone,
                    rawText = text,
                    bombDurationSec = bomb,
                    senderBank = "",
                    onMentionAssistant = {}
                )
            },
            onSendSinpeFromReceipt = { totalAmount, splitCount, reason ->
                requestScrollToBottomAfterSend()
                chatViewModel.sendBillSplit(
                    chat = chat,
                    sender = currentUser,
                    title = reason,
                    subtotalColones = totalAmount,
                    includeServiceTenPercent = false,
                    splitCount = splitCount,
                    itemBreakdown = emptyList(),
                    receiptPreviewData = null
                )
            },
            onDismiss = {
                assistantViewModel.clearTools()
                inChatAiState = null
            }
        )
    }

    if (showStrategistSheet) {
        StrategistVybSheet(
            assistantViewModel = assistantViewModel,
            modelChoice = aiModelChoice,
            messages = messages,
            currentUserId = currentUser.userId,
            onSelectReplyDraft = { suggestedReply ->
                messageDraft = suggestedReply
            },
            onDismiss = {
                showStrategistSheet = false
                assistantViewModel.clearStrategist()
            }
        )
    }

    if (showDeleteChatDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteChatDialog = false },
            title = { Text("Eliminar conversación") },
            text = { Text("Este chat y todo su historial se borrarán por completo de tu cuenta. No volverán a aparecer mensajes anteriores.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteChatDialog = false
                        chatViewModel.deleteChat(chat.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteChatDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showBillSplitterSheet) {
        BillSplitterSheet(
            defaultSplitCount = if (chat.chatType == "group") chat.participantUids.size.coerceAtLeast(2) else 2,
            onSendBillSplit = { splitTitle, subtotal, includeTax, peopleCount, items, receiptPreview ->
                showBillSplitterSheet = false
                requestScrollToBottomAfterSend()
                chatViewModel.sendBillSplit(
                    chat = chat,
                    sender = currentUser,
                    title = splitTitle,
                    subtotalColones = subtotal,
                    includeServiceTenPercent = includeTax,
                    splitCount = peopleCount,
                    itemBreakdown = items,
                    receiptPreviewData = receiptPreview
                )
            },
            onDismiss = { showBillSplitterSheet = false }
        )
    }

    receiptPreviewLightboxData?.let { previewData ->
        ZoomableMediaLightbox(
            mediaType = "image",
            previewDataUri = previewData,
            mediaId = null,
            loadFullMediaFile = { null },
            onDismiss = { receiptPreviewLightboxData = null }
        )
    }

    permissionDenialFeature?.let { feature ->
        PermissionDenialBottomSheet(
            feature = feature,
            onDismiss = { permissionDenialFeature = null },
            onOpenSettings = {
                permissionDenialFeature = null
                PermissionHelper.openAppSettings(context)
            }
        )
    }

    val activeLightboxMsg = activeLightboxMsgId?.let { id ->
        messages.firstOrNull { it.id == id && it.deletedForEveryone != true }
    }
    LaunchedEffect(activeLightboxMsgId, activeLightboxMsg == null) {
        if (activeLightboxMsgId != null && activeLightboxMsg == null) {
            activeLightboxMsgId = null
        }
    }
    activeLightboxMsg?.let { lbMsg ->
        LaunchedEffect(lbMsg.id, lbMsg.bombDurationSec, lbMsg.bombTriggeredAt?.seconds) {
            if (lbMsg.bombDurationSec != null &&
                lbMsg.bombTriggeredAt == null &&
                lbMsg.senderId != currentUser.userId
            ) {
                chatViewModel.triggerBombMessage(chat.id, lbMsg.id)
            }
        }
        val lbBombRemaining by produceState<Long?>(
            initialValue = lbMsg.bombDurationSec?.let { dur ->
                val trig = lbMsg.bombTriggeredAt
                if (trig == null) dur else (dur - ((System.currentTimeMillis() / 1000L) - trig.seconds).coerceAtLeast(0L)).coerceAtLeast(0L)
            },
            key1 = lbMsg.id,
            key2 = lbMsg.bombTriggeredAt?.seconds,
            key3 = lbMsg.bombDurationSec
        ) {
            val dur = lbMsg.bombDurationSec ?: run {
                value = null
                return@produceState
            }
            val trig = lbMsg.bombTriggeredAt
            if (trig == null) {
                value = dur
                return@produceState
            }
            while (true) {
                val diff = (System.currentTimeMillis() / 1000L) - trig.seconds
                val elapsed = if (diff in -15L..1L) 0L else diff.coerceAtLeast(0L)
                val rem = (dur - elapsed).coerceAtLeast(0L)
                value = rem
                if (rem <= 0L) {
                    activeLightboxMsgId = null
                    chatViewModel.explodeBombMessage(
                        chatId = chat.id,
                        message = lbMsg,
                        delayMs = 0L,
                        cacheDir = context.cacheDir
                    )
                    break
                }
                delay(250L)
            }
        }
        ZoomableMediaLightbox(
            mediaType = lbMsg.mediaType ?: "image",
            previewDataUri = lbMsg.mediaPreviewData,
            mediaId = lbMsg.mediaId,
            loadFullMediaFile = { id -> loadFullMediaFile(id) },
            bombRemainingSec = lbBombRemaining,
            onBombExpired = {
                activeLightboxMsgId = null
                chatViewModel.explodeBombMessage(
                    chatId = chat.id,
                    message = lbMsg,
                    delayMs = 0L,
                    cacheDir = context.cacheDir
                )
            },
            onDismiss = { activeLightboxMsgId = null }
        )
    }

    if (showGroupMembersSheet && chat.chatType == "group") {
        GroupInfoMembersSheet(
            chat = chat,
            currentUser = currentUser,
            chatViewModel = chatViewModel,
            onOpenMemberProfile = onOpenContactProfile,
            onGroupExited = {
                showGroupMembersSheet = false
                onBack()
            },
            onDismiss = {
                chatViewModel.clearLookup()
                showGroupMembersSheet = false
            }
        )
    }
}

@Composable
private fun DeletedMessageTombBubble(
    isMine: Boolean,
    createdAt: com.google.firebase.Timestamp?,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Surface(
        shape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (isMine) 18.dp else 6.dp,
            bottomEnd = if (isMine) 6.dp else 18.dp
        ),
        color = vybColors.nestedSurface.copy(alpha = 0.85f),
        border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
        modifier = modifier.widthIn(max = 280.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Block,
                contentDescription = null,
                tint = vybColors.secondaryText,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = "Mensaje eliminado",
                style = MaterialTheme.typography.bodySmall,
                fontStyle = FontStyle.Italic,
                color = vybColors.secondaryText
            )
            Text(
                text = formatMessageTime(createdAt),
                style = VybTimestampBubbleStyle,
                color = vybColors.secondaryText.copy(alpha = 0.68f)
            )
        }
    }
}

// Self-destructing message container and effects live in com.example.ui.components.VybBombMessageEffects.kt

@Composable
private fun MinimalBombIcon(
    bodyStrokeColor: Color,
    sparkColor: Color,
    modifier: Modifier = Modifier.size(22.dp)
) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f

        // Sphere: <circle cx="10.5" cy="13.5" r="7.5" stroke="currentColor" stroke-width="2" />
        drawCircle(
            color = bodyStrokeColor,
            radius = 7.5f * s,
            center = Offset(10.5f * s, 13.5f * s),
            style = Stroke(width = 2f * s)
        )

        // Inner highlight: M7.5 11.2 C8.1 10.1 9.2 9.4 10.5 9.4
        val highlight = Path().apply {
            moveTo(7.5f * s, 11.2f * s)
            cubicTo(8.1f * s, 10.1f * s, 9.2f * s, 9.4f * s, 10.5f * s, 9.4f * s)
        }
        drawPath(
            path = highlight,
            color = bodyStrokeColor,
            style = Stroke(width = 1.8f * s, cap = StrokeCap.Round)
        )

        // Fuse neck collar: M14.2 6.8 L15.8 5.2 L17.8 7.2 L16.2 8.8
        val neck = Path().apply {
            moveTo(14.2f * s, 6.8f * s)
            lineTo(15.8f * s, 5.2f * s)
            lineTo(17.8f * s, 7.2f * s)
            lineTo(16.2f * s, 8.8f * s)
        }
        drawPath(
            path = neck,
            color = bodyStrokeColor,
            style = Stroke(width = 2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Curved fuse: M16.8 6.2 C17.8 5.2 18.2 3.8 19.5 3.5
        val fuse = Path().apply {
            moveTo(16.8f * s, 6.2f * s)
            cubicTo(17.8f * s, 5.2f * s, 18.2f * s, 3.8f * s, 19.5f * s, 3.5f * s)
        }
        drawPath(
            path = fuse,
            color = bodyStrokeColor,
            style = Stroke(width = 2f * s, cap = StrokeCap.Round)
        )

        // Spark cross: M20.5 1.5 V4.5 M19 3 H22
        drawLine(
            color = sparkColor,
            start = Offset(20.5f * s, 1.5f * s),
            end = Offset(20.5f * s, 4.5f * s),
            strokeWidth = 2f * s,
            cap = StrokeCap.Round
        )
        drawLine(
            color = sparkColor,
            start = Offset(19f * s, 3f * s),
            end = Offset(22f * s, 3f * s),
            strokeWidth = 2f * s,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun BombTimerSelectorBar(
    selectedSeconds: Int?,
    onSelectSeconds: (Int?) -> Unit,
    onOpenCustomPicker: () -> Unit,
    onClose: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val presets = listOf(5, 15, 30, 60)
    val isCustomActive = selectedSeconds != null && selectedSeconds !in presets
    val indigoAccent = Color(0xFF4F46E5)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(vybColors.chatCanvas)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = vybColors.incomingBubbleBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (selectedSeconds != null) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                } else {
                    vybColors.incomingBubbleBorder
                }
            ),
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
            modifier = Modifier
                .widthIn(max = 756.dp)
                .fillMaxWidth()
                .testTag("bomb_floating_panel")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        MinimalBombIcon(
                            bodyStrokeColor = if (selectedSeconds != null) {
                                if (vybColors.isDark) Color(0xFF93C5FD) else Color(0xFF3730A3)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            sparkColor = if (selectedSeconds != null) {
                                Color(0xFFF97316)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Modo bomba",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selectedSeconds != null) {
                                indigoAccent.copy(alpha = if (vybColors.isDark) 0.28f else 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = if (selectedSeconds != null) "Al leer · ${selectedSeconds}s" else "Sin temporizador",
                                style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedSeconds != null) {
                                    if (vybColors.isDark) Color(0xFF93C5FD) else indigoAccent
                                } else {
                                    vybColors.secondaryText
                                },
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar menú bomba",
                                tint = vybColors.secondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bomb_timer_options_row"),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        BombTimerPill(
                            label = "OFF",
                            selected = selectedSeconds == null,
                            isAccent = false,
                            onClick = { onSelectSeconds(null) },
                            testTag = "bomb_timer_off"
                        )
                    }
                    items(presets) { secs ->
                        BombTimerPill(
                            label = "${secs}s",
                            selected = selectedSeconds == secs,
                            isAccent = true,
                            onClick = { onSelectSeconds(if (selectedSeconds == secs) null else secs) },
                            testTag = "bomb_timer_${secs}s"
                        )
                    }
                    item {
                        BombTimerPill(
                            label = if (isCustomActive) "${selectedSeconds}s ✎" else "Más",
                            selected = isCustomActive,
                            isAccent = true,
                            onClick = onOpenCustomPicker,
                            testTag = "bomb_timer_custom"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BombTimerPill(
    label: String,
    selected: Boolean,
    isAccent: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val vybColors = LocalVybColors.current
    val bgColor = when {
        selected && isAccent -> Color(0xFF4F46E5)
        selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
        else -> vybColors.nestedSurface
    }
    val textColor = when {
        selected && isAccent -> Color.White
        selected -> vybColors.linkAccent
        else -> vybColors.secondaryText
    }
    val borderColor = when {
        selected && isAccent -> Color(0xFFF97316)
        selected -> MaterialTheme.colorScheme.primary
        else -> vybColors.hairlineBorder
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(0.9.dp, borderColor),
        modifier = Modifier
            .widthIn(min = 48.dp)
            .heightIn(min = 42.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.merge(VybMonoTabularStyle),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

internal fun isPeerOnlineVisible(peer: PublicUser?, isSavedContact: Boolean = true): Boolean {
    if (peer == null || peer.isOnline != true || peer.presenceVisible == false) return false
    val visibility = peer.onlineStatusVisibility
        ?.let { PrivacyVisibility.fromKey(it) }
        ?: PrivacyVisibility.EVERYONE
    return when (visibility) {
        PrivacyVisibility.EVERYONE -> true
        PrivacyVisibility.CONTACTS -> isSavedContact
        PrivacyVisibility.NOBODY -> false
    }
}

internal fun formatPeerPresenceLabel(
    peer: PublicUser?,
    isSavedContact: Boolean = true,
    nowMillis: Long = System.currentTimeMillis()
): String? {
    if (peer == null || peer.presenceVisible == false) return null
    if (isPeerOnlineVisible(peer, isSavedContact)) return "En línea"
    val lastSeenVisibility = peer.lastSeenVisibility
        ?.let { PrivacyVisibility.fromKey(it) }
        ?: PrivacyVisibility.EVERYONE
    val canShowLastSeen = when (lastSeenVisibility) {
        PrivacyVisibility.EVERYONE -> true
        PrivacyVisibility.CONTACTS -> isSavedContact
        PrivacyVisibility.NOBODY -> false
    }
    if (!canShowLastSeen) return null
    val lastSeenDate = peer.lastSeenAt?.toDate() ?: return null
    val tz = COSTA_RICA_TIME_ZONE
    val nowStart = java.util.Calendar.getInstance(tz).apply {
        timeInMillis = nowMillis
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val seenStart = java.util.Calendar.getInstance(tz).apply {
        time = lastSeenDate
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val dayDiff = ((nowStart.timeInMillis - seenStart.timeInMillis) / 86_400_000L).toInt()
    val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply { timeZone = tz }
    return when {
        dayDiff <= 0 -> "Última vez hoy a las ${timeFmt.format(lastSeenDate)}"
        dayDiff == 1 -> "Última vez ayer a las ${timeFmt.format(lastSeenDate)}"
        else -> {
            val dateFmt = SimpleDateFormat("d MMM, HH:mm", Locale.Builder().setLanguage("es").setRegion("CR").build())
                .apply { timeZone = tz }
            "Última vez ${dateFmt.format(lastSeenDate)}"
        }
    }
}

@Composable
private fun PendingMediaDraftBar(
    uri: Uri,
    isVideo: Boolean,
    isHd: Boolean = false,
    onToggleHd: () -> Unit = {},
    caption: String,
    onCaptionChange: (String) -> Unit,
    selectedBombSec: Int?,
    onSelectBombSec: (Int?) -> Unit,
    onOpenCustomBomb: () -> Unit,
    isSending: Boolean,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val presets = listOf(5, 15, 30, 60)
    val isCustomActive = selectedBombSec != null && selectedBombSec !in presets

    Dialog(
        onDismissRequest = { if (!isSending) onCancel() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            (dialogView.parent as? DialogWindowProvider)?.window?.let { window ->
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .testTag("media_draft_preview_card")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Top Floating Controls: Close + Title + HD Quality Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onCancel,
                            enabled = !isSending,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .testTag("media_draft_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cancelar adjunto",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (isVideo) "Vista previa de video" else "Vista previa",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (!isVideo) {
                        Surface(
                            onClick = { if (!isSending) onToggleHd() },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isHd) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isHd) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("media_draft_hd_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Hd,
                                    contentDescription = if (isHd) "Alta definición activada" else "Calidad estándar",
                                    tint = if (isHd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isHd) "HD activo" else "HD",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isHd) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Dominant Large Image / Video Preview Area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Vista previa antes de enviar",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isVideo) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircleFilled,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                }

                // Organized Bottom Tray: Bomb Mode Pills + Compact Single-Line Expandable Caption & Send
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 756.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            MinimalBombIcon(
                                bodyStrokeColor = if (selectedBombSec != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                sparkColor = if (selectedBombSec != null) {
                                    Color(0xFFF97316)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (selectedBombSec != null) {
                                    "Modo bomba · ${selectedBombSec}s al abrir"
                                } else {
                                    "Modo bomba"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedBombSec != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    BombTimerPill(
                                        label = "OFF",
                                        selected = selectedBombSec == null,
                                        isAccent = false,
                                        onClick = { if (!isSending) onSelectBombSec(null) },
                                        testTag = "media_draft_bomb_off"
                                    )
                                }
                                items(presets) { secs ->
                                    BombTimerPill(
                                        label = "${secs}s",
                                        selected = selectedBombSec == secs,
                                        isAccent = true,
                                        onClick = {
                                            if (!isSending) {
                                                onSelectBombSec(if (selectedBombSec == secs) null else secs)
                                            }
                                        },
                                        testTag = "media_draft_bomb_${secs}s"
                                    )
                                }
                                item {
                                    BombTimerPill(
                                        label = if (isCustomActive) "${selectedBombSec}s ✎" else "Más",
                                        selected = isCustomActive,
                                        isAccent = true,
                                        onClick = { if (!isSending) onOpenCustomBomb() },
                                        testTag = "media_draft_bomb_custom"
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = caption,
                                onValueChange = onCaptionChange,
                                placeholder = {
                                    Text(
                                        text = "Comentario opcional...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                minLines = 1,
                                maxLines = 3,
                                enabled = !isSending,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("media_draft_caption_input")
                            )

                            IconButton(
                                onClick = onSend,
                                enabled = !isSending,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(LocalVybColors.current.accentBrush)
                                    .testTag("media_draft_send_button")
                            ) {
                                if (isSending) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Enviar multimedia",
                                        tint = Color.White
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

@Composable
private fun BuzzMessageCard(
    senderName: String,
    isMine: Boolean,
    createdAt: com.google.firebase.Timestamp?,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val pulse = rememberInfiniteTransition(label = "bip_card_electric")
    val boltScale by pulse.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(380, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bip_bolt_scale"
    )
    val boltTilt by pulse.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(260),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bip_bolt_tilt"
    )
    val ringAlpha by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(720),
            repeatMode = RepeatMode.Restart
        ),
        label = "bip_ring_alpha"
    )
    val ringScale by pulse.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(720),
            repeatMode = RepeatMode.Restart
        ),
        label = "bip_ring_scale"
    )
    val bipAccent = MaterialTheme.colorScheme.primary
    val rippleTint = if (vybColors.isDark) Color.White else bipAccent
    val titleColor = MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (vybColors.isDark) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, bipAccent.copy(alpha = if (vybColors.isDark) 0.50f else 0.42f)),
        tonalElevation = if (vybColors.isDark) 0.dp else 1.dp,
        shadowElevation = if (vybColors.isDark) 0.dp else 1.dp,
        modifier = modifier
            .widthIn(max = 280.dp)
            .testTag("bip_message_card")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            alpha = ringAlpha
                        }
                ) {
                    drawCircle(
                        color = rippleTint.copy(alpha = 0.55f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = boltScale
                            scaleY = boltScale
                            rotationZ = boltTilt
                        }
                        .clip(CircleShape)
                        .background(vybColors.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "Bip",
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Column {
                Text(
                    text = if (isMine) "Enviaste un bip" else "$senderName te envió un bip",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Text(
                    text = formatMessageTime(createdAt),
                    style = VybTimestampBubbleStyle,
                    color = vybColors.secondaryText.copy(alpha = 0.70f)
                )
            }
        }
    }
}

private fun triggerMessengerBuzzVibration(context: Context) {
    runCatching {
        val timings = longArrayOf(0L, 65L, 55L, 110L, 45L, 80L)
        val amplitudes = intArrayOf(0, 175, 0, 255, 0, 190)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            val vibrator = vm?.defaultVibrator
            if (vibrator?.hasVibrator() == true) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            }
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator?.hasVibrator() == true) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            }
        }
    }
}

@Composable
private fun CustomBombSecondsDialog(
    initialSeconds: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var secondsInput by remember { mutableStateOf(initialSeconds.coerceIn(1, 3600).toString()) }
    val parsed = secondsInput.toIntOrNull()
    val valid = parsed != null && parsed in 1..3600

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MinimalBombIcon(
                    bodyStrokeColor = MaterialTheme.colorScheme.onSurface,
                    sparkColor = Color(0xFFF97316),
                    modifier = Modifier.size(22.dp)
                )
                Text("Temporizador bomba")
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Elige cuántos segundos durará el mensaje visible después de que la otra persona confirme su lectura (1 a 3600 s).",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = secondsInput,
                    onValueChange = { secondsInput = it.filter { ch -> ch.isDigit() }.take(4) },
                    label = { Text("Segundos") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let { onConfirm(it.coerceIn(1, 3600)) } },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C))
            ) {
                Text("Activar", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubbleBody(
    msg: ChatMessage,
    chat: Chat,
    isMine: Boolean,
    currentUser: PublicUser,
    groupMeta: ChatViewModel.MessageGroupingMeta,
    bombStage: VybBombVisualStage,
    remainingBombSecFloat: Float,
    readReceiptsEnabled: Boolean,
    activePlaybackKey: String?,
    playbackPositionSec: Int,
    playbackProgress: Float,
    downloadingAudioIds: Set<String>,
    downloadingDocIds: Set<String>,
    isSpotlightPreview: Boolean,
    loadFullMediaFile: suspend (String) -> File? = { null },
    onToggleAudioPlay: (ChatMessage) -> Unit,
    onSeekAudio: (ChatMessage, Float) -> Unit = { _, _ -> },
    onOpenMediaLightbox: (ChatMessage) -> Unit,
    onDoubleTapBubble: () -> Unit,
    onLongPressBubble: () -> Unit,
    onToggleBillSplitSettled: (ChatMessage) -> Unit,
    onOpenReceiptPreview: (String) -> Unit,
    onOpenDocument: (ChatMessage) -> Unit,
    onOpenLocation: (Double, Double, String) -> Unit,
    onOpenSharedContactChat: (String, String, String?) -> Unit,
    onVotePoll: (Int) -> Unit,
    unlockNowMs: Long = System.currentTimeMillis(),
    unlockUserCoords: Pair<Double, Double>? = null,
    isCheckingUnlockLocation: Boolean = false,
    isUnlockingAnimation: Boolean = false,
    isSenderQuickPreviewVisible: Boolean = false,
    onToggleSenderQuickPreview: () -> Unit = {},
    onTapLockedCapsule: () -> Unit = {},
    activeYouTubeMessageId: String? = null,
    onToggleYouTubePlay: (String?) -> Unit = {}
) {
    val vybColors = LocalVybColors.current
    when (msg.messageType) {
        "bomb_destroyed_ghost" -> Unit
        "buzz" -> {
            BuzzMessageCard(
                senderName = msg.senderName,
                isMine = isMine,
                createdAt = msg.createdAt,
                modifier = if (isSpotlightPreview) Modifier else Modifier.testTag("msg_buzz_${msg.id}")
            )
        }
        "bill_split", "sinpe" -> {
            BillSplitChatCard(
                message = msg,
                currentUserId = currentUser.userId,
                onToggleSettled = { if (!isSpotlightPreview) onToggleBillSplitSettled(msg) },
                onOpenReceiptPreview = { preview -> if (!isSpotlightPreview) onOpenReceiptPreview(preview) }
            )
        }
        "ai_summary" -> {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
                border = BorderStroke(0.75.dp, vybColors.linkAccent.copy(alpha = 0.42f)),
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val summaryTopic = ChatViewModel.resolveAiSummaryHeaderTopic(
                        aiSummaryTopic = msg.aiSummaryTopic,
                        chat = chat,
                        currentUid = currentUser.userId
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = vybColors.linkAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Resumen del chat · $summaryTopic",
                            style = MaterialTheme.typography.labelLarge,
                            color = vybColors.linkAccent
                        )
                    }
                    Text(msg.aiSummaryMain ?: msg.text, style = MaterialTheme.typography.bodyMedium)
                    msg.aiSummaryDecisions?.takeIf { it.isNotEmpty() }?.let { decs ->
                        Text("Decisiones:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        decs.forEach { d -> Text("• $d", style = MaterialTheme.typography.bodySmall) }
                    }
                    msg.aiSummaryTasks?.takeIf { it.isNotEmpty() }?.let { tasks ->
                        Text("Pendientes:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        tasks.forEach { t -> Text("• $t", style = MaterialTheme.typography.bodySmall) }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = formatMessageTime(msg.createdAt),
                            style = VybTimestampBubbleStyle,
                            color = vybColors.secondaryText.copy(alpha = 0.70f)
                        )
                    }
                }
            }
        }
        else -> {
            val isBombArmed = msg.bombDurationSec != null
            val useDarkGlassForeground = isMine || isBombArmed
            val isVisualMediaBubble = !isBombArmed &&
                msg.messageType == "media" &&
                (msg.mediaType == "image" || msg.mediaType == "video") &&
                !msg.mediaPreviewData.isNullOrBlank()
            val isHdVisualPhoto = isVisualMediaBubble &&
                msg.mediaType == "image" &&
                (msg.text.trim() == "Foto HD" || (msg.mediaPreviewData?.length ?: 0) > 155_000)
            val customMediaCaption = if (isVisualMediaBubble) {
                msg.text.trim().takeIf {
                    it.isNotBlank() && it != "Foto adjunta" && it != "Foto HD" && it != "Video adjunto"
                }
            } else null

            val bubbleShape = RoundedCornerShape(
                topStart = if (!isMine && groupMeta.isGroupedWithPrevious) 8.dp else 20.dp,
                topEnd = if (isMine && groupMeta.isGroupedWithPrevious) 8.dp else 20.dp,
                bottomStart = when {
                    isMine -> 20.dp
                    groupMeta.isGroupedWithNext -> 8.dp
                    else -> 6.dp
                },
                bottomEnd = when {
                    !isMine -> 20.dp
                    groupMeta.isGroupedWithNext -> 8.dp
                    else -> 6.dp
                }
            )

            @Composable
            fun MetaTimestampAndChecks(overPhoto: Boolean = false) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (msg.unlockConfig?.isKeyLocked() == true && msg.unlockConfig.isUnlocked) {
                        Text(
                            text = "🔓",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            modifier = if (isSpotlightPreview) Modifier else Modifier.testTag("msg_unlocked_badge_${msg.id}")
                        )
                    }
                    if (msg.editedAt != null) {
                        Text(
                            text = "Editado ·",
                            style = MaterialTheme.typography.labelSmall,
                            fontStyle = FontStyle.Italic,
                            color = if (overPhoto || useDarkGlassForeground) Color(0xFFCBD5E1).copy(alpha = 0.88f) else vybColors.secondaryText
                        )
                    }
                    Text(
                        text = formatMessageTime(msg.createdAt),
                        style = VybTimestampBubbleStyle,
                        color = when {
                            overPhoto -> Color.White.copy(alpha = 0.90f)
                            useDarkGlassForeground -> {
                                if (isBombArmed) Color(0xFFCBD5E1).copy(alpha = 0.76f)
                                else Color.White.copy(alpha = 0.70f)
                            }
                            else -> vybColors.secondaryText.copy(alpha = 0.68f)
                        }
                    )
                    if (isMine) {
                        val deliveryStatus = ChatViewModel.resolveMessageDeliveryStatus(
                            chat = chat,
                            message = msg,
                            currentUid = currentUser.userId,
                            readReceiptsEnabled = readReceiptsEnabled
                        )
                        val checkTint by animateColorAsState(
                            targetValue = when (deliveryStatus) {
                                MessageDeliveryStatus.READ ->
                                    if (isBombArmed) Color(0xFF67E8F9) else Color(0xFF38BDF8)
                                MessageDeliveryStatus.DELIVERED ->
                                    Color.White.copy(alpha = 0.78f)
                                MessageDeliveryStatus.SENT ->
                                    Color.White.copy(alpha = 0.58f)
                            },
                            animationSpec = tween(220),
                            label = "msg_read_tint"
                        )
                        Icon(
                            imageVector = if (deliveryStatus == MessageDeliveryStatus.SENT) {
                                Icons.Filled.Done
                            } else {
                                Icons.Filled.DoneAll
                            },
                            contentDescription = when (deliveryStatus) {
                                MessageDeliveryStatus.READ -> "Leído"
                                MessageDeliveryStatus.DELIVERED -> "Entregado"
                                MessageDeliveryStatus.SENT -> "Enviado"
                            },
                            tint = checkTint,
                            modifier = Modifier
                                .size(14.dp)
                                .then(if (isSpotlightPreview) Modifier else Modifier.testTag("msg_read_check_${msg.id}"))
                        )
                    }
                }
            }

            if (isVisualMediaBubble) {
                val previewData = msg.mediaPreviewData.orEmpty()
                val decodeDim = if (isHdVisualPhoto) 1080 else 720
                val cachedBmp = remember(previewData, decodeDim) {
                    BitmapMemoryCache.getCached(previewData, maxDim = decodeDim)
                }
                val previewBmp by produceState(initialValue = cachedBmp, key1 = previewData, key2 = decodeDim) {
                    value = BitmapMemoryCache.decodeDataUriCached(previewData, maxDim = decodeDim)
                }
                val aspectFloat = (msg.mediaAspectRatio ?: 1.15).toFloat().coerceIn(0.68f, 1.65f)

                val incomingSurface = if (vybColors.isDark) {
                    Color(0xFF13192A).copy(alpha = 0.96f)
                } else {
                    Color.White.copy(alpha = 0.96f)
                }
                Surface(
                    shape = bubbleShape,
                    color = if (isMine) Color.Transparent else incomingSurface,
                    border = BorderStroke(
                        width = 0.85.dp,
                        color = if (isMine) vybColors.senderBubbleBorder else vybColors.incomingBubbleBorder
                    ),
                    tonalElevation = if (isMine) 0.dp else 2.dp,
                    shadowElevation = if (isMine) 1.dp else 2.dp,
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 300.dp)
                        .animateContentSize(
                            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        )
                ) {
                    Column(
                        modifier = (if (isMine) Modifier.background(vybColors.senderBubbleBrush) else Modifier)
                            .padding(3.dp)
                    ) {
                        if (!isMine && chat.chatType == "group" && !groupMeta.isGroupedWithPrevious) {
                            Text(
                                text = msg.senderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.linkAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 4.dp, bottom = 4.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(aspectFloat)
                                .heightIn(min = 175.dp, max = 270.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .then(
                                    if (isSpotlightPreview) Modifier
                                    else Modifier.combinedClickable(
                                        onClick = { onOpenMediaLightbox(msg) },
                                        onDoubleClick = onDoubleTapBubble,
                                        onLongClick = onLongPressBubble
                                    )
                                )
                        ) {
                            val currentBmp = previewBmp
                            if (currentBmp != null) {
                                Image(
                                    bitmap = currentBmp,
                                    contentDescription = if (msg.mediaType == "video") "Video adjunto" else "Foto adjunta",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            if (msg.mediaType == "video") {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.56f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = "Reproducir video",
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            if (isHdVisualPhoto) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Black.copy(alpha = 0.58f),
                                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                        .testTag("msg_hd_badge_${msg.id}")
                                ) {
                                    Text(
                                        text = "HD",
                                        style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (customMediaCaption == null) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.54f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(7.dp)
                                ) {
                                    Box(modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)) {
                                        MetaTimestampAndChecks(overPhoto = true)
                                    }
                                }
                            }
                        }

                        if (customMediaCaption != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 10.dp, top = 7.dp, bottom = 5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = customMediaCaption,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    MetaTimestampAndChecks(overPhoto = false)
                                }
                            }
                        }
                    }
                }
            } else {
            val bubbleInnerContent: @Composable () -> Unit = {
                Column {
                    if (!isMine && chat.chatType == "group" && !groupMeta.isGroupedWithPrevious) {
                        Text(
                            text = msg.senderName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBombArmed) Color(0xFF67E8F9) else vybColors.linkAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                    }
                    when {
                        msg.messageType == "document" -> {
                            val docKey = msg.mediaId ?: msg.id
                            DocumentBubbleContent(
                                fileName = msg.documentName ?: msg.text.ifBlank { "Documento VYB" },
                                sizeBytes = msg.documentSizeBytes ?: 0L,
                                isMine = useDarkGlassForeground,
                                isLoading = docKey in downloadingDocIds,
                                onOpen = { if (!isSpotlightPreview) onOpenDocument(msg) }
                            )
                        }
                        msg.messageType == "location" -> {
                            val lat = msg.locationLat ?: 9.9281
                            val lng = msg.locationLng ?: -84.0907
                            val area = msg.locationLabel?.takeIf { it.isNotBlank() } ?: "Ubicación compartida"
                            LocationBubbleContent(
                                latitude = lat,
                                longitude = lng,
                                label = area,
                                isMine = useDarkGlassForeground,
                                onOpenMap = { if (!isSpotlightPreview) onOpenLocation(lat, lng, area) }
                            )
                        }
                        msg.messageType == "contact" -> {
                            val contactUid = msg.sharedContactUid.orEmpty()
                            val contactName = msg.sharedContactName ?: "Contacto VYB"
                            val contactUsername = msg.sharedContactUsername ?: "usuario"
                            ContactBubbleContent(
                                name = contactName,
                                username = contactUsername,
                                avatarUrl = msg.sharedContactAvatarUrl,
                                isMine = useDarkGlassForeground,
                                canOpenChat = contactUid.isNotBlank() && contactUid != currentUser.userId,
                                onOpenChat = {
                                    if (!isSpotlightPreview && contactUid.isNotBlank()) {
                                        onOpenSharedContactChat(contactUid, contactName, msg.sharedContactAvatarUrl)
                                    }
                                }
                            )
                        }
                        msg.messageType == "poll" -> {
                            PollBubbleContent(
                                question = msg.pollQuestion ?: msg.text,
                                options = msg.pollOptions.orEmpty(),
                                votes = msg.pollVotes.orEmpty(),
                                currentUid = currentUser.userId,
                                isMine = useDarkGlassForeground,
                                onVote = { idx -> if (!isSpotlightPreview) onVotePoll(idx) }
                            )
                        }
                        msg.messageType == "media" && msg.mediaType == "audio" -> {
                            val isThisPlaying = activePlaybackKey == msg.id
                            val isLoadingAudio = msg.mediaId in downloadingAudioIds
                            val totalSecs = (msg.audioDurationSec ?: 1L).toInt().coerceAtLeast(1)
                            AudioMessageContent(
                                seedKey = msg.id,
                                isMine = useDarkGlassForeground,
                                isPlaying = isThisPlaying,
                                isLoading = isLoadingAudio,
                                progress = if (isThisPlaying) playbackProgress else 0f,
                                durationLabel = if (isThisPlaying) {
                                    "${formatVoiceDuration(playbackPositionSec)} / ${formatVoiceDuration(totalSecs)}"
                                } else {
                                    formatVoiceDuration(totalSecs)
                                },
                                onTogglePlay = { if (!isSpotlightPreview) onToggleAudioPlay(msg) },
                                onSeek = { fraction -> if (!isSpotlightPreview) onSeekAudio(msg, fraction) }
                            )
                        }
                        else -> {
                            val isMediaAttachment = msg.messageType == "media" &&
                                (msg.mediaType == "image" || msg.mediaType == "video")
                            if (isMediaAttachment || !msg.mediaPreviewData.isNullOrBlank()) {
                                val previewData = msg.mediaPreviewData
                                val cachedBmp = remember(previewData) {
                                    BitmapMemoryCache.getCached(previewData, maxDim = 800, highQuality = true)
                                }
                                var fullFallbackFile by remember(msg.id, msg.mediaId) { mutableStateOf<File?>(null) }
                                var isLoadingFallback by remember(msg.id, msg.mediaId) { mutableStateOf(false) }
                                val previewBmp by produceState(initialValue = cachedBmp, key1 = previewData) {
                                    value = cachedBmp ?: BitmapMemoryCache.decodeDataUriCached(
                                        previewData,
                                        maxDim = 800,
                                        highQuality = true
                                    )
                                }
                                LaunchedEffect(msg.id, msg.mediaId, previewData, previewBmp) {
                                    if (previewBmp == null && !msg.mediaId.isNullOrBlank() && fullFallbackFile == null) {
                                        isLoadingFallback = true
                                        fullFallbackFile = loadFullMediaFile(msg.mediaId)
                                        isLoadingFallback = false
                                    }
                                }
                                val fallbackBmp by produceState(
                                    initialValue = BitmapMemoryCache.getCachedFile(fullFallbackFile, maxDim = 960, highQuality = true),
                                    key1 = fullFallbackFile
                                ) {
                                    value = BitmapMemoryCache.decodeFileCached(fullFallbackFile, maxDim = 960, highQuality = true)
                                }
                                val currentBmp = previewBmp ?: fallbackBmp
                                val aspectFloat = (msg.mediaAspectRatio ?: 1.18).toFloat().coerceIn(0.72f, 1.6f)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(aspectFloat)
                                        .heightIn(min = 148.dp, max = 230.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (useDarkGlassForeground) Color.Black.copy(alpha = 0.34f)
                                            else MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                        .then(
                                            if (isSpotlightPreview) Modifier
                                            else Modifier.combinedClickable(
                                                onClick = { onOpenMediaLightbox(msg) },
                                                onDoubleClick = onDoubleTapBubble,
                                                onLongClick = onLongPressBubble
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (currentBmp != null) {
                                        Image(
                                            bitmap = currentBmp,
                                            contentDescription = if (msg.mediaType == "video") "Video autodestruible" else "Imagen autodestruible",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (msg.mediaType == "video") {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.58f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Reproducir video",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    } else if (isLoadingFallback || !previewData.isNullOrBlank()) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = if (useDarkGlassForeground) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.BrokenImage,
                                                contentDescription = null,
                                                tint = if (useDarkGlassForeground) Color.White.copy(alpha = 0.72f) else vybColors.secondaryText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Toca para abrir imagen",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (useDarkGlassForeground) Color.White.copy(alpha = 0.85f) else vybColors.secondaryText
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                            }
                            val displayBodyText = if (isMediaAttachment) {
                                msg.text.trim().takeIf {
                                    it.isNotBlank() && it != "Foto adjunta" && it != "Foto HD" && it != "Video adjunto"
                                }.orEmpty()
                            } else {
                                msg.text
                            }
                            if (displayBodyText.isNotBlank()) {
                                val unlockCfg = msg.unlockConfig
                                when {
                                    !isMediaAttachment && unlockCfg != null && unlockCfg.isKeyLocked() -> {
                                        AnimatedContent(
                                            targetState = unlockCfg.isActiveLocked(),
                                            transitionSpec = {
                                                (fadeIn(tween(320, easing = FastOutSlowInEasing)) +
                                                    scaleIn(
                                                        initialScale = 0.96f,
                                                        animationSpec = tween(320, easing = FastOutSlowInEasing)
                                                    )) togetherWith
                                                    fadeOut(tween(220, easing = FastOutSlowInEasing))
                                            },
                                            label = "locked_to_normal_morph"
                                        ) { isLocked ->
                                            if (isLocked) {
                                                LockedMessageCapsuleContent(
                                                    messageId = msg.id,
                                                    config = unlockCfg,
                                                    isMine = isMine,
                                                    useDarkGlassForeground = useDarkGlassForeground,
                                                    nowMs = unlockNowMs,
                                                    currentUserCoords = unlockUserCoords,
                                                    isCheckingLocation = isCheckingUnlockLocation,
                                                    isUnlockingAnimation = isUnlockingAnimation,
                                                    isSenderPreviewExpanded = isSenderQuickPreviewVisible,
                                                    onToggleSenderPreview = onToggleSenderQuickPreview,
                                                    onTapCapsule = {
                                                        if (!isSpotlightPreview) onTapLockedCapsule()
                                                    },
                                                    senderPreviewTextContent = {
                                                        QuotedOrPlainMessageText(
                                                            rawText = displayBodyText,
                                                            useDarkGlassForeground = useDarkGlassForeground
                                                        )
                                                    }
                                                )
                                            } else {
                                                QuotedOrPlainMessageText(
                                                    rawText = displayBodyText,
                                                    useDarkGlassForeground = useDarkGlassForeground
                                                )
                                            }
                                        }
                                    }
                                    !isMediaAttachment && unlockCfg != null && unlockCfg.isInvisibleInk() -> {
                                        InvisibleInkTextContainer(
                                            messageId = msg.id,
                                            isMine = isMine,
                                            isSpotlightPreview = isSpotlightPreview,
                                            isSenderQuickPreviewVisible = isMine && isSenderQuickPreviewVisible
                                        ) {
                                            QuotedOrPlainMessageText(
                                                rawText = displayBodyText,
                                                useDarkGlassForeground = useDarkGlassForeground
                                            )
                                        }
                                    }
                                    else -> {
                                        val ytLink = remember(displayBodyText) {
                                            YouTubeLinkParser.extractFirst(displayBodyText)
                                        }
                                        if (ytLink != null) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (ytLink.accompanyingText.isNotBlank()) {
                                                    QuotedOrPlainMessageText(
                                                        rawText = ytLink.accompanyingText,
                                                        useDarkGlassForeground = useDarkGlassForeground
                                                    )
                                                }
                                                YouTubeInlineChatCard(
                                                    link = ytLink,
                                                    isPlaying = !isSpotlightPreview && activeYouTubeMessageId == msg.id,
                                                    isMine = useDarkGlassForeground,
                                                    onStartPlaying = {
                                                        if (!isSpotlightPreview) onToggleYouTubePlay(msg.id)
                                                    },
                                                    onStopPlaying = {
                                                        if (!isSpotlightPreview) onToggleYouTubePlay(null)
                                                    }
                                                )
                                            }
                                        } else {
                                            QuotedOrPlainMessageText(
                                                rawText = displayBodyText,
                                                useDarkGlassForeground = useDarkGlassForeground
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(if (isBombArmed) 6.dp else 5.dp))
                    Row(
                        modifier = if (isBombArmed) Modifier.fillMaxWidth() else Modifier,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isBombArmed) Arrangement.SpaceBetween else Arrangement.spacedBy(5.dp)
                    ) {
                        if (msg.bombDurationSec != null) {
                            VybBombIndicatorRow(
                                isTriggered = msg.bombTriggeredAt != null,
                                durationSec = msg.bombDurationSec,
                                remainingSecFloat = remainingBombSecFloat,
                                stage = bombStage
                            )
                        }
                        if (isMine && !isSpotlightPreview && msg.unlockConfig?.isInvisibleInk() == true) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onToggleSenderQuickPreview)
                                    .testTag("ink_sender_preview_${msg.id}")
                            ) {
                                Icon(
                                    imageVector = if (isSenderQuickPreviewVisible) {
                                        Icons.Outlined.VisibilityOff
                                    } else {
                                        Icons.Outlined.Visibility
                                    },
                                    contentDescription = if (isSenderQuickPreviewVisible) {
                                        "Ocultar vista previa"
                                    } else {
                                        "Vista previa rápida"
                                    },
                                    tint = Color.White.copy(alpha = 0.82f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        MetaTimestampAndChecks(overPhoto = false)
                    }
                }
            }

            if (isBombArmed) {
                Box(modifier = Modifier.widthIn(min = 190.dp, max = 270.dp)) {
                    bubbleInnerContent()
                }
            } else {
                val incomingTextBubbleBg = if (vybColors.isDark) {
                    Color(0xFF13192A).copy(alpha = 0.96f)
                } else {
                    Color.White.copy(alpha = 0.96f)
                }
                Surface(
                    shape = bubbleShape,
                    color = if (isMine) Color.Transparent else incomingTextBubbleBg,
                    border = when {
                        isMine -> BorderStroke(0.85.dp, vybColors.senderBubbleBorder)
                        else -> BorderStroke(1.dp, vybColors.incomingBubbleBorder)
                    },
                    tonalElevation = if (isMine) 0.dp else 2.dp,
                    shadowElevation = if (isMine) 1.5.dp else 2.5.dp,
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .animateContentSize(
                            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        )
                ) {
                    Box(
                        modifier = if (isMine) Modifier.background(vybColors.senderBubbleBrush).padding(13.dp)
                        else Modifier.padding(13.dp)
                    ) {
                        bubbleInnerContent()
                    }
                }
            }
            }
        }
    }
}

data class ParsedQuotedReply(
    val senderName: String,
    val quotedSnippet: String,
    val bodyText: String
)

fun parseQuotedReplyText(raw: String): ParsedQuotedReply? {
    if (!raw.startsWith("↩ ")) return null
    val newlineIndex = raw.indexOf('\n')
    if (newlineIndex <= 2 || newlineIndex >= raw.lastIndex) return null
    val headerLine = raw.substring(2, newlineIndex).trim()
    val body = raw.substring(newlineIndex + 1).trimStart()
    if (body.isBlank()) return null
    val colonIndex = headerLine.indexOf(':')
    if (colonIndex <= 0) return null
    val sender = headerLine.substring(0, colonIndex).trim().ifBlank { "Contacto" }
    val rawQuote = headerLine.substring(colonIndex + 1).trim()
    val snippet = rawQuote.removePrefix("\"").removeSuffix("\"").trim()
    if (snippet.isBlank()) return null
    return ParsedQuotedReply(
        senderName = sender,
        quotedSnippet = snippet,
        bodyText = body
    )
}

@Composable
private fun QuotedOrPlainMessageText(
    rawText: String,
    useDarkGlassForeground: Boolean
) {
    val vybColors = LocalVybColors.current
    val parsed = remember(rawText) { parseQuotedReplyText(rawText) }
    val primaryTextColor = if (useDarkGlassForeground) Color.White else MaterialTheme.colorScheme.onSurface

    if (parsed == null) {
        Text(
            text = rawText,
            style = MaterialTheme.typography.bodyMedium,
            color = primaryTextColor
        )
        return
    }

    val quoteBg = if (useDarkGlassForeground) {
        Color.White.copy(alpha = 0.12f)
    } else if (vybColors.isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
    }
    val quoteBorder = if (useDarkGlassForeground) {
        Color.White.copy(alpha = 0.16f)
    } else {
        vybColors.hairlineBorder.copy(alpha = 0.72f)
    }
    val barColor = if (useDarkGlassForeground) {
        Color.White.copy(alpha = 0.62f)
    } else {
        vybColors.linkAccent.copy(alpha = 0.68f)
    }
    val quoteAuthorColor = if (useDarkGlassForeground) {
        Color.White.copy(alpha = 0.76f)
    } else {
        vybColors.linkAccent.copy(alpha = 0.80f)
    }
    val quoteSnippetColor = if (useDarkGlassForeground) {
        Color.White.copy(alpha = 0.68f)
    } else {
        vybColors.secondaryText.copy(alpha = 0.82f)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag("quoted_reply_message_block")
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = quoteBg,
            border = BorderStroke(0.6.dp, quoteBorder),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.86f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(barColor)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = parsed.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = quoteAuthorColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = parsed.quotedSnippet,
                        style = MaterialTheme.typography.bodySmall,
                        color = quoteSnippetColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Text(
            text = parsed.bodyText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = primaryTextColor
        )
    }
}

@Composable
private fun DocumentBubbleContent(
    fileName: String,
    sizeBytes: Long,
    isMine: Boolean,
    isLoading: Boolean,
    onOpen: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val fg = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val sub = if (isMine) Color.White.copy(alpha = 0.82f) else vybColors.secondaryText
    val pillBg = if (isMine) Color.White.copy(alpha = 0.16f) else vybColors.nestedSurface
    val iconTint = if (isMine) Color.White else vybColors.linkAccent

    Row(
        modifier = Modifier
            .widthIn(min = 190.dp, max = 270.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(pillBg)
            .clickable(enabled = !isLoading, onClick = onOpen)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (isMine) Color.White.copy(alpha = 0.18f) else vybColors.linkAccent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = iconTint,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Description,
                    contentDescription = "Documento adjunto",
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = fileName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${if (sizeBytes > 0L) MediaUtils.formatByteSize(sizeBytes) + " · " else ""}Tocar para abrir",
                style = MaterialTheme.typography.labelSmall,
                color = sub
            )
        }
    }
}

@Composable
private fun LocationBubbleContent(
    latitude: Double,
    longitude: Double,
    label: String,
    isMine: Boolean,
    onOpenMap: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val fg = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val sub = if (isMine) Color.White.copy(alpha = 0.82f) else vybColors.secondaryText
    val pinBg = if (isMine) Color.White.copy(alpha = 0.18f) else vybColors.sinpeEmerald.copy(alpha = 0.16f)
    val pinTint = if (isMine) Color.White else vybColors.sinpeEmerald

    Column(
        modifier = Modifier
            .widthIn(min = 200.dp, max = 268.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isMine) Color.White.copy(alpha = 0.14f) else vybColors.nestedSurface)
            .clickable(onClick = onOpenMap)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(pinBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocationOn,
                    contentDescription = "Ubicación",
                    tint = pinTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = String.format(Locale.US, "%.4f, %.4f", latitude, longitude),
                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                    color = sub
                )
            }
        }
        Text(
            text = "Ver ubicación en mapa →",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isMine) Color(0xFFBAE6FD) else vybColors.linkAccent
        )
    }
}

@Composable
private fun ContactBubbleContent(
    name: String,
    username: String,
    avatarUrl: String?,
    isMine: Boolean,
    canOpenChat: Boolean,
    onOpenChat: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val fg = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val sub = if (isMine) Color.White.copy(alpha = 0.82f) else vybColors.secondaryText

    Column(
        modifier = Modifier
            .widthIn(min = 200.dp, max = 268.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isMine) Color.White.copy(alpha = 0.14f) else vybColors.nestedSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            VybAvatar(avatarUrl = avatarUrl, displayName = name, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "@$username",
                    style = MaterialTheme.typography.labelSmall,
                    color = sub,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (canOpenChat) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isMine) Color.White.copy(alpha = 0.22f) else vybColors.linkAccent.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenChat)
            ) {
                Text(
                    text = "Enviar mensaje",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isMine) Color.White else vybColors.linkAccent,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun PollBubbleContent(
    question: String,
    options: List<String>,
    votes: Map<String, List<String>>,
    currentUid: String,
    isMine: Boolean,
    onVote: (Int) -> Unit
) {
    val vybColors = LocalVybColors.current
    val fg = if (isMine) Color.White else MaterialTheme.colorScheme.onSurface
    val sub = if (isMine) Color.White.copy(alpha = 0.8f) else vybColors.secondaryText
    val totalVotes = votes.values.sumOf { it.size }.coerceAtLeast(0)

    Column(
        modifier = Modifier.widthIn(min = 215.dp, max = 272.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Poll,
                contentDescription = null,
                tint = if (isMine) Color(0xFFBAE6FD) else vybColors.linkAccent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Encuesta",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isMine) Color(0xFFBAE6FD) else vybColors.linkAccent
            )
        }
        Text(
            text = question,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = fg
        )
        options.forEachIndexed { idx, optionLabel ->
            val optionVoters = votes[idx.toString()].orEmpty()
            val votedByMe = currentUid in optionVoters
            val pct = if (totalVotes > 0) optionVoters.size.toFloat() / totalVotes.toFloat() else 0f
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isMine) Color.White.copy(alpha = if (votedByMe) 0.24f else 0.13f)
                else if (votedByMe) vybColors.linkAccent.copy(alpha = 0.15f) else vybColors.nestedSurface,
                border = BorderStroke(
                    width = if (votedByMe) 1.15.dp else 0.75.dp,
                    color = when {
                        votedByMe && isMine -> Color(0xFF38BDF8)
                        votedByMe -> vybColors.linkAccent
                        isMine -> Color.White.copy(alpha = 0.26f)
                        else -> vybColors.hairlineBorder
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onVote(idx) }
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (votedByMe) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Tu voto",
                                    tint = if (isMine) Color(0xFF38BDF8) else vybColors.linkAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = optionLabel,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = if (votedByMe) FontWeight.Bold else FontWeight.Medium,
                                color = fg
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${optionVoters.size}",
                            style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                            color = sub
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = if (isMine) Color(0xFF38BDF8) else vybColors.linkAccent,
                        trackColor = if (isMine) Color.White.copy(alpha = 0.18f) else vybColors.hairlineBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }
        Text(
            text = if (totalVotes == 1) "1 voto" else "$totalVotes votos",
            style = MaterialTheme.typography.labelSmall,
            color = sub
        )
    }
}

@Composable
private fun SpotlightQuickActionsCard(
    message: ChatMessage,
    canDeleteForEveryone: Boolean,
    canCopyText: Boolean,
    onReply: () -> Unit,
    onCopy: () -> Unit,
    onDeleteForMe: () -> Unit,
    onRequestDeleteForEveryone: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = Modifier
            .widthIn(min = 240.dp, max = 300.dp)
            .testTag("message_floating_menu")
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            FloatingMenuActionRow(
                icon = Icons.AutoMirrored.Filled.Reply,
                title = "Responder",
                subtitle = null,
                tint = MaterialTheme.colorScheme.primary,
                testTag = "menu_action_reply",
                onClick = onReply
            )
            if (canCopyText) {
                FloatingMenuActionRow(
                    icon = Icons.Filled.ContentCopy,
                    title = "Copiar texto",
                    subtitle = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    testTag = "menu_action_copy",
                    onClick = onCopy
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
private fun FloatingMenuActionRow(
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
private fun AttachmentOptionsSheet(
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

                // Modern Dark Navy 8-card grid (3 + 3 + 2 balanced)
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

                // Recent VYB files section with content-type filters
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
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .then(
                                    if (selected) {
                                        Modifier.background(vybColors.accentBrush)
                                    } else {
                                        Modifier
                                            .background(vybColors.tileSurface)
                                            .border(
                                                width = 0.8.dp,
                                                color = vybColors.hairlineBorder,
                                                shape = RoundedCornerShape(999.dp)
                                            )
                                    }
                                )
                                .clickable { mediaFilter = f }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("recent_filter_${f.name.lowercase()}")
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

                if (recentItems.isEmpty()) {
                    Surface(
                        onClick = {
                            when (mediaFilter) {
                                RecentMediaFilter.AUDIO -> onPickMusic()
                                RecentMediaFilter.DOCS -> onPickDocument()
                                else -> onOpenSystemGallery()
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = vybColors.tileSurface,
                        border = BorderStroke(0.8.dp, vybColors.hairlineBorder),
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
                                    shape = RoundedCornerShape(16.dp),
                                    color = vybColors.tileSurface,
                                    border = BorderStroke(0.8.dp, vybColors.hairlineBorder),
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
private fun AttachmentTileButton(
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
        color = vybColors.tileSurface,
        border = BorderStroke(
            width = 0.85.dp,
            color = if (vybColors.isDark) {
                vybColors.hairlineBorder.copy(alpha = if (enabled) 0.90f else 0.40f)
            } else {
                vybColors.hairlineBorder
            }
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
private fun ContactShareDialog(
    contacts: List<SavedContact>,
    onSelectContact: (SavedContact) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = vybColors.sheetSurface,
        tonalElevation = 0.dp,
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
private fun PollCreateDialog(
    onCreatePoll: (question: String, options: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var question by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(listOf("", "")) }
    val validOptions = options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    val isValid = question.trim().isNotBlank() && validOptions.size >= 2

    AlertDialog(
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
private fun AudioMessageContent(
    seedKey: String,
    isMine: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    progress: Float,
    durationLabel: String,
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

    Row(
        modifier = Modifier.widthIn(min = 212.dp, max = 264.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onTogglePlay,
            enabled = !isLoading,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(pillColor)
                .testTag("voice_play_button_$seedKey")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    color = iconTint,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar nota de voz" else "Reproducir nota de voz",
                    tint = iconTint
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            VoiceNoteWaveform(
                seedKey = seedKey,
                progress = progress,
                isPlaying = isPlaying,
                activeBarColor = iconTint,
                inactiveBarColor = inactiveWaveColor,
                onSeek = onSeek,
                barCount = 30,
                touchHeight = 48.dp,
                visualHeight = 26.dp,
                enabled = !isLoading,
                modifier = Modifier.testTag("voice_waveform_$seedKey")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = null,
                        tint = iconTint.copy(alpha = 0.88f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Nota de voz",
                        style = MaterialTheme.typography.labelSmall,
                        color = contentTint.copy(alpha = 0.9f),
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = durationLabel,
                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                    color = subTint
                )
            }
        }
    }
}

