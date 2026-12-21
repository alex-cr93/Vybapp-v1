package com.example.data.model

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Locale

enum class SpectrumMemoryType(
    val key: String,
    val singularLabel: String,
    val pluralLabel: String,
    val accentArgb: Long
) {
    PHOTO("photo", "Foto", "Fotos", 0xFF8B5CF6L),
    MOMENT("moment", "Momento", "Momentos", 0xFFEC4899L),
    AUDIO("audio", "Audio", "Audios", 0xFF06B6D4L);

    companion object {
        fun fromKey(raw: String?): SpectrumMemoryType =
            entries.firstOrNull { it.key == raw } ?: PHOTO
    }
}

enum class SpectrumVisibility(
    val key: String,
    val label: String,
    val subtitle: String,
    val mediaScope: String
) {
    PUBLIC(
        key = "public",
        label = "Público",
        subtitle = "Visible para quienes visiten tu perfil",
        mediaScope = "public"
    ),
    CLOSE_CIRCLE(
        key = "close_circle",
        label = "Círculo cercano",
        subtitle = "Solo tus amigos cercanos elegidos",
        mediaScope = "spectrum_circle"
    ),
    PRIVATE(
        key = "private",
        label = "Solo para mí",
        subtitle = "Privado, oculto para cualquier visitante",
        mediaScope = "spectrum_private"
    );

    companion object {
        fun fromKey(raw: String?): SpectrumVisibility =
            entries.firstOrNull { it.key == raw } ?: PUBLIC
    }
}

enum class SpectrumFilter(val label: String) {
    ALL("Todo"),
    PHOTO("Fotos"),
    MOMENT("Momentos"),
    AUDIO("Audios")
}

@Keep
@Immutable
@IgnoreExtraProperties
data class SpectrumMemory(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val year: Int = Calendar.getInstance().get(Calendar.YEAR),
    val month: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val day: Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH),
    val dateKey: String = "",
    val type: String = SpectrumMemoryType.PHOTO.key,
    val visibility: String = SpectrumVisibility.PUBLIC.key,
    val allowedUids: List<String> = emptyList(),
    val mediaId: String? = null,
    val previewDataUri: String? = null,
    val dominantColorHex: Long = SpectrumMemoryType.PHOTO.accentArgb,
    val durationSec: Int = 0,
    val caption: String? = null,
    val chapterTitle: String? = null,
    val viewCount: Long = 0L,
    val viewerUids: List<String> = emptyList(),
    val reactions: Map<String, List<String>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedType(): SpectrumMemoryType = SpectrumMemoryType.fromKey(type)
    fun resolvedVisibility(): SpectrumVisibility = SpectrumVisibility.fromKey(visibility)
    fun isRestricted(): Boolean = resolvedVisibility() != SpectrumVisibility.PUBLIC
    fun uniqueExternalViewCount(): Int =
        viewerUids.asSequence()
            .filter { it.isNotBlank() && it != ownerId }
            .distinct()
            .count()
}

@Immutable
data class SpectrumDayStack(
    val dateKey: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val memories: List<SpectrumMemory>,
    val chapterTitle: String?
) {
    val leadMemory: SpectrumMemory get() = memories.first()
    val extraCount: Int get() = (memories.size - 1).coerceAtLeast(0)
    val includedTypes: List<SpectrumMemoryType>
        get() = memories.map { it.resolvedType() }.distinct()
    val hasRestricted: Boolean
        get() = memories.any { it.isRestricted() }
    val dominantColorArgb: Long
        get() = leadMemory.dominantColorHex.takeIf { it != 0L }
            ?: leadMemory.resolvedType().accentArgb
}

@Immutable
data class SpectrumYearRecap(
    val year: Int,
    val totalMemories: Int,
    val totalViews: Long,
    val photoCount: Int,
    val momentCount: Int,
    val audioCount: Int,
    val topPhoto: SpectrumMemory?,
    val topMoment: SpectrumMemory?,
    val topAudio: SpectrumMemory?,
    val activeMonthsCount: Int,
    val busiestMonthLabel: String?
)

object SpectrumTimelineLogic {
    const val MIN_YEAR = 1950
    const val MAX_YEAR = 2100

