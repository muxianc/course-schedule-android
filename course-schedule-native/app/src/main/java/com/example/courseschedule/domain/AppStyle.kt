package com.example.courseschedule.domain

/**
 * 界面风格，与深浅色（[ThemeMode]）互相独立。保存在 DataStore 的 app_style。
 *
 * - [VIBRANT] 活力撞色：墨黑粗描边 + 硬阴影，得意黑标题。默认。
 * - [PAPER] 纸质文具：2.2.1 及以前的样子，墨水蓝 + 荧光黄，衬线标题，细描边。
 *
 * 桌面小组件同样跟随：活力撞色用 *_vibrant 布局和样式，纸质文具用 2.2.1 原样（见 widget/WidgetStyle.kt）。
 */
enum class AppStyle(val label: String) {
    VIBRANT("活力撞色"),
    PAPER("纸质文具");

    companion object {
        val DEFAULT = VIBRANT

        /** 读取保存的值；没存过或是认不出的旧值都回到默认。 */
        fun fromStored(value: String?): AppStyle = when (value) {
            "QUIZ" -> VIBRANT
            else -> entries.firstOrNull { it.name == value } ?: DEFAULT
        }
    }
}
