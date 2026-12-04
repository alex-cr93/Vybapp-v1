package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.util.Base64
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders high-DPI Google Maps marker bitmaps with the user's real profile photo
 * (supporting both `https://` Google/Storage avatars via Coil and `data:image/...` base64 URIs).
 * Unlike MarkerComposable, rendering to a Canvas Bitmap guarantees photos load reliably
 * on Google Maps without blank/initial-only snapshot frames.
 */
object MapAvatarMarkerRenderer {

    private val VYB_BLUE = Color.parseColor("#3B82F6")
    private val VYB_VIOLET = Color.parseColor("#7C3AED")
    private val SELF_GREEN = Color.parseColor("#22C55E")

    suspend fun loadAvatarBitmap(
        context: Context,
        avatarUrl: String?,
        targetPx: Int
    ): Bitmap? {
        if (avatarUrl.isNullOrBlank()) return null
        return withContext(Dispatchers.IO) {
            if (avatarUrl.startsWith("data:image", ignoreCase = true)) {
                decodeDataUriBitmap(avatarUrl, targetPx)
            } else {
                loadNetworkAvatarBitmap(context, avatarUrl, targetPx)
            }
        }
    }

    private fun decodeDataUriBitmap(dataUri: String, targetPx: Int): Bitmap? {
        return runCatching {
            val commaIdx = dataUri.indexOf(',')
            if (commaIdx <= 0) return null
            val bytes = Base64.decode(dataUri.substring(commaIdx + 1), Base64.DEFAULT)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sampleSize = 1
            while (bounds.outWidth / (sampleSize * 2) >= targetPx &&
                bounds.outHeight / (sampleSize * 2) >= targetPx
            ) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
        }.getOrNull()
    }

