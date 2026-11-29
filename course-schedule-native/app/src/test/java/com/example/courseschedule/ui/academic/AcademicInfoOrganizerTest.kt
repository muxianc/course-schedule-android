package com.example.courseschedule.ui.academic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicInfoOrganizerTest {
    @Test
    fun gradeCourseNamePrefersExactNameHeaderOverEarlierCourseCode() {
        val rows = listOf(
            listOf(
                "序号",
                "开课学期",
                "课程编号",
                "课程名称",
                "成绩",
                "成绩标识",
                "学分",
                "总学时",
                "绩点"
            ),
            listOf(
                "1",
                "2025-2026-2",
                "2021L1452",
                "JAVA语言程序设计",
                "95",
                "",
                "2.5",
                "40",
                "4.5"
            )
        )

        val sections = organizeGradeSections(rows)

        assertEquals("JAVA语言程序设计", sections.single().rows.single().first())
        assertTrue(sections.single().rows.single().contains("学分 2.5"))
        assertFalse(sections.single().summary.contains("平均分"))
    }
}
