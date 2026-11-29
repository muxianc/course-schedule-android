package com.example.courseschedule.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

// Path data from AndroidX Material Icons 1.7.8, licensed under Apache 2.0.
// See assets/licenses/material-icons.txt.

private fun materialIcon(name: String, vararg paths: String, autoMirror: Boolean = false): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = autoMirror)
        .apply {
            paths.forEach { path ->
                addPath(pathData = PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black))
            }
        }
        .build()

internal val Icons.Filled.CalendarMonth: ImageVector
    get() = filledCalendarMonth

private val filledCalendarMonth by lazy {
    materialIcon(
        "Filled.CalendarMonth",
        """
        M19 4 h-1 V2 h-2 v2 H8 V2 H6 v2 H5 C3.89 4 3.01 4.9 3.01 6 L3 20 c0 1.1 0.89 2 2 2 h14 c1.1 0
        2 -0.9 2 -2 V6 C21 4.9 20.1 4 19 4 Z M19 20 H5 V10 h14 V20 Z M9 14 H7 v-2 h2 V14 Z M13 14 h-2
        v-2 h2 V14 Z M17 14 h-2 v-2 h2 V14 Z M9 18 H7 v-2 h2 V18 Z M13 18 h-2 v-2 h2 V18 Z M17 18 h-2
        v-2 h2 V18 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.ChevronRight: ImageVector
    get() = filledChevronRight

private val filledChevronRight by lazy {
    materialIcon(
        "Filled.ChevronRight",
        """
        M10 6 L8.59 7.41 L13.17 12 l-4.58 4.59 L10 18 l6 -6 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.EventSeat: ImageVector
    get() = filledEventSeat

private val filledEventSeat by lazy {
    materialIcon(
        "Filled.EventSeat",
        """
        M4 18 v3 h3 v-3 h10 v3 h3 v-6 H4 V18 Z M19 10 h3 v3 h-3 V10 Z M2 10 h3 v3 H2 V10 Z M17 13 H7
        V5 c0 -1.1 0.9 -2 2 -2 h6 c1.1 0 2 0.9 2 2 V13 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.ExpandMore: ImageVector
    get() = filledExpandMore

private val filledExpandMore by lazy {
    materialIcon(
        "Filled.ExpandMore",
        """
        M16.59 8.59 L12 13.17 L7.41 8.59 L6 10 l6 6 l6 -6 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.Grade: ImageVector
    get() = filledGrade

private val filledGrade by lazy {
    materialIcon(
        "Filled.Grade",
        """
        M12 17.27 L18.18 21 l-1.64 -7.03 L22 9.24 l-7.19 -0.61 L12 2 L9.19 8.63 L2 9.24 l5.46 4.73
        L5.82 21 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.Palette: ImageVector
    get() = filledPalette

private val filledPalette by lazy {
    materialIcon(
        "Filled.Palette",
        """
        M12 2 C6.49 2 2 6.49 2 12 s4.49 10 10 10 c1.38 0 2.5 -1.12 2.5 -2.5 c0 -0.61 -0.23 -1.2 -0.64
        -1.67 c-0.08 -0.1 -0.13 -0.21 -0.13 -0.33 c0 -0.28 0.22 -0.5 0.5 -0.5 H16 c3.31 0 6 -2.69 6 -6
        C22 6.04 17.51 2 12 2 Z M17.5 13 c-0.83 0 -1.5 -0.67 -1.5 -1.5 c0 -0.83 0.67 -1.5 1.5 -1.5
        s1.5 0.67 1.5 1.5 C19 12.33 18.33 13 17.5 13 Z M14.5 9 C13.67 9 13 8.33 13 7.5 C13 6.67 13.67
        6 14.5 6 S16 6.67 16 7.5 C16 8.33 15.33 9 14.5 9 Z M5 11.5 C5 10.67 5.67 10 6.5 10 S8 10.67 8
        11.5 C8 12.33 7.33 13 6.5 13 S5 12.33 5 11.5 Z M11 7.5 C11 8.33 10.33 9 9.5 9 S8 8.33 8 7.5 C8
        6.67 8.67 6 9.5 6 S11 6.67 11 7.5 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.Schedule: ImageVector
    get() = filledSchedule

private val filledSchedule by lazy {
    materialIcon(
        "Filled.Schedule",
        """
        M11.99 2 C6.47 2 2 6.48 2 12 s4.47 10 9.99 10 C17.52 22 22 17.52 22 12 S17.52 2 11.99 2 Z M12
        20 c-4.42 0 -8 -3.58 -8 -8 s3.58 -8 8 -8 s8 3.58 8 8 s-3.58 8 -8 8 Z
        """.trimIndent(),
        """
        M12.5 7 H11 v6 l5.25 3.15 l0.75 -1.23 l-4.5 -2.67 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.School: ImageVector
    get() = filledSchool

private val filledSchool by lazy {
    materialIcon(
        "Filled.School",
        """
        M5 13.18 v4 L12 21 l7 -3.82 v-4 L12 17 l-7 -3.82 Z M12 3 L1 9 l11 6 l9 -4.91 V17 h2 V9 L12 3 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.Sync: ImageVector
    get() = filledSync

private val filledSync by lazy {
    materialIcon(
        "Filled.Sync",
        """
        M12 4 L12 1 L8 5 l4 4 L12 6 c3.31 0 6 2.69 6 6 c0 1.01 -0.25 1.97 -0.7 2.8 l1.46 1.46 C19.54
        15.03 20 13.57 20 12 c0 -4.42 -3.58 -8 -8 -8 Z M12 18 c-3.31 0 -6 -2.69 -6 -6 c0 -1.01 0.25
        -1.97 0.7 -2.8 L5.24 7.74 C4.46 8.97 4 10.43 4 12 c0 4.42 3.58 8 8 8 v3 l4 -4 l-4 -4 v3 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.Today: ImageVector
    get() = filledToday

private val filledToday by lazy {
    materialIcon(
        "Filled.Today",
        """
        M19 3 h-1 L18 1 h-2 v2 L8 3 L8 1 L6 1 v2 L5 3 c-1.11 0 -1.99 0.9 -1.99 2 L3 19 c0 1.1 0.89 2 2
        2 h14 c1.1 0 2 -0.9 2 -2 L21 5 c0 -1.1 -0.9 -2 -2 -2 Z M19 19 L5 19 L5 8 h14 v11 Z M7 10 h5 v5
        L7 15 Z
        """.trimIndent()
    )
}

internal val Icons.Filled.Tune: ImageVector
    get() = filledTune

private val filledTune by lazy {
    materialIcon(
        "Filled.Tune",
        """
        M3 17 v2 h6 v-2 L3 17 Z M3 5 v2 h10 L13 5 L3 5 Z M13 21 v-2 h8 v-2 h-8 v-2 h-2 v6 h2 Z M7 9 v2
        L3 11 v2 h4 v2 h2 L9 9 L7 9 Z M21 13 v-2 L11 11 v2 h10 Z M15 9 h2 L17 7 h4 L21 5 h-4 L17 3 h-2
        v6 Z
        """.trimIndent()
    )
}

internal val Icons.AutoMirrored.Filled.Assignment: ImageVector
    get() = autoMirroredAssignment

private val autoMirroredAssignment by lazy {
    materialIcon(
        "Filled.Assignment",
        """
        M19 3 h-4.18 C14.4 1.84 13.3 1 12 1 c-1.3 0 -2.4 0.84 -2.82 2 L5 3 c-1.1 0 -2 0.9 -2 2 v14 c0
        1.1 0.9 2 2 2 h14 c1.1 0 2 -0.9 2 -2 L21 5 c0 -1.1 -0.9 -2 -2 -2 Z M12 3 c0.55 0 1 0.45 1 1
        s-0.45 1 -1 1 s-1 -0.45 -1 -1 s0.45 -1 1 -1 Z M14 17 L7 17 v-2 h7 v2 Z M17 13 L7 13 v-2 h10 v2
        Z M17 9 L7 9 L7 7 h10 v2 Z
        """.trimIndent(),
        autoMirror = true
    )
}

internal val Icons.Outlined.DeleteOutline: ImageVector
    get() = outlinedDeleteOutline

private val outlinedDeleteOutline by lazy {
    materialIcon(
        "Outlined.DeleteOutline",
        """
        M6 19 c0 1.1 0.9 2 2 2 h8 c1.1 0 2 -0.9 2 -2 L18 7 L6 7 v12 Z M8 9 h8 v10 L8 19 L8 9 Z M15.5 4
        l-1 -1 h-5 l-1 1 L5 4 v2 h14 L19 4 h-3.5 Z
        """.trimIndent()
    )
}

internal val Icons.Outlined.Schedule: ImageVector
    get() = outlinedSchedule

private val outlinedSchedule by lazy {
    materialIcon(
        "Outlined.Schedule",
        """
        M11.99 2 C6.47 2 2 6.48 2 12 s4.47 10 9.99 10 C17.52 22 22 17.52 22 12 S17.52 2 11.99 2 Z M12
        20 c-4.42 0 -8 -3.58 -8 -8 s3.58 -8 8 -8 s8 3.58 8 8 s-3.58 8 -8 8 Z M12.5 7 L11 7 v6 l5.25
        3.15 l0.75 -1.23 l-4.5 -2.67 Z
        """.trimIndent()
    )
}

internal val Icons.Rounded.CalendarMonth: ImageVector
    get() = roundedCalendarMonth

private val roundedCalendarMonth by lazy {
    materialIcon(
        "Rounded.CalendarMonth",
        """
        M17 2 c-0.55 0 -1 0.45 -1 1 v1 H8 V3 c0 -0.55 -0.45 -1 -1 -1 S6 2.45 6 3 v1 H5 C3.89 4 3.01
        4.9 3.01 6 L3 20 c0 1.1 0.89 2 2 2 h14 c1.1 0 2 -0.9 2 -2 V6 c0 -1.1 -0.9 -2 -2 -2 h-1 V3 C18
        2.45 17.55 2 17 2 Z M19 20 H5 V10 h14 V20 Z M11 13 c0 -0.55 0.45 -1 1 -1 s1 0.45 1 1 s-0.45 1
        -1 1 S11 13.55 11 13 Z M7 13 c0 -0.55 0.45 -1 1 -1 s1 0.45 1 1 s-0.45 1 -1 1 S7 13.55 7 13 Z
        M15 13 c0 -0.55 0.45 -1 1 -1 s1 0.45 1 1 s-0.45 1 -1 1 S15 13.55 15 13 Z M11 17 c0 -0.55 0.45
        -1 1 -1 s1 0.45 1 1 s-0.45 1 -1 1 S11 17.55 11 17 Z M7 17 c0 -0.55 0.45 -1 1 -1 s1 0.45 1 1
        s-0.45 1 -1 1 S7 17.55 7 17 Z M15 17 c0 -0.55 0.45 -1 1 -1 s1 0.45 1 1 s-0.45 1 -1 1 S15 17.55
        15 17 Z
        """.trimIndent()
    )
}

internal val Icons.Rounded.ChevronRight: ImageVector
    get() = roundedChevronRight

private val roundedChevronRight by lazy {
    materialIcon(
        "Rounded.ChevronRight",
        """
        M9.29 6.71 c-0.39 0.39 -0.39 1.02 0 1.41 L13.17 12 l-3.88 3.88 c-0.39 0.39 -0.39 1.02 0 1.41
        c0.39 0.39 1.02 0.39 1.41 0 l4.59 -4.59 c0.39 -0.39 0.39 -1.02 0 -1.41 L10.7 6.7 c-0.38 -0.38
        -1.02 -0.38 -1.41 0.01 Z
        """.trimIndent()
    )
}

internal val Icons.Rounded.Restore: ImageVector
    get() = roundedRestore

private val roundedRestore by lazy {
    materialIcon(
        "Rounded.Restore",
        """
        M13.25 3 c-5.09 -0.14 -9.26 3.94 -9.26 9 L2.2 12 c-0.45 0 -0.67 0.54 -0.35 0.85 l2.79 2.8 c0.2
        0.2 0.51 0.2 0.71 0 l2.79 -2.8 c0.32 -0.31 0.09 -0.85 -0.35 -0.85 h-1.8 c0 -3.9 3.18 -7.05 7.1
        -7 c3.72 0.05 6.85 3.18 6.9 6.9 c0.05 3.91 -3.1 7.1 -7 7.1 c-1.61 0 -3.1 -0.55 -4.28 -1.48
        c-0.4 -0.31 -0.96 -0.28 -1.32 0.08 c-0.42 0.43 -0.39 1.13 0.08 1.5 c1.52 1.19 3.44 1.9 5.52
        1.9 c5.05 0 9.14 -4.17 9 -9.26 c-0.13 -4.69 -4.05 -8.61 -8.74 -8.74 Z M12.74 8 c-0.41 0 -0.75
        0.34 -0.75 0.75 v3.68 c0 0.35 0.19 0.68 0.49 0.86 l3.12 1.85 c0.36 0.21 0.82 0.09 1.03 -0.26
        c0.21 -0.36 0.09 -0.82 -0.26 -1.03 l-2.88 -1.71 v-3.4 c0 -0.4 -0.33 -0.74 -0.75 -0.74 Z
        """.trimIndent()
    )
}
