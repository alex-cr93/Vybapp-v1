package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.BitmapMemoryCache
import com.example.ui.theme.LocalVybColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class ChatWallpaperPreset(
    val key: String,
    val label: String,
    val subtitle: String,
    val darkColors: List<Color>,
    val lightColors: List<Color>,
    val patternTintDark: Color,
    val patternTintLight: Color
) {
    VYB_SIGNATURE(
        key = "vyb_signature",
        label = "VYB Clásico",
        subtitle = "Tapiz en relieve VYB",
        darkColors = listOf(Color(0xFF060914), Color(0xFF0C1226), Color(0xFF0B0A1A)),
        lightColors = listOf(Color(0xFFECEFF8), Color(0xFFE6ECF7), Color(0xFFECE9F7)),
        patternTintDark = Color(0xFF8FB2FF),
        patternTintLight = Color(0xFF3F51B5)
    ),
    CLASSIC_SLATE(
        key = "classic_slate",
        label = "Clásico Azul",
        subtitle = "Relieve clásico azul pizarra",
        darkColors = listOf(Color(0xFF070D1B), Color(0xFF101C36), Color(0xFF0B1324)),
        lightColors = listOf(Color(0xFFE8EFFB), Color(0xFFDFE8F8), Color(0xFFEDF2FA)),
        patternTintDark = Color(0xFF60A5FA),
        patternTintLight = Color(0xFF1D4ED8)
    ),
    SOLAR_GOLD(
        key = "solar_gold",
        label = "Amarillo Solar",
        subtitle = "Relieve ámbar dorado",
        darkColors = listOf(Color(0xFF161004), Color(0xFF281D07), Color(0xFF140E04)),
        lightColors = listOf(Color(0xFFFEF8DF), Color(0xFFFDF0C5), Color(0xFFFEF6DA)),
        patternTintDark = Color(0xFFFBBF24),
        patternTintLight = Color(0xFFB45309)
    ),
    EMERALD_RELIEF(
        key = "emerald_relief",
        label = "Verde Esmeralda",
        subtitle = "Relieve botánico esmeralda",
        darkColors = listOf(Color(0xFF041710), Color(0xFF0A291D), Color(0xFF061511)),
        lightColors = listOf(Color(0xFFE2F7EE), Color(0xFFDAF2E7), Color(0xFFE8F8F1)),
        patternTintDark = Color(0xFF34D399),
        patternTintLight = Color(0xFF047857)
    ),
    CRIMSON_SILK(
        key = "crimson_silk",
        label = "Rojo Carmesí",
        subtitle = "Seda carmesí en relieve",
        darkColors = listOf(Color(0xFF1C060B), Color(0xFF2E0B14), Color(0xFF15060C)),
        lightColors = listOf(Color(0xFFFDE8EB), Color(0xFFFADCE1), Color(0xFFFCECF0)),
        patternTintDark = Color(0xFFF87171),
        patternTintLight = Color(0xFFB91C1C)
    ),
    HEX_RELIEF(
        key = "hex_relief",
        label = "Panal Relieve",
        subtitle = "Hexágonos 3D táctiles",
        darkColors = listOf(Color(0xFF080C16), Color(0xFF101829), Color(0xFF090D18)),
        lightColors = listOf(Color(0xFFEAEFF7), Color(0xFFE2E9F5), Color(0xFFECEFF8)),
        patternTintDark = Color(0xFFA5B4FC),
        patternTintLight = Color(0xFF475569)
    ),
    TOPO_CONTOUR(
        key = "topo_contour",
        label = "Topográfico",
        subtitle = "Curvas con volumen",
        darkColors = listOf(Color(0xFF07111A), Color(0xFF0D1E2E), Color(0xFF09131F)),
        lightColors = listOf(Color(0xFFE6F0F7), Color(0xFFEDF4FA), Color(0xFFE2EDF6)),
        patternTintDark = Color(0xFF67E8F9),
        patternTintLight = Color(0xFF0E7490)
    ),
    DIAMOND_QUILT(
        key = "diamond_quilt",
        label = "Rombo Relieve",
        subtitle = "Trama acolchada moderna",
        darkColors = listOf(Color(0xFF100A1B), Color(0xFF1B122C), Color(0xFF0D0A17)),
        lightColors = listOf(Color(0xFFF3ECF8), Color(0xFFECE5F6), Color(0xFFF5EEF9)),
        patternTintDark = Color(0xFFC4B5FD),
        patternTintLight = Color(0xFF6D28D9)
    ),
    COBALT_WAVES(
        key = "cobalt_waves",
        label = "Ondas Cobalto",
        subtitle = "Capas fluidas con profundidad",
        darkColors = listOf(Color(0xFF050E22), Color(0xFF0E2046), Color(0xFF071229)),
        lightColors = listOf(Color(0xFFE2ECFC), Color(0xFFD9E6FA), Color(0xFFE9F0FD)),
        patternTintDark = Color(0xFF60A5FA),
        patternTintLight = Color(0xFF2563EB)
    ),
    SAGE_BREEZE(
        key = "sage_breeze",
        label = "Brisa Salvia",
        subtitle = "Relieve botánico orgánico",
        darkColors = listOf(Color(0xFF061614), Color(0xFF0E2622), Color(0xFF08141A)),
        lightColors = listOf(Color(0xFFE2F2EC), Color(0xFFEAF5F1), Color(0xFFE5F0F6)),
        patternTintDark = Color(0xFF5EEAD4),
        patternTintLight = Color(0xFF0F766E)
    ),
    DUSK_VELVET(
        key = "dusk_velvet",
        label = "Atardecer Suave",
        subtitle = "Textura seda y brillo cálido",
        darkColors = listOf(Color(0xFF1A0D1F), Color(0xFF2B1528), Color(0xFF120D1F)),
        lightColors = listOf(Color(0xFFF9EAE6), Color(0xFFF4E4F0), Color(0xFFEDE8F8)),
        patternTintDark = Color(0xFFF48A99),
        patternTintLight = Color(0xFFB84A63)
    ),
    MIDNIGHT_GRID(
        key = "midnight_grid",
        label = "Trama Nocturna",
        subtitle = "Cubos isométricos 3D",
        darkColors = listOf(Color(0xFF080B14), Color(0xFF111829), Color(0xFF070A12)),
        lightColors = listOf(Color(0xFFE8EEF7), Color(0xFFF1F5FB), Color(0xFFE4EBF6)),
        patternTintDark = Color(0xFF94A3B8),
        patternTintLight = Color(0xFF475569)
    ),
    CLEAN_MINIMAL(
        key = "clean_minimal",
        label = "Seda Minimal",
        subtitle = "Trama fina de estudio",
        darkColors = listOf(Color(0xFF02040A), Color(0xFF0A0E1A), Color(0xFF03050C)),
        lightColors = listOf(Color(0xFFF3F6FC), Color(0xFFECEFF8), Color(0xFFF1F4FA)),
        patternTintDark = Color(0xFF64748B),
        patternTintLight = Color(0xFF64748B)
    ),
    CUSTOM(
        key = "custom",
        label = "Tu foto",
        subtitle = "Imagen de tu galería",
        darkColors = listOf(Color(0xFF0E1424), Color(0xFF182038)),
        lightColors = listOf(Color(0xFFE7EDF8), Color(0xFFF3F6FC)),
        patternTintDark = Color(0xFF60A5FA),
        patternTintLight = Color(0xFF2563EB)
    );

    companion object {
        val selectablePresets: List<ChatWallpaperPreset>
            get() = entries.filter { it != CUSTOM }

        fun fromKey(key: String?): ChatWallpaperPreset {
            val clean = key?.trim()?.lowercase()
            if (clean.isNullOrBlank()) return VYB_SIGNATURE
            return entries.firstOrNull { it.key == clean } ?: VYB_SIGNATURE
        }
    }
}

