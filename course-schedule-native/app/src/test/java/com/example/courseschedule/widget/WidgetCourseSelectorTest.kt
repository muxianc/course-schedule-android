package com.example.courseschedule.widget

import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.CourseStatus
import com.example.courseschedule.domain.SectionTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetCourseSelectorTest {
    private val sectionTimes = listOf(
        SectionTime(1, LocalTime.of(8, 10), LocalTime.of(8, 55)),
        SectionTime(2, LocalTime.of(9, 0), LocalTime.of(9, 45)),
        SectionTime(3, LocalTime.of(10, 15), LocalTime.of(11, 0))
    )

    @Test
    fun manualCourseThatHasNotEndedIsVisible() {
        val course = manualCourse(endSection = 3)

        val visible = visibleWidgetCourses(
            courses = listOf(course),
            sectionTimes = sectionTimes,
            now = LocalTime.of(10, 30)
        )

        assertEquals(listOf(course), visible)
    }

    @Test
    fun courseThatAlreadyEndedIsHidden() {
        val course = manualCourse(endSection = 2)

        val visible = visibleWidgetCourses(
            courses = listOf(course),
            sectionTimes = sectionTimes,
            now = LocalTime.of(10, 30)
        )

        assertEquals(emptyList<CourseEntity>(), visible)
    }

    @Test
    fun courseWithCustomSectionWithoutTimeIsStillVisible() {
        val course = manualCourse(endSection = 12)

        val visible = visibleWidgetCourses(
            courses = listOf(course),
            sectionTimes = sectionTimes,
            now = LocalTime.of(23, 0)
        )

        assertEquals(listOf(course), visible)
    }

    @Test
    fun compactWidgetPreviewsTomorrowWhenTodayHasFinished() {
        val tomorrow = manualCourse(endSection = 1).copy(id = 2, name = "明日课程")

        val agenda = widgetAgenda(
            todayRemaining = emptyList(),
            tomorrowCourses = listOf(tomorrow),
            supportsTomorrowPreview = true,
            capacity = 2
        )

        assertEquals("明日", agenda.dayLabel)
        assertEquals(listOf(tomorrow), agenda.courses)
    }

    @Test
    fun everyWidgetVariantNowPreviewsTomorrow() {
        WidgetVariant.entries.forEach { assertEquals(true, it.supportsTomorrowPreview) }
    }

    @Test
    fun marksLiveAndNextRows() {
        val first = manualCourse(endSection = 1).copy(id = 1, startSection = 1)
        val second = manualCourse(endSection = 2).copy(id = 2, startSection = 2)
        val third = manualCourse(endSection = 3).copy(id = 3, startSection = 3)

        assertEquals(
            listOf(WidgetRowKind.LIVE, WidgetRowKind.NEXT, WidgetRowKind.LATER),
            widgetRowKinds(listOf(first, second, third), sectionTimes, LocalTime.of(8, 30))
        )
        // 课间：第一节已结束（已被过滤掉），第二节是下一节
        assertEquals(
            listOf(WidgetRowKind.NEXT, WidgetRowKind.LATER),
            widgetRowKinds(listOf(second, third), sectionTimes, LocalTime.of(8, 57))
        )
        assertEquals(
            listOf(WidgetRowKind.TOMORROW),
            widgetRowKinds(listOf(first), sectionTimes, now = null)
        )
    }

    @Test
    fun nextLineNamesTomorrowsFirstCourse() {
        val tomorrow = manualCourse(endSection = 1).copy(startSection = 1, name = "大学物理实验（下）")

        assertEquals("明天 08:10 大学物理实验", widgetNextLine(listOf(tomorrow), sectionTimes))
        assertEquals("明天也没有课", widgetNextLine(emptyList(), sectionTimes))
    }

    @Test
    fun widgetWithoutTomorrowPreviewStaysOnToday() {
        val tomorrow = manualCourse(endSection = 1).copy(id = 2, name = "明日课程")

        val agenda = widgetAgenda(
            todayRemaining = emptyList(),
            tomorrowCourses = listOf(tomorrow),
            supportsTomorrowPreview = false,
            capacity = 1
        )

        assertEquals("今日", agenda.dayLabel)
        assertEquals(emptyList<CourseEntity>(), agenda.courses)
    }

    private fun manualCourse(endSection: Int): CourseEntity = CourseEntity(
        id = 1,
        name = "测试课程",
        weekday = 6,
        startSection = endSection,
        endSection = endSection,
        startWeek = 15,
        endWeek = 15,
        status = CourseStatus.MANUAL
    )
}
