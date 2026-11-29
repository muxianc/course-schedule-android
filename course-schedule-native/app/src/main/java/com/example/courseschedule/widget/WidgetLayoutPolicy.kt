package com.example.courseschedule.widget

internal enum class WidgetVariant(val supportsTomorrowPreview: Boolean) {
    TINY(supportsTomorrowPreview = true),
    COMPACT(supportsTomorrowPreview = true),
    DOUBLE_DAY(supportsTomorrowPreview = true),
    LIST(supportsTomorrowPreview = true)
}

internal data class WidgetLayoutProfile(
    val capacity: Int,
    val nameTextSp: Float,
    val detailTextSp: Float,
    val showLocation: Boolean
)

/**
 * Computes a responsive layout profile from the widget's real cell size.
 *
 * @param minWidthDp  Real [android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH] in dp.
 * @param minHeightDp Real [android.appwidget.AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT] in dp.
 *
 * Capacity is driven by height. Font sizes are based on width (narrow vs. wide) and then
 * gently corrected by height, so extremely tall (>320dp) or extremely short (<60dp)
 * widgets do not end up with biased font sizes.
 */
internal fun widgetLayoutProfile(
    minWidthDp: Int,
    minHeightDp: Int
): WidgetLayoutProfile {
    val capacity = when {
        minHeightDp in 1..99 -> 1
        minHeightDp >= 230 -> 3
        else -> 2
    }
    val narrow = minWidthDp in 1..159

    // Base font sizes come from width; height only applies a clamped correction so
    // very short or very tall widgets stay readable instead of clipping/overflowing.
    val heightFactor = when {
        minHeightDp in 1..59 -> 0.86f
        minHeightDp >= 321 -> 1.12f
        else -> 1f
    }
    val nameTextSp = (if (narrow) 12f else 14f) * heightFactor
    val detailTextSp = (if (narrow) 9f else 11f) * heightFactor
    return WidgetLayoutProfile(
        capacity = capacity,
        nameTextSp = nameTextSp.coerceIn(11f, 16f),
        detailTextSp = detailTextSp.coerceIn(8f, 13f),
        showLocation = !narrow || capacity == 1
    )
}

/**
 * Resolves how many course rows a given widget [variant] should display for the
 * supplied [minHeightDp].
 *
 * This is the single source of truth for capacity. The previous height-only
 * overload has been removed: it ignored the variant and produced results that
 * contradicted variant-specific limits (e.g. the list variant shows four rows
 * when tall, while a short list still shows three).
 */
internal fun widgetCourseCapacity(
    variant: WidgetVariant,
    minHeightDp: Int
): Int = when (variant) {
    WidgetVariant.TINY -> 1
    WidgetVariant.COMPACT,
    WidgetVariant.DOUBLE_DAY -> 2
    WidgetVariant.LIST -> if (minHeightDp >= 180) 4 else 3
}
