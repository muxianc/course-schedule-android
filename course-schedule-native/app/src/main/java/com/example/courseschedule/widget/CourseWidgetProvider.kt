package com.example.courseschedule.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.Log
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.example.courseschedule.ui.AppLink
import com.example.courseschedule.ui.appLinkPendingIntent
import com.example.courseschedule.R
import com.example.courseschedule.data.local.CourseDatabase
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.repository.SettingsRepository
import com.example.courseschedule.domain.CourseColors
import com.example.courseschedule.domain.CAMPUS_TIME_ZONE
import com.example.courseschedule.domain.ScheduleTime
import com.example.courseschedule.domain.SectionTime
import com.example.courseschedule.domain.calculateWeek
import com.example.courseschedule.domain.weekdayText
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shared base for every course widget provider.
 *
 * Deliberately `abstract` (not `open`) so it can never be registered directly
 * in the manifest — only the four concrete, manifest-declared subclasses
 * ([CourseWidgetProvider], [TinyCourseWidgetProvider],
 * [DoubleDayCourseWidgetProvider], [ListCourseWidgetProvider]) may be
 * instantiated by the system. This prevents accidental re-registration of the
 * base class, which would otherwise double-handle broadcasts.
 *
 * All schedule-affecting lifecycle events funnel into [launchUpdate], which
 * performs a single [CourseWidgetUpdater.updateAll] pass.
 */
