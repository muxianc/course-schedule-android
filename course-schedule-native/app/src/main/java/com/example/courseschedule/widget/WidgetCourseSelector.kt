package com.example.courseschedule.widget

import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import java.time.LocalTime

internal data class WidgetAgenda(
    val dayLabel: String,
    val courses: List<CourseEntity>
)

internal fun visibleWidgetCourses(
    courses: List<CourseEntity>,
    sectionTimes: List<SectionTime>,
    now: LocalTime
): List<CourseEntity> = courses.filter { course ->
    val end = ScheduleTime.endOf(sectionTimes, course.endSection)
    end == null || !end.isBefore(now)
}

/** 小组件里每一行课程相对「现在」的状态。 */
internal enum class WidgetRowKind {
    /** 正在上课 */
    LIVE,
    /** 今天接下来的第一节 */
    NEXT,
    /** 今天之后的课 */
    LATER,
    /** 明天的课 */
    TOMORROW
}

/**
 * 给一组课程（已按节次排序）标出上课中 / 下一节。[now] 为 null 表示这些是明天的课。
 * 正在上课时，下一节仍然标出来，方便课间直接看到接下来去哪。
 */
internal fun widgetRowKinds(
    courses: List<CourseEntity>,
    sectionTimes: List<SectionTime>,
    now: LocalTime?
): List<WidgetRowKind> {
    if (now == null) return courses.map { WidgetRowKind.TOMORROW }
    var nextMarked = false
    return courses.map { course ->
        val start = ScheduleTime.startOf(sectionTimes, course.startSection)
        val end = ScheduleTime.endOf(sectionTimes, course.endSection)
        when {
            start != null && end != null && !now.isBefore(start) && !now.isAfter(end) -> WidgetRowKind.LIVE
            !nextMarked && start != null && now.isBefore(start) -> {
                nextMarked = true
                WidgetRowKind.NEXT
            }
            else -> WidgetRowKind.LATER
        }
    }
}

private val WidgetBracketNote = Regex("[（(][^（）()]*[）)]")

/** 去掉括号里的补充（校区、上下册等），小组件宽度有限；去完为空时保留原文。 */
internal fun widgetCleanText(text: String): String =
    text.replace(WidgetBracketNote, "").trim().ifBlank { text.trim() }

internal fun LocalTime.widgetClock(): String = "%02d:%02d".format(hour, minute)

/** 今天没有（剩余）课时，告诉用户下次什么时候上。 */
internal fun widgetNextLine(
    tomorrowCourses: List<CourseEntity>,
    sectionTimes: List<SectionTime>
): String {
    val first = tomorrowCourses.firstOrNull() ?: return "明天也没有课"
    val start = ScheduleTime.startOf(sectionTimes, first.startSection)
    return listOfNotNull("明天", start?.widgetClock(), widgetCleanText(first.name)).joinToString(" ")
}

internal fun widgetAgenda(
    todayRemaining: List<CourseEntity>,
    tomorrowCourses: List<CourseEntity>,
    supportsTomorrowPreview: Boolean,
    capacity: Int
): WidgetAgenda {
    val useTomorrow = todayRemaining.isEmpty() &&
        supportsTomorrowPreview &&
        tomorrowCourses.isNotEmpty()
    return WidgetAgenda(
        dayLabel = if (useTomorrow) "明日" else "今日",
        courses = (if (useTomorrow) tomorrowCourses else todayRemaining).take(capacity)
    )
}
