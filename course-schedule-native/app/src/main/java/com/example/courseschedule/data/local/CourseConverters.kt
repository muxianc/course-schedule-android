package com.example.courseschedule.data.local

import android.util.Log
import androidx.room.TypeConverter

class CourseConverters {
    @TypeConverter
    fun weekTypeToString(value: WeekType): String = value.name

    @TypeConverter
    fun stringToWeekType(value: String): WeekType =
        runCatching { WeekType.valueOf(value) }.getOrElse {
            Log.w("CourseConverters", "Unknown WeekType: '$value', falling back to ALL")
            WeekType.ALL
        }

    @TypeConverter
    fun statusToString(value: CourseStatus): String = value.name

    @TypeConverter
    fun stringToStatus(value: String): CourseStatus =
        runCatching { CourseStatus.valueOf(value) }.getOrElse {
            Log.w("CourseConverters", "Unknown CourseStatus: '$value', falling back to MANUAL")
            CourseStatus.MANUAL
        }
}
