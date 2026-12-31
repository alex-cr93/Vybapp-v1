package com.example.core

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.widget.Toast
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
import com.example.ui.components.VybGlassAlertDialog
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

    private val _availableRelease = MutableStateFlow<AppReleaseInfo?>(null)
    val availableRelease: StateFlow<AppReleaseInfo?> = _availableRelease.asStateFlow()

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
        val shouldShowPopup = (now - lastCheck) >= TWENTY_FOUR_HOURS_MS
        checkForUpdates(silent = true, showDialogIfAvailable = shouldShowPopup)
    }

    suspend fun refreshAvailableReleaseInBackground() {
        checkForUpdates(silent = true, showDialogIfAvailable = false)
    }

    suspend fun checkForUpdates(
        silent: Boolean = false,
        showDialogIfAvailable: Boolean = true
    ): AppUpdateUiState {
        if (!silent) {
            _state.value = AppUpdateUiState.Checking
        }
        return try {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val snapshot = db.collection("app_config").document("latest_release").get().await()
            if (showDialogIfAvailable || !silent) {
                runCatching { preferencesStore.setLastUpdateCheckEpochMs(System.currentTimeMillis()) }
            }

            if (!snapshot.exists()) {
                _availableRelease.value = null
                val result = if (silent) AppUpdateUiState.Idle else AppUpdateUiState.UpToDate
                if (!silent || showDialogIfAvailable) {
                    _state.value = result
                }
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

            val isNewer = isNewerVersion(release.versionCode, BuildConfig.VERSION_CODE.toLong())
            _availableRelease.value = if (isNewer) release else null

            val result = if (isNewer) {
                if (showDialogIfAvailable || !silent || release.forceUpdate) {
                    AppUpdateUiState.Available(release)
                } else {
                    _state.value
                }
            } else {
                if (silent) AppUpdateUiState.Idle else AppUpdateUiState.UpToDate
            }
            if (!silent || showDialogIfAvailable || (isNewer && release.forceUpdate)) {
                _state.value = result
            }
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
            if (!silent) {
                _state.value = result
            }
            result
        }
    }

    private fun showUserToast(message: String) {
        runCatching {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                Toast.makeText(appContext, message, Toast.LENGTH_LONG).show()
            } else {
                Handler(Looper.getMainLooper()).post {
                    runCatching { Toast.makeText(appContext, message, Toast.LENGTH_LONG).show() }
                }
            }
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching { appContext.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
    }

    fun openUnknownAppSourcesSettings(activityContext: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val packageUri = Uri.parse("package:${appContext.packageName}")
        val primaryIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, packageUri).apply {
            if (activityContext !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        val openedPrimary = try {
            activityContext.startActivity(primaryIntent)
            true
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            Log.w(TAG, "Primary unknown sources settings failed (${t.javaClass.simpleName})")
            false
        }
        if (openedPrimary) return true

        val fallbackIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri).apply {
            if (activityContext !is Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        return try {
            activityContext.startActivity(fallbackIntent)
            true
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            Log.w(TAG, "Fallback app details settings failed (${t.javaClass.simpleName})")
            showUserToast("Activa manualmente 'Instalar apps desconocidas' para VYB en los Ajustes de Android.")
            false
        }
    }

    suspend fun downloadAndInstall(activityContext: Context, release: AppReleaseInfo) {
        try {
            if (!canRequestPackageInstalls()) {
                _state.value = AppUpdateUiState.NeedsInstallPermission(release)
                showUserToast("Activa 'Permitir desde esta fuente' para instalar actualizaciones de VYB.")
                openUnknownAppSourcesSettings(activityContext)
                return
            }

            val resolvedUrl = resolveDownloadUrl(release)
            val isSafeUrl = resolvedUrl != null && withContext(Dispatchers.IO) {
                isSafeHttpsUpdateUrl(resolvedUrl, requireDnsResolution = true)
            }
            if (!isSafeUrl) {
                val msg = "El enlace de actualización no es válido o no usa HTTPS seguro."
                _state.value = AppUpdateUiState.Error(message = msg, release = release)
                showUserToast(msg)
                return
            }

            _state.value = AppUpdateUiState.Downloading(release, 0)
            val downloadResult = downloadApkFile(resolvedUrl!!, release.versionCode) { percent ->
                _state.value = AppUpdateUiState.Downloading(release, percent)
            }

            downloadResult.fold(
                onSuccess = { apkFile ->
                    val inspection = withContext(Dispatchers.IO) {
                        runCatching { BuildDiagnosticsHelper.inspectApkArchive(appContext, apkFile) }.getOrNull()
                    }
                    val installedSha1 = withContext(Dispatchers.IO) {
                        runCatching { BuildDiagnosticsHelper.getInstalledSigningSha1(appContext) }.getOrDefault("")
                    }
                    val securityError = evaluateDownloadedApkSecurity(
                        installedPackageName = appContext.packageName,
                        installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                        installedSha1 = installedSha1,
                        inspection = inspection
                    )
                    if (securityError != null) {
                        runCatching { apkFile.delete() }
                        _state.value = AppUpdateUiState.Error(message = securityError, release = release)
                        showUserToast("Actualización cancelada por verificación de seguridad.")
                        return
                    }
                    _state.value = AppUpdateUiState.ReadyToInstall(release, apkFile)
                    launchApkInstaller(activityContext, apkFile, release)
                },
                onFailure = { error ->
                    val msg = error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "No se pudo descargar la actualización."
                    _state.value = AppUpdateUiState.Error(message = msg, release = release)
                    showUserToast(msg)
                }
            )
        } catch (e: CancellationException) {
            throw e
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            Log.e(TAG, "Unexpected error during update download/install (${t.javaClass.simpleName})", t)
            val msg = "No se pudo completar la actualización (${t.javaClass.simpleName}). Intenta nuevamente."
            _state.value = AppUpdateUiState.Error(message = msg, release = release)
            showUserToast(msg)
        }
    }

    fun launchApkInstaller(
        activityContext: Context,
        apkFile: File,
        release: AppReleaseInfo? = (_state.value as? AppUpdateUiState.ReadyToInstall)?.release
    ): Boolean {
        try {
            if (!canRequestPackageInstalls()) {
                val msg = "Permiso requerido: activa 'Permitir desde esta fuente' para instalar la actualización."
                showUserToast(msg)
                if (release != null) {
                    _state.value = AppUpdateUiState.NeedsInstallPermission(release)
                }
                openUnknownAppSourcesSettings(activityContext)
                return false
            }

            val validationError = validateApkFileForInstall(apkFile)
            if (validationError != null) {
                showUserToast(validationError)
                _state.value = AppUpdateUiState.Error(message = validationError, release = release)
                return false
            }

            val authority = "${appContext.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(appContext, authority, apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // Proactively grant read URI permission to all resolved package installers
            runCatching {
                val resolvedHandlers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    appContext.packageManager.queryIntentActivities(
                        installIntent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appContext.packageManager.queryIntentActivities(
                        installIntent,
                        PackageManager.MATCH_DEFAULT_ONLY
                    )
                }
                resolvedHandlers.forEach { resolveInfo ->
                    val pkg = resolveInfo.activityInfo?.packageName
                    if (!pkg.isNullOrBlank()) {
                        appContext.grantUriPermission(
                            pkg,
                            contentUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                }
            }

            activityContext.startActivity(installIntent)
            return true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No APK installer activity found", e)
            val msg = "No se encontró un instalador de paquetes compatible en este dispositivo."
            showUserToast(msg)
            _state.value = AppUpdateUiState.Error(message = msg, release = release)
            return false
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "FileProvider URI generation failed for APK: ${apkFile.absolutePath}", e)
            val msg = "No se pudo preparar el archivo de actualización de forma segura. Intenta descargarla de nuevo."
            showUserToast(msg)
            _state.value = AppUpdateUiState.Error(message = msg, release = release)
            return false
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException launching APK installer", e)
            val msg = "Android bloqueó el instalador por falta de permisos. Verifica 'Instalar apps desconocidas'."
            showUserToast(msg)
            if (release != null) {
                _state.value = AppUpdateUiState.NeedsInstallPermission(release)
            } else {
                _state.value = AppUpdateUiState.Error(message = msg, release = null)
            }
            return false
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            Log.e(TAG, "Failed to launch APK installer (${t.javaClass.simpleName})", t)
            val msg = "No se pudo abrir el instalador de Android. Verifica los permisos e intenta nuevamente."
            showUserToast(msg)
            _state.value = AppUpdateUiState.Error(message = msg, release = release)
            return false
        }
    }

    private fun resolveDownloadUrl(release: AppReleaseInfo): String? {
        if (release.downloadUrl.isNotBlank()) {
            return SecurityValidators.requireHttpsUrl(release.downloadUrl)
        }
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
        runCatching<File> {
            val safeHttpsUrl = SecurityValidators.requireHttpsUrl(urlString)
                ?: throw SecurityException("La descarga de actualización solo se permite por HTTPS.")
            val updatesDir = File(appContext.cacheDir, "updates").apply { mkdirs() }
            val safeFileName = "vyb_update_${versionCode.coerceAtLeast(1L)}.apk"
            val targetFile = SecurityValidators.ensureContainedInDir(
                updatesDir,
                File(updatesDir, safeFileName)
            )
            if (targetFile.exists()) targetFile.delete()

            val maxApkBytes = 250L * 1024L * 1024L
            var currentUrl = safeHttpsUrl
            var redirectCount = 0
            var activeConnection: HttpURLConnection? = null
            try {
                while (true) {
                    if (!isSafeHttpsUpdateUrl(currentUrl, requireDnsResolution = true)) {
                        throw SecurityException("La dirección de actualización apunta a un destino no permitido.")
                    }
                    val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 20_000
                        readTimeout = 30_000
                        requestMethod = "GET"
                    }
                    activeConnection = conn
                    val responseCode = conn.responseCode
                    if (responseCode in setOf(301, 302, 303, 307, 308)) {
                        val location = conn.getHeaderField("Location")
                        conn.disconnect()
                        activeConnection = null
                        redirectCount++
                        if (redirectCount > MAX_UPDATE_REDIRECTS) {
                            throw SecurityException("Demasiadas redirecciones al descargar la actualización.")
                        }
                        currentUrl = validateRedirectHop(
                            currentUrl = currentUrl,
                            locationHeader = location,
                            requireDnsResolution = true
                        ) ?: throw SecurityException("La redirección de actualización no usa un destino HTTPS público seguro.")
                        continue
                    }
                    if (responseCode !in 200..299) {
                        throw IllegalStateException("El servidor respondió con código $responseCode.")
                    }
                    if (!"https".equals(conn.url?.protocol, ignoreCase = true)) {
                        throw SecurityException("La respuesta de actualización no usa HTTPS.")
                    }
                    val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: -1L
                    if (totalBytes > maxApkBytes) {
                        throw IllegalStateException("El paquete de actualización supera el tamaño permitido.")
                    }
                    var downloaded = 0L
                    var lastReportedPercent = -1

                    conn.inputStream.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                downloaded += read
                                if (downloaded > maxApkBytes) {
                                    throw IllegalStateException("El paquete de actualización supera el tamaño permitido.")
                                }
                                output.write(buffer, 0, read)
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
                    break
                }
                targetFile
            } catch (e: Throwable) {
                runCatching { targetFile.delete() }
                throw e
            } finally {
                runCatching { activeConnection?.disconnect() }
            }
        }
    }

    companion object {
        private const val MAX_UPDATE_REDIRECTS = 5

        fun isNewerVersion(remoteVersionCode: Long, currentVersionCode: Long): Boolean =
            remoteVersionCode > currentVersionCode

        fun validateApkFileForInstall(apkFile: File): String? {
            if (!apkFile.exists() || !apkFile.isFile) {
                return "El archivo APK de actualización no se encontró en el dispositivo. Descárgalo de nuevo."
            }
            if (apkFile.length() <= 0L) {
                return "El archivo APK descargado está vacío o incompleto. Intenta descargar de nuevo."
            }
            if (!apkFile.name.lowercase().endsWith(".apk")) {
                return "El archivo descargado no tiene un formato APK válido."
            }
            return null
        }

        /**
         * Fail-closed verification of a downloaded APK before handing it off to the system
         * package installer. Returns null ONLY when archive inspection, package name, signing
         * certificate SHA-1, and version code are all verified and compatible.
         */
        fun evaluateDownloadedApkSecurity(
            installedPackageName: String,
            installedVersionCode: Long,
            installedSha1: String,
            inspection: ApkArchiveInspection?
        ): String? {
            if (inspection == null) {
                return "No se pudo verificar la integridad ni la firma digital de la APK descargada. La instalación se canceló por seguridad."
            }
            val installedNorm = BuildDiagnosticsHelper.normalizeSha1Hex(installedSha1)
            val candidateNorm = BuildDiagnosticsHelper.normalizeSha1Hex(inspection.signingSha1)
            if (installedNorm.length != 40 || candidateNorm.length != 40) {
                return "No se pudo confirmar la firma criptográfica oficial de la actualización. La instalación se canceló por seguridad."
            }
            if (inspection.packageName.isBlank()) {
                return "El paquete APK descargado no declara un identificador válido y fue descartado."
            }
            return when (
                val compatibility = BuildDiagnosticsHelper.evaluateUpdateCompatibility(
                    installedPackageName = installedPackageName,
                    installedVersionCode = installedVersionCode,
                    installedSha1 = installedSha1,
                    candidate = inspection
                )
            ) {
                is ApkCompatibilityResult.SignatureMismatch ->
                    "La APK descargada tiene una firma distinta a la instalada y Android impedirá actualizar encima.\n\n" +
                        "• Instalada: ${compatibility.installedSha1.take(23)}…\n" +
                        "• Nueva APK: ${compatibility.candidateSha1.take(23)}…\n\n" +
                        "Si estás migrando de Debug a tu firma Release definitiva, instala la nueva APK una sola vez tras desinstalar la versión anterior."
                is ApkCompatibilityResult.PackageMismatch ->
                    "La APK descargada corresponde a otro paquete (${compatibility.candidatePackage}) y no puede actualizar VYB."
                is ApkCompatibilityResult.VersionDowngrade ->
                    "La APK descargada (código ${compatibility.candidateVersionCode}) es anterior a la instalada (${compatibility.installedVersionCode})."
                ApkCompatibilityResult.Compatible -> null
            }
        }

        fun validateRedirectHop(
            currentUrl: String,
            locationHeader: String?,
            requireDnsResolution: Boolean = false
        ): String? {
            val rawLocation = locationHeader?.trim()?.takeIf { it.isNotBlank() } ?: return null
            val resolved = runCatching { URL(URL(currentUrl), rawLocation).toString() }.getOrNull() ?: return null
            return if (isSafeHttpsUpdateUrl(resolved, requireDnsResolution = requireDnsResolution)) {
                resolved
            } else {
                null
            }
        }

        fun isSafeHttpsUpdateUrl(
            rawUrl: String,
            requireDnsResolution: Boolean = false
        ): Boolean = SecurityValidators.isPublicHttpsUrl(
            rawUrl = rawUrl,
            requireDnsResolution = requireDnsResolution
        )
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

    VybGlassAlertDialog(
        onDismissRequest = { if (!isForced && state !is AppUpdateUiState.Downloading) onDismiss() },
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
