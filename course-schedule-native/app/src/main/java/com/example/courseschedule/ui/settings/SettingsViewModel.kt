package com.example.courseschedule.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.courseschedule.CourseScheduleApplication
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.data.repository.SemesterProfile
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val semesterStart: LocalDate = LocalDate.now(),
    val sectionTimes: List<SectionTime> = ScheduleTime.defaults,
    val widgetColorIndex: Int = 0,
    val showEmptySections: Boolean = true,
    val showWeekOverview: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderMinutes: Int = 20,
    val errorMessage: String? = null,
    val saved: Boolean = false,
    val isClearingCourses: Boolean = false,
    val coursesCleared: Boolean = false,
    val semesters: List<SemesterProfile> = emptyList(),
    val activeSemesterId: Long = 1,
    val isSavingSemester: Boolean = false
)

private data class SettingsSnapshot(
    val semesterStart: LocalDate,
    val sectionTimes: List<SectionTime>,
    val widgetColorIndex: Int,
    val showEmptySections: Boolean,
    val showWeekOverview: Boolean,
    val reminderEnabled: Boolean,
    val reminderMinutes: Int,
    val semesters: List<SemesterProfile>,
    val activeSemesterId: Long
)

class SettingsViewModel(
    private val repository: SettingsRepository,
    private val courseRepository: CourseRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val displaySettings = combine(
                repository.semesterStart,
                repository.sectionTimes,
                repository.widgetColorIndex,
                repository.showEmptySections
            ) { date, times, widgetColor, showEmptySections ->
                DisplaySettings(date, times, widgetColor, showEmptySections)
            }
            val behaviorSettings = combine(
                repository.showWeekOverview,
                repository.reminderEnabled,
                repository.reminderMinutes
            ) { showWeekOverview, reminderEnabled, reminderMinutes ->
                BehaviorSettings(showWeekOverview, reminderEnabled, reminderMinutes)
            }
            val semesterSettings = combine(
                repository.semesters,
                repository.activeSemesterId
            ) { semesters, activeId ->
                SemesterSettings(semesters, activeId)
            }
            combine(
                displaySettings,
                behaviorSettings,
                semesterSettings
            ) { display, behavior, semesters ->
                SettingsSnapshot(
                    semesterStart = display.semesterStart,
                    sectionTimes = display.sectionTimes,
                    widgetColorIndex = display.widgetColorIndex,
                    showEmptySections = display.showEmptySections,
                    showWeekOverview = behavior.showWeekOverview,
                    reminderEnabled = behavior.reminderEnabled,
                    reminderMinutes = behavior.reminderMinutes,
                    semesters = semesters.semesters,
                    activeSemesterId = semesters.activeSemesterId
                )
            }.collect { snapshot ->
                if (!_uiState.value.isSaving) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            semesterStart = snapshot.semesterStart,
                            sectionTimes = snapshot.sectionTimes,
                            widgetColorIndex = snapshot.widgetColorIndex,
                            showEmptySections = snapshot.showEmptySections,
                            showWeekOverview = snapshot.showWeekOverview,
                            reminderEnabled = snapshot.reminderEnabled,
                            reminderMinutes = snapshot.reminderMinutes,
                            semesters = snapshot.semesters,
                            activeSemesterId = snapshot.activeSemesterId,
                            isSavingSemester = false
                        )
                    }
                }
            }
        }
    }

    fun save(
        date: LocalDate,
        sectionTimes: List<SectionTime>,
        widgetColorIndex: Int,
        showEmptySections: Boolean,
        showWeekOverview: Boolean,
        reminderEnabled: Boolean,
        reminderMinutes: Int
    ) {
        if (_uiState.value.isSaving) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                repository.setSemesterStart(date)
                repository.setSectionTimes(sectionTimes)
                repository.setWidgetColorIndex(widgetColorIndex)
                repository.setShowEmptySections(showEmptySections)
                repository.setShowWeekOverview(showWeekOverview)
                repository.setReminderSettings(reminderEnabled, reminderMinutes)
            }.onSuccess {
                _uiState.update { it.copy(isSaving = false, saved = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = error.message ?: "保存设置失败"
                    )
                }
            }
        }
    }

    /** 修改当前学期的开学日期，立即生效（会对齐到所在周的周一）。 */
    fun setSemesterStart(date: LocalDate) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            runCatching {
                repository.setSemesterStart(date)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "修改开学日期失败")
                }
            }
        }
    }

    fun deleteAllCourses() {
        if (_uiState.value.isClearingCourses) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isClearingCourses = true,
                    coursesCleared = false,
                    errorMessage = null
                )
            }
            runCatching {
                courseRepository.deleteAll(_uiState.value.activeSemesterId)
            }.onSuccess {
                _uiState.update {
                    it.copy(isClearingCourses = false, coursesCleared = true)
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isClearingCourses = false,
                        errorMessage = error.message ?: "删除全部课程失败"
                    )
                }
            }
        }
    }

    fun createSemester(name: String, startDate: LocalDate) {
        if (_uiState.value.isSavingSemester) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingSemester = true, errorMessage = null)
            }
            runCatching {
                repository.createSemester(name, startDate)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSavingSemester = false,
                        errorMessage = error.message ?: "创建学期失败"
                    )
                }
            }
        }
    }

    fun selectSemester(id: Long) {
        if (id == _uiState.value.activeSemesterId) return
        viewModelScope.launch {
            runCatching {
                repository.selectSemester(id)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "切换学期失败")
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as CourseScheduleApplication
                SettingsViewModel(
                    app.container.settingsRepository,
                    app.container.courseRepository
                )
            }
        }
    }
}

private data class DisplaySettings(
    val semesterStart: LocalDate,
    val sectionTimes: List<SectionTime>,
    val widgetColorIndex: Int,
    val showEmptySections: Boolean
)

private data class BehaviorSettings(
    val showWeekOverview: Boolean,
    val reminderEnabled: Boolean,
    val reminderMinutes: Int
)

private data class SemesterSettings(
    val semesters: List<SemesterProfile>,
    val activeSemesterId: Long
)
