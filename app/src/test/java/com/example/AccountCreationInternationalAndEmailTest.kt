package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.CountryPhoneHelper
import com.example.data.model.RegistrationUiModel
import com.example.data.model.ReportTargetRequest
import com.example.data.model.SafetyReportReason
import com.example.data.model.SafetyReportTargetType
import com.example.data.model.ThemeMode
import com.example.data.model.UsernameAvailability
import com.example.ui.components.DeleteAccountDialog
import com.example.ui.components.EmailVerificationBanner
import com.example.ui.components.InternationalPhoneInputField
import com.example.ui.components.ReportAbuseDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.VYBTheme
import com.example.ui.viewmodel.AuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AccountCreationInternationalAndEmailTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun countryPhoneHelper_buildsParsesAndFormatsCostaRicaAndInternationalNumbers() {
        val cr = CountryPhoneHelper.DEFAULT_COUNTRY
        val mx = CountryPhoneHelper.findByIso("MX")
        val us = CountryPhoneHelper.findByIso("US")
        val es = CountryPhoneHelper.findByIso("ES")

        assertEquals("+50688889999", CountryPhoneHelper.buildE164(cr, "8888-9999"))
        assertNull(CountryPhoneHelper.buildE164(cr, "8888"))

        assertEquals("+525512345678", CountryPhoneHelper.buildE164(mx, "5512345678"))
        assertNull(CountryPhoneHelper.buildE164(mx, "551234"))

        assertEquals("+14155550199", CountryPhoneHelper.buildE164(us, "4155550199"))
        assertEquals("+34612345678", CountryPhoneHelper.buildE164(es, "612345678"))

        val (parsedMx, localMx) = CountryPhoneHelper.parseToCountryAndLocal("+525512345678")
        assertEquals("MX", parsedMx.iso)
        assertEquals("5512345678", localMx)

        val (parsedCr, localCr) = CountryPhoneHelper.parseToCountryAndLocal("8888-9999")
        assertEquals("CR", parsedCr.iso)
        assertEquals("88889999", localCr)

        assertEquals("88889999", CountryPhoneHelper.toCanonicalLookupKey("+50688889999"))
        assertEquals("525512345678", CountryPhoneHelper.toCanonicalLookupKey("+525512345678"))

        val formattedCr = CountryPhoneHelper.formatForDisplay("+50688889999")
        val formattedMx = CountryPhoneHelper.formatForDisplay("+525512345678")
        assertEquals("+506 8888-9999", formattedCr)
        assertNotNull(formattedMx)
        assertTrue(formattedMx!!.length <= 20)
        assertTrue(CountryPhoneHelper.isCostaRicaPhone("+50688889999"))
        assertFalse(CountryPhoneHelper.isCostaRicaPhone("+525512345678"))
    }

    @Test
    fun registrationUiModel_supportsInternationalCountriesAndPreservesCrCompat() {
        val mx = CountryPhoneHelper.findByIso("MX")
        val base = RegistrationUiModel(
            displayName = "Carlos Mendez",
            username = "carlos_mx",
            usernameAvailability = UsernameAvailability.AVAILABLE,
            phoneCountry = mx,
            phoneDigits = "551234"
        )
        assertFalse(base.isPhoneValid)
        assertFalse(base.isFormValid)

        val validMx = base.copy(phoneDigits = "5512345678")
        assertTrue(validMx.isPhoneValid)
        assertTrue(validMx.isFormValid)
        assertEquals("+525512345678", validMx.normalizedPhoneE164)
        assertEquals("+525512345678", validMx.normalizedPhone)
        assertNotNull(validMx.formattedPhonePreview)
    }

    @Test
    fun internationalPhoneInput_allowsAccentInsensitiveCountrySearchAndSelection() {
        var selectedCountry by mutableStateOf(CountryPhoneHelper.DEFAULT_COUNTRY)
        var localDigits by mutableStateOf("")

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                InternationalPhoneInputField(
                    selectedCountry = selectedCountry,
                    localDigits = localDigits,
                    onSelectCountry = { selectedCountry = it },
                    onLocalDigitsChange = { localDigits = it },
                    label = "Teléfono",
                    inputTestTag = "intl_phone_input",
                    pickerTestTag = "intl_country_picker_button"
                )
            }
        }

        composeRule.onNodeWithTag("intl_country_picker_button").performClick()
        composeRule.onNodeWithTag("country_picker_search_input").assertIsDisplayed().performTextInput("Mexico")
        composeRule.onNodeWithTag("country_option_MX").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("intl_phone_input").performTextInput("5512345678")

        assertEquals("MX", selectedCountry.iso)
        assertEquals("5512345678", localDigits)
    }

    @Test
    fun authScreen_showsSmsComingSoonNoticeAndLegalDocumentsDialog() {
        val authViewModel = AuthViewModel()
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                AuthScreen(
                    authViewModel = authViewModel,
                    themeMode = ThemeMode.AMOLED,
                    onSelectTheme = {}
                )
            }
        }

        // Crear cuenta -> Teléfono (SMS) shows "Estamos trabajando en la verificación por SMS"
        composeRule.onNodeWithTag("auth_tab_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("register_method_phone").performScrollTo().performClick()
        composeRule.onNodeWithTag("register_sms_coming_soon_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("sms_coming_soon_email_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("register_email_input").performScrollTo().assertIsDisplayed()

        // Privacy Policy & Terms dialog opens cleanly from AuthScreen footer
        composeRule.onNodeWithTag("auth_privacy_policy_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("legal_documents_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("legal_tab_terms").performClick()
        composeRule.onNodeWithTag("legal_close_button").performClick()
    }

    @Test
    fun deleteAccountDialog_requiresEliminarKeywordAndReauthentication() {
        var submittedPassword: String? = null
        var googleConfirmed = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                DeleteAccountDialog(
                    hasPasswordProvider = true,
                    hasGoogleProvider = true,
                    isDeleting = false,
                    errorMessage = null,
                    onDeleteWithPassword = { submittedPassword = it },
                    onDeleteWithGoogle = { googleConfirmed = true },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("delete_account_password_submit_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("delete_account_google_submit_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("delete_account_confirm_word_input").performTextInput("ELIMINAR")
        composeRule.onNodeWithTag("delete_account_google_submit_button").assertIsEnabled()
        composeRule.onNodeWithTag("delete_account_password_submit_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("delete_account_password_input").performTextInput("ClaveSegura123")
        composeRule.onNodeWithTag("delete_account_password_submit_button").assertIsEnabled().performClick()
        assertEquals("ClaveSegura123", submittedPassword)

        composeRule.onNodeWithTag("delete_account_google_submit_button").performClick()
        assertTrue(googleConfirmed)
    }

    @Test
    fun reportAbuseDialog_submitsReportAndOffersInstantBlock() {
        var reportedReason: SafetyReportReason? = null
        var blockedUid: String? = null

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                ReportAbuseDialog(
                    request = ReportTargetRequest(
                        targetUid = "peer_99",
                        targetDisplayName = "Usuario Prueba",
                        targetType = SafetyReportTargetType.STORY,
                        targetId = "story_99"
                    ),
                    onSubmitReport = { reason, _, onDone ->
                        reportedReason = reason
                        onDone(true, "Reporte enviado")
                    },
                    onBlockUser = { uid, _ -> blockedUid = uid },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("report_submit_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("report_reason_spam").performClick()
        composeRule.onNodeWithTag("report_details_input").performTextInput("Mensajes repetitivos")
        composeRule.onNodeWithTag("report_submit_button").assertIsEnabled().performClick()

        assertEquals(SafetyReportReason.SPAM, reportedReason)
        composeRule.onNodeWithTag("report_submitted_confirmation").assertIsDisplayed()
        composeRule.onNodeWithTag("report_block_now_button").assertIsDisplayed().performClick()
        assertEquals("peer_99", blockedUid)
    }

    @Test
    fun emailVerificationBanner_displaysActionsAndHandlesCooldown() {
        var refreshed = false
        var resent = false
        var dismissed = false

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                EmailVerificationBanner(
                    visible = true,
                    email = "ana@ejemplo.com",
                    isChecking = false,
                    resendSecondsLeft = 0,
                    onRefreshStatus = { refreshed = true },
                    onResendEmail = { resent = true },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("email_verification_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Verifica tu correo electrónico").assertIsDisplayed()
        composeRule.onNodeWithTag("verify_email_refresh_button").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("verify_email_resend_button").assertIsEnabled().performClick()
        composeRule.onNodeWithTag("verify_email_dismiss_button").performClick()

        assertTrue(refreshed)
        assertTrue(resent)
        assertTrue(dismissed)
    }

    @Test
    fun moderationCenterDialog_filtersReportsAndSubmitsModerationUpdate() {
        var savedReportId: String? = null
        var savedStatus: com.example.data.model.SafetyReportStatus? = null
        var savedNote: String? = null

        val sampleReports = listOf(
            com.example.data.model.SafetyReportItem(
                reportId = "rep_open_1",
                reporterUid = "alice_uid",
                targetUid = "bob_uid",
                targetType = SafetyReportTargetType.USER,
                targetDisplayName = "Bob Spam",
                reason = SafetyReportReason.SPAM,
                details = "Envía enlaces sospechosos.",
                status = com.example.data.model.SafetyReportStatus.OPEN
            ),
            com.example.data.model.SafetyReportItem(
                reportId = "rep_done_2",
                reporterUid = "carol_uid",
                targetUid = "dave_uid",
                targetType = SafetyReportTargetType.STORY,
                targetDisplayName = "Dave",
                reason = SafetyReportReason.INAPPROPRIATE,
                details = "Historia fuera de normas.",
                status = com.example.data.model.SafetyReportStatus.RESOLVED
            )
        )

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                com.example.ui.components.ModerationCenterDialog(
                    reports = sampleReports,
                    onReviewReport = { report, nextStatus, note, onDone ->
                        savedReportId = report.reportId
                        savedStatus = nextStatus
                        savedNote = note
                        onDone(true, "Revisión guardada")
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("moderation_center_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("moderation_filter_open").performClick()
        composeRule.onNodeWithTag("moderation_report_card_rep_open_1").assertIsDisplayed()
        composeRule.onNodeWithTag("moderation_report_card_rep_done_2").assertDoesNotExist()

        composeRule.onNodeWithTag("moderation_status_rep_open_1_resolved")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("moderation_note_input_rep_open_1")
            .performScrollTo()
            .performTextInput("Cuenta advertida.")
        composeRule.onNodeWithTag("moderation_save_rep_open_1")
            .performScrollTo()
            .performClick()

        assertEquals("rep_open_1", savedReportId)
        assertEquals(com.example.data.model.SafetyReportStatus.RESOLVED, savedStatus)
        assertEquals("Cuenta advertida.", savedNote)
        composeRule.onNodeWithTag("moderation_feedback_banner").assertIsDisplayed()
    }

    @Test
    fun legalDocumentsDialog_rendersInAppPrivacyAndTermsWithoutExternalWebsite() {
        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                com.example.ui.components.LegalDocumentsDialog(
                    initialTab = com.example.ui.components.LegalDocumentTab.PRIVACY,
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("legal_documents_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("legal_open_web_button").assertDoesNotExist()
        composeRule.onNodeWithTag("legal_tab_terms").performClick()
        composeRule.onNodeWithTag("legal_open_web_button").assertDoesNotExist()
    }
}

