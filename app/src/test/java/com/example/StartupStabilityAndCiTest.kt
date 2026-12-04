package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.BitmapMemoryCache
import com.example.core.BuildDiagnosticsHelper
import com.example.core.ConnectivityObserver
import com.example.core.FirebaseInitStatus
import com.example.core.NotificationHelper
import com.example.core.StartupCrashGuard
import com.example.core.VybPermissionsHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class StartupStabilityAndCiTest : BaseRobolectricTest() {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        StartupCrashGuard.clearLastCrashReport(context)
    }

    @After
    fun tearDown() {
        StartupCrashGuard.clearLastCrashReport(context)
    }

    @Test
    fun startupCrashGuard_sanitizesSensitiveTokensAndRoundTripsReport() {
        val rawMessage =
            "Auth error for usuario@vyb.cr with Bearer abcdef123456.xyz key AIzaSyD1234567890123456789012345 " +
                "jwt eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMjMifQ.signature123"
        val sanitized = StartupCrashGuard.sanitizeMessage(rawMessage)
        assertFalse(sanitized.contains("usuario@vyb.cr"))
        assertFalse(sanitized.contains("Bearer abcdef123456.xyz"))
        assertFalse(sanitized.contains("AIzaSyD1234567890123456789012345"))
        assertFalse(sanitized.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(sanitized.contains("[correo-oculto]"))
        assertTrue(sanitized.contains("[credencial-oculta]"))

        StartupCrashGuard.recordCrash(
            context = context,
            threadName = "main",
            throwable = IllegalStateException(rawMessage)
        )

        val report = StartupCrashGuard.getLastCrashReport(context)
        assertNotNull(report)
        assertEquals("java.lang.IllegalStateException", report!!.exceptionType)
        assertFalse(report.message.contains("usuario@vyb.cr"))
        assertFalse(report.stackExcerpt.contains("Bearer abcdef123456.xyz"))
        assertTrue(report.formatForCopy().contains("VYB Diagnóstico de Arranque"))

        StartupCrashGuard.clearLastCrashReport(context)
        assertNull(StartupCrashGuard.getLastCrashReport(context))
    }

    @Test
    fun startupCrashGuard_ensureFirebaseInitializedReturnsReady() {
        val status = StartupCrashGuard.ensureFirebaseInitialized(context)
        assertTrue(status is FirebaseInitStatus.Ready)
    }

    @Test
    fun notificationHelper_createsAllFiveChannelsSafelyOnAndroid12Plus() {
        NotificationHelper.ensureChannels(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelIds = manager.notificationChannels.map { it.id }.toSet()

        assertTrue(NotificationHelper.CHANNEL_CHAT in channelIds)
        assertTrue(NotificationHelper.CHANNEL_BUZZ in channelIds)
        assertTrue(NotificationHelper.CHANNEL_CALL in channelIds)
        assertTrue(NotificationHelper.CHANNEL_SINPE in channelIds)
        assertTrue(NotificationHelper.CHANNEL_REQUEST in channelIds)

        // Must never throw even on Robolectric / OEM mocks
        NotificationHelper.isIgnoringBatteryOptimizations(context)
    }

    @Test
    fun connectivityObserverAndPermissionsHelper_workSafelyWithoutActivity() {
        runBlocking {
            val online = ConnectivityObserver(context).observeIsOnline().first()
            assertNotNull(online)

            val snapshot = VybPermissionsHelper.snapshot(context, null, emptySet())
            assertNotNull(snapshot)
            assertTrue(snapshot.permanentlyDeniedPermissions.isEmpty())
            VybPermissionsHelper.canResolveBatteryOptimizationSettings(context)
        }
    }

    @Test
    fun githubActionsWorkflow_decodesCommittedKeystoreValidatesFirebaseAndUploadsDynamicApk() {
        val projectRoot = resolveProjectRoot()
        val workflowFile = File(projectRoot, ".github/workflows/android.yml")
        assertTrue("Expected workflow at ${workflowFile.absolutePath}", workflowFile.exists())
        val yaml = workflowFile.readText()

        val decodeIndex = yaml.indexOf("debug.keystore.base64")
        assertTrue("Workflow must decode debug.keystore.base64", decodeIndex >= 0)
        assertFalse(
            "Workflow must NEVER generate a random keystore with keytool -genkeypair",
            yaml.contains("keytool -genkeypair")
        )
        assertTrue(
            "Workflow must pin the fixed debug SHA-1 fingerprint",
            yaml.contains("7F:B0:D9:83:7B:9B:23:1B:EF:DA:31:F0:59:7B:0F:13:99:24:49:A6")
        )
        assertTrue(
            "Workflow must verify the actual embedded APK signature before upload",
            yaml.contains("keytool -printcert -jarfile")
        )

        assertTrue(
            "Workflow must validate app/google-services.json package name",
            yaml.contains("app/google-services.json") && yaml.contains("com.aistudio.vyb.krxmvp")
        )
        assertTrue(
            "Workflow must run unit tests before assembling APK",
            yaml.contains(":app:testDebugUnitTest")
        )
        assertTrue(
            "Workflow must upload dynamic APK_PATH",
            yaml.contains("\${{ env.APK_PATH }}") && yaml.contains("if-no-files-found: error")
        )

        val messagingSource = File(projectRoot, "app/src/main/java/com/example/core/VybMessagingService.kt")
        assertTrue(messagingSource.exists())
        assertFalse(
            "VybMessagingService must not schedule expedited WorkRequest without foreground service type",
            messagingSource.readText().contains(".setExpedited(")
        )

        assertTrue(
            "Workflow must support one-time GOOGLE_SERVICES_JSON_BASE64 secret",
            yaml.contains("GOOGLE_SERVICES_JSON_BASE64")
        )
        assertTrue(
            "Workflow must support one-time DEBUG_KEYSTORE_BASE64 and KEYSTORE_BASE64 secrets",
            yaml.contains("DEBUG_KEYSTORE_BASE64") && yaml.contains("KEYSTORE_BASE64")
        )
        assertTrue(
            "Workflow must verify SHA-1 parity against google-services.json",
            yaml.contains("SHA-1 PARITY") && yaml.contains("GITHUB_STEP_SUMMARY")
        )
    }

    @Test
    fun notificationHelper_respectsMutedChatsSoundPreferenceAndVisibleChat() {
        val muted = setOf("chat_muted")

        assertFalse(
            NotificationHelper.shouldNotifyChatMessage(
                chatId = "chat_muted",
                mutedChatIds = muted,
                soundEnabled = true,
                isAppForeground = false,
                activeVisibleChatId = null
            )
        )
        assertFalse(
            NotificationHelper.shouldNotifyChatMessage(
                chatId = "chat_open",
                mutedChatIds = muted,
                soundEnabled = false,
                isAppForeground = false,
                activeVisibleChatId = null
            )
        )
        assertFalse(
            NotificationHelper.shouldNotifyChatMessage(
                chatId = "chat_open",
                mutedChatIds = muted,
                soundEnabled = true,
                isAppForeground = true,
                activeVisibleChatId = "chat_open"
            )
        )
        // User left the Chats tab (activeVisibleChatId == null): must still notify!
        assertTrue(
            NotificationHelper.shouldNotifyChatMessage(
                chatId = "chat_open",
                mutedChatIds = muted,
                soundEnabled = true,
                isAppForeground = true,
                activeVisibleChatId = null
            )
        )
        // User is in background: must notify for unmuted chat
        assertTrue(
            NotificationHelper.shouldNotifyChatMessage(
                chatId = "chat_open",
                mutedChatIds = muted,
                soundEnabled = true,
                isAppForeground = false,
                activeVisibleChatId = "chat_open"
            )
        )
    }

    @Test
    fun notificationHelper_detectsIncomingDirectAndGroupCallsSafely() {
        val directRinging = com.example.data.model.CallSession(
            id = "call_1",
            callerId = "uid_caller",
            calleeId = "uid_me",
            participantUids = listOf("uid_caller", "uid_me"),
            status = "ringing"
        )
        assertTrue(NotificationHelper.isIncomingCallForUser(directRinging, "uid_me"))
        assertFalse(NotificationHelper.isIncomingCallForUser(directRinging, "uid_caller"))

        val groupActive = com.example.data.model.CallSession(
            id = "call_group",
            groupCall = true,
            callerId = "uid_caller",
            calleeId = "uid_other",
            participantUids = listOf("uid_caller", "uid_other", "uid_me"),
            activeParticipantUids = listOf("uid_caller", "uid_other"),
            declinedUids = emptyList(),
            status = "active"
        )
        assertTrue(NotificationHelper.isIncomingCallForUser(groupActive, "uid_me"))
        assertFalse(NotificationHelper.isIncomingCallForUser(groupActive, "uid_other"))
        assertFalse(
            NotificationHelper.isIncomingCallForUser(
                groupActive.copy(declinedUids = listOf("uid_me")),
                "uid_me"
            )
        )
        assertFalse(
            NotificationHelper.isIncomingCallForUser(
                groupActive.copy(status = "ended"),
                "uid_me"
            )
        )
    }

    @Test
    fun formatPeerPresenceLabel_handlesYearBoundaryAccurately() {
        val crTz = com.example.ui.components.COSTA_RICA_TIME_ZONE
        val dec31 = java.util.Calendar.getInstance(crTz).apply {
            set(2026, java.util.Calendar.DECEMBER, 31, 23, 30, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.time
        val jan1Millis = java.util.Calendar.getInstance(crTz).apply {
            set(2027, java.util.Calendar.JANUARY, 1, 0, 15, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.timeInMillis

        val peer = com.example.data.model.PublicUser(
            userId = "u_peer",
            displayName = "Camila",
            isOnline = false,
            lastSeenAt = com.google.firebase.Timestamp(dec31),
            lastSeenVisibility = "everyone"
        )
        val label = com.example.ui.screens.formatPeerPresenceLabel(
            peer = peer,
            isSavedContact = true,
            nowMillis = jan1Millis
        )
        assertEquals("Última vez ayer a las 23:30", label)
    }

    @Test
    fun buildDiagnosticsHelper_formatsAndNormalizesSha1AndReportsHealthSafely() {
        val sampleDigest = byteArrayOf(
            0x7f.toByte(), 0xb0.toByte(), 0xd9.toByte(), 0x83.toByte(), 0x0a.toByte()
        )
        val formatted = BuildDiagnosticsHelper.formatSha1ColonHex(sampleDigest)
        assertEquals("7F:B0:D9:83:0A", formatted)
        assertEquals("7fb0d9830a", BuildDiagnosticsHelper.normalizeSha1Hex(formatted))

        val sha1OfHello = BuildDiagnosticsHelper.computeSha1ColonHex("hello".toByteArray())
        assertEquals("AA:F4:C6:1D:DC:C5:E8:A2:DA:BE:DE:0F:3B:48:2C:D9:AE:A9:43:4D", sha1OfHello)

        val snapshot = BuildDiagnosticsHelper.getHealthSummary(context)
        assertEquals(context.packageName, snapshot.packageName)
        assertTrue(snapshot.versionName.isNotBlank())
        assertTrue(snapshot.signingSha1.isNotBlank())
    }

    @Test
    fun bitmapMemoryCache_handlesInvalidInputsSafely() {
        runBlocking {
            assertNull(BitmapMemoryCache.decodeDataUriCached(""))
            assertNull(BitmapMemoryCache.decodeDataUriCached("not-valid-base64!!!"))
            assertNull(BitmapMemoryCache.decodeFileCached(File("/nonexistent/vyb/test_image.png")))
        }
    }

    private fun resolveProjectRoot(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return when {
            File(cwd, ".github/workflows/android.yml").exists() -> cwd
            cwd.parentFile != null && File(cwd.parentFile, ".github/workflows/android.yml").exists() -> cwd.parentFile!!
            else -> cwd
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [31, 34], application = VybApplication::class)
class RealVybApplicationStartupTest {

    @Test
    fun realVybApplication_initializesCleanlyOnAndroid12And14() {
        val app = ApplicationProvider.getApplicationContext<VybApplication>()
        assertNotNull(app)

        val manager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelIds = manager.notificationChannels.map { it.id }.toSet()
        assertTrue(NotificationHelper.CHANNEL_CHAT in channelIds)
        assertTrue(NotificationHelper.CHANNEL_BUZZ in channelIds)
        assertTrue(NotificationHelper.CHANNEL_CALL in channelIds)
        assertTrue(NotificationHelper.CHANNEL_SINPE in channelIds)
        assertTrue(NotificationHelper.CHANNEL_REQUEST in channelIds)
    }
}

class MainActivityColdStartAndRecoveryTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StartupCrashGuard.clearLastCrashReport(context)
    }

    @Test
    fun mainActivity_coldStartsThroughSplashToAuthScreenWithoutCrashing() {
        composeRule.mainClock.advanceTimeBy(1800L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("login_identifier_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = CrashPreseededTestApplication::class)
class MainActivityPreviousCrashDialogTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @After
    fun tearDown() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        StartupCrashGuard.clearLastCrashReport(context)
    }

    @Test
    fun mainActivity_showsAndClearsPreviousCrashReportDialog() {
        composeRule.mainClock.advanceTimeBy(1800L)
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("crash_dialog_copy_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crash_dialog_dismiss_button").assertIsDisplayed()
        composeRule.onNodeWithTag("crash_dialog_dismiss_button").performClick()
        composeRule.waitForIdle()

        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(StartupCrashGuard.getLastCrashReport(context))
    }
}

class CrashPreseededTestApplication : android.app.Application() {
    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isEmpty()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId("1:1234567890:android:abcdef123456")
                .setApiKey("AIzaSyDummyKeyForRobolectricTests")
                .setProjectId("vyb-test-project")
                .build()
            FirebaseApp.initializeApp(this, options)
        }
        StartupCrashGuard.recordCrash(
            context = this,
            threadName = "main",
            throwable = RuntimeException("Simulated prior crash for recovery dialog verification")
        )
    }
}
