package com.example.core

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.runtime.Immutable

enum class AppLockTimeoutOption(val seconds: Long, val label: String) {
    IMMEDIATE(0L, "Inmediato"),
    ONE_MINUTE(60L, "1 minuto"),
    FIVE_MINUTES(300L, "5 minutos"),
    FIFTEEN_MINUTES(900L, "15 minutos");

    companion object {
        fun fromSeconds(seconds: Long): AppLockTimeoutOption =
            entries.firstOrNull { it.seconds == seconds } ?: IMMEDIATE
    }
}

@Immutable
data class SecurityCheckItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val passed: Boolean
)

@Immutable
data class SecurityHealthReport(
    val scorePercent: Int,
    val levelLabel: String,
    val checks: List<SecurityCheckItem>
)

object VybSecurityManager {

    const val MAX_FREE_PIN_ATTEMPTS = 5

    /**
     * Exponential brute-force lockout delay after failed PIN attempts.
     */
    fun computeLockoutDurationMs(failedAttempts: Int): Long = when {
        failedAttempts < MAX_FREE_PIN_ATTEMPTS -> 0L
        failedAttempts <= 6 -> 30_000L
        failedAttempts <= 8 -> 60_000L
        else -> 300_000L
    }

    /**
     * Evaluates whether the app should re-lock when returning from background.
     */
    fun shouldLockOnResume(
        appLockEnabled: Boolean,
        hasConfiguredPin: Boolean,
        lastBackgroundAtMs: Long,
        timeoutSec: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (!appLockEnabled || !hasConfiguredPin) return false
        if (lastBackgroundAtMs <= 0L) return true
        val elapsedMs = (nowMs - lastBackgroundAtMs).coerceAtLeast(0L)
        return elapsedMs >= timeoutSec.coerceAtLeast(0L) * 1000L
    }

    /**
     * Computes a transparent user-facing Security Health score for the VYB Security Center.
     */
    fun evaluateSecurityHealth(
        appLockEnabled: Boolean,
        screenshotProtectionEnabled: Boolean,
        hideNotificationPreviews: Boolean,
        isAccountVerified: Boolean,
        isAppCheckActive: Boolean
    ): SecurityHealthReport {
        val checks = listOf(
            SecurityCheckItem(
                id = "app_lock",
                title = "Bloqueo con PIN / Biometría",
                subtitle = if (appLockEnabled) "Activo para proteger el acceso a VYB" else "Activa un PIN o huella para bloquear tu app",
                passed = appLockEnabled
            ),
            SecurityCheckItem(
                id = "screenshot_shield",
                title = "Protección anti-capturas",
                subtitle = if (screenshotProtectionEnabled) "Bloquea capturas, grabaciones y vista previa en recientes" else "Permite capturas de pantalla actualmente",
                passed = screenshotProtectionEnabled
            ),
            SecurityCheckItem(
                id = "private_notifs",
                title = "Notificaciones privadas",
                subtitle = if (hideNotificationPreviews) "Oculta remitentes y textos en pantalla bloqueada" else "Muestra vista previa del mensaje en alertas",
                passed = hideNotificationPreviews
            ),
            SecurityCheckItem(
                id = "verified_account",
                title = "Cuenta verificada",
                subtitle = if (isAccountVerified) "Identidad confirmada para recuperación segura" else "Verifica tu correo o cuenta Google",
                passed = isAccountVerified
            ),
            SecurityCheckItem(
                id = "app_check",
                title = "Integridad del dispositivo (App Check)",
                subtitle = if (isAppCheckActive) "Atestación de plataforma y transporte HTTPS activos" else "Protección de transporte HTTPS activa",
                passed = isAppCheckActive
            )
        )
        val passedCount = checks.count { it.passed }
        val percent = ((passedCount * 100) / checks.size).coerceIn(0, 100)
        val label = when {
            percent >= 90 -> "Protección Máxima"
            percent >= 65 -> "Protección Alta"
            percent >= 40 -> "Protección Media"
            else -> "Refuerza tu seguridad"
        }
        return SecurityHealthReport(
            scorePercent = percent,
            levelLabel = label,
            checks = checks
        )
    }

    /**
     * Checks if native Android biometric hardware is available and enrolled (API 28+).
     */
    fun canUseNativeBiometrics(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val bm = context.getSystemService(BiometricManager::class.java)
                val status = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    bm?.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK)
                } else {
                    @Suppress("DEPRECATION")
                    bm?.canAuthenticate()
                }
                status == BiometricManager.BIOMETRIC_SUCCESS
            } else {
                context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
            }
        }.getOrDefault(false)
    }

    /**
     * Launches Android's native BiometricPrompt (API 28+) with zero third-party dependency overhead.
     */
    fun promptBiometricUnlock(
        activity: Activity?,
        title: String = "Desbloquear VYB",
        subtitle: String = "Confirma tu identidad para acceder a tus conversaciones",
        onAuthenticated: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Usa tu PIN de VYB para desbloquear.")
            return
        }
        runCatching {
            val executor = activity.mainExecutor
            val cancelSignal = CancellationSignal()
            val prompt = BiometricPrompt.Builder(activity)
                .setTitle(title)
                .setSubtitle(subtitle)
                .setNegativeButton("Usar PIN", executor) { _, _ ->
                    // User prefers PIN entry; leave lock screen visible
                }
                .build()
            prompt.authenticate(
                cancelSignal,
                executor,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                        onAuthenticated()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                        val isNegativeButton = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            errorCode == BiometricPrompt.BIOMETRIC_ERROR_NEGATIVE_BUTTON
                        if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED && !isNegativeButton) {
                            onError(errString?.toString().orEmpty().ifBlank { "No se pudo verificar tu biometría." })
                        }
                    }

                    override fun onAuthenticationFailed() {
                        onError("Huella o rostro no reconocido. Intenta de nuevo o usa tu PIN.")
                    }
                }
            )
        }.onFailure {
            onError("Biometría no disponible en este dispositivo. Usa tu PIN.")
        }
    }
}
