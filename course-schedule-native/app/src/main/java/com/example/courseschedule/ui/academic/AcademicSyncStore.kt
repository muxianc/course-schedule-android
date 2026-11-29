package com.example.courseschedule.ui.academic

import android.content.Context
import android.os.SystemClock
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.data.settings.AcademicAutoSyncStatus
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal class AcademicSyncStore(
    private val context: Context,
    private val courses: CourseRepository,
    private val settings: SettingsRepository
) {
    private val syncMutex = Mutex()
    private var lastAutomaticAttempt: Long? = null

    suspend fun syncManually(load: suspend () -> String): AcademicSyncResult = syncMutex.withLock {
        val raw = load()
        val pages = successfulAcademicPages(raw)
        require(pages.length() > 0) {
            JSONArray(raw).objects().firstOrNull { it.optString("name") == "课表" }
                ?.let { academicScheduleRejection(it) }
                ?: "同步未完成，请检查学校网络或重新登录。原有数据已保留。"
        }
        save(pages, settings.academic.first().snapshot, automatic = false)
    }

    suspend fun syncAutomatically(trigger: AcademicCheckTrigger, load: suspend () -> String) = syncMutex.withLock {
        val state = settings.academic.first()
        if (!state.autoSyncEnabled) return@withLock
        val loginRequired = state.autoSyncStatus == AcademicAutoSyncStatus.LOGIN_REQUIRED
        if (trigger == AcademicCheckTrigger.PERIODIC && loginRequired) return@withLock
        if (trigger == AcademicCheckTrigger.CONNECTED_SESSION &&
            !state.autoSyncStatus.canRecoverWithConnectedSession
        ) return@withLock
        val now = SystemClock.elapsedRealtime()
        if (trigger != AcademicCheckTrigger.CONNECTED_SESSION &&
            lastAutomaticAttempt?.let { now - it < 60_000 } == true
        ) return@withLock
        lastAutomaticAttempt = now

        try {
            val raw = load()
            val pages = successfulAcademicPages(raw)
            if (pages.length() == 0) {
                val knownPages = JSONArray(raw).objects().associateBy { it.optString("name") }
                val allPagesRequireLogin = AcademicChange.entries.all { change ->
                    val page = knownPages[change.pageName] ?: return@all false
                    val status = page.optInt("status")
                    status == 401 || (status in 200..299 && page.optBoolean("login"))
                }
                if (allPagesRequireLogin) throw AcademicSessionExpired()
                throw IOException("No academic pages were available")
            }
            if (settings.academic.first().autoSyncEnabled) save(pages, state.snapshot, automatic = true)
        } catch (error: CancellationException) {
            // JobScheduler can interrupt a check when connectivity changes.
            lastAutomaticAttempt = null
            throw error
        } catch (_: AcademicSessionExpired) {
            if (settings.academic.first().autoSyncEnabled) {
                settings.setAcademicAutoSyncStatus(AcademicAutoSyncStatus.LOGIN_REQUIRED)
                if (!loginRequired) AcademicUpdateNotifier.notifySessionExpired(context)
            }
        } catch (_: Exception) {
            settings.setAcademicAutoSyncStatus(AcademicAutoSyncStatus.UNAVAILABLE)
            if (loginRequired) AcademicUpdateNotifier.dismissSessionExpired(context)
        }
    }

    private suspend fun save(
        pages: JSONArray,
        previous: String,
        automatic: Boolean
    ): AcademicSyncResult = withContext(Dispatchers.IO) {
        val snapshot = mergeLatestAcademicSnapshot(previous, pages.toString())
        val updatedPages = pages.objects().map { it.optString("name") }.toSet()
        val changes = detectAcademicChanges(previous, snapshot, updatedPages)
        val schedule = pages.objects().firstOrNull { it.optString("name") == "课表" }
        val oldSchedule = runCatching { JSONArray(previous) }.getOrNull()?.objects()
            ?.firstOrNull { it.optString("name") == "课表" }
        val scheduleToImport = schedule?.takeIf {
            !automatic || oldSchedule == null || !hasSameAcademicSchedule(oldSchedule, it)
        }
        val status = if (updatedPages.size == AcademicChange.entries.size) {
            AcademicAutoSyncStatus.COMPLETE
        } else {
            AcademicAutoSyncStatus.PARTIAL
        }
        withContext(NonCancellable) {
            val imported = scheduleToImport?.let { importSchedule(it, automatic) }
            logSanitizedAcademicSnapshot(snapshot)
            settings.saveAcademicSnapshot(snapshot, status)
            AcademicUpdateNotifier.dismissSessionExpired(context)
            AcademicUpdateNotifier.notify(context, changes)
            AcademicSyncResult(updatedPages, imported)
        }
    }

    private suspend fun importSchedule(page: JSONObject, automatic: Boolean): AcademicImportedSchedule? {
        val rows = page.optJSONArray("rows").toRowsPreservingColumns()
        val term = page.optString("term").ifBlank { findAcademicTerm(page.optString("title"), rows) }
            .normalizedAcademicTerm() ?: return null
        val parsed = parseAcademicSchedulePage(page)
        if (parsed.isEmpty()) return null
        val semester = settings.ensureSemester(term, inferSemesterStart(term), select = !automatic)
        courses.replaceImportedCourses(semester.id, parsed)
        return AcademicImportedSchedule(semester.name, parsed.size)
    }
}

internal class AcademicSessionExpired : IOException()

internal data class AcademicImportedSchedule(val semesterName: String, val count: Int)

internal data class AcademicSyncResult(
    val updatedPages: Set<String>,
    val importedSchedule: AcademicImportedSchedule?
)
