package com.example.courseschedule.ui.settings

import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionTimesEditorTest {
    @Test
    fun defaultsHaveNoOverlap() {
        assertTrue(overlappingSections(ScheduleTime.defaults).isEmpty())
    }

    @Test
    fun detectsSectionStartingBeforePreviousEnds() {
        val times = listOf(
            SectionTime(1, LocalTime.of(8, 0), LocalTime.of(8, 45)),
            SectionTime(2, LocalTime.of(8, 40), LocalTime.of(9, 25)),
            SectionTime(3, LocalTime.of(9, 30), LocalTime.of(10, 15))
        )

        assertEquals(setOf(2), overlappingSections(times))
    }

    @Test
    fun summaryShowsCountAndSpan() {
        assertEquals("11 节 · 08:10–21:35", sectionTimesSummary(ScheduleTime.defaults))
        assertEquals("未设置", sectionTimesSummary(emptyList()))
    }
}
