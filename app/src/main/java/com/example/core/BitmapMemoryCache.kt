package com.example.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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

    private fun dataUriCacheKey(dataUri: String, maxDim: Int, highQuality: Boolean): String =
        "uri_${maxDim}_${if (highQuality) "hq" else "std"}_${dataUri.length}_${dataUri.hashCode()}"

    private fun fileCacheKey(file: File, maxDim: Int, highQuality: Boolean): String =
        "file_${maxDim}_${if (highQuality) "hq" else "std"}_${file.absolutePath}_${file.lastModified()}_${file.length()}"

    private fun estimateBitmapKb(raw: Bitmap): Int =
        (raw.allocationByteCount / 1024).coerceAtLeast(1)

    private fun computeSafeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sampleSize = 1
        val largest = max(width, height)
        if (largest > maxDim && maxDim > 0) {
            while (largest / (sampleSize * 2) >= maxDim) {
                sampleSize *= 2
            }
        }
        return sampleSize
    }

    private fun applyFileExifOrientation(path: String, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        }.getOrDefault(bitmap)
    }

    fun getCached(dataUri: String?, maxDim: Int = 720, highQuality: Boolean = false): ImageBitmap? {
        if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image")) return null
        return cache.get(dataUriCacheKey(dataUri, maxDim, highQuality))?.bitmap
    }

    fun getCachedFile(file: File?, maxDim: Int = 1600, highQuality: Boolean = false): ImageBitmap? {
        if (file == null || !file.exists()) return null
        return cache.get(fileCacheKey(file, maxDim, highQuality))?.bitmap
    }

    suspend fun decodeDataUriCached(
        dataUri: String?,
        maxDim: Int = 720,
        highQuality: Boolean = false
    ): ImageBitmap? {
        if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image")) return null
        val key = dataUriCacheKey(dataUri, maxDim, highQuality)
        cache.get(key)?.let { return it.bitmap }

        return withContext(Dispatchers.Default) {
            cache.get(key)?.let { return@withContext it.bitmap }
            val bytes = MediaUtils.decodeBase64DataUri(dataUri) ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            val sampleSize = computeSafeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = if (highQuality) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return@withContext null
            val sizeKb = estimateBitmapKb(rawBitmap)
            val decoded = rawBitmap.asImageBitmap()
            cache.put(key, CachedEntry(decoded, sizeKb))
            decoded
        }
    }

    suspend fun decodeFileCached(
        file: File?,
        maxDim: Int = 1600,
        highQuality: Boolean = false
    ): ImageBitmap? {
        if (file == null || !file.exists()) return null
        val key = fileCacheKey(file, maxDim, highQuality)
        cache.get(key)?.let { return it.bitmap }

        return withContext(Dispatchers.Default) {
            cache.get(key)?.let { return@withContext it.bitmap }
            val path = file.absolutePath
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)

            val sampleSize = computeSafeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = if (highQuality) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            val decodedRaw = BitmapFactory.decodeFile(path, opts) ?: return@withContext null
            val rawBitmap = applyFileExifOrientation(path, decodedRaw)
            val sizeKb = estimateBitmapKb(rawBitmap)
            val decoded = rawBitmap.asImageBitmap()
            cache.put(key, CachedEntry(decoded, sizeKb))
            decoded
        }
    }

    /**
     * Immediately removes any cached in-memory bitmaps and local temporary files associated with
     * an exploded self-destructing message so the image cannot be viewed again.
     */
    fun evictAllForMedia(dataUri: String?, mediaId: String?, cacheDir: File? = null) {
        val snapshot = cache.snapshot()
        val uriHashSuffix = dataUri?.takeIf { it.isNotBlank() }?.let { "_${it.length}_${it.hashCode()}" }
        val mediaToken = mediaId?.takeIf { it.isNotBlank() }
        for (key in snapshot.keys) {
            val matchesUri = uriHashSuffix != null && key.endsWith(uriHashSuffix)
            val matchesMedia = mediaToken != null && key.contains(mediaToken)
            if (matchesUri || matchesMedia) {
                cache.remove(key)
            }
        }
        if (mediaToken != null && cacheDir != null && cacheDir.exists()) {
            cacheDir.listFiles()?.forEach { file ->
                if (file.name.contains(mediaToken)) {
                    runCatching { file.delete() }
                }
            }
        }
    }
}
