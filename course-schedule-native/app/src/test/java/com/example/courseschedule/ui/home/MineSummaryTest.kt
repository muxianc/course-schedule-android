package com.example.courseschedule.ui.home

import com.example.courseschedule.ui.academic.AcademicInfoPage
import com.example.courseschedule.ui.academic.AcademicInfoSection
import com.example.courseschedule.ui.academic.AcademicLoginUiState
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MineSummaryTest {
    private val now = LocalDateTime.of(2026, 11, 26, 10, 0)

    @Test
    fun summarizesGpaAndPendingExams() {
        val pages = listOf(
            AcademicInfoPage(
                name = "成绩",
                title = "成绩",
                rows = emptyList(),
                sections = listOf(
                    AcademicInfoSection(
                        title = "2025-2026-1 · 2 门",
                        rows = listOf(
                            listOf("高等数学", "学分 4", "成绩 90"),
                            listOf("大学英语", "学分 2", "成绩 80")
                        )
                    )
                )
            ),
            AcademicInfoPage(
                name = "考试安排",
                title = "考试安排",
                rows = listOf(
                    listOf("课程编号", "课程名称", "考试时间", "考场"),
                    listOf("A1", "线性代数", "2026-11-20 09:00~11:00", "6教210"),
                    listOf("A2", "高等数学", "2026-12-01 09:00~11:00", "8教A201"),
                    listOf("A3", "大学英语", "2026-12-20 14:00~16:00", "6教305")
                )
            )
        )

        val summary = mineSummary(pages, now)

        // (4.0*4 + 3.0*2) / 6
        assertEquals("3.67", summary.gpaText)
        assertEquals("6", summary.creditsText)
        assertEquals(2, summary.pendingExamCount)
        assertEquals(1, summary.examsWithinWeek)
        assertTrue(summary.nextExamText!!.contains("高等数学"))
    }

    @Test
    fun syncTextShowsTodayAndAutoSync() {
        val syncedAt = LocalDateTime.of(2026, 11, 26, 7, 12)
            .atZone(ZoneId.of("Asia/Shanghai")).toInstant().toEpochMilli()
        val text = academicSyncText(
            AcademicLoginUiState(lastSyncAt = syncedAt, autoSyncEnabled = true),
            now
        )

        assertEquals("已同步 · 今天 07:12 · 自动同步已开启", text)
    }
}
