package com.example.courseschedule

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.ui.settings.SettingsScreen
import com.example.courseschedule.ui.settings.SettingsUiState
import com.example.courseschedule.ui.theme.CourseScheduleTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SettingsBackTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun backingOutOfEditedSectionTimesPromptsBeforeLeaving() {
        var exits = 0
        val originalTimes = ScheduleTime.defaults.take(2)
        val saves = mutableListOf<Pair<List<SectionTime>, Boolean>>()
        composeRule.setContent {
            CourseScheduleTheme {
                SettingsScreen(
                    state = SettingsUiState(
                        isLoading = false,
                        sectionTimes = originalTimes
                    ),
                    onSave = { _, times, _, _, weekOverview, _, _ -> saves += times to weekOverview },
                    onDeleteAllCourses = {},
                    onCreateSemester = { _, _ -> },
                    onSelectSemester = {},
                    onBack = { exits++ }
                )
            }
        }

        composeRule.onNodeWithText("本周课表").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("上课时间"))
        composeRule.onNodeWithText("上课时间").performClick()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("添加第 3 节"))
        composeRule.onNodeWithText("添加第 3 节").performClick()

        composeRule.runOnIdle {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.onNodeWithText("有未保存的修改").assertExists()
        composeRule.onNodeWithText("继续编辑").performClick()

        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.onNodeWithText("有未保存的修改").assertExists()
        composeRule.onNodeWithText("放弃修改").performClick()

        composeRule.onNodeWithText("设置").assertExists()
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("上课时间"))
        composeRule.onNodeWithText("未保存").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("返回").performClick()
        composeRule.onNodeWithText("有未保存的修改").assertExists()
        composeRule.onNodeWithText("保存并退出").performClick()

        composeRule.runOnIdle {
            assertEquals(listOf(originalTimes to true), saves)
            assertEquals(0, exits)
        }
    }
}
