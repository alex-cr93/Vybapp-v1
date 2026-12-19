package com.example.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom 24dp x 24dp vector iconography for the VYB "Historias" (Muro de Historias) tab:
 * a vertical rounded card in front slightly tilted left (-7 deg), with 2 cards behind it
 * fanning progressively to the right (+5 deg and +16 deg) separated by crisp ~1.35dp gaps.
 */
object VybStoriesIcons {

    val Filled: ImageVector by lazy {
        ImageVector.Builder(
            name = "VybStoriesFanFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Front card (vertical rounded card tilted slightly left, -7 deg)
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(4.42f, 5.44f)
                lineTo(9.08f, 4.86f)
                quadTo(10.97f, 4.63f, 11.20f, 6.52f)
                lineTo(12.44f, 16.64f)
                quadTo(12.67f, 18.53f, 10.78f, 18.76f)
                lineTo(6.12f, 19.34f)
                quadTo(4.23f, 19.57f, 4.00f, 17.68f)
                lineTo(2.76f, 7.56f)
                quadTo(2.53f, 5.67f, 4.42f, 5.44f)
                close()
            }

            // Middle card peeking behind front card, fanning right (+5 deg) with crisp ~1.35dp gap
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(12.78f, 5.38f)
                lineTo(14.72f, 5.56f)
                quadTo(16.46f, 5.72f, 16.31f, 7.46f)
                lineTo(15.52f, 16.46f)
                quadTo(15.38f, 18.08f, 14.08f, 18.12f)
                quadTo(13.94f, 18.12f, 13.92f, 17.92f)
                lineTo(12.48f, 6.08f)
                quadTo(12.42f, 5.35f, 12.78f, 5.38f)
                close()
            }

            // Back card fanning further right (+16 deg) with crisp ~1.35dp gap from middle card
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.NonZero
            ) {
                moveTo(17.92f, 6.76f)
                lineTo(19.95f, 7.36f)
                quadTo(21.60f, 7.85f, 21.14f, 9.50f)
                lineTo(19.16f, 16.40f)
                quadTo(18.72f, 17.92f, 17.16f, 17.66f)
                quadTo(16.86f, 17.60f, 16.90f, 17.30f)
                lineTo(17.66f, 7.18f)
                quadTo(17.70f, 6.69f, 17.92f, 6.76f)
                close()
            }
        }.build()
    }

    val Outlined: ImageVector by lazy {
        ImageVector.Builder(
            name = "VybStoriesFanOutlined",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            // Front card outline (tilted -7 deg, 1.85dp rounded stroke matching Material Outlined icons)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.49f, 5.79f)
                lineTo(9.05f, 5.23f)
                quadTo(10.64f, 5.03f, 10.84f, 6.62f)
                lineTo(12.00f, 16.15f)
                quadTo(12.20f, 17.74f, 10.61f, 17.94f)
                lineTo(6.05f, 18.50f)
                quadTo(4.46f, 18.69f, 4.26f, 17.10f)
                lineTo(3.10f, 7.57f)
                quadTo(2.90f, 5.98f, 4.49f, 5.79f)
                close()
            }

            // Middle fanned card outline peeking right (+5 deg)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.28f, 5.86f)
                lineTo(14.62f, 5.98f)
                quadTo(16.10f, 6.12f, 15.96f, 7.60f)
                lineTo(15.26f, 15.62f)
                quadTo(15.14f, 17.02f, 14.04f, 17.14f)
            }

            // Back fanned card outline peeking further right (+16 deg)
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.85f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.18f, 7.36f)
                lineTo(19.50f, 7.75f)
                quadTo(20.92f, 8.17f, 20.52f, 9.60f)
                lineTo(18.78f, 15.80f)
                quadTo(18.38f, 17.14f, 17.24f, 16.92f)
            }
        }.build()
    }
}
