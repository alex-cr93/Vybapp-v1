package com.example.core

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.example.ui.theme.LocalVybColors

enum class VybPermissionGroup(
    val title: String,
    val description: String,
    val testTagSuffix: String
) {
    CONTACTS(
        title = "Contactos",
        description = "Encuentra y sincroniza tus contactos de confianza al abrir tu directorio.",
        testTagSuffix = "contacts"
    ),
    CALLS(
        title = "Llamadas, audio y video",
        description = "Habilita micrófono y cámara solo cuando grabas audio o inicias una llamada.",
        testTagSuffix = "calls"
    ),
    NOTIFICATIONS(
        title = "Notificaciones en tiempo real",
        description = "Recibe mensajes, bips y llamadas al instante aunque la app esté cerrada.",
        testTagSuffix = "notifications"
    ),
    LOCATION(
        title = "Ubicación y mapa en vivo",
        description = "Comparte tu punto o ubicación GPS en vivo y etiqueta tus historias.",
        testTagSuffix = "location"
    ),
    BATTERY(
        title = "Segundo plano sin restricciones",
        description = "Evita que Android suspenda mensajes entrantes y tonos de llamada.",
        testTagSuffix = "battery"
    )
}

data class VybPermissionsSnapshot(
    val contactsGranted: Boolean,
    val callsGranted: Boolean,
    val notificationsGranted: Boolean,
    val locationGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val batteryRequired: Boolean,
    val permanentlyDeniedPermissions: Set<String>
) {
    val allRuntimeGranted: Boolean
        get() = contactsGranted && callsGranted && notificationsGranted && locationGranted

    val allRequiredGranted: Boolean
        get() = allRuntimeGranted && (!batteryRequired || batteryUnrestricted)

    val grantedStepsCount: Int
        get() = listOf(
            contactsGranted,
            callsGranted,
            notificationsGranted,
            locationGranted,
            if (batteryRequired) batteryUnrestricted else true
        ).count { it }

    val totalStepsCount: Int = 5

    fun isGroupSatisfied(group: VybPermissionGroup): Boolean = when (group) {
        VybPermissionGroup.CONTACTS -> contactsGranted
        VybPermissionGroup.CALLS -> callsGranted
        VybPermissionGroup.NOTIFICATIONS -> notificationsGranted
        VybPermissionGroup.LOCATION -> locationGranted
        VybPermissionGroup.BATTERY -> !batteryRequired || batteryUnrestricted
    }

    fun isGroupPermanentlyDenied(group: VybPermissionGroup): Boolean {
        if (isGroupSatisfied(group)) return false
        return when (group) {
            VybPermissionGroup.CONTACTS -> Manifest.permission.READ_CONTACTS in permanentlyDeniedPermissions
            VybPermissionGroup.CALLS -> listOf(
                Manifest.permission.RECORD_AUDIO,
                Manifest.permission.CAMERA
            ).any { it in permanentlyDeniedPermissions }
            VybPermissionGroup.NOTIFICATIONS ->
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    Manifest.permission.POST_NOTIFICATIONS in permanentlyDeniedPermissions
            VybPermissionGroup.LOCATION -> listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ).all { it in permanentlyDeniedPermissions }
            VybPermissionGroup.BATTERY -> false
        }
    }
}

enum class PermissionFeature(
    val title: String,
    val explanation: String
) {
    CAMERA(
        title = "Acceso a la cámara",
        explanation = "Activa el permiso de cámara para tomar fotos, grabar videos o iniciar videollamadas dentro de VYB."
    ),
    MICROPHONE(
        title = "Acceso al micrófono",
        explanation = "Activa el permiso de micrófono para grabar notas de voz, crear sound stickers y hacer llamadas."
    ),
    LOCATION(
        title = "Acceso a tu ubicación",
        explanation = "Activa el permiso de ubicación para ver tu posición en el mapa, compartir ubicación en vivo o etiquetar historias."
    ),
    CONTACTS(
        title = "Acceso a contactos",
        explanation = "Activa el permiso de contactos para encontrar amigos en tu directorio de forma rápida."
    ),
    NOTIFICATIONS(
        title = "Notificaciones de VYB",
        explanation = "Activa las notificaciones para recibir mensajes, bips y llamadas al instante."
    )
}

