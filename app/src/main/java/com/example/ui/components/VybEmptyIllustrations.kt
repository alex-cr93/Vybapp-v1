package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVybColors
import com.example.ui.theme.SinpeEmeraldBright

enum class EmptyIllustrationKind {
    DEFAULT,
    CALLS,
    CHATS,
    MEDIA,
    CONTACTS,
    LOCATION
}

/**
 * Minimalist geometric pattern rendered at 3% opacity over the #000000 AMOLED chat canvas
 * (and subtle 4% blue-tinted lattice on light mode) to add clean depth without clutter.
 */
@Composable
fun ChatWallpaperPattern(
    modifier: Modifier = Modifier
) {
    val isDark = LocalVybColors.current.isDark
    val primaryAccent = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.secondary
    val patternColor = if (isDark) {
        Color.White.copy(alpha = 0.03f)
    } else {
        primaryAccent.copy(alpha = 0.04f)
    }
    val dotColor = if (isDark) {
        Color.White.copy(alpha = 0.035f)
    } else {
        secondaryAccent.copy(alpha = 0.05f)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val step = 34.dp.toPx()
                val diamondHalf = 4.5.dp.toPx()
                val dotRadius = 1.15.dp.toPx()
                val stroke = Stroke(width = 0.9.dp.toPx())
                val mergedDiamonds = Path()
                val dots = ArrayList<Offset>(256)

                var row = 0
                var y = step * 0.5f
                while (y < size.height + step) {
                    val xOffset = if (row % 2 == 0) 0f else step * 0.5f
                    var col = 0
                    var x = xOffset
                    while (x < size.width + step) {
                        if ((row + col) % 2 == 0) {
                            mergedDiamonds.moveTo(x, y - diamondHalf)
                            mergedDiamonds.lineTo(x + diamondHalf, y)
                            mergedDiamonds.lineTo(x, y + diamondHalf)
                            mergedDiamonds.lineTo(x - diamondHalf, y)
                            mergedDiamonds.close()
                        } else {
                            dots.add(Offset(x, y))
                        }
                        x += step
                        col++
                    }
                    y += step
                    row++
                }

                onDrawBehind {
                    drawPath(path = mergedDiamonds, color = patternColor, style = stroke)
                    for (i in 0 until dots.size) {
                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = dots[i]
                        )
                    }
                }
            }
    )
}

/**
 * Clean minimalist vector illustrations for VYB empty states (calls, chats, media, contacts, location).
 */
