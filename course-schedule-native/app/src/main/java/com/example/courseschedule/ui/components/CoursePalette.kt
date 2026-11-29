package com.example.courseschedule.ui.components

import androidx.compose.ui.graphics.Color
import com.example.courseschedule.domain.CourseColors

data class CoursePaletteColor(
    val background: Color,
    val accent: Color,
    val name: String,
    /** 区分课程用的色条 / 圆点颜色，见 CourseColors.darkMarkers。 */
    val marker: Color = accent
)

/**
 * 课程卡片调色板。
 *
 * 之前 [colors] 是 `@Composable get()`，会在每次重组时重新构建列表。
 * 现在改为普通对象属性，在对象初始化时各构建一次（浅色 / 深色各一份），
 * 调用方使用 `remember(isSystemInDarkTheme())` 记忆结果即可，避免无谓的重复分配。
 */
object CoursePalette {
    private val names = listOf(
        "珊瑚", "暖黄", "灰绿", "靛蓝", "浅蓝", "焦糖",
        "橄榄", "灰玫瑰", "紫灰", "南瓜", "青绿", "砖粉"
    )

    /** 浅色主题下的课程调色板，对象初始化时构建一次。 */
    val lightColors: List<CoursePaletteColor> = buildPalette(
        backgrounds = CourseColors.backgrounds,
        accents = CourseColors.accents,
        markers = CourseColors.accents
    )

    /** 深色主题下的课程调色板，对象初始化时构建一次。 */
    val darkColors: List<CoursePaletteColor> = buildPalette(
        backgrounds = CourseColors.darkBackgrounds,
        accents = CourseColors.darkAccents,
        markers = CourseColors.darkMarkers
    )

    /** 根据当前是否为深色主题返回对应的调色板。调用方应配合 [androidx.compose.runtime.remember] 使用。 */
    fun colors(isDarkTheme: Boolean): List<CoursePaletteColor> =
        if (isDarkTheme) darkColors else lightColors

    fun indexFor(name: String, savedIndex: Int): Int =
        CourseColors.indexFor(name, savedIndex)

    private fun buildPalette(
        backgrounds: IntArray,
        accents: IntArray,
        markers: IntArray
    ): List<CoursePaletteColor> =
        names.indices.map { index ->
            CoursePaletteColor(
                background = Color(backgrounds[index]),
                accent = Color(accents[index]),
                name = names[index],
                marker = Color(markers[index])
            )
        }
}
