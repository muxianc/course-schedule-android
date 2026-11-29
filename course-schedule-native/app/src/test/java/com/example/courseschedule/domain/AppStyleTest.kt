package com.example.courseschedule.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class AppStyleTest {
    @Test
    fun missingOrUnknownValueFallsBackToDefault() {
        assertEquals(AppStyle.VIBRANT, AppStyle.DEFAULT)
        assertEquals(AppStyle.DEFAULT, AppStyle.fromStored(null))
        assertEquals(AppStyle.DEFAULT, AppStyle.fromStored(""))
        assertEquals(AppStyle.DEFAULT, AppStyle.fromStored("NEON"))
        assertEquals(AppStyle.VIBRANT, AppStyle.fromStored("QUIZ"))
    }

    @Test
    fun storedNamesRoundTrip() {
        AppStyle.entries.forEach { style ->
            assertEquals(style, AppStyle.fromStored(style.name))
        }
    }

    @Test
    fun labelsAreDistinct() {
        assertEquals(AppStyle.entries.size, AppStyle.entries.map { it.label }.toSet().size)
    }
}
