package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.coroutines.resume

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val TOKEN_REFRESH_TIMEOUT_MS = 8_000L

enum class ReleaseAppCheckProvider {
    NONE,
    RECAPTCHA,
    PLAY_INTEGRITY
}

@Immutable
data class AppCheckDiagnosticsSnapshot(
    val buildMode: String,
    val firebaseProjectId: String,
    val packageName: String,
    val installedSha256: String,
    val recaptchaKeySource: String,
    val recaptchaKeyPrefix: String,
    val activeProviderLabel: String,
    val lastRecaptchaResult: String,
    val lastPlayIntegrityResult: String,
    val lastAiErrorRaw: String
) {
    fun toShareableReport(): String = buildString {
        appendLine("VYB · Diagnóstico de IA y App Check")
        appendLine("Compilación: $buildMode (v${BuildConfig.VERSION_NAME} / ${BuildConfig.VERSION_CODE})")
        appendLine("Paquete: $packageName")
        appendLine("Proyecto Firebase: $firebaseProjectId")
        appendLine("Proveedor activo: $activeProviderLabel")
        appendLine("Clave reCAPTCHA: $recaptchaKeySource ($recaptchaKeyPrefix)")
        appendLine("Estado reCAPTCHA Enterprise: $lastRecaptchaResult")
        appendLine("Estado Play Integrity: $lastPlayIntegrityResult")
        appendLine("SHA-256 instalado: $installedSha256")
        if (lastAiErrorRaw.isNotBlank()) {
            appendLine("Último error Firebase: $lastAiErrorRaw")
        }
    }.trim()
}

@Immutable
data class AppCheckProbeResult(
    val success: Boolean,
    val summary: String,
    val snapshot: AppCheckDiagnosticsSnapshot
)

private val appCheckLock = Any()

@Volatile
private var cachedAppContext: Context? = null

@Volatile
private var activeReleaseProvider: ReleaseAppCheckProvider = ReleaseAppCheckProvider.NONE

@Volatile
private var lastRecaptchaStatus: String = "Sin probar aún"

@Volatile
private var lastPlayIntegrityStatus: String = "Sin probar aún"

@Volatile
private var lastAiErrorRaw: String = ""

internal fun maskSiteKeyPrefix(key: String?): String {
    val clean = key?.trim().orEmpty()
    if (clean.isEmpty()) return "Ninguna"
    val visible = clean.take(8)
    return if (clean.length > 8) "$visible..." else visible
}

fun recordAiFailureDiagnostic(rawError: String) {
    val sanitized = rawError.trim().replace('\n', ' ').take(320)
    if (sanitized.isNotEmpty()) {
        lastAiErrorRaw = sanitized
    }
}

fun recordAiSuccessDiagnostic() {
    lastAiErrorRaw = ""
    if (!BuildConfig.DEBUG) {
        when (activeReleaseProvider) {
            ReleaseAppCheckProvider.RECAPTCHA -> lastRecaptchaStatus = "OK (solicitud IA aceptada)"
            ReleaseAppCheckProvider.PLAY_INTEGRITY -> lastPlayIntegrityStatus = "OK (solicitud IA aceptada)"
            ReleaseAppCheckProvider.NONE -> Unit
        }
    }
}

