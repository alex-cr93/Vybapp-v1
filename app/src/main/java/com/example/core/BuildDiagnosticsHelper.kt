package com.example.core

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import java.io.File
import java.security.MessageDigest

@Immutable
data class BuildHealthSnapshot(
    val versionName: String,
    val versionCode: Int,
    val buildType: String,
    val packageName: String,
    val signingSha1: String,
    val signingSha256: String = "",
    val firebaseReady: Boolean,
    val mapsConfigured: Boolean,
    val appCheckConfigured: Boolean
)

@Immutable
data class ApkArchiveInspection(
    val packageName: String,
    val versionCode: Long,
    val signingSha1: String,
    val signingSha256: String
)

sealed interface ApkCompatibilityResult {
    data object Compatible : ApkCompatibilityResult
    data class PackageMismatch(
        val installedPackage: String,
        val candidatePackage: String
    ) : ApkCompatibilityResult
    data class SignatureMismatch(
        val installedSha1: String,
        val candidateSha1: String
    ) : ApkCompatibilityResult
    data class VersionDowngrade(
        val installedVersionCode: Long,
        val candidateVersionCode: Long
    ) : ApkCompatibilityResult
}

/**
 * Inspects runtime signing certificate SHA-1 / SHA-256, verifies downloaded update APK
 * signature compatibility prior to PackageInstaller handoff, and reports Firebase/Maps/App Check
 * health without exposing any secret keys or tokens.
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

    fun computeSha256ColonHex(certBytes: ByteArray): String {
        if (certBytes.isEmpty()) return ""
        val digest = MessageDigest.getInstance("SHA-256").digest(certBytes)
        return formatSha1ColonHex(digest)
    }

    @Suppress("DEPRECATION")
    private fun extractFirstSignerCertBytes(pkgInfo: PackageInfo?): ByteArray? {
        if (pkgInfo == null) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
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
            pkgInfo.signatures?.firstOrNull()?.toByteArray()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractVersionCode(pkgInfo: PackageInfo): Long {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pkgInfo.longVersionCode
        } else {
            pkgInfo.versionCode.toLong()
        }
    }

    @Suppress("DEPRECATION")
    private fun getInstalledSignerCertBytes(context: Context): ByteArray? {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val pkgInfo = pm.getPackageInfo(context.packageName, flags)
            extractFirstSignerCertBytes(pkgInfo)
        }.getOrNull()
    }

    fun getInstalledSigningSha1(context: Context): String {
        val certBytes = getInstalledSignerCertBytes(context)
        return if (certBytes == null || certBytes.isEmpty()) {
            "No disponible"
        } else {
            computeSha1ColonHex(certBytes)
        }
    }

    fun getInstalledSigningSha256(context: Context): String {
        val certBytes = getInstalledSignerCertBytes(context)
        return if (certBytes == null || certBytes.isEmpty()) {
            "No disponible"
        } else {
            computeSha256ColonHex(certBytes)
        }
    }

    @Suppress("DEPRECATION")
    fun inspectApkArchive(context: Context, apkFile: File): ApkArchiveInspection? {
        if (!apkFile.exists() || !apkFile.isFile || apkFile.length() <= 0L) return null
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return null
            val certBytes = extractFirstSignerCertBytes(archiveInfo) ?: return null
            if (certBytes.isEmpty()) return null
            ApkArchiveInspection(
                packageName = archiveInfo.packageName.orEmpty(),
                versionCode = extractVersionCode(archiveInfo),
                signingSha1 = computeSha1ColonHex(certBytes),
                signingSha256 = computeSha256ColonHex(certBytes)
            )
        }.getOrNull()
    }

    fun evaluateUpdateCompatibility(
        installedPackageName: String,
        installedVersionCode: Long,
        installedSha1: String,
        candidate: ApkArchiveInspection
    ): ApkCompatibilityResult {
        if (candidate.packageName.isNotBlank() &&
            installedPackageName.isNotBlank() &&
            candidate.packageName != installedPackageName
        ) {
            return ApkCompatibilityResult.PackageMismatch(
                installedPackage = installedPackageName,
                candidatePackage = candidate.packageName
            )
        }

        val installedNorm = normalizeSha1Hex(installedSha1)
        val candidateNorm = normalizeSha1Hex(candidate.signingSha1)
        if (installedNorm.length == 40 && candidateNorm.length == 40 && installedNorm != candidateNorm) {
            return ApkCompatibilityResult.SignatureMismatch(
                installedSha1 = installedSha1.trim().uppercase(),
                candidateSha1 = candidate.signingSha1.trim().uppercase()
            )
        }

        if (candidate.versionCode in 1 until installedVersionCode) {
            return ApkCompatibilityResult.VersionDowngrade(
                installedVersionCode = installedVersionCode,
                candidateVersionCode = candidate.versionCode
            )
        }

        return ApkCompatibilityResult.Compatible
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
            signingSha256 = getInstalledSigningSha256(context),
            firebaseReady = firebaseReady,
            mapsConfigured = mapsConfigured,
            appCheckConfigured = appCheckConfigured
        )
    }
}
