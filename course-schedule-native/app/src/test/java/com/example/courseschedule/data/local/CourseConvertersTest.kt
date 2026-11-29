package com.example.courseschedule.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class CourseConvertersTest {
    private val converters = CourseConverters()

    @Test
    fun unknownDatabaseValuesUseSafeDefaults() {
        assertEquals(WeekType.ALL, converters.stringToWeekType("UNKNOWN"))
        assertEquals(CourseStatus.MANUAL, converters.stringToStatus("UNKNOWN"))
    }
}
