package com.example.courseschedule.ui.settings

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.ui.text.style.TextOverflow
import com.example.courseschedule.ui.brutal.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.courseschedule.ui.brutal.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.courseschedule.domain.SectionTime
import java.time.Duration
import java.time.LocalTime
import com.example.courseschedule.ui.icons.ChevronRight
import com.example.courseschedule.ui.icons.DeleteOutline
import com.example.courseschedule.ui.icons.Schedule

@Composable
internal fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
internal fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(
                role = Role.Switch,
                onClickLabel = if (checked) "关闭$title" else "开启$title"
            ) { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
        // Switch 仅作视觉指示：onCheckedChange 为 null 时它处于禁用态、不可单独聚焦，
        // 整行的点击/无障碍语义由上面的 clickable(role = Role.Switch) 统一承载。
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun SectionTimeRow(
    item: SectionTime,
    canDelete: Boolean,
    onChange: (SectionTime) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "第${item.section}节",
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = onDelete,
                    enabled = canDelete,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "删除第${item.section}节",
                        tint = if (canDelete) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(context, { _, hour, minute ->
                            onChange(item.copy(start = LocalTime.of(hour, minute)))
                        }, item.start.hour, item.start.minute, true).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("开始 ${item.start.toDisplayText()}")
                }
                Text("至", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(context, { _, hour, minute ->
                            onChange(item.copy(end = LocalTime.of(hour, minute)))
                        }, item.end.hour, item.end.minute, true).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("结束 ${item.end.toDisplayText()}")
                }
            }
        }
    }
}

/** 进入二级页面的一行：标题、摘要、右箭头。 */
@Composable
internal fun SettingsNavRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
    badge: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClickLabel = "打开$title") { onClick() }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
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
        if (badge != null) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = badge,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 一节课一行：节次 + 时长 | 开始 – 结束 | 删除。
 * 只有最后一节可以删除，避免中间留出空号、让已有课程对不上节次。
 */
@Composable
internal fun CompactSectionTimeRow(
    item: SectionTime,
    canDelete: Boolean,
    overlapsPrevious: Boolean,
    onChange: (SectionTime) -> Unit,
    onDelete: () -> Unit
) {
    val minutes = Duration.between(item.start, item.end).toMinutes()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.width(56.dp)) {
                    Text(
                        text = "第${item.section}节",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (minutes > 0) "$minutes 分钟" else "时间有误",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (minutes > 0) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
                TimeChip(
                    time = item.start,
                    label = "第${item.section}节开始时间",
                    modifier = Modifier.weight(1f)
                ) { hour, minute ->
                    onChange(item.copy(start = LocalTime.of(hour, minute)))
                }
                Text(
                    "–",
                    modifier = Modifier.padding(horizontal = 6.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TimeChip(
                    time = item.end,
                    label = "第${item.section}节结束时间",
                    modifier = Modifier.weight(1f)
                ) { hour, minute ->
                    onChange(item.copy(end = LocalTime.of(hour, minute)))
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "删除第${item.section}节",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }
            if (overlapsPrevious) {
                Text(
                    text = "开始时间早于上一节下课",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun TimeChip(
    time: LocalTime,
    label: String,
    modifier: Modifier = Modifier,
    onPicked: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            TimePickerDialog(context, { _, hour, minute -> onPicked(hour, minute) }, time.hour, time.minute, true).show()
        },
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = time.toDisplayText(),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semanticsLabel("$label ${time.toDisplayText()}")
        )
    }
}

private fun Modifier.semanticsLabel(label: String): Modifier =
    this.then(Modifier.semantics { contentDescription = label })

/** 每一节是否与上一节时间重叠（按节次排序后比较）。 */
internal fun overlappingSections(times: List<SectionTime>): Set<Int> =
    times.sortedBy { it.section }
        .zipWithNext()
        .filter { (previous, next) -> next.start < previous.end }
        .map { (_, next) -> next.section }
        .toSet()

internal fun sectionTimesSummary(times: List<SectionTime>): String {
    val sorted = times.sortedBy { it.section }
    val first = sorted.firstOrNull() ?: return "未设置"
    val last = sorted.last()
    return "${sorted.size} 节 · ${first.start.toDisplayText()}–${last.end.toDisplayText()}"
}

internal fun validateSectionTimes(times: List<SectionTime>): String? = when {
    times.isEmpty() -> "至少保留一个上课时间"
    times.map { it.section }.distinct().size != times.size -> "节次编号不能重复"
    times.any { it.start >= it.end } -> "每节课的结束时间必须晚于开始时间"
    else -> null
}

private fun LocalTime.toDisplayText(): String = "%02d:%02d".format(hour, minute)
