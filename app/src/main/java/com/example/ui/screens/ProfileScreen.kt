package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AuthCredentialHelper
import com.example.core.BitmapMemoryCache
import com.example.core.LocationAutocompleteHelper
import com.example.core.LocationSuggestion
import com.example.core.vybAutofill
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SinpeVisibility
import com.example.data.model.UiState
import com.example.data.model.VybConstants
import com.example.ui.components.CostaRicaPhoneVisualTransformation
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FeedShimmerSkeleton
import com.example.ui.components.PostCommentsModalSheet
import com.example.ui.components.ProfileBackgroundPreset
import com.example.ui.components.ProfileFullScreenBackground
import com.example.ui.components.ProfileGradientPreset
import com.example.ui.components.ProfileMediaCoverBanner
import com.example.ui.components.UserStatusBadge
import com.example.ui.components.resolveVisibleUserStatus
import com.example.ui.components.VybPostCard
import com.example.ui.components.VybPrimaryGradientButton
import com.example.ui.components.VybRoundedSquareAvatar
import com.example.ui.components.ZoomableMediaLightbox
import com.example.ui.components.formatCostaRicaPhone
import com.example.ui.components.sharePostExternally
import com.example.ui.components.statusRingColorFor
import com.example.ui.components.statusTextColorFor
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybDeepViolet
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.FeedViewModel
import com.example.ui.viewmodel.ProfileViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    profileViewModel: ProfileViewModel,
    feedViewModel: FeedViewModel,
    publicUser: PublicUser,
    privateUser: PrivateUser?,
    isAccountVerified: Boolean,
    fcmToken: String? = null,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    availableUpdate: com.example.core.AppReleaseInfo? = null,
    onInstallAvailableUpdate: (com.example.core.AppReleaseInfo) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    isCheckingForUpdates: Boolean = false,
    updateCheckStatusLabel: String? = null,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    val themeMode by profileViewModel.themeMode.collectAsStateWithLifecycle()
    val aiModel by profileViewModel.aiModelChoice.collectAsStateWithLifecycle()
    val privateLocationEnabled by profileViewModel.privateLocationEnabled.collectAsStateWithLifecycle()
    val instantBackgroundAlertsEnabled by profileViewModel.instantBackgroundAlertsEnabled.collectAsStateWithLifecycle()
    val privateLocation by profileViewModel.privateLocation.collectAsStateWithLifecycle()
    val blockedProfiles by profileViewModel.blockedProfiles.collectAsStateWithLifecycle()
    val blockedPhones by profileViewModel.blockedPhones.collectAsStateWithLifecycle()
    val accountLinkingState by profileViewModel.accountLinkingState.collectAsStateWithLifecycle()
    val isSaving by profileViewModel.isSaving.collectAsStateWithLifecycle()
    val coverUploadProgress by profileViewModel.coverUploadProgress.collectAsStateWithLifecycle()

    val myPostsState by feedViewModel.myPostsState.collectAsStateWithLifecycle()
    val savedPostsState by feedViewModel.savedPostsState.collectAsStateWithLifecycle()
    val bookmarks by feedViewModel.bookmarkedPostIds.collectAsStateWithLifecycle()
    val comments by feedViewModel.commentsState.collectAsStateWithLifecycle()
    val authorProfiles by feedViewModel.authorProfiles.collectAsStateWithLifecycle()

    var settingsPage by remember { mutableStateOf<ProfileSettingsPage?>(null) }
    var selectedContentTab by remember { mutableIntStateOf(0) } // 0 = Publicaciones, 1 = Guardados
    var showEditModal by remember { mutableStateOf(false) }
    var pendingCoverUri by remember { mutableStateOf<Uri?>(null) }
    var wasUploadingCover by remember { mutableStateOf(false) }
    var showMoodSheet by remember { mutableStateOf(false) }
    var showPasswordModal by remember { mutableStateOf(false) }
    var activeCommentsPost by remember { mutableStateOf<Post?>(null) }
    var lightboxMedia by remember { mutableStateOf<Triple<String, String?, String?>?>(null) }
    var pendingDeletePost by remember { mutableStateOf<Post?>(null) }
    var pendingDeleteComment by remember { mutableStateOf<Pair<String, PostComment>?>(null) }

    LaunchedEffect(coverUploadProgress) {
        if (coverUploadProgress != null) {
            wasUploadingCover = true
        } else if (wasUploadingCover) {
            wasUploadingCover = false
            pendingCoverUri = null
        }
    }

    val formattedPhone = remember(privateUser?.phone, privateUser?.phoneNumber) {
        formatCostaRicaPhone(privateUser?.phoneNumber ?: privateUser?.phone)
    }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            profileViewModel.uploadAvatar(context, uri, publicUser, privateUser, isAccountVerified)
        }
    }

    val coverPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingCoverUri = uri
            showEditModal = false
            settingsPage = ProfileSettingsPage.APPEARANCE
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            profileViewModel.uploadProfileBackgroundPhoto(context, uri)
        }
    }

    val chatWallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            profileViewModel.uploadChatWallpaperPhoto(context, uri)
        }
    }

    val openCommentsForPost: (Post) -> Unit = { post ->
        activeCommentsPost = post
        feedViewModel.openComments(post.id)
    }

    val sharePostAction: (Post) -> Unit = { post ->
        sharePostExternally(context, post) {
            feedViewModel.sharePost(post.id)
        }
    }

    AnimatedContent(
        targetState = settingsPage != null,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
        label = "profile_vs_settings_nav"
    ) { inSettings ->
        if (inSettings) {
            ProfileSettingsNavigator(
                currentPage = settingsPage ?: ProfileSettingsPage.LIST,
                onSelectPage = { page ->
                    if (page == ProfileSettingsPage.ACCOUNT) {
                        profileViewModel.refreshLinkedProviders()
                    }
                    settingsPage = page
                },
                onCloseSettings = { settingsPage = null },
                publicUser = publicUser,
                privateUser = privateUser,
                formattedPhone = formattedPhone,
                accountLinkingState = accountLinkingState,
                onLinkEmailPassword = { email, pass, onDone ->
                    profileViewModel.linkEmailPasswordProvider(context, email, pass, onDone)
                },
                onLinkGoogle = { activity ->
                    profileViewModel.linkGoogleProvider(activity)
                },
                onSendPhoneLinkOtp = { activity, digits ->
                    profileViewModel.sendPhoneLinkOtp(activity, digits)
                },
                onVerifyPhoneLinkOtp = { code, onDone ->
                    profileViewModel.verifyAndLinkPhoneOtp(code, onDone)
                },
                onCancelPhoneLink = { profileViewModel.cancelPhoneLinkFlow() },
                onUnlinkProvider = { providerId -> profileViewModel.unlinkProvider(providerId) },
                availableUpdate = availableUpdate,
                onInstallAvailableUpdate = onInstallAvailableUpdate,
                onCheckForUpdates = onCheckForUpdates,
                isCheckingForUpdates = isCheckingForUpdates,
                updateCheckStatusLabel = updateCheckStatusLabel,
                themeMode = themeMode,
                onSelectThemeMode = { profileViewModel.setThemeMode(it) },
                isSavingAppearance = isSaving,
                coverUploadProgress = coverUploadProgress,
                pendingCoverUri = pendingCoverUri,
                onSelectBackgroundPreset = { presetKey ->
                    profileViewModel.selectProfileBackgroundPreset(presetKey)
                },
                onPickCustomBackgroundImage = {
                    backgroundPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onPickCoverMedia = {
                    coverPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                    )
                },
                onConfirmPendingCover = { uri, startMs ->
                    profileViewModel.uploadCoverMedia(
                        context = context,
                        uri = uri,
                        previousVideoMediaId = publicUser.coverVideoMediaId,
                        coverStartMs = startMs
                    )
                },
                onClearPendingCover = { pendingCoverUri = null },
                onSelectGradientPreset = { presetKey ->
                    profileViewModel.selectProfileGradientPreset(presetKey)
                },
                onSelectChatWallpaperPreset = { presetKey ->
                    profileViewModel.selectChatWallpaperPreset(presetKey)
                },
                onPickCustomChatWallpaper = {
                    chatWallpaperPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onResetVisualPersonalization = {
                    profileViewModel.resetProfileAppearance()
                },
                privateLocationEnabled = privateLocationEnabled,
                privateLocation = privateLocation,
                onEnablePrivateLocation = { profileViewModel.refreshPrivateLocation(context) },
                onDisablePrivateLocation = { profileViewModel.disablePrivateLocation() },
                aiModel = aiModel,
                onSelectAiModel = { profileViewModel.setAiModelChoice(it) },
                onUpdatePrivacySettings = { r, s, snd, c, splitAlerts ->
                    profileViewModel.updatePrivacySettings(r, s, snd, c, splitAlerts)
                },
                instantBackgroundAlertsEnabled = instantBackgroundAlertsEnabled,
                onToggleInstantBackgroundAlerts = { enabled ->
                    profileViewModel.setInstantBackgroundAlertsEnabled(context, enabled)
                },
                onUpdateGranularPrivacy = { lastSeen, onlineStatus, stories ->
                    profileViewModel.updateGranularPrivacyVisibility(lastSeen, onlineStatus, stories)
                },
                onUpdateLiveLocationPrivacy = { scope, durationMin, showDistance ->
                    profileViewModel.updateLiveLocationPrivacy(scope, durationMin, showDistance)
                },
                blockedProfiles = blockedProfiles,
                blockedPhones = blockedPhones,
                onUnblockUser = { profileViewModel.unblockUser(it) },
                onUnblockPhone = { profileViewModel.unblockPhone(it) },
                onBlockByIdentifier = { query, cb -> profileViewModel.blockByIdentifier(query, cb) },
                onOpenPasswordModal = { showPasswordModal = true },
                onSignOut = onSignOut,
                isExpanded = isExpanded
            )
        } else {
            val activeBgPreset = remember(publicUser.profileBackgroundPreset, publicUser.profileBackgroundUrl) {
                val parsed = ProfileBackgroundPreset.fromKey(publicUser.profileBackgroundPreset)
                if (parsed == ProfileBackgroundPreset.CUSTOM && publicUser.profileBackgroundUrl.isNullOrBlank()) {
                    ProfileBackgroundPreset.DEFAULT
                } else parsed
            }
            val hasCustomBg = activeBgPreset != ProfileBackgroundPreset.DEFAULT
            val gradientPreset = remember(publicUser.profileGradientPreset) {
                ProfileGradientPreset.fromKey(publicUser.profileGradientPreset)
            }
            val identityCardBg = MaterialTheme.colorScheme.surface

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                // Global reactive theme background is rendered at the app root (VybMainScaffold)

                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = if (isExpanded) 1040.dp else 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Prominent Profile Identity Card with Taller Looping Video/Photo Cover, Top-Right Settings Gear & Balanced Avatar Overlap
                    item {
                        Card(
                            shape = RoundedCornerShape(26.dp),
                            colors = CardDefaults.cardColors(containerColor = identityCardBg),
                            elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
                            border = BorderStroke(
                                1.dp,
                                if (vybColors.isDark) vybColors.neonBorder.copy(alpha = 0.72f) else vybColors.hairlineBorder
                            ),
                            modifier = Modifier.testTag("profile_identity_card")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                // Full-bleed Photo/Video Cover Banner with Organic Fade + Settings Action & Overlapping Rounded-Square Avatar
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    ProfileMediaCoverBanner(
                                        coverPhotoUrl = publicUser.coverPhotoUrl,
                                        coverVideoMediaId = publicUser.coverVideoMediaId,
                                        loadFullMediaFile = { id -> feedViewModel.loadFullMediaFile(context, id) },
                                        blendTargetColor = identityCardBg,
                                        isDark = vybColors.isDark,
                                        height = 224.dp,
                                        topCornerRadius = 26.dp,
                                        uploadProgress = coverUploadProgress,
                                        editable = true,
                                        onEditClick = {
                                            coverPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                            )
                                        },
                                        onSettingsClick = { settingsPage = ProfileSettingsPage.LIST },
                                        showSettingsUpdateBadge = availableUpdate != null
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 20.dp, end = 16.dp, top = 168.dp),
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(contentAlignment = Alignment.BottomEnd) {
                                            Surface(
                                                shape = RoundedCornerShape(26.dp),
                                                color = identityCardBg,
                                                modifier = Modifier.padding(2.dp)
                                            ) {
                                                VybRoundedSquareAvatar(
                                                    avatarUrl = publicUser.avatarUrl,
                                                    displayName = publicUser.displayName,
                                                    size = 92.dp,
                                                    cornerRadius = 24.dp,
                                                    showGradientRing = true,
                                                    statusText = null,
                                                    modifier = Modifier
                                                        .padding(3.dp)
                                                        .testTag("profile_rounded_square_avatar")
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color.Transparent,
                                                border = BorderStroke(2.dp, identityCardBg),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(vybColors.accentBrush)
                                            ) {
                                                IconButton(
                                                    onClick = {
                                                        avatarPicker.launch(
                                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                        )
                                                    },
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("profile_change_avatar_button")
                                                ) {
                                                    Icon(
                                                        Icons.Filled.CameraAlt,
                                                        contentDescription = "Cambiar foto de perfil",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 6.dp)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(vybColors.accentBrush)
                                                .clickable { showEditModal = true }
                                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                                .testTag("profile_edit_button"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "Editar perfil",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Centered Identity Block: Display Name -> Active Status Capsule -> Prominent @username -> Subtle Phone
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = publicUser.displayName,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        val displayFreeStatus = remember(publicUser.quickStatus) {
                                            com.example.ui.components.extractDisplayQuickStatus(publicUser.quickStatus)
                                        }
                                        if (displayFreeStatus.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                                                modifier = Modifier.testTag("profile_active_status_badge")
                                            ) {
                                                Text(
                                                    text = displayFreeStatus,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = "@${publicUser.username}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("profile_username_text")
                                            )
                                            if (!formattedPhone.isNullOrBlank()) {
                                                Text(
                                                    text = formattedPhone,
                                                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                                    fontWeight = FontWeight.Normal,
                                                    color = vybColors.secondaryText.copy(alpha = 0.78f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.testTag("profile_phone_text")
                                                )
                                            }
                                        }
                                    }

                                    // Bio block
                                    if (!publicUser.bio.isNullOrBlank()) {
                                        Text(
                                            text = publicUser.bio,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.92f)
                                        )
                                    }

                                    // Organized 3-Column Stats & Location Strip (supports Instagram-style Gradients)
                                    val statsUsesGradient = gradientPreset.isGradientStyled
                                    val statPrimaryInk = if (statsUsesGradient) Color.White else MaterialTheme.colorScheme.onSurface
                                    val statSecondaryInk = if (statsUsesGradient) Color.White.copy(alpha = 0.84f) else vybColors.secondaryText
                                    val statTileBorder = if (statsUsesGradient) {
                                        BorderStroke(1.dp, gradientPreset.borderColor(vybColors.isDark))
                                    } else {
                                        BorderStroke(1.dp, vybColors.hairlineBorder)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .testTag("profile_stats_row"),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (statsUsesGradient) Color.Transparent else vybColors.nestedSurface,
                                            border = statTileBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("profile_stat_posts")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(
                                                        if (statsUsesGradient) {
                                                            Modifier.background(gradientPreset.cardBrush(vybColors.isDark))
                                                        } else Modifier
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                val resolvedPostsCount = (myPostsState as? UiState.Success)?.data?.size
                                                    ?: publicUser.postsCount.toInt()
                                                Text(
                                                    text = resolvedPostsCount.toString(),
                                                    style = MaterialTheme.typography.titleMedium.merge(VybMonoTabularStyle),
                                                    fontWeight = FontWeight.Bold,
                                                    color = statPrimaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = "Posts",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statSecondaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (statsUsesGradient) Color.Transparent else vybColors.nestedSurface,
                                            border = statTileBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("profile_stat_saved")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(
                                                        if (statsUsesGradient) {
                                                            Modifier.background(gradientPreset.cardBrush(vybColors.isDark))
                                                        } else Modifier
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = bookmarks.size.toString(),
                                                    style = MaterialTheme.typography.titleMedium.merge(VybMonoTabularStyle),
                                                    fontWeight = FontWeight.Bold,
                                                    color = statPrimaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    text = "Guardados",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = statSecondaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (statsUsesGradient) Color.Transparent else vybColors.nestedSurface,
                                            border = statTileBorder,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .testTag("profile_stat_location")
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .then(
                                                        if (statsUsesGradient) {
                                                            Modifier.background(gradientPreset.cardBrush(vybColors.isDark))
                                                        } else Modifier
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = publicUser.locationLabel?.takeIf { it.isNotBlank() } ?: "Costa Rica",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = statPrimaryInk,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    textAlign = TextAlign.Center
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.LocationOn,
                                                        contentDescription = null,
                                                        tint = if (statsUsesGradient) Color.White else vybColors.sageGreen,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "Ubicación",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = statSecondaryInk,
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

                    // Compact Remote Update Banner — Shown ONLY when a newer app version is available
                    if (availableUpdate != null) {
                        item(key = "profile_update_available_banner") {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(
                                    alpha = if (vybColors.isDark) 0.26f else 0.50f
                                ),
                                border = BorderStroke(
                                    1.25.dp,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.60f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_update_available_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.SystemUpdate,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Actualización disponible",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val versionLabel = availableUpdate.versionName
                                            .ifBlank { "código ${availableUpdate.versionCode}" }
                                        Text(
                                            text = "VYB $versionLabel lista para instalar",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vybColors.secondaryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { onInstallAvailableUpdate(availableUpdate) },
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("profile_install_update_button")
                                    ) {
                                        Text(
                                            text = "Actualizar",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Minimalist Free-Text Status Section ("Tu estado ahora") — Theme-Reactive, No Predefined Colored Chips
                    item {
                        val storedStatus = remember(publicUser.quickStatus) {
                            com.example.ui.components.extractDisplayQuickStatus(publicUser.quickStatus)
                        }
                        var statusDraft by remember(storedStatus) { mutableStateOf(storedStatus) }
                        val trimmedDraft = statusDraft.trim()
                        val hasChanges = trimmedDraft != storedStatus
                        val canClear = statusDraft.isNotEmpty() || storedStatus.isNotEmpty()
                        val cardContainer = if (hasCustomBg) {
                            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = cardContainer),
                            border = BorderStroke(1.dp, vybColors.hairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_status_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Tu estado ahora",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${statusDraft.length}/${com.example.ui.components.MAX_QUICK_STATUS_LENGTH}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vybColors.secondaryText
                                    )
                                }

                                OutlinedTextField(
                                    value = statusDraft,
                                    onValueChange = { incoming ->
                                        statusDraft = incoming
                                            .replace(Regex("[\\r\\n]+"), " ")
                                            .take(com.example.ui.components.MAX_QUICK_STATUS_LENGTH)
                                    },
                                    placeholder = {
                                        Text(
                                            text = "¿Qué estás haciendo o cómo te sientes?",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = vybColors.secondaryText.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = vybColors.hairlineBorder,
                                        cursorColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("profile_free_status_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = {
                                            statusDraft = ""
                                            if (storedStatus.isNotEmpty()) {
                                                profileViewModel.updateQuickStatus("")
                                            }
                                        },
                                        enabled = canClear,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("profile_clear_status_button")
                                    ) {
                                        Text(
                                            text = "Limpiar",
                                            fontWeight = FontWeight.Medium,
                                            color = if (canClear) vybColors.secondaryText else vybColors.secondaryText.copy(alpha = 0.42f)
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            profileViewModel.updateQuickStatus(trimmedDraft)
                                        },
                                        enabled = hasChanges,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                            disabledContentColor = vybColors.secondaryText.copy(alpha = 0.5f)
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("profile_save_status_button")
                                    ) {
                                        Text(
                                            text = "Guardar",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Structured Activity Section Switcher: Publicaciones / Guardados with Gradient Border Continuity on Inactive Tab
                    item {
                        val tabsUseGradient = gradientPreset.isGradientStyled
                        val activeTabBrush = if (tabsUseGradient) {
                            gradientPreset.tabActiveBrush(vybColors.isDark)
                        } else {
                            vybColors.accentBrush
                        }
                        val inactiveTabFill = if (vybColors.isDark) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (hasCustomBg) {
                                MaterialTheme.colorScheme.surface.copy(alpha = if (vybColors.isDark) 0.88f else 0.93f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (tabsUseGradient) gradientPreset.borderColor(vybColors.isDark) else vybColors.hairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(5.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val postsSelected = selectedContentTab == 0
                                val savedSelected = selectedContentTab == 1
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(
                                            if (postsSelected) {
                                                Modifier.background(activeTabBrush)
                                            } else {
                                                Modifier
                                                    .background(inactiveTabFill)
                                                    .border(
                                                        width = 1.dp,
                                                        brush = activeTabBrush,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                            }
                                        )
                                        .clickable { selectedContentTab = 0 }
                                        .testTag("profile_tab_posts"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DynamicFeed,
                                            contentDescription = null,
                                            tint = if (postsSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Publicaciones",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (postsSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(
                                            if (savedSelected) {
                                                Modifier.background(activeTabBrush)
                                            } else {
                                                Modifier
                                                    .background(inactiveTabFill)
                                                    .border(
                                                        width = 1.dp,
                                                        brush = activeTabBrush,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                            }
                                        )
                                        .clickable { selectedContentTab = 1 }
                                        .testTag("profile_tab_saved"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.BookmarkBorder,
                                            contentDescription = null,
                                            tint = if (savedSelected) Color.White else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        val savedCount = bookmarks.size
                                        Text(
                                            text = if (savedCount > 0) "Guardados ($savedCount)" else "Guardados",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (savedSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val activePostsState = if (selectedContentTab == 0) myPostsState else savedPostsState
                    when (val pState = activePostsState) {
                        UiState.Loading -> {
                            item {
                                FeedShimmerSkeleton(itemCount = 2)
                            }
                        }
                        is UiState.Error -> {
                            item {
                                EmptyStateView(
                                    title = "No se pudo cargar esta sección",
                                    subtitle = pState.message
                                )
                            }
                        }
                        is UiState.Success -> {
                            if (pState.data.isEmpty()) {
                                item {
                                    if (selectedContentTab == 0) {
                                        EmptyStateView(
                                            title = "Aún no tienes publicaciones",
                                            subtitle = "Comparte fotos, momentos o ideas desde Inicio para verlas aquí.",
                                            modifier = Modifier.testTag("profile_empty_posts")
                                        )
                                    } else {
                                        EmptyStateView(
                                            title = "Aún no tienes publicaciones guardadas",
                                            subtitle = "Toca el ícono de marcador en cualquier publicación para guardarla en tu cuenta privada.",
                                            modifier = Modifier.testTag("profile_empty_saved")
                                        )
                                    }
                                }
                            } else if (isExpanded) {
                                val rows = pState.data.chunked(2)
                                items(
                                    items = rows,
                                    key = { pair -> pair.joinToString("_") { it.id } }
                                ) { rowPosts ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        rowPosts.forEach { post ->
                                            val liveAuthor = authorProfiles[post.authorId]
                                                ?: if (post.authorId == publicUser.userId) publicUser else null
                                            val authorStatus = resolveVisibleUserStatus(liveAuthor)
                                            val authorAvatarOverride = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() }
                                            VybPostCard(
                                                post = post,
                                                currentUserId = publicUser.userId,
                                                authorAvatarUrlOverride = authorAvatarOverride,
                                                authorStatus = authorStatus,
                                                isBookmarked = post.id in bookmarks,
                                                onReact = { reactionKey ->
                                                    feedViewModel.togglePostReaction(post, reactionKey)
                                                },
                                                onComment = { openCommentsForPost(post) },
                                                onShare = { sharePostAction(post) },
                                                onBookmark = { feedViewModel.toggleBookmark(post.id) },
                                                onDeletePost = { pendingDeletePost = post },
                                                onTagClick = { tag ->
                                                    Toast.makeText(context, "#$tag", Toast.LENGTH_SHORT).show()
                                                },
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
                                    items = pState.data,
                                    key = { it.id },
                                    contentType = { "profile_post_card" }
                                ) { post ->
                                    val liveAuthor = authorProfiles[post.authorId]
                                        ?: if (post.authorId == publicUser.userId) publicUser else null
                                    val authorStatus = resolveVisibleUserStatus(liveAuthor)
                                    val authorAvatarOverride = liveAuthor?.avatarUrl?.takeIf { it.isNotBlank() }
                                    VybPostCard(
                                        post = post,
                                        currentUserId = publicUser.userId,
                                        authorAvatarUrlOverride = authorAvatarOverride,
                                        authorStatus = authorStatus,
                                        isBookmarked = post.id in bookmarks,
                                        onReact = { reactionKey ->
                                            feedViewModel.togglePostReaction(post, reactionKey)
                                        },
                                        onComment = { openCommentsForPost(post) },
                                        onShare = { sharePostAction(post) },
                                        onBookmark = { feedViewModel.toggleBookmark(post.id) },
                                        onDeletePost = { pendingDeletePost = post },
                                        onTagClick = { tag ->
                                            Toast.makeText(context, "#$tag", Toast.LENGTH_SHORT).show()
                                        },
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
        }
    }

    if (showEditModal) {
        EditProfileDialog(
            publicUser = publicUser,
            privateUser = privateUser,
            isSaving = isSaving,
            onPickAvatar = {
                avatarPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickCover = {
                coverPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            },
            onOpenCustomizeStyle = {
                showEditModal = false
                settingsPage = ProfileSettingsPage.APPEARANCE
            },
            onSave = { name, username, phone, email, loc, bio ->
                val preservedVisibility = privateUser?.sinpeVisibility
                    ?.takeIf { it.isNotBlank() }
                    ?: SinpeVisibility.CONTACTS_ONLY.key
                profileViewModel.saveProfile(
                    displayName = name,
                    username = username,
                    sinpeBank = publicUser.sinpeBank.orEmpty(),
                    phone = phone,
                    email = email,
                    quickStatus = publicUser.quickStatus,
                    locationLabel = loc,
                    bio = bio,
                    avatarUrl = publicUser.avatarUrl,
                    isVerified = isAccountVerified,
                    sinpeVisibility = preservedVisibility,
                    onSuccess = { showEditModal = false }
                )
            },
            onDismiss = { showEditModal = false }
        )
    }

    if (showMoodSheet) {
        ProfileMoodSelectorSheet(
            currentStatus = publicUser.quickStatus,
            onSelectStatus = { newStatus ->
                profileViewModel.updateQuickStatus(newStatus)
                showMoodSheet = false
            },
            onDismiss = { showMoodSheet = false }
        )
    }

    if (showPasswordModal) {
        val requiresCurrentPassword = remember(showPasswordModal, privateUser?.hasPasswordAuth) {
            profileViewModel.hasEmailPasswordProvider()
        }
        UpdatePasswordDialog(
            username = publicUser.username,
            requiresCurrentPassword = requiresCurrentPassword,
            isSaving = isSaving,
            onConfirm = { currentPass, newPass ->
                profileViewModel.updateAccountPassword(
                    context = context,
                    currentPassword = currentPass,
                    newPassword = newPass,
                    currentPublic = publicUser,
                    currentPrivate = privateUser,
                    onSuccess = { showPasswordModal = false }
                )
            },
            onDismiss = { showPasswordModal = false }
        )
    }

    activeCommentsPost?.let { post ->
        PostCommentsModalSheet(
            post = post,
            comments = comments,
            currentUserId = publicUser.userId,
            onDismiss = {
                activeCommentsPost = null
                feedViewModel.openComments(null)
            },
            onSendComment = { text, onSent ->
                feedViewModel.addComment(post.id, publicUser, text, onSent)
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
            text = { Text("¿Deseas eliminar esta publicación por completo? Sus comentarios también se borrarán.") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeletePost = null
                        if (activeCommentsPost?.id == postToDelete.id) {
                            activeCommentsPost = null
                            feedViewModel.openComments(null)
                        }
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

    pendingDeleteComment?.let { (postId, commentToDelete) ->
        AlertDialog(
            onDismissRequest = { pendingDeleteComment = null },
            title = { Text("Eliminar comentario") },
            text = { Text("¿Deseas eliminar este comentario?") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteComment = null
                        feedViewModel.deleteComment(postId, commentToDelete)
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

@Composable
private fun EditProfileDialog(
    publicUser: PublicUser,
    privateUser: PrivateUser?,
    isSaving: Boolean,
    onPickAvatar: () -> Unit,
    onPickCover: () -> Unit,
    onOpenCustomizeStyle: () -> Unit,
    onSave: (name: String, username: String, phone: String?, email: String?, loc: String?, bio: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    var name by remember { mutableStateOf(publicUser.displayName) }
    var username by remember { mutableStateOf(publicUser.username) }
    var phone by remember {
        mutableStateOf(
            com.example.data.repository.UserRepository.normalizeCrPhone(
                privateUser?.phoneNumber ?: privateUser?.phone
            ) ?: ""
        )
    }
    var email by remember {
        mutableStateOf(
            privateUser?.email?.takeIf { !it.endsWith("@vyb.cr", ignoreCase = true) } ?: ""
        )
    }
    var loc by remember { mutableStateOf(publicUser.locationLabel ?: "") }
    var bio by remember { mutableStateOf(publicUser.bio ?: "") }

    // Predictive location autocomplete state
    var locationSuggestions by remember { mutableStateOf<List<LocationSuggestion>>(emptyList()) }
    var isSearchingLocation by remember { mutableStateOf(false) }
    var suppressNextLocationSearch by remember { mutableStateOf(true) }

    LaunchedEffect(loc) {
        if (suppressNextLocationSearch) {
            suppressNextLocationSearch = false
            return@LaunchedEffect
        }
        val query = loc.trim()
        if (query.length < 2) {
            locationSuggestions = emptyList()
            isSearchingLocation = false
            return@LaunchedEffect
        }
        isSearchingLocation = true
        delay(260L)
        val results = LocationAutocompleteHelper.search(context, query, limit = 5)
        locationSuggestions = results
        isSearchingLocation = false
    }

    val cleanEmail = email.trim()
    val emailValid = cleanEmail.isEmpty() ||
        (cleanEmail.contains("@") && cleanEmail.substringAfter("@").contains(".") && !cleanEmail.contains(" "))
    val phoneValid = phone.isEmpty() || phone.length == 8
    val usernameValid = username.length in 3..30

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Editar perfil",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar editor header row
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VybRoundedSquareAvatar(
                            avatarUrl = publicUser.avatarUrl,
                            displayName = name.ifBlank { publicUser.displayName },
                            size = 56.dp,
                            cornerRadius = 16.dp,
                            showGradientRing = true,
                            statusText = publicUser.quickStatus
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Foto de perfil",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Visible en chats, historias y publicaciones",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onPickAvatar,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("edit_profile_change_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Cambiar", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // Cover photo editor card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileCoverBanner(
                            coverPhotoUrl = publicUser.coverPhotoUrl,
                            headerAccent = statusRingColorFor(publicUser.quickStatus) ?: MaterialTheme.colorScheme.primary,
                            isDark = vybColors.isDark,
                            onChangeCover = onPickCover,
                            showActionChip = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(76.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Portada (Foto o video)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Imagen o video corto en bucle (máx. 10 s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onPickCover,
                                enabled = !isSaving,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("edit_profile_change_cover_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Portada", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                // Direct Style & Hi5 Background / Gradient Studio entry inside Edit Profile
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(
                                modifier = Modifier.size(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Personalización visual",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Fondos, portada, tema global y chats",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = onOpenCustomizeStyle,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("edit_profile_customize_button")
                        ) {
                            Text("Abrir", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Nombre visible") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_name_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { raw ->
                        username = raw.lowercase().replace(Regex("[^a-z0-9_]"), "").take(30)
                    },
                    label = { Text("@usuario") },
                    leadingIcon = { Icon(Icons.Filled.AlternateEmail, contentDescription = null) },
                    isError = !usernameValid,
                    supportingText = if (!usernameValid) {
                        { Text("Usa entre 3 y 30 caracteres (letras, números o _)") }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_username_input")
                )

                val phoneMask = remember { CostaRicaPhoneVisualTransformation() }
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(8) },
                    label = { Text("Teléfono (+506, opcional)") },
                    leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                    prefix = { Text("+506 ", style = VybMonoTabularStyle) },
                    placeholder = { Text("8888-8888", maxLines = 1, softWrap = false) },
                    visualTransformation = phoneMask,
                    isError = !phoneValid,
                    supportingText = {
                        Text(
                            text = if (!phoneValid) {
                                "Debe tener exactamente 8 dígitos (formato XXXX-XXXX)"
                            } else {
                                "Formato Costa Rica: XXXX-XXXX (8 dígitos)"
                            },
                            color = if (!phoneValid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    textStyle = VybMonoTabularStyle,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_phone_input")
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim().take(120) },
                    label = { Text("Correo electrónico (opcional)") },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    placeholder = { Text("tu@correo.com") },
                    isError = !emailValid,
                    supportingText = if (!emailValid) {
                        { Text("Ingresa un correo electrónico válido", color = MaterialTheme.colorScheme.error) }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_email_input")
                )

                // Predictive location search field ("Ciudad o zona")
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = loc,
                        onValueChange = { loc = it.take(80) },
                        label = { Text("Ciudad o zona") },
                        placeholder = { Text("Ej. San José, Escazú, Heredia...") },
                        leadingIcon = { Icon(Icons.Filled.LocationOn, contentDescription = null) },
                        trailingIcon = {
                            when {
                                isSearchingLocation -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                loc.isNotBlank() -> {
                                    IconButton(
                                        onClick = {
                                            loc = ""
                                            locationSuggestions = emptyList()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Limpiar ubicación",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_profile_location_input")
                    )

                    if (locationSuggestions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_profile_location_suggestions")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                locationSuggestions.forEachIndexed { idx, suggestion ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                suppressNextLocationSearch = true
                                                loc = suggestion.fullLabel
                                                locationSuggestions = emptyList()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = suggestion.primaryText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (suggestion.secondaryText.isNotBlank()) {
                                                Text(
                                                    text = suggestion.secondaryText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (idx < locationSuggestions.lastIndex) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(200) },
                    label = { Text("Biografía") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_bio_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        username.trim(),
                        phone,
                        cleanEmail.takeIf { it.isNotBlank() },
                        loc.trim(),
                        bio.trim()
                    )
                },
                enabled = !isSaving && name.isNotBlank() && usernameValid && phoneValid && emailValid,
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                Text(if (isSaving) "Guardando..." else "Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun UpdatePasswordDialog(
    username: String,
    requiresCurrentPassword: Boolean,
    isSaving: Boolean,
    onConfirm: (currentPassword: String?, newPassword: String) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val cleanCurrent = AuthCredentialHelper.sanitizePassword(currentPassword)
    val cleanNew = AuthCredentialHelper.sanitizePassword(newPassword)
    val cleanConfirm = AuthCredentialHelper.sanitizePassword(confirmPassword)
    val currentOk = !requiresCurrentPassword || cleanCurrent.isNotEmpty()
    val longEnough = cleanNew.length >= AuthCredentialHelper.MIN_PASSWORD_LENGTH
    val matches = cleanConfirm.isNotEmpty() && cleanNew == cleanConfirm
    val valid = currentOk && longEnough && matches

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Contraseña de acceso") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (requiresCurrentPassword) {
                        "Por seguridad, confirma tu contraseña actual antes de guardar la nueva. Se actualizará en todos tus dispositivos."
                    } else {
                        "Úsala junto con @$username, tu teléfono (+506) o tu correo para iniciar sesión en otros dispositivos."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText
                )
                if (requiresCurrentPassword) {
                    OutlinedTextField(
                        value = currentPassword,
                        onValueChange = { currentPassword = it.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH) },
                        label = { Text("Contraseña actual") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = { showCurrent = !showCurrent },
                                modifier = Modifier.testTag("profile_current_password_toggle")
                            ) {
                                Icon(
                                    imageVector = if (showCurrent) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showCurrent) "Ocultar contraseña actual" else "Mostrar contraseña actual"
                                )
                            }
                        },
                        visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next
                        ),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .vybAutofill(
                                autofillTypes = listOf(AutofillType.Password),
                                onFill = { currentPassword = it }
                            )
                            .testTag("profile_current_password_input")
                    )
                }
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH) },
                    label = { Text("Nueva contraseña") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showNew = !showNew },
                            modifier = Modifier.testTag("profile_new_password_toggle")
                        ) {
                            Icon(
                                imageVector = if (showNew) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showNew) "Ocultar" else "Mostrar"
                            )
                        }
                    },
                    visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Next
                    ),
                    supportingText = {
                        Text(
                            text = if (longEnough) "Longitud segura lista" else "Mínimo 8 caracteres (${cleanNew.length}/8)",
                            color = if (longEnough) vybColors.sinpeEmerald else vybColors.secondaryText
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .vybAutofill(
                            autofillTypes = listOf(AutofillType.NewPassword),
                            onFill = { newPassword = it }
                        )
                        .testTag("profile_new_password_input")
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH) },
                    label = { Text("Confirmar contraseña") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(
                            onClick = { showConfirm = !showConfirm },
                            modifier = Modifier.testTag("profile_confirm_password_toggle")
                        ) {
                            Icon(
                                imageVector = if (showConfirm) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showConfirm) "Ocultar" else "Mostrar"
                            )
                        }
                    },
                    visualTransformation = if (showConfirm) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done
                    ),
                    isError = confirmPassword.isNotEmpty() && !matches,
                    supportingText = {
                        val txt = when {
                            confirmPassword.isEmpty() -> "Repite tu nueva contraseña"
                            matches -> "Las contraseñas coinciden"
                            else -> "Las contraseñas no coinciden"
                        }
                        val col = when {
                            matches -> vybColors.sinpeEmerald
                            confirmPassword.isNotEmpty() -> MaterialTheme.colorScheme.error
                            else -> vybColors.secondaryText
                        }
                        Text(txt, color = col)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .vybAutofill(
                            autofillTypes = listOf(AutofillType.NewPassword),
                            onFill = { confirmPassword = it }
                        )
                        .testTag("profile_confirm_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(cleanCurrent.takeIf { requiresCurrentPassword }, cleanNew) },
                enabled = valid && !isSaving,
                modifier = Modifier.testTag("profile_save_password_button")
            ) {
                Text(if (isSaving) "Guardando..." else "Guardar clave")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileMoodSelectorSheet(
    currentStatus: String,
    onSelectStatus: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCustomInput by remember { mutableStateOf(false) }
    var customStatusDraft by remember {
        mutableStateOf(
            if (currentStatus in VybConstants.QUICK_STATUSES) "" else currentStatus
        )
    }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("profile_mood_selector_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Tu estado",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Elige cómo quieres aparecer en tu perfil y actualiza tu anillo de estado",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val rows = remember { VybConstants.QUICK_STATUSES.chunked(2) }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { status ->
                            val selected = currentStatus.equals(status, ignoreCase = true)
                            val dotColor = statusRingColorFor(status) ?: MaterialTheme.colorScheme.primary
                            val moodIcon: ImageVector = profileStatusIconFor(status)
                            Surface(
                                onClick = { onSelectStatus(status) },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 76.dp)
                                    .testTag("profile_mood_card_${status.lowercase().replace(" ", "_")}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = dotColor.copy(alpha = 0.16f),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = moodIcon,
                                                    contentDescription = null,
                                                    tint = dotColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Estado actual",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor.copy(alpha = 0.8f))
                                            )
                                        }
                                    }
                                    Text(
                                        text = status,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (showCustomInput) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = customStatusDraft,
                            onValueChange = { customStatusDraft = it.take(36) },
                            label = { Text("Estado personalizado") },
                            placeholder = { Text("Ej. En la playa, Estudiando...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_custom_mood_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showCustomInput = false },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancelar")
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    val clean = customStatusDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        onSelectStatus(clean)
                                    }
                                },
                                enabled = customStatusDraft.trim().isNotEmpty(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_save_custom_mood_button")
                            ) {
                                Text("Guardar estado")
                            }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showCustomInput = true },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("profile_open_custom_mood_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Escribir estado personalizado",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun profileStatusIconFor(status: String): ImageVector = when (status.trim().lowercase()) {
    "disponible" -> Icons.Filled.CheckCircleOutline
    "en foco" -> Icons.Filled.Psychology
    "en camino" -> Icons.Filled.DirectionsCar
    "en casa" -> Icons.Filled.Home
    "en clase" -> Icons.Filled.School
    "libre hoy" -> Icons.Filled.WbSunny
    else -> Icons.Filled.CheckCircleOutline
}

@Composable
private fun ProfileCoverBanner(
    coverPhotoUrl: String?,
    headerAccent: Color,
    isDark: Boolean,
    onChangeCover: () -> Unit,
    showActionChip: Boolean = true,
    modifier: Modifier = Modifier
) {
    val coverBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = coverPhotoUrl) {
        value = if (!coverPhotoUrl.isNullOrBlank()) {
            BitmapMemoryCache.decodeDataUriCached(
                dataUri = coverPhotoUrl,
                maxDim = 960,
                highQuality = true
            )
        } else {
            null
        }
    }

    val vybColors = LocalVybColors.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val fallbackBrush = remember(headerAccent, isDark, primaryAccent, secondaryAccent) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    headerAccent.copy(alpha = 0.42f),
                    secondaryAccent.copy(alpha = 0.36f),
                    primaryAccent.copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    headerAccent.copy(alpha = 0.28f),
                    primaryAccent.copy(alpha = 0.20f),
                    secondaryAccent.copy(alpha = 0.16f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .background(fallbackBrush)
            .clickable(onClick = onChangeCover)
    ) {
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap!!,
                contentDescription = "Foto de portada del perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom gradient scrim so overlapping avatar and edit pill pop cleanly
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.16f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.38f)
                            )
                        )
                    )
            )
        } else {
            // Soft atmospheric light glow when no custom cover photo is uploaded yet
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.42f else 0.28f)
                            )
                        )
                    )
            )
        }

        if (showActionChip) {
            Surface(
                onClick = onChangeCover,
                shape = RoundedCornerShape(999.dp),
                color = if (coverBitmap != null || isDark) {
                    Color.Black.copy(alpha = 0.56f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (coverBitmap != null || isDark) {
                        Color.White.copy(alpha = 0.24f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("profile_change_cover_button")
            ) {
                val contentTint = if (coverBitmap != null || isDark) Color.White else MaterialTheme.colorScheme.onSurface
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "Cambiar foto de portada",
                        tint = contentTint,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (coverBitmap != null) "Portada" else "Añadir portada",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = contentTint
                    )
                }
            }
        }
    }
}


