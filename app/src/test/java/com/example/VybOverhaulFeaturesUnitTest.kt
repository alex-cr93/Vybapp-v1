package com.example

import androidx.compose.ui.graphics.Color
import com.example.core.AppUpdateManager
import com.example.core.PermissionHelper
import com.example.ui.components.statusRingColorFor
import com.example.ui.screens.BillSplitCalculator
import com.example.ui.theme.VybDeepViolet
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybIndigo
import com.example.ui.viewmodel.AccountLinkingUiState
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.PhoneAuthProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VybOverhaulFeaturesUnitTest {

    @Test
    fun `PermissionHelper shows permanent denial sheet only after two denials with rationale false`() {
        assertFalse(PermissionHelper.shouldShowPermanentDenialSheet(denialCount = 0, shouldShowRationale = false))
        assertFalse(PermissionHelper.shouldShowPermanentDenialSheet(denialCount = 1, shouldShowRationale = false))
        assertFalse(PermissionHelper.shouldShowPermanentDenialSheet(denialCount = 2, shouldShowRationale = true))
        assertFalse(PermissionHelper.shouldShowPermanentDenialSheet(denialCount = 3, shouldShowRationale = false, isCurrentlyGranted = true))
        assertTrue(PermissionHelper.shouldShowPermanentDenialSheet(denialCount = 2, shouldShowRationale = false))
        assertTrue(PermissionHelper.shouldShowPermanentDenialSheet(denialCount = 4, shouldShowRationale = false))
    }

    @Test
    fun `AppUpdateManager compares version codes and enforces HTTPS non-private URLs`() {
        assertTrue(AppUpdateManager.isNewerVersion(remoteVersionCode = 5L, currentVersionCode = 4L))
        assertFalse(AppUpdateManager.isNewerVersion(remoteVersionCode = 4L, currentVersionCode = 4L))
        assertFalse(AppUpdateManager.isNewerVersion(remoteVersionCode = 3L, currentVersionCode = 4L))

        assertTrue(AppUpdateManager.isSafeHttpsUpdateUrl("https://firebasestorage.googleapis.com/v0/b/vyb/o/app.apk"))
        assertTrue(AppUpdateManager.isSafeHttpsUpdateUrl("https://github.com/org/vyb/releases/download/v2.0/vyb.apk"))
        assertFalse(AppUpdateManager.isSafeHttpsUpdateUrl("http://example.com/vyb.apk"))
        assertFalse(AppUpdateManager.isSafeHttpsUpdateUrl("https://localhost/vyb.apk"))
        assertFalse(AppUpdateManager.isSafeHttpsUpdateUrl("https://127.0.0.1/vyb.apk"))
        assertFalse(AppUpdateManager.isSafeHttpsUpdateUrl("https://192.168.1.10/vyb.apk"))
        assertFalse(AppUpdateManager.isSafeHttpsUpdateUrl("file:///sdcard/vyb.apk"))
        assertFalse(AppUpdateManager.isSafeHttpsUpdateUrl(""))
    }

    @Test
    fun `BillSplitCalculator computes optional 10 percent Costa Rica service tax and per-person share`() {
        val withService = BillSplitCalculator.compute(
            subtotalColones = 20_000L,
            includeServiceTenPercent = true,
            splitCount = 4
        )
        assertEquals(20_000L, withService.subtotalColones)
        assertEquals(2_000L, withService.serviceTenPercentColones)
        assertEquals(22_000L, withService.totalColones)
        assertEquals(5_500L, withService.perPersonColones)

        val withoutService = BillSplitCalculator.compute(
            subtotalColones = 10_000L,
            includeServiceTenPercent = false,
            splitCount = 3
        )
        assertEquals(0L, withoutService.serviceTenPercentColones)
        assertEquals(10_000L, withoutService.totalColones)
        assertEquals(3_334L, withoutService.perPersonColones)
    }

    @Test
    fun `Logo color tokens match exact VYB electric blue and deep violet accents`() {
        assertEquals(Color(0xFF2563EB), VybElectricBlue)
        assertEquals(Color(0xFF6D28D9), VybDeepViolet)
        assertEquals(Color(0xFF4338CA), VybIndigo)
        assertEquals(VybElectricBlue, statusRingColorFor("En foco"))
        assertEquals(VybDeepViolet, statusRingColorFor("En clase"))
    }

    @Test
    fun `AccountLinkingUiState prevents unlinking the final active login provider`() {
        val singleProvider = AccountLinkingUiState(
            linkedProviders = setOf(EmailAuthProvider.PROVIDER_ID)
        )
        assertTrue(singleProvider.hasEmailPassword)
        assertFalse(singleProvider.hasPhone)
        assertFalse(singleProvider.canUnlinkAny)

        val multiProvider = AccountLinkingUiState(
            linkedProviders = setOf(EmailAuthProvider.PROVIDER_ID, PhoneAuthProvider.PROVIDER_ID)
        )
        assertTrue(multiProvider.hasEmailPassword)
        assertTrue(multiProvider.hasPhone)
        assertTrue(multiProvider.canUnlinkAny)
    }
}
