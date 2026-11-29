package com.example.courseschedule.ui.academic

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.courseschedule.BuildConfig
import com.example.courseschedule.CourseScheduleApplication
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.WeekType
import com.example.courseschedule.data.remote.academic.CdutAcademicClient
import com.example.courseschedule.data.repository.SettingsRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

class AcademicLoginViewModel internal constructor(
    private val client: CdutAcademicClient,
    private val settingsRepository: SettingsRepository,
    private val syncStore: AcademicSyncStore,
    private val syncWork: AcademicSyncWork
) : ViewModel() {
    private val _uiState = MutableStateFlow(AcademicLoginUiState())
    val uiState: StateFlow<AcademicLoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.academic.collect { stored ->
                val pages = withContext(Dispatchers.Default) {
                    runCatching { parseAcademicInfo(stored.snapshot) }.getOrNull()
                }
                _uiState.update {
                    it.copy(
                        lastSyncAt = stored.lastSyncAt,
                        academicPages = pages ?: it.academicPages,
                        autoSyncEnabled = stored.autoSyncEnabled,
                        autoSyncStatus = stored.autoSyncStatus
                    )
                }
            }
        }
    }

    fun importWebCookies(cookieHeader: String) {
        val imported = client.importWebCookies(cookieHeader)
        _uiState.update {
            it.copy(
                isLoggedIn = imported,
                message = if (imported) {
                    "已接管网页登录会话，可以检测教务接口"
                } else {
                    "没有捕获到可用网页登录会话"
                }
            )
        }
    }

    suspend fun syncWebAcademicInfo(cookieHeader: String, load: suspend () -> String) {
        if (_uiState.value.isSyncing) return
        val imported = client.importWebCookies(cookieHeader)
        _uiState.update { it.copy(isSyncing = true, message = null) }
        try {
            var rawJson = ""
            val result = syncStore.syncManually { load().also { rawJson = it } }
            val updated = result.updatedPages
            _uiState.update {
                it.copy(
                    isLoggedIn = imported || it.isLoggedIn,
                    debugText = buildAcademicDebugText(rawJson),
                    message = buildString {
                        append("已更新").append(updated.joinToString("、"))
                        result.importedSchedule?.let { importedSchedule ->
                            append("。").append(importedSchedule.semesterName)
                            append("课表已保存 ").append(importedSchedule.count).append(" 条上课安排")
                        }
                        JSONArray(rawJson).objects().firstOrNull { page -> page.optString("name") == "课表" }
                            ?.let { page -> academicScheduleRejection(page) }
                            ?.let { reason -> append("。").append(reason) }
                        if (updated.size < 3) append("。未完成的项目保留上次数据，可再次同步。")
                    }
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            _uiState.update { it.copy(message = error.message ?: "同步失败，请重试") }
        } finally {
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    suspend fun recheckAfterWebConnection(load: suspend () -> String) {
        syncStore.syncAutomatically(AcademicCheckTrigger.CONNECTED_SESSION, load)
    }

    fun setAutoSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            try {
                syncWork.setEnabled(enabled)
                _uiState.update { it.copy(autoSyncSettingError = false) }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(autoSyncSettingError = true) }
            }
        }
    }

    fun probeAcademicPages() {
        if (_uiState.value.isProbing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProbing = true, message = null) }
            runCatching { client.probeAcademicPages() }
                .onSuccess { probes ->
                    val available = probes.filter { it.accessible }
                    val summary = if (available.isEmpty()) {
                        probes.joinToString(
                            prefix = "未检测到可访问接口：\n",
                            separator = "\n"
                        ) {
                            "${it.name} HTTP ${it.statusCode} ${it.message} " +
                                it.finalUrl.substringAfter("jw.cdut.edu.cn")
                        }
                    } else {
                        available.joinToString(
                            prefix = "可访问：",
                            separator = "；"
                        ) { "${it.name} ${it.path}" }
                    }
                    _uiState.update {
                        it.copy(isProbing = false, message = summary)
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isProbing = false,
                            message = error.message ?: "接口检测失败"
                        )
                    }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) as CourseScheduleApplication
                AcademicLoginViewModel(
                    app.container.academicClient,
                    app.container.settingsRepository,
                    app.container.academicSyncStore,
                    app.container.academicSyncWork
                )
            }
        }
    }
}

internal fun academicScheduleRejection(page: JSONObject, today: LocalDate = LocalDate.now()): String? {
    if (page.optString("name") != "课表") return null
    if (page.optBoolean("login")) return "课表登录会话已过期，请重新登录。原有课表已保留"
    if (page.has("status") && page.optInt("status") !in 200..299) {
        return "课表读取失败，请检查学校网络后重试。原有课表已保留"
    }
    page.optString("scheduleError").takeIf(String::isNotBlank)?.let { return "$it。原有课表已保留" }
    val rows = page.optJSONArray("rows").toRowsPreservingColumns()
    val term = page.optString("term").ifBlank { findAcademicTerm(page.optString("title"), rows) }
        .normalizedAcademicTerm()
        ?: return "未能确认课表所属学期，原有课表已保留"
    if (isFutureAcademicTerm(term, today)) return "教务系统返回了尚未开始的学期（$term），原有课表已保留"
    if (parseAcademicSchedulePage(page).isEmpty()) {
        return "$term 暂无可导入的课程，原有课表已保留"
    }
    return null
}

