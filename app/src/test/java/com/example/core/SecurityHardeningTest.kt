package com.example.core

import com.google.firebase.auth.FirebaseAuthException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlinx.coroutines.runBlocking
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecurityHardeningTest {

    @Test
    fun requireHttpsUrl_acceptsValidHttpsAndRejectsCleartextAndDangerousSchemes() {
        assertEquals(
            "https://media.giphy.com/media/abc/giphy.gif",
            SecurityValidators.requireHttpsUrl("  https://media.giphy.com/media/abc/giphy.gif  ")
        )
        assertNull(SecurityValidators.requireHttpsUrl("http://media.giphy.com/media/abc/giphy.gif"))
        assertNull(SecurityValidators.requireHttpsUrl("javascript:alert(1)"))
        assertNull(SecurityValidators.requireHttpsUrl("file:///etc/passwd"))
        assertNull(SecurityValidators.requireHttpsUrl("data:text/html,<script>alert(1)</script>"))
        assertNull(SecurityValidators.requireHttpsUrl("https://user:pass@example.com/file.png"))
        assertNull(SecurityValidators.requireHttpsUrl("https://example.com/a\r\nb"))
    }

    @Test
    fun validateDocumentUpload_acceptsValidPdfAndMp4AndRejectsMaliciousFiles() {
        val validPdf = "%PDF-1.7\n1 0 obj\n<<>>\nendobj\n".toByteArray(Charsets.US_ASCII)
        val pdfResult = SecurityValidators.validateDocumentUpload(
            rawFileName = "comprobante_sinpe.pdf",
            rawMimeType = "application/pdf",
            bytes = validPdf
        )
        assertTrue(pdfResult is SecurityValidators.DocumentValidationResult.Valid)

        val validMp4 = byteArrayOf(0x00, 0x00, 0x00, 0x18, 'f'.code.toByte(), 't'.code.toByte(), 'y'.code.toByte(), 'p'.code.toByte(), 'm'.code.toByte(), 'p'.code.toByte(), '4'.code.toByte(), '2'.code.toByte())
        val mp4Result = SecurityValidators.validateDocumentUpload(
            rawFileName = "sticker.mp4",
            rawMimeType = "video/mp4",
            bytes = validMp4
        )
        assertTrue(mp4Result is SecurityValidators.DocumentValidationResult.Valid)

        // Dangerous extensions (SVG, HTML, APK, double extension)
        assertTrue(
            SecurityValidators.validateDocumentUpload(
                rawFileName = "payload.svg",
                rawMimeType = "image/svg+xml",
                bytes = "<svg xmlns='http://www.w3.org/2000/svg'><script>alert(1)</script></svg>".toByteArray()
            ) is SecurityValidators.DocumentValidationResult.Rejected
        )
        assertTrue(
            SecurityValidators.validateDocumentUpload(
                rawFileName = "factura.pdf.apk",
                rawMimeType = "application/octet-stream",
                bytes = validPdf
            ) is SecurityValidators.DocumentValidationResult.Rejected
        )

        // Disguised ELF executable with .pdf extension
        val fakeElfAsPdf = byteArrayOf(0x7F, 'E'.code.toByte(), 'L'.code.toByte(), 'F'.code.toByte(), 0x02, 0x01, 0x01, 0x00)
        assertTrue(
            SecurityValidators.validateDocumentUpload(
                rawFileName = "reporte.pdf",
                rawMimeType = "application/pdf",
                bytes = fakeElfAsPdf
            ) is SecurityValidators.DocumentValidationResult.Rejected
        )

        // Disguised HTML script with .txt extension
        val fakeHtmlAsTxt = "<!DOCTYPE html><html><body><script>steal()</script></body></html>".toByteArray()
        assertTrue(
            SecurityValidators.validateDocumentUpload(
                rawFileName = "notas.txt",
                rawMimeType = "text/plain",
                bytes = fakeHtmlAsTxt
            ) is SecurityValidators.DocumentValidationResult.Rejected
        )

        // Disguised APK ZIP with .zip extension
        val fakeApkZip = byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 0x03, 0x04) +
            "....AndroidManifest.xml....classes.dex".toByteArray(Charsets.ISO_8859_1)
        assertTrue(
            SecurityValidators.validateDocumentUpload(
                rawFileName = "respaldo.zip",
                rawMimeType = "application/zip",
                bytes = fakeApkZip
            ) is SecurityValidators.DocumentValidationResult.Rejected
        )
    }

    @Test
    fun pathSanitizationAndContainment_preventsPathTraversalWrites() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val sanitizedName = SecurityValidators.sanitizeFileName("../../etc/evil\\shell.sh")
        assertEquals("shell.sh", sanitizedName)

        // Even with malicious traversal mediaId and dangerous extension, writeTempMediaFile stays inside cacheDir with safe extension
        val written = MediaUtils.writeTempMediaFile(
            context = context,
            mediaId = "../../../../etc/passwd",
            mimeType = "image/svg+xml",
            bytes = "safe-bytes".toByteArray(),
            preferredName = "../../attack.svg"
        )
        assertTrue(written.canonicalPath.startsWith(context.cacheDir.canonicalPath + File.separator))
        assertTrue(written.name.endsWith(".bin"))

        val baseDir = File(context.cacheDir, "isolated_base").apply { mkdirs() }
        var threwSecurityException = false
        try {
            SecurityValidators.ensureContainedInDir(baseDir, File(baseDir, "../escaped.txt"))
        } catch (_: SecurityException) {
            threwSecurityException = true
        }
        assertTrue(threwSecurityException)
    }

    @Test
    fun authAttemptThrottle_enforcesProgressiveBackoffAndResetsOnSuccess() {
        var fakeClockMs = 1_000_000L
        val throttle = AuthAttemptThrottle(nowMsProvider = { fakeClockMs })

        // First 4 failures do not lock
        repeat(4) {
            assertEquals(0, throttle.recordFailure("alice@example.com"))
            assertEquals(0, throttle.remainingLockSeconds("alice@example.com"))
        }

        // 5th failure triggers 15s cooldown
        assertEquals(15, throttle.recordFailure("alice@example.com"))
        assertEquals(15, throttle.remainingLockSeconds("alice@example.com"))

        // Advance 10s -> 5s remaining
        fakeClockMs += 10_000L
        assertEquals(5, throttle.remainingLockSeconds("alice@example.com"))

        // Advance past cooldown -> unlocked, next failures escalate to 30s at 7th
        fakeClockMs += 6_000L
        assertEquals(0, throttle.remainingLockSeconds("alice@example.com"))
        assertEquals(15, throttle.recordFailure("alice@example.com")) // 6th
        assertEquals(30, throttle.recordFailure("alice@example.com")) // 7th

        // Successful auth clears lockout
        throttle.recordSuccess("alice@example.com")
        assertEquals(0, throttle.remainingLockSeconds("alice@example.com"))
    }

    @Test
    fun authErrorMapping_preventsAccountEnumerationBetweenMissingUserAndWrongPassword() {
        val missingUser = FirebaseAuthException("ERROR_USER_NOT_FOUND", "No user record found")
        val wrongPass = FirebaseAuthException("ERROR_WRONG_PASSWORD", "Password is invalid")
        val disabledUser = FirebaseAuthException("ERROR_USER_DISABLED", "Account disabled")

        val msgMissing = AuthCredentialHelper.mapFirebaseAuthError(missingUser, "fallback")
        val msgWrong = AuthCredentialHelper.mapFirebaseAuthError(wrongPass, "fallback")
        val msgDisabled = AuthCredentialHelper.mapFirebaseAuthError(disabledUser, "fallback")

        assertEquals(AuthCredentialHelper.GENERIC_INVALID_CREDENTIALS_MESSAGE, msgMissing)
        assertEquals(msgMissing, msgWrong)
        assertEquals(msgMissing, msgDisabled)

        // Unknown internal exceptions never leak raw exception message
        val internalErr = RuntimeException("Internal SQL/Firebase host secret detail")
        assertEquals("fallback", AuthCredentialHelper.mapFirebaseAuthError(internalErr, "fallback"))
        assertNotNull(AuthCredentialHelper.GENERIC_PASSWORD_RESET_INFO_MESSAGE)
    }
}
