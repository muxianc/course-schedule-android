package com.example.courseschedule.domain

/**
 * 课程卡片调色板（12 色，色相拉开、明度接近、低饱和，色弱友好）。
 *
 * 与主题色（主色蓝 / 亮黄）分离，只用于区分"是哪门课"。
 *
 * 浅色：背景是主色混入浅底的粉彩，强调色（文字 / 书签）是同色相加深，
 *   对比度 5.2–6.9:1。
 * 深色：背景是浅色强调色以 34% 混入深色桌面（保留色相、明度低），
 *   强调色是浅色背景提亮后的粉彩，对比度 10.4–11.6:1。
 *
 * 每一对都通过 WCAG AA（>=4.5:1）校验（见 CourseColorsTest）。
 *
 * 顺序：珊瑚 / 暖黄 / 灰绿 / 靛蓝 / 浅蓝 / 焦糖 / 橄榄 / 灰玫瑰 / 紫灰 / 南瓜 / 青绿 / 砖粉
 */
object CourseColors {
    val backgrounds = intArrayOf(
        0xFFF8D3C6.toInt(),
        0xFFF6E8B1.toInt(),
        0xFFD6E6D6.toInt(),
        0xFFD3D9F0.toInt(),
        0xFFD4E8F0.toInt(),
        0xFFE9D5BC.toInt(),
        0xFFDDE0B8.toInt(),
        0xFFE6D5DB.toInt(),
        0xFFDED3EA.toInt(),
        0xFFF9CFA3.toInt(),
        0xFFC6E5DF.toInt(),
        0xFFEBCBC6.toInt()
    )

    val accents = intArrayOf(
        0xFF8A3A22.toInt(),
        0xFF6B5300.toInt(),
        0xFF2F5B3F.toInt(),
        0xFF2E3F86.toInt(),
        0xFF1F5870.toInt(),
        0xFF6B4A2A.toInt(),
        0xFF4A5516.toInt(),
        0xFF6E4A5C.toInt(),
        0xFF5A3F7A.toInt(),
        0xFF82440F.toInt(),
        0xFF1B5A52.toInt(),
        0xFF85332B.toInt()
    )

    val darkBackgrounds = intArrayOf(
        0xFF402723.toInt(),
        0xFF362F17.toInt(),
        0xFF21322D.toInt(),
        0xFF212945.toInt(),
        0xFF1C313D.toInt(),
        0xFF362C25.toInt(),
        0xFF2A301F.toInt(),
        0xFF372C36.toInt(),
        0xFF302941.toInt(),
        0xFF3D2A1C.toInt(),
        0xFF1A3233.toInt(),
        0xFF3E2426.toInt()
    )

    val darkAccents = intArrayOf(
        0xFFFAE0D7.toInt(),
        0xFFF9EFC8.toInt(),
        0xFFE2EEE2.toInt(),
        0xFFE0E4F4.toInt(),
        0xFFE1EFF4.toInt(),
        0xFFF0E2D0.toInt(),
        0xFFE7E9CD.toInt(),
        0xFFEEE2E6.toInt(),
        0xFFE8E0F0.toInt(),
        0xFFFBDDBF.toInt(),
        0xFFD7EDE9.toInt(),
        0xFFF1DBD7.toInt()
    )

    /**
     * 深色主题下的课程「身份色」：中等明度、色相与浅色一致。
     * 用于书签色条、周课表色条、颜色选择圆点和深色桌面小组件。
     * [darkAccents] 是深色卡片上的文字色，12 种都接近白色，彼此分不开，不能拿来区分课程。
     * 每一种在 [darkBackgrounds] 和深色页面上对比度都 >= 4.5:1（见 CourseColorsTest）。
     */
    val darkMarkers = intArrayOf(
        0xFFE0876A.toInt(),
        0xFFD8B64D.toInt(),
        0xFF7DB08A.toInt(),
        0xFF8E9CE6.toInt(),
        0xFF68B2D4.toInt(),
        0xFFC99A6B.toInt(),
        0xFFA9B65A.toInt(),
        0xFFC98AA2.toInt(),
        0xFFA88ECF.toInt(),
        0xFFE2964C.toInt(),
        0xFF5DB9A8.toInt(),
        0xFFDB8379.toInt()
    )

    fun indexFor(name: String, savedIndex: Int): Int =
        savedIndex.takeIf { it in accents.indices }
            ?: Math.floorMod(name.hashCode(), accents.size)

    fun backgroundFor(name: String, savedIndex: Int, darkTheme: Boolean): Int =
        (if (darkTheme) darkBackgrounds else backgrounds)[indexFor(name, savedIndex)]

    /** 区分课程用的颜色：浅色下就是强调色，深色下用 [darkMarkers]。 */
    fun markerFor(name: String, savedIndex: Int, darkTheme: Boolean = false): Int =
        (if (darkTheme) darkMarkers else accents)[indexFor(name, savedIndex)]

    fun accentFor(name: String, savedIndex: Int, darkTheme: Boolean = false): Int =
        (if (darkTheme) darkAccents else accents)[indexFor(name, savedIndex)]
}