internal fun successfulAcademicPages(rawJson: String, today: LocalDate = LocalDate.now()): JSONArray = JSONArray().apply {
    JSONArray(rawJson).objects().filter {
        it.optInt("status") in 200..299 && !it.optBoolean("login") && it.optBoolean("dataVerified", true) &&
            it.optString("name") in setOf("课表", "成绩", "考试安排") &&
            (it.optJSONArray("rows") != null || it.optJSONArray("courses") != null) &&
            academicScheduleRejection(it, today) == null
    }.forEach { put(it) }
}

internal fun mergeLatestAcademicSnapshot(
    cachedRawJson: String,
    fetchedRawJson: String
): String {
    val fetchedPages = JSONArray(fetchedRawJson).objects().filter {
        !it.optBoolean("login") && (!it.has("status") || it.optInt("status") in 200..299) &&
            it.optString("name") !in setOf("读取失败", "读取超时") &&
            (it.optString("name") != "课表" ||
                (it.optString("scheduleError").isBlank() &&
                    !isFutureAcademicTerm(it.optString("term").normalizedAcademicTerm().orEmpty()) &&
                    (!it.has("courses") || academicScheduleRejection(it) == null)))
    }.toList()
    // Course, exam and grade feeds can advance to a new term at different times.
    val latestTerms = fetchedPages
        .groupBy(JSONObject::academicCategory)
        .mapValues { (_, pages) ->
            pages.asSequence()
                .flatMap(JSONObject::academicTerms)
                .maxByOrNull(::academicTermSortKey)
        }

    val filteredPages = fetchedPages.mapNotNullTo(mutableListOf()) { page ->
        val latestTerm = latestTerms[page.academicCategory()]
        val pageTerms = page.academicTerms().toSet()
        if (latestTerm != null && pageTerms.isNotEmpty() && latestTerm !in pageTerms) {
            return@mapNotNullTo null
        }

        if (latestTerm != null && page.academicCategory() == ACADEMIC_CATEGORY_GRADE) {
            val rows = page.optJSONArray("rows") ?: JSONArray()
            val latestRows = JSONArray()
            for (rowIndex in 0 until rows.length()) {
                val row = rows.optJSONArray(rowIndex) ?: continue
                val rowTerms = row.academicTerms()
                if (rowTerms.isEmpty() || latestTerm in rowTerms) {
                    latestRows.put(row)
                }
            }
            page.put("rows", latestRows)
            page.put("term", latestTerm)
        }
        page
    }

    val cachedGradePage = cachedRawJson
        .takeIf(String::isNotBlank)
        ?.let { raw -> runCatching { JSONArray(raw) }.getOrNull() }
        ?.objects()
        ?.firstOrNull { it.optString("name").contains("成绩") }
    val fetchedGradePage = filteredPages
        .firstOrNull { it.academicCategory() == ACADEMIC_CATEGORY_GRADE }
    val latestGradeTerm = latestTerms[ACADEMIC_CATEGORY_GRADE]
    if (cachedGradePage != null && fetchedGradePage != null && latestGradeTerm != null) {
        // Historical grades are immutable, so only replace the latest fetched term.
        val mergedRows = JSONArray()
        val fetchedRows = fetchedGradePage.optJSONArray("rows") ?: JSONArray()
        val cachedRows = cachedGradePage.optJSONArray("rows") ?: JSONArray()

        for (rowIndex in 0 until fetchedRows.length()) {
            val row = fetchedRows.optJSONArray(rowIndex) ?: continue
            if (row.academicTerms().isEmpty()) mergedRows.put(row)
        }
        for (rowIndex in 0 until cachedRows.length()) {
            val row = cachedRows.optJSONArray(rowIndex) ?: continue
            val rowTerms = row.academicTerms()
            if (rowTerms.isNotEmpty() && latestGradeTerm !in rowTerms) mergedRows.put(row)
        }
        for (rowIndex in 0 until fetchedRows.length()) {
            val row = fetchedRows.optJSONArray(rowIndex) ?: continue
            if (latestGradeTerm in row.academicTerms()) mergedRows.put(row)
        }
        fetchedGradePage.put("rows", mergedRows)
    } else if (cachedGradePage != null && (fetchedGradePage == null || latestGradeTerm == null)) {
        filteredPages.removeAll { it.academicCategory() == ACADEMIC_CATEGORY_GRADE }
        filteredPages.add(cachedGradePage)
    }
    val presentCategories = filteredPages.map { it.academicCategory() }.toSet()
    runCatching { JSONArray(cachedRawJson).objects().toList() }.getOrDefault(emptyList())
        .filter { it.academicCategory() !in presentCategories }
        .forEach { filteredPages.add(it) }
    return JSONArray().apply { filteredPages.forEach(::put) }.toString()
}

