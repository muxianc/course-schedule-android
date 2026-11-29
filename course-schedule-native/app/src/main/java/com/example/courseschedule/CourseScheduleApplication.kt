package com.example.courseschedule

import android.app.Application
import com.example.courseschedule.data.AppContainer
import com.example.courseschedule.reminder.CourseReminderReceiver
import com.example.courseschedule.ui.academic.AcademicUpdateNotifier

class CourseScheduleApplication : Application() {
    val container: AppContainer by lazy {
        AppContainer(this)
    }

    override fun onCreate() {
        super.onCreate()
        CourseReminderReceiver.createNotificationChannel(this)
        AcademicUpdateNotifier.createChannel(this)
    }
}
