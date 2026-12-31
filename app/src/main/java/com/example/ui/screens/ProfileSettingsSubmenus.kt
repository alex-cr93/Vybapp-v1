package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ShareLocation
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Tune
import com.example.ui.components.StarredMessagesSheet
import com.example.ui.components.VybGlassAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.material.icons.filled.AdminPanelSettings
import com.example.BuildConfig
import com.example.core.AuthCredentialHelper
import com.example.core.NotificationHelper
import com.example.core.vybAutofill
import com.example.data.model.AiModelChoice
import com.example.data.model.LiveLocationScope
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PrivateLocationInfo
import com.example.data.model.PrivateUser
import com.example.data.model.PublicUser
import com.example.data.model.SafetyReportItem
import com.example.data.model.SafetyReportStatus
import com.example.data.model.StarredMessage
import com.example.data.model.ThemeMode
import com.example.data.model.VybConstants
import com.example.data.repository.UserRepository
import com.example.ui.components.CostaRicaPhoneVisualTransformation
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.LegalDocumentTab
import com.example.ui.components.LegalDocumentsDialog
import com.example.ui.components.ModerationCenterDialog
import com.example.ui.components.SmsComingSoonCard
import com.example.ui.components.ThemeSelectorRow
import com.example.ui.components.VisualPersonalizationPanel
import com.example.ui.components.VybAvatar
import com.example.ui.components.VybLogoBadge
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.PreferencesStore
import com.example.core.VybCryptoVault
import com.example.core.VybSecurityManager
import com.example.ui.components.VybPinSetupSheet
import com.example.ui.components.VybSecurityCenterCard
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybMonoTabularStyle
import com.example.ui.viewmodel.AccountLinkingUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ProfileSettingsPage(val title: String) {
    LIST("Configuración"),
    APPEARANCE("Diseño y apariencia"),
    ASSISTANT("Asistente VYB"),
    PRIVACY_ALERTS("Privacidad y Alertas"),
    BLOCKED("Contactos Bloqueados"),
    ACCOUNT("Cuenta y Sesión")
}

