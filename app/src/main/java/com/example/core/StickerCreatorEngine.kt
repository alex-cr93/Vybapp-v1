package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Local studio engine for creating custom VYB stickers from videos (with optional sound)
 * and transparent images (PNG / WebP / GIF), plus preparing payloads for Firestore chunked upload.
 *
 * Video stickers are transcoded to universal 8-bit SDR H.264 MP4 + AAC with encoder fallback so
 * clips recorded on modern HDR/HEVC phones play reliably on every Android device.
 */
object StickerCreatorEngine {
    const val TAG_GIF = "vyb_gif"
    const val TAG_STICKER_IMAGE = "vyb_sticker"
    const val TAG_STICKER_VIDEO_SOUND = "vyb_sticker_sound"
    const val TAG_STICKER_VIDEO_MUTED = "vyb_sticker_video"

    const val MAX_VIDEO_STICKER_DURATION_MS = 6_000L
    const val MIN_VIDEO_STICKER_DURATION_MS = 1_000L
    private const val PRIMARY_EXPORT_TIMEOUT_MS = 22_000L
    private const val FALLBACK_EXPORT_TIMEOUT_MS = 22_000L
    private const val MAX_STICKER_IMAGE_BYTES = 3_500_000
    private const val MAX_STICKER_IMAGE_DIM = 512
    private const val VIDEO_PREVIEW_MAX_DIM = 320

    fun stickersDirectory(context: Context): File =
        File(context.filesDir, "vyb_stickers").apply { mkdirs() }

    /**
     * Normalizes optional custom sticker labels while stripping legacy generic placeholder text.
     */
    fun displayLabelOrNull(rawLabel: String?): String? {
        val trimmed = rawLabel?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase(Locale.ROOT)
        if (lower == "sticker de video" || lower == "mi sticker" || lower == "sticker") {
            return null
        }
        return trimmed
    }

