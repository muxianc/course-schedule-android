package com.example.courseschedule

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class HomeSystemBackTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun systemBackFromGradesReturnsToMine() {
        openMineDetail("课程成绩")

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        assertReturnedToMine()
    }

    @Test
    fun systemBackFromExamsReturnsToMine() {
        openMineDetail("考试安排")

        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        assertReturnedToMine()
    }

    private fun openMineDetail(title: String) {
        composeRule.onNodeWithText("我的").performClick()
        composeRule.onNodeWithText(title).performClick()
        composeRule.onNodeWithContentDescription("返回我的").assertExists()
    }

    private fun assertReturnedToMine() {
        composeRule.onNodeWithText("我的教务").assertExists()
        composeRule.onNodeWithContentDescription("返回我的").assertDoesNotExist()
    }
}
