package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.util.LruCache
import com.example.R
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max
import kotlin.math.min

/**
 * Loads, caches, and circularly crops sender avatars (Base64 data URIs, HTTPS URLs, local URIs,
 * or Firestore `users_public` fallback) for Android system notifications. Falls back to a crisp
 * VYB gradient initials avatar so notifications never display a blank default silhouette.
 */
object NotificationAvatarLoader {
    private const val DEFAULT_AVATAR_SIZE_PX = 192
    private const val MAX_DOWNLOAD_BYTES = 2 * 1024 * 1024 // 2 MB cap
    private const val URL_CACHE_TTL_MS = 10 * 60 * 1000L

    private data class CachedUrlEntry(
        val avatarUrl: String?,
        val fetchedAtMs: Long
    )

    private val bitmapCache = object : LruCache<String, Bitmap>(32) {
        override fun sizeOf(key: String, value: Bitmap): Int = 1
    }

    private val uidAvatarUrlCache = ConcurrentHashMap<String, CachedUrlEntry>()

    fun extractInitials(displayName: String?): String {
        val clean = displayName.orEmpty().trim()
        if (clean.isBlank()) return "V"
        return clean
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { token -> token.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "V" }
    }

    suspend fun resolveAvatarUrlForSender(
        context: Context,
        initialAvatarUrl: String?,
        senderUid: String?
    ): String? {
        val trimmedInitial = initialAvatarUrl?.trim()?.takeIf { it.isNotBlank() }
        if (trimmedInitial != null) return trimmedInitial

        val uid = senderUid?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val now = System.currentTimeMillis()
        uidAvatarUrlCache[uid]?.let { cached ->
            if (now - cached.fetchedAtMs < URL_CACHE_TTL_MS) {
                return cached.avatarUrl
            }
        }

        val fetchedUrl = withContext(Dispatchers.IO) {
            withTimeoutOrNull(1_200L) {
                runCatching {
                    val appContext = context.applicationContext
                    if (StartupCrashGuard.ensureFirebaseInitialized(appContext) !is FirebaseInitStatus.Ready) {
                        return@runCatching null
                    }
                    val dbId = appContext.getString(R.string.firestore_database_id)
                    val snap = FirebaseFirestore.getInstance(dbId)
                        .collection("users_public")
                        .document(uid)
                        .get()
                        .await()
                    snap.getString("avatarUrl")?.trim()?.takeIf { it.isNotBlank() }
                }.getOrNull()
            }
        }
        uidAvatarUrlCache[uid] = CachedUrlEntry(fetchedUrl, now)
        return fetchedUrl
    }

    suspend fun loadNotificationAvatarBitmap(
        context: Context,
        avatarUrl: String?,
        displayName: String,
        senderUid: String? = null,
        sizePx: Int = DEFAULT_AVATAR_SIZE_PX
    ): Bitmap = withContext(Dispatchers.IO) {
        val resolvedUrl = resolveAvatarUrlForSender(
            context = context,
            initialAvatarUrl = avatarUrl,
            senderUid = senderUid
        )

        if (!resolvedUrl.isNullOrBlank()) {
            val cacheKey = "url_${sizePx}_${resolvedUrl.length}_${resolvedUrl.hashCode()}"
            bitmapCache.get(cacheKey)?.let { cached ->
                if (!cached.isRecycled) return@withContext cached
            }

            val decoded = runCatching {
                decodeSourceBitmap(context.applicationContext, resolvedUrl, sizePx)
            }.getOrNull()

            if (decoded != null) {
                val circular = cropToCircleBitmap(decoded, sizePx)
                if (decoded !== circular && !decoded.isRecycled) {
                    decoded.recycle()
                }
                bitmapCache.put(cacheKey, circular)
                return@withContext circular
            }
        }

        val initialsKey = "initials_${sizePx}_${extractInitials(displayName)}"
        bitmapCache.get(initialsKey)?.let { cached ->
            if (!cached.isRecycled) return@withContext cached
        }
        val fallback = createInitialsAvatarBitmap(displayName, sizePx)
        bitmapCache.put(initialsKey, fallback)
        fallback
    }

