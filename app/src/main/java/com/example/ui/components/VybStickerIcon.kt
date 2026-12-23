package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom crisp minimalist peeled-corner sticker [ImageVector] designed for VYB's
 * multimedia tabs, integrated keyboard quick-access bar, and sticker creator studio.
 */
val VybStickerIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "VybStickerIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Outer rounded sticker silhouette with bottom-right peeled corner
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.95f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7.2f, 3.2f)
            lineTo(16.8f, 3.2f)
            curveTo(19.0f, 3.2f, 20.8f, 5.0f, 20.8f, 7.2f)
            lineTo(20.8f, 13.8f)
            lineTo(13.8f, 20.8f)
            lineTo(7.2f, 20.8f)
            curveTo(5.0f, 20.8f, 3.2f, 19.0f, 3.2f, 16.8f)
            lineTo(3.2f, 7.2f)
            curveTo(3.2f, 5.0f, 5.0f, 3.2f, 7.2f, 3.2f)
            close()
        }

        // Lifted peeled corner flap with subtle soft fill + crisp crease
        path(
            fill = SolidColor(Color.Black),
            fillAlpha = 0.22f,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(13.8f, 20.6f)
            lineTo(13.8f, 16.0f)
            curveTo(13.8f, 14.78f, 14.78f, 13.8f, 16.0f, 13.8f)
            lineTo(20.6f, 13.8f)
        }

        // Left eye dot
        path(
            fill = SolidColor(Color.Black)
        ) {
            moveTo(8.8f, 8.2f)
            curveTo(9.46f, 8.2f, 10.0f, 8.74f, 10.0f, 9.4f)
            curveTo(10.0f, 10.06f, 9.46f, 10.6f, 8.8f, 10.6f)
            curveTo(8.14f, 10.6f, 7.6f, 10.06f, 7.6f, 9.4f)
            curveTo(7.6f, 8.74f, 8.14f, 8.2f, 8.8f, 8.2f)
            close()
        }

        // Right eye dot
        path(
            fill = SolidColor(Color.Black)
        ) {
            moveTo(13.6f, 8.2f)
            curveTo(14.26f, 8.2f, 14.8f, 8.74f, 14.8f, 9.4f)
            curveTo(14.8f, 10.06f, 14.26f, 10.6f, 13.6f, 10.6f)
            curveTo(12.94f, 10.6f, 12.4f, 10.06f, 12.4f, 9.4f)
            curveTo(12.4f, 8.74f, 12.94f, 8.2f, 13.6f, 8.2f)
            close()
        }

        // Friendly minimalist smile curve balanced optically away from the peeled fold
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.85f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(8.5f, 12.9f)
            quadTo(11.1f, 15.1f, 13.4f, 12.9f)
        }
    }.build()
}
