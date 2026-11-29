package com.example.courseschedule

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.courseschedule.domain.AppStyle
import com.example.courseschedule.domain.ThemeMode
import com.example.courseschedule.domain.today
import com.example.courseschedule.ui.AppLink
import com.example.courseschedule.ui.parseAppLink
import kotlinx.coroutines.flow.MutableStateFlow
import com.example.courseschedule.ui.CourseScheduleApp
import com.example.courseschedule.ui.theme.CourseScheduleTheme
import com.example.courseschedule.widget.CourseWidgetUpdater
import com.example.courseschedule.reminder.CourseReminderScheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /** 从小组件带进来、还没处理的跳转。 */
    private val pendingLink = MutableStateFlow<AppLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 旋转屏幕、进程恢复时 Intent 还是原来那个，不能再跳一次
        if (savedInstanceState == null) pendingLink.value = parseAppLink(intent?.dataString, today())
        enableEdgeToEdge()
        val settingsRepository = (application as CourseScheduleApplication).container.settingsRepository
        setContent {
            val themeMode by settingsRepository.themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val appStyle by settingsRepository.appStyle
                .collectAsStateWithLifecycle(initialValue = AppStyle.DEFAULT)
            val darkTheme = themeMode.isDark(isSystemInDarkTheme())
            // 手动选了浅色/深色时，状态栏和导航栏图标也要跟着换色
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        Color.TRANSPARENT,
                        Color.TRANSPARENT
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        LIGHT_NAV_SCRIM,
                        DARK_NAV_SCRIM
                    ) { darkTheme }
                )
                onDispose { }
            }
            val link by pendingLink.collectAsStateWithLifecycle()
            CourseScheduleTheme(darkTheme = darkTheme, style = appStyle) {
                CourseScheduleApp(
                    link = link,
                    onLinkHandled = { pendingLink.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseAppLink(intent.dataString, today())?.let { pendingLink.value = it }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            try {
                (application as CourseScheduleApplication).container.academicSyncWork.onOpen()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                android.util.Log.w("AcademicSync", "Unable to schedule the academic check")
            }
        }
    }

    override fun onResume() {
        super.onResume()
        CourseWidgetUpdater.requestUpdate(this)
        CourseReminderScheduler.requestReschedule(this)
    }

    private companion object {
        // 与 androidx.activity 默认的导航栏遮罩一致
        val LIGHT_NAV_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
        val DARK_NAV_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    }
}
