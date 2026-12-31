package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.AuthAttemptThrottle
import com.example.core.AuthCredentialHelper
import com.example.core.CountryDialCode
import com.example.core.CountryPhoneHelper
import com.example.core.PreferencesStore
import com.example.core.VybInstantAlertsService
import com.example.data.repository.UserRepository
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val TAG = "AuthViewModel"

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val identifierInput: String = "",
    val passwordInput: String = "",
    val registerEmailInput: String = "",
    val registerPasswordInput: String = "",
    val registerConfirmPasswordInput: String = "",
    val phoneCountry: CountryDialCode = CountryPhoneHelper.DEFAULT_COUNTRY,
    val phoneDigits: String = "",
    val smsVerificationId: String? = null,
    val otpCode: String = "",
    val resendSecondsLeft: Int = 0,
    val rememberedIdentifier: String? = null,
    val verificationResendSecondsLeft: Int = 0,
    val isCheckingVerification: Boolean = false
)

class AuthViewModel(
    private val auth: FirebaseAuth = Firebase.auth,
    private val loginThrottle: AuthAttemptThrottle = AuthAttemptThrottle(),
    private val resetThrottle: AuthAttemptThrottle = AuthAttemptThrottle(),
    private val signUpThrottle: AuthAttemptThrottle = AuthAttemptThrottle(),
    private val otpThrottle: AuthAttemptThrottle = AuthAttemptThrottle()
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null
    private var resendCountdownJob: Job? = null
    private var verificationResendJob: Job? = null

    private suspend fun enforceMinimumResponseTime(startedAtMs: Long, minDurationMs: Long = 450L) {
        val elapsed = System.currentTimeMillis() - startedAtMs
        if (elapsed in 0 until minDurationMs) {
            delay(minDurationMs - elapsed)
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun loadRememberedIdentifier(context: Context) {
        viewModelScope.launch {
            val saved = runCatching { PreferencesStore(context.applicationContext).getLastLoginIdentifier() }.getOrNull()
            if (!saved.isNullOrBlank()) {
                _uiState.update { state ->
                    state.copy(
                        rememberedIdentifier = saved,
                        identifierInput = state.identifierInput.ifBlank { saved }
                    )
                }
            }
        }
    }

    fun updateIdentifierInput(raw: String) {
        _uiState.update { it.copy(identifierInput = raw.take(120), errorMessage = null) }
    }

    fun updatePasswordInput(raw: String) {
        _uiState.update { it.copy(passwordInput = raw.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH), errorMessage = null) }
    }

    fun updateRegisterEmailInput(raw: String) {
        _uiState.update { it.copy(registerEmailInput = raw.take(120), errorMessage = null) }
    }

    fun updateRegisterPasswordInput(raw: String) {
        _uiState.update { it.copy(registerPasswordInput = raw.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH), errorMessage = null) }
    }

    fun updateRegisterConfirmPasswordInput(raw: String) {
        _uiState.update { it.copy(registerConfirmPasswordInput = raw.take(AuthCredentialHelper.MAX_PASSWORD_LENGTH), errorMessage = null) }
    }

    fun updatePhoneCountry(country: CountryDialCode) {
        _uiState.update { state ->
            state.copy(
                phoneCountry = country,
                phoneDigits = state.phoneDigits.filter { it.isDigit() }.take(country.maxLocalDigits),
                errorMessage = null
            )
        }
    }

    fun updatePhoneDigits(raw: String) {
        val maxLen = _uiState.value.phoneCountry.maxLocalDigits
        val digits = raw.filter { it.isDigit() }.take(maxLen)
        _uiState.update { it.copy(phoneDigits = digits, errorMessage = null) }
    }

    fun updateOtpCode(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(6)
        _uiState.update { it.copy(otpCode = digits, errorMessage = null) }
    }

    fun signInWithPassword(context: Context) {
        val identifier = AuthCredentialHelper.sanitizeEmailOrIdentifier(_uiState.value.identifierInput)
        val password = AuthCredentialHelper.sanitizePassword(_uiState.value.passwordInput)
        if (identifier.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Ingresa tu teléfono (+506), @usuario o correo.")
            }
            return
        }
        val passwordErr = AuthCredentialHelper.validatePassword(password)
        if (passwordErr != null) {
            _uiState.update { it.copy(errorMessage = passwordErr) }
            return
        }

        performPasswordSignIn(context, identifier, password)
    }

    private fun performPasswordSignIn(
        context: Context,
        cleanIdentifier: String,
        cleanPassword: String
    ) {
        val remainingLock = loginThrottle.remainingLockSeconds(cleanIdentifier)
        if (remainingLock > 0) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Demasiados intentos fallidos. Espera ${remainingLock}s antes de intentar de nuevo."
                )
            }
            return
        }

        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                val repo = UserRepository(context.applicationContext)
                val lookupResult = repo.resolveCandidateAuthEmailsForIdentifier(cleanIdentifier)
                if (lookupResult.isFailure) {
                    enforceMinimumResponseTime(startedAt)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No se pudo conectar con el servidor. Revisa tu conexión e intenta de nuevo."
                        )
                    }
                    return@launch
                }
                val candidates = lookupResult.getOrNull().orEmpty()
                if (candidates.isEmpty()) {
                    val cooldown = loginThrottle.recordFailure(cleanIdentifier)
                    enforceMinimumResponseTime(startedAt)
                    val msg = if (cooldown > 0) {
                        "Demasiados intentos fallidos. Espera ${cooldown}s antes de intentar de nuevo."
                    } else {
                        AuthCredentialHelper.GENERIC_INVALID_CREDENTIALS_MESSAGE
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = msg
                        )
                    }
                    return@launch
                }

                var lastError: Exception? = null
                var signedInEmail: String? = null
                for (candidateEmail in candidates) {
                    try {
                        auth.signInWithEmailAndPassword(candidateEmail, cleanPassword).await()
                        signedInEmail = candidateEmail
                        break
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                    }
                }

                if (signedInEmail == null) {
                    throw (lastError ?: IllegalStateException("No se pudo iniciar sesión con contraseña."))
                }

                loginThrottle.recordSuccess(cleanIdentifier)
                val preferredHint = if (AuthCredentialHelper.validateEmail(cleanIdentifier) == null) {
                    AuthCredentialHelper.sanitizeEmail(cleanIdentifier)
                } else {
                    cleanIdentifier
                }
                runCatching {
                    PreferencesStore(context.applicationContext).setLastLoginIdentifier(preferredHint)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        passwordInput = "",
                        rememberedIdentifier = preferredHint
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Password sign-in failed (${e.javaClass.simpleName})")
                val cooldown = loginThrottle.recordFailure(cleanIdentifier)
                enforceMinimumResponseTime(startedAt)
                val mappedError = if (cooldown > 0) {
                    "Demasiados intentos fallidos. Espera ${cooldown}s antes de intentar de nuevo."
                } else {
                    AuthCredentialHelper.mapFirebaseAuthError(
                        e,
                        AuthCredentialHelper.GENERIC_INVALID_CREDENTIALS_MESSAGE
                    )
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = mappedError
                    )
                }
            }
        }
    }

    fun signUpWithEmailAndPassword(context: Context) {
        val cleanEmail = AuthCredentialHelper.sanitizeEmail(_uiState.value.registerEmailInput)
        val cleanPassword = AuthCredentialHelper.sanitizePassword(_uiState.value.registerPasswordInput)
        val cleanConfirm = AuthCredentialHelper.sanitizePassword(_uiState.value.registerConfirmPasswordInput)

        val emailErr = AuthCredentialHelper.validateEmail(cleanEmail)
        if (emailErr != null) {
            _uiState.update { it.copy(errorMessage = emailErr) }
            return
        }
        val passErr = AuthCredentialHelper.validatePassword(cleanPassword)
        if (passErr != null) {
            _uiState.update { it.copy(errorMessage = passErr) }
            return
        }
        val confirmErr = AuthCredentialHelper.validatePasswordConfirmation(cleanPassword, cleanConfirm)
        if (confirmErr != null) {
            _uiState.update { it.copy(errorMessage = confirmErr) }
            return
        }

        val lockSec = signUpThrottle.remainingLockSeconds(cleanEmail)
        if (lockSec > 0) {
            _uiState.update {
                it.copy(errorMessage = "Demasiados intentos de registro. Espera ${lockSec}s e intenta de nuevo.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                auth.createUserWithEmailAndPassword(cleanEmail, cleanPassword).await()
                signUpThrottle.recordSuccess(cleanEmail)
                // Automatically dispatch Firebase email verification without blocking onboarding
                runCatching {
                    auth.currentUser?.sendEmailVerification()?.await()
                }.onSuccess {
                    startVerificationResendCountdown()
                }.onFailure { err ->
                    Log.w(TAG, "Initial verification email skipped (${err.javaClass.simpleName})")
                }
                runCatching {
                    PreferencesStore(context.applicationContext).setLastLoginIdentifier(cleanEmail)
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        registerPasswordInput = "",
                        registerConfirmPasswordInput = "",
                        rememberedIdentifier = cleanEmail,
                        infoMessage = "Cuenta creada. Enviamos un enlace de verificación a $cleanEmail."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Email/password sign-up failed (${e.javaClass.simpleName})")
                val cooldown = signUpThrottle.recordFailure(cleanEmail)
                val msg = if (cooldown > 0) {
                    "Demasiados intentos de registro. Espera ${cooldown}s e intenta de nuevo."
                } else {
                    AuthCredentialHelper.mapFirebaseAuthError(
                        e,
                        "No se pudo crear tu cuenta con correo y contraseña."
                    )
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = msg
                    )
                }
            }
        }
    }

    fun sendPasswordReset(
        context: Context,
        rawIdentifier: String,
        onSent: () -> Unit = {}
    ) {
        val identifier = AuthCredentialHelper.sanitizeEmailOrIdentifier(rawIdentifier)
        if (identifier.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Ingresa tu correo electrónico, @usuario o teléfono (+506).")
            }
            return
        }

        val remainingLock = resetThrottle.remainingLockSeconds(identifier)
        if (remainingLock > 0) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Espera ${remainingLock}s antes de solicitar otro enlace de recuperación."
                )
            }
            return
        }

        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                resetThrottle.recordFailure(identifier)
                val repo = UserRepository(context.applicationContext)
                val resolvedEmail = repo.resolveAuthEmailForIdentifier(identifier).getOrNull()
                    ?: if (AuthCredentialHelper.validateEmail(identifier) == null) {
                        AuthCredentialHelper.sanitizeEmail(identifier)
                    } else {
                        null
                    }

                // Never disclose whether an account exists or reveal resolved email addresses
                if (!resolvedEmail.isNullOrBlank() &&
                    !resolvedEmail.endsWith("@vyb.cr", ignoreCase = true)
                ) {
                    runCatching {
                        auth.sendPasswordResetEmail(resolvedEmail).await()
                    }.onFailure { err ->
                        if (err is CancellationException) throw err
                        Log.w(TAG, "Password reset dispatch non-fatal (${err.javaClass.simpleName})")
                    }
                }

                enforceMinimumResponseTime(startedAt)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = AuthCredentialHelper.GENERIC_PASSWORD_RESET_INFO_MESSAGE
                    )
                }
                onSent()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Password reset failed (${e.javaClass.simpleName})")
                enforceMinimumResponseTime(startedAt)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            e,
                            "No se pudo procesar la recuperación en este momento."
                        )
                    )
                }
            }
        }
    }

    fun attemptAutoSignIn(context: Context) {
        if (auth.currentUser != null) return
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return
        }
        viewModelScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(true)
                    .setServerClientId(clientId)
                    .setAutoSelectEnabled(true)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: VirtualMachineError) {
                throw e
            } catch (_: Throwable) {
                // Silent auto-sign-in is optional; interactive fallback button remains visible
            }
        }
    }

    fun signInWithGoogle(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val clientId = try {
            activity.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _uiState.update {
                it.copy(errorMessage = "Falta la configuración de Google Sign-In en el proyecto.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                val credentialManager = CredentialManager.create(activity)
                val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInOption)
                    .build()
                val result = credentialManager.getCredential(activity, request)
                val cred = result.credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                    val googleEmail = auth.currentUser?.email?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
                    if (googleEmail != null) {
                        runCatching { PreferencesStore(activity.applicationContext).setLastLoginIdentifier(googleEmail) }
                    }
                    _uiState.update { it.copy(isLoading = false, rememberedIdentifier = googleEmail ?: it.rememberedIdentifier) }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = "Tipo de credencial inesperado.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: VirtualMachineError) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                _uiState.update { it.copy(isLoading = false) }
            } catch (t: Throwable) {
                Log.w(TAG, "Google Sign-In failed (${t.javaClass.simpleName})")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            t,
                            "No se pudo iniciar sesión con Google."
                        )
                    )
                }
            }
        }
    }

    fun sendPhoneOtp(activity: Activity) {
        val country = _uiState.value.phoneCountry
        val fullPhone = CountryPhoneHelper.buildE164(country, _uiState.value.phoneDigits)
        if (fullPhone == null) {
            val digitLabel = if (country.minLocalDigits == country.maxLocalDigits) {
                "${country.minLocalDigits} dígitos"
            } else {
                "entre ${country.minLocalDigits} y ${country.maxLocalDigits} dígitos"
            }
            _uiState.update {
                it.copy(errorMessage = "Ingresa un número válido de ${country.name} (${country.dialCode}) de $digitLabel.")
            }
            return
        }

        val lockSec = otpThrottle.remainingLockSeconds(fullPhone)
        if (lockSec > 0) {
            _uiState.update {
                it.copy(errorMessage = "Espera ${lockSec}s antes de solicitar otro código SMS.")
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                viewModelScope.launch {
                    try {
                        auth.signInWithCredential(credential).await()
                        otpThrottle.recordSuccess(fullPhone)
                        _uiState.update { it.copy(isLoading = false, smsVerificationId = null, otpCode = "") }
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                                    e,
                                    "Error al verificar el teléfono."
                                )
                            )
                        }
                    }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.w(TAG, "Phone verification failed (${e.javaClass.simpleName})")
                otpThrottle.recordFailure(fullPhone)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            e,
                            "No se pudo enviar el SMS en este momento. Puedes probar con correo o Google."
                        )
                    )
                }
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                forceResendingToken = token
                otpThrottle.recordFailure(fullPhone)
                val formatted = CountryPhoneHelper.formatForDisplay(fullPhone) ?: fullPhone
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        smsVerificationId = verificationId,
                        infoMessage = "Enviamos un código de 6 dígitos al $formatted."
                    )
                }
                startResendCountdown()
            }
        }

        val builder = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(fullPhone)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        forceResendingToken?.let { builder.setForceResendingToken(it) }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    }

    fun verifyOtpCode() {
        val verId = _uiState.value.smsVerificationId
        val code = _uiState.value.otpCode.trim()
        if (verId.isNullOrBlank() || code.length != 6) {
            _uiState.update { it.copy(errorMessage = "Ingresa el código OTP de 6 dígitos.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val credential = PhoneAuthProvider.getCredential(verId, code)
                auth.signInWithCredential(credential).await()
                CountryPhoneHelper.buildE164(_uiState.value.phoneCountry, _uiState.value.phoneDigits)
                    ?.let { otpThrottle.recordSuccess(it) }
                _uiState.update { it.copy(isLoading = false, smsVerificationId = null, otpCode = "") }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            e,
                            "Código incorrecto o expirado."
                        )
                    )
                }
            }
        }
    }

    fun resendVerificationEmail(onFeedback: (String) -> Unit) {
        if (_uiState.value.verificationResendSecondsLeft > 0) return
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingVerification = true) }
            val result = runCatching { user.sendEmailVerification().await() }
            _uiState.update { it.copy(isCheckingVerification = false) }
            if (result.isSuccess) {
                startVerificationResendCountdown()
                onFeedback("Reenviamos el enlace de verificación a tu correo. Revisa tu bandeja o spam.")
            } else {
                val err = result.exceptionOrNull()
                onFeedback(
                    if (err != null) {
                        AuthCredentialHelper.mapFirebaseAuthError(err, "No se pudo reenviar el correo de verificación.")
                    } else {
                        "No se pudo reenviar el correo de verificación."
                    }
                )
            }
        }
    }

    fun refreshEmailVerificationStatus(
        userRepo: UserRepository? = null,
        onResult: (verified: Boolean, message: String) -> Unit
    ) {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingVerification = true) }
            val reloadRes = runCatching {
                user.reload().await()
                user.getIdToken(true).await()
            }
            val verifiedNow = auth.currentUser?.isEmailVerified == true
            if (verifiedNow && userRepo != null) {
                runCatching { userRepo.syncLinkedProvidersToFirestore() }
            }
            _uiState.update { it.copy(isCheckingVerification = false) }
            when {
                reloadRes.isFailure -> onResult(false, "No se pudo comprobar tu correo. Revisa tu conexión e intenta de nuevo.")
                verifiedNow -> onResult(true, "¡Correo verificado! Tu cuenta VYB ya está confirmada.")
                else -> onResult(false, "Tu correo aún aparece pendiente. Abre el enlace que enviamos y toca \"Ya verifiqué\".")
            }
        }
    }

    private fun startVerificationResendCountdown() {
        verificationResendJob?.cancel()
        verificationResendJob = viewModelScope.launch {
            for (s in 60 downTo 0) {
                _uiState.update { it.copy(verificationResendSecondsLeft = s) }
                if (s > 0) delay(1000L)
            }
        }
    }

    fun resetPhoneStep() {
        resendCountdownJob?.cancel()
        resendCountdownJob = null
        _uiState.update { it.copy(smsVerificationId = null, otpCode = "", resendSecondsLeft = 0, errorMessage = null) }
    }

    private fun startResendCountdown() {
        resendCountdownJob?.cancel()
        resendCountdownJob = viewModelScope.launch {
            for (s in 45 downTo 0) {
                _uiState.update { it.copy(resendSecondsLeft = s) }
                if (s > 0) delay(1000L)
            }
        }
    }

    fun signOut(context: Context, onComplete: () -> Unit = {}) {
        resendCountdownJob?.cancel()
        resendCountdownJob = null
        val currentHint = auth.currentUser?.email
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotBlank() && !it.endsWith("@vyb.cr", ignoreCase = true) }
        viewModelScope.launch {
            withContext(NonCancellable) {
                val prefs = PreferencesStore(context.applicationContext)
                val remembered = currentHint ?: runCatching { prefs.getLastLoginIdentifier() }.getOrNull()
                if (!remembered.isNullOrBlank()) {
                    runCatching { prefs.setLastLoginIdentifier(remembered) }
                }
                try {
                    val credentialManager = CredentialManager.create(context)
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (t: Throwable) {
                    if (t is VirtualMachineError) throw t
                    Log.w(TAG, "Failed to clear credential state: ${t.javaClass.simpleName}")
                } finally {
                    runCatching { VybInstantAlertsService.stop(context) }
                    runCatching { auth.signOut() }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            passwordInput = "",
                            identifierInput = remembered.orEmpty(),
                            rememberedIdentifier = remembered,
                            errorMessage = null,
                            infoMessage = null
                        )
                    }
                    onComplete()
                }
            }
        }
    }
}