    fun isAllowedAvatarSource(
        source: String?,
        requireDnsResolution: Boolean = false
    ): Boolean {
        val clean = source?.trim().orEmpty()
        if (clean.isEmpty()) return false
        return when {
            clean.startsWith("data:image/", ignoreCase = true) -> true
            clean.startsWith("https://", ignoreCase = true) ->
                SecurityValidators.isPublicHttpsUrl(clean, requireDnsResolution = requireDnsResolution)
            else -> false
        }
    }

    private fun decodeSourceBitmap(
        @Suppress("UNUSED_PARAMETER") context: Context,
        source: String,
        targetSizePx: Int
    ): Bitmap? {
        val clean = source.trim()
        return when {
            clean.startsWith("data:image/", ignoreCase = true) -> {
                val bytes = MediaUtils.decodeBase64DataUri(clean) ?: return null
                decodeSampledBytes(bytes, targetSizePx)
            }
            clean.startsWith("https://", ignoreCase = true) -> {
                if (!SecurityValidators.isPublicHttpsUrl(clean, requireDnsResolution = true)) {
                    return null
                }
                val bytes = downloadImageBytes(clean) ?: return null
                decodeSampledBytes(bytes, targetSizePx)
            }
            // Reject file://, content://, http://, and unknown schemes from untrusted remote payloads
            else -> null
        }
    }

    private fun downloadImageBytes(urlString: String): ByteArray? {
        if (!SecurityValidators.isPublicHttpsUrl(urlString, requireDnsResolution = true)) return null
        val safeUrl = SecurityValidators.requireHttpsUrl(urlString) ?: return null
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(safeUrl)
            connection = (url.openConnection() as? HttpURLConnection) ?: return null
            connection.connectTimeout = 2_500
            connection.readTimeout = 3_000
            connection.instanceFollowRedirects = false
            connection.doInput = true
            connection.setRequestProperty("Accept", "image/*")
            val status = connection.responseCode
            if (status !in 200..299) return null
            connection.inputStream.use { input ->
                readBoundedBytes(input, MAX_DOWNLOAD_BYTES)
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buf, 0, read)
        }
        return out.toByteArray().takeIf { it.isNotEmpty() }
    }

    private fun decodeSampledBytes(bytes: ByteArray, targetSizePx: Int): Bitmap? {
        if (bytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        val maxDim = max(bounds.outWidth, bounds.outHeight)
        val reqDim = targetSizePx.coerceAtLeast(64)
        while (maxDim / (sampleSize * 2) >= reqDim) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    fun cropToCircleBitmap(source: Bitmap, sizePx: Int = DEFAULT_AVATAR_SIZE_PX): Bitmap {
        val outSize = sizePx.coerceAtLeast(48)
        val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val radius = outSize / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val srcSize = min(source.width, source.height)
        val left = (source.width - srcSize) / 2
        val top = (source.height - srcSize) / 2
        val srcRect = Rect(left, top, left + srcSize, top + srcSize)
        val dstRect = Rect(0, 0, outSize, outSize)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }

    fun createInitialsAvatarBitmap(
        displayName: String?,
        sizePx: Int = DEFAULT_AVATAR_SIZE_PX
    ): Bitmap {
        val outSize = sizePx.coerceAtLeast(48)
        val output = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val radius = outSize / 2f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                outSize.toFloat(),
                outSize.toFloat(),
                intArrayOf(
                    Color.parseColor("#EC4899"),
                    Color.parseColor("#A855F7"),
                    Color.parseColor("#6366F1")
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val initials = extractInitials(displayName)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = outSize * (if (initials.length == 1) 0.44f else 0.37f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fontMetrics = textPaint.fontMetrics
        val baseline = radius - (fontMetrics.ascent + fontMetrics.descent) / 2f
        canvas.drawText(initials, radius, baseline, textPaint)
        return output
    }
}
