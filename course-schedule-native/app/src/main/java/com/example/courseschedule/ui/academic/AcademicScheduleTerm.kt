package com.example.courseschedule.ui.academic

import java.time.LocalDate

/** Calendar ceiling for automatic imports; a published dropdown option is not a course schedule. */
internal fun currentAcademicTerm(today: LocalDate = LocalDate.now()): String = when {
    today.monthValue >= 8 -> "${today.year}-${today.year + 1}-1"
    today.monthValue >= 2 -> "${today.year - 1}-${today.year}-2"
    else -> "${today.year - 1}-${today.year}-1"
}

internal fun isFutureAcademicTerm(term: String, today: LocalDate = LocalDate.now()): Boolean {
    val match = Regex("""^(20\d{2})-(20\d{2})-([123])$""").matchEntire(term) ?: return false
    val year = match.groupValues[1].toInt()
    val part = match.groupValues[3].toInt()
    val current = currentAcademicTerm(today).split('-')
    // Summer terms belong after spring, but before the following autumn.
    val ceiling = current[0].toInt() * 10 + if (today.monthValue == 7) 3 else current[2].toInt()
    return year * 10 + part > ceiling
}
