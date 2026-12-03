package com.example.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * Thread-safe byte-weighted in-memory LRU cache and background decoder for inline Base64 data URIs
 * and local media files. Prevents main-thread frame drops and GC churn while scrolling posts,
 * stories, receipts, and chats at 60/120fps.
 */
object BitmapMemoryCache {
    private val maxCacheKb: Int = run {
        val maxMemKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        (maxMemKb / 8).coerceIn(8 * 1024, 48 * 1024)
    }

    private data class CachedEntry(
        val bitmap: ImageBitmap,
        val sizeKb: Int
    )

    private val cache = object : LruCache<String, CachedEntry>(maxCacheKb) {
        override fun sizeOf(key: String, value: CachedEntry): Int = value.sizeKb.coerceAtLeast(1)
    }

    private fun dataUriCacheKey(dataUri: String, maxDim: Int): String =
        "uri_${maxDim}_${dataUri.length}_${dataUri.hashCode()}"

    private fun fileCacheKey(file: File, maxDim: Int): String =
        "file_${maxDim}_${file.absolutePath}_${file.lastModified()}_${file.length()}"

    private fun estimateBitmapKb(raw: Bitmap): Int =
        (raw.allocationByteCount / 1024).coerceAtLeast(1)

    fun getCached(dataUri: String?, maxDim: Int = 720): ImageBitmap? {
        if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image")) return null
        return cache.get(dataUriCacheKey(dataUri, maxDim))?.bitmap
    }

    fun getCachedFile(file: File?, maxDim: Int = 1600): ImageBitmap? {
        if (file == null || !file.exists()) return null
        return cache.get(fileCacheKey(file, maxDim))?.bitmap
    }

    suspend fun decodeDataUriCached(dataUri: String?, maxDim: Int = 720): ImageBitmap? {
        if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image")) return null
        val key = dataUriCacheKey(dataUri, maxDim)
        cache.get(key)?.let { return it.bitmap }

        return withContext(Dispatchers.Default) {
            cache.get(key)?.let { return@withContext it.bitmap }
            val bytes = MediaUtils.decodeBase64DataUri(dataUri) ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            if (largest > maxDim && maxDim > 0) {
                while (largest / sampleSize > maxDim) {
                    sampleSize *= 2
                }
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@withContext null
            val sizeKb = estimateBitmapKb(rawBitmap)
            val decoded = rawBitmap.asImageBitmap()
            cache.put(key, CachedEntry(decoded, sizeKb))
            decoded
        }
    }

    suspend fun decodeFileCached(file: File?, maxDim: Int = 1600): ImageBitmap? {
        if (file == null || !file.exists()) return null
        val key = fileCacheKey(file, maxDim)
        cache.get(key)?.let { return it.bitmap }

        return withContext(Dispatchers.Default) {
            cache.get(key)?.let { return@withContext it.bitmap }
            val path = file.absolutePath
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)

            var sampleSize = 1
            val largest = max(bounds.outWidth, bounds.outHeight)
            if (largest > maxDim && maxDim > 0) {
                while (largest / sampleSize > maxDim) {
                    sampleSize *= 2
                }
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val rawBitmap = BitmapFactory.decodeFile(path, opts) ?: return@withContext null
            val sizeKb = estimateBitmapKb(rawBitmap)
            val decoded = rawBitmap.asImageBitmap()
            cache.put(key, CachedEntry(decoded, sizeKb))
            decoded
        }
    }
}
