package com.example.courseschedule.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ScheduleDateTest {
    private val semesterStart = LocalDate.of(2026, 3, 2)

    @Test
    fun calculatesWeekFromSemesterMonday() {
        assertEquals(1, calculateWeek(semesterStart, semesterStart))
        assertEquals(1, calculateWeek(semesterStart, semesterStart.plusDays(6)))
        assertEquals(2, calculateWeek(semesterStart, semesterStart.plusDays(7)))
    }

    @Test
    fun datesBeforeSemesterAreNotTreatedAsWeekOne() {
        assertEquals(0, calculateWeek(semesterStart, semesterStart.minusDays(1)))
        assertEquals(0, calculateWeek(semesterStart, semesterStart.minusMonths(2)))
    }

    @Test
    fun formatsWeekdaySafely() {
        assertEquals("一", weekdayText(1))
        assertEquals("日", weekdayText(7))
        assertEquals("?", weekdayText(8))
    }
}
