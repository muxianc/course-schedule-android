package com.example.courseschedule.ui.academic

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class AcademicScheduleTermTest {
    private val today = LocalDate.of(2026, 10, 28)

    @Test fun calendarCeilingHandlesYearAndSummerBoundaries() {
        assertEquals("2026-2027-1", currentAcademicTerm(today))
        assertEquals("2026-2027-1", currentAcademicTerm(LocalDate.of(2027, 1, 10)))
        assertEquals("2026-2027-2", currentAcademicTerm(LocalDate.of(2027, 3, 10)))
        assertFalse(isFutureAcademicTerm("2026-2027-1", today))
        assertTrue(isFutureAcademicTerm("2026-2027-2", today))
        assertTrue(isFutureAcademicTerm("2027-2028-1", today))
        assertFalse(isFutureAcademicTerm("2026-2027-3", LocalDate.of(2027, 7, 10)))
        assertTrue(isFutureAcademicTerm("2027-2028-1", LocalDate.of(2027, 7, 10)))
    }

    @Test fun nextTermWithCourseContentStillCannotBeImported() {
        val page = schedule("2026-2027-2")
        assertTrue(academicScheduleRejection(page, today)!!.contains("尚未开始"))
        assertEquals(0, successfulAcademicPages(JSONArray().put(page).toString(), today).length())
        assertNull(academicScheduleRejection(schedule("2026-2027-1"), today))
    }

    @Test fun missingTermEmptyScheduleAndIgnoredQueryAreRejected() {
        assertTrue(academicScheduleRejection(schedule(""), today)!!.contains("未能确认"))
        val empty = schedule("2026-2027-1").put("courses", JSONArray())
        assertTrue(academicScheduleRejection(empty, today)!!.contains("暂无可导入"))
        val ignored = schedule("2026-2027-1").put("scheduleError", "查询学期不匹配")
        assertTrue(academicScheduleRejection(ignored, today)!!.contains("查询学期不匹配"))
    }

    @Test fun dropdownTermsInRowsCannotOverrideTheQueriedSemester() {
        val page = schedule("2026-2027-1").put("rows", JSONArray("""[["学年学期","2026-2027-2 2026-2027-1"],["所属学期","2026-2027-1"]]"""))
        val result = JSONArray(mergeLatestAcademicSnapshot("", JSONArray().put(page).toString()))
        assertEquals("2026-2027-1", result.getJSONObject(0).getString("term"))
        assertEquals(2, result.getJSONObject(0).getJSONArray("rows").length())
    }

    @Test fun futureAndEmptySchedulesKeepCachedCurrentScheduleButAllowGradesToUpdate() {
        val cached = JSONArray().put(schedule("2026-2027-1")).toString()
        for (bad in listOf(schedule("2098-2099-1"), schedule("2026-2027-1").put("courses", JSONArray()))) {
            val fetched = JSONArray().put(bad).put(JSONObject("""{"name":"成绩","rows":[["开课学期","课程名称","成绩"],["2026-2027-1","高等数学","95"]]}"""))
            val result = JSONArray(mergeLatestAcademicSnapshot(cached, fetched.toString()))
            val course = (0 until result.length()).map { result.getJSONObject(it) }.first { it.getString("name") == "课表" }
            assertEquals("2026-2027-1", course.getString("term"))
            assertEquals(1, course.getJSONArray("courses").length())
            assertEquals(2, result.length())
        }
    }

    private fun schedule(term: String) = JSONObject().put("name", "课表").put("status", 200)
        .put("term", term).put("rows", JSONArray()).put("courses", JSONArray().put(
            JSONObject().put("weekday", 1).put("section", "第1-2节").put("text", "高等数学\n张老师\n1-16周\n教学楼101")
        ))
}