private fun JSONObject.academicCategory(): String {
    val name = optString("name")
    return when {
        name.contains("成绩") -> ACADEMIC_CATEGORY_GRADE
        name.contains("考试") -> ACADEMIC_CATEGORY_EXAM
        name.contains("课表") || name.contains("课程") -> ACADEMIC_CATEGORY_COURSE
        else -> name
    }
}

private fun JSONObject.academicTerms(): Sequence<String> = sequence {
    val declaredTerm = optString("term").normalizedAcademicTerm()
    if (declaredTerm != null) {
        yield(declaredTerm)
        // Schedule form rows may contain the entire term dropdown. They cannot
        // override the term of the schedule that was explicitly queried.
        if (academicCategory() != ACADEMIC_CATEGORY_GRADE) return@sequence
    }
    optJSONArray("rows").toRowsPreservingColumns()
        .asSequence()
        .flatMap { it.asSequence() }
        .mapNotNull(String::normalizedAcademicTerm)
        .forEach { yield(it) }
}

private fun JSONArray.academicTerms(): List<String> = buildList {
    for (cellIndex in 0 until length()) {
        optString(cellIndex).normalizedAcademicTerm()?.let(::add)
    }
}

internal fun String.normalizedAcademicTerm(): String? {
    val normalized = replace(Regex("\\s+"), "")
    return TERM_PATTERN.find(normalized)?.value
}

private fun academicTermSortKey(term: String): Int {
    val parts = term.split('-').mapNotNull(String::toIntOrNull)
    return if (parts.size >= 3) parts[0] * 10 + parts[2] else Int.MIN_VALUE
}

private const val ACADEMIC_CATEGORY_GRADE = "grade"
private const val ACADEMIC_CATEGORY_EXAM = "exam"
private const val ACADEMIC_CATEGORY_COURSE = "course"

internal fun JSONArray.objects(): Sequence<JSONObject> = sequence {
    for (index in 0 until length()) {
        optJSONObject(index)?.let { yield(it) }
    }
}

internal fun JSONArray?.toRowsPreservingColumns(): List<List<String>> {
    if (this == null) return emptyList()
    return buildList {
        for (rowIndex in 0 until length()) {
            val rowJson = optJSONArray(rowIndex) ?: continue
            add(
                buildList {
                    for (cellIndex in 0 until rowJson.length()) {
                        add(rowJson.optString(cellIndex).trim())
                    }
                }
            )
        }
    }
}

internal fun parseAcademicSchedulePage(page: JSONObject): List<CourseEntity> =
    parseStructuredScheduleCourses(page, 0L)
        .ifEmpty { parseAcademicScheduleRows(page.optJSONArray("rows").toRowsPreservingColumns(), 0L) }
        .distinctBy { it.copy(rawText = "") }

private fun parseAcademicScheduleRows(
    rows: List<List<String>>,
    semesterId: Long
): List<CourseEntity> {
    val courseTeachers = parseCourseTeacherMap(rows)
    val dataRows = rows
        .filterNot { row -> row.joinToString(" ").contains("星期") }
        .filterNot { row -> row.firstOrNull().orEmpty().contains("备注") }
        .filter { row -> row.size >= 2 }
    return dataRows.flatMap { row ->
        val sections = parseSectionRange(row.firstOrNull().orEmpty()) ?: return@flatMap emptyList()
        val dayCells = row.drop(1).take(7)
        dayCells.flatMapIndexed { index, rawCell ->
            parseAcademicCourseCell(
                rawCell = rawCell,
                weekday = index + 1,
                startSection = sections.first,
                endSection = sections.second,
                semesterId = semesterId,
                courseTeachers = courseTeachers
            )
        }
    }
}

private fun parseStructuredScheduleCourses(
    page: JSONObject,
    semesterId: Long
): List<CourseEntity> {
    val items = page.optJSONArray("courses") ?: return emptyList()
    val courseTeachers = parseCourseTeacherMap(page.optJSONArray("rows").toRowsPreservingColumns())
    return buildList {
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val weekday = item.optInt("weekday").takeIf { it in 1..7 } ?: continue
            val sectionText = item.optString("section")
            // A section label never carries a week marker. Texts like the timetable
            // remarks row ("备注: … 1-18周;…") or a course cell ("人工智能2-5(周)…")
            // must not be mistaken for section rows.
            if (WEEK_MARKER_IN_SECTION_TEXT.containsMatchIn(sectionText)) continue
            val sections = parseSectionRange(sectionText) ?: continue
            addAll(
                parseAcademicCourseCell(
                    rawCell = item.optString("text"),
                    weekday = weekday,
                    startSection = sections.first,
                    endSection = sections.second,
                    semesterId = semesterId,
                    courseTeachers = courseTeachers
                )
            )
        }
    }
}

