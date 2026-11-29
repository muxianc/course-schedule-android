package com.example.courseschedule.ui.home

import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.ui.components.CourseTimeState
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * 某一天的上课进度：哪门课在上、哪门是下一节、上完了几门。
 * 只有 [date] 是 [now] 当天时才区分状态；其他日期一律 [CourseTimeState.NONE]。
 */
internal data class DayProgress(
    val courses: List<CourseEntity>,
    val states: Map<Long, CourseTimeState>,
    val finishedCount: Int,
    val totalMinutes: Long,
    val current: CourseEntity?,
    val next: CourseEntity?,
    val isToday: Boolean
) {
    val totalCount: Int get() = courses.size

    fun stateOf(course: CourseEntity): CourseTimeState =
        states[course.id] ?: CourseTimeState.NONE
}

internal fun courseTimeRange(
    course: CourseEntity,
    sectionTimes: List<SectionTime>
): Pair<LocalTime, LocalTime>? {
    val start = ScheduleTime.startOf(sectionTimes, course.startSection) ?: return null
    val end = ScheduleTime.endOf(sectionTimes, course.endSection) ?: return null
    return if (end.isAfter(start)) start to end else null
}

internal fun dayProgress(
    courses: List<CourseEntity>,
    sectionTimes: List<SectionTime>,
    date: LocalDate,
    now: LocalDateTime
): DayProgress {
    val sorted = courses.sortedWith(
        compareBy<CourseEntity> { it.startSection }.thenBy { it.endSection }
    )
    val totalMinutes = sorted.sumOf { course ->
        courseTimeRange(course, sectionTimes)
            ?.let { (start, end) -> Duration.between(start, end).toMinutes() }
            ?: 0L
    }
    if (date != now.toLocalDate()) {
        return DayProgress(
            courses = sorted,
            states = emptyMap(),
            finishedCount = 0,
            totalMinutes = totalMinutes,
            current = null,
            next = null,
            isToday = false
        )
    }

    val time = now.toLocalTime()
    val states = mutableMapOf<Long, CourseTimeState>()
    var current: CourseEntity? = null
    var next: CourseEntity? = null
    var finished = 0
    for (course in sorted) {
        val range = courseTimeRange(course, sectionTimes)
        val state = when {
            range == null -> CourseTimeState.NONE
            !time.isBefore(range.second) -> {
                finished++
                CourseTimeState.FINISHED
            }
            !time.isBefore(range.first) -> {
                if (current == null) current = course
                CourseTimeState.IN_PROGRESS
            }
            next == null -> {
                next = course
                CourseTimeState.NEXT
            }
            else -> CourseTimeState.NONE
        }
        states[course.id] = state
    }
    return DayProgress(
        courses = sorted,
        states = states,
        finishedCount = finished,
        totalMinutes = totalMinutes,
        current = current,
        next = next,
        isToday = true
    )
}

/** 已上时长占比，0..1。 */
internal fun progressFraction(start: LocalTime, end: LocalTime, now: LocalTime): Float {
    val total = Duration.between(start, end).seconds
    if (total <= 0L) return 0f
    val passed = Duration.between(start, now).seconds
    return (passed.toFloat() / total).coerceIn(0f, 1f)
}

/** 距 [end] 还剩的分钟数，向上取整，最少 1 分钟。 */
internal fun remainingMinutes(now: LocalTime, end: LocalTime): Long {
    val seconds = Duration.between(now, end).seconds
    return ((seconds + 59) / 60).coerceAtLeast(1L)
}

internal fun formatMinutes(minutes: Long): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours > 0 && rest > 0 -> "$hours 小时 $rest 分"
        hours > 0 -> "$hours 小时"
        else -> "$rest 分钟"
    }
}
