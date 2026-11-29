package com.example.courseschedule.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortCourseLocationTest {
    @Test
    fun showsTheRoomCodeWithoutCampusAndLabNotes() {
        assertEquals("综A211", shortCourseLocation("（宜）综A211（绘画基础实验室）"))
        assertEquals("甲A311", shortCourseLocation("(宜）甲A311"))
        assertEquals("综A207", shortCourseLocation("综A207(网络与互联技术实验室)"))
        assertEquals("丙102", shortCourseLocation("丙102"))
    }

    @Test
    fun handlesNestedNotesAndKeepsLocationsWithoutASeparateRoomCode() {
        assertEquals("A101", shortCourseLocation("A101（实验室（东区））"))
        assertEquals("线上", shortCourseLocation("（线上）"))
        assertEquals("", shortCourseLocation(" "))
    }
}