private fun parseAcademicCourseCell(
    rawCell: String,
    weekday: Int,
    startSection: Int,
    endSection: Int,
    semesterId: Long,
    courseTeachers: Map<String, Set<String>> = emptyMap()
): List<CourseEntity> {
    val rawLines = rawCell
        .replace("◇", " ")
        .split(Regex("[\\r\\n]+"))
        .map { it.replace(Regex("\\s+"), " ").trim() }
        .filter(String::isNotBlank)
    val normalized = rawLines
        .joinToString("\n")
        .trim()
    if (normalized.isBlank() || normalized == "&nbsp;" || normalized.contains("暂无")) {
        return emptyList()
    }

    parseDetailedAcademicCourseRecords(
        rawCell = normalized,
        weekday = weekday,
        fallbackStartSection = startSection,
        fallbackEndSection = endSection,
        semesterId = semesterId,
        courseTeachers = courseTeachers
    ).takeIf { it.isNotEmpty() }?.let { return it }

    val chunks = normalized
        .split(Regex("\\s*(?:;|；|\\|{2,}|-{5,}|—{4,})\\s*"))
        .map(String::trim)
        .filter(String::isNotBlank)
        .ifEmpty { listOf(normalized) }

    return chunks.flatMap { text ->
        parseSummaryAcademicCourseChunk(
            text = text,
            weekday = weekday,
            fallbackStartSection = startSection,
            fallbackEndSection = endSection,
            semesterId = semesterId
        )?.let { return@flatMap it }

        val lines = text.split(Regex("[\\r\\n]+"))
            .map { it.trim() }
            .filter(String::isNotBlank)
        val weekRange = parseWeekRange(text)
        val weekType = when {
            text.contains("单周") -> WeekType.SINGLE
            text.contains("双周") -> WeekType.DOUBLE
            else -> WeekType.ALL
        }
        val tokens = lines
            .flatMap { it.split(Regex("\\s+")) }
            .map(String::trim)
            .filter(String::isNotBlank)
        val noise = Regex("""^\d+\s*[-~—至]\s*\d+\s*周|^第?\d+\s*[-~—至]?\s*\d*节|^周[一二三四五六日天]$""")
        val usefulTokens = tokens.filterNot { token ->
            token.contains("周") && token.any(Char::isDigit) ||
                token.contains("节") && token.any(Char::isDigit) ||
                noise.containsMatchIn(token)
        }
        val name = text.valueAfterLabel("课程名称", "课程", "名称")
            ?: lines.firstOrNull { it.isLikelyCourseNameLine() }
            ?: usefulTokens.firstOrNull { it.isLikelyCourseNameLine() }
            ?: text.substringBefore(" ").trim()
        if (name.isBlank() || name.length < 2) return@flatMap emptyList()
        val location = text.valueAfterLabel("上课地点", "地点", "教室")
            ?: lines.lastOrNull { looksLikeLocation(it) }
            ?: usefulTokens
                .drop(1)
                .lastOrNull { looksLikeLocation(it) }
                .orEmpty()
        val teacher = text.valueAfterLabel("任课教师", "教师", "老师")
            ?: lines.firstOrNull { it != name && it != location && it.isLikelyTeacherLine() }
            ?: usefulTokens
                .drop(1)
                .firstOrNull { it != location && !looksLikeLocation(it) }
                .orEmpty()

        listOf(
            CourseEntity(
                name = name,
                teacher = teacher,
                location = location,
                weekday = weekday,
                startSection = startSection,
                endSection = endSection,
                startWeek = weekRange?.first ?: 1,
                endWeek = weekRange?.second ?: 20,
                weekType = weekType,
                semesterId = semesterId,
                rawText = text
            )
        )
    }
}

private fun parseSummaryAcademicCourseChunk(
    text: String,
    weekday: Int,
    fallbackStartSection: Int,
    fallbackEndSection: Int,
    semesterId: Long
): List<CourseEntity>? {
    if (text.contains("通知单编号") || text.startsWith("备注")) return null
    val weekMatch = COURSE_DETAIL_WEEK_PATTERN.find(text) ?: return null
    val name = text.substring(0, weekMatch.range.first).trim()
    if (name.length < 2 || name.contains("星期")) return null
    val location = text.substring(weekMatch.range.last + 1)
        .substringBefore("通知单编号")
        .substringBefore("班级")
        .substringBefore("备注")
        .trim()
    val weekType = when {
        text.contains("单周") -> WeekType.SINGLE
        text.contains("双周") -> WeekType.DOUBLE
        else -> WeekType.ALL
    }
    return parseWeekRanges(weekMatch.value)
        .ifEmpty { listOf(1 to 20) }
        .map { (startWeek, endWeek) ->
            CourseEntity(
                name = name,
                teacher = "",
                location = location,
                weekday = weekday,
                startSection = fallbackStartSection,
                endSection = fallbackEndSection,
                startWeek = startWeek,
                endWeek = endWeek,
                weekType = weekType,
                semesterId = semesterId,
                rawText = text
            )
        }
}

