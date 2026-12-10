package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import kotlin.math.sin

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
        subtitle = "Patrón exclusivo VYB",
        darkColors = listOf(Color(0xFF040712), Color(0xFF0A1128), Color(0xFF100C26)),
        lightColors = listOf(Color(0xFFEEF2FC), Color(0xFFE7EEFA), Color(0xFFEEEAF9)),
        patternTintDark = Color(0xFF7FA4FF),
        patternTintLight = Color(0xFF3949AB)
    ),
    CLEAN_MINIMAL(
        key = "clean_minimal",
        label = "Lienzo limpio",
        subtitle = "Fondo sereno sin trama",
        darkColors = listOf(Color(0xFF000000), Color(0xFF070A14)),
        lightColors = listOf(Color(0xFFF3F6FC), Color(0xFFECEFF8)),
        patternTintDark = Color(0xFF3B82F6),
        patternTintLight = Color(0xFF2563EB)
    ),
    COBALT_WAVES(
        key = "cobalt_waves",
        label = "Ondas Cobalto",
        subtitle = "Ondas suaves en azul índigo",
        darkColors = listOf(Color(0xFF061126), Color(0xFF0F2147), Color(0xFF08142B)),
        lightColors = listOf(Color(0xFFE4EEFC), Color(0xFFDCE8FA), Color(0xFFEBF1FD)),
        patternTintDark = Color(0xFF60A5FA),
        patternTintLight = Color(0xFF2563EB)
    ),
    SAGE_BREEZE(
        key = "sage_breeze",
        label = "Brisa Salvia",
        subtitle = "Tono botánico relajante",
        darkColors = listOf(Color(0xFF071715), Color(0xFF0F2622), Color(0xFF08121B)),
        lightColors = listOf(Color(0xFFE4F4EE), Color(0xFFECF6F2), Color(0xFFE9F2FA)),
        patternTintDark = Color(0xFF5FA687),
        patternTintLight = Color(0xFF2E7D64)
    ),
    DUSK_VELVET(
        key = "dusk_velvet",
        label = "Atardecer Suave",
        subtitle = "Ciruela y brillo cálido",
        darkColors = listOf(Color(0xFF1B0F21), Color(0xFF291627), Color(0xFF120F20)),
        lightColors = listOf(Color(0xFFFAECE9), Color(0xFFF4E7F2), Color(0xFFEEEAF9)),
        patternTintDark = Color(0xFFE0887A),
        patternTintLight = Color(0xFFB85263)
    ),
    MIDNIGHT_GRID(
        key = "midnight_grid",
        label = "Trama Nocturna",
        subtitle = "Geometría moderna discreta",
        darkColors = listOf(Color(0xFF090D18), Color(0xFF121829), Color(0xFF080B12)),
        lightColors = listOf(Color(0xFFEAEFF8), Color(0xFFF3F6FC), Color(0xFFE6ECF7)),
        patternTintDark = Color(0xFF94A3B8),
        patternTintLight = Color(0xFF475569)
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
                    ChatWallpaperPreset.VYB_SIGNATURE -> drawVybSignaturePattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.COBALT_WAVES -> drawSoftWavesPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.SAGE_BREEZE -> drawOrganicRingsPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.DUSK_VELVET -> drawVelvetGlowPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.MIDNIGHT_GRID -> drawGeometricGridPattern(
                        tint = patternTint,
                        isDark = isDark
                    )
                    ChatWallpaperPreset.CLEAN_MINIMAL,
                    ChatWallpaperPreset.CUSTOM -> {
                        // Intentionally minimal clean canvas
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawVybSignaturePattern(
    tint: Color,
    isDark: Boolean
) {
    // Soft ambient radial corner glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tint.copy(alpha = if (isDark) 0.14f else 0.11f), Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.14f),
            radius = size.minDimension * 0.62f
        ),
        center = Offset(size.width * 0.88f, size.height * 0.14f),
        radius = size.minDimension * 0.62f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF6D28D9).copy(alpha = if (isDark) 0.12f else 0.08f), Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.82f),
            radius = size.minDimension * 0.68f
        ),
        center = Offset(size.width * 0.12f, size.height * 0.82f),
        radius = size.minDimension * 0.68f
    )

    val stepX = 76.dp.toPx()
    val stepY = 76.dp.toPx()
    val strokePx = 1.25.dp.toPx()
    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val motifColor = tint.copy(alpha = if (isDark) 0.085f else 0.095f)
    val accentDot = tint.copy(alpha = if (isDark) 0.11f else 0.12f)

    var rowIndex = 0
    var y = stepY * 0.45f
    while (y < size.height + stepY) {
        val offsetX = if (rowIndex % 2 == 0) 0f else stepX * 0.5f
        var colIndex = 0
        var x = offsetX + stepX * 0.35f
        while (x < size.width + stepX) {
            when ((rowIndex * 3 + colIndex) % 4) {
                0 -> {
                    // VYB signature V-chevron emblem
                    val r = 10.dp.toPx()
                    val vPath = Path().apply {
                        moveTo(x - r, y - r * 0.55f)
                        lineTo(x, y + r * 0.65f)
                        lineTo(x + r, y - r * 0.55f)
                    }
                    drawPath(vPath, color = motifColor, style = stroke)
                    drawCircle(color = accentDot, radius = 1.8.dp.toPx(), center = Offset(x, y - r * 0.8f))
                }
                1 -> {
                    // Minimal rounded chat bubble outline
                    val w = 20.dp.toPx()
                    val h = 14.dp.toPx()
                    drawRoundRect(
                        color = motifColor,
                        topLeft = Offset(x - w / 2f, y - h / 2f),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = stroke
                    )
                    drawLine(
                        color = motifColor,
                        start = Offset(x - w * 0.22f, y),
                        end = Offset(x + w * 0.22f, y),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
                2 -> {
                    // 4-point subtle VYB spark
                    val s = 7.dp.toPx()
                    val spark = Path().apply {
                        moveTo(x, y - s)
                        quadraticTo(x, y, x + s, y)
                        quadraticTo(x, y, x, y + s)
                        quadraticTo(x, y, x - s, y)
                        quadraticTo(x, y, x, y - s)
                        close()
                    }
                    drawPath(spark, color = motifColor, style = stroke)
                }
                else -> {
                    // Vibe acoustic ripple rings
                    drawCircle(color = motifColor, radius = 7.5.dp.toPx(), center = Offset(x, y), style = stroke)
                    drawCircle(color = accentDot, radius = 2.2.dp.toPx(), center = Offset(x, y))
                }
            }
            x += stepX
            colIndex++
        }
        y += stepY
        rowIndex++
    }
}

private fun DrawScope.drawSoftWavesPattern(tint: Color, isDark: Boolean) {
    val waveColor = tint.copy(alpha = if (isDark) 0.11f else 0.12f)
    val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    val waveCount = 7
    val spacing = size.height / (waveCount + 1).toFloat()
    for (i in 1..waveCount) {
        val baseY = spacing * i
        val amp = (10 + (i % 3) * 5).dp.toPx()
        val path = Path()
        val segments = 28
        for (s in 0..segments) {
            val t = s / segments.toFloat()
            val px = size.width * t
            val py = baseY + sin(t * 2.0 * PI + i * 0.9).toFloat() * amp
            if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(path, color = waveColor, style = stroke)
    }
}

private fun DrawScope.drawOrganicRingsPattern(tint: Color, isDark: Boolean) {
    val ringColor = tint.copy(alpha = if (isDark) 0.10f else 0.11f)
    val stroke = Stroke(width = 1.2.dp.toPx())
    val centers = listOf(
        Offset(size.width * 0.18f, size.height * 0.22f) to size.minDimension * 0.24f,
        Offset(size.width * 0.84f, size.height * 0.36f) to size.minDimension * 0.30f,
        Offset(size.width * 0.26f, size.height * 0.74f) to size.minDimension * 0.28f,
        Offset(size.width * 0.78f, size.height * 0.86f) to size.minDimension * 0.22f
    )
    centers.forEach { (center, radius) ->
        drawCircle(color = ringColor, radius = radius, center = center, style = stroke)
        drawCircle(color = ringColor.copy(alpha = ringColor.alpha * 0.65f), radius = radius * 0.65f, center = center, style = stroke)
    }
}

private fun DrawScope.drawVelvetGlowPattern(tint: Color, isDark: Boolean) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(tint.copy(alpha = if (isDark) 0.18f else 0.15f), Color.Transparent),
            center = Offset(size.width * 0.2f, size.height * 0.25f),
            radius = size.minDimension * 0.65f
        ),
        center = Offset(size.width * 0.2f, size.height * 0.25f),
        radius = size.minDimension * 0.65f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF7C3AED).copy(alpha = if (isDark) 0.14f else 0.10f), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.72f),
            radius = size.minDimension * 0.70f
        ),
        center = Offset(size.width * 0.85f, size.height * 0.72f),
        radius = size.minDimension * 0.70f
    )
}

