package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.AuthCredentialHelper
import com.example.core.PreferencesStore
import com.example.data.model.RegistrationUiModel
import com.example.data.model.ThemeMode
import com.example.data.repository.UserRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.UpdatePasswordDialog
import com.example.ui.theme.VYBTheme
import com.example.ui.viewmodel.AuthViewModel
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthAndCredentialManagerTest : BaseRobolectricTest() {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sanitizeAndValidatePassword_trimsWhitespaceAndEnforcesMinLength() {
        assertEquals("PuraVida2026", AuthCredentialHelper.sanitizePassword("  PuraVida2026  "))
        assertEquals("ana@vyb.cr", AuthCredentialHelper.sanitizeEmail("  Ana@VYB.CR  "))

        // 7 chars padded with spaces must still fail the 8-character rule
        assertNotNull(AuthCredentialHelper.validatePassword("  1234567  "))
        assertNull(AuthCredentialHelper.validatePassword("  12345678  "))
        assertNull(AuthCredentialHelper.validatePasswordConfirmation("  Clave1234 ", "Clave1234"))
        assertNotNull(AuthCredentialHelper.validatePasswordConfirmation("Clave1234", "Clave5678"))
    }

    @Test
    fun validateEmail_acceptsValidEmailsAndRejectsMalformedInputs() {
        assertNull(AuthCredentialHelper.validateEmail("  persona.CR@gmail.com "))
        assertNotNull(AuthCredentialHelper.validateEmail("sin-arroba.com"))
        assertNotNull(AuthCredentialHelper.validateEmail("con espacio@gmail.com"))
        assertNotNull(AuthCredentialHelper.validateEmail("a@b"))
    }

    @Test
    fun mapFirebaseAuthError_handlesCollisionAndRecentLoginInSpanish() {
        val collision = FirebaseAuthUserCollisionException("ERROR_EMAIL_ALREADY_IN_USE", "in use")
        val collisionMsg = AuthCredentialHelper.mapFirebaseAuthError(collision, "fallback")
        assertTrue(collisionMsg.contains("registro", ignoreCase = true))
        assertTrue(collisionMsg.contains("inicia sesión", ignoreCase = true))

        val recentLogin = FirebaseAuthRecentLoginRequiredException("ERROR_REQUIRES_RECENT_LOGIN", "stale")
        val recentMsg = AuthCredentialHelper.mapFirebaseAuthError(recentLogin, "fallback")
        assertTrue(recentMsg.contains("seguridad", ignoreCase = true))

        val diffCred = FirebaseAuthException("ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL", "exists")
        val diffMsg = AuthCredentialHelper.mapFirebaseAuthError(diffCred, "fallback")
        assertTrue(diffMsg.contains("método", ignoreCase = true))
    }

    @Test
    fun registrationUiModel_validatesSingleStepIdentityAndOptionalPhone() {
        val validWithoutPhone = RegistrationUiModel(
            displayName = "Sofía Vargas",
            username = "sofia_cr",
            usernameAvailability = com.example.data.model.UsernameAvailability.AVAILABLE,
            phoneDigits = ""
        )
        assertTrue(validWithoutPhone.isIdentityValid)
        assertTrue(validWithoutPhone.isPhoneValid)
        assertTrue(validWithoutPhone.isFormValid)

        val invalidShortPhone = validWithoutPhone.copy(phoneDigits = "8888")
        assertFalse(invalidShortPhone.isPhoneValid)
        assertFalse(invalidShortPhone.isFormValid)

        val validWithPhone = validWithoutPhone.copy(phoneDigits = "88889999")
        assertTrue(validWithPhone.isPhoneValid)
        assertTrue(validWithPhone.isFormValid)
        assertEquals("88889999", validWithPhone.normalizedPhone)
    }

    @Test
    fun authScreen_hidesSavedPasswordButtonAndShowsCleanLoginWithForgotDialog() {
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

        // Login tab has identifier, password, eye toggle, Google button, forgot password — and NO saved password UI
        composeRule.onNodeWithTag("login_identifier_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("login_password_toggle").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("saved_password_credential_button").assertDoesNotExist()
        composeRule.onNodeWithTag("remembered_account_chip").assertDoesNotExist()

        // Forgot password dialog opens cleanly
        composeRule.onNodeWithTag("forgot_password_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("forgot_password_identifier_input").assertIsDisplayed()
        composeRule.onNodeWithTag("forgot_password_send_button").assertIsDisplayed()
    }

    @Test
    fun authScreen_registerTabHighlightsGoogleAndValidatesEmailSignUp() {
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

        composeRule.onNodeWithTag("auth_tab_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("registration_step_header").assertDoesNotExist()
        composeRule.onNodeWithTag("phone_input").assertDoesNotExist()
        composeRule.onNodeWithTag("register_email_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_confirm_password_input").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("register_email_submit_button").performScrollTo().assertIsNotEnabled()

        composeRule.onNodeWithTag("register_email_input").performScrollTo().performTextInput("  tico@vyb.cr ")
        composeRule.onNodeWithTag("register_password_input").performScrollTo().performTextInput("  Clave1234 ")
        composeRule.onNodeWithTag("register_confirm_password_input").performScrollTo().performTextInput("Clave1234")
        composeRule.onNodeWithTag("register_email_submit_button").performScrollTo().assertIsEnabled()
    }

    @Test
    fun updatePasswordDialog_requiresCurrentPasswordAndTrimsOnSubmit() {
        var submittedCurrent: String? = null
        var submittedNew: String? = null

        composeRule.setContent {
            VYBTheme(themeMode = ThemeMode.AMOLED) {
                UpdatePasswordDialog(
                    username = "maria_cr",
                    requiresCurrentPassword = true,
                    isSaving = false,
                    onConfirm = { current, next ->
                        submittedCurrent = current
                        submittedNew = next
                    },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("profile_current_password_input").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_save_password_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("profile_new_password_input").performTextInput("  NuevaClave2026 ")
        composeRule.onNodeWithTag("profile_confirm_password_input").performTextInput("NuevaClave2026")
        // Still disabled until current password is entered
        composeRule.onNodeWithTag("profile_save_password_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("profile_current_password_input").performTextInput("  ActualClave2025 ")
        composeRule.onNodeWithTag("profile_save_password_button").assertIsEnabled()
        composeRule.onNodeWithTag("profile_save_password_button").performClick()

        assertEquals("ActualClave2025", submittedCurrent)
        assertEquals("NuevaClave2026", submittedNew)
    }

    @Test
    fun classifyLoginIdentifier_andCandidateEmails_supportDirectFallbackAndAliases() {
        val emailParsed = UserRepository.classifyLoginIdentifier("  Persona@Gmail.COM ")
        assertEquals(UserRepository.Companion.LoginIdentifierKind.EMAIL, emailParsed?.kind)
        assertEquals("persona@gmail.com", emailParsed?.normalizedKey)

        val phoneParsed = UserRepository.classifyLoginIdentifier("+506 8888-7777")
        assertEquals(UserRepository.Companion.LoginIdentifierKind.PHONE, phoneParsed?.kind)
        assertEquals("88887777", phoneParsed?.normalizedKey)

        val userParsed = UserRepository.classifyLoginIdentifier("  @Thiago_CR ")
        assertEquals(UserRepository.Companion.LoginIdentifierKind.USERNAME, userParsed?.kind)
        assertEquals("thiago_cr", userParsed?.normalizedKey)

        // Direct email fallback works even when alias lookup is null
        assertEquals(
            listOf("persona@gmail.com"),
            UserRepository.buildCandidateAuthEmails(directEmail = "persona@gmail.com", aliasEmail = null)
        )
        // Alias email tried first, direct email kept as fallback when they differ
        assertEquals(
            listOf("linked@vyb.cr", "persona@gmail.com"),
            UserRepository.buildCandidateAuthEmails(directEmail = "persona@gmail.com", aliasEmail = "linked@vyb.cr")
        )
        // Deduplicated when alias and direct email match
        assertEquals(
            listOf("persona@gmail.com"),
            UserRepository.buildCandidateAuthEmails(directEmail = "persona@gmail.com", aliasEmail = "PERSONA@gmail.com")
        )
    }

    @Test
    fun preferencesStore_remembersNonSensitiveLastLoginIdentifier() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = PreferencesStore(ctx)
        store.setLastLoginIdentifier("  thiago@gmail.com ")
        assertEquals("thiago@gmail.com", store.getLastLoginIdentifier())
        store.setLastLoginIdentifier(null)
        assertNull(store.getLastLoginIdentifier())
    }
}