    /**
     * Trims and transcodes a user-selected clip into a universal 8-bit SDR H.264/AAC MP4 sticker
     * (up to 6s), preserving AAC audio when [keepSound] is true, and generating a compact JPEG
     * preview thumbnail that renders reliably on every Android device.
     * Runs strictly on [Dispatchers.IO] with bounded timeouts so the UI never hangs.
     */
    @OptIn(UnstableApi::class)
    suspend fun createVideoSticker(
        context: Context,
        sourceUri: Uri,
        label: String,
        startMs: Long,
        endMs: Long,
        keepSound: Boolean
    ): Result<CustomStickerRecord> = withContext(Dispatchers.IO) {
        var tempInputFile: File? = null
        try {
            val id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val dir = stickersDirectory(context)
            val outputFile = File(dir, "$id.mp4")
            val previewFile = File(dir, "${id}_preview.jpg")

            val totalDurationMs = MediaUtils.readVideoDurationMs(context, sourceUri)
            val clampedStart = startMs.coerceAtLeast(0L)
            val rawEnd = if (endMs > clampedStart) endMs else clampedStart + MAX_VIDEO_STICKER_DURATION_MS
            val maxAllowedEnd = if (totalDurationMs > 0L) {
                minOf(totalDurationMs, clampedStart + MAX_VIDEO_STICKER_DURATION_MS)
            } else {
                clampedStart + MAX_VIDEO_STICKER_DURATION_MS
            }
            val clampedEnd = rawEnd.coerceIn(
                (clampedStart + MIN_VIDEO_STICKER_DURATION_MS).coerceAtMost(
                    maxAllowedEnd.coerceAtLeast(MIN_VIDEO_STICKER_DURATION_MS)
                ),
                maxAllowedEnd.coerceAtLeast(clampedStart + MIN_VIDEO_STICKER_DURATION_MS)
            )
            val durationSec = ((clampedEnd - clampedStart).coerceAtLeast(1_000L) / 1000.0)
                .roundToInt()
                .coerceIn(1, 6)

            // Pass 1: 480p universal SDR H.264 + OpenGL HDR->SDR tone mapping (handles Samsung/Pixel HDR10+ & HEVC)
            var transformed = withTimeoutOrNull(PRIMARY_EXPORT_TIMEOUT_MS) {
                exportVideoStickerClip(
                    context = context,
                    sourceUri = sourceUri,
                    outputFile = outputFile,
                    startMs = clampedStart,
                    endMs = clampedEnd,
                    keepSound = keepSound,
                    shortSidePx = 480,
                    targetBitrate = 800_000,
                    hdrMode = Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL
                )
            } ?: false

            // Pass 2: Copy URI to local temp file (fixes non-seekable OEM Photo Picker FDs) and retry at 360p SDR
            if (!transformed || !outputFile.exists() || outputFile.length() == 0L) {
                runCatching { if (outputFile.exists()) outputFile.delete() }
                tempInputFile = copyUriToLocalTempVideo(context, sourceUri)
                val fallbackUri = tempInputFile?.let { Uri.fromFile(it) } ?: sourceUri
                transformed = withTimeoutOrNull(FALLBACK_EXPORT_TIMEOUT_MS) {
                    exportVideoStickerClip(
                        context = context,
                        sourceUri = fallbackUri,
                        outputFile = outputFile,
                        startMs = clampedStart,
                        endMs = clampedEnd,
                        keepSound = keepSound,
                        shortSidePx = 360,
                        targetBitrate = 520_000,
                        hdrMode = Composition.HDR_MODE_EXPERIMENTAL_FORCE_INTERPRET_HDR_AS_SDR
                    )
                } ?: false

                // Pass 3: Minimal compatibility pass without forced presentation/bitrate for legacy encoders
                if (!transformed || !outputFile.exists() || outputFile.length() == 0L) {
                    runCatching { if (outputFile.exists()) outputFile.delete() }
                    transformed = withTimeoutOrNull(FALLBACK_EXPORT_TIMEOUT_MS) {
                        exportVideoStickerClip(
                            context = context,
                            sourceUri = fallbackUri,
                            outputFile = outputFile,
                            startMs = clampedStart,
                            endMs = clampedEnd,
                            keepSound = keepSound,
                            shortSidePx = null,
                            targetBitrate = null,
                            hdrMode = Composition.HDR_MODE_EXPERIMENTAL_FORCE_INTERPRET_HDR_AS_SDR
                        )
                    } ?: false
                }
            }

            // Final fallback: only copy original bytes if all transcode passes failed and file fits within limit
            if (!transformed || !outputFile.exists() || outputFile.length() == 0L) {
                runCatching { if (outputFile.exists()) outputFile.delete() }
                val copiedBytes = tempInputFile?.takeIf { it.exists() && it.length() > 0L }?.readBytes()
                    ?: context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("No se pudo leer el archivo seleccionado.")
                if (copiedBytes.isEmpty()) {
                    throw IllegalStateException("El archivo seleccionado está vacío.")
                }
                if (copiedBytes.size > MediaUtils.MAX_MEDIA_BYTES) {
                    throw IllegalStateException("El clip es demasiado grande para guardarlo como sticker.")
                }
                outputFile.writeBytes(copiedBytes)
            }

            if (outputFile.length() > MediaUtils.MAX_MEDIA_BYTES) {
                runCatching { outputFile.delete() }
                throw IllegalStateException("El sticker resultante supera el límite permitido.")
            }

            val savedPreview = extractVideoPreviewImage(outputFile, previewFile)
                ?: extractVideoPreviewFromUri(context, sourceUri, previewFile, atTimeMs = clampedStart + 250L)

            val cleanLabel = label.trim().take(40)
            Result.success(
                CustomStickerRecord(
                    id = id,
                    label = cleanLabel,
                    filePath = outputFile.absolutePath,
                    previewPath = savedPreview?.takeIf { it.exists() && it.length() > 0L }?.absolutePath,
                    mimeType = "video/mp4",
                    isVideo = true,
                    hasSound = keepSound,
                    durationSec = durationSec,
                    createdAtMs = System.currentTimeMillis()
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { tempInputFile?.delete() }
        }
    }

    /**
     * Imports a user-selected image (PNG / WebP / GIF / JPEG) as a custom VYB sticker,
     * preserving transparency for PNG/WebP and animation frames for GIF/WebP.
     */
    suspend fun createImageSticker(
        context: Context,
        sourceUri: Uri,
        label: String
    ): Result<CustomStickerRecord> = withContext(Dispatchers.IO) {
        runCatching {
            val id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val dir = stickersDirectory(context)

            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: throw IllegalStateException("No se pudo leer la imagen seleccionada.")
            if (rawBytes.isEmpty()) throw IllegalStateException("El archivo de imagen está vacío.")

            val detectedMime = MediaUtils.inferMimeFromSignature(rawBytes)
                ?: context.contentResolver.getType(sourceUri)?.lowercase(Locale.ROOT)
                ?: "image/png"

            val isAnimatedContainer = detectedMime == "image/webp" || detectedMime == "image/gif"
            val outputMime: String
            val outputExt: String
            val finalBytes: ByteArray

            if (isAnimatedContainer && rawBytes.size <= MAX_STICKER_IMAGE_BYTES) {
                outputMime = detectedMime
                outputExt = if (detectedMime == "image/gif") "gif" else "webp"
                finalBytes = rawBytes
            } else {
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
                    ?: throw IllegalStateException("Formato de imagen no compatible.")
                val maxSide = max(decoded.width, decoded.height)
                val scaled = if (maxSide > MAX_STICKER_IMAGE_DIM) {
                    val ratio = MAX_STICKER_IMAGE_DIM.toFloat() / maxSide.toFloat()
                    val w = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                    val h = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, w, h, true).also {
                        if (it !== decoded) decoded.recycle()
                    }
                } else {
                    decoded
                }
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.PNG, 100, baos)
                scaled.recycle()
                outputMime = "image/png"
                outputExt = "png"
                finalBytes = baos.toByteArray()
            }

            val outputFile = File(dir, "$id.$outputExt")
            outputFile.writeBytes(finalBytes)

            val cleanLabel = label.trim().take(40)
            CustomStickerRecord(
                id = id,
                label = cleanLabel,
                filePath = outputFile.absolutePath,
                previewPath = outputFile.absolutePath,
                mimeType = outputMime,
                isVideo = false,
                hasSound = false,
                durationSec = 1,
                createdAtMs = System.currentTimeMillis()
            )
        }
    }

