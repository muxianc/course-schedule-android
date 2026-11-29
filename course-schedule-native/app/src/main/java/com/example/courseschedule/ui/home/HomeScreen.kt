package com.example.courseschedule.ui.home

import com.example.courseschedule.ui.theme.Brutal
import com.example.courseschedule.ui.theme.hardShadow
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.courseschedule.ui.brutal.AlertDialog
import com.example.courseschedule.ui.brutal.Button
import androidx.compose.material3.ButtonDefaults
import com.example.courseschedule.ui.brutal.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CenterAlignedTopAppBar
import com.example.courseschedule.ui.brutal.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import com.example.courseschedule.ui.brutal.ModalBottomSheet
import com.example.courseschedule.ui.brutal.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.calculateWeek
import com.example.courseschedule.domain.mergeConsecutiveCourses
import com.example.courseschedule.domain.today
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.AppStyle
import com.example.courseschedule.domain.ThemeMode
import com.example.courseschedule.domain.weekdayText
import com.example.courseschedule.ui.components.CourseCard
import com.example.courseschedule.ui.components.CourseTimeState
import com.example.courseschedule.ui.components.shortCourseLocation
import kotlinx.coroutines.launch
import com.example.courseschedule.ui.components.CoursePalette
import com.example.courseschedule.ui.components.Motion
import com.example.courseschedule.ui.components.dashedBorder
import com.example.courseschedule.ui.components.pressScale
import com.example.courseschedule.ui.components.rememberPressInteractionSource
import com.example.courseschedule.ui.components.staggeredEntrance
import com.example.courseschedule.ui.theme.AppDisplayFont
import com.example.courseschedule.ui.theme.isAppInDarkTheme
import com.example.courseschedule.ui.theme.paperTopBarColors
import com.example.courseschedule.ui.academic.AcademicExamsContent
import com.example.courseschedule.ui.academic.AcademicGradesContent
import com.example.courseschedule.ui.academic.AcademicLoginUiState
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import com.example.courseschedule.ui.icons.Assignment
import com.example.courseschedule.ui.icons.CalendarMonth
import com.example.courseschedule.ui.icons.ChevronRight
import com.example.courseschedule.ui.icons.Grade
import com.example.courseschedule.ui.icons.Palette
import com.example.courseschedule.ui.icons.School
import com.example.courseschedule.ui.icons.Tune

private const val PAGE_CENTER = Int.MAX_VALUE / 2

/** 每次小组件跳转单独创建一个请求，重复点击同一目标也能处理。 */
sealed interface HomeWidgetRequest {
    class Day(val date: LocalDate) : HomeWidgetRequest
}

