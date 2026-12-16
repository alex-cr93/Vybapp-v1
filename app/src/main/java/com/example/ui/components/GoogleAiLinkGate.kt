package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.core.AuthCredentialHelper
import com.example.data.repository.UserRepository
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Checks whether the currently authenticated Firebase user has a Google account linked.
 * Gemini AI features require a linked Google provider.
 */
object GoogleAiAccessHelper {

    fun isGoogleLinked(): Boolean {
        val user = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return false
        return user.providerId == GoogleAuthProvider.PROVIDER_ID ||
            user.providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID }
    }

    tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    sealed class LinkOutcome {
        data object Linked : LinkOutcome()
        data object Cancelled : LinkOutcome()
        data class Failed(val message: String) : LinkOutcome()
    }

    suspend fun launchGoogleLink(activity: Activity): LinkOutcome {
        if (isGoogleLinked()) return LinkOutcome.Linked
        if (activity.isFinishing || activity.isDestroyed) {
            return LinkOutcome.Failed("No se pudo abrir el selector de Google en este momento.")
        }
        val clientId = runCatching { activity.getString(R.string.default_web_client_id) }.getOrNull()
        if (clientId.isNullOrBlank()) {
            return LinkOutcome.Failed("Falta la configuración de Google Sign-In en esta compilación.")
        }
        return try {
            val cm = CredentialManager.create(activity)
            val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val cred = cm.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val res = UserRepository(activity.applicationContext).linkGoogleIdTokenToCurrentUser(idToken)
                if (res.isSuccess) {
                    LinkOutcome.Linked
                } else {
                    LinkOutcome.Failed(
                        res.exceptionOrNull()?.localizedMessage
                            ?: "No se pudo vincular tu cuenta de Google."
                    )
                }
            } else {
                LinkOutcome.Failed("No se recibió una credencial válida de Google.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: GetCredentialCancellationException) {
            LinkOutcome.Cancelled
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            LinkOutcome.Failed(
                AuthCredentialHelper.mapFirebaseAuthError(
                    t,
                    "No se pudo vincular tu cuenta de Google."
                )
            )
        }
    }
}

/**
 * Mandatory Google-link gate for Gemini AI features (Asistente VYB, Tono IA, Resumen IA, Escáner IA).
 * Automatically launches the Credential Manager Google Sign-In selector on first entry when the user
 * does not have a Google account linked yet, then seamlessly continues once linked.
 */
@Composable
fun GoogleAiLinkGateCard(
    featureTitle: String,
    autoLaunchSelector: Boolean = true,
    onLinked: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    customIcon: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLinking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var autoTriggered by remember { mutableStateOf(false) }

    fun triggerGoogleSelector() {
        if (isLinking) return
        val activity = with(GoogleAiAccessHelper) { context.findActivity() }
        if (activity == null) {
            errorMessage = "Abre VYB en pantalla principal para vincular Google."
            return
        }
        scope.launch {
            isLinking = true
            errorMessage = null
            when (val outcome = GoogleAiAccessHelper.launchGoogleLink(activity)) {
                GoogleAiAccessHelper.LinkOutcome.Linked -> {
                    isLinking = false
                    onLinked()
                }
                GoogleAiAccessHelper.LinkOutcome.Cancelled -> {
                    isLinking = false
                }
                is GoogleAiAccessHelper.LinkOutcome.Failed -> {
                    isLinking = false
                    errorMessage = outcome.message
                }
            }
        }
    }

    LaunchedEffect(autoLaunchSelector) {
        if (autoLaunchSelector && !autoTriggered) {
            autoTriggered = true
            triggerGoogleSelector()
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("ai_google_link_gate_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                if (customIcon != null) {
                    customIcon()
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Text(
                text = "Vincula tu cuenta de Google",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Para usar $featureTitle con Gemini IA, vincula tu cuenta de Google a tu perfil actual de VYB. Tus chats y datos se mantienen intactos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = { triggerGoogleSelector() },
                enabled = !isLinking,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ai_link_google_button")
            ) {
                if (isLinking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text("Abriendo Google...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Vincular cuenta de Google",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            TextButton(
                onClick = onDismiss,
                enabled = !isLinking,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_link_google_dismiss_button")
            ) {
                Text("Ahora no")
            }
        }
    }
}
