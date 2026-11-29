package com.example.courseschedule.ui.academic

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class AcademicInfoDisplayTest {
    @Test
    fun semesterGpaUsesCreditWeightedCourseGpaFormula() {
        val section = AcademicInfoSection(
            title = "2025-2026-2 · 2 门课程",
            rows = listOf(
                listOf("JAVA语言程序设计", "成绩 95", "绩点 4.5", "学分 2.5"),
                listOf("数据库系统原理", "成绩 80", "绩点 3.0", "学分 2.5")
            )
        )

        val summary = calculateSemesterGpa(section)

        assertEquals(1.0, scoreToCourseGpa(60.0), 0.0001)
        assertEquals(4.5, scoreToCourseGpa(95.0), 0.0001)
        assertEquals(3.75, summary.averageGpa ?: -1.0, 0.0001)
        assertEquals(5.0, summary.totalCredits, 0.0001)
    }

    @Test
    fun examRowsAreMappedToMobileCardFields() {
        val rows = listOf(
            listOf(
                "序号", "校区", "考试校区", "考试场次", "课程编号", "课程名称",
                "授课教师", "考试时间", "考场", "座位号", "准考证号", "备注"
            ),
            listOf(
                "1", "宜宾校区", "宜宾校区", "qm010239", "2021L1452",
                "JAVA语言程序设计", "王淼", "2026-06-24 15:00~17:00",
                "（宜）基A423（计算机）", "33", "", ""
            )
        )

        val exam = parseExamItems(rows).single()

        assertEquals("JAVA语言程序设计", exam.courseName)
        assertEquals("（宜）基A423（计算机）", exam.location)
        assertEquals("33", exam.seat)
        assertEquals("6月24日 周三  15:00–17:00", exam.formattedTime())
        assertEquals(
            ExamTemporalStatus.UPCOMING,
            exam.temporalStatus(LocalDateTime.of(2026, 6, 20, 12, 0))
        )
    }
}
