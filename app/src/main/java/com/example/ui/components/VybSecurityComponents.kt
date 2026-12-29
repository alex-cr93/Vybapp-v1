package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.ScreenLockPortrait
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.AppLockTimeoutOption
import com.example.core.SecurityHealthReport
import com.example.core.VybCryptoVault
import com.example.core.VybSecurityManager
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.delay

private const val VYB_PIN_LENGTH = 6

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

/**
 * Full-screen AMOLED dark-glass PIN & Biometric lock overlay.
 * Used both as the global VYB App Lock shield (when onCancel == null)
 * and as the authentication gate for the Locked Chats Vault (when onCancel != null).
 */
@Composable
fun VybAppLockOverlay(
    title: String = "VYB Protegido",
    subtitle: String = "Ingresa tu PIN de 6 dígitos para continuar",
    biometricEnabled: Boolean = true,
    lockoutUntilMs: Long = 0L,
    failedAttempts: Int = 0,
    errorMessage: String? = null,
    onSubmitPin: (String) -> Unit,
    onBiometricAuthenticated: () -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val haptic = LocalHapticFeedback.current
    val vybColors = LocalVybColors.current

    var enteredPin by remember { mutableStateOf("") }
    var localBioError by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var autoPromptedBio by remember { mutableStateOf(false) }

    val canUseBio = remember(context, biometricEnabled) {
        biometricEnabled && VybSecurityManager.canUseNativeBiometrics(context)
    }

    val remainingLockoutSec = ((lockoutUntilMs - nowMs) / 1000L).coerceAtLeast(0L)
    val isLockedOut = remainingLockoutSec > 0L

    LaunchedEffect(lockoutUntilMs) {
        nowMs = System.currentTimeMillis()
        while (lockoutUntilMs > System.currentTimeMillis()) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    // Clear dots whenever a new error arrives from failed verification
    LaunchedEffect(errorMessage, failedAttempts) {
        if (!errorMessage.isNullOrBlank()) {
            enteredPin = ""
        }
    }

    // Auto-launch native BiometricPrompt once when overlay appears (if not locked out)
    LaunchedEffect(canUseBio, isLockedOut) {
        if (canUseBio && !isLockedOut && !autoPromptedBio) {
            autoPromptedBio = true
            VybSecurityManager.promptBiometricUnlock(
                activity = activity,
                title = title,
                subtitle = "Usa tu huella o rostro para desbloquear",
                onAuthenticated = onBiometricAuthenticated,
                onError = { msg -> localBioError = msg }
            )
        }
    }

    val activeError = errorMessage ?: localBioError

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("vyb_app_lock_overlay"),
        color = Color(0xFF060810)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A1024),
                            Color(0xFF060810),
                            Color(0xFF080A14)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            if (onCancel != null) {
                IconButton(
                    onClick = onCancel,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancelar",
                        tint = Color.White.copy(alpha = 0.8f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 28.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header with VYB Shield icon & PIN dots
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isLockedOut) {
                            "Demasiados intentos. Espera ${remainingLockoutSec}s."
                        } else {
                            subtitle
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isLockedOut) Color(0xFFFCA5A5) else Color.White.copy(alpha = 0.72f),
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(26.dp))

                    // 6-digit PIN indicators
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(VYB_PIN_LENGTH) { index ->
                            val filled = index < enteredPin.length
                            val dotColor by animateColorAsState(
                                targetValue = when {
                                    isLockedOut -> Color(0xFFEF4444).copy(alpha = 0.45f)
                                    filled -> MaterialTheme.colorScheme.primary
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                label = "pinDotColor"
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (filled) 16.dp else 14.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        1.dp,
                                        if (filled) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.24f),
                                        CircleShape
                                    )
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (!activeError.isNullOrBlank() && !isLockedOut) {
                        Text(
                            text = activeError,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFCA5A5),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    } else if (failedAttempts > 0 && !isLockedOut) {
                        Text(
                            text = "Intentos fallidos: $failedAttempts / ${VybSecurityManager.MAX_FREE_PIN_ATTEMPTS}",
                            style = MaterialTheme.typography.labelSmall,
                            color = vybColors.secondaryText
                        )
                    } else {
                        Spacer(Modifier.height(16.dp))
                    }
                }

                // Numeric keypad
                PinNumericKeypad(
                    enabled = !isLockedOut,
                    showBiometricKey = canUseBio,
                    onDigit = { digit ->
                        if (enteredPin.length < VYB_PIN_LENGTH && !isLockedOut) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            localBioError = null
                            val next = enteredPin + digit
                            enteredPin = next
                            if (next.length == VYB_PIN_LENGTH) {
                                onSubmitPin(next)
                            }
                        }
                    },
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            enteredPin = enteredPin.dropLast(1)
                        }
                    },
                    onBiometric = {
                        if (!isLockedOut) {
                            localBioError = null
                            VybSecurityManager.promptBiometricUnlock(
                                activity = activity,
                                title = title,
                                subtitle = "Confirma tu identidad biométrica",
                                onAuthenticated = onBiometricAuthenticated,
                                onError = { msg -> localBioError = msg }
                            )
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PinNumericKeypad(
    enabled: Boolean,
    showBiometricKey: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometric: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                row.forEach { digit ->
                    PinKeyCircle(
                        enabled = enabled,
                        onClick = { onDigit(digit) }
                    ) {
                        Text(
                            text = digit,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
            if (showBiometricKey) {
                PinKeyCircle(
                    enabled = enabled,
                    subtle = true,
                    onClick = onBiometric
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = "Desbloquear con biometría",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            } else {
                Spacer(Modifier.size(72.dp))
            }

            PinKeyCircle(
                enabled = enabled,
                onClick = { onDigit("0") }
            ) {
                Text(
                    text = "0",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            PinKeyCircle(
                enabled = enabled,
                subtle = true,
                onClick = onBackspace
            ) {
                Icon(
                    imageVector = Icons.Rounded.Backspace,
                    contentDescription = "Borrar dígito",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun PinKeyCircle(
    enabled: Boolean,
    subtle: Boolean = false,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = if (subtle) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (subtle) 0.10f else 0.18f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * 2-step bottom sheet to configure, update, or disable the 6-digit VYB App Lock PIN + Biometrics.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VybPinSetupSheet(
    isAppLockCurrentlyEnabled: Boolean,
    currentBiometricEnabled: Boolean,
    currentTimeoutSec: Long,
    onSavePin: (pin: String, biometricEnabled: Boolean, timeoutSec: Long) -> Unit,
    onDisableAppLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val hardwareBioAvailable = remember(context) { VybSecurityManager.canUseNativeBiometrics(context) }

    var step by remember { mutableStateOf(1) } // 1 = enter new PIN, 2 = confirm PIN
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var useBiometrics by remember { mutableStateOf(currentBiometricEnabled && hardwareBioAvailable) }
    var selectedTimeoutSec by remember { mutableStateOf(currentTimeoutSec) }

    val activePin = if (step == 1) firstPin else confirmPin

    VybActionBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VpnKey,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = if (isAppLockCurrentlyEnabled) "Cambiar PIN de seguridad" else "Configurar PIN de seguridad",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (step == 1) "Paso 1 de 2 · Elige un PIN de 6 dígitos" else "Paso 2 de 2 · Confirma tu PIN",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cerrar")
                }
            }

            Spacer(Modifier.height(16.dp))

            // 6-digit visual dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(VYB_PIN_LENGTH) { idx ->
                    val filled = idx < activePin.length
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .border(
                                1.dp,
                                if (filled) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder,
                                CircleShape
                            )
                    )
                }
            }

            if (!errorText.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = errorText.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(14.dp))

            // Compact 3x4 keypad for sheet
            val padRows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "⌫")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                padRows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { label ->
                            Surface(
                                modifier = Modifier
                                    .width(86.dp)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        errorText = null
                                        when (label) {
                                            "C" -> {
                                                firstPin = ""
                                                confirmPin = ""
                                                step = 1
                                            }
                                            "⌫" -> {
                                                if (step == 1) firstPin = firstPin.dropLast(1)
                                                else confirmPin = confirmPin.dropLast(1)
                                            }
                                            else -> {
                                                if (step == 1 && firstPin.length < VYB_PIN_LENGTH) {
                                                    firstPin += label
                                                    if (firstPin.length == VYB_PIN_LENGTH) {
                                                        step = 2
                                                    }
                                                } else if (step == 2 && confirmPin.length < VYB_PIN_LENGTH) {
                                                    confirmPin += label
                                                    if (confirmPin.length == VYB_PIN_LENGTH) {
                                                        if (confirmPin == firstPin) {
                                                            onSavePin(firstPin, useBiometrics, selectedTimeoutSec)
                                                        } else {
                                                            errorText = "Los PIN no coinciden. Inténtalo de nuevo."
                                                            firstPin = ""
                                                            confirmPin = ""
                                                            step = 1
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = vybColors.subtleSurface,
                                border = BorderStroke(1.dp, vybColors.hairlineBorder)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = vybColors.hairlineBorder)
            Spacer(Modifier.height(10.dp))

            if (hardwareBioAvailable) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Desbloqueo biométrico", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Huella o reconocimiento facial del sistema", style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                        }
                    }
                    Switch(checked = useBiometrics, onCheckedChange = { useBiometrics = it })
                }
                Spacer(Modifier.height(8.dp))
            }

            Text(
                text = "Tiempo de autobloqueo al salir de VYB",
                style = MaterialTheme.typography.labelMedium,
                color = vybColors.secondaryText,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppLockTimeoutOption.entries.forEach { opt ->
                    FilterChip(
                        selected = selectedTimeoutSec == opt.seconds,
                        onClick = { selectedTimeoutSec = opt.seconds },
                        label = { Text(opt.label) }
                    )
                }
            }

            if (isAppLockCurrentlyEnabled) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onDisableAppLock,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Desactivar bloqueo con PIN",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * WhatsApp/Signal-style 60-digit cryptographic verification dialog for a conversation.
 */
@Composable
fun VybSafetyCodeDialog(
    chatTitle: String,
    chatId: String,
    participantUids: List<String>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val safetyBlocks = remember(chatId, participantUids) {
        VybCryptoVault.computeChatSafetyCode(chatId, participantUids)
    }
    var copied by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, vybColors.hairlineBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(vybColors.sageContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = vybColors.sageGreen,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Código de seguridad",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Verifica que este código de 60 dígitos coincida en el dispositivo de $chatTitle.",
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = vybColors.subtleSurface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        safetyBlocks.chunked(3).forEach { rowBlocks ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                rowBlocks.forEach { block ->
                                    Text(
                                        text = block,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        letterSpacing = 1.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SecurityBadgeLine("Transporte HTTPS/TLS estricto sin tráfico en texto plano")
                    SecurityBadgeLine("Aislamiento de lectura/escritura verificado por participantes")
                    SecurityBadgeLine("Protección Play Integrity / Firebase App Check")
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(
                                ClipData.newPlainText("Código de seguridad VYB", safetyBlocks.joinToString(" "))
                            )
                            copied = true
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (copied) "Copiado" else "Copiar")
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Listo")
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityBadgeLine(text: String) {
    val vybColors = LocalVybColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = vybColors.sageGreen,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = vybColors.secondaryText
        )
    }
}

/**
 * Collapsible Locked Chats Vault banner displayed at the top of the Chats list.
 */
@Composable
fun LockedChatsVaultBanner(
    lockedCount: Int,
    isVaultUnlocked: Boolean,
    onToggleVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (lockedCount <= 0) return
    val vybColors = LocalVybColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggleVault)
            .testTag("locked_chats_vault_banner"),
        shape = RoundedCornerShape(18.dp),
        color = if (isVaultUnlocked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else vybColors.subtleSurface,
        border = BorderStroke(
            1.dp,
            if (isVaultUnlocked) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else vybColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isVaultUnlocked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Chats protegidos ($lockedCount)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isVaultUnlocked) {
                        "Bóveda abierta · Toca aquí para volver a bloquear"
                    } else {
                        "Ocultos con PIN / Biometría · Toca para desbloquear"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vybColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = vybColors.secondaryText
            )
        }
    }
}

/**
 * Interactive VYB Security Center ("VYB Shield") card for Profile -> Privacidad y seguridad.
 */
@Composable
fun VybSecurityCenterCard(
    healthReport: SecurityHealthReport,
    appLockEnabled: Boolean,
    biometricUnlockEnabled: Boolean,
    appLockTimeoutSec: Long,
    screenshotProtectionEnabled: Boolean,
    hideNotificationPreviews: Boolean,
    lockedChatsCount: Int,
    onOpenPinSetup: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onSelectTimeoutSec: (Long) -> Unit,
    onToggleScreenshotProtection: (Boolean) -> Unit,
    onToggleHideNotificationPreviews: (Boolean) -> Unit,
    onWipeLocalCache: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val canUseBio = remember(context) { VybSecurityManager.canUseNativeBiometrics(context) }

    val scoreColor = when {
        healthReport.scorePercent >= 80 -> vybColors.sageGreen
        healthReport.scorePercent >= 50 -> Color(0xFFF59E0B)
        else -> MaterialTheme.colorScheme.error
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vyb_security_center_card"),
        shape = RoundedCornerShape(22.dp),
        color = vybColors.subtleSurface,
        border = BorderStroke(1.dp, vybColors.hairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Shield Score Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(scoreColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = scoreColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Centro de Seguridad VYB Shield",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${healthReport.levelLabel} · ${healthReport.scorePercent}% protegido",
                        style = MaterialTheme.typography.bodySmall,
                        color = scoreColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (healthReport.scorePercent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = scoreColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            // Compact Security Health Checks
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                healthReport.checks.forEach { check ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (check.passed) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = if (check.passed) vybColors.sageGreen else Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = check.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = check.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = vybColors.hairlineBorder)

            // 1. App Lock & PIN Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenPinSetup)
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (appLockEnabled) "Bloqueo con PIN activo" else "Activar bloqueo con PIN",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (appLockEnabled) {
                            "Autobloqueo: ${AppLockTimeoutOption.fromSeconds(appLockTimeoutSec).label} · Toca para editar"
                        } else {
                            "Protege tu app y la bóveda de chats ($lockedChatsCount protegidos)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = vybColors.secondaryText
                )
            }

            if (appLockEnabled) {
                if (canUseBio) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text("Desbloquear con biometría", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text("Huella dactilar o rostro del dispositivo", style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                            }
                        }
                        Switch(checked = biometricUnlockEnabled, onCheckedChange = onToggleBiometric)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLockTimeoutOption.entries.forEach { opt ->
                        FilterChip(
                            selected = appLockTimeoutSec == opt.seconds,
                            onClick = { onSelectTimeoutSec(opt.seconds) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }

            // 2. Anti-Screenshot Shield (FLAG_SECURE)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenLockPortrait,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text("Protección anti-capturas", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Impide capturas, grabaciones y vista previa en apps recientes", style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                    }
                }
                Switch(
                    checked = screenshotProtectionEnabled,
                    onCheckedChange = onToggleScreenshotProtection
                )
            }

            // 3. Hide Notification Previews (Client + Server-side Cloud Functions)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text("Ocultar contenido en notificaciones", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("Oculta nombre y mensaje desde el servidor y pantalla bloqueada", style = MaterialTheme.typography.bodySmall, color = vybColors.secondaryText)
                    }
                }
                Switch(
                    checked = hideNotificationPreviews,
                    onCheckedChange = onToggleHideNotificationPreviews
                )
            }

            HorizontalDivider(color = vybColors.hairlineBorder)

            // 4. Local Encrypted Vault & Wipe Sensitive Cache
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bóveda local AES-256 Keystore",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Cola offline cifrada en hardware y copias en la nube desactivadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onWipeLocalCache,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = ButtonDefaults.ContentPadding
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Limpiar caché")
                }
            }
        }
    }
}
