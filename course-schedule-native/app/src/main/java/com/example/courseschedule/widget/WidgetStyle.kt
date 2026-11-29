package com.example.courseschedule.widget

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import com.example.courseschedule.R
import com.example.courseschedule.domain.AppStyle

/**
 * 桌面小组件两种风格用到的资源，跟随 App 里「我的 · 外观 · 界面风格」。
 *
 * - 纸质文具：2.2.1 原来的小组件布局、颜色和样式（@color/widget_*、@drawable/widget_*）。
 * - 活力撞色：带 _vibrant 后缀的布局（由 scripts/gen_widget_vibrant_layouts.py 从纸质文具布局生成）、
 *   @color/widget_vibrant_*、@drawable/widget_vibrant_* 和 widget_background_*_brutal：高对比配色、墨黑描边、硬阴影、得意黑标题。
 *
 * 两套布局里的 view id 完全相同，绑定数据的代码共用，只有这里列出的资源不同。
 */
internal class WidgetStyleRes(
    val vibrant: Boolean,
    @LayoutRes val tinyLayout: Int,
    @LayoutRes val compactLayout: Int,
    @LayoutRes val doubleLayout: Int,
    @LayoutRes val listLayout: Int,
    /** 状态行、「下一节」等小字用的主色。 */
    @ColorRes val ink: Int,
    @ColorRes val textPrimary: Int,
    @ColorRes val textSecondary: Int,
    @ColorRes val tagText: Int,
    @DrawableRes val rowNormal: Int,
    @DrawableRes val rowLive: Int,
    @DrawableRes val tagLive: Int,
    @DrawableRes val tagNext: Int
) {
    @DrawableRes
    fun background(colorIndex: Int): Int = widgetBackgroundResource(colorIndex, brutal = vibrant)
}

internal val PaperWidgetRes = WidgetStyleRes(
    vibrant = false,
    tinyLayout = R.layout.course_widget_tiny,
    compactLayout = R.layout.course_widget,
    doubleLayout = R.layout.course_widget_double,
    listLayout = R.layout.course_widget_list,
    ink = R.color.widget_ink,
    textPrimary = R.color.widget_text_primary,
    textSecondary = R.color.widget_text_secondary,
    tagText = R.color.widget_tag_text,
    rowNormal = R.drawable.widget_course_row,
    rowLive = R.drawable.widget_course_row_live,
    tagLive = R.drawable.widget_tag_live,
    tagNext = R.drawable.widget_tag_next
)

internal val VibrantWidgetRes = WidgetStyleRes(
    vibrant = true,
    tinyLayout = R.layout.course_widget_tiny_vibrant,
    compactLayout = R.layout.course_widget_vibrant,
    doubleLayout = R.layout.course_widget_double_vibrant,
    listLayout = R.layout.course_widget_list_vibrant,
    ink = R.color.widget_vibrant_ink_text,
    textPrimary = R.color.widget_vibrant_text_primary,
    textSecondary = R.color.widget_vibrant_text_secondary,
    tagText = R.color.widget_vibrant_tag_text,
    rowNormal = R.drawable.widget_vibrant_course_row,
    rowLive = R.drawable.widget_vibrant_course_row_live,
    tagLive = R.drawable.widget_vibrant_tag_live,
    tagNext = R.drawable.widget_vibrant_tag_next
)

internal fun widgetStyleRes(style: AppStyle): WidgetStyleRes =
    if (style == AppStyle.VIBRANT) VibrantWidgetRes else PaperWidgetRes
