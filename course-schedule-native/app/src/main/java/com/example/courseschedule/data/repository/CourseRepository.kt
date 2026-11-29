package com.example.courseschedule.data.repository

import androidx.room.withTransaction
import com.example.courseschedule.data.local.CourseDatabase
import com.example.courseschedule.data.local.CourseEntity
import com.example.courseschedule.data.local.CourseStatus

class CourseRepository(
    private val database: CourseDatabase,
    private val onCoursesChanged: suspend () -> Unit = {}
) {
    private val dao = database.courseDao()

    fun observeAll(semesterId: Long) = dao.observeAll(semesterId)

    fun observeCoursesForDay(
        semesterId: Long,
        week: Int,
        weekday: Int
    ) = dao.observeCoursesForDay(semesterId, week, weekday)

    fun observeCoursesForWeek(semesterId: Long, week: Int) =
        dao.observeCoursesForWeek(semesterId, week)

    suspend fun getById(id: Long): CourseEntity? = dao.getById(id)

    /**
     * Persists a course after validating its invariants. Throws
     * [IllegalArgumentException] when the course is internally inconsistent so
     * callers (ViewModels) can surface a user-facing error.
     */
    suspend fun save(course: CourseEntity): Long {
        validateCourse(course)
        val id = if (course.id == 0L) {
            dao.insert(course)
        } else {
            dao.update(course)
            course.id
        }
        onCoursesChanged()
        return id
    }

    suspend fun delete(id: Long) {
        dao.deleteById(id)
        onCoursesChanged()
    }

    suspend fun deleteAll(semesterId: Long) {
        dao.deleteAll(semesterId)
        onCoursesChanged()
    }

    /**
     * Replaces all imported courses for a semester.
     */
    suspend fun replaceImportedCourses(semesterId: Long, courses: List<CourseEntity>) {
        database.withTransaction {
            dao.deleteImportedCourses(semesterId)
            dao.insertAll(
                courses.map {
                    it.copy(
                        id = 0,
                        status = CourseStatus.IMPORTED,
                        semesterId = semesterId
                    )
                }
            )
        }
        onCoursesChanged()
    }

    private fun validateCourse(course: CourseEntity) {
        require(course.startWeek <= course.endWeek) {
            "开始周不能大于结束周"
        }
        require(course.weekday in 1..7) {
            "星期必须在 1 到 7 之间"
        }
        require(course.startSection <= course.endSection) {
            "开始节次不能大于结束节次"
        }
    }
}
