package com.example

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.PictureInPictureParams
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.ActiveChatTracker
import com.example.core.AppDistributionCheckState
import com.example.core.AppUpdateDialog
import com.example.core.AppUpdateManager
import com.example.core.AppUpdateUiState
import com.example.core.CallSoundManager
import com.example.core.ConnectivityObserver
import com.example.core.NetworkStatusSnapshot
import com.example.core.CrashDiagnosticReport
import com.example.core.FirebaseAppDistributionUpdater
import com.example.core.FirebaseInitStatus
import com.example.core.NotificationHelper
import com.example.core.NotificationNavTarget
import com.example.core.OfflineMessageOutboxStore
import com.example.core.PermissionDenialBottomSheet
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import com.example.core.PreferencesStore
import com.example.core.PushNotificationRegistrar
import com.example.core.StartupCrashGuard
import com.example.core.VybInstantAlertsService
import com.example.core.VybSecurityManager
import com.example.core.configureAppCheck
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.PrivateUser
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PublicUser
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.repository.AiRepository
import com.example.data.repository.CallRepository
import com.example.data.repository.ChatRepository
import com.example.data.repository.FeedRepository
import com.example.data.repository.UserRepository
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.OfflineIndicator
import com.example.ui.components.VybAppLockOverlay
import com.example.ui.components.VybFloatingSnackbarHost
import com.example.ui.components.VybLogoBadge
import com.example.ui.screens.AssistantModal
import com.example.ui.screens.AssistantToolTab
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ActiveCallFloatingBar
import com.example.ui.screens.CallModal
import com.example.ui.screens.CallPictureInPictureView
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.StoriesWallScreen
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VYBTheme
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMagenta
import com.example.ui.theme.VybSkyBlue
import com.example.ui.theme.VybViolet
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.CallViewModel
import com.example.ui.viewmodel.ChatFilter
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.FeedViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.RegistrationViewModel
import com.example.ui.viewmodel.SpectrumViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
object RouteChats

@Serializable
object RouteHistorias

@Serializable
object RouteLlamadas

@Serializable
object RoutePerfil

private data class VybNavItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private data class AssistantLaunchRequest(
    val tab: AssistantToolTab = AssistantToolTab.CHAT,
    val prompt: String? = null,
    val draft: String = "",
    val chat: Chat? = null,
    val messages: List<ChatMessage> = emptyList()
)

private sealed interface PendingAnyCallRequest {
    val isVideo: Boolean

    data class Direct(
        val calleeUid: String,
        val calleeName: String,
        val calleeAvatar: String?,
        override val isVideo: Boolean
    ) : PendingAnyCallRequest

    data class Group(
        val chat: Chat,
        override val isVideo: Boolean
    ) : PendingAnyCallRequest

    data class Join(
        val session: CallSession,
        override val isVideo: Boolean
    ) : PendingAnyCallRequest

    data class AcceptIncoming(
        override val isVideo: Boolean,
        val callId: String? = null
    ) : PendingAnyCallRequest
}

private data class InAppNotificationBannerData(
    val id: String,
    val title: String,
    val body: String,
    val channelType: String,
    val targetChatId: String? = null,
    val openRequestsTab: Boolean = false,
    val avatarUrl: String? = null
)

class MainActivity : ComponentActivity() {

    private var pendingNavTarget by mutableStateOf<NotificationNavTarget?>(null)
    private var permissionCheckNonce by mutableIntStateOf(0)
    private var isInPipMode by mutableStateOf(false)
    @Volatile
    private var hasActiveCallForPip: Boolean = false
    private var pendingPipDismissRunnable: Runnable? = null

    private fun updatePipParams(eligible: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(9, 16))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(eligible)
            }
            setPictureInPictureParams(builder.build())
        }
    }

    private fun cancelPendingPipDismiss() {
        pendingPipDismissRunnable?.let { window?.decorView?.removeCallbacks(it) }
        pendingPipDismissRunnable = null
    }

    private fun schedulePipDismissIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
        if (!isInPictureInPictureMode || hasActiveCallForPip) return
        cancelPendingPipDismiss()
        val runnable = Runnable {
            pendingPipDismissRunnable = null
            if (!hasActiveCallForPip && isInPictureInPictureMode && !isFinishing && !isDestroyed) {
                runCatching { finish() }
            }
        }
        pendingPipDismissRunnable = runnable
        window?.decorView?.postDelayed(runnable, 260L)
    }

    override fun onResume() {
        super.onResume()
        permissionCheckNonce++
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            isInPipMode = isInPictureInPictureMode
        }
    }

    override fun onDestroy() {
        cancelPendingPipDismiss()
        super.onDestroy()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (hasActiveCallForPip && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isInPictureInPictureMode) {
            runCatching {
                val builder = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(9, 16))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    builder.setAutoEnterEnabled(true)
                }
                enterPictureInPictureMode(builder.build())
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipMode = isInPictureInPictureMode
        if (isInPictureInPictureMode && !hasActiveCallForPip) {
            schedulePipDismissIfNeeded()
        } else if (!isInPictureInPictureMode) {
            cancelPendingPipDismiss()
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (StartupCrashGuard.ensureFirebaseInitialized(applicationContext) is FirebaseInitStatus.Ready) {
            runCatching { configureAppCheck(this, intent) }
        }
        runCatching { NotificationHelper.extractNavTarget(intent) }.getOrNull()?.let {
            pendingNavTarget = it
        }
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StartupCrashGuard.install(applicationContext)
        val initialFirebaseStatus = StartupCrashGuard.ensureFirebaseInitialized(applicationContext)
        // App Check MUST run before any Firebase AI / Firestore call
        if (initialFirebaseStatus is FirebaseInitStatus.Ready) {
            runCatching { configureAppCheck(this, intent) }
        }
        enableEdgeToEdge()
        runCatching { NotificationHelper.ensureChannels(this) }
        runCatching { NotificationHelper.extractNavTarget(intent) }.getOrNull()?.let {
            pendingNavTarget = it
        }

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val windowSizeClass = calculateWindowSizeClass(this)
            val preferencesStore = remember { PreferencesStore(context.applicationContext) }
            val connectivityObserver = remember { ConnectivityObserver(context.applicationContext) }

            val themeMode by preferencesStore.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.AMOLED)
            val networkStatus by connectivityObserver.observeNetworkStatus().collectAsStateWithLifecycle(
                initialValue = NetworkStatusSnapshot(isOnline = true)
            )
            val isOnline = networkStatus.isOnline
            var firebaseInitStatus by remember { mutableStateOf(initialFirebaseStatus) }
            var previousCrashReport by remember {
                mutableStateOf(StartupCrashGuard.getLastCrashReport(context.applicationContext))
            }

            VYBTheme(themeMode = themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val status = firebaseInitStatus) {
                        is FirebaseInitStatus.Failed -> {
                            VybStartupRecoveryScreen(
                                reason = status.reason,
                                onRetry = {
                                    val retried = StartupCrashGuard.ensureFirebaseInitialized(context.applicationContext)
                                    if (retried is FirebaseInitStatus.Ready) {
                                        runCatching { configureAppCheck(this@MainActivity, intent) }
                                    }
                                    firebaseInitStatus = retried
                                },
                                onCopyDiagnostics = {
                                    val reportText = buildString {
                                        appendLine("VYB Error de Inicialización")
                                        appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                        appendLine("Detalle: ${status.reason}")
                                    }
                                    copyDiagnosticText(context, reportText)
                                }
                            )
                        }
                        FirebaseInitStatus.Ready -> {
                            VybReadyAppContent(
                                widthSizeClass = windowSizeClass.widthSizeClass,
                                networkStatus = networkStatus,
                                themeMode = themeMode,
                                isSplashFinished = true,
                                permissionCheckNonce = permissionCheckNonce,
                                onRefreshPermissions = { permissionCheckNonce++ },
                                onSelectTheme = { mode ->
                                    scope.launch { preferencesStore.setThemeMode(mode) }
                                },
                                preferencesStore = preferencesStore,
                                pendingNavTarget = pendingNavTarget,
                                onConsumeNavTarget = { pendingNavTarget = null },
                                isInPipMode = isInPipMode,
                                onPipEligibleCallChanged = { eligible ->
                                    val wasEligible = hasActiveCallForPip
                                    hasActiveCallForPip = eligible
                                    updatePipParams(eligible)
                                    if (eligible) {
                                        cancelPendingPipDismiss()
                                    } else if (wasEligible || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode)) {
                                        schedulePipDismissIfNeeded()
                                    }
                                }
                            )
                        }
                    }

                    if (previousCrashReport != null) {
                        val crashReport = previousCrashReport!!
                        VybPreviousCrashDialog(
                            report = crashReport,
                            onCopy = {
                                copyDiagnosticText(context, crashReport.formatForCopy())
                            },
                            onDismiss = {
                                StartupCrashGuard.clearLastCrashReport(context.applicationContext)
                                previousCrashReport = null
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun copyDiagnosticText(context: Context, text: String) {
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("VYB Diagnóstico", text))
        Toast.makeText(context, "Diagnóstico copiado al portapapeles.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun VybReadyAppContent(
    widthSizeClass: WindowWidthSizeClass,
    networkStatus: NetworkStatusSnapshot,
    themeMode: ThemeMode,
    isSplashFinished: Boolean,
    permissionCheckNonce: Int,
    onRefreshPermissions: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    preferencesStore: PreferencesStore,
    pendingNavTarget: NotificationNavTarget?,
    onConsumeNavTarget: () -> Unit,
    isInPipMode: Boolean = false,
    onPipEligibleCallChanged: (Boolean) -> Unit = {}
) {
    val isOnline = networkStatus.isOnline
    val auth = remember { Firebase.auth }
    var currentFirebaseUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentFirebaseUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val authViewModel: AuthViewModel = viewModel()

    val fbUser = currentFirebaseUser
    if (fbUser == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            OfflineIndicator(isOnline = isOnline)
            AuthScreen(
                authViewModel = authViewModel,
                themeMode = themeMode,
                onSelectTheme = onSelectTheme,
                isSplashFinished = isSplashFinished
            )
        }
    } else {
        key(fbUser.uid) {
            AuthenticatedVybShell(
                fbUser = fbUser,
                widthSizeClass = widthSizeClass,
                networkStatus = networkStatus,
                permissionCheckNonce = permissionCheckNonce,
                onRefreshPermissions = onRefreshPermissions,
                preferencesStore = preferencesStore,
                authViewModel = authViewModel,
                pendingNavTarget = pendingNavTarget,
                onConsumeNavTarget = onConsumeNavTarget,
                isInPipMode = isInPipMode,
                onPipEligibleCallChanged = onPipEligibleCallChanged
            )
        }
    }
}

@Composable
private fun VybStartupRecoveryScreen(
    reason: String,
    onRetry: () -> Unit,
    onCopyDiagnostics: () -> Unit
) {
    val vybColors = LocalVybColors.current
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .testTag("startup_recovery_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    VybLogoBadge(size = 72.dp)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "No se pudo iniciar VYB",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = vybColors.secondaryText
                    )
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("startup_recovery_retry_button")
                    ) {
                        Text("Reintentar inicio")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onCopyDiagnostics,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("startup_recovery_copy_button")
                    ) {
                        Text("Copiar diagnóstico")
                    }
                }
            }
        }
    }
}

