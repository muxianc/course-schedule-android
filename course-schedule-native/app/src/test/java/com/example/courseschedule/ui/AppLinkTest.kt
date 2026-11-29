package com.example.courseschedule.ui

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLinkTest {
    private val today = LocalDate.of(2026, 11, 26)

    @Test
    fun roundTripsWidgetDestinations() {
        val day = AppLink.Day(today.plusDays(1))
        val course = AppLink.Course(42)

        assertEquals(day, parseAppLink(day.toUriString(), today))
        assertEquals(course, parseAppLink(course.toUriString(), today))
    }

    @Test
    fun farAwayDateFallsBackToToday() {
        assertEquals(AppLink.Day(today), parseAppLink("courseschedule://day/2030-01-01", today))
    }

    @Test
    fun rejectsMalformedLinks() {
        assertNull(parseAppLink(null, today))
        assertNull(parseAppLink("https://example.com/course/1", today))
        assertNull(parseAppLink("courseschedule://course/-3", today))
        assertNull(parseAppLink("courseschedule://course/abc", today))
        assertNull(parseAppLink("courseschedule://day/2026-13-01", today))
        assertNull(parseAppLink("courseschedule://settings/x", today))
        assertNull(parseAppLink("courseschedule://practice", today))
        assertNull(parseAppLink("courseschedule://practice/java", today))
    }
}
