package com.example.courseschedule.ui.academic

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Test

class AcademicTermSnapshotTest {
    @Test
    fun freshSyncKeepsOnlyLatestGradeTerm() {
        val fetchedRawJson = """
            [
              {
                "name": "成绩",
                "status": 200,
                "rows": [
                  ["开课学期", "课程名称", "成绩"],
                  ["2024-2025-2", "大学英语", "88"],
                  ["2025-2026-1", "数据库系统原理", "90"]
                ]
              }
            ]
        """.trimIndent()

        val snapshot = mergeLatestAcademicSnapshot(
            cachedRawJson = "",
            fetchedRawJson = fetchedRawJson
        )

        val rows = JSONArray(snapshot)
            .getJSONObject(0)
            .getJSONArray("rows")
        assertEquals(2, rows.length())
        assertEquals("开课学期", rows.getJSONArray(0).getString(0))
        assertEquals("2025-2026-1", rows.getJSONArray(1).getString(0))
    }

    @Test
    fun latestSyncReusesCachedHistoryAndReplacesCurrentTerm() {
        val cachedRawJson = """
            [
              {
                "name": "成绩",
                "status": 200,
                "rows": [
                  ["开课学期", "课程名称", "成绩"],
                  ["2024-2025-2", "大学英语", "88"],
                  ["2025-2026-1", "数据库系统原理", "70"]
                ]
              }
            ]
        """.trimIndent()
        val fetchedRawJson = """
            [
              {
                "name": "成绩",
                "status": 200,
                "rows": [
                  ["开课学期", "课程名称", "成绩"],
                  ["2025-2026-1", "数据库系统原理", "95"]
                ]
              }
            ]
        """.trimIndent()

        val snapshot = mergeLatestAcademicSnapshot(cachedRawJson, fetchedRawJson)

        val rows = JSONArray(snapshot)
            .getJSONObject(0)
            .getJSONArray("rows")
        assertEquals(3, rows.length())
        assertEquals("2024-2025-2", rows.getJSONArray(1).getString(0))
        assertEquals("2025-2026-1", rows.getJSONArray(2).getString(0))
        assertEquals("95", rows.getJSONArray(2).getString(2))
    }

    @Test
    fun freshSyncDropsOlderCourseAndExamPages() {
        val fetchedRawJson = """
            [
              {"name":"课表", "term":"2024-2025-2", "rows":[["旧课表"]]},
              {"name":"课表", "term":"2025-2026-1", "rows":[["新课表"]]},
              {"name":"考试安排", "term":"2024-2025-2", "rows":[["旧考试"]]},
              {"name":"考试安排", "term":"2025-2026-1", "rows":[["新考试"]]}
            ]
        """.trimIndent()

        val pages = JSONArray(mergeLatestAcademicSnapshot("", fetchedRawJson))

        assertEquals(2, pages.length())
        assertEquals("新课表", pages.getJSONObject(0).getJSONArray("rows").getJSONArray(0).getString(0))
        assertEquals("新考试", pages.getJSONObject(1).getJSONArray("rows").getJSONArray(0).getString(0))
    }

    @Test
    fun eachAcademicCategoryKeepsItsOwnLatestAvailableTerm() {
        val fetchedRawJson = """
            [
              {"name":"课表", "term":"2025-2026-2", "rows":[["本学期课表"]]},
              {
                "name":"成绩",
                "rows":[
                  ["开课学期", "课程名称", "成绩"],
                  ["2024-2025-2", "大学英语", "88"],
                  ["2025-2026-1", "数据库系统原理", "95"]
                ]
              }
            ]
        """.trimIndent()

        val pages = JSONArray(mergeLatestAcademicSnapshot("", fetchedRawJson))
        val gradeRows = pages.getJSONObject(1).getJSONArray("rows")

        assertEquals(2, gradeRows.length())
        assertEquals("2025-2026-1", gradeRows.getJSONArray(1).getString(0))
    }

    @Test
    fun syncWithoutGradeResponseKeepsCachedGradeHistory() {
        val cachedRawJson = """
            [
              {
                "name":"成绩",
                "rows":[
                  ["开课学期", "课程名称", "成绩"],
                  ["2024-2025-2", "大学英语", "88"]
                ]
              }
            ]
        """.trimIndent()
        val fetchedRawJson = """
            [
              {"name":"课表", "term":"2025-2026-1", "rows":[["新课表"]]}
            ]
        """.trimIndent()

        val pages = JSONArray(mergeLatestAcademicSnapshot(cachedRawJson, fetchedRawJson))

        assertEquals(2, pages.length())
        assertEquals("成绩", pages.getJSONObject(1).getString("name"))
        assertEquals(2, pages.getJSONObject(1).getJSONArray("rows").length())
    }
}
