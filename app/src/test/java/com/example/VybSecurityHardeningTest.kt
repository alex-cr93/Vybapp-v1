package com.example

import com.example.core.AppLockTimeoutOption
import com.example.core.OfflineMessageOutboxStore
import com.example.core.QueuedTextMessage
import com.example.core.VybCryptoVault
import com.example.core.VybSecurityManager
import com.example.data.model.PrivateUser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class VybSecurityHardeningTest : BaseRobolectricTest() {

    @Test
    fun pbkdf2PinHashingUsesUniqueSaltsAndConstantTimeVerification() {
        val salt1 = VybCryptoVault.generateSaltBase64()
        val salt2 = VybCryptoVault.generateSaltBase64()
        assertNotEquals(salt1, salt2)

        val hash1 = VybCryptoVault.hashPinPbkdf2("482915", salt1)
        val hash2 = VybCryptoVault.hashPinPbkdf2("482915", salt2)
        assertNotEquals(hash1, hash2)

        assertTrue(VybCryptoVault.verifyPinConstantTime("482915", salt1, hash1))
        assertFalse(VybCryptoVault.verifyPinConstantTime("482916", salt1, hash1))
        assertFalse(VybCryptoVault.verifyPinConstantTime("", salt1, hash1))
        assertFalse(VybCryptoVault.verifyPinConstantTime("482915", null, hash1))
        assertFalse(VybCryptoVault.verifyPinConstantTime("482915", salt1, null))
        assertFalse(VybCryptoVault.verifyPinConstantTime("abc123", salt1, hash1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun pbkdf2RejectsTooShortPin() {
        val salt = VybCryptoVault.generateSaltBase64()
        VybCryptoVault.hashPinPbkdf2("12", salt)
    }

    @Test
    fun pbkdf2FallbackMatchesStandardSecretKeyFactory() {
        val saltB64 = VybCryptoVault.generateSaltBase64()
        val saltBytes = android.util.Base64.decode(saltB64, android.util.Base64.NO_WRAP)
        val expectedB64 = VybCryptoVault.hashPinPbkdf2("654321", saltB64)
        val fallbackBytes = VybCryptoVault.derivePbkdf2HmacSha256(
            passwordBytes = "654321".toByteArray(Charsets.UTF_8),
            salt = saltBytes,
            iterations = 120_000,
            keyLengthBytes = 32
        )
        val fallbackB64 = android.util.Base64.encodeToString(fallbackBytes, android.util.Base64.NO_WRAP)
        assertEquals(expectedB64, fallbackB64)
    }

    @Test
    fun localEncryptionRoundTripAndLegacyPlaintextPassthrough() {
        val secret = """[{"localId":"m1","text":"Hola secreto VYB"}]"""
        val stored = VybCryptoVault.encryptLocalString(secret)
        val restored = VybCryptoVault.decryptLocalString(stored)
        assertEquals(secret, restored)

        // Legacy unencrypted file contents pass through cleanly
        val legacy = """[{"localId":"old","text":"Mensaje previo"}]"""
        assertFalse(VybCryptoVault.isEncryptedPayload(legacy))
        assertEquals(legacy, VybCryptoVault.decryptLocalString(legacy))
    }

    @Test
    fun chatSafetyCodeIsDeterministicAcrossParticipantOrderAndFormattedAsSixtyDigits() {
        val codeA = VybCryptoVault.computeChatSafetyCode("chat_123", listOf("uid_b", "uid_a"))
        val codeB = VybCryptoVault.computeChatSafetyCode("chat_123", listOf(" uid_a ", "uid_b", "uid_a"))
        val codeOtherChat = VybCryptoVault.computeChatSafetyCode("chat_999", listOf("uid_a", "uid_b"))

        assertEquals(12, codeA.size)
        assertTrue(codeA.all { block -> block.length == 5 && block.all { it.isDigit() } })
        assertEquals(codeA, codeB)
        assertNotEquals(codeA, codeOtherChat)
    }

    @Test
    fun securityManagerLockoutAndAutoLockResumeLogic() {
        assertEquals(0L, VybSecurityManager.computeLockoutDurationMs(0))
        assertEquals(0L, VybSecurityManager.computeLockoutDurationMs(4))
        assertEquals(30_000L, VybSecurityManager.computeLockoutDurationMs(5))
        assertEquals(60_000L, VybSecurityManager.computeLockoutDurationMs(7))
        assertEquals(300_000L, VybSecurityManager.computeLockoutDurationMs(9))

        assertEquals(AppLockTimeoutOption.FIVE_MINUTES, AppLockTimeoutOption.fromSeconds(300L))
        assertEquals(AppLockTimeoutOption.IMMEDIATE, AppLockTimeoutOption.fromSeconds(999L))

        val now = 2_000_000L
        assertFalse(
            VybSecurityManager.shouldLockOnResume(
                appLockEnabled = false,
                hasConfiguredPin = true,
                lastBackgroundAtMs = now - 600_000L,
                timeoutSec = 0L,
                nowMs = now
            )
        )
        assertFalse(
            VybSecurityManager.shouldLockOnResume(
                appLockEnabled = true,
                hasConfiguredPin = true,
                lastBackgroundAtMs = now - 20_000L,
                timeoutSec = 60L,
                nowMs = now
            )
        )
        assertTrue(
            VybSecurityManager.shouldLockOnResume(
                appLockEnabled = true,
                hasConfiguredPin = true,
                lastBackgroundAtMs = now - 65_000L,
                timeoutSec = 60L,
                nowMs = now
            )
        )
        assertTrue(
            VybSecurityManager.shouldLockOnResume(
                appLockEnabled = true,
                hasConfiguredPin = true,
                lastBackgroundAtMs = now - 1_000L,
                timeoutSec = 0L,
                nowMs = now
            )
        )
    }

    @Test
    fun securityHealthReportScoresCorrectly() {
        val full = VybSecurityManager.evaluateSecurityHealth(
            appLockEnabled = true,
            screenshotProtectionEnabled = true,
            hideNotificationPreviews = true,
            isAccountVerified = true,
            isAppCheckActive = true
        )
        assertEquals(100, full.scorePercent)
        assertEquals("Protección Máxima", full.levelLabel)
        assertTrue(full.checks.all { it.passed })

        val minimal = VybSecurityManager.evaluateSecurityHealth(
            appLockEnabled = false,
            screenshotProtectionEnabled = false,
            hideNotificationPreviews = false,
            isAccountVerified = false,
            isAppCheckActive = true
        )
        assertEquals(20, minimal.scorePercent)
        assertEquals("Refuerza tu seguridad", minimal.levelLabel)
    }

    @Test
    fun offlineMessageOutboxStoreRoundTripAndClearAll() {
        val tmpFile = File.createTempFile("vyb_outbox_sec_test", ".json")
        try {
            val store = OfflineMessageOutboxStore(tmpFile)
            val msg = QueuedTextMessage(
                localId = "loc_1",
                chatId = "chat_1",
                senderId = "u1",
                senderName = "Alex",
                text = "Mensaje cifrado en cola",
                createdAtMillis = 123456L
            )
            store.enqueue(msg)
            val loaded = store.loadAll()
            assertEquals(1, loaded.size)
            assertEquals("Mensaje cifrado en cola", loaded.first().text)

            store.clearAll()
            assertFalse(tmpFile.exists())
            assertTrue(store.loadAll().isEmpty())
        } finally {
            tmpFile.delete()
        }
    }

    @Test
    fun privateUserSecurityFieldsHaveSafeDefaults() {
        val priv = PrivateUser(userId = "u1")
        assertTrue(priv.lockedChatIds.isEmpty())
        assertFalse(priv.hideNotificationPreviews)
    }
}
