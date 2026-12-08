package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.annotation.Keep
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.LocalVybColors
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.net.URLEncoder

private const val TAG = "AppUpdateManager"
private const val TWENTY_FOUR_HOURS_MS = 24L * 60L * 60L * 1000L

@Keep
@IgnoreExtraProperties
data class AppReleaseInfo(
    val versionCode: Long = 0L,
    val versionName: String = "",
    val releaseNotes: String = "",
    val downloadUrl: String = "",
    val apkStoragePath: String = "",
    val forceUpdate: Boolean = false
)

sealed interface AppUpdateUiState {
    data object Idle : AppUpdateUiState
    data object Checking : AppUpdateUiState
    data object UpToDate : AppUpdateUiState
    data class Available(val release: AppReleaseInfo) : AppUpdateUiState
    data class NeedsInstallPermission(val release: AppReleaseInfo) : AppUpdateUiState
    data class Downloading(val release: AppReleaseInfo, val progressPercent: Int) : AppUpdateUiState
    data class ReadyToInstall(val release: AppReleaseInfo, val apkFile: File) : AppUpdateUiState
    data class Error(val message: String, val release: AppReleaseInfo? = null) : AppUpdateUiState
}

class AppUpdateManager(
    private val context: Context,
    private val preferencesStore: PreferencesStore
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Idle)
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    fun dismissDialog() {
        val current = _state.value
        val forced = when (current) {
            is AppUpdateUiState.Available -> current.release.forceUpdate
            is AppUpdateUiState.Downloading -> current.release.forceUpdate
            is AppUpdateUiState.NeedsInstallPermission -> current.release.forceUpdate
            is AppUpdateUiState.ReadyToInstall -> current.release.forceUpdate
            is AppUpdateUiState.Error -> current.release?.forceUpdate == true
            else -> false
        }
        if (!forced) {
            _state.value = AppUpdateUiState.Idle
        }
    }

    suspend fun checkForUpdatesSilentlyIfDue() {
        val now = System.currentTimeMillis()
        val lastCheck = runCatching { preferencesStore.getLastUpdateCheckEpochMs() }.getOrDefault(0L)
        if (now - lastCheck < TWENTY_FOUR_HOURS_MS) return
        checkForUpdates(silent = true)
    }

    suspend fun checkForUpdates(silent: Boolean = false): AppUpdateUiState {
        if (!silent) {
            _state.value = AppUpdateUiState.Checking
        }
        return try {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val snapshot = db.collection("app_config").document("latest_release").get().await()
            runCatching { preferencesStore.setLastUpdateCheckEpochMs(System.currentTimeMillis()) }

            if (!snapshot.exists()) {
                val result = if (silent) AppUpdateUiState.Idle else AppUpdateUiState.UpToDate
                _state.value = result
                return result
            }

            val release = AppReleaseInfo(
                versionCode = (snapshot.get("versionCode") as? Number)?.toLong() ?: 0L,
                versionName = snapshot.getString("versionName")?.trim().orEmpty(),
                releaseNotes = snapshot.getString("releaseNotes")?.trim().orEmpty(),
                downloadUrl = snapshot.getString("downloadUrl")?.trim().orEmpty(),
                apkStoragePath = snapshot.getString("apkStoragePath")?.trim().orEmpty(),
                forceUpdate = snapshot.getBoolean("forceUpdate") ?: false
            )

            val result = if (isNewerVersion(release.versionCode, BuildConfig.VERSION_CODE.toLong())) {
                AppUpdateUiState.Available(release)
            } else {
                if (silent) AppUpdateUiState.Idle else AppUpdateUiState.UpToDate
            }
            _state.value = result
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Update check failed (${e.javaClass.simpleName})")
            val result = if (silent) {
                AppUpdateUiState.Idle
            } else {
                AppUpdateUiState.Error("No se pudo verificar actualizaciones en este momento.")
            }
            _state.value = result
            result
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching { appContext.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    fun openUnknownAppSourcesSettings(activityContext: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${appContext.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    suspend fun downloadAndInstall(activityContext: Context, release: AppReleaseInfo) {
        if (!canRequestPackageInstalls()) {
            _state.value = AppUpdateUiState.NeedsInstallPermission(release)
            openUnknownAppSourcesSettings(activityContext)
            return
        }

        val resolvedUrl = resolveDownloadUrl(release)
        if (resolvedUrl == null || !isSafeHttpsUpdateUrl(resolvedUrl)) {
            _state.value = AppUpdateUiState.Error(
                message = "El enlace de actualización no es válido o no usa HTTPS seguro.",
                release = release
            )
            return
        }

        _state.value = AppUpdateUiState.Downloading(release, 0)
        val downloadResult = downloadApkFile(resolvedUrl, release.versionCode) { percent ->
            _state.value = AppUpdateUiState.Downloading(release, percent)
        }

        downloadResult.fold(
            onSuccess = { apkFile ->
                val inspection = withContext(Dispatchers.IO) {
                    BuildDiagnosticsHelper.inspectApkArchive(appContext, apkFile)
                }
                if (inspection != null) {
                    val installedSha1 = BuildDiagnosticsHelper.getInstalledSigningSha1(appContext)
                    val compatibility = BuildDiagnosticsHelper.evaluateUpdateCompatibility(
                        installedPackageName = appContext.packageName,
                        installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                        installedSha1 = installedSha1,
                        candidate = inspection
                    )
                    when (compatibility) {
                        is ApkCompatibilityResult.SignatureMismatch -> {
                            runCatching { apkFile.delete() }
                            _state.value = AppUpdateUiState.Error(
                                message = "La APK descargada tiene una firma distinta a la instalada y Android impedirá actualizar encima.\n\n" +
                                    "• Instalada: ${compatibility.installedSha1.take(23)}…\n" +
                                    "• Nueva APK: ${compatibility.candidateSha1.take(23)}…\n\n" +
                                    "Si estás migrando de Debug a tu firma Release definitiva, instala la nueva APK una sola vez tras desinstalar la versión anterior.",
                                release = release
                            )
                            return
                        }
                        is ApkCompatibilityResult.PackageMismatch -> {
                            runCatching { apkFile.delete() }
                            _state.value = AppUpdateUiState.Error(
                                message = "La APK descargada corresponde a otro paquete (${compatibility.candidatePackage}) y no puede actualizar VYB.",
                                release = release
                            )
                            return
                        }
                        is ApkCompatibilityResult.VersionDowngrade -> {
                            runCatching { apkFile.delete() }
                            _state.value = AppUpdateUiState.Error(
                                message = "La APK descargada (código ${compatibility.candidateVersionCode}) es anterior a la instalada (${compatibility.installedVersionCode}).",
                                release = release
                            )
                            return
                        }
                        ApkCompatibilityResult.Compatible -> Unit
                    }
                }
                _state.value = AppUpdateUiState.ReadyToInstall(release, apkFile)
                val launched = launchApkInstaller(activityContext, apkFile)
                if (!launched) {
                    _state.value = AppUpdateUiState.Error(
                        message = "Se descargó la actualización, pero no se pudo abrir el instalador de Android.",
                        release = release
                    )
                }
            },
            onFailure = { error ->
                _state.value = AppUpdateUiState.Error(
                    message = error.localizedMessage ?: "No se pudo descargar la actualización.",
                    release = release
                )
            }
        )
    }

    fun launchApkInstaller(activityContext: Context, apkFile: File): Boolean {
        return runCatching {
            val authority = "${appContext.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(appContext, authority, apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            activityContext.startActivity(intent)
            true
        }.getOrElse { e ->
            Log.w(TAG, "Failed to launch APK installer (${e.javaClass.simpleName})")
            false
        }
    }

    private fun resolveDownloadUrl(release: AppReleaseInfo): String? {
        if (release.downloadUrl.isNotBlank()) return release.downloadUrl.trim()
        val storagePath = release.apkStoragePath.trim().trimStart('/')
        if (storagePath.isBlank() || storagePath.contains("..")) return null
        val bucket = runCatching {
            FirebaseApp.getInstance().options.storageBucket?.trim()
        }.getOrNull().takeUnless { it.isNullOrBlank() } ?: return null
        val encodedPath = URLEncoder.encode(storagePath, "UTF-8").replace("+", "%20")
        return "https://firebasestorage.googleapis.com/v0/b/$bucket/o/$encodedPath?alt=media"
    }

    private suspend fun downloadApkFile(
        urlString: String,
        versionCode: Long,
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val safeFileName = "vyb_update_${versionCode.coerceAtLeast(1L)}.apk"
            val targetFile = File(updatesDir, safeFileName)
            val canonicalDir = updatesDir.canonicalPath
            val canonicalTarget = targetFile.canonicalPath
            require(canonicalTarget.startsWith("$canonicalDir${File.separator}")) {
                "Ruta de archivo de actualización inválida."
            }
            if (targetFile.exists()) targetFile.delete()

            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
                requestMethod = "GET"
            }
            try {
                val responseCode = connection.responseCode
                if (responseCode !in 200..299) {
                    throw IllegalStateException("El servidor respondió con código $responseCode.")
                }
                val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: -1L
                var downloaded = 0L
                var lastReportedPercent = -1

                connection.inputStream.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReportedPercent) {
                                    lastReportedPercent = pct
                                    onProgress(pct)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                if (downloaded <= 0L) {
                    targetFile.delete()
                    throw IllegalStateException("El archivo APK descargado está vacío.")
                }
                onProgress(100)
                targetFile
            } finally {
                connection.disconnect()
            }
        }
    }

    companion object {
        fun isNewerVersion(remoteVersionCode: Long, currentVersionCode: Long): Boolean =
            remoteVersionCode > currentVersionCode

        fun isSafeHttpsUpdateUrl(rawUrl: String): Boolean {
            val clean = rawUrl.trim()
            if (clean.isBlank()) return false
            return runCatching {
                val uri = URI(clean)
                val scheme = uri.scheme?.lowercase()
                val host = uri.host?.lowercase() ?: return false
                if (scheme != "https") return false
                if (host == "localhost" || host.endsWith(".local")) return false
                val addr = runCatching { InetAddress.getByName(host) }.getOrNull()
                if (addr != null) {
                    if (addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress) {
                        return false
                    }
                }
                true
            }.getOrDefault(false)
        }
    }
}

@Composable
fun AppUpdateDialog(
    state: AppUpdateUiState,
    onUpdateNow: (AppReleaseInfo) -> Unit,
    onInstallReadyApk: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val release = when (state) {
        is AppUpdateUiState.Available -> state.release
        is AppUpdateUiState.NeedsInstallPermission -> state.release
        is AppUpdateUiState.Downloading -> state.release
        is AppUpdateUiState.ReadyToInstall -> state.release
        is AppUpdateUiState.Error -> state.release
        else -> null
    }

    if (state is AppUpdateUiState.Idle || state is AppUpdateUiState.Checking || state is AppUpdateUiState.UpToDate) {
        return
    }

    val isForced = release?.forceUpdate == true

    AlertDialog(
        onDismissRequest = { if (!isForced && state !is AppUpdateUiState.Downloading) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = when (state) {
                        is AppUpdateUiState.Error -> "Error de actualización"
                        is AppUpdateUiState.ReadyToInstall -> "Actualización lista"
                        else -> "Nueva versión de VYB"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_update_dialog_content"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (release != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = vybColors.nestedSurface,
                        border = BorderStroke(1.dp, vybColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Versión ${release.versionName.ifBlank { release.versionCode.toString() }}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = release.releaseNotes.ifBlank {
                                    "Incluye mejoras de diseño, rendimiento y correcciones de estabilidad."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                }

                when (state) {
                    is AppUpdateUiState.Downloading -> {
                        Text(
                            text = "Descargando actualización... ${state.progressPercent}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("app_update_progress_label")
                        )
                        LinearProgressIndicator(
                            progress = { (state.progressPercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = vybColors.hairlineBorder
                        )
                    }
                    is AppUpdateUiState.NeedsInstallPermission -> {
                        Text(
                            text = "Activa \"Permitir desde esta fuente\" para VYB y luego toca \"Actualizar ahora\" nuevamente.",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                    is AppUpdateUiState.ReadyToInstall -> {
                        Text(
                            text = "Descarga completa. Si el instalador no se abrió automáticamente, toca \"Instalar ahora\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.sageGreen
                        )
                    }
                    is AppUpdateUiState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (state) {
                is AppUpdateUiState.Available -> {
                    Button(
                        onClick = { onUpdateNow(state.release) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("app_update_now_button")
                    ) {
                        Text("Actualizar ahora", color = Color.White)
                    }
                }
                is AppUpdateUiState.NeedsInstallPermission -> {
                    Button(
                        onClick = { onUpdateNow(state.release) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Actualizar ahora", color = Color.White)
                    }
                }
                is AppUpdateUiState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallReadyApk(state.apkFile) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Instalar ahora", color = Color.White)
                    }
                }
                is AppUpdateUiState.Error -> {
                    if (state.release != null) {
                        Button(
                            onClick = { onUpdateNow(state.release) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Reintentar", color = Color.White)
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Entendido", color = Color.White)
                        }
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            if (!isForced && state !is AppUpdateUiState.Downloading) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("app_update_later_button")
                ) {
                    Text("Más tarde", color = vybColors.secondaryText)
                }
            }
        }
    )
}
