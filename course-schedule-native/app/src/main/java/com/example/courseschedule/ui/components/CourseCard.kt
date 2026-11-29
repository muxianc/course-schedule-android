package com.example.courseschedule.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.CourseStatus
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.ui.theme.Brutal
import com.example.courseschedule.ui.theme.hardShadow
import com.example.courseschedule.ui.theme.isAppInDarkTheme

/** 课程相对「现在」的状态，只在今天的课表里使用。 */
enum class CourseTimeState {
    NONE,
    NEXT,
    IN_PROGRESS,
    FINISHED
}

/**
 * 课程卡：一张带书签的索引卡片。
 *
 * 左侧的书签条用课程的强调色，上下各留出一段呼吸，不贴边；
 * 卡片底色是同色相的粉彩，边框极淡，不使用阴影，保持纸张的平整。
 *
 * 今日页会传入 [timeState]：
 * - 上课中：亮蓝粗描边、亮黄角标「上课中 · 还剩 N 分钟」，底部一条进度；
 * - 下一节：描边角标「下一节 · 14:30」；
 * - 已结束：整张卡调淡。
 *
 * [useCurvedAccent] 保留为兼容参数：true 时书签更长、卡片左内边距更大（今日页大卡使用）。
 * [compactDetails] 为 true 时教室简写与教师共用一行。
 */
