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
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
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
 */
object StickerCreatorEngine {
    const val TAG_GIF = "vyb_gif"
    const val TAG_STICKER_IMAGE = "vyb_sticker"
    const val TAG_STICKER_VIDEO_SOUND = "vyb_sticker_sound"
    const val TAG_STICKER_VIDEO_MUTED = "vyb_sticker_video"

    const val MAX_VIDEO_STICKER_DURATION_MS = 6_000L
    const val MIN_VIDEO_STICKER_DURATION_MS = 1_000L
    private const val EXPORT_TIMEOUT_MS = 15_000L
    private const val MAX_STICKER_IMAGE_BYTES = 3_500_000
    private const val MAX_STICKER_IMAGE_DIM = 512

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
     * Trims and optimizes a user-selected clip into a lightweight VYB sticker (up to 6s),
     * preserving AAC audio when [keepSound] is true, and generating a square PNG preview thumbnail.
     * Runs strictly on [Dispatchers.IO] with a bounded timeout so the UI never hangs.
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
        runCatching {
            val id = "stk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            val dir = stickersDirectory(context)
            val outputFile = File(dir, "$id.mp4")
            val previewFile = File(dir, "${id}_preview.png")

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

            val transformed = withTimeoutOrNull(EXPORT_TIMEOUT_MS) {
                exportVideoStickerClip(
                    context = context,
                    sourceUri = sourceUri,
                    outputFile = outputFile,
                    startMs = clampedStart,
                    endMs = clampedEnd,
                    keepSound = keepSound
                )
            } ?: false

            if (!transformed || !outputFile.exists() || outputFile.length() == 0L) {
                runCatching { if (outputFile.exists()) outputFile.delete() }
                val copiedBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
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

            extractVideoPreviewPng(outputFile, previewFile)

            val cleanLabel = label.trim().take(40)
            CustomStickerRecord(
                id = id,
                label = cleanLabel,
                filePath = outputFile.absolutePath,
                previewPath = previewFile.takeIf { it.exists() }?.absolutePath,
                mimeType = "video/mp4",
                isVideo = true,
                hasSound = keepSound,
                durationSec = durationSec,
                createdAtMs = System.currentTimeMillis()
            )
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
     */
    suspend fun prepareStickerUploadPayload(record: CustomStickerRecord): EncodedMediaPayload? =
        withContext(Dispatchers.IO) {
            val file = File(record.filePath)
            if (!file.exists() || file.length() == 0L) return@withContext null
            val fullBytes = file.readBytes()
            if (fullBytes.isEmpty() || fullBytes.size > MediaUtils.MAX_MEDIA_BYTES) return@withContext null

            val previewDataUri = if (record.isVideo) {
                val thumbFile = record.previewPath?.let { File(it) }?.takeIf { it.exists() }
                if (thumbFile != null) {
                    encodeSmallImageToDataUri(thumbFile.readBytes(), "image/png")
                } else {
                    null
                }
            } else {
                val direct = encodeSmallImageToDataUri(fullBytes, record.mimeType)
                direct ?: buildTransparentThumbnailDataUri(fullBytes)
            }

            EncodedMediaPayload(
                mimeType = record.mimeType,
                previewDataUri = previewDataUri,
                fullBytes = fullBytes,
                aspectRatio = 1.0,
                isVideo = record.isVideo,
                isAudio = false,
                isHd = false
            )
        }

    /**
     * Builds a compact transparent PNG data URI (<= 160k chars) for instant bubble rendering.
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

    @OptIn(UnstableApi::class)
    private suspend fun exportVideoStickerClip(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long,
        keepSound: Boolean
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

                val presentation = Presentation.createForShortSide(480)
                val editedItem = EditedMediaItem.Builder(mediaItem)
                    .setRemoveAudio(!keepSound)
                    .setEffects(Effects(emptyList(), listOf(presentation)))
                    .build()

                val encoderFactory = DefaultEncoderFactory.Builder(context)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(950_000)
                            .build()
                    )
                    .build()

                val transformer = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .setEncoderFactory(encoderFactory)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(
                            composition: androidx.media3.transformer.Composition,
                            exportResult: ExportResult
                        ) {
                            if (cont.isActive) cont.resume(true)
                        }

                        override fun onError(
                            composition: androidx.media3.transformer.Composition,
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
                transformer.start(editedItem, outputFile.absolutePath)
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(false)
            }
        }
    }

    private fun extractVideoPreviewPng(videoFile: File, outPreview: File) {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(videoFile.absolutePath)
            val frame = mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC) ?: return
            val maxSide = max(frame.width, frame.height)
            val scaled = if (maxSide > 320) {
                val ratio = 320f / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    frame,
                    (frame.width * ratio).roundToInt().coerceAtLeast(1),
                    (frame.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                )
            } else {
                frame
            }
            outPreview.outputStream().use { stream ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, stream)
            }
            if (scaled !== frame) scaled.recycle()
            frame.recycle()
        } catch (_: Exception) {
            // Preview is optional
        } finally {
            runCatching { mmr.release() }
        }
    }
}
