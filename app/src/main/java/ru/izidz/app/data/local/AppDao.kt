package ru.izidz.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    fun observeSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE")
    suspend fun getSubjects(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSubject(item: SubjectEntity): Long

    @Update
    suspend fun updateSubject(item: SubjectEntity): Int

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubject(id: Int)

    @Query("SELECT * FROM daily_schedule_state WHERE date = :date LIMIT 1")
    fun observeDailyState(date: String): Flow<DailyScheduleStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setDailyOverride(state: DailyScheduleStateEntity)

    @Transaction
    @Query("SELECT * FROM daily_schedule WHERE date = :date ORDER BY position")
    fun observeDailyWithSubjects(date: String): Flow<List<DailyWithSubject>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDaily(items: List<DailyScheduleEntity>)

    @Query("DELETE FROM daily_schedule WHERE date = :date")
    suspend fun deleteDaily(date: String)

    @Transaction
    @Query("SELECT * FROM base_schedule ORDER BY dayOfWeek, position")
    fun observeBaseWithSubjects(): Flow<List<BaseWithSubject>>

    @Transaction
    @Query("SELECT * FROM base_schedule WHERE dayOfWeek = :day ORDER BY position")
    suspend fun getBaseForDay(day: Int): List<BaseWithSubject>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBase(items: List<BaseScheduleEntity>)

    @Query("DELETE FROM base_schedule WHERE dayOfWeek = :day")
    suspend fun deleteBaseForDay(day: Int)

    @Query("SELECT * FROM homework WHERE date = :date ORDER BY subjectId")
    fun observeHomework(date: String): Flow<List<HomeworkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(item: HomeworkEntity)

    @Query("DELETE FROM homework WHERE date = :date AND subjectId = :subjectId")
    suspend fun deleteHomework(date: String, subjectId: Int)

    @Query("DELETE FROM homework WHERE date = :date")
    suspend fun deleteHomeworkForDate(date: String)

    @Query("SELECT * FROM presets ORDER BY orderIndex, id")
    fun observePresets(): Flow<List<PresetEntity>>

    @Query("SELECT * FROM presets WHERE id = :id LIMIT 1")
    suspend fun getPreset(id: Int): PresetEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(item: PresetEntity)

    @Update
    suspend fun updatePreset(item: PresetEntity): Int

    @Query("DELETE FROM presets WHERE id = :id")
    suspend fun deletePreset(id: Int)

    @Query("SELECT MAX(orderIndex) FROM presets")
    suspend fun maxPresetOrder(): Int?

}
