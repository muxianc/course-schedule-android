package com.example.courseschedule.data

import android.content.Context
import com.example.courseschedule.data.local.CourseDatabase
import com.example.courseschedule.data.remote.academic.CdutAcademicClient
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.widget.CourseWidgetUpdater
import com.example.courseschedule.reminder.CourseReminderScheduler
import com.example.courseschedule.ui.academic.AcademicSyncStore
import com.example.courseschedule.ui.academic.AcademicSyncWork

class AppContainer(context: Context) {
    private val database = CourseDatabase.getInstance(context)

    val courseRepository = CourseRepository(database) {
        // Await the widget/reminder refresh so callers (e.g. ViewModel.save)
        // only report success once the surfaces are up to date. Errors during
        // refresh must not fail the originating write, so they are swallowed.
        runCatching {
            CourseWidgetUpdater.updateAll(context.applicationContext)
            CourseReminderScheduler.reschedule(context.applicationContext)
        }
    }
    val settingsRepository = SettingsRepository(context) {
        // Await the widget/reminder refresh so Settings save surfaces report
        // success only once the widgets and reminders are up to date. Errors
        // during refresh must not fail the originating settings write.
        runCatching {
            CourseWidgetUpdater.updateAll(context.applicationContext)
            CourseReminderScheduler.reschedule(context.applicationContext)
        }
    }
    val academicClient = CdutAcademicClient()
    internal val academicSyncStore = AcademicSyncStore(context, courseRepository, settingsRepository)
    internal val academicSyncWork = AcademicSyncWork(context, settingsRepository)
}