private fun LocalDate.weekStart(): LocalDate =
    minusDays((dayOfWeek.value - 1).toLong())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    academicState: AcademicLoginUiState,
    onPageChanged: (LocalDate) -> Unit,
    onEditCourse: (Long) -> Unit,
    onAddCourse: (Int, Int, Int, Int) -> Unit,
    onSetWeekOverview: (Boolean) -> Unit,
    onSettings: () -> Unit,
    onAcademicAccount: () -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    appStyle: AppStyle = AppStyle.DEFAULT,
    onAppStyleChange: (AppStyle) -> Unit = {},
    widgetRequest: HomeWidgetRequest? = null,
    onWidgetRequestHandled: () -> Unit = {},
    todayDate: LocalDate = remember { today() }
) {
    var showWeekPicker by remember { mutableStateOf(false) }
    // 分钟级的「现在」：用于课程状态和已结束课程的样式
    val now = rememberCampusNow()
    // 本周没有周末课程时默认只显示周一到周五；用户点「显示周末」后跨周保持
    var showEmptyWeekend by rememberSaveable { mutableStateOf(false) }
    var selectedTabOverride by rememberSaveable {
        mutableStateOf<HomePrimaryTab?>(null)
    }
    val selectedTab = selectedTabOverride ?: if (state.showWeekOverview) {
        HomePrimaryTab.WEEK
    } else {
        HomePrimaryTab.TODAY
    }

    // 无限双向分页器（学习时光课程表）：页码即状态，翻页/回弹物理由 Pager 接管，
    // 相邻页通过 beyondViewportPageCount 常驻预渲染，数据由 ViewModel 的三周窗口缓存供给。
    val todayWeekStart = remember(todayDate) { todayDate.weekStart() }
    val dayPagerState = rememberPagerState(initialPage = PAGE_CENTER, pageCount = { Int.MAX_VALUE })
    val weekPagerState = rememberPagerState(initialPage = PAGE_CENTER, pageCount = { Int.MAX_VALUE })
    val pagerScope = rememberCoroutineScope()
    val reportPageDate by rememberUpdatedState(onPageChanged)

    fun dayForPage(page: Int) = todayDate.plusDays((page - PAGE_CENTER).toLong())

    fun weekForPage(page: Int) = todayWeekStart.plusWeeks((page - PAGE_CENTER).toLong())

    fun scrollToPage(page: Int, animate: Boolean = true) {
        val target = if (selectedTab == HomePrimaryTab.WEEK) weekPagerState else dayPagerState
        pagerScope.launch {
            if (animate && abs(page - target.currentPage) <= 2) {
                target.animateScrollToPage(page)
            } else {
                target.scrollToPage(page)
            }
        }
    }

    // 只有当前标签的分页器可以更新课程缓存锚点。
    LaunchedEffect(selectedTab, state.isLoading, todayDate) {
        if (state.isLoading) return@LaunchedEffect
        when (selectedTab) {
            HomePrimaryTab.TODAY -> snapshotFlow { dayPagerState.settledPage }
                .collect { reportPageDate(dayForPage(it)) }
            HomePrimaryTab.WEEK -> snapshotFlow { weekPagerState.settledPage }
                .collect { reportPageDate(weekForPage(it)) }
            else -> Unit
        }
    }

    val selectWeek: (Int) -> Unit = { week ->
        if (week >= 1) {
            val targetWeekStart = state.semesterStart.plusWeeks((week - 1).toLong())
            val target = if (selectedTab == HomePrimaryTab.WEEK) {
                targetWeekStart
            } else {
                val selectedDay = dayForPage(dayPagerState.settledPage)
                targetWeekStart.plusDays((selectedDay.dayOfWeek.value - 1).toLong())
            }
            val offset = if (selectedTab == HomePrimaryTab.WEEK) {
                ((target.toEpochDay() - todayWeekStart.toEpochDay()) / 7).toInt()
            } else {
                (target.toEpochDay() - todayDate.toEpochDay()).toInt()
            }
            scrollToPage(PAGE_CENTER + offset)
        }
    }

    BackHandler(
        enabled = selectedTab == HomePrimaryTab.GRADES || selectedTab == HomePrimaryTab.EXAMS
    ) {
        selectedTabOverride = HomePrimaryTab.MINE
    }

    // 小组件切换标签时保留用户设定的默认课表格式。
    var skipPersistTab by remember { mutableStateOf(false) }
    LaunchedEffect(widgetRequest) {
        when (val request = widgetRequest) {
            is HomeWidgetRequest.Day -> {
                if (selectedTabOverride != HomePrimaryTab.TODAY) {
                    skipPersistTab = true
                    selectedTabOverride = HomePrimaryTab.TODAY
                }
                val offset = (request.date.toEpochDay() - todayDate.toEpochDay()).toInt()
                dayPagerState.requestScrollToPage(PAGE_CENTER + offset)
            }
            null -> return@LaunchedEffect
        }
        onWidgetRequestHandled()
    }

    LaunchedEffect(selectedTabOverride) {
        if (skipPersistTab) {
            skipPersistTab = false
            return@LaunchedEffect
        }
        when (selectedTabOverride) {
            HomePrimaryTab.TODAY -> onSetWeekOverview(false)
            HomePrimaryTab.WEEK -> onSetWeekOverview(true)
            HomePrimaryTab.MINE,
            HomePrimaryTab.GRADES,
            HomePrimaryTab.EXAMS,
            null -> Unit
        }
    }

    if (showWeekPicker) {
        WeekPickerDialog(
            currentWeek = state.currentWeek,
            onDismiss = { showWeekPicker = false },
            onSelect = { week ->
                showWeekPicker = false
                selectWeek(week)
            }
        )
    }

    val displayedWeekStart = state.semesterStart.plusWeeks(
        (state.currentWeek.coerceAtLeast(1) - 1).toLong()
    )
    val isViewingCurrentWeek = todayDate in displayedWeekStart..displayedWeekStart.plusDays(6)

    Scaffold(
        topBar = {
            if (selectedTab == HomePrimaryTab.TODAY) {
                // 今日页：标题就是日期，周次放右上角，不再在列表里重复一张日期卡
                TopAppBar(
                    title = {
                        Text(
                            text = state.date.format(
                                DateTimeFormatter.ofPattern("M月d日 E", Locale.CHINA)
                            ),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        if (state.date != todayDate) {
                            TextButton(onClick = { scrollToPage(PAGE_CENTER) }) {
                                Text("今天")
                            }
                        }
                        if (state.currentWeek > 0) {
                            OutlinedButton(
                                onClick = { showWeekPicker = true },
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .heightIn(min = 36.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    "第 ${state.currentWeek} 周  ▾",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    },
                    colors = paperTopBarColors()
                )
            } else {
                CenterAlignedTopAppBar(
                    title = {
                        if (selectedTab == HomePrimaryTab.WEEK) {
                            TextButton(onClick = { showWeekPicker = true }) {
                                Text(
                                    if (state.currentWeek > 0) "第 ${state.currentWeek} 周  ▾" else "开学前",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                when (selectedTab) {
                                    HomePrimaryTab.MINE -> "我的"
                                    HomePrimaryTab.GRADES -> "成绩"
                                    HomePrimaryTab.EXAMS -> "考试安排"
                                    HomePrimaryTab.TODAY,
                                    HomePrimaryTab.WEEK -> ""
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        if (selectedTab == HomePrimaryTab.GRADES || selectedTab == HomePrimaryTab.EXAMS) {
                            IconButton(onClick = { selectedTabOverride = HomePrimaryTab.MINE }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "返回我的"
                                )
                            }
                        }
                    },
                    actions = {
                        if (selectedTab == HomePrimaryTab.WEEK && !isViewingCurrentWeek) {
                            TextButton(onClick = { scrollToPage(PAGE_CENTER) }) {
                                Text("今天")
                            }
                        }
                    },
                    colors = paperTopBarColors()
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            HomeBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    when {
                        tab == HomePrimaryTab.TODAY -> dayPagerState.requestScrollToPage(PAGE_CENTER)
                        tab == HomePrimaryTab.WEEK && selectedTab == HomePrimaryTab.TODAY -> {
                            val day = dayForPage(dayPagerState.settledPage)
                            val weekOffset = ChronoUnit.WEEKS.between(todayWeekStart, day.weekStart())
                            weekPagerState.requestScrollToPage(PAGE_CENTER + weekOffset.toInt())
                        }
                    }
                    selectedTabOverride = tab
                }
            )
        }
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "正在加载课程…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@Scaffold
        }

        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            transitionSpec = {
                // 标签顺序是 今日 → 课表 → 我的 → 成绩/考试：往右走内容从右侧滑入，往回走反向。
                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (fadeIn(animationSpec = tween(durationMillis = 240, delayMillis = 60)) +
                    slideInHorizontally(
                        animationSpec = tween(durationMillis = 340, easing = Motion.Standard),
                        initialOffsetX = { width -> width / 9 * direction }
                    )) togetherWith (fadeOut(animationSpec = tween(durationMillis = 120)) +
                    slideOutHorizontally(
                        animationSpec = tween(durationMillis = 260, easing = Motion.Standard),
                        targetOffsetX = { width -> -width / 14 * direction }
                    ))
            },
            label = "home_primary_tab"
        ) {
            when (it) {
                HomePrimaryTab.MINE -> SettingsHomeTab(
                    academicState = academicState,
                    now = now,
                    themeMode = themeMode,
                    onThemeModeChange = onThemeModeChange,
                    appStyle = appStyle,
                    onAppStyleChange = onAppStyleChange,
                    onOpenSettings = onSettings,
                    onAcademicAccount = onAcademicAccount,
                    onOpenGrades = { selectedTabOverride = HomePrimaryTab.GRADES },
                    onOpenExams = { selectedTabOverride = HomePrimaryTab.EXAMS },
                    modifier = Modifier.fillMaxSize()
                )
                HomePrimaryTab.GRADES -> AcademicGradesContent(
                    state = academicState,
                    modifier = Modifier.fillMaxSize()
                )
                HomePrimaryTab.EXAMS -> AcademicExamsContent(
                    state = academicState,
                    modifier = Modifier.fillMaxSize()
                )
                HomePrimaryTab.TODAY,
                HomePrimaryTab.WEEK -> {
                    val isWeekTab = it == HomePrimaryTab.WEEK
                    val pagerState = if (isWeekTab) weekPagerState else dayPagerState

                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        val pageDate: LocalDate = if (isWeekTab) {
                            weekForPage(page)
                        } else {
                            dayForPage(page)
                        }
                        val pageWeekStart = pageDate.weekStart()
                        val pageWeekCourses = state.weekCache[pageWeekStart].orEmpty()
                        val pageState = state.copy(
                            date = pageDate,
                            currentWeek = calculateWeek(state.semesterStart, pageDate),
                            showWeekOverview = isWeekTab,
                            weekCourses = pageWeekCourses,
                            dayCourses = pageWeekCourses.filter {
                                it.weekday == pageDate.dayOfWeek.value
                            }
                        )
                        SchedulePageContent(
                            state = pageState,
                            now = now,
                            showEmptyWeekend = showEmptyWeekend,
                            onToggleWeekend = { showEmptyWeekend = !showEmptyWeekend },
                            onGoToday = { scrollToPage(PAGE_CENTER) },
                            onSelectWeek = selectWeek,
                            onEditCourse = onEditCourse,
                            onAddCourse = onAddCourse,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsHomeTab(
    academicState: AcademicLoginUiState,
    now: LocalDateTime,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appStyle: AppStyle,
    onAppStyleChange: (AppStyle) -> Unit,
    onOpenSettings: () -> Unit,
    onAcademicAccount: () -> Unit,
    onOpenGrades: () -> Unit,
    onOpenExams: () -> Unit,
    modifier: Modifier = Modifier
) {
    val seen = remember { mutableSetOf<Any>() }
    val summary = remember(academicState.academicPages, now) {
        mineSummary(academicState.academicPages, now)
    }
    val hasAcademicData = academicState.academicPages.isNotEmpty()
    // 浅色下是整页唯一的深墨蓝大块；深色下主色变成浅蓝，整块会成为全屏最亮的东西。
    // 深色改用 primaryContainer 深蓝底 + 暗金按钮。
    val darkTheme = isAppInDarkTheme()
    val scheme = MaterialTheme.colorScheme
    val cardContainer = if (darkTheme) scheme.primaryContainer else scheme.primary
    val cardContent = if (darkTheme) scheme.onPrimaryContainer else scheme.onPrimary
    val cardAccent = if (darkTheme) scheme.tertiary else scheme.tertiaryContainer
    val cardOnAccent = if (darkTheme) scheme.onTertiary else scheme.onTertiaryContainer
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "academic") {
            val accountInteraction = rememberPressInteractionSource()
            // 深蓝墨水底的「学生证」卡：整页唯一的深色大块，视线落点。
            Card(
                onClick = onAcademicAccount,
                interactionSource = accountInteraction,
                modifier = Modifier
                    .staggeredEntrance(0, seen = seen, key = "academic")
                    .pressScale(accountInteraction, pressedScale = 0.98f),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = cardContainer,
                    contentColor = cardContent
                )
            ) {
                Column(Modifier.fillMaxWidth().padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.School, null, tint = cardAccent, modifier = Modifier.size(28.dp))
                            Text("我的教务", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = academicSyncText(academicState, now),
                            style = MaterialTheme.typography.bodySmall,
                            color = cardContent.copy(alpha = 0.8f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (hasAcademicData) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = cardContent.copy(alpha = 0.22f)
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            AcademicStat(summary.gpaText, "本学期 GPA", Modifier.weight(1f))
                            AcademicStat(summary.creditsText, "本学期学分", Modifier.weight(1f))
                            AcademicStat("${summary.examsWithinWeek}", "近 7 天考试", Modifier.weight(1f))
                        }
                    }
                    Button(
                        onClick = onAcademicAccount,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cardAccent,
                            contentColor = cardOnAccent
                        )
                    ) {
                        Text(
                            when {
                                academicState.isSyncing -> "查看同步进度"
                                academicState.academicPages.isEmpty() -> "连接教务系统"
                                else -> "进入教务 · 同步更新"
                            }
                        )
                    }
                }
            }
        }
        item(key = "grades") {
            SettingsEntryCard(
                title = "课程成绩",
                subtitle = summary.gradeTerm?.let { term ->
                    if (summary.semesterCredits != null) "$term · ${summary.creditsText} 学分" else term
                },
                icon = Icons.Default.Grade,
                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onOpenGrades,
                trailing = if (summary.semesterGpa != null) {
                    {
                        Text(
                            text = summary.gpaText,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = AppDisplayFont,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.staggeredEntrance(1, seen = seen, key = "grades")
            )
        }
        item(key = "exams") {
            SettingsEntryCard(
                title = "考试安排",
                subtitle = summary.nextExamText
                    ?: if (summary.hasExams) "考试已全部结束" else null,
                icon = Icons.AutoMirrored.Filled.Assignment,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onOpenExams,
                trailing = if (summary.pendingExamCount > 0) {
                    {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ) {
                            Text(
                                text = "${summary.pendingExamCount} 场待考",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier.staggeredEntrance(2, seen = seen, key = "exams")
            )
        }
        item(key = "appearance") {
            AppearanceCard(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                appStyle = appStyle,
                onAppStyleChange = onAppStyleChange,
                modifier = Modifier.staggeredEntrance(3, seen = seen, key = "appearance")
            )
        }
        item(key = "prefs") {
            SettingsEntryCard(
                title = "界面与提醒",
                subtitle = "上课时间、课前提醒、小组件颜色、学期",
                icon = Icons.Default.Tune,
                iconContainer = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onOpenSettings,
                modifier = Modifier.staggeredEntrance(4, seen = seen, key = "prefs")
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AcademicStat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalContentColor.current.copy(alpha = 0.85f),
            maxLines = 1
        )
    }
}

/**
 * 外观入口：和「课程成绩」「界面与提醒」一样只占一行，副标题写当前选择；
 * 点开是底部面板，在里面选界面风格和深浅色，选中立即生效（面板本身也跟着换样子，就是预览）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppearanceCard(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appStyle: AppStyle,
    onAppStyleChange: (AppStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    var showSheet by rememberSaveable { mutableStateOf(false) }
    SettingsEntryCard(
        title = "外观",
        subtitle = "${appStyle.label} · ${themeMode.label}",
        icon = Icons.Default.Palette,
        iconContainer = MaterialTheme.colorScheme.secondaryContainer,
        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
        onClick = { showSheet = true },
        modifier = modifier
    )
    if (showSheet) {
        ModalBottomSheet(onDismissRequest = { showSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(text = "外观", style = MaterialTheme.typography.titleLarge)
                AppearanceChoiceRow(
                    title = "界面风格",
                    options = AppStyle.entries.map { it to it.label },
                    selected = appStyle,
                    onSelect = onAppStyleChange
                )
                AppearanceChoiceRow(
                    title = "深浅色",
                    options = ThemeMode.entries.map { it to it.label },
                    selected = themeMode,
                    onSelect = onThemeModeChange
                )
                Text(
                    text = "界面风格和课程配色会同步到桌面小组件",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun <T> AppearanceChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = {
                    Text(
                        text = label,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            )
        }
    }
}

private val ThemeMode.label: String
    get() = when (this) {
        ThemeMode.SYSTEM -> "跟随系统"
        ThemeMode.LIGHT -> "浅色"
        ThemeMode.DARK -> "深色"
    }

@Composable
private fun SettingsEntryCard(
    title: String,
    icon: ImageVector,
    iconContainer: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val interactionSource = rememberPressInteractionSource()
    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interactionSource, pressedScale = 0.98f),
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.hardShadow(RoundedCornerShape(12.dp), Brutal.BadgeShadow).size(46.dp),
                shape = RoundedCornerShape(12.dp),
                color = iconContainer,
                border = Brutal.borderOr(null)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SchedulePageContent(
    state: HomeUiState,
    now: LocalDateTime,
    showEmptyWeekend: Boolean,
    onToggleWeekend: () -> Unit,
    onGoToday: () -> Unit,
    onSelectWeek: (Int) -> Unit,
    onEditCourse: (Long) -> Unit,
    onAddCourse: (Int, Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.currentWeek == 0 -> PreSemesterSchedule(
                state = state,
                onGoToday = onGoToday,
                onOpenFirstWeek = { onSelectWeek(1) }
            )
            state.showWeekOverview -> WeekSchedule(
                state = state,
                now = now,
                showEmptyWeekend = showEmptyWeekend,
                onToggleWeekend = onToggleWeekend,
                onEditCourse = onEditCourse,
                onAddCourse = onAddCourse
            )
            else -> DaySchedule(
                state = state,
                now = now,
                onEditCourse = onEditCourse,
                onAddCourse = onAddCourse
            )
        }
    }
}

@Composable
private fun PreSemesterSchedule(
    state: HomeUiState,
    onGoToday: () -> Unit,
    onOpenFirstWeek: () -> Unit
) {
    val daysUntilStart = ChronoUnit.DAYS
        .between(state.date, state.semesterStart)
        .coerceAtLeast(0)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .staggeredEntrance(0),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "尚未开学",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    CountdownText(daysUntilStart)
                    Text(
                        "第一周从 ${
                            state.semesterStart.format(
                                DateTimeFormatter.ofPattern("yyyy年M月d日")
                            )
                        } 开始，开学前暂不显示课程。",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onOpenFirstWeek,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("查看第一周")
                        }
                        if (state.date != today()) {
                            OutlinedButton(onClick = onGoToday) {
                                Text("回到今天")
                            }
                        }
                    }
                }
            }
        }
        item {
            Text(
                "左右滑动可查看日期，课程将在开学后按实际周次出现。",
                modifier = Modifier.padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/** 开学倒计时：数字从 0 滚动到目标值，像翻动日历。 */
@Composable
private fun CountdownText(days: Long) {
    if (days == 0L) {
        Text(
            "第一周即将开始",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        return
    }
    val shown = remember { Animatable(0f) }
    LaunchedEffect(days) {
        shown.snapTo(0f)
        shown.animateTo(days.toFloat(), tween(durationMillis = 900, easing = Motion.Standard))
    }
    Text(
        "距离开学还有 ${shown.value.toInt()} 天",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun DaySchedule(
    state: HomeUiState,
    now: LocalDateTime,
    onEditCourse: (Long) -> Unit,
    onAddCourse: (Int, Int, Int, Int) -> Unit
) {
    val scheduleRows = remember(
        state.dayCourses,
        state.sectionTimes,
        state.showEmptySections
    ) {
        buildScheduleRows(
            courses = state.dayCourses,
            sectionTimes = state.sectionTimes,
            showEmptySections = state.showEmptySections
        )
    }
    val progress = remember(state.dayCourses, state.sectionTimes, state.date, now) {
        dayProgress(state.dayCourses, state.sectionTimes, state.date, now)
    }
    // 列表状态按日期重建：新的一天永远从顶部第一帧开始渲染，
    // 避免换页交接瞬间沿用前一天的滚动偏移造成内容跳变
    val listState = remember(state.date) { LazyListState() }
    // 每个日期页只播放一次入场；pager 预渲染的相邻页也各自记录
    val seen = remember(state.date) { mutableSetOf<Any>() }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (state.dayCourses.isEmpty()) {
            item(key = "day-empty") {
                EmptyCourseCard(
                    modifier = Modifier.staggeredEntrance(0, seen = seen, key = "day-empty"),
                    message = if (state.date == today()) {
                        "今天没有课啦"
                    } else {
                        "当天没有课啦"
                    },
                    onClick = {
                        val firstGroup = sectionGroups(state.sectionTimes).firstOrNull()
                        onAddCourse(
                            state.date.dayOfWeek.value,
                            firstGroup?.startSection ?: 1,
                            firstGroup?.endSection ?: 1,
                            state.currentWeek
                        )
                    }
                )
            }
        } else {
            item(key = "day-summary") {
                DaySummaryCard(
                    progress = progress,
                    sectionTimes = state.sectionTimes,
                    now = now,
                    modifier = Modifier.staggeredEntrance(0, seen = seen, key = "day-summary")
                )
            }
            itemsIndexed(scheduleRows, key = { _, row -> row.key }) { index, row ->
                ScheduleRowItem(
                    row = row,
                    sectionTimes = state.sectionTimes,
                    timeState = row.course?.let(progress::stateOf) ?: CourseTimeState.NONE,
                    now = now,
                    onEditCourse = onEditCourse,
                    onAddCourse = {
                        onAddCourse(
                            state.date.dayOfWeek.value,
                            row.startSection,
                            row.endSection,
                            state.currentWeek
                        )
                    },
                    modifier = Modifier.staggeredEntrance(index + 1, seen = seen, key = row.key)
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/**
 * 今日摘要：放在列表最上面，一眼看到「上了几门、还剩多久、接下来去哪」。
 * 取代原来压在列表底部的「本日概览」和顶部的大号日期卡。
 */
@Composable
private fun DaySummaryCard(
    progress: DayProgress,
    sectionTimes: List<SectionTime>,
    now: LocalDateTime,
    modifier: Modifier = Modifier
) {
    val nowTime = now.toLocalTime()
    val headline: String
    val detail: String?
    val current = progress.current
    val next = progress.next
    when {
        progress.isToday && current != null -> {
            val end = courseTimeRange(current, sectionTimes)?.second
            headline = "现在 ${current.name}"
            detail = listOfNotNull(
                shortCourseLocation(current.location).takeIf { it.isNotBlank() },
                end?.let { "${it.toShortText()} 下课" }
            ).joinToString(" · ").ifBlank { null }
        }
        progress.isToday && next != null -> {
            val start = courseTimeRange(next, sectionTimes)?.first
            headline = "下一节 ${start?.toShortText().orEmpty()} ${next.name}".replace("  ", " ")
            detail = listOfNotNull(
                shortCourseLocation(next.location).takeIf { it.isNotBlank() },
                start?.let { "还有 ${formatMinutes(remainingMinutes(nowTime, it))}" }
            ).joinToString(" · ").ifBlank { null }
        }
        progress.isToday -> {
            headline = "今天的课都上完了"
            detail = null
        }
        else -> {
            val first = progress.courses.firstOrNull()
            val start = first?.let { courseTimeRange(it, sectionTimes)?.first }
            headline = if (first != null) {
                "第一节 ${start?.toShortText().orEmpty()} ${first.name}".replace("  ", " ")
            } else {
                "当天没有课"
            }
            detail = first?.location?.let(::shortCourseLocation)?.takeIf { it.isNotBlank() }
        }
    }

    Surface(
        modifier = modifier.hardShadow(RoundedCornerShape(16.dp)).fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = Brutal.borderOr(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (progress.isToday) {
                        "已上 ${progress.finishedCount} / ${progress.totalCount} 门"
                    } else {
                        "${progress.totalCount} 门课"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (progress.totalMinutes > 0) {
                    Text(
                        text = "共约 ${formatMinutes(progress.totalMinutes)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (progress.isToday) {
                DayProgressBar(progress = progress, sectionTimes = sectionTimes, now = now)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (detail != null) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** 每门课一段的进度条：上完的填满，正在上的按已过时长部分填充。 */
@Composable
private fun DayProgressBar(
    progress: DayProgress,
    sectionTimes: List<SectionTime>,
    now: LocalDateTime
) {
    val filled = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        progress.courses.forEach { course ->
            val fraction = when (progress.stateOf(course)) {
                CourseTimeState.FINISHED -> 1f
                CourseTimeState.IN_PROGRESS -> courseTimeRange(course, sectionTimes)
                    ?.let { (start, end) -> progressFraction(start, end, now.toLocalTime()) }
                    ?: 0f
                else -> 0f
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(track)
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(4.dp)
                            .background(filled)
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekSchedule(
    state: HomeUiState,
    now: LocalDateTime,
    showEmptyWeekend: Boolean,
    onToggleWeekend: () -> Unit,
    onEditCourse: (Long) -> Unit,
    onAddCourse: (Int, Int, Int, Int) -> Unit
) {
    val sections = remember(state.sectionTimes) { state.sectionTimes.sortedBy { it.section } }
    val weekStart = remember(state.semesterStart, state.currentWeek) {
        state.semesterStart.plusWeeks((state.currentWeek - 1).toLong())
    }
    val blocks = remember(state.weekCourses, sections) {
        mergeConsecutiveCourses(state.weekCourses, sections)
    }
    val todayDate = now.toLocalDate()
    val todayWeekday = remember(todayDate, weekStart) {
        todayDate.takeIf { !it.isBefore(weekStart) && !it.isAfter(weekStart.plusDays(6)) }
            ?.dayOfWeek?.value
    }
    // 周末没课就只排周一到周五，每列能宽出四成；有周末课程时始终显示 7 天
    val hasWeekendCourses = remember(blocks) { blocks.any { it.weekday >= 6 } }
    val weekdays = if (hasWeekendCourses || showEmptyWeekend) (1..7).toList() else (1..5).toList()
    val nowTime = now.toLocalTime()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val metrics = remember(maxWidth, maxHeight, sections.size, weekdays.size) {
                weekGridMetrics(maxWidth.value, maxHeight.value, sections.size, weekdays.size)
            }
            val axisWidth = metrics.axisWidthDp.dp
            val dayWidth = metrics.dayWidthDp.dp
            val headerHeight = metrics.headerHeightDp.dp
            val sectionHeight = metrics.sectionHeightDp.dp
            Row(modifier = Modifier.fillMaxSize()) {
                Column {
                    WeekGridCorner(weekStart, axisWidth, headerHeight)
                    WeekSectionAxis(sections, axisWidth, sectionHeight)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row {
                        weekdays.forEach { weekday ->
                            WeekdayHeader(
                                weekday = weekday,
                                date = weekStart.plusDays((weekday - 1).toLong()),
                                width = dayWidth,
                                height = headerHeight
                            )
                        }
                    }
                    Row {
                        weekdays.forEach { weekday ->
                            WeekdayColumn(
                                sections = sections,
                                courses = blocks.filter { it.weekday == weekday },
                                width = dayWidth,
                                sectionHeight = sectionHeight,
                                courseFontSp = metrics.courseFontSp,
                                isToday = weekday == todayWeekday,
                                nowTime = nowTime?.takeIf { weekday == todayWeekday },
                                onEditCourse = onEditCourse,
                                onAddCourse = { section ->
                                    onAddCourse(
                                        weekday,
                                        section,
                                        section,
                                        state.currentWeek
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
        if (!hasWeekendCourses) {
            WeekendToggleRow(collapsed = !showEmptyWeekend, onToggle = onToggleWeekend)
        }
    }
}

@Composable
private fun WeekendToggleRow(collapsed: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (collapsed) "周六、周日没有课，已收起" else "正在显示全部 7 天",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        TextButton(
            onClick = onToggle,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
        ) {
            Text(
                text = if (collapsed) "显示周末" else "收起周末",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun WeekGridCorner(
    weekStart: LocalDate,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .drawBehind { drawGridBottomLine(this, 1.dp.toPx()) }
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "${weekStart.monthValue}月",
                style = MaterialTheme.typography.labelMedium,
                fontFamily = com.example.courseschedule.ui.theme.AppDisplayFont,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** 表头底部那条稍重的横线，把星期行和课程网格分开。 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGridBottomLine(
    scope: androidx.compose.ui.graphics.drawscope.DrawScope,
    strokeWidth: Float
) {
    // 颜色在 Composable 外取不到，这里用半透明墨色，日夜都读得出
    scope.drawLine(
        color = Color(0x33808890),
        start = Offset(0f, scope.size.height - strokeWidth / 2f),
        end = Offset(scope.size.width, scope.size.height - strokeWidth / 2f),
        strokeWidth = strokeWidth
    )
}

@Composable
private fun WeekdayHeader(
    weekday: Int,
    date: LocalDate,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp
) {
    val isToday = date == today()
    Surface(
        modifier = Modifier
            .width(width)
            .height(height),
        color = if (isToday) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = weekdayText(weekday),
                color = if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    androidx.compose.ui.graphics.Color.Transparent
                }
            ) {
                Text(
                    text = date.dayOfMonth.toString(),
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    color = if (isToday) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    },
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun WeekSectionAxis(
    sections: List<SectionTime>,
    width: androidx.compose.ui.unit.Dp,
    sectionHeight: androidx.compose.ui.unit.Dp
) {
    Column(modifier = Modifier.width(width)) {
        sections.forEach { section ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sectionHeight),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f),
                border = BorderStroke(
                    0.5.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = section.section.toString(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 12.sp
                    )
                    if (sectionHeight >= 38.dp) {
                        Text(
                            text = section.start.toShortText(),
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = section.end.toShortText(),
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayColumn(
    sections: List<SectionTime>,
    courses: List<CourseEntity>,
    width: androidx.compose.ui.unit.Dp,
    sectionHeight: androidx.compose.ui.unit.Dp,
    courseFontSp: Float,
    isToday: Boolean = false,
    nowTime: LocalTime? = null,
    onEditCourse: (Long) -> Unit,
    onAddCourse: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(sectionHeight * sections.size)
    ) {
        sections.forEachIndexed { index, section ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(sectionHeight)
                    .offset(y = sectionHeight * index)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = "添加第${section.section}节课程"
                    ) { onAddCourse(section.section) },
                color = if (isToday) {
                    // 今天的整列刷一层极浅的主色底，扫一眼即可定位
                    MaterialTheme.colorScheme.primaryContainer.copy(
                        alpha = if (isAppInDarkTheme()) 0.7f else 0.35f
                    )
                } else if (index % 2 == 0) {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                },
                border = BorderStroke(
                    0.5.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                )
            ) {}
        }
        courses.forEach { block ->
            val startIndex = sections.indexOfFirst { it.section == block.startSection }
            val endIndex = sections.indexOfLast { it.section == block.endSection }
            if (startIndex >= 0 && endIndex >= startIndex) {
                // 今天已经上完的课调淡
                val finished = nowTime != null &&
                    sections[endIndex].end.let { end -> !nowTime.isBefore(end) }
                WeekCourseCard(
                    block = block,
                    modifier = Modifier
                        .offset(
                            x = 2.dp,
                            y = sectionHeight * startIndex + 2.dp
                        )
                        .width(width - 4.dp)
                        .height(sectionHeight * (endIndex - startIndex + 1) - 4.dp)
                        // 课程定位完成后再淡化，避免透明图层裁掉较靠下的课程块。
                        .alpha(if (finished) 0.5f else 1f),
                    fontSizeSp = courseFontSp,
                    onClick = { onEditCourse(block.id) }
                )
            }
        }
    }
}

@Composable
private fun WeekCourseCard(
    block: CourseEntity,
    modifier: Modifier,
    fontSizeSp: Float,
    onClick: () -> Unit
) {
    val isDark = isAppInDarkTheme()
    val palette = remember(isDark) { CoursePalette.colors(isDark) }
    val color = palette[CoursePalette.indexFor(block.name, block.colorIndex)]
    // 课程名同样去掉括号补充（如「（下）」「（实验）」），完整名称在编辑页
    val nameText = block.name.replace(BracketNote, "").trim().ifBlank { block.name }
    val titleFontSizeSp = fontSizeSp.coerceAtLeast(10f)
    val detailFontSizeSp = (fontSizeSp - 0.5f).coerceAtLeast(9.5f)
    // 格子宽度有限：一律去掉括号补充信息（校区标记/实验室备注等），
    // 保证房间号完整显示；完整地点信息点进编辑页可见
    val locationText = block.location.replace(BracketNote, "").trim()
    val interactionSource = rememberPressInteractionSource()
    // 深色下 12 种卡片底色彼此几乎一样、和空格也分不开（约 1.2:1）：
    // 改用课程色 20% 混入面板色 + 左侧 3dp 课程色条，文字用正文色
    val surfaceColor = MaterialTheme.colorScheme.surface
    val blockColor = if (isDark) lerp(surfaceColor, color.marker, 0.2f) else color.background
    val titleColor = if (isDark) MaterialTheme.colorScheme.onSurface else color.accent
    val detailColor = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else color.accent
    val stripe = color.marker
    Surface(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.94f)
            // 活力撞色：2dp 小阴影，画在格子里面，上下相邻的课之间自然留出缝
            .hardShadow(RoundedCornerShape(6.dp), Brutal.BadgeShadow, interactionSource = interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "编辑${block.name}"
            ) { onClick() },
        shape = RoundedCornerShape(6.dp),
        color = blockColor,
        // 活力撞色：墨黑细描边
        border = when {
            Brutal.enabled -> BorderStroke(1.dp, Brutal.edge)
            isDark -> null
            else -> BorderStroke(1.dp, color.accent.copy(alpha = 0.14f))
        }
    ) {
        Column(
            modifier = Modifier
                .then(
                    if (isDark) {
                        Modifier.drawBehind {
                            drawRect(color = stripe, size = Size(3.dp.toPx(), size.height))
                        }
                    } else {
                        Modifier
                    }
                )
                .padding(start = if (isDark) 6.dp else 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = nameText,
                color = titleColor,
                fontWeight = FontWeight.SemiBold,
                fontSize = titleFontSizeSp.sp,
                lineHeight = (titleFontSizeSp + 1.5f).sp,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
            if (locationText.isNotBlank()) {
                Text(
                    text = locationText,
                    color = detailColor,
                    fontSize = detailFontSizeSp.sp,
                    lineHeight = (detailFontSizeSp + 1f).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

        }
    }
}

private val BracketNote = Regex("[（(][^（）()]*[）)]")

private fun LocalTime.toShortText(): String =
    "%02d:%02d".format(hour, minute)

@Composable
private fun ScheduleRowItem(
    row: DayScheduleRow,
    sectionTimes: List<SectionTime>,
    timeState: CourseTimeState,
    now: LocalDateTime,
    onEditCourse: (Long) -> Unit,
    onAddCourse: () -> Unit,
    modifier: Modifier = Modifier
) {
    val typography = MaterialTheme.typography
    val cardHeight = with(LocalDensity.current) {
        typography.titleMedium.lineHeight.toDp() * 2 + typography.bodyMedium.lineHeight.toDp() + 28.dp
    }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        val cardModifier = Modifier.weight(1f).heightIn(min = cardHeight)
        SectionTimeLabel(
            startSection = row.startSection,
            endSection = row.endSection,
            startTime = row.startTime,
            endTime = row.endTime,
            timeState = timeState
        )
        if (row.course != null) {
            val nowTime = now.toLocalTime()
            val start = row.startTime
            val end = row.endTime
            val timeLabel = when (timeState) {
                CourseTimeState.IN_PROGRESS -> if (end != null) {
                    "上课中 · 还剩 ${formatMinutes(remainingMinutes(nowTime, end))}"
                } else {
                    "上课中"
                }
                CourseTimeState.NEXT -> start?.let { "下一节 · ${it.toShortText()}" } ?: "下一节"
                CourseTimeState.FINISHED -> "已结束"
                CourseTimeState.NONE -> null
            }
            val fraction = if (timeState == CourseTimeState.IN_PROGRESS && start != null && end != null) {
                progressFraction(start, end, nowTime)
            } else {
                null
            }
            CourseCard(
                course = row.course,
                modifier = cardModifier,
                sectionTimes = sectionTimes,
                showScheduleDetails = false,
                showImportedStatus = false,
                useCurvedAccent = true,
                compactDetails = true,
                timeState = timeState,
                timeLabel = timeLabel,
                progress = fraction,
                onClick = { onEditCourse(row.course.id) }
            )
        } else {
            EmptySectionCard(
                modifier = cardModifier,
                onClick = onAddCourse
            )
        }
    }
}

@Composable
private fun SectionTimeLabel(
    startSection: Int,
    endSection: Int,
    startTime: LocalTime?,
    endTime: LocalTime?,
    timeState: CourseTimeState = CourseTimeState.NONE
) {
    Column(
        modifier = Modifier
            .width(56.dp)
            .padding(top = 8.dp)
            .alpha(if (timeState == CourseTimeState.FINISHED) 0.5f else 1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (startSection == endSection) "$startSection" else "$startSection-$endSection",
            style = MaterialTheme.typography.titleLarge,
            color = if (timeState == CourseTimeState.IN_PROGRESS) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
        Text(
            text = "节",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = timeRangeText(startTime, endTime),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EmptySectionCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = rememberPressInteractionSource()
    // 虚线 = 还没填的空位；点击后按压回弹，再进入添加页
    Surface(
        modifier = modifier
            .pressScale(interactionSource, pressedScale = 0.97f)
            .dashedBorder(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                cornerRadius = 14.dp
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "添加课程"
            ) { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "添加课程",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

private const val DEFAULT_SCHEDULE_WEEKS = 20

@Composable
private fun WeekPickerDialog(
    currentWeek: Int,
    totalWeeks: Int = DEFAULT_SCHEDULE_WEEKS,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    // 打开时直接滚到当前周附近，不用从第 1 周往下找
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = (currentWeek - 3).coerceIn(0, totalWeeks - 1)
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.extraLarge,
        title = { Text("选择周次") },
        text = {
            LazyColumn(
                state = listState,
                modifier = Modifier.height(360.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items((1..totalWeeks).toList()) { week ->
                    val isCurrent = week == currentWeek
                    Text(
                        text = "第 $week 周",
                        color = if (isCurrent) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(
                                if (isCurrent) MaterialTheme.colorScheme.tertiaryContainer
                                else Color.Transparent
                            )
                            .clickable { onSelect(week) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
private fun EmptyCourseCard(
    message: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 空白日：虚线框的「留白页」，而不是一张和有课时一样的实心卡。
    Box(
        modifier = modifier
            .fillMaxWidth()
            .dashedBorder(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                cornerRadius = 20.dp
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 24.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp).size(24.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "享受空闲时间，也可以补充一节课程",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(onClick = onClick) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("添加课程")
            }
        }
    }
}

private data class DayScheduleRow(
    val key: String,
    val startSection: Int,
    val endSection: Int,
    val startTime: LocalTime?,
    val endTime: LocalTime?,
    val course: CourseEntity?
)

private data class SectionGroup(
    val startSection: Int,
    val endSection: Int,
    val startTime: LocalTime,
    val endTime: LocalTime
)

private fun buildScheduleRows(
    courses: List<CourseEntity>,
    sectionTimes: List<SectionTime>,
    showEmptySections: Boolean
): List<DayScheduleRow> {
    val sortedCourses = courses.sortedWith(
        compareBy<CourseEntity> { it.startSection }.thenBy { it.endSection }.thenBy { it.name }
    )
    if (!showEmptySections) {
        return sortedCourses.map { course -> course.toScheduleRow(sectionTimes) }
    }

    val renderedCourseIds = mutableSetOf<Long>()
    val rows = mutableListOf<DayScheduleRow>()
    sectionGroups(sectionTimes).forEach { group ->
        val alreadyCovered = sortedCourses.any { course ->
            course.id in renderedCourseIds &&
                course.startSection <= group.endSection &&
                course.endSection >= group.startSection
        }
        if (alreadyCovered) return@forEach

        val course = sortedCourses.firstOrNull { candidate ->
            candidate.id !in renderedCourseIds &&
                candidate.startSection <= group.endSection &&
                candidate.endSection >= group.startSection
        }
        if (course != null) {
            renderedCourseIds += course.id
            rows += course.toScheduleRow(sectionTimes)
        } else {
            rows += DayScheduleRow(
                key = "empty-${group.startSection}-${group.endSection}",
                startSection = group.startSection,
                endSection = group.endSection,
                startTime = group.startTime,
                endTime = group.endTime,
                course = null
            )
        }
    }

    sortedCourses
        .filterNot { it.id in renderedCourseIds }
        .forEach { rows += it.toScheduleRow(sectionTimes) }
    return rows.sortedWith(
        compareBy<DayScheduleRow> { it.startSection }
            .thenBy { it.course == null }
            .thenBy { it.endSection }
    )
}

private fun CourseEntity.toScheduleRow(sectionTimes: List<SectionTime>): DayScheduleRow =
    DayScheduleRow(
        key = "course-$id-$startSection-$endSection",
        startSection = startSection,
        endSection = endSection,
        startTime = ScheduleTime.startOf(sectionTimes, startSection),
        endTime = ScheduleTime.endOf(sectionTimes, endSection),
        course = this
    )

private fun sectionGroups(sectionTimes: List<SectionTime>): List<SectionGroup> {
    val sorted = sectionTimes.sortedBy { it.section }
    if (sorted.isEmpty()) return emptyList()

    val groups = mutableListOf<SectionGroup>()
    var first = sorted.first()
    var last = first
    sorted.drop(1).forEach { next ->
        val gapMinutes = Duration.between(last.end, next.start).toMinutes()
        val isContinuous = next.section == last.section + 1 && gapMinutes in 0..10
        if (isContinuous) {
            last = next
        } else {
            groups += SectionGroup(first.section, last.section, first.start, last.end)
            first = next
            last = next
        }
    }
    groups += SectionGroup(first.section, last.section, first.start, last.end)
    return groups
}

private fun timeRangeText(start: LocalTime?, end: LocalTime?): String {
    if (start == null || end == null) return "时间\n未设置"
    return "%02d:%02d\n-\n%02d:%02d".format(
        start.hour,
        start.minute,
        end.hour,
        end.minute
    )
}
