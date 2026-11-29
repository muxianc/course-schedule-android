package com.example.courseschedule.ui.home

import com.example.courseschedule.ui.theme.Brutal
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.courseschedule.ui.icons.CalendarMonth
import com.example.courseschedule.ui.icons.Today

internal enum class HomePrimaryTab {
    TODAY,
    WEEK,
    MINE,
    GRADES,
    EXAMS
}

private val primaryBottomTabs = listOf(
    HomePrimaryTab.TODAY,
    HomePrimaryTab.WEEK,
    HomePrimaryTab.MINE
)

/**
 * 底栏与页面同为底色，顶部只有一条细线分隔；
 * 选中项的底衬是亮黄，图标在切换时带一点弹性。
 */
@Composable
internal fun HomeBottomBar(
    selectedTab: HomePrimaryTab,
    onSelectTab: (HomePrimaryTab) -> Unit
) {
    androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(
            thickness = if (Brutal.enabled) Brutal.EdgeWidth else 0.5.dp,
            color = if (Brutal.enabled) Brutal.edge else MaterialTheme.colorScheme.outlineVariant
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp
        ) {
            primaryBottomTabs.forEach { tab ->
                val selected = selectedTab == tab ||
                    (tab == HomePrimaryTab.MINE && selectedTab in listOf(
                        HomePrimaryTab.GRADES,
                        HomePrimaryTab.EXAMS
                    ))
                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.42f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "tab_icon_scale"
                )
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            modifier = Modifier.graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            }
                        )
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    alwaysShowLabel = true,
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        selectedTextColor = MaterialTheme.colorScheme.onBackground,
                        indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

private val HomePrimaryTab.label: String
    get() = when (this) {
        HomePrimaryTab.TODAY -> "今日"
        HomePrimaryTab.WEEK -> "课表"
        HomePrimaryTab.MINE -> "我的"
        HomePrimaryTab.GRADES -> "成绩"
        HomePrimaryTab.EXAMS -> "考试"
    }

private val HomePrimaryTab.icon
    get() = when (this) {
        HomePrimaryTab.TODAY -> Icons.Default.Today
        HomePrimaryTab.WEEK -> Icons.Default.CalendarMonth
        HomePrimaryTab.MINE -> Icons.Default.Person
        HomePrimaryTab.GRADES,
        HomePrimaryTab.EXAMS -> Icons.Default.Person
    }
