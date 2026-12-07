package ru.izidz.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val colorHex: String = "#6750A4"
)

@Entity(
    tableName = "base_schedule",
    foreignKeys = [ForeignKey(
        entity = SubjectEntity::class,
        parentColumns = ["id"], childColumns = ["subjectId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("dayOfWeek"), Index("subjectId")]
)
data class BaseScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dayOfWeek: Int,
    val position: Int,
    val subjectId: Int?,
    val timeStart: String,
    val timeEnd: String
)

@Entity(
    tableName = "daily_schedule",
    foreignKeys = [ForeignKey(
        entity = SubjectEntity::class,
        parentColumns = ["id"], childColumns = ["subjectId"],
        onDelete = ForeignKey.SET_NULL
    )],
    indices = [Index("date"), Index("subjectId")]
)
data class DailyScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val position: Int,
    val subjectId: Int?,
    val timeStart: String,
    val timeEnd: String
)

@Entity(
    tableName = "homework",
    foreignKeys = [ForeignKey(
        entity = SubjectEntity::class,
        parentColumns = ["id"], childColumns = ["subjectId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["date", "subjectId"], unique = true)]
)
data class HomeworkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val subjectId: Int,
    val text: String,
    val comment: String = ""
)

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val text: String,
    val orderIndex: Int
)

@Entity(tableName = "daily_schedule_state")
data class DailyScheduleStateEntity(
    @PrimaryKey val date: String,
    val isOverridden: Boolean = true
)
