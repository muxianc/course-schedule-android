package com.example.courseschedule.ui

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.courseschedule.MainActivity
import java.net.URI
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * 从桌面小组件打开 App 的目标。
 *
 * 只用显式 Intent 发给 [MainActivity]，没有对外注册 intent-filter，
 * 其他 App 也只能打开自己的课程数据，解析时仍做范围校验。
 */
sealed interface AppLink {
    /** 打开「今日」并翻到这一天。 */
    data class Day(val date: LocalDate) : AppLink

    /** 打开这门课的编辑页。 */
    data class Course(val id: Long) : AppLink
}

private const val SCHEME = "courseschedule"

/** 小组件只会指向今天或明天，这里留出余量，超出范围的日期按今天处理。 */
private const val MAX_DAY_OFFSET = 31L

internal fun AppLink.toUriString(): String = when (this) {
    is AppLink.Day -> "$SCHEME://day/$date"
    is AppLink.Course -> "$SCHEME://course/$id"
}

internal fun parseAppLink(uri: String?, today: LocalDate): AppLink? {
    if (uri.isNullOrBlank()) return null
    val parsed = runCatching { URI(uri) }.getOrNull() ?: return null
    if (parsed.scheme != SCHEME) return null
    val value = parsed.path.orEmpty().trim('/')
    return when (parsed.host) {
        "day" -> {
            val date = try {
                LocalDate.parse(value)
            } catch (_: DateTimeParseException) {
                return null
            }
            val offset = date.toEpochDay() - today.toEpochDay()
            AppLink.Day(if (offset in -MAX_DAY_OFFSET..MAX_DAY_OFFSET) date else today)
        }
        "course" -> value.toLongOrNull()?.takeIf { it > 0 }?.let(AppLink::Course)
        else -> null
    }
}

/**
 * App 已在后台时带回前台并交给 onNewIntent，不再新建一个界面；
 * 没运行时正常冷启动。
 */
internal fun appLinkIntent(context: Context, link: AppLink): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_VIEW)
        .setData(Uri.parse(link.toUriString()))
        .addFlags(
            Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        )

/** Intent data uniquely identifies the widget destination. */
internal fun appLinkPendingIntent(context: Context, link: AppLink): PendingIntent =
    PendingIntent.getActivity(
        context,
        0,
        appLinkIntent(context, link),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