    /**
     * Converts a local [CustomStickerRecord] into an [EncodedMediaPayload] ready to upload
     * through VYB's existing `vybmedia_files` pipeline.
     * Guarantees a compact preview data URI for video stickers so every receiver displays an
     * instant poster frame while the clip loads or if hardware decoding falls back.
     */
    suspend fun prepareStickerUploadPayload(record: CustomStickerRecord): EncodedMediaPayload? =
        withContext(Dispatchers.IO) {
            val file = File(record.filePath)
            if (!file.exists() || file.length() == 0L) return@withContext null
            val fullBytes = file.readBytes()
            if (fullBytes.isEmpty() || fullBytes.size > MediaUtils.MAX_MEDIA_BYTES) return@withContext null

            val previewDataUri = if (record.isVideo) {
                buildVideoPreviewDataUri(record = record, videoFile = file)
            } else {
                val direct = encodeSmallImageToDataUri(fullBytes, record.mimeType)
                direct ?: buildTransparentThumbnailDataUri(fullBytes)
            }

            EncodedMediaPayload(
                mimeType = if (record.isVideo) "video/mp4" else record.mimeType,
                previewDataUri = previewDataUri,
                fullBytes = fullBytes,
                aspectRatio = 1.0,
                isVideo = record.isVideo,
                isAudio = false,
                isHd = false
            )
        }

    /**
     * Builds a guaranteed compact JPEG preview data URI for a video sticker (using existing
     * preview file when valid, re-encoding oversized PNGs to JPEG, or extracting a frame directly
     * from [videoFile] if the preview file is missing).
     */
    internal fun buildVideoPreviewDataUri(record: CustomStickerRecord, videoFile: File): String? {
        val thumbFile = record.previewPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
        if (thumbFile != null) {
            val thumbBytes = runCatching { thumbFile.readBytes() }.getOrNull()
            if (thumbBytes != null && thumbBytes.isNotEmpty()) {
                val detectedMime = MediaUtils.inferMimeFromSignature(thumbBytes) ?: "image/jpeg"
                val direct = encodeSmallImageToDataUri(thumbBytes, detectedMime)
                if (direct != null) return direct
                val reencoded = compressImageBytesToCompactJpegDataUri(thumbBytes)
                if (reencoded != null) return reencoded
            }
        }
        return extractVideoPreviewDataUri(videoFile)
    }