@Composable
fun ChatWallpaperBackground(
    presetKey: String?,
    wallpaperUrl: String?,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val preset = remember(presetKey, wallpaperUrl) {
        val resolved = ChatWallpaperPreset.fromKey(presetKey)
        if (resolved == ChatWallpaperPreset.CUSTOM && wallpaperUrl.isNullOrBlank()) {
            ChatWallpaperPreset.VYB_SIGNATURE
        } else {
            resolved
        }
    }

    val decodedBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = wallpaperUrl,
        key2 = preset
    ) {
        value = if (preset == ChatWallpaperPreset.CUSTOM && !wallpaperUrl.isNullOrBlank()) {
            BitmapMemoryCache.decodeDataUriCached(wallpaperUrl)
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (preset == ChatWallpaperPreset.CUSTOM && decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Calibrated scrim to guarantee chat bubble and timestamp legibility over any photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color(0xFF040711).copy(alpha = 0.56f),
                                    Color(0xFF040711).copy(alpha = 0.48f),
                                    Color(0xFF040711).copy(alpha = 0.62f)
                                )
                            } else {
                                listOf(
                                    Color(0xFFF4F7FD).copy(alpha = 0.54f),
                                    Color(0xFFF4F7FD).copy(alpha = 0.46f),
                                    Color(0xFFF4F7FD).copy(alpha = 0.58f)
                                )
                            }
                        )
                    )
            )
        } else {
            val gradientColors = if (isDark) preset.darkColors else preset.lightColors
            val patternTint = if (isDark) preset.patternTintDark else preset.patternTintLight
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors))
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (preset) {
                    ChatWallpaperPreset.VYB_SIGNATURE -> drawVybSignatureReliefTapestry(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.CLASSIC_SLATE -> drawHexagonReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.SOLAR_GOLD -> drawDiamondQuiltReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.EMERALD_RELIEF -> drawBotanicalReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.CRIMSON_SILK -> drawVelvetSilkPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.HEX_RELIEF -> drawHexagonReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.TOPO_CONTOUR -> drawTopographicContourPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.DIAMOND_QUILT -> drawDiamondQuiltReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.COBALT_WAVES -> drawLayeredDepthWavesPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.SAGE_BREEZE -> drawBotanicalReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.DUSK_VELVET -> drawVelvetSilkPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.MIDNIGHT_GRID -> drawIsometricCubeReliefPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.CLEAN_MINIMAL -> drawStudioSilkWeavePattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.CUSTOM -> Unit
                }
            }
        }
    }
}

