package com.example.courseschedule.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WeekType {
    ALL,
    SINGLE,
    DOUBLE
}

enum class CourseStatus {
    IMPORTED,
    MANUAL
}

@Entity(tableName = "courses")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val teacher: String = "",
    val location: String = "",
    val weekday: Int,
    val startSection: Int,
    val endSection: Int,
    val startWeek: Int,
    val endWeek: Int,
    val weekType: WeekType = WeekType.ALL,
    val status: CourseStatus = CourseStatus.MANUAL,
    val rawText: String = "",
    @ColumnInfo(defaultValue = "-1")
    val colorIndex: Int = -1,
    @ColumnInfo(defaultValue = "1")
    val semesterId: Long = 1
)
