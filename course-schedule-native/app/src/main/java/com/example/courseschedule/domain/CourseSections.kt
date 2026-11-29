package com.example.courseschedule.domain

import com.example.courseschedule.data.local.CourseEntity

internal fun mergeConsecutiveCourses(
    courses: List<CourseEntity>,
    sectionTimes: List<SectionTime>
): List<CourseEntity> = buildList {
    courses
        .sortedWith(compareBy<CourseEntity> { it.weekday }.thenBy { it.startSection }.thenBy { it.endSection })
        .forEach { course ->
            val previous = lastOrNull()
            if (
                previous != null &&
                previous.hasSameDetails(course) &&
                areSectionsContinuous(sectionTimes, previous.endSection, course.startSection)
            ) {
                this[lastIndex] = previous.copy(endSection = maxOf(previous.endSection, course.endSection))
            } else {
                add(course)
            }
        }
}

// ID and raw import text identify the source record. Section boundaries describe the span being merged.
private fun CourseEntity.hasSameDetails(other: CourseEntity): Boolean =
    name == other.name &&
        teacher == other.teacher &&
        location == other.location &&
        weekday == other.weekday &&
        startWeek == other.startWeek &&
        endWeek == other.endWeek &&
        weekType == other.weekType &&
        status == other.status &&
        colorIndex == other.colorIndex &&
        semesterId == other.semesterId
