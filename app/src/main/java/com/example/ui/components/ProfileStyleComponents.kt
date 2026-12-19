package com.example.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.core.MediaUtils
import com.example.data.model.PublicUser
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.VybDeepViolet
import com.example.ui.theme.VybElectricBlue
import com.example.ui.theme.VybVibeCoral
import com.example.ui.theme.VybVibeMagenta
import com.example.ui.theme.VybVibeViolet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

enum class ProfileBackgroundPreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val darkColors: List<Color>,
    val lightColors: List<Color>,
    val accentDotDark: Color,
    val accentDotLight: Color
) {
    DEFAULT(
        key = "default",
        label = "Clásico VYB",
        subtitle = "Lienzo limpio del tema",
        darkColors = listOf(Color(0xFF000000), Color(0xFF070A14)),
        lightColors = listOf(Color(0xFFF5F7FC), Color(0xFFEDF2FA)),
        accentDotDark = Color(0xFF2563EB),
        accentDotLight = Color(0xFF2563EB)
    ),
    SOLAR_AMBER(
        key = "solar_amber",
        label = "Amarillo Solar",
        subtitle = "Ámbar cálido y brillo dorado",
        darkColors = listOf(Color(0xFF191204), Color(0xFF2B1E06), Color(0xFF140F05)),
        lightColors = listOf(Color(0xFFFEF7DC), Color(0xFFFDF0C2), Color(0xFFFEF6D8)),
        accentDotDark = Color(0xFFFBBF24),
        accentDotLight = Color(0xFFD97706)
    ),
    EMERALD_GLOW(
        key = "emerald_glow",
        label = "Verde Esmeralda",
        subtitle = "Esmeralda vivo y frescura",
        darkColors = listOf(Color(0xFF041A12), Color(0xFF0B2E21), Color(0xFF061614)),
        lightColors = listOf(Color(0xFFE0F7EE), Color(0xFFD7F2E6), Color(0xFFE7F9F1)),
        accentDotDark = Color(0xFF34D399),
        accentDotLight = Color(0xFF059669)
    ),
    CRIMSON_VELVET(
        key = "crimson_velvet",
        label = "Rojo Carmesí",
        subtitle = "Rubí intenso y terciopelo",
        darkColors = listOf(Color(0xFF1E060C), Color(0xFF340C16), Color(0xFF16070D)),
        lightColors = listOf(Color(0xFFFEE7EA), Color(0xFFFBDCE2), Color(0xFFFCECF0)),
        accentDotDark = Color(0xFFF87171),
        accentDotLight = Color(0xFFDC2626)
    ),
    AURORA_MIST(
        key = "aurora_mist",
        label = "Bruma Aurora",
        subtitle = "Índigo y azul profundo",
        darkColors = listOf(Color(0xFF0A122C), Color(0xFF1A1642), Color(0xFF0B1528)),
        lightColors = listOf(Color(0xFFE3ECFF), Color(0xFFEDE7FE), Color(0xFFE6F0FA)),
        accentDotDark = Color(0xFF3B82F6),
        accentDotLight = Color(0xFF4F46E5)
    ),
    PACIFIC_DUSK(
        key = "pacific_dusk",
        label = "Atardecer",
        subtitle = "Cálido terracota y ciruela",
        darkColors = listOf(Color(0xFF231326), Color(0xFF351B28), Color(0xFF141122)),
        lightColors = listOf(Color(0xFFFCE8E4), Color(0xFFF7E4F0), Color(0xFFEEE8F8)),
        accentDotDark = Color(0xFFD9776C),
        accentDotLight = Color(0xFFC9605B)
    ),
    VELVET_FOREST(
        key = "velvet_forest",
        label = "Bosque Salvia",
        subtitle = "Esmeralda y brisa natural",
        darkColors = listOf(Color(0xFF0A1D1B), Color(0xFF132C28), Color(0xFF0B141F)),
        lightColors = listOf(Color(0xFFE1F3EC), Color(0xFFE8F4F1), Color(0xFFECF3FA)),
        accentDotDark = Color(0xFF5FA687),
        accentDotLight = Color(0xFF2F7D66)
    ),
    OBSIDIAN_GRAIN(
        key = "obsidian_grain",
        label = "Obsidiana",
        subtitle = "Grafito editorial con brillo",
        darkColors = listOf(Color(0xFF0D111C), Color(0xFF191F33), Color(0xFF0A0D14)),
        lightColors = listOf(Color(0xFFE6EBF5), Color(0xFFF1F4FA), Color(0xFFE1E8F4)),
        accentDotDark = Color(0xFF60A5FA),
        accentDotLight = Color(0xFF3B82F6)
    ),
    LAVENDER_CLOUD(
        key = "lavender_cloud",
        label = "Nube Lavanda",
        subtitle = "Violeta sereno y niebla",
        darkColors = listOf(Color(0xFF1A1230), Color(0xFF291B47), Color(0xFF101326)),
        lightColors = listOf(Color(0xFFF1EAFF), Color(0xFFF7ECFA), Color(0xFFEAF0FF)),
        accentDotDark = Color(0xFF8B5CF6),
        accentDotLight = Color(0xFF6D28D9)
    ),
    MARINE_PRISM(
        key = "marine_prism",
        label = "Prisma Marino",
        subtitle = "Océano y cobalto mineral",
        darkColors = listOf(Color(0xFF081B2B), Color(0xFF112A42), Color(0xFF0B1324)),
        lightColors = listOf(Color(0xFFDFEFFA), Color(0xFFE5EEFC), Color(0xFFECF4FB)),
        accentDotDark = Color(0xFF38BDF8),
        accentDotLight = Color(0xFF0284C7)
    ),
    CUSTOM(
        key = "custom",
        label = "Tu foto",
        subtitle = "Imagen de tu galería",
        darkColors = listOf(Color(0xFF121829), Color(0xFF1E2640)),
        lightColors = listOf(Color(0xFFE6ECF8), Color(0xFFF3F6FC)),
        accentDotDark = Color(0xFF60A5FA),
        accentDotLight = Color(0xFF2563EB)
    );

    companion object {
        val selectablePresets: List<ProfileBackgroundPreset>
            get() = entries.filter { it != CUSTOM }

        fun fromKey(key: String?): ProfileBackgroundPreset =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: DEFAULT
    }
}

