package com.example.courseschedule.ui.editor

import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import com.example.courseschedule.ui.theme.Brutal
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import com.example.courseschedule.ui.brutal.AlertDialog
import com.example.courseschedule.ui.brutal.Button
import com.example.courseschedule.ui.brutal.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.courseschedule.ui.brutal.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import com.example.courseschedule.ui.GuardLeaving
import com.example.courseschedule.data.local.WeekType
import com.example.courseschedule.domain.weekdayText
import com.example.courseschedule.ui.components.CoursePalette
import com.example.courseschedule.ui.theme.isAppInDarkTheme
import com.example.courseschedule.ui.icons.DeleteOutline

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CourseEditorScreen(
    state: CourseEditorUiState,
    isNew: Boolean,
    onUpdate: ((CourseEditorUiState) -> CourseEditorUiState) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    hasUnsavedChanges: Boolean = false
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    GuardLeaving(if (hasUnsavedChanges) "课程的修改还没保存，离开后会丢失。" else null)

    val handleBack: () -> Unit = {
        if (hasUnsavedChanges) {
            showDiscardConfirm = true
        } else {
            onBack()
        }
    }
    BackHandler(enabled = hasUnsavedChanges) { showDiscardConfirm = true }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = { Text("保存修改？") },
            text = { Text("这门课的修改还没保存，离开后会丢失。") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    // 校验不通过时留在页面并显示错误；保存成功后由 state.saved 返回
                    onSave()
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDiscardConfirm = false
                    onBack()
                }) { Text("不保存", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除课程") },
            text = { Text("确定删除“${state.name}”这条课程记录吗？此操作无法撤销。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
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
                        text = if (isNew) "手动添加课程" else "编辑课程",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        },
        bottomBar = {
            if (!state.isLoading) {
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onSave,
                            enabled = !state.isDeleting,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                        ) {
                            Text("保存课程")
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (state.isLoading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Text(
                    text = "正在读取课程…",
                    modifier = Modifier.padding(top = 12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            EditorSection(
                title = "基本信息",
                subtitle = "课程名称是课表中最醒目的内容"
            ) {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { value -> onUpdate { it.copy(name = value) } },
                    label = { Text("课程名称") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.teacher,
                    onValueChange = { value -> onUpdate { it.copy(teacher = value) } },
                    label = { Text("教师") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.location,
                    onValueChange = { value -> onUpdate { it.copy(location = value) } },
                    label = { Text("地点") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }

            EditorSection(
                title = "卡片颜色",
                subtitle = "用颜色帮助你更快区分课程"
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isDark = isAppInDarkTheme()
                    val palette = remember(isDark) { CoursePalette.colors(isDark) }
                    palette.forEachIndexed { index, color ->
                        val selected = state.colorIndex == index
                        val scale by animateFloatAsState(
                            targetValue = if (selected) 1f else 0.92f,
                            label = "course-color-scale"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onUpdate { it.copy(colorIndex = index) }
                                }
                                .semantics {
                                    contentDescription = "${color.name}课程卡片颜色"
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
                                    .background(if (isDark) color.marker else color.background, CircleShape)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                2.dp,
                                                if (isDark) MaterialTheme.colorScheme.onSurface else color.accent,
                                                CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = if (isDark) MaterialTheme.colorScheme.background else color.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            EditorSection(
                title = "上课安排",
                subtitle = "选择固定的星期、节次与教学周"
            ) {
                Text(
                    text = "星期",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 4
                ) {
                    (1..7).forEach { weekday ->
                        FilterChip(
                            selected = state.weekday == weekday,
                            onClick = { onUpdate { it.copy(weekday = weekday) } },
                            label = { Text(weekdayText(weekday)) },
                            modifier = Modifier
                                .widthIn(min = 64.dp)
                                .heightIn(min = 48.dp)
                        )
                    }
                }

                NumberFields(
                    leftLabel = "开始节次",
                    leftValue = state.startSection,
                    onLeftChange = { value -> onUpdate { it.copy(startSection = value) } },
                    rightLabel = "结束节次",
                    rightValue = state.endSection,
                    onRightChange = { value -> onUpdate { it.copy(endSection = value) } }
                )
                NumberFields(
                    leftLabel = "开始周",
                    leftValue = state.startWeek,
                    onLeftChange = { value -> onUpdate { it.copy(startWeek = value) } },
                    rightLabel = "结束周",
                    rightValue = state.endWeek,
                    onRightChange = { value -> onUpdate { it.copy(endWeek = value) } }
                )

                Text(
                    text = "单双周",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WeekType.entries.forEach { type ->
                        FilterChip(
                            selected = state.weekType == type,
                            onClick = { onUpdate { it.copy(weekType = type) } },
                            label = { Text(weekTypeText(type)) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            state.errorMessage?.let { message ->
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

            if (!isNew) {
                EditorSection(
                    title = "删除课程",
                    subtitle = "删除后无法恢复，请确认不再需要这条课程"
                ) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        enabled = !state.isDeleting,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = if (state.isDeleting) "正在删除…" else "删除课程",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSection(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            subtitle?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
private fun NumberFields(
    leftLabel: String,
    leftValue: String,
    onLeftChange: (String) -> Unit,
    rightLabel: String,
    rightValue: String,
    onRightChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = leftValue,
            onValueChange = { onLeftChange(it.filter(Char::isDigit)) },
            label = { Text(leftLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            singleLine = true
        )
        OutlinedTextField(
            value = rightValue,
            onValueChange = { onRightChange(it.filter(Char::isDigit)) },
            label = { Text(rightLabel) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            singleLine = true
        )
    }
}

private fun weekTypeText(type: WeekType): String = when (type) {
    WeekType.ALL -> "每周"
    WeekType.SINGLE -> "单周"
    WeekType.DOUBLE -> "双周"
}