private fun DrawScope.drawAmbientDepthLighting(
    primaryGlow: Color,
    secondaryGlow: Color,
    isDark: Boolean
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(primaryGlow.copy(alpha = if (isDark) 0.16f else 0.13f), Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.14f),
            radius = size.minDimension * 0.72f
        ),
        center = Offset(size.width * 0.88f, size.height * 0.14f),
        radius = size.minDimension * 0.72f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondaryGlow.copy(alpha = if (isDark) 0.13f else 0.09f), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.84f),
            radius = size.minDimension * 0.75f
        ),
        center = Offset(size.width * 0.12f, size.height * 0.84f),
        radius = size.minDimension * 0.75f
    )
}

/**
 * WhatsApp-inspired embossed VYB motif tapestry with dual-pass carved shadow/highlight relief
 * (VYB ribbons, speech bubbles, acoustic rings, lightning bips, musical notes, and micro-dots).
 */
private fun DrawScope.drawVybSignatureReliefTapestry(
    tint: Color,
    isDark: Boolean
) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFFF43F8E),
        isDark = isDark
    )

    val stepX = 56.dp.toPx()
    val stepY = 56.dp.toPx()
    val strokePx = 1.35.dp.toPx()
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val shadowOffset = Offset(1.1.dp.toPx(), 1.2.dp.toPx())
    val highlightColor = if (isDark) tint.copy(alpha = 0.115f) else Color.White.copy(alpha = 0.52f)
    val mainMotifColor = tint.copy(alpha = if (isDark) 0.105f else 0.115f)
    val carvedShadowColor = if (isDark) Color.Black.copy(alpha = 0.36f) else tint.copy(alpha = 0.09f)

    fun drawEmbossedPath(path: Path) {
        val shadowPath = Path().apply {
            addPath(path, shadowOffset)
        }
        drawPath(shadowPath, color = carvedShadowColor, style = stroke)
        drawPath(path, color = mainMotifColor, style = stroke)
    }

    var rowIndex = 0
    var y = stepY * 0.42f
    while (y < size.height + stepY) {
        val offsetX = if (rowIndex % 2 == 0) 0f else stepX * 0.5f
        var colIndex = 0
        var x = offsetX + stepX * 0.32f
        while (x < size.width + stepX) {
            when ((rowIndex * 5 + colIndex * 3) % 6) {
                0 -> {
                    // Sculpted VYB ribbon wave V
                    val r = 9.5.dp.toPx()
                    val vPath = Path().apply {
                        moveTo(x - r, y - r * 0.45f)
                        quadraticTo(x - r * 0.35f, y + r * 0.85f, x, y + r * 0.65f)
                        quadraticTo(x + r * 0.35f, y + r * 0.45f, x + r, y - r * 0.55f)
                    }
                    drawEmbossedPath(vPath)
                    drawCircle(color = highlightColor, radius = 1.6.dp.toPx(), center = Offset(x, y - r * 0.72f))
                }
                1 -> {
                    // Embossed chat capsule with reply tail
                    val w = 18.dp.toPx()
                    val h = 12.dp.toPx()
                    drawRoundRect(
                        color = carvedShadowColor,
                        topLeft = Offset(x - w / 2f + shadowOffset.x, y - h / 2f + shadowOffset.y),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx()),
                        style = stroke
                    )
                    drawRoundRect(
                        color = mainMotifColor,
                        topLeft = Offset(x - w / 2f, y - h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx()),
                        style = stroke
                    )
                    drawLine(
                        color = mainMotifColor,
                        start = Offset(x - w * 0.24f, y - 1.5.dp.toPx()),
                        end = Offset(x + w * 0.24f, y - 1.5.dp.toPx()),
                        strokeWidth = strokePx * 0.85f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = mainMotifColor,
                        start = Offset(x - w * 0.24f, y + 2.dp.toPx()),
                        end = Offset(x + w * 0.08f, y + 2.dp.toPx()),
                        strokeWidth = strokePx * 0.85f,
                        cap = StrokeCap.Round
                    )
                }
                2 -> {
                    // Acoustic concentric vibe rings with carved depth
                    drawCircle(color = carvedShadowColor, radius = 7.5.dp.toPx(), center = Offset(x, y) + shadowOffset, style = stroke)
                    drawCircle(color = mainMotifColor, radius = 7.5.dp.toPx(), center = Offset(x, y), style = stroke)
                    drawCircle(color = highlightColor, radius = 3.2.dp.toPx(), center = Offset(x, y), style = stroke)
                }
                3 -> {
                    // VYB Bip lightning bolt
                    val r = 7.5.dp.toPx()
                    val bolt = Path().apply {
                        moveTo(x + r * 0.15f, y - r)
                        lineTo(x - r * 0.55f, y + r * 0.08f)
                        lineTo(x + r * 0.05f, y + r * 0.08f)
                        lineTo(x - r * 0.15f, y + r)
                        lineTo(x + r * 0.55f, y - r * 0.08f)
                        lineTo(x - r * 0.05f, y - r * 0.08f)
                        close()
                    }
                    drawEmbossedPath(bolt)
                }
                4 -> {
                    // Minimal diamond facet with inner pinpoint
                    val r = 7.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(x, y - r)
                        lineTo(x + r * 0.85f, y)
                        lineTo(x, y + r)
                        lineTo(x - r * 0.85f, y)
                        close()
                    }
                    drawEmbossedPath(diamond)
                    drawCircle(color = highlightColor, radius = 1.5.dp.toPx(), center = Offset(x, y))
                }
                else -> {
                    // Waveform sound bars (voice notes / music vibe)
                    val heights = listOf(4.dp.toPx(), 9.dp.toPx(), 6.dp.toPx(), 10.dp.toPx(), 4.5.dp.toPx())
                    val gap = 3.8.dp.toPx()
                    val startX = x - gap * 2f
                    heights.forEachIndexed { idx, bh ->
                        val bx = startX + idx * gap
                        drawLine(
                            color = carvedShadowColor,
                            start = Offset(bx + shadowOffset.x, y - bh * 0.5f + shadowOffset.y),
                            end = Offset(bx + shadowOffset.x, y + bh * 0.5f + shadowOffset.y),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = mainMotifColor,
                            start = Offset(bx, y - bh * 0.5f),
                            end = Offset(bx, y + bh * 0.5f),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
            // Subtle tactile grain dot between motifs
            drawCircle(
                color = mainMotifColor.copy(alpha = mainMotifColor.alpha * 0.7f),
                radius = 1.1.dp.toPx(),
                center = Offset(x + stepX * 0.48f, y + stepY * 0.34f)
            )
            x += stepX
            colIndex++
        }
        y += stepY
        rowIndex++
    }
}

/**
 * Tactile 3D embossed hexagonal honeycomb relief with directional top-left specular bevel
 * and lower-right carved shadow edges.
 */
private fun DrawScope.drawHexagonReliefPattern(
    tint: Color,
    isDark: Boolean
) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF6366F1),
        isDark = isDark
    )

    val radius = 22.dp.toPx()
    val hexW = sqrt(3f) * radius
    val hexH = 1.5f * radius
    val bevelLight = if (isDark) Color.White.copy(alpha = 0.085f) else Color.White.copy(alpha = 0.70f)
    val bevelDark = if (isDark) Color.Black.copy(alpha = 0.42f) else tint.copy(alpha = 0.14f)
    val baseFill = tint.copy(alpha = if (isDark) 0.042f else 0.048f)
    val strokePx = 1.15.dp.toPx()

    var row = -1
    var cy = -radius
    while (cy < size.height + radius * 2f) {
        val xOffset = if (row % 2 == 0) 0f else hexW * 0.5f
        var col = -1
        var cx = xOffset - hexW
        while (cx < size.width + hexW) {
            val pts = Array(6) { i ->
                val angle = (60.0 * i - 30.0) * PI / 180.0
                Offset(
                    cx + radius * cos(angle).toFloat(),
                    cy + radius * sin(angle).toFloat()
                )
            }
            // Alternating subtle depth shade on selected cells for tactile volume
            if ((row + col) % 3 == 0) {
                val fillPath = Path().apply {
                    moveTo(pts[0].x, pts[0].y)
                    for (i in 1..5) lineTo(pts[i].x, pts[i].y)
                    close()
                }
                drawPath(fillPath, color = baseFill)
            }
            // Top-left illuminated edges (3..5 -> 0)
            drawLine(bevelLight, pts[3], pts[4], strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(bevelLight, pts[4], pts[5], strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(bevelLight.copy(alpha = bevelLight.alpha * 0.65f), pts[5], pts[0], strokeWidth = strokePx, cap = StrokeCap.Round)
            // Bottom-right shadow edges (0..3)
            drawLine(bevelDark, pts[0], pts[1], strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(bevelDark, pts[1], pts[2], strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(bevelDark.copy(alpha = bevelDark.alpha * 0.7f), pts[2], pts[3], strokeWidth = strokePx, cap = StrokeCap.Round)

            cx += hexW
            col++
        }
        cy += hexH
        row++
    }
}

/**
 * Dynamic layered topographic elevation contour waves with alternating stroke depth
 * and translucent terraced fills for organic 3D volume.
 */
private fun DrawScope.drawTopographicContourPattern(
    tint: Color,
    isDark: Boolean
) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF0284C7),
        isDark = isDark
    )

    val lineCount = 14
    val spacing = size.height / (lineCount - 1).coerceAtLeast(1).toFloat()
    val segments = 36

    for (i in 0 until lineCount) {
        val baseY = spacing * i
        val amp1 = (11 + (i % 4) * 5).dp.toPx()
        val amp2 = (5 + ((i + 1) % 3) * 3).dp.toPx()
        val isMajor = i % 3 == 0

        val contour = Path()
        val terraceFill = Path()
        for (s in 0..segments) {
            val t = s / segments.toFloat()
            val px = size.width * t
            val wave = sin(t * 2.0 * PI + i * 0.55).toFloat() * amp1 +
                cos(t * 4.0 * PI - i * 0.42).toFloat() * amp2
            val py = baseY + wave
            if (s == 0) {
                contour.moveTo(px, py)
                terraceFill.moveTo(px, py)
            } else {
                contour.lineTo(px, py)
                terraceFill.lineTo(px, py)
            }
        }
        if (isMajor) {
            terraceFill.lineTo(size.width, baseY + spacing * 1.15f)
            terraceFill.lineTo(0f, baseY + spacing * 1.15f)
            terraceFill.close()
            drawPath(
                path = terraceFill,
                color = tint.copy(alpha = if (isDark) 0.045f else 0.055f)
            )
        }

        // Carved shadow line + crisp contour highlight
        val shadowPath = Path().apply { addPath(contour, Offset(0f, 1.4.dp.toPx())) }
        drawPath(
            path = shadowPath,
            color = if (isDark) Color.Black.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.55f),
            style = Stroke(width = (if (isMajor) 1.75f else 1.05f).dp.toPx(), cap = StrokeCap.Round)
        )
        drawPath(
            path = contour,
            color = tint.copy(
                alpha = if (isMajor) {
                    if (isDark) 0.17f else 0.18f
                } else {
                    if (isDark) 0.085f else 0.095f
                }
            ),
            style = Stroke(width = (if (isMajor) 1.55f else 0.95f).dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Sculpted quilted diamond relief lattice with bevel highlights, subtle shaded facets,
 * and glowing micro-pins at diamond intersections.
 */
private fun DrawScope.drawDiamondQuiltReliefPattern(
    tint: Color,
    isDark: Boolean
) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF9333EA),
        isDark = isDark
    )

    val tileW = 46.dp.toPx()
    val tileH = 56.dp.toPx()
    val lightEdge = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
    val darkEdge = if (isDark) Color.Black.copy(alpha = 0.44f) else tint.copy(alpha = 0.14f)
    val facetShade = tint.copy(alpha = if (isDark) 0.055f else 0.06f)
    val nodeColor = tint.copy(alpha = if (isDark) 0.22f else 0.20f)
    val strokePx = 1.15.dp.toPx()

    var row = -1
    var y = -tileH * 0.5f
    while (y < size.height + tileH) {
        val xShift = if (row % 2 == 0) 0f else tileW * 0.5f
        var x = xShift - tileW
        while (x < size.width + tileW) {
            val top = Offset(x, y - tileH * 0.5f)
            val right = Offset(x + tileW * 0.5f, y)
            val bottom = Offset(x, y + tileH * 0.5f)
            val left = Offset(x - tileW * 0.5f, y)

            // Subtle upper-left illuminated triangle facet for 3D pillow relief
            val upperFacet = Path().apply {
                moveTo(top.x, top.y)
                lineTo(right.x, right.y)
                lineTo(left.x, left.y)
                close()
            }
            drawPath(upperFacet, color = facetShade)

            // Bevel edges
            drawLine(lightEdge, left, top, strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(lightEdge.copy(alpha = lightEdge.alpha * 0.75f), top, right, strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(darkEdge, right, bottom, strokeWidth = strokePx, cap = StrokeCap.Round)
            drawLine(darkEdge.copy(alpha = darkEdge.alpha * 0.8f), bottom, left, strokeWidth = strokePx, cap = StrokeCap.Round)

            // Tufted micro-pin at diamond vertex
            drawCircle(color = nodeColor, radius = 1.7.dp.toPx(), center = top)
            x += tileW
        }
        y += tileH * 0.5f
        row++
    }
}

/**
 * Layered translucent ribbon waves with glowing crests and soft floating depth bokeh.
 */
private fun DrawScope.drawLayeredDepthWavesPattern(tint: Color, isDark: Boolean) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF4F46E5),
        isDark = isDark
    )
    val waveCount = 8
    val spacing = size.height / (waveCount + 0.5f)
    val segments = 30
    for (i in 0 until waveCount) {
        val baseY = spacing * (i + 0.7f)
        val amp = (13 + (i % 3) * 6).dp.toPx()
        val crest = Path()
        val band = Path()
        for (s in 0..segments) {
            val t = s / segments.toFloat()
            val px = size.width * t
            val py = baseY + sin(t * 2.0 * PI + i * 0.85).toFloat() * amp
            if (s == 0) {
                crest.moveTo(px, py)
                band.moveTo(px, py)
            } else {
                crest.lineTo(px, py)
                band.lineTo(px, py)
            }
        }
        band.lineTo(size.width, baseY + spacing * 0.72f)
        band.lineTo(0f, baseY + spacing * 0.72f)
        band.close()

        drawPath(
            path = band,
            brush = Brush.verticalGradient(
                colors = listOf(
                    tint.copy(alpha = if (isDark) 0.085f else 0.08f),
                    Color.Transparent
                ),
                startY = baseY - amp,
                endY = baseY + spacing * 0.72f
            )
        )
        drawPath(
            path = crest,
            color = tint.copy(alpha = if (isDark) 0.17f else 0.18f),
            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Overlapping botanical scalloped leaf-arc relief tiles with soft organic depth halos.
 */
private fun DrawScope.drawBotanicalReliefPattern(tint: Color, isDark: Boolean) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF10B981),
        isDark = isDark
    )
    val r = 28.dp.toPx()
    val stepX = r * 2f
    val stepY = r * 1.15f
    val edgeLight = if (isDark) tint.copy(alpha = 0.14f) else tint.copy(alpha = 0.16f)
    val edgeShadow = if (isDark) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.65f)
    val stroke = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)

    var row = 0
    var y = 0f
    while (y < size.height + r * 2f) {
        val xOff = if (row % 2 == 0) 0f else r
        var x = xOff - r
        while (x < size.width + r * 2f) {
            drawCircle(
                color = edgeShadow,
                radius = r,
                center = Offset(x + 1.dp.toPx(), y + 1.2.dp.toPx()),
                style = stroke
            )
            drawCircle(
                color = edgeLight,
                radius = r,
                center = Offset(x, y),
                style = stroke
            )
            drawCircle(
                color = tint.copy(alpha = if (isDark) 0.06f else 0.07f),
                radius = r * 0.56f,
                center = Offset(x, y),
                style = Stroke(width = 0.9.dp.toPx())
            )
            x += stepX
        }
        y += stepY
        row++
    }
}

