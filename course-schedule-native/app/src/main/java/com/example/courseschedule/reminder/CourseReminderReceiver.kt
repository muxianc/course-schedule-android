package com.example.courseschedule.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.courseschedule.MainActivity
import com.example.courseschedule.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Builds a stable, collision-resistant notification id.
 * Prefers the unique [courseId] combined with the course date; falls back to a
 * name + section-info hash when those extras are unavailable. This prevents two
 * different courses that share the same display name from overwriting each other's
 * notification (the previous `name.hashCode()` collision).
 */
private fun computeReminderNotificationId(
    courseId: Long,
    date: String?,
    name: String,
    sectionInfo: String
): Int {
    return if (courseId > 0 && !date.isNullOrBlank()) {
        "$courseId#$date".hashCode()
    } else {
        (name + sectionInfo).hashCode()
    }
}

class CourseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        scope.launch {
            try {
                if (intent.action == CourseReminderScheduler.ACTION_REMINDER) {
                    showNotification(context, intent)
                }
                CourseReminderScheduler.reschedule(context.applicationContext)
            } catch (error: Throwable) {
                Log.e("CourseReminder", "Reminder broadcast handling failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showNotification(context: Context, intent: Intent) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        createNotificationChannel(context)
        val name = intent.getStringExtra(CourseReminderScheduler.EXTRA_NAME) ?: "课程提醒"
        val time = intent.getStringExtra(CourseReminderScheduler.EXTRA_TIME).orEmpty()
        val courseId = intent.getLongExtra(CourseReminderScheduler.EXTRA_COURSE_ID, -1L)
        val date = intent.getStringExtra(CourseReminderScheduler.EXTRA_DATE)
        val location = intent.getStringExtra(CourseReminderScheduler.EXTRA_LOCATION)
            ?.ifBlank { "地点未填写" }
            ?: "地点未填写"
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(name)
            .setContentText("$time · $location")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("时间：$time\n地点：$location")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(computeReminderNotificationId(courseId, date, name, time), notification)
    }

    companion object {
        const val CHANNEL_ID = "course_reminders"

        // Process-lifetime scope reused across broadcasts instead of allocating a new
        // CoroutineScope on every onReceive().
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun createNotificationChannel(context: Context) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "上课提醒",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "在课程开始前提醒课程名称、时间和地点"
            }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }
}
