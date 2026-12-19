package com.example.ui.components

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomInMap
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.core.BitmapMemoryCache
import com.example.core.formatVoiceDuration
import com.example.data.model.SpectrumDayStack
import com.example.data.model.SpectrumFilter
import com.example.data.model.SpectrumMemory
import com.example.data.model.SpectrumMemoryType
import com.example.data.model.SpectrumTimelineLogic
import com.example.data.model.SpectrumVisibility
import com.example.ui.theme.LocalVybColors
import com.example.ui.viewmodel.InlineAudioPlaybackState
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

val SpectrumPhotoViolet = Color(0xFF8B5CF6)
val SpectrumMomentMagenta = Color(0xFFEC4899)
val SpectrumAudioCyan = Color(0xFF06B6D4)

fun SpectrumMemoryType.accentColor(): Color = when (this) {
    SpectrumMemoryType.PHOTO -> SpectrumPhotoViolet
    SpectrumMemoryType.MOMENT -> SpectrumMomentMagenta
    SpectrumMemoryType.AUDIO -> SpectrumAudioCyan
}

@Composable
fun EspectroVybSection(
    isOwner: Boolean,
    selectedYear: Int,
    selectedMonth: Int,
    availableYears: List<Int>,
    selectedFilter: SpectrumFilter,
    isCompactView: Boolean,
    isLoading: Boolean,
    allMemoriesInYear: List<SpectrumMemory>,
    dayStacks: List<SpectrumDayStack>,
    inlineAudioState: InlineAudioPlaybackState,
    loadMediaFile: suspend (String) -> Result<File>,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
    onSelectFilter: (SpectrumFilter) -> Unit,
    onToggleCompactView: () -> Unit,
    onUploadClick: () -> Unit,
    onOpenDayStack: (SpectrumDayStack) -> Unit,
    onOpenMonthPresentation: (month: Int, memories: List<SpectrumMemory>) -> Unit,
    onOpenYearRecap: () -> Unit,
    onOpenCloseCircle: () -> Unit,
    onToggleInlineAudio: (SpectrumMemory) -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isDark = vybColors.isDark
    val coroutineScope = rememberCoroutineScope()
    val monthBarListState = rememberLazyListState()

    val activeMonth = selectedMonth.coerceIn(1, 12)
    val activeMonthName = SpectrumTimelineLogic.spanishMonthFull(activeMonth)

    // Strict year + month filtering: NEVER mix items from other months or years into the active wave.
    val yearDayStacks = remember(dayStacks, selectedYear) {
        dayStacks.filter { it.year == selectedYear }
    }
    val monthDayStacks = remember(yearDayStacks, activeMonth, selectedYear) {
        SpectrumTimelineLogic.filterStacksByMonth(yearDayStacks, activeMonth, selectedYear)
    }

    // Indicator dots across the Ene..Dic bar reflect every month with content in the selected year.
    val monthsWithMemories = remember(yearDayStacks) {
        yearDayStacks.map { it.month.coerceIn(1, 12) }.toSet()
    }

    var showMenu by remember { mutableStateOf(false) }
    var showYearDialog by remember { mutableStateOf(false) }
    var randomCounter by remember { mutableIntStateOf(1) }
    var focusedDateKey by remember(selectedYear, activeMonth, selectedFilter) {
        mutableStateOf<String?>(null)
    }
    var pendingScrollDateKey by remember { mutableStateOf<String?>(null) }
    var scrollPhaseOffset by remember(selectedYear, activeMonth, selectedFilter) {
        mutableFloatStateOf(0f)
    }
    var wavePulseActive by remember { mutableStateOf(false) }

    LaunchedEffect(activeMonth) {
        monthBarListState.animateScrollToItem((activeMonth - 3).coerceIn(0, 11))
    }

    LaunchedEffect(wavePulseActive) {
        if (wavePulseActive) {
            delay(280L)
            wavePulseActive = false
        }
    }

    val activeStack = remember(monthDayStacks, focusedDateKey) {
        monthDayStacks.firstOrNull { it.dateKey == focusedDateKey } ?: monthDayStacks.firstOrNull()
    }

    val targetWaveColor = remember(activeStack, vybColors) {
        activeStack?.let { Color(it.dominantColorArgb) }
            ?: vybColors.accentColors.firstOrNull()
            ?: SpectrumPhotoViolet
    }
    val animatedWaveColor by animateColorAsState(
        targetValue = targetWaveColor,
        animationSpec = tween(durationMillis = 360),
        label = "espectro_wave_color"
    )

    val monthWaveShift by animateFloatAsState(
        targetValue = (activeMonth - 1) * 0.72f + (selectedYear % 12) * 0.35f,
        animationSpec = tween(durationMillis = 420),
        label = "espectro_month_wave_shift"
    )
    val waveAmplitudeScale by animateFloatAsState(
        targetValue = if (wavePulseActive) 1.38f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "espectro_wave_pulse"
    )
    val effectiveWavePhase = scrollPhaseOffset + monthWaveShift

    val currentStageKey = Triple(selectedYear, activeMonth, selectedFilter)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("espectro_vyb_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean responsive header: Left stacked title ("Espectro VYB" + "[Mes Año] ▾") · Right [+ Subir] + [•••]
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { showYearDialog = true },
                color = Color.Transparent,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("espectro_header_title_button")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Espectro VYB",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        softWrap = false
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(animatedWaveColor)
                        )
                        Text(
                            text = "$activeMonthName $selectedYear",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = animatedWaveColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Cambiar año del Espectro VYB",
                            tint = animatedWaveColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isOwner) {
                    Surface(
                        onClick = onUploadClick,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(vybColors.horizontalAccentBrush)
                            .testTag("espectro_upload_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Subir",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.testTag("espectro_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreHoriz,
                            contentDescription = "Opciones de Espectro VYB",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        val monthMemories = remember(allMemoriesInYear, activeMonth, selectedYear) {
                            SpectrumTimelineLogic.filterMemoriesByMonth(allMemoriesInYear, activeMonth, selectedYear)
                                .sortedWith(compareBy({ it.dateKey }, { it.createdAt?.seconds ?: 0L }))
                        }
                        DropdownMenuItem(
                            text = { Text("Presentación del mes") },
                            leadingIcon = {
                                Icon(Icons.Filled.Slideshow, contentDescription = null, tint = SpectrumMomentMagenta)
                            },
                            enabled = monthMemories.isNotEmpty(),
                            onClick = {
                                showMenu = false
                                if (monthMemories.isNotEmpty()) {
                                    onOpenMonthPresentation(activeMonth, monthMemories)
                                }
                            },
                            modifier = Modifier.testTag("espectro_menu_month_presentation")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isOwner) "Resumen de tu año" else "Resumen del año") },
                            leadingIcon = {
                                Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = SpectrumPhotoViolet)
                            },
                            onClick = {
                                showMenu = false
                                onOpenYearRecap()
                            },
                            modifier = Modifier.testTag("espectro_menu_year_recap")
                        )
                        DropdownMenuItem(
                            text = { Text("Recuerdo al azar") },
                            leadingIcon = {
                                Icon(Icons.Filled.Shuffle, contentDescription = null, tint = SpectrumAudioCyan)
                            },
                            enabled = yearDayStacks.isNotEmpty(),
                            onClick = {
                                showMenu = false
                                val currentGlobalIdx = yearDayStacks.indexOfFirst { it.dateKey == activeStack?.dateKey }
                                val targetIdx = SpectrumTimelineLogic.pickRandomStackIndex(
                                    stacks = yearDayStacks,
                                    currentIndex = currentGlobalIdx,
                                    randomSeed = (System.currentTimeMillis().toInt() + randomCounter++)
                                )
                                val picked = yearDayStacks.getOrNull(targetIdx)
                                if (picked != null) {
                                    pendingScrollDateKey = picked.dateKey
                                    focusedDateKey = picked.dateKey
                                    wavePulseActive = true
                                    if (picked.month != activeMonth) {
                                        onSelectMonth(picked.month)
                                    }
                                }
                            },
                            modifier = Modifier.testTag("espectro_menu_random")
                        )
                        DropdownMenuItem(
                            text = { Text(if (isCompactView) "Vista detalle" else "Vista compacta") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isCompactView) Icons.Filled.ZoomOutMap else Icons.Filled.ZoomInMap,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMenu = false
                                onToggleCompactView()
                            },
                            modifier = Modifier.testTag("espectro_menu_compact_toggle")
                        )
                        if (isOwner) {
                            DropdownMenuItem(
                                text = { Text("Círculo cercano") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Group, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    showMenu = false
                                    onOpenCloseCircle()
                                },
                                modifier = Modifier.testTag("espectro_menu_close_circle")
                            )
                        }
                    }
                }
            }
        }

        // 2. Four responsive quick filter tabs: Todo, Fotos, Momentos, Audios
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("espectro_filter_row"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(SpectrumFilter.entries, key = { it.name }) { filter ->
                val selected = selectedFilter == filter
                val dotColor = when (filter) {
                    SpectrumFilter.ALL -> animatedWaveColor
                    SpectrumFilter.PHOTO -> SpectrumPhotoViolet
                    SpectrumFilter.MOMENT -> SpectrumMomentMagenta
                    SpectrumFilter.AUDIO -> SpectrumAudioCyan
                }
                Surface(
                    onClick = { onSelectFilter(filter) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) {
                        dotColor.copy(alpha = if (isDark) 0.24f else 0.14f)
                    } else {
                        vybColors.nestedSurface
                    },
                    border = BorderStroke(
                        width = if (selected) 1.25.dp else 1.dp,
                        color = if (selected) dotColor else vybColors.hairlineBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .testTag("espectro_filter_${filter.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (filter != SpectrumFilter.ALL) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else vybColors.secondaryText,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // 3. Interactive Timeline Stage with Reactive Neon Wave + Strictly Filtered Month Nodes
        val stageHeight = if (isCompactView) 256.dp else 364.dp
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
            },
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        vybColors.hairlineBorder,
                        animatedWaveColor.copy(alpha = 0.45f),
                        vybColors.hairlineBorder
                    )
                )
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(stageHeight)
                .testTag("espectro_timeline_stage")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Background Reactive Neon Wave Canvas
                ReactiveNeonWaveBackground(
                    waveColor = animatedWaveColor,
                    phaseOffset = effectiveWavePhase,
                    amplitudeScale = waveAmplitudeScale,
                    isDark = isDark,
                    modifier = Modifier.fillMaxSize()
                )

                AnimatedContent(
                    targetState = currentStageKey,
                    transitionSpec = {
                        val oldScore = initialState.first * 12 + initialState.second
                        val newScore = targetState.first * 12 + targetState.second
                        val direction = if (newScore >= oldScore) 1 else -1
                        (slideInHorizontally(animationSpec = tween(240)) { fullWidth ->
                            (fullWidth / 6) * direction
                        } + fadeIn(animationSpec = tween(220))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(200)) { fullWidth ->
                                -(fullWidth / 6) * direction
                            } + fadeOut(animationSpec = tween(180)))
                    },
                    label = "espectro_month_stage_transition",
                    modifier = Modifier.fillMaxSize()
                ) { (targetYear, targetMonth, targetFilter) ->
                    val isCurrentTarget = targetYear == selectedYear &&
                        targetMonth == activeMonth &&
                        targetFilter == selectedFilter
                    val targetMonthStacks = remember(dayStacks, targetYear, targetMonth) {
                        SpectrumTimelineLogic.filterStacksByMonth(dayStacks, targetMonth, targetYear)
                    }
                    val rowState = remember(targetYear, targetMonth, targetFilter) {
                        LazyListState()
                    }

                    val rowCenteredIndex by remember(rowState, targetMonthStacks) {
                        derivedStateOf {
                            if (targetMonthStacks.isEmpty()) return@derivedStateOf -1
                            val layoutInfo = rowState.layoutInfo
                            val visible = layoutInfo.visibleItemsInfo
                            if (visible.isEmpty()) return@derivedStateOf 0
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                            visible.minByOrNull { item ->
                                abs((item.offset + item.size / 2) - viewportCenter)
                            }?.index?.coerceIn(0, targetMonthStacks.lastIndex) ?: 0
                        }
                    }

                    // Sync horizontal scroll phase and centered node focus with the reactive neon wave
                    LaunchedEffect(rowState, isCurrentTarget, targetMonthStacks) {
                        if (!isCurrentTarget) return@LaunchedEffect
                        snapshotFlow {
                            val phase = (rowState.firstVisibleItemIndex * 1.15f) +
                                (rowState.firstVisibleItemScrollOffset / 180f)
                            Triple(phase, rowState.isScrollInProgress, rowCenteredIndex)
                        }.collect { (phase, isScrolling, centeredIdx) ->
                            scrollPhaseOffset = phase
                            if (isScrolling) {
                                val centered = targetMonthStacks.getOrNull(centeredIdx)
                                if (centered != null && focusedDateKey != centered.dateKey) {
                                    focusedDateKey = centered.dateKey
                                }
                            }
                        }
                    }

                    // Smoothly scroll to a pending target (e.g. from "Recuerdo al azar")
                    LaunchedEffect(isCurrentTarget, targetMonthStacks, pendingScrollDateKey) {
                        if (!isCurrentTarget) return@LaunchedEffect
                        val pending = pendingScrollDateKey ?: return@LaunchedEffect
                        val targetIdx = targetMonthStacks.indexOfFirst { it.dateKey == pending }
                        if (targetIdx >= 0) {
                            rowState.animateScrollToItem(targetIdx)
                            focusedDateKey = targetMonthStacks[targetIdx].dateKey
                            pendingScrollDateKey = null
                        }
                    }

                    val activeFocusedIndex = remember(targetMonthStacks, focusedDateKey, rowCenteredIndex) {
                        val byKey = focusedDateKey?.let { key ->
                            targetMonthStacks.indexOfFirst { it.dateKey == key }
                        } ?: -1
                        if (byKey >= 0) byKey else rowCenteredIndex
                    }

                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = animatedWaveColor,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        targetMonthStacks.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                EspectroEmptyTimelineState(
                                    isOwner = isOwner,
                                    selectedYear = targetYear,
                                    selectedMonth = targetMonth,
                                    selectedFilter = targetFilter,
                                    accentColor = animatedWaveColor,
                                    onUploadClick = onUploadClick
                                )
                            }
                        }

                        else -> {
                            LazyRow(
                                state = rowState,
                                contentPadding = PaddingValues(horizontal = 24.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (isCompactView) 12.dp else 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("espectro_timeline_lazy_row")
                            ) {
                                itemsIndexed(
                                    items = targetMonthStacks,
                                    key = { _, stack -> stack.dateKey }
                                ) { index, stack ->
                                    val isAboveWave = index % 2 == 0
                                    val isFocused = index == activeFocusedIndex
                                    SpectrumWaveNodeColumn(
                                        stack = stack,
                                        isAboveWave = isAboveWave,
                                        isCompact = isCompactView,
                                        isCentered = isFocused,
                                        inlineAudioState = inlineAudioState,
                                        loadMediaFile = loadMediaFile,
                                        onFocusOrOpenNode = {
                                            wavePulseActive = true
                                            val alreadyFocused = isFocused &&
                                                (focusedDateKey == stack.dateKey || targetMonthStacks.size == 1)
                                            focusedDateKey = stack.dateKey
                                            coroutineScope.launch {
                                                rowState.animateScrollToItem(index)
                                            }
                                            if (alreadyFocused) {
                                                onOpenDayStack(stack)
                                            }
                                        },
                                        onOpenStack = {
                                            wavePulseActive = true
                                            focusedDateKey = stack.dateKey
                                            coroutineScope.launch {
                                                rowState.animateScrollToItem(index)
                                            }
                                            onOpenDayStack(stack)
                                        },
                                        onToggleInlineAudio = { memory ->
                                            wavePulseActive = true
                                            focusedDateKey = stack.dateKey
                                            onToggleInlineAudio(memory)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick-Jump Bottom Month Bar (Ene -> Dic) strictly synchronized with header & wave
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = vybColors.nestedSurface,
            border = BorderStroke(1.dp, vybColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("espectro_month_bar")
        ) {
            LazyRow(
                state = monthBarListState,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed((1..12).toList(), key = { _, m -> m }) { _, month ->
                    val isActive = month == activeMonth
                    val hasMemories = month in monthsWithMemories
                    Box(
                        modifier = Modifier
                            .widthIn(min = 48.dp)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Tab) {
                                wavePulseActive = true
                                onSelectMonth(month)
                            }
                            .testTag("espectro_month_$month"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isActive) {
                                        animatedWaveColor.copy(alpha = if (isDark) 0.24f else 0.16f)
                                    } else {
                                        Color.Transparent
                                    }
                                )
                                .border(
                                    width = if (isActive) 1.dp else 0.dp,
                                    color = if (isActive) animatedWaveColor.copy(alpha = 0.55f) else Color.Transparent,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = SpectrumTimelineLogic.spanishMonthShort(month),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isActive -> animatedWaveColor
                                    hasMemories -> MaterialTheme.colorScheme.onSurface
                                    else -> vybColors.secondaryText.copy(alpha = 0.65f)
                                }
                            )
                            Spacer(Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(if (isActive) 5.dp else 4.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isActive && hasMemories -> animatedWaveColor
                                            isActive -> animatedWaveColor.copy(alpha = 0.72f)
                                            hasMemories -> animatedWaveColor.copy(alpha = 0.50f)
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showYearDialog) {
        val yearListState = rememberLazyListState()
        LaunchedEffect(showYearDialog, selectedYear, availableYears) {
            if (showYearDialog) {
                val activeIdx = availableYears.indexOf(selectedYear)
                if (activeIdx >= 0) {
                    yearListState.scrollToItem((activeIdx - 2).coerceAtLeast(0))
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showYearDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = animatedWaveColor
                )
            },
            title = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Elegir año del Espectro VYB",
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (availableYears.size >= 2) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Desliza para explorar de ${availableYears.first()} a ${availableYears.last()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            text = {
                LazyColumn(
                    state = yearListState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .testTag("espectro_year_picker_list")
                ) {
                    items(availableYears, key = { it }) { year ->
                        val isCurrent = year == selectedYear
                        Surface(
                            onClick = {
                                onSelectYear(year)
                                showYearDialog = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCurrent) {
                                animatedWaveColor.copy(alpha = if (isDark) 0.24f else 0.16f)
                            } else {
                                vybColors.nestedSurface
                            },
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) animatedWaveColor else vybColors.hairlineBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("espectro_year_option_$year")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = year.toString(),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Medium,
                                    color = if (isCurrent) animatedWaveColor else MaterialTheme.colorScheme.onSurface
                                )
                                if (isCurrent) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = "Año activo",
                                            tint = animatedWaveColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Activo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = animatedWaveColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showYearDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
private fun ReactiveNeonWaveBackground(
    waveColor: Color,
    phaseOffset: Float,
    amplitudeScale: Float,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val centerY = size.height * 0.5f
        val width = size.width
        if (width <= 0f) return@Canvas

        // Ambient radial wash behind centered wave
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    waveColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                    Color.Transparent
                ),
                center = Offset(width * 0.5f, centerY),
                radius = width * 0.65f
            )
        )

        val primaryPath = Path()
        val harmonicPath = Path()
        val steps = 72
        val amplitude = size.height * 0.045f * amplitudeScale
        val harmonicAmp = size.height * 0.028f * amplitudeScale

        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = width * t
            val angle1 = (t * 2.4f * PI).toFloat() + phaseOffset
            val angle2 = (t * 3.6f * PI).toFloat() - phaseOffset * 0.65f
            val y1 = centerY + sin(angle1) * amplitude
            val y2 = centerY + sin(angle2) * harmonicAmp
            if (i == 0) {
                primaryPath.moveTo(x, y1)
                harmonicPath.moveTo(x, y2)
            } else {
                primaryPath.lineTo(x, y1)
                harmonicPath.lineTo(x, y2)
            }
        }

        // Secondary subtle harmonic ribbon
        drawPath(
            path = harmonicPath,
            color = waveColor.copy(alpha = if (isDark) 0.22f else 0.18f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )

        // Outer neon bloom
        drawPath(
            path = primaryPath,
            color = waveColor.copy(alpha = if (isDark) 0.22f else 0.14f),
            style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
        )
        // Mid glow
        drawPath(
            path = primaryPath,
            color = waveColor.copy(alpha = if (isDark) 0.45f else 0.32f),
            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        )
        // Crisp luminous core
        drawPath(
            path = primaryPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    waveColor.copy(alpha = 0.55f),
                    waveColor,
                    Color.White.copy(alpha = if (isDark) 0.90f else 0.65f),
                    waveColor,
                    waveColor.copy(alpha = 0.55f)
                )
            ),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun SpectrumWaveNodeColumn(
    stack: SpectrumDayStack,
    isAboveWave: Boolean,
    isCompact: Boolean,
    isCentered: Boolean,
    inlineAudioState: InlineAudioPlaybackState,
    loadMediaFile: suspend (String) -> Result<File>,
    onFocusOrOpenNode: () -> Unit,
    onOpenStack: () -> Unit,
    onToggleInlineAudio: (SpectrumMemory) -> Unit
) {
    val lead = stack.leadMemory
    val accent = lead.resolvedType().accentColor()
    val columnWidth = when {
        isCompact && lead.resolvedType() == SpectrumMemoryType.AUDIO -> 132.dp
        isCompact -> 94.dp
        lead.resolvedType() == SpectrumMemoryType.AUDIO -> 186.dp
        else -> 134.dp
    }
    val outerDotSize by animateDpAsState(
        targetValue = if (isCentered) 18.dp else 12.dp,
        animationSpec = tween(220),
        label = "espectro_dot_outer"
    )
    val innerDotSize by animateDpAsState(
        targetValue = if (isCentered) 10.dp else 7.dp,
        animationSpec = tween(220),
        label = "espectro_dot_inner"
    )

    Column(
        modifier = Modifier
            .width(columnWidth)
            .fillMaxHeight()
            .testTag("espectro_node_${stack.dateKey}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Upper half (either mini-card or chapter label; entire half is cleanly tappable)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    onClickLabel = "Enfocar recuerdo del ${SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day)}",
                    role = Role.Button,
                    onClick = onFocusOrOpenNode
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (isAboveWave) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (!stack.chapterTitle.isNullOrBlank()) {
                        ChapterPill(title = stack.chapterTitle, accent = accent)
                        Spacer(Modifier.height(4.dp))
                    }
                    AnchoredMiniCardSlot(
                        stack = stack,
                        isCompact = isCompact,
                        isCentered = isCentered,
                        inlineAudioState = inlineAudioState,
                        loadMediaFile = loadMediaFile,
                        onOpenStack = onOpenStack,
                        onToggleInlineAudio = onToggleInlineAudio
                    )
                    // Tether line down to center wave
                    Box(
                        modifier = Modifier
                            .width(if (isCentered) 2.5.dp else 2.dp)
                            .height(if (isCompact) 8.dp else 10.dp)
                            .background(accent.copy(alpha = if (isCentered) 0.92f else 0.62f))
                    )
                }
            } else if (!stack.chapterTitle.isNullOrBlank()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    ChapterPill(title = stack.chapterTitle, accent = accent)
                }
            }
        }

        // Interactive luminous wave anchor dot (48.dp touch target for reliable tap response)
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(28.dp)
                .clip(CircleShape)
                .clickable(
                    onClickLabel = "Enfocar o abrir recuerdo del ${SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day)}",
                    role = Role.Button,
                    onClick = onFocusOrOpenNode
                )
                .testTag("espectro_wave_dot_${stack.dateKey}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(outerDotSize)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (isCentered) 0.36f else 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(innerDotSize)
                        .clip(CircleShape)
                        .background(accent)
                        .border(1.dp, Color.White.copy(alpha = 0.90f), CircleShape)
                )
            }
        }

        // Lower half (either mini-card or clickable date label; entire half is cleanly tappable)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(
                    onClickLabel = "Enfocar o abrir recuerdo del ${SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day)}",
                    role = Role.Button,
                    onClick = onFocusOrOpenNode
                )
                .testTag("espectro_date_label_${stack.dateKey}"),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!isAboveWave) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    // Tether line up from center wave
                    Box(
                        modifier = Modifier
                            .width(if (isCentered) 2.5.dp else 2.dp)
                            .height(if (isCompact) 8.dp else 10.dp)
                            .background(accent.copy(alpha = if (isCentered) 0.92f else 0.62f))
                    )
                    AnchoredMiniCardSlot(
                        stack = stack,
                        isCompact = isCompact,
                        isCentered = isCentered,
                        inlineAudioState = inlineAudioState,
                        loadMediaFile = loadMediaFile,
                        onOpenStack = onOpenStack,
                        onToggleInlineAudio = onToggleInlineAudio
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isCentered) accent.copy(alpha = 0.14f) else Color.Transparent,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Text(
                        text = SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (isCentered) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCentered) accent else LocalVybColors.current.secondaryText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterPill(
    title: String,
    accent: Color
) {
    val isDark = LocalVybColors.current.isDark
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = if (isDark) 0.22f else 0.14f),
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.55f))
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun AnchoredMiniCardSlot(
    stack: SpectrumDayStack,
    isCompact: Boolean,
    isCentered: Boolean,
    inlineAudioState: InlineAudioPlaybackState,
    loadMediaFile: suspend (String) -> Result<File>,
    onOpenStack: () -> Unit,
    onToggleInlineAudio: (SpectrumMemory) -> Unit
) {
    val lead = stack.leadMemory
    val isStacked = stack.extraCount > 0

    Box(contentAlignment = Alignment.Center) {
        // Smart +N staggered deck layer behind the lead card
        if (isStacked) {
            val backWidth = when {
                lead.resolvedType() == SpectrumMemoryType.AUDIO && isCompact -> 118.dp
                lead.resolvedType() == SpectrumMemoryType.AUDIO -> 168.dp
                isCompact -> 78.dp
                else -> 114.dp
            }
            val backHeight = when {
                lead.resolvedType() == SpectrumMemoryType.AUDIO && isCompact -> 58.dp
                lead.resolvedType() == SpectrumMemoryType.AUDIO -> 74.dp
                isCompact -> 78.dp
                else -> 116.dp
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, lead.resolvedType().accentColor().copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(width = backWidth, height = backHeight)
                    .offset(x = 6.dp, y = (-5).dp)
            ) {}
        }

        when (lead.resolvedType()) {
            SpectrumMemoryType.PHOTO -> PhotoMiniCard(
                stack = stack,
                isCompact = isCompact,
                isCentered = isCentered,
                onClick = onOpenStack
            )

            SpectrumMemoryType.MOMENT -> MomentMiniCard(
                stack = stack,
                isCompact = isCompact,
                isCentered = isCentered,
                loadMediaFile = loadMediaFile,
                onClick = onOpenStack
            )

            SpectrumMemoryType.AUDIO -> AudioCapsuleMiniCard(
                stack = stack,
                isCompact = isCompact,
                isCentered = isCentered,
                inlineAudioState = inlineAudioState,
                onTogglePlay = { onToggleInlineAudio(lead) },
                onOpenViewer = onOpenStack
            )
        }
    }
}

@Composable
private fun PhotoMiniCard(
    stack: SpectrumDayStack,
    isCompact: Boolean,
    isCentered: Boolean,
    onClick: () -> Unit
) {
    val lead = stack.leadMemory
    val cardWidth = if (isCompact) 82.dp else 118.dp
    val cardHeight = if (isCompact) 84.dp else 124.dp
    val bitmap = rememberMemoryPosterBitmap(lead.previewDataUri)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isCentered) 1.75.dp else 1.dp,
            color = SpectrumPhotoViolet.copy(alpha = if (isCentered) 0.95f else 0.45f)
        ),
        shadowElevation = if (isCentered) 6.dp else 2.dp,
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .testTag("espectro_photo_card_${lead.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = lead.caption ?: "Foto de ${stack.dateKey}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    SpectrumPhotoViolet.copy(alpha = 0.40f),
                                    SpectrumPhotoViolet.copy(alpha = 0.14f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Bottom dark scrim for legible date + stack dots (NO reaction counters)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )

            MiniCardTopBadges(
                stack = stack,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (stack.extraCount > 0) {
                    StackDotsAndBadge(stack = stack)
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun MomentMiniCard(
    stack: SpectrumDayStack,
    isCompact: Boolean,
    isCentered: Boolean,
    loadMediaFile: suspend (String) -> Result<File>,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val lead = stack.leadMemory
    val cardWidth = if (isCompact) 86.dp else 122.dp
    val cardHeight = if (isCompact) 86.dp else 126.dp
    val bitmap = rememberMemoryPosterBitmap(lead.previewDataUri)

    // Performance rule: ONLY the centered Moment loads and loops its silent TextureView preview
    val shouldPlayPreview = isCentered && !isCompact && !lead.mediaId.isNullOrBlank()
    val videoFile by produceState<File?>(initialValue = null, key1 = lead.mediaId, key2 = shouldPlayPreview) {
        value = if (shouldPlayPreview && !lead.mediaId.isNullOrBlank()) {
            loadMediaFile(lead.mediaId).getOrNull()
        } else {
            null
        }
    }

    val exoPlayer = remember(videoFile, shouldPlayPreview) {
        if (shouldPlayPreview && videoFile != null && videoFile!!.exists()) {
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(videoFile!!.toURI().toString()))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                playWhenReady = true
                prepare()
            }
        } else {
            null
        }
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> exoPlayer?.playWhenReady = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer?.playWhenReady = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                exoPlayer?.stop()
                exoPlayer?.clearVideoSurface()
                exoPlayer?.release()
            }
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isCentered) 1.75.dp else 1.dp,
            color = SpectrumMomentMagenta.copy(alpha = if (isCentered) 0.95f else 0.45f)
        ),
        shadowElevation = if (isCentered) 6.dp else 2.dp,
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .testTag("espectro_moment_card_${lead.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = lead.caption ?: "Momento de ${stack.dateKey}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    SpectrumMomentMagenta.copy(alpha = 0.44f),
                                    SpectrumPhotoViolet.copy(alpha = 0.20f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            if (exoPlayer != null) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx).inflate(R.layout.vyb_texture_player_view, null, false) as PlayerView).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        }
                    },
                    update = { view ->
                        if (view.player !== exoPlayer) view.player = exoPlayer
                    },
                    onRelease = { view -> view.player = null },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Duration pill top-start
            if (lead.durationSec > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = null,
                            tint = SpectrumMomentMagenta,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = formatVoiceDuration(lead.durationSec),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            MiniCardTopBadges(
                stack = stack,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.74f))
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (stack.extraCount > 0) {
                    StackDotsAndBadge(stack = stack)
                }
            }
        }
    }
}