/**
 * Warm dusk nebula lighting combined with diagonal satin micro-weave ribs and soft silk ribbons.
 */
private fun DrawScope.drawVelvetSilkPattern(tint: Color, isDark: Boolean) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF8B5CF6),
        isDark = isDark
    )
    // Fine diagonal satin weave texture
    val weaveStep = 20.dp.toPx()
    val weaveColor = if (isDark) Color.White.copy(alpha = 0.042f) else tint.copy(alpha = 0.065f)
    var x = -size.height
    while (x < size.width + size.height) {
        drawLine(
            color = weaveColor,
            start = Offset(x, 0f),
            end = Offset(x + size.height * 0.55f, size.height),
            strokeWidth = 0.9.dp.toPx()
        )
        x += weaveStep
    }
    // Sweeping warm silk contour arcs
    val arcStroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    for (i in 0..4) {
        val y = size.height * (0.14f + i * 0.19f)
        val path = Path().apply {
            moveTo(-20f, y)
            cubicTo(
                size.width * 0.30f, y - 42.dp.toPx(),
                size.width * 0.68f, y + 42.dp.toPx(),
                size.width + 20f, y - 12.dp.toPx()
            )
        }
        drawPath(
            path = path,
            color = tint.copy(alpha = if (isDark) 0.16f else 0.17f),
            style = arcStroke
        )
    }
}

