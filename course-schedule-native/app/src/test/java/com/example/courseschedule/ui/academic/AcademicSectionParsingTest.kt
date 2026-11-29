package com.example.courseschedule.ui.academic

import com.example.courseschedule.data.local.WeekType
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Regression tests for the CDUT timetable section-label parsing.
 *
 * The 2026-2027-1 remarks row ("备注: 人工智能 蔡彪 1-18周;…") used to be read as a
 * section label, importing bogus all-day Monday courses (sections 1-18).
 */
class AcademicSectionParsingTest {
    @Test
    fun timetableImportDeduplicatesOnlyMatchingCourseDetails() {
        val original = "测试课程张老师1-16(周)[01-02节]【A101】"
        val text = listOf(
            original,
            original,
            original.replace("张老师", "李老师"),
            original.replace("A101", "A102"),
            "$original 备注: 单周"
        ).joinToString("\n")
        val page = JSONObject().put("courses", JSONArray().put(
            JSONObject().put("weekday", 2).put("section", "第1-2节").put("text", text)
        ))
        val courses = parseAcademicSchedulePage(page)

        assertEquals(4, courses.size)
        assertEquals(setOf("张老师", "李老师"), courses.map { it.teacher }.toSet())
        assertEquals(setOf("A101", "A102"), courses.map { it.location }.toSet())
        assertEquals(setOf(WeekType.ALL, WeekType.SINGLE), courses.map { it.weekType }.toSet())
    }

    @Test
    fun parsesChineseNumeralSectionLabels() {
        assertEquals(1 to 2, parseSectionRange("第一二节"))
        assertEquals(3 to 4, parseSectionRange("第三四节"))
        assertEquals(9 to 11, parseSectionRange("第九十十一节"))
    }

    @Test
    fun parsesNumericSectionLabels() {
        assertEquals(1 to 2, parseSectionRange("第1-2节"))
        assertEquals(5 to 6, parseSectionRange("5-6节"))
        assertEquals(3 to 3, parseSectionRange("第3节"))
    }

    @Test
    fun rejectsWeekRangesMistakenForSections() {
        // The remarks-row text that produced bogus Monday 1-18节 courses.
        assertNull(
            parseSectionRange(
                "人工智能 蔡彪 1-18周;计算机动画 柳丽召,吴静 ;数字图像处理 桑强 1-18周"
            )
        )
        assertNull(parseSectionRange("1-18周"))
        // Course-cell style week markers with parentheses.
        assertNull(parseSectionRange("人工智能2-5(周)（宜）乙409"))
        assertNull(parseSectionRange("计算机网络课程设计1-20周;"))
    }

    @Test
    fun rejectTextWithoutSectionInfo() {
        assertNull(parseSectionRange("备注:"))
        assertNull(parseSectionRange(""))
        assertNull(parseSectionRange("星期一"))
    }
}
