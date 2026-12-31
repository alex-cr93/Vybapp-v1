package com.example.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.max

/**
 * Thread-safe byte-weighted in-memory LRU cache and deduplicated background decoder for inline
 * Base64 data URIs and local media files. Prevents main-thread frame drops, duplicate decodes,
 * and GC churn while scrolling posts, stories, receipts, and media-heavy chats at 60/120fps.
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

    // Deduplicates concurrent decode requests for the exact same key during fast LazyColumn flings.
    private val inFlightDecodes = ConcurrentHashMap<String, Deferred<ImageBitmap?>>()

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

    private suspend fun decodeDeduped(
        key: String,
        decodeBlock: () -> CachedEntry?
    ): ImageBitmap? {
        cache.get(key)?.let { return it.bitmap }
        val newDeferred = CompletableDeferred<ImageBitmap?>()
        val existing = inFlightDecodes.putIfAbsent(key, newDeferred)
        if (existing != null) {
            return existing.await()
        }
        return try {
            val result = withContext(Dispatchers.Default) {
                cache.get(key)?.let { return@withContext it.bitmap }
                val entry = decodeBlock() ?: return@withContext null
                cache.put(key, entry)
                entry.bitmap
            }
            newDeferred.complete(result)
            result
        } catch (t: Throwable) {
            newDeferred.complete(null)
            throw t
        } finally {
            inFlightDecodes.remove(key, newDeferred)
        }
    }

    suspend fun decodeDataUriCached(
        dataUri: String?,
        maxDim: Int = 720,
        highQuality: Boolean = false
    ): ImageBitmap? {
        if (dataUri.isNullOrBlank() || !dataUri.startsWith("data:image")) return null
        val key = dataUriCacheKey(dataUri, maxDim, highQuality)
        return decodeDeduped(key) {
            val bytes = MediaUtils.decodeBase64DataUri(dataUri) ?: return@decodeDeduped null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

            val sampleSize = computeSafeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = if (highQuality) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            val rawBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                ?: return@decodeDeduped null
            val sizeKb = estimateBitmapKb(rawBitmap)
            CachedEntry(rawBitmap.asImageBitmap(), sizeKb)
        }
    }

    suspend fun decodeFileCached(
        file: File?,
        maxDim: Int = 1600,
        highQuality: Boolean = false
    ): ImageBitmap? {
        if (file == null || !file.exists()) return null
        val key = fileCacheKey(file, maxDim, highQuality)
        return decodeDeduped(key) {
            val path = file.absolutePath
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)

            val sampleSize = computeSafeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = if (highQuality) Bitmap.Config.ARGB_8888 else Bitmap.Config.RGB_565
            }
            val decodedRaw = BitmapFactory.decodeFile(path, opts) ?: return@decodeDeduped null
            val rawBitmap = applyFileExifOrientation(path, decodedRaw)
            val sizeKb = estimateBitmapKb(rawBitmap)
            CachedEntry(rawBitmap.asImageBitmap(), sizeKb)
        }
    }

    /**
     * Warms the in-memory thumbnail cache for recent chat media previews in the background
     * so opening and scrolling media-rich conversations is instant.
     */
    suspend fun prefetchDataUris(
        dataUris: List<String>,
        maxDim: Int = 720,
        maxCount: Int = 8
    ) {
        if (dataUris.isEmpty()) return
        withContext(Dispatchers.Default) {
            dataUris
                .asSequence()
                .filter { it.startsWith("data:image") }
                .distinct()
                .take(maxCount.coerceAtLeast(0))
                .forEach { uri ->
                    if (getCached(uri, maxDim = maxDim) == null) {
                        runCatching { decodeDataUriCached(uri, maxDim = maxDim, highQuality = false) }
                    }
                }
        }
    }

    /**
     * Keeps downloaded temporary media files (`vyb_media_*`) bounded using LRU eviction by
     * `lastModified` so heavy photo/video/audio chats never bloat device storage.
     */
    fun trimDiskMediaCache(
        cacheDir: File?,
        maxBytes: Long = 80L * 1024L * 1024L
    ): Int {
        if (cacheDir == null || !cacheDir.exists() || maxBytes <= 0L) return 0
        val mediaFiles = cacheDir.listFiles()
            ?.filter { it.isFile && it.name.startsWith("vyb_media_") }
            ?: return 0
        var totalBytes = mediaFiles.sumOf { it.length() }
        if (totalBytes <= maxBytes) return 0

        var deletedCount = 0
        mediaFiles.sortedBy { it.lastModified() }.forEach { file ->
            if (totalBytes <= maxBytes) return@forEach
            val size = file.length()
            if (runCatching { file.delete() }.getOrDefault(false)) {
                totalBytes -= size
                deletedCount++
            }
        }
        return deletedCount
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

    /**
     * Trims the in-memory bitmap LRU cache to a fraction of its maximum budget under OS memory pressure.
     */
    fun trimMemory(keepRatio: Float) {
        val ratio = keepRatio.coerceIn(0f, 1f)
        if (ratio <= 0f) {
            cache.evictAll()
        } else {
            val targetKb = (maxCacheKb * ratio).toInt().coerceAtLeast(1)
            cache.trimToSize(targetKb)
        }
    }

    /**
     * Evicts all in-memory decoded bitmaps when the app is backgrounded under memory pressure.
     */
    fun clearMemory() {
        cache.evictAll()
    }
}