/**
 * Architectural isometric 3D cube lattice with dual-tone shaded faces and crisp luminous edges.
 */
private fun DrawScope.drawIsometricCubeReliefPattern(tint: Color, isDark: Boolean) {
    drawAmbientDepthLighting(
        primaryGlow = tint,
        secondaryGlow = Color(0xFF3B82F6),
        isDark = isDark
    )
    val s = 26.dp.toPx()
    val dx = s * 0.866f
    val dy = s * 0.5f
    val topFaceColor = if (isDark) Color.White.copy(alpha = 0.048f) else Color.White.copy(alpha = 0.42f)
    val rightFaceColor = if (isDark) Color.Black.copy(alpha = 0.24f) else tint.copy(alpha = 0.065f)
    val edgeColor = tint.copy(alpha = if (isDark) 0.14f else 0.15f)
    val nodeColor = tint.copy(alpha = if (isDark) 0.24f else 0.22f)
    val strokePx = 1.0.dp.toPx()

    var row = -1
    var cy = -s
    while (cy < size.height + s * 2f) {
        val xShift = if (row % 2 == 0) 0f else dx
        var cx = xShift - dx * 2f
        while (cx < size.width + dx * 2f) {
            val center = Offset(cx, cy)
            val top = Offset(cx, cy - s)
            val topRight = Offset(cx + dx, cy - dy)
            val bottomRight = Offset(cx + dx, cy + dy)
            val bottom = Offset(cx, cy + s)
            val bottomLeft = Offset(cx - dx, cy + dy)
            val topLeft = Offset(cx - dx, cy - dy)

            // Top illuminated diamond face
            val topFace = Path().apply {
                moveTo(top.x, top.y)
                lineTo(topRight.x, topRight.y)
                lineTo(center.x, center.y)
                lineTo(topLeft.x, topLeft.y)
                close()
            }
            drawPath(topFace, color = topFaceColor)

            // Right shaded face
            val rightFace = Path().apply {
                moveTo(center.x, center.y)
                lineTo(topRight.x, topRight.y)
                lineTo(bottomRight.x, bottomRight.y)
                lineTo(bottom.x, bottom.y)
                close()
            }
            drawPath(rightFace, color = rightFaceColor)

            // Crisp isometric cube ribs
            drawLine(edgeColor, center, top, strokePx)
            drawLine(edgeColor, center, bottomRight, strokePx)
            drawLine(edgeColor, center, bottomLeft, strokePx)
            drawLine(edgeColor.copy(alpha = edgeColor.alpha * 0.65f), top, topRight, strokePx)
            drawLine(edgeColor.copy(alpha = edgeColor.alpha * 0.65f), top, topLeft, strokePx)
            drawCircle(nodeColor, radius = 1.4.dp.toPx(), center = center)

            cx += dx * 2f
        }
        cy += s * 1.5f
        row++
    }
}

