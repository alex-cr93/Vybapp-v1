package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.core.BitmapMemoryCache
import com.example.core.MediaUtils
import com.example.data.model.PrivacyVisibility
import com.example.data.model.PublicUser
import com.example.data.model.ThemeMode
import com.example.data.repository.UserRepository
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.MatteAmber
import com.example.ui.theme.MatteSageGreen
import com.example.ui.theme.MatteSteelBlue
import com.example.ui.theme.VybDeepViolet
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybGradientBrush
import com.example.ui.theme.VybMonoTabularStyle
import com.google.firebase.Timestamp
import java.io.File
import java.text.NumberFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val COSTA_RICA_TIME_ZONE: TimeZone = TimeZone.getTimeZone("America/Costa_Rica")

fun formatCrPhoneMask(digits: String): String {
    val clean = digits.filter { it.isDigit() }.take(8)
    return if (clean.length <= 4) clean else "${clean.substring(0, 4)}-${clean.substring(4)}"
}

class CostaRicaPhoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text.filter { it.isDigit() }.take(8)
        val formatted = formatCrPhoneMask(raw)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, raw.length)
                return if (clamped <= 4) clamped else clamped + 1
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                return if (clamped <= 4) clamped else (clamped - 1).coerceIn(0, raw.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

const val CLEARED_QUICK_STATUS_SENTINEL = " "
const val MAX_QUICK_STATUS_LENGTH = 40

/**
 * Normalizes a free-text status before saving to Firestore so it always satisfies
 * the 1..40 char rule while representing a cleared/empty state cleanly as a single space.
 */
fun normalizeQuickStatusForStorage(raw: String): String {
    val cleaned = raw
        .replace(Regex("[\\r\\n]+"), " ")
        .trim()
        .take(MAX_QUICK_STATUS_LENGTH)
    return if (cleaned.isBlank()) CLEARED_QUICK_STATUS_SENTINEL else cleaned
}

/**
 * Extracts user-visible free-text status from stored value; blank/sentinel values become empty.
 */
fun extractDisplayQuickStatus(raw: String?): String = raw?.trim().orEmpty()

/**
 * Resolves the visible status text for a user:
 * - Cleared/blank status returns null so no badge or stale default is displayed.
 * - Custom free-text statuses are returned as written.
 * - Legacy "Disponible" is only shown when the user is actively online and visibility permits it.
 */
fun resolveVisibleUserStatus(
    user: PublicUser?,
    isSavedContact: Boolean = true,
    isSelf: Boolean = false
): String? {
    if (user == null) return null
    val raw = extractDisplayQuickStatus(user.quickStatus)
    if (raw.isBlank()) return null
    if (!raw.equals("disponible", ignoreCase = true)) {
        return raw
    }
    if (user.isOnline != true || user.presenceVisible == false) return null
    val visibility = user.onlineStatusVisibility
        ?.let { PrivacyVisibility.fromKey(it) }
        ?: PrivacyVisibility.EVERYONE
    val canShowOnline = when (visibility) {
        PrivacyVisibility.EVERYONE -> true
        PrivacyVisibility.CONTACTS -> isSavedContact || isSelf
        PrivacyVisibility.NOBODY -> false
    }
    return if (canShowOnline) "Disponible" else null
}

// Immutable semantic status colors — never overridden by global theme or gradient palettes
fun statusRingColorFor(status: String?): Color? {
    val clean = status?.trim()?.lowercase() ?: return null
    if (clean.isBlank()) return null
    return when (clean) {
        "disponible" -> Color(0xFF22C55E)   // Emerald Green
        "en foco" -> VybElectricBlue        // Focus Electric Blue (#2563EB)
        "en camino" -> Color(0xFFF59E0B)    // Transit Amber
        "en casa" -> Color(0xFF0EA5E9)      // Home Sky Cyan
        "en clase" -> VybDeepViolet         // Study Deep Violet (#6D28D9)
        "libre hoy" -> Color(0xFF14B8A6)    // Free Mint Teal
        else -> null
    }
}

fun statusTextColorFor(status: String?, isDark: Boolean): Color {
    val clean = status?.trim()?.lowercase().orEmpty()
    return if (isDark) {
        when (clean) {
            "disponible" -> Color(0xFF4ADE80)
            "en foco" -> Color(0xFF60A5FA)
            "en camino" -> Color(0xFFFBBF24)
            "en casa" -> Color(0xFF38BDF8)
            "en clase" -> Color(0xFFA78BFA)
            "libre hoy" -> Color(0xFF2DD4BF)
            else -> Color(0xFF93C5FD)
        }
    } else {
        when (clean) {
            "disponible" -> Color(0xFF15803D)
            "en foco" -> Color(0xFF1D4ED8)
            "en camino" -> Color(0xFFB45309)
            "en casa" -> Color(0xFF0369A1)
            "en clase" -> Color(0xFF6D28D9)
            "libre hoy" -> Color(0xFF0F766E)
            else -> Color(0xFF1D4ED8)
        }
    }
}

@Composable
fun rememberTactilePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f
): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "vyb_tactile_scale"
    )
    return scale
}

