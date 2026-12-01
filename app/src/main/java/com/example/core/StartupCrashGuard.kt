package com.example.core

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.firebase.FirebaseApp
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "StartupCrashGuard"
private const val CRASH_PREFS_NAME = "vyb_startup_diagnostics"
private const val KEY_CRASH_TIMESTAMP = "last_crash_timestamp_ms"
private const val KEY_CRASH_TYPE = "last_crash_exception_type"
private const val KEY_CRASH_MESSAGE = "last_crash_sanitized_message"
private const val KEY_CRASH_STACK = "last_crash_stack_excerpt"
private const val KEY_CRASH_DEVICE = "last_crash_device_info"

sealed interface FirebaseInitStatus {
    data object Ready : FirebaseInitStatus
    data class Failed(val reason: String) : FirebaseInitStatus
}

data class CrashDiagnosticReport(
    val timestampMs: Long,
    val exceptionType: String,
    val message: String,
    val stackExcerpt: String,
    val deviceInfo: String
) {
    fun formatForCopy(): String {
        val dateStr = runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(timestampMs))
        }.getOrDefault(timestampMs.toString())
        return buildString {
            appendLine("VYB Diagnóstico de Arranque")
            appendLine("Fecha: $dateStr")
            appendLine("Dispositivo: $deviceInfo")
            appendLine("Error: $exceptionType")
            if (message.isNotBlank()) {
                appendLine("Detalle: $message")
            }
            if (stackExcerpt.isNotBlank()) {
                appendLine("Traza:")
                append(stackExcerpt)
            }
        }.trim()
    }
}

object StartupCrashGuard {

    private val installed = AtomicBoolean(false)

    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}")
    private val secretTokenRegex = Regex("(Bearer\\s+[A-Za-z0-9._\\-]+|AIza[0-9A-Za-z_\\-]{20,}|eyJ[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]+\\.[A-Za-z0-9_\\-]+)")

    fun install(context: Context) {
        if (!installed.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                recordCrash(appContext, thread.name, throwable)
            }
            previousHandler?.uncaughtException(thread, throwable)
        }
    }

    fun ensureFirebaseInitialized(context: Context): FirebaseInitStatus {
        return try {
            val appContext = context.applicationContext
            if (FirebaseApp.getApps(appContext).isNotEmpty()) {
                FirebaseInitStatus.Ready
            } else {
                val initialized = FirebaseApp.initializeApp(appContext)
                if (initialized != null || FirebaseApp.getApps(appContext).isNotEmpty()) {
                    FirebaseInitStatus.Ready
                } else {
                    Log.e(TAG, "FirebaseApp.initializeApp returned null — google-services resources missing.")
                    FirebaseInitStatus.Failed(
                        "No se encontró la configuración de Firebase en esta compilación. Verifica google-services.json y vuelve a compilar la APK."
                    )
                }
            }
        } catch (t: Throwable) {
            if (t is VirtualMachineError) throw t
            Log.e(TAG, "Firebase initialization failed (${t.javaClass.simpleName})", t)
            FirebaseInitStatus.Failed(
                sanitizeMessage(t.localizedMessage).ifBlank {
                    "No se pudo inicializar Firebase (${t.javaClass.simpleName})."
                }
            )
        }
    }

    fun sanitizeMessage(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace(emailRegex, "[correo-oculto]")
            .replace(secretTokenRegex, "[credencial-oculta]")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(260)
    }

    fun recordCrash(context: Context, threadName: String, throwable: Throwable) {
        val root = generateSequence(throwable) { it.cause }.last()
        val typeName = root.javaClass.name
        val cleanMsg = sanitizeMessage(root.message)
        val sw = StringWriter()
        root.printStackTrace(PrintWriter(sw))
        val stackLines = sw.toString()
            .lineSequence()
            .map { sanitizeMessage(it) }
            .filter { it.isNotBlank() }
            .take(12)
            .joinToString("\n")
            .take(1200)
        val deviceInfo = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL} · hilo=$threadName"

        val prefs = context.applicationContext.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_CRASH_TIMESTAMP, System.currentTimeMillis())
            .putString(KEY_CRASH_TYPE, typeName)
            .putString(KEY_CRASH_MESSAGE, cleanMsg)
            .putString(KEY_CRASH_STACK, stackLines)
            .putString(KEY_CRASH_DEVICE, deviceInfo)
            .commit()
    }

    fun getLastCrashReport(context: Context): CrashDiagnosticReport? {
        return runCatching {
            val prefs = context.applicationContext.getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
            val ts = prefs.getLong(KEY_CRASH_TIMESTAMP, 0L)
            val type = prefs.getString(KEY_CRASH_TYPE, null)?.takeIf { it.isNotBlank() } ?: return null
            if (ts <= 0L) return null
            CrashDiagnosticReport(
                timestampMs = ts,
                exceptionType = type,
                message = prefs.getString(KEY_CRASH_MESSAGE, "").orEmpty(),
                stackExcerpt = prefs.getString(KEY_CRASH_STACK, "").orEmpty(),
                deviceInfo = prefs.getString(KEY_CRASH_DEVICE, "").orEmpty()
            )
        }.getOrNull()
    }

    fun clearLastCrashReport(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(CRASH_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .apply()
        }
    }
}
