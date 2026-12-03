package com.example.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import java.security.MessageDigest

@Immutable
data class BuildHealthSnapshot(
    val versionName: String,
    val versionCode: Int,
    val buildType: String,
    val packageName: String,
    val signingSha1: String,
    val firebaseReady: Boolean,
    val mapsConfigured: Boolean,
    val appCheckConfigured: Boolean
)

/**
 * Inspects runtime signing certificate SHA-1 and Firebase/Maps configuration health
 * without exposing any secret keys or tokens. Useful when verifying GitHub Actions
 * APKs against Firebase Console OAuth / App Check fingerprints.
 */
object BuildDiagnosticsHelper {

    fun formatSha1ColonHex(digestBytes: ByteArray): String {
        if (digestBytes.isEmpty()) return ""
        return digestBytes.joinToString(":") { byte ->
            "%02X".format(byte.toInt() and 0xFF)
        }
    }

    fun normalizeSha1Hex(sha1: String): String {
        return sha1.replace(":", "").trim().lowercase()
    }

    fun computeSha1ColonHex(certBytes: ByteArray): String {
        if (certBytes.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        return formatSha1ColonHex(digest)
    }

    @Suppress("DEPRECATION")
    fun getInstalledSigningSha1(context: Context): String {
        return runCatching {
            val pm = context.packageManager
            val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val pkgInfo = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES
                )
                val signingInfo = pkgInfo.signingInfo
                val signers = if (signingInfo == null) {
                    null
                } else if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
                signers?.firstOrNull()?.toByteArray()
            } else {
                val pkgInfo = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES
                )
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            }
            if (certBytes == null || certBytes.isEmpty()) {
                "No disponible"
            } else {
                computeSha1ColonHex(certBytes)
            }
        }.getOrDefault("No disponible")
    }

    fun getHealthSummary(context: Context): BuildHealthSnapshot {
        val firebaseReady = runCatching {
            FirebaseApp.getApps(context).isNotEmpty()
        }.getOrDefault(false)
        val mapsConfigured = runCatching {
            MapsConfigHelper.hasValidMapsApiKey(context)
        }.getOrDefault(false)
        val appCheckConfigured = !BuildConfig.DEBUG ||
            BuildConfig.FIREBASE_APPCHECK_DEBUG_TOKEN.isNotBlank()

        return BuildHealthSnapshot(
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            buildType = if (BuildConfig.DEBUG) "Debug" else "Release",
            packageName = context.packageName,
            signingSha1 = getInstalledSigningSha1(context),
            firebaseReady = firebaseReady,
            mapsConfigured = mapsConfigured,
            appCheckConfigured = appCheckConfigured
        )
    }
}
