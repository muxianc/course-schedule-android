package com.example.courseschedule.ui.settings

import com.example.courseschedule.ui.theme.currentAppStyle
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import com.example.courseschedule.ui.theme.Brutal
import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import com.example.courseschedule.ui.brutal.AlertDialog
import com.example.courseschedule.ui.brutal.Button
import com.example.courseschedule.ui.brutal.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.courseschedule.ui.brutal.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.courseschedule.ui.brutal.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.calculateWeek
import com.example.courseschedule.domain.today
import com.example.courseschedule.widget.WidgetThemes
import com.example.courseschedule.ui.GuardLeaving
import com.example.courseschedule.ui.components.Motion
import com.example.courseschedule.ui.theme.isAppInDarkTheme
import com.example.courseschedule.ui.theme.paperTopBarColors
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import com.example.courseschedule.ui.icons.CalendarMonth
import com.example.courseschedule.ui.icons.Restore

/** 设置的三页：首屏放常用项，上课时间和学期各占一个二级页面。 */
private enum class SettingsPage { MAIN, SECTION_TIMES, SEMESTERS }

/** 提前提醒的常用分钟数；不在其中的值归为「自定义」。 */
private val ReminderPresets = listOf(5, 10, 15, 20, 30)

private val DateText = DateTimeFormatter.ofPattern("yyyy年M月d日")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSave: (LocalDate, List<SectionTime>, Int, Boolean, Boolean, Boolean, Int) -> Unit,
    onDeleteAllCourses: () -> Unit,
    onCreateSemester: (String, LocalDate) -> Unit,
    onSelectSemester: (Long) -> Unit,
    onBack: () -> Unit,
    onSetSemesterStart: (LocalDate) -> Unit = {}
) {
    val context = LocalContext.current
    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    var sectionTimes by remember(state.sectionTimes) { mutableStateOf(state.sectionTimes) }
    var widgetColorIndex by remember(state.widgetColorIndex) {
        mutableIntStateOf(state.widgetColorIndex)
    }
    var showEmptySections by remember(state.showEmptySections) {
        mutableStateOf(state.showEmptySections)
    }
    var showWeekOverview by remember(state.showWeekOverview) {
        mutableStateOf(state.showWeekOverview)
    }
    var reminderEnabled by remember(state.reminderEnabled) {
        mutableStateOf(state.reminderEnabled)
    }
    var reminderMinutes by remember(state.reminderMinutes) {
        mutableStateOf(state.reminderMinutes.toString())
    }
    var customReminder by remember(state.reminderMinutes) {
        mutableStateOf(state.reminderMinutes !in ReminderPresets)
    }
    var localError by remember { mutableStateOf<String?>(null) }
    var showDeleteAllDialog by remember { mutableStateOf(false) }
    var showCreateSemester by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showResetTimesDialog by remember { mutableStateOf(false) }
    var exactAlarmRefresh by remember { mutableIntStateOf(0) }
    val hasExactAlarmAccess = remember(exactAlarmRefresh) {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
        if (!granted) localError = "需要通知权限才能发送上课提醒"
    }
    val exactAlarmPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        exactAlarmRefresh++
    }

    val timesChanged = sectionTimes.sortedBy { it.section } != state.sectionTimes.sortedBy { it.section }
    val hasUnsavedChanges = !state.isLoading && (
        timesChanged ||
            widgetColorIndex != state.widgetColorIndex ||
            showEmptySections != state.showEmptySections ||
            showWeekOverview != state.showWeekOverview ||
            reminderEnabled != state.reminderEnabled ||
            reminderMinutes != state.reminderMinutes.toString()
        )

    fun trySave() {
        val minutes = reminderMinutes.toIntOrNull()
        val error = validateSectionTimes(sectionTimes)
            ?: if (minutes == null || minutes !in 0..120) {
                "提醒时间请输入 0 到 120 分钟"
            } else if (reminderEnabled && !hasExactAlarmAccess) {
                "请先允许“准时提醒”权限"
            } else {
                null
            }
        if (error != null) {
            localError = error
            if (validateSectionTimes(sectionTimes) != null) page = SettingsPage.SECTION_TIMES
        } else {
            onSave(
                state.semesterStart,
                sectionTimes.sortedBy { it.section },
                widgetColorIndex,
                showEmptySections,
                showWeekOverview,
                reminderEnabled,
                checkNotNull(minutes)
            )
        }
    }

    fun handleBack() {
        when {
            state.isSaving || state.saved -> Unit
            page == SettingsPage.SECTION_TIMES && timesChanged -> showDiscardDialog = true
            page != SettingsPage.MAIN -> page = SettingsPage.MAIN
            hasUnsavedChanges -> showDiscardDialog = true
            else -> onBack()
        }
    }

    BackHandler(
        enabled = state.isSaving || state.saved || page != SettingsPage.MAIN || hasUnsavedChanges
    ) { handleBack() }
    GuardLeaving(if (hasUnsavedChanges && !state.isSaving) "设置还没保存，离开后这些修改会丢失。" else null)

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    if (showDiscardDialog) {
        val leavingSectionTimes = page == SettingsPage.SECTION_TIMES
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("有未保存的修改") },
            text = {
                Text(
                    if (leavingSectionTimes) {
                        "保存后会退出设置。放弃上课时间的修改后会返回设置首页。"
                    } else {
                        "退出设置前，可以保存当前修改或放弃修改。"
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    trySave()
                }) { Text("保存并退出") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("继续编辑") }
                TextButton(onClick = {
                    showDiscardDialog = false
                    if (leavingSectionTimes) {
                        sectionTimes = state.sectionTimes
                        localError = null
                        page = SettingsPage.MAIN
                    } else {
                        onBack()
                    }
                }) { Text("放弃修改", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    if (showResetTimesDialog) {
        AlertDialog(
            onDismissRequest = { showResetTimesDialog = false },
            title = { Text("恢复默认上课时间？") },
            text = { Text("恢复为 ${ScheduleTime.defaults.size} 节的默认作息，点“保存设置”后才生效。") },
            confirmButton = {
                TextButton(onClick = {
                    showResetTimesDialog = false
                    sectionTimes = ScheduleTime.defaults
                    localError = null
                }) { Text("恢复") }
            },
            dismissButton = {
                TextButton(onClick = { showResetTimesDialog = false }) { Text("取消") }
            }
        )
    }

    if (showDeleteAllDialog) {
        val activeSemesterName = state.semesters
            .firstOrNull { it.id == state.activeSemesterId }
            ?.name
            ?: "当前学期"
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("清空“$activeSemesterName”？") },
            text = { Text("只删除这个学期的课程，其他学期不受影响。此操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAllCourses()
                    }
                ) {
                    Text("全部删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (showCreateSemester) {
        var newName by remember { mutableStateOf("") }
        var newStartDate by remember { mutableStateOf(state.semesterStart) }
        AlertDialog(
            onDismissRequest = { showCreateSemester = false },
            title = { Text("新建学期") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = {
                            newName = it.filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch.isWhitespace() }
                        },
                        label = { Text("学期名称") },
                        placeholder = { Text("如 2025-2026学年第一学期") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val datePicker = remember(newStartDate) {
                        DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                newStartDate = LocalDate.of(year, month + 1, dayOfMonth)
                            },
                            newStartDate.year,
                            newStartDate.monthValue - 1,
                            newStartDate.dayOfMonth
                        )
                    }
                    OutlinedButton(
                        onClick = { datePicker.show() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("开学日期 · ${newStartDate.format(DateText)}")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = newName.isNotBlank() && !state.isSavingSemester,
                    onClick = {
                        showCreateSemester = false
                        onCreateSemester(newName.trim(), newStartDate)
                    }
                ) {
                    Text("创建")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateSemester = false }) {
                    Text("取消")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when (page) {
                            SettingsPage.MAIN -> "设置"
                            SettingsPage.SECTION_TIMES -> "上课时间"
                            SettingsPage.SEMESTERS -> "学期"
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { handleBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                },
                colors = paperTopBarColors()
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            // 学期页的操作都是立即生效的，不需要保存按钮
            if (page != SettingsPage.SEMESTERS && !state.isLoading) {
                SaveBar(
                    error = localError ?: state.errorMessage,
                    isSaving = state.isSaving,
                    onSave = { trySave() }
                )
            }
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
                        text = "正在读取设置…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return@Scaffold
        }

        AnimatedContent(
            targetState = page,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal ||
                    initialState == SettingsPage.MAIN
                val direction = if (forward && targetState != SettingsPage.MAIN) 1 else -1
                (fadeIn(tween(220, delayMillis = 40)) +
                    slideInHorizontally(tween(280, easing = Motion.Standard)) { it / 10 * direction }) togetherWith
                    (fadeOut(tween(120)) +
                        slideOutHorizontally(tween(220, easing = Motion.Standard)) { -it / 14 * direction })
            },
            label = "settings_page"
        ) { current ->
            when (current) {
                SettingsPage.MAIN -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "home") {
                        SettingsSection("默认课表") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = !showWeekOverview,
                                    onClick = { showWeekOverview = false },
                                    label = { Text("单日课程") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                                FilterChip(
                                    selected = showWeekOverview,
                                    onClick = { showWeekOverview = true },
                                    label = { Text("本周课表") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                )
                            }
                            AnimatedVisibility(
                                visible = !showWeekOverview,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                SettingSwitchRow(
                                    title = "显示无课节次",
                                    checked = showEmptySections,
                                    onCheckedChange = { showEmptySections = it }
                                )
                            }
                        }
                    }

                    item(key = "reminder") {
                        SettingsSection("课程提醒") {
                            SettingSwitchRow(
                                title = "上课前通知",
                                checked = reminderEnabled,
                                onCheckedChange = { enabled ->
                                    localError = null
                                    if (
                                        enabled &&
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS
                                        ) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS
                                        )
                                    } else {
                                        reminderEnabled = enabled
                                    }
                                }
                            )
                            AnimatedVisibility(
                                visible = reminderEnabled,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        text = "提前多久提醒",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    // 换行排列：横向滚动会在卡片边缘把最后一个选项切掉一半
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ReminderPresets.forEach { preset ->
                                            FilterChip(
                                                selected = !customReminder && reminderMinutes == preset.toString(),
                                                onClick = {
                                                    customReminder = false
                                                    reminderMinutes = preset.toString()
                                                    localError = null
                                                },
                                                label = { Text("$preset 分钟") },
                                                modifier = Modifier.heightIn(min = 48.dp)
                                            )
                                        }
                                        FilterChip(
                                            selected = customReminder,
                                            onClick = { customReminder = true },
                                            label = { Text("自定义") },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        )
                                    }
                                    AnimatedVisibility(
                                        visible = customReminder,
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically()
                                    ) {
                                        OutlinedTextField(
                                            value = reminderMinutes,
                                            onValueChange = {
                                                reminderMinutes = it.filter(Char::isDigit).take(3)
                                                localError = null
                                            },
                                            label = { Text("提前提醒") },
                                            placeholder = { Text("0–120") },
                                            suffix = { Text("分钟") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    if (!hasExactAlarmAccess) {
                                        OutlinedButton(
                                            onClick = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                    exactAlarmPermissionLauncher.launch(
                                                        Intent(
                                                            AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                            Uri.parse("package:${context.packageName}")
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        ) {
                                            Text("允许准时提醒")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "widget") {
                        SettingsSection("桌面小组件主题色") {
                            WidgetColorPicker(
                                selectedIndex = widgetColorIndex,
                                onSelect = { widgetColorIndex = it }
                            )
                        }
                    }

                    item(key = "schedule") {
                        val activeSemester = state.semesters.firstOrNull { it.id == state.activeSemesterId }
                        SettingsSection("课表与学期") {
                            SettingsNavRow(
                                title = "上课时间",
                                subtitle = sectionTimesSummary(sectionTimes),
                                badge = if (timesChanged) "未保存" else null,
                                onClick = { page = SettingsPage.SECTION_TIMES }
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            SettingsNavRow(
                                title = "学期",
                                subtitle = activeSemester?.let {
                                    "${it.name} · ${semesterWeekText(it.startDate)}"
                                } ?: "暂无学期信息",
                                onClick = { page = SettingsPage.SEMESTERS }
                            )
                        }
                    }
                }

                SettingsPage.SECTION_TIMES -> SectionTimesPage(
                    sectionTimes = sectionTimes,
                    onChange = {
                        sectionTimes = it
                        localError = null
                    },
                    onReset = { showResetTimesDialog = true }
                )

                SettingsPage.SEMESTERS -> SemestersPage(
                    state = state,
                    onSelectSemester = onSelectSemester,
                    onCreateSemester = { showCreateSemester = true },
                    onSetSemesterStart = onSetSemesterStart,
                    onClearCourses = { showDeleteAllDialog = true }
                )
            }
        }
    }
}

/** 底部保存栏：错误提示放在按钮正上方，点保存时一定看得到。 */
@Composable
private fun SaveBar(
    error: String?,
    isSaving: Boolean,
    onSave: () -> Unit
) {
    // 活力撞色：和页面同色，顶上一条墨黑线；纸质文具保持原来浮起的白色底栏
    val brutal = Brutal.enabled
    val edge = Brutal.edge
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (brutal) {
                    Modifier.drawWithContent {
                        drawContent()
                        drawLine(edge, Offset(0f, 0f), Offset(size.width, 0f), Brutal.EdgeWidth.toPx())
                    }
                } else {
                    Modifier
                }
            ),
        color = if (brutal) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface,
        tonalElevation = if (brutal) 0.dp else 3.dp,
        shadowElevation = if (brutal) 0.dp else 8.dp
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = error != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = error.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Button(
                onClick = onSave,
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Text(if (isSaving) "正在保存…" else "保存设置")
            }
        }
    }
}

/**
 * 小组件颜色：直接列出小组件实际的 8 种背景色。
 * 2.1.6 这里列的是 12 种课程色，小组件却只有 8 种背景、按序号对应，选「珊瑚」出来是蓝色。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetColorPicker(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val isDark = isAppInDarkTheme()
    // 色块和名字跟随当前界面风格（活力撞色的第 0、6 种和纸质文具不同）
    val style = currentAppStyle()
    val brutal = Brutal.enabled
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 换行排列：8 个色块一行放不下，横向滚动会把最后一个切掉一半
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetThemes.forEachIndexed { index, theme ->
                val selected = selectedIndex == index
                val scale by animateFloatAsState(
                    targetValue = if (selected) 1f else 0.92f,
                    label = "widget-color-scale"
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(index) }
                        .semantics {
                            contentDescription = "${theme.name(style)}小组件颜色"
                            this.selected = selected
                            role = Role.RadioButton
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .background(Color(theme.color(style, isDark)), CircleShape)
                            .border(
                                width = when {
                                    brutal && selected -> Brutal.StrongEdgeWidth
                                    brutal -> Brutal.EdgeWidth
                                    selected -> 2.dp
                                    else -> 1.dp
                                },
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    brutal -> Brutal.edge
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
        Text(
            text = "${(WidgetThemes.getOrNull(selectedIndex) ?: WidgetThemes.first()).name(style)} · 风格和课程配色跟随 App",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** 上课时间二级页：按上午 / 下午 / 晚上分组，一节一行。 */
@Composable
private fun SectionTimesPage(
    sectionTimes: List<SectionTime>,
    onChange: (List<SectionTime>) -> Unit,
    onReset: () -> Unit
) {
    val sorted = sectionTimes.sortedBy { it.section }
    val overlaps = overlappingSections(sorted)
    val lastSection = sorted.lastOrNull()?.section
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "hint") {
            Text(
                text = "课程按节次编号对应到课表上。修改后点底部“保存设置”生效。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }
        sorted.forEachIndexed { index, item ->
            val period = periodOf(item.start)
            if (index == 0 || periodOf(sorted[index - 1].start) != period) {
                item(key = "period-$index-$period") {
                    Text(
                        text = period,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp, top = if (index == 0) 0.dp else 8.dp)
                    )
                }
            }
            item(key = "section-${item.section}") {
                CompactSectionTimeRow(
                    item = item,
                    canDelete = item.section == lastSection && sorted.size > 1,
                    overlapsPrevious = item.section in overlaps,
                    onChange = { changed ->
                        onChange(sectionTimes.map { if (it.section == item.section) changed else it })
                    },
                    onDelete = {
                        onChange(sectionTimes.filterNot { it.section == item.section })
                    }
                )
            }
        }
        item(key = "actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val nextSection = (sorted.lastOrNull()?.section ?: 0) + 1
                OutlinedButton(
                    onClick = {
                        val previousEnd = sorted.lastOrNull()?.end ?: LocalTime.of(8, 0)
                        val nextStart = previousEnd.plusMinutes(5)
                        // 跨过午夜时不再追加，避免出现结束早于开始的节次
                        if (nextStart.isAfter(previousEnd) && nextStart.plusMinutes(45).isAfter(nextStart)) {
                            onChange(
                                sectionTimes + SectionTime(
                                    section = nextSection,
                                    start = nextStart,
                                    end = nextStart.plusMinutes(45)
                                )
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text("添加第 $nextSection 节")
                }
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("恢复默认")
                }
            }
        }
    }
}

/** 学期二级页：当前学期与开学日期、全部学期、清空课程。这里的操作都立即生效。 */
@Composable
private fun SemestersPage(
    state: SettingsUiState,
    onSelectSemester: (Long) -> Unit,
    onCreateSemester: () -> Unit,
    onSetSemesterStart: (LocalDate) -> Unit,
    onClearCourses: () -> Unit
) {
    val context = LocalContext.current
    val active = state.semesters.firstOrNull { it.id == state.activeSemesterId }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.errorMessage?.let { message ->
            item(key = "error") { SettingsErrorCard(message) }
        }
        if (active != null) {
            item(key = "current") {
                SettingsSection("当前学期") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = active.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "开学 ${active.startDate.format(DateText)} · ${semesterWeekText(active.startDate)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, year, month, dayOfMonth ->
                                    onSetSemesterStart(LocalDate.of(year, month + 1, dayOfMonth))
                                },
                                active.startDate.year,
                                active.startDate.monthValue - 1,
                                active.startDate.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("修改开学日期")
                    }
                    Text(
                        text = "开学日期决定当前是第几周，会自动对齐到所在周的周一。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item(key = "all") {
            SettingsSection("全部学期") {
                if (state.semesters.isEmpty()) {
                    Text(
                        text = "暂无学期信息",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.semesters.forEach { semester ->
                        SemesterRow(
                            name = semester.name,
                            startDate = semester.startDate,
                            isActive = semester.id == state.activeSemesterId,
                            onSelect = { onSelectSemester(semester.id) }
                        )
                    }
                    OutlinedButton(
                        onClick = onCreateSemester,
                        enabled = !state.isSavingSemester,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text("新建学期")
                    }
                }
            }
        }
        item(key = "data") {
            SettingsSection("课程数据") {
                Text(
                    text = "清空后，本学期手动添加和教务导入的课程都会删除。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onClearCourses,
                    enabled = !state.isClearingCourses,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        if (state.isClearingCourses) "清空中…" else "清空本学期课程",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                AnimatedVisibility(
                    visible = state.coursesCleared,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Text(
                        "本学期课程已清空",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun periodOf(time: LocalTime): String = when {
    time.hour < 12 -> "上午"
    time.hour < 18 -> "下午"
    else -> "晚上"
}

private fun semesterWeekText(start: LocalDate): String {
    val now = today()
    val week = calculateWeek(start, now)
    return if (week == 0) {
        "距离开学还有 ${ChronoUnit.DAYS.between(now, start)} 天"
    } else {
        "第 $week 周"
    }
}

@Composable
private fun SemesterRow(
    name: String,
    startDate: LocalDate,
    isActive: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "开学 ${startDate.format(DateTimeFormatter.ofPattern("yyyy年M月d日"))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isActive) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "当前",
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                TextButton(onClick = onSelect) {
                    Text("设为当前")
                }
            }
        }
    }
}

@Composable
private fun SettingsErrorCard(message: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}
