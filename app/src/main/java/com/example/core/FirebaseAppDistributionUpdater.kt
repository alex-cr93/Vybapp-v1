package com.example.core

import android.util.Log
import com.google.firebase.appdistribution.FirebaseAppDistribution
import com.google.firebase.appdistribution.FirebaseAppDistributionException
import com.google.firebase.appdistribution.UpdateStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "VybAppDistribution"

sealed interface AppDistributionCheckState {
    data object Idle : AppDistributionCheckState
    data object Checking : AppDistributionCheckState
    data class Downloading(val progressPercent: Int) : AppDistributionCheckState
    data class Feedback(val message: String, val isError: Boolean = false) : AppDistributionCheckState
}

/**
 * Coordinates in-app release checks and installation via Firebase App Distribution
 * (`FirebaseAppDistribution.getInstance().updateIfNewReleaseAvailable()`).
 */
class FirebaseAppDistributionUpdater {

    private val _state = MutableStateFlow<AppDistributionCheckState>(AppDistributionCheckState.Idle)
    val state: StateFlow<AppDistributionCheckState> = _state.asStateFlow()

    fun consumeFeedback() {
        if (_state.value is AppDistributionCheckState.Feedback) {
            _state.value = AppDistributionCheckState.Idle
        }
    }

    fun checkForUpdates() {
        val current = _state.value
        if (current is AppDistributionCheckState.Checking ||
            current is AppDistributionCheckState.Downloading
        ) {
            return
        }

        _state.value = AppDistributionCheckState.Checking

        val appDistribution = try {
            FirebaseAppDistribution.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseAppDistribution unavailable (${e.javaClass.simpleName})")
            _state.value = AppDistributionCheckState.Feedback(
                message = "No se pudo inicializar Firebase App Distribution en este momento.",
                isError = true
            )
            return
        }

        var sawDownload = false
        var sawNotAvailable = false
        var sawRedirected = false
        var sawCanceled = false

        try {
            appDistribution.updateIfNewReleaseAvailable()
                .addOnProgressListener { progress ->
                    when (progress.updateStatus) {
                        UpdateStatus.DOWNLOADING -> {
                            sawDownload = true
                            val total = progress.apkFileTotalBytes
                            val downloaded = progress.apkBytesDownloaded
                            val pct = if (total > 0L) {
                                ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                            } else {
                                0
                            }
                            _state.value = AppDistributionCheckState.Downloading(pct)
                        }
                        UpdateStatus.DOWNLOADED -> {
                            sawDownload = true
                            _state.value = AppDistributionCheckState.Downloading(100)
                        }
                        UpdateStatus.NEW_RELEASE_NOT_AVAILABLE -> {
                            sawNotAvailable = true
                        }
                        UpdateStatus.REDIRECTED_TO_PLAY -> {
                            sawRedirected = true
                        }
                        UpdateStatus.UPDATE_CANCELED -> {
                            sawCanceled = true
                        }
                        else -> Unit
                    }
                }
                .addOnSuccessListener {
                    val feedback = resolveSuccessFeedback(
                        sawDownload = sawDownload,
                        sawNotAvailable = sawNotAvailable,
                        sawRedirected = sawRedirected,
                        sawCanceled = sawCanceled
                    )
                    _state.value = feedback
                }
                .addOnFailureListener { error ->
                    val status = (error as? FirebaseAppDistributionException)?.errorCode
                    Log.w(TAG, "App Distribution check failed: status=$status (${error.javaClass.simpleName})")
                    _state.value = mapFailureToFeedback(status)
                }
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected App Distribution invocation error (${e.javaClass.simpleName})")
            _state.value = AppDistributionCheckState.Feedback(
                message = "No se pudo comprobar actualizaciones en este momento.",
                isError = true
            )
        }
    }

    companion object {
        fun resolveSuccessFeedback(
            sawDownload: Boolean,
            sawNotAvailable: Boolean,
            sawRedirected: Boolean,
            sawCanceled: Boolean
        ): AppDistributionCheckState.Feedback {
            return when {
                sawNotAvailable -> AppDistributionCheckState.Feedback(
                    message = "VYB ya está en su versión más reciente.",
                    isError = false
                )
                sawDownload -> AppDistributionCheckState.Feedback(
                    message = "Actualización descargada. Completa la instalación en pantalla.",
                    isError = false
                )
                sawRedirected -> AppDistributionCheckState.Feedback(
                    message = "Redirigiendo para completar la actualización.",
                    isError = false
                )
                sawCanceled -> AppDistributionCheckState.Feedback(
                    message = "Actualización cancelada.",
                    isError = false
                )
                else -> AppDistributionCheckState.Feedback(
                    message = "VYB ya está en su versión más reciente.",
                    isError = false
                )
            }
        }

        fun mapFailureToFeedback(
            status: FirebaseAppDistributionException.Status?
        ): AppDistributionCheckState.Feedback {
            return when (status) {
                FirebaseAppDistributionException.Status.UPDATE_NOT_AVAILABLE ->
                    AppDistributionCheckState.Feedback(
                        message = "VYB ya está en su versión más reciente.",
                        isError = false
                    )
                FirebaseAppDistributionException.Status.AUTHENTICATION_CANCELED ->
                    AppDistributionCheckState.Feedback(
                        message = "Inicio de sesión de tester cancelado.",
                        isError = false
                    )
                FirebaseAppDistributionException.Status.AUTHENTICATION_FAILURE ->
                    AppDistributionCheckState.Feedback(
                        message = "No se pudo autenticar tu cuenta de tester en Firebase App Distribution.",
                        isError = true
                    )
                FirebaseAppDistributionException.Status.NETWORK_FAILURE ->
                    AppDistributionCheckState.Feedback(
                        message = "Sin conexión. Verifica tu internet e intenta nuevamente.",
                        isError = true
                    )
                FirebaseAppDistributionException.Status.DOWNLOAD_FAILURE ->
                    AppDistributionCheckState.Feedback(
                        message = "No se pudo descargar la nueva versión. Intenta de nuevo.",
                        isError = true
                    )
                FirebaseAppDistributionException.Status.INSTALLATION_CANCELED ->
                    AppDistributionCheckState.Feedback(
                        message = "Instalación cancelada.",
                        isError = false
                    )
                FirebaseAppDistributionException.Status.INSTALLATION_FAILURE ->
                    AppDistributionCheckState.Feedback(
                        message = "No se pudo completar la instalación de la nueva versión.",
                        isError = true
                    )
                FirebaseAppDistributionException.Status.NOT_IMPLEMENTED ->
                    AppDistributionCheckState.Feedback(
                        message = "Firebase App Distribution no está activo en esta compilación.",
                        isError = true
                    )
                FirebaseAppDistributionException.Status.HOST_ACTIVITY_INTERRUPTED ->
                    AppDistributionCheckState.Feedback(
                        message = "La verificación fue interrumpida. Intenta nuevamente.",
                        isError = false
                    )
                FirebaseAppDistributionException.Status.API_DISABLED ->
                    AppDistributionCheckState.Feedback(
                        message = "La API de Firebase App Distribution no está habilitada para este proyecto.",
                        isError = true
                    )
                FirebaseAppDistributionException.Status.UNKNOWN, null ->
                    AppDistributionCheckState.Feedback(
                        message = "No se pudo verificar actualizaciones en este momento.",
                        isError = true
                    )
            }
        }
    }
}
