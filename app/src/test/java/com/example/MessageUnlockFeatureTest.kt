package com.example

import android.os.SystemClock
import android.view.MotionEvent
import androidx.test.core.app.ApplicationProvider
import com.example.core.MessageUnlockEvaluator
import com.example.data.model.Chat
import com.example.data.model.ChatMessage
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.ui.components.InvisibleInkOverlayView
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MessageUnlockFeatureTest {

    @Test
    fun timeLockEvaluatesFutureAndPastAccurately() {
        val now = 1_750_000_000_000L
        val futureCfg = MessageUnlockConfig(
            type = MessageUnlockType.TIME,
            unlockTimestamp = now + 30 * 60_000L,
            isUnlocked = false
        )
        val blocked = MessageUnlockEvaluator.evaluate(futureCfg, nowMs = now)
        assertFalse(blocked.timeReady)
        assertFalse(blocked.canUnlockNow)
        assertTrue(MessageUnlockEvaluator.formatBlockedFeedback(futureCfg, blocked).contains("30 min"))

        val ready = MessageUnlockEvaluator.evaluate(futureCfg, nowMs = now + 31 * 60_000L)
        assertTrue(ready.timeReady)
        assertTrue(ready.canUnlockNow)
    }

    @Test
    fun locationLockRequiresProximityWithinRadius() {
        val cartagoCfg = MessageUnlockConfig(
            type = MessageUnlockType.LOCATION,
            targetLat = 9.8644,
            targetLng = -83.9194,
            radiusMeters = 100,
            targetLabel = "Cartago",
            isUnlocked = false
        )

        val noGps = MessageUnlockEvaluator.evaluate(cartagoCfg, currentLat = null, currentLng = null)
        assertTrue(noGps.needsGps)
        assertFalse(noGps.canUnlockNow)

        // ~20 km away (San José)
        val far = MessageUnlockEvaluator.evaluate(cartagoCfg, currentLat = 9.9281, currentLng = -84.0907)
        assertFalse(far.locationReady)
        assertFalse(far.canUnlockNow)
        assertTrue(MessageUnlockEvaluator.formatBlockedFeedback(cartagoCfg, far).contains("Cartago"))

        // Inside 100 m radius of Cartago
        val near = MessageUnlockEvaluator.evaluate(cartagoCfg, currentLat = 9.8647, currentLng = -83.9194)
        assertTrue(near.locationReady)
        assertTrue(near.canUnlockNow)
    }

    @Test
    fun timeAndLocationLockRequiresBothConditions() {
        val now = 1_750_000_000_000L
        val bothCfg = MessageUnlockConfig(
            type = MessageUnlockType.TIME_AND_LOCATION,
            unlockTimestamp = now + 10 * 60_000L,
            targetLat = 9.8644,
            targetLng = -83.9194,
            radiusMeters = 150,
            targetLabel = "Cartago",
            isUnlocked = false
        )

        // At Cartago, but too early
        val onlyLoc = MessageUnlockEvaluator.evaluate(bothCfg, nowMs = now, currentLat = 9.8644, currentLng = -83.9194)
        assertTrue(onlyLoc.locationReady)
        assertFalse(onlyLoc.timeReady)
        assertFalse(onlyLoc.canUnlockNow)

        // Time reached, but far away
        val onlyTime = MessageUnlockEvaluator.evaluate(bothCfg, nowMs = now + 15 * 60_000L, currentLat = 9.9281, currentLng = -84.0907)
        assertTrue(onlyTime.timeReady)
        assertFalse(onlyTime.locationReady)
        assertFalse(onlyTime.canUnlockNow)

        // Both met
        val bothMet = MessageUnlockEvaluator.evaluate(bothCfg, nowMs = now + 15 * 60_000L, currentLat = 9.8644, currentLng = -83.9194)
        assertTrue(bothMet.canUnlockNow)
    }

    @Test
    fun unreadTransformGuardRespectsReadByInitializedWithSender() {
        val created = Timestamp(Date(1_750_000_000_000L))
        val unreadMsg = ChatMessage(
            id = "m1",
            senderId = "alice",
            messageType = "text",
            text = "Hola secreto",
            readBy = listOf("alice"),
            createdAt = created
        )
        val chat = Chat(id = "c1", participantUids = listOf("alice", "bob"))

        assertTrue(MessageUnlockEvaluator.canTransformMessage(unreadMsg, "alice", chat))
        assertFalse(MessageUnlockEvaluator.canTransformMessage(unreadMsg, "bob", chat))

        val readMsg = unreadMsg.copy(readBy = listOf("alice", "bob"))
        assertFalse(MessageUnlockEvaluator.canTransformMessage(readMsg, "alice", chat))

        val alreadyUnlocked = unreadMsg.copy(
            unlockConfig = MessageUnlockConfig(
                type = MessageUnlockType.TIME,
                unlockTimestamp = 1_750_000_000_000L,
                isUnlocked = true
            )
        )
        assertFalse(MessageUnlockEvaluator.canTransformMessage(alreadyUnlocked, "alice", chat))
    }

    @Test
    fun previewsAndReplySnippetsMaskSecretText() {
        val inkCfg = MessageUnlockConfig(type = MessageUnlockType.INVISIBLE_INK, isUnlocked = false)
        val lockCfg = MessageUnlockConfig(
            type = MessageUnlockType.LOCATION,
            targetLat = 9.8644,
            targetLng = -83.9194,
            radiusMeters = 100,
            targetLabel = "Cartago",
            isUnlocked = false
        )
        assertEquals("🌫️ Tinta invisible", MessageUnlockEvaluator.maskedChatPreview(inkCfg))
        assertEquals("🔑 Mensaje con llave", MessageUnlockEvaluator.maskedChatPreview(lockCfg))
        assertNull(MessageUnlockEvaluator.maskedChatPreview(null))

        val lockedMsg = ChatMessage(text = "Clave bancaria 1234", unlockConfig = lockCfg)
        assertEquals("🔑 Mensaje con llave", MessageUnlockEvaluator.maskedReplySnippet(lockedMsg, lockedMsg.text))

        val openedMsg = lockedMsg.copy(unlockConfig = lockCfg.copy(isUnlocked = true))
        assertEquals("Clave bancaria 1234", MessageUnlockEvaluator.maskedReplySnippet(openedMsg, openedMsg.text))
    }

    @Test
    fun invisibleInkOverlayViewHandlesTouchRevealAndRestoreLifecycle() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val view = InvisibleInkOverlayView(ctx)
        view.configure(
            messageId = "ink_test_1",
            isMine = false,
            darkTheme = true,
            previewRevealed = false,
            allowInitialShimmer = false
        )
        view.layout(0, 0, 320, 120)

        val t = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 120f, 60f, 0)
        assertTrue(view.onTouchEvent(down))
        assertTrue(view.isCurrentlyTouchingForTest())
        assertEquals(1f, view.getCurrentRevealStrengthForTest(), 0.01f)
        down.recycle()

        val move = MotionEvent.obtain(t, t + 16L, MotionEvent.ACTION_MOVE, 160f, 62f, 0)
        assertTrue(view.onTouchEvent(move))
        assertTrue(view.isCurrentlyTouchingForTest())
        move.recycle()

        val up = MotionEvent.obtain(t, t + 32L, MotionEvent.ACTION_UP, 160f, 62f, 0)
        assertTrue(view.onTouchEvent(up))
        assertFalse(view.isCurrentlyTouchingForTest())
        up.recycle()
    }
}