@Composable
fun ProfileSettingsNavigator(
    currentPage: ProfileSettingsPage,
    onSelectPage: (ProfileSettingsPage) -> Unit,
    onCloseSettings: () -> Unit,
    publicUser: PublicUser,
    privateUser: PrivateUser?,
    formattedPhone: String?,
    accountLinkingState: AccountLinkingUiState = AccountLinkingUiState(),
    onLinkEmailPassword: (email: String, password: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onLinkGoogle: (Activity) -> Unit = {},
    onSendPhoneLinkOtp: (Activity, String) -> Unit = { _, _ -> },
    onVerifyPhoneLinkOtp: (String, () -> Unit) -> Unit = { _, _ -> },
    onCancelPhoneLink: () -> Unit = {},
    onUnlinkProvider: (String) -> Unit = {},
    availableUpdate: com.example.core.AppReleaseInfo? = null,
    onInstallAvailableUpdate: (com.example.core.AppReleaseInfo) -> Unit = {},
    onCheckForUpdates: () -> Unit = {},
    isCheckingForUpdates: Boolean = false,
    updateCheckStatusLabel: String? = null,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    isSavingAppearance: Boolean = false,
    coverUploadProgress: Float? = null,
    pendingCoverUri: Uri? = null,
    onSelectBackgroundPreset: (String) -> Unit = {},
    onPickCustomBackgroundImage: () -> Unit = {},
    onPickCoverMedia: () -> Unit = {},
    onConfirmPendingCover: (Uri, Long) -> Unit = { _, _ -> },
    onClearPendingCover: () -> Unit = {},
    onSelectGradientPreset: (String) -> Unit = {},
    onSelectChatWallpaperPreset: (String) -> Unit = {},
    onPickCustomChatWallpaper: () -> Unit = {},
    onResetVisualPersonalization: () -> Unit = {},
    privateLocationEnabled: Boolean,
    privateLocation: PrivateLocationInfo?,
    onEnablePrivateLocation: () -> Unit,
    onDisablePrivateLocation: () -> Unit,
    aiModel: AiModelChoice,
    onSelectAiModel: (AiModelChoice) -> Unit,
    onUpdatePrivacySettings: (
        readReceipts: Boolean,
        showOnline: Boolean,
        soundEnabled: Boolean,
        callAlerts: Boolean,
        billSplitAlerts: Boolean
    ) -> Unit,
    instantBackgroundAlertsEnabled: Boolean = true,
    onToggleInstantBackgroundAlerts: (Boolean) -> Unit = {},
    onUpdateGranularPrivacy: (
        lastSeenVisibility: PrivacyVisibility,
        onlineStatusVisibility: PrivacyVisibility,
        storiesVisibility: PrivacyVisibility
    ) -> Unit = { _, _, _ -> },
    onUpdateLiveLocationPrivacy: (
        scope: LiveLocationScope,
        durationMin: Int,
        showDistance: Boolean
    ) -> Unit,
    isAccountVerified: Boolean = false,
    onSyncHideNotificationPreviews: (Boolean) -> Unit = {},
    blockedProfiles: List<PublicUser>,
    blockedPhones: List<String>,
    onUnblockUser: (String) -> Unit,
    onUnblockPhone: (String) -> Unit,
    onBlockByIdentifier: (String, (Boolean, String) -> Unit) -> Unit,
    onOpenPasswordModal: () -> Unit,
    starredMessages: List<StarredMessage> = emptyList(),
    onUnstarMessage: (String) -> Unit = {},
    onOpenStarredChat: (String) -> Unit = {},
    onDeleteAccountWithPassword: (password: String, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "") },
    onDeleteAccountWithGoogle: (activity: Activity, onResult: (Boolean, String) -> Unit) -> Unit = { _, cb -> cb(false, "") },
    isAdmin: Boolean = false,
    moderationReports: List<SafetyReportItem> = emptyList(),
    onReviewSafetyReport: (SafetyReportItem, SafetyReportStatus, String, (Boolean, String) -> Unit) -> Unit = { _, _, _, cb -> cb(false, "") },
    onSignOut: () -> Unit,
    isExpanded: Boolean
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val scope = rememberCoroutineScope()
    val prefsStore = remember(context) { PreferencesStore(context.applicationContext) }
    val appLockEnabled by prefsStore.appLockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val biometricUnlockEnabled by prefsStore.biometricUnlockEnabled.collectAsStateWithLifecycle(initialValue = true)
    val appLockTimeoutSec by prefsStore.appLockTimeoutSec.collectAsStateWithLifecycle(initialValue = 0L)
    val screenshotProtectionEnabled by prefsStore.screenshotProtectionEnabled.collectAsStateWithLifecycle(initialValue = false)
    val hideNotificationPreviews by prefsStore.hideNotificationPreviews.collectAsStateWithLifecycle(initialValue = false)
    val lockedChatIds by prefsStore.lockedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    var showPinSetupSheet by remember { mutableStateOf(false) }
    var showStarredSheet by remember { mutableStateOf(false) }
    var showLegalDialog by remember { mutableStateOf(false) }
    var showModerationDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (currentPage == ProfileSettingsPage.LIST) {
            onCloseSettings()
        } else {
            onSelectPage(ProfileSettingsPage.LIST)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Settings Top App Bar (translucent, harmonized with custom background / theme)
        val settingsHeaderBrush = if (vybColors.hasCustomBackground) {
            vybColors.customHeaderScrimBrush
        } else {
            vybColors.headerSurfaceBrush
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(settingsHeaderBrush)
        ) {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                Row(
                    modifier = Modifier
                        .widthIn(max = if (isExpanded) 860.dp else 640.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (currentPage == ProfileSettingsPage.LIST) {
                                onCloseSettings()
                            } else {
                                onSelectPage(ProfileSettingsPage.LIST)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = currentPage.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = if (vybColors.activeGradientPresetKey != "default") {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
            } else {
                vybColors.hairlineBorder
            }
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    val forward = targetState != ProfileSettingsPage.LIST && initialState == ProfileSettingsPage.LIST
                    if (forward) {
                        (slideInHorizontally(tween(200)) { it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(170)) { -it / 6 } + fadeOut(tween(150)))
                    } else {
                        (slideInHorizontally(tween(200)) { -it / 4 } + fadeIn(tween(200))) togetherWith
                            (slideOutHorizontally(tween(170)) { it / 6 } + fadeOut(tween(150)))
                    }
                },
                label = "profile_settings_submenu_nav"
            ) { page ->
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = if (isExpanded) 860.dp else 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 136.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (page) {
                        ProfileSettingsPage.LIST -> {
                            if (availableUpdate != null) {
                                item(key = "settings_update_available_banner") {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(
                                            alpha = if (vybColors.isDark) 0.28f else 0.55f
                                        ),
                                        border = BorderStroke(
                                            1.25.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_update_available_banner")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.SystemUpdate,
                                                    contentDescription = null,
                                                    tint = settingsNeutralIconTint(vybColors.isDark),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Nueva actualización disponible",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    val nextVersion = availableUpdate.versionName
                                                        .ifBlank { "código ${availableUpdate.versionCode}" }
                                                    Text(
                                                        text = "Versión $nextVersion lista para instalar",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                            if (availableUpdate.releaseNotes.isNotBlank()) {
                                                Text(
                                                    text = availableUpdate.releaseNotes,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = vybColors.secondaryText,
                                                    maxLines = 3,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Button(
                                                onClick = { onInstallAvailableUpdate(availableUpdate) },
                                                enabled = !isCheckingForUpdates,
                                                shape = RoundedCornerShape(14.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                                    .testTag("settings_install_update_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.SystemUpdate,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Descargar actualización",
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            item(key = "settings_primary_group") {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = vybColors.glassCardSurface,
                                    tonalElevation = vybColors.cardElevationDp,
                                    shadowElevation = vybColors.cardElevationDp,
                                    border = if (vybColors.activeGradientPresetKey != "default") {
                                        BorderStroke(1.15.dp, vybColors.accentBrush)
                                    } else {
                                        BorderStroke(0.85.dp, vybColors.glassBorderBrush)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        SettingsMenuRow(
                                            icon = Icons.Filled.AccountCircle,
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            title = "Cuenta y Sesión",
                                            subtitle = "Métodos de acceso, contraseña y vinculación",
                                            testTag = "settings_row_account",
                                            onClick = { onSelectPage(ProfileSettingsPage.ACCOUNT) }
                                        )
                                        SettingsRowDivider()
                                        SettingsMenuRow(
                                            icon = Icons.Filled.Notifications,
                                            iconTint = MaterialTheme.colorScheme.tertiary,
                                            title = "Privacidad y Alertas",
                                            subtitle = "Última vez, en línea, historias y alertas",
                                            testTag = "settings_row_privacy_alerts",
                                            onClick = { onSelectPage(ProfileSettingsPage.PRIVACY_ALERTS) }
                                        )
                                        SettingsRowDivider()
                                        SettingsMenuRow(
                                            icon = Icons.Filled.Palette,
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            title = "Diseño y apariencia",
                                            subtitle = "${themeMode.label} · Personalización visual",
                                            testTag = "settings_row_appearance",
                                            onClick = { onSelectPage(ProfileSettingsPage.APPEARANCE) }
                                        )
                                        SettingsRowDivider()
                                        SettingsMenuRow(
                                            icon = Icons.Filled.AutoAwesome,
                                            iconTint = MaterialTheme.colorScheme.secondary,
                                            title = "Asistente VYB",
                                            subtitle = aiModel.label,
                                            testTag = "settings_row_assistant",
                                            onClick = { onSelectPage(ProfileSettingsPage.ASSISTANT) }
                                        )
                                        SettingsRowDivider()
                                        SettingsMenuRow(
                                            icon = Icons.Outlined.StarOutline,
                                            iconTint = MaterialTheme.colorScheme.onSurface,
                                            title = "Mensajes destacados",
                                            subtitle = if (starredMessages.isEmpty()) {
                                                "Guarda mensajes importantes de tus chats"
                                            } else if (starredMessages.size == 1) {
                                                "1 mensaje guardado"
                                            } else {
                                                "${starredMessages.size} mensajes guardados"
                                            },
                                            testTag = "settings_row_starred",
                                            onClick = { showStarredSheet = true }
                                        )
                                        SettingsRowDivider()
                                        val totalBlockedCount = blockedProfiles.size + blockedPhones.size
                                        SettingsMenuRow(
                                            icon = Icons.Filled.Block,
                                            iconTint = vybColors.destructiveRed,
                                            title = "Contactos Bloqueados",
                                            subtitle = if (totalBlockedCount == 0) {
                                                "Ninguno bloqueado"
                                            } else {
                                                "$totalBlockedCount bloqueados"
                                            },
                                            testTag = "settings_row_blocked",
                                            onClick = { onSelectPage(ProfileSettingsPage.BLOCKED) }
                                        )
                                        SettingsRowDivider()
                                        SettingsMenuRow(
                                            icon = Icons.Filled.Lock,
                                            iconTint = MaterialTheme.colorScheme.primary,
                                            title = "Privacidad y Términos",
                                            subtitle = "Política de privacidad y normas de uso de VYB",
                                            testTag = "settings_row_legal",
                                            onClick = { showLegalDialog = true }
                                        )
                                        if (isAdmin) {
                                            val openReports = moderationReports.count {
                                                it.status == SafetyReportStatus.OPEN
                                            }
                                            SettingsRowDivider()
                                            SettingsMenuRow(
                                                icon = Icons.Filled.AdminPanelSettings,
                                                iconTint = MaterialTheme.colorScheme.primary,
                                                title = "Centro de Moderación",
                                                subtitle = if (openReports == 0) {
                                                    "${moderationReports.size} reportes registrados"
                                                } else {
                                                    "$openReports abiertos por revisar"
                                                },
                                                testTag = "settings_row_moderation",
                                                onClick = { showModerationDialog = true }
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "settings_brand_footer") {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = vybColors.glassCardSurface,
                                    tonalElevation = vybColors.cardElevationDp,
                                    shadowElevation = vybColors.cardElevationDp,
                                    border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 8.dp)
                                        .testTag("settings_brand_footer")
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        VybLogoBadge(size = 44.dp, useActiveTheme = false)
                                        Text(
                                            text = "VYB — Conecta · Comparte · Vibra",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "Versión ${BuildConfig.VERSION_NAME}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vybColors.secondaryText,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("settings_current_version_label")
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        OutlinedButton(
                                            onClick = onCheckForUpdates,
                                            enabled = !isCheckingForUpdates,
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (vybColors.activeGradientPresetKey != "default") {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                                } else {
                                                    vybColors.hairlineBorder
                                                }
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_check_updates_button")
                                        ) {
                                            if (isCheckingForUpdates) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = updateCheckStatusLabel ?: "Buscando actualizaciones...",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.SystemUpdate,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Buscar actualizaciones",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProfileSettingsPage.APPEARANCE -> {
                            item(key = "appearance_theme_mode") {
                                SettingsSubmenuCard(
                                    title = "Modo de color",
                                    icon = Icons.Filled.Palette
                                ) {
                                    ThemeSelectorRow(
                                        currentMode = themeMode,
                                        onSelect = onSelectThemeMode
                                    )
                                }
                            }
                            item(key = "appearance_visual_personalization") {
                                SettingsSubmenuCard(
                                    title = "Personalización visual",
                                    icon = Icons.Rounded.Tune
                                ) {
                                    VisualPersonalizationPanel(
                                        publicUser = publicUser,
                                        chatWallpaperPreset = privateUser?.chatWallpaperPreset,
                                        chatWallpaperUrl = privateUser?.chatWallpaperUrl,
                                        isSaving = isSavingAppearance,
                                        coverUploadProgress = coverUploadProgress,
                                        pendingCoverUri = pendingCoverUri,
                                        onSelectBackgroundPreset = onSelectBackgroundPreset,
                                        onPickCustomBackgroundImage = onPickCustomBackgroundImage,
                                        onPickCoverMedia = onPickCoverMedia,
                                        onConfirmPendingCover = onConfirmPendingCover,
                                        onClearPendingCover = onClearPendingCover,
                                        onSelectGradientPreset = onSelectGradientPreset,
                                        onSelectChatWallpaperPreset = onSelectChatWallpaperPreset,
                                        onPickCustomChatWallpaper = onPickCustomChatWallpaper,
                                        onResetDefault = onResetVisualPersonalization
                                    )
                                }
                            }
                        }

                        ProfileSettingsPage.ASSISTANT -> {
                            item {
                                SettingsSubmenuCard(
                                    title = "Modelo de inteligencia",
                                    icon = Icons.Filled.AutoAwesome
                                ) {
                                    AiModelChoice.entries.forEach { choice ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { onSelectAiModel(choice) }
                                                .padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = aiModel == choice,
                                                onClick = { onSelectAiModel(choice) }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(choice.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                                Text(choice.subtitle, style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ProfileSettingsPage.PRIVACY_ALERTS -> {
                            item {
                                val securityHealth = remember(
                                    appLockEnabled,
                                    screenshotProtectionEnabled,
                                    hideNotificationPreviews,
                                    isAccountVerified
                                ) {
                                    VybSecurityManager.evaluateSecurityHealth(
                                        appLockEnabled = appLockEnabled,
                                        screenshotProtectionEnabled = screenshotProtectionEnabled,
                                        hideNotificationPreviews = hideNotificationPreviews,
                                        isAccountVerified = isAccountVerified,
                                        isAppCheckActive = !BuildConfig.DEBUG || BuildConfig.FIREBASE_APPCHECK_DEBUG_TOKEN.isNotBlank()
                                    )
                                }
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    VybSecurityCenterCard(
                                        healthReport = securityHealth,
                                        appLockEnabled = appLockEnabled,
                                        biometricUnlockEnabled = biometricUnlockEnabled,
                                        appLockTimeoutSec = appLockTimeoutSec,
                                        screenshotProtectionEnabled = screenshotProtectionEnabled,
                                        hideNotificationPreviews = hideNotificationPreviews,
                                        lockedChatsCount = lockedChatIds.size,
                                        onOpenPinSetup = { showPinSetupSheet = true },
                                        onToggleBiometric = { enabled ->
                                            scope.launch { prefsStore.setBiometricUnlockEnabled(enabled) }
                                        },
                                        onSelectTimeoutSec = { seconds ->
                                            scope.launch { prefsStore.setAppLockTimeoutSec(seconds) }
                                        },
                                        onToggleScreenshotProtection = { enabled ->
                                            scope.launch { prefsStore.setScreenshotProtectionEnabled(enabled) }
                                        },
                                        onToggleHideNotificationPreviews = { hide ->
                                            onSyncHideNotificationPreviews(hide)
                                        },
                                        onWipeLocalCache = {
                                            scope.launch {
                                                val freedKb = withContext(Dispatchers.IO) {
                                                    VybCryptoVault.wipeLocalSensitiveCache(context.applicationContext)
                                                }
                                                Toast.makeText(
                                                    context,
                                                    "Caché local borrada ($freedKb KB liberados).",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                    GranularPrivacyVisibilityCard(
                                        privateUser = privateUser,
                                        onUpdateGranularPrivacy = onUpdateGranularPrivacy
                                    )
                                    PrivacyAndAlertsSubmenuContent(
                                        privateUser = privateUser,
                                        onUpdatePrivacySettings = onUpdatePrivacySettings,
                                        instantBackgroundAlertsEnabled = instantBackgroundAlertsEnabled,
                                        onToggleInstantBackgroundAlerts = onToggleInstantBackgroundAlerts
                                    )
                                    LiveLocationPrivacySubmenuContent(
                                        privateUser = privateUser,
                                        onUpdateLiveLocationPrivacy = onUpdateLiveLocationPrivacy
                                    )
                                }
                            }
                        }

                        ProfileSettingsPage.BLOCKED -> {
                            item {
                                BlockedContactsSubmenuContent(
                                    blockedProfiles = blockedProfiles,
                                    blockedPhones = blockedPhones,
                                    onUnblockUser = onUnblockUser,
                                    onUnblockPhone = onUnblockPhone,
                                    onBlockByIdentifier = onBlockByIdentifier
                                )
                            }
                        }

                        ProfileSettingsPage.ACCOUNT -> {
                            item {
                                AccountAndSessionSubmenuContent(
                                    publicUser = publicUser,
                                    privateUser = privateUser,
                                    formattedPhone = formattedPhone,
                                    accountLinkingState = accountLinkingState,
                                    onLinkEmailPassword = onLinkEmailPassword,
                                    onLinkGoogle = onLinkGoogle,
                                    onSendPhoneLinkOtp = onSendPhoneLinkOtp,
                                    onVerifyPhoneLinkOtp = onVerifyPhoneLinkOtp,
                                    onCancelPhoneLink = onCancelPhoneLink,
                                    onUnlinkProvider = onUnlinkProvider,
                                    onOpenPasswordModal = onOpenPasswordModal,
                                    onDeleteAccountWithPassword = onDeleteAccountWithPassword,
                                    onDeleteAccountWithGoogle = onDeleteAccountWithGoogle,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupSheet) {
        VybPinSetupSheet(
            isAppLockCurrentlyEnabled = appLockEnabled,
            currentBiometricEnabled = biometricUnlockEnabled,
            currentTimeoutSec = appLockTimeoutSec,
            onSavePin = { pin, bioEnabled, timeoutSec ->
                scope.launch {
                    prefsStore.setAppLockPin(pin, enableBiometrics = bioEnabled)
                    prefsStore.setAppLockTimeoutSec(timeoutSec)
                    showPinSetupSheet = false
                    Toast.makeText(context, "PIN de seguridad VYB guardado.", Toast.LENGTH_SHORT).show()
                }
            },
            onDisableAppLock = {
                scope.launch {
                    prefsStore.disableAppLock()
                    showPinSetupSheet = false
                    Toast.makeText(context, "Bloqueo con PIN desactivado.", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { showPinSetupSheet = false }
        )
    }

    if (showLegalDialog) {
        LegalDocumentsDialog(
            initialTab = LegalDocumentTab.PRIVACY,
            onDismiss = { showLegalDialog = false }
        )
    }

    if (showModerationDialog && isAdmin) {
        ModerationCenterDialog(
            reports = moderationReports,
            onReviewReport = onReviewSafetyReport,
            onDismiss = { showModerationDialog = false }
        )
    }

    if (showStarredSheet) {
        StarredMessagesSheet(
            title = "Mensajes destacados",
            subtitle = if (starredMessages.isEmpty()) {
                "Sincronizados en tu cuenta"
            } else {
                "${starredMessages.size} en todos tus chats"
            },
            messages = starredMessages,
            showChatBadge = true,
            onSelectMessage = { item ->
                showStarredSheet = false
                if (item.chatId.isNotBlank()) {
                    onOpenStarredChat(item.chatId)
                }
            },
            onUnstar = { item ->
                onUnstarMessage(item.messageId.ifBlank { item.id })
            },
            onDismiss = { showStarredSheet = false }
        )
    }
}

private fun settingsNeutralIconTint(isDark: Boolean): Color =
    if (isDark) Color(0xFFE5E7EB) else Color(0xFF374151)

@Composable
private fun SettingsMenuRow(
    icon: ImageVector,
    @Suppress("UNUSED_PARAMETER") iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val vybColors = LocalVybColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = settingsNeutralIconTint(vybColors.isDark),
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Abrir $title",
            tint = vybColors.secondaryText,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsRowDivider() {
    val vybColors = LocalVybColors.current
    HorizontalDivider(
        thickness = 0.75.dp,
        color = vybColors.hairlineBorder,
        modifier = Modifier.padding(start = 60.dp, end = 16.dp)
    )
}

@Composable
private fun GranularPrivacyVisibilityCard(
    privateUser: PrivateUser?,
    onUpdateGranularPrivacy: (PrivacyVisibility, PrivacyVisibility, PrivacyVisibility) -> Unit
) {
    val legacyOnlineFallback = if (privateUser?.showOnlineStatus == false) {
        PrivacyVisibility.NOBODY
    } else {
        PrivacyVisibility.EVERYONE
    }
    val lastSeenVis = PrivacyVisibility.fromKey(
        privateUser?.lastSeenVisibility,
        fallback = legacyOnlineFallback
    )
    val onlineVis = PrivacyVisibility.fromKey(
        privateUser?.onlineStatusVisibility,
        fallback = legacyOnlineFallback
    )
    val storiesVis = PrivacyVisibility.fromKey(
        privateUser?.storiesVisibility,
        fallback = PrivacyVisibility.CONTACTS
    )

    SettingsSubmenuCard(
        title = "¿Quién puede ver mi actividad?",
        icon = Icons.Filled.Visibility
    ) {
        Text(
            text = "Define exactamente quién puede ver tu última conexión, cuándo estás en línea y tus historias.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        PrivacyVisibilitySelectorSection(
            title = "Última vez conectado",
            selected = lastSeenVis,
            tagPrefix = "privacy_last_seen",
            onSelect = { chosen ->
                onUpdateGranularPrivacy(chosen, onlineVis, storiesVis)
            }
        )
        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
        PrivacyVisibilitySelectorSection(
            title = "Estado en línea",
            selected = onlineVis,
            tagPrefix = "privacy_online",
            onSelect = { chosen ->
                onUpdateGranularPrivacy(lastSeenVis, chosen, storiesVis)
            }
        )
        HorizontalDivider(
            thickness = 0.75.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
        PrivacyVisibilitySelectorSection(
            title = "Historias",
            selected = storiesVis,
            tagPrefix = "privacy_stories",
            onSelect = { chosen ->
                onUpdateGranularPrivacy(lastSeenVis, onlineVis, chosen)
            }
        )
    }
}

@Composable
private fun PrivacyVisibilitySelectorSection(
    title: String,
    selected: PrivacyVisibility,
    tagPrefix: String,
    onSelect: (PrivacyVisibility) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = selected.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                PrivacyVisibility.entries.forEach { option ->
                    val isSelected = selected == option
                    Surface(
                        onClick = { onSelect(option) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            Color.Transparent
                        },
                        border = if (isSelected) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
                        } else null,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("${tagPrefix}_${option.key}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivacyAndAlertsSubmenuContent(
    privateUser: PrivateUser?,
    onUpdatePrivacySettings: (Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    instantBackgroundAlertsEnabled: Boolean = true,
    onToggleInstantBackgroundAlerts: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val readReceipts = privateUser?.readReceipts ?: true
    val showOnline = privateUser?.showOnlineStatus ?: true
    val soundEnabled = privateUser?.soundEnabled ?: true
    val callAlerts = privateUser?.callAlertsEnabled ?: true
    val sinpeAlerts = privateUser?.sinpeAlertsEnabled ?: true

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var isIgnoringBatteryOpt by remember { mutableStateOf(NotificationHelper.isIgnoringBatteryOptimizations(context)) }
    var canUseFullScreenCalls by remember { mutableStateOf(NotificationHelper.canUseFullScreenIntent(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPerm = NotificationHelper.hasNotificationPermission(context)
                isIgnoringBatteryOpt = NotificationHelper.isIgnoringBatteryOptimizations(context)
                canUseFullScreenCalls = NotificationHelper.canUseFullScreenIntent(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val pushPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted || NotificationHelper.hasNotificationPermission(context)
        if (hasNotifPerm && instantBackgroundAlertsEnabled) {
            onToggleInstantBackgroundAlerts(true)
        }
    }

    SettingsSubmenuCard(
        title = "Alertas y notificaciones",
        icon = Icons.Filled.Notifications
    ) {
        if (!hasNotifPerm) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_push_status_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Notificaciones push",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "Sin permiso",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Actívalas para enterarte al instante cuando recibas mensajes o llamadas.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = {
                                pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_enable_push_button")
                        ) {
                            Text("Permitir notificaciones push")
                        }
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = vybColors.nestedSurface,
            border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_instant_bg_alerts_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Conexión instantánea",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = when {
                                    !hasNotifPerm -> MaterialTheme.colorScheme.errorContainer
                                    instantBackgroundAlertsEnabled -> MaterialTheme.colorScheme.primaryContainer
                                    else -> MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = when {
                                        !hasNotifPerm -> "Sin permiso"
                                        instantBackgroundAlertsEnabled -> "Activa"
                                        else -> "En pausa"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        !hasNotifPerm -> MaterialTheme.colorScheme.onErrorContainer
                                        instantBackgroundAlertsEnabled -> MaterialTheme.colorScheme.onPrimaryContainer
                                        else -> MaterialTheme.colorScheme.onSecondaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Recibe mensajes, llamadas y solicitudes al instante sin servidores externos. Funciona en modo silencioso sin mostrar iconos molestos en la barra superior.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = instantBackgroundAlertsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                                pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            onToggleInstantBackgroundAlerts(enabled)
                        },
                        modifier = Modifier.testTag("privacy_switch_instant_bg_alerts")
                    )
                }
            }
        }
        if (!canUseFullScreenCalls) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_fullscreen_call_perm_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Llamadas en pantalla bloqueada",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Activa las notificaciones a pantalla completa para que las llamadas entrantes enciendan tu teléfono y puedas contestar sin desbloquear.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                    FilledTonalButton(
                        onClick = { NotificationHelper.openFullScreenIntentSettings(context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("profile_open_fullscreen_call_settings")
                    ) {
                        Text("Activar pantalla completa")
                    }
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = vybColors.nestedSurface,
            border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("profile_battery_opt_card")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Segundo plano y batería",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isIgnoringBatteryOpt) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        Text(
                            text = if (isIgnoringBatteryOpt) "Sin restricciones" else "Optimizada",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isIgnoringBatteryOpt) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = if (isIgnoringBatteryOpt) {
                        "VYB puede recibir notificaciones de mensajes normales aunque la app esté cerrada."
                    } else {
                        "Permite batería sin restricciones para que los mensajes normales lleguen al instante con la app cerrada."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText
                )
                if (!isIgnoringBatteryOpt) {
                    OutlinedButton(
                        onClick = { NotificationHelper.openBatteryOptimizationSettings(context) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_battery_opt_button")
                    ) {
                        Text("Excluir de ahorro de batería")
                    }
                }
            }
        }
        SettingSwitchRow(
            label = "Confirmaciones de lectura",
            checked = readReceipts,
            testTag = "privacy_switch_read_receipts"
        ) { v ->
            onUpdatePrivacySettings(v, showOnline, soundEnabled, callAlerts, sinpeAlerts)
        }
        SettingSwitchRow(
            label = "Notificaciones y sonido de mensajes",
            checked = soundEnabled,
            testTag = "privacy_switch_msg_sound"
        ) { v ->
            if (v && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onUpdatePrivacySettings(readReceipts, showOnline, v, callAlerts, sinpeAlerts)
        }
        SettingSwitchRow(
            label = "Alertas de llamadas",
            checked = callAlerts,
            testTag = "privacy_switch_call_alerts"
        ) { v ->
            if (v && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pushPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            onUpdatePrivacySettings(readReceipts, showOnline, soundEnabled, v, sinpeAlerts)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LiveLocationPrivacySubmenuContent(
    privateUser: PrivateUser?,
    onUpdateLiveLocationPrivacy: (LiveLocationScope, Int, Boolean) -> Unit
) {
    val vybColors = LocalVybColors.current
    val currentScope = LiveLocationScope.fromKey(privateUser?.liveLocationScope)
    val currentDuration = (privateUser?.liveLocationDurationMin ?: 60L).toInt().coerceIn(5, 480)
    val showDistance = privateUser?.liveLocationShowDistance ?: true

    SettingsSubmenuCard(
        title = "Ubicación en tiempo real (Chats y Grupos)",
        icon = Icons.Filled.ShareLocation
    ) {
        Text(
            text = "Controla quién y durante cuánto tiempo puede ver tu ubicación en vivo dentro de Google Maps. Máximo ${VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS} personas activas por grupo.",
            style = MaterialTheme.typography.bodySmall,
            color = vybColors.secondaryText
        )
        LiveLocationScope.entries.forEach { scope ->
            val selected = currentScope == scope
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else vybColors.nestedSurface,
                border = BorderStroke(
                    if (selected) 1.dp else 0.75.dp,
                    if (selected) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onUpdateLiveLocationPrivacy(scope, currentDuration, showDistance)
                    }
                    .testTag("live_loc_scope_${scope.key}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = {
                            onUpdateLiveLocationPrivacy(scope, currentDuration, showDistance)
                        }
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = scope.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                        )
                        Text(
                            text = scope.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                }
            }
        }

        Text(
            text = "Duración predeterminada al compartir",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(15 to "15 min", 60 to "1 hora", 480 to "8 horas").forEach { (mins, label) ->
                FilterChip(
                    selected = currentDuration == mins,
                    onClick = {
                        onUpdateLiveLocationPrivacy(currentScope, mins, showDistance)
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("live_loc_dur_$mins")
                )
            }
        }

        SettingSwitchRow(
            label = "Mostrar distancia y cercanía entre participantes",
            checked = showDistance,
            testTag = "live_loc_distance_switch"
        ) { checked ->
            onUpdateLiveLocationPrivacy(currentScope, currentDuration, checked)
        }
    }
}

@Composable
private fun BlockedContactsSubmenuContent(
    blockedProfiles: List<PublicUser>,
    blockedPhones: List<String>,
    onUnblockUser: (String) -> Unit,
    onUnblockPhone: (String) -> Unit,
    onBlockByIdentifier: (String, (Boolean, String) -> Unit) -> Unit
) {
    val vybColors = LocalVybColors.current
    var query by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    SettingsSubmenuCard(
        title = "Gestionar bloqueos",
        icon = Icons.Filled.Block
    ) {
        Text(
            text = "Los bloqueos hechos desde chats o perfiles se sincronizan aquí. Puedes bloquear un @usuario o un número de 8 dígitos (+506).",
            style = MaterialTheme.typography.bodySmall,
            color = vybColors.secondaryText
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("@usuario o 8888-7777") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("blocked_add_input")
            )
            Button(
                enabled = query.trim().isNotBlank() && !isBusy,
                onClick = {
                    isBusy = true
                    onBlockByIdentifier(query.trim()) { ok, _ ->
                        isBusy = false
                        if (ok) query = ""
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .heightIn(min = 52.dp)
                    .testTag("blocked_add_submit")
            ) {
                Text("Bloquear")
            }
        }

        if (blockedProfiles.isEmpty() && blockedPhones.isEmpty()) {
            Text(
                "No tienes contactos ni números bloqueados actualmente.",
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText
            )
        } else {
            blockedProfiles.forEach { blocked ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VybAvatar(avatarUrl = blocked.avatarUrl, displayName = blocked.displayName, size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(blocked.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("@${blocked.username}", style = MaterialTheme.typography.labelSmall, color = vybColors.secondaryText)
                    }
                    TextButton(
                        onClick = { onUnblockUser(blocked.userId) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("unblock_user_${blocked.userId}")
                    ) {
                        Text("Desbloquear")
                    }
                }
            }
            blockedPhones.forEach { digits ->
                val formatted = UserRepository.formatCrPhone(digits) ?: "+$digits"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhoneAndroid,
                            contentDescription = null,
                            tint = settingsNeutralIconTint(vybColors.isDark),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(formatted, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Número bloqueado", style = MaterialTheme.typography.labelSmall, color = vybColors.secondaryText)
                    }
                    TextButton(
                        onClick = { onUnblockPhone(digits) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("unblock_phone_$digits")
                    ) {
                        Text("Desbloquear")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AccountAndSessionSubmenuContent(
    publicUser: PublicUser,
    privateUser: PrivateUser?,
    formattedPhone: String?,
    accountLinkingState: AccountLinkingUiState,
    onLinkEmailPassword: (email: String, password: String, onSuccess: () -> Unit) -> Unit,
    onLinkGoogle: (Activity) -> Unit,
    onSendPhoneLinkOtp: (Activity, String) -> Unit,
    onVerifyPhoneLinkOtp: (String, () -> Unit) -> Unit,
    onCancelPhoneLink: () -> Unit,
    onUnlinkProvider: (String) -> Unit,
    onOpenPasswordModal: () -> Unit,
    onDeleteAccountWithPassword: (password: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onDeleteAccountWithGoogle: (activity: Activity, onResult: (Boolean, String) -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val vybColors = LocalVybColors.current

    var showLinkEmailDialog by remember { mutableStateOf(false) }
    var showLinkPhoneDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }

    val hasPasswordAuth = remember(accountLinkingState.linkedProviders, accountLinkingState.hasEmailPassword) {
        accountLinkingState.hasEmailPassword ||
            runCatching {
                Firebase.auth.currentUser?.providerData?.any {
                    it.providerId == EmailAuthProvider.PROVIDER_ID
                } == true
            }.getOrDefault(false)
    }

    val passwordLoginEmail = remember(accountLinkingState.linkedEmail, privateUser?.authEmail, privateUser?.email) {
        accountLinkingState.linkedEmail
            ?: privateUser?.authEmail?.takeIf { it.isNotBlank() && !it.endsWith("@vyb.cr", ignoreCase = true) }
            ?: privateUser?.email?.takeIf { it.isNotBlank() && !it.endsWith("@vyb.cr", ignoreCase = true) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Unified Multi-Provider Account Linking Card
        SettingsSubmenuCard(
            title = "Métodos de inicio de sesión",
            icon = Icons.Filled.AccountCircle,
            modifier = Modifier.testTag("settings_login_methods_card")
        ) {
            Text(
                text = "Vincula tu teléfono, correo y Google a una sola cuenta VYB para entrar desde cualquier dispositivo sin duplicar tus chats.",
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText
            )

            // 1. Phone (+506)
            LoginMethodRow(
                icon = Icons.Filled.PhoneAndroid,
                title = "Teléfono (+506)",
                detail = accountLinkingState.linkedPhone ?: formattedPhone ?: "Sin vincular",
                isLinked = accountLinkingState.hasPhone,
                canUnlink = accountLinkingState.canUnlinkAny,
                isBusy = accountLinkingState.isBusy,
                testTagPrefix = "provider_phone",
                onLink = { showLinkPhoneDialog = true },
                onUnlink = { onUnlinkProvider(PhoneAuthProvider.PROVIDER_ID) }
            )

            HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)

            // 2. Email & Password
            LoginMethodRow(
                icon = Icons.Filled.Email,
                title = "Correo y contraseña",
                detail = if (hasPasswordAuth) {
                    passwordLoginEmail ?: "@${publicUser.username}"
                } else {
                    "Sin contraseña vinculada (solo Google/SMS)"
                },
                isLinked = hasPasswordAuth,
                canUnlink = accountLinkingState.canUnlinkAny,
                isBusy = accountLinkingState.isBusy,
                testTagPrefix = "provider_email",
                onLink = { showLinkEmailDialog = true },
                onUnlink = { onUnlinkProvider(EmailAuthProvider.PROVIDER_ID) }
            )

            HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)

            // 3. Google
            LoginMethodRow(
                icon = Icons.Filled.AccountCircle,
                title = "Google",
                detail = if (accountLinkingState.hasGoogle) "Acceso con un toque activo" else "Sin vincular",
                isLinked = accountLinkingState.hasGoogle,
                canUnlink = accountLinkingState.canUnlinkAny,
                isBusy = accountLinkingState.isBusy,
                testTagPrefix = "provider_google",
                onLink = {
                    if (activity != null) {
                        onLinkGoogle(activity)
                    } else {
                        Toast.makeText(context, "No se pudo abrir el selector de Google.", Toast.LENGTH_SHORT).show()
                    }
                },
                onUnlink = { onUnlinkProvider(GoogleAuthProvider.PROVIDER_ID) }
            )
        }

        SettingsSubmenuCard(
            title = "Seguridad y sesión",
            icon = Icons.Filled.Lock
        ) {
            OutlinedButton(
                onClick = onOpenPasswordModal,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_password_button")
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (hasPasswordAuth) "Cambiar contraseña de acceso" else "Definir contraseña de acceso")
            }

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = vybColors.destructiveRed
                ),
                border = BorderStroke(1.dp, vybColors.destructiveRed.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_signout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión en este dispositivo")
            }

            HorizontalDivider(thickness = 0.75.dp, color = vybColors.hairlineBorder)

            Text(
                text = "Zona de peligro",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = vybColors.destructiveRed
            )
            Text(
                text = "Si deseas salir definitivamente de VYB, puedes eliminar tu cuenta y borrar tu perfil del directorio.",
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText
            )
            OutlinedButton(
                onClick = {
                    deleteAccountError = null
                    showDeleteAccountDialog = true
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = vybColors.destructiveRed
                ),
                border = BorderStroke(1.dp, vybColors.destructiveRed.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("profile_delete_account_button")
            ) {
                Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Eliminar mi cuenta permanentemente", fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showLinkEmailDialog) {
        var emailInput by remember { mutableStateOf(privateUser?.email.orEmpty()) }
        var passInput by remember { mutableStateOf("") }
        var showPass by remember { mutableStateOf(false) }
        val cleanEmail = AuthCredentialHelper.sanitizeEmail(emailInput)
        val cleanPass = AuthCredentialHelper.sanitizePassword(passInput)
        val emailOk = cleanEmail.contains("@") && cleanEmail.contains(".")
        val passOk = cleanPass.length >= AuthCredentialHelper.MIN_PASSWORD_LENGTH

        VybGlassAlertDialog(
            onDismissRequest = { showLinkEmailDialog = false },
            title = { Text("Vincular correo y contraseña") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Agrega un correo electrónico y una contraseña segura a tu cuenta actual.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it.take(100) },
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Next
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .vybAutofill(listOf(AutofillType.EmailAddress)) { emailInput = it }
                            .testTag("link_email_input")
                    )
                    OutlinedTextField(
                        value = passInput,
                        onValueChange = { passInput = it.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH) },
                        label = { Text("Contraseña (mín. 8 caracteres)") },
                        singleLine = true,
                        visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPass = !showPass }) {
                                Icon(
                                    imageVector = if (showPass) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = if (showPass) "Ocultar" else "Mostrar"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .vybAutofill(listOf(AutofillType.NewPassword)) { passInput = it }
                            .testTag("link_password_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = emailOk && passOk && !accountLinkingState.isBusy,
                    onClick = {
                        onLinkEmailPassword(cleanEmail, cleanPass) {
                            showLinkEmailDialog = false
                        }
                    },
                    modifier = Modifier.testTag("link_email_confirm_button")
                ) {
                    Text(if (accountLinkingState.isBusy) "Vinculando..." else "Vincular")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLinkEmailDialog = false }) { Text("Cancelar") }
            }
        )
    }

    if (showLinkPhoneDialog) {
        VybGlassAlertDialog(
            onDismissRequest = {
                onCancelPhoneLink()
                showLinkPhoneDialog = false
            },
            title = { Text("Verificación por SMS") },
            text = {
                SmsComingSoonCard(cardTestTag = "settings_link_phone_coming_soon_card")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCancelPhoneLink()
                        showLinkPhoneDialog = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Entendido", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            hasPasswordProvider = hasPasswordAuth,
            hasGoogleProvider = accountLinkingState.hasGoogle,
            isDeleting = isDeletingAccount,
            errorMessage = deleteAccountError,
            onDeleteWithPassword = { password ->
                isDeletingAccount = true
                deleteAccountError = null
                onDeleteAccountWithPassword(password) { ok, message ->
                    isDeletingAccount = false
                    if (ok) {
                        showDeleteAccountDialog = false
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    } else {
                        deleteAccountError = message
                    }
                }
            },
            onDeleteWithGoogle = {
                if (activity == null) {
                    deleteAccountError = "No se pudo abrir la confirmación con Google."
                } else {
                    isDeletingAccount = true
                    deleteAccountError = null
                    onDeleteAccountWithGoogle(activity) { ok, message ->
                        isDeletingAccount = false
                        if (ok) {
                            showDeleteAccountDialog = false
                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                        } else {
                            deleteAccountError = message
                        }
                    }
                }
            },
            onDismiss = {
                if (!isDeletingAccount) {
                    showDeleteAccountDialog = false
                    deleteAccountError = null
                }
            }
        )
    }
}

@Composable
private fun LoginMethodRow(
    icon: ImageVector,
    title: String,
    detail: String,
    isLinked: Boolean,
    canUnlink: Boolean,
    isBusy: Boolean,
    testTagPrefix: String,
    onLink: () -> Unit,
    onUnlink: () -> Unit
) {
    val vybColors = LocalVybColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = settingsNeutralIconTint(vybColors.isDark),
                modifier = Modifier.size(24.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = vybColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isLinked) {
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vybColors.sageContainer,
                    border = BorderStroke(0.75.dp, vybColors.sageGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("${testTagPrefix}_linked_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(vybColors.sageGreen)
                        )
                        Text(
                            text = "Vinculado",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = vybColors.sageGreen,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        if (isLinked) {
            if (canUnlink) {
                TextButton(
                    onClick = onUnlink,
                    enabled = !isBusy,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_unlink_button")
                ) {
                    Text(
                        text = "Desvincular",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = vybColors.missedAccent,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        } else {
            OutlinedButton(
                onClick = onLink,
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("${testTagPrefix}_link_button")
            ) {
                Text(
                    text = "Vincular",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SettingsSubmenuCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val vybColors = LocalVybColors.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = vybColors.glassCardSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = vybColors.cardElevationDp),
        border = if (vybColors.activeGradientPresetKey != "default") {
            BorderStroke(1.1.dp, MaterialTheme.colorScheme.primary.copy(alpha = if (vybColors.isDark) 0.42f else 0.30f))
        } else {
            BorderStroke(0.85.dp, vybColors.glassBorderBrush)
        },
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = settingsNeutralIconTint(vybColors.isDark),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(
                thickness = 0.75.dp,
                color = if (vybColors.activeGradientPresetKey != "default") {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                } else {
                    vybColors.hairlineBorder
                }
            )
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
