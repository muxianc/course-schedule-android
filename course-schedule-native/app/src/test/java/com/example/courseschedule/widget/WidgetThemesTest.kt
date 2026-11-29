package com.example.courseschedule.widget

import com.example.courseschedule.domain.AppStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetThemesTest {
    @Test
    fun eightThemesMatchStoredIndexRange() {
        // SettingsRepository 把 widget_color_index 限制在 0..7
        assertEquals(8, WidgetThemes.size)
        AppStyle.entries.forEach { style ->
            assertEquals(style.name, WidgetThemes.size, WidgetThemes.map { it.name(style) }.toSet().size)
        }
    }

    @Test
    fun darkThemesStayDarkEnoughForLightText() {
        WidgetThemes.forEach { theme ->
            // 纸质文具深色正文 #E6E8EC、活力撞色深色正文 #F1F1F3，在背景上都需 >= 7:1
            assertTrue(theme.name, contrast(0xFFE6E8EC, theme.color(AppStyle.PAPER, darkTheme = true)) >= 7.0)
            assertTrue(theme.vibrantName, contrast(0xFFF1F1F3, theme.color(AppStyle.VIBRANT, darkTheme = true)) >= 7.0)
        }
    }

    @Test
    fun lightThemesKeepDarkTextReadable() {
        WidgetThemes.forEach { theme ->
            // 活力撞色浅色正文 #14151A、次要文字 #5F626C
            assertTrue(theme.vibrantName, contrast(0xFF14151A, theme.color(AppStyle.VIBRANT, darkTheme = false)) >= 7.0)
            assertTrue(theme.vibrantName, contrast(0xFF5F626C, theme.color(AppStyle.VIBRANT, darkTheme = false)) >= 4.5)
        }
    }

    @Test
    fun onlyBlueAndYellowDifferBetweenStyles() {
        WidgetThemes.forEachIndexed { index, theme ->
            val differs = theme.color(AppStyle.VIBRANT, false) != theme.color(AppStyle.PAPER, false)
            assertEquals("theme $index", index == 0 || index == 6, differs)
        }
    }

    @Test
    fun styleResourcesAreDistinct() {
        assertTrue(VibrantWidgetRes.vibrant)
        assertTrue(!PaperWidgetRes.vibrant)
        assertTrue(VibrantWidgetRes.compactLayout != PaperWidgetRes.compactLayout)
        assertTrue(VibrantWidgetRes.background(0) != PaperWidgetRes.background(0))
        assertEquals(VibrantWidgetRes, widgetStyleRes(AppStyle.VIBRANT))
        assertEquals(PaperWidgetRes, widgetStyleRes(AppStyle.PAPER))
    }

    private fun contrast(first: Long, second: Long): Double {
        val a = luminance(first.toInt())
        val b = luminance(second.toInt())
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun luminance(color: Int): Double =
        0.2126 * channel(color, 16) + 0.7152 * channel(color, 8) + 0.0722 * channel(color, 0)

    private fun channel(color: Int, shift: Int): Double {
        val value = ((color shr shift) and 0xFF) / 255.0
        return if (value <= 0.04045) value / 12.92 else Math.pow((value + 0.055) / 1.055, 2.4)
    }
}
