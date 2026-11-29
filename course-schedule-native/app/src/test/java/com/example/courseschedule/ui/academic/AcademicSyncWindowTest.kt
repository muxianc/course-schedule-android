package com.example.courseschedule.ui.academic

import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicSyncWindowTest {
    @Test fun periodicChecksUseTheCampusTimeZoneAndSkipQuietHours() {
        assertTrue(isAcademicPeriodicWindow(Instant.parse("2026-11-25T14:59:59Z")))
        assertFalse(isAcademicPeriodicWindow(Instant.parse("2026-11-25T15:00:00Z")))
        assertFalse(isAcademicPeriodicWindow(Instant.parse("2026-11-25T22:59:59Z")))
        assertTrue(isAcademicPeriodicWindow(Instant.parse("2026-11-25T23:00:00Z")))
    }
}