/**
 * Configures Firebase App Check for both Debug (emulator + GitHub Actions CI APKs)
 * and Release (reCAPTCHA Enterprise with automatic Play Integrity fallback) builds.
 *
 * Must be called from MainActivity.onCreate() before setContent / ViewModels / Firebase AI calls.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    cachedAppContext = context.applicationContext
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val intentToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)?.trim()?.takeIf { it.isNotEmpty() }
            val secretToken = BuildConfig.FIREBASE_APPCHECK_DEBUG_TOKEN.trim().takeIf { it.isNotEmpty() }
            val debugToken = intentToken ?: secretToken

            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )

            if (!debugToken.isNullOrEmpty()) {
                // CRITICAL: synchronous commit() before DebugAppCheckProviderFactory initializes
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(
                    TAG,
                    if (intentToken != null) {
                        "App Check debug secret configured from launch Intent."
                    } else {
                        "App Check debug secret configured from BuildConfig (GitHub Secret / .env)."
                    }
                )
            } else {
                // Ensure a deterministic device-local UUID exists so Diagnostics can display it
                // for 1-tap registration in Firebase Console -> App Check -> Debug tokens.
                val existingLocal = prefs.getString(DEBUG_SECRET_KEY, null)?.trim()
                if (existingLocal.isNullOrEmpty()) {
                    val generated = UUID.randomUUID().toString()
                    prefs.edit().putString(DEBUG_SECRET_KEY, generated).commit()
                    Log.w(
                        TAG,
                        "Generated local App Check debug token (add to Firebase Console & GitHub Secret FIREBASE_APPCHECK_DEBUG_TOKEN)."
                    )
                } else {
                    Log.w(
                        TAG,
                        "Using persisted local App Check debug token; ensure it is registered in Firebase Console."
                    )
                }
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            synchronized(appCheckLock) {
                if (activeReleaseProvider != ReleaseAppCheckProvider.NONE) {
                    return
                }
                val siteKey = resolveRecaptchaSiteKey(context)
                if (!siteKey.isNullOrBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    activeReleaseProvider = ReleaseAppCheckProvider.RECAPTCHA
                    lastRecaptchaStatus = "Instalado (primario, pendiente de token)"
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for Release build.")
                } else {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    )
                    activeReleaseProvider = ReleaseAppCheckProvider.PLAY_INTEGRITY
                    lastRecaptchaStatus = "Omitido (sin site key)"
                    lastPlayIntegrityStatus = "Instalado (primario, pendiente de token)"
                    Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed for Release build.")
                }
            }
        }
    } catch (e: VirtualMachineError) {
        throw e
    } catch (t: Throwable) {
        recordAiFailureDiagnostic("Init App Check (${t.javaClass.simpleName}): ${t.message.orEmpty()}")
        Log.e(TAG, "Failed to initialize Firebase App Check (${t.javaClass.simpleName})", t)
    }
}

/**
 * Pure decision helper for switching between Release attestation providers when the primary
 * provider fails on a real device (for example, reCAPTCHA Enterprise vs Play Integrity depending
 * on how the Release APK was signed and registered in Firebase Console).
 */
internal fun nextReleaseAppCheckProvider(
    current: ReleaseAppCheckProvider,
    hasRecaptchaSiteKey: Boolean
): ReleaseAppCheckProvider? {
    return when (current) {
        ReleaseAppCheckProvider.RECAPTCHA -> ReleaseAppCheckProvider.PLAY_INTEGRITY
        ReleaseAppCheckProvider.PLAY_INTEGRITY -> if (hasRecaptchaSiteKey) ReleaseAppCheckProvider.RECAPTCHA else null
        ReleaseAppCheckProvider.NONE -> if (hasRecaptchaSiteKey) {
            ReleaseAppCheckProvider.RECAPTCHA
        } else {
            ReleaseAppCheckProvider.PLAY_INTEGRITY
        }
    }
}

private suspend fun fetchFreshAppCheckTokenStatus(): Pair<Boolean, String> {
    return withTimeoutOrNull(TOKEN_REFRESH_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            try {
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(true)
                    .addOnSuccessListener { result ->
                        val ok = result.token.isNotBlank()
                        val status = if (ok) {
                            "OK (token emitido)"
                        } else {
                            "Error: Firebase devolvió token vacío"
                        }
                        if (cont.isActive) cont.resume(ok to status)
                    }
                    .addOnFailureListener { err ->
                        val detail = buildString {
                            append(err.javaClass.simpleName)
                            val msg = err.message?.trim().orEmpty()
                            if (msg.isNotEmpty()) append(": ").append(msg)
                        }.take(220)
                        if (cont.isActive) cont.resume(false to "Error ($detail)")
                    }
            } catch (t: Throwable) {
                if (t is VirtualMachineError) throw t
                val detail = "${t.javaClass.simpleName}: ${t.message.orEmpty()}".take(220)
                if (cont.isActive) cont.resume(false to "Error ($detail)")
            }
        }
    } ?: (false to "Tiempo agotado al solicitar token (${TOKEN_REFRESH_TIMEOUT_MS / 1000}s)")
}

private fun updateProviderStatus(provider: ReleaseAppCheckProvider, status: String) {
    when (provider) {
        ReleaseAppCheckProvider.RECAPTCHA -> lastRecaptchaStatus = status
        ReleaseAppCheckProvider.PLAY_INTEGRITY -> lastPlayIntegrityStatus = status
        ReleaseAppCheckProvider.NONE -> Unit
    }
}

