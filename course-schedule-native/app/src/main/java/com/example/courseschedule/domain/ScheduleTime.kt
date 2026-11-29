package com.example.courseschedule.domain

import java.time.Duration
import java.time.LocalTime

data class SectionTime(
    val section: Int,
    val start: LocalTime,
    val end: LocalTime
)

object ScheduleTime {
    val defaults = listOf(
        SectionTime(1, LocalTime.of(8, 10), LocalTime.of(8, 55)),
        SectionTime(2, LocalTime.of(9, 0), LocalTime.of(9, 45)),
        SectionTime(3, LocalTime.of(10, 15), LocalTime.of(11, 0)),
        SectionTime(4, LocalTime.of(11, 5), LocalTime.of(11, 50)),
        SectionTime(5, LocalTime.of(14, 30), LocalTime.of(15, 15)),
        SectionTime(6, LocalTime.of(15, 20), LocalTime.of(16, 5)),
        SectionTime(7, LocalTime.of(16, 25), LocalTime.of(17, 10)),
        SectionTime(8, LocalTime.of(17, 15), LocalTime.of(18, 0)),
        SectionTime(9, LocalTime.of(19, 10), LocalTime.of(19, 55)),
        SectionTime(10, LocalTime.of(20, 0), LocalTime.of(20, 45)),
        SectionTime(11, LocalTime.of(20, 50), LocalTime.of(21, 35))
    )

    fun startOf(sectionTimes: List<SectionTime>, section: Int): LocalTime? =
        sectionTimes.firstOrNull { it.section == section }?.start

    fun endOf(sectionTimes: List<SectionTime>, section: Int): LocalTime? =
        sectionTimes.firstOrNull { it.section == section }?.end

    fun rangeText(
        sectionTimes: List<SectionTime>,
        startSection: Int,
        endSection: Int
    ): String {
        val start = startOf(sectionTimes, startSection) ?: return "时间未设置"
        val end = endOf(sectionTimes, endSection) ?: return "时间未设置"
        return "%02d:%02d-%02d:%02d".format(start.hour, start.minute, end.hour, end.minute)
    }
}

fun areSectionsContinuous(
    sectionTimes: List<SectionTime>,
    previousEndSection: Int,
    nextStartSection: Int,
    maximumBreakMinutes: Long = 30
): Boolean {
    if (nextStartSection <= previousEndSection) return true
    if (nextStartSection != previousEndSection + 1) return false
    val previousEnd = ScheduleTime.endOf(sectionTimes, previousEndSection) ?: return false
    val nextStart = ScheduleTime.startOf(sectionTimes, nextStartSection) ?: return false
    return Duration.between(previousEnd, nextStart).toMinutes() in 0..maximumBreakMinutes
}
