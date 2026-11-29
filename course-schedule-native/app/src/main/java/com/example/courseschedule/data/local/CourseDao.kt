package com.example.courseschedule.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Query(
        """
        SELECT * FROM courses
        WHERE semesterId = :semesterId
        ORDER BY weekday, startSection, name
        """
    )
    fun observeAll(semesterId: Long): Flow<List<CourseEntity>>

    @Query(
        "SELECT * FROM courses WHERE semesterId = :semesterId " +
            "ORDER BY weekday, startSection, name"
    )
    suspend fun getAll(semesterId: Long): List<CourseEntity>

    @Query(
        """
        SELECT * FROM courses
        WHERE semesterId = :semesterId
          AND weekday = :weekday
          AND :week BETWEEN startWeek AND endWeek
          AND (
            weekType = 'ALL'
            OR (weekType = 'SINGLE' AND (:week % 2) = 1)
            OR (weekType = 'DOUBLE' AND (:week % 2) = 0)
          )
        ORDER BY startSection, endSection, name
        """
    )
    fun observeCoursesForDay(
        semesterId: Long,
        week: Int,
        weekday: Int
    ): Flow<List<CourseEntity>>

    @Query(
        """
        SELECT * FROM courses
        WHERE semesterId = :semesterId
          AND :week BETWEEN startWeek AND endWeek
          AND (
            weekType = 'ALL'
            OR (weekType = 'SINGLE' AND (:week % 2) = 1)
            OR (weekType = 'DOUBLE' AND (:week % 2) = 0)
          )
        ORDER BY weekday, startSection, endSection, name
        """
    )
    fun observeCoursesForWeek(semesterId: Long, week: Int): Flow<List<CourseEntity>>

    @Query(
        """
        SELECT * FROM courses
        WHERE semesterId = :semesterId
          AND weekday = :weekday
          AND :week BETWEEN startWeek AND endWeek
          AND (
            weekType = 'ALL'
            OR (weekType = 'SINGLE' AND (:week % 2) = 1)
            OR (weekType = 'DOUBLE' AND (:week % 2) = 0)
          )
        ORDER BY startSection, endSection, name
        """
    )
    suspend fun getCoursesForDay(
        semesterId: Long,
        week: Int,
        weekday: Int
    ): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CourseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(course: CourseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(courses: List<CourseEntity>)

    @Update
    suspend fun update(course: CourseEntity)

    @Delete
    suspend fun delete(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM courses WHERE semesterId = :semesterId")
    suspend fun deleteAll(semesterId: Long)

    @Query(
        "DELETE FROM courses WHERE semesterId = :semesterId AND status = 'IMPORTED'"
    )
    suspend fun deleteImportedCourses(semesterId: Long)
}