/**
 * Attempts a one-time runtime switch to the alternate Release App Check provider and forces a
 * token refresh so Firebase AI Logic calls can recover cleanly on physical devices.
 */
suspend fun trySwitchReleaseAppCheckProvider(context: Context? = cachedAppContext): Boolean {
    if (BuildConfig.DEBUG) return false
    val appCtx = context?.applicationContext ?: return false
    val siteKey = resolveRecaptchaSiteKey(appCtx)
    val previousProvider = activeReleaseProvider
    val nextProvider = synchronized(appCheckLock) {
        val candidate = nextReleaseAppCheckProvider(
            current = activeReleaseProvider,
            hasRecaptchaSiteKey = !siteKey.isNullOrBlank()
        ) ?: return false

        try {
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            when (candidate) {
                ReleaseAppCheckProvider.PLAY_INTEGRITY -> {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    )
                    activeReleaseProvider = ReleaseAppCheckProvider.PLAY_INTEGRITY
                    Log.w(TAG, "Switched Release App Check provider fallback to PlayIntegrityAppCheckProviderFactory.")
                }
                ReleaseAppCheckProvider.RECAPTCHA -> {
                    val key = siteKey ?: return false
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(key)
                    )
                    activeReleaseProvider = ReleaseAppCheckProvider.RECAPTCHA
                    Log.w(TAG, "Switched Release App Check provider fallback to RecaptchaAppCheckProviderFactory.")
                }
                ReleaseAppCheckProvider.NONE -> return false
            }
            candidate
        } catch (e: VirtualMachineError) {
            throw e
        } catch (t: Throwable) {
            val detail = "Error al cambiar proveedor (${t.javaClass.simpleName}): ${t.message.orEmpty()}"
            updateProviderStatus(candidate, detail.take(220))
            Log.e(TAG, "Failed to switch Release App Check provider (${t.javaClass.simpleName})", t)
            return false
        }
    }

    if (previousProvider != ReleaseAppCheckProvider.NONE && lastAiErrorRaw.isNotBlank()) {
        updateProviderStatus(previousProvider, "Rechazado: ${lastAiErrorRaw.take(180)}")
    }

    val (refreshed, statusText) = fetchFreshAppCheckTokenStatus()
    updateProviderStatus(nextProvider, statusText)
    if (!refreshed) {
        recordAiFailureDiagnostic("$nextProvider -> $statusText")
    }
    Log.d(TAG, "Release App Check fallback ($nextProvider) token pre-fetch ok=$refreshed ($statusText)")
    return true
}

/**
 * Runs a live App Check token check directly against Firebase on the current device.
 * On Release builds, if the active provider fails, it also tests the alternate Release provider
 * so diagnostics show the exact Firebase response for both reCAPTCHA Enterprise and Play Integrity.
 */
suspend fun runLiveAppCheckProbe(context: Context): AppCheckProbeResult {
    val appCtx = context.applicationContext
    cachedAppContext = appCtx
    runCatching {
        if (FirebaseApp.getApps(appCtx).isEmpty()) {
            FirebaseApp.initializeApp(appCtx)
        }
    }

    if (BuildConfig.DEBUG) {
        val (ok, status) = fetchFreshAppCheckTokenStatus()
        if (!ok) {
            recordAiFailureDiagnostic("Debug App Check -> $status")
        } else {
            lastAiErrorRaw = ""
        }
        val snapshot = getAppCheckDiagnostics(appCtx)
        val summary = if (ok) {
            "App Check Debug verificó el token correctamente."
        } else {
            "App Check Debug falló: $status"
        }
        return AppCheckProbeResult(success = ok, summary = summary, snapshot = snapshot)
    }

    if (activeReleaseProvider == ReleaseAppCheckProvider.NONE) {
        configureAppCheck(appCtx, null)
    }

    val firstProvider = activeReleaseProvider
    val (firstOk, firstStatus) = fetchFreshAppCheckTokenStatus()
    updateProviderStatus(firstProvider, firstStatus)
    if (firstOk) {
        lastAiErrorRaw = ""
        val snapshot = getAppCheckDiagnostics(appCtx)
        return AppCheckProbeResult(
            success = true,
            summary = "App Check verificado con ${describeAppCheckMode(appCtx)}.",
            snapshot = snapshot
        )
    }

    recordAiFailureDiagnostic("$firstProvider -> $firstStatus")
    val switched = trySwitchReleaseAppCheckProvider(appCtx)
    val secondOk = if (switched) {
        val activeAfterSwitch = activeReleaseProvider
        val secondStatus = when (activeAfterSwitch) {
            ReleaseAppCheckProvider.RECAPTCHA -> lastRecaptchaStatus
            ReleaseAppCheckProvider.PLAY_INTEGRITY -> lastPlayIntegrityStatus
            ReleaseAppCheckProvider.NONE -> ""
        }
        secondStatus.startsWith("OK")
    } else {
        false
    }

    val snapshot = getAppCheckDiagnostics(appCtx)
    val summary = if (secondOk) {
        "App Check recuperado usando ${describeAppCheckMode(appCtx)}."
    } else {
        "App Check no pudo emitir un token válido. Revisa Firebase Console → App Check → Apps (proyecto ${snapshot.firebaseProjectId})."
    }
    return AppCheckProbeResult(success = secondOk, summary = summary, snapshot = snapshot)
}

