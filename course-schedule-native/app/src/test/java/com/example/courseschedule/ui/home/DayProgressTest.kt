package com.example.courseschedule.ui.home

import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.ui.components.CourseTimeState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DayProgressTest {
    private val day = LocalDate.of(2026, 11, 26)
    private val courses = listOf(
        course(1, "大学物理", 1, 2),
        course(2, "高等数学", 3, 4),
        course(3, "数据结构", 5, 6)
    )

    @Test
    fun marksFinishedCurrentAndNextCourses() {
        // 默认节次：3-4 节 10:15-11:50
        val progress = dayProgress(courses, ScheduleTime.defaults, day, day.atTime(10, 20))

        assertEquals(CourseTimeState.FINISHED, progress.stateOf(courses[0]))
        assertEquals(CourseTimeState.IN_PROGRESS, progress.stateOf(courses[1]))
        assertEquals(CourseTimeState.NEXT, progress.stateOf(courses[2]))
        assertEquals(1, progress.finishedCount)
        assertEquals("高等数学", progress.current?.name)
        assertEquals("数据结构", progress.next?.name)
    }

    @Test
    fun otherDaysHaveNoTimeState() {
        val progress = dayProgress(
            courses,
            ScheduleTime.defaults,
            day.plusDays(1),
            LocalDateTime.of(day, LocalTime.of(10, 20))
        )

        assertTrue(progress.states.isEmpty())
        assertNull(progress.current)
        assertEquals(3, progress.totalCount)
    }

    @Test
    fun afterLastCourseEverythingIsFinished() {
        val progress = dayProgress(courses, ScheduleTime.defaults, day, day.atTime(21, 0))

        assertEquals(3, progress.finishedCount)
        assertNull(progress.next)
        assertNull(progress.current)
    }

    @Test
    fun remainingMinutesRoundsUp() {
        assertEquals(40L, remainingMinutes(LocalTime.of(10, 20, 30), LocalTime.of(11, 0)))
        assertEquals("1 小时 5 分", formatMinutes(65))
        assertEquals("25 分钟", formatMinutes(25))
    }

    private fun course(id: Long, name: String, start: Int, end: Int) = CourseEntity(
        id = id,
        name = name,
        weekday = 4,
        startSection = start,
        endSection = end,
        startWeek = 1,
        endWeek = 16
    )
}
