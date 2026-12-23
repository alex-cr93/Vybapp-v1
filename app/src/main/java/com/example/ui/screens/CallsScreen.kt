package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CallSession
import com.example.data.model.Chat
import com.example.data.model.PublicUser
import com.example.data.model.UiState
import com.example.ui.components.CallHistoryShimmerSkeleton
import com.example.ui.components.CallSignalQualityPill
import com.example.ui.components.EmptyIllustrationKind
import com.example.ui.components.EmptyStateView
import com.example.ui.components.VybAvatar
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import androidx.compose.ui.text.style.TextOverflow
import com.example.ui.viewmodel.ActiveCallUiState
import com.example.ui.viewmodel.CallConnectionPhase
import com.example.ui.viewmodel.CallHistoryFilter
import com.example.ui.viewmodel.CallViewModel
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.core.PermissionDenialBottomSheet
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import kotlinx.coroutines.launch
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import java.util.Locale

@Composable
fun CallsScreen(
    callViewModel: CallViewModel,
    currentUser: PublicUser,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    activeChats: List<Chat> = emptyList(),
    scrollToTopTick: Int = 0,
    onRequestCallWithPermissions: (calleeUid: String, calleeName: String, calleeAvatar: String?, isVideo: Boolean) -> Unit,
    onRequestGroupCallWithPermissions: (chat: Chat, isVideo: Boolean) -> Unit = { _, _ -> },
    onJoinGroupCallWithPermissions: (CallSession) -> Unit = {},
    onGoToChats: () -> Unit
) {
    val vybColors = LocalVybColors.current
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded
    val historyState by callViewModel.callHistoryState.collectAsStateWithLifecycle()
    val peerProfiles by callViewModel.peerProfiles.collectAsStateWithLifecycle()
    val canLoadMoreCalls by callViewModel.canLoadMoreCalls.collectAsStateWithLifecycle()
    val isLoadingMoreCalls by callViewModel.isLoadingMoreCalls.collectAsStateWithLifecycle()
    var selectedFilter by remember { mutableStateOf(CallHistoryFilter.ALL) }
    val callsListState = rememberLazyListState()

    LaunchedEffect(scrollToTopTick) {
        if (scrollToTopTick > 0 &&
            (callsListState.firstVisibleItemIndex > 0 || callsListState.firstVisibleItemScrollOffset > 0)
        ) {
            callsListState.animateScrollToItem(0)
        }
    }

    val allCalls = (historyState as? UiState.Success)?.data ?: emptyList()
    val missedCount = remember(allCalls) { allCalls.count { it.status == "missed" } }

    Column(modifier = Modifier.fillMaxSize()) {
        val headerBgBrush = if (vybColors.hasCustomBackground) {
            vybColors.customHeaderScrimBrush
        } else {
            vybColors.headerSurfaceBrush
        }
        val headerTitleColor = MaterialTheme.colorScheme.onBackground
        val headerSubtitleColor = vybColors.secondaryText

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBgBrush)
                .testTag("calls_header_container"),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isExpanded) 1040.dp else 720.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Llamadas",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = headerTitleColor
                )
                Text(
                    text = "Llamadas de voz y video",
                    style = MaterialTheme.typography.bodySmall,
                    color = headerSubtitleColor
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(CallHistoryFilter.entries) { filter ->
                        val isSelected = selectedFilter == filter
                        val pillLabel = if (filter == CallHistoryFilter.MISSED && missedCount > 0) {
                            "${filter.label} ($missedCount)"
                        } else {
                            filter.label
                        }
                        val pillShape = RoundedCornerShape(999.dp)
                        val isMissed = filter == CallHistoryFilter.MISSED
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(pillShape)
                                .clickable { selectedFilter = filter }
                                .testTag(
                                    if (filter == CallHistoryFilter.ALL) "calls_filter_all" else "calls_filter_missed"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .then(
                                        when {
                                            isSelected && isMissed -> Modifier.background(vybColors.destructiveRed)
                                            isSelected -> Modifier.background(vybColors.accentBrush)
                                            else -> Modifier
                                                .background(vybColors.glassPillSurface)
                                                .border(0.85.dp, vybColors.glassBorderBrush, pillShape)
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (isMissed && missedCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else vybColors.destructiveRed)
                                        )
                                    }
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            Color.White
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(
            thickness = 0.75.dp,
            color = vybColors.hairlineBorder
        )

        when (val state = historyState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    CallHistoryShimmerSkeleton(
                        modifier = Modifier
                            .widthIn(max = if (isExpanded) 1040.dp else 720.dp)
                            .fillMaxWidth()
                    )
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "No se pudo cargar el historial",
                        subtitle = state.message,
                        actionLabel = "Reintentar",
                        onAction = { callViewModel.retryCallHistory() },
                        actionTestTag = "calls_retry_button",
                        illustration = EmptyIllustrationKind.CALLS
                    )
                }
            }
            is UiState.Success -> {
                val filteredCalls = remember(state.data, selectedFilter) {
                    CallViewModel.filterCalls(state.data, selectedFilter)
                }
                if (state.data.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateView(
                            title = "Sin llamadas todavía",
                            subtitle = "Inicia una llamada de voz o video desde cualquiera de tus chats.",
                            actionLabel = "Ir a Chats",
                            onAction = onGoToChats,
                            illustration = EmptyIllustrationKind.CALLS
                        )
                    }
                } else if (filteredCalls.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateView(
                            title = "Sin llamadas perdidas",
                            subtitle = "No tienes llamadas perdidas registradas en tu historial.",
                            illustration = EmptyIllustrationKind.CALLS
                        )
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            state = callsListState,
                            modifier = Modifier
                                .widthIn(max = if (isExpanded) 1040.dp else 720.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 136.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isExpanded) {
                                items(filteredCalls.chunked(2), key = { it.first().id }) { rowCalls ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowCalls.forEach { call ->
                                            val peerUid = if (call.callerId == currentUser.userId) call.calleeId else call.callerId
                                            val resolvedGroupChat = if (call.groupCall) {
                                                activeChats.firstOrNull { it.id == call.chatId }
                                                    ?: Chat(
                                                        id = call.chatId ?: call.calleeId,
                                                        title = call.groupTitle ?: call.calleeName,
                                                        participantUids = call.participantUids,
                                                        chatType = "group"
                                                    )
                                            } else null
                                            CallHistoryCard(
                                                call = call,
                                                currentUid = currentUser.userId,
                                                livePeer = if (call.groupCall) null else peerProfiles[peerUid],
                                                onCallAudio = { uid, peerName, peerAvatar ->
                                                    if (resolvedGroupChat != null) {
                                                        onRequestGroupCallWithPermissions(resolvedGroupChat, false)
                                                    } else {
                                                        onRequestCallWithPermissions(uid, peerName, peerAvatar, false)
                                                    }
                                                },
                                                onCallVideo = { uid, peerName, peerAvatar ->
                                                    if (resolvedGroupChat != null) {
                                                        onRequestGroupCallWithPermissions(resolvedGroupChat, true)
                                                    } else {
                                                        onRequestCallWithPermissions(uid, peerName, peerAvatar, true)
                                                    }
                                                },
                                                onJoinGroupCall = { onJoinGroupCallWithPermissions(call) },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (rowCalls.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(filteredCalls, key = { it.id }) { call ->
                                    val peerUid = if (call.callerId == currentUser.userId) call.calleeId else call.callerId
                                    val resolvedGroupChat = if (call.groupCall) {
                                        activeChats.firstOrNull { it.id == call.chatId }
                                            ?: Chat(
                                                id = call.chatId ?: call.calleeId,
                                                title = call.groupTitle ?: call.calleeName,
                                                participantUids = call.participantUids,
                                                chatType = "group"
                                            )
                                    } else null
                                    CallHistoryCard(
                                        call = call,
                                        currentUid = currentUser.userId,
                                        livePeer = if (call.groupCall) null else peerProfiles[peerUid],
                                        onCallAudio = { uid, peerName, peerAvatar ->
                                            if (resolvedGroupChat != null) {
                                                onRequestGroupCallWithPermissions(resolvedGroupChat, false)
                                            } else {
                                                onRequestCallWithPermissions(uid, peerName, peerAvatar, false)
                                            }
                                        },
                                        onCallVideo = { uid, peerName, peerAvatar ->
                                            if (resolvedGroupChat != null) {
                                                onRequestGroupCallWithPermissions(resolvedGroupChat, true)
                                            } else {
                                                onRequestCallWithPermissions(uid, peerName, peerAvatar, true)
                                            }
                                        },
                                        onJoinGroupCall = { onJoinGroupCallWithPermissions(call) }
                                    )
                                }
                            }

                            if (canLoadMoreCalls) {
                                item(key = "load_more_calls_btn", contentType = "pagination_control") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = { callViewModel.loadMoreCalls() },
                                            enabled = !isLoadingMoreCalls,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("load_more_calls_button")
                                        ) {
                                            if (isLoadingMoreCalls) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("Cargando llamadas...")
                                            } else {
                                                Text("Cargar llamadas anteriores")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallHistoryCard(
    call: CallSession,
    currentUid: String,
    livePeer: PublicUser?,
    onCallAudio: (String, String, String?) -> Unit,
    onCallVideo: (String, String, String?) -> Unit,
    onJoinGroupCall: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isOutgoing = call.callerId == currentUid
    val peerUid = if (isOutgoing) call.calleeId else call.callerId
    val fallbackName = if (call.groupCall) {
        call.groupTitle?.takeIf { it.isNotBlank() } ?: call.calleeName
    } else if (isOutgoing) {
        call.calleeName
    } else {
        call.callerName
    }
    val fallbackAvatar = if (call.groupCall) null else if (isOutgoing) call.calleeAvatar else call.callerAvatar
    val peerName = livePeer?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName
    val peerAvatar = CallViewModel.resolvePeerAvatar(livePeer, fallbackAvatar)
    val isMissed = call.status == "missed"
    val isMissedOrRejected = isMissed || call.status == "rejected"
    val isJoinableGroup = call.groupCall && call.status in listOf("ringing", "active")

    val directionIcon = when {
        isMissedOrRejected -> Icons.AutoMirrored.Filled.CallMissed
        isOutgoing -> Icons.AutoMirrored.Filled.CallMade
        else -> Icons.AutoMirrored.Filled.CallReceived
    }

    val statusText = when (call.status) {
        "ringing" -> "Sonando..."
        "active" -> "En curso"
        "missed" -> "Perdida"
        "rejected" -> "Rechazada"
        else -> {
            if (call.durationSeconds > 0L) {
                String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    call.durationSeconds / 60L,
                    call.durationSeconds % 60L
                )
            } else {
                "Finalizada"
            }
        }
    }

    val receivedGreenTint = if (vybColors.isDark) Color(0xFF34D399) else Color(0xFF059669)
    val directionTint = when {
        isMissedOrRejected -> vybColors.missedAccent
        isOutgoing -> if (vybColors.isDark) MaterialTheme.colorScheme.primary else vybColors.linkAccent
        else -> receivedGreenTint
    }
    val isVideoCall = call.callType == "video"

    val liquidGlassContainer = if (vybColors.isDark) {
        Color(0xFF151824).copy(alpha = 0.72f)
    } else {
        Color.White.copy(alpha = 0.76f)
    }
    val liquidGlassBorder = Brush.verticalGradient(
        colors = if (vybColors.isDark) {
            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
        } else {
            listOf(
                Color.White.copy(alpha = 0.92f),
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)
            )
        }
    )
    val liquidGlassSheen = Brush.verticalGradient(
        colors = if (vybColors.isDark) {
            listOf(Color.White.copy(alpha = 0.05f), Color.Transparent)
        } else {
            listOf(Color.White.copy(alpha = 0.48f), Color.Transparent)
        }
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = liquidGlassContainer,
        tonalElevation = 0.dp,
        shadowElevation = if (vybColors.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(0.9.dp, liquidGlassBorder),
        modifier = modifier
    ) {
        Box(modifier = Modifier.background(liquidGlassSheen)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    VybAvatar(
                        avatarUrl = peerAvatar,
                        displayName = peerName,
                        size = 48.dp,
                        statusText = null
                    )
                    if (call.groupCall) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Group,
                                    contentDescription = "Llamada grupal",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = peerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isMissedOrRejected) vybColors.missedAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatRelativeTime(call.createdAt),
                            style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("call_timestamp_${call.id}")
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = directionIcon,
                            contentDescription = when {
                                isMissedOrRejected -> "Llamada perdida o rechazada"
                                isOutgoing -> "Llamada saliente"
                                else -> "Llamada recibida"
                            },
                            tint = directionTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        val prefixText = if (call.groupCall) {
                            "Grupo (${call.participantUids.size}) · ${if (isVideoCall) "Video" else "Audio"} · "
                        } else {
                            "${if (isVideoCall) "Video" else "Audio"} · "
                        }
                        Text(
                            text = prefixText,
                            style = MaterialTheme.typography.bodySmall.merge(VybMonoTabularStyle),
                            color = if (!isOutgoing && !isMissedOrRejected) {
                                receivedGreenTint
                            } else {
                                vybColors.secondaryText
                            },
                            fontWeight = if (!isOutgoing && !isMissedOrRejected) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isMissed) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = vybColors.missedAccent.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                    color = vybColors.missedAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                        .testTag("call_missed_label_${call.id}")
                                )
                            }
                        } else {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall.merge(VybMonoTabularStyle),
                                color = if (call.status == "rejected") vybColors.missedAccent else vybColors.secondaryText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                if (isJoinableGroup) {
                    Button(
                        onClick = onJoinGroupCall,
                        colors = ButtonDefaults.buttonColors(containerColor = receivedGreenTint),
                        shape = RoundedCornerShape(999.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("call_history_join_${call.id}")
                    ) {
                        Text("Unirse", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                } else {
                    val actionPillBg = if (vybColors.isDark) {
                        Color.White.copy(alpha = 0.08f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    }
                    val actionPillBorder = if (vybColors.isDark) {
                        Color.White.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                    }
                    val actionIconTint = if (vybColors.isDark) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        vybColors.linkAccent
                    }
                    IconButton(
                        onClick = {
                            if (isVideoCall) {
                                onCallVideo(peerUid, peerName, peerAvatar)
                            } else {
                                onCallAudio(peerUid, peerName, peerAvatar)
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(if (isVideoCall) "call_video_button_${call.id}" else "call_audio_button_${call.id}")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = actionPillBg,
                            border = BorderStroke(0.85.dp, actionPillBorder),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isVideoCall) Icons.Filled.Videocam else Icons.Filled.Call,
                                    contentDescription = if (isVideoCall) "Devolver videollamada" else "Devolver llamada de voz",
                                    tint = actionIconTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CallModal(
    activeCall: ActiveCallUiState,
    currentUserId: String,
    callViewModel: CallViewModel,
    isInPictureInPictureMode: Boolean = false
) {
    val session = activeCall.session ?: return
    val context = LocalContext.current
    val peerProfiles by callViewModel.peerProfiles.collectAsStateWithLifecycle()
    val remoteVideoTracks by callViewModel.remoteVideoTracks.collectAsStateWithLifecycle()
    val isVideoCall = session.callType == "video"
    val isGroup = session.groupCall
    val isOutgoing = session.callerId == currentUserId
    val peerUid = if (isOutgoing) session.calleeId else session.callerId
    val livePeer = if (isGroup) null else peerProfiles[peerUid]
    val peerName = if (isGroup) {
        session.groupTitle?.takeIf { it.isNotBlank() } ?: session.calleeName
    } else {
        livePeer?.displayName?.takeIf { it.isNotBlank() }
            ?: if (isOutgoing) session.calleeName else session.callerName
    }
    val fallbackCallAvatar = if (isGroup) null else if (isOutgoing) session.calleeAvatar else session.callerAvatar
    val peerAvatar = CallViewModel.resolvePeerAvatar(livePeer, fallbackCallAvatar)

    val vybColors = LocalVybColors.current
    val scope = rememberCoroutineScope()
    var pendingAccept by remember { mutableStateOf(false) }
    var showCallPermissionSheet by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grantedMap ->
        val audioOk = grantedMap[Manifest.permission.RECORD_AUDIO] == true ||
            PermissionHelper.hasPermission(context, Manifest.permission.RECORD_AUDIO)
        val videoOk = !isVideoCall || grantedMap[Manifest.permission.CAMERA] == true ||
            PermissionHelper.hasPermission(context, Manifest.permission.CAMERA)
        if (pendingAccept && audioOk && videoOk) {
            pendingAccept = false
            scope.launch {
                PermissionHelper.recordGranted(context, Manifest.permission.RECORD_AUDIO)
                if (isVideoCall) PermissionHelper.recordGranted(context, Manifest.permission.CAMERA)
            }
            callViewModel.acceptIncomingCall(context)
        } else {
            pendingAccept = false
            scope.launch {
                val missing = if (!audioOk) Manifest.permission.RECORD_AUDIO else Manifest.permission.CAMERA
                if (PermissionHelper.recordDenialAndCheckShouldShowSheet(context, missing)) {
                    showCallPermissionSheet = true
                }
            }
        }
    }

    Dialog(
        onDismissRequest = {
            if (!activeCall.isIncoming && !isInPictureInPictureMode) {
                callViewModel.minimizeCall()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        SideEffect {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            if (window != null) {
                WindowCompat.setDecorFitsSystemWindows(window, false)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val formattedDuration = remember(activeCall.durationSeconds) {
                String.format(
                    Locale.getDefault(),
                    "%02d:%02d",
                    activeCall.durationSeconds / 60L,
                    activeCall.durationSeconds % 60L
                )
            }
            val reconnectBadgeLabel = remember(activeCall.reconnectAttempt, activeCall.maxReconnectAttempts) {
                if (activeCall.reconnectAttempt > 0) {
                    "Reconectando (${activeCall.reconnectAttempt}/${activeCall.maxReconnectAttempts})..."
                } else {
                    "Reconectando..."
                }
            }
            val isTransitioningConnection = activeCall.connectionPhase == CallConnectionPhase.CONNECTING ||
                activeCall.connectionPhase == CallConnectionPhase.RECONNECTING

            if (isGroup && !activeCall.isIncoming) {
                val eglContext = callViewModel.getEglContext()
                val otherPeers = remember(session.participantUids, session.activeParticipantUids, currentUserId) {
                    val activeSet = session.activeParticipantUids.toSet()
                    (session.participantUids - currentUserId)
                        .distinct()
                        .sortedByDescending { it in activeSet }
                }
                val activeCount = remember(session.activeParticipantUids, currentUserId) {
                    (session.activeParticipantUids + currentUserId).distinct().size
                }
                val groupPhaseLabel = when (activeCall.connectionPhase) {
                    CallConnectionPhase.RINGING -> "Llamando..."
                    CallConnectionPhase.CONNECTING -> "Conectando..."
                    CallConnectionPhase.RECONNECTING -> reconnectBadgeLabel
                    CallConnectionPhase.FAILED -> "Sin conexión"
                    CallConnectionPhase.CONNECTED -> formattedDuration
                    CallConnectionPhase.IDLE -> formattedDuration
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 148.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 48.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when (activeCall.connectionPhase) {
                                CallConnectionPhase.RECONNECTING -> Color(0xFFF59E0B).copy(alpha = 0.22f)
                                CallConnectionPhase.FAILED -> vybColors.missedAccent.copy(alpha = 0.24f)
                                else -> Color.White.copy(alpha = 0.12f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when (activeCall.connectionPhase) {
                                    CallConnectionPhase.RECONNECTING -> Color(0xFFFBBF24).copy(alpha = 0.6f)
                                    CallConnectionPhase.FAILED -> vybColors.missedAccent.copy(alpha = 0.6f)
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                            ),
                            modifier = Modifier.testTag("group_call_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isTransitioningConnection) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = if (activeCall.connectionPhase == CallConnectionPhase.RECONNECTING) {
                                            Color(0xFFFBBF24)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                } else {
                                    Icon(Icons.Filled.Group, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                                Text(
                                    text = "$peerName · $activeCount en sala · $groupPhaseLabel",
                                    style = MaterialTheme.typography.labelLarge.merge(VybMonoTabularStyle),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        val groupQuality = activeCall.callQuality
                        if (!isInPictureInPictureMode &&
                            activeCall.connectionPhase == CallConnectionPhase.CONNECTED &&
                            groupQuality != null
                        ) {
                            CallSignalQualityPill(
                                telemetry = groupQuality,
                                isVideoCall = isVideoCall && activeCall.isVideoEnabled
                            )
                        }
                    }

                    if (activeCall.connectionPhase == CallConnectionPhase.FAILED) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = vybColors.missedAccent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, vybColors.missedAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activeCall.errorMessage ?: "Conexión grupal interrumpida.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(10.dp))
                                Button(
                                    onClick = { callViewModel.retryCallConnection() },
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("call_retry_connection_button")
                                ) {
                                    Text("Reintentar")
                                }
                            }
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (otherPeers.size <= 1) 1 else 2),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("group_call_participants_grid"),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gridItems(otherPeers, key = { it }) { memberUid ->
                            val memberProfile = peerProfiles[memberUid]
                            val memberName = memberProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Integrante"
                            val memberAvatar = memberProfile?.avatarUrl
                            val isMemberActive = memberUid in session.activeParticipantUids
                            val isMemberDeclined = memberUid in session.declinedUids
                            val hasVideoTrack = isVideoCall &&
                                remoteVideoTracks[memberUid] != null && eglContext != null

                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF141414),
                                border = BorderStroke(
                                    1.dp,
                                    if (isMemberActive) vybColors.sageGreen.copy(alpha = 0.65f) else Color(0xFF262930)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(if (otherPeers.size <= 2) 0.9f else 0.82f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (hasVideoTrack && eglContext != null) {
                                        var peerRenderer by remember(memberUid) { mutableStateOf<SurfaceViewRenderer?>(null) }
                                        AndroidView(
                                            factory = { ctx ->
                                                SurfaceViewRenderer(ctx).apply {
                                                    init(eglContext, null)
                                                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                                    setEnableHardwareScaler(true)
                                                    setMirror(false)
                                                    peerRenderer = this
                                                    callViewModel.attachRemoteRendererForPeer(memberUid, this)
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        DisposableEffect(memberUid) {
                                            onDispose {
                                                peerRenderer?.let { renderer ->
                                                    callViewModel.detachRemoteRendererForPeer(memberUid, renderer)
                                                    runCatching { renderer.release() }
                                                }
                                            }
                                        }
                                    } else {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            VybAvatar(
                                                avatarUrl = memberAvatar,
                                                displayName = memberName,
                                                size = 64.dp,
                                                showGradientRing = isMemberActive
                                            )
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = memberName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = when {
                                                    isMemberActive -> "En llamada"
                                                    isMemberDeclined -> "Rechazada"
                                                    else -> "Invitado..."
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMemberActive) vybColors.sageGreen else Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                    }

                                    if (hasVideoTrack) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = Color.Black.copy(alpha = 0.6f),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = memberName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isVideoCall && activeCall.isVideoEnabled && eglContext != null) {
                    var localView by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                init(eglContext, null)
                                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                setEnableHardwareScaler(true)
                                setZOrderMediaOverlay(true)
                                setMirror(activeCall.isFrontCamera)
                                localView = this
                                callViewModel.attachLocalRenderer(this)
                            }
                        },
                        update = { renderer ->
                            renderer.setMirror(activeCall.isFrontCamera)
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(width = 96.dp, height = 136.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            callViewModel.detachLocalRenderer(localView)
                            runCatching { localView?.release() }
                        }
                    }
                }
            } else {
                val eglContext = callViewModel.getEglContext()
                val hasDirectRemoteVideo = isVideoCall && !activeCall.isIncoming &&
                    remoteVideoTracks.isNotEmpty() && eglContext != null

                // Remote 1:1 Video renderer stays active even when local camera is toggled off
                if (isVideoCall && !activeCall.isIncoming && eglContext != null) {
                    var remoteView by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                init(eglContext, null)
                                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                setEnableHardwareScaler(true)
                                setMirror(false)
                                remoteView = this
                                callViewModel.attachRemoteRenderer(this)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            callViewModel.detachRemoteRenderer(remoteView)
                            runCatching { remoteView?.release() }
                        }
                    }
                }

                // Local PiP Video renderer with native WebRTC mirroring
                if (isVideoCall && activeCall.isVideoEnabled && !activeCall.isIncoming && eglContext != null) {
                    var localView by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                init(eglContext, null)
                                setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                                setEnableHardwareScaler(true)
                                setZOrderMediaOverlay(true)
                                setMirror(activeCall.isFrontCamera)
                                localView = this
                                callViewModel.attachLocalRenderer(this)
                            }
                        },
                        update = { renderer ->
                            renderer.setMirror(activeCall.isFrontCamera)
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(width = 112.dp, height = 160.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            callViewModel.detachLocalRenderer(localView)
                            runCatching { localView?.release() }
                        }
                    }
                }

                val showCenterPeerCard = !hasDirectRemoteVideo ||
                    activeCall.isIncoming ||
                    activeCall.connectionPhase == CallConnectionPhase.FAILED

                if (showCenterPeerCard) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val pulseTransition = rememberInfiniteTransition(label = "call_ring_pulse")
                        val shouldPulse = activeCall.connectionPhase != CallConnectionPhase.CONNECTED &&
                            activeCall.connectionPhase != CallConnectionPhase.FAILED
                        val ringScale by pulseTransition.animateFloat(
                            initialValue = 1f,
                            targetValue = if (shouldPulse) 1.16f else 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "ring_scale"
                        )
                        val ringAlpha by pulseTransition.animateFloat(
                            initialValue = 0.45f,
                            targetValue = 0.1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "ring_alpha"
                        )
                        Box(contentAlignment = Alignment.Center) {
                            if (shouldPulse) {
                                Box(
                                    modifier = Modifier
                                        .size(126.dp)
                                        .graphicsLayer {
                                            scaleX = ringScale
                                            scaleY = ringScale
                                            alpha = ringAlpha
                                        }
                                        .clip(CircleShape)
                                        .background(vybColors.accentBrush)
                                )
                            }
                            VybAvatar(
                                avatarUrl = peerAvatar,
                                displayName = peerName,
                                size = 110.dp,
                                showGradientRing = true
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = peerName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        val statusLabel = when {
                            activeCall.isIncoming && isGroup ->
                                "Llamada grupal ${if (isVideoCall) "de video" else "de voz"} · ${session.callerName}"
                            activeCall.isIncoming ->
                                "Llamada ${if (isVideoCall) "de video" else "de voz"} entrante..."
                            activeCall.connectionPhase == CallConnectionPhase.CONNECTING ->
                                if (isVideoCall) "Conectando video..." else "Conectando audio..."
                            activeCall.connectionPhase == CallConnectionPhase.RECONNECTING ->
                                reconnectBadgeLabel
                            activeCall.connectionPhase == CallConnectionPhase.FAILED ->
                                "Sin conexión"
                            activeCall.connectionPhase == CallConnectionPhase.CONNECTED || activeCall.isConnected ->
                                formattedDuration
                            else -> "Llamando..."
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when (activeCall.connectionPhase) {
                                CallConnectionPhase.RECONNECTING -> Color(0xFFF59E0B).copy(alpha = 0.2f)
                                CallConnectionPhase.FAILED -> vybColors.missedAccent.copy(alpha = 0.22f)
                                CallConnectionPhase.CONNECTED -> vybColors.sageGreen.copy(alpha = 0.18f)
                                else -> Color.White.copy(alpha = 0.10f)
                            },
                            border = BorderStroke(
                                1.dp,
                                when (activeCall.connectionPhase) {
                                    CallConnectionPhase.RECONNECTING -> Color(0xFFFBBF24).copy(alpha = 0.55f)
                                    CallConnectionPhase.FAILED -> vybColors.missedAccent.copy(alpha = 0.55f)
                                    CallConnectionPhase.CONNECTED -> vybColors.sageGreen.copy(alpha = 0.5f)
                                    else -> Color.White.copy(alpha = 0.16f)
                                }
                            ),
                            modifier = Modifier.testTag("call_connection_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!activeCall.isIncoming && isTransitioningConnection) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = if (activeCall.connectionPhase == CallConnectionPhase.RECONNECTING) {
                                            Color(0xFFFBBF24)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                } else if (!activeCall.isIncoming && activeCall.connectionPhase == CallConnectionPhase.CONNECTED) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(vybColors.sageGreen)
                                    )
                                }
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.titleSmall.merge(VybMonoTabularStyle),
                                    color = when (activeCall.connectionPhase) {
                                        CallConnectionPhase.RECONNECTING -> Color(0xFFFDE68A)
                                        CallConnectionPhase.FAILED -> Color(0xFFFCA5A5)
                                        else -> Color.White
                                    }
                                )
                            }
                        }
                        val voiceQuality = activeCall.callQuality
                        if (!activeCall.isIncoming &&
                            !isInPictureInPictureMode &&
                            activeCall.connectionPhase == CallConnectionPhase.CONNECTED &&
                            voiceQuality != null
                        ) {
                            Spacer(Modifier.height(10.dp))
                            CallSignalQualityPill(
                                telemetry = voiceQuality,
                                isVideoCall = isVideoCall && activeCall.isVideoEnabled
                            )
                        }
                        activeCall.errorMessage?.let { err ->
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFCA5A5),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier
                                    .widthIn(max = 320.dp)
                                    .padding(horizontal = 8.dp)
                                    .testTag("call_error_diagnostic_text")
                            )
                        }
                        if (!activeCall.isIncoming && activeCall.connectionPhase == CallConnectionPhase.FAILED) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { callViewModel.retryCallConnection() },
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("call_retry_connection_button")
                            ) {
                                Text("Reintentar conexión")
                            }
                        }
                    }
                } else {
                    // Connected / reconnecting video overlay pill
                    val topPillLabel = when (activeCall.connectionPhase) {
                        CallConnectionPhase.RECONNECTING -> "$peerName · $reconnectBadgeLabel"
                        CallConnectionPhase.CONNECTING -> "$peerName · Conectando..."
                        else -> "$peerName · $formattedDuration"
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 64.dp, top = 14.dp, end = 140.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (activeCall.connectionPhase == CallConnectionPhase.RECONNECTING) {
                                Color(0xCC92400E)
                            } else {
                                Color.Black.copy(alpha = 0.58f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (activeCall.connectionPhase == CallConnectionPhase.RECONNECTING) {
                                    Color(0xFFFBBF24).copy(alpha = 0.65f)
                                } else {
                                    Color.White.copy(alpha = 0.14f)
                                }
                            ),
                            modifier = Modifier.testTag("call_connection_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isTransitioningConnection) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFFFBBF24)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(vybColors.sageGreen)
                                    )
                                }
                                Text(
                                    text = topPillLabel,
                                    style = MaterialTheme.typography.labelLarge.merge(VybMonoTabularStyle),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val videoQuality = activeCall.callQuality
                        if (!activeCall.isIncoming &&
                            !isInPictureInPictureMode &&
                            activeCall.connectionPhase == CallConnectionPhase.CONNECTED &&
                            videoQuality != null
                        ) {
                            CallSignalQualityPill(
                                telemetry = videoQuality,
                                isVideoCall = isVideoCall && activeCall.isVideoEnabled
                            )
                        }
                    }
                }
            }

            if (!activeCall.isIncoming && !isInPictureInPictureMode) {
                IconButton(
                    onClick = { callViewModel.minimizeCall() },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 10.dp)
                        .testTag("call_minimize_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.52f))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Minimizar llamada",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Elevated floating call dock comfortably above bottom gesture bar (hidden in compact PiP window)
            if (!isInPictureInPictureMode) {
            Surface(
                shape = RoundedCornerShape(34.dp),
                color = vybColors.callGlassDockSurface,
                border = BorderStroke(1.dp, vybColors.callGlassBorder),
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 44.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeCall.isIncoming) {
                        IconButton(
                            onClick = { callViewModel.rejectOrEndCall() },
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(vybColors.missedAccent)
                                .testTag("call_reject_button")
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "Rechazar llamada", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                val needed = buildList {
                                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                        add(Manifest.permission.RECORD_AUDIO)
                                    }
                                    if (isVideoCall && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                                        add(Manifest.permission.CAMERA)
                                    }
                                }
                                if (needed.isEmpty()) {
                                    callViewModel.acceptIncomingCall(context)
                                } else {
                                    pendingAccept = true
                                    permissionLauncher.launch(needed.toTypedArray())
                                }
                            },
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(vybColors.sageGreen)
                                .testTag("call_accept_button")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "Contestar llamada", tint = Color.White)
                        }
                    } else {
                        CallControlCircle(
                            icon = if (activeCall.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = "Silenciar",
                            active = activeCall.isMuted,
                            onClick = { callViewModel.toggleMute() }
                        )
                        if (isVideoCall) {
                            CallControlCircle(
                                icon = if (activeCall.isVideoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                label = "Cámara",
                                active = !activeCall.isVideoEnabled,
                                onClick = { callViewModel.toggleVideo() }
                            )
                            CallControlCircle(
                                icon = Icons.Filled.Cameraswitch,
                                label = "Rotar",
                                active = false,
                                onClick = { callViewModel.switchCamera() }
                            )
                        }
                        CallControlCircle(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "Altavoz",
                            active = activeCall.isSpeakerOn,
                            onClick = { callViewModel.toggleSpeaker() }
                        )
                        IconButton(
                            onClick = { callViewModel.rejectOrEndCall() },
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(vybColors.missedAccent)
                                .testTag("call_hangup_button")
                        ) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "Colgar", tint = Color.White)
                        }
                    }
                }
            }
            }
        }
    }

    if (showCallPermissionSheet) {
        PermissionDenialBottomSheet(
            feature = if (isVideoCall) PermissionFeature.CAMERA else PermissionFeature.MICROPHONE,
            onDismiss = { showCallPermissionSheet = false },
            onOpenSettings = {
                showCallPermissionSheet = false
                PermissionHelper.openAppSettings(context)
            }
        )
    }
}

@Composable
private fun CallControlCircle(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = {
                scope.launch {
                    scale.snapTo(0.86f)
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            },
            modifier = Modifier
                .size(52.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(CircleShape)
                .background(if (active) Color.White else Color.White.copy(alpha = 0.18f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.Black else Color.White
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.88f))
    }
}

@Composable
fun ActiveCallFloatingBar(
    activeCall: ActiveCallUiState,
    currentUserId: String,
    callViewModel: CallViewModel,
    modifier: Modifier = Modifier
) {
    val session = activeCall.session ?: return
    val vybColors = LocalVybColors.current
    val peerProfiles by callViewModel.peerProfiles.collectAsStateWithLifecycle()
    val isGroup = session.groupCall
    val isOutgoing = session.callerId == currentUserId
    val peerUid = if (isOutgoing) session.calleeId else session.callerId
    val livePeer = if (isGroup) null else peerProfiles[peerUid]
    val peerName = if (isGroup) {
        session.groupTitle?.takeIf { it.isNotBlank() } ?: session.calleeName
    } else {
        livePeer?.displayName?.takeIf { it.isNotBlank() }
            ?: if (isOutgoing) session.calleeName else session.callerName
    }

    val formattedDuration = remember(activeCall.durationSeconds) {
        String.format(
            Locale.getDefault(),
            "%02d:%02d",
            activeCall.durationSeconds / 60L,
            activeCall.durationSeconds % 60L
        )
    }
    val statusText = when (activeCall.connectionPhase) {
        CallConnectionPhase.RINGING -> "Llamando…"
        CallConnectionPhase.CONNECTING -> "Conectando…"
        CallConnectionPhase.RECONNECTING -> "Reconectando…"
        CallConnectionPhase.FAILED -> "Sin conexión"
        CallConnectionPhase.CONNECTED, CallConnectionPhase.IDLE -> formattedDuration
    }
    val dotColor = when (activeCall.connectionPhase) {
        CallConnectionPhase.RECONNECTING -> Color(0xFFFBBF24)
        CallConnectionPhase.FAILED -> vybColors.missedAccent
        else -> vybColors.sageGreen
    }
    val pulseTransition = rememberInfiniteTransition(label = "minimized_call_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse
        ),
        label = "minimized_call_dot_alpha"
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xF0151822),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.55f)),
        shadowElevation = 10.dp,
        tonalElevation = 6.dp,
        modifier = modifier
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .widthIn(max = 520.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .clickable { callViewModel.restoreCall() }
            .testTag("active_call_floating_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer { alpha = pulseAlpha }
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peerName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (session.callType == "video") "Videollamada" else "Llamada"} · $statusText · Toca para volver",
                    style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { callViewModel.toggleMute() },
                modifier = Modifier.testTag("minimized_call_mute_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (activeCall.isMuted) Color.White else Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (activeCall.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                        contentDescription = if (activeCall.isMuted) "Activar micrófono" else "Silenciar",
                        tint = if (activeCall.isMuted) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            IconButton(
                onClick = { callViewModel.rejectOrEndCall() },
                modifier = Modifier.testTag("minimized_call_hangup_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(vybColors.missedAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CallEnd,
                        contentDescription = "Colgar llamada",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dedicated edge-to-edge Picture-in-Picture view rendered directly inside the Activity window
 * (never inside a Dialog). Focuses exclusively on the remote person being called — never
 * displays the local self-camera preview, heavy controls, or clipped margins.
 */
@Composable
fun CallPictureInPictureView(
    activeCall: ActiveCallUiState,
    currentUserId: String,
    callViewModel: CallViewModel,
    modifier: Modifier = Modifier
) {
    val session = activeCall.session ?: return
    val vybColors = LocalVybColors.current
    val peerProfiles by callViewModel.peerProfiles.collectAsStateWithLifecycle()
    val remoteVideoTracks by callViewModel.remoteVideoTracks.collectAsStateWithLifecycle()
    val eglContext = callViewModel.getEglContext()

    val isVideoCall = session.callType == "video"
    val isGroup = session.groupCall
    val isOutgoing = session.callerId == currentUserId
    val peerUid = if (isOutgoing) session.calleeId else session.callerId
    val livePeer = if (isGroup) null else peerProfiles[peerUid]
    val peerName = if (isGroup) {
        session.groupTitle?.takeIf { it.isNotBlank() } ?: session.calleeName
    } else {
        livePeer?.displayName?.takeIf { it.isNotBlank() }
            ?: if (isOutgoing) session.calleeName else session.callerName
    }
    val fallbackCallAvatar = if (isGroup) null else if (isOutgoing) session.calleeAvatar else session.callerAvatar
    val peerAvatar = CallViewModel.resolvePeerAvatar(livePeer, fallbackCallAvatar)

    val formattedDuration = remember(activeCall.durationSeconds) {
        String.format(
            Locale.getDefault(),
            "%02d:%02d",
            activeCall.durationSeconds / 60L,
            activeCall.durationSeconds % 60L
        )
    }
    val statusText = when {
        activeCall.connectionPhase == CallConnectionPhase.CONNECTED || activeCall.isConnected -> formattedDuration
        activeCall.connectionPhase == CallConnectionPhase.CONNECTING -> "Conectando…"
        activeCall.connectionPhase == CallConnectionPhase.RECONNECTING -> "Reconectando…"
        activeCall.connectionPhase == CallConnectionPhase.FAILED -> "Sin conexión"
        else -> "Llamando…"
    }

    val activeGroupVideoPeerUid = remember(isGroup, isVideoCall, session.activeParticipantUids, remoteVideoTracks, currentUserId) {
        if (!isGroup || !isVideoCall) {
            null
        } else {
            session.activeParticipantUids
                .firstOrNull { it != currentUserId && remoteVideoTracks[it] != null }
                ?: remoteVideoTracks.keys.firstOrNull { it != currentUserId }
        }
    }
    val hasDirectRemoteVideo = !isGroup && isVideoCall && !activeCall.isIncoming &&
        remoteVideoTracks.isNotEmpty() && eglContext != null
    val hasGroupRemoteVideo = isGroup && activeGroupVideoPeerUid != null && eglContext != null

    val displayedName = if (hasGroupRemoteVideo) {
        peerProfiles[activeGroupVideoPeerUid]?.displayName?.takeIf { it.isNotBlank() } ?: peerName
    } else {
        peerName
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C12))
            .testTag("call_pip_view")
    ) {
        val compactAvatarSize = (minOf(maxWidth, maxHeight) * 0.44f).coerceIn(44.dp, 76.dp)

        when {
            hasDirectRemoteVideo -> {
                var remoteView by remember { mutableStateOf<SurfaceViewRenderer?>(null) }
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).apply {
                            init(eglContext, null)
                            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                            setEnableHardwareScaler(true)
                            setMirror(false)
                            remoteView = this
                            callViewModel.attachRemoteRenderer(this)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                DisposableEffect(Unit) {
                    onDispose {
                        callViewModel.detachRemoteRenderer(remoteView)
                        runCatching { remoteView?.release() }
                    }
                }
            }

            hasGroupRemoteVideo && activeGroupVideoPeerUid != null -> {
                var peerRenderer by remember(activeGroupVideoPeerUid) { mutableStateOf<SurfaceViewRenderer?>(null) }
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).apply {
                            init(eglContext, null)
                            setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                            setEnableHardwareScaler(true)
                            setMirror(false)
                            peerRenderer = this
                            callViewModel.attachRemoteRendererForPeer(activeGroupVideoPeerUid, this)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                DisposableEffect(activeGroupVideoPeerUid) {
                    onDispose {
                        peerRenderer?.let { renderer ->
                            callViewModel.detachRemoteRendererForPeer(activeGroupVideoPeerUid, renderer)
                            runCatching { renderer.release() }
                        }
                    }
                }
            }

            else -> {
                // Clean remote-focused avatar card with exact 1:1 circle (never squished or overlapped by self camera)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF141824),
                                    Color(0xFF090B10)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        VybAvatar(
                            avatarUrl = peerAvatar,
                            displayName = displayedName,
                            size = compactAvatarSize,
                            showGradientRing = true
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = displayedName,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = statusText,
                            color = when (activeCall.connectionPhase) {
                                CallConnectionPhase.CONNECTED -> vybColors.sageGreen
                                CallConnectionPhase.RECONNECTING -> Color(0xFFFBBF24)
                                CallConnectionPhase.FAILED -> Color(0xFFFCA5A5)
                                else -> Color.White.copy(alpha = 0.72f)
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Compact bottom overlay name pill ONLY when remote video fills the PiP window
        if (hasDirectRemoteVideo || hasGroupRemoteVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.76f))
                        )
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeCall.connectionPhase == CallConnectionPhase.RECONNECTING) {
                                    Color(0xFFFBBF24)
                                } else {
                                    vybColors.sageGreen
                                }
                            )
                    )
                    Text(
                        text = displayedName,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

