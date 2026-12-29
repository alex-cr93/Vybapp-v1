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
import androidx.compose.material.icons.automirrored.filled.Forward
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
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import com.example.core.GiphyRepository
import com.example.core.StickerCreatorEngine
import com.example.ui.components.ActiveComposeUnlockModeBar
import com.example.ui.components.ChatInChatSearchBar
import com.example.ui.components.ChatMediaGallerySheet
import com.example.ui.components.ChatUnicodeEmojiPanel
import com.example.ui.components.ForwardMessageSheet
import com.example.ui.components.LiveTypingIndicatorRow
import com.example.ui.components.LockUnlockAnimatorView
import com.example.ui.components.LockedMessageCapsuleContent
import com.example.ui.components.StickerCreatorDialog
import com.example.ui.components.VybMultimediaTab
import com.example.ui.components.deleteLastGraphemeCluster
import com.example.ui.components.LockedMessageConfigSheet
import com.example.ui.components.SendLongPressFirstTimeTooltip
import com.example.ui.components.SendLongPressQuickMenu
import com.example.ui.components.VybEmojiPickerPanel
import com.example.ui.components.VybLiquidGlassMenu
import com.example.ui.components.buildHighlightedSearchAnnotatedString
import com.example.ui.components.computeSpotlightVerticalPlacement
import com.example.ui.components.findInChatSearchMatchIndices
import com.example.ui.components.VybGlassAlertDialog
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
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.lerp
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
import com.example.core.PcmVoiceRecorderSession
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import com.example.core.PreferencesStore
import com.example.core.VoiceEffectId
import com.example.core.VoiceModulatorEngine
import com.example.core.VoicePlaybackManager
import com.example.core.formatVoiceDuration
import com.example.core.nextVoicePlaybackSpeed
import com.example.reactions.ReactionBadgesView
import com.example.reactions.ReactionCatalog
import com.example.reactions.ReactionFirestoreHelper
import com.example.reactions.ReactionFloatingBarController
import com.example.data.model.AiModelChoice
import com.example.data.model.AiTargetLanguage
import com.example.data.model.AiTranslationResult
import com.example.data.model.AiVoiceTranscription
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.DisappearingDurationOption
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SavedContact
import com.example.data.model.Story
import com.example.data.model.StructuredChatSummary
import com.example.data.model.UiState
import com.example.data.model.VybNote
import com.example.ui.components.ArchivedChatsBannerRow
import com.example.ui.components.COSTA_RICA_TIME_ZONE
import com.example.ui.components.CallLogEventCard
import com.example.ui.components.ChatFoldersStrip
import com.example.ui.components.ChatListShimmerSkeleton
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.ChatWallpaperPattern
import com.example.ui.components.ChatWallpaperPickerSheet
import com.example.ui.components.CreateChatFolderSheet
import com.example.ui.components.DisappearingMessagesSheet
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GroupControlsSheet
import com.example.ui.components.InlineAiTranslationCard
import com.example.ui.components.InlineVoiceTranscriptionCard
import com.example.ui.components.PinnedMessageBanner
import com.example.ui.components.StarredMessagesSheet
import com.example.ui.components.StructuredReplyQuoteCard
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.resolveVisibleUserStatus
import com.example.ui.components.VoiceEffectFloatingGlassMenu
import com.example.ui.components.VoiceEffectWavesButton
import com.example.ui.components.VoiceNoteWaveform
import com.example.ui.components.VybAiCopilotSheet
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybBombIndicatorRow
import com.example.ui.components.VybBombMessageContainer
import com.example.ui.components.VybBombVisualStage
import com.example.ui.components.VybLogoBadge
import com.example.ui.components.LockedChatsVaultBanner
import com.example.ui.components.VybAppLockOverlay
import com.example.ui.components.VybPinSetupSheet
import com.example.ui.components.VybSafetyCodeDialog
import com.example.ui.components.VybMusicShareBottomSheet
import com.example.ui.components.VybNoteComposerSheet
import com.example.ui.components.VybNoteDetailSheet
import com.example.ui.components.VybNotesStrip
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
import com.example.ui.viewmodel.SpectrumViewModel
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
    spectrumViewModel: SpectrumViewModel,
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
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    scrollToTopTick: Int = 0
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

    val persistedChatListState = rememberLazyListState()
    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0 &&
            (persistedChatListState.firstVisibleItemIndex > 0 || persistedChatListState.firstVisibleItemScrollOffset > 0)
        ) {
            persistedChatListState.animateScrollToItem(0)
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
                    isMediumScreen = false,
                    isExpandedScreen = true,
                    listState = persistedChatListState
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
                        blockedUids = blockedUids,
                        onBlockUser = onBlockUser,
                        onUnblockUser = onUnblockUser,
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
                    blockedUids = blockedUids,
                    onBlockUser = onBlockUser,
                    onUnblockUser = onUnblockUser,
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
                onVotePoll = { story, optIdx ->
                    feedViewModel.voteStoryPoll(story, optIdx)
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
            spectrumViewModel = spectrumViewModel,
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
    isExpandedScreen: Boolean = false,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context) }
    val pinnedChatIds by prefsStore.pinnedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val mutedChatIds by prefsStore.mutedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val archivedChatIds by prefsStore.archivedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val lockedChatIds by prefsStore.lockedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val hasConfiguredPin by prefsStore.hasConfiguredAppLockPin.collectAsStateWithLifecycle(initialValue = false)
    val biometricUnlockEnabled by prefsStore.biometricUnlockEnabled.collectAsStateWithLifecycle(initialValue = true)
    val appLockTimeoutSec by prefsStore.appLockTimeoutSec.collectAsStateWithLifecycle(initialValue = 0L)
    val pinFailedAttempts by prefsStore.pinFailedAttempts.collectAsStateWithLifecycle(initialValue = 0)
    val pinLockoutUntilMs by prefsStore.pinLockoutUntilMs.collectAsStateWithLifecycle(initialValue = 0L)
    val chatFolders by prefsStore.chatFolders.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeVybNotes by chatViewModel.activeVybNotes.collectAsStateWithLifecycle()
    val vybColors = LocalVybColors.current
    val haptic = LocalHapticFeedback.current
    val chatsState by chatViewModel.filteredChatsState.collectAsStateWithLifecycle()
    val searchQuery by chatViewModel.chatSearch.collectAsStateWithLifecycle()
    val chatFilter by chatViewModel.chatFilter.collectAsStateWithLifecycle()
    val contacts by chatViewModel.contactsState.collectAsStateWithLifecycle()
    val peerProfiles by chatViewModel.peerProfiles.collectAsStateWithLifecycle()

    var showContactsSheet by remember { mutableStateOf(false) }
    var showingArchived by remember { mutableStateOf(false) }
    var showingLockedVault by remember { mutableStateOf(false) }
    var showVaultUnlockGate by remember { mutableStateOf(false) }
    var vaultUnlockError by remember { mutableStateOf<String?>(null) }
    var pendingLockChatId by remember { mutableStateOf<String?>(null) }
    var showQuickPinSetupForVault by remember { mutableStateOf(false) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showCreateFolderSheet by remember { mutableStateOf(false) }
    var ownNoteComposerInitial by remember { mutableStateOf<VybNote?>(null) }
    var showOwnNoteComposer by remember { mutableStateOf(false) }
    var selectedContactNote by remember { mutableStateOf<VybNote?>(null) }
    var contextMenuChat by remember { mutableStateOf<Chat?>(null) }
    var blockTargetChat by remember { mutableStateOf<Chat?>(null) }
    var deleteDirectConfirmChat by remember { mutableStateOf<Chat?>(null) }
    var leaveGroupConfirmChat by remember { mutableStateOf<Chat?>(null) }
    var deleteGroupConfirmChat by remember { mutableStateOf<Chat?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Header dynamically synchronized with Light / AMOLED mode and active global theme
        val headerBgBrush = if (vybColors.hasCustomBackground) {
            vybColors.customHeaderScrimBrush
        } else {
            vybColors.headerSurfaceBrush
        }
        val headerTitleColor = MaterialTheme.colorScheme.onBackground
        val headerSubtitleColor = vybColors.secondaryText
        val searchBgColor = vybColors.glassSurface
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
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp)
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
                            .clip(CircleShape)
                            .background(searchBgColor)
                            .border(
                                width = 1.dp,
                                brush = vybColors.glassBorderBrush,
                                shape = CircleShape
                            )
                            .testTag("chats_contacts_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Contacts,
                            contentDescription = "Contactos y grupos",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                // Sleek translucent glass search bar
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = searchBgColor,
                    border = BorderStroke(1.dp, vybColors.glassBorderBrush),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = searchIconColor,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 12.dp),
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
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Limpiar búsqueda",
                                    tint = searchIconColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Quick translucent glass filter chips (Todos / No leídos / Grupos)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val quickFilters = listOf(ChatFilter.ALL, ChatFilter.UNREAD, ChatFilter.GROUP)
                    quickFilters.forEach { filterOption ->
                        val isSelected = chatFilter == filterOption
                        val chipShape = RoundedCornerShape(999.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { chatViewModel.setChatFilter(filterOption) }
                                .testTag("chats_filter_${filterOption.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(chipShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier.background(vybColors.accentBrush)
                                        } else {
                                            Modifier
                                                .background(vybColors.glassPillSurface)
                                                .border(0.85.dp, vybColors.glassBorderBrush, chipShape)
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = filterOption.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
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

        val listChatsSnapshot = (chatsState as? UiState.Success)?.data.orEmpty()
        val anyChatListTyping = remember(listChatsSnapshot, currentUser.userId) {
            listChatsSnapshot.any { c ->
                c.typingStatus.any { (uid, st) ->
                    uid != currentUser.userId && (st == "typing" || st == "recording")
                }
            }
        }
        var chatListTypingNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(anyChatListTyping, listChatsSnapshot) {
            chatListTypingNowMs = System.currentTimeMillis()
            while (anyChatListTyping) {
                delay(3_000L)
                chatListTypingNowMs = System.currentTimeMillis()
            }
        }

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
                start = 14.dp,
                end = 14.dp,
                top = 10.dp,
                bottom = 156.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "vyb_notes_strip_item") {
                VybNotesStrip(
                    currentUser = currentUser,
                    notes = activeVybNotes,
                    onClickOwnNote = { existing ->
                        ownNoteComposerInitial = existing
                        showOwnNoteComposer = true
                    },
                    onClickContactNote = { note ->
                        selectedContactNote = note
                    }
                )
            }
            item(key = "chat_folders_strip_item") {
                ChatFoldersStrip(
                    folders = chatFolders,
                    selectedFolderId = selectedFolderId,
                    onSelectFolder = { selectedFolderId = it },
                    onCreateFolderClick = { showCreateFolderSheet = true }
                )
            }
            when (val state = chatsState) {
                    UiState.Loading -> {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                ChatListShimmerSkeleton()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                EmptyStateView(
                                    title = "Error al cargar chats",
                                    subtitle = state.message
                                )
                            }
                        }
                    }
                    is UiState.Success -> {
                        val lockedCountInState = state.data.count { it.id in lockedChatIds }
                        if (lockedCountInState > 0 || showingLockedVault) {
                            item(key = "locked_vault_banner_item") {
                                LockedChatsVaultBanner(
                                    lockedCount = lockedCountInState,
                                    isVaultUnlocked = showingLockedVault,
                                    onToggleVault = {
                                        if (showingLockedVault) {
                                            showingLockedVault = false
                                        } else if (hasConfiguredPin) {
                                            vaultUnlockError = null
                                            showVaultUnlockGate = true
                                        } else {
                                            showingLockedVault = true
                                        }
                                    }
                                )
                            }
                        }
                        val archivedCountInState = state.data.count { it.id in archivedChatIds && it.id !in lockedChatIds }
                        if (!showingLockedVault && (archivedCountInState > 0 || showingArchived)) {
                            item(key = "archived_banner_item") {
                                ArchivedChatsBannerRow(
                                    archivedCount = archivedCountInState,
                                    showingArchived = showingArchived,
                                    onToggleShowArchived = { showingArchived = !showingArchived }
                                )
                            }
                        }
                        val activeFolder = chatFolders.firstOrNull { it.id == selectedFolderId }
                        val scopedChats = state.data.filter { chat ->
                            if (showingLockedVault) {
                                chat.id in lockedChatIds
                            } else {
                                val notLocked = chat.id !in lockedChatIds
                                val matchesArchive = if (showingArchived) {
                                    chat.id in archivedChatIds
                                } else {
                                    chat.id !in archivedChatIds
                                }
                                val matchesFolder = activeFolder == null || chat.id in activeFolder.chatIds
                                notLocked && matchesArchive && matchesFolder
                            }
                        }
                        if (scopedChats.isEmpty()) {
                            item {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    EmptyStateView(
                                        title = when {
                                            showingLockedVault -> "No tienes chats protegidos"
                                            showingArchived -> "No tienes chats archivados"
                                            activeFolder != null -> "Carpeta \"${activeFolder.name}\" vacía"
                                            searchQuery.isNotBlank() -> "Sin coincidencias"
                                            else -> "Aún no tienes chats activos"
                                        },
                                        subtitle = when {
                                            showingLockedVault -> "Mantén presionado cualquier chat para ocultarlo en tu bóveda con PIN o huella."
                                            showingArchived -> "Mantén presionado cualquier chat para archivarlo y mantener tu bandeja limpia."
                                            activeFolder != null -> "Agrega conversaciones a esta carpeta o toca el chip para ver todos tus chats."
                                            searchQuery.isNotBlank() -> "No encontramos chats con \"$searchQuery\" por nombre, @usuario o texto."
                                            else -> "Busca a tus amigos por @usuario o número +506 para chatear al instante."
                                        },
                                        illustration = EmptyIllustrationKind.CHATS,
                                        actionLabel = if (searchQuery.isNotBlank() || showingArchived || showingLockedVault || activeFolder != null) null else "Buscar contactos",
                                        onAction = if (searchQuery.isNotBlank() || showingArchived || showingLockedVault || activeFolder != null) null else {
                                            { showContactsSheet = true }
                                        }
                                    )
                                }
                            }
                        } else {
                            val orderedChats = scopedChats.sortedByDescending { it.id in pinnedChatIds }
                            itemsIndexed(
                                items = orderedChats,
                                key = { _, chat -> chat.id },
                                contentType = { _, chat -> chat.chatType }
                            ) { index, chat ->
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

                                val baseCardColor = MaterialTheme.colorScheme.surface
                                val cardBgColor = if (isSelected) {
                                    lerp(
                                        baseCardColor,
                                        MaterialTheme.colorScheme.primary,
                                        if (vybColors.isDark) 0.16f else 0.10f
                                    )
                                } else {
                                    baseCardColor
                                }
                                val cardBorderColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(
                                        alpha = if (vybColors.isDark) 0.65f else 0.72f
                                    )
                                }
                                val cardShape = RoundedCornerShape(20.dp)

                                Surface(
                                    shape = cardShape,
                                    color = cardBgColor,
                                    tonalElevation = 0.dp,
                                    shadowElevation = if (vybColors.isDark) 0.dp else 1.dp,
                                    border = BorderStroke(0.85.dp, cardBorderColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(cardShape)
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val peerHasActiveStory = peerUid != null && peerUid in activeStoryAuthorIds
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(52.dp)
                                        ) {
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
                                            if (chat.chatType == "direct" && isPeerOnline) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(13.dp)
                                                        .clip(CircleShape)
                                                        .background(vybColors.sageGreen)
                                                        .border(
                                                            width = 2.dp,
                                                            color = cardBgColor,
                                                            shape = CircleShape
                                                        )
                                                        .testTag("chat_list_online_dot_${chat.id}")
                                                )
                                            }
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
                                                val activeRowTyping = ChatViewModel.resolveActiveTypingIndicator(
                                                    chat = chat,
                                                    currentUid = currentUser.userId,
                                                    nowMillis = chatListTypingNowMs
                                                )
                                                Text(
                                                    text = activeRowTyping?.label ?: visibleLastMessage.ifBlank { "Sin mensajes todavía" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = when {
                                                        activeRowTyping != null -> MaterialTheme.colorScheme.primary
                                                        unread > 0L -> MaterialTheme.colorScheme.onSurface
                                                        else -> vybColors.secondaryText
                                                    },
                                                    fontWeight = if (activeRowTyping != null || unread > 0L) FontWeight.SemiBold else FontWeight.Normal,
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

        FloatingActionButton(
            onClick = { showContactsSheet = true },
            shape = RoundedCornerShape(18.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = if (vybColors.isDark) 6.dp else 4.dp,
                pressedElevation = 10.dp
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    end = 18.dp,
                    bottom = if (isExpandedScreen) 24.dp else 94.dp
                )
                .size(56.dp)
                .testTag("chats_new_chat_fab")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(vybColors.accentBrush),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AddComment,
                    contentDescription = "Nuevo chat",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }

    if (showContactsSheet) {
        ContactsAndGroupSheet(
            chatViewModel = chatViewModel,
            currentUser = currentUser,
            contacts = contacts,
            blockedUids = blockedUids,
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
            isArchived = targetChat.id in archivedChatIds,
            isLocked = targetChat.id in lockedChatIds,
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
                    val updatedMuted = prefsStore.getMutedChatIds()
                    chatViewModel.syncMutedChatIds(updatedMuted)
                    Toast.makeText(
                        context,
                        if (muted) "Conversación silenciada" else "Notificaciones activadas",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onToggleArchive = {
                scope.launch {
                    val archived = prefsStore.toggleArchivedChat(targetChat.id)
                    val updatedArchived = prefsStore.getArchivedChatIds()
                    chatViewModel.syncArchivedChatIds(updatedArchived)
                    Toast.makeText(
                        context,
                        if (archived) "Conversación archivada" else "Conversación desarchivada",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onToggleLock = {
                val alreadyLocked = targetChat.id in lockedChatIds
                if (!alreadyLocked && !hasConfiguredPin) {
                    pendingLockChatId = targetChat.id
                    showQuickPinSetupForVault = true
                } else {
                    scope.launch {
                        val nowLocked = prefsStore.toggleLockedChat(targetChat.id)
                        val updatedLocked = prefsStore.getLockedChatIds()
                        chatViewModel.syncLockedChatIds(updatedLocked)
                        if (!nowLocked && updatedLocked.isEmpty()) {
                            showingLockedVault = false
                        }
                        Toast.makeText(
                            context,
                            if (nowLocked) "Chat protegido en tu bóveda" else "Chat movido a tu bandeja principal",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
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

    if (showQuickPinSetupForVault) {
        VybPinSetupSheet(
            isAppLockCurrentlyEnabled = false,
            currentBiometricEnabled = biometricUnlockEnabled,
            currentTimeoutSec = appLockTimeoutSec,
            onSavePin = { pin, bioEnabled, timeoutSec ->
                val targetId = pendingLockChatId
                scope.launch {
                    prefsStore.setAppLockPin(pin, enableBiometrics = bioEnabled)
                    prefsStore.setAppLockTimeoutSec(timeoutSec)
                    if (!targetId.isNullOrBlank()) {
                        if (targetId !in prefsStore.getLockedChatIds()) {
                            prefsStore.toggleLockedChat(targetId)
                        }
                        chatViewModel.syncLockedChatIds(prefsStore.getLockedChatIds())
                    }
                    pendingLockChatId = null
                    showQuickPinSetupForVault = false
                    Toast.makeText(context, "PIN creado y chat protegido en la bóveda", Toast.LENGTH_SHORT).show()
                }
            },
            onDisableAppLock = {
                pendingLockChatId = null
                showQuickPinSetupForVault = false
            },
            onDismiss = {
                pendingLockChatId = null
                showQuickPinSetupForVault = false
            }
        )
    }

    if (showVaultUnlockGate) {
        VybAppLockOverlay(
            title = "Chats protegidos",
            subtitle = "Confirma tu identidad para abrir tu bóveda privada",
            biometricEnabled = biometricUnlockEnabled,
            lockoutUntilMs = pinLockoutUntilMs,
            failedAttempts = pinFailedAttempts,
            errorMessage = vaultUnlockError,
            onSubmitPin = { pin ->
                scope.launch {
                    val ok = prefsStore.verifyAppLockPin(pin)
                    if (ok) {
                        prefsStore.resetPinFailures()
                        vaultUnlockError = null
                        showVaultUnlockGate = false
                        showingLockedVault = true
                    } else {
                        val (attempts, _) = prefsStore.recordPinFailure()
                        vaultUnlockError = "PIN incorrecto (intento $attempts)."
                    }
                }
            },
            onBiometricAuthenticated = {
                scope.launch { prefsStore.resetPinFailures() }
                vaultUnlockError = null
                showVaultUnlockGate = false
                showingLockedVault = true
            },
            onCancel = {
                vaultUnlockError = null
                showVaultUnlockGate = false
            }
        )
    }

    if (showOwnNoteComposer) {
        VybNoteComposerSheet(
            existingNote = ownNoteComposerInitial,
            onDismiss = { showOwnNoteComposer = false },
            onPublish = { noteText, moodEmoji, musicTrack ->
                chatViewModel.publishVybNote(
                    author = currentUser,
                    text = noteText,
                    moodEmoji = moodEmoji,
                    musicTrackLabel = musicTrack
                )
            },
            onDelete = {
                chatViewModel.deleteOwnVybNote()
            }
        )
    }

    selectedContactNote?.let { note ->
        VybNoteDetailSheet(
            note = note,
            currentUserId = currentUser.userId,
            onDismiss = { selectedContactNote = null },
            onReact = { reactionKey ->
                chatViewModel.toggleVybNoteReaction(note, reactionKey)
            },
            onSendDirectReply = { replyText ->
                val targetUid = note.userId.ifBlank { note.id }
                chatViewModel.startDirectChat(
                    currentUser = currentUser,
                    peerUid = targetUid,
                    peerName = note.authorName,
                    peerAvatar = note.authorAvatarUrl,
                    initialMessage = replyText
                )
            }
        )
    }

    if (showCreateFolderSheet) {
        val chatChoices = ((chatsState as? UiState.Success)?.data ?: emptyList()).map { c ->
            c.id to ChatViewModel.resolveChatDisplayTitle(c, currentUser.userId)
        }
        CreateChatFolderSheet(
            availableChats = chatChoices,
            onDismiss = { showCreateFolderSheet = false },
            onSaveFolder = { folder ->
                scope.launch {
                    prefsStore.saveChatFolder(folder)
                    Toast.makeText(context, "Carpeta \"${folder.name}\" creada", Toast.LENGTH_SHORT).show()
                }
            }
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

private enum class VoiceDraftStage {
    IDLE,
    RECORDING,
    PREVIEW
}

private enum class SpotlightMode {
    REACTION,
    MENU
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

internal fun shouldShowScrollToBottomButton(
    totalItemsCount: Int,
    lastVisibleItemIndex: Int?,
    visibleMessagesCount: Int
): Boolean {
    if (visibleMessagesCount <= 0 || totalItemsCount <= 1) return false
    val lastVisible = lastVisibleItemIndex ?: return false
    return lastVisible < totalItemsCount - 3
}

internal fun countNewIncomingMessagesWhileScrolledUp(
    previousLastMessageId: String?,
    currentMessages: List<ChatMessage>,
    currentUserId: String,
    isNearBottom: Boolean
): Int {
    if (isNearBottom || previousLastMessageId.isNullOrBlank() || currentMessages.isEmpty()) return 0
    val prevIndex = currentMessages.indexOfLast { it.id == previousLastMessageId }
    if (prevIndex < 0 || prevIndex >= currentMessages.lastIndex) return 0
    var count = 0
    for (i in (prevIndex + 1) until currentMessages.size) {
        val msg = currentMessages[i]
        if (msg.senderId != currentUserId && msg.deletedForEveryone != true) {
            count++
        }
    }
    return count
}

internal fun formatScrollToBottomBadgeCount(unreadCount: Int): String? = when {
    unreadCount <= 0 -> null
    unreadCount > 99 -> "99+"
    else -> unreadCount.toString()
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
    blockedUids: List<String> = emptyList(),
    onBlockUser: (uid: String, displayName: String) -> Unit = { _, _ -> },
    onUnblockUser: (uid: String) -> Unit = {},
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
    val isPeerBlocked = chat.chatType == "direct" && peerUid != null && peerUid in blockedUids
    val isPeerInSavedAgenda = remember(chat.chatType, peerUid, savedContacts) {
        chat.chatType == "direct" && peerUid != null && savedContacts.any { it.contactUid == peerUid }
    }
    val showUnknownSenderBanner = chat.chatType == "direct" &&
        peerUid != null &&
        !isPeerBlocked &&
        !isPeerInSavedAgenda

    val roomPrefsStore = remember(context) { PreferencesStore(context) }
    val hiddenMessageIds by roomPrefsStore.hiddenMessageIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val voicePlaybackSpeed by roomPrefsStore.voicePlaybackSpeed.collectAsStateWithLifecycle(initialValue = 1.0f)
    val selectedEffect by roomPrefsStore.selectedVoiceEffect.collectAsStateWithLifecycle(initialValue = VoiceEffectId.ORIGINAL)
    val recentEmojis by roomPrefsStore.recentEmojis.collectAsStateWithLifecycle(initialValue = emptyList())
    val customStickers by roomPrefsStore.customStickers.collectAsStateWithLifecycle(initialValue = emptyList())
    val giphyRepository = remember { GiphyRepository() }
    val starredMessages by chatViewModel.starredMessages.collectAsStateWithLifecycle()
    val starredMessageIds by chatViewModel.starredMessageIds.collectAsStateWithLifecycle()
    val chatStarredMessages = remember(starredMessages, chat.id) {
        starredMessages.filter { it.chatId == chat.id }
    }

    var messageDraft by remember { mutableStateOf("") }
    val messageFieldState = rememberTextFieldState()
    LaunchedEffect(messageFieldState) {
        snapshotFlow { messageFieldState.text.toString() }.collect { currentText ->
            if (messageDraft != currentText) {
                messageDraft = currentText
            }
        }
    }
    LaunchedEffect(messageDraft) {
        if (messageFieldState.text.toString() != messageDraft) {
            messageFieldState.setTextAndPlaceCursorAtEnd(messageDraft)
        }
    }
    var selectedBombSec by remember { mutableStateOf<Int?>(null) }
    var showBombTimerPicker by remember { mutableStateOf(false) }
    var showCustomBombDialog by remember { mutableStateOf(false) }
    var showEmojiPanel by remember(chat.id) { mutableStateOf(false) }
    var activeMultimediaTab by remember(chat.id) { mutableStateOf(VybMultimediaTab.EMOJIS) }
    val chatInputFocusRequester = remember { FocusRequester() }
    var pendingStickerCreatorUri by remember { mutableStateOf<Uri?>(null) }
    var activeSoundStickerMsgId by remember(chat.id) { mutableStateOf<String?>(null) }
    val stickerMediaPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingStickerCreatorUri = uri
        }
    }
    var isInputFocused by remember(chat.id) { mutableStateOf(false) }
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
    val allChatsState by chatViewModel.rawChatsState.collectAsStateWithLifecycle()
    var showChatOptionsMenu by remember { mutableStateOf(false) }
    var isInChatSearchOpen by remember(chat.id) { mutableStateOf(false) }
    var inChatSearchQuery by remember(chat.id) { mutableStateOf("") }
    var currentSearchMatchCursor by remember(chat.id) { mutableIntStateOf(0) }
    var showMediaGallerySheet by remember(chat.id) { mutableStateOf(false) }
    var showStarredMessagesSheet by remember(chat.id) { mutableStateOf(false) }
    var forwardingMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var isForwardingMessage by remember(chat.id) { mutableStateOf(false) }
    var showChatWallpaperSheet by remember { mutableStateOf(false) }
    var showDeleteChatDialog by remember { mutableStateOf(false) }
    var showBlockPeerConfirmDialog by remember(chat.id) { mutableStateOf(false) }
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
    val assistantUiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
    var showDisappearingSheet by remember(chat.id) { mutableStateOf(false) }
    var showGroupControlsSheet by remember(chat.id) { mutableStateOf(false) }
    var showCopilotSheet by remember(chat.id) { mutableStateOf(false) }
    var showSafetyCodeDialog by remember(chat.id) { mutableStateOf(false) }
    var jumpedHighlightMessageId by remember(chat.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(jumpedHighlightMessageId) {
        if (jumpedHighlightMessageId != null) {
            delay(2_200L)
            jumpedHighlightMessageId = null
        }
    }
    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val visibleMessages = remember(messages, hiddenMessageIds) {
        val nowMs = System.currentTimeMillis()
        messages.filter { msg ->
            msg.id !in hiddenMessageIds && !msg.isDisappearingExpired(nowMs)
        }
    }
    val pendingOutboxByChat by chatViewModel.pendingOutboxByChat.collectAsStateWithLifecycle()
    val pendingOutboxForChat = remember(pendingOutboxByChat, chat.id) {
        pendingOutboxByChat[chat.id].orEmpty()
    }
    LaunchedEffect(chat.id) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            BitmapMemoryCache.trimDiskMediaCache(context.cacheDir)
        }
    }
    LaunchedEffect(chat.id, visibleMessages.size) {
        val recentPreviews = visibleMessages
            .asReversed()
            .mapNotNull { it.mediaPreviewData }
            .take(10)
        if (recentPreviews.isNotEmpty()) {
            BitmapMemoryCache.prefetchDataUris(recentPreviews, maxDim = 720, maxCount = 8)
        }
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
    var rawVoiceWavFile by remember(chat.id) { mutableStateOf<File?>(null) }
    var previewAudioFile by remember(chat.id) { mutableStateOf<File?>(null) }
    var previewDurationSec by remember(chat.id) { mutableIntStateOf(0) }
    var showEffectsSheet by remember(chat.id) { mutableStateOf(false) }
    var isProcessingVoiceEffect by remember(chat.id) { mutableStateOf(false) }
    var voiceEffectJob by remember(chat.id) { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val recorderSession = remember(context) { PcmVoiceRecorderSession(context.applicationContext) }
    val playbackManager = remember { VoicePlaybackManager() }
    var activePlaybackKey by remember { mutableStateOf<String?>(null) }
    var playbackProgress by remember { mutableFloatStateOf(0f) }
    var playbackPositionSec by remember { mutableIntStateOf(0) }
    var downloadingAudioIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSendingAudio by chatViewModel.isSendingAudio.collectAsStateWithLifecycle()

    val canDeleteChat = currentUser.userId in chat.participantUids

    fun cleanupVoiceDraftFiles() {
        voiceEffectJob?.cancel()
        voiceEffectJob = null
        isProcessingVoiceEffect = false
        if (activePlaybackKey == "__preview__") {
            playbackManager.stop()
            activePlaybackKey = null
            playbackProgress = 0f
            playbackPositionSec = 0
        }
        val oldPreview = previewAudioFile
        val oldRaw = rawVoiceWavFile
        previewAudioFile = null
        rawVoiceWavFile = null
        previewDurationSec = 0
        showEffectsSheet = false
        runCatching { oldPreview?.delete() }
        if (oldRaw != null && oldRaw.absolutePath != oldPreview?.absolutePath) {
            runCatching { oldRaw.delete() }
        }
    }

    fun startRecordingSession() {
        cleanupVoiceDraftFiles()
        playbackManager.stop()
        activePlaybackKey = null
        showEffectsSheet = false
        if (recorderSession.start().isSuccess) {
            recordingSeconds = 0
            voiceStage = VoiceDraftStage.RECORDING
        } else {
            Toast.makeText(context, "No se pudo iniciar la grabación de audio.", Toast.LENGTH_SHORT).show()
        }
    }

    fun applyVoiceEffectToDraft(
        effect: VoiceEffectId,
        autoPlayAfter: Boolean
    ) {
        val baseWav = rawVoiceWavFile ?: return
        if (activePlaybackKey == "__preview__") {
            playbackManager.stop()
            activePlaybackKey = null
            playbackProgress = 0f
            playbackPositionSec = 0
        }
        voiceEffectJob?.cancel()
        voiceEffectJob = scope.launch {
            isProcessingVoiceEffect = true
            try {
                val voiceDir = File(context.cacheDir, "voice").apply { mkdirs() }
                val targetFile = File(voiceDir, "vyb_voice_${effect.id}_${System.currentTimeMillis()}.m4a")
                val result = VoiceModulatorEngine.processWavToM4a(
                    sourceWavFile = baseWav,
                    outputM4aFile = targetFile,
                    effect = effect
                )
                if (result.isSuccess) {
                    val modulated = result.getOrThrow()
                    val rendered = modulated.outputFile
                    val previousPreview = previewAudioFile
                    previewAudioFile = rendered
                    if (previousPreview != null &&
                        previousPreview.absolutePath != rendered.absolutePath &&
                        previousPreview.absolutePath != baseWav.absolutePath
                    ) {
                        runCatching { previousPreview.delete() }
                    }
                    if (modulated.degradedToOriginal) {
                        Toast.makeText(
                            context,
                            "Efecto no soportado en este dispositivo; se usó audio Original.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    if (autoPlayAfter && voiceStage == VoiceDraftStage.PREVIEW) {
                        playbackManager.play(
                            key = "__preview__",
                            file = rendered,
                            initialSeekFraction = 0f,
                            playbackSpeed = voicePlaybackSpeed,
                            onPreparedDurationMs = { _ ->
                                playbackPositionSec = 0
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
                        if (playbackManager.activeKey == "__preview__") {
                            activePlaybackKey = "__preview__"
                            playbackProgress = 0f
                        }
                    }
                } else {
                    // Safe degradation: preserve the base original recording for preview/send
                    previewAudioFile = baseWav
                    Toast.makeText(
                        context,
                        "No se pudo aplicar el efecto; se usará el audio Original.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } finally {
                isProcessingVoiceEffect = false
            }
        }
    }

    fun finishRecordingToPreview() {
        val result = recorderSession.stopAndFinalize()
        if (result != null) {
            rawVoiceWavFile = result.first
            previewAudioFile = result.first
            previewDurationSec = result.second
            voiceStage = VoiceDraftStage.PREVIEW
            applyVoiceEffectToDraft(
                effect = selectedEffect,
                autoPlayAfter = selectedEffect.isEffectActive
            )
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
                playbackSpeed = voicePlaybackSpeed,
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

    fun cycleVoicePlaybackSpeed() {
        val nextSpeed = nextVoicePlaybackSpeed(voicePlaybackSpeed)
        playbackManager.setPlaybackSpeed(nextSpeed)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch {
            roomPrefsStore.setVoicePlaybackSpeed(nextSpeed)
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
            activeSoundStickerMsgId = null
            reactionBarController.dismiss()
            voiceEffectJob?.cancel()
            recorderSession.cancel()
            playbackManager.stop()
            runCatching { previewAudioFile?.delete() }
            runCatching { rawVoiceWavFile?.delete() }
        }
    }

    BackHandler(enabled = showEmojiPanel) {
        showEmojiPanel = false
    }

    BackHandler(enabled = showEffectsSheet) {
        showEffectsSheet = false
    }

    BackHandler(enabled = spotlightTarget != null) {
        reactionBarController.dismiss()
        spotlightTarget = null
    }

    BackHandler(enabled = isInChatSearchOpen) {
        isInChatSearchOpen = false
        inChatSearchQuery = ""
        currentSearchMatchCursor = 0
    }

    // Live typing & voice-recording emitter (throttled inside ChatViewModel)
    LaunchedEffect(chat.id, voiceStage, messageDraft) {
        when {
            voiceStage == VoiceDraftStage.RECORDING -> {
                while (voiceStage == VoiceDraftStage.RECORDING) {
                    chatViewModel.setTypingStatus(chat.id, "recording")
                    delay(3_500L)
                }
            }
            messageDraft.isNotBlank() -> {
                chatViewModel.setTypingStatus(chat.id, "typing")
            }
            else -> {
                chatViewModel.setTypingStatus(chat.id, "idle")
            }
        }
    }

    DisposableEffect(chat.id) {
        onDispose {
            chatViewModel.setTypingStatus(chat.id, "idle")
        }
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

    fun sendDraftWithOptionalUnlock(
        unlockConfig: MessageUnlockConfig?,
        overrideBombDurationSec: Int? = null
    ) {
        showAttachmentSheet = false
        showBombTimerPicker = false
        showSendQuickMenu = false
        showEmojiPanel = false
        val rawInput = messageDraft
        val editTarget = editingMessage
        if (editTarget != null && unlockConfig == null && overrideBombDurationSec == null) {
            if (rawInput.isNotBlank()) {
                chatViewModel.editMessage(chat.id, editTarget, rawInput) {
                    editingMessage = null
                    messageDraft = ""
                }
            }
            return
        }
        if (rawInput.isBlank()) return
        if (!chat.canUserSendMessages(currentUser.userId)) {
            Toast.makeText(
                context,
                "Solo los administradores pueden enviar mensajes en este grupo.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val effectiveUnlockConfig = unlockConfig ?: armedComposeUnlockConfig
        if (effectiveUnlockConfig != null || overrideBombDurationSec != null) {
            dismissSendTooltipPermanently()
        }
        val activeReplyTarget = replyToMessage
        replyToMessage = null
        val bomb = if (effectiveUnlockConfig != null) null else (overrideBombDurationSec ?: selectedBombSec)
        selectedBombSec = null
        armedComposeUnlockConfig = null
        messageDraft = ""
        requestScrollToBottomAfterSend()
        chatViewModel.sendMessageOrCommand(
            chat = chat,
            sender = currentUser,
            senderPhone = privateUser?.phone,
            rawText = rawInput,
            bombDurationSec = bomb,
            senderBank = "",
            unlockConfig = effectiveUnlockConfig,
            replyToMessage = activeReplyTarget,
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
    fun jumpToMessageById(targetMsgId: String?) {
        if (targetMsgId.isNullOrBlank()) return
        val idx = visibleMessages.indexOfFirst { it.id == targetMsgId }
        if (idx >= 0) {
            jumpedHighlightMessageId = targetMsgId
            scope.launch {
                runCatching { listState.animateScrollToItem(idx) }
            }
        } else {
            Toast.makeText(context, "Mensaje original fuera del historial cargado", Toast.LENGTH_SHORT).show()
        }
    }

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
    var unreadWhileScrolledUpCount by remember(chat.id) { mutableIntStateOf(0) }
    val lastVisibleMessage = visibleMessages.lastOrNull()
    val lastVisibleMessageId = lastVisibleMessage?.id

    val hasAnyRemoteTyping = remember(chat.typingStatus, currentUser.userId) {
        chat.typingStatus.any { (uid, st) ->
            uid != currentUser.userId && (st == "typing" || st == "recording")
        }
    }
    var typingClockNowMs by remember(chat.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(chat.id, hasAnyRemoteTyping, chat.typingUpdatedAt) {
        typingClockNowMs = System.currentTimeMillis()
        while (hasAnyRemoteTyping) {
            delay(3_000L)
            typingClockNowMs = System.currentTimeMillis()
        }
    }
    val activePeerTyping = remember(
        chat.typingStatus,
        chat.typingUpdatedAt,
        chat.participantNames,
        chat.chatType,
        currentUser.userId,
        typingClockNowMs
    ) {
        ChatViewModel.resolveActiveTypingIndicator(
            chat = chat,
            currentUid = currentUser.userId,
            nowMillis = typingClockNowMs
        )
    }

    val inChatSearchMatchIndices = remember(visibleMessages, inChatSearchQuery, isInChatSearchOpen) {
        if (isInChatSearchOpen) {
            findInChatSearchMatchIndices(visibleMessages, inChatSearchQuery)
        } else {
            emptyList()
        }
    }
    LaunchedEffect(inChatSearchQuery) {
        currentSearchMatchCursor = 0
    }
    val safeSearchCursor = if (inChatSearchMatchIndices.isEmpty()) {
        0
    } else {
        currentSearchMatchCursor.coerceIn(0, inChatSearchMatchIndices.lastIndex)
    }
    val focusedSearchMessageId = inChatSearchMatchIndices.getOrNull(safeSearchCursor)
        ?.let { visibleMessages.getOrNull(it)?.id }

    suspend fun scrollToVisibleMessageIndex(msgIndex: Int) {
        if (msgIndex !in visibleMessages.indices) return
        val headerOffset = if (canLoadOlderMessages && visibleMessages.isNotEmpty()) 1 else 0
        val targetLazyIndex = (msgIndex + headerOffset).coerceAtLeast(0)
        runCatching { listState.animateScrollToItem(targetLazyIndex) }
    }

    LaunchedEffect(isInChatSearchOpen, inChatSearchQuery, safeSearchCursor, inChatSearchMatchIndices) {
        if (isInChatSearchOpen && inChatSearchMatchIndices.isNotEmpty()) {
            val targetMsgIdx = inChatSearchMatchIndices[safeSearchCursor]
            scrollToVisibleMessageIndex(targetMsgIdx)
        }
    }

    val showScrollToBottomButton by remember(listState, visibleMessages.size, initialScrolledChatId, chat.id) {
        derivedStateOf {
            initialScrolledChatId == chat.id && shouldShowScrollToBottomButton(
                totalItemsCount = listState.layoutInfo.totalItemsCount,
                lastVisibleItemIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index,
                visibleMessagesCount = visibleMessages.size
            )
        }
    }

    LaunchedEffect(chat.id, showScrollToBottomButton) {
        if (!showScrollToBottomButton) {
            unreadWhileScrolledUpCount = 0
        }
    }

    // Immediate scroll kick as soon as the user taps Send (even while scrolled far up or at 50-msg page cap)
    LaunchedEffect(chat.id, sendScrollRequestSeq) {
        if (sendScrollRequestSeq > 0 && visibleMessages.isNotEmpty()) {
            unreadWhileScrolledUpCount = 0
            scrollChatToBottom(animate = true)
        }
    }

    // Reliable bottom auto-scroll on initial open, local optimistic send, and Firebase snapshot updates
    LaunchedEffect(chat.id, lastVisibleMessageId, visibleMessages.size, canLoadOlderMessages) {
        if (visibleMessages.isEmpty()) return@LaunchedEffect
        val nearBottom = isListNearBottom()
        val prevId = prevLastMessageId
        val cmd = resolveChatAutoScrollCommand(
            chatId = chat.id,
            initialScrolledChatId = initialScrolledChatId,
            prevLastMessageId = prevId,
            newLastMessageId = lastVisibleMessageId,
            newLastMessageSenderId = lastVisibleMessage?.senderId,
            currentUserId = currentUser.userId,
            pendingForceScrollToBottom = pendingForceScrollToBottom,
            isNearBottom = nearBottom
        )
        when (cmd) {
            ChatAutoScrollCommand.JUMP_TO_BOTTOM -> {
                initialScrolledChatId = chat.id
                prevLastMessageId = lastVisibleMessageId
                pendingForceScrollToBottom = false
                unreadWhileScrolledUpCount = 0
                scrollChatToBottom(animate = false)
            }
            ChatAutoScrollCommand.ANIMATE_TO_BOTTOM -> {
                val arrivedNewLastMsg = lastVisibleMessageId != prevId
                prevLastMessageId = lastVisibleMessageId
                if (arrivedNewLastMsg) {
                    pendingForceScrollToBottom = false
                }
                unreadWhileScrolledUpCount = 0
                scrollChatToBottom(animate = true)
            }
            ChatAutoScrollCommand.NONE -> {
                val newlyArrived = countNewIncomingMessagesWhileScrolledUp(
                    previousLastMessageId = prevId,
                    currentMessages = visibleMessages,
                    currentUserId = currentUser.userId,
                    isNearBottom = nearBottom
                )
                if (newlyArrived > 0) {
                    unreadWhileScrolledUpCount += newlyArrived
                }
                prevLastMessageId = lastVisibleMessageId
            }
        }
    }

    // Keep the newest message fully visible when opening the keyboard, focusing composer, typing, or opening the multimedia panel
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    var prevImeBottomPx by remember(chat.id) { mutableIntStateOf(0) }
    LaunchedEffect(chat.id, imeBottomPx) {
        val imeExpanded = imeBottomPx > prevImeBottomPx
        prevImeBottomPx = imeBottomPx
        if (imeExpanded && visibleMessages.isNotEmpty()) {
            scrollChatToBottom(animate = false)
        }
    }
    LaunchedEffect(chat.id, showEmojiPanel, isInputFocused) {
        if ((showEmojiPanel || isInputFocused) && visibleMessages.isNotEmpty()) {
            scrollChatToBottom(animate = true)
        }
    }
    LaunchedEffect(chat.id, messageDraft) {
        if (messageDraft.isNotEmpty() && visibleMessages.isNotEmpty()) {
            scrollChatToBottom(animate = true)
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
                    val headerSubtitle = activePeerTyping?.label ?: presenceSubtitle
                    if (!headerSubtitle.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (activePeerTyping != null) {
                                Icon(
                                    imageVector = if (activePeerTyping.isRecording) Icons.Filled.Mic else Icons.Filled.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else if (isDirectPeerOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(vybColors.sageGreen)
                                )
                            }
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp
                                ),
                                color = when {
                                    activePeerTyping != null -> MaterialTheme.colorScheme.primary
                                    isDirectPeerOnline -> vybColors.sageGreen
                                    else -> vybColors.secondaryText
                                },
                                fontWeight = if (activePeerTyping != null || isDirectPeerOnline) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        repeatDelayMillis = 3200,
                                        initialDelayMillis = 2000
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
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.Search,
                            label = stringResource(R.string.chat_menu_search_in_chat),
                            iconTint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("chat_menu_search"),
                            onClick = {
                                dismissAnimated {
                                    isInChatSearchOpen = true
                                }
                            }
                        )
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.PhotoLibrary,
                            label = stringResource(R.string.chat_menu_media_gallery),
                            iconTint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.testTag("chat_menu_gallery"),
                            onClick = {
                                dismissAnimated {
                                    showMediaGallerySheet = true
                                }
                            }
                        )
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Outlined.StarOutline,
                            label = if (chatStarredMessages.isNotEmpty()) {
                                "Mensajes destacados (${chatStarredMessages.size})"
                            } else {
                                "Mensajes destacados"
                            },
                            iconTint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("chat_menu_starred"),
                            onClick = {
                                dismissAnimated {
                                    showStarredMessagesSheet = true
                                }
                            }
                        )

                        com.example.ui.components.VybSheetSectionDivider()
                        com.example.ui.components.VybSheetCategoryLabel(title = "Inteligencia")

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
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.Bolt,
                            label = "Copiloto VYB (IA)",
                            subtitle = "Respuestas rápidas, acciones SINPE y reescritura",
                            iconTint = VybViolet,
                            modifier = Modifier.testTag("chat_menu_copilot"),
                            onClick = {
                                dismissAnimated {
                                    showCopilotSheet = true
                                    assistantViewModel.loadChatCopilot(
                                        modelChoice = aiModelChoice,
                                        messages = visibleMessages,
                                        currentUserId = currentUser.userId
                                    )
                                }
                            }
                        )

                        com.example.ui.components.VybSheetSectionDivider()
                        com.example.ui.components.VybSheetCategoryLabel(title = "Personalización y control")

                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Outlined.Wallpaper,
                            label = "Color y fondo del chat",
                            iconTint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("chat_menu_wallpaper"),
                            onClick = {
                                dismissAnimated { showChatWallpaperSheet = true }
                            }
                        )
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.Timer,
                            label = "Mensajes temporales",
                            subtitle = DisappearingDurationOption.fromSeconds(chat.disappearingDurationSec).label,
                            iconTint = VybViolet,
                            modifier = Modifier.testTag("chat_menu_disappearing"),
                            onClick = {
                                dismissAnimated { showDisappearingSheet = true }
                            }
                        )
                        if (chat.chatType == "group") {
                            com.example.ui.components.VybSheetActionRow(
                                icon = Icons.Filled.AdminPanelSettings,
                                label = "Controles del grupo",
                                subtitle = if (chat.onlyAdminsCanSend) "Modo anuncios activo" else "Admins, descripción e invitación",
                                iconTint = VybElectricBlue,
                                modifier = Modifier.testTag("chat_menu_group_controls"),
                                onClick = {
                                    dismissAnimated { showGroupControlsSheet = true }
                                }
                            )
                        }
                        com.example.ui.components.VybSheetActionRow(
                            icon = Icons.Filled.VerifiedUser,
                            label = "Código de seguridad",
                            subtitle = "Verifica el código de 60 dígitos de esta conversación",
                            iconTint = vybColors.sageGreen,
                            modifier = Modifier.testTag("chat_menu_safety_code"),
                            onClick = {
                                dismissAnimated { showSafetyCodeDialog = true }
                            }
                        )

                        if (chat.chatType == "direct" && peerUid != null) {
                            com.example.ui.components.VybSheetSectionDivider()
                            com.example.ui.components.VybSheetCategoryLabel(
                                title = "Privacidad",
                                isDanger = false
                            )
                            com.example.ui.components.VybSheetActionRow(
                                icon = Icons.Filled.Block,
                                label = if (isPeerBlocked) "Desbloquear contacto" else "Bloquear contacto",
                                iconTint = if (isPeerBlocked) vybColors.sageGreen else MaterialTheme.colorScheme.error,
                                isDestructive = !isPeerBlocked,
                                modifier = Modifier.testTag("chat_menu_block_toggle"),
                                onClick = {
                                    dismissAnimated {
                                        if (isPeerBlocked) {
                                            onUnblockUser(peerUid)
                                        } else {
                                            showBlockPeerConfirmDialog = true
                                        }
                                    }
                                }
                            )
                        }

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

        // In-chat message search bar with match counter & up/down jump controls
        AnimatedVisibility(
            visible = isInChatSearchOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            ChatInChatSearchBar(
                query = inChatSearchQuery,
                onQueryChange = { inChatSearchQuery = it },
                matchCount = inChatSearchMatchIndices.size,
                currentMatchPosition = safeSearchCursor,
                onPrevMatch = {
                    if (inChatSearchMatchIndices.isNotEmpty()) {
                        currentSearchMatchCursor = (safeSearchCursor + 1) % inChatSearchMatchIndices.size
                    }
                },
                onNextMatch = {
                    if (inChatSearchMatchIndices.isNotEmpty()) {
                        currentSearchMatchCursor =
                            (safeSearchCursor - 1 + inChatSearchMatchIndices.size) % inChatSearchMatchIndices.size
                    }
                },
                onClose = {
                    isInChatSearchOpen = false
                    inChatSearchQuery = ""
                    currentSearchMatchCursor = 0
                }
            )
        }

        // Unknown-sender safety bar: allows instant direct chat with one-tap Save or Block
        AnimatedVisibility(
            visible = showUnknownSenderBanner && peerUid != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (peerUid != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unknown_sender_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Este usuario no está en tu agenda",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    chatViewModel.saveContactFromChatPeer(
                                        peerUid = peerUid,
                                        displayName = title,
                                        username = livePeer?.username,
                                        avatarUrl = peerAvatar
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("unknown_sender_save_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Guardar", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = { showBlockPeerConfirmDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("unknown_sender_block_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Block,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Bloquear", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Blocked peer notice banner
        AnimatedVisibility(
            visible = isPeerBlocked && peerUid != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            if (peerUid != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = if (vybColors.isDark) 0.35f else 0.75f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.40f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("blocked_peer_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Block,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Bloqueaste a $title",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { onUnblockUser(peerUid) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("blocked_peer_unblock_button")
                        ) {
                            Text(
                                text = "Desbloquear",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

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

        AnimatedVisibility(
            visible = chat.hasPinnedMessage(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            PinnedMessageBanner(
                senderName = chat.pinnedMessageSenderName.orEmpty().ifBlank { "Chat" },
                previewText = chat.pinnedMessagePreview.orEmpty(),
                onJumpToMessage = { jumpToMessageById(chat.pinnedMessageId) },
                onUnpin = { chatViewModel.unpinMessage(chat.id) }
            )
        }

        if (chat.disappearingDurationSec > 0L) {
            val opt = DisappearingDurationOption.fromSeconds(chat.disappearingDurationSec)
            Surface(
                color = VybViolet.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDisappearingSheet = true }
                    .testTag("disappearing_active_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Timer,
                        contentDescription = null,
                        tint = VybViolet,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Mensajes temporales activos (${opt.label}) · Toca para cambiar",
                        style = MaterialTheme.typography.labelSmall,
                        color = VybViolet,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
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
                                color = vybColors.glassPillSurface,
                                border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                                shadowElevation = if (vybColors.isDark) 0.dp else 2.dp,
                                modifier = Modifier.testTag("chat_date_divider_${groupMeta.dayKey}")
                            ) {
                                Text(
                                    text = groupMeta.dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = vybColors.secondaryText,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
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
                                                delayMs = 900L,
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
                                        val resolvedSenderAvatar = if (isMine) {
                                            currentUser.avatarUrl?.takeIf { it.isNotBlank() }
                                        } else {
                                            peerProfiles[msg.senderId]?.avatarUrl?.takeIf { it.isNotBlank() }
                                                ?: chat.participantAvatars[msg.senderId]?.takeIf { it.isNotBlank() }
                                        }
                                        val resolvedSenderName = if (isMine) {
                                            currentUser.displayName.ifBlank { msg.senderName.ifBlank { "Tú" } }
                                        } else {
                                            peerProfiles[msg.senderId]?.displayName?.takeIf { it.isNotBlank() }
                                                ?: msg.senderName.ifBlank { ChatViewModel.resolveChatDisplayTitle(chat, currentUser.userId) }
                                        }
                                        ChatMessageBubbleBody(
                                            msg = msg,
                                            chat = chat,
                                            isMine = isMine,
                                            currentUser = currentUser,
                                            senderAvatarUrl = resolvedSenderAvatar,
                                            senderDisplayName = resolvedSenderName,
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
                                            voicePlaybackSpeed = voicePlaybackSpeed,
                                            onCycleVoiceSpeed = { cycleVoicePlaybackSpeed() },
                                            isStarred = msg.id in starredMessageIds,
                                            searchQuery = if (isInChatSearchOpen) inChatSearchQuery else "",
                                            isSearchFocused = focusedSearchMessageId == msg.id || jumpedHighlightMessageId == msg.id,
                                            onJumpToMessage = { targetId -> jumpToMessageById(targetId) },
                                            aiTranslation = assistantUiState.translationsByMessageId[msg.id],
                                            isTranslating = msg.id in assistantUiState.translatingMessageIds,
                                            translationError = assistantUiState.translationErrorsByMessageId[msg.id],
                                            onTranslateToLanguage = { lang ->
                                                assistantViewModel.translateChatMessage(
                                                    modelChoice = aiModelChoice,
                                                    messageId = msg.id,
                                                    text = msg.text,
                                                    targetLanguage = lang
                                                )
                                            },
                                            onDismissTranslation = {
                                                assistantViewModel.dismissMessageTranslation(msg.id)
                                            },
                                            voiceTranscription = assistantUiState.transcriptionsByMessageId[msg.id],
                                            isTranscribingVoice = msg.id in assistantUiState.transcribingMessageIds,
                                            voiceTranscriptionError = assistantUiState.transcriptionErrorsByMessageId[msg.id],
                                            onRequestTranscribeVoice = {
                                                val mediaId = msg.mediaId
                                                if (!mediaId.isNullOrBlank()) {
                                                    assistantViewModel.transcribeVoiceNoteMessage(
                                                        modelChoice = aiModelChoice,
                                                        messageId = msg.id,
                                                        loadAudioBytes = {
                                                            val audioFile = loadFullMediaFile(mediaId)
                                                            if (audioFile != null && audioFile.exists()) {
                                                                val mime = when (audioFile.extension.lowercase()) {
                                                                    "wav" -> "audio/wav"
                                                                    "ogg", "opus" -> "audio/ogg"
                                                                    "mp3" -> "audio/mpeg"
                                                                    else -> "audio/mp4"
                                                                }
                                                                val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                                                    audioFile.readBytes()
                                                                }
                                                                mime to bytes
                                                            } else {
                                                                null
                                                            }
                                                        }
                                                    )
                                                }
                                            },
                                            activeYouTubeMessageId = activeYouTubeMessageId,
                                            onToggleYouTubePlay = { targetId ->
                                                if (targetId != null) {
                                                    activeSoundStickerMsgId = null
                                                }
                                                if (targetId != null && activePlaybackKey != null) {
                                                    playbackManager.stop()
                                                    activePlaybackKey = null
                                                    playbackProgress = 0f
                                                    playbackPositionSec = 0
                                                }
                                                activeYouTubeMessageId = targetId
                                            },
                                            activeSoundStickerMsgId = activeSoundStickerMsgId,
                                            onToggleSoundSticker = { targetId ->
                                                if (activeSoundStickerMsgId == targetId) {
                                                    activeSoundStickerMsgId = null
                                                } else {
                                                    activeYouTubeMessageId = null
                                                    if (activePlaybackKey != null) {
                                                        playbackManager.stop()
                                                        activePlaybackKey = null
                                                        playbackProgress = 0f
                                                        playbackPositionSec = 0
                                                    }
                                                    activeSoundStickerMsgId = targetId
                                                }
                                            },
                                            loadFullMediaFile = loadFullMediaFile,
                                            onToggleAudioPlay = { audioMsg ->
                                                activeYouTubeMessageId = null
                                                activeSoundStickerMsgId = null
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
            if (pendingOutboxForChat.isNotEmpty()) {
                items(
                    items = pendingOutboxForChat,
                    key = { it.localId },
                    contentType = { "queued_outbox_msg" }
                ) { queued ->
                    QueuedOutboxBubbleRow(
                        item = queued,
                        onRetry = { chatViewModel.retryQueuedMessage(queued.localId) },
                        onCancel = { chatViewModel.cancelQueuedMessage(queued.localId) }
                    )
                }
            }
            if (activePeerTyping != null) {
                item(key = "chat_live_typing_indicator", contentType = "typing_indicator") {
                    LiveTypingIndicatorRow(
                        label = activePeerTyping.label,
                        isRecording = activePeerTyping.isRecording
                    )
                }
            }
            if (visibleMessages.isNotEmpty() || pendingOutboxForChat.isNotEmpty() || activePeerTyping != null) {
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

            // Floating circular scroll-to-bottom button with new-message counter (only inside this chat)
            androidx.compose.animation.AnimatedVisibility(
                visible = showScrollToBottomButton,
                enter = fadeIn(tween(180)) + scaleIn(
                    initialScale = 0.78f,
                    animationSpec = spring(
                        dampingRatio = 0.74f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.78f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp)
            ) {
                val badgeText = formatScrollToBottomBadgeCount(unreadWhileScrolledUpCount)
                val scrollCd = if (unreadWhileScrolledUpCount > 0) {
                    stringResource(R.string.chat_scroll_to_bottom_unread_cd, unreadWhileScrolledUpCount)
                } else {
                    stringResource(R.string.chat_scroll_to_bottom_cd)
                }
                Box(contentAlignment = Alignment.TopEnd) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            unreadWhileScrolledUpCount = 0
                            scope.launch { scrollChatToBottom(animate = true) }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
                            alpha = if (vybColors.isDark) 0.94f else 0.96f
                        ),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        shadowElevation = if (vybColors.isDark) 10.dp else 8.dp,
                        border = BorderStroke(0.95.dp, vybColors.glassBorderBrush),
                        modifier = Modifier
                            .padding(top = 6.dp, end = 4.dp)
                            .size(48.dp)
                            .testTag("chat_scroll_to_bottom_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = scrollCd,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shadowElevation = 3.dp,
                            modifier = Modifier.testTag("chat_scroll_to_bottom_badge")
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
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

        // Compact floating Liquid Glass menu for Original + 8 voice effects (recording & preview only)
        AnimatedVisibility(
            visible = showEffectsSheet &&
                pendingMediaUri == null &&
                editingMessage == null &&
                (voiceStage == VoiceDraftStage.RECORDING || voiceStage == VoiceDraftStage.PREVIEW),
            enter = fadeIn(tween(160)) + slideInVertically { it / 3 } + expandVertically(
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
            ),
            exit = fadeOut(tween(120)) + shrinkVertically()
        ) {
            VoiceEffectFloatingGlassMenu(
                selectedEffect = selectedEffect,
                isProcessing = isProcessingVoiceEffect,
                isPreviewMode = voiceStage == VoiceDraftStage.PREVIEW,
                onSelectEffect = { chosenEffect ->
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { roomPrefsStore.setSelectedVoiceEffect(chosenEffect) }
                    if (voiceStage == VoiceDraftStage.PREVIEW && rawVoiceWavFile != null) {
                        applyVoiceEffectToDraft(effect = chosenEffect, autoPlayAfter = true)
                    } else {
                        showEffectsSheet = false
                    }
                },
                onClose = { showEffectsSheet = false }
            )
        }

        // Compact active Bomb Mode banner when armed (e.g. via custom seconds from long-press Send)
        AnimatedVisibility(
            visible = selectedBombSec != null && editingMessage == null && pendingMediaUri == null && voiceStage == VoiceDraftStage.IDLE,
            enter = fadeIn(tween(150)) + expandVertically(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(110)) + shrinkVertically()
        ) {
            selectedBombSec?.let { armedSecs ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vybColors.isDark) 0.34f else 0.72f),
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("chat_armed_bomb_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("💣", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Mensaje bomba armado (${armedSecs}s)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { selectedBombSec = null },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("chat_armed_bomb_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Desactivar mensaje bomba",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Active pre-typing mode banner (Mensaje con llave armed before typing)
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

        HorizontalDivider(thickness = 0.75.dp, color = vybColors.glassBorderHighlight)

        // Input row or voice recorder bar with fluid AnimatedContent transition
        Surface(color = vybColors.glassSurface) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
            if (isPeerBlocked && peerUid != null) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 780.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("blocked_composer_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Desbloquea a $title para enviar mensajes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = { onUnblockUser(peerUid) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("blocked_composer_unblock_button")
                    ) {
                        Text("Desbloquear", fontWeight = FontWeight.SemiBold)
                    }
                }
            } else {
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
                    val capsuleContainerColor = if (vybColors.isDark) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    val capsuleBorderColor by animateColorAsState(
                        targetValue = when {
                            isInputFocused || showEmojiPanel -> MaterialTheme.colorScheme.primary.copy(
                                alpha = if (vybColors.isDark) 0.68f else 0.58f
                            )
                            vybColors.isDark -> Color.White.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
                        },
                        animationSpec = tween(180),
                        label = "capsule_border_color"
                    )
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
                            showEmojiPanel = false
                            showSendQuickMenu = true
                        }
                    }
                    val startVoiceNoteWithPermission: () -> Unit = {
                        showAttachmentSheet = false
                        showBombTimerPicker = false
                        showSendQuickMenu = false
                        showEmojiPanel = false
                        showEffectsSheet = false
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Prominent ~85% pill-shaped input capsule
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = capsuleContainerColor,
                            border = BorderStroke(1.dp, capsuleBorderColor),
                            shadowElevation = if (vybColors.isDark) 2.dp else 1.5.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("chat_input_capsule")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left: Multimedia Panel (Emojis / GIFs / Stickers) toggle
                                IconButton(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showAttachmentSheet = false
                                        showSendQuickMenu = false
                                        if (showEmojiPanel) {
                                            showEmojiPanel = false
                                            chatInputFocusRequester.requestFocus()
                                            keyboardController?.show()
                                        } else {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                            showEmojiPanel = true
                                        }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_emoji_button")
                                ) {
                                    Icon(
                                        imageVector = if (showEmojiPanel) Icons.Filled.Keyboard else Icons.Outlined.Mood,
                                        contentDescription = if (showEmojiPanel) "Mostrar teclado" else "Abrir selector de emojis, GIFs y stickers",
                                        tint = if (showEmojiPanel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }

                                // Center: Wide clean text input with Gboard/Samsung Rich Content (GIFs & Stickers) receiver
                                val externalContentReceiver = remember(chat.id, currentUser.userId) {
                                    ReceiveContentListener { transferableContent ->
                                        val hasMedia = transferableContent.hasMediaType(MediaType.Image) ||
                                            transferableContent.hasMediaType(MediaType.All)
                                        if (!hasMedia) return@ReceiveContentListener transferableContent
                                        transferableContent.consume { item ->
                                            val itemUri = item.uri
                                            if (itemUri != null) {
                                                val clipMime = transferableContent.clipMetadata.clipDescription
                                                    .takeIf { it.mimeTypeCount > 0 }
                                                    ?.getMimeType(0)
                                                requestScrollToBottomAfterSend()
                                                chatViewModel.sendExternalRichMediaUri(
                                                    context = context,
                                                    chat = chat,
                                                    sender = currentUser,
                                                    uri = itemUri,
                                                    declaredMimeType = clipMime
                                                )
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 12.dp, horizontal = 2.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (messageDraft.isEmpty()) {
                                        Text(
                                            text = when {
                                                editingMessage != null -> "Edita tu mensaje..."
                                                armedComposeUnlockConfig?.isKeyLocked() == true -> "Mensaje con llave..."
                                                selectedBombSec != null -> "Mensaje bomba (${selectedBombSec}s)..."
                                                else -> "Escribe un mensaje..."
                                            },
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = vybColors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        state = messageFieldState,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 4),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(chatInputFocusRequester)
                                            .contentReceiver(externalContentReceiver)
                                            .onFocusChanged { focusState ->
                                                isInputFocused = focusState.isFocused
                                                if (focusState.isFocused) {
                                                    if (showAttachmentSheet) showAttachmentSheet = false
                                                    if (showEmojiPanel) showEmojiPanel = false
                                                }
                                            }
                                            .testTag("chat_message_input")
                                    )
                                }

                                // Right inside capsule: Compact Attach/Share + VYB Strategist icons
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showEmojiPanel = false
                                            showSendQuickMenu = false
                                            keyboardController?.hide()
                                            showAttachmentSheet = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("chat_tools_plus_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AttachFile,
                                            contentDescription = "Adjuntar archivos, imágenes y compartir",
                                            tint = if (showAttachmentSheet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(21.dp)
                                                .rotate(35f)
                                        )
                                    }

                                    if (editingMessage == null && pendingMediaUri == null) {
                                        val strategistCd = stringResource(R.string.strategist_open_cd)
                                        IconButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                showAttachmentSheet = false
                                                showEmojiPanel = false
                                                showSendQuickMenu = false
                                                keyboardController?.hide()
                                                assistantViewModel.clearStrategist()
                                                showStrategistSheet = true
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("chat_strategist_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        vybColors.accentColors.first().copy(
                                                            alpha = if (vybColors.isDark) 0.16f else 0.11f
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
                                                    strokeWidthDp = 1.65f,
                                                    contentDesc = strategistCd,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Detached independent circular Audio / Send button on the far right
                        Box(contentAlignment = Alignment.Center) {
                            SendLongPressQuickMenu(
                                visible = showSendQuickMenu && editingMessage == null && messageDraft.isNotBlank(),
                                selectedBombSec = selectedBombSec,
                                onDismiss = { showSendQuickMenu = false },
                                onSelectBombDurationAndSend = { secs ->
                                    dismissSendTooltipPermanently()
                                    if (messageDraft.isNotBlank()) {
                                        sendDraftWithOptionalUnlock(
                                            unlockConfig = null,
                                            overrideBombDurationSec = secs
                                        )
                                    }
                                },
                                onOpenCustomBombDialog = {
                                    dismissSendTooltipPermanently()
                                    showCustomBombDialog = true
                                },
                                onClearBombMode = {
                                    selectedBombSec = null
                                },
                                onSelectLockedMessage = {
                                    dismissSendTooltipPermanently()
                                    if (messageDraft.isNotBlank()) {
                                        showLockedConfigSheetForSend = true
                                    }
                                }
                            )
                            CompositionLocalProvider(LocalViewConfiguration provides sendLongPressConfig) {
                                AnimatedContent(
                                    targetState = messageDraft.isNotBlank() || editingMessage != null,
                                    transitionSpec = {
                                        (fadeIn(tween(150)) + scaleIn(
                                            initialScale = 0.78f,
                                            animationSpec = spring(
                                                dampingRatio = 0.72f,
                                                stiffness = Spring.StiffnessMedium
                                            )
                                        )) togetherWith (fadeOut(tween(110)) + scaleOut(targetScale = 0.78f))
                                    },
                                    label = "send_or_mic"
                                ) { hasText ->
                                    if (hasText) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .clip(CircleShape)
                                                .background(vybColors.accentBrush)
                                                .combinedClickable(
                                                    enabled = messageDraft.isNotBlank(),
                                                    onClick = {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        sendDraftWithOptionalUnlock(null)
                                                    },
                                                    onLongClick = triggerSendLongPressMenu
                                                )
                                                .testTag("chat_send_button")
                                        ) {
                                            Icon(
                                                imageVector = if (editingMessage != null) Icons.Filled.Check else Icons.AutoMirrored.Filled.Send,
                                                contentDescription = if (editingMessage != null) {
                                                    "Guardar edición"
                                                } else {
                                                    "Enviar mensaje (mantén presionado para Mensaje Bomba)"
                                                },
                                                tint = Color.White,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    } else {
                                        val micA11y = if (selectedEffect.isEffectActive) {
                                            "Grabar nota de voz con efecto ${selectedEffect.label}"
                                        } else {
                                            "Grabar nota de voz"
                                        }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(50.dp)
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
                                                contentDescription = micA11y,
                                                tint = Color.White,
                                                modifier = Modifier.size(23.dp)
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
                        shape = RoundedCornerShape(26.dp),
                        color = vybColors.glassNavContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.58f)),
                        shadowElevation = if (vybColors.isDark) 6.dp else 4.dp,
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
                                    text = if (selectedEffect.isEffectActive) {
                                        "Grabando · ${selectedEffect.shortLabel}"
                                    } else {
                                        "Grabando nota de voz..."
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${formatVoiceDuration(recordingSeconds)} / 2:00",
                                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                    color = vybColors.secondaryText
                                )
                            }
                            VoiceEffectWavesButton(
                                selectedEffect = selectedEffect,
                                isExpanded = showEffectsSheet,
                                isProcessing = false,
                                enabled = true,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showEffectsSheet = !showEffectsSheet
                                },
                                testTagName = "voice_recording_effects_button"
                            )
                            IconButton(
                                onClick = {
                                    recorderSession.cancel()
                                    cleanupVoiceDraftFiles()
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
                        shape = RoundedCornerShape(26.dp),
                        color = vybColors.glassNavContainer,
                        border = BorderStroke(0.95.dp, vybColors.glassBorderBrush),
                        shadowElevation = if (vybColors.isDark) 6.dp else 4.dp,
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
                                enabled = previewFile != null && !isSendingAudio && !isProcessingVoiceEffect,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("voice_preview_play_button")
                            ) {
                                if (isProcessingVoiceEffect) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPreviewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPreviewPlaying) "Pausar vista previa" else "Escuchar vista previa",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val previewHeaderText = when {
                                        isProcessingVoiceEffect -> "Procesando ${selectedEffect.shortLabel}..."
                                        selectedBombSec != null && selectedEffect.isEffectActive ->
                                            "${selectedEffect.shortLabel} · Bomba ${selectedBombSec}s"
                                        selectedBombSec != null -> "Vista previa · Bomba ${selectedBombSec}s"
                                        selectedEffect.isEffectActive -> "Vista previa · ${selectedEffect.shortLabel}"
                                        else -> "Vista previa"
                                    }
                                    Text(
                                        text = previewHeaderText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(Modifier.width(6.dp))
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
                                        if (previewFile != null && !isProcessingVoiceEffect) {
                                            seekAudioPlayback("__preview__", previewFile, fraction)
                                        }
                                    },
                                    barCount = 24,
                                    touchHeight = 48.dp,
                                    visualHeight = 22.dp,
                                    enabled = previewFile != null && !isSendingAudio && !isProcessingVoiceEffect,
                                    modifier = Modifier.testTag("voice_preview_waveform")
                                )
                            }
                            VoiceEffectWavesButton(
                                selectedEffect = selectedEffect,
                                isExpanded = showEffectsSheet,
                                isProcessing = isProcessingVoiceEffect,
                                enabled = !isSendingAudio,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showEffectsSheet = !showEffectsSheet
                                },
                                testTagName = "voice_preview_effects_button"
                            )
                            IconButton(
                                onClick = {
                                    cleanupVoiceDraftFiles()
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
                                    if (previewFile != null && !isSendingAudio && !isProcessingVoiceEffect) {
                                        if (isPreviewPlaying) {
                                            playbackManager.stop()
                                            activePlaybackKey = null
                                        }
                                        showEffectsSheet = false
                                        val bomb = selectedBombSec
                                        val rawToClean = rawVoiceWavFile
                                        requestScrollToBottomAfterSend()
                                        chatViewModel.sendVoiceMessage(
                                            chat = chat,
                                            sender = currentUser,
                                            audioFile = previewFile,
                                            durationSec = previewDurationSec,
                                            bombDurationSec = bomb,
                                            onSent = {
                                                selectedBombSec = null
                                                runCatching { rawToClean?.delete() }
                                                cleanupVoiceDraftFiles()
                                                voiceStage = VoiceDraftStage.IDLE
                                            }
                                        )
                                    }
                                },
                                enabled = previewFile != null && !isSendingAudio && !isProcessingVoiceEffect,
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

        AnimatedVisibility(
            visible = showEmojiPanel && !isPeerBlocked && voiceStage == VoiceDraftStage.IDLE,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMedium
                )
            ) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(110))
        ) {
            ChatUnicodeEmojiPanel(
                activeTab = activeMultimediaTab,
                onSelectTab = { activeMultimediaTab = it },
                recentEmojis = recentEmojis,
                customStickers = customStickers,
                giphyRepository = giphyRepository,
                onEmojiSelected = { emoji ->
                    messageDraft += emoji
                    scope.launch { roomPrefsStore.recordRecentEmoji(emoji) }
                },
                onGifSelected = { gif ->
                    requestScrollToBottomAfterSend()
                    chatViewModel.sendGifAttachment(chat, currentUser, gif)
                    showEmojiPanel = false
                },
                onStickerSelected = { sticker ->
                    requestScrollToBottomAfterSend()
                    chatViewModel.sendCustomSticker(chat, currentUser, sticker)
                    showEmojiPanel = false
                },
                onRequestCreateSticker = {
                    stickerMediaPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                onDeleteCustomSticker = { sticker ->
                    StickerCreatorEngine.deleteStickerFiles(sticker)
                    scope.launch { roomPrefsStore.deleteCustomSticker(sticker.id) }
                },
                onBackspace = {
                    if (messageDraft.isNotEmpty()) {
                        messageDraft = deleteLastGraphemeCluster(messageDraft)
                    }
                },
                onSwitchToKeyboard = {
                    showEmojiPanel = false
                    chatInputFocusRequester.requestFocus()
                    keyboardController?.show()
                }
            )
        }
        }
    }

    pendingStickerCreatorUri?.let { pickedUri ->
        StickerCreatorDialog(
            sourceUri = pickedUri,
            onDismiss = { pendingStickerCreatorUri = null },
            onStickerCreated = { record, sendImmediately ->
                pendingStickerCreatorUri = null
                scope.launch {
                    roomPrefsStore.saveCustomSticker(record)
                }
                if (sendImmediately) {
                    requestScrollToBottomAfterSend()
                    chatViewModel.sendCustomSticker(chat, currentUser, record)
                    showEmojiPanel = false
                } else {
                    activeMultimediaTab = VybMultimediaTab.STICKERS
                    showEmojiPanel = true
                }
            }
        )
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
            val isLockedOrHiddenForReceiver = targetMsg.senderId != currentUser.userId &&
                targetMsg.unlockConfig?.isActiveLocked() == true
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
                        val spotlightSenderAvatar = if (isMineTarget) {
                            currentUser.avatarUrl?.takeIf { it.isNotBlank() }
                        } else {
                            peerProfiles[targetMsg.senderId]?.avatarUrl?.takeIf { it.isNotBlank() }
                                ?: chat.participantAvatars[targetMsg.senderId]?.takeIf { it.isNotBlank() }
                        }
                        val spotlightSenderName = if (isMineTarget) {
                            currentUser.displayName.ifBlank { targetMsg.senderName.ifBlank { "Tú" } }
                        } else {
                            peerProfiles[targetMsg.senderId]?.displayName?.takeIf { it.isNotBlank() }
                                ?: targetMsg.senderName.ifBlank { ChatViewModel.resolveChatDisplayTitle(chat, currentUser.userId) }
                        }
                        ChatMessageBubbleBody(
                            msg = targetMsg,
                            chat = chat,
                            isMine = isMineTarget,
                            currentUser = currentUser,
                            senderAvatarUrl = spotlightSenderAvatar,
                            senderDisplayName = spotlightSenderName,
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
                            canForward = ChatViewModel.canForwardMessage(targetMsg),
                            isStarred = targetMsg.id in starredMessageIds,
                            isPinned = chat.pinnedMessageId == targetMsg.id,
                            onTogglePin = if (targetMsg.deletedForEveryone != true && targetMsg.bombDurationSec == null) {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (chat.pinnedMessageId == targetMsg.id) {
                                        chatViewModel.unpinMessage(chat.id)
                                    } else {
                                        chatViewModel.pinMessage(chat.id, targetMsg)
                                    }
                                    spotlightTarget = null
                                }
                            } else {
                                null
                            },
                            onTranslate = if (canCopyText && targetMsg.text.isNotBlank()) {
                                {
                                    assistantViewModel.translateChatMessage(
                                        modelChoice = aiModelChoice,
                                        messageId = targetMsg.id,
                                        text = targetMsg.text,
                                        targetLanguage = AiTargetLanguage.SPANISH
                                    )
                                    spotlightTarget = null
                                }
                            } else {
                                null
                            },
                            onToggleStar = if (targetMsg.deletedForEveryone != true && targetMsg.bombDurationSec == null) {
                                {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    chatViewModel.toggleStarMessage(chat, title, targetMsg)
                                    spotlightTarget = null
                                }
                            } else {
                                null
                            },
                            onReply = {
                                editingMessage = null
                                replyToMessage = targetMsg
                                spotlightTarget = null
                            },
                            onForward = {
                                forwardingMessage = targetMsg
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

    if (showDisappearingSheet) {
        DisappearingMessagesSheet(
            currentDurationSec = chat.disappearingDurationSec,
            onDismiss = { showDisappearingSheet = false },
            onSelectOption = { option ->
                chatViewModel.setDisappearingDuration(chat.id, option)
            }
        )
    }

    if (showSafetyCodeDialog) {
        VybSafetyCodeDialog(
            chatTitle = title,
            chatId = chat.id,
            participantUids = chat.participantUids,
            onDismiss = { showSafetyCodeDialog = false }
        )
    }

    if (showGroupControlsSheet && chat.chatType == "group") {
        GroupControlsSheet(
            chat = chat,
            currentUserId = currentUser.userId,
            onDismiss = { showGroupControlsSheet = false },
            onSaveControls = { desc, onlyAdmins, admins ->
                chatViewModel.updateGroupControls(
                    chatId = chat.id,
                    groupDescription = desc,
                    onlyAdminsCanSend = onlyAdmins,
                    adminUids = admins
                )
            },
            onRegenerateInviteCode = {
                chatViewModel.updateGroupControls(
                    chatId = chat.id,
                    regenerateInviteCode = true
                )
            },
            onCopyInviteCode = { link ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Enlace VYB", link))
                Toast.makeText(context, "Enlace de invitación copiado", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showCopilotSheet) {
        VybAiCopilotSheet(
            draftText = messageDraft,
            isLoadingSuggestions = assistantUiState.isCopilotLoading,
            isRewritingDraft = assistantUiState.isRewritingDraft,
            suggestions = assistantUiState.copilotSuggestions,
            errorMessage = assistantUiState.copilotError,
            onDismiss = { showCopilotSheet = false },
            onRefreshSuggestions = {
                assistantViewModel.loadChatCopilot(
                    modelChoice = aiModelChoice,
                    messages = visibleMessages,
                    currentUserId = currentUser.userId
                )
            },
            onInsertReply = { reply ->
                messageDraft = reply
            },
            onSendReplyNow = { reply ->
                requestScrollToBottomAfterSend()
                chatViewModel.sendMessageOrCommand(
                    chat = chat,
                    sender = currentUser,
                    senderPhone = privateUser?.phone,
                    rawText = reply,
                    bombDurationSec = null,
                    senderBank = "",
                    onMentionAssistant = {}
                )
            },
            onRewriteDraft = { mode ->
                assistantViewModel.rewriteComposerDraft(
                    modelChoice = aiModelChoice,
                    draftText = messageDraft,
                    mode = mode,
                    onRewritten = { rewritten -> messageDraft = rewritten }
                )
            },
            onTriggerSinpeAction = { action ->
                val amount = action.amountColones ?: 0L
                if (amount > 0L) {
                    requestScrollToBottomAfterSend()
                    chatViewModel.sendBillSplit(
                        chat = chat,
                        sender = currentUser,
                        title = action.title,
                        subtotalColones = amount,
                        includeServiceTenPercent = false,
                        splitCount = chat.participantUids.size.coerceAtLeast(2),
                        itemBreakdown = emptyList(),
                        receiptPreviewData = null
                    )
                } else {
                    showBillSplitterSheet = true
                }
            }
        )
    }

    if (showBlockPeerConfirmDialog && peerUid != null) {
        com.example.ui.components.VybConfirmDialog(
            title = "Bloquear a $title",
            message = "No recibirás mensajes ni llamadas de esta persona. Puedes desbloquearla en cualquier momento.",
            confirmText = "Bloquear",
            icon = Icons.Filled.Block,
            isDestructive = true,
            onConfirm = {
                showBlockPeerConfirmDialog = false
                onBlockUser(peerUid, title)
            },
            onDismiss = { showBlockPeerConfirmDialog = false }
        )
    }

    if (showDeleteChatDialog) {
        VybGlassAlertDialog(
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

    if (showMediaGallerySheet) {
        ChatMediaGallerySheet(
            chatTitle = title,
            messages = visibleMessages,
            canLoadOlderMessages = canLoadOlderMessages,
            isLoadingOlderMessages = isLoadingOlderMessages,
            onLoadOlderMessages = { chatViewModel.loadOlderMessages() },
            onOpenMediaMessage = { mediaMsg -> activeLightboxMsgId = mediaMsg.id },
            onOpenDocumentMessage = { docMsg ->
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
            onJumpToMessage = { targetMsg ->
                val idx = visibleMessages.indexOfFirst { it.id == targetMsg.id }
                if (idx >= 0) {
                    scope.launch { scrollToVisibleMessageIndex(idx) }
                }
            },
            onDismiss = { showMediaGallerySheet = false }
        )
    }

    if (showStarredMessagesSheet) {
        StarredMessagesSheet(
            title = "Mensajes destacados",
            subtitle = title,
            messages = chatStarredMessages,
            showChatBadge = false,
            onSelectMessage = { starredItem ->
                showStarredMessagesSheet = false
                val targetId = starredItem.messageId.ifBlank { starredItem.id }
                val idx = visibleMessages.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    scope.launch { scrollToVisibleMessageIndex(idx) }
                } else {
                    Toast.makeText(
                        context,
                        "Mensaje anterior al historial cargado en pantalla.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onUnstar = { starredItem ->
                chatViewModel.unstarMessage(starredItem.messageId.ifBlank { starredItem.id })
            },
            onDismiss = { showStarredMessagesSheet = false }
        )
    }

    forwardingMessage?.let { srcMessage ->
        val availableChats = (allChatsState as? UiState.Success)?.data ?: listOf(chat)
        ForwardMessageSheet(
            sourceMessage = srcMessage,
            chats = availableChats,
            currentUserId = currentUser.userId,
            isForwarding = isForwardingMessage,
            onConfirmForward = { targets ->
                isForwardingMessage = true
                chatViewModel.forwardMessageToChats(
                    sourceMessage = srcMessage,
                    targetChats = targets,
                    sender = currentUser
                ) { sentCount, _ ->
                    isForwardingMessage = false
                    forwardingMessage = null
                    if (sentCount > 0) {
                        val feedback = if (sentCount == 1) {
                            "Mensaje reenviado a 1 chat"
                        } else {
                            "Mensaje reenviado a $sentCount chats"
                        }
                        Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = {
                if (!isForwardingMessage) forwardingMessage = null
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
        dayDiff <= 0 -> "Últ. vez ${timeFmt.format(lastSeenDate)}"
        dayDiff == 1 -> "Últ. vez ayer"
        else -> {
            val dateFmt = SimpleDateFormat("d MMM", Locale.Builder().setLanguage("es").setRegion("CR").build())
                .apply { timeZone = tz }
            "Últ. vez ${dateFmt.format(lastSeenDate)}"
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
                                    "Mensaje bomba · ${selectedBombSec}s al abrir"
                                } else {
                                    "Mensaje bomba"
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

    VybGlassAlertDialog(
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
    senderAvatarUrl: String? = null,
    senderDisplayName: String = "",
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
    onToggleYouTubePlay: (String?) -> Unit = {},
    activeSoundStickerMsgId: String? = null,
    onToggleSoundSticker: (String) -> Unit = {},
    searchQuery: String = "",
    isSearchFocused: Boolean = false,
    voicePlaybackSpeed: Float = 1.0f,
    onCycleVoiceSpeed: (() -> Unit)? = null,
    isStarred: Boolean = false,
    onJumpToMessage: (String) -> Unit = {},
    aiTranslation: AiTranslationResult? = null,
    isTranslating: Boolean = false,
    translationError: String? = null,
    onTranslateToLanguage: (AiTargetLanguage) -> Unit = {},
    onDismissTranslation: () -> Unit = {},
    voiceTranscription: AiVoiceTranscription? = null,
    isTranscribingVoice: Boolean = false,
    voiceTranscriptionError: String? = null,
    onRequestTranscribeVoice: () -> Unit = {}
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
            val isAudioBubble = msg.messageType == "media" && msg.mediaType == "audio"
            val isGifBubble = !isBombArmed && msg.isVybGifMessage()
            val isImageStickerBubble = !isBombArmed && msg.isVybImageStickerMessage()
            val isVideoStickerBubble = !isBombArmed && msg.isVybVideoStickerMessage()
            val useDarkGlassForeground = isMine || isBombArmed
            val isVisualMediaBubble = !isBombArmed &&
                !isGifBubble &&
                !isImageStickerBubble &&
                !isVideoStickerBubble &&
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
                    if (isStarred) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Mensaje destacado",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(11.dp)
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

            if (isGifBubble) {
                ChatGifMessageContent(
                    msg = msg,
                    isMine = isMine,
                    isSpotlightPreview = isSpotlightPreview,
                    loadFullMediaFile = loadFullMediaFile,
                    onDoubleTap = onDoubleTapBubble,
                    onLongPress = onLongPressBubble,
                    timestampContent = { MetaTimestampAndChecks(overPhoto = true) }
                )
            } else if (isImageStickerBubble) {
                ChatFramelessStickerMessageContent(
                    msg = msg,
                    isMine = isMine,
                    isSpotlightPreview = isSpotlightPreview,
                    loadFullMediaFile = loadFullMediaFile,
                    onDoubleTap = onDoubleTapBubble,
                    onLongPress = onLongPressBubble,
                    timestampContent = { MetaTimestampAndChecks(overPhoto = true) }
                )
            } else if (isVideoStickerBubble) {
                ChatVideoSoundStickerMessageContent(
                    msg = msg,
                    isMine = isMine,
                    isSoundPlaying = activeSoundStickerMsgId == msg.id,
                    isSpotlightPreview = isSpotlightPreview,
                    loadFullMediaFile = loadFullMediaFile,
                    onToggleSound = { onToggleSoundSticker(msg.id) },
                    onDoubleTap = onDoubleTapBubble,
                    onLongPress = onLongPressBubble,
                    timestampContent = { MetaTimestampAndChecks(overPhoto = true) }
                )
            } else if (isVisualMediaBubble) {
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
                        if (msg.forwarded == true) {
                            Row(
                                modifier = Modifier.padding(start = 9.dp, end = 9.dp, top = 4.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Forward,
                                    contentDescription = null,
                                    tint = if (isMine) Color.White.copy(alpha = 0.82f) else vybColors.secondaryText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = stringResource(R.string.chat_forwarded_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = if (isMine) Color.White.copy(alpha = 0.82f) else vybColors.secondaryText
                                )
                            }
                        }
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
                                val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
                                val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer
                                val highlightedCaption = remember(customMediaCaption, searchQuery, highlightBg, highlightFg) {
                                    buildHighlightedSearchAnnotatedString(
                                        text = customMediaCaption,
                                        query = searchQuery,
                                        highlightBackground = highlightBg,
                                        highlightTextColor = highlightFg
                                    )
                                }
                                Text(
                                    text = highlightedCaption,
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
                    if (msg.forwarded == true) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Forward,
                                contentDescription = null,
                                tint = if (isMine) Color.White.copy(alpha = 0.80f) else vybColors.secondaryText,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = stringResource(R.string.chat_forwarded_label),
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                color = if (isMine) Color.White.copy(alpha = 0.80f) else vybColors.secondaryText
                            )
                        }
                    }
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
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                    senderAvatarUrl = senderAvatarUrl,
                                    senderName = senderDisplayName.ifBlank { msg.senderName },
                                    playbackSpeed = voicePlaybackSpeed,
                                    onCycleSpeed = if (isSpotlightPreview) null else onCycleVoiceSpeed,
                                    onTogglePlay = { if (!isSpotlightPreview) onToggleAudioPlay(msg) },
                                    onSeek = { fraction -> if (!isSpotlightPreview) onSeekAudio(msg, fraction) }
                                )
                                if (!isSpotlightPreview && !msg.mediaId.isNullOrBlank()) {
                                    InlineVoiceTranscriptionCard(
                                        transcription = voiceTranscription,
                                        isLoading = isTranscribingVoice,
                                        errorMessage = voiceTranscriptionError,
                                        isFromMe = useDarkGlassForeground,
                                        onRequestTranscribe = onRequestTranscribeVoice
                                    )
                                }
                            }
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
                            if (msg.hasStructuredReply()) {
                                StructuredReplyQuoteCard(
                                    senderName = msg.replyToSenderName.orEmpty(),
                                    previewText = msg.replyToPreview.orEmpty(),
                                    isFromMe = useDarkGlassForeground,
                                    onClick = {
                                        if (!isSpotlightPreview) {
                                            msg.replyToMessageId?.let(onJumpToMessage)
                                        }
                                    }
                                )
                                Spacer(Modifier.height(6.dp))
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
                                                            useDarkGlassForeground = useDarkGlassForeground,
                                                            searchQuery = searchQuery
                                                        )
                                                    }
                                                )
                                            } else {
                                                QuotedOrPlainMessageText(
                                                    rawText = displayBodyText,
                                                    useDarkGlassForeground = useDarkGlassForeground,
                                                    searchQuery = searchQuery
                                                )
                                            }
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
                                                        useDarkGlassForeground = useDarkGlassForeground,
                                                        searchQuery = searchQuery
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
                                                useDarkGlassForeground = useDarkGlassForeground,
                                                searchQuery = searchQuery
                                            )
                                        }
                                    }
                                }
                                if (!isSpotlightPreview && (isTranslating || aiTranslation != null || !translationError.isNullOrBlank())) {
                                    Spacer(Modifier.height(6.dp))
                                    InlineAiTranslationCard(
                                        result = aiTranslation,
                                        isLoading = isTranslating,
                                        errorMessage = translationError,
                                        isFromMe = useDarkGlassForeground,
                                        onChangeLanguage = onTranslateToLanguage,
                                        onDismiss = onDismissTranslation
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(if (isBombArmed) 6.dp else if (isAudioBubble) 1.dp else 5.dp))
                    val hasBombIndicator = msg.bombDurationSec != null
                    Row(
                        modifier = (if (isBombArmed || hasBombIndicator) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.align(Alignment.End)
                        }).then(if (isSpotlightPreview) Modifier else Modifier.testTag("msg_meta_row_${msg.id}")),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = if (isBombArmed || hasBombIndicator) Arrangement.SpaceBetween else Arrangement.spacedBy(5.dp)
                    ) {
                        if (msg.bombDurationSec != null) {
                            VybBombIndicatorRow(
                                isTriggered = msg.bombTriggeredAt != null,
                                durationSec = msg.bombDurationSec,
                                remainingSecFloat = remainingBombSecFloat,
                                stage = bombStage
                            )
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
                val bubblePaddingH = if (isAudioBubble) 8.dp else 13.dp
                val bubblePaddingV = if (isAudioBubble) 5.dp else 13.dp
                Surface(
                    shape = bubbleShape,
                    color = if (isMine) Color.Transparent else incomingTextBubbleBg,
                    border = when {
                        isSearchFocused -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                        isMine -> BorderStroke(0.85.dp, vybColors.senderBubbleBorder)
                        else -> BorderStroke(1.dp, vybColors.incomingBubbleBorder)
                    },
                    tonalElevation = if (isMine) 0.dp else 2.dp,
                    shadowElevation = if (isMine) 1.5.dp else 2.5.dp,
                    modifier = Modifier
                        .widthIn(max = if (isAudioBubble) 284.dp else 300.dp)
                        .animateContentSize(
                            spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                        )
                ) {
                    Box(
                        modifier = if (isMine) {
                            Modifier
                                .background(vybColors.senderBubbleBrush)
                                .padding(horizontal = bubblePaddingH, vertical = bubblePaddingV)
                        } else {
                            Modifier.padding(horizontal = bubblePaddingH, vertical = bubblePaddingV)
                        }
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
    useDarkGlassForeground: Boolean,
    searchQuery: String = ""
) {
    val vybColors = LocalVybColors.current
    val parsed = remember(rawText) { parseQuotedReplyText(rawText) }
    val primaryTextColor = if (useDarkGlassForeground) Color.White else MaterialTheme.colorScheme.onSurface

    val highlightBg = MaterialTheme.colorScheme.tertiaryContainer
    val highlightFg = MaterialTheme.colorScheme.onTertiaryContainer

    if (parsed == null) {
        val highlighted = remember(rawText, searchQuery, highlightBg, highlightFg) {
            buildHighlightedSearchAnnotatedString(
                text = rawText,
                query = searchQuery,
                highlightBackground = highlightBg,
                highlightTextColor = highlightFg
            )
        }
        Text(
            text = highlighted,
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
        val highlightedBody = remember(parsed.bodyText, searchQuery, highlightBg, highlightFg) {
            buildHighlightedSearchAnnotatedString(
                text = parsed.bodyText,
                query = searchQuery,
                highlightBackground = highlightBg,
                highlightTextColor = highlightFg
            )
        }
        Text(
            text = highlightedBody,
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
