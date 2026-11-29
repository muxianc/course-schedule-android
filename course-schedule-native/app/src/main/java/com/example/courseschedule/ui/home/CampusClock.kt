package com.example.courseschedule.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

/**
 * 首页用的「现在」，精确到分钟。
 *
 * 不用协程 delay 循环，而是监听系统每分钟一次的 ACTION_TIME_TICK，
 * 以及改时间 / 改时区 / 跨天广播；页面恢复到前台时再校正一次。
 * 这样息屏时不占资源，Compose 测试里也不会留下无限循环的协程。
 */
@Composable
internal fun rememberCampusNow(): LocalDateTime {
    val context = LocalContext.current
    var now by remember { mutableStateOf(campusNow()) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                now = campusNow()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        // 系统广播不受 NOT_EXPORTED 限制，仍可正常收到。
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        now = campusNow()
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    LifecycleResumeEffect(Unit) {
        now = campusNow()
        onPauseOrDispose { }
    }
    return now
}

private fun campusNow(): LocalDateTime =
    LocalDateTime.now(CAMPUS_TIME_ZONE).truncatedTo(ChronoUnit.MINUTES)
