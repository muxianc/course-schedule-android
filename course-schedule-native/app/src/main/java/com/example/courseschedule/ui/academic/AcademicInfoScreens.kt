package com.example.courseschedule.ui.academic

import com.example.courseschedule.ui.theme.Brutal
import com.example.courseschedule.ui.theme.hardShadow
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import com.example.courseschedule.ui.brutal.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import com.example.courseschedule.ui.icons.Assignment
import com.example.courseschedule.ui.icons.CalendarMonth
import com.example.courseschedule.ui.icons.EventSeat
import com.example.courseschedule.ui.icons.ExpandMore
import com.example.courseschedule.ui.icons.Grade
import com.example.courseschedule.ui.icons.Schedule
import com.example.courseschedule.ui.icons.School

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicGradesScreen(
    state: AcademicLoginUiState,
    onBack: () -> Unit
) {
    AcademicInfoScreenScaffold(title = "成绩", onBack = onBack) { modifier ->
        AcademicGradesContent(state = state, modifier = modifier)
    }
}

@Composable
fun AcademicGradesContent(
    state: AcademicLoginUiState,
    modifier: Modifier = Modifier
) {
    val sections = state.academicPages
        .firstOrNull { it.name.contains("成绩") }
        ?.sections
        .orEmpty()

    if (sections.isEmpty()) {
        AcademicEmptyState(
            icon = Icons.Default.Grade,
            title = "还没有成绩数据",
            description = "前往设置中的“教务系统”，登录后同步即可查看课程成绩。",
            modifier = modifier
        )
        return
    }

    val terms = sections.map { it.title.substringBefore(" ·") }
    val semesterGpaSummaries = sections.map(::calculateSemesterGpa)
    var selectedTerm by rememberSaveable(terms) {
        mutableStateOf(terms.first())
    }
    var gpaExpanded by rememberSaveable(terms) {
        mutableStateOf(false)
    }
    val selectedSection = sections.firstOrNull {
        it.title.substringBefore(" ·") == selectedTerm
    } ?: sections.first()

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SemesterGpaOverviewCard(
                summaries = semesterGpaSummaries,
                selectedTerm = selectedTerm,
                expanded = gpaExpanded,
                onToggle = { gpaExpanded = !gpaExpanded },
                onSelect = { selectedTerm = it }
            )
        }
        item {
            AnimatedContent(
                targetState = selectedTerm,
                transitionSpec = {
                    (fadeIn(
                        animationSpec = tween(
                            durationMillis = 180,
                            delayMillis = 40,
                            easing = FastOutSlowInEasing
                        )
                    ) + slideInVertically(
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        initialOffsetY = { it / 16 }
                    )).togetherWith(
                        fadeOut(animationSpec = tween(100)) + slideOutVertically(
                            animationSpec = tween(160, easing = FastOutSlowInEasing),
                            targetOffsetY = { -it / 20 }
                        )
                    )
                },
                label = "grade-term-content"
            ) { term ->
                val section = sections.firstOrNull {
                    it.title.substringBefore(" ·") == term
                } ?: selectedSection
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${section.title.substringBefore(" ·")} 课程成绩",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    GradeCourseListCard(section)
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicExamsScreen(
    state: AcademicLoginUiState,
    onBack: () -> Unit
) {
    AcademicInfoScreenScaffold(title = "考试安排", onBack = onBack) { modifier ->
        AcademicExamsContent(state = state, modifier = modifier)
    }
}

@Composable
fun AcademicExamsContent(
    state: AcademicLoginUiState,
    modifier: Modifier = Modifier
) {
    val rows = state.academicPages
        .firstOrNull { it.name.contains("考试") }
        ?.rows
        .orEmpty()
    val now = LocalDateTime.now()
    val exams = parseExamItems(rows).sortedForDisplay(now)

    if (exams.isEmpty()) {
        AcademicEmptyState(
            icon = Icons.AutoMirrored.Filled.Assignment,
            title = "暂无考试安排",
            description = "同步教务信息后，这里会按时间展示考试地点、座位号和监考信息。",
            modifier = modifier
        )
        return
    }

    val activeCount = exams.count { it.temporalStatus(now) != ExamTemporalStatus.FINISHED }
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ExamsOverviewCard(
                totalCount = exams.size,
                activeCount = activeCount,
                nextExam = exams.firstOrNull {
                    it.temporalStatus(now) == ExamTemporalStatus.UPCOMING
                }
            )
        }
        items(exams, key = { "${it.courseCode}-${it.examTime}" }) { exam ->
            ExamCard(exam = exam, now = now)
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun SemesterGpaOverviewCard(
    summaries: List<SemesterGpaSummary>,
    selectedTerm: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit
) {
    val selectedSummary = summaries.firstOrNull { it.term == selectedTerm }
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "gpa-expand-arrow"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Surface(
                onClick = onToggle,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.58f)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) {
                        Box(
                            modifier = Modifier.size(44.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Grade, contentDescription = null)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "学期平均绩点 GPA",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (expanded) {
                                "按学分加权计算 · 点击学期查看课程"
                            } else {
                                selectedSummary?.let {
                                    "${it.term} · GPA ${it.averageGpa?.formatGpa() ?: "--"} · 点击展开"
                                } ?: "点击展开查看各学期"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "收起" else "展开",
                        modifier = Modifier.rotate(arrowRotation),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    expandFrom = Alignment.Top
                ) + fadeIn(animationSpec = tween(160, delayMillis = 30)),
                exit = shrinkVertically(
                    animationSpec = tween(190, easing = FastOutSlowInEasing),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(animationSpec = tween(120))
            ) {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    summaries.forEachIndexed { index, summary ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                            )
                        }
                        SemesterGpaRow(
                            summary = summary,
                            selected = summary.term == selectedTerm,
                            onClick = { onSelect(summary.term) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SemesterGpaRow(
    summary: SemesterGpaSummary,
    selected: Boolean,
    onClick: () -> Unit
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "semester-row-container"
    )
    val gpaColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "semester-row-gpa"
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.term,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${summary.courseCount} 门课程 · ${summary.totalCredits.formatCompact()} 学分",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = summary.averageGpa?.formatGpa() ?: "--",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = gpaColor
                )
                Text(
                    text = "GPA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Spacer(Modifier.width(10.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "当前学期",
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun GradeCourseListCard(section: AcademicInfoSection) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            section.rows.forEachIndexed { index, row ->
                GradeCourseRow(row)
                if (index < section.rows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GradeCourseRow(row: List<String>) {
    val courseName = row.firstOrNull().orEmpty().ifBlank { "未命名课程" }
    val score = row.firstOrNull { it.startsWith("成绩 ") }
        ?.removePrefix("成绩 ")
        .orEmpty()
    val gpa = row.firstOrNull { it.startsWith("绩点 ") }
        ?.removePrefix("绩点 ")
        .orEmpty()
    val credit = row.firstOrNull { it.startsWith("学分 ") }
        ?.removePrefix("学分 ")
        .orEmpty()
    val metadata = row.drop(1).filterNot {
        it.startsWith("成绩 ") || it.startsWith("绩点 ") || it.startsWith("学分 ")
    }
    val metadataText = buildList {
        addAll(metadata)
        if (credit.isNotBlank()) add("$credit 学分")
    }.joinToString(" · ")
    val scoreNumber = score.toDoubleOrNull()
    val scoreColor = when {
        scoreNumber == null -> MaterialTheme.colorScheme.tertiary
        scoreNumber >= 90 -> MaterialTheme.colorScheme.primary
        scoreNumber >= 60 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = courseName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (metadataText.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = metadataText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = scoreColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = score.ifBlank { "-" },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scoreColor
                )
            }
            if (gpa.isNotBlank()) {
                Text(
                    text = "GPA $gpa",
                    modifier = Modifier.padding(top = 4.dp, end = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExamsOverviewCard(
    totalCount: Int,
    activeCount: Int,
    nextExam: ExamDisplayItem?
) {
    Surface(
        modifier = Modifier.hardShadow(RoundedCornerShape(24.dp)).fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
        border = Brutal.borderOr(null)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "本学期考试",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$totalCount 场考试",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        nextExam != null -> "下一场：${nextExam.courseName}"
                        activeCount == 0 -> "考试已全部结束"
                        else -> "还有 $activeCount 场待完成"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (activeCount == 0) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun ExamCard(
    exam: ExamDisplayItem,
    now: LocalDateTime
) {
    val status = exam.temporalStatus(now)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (status == ExamTemporalStatus.FINISHED) {
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exam.courseName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOf(exam.courseCode, exam.teacher)
                            .filter(String::isNotBlank)
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                ExamStatusPill(status)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ExamInfoLine(
                icon = Icons.Default.Schedule,
                label = "考试时间",
                value = exam.formattedTime()
            )
            ExamInfoLine(
                icon = Icons.Default.LocationOn,
                label = "考试地点",
                value = exam.location.ifBlank { "待公布" }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExamMetaPill(
                    icon = Icons.Default.EventSeat,
                    text = "座位 ${exam.seat.ifBlank { "待定" }}",
                    modifier = Modifier.weight(1f)
                )
                if (exam.campus.isNotBlank()) {
                    ExamMetaPill(
                        icon = Icons.Default.School,
                        text = exam.campus,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamInfoLine(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ExamMetaPill(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExamStatusPill(status: ExamTemporalStatus) {
    val (label, color) = when (status) {
        ExamTemporalStatus.UPCOMING -> "待考试" to MaterialTheme.colorScheme.primary
        ExamTemporalStatus.IN_PROGRESS -> "进行中" to MaterialTheme.colorScheme.tertiary
        ExamTemporalStatus.FINISHED -> "已结束" to MaterialTheme.colorScheme.onSurfaceVariant
        ExamTemporalStatus.UNKNOWN -> "待确认" to MaterialTheme.colorScheme.tertiary
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun AcademicEmptyState(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            ) {
                Box(
                    modifier = Modifier.size(72.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AcademicInfoScreenScaffold(
    title: String,
    onBack: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回"
                        )
                    }
                }
            )
        }
    ) { padding ->
        content(
            Modifier
                .fillMaxSize()
                .padding(padding)
        )
    }
}

internal data class ExamDisplayItem(
    val courseCode: String,
    val courseName: String,
    val teacher: String,
    val examTime: String,
    val location: String,
    val seat: String,
    val campus: String
) {
    internal fun startsAt(): LocalDateTime? = parseExamDateRange(examTime)?.first

    internal fun endsAt(): LocalDateTime? = parseExamDateRange(examTime)?.second

    internal fun temporalStatus(now: LocalDateTime): ExamTemporalStatus {
        val range = parseExamDateRange(examTime) ?: return ExamTemporalStatus.UNKNOWN
        return when {
            now.isBefore(range.first) -> ExamTemporalStatus.UPCOMING
            now.isAfter(range.second) -> ExamTemporalStatus.FINISHED
            else -> ExamTemporalStatus.IN_PROGRESS
        }
    }

    internal fun formattedTime(): String {
        val range = parseExamDateRange(examTime) ?: return examTime.ifBlank { "待公布" }
        val date = range.first.format(
            DateTimeFormatter.ofPattern("M月d日 E", Locale.CHINA)
        )
        val start = range.first.format(DateTimeFormatter.ofPattern("HH:mm"))
        val end = range.second.format(DateTimeFormatter.ofPattern("HH:mm"))
        return "$date  $start–$end"
    }
}

internal enum class ExamTemporalStatus {
    UPCOMING,
    IN_PROGRESS,
    FINISHED,
    UNKNOWN
}

private fun List<ExamDisplayItem>.sortedForDisplay(now: LocalDateTime): List<ExamDisplayItem> =
    sortedWith { left, right ->
        val leftStatus = left.temporalStatus(now)
        val rightStatus = right.temporalStatus(now)
        val statusComparison = leftStatus.displayOrder().compareTo(rightStatus.displayOrder())
        if (statusComparison != 0) {
            return@sortedWith statusComparison
        }

        val leftStart = parseExamDateRange(left.examTime)?.first
        val rightStart = parseExamDateRange(right.examTime)?.first
        val timeComparison = when {
            leftStart == null && rightStart == null -> 0
            leftStart == null -> 1
            rightStart == null -> -1
            leftStatus == ExamTemporalStatus.FINISHED -> rightStart.compareTo(leftStart)
            else -> leftStart.compareTo(rightStart)
        }
        if (timeComparison != 0) {
            timeComparison
        } else {
            left.courseName.compareTo(right.courseName)
        }
    }

private fun ExamTemporalStatus.displayOrder(): Int = when (this) {
    ExamTemporalStatus.IN_PROGRESS -> 0
    ExamTemporalStatus.UPCOMING -> 1
    ExamTemporalStatus.UNKNOWN -> 2
    ExamTemporalStatus.FINISHED -> 3
}

internal data class SemesterGpaSummary(
    val term: String,
    val averageGpa: Double?,
    val totalCredits: Double,
    val courseCount: Int
)

internal fun calculateSemesterGpa(section: AcademicInfoSection): SemesterGpaSummary {
    val weightedCourses = section.rows.mapNotNull { row ->
        val credit = row.prefixedNumber("学分") ?: return@mapNotNull null
        if (credit <= 0.0) return@mapNotNull null
        val score = row.prefixedNumber("成绩")
        val listedGpa = row.prefixedNumber("绩点")
        val courseGpa = score?.let(::scoreToCourseGpa) ?: listedGpa
            ?: return@mapNotNull null
        credit to courseGpa
    }
    val totalCredits = weightedCourses.sumOf { it.first }
    val averageGpa = totalCredits
        .takeIf { it > 0.0 }
        ?.let { credits ->
            weightedCourses.sumOf { (credit, gpa) -> credit * gpa } / credits
        }
    return SemesterGpaSummary(
        term = section.title.substringBefore(" ·"),
        averageGpa = averageGpa,
        totalCredits = totalCredits,
        courseCount = section.rows.size
    )
}

internal fun scoreToCourseGpa(score: Double): Double =
    if (score < 60.0) {
        0.0
    } else {
        (1.0 + (score - 60.0) * 0.1).coerceAtMost(5.0)
    }

private fun List<String>.prefixedNumber(label: String): Double? =
    firstOrNull { it.startsWith("$label ") }
        ?.removePrefix("$label ")
        ?.trim()
        ?.toDoubleOrNull()

private fun Double.formatGpa(): String =
    String.format(Locale.US, "%.2f", this)

private fun Double.formatCompact(): String =
    if (this % 1.0 == 0.0) {
        toInt().toString()
    } else {
        toString().trimEnd('0').trimEnd('.')
    }

internal fun parseExamItems(rows: List<List<String>>): List<ExamDisplayItem> {
    val headerIndex = rows.indexOfFirst { row ->
        row.any { it.contains("课程名称") } && row.any { it.contains("考试时间") }
    }
    if (headerIndex < 0) return emptyList()
    val header = rows[headerIndex]
    val courseCodeIndex = header.exactHeaderIndex("课程编号", "课程代码")
    val courseNameIndex = header.exactHeaderIndex("课程名称", "课程名")
    val teacherIndex = header.exactHeaderIndex("授课教师", "教师")
    val timeIndex = header.exactHeaderIndex("考试时间", "时间")
    val locationIndex = header.exactHeaderIndex("考场", "考试地点", "地点")
    val seatIndex = header.exactHeaderIndex("座位号", "座位")
    val campusIndex = header.exactHeaderIndex("考试校区", "校区")
    if (courseNameIndex < 0 || timeIndex < 0) return emptyList()

    return rows.drop(headerIndex + 1)
        .mapNotNull { row ->
            val courseName = row.getOrNull(courseNameIndex)?.trim().orEmpty()
            val examTime = row.getOrNull(timeIndex)?.trim().orEmpty()
            if (courseName.isBlank() || examTime.isBlank()) return@mapNotNull null
            ExamDisplayItem(
                courseCode = row.getOrNull(courseCodeIndex)?.trim().orEmpty(),
                courseName = courseName,
                teacher = row.getOrNull(teacherIndex)?.trim().orEmpty(),
                examTime = examTime,
                location = row.getOrNull(locationIndex)?.trim().orEmpty(),
                seat = row.getOrNull(seatIndex)?.trim().orEmpty(),
                campus = row.getOrNull(campusIndex)?.trim().orEmpty()
            )
        }
}

private fun List<String>.exactHeaderIndex(vararg candidates: String): Int =
    indexOfFirst { header -> candidates.any(header::equals) }
        .takeIf { it >= 0 }
        ?: candidates.firstNotNullOfOrNull { candidate ->
            indexOfFirst { header -> header.contains(candidate) }
                .takeIf { it >= 0 }
        }
        ?: -1

private fun parseExamDateRange(value: String): Pair<LocalDateTime, LocalDateTime>? {
    val match = Regex("""(\d{4}-\d{2}-\d{2})\s+(\d{2}:\d{2})\s*[~～-]\s*(\d{2}:\d{2})""")
        .find(value)
        ?: return null
    return try {
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val start = LocalDateTime.parse(
            "${match.groupValues[1]} ${match.groupValues[2]}",
            formatter
        )
        val end = LocalDateTime.parse(
            "${match.groupValues[1]} ${match.groupValues[3]}",
            formatter
        )
        start to end
    } catch (_: DateTimeParseException) {
        null
    }
}
