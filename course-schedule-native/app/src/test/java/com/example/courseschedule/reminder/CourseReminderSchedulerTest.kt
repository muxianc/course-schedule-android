package com.example.courseschedule.reminder

import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.WeekType
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.ScheduleTime
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CourseReminderSchedulerTest {
    private val sectionTimes = listOf(
        SectionTime(1, LocalTime.of(8, 10), LocalTime.of(8, 55)),
        SectionTime(2, LocalTime.of(9, 0), LocalTime.of(9, 45)),
        SectionTime(3, LocalTime.of(10, 15), LocalTime.of(11, 0))
    )
    private val semesterStart = LocalDate.of(2026, 3, 2)

    @Test
    fun schedulesNotificationBeforeClass() {
        val course = course(weekday = 1, startWeek = 15, endWeek = 15)
        val now = LocalDateTime.of(2026, 6, 8, 7, 30)

        val event = findNextReminder(
            courses = listOf(course),
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = 15,
            now = now
        )

        assertEquals(LocalDateTime.of(2026, 6, 8, 7, 55), event?.notifyAt)
        assertEquals(LocalDateTime.of(2026, 6, 8, 8, 10), event?.startAt)
    }

    @Test
    fun skipsWrongParityAndFindsNextMatchingWeek() {
        val course = course(
            weekday = 1,
            startWeek = 15,
            endWeek = 17,
            weekType = WeekType.DOUBLE
        )
        val now = LocalDateTime.of(2026, 6, 8, 7, 30)

        val event = findNextReminder(
            courses = listOf(course),
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = 10,
            now = now
        )

        assertEquals(LocalDateTime.of(2026, 6, 15, 8, 0), event?.notifyAt)
    }

    @Test
    fun returnsNullWhenCourseHasNoConfiguredStartTime() {
        val event = findNextReminder(
            courses = listOf(course(weekday = 1, startSection = 8)),
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = 15,
            now = LocalDateTime.of(2026, 6, 8, 7, 30)
        )

        assertNull(event)
    }

    @Test
    fun consecutiveSameCoursesUseOnlyFirstStartTime() {
        val courses = listOf(
            course(id = 1, weekday = 1, startSection = 1, location = "A101"),
            course(id = 2, weekday = 1, startSection = 2, location = "A101")
        )

        val event = findNextReminder(
            courses = courses,
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = 20,
            now = LocalDateTime.of(2026, 6, 8, 7, 30)
        )

        assertEquals(LocalDateTime.of(2026, 6, 8, 7, 50), event?.notifyAt)
        assertEquals(1, event?.startSection)
        assertEquals(2, event?.endSection)
        assertEquals("A101", event?.location)
    }

    @Test
    fun consecutiveCoursesInDifferentRoomsEachHaveAReminder() {
        val courses = listOf(
            course(id = 1, weekday = 1, startSection = 1, location = "A101"),
            course(id = 2, weekday = 1, startSection = 2, location = "A102")
        )
        val first = findNextReminder(
            courses, sectionTimes, semesterStart, 20, LocalDateTime.of(2026, 6, 8, 7, 30)
        )
        val second = findNextReminder(
            courses, sectionTimes, semesterStart, 20, LocalDateTime.of(2026, 6, 8, 7, 51)
        )
        assertEquals(1, first?.endSection)
        assertEquals("A101", first?.location)
        assertEquals(2, second?.startSection)
        assertEquals("A102", second?.location)
        assertEquals(LocalDateTime.of(2026, 6, 8, 8, 40), second?.notifyAt)
    }

    @Test
    fun consecutiveSecondSectionDoesNotCreateAnotherReminder() {
        val courses = listOf(
            course(id = 1, weekday = 1, startSection = 1),
            course(id = 2, weekday = 1, startSection = 2)
        )

        val event = findNextReminder(
            courses = courses,
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = 15,
            now = LocalDateTime.of(2026, 6, 8, 8, 0)
        )

        assertNull(event)
    }

    @Test
    fun sameCourseAfterLongBreakGetsItsOwnReminder() {
        val courses = listOf(
            course(id = 1, weekday = 1, startSection = 4),
            course(id = 2, weekday = 1, startSection = 5)
        )

        val event = findNextReminder(
            courses = courses,
            sectionTimes = ScheduleTime.defaults,
            semesterStart = semesterStart,
            reminderMinutes = 20,
            now = LocalDateTime.of(2026, 6, 8, 14, 0)
        )

        assertEquals(LocalDateTime.of(2026, 6, 8, 14, 10), event?.notifyAt)
        assertEquals(5, event?.startSection)
        assertEquals(5, event?.endSection)
    }

    @Test
    fun reminderIsStillEligibleAtTheExactConfiguredMinute() {
        val event = findNextReminder(
            courses = listOf(course(weekday = 1)),
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = 20,
            now = LocalDateTime.of(2026, 6, 8, 7, 50)
        )

        assertEquals(LocalDateTime.of(2026, 6, 8, 7, 50), event?.notifyAt)
    }

    private fun course(
        id: Long = 1,
        weekday: Int,
        startWeek: Int = 15,
        endWeek: Int = 15,
        weekType: WeekType = WeekType.ALL,
        startSection: Int = 1,
        location: String = "A101"
    ) = CourseEntity(
        id = id,
        name = "测试课程",
        teacher = "教师",
        location = location,
        weekday = weekday,
        startSection = startSection,
        endSection = startSection,
        startWeek = startWeek,
        endWeek = endWeek,
        weekType = weekType
    )
}