    /**
     * Re-encodes any image bytes (e.g., an oversized legacy PNG preview) into a compact JPEG
     * data URI guaranteed to fit well under [MediaUtils.MAX_PREVIEW_DATA_URI_CHARS].
     */
    fun compressImageBytesToCompactJpegDataUri(sourceBytes: ByteArray, maxDim: Int = 280): String? {
        if (sourceBytes.isEmpty()) return null
        val bmp = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size) ?: return null
        return try {
            encodeBitmapToCompactJpegDataUri(bmp, maxDim = maxDim)
        } finally {
            bmp.recycle()
        }
    }

    fun extractVideoPreviewDataUri(videoFile: File): String? {
        if (!videoFile.exists() || videoFile.length() == 0L) return null
        val frame = extractVideoFrameBitmap(videoFile) ?: return null
        return try {
            encodeBitmapToCompactJpegDataUri(frame, maxDim = 280)
        } finally {
            frame.recycle()
        }
    }

    fun extractVideoPreviewDataUriFromUri(context: Context, uri: Uri): String? {
        val frame = extractVideoFrameBitmapFromUri(context, uri, atTimeMs = 250L) ?: return null
        return try {
            encodeBitmapToCompactJpegDataUri(frame, maxDim = 280)
        } finally {
            frame.recycle()
        }
    }

    /**
     * Lazily generates and caches a JPEG poster thumbnail next to a local video sticker file
     * (useful for legacy stickers or gallery tiles whose preview file is missing).
     */
    suspend fun ensureLocalVideoPreviewFile(videoFile: File): File? = withContext(Dispatchers.IO) {
        if (!videoFile.exists() || videoFile.length() == 0L) return@withContext null
        val parent = videoFile.parentFile ?: return@withContext null
        val baseName = videoFile.nameWithoutExtension
        val cachedJpg = File(parent, "${baseName}_preview.jpg")
        if (cachedJpg.exists() && cachedJpg.length() > 0L) return@withContext cachedJpg
        extractVideoPreviewImage(videoFile, cachedJpg)
    }

    /**
     * Builds a compact transparent PNG data URI (<= 180k chars) for instant bubble rendering.
     */
    fun buildTransparentThumbnailDataUri(sourceBytes: ByteArray): String? {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val bmp = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, opts) ?: return null
        return try {
            val maxDim = 256
            val maxSide = max(bmp.width, bmp.height)
            val scaled = if (maxSide > maxDim) {
                val ratio = maxDim.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    bmp,
                    (bmp.width * ratio).roundToInt().coerceAtLeast(1),
                    (bmp.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                bmp
            }
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.PNG, 90, baos)
            if (scaled !== bmp) scaled.recycle()
            encodeSmallImageToDataUri(baos.toByteArray(), "image/png")
        } finally {
            bmp.recycle()
        }
    }

    fun encodeSmallImageToDataUri(bytes: ByteArray, mimeType: String): String? {
        if (bytes.isEmpty()) return null
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val uri = "data:$mimeType;base64,$encoded"
        return if (uri.length <= MediaUtils.MAX_PREVIEW_DATA_URI_CHARS) uri else null
    }

    fun deleteStickerFiles(record: CustomStickerRecord) {
        runCatching { File(record.filePath).delete() }
        record.previewPath?.let { path ->
            if (path != record.filePath) runCatching { File(path).delete() }
        }
    }

    private fun copyUriToLocalTempVideo(context: Context, uri: Uri): File? {
        val dir = File(context.cacheDir, "sticker_work").apply { mkdirs() }
        val target = File(dir, "stk_in_${UUID.randomUUID().toString().take(10)}.mp4")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: return null
            if (target.length() > 0L) target else {
                runCatching { target.delete() }
                null
            }
        } catch (_: Throwable) {
            runCatching { target.delete() }
            null
        }
    }

    @OptIn(UnstableApi::class)
    private suspend fun exportVideoStickerClip(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long,
        keepSound: Boolean,
        shortSidePx: Int?,
        targetBitrate: Int?,
        hdrMode: Int
    ): Boolean = suspendCancellableCoroutine { cont ->
        val mainHandler = Handler(Looper.getMainLooper())
        mainHandler.post {
            try {
                if (outputFile.exists()) outputFile.delete()
                val mediaItem = MediaItem.Builder()
                    .setUri(sourceUri)
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(startMs)
                            .setEndPositionMs(endMs)
                            .build()
                    )
                    .build()

                val videoEffects = if (shortSidePx != null) {
                    listOf(Presentation.createForShortSide(shortSidePx))
                } else {
                    emptyList()
                }
                val editedItem = EditedMediaItem.Builder(mediaItem)
                    .setRemoveAudio(!keepSound)
                    .setEffects(Effects(emptyList(), videoEffects))
                    .build()

                val sequence = EditedMediaItemSequence.Builder(editedItem).build()
                val composition = Composition.Builder(sequence)
                    .setHdrMode(hdrMode)
                    .build()

                val encoderFactoryBuilder = DefaultEncoderFactory.Builder(context.applicationContext)
                    .setEnableFallback(true)
                if (targetBitrate != null) {
                    encoderFactoryBuilder.setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(targetBitrate)
                            .build()
                    )
                }

                val transformer = Transformer.Builder(context.applicationContext)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactoryBuilder.build())
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(
                            composition: Composition,
                            exportResult: ExportResult
                        ) {
                            if (cont.isActive) cont.resume(true)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (cont.isActive) cont.resume(false)
                        }
                    })
                    .build()

                cont.invokeOnCancellation {
                    mainHandler.post { runCatching { transformer.cancel() } }
                }
                transformer.start(composition, outputFile.absolutePath)
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    private fun encodeBitmapToCompactJpegDataUri(bitmap: Bitmap, maxDim: Int): String? {
        val scaled = scaleBitmapIfNeeded(bitmap, maxDim)
        return try {
            val out = ByteArrayOutputStream()
            var quality = 82
            while (quality >= 40) {
                out.reset()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                val uri = encodeSmallImageToDataUri(out.toByteArray(), "image/jpeg")
                if (uri != null) return uri
                quality -= 14
            }
            null
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
    }

    private fun scaleBitmapIfNeeded(frame: Bitmap, maxDim: Int): Bitmap {
        val maxSide = max(frame.width, frame.height)
        if (maxSide <= maxDim || frame.width <= 0 || frame.height <= 0) return frame
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        return Bitmap.createScaledBitmap(
            frame,
            (frame.width * ratio).roundToInt().coerceAtLeast(1),
            (frame.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun extractVideoFrameBitmap(videoFile: File): Bitmap? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(videoFile.absolutePath)
            mmr.getFrameAtTime(300_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L)
                ?: mmr.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun extractVideoFrameBitmapFromUri(
        context: Context,
        uri: Uri,
        atTimeMs: Long
    ): Bitmap? {
        val mmr = MediaMetadataRetriever()
        return try {
            mmr.setDataSource(context, uri)
            val targetUs = atTimeMs.coerceAtLeast(0L) * 1_000L
            mmr.getFrameAtTime(targetUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L)
                ?: mmr.frameAtTime
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    }

    private fun extractVideoPreviewImage(videoFile: File, outPreview: File): File? {
        val frame = extractVideoFrameBitmap(videoFile) ?: return null
        val scaled = scaleBitmapIfNeeded(frame, VIDEO_PREVIEW_MAX_DIM)
        return try {
            val tmp = File(outPreview.parentFile, "${outPreview.name}.tmp")
            tmp.outputStream().use { stream ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 84, stream)
            }
            if (tmp.exists() && tmp.length() > 0L) {
                if (outPreview.exists()) outPreview.delete()
                if (!tmp.renameTo(outPreview)) {
                    tmp.copyTo(outPreview, overwrite = true)
                    tmp.delete()
                }
                outPreview
            } else {
                runCatching { tmp.delete() }
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            if (scaled !== frame) scaled.recycle()
            frame.recycle()
        }
    }

    private fun extractVideoPreviewFromUri(
        context: Context,
        sourceUri: Uri,
        outPreview: File,
        atTimeMs: Long
    ): File? {
        val frame = extractVideoFrameBitmapFromUri(context, sourceUri, atTimeMs) ?: return null
        val scaled = scaleBitmapIfNeeded(frame, VIDEO_PREVIEW_MAX_DIM)
        return try {
            val tmp = File(outPreview.parentFile, "${outPreview.name}.tmp")
            tmp.outputStream().use { stream ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 84, stream)
            }
            if (tmp.exists() && tmp.length() > 0L) {
                if (outPreview.exists()) outPreview.delete()
                if (!tmp.renameTo(outPreview)) {
                    tmp.copyTo(outPreview, overwrite = true)
                    tmp.delete()
                }
                outPreview
            } else {
                runCatching { tmp.delete() }
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            if (scaled !== frame) scaled.recycle()
            frame.recycle()
        }
    }
}