private fun parseDetailedAcademicCourseRecords(
    rawCell: String,
    weekday: Int,
    fallbackStartSection: Int,
    fallbackEndSection: Int,
    semesterId: Long,
    courseTeachers: Map<String, Set<String>>
): List<CourseEntity> {
    val segments = rawCell
        .split(Regex("\\s*-{5,}\\s*"))
        .flatMap { segment -> segment.split(Regex("[\\r\\n]+")) }
        .map { it.replace(Regex("\\s+"), " ").trim() }
        .filter(String::isNotBlank)
    val detailSegments = segments.filter { segment ->
        segment.contains("通知单编号") || COURSE_DETAIL_SECTION_PATTERN.containsMatchIn(segment)
    }
    return detailSegments.flatMap { segment ->
        parseDetailedAcademicCourseSegment(
            segment = segment,
            weekday = weekday,
            fallbackStartSection = fallbackStartSection,
            fallbackEndSection = fallbackEndSection,
            semesterId = semesterId,
            courseTeachers = courseTeachers
        )
    }
}

private fun parseDetailedAcademicCourseSegment(
    segment: String,
    weekday: Int,
    fallbackStartSection: Int,
    fallbackEndSection: Int,
    semesterId: Long,
    courseTeachers: Map<String, Set<String>>
): List<CourseEntity> {
    val weekMatch = COURSE_DETAIL_WEEK_PATTERN.find(segment) ?: return emptyList()
    val beforeWeek = segment.substring(0, weekMatch.range.first).trim()
    val (name, teacher) = splitAcademicCourseAndTeacher(beforeWeek, courseTeachers)
    if (name.length < 2) return emptyList()

    val sectionMatch = COURSE_DETAIL_SECTION_PATTERN.find(segment)
    val sectionRange = sectionMatch?.let { parseDetailedSectionRange(it.groupValues[1]) }
        ?: (fallbackStartSection to fallbackEndSection)
    val location = parseDetailedLocation(segment, sectionMatch)
    val weekType = when {
        segment.contains("单周") -> WeekType.SINGLE
        segment.contains("双周") -> WeekType.DOUBLE
        else -> WeekType.ALL
    }
    val weekRanges = parseWeekRanges(weekMatch.value).ifEmpty {
        listOf(1 to 20)
    }

    return weekRanges.map { (startWeek, endWeek) ->
        CourseEntity(
            name = name,
            teacher = teacher,
            location = location,
            weekday = weekday,
            startSection = sectionRange.first,
            endSection = sectionRange.second,
            startWeek = startWeek,
            endWeek = endWeek,
            weekType = weekType,
            semesterId = semesterId,
            rawText = segment
        )
    }
}

private fun parseCourseTeacherMap(rows: List<List<String>>): Map<String, Set<String>> {
    val headerIndex = rows.indexOfFirst { row ->
        row.any { it.contains("课程名称") } && row.any { it.contains("授课教师") }
    }
    if (headerIndex < 0) return emptyMap()
    val header = rows[headerIndex]
    val courseIndex = header.indexOfFirstHeader("课程名称")
    val teacherIndex = header.indexOfFirstHeader("授课教师")
    if (courseIndex < 0 || teacherIndex < 0) return emptyMap()
    return rows.drop(headerIndex + 1)
        .mapNotNull { row ->
            val course = row.getOrNull(courseIndex)?.trim().orEmpty()
            val teacher = row.getOrNull(teacherIndex)?.trim().orEmpty()
            if (course.isBlank() || teacher.isBlank()) null else course to teacher
        }
        .groupBy({ it.first }, { it.second })
        .mapValues { (_, teachers) -> teachers.toSet() }
}

private fun splitAcademicCourseAndTeacher(
    value: String,
    courseTeachers: Map<String, Set<String>>
): Pair<String, String> {
    courseTeachers.keys
        .sortedByDescending(String::length)
        .firstOrNull { courseName ->
            val teacher = value.removePrefix(courseName)
            value.startsWith(courseName) && teacher in courseTeachers.getValue(courseName)
        }
        ?.let { courseName ->
            return courseName to value.removePrefix(courseName)
        }

    val fallbackTeacher = Regex("""([\u4e00-\u9fff]{2,3})$""")
        .find(value)
        ?.value
        .orEmpty()
    return value.removeSuffix(fallbackTeacher).trim() to fallbackTeacher
}

private fun parseDetailedLocation(
    segment: String,
    sectionMatch: MatchResult?
): String {
    val tail = sectionMatch
        ?.let { segment.substring(it.range.last + 1) }
        ?: segment
    val bracketMatch = Regex("""【([^】]+)】""").find(tail)
    val afterBracket = bracketMatch
        ?.let { tail.substring(it.range.last + 1) }
        .orEmpty()
        .substringBefore("通知单编号")
        .substringBefore("班级")
        .substringBefore("备注")
        .trim()
    return afterBracket.ifBlank {
        bracketMatch?.groupValues?.getOrNull(1).orEmpty()
    }.trim()
}

private fun parseDetailedSectionRange(text: String): Pair<Int, Int>? {
    val sections = Regex("""\d{1,2}""")
        .findAll(text)
        .map { it.value.toInt() }
        .toList()
    return sections
        .takeIf { it.isNotEmpty() }
        ?.let { it.minOrNull()!! to it.maxOrNull()!! }
}

