package com.example.courseschedule.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.courseschedule.CourseScheduleApplication
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.CourseStatus
import com.example.courseschedule.data.local.WeekType
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.domain.calculateWeek
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import com.example.courseschedule.domain.today
import com.example.courseschedule.ui.components.CoursePalette
import java.time.LocalTime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseEditorUiState(
    val isLoading: Boolean = true,
    val id: Long = 0,
    val name: String = "",
    val teacher: String = "",
    val location: String = "",
    val weekday: Int = 1,
    val startSection: String = "1",
    val endSection: String = "2",
    val startWeek: String = "1",
    val endWeek: String = "20",
    val weekType: WeekType = WeekType.ALL,
    val colorIndex: Int = 0,
    val errorMessage: String? = null,
    val saved: Boolean = false,
    val isDeleting: Boolean = false
)

class CourseEditorViewModel(
    private val courseId: Long,
    private val repository: CourseRepository,
    private val settingsRepository: SettingsRepository,
    private val initialWeekday: Int = 0,
    private val initialStartSection: Int = 0,
    private val initialEndSection: Int = 0,
    private val initialWeek: Int = 0
) : ViewModel() {
    private val _uiState = MutableStateFlow(CourseEditorUiState())
    val uiState: StateFlow<CourseEditorUiState> = _uiState.asStateFlow()
    private var original: CourseEntity? = null
    private var activeSemesterId: Long = 1

    init {
        viewModelScope.launch {
            val activeSemester = settingsRepository.activeSemester.first()
            activeSemesterId = activeSemester.id
            original = if (courseId > 0) repository.getById(courseId) else null
            val course = original
            val loaded = if (course == null) {
                val today = today()
                val currentWeek = calculateWeek(activeSemester.startDate, today)
                val currentOrNextSection = settingsRepository.sectionTimes.first()
                    .firstOrNull { !it.end.isBefore(LocalTime.now(CAMPUS_TIME_ZONE)) }
                    ?.section
                    ?: 1
                val selectedWeek = initialWeek.takeIf { it > 0 } ?: currentWeek
                val selectedStartSection =
                    initialStartSection.takeIf { it > 0 } ?: currentOrNextSection
                val selectedEndSection =
                    initialEndSection.takeIf { it >= selectedStartSection }
                        ?: selectedStartSection
                CourseEditorUiState(
                    isLoading = false,
                    weekday = initialWeekday.takeIf { it in 1..7 } ?: today.dayOfWeek.value,
                    startSection = selectedStartSection.toString(),
                    endSection = selectedEndSection.toString(),
                    startWeek = selectedWeek.toString(),
                    endWeek = selectedWeek.toString()
                )
            } else {
                CourseEditorUiState(
                    isLoading = false,
                    id = course.id,
                    name = course.name,
                    teacher = course.teacher,
                    location = course.location,
                    weekday = course.weekday,
                    startSection = course.startSection.toString(),
                    endSection = course.endSection.toString(),
                    startWeek = course.startWeek.toString(),
                    endWeek = course.endWeek.toString(),
                    weekType = course.weekType,
                    colorIndex = CoursePalette.indexFor(course.name, course.colorIndex)
                )
            }
            baseline = loaded
            _uiState.value = loaded
        }
    }

    /** 刚打开时的内容（新增课程时是预填的星期、节次和周次），用来判断有没有改动。 */
    private var baseline: CourseEditorUiState? = null

    fun hasUnsavedChanges(state: CourseEditorUiState): Boolean {
        val base = baseline ?: return false
        if (state.isLoading || state.saved || state.isDeleting) return false
        return state.editableFields() != base.editableFields()
    }

    private fun CourseEditorUiState.editableFields() =
        copy(isLoading = false, errorMessage = null, saved = false, isDeleting = false)

    fun update(transform: (CourseEditorUiState) -> CourseEditorUiState) {
        _uiState.update(transform)
    }

    fun save() {
        if (_uiState.value.saved) return
        val state = _uiState.value
        val startSection = state.startSection.toIntOrNull()
        val endSection = state.endSection.toIntOrNull()
        val startWeek = state.startWeek.toIntOrNull()
        val endWeek = state.endWeek.toIntOrNull()
        val validationError = when {
            state.name.isBlank() -> "课程名称不能为空"
            state.weekday !in 1..7 -> "星期不正确"
            startSection == null || endSection == null || startSection !in 1..99 ||
                endSection !in 1..99 || endSection < startSection ->
                "节次范围不正确"
            startWeek == null || endWeek == null || startWeek < 1 || endWeek < startWeek ->
                "周次范围不正确"
            else -> null
        }
        if (validationError != null) {
            _uiState.update { it.copy(errorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            val base = original
            runCatching {
                repository.save(
                    CourseEntity(
                        id = state.id,
                        name = state.name.trim(),
                        teacher = state.teacher.trim(),
                        location = state.location.trim(),
                        weekday = state.weekday,
                        startSection = checkNotNull(startSection),
                        endSection = checkNotNull(endSection),
                        startWeek = checkNotNull(startWeek),
                        endWeek = checkNotNull(endWeek),
                        weekType = state.weekType,
                        status = CourseStatus.MANUAL,
                        rawText = base?.rawText.orEmpty(),
                        colorIndex = state.colorIndex,
                        semesterId = base?.semesterId ?: activeSemesterId
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(saved = true, errorMessage = null) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(errorMessage = error.message ?: "保存课程失败")
                }
            }
        }
    }

    fun delete() {
        if (courseId <= 0 || _uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, errorMessage = null) }
            runCatching {
                repository.delete(courseId)
            }.onSuccess {
                _uiState.update { it.copy(isDeleting = false, saved = true) }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        errorMessage = error.message ?: "删除课程失败"
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            courseId: Long,
            initialWeekday: Int = 0,
            initialStartSection: Int = 0,
            initialEndSection: Int = 0,
            initialWeek: Int = 0
        ) = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as CourseScheduleApplication
                CourseEditorViewModel(
                    courseId,
                    app.container.courseRepository,
                    app.container.settingsRepository,
                    initialWeekday,
                    initialStartSection,
                    initialEndSection,
                    initialWeek
                )
            }
        }
    }
}
