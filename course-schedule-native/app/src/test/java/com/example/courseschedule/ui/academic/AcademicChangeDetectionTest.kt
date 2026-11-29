package com.example.courseschedule.ui.academic

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class AcademicChangeDetectionTest {
    private val updatedPages = AcademicChange.entries.map { it.pageName }.toSet()

    @Test fun firstSyncAndRepeatedSyncStaySilent() {
        val current = snapshot(schedule("教学楼101"), exams("A101"), grades("90"))
        assertEquals(emptySet<AcademicChange>(), detectAcademicChanges("", current, updatedPages))
        assertEquals(emptySet<AcademicChange>(), detectAcademicChanges(current, current, updatedPages))
    }

    @Test fun detectsChangedScheduleNewExamAndPublishedGrade() {
        val previous = snapshot(schedule("教学楼101"), exams(null), grades("待公布"))
        val current = snapshot(schedule("教学楼302"), exams("A101"), grades("90"))
        assertEquals(AcademicChange.entries.toSet(), detectAcademicChanges(previous, current, updatedPages))
    }

    @Test fun detectsChangedExamAndGradeWithoutNotifyingForFailedScheduleFetch() {
        val previous = snapshot(schedule("教学楼101"), exams("A101"), grades("90"))
        val current = snapshot(schedule("教学楼302"), exams("A205"), grades("91"))
        val fetched = setOf("考试安排", "成绩")
        assertEquals(
            setOf(AcademicChange.EXAMS, AcademicChange.GRADES),
            detectAcademicChanges(previous, current, fetched)
        )
    }

    @Test fun gradeFormattingAndUnpublishedScoresDoNotNotify() {
        val previous = snapshot(grades("90"))
        val current = snapshot(grades("90.00", "未录入"))
        assertEquals(emptySet<AcademicChange>(), detectAcademicChanges(previous, current, updatedPages))
    }

    @Test fun confirmedExamRemovalIsAnUpdate() {
        val before = snapshot(exams("A101"))
        val after = snapshot(exams(null))
        assertEquals(setOf(AcademicChange.EXAMS), detectAcademicChanges(before, after, updatedPages))
    }

    private fun snapshot(vararg pages: JSONObject): String = JSONArray(pages.toList()).toString()

    private fun schedule(location: String): JSONObject = page("课表", JSONArray())
        .put("term", "2026-2027-1")
        .put("courses", JSONArray().put(
            JSONObject().put("weekday", 1).put("section", "第1-2节")
                .put("text", "高等数学\n张老师\n1-16周\n$location")
        ))

    private fun exams(location: String?): JSONObject {
        val rows = JSONArray().put(JSONArray(listOf("课程名称", "考试时间", "考场")))
        if (location != null) {
            rows.put(JSONArray(listOf("高等数学", "2026-12-14 09:00~11:00", location)))
        }
        return page("考试安排", rows)
    }

    private fun grades(vararg scores: String): JSONObject {
        val rows = JSONArray().put(JSONArray(listOf("开课学期", "课程名称", "课程编号", "成绩")))
        scores.forEachIndexed { index, score ->
            rows.put(JSONArray(listOf("2026-2027-1", "课程$index", "MATH$index", score)))
        }
        return page("成绩", rows)
    }

    private fun page(name: String, rows: JSONArray): JSONObject = JSONObject()
        .put("name", name)
        .put("status", 200)
        .put("rows", rows)
}
