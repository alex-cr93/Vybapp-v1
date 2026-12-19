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
        viewCount = viewCount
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
            sampleMemory("p1", SpectrumMemoryType.PHOTO, month = 4, day = 1, viewCount = 12),
            sampleMemory("p2", SpectrumMemoryType.PHOTO, month = 4, day = 2, viewCount = 45),
            sampleMemory("v1", SpectrumMemoryType.MOMENT, month = 4, day = 3, viewCount = 88),
            sampleMemory("a1", SpectrumMemoryType.AUDIO, month = 9, day = 12, viewCount = 30)
        )

        val recap = SpectrumTimelineLogic.buildYearRecap(2026, items)

        assertEquals(2026, recap.year)
        assertEquals(4, recap.totalMemories)
        assertEquals(175L, recap.totalViews)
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
}
