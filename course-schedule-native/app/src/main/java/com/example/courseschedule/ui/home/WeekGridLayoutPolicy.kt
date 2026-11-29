package com.example.courseschedule.ui.home

internal data class WeekGridMetrics(
    val axisWidthDp: Float,
    val dayWidthDp: Float,
    val headerHeightDp: Float,
    val sectionHeightDp: Float,
    val courseFontSp: Float
)

internal fun weekGridMetrics(
    availableWidthDp: Float,
    availableHeightDp: Float,
    sectionCount: Int,
    dayCount: Int = 7
): WeekGridMetrics {
    val safeWidth = availableWidthDp.coerceAtLeast(280f)
    val safeHeight = availableHeightDp.coerceAtLeast(240f)
    val axisWidth = when {
        safeWidth < 360f -> 36f
        safeWidth < 500f -> 40f
        else -> 48f
    }
    val headerHeight = if (safeHeight < 560f) 44f else 52f
    val dayWidth = (safeWidth - axisWidth) / dayCount.coerceIn(1, 7)
    val sectionHeight = if (sectionCount > 0) {
        (safeHeight - headerHeight) / sectionCount
    } else {
        safeHeight - headerHeight
    }
    val fontSize = when {
        dayWidth < 40f -> 8f
        dayWidth < 48f -> 9f
        dayWidth < 60f -> 10f
        else -> 11f
    }
    return WeekGridMetrics(
        axisWidthDp = axisWidth,
        dayWidthDp = dayWidth,
        headerHeightDp = headerHeight,
        sectionHeightDp = sectionHeight,
        courseFontSp = fontSize
    )
}
