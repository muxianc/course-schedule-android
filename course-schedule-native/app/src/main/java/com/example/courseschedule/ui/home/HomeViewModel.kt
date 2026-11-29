package com.example.courseschedule.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.courseschedule.CourseScheduleApplication
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.repository.CourseRepository
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.AppStyle
import com.example.courseschedule.domain.ThemeMode
import com.example.courseschedule.domain.calculateWeek
import com.example.courseschedule.domain.today
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val date: LocalDate = today(),
    val currentWeek: Int = 1,
    val semesterId: Long = 1,
    val semesterName: String = "默认学期",
    val semesterStart: LocalDate = today(),
    val sectionTimes: List<SectionTime> = ScheduleTime.defaults,
    val showEmptySections: Boolean = true,
    val showWeekOverview: Boolean = false,
    val dayCourses: List<CourseEntity> = emptyList(),
    val weekCourses: List<CourseEntity> = emptyList(),
    /**
     * 周课程缓存：key = 该周周一（自然周），value = 整周课程。
     * 覆盖当前页 ±1 周的滑动窗口，供分页器相邻页预渲染读取。
     */
    val weekCache: Map<LocalDate, List<CourseEntity>> = emptyMap()
)

private data class HomeQuery(
    val date: LocalDate,
    val semesterId: Long,
    val semesterName: String,
    val semesterStart: LocalDate,
    val sectionTimes: List<SectionTime>,
    val showEmptySections: Boolean,
    val showWeekOverview: Boolean
)

private fun LocalDate.weekStart(): LocalDate =
    minusDays((dayOfWeek.value - 1).toLong())

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class HomeViewModel(
    courseRepository: CourseRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    private val selectedDate = MutableStateFlow(today())

    /**
     * 分页器页码稳定后的回调：把当前页代表的日期写入锚点，
     * 数据窗口（本周 ±1 周）随之平移，持续预加载相邻页。
     */
    fun onPagerDateChanged(date: LocalDate) {
        if (selectedDate.value != date) selectedDate.value = date
    }

    val uiState = combine(
        selectedDate,
        settingsRepository.activeSemester,
        settingsRepository.sectionTimes,
        settingsRepository.showEmptySections,
        settingsRepository.showWeekOverview
    ) { date, semester, sectionTimes, showEmptySections, showWeekOverview ->
        HomeQuery(
            date,
            semester.id,
            semester.name,
            semester.startDate,
            sectionTimes,
            showEmptySections,
            showWeekOverview
        )
    }.flatMapLatest { query ->
        val week = calculateWeek(query.semesterStart, query.date)
        val anchorWeekStart = query.date.weekStart()
        val window = listOf(-1L, 0L, 1L).map { anchorWeekStart.plusWeeks(it) }
        combine(
            window.map { weekStart ->
                val weekNumber = calculateWeek(query.semesterStart, weekStart)
                courseRepository
                    .observeCoursesForWeek(query.semesterId, weekNumber)
                    .map { courses -> weekStart to courses }
            }
        ) { pairs -> pairs.toMap() }
            .map { cache ->
                val weekCourses = cache[anchorWeekStart].orEmpty()
                HomeUiState(
                    isLoading = false,
                    date = query.date,
                    currentWeek = week,
                    semesterId = query.semesterId,
                    semesterName = query.semesterName,
                    semesterStart = query.semesterStart,
                    sectionTimes = query.sectionTimes,
                    showEmptySections = query.showEmptySections,
                    showWeekOverview = query.showWeekOverview,
                    dayCourses = weekCourses.filter {
                        it.weekday == query.date.dayOfWeek.value
                    },
                    weekCourses = weekCourses,
                    weekCache = cache
                )
            }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    val themeMode = settingsRepository.themeMode.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ThemeMode.SYSTEM
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    val appStyle = settingsRepository.appStyle.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppStyle.DEFAULT
    )

    fun setAppStyle(style: AppStyle) {
        viewModelScope.launch {
            settingsRepository.setAppStyle(style)
        }
    }

    fun setWeekOverview(show: Boolean) {
        viewModelScope.launch {
            settingsRepository.setShowWeekOverview(show)
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as CourseScheduleApplication
                HomeViewModel(
                    app.container.courseRepository,
                    app.container.settingsRepository
                )
            }
        }
    }
}