enum class ProfileGradientPreset(
    val key: String,
    val label: String,
    val darkCardColors: List<Color>,
    val lightCardColors: List<Color>,
    val swatchColors: List<Color>
) {
    DEFAULT(
        key = "default",
        label = "VYB Vibe",
        darkCardColors = listOf(Color(0xFF14141C), Color(0xFF1A1A24)),
        lightCardColors = listOf(Color(0xFFFFFFFF), Color(0xFFF6F7FB)),
        swatchColors = listOf(VybVibeCoral, VybVibeMagenta, VybVibeViolet)
    ),
    NEON_INDIGO(
        key = "neon_indigo",
        label = "Neón Índigo",
        darkCardColors = listOf(Color(0xFF1E3299), Color(0xFF3F2B96), Color(0xFF5B21B6)),
        lightCardColors = listOf(VybElectricBlue, Color(0xFF5642F5), VybDeepViolet),
        swatchColors = listOf(VybElectricBlue, Color(0xFF5642F5), VybDeepViolet)
    ),
    SUNSET_CORAL(
        key = "sunset_coral",
        label = "Atardecer",
        darkCardColors = listOf(Color(0xFF8F3448), Color(0xFFAD4A44), Color(0xFF7D2E5E)),
        lightCardColors = listOf(Color(0xFFD14F5F), Color(0xFFDC6E56), Color(0xFFB54379)),
        swatchColors = listOf(Color(0xFFD14F5F), Color(0xFFDC6E56), Color(0xFFB54379))
    ),
    BERRY_VIOLET(
        key = "berry_violet",
        label = "Mora Violeta",
        darkCardColors = listOf(Color(0xFF4C1D95), Color(0xFF6D28D9), Color(0xFF3730A3)),
        lightCardColors = listOf(Color(0xFF6D28D9), Color(0xFF8B35C9), Color(0xFF4F46E5)),
        swatchColors = listOf(Color(0xFF6D28D9), Color(0xFF8B35C9), Color(0xFF4F46E5))
    ),
    TROPICAL_AQUA(
        key = "tropical_aqua",
        label = "Brisa Marina",
        darkCardColors = listOf(Color(0xFF0F545C), Color(0xFF0D628B), Color(0xFF1E3A8A)),
        lightCardColors = listOf(Color(0xFF0E747A), Color(0xFF0284C7), Color(0xFF2563EB)),
        swatchColors = listOf(Color(0xFF0E747A), Color(0xFF0284C7), Color(0xFF2563EB))
    ),
    GOLDEN_HOUR(
        key = "golden_hour",
        label = "Hora Dorada",
        darkCardColors = listOf(Color(0xFF8C4516), Color(0xFFA64A32), Color(0xFF8B2E4E)),
        lightCardColors = listOf(Color(0xFFC2641E), Color(0xFFD1623D), Color(0xFFB33E5D)),
        swatchColors = listOf(Color(0xFFC2641E), Color(0xFFD1623D), Color(0xFFB33E5D))
    ),
    AURORA_INDIGO(
        key = "aurora_indigo",
        label = "Aurora Azul",
        darkCardColors = listOf(Color(0xFF1E3A8A), Color(0xFF3730A3), Color(0xFF5B21B6)),
        lightCardColors = listOf(Color(0xFF2563EB), Color(0xFF4338CA), Color(0xFF6D28D9)),
        swatchColors = listOf(Color(0xFF2563EB), Color(0xFF4338CA), Color(0xFF6D28D9))
    ),
    ROSE_VELVET(
        key = "rose_velvet",
        label = "Terciopelo",
        darkCardColors = listOf(Color(0xFF7A1D45), Color(0xFF962559), Color(0xFF5B2182)),
        lightCardColors = listOf(Color(0xFFAD265B), Color(0xFFC2366F), Color(0xFF7E2FA8)),
        swatchColors = listOf(Color(0xFFAD265B), Color(0xFFC2366F), Color(0xFF7E2FA8))
    ),
    CLASSIC(
        key = "classic_vyb",
        label = "Clásico",
        darkCardColors = listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF334155)),
        lightCardColors = listOf(Color(0xFF2563EB), Color(0xFF3B82F6), Color(0xFF475569)),
        swatchColors = listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6), Color(0xFF475569))
    ),
    YELLOW(
        key = "solar_yellow",
        label = "Amarillo",
        darkCardColors = listOf(Color(0xFFB45309), Color(0xFFCA8A04), Color(0xFFA16207)),
        lightCardColors = listOf(Color(0xFFD97706), Color(0xFFEAB308), Color(0xFFCA8A04)),
        swatchColors = listOf(Color(0xFFF59E0B), Color(0xFFEAB308), Color(0xFFD97706))
    ),
    GREEN(
        key = "emerald_green",
        label = "Verde",
        darkCardColors = listOf(Color(0xFF047857), Color(0xFF059669), Color(0xFF0F766E)),
        lightCardColors = listOf(Color(0xFF059669), Color(0xFF10B981), Color(0xFF0D9488)),
        swatchColors = listOf(Color(0xFF10B981), Color(0xFF059669), Color(0xFF0D9488))
    ),
    RED(
        key = "crimson_red",
        label = "Rojo",
        darkCardColors = listOf(Color(0xFFB91C1C), Color(0xFFDC2626), Color(0xFF9F1239)),
        lightCardColors = listOf(Color(0xFFDC2626), Color(0xFFEF4444), Color(0xFFBE123C)),
        swatchColors = listOf(Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFFBE123C))
    );

    val isGradientStyled: Boolean get() = this != DEFAULT

    fun cardBrush(isDark: Boolean): Brush = Brush.linearGradient(
        colors = if (isDark) darkCardColors else lightCardColors
    )

    fun swatchBrush(): Brush = Brush.linearGradient(colors = swatchColors)

    fun tabActiveBrush(isDark: Boolean): Brush = Brush.horizontalGradient(
        colors = if (isDark) darkCardColors else lightCardColors
    )

    fun subtleContainerColor(isDark: Boolean): Color {
        if (!isGradientStyled) {
            return if (isDark) Color(0xFF14141C) else Color(0xFFFFFFFF)
        }
        val anchor = (if (isDark) darkCardColors else lightCardColors).first()
        return anchor.copy(alpha = if (isDark) 0.28f else 0.14f)
    }

    fun borderColor(isDark: Boolean): Color {
        if (!isGradientStyled) {
            return if (isDark) Color(0xFF262634) else Color(0xFFE5E7EB)
        }
        return Color.White.copy(alpha = if (isDark) 0.22f else 0.30f)
    }

    companion object {
        fun fromKey(key: String?): ProfileGradientPreset {
            val clean = key?.trim()?.lowercase().orEmpty()
            if (clean == "vyb_vibe" || clean.isBlank()) return DEFAULT
            return entries.firstOrNull { it.key.equals(clean, ignoreCase = true) } ?: DEFAULT
        }
    }
}

