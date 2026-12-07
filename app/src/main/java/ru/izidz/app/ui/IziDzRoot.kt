package ru.izidz.app.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.izidz.app.domain.HomeworkUi
import ru.izidz.app.domain.LessonUi
import ru.izidz.app.ui.screens.EditScheduleScreen
import ru.izidz.app.ui.screens.HomeScreen
import ru.izidz.app.ui.screens.HomeworkScreen
import ru.izidz.app.ui.screens.SettingsScreen
import ru.izidz.app.ui.share.ScheduleShareCard
import ru.izidz.app.ui.share.ShareLesson
import ru.izidz.app.ui.share.createShareFile
import ru.izidz.app.ui.share.formatHomeworkMessage
import ru.izidz.app.ui.share.renderShareCardBitmap
import ru.izidz.app.ui.share.shareImageAndText
import ru.izidz.app.ui.share.shareText
import ru.izidz.app.ui.theme.IziDzTheme

private enum class Route { TODAY, EDIT, HOMEWORK, SETTINGS }
private enum class PreviewMode { TEXT, PHOTO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IziDzRoot(viewModel: MainViewModel, activity: Activity) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var route by remember { mutableStateOf(Route.TODAY) }
    var showPreview by remember { mutableStateOf(false) }
    var previewMode by remember { mutableStateOf(PreviewMode.TEXT) }
    var previewDate by remember { mutableStateOf(state.date) }
    var previewLessons by remember { mutableStateOf<List<LessonUi>>(emptyList()) }
    var previewHomework by remember { mutableStateOf<List<HomeworkUi>>(emptyList()) }
    var editDate by remember { mutableStateOf(state.date) }
    var editLessons by remember { mutableStateOf<List<LessonUi>>(emptyList()) }
    var homeworkDate by remember { mutableStateOf(state.date) }
    var homeworkLessons by remember { mutableStateOf<List<LessonUi>>(emptyList()) }
    var homeworkAtEntry by remember { mutableStateOf<List<HomeworkUi>>(emptyList()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refreshCurrentDate()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.refreshCurrentDate()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearError()
        }
    }

    // HOMEWORK owns its BackHandler so it can flush the exact visible draft before leaving.
    BackHandler(enabled = showPreview || route == Route.EDIT || route == Route.SETTINGS) {
        if (showPreview) showPreview = false
        else route = Route.TODAY
    }