@Composable
fun CourseCard(
    course: CourseEntity,
    modifier: Modifier = Modifier,
    sectionTimes: List<SectionTime> = ScheduleTime.defaults,
    showScheduleDetails: Boolean = true,
    showImportedStatus: Boolean = true,
    useCurvedAccent: Boolean = false,
    compactDetails: Boolean = false,
    timeState: CourseTimeState = CourseTimeState.NONE,
    timeLabel: String? = null,
    progress: Float? = null,
    onClick: (() -> Unit)? = null
) {
    val isDark = isAppInDarkTheme()
    val palette = remember(isDark) { CoursePalette.colors(isDark) }
    val color = palette[CoursePalette.indexFor(course.name, course.colorIndex)]
    val background = color.background
    val accent = color.accent
    val status = statusText(course.status).takeUnless {
        course.status == CourseStatus.IMPORTED && !showImportedStatus
    }
    val isLive = timeState == CourseTimeState.IN_PROGRESS
    val brutal = Brutal.enabled
    // 活力撞色：卡片圆角和其他卡片一样是 18dp
    val cardShape = RoundedCornerShape(if (brutal) 18.dp else 14.dp)
    val contentStart = if (useCurvedAccent) 28.dp else 26.dp
    val contentAlpha by animateFloatAsState(
        targetValue = if (timeState == CourseTimeState.FINISHED) 0.55f else 1f,
        animationSpec = tween(Motion.SWAP_MS, easing = Motion.Standard),
        label = "course_card_alpha"
    )
    val interactionSource = rememberPressInteractionSource()
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onClick
        )
    } else {
        Modifier
    }

    val finished = timeState == CourseTimeState.FINISHED
    Surface(
        modifier = modifier
            // 纸质文具：整张卡一起变淡。活力撞色：只让卡片里的文字变淡，黑框保持清楚，不会变成一圈灰边
            .then(if (brutal) Modifier else Modifier.alpha(contentAlpha))
            .pressScale(interactionSource, pressedScale = 0.975f)
            .hardShadow(
                cardShape,
                // 课程卡比较窄，用 3dp 的阴影，4dp 显得太重
                Brutal.ButtonShadow,
                interactionSource = if (onClick != null) interactionSource else null,
                // 上课中：主色硬阴影；已结束：「压平」不画阴影，但位置照留，右边和其他卡片对齐
                color = if (isLive) MaterialTheme.colorScheme.primary else Color.Unspecified,
                visible = !finished
            )
            .fillMaxWidth()
            .then(clickableModifier),
        shape = cardShape,
        // 活力撞色下已结束的课底色往页面底色退一半，代替整张卡变透明
        color = if (brutal && finished) {
            lerp(MaterialTheme.colorScheme.background, background, 0.5f)
        } else {
            background
        },
        // 活力撞色：四周一样粗的墨黑描边，上课中只把阴影换成主色；纸质文具：上课中主色粗描边，其余淡色细线
        border = when {
            brutal -> Brutal.border()
            isLive -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            else -> Brutal.borderOr(BorderStroke(1.dp, accent.copy(alpha = if (isDark) 0.22f else 0.14f)))
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .then(if (brutal) Modifier.alpha(contentAlpha) else Modifier)
                .drawBehind {
                    val tabWidth = 5.dp.toPx()
                    val inset = (if (useCurvedAccent) 10.dp else 12.dp).toPx()
                    val tabX = 10.dp.toPx()
                    val tabHeight = (size.height - inset * 2).coerceAtLeast(tabWidth * 2)
                    drawRoundRect(
                        color = color.marker,
                        topLeft = Offset(tabX, inset),
                        size = Size(tabWidth, tabHeight),
                        cornerRadius = CornerRadius(tabWidth / 2f, tabWidth / 2f)
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .align(if (compactDetails) Alignment.CenterStart else Alignment.TopStart)
                    .padding(
                        start = contentStart,
                        top = if (compactDetails) 12.dp else 14.dp,
                        end = 16.dp,
                        bottom = if (compactDetails) 12.dp else 14.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (compactDetails) 4.dp else 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (timeLabel != null) {
                        TimeBadge(text = timeLabel, state = timeState, darkTheme = isDark)
                    } else {
                        status?.let {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.12f),
                                modifier = Modifier.padding(start = 8.dp)
                            ) {
                                Text(
                                    text = it,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    color = accent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                if (showScheduleDetails) {
                    Text(
                        text = "${ScheduleTime.rangeText(sectionTimes, course.startSection, course.endSection)} · 第${course.startSection}-${course.endSection}节",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = accent
                    )
                }
                if (compactDetails) {
                    val details = listOf(shortCourseLocation(course.location), course.teacher.trim())
                        .filter(String::isNotEmpty)
                        .joinToString(" · ")
                    if (details.isNotEmpty()) {
                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    if (course.location.isNotBlank()) {
                        Text(
                            text = "地点 · ${course.location}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (course.teacher.isNotBlank()) {
                        Text(
                            text = "教师 · ${course.teacher}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (!compactDetails && isLive && progress != null) {
                    CourseCardProgress(progress, accent, Modifier.padding(top = 2.dp))
                }
            }
            if (compactDetails && isLive && progress != null) {
                CourseCardProgress(
                    progress,
                    accent,
                    Modifier.align(Alignment.BottomStart)
                        .padding(start = contentStart, end = 16.dp, bottom = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun CourseCardProgress(progress: Float, accent: Color, modifier: Modifier) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(Motion.SWAP_MS, easing = Motion.Standard),
        label = "course_card_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(accent.copy(alpha = 0.18f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(animatedProgress)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}

@Composable
private fun TimeBadge(text: String, state: CourseTimeState, darkTheme: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val (container, content, border) = when (state) {
        // 深色下 tertiaryContainer 与课程卡底几乎同色（约 1.3:1），改用暗金底 + 深色字（约 9:1）
        CourseTimeState.IN_PROGRESS -> if (darkTheme) {
            Triple(scheme.tertiary, scheme.onTertiary, null)
        } else {
            Triple(scheme.tertiaryContainer, scheme.onTertiaryContainer, null)
        }
        CourseTimeState.NEXT -> Triple(scheme.surface, scheme.primary, BorderStroke(1.dp, scheme.primary))
        else -> Triple(Color.Transparent, scheme.onSurfaceVariant, null)
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = container,
        contentColor = content,
        border = border,
        modifier = Modifier.padding(start = 8.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (state == CourseTimeState.FINISHED) FontWeight.Medium else FontWeight.Bold,
            maxLines = 1
        )
    }
}

private fun statusText(status: CourseStatus): String = when (status) {
    CourseStatus.IMPORTED -> "教务导入"
    CourseStatus.MANUAL -> "手动添加"
}

internal fun shortCourseLocation(location: String): String {
    var noteDepth = 0
    val room = buildString {
        for (character in location) {
            when {
                character == '(' || character == '（' -> noteDepth++
                noteDepth > 0 && (character == ')' || character == '）') -> noteDepth--
                noteDepth == 0 -> append(character)
            }
        }
    }.trim()
    return room.ifEmpty { location.trim().trim('(', ')', '（', '）').trim() }
}