@Composable
private fun AudioCapsuleMiniCard(
    stack: SpectrumDayStack,
    isCompact: Boolean,
    isCentered: Boolean,
    inlineAudioState: InlineAudioPlaybackState,
    onTogglePlay: () -> Unit,
    onOpenViewer: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val isDark = vybColors.isDark
    val lead = stack.leadMemory
    val isThisActive = inlineAudioState.activeMemoryId == lead.id
    val isThisPlaying = isThisActive && inlineAudioState.isPlaying
    val isThisLoading = isThisActive && inlineAudioState.isLoading

    val cardWidth = if (isCompact) 124.dp else 178.dp
    val cardHeight = if (isCompact) 66.dp else 86.dp

    Surface(
        onClick = onOpenViewer,
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) {
            Color(0xFF0A1D24)
        } else {
            SpectrumAudioCyan.copy(alpha = 0.10f)
        },
        border = BorderStroke(
            width = if (isCentered || isThisPlaying) 1.75.dp else 1.dp,
            color = SpectrumAudioCyan.copy(alpha = if (isCentered || isThisPlaying) 0.95f else 0.50f)
        ),
        shadowElevation = if (isCentered) 5.dp else 2.dp,
        modifier = Modifier
            .size(width = cardWidth, height = cardHeight)
            .testTag("espectro_audio_card_${lead.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            MiniCardTopBadges(
                stack = stack,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Direct 48dp accessible Play/Pause toggle inside timeline without leaving
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("espectro_audio_inline_play_${lead.id}")
                        .clickable(onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SpectrumAudioCyan,
                        modifier = Modifier.size(if (isCompact) 32.dp else 36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isThisLoading) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (isThisPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isThisPlaying) "Pausar cápsula sonora" else "Reproducir cápsula sonora",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimatedAudioEqualizerBars(
                        isPlaying = isThisPlaying,
                        barColor = SpectrumAudioCyan,
                        barCount = if (isCompact) 6 else 10,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompact) 18.dp else 24.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isThisPlaying) {
                                formatVoiceDuration(inlineAudioState.currentSec)
                            } else {
                                formatVoiceDuration(lead.durationSec.coerceAtLeast(1))
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = SpectrumAudioCyan
                        )
                        if (stack.extraCount > 0) {
                            StackDotsAndBadge(stack = stack)
                        } else if (!isCompact) {
                            Text(
                                text = SpectrumTimelineLogic.formatShortDayLabel(stack.month, stack.day),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedAudioEqualizerBars(
    isPlaying: Boolean,
    barColor: Color,
    barCount: Int = 12,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "audio_eq")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "audio_eq_phase"
    )

    Canvas(modifier = modifier) {
        val count = barCount.coerceAtLeast(4)
        val gap = 3.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
        for (i in 0 until count) {
            val baseRatio = 0.25f + 0.35f * abs(sin((i + 1) * 0.9f))
            val ratio = if (isPlaying) {
                (0.20f + 0.78f * abs(sin(phase + i * 0.65f))).coerceIn(0.18f, 1f)
            } else {
                baseRatio
            }
            val barHeight = size.height * ratio
            val x = i * (barWidth + gap) + barWidth / 2f
            val yTop = (size.height - barHeight) / 2f
            drawLine(
                color = if (isPlaying) barColor else barColor.copy(alpha = 0.55f),
                start = Offset(x, yTop),
                end = Offset(x, yTop + barHeight),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun MiniCardTopBadges(
    stack: SpectrumDayStack,
    modifier: Modifier = Modifier
) {
    if (!stack.hasRestricted) return
    val isPrivate = stack.memories.any { it.resolvedVisibility() == SpectrumVisibility.PRIVATE }
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.58f),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.26f)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPrivate) Icons.Filled.Lock else Icons.Filled.Group,
                contentDescription = if (isPrivate) "Recuerdo privado" else "Círculo cercano",
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
private fun StackDotsAndBadge(stack: SpectrumDayStack) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.Black.copy(alpha = 0.68f),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            stack.includedTypes.take(3).forEach { type ->
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(type.accentColor())
                )
            }
            Text(
                text = "+${stack.extraCount}",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 9.sp,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EspectroEmptyTimelineState(
    isOwner: Boolean,
    selectedYear: Int,
    selectedMonth: Int,
    selectedFilter: SpectrumFilter,
    accentColor: Color,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val monthLabel = SpectrumTimelineLogic.spanishMonthFull(selectedMonth)
    Column(
        modifier = modifier.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.GraphicEq,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            text = when {
                selectedFilter != SpectrumFilter.ALL ->
                    "Sin ${selectedFilter.label.lowercase()} en $monthLabel $selectedYear"
                isOwner ->
                    "Sin recuerdos en $monthLabel $selectedYear"
                else ->
                    "Sin recuerdos visibles en $monthLabel $selectedYear"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (isOwner) {
                "Sube fotos, Momentos en video o cápsulas sonoras para dar vida a este mes."
            } else {
                "No hay recuerdos compartidos en $monthLabel $selectedYear."
            },
            style = MaterialTheme.typography.bodySmall,
            color = vybColors.secondaryText,
            textAlign = TextAlign.Center
        )
        if (isOwner) {
            Spacer(Modifier.height(4.dp))
            Surface(
                onClick = onUploadClick,
                shape = RoundedCornerShape(999.dp),
                color = accentColor,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("espectro_empty_upload_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Subir recuerdo",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun rememberMemoryPosterBitmap(previewDataUri: String?): ImageBitmap? {
    val cached = remember(previewDataUri) {
        if (!previewDataUri.isNullOrBlank()) {
            BitmapMemoryCache.getCached(previewDataUri, maxDim = 480, highQuality = false)
        } else null
    }
    val decoded by produceState(initialValue = cached, key1 = previewDataUri) {
        value = if (!previewDataUri.isNullOrBlank()) {
            cached ?: BitmapMemoryCache.decodeDataUriCached(previewDataUri, maxDim = 480, highQuality = false)
        } else {
            null
        }
    }
    return decoded
}
