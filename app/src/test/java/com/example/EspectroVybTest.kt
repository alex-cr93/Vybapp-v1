package com.example

import com.example.data.model.SpectrumFilter
import com.example.data.model.SpectrumMemory
import com.example.data.model.SpectrumMemoryType
import com.example.data.model.SpectrumTimelineLogic
import com.example.data.model.SpectrumVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EspectroVybTest {

    private fun sampleMemory(
        id: String,
        type: SpectrumMemoryType,
        year: Int = 2026,
        month: Int,
        day: Int,
        viewCount: Long = 0L,
        viewerUids: List<String> = emptyList(),
        chapterTitle: String? = null,
        visibility: SpectrumVisibility = SpectrumVisibility.PUBLIC
    ): SpectrumMemory = SpectrumMemory(
        id = id,
        ownerId = "owner_1",
        type = type.key,
        year = year,
        month = month,
        day = day,
        dateKey = SpectrumTimelineLogic.formatDateKey(year, month, day),
        visibility = visibility.key,
        chapterTitle = chapterTitle,
        viewCount = viewCount,
        viewerUids = viewerUids
    )

    @Test
    fun groupMemoriesByDate_sortsChronologicallyAndStacksSameDay() {
        val mDec = sampleMemory("m3", SpectrumMemoryType.AUDIO, month = 12, day = 24, viewCount = 10)
        val mMar1 = sampleMemory("m1", SpectrumMemoryType.PHOTO, month = 3, day = 15, chapterTitle = "Escapada al mar")
        val mMar2 = sampleMemory("m2", SpectrumMemoryType.MOMENT, month = 3, day = 15)
        val mJan = sampleMemory("m0", SpectrumMemoryType.PHOTO, month = 1, day = 2)

        val stacks = SpectrumTimelineLogic.groupMemoriesByDate(
            listOf(mDec, mMar1, mMar2, mJan)
        )

        assertEquals(3, stacks.size)
        assertEquals("2026-01-02", stacks[0].dateKey)
        assertEquals("2026-03-15", stacks[1].dateKey)
        assertEquals(2, stacks[1].memories.size)
        assertEquals(1, stacks[1].extraCount)
        assertEquals("Escapada al mar", stacks[1].chapterTitle)
        assertEquals(
            listOf(SpectrumMemoryType.PHOTO, SpectrumMemoryType.MOMENT),
            stacks[1].includedTypes
        )
        assertEquals("2026-12-24", stacks[2].dateKey)
    }

    @Test
    fun filterMemories_filtersByTypeAccurately() {
        val items = listOf(
            sampleMemory("p1", SpectrumMemoryType.PHOTO, month = 2, day = 10),
            sampleMemory("v1", SpectrumMemoryType.MOMENT, month = 2, day = 10),
            sampleMemory("a1", SpectrumMemoryType.AUDIO, month = 5, day = 1)
        )

        val photos = SpectrumTimelineLogic.groupMemoriesByDate(
            SpectrumTimelineLogic.filterMemories(items, SpectrumFilter.PHOTO)
        )
        val moments = SpectrumTimelineLogic.groupMemoriesByDate(
            SpectrumTimelineLogic.filterMemories(items, SpectrumFilter.MOMENT)
        )
        val audios = SpectrumTimelineLogic.groupMemoriesByDate(
            SpectrumTimelineLogic.filterMemories(items, SpectrumFilter.AUDIO)
        )

        assertEquals(1, photos.size)
        assertEquals(1, photos.first().memories.size)
        assertEquals("p1", photos.first().leadMemory.id)

        assertEquals(1, moments.size)
        assertEquals("v1", moments.first().leadMemory.id)

        assertEquals(1, audios.size)
        assertEquals("a1", audios.first().leadMemory.id)
    }

    @Test
    fun buildYearRecap_aggregatesViewsCountsAndHighlights() {
        val items = listOf(
            sampleMemory(
                "p1",
                SpectrumMemoryType.PHOTO,
                month = 4,
                day = 1,
                viewCount = 12,
                viewerUids = listOf("owner_1", "u1", "u2")
            ),
            sampleMemory(
                "p2",
                SpectrumMemoryType.PHOTO,
                month = 4,
                day = 2,
                viewCount = 45,
                viewerUids = listOf("u1", "u2", "u3", "u4", "u4")
            ),
            sampleMemory(
                "v1",
                SpectrumMemoryType.MOMENT,
                month = 4,
                day = 3,
                viewCount = 88,
                viewerUids = listOf("u1", "u2", "u3", "u4", "u5")
            ),
            sampleMemory(
                "a1",
                SpectrumMemoryType.AUDIO,
                month = 9,
                day = 12,
                viewCount = 30,
                viewerUids = listOf("u1", "u2", "u3")
            )
        )

        val recap = SpectrumTimelineLogic.buildYearRecap(2026, items)

        assertEquals(2026, recap.year)
        assertEquals(4, recap.totalMemories)
        // Unique non-owner views: p1=2, p2=4, v1=5, a1=3 => 14
        assertEquals(14L, recap.totalViews)
        assertEquals(2, recap.photoCount)
        assertEquals(1, recap.momentCount)
        assertEquals(1, recap.audioCount)
        assertEquals(2, recap.activeMonthsCount)
        assertEquals("Abril", recap.busiestMonthLabel)
        assertEquals("p2", recap.topPhoto?.id)
        assertEquals("v1", recap.topMoment?.id)
        assertEquals("a1", recap.topAudio?.id)
    }

    @Test
    fun uniqueExternalViewCount_excludesOwnerAndDeduplicatesViewers() {
        val ownerOnlyMemory = sampleMemory(
            id = "self_only",
            type = SpectrumMemoryType.PHOTO,
            month = 12,
            day = 14,
            viewCount = 5L,
            viewerUids = listOf("owner_1", "owner_1", "")
        )
        assertEquals(0, ownerOnlyMemory.uniqueExternalViewCount())

        val repeatedExternalMemory = sampleMemory(
            id = "ext_dup",
            type = SpectrumMemoryType.PHOTO,
            month = 12,
            day = 14,
            viewCount = 9L,
            viewerUids = listOf("owner_1", "friend_a", "friend_a", "friend_b")
        )
        assertEquals(2, repeatedExternalMemory.uniqueExternalViewCount())
    }

    @Test
    fun findFirstStackIndexForMonth_andPickRandomStackIndex_workAsExpected() {
        val stacks = SpectrumTimelineLogic.groupMemoriesByDate(
            listOf(
                sampleMemory("m1", SpectrumMemoryType.PHOTO, month = 2, day = 4),
                sampleMemory("m2", SpectrumMemoryType.MOMENT, month = 7, day = 20),
                sampleMemory("m3", SpectrumMemoryType.AUDIO, month = 11, day = 8)
            )
        )

        assertEquals(0, SpectrumTimelineLogic.findFirstStackIndexForMonth(stacks, 1))
        assertEquals(1, SpectrumTimelineLogic.findFirstStackIndexForMonth(stacks, 7))
        assertEquals(2, SpectrumTimelineLogic.findFirstStackIndexForMonth(stacks, 12))

        val picked = SpectrumTimelineLogic.pickRandomStackIndex(stacks, currentIndex = 0, randomSeed = 42)
        assertTrue(picked in stacks.indices)
        assertTrue(picked != 0)
    }

    @Test
    fun shouldShowPhoneNumber_isOnlyTrueForProfileOwner() {
        assertTrue(SpectrumTimelineLogic.shouldShowPhoneNumber("uid_alice", "uid_alice"))
        assertFalse(SpectrumTimelineLogic.shouldShowPhoneNumber("uid_alice", "uid_bob"))
        assertFalse(SpectrumTimelineLogic.shouldShowPhoneNumber("", ""))
        assertFalse(SpectrumTimelineLogic.shouldShowPhoneNumber("uid_alice", ""))
    }

    @Test
    fun filterStacksByMonth_strictlyIsolatesSelectedMonthAndYear() {
        val stacks = SpectrumTimelineLogic.groupMemoriesByDate(
            listOf(
                sampleMemory("may_1", SpectrumMemoryType.PHOTO, year = 2026, month = 5, day = 10),
                sampleMemory("dec_1", SpectrumMemoryType.MOMENT, year = 2026, month = 12, day = 18),
                sampleMemory("dec_2", SpectrumMemoryType.AUDIO, year = 2026, month = 12, day = 25),
                sampleMemory("old_dec", SpectrumMemoryType.PHOTO, year = 1993, month = 12, day = 18)
            )
        )

        val dec2026 = SpectrumTimelineLogic.filterStacksByMonth(stacks, month = 12, year = 2026)
        assertEquals(2, dec2026.size)
        assertTrue(dec2026.all { it.month == 12 && it.year == 2026 })

        val may2026 = SpectrumTimelineLogic.filterStacksByMonth(stacks, month = 5, year = 2026)
        assertEquals(1, may2026.size)
        assertEquals("2026-05-10", may2026.first().dateKey)

        val feb2026 = SpectrumTimelineLogic.filterStacksByMonth(stacks, month = 2, year = 2026)
        assertTrue(feb2026.isEmpty())

        val dec1993 = SpectrumTimelineLogic.filterStacksByMonth(stacks, month = 12, year = 1993)
        assertEquals(1, dec1993.size)
        assertEquals("1993-12-18", dec1993.first().dateKey)
    }

    @Test
    fun availableYears_returnsContinuousDescendingRangeFromCurrentTo1950() {
        val years = SpectrumTimelineLogic.availableYears(currentYear = 2026)

        assertEquals(2026, years.first())
        assertEquals(1950, years.last())
        assertEquals(77, years.size)
        assertTrue(years.contains(2020))
        assertTrue(years.contains(1993))
        for (i in 0 until years.lastIndex) {
            assertEquals(years[i] - 1, years[i + 1])
        }
    }

    @Test
    fun mediaDateExtractor_parsesPhotoExifAndVideoMetadataDatesSafely() {
        assertEquals(
            Triple(2021, 8, 14),
            com.example.core.MediaDateExtractor.parseExifDate("2021:08:14 19:32:05")
        )
        assertEquals(
            Triple(1993, 3, 27),
            com.example.core.MediaDateExtractor.parseExifDate("1993-03-27")
        )
        assertEquals(
            null,
            com.example.core.MediaDateExtractor.parseExifDate("0000:00:00 00:00:00")
        )

        val utc = java.util.TimeZone.getTimeZone("UTC")
        assertEquals(
            Triple(2023, 5, 19),
            com.example.core.MediaDateExtractor.parseVideoMetadataDate("20230519T221530.000Z", utc)
        )
        assertEquals(
            Triple(2024, 11, 2),
            com.example.core.MediaDateExtractor.parseVideoMetadataDate("2024-11-02T10:15:00Z", utc)
        )
        assertEquals(
            null,
            com.example.core.MediaDateExtractor.parseVideoMetadataDate("19040101T000000.000Z", utc)
        )
    }

    @Test
    fun pickRandomMemoryStack_picksExistingMemoryAndAvoidsImmediateRepeat() {
        val stacks = SpectrumTimelineLogic.groupMemoriesByDate(
            listOf(
                sampleMemory("m1", SpectrumMemoryType.PHOTO, year = 2026, month = 3, day = 4),
                sampleMemory("m2", SpectrumMemoryType.MOMENT, year = 2026, month = 7, day = 12),
                sampleMemory("m3", SpectrumMemoryType.AUDIO, year = 2026, month = 7, day = 12)
            )
        )

        val firstPick = SpectrumTimelineLogic.pickRandomMemoryStack(
            stacks = stacks,
            lastMemoryId = "m1",
            randomSeed = 42L
        )
        assertTrue(firstPick != null)
        val firstId = firstPick!!.memories.first().id
        assertTrue(firstId == "m2" || firstId == "m3")

        val secondPick = SpectrumTimelineLogic.pickRandomMemoryStack(
            stacks = stacks,
            lastMemoryId = firstId,
            randomSeed = 42L
        )
        assertTrue(secondPick != null)
        assertTrue(secondPick!!.memories.first().id != firstId)

        assertEquals(null, SpectrumTimelineLogic.pickRandomMemoryStack(emptyList()))
    }

    @Test
    fun stepMonth_navigatesAcrossMonthsAndYearBoundariesSafely() {
        assertEquals(2026 to 11, SpectrumTimelineLogic.stepMonth(2026, 12, -1))
        assertEquals(2027 to 1, SpectrumTimelineLogic.stepMonth(2026, 12, 1))
        assertEquals(2025 to 12, SpectrumTimelineLogic.stepMonth(2026, 1, -1))
        assertEquals(SpectrumTimelineLogic.MIN_YEAR to 1, SpectrumTimelineLogic.stepMonth(SpectrumTimelineLogic.MIN_YEAR, 1, -1))
        assertEquals(SpectrumTimelineLogic.MAX_YEAR to 12, SpectrumTimelineLogic.stepMonth(SpectrumTimelineLogic.MAX_YEAR, 12, 1))
    }
}
