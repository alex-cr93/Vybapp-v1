package com.example

import com.example.core.ApkArchiveInspection
import com.example.core.AppUpdateManager
import com.example.core.NotificationAvatarLoader
import com.example.core.SecurityValidators
import com.example.core.VybBackgroundNotificationWorker
import com.example.ui.components.isAllowedYouTubeMainFrameUrl
import com.example.ui.components.isAllowedYouTubeSubframeUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetAddress

class VybAuditSecurityAndReliabilityTest {

    private val validSha1 = "5E:8F:16:06:2E:A3:CD:2C:4A:0D:54:78:76:BA:A6:F3:8C:AB:F6:25"
    private val otherSha1 = "AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99:AA:BB:CC:DD"

    @Test
    fun `OTA APK verification fails closed when inspection is null or signature is missing`() {
        val nullInspectionErr = AppUpdateManager.evaluateDownloadedApkSecurity(
            installedPackageName = "com.aistudio.vyb.test",
            installedVersionCode = 10L,
            installedSha1 = validSha1,
            inspection = null
        )
        assertNotNull(nullInspectionErr)

        val blankInstalledShaErr = AppUpdateManager.evaluateDownloadedApkSecurity(
            installedPackageName = "com.aistudio.vyb.test",
            installedVersionCode = 10L,
            installedSha1 = "No disponible",
            inspection = ApkArchiveInspection(
                packageName = "com.aistudio.vyb.test",
                versionCode = 11L,
                signingSha1 = validSha1,
                signingSha256 = ""
            )
        )
        assertNotNull(blankInstalledShaErr)

        val mismatchErr = AppUpdateManager.evaluateDownloadedApkSecurity(
            installedPackageName = "com.aistudio.vyb.test",
            installedVersionCode = 10L,
            installedSha1 = validSha1,
            inspection = ApkArchiveInspection(
                packageName = "com.aistudio.vyb.test",
                versionCode = 11L,
                signingSha1 = otherSha1,
                signingSha256 = ""
            )
        )
        assertNotNull(mismatchErr)

        val okErr = AppUpdateManager.evaluateDownloadedApkSecurity(
            installedPackageName = "com.aistudio.vyb.test",
            installedVersionCode = 10L,
            installedSha1 = validSha1,
            inspection = ApkArchiveInspection(
                packageName = "com.aistudio.vyb.test",
                versionCode = 11L,
                signingSha1 = validSha1,
                signingSha256 = ""
            )
        )
        assertNull(okErr)
    }

