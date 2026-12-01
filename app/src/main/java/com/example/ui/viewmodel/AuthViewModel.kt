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
import com.example.core.AuthCredentialHelper
import com.example.core.SavedPasswordResult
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
    val phoneDigits: String = "",
    val smsVerificationId: String? = null,
    val otpCode: String = "",
    val resendSecondsLeft: Int = 0
)

class AuthViewModel(
    private val auth: FirebaseAuth = Firebase.auth
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var forceResendingToken: PhoneAuthProvider.ForceResendingToken? = null
    private var autoCredentialCheckDone: Boolean = false

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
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

    fun updatePhoneDigits(raw: String) {
        val digits = raw.filter { it.isDigit() }.take(8)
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
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                val repo = UserRepository(context.applicationContext)
                val lookupResult = repo.resolveAuthEmailForIdentifier(cleanIdentifier)
                val resolvedEmail = lookupResult.getOrNull()
                if (resolvedEmail.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No encontramos una cuenta registrada con ese identificador y contraseña."
                        )
                    }
                    return@launch
                }

                auth.signInWithEmailAndPassword(resolvedEmail, cleanPassword).await()
                AuthCredentialHelper.commitAutofill(context)
                _uiState.update { it.copy(isLoading = false, passwordInput = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Password sign-in failed (${e.javaClass.simpleName})")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            e,
                            "No se pudo iniciar sesión con contraseña."
                        )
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

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                auth.createUserWithEmailAndPassword(cleanEmail, cleanPassword).await()
                // Trigger OS Password Manager / Google Password Manager / Samsung Pass save prompt
                AuthCredentialHelper.savePasswordCredential(
                    context = context,
                    id = cleanEmail,
                    password = cleanPassword
                )
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        registerPasswordInput = "",
                        registerConfirmPasswordInput = ""
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Email/password sign-up failed (${e.javaClass.simpleName})")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            e,
                            "No se pudo crear tu cuenta con correo y contraseña."
                        )
                    )
                }
            }
        }
    }

    fun requestSavedPasswordSignIn(
        activity: Activity,
        silentAutoAttempt: Boolean = false
    ) {
        if (auth.currentUser != null) return
        if (activity.isFinishing || activity.isDestroyed) return
        if (silentAutoAttempt && autoCredentialCheckDone) return
        if (silentAutoAttempt) {
            autoCredentialCheckDone = true
        }

        viewModelScope.launch {
            if (!silentAutoAttempt) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            }
            when (val result = AuthCredentialHelper.requestSavedPasswordCredential(activity)) {
                is SavedPasswordResult.Success -> {
                    _uiState.update {
                        it.copy(
                            identifierInput = result.id,
                            passwordInput = "",
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    performPasswordSignIn(activity, result.id, result.password)
                }
                SavedPasswordResult.Cancelled -> {
                    if (!silentAutoAttempt) {
                        _uiState.update { it.copy(isLoading = false) }
                    }
                }
                SavedPasswordResult.NoCredentials -> {
                    if (!silentAutoAttempt) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                infoMessage = "Aún no hay contraseñas guardadas para VYB en este dispositivo."
                            )
                        }
                    }
                }
                is SavedPasswordResult.Error -> {
                    if (!silentAutoAttempt) {
                        _uiState.update {
                            it.copy(isLoading = false, errorMessage = result.message)
                        }
                    }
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

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }
            try {
                val repo = UserRepository(context.applicationContext)
                val resolvedEmail = repo.resolveAuthEmailForIdentifier(identifier).getOrNull()
                    ?: if (AuthCredentialHelper.validateEmail(identifier) == null) {
                        AuthCredentialHelper.sanitizeEmail(identifier)
                    } else {
                        null
                    }
                if (resolvedEmail.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "No encontramos un correo asociado a esa cuenta."
                        )
                    }
                    return@launch
                }
                if (resolvedEmail.endsWith("@vyb.cr", ignoreCase = true)) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Esta cuenta se registró sin correo real. Usa la opción de código SMS (+506) para entrar."
                        )
                    }
                    return@launch
                }

                auth.sendPasswordResetEmail(resolvedEmail).await()
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = "Enviamos un enlace para restablecer tu contraseña a $resolvedEmail. Revisa tu bandeja o spam."
                    )
                }
                onSent()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Password reset failed (${e.javaClass.simpleName})")
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = AuthCredentialHelper.mapFirebaseAuthError(
                            e,
                            "No se pudo enviar el correo de recuperación."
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
                    _uiState.update { it.copy(isLoading = false) }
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
        val cleanDigits = UserRepository.normalizeCrPhone(_uiState.value.phoneDigits)
        if (cleanDigits == null) {
            _uiState.update {
                it.copy(errorMessage = "Ingresa un número válido de Costa Rica (+506) de 8 dígitos.")
            }
            return
        }

        val fullPhone = "+506$cleanDigits"
        _uiState.update { it.copy(isLoading = true, errorMessage = null, infoMessage = null) }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                viewModelScope.launch {
                    try {
                        auth.signInWithCredential(credential).await()
                        _uiState.update { it.copy(isLoading = false) }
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
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        smsVerificationId = verificationId,
                        infoMessage = "Enviamos un código de 6 dígitos al $fullPhone."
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

    fun resetPhoneStep() {
        _uiState.update { it.copy(smsVerificationId = null, otpCode = "", errorMessage = null) }
    }

    private fun startResendCountdown() {
        viewModelScope.launch {
            for (s in 45 downTo 0) {
                _uiState.update { it.copy(resendSecondsLeft = s) }
                if (s > 0) delay(1000L)
            }
        }
    }

    fun signOut(context: Context, onComplete: () -> Unit = {}) {
        autoCredentialCheckDone = false
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    val credentialManager = CredentialManager.create(context)
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (t: Throwable) {
                    if (t is VirtualMachineError) throw t
                    Log.w(TAG, "Failed to clear credential state: ${t.javaClass.simpleName}")
                } finally {
                    runCatching { auth.signOut() }
                    onComplete()
                }
            }
        }
    }
}
