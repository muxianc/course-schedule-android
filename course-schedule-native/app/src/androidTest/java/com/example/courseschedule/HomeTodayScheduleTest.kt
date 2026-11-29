package com.example.courseschedule

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.ui.academic.AcademicLoginUiState
import com.example.courseschedule.ui.home.HomeScreen
import com.example.courseschedule.ui.home.HomeUiState
import com.example.courseschedule.ui.theme.CourseScheduleTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeTodayScheduleTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val monday = LocalDate.of(2026, 11, 16)
    private val wednesday = monday.plusDays(2)
    private val reportedDates = mutableListOf<LocalDate>()

    @Test
    fun openingTodayReportsWednesdayAndAllowsDaySwipe() {
        showSchedule(weekOverview = false)

        composeRule.onNodeWithText("星期三测试课").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(listOf(wednesday), reportedDates) }

        composeRule.onRoot().performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("星期四测试课").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(wednesday.plusDays(1), reportedDates.last()) }

        composeRule.onNodeWithText("今日").performClick()
        composeRule.onNodeWithText("星期三测试课").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(wednesday, reportedDates.last()) }
    }

    @Test
    fun switchingFromWeekToTodayShowsWednesdayInsteadOfMonday() {
        showSchedule(weekOverview = true)
        composeRule.runOnIdle { assertEquals(listOf(monday), reportedDates) }

        composeRule.onNodeWithText("今日").performClick()

        composeRule.onNodeWithText("星期三测试课").assertIsDisplayed()
        composeRule.onNodeWithText("星期一测试课").assertDoesNotExist()
        composeRule.runOnIdle { assertEquals(listOf(monday, wednesday), reportedDates) }
    }

    private fun showSchedule(weekOverview: Boolean) {
        val courses = listOf(
            course(1, "星期一测试课"),
            course(3, "星期三测试课"),
            course(4, "星期四测试课")
        )
        composeRule.setContent {
            CourseScheduleTheme {
                HomeScreen(
                    state = HomeUiState(
                        isLoading = false,
                        date = if (weekOverview) monday else wednesday,
                        semesterStart = monday,
                        showWeekOverview = weekOverview,
                        showEmptySections = false,
                        weekCache = mapOf(monday to courses)
                    ),
                    academicState = AcademicLoginUiState(),
                    onPageChanged = { reportedDates += it },
                    onEditCourse = {},
                    onAddCourse = { _, _, _, _ -> },
                    onSetWeekOverview = {},
                    onSettings = {},
                    onAcademicAccount = {},
                    todayDate = wednesday
                )
            }
        }
    }

    private fun course(day: Int, name: String) = CourseEntity(
        id = day.toLong(),
        name = name,
        weekday = day,
        startSection = 1,
        endSection = 2,
        startWeek = 1,
        endWeek = 16
    )
}
