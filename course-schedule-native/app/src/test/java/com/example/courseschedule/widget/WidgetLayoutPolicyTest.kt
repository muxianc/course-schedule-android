package com.example.courseschedule.widget

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutPolicyTest {
    @Test
    fun tinyWidgetAlwaysShowsOneCourse() {
        // The genuinely short 2x1 widget always shows exactly one course,
        // regardless of how tall it is resized.
        assertEquals(1, widgetCourseCapacity(WidgetVariant.TINY, 80))
        assertEquals(1, widgetCourseCapacity(WidgetVariant.TINY, 230))
    }

    @Test
    fun standardTwoByTwoWidgetShowsTwoCourses() {
        // Compact and double-day variants are height-independent (their layouts
        // reserve two rows), so they always show two courses.
        assertEquals(2, widgetCourseCapacity(WidgetVariant.COMPACT, 110))
        assertEquals(2, widgetCourseCapacity(WidgetVariant.COMPACT, 180))
        assertEquals(2, widgetCourseCapacity(WidgetVariant.COMPACT, 229))
        assertEquals(2, widgetCourseCapacity(WidgetVariant.COMPACT, 0))
        assertEquals(2, widgetCourseCapacity(WidgetVariant.DOUBLE_DAY, 110))
    }

    @Test
    fun listWidgetScalesWithHeight() {
        // The list variant is the only one whose row count grows with height:
        // three rows when short, four once it is tall enough.
        assertEquals(3, widgetCourseCapacity(WidgetVariant.LIST, 150))
        assertEquals(4, widgetCourseCapacity(WidgetVariant.LIST, 230))
        assertEquals(4, widgetCourseCapacity(WidgetVariant.LIST, 260))
    }

    @Test
    fun widgetTypographyAndContentAdaptToBothWidthAndHeight() {
        val narrow = widgetLayoutProfile(minWidthDp = 110, minHeightDp = 230)
        val wide = widgetLayoutProfile(minWidthDp = 300, minHeightDp = 110)

        assertEquals(3, narrow.capacity)
        assertEquals(2, wide.capacity)
        assertEquals(12f, narrow.nameTextSp)
        assertEquals(14f, wide.nameTextSp)
        assertEquals(false, narrow.showLocation)
        assertEquals(true, wide.showLocation)
    }

    @Test
    fun eachWidgetVariantUsesItsIntendedCourseCapacity() {
        assertEquals(1, widgetCourseCapacity(WidgetVariant.TINY, minHeightDp = 80))
        assertEquals(2, widgetCourseCapacity(WidgetVariant.COMPACT, minHeightDp = 110))
        assertEquals(2, widgetCourseCapacity(WidgetVariant.DOUBLE_DAY, minHeightDp = 110))
        assertEquals(4, widgetCourseCapacity(WidgetVariant.LIST, minHeightDp = 230))
        assertEquals(3, widgetCourseCapacity(WidgetVariant.LIST, minHeightDp = 150))
    }
}