@Composable
fun ProfileFullScreenBackground(
    backgroundPresetKey: String?,
    backgroundUrl: String?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val preset = remember(backgroundPresetKey, backgroundUrl) {
        val parsed = ProfileBackgroundPreset.fromKey(backgroundPresetKey)
        if (parsed == ProfileBackgroundPreset.CUSTOM && backgroundUrl.isNullOrBlank()) {
            ProfileBackgroundPreset.DEFAULT
        } else {
            parsed
        }
    }

    val cachedBg = remember(backgroundUrl) {
        if (!backgroundUrl.isNullOrBlank()) {
            BitmapMemoryCache.getCached(backgroundUrl, maxDim = 960, highQuality = false)
        } else null
    }
    val customBitmap by produceState<ImageBitmap?>(initialValue = cachedBg, key1 = backgroundUrl) {
        value = if (!backgroundUrl.isNullOrBlank()) {
            cachedBg ?: BitmapMemoryCache.decodeDataUriCached(backgroundUrl, maxDim = 960, highQuality = false)
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (preset == ProfileBackgroundPreset.CUSTOM && customBitmap != null) {
            Image(
                bitmap = customBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Calibrated readability veil over custom photos for crisp Light & AMOLED Dark text
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color(0xFF04060D).copy(alpha = 0.50f),
                                    Color(0xFF060912).copy(alpha = 0.62f),
                                    Color(0xFF000000).copy(alpha = 0.74f)
                                )
                            } else {
                                listOf(
                                    Color(0xFFF7F9FE).copy(alpha = 0.56f),
                                    Color(0xFFF4F7FD).copy(alpha = 0.66f),
                                    Color(0xFFF2F5FC).copy(alpha = 0.78f)
                                )
                            }
                        )
                    )
            )
        } else if (preset == ProfileBackgroundPreset.DEFAULT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
        } else {
            val colors = if (isDark) preset.darkColors else preset.lightColors
            val accent = if (isDark) preset.accentDotDark else preset.accentDotLight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(colors))
            )
            // Subtle modern editorial Hi5 texture: soft ambient orbs + fine diagonal sheen lines
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.22f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.88f, h * 0.12f),
                        radius = w * 0.72f
                    ),
                    center = Offset(w * 0.88f, h * 0.12f),
                    radius = w * 0.72f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.16f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.14f, h * 0.76f),
                        radius = w * 0.65f
                    ),
                    center = Offset(w * 0.14f, h * 0.76f),
                    radius = w * 0.65f
                )
                // Ultra-subtle diagonal texture ribs
                val lineColor = if (isDark) Color.White.copy(alpha = 0.032f) else Color(0xFF0B1120).copy(alpha = 0.028f)
                val step = 64.dp.toPx()
                var x = -h
                while (x < w + h) {
                    drawLine(
                        color = lineColor,
                        start = Offset(x, 0f),
                        end = Offset(x + h * 0.45f, h),
                        strokeWidth = 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    x += step
                }
            }
            // Soft readability scrim to harmonize card contrast
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.Black.copy(alpha = 0.12f),
                                    Color.Black.copy(alpha = 0.24f),
                                    Color.Black.copy(alpha = 0.42f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.White.copy(alpha = 0.22f),
                                    Color.White.copy(alpha = 0.34f)
                                )
                            }
                        )
                    )
            )
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun ProfileMediaCoverBanner(
    coverPhotoUrl: String?,
    coverVideoMediaId: String?,
    loadFullMediaFile: (suspend (String) -> File?)? = null,
    blendTargetColor: Color,
    isDark: Boolean,
    height: Dp = 168.dp,
    topCornerRadius: Dp = 24.dp,
    uploadProgress: Float? = null,
    editable: Boolean = false,
    onEditClick: () -> Unit = {},
    onSettingsClick: (() -> Unit)? = null,
    showSettingsUpdateBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cachedCover = remember(coverPhotoUrl) {
        if (!coverPhotoUrl.isNullOrBlank()) {
            BitmapMemoryCache.getCached(coverPhotoUrl, maxDim = 960, highQuality = false)
        } else null
    }
    val posterBitmap by produceState<ImageBitmap?>(initialValue = cachedCover, key1 = coverPhotoUrl) {
        value = if (!coverPhotoUrl.isNullOrBlank()) {
            cachedCover ?: BitmapMemoryCache.decodeDataUriCached(coverPhotoUrl, maxDim = 960, highQuality = false)
        } else {
            null
        }
    }

    val videoFile by produceState<File?>(initialValue = null, key1 = coverVideoMediaId) {
        value = if (!coverVideoMediaId.isNullOrBlank() && loadFullMediaFile != null) {
            runCatching { loadFullMediaFile(coverVideoMediaId) }.getOrNull()
        } else {
            null
        }
    }

    var isMuted by remember(coverVideoMediaId) { mutableStateOf(true) }
    var isPausedByUser by remember(coverVideoMediaId) { mutableStateOf(false) }

    val exoPlayer = remember(videoFile) {
        videoFile?.takeIf { it.exists() && it.length() > 0L }?.let { file ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(MediaItem.fromUri(file.toURI().toString()))
                repeatMode = Player.REPEAT_MODE_ALL
                volume = 0f
                playWhenReady = true
                prepare()
            }
        }
    }

    LaunchedEffect(exoPlayer, isMuted) {
        exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(exoPlayer, isPausedByUser) {
        exoPlayer?.playWhenReady = !isPausedByUser
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> exoPlayer?.playWhenReady = !isPausedByUser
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

    val bannerShape = RoundedCornerShape(topStart = topCornerRadius, topEnd = topCornerRadius)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(bannerShape)
            .then(
                if (editable) {
                    Modifier.clickable(onClick = onEditClick).testTag("profile_cover_edit_area")
                } else {
                    Modifier
                }
            )
    ) {
        // Layer 1: Instant poster photo or fallback VYB cover gradient (eliminates black flicker)
        if (posterBitmap != null) {
            Image(
                bitmap = posterBitmap!!,
                contentDescription = "Portada Live del perfil",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val activeAccents = LocalVybColors.current.accentColors
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = if (isDark) {
                                activeAccents.map { it.copy(alpha = 0.42f) }
                            } else {
                                activeAccents.map { it.copy(alpha = 0.84f) }
                            }
                        )
                    )
            )
        }

        // Layer 2: Auto-looping muted cover video via TextureView-backed ExoPlayer (blends cleanly under Compose overlays)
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
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                onRelease = { view -> view.player = null },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Layer 3: Subtle top vignette for readability of top action pills
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent)
                    )
                )
        )

        // Layer 4: Soft atmospheric blur ribbon along the lower cover transition
        if (posterBitmap != null && exoPlayer == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * 0.48f)
                    .align(Alignment.BottomCenter)
                    .alpha(0.68f)
                    .then(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Modifier.blur(20.dp)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Image(
                    bitmap = posterBitmap!!,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Layer 5: Balanced multi-stop dissolve keeping upper cover video prominent while blending smoothly below
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height * 0.62f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.25f to blendTargetColor.copy(alpha = 0.08f),
                            0.52f to blendTargetColor.copy(alpha = 0.34f),
                            0.76f to blendTargetColor.copy(alpha = 0.72f),
                            0.92f to blendTargetColor.copy(alpha = 0.94f),
                            1.00f to blendTargetColor
                        )
                    )
                )
        )

        // Discreet Portada Live video controls: Play/Pause + Mute (top-start, 48dp touch targets)
        if (!coverVideoMediaId.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("profile_cover_play_pause_toggle")
                        .clickable(enabled = exoPlayer != null) { isPausedByUser = !isPausedByUser },
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.50f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier.size(34.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (exoPlayer == null) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = if (isPausedByUser) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (isPausedByUser) "Reanudar Portada Live" else "Pausar Portada Live",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (exoPlayer != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("profile_cover_mute_toggle")
                            .clickable { isMuted = !isMuted },
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.44f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Box(
                                modifier = Modifier.size(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "Activar sonido de Portada Live" else "Silenciar Portada Live",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top-end cover controls: optional edit Portada Live pill + optional Settings gear
        if (editable || onSettingsClick != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (editable) {
                    Surface(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.48f),
                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier.testTag("profile_edit_cover_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (!coverVideoMediaId.isNullOrBlank()) Icons.Filled.Videocam else Icons.Filled.CameraAlt,
                                contentDescription = "Cambiar Portada Live",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Portada Live",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (onSettingsClick != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .vybCoachmarkTarget("profile_settings_button")
                            .testTag("profile_settings_menu_button")
                            .clickable(onClick = onSettingsClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.52f),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.25f))
                        ) {
                            Box(
                                modifier = Modifier.size(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = if (showSettingsUpdateBadge) {
                                        "Configuración — nueva actualización disponible"
                                    } else {
                                        "Configuración"
                                    },
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                if (showSettingsUpdateBadge) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 5.dp, end = 5.dp)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .border(1.5.dp, Color.Black.copy(alpha = 0.72f), CircleShape)
                                            .testTag("profile_settings_update_badge")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smooth cover upload progress bar when processing video/photo
        if (uploadProgress != null) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Black.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Optimizando Portada Live… ${(uploadProgress * 100).toInt().coerceIn(1, 100)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                    LinearProgressIndicator(
                        progress = { uploadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .width(160.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.24f)
                    )
                }
            }
        }
    }
}

private fun formatTrimClock(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
    val mins = totalSec / 60
    val secs = totalSec % 60
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
fun LocalCoverMediaPreviewCard(
    pendingUri: Uri,
    avatarUrl: String?,
    displayName: String,
    blendTargetColor: Color,
    isDark: Boolean,
    isSaving: Boolean,
    uploadProgress: Float?,
    onConfirmSave: (startPositionMs: Long) -> Unit,
    onChooseAnother: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val vybColors = LocalVybColors.current

    val isVideo by produceState(initialValue = false, key1 = pendingUri) {
        value = withContext(Dispatchers.IO) {
            val mime = runCatching { context.contentResolver.getType(pendingUri) }.getOrNull().orEmpty()
            mime.startsWith("video/", ignoreCase = true) ||
                pendingUri.toString().lowercase().contains("video")
        }
    }

    val videoDurationMs by produceState(initialValue = 0L, key1 = pendingUri, key2 = isVideo) {
        value = if (isVideo) {
            withContext(Dispatchers.IO) { MediaUtils.readVideoDurationMs(context, pendingUri) }
        } else {
            0L
        }
    }

    val maxClipWindowMs = MediaUtils.MAX_COVER_VIDEO_DURATION_MS
    val maxStartMs = remember(videoDurationMs) {
        (videoDurationMs - maxClipWindowMs).coerceAtLeast(0L)
    }
    var trimStartMs by remember(pendingUri) { mutableLongStateOf(0L) }
    val (resolvedStartMs, resolvedEndMs) = remember(videoDurationMs, trimStartMs) {
        MediaUtils.computeCoverVideoClipWindow(
            totalDurationMs = videoDurationMs,
            requestedStartMs = trimStartMs,
            maxWindowMs = maxClipWindowMs
        )
    }

    LaunchedEffect(maxStartMs) {
        if (trimStartMs > maxStartMs) {
            trimStartMs = maxStartMs
        }
    }

    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = pendingUri, key2 = isVideo) {
        value = if (!isVideo) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(pendingUri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    var sampleSize = 1
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxDim / sampleSize > 960) {
                        sampleSize *= 2
                    }
                    val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                    context.contentResolver.openInputStream(pendingUri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)?.asImageBitmap()
                    }
                }.getOrNull()
            }
        } else {
            null
        }
    }

    var isMuted by remember(pendingUri) { mutableStateOf(true) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = blendTargetColor,
        border = BorderStroke(1.25.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("cover_local_preview_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                if (isVideo) {
                    val exoPlayer = remember(pendingUri) {
                        ExoPlayer.Builder(context).build().apply {
                            repeatMode = Player.REPEAT_MODE_ONE
                            volume = 0f
                            playWhenReady = true
                            setMediaItem(MediaItem.fromUri(pendingUri))
                            prepare()
                        }
                    }

                    LaunchedEffect(exoPlayer, isMuted) {
                        exoPlayer.volume = if (isMuted) 0f else 0.8f
                    }

                    // Smoothly seek and loop strictly within the user's chosen 10-second window
                    LaunchedEffect(exoPlayer, resolvedStartMs, resolvedEndMs) {
                        runCatching { exoPlayer.seekTo(resolvedStartMs) }
                        while (isActive) {
                            val pos = runCatching { exoPlayer.currentPosition }.getOrDefault(resolvedStartMs)
                            if (pos < resolvedStartMs - 150L || pos >= resolvedEndMs) {
                                runCatching { exoPlayer.seekTo(resolvedStartMs) }
                            }
                            delay(120L)
                        }
                    }

                    DisposableEffect(lifecycleOwner, exoPlayer) {
                        val observer = LifecycleEventObserver { _, event ->
                            when (event) {
                                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                            runCatching {
                                exoPlayer.stop()
                                exoPlayer.clearVideoSurface()
                                exoPlayer.release()
                            }
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            (LayoutInflater.from(ctx).inflate(R.layout.vyb_texture_player_view, null, false) as PlayerView).apply {
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                player = exoPlayer
                            }
                        },
                        update = { pv -> if (pv.player !== exoPlayer) pv.player = exoPlayer },
                        onRelease = { pv -> pv.player = null },
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap!!,
                        contentDescription = "Vista previa de portada",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(vybColors.accentBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Continuous organic dissolve matching the live profile cover
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                0.00f to Color.Transparent,
                                0.28f to blendTargetColor.copy(alpha = 0.16f),
                                0.58f to blendTargetColor.copy(alpha = 0.56f),
                                0.86f to blendTargetColor.copy(alpha = 0.92f),
                                1.00f to blendTargetColor
                            )
                        )
                )

                // Top preview badge + optional mute toggle
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.62f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Outlined.Image,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (isVideo) {
                                    "Video · ${formatTrimClock(resolvedStartMs)} – ${formatTrimClock(resolvedEndMs)}"
                                } else {
                                    "Vista previa · Foto"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isVideo) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            IconButton(
                                onClick = { isMuted = !isMuted },
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = if (isMuted) "Activar audio" else "Silenciar",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.56f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        IconButton(
                            onClick = onCancel,
                            enabled = !isSaving,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("cover_preview_cancel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Descartar vista previa",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Mini avatar preview showing overlap integration
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = blendTargetColor,
                        modifier = Modifier.padding(1.dp)
                    ) {
                        VybRoundedSquareAvatar(
                            avatarUrl = avatarUrl,
                            displayName = displayName,
                            size = 46.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier.padding(2.dp)
                        )
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Interactive 10-second start-second timeline selector when video > 10s
                if (isVideo && maxStartMs > 0L) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = vybColors.nestedSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cover_video_trimmer_panel")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Fragmento en bucle (10 s)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${formatTrimClock(resolvedStartMs)} – ${formatTrimClock(resolvedEndMs)} / ${formatTrimClock(videoDurationMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = "Desliza para elegir el segundo exacto donde comienza tu Portada Live.",
                                style = MaterialTheme.typography.labelSmall,
                                color = vybColors.secondaryText
                            )
                            // Visual 10-second selected segment indicator bar
                            val startFraction = if (videoDurationMs > 0L) {
                                (resolvedStartMs.toFloat() / videoDurationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            val windowFraction = if (videoDurationMs > 0L) {
                                ((resolvedEndMs - resolvedStartMs).toFloat() / videoDurationMs.toFloat()).coerceIn(0.06f, 1f)
                            } else 1f
                            val activeBarColors = vybColors.accentColors
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(vybColors.hairlineBorder.copy(alpha = 0.65f))
                            ) {
                                val segStart = size.width * startFraction
                                val segWidth = (size.width * windowFraction).coerceAtMost(size.width - segStart)
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(activeBarColors),
                                    topLeft = Offset(segStart, 0f),
                                    size = androidx.compose.ui.geometry.Size(segWidth, size.height),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
                                )
                            }
                            Slider(
                                value = trimStartMs.toFloat().coerceIn(0f, maxStartMs.toFloat()),
                                onValueChange = { raw ->
                                    // Snap cleanly to 0.5-second increments for precise selection
                                    val snapped = ((raw / 500f).toLong() * 500L).coerceIn(0L, maxStartMs)
                                    trimStartMs = snapped
                                },
                                valueRange = 0f..maxStartMs.toFloat(),
                                enabled = !isSaving,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = vybColors.hairlineBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("cover_video_trim_slider")
                            )
                        }
                    }
                }

                if (uploadProgress != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Optimizando y guardando Portada Live… ${(uploadProgress * 100).toInt().coerceIn(1, 100)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        LinearProgressIndicator(
                            progress = { uploadProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onChooseAnother,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("cover_preview_change_button")
                    ) {
                        Text("Elegir otra", maxLines = 1, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onConfirmSave(resolvedStartMs) },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(46.dp)
                            .testTag("cover_preview_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Guardar Portada Live", maxLines = 1, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun VisualPersonalizationPanel(
    publicUser: PublicUser,
    chatWallpaperPreset: String?,
    chatWallpaperUrl: String?,
    isSaving: Boolean,
    coverUploadProgress: Float?,
    pendingCoverUri: Uri?,
    onSelectBackgroundPreset: (String) -> Unit,
    onPickCustomBackgroundImage: () -> Unit,
    onPickCoverMedia: () -> Unit,
    onConfirmPendingCover: (Uri, Long) -> Unit,
    onClearPendingCover: () -> Unit,
    onSelectGradientPreset: (String) -> Unit,
    onSelectChatWallpaperPreset: (String) -> Unit,
    onPickCustomChatWallpaper: () -> Unit,
    onResetDefault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isDark = vybColors.isDark

    var activeSection by remember { mutableIntStateOf(0) } // 0 = Fondo, 1 = Portada, 2 = Degradados, 3 = Chats

    // Auto-switch to Portada tab when user picks a cover media for preview
    LaunchedEffect(pendingCoverUri) {
        if (pendingCoverUri != null) {
            activeSection = 1
        }
    }

    val activeBgPreset = remember(publicUser.profileBackgroundPreset, publicUser.profileBackgroundUrl) {
        val parsed = ProfileBackgroundPreset.fromKey(publicUser.profileBackgroundPreset)
        if (parsed == ProfileBackgroundPreset.CUSTOM && publicUser.profileBackgroundUrl.isNullOrBlank()) {
            ProfileBackgroundPreset.DEFAULT
        } else {
            parsed
        }
    }
    val activeGradientPreset = remember(publicUser.profileGradientPreset) {
        ProfileGradientPreset.fromKey(publicUser.profileGradientPreset)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("visual_personalization_panel"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live mini preview card
        Surface(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, vybColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ProfileFullScreenBackground(
                    backgroundPresetKey = publicUser.profileBackgroundPreset,
                    backgroundUrl = publicUser.profileBackgroundUrl,
                    isDark = isDark
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VybRoundedSquareAvatar(
                            displayName = publicUser.displayName,
                            avatarUrl = publicUser.avatarUrl,
                            size = 38.dp,
                            cornerRadius = 12.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = publicUser.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${publicUser.username} · ${activeBgPreset.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!publicUser.coverVideoMediaId.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Black.copy(alpha = 0.56f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Portada Live",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (activeGradientPreset.isGradientStyled) {
                                    Modifier.background(activeGradientPreset.cardBrush(isDark))
                                } else {
                                    Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                                }
                            )
                            .border(
                                1.dp,
                                activeGradientPreset.borderColor(isDark),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        val previewInk = if (activeGradientPreset.isGradientStyled) {
                            Color.White
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        val previewSubInk = if (activeGradientPreset.isGradientStyled) {
                            Color.White.copy(alpha = 0.84f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tema global · ${activeGradientPreset.label}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = previewInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "En toda la app",
                                style = MaterialTheme.typography.labelSmall,
                                color = previewSubInk,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // 4 Section selector tabs: Fondo | Portada Live | Tema | Chats
        val tabs = listOf(
            Triple(0, "Fondo", Icons.Outlined.Wallpaper),
            Triple(1, "Portada Live", Icons.Outlined.Image),
            Triple(2, "Tema", Icons.Outlined.Palette),
            Triple(3, "Chats", Icons.Outlined.ChatBubbleOutline)
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = vybColors.nestedSurface,
            border = BorderStroke(1.dp, vybColors.hairlineBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tabs.forEach { (index, label, icon) ->
                    val selected = activeSection == index
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "visual_pers_tab_fg_$index"
                    )
                    val tabShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(tabShape)
                            .then(
                                if (selected) {
                                    Modifier.background(vybColors.horizontalAccentBrush)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { activeSection = index }
                            .testTag("customize_tab_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (activeSection) {
            0 -> {
                // Profile Background Picker (non-nested 2-column grid safe inside LazyColumn)
                FilledTonalButton(
                    onClick = onPickCustomBackgroundImage,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("customize_pick_bg_gallery_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (activeBgPreset == ProfileBackgroundPreset.CUSTOM) {
                            "Cambiar imagen de fondo (Galería)"
                        } else {
                            "Elegir fondo desde tu galería"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val bgRows = ProfileBackgroundPreset.selectablePresets.chunked(2)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    bgRows.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val selected = activeBgPreset == preset
                                val colors = if (isDark) preset.darkColors else preset.lightColors
                                Surface(
                                    onClick = { if (!isSaving) onSelectBackgroundPreset(preset.key) },
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(78.dp)
                                        .testTag("bg_preset_${preset.key}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.linearGradient(colors))
                                            .padding(10.dp)
                                    ) {
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDark) Color.White else Color(0xFF0B1120),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = if (isDark) Color.White.copy(alpha = 0.72f) else Color(0xFF475569),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (selected) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(22.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = "Seleccionado",
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (rowPresets.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            1 -> {
                // Dynamic Cover Photo / Looping Video with Real-Time Preview Before Saving
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pendingCoverUri != null) {
                        LocalCoverMediaPreviewCard(
                            pendingUri = pendingCoverUri,
                            avatarUrl = publicUser.avatarUrl,
                            displayName = publicUser.displayName,
                            blendTargetColor = MaterialTheme.colorScheme.surface,
                            isDark = isDark,
                            isSaving = isSaving,
                            uploadProgress = coverUploadProgress,
                            onConfirmSave = { startMs -> onConfirmPendingCover(pendingCoverUri, startMs) },
                            onChooseAnother = onPickCoverMedia,
                            onCancel = onClearPendingCover
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = vybColors.nestedSurface,
                            border = BorderStroke(1.dp, vybColors.hairlineBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Videocam,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Portada Live con vista previa",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Elige una foto o un video corto en bucle (hasta 10 segundos). Podrás previsualizar cómo luce tu Portada Live con el difuminado y tu foto de perfil antes de guardarla.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (coverUploadProgress != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Optimizando y subiendo Portada Live… ${(coverUploadProgress * 100).toInt().coerceIn(1, 100)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                LinearProgressIndicator(
                                    progress = { coverUploadProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                            }
                        }

                        Button(
                            onClick = onPickCoverMedia,
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("customize_pick_cover_media_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Elegir Portada Live",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            2 -> {
                // Global Gradient Theme Palettes synced across Inicio, Chats, Llamadas & Perfil
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Sincroniza automáticamente los acentos, botones, burbujas y tarjetas clave en Inicio, Chats, Llamadas y tu Perfil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(ProfileGradientPreset.entries, key = { it.key }) { palette ->
                            val selected = activeGradientPreset == palette
                            val tileGradient = palette.swatchBrush()
                            Surface(
                                onClick = { if (!isSaving) onSelectGradientPreset(palette.key) },
                                shape = RoundedCornerShape(18.dp),
                                border = if (selected) {
                                    BorderStroke(2.5.dp, Color.White.copy(alpha = if (isDark) 0.94f else 0.98f))
                                } else {
                                    BorderStroke(
                                        1.dp,
                                        palette.swatchColors.first().copy(alpha = if (isDark) 0.45f else 0.35f)
                                    )
                                },
                                shadowElevation = if (selected) 4.dp else 1.dp,
                                modifier = Modifier
                                    .width(108.dp)
                                    .height(104.dp)
                                    .testTag("gradient_preset_${palette.key}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(tileGradient)
                                ) {
                                    // Subtle bottom contrast scrim so every theme label stays crisp and legible
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .align(Alignment.BottomCenter)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.44f)
                                                    )
                                                )
                                            )
                                    )

                                    // Live color-stop preview dots in top-start showing the real palette stops immediately
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(start = 10.dp, top = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        palette.swatchColors.take(3).forEach { stop ->
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(stop)
                                                    .border(0.75.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                                            )
                                        }
                                    }

                                    if (selected) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                                .size(22.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Paleta seleccionada",
                                                    tint = palette.swatchColors.first(),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(10.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.24f))
                                                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = palette.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // Global Chat Wallpaper Selector
                ChatWallpaperSelectorContent(
                    currentPresetKey = chatWallpaperPreset,
                    currentWallpaperUrl = chatWallpaperUrl,
                    isSaving = isSaving,
                    onSelectPreset = onSelectChatWallpaperPreset,
                    onPickCustomPhoto = onPickCustomChatWallpaper
                )
            }
        }

        // Reset to classic VYB style button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onResetDefault,
                enabled = !isSaving,
                modifier = Modifier.testTag("customize_reset_default_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Restaurar estilo clásico")
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileCustomizationSheet(
    publicUser: PublicUser,
    chatWallpaperPreset: String? = null,
    chatWallpaperUrl: String? = null,
    isSaving: Boolean,
    coverUploadProgress: Float?,
    pendingCoverUri: Uri? = null,
    onSelectBackgroundPreset: (String) -> Unit,
    onPickCustomBackgroundImage: () -> Unit,
    onPickCoverMedia: () -> Unit,
    onConfirmPendingCover: (Uri, Long) -> Unit = { _, _ -> },
    onClearPendingCover: () -> Unit = {},
    onSelectGradientPreset: (String) -> Unit,
    onSelectChatWallpaperPreset: (String) -> Unit = {},
    onPickCustomChatWallpaper: () -> Unit = {},
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(
                            modifier = Modifier.size(38.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Personalización visual",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Visible para todos en tu perfil y sincronizado en la app",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("customize_sheet_close_button")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar personalización")
                }
            }

            VisualPersonalizationPanel(
                publicUser = publicUser,
                chatWallpaperPreset = chatWallpaperPreset,
                chatWallpaperUrl = chatWallpaperUrl,
                isSaving = isSaving,
                coverUploadProgress = coverUploadProgress,
                pendingCoverUri = pendingCoverUri,
                onSelectBackgroundPreset = onSelectBackgroundPreset,
                onPickCustomBackgroundImage = onPickCustomBackgroundImage,
                onPickCoverMedia = onPickCoverMedia,
                onConfirmPendingCover = onConfirmPendingCover,
                onClearPendingCover = onClearPendingCover,
                onSelectGradientPreset = onSelectGradientPreset,
                onSelectChatWallpaperPreset = onSelectChatWallpaperPreset,
                onPickCustomChatWallpaper = onPickCustomChatWallpaper,
                onResetDefault = onResetDefault
            )
        }
    }
}