@Composable
private fun VybPreviousCrashDialog(
    report: CrashDiagnosticReport,
    onCopy: () -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "Se recuperó un cierre inesperado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "VYB detectó que la sesión anterior se cerró inesperadamente. Puedes copiar el diagnóstico técnico para solucionarlo rápidamente.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder)
                ) {
                    Text(
                        text = "${report.exceptionType.substringAfterLast('.')}: ${report.message.ifBlank { "Sin detalle adicional" }}",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCopy()
                    onDismiss()
                },
                modifier = Modifier.testTag("crash_dialog_copy_button")
            ) {
                Text("Copiar diagnóstico")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("crash_dialog_dismiss_button")
            ) {
                Text("Entendido")
            }
        }
    )
}

@Composable
private fun AuthenticatedVybShell(
    fbUser: FirebaseUser,
    widthSizeClass: WindowWidthSizeClass,
    networkStatus: NetworkStatusSnapshot,
    permissionCheckNonce: Int,
    onRefreshPermissions: () -> Unit,
    preferencesStore: PreferencesStore,
    authViewModel: AuthViewModel,
    pendingNavTarget: NotificationNavTarget?,
    onConsumeNavTarget: () -> Unit,
    isInPipMode: Boolean = false,
    onPipEligibleCallChanged: (Boolean) -> Unit = {}
) {
    val isOnline = networkStatus.isOnline
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val dbId = remember { context.applicationContext.getString(R.string.firestore_database_id) }
    val db = remember(dbId) { FirebaseFirestore.getInstance(dbId) }

    val userRepo = remember(db) { UserRepository(db) }

    LaunchedEffect(fbUser.uid) {
        PushNotificationRegistrar.syncFcmToken(context, userRepo, preferencesStore)
        userRepo.autoRepairAuthAliasesIfNeeded()
        val hintEmail = userRepo.getEmailPasswordProviderEmail()
            ?.takeIf { !it.endsWith("@vyb.cr", ignoreCase = true) }
            ?: fbUser.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() && !it.endsWith("@vyb.cr", ignoreCase = true) }
        if (!hintEmail.isNullOrBlank()) {
            runCatching { preferencesStore.setLastLoginIdentifier(hintEmail) }
        }
    }

    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_${fbUser.uid}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ProfileViewModel(userRepo, preferencesStore, fbUser.uid) as T
        }
    )

    val publicProfileState by profileViewModel.publicProfileState.collectAsStateWithLifecycle()
    val privateUser by profileViewModel.privateProfileState.collectAsStateWithLifecycle()
    val profileActionMsg by profileViewModel.actionMessage.collectAsStateWithLifecycle()
    val aiModelChoice by profileViewModel.aiModelChoice.collectAsStateWithLifecycle()
    val privateLocation by profileViewModel.privateLocation.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(profileActionMsg) {
        val msg = profileActionMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            profileViewModel.clearMessage()
        }
    }

    var loadingTimedOut by remember { mutableStateOf(false) }

    LaunchedEffect(publicProfileState) {
        if (publicProfileState is UiState.Loading) {
            loadingTimedOut = false
            delay(6000L)
            loadingTimedOut = true
        } else {
            loadingTimedOut = false
        }
    }

    when (val pState = publicProfileState) {
        UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VybLogoBadge(size = 76.dp)
                    Spacer(Modifier.height(18.dp))
                    CircularProgressIndicator()
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = if (loadingTimedOut) {
                            "La conexión con el servidor está tardando..."
                        } else {
                            "Cargando tu espacio VYB..."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = vybColors.secondaryText
                    )
                    if (loadingTimedOut) {
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = {
                                loadingTimedOut = false
                                profileViewModel.retryProfileLoad()
                            }) {
                                Text("Reintentar")
                            }
                            TextButton(onClick = { authViewModel.signOut(context) }) {
                                Text("Cerrar sesión")
                            }
                        }
                    }
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VybLogoBadge(size = 64.dp)
                    Spacer(Modifier.height(14.dp))
                    Text("No se pudo cargar tu perfil", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text(pState.message, style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { profileViewModel.retryProfileLoad() }) {
                            Text("Reintentar")
                        }
                        TextButton(onClick = { authViewModel.signOut(context) }) {
                            Text("Cerrar sesión")
                        }
                    }
                }
            }
        }
        is UiState.Success -> {
            val publicUser = pState.data
            if (publicUser == null) {
                val registrationViewModel: RegistrationViewModel = viewModel(
                    key = "reg_${fbUser.uid}",
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                            RegistrationViewModel(userRepo, fbUser.uid) as T
                    }
                )
                OnboardingProfileScreen(
                    registrationViewModel = registrationViewModel,
                    initialDisplayName = fbUser.displayName ?: "",
                    initialEmail = fbUser.email,
                    initialPhone = fbUser.phoneNumber,
                    initialAvatarUrl = fbUser.photoUrl?.toString(),
                    isAccountVerified = fbUser.isEmailVerified || !fbUser.phoneNumber.isNullOrBlank(),
                    onSignOut = { authViewModel.signOut(context) }
                )
            } else {
                val activeThemeMode by profileViewModel.themeMode.collectAsStateWithLifecycle()
                VYBTheme(
                    themeMode = activeThemeMode,
                    gradientPresetKey = publicUser.profileGradientPreset,
                    backgroundPresetKey = publicUser.profileBackgroundPreset,
                    backgroundUrl = publicUser.profileBackgroundUrl
                ) {
                    VybMainScaffold(
                        db = db,
                        userRepo = userRepo,
                        preferencesStore = preferencesStore,
                        publicUser = publicUser,
                        privateUser = privateUser,
                        isAccountVerified = fbUser.isEmailVerified || !fbUser.phoneNumber.isNullOrBlank(),
                        widthSizeClass = widthSizeClass,
                        networkStatus = networkStatus,
                        aiModelChoice = aiModelChoice,
                        privateAreaLabel = privateLocation?.areaLabel,
                        profileViewModel = profileViewModel,
                        snackbarHostState = snackbarHostState,
                        pendingNavTarget = pendingNavTarget,
                        onConsumeNavTarget = onConsumeNavTarget,
                        isInPipMode = isInPipMode,
                        onPipEligibleCallChanged = onPipEligibleCallChanged,
                        onSignOut = { authViewModel.signOut(context) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VybMainScaffold(
    db: FirebaseFirestore,
    userRepo: UserRepository,
    preferencesStore: PreferencesStore,
    publicUser: PublicUser,
    privateUser: PrivateUser?,
    isAccountVerified: Boolean,
    widthSizeClass: WindowWidthSizeClass,
    networkStatus: NetworkStatusSnapshot,
    aiModelChoice: com.example.data.model.AiModelChoice,
    privateAreaLabel: String?,
    profileViewModel: ProfileViewModel,
    snackbarHostState: SnackbarHostState,
    pendingNavTarget: NotificationNavTarget?,
    onConsumeNavTarget: () -> Unit,
    isInPipMode: Boolean = false,
    onPipEligibleCallChanged: (Boolean) -> Unit = {},
    onSignOut: () -> Unit
) {
    val feedRepo = remember(db) { FeedRepository(db) }
    val chatRepo = remember(db, feedRepo) { ChatRepository(db, feedRepo) }
    val vybNoteRepo = remember(db) { com.example.data.repository.VybNoteRepository(db, Firebase.auth) }
    val callRepo = remember(db) { CallRepository(db) }
    val aiRepo = remember { AiRepository() }

    val feedViewModel: FeedViewModel = viewModel(
        key = "feed_${publicUser.userId}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FeedViewModel(feedRepo, userRepo, preferencesStore, publicUser.userId) as T
        }
    )

    val outboxContext = LocalContext.current.applicationContext
    val chatViewModel: ChatViewModel = viewModel(
        key = "chat_${publicUser.userId}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ChatViewModel(
                    chatRepository = chatRepo,
                    userRepository = userRepo,
                    currentUserId = publicUser.userId,
                    outboxStore = OfflineMessageOutboxStore(outboxContext, publicUser.userId),
                    vybNoteRepository = vybNoteRepo
                ) as T
        }
    )

    LaunchedEffect(
        privateUser?.mutedChatIds,
        privateUser?.archivedChatIds,
        privateUser?.lockedChatIds,
        privateUser?.hideNotificationPreviews
    ) {
        privateUser?.let { priv ->
            if (priv.mutedChatIds.isNotEmpty()) {
                preferencesStore.setMutedChatIds(priv.mutedChatIds.toSet())
            }
            if (priv.archivedChatIds.isNotEmpty()) {
                preferencesStore.setArchivedChatIds(priv.archivedChatIds.toSet())
            }
            if (priv.lockedChatIds.isNotEmpty()) {
                preferencesStore.setLockedChatIds(priv.lockedChatIds.toSet())
            }
            preferencesStore.setHideNotificationPreviews(priv.hideNotificationPreviews)
        }
    }

    val isOnline = networkStatus.isOnline
    val callViewModel: CallViewModel = viewModel(
        key = "call_${publicUser.userId}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CallViewModel(callRepo, userRepo, publicUser.userId, chatRepo) as T
        }
    )

    LaunchedEffect(networkStatus) {
        chatViewModel.onConnectivityChanged(networkStatus.isOnline)
        callViewModel.onNetworkStatusChanged(networkStatus)
    }

    val assistantViewModel: AssistantViewModel = viewModel(
        key = "ai_${publicUser.userId}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AssistantViewModel(aiRepo) as T
        }
    )

    val spectrumViewModel: SpectrumViewModel = viewModel(
        key = "spectrum_${publicUser.userId}",
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SpectrumViewModel(
                    application = outboxContext as Application,
                    currentUid = publicUser.userId
                ) as T
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val vybColors = LocalVybColors.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val totalUnread by chatViewModel.totalUnreadCount.collectAsStateWithLifecycle()
    val savedContacts by chatViewModel.contactsState.collectAsStateWithLifecycle()
    val chatError by chatViewModel.errorMessage.collectAsStateWithLifecycle()
    val chatActionMsg by chatViewModel.actionMessage.collectAsStateWithLifecycle()
    val feedError by feedViewModel.actionError.collectAsStateWithLifecycle()
    val feedActionMsg by feedViewModel.actionMessage.collectAsStateWithLifecycle()
    val spectrumFeedback by spectrumViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val selectedChat by chatViewModel.selectedChat.collectAsStateWithLifecycle()
    val sinpeConfetti by chatViewModel.sinpeConfettiTrigger.collectAsStateWithLifecycle()
    val activeCall by callViewModel.activeCall.collectAsStateWithLifecycle()
    val activeGroupCallByChatId by callViewModel.activeGroupCallByChatId.collectAsStateWithLifecycle()
    val rawChatsState by chatViewModel.rawChatsState.collectAsStateWithLifecycle()
    val totalChatBadges = totalUnread

    var assistantRequest by remember { mutableStateOf<AssistantLaunchRequest?>(null) }
    var pendingCall by remember { mutableStateOf<PendingAnyCallRequest?>(null) }
    var callPermissionDenialFeature by remember { mutableStateOf<PermissionFeature?>(null) }
    var lastNotifiedCallId by remember { mutableStateOf<String?>(null) }
    var inAppBanner by remember { mutableStateOf<InAppNotificationBannerData?>(null) }

    val appUpdateManager = remember(context, preferencesStore) {
        AppUpdateManager(context, preferencesStore)
    }
    val updateUiState by appUpdateManager.state.collectAsStateWithLifecycle()
    val availableOtaRelease by appUpdateManager.availableRelease.collectAsStateWithLifecycle()
    val appDistributionUpdater = remember { FirebaseAppDistributionUpdater() }
    val appDistributionState by appDistributionUpdater.state.collectAsStateWithLifecycle()
    val availableDistRelease by appDistributionUpdater.availableRelease.collectAsStateWithLifecycle()
    val availableUpdateRelease = availableDistRelease ?: availableOtaRelease
    var manualUpdateCheckInProgress by remember { mutableStateOf(false) }

    var chatsHydrated by remember(publicUser.userId) { mutableStateOf(false) }
    var seenChatMsgTimestamps by remember(publicUser.userId) { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var notificationPermissionAsked by remember(publicUser.userId) { mutableStateOf(false) }

    val callSoundManager = remember(context) { CallSoundManager(context.applicationContext) }
    var hadActiveCall by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var isAppInForeground by remember { mutableStateOf(true) }
    val cachedFcmToken by preferencesStore.fcmToken.collectAsStateWithLifecycle(initialValue = null)
    val instantBgAlertsEnabled by preferencesStore.instantBackgroundAlertsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val appLockEnabled by preferencesStore.appLockEnabled.collectAsStateWithLifecycle(initialValue = false)
    val hasConfiguredPin by preferencesStore.hasConfiguredAppLockPin.collectAsStateWithLifecycle(initialValue = false)
    val biometricUnlockEnabled by preferencesStore.biometricUnlockEnabled.collectAsStateWithLifecycle(initialValue = true)
    val appLockTimeoutSec by preferencesStore.appLockTimeoutSec.collectAsStateWithLifecycle(initialValue = 0L)
    val screenshotProtectionEnabled by preferencesStore.screenshotProtectionEnabled.collectAsStateWithLifecycle(initialValue = false)
    val hideNotificationPreviews by preferencesStore.hideNotificationPreviews.collectAsStateWithLifecycle(initialValue = false)
    val lockedChatIds by preferencesStore.lockedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val pinFailedAttempts by preferencesStore.pinFailedAttempts.collectAsStateWithLifecycle(initialValue = 0)
    val pinLockoutUntilMs by preferencesStore.pinLockoutUntilMs.collectAsStateWithLifecycle(initialValue = 0L)

    var isAppLocked by remember(publicUser.userId) { mutableStateOf(false) }
    var lastBackgroundAtMs by remember(publicUser.userId) { mutableStateOf(0L) }
    var appLockError by remember(publicUser.userId) { mutableStateOf<String?>(null) }

    // Cold-start lock check (avoids locking immediately when user first configures a PIN in Settings)
    LaunchedEffect(publicUser.userId) {
        val initialEnabled = runCatching { preferencesStore.appLockEnabled.first() }.getOrDefault(false)
        val initialHasPin = runCatching { preferencesStore.hasConfiguredAppLockPin.first() }.getOrDefault(false)
        if (initialEnabled && initialHasPin) {
            isAppLocked = true
        }
    }

    // Automatically unlock if user disables App Lock
    LaunchedEffect(appLockEnabled, hasConfiguredPin) {
        if (!appLockEnabled || !hasConfiguredPin) {
            isAppLocked = false
            appLockError = null
        }
    }

    // Dynamic OS-level anti-screenshot / anti-recents protection (FLAG_SECURE)
    DisposableEffect(context, screenshotProtectionEnabled, isAppLocked) {
        val hostActivity = generateSequence(context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>()
            .firstOrNull()
        val shouldSecureWindow = screenshotProtectionEnabled || isAppLocked
        if (shouldSecureWindow) {
            hostActivity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            hostActivity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose { }
    }

    LaunchedEffect(publicUser.userId, instantBgAlertsEnabled, isAppInForeground) {
        VybInstantAlertsService.syncServiceState(
            context = context,
            enabled = instantBgAlertsEnabled,
            isAppInForeground = isAppInForeground
        )
    }

    DisposableEffect(callSoundManager) {
        onDispose { callSoundManager.stopAll() }
    }

    val lastSeenVisibility = PrivacyVisibility.fromKey(privateUser?.lastSeenVisibility)
    val onlineStatusVisibility = PrivacyVisibility.fromKey(privateUser?.onlineStatusVisibility)
    val showOnlineStatus = onlineStatusVisibility != PrivacyVisibility.NOBODY ||
        lastSeenVisibility != PrivacyVisibility.NOBODY

    LaunchedEffect(
        publicUser.userId,
        isAppInForeground,
        showOnlineStatus,
        lastSeenVisibility,
        onlineStatusVisibility
    ) {
        userRepo.updatePresence(
            isOnline = isAppInForeground,
            showOnlineStatus = showOnlineStatus,
            lastSeenVisibility = lastSeenVisibility,
            onlineStatusVisibility = onlineStatusVisibility
        )
    }

    DisposableEffect(
        lifecycleOwner,
        context,
        showOnlineStatus,
        lastSeenVisibility,
        onlineStatusVisibility,
        appLockEnabled,
        hasConfiguredPin,
        appLockTimeoutSec
    ) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isAppInForeground = true
                    ActiveChatTracker.isAppForeground = true
                    if (lastBackgroundAtMs > 0L && VybSecurityManager.shouldLockOnResume(
                            appLockEnabled = appLockEnabled,
                            hasConfiguredPin = hasConfiguredPin,
                            lastBackgroundAtMs = lastBackgroundAtMs,
                            timeoutSec = appLockTimeoutSec
                        )
                    ) {
                        isAppLocked = true
                        appLockError = null
                    }
                    scope.launch {
                        PushNotificationRegistrar.syncFcmToken(context, userRepo, preferencesStore)
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppInForeground = false
                    ActiveChatTracker.isAppForeground = false
                    lastBackgroundAtMs = System.currentTimeMillis()
                    scope.launch {
                        userRepo.updatePresence(
                            isOnline = false,
                            showOnlineStatus = showOnlineStatus,
                            lastSeenVisibility = lastSeenVisibility,
                            onlineStatusVisibility = onlineStatusVisibility
                        )
                    }
                    PushNotificationRegistrar.triggerExpeditedSync(context)
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            ActiveChatTracker.isAppForeground = false
            ActiveChatTracker.activeChatId = null
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(selectedChat?.id, currentDest?.route) {
        val visibleChatId = if (currentDest?.hasRoute<RouteChats>() == true) {
            selectedChat?.id
        } else {
            null
        }
        ActiveChatTracker.activeChatId = visibleChatId
        if (!visibleChatId.isNullOrBlank()) {
            NotificationHelper.cancelNotificationsForChat(context, visibleChatId)
        }
    }

    // Keep external launcher icon badge & persisted unread count synchronized in real time
    LaunchedEffect(totalChatBadges) {
        val badgeCount = totalChatBadges.toInt().coerceIn(0, 999)
        preferencesStore.setUnreadBadgeCount(badgeCount)
        NotificationHelper.updateLauncherBadgeCount(context, badgeCount)
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            if (granted) {
                PermissionHelper.recordGranted(context, Manifest.permission.POST_NOTIFICATIONS)
                PushNotificationRegistrar.syncFcmToken(context, userRepo, preferencesStore)
                VybInstantAlertsService.syncServiceState(
                    context = context,
                    enabled = instantBgAlertsEnabled,
                    isAppInForeground = isAppInForeground
                )
            }
        }
    }

    // Prompt POST_NOTIFICATIONS cleanly once on the Chats launch screen (Android 13+)
    LaunchedEffect(publicUser.userId, currentDest?.route) {
        val onHomeScreen = currentDest == null || currentDest.hasRoute<RouteChats>()
        if (onHomeScreen &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPermissionAsked &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionAsked = true
            val alreadyPrompted = preferencesStore.hasPromptedNotificationsOnce()
            if (!alreadyPrompted) {
                preferencesStore.markNotificationsPromptedOnce()
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Silent OTA + App Distribution update check + push sync
    LaunchedEffect(publicUser.userId) {
        PushNotificationRegistrar.scheduleBackgroundSync(context)
        PushNotificationRegistrar.syncFcmToken(context, userRepo, preferencesStore)
        appDistributionUpdater.checkForAvailableReleaseSilently()
        appUpdateManager.checkForUpdatesSilentlyIfDue()
    }

    LaunchedEffect(appDistributionState) {
        val feedback = appDistributionState as? AppDistributionCheckState.Feedback ?: return@LaunchedEffect
        Toast.makeText(
            context,
            feedback.message,
            if (feedback.isError) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        ).show()
        appDistributionUpdater.consumeFeedback()
    }

    LaunchedEffect(privateUser?.userId, privateUser?.fcmToken, cachedFcmToken) {
        val currentPrivate = privateUser ?: return@LaunchedEffect
        val token = cachedFcmToken
        if (!token.isNullOrBlank() && currentPrivate.fcmToken != token) {
            userRepo.saveFcmToken(token)
        } else if (currentPrivate.fcmToken.isNullOrBlank()) {
            PushNotificationRegistrar.syncFcmToken(context, userRepo, preferencesStore)
        }
    }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val req = pendingCall
        pendingCall = null
        if (req != null) {
            val audioOk = grants[Manifest.permission.RECORD_AUDIO] == true ||
                PermissionHelper.hasAudioPermission(context)
            val videoOk = !req.isVideo ||
                grants[Manifest.permission.CAMERA] == true ||
                PermissionHelper.hasCameraPermission(context)
            if (audioOk && videoOk) {
                scope.launch {
                    PermissionHelper.recordGranted(context, Manifest.permission.RECORD_AUDIO)
                    if (req.isVideo) PermissionHelper.recordGranted(context, Manifest.permission.CAMERA)
                }
                when (req) {
                    is PendingAnyCallRequest.Direct -> {
                        callViewModel.startOutgoingCall(
                            context = context,
                            caller = publicUser,
                            calleeUid = req.calleeUid,
                            calleeName = req.calleeName,
                            calleeAvatar = req.calleeAvatar,
                            isVideo = req.isVideo
                        )
                    }
                    is PendingAnyCallRequest.Group -> {
                        callViewModel.startOutgoingGroupCall(
                            context = context,
                            caller = publicUser,
                            chat = req.chat,
                            isVideo = req.isVideo
                        )
                    }
                    is PendingAnyCallRequest.Join -> {
                        callViewModel.joinGroupCall(
                            context = context,
                            session = req.session
                        )
                    }
                    is PendingAnyCallRequest.AcceptIncoming -> {
                        if (!req.callId.isNullOrBlank()) {
                            callViewModel.acceptIncomingCallById(context, req.callId)
                        } else {
                            callViewModel.acceptIncomingCall(context)
                        }
                    }
                }
            } else {
                val missingPerm = if (!audioOk) {
                    Manifest.permission.RECORD_AUDIO
                } else {
                    Manifest.permission.CAMERA
                }
                val feature = if (!audioOk) PermissionFeature.MICROPHONE else PermissionFeature.CAMERA
                scope.launch {
                    if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, missingPerm)) {
                        callPermissionDenialFeature = feature
                    } else {
                        Toast.makeText(
                            context,
                            "Activa micrófono y cámara para iniciar la llamada.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    fun missingCallPermissions(isVideo: Boolean): List<String> = buildList {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            add(Manifest.permission.RECORD_AUDIO)
        }
        if (isVideo && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            add(Manifest.permission.CAMERA)
        }
    }

    fun launchCallWithPermissionCheck(
        calleeUid: String,
        calleeName: String,
        calleeAvatar: String?,
        isVideo: Boolean
    ) {
        val needed = missingCallPermissions(isVideo)
        if (needed.isEmpty()) {
            callViewModel.startOutgoingCall(
                context = context,
                caller = publicUser,
                calleeUid = calleeUid,
                calleeName = calleeName,
                calleeAvatar = calleeAvatar,
                isVideo = isVideo
            )
        } else {
            pendingCall = PendingAnyCallRequest.Direct(calleeUid, calleeName, calleeAvatar, isVideo)
            callPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    fun launchGroupCallWithPermissionCheck(chat: Chat, isVideo: Boolean) {
        val needed = missingCallPermissions(isVideo)
        if (needed.isEmpty()) {
            callViewModel.startOutgoingGroupCall(
                context = context,
                caller = publicUser,
                chat = chat,
                isVideo = isVideo
            )
        } else {
            pendingCall = PendingAnyCallRequest.Group(chat, isVideo)
            callPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    fun joinGroupCallWithPermissionCheck(session: CallSession) {
        val isVideo = session.callType == "video"
        val needed = missingCallPermissions(isVideo)
        if (needed.isEmpty()) {
            callViewModel.joinGroupCall(context = context, session = session)
        } else {
            pendingCall = PendingAnyCallRequest.Join(session, isVideo)
            callPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    fun acceptIncomingCallWithPermissionCheck(session: CallSession) {
        val isVideo = session.callType == "video"
        val needed = missingCallPermissions(isVideo)
        if (needed.isEmpty()) {
            callViewModel.acceptIncomingCall(context)
        } else {
            pendingCall = PendingAnyCallRequest.AcceptIncoming(isVideo = isVideo, callId = session.id)
            callPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    fun acceptIncomingCallByIdWithPermissionCheck(callId: String, isVideo: Boolean) {
        val needed = missingCallPermissions(isVideo)
        if (needed.isEmpty()) {
            callViewModel.acceptIncomingCallById(context, callId)
        } else {
            pendingCall = PendingAnyCallRequest.AcceptIncoming(isVideo = isVideo, callId = callId)
            callPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(chatError) {
        val err = chatError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            chatViewModel.clearError()
        }
    }

    LaunchedEffect(chatActionMsg) {
        val msg = chatActionMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            chatViewModel.clearActionMessage()
        }
    }

    LaunchedEffect(feedError) {
        val err = feedError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            feedViewModel.clearError()
        }
    }

    LaunchedEffect(feedActionMsg) {
        val msg = feedActionMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            feedViewModel.clearActionMessage()
        }
    }

    LaunchedEffect(spectrumFeedback) {
        val msg = spectrumFeedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            spectrumViewModel.clearFeedback()
        }
    }

    // Manage ringing, ringback, and end call tones
    LaunchedEffect(
        activeCall.session?.id,
        activeCall.session?.status,
        activeCall.isIncoming,
        activeCall.isConnected,
        activeCall.connectionPhase,
        privateUser?.soundEnabled,
        privateUser?.callAlertsEnabled
    ) {
        val sess = activeCall.session
        val soundOk = privateUser?.soundEnabled != false
        val callAlertsOk = privateUser?.callAlertsEnabled != false
        val isNegotiatingOrLive = activeCall.isConnected ||
            activeCall.connectionPhase == com.example.ui.viewmodel.CallConnectionPhase.CONNECTING ||
            activeCall.connectionPhase == com.example.ui.viewmodel.CallConnectionPhase.CONNECTED ||
            activeCall.connectionPhase == com.example.ui.viewmodel.CallConnectionPhase.RECONNECTING ||
            activeCall.connectionPhase == com.example.ui.viewmodel.CallConnectionPhase.FAILED ||
            sess?.status == "active"
        when {
            sess == null -> {
                if (hadActiveCall) {
                    callSoundManager.playEndTone(allowSound = soundOk)
                } else {
                    callSoundManager.stopAll()
                }
                hadActiveCall = false
            }
            isNegotiatingOrLive -> {
                hadActiveCall = true
                callSoundManager.stopAll()
            }
            sess.status == "ringing" && activeCall.isIncoming -> {
                hadActiveCall = true
                callSoundManager.startIncomingRingtone(
                    allowSound = soundOk && callAlertsOk,
                    allowVibrate = callAlertsOk
                )
            }
            sess.status == "ringing" && !activeCall.isIncoming -> {
                hadActiveCall = true
                callSoundManager.startOutgoingRingback(allowSound = soundOk)
            }
            else -> {
                hadActiveCall = true
                callSoundManager.stopAll()
            }
        }
    }

    // Auto-dismiss in-app notification banner
    LaunchedEffect(inAppBanner?.id) {
        val bannerId = inAppBanner?.id ?: return@LaunchedEffect
        delay(4500L)
        if (inAppBanner?.id == bannerId) {
            inAppBanner = null
        }
    }

    val mutedChatIds by preferencesStore.mutedChatIds.collectAsStateWithLifecycle(initialValue = emptySet())

    LaunchedEffect(privateUser?.soundEnabled, privateUser?.callAlertsEnabled) {
        preferencesStore.setAlertPreferences(
            soundEnabled = privateUser?.soundEnabled != false,
            callAlertsEnabled = privateUser?.callAlertsEnabled != false
        )
    }

    // Notify on incoming message / SINPE / Buzz (system notification + in-app floating alert)
    LaunchedEffect(rawChatsState, isOnline, mutedChatIds, privateUser?.soundEnabled) {
        val chats = ((rawChatsState as? UiState.Success)?.data ?: return@LaunchedEffect)
            .filter { publicUser.userId !in it.hiddenForUids }
        if (isOnline) {
            chatViewModel.acknowledgeChatsDelivered(chats)
        }
        val currentMap = chats.associate { chat ->
            val millis = chat.lastMessageAt?.let { it.seconds * 1000L + it.nanoseconds / 1_000_000L } ?: 0L
            chat.id to millis
        }
        if (!chatsHydrated) {
            seenChatMsgTimestamps = currentMap
            chatsHydrated = true
            return@LaunchedEffect
        }

        val soundEnabled = privateUser?.soundEnabled != false
        val updatedUnreadChat = chats.firstOrNull { chat ->
            val unread = chat.unreadCounts[publicUser.userId] ?: 0L
            val newTs = currentMap[chat.id] ?: 0L
            val prevTs = seenChatMsgTimestamps[chat.id] ?: 0L
            val allowedByPrefs = NotificationHelper.shouldNotifyChatMessage(
                chatId = chat.id,
                mutedChatIds = mutedChatIds,
                soundEnabled = soundEnabled,
                isAppForeground = isAppInForeground,
                activeVisibleChatId = ActiveChatTracker.activeChatId
            )
            unread > 0L &&
                chat.lastMessageSenderId != publicUser.userId &&
                allowedByPrefs &&
                newTs > prevTs
        }
        seenChatMsgTimestamps = currentMap

        if (updatedUnreadChat != null) {
            val isBillSplit = updatedUnreadChat.lastMessageText.contains("Dividir cuenta", ignoreCase = true) ||
                updatedUnreadChat.lastMessageText.contains("Cuenta compartida", ignoreCase = true) ||
                updatedUnreadChat.lastMessageText.contains("₡")
            val isBuzz = ChatViewModel.isBuzzPreviewText(updatedUnreadChat.lastMessageText)
            val msgTs = currentMap[updatedUnreadChat.id] ?: 0L
            val eventKey = "msg_${updatedUnreadChat.id}_$msgTs"
            val isNewEvent = preferencesStore.markEventNotifiedIfNew(eventKey)
            val title = ChatViewModel.resolveChatDisplayTitle(updatedUnreadChat, publicUser.userId)
            val body = if (isBuzz) {
                "$title te envió un bip"
            } else {
                updatedUnreadChat.lastMessageText.ifBlank { "Tienes un mensaje nuevo" }
            }
            val channelType = when {
                isBuzz -> "buzz"
                isBillSplit -> "sinpe"
                else -> "chat"
            }
            val isGroup = updatedUnreadChat.chatType == "group"
            val senderUid = updatedUnreadChat.lastMessageSenderId
                ?: ChatViewModel.resolvePeerUid(updatedUnreadChat, publicUser.userId)
            val senderName = senderUid?.let { updatedUnreadChat.participantNames[it] }
                ?.takeIf { it.isNotBlank() }
                ?: title
            val rawAvatarUrl = senderUid?.let { updatedUnreadChat.participantAvatars[it] }
                ?.takeIf { it.isNotBlank() }
                ?: ChatViewModel.resolvePeerAvatar(updatedUnreadChat, publicUser.userId)
            val resolvedAvatarUrl = com.example.core.NotificationAvatarLoader.resolveAvatarUrlForSender(
                context = context,
                initialAvatarUrl = rawAvatarUrl,
                senderUid = senderUid
            )
            val shouldRedactAlert = hideNotificationPreviews || (updatedUnreadChat.id in lockedChatIds)
            if (isNewEvent) {
                val avatarBitmap = if (shouldRedactAlert) {
                    null
                } else {
                    com.example.core.NotificationAvatarLoader.loadNotificationAvatarBitmap(
                        context = context,
                        avatarUrl = resolvedAvatarUrl,
                        displayName = senderName,
                        senderUid = senderUid
                    )
                }
                NotificationHelper.showNotification(
                    context = context,
                    channelType = channelType,
                    title = title,
                    body = body,
                    notificationId = updatedUnreadChat.id.hashCode(),
                    targetChatId = updatedUnreadChat.id,
                    unreadCount = totalChatBadges.toInt().coerceAtLeast(1),
                    senderAvatarBitmap = avatarBitmap,
                    senderName = senderName,
                    senderUid = senderUid,
                    isGroupConversation = isGroup,
                    redactPreview = shouldRedactAlert
                )
            }
            if (isAppInForeground) {
                inAppBanner = InAppNotificationBannerData(
                    id = eventKey,
                    title = if (shouldRedactAlert) "VYB" else title,
                    body = if (shouldRedactAlert) "Nuevo mensaje protegido" else body,
                    channelType = channelType,
                    targetChatId = if (shouldRedactAlert) null else updatedUnreadChat.id,
                    avatarUrl = if (shouldRedactAlert) null else resolvedAvatarUrl
                )
            }
        }
    }

    // Notify on incoming P2P/group call (uses FullScreenIntent lockscreen call activity)
    LaunchedEffect(activeCall.session?.id, activeCall.isIncoming, activeCall.isConnected, isAppInForeground) {
        val sess = activeCall.session
        if (sess == null || !activeCall.isIncoming || activeCall.isConnected) {
            lastNotifiedCallId?.let { prevId ->
                NotificationHelper.cancelNotification(context, prevId.hashCode())
                NotificationHelper.cancelNotification(context, ("call_$prevId").hashCode())
            }
            if (sess != null && sess.id.isNotBlank()) {
                NotificationHelper.cancelNotification(context, sess.id.hashCode())
                NotificationHelper.cancelNotification(context, ("call_${sess.id}").hashCode())
            }
            lastNotifiedCallId = null
            return@LaunchedEffect
        }
        if (!isAppInForeground && sess.id.isNotBlank() && sess.id != lastNotifiedCallId) {
            lastNotifiedCallId = sess.id
            if (privateUser?.callAlertsEnabled != false) {
                val eventKey = "call_${sess.id}"
                if (preferencesStore.markEventNotifiedIfNew(eventKey)) {
                    val callerBitmap = com.example.core.NotificationAvatarLoader.loadNotificationAvatarBitmap(
                        context = context,
                        avatarUrl = sess.callerAvatar,
                        displayName = sess.callerName,
                        senderUid = sess.callerId
                    )
                    NotificationHelper.showIncomingCallNotification(
                        context = context,
                        callId = sess.id,
                        callerName = sess.callerName,
                        callerAvatar = sess.callerAvatar,
                        callType = sess.callType,
                        isGroupCall = sess.groupCall,
                        groupTitle = sess.groupTitle,
                        callerAvatarBitmap = callerBitmap
                    )
                }
            }
        }
    }

    val navItems = remember {
        listOf(
            VybNavItem(RouteChats, "Chats", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
            VybNavItem(
                RouteHistorias,
                "Historias",
                com.example.ui.components.VybStoriesIcons.Filled,
                com.example.ui.components.VybStoriesIcons.Outlined,
                "nav_historias"
            ),
            VybNavItem(RouteLlamadas, "Llamadas", Icons.Filled.Call, Icons.Outlined.Call, "nav_llamadas"),
            VybNavItem(RoutePerfil, "Perfil", Icons.Filled.Person, Icons.Outlined.Person, "nav_perfil")
        )
    }

    val navHaptics = LocalHapticFeedback.current
    var chatsScrollToTopTick by remember { mutableStateOf(0) }
    var callsScrollToTopTick by remember { mutableStateOf(0) }

    fun navigateToRoute(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun onNavTabSelected(route: Any, alreadySelected: Boolean) {
        navHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (alreadySelected) {
            when (route) {
                RouteChats -> chatsScrollToTopTick++
                RouteLlamadas -> callsScrollToTopTick++
            }
        } else {
            navigateToRoute(route)
        }
    }

    var pendingAutoAcceptCallId by remember { mutableStateOf<String?>(null) }
    var pendingAutoAcceptIsVideo by remember { mutableStateOf(false) }

    LaunchedEffect(pendingNavTarget) {
        val target = pendingNavTarget ?: return@LaunchedEffect
        if (!target.acceptCallId.isNullOrBlank()) {
            pendingAutoAcceptCallId = target.acceptCallId
            pendingAutoAcceptIsVideo = target.acceptCallIsVideo
            NotificationHelper.cancelNotification(context, target.acceptCallId.hashCode())
        }
        when {
            target.openCallsTab -> navigateToRoute(RouteLlamadas)
            target.openRequestsTab -> {
                chatViewModel.openChat(null)
                chatViewModel.setChatFilter(ChatFilter.ALL)
                navigateToRoute(RouteChats)
            }
            !target.targetChatId.isNullOrBlank() -> {
                chatViewModel.setChatFilter(ChatFilter.ALL)
                if (target.targetChatId in lockedChatIds) {
                    chatViewModel.openChat(null)
                    Toast.makeText(
                        context,
                        "Desbloquea tu bóveda de chats protegidos para ver este mensaje.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    chatViewModel.openChat(
                        chatId = target.targetChatId,
                        sendReadReceipt = privateUser?.readReceipts != false
                    )
                }
                navigateToRoute(RouteChats)
            }
        }
        onConsumeNavTarget()
    }

    LaunchedEffect(pendingAutoAcceptCallId, activeCall.session?.id, activeCall.isIncoming) {
        val wantedId = pendingAutoAcceptCallId ?: return@LaunchedEffect
        val sess = activeCall.session
        if (sess != null && sess.id == wantedId && activeCall.isIncoming) {
            pendingAutoAcceptCallId = null
            acceptIncomingCallWithPermissionCheck(sess)
        } else if (sess == null) {
            pendingAutoAcceptCallId = null
            acceptIncomingCallByIdWithPermissionCheck(
                callId = wantedId,
                isVideo = pendingAutoAcceptIsVideo
            )
        }
    }

    val useNavRail = widthSizeClass != WindowWidthSizeClass.Compact
    val isInChatRoom = currentDest?.hasRoute<RouteChats>() == true && selectedChat != null
    val isOnProfileTab = currentDest?.hasRoute<RoutePerfil>() == true

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Global reactive theme background constrained cleanly below system status bar insets
        com.example.ui.components.ProfileFullScreenBackground(
            backgroundPresetKey = publicUser.profileBackgroundPreset,
            backgroundUrl = publicUser.profileBackgroundUrl,
            isDark = vybColors.isDark,
            modifier = Modifier
                .statusBarsPadding()
                .testTag("vyb_global_theme_background")
        )
        // Subtle readability veil on Inicio, Chats list, and Llamadas so custom backgrounds never overwhelm content
        if (vybColors.hasCustomBackground && !isOnProfileTab && !isInChatRoom) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .background(
                        if (vybColors.isDark) {
                            Color(0xFF04060D).copy(alpha = 0.28f)
                        } else {
                            Color(0xFFF6F8FE).copy(alpha = 0.30f)
                        }
                    )
            )
        }
        // Controlled solid status-bar strip synced with active Light/AMOLED mode and global theme
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(vybColors.statusBarSurface)
                .align(Alignment.TopCenter)
                .testTag("vyb_status_bar_shield")
        )
        Scaffold(
            snackbarHost = { VybFloatingSnackbarHost(snackbarHostState) },
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            bottomBar = {
                AnimatedVisibility(
                    visible = !useNavRail && !isInChatRoom,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(30.dp),
                            color = vybColors.glassNavContainer,
                            border = BorderStroke(1.dp, vybColors.glassBorderBrush),
                            tonalElevation = 0.dp,
                            shadowElevation = if (vybColors.isDark) 14.dp else 12.dp,
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxWidth()
                                .testTag("vyb_floating_nav_capsule")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(66.dp)
                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                navItems.forEach { item ->
                                    val selected = when (item.route) {
                                        RouteChats -> currentDest?.hasRoute<RouteChats>() == true
                                        RouteHistorias -> currentDest?.hasRoute<RouteHistorias>() == true
                                        RouteLlamadas -> currentDest?.hasRoute<RouteLlamadas>() == true
                                        RoutePerfil -> currentDest?.hasRoute<RoutePerfil>() == true
                                        else -> false
                                    }
                                    val contentTint by animateColorAsState(
                                        targetValue = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            vybColors.secondaryText
                                        },
                                        animationSpec = tween(200),
                                        label = "nav_icon_${item.testTag}"
                                    )
                                    val pillBgColor by animateColorAsState(
                                        targetValue = if (selected) {
                                            vybColors.glassNavActivePill
                                        } else {
                                            Color.Transparent
                                        },
                                        animationSpec = tween(220),
                                        label = "nav_pill_bg_${item.testTag}"
                                    )
                                    val pillBorderColor by animateColorAsState(
                                        targetValue = if (selected) {
                                            MaterialTheme.colorScheme.primary.copy(
                                                alpha = if (vybColors.isDark) 0.30f else 0.18f
                                            )
                                        } else {
                                            Color.Transparent
                                        },
                                        animationSpec = tween(220),
                                        label = "nav_pill_border_${item.testTag}"
                                    )
                                    val iconScale by animateFloatAsState(
                                        targetValue = if (selected) 1.07f else 1.0f,
                                        animationSpec = spring(
                                            dampingRatio = 0.68f,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "nav_icon_scale_${item.testTag}"
                                    )
                                    val pillShape = RoundedCornerShape(24.dp)
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(pillShape)
                                            .background(pillBgColor)
                                            .border(0.85.dp, pillBorderColor, pillShape)
                                            .selectable(
                                                selected = selected,
                                                role = Role.Tab,
                                                onClick = { onNavTabSelected(item.route, selected) }
                                            )
                                            .testTag(item.testTag),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                        ) {
                                            val iconVec = if (selected) item.selectedIcon else item.unselectedIcon
                                            if (item.route == RouteChats && totalChatBadges > 0L) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(
                                                            containerColor = MaterialTheme.colorScheme.primary,
                                                            contentColor = Color.White
                                                        ) {
                                                            Text(
                                                                text = totalChatBadges.coerceAtMost(99L).toString(),
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = iconVec,
                                                        contentDescription = item.label,
                                                        tint = contentTint,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            } else if (item.route == RoutePerfil) {
                                                val avatarRingColor by animateColorAsState(
                                                    targetValue = if (selected) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        vybColors.secondaryText.copy(alpha = 0.45f)
                                                    },
                                                    animationSpec = tween(180),
                                                    label = "nav_profile_avatar_ring"
                                                )
                                                val profileAvatarBox: @Composable () -> Unit = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(25.dp)
                                                            .clip(CircleShape)
                                                            .border(
                                                                width = if (selected) 2.dp else 1.2.dp,
                                                                color = avatarRingColor,
                                                                shape = CircleShape
                                                            )
                                                            .padding(1.5.dp)
                                                            .testTag("nav_profile_avatar"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        com.example.ui.components.VybAvatar(
                                                            avatarUrl = publicUser.avatarUrl,
                                                            displayName = publicUser.displayName.ifBlank { "Usuario" },
                                                            size = 22.dp
                                                        )
                                                    }
                                                }
                                                if (availableUpdateRelease != null) {
                                                    BadgedBox(
                                                        badge = {
                                                            Badge(
                                                                containerColor = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier
                                                                    .size(8.dp)
                                                                    .testTag("nav_profile_update_badge")
                                                            )
                                                        }
                                                    ) {
                                                        profileAvatarBox()
                                                    }
                                                } else {
                                                    profileAvatarBox()
                                                }
                                            } else if (item.route == RouteHistorias && selected) {
                                                val isSolidAccent = vybColors.accentColors.size < 2 ||
                                                    vybColors.accentColors.first() == vybColors.accentColors.last()
                                                if (isSolidAccent) {
                                                    Icon(
                                                        imageVector = iconVec,
                                                        contentDescription = item.label,
                                                        tint = contentTint,
                                                        modifier = Modifier.size(23.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = iconVec,
                                                        contentDescription = item.label,
                                                        tint = Color.White,
                                                        modifier = Modifier
                                                            .size(23.dp)
                                                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                                                            .drawWithCache {
                                                                onDrawWithContent {
                                                                    drawContent()
                                                                    drawRect(
                                                                        brush = vybColors.horizontalAccentBrush,
                                                                        blendMode = BlendMode.SrcIn
                                                                    )
                                                                }
                                                            }
                                                    )
                                                }
                                            } else {
                                                Icon(
                                                    imageVector = iconVec,
                                                    contentDescription = item.label,
                                                    tint = contentTint,
                                                    modifier = Modifier.size(if (item.route == RouteHistorias) 23.dp else 22.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = item.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.5.sp,
                                                    lineHeight = 12.sp
                                                ),
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = contentTint,
                                                maxLines = 1,
                                                softWrap = false,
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
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = vybColors.glassNavContainer,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        VybLogoBadge(size = 40.dp)
                        Spacer(Modifier.height(20.dp))
                        navItems.forEach { item ->
                            val selected = when (item.route) {
                                RouteChats -> currentDest?.hasRoute<RouteChats>() == true
                                RouteHistorias -> currentDest?.hasRoute<RouteHistorias>() == true
                                RouteLlamadas -> currentDest?.hasRoute<RouteLlamadas>() == true
                                RoutePerfil -> currentDest?.hasRoute<RoutePerfil>() == true
                                else -> false
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavTabSelected(item.route, selected) },
                                alwaysShowLabel = true,
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = if (vybColors.isDark) Color.White else MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = vybColors.secondaryText,
                                    unselectedTextColor = vybColors.secondaryText
                                ),
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    val iconVec = if (selected) item.selectedIcon else item.unselectedIcon
                                    if (item.route == RouteChats && totalChatBadges > 0L) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(totalChatBadges.coerceAtMost(99L).toString())
                                                }
                                            }
                                        ) {
                                            Icon(iconVec, contentDescription = item.label)
                                        }
                                    } else if (item.route == RoutePerfil) {
                                        val railAvatarBox: @Composable () -> Unit = {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .border(
                                                        width = if (selected) 2.dp else 1.2.dp,
                                                        color = if (selected) Color.White else vybColors.secondaryText.copy(alpha = 0.45f),
                                                        shape = CircleShape
                                                    )
                                                    .padding(1.5.dp)
                                                    .testTag("rail_profile_avatar"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                com.example.ui.components.VybAvatar(
                                                    avatarUrl = publicUser.avatarUrl,
                                                    displayName = publicUser.displayName.ifBlank { "Usuario" },
                                                    size = 23.dp
                                                )
                                            }
                                        }
                                        if (availableUpdateRelease != null) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .testTag("rail_profile_update_badge")
                                                    )
                                                }
                                            ) {
                                                railAvatarBox()
                                            }
                                        } else {
                                            railAvatarBox()
                                        }
                                    } else if (item.route == RouteHistorias && selected) {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = item.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = iconVec,
                                            contentDescription = item.label,
                                            modifier = Modifier.size(if (item.route == RouteHistorias) 24.dp else 22.dp)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(vybColors.hairlineBorder)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(bottom = if (useNavRail) 0.dp else innerPadding.calculateBottomPadding() * 0f)
                ) {
                    OfflineIndicator(isOnline = isOnline)

                    NavHost(
                        navController = navController,
                        startDestination = RouteChats,
                        enterTransition = {
                            fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { it / 20 }
                        },
                        exitTransition = {
                            fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { -it / 28 }
                        },
                        popEnterTransition = {
                            fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { -it / 20 }
                        },
                        popExitTransition = {
                            fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { it / 28 }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<RouteHistorias> {
                            StoriesWallScreen(
                                feedViewModel = feedViewModel,
                                currentUser = publicUser,
                                privateAreaLabel = privateAreaLabel,
                                widthSizeClass = widthSizeClass,
                                onReplyToStoryAuthor = { authorId, authorName, authorAvatar, replyText ->
                                    chatViewModel.startDirectChat(
                                        currentUser = publicUser,
                                        peerUid = authorId,
                                        peerName = authorName,
                                        peerAvatar = authorAvatar,
                                        initialMessage = replyText,
                                        onOpened = { navigateToRoute(RouteChats) }
                                    )
                                },
                                onMessageStoryViewer = { viewerUid, viewerName, viewerAvatar ->
                                    chatViewModel.startDirectChat(
                                        currentUser = publicUser,
                                        peerUid = viewerUid,
                                        peerName = viewerName,
                                        peerAvatar = viewerAvatar,
                                        onOpened = { navigateToRoute(RouteChats) }
                                    )
                                }
                            )
                        }
                        composable<RouteChats> {
                            val isSavingWallpaper by profileViewModel.isSaving.collectAsStateWithLifecycle()
                            ChatsScreen(
                                chatViewModel = chatViewModel,
                                feedViewModel = feedViewModel,
                                assistantViewModel = assistantViewModel,
                                spectrumViewModel = spectrumViewModel,
                                aiModelChoice = aiModelChoice,
                                onSelectModelChoice = { choice -> profileViewModel.setAiModelChoice(choice) },
                                privateAreaLabel = privateAreaLabel,
                                currentUser = publicUser,
                                privateUser = privateUser,
                                isSavingChatWallpaper = isSavingWallpaper,
                                onSelectChatWallpaperPreset = { presetKey ->
                                    profileViewModel.selectChatWallpaperPreset(presetKey)
                                },
                                onSelectChatGradientPreset = { presetKey ->
                                    profileViewModel.selectProfileGradientPreset(presetKey)
                                },
                                onUploadChatWallpaperPhoto = { uri ->
                                    profileViewModel.uploadChatWallpaperPhoto(context, uri)
                                },
                                blockedUids = privateUser?.blockedUids ?: emptyList(),
                                onBlockUser = { uid, name -> profileViewModel.blockUser(uid, name) },
                                onUnblockUser = { uid -> profileViewModel.unblockUser(uid) },
                                onBlockByIdentifier = { query, onResult ->
                                    profileViewModel.blockByIdentifier(query, onResult)
                                },
                                widthSizeClass = widthSizeClass,
                                activeGroupCallByChatId = activeGroupCallByChatId,
                                loadFullMediaFile = { mediaId ->
                                    feedViewModel.loadFullMediaFile(context, mediaId)
                                },
                                onOpenAssistant = { tab, prompt, draft, chat, msgs ->
                                    assistantRequest = AssistantLaunchRequest(
                                        tab = tab,
                                        prompt = prompt,
                                        draft = draft,
                                        chat = chat,
                                        messages = msgs
                                    )
                                },
                                onStartCall = { uid, name, avatar, isVideo ->
                                    launchCallWithPermissionCheck(uid, name, avatar, isVideo)
                                },
                                onStartGroupCall = { chat, isVideo ->
                                    launchGroupCallWithPermissionCheck(chat, isVideo)
                                },
                                onJoinGroupCall = { session ->
                                    joinGroupCallWithPermissionCheck(session)
                                },
                                scrollToTopTick = chatsScrollToTopTick
                            )
                        }
                        composable<RouteLlamadas> {
                            CallsScreen(
                                callViewModel = callViewModel,
                                currentUser = publicUser,
                                widthSizeClass = widthSizeClass,
                                activeChats = ((rawChatsState as? UiState.Success)?.data ?: emptyList()),
                                scrollToTopTick = callsScrollToTopTick,
                                onRequestCallWithPermissions = { uid, name, avatar, isVideo ->
                                    launchCallWithPermissionCheck(uid, name, avatar, isVideo)
                                },
                                onRequestGroupCallWithPermissions = { chat, isVideo ->
                                    launchGroupCallWithPermissionCheck(chat, isVideo)
                                },
                                onJoinGroupCallWithPermissions = { session ->
                                    joinGroupCallWithPermissionCheck(session)
                                },
                                onGoToChats = { navigateToRoute(RouteChats) }
                            )
                        }
                        composable<RoutePerfil> {
                            LaunchedEffect(publicUser.userId) {
                                appDistributionUpdater.checkForAvailableReleaseSilently()
                                appUpdateManager.refreshAvailableReleaseInBackground()
                            }
                            val starredMessages by chatViewModel.starredMessages.collectAsStateWithLifecycle()
                            ProfileScreen(
                                profileViewModel = profileViewModel,
                                feedViewModel = feedViewModel,
                                spectrumViewModel = spectrumViewModel,
                                savedContacts = savedContacts,
                                publicUser = publicUser,
                                privateUser = privateUser,
                                isAccountVerified = isAccountVerified,
                                fcmToken = privateUser?.fcmToken ?: cachedFcmToken,
                                widthSizeClass = widthSizeClass,
                                availableUpdate = availableUpdateRelease,
                                starredMessages = starredMessages,
                                onUnstarMessage = { msgId -> chatViewModel.unstarMessage(msgId) },
                                onOpenStarredChat = { targetChatId ->
                                    if (targetChatId.isNotBlank()) {
                                        chatViewModel.setChatFilter(ChatFilter.ALL)
                                        chatViewModel.openChat(
                                            chatId = targetChatId,
                                            sendReadReceipt = privateUser?.readReceipts != false
                                        )
                                        navigateToRoute(RouteChats)
                                    }
                                },
                                onInstallAvailableUpdate = { release ->
                                    if (FirebaseAppDistributionUpdater.isAppDistributionRelease(release)) {
                                        appDistributionUpdater.checkForUpdates()
                                    } else {
                                        scope.launch {
                                            runCatching {
                                                appUpdateManager.downloadAndInstall(context, release)
                                            }.onFailure {
                                                Toast.makeText(
                                                    context,
                                                    "No se pudo completar la descarga de la actualización.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                                onCheckForUpdates = {
                                    if (!manualUpdateCheckInProgress) {
                                        scope.launch {
                                            manualUpdateCheckInProgress = true
                                            val otaState = try {
                                                appUpdateManager.checkForUpdates(
                                                    silent = true,
                                                    showDialogIfAvailable = true
                                                )
                                            } finally {
                                                manualUpdateCheckInProgress = false
                                            }
                                            if (otaState !is AppUpdateUiState.Available) {
                                                appDistributionUpdater.checkForUpdates()
                                            }
                                        }
                                    }
                                },
                                isCheckingForUpdates = manualUpdateCheckInProgress ||
                                    updateUiState is AppUpdateUiState.Checking ||
                                    updateUiState is AppUpdateUiState.Downloading ||
                                    appDistributionState is AppDistributionCheckState.Checking ||
                                    appDistributionState is AppDistributionCheckState.Downloading,
                                updateCheckStatusLabel = when (val st = updateUiState) {
                                    is AppUpdateUiState.Downloading ->
                                        if (st.progressPercent > 0) "Descargando ${st.progressPercent}%..." else "Descargando actualización..."
                                    is AppUpdateUiState.Checking -> "Buscando actualizaciones..."
                                    else -> when (val dist = appDistributionState) {
                                        is AppDistributionCheckState.Downloading ->
                                            if (dist.progressPercent > 0) "Descargando ${dist.progressPercent}%..." else "Descargando actualización..."
                                        is AppDistributionCheckState.Checking -> "Buscando actualizaciones..."
                                        else -> if (manualUpdateCheckInProgress) "Buscando actualizaciones..." else null
                                    }
                                },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }

        // Global SINPE confirmation confetti overlay
        ConfettiOverlay(triggerCount = sinpeConfetti)

        // Floating in-app active notification banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            AnimatedVisibility(
                visible = inAppBanner != null,
                enter = slideInVertically(
                    initialOffsetY = { -it },
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium)
                ) + fadeIn(tween(180)),
                exit = slideOutVertically(
                    targetOffsetY = { -it },
                    animationSpec = tween(160)
                ) + fadeOut(tween(140))
            ) {
                val banner = inAppBanner
                if (banner != null) {
                    val accentColor = when (banner.channelType) {
                        "sinpe" -> vybColors.sageGreen
                        "call" -> vybColors.sageGreen
                        "buzz" -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.primary
                    }
                    val bannerIcon = when (banner.channelType) {
                        "sinpe" -> Icons.AutoMirrored.Filled.ReceiptLong
                        "request" -> Icons.Filled.MarkChatUnread
                        "call" -> Icons.Filled.Call
                        "buzz" -> Icons.Filled.Bolt
                        else -> Icons.Filled.NotificationsActive
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = vybColors.sheetSurface,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                        tonalElevation = 0.dp,
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                inAppBanner = null
                                when {
                                    banner.openRequestsTab -> {
                                        chatViewModel.openChat(null)
                                        chatViewModel.setChatFilter(ChatFilter.ALL)
                                        navigateToRoute(RouteChats)
                                    }
                                    !banner.targetChatId.isNullOrBlank() -> {
                                        chatViewModel.setChatFilter(ChatFilter.ALL)
                                        chatViewModel.openChat(
                                            chatId = banner.targetChatId,
                                            sendReadReceipt = privateUser?.readReceipts != false
                                        )
                                        navigateToRoute(RouteChats)
                                    }
                                }
                            }
                            .testTag("in_app_notification_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!banner.avatarUrl.isNullOrBlank() || banner.channelType in setOf("chat", "buzz", "sinpe", "request")) {
                                com.example.ui.components.VybAvatar(
                                    avatarUrl = banner.avatarUrl,
                                    displayName = banner.title,
                                    size = 40.dp,
                                    showGradientRing = banner.channelType == "buzz"
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(vybColors.accentBrush),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = bannerIcon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = banner.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = banner.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vybColors.secondaryText,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { inAppBanner = null },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Cerrar notificación",
                                    tint = vybColors.secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Assistant Modal
        assistantRequest?.let { req ->
            AssistantModal(
                assistantViewModel = assistantViewModel,
                modelChoice = aiModelChoice,
                onSelectModelChoice = { choice -> profileViewModel.setAiModelChoice(choice) },
                initialTab = req.tab,
                initialPrompt = req.prompt,
                initialDraft = req.draft,
                activeChat = req.chat,
                activeChatMessages = req.messages,
                privateAreaLabel = privateAreaLabel,
                onShareSummaryToChat = { summary ->
                    req.chat?.let { c ->
                        chatViewModel.shareAiSummary(c, publicUser, summary)
                    }
                },
                onInsertToneIntoChat = { rewrittenText ->
                    req.chat?.let { c ->
                        chatViewModel.sendMessageOrCommand(
                            chat = c,
                            sender = publicUser,
                            senderPhone = privateUser?.phone,
                            rawText = rewrittenText,
                            senderBank = "",
                            onMentionAssistant = {}
                        )
                    }
                },
                onSendSinpeFromReceipt = { totalAmount, splitCount, reason ->
                    req.chat?.let { c ->
                        chatViewModel.sendBillSplit(
                            chat = c,
                            sender = publicUser,
                            title = reason.ifBlank { "Cuenta compartida" },
                            subtotalColones = totalAmount,
                            includeServiceTenPercent = false,
                            splitCount = splitCount.coerceAtLeast(1)
                        )
                    }
                },
                onGoogleLinked = {
                    profileViewModel.refreshLinkedProviders()
                },
                onDismiss = {
                    assistantViewModel.clearTools()
                    assistantRequest = null
                }
            )
        }

        // Keep Activity PiP eligibility synchronized with active call state
        LaunchedEffect(activeCall.session?.id, activeCall.isIncoming, isInPipMode) {
            onPipEligibleCallChanged(activeCall.session != null && !activeCall.isIncoming)
        }

        // Global WebRTC Call Overlay:
        // - In Android Picture-in-Picture mode: dedicated full-bleed remote-only PiP view (never Dialog),
        //   or clean black closing surface while PiP automatically finishes after hangup.
        // - In normal mode: full CallModal or minimized in-app floating bar.
        if (isInPipMode) {
            if (activeCall.session != null) {
                CallPictureInPictureView(
                    activeCall = activeCall,
                    currentUserId = publicUser.userId,
                    callViewModel = callViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                )
            }
        } else if (activeCall.session != null) {
            if (!activeCall.isMinimized) {
                CallModal(
                    activeCall = activeCall,
                    currentUserId = publicUser.userId,
                    callViewModel = callViewModel,
                    isInPictureInPictureMode = false
                )
            } else {
                ActiveCallFloatingBar(
                    activeCall = activeCall,
                    currentUserId = publicUser.userId,
                    callViewModel = callViewModel,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
        }

        // Native OTA APK self-updater dialog
        AppUpdateDialog(
            state = updateUiState,
            onUpdateNow = { release ->
                scope.launch {
                    runCatching {
                        appUpdateManager.downloadAndInstall(context, release)
                    }.onFailure {
                        Toast.makeText(
                            context,
                            "No se pudo completar la descarga de la actualización.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            },
            onInstallReadyApk = { apkFile ->
                runCatching {
                    appUpdateManager.launchApkInstaller(context, apkFile)
                }.onFailure {
                    Toast.makeText(
                        context,
                        "No se pudo abrir el instalador de Android. Verifica los permisos e intenta de nuevo.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            },
            onDismiss = { appUpdateManager.dismissDialog() }
        )

        // Optional permanent-denial bottom sheet for call permissions
        callPermissionDenialFeature?.let { feature ->
            PermissionDenialBottomSheet(
                feature = feature,
                onDismiss = { callPermissionDenialFeature = null },
                onOpenSettings = {
                    PermissionHelper.openAppSettings(context)
                }
            )
        }

        // VYB Shield Global App Lock Overlay (top z-order above all screens, modals, and sheets)
        if (isAppLocked && appLockEnabled && hasConfiguredPin) {
            VybAppLockOverlay(
                title = "VYB Protegido",
                subtitle = "Ingresa tu PIN de 6 dígitos o usa biometría para continuar",
                biometricEnabled = biometricUnlockEnabled,
                lockoutUntilMs = pinLockoutUntilMs,
                failedAttempts = pinFailedAttempts,
                errorMessage = appLockError,
                onSubmitPin = { pin ->
                    scope.launch {
                        val valid = preferencesStore.verifyAppLockPin(pin)
                        if (valid) {
                            preferencesStore.resetPinFailures()
                            appLockError = null
                            isAppLocked = false
                        } else {
                            val (attempts, _) = preferencesStore.recordPinFailure()
                            appLockError = "PIN incorrecto (intento $attempts)."
                        }
                    }
                },
                onBiometricAuthenticated = {
                    scope.launch { preferencesStore.resetPinFailures() }
                    appLockError = null
                    isAppLocked = false
                },
                onCancel = null
            )
        }
    }
}
