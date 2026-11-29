package com.example.courseschedule.ui.home

import com.example.courseschedule.data.settings.AcademicAutoSyncStatus
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import com.example.courseschedule.ui.academic.AcademicInfoPage
import com.example.courseschedule.ui.academic.AcademicLoginUiState
import com.example.courseschedule.ui.academic.ExamTemporalStatus
import com.example.courseschedule.ui.academic.calculateSemesterGpa
import com.example.courseschedule.ui.academic.parseExamItems
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** 「我的」页教务卡片与入口上显示的摘要。全部来自已缓存的教务数据，不发起网络请求。 */
internal data class MineSummary(
    val gradeTerm: String?,
    val semesterGpa: Double?,
    val semesterCredits: Double?,
    val pendingExamCount: Int,
    val examsWithinWeek: Int,
    val nextExamText: String?,
    val hasExams: Boolean
) {
    val gpaText: String get() = semesterGpa?.let { String.format(Locale.US, "%.2f", it) } ?: "—"

    val creditsText: String
        get() = semesterCredits?.let {
            if (it % 1.0 == 0.0) it.toInt().toString() else it.toString().trimEnd('0').trimEnd('.')
        } ?: "—"
}

internal fun mineSummary(pages: List<AcademicInfoPage>, now: LocalDateTime): MineSummary {
    // 与成绩页一致：第一个分组即默认展示的学期
    val gradeSection = pages.firstOrNull { it.name.contains("成绩") }?.sections?.firstOrNull()
    val gpa = gradeSection?.let(::calculateSemesterGpa)

    val exams = parseExamItems(pages.firstOrNull { it.name.contains("考试") }?.rows.orEmpty())
    val pending = exams
        .filter {
            val status = it.temporalStatus(now)
            status == ExamTemporalStatus.UPCOMING || status == ExamTemporalStatus.IN_PROGRESS
        }
        .sortedBy { it.startsAt() }
    val weekLimit = now.plusDays(7)
    val withinWeek = pending.count { exam ->
        exam.startsAt()?.isBefore(weekLimit) == true
    }
    val nextExamText = pending.firstOrNull()?.let { exam ->
        val start = exam.startsAt()
        val time = start?.format(DateTimeFormatter.ofPattern("M月d日 E HH:mm", Locale.CHINA))
        listOfNotNull("下一场", time, exam.courseName).joinToString(" ")
    }
    return MineSummary(
        gradeTerm = gpa?.term?.takeIf { it.isNotBlank() },
        semesterGpa = gpa?.averageGpa,
        semesterCredits = gpa?.totalCredits?.takeIf { it > 0.0 },
        pendingExamCount = pending.size,
        examsWithinWeek = withinWeek,
        nextExamText = nextExamText,
        hasExams = exams.isNotEmpty()
    )
}

/** 教务卡片标题下的一行状态。 */
internal fun academicSyncText(state: AcademicLoginUiState, now: LocalDateTime): String {
    if (state.isSyncing) return "正在同步…"
    if (state.autoSyncEnabled && state.autoSyncStatus == AcademicAutoSyncStatus.LOGIN_REQUIRED) {
        return "登录已失效，重新登录后继续自动同步"
    }
    if (state.lastSyncAt <= 0L) {
        return if (state.academicPages.isEmpty()) {
            "登录后可同步课表、成绩和考试"
        } else {
            "已有本地数据"
        }
    }
    val synced = Instant.ofEpochMilli(state.lastSyncAt).atZone(CAMPUS_TIME_ZONE).toLocalDateTime()
    val today = now.toLocalDate()
    val time = synced.format(DateTimeFormatter.ofPattern("HH:mm"))
    val whenText = when (synced.toLocalDate()) {
        today -> "今天 $time"
        today.minusDays(1) -> "昨天 $time"
        else -> if (synced.year == now.year) {
            synced.format(DateTimeFormatter.ofPattern("M月d日 HH:mm"))
        } else {
            synced.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))
        }
    }
    val suffix = when {
        state.autoSyncEnabled && state.autoSyncStatus == AcademicAutoSyncStatus.PARTIAL ->
            " · 部分内容未更新"
        state.autoSyncEnabled -> " · 自动同步已开启"
        else -> ""
    }
    return "已同步 · $whenText$suffix"
}