    private val SPANISH_MONTHS_FULL = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    private val SPANISH_MONTHS_SHORT = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )

    fun availableYears(
        currentYear: Int = Calendar.getInstance().get(Calendar.YEAR)
    ): List<Int> {
        val topYear = currentYear.coerceIn(MIN_YEAR, MAX_YEAR)
        return (topYear downTo MIN_YEAR).toList()
    }

    fun spanishMonthFull(month: Int): String =
        SPANISH_MONTHS_FULL[(month - 1).coerceIn(0, 11)]

    fun spanishMonthShort(month: Int): String =
        SPANISH_MONTHS_SHORT[(month - 1).coerceIn(0, 11)]

    fun formatDateKey(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month.coerceIn(1, 12), day.coerceIn(1, 31))

    fun formatShortDayLabel(month: Int, day: Int): String =
        "$day ${spanishMonthShort(month)}"

    /**
     * Steps forward or backward by [deltaMonths] from ([year], [month]), wrapping across year
     * boundaries while staying within [MIN_YEAR]..[MAX_YEAR].
     */
    fun stepMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val safeYear = year.coerceIn(MIN_YEAR, MAX_YEAR)
        val safeMonth = month.coerceIn(1, 12)
        val totalIndex = (safeYear * 12) + (safeMonth - 1) + deltaMonths
        val minIndex = MIN_YEAR * 12
        val maxIndex = MAX_YEAR * 12 + 11
        val clamped = totalIndex.coerceIn(minIndex, maxIndex)
        return (clamped / 12) to ((clamped % 12) + 1)
    }

    fun shouldShowPhoneNumber(profileOwnerUid: String, viewerUid: String?): Boolean =
        !viewerUid.isNullOrBlank() && profileOwnerUid.isNotBlank() && profileOwnerUid == viewerUid

    fun filterMemories(
        memories: List<SpectrumMemory>,
        filter: SpectrumFilter
    ): List<SpectrumMemory> {
        return when (filter) {
            SpectrumFilter.ALL -> memories
            SpectrumFilter.PHOTO -> memories.filter { it.resolvedType() == SpectrumMemoryType.PHOTO }
            SpectrumFilter.MOMENT -> memories.filter { it.resolvedType() == SpectrumMemoryType.MOMENT }
            SpectrumFilter.AUDIO -> memories.filter { it.resolvedType() == SpectrumMemoryType.AUDIO }
        }
    }

    fun filterMemoriesByMonth(
        memories: List<SpectrumMemory>,
        month: Int,
        year: Int? = null
    ): List<SpectrumMemory> {
        val safeMonth = month.coerceIn(1, 12)
        return memories.filter {
            it.month.coerceIn(1, 12) == safeMonth && (year == null || it.year == year)
        }
    }

    fun filterStacksByMonth(
        stacks: List<SpectrumDayStack>,
        month: Int,
        year: Int? = null
    ): List<SpectrumDayStack> {
        val safeMonth = month.coerceIn(1, 12)
        return stacks.filter {
            it.month.coerceIn(1, 12) == safeMonth && (year == null || it.year == year)
        }
    }

    fun groupMemoriesByDate(memories: List<SpectrumMemory>): List<SpectrumDayStack> {
        if (memories.isEmpty()) return emptyList()
        val sorted = memories.sortedWith(
            compareBy<SpectrumMemory>(
                { it.dateKey.ifBlank { formatDateKey(it.year, it.month, it.day) } },
                { it.createdAt?.seconds ?: 0L },
                { it.id }
            )
        )
        return sorted
            .groupBy { it.dateKey.ifBlank { formatDateKey(it.year, it.month, it.day) } }
            .entries
            .sortedBy { it.key }
            .map { (dateKey, dayItems) ->
                val first = dayItems.first()
                val chapter = dayItems.firstOrNull { !it.chapterTitle.isNullOrBlank() }?.chapterTitle?.trim()
                SpectrumDayStack(
                    dateKey = dateKey,
                    year = first.year,
                    month = first.month.coerceIn(1, 12),
                    day = first.day.coerceIn(1, 31),
                    memories = dayItems,
                    chapterTitle = chapter
                )
            }
    }

    fun buildYearRecap(year: Int, memories: List<SpectrumMemory>): SpectrumYearRecap {
        val photos = memories.filter { it.resolvedType() == SpectrumMemoryType.PHOTO }
        val moments = memories.filter { it.resolvedType() == SpectrumMemoryType.MOMENT }
        val audios = memories.filter { it.resolvedType() == SpectrumMemoryType.AUDIO }
        val totalViews = memories.sumOf { it.uniqueExternalViewCount().toLong() }
        val monthCounts = memories.groupingBy { it.month.coerceIn(1, 12) }.eachCount()
        val busiestMonth = monthCounts.maxByOrNull { it.value }?.key
        return SpectrumYearRecap(
            year = year,
            totalMemories = memories.size,
            totalViews = totalViews,
            photoCount = photos.size,
            momentCount = moments.size,
            audioCount = audios.size,
            topPhoto = photos.maxByOrNull { it.uniqueExternalViewCount() },
            topMoment = moments.maxByOrNull { it.uniqueExternalViewCount() },
            topAudio = audios.maxByOrNull { it.uniqueExternalViewCount() },
            activeMonthsCount = monthCounts.size,
            busiestMonthLabel = busiestMonth?.let { spanishMonthFull(it) }
        )
    }

    fun findFirstStackIndexForMonth(stacks: List<SpectrumDayStack>, targetMonth: Int): Int {
        if (stacks.isEmpty()) return -1
        val exact = stacks.indexOfFirst { it.month == targetMonth }
        if (exact >= 0) return exact
        val next = stacks.indexOfFirst { it.month > targetMonth }
        return if (next >= 0) next else stacks.lastIndex
    }

    fun pickRandomStackIndex(
        stacks: List<SpectrumDayStack>,
        currentIndex: Int,
        randomSeed: Int
    ): Int {
        if (stacks.isEmpty()) return -1
        if (stacks.size == 1) return 0
        val candidate = ((randomSeed % stacks.size) + stacks.size) % stacks.size
        return if (candidate == currentIndex) (candidate + 1) % stacks.size else candidate
    }

    /**
     * Picks a random memory across [stacks] (avoiding [lastMemoryId] when more than one exists)
     * and returns its [SpectrumDayStack] with the selected memory placed first so the viewer opens it immediately.
     */
    fun pickRandomMemoryStack(
        stacks: List<SpectrumDayStack>,
        lastMemoryId: String? = null,
        randomSeed: Long = System.nanoTime()
    ): SpectrumDayStack? {
        val entries = stacks.flatMap { stack ->
            stack.memories.map { memory -> stack to memory }
        }
        if (entries.isEmpty()) return null
        if (entries.size == 1) return entries.first().first

        val pool = if (!lastMemoryId.isNullOrBlank()) {
            entries.filter { it.second.id != lastMemoryId }.ifEmpty { entries }
        } else {
            entries
        }
        val idx = kotlin.random.Random(randomSeed).nextInt(pool.size)
        val (stack, chosenMemory) = pool[idx]
        if (stack.memories.size <= 1 || stack.memories.firstOrNull()?.id == chosenMemory.id) {
            return stack
        }
        val reordered = listOf(chosenMemory) + stack.memories.filter { it.id != chosenMemory.id }
        return stack.copy(memories = reordered)
    }

    fun extractDominantColorArgb(bitmap: Bitmap?, fallbackArgb: Long): Long {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return fallbackArgb
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var weightSum = 0L
            val hsv = FloatArray(3)
            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val pixel = scaled.getPixel(x, y)
                    val a = AndroidColor.alpha(pixel)
                    if (a < 128) continue
                    AndroidColor.colorToHSV(pixel, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (value < 0.14f) continue
                    val weight = (1 + (sat * 6f).toInt() + if (value > 0.35f) 2 else 0).toLong()
                    rSum += AndroidColor.red(pixel) * weight
                    gSum += AndroidColor.green(pixel) * weight
                    bSum += AndroidColor.blue(pixel) * weight
                    weightSum += weight
                }
            }
            if (scaled != bitmap) scaled.recycle()
            if (weightSum <= 0L) return fallbackArgb
            val r = (rSum / weightSum).toInt().coerceIn(0, 255)
            val g = (gSum / weightSum).toInt().coerceIn(0, 255)
            val b = (bSum / weightSum).toInt().coerceIn(0, 255)
            AndroidColor.RGBToHSV(r, g, b, hsv)
            // Boost saturation & value gently so the reactive neon wave stays vibrant
            hsv[1] = hsv[1].coerceAtLeast(0.58f).coerceAtMost(0.95f)
            hsv[2] = hsv[2].coerceAtLeast(0.68f).coerceAtMost(0.96f)
            val boosted = AndroidColor.HSVToColor(255, hsv)
            boosted.toLong() and 0xFFFFFFFFL
        } catch (_: Exception) {
            fallbackArgb
        }
    }
}