    private suspend fun loadNetworkAvatarBitmap(
        context: Context,
        url: String,
        targetPx: Int
    ): Bitmap? {
        return runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(targetPx, targetPx)
                .allowHardware(false) // Required so Bitmap can be drawn onto software Canvas
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as? BitmapDrawable)?.bitmap
            } else {
                null
            }
        }.getOrNull()
    }

    suspend fun buildUserPinDescriptor(
        context: Context,
        avatarUrl: String?,
        displayName: String,
        isSelf: Boolean,
        isDarkTheme: Boolean
    ): BitmapDescriptor? {
        val density = context.resources.displayMetrics.density.coerceIn(1f, 4f)
        val avatarSizePx = (48f * density).toInt().coerceAtLeast(64)
        val photoBitmap = loadAvatarBitmap(context, avatarUrl, avatarSizePx)
        val pinBitmap = renderUserPinBitmap(
            photoBitmap = photoBitmap,
            displayName = displayName,
            isSelf = isSelf,
            isDarkTheme = isDarkTheme,
            density = density
        )
        return runCatching { BitmapDescriptorFactory.fromBitmap(pinBitmap) }.getOrNull()
    }

    suspend fun buildClusterPinDescriptor(
        context: Context,
        primaryAvatarUrl: String?,
        memberCount: Int,
        isDarkTheme: Boolean
    ): BitmapDescriptor? {
        val density = context.resources.displayMetrics.density.coerceIn(1f, 4f)
        val avatarSizePx = (46f * density).toInt().coerceAtLeast(64)
        val photoBitmap = loadAvatarBitmap(context, primaryAvatarUrl, avatarSizePx)
        val pinBitmap = renderClusterPinBitmap(
            photoBitmap = photoBitmap,
            memberCount = memberCount,
            isDarkTheme = isDarkTheme,
            density = density
        )
        return runCatching { BitmapDescriptorFactory.fromBitmap(pinBitmap) }.getOrNull()
    }

    internal fun renderUserPinBitmap(
        photoBitmap: Bitmap?,
        displayName: String,
        isSelf: Boolean,
        isDarkTheme: Boolean,
        density: Float
    ): Bitmap {
        val ringColor = if (isSelf) SELF_GREEN else VYB_BLUE
        val surfaceColor = if (isDarkTheme) Color.parseColor("#181A24") else Color.WHITE
        val textColor = if (isDarkTheme) Color.parseColor("#F4F6FB") else Color.parseColor("#111827")

        val labelText = if (isSelf) "Tú" else displayName.trim().substringBefore(" ").take(12).ifBlank { "VYB" }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 11.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val avatarOuterRadius = 25f * density
        val ringStroke = 3.2f * density
        val innerGap = 2.2f * density
        val avatarInnerRadius = avatarOuterRadius - ringStroke - innerGap
        val pointerHeight = 8f * density
        val pillPadH = 8f * density
        val pillHeight = 20f * density
        val textWidth = textPaint.measureText(labelText)
        val pillWidth = (textWidth + pillPadH * 2f).coerceAtLeast(42f * density)

        val shadowMargin = 5f * density
        val width = (maxOf(avatarOuterRadius * 2f, pillWidth) + shadowMargin * 2f).toInt().coerceAtLeast(1)
        val circleCenterY = shadowMargin + avatarOuterRadius
        val pointerTipY = circleCenterY + avatarOuterRadius + pointerHeight
        val pillTop = pointerTipY + 2.5f * density
        val height = (pillTop + pillHeight + shadowMargin).toInt().coerceAtLeast(1)

        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = width / 2f

        // Drop shadow behind circular pin
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(64, 0, 0, 0)
        }
        canvas.drawCircle(cx, circleCenterY + 2f * density, avatarOuterRadius, shadowPaint)

        // Bottom pointer tail
        val pointerPath = Path().apply {
            moveTo(cx - 7.5f * density, circleCenterY + avatarOuterRadius - 3f * density)
            lineTo(cx + 7.5f * density, circleCenterY + avatarOuterRadius - 3f * density)
            lineTo(cx, pointerTipY)
            close()
        }
        val ringFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(pointerPath, ringFillPaint)

        // Outer colored ring
        canvas.drawCircle(cx, circleCenterY, avatarOuterRadius, ringFillPaint)

        // Inner contrast ring
        val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfaceColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, circleCenterY, avatarOuterRadius - ringStroke, innerRingPaint)

        // Circular center-cropped profile photo OR VYB gradient initial fallback
        drawCircularAvatar(
            canvas = canvas,
            cx = cx,
            cy = circleCenterY,
            radius = avatarInnerRadius,
            photoBitmap = photoBitmap,
            fallbackInitial = displayName.trim().take(1).uppercase().ifBlank { "V" },
            density = density
        )

        // Label pill below pointer
        val pillRect = RectF(
            cx - pillWidth / 2f,
            pillTop,
            cx + pillWidth / 2f,
            pillTop + pillHeight
        )
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = surfaceColor
            style = Paint.Style.FILL
        }
        val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ringColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
        }
        val pillRadius = pillHeight / 2f
        canvas.drawRoundRect(pillRect, pillRadius, pillRadius, pillBgPaint)
        canvas.drawRoundRect(pillRect, pillRadius, pillRadius, pillBorderPaint)

        val fm = textPaint.fontMetrics
        val textBaseline = pillRect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(labelText, cx, textBaseline, textPaint)

        return out
    }

    internal fun renderClusterPinBitmap(
        photoBitmap: Bitmap?,
        memberCount: Int,
        isDarkTheme: Boolean,
        density: Float
    ): Bitmap {
        val surfaceColor = if (isDarkTheme) Color.parseColor("#181A24") else Color.WHITE
        val outerRadius = 24f * density
        val ringStroke = 3f * density
        val badgeRadius = 11.5f * density
        val pad = 8f * density
        val size = ((outerRadius + pad) * 2f).toInt().coerceAtLeast(1)

        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cx = size / 2f
        val cy = size / 2f

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(60, 0, 0, 0) }
        canvas.drawCircle(cx, cy + 2f * density, outerRadius, shadowPaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - outerRadius,
                cy - outerRadius,
                cx + outerRadius,
                cy + outerRadius,
                VYB_BLUE,
                VYB_VIOLET,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, outerRadius, ringPaint)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = surfaceColor }
        canvas.drawCircle(cx, cy, outerRadius - ringStroke, bgPaint)

        drawCircularAvatar(
            canvas = canvas,
            cx = cx,
            cy = cy,
            radius = outerRadius - ringStroke - 2f * density,
            photoBitmap = photoBitmap,
            fallbackInitial = "$memberCount",
            density = density
        )

        // Top-right count badge (+N)
        val bx = cx + outerRadius * 0.68f
        val by = cy - outerRadius * 0.68f
        canvas.drawCircle(bx, by, badgeRadius + 1.8f * density, bgPaint)
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VYB_VIOLET }
        canvas.drawCircle(bx, by, badgeRadius, badgePaint)

        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 10.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val fm = countPaint.fontMetrics
        canvas.drawText("+$memberCount", bx, by - (fm.ascent + fm.descent) / 2f, countPaint)

        return out
    }

    private fun drawCircularAvatar(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        radius: Float,
        photoBitmap: Bitmap?,
        fallbackInitial: String,
        density: Float
    ) {
        if (photoBitmap != null && photoBitmap.width > 0 && photoBitmap.height > 0) {
            val shader = BitmapShader(photoBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val diameter = radius * 2f
            val scale = maxOf(diameter / photoBitmap.width.toFloat(), diameter / photoBitmap.height.toFloat())
            val dx = cx - (photoBitmap.width * scale) / 2f
            val dy = cy - (photoBitmap.height * scale) / 2f
            val matrix = Matrix().apply {
                setScale(scale, scale)
                postTranslate(dx, dy)
            }
            shader.setLocalMatrix(matrix)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.shader = shader
                isFilterBitmap = true
            }
            canvas.drawCircle(cx, cy, radius, paint)
        } else {
            val gradPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    cx - radius,
                    cy - radius,
                    cx + radius,
                    cy + radius,
                    VYB_BLUE,
                    VYB_VIOLET,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(cx, cy, radius, gradPaint)
            val initialPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 16f * density
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val fm = initialPaint.fontMetrics
            canvas.drawText(fallbackInitial, cx, cy - (fm.ascent + fm.descent) / 2f, initialPaint)
        }
    }
}
