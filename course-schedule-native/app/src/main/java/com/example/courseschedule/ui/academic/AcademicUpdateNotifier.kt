package com.example.courseschedule.ui.academic

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.courseschedule.MainActivity

internal object AcademicUpdateNotifier {
    private const val CHANNEL_ID = "academic_updates"

    fun createChannel(context: Context) {
        val channel = NotificationChannel(CHANNEL_ID, "教务变更", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "课表、考试安排和成绩有更新时提醒"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission") // Permission is checked by areNotificationsEnabled().
    fun notify(context: Context, changes: Set<AcademicChange>) {
        for (change in changes) post(context, "academic_${change.name}", change.title, change.message)
    }

    fun notifySessionExpired(context: Context) {
        post(context, "academic_session", "教务需要重新登录", "打开课表 App 的教务系统，重新登录并同步一次。")
    }

    fun dismissSessionExpired(context: Context) {
        NotificationManagerCompat.from(context).cancel("academic_session", 0)
    }

    @SuppressLint("MissingPermission") // Permission is checked by areNotificationsEnabled().
    private fun post(context: Context, tag: String, title: String, message: String) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        try {
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(title)
                .setContentText(message)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()
            manager.notify(tag, 0, notification)
        } catch (_: SecurityException) {
            // The permission may be revoked between the check and posting.
        }
    }

    fun openSettings(context: Context) {
        val action = if (NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS
        } else {
            Settings.ACTION_APP_NOTIFICATION_SETTINGS
        }
        context.startActivity(
            Intent(action)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
        )
    }
}
