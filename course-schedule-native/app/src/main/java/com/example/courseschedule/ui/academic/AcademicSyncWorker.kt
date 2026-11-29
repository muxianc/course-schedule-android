package com.example.courseschedule.ui.academic

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.await
import androidx.work.workDataOf
import com.example.courseschedule.CourseScheduleApplication
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class AcademicSyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val trigger = when {
            inputData.getBoolean(PERIODIC_CHECK, false) -> AcademicCheckTrigger.PERIODIC
            else -> AcademicCheckTrigger.APP_OPEN
        }
        if (trigger == AcademicCheckTrigger.PERIODIC && !isAcademicPeriodicWindow(Instant.now())) {
            return Result.success()
        }
        val app = applicationContext as CourseScheduleApplication
        app.container.academicSyncStore.syncAutomatically(trigger) { loadAcademicInBackground(applicationContext) }
        return Result.success()
    }
}

internal enum class AcademicCheckTrigger { PERIODIC, APP_OPEN, CONNECTED_SESSION }

private const val PERIODIC_CHECK = "periodic_check"

internal fun isAcademicPeriodicWindow(now: Instant): Boolean =
    now.atZone(CAMPUS_TIME_ZONE).hour in 7..22

internal class AcademicSyncWork(
    private val context: Context,
    private val settings: SettingsRepository
) {
    private val schedulingMutex = Mutex()
    private val manager get() = WorkManager.getInstance(context)
    private val networkAvailable = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    suspend fun setEnabled(enabled: Boolean) = schedulingMutex.withLock {
        if (settings.academic.first().autoSyncEnabled == enabled) return@withLock
        if (enabled) {
            enqueuePeriodic()
            settings.setAcademicAutoSyncEnabled(true)
            enqueueCheck()
        } else {
            settings.setAcademicAutoSyncEnabled(false)
            manager.cancelUniqueWork(ON_OPEN_WORK).await()
            manager.cancelUniqueWork(PERIODIC_WORK).await()
        }
    }

    suspend fun onOpen() = schedulingMutex.withLock {
        val state = settings.academic.first()
        if (!state.autoSyncEnabled) return@withLock
        enqueuePeriodic()
        enqueueCheck()
    }

    private suspend fun enqueuePeriodic() {
        val request = PeriodicWorkRequestBuilder<AcademicSyncWorker>(6, TimeUnit.HOURS)
            .setInitialDelay(6, TimeUnit.HOURS)
            .setInputData(workDataOf(PERIODIC_CHECK to true))
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()
        manager.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request).await()
    }

    private suspend fun enqueueCheck() {
        val request = OneTimeWorkRequestBuilder<AcademicSyncWorker>()
            .setConstraints(networkAvailable)
            .build()
        manager.enqueueUniqueWork(ON_OPEN_WORK, ExistingWorkPolicy.KEEP, request).await()
    }

    private companion object {
        const val PERIODIC_WORK = "academic_periodic_sync"
        const val ON_OPEN_WORK = "academic_sync_on_open"
    }
}
