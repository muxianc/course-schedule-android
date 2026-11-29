package com.example.courseschedule.domain

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Fixed time zone used to decide "today" on campus. Using the device-default
 * zone for semester-week math is incorrect for users whose system zone differs
 * from the campus zone (e.g. while travelling), so all "now" computations in the
 * schedule domain go through this zone.
 */
val CAMPUS_TIME_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

/**
 * Computes the 1-based semester week for [date]. Returns 0 when [date] is before
 * the semester start.
 */
fun calculateWeek(semesterStart: LocalDate, date: LocalDate): Int {
    val days = ChronoUnit.DAYS.between(semesterStart, date)
    return if (days < 0) 0 else (days / 7).toInt() + 1
}

/**
 * Convenience overload that derives "today" from [CAMPUS_TIME_ZONE] so callers
 * do not need to thread a [LocalDate] through. Kept separate to preserve the
 * explicit two-argument form used by tests and date-accurate queries.
 */
fun calculateWeek(semesterStart: LocalDate): Int =
    calculateWeek(semesterStart, LocalDate.now(CAMPUS_TIME_ZONE))

/** Current campus-local date. */
fun today(zone: ZoneId = CAMPUS_TIME_ZONE): LocalDate = LocalDate.now(zone)

fun weekdayText(weekday: Int): String =
    listOf("一", "二", "三", "四", "五", "六", "日")
        .getOrElse(weekday - 1) { "?" }