private fun DrawScope.drawGeometricGridPattern(tint: Color, isDark: Boolean) {
    val dotColor = tint.copy(alpha = if (isDark) 0.14f else 0.15f)
    val lineColor = tint.copy(alpha = if (isDark) 0.055f else 0.06f)
    val step = 36.dp.toPx()
    var y = step * 0.5f
    while (y < size.height) {
        drawLine(color = lineColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
        var x = step * 0.5f
        while (x < size.width) {
            drawCircle(color = dotColor, radius = 1.5.dp.toPx(), center = Offset(x, y))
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
                            text = "¡Qué increíble se ve este fondo!",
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
                                text = "Sí, se aplica a todos mis chats ✨",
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

        // Curated preset grid (non-nested scrollable height for smooth Column/Sheet embedding)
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
                                .height(84.dp)
                                .testTag("chat_wallpaper_preset_${preset.key}")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                ChatWallpaperBackground(
                                    presetKey = preset.key,
                                    wallpaperUrl = null,
                                    isDark = isDark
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
                                        color = if (isDark) Color.White.copy(alpha = 0.74f) else Color(0xFF475569),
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
                                imageVector = Icons.Outlined.Wallpaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Fondo de chats",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Se aplica de forma global a tus conversaciones",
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
                    .height(46.dp)
            ) {
                Text("Listo", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
