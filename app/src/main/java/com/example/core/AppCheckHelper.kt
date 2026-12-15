package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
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

private val appCheckLock = Any()

@Volatile
private var cachedAppContext: Context? = null

@Volatile
private var activeReleaseProvider: ReleaseAppCheckProvider = ReleaseAppCheckProvider.NONE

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
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for Release build.")
                } else {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    )
                    activeReleaseProvider = ReleaseAppCheckProvider.PLAY_INTEGRITY
                    Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed for Release build.")
                }
            }
        }
    } catch (e: VirtualMachineError) {
        throw e
    } catch (t: Throwable) {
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

/**
 * Attempts a one-time runtime switch to the alternate Release App Check provider and forces a
 * token refresh so Firebase AI Logic calls can recover cleanly on physical devices.
 */
suspend fun trySwitchReleaseAppCheckProvider(context: Context? = cachedAppContext): Boolean {
    if (BuildConfig.DEBUG) return false
    val appCtx = context?.applicationContext ?: return false
    val siteKey = resolveRecaptchaSiteKey(appCtx)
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
            Log.e(TAG, "Failed to switch Release App Check provider (${t.javaClass.simpleName})", t)
            return false
        }
    }

    // Best-effort token pre-fetch using the newly installed factory before retrying Gemini AI
    val refreshed = withTimeoutOrNull(TOKEN_REFRESH_TIMEOUT_MS) {
        suspendCancellableCoroutine { cont ->
            try {
                FirebaseAppCheck.getInstance()
                    .getAppCheckToken(true)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.token.isNotBlank())
                    }
                    .addOnFailureListener { err ->
                        Log.w(TAG, "Token refresh after fallback to $nextProvider failed: ${err.message}")
                        if (cont.isActive) cont.resume(false)
                    }
            } catch (t: Throwable) {
                if (t is VirtualMachineError) throw t
                if (cont.isActive) cont.resume(false)
            }
        }
    } ?: false

    Log.d(TAG, "Release App Check fallback ($nextProvider) token pre-fetch ok=$refreshed")
    return true
}

fun resolveRecaptchaSiteKey(context: Context): String? {
    val buildConfigSiteKey = BuildConfig.RECAPTCHA_SITE_KEY.trim().takeIf { it.isNotEmpty() }
    if (buildConfigSiteKey != null) return buildConfigSiteKey
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    return if (resId != 0) {
        context.getString(resId).trim().takeIf { it.isNotEmpty() }
    } else {
        null
    }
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
