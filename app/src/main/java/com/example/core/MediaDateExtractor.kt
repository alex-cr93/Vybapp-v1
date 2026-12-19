package com.example.core

import android.content.Context
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.example.data.model.SpectrumTimelineLogic
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts capture / creation dates from user-selected photos and videos using only the
 * Photo Picker [Uri] (no broad storage permissions required).
 */
object MediaDateExtractor {

    enum class Source {
        EXIF,
        VIDEO_METADATA,
        MEDIA_STORE
    }

    data class ExtractedMediaDate(
        val year: Int,
        val month: Int,
        val day: Int,
        val source: Source
    )

    private val EXIF_DATE_REGEX = Regex("""^(\d{4})[:\-](\d{2})[:\-](\d{2})""")

    private val VIDEO_UTC_PATTERNS = listOf(
        "yyyyMMdd'T'HHmmss.SSS'Z'",
        "yyyyMMdd'T'HHmmss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )

    private val VIDEO_OFFSET_PATTERNS = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
        "yyyy-MM-dd'T'HH:mm:ssZ"
    )

    private val VIDEO_LOCAL_PATTERNS = listOf(
        "yyyyMMdd'T'HHmmss.SSS",
        "yyyyMMdd'T'HHmmss",
        "yyyy-MM-dd'T'HH:mm:ss.SSS",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd HH:mm:ss",
        "yyyy:MM:dd HH:mm:ss",
        "yyyy-MM-dd"
    )

    /**
     * Reads capture date metadata from a Photo Picker [Uri] off the main thread.
     * - Photos: EXIF DateTimeOriginal -> DateTimeDigitized -> DateTime -> ContentResolver fallback
     * - Videos: MediaMetadataRetriever METADATA_KEY_DATE -> ContentResolver fallback
     */
    suspend fun extractCaptureDate(
        context: Context,
        uri: Uri,
        isVideo: Boolean
    ): ExtractedMediaDate? = withContext(Dispatchers.IO) {
        if (!isVideo) {
            extractPhotoExifDate(context, uri)?.let { return@withContext it }
        } else {
            extractVideoMetadataDate(context, uri)?.let { return@withContext it }
        }
        extractContentResolverDate(context, uri)
    }

