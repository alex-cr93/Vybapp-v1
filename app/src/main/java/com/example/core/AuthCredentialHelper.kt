package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.util.Log
import android.view.autofill.AutofillManager
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.AutofillNode
import androidx.compose.ui.autofill.AutofillType
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalAutofill
import androidx.compose.ui.platform.LocalAutofillTree
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import androidx.credentials.exceptions.CreateCredentialCancellationException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import kotlinx.coroutines.CancellationException

private const val TAG = "AuthCredentialHelper"

sealed interface SavedPasswordResult {
    data class Success(val id: String, val password: String) : SavedPasswordResult
    data object Cancelled : SavedPasswordResult
    data object NoCredentials : SavedPasswordResult
    data class Error(val message: String) : SavedPasswordResult
}

object AuthCredentialHelper {

    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 64

    fun sanitizeEmailOrIdentifier(raw: String): String = raw.trim()

    fun sanitizeEmail(raw: String): String = raw.trim().lowercase()

    fun sanitizePassword(raw: String): String = raw.trim()

    fun validateEmail(raw: String): String? {
        val clean = sanitizeEmail(raw)
        if (clean.isEmpty()) {
            return "Ingresa tu correo electrónico."
        }
        val atIndex = clean.indexOf('@')
        val lastAtIndex = clean.lastIndexOf('@')
        if (atIndex <= 0 || atIndex != lastAtIndex || clean.any { it.isWhitespace() }) {
            return "Ingresa un correo electrónico válido (ej. nombre@correo.com)."
        }
        val domain = clean.substring(atIndex + 1)
        val dotIndex = domain.lastIndexOf('.')
        if (domain.length < 3 || dotIndex <= 0 || dotIndex >= domain.length - 1 || domain.startsWith('.') || domain.contains("..")) {
            return "Ingresa un correo electrónico válido (ej. nombre@correo.com)."
        }
        return null
    }

    fun validatePassword(raw: String, fieldLabel: String = "La contraseña"): String? {
        val clean = sanitizePassword(raw)
        return when {
            clean.isEmpty() -> "$fieldLabel es obligatoria."
            clean.length < MIN_PASSWORD_LENGTH ->
                "$fieldLabel debe tener al menos $MIN_PASSWORD_LENGTH caracteres (sin espacios al inicio o final)."
            clean.length > MAX_PASSWORD_LENGTH ->
                "$fieldLabel no puede superar $MAX_PASSWORD_LENGTH caracteres."
            else -> null
        }
    }

    fun validatePasswordConfirmation(passwordRaw: String, confirmRaw: String): String? {
        val cleanPass = sanitizePassword(passwordRaw)
        val cleanConfirm = sanitizePassword(confirmRaw)
        return if (cleanPass != cleanConfirm) {
            "Las contraseñas no coinciden."
        } else {
            null
        }
    }

