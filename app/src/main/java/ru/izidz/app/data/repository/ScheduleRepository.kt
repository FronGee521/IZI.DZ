package ru.izidz.app.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import ru.izidz.app.data.local.AppDao
import ru.izidz.app.data.local.AppDatabase
import ru.izidz.app.data.local.BaseScheduleEntity
import ru.izidz.app.data.local.DailyScheduleEntity
import ru.izidz.app.data.local.DailyScheduleStateEntity
import ru.izidz.app.data.local.HomeworkEntity
import ru.izidz.app.data.local.PresetEntity
import ru.izidz.app.data.local.SubjectEntity
import ru.izidz.app.domain.BaseLessonUi
import ru.izidz.app.domain.HomeworkUi
import ru.izidz.app.domain.LessonUi
import ru.izidz.app.domain.PresetUi
import ru.izidz.app.domain.SubjectUi
import ru.izidz.app.domain.ScheduleValidation
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScheduleRepository @Inject constructor(
    private val database: AppDatabase,
    private val dao: AppDao
) {
    fun observeSubjects(): Flow<List<SubjectUi>> = dao.observeSubjects().map { rows ->
        rows.map { SubjectUi(it.id, it.name, it.colorHex) }
    }

    /**
     * A day without an override always reflects its weekly template. This is important
     * when the user creates the weekly template after opening the app for the first time.
     * An explicit empty override is still respected (for example, when all lessons were
     * intentionally deleted for one date).
     */
    fun observeLessons(date: LocalDate): Flow<List<LessonUi>> {
        val dateKey = date.toString()
        return combine(
            dao.observeDailyWithSubjects(dateKey),
            dao.observeBaseWithSubjects(),
            dao.observeDailyState(dateKey)
        ) { dailyRows, baseRows, dailyState ->
            val source = if (dailyState?.isOverridden == true) {
                dailyRows.map { row ->
                    LessonUi(
                        id = row.lesson.id,
                        subjectId = row.lesson.subjectId,
                        subjectName = row.subject?.name ?: "Окно",
                        colorHex = row.subject?.colorHex ?: WINDOW_COLOR,
                        timeStart = row.lesson.timeStart,
                        timeEnd = row.lesson.timeEnd
                    )
                }
            } else {
                baseRows.asSequence()
                    .filter { it.lesson.dayOfWeek == date.dayOfWeek.value }
                    .sortedBy { it.lesson.position }
                    .map { row ->
                        LessonUi(
                            id = row.lesson.id,
                            subjectId = row.lesson.subjectId,
                            subjectName = row.subject?.name ?: "Окно",
                            colorHex = row.subject?.colorHex ?: WINDOW_COLOR,
                            timeStart = row.lesson.timeStart,
                            timeEnd = row.lesson.timeEnd
                        )
                    }.toList()
            }
            source
        }
    }

    suspend fun saveDaily(date: LocalDate, lessons: List<LessonUi>) {
        require(ScheduleValidation.hasNoOverlaps(lessons.map { ScheduleValidation.TimeSlot(it.timeStart, it.timeEnd) })) {
            "Проверьте время: уроки не должны пересекаться, а конец должен быть позже начала"
        }
        val key = date.toString()
        database.withTransaction {
            dao.deleteDaily(key)
            if (lessons.isNotEmpty()) {
                dao.insertDaily(lessons.mapIndexed { index, lesson ->
                    DailyScheduleEntity(
                        date = key,
                        position = index,
                        subjectId = lesson.subjectId,
                        timeStart = lesson.timeStart,
                        timeEnd = lesson.timeEnd
                    )
                })
            }
            // Marker is written even for an empty list: empty means intentionally no lessons.
            dao.setDailyOverride(DailyScheduleStateEntity(key))
        }
    }

    fun observeHomework(date: LocalDate): Flow<List<HomeworkUi>> =
        dao.observeHomework(date.toString()).map { rows ->
            rows.map { HomeworkUi(it.subjectId, it.text, it.comment) }
        }

    suspend fun saveHomework(date: LocalDate, subjectId: Int, text: String, comment: String) {
        val key = date.toString()
        if (text.isBlank() && comment.isBlank()) {
            dao.deleteHomework(key, subjectId)
        } else {
            dao.insertHomework(
                HomeworkEntity(date = key, subjectId = subjectId, text = text, comment = comment)
            )
        }
    }

    suspend fun saveHomeworkBatch(date: LocalDate, values: List<HomeworkUi>) {
        val uniqueValues = values.distinctBy { it.subjectId }
        require(uniqueValues.size == values.size) { "В черновике обнаружены повторяющиеся предметы" }
        database.withTransaction {
            // Treat the UI snapshot as the authoritative set for this date. This prevents
            // homework belonging to a lesson removed from today's schedule from resurfacing.
            dao.deleteHomeworkForDate(date.toString())
            uniqueValues
                .filterNot { it.text.isBlank() && it.comment.isBlank() }
                .forEach { value ->
                    dao.insertHomework(
                        HomeworkEntity(
                            date = date.toString(),
                            subjectId = value.subjectId,
                            text = value.text,
                            comment = value.comment
                        )
                    )
                }
        }
    }

    fun observePresets(): Flow<List<PresetUi>> = dao.observePresets().map { rows ->
        rows.map { PresetUi(it.id, it.text, it.orderIndex) }
    }

    suspend fun addPreset(text: String) {
        val value = text.trim().take(MAX_PRESET_LENGTH)
        if (value.isNotEmpty()) {
            database.withTransaction {
                dao.insertPreset(PresetEntity(text = value, orderIndex = (dao.maxPresetOrder() ?: -1) + 1))
            }
        }
    }

    suspend fun updatePreset(id: Int, text: String) {
        val value = text.trim().take(MAX_PRESET_LENGTH)
        if (value.isNotEmpty()) {
            database.withTransaction {
                val current = dao.getPreset(id) ?: return@withTransaction
                dao.updatePreset(current.copy(text = value))
            }
        }
    }

    suspend fun deletePreset(id: Int) = database.withTransaction { dao.deletePreset(id) }

    fun observeBaseSchedule(): Flow<List<BaseLessonUi>> = dao.observeBaseWithSubjects().map { rows ->
        rows.map { row ->
            BaseLessonUi(
                id = row.lesson.id,
                dayOfWeek = row.lesson.dayOfWeek,
                position = row.lesson.position,
                subjectId = row.lesson.subjectId,
                subjectName = row.subject?.name ?: "Окно",
                colorHex = row.subject?.colorHex ?: WINDOW_COLOR,
                timeStart = row.lesson.timeStart,
                timeEnd = row.lesson.timeEnd
            )
        }
    }

    suspend fun addBaseLesson(day: Int, subjectId: Int?, start: String, end: String) {
        require(day in 1..6) { "День недели должен быть от 1 до 6" }
        require(ScheduleValidation.isValidTimeRange(start, end)) { "Укажите корректное время урока" }
        database.withTransaction {
            val old = dao.getBaseForDay(day)
            val allSlots = old.map { ScheduleValidation.TimeSlot(it.lesson.timeStart, it.lesson.timeEnd) } +
                ScheduleValidation.TimeSlot(start, end)
            require(ScheduleValidation.hasNoOverlaps(allSlots)) { "Время урока пересекается с другим уроком" }
            val index = old.size
            dao.insertBase(
                listOf(
                    BaseScheduleEntity(
                        dayOfWeek = day,
                        position = index,
                        subjectId = subjectId,
                        timeStart = start,
                        timeEnd = end
                    )
                )
            )
        }
    }

    suspend fun replaceBaseDay(day: Int, lessons: List<BaseLessonUi>) {
        require(day in 1..6) { "День недели должен быть от 1 до 6" }
        require(ScheduleValidation.hasNoOverlaps(lessons.map { ScheduleValidation.TimeSlot(it.timeStart, it.timeEnd) })) {
            "Проверьте время: уроки не должны пересекаться, а конец должен быть позже начала"
        }
        database.withTransaction {
            dao.deleteBaseForDay(day)
            if (lessons.isNotEmpty()) {
                dao.insertBase(
                    lessons.mapIndexed { index, lesson ->
                        BaseScheduleEntity(
                            dayOfWeek = day,
                            position = index,
                            subjectId = lesson.subjectId,
                            timeStart = lesson.timeStart,
                            timeEnd = lesson.timeEnd
                        )
                    }
                )
            }
        }
    }

    suspend fun saveSubject(id: Int?, name: String, colorHex: String): Boolean {
        val cleanName = name.trim().take(MAX_SUBJECT_NAME_LENGTH)
        if (cleanName.isEmpty() || !COLOR_REGEX.matches(colorHex)) return false
        return database.withTransaction {
            val normalizedId = id ?: 0
            val duplicateName = dao.getSubjects().any { subject ->
                subject.id != normalizedId && subject.name.equals(cleanName, ignoreCase = true)
            }
            if (duplicateName) return@withTransaction false
            if (id == null) {
                dao.insertSubject(SubjectEntity(name = cleanName, colorHex = colorHex))
                true
            } else {
                dao.updateSubject(SubjectEntity(id = id, name = cleanName, colorHex = colorHex)) > 0
            }
        }
    }

    suspend fun deleteSubject(id: Int) = database.withTransaction { dao.deleteSubject(id) }

    companion object {
        const val WINDOW_COLOR = "#8A8993"
        const val MAX_PRESET_LENGTH = 120
        const val MAX_SUBJECT_NAME_LENGTH = 40
        private val COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

        fun isValidTimeRange(start: String, end: String): Boolean =
            ScheduleValidation.isValidTimeRange(start, end)
    }
}