    @Test
    fun `SSRF guard blocks private IPs, metadata, shorthand IPv4, IPv6 ULA, DNS rebinding, and unsafe redirects`() {
        val unsafeUrls = listOf(
            "http://example.com/update.apk",
            "https://localhost/update.apk",
            "https://sub.localhost/update.apk",
            "https://printer.local/update.apk",
            "https://metadata.google.internal/computeMetadata/v1/",
            "https://127.0.0.1/update.apk",
            "https://10.0.0.5/update.apk",
            "https://172.16.4.2/update.apk",
            "https://192.168.0.10/update.apk",
            "https://169.254.169.254/latest/meta-data/",
            "https://100.64.0.1/update.apk",
            "https://0.0.0.0/update.apk",
            "https://2130706433/update.apk",
            "https://0x7f000001/update.apk",
            "https://0177.0.0.1/update.apk",
            "https://[::1]/update.apk",
            "https://[fc00::1]/update.apk",
            "https://[fe80::1]/update.apk",
            "https://[::ffff:127.0.0.1]/update.apk",
            "https://intranet/update.apk"
        )
        unsafeUrls.forEach { url ->
            assertFalse("Expected URL to be blocked: $url", SecurityValidators.isPublicHttpsUrl(url))
        }

        // Dual-homed / DNS-rebinding host returning one public + one loopback IP must be rejected
        val mixedResolver: (String) -> Array<InetAddress> = {
            arrayOf(
                InetAddress.getByAddress(byteArrayOf(93, 184.toByte(), 216.toByte(), 34)),
                InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))
            )
        }
        assertFalse(
            SecurityValidators.isPublicHttpsUrl(
                rawUrl = "https://rebinding.example.com/update.apk",
                requireDnsResolution = true,
                addressResolver = mixedResolver
            )
        )

        // Unresolvable host fails closed when requireDnsResolution = true
        val failingResolver: (String) -> Array<InetAddress> = {
            throw java.net.UnknownHostException("offline")
        }
        assertFalse(
            SecurityValidators.isPublicHttpsUrl(
                rawUrl = "https://nonexistent.example.com/update.apk",
                requireDnsResolution = true,
                addressResolver = failingResolver
            )
        )

        // Public resolved address passes
        val publicResolver: (String) -> Array<InetAddress> = {
            arrayOf(InetAddress.getByAddress(byteArrayOf(93, 184.toByte(), 216.toByte(), 34)))
        }
        assertTrue(
            SecurityValidators.isPublicHttpsUrl(
                rawUrl = "https://releases.example.com/vyb.apk",
                requireDnsResolution = true,
                addressResolver = publicResolver
            )
        )

        // Redirect hop validation blocks redirects to internal/cleartext targets
        assertNull(
            AppUpdateManager.validateRedirectHop(
                currentUrl = "https://github.com/org/vyb/releases/latest/download/vyb.apk",
                locationHeader = "https://169.254.169.254/latest/meta-data/"
            )
        )
        assertNull(
            AppUpdateManager.validateRedirectHop(
                currentUrl = "https://github.com/org/vyb/releases/latest/download/vyb.apk",
                locationHeader = "http://cdn.example.com/vyb.apk"
            )
        )
        assertEquals(
            "https://objects.githubusercontent.com/vyb.apk",
            AppUpdateManager.validateRedirectHop(
                currentUrl = "https://github.com/org/vyb/releases/latest/download/vyb.apk",
                locationHeader = "https://objects.githubusercontent.com/vyb.apk"
            )
        )
    }

    @Test
    fun `NotificationAvatarLoader rejects local file and content URIs and private hosts`() {
        assertFalse(NotificationAvatarLoader.isAllowedAvatarSource("file:///data/user/0/com.example/files/datastore.pb"))
        assertFalse(NotificationAvatarLoader.isAllowedAvatarSource("content://com.example.fileprovider/vyb_docs_cache/secret.pdf"))
        assertFalse(NotificationAvatarLoader.isAllowedAvatarSource("http://example.com/avatar.png"))
        assertFalse(NotificationAvatarLoader.isAllowedAvatarSource("https://127.0.0.1/avatar.png"))
        assertFalse(NotificationAvatarLoader.isAllowedAvatarSource("https://169.254.169.254/latest/meta-data"))
        assertFalse(NotificationAvatarLoader.isAllowedAvatarSource("javascript:alert(1)"))

        assertTrue(NotificationAvatarLoader.isAllowedAvatarSource("data:image/png;base64,iVBORw0KGgo="))
        assertTrue(NotificationAvatarLoader.isAllowedAvatarSource("https://lh3.googleusercontent.com/a/avatar"))
    }

    @Test
    fun `YouTube WebView host allowlist blocks substring spoofing and non-HTTPS subframes`() {
        val origin = "https://com.aistudio.vyb"

        // Substring spoofing attacks that previously bypassed .contains("youtube.com/embed/")
        assertFalse(isAllowedYouTubeMainFrameUrl("https://evil.example/youtube.com/embed/dQw4w9WgXcQ", origin))
        assertFalse(isAllowedYouTubeMainFrameUrl("https://evil-youtube.com/embed/dQw4w9WgXcQ", origin))
        assertFalse(isAllowedYouTubeMainFrameUrl("https://youtube.com.evil.example/embed/dQw4w9WgXcQ", origin))
        assertFalse(isAllowedYouTubeMainFrameUrl("https://com.aistudio.vyb.evil.example/", origin))
        assertFalse(isAllowedYouTubeMainFrameUrl("http://www.youtube.com/embed/dQw4w9WgXcQ", origin))
        assertFalse(isAllowedYouTubeMainFrameUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ", origin))

        // Legitimate main-frame embed URLs and embed origin pass
        assertTrue(isAllowedYouTubeMainFrameUrl("$origin/", origin))
        assertTrue(isAllowedYouTubeMainFrameUrl("https://www.youtube.com/embed/dQw4w9WgXcQ?autoplay=1", origin))
        assertTrue(isAllowedYouTubeMainFrameUrl("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ", origin))

        // Subframe check now enforces HTTPS (rejects cleartext http://)
        assertFalse(isAllowedYouTubeSubframeUrl("http://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertFalse(isAllowedYouTubeSubframeUrl("http://rr2.googlevideo.com/videoplayback"))
        assertTrue(isAllowedYouTubeSubframeUrl("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertTrue(isAllowedYouTubeSubframeUrl("about:blank"))
    }

    @Test
    fun `Audio cache mediaId sanitization confines files inside cache directory`() {
        val tempCacheDir = createTempDir(prefix = "vyb_cache_test_")
        try {
            val maliciousId = "../../shared_prefs/secret"
            val safeId = SecurityValidators.sanitizeMediaId(maliciousId)
            assertFalse(safeId.contains("/"))
            assertFalse(safeId.contains(".."))

            val confined = SecurityValidators.ensureContainedInDir(
                tempCacheDir,
                File(tempCacheDir, "vyb_media_${safeId}.m4a")
            )
            assertTrue(confined.canonicalPath.startsWith(tempCacheDir.canonicalPath + File.separator))

            var threw = false
            try {
                SecurityValidators.ensureContainedInDir(
                    tempCacheDir,
                    File(tempCacheDir, "../escaped.m4a")
                )
            } catch (_: SecurityException) {
                threw = true
            }
            assertTrue("Expected SecurityException on path traversal escape", threw)
        } finally {
            tempCacheDir.deleteRecursively()
        }
    }

    @Test
    fun `Background notification worker filters blocked users and respects sinpeAlertsEnabled`() {
        val blocked = setOf("blocked_uid")

        assertFalse(
            VybBackgroundNotificationWorker.shouldNotifyBackgroundChat(
                senderId = "blocked_uid",
                currentUid = "me_uid",
                blockedUids = blocked,
                isBillSplit = false,
                soundEnabled = true,
                sinpeAlertsEnabled = true
            )
        )
        assertFalse(
            VybBackgroundNotificationWorker.shouldNotifyBackgroundChat(
                senderId = "friend_uid",
                currentUid = "me_uid",
                blockedUids = blocked,
                isBillSplit = true,
                soundEnabled = true,
                sinpeAlertsEnabled = false
            )
        )
        assertTrue(
            VybBackgroundNotificationWorker.shouldNotifyBackgroundChat(
                senderId = "friend_uid",
                currentUid = "me_uid",
                blockedUids = blocked,
                isBillSplit = true,
                soundEnabled = true,
                sinpeAlertsEnabled = true
            )
        )
        assertFalse(VybBackgroundNotificationWorker.shouldNotifyBackgroundCall("blocked_uid", blocked))
        assertFalse(VybBackgroundNotificationWorker.shouldNotifyBackgroundCall("", blocked))
        assertTrue(VybBackgroundNotificationWorker.shouldNotifyBackgroundCall("friend_uid", blocked))
    }
}