@Composable
fun VybEmptyStateIllustration(
    kind: EmptyIllustrationKind,
    size: Dp = 92.dp,
    modifier: Modifier = Modifier
) {
    val vybColors = LocalVybColors.current
    val primaryAccent = MaterialTheme.colorScheme.primary
    if (kind == EmptyIllustrationKind.DEFAULT) {
        Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2f
                drawCircle(
                    color = primaryAccent.copy(alpha = if (vybColors.isDark) 0.10f else 0.08f),
                    radius = r
                )
                drawCircle(
                    color = vybColors.hairlineBorder,
                    radius = r * 0.92f,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            VybLogoEmblem(size = size * 0.62f)
        }
        return
    }

    val ringBg = if (vybColors.isDark) Color(0xFF141414) else Color(0xFFF3F6FD)
    val ringBorder = vybColors.hairlineBorder
    val accentBrush = vybColors.accentBrush
    val emerald = vybColors.sageGreen

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val center = Offset(w / 2f, h / 2f)
        val radius = this.size.minDimension / 2f
        val strokeW = 2.2.dp.toPx()

        // Outer subtle backdrop halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryAccent.copy(alpha = 0.10f), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            color = ringBg,
            radius = radius * 0.78f,
            center = center
        )
        drawCircle(
            color = ringBorder,
            radius = radius * 0.78f,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        when (kind) {
            EmptyIllustrationKind.CALLS -> {
                // Minimalist handset silhouette + acoustic wave arcs
                val handset = Path().apply {
                    moveTo(w * 0.34f, h * 0.34f)
                    cubicTo(w * 0.32f, h * 0.48f, w * 0.48f, h * 0.66f, w * 0.64f, h * 0.64f)
                    lineTo(w * 0.68f, h * 0.58f)
                    lineTo(w * 0.60f, h * 0.53f)
                    lineTo(w * 0.56f, h * 0.56f)
                    cubicTo(w * 0.50f, h * 0.53f, w * 0.45f, h * 0.48f, w * 0.43f, h * 0.43f)
                    lineTo(w * 0.46f, h * 0.39f)
                    lineTo(w * 0.41f, h * 0.31f)
                    close()
                }
                drawPath(
                    path = handset,
                    brush = accentBrush,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Wave arcs
                drawArc(
                    color = emerald,
                    startAngle = -65f,
                    sweepAngle = 55f,
                    useCenter = false,
                    topLeft = Offset(w * 0.46f, h * 0.28f),
                    size = Size(w * 0.24f, h * 0.24f),
                    style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = emerald.copy(alpha = 0.55f),
                    startAngle = -70f,
                    sweepAngle = 62f,
                    useCenter = false,
                    topLeft = Offset(w * 0.44f, h * 0.22f),
                    size = Size(w * 0.34f, h * 0.34f),
                    style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round)
                )
            }

            EmptyIllustrationKind.CHATS -> {
                // Layered minimalist chat bubbles
                drawRoundRect(
                    color = ringBorder,
                    topLeft = Offset(w * 0.42f, h * 0.44f),
                    size = Size(w * 0.30f, h * 0.20f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = strokeW * 0.9f)
                )
                drawRoundRect(
                    brush = accentBrush,
                    topLeft = Offset(w * 0.26f, h * 0.32f),
                    size = Size(w * 0.36f, h * 0.24f),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = strokeW)
                )
                // Typing dots inside primary bubble
                val dotY = h * 0.44f
                listOf(0.37f, 0.44f, 0.51f).forEachIndexed { idx, xFrac ->
                    drawCircle(
                        color = if (idx == 2) emerald else primaryAccent,
                        radius = 2.2.dp.toPx(),
                        center = Offset(w * xFrac, dotY)
                    )
                }
            }

            EmptyIllustrationKind.MEDIA -> {
                // Layered minimalist gallery frame with mountain + sun accent
                drawRoundRect(
                    color = ringBorder,
                    topLeft = Offset(w * 0.34f, h * 0.27f),
                    size = Size(w * 0.38f, h * 0.34f),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    style = Stroke(width = strokeW * 0.8f)
                )
                drawRoundRect(
                    brush = accentBrush,
                    topLeft = Offset(w * 0.27f, h * 0.34f),
                    size = Size(w * 0.40f, h * 0.34f),
                    cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx()),
                    style = Stroke(width = strokeW)
                )
                val hills = Path().apply {
                    moveTo(w * 0.31f, h * 0.62f)
                    lineTo(w * 0.42f, h * 0.49f)
                    lineTo(w * 0.50f, h * 0.57f)
                    lineTo(w * 0.57f, h * 0.51f)
                    lineTo(w * 0.63f, h * 0.62f)
                }
                drawPath(
                    path = hills,
                    color = emerald,
                    style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = primaryAccent,
                    radius = 3.2.dp.toPx(),
                    center = Offset(w * 0.56f, h * 0.43f)
                )
            }

            EmptyIllustrationKind.CONTACTS -> {
                // Minimalist contact portrait + emerald plus badge
                drawCircle(
                    brush = accentBrush,
                    radius = w * 0.10f,
                    center = Offset(w * 0.46f, h * 0.40f),
                    style = Stroke(width = strokeW)
                )
                drawArc(
                    brush = accentBrush,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(w * 0.28f, h * 0.51f),
                    size = Size(w * 0.36f, h * 0.26f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                val plusCenter = Offset(w * 0.66f, h * 0.46f)
                val arm = 5.5.dp.toPx()
                drawLine(
                    color = emerald,
                    start = Offset(plusCenter.x - arm, plusCenter.y),
                    end = Offset(plusCenter.x + arm, plusCenter.y),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = emerald,
                    start = Offset(plusCenter.x, plusCenter.y - arm),
                    end = Offset(plusCenter.x, plusCenter.y + arm),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }

            EmptyIllustrationKind.LOCATION -> {
                // Minimalist GPS pin + ripple rings
                val pin = Path().apply {
                    moveTo(w * 0.50f, h * 0.66f)
                    cubicTo(w * 0.34f, h * 0.52f, w * 0.34f, h * 0.32f, w * 0.50f, h * 0.32f)
                    cubicTo(w * 0.66f, h * 0.32f, w * 0.66f, h * 0.52f, w * 0.50f, h * 0.66f)
                    close()
                }
                drawPath(
                    path = pin,
                    brush = accentBrush,
                    style = Stroke(width = strokeW, join = StrokeJoin.Round)
                )
                drawCircle(
                    color = emerald,
                    radius = 4.dp.toPx(),
                    center = Offset(w * 0.50f, h * 0.45f)
                )
                drawOval(
                    color = SinpeEmeraldBright.copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.36f, h * 0.64f),
                    size = Size(w * 0.28f, h * 0.08f),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            EmptyIllustrationKind.DEFAULT -> Unit
        }
    }
}
