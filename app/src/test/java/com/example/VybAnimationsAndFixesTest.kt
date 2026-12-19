package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.MotionEvent
import android.view.View
import com.example.core.FirebaseAppDistributionUpdater
import com.example.ui.components.InvisibleInkOverlayView
import com.example.ui.components.LockUnlockAnimatorView
import com.example.ui.components.computeSpotlightVerticalPlacement
import com.google.firebase.appdistribution.FirebaseAppDistributionException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VybAnimationsAndFixesTest {

    @Test
    fun spotlightPlacement_bottomEdgeMessageFlipsMenuAboveBubbleWithoutClipping() {
        val safeTop = 100
        val safeBottom = 1800
        val bubbleH = 140
        val menuH = 620
        val gap = 24
        val anchorTopNearBottom = 1600 // only 60px below -> menu cannot fit below

        val placement = computeSpotlightVerticalPlacement(
            anchorTopPx = anchorTopNearBottom,
            bubbleHeightPx = bubbleH,
            menuHeightPx = menuH,
            gapPx = gap,
            safeTopPx = safeTop,
            safeBottomPx = safeBottom,
            showMenu = true
        )

        assertTrue("Menu should flip above bubble near bottom edge", placement.placeMenuAboveBubble)
        assertFalse(placement.requiresScroll)
        assertTrue("Group top must stay below safeTop", placement.groupTopPx >= safeTop)
        assertTrue(
            "Group bottom must stay above safeBottom",
            placement.groupTopPx + menuH + gap + bubbleH <= safeBottom
        )
    }

    @Test
    fun spotlightPlacement_topEdgeMessagePlacesMenuBelowBubbleWithinSafeBounds() {
        val safeTop = 100
        val safeBottom = 1800
        val bubbleH = 150
        val menuH = 580
        val gap = 24
        val anchorTopNearTop = 120

        val placement = computeSpotlightVerticalPlacement(
            anchorTopPx = anchorTopNearTop,
            bubbleHeightPx = bubbleH,
            menuHeightPx = menuH,
            gapPx = gap,
            safeTopPx = safeTop,
            safeBottomPx = safeBottom,
            showMenu = true
        )

        assertFalse("Menu should stay below bubble near top edge", placement.placeMenuAboveBubble)
        assertFalse(placement.requiresScroll)
        assertEquals(anchorTopNearTop, placement.groupTopPx)
        assertTrue(placement.groupTopPx + bubbleH + gap + menuH <= safeBottom)
    }

    @Test
    fun spotlightPlacement_veryTallBubbleEnablesScrollFallback() {
        val safeTop = 80
        val safeBottom = 1200
        val bubbleH = 800
        val menuH = 600
        val gap = 24

        val placement = computeSpotlightVerticalPlacement(
            anchorTopPx = 300,
            bubbleHeightPx = bubbleH,
            menuHeightPx = menuH,
            gapPx = gap,
            safeTopPx = safeTop,
            safeBottomPx = safeBottom,
            showMenu = true
        )

        assertTrue("Combined height exceeds viewport, must enable scroll", placement.requiresScroll)
        assertEquals(safeTop, placement.groupTopPx)
    }

    @Test
    fun appDistributionUpdater_mapsSuccessAndFailureStatusesToSpanishFeedback() {
        val upToDate = FirebaseAppDistributionUpdater.resolveSuccessFeedback(
            sawDownload = false,
            sawNotAvailable = true,
            sawRedirected = false,
            sawCanceled = false
        )
        assertFalse(upToDate.isError)
        assertTrue(upToDate.message.contains("más reciente"))

        val downloaded = FirebaseAppDistributionUpdater.resolveSuccessFeedback(
            sawDownload = true,
            sawNotAvailable = false,
            sawRedirected = false,
            sawCanceled = false
        )
        assertFalse(downloaded.isError)
        assertTrue(downloaded.message.contains("descargada"))

        val notAvailErr = FirebaseAppDistributionUpdater.mapFailureToFeedback(
            FirebaseAppDistributionException.Status.UPDATE_NOT_AVAILABLE
        )
        assertFalse(notAvailErr.isError)

        val netErr = FirebaseAppDistributionUpdater.mapFailureToFeedback(
            FirebaseAppDistributionException.Status.NETWORK_FAILURE
        )
        assertTrue(netErr.isError)
        assertTrue(netErr.message.contains("conexión", ignoreCase = true))

        val authErr = FirebaseAppDistributionUpdater.mapFailureToFeedback(
            FirebaseAppDistributionException.Status.AUTHENTICATION_FAILURE
        )
        assertTrue(authErr.isError)
        assertTrue(authErr.message.contains("tester", ignoreCase = true))

        val distInfo = FirebaseAppDistributionUpdater.toAppReleaseInfo(
            versionCode = 42L,
            displayVersion = "1.2.47",
            releaseNotes = "Mejoras de llamadas"
        )
        assertTrue(FirebaseAppDistributionUpdater.isAppDistributionRelease(distInfo))
        assertEquals(42L, distInfo.versionCode)
        assertEquals("1.2.47", distInfo.versionName)
        assertEquals("Mejoras de llamadas", distInfo.releaseNotes)
    }

    @Test
    fun invisibleInkOverlayView_supportsPeriodicSheenTouchRevealAndDraw() {
        val context = RuntimeEnvironment.getApplication()
        val view = InvisibleInkOverlayView(context)
        view.configure(
            messageId = "msg-ink-1",
            isMine = true,
            darkTheme = true,
            previewRevealed = false,
            allowInitialShimmer = true
        )
        view.measure(
            View.MeasureSpec.makeMeasureSpec(420, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(120, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 420, 120)

        assertEquals(250L, InvisibleInkOverlayView.RESTORE_FADE_DURATION_MS)
        assertEquals(3800L, InvisibleInkOverlayView.PERIODIC_SHEEN_CYCLE_MS)
        assertTrue(view.isAmbientSheenEnabledForTest())

        val down = MotionEvent.obtain(0L, 0L, MotionEvent.ACTION_DOWN, 180f, 60f, 0)
        assertTrue(view.onTouchEvent(down))
        assertTrue(view.isCurrentlyTouchingForTest())
        assertEquals(1f, view.getCurrentRevealStrengthForTest(), 0.01f)
        down.recycle()

        val bitmap = Bitmap.createBitmap(420, 120, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        bitmap.recycle()

        val up = MotionEvent.obtain(0L, 40L, MotionEvent.ACTION_UP, 180f, 60f, 0)
        assertTrue(view.onTouchEvent(up))
        assertFalse(view.isCurrentlyTouchingForTest())
        up.recycle()
    }

    @Test
    fun lockUnlockAnimatorView_runsNativeUnlockPopAndDrawsClosedAndOpenStates() {
        val context = RuntimeEnvironment.getApplication()
        val view = LockUnlockAnimatorView(context)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(64, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(64, View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 64, 64)

        assertEquals(450L, LockUnlockAnimatorView.UNLOCK_POP_DURATION_MS)
        assertFalse(view.isUnlockedIconForTest())

        view.configure(
            isUnlocking = false,
            isReadyForReceiver = false,
            tintColor = Color.WHITE,
            badgeBgColor = Color.DKGRAY,
            shakeNonce = 0
        )
        val closedBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(closedBmp))
        closedBmp.recycle()

        view.configure(
            isUnlocking = true,
            isReadyForReceiver = true,
            tintColor = Color.WHITE,
            badgeBgColor = Color.GREEN,
            shakeNonce = 0
        )
        assertTrue("Unlock pop should flip shackle to open", view.isUnlockedIconForTest())
        val openBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(openBmp))
        openBmp.recycle()
    }
}
