package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.StopCircle
import com.example.ui.components.VybGlassAlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.LiveLocationCluster
import com.example.core.LiveLocationClusterer
import com.example.core.LocationHelper
import com.example.core.MapAvatarMarkerRenderer
import com.example.core.MapsConfigHelper
import com.example.core.PermissionDenialBottomSheet
import com.example.core.PermissionFeature
import com.example.core.PermissionHelper
import com.example.data.model.Chat
import com.example.data.model.LiveLocationScope
import com.example.data.model.LiveLocationShare
import com.example.data.model.PrivateUser
import com.example.data.model.SavedContact
import com.example.data.model.VybConstants
import com.example.ui.components.VybAvatar
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun LiveLocationActiveBanner(
    activeShares: List<LiveLocationShare>,
    currentUid: String,
    isGroup: Boolean,
    onOpenMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeShares.isEmpty()) return
    val vybColors = LocalVybColors.current
    val amISharing = activeShares.any { it.userId == currentUid }
    val countLabel = if (isGroup) {
        "${activeShares.size}/${VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS} compartiendo ubicación en vivo"
    } else if (amISharing && activeShares.size == 1) {
        "Estás compartiendo tu ubicación en vivo"
    } else {
        "${activeShares.first().displayName} comparte su ubicación en vivo"
    }

    Surface(
        onClick = onOpenMap,
        color = vybColors.sageGreen.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, vybColors.sageGreen.copy(alpha = 0.38f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_live_location_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(vybColors.sageGreen.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.GpsFixed,
                    contentDescription = "Ubicación en vivo",
                    tint = vybColors.sageGreen,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = vybColors.sageGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Toca para ver el mapa en tiempo real y distancias",
                    style = MaterialTheme.typography.labelSmall,
                    color = vybColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vybColors.sageGreen
            ) {
                Text(
                    text = "Ver mapa",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun LiveLocationChatMapSheet(
    chat: Chat,
    chatTitle: String,
    currentUid: String,
    privateUser: PrivateUser?,
    savedContacts: List<SavedContact>,
    activeShares: List<LiveLocationShare>,
    isStarting: Boolean,
    onStartSharing: (durationMin: Int) -> Unit,
    onStopSharing: () -> Unit,
    onSendStaticLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val scope = rememberCoroutineScope()
    val hasValidMapsKey = remember(context) { MapsConfigHelper.hasValidMapsApiKey(context) }
    var hasLocationPermission by remember(context) {
        mutableStateOf(PermissionHelper.hasAnyLocationPermission(context))
    }
    var showLocationDenialSheet by remember { mutableStateOf(false) }
    var pendingLocationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            PermissionHelper.hasAnyLocationPermission(context)
        hasLocationPermission = granted
        if (granted) {
            scope.launch {
                PermissionHelper.recordGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)
                PermissionHelper.recordGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            }
            val action = pendingLocationAction
            pendingLocationAction = null
            action?.invoke()
        } else {
            pendingLocationAction = null
            scope.launch {
                val showSheet = PermissionHelper.recordDenialAndCheckShouldShowSheet(
                    context = context,
                    permission = Manifest.permission.ACCESS_FINE_LOCATION
                )
                if (showSheet) {
                    showLocationDenialSheet = true
                }
            }
        }
    }

    fun runWithLocationPermission(action: () -> Unit) {
        if (PermissionHelper.hasAnyLocationPermission(context)) {
            hasLocationPermission = true
            action()
        } else {
            pendingLocationAction = action
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val darkMapStyle = remember(context, vybColors.isDark) {
        if (vybColors.isDark) {
            runCatching { MapStyleOptions.loadRawResourceStyle(context, R.raw.vyb_map_style_dark) }.getOrNull()
        } else {
            null
        }
    }

    LaunchedEffect(hasValidMapsKey) {
        if (hasValidMapsKey) {
            runCatching {
                MapsInitializer.initialize(context.applicationContext, MapsInitializer.Renderer.LATEST) {}
            }
        }
    }

    val privacyScope = LiveLocationScope.fromKey(privateUser?.liveLocationScope)
    val defaultDuration = (privateUser?.liveLocationDurationMin ?: 60L).toInt().coerceIn(5, 480)
    val showDistance = privateUser?.liveLocationShowDistance ?: true

    var selectedDurationMin by remember(defaultDuration) { mutableIntStateOf(defaultDuration) }
    var focusedShareUid by remember { mutableStateOf<String?>(null) }
    var showPrivacyConfirmDialog by remember { mutableStateOf(false) }
    var isMapLoaded by remember { mutableStateOf(false) }
    var localUserLatLng by remember { mutableStateOf<LatLng?>(null) }
    var didAutoCenterLocalGps by remember { mutableStateOf(false) }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            val info = runCatching { LocationHelper(context).fetchPrivateLocation().getOrNull() }.getOrNull()
            if (info != null) {
                localUserLatLng = LatLng(info.latitude, info.longitude)
            }
        }
    }

    val amISharing = activeShares.any { it.userId == currentUid }
    val myShare = activeShares.firstOrNull { it.userId == currentUid }
    val focusedShare = remember(activeShares, focusedShareUid) {
        focusedShareUid?.let { uid -> activeShares.firstOrNull { it.userId == uid } }
    }
    val groupAtCapacity = !amISharing &&
        chat.chatType == "group" &&
        activeShares.size >= VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS

    val isContactsOnlyAllowed = remember(chat, savedContacts, currentUid) {
        val contactUids = savedContacts.map { it.contactUid }.toSet()
        val others = chat.participantUids.filter { it != currentUid }
        others.isNotEmpty() && others.all { it in contactUids }
    }

    val initialCenter = remember {
        val first = activeShares.firstOrNull()
        when {
            first != null -> LatLng(first.latitude, first.longitude)
            localUserLatLng != null -> localUserLatLng!!
            else -> LatLng(9.9281, -84.0907) // San José, Costa Rica default
        }
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCenter, if (activeShares.size <= 1) 15f else 13.5f)
    }

    val sharesCoordSignature = remember(activeShares) {
        activeShares.joinToString("|") {
            "${it.userId}:${String.format(Locale.US, "%.5f,%.5f", it.latitude, it.longitude)}"
        }
    }

    suspend fun centerCameraOnActiveTarget() {
        runCatching {
            val targetFocused = focusedShare
            when {
                targetFocused != null -> {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(targetFocused.latitude, targetFocused.longitude),
                            16f
                        )
                    )
                }
                activeShares.size == 1 -> {
                    val only = activeShares.first()
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(LatLng(only.latitude, only.longitude), 15.5f)
                    )
                }
                activeShares.size > 1 -> {
                    val boundsBuilder = LatLngBounds.Builder()
                    activeShares.forEach { boundsBuilder.include(LatLng(it.latitude, it.longitude)) }
                    val bounds = boundsBuilder.build()
                    val spanLat = kotlin.math.abs(bounds.northeast.latitude - bounds.southwest.latitude)
                    val spanLng = kotlin.math.abs(bounds.northeast.longitude - bounds.southwest.longitude)
                    if (spanLat > 0.0005 || spanLng > 0.0005) {
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngBounds(bounds, 120)
                        )
                    } else {
                        val avgLat = activeShares.sumOf { it.latitude } / activeShares.size
                        val avgLng = activeShares.sumOf { it.longitude } / activeShares.size
                        cameraPositionState.animate(
                            CameraUpdateFactory.newLatLngZoom(LatLng(avgLat, avgLng), 15f)
                        )
                    }
                }
                localUserLatLng != null -> {
                    cameraPositionState.animate(
                        CameraUpdateFactory.newLatLngZoom(localUserLatLng!!, 15f)
                    )
                }
            }
        }
    }

    LaunchedEffect(isMapLoaded, sharesCoordSignature, focusedShareUid, localUserLatLng, hasValidMapsKey) {
        if (!hasValidMapsKey) return@LaunchedEffect
        val immediateTarget = focusedShare?.let { LatLng(it.latitude, it.longitude) }
            ?: activeShares.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            ?: localUserLatLng
        if (!isMapLoaded) {
            if (immediateTarget != null) {
                runCatching {
                    cameraPositionState.move(
                        CameraUpdateFactory.newLatLngZoom(
                            immediateTarget,
                            if (activeShares.size <= 1) 15.5f else 13.5f
                        )
                    )
                }
            }
            return@LaunchedEffect
        }
        if (activeShares.isNotEmpty() || focusedShare != null) {
            centerCameraOnActiveTarget()
        } else if (localUserLatLng != null && !didAutoCenterLocalGps) {
            didAutoCenterLocalGps = true
            centerCameraOnActiveTarget()
        }
    }

    val clusters = remember(activeShares, cameraPositionState.position.zoom) {
        LiveLocationClusterer.clusterLiveLocations(
            shares = activeShares,
            zoomLevel = cameraPositionState.position.zoom
        )
    }

    // Asynchronously load real profile photos (both https:// and data:image base64) into crisp Google Maps BitmapDescriptors
    val markerAvatarSignature = remember(clusters, currentUid, vybColors.isDark, isMapLoaded) {
        clusters.joinToString("|") { c ->
            "${c.id}:${c.members.size}:${c.primaryMember.userId}:${c.primaryMember.displayName}:${c.primaryMember.avatarUrl.orEmpty()}"
        } + "|dark=${vybColors.isDark}|loaded=$isMapLoaded"
    }
    val markerIcons by produceState<Map<String, BitmapDescriptor>>(
        initialValue = emptyMap(),
        key1 = markerAvatarSignature,
        key2 = hasValidMapsKey
    ) {
        if (!hasValidMapsKey || clusters.isEmpty()) return@produceState
        val built = mutableMapOf<String, BitmapDescriptor>()
        clusters.forEach { cluster ->
            val descriptor = if (cluster.isCluster) {
                MapAvatarMarkerRenderer.buildClusterPinDescriptor(
                    context = context,
                    primaryAvatarUrl = cluster.primaryMember.avatarUrl,
                    memberCount = cluster.members.size,
                    isDarkTheme = vybColors.isDark
                )
            } else {
                val member = cluster.primaryMember
                MapAvatarMarkerRenderer.buildUserPinDescriptor(
                    context = context,
                    avatarUrl = member.avatarUrl,
                    displayName = member.displayName,
                    isSelf = member.userId == currentUid,
                    isDarkTheme = vybColors.isDark
                )
            }
            if (descriptor != null) {
                built[cluster.id] = descriptor
            }
        }
        value = built
    }

    fun tryStartWithPrivacyRules() {
        when (privacyScope) {
            LiveLocationScope.NOBODY -> Unit // Button disabled with privacy message
            LiveLocationScope.ASK_EACH_TIME -> showPrivacyConfirmDialog = true
            LiveLocationScope.CONTACTS_ONLY -> {
                if (isContactsOnlyAllowed) {
                    onStartSharing(selectedDurationMin)
                } else {
                    showPrivacyConfirmDialog = true
                }
            }
            LiveLocationScope.ALL_CHATS -> onStartSharing(selectedDurationMin)
        }
    }

    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.Expanded,
            skipHiddenState = true
        )
    )

    // Material 3 BottomSheetScaffold keeps GoogleMap gestures 100% unobstructed while letting users slide controls smoothly
    BottomSheetScaffold(
        scaffoldState = scaffoldState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_location_map_sheet"),
        containerColor = MaterialTheme.colorScheme.background,
        sheetPeekHeight = 104.dp,
        sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        sheetContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        sheetContentColor = MaterialTheme.colorScheme.onSurface,
        sheetShadowElevation = 10.dp,
        sheetDragHandle = {
            BottomSheetDefaults.DragHandle(
                color = vybColors.hairlineBorder
            )
        },
        sheetContent = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 18.dp, end = 18.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Always-visible summary header (remains accessible even in collapsed peek state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (amISharing) {
                                "Compartiendo ubicación en vivo"
                            } else {
                                "Compartir ubicación en tiempo real"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeShares.isNotEmpty()) {
                                "${activeShares.size} ${if (activeShares.size == 1) "persona activa" else "personas activas"} en este chat"
                            } else {
                                "Elige la duración para compartir tu GPS en directo"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vybColors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (amISharing) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = vybColors.sageGreen.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, vybColors.sageGreen.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "EN VIVO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = vybColors.sageGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Active participants horizontal chip strip inside the M3 bottom sheet
                if (activeShares.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(activeShares, key = { it.userId }) { share ->
                            val distLabel = if (showDistance && myShare != null && share.userId != currentUid) {
                                LocationHelper.formatDistanceLabel(
                                    LocationHelper.distanceMetersBetween(
                                        myShare.latitude,
                                        myShare.longitude,
                                        share.latitude,
                                        share.longitude
                                    )
                                )
                            } else null
                            val isFocused = focusedShareUid == share.userId
                            Surface(
                                onClick = {
                                    focusedShareUid = share.userId
                                    scope.launch {
                                        runCatching {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(
                                                    LatLng(share.latitude, share.longitude),
                                                    16f
                                                )
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isFocused) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (share.userId == currentUid) vybColors.sageGreen else vybColors.hairlineBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    VybAvatar(
                                        avatarUrl = share.avatarUrl,
                                        displayName = share.displayName,
                                        size = 24.dp
                                    )
                                    Column {
                                        Text(
                                            text = if (share.userId == currentUid) "Tú" else share.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        if (distLabel != null) {
                                            Text(
                                                text = distLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = vybColors.sageGreen,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (privacyScope == LiveLocationScope.NOBODY && !amISharing) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Tu privacidad de ubicación está en 'Desactivado (Nadie)'. Cámbiala en Perfil > Configuración > Privacidad y Alertas.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                } else if (groupAtCapacity) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Group, contentDescription = null)
                            Text(
                                text = "Este grupo alcanzó el máximo de ${VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS} participantes compartiendo en vivo.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                } else if (!amISharing) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15 to "15 min", 60 to "1 hora", 480 to "8 horas").forEach { (mins, label) ->
                            FilterChip(
                                selected = selectedDurationMin == mins,
                                onClick = { selectedDurationMin = mins },
                                label = {
                                    Text(
                                        text = label,
                                        fontWeight = if (selectedDurationMin == mins) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selectedDurationMin == mins,
                                    borderColor = vybColors.hairlineBorder,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier.testTag("live_location_duration_$mins")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (amISharing) {
                        Button(
                            onClick = onStopSharing,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .heightIn(min = 48.dp)
                                .testTag("live_location_stop_button")
                        ) {
                            Icon(Icons.Filled.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Dejar de compartir", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Button(
                            enabled = !isStarting && privacyScope != LiveLocationScope.NOBODY && !groupAtCapacity,
                            onClick = {
                                runWithLocationPermission {
                                    tryStartWithPrivacyRules()
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .heightIn(min = 48.dp)
                                .testTag("live_location_start_button")
                        ) {
                            if (isStarting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Compartir en vivo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            runWithLocationPermission {
                                onSendStaticLocation()
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, vybColors.hairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("live_location_send_point_button")
                    ) {
                        Text("Punto actual", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        ) {
            if (hasValidMapsKey) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    contentPadding = PaddingValues(
                        top = 92.dp,
                        bottom = innerPadding.calculateBottomPadding() + 12.dp
                    ),
                    properties = MapProperties(
                        isMyLocationEnabled = hasLocationPermission,
                        mapStyleOptions = darkMapStyle
                    ),
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = true,
                        zoomGesturesEnabled = true,
                        scrollGesturesEnabled = true,
                        scrollGesturesEnabledDuringRotateOrZoom = true,
                        rotationGesturesEnabled = true,
                        tiltGesturesEnabled = true,
                        myLocationButtonEnabled = hasLocationPermission,
                        compassEnabled = true
                    ),
                    onMapLoaded = { isMapLoaded = true }
                ) {
                    clusters.forEach { cluster ->
                        val pos = LatLng(cluster.latitude, cluster.longitude)
                        val renderedIcon = markerIcons[cluster.id]
                        if (cluster.isCluster) {
                            val clusterMarkerState = remember(cluster.id) { MarkerState(position = pos) }
                            LaunchedEffect(pos) { clusterMarkerState.position = pos }
                            if (renderedIcon != null) {
                                Marker(
                                    state = clusterMarkerState,
                                    icon = renderedIcon,
                                    anchor = Offset(0.5f, 0.5f),
                                    title = "${cluster.members.size} personas cercanas",
                                    onClick = {
                                        val nextZoom = (cameraPositionState.position.zoom + 2.2f).coerceAtMost(19f)
                                        scope.launch {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(pos, nextZoom)
                                                )
                                            }
                                        }
                                        true
                                    }
                                )
                            } else {
                                MarkerComposable(
                                    keys = arrayOf<Any>(cluster.id, cluster.members.size, cluster.latitude, cluster.longitude),
                                    state = clusterMarkerState,
                                    onClick = {
                                        val nextZoom = (cameraPositionState.position.zoom + 2.2f).coerceAtMost(19f)
                                        scope.launch {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(pos, nextZoom)
                                                )
                                            }
                                        }
                                        true
                                    }
                                ) {
                                    ClusterAvatarMarkerBadge(cluster = cluster)
                                }
                            }
                        } else {
                            val member = cluster.primaryMember
                            val memberMarkerState = remember(member.userId) { MarkerState(position = pos) }
                            LaunchedEffect(pos) { memberMarkerState.position = pos }
                            if (renderedIcon != null) {
                                Marker(
                                    state = memberMarkerState,
                                    icon = renderedIcon,
                                    anchor = Offset(0.5f, 0.72f),
                                    title = if (member.userId == currentUid) "Tú" else member.displayName,
                                    snippet = "Ubicación en tiempo real",
                                    onClick = {
                                        focusedShareUid = member.userId
                                        scope.launch {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(pos, 16f)
                                                )
                                            }
                                        }
                                        true
                                    }
                                )
                            } else {
                                MarkerComposable(
                                    keys = arrayOf<Any>(member.userId, member.latitude, member.longitude, member.avatarUrl ?: ""),
                                    state = memberMarkerState,
                                    onClick = {
                                        focusedShareUid = member.userId
                                        scope.launch {
                                            runCatching {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(pos, 16f)
                                                )
                                            }
                                        }
                                        true
                                    }
                                ) {
                                    UserAvatarMapMarker(
                                        share = member,
                                        isSelf = member.userId == currentUid
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Graceful interactive fallback when MAPS_API_KEY is not configured yet
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 92.dp,
                            bottom = innerPadding.calculateBottomPadding() + 16.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Configura MAPS_API_KEY en el panel Secrets (y en GitHub Secrets si compilas el APK vía CI) para renderizar el mapa interactivo de Google Maps.",
                                style = MaterialTheme.typography.bodySmall,
                                color = vybColors.secondaryText
                            )
                        }
                    }
                    if (clusters.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Agrupación y proximidad en tiempo real (${clusters.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            clusters.forEach { cluster ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (cluster.isCluster) {
                                            ClusterAvatarMarkerBadge(cluster = cluster)
                                        } else {
                                            UserAvatarMapMarker(
                                                share = cluster.primaryMember,
                                                isSelf = cluster.primaryMember.userId == currentUid
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (cluster.isCluster) {
                                                    "${cluster.members.size} usuarios cercanos: ${cluster.members.joinToString { it.displayName.substringBefore(' ') }}"
                                                } else {
                                                    cluster.primaryMember.displayName
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "%.4f, %.4f",
                                                    cluster.latitude,
                                                    cluster.longitude
                                                ),
                                                style = MaterialTheme.typography.labelSmall.merge(VybMonoTabularStyle),
                                                color = vybColors.secondaryText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating M3 Top Bar & Recenter Pill (never blocks gestures outside their own compact bounds)
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                    border = BorderStroke(0.75.dp, vybColors.hairlineBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(vybColors.accentBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ubicación en tiempo real",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (chat.chatType == "group") {
                                    "$chatTitle · ${activeShares.size}/${VybConstants.MAX_GROUP_LIVE_LOCATION_SHARERS} activos"
                                } else {
                                    "$chatTitle · ${privacyScope.shortBadge}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("live_location_close_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Cerrar mapa")
                        }
                    }
                }

                if (hasValidMapsKey) {
                    Surface(
                        onClick = {
                            focusedShareUid = null
                            if (activeShares.isEmpty() && !hasLocationPermission) {
                                runWithLocationPermission {
                                    scope.launch {
                                        val info = runCatching { LocationHelper(context).fetchPrivateLocation().getOrNull() }.getOrNull()
                                        if (info != null) {
                                            localUserLatLng = LatLng(info.latitude, info.longitude)
                                            centerCameraOnActiveTarget()
                                        }
                                    }
                                }
                            } else {
                                scope.launch { centerCameraOnActiveTarget() }
                            }
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, vybColors.hairlineBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("live_location_recenter_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GpsFixed,
                                contentDescription = "Centrar mapa",
                                tint = vybColors.sageGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (activeShares.isNotEmpty()) "Centrar en vivo" else "Mi ubicación",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyConfirmDialog) {
        VybGlassAlertDialog(
            onDismissRequest = { showPrivacyConfirmDialog = false },
            title = { Text("Confirmar ubicación en vivo") },
            text = {
                Text(
                    if (privacyScope == LiveLocationScope.CONTACTS_ONLY && !isContactsOnlyAllowed) {
                        "Tu privacidad está configurada para 'Solo contactos guardados' y hay personas en este chat que aún no están en tu agenda. ¿Deseas compartir tu ubicación en tiempo real durante $selectedDurationMin min?"
                    } else {
                        "¿Deseas compartir tu ubicación GPS en tiempo real en \"$chatTitle\" durante $selectedDurationMin min?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPrivacyConfirmDialog = false
                        onStartSharing(selectedDurationMin)
                    }
                ) {
                    Text("Sí, compartir")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPrivacyConfirmDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
    if (showLocationDenialSheet) {
        PermissionDenialBottomSheet(
            feature = PermissionFeature.LOCATION,
            onDismiss = { showLocationDenialSheet = false },
            onOpenSettings = {
                showLocationDenialSheet = false
                PermissionHelper.openAppSettings(context)
            }
        )
    }
}

@Composable
private fun UserAvatarMapMarker(
    share: LiveLocationShare,
    isSelf: Boolean
) {
    val vybColors = LocalVybColors.current
    val ringColor = if (isSelf) vybColors.sageGreen else MaterialTheme.colorScheme.primary
    val avatarBitmap = remember(share.avatarUrl) {
        LiveLocationClusterer.decodeOptimizedMarkerAvatar(share.avatarUrl, targetSizePx = 88)
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .border(3.dp, ringColor, CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = share.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(vybColors.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = share.displayName.take(1).uppercase(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            border = BorderStroke(0.75.dp, ringColor)
        ) {
            Text(
                text = if (isSelf) "Tú" else share.displayName.substringBefore(" ").take(12),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun ClusterAvatarMarkerBadge(
    cluster: LiveLocationCluster
) {
    val primary = cluster.primaryMember
    val avatarBitmap = remember(primary.avatarUrl) {
        LiveLocationClusterer.decodeOptimizedMarkerAvatar(primary.avatarUrl, targetSizePx = 76)
    }
    Box(
        contentAlignment = Alignment.TopEnd,
        modifier = Modifier.size(52.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap,
                    contentDescription = "${cluster.members.size} usuarios cercanos",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            } else {
                Text(
                    text = "${cluster.members.size}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface)
        ) {
            Text(
                text = "+${cluster.members.size}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
    }
}
