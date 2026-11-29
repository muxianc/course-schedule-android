package com.example.courseschedule.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.courseschedule.data.settings.settingsDataStore
import com.example.courseschedule.data.settings.AcademicAutoSyncStatus
import com.example.courseschedule.data.settings.AcademicStoredState
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.AppStyle
import com.example.courseschedule.domain.ThemeMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class SettingsRepository(
    private val context: Context,
    private val onSettingsChanged: suspend () -> Unit = {}
) {
    private val semesterStartKey = longPreferencesKey("semester_start_epoch_day")
    private val sectionTimesKey = stringPreferencesKey("section_times_v1")
    private val widgetColorKey = intPreferencesKey("widget_color_index")
    private val showEmptySectionsKey = booleanPreferencesKey("show_empty_sections")
    private val showWeekOverviewKey = booleanPreferencesKey("show_week_overview")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val appStyleKey = stringPreferencesKey("app_style")
    private val reminderEnabledKey = booleanPreferencesKey("reminder_enabled")
    private val reminderMinutesKey = intPreferencesKey("reminder_minutes")
    private val semestersKey = stringPreferencesKey("semesters_v1")
    private val activeSemesterIdKey = longPreferencesKey("active_semester_id")
    private val academicInfoCacheKey = stringPreferencesKey("academic_info_cache_v1")
    private val academicLastSyncKey = longPreferencesKey("academic_last_sync")
    private val academicAutoSyncEnabledKey = booleanPreferencesKey("academic_auto_sync_enabled")
    private val academicAutoSyncStatusKey = stringPreferencesKey("academic_auto_sync_status")

    val semesters: Flow<List<SemesterProfile>> = context.settingsDataStore.data.map {
        preferences -> decodeSemesters(preferences)
    }

    val activeSemesterId: Flow<Long> = context.settingsDataStore.data.map { preferences ->
        val profiles = decodeSemesters(preferences)
        preferences[activeSemesterIdKey]
            ?.takeIf { id -> profiles.any { it.id == id } }
            ?: profiles.first().id
    }

    val activeSemester: Flow<SemesterProfile> = combine(
        semesters,
        activeSemesterId
    ) { profiles, activeId ->
        profiles.firstOrNull { it.id == activeId } ?: profiles.first()
    }

    val semesterStart: Flow<LocalDate> = activeSemester.map { it.startDate }

    val sectionTimes: Flow<List<SectionTime>> = context.settingsDataStore.data.map { preferences ->
        preferences[sectionTimesKey]
            ?.let(::decodeSectionTimes)
            ?.takeIf { it.isNotEmpty() }
            ?: ScheduleTime.defaults
    }

    val widgetColorIndex: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[widgetColorKey]?.coerceIn(0, 7) ?: 0
    }

    val showEmptySections: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[showEmptySectionsKey] ?: true
    }

    val showWeekOverview: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[showWeekOverviewKey] ?: false
    }

    val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { preferences ->
        ThemeMode.entries.firstOrNull { it.name == preferences[themeModeKey] } ?: ThemeMode.SYSTEM
    }.distinctUntilChanged()

    /** 界面风格：活力撞色 / 纸质文具。小组件背景也跟着变，所以修改后会刷新小组件。 */
    val appStyle: Flow<AppStyle> = context.settingsDataStore.data.map { preferences ->
        AppStyle.fromStored(preferences[appStyleKey])
    }.distinctUntilChanged()

    val reminderEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[reminderEnabledKey] ?: false
    }

    val reminderMinutes: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[reminderMinutesKey]?.coerceIn(0, 120) ?: 20
    }

    internal val academic: Flow<AcademicStoredState> = context.settingsDataStore.data.map { preferences ->
        AcademicStoredState(
            snapshot = preferences[academicInfoCacheKey].orEmpty(),
            lastSyncAt = preferences[academicLastSyncKey] ?: 0L,
            autoSyncEnabled = preferences[academicAutoSyncEnabledKey] ?: false,
            autoSyncStatus = AcademicAutoSyncStatus.entries.firstOrNull {
                it.name == preferences[academicAutoSyncStatusKey]
            } ?: AcademicAutoSyncStatus.WAITING
        )
    }.distinctUntilChanged()

    internal suspend fun setAcademicAutoSyncEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[academicAutoSyncEnabledKey] = enabled
            preferences.remove(academicAutoSyncStatusKey)
        }
    }

    internal suspend fun setAcademicAutoSyncStatus(status: AcademicAutoSyncStatus) {
        context.settingsDataStore.edit { preferences ->
            if (preferences[academicAutoSyncEnabledKey] == true) {
                preferences[academicAutoSyncStatusKey] = status.name
            }
        }
    }

    internal suspend fun saveAcademicSnapshot(rawJson: String, status: AcademicAutoSyncStatus) {
        context.settingsDataStore.edit { preferences ->
            preferences[academicInfoCacheKey] = rawJson
            preferences[academicLastSyncKey] = System.currentTimeMillis()
            if (preferences[academicAutoSyncEnabledKey] == true) {
                preferences[academicAutoSyncStatusKey] = status.name
            }
        }
    }

    suspend fun setSemesterStart(date: LocalDate) {
        val monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        context.settingsDataStore.edit { preferences ->
            val profiles = decodeSemesters(preferences)
            val activeId = preferences[activeSemesterIdKey]
                ?.takeIf { id -> profiles.any { it.id == id } }
                ?: profiles.first().id
            preferences[semestersKey] = encodeSemesters(
                profiles.map {
                    if (it.id == activeId) it.copy(startDate = monday) else it
                }
            )
            preferences[semesterStartKey] = monday.toEpochDay()
        }
        onSettingsChanged()
    }

    suspend fun createSemester(name: String, startDate: LocalDate) {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "请输入学期名称" }
        context.settingsDataStore.edit { preferences ->
            val profiles = decodeSemesters(preferences)
            require(profiles.none { it.name.equals(normalizedName, ignoreCase = true) }) {
                "学期名称已存在"
            }
            val newId = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L
            val profile = SemesterProfile(
                id = newId,
                name = normalizedName,
                startDate = startDate.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
                )
            )
            preferences[semestersKey] = encodeSemesters(profiles + profile)
            preferences[activeSemesterIdKey] = newId
        }
        onSettingsChanged()
    }

    suspend fun ensureSemester(name: String, startDate: LocalDate, select: Boolean = true): SemesterProfile {
        val normalizedName = name.trim().ifBlank { "教务导入学期" }
        var selected: SemesterProfile? = null
        context.settingsDataStore.edit { preferences ->
            val profiles = decodeSemesters(preferences)
            val existing = profiles.firstOrNull {
                it.name.equals(normalizedName, ignoreCase = true)
            }
            val profile = existing ?: SemesterProfile(
                id = (profiles.maxOfOrNull { it.id } ?: 0L) + 1L,
                name = normalizedName,
                startDate = startDate.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
                )
            )
            if (existing == null) {
                preferences[semestersKey] = encodeSemesters(profiles + profile)
            }
            if (select) preferences[activeSemesterIdKey] = profile.id
            selected = profile
        }
        onSettingsChanged()
        return checkNotNull(selected)
    }

    suspend fun selectSemester(id: Long) {
        context.settingsDataStore.edit { preferences ->
            val profiles = decodeSemesters(preferences)
            require(profiles.any { it.id == id }) { "找不到该学期" }
            preferences[activeSemesterIdKey] = id
        }
        onSettingsChanged()
    }

    suspend fun setSectionTimes(times: List<SectionTime>) {
        require(times.isNotEmpty()) { "至少保留一个上课时间" }
        require(times.map { it.section }.distinct().size == times.size) { "节次不能重复" }
        require(times.all { it.section > 0 && it.start < it.end }) { "上课时间设置不正确" }
        context.settingsDataStore.edit { preferences ->
            preferences[sectionTimesKey] = encodeSectionTimes(times.sortedBy { it.section })
        }
        onSettingsChanged()
    }

    suspend fun setWidgetColorIndex(index: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[widgetColorKey] = index.coerceIn(0, 7)
        }
        onSettingsChanged()
    }

    suspend fun setShowEmptySections(show: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[showEmptySectionsKey] = show
        }
    }

    suspend fun setShowWeekOverview(show: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[showWeekOverviewKey] = show
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[themeModeKey] = mode.name
        }
        onSettingsChanged()
    }

    suspend fun setAppStyle(style: AppStyle) {
        context.settingsDataStore.edit { preferences ->
            preferences[appStyleKey] = style.name
        }
        onSettingsChanged()
    }

    suspend fun setReminderSettings(enabled: Boolean, minutes: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[reminderEnabledKey] = enabled
            preferences[reminderMinutesKey] = minutes.coerceIn(0, 120)
        }
        onSettingsChanged()
    }

    private fun encodeSectionTimes(times: List<SectionTime>): String =
        times.joinToString(";") { time ->
            "${time.section},${time.start.toSecondOfDay()},${time.end.toSecondOfDay()}"
        }

    private fun decodeSectionTimes(raw: String): List<SectionTime> =
        raw.split(';').mapNotNull { item ->
            val parts = item.split(',')
            val section = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
            val startSecond = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            val endSecond = parts.getOrNull(2)?.toIntOrNull() ?: return@mapNotNull null
            runCatching {
                SectionTime(
                    section = section,
                    start = LocalTime.ofSecondOfDay(startSecond.toLong()),
                    end = LocalTime.ofSecondOfDay(endSecond.toLong())
                )
            }.getOrNull()
        }.sortedBy { it.section }

    private fun decodeSemesters(preferences: Preferences): List<SemesterProfile> {
        val fallbackDate = preferences[semesterStartKey]
            ?.let(LocalDate::ofEpochDay)
            ?: LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val decoded = preferences[semestersKey]
            ?.split(';')
            ?.mapNotNull { item ->
                val parts = item.split('|', limit = 3)
                val id = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val epochDay = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
                val name = parts.getOrNull(2)
                    ?.let { URLDecoder.decode(it, StandardCharsets.UTF_8.name()) }
                    ?.trim()
                    ?.takeIf(String::isNotEmpty)
                    ?: return@mapNotNull null
                SemesterProfile(id, name, LocalDate.ofEpochDay(epochDay))
            }
            .orEmpty()
        return decoded.ifEmpty {
            listOf(SemesterProfile(1L, "默认学期", fallbackDate))
        }
    }

    private fun encodeSemesters(profiles: List<SemesterProfile>): String =
        profiles.joinToString(";") {
            val encodedName = URLEncoder.encode(it.name, StandardCharsets.UTF_8.name())
            "${it.id}|${it.startDate.toEpochDay()}|$encodedName"
        }
}