fun resolveRecaptchaSiteKeyInfo(context: Context): Pair<String?, String> {
    val buildConfigSiteKey = BuildConfig.RECAPTCHA_SITE_KEY.trim().takeIf { it.isNotEmpty() }
    if (buildConfigSiteKey != null) {
        return buildConfigSiteKey to "GitHub Secret (RECAPTCHA_SITE_KEY)"
    }
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId != 0) {
        val resKey = context.getString(resId).trim().takeIf { it.isNotEmpty() }
        if (resKey != null) {
            return resKey to "Configuración integrada"
        }
    }
    return null to "No configurada"
}

fun resolveRecaptchaSiteKey(context: Context): String? = resolveRecaptchaSiteKeyInfo(context).first

fun getAppCheckDiagnostics(context: Context): AppCheckDiagnosticsSnapshot {
    val appCtx = context.applicationContext
    val projectId = runCatching {
        if (FirebaseApp.getApps(appCtx).isEmpty()) {
            FirebaseApp.initializeApp(appCtx)
        }
        FirebaseApp.getInstance().options.projectId?.trim()?.takeIf { it.isNotEmpty() }
    }.getOrNull() ?: "No inicializado"

    val (siteKey, keySource) = resolveRecaptchaSiteKeyInfo(appCtx)
    val installedSha256 = BuildDiagnosticsHelper.getInstalledSigningSha256(appCtx)

    return AppCheckDiagnosticsSnapshot(
        buildMode = if (BuildConfig.DEBUG) "Debug" else "Release",
        firebaseProjectId = projectId,
        packageName = appCtx.packageName,
        installedSha256 = installedSha256,
        recaptchaKeySource = keySource,
        recaptchaKeyPrefix = maskSiteKeyPrefix(siteKey),
        activeProviderLabel = describeAppCheckMode(appCtx),
        lastRecaptchaResult = if (BuildConfig.DEBUG) "N/A (modo Debug)" else lastRecaptchaStatus,
        lastPlayIntegrityResult = if (BuildConfig.DEBUG) "N/A (modo Debug)" else lastPlayIntegrityStatus,
        lastAiErrorRaw = lastAiErrorRaw
    )
}

/**
 * Returns the active Debug App Check token stored on this device (Debug builds only),
 * allowing developers to copy and register it in Firebase Console or GitHub Secrets.
 */
fun getActiveDebugAppCheckToken(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    return runCatching {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.trim()?.takeIf { it.isNotEmpty() }
            ?: BuildConfig.FIREBASE_APPCHECK_DEBUG_TOKEN.trim().takeIf { it.isNotEmpty() }
    }.getOrNull()
}

fun describeAppCheckMode(context: Context): String {
    return if (BuildConfig.DEBUG) {
        if (BuildConfig.FIREBASE_APPCHECK_DEBUG_TOKEN.isNotBlank()) {
            "Debug (Token CI inyectado)"
        } else {
            "Debug (Token local del dispositivo)"
        }
    } else {
        when (activeReleaseProvider) {
            ReleaseAppCheckProvider.RECAPTCHA -> "Release (reCAPTCHA Enterprise)"
            ReleaseAppCheckProvider.PLAY_INTEGRITY -> "Release (Play Integrity)"
            ReleaseAppCheckProvider.NONE -> {
                if (!resolveRecaptchaSiteKey(context).isNullOrBlank()) {
                    "Release (reCAPTCHA Enterprise)"
                } else {
                    "Release (Play Integrity)"
                }
            }
        }
    }
}
