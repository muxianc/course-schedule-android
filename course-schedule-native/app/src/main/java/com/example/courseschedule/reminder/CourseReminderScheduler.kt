package com.example.courseschedule.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.courseschedule.data.local.CourseDatabase
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.WeekType
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.calculateWeek
import com.example.courseschedule.domain.mergeConsecutiveCourses
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

data class CourseReminderEvent(
    val courseId: Long,
    val name: String,
    val location: String,
    val startSection: Int,
    val endSection: Int,
    val startAt: LocalDateTime,
    val notifyAt: LocalDateTime
)

object CourseReminderScheduler {
    const val ACTION_REMINDER = "com.example.courseschedule.action.COURSE_REMINDER"
    const val EXTRA_NAME = "course_name"
    const val EXTRA_LOCATION = "course_location"
    const val EXTRA_TIME = "course_time"
    const val EXTRA_COURSE_ID = "course_id"
    const val EXTRA_DATE = "course_date"
    private const val REQUEST_CODE = 6201
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun requestReschedule(context: Context) {
        scope.launch {
            reschedule(context.applicationContext)
        }
    }

    suspend fun reschedule(context: Context) {
        val appContext = context.applicationContext
        val settings = SettingsRepository(appContext)
        val enabled = settings.reminderEnabled.first()
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        val pendingIntent = reminderPendingIntent(appContext, null)
        alarmManager.cancel(pendingIntent)
        if (!enabled) return

        val semester = settings.activeSemester.first()
        val semesterStart = semester.startDate
        val sectionTimes = settings.sectionTimes.first()
        val minutes = settings.reminderMinutes.first()
        val courses = CourseDatabase.getInstance(appContext)
            .courseDao()
            .getAll(semester.id)
        val event = findNextReminder(
            courses = courses,
            sectionTimes = sectionTimes,
            semesterStart = semesterStart,
            reminderMinutes = minutes,
            now = LocalDateTime.now(CAMPUS_TIME_ZONE)
        ) ?: return

        val intent = Intent(appContext, CourseReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_NAME, event.name)
            putExtra(EXTRA_LOCATION, event.location)
            putExtra(EXTRA_TIME, ScheduleTime.rangeText(
                sectionTimes,
                event.startSection,
                event.endSection
            ))
            putExtra(EXTRA_COURSE_ID, event.courseId)
            putExtra(EXTRA_DATE, event.startAt.toLocalDate().toString())
        }
        val eventPendingIntent = reminderPendingIntent(appContext, intent)
        val triggerAt = event.notifyAt
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val exactAllowed =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        if (exactAllowed) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                eventPendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                eventPendingIntent
            )
        }
        Log.i(
            "CourseReminder",
            "Scheduled ${event.name} at ${event.notifyAt}, " +
                "lead=${minutes}min exact=$exactAllowed sections=" +
                "${event.startSection}-${event.endSection}"
        )
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java)
            .cancel(reminderPendingIntent(context.applicationContext, null))
    }

    private fun reminderPendingIntent(context: Context, source: Intent?): PendingIntent {
        val intent = source ?: Intent(context, CourseReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

internal fun findNextReminder(
    courses: List<CourseEntity>,
    sectionTimes: List<SectionTime>,
    semesterStart: LocalDate,
    reminderMinutes: Int,
    now: LocalDateTime
): CourseReminderEvent? {
    val leadMinutes = reminderMinutes.coerceIn(0, 120).toLong()
    return (0L..42L).asSequence()
        .map { now.toLocalDate().plusDays(it) }
        .flatMap { date ->
            val week = calculateWeek(semesterStart, date)
            mergeConsecutiveCourses(
                courses.filter { it.matches(week, date.dayOfWeek.value) },
                sectionTimes
            ).asSequence()
                .mapNotNull { block ->
                    val start = ScheduleTime.startOf(sectionTimes, block.startSection)
                        ?: return@mapNotNull null
                    val startAt = date.atTime(start)
                    val notifyAt = startAt.minusMinutes(leadMinutes)
                    if (notifyAt.isBefore(now)) return@mapNotNull null
                    CourseReminderEvent(
                        courseId = block.id,
                        name = block.name,
                        location = block.location,
                        startSection = block.startSection,
                        endSection = block.endSection,
                        startAt = startAt,
                        notifyAt = notifyAt
                    )
                }
        }
        .minByOrNull { it.notifyAt }
}

private fun CourseEntity.matches(week: Int, targetWeekday: Int): Boolean =
    weekday == targetWeekday &&
        week in startWeek..endWeek &&
        when (weekType) {
            WeekType.ALL -> true
            WeekType.SINGLE -> week % 2 == 1
            WeekType.DOUBLE -> week % 2 == 0
        }
