package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.core.MediaDateExtractor
import com.example.core.VoicePlaybackManager
import com.example.core.VoiceRecorderSession
import com.example.core.formatVoiceDuration
import com.example.data.model.SavedContact
import com.example.data.model.SpectrumMemory
import com.example.data.model.SpectrumMemoryType
import com.example.data.model.SpectrumTimelineLogic
import com.example.data.model.SpectrumVisibility
import com.example.data.model.SpectrumYearRecap
import com.example.ui.theme.LocalVybColors
import java.io.File
import java.util.Calendar
import java.util.TimeZone
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EspectroUploadBottomSheet(
    defaultYear: Int,
    defaultMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    closeCircleCount: Int,
    isUploading: Boolean,
    uploadProgress: Float,
    onUploadMedia: (
        type: SpectrumMemoryType,
        uri: Uri,
        year: Int,
        month: Int,
        day: Int,
        visibility: SpectrumVisibility,
        caption: String?,
        chapterTitle: String?
    ) -> Unit,
    onUploadAudio: (
        file: File,
        durationSec: Int,
        year: Int,
        month: Int,
        day: Int,
        visibility: SpectrumVisibility,
        caption: String?,
        chapterTitle: String?
    ) -> Unit,
    onOpenCloseCircle: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember { mutableStateOf(SpectrumMemoryType.PHOTO) }
    var selectedMediaUri by remember { mutableStateOf<Uri?>(null) }

    // Audio recording + mandatory review state
    val recorder = remember { VoiceRecorderSession(context) }
    val previewPlayer = remember { VoicePlaybackManager() }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSec by remember { mutableIntStateOf(0) }
    var recordedAudioFile by remember { mutableStateOf<File?>(null) }
    var recordedDurationSec by remember { mutableIntStateOf(0) }
    var isPlayingReview by remember { mutableStateOf(false) }
    var audioPermissionDenied by remember { mutableStateOf(false) }

    // Date defaults to the active Espectro VYB month & year (supports 1950..2100)
    val nowCal = remember { Calendar.getInstance() }
    val safeInitialYear = defaultYear.coerceIn(SpectrumTimelineLogic.MIN_YEAR, SpectrumTimelineLogic.MAX_YEAR)
    val safeInitialMonth = defaultMonth.coerceIn(1, 12)
    val maxDayInInitialMonth = remember(safeInitialYear, safeInitialMonth) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, safeInitialYear)
            set(Calendar.MONTH, safeInitialMonth - 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }
    var pickedYear by remember { mutableIntStateOf(safeInitialYear) }
    var pickedMonth by remember { mutableIntStateOf(safeInitialMonth) }
    var pickedDay by remember { mutableIntStateOf(nowCal.get(Calendar.DAY_OF_MONTH).coerceIn(1, maxDayInInitialMonth)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var autoDetectedDateSource by remember { mutableStateOf<MediaDateExtractor.Source?>(null) }
    var isDetectingDate by remember { mutableStateOf(false) }

    var selectedVisibility by remember { mutableStateOf(SpectrumVisibility.PUBLIC) }
    var chapterTitle by remember { mutableStateOf("") }

    LaunchedEffect(selectedMediaUri, selectedType) {
        val uri = selectedMediaUri
        if (uri == null || selectedType == SpectrumMemoryType.AUDIO) {
            isDetectingDate = false
            autoDetectedDateSource = null
            return@LaunchedEffect
        }
        isDetectingDate = true
        val extracted = MediaDateExtractor.extractCaptureDate(
            context = context,
            uri = uri,
            isVideo = selectedType == SpectrumMemoryType.MOMENT
        )
        if (extracted != null) {
            pickedYear = extracted.year
            pickedMonth = extracted.month
            pickedDay = extracted.day
            autoDetectedDateSource = extracted.source
        } else {
            autoDetectedDateSource = null
        }
        isDetectingDate = false
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedMediaUri = uri
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        audioPermissionDenied = !granted
        if (granted) {
            previewPlayer.stop()
            isPlayingReview = false
            runCatching { recordedAudioFile?.delete() }
            recordedAudioFile = null
            if (recorder.start().isSuccess) {
                recordingSec = 0
                isRecording = true
            }
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording) {
                delay(1000L)
                recordingSec += 1
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            previewPlayer.stop()
        }
    }

    val accentColor = selectedType.accentColor()

    ModalBottomSheet(
        onDismissRequest = { if (!isUploading) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .testTag("espectro_upload_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Subir al Espectro VYB",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // 1. Type selector: Foto | Momento | Audio
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpectrumMemoryType.entries.forEach { type ->
                    val active = selectedType == type
                    val chipColor = type.accentColor()
                    Surface(
                        onClick = {
                            if (!isUploading && selectedType != type) {
                                selectedType = type
                                selectedMediaUri = null
                                previewPlayer.stop()
                                isPlayingReview = false
                                if (isRecording) {
                                    recorder.cancel()
                                    isRecording = false
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) chipColor.copy(alpha = 0.20f) else vybColors.nestedSurface,
                        border = BorderStroke(
                            width = if (active) 1.5.dp else 1.dp,
                            color = if (active) chipColor else vybColors.hairlineBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("espectro_upload_type_${type.key}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = when (type) {
                                    SpectrumMemoryType.PHOTO -> Icons.Filled.PhotoLibrary
                                    SpectrumMemoryType.MOMENT -> Icons.Filled.Videocam
                                    SpectrumMemoryType.AUDIO -> Icons.Filled.Mic
                                },
                                contentDescription = null,
                                tint = if (active) chipColor else vybColors.secondaryText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = type.singularLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onSurface else vybColors.secondaryText
                            )
                        }
                    }
                }
            }

            // 2. Media picker OR Audio recorder with mandatory Review step
            when (selectedType) {
                SpectrumMemoryType.PHOTO, SpectrumMemoryType.MOMENT -> {
                    val isMoment = selectedType == SpectrumMemoryType.MOMENT
                    FilledTonalButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(
                                    if (isMoment) ActivityResultContracts.PickVisualMedia.VideoOnly
                                    else ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
                            )
                        },
                        enabled = !isUploading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("espectro_pick_media_button")
                    ) {
                        Icon(
                            imageVector = if (isMoment) Icons.Filled.Videocam else Icons.Filled.PhotoLibrary,
                            contentDescription = null,
                            tint = accentColor
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when {
                                selectedMediaUri != null && isMoment -> "Momento seleccionado ✓ (Cambiar)"
                                selectedMediaUri != null -> "Foto seleccionada ✓ (Cambiar)"
                                isMoment -> "Elegir video para Momento"
                                else -> "Elegir foto de tu galería"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                SpectrumMemoryType.AUDIO -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SpectrumAudioCyan.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, SpectrumAudioCyan.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("espectro_audio_recorder_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            when {
                                // Step A: Recording live
                                isRecording -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                val result = recorder.stopAndFinalize()
                                                isRecording = false
                                                if (result != null) {
                                                    recordedAudioFile = result.first
                                                    recordedDurationSec = result.second
                                                }
                                            },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("espectro_audio_stop_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Stop,
                                                    contentDescription = "Detener grabación",
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Grabando cápsula sonora… ${formatVoiceDuration(recordingSec)}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = SpectrumAudioCyan
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            AnimatedAudioEqualizerBars(
                                                isPlaying = true,
                                                barColor = SpectrumAudioCyan,
                                                barCount = 16,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(22.dp)
                                            )
                                        }
                                    }
                                }

                                // Step B: Mandatory Review Step (Listen / Discard & Re-record before publishing!)
                                recordedAudioFile != null -> {
                                    Text(
                                        text = "Revisar cápsula sonora antes de publicar",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SpectrumAudioCyan
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                val file = recordedAudioFile ?: return@Surface
                                                if (isPlayingReview) {
                                                    previewPlayer.stop()
                                                    isPlayingReview = false
                                                } else {
                                                    previewPlayer.play(
                                                        key = "review_audio",
                                                        file = file,
                                                        onPreparedDurationMs = { isPlayingReview = true },
                                                        onCompleted = { isPlayingReview = false },
                                                        onError = { isPlayingReview = false }
                                                    )
                                                }
                                            },
                                            shape = CircleShape,
                                            color = SpectrumAudioCyan,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("espectro_audio_review_play_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isPlayingReview) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                    contentDescription = if (isPlayingReview) "Pausar revisión" else "Escuchar grabación",
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            AnimatedAudioEqualizerBars(
                                                isPlaying = isPlayingReview,
                                                barColor = SpectrumAudioCyan,
                                                barCount = 14,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(24.dp)
                                            )
                                            Text(
                                                text = "Duración: ${formatVoiceDuration(recordedDurationSec)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.secondaryText
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                previewPlayer.stop()
                                                isPlayingReview = false
                                                runCatching { recordedAudioFile?.delete() }
                                                recordedAudioFile = null
                                                recordedDurationSec = 0
                                            },
                                            enabled = !isUploading,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("espectro_audio_discard_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Rehacer", maxLines = 1)
                                        }
                                    }
                                }

                                // Step C: Ready to record
                                else -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            onClick = {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) {
                                                    audioPermissionDenied = false
                                                    if (recorder.start().isSuccess) {
                                                        recordingSec = 0
                                                        isRecording = true
                                                    }
                                                } else {
                                                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                }
                                            },
                                            shape = CircleShape,
                                            color = SpectrumAudioCyan,
                                            modifier = Modifier
                                                .size(50.dp)
                                                .testTag("espectro_audio_record_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = "Grabar cápsula sonora",
                                                    tint = Color.White
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Grabar Mini Cápsula Sonora",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (audioPermissionDenied) {
                                                    "Activa el permiso de micrófono para grabar tu cápsula."
                                                } else {
                                                    "Podrás escucharla o rehacerla antes de publicarla."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (audioPermissionDenied) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    vybColors.secondaryText
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Date selector (auto-detected from EXIF/video metadata when available, always editable)
            Surface(
                onClick = { if (!isUploading) showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = vybColors.nestedSurface,
                border = BorderStroke(
                    1.dp,
                    if (autoDetectedDateSource != null) accentColor.copy(alpha = 0.55f) else vybColors.hairlineBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("espectro_upload_date_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Fecha: $pickedDay de ${SpectrumTimelineLogic.spanishMonthFull(pickedMonth)} $pickedYear",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitleText = when {
                                isDetectingDate -> "Detectando fecha del archivo…"
                                autoDetectedDateSource != null -> "Fecha detectada automáticamente"
                                else -> "Toca para ajustar la fecha"
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (autoDetectedDateSource != null) accentColor else vybColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("espectro_upload_date_source_label")
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Cambiar",
                        style = MaterialTheme.typography.labelMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 4. Optional Chapter above the wave
            OutlinedTextField(
                value = chapterTitle,
                onValueChange = { if (it.length <= 60) chapterTitle = it },
                label = { Text("Capítulo sobre la onda (opcional)") },
                placeholder = { Text("Ej. Escapada al mar, Fin de año…") },
                singleLine = true,
                enabled = !isUploading,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("espectro_upload_chapter_input")
            )

            // 5. Privacy Selector: Público | Círculo cercano | Solo para mí
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visibilidad del recuerdo",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (selectedVisibility == SpectrumVisibility.CLOSE_CIRCLE) {
                        TextButton(onClick = onOpenCloseCircle) {
                            Text("Editar círculo ($closeCircleCount)")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SpectrumVisibility.entries.forEach { vis ->
                        val active = selectedVisibility == vis
                        Surface(
                            onClick = { if (!isUploading) selectedVisibility = vis },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                vybColors.nestedSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp)
                                .testTag("espectro_visibility_${vis.key}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = when (vis) {
                                        SpectrumVisibility.PUBLIC -> Icons.Filled.Public
                                        SpectrumVisibility.CLOSE_CIRCLE -> Icons.Filled.Group
                                        SpectrumVisibility.PRIVATE -> Icons.Filled.Lock
                                    },
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else vybColors.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = vis.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }

            if (isUploading) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Guardando en tu Espectro VYB… ${(uploadProgress * 100).toInt().coerceIn(1, 100)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { uploadProgress.coerceIn(0f, 1f) },
                        color = accentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            }

            val canPublish = !isUploading && !isRecording && when (selectedType) {
                SpectrumMemoryType.PHOTO, SpectrumMemoryType.MOMENT -> selectedMediaUri != null
                SpectrumMemoryType.AUDIO -> recordedAudioFile != null
            }

            Button(
                onClick = {
                    previewPlayer.stop()
                    isPlayingReview = false
                    val cleanChapter = chapterTitle.trim().takeIf { it.isNotBlank() }
                    when (selectedType) {
                        SpectrumMemoryType.PHOTO, SpectrumMemoryType.MOMENT -> {
                            selectedMediaUri?.let { uri ->
                                onUploadMedia(
                                    selectedType,
                                    uri,
                                    pickedYear,
                                    pickedMonth,
                                    pickedDay,
                                    selectedVisibility,
                                    null,
                                    cleanChapter
                                )
                            }
                        }

                        SpectrumMemoryType.AUDIO -> {
                            recordedAudioFile?.let { file ->
                                onUploadAudio(
                                    file,
                                    recordedDurationSec.coerceAtLeast(1),
                                    pickedYear,
                                    pickedMonth,
                                    pickedDay,
                                    selectedVisibility,
                                    null,
                                    cleanChapter
                                )
                            }
                        }
                    }
                },
                enabled = canPublish,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("espectro_publish_button")
            ) {
                Text(
                    text = if (isUploading) "Publicando…" else "Publicar en Espectro VYB",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = remember(pickedYear, pickedMonth, pickedDay) {
                Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.YEAR, pickedYear)
                    set(Calendar.MONTH, (pickedMonth - 1).coerceIn(0, 11))
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, pickedDay.coerceIn(1, maxDay))
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                }.timeInMillis
            },
            yearRange = SpectrumTimelineLogic.MIN_YEAR..SpectrumTimelineLogic.MAX_YEAR
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = millis
                            }
                            pickedYear = cal.get(Calendar.YEAR).coerceIn(
                                SpectrumTimelineLogic.MIN_YEAR,
                                SpectrumTimelineLogic.MAX_YEAR
                            )
                            pickedMonth = cal.get(Calendar.MONTH) + 1
                            pickedDay = cal.get(Calendar.DAY_OF_MONTH)
                            autoDetectedDateSource = null
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun EspectroYearRecapDialog(
    recap: SpectrumYearRecap,
    isOwner: Boolean,
    onOpenHighlight: (SpectrumMemory) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, vybColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 28.dp)
                .testTag("espectro_year_recap_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CollectionsBookmark,
                            contentDescription = null,
                            tint = SpectrumPhotoViolet
                        )
                        Text(
                            text = if (isOwner) "Resumen de tu ${recap.year}" else "Resumen ${recap.year}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar resumen")
                    }
                }

                // Hero stats banner (views & memories ONLY — no reaction numbers)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    SpectrumPhotoViolet.copy(alpha = 0.88f),
                                    SpectrumMomentMagenta.copy(alpha = 0.85f),
                                    SpectrumAudioCyan.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Espectro VYB · ${recap.year}",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.88f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "${recap.totalViews} vistas totales",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "${recap.totalMemories} recuerdos en ${recap.activeMonthsCount} meses" +
                                (recap.busiestMonthLabel?.let { " · Mes más activo: $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                // 3-type breakdown chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecapStatPill(
                        label = "Fotos",
                        count = recap.photoCount,
                        color = SpectrumPhotoViolet,
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatPill(
                        label = "Momentos",
                        count = recap.momentCount,
                        color = SpectrumMomentMagenta,
                        modifier = Modifier.weight(1f)
                    )
                    RecapStatPill(
                        label = "Audios",
                        count = recap.audioCount,
                        color = SpectrumAudioCyan,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Highlighted top memories by category
                val highlights = listOfNotNull(
                    recap.topPhoto?.let { Triple("Foto destacada", it, SpectrumPhotoViolet) },
                    recap.topMoment?.let { Triple("Momento destacado", it, SpectrumMomentMagenta) },
                    recap.topAudio?.let { Triple("Cápsula sonora destacada", it, SpectrumAudioCyan) }
                )

                if (highlights.isNotEmpty()) {
                    Text(
                        text = "Recuerdos destacados",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    highlights.forEach { (label, mem, color) ->
                        val thumb = rememberMemoryPosterBitmap(mem.previewDataUri)
                        Surface(
                            onClick = { onOpenHighlight(mem) },
                            shape = RoundedCornerShape(16.dp),
                            color = vybColors.nestedSurface,
                            border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(color.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb,
                                            contentDescription = label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = when (mem.resolvedType()) {
                                                SpectrumMemoryType.PHOTO -> Icons.Filled.PhotoLibrary
                                                SpectrumMemoryType.MOMENT -> Icons.Filled.Videocam
                                                SpectrumMemoryType.AUDIO -> Icons.Filled.GraphicEq
                                            },
                                            contentDescription = null,
                                            tint = color
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = color,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = mem.chapterTitle?.takeIf { it.isNotBlank() }
                                            ?: "${mem.day} de ${SpectrumTimelineLogic.spanishMonthFull(mem.month)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${mem.uniqueExternalViewCount()} ${if (mem.resolvedType() == SpectrumMemoryType.PHOTO) "vistas" else "reproducciones"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vybColors.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }

                // Closing celebration card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = vybColors.nestedSurface,
                    border = BorderStroke(1.dp, vybColors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Cierre de ${recap.year} · Pura vibra",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (recap.totalMemories > 0) {
                                "Cada nodo de tu Espectro VYB conserva la energía real de este año."
                            } else {
                                "Sube tus primeros recuerdos para construir la historia visual de ${recap.year}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapStatPill(
    label: String,
    count: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.40f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloseCircleBottomSheet(
    contacts: List<SavedContact>,
    initialSelectedUids: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedSet by remember(initialSelectedUids) { mutableStateOf(initialSelectedUids.toSet()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .testTag("espectro_close_circle_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Círculo cercano",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Solo estas personas podrán ver los recuerdos marcados como Círculo cercano (${selectedSet.size} elegidos).",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText
                    )
                }
            }

            if (contacts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = vybColors.nestedSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Aún no tienes contactos guardados en VYB. Agrega amigos desde Chats para sumarlos a tu círculo cercano.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vybColors.secondaryText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(contacts, key = { it.contactUid }) { contact ->
                        val checked = contact.contactUid in selectedSet
                        Surface(
                            onClick = {
                                selectedSet = if (checked) {
                                    selectedSet - contact.contactUid
                                } else {
                                    (selectedSet + contact.contactUid).take(49).toSet()
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (checked) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                vybColors.nestedSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (checked) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("close_circle_contact_${contact.contactUid}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VybRoundedSquareAvatar(
                                    displayName = contact.displayName,
                                    avatarUrl = contact.avatarUrl,
                                    size = 40.dp,
                                    cornerRadius = 12.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "@${contact.username}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vybColors.secondaryText
                                    )
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        selectedSet = if (isChecked) {
                                            (selectedSet + contact.contactUid).take(49).toSet()
                                        } else {
                                            selectedSet - contact.contactUid
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(selectedSet.toList()) },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("close_circle_save_button")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guardar círculo cercano", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