@Composable
fun UserStatusBadge(
    status: String,
    modifier: Modifier = Modifier
) {
    val clean = status.trim()
    if (clean.isBlank()) return
    val vybColors = LocalVybColors.current
    val accent = statusRingColorFor(clean) ?: Color(0xFF3B82F6)
    val textInk = statusTextColorFor(clean, vybColors.isDark)
    val capsuleBg = if (vybColors.isDark) Color(0xFF0B1020) else Color(0xFFFFFFFF)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = capsuleBg,
        shadowElevation = if (vybColors.isDark) 2.dp else 1.dp,
        border = BorderStroke(1.25.dp, accent.copy(alpha = if (vybColors.isDark) 0.90f else 0.78f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = clean,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = textInk,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VybAvatar(
    avatarUrl: String?,
    displayName: String,
    size: Dp = 44.dp,
    showGradientRing: Boolean = false,
    showStoryRing: Boolean = false,
    isVerified: Boolean = false,
    statusText: String? = null,
    showStatusDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val dynamicRingColor = remember(statusText) { statusRingColorFor(statusText) }
    val cachedBitmap = remember(avatarUrl) {
        BitmapMemoryCache.getCached(avatarUrl, maxDim = 256)
    }
    val decodedBitmap by produceState(initialValue = cachedBitmap, key1 = avatarUrl) {
        value = cachedBitmap
        value = if (avatarUrl != null && avatarUrl.startsWith("data:image")) {
            BitmapMemoryCache.decodeDataUriCached(avatarUrl, maxDim = 256)
        } else {
            null
        }
    }

    Box(modifier = modifier.size(size)) {
        val outerMod = when {
            showStoryRing -> Modifier
                .fillMaxSize()
                .border(2.25.dp, vybColors.horizontalAccentBrush, CircleShape)
                .padding(3.dp)
            dynamicRingColor != null -> Modifier
                .fillMaxSize()
                .border(2.dp, dynamicRingColor, CircleShape)
                .padding(3.dp)
            showGradientRing -> Modifier
                .fillMaxSize()
                .border(2.dp, vybColors.accentBrush, CircleShape)
                .padding(3.dp)
            else -> Modifier
                .fillMaxSize()
                .border(0.75.dp, vybColors.hairlineBorder.copy(alpha = 0.7f), CircleShape)
        }

        val currentDecodedBitmap = if (avatarUrl != null && avatarUrl.startsWith("data:image")) {
            decodedBitmap ?: cachedBitmap
        } else {
            null
        }
        val isNetworkOrUri = !avatarUrl.isNullOrBlank() &&
            (avatarUrl.startsWith("http") || avatarUrl.startsWith("content://") || avatarUrl.startsWith("file://"))

        Box(
            modifier = outerMod
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (currentDecodedBitmap != null) {
                Image(
                    bitmap = currentDecodedBitmap,
                    contentDescription = "Avatar de $displayName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val initials = displayName.trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { "V" }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(vybColors.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isNetworkOrUri) {
                    val request = remember(avatarUrl, context) {
                        coil.request.ImageRequest.Builder(context)
                            .data(avatarUrl)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = "Avatar de $displayName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        if (showStatusDot && dynamicRingColor != null) {
            val dotSize = (size * 0.28f).coerceIn(10.dp, 14.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(dynamicRingColor)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    .semantics {
                        contentDescription = statusText?.takeIf { it.isNotBlank() }?.let { "Estado: $it" }
                            ?: "Indicador de estado"
                    }
                    .testTag("avatar_status_dot")
            )
        }
    }
}

/**
 * Rounded-square avatar matching VYB's squircle logo silhouette, wrapped in a subtle
 * dynamic status ring that reflects the user's live status or exact logo electric-blue to
 * deep-violet gradient.
 */
@Composable
fun VybRoundedSquareAvatar(
    avatarUrl: String?,
    displayName: String,
    size: Dp = 96.dp,
    cornerRadius: Dp = 24.dp,
    showGradientRing: Boolean = true,
    showBorder: Boolean = true,
    isVerified: Boolean = false,
    statusText: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vybColors = LocalVybColors.current
    val targetStatusColor = remember(statusText) { statusRingColorFor(statusText) }
    val animatedStatusColor by animateColorAsState(
        targetValue = targetStatusColor ?: vybColors.electricBlue,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "vyb_rounded_avatar_ring_color"
    )
    val animationsActive = LocalVybAnimationsActive.current
    var isVisibleOnScreen by remember { mutableStateOf(true) }
    val shouldPulseRing = targetStatusColor != null && animationsActive && isVisibleOnScreen
    val ringAlphaState: State<Float> = if (shouldPulseRing) {
        val pulseTransition = rememberInfiniteTransition(label = "vyb_status_ring_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.78f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "vyb_status_ring_alpha"
        )
    } else {
        remember { mutableStateOf(0.92f) }
    }

    val outerShape = RoundedCornerShape(cornerRadius)
    val innerShape = RoundedCornerShape((cornerRadius - 4.dp).coerceAtLeast(10.dp))

    val cachedBitmap = remember(avatarUrl) {
        BitmapMemoryCache.getCached(avatarUrl, maxDim = 320)
    }
    val decodedBitmap by produceState(initialValue = cachedBitmap, key1 = avatarUrl) {
        value = cachedBitmap
        value = if (avatarUrl != null && avatarUrl.startsWith("data:image")) {
            BitmapMemoryCache.decodeDataUriCached(avatarUrl, maxDim = 320)
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (targetStatusColor != null) {
                    Modifier.trackViewportVisibility { isVisibleOnScreen = it }
                } else {
                    Modifier
                }
            )
    ) {
        val accentBrush = vybColors.accentBrush
        val hasRingOrBorder = targetStatusColor != null || showGradientRing || showBorder
        val ringBrush = remember(targetStatusColor, animatedStatusColor, showGradientRing, accentBrush, vybColors.hairlineBorder) {
            when {
                targetStatusColor != null -> Brush.linearGradient(
                    colors = listOf(
                        animatedStatusColor,
                        animatedStatusColor.copy(alpha = 0.74f),
                        animatedStatusColor.copy(alpha = 0.58f)
                    )
                )
                showGradientRing -> accentBrush
                else -> Brush.linearGradient(listOf(vybColors.hairlineBorder, vybColors.hairlineBorder))
            }
        }

        val currentDecodedBitmap = if (avatarUrl != null && avatarUrl.startsWith("data:image")) {
            decodedBitmap ?: cachedBitmap
        } else {
            null
        }
        val isNetworkOrUri = !avatarUrl.isNullOrBlank() &&
            (avatarUrl.startsWith("http") || avatarUrl.startsWith("content://") || avatarUrl.startsWith("file://"))

        if (hasRingOrBorder) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = if (targetStatusColor != null) ringAlphaState.value else 1f
                    }
                    .border(
                        width = if (targetStatusColor != null || showGradientRing) 2.5.dp else 1.dp,
                        brush = ringBrush,
                        shape = outerShape
                    )
            )
        }

        val avatarContainerModifier = if (hasRingOrBorder) {
            Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(innerShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        } else {
            Modifier
                .fillMaxSize()
                .clip(outerShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
        }

        Box(
            modifier = avatarContainerModifier,
            contentAlignment = Alignment.Center
        ) {
            if (currentDecodedBitmap != null) {
                Image(
                    bitmap = currentDecodedBitmap,
                    contentDescription = "Avatar de $displayName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val initials = displayName.trim()
                    .split(" ")
                    .filter { it.isNotBlank() }
                    .take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }
                    .ifBlank { "V" }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(vybColors.accentBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isNetworkOrUri) {
                    val request = remember(avatarUrl, context) {
                        coil.request.ImageRequest.Builder(context)
                            .data(avatarUrl)
                            .crossfade(true)
                            .build()
                    }
                    AsyncImage(
                        model = request,
                        contentDescription = "Avatar de $displayName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun VybPrimaryGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTag: String? = null
) {
    val vybColors = LocalVybColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberTactilePressScale(interactionSource, pressedScale = 0.96f)
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier
    val isButtonEnabled = enabled && !isLoading
    val disabledBgColor = if (vybColors.isDark) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        Color(0xFFE2E7F2)
    }
    val disabledTextColor = if (vybColors.isDark) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        Color(0xFF334155)
    }
    val disabledBorderColor = if (vybColors.isDark) {
        Color.White.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.68f)
    }
    val enabledLightBrush = if (vybColors.isDark) {
        vybColors.accentBrush
    } else {
        Brush.linearGradient(
            vybColors.accentColors.map { stop ->
                androidx.compose.ui.graphics.lerp(stop, Color(0xFF0F172A), 0.14f)
            }
        )
    }
    Button(
        onClick = onClick,
        enabled = isButtonEnabled,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = disabledTextColor
        ),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(16.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = if (isButtonEnabled && !vybColors.isDark) 2.dp else 0.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        modifier = baseMod
            .height(50.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = if (enabled) enabledLightBrush
                    else androidx.compose.ui.graphics.SolidColor(disabledBgColor),
                    shape = RoundedCornerShape(16.dp)
                )
                .then(
                    if (!enabled) {
                        Modifier.border(
                            width = 1.dp,
                            color = disabledBorderColor,
                            shape = RoundedCornerShape(16.dp)
                        )
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = Color.White,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) Color.White else disabledTextColor
                )
            }
        }
    }
}

@Composable
fun VybGoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerRadius = size.minDimension * 0.45f
        val strokeWidth = size.minDimension * 0.19f
        val midRadius = outerRadius - strokeWidth / 2f
        val arcTopLeft = Offset(cx - midRadius, cy - midRadius)
        val arcSize = Size(midRadius * 2f, midRadius * 2f)
        val ringStroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        val outerCirclePath = Path().apply {
            addOval(
                Rect(
                    offset = Offset(cx - outerRadius, cy - outerRadius),
                    size = Size(outerRadius * 2f, outerRadius * 2f)
                )
            )
        }

        clipPath(outerCirclePath) {
            // Top segment (Red)
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = -148f,
                sweepAngle = 108f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = ringStroke
            )
            // Left segment (Yellow)
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 146f,
                sweepAngle = 68f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = ringStroke
            )
            // Bottom segment (Green)
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 40f,
                sweepAngle = 108f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = ringStroke
            )
            // Lower-right arc (Blue)
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -2f,
                sweepAngle = 44f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = ringStroke
            )
            // Crossbar (Blue)
            drawRect(
                color = Color(0xFF4285F4),
                topLeft = Offset(cx - strokeWidth * 0.04f, cy - strokeWidth / 2f),
                size = Size(outerRadius + strokeWidth * 0.04f, strokeWidth)
            )
        }
    }
}