    private fun extractPhotoExifDate(context: Context, uri: Uri): ExtractedMediaDate? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val candidates = listOf(
                    exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
                    exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
                    exif.getAttribute(ExifInterface.TAG_DATETIME)
                )
                candidates.firstNotNullOfOrNull { raw ->
                    parseExifDate(raw)?.let { (y, m, d) ->
                        ExtractedMediaDate(y, m, d, Source.EXIF)
                    }
                }
            }
        }.getOrNull()
    }

    private fun extractVideoMetadataDate(context: Context, uri: Uri): ExtractedMediaDate? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val rawDate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)
            parseVideoMetadataDate(rawDate)?.let { (y, m, d) ->
                ExtractedMediaDate(y, m, d, Source.VIDEO_METADATA)
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractContentResolverDate(context: Context, uri: Uri): ExtractedMediaDate? {
        val projections = listOf(
            arrayOf(
                MediaStore.MediaColumns.DATE_TAKEN,
                MediaStore.MediaColumns.DATE_MODIFIED,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null
        )
        for (projection in projections) {
            val found = runCatching {
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null

                    val dateTakenIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_TAKEN)
                    if (dateTakenIdx >= 0 && !cursor.isNull(dateTakenIdx)) {
                        val millis = normalizeEpochMillis(cursor.getLong(dateTakenIdx))
                        timestampMillisToDate(millis)?.let { (y, m, d) ->
                            return@use ExtractedMediaDate(y, m, d, Source.MEDIA_STORE)
                        }
                    }

                    val dateModifiedIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    if (dateModifiedIdx >= 0 && !cursor.isNull(dateModifiedIdx)) {
                        val millis = normalizeEpochMillis(cursor.getLong(dateModifiedIdx))
                        timestampMillisToDate(millis)?.let { (y, m, d) ->
                            return@use ExtractedMediaDate(y, m, d, Source.MEDIA_STORE)
                        }
                    }

                    val docModifiedIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                    if (docModifiedIdx >= 0 && !cursor.isNull(docModifiedIdx)) {
                        val millis = normalizeEpochMillis(cursor.getLong(docModifiedIdx))
                        timestampMillisToDate(millis)?.let { (y, m, d) ->
                            return@use ExtractedMediaDate(y, m, d, Source.MEDIA_STORE)
                        }
                    }
                    null
                }
            }.getOrNull()
            if (found != null) return found
        }
        return null
    }

    /**
     * Parses EXIF date strings such as `2021:08:14 19:32:05` or `2021-08-14`.
     * Pure and deterministic for JVM unit tests.
     */
    fun parseExifDate(raw: String?): Triple<Int, Int, Int>? {
        val trimmed = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val match = EXIF_DATE_REGEX.find(trimmed) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        return validateDate(year, month, day)
    }

    /**
     * Parses video creation date metadata (e.g. `20230519T221530.000Z`, ISO-8601 with offset, or local timestamp)
     * and converts UTC/offset timestamps into [outputTimeZone].
     */
    fun parseVideoMetadataDate(
        raw: String?,
        outputTimeZone: TimeZone = TimeZone.getDefault()
    ): Triple<Int, Int, Int>? {
        val trimmed = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        // Reject common MP4 zero/epoch placeholder strings like "19040101T000000.000Z"
        if (trimmed.startsWith("1904") || trimmed.startsWith("0000")) return null

        for (pattern in VIDEO_UTC_PATTERNS) {
            parseWithPattern(trimmed, pattern, TimeZone.getTimeZone("UTC"))?.let { parsedDate ->
                return dateToTriple(parsedDate, outputTimeZone)
            }
        }
        for (pattern in VIDEO_OFFSET_PATTERNS) {
            parseWithPattern(trimmed, pattern, outputTimeZone)?.let { parsedDate ->
                return dateToTriple(parsedDate, outputTimeZone)
            }
        }
        for (pattern in VIDEO_LOCAL_PATTERNS) {
            parseWithPattern(trimmed, pattern, outputTimeZone)?.let { parsedDate ->
                return dateToTriple(parsedDate, outputTimeZone)
            }
        }
        return parseExifDate(trimmed)
    }

    /**
     * Converts epoch milliseconds into a validated (year, month, day) triple.
     * Rejects non-positive values and years outside [SpectrumTimelineLogic.MIN_YEAR]..[SpectrumTimelineLogic.MAX_YEAR].
     */
    fun timestampMillisToDate(
        millis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Triple<Int, Int, Int>? {
        if (millis <= 0L) return null
        return dateToTriple(Date(millis), timeZone)
    }

    /**
     * Normalizes Unix timestamps that may be in seconds (e.g. MediaStore DATE_MODIFIED)
     * or milliseconds (e.g. MediaStore DATE_TAKEN).
     */
    internal fun normalizeEpochMillis(rawValue: Long): Long {
        if (rawValue <= 0L) return 0L
        return if (rawValue < 100_000_000_000L) rawValue * 1000L else rawValue
    }

    private fun parseWithPattern(raw: String, pattern: String, parseTimeZone: TimeZone): Date? {
        return runCatching {
            val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                timeZone = parseTimeZone
            }
            fmt.parse(raw)
        }.getOrNull()
    }

    private fun dateToTriple(date: Date, timeZone: TimeZone): Triple<Int, Int, Int>? {
        val cal = Calendar.getInstance(timeZone).apply { time = date }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return validateDate(year, month, day)
    }

    private fun validateDate(year: Int, month: Int, day: Int): Triple<Int, Int, Int>? {
        if (year !in SpectrumTimelineLogic.MIN_YEAR..SpectrumTimelineLogic.MAX_YEAR) return null
        if (month !in 1..12) return null
        val maxDay = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
        if (day !in 1..maxDay) return null
        return Triple(year, month, day)
    }
}