/**
 * Refined studio micro-weave linen pattern with calm radial depth (minimal yet never dead flat).
 */
private fun DrawScope.drawStudioSilkWeavePattern(tint: Color, isDark: Boolean) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                tint.copy(alpha = if (isDark) 0.08f else 0.07f),
                Color.Transparent
            ),
            center = Offset(size.width * 0.5f, size.height * 0.35f),
            radius = size.maxDimension * 0.7f
        ),
        center = Offset(size.width * 0.5f, size.height * 0.35f),
        radius = size.maxDimension * 0.7f
    )
    val step = 18.dp.toPx()
    val dotColor = tint.copy(alpha = if (isDark) 0.085f else 0.09f)
    var y = step * 0.5f
    while (y < size.height) {
        var x = step * 0.5f
        while (x < size.width) {
            drawCircle(color = dotColor, radius = 0.9.dp.toPx(), center = Offset(x, y))
            x += step
        }
        y += step
    }
}

@Composable
fun ChatWallpaperSelectorContent(
    currentPresetKey: String?,
    currentWallpaperUrl: String?,
    isSaving: Boolean,
    onSelectPreset: (String) -> Unit,
    onPickCustomPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val isDark = vybColors.isDark
    val activePreset = remember(currentPresetKey, currentWallpaperUrl) {
        val parsed = ChatWallpaperPreset.fromKey(currentPresetKey)
        if (parsed == ChatWallpaperPreset.CUSTOM && currentWallpaperUrl.isNullOrBlank()) {
            ChatWallpaperPreset.VYB_SIGNATURE
        } else {
            parsed
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live mini chat room preview showing real bubble legibility
        Surface(
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, vybColors.hairlineBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(132.dp)
                .testTag("chat_wallpaper_live_preview")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ChatWallpaperBackground(
                    presetKey = currentPresetKey,
                    wallpaperUrl = currentWallpaperUrl,
                    isDark = isDark
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Sample incoming bubble
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 14.dp,
                            topEnd = 14.dp,
                            bottomEnd = 14.dp,
                            bottomStart = 4.dp
                        ),
                        color = if (isDark) {
                            Color(0xFF141A2B).copy(alpha = 0.96f)
                        } else {
                            Color.White.copy(alpha = 0.96f)
                        },
                        border = BorderStroke(1.dp, vybColors.incomingBubbleBorder),
                        modifier = Modifier.widthIn(max = 210.dp)
                    ) {
                        Text(
                            text = "¡Qué increíble se ve este relieve!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                    // Sample outgoing bubble reacting to global theme
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 14.dp,
                                        topEnd = 14.dp,
                                        bottomStart = 14.dp,
                                        bottomEnd = 4.dp
                                    )
                                )
                                .background(vybColors.senderBubbleBrush)
                                .border(
                                    1.dp,
                                    vybColors.senderBubbleBorder,
                                    RoundedCornerShape(
                                        topStart = 14.dp,
                                        topEnd = 14.dp,
                                        bottomStart = 14.dp,
                                        bottomEnd = 4.dp
                                    )
                                )
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Sí, tiene mucha profundidad",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Gallery photo picker button
        FilledTonalButton(
            onClick = onPickCustomPhoto,
            enabled = !isSaving,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("chat_wallpaper_pick_gallery_button")
        ) {
            Icon(
                imageVector = Icons.Filled.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (activePreset == ChatWallpaperPreset.CUSTOM) {
                    "Cambiar foto de fondo (Galería)"
                } else {
                    "Elegir foto desde tu galería"
                },
                fontWeight = FontWeight.SemiBold
            )
        }

        // Curated textured preset grid (non-nested scrollable height for smooth Column/Sheet embedding)
        val rows = ChatWallpaperPreset.selectablePresets.chunked(2)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { preset ->
                        val selected = activePreset == preset
                        Surface(
                            onClick = { if (!isSaving) onSelectPreset(preset.key) },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else vybColors.hairlineBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(88.dp)
                                .testTag("chat_wallpaper_preset_${preset.key}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChatWallpaperBackground(
                                    presetKey = preset.key,
                                    wallpaperUrl = null,
                                    isDark = isDark
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = if (isDark) {
                                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.56f))
                                                } else {
                                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.72f))
                                                }
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                ) {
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
                                        color = if (isDark) Color.White.copy(alpha = 0.78f) else Color(0xFF334155),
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
                                            .padding(8.dp)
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
                    if (rowItems.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatWallpaperPickerSheet(
    currentPresetKey: String?,
    currentWallpaperUrl: String?,
    isSaving: Boolean,
    onSelectPreset: (String) -> Unit,
    onPickCustomPhoto: () -> Unit,
    onDismiss: () -> Unit,
    currentGradientPresetKey: String? = null,
    onSelectGradientPreset: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val vybColors = LocalVybColors.current
    val activeGradientPreset = remember(currentGradientPresetKey) {
        ProfileGradientPreset.fromKey(currentGradientPresetKey)
    }
    val orderedColorPresets = remember {
        val featured = listOf(
            ProfileGradientPreset.CLASSIC,
            ProfileGradientPreset.YELLOW,
            ProfileGradientPreset.GREEN,
            ProfileGradientPreset.RED,
            ProfileGradientPreset.DEFAULT
        )
        featured + ProfileGradientPreset.entries.filter { it !in featured }
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                imageVector = if (onSelectGradientPreset != null) {
                                    Icons.Outlined.Palette
                                } else {
                                    Icons.Outlined.Wallpaper
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (onSelectGradientPreset != null) {
                                "Color y fondo del chat"
                            } else {
                                "Fondo de chats"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (onSelectGradientPreset != null) {
                                "Personaliza colores de burbujas y fondo global"
                            } else {
                                "Se aplica de forma global a tus conversaciones"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("chat_wallpaper_sheet_close")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar selector de fondo")
                }
            }

            if (onSelectGradientPreset != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Color del chat",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_color_palette_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(orderedColorPresets, key = { it.key }) { preset ->
                            val selected = activeGradientPreset == preset
                            Surface(
                                onClick = { if (!isSaving) onSelectGradientPreset(preset.key) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        vybColors.hairlineBorder
                                    }
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("chat_color_preset_${preset.key}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(preset.swatchBrush())
                                            .border(
                                                width = 1.dp,
                                                color = Color.White.copy(alpha = 0.45f),
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Color activo",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = preset.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ChatWallpaperSelectorContent(
                currentPresetKey = currentPresetKey,
                currentWallpaperUrl = currentWallpaperUrl,
                isSaving = isSaving,
                onSelectPreset = onSelectPreset,
                onPickCustomPhoto = onPickCustomPhoto
            )

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Listo", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
