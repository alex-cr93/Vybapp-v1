package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException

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

    const val GENERIC_INVALID_CREDENTIALS_MESSAGE =
        "Correo, usuario o contraseña incorrectos. Si creaste tu cuenta con Google, entra con Google o usa \"¿Olvidaste tu contraseña?\"."

    const val GENERIC_PASSWORD_RESET_INFO_MESSAGE =
        "Si existe una cuenta con correo asociado a esos datos, enviaremos un enlace para restablecer tu contraseña. Revisa tu bandeja o spam."

    fun mapFirebaseAuthError(error: Throwable, fallback: String): String {
        val code = (error as? FirebaseAuthException)?.errorCode.orEmpty()
        return when {
            error is FirebaseAuthUserCollisionException ||
                code == "ERROR_EMAIL_ALREADY_IN_USE" ||
                code == "ERROR_CREDENTIAL_ALREADY_IN_USE" ->
                "No se pudo completar el registro con ese correo. Si ya tienes cuenta en VYB, inicia sesión con tu método anterior o usa \"¿Olvidaste tu contraseña?\"."

            code == "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL" ->
                "Inicia sesión con el método que usaste originalmente (Google, SMS o contraseña)."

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
                code == "ERROR_USER_NOT_FOUND" ||
                code == "ERROR_USER_DISABLED" ||
                error is FirebaseAuthInvalidCredentialsException ||
                error is FirebaseAuthInvalidUserException ->
                GENERIC_INVALID_CREDENTIALS_MESSAGE

            code == "ERROR_TOO_MANY_REQUESTS" ->
                "Demasiados intentos seguidos. Espera unos minutos e intenta de nuevo."

            code == "ERROR_OPERATION_NOT_ALLOWED" ->
                "Esta opción de acceso no está habilitada en el servidor. Prueba con Google o con SMS."

            code == "ERROR_NETWORK_REQUEST_FAILED" ->
                "Sin conexión con el servidor. Revisa tu internet e intenta de nuevo."

            else -> fallback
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