/**
 * Reusable Just-in-Time (WhatsApp/Telegram-style) permission helper.
 * Never automatically redirects to Android Settings; only surfaces an optional matte dark
 * bottom sheet if the user already denied a permission at least twice and Android returns
 * shouldShowRequestPermissionRationale == false.
 */
object PermissionHelper {

    fun isGranted(context: Context, permission: String): Boolean =
        runCatching {
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

    fun hasPermission(context: Context, permission: String): Boolean =
        isGranted(context, permission)

    fun hasAnyLocationPermission(context: Context): Boolean =
        isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun hasCameraPermission(context: Context): Boolean =
        isGranted(context, Manifest.permission.CAMERA)

    fun hasAudioPermission(context: Context): Boolean =
        isGranted(context, Manifest.permission.RECORD_AUDIO)

    fun hasContactsPermission(context: Context): Boolean =
        isGranted(context, Manifest.permission.READ_CONTACTS)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
    }

    fun locationPermissions(): Array<String> = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    fun callPermissions(isVideo: Boolean): Array<String> = if (isVideo) {
        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
    } else {
        arrayOf(Manifest.permission.RECORD_AUDIO)
    }

    private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
        is Activity -> this
        is android.content.ContextWrapper -> baseContext?.findActivityOrNull()
        else -> null
    }

    suspend fun recordGranted(context: Context, permission: String) {
        runCatching {
            PreferencesStore(context.applicationContext).resetPermissionDenialCount(permission)
        }
    }

    suspend fun recordDenialAndCheckShouldShowSheet(context: Context, permission: String): Boolean {
        val count = runCatching {
            PreferencesStore(context.applicationContext).incrementPermissionDenialCount(permission)
        }.getOrDefault(1)
        return shouldShowPermanentDenialSheet(
            activity = context.findActivityOrNull(),
            permission = permission,
            denialCount = count
        )
    }

    /**
     * Pure helper for unit testing and direct rationale checks:
     * returns true ONLY when the user has already denied at least twice AND
     * Android reports shouldShowRequestPermissionRationale == false.
     */
    fun shouldShowPermanentDenialSheet(
        denialCount: Int,
        shouldShowRationale: Boolean,
        isCurrentlyGranted: Boolean = false
    ): Boolean {
        if (isCurrentlyGranted) return false
        if (denialCount < 2) return false
        return !shouldShowRationale
    }

    /**
     * Returns true ONLY when the user has already denied this permission at least twice
     * AND Android reports shouldShowRequestPermissionRationale == false (permanent denial).
     */
    fun shouldShowPermanentDenialSheet(
        activity: Activity?,
        permission: String,
        denialCount: Int
    ): Boolean {
        if (activity == null || activity.isFinishing || activity.isDestroyed) return false
        if (isGranted(activity, permission)) return false
        val showRationale = runCatching {
            ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
        }.getOrDefault(true)
        return shouldShowPermanentDenialSheet(
            denialCount = denialCount,
            shouldShowRationale = showRationale,
            isCurrentlyGranted = false
        )
    }

    /**
     * Only invoked when the user explicitly taps "Abrir ajustes" inside the optional
     * PermissionDenialBottomSheet — never called automatically.
     */
    fun openAppSettingsExplicitly(context: Context): Boolean {
        return runCatching {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openAppSettings(context: Context): Boolean = openAppSettingsExplicitly(context)
}

@Composable
fun PermissionDenialBottomSheet(
    feature: PermissionFeature,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    PermissionDenialBottomSheet(
        title = feature.title,
        explanation = feature.explanation,
        onDismiss = onDismiss,
        onOpenSettings = onOpenSettings
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionDenialBottomSheet(
    title: String,
    explanation: String,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .testTag("permission_denial_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(vybColors.nestedSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Permiso desactivado en Android",
                        style = MaterialTheme.typography.labelSmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(1.dp, vybColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = vybColors.secondaryText,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("permission_sheet_not_now_button")
                ) {
                    Text("Ahora no")
                }
                Button(
                    onClick = {
                        onOpenSettings()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("permission_sheet_open_settings_button")
                ) {
                    Text("Abrir ajustes", color = Color.White)
                }
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

object VybPermissionsHelper {

    fun isPermissionGranted(context: Context, permission: String): Boolean =
        PermissionHelper.isGranted(context, permission)

    fun runtimePermissionsForGroup(group: VybPermissionGroup): List<String> = when (group) {
        VybPermissionGroup.CONTACTS -> listOf(Manifest.permission.READ_CONTACTS)
        VybPermissionGroup.CALLS -> listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA
        )
        VybPermissionGroup.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        }
        VybPermissionGroup.LOCATION -> listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        VybPermissionGroup.BATTERY -> emptyList()
    }

    fun missingPermissionsForGroup(context: Context, group: VybPermissionGroup): Array<String> =
        runtimePermissionsForGroup(group).filterNot { isPermissionGranted(context, it) }.toTypedArray()

    fun nextMissingGroup(context: Context): VybPermissionGroup? {
        val snap = snapshot(context, null, emptySet())
        return VybPermissionGroup.entries.firstOrNull { !snap.isGroupSatisfied(it) }
    }

    fun allRequiredRuntimePermissions(): List<String> = listOf(
        VybPermissionGroup.CONTACTS,
        VybPermissionGroup.CALLS,
        VybPermissionGroup.NOTIFICATIONS,
        VybPermissionGroup.LOCATION
    ).flatMap { runtimePermissionsForGroup(it) }

    fun canResolveBatteryOptimizationSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return false
        return runCatching {
            val pm = context.packageManager
            val ignoreIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            ignoreIntent.resolveActivity(pm) != null
        }.getOrDefault(false)
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(true)
    }

    fun snapshot(
        context: Context,
        activity: Activity?,
        requestedHistory: Set<String>
    ): VybPermissionsSnapshot {
        val contactsGranted = isPermissionGranted(context, Manifest.permission.READ_CONTACTS)
        val callsGranted = isPermissionGranted(context, Manifest.permission.RECORD_AUDIO) &&
            isPermissionGranted(context, Manifest.permission.CAMERA)
        val notificationsGranted = PermissionHelper.hasNotificationPermission(context)
        val locationGranted = PermissionHelper.hasAnyLocationPermission(context)
        val batteryRequired = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            canResolveBatteryOptimizationSettings(context)
        val batteryUnrestricted = if (batteryRequired) isBatteryUnrestricted(context) else true

        val permanentlyDenied = buildSet {
            if (activity != null && !activity.isFinishing && !activity.isDestroyed) {
                allRequiredRuntimePermissions().forEach { perm ->
                    val granted = isPermissionGranted(context, perm)
                    val shouldShow = runCatching {
                        ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
                    }.getOrDefault(false)
                    if (!granted && perm in requestedHistory && !shouldShow) {
                        add(perm)
                    }
                }
            }
        }

        return VybPermissionsSnapshot(
            contactsGranted = contactsGranted,
            callsGranted = callsGranted,
            notificationsGranted = notificationsGranted,
            locationGranted = locationGranted,
            batteryUnrestricted = batteryUnrestricted,
            batteryRequired = batteryRequired,
            permanentlyDeniedPermissions = permanentlyDenied
        )
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun openAppDetailsSettings(context: Context): Boolean =
        PermissionHelper.openAppSettingsExplicitly(context)
}
