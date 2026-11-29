package com.example.courseschedule.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class CourseColorsTest {
    @Test
    fun widgetBackgroundUsesCourseOverrideAndAutomaticFallbackInBothThemes() {
        val course = "线性代数"
        val automaticIndex = Math.floorMod(course.hashCode(), CourseColors.backgrounds.size)
        val manualIndex = (automaticIndex + 1) % CourseColors.backgrounds.size
        assertEquals(CourseColors.backgrounds[manualIndex], CourseColors.backgroundFor(course, manualIndex, false))
        assertEquals(CourseColors.darkBackgrounds[manualIndex], CourseColors.backgroundFor(course, manualIndex, true))
        assertEquals(CourseColors.backgrounds[automaticIndex], CourseColors.backgroundFor(course, -1, false))
        assertEquals(CourseColors.darkBackgrounds[automaticIndex], CourseColors.backgroundFor(course, -1, true))
    }

    @Test
    fun courseAccentsRemainReadableInLightAndDarkThemes() {
        assertPaletteContrast(CourseColors.backgrounds, CourseColors.accents)
        assertPaletteContrast(CourseColors.darkBackgrounds, CourseColors.darkAccents)
    }

    @Test
    fun darkMarkersAreDistinguishableAndReadable() {
        val markers = CourseColors.darkMarkers
        assertTrue(markers.size == CourseColors.accents.size)
        assertTrue("dark markers must all differ", markers.toSet().size == markers.size)
        markers.forEachIndexed { index, marker ->
            assertTrue(
                "Dark marker $index is too faint on its card",
                contrastRatio(marker, CourseColors.darkBackgrounds[index]) >= 4.5
            )
            // 深色页面底色与面板：活力撞色 #0F1013 / #191A1F，纸质文具 #14161B / #1A1D23
            listOf(0xFF0F1013, 0xFF191A1F, 0xFF14161B, 0xFF1A1D23).forEach { page ->
                assertTrue(contrastRatio(marker, page.toInt()) >= 4.5)
            }
        }
        // 旧的做法（darkAccents）彼此对比度只有 1.0–1.15，这里要求色条之间能明显分开
        val spread = markers.maxOf(::relativeLuminance) - markers.minOf(::relativeLuminance)
        assertTrue(spread > 0.15)
    }

    private fun assertPaletteContrast(backgrounds: IntArray, accents: IntArray) {
        assertTrue(backgrounds.size == accents.size)
        backgrounds.zip(accents).forEachIndexed { index, (background, accent) ->
            assertTrue(
                "Course color $index has insufficient contrast",
                contrastRatio(background, accent) >= 4.5
            )
        }
    }

    private fun contrastRatio(first: Int, second: Int): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        return (max(firstLuminance, secondLuminance) + 0.05) /
            (min(firstLuminance, secondLuminance) + 0.05)
    }

    private fun relativeLuminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val value = ((color shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) {
                value / 12.92
            } else {
                ((value + 0.055) / 1.055).pow(2.4)
            }
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }
}
