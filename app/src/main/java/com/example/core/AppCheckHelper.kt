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
import java.util.UUID

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

/**
 * Configures Firebase App Check for both Debug (emulator + GitHub Actions CI APKs)
 * and Release (reCAPTCHA Enterprise or Play Integrity) builds.
 *
 * Must be called from MainActivity.onCreate() before setContent / ViewModels / Firebase AI calls.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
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
            val siteKey = resolveRecaptchaSiteKey(context)
            if (!siteKey.isNullOrBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed for Release build.")
            } else {
                // Default Release attestation via Play Integrity so Release APKs work cleanly
                // once SHA-256 is registered in Firebase App Check / Play Console.
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                )
                Log.d(TAG, "PlayIntegrityAppCheckProviderFactory installed for Release build.")
            }
        }
    } catch (e: VirtualMachineError) {
        throw e
    } catch (t: Throwable) {
        Log.e(TAG, "Failed to initialize Firebase App Check (${t.javaClass.simpleName})", t)
    }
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
        if (!resolveRecaptchaSiteKey(context).isNullOrBlank()) {
            "Release (reCAPTCHA Enterprise)"
        } else {
            "Release (Play Integrity)"
        }
    }
}