@Composable
fun VybGoogleButton(
    text: String = "Continuar con Google",
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val vybColors = LocalVybColors.current
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier
    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(16.dp),
        color = if (vybColors.isDark) Color(0xFFF8FAFC) else Color.White,
        contentColor = Color(0xFF0F172A),
        shadowElevation = if (vybColors.isDark) 4.dp else 2.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (vybColors.isDark) Color.White.copy(alpha = 0.28f) else vybColors.hairlineBorder
        ),
        modifier = baseMod
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics {
                this.contentDescription = text
                this.role = Role.Button
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MatteSteelBlue,
                    strokeWidth = 2.2.dp
                )
            } else {
                VybGoogleGLogo(modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )
        }
    }
}

@Composable
fun VybGoogleCircleButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    contentDescription: String = "Continuar con Google",
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val vybColors = LocalVybColors.current
    val baseMod = if (testTag != null) modifier.testTag(testTag) else modifier
    Surface(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = CircleShape,
        color = Color.White,
        shadowElevation = if (vybColors.isDark) 4.dp else 3.dp,
        border = BorderStroke(
            width = 1.dp,
            color = if (vybColors.isDark) Color.White.copy(alpha = 0.24f) else vybColors.hairlineBorder
        ),
        modifier = baseMod
            .minimumInteractiveComponentSize()
            .size(54.dp)
            .semantics {
                this.contentDescription = contentDescription
                this.role = Role.Button
            }
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = MatteSteelBlue,
                    strokeWidth = 2.2.dp
                )
            } else {
                VybGoogleGLogo(modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
fun OfflineIndicator(isOnline: Boolean) {
    AnimatedVisibility(visible = !isOnline) {
        Surface(
            color = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WifiOff,
                    contentDescription = "Sin conexión",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Sin conexión a internet — los cambios se sincronizarán al reconectar",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    actionTestTag: String? = null,
    illustration: EmptyIllustrationKind = EmptyIllustrationKind.DEFAULT,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = vybColors.glassCardSurface,
            border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
            shadowElevation = if (vybColors.isDark) 0.dp else 4.dp,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                VybEmptyStateIllustration(kind = illustration, size = 92.dp)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = vybColors.secondaryText,
                    textAlign = TextAlign.Center
                )
                if (actionLabel != null && onAction != null) {
                    Spacer(Modifier.height(20.dp))
                    VybPrimaryGradientButton(
                        text = actionLabel,
                        onClick = onAction,
                        testTag = actionTestTag,
                        modifier = Modifier.width(220.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ThemeSelectorRow(
    currentMode: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ThemeMode.entries.forEach { mode ->
            val selected = mode == currentMode
            val icon = when (mode) {
                ThemeMode.SYSTEM -> Icons.Filled.SettingsBrightness
                ThemeMode.LIGHT -> Icons.Filled.LightMode
                ThemeMode.AMOLED -> Icons.Filled.DarkMode
            }
            val shape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(shape)
                    .then(
                        if (selected) {
                            Modifier
                                .background(vybColors.horizontalAccentBrush)
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.28f),
                                    shape = shape
                                )
                        } else {
                            Modifier
                                .background(vybColors.glassPillSurface)
                                .border(
                                    width = 0.85.dp,
                                    brush = vybColors.glassBorderBrush,
                                    shape = shape
                                )
                        }
                    )
                    .clickable { onSelect(mode) }
                    .testTag("theme_option_${mode.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = mode.label,
                        modifier = Modifier.size(16.dp),
                        tint = if (selected) Color.White else vybColors.secondaryText
                    )
                    Spacer(Modifier.width(5.dp))
                    if (mode == ThemeMode.AMOLED && selected) {
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                color = Color.White
                            )
                            Text(
                                text = "Oscuro",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.sp,
                                    lineHeight = 10.sp
                                ),
                                maxLines = 1,
                                softWrap = false,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                    } else {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun rememberVybShimmerBrush(): Brush {
    val vybColors = LocalVybColors.current
    val animationsActive = LocalVybAnimationsActive.current
    val base = if (vybColors.isDark) Color(0xFF181A1F) else Color(0xFFE5E9F0)
    val highlight = if (vybColors.isDark) Color(0xFF262930) else Color(0xFFF3F6FB)
    if (!animationsActive) {
        return remember(base, highlight) {
            Brush.linearGradient(
                colors = listOf(base, highlight, base),
                start = Offset(0f, 0f),
                end = Offset(320f, 180f)
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "vyb_shimmer_transition")
    val translate by transition.animateFloat(
        initialValue = -320f,
        targetValue = 960f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vyb_shimmer_offset"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate, 0f),
        end = Offset(translate + 280f, 180f)
    )
}

@Composable
fun ChatListShimmerSkeleton(
    itemCount: Int = 6,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val brush = rememberVybShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("chat_list_shimmer"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(itemCount) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = vybColors.glassCardSurface,
                border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.52f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.78f)
                                .height(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CallHistoryShimmerSkeleton(
    itemCount: Int = 6,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val brush = rememberVybShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("calls_history_shimmer"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(itemCount) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = vybColors.glassCardSurface,
                border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(brush)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.48f)
                                .height(14.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(11.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StoriesWallShimmerSkeleton(
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val brush = rememberVybShimmerBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("stories_wall_shimmer"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(2) { rowIdx ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val leftHeight = if (rowIdx % 2 == 0) 220.dp else 185.dp
                val rightHeight = if (rowIdx % 2 == 0) 185.dp else 220.dp
                listOf(leftHeight, rightHeight).forEach { cardHeight ->
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = vybColors.glassCardSurface,
                        border = BorderStroke(0.85.dp, vybColors.glassBorderBrush),
                        modifier = Modifier
                            .weight(1f)
                            .height(cardHeight)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(brush)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConfettiOverlay(triggerCount: Int) {
    if (triggerCount <= 0) return
    var show by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    val particles = remember(triggerCount) {
        List(36) {
            val angle = Random.nextDouble(0.0, Math.PI * 2)
            val speed = Random.nextFloat() * 0.45f + 0.2f
            Triple(
                angle,
                speed,
                listOf(MatteSteelBlue, MatteSageGreen, MatteAmber, Color(0xFFD1D5DB)).random()
            )
        }
    }

    LaunchedEffect(triggerCount) {
        show = true
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1400, easing = LinearEasing))
        show = false
    }

    if (show) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            val origin = Offset(size.width / 2f, size.height * 0.45f)
            particles.forEach { (angle, speed, color) ->
                val dist = p * size.minDimension * speed
                val x = origin.x + (cos(angle) * dist).toFloat()
                val y = origin.y + (sin(angle) * dist).toFloat() + (p * p * 260f)
                drawCircle(
                    color = color.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                    radius = 8f * (1f - p * 0.4f),
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun ZoomableMediaLightbox(
    mediaType: String,
    previewDataUri: String?,
    mediaId: String?,
    loadFullMediaFile: suspend (String) -> File?,
    bombRemainingSec: Long? = null,
    onBombExpired: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var loadedFile by remember(mediaId) { mutableStateOf<File?>(null) }
    var isLoading by remember(mediaId) { mutableStateOf(false) }
    var loadFailed by remember(mediaId) { mutableStateOf(false) }

    val isBombExpired = bombRemainingSec != null && bombRemainingSec <= 0L

    LaunchedEffect(isBombExpired) {
        if (isBombExpired) {
            BitmapMemoryCache.evictAllForMedia(previewDataUri, mediaId, context.cacheDir)
            onBombExpired?.invoke()
            onDismiss()
        }
    }

    LaunchedEffect(mediaId, isBombExpired) {
        if (isBombExpired) return@LaunchedEffect
        if (!mediaId.isNullOrBlank()) {
            isLoading = true
            loadFailed = false
            val file = loadFullMediaFile(mediaId)
            loadedFile = file
            loadFailed = file == null && (mediaType == "video" || previewDataUri.isNullOrBlank())
            isLoading = false
        }
    }

    if (isBombExpired) return

    Dialog(
        onDismissRequest = onDismiss,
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

        val openProgress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f * openProgress.value))
                .statusBarsPadding()
                .navigationBarsPadding()
                .graphicsLayer(
                    scaleX = 0.92f + 0.08f * openProgress.value,
                    scaleY = 0.92f + 0.08f * openProgress.value,
                    alpha = openProgress.value
                ),
            contentAlignment = Alignment.Center
        ) {
            if (mediaType == "video") {
                val file = loadedFile
                var playbackFailed by remember(file) { mutableStateOf(false) }
                if (file != null && !playbackFailed) {
                    val exoPlayer = remember(file) {
                        ExoPlayer.Builder(context).build().apply {
                            setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
                            prepare()
                            playWhenReady = true
                        }
                    }
                    DisposableEffect(exoPlayer) {
                        val listener = object : Player.Listener {
                            override fun onPlayerError(error: PlaybackException) {
                                playbackFailed = true
                            }
                        }
                        exoPlayer.addListener(listener)
                        onDispose {
                            exoPlayer.removeListener(listener)
                            runCatching {
                                exoPlayer.stop()
                                exoPlayer.clearVideoSurface()
                                exoPlayer.release()
                            }
                        }
                    }
                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(
                                R.layout.vyb_texture_player_fit_view,
                                null,
                                false
                            ) as PlayerView).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                                useController = true
                            }
                        },
                        update = { pv ->
                            if (pv.player !== exoPlayer) {
                                pv.player = exoPlayer
                            }
                        },
                        onRelease = { pv -> pv.player = null },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (loadFailed || playbackFailed) {
                    Text(
                        text = "No se pudo reproducir el video.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                } else {
                    CircularProgressIndicator(color = Color.White)
                }
            } else {
                var scale by remember { mutableFloatStateOf(1f) }
                var offset by remember { mutableStateOf(Offset.Zero) }

                val cachedPreview = remember(previewDataUri) {
                    BitmapMemoryCache.getCached(previewDataUri, maxDim = 1080, highQuality = true)
                }
                val previewBmp by produceState(initialValue = cachedPreview, key1 = previewDataUri) {
                    value = cachedPreview ?: BitmapMemoryCache.decodeDataUriCached(
                        previewDataUri,
                        maxDim = 1080,
                        highQuality = true
                    )
                }
                val cachedFull = remember(loadedFile) {
                    BitmapMemoryCache.getCachedFile(loadedFile, maxDim = 1920, highQuality = true)
                }
                val fullBmp by produceState(initialValue = cachedFull, key1 = loadedFile) {
                    value = cachedFull ?: BitmapMemoryCache.decodeFileCached(
                        loadedFile,
                        maxDim = 1920,
                        highQuality = true
                    )
                }

                val bmp = fullBmp ?: cachedFull ?: previewBmp ?: cachedPreview
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Vista ampliada",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    scale = newScale
                                    offset = if (newScale > 1f) offset + pan else Offset.Zero
                                }
                            }
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                } else if (isLoading || (!previewDataUri.isNullOrBlank() && previewBmp == null)) {
                    CircularProgressIndicator(color = Color.White)
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrokenImage,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Imagen no disponible",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.84f)
                        )
                    }
                }
            }

            if (bombRemainingSec != null) {
                val isUrgent = bombRemainingSec <= 5L
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isUrgent) Color(0xFFEF4444).copy(alpha = 0.92f) else Color(0xFFEA580C).copy(alpha = 0.90f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .testTag("lightbox_bomb_countdown")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Se elimina en ${bombRemainingSec}s",
                            style = MaterialTheme.typography.labelLarge.merge(VybMonoTabularStyle),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Cerrar visor",
                    tint = Color.White
                )
            }
        }
    }
}

fun formatCostaRicaPhone(raw: String?): String? = UserRepository.formatCrPhone(raw)

private val CR_LOCALE: Locale = Locale.Builder().setLanguage("es").setRegion("CR").build()

fun formatColones(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(CR_LOCALE)
    return "₡${nf.format(amount)}"
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Ahora"
    val diffSec = ((System.currentTimeMillis() - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Ahora"
        diffSec < 3600 -> "Hace ${diffSec / 60} min"
        diffSec < 86400 -> "Hace ${diffSec / 3600} h"
        else -> "Hace ${diffSec / 86400} d"
    }
}

fun formatMessageTime(
    timestamp: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val date = timestamp?.toDate() ?: Date(nowMillis)
    val cal = Calendar.getInstance(COSTA_RICA_TIME_ZONE).apply { time = date }
    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val hour12 = when (val h = hour24 % 12) {
        0 -> 12
        else -> h
    }
    val minute = cal.get(Calendar.MINUTE)
    val amPm = if (hour24 < 12) "a. m." else "p. m."
    return String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm)
}

fun chatMessageDayKey(
    timestamp: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val date = timestamp?.toDate() ?: Date(nowMillis)
    val cal = Calendar.getInstance(COSTA_RICA_TIME_ZONE).apply { time = date }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
}

private val SPANISH_MONTH_NAMES = listOf(
    "enero", "febrero", "marzo", "abril", "mayo", "junio",
    "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre"
)

fun formatChatDateDivider(
    timestamp: Timestamp?,
    nowMillis: Long = System.currentTimeMillis()
): String {
    val targetDate = timestamp?.toDate() ?: Date(nowMillis)
    val msgCal = Calendar.getInstance(COSTA_RICA_TIME_ZONE).apply { time = targetDate }
    val todayCal = Calendar.getInstance(COSTA_RICA_TIME_ZONE).apply { timeInMillis = nowMillis }
    val yesterdayCal = Calendar.getInstance(COSTA_RICA_TIME_ZONE).apply {
        timeInMillis = nowMillis
        add(Calendar.DAY_OF_YEAR, -1)
    }

    val msgYear = msgCal.get(Calendar.YEAR)
    val msgDayOfYear = msgCal.get(Calendar.DAY_OF_YEAR)

    return when {
        msgYear == todayCal.get(Calendar.YEAR) && msgDayOfYear == todayCal.get(Calendar.DAY_OF_YEAR) -> "Hoy"
        msgYear == yesterdayCal.get(Calendar.YEAR) && msgDayOfYear == yesterdayCal.get(Calendar.DAY_OF_YEAR) -> "Ayer"
        msgYear == todayCal.get(Calendar.YEAR) -> {
            val day = msgCal.get(Calendar.DAY_OF_MONTH)
            val month = SPANISH_MONTH_NAMES[msgCal.get(Calendar.MONTH).coerceIn(0, 11)]
            "$day de $month"
        }
        else -> {
            val day = msgCal.get(Calendar.DAY_OF_MONTH)
            val month = SPANISH_MONTH_NAMES[msgCal.get(Calendar.MONTH).coerceIn(0, 11)]
            "$day de $month de $msgYear"
        }
    }
}
