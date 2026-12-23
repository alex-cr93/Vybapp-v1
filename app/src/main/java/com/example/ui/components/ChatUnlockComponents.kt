package com.example.ui.components

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import com.example.core.LocationHelper
import com.example.core.MessageUnlockEvaluator
import com.example.core.UnlockPlaceChoice
import com.example.data.model.MessageUnlockConfig
import com.example.data.model.MessageUnlockType
import com.example.ui.theme.LocalVybColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Floating mini menu anchored right above the Send button on 400ms long-press.
 * Provides direct Bomb Message timer options (for text messages) alongside Locked Message.
 */
@Composable
fun SendLongPressQuickMenu(
    visible: Boolean,
    selectedBombSec: Int? = null,
    onDismiss: () -> Unit,
    onSelectBombDurationAndSend: (Int) -> Unit = {},
    onOpenCustomBombDialog: () -> Unit = {},
    onClearBombMode: () -> Unit = {},
    onSelectLockedMessage: () -> Unit
) {
    if (!visible) return
    val density = LocalDensity.current
    val yOffsetPx = with(density) { (-62).dp.roundToPx() }
    val vybColors = LocalVybColors.current
    val bombPresets = listOf(5, 15, 30, 60)

    Popup(
        alignment = Alignment.BottomEnd,
        offset = IntOffset(0, yOffsetPx),
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, vybColors.hairlineBorder),
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(min = 248.dp, max = 296.dp)
                .testTag("send_long_press_menu")
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                // Bomb Message section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "💣",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Mensaje bomba",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (selectedBombSec != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        onDismiss()
                                        onClearBombMode()
                                    }
                                    .testTag("send_menu_bomb_clear")
                            ) {
                                Text(
                                    text = "Quitar ${selectedBombSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bombPresets.forEach { secs ->
                            val isSelected = selectedBombSec == secs
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (vybColors.isDark) 0.16f else 0.11f
                                    )
                                },
                                border = BorderStroke(
                                    0.85.dp,
                                    MaterialTheme.colorScheme.primary.copy(
                                        alpha = if (isSelected) 0.9f else 0.35f
                                    )
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onDismiss()
                                        onSelectBombDurationAndSend(secs)
                                    }
                                    .testTag("send_menu_bomb_${secs}s")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${secs}s",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(
                                    alpha = if (vybColors.isDark) 0.45f else 0.7f
                                )
                            )
                            .clickable {
                                onDismiss()
                                onOpenCustomBombDialog()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("send_menu_bomb_custom"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tiempo personalizado...",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "⏱",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    thickness = 0.75.dp,
                    color = vybColors.hairlineBorder
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable {
                            onDismiss()
                            onSelectLockedMessage()
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("send_menu_locked_message"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "🔑",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Mensaje con llave",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Dismissible first-time tooltip shown above the Send/action button until dismissed or used.
 */
@Composable
fun SendLongPressFirstTimeTooltip(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            border = BorderStroke(0.75.dp, vybColors.hairlineBorder.copy(alpha = 0.35f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .testTag("send_long_press_tooltip")
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Mantén presionado Enviar para Mensaje Bomba o con llave",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_long_press_tooltip_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar aviso",
                        tint = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact active-mode bar displayed above the composer when the user arms
 * Mensaje con Llave before typing their message.
 */
@Composable
fun ActiveComposeUnlockModeBar(
    config: MessageUnlockConfig,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val emoji = "🔑"
    val label = MessageUnlockEvaluator.formatCompactClosedLine(config)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (vybColors.isDark) 0.34f else 0.72f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("composer_active_unlock_mode_bar")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = emoji, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("composer_clear_unlock_mode")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Quitar modo especial",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private enum class LockSheetMode(val unlockType: String, val chipLabel: String) {
    TIME(MessageUnlockType.TIME, "⏱️ Solo Tiempo"),
    LOCATION(MessageUnlockType.LOCATION, "📍 Solo Lugar"),
    BOTH(MessageUnlockType.TIME_AND_LOCATION, "⏱️ + 📍 Tiempo y Lugar")
}

/**
 * Minimalist Material 3 Bottom Sheet to configure a "Mensaje con llave" (Time, Location, or Both).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockedMessageConfigSheet(
    isTransformMode: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (MessageUnlockConfig) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val vybColors = LocalVybColors.current

    var selectedMode by remember { mutableStateOf(LockSheetMode.TIME) }
    var targetTimestampMs by remember {
        mutableLongStateOf(MessageUnlockEvaluator.computeOneHourShortcutMs())
    }
    var locationQuery by remember { mutableStateOf("") }
    var placeSuggestions by remember {
        mutableStateOf(MessageUnlockEvaluator.searchLocalPlaces("", limit = 5))
    }
    var selectedPlace by remember { mutableStateOf<UnlockPlaceChoice?>(null) }
    var radiusMeters by remember { mutableIntStateOf(100) }
    var isFetchingCurrentGps by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }

    val crLocale = remember {
        Locale.Builder().setLanguage("es").setRegion("CR").build()
    }
    val dateFmt = remember(crLocale) { SimpleDateFormat("EEE, d MMM yyyy", crLocale) }
    val timeFmt = remember(crLocale) { SimpleDateFormat("h:mm a", crLocale) }

    fun fetchCurrentGpsPlace() {
        scope.launch {
            isFetchingCurrentGps = true
            locationError = null
            val res = LocationHelper(context).fetchPrivateLocation()
            isFetchingCurrentGps = false
            if (res.isSuccess) {
                val info = res.getOrThrow()
                val shortName = info.areaLabel.substringBefore(",").trim().ifBlank { "Mi ubicación" }
                selectedPlace = UnlockPlaceChoice(
                    label = shortName,
                    subtitle = info.areaLabel,
                    latitude = info.latitude,
                    longitude = info.longitude
                )
                locationQuery = shortName
            } else {
                locationError = res.exceptionOrNull()?.localizedMessage
                    ?: "No se pudo obtener tu ubicación actual."
            }
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentGpsPlace()
        } else {
            locationError = "Necesitas permitir el acceso a la ubicación para usar tu posición actual."
        }
    }

    LaunchedEffect(locationQuery) {
        delay(180L)
        placeSuggestions = MessageUnlockEvaluator.searchPlacesWithCoordinates(
            context = context,
            query = locationQuery,
            limit = 5
        )
    }

    val needsTime = selectedMode == LockSheetMode.TIME || selectedMode == LockSheetMode.BOTH
    val needsLocation = selectedMode == LockSheetMode.LOCATION || selectedMode == LockSheetMode.BOTH
    val isTimeValid = !needsTime || targetTimestampMs > System.currentTimeMillis() + 30_000L
    val isLocationValid = !needsLocation || selectedPlace != null
    val canConfirm = isTimeValid && isLocationValid

    val draftConfig = remember(selectedMode, targetTimestampMs, selectedPlace, radiusMeters) {
        MessageUnlockConfig(
            type = selectedMode.unlockType,
            unlockTimestamp = if (needsTime) targetTimestampMs else null,
            targetLat = if (needsLocation) selectedPlace?.latitude else null,
            targetLng = if (needsLocation) selectedPlace?.longitude else null,
            radiusMeters = if (needsLocation) radiusMeters else null,
            targetLabel = if (needsLocation) selectedPlace?.label else null,
            isUnlocked = false
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .testTag("locked_message_config_sheet"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isTransformMode) "Aplicar llave al mensaje" else "Mensaje con llave",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Define cuándo o dónde podrá abrirse",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            // 3 selectable chips at the top
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LockSheetMode.entries.forEach { mode ->
                    val selected = selectedMode == mode
                    val chipTag = when (mode) {
                        LockSheetMode.TIME -> "locked_chip_time"
                        LockSheetMode.LOCATION -> "locked_chip_location"
                        LockSheetMode.BOTH -> "locked_chip_both"
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMode = mode },
                        label = {
                            Text(
                                text = mode.chipLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .testTag(chipTag)
                    )
                }
            }

            // TIME SECTION
            AnimatedVisibility(visible = needsTime) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Fecha y hora de apertura",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        // Quick shortcuts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    targetTimestampMs = MessageUnlockEvaluator.computeOneHourShortcutMs()
                                },
                                label = { Text("En 1 hora") },
                                modifier = Modifier.testTag("locked_shortcut_1h")
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    targetTimestampMs = MessageUnlockEvaluator.computeTodaySixPmOrTomorrowMs()
                                },
                                label = { Text("Hoy 6:00 p.m.") },
                                modifier = Modifier.testTag("locked_shortcut_6pm")
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    targetTimestampMs = MessageUnlockEvaluator.computeTomorrowEightAmMs()
                                },
                                label = { Text("Mañana 8:00 a.m.") },
                                modifier = Modifier.testTag("locked_shortcut_tomorrow_8am")
                            )
                        }

                        // Native Date & Time selectors
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val cal = Calendar.getInstance().apply { timeInMillis = targetTimestampMs }
                                    val dlg = DatePickerDialog(
                                        context,
                                        { _, year, month, day ->
                                            val updated = Calendar.getInstance().apply {
                                                timeInMillis = targetTimestampMs
                                                set(Calendar.YEAR, year)
                                                set(Calendar.MONTH, month)
                                                set(Calendar.DAY_OF_MONTH, day)
                                            }
                                            targetTimestampMs = updated.timeInMillis
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    )
                                    dlg.datePicker.minDate = System.currentTimeMillis() - 60_000L
                                    dlg.show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("locked_pick_date_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CalendarMonth,
                                    contentDescription = "Elegir fecha",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = dateFmt.format(Date(targetTimestampMs)),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    val cal = Calendar.getInstance().apply { timeInMillis = targetTimestampMs }
                                    TimePickerDialog(
                                        context,
                                        { _, hour, minute ->
                                            val updated = Calendar.getInstance().apply {
                                                timeInMillis = targetTimestampMs
                                                set(Calendar.HOUR_OF_DAY, hour)
                                                set(Calendar.MINUTE, minute)
                                                set(Calendar.SECOND, 0)
                                                set(Calendar.MILLISECOND, 0)
                                            }
                                            targetTimestampMs = updated.timeInMillis
                                        },
                                        cal.get(Calendar.HOUR_OF_DAY),
                                        cal.get(Calendar.MINUTE),
                                        false
                                    ).show()
                                },
                                modifier = Modifier
                                    .weight(0.85f)
                                    .heightIn(min = 48.dp)
                                    .testTag("locked_pick_time_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccessTime,
                                    contentDescription = "Elegir hora",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = timeFmt.format(Date(targetTimestampMs)),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        if (!isTimeValid) {
                            Text(
                                text = "Selecciona una fecha y hora futura.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // LOCATION SECTION
            AnimatedVisibility(visible = needsLocation) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Ubicación destino",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedButton(
                                onClick = {
                                    val fine = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val coarse = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (fine || coarse) {
                                        fetchCurrentGpsPlace()
                                    } else {
                                        gpsPermissionLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.ACCESS_FINE_LOCATION,
                                                Manifest.permission.ACCESS_COARSE_LOCATION
                                            )
                                        )
                                    }
                                },
                                enabled = !isFetchingCurrentGps,
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .testTag("locked_use_my_gps_btn")
                            ) {
                                if (isFetchingCurrentGps) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.MyLocation,
                                        contentDescription = "Usar mi ubicación actual",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                Text("Mi GPS", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        OutlinedTextField(
                            value = locationQuery,
                            onValueChange = { locationQuery = it },
                            singleLine = true,
                            placeholder = { Text("Buscar lugar (ej. Cartago, San José)") },
                            leadingIcon = {
                                Icon(Icons.Filled.Search, contentDescription = null)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("locked_location_search")
                        )

                        if (locationError != null) {
                            Text(
                                text = locationError.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        // Quick suggestions list
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            placeSuggestions.take(4).forEach { place ->
                                val isChosen = selectedPlace?.label == place.label &&
                                    selectedPlace?.latitude == place.latitude
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isChosen) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        width = if (isChosen) 1.2.dp else 0.6.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            selectedPlace = place
                                            locationQuery = place.label
                                            locationError = null
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = if (isChosen) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = place.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = place.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Radius selector in meters
                        Text(
                            text = "Radio de apertura",
                            style = MaterialTheme.typography.labelMedium,
                            color = vybColors.secondaryText
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val radii = listOf(50, 100, 250, 500, 1000)
                            radii.forEach { meters ->
                                val label = if (meters >= 1000) "${meters / 1000} km" else "$meters m"
                                FilterChip(
                                    selected = radiusMeters == meters,
                                    onClick = { radiusMeters = meters },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("locked_radius_$meters")
                                )
                            }
                        }
                    }
                }
            }

            // Live single-line capsule preview
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = MessageUnlockEvaluator.formatCompactClosedLine(draftConfig),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Confirm CTA
            Button(
                onClick = { if (canConfirm) onConfirm(draftConfig) },
                enabled = canConfirm,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("locked_confirm_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isTransformMode) "Aplicar llave" else "Enviar con llave",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

private val EaseOutCubicEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

private fun triggerSubtleLockRejectVibration(context: Context) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(26L, 88))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(26L, 88))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(24L)
            }
        }
    }
}

/**
 * Clean single-bubble integrated card for "Mensaje con llave" (Time / Location locked):
 * - Zero nested double-box: integrates naturally inside the chat bubble with crisp 2-line hierarchy.
 * - Left: 42dp luminous lock medallion with proportional unclipped animated padlock.
 * - Early tap: 250 ms horizontal padlock shake + gentle haptic pulse + animated inline status hint.
 * - Unlock sequence:
 *   1. Padlock arch lifts & pivots smoothly inside safe bounds while medallion glows emerald.
 *   2. Soft radial glow burst + diagonal silk light sweep glide across the bubble.
 *   3. Smoothly morphs (opacity + scale 0.96f -> 1.0f) into the unlocked message content.
 */
@Composable
fun LockedMessageCapsuleContent(
    messageId: String,
    config: MessageUnlockConfig,
    isMine: Boolean,
    useDarkGlassForeground: Boolean,
    nowMs: Long,
    currentUserCoords: Pair<Double, Double>?,
    isCheckingLocation: Boolean,
    isUnlockingAnimation: Boolean,
    isSenderPreviewExpanded: Boolean,
    onToggleSenderPreview: () -> Unit,
    onTapCapsule: () -> Unit,
    senderPreviewTextContent: @Composable () -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val vybColors = LocalVybColors.current

    val evaluation = remember(config, nowMs, currentUserCoords) {
        MessageUnlockEvaluator.evaluate(
            config = config,
            nowMs = nowMs,
            currentLat = currentUserCoords?.first,
            currentLng = currentUserCoords?.second
        )
    }
    val isReadyForReceiver = !isMine && evaluation.canUnlockNow
    val conditionLine = remember(config, nowMs, isReadyForReceiver) {
        MessageUnlockEvaluator.formatCompactClosedLine(
            config = config,
            nowMs = nowMs,
            isReadyForReceiver = isReadyForReceiver
        )
    }

    var shakeNonce by remember(messageId) { mutableIntStateOf(0) }
    var earlyTapHintText by remember(messageId) { mutableStateOf<String?>(null) }

    LaunchedEffect(shakeNonce) {
        if (shakeNonce > 0) {
            delay(2_200L)
            earlyTapHintText = null
        }
    }

    // Unlock glow burst & diagonal sheen sweep
    val unlockGlowProgress = remember(messageId) { Animatable(0f) }
    val shimmerSweep = remember(messageId) { Animatable(-0.4f) }
    LaunchedEffect(isUnlockingAnimation) {
        if (isUnlockingAnimation) {
            unlockGlowProgress.snapTo(0f)
            shimmerSweep.snapTo(-0.35f)
            launch {
                unlockGlowProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 420, easing = EaseOutCubicEasing)
                )
            }
            launch {
                delay(80L)
                shimmerSweep.animateTo(
                    targetValue = 1.35f,
                    animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                )
            }
        } else {
            unlockGlowProgress.snapTo(0f)
            shimmerSweep.snapTo(-0.4f)
        }
    }

    val lockBadgeBg by animateColorAsState(
        targetValue = when {
            isUnlockingAnimation -> Color(0xFF10B981)
            isReadyForReceiver -> MaterialTheme.colorScheme.primary
            useDarkGlassForeground -> Color.White.copy(alpha = 0.22f)
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = tween(220),
        label = "lock_badge_bg"
    )
    val lockBadgeRing = when {
        isUnlockingAnimation -> Color(0xFF6EE7B7).copy(alpha = 0.85f)
        isReadyForReceiver -> Color.White.copy(alpha = 0.45f)
        useDarkGlassForeground -> Color.White.copy(alpha = 0.34f)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
    }
    val lockIconTint = when {
        isUnlockingAnimation || isReadyForReceiver -> Color.White
        useDarkGlassForeground -> Color.White
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val titleColor = if (useDarkGlassForeground) Color.White else MaterialTheme.colorScheme.onSurface
    val subtitleColor = if (useDarkGlassForeground) {
        Color.White.copy(alpha = 0.82f)
    } else {
        vybColors.secondaryText
    }
    val statusTitle = when {
        isUnlockingAnimation -> "Desbloqueando..."
        isReadyForReceiver -> "Listo para abrir"
        else -> "Mensaje con candado"
    }

    Column(
        modifier = Modifier
            .widthIn(min = 210.dp, max = 276.dp)
            .testTag("locked_capsule_$messageId"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !isUnlockingAnimation) {
                    if (!evaluation.canUnlockNow) {
                        shakeNonce += 1
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerSubtleLockRejectVibration(context)
                        earlyTapHintText = "Aún cerrado · ${MessageUnlockEvaluator.formatBlockedFeedback(config, evaluation)}"
                    }
                    onTapCapsule()
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Clean circular lock medallion with soft expanding glow ring on unlock
                    Box(
                        modifier = Modifier.size(44.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUnlockingAnimation && unlockGlowProgress.value > 0.01f) {
                            val glowT = unlockGlowProgress.value
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val burstRadius = size.minDimension * (0.45f + 0.55f * glowT)
                                val burstAlpha = (1f - glowT).coerceIn(0f, 1f) * 0.55f
                                drawCircle(
                                    color = Color(0xFF34D399).copy(alpha = burstAlpha),
                                    radius = burstRadius
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(lockBadgeBg)
                                .border(1.dp, lockBadgeRing, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCheckingLocation && config.requiresLocation() && !isUnlockingAnimation) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = lockIconTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                val tintArgb = lockIconTint.toArgb()
                                val bgArgb = lockBadgeBg.toArgb()
                                AndroidView(
                                    factory = { ctx ->
                                        LockUnlockAnimatorView(ctx).apply {
                                            configure(
                                                isUnlocking = isUnlockingAnimation,
                                                isReadyForReceiver = isReadyForReceiver,
                                                tintColor = tintArgb,
                                                badgeBgColor = bgArgb,
                                                shakeNonce = shakeNonce
                                            )
                                        }
                                    },
                                    update = { view ->
                                        view.configure(
                                            isUnlocking = isUnlockingAnimation,
                                            isReadyForReceiver = isReadyForReceiver,
                                            tintColor = tintArgb,
                                            badgeBgColor = bgArgb,
                                            shakeNonce = shakeNonce
                                        )
                                    },
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = statusTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = conditionLine,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isReadyForReceiver) FontWeight.SemiBold else FontWeight.Normal,
                            color = subtitleColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isMine) {
                        IconButton(
                            onClick = onToggleSenderPreview,
                            modifier = Modifier.testTag("sender_quick_preview_$messageId")
                        ) {
                            Icon(
                                imageVector = if (isSenderPreviewExpanded) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = if (isSenderPreviewExpanded) {
                                    "Ocultar vista previa"
                                } else {
                                    "Vista previa rápida"
                                },
                                tint = if (useDarkGlassForeground) {
                                    Color.White.copy(alpha = 0.88f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Clean animated status feedback when tapped before unlock time/place
                AnimatedVisibility(
                    visible = earlyTapHintText != null && !isUnlockingAnimation,
                    enter = fadeIn(tween(160)) + expandVertically(tween(180)),
                    exit = fadeOut(tween(240)) + shrinkVertically(tween(200))
                ) {
                    Text(
                        text = earlyTapHintText.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (useDarkGlassForeground) {
                            Color.White.copy(alpha = 0.92f)
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 56.dp, end = 4.dp, bottom = 2.dp)
                    )
                }
            }

            // Soft diagonal silk light sweep during unlock
            if (isUnlockingAnimation && shimmerSweep.value in -0.34f..1.34f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val t = shimmerSweep.value
                    val bandW = size.width * 0.45f
                    val startX = t * (size.width + bandW) - bandW
                    val sheenColor = if (useDarkGlassForeground || vybColors.isDark) {
                        Color.White.copy(alpha = 0.36f)
                    } else {
                        Color.White.copy(alpha = 0.68f)
                    }
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                sheenColor,
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + bandW, size.height * 0.75f)
                        )
                    )
                }
            }
        }

        AnimatedVisibility(visible = isMine && isSenderPreviewExpanded) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (useDarkGlassForeground) {
                    Color.Black.copy(alpha = 0.22f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sender_quick_preview_body_$messageId")
            ) {
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    senderPreviewTextContent()
                }
            }
        }
    }
}
