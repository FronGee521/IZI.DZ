package ru.izidz.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SubjectEntity::class,
        BaseScheduleEntity::class,
        DailyScheduleEntity::class,
        HomeworkEntity::class,
        PresetEntity::class,
        DailyScheduleStateEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    companion object {
        /** Adds an explicit marker so an intentionally empty day is distinguishable from no override. */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `daily_schedule_state` (
                        `date` TEXT NOT NULL,
                        `isOverridden` INTEGER NOT NULL,
                        PRIMARY KEY(`date`)
                    )""".trimIndent()
                )
                // Version 1 materialized the weekly template into daily_schedule on first open.
                // Mark every existing date as an override so migration cannot silently replace
                // a user's saved daily order/subject changes with the weekly template.
                db.execSQL(
                    "INSERT OR IGNORE INTO `daily_schedule_state` (`date`, `isOverridden`) " +
                        "SELECT DISTINCT `date`, 1 FROM `daily_schedule`"
                )
            }
        }
    }

    abstract fun appDao(): AppDao

    /** Seeds only the subject catalogue and useful text shortcuts, never a fake timetable. */
    class InitialDataCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            val subjects = listOf(
                "Математика" to "#6750A4",
                "Русский язык" to "#006B5E",
                "Литература" to "#8C4A60",
                "История" to "#805600",
                "Английский язык" to "#405D9B",
                "Биология" to "#386A20",
                "Физика" to "#006493",
                "География" to "#7B5800",
                "Информатика" to "#6650A4"
            )
            subjects.forEachIndexed { index, (name, color) ->
                db.execSQL(
                    "INSERT INTO subjects(id, name, colorHex) VALUES (?, ?, ?)",
                    arrayOf(index + 1, name, color)
                )
            }
            listOf("Не задано", "Выучить стих", "Стр. 45 № 12").forEachIndexed { index, text ->
                db.execSQL(
                    "INSERT INTO presets(text, orderIndex) VALUES (?, ?)",
                    arrayOf(text, index)
                )
            }
        }
    }
}
