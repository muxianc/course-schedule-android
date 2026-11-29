package com.example.courseschedule.ui.home

import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.CourseStatus
import com.example.courseschedule.data.local.WeekType
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.mergeConsecutiveCourses
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekCourseMergePolicyTest {
    private val first = CourseEntity(
        id = 1,
        name = "测试课程",
        teacher = "张老师",
        location = "A101",
        weekday = 2,
        startSection = 1,
        endSection = 2,
        startWeek = 1,
        endWeek = 16,
        rawText = "第一二节"
    )
    private val second = first.copy(id = 2, startSection = 3, endSection = 4, rawText = "第三四节")

    @Test
    fun adjacentIdenticalLessonsMergeAcrossAShortBreak() {
        val blocks = mergeConsecutiveCourses(listOf(second, first), ScheduleTime.defaults)
        assertEquals(listOf(first.copy(endSection = 4)), blocks)
    }

    @Test
    fun differentDetailsKeepTheirOwnBlocksAndCourseIds() {
        val variants = listOf(
            second.copy(location = "A102"),
            second.copy(location = ""),
            second.copy(teacher = "李老师"),
            second.copy(startWeek = 2),
            second.copy(endWeek = 15),
            second.copy(weekType = WeekType.SINGLE),
            second.copy(colorIndex = 1),
            second.copy(status = CourseStatus.IMPORTED),
            second.copy(semesterId = 2),
            second.copy(weekday = 3),
            second.copy(name = "另一门课")
        )
        for (course in variants) {
            assertEquals(listOf(first, course), mergeConsecutiveCourses(listOf(first, course), ScheduleTime.defaults))
        }
    }

    @Test
    fun skippedSectionsAndLongBreaksKeepTheirOwnBlocks() {
        val separated = listOf(first.copy(endSection = 1), second)
        val lunchBreak = listOf(first.copy(endSection = 4), second.copy(startSection = 5, endSection = 6))
        val eveningBreak = listOf(first.copy(startSection = 7, endSection = 8), second.copy(startSection = 9, endSection = 10))
        for (courses in listOf(separated, lunchBreak, eveningBreak)) {
            assertEquals(courses, mergeConsecutiveCourses(courses, ScheduleTime.defaults))
        }
    }
}