private fun parseWeekRanges(text: String): List<Pair<Int, Int>> {
    val body = text
        .replace("（", "(")
        .replace("）", ")")
        .substringBefore("(")
        .replace("至", "-")
        .replace("—", "-")
        .replace("－", "-")
    return body
        .split(',', '，')
        .map(String::trim)
        .filter(String::isNotBlank)
        .mapNotNull { part ->
            val numbers = Regex("""\d{1,2}""").findAll(part).map { it.value.toInt() }.toList()
            when (numbers.size) {
                0 -> null
                1 -> numbers.first() to numbers.first()
                else -> numbers.first() to maxOf(numbers.first(), numbers.last())
            }
        }
}

private fun String.isLikelyCourseNameLine(): Boolean =
    isNotBlank() &&
        !contains("周") &&
        !contains("节") &&
        !looksLikeLocation(this) &&
        !startsWith("教师") &&
        !startsWith("老师") &&
        !startsWith("任课")

private fun String.isLikelyTeacherLine(): Boolean =
    isNotBlank() &&
        !contains("周") &&
        !contains("节") &&
        !looksLikeLocation(this) &&
        length <= 20

private fun String.valueAfterLabel(vararg labels: String): String? {
    labels.forEach { label ->
        Regex("""$label[:：]\s*([^\s；;，,]+)""")
            .find(this)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf(String::isNotBlank)
            ?.let { return it }
    }
    return null
}

internal fun parseSectionRange(text: String): Pair<Int, Int>? {
    val normalized = text.replace("－", "-").replace("—", "-").replace("至", "-")
    val compact = normalized.replace(Regex("\\s+"), "")
    CHINESE_SECTION_RANGES.firstOrNull { compact.contains(it.first) }?.let { return it.second }
    // Week ranges ("1-18周", "2-5(周)") describe weeks, not sections; strip them
    // first so remarks/course cells are never mistaken for section labels. A
    // lookahead is not enough here: backtracking would turn "1-18周" into "1-1".
    val withoutWeekRanges = normalized.replace(
        Regex("""\d{1,2}\s*[-~]\s*\d{1,2}\s*[（(]?\s*周"""),
        ""
    )
    Regex("""(\d{1,2})\s*[-~]\s*(\d{1,2})""").find(withoutWeekRanges)?.let { match ->
        val start = match.groupValues[1].toInt()
        val end = match.groupValues[2].toInt()
        return start to maxOf(start, end)
    }
    Regex("""第?\s*(\d{1,2})\s*节""").find(withoutWeekRanges)?.let { match ->
        val section = match.groupValues[1].toInt()
        return section to section
    }
    return null
}

private fun parseWeekRange(text: String): Pair<Int, Int>? {
    val normalized = text.replace("－", "-").replace("—", "-").replace("至", "-")
    Regex("""(\d{1,2})\s*[-~]\s*(\d{1,2})\s*周""").find(normalized)?.let { match ->
        val start = match.groupValues[1].toInt()
        val end = match.groupValues[2].toInt()
        return start to maxOf(start, end)
    }
    Regex("""第?\s*(\d{1,2})\s*周""").find(normalized)?.let { match ->
        val week = match.groupValues[1].toInt()
        return week to week
    }
    return null
}

private fun looksLikeLocation(value: String): Boolean =
    listOf("楼", "教", "室", "馆", "校区", "实验", "中心", "田径", "场")
        .any(value::contains)

internal fun findAcademicTerm(title: String, rows: List<List<String>>): String {
    val joined = buildString {
        append(title)
        append(' ')
        rows.take(8).forEach { append(it.joinToString(" ")) }
    }
    return Regex("""20\d{2}\s*-\s*20\d{2}\s*-\s*[123]""")
        .find(joined)
        ?.value
        ?.replace(Regex("\\s+"), "")
        .orEmpty()
}