    IziDzTheme(state.preferences.theme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!state.isReady) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                when (route) {
                    Route.TODAY -> HomeScreen(
                        date = state.date,
                        lessons = state.lessons,
                        onEdit = {
                            editDate = state.date
                            editLessons = state.lessons.toList()
                            route = Route.EDIT
                        },
                        onSettings = { route = Route.SETTINGS },
                        onHomework = {
                            homeworkDate = state.date
                            homeworkLessons = state.lessons.toList()
                            homeworkAtEntry = state.homework.toList()
                            route = Route.HOMEWORK
                        }
                    )
                    Route.EDIT -> EditScheduleScreen(
                        original = editLessons,
                        subjects = state.subjects,
                        onSave = { lessons ->
                            viewModel.saveDaily(editDate, lessons) { saved -> if (saved) route = Route.TODAY }
                        },
                        onCancel = { route = Route.TODAY }
                    )
                    Route.HOMEWORK -> HomeworkScreen(
                        date = homeworkDate,
                        lessons = homeworkLessons,
                        homework = homeworkAtEntry,
                        presets = state.presets,
                        onHomeworkChanged = viewModel::saveHomework,
                        onShare = { date, snapshot ->
                            viewModel.flushHomework(date, snapshot) { saved ->
                                if (saved) {
                                    previewDate = date
                                    previewLessons = homeworkLessons
                                    previewHomework = snapshot
                                    previewMode = PreviewMode.TEXT
                                    showPreview = true
                                }
                            }
                        },
                        onCopy = { date, snapshot ->
                            viewModel.flushHomework(date, snapshot) { saved ->
                                if (saved) {
                                    val message = buildMessage(homeworkLessons, snapshot, date)
                                    copyText(context, message)
                                    Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onBack = { date, snapshot ->
                            viewModel.flushHomework(date, snapshot) { saved -> if (saved) route = Route.TODAY }
                        }
                    )
                    Route.SETTINGS -> SettingsScreen(
                        preferences = state.preferences,
                        presets = state.presets,
                        baseSchedule = state.baseSchedule,
                        subjects = state.subjects,
                        onTheme = viewModel::setTheme,
                        onReminder = viewModel::setReminder,
                        onAddPreset = viewModel::addPreset,
                        onUpdatePreset = viewModel::updatePreset,
                        onDeletePreset = viewModel::deletePreset,
                        onSaveSubject = viewModel::saveSubject,
                        onDeleteSubject = viewModel::deleteSubject,
                        onAddBase = viewModel::addBaseLesson,
                        onSaveBaseDay = viewModel::saveBaseDay,
                        onBack = { route = Route.TODAY }
                    )
                }
            }

            if (showPreview) {
                val shareLessons = makeShareLessons(previewLessons, previewHomework)
                val message = formatHomeworkMessage(previewDate, shareLessons)
                ModalBottomSheet(onDismissRequest = { showPreview = false }) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .padding(bottom = 24.dp)
                    ) {
                        Text("Предпросмотр", style = MaterialTheme.typography.titleLarge)
                        SingleChoiceSegmentedButtonRow(
                            Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp)
                        ) {
                            SegmentedButton(
                                selected = previewMode == PreviewMode.TEXT,
                                onClick = { previewMode = PreviewMode.TEXT },
                                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                            ) { Text("Текст") }
                            SegmentedButton(
                                selected = previewMode == PreviewMode.PHOTO,
                                onClick = { previewMode = PreviewMode.PHOTO },
                                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                            ) { Text("Фото") }
                        }
                        if (previewMode == PreviewMode.TEXT) {
                            Text(
                                message,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState()),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            Column(
                                Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                ScheduleShareCard(
                                    date = previewDate,
                                    lessons = shareLessons,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        Button(
                            onClick = {
                                showPreview = false
                                if (previewMode == PreviewMode.TEXT) {
                                    val result = runCatching { shareText(context, message) }
                                    if (result.isFailure) {
                                        copyText(context, message)
                                        Toast.makeText(context, "Не удалось открыть меню отправки. Текст скопирован.", Toast.LENGTH_LONG).show()
                                    }
                                } else {
                                    scope.launch {
                                        copyText(context, message)
                                        try {
                                            val bitmap = renderShareCardBitmap(activity, previewDate, shareLessons)
                                            val file = try {
                                                withContext(Dispatchers.IO) { createShareFile(context, bitmap) }
                                            } finally {
                                                bitmap.recycle()
                                            }
                                            shareImageAndText(context, file, message)
                                            Toast.makeText(
                                                context,
                                                "Текст также скопирован — его можно вставить, если мессенджер не добавит его сам.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (error: Exception) {
                                            Toast.makeText(
                                                context,
                                                "Не удалось подготовить фото. Открываю отправку текста.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                            val fallback = runCatching { shareText(context, message) }
                                            if (fallback.isFailure) {
                                                Toast.makeText(context, "Меню отправки недоступно. Текст остался в буфере обмена.", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
                        ) { Text("Поделиться") }
                        TextButton(
                            onClick = {
                                copyText(context, message)
                                Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Скопировать текст") }
                    }
                }
            }
        }
    }
}

private fun makeShareLessons(
    lessons: List<LessonUi>,
    homework: List<HomeworkUi>
): List<ShareLesson> = lessons.map { lesson ->
    val saved = lesson.subjectId?.let { id -> homework.firstOrNull { it.subjectId == id } }
    val isWindow = lesson.subjectId == null
    ShareLesson(
        subject = lesson.subjectName,
        start = lesson.timeStart,
        end = lesson.timeEnd,
        homework = if (isWindow) "" else saved?.text.orEmpty(),
        comment = if (isWindow) "" else saved?.comment.orEmpty(),
        colorHex = lesson.colorHex,
        isWindow = isWindow
    )
}

private fun buildMessage(
    lessons: List<LessonUi>,
    homework: List<HomeworkUi>,
    date: java.time.LocalDate
): String = formatHomeworkMessage(date, makeShareLessons(lessons, homework))

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Домашнее задание", text))
}