abstract class ScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        launchUpdate(context)
    }

    override fun onEnabled(context: Context) {
        launchUpdate(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        launchUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (
            intent.action == CourseWidgetUpdater.ACTION_REFRESH ||
            intent.action == Intent.ACTION_DATE_CHANGED ||
            intent.action == Intent.ACTION_TIME_CHANGED ||
            intent.action == Intent.ACTION_TIMEZONE_CHANGED ||
            intent.action == Intent.ACTION_CONFIGURATION_CHANGED ||
            intent.action == Intent.ACTION_BOOT_COMPLETED
        ) {
            launchUpdate(context)
        }
    }

    /**
     * Runs [CourseWidgetUpdater.updateAll] off the main thread using
     * [AppWidgetProvider.goAsync] so the system does not kill the process
     * before the RemoteViews are published.
     */
    private fun launchUpdate(context: Context) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                CourseWidgetUpdater.updateAll(context.applicationContext)
            } catch (error: Throwable) {
                Log.e("CourseWidget", "Widget broadcast update failed", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class CourseWidgetProvider : ScheduleWidgetProvider()
class TinyCourseWidgetProvider : ScheduleWidgetProvider()
class DoubleDayCourseWidgetProvider : ScheduleWidgetProvider()
class ListCourseWidgetProvider : ScheduleWidgetProvider()

object CourseWidgetUpdater {
    const val ACTION_REFRESH = "com.example.courseschedule.action.REFRESH_WIDGET"
    private const val ALARM_REQUEST_CODE = 4107
    private const val TAG = "CourseWidget"
    /** 超小课程宽于这个值（约 3 格）时，右侧显示地点和剩余门数。 */
    private const val TINY_WIDE_MIN_WIDTH_DP = 180
    private val updateScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val updateMutex = Mutex()
    private val providerSpecs = listOf(
        ProviderSpec(CourseWidgetProvider::class.java, WidgetVariant.COMPACT),
        ProviderSpec(TinyCourseWidgetProvider::class.java, WidgetVariant.TINY),
        ProviderSpec(DoubleDayCourseWidgetProvider::class.java, WidgetVariant.DOUBLE_DAY),
        ProviderSpec(ListCourseWidgetProvider::class.java, WidgetVariant.LIST)
    )

    /**
     * Requests an immediate refresh of every active course widget.
     *
     * Single refresh path: we update directly through [updateAll] (which loops
     * over all live providers via [AppWidgetManager]) and intentionally do NOT
     * also fire a system [AppWidgetManager.ACTION_APPWIDGET_UPDATE] broadcast —
     * that broadcast would re-enter [ScheduleWidgetProvider.onUpdate] and cause a
     * second, redundant update pass.
     */
    fun requestUpdate(context: Context) {
        val applicationContext = context.applicationContext
        updateScope.launch {
            runCatching {
                updateAll(applicationContext)
            }.onFailure { error ->
                Log.e(TAG, "Failed to update course widgets", error)
            }
        }
    }

    suspend fun updateAll(context: Context) = updateMutex.withLock {
        val manager = AppWidgetManager.getInstance(context)
        val activeProviders = providerSpecs.map { spec ->
            ActiveProvider(
                spec = spec,
                widgetIds = manager.getAppWidgetIds(ComponentName(context, spec.providerClass))
            )
        }.filter { it.widgetIds.isNotEmpty() }

        if (activeProviders.isEmpty()) {
            cancelScheduledUpdate(context)
            return@withLock
        }

        val snapshot = loadSnapshot(context)
        activeProviders.forEach { active ->
            active.widgetIds.forEach { widgetId ->
                val options = manager.getAppWidgetOptions(widgetId)
                val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
                val capacity = widgetCourseCapacity(active.spec.variant, minHeight)
                manager.updateAppWidget(
                    widgetId,
                    buildRemoteViews(
                        context = context,
                        snapshot = snapshot,
                        variant = active.spec.variant,
                        capacity = capacity,
                        minWidthDp = minWidth,
                        minHeightDp = minHeight
                    )
                )
                Log.d(
                    TAG,
                    "Updated ${active.spec.variant} widget=$widgetId " +
                        "size=${minWidth}x${minHeight}dp capacity=$capacity"
                )
            }
        }
        scheduleNextUpdate(context, snapshot.now, snapshot.todayCourses, snapshot.sectionTimes)
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val now = LocalDateTime.now(CAMPUS_TIME_ZONE)
        val today = now.toLocalDate()
        val tomorrow = today.plusDays(1)
        val settings = SettingsRepository(context)
        val semester = settings.activeSemester.first()
        val sectionTimes = settings.sectionTimes.first()
        val dao = CourseDatabase.getInstance(context).courseDao()
        val todayWeek = calculateWeek(semester.startDate, today)
        val tomorrowWeek = calculateWeek(semester.startDate, tomorrow)
        val byTime = compareBy<CourseEntity> { it.startSection }.thenBy { it.endSection }
        val todayCourses = dao.getCoursesForDay(
            semester.id,
            todayWeek,
            today.dayOfWeek.value
        ).sortedWith(byTime)
        val tomorrowCourses = dao.getCoursesForDay(
            semester.id,
            tomorrowWeek,
            tomorrow.dayOfWeek.value
        ).sortedWith(byTime)
        val systemDark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        return WidgetSnapshot(
            now = now,
            today = today,
            tomorrow = tomorrow,
            todayWeek = todayWeek,
            tomorrowWeek = tomorrowWeek,
            todayCourses = todayCourses,
            todayRemaining = visibleWidgetCourses(todayCourses, sectionTimes, now.toLocalTime()),
            tomorrowCourses = tomorrowCourses,
            sectionTimes = sectionTimes,
            widgetColorIndex = settings.widgetColorIndex.first(),
            res = widgetStyleRes(settings.appStyle.first()),
            darkTheme = settings.themeMode.first().isDark(systemDark)
        )
    }

    private fun buildRemoteViews(
        context: Context,
        snapshot: WidgetSnapshot,
        variant: WidgetVariant,
        capacity: Int,
        minWidthDp: Int,
        minHeightDp: Int
    ): RemoteViews = when (variant) {
        WidgetVariant.TINY -> buildTinyViews(context, snapshot, minWidthDp, minHeightDp)
        WidgetVariant.COMPACT -> buildCompactViews(
            context,
            snapshot,
            capacity,
            minWidthDp,
            minHeightDp
        )
        WidgetVariant.DOUBLE_DAY -> buildDoubleDayViews(
            context,
            snapshot,
            capacity,
            minWidthDp,
            minHeightDp
        )
        WidgetVariant.LIST -> buildListViews(context, snapshot, capacity, minWidthDp, minHeightDp)
    }

    // ---------- 文本 ----------

    private fun weekLabel(week: Int): String = if (week > 0) "第${week}周" else "未开学"

    private fun weekdayLabel(date: LocalDate): String = "周${weekdayText(date.dayOfWeek.value)}"

    private fun monthDay(date: LocalDate): String = "${date.monthValue}月${date.dayOfMonth}日"

    private fun bold(text: String): CharSequence =
        SpannableStringBuilder(text).apply {
            setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

    /**
     * 课程下方的一行状态。用具体时刻（「11:50 下课」「下一节 14:30」）而不是倒计时：
     * 小组件只在上下课时刷新，倒计时会停在旧数字上。
     */
    private fun statusLine(
        course: CourseEntity,
        kind: WidgetRowKind,
        sectionTimes: List<SectionTime>
    ): CharSequence {
        val start = ScheduleTime.startOf(sectionTimes, course.startSection)
        val end = ScheduleTime.endOf(sectionTimes, course.endSection)
        val text = SpannableStringBuilder()
        when (kind) {
            WidgetRowKind.LIVE -> text.append(
                bold(end?.let { "上课中 · ${it.widgetClock()} 下课" } ?: "上课中")
            )
            WidgetRowKind.NEXT -> text.append(bold(start?.let { "下一节 ${it.widgetClock()}" } ?: "下一节"))
            WidgetRowKind.TOMORROW -> text.append(bold(start?.widgetClock() ?: "时间未设置"))
            WidgetRowKind.LATER -> text.append(start?.widgetClock() ?: "时间未设置")
        }
        val location = widgetCleanText(course.location)
        if (kind != WidgetRowKind.LIVE && location.isNotEmpty()) text.append(" · ").append(location)
        return text
    }

    private fun bindCourseColors(
        views: RemoteViews,
        course: CourseEntity,
        darkTheme: Boolean,
        fillId: Int,
        markerId: Int,
        vararg textIds: Int
    ) {
        val background = CourseColors.backgroundFor(course.name, course.colorIndex, darkTheme)
        val marker = CourseColors.markerFor(course.name, course.colorIndex, darkTheme)
        val text = CourseColors.accentFor(course.name, course.colorIndex, darkTheme)
        views.setViewVisibility(fillId, View.VISIBLE)
        views.setInt(fillId, "setColorFilter", background)
        views.setInt(markerId, "setColorFilter", marker)
        textIds.forEach { views.setTextColor(it, text) }
    }

    private class RowIds(val row: Int, val fill: Int, val marker: Int, val name: Int, val status: Int)

    /** 紧凑课程和今天与明天共用的「课程色条 + 课程名 + 状态」行。 */
    private fun bindCourseRows(
        context: Context,
        views: RemoteViews,
        rows: List<RowIds>,
        courses: List<CourseEntity>,
        kinds: List<WidgetRowKind>,
        sectionTimes: List<SectionTime>,
        darkTheme: Boolean,
        nameSp: Float,
        statusSp: Float,
        res: WidgetStyleRes
    ) {
        rows.forEachIndexed { index, ids ->
            val course = courses.getOrNull(index)
            if (course == null) {
                views.setViewVisibility(ids.row, View.GONE)
                return@forEachIndexed
            }
            val kind = kinds.getOrElse(index) { WidgetRowKind.LATER }
            views.setViewVisibility(ids.row, View.VISIBLE)
            views.setViewVisibility(ids.marker, View.VISIBLE)
            views.setViewVisibility(ids.status, View.VISIBLE)
            views.setInt(
                ids.row,
                "setBackgroundResource",
                if (kind == WidgetRowKind.LIVE) res.rowLive else res.rowNormal
            )
            views.setOnClickPendingIntent(ids.row, coursePendingIntent(context, course.id))
            views.setContentDescription(ids.row, "查看${widgetCleanText(course.name)}")
            bindCourseColors(views, course, darkTheme, ids.fill, ids.marker, ids.name, ids.status)
            views.setTextViewText(ids.name, widgetCleanText(course.name))
            views.setTextViewTextSize(ids.name, TypedValue.COMPLEX_UNIT_SP, nameSp)
            views.setTextViewTextSize(ids.status, TypedValue.COMPLEX_UNIT_SP, statusSp)
            views.setTextViewText(ids.status, statusLine(course, kind, sectionTimes))
        }
    }

    // ---------- 超小课程 2×1 ----------

    private fun buildTinyViews(
        context: Context,
        snapshot: WidgetSnapshot,
        minWidthDp: Int,
        minHeightDp: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, snapshot.res.tinyLayout)
        views.setInt(
            R.id.widget_tiny_root,
            "setBackgroundResource",
            snapshot.res.background(snapshot.widgetColorIndex)
        )
        // 一格很矮的桌面上再小一号，保证两行放得下
        views.setTextViewTextSize(
            R.id.widget_tiny_name,
            TypedValue.COMPLEX_UNIT_SP,
            if (minHeightDp in 1..47) 14f else 15f
        )

        val today = snapshot.todayRemaining.firstOrNull()
        val course = today ?: snapshot.tomorrowCourses.firstOrNull()
        // 超小组件只有一个点击区域：打开它显示的那一天，而不是直接进编辑页
        views.setOnClickPendingIntent(
            R.id.widget_tiny_root,
            dayPendingIntent(
                context,
                if (today == null && course != null) snapshot.tomorrow else snapshot.today
            )
        )
        if (course == null) {
            views.setViewVisibility(R.id.widget_tiny_fill, View.GONE)
            views.setViewVisibility(R.id.widget_tiny_tag, View.GONE)
            views.setViewVisibility(R.id.widget_tiny_extra, View.GONE)
            views.setTextColor(R.id.widget_tiny_name, context.getColor(snapshot.res.textPrimary))
            views.setTextColor(R.id.widget_tiny_status, context.getColor(snapshot.res.textSecondary))
            views.setInt(
                R.id.widget_tiny_marker,
                "setColorFilter",
                context.getColor(snapshot.res.textSecondary)
            )
            views.setTextViewText(
                R.id.widget_tiny_name,
                if (snapshot.todayCourses.isEmpty()) "今天没有课" else "今天的课上完了"
            )
            views.setTextViewText(R.id.widget_tiny_status, "明天也没有课")
            return views
        }

        val start = ScheduleTime.startOf(snapshot.sectionTimes, course.startSection)
        val end = ScheduleTime.endOf(snapshot.sectionTimes, course.endSection)
        bindCourseColors(
            views, course, snapshot.darkTheme, R.id.widget_tiny_fill, R.id.widget_tiny_marker,
            R.id.widget_tiny_name, R.id.widget_tiny_status, R.id.widget_tiny_location, R.id.widget_tiny_count
        )
        views.setTextViewText(R.id.widget_tiny_name, widgetCleanText(course.name))
        val kind = if (today == null) {
            WidgetRowKind.TOMORROW
        } else {
            widgetRowKinds(listOf(today), snapshot.sectionTimes, snapshot.now.toLocalTime()).first()
        }
        views.setViewVisibility(
            R.id.widget_tiny_tag,
            if (kind == WidgetRowKind.LIVE) View.VISIBLE else View.GONE
        )
        val status: CharSequence = when (kind) {
            WidgetRowKind.LIVE -> end?.let { "${it.widgetClock()} 下课" } ?: "正在上课"
            WidgetRowKind.TOMORROW -> SpannableStringBuilder("明天 ")
                .append(bold(start?.widgetClock() ?: "时间未设置"))
            WidgetRowKind.NEXT,
            WidgetRowKind.LATER -> bold(start?.let { "下一节 ${it.widgetClock()}" } ?: "时间未设置")
        }
        views.setTextViewText(R.id.widget_tiny_status, status)

        // 拉宽到 3 格以上才显示地点和剩余门数
        val wide = minWidthDp >= TINY_WIDE_MIN_WIDTH_DP
        views.setViewVisibility(R.id.widget_tiny_extra, if (wide) View.VISIBLE else View.GONE)
        if (wide) {
            views.setTextViewText(
                R.id.widget_tiny_location,
                widgetCleanText(course.location).ifBlank { "地点未填写" }
            )
            views.setTextViewText(
                R.id.widget_tiny_count,
                if (today != null) {
                    "还剩 ${snapshot.todayRemaining.size} 门"
                } else {
                    "明天 ${snapshot.tomorrowCourses.size} 门"
                }
            )
        }
        return views
    }

    // ---------- 紧凑课程 2×2 ----------

    private fun buildCompactViews(
        context: Context,
        snapshot: WidgetSnapshot,
        capacity: Int,
        minWidthDp: Int,
        minHeightDp: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, snapshot.res.compactLayout)
        views.setInt(
            R.id.widget_root,
            "setBackgroundResource",
            snapshot.res.background(snapshot.widgetColorIndex)
        )
        val agenda = widgetAgenda(
            todayRemaining = snapshot.todayRemaining,
            tomorrowCourses = snapshot.tomorrowCourses,
            supportsTomorrowPreview = WidgetVariant.COMPACT.supportsTomorrowPreview,
            capacity = capacity
        )
        val isTomorrow = agenda.dayLabel == "明日"
        views.setOnClickPendingIntent(
            R.id.widget_root,
            dayPendingIntent(context, if (isTomorrow) snapshot.tomorrow else snapshot.today)
        )
        if (isTomorrow) {
            views.setTextViewText(R.id.widget_header_day, "明天")
            views.setTextViewText(R.id.widget_header_sub, weekdayLabel(snapshot.tomorrow))
            views.setTextViewText(R.id.widget_header_count, "${snapshot.tomorrowCourses.size} 门")
        } else {
            views.setTextViewText(R.id.widget_header_day, weekdayLabel(snapshot.today))
            views.setTextViewText(R.id.widget_header_sub, weekLabel(snapshot.todayWeek))
            views.setTextViewText(R.id.widget_header_count, "剩 ${snapshot.todayRemaining.size} 门")
        }

        val isEmpty = agenda.courses.isEmpty()
        views.setViewVisibility(R.id.widget_empty, if (isEmpty) View.VISIBLE else View.GONE)
        if (isEmpty) {
            views.setTextViewText(
                R.id.widget_empty_title,
                if (snapshot.todayCourses.isEmpty()) "今天没有课" else "今天的课上完了"
            )
            views.setTextViewText(
                R.id.widget_empty_sub,
                widgetNextLine(snapshot.tomorrowCourses, snapshot.sectionTimes)
            )
        }
        val narrow = minWidthDp in 1..149
        bindCourseRows(
            context = context,
            views = views,
            rows = listOf(
                RowIds(
                    R.id.widget_course_row_1, R.id.widget_course_fill_1,
                    R.id.widget_course_marker_1, R.id.widget_course_name_1, R.id.widget_course_status_1
                ),
                RowIds(
                    R.id.widget_course_row_2, R.id.widget_course_fill_2,
                    R.id.widget_course_marker_2, R.id.widget_course_name_2, R.id.widget_course_status_2
                ),
                RowIds(
                    R.id.widget_course_row_3, R.id.widget_course_fill_3,
                    R.id.widget_course_marker_3, R.id.widget_course_name_3, R.id.widget_course_status_3
                )
            ),
            courses = agenda.courses,
            kinds = widgetRowKinds(
                agenda.courses,
                snapshot.sectionTimes,
                if (isTomorrow) null else snapshot.now.toLocalTime()
            ),
            sectionTimes = snapshot.sectionTimes,
            darkTheme = snapshot.darkTheme,
            nameSp = if (narrow) 12.5f else 13.5f,
            statusSp = if (narrow || minHeightDp in 1..119) 10.5f else 11f,
            res = snapshot.res
        )
        return views
    }

    // ---------- 今天与明天 4×2 ----------

    private fun buildDoubleDayViews(
        context: Context,
        snapshot: WidgetSnapshot,
        capacity: Int,
        minWidthDp: Int,
        minHeightDp: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, snapshot.res.doubleLayout)
        views.setInt(
            R.id.widget_double_root,
            "setBackgroundResource",
            snapshot.res.background(snapshot.widgetColorIndex)
        )
        val todayIntent = dayPendingIntent(context, snapshot.today)
        views.setOnClickPendingIntent(R.id.widget_double_root, todayIntent)
        views.setOnClickPendingIntent(R.id.widget_double_today_col, todayIntent)
        views.setOnClickPendingIntent(
            R.id.widget_double_tomorrow_col,
            dayPendingIntent(context, snapshot.tomorrow)
        )
        views.setTextViewText(R.id.widget_double_date, monthDay(snapshot.today))
        views.setTextViewText(R.id.widget_double_week, weekLabel(snapshot.todayWeek))
        views.setTextViewText(R.id.widget_double_today_header, "今天 ${weekdayLabel(snapshot.today)}")
        views.setTextViewText(R.id.widget_double_today_count, "剩 ${snapshot.todayRemaining.size} 门")
        views.setTextViewText(R.id.widget_double_tomorrow_header, "明天 ${weekdayLabel(snapshot.tomorrow)}")
        views.setTextViewText(R.id.widget_double_tomorrow_count, "${snapshot.tomorrowCourses.size} 门")

        // 每列只有一半宽度
        val nameSp = (widgetLayoutProfile(minWidthDp / 2, minHeightDp).nameTextSp - 1f).coerceIn(11.5f, 13f)
        val statusSp = if (minWidthDp in 1..279) 10.5f else 11f
        val todayCourses = snapshot.todayRemaining.take(capacity)
        val tomorrowCourses = snapshot.tomorrowCourses.take(capacity)
        val todayRows = listOf(
            RowIds(
                R.id.widget_double_today_row_1, R.id.widget_double_today_fill_1,
                R.id.widget_double_today_marker_1, R.id.widget_double_today_name_1, R.id.widget_double_today_status_1
            ),
            RowIds(
                R.id.widget_double_today_row_2, R.id.widget_double_today_fill_2,
                R.id.widget_double_today_marker_2, R.id.widget_double_today_name_2, R.id.widget_double_today_status_2
            )
        )
        val tomorrowRows = listOf(
            RowIds(
                R.id.widget_double_tomorrow_row_1, R.id.widget_double_tomorrow_fill_1,
                R.id.widget_double_tomorrow_marker_1, R.id.widget_double_tomorrow_name_1, R.id.widget_double_tomorrow_status_1
            ),
            RowIds(
                R.id.widget_double_tomorrow_row_2, R.id.widget_double_tomorrow_fill_2,
                R.id.widget_double_tomorrow_marker_2, R.id.widget_double_tomorrow_name_2, R.id.widget_double_tomorrow_status_2
            )
        )
        bindCourseRows(
            context, views, todayRows, todayCourses,
            widgetRowKinds(todayCourses, snapshot.sectionTimes, snapshot.now.toLocalTime()),
            snapshot.sectionTimes, snapshot.darkTheme, nameSp, statusSp, snapshot.res
        )
        bindCourseRows(
            context, views, tomorrowRows, tomorrowCourses,
            widgetRowKinds(tomorrowCourses, snapshot.sectionTimes, null),
            snapshot.sectionTimes, snapshot.darkTheme, nameSp, statusSp, snapshot.res
        )
        if (todayCourses.isEmpty()) {
            bindEmptyColumn(
                context, views, todayRows.first(),
                if (snapshot.todayCourses.isEmpty()) "没有课" else "都上完了",
                nameSp,
                snapshot.res
            )
        }
        if (tomorrowCourses.isEmpty()) {
            bindEmptyColumn(context, views, tomorrowRows.first(), "没有课", nameSp, snapshot.res)
        }
        return views
    }

    private fun bindEmptyColumn(
        context: Context,
        views: RemoteViews,
        ids: RowIds,
        text: String,
        nameSp: Float,
        res: WidgetStyleRes
    ) {
        views.setViewVisibility(ids.row, View.VISIBLE)
        views.setViewVisibility(ids.fill, View.GONE)
        views.setViewVisibility(ids.marker, View.INVISIBLE)
        views.setViewVisibility(ids.status, View.GONE)
        views.setInt(ids.row, "setBackgroundResource", res.rowNormal)
        views.setOnClickPendingIntent(ids.row, null)
        views.setContentDescription(ids.row, null)
        views.setTextViewText(ids.name, text)
        views.setTextViewTextSize(ids.name, TypedValue.COMPLEX_UNIT_SP, nameSp)
        views.setTextColor(ids.name, context.getColor(res.textSecondary))
    }

    // ---------- 课程列表 4×N ----------

    private fun buildListViews(
        context: Context,
        snapshot: WidgetSnapshot,
        capacity: Int,
        minWidthDp: Int,
        minHeightDp: Int
    ): RemoteViews {
        val views = RemoteViews(context.packageName, snapshot.res.listLayout)
        views.setInt(
            R.id.widget_list_root,
            "setBackgroundResource",
            snapshot.res.background(snapshot.widgetColorIndex)
        )
        val isTomorrow = snapshot.todayRemaining.isEmpty() && snapshot.tomorrowCourses.isNotEmpty()
        // 换成明天时多一行说明，少显示一门
        val shownCapacity = if (isTomorrow && capacity >= 4) capacity - 1 else capacity
        val agenda = widgetAgenda(
            todayRemaining = snapshot.todayRemaining,
            tomorrowCourses = snapshot.tomorrowCourses,
            supportsTomorrowPreview = WidgetVariant.LIST.supportsTomorrowPreview,
            capacity = shownCapacity
        )
        val date = if (isTomorrow) snapshot.tomorrow else snapshot.today
        val week = if (isTomorrow) snapshot.tomorrowWeek else snapshot.todayWeek
        views.setOnClickPendingIntent(R.id.widget_list_root, dayPendingIntent(context, date))
        views.setTextViewText(
            R.id.widget_list_title,
            if (isTomorrow) "明天 ${weekdayLabel(date)}" else weekdayLabel(date)
        )
        views.setTextViewText(R.id.widget_list_date, monthDay(date))
        views.setTextViewText(
            R.id.widget_list_summary,
            if (isTomorrow) {
                "${weekLabel(week)} · ${snapshot.tomorrowCourses.size} 门"
            } else {
                "${weekLabel(week)} · 剩 ${snapshot.todayRemaining.size} 门"
            }
        )
        views.setViewVisibility(R.id.widget_list_note, if (isTomorrow) View.VISIBLE else View.GONE)
        if (isTomorrow) {
            views.setTextViewText(
                R.id.widget_list_note,
                if (snapshot.todayCourses.isEmpty()) "今天没有课" else "今天的课都上完了"
            )
        }

        val isEmpty = agenda.courses.isEmpty()
        views.setViewVisibility(R.id.widget_list_empty, if (isEmpty) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.widget_list_rows, if (isEmpty) View.GONE else View.VISIBLE)
        if (isEmpty) {
            views.setTextViewText(
                R.id.widget_list_empty_title,
                if (snapshot.todayCourses.isEmpty()) "今天没有课" else "今天的课上完了"
            )
            views.setTextViewText(
                R.id.widget_list_empty_sub,
                widgetNextLine(snapshot.tomorrowCourses, snapshot.sectionTimes)
            )
            return views
        }

        val rowIds = intArrayOf(R.id.widget_list_row_1, R.id.widget_list_row_2, R.id.widget_list_row_3, R.id.widget_list_row_4)
        val fillIds = intArrayOf(R.id.widget_list_fill_1, R.id.widget_list_fill_2, R.id.widget_list_fill_3, R.id.widget_list_fill_4)
        val startIds = intArrayOf(R.id.widget_list_start_1, R.id.widget_list_start_2, R.id.widget_list_start_3, R.id.widget_list_start_4)
        val endIds = intArrayOf(R.id.widget_list_end_1, R.id.widget_list_end_2, R.id.widget_list_end_3, R.id.widget_list_end_4)
        val markerIds = intArrayOf(R.id.widget_list_marker_1, R.id.widget_list_marker_2, R.id.widget_list_marker_3, R.id.widget_list_marker_4)
        val nameIds = intArrayOf(R.id.widget_list_name_1, R.id.widget_list_name_2, R.id.widget_list_name_3, R.id.widget_list_name_4)
        val detailIds = intArrayOf(R.id.widget_list_detail_1, R.id.widget_list_detail_2, R.id.widget_list_detail_3, R.id.widget_list_detail_4)
        val tagIds = intArrayOf(R.id.widget_list_tag_1, R.id.widget_list_tag_2, R.id.widget_list_tag_3, R.id.widget_list_tag_4)
        // 第 n 行上方的分隔线（第 1 行上方没有）
        val dividerIds = intArrayOf(0, R.id.widget_list_div_2, R.id.widget_list_div_3, R.id.widget_list_div_4)

        val kinds = widgetRowKinds(
            agenda.courses,
            snapshot.sectionTimes,
            if (isTomorrow) null else snapshot.now.toLocalTime()
        )
        val nameSp = if (minWidthDp in 1..219) 12.5f else 13.5f
        val ink = context.getColor(snapshot.res.ink)
        val tagText = context.getColor(snapshot.res.tagText)
        rowIds.indices.forEach { index ->
            val course = agenda.courses.getOrNull(index)
            val kind = kinds.getOrNull(index)
            views.setViewVisibility(rowIds[index], if (course == null) View.GONE else View.VISIBLE)
            if (index > 0) {
                val previousLive = kinds.getOrNull(index - 1) == WidgetRowKind.LIVE
                val showDivider = course != null && kind != WidgetRowKind.LIVE && !previousLive
                views.setViewVisibility(dividerIds[index], if (showDivider) View.VISIBLE else View.GONE)
            }
            if (course == null) return@forEach
            views.setInt(
                rowIds[index],
                "setBackgroundResource",
                if (kind == WidgetRowKind.LIVE) snapshot.res.rowLive else 0
            )
            views.setOnClickPendingIntent(rowIds[index], coursePendingIntent(context, course.id))
            views.setContentDescription(rowIds[index], "查看${widgetCleanText(course.name)}")
            val start = ScheduleTime.startOf(snapshot.sectionTimes, course.startSection)
            val end = ScheduleTime.endOf(snapshot.sectionTimes, course.endSection)
            views.setTextViewText(startIds[index], start?.widgetClock() ?: "--:--")
            views.setTextViewText(endIds[index], end?.widgetClock() ?: "")
            bindCourseColors(
                views, course, snapshot.darkTheme, fillIds[index], markerIds[index],
                nameIds[index], detailIds[index], startIds[index], endIds[index]
            )
            views.setTextViewText(nameIds[index], widgetCleanText(course.name))
            views.setTextViewTextSize(nameIds[index], TypedValue.COMPLEX_UNIT_SP, nameSp)
            views.setTextViewText(
                detailIds[index],
                listOf(widgetCleanText(course.location), course.teacher.trim())
                    .filter(String::isNotEmpty)
                    .joinToString(" · ")
                    .ifBlank { "地点与教师未填写" }
            )
            when (kind) {
                WidgetRowKind.LIVE -> {
                    views.setViewVisibility(tagIds[index], View.VISIBLE)
                    views.setTextViewText(tagIds[index], "上课中")
                    views.setInt(tagIds[index], "setBackgroundResource", snapshot.res.tagLive)
                    views.setTextColor(tagIds[index], tagText)
                }
                WidgetRowKind.NEXT -> {
                    views.setViewVisibility(tagIds[index], View.VISIBLE)
                    views.setTextViewText(tagIds[index], "下一节")
                    views.setInt(tagIds[index], "setBackgroundResource", snapshot.res.tagNext)
                    views.setTextColor(tagIds[index], ink)
                }
                else -> views.setViewVisibility(tagIds[index], View.GONE)
            }
        }
        return views
    }

    fun cancelScheduledUpdate(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        alarmManager.cancel(refreshPendingIntent(context))
    }

    private fun scheduleNextUpdate(
        context: Context,
        now: LocalDateTime,
        courses: List<CourseEntity>,
        sectionTimes: List<SectionTime>
    ) {
        val nextCourseBoundary = courses.flatMap { course ->
            listOfNotNull(
                ScheduleTime.startOf(sectionTimes, course.startSection)
                    ?.takeIf { it.isAfter(now.toLocalTime()) }
                    ?.let { now.toLocalDate().atTime(it) },
                ScheduleTime.endOf(sectionTimes, course.endSection)
                    ?.takeIf { !it.isBefore(now.toLocalTime()) }
                    ?.let { now.toLocalDate().atTime(it).plusMinutes(1) }
            )
        }.minOrNull()
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay().plusMinutes(1)
        val nextUpdate = minOf(nextCourseBoundary ?: nextMidnight, nextMidnight)
        val triggerAtMillis = nextUpdate
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pendingIntent = refreshPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    private fun dayPendingIntent(context: Context, date: LocalDate): PendingIntent =
        appLinkPendingIntent(context, AppLink.Day(date))

    private fun coursePendingIntent(context: Context, courseId: Long): PendingIntent =
        appLinkPendingIntent(context, AppLink.Course(courseId))

    private fun refreshPendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            Intent(context, CourseWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private data class ProviderSpec(
        val providerClass: Class<out AppWidgetProvider>,
        val variant: WidgetVariant
    )

    private data class ActiveProvider(
        val spec: ProviderSpec,
        val widgetIds: IntArray
    )

    private data class WidgetSnapshot(
        val now: LocalDateTime,
        val today: LocalDate,
        val tomorrow: LocalDate,
        val todayWeek: Int,
        val tomorrowWeek: Int,
        val todayCourses: List<CourseEntity>,
        val todayRemaining: List<CourseEntity>,
        val tomorrowCourses: List<CourseEntity>,
        val sectionTimes: List<SectionTime>,
        val widgetColorIndex: Int,
        /** 当前界面风格对应的布局 / 颜色 / 样式。 */
        val res: WidgetStyleRes,
        val darkTheme: Boolean
    )
}
