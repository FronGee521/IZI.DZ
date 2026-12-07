package ru.izidz.app.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.izidz.app.data.preferences.AppPreferences
import ru.izidz.app.data.preferences.UserPreferences
import ru.izidz.app.data.repository.ScheduleRepository
import ru.izidz.app.domain.BaseLessonUi
import ru.izidz.app.domain.HomeworkUi
import ru.izidz.app.domain.LessonUi
import ru.izidz.app.domain.PresetUi
import ru.izidz.app.domain.SubjectUi
import ru.izidz.app.worker.DailyReminderWorker
import ru.izidz.app.worker.WorkScheduler
import java.time.LocalDate

 data class MainUiState(
    val date: LocalDate = LocalDate.now(),
    val lessons: List<LessonUi> = emptyList(),
    val subjects: List<SubjectUi> = emptyList(),
    val homework: List<HomeworkUi> = emptyList(),
    val presets: List<PresetUi> = emptyList(),
    val baseSchedule: List<BaseLessonUi> = emptyList(),
    val preferences: AppPreferences = AppPreferences(),
    val errorMessage: String? = null,
    val isReady: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val repository: ScheduleRepository,
    private val userPreferences: UserPreferences,
    @ApplicationContext private val appContext: Context
) : ViewModel() {
    private val currentDate = MutableStateFlow(LocalDate.now())
    private val errorMessage = MutableStateFlow<String?>(null)
    private val homeworkWriteMutex = Mutex()
    private val homeworkJobs = mutableMapOf<Pair<LocalDate, Int>, Job>()
    private val baseScheduleMutex = Mutex()

    private data class CoreState(
        val date: LocalDate,
        val lessons: List<LessonUi>,
        val subjects: List<SubjectUi>,
        val homework: List<HomeworkUi>,
        val presets: List<PresetUi>,
        val base: List<BaseLessonUi>
    )

    private val coreState = currentDate.flatMapLatest { date ->
        combine(
            repository.observeLessons(date),
            repository.observeSubjects(),
            repository.observeHomework(date),
            repository.observePresets(),
            repository.observeBaseSchedule()
        ) { lessons, subjects, homework, presets, base ->
            CoreState(date, lessons, subjects, homework, presets, base)
        }
    }

    val uiState = combine(coreState, userPreferences.flow, errorMessage) { core, prefs, error ->
        MainUiState(
            date = core.date,
            lessons = core.lessons,
            subjects = core.subjects,
            homework = core.homework,
            presets = core.presets,
            baseSchedule = core.base,
            preferences = prefs,
            errorMessage = error,
            isReady = true
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())

    init {
        WorkScheduler.scheduleCacheCleanup(appContext)
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                refreshCurrentDate()
            }
        }
    }

    /** Called whenever the app returns to foreground so the dashboard crosses midnight correctly. */
    fun refreshCurrentDate() {
        val now = LocalDate.now()
        if (currentDate.value != now) currentDate.value = now
    }

    fun clearError() {
        errorMessage.value = null
    }

    fun saveDaily(date: LocalDate, lessons: List<LessonUi>, onComplete: (Boolean) -> Unit) {
        viewModelScope.launch {
            try {
                repository.saveDaily(date, lessons)
                onComplete(true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage.value = error.message ?: "Не удалось сохранить расписание"
                onComplete(false)
            }
        }
    }

    /** Debounced autosave. The editor keeps its own draft and explicitly flushes before share/copy. */
    fun saveHomework(date: LocalDate, subjectId: Int, text: String, comment: String) {
        val key = date to subjectId
        homeworkJobs[key]?.cancel()
        homeworkJobs[key] = viewModelScope.launch {
            val thisJob = currentCoroutineContext().job
            try {
                delay(HOMEWORK_SAVE_DEBOUNCE_MS)
                homeworkWriteMutex.withLock {
                    repository.saveHomework(date, subjectId, text, comment)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage.value = error.message ?: "Не удалось сохранить ДЗ"
            } finally {
                if (homeworkJobs[key] === thisJob) homeworkJobs.remove(key)
            }
        }
    }

    /** Cancels pending per-field writes and commits the exact visible draft in one transaction. */
    fun flushHomework(date: LocalDate, values: List<HomeworkUi>, onComplete: (Boolean) -> Unit) {
        homeworkJobs.values.forEach { it.cancel() }
        homeworkJobs.clear()
        viewModelScope.launch {
            try {
                homeworkWriteMutex.withLock { repository.saveHomeworkBatch(date, values) }
                onComplete(true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage.value = error.message ?: "Не удалось сохранить домашнее задание"
                onComplete(false)
            }
        }
    }

    fun addPreset(text: String) = launchSafely("Не удалось добавить пресет") {
        repository.addPreset(text)
    }

    fun updatePreset(id: Int, text: String) = launchSafely("Не удалось изменить пресет") {
        repository.updatePreset(id, text)
    }

    fun deletePreset(id: Int) = launchSafely("Не удалось удалить пресет") {
        repository.deletePreset(id)
    }

    fun setTheme(theme: String) = launchSafely("Не удалось сохранить тему") {
        userPreferences.setTheme(theme)
    }

    fun setReminder(enabled: Boolean, hour: Int, minute: Int) = launchSafely("Не удалось настроить напоминание") {
        require(hour in 0..23 && minute in 0..59) { "Некорректное время напоминания" }
        userPreferences.setReminder(enabled, hour, minute)
        DailyReminderWorker.cancel(appContext)
        if (enabled) DailyReminderWorker.scheduleNext(appContext, hour, minute)
    }

    fun saveSubject(id: Int?, name: String, colorHex: String) = launchSafely("Не удалось сохранить предмет") {
        val saved = repository.saveSubject(id, name, colorHex)
        if (!saved) error("Название уже занято или данные некорректны")
    }

    fun deleteSubject(id: Int) = launchSafely("Не удалось удалить предмет") {
        repository.deleteSubject(id)
    }

    fun addBaseLesson(day: Int, subjectId: Int?, start: String, end: String) =
        launchSafely("Не удалось добавить урок в шаблон") {
            baseScheduleMutex.withLock { repository.addBaseLesson(day, subjectId, start, end) }
        }

    fun saveBaseDay(day: Int, lessons: List<BaseLessonUi>) =
        launchSafely("Не удалось сохранить базовое расписание") {
            baseScheduleMutex.withLock { repository.replaceBaseDay(day, lessons) }
        }

    private fun launchSafely(fallback: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                errorMessage.value = error.message ?: fallback
            }
        }
    }

    companion object {
        private const val HOMEWORK_SAVE_DEBOUNCE_MS = 350L
    }
}