    fun mapFirebaseAuthError(error: Throwable, fallback: String): String {
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            error is FirebaseAuthUserCollisionException ||
                code == "ERROR_EMAIL_ALREADY_IN_USE" ||
                code == "ERROR_CREDENTIAL_ALREADY_IN_USE" ->
                "Este correo ya tiene una cuenta en VYB. Inicia sesión con tu método anterior (Google, SMS o contraseña) o usa \"¿Olvidaste tu contraseña?\"."

            code == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                "Ya existe una cuenta con ese correo usando otro método de acceso. Inicia sesión con tu método original (Google, SMS o contraseña)."

            error is FirebaseAuthRecentLoginRequiredException ||
                code == "ERROR_REQUIRES_RECENT_LOGIN" ->
                "Por seguridad, tu sesión necesita verificarse de nuevo. Ingresa tu contraseña actual o cierra sesión y vuelve a entrar antes de cambiar la clave."

            error is FirebaseAuthWeakPasswordException ||
                code == "ERROR_WEAK_PASSWORD" ->
                "Elige una contraseña más segura de al menos $MIN_PASSWORD_LENGTH caracteres."

            code == "ERROR_INVALID_EMAIL" ->
                "El formato del correo electrónico no es válido."

            code == "ERROR_WRONG_PASSWORD" ||
                code == "ERROR_INVALID_CREDENTIAL" ||
                error is FirebaseAuthInvalidCredentialsException ->
                "Correo, usuario o contraseña incorrectos. Verifica que no haya espacios adicionales e intenta de nuevo."

            code == "ERROR_USER_NOT_FOUND" ||
                error is FirebaseAuthInvalidUserException ->
                "No existe una cuenta activa con esas credenciales."

            code == "ERROR_USER_DISABLED" ->
                "Esta cuenta está deshabilitada temporalmente."

            code == "ERROR_TOO_MANY_REQUESTS" ->
                "Demasiados intentos seguidos. Espera unos minutos e intenta de nuevo."

            code == "ERROR_OPERATION_NOT_ALLOWED" ->
                "Esta opción de acceso no está habilitada en el servidor. Prueba con Google o con SMS."

            code == "ERROR_NETWORK_REQUEST_FAILED" ->
                "Sin conexión con el servidor. Revisa tu internet e intenta de nuevo."

            else -> error.localizedMessage?.takeIf { it.isNotBlank() } ?: fallback
        }
    }

    fun commitAutofill(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                val manager = context.getSystemService(AutofillManager::class.java)
                manager?.commit()
            }.onFailure { err ->
                Log.w(TAG, "Autofill commit skipped: ${err.javaClass.simpleName}")
            }
        }
    }

    suspend fun savePasswordCredential(
        context: Context,
        id: String,
        password: String
    ): Boolean {
        val cleanId = sanitizeEmailOrIdentifier(id)
        val cleanPassword = sanitizePassword(password)
        if (cleanId.isBlank() || cleanPassword.length < MIN_PASSWORD_LENGTH) {
            return false
        }
        val activityContext = context.findActivityOrNull()
        commitAutofill(activityContext ?: context)
        if (activityContext == null || activityContext.isFinishing || activityContext.isDestroyed) {
            return false
        }
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val request = CreatePasswordRequest(
                id = cleanId,
                password = cleanPassword
            )
            credentialManager.createCredential(
                context = activityContext,
                request = request
            )
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: VirtualMachineError) {
            throw e
        } catch (_: CreateCredentialCancellationException) {
            // User declined the OS "Save password" prompt; auth still succeeded.
            false
        } catch (e: CreateCredentialException) {
            Log.w(TAG, "Credential Manager save skipped (${e.javaClass.simpleName})")
            false
        } catch (t: Throwable) {
            Log.w(TAG, "Unexpected Credential Manager save error (${t.javaClass.simpleName})")
            false
        }
    }

    suspend fun requestSavedPasswordCredential(activity: Activity): SavedPasswordResult {
        if (activity.isFinishing || activity.isDestroyed) {
            return SavedPasswordResult.Cancelled
        }
        return try {
            val credentialManager = CredentialManager.create(activity)
            // Strictly a single option per GetCredentialRequest for Android API 36 compatibility
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(GetPasswordOption())
                .build()
            val response = credentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = response.credential
            if (credential is PasswordCredential) {
                SavedPasswordResult.Success(
                    id = sanitizeEmailOrIdentifier(credential.id),
                    password = sanitizePassword(credential.password)
                )
            } else {
                SavedPasswordResult.Error("No se recibió una credencial de contraseña válida.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: VirtualMachineError) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            SavedPasswordResult.Cancelled
        } catch (_: NoCredentialException) {
            SavedPasswordResult.NoCredentials
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Saved password retrieval skipped (${e.javaClass.simpleName})")
            SavedPasswordResult.NoCredentials
        } catch (t: Throwable) {
            Log.w(TAG, "Saved password retrieval error (${t.javaClass.simpleName})")
            SavedPasswordResult.Error("No se pudieron consultar las contraseñas guardadas.")
        }
    }
}

tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@OptIn(ExperimentalComposeUiApi::class)
fun Modifier.vybAutofill(
    autofillTypes: List<AutofillType>,
    onFill: (String) -> Unit
): Modifier = composed {
    val autofill = LocalAutofill.current
    val autofillTree = LocalAutofillTree.current
    val currentOnFill by rememberUpdatedState(onFill)
    val autofillNode = remember(autofillTypes) {
        AutofillNode(
            autofillTypes = autofillTypes,
            onFill = { value -> currentOnFill(value) }
        )
    }

    DisposableEffect(autofillTree, autofillNode) {
        runCatching { autofillTree += autofillNode }
        onDispose {
            runCatching { autofill?.cancelAutofillForNode(autofillNode) }
        }
    }

    this
        .onGloballyPositioned { coordinates ->
            runCatching {
                val bounds = coordinates.boundsInWindow()
                if (!bounds.isEmpty) {
                    autofillNode.boundingBox = bounds
                }
            }
        }
        .onFocusChanged { focusState ->
            if (autofill != null) {
                runCatching {
                    val box = autofillNode.boundingBox
                    if (focusState.isFocused && box != null && !box.isEmpty) {
                        autofill.requestAutofillForNode(autofillNode)
                    } else if (!focusState.isFocused) {
                        autofill.cancelAutofillForNode(autofillNode)
                    }
                }
            }
        }
}
