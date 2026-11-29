package com.example.courseschedule.widget

import com.example.courseschedule.R
import com.example.courseschedule.domain.AppStyle

/**
 * 桌面小组件的 8 种背景色。序号即 DataStore 里保存的 widget_color_index（0–7），
 * 顺序沿用 2.1.6（蓝、绿、橙、紫、青、粉、黄、靛），老用户升级后仍是同一色系。
 *
 * [light] / [dark] 是纸质文具的颜色，必须与 res/drawable(-night)/widget_background_*.xml 一致；
 * [vibrantLight] / [vibrantDark] 是活力撞色的颜色，必须与 widget_background_*_brutal.xml 一致。
 * 只有第 0 种（墨水蓝 / 亮蓝）和第 6 种（暖黄）两种风格不同，其余相同。
 */
internal data class WidgetTheme(
    val name: String,
    val light: Long,
    val dark: Long,
    val vibrantName: String = name,
    val vibrantLight: Long = light,
    val vibrantDark: Long = dark
) {
    fun name(style: AppStyle): String = if (style == AppStyle.VIBRANT) vibrantName else name

    fun color(style: AppStyle, darkTheme: Boolean): Long = when {
        style == AppStyle.VIBRANT && darkTheme -> vibrantDark
        style == AppStyle.VIBRANT -> vibrantLight
        darkTheme -> dark
        else -> light
    }
}

internal val WidgetThemes = listOf(
    WidgetTheme("墨水蓝", 0xFFE8EDF6, 0xFF1F2839, vibrantName = "亮蓝", vibrantLight = 0xFFE6ECFF, vibrantDark = 0xFF1D2547),
    WidgetTheme("灰绿", 0xFFE5EEE6, 0xFF1C2B25),
    WidgetTheme("焦糖", 0xFFF3EADF, 0xFF2D251C),
    WidgetTheme("紫灰", 0xFFECE8F3, 0xFF272037),
    WidgetTheme("青绿", 0xFFE1EEEB, 0xFF172C2D),
    WidgetTheme("灰玫瑰", 0xFFF3E6E9, 0xFF2F1F27),
    WidgetTheme("暖黄", 0xFFF5EFD6, 0xFF2B2717, vibrantLight = 0xFFFFF3CF, vibrantDark = 0xFF382E14),
    WidgetTheme("靛蓝", 0xFFE4E7F5, 0xFF20253F)
)

/**
 * 小组件背景。[brutal] 为 true（界面风格是活力撞色）时用带墨黑描边和硬阴影的 *_brutal 版本，
 * 底色与普通版相同。
 */
internal fun widgetBackgroundResource(index: Int, brutal: Boolean = false): Int = if (brutal) {
    when (index) {
        1 -> R.drawable.widget_background_green_brutal
        2 -> R.drawable.widget_background_orange_brutal
        3 -> R.drawable.widget_background_purple_brutal
        4 -> R.drawable.widget_background_cyan_brutal
        5 -> R.drawable.widget_background_pink_brutal
        6 -> R.drawable.widget_background_yellow_brutal
        7 -> R.drawable.widget_background_indigo_brutal
        else -> R.drawable.widget_background_blue_brutal
    }
} else {
    when (index) {
        1 -> R.drawable.widget_background_green
        2 -> R.drawable.widget_background_orange
        3 -> R.drawable.widget_background_purple
        4 -> R.drawable.widget_background_cyan
        5 -> R.drawable.widget_background_pink
        6 -> R.drawable.widget_background_yellow
        7 -> R.drawable.widget_background_indigo
        else -> R.drawable.widget_background_blue
    }
}