internal fun inferSemesterStart(termName: String): LocalDate {
    val match = Regex("""(20\d{2})-(20\d{2})-([123])""").find(termName)
        ?: return LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val firstYear = match.groupValues[1].toInt()
    val secondYear = match.groupValues[2].toInt()
    val term = match.groupValues[3].toInt()
    val roughStart = when (term) {
        1 -> LocalDate.of(firstYear, 9, 1)
        2 -> LocalDate.of(secondYear, 2, 24)
        else -> LocalDate.of(secondYear, 7, 1)
    }
    return roughStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

private fun parseAcademicInfo(rawJson: String): List<AcademicInfoPage> {
    val array = JSONArray(rawJson)
    return buildList {
        for (pageIndex in 0 until array.length()) {
            val page = array.getJSONObject(pageIndex)
            val rowsJson = page.optJSONArray("rows") ?: JSONArray()
            val rows = buildList {
                for (rowIndex in 0 until rowsJson.length()) {
                    val rowJson = rowsJson.getJSONArray(rowIndex)
                    val cells = buildList {
                        for (cellIndex in 0 until rowJson.length()) {
                            add(rowJson.optString(cellIndex).trim())
                        }
                    }
                    if (cells.count(String::isNotBlank) >= 2) add(cells)
                }
            }
            val loginOrError = page.optBoolean("login")
            val visibleRows = if (loginOrError && rows.isEmpty()) {
                listOf(
                    listOf(
                        "状态",
                        page.optString("title", "需要重新登录或读取失败")
                    )
                )
            } else {
                rows
            }
            add(
                organizeAcademicPage(
                    name = page.optString("name", "教务信息"),
                    title = page.optString("title"),
                    rows = visibleRows
                )
            )
        }
    }
}

private fun organizeAcademicPage(
    name: String,
    title: String,
    rows: List<List<String>>
): AcademicInfoPage =
    AcademicInfoPage(
        name = name,
        title = title,
        rows = rows,
        sections = when {
            name.contains("成绩") -> organizeGradeSections(rows)
            name.contains("考试") -> organizePlainSections(rows, "考试安排")
            name.contains("课表") -> organizePlainSections(rows, "本学期课表")
            else -> emptyList()
        }
    )

internal fun organizeGradeSections(rows: List<List<String>>): List<AcademicInfoSection> {
    val headerIndex = rows.indexOfFirst { row ->
        row.any { it.contains("学期") } && row.any { it.contains("课程") }
    }
    if (headerIndex < 0) return organizePlainSections(rows, "成绩")

    val header = rows[headerIndex]
    val termIndex = header.indexOfFirstHeader("开课学期", "学年学期", "学期")
    val courseIndex = header.indexOfFirstHeader("课程名称", "课程/环节", "课程名", "课程")
    val scoreIndex = header.indexOfFirstHeader("成绩", "总评成绩", "最终成绩")
    val codeIndex = header.indexOfFirstHeader("课程编号", "课程代码")
    val natureIndex = header.indexOfFirstHeader("课程性质", "课程类别", "课程属性")
    val gpaIndex = header.indexOfFirstHeader("绩点")
    val creditIndex = header.indexOfFirstHeader("学分")
    if (termIndex < 0 || courseIndex < 0 || scoreIndex < 0) {
        return organizePlainSections(rows, "成绩")
    }

    val dataRows = rows.drop(headerIndex + 1)
        .filter { row -> row.getOrNull(termIndex)?.let(::looksLikeTerm) == true }

    return dataRows
        .groupBy { row -> row.getOrElse(termIndex) { "未分学期" } }
        .toSortedMap(compareByDescending<String> { it })
        .map { (term, termRows) ->
            val passedCount = termRows.count { row ->
                row.getOrNull(scoreIndex)?.isPassingScore() == true
            }
            AcademicInfoSection(
                title = "$term · ${termRows.size} 门课程",
                summary = if (termRows.isNotEmpty()) {
                    "通过 $passedCount/${termRows.size}"
                } else {
                    ""
                },
                rows = termRows.map { row ->
                    val courseName = row.getOrNull(courseIndex)
                        ?.takeIf(String::isNotBlank)
                        ?: guessGradeCourseName(
                            row = row,
                            termIndex = termIndex,
                            scoreIndex = scoreIndex,
                            codeIndex = codeIndex,
                            natureIndex = natureIndex,
                            gpaIndex = gpaIndex
                        )
                        ?: "未命名课程"
                    buildList {
                        add(courseName)
                        add("成绩 ${row.getOrElse(scoreIndex) { "-" }}")
                        if (gpaIndex >= 0) {
                            add("绩点 ${row.getOrElse(gpaIndex) { "-" }}")
                        }
                        if (creditIndex >= 0) {
                            add("学分 ${row.getOrElse(creditIndex) { "-" }}")
                        }
                        if (natureIndex >= 0) {
                            add(row.getOrElse(natureIndex) { "" })
                        }
                        if (codeIndex >= 0) {
                            add(row.getOrElse(codeIndex) { "" })
                        }
                    }.filter { it.isNotBlank() }
                }
            )
        }
}

private fun guessGradeCourseName(
    row: List<String>,
    termIndex: Int,
    scoreIndex: Int,
    codeIndex: Int,
    natureIndex: Int,
    gpaIndex: Int
): String? {
    val reserved = setOf(termIndex, scoreIndex, codeIndex, natureIndex, gpaIndex)
        .filter { it >= 0 }
        .toSet()
    return row.withIndex()
        .asSequence()
        .filterNot { it.index in reserved }
        .map { it.value.trim() }
        .filter { it.isNotBlank() }
        .firstOrNull { value ->
            !looksLikeTerm(value) &&
                value.toScoreNumber() == null &&
                !value.matches(Regex("""[A-Z0-9_-]{4,}""")) &&
                value.any { it.isLetter() || it in '\u4e00'..'\u9fff' }
        }
}

internal fun List<String>.indexOfFirstHeader(vararg candidates: String): Int =
    indexOfFirst { header -> candidates.any(header::equals) }
        .takeIf { it >= 0 }
        ?: candidates.firstNotNullOfOrNull { candidate ->
            indexOfFirst { header -> header.contains(candidate) }
                .takeIf { it >= 0 }
        }
        ?: -1

private fun looksLikeTerm(value: String): Boolean =
    value.replace(Regex("\\s+"), "").matches(TERM_PATTERN)

private fun String.toScoreNumber(): Double? =
    trim().replace(Regex("[^0-9.]"), "").toDoubleOrNull()

private fun String.isPassingScore(): Boolean {
    val value = trim()
    val numeric = value.toScoreNumber()
    if (numeric != null) return numeric >= 60.0
    return value in setOf("合格", "通过", "优秀", "良好", "中等", "及格")
}

private fun organizePlainSections(
    rows: List<List<String>>,
    fallbackTitle: String
): List<AcademicInfoSection> =
    if (rows.isEmpty()) {
        emptyList()
    } else {
        listOf(
            AcademicInfoSection(
                title = fallbackTitle,
                rows = rows
            )
        )
    }

private val TERM_PATTERN = Regex("""\d{4}-\d{4}-\d+""")

private val COURSE_DETAIL_WEEK_PATTERN =
    Regex("""\d{1,2}(?:\s*[-~—－至]\s*\d{1,2})?(?:\s*[,，]\s*\d{1,2}(?:\s*[-~—－至]\s*\d{1,2})?)*\s*[（(]\s*周\s*[）)]""")

private val COURSE_DETAIL_SECTION_PATTERN =
    Regex("""[［\[]\s*([\d\s,\-—－至]+)\s*节\s*[］\]]""")

/**
 * Matches a week range ("1-18周", "2-5(周)") that leaked into a would-be section
 * label. Section labels ("第一二节", "第1-2节") never contain a week marker, so
 * any hit means the text is a remark/course cell misread as a section row.
 */
private val WEEK_MARKER_IN_SECTION_TEXT =
    Regex("""\d{1,2}\s*[-~—－至]\s*\d{1,2}\s*[（(]?\s*周""")

private val CHINESE_SECTION_RANGES = listOf(
    "第一二节" to (1 to 2),
    "第三四节" to (3 to 4),
    "第五六节" to (5 to 6),
    "第七八节" to (7 to 8),
    "第九十十一节" to (9 to 11),
    "第九十节" to (9 to 10),
    "第十一十二节" to (11 to 12)
)

private const val ACADEMIC_IMPORT_TAG = "AcademicImport"

/**
 * Logs only non-sensitive metadata about the academic snapshot (page names, HTTP status,
 * row counts, term). Full grade/exam rows are never written to LogCat to avoid leaking
 * student scores. Only active in debug builds.
 */
internal fun logSanitizedAcademicSnapshot(text: String) {
    if (!BuildConfig.DEBUG) return
    runCatching {
        val array = JSONArray(text)
        val summary = buildString {
            append("latest snapshot pages=").append(array.length())
            for (pageIndex in 0 until array.length()) {
                val page = array.optJSONObject(pageIndex) ?: continue
                append("; [").append(page.optString("name")).append("] status=")
                    .append(page.optInt("status"))
                    .append(" rows=").append(page.optJSONArray("rows")?.length() ?: 0)
                val term = page.optString("term")
                if (term.isNotBlank()) append(" term=").append(term)
            }
        }
        Log.d(ACADEMIC_IMPORT_TAG, summary)
    }.onFailure { error ->
        Log.d(ACADEMIC_IMPORT_TAG, "latest snapshot log skipped: ${error.message}")
    }
}

private fun buildAcademicDebugText(rawJson: String): String =
    runCatching {
        val array = JSONArray(rawJson)
        buildString {
            append("提取摘要")
            for (pageIndex in 0 until array.length()) {
                val page = array.getJSONObject(pageIndex)
                append("\n\n")
                append(page.optString("name", "教务信息"))
                append(" | HTTP ")
                append(page.optInt("status"))
                append(" | ")
                append(page.optString("path"))
                val title = page.optString("title")
                if (title.isNotBlank()) append("\n标题：").append(title)
                val term = page.optString("term")
                if (term.isNotBlank()) append("\n学期：").append(term)
                val courses = page.optJSONArray("courses")
                if (courses != null) append("\n课程块：").append(courses.length())
                val rows = page.optJSONArray("rows").toRowsPreservingColumns()
                append("\n表格行：").append(rows.size)
                rows.take(8).forEachIndexed { rowIndex, row ->
                    append("\n  #").append(rowIndex + 1).append(" ")
                    append(row.joinToString(" | ").take(260))
                }
                val candidates = page.optJSONArray("candidates")
                if (candidates != null && candidates.length() > 0) {
                    append("\n候选接口：")
                    for (candidateIndex in 0 until candidates.length()) {
                        val candidate = candidates.optJSONObject(candidateIndex) ?: continue
                        append("\n  - ")
                        append(candidate.optString("path"))
                        append(" HTTP ").append(candidate.optInt("status"))
                        append(" rows=").append(candidate.optInt("rowCount"))
                        append(" login=").append(candidate.optBoolean("login"))
                        val candidateTitle = candidate.optString("title")
                        if (candidateTitle.isNotBlank()) append(" ").append(candidateTitle.take(60))
                        val candidateRows = candidate.optJSONArray("rows").toRowsPreservingColumns()
                        candidateRows.take(2).forEach { row ->
                            append("\n    ").append(row.joinToString(" | ").take(220))
                        }
                    }
                }
            }
        }
    }.getOrElse { error ->
        "提取摘要生成失败：${error.message ?: error::class.java.simpleName}"
    }
