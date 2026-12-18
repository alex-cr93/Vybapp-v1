package com.example

import com.example.core.AppUpdateManager
import com.example.core.CallLogMessageCodec
import com.example.core.CallLogOutcome
import com.example.data.model.PublicUser
import com.example.ui.components.CLEARED_QUICK_STATUS_SENTINEL
import com.example.ui.components.MAX_QUICK_STATUS_LENGTH
import com.example.ui.components.extractDisplayQuickStatus
import com.example.ui.components.normalizeQuickStatusForStorage
import com.example.ui.components.resolveVisibleUserStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VybUxImprovementsTest {

    @Test
    fun freeTextQuickStatus_clearSatisfiesFirestoreMinLengthAndHidesBadge() {
        val storedCleared = normalizeQuickStatusForStorage("   \n  ")
        assertEquals(CLEARED_QUICK_STATUS_SENTINEL, storedCleared)
        assertTrue(storedCleared.length in 1..MAX_QUICK_STATUS_LENGTH)
        assertEquals("", extractDisplayQuickStatus(storedCleared))

        val userWithClearedStatus = PublicUser(
            userId = "u1",
            displayName = "Ana",
            quickStatus = storedCleared,
            isOnline = true,
            presenceVisible = true
        )
        assertNull(resolveVisibleUserStatus(userWithClearedStatus, isSavedContact = true, isSelf = true))
    }

    @Test
    fun freeTextQuickStatus_preservesCustomTextAndClampsTo40Chars() {
        val longInput = "Trabajando en el proyecto final de VYB con café en mano toda la tarde"
        val stored = normalizeQuickStatusForStorage(longInput)
        assertEquals(MAX_QUICK_STATUS_LENGTH, stored.length)
        assertEquals(stored, extractDisplayQuickStatus(stored))

        val user = PublicUser(userId = "u2", displayName = "Luis", quickStatus = stored, isOnline = false)
        assertEquals(stored, resolveVisibleUserStatus(user))
    }

    @Test
    fun callLogCodec_roundTripAndDeterministicId() {
        val encoded = CallLogMessageCodec.encode(
            isVideo = true,
            outcome = CallLogOutcome.ENDED,
            durationSeconds = 134L,
            callerUid = "caller_123"
        )
        assertTrue(CallLogMessageCodec.isCallLogMessage(encoded))

        val parsed = CallLogMessageCodec.parse(encoded)
        assertNotNull(parsed)
        assertTrue(parsed!!.isVideo)
        assertEquals(CallLogOutcome.ENDED, parsed.outcome)
        assertEquals(134L, parsed.durationSeconds)
        assertEquals("caller_123", parsed.callerUid)

        assertEquals("02:14", CallLogMessageCodec.formatDuration(134L))
        assertEquals("1:05:09", CallLogMessageCodec.formatDuration(3909L))
        assertEquals("Videollamada · 02:14", CallLogMessageCodec.buildChatPreview(true, CallLogOutcome.ENDED, 134L))
        assertEquals("call_log_abc_123", CallLogMessageCodec.deterministicMessageId("abc_123"))
        assertNull(CallLogMessageCodec.parse("Hola, todo bien"))
    }

    @Test
    fun callLogCodec_adaptsCancelledAndMissedForCallerVsCallee() {
        val cancelledCall = CallLogMessageCodec.parse(
            CallLogMessageCodec.encode(
                isVideo = false,
                outcome = CallLogOutcome.CANCELLED,
                durationSeconds = 0L,
                callerUid = "caller_A"
            )
        )!!
        assertEquals("Llamada cancelada", CallLogMessageCodec.resolveDisplayTitle(cancelledCall, "caller_A"))
        assertFalse(CallLogMessageCodec.isMissedOrRejectedForViewer(cancelledCall, "caller_A"))

        assertEquals("Llamada perdida", CallLogMessageCodec.resolveDisplayTitle(cancelledCall, "callee_B"))
        assertTrue(CallLogMessageCodec.isMissedOrRejectedForViewer(cancelledCall, "callee_B"))

        val rejectedVideo = CallLogMessageCodec.parse(
            CallLogMessageCodec.encode(
                isVideo = true,
                outcome = CallLogOutcome.REJECTED,
                durationSeconds = 0L,
                callerUid = "caller_A"
            )
        )!!
        assertEquals("Videollamada rechazada", CallLogMessageCodec.resolveDisplayTitle(rejectedVideo, "caller_A"))
        assertTrue(CallLogMessageCodec.isMissedOrRejectedForViewer(rejectedVideo, "caller_A"))
    }

    @Test
    fun appUpdateManager_detectsNewerRemoteVersionAccurately() {
        assertTrue(AppUpdateManager.isNewerVersion(remoteVersionCode = 12L, currentVersionCode = 11L))
        assertFalse(AppUpdateManager.isNewerVersion(remoteVersionCode = 11L, currentVersionCode = 11L))
        assertFalse(AppUpdateManager.isNewerVersion(remoteVersionCode = 10L, currentVersionCode = 11L))
    }
}
