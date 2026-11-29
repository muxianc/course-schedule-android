package com.example.courseschedule.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CourseEntity::class],
    version = 5,
    exportSchema = true
)
@TypeConverters(CourseConverters::class)
abstract class CourseDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao

    companion object {
        @Volatile
        private var instance: CourseDatabase? = null

        fun getInstance(context: Context): CourseDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CourseDatabase::class.java,
                    "course_schedule.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE courses ADD COLUMN colorIndex INTEGER NOT NULL DEFAULT -1"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE courses ADD COLUMN semesterId INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE courses ADD COLUMN originId INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        /**
         * v4 briefly added `originId` for the (since removed) temporary-reschedule
         * feature. v5 cleans up any data that feature created and rebuilds the
         * table without the column. minSdk 26 has no ALTER TABLE DROP COLUMN, so
         * the standard table-rebuild pattern is used.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove temporary-reschedule segments left by the removed feature.
                db.execSQL("DELETE FROM courses WHERE status = 'TEMP_RESCHEDULED'")

                // Defensive merge: fold any course that was split into segments
                // (shared non-zero originId) back into a single record spanning
                // the full week range before the column disappears.
                db.execSQL(
                    """
                    UPDATE courses
                    SET startWeek = (
                            SELECT MIN(c2.startWeek) FROM courses c2
                            WHERE c2.originId = courses.originId
                        ),
                        endWeek = (
                            SELECT MAX(c2.endWeek) FROM courses c2
                            WHERE c2.originId = courses.originId
                        )
                    WHERE originId IN (
                        SELECT DISTINCT originId FROM courses WHERE originId != 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM courses
                    WHERE originId != 0
                      AND id NOT IN (
                        SELECT MIN(id) FROM courses WHERE originId != 0 GROUP BY originId
                      )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `courses_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `teacher` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `weekday` INTEGER NOT NULL,
                        `startSection` INTEGER NOT NULL,
                        `endSection` INTEGER NOT NULL,
                        `startWeek` INTEGER NOT NULL,
                        `endWeek` INTEGER NOT NULL,
                        `weekType` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `rawText` TEXT NOT NULL,
                        `colorIndex` INTEGER NOT NULL DEFAULT -1,
                        `semesterId` INTEGER NOT NULL DEFAULT 1
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `courses_new` (
                        `id`, `name`, `teacher`, `location`, `weekday`, `startSection`,
                        `endSection`, `startWeek`, `endWeek`, `weekType`, `status`,
                        `rawText`, `colorIndex`, `semesterId`
                    )
                    SELECT `id`, `name`, `teacher`, `location`, `weekday`, `startSection`,
                           `endSection`, `startWeek`, `endWeek`, `weekType`, `status`,
                           `rawText`, `colorIndex`, `semesterId`
                    FROM `courses`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `courses`")
                db.execSQL("ALTER TABLE `courses_new` RENAME TO `courses`")
            }
        }
    }
}
