package com.example.courseschedule.ui.academic

import org.json.JSONArray
import org.json.JSONObject

internal enum class AcademicChange(val pageName: String, val title: String, val message: String) {
    SCHEDULE("课表", "课表有变动", "上课安排已更新，打开课表 App 查看。"),
    EXAMS("考试安排", "考试安排有更新", "考试安排已更新，打开课表 App 查看。"),
    GRADES("成绩", "成绩有更新", "有成绩已发布或更新，打开课表 App 查看。")
}

internal fun detectAcademicChanges(
    previousSnapshot: String,
    currentSnapshot: String,
    updatedPages: Set<String>
): Set<AcademicChange> {
    val previous = runCatching { JSONArray(previousSnapshot) }.getOrNull() ?: return emptySet()
    val previousPages = previous.objects()
        .filter { !it.optBoolean("login") && (!it.has("status") || it.optInt("status") in 200..299) }
        .associateBy { it.optString("name") }
    val currentPages = JSONArray(currentSnapshot).objects().associateBy { it.optString("name") }

    return AcademicChange.entries.filterTo(mutableSetOf()) { change ->
        if (change.pageName !in updatedPages) return@filterTo false
        val before = previousPages[change.pageName] ?: return@filterTo false
        val after = currentPages[change.pageName] ?: return@filterTo false
        when (change) {
            AcademicChange.SCHEDULE -> {
                scheduleForComparison(before).isNotEmpty() && scheduleForComparison(after).isNotEmpty() &&
                    !hasSameAcademicSchedule(before, after)
            }
            AcademicChange.EXAMS -> {
                val oldExams = parseExamItems(before.rows()).toSet()
                parseExamItems(after.rows()).toSet() != oldExams
            }
            AcademicChange.GRADES -> {
                val oldGrades = publishedGrades(before.rows())
                publishedGrades(after.rows()).any { it !in oldGrades }
            }
        }
    }
}

internal fun hasSameAcademicSchedule(before: JSONObject, after: JSONObject): Boolean =
    before.optString("term") == after.optString("term") &&
        scheduleForComparison(before) == scheduleForComparison(after)

private fun scheduleForComparison(page: JSONObject) = parseAcademicSchedulePage(page)
    .map { it.copy(rawText = "", colorIndex = -1) }
    .toSet()

private fun JSONObject.rows(): List<List<String>> = optJSONArray("rows").toRowsPreservingColumns()

private data class PublishedGrade(
    val term: String,
    val course: String,
    val courseCode: String,
    val score: String
)

private val unpublishedScores = setOf("", "-", "--", "—", "无", "未录入", "未发布", "未公布", "待公布", "暂无成绩")

private fun publishedGrades(rows: List<List<String>>): Set<PublishedGrade> {
    val headerIndex = rows.indexOfFirst { row ->
        row.any { it.contains("学期") } && row.any { it.contains("课程") }
    }
    val header = rows.getOrNull(headerIndex) ?: return emptySet()
    val termIndex = header.indexOfFirstHeader("开课学期", "学年学期", "学期")
    val courseIndex = header.indexOfFirstHeader("课程名称", "课程/环节", "课程名", "课程")
    val codeIndex = header.indexOfFirstHeader("课程编号", "课程代码")
    val scoreIndex = header.indexOfFirstHeader("成绩", "总评成绩", "最终成绩")

    return rows.drop(headerIndex + 1).mapNotNullTo(mutableSetOf()) { row ->
        val term = row.getOrNull(termIndex)?.normalizedAcademicTerm() ?: return@mapNotNullTo null
        val course = row.getOrNull(courseIndex)?.takeIf(String::isNotBlank) ?: return@mapNotNullTo null
        val score = row.getOrNull(scoreIndex)?.takeUnless(unpublishedScores::contains) ?: return@mapNotNullTo null
        PublishedGrade(
            term = term,
            course = course,
            courseCode = row.getOrNull(codeIndex).orEmpty(),
            score = score.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: score
        )
    }
}
