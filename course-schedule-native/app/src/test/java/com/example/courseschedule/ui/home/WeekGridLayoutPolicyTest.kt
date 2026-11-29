package com.example.courseschedule.ui.home

import org.junit.Assert.assertTrue
import org.junit.Test

class WeekGridLayoutPolicyTest {
    @Test
    fun compactPhoneFitsAllSevenDaysWithoutHorizontalScrolling() {
        val metrics = weekGridMetrics(
            availableWidthDp = 360f,
            availableHeightDp = 620f,
            sectionCount = 12
        )

        assertTrue(metrics.axisWidthDp + metrics.dayWidthDp * 7 <= 360.01f)
        assertTrue(metrics.headerHeightDp + metrics.sectionHeightDp * 12 <= 620.01f)
        assertTrue(metrics.courseFontSp in 8f..11f)
    }

    @Test
    fun largerPhoneUsesExtraSpaceForReadability() {
        val compact = weekGridMetrics(360f, 620f, 12)
        val large = weekGridMetrics(480f, 800f, 12)

        assertTrue(large.dayWidthDp > compact.dayWidthDp)
        assertTrue(large.sectionHeightDp > compact.sectionHeightDp)
        assertTrue(large.courseFontSp >= compact.courseFontSp)
    }
}
