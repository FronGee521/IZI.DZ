package ru.izidz.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import ru.izidz.app.domain.HomeworkUi
import ru.izidz.app.domain.LessonUi
import ru.izidz.app.domain.PresetUi
import java.time.LocalDate

private data class Draft(val text: String = "", val comment: String = "")

private const val MAX_HOMEWORK_CHARS = 1_500
private const val MAX_COMMENT_CHARS = 300

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeworkScreen(
    date: LocalDate,
    lessons: List<LessonUi>,
    homework: List<HomeworkUi>,
    presets: List<PresetUi>,
    onHomeworkChanged: (LocalDate, Int, String, String) -> Unit,
    onShare: (LocalDate, List<HomeworkUi>) -> Unit,
    onCopy: (LocalDate, List<HomeworkUi>) -> Unit,
    onBack: (LocalDate, List<HomeworkUi>) -> Unit
) {
    // Do not key drafts by the Room homework Flow: autosave emissions must never replace
    // the user's in-progress TextField value while they are typing.
    val drafts = remember(lessons) {
        mutableStateMapOf<Int, Draft>().apply {
            lessons.filter { it.subjectId != null }.forEach { lesson ->
                val id = requireNotNull(lesson.subjectId)
                val saved = homework.firstOrNull { it.subjectId == id }
                put(id, Draft(saved?.text.orEmpty(), saved?.comment.orEmpty()))
            }
        }
    }
    var activeSubject by remember(lessons) { mutableStateOf(lessons.firstOrNull { it.subjectId != null }?.subjectId) }

    fun snapshot(): List<HomeworkUi> = drafts.entries.map { (id, value) ->
        HomeworkUi(subjectId = id, text = value.text, comment = value.comment)
    }

    BackHandler { onBack(date, snapshot()) }

    fun updateDraft(id: Int, draft: Draft) {
        drafts[id] = draft
        onHomeworkChanged(date, id, draft.text, draft.comment)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Домашнее задание · ${date.dayOfMonth}.${date.monthValue.toString().padStart(2, '0')}") },
                navigationIcon = {
                    androidx.compose.material3.IconButton(onClick = { onBack(date, snapshot()) }) {
                        Text("‹", style = MaterialTheme.typography.headlineMedium)
                    }
                }
            )
        },
        bottomBar = {
            Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { onCopy(date, snapshot()) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                    Text("Копировать")
                }
                Button(onClick = { onShare(date, snapshot()) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Text("Поделиться")
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).padding(horizontal = 12.dp)) {
            val wide = maxWidth >= 650.dp
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LessonHomeworkList(
                        lessons = lessons,
                        drafts = drafts,
                        onFocus = { activeSubject = it },
                        onDraft = ::updateDraft,
                        modifier = Modifier.weight(0.7f)
                    )
                    PresetPanel(presets, activeSubject, drafts, ::updateDraft, Modifier.weight(0.3f))
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LessonHomeworkList(
                        lessons = lessons,
                        drafts = drafts,
                        onFocus = { activeSubject = it },
                        onDraft = ::updateDraft,
                        modifier = Modifier.weight(0.7f)
                    )
                    PresetPanel(presets, activeSubject, drafts, ::updateDraft, Modifier.weight(0.3f))
                }
            }
        }
    }
}

@Composable
private fun LessonHomeworkList(
    lessons: List<LessonUi>,
    drafts: Map<Int, Draft>,
    onFocus: (Int) -> Unit,
    onDraft: (Int, Draft) -> Unit,
    modifier: Modifier
) {
    val homeworkLessons = lessons.filter { it.subjectId != null }
    if (homeworkLessons.isEmpty()) {
        androidx.compose.foundation.layout.Box(modifier.fillMaxSize().padding(16.dp)) {
            Text("Сначала добавьте предметы и уроки в настройках расписания.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(homeworkLessons, key = { it.id }) { lesson ->
                val id = requireNotNull(lesson.subjectId)
                val draft = drafts[id] ?: Draft()
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(lesson.subjectName, style = MaterialTheme.typography.titleMedium)
                        Text("${lesson.timeStart}–${lesson.timeEnd}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(
                            value = draft.text,
                            onValueChange = { onDraft(id, draft.copy(text = it.take(MAX_HOMEWORK_CHARS))) },
                            modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus(id) },
                            label = { Text("Домашнее задание") },
                            placeholder = { Text("Что задали?") },
                            minLines = 2,
                            maxLines = 6
                        )
                        OutlinedTextField(
                            value = draft.comment,
                            onValueChange = { onDraft(id, draft.copy(comment = it.take(MAX_COMMENT_CHARS))) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text("Комментарий · необязательно") },
                            placeholder = { Text("Например, взять транспортир") },
                            minLines = 1,
                            maxLines = 3
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPanel(
    presets: List<PresetUi>,
    activeSubject: Int?,
    drafts: Map<Int, Draft>,
    onDraft: (Int, Draft) -> Unit,
    modifier: Modifier
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(10.dp)) {
            Text("Быстрый ввод", style = MaterialTheme.typography.titleSmall)
            Text(
                if (activeSubject == null) "Сначала выберите поле ДЗ" else "Нажмите, чтобы вставить текст",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                presets.forEach { preset ->
                    OutlinedButton(
                        onClick = {
                            val id = activeSubject
                            if (id != null) {
                                val old = drafts[id] ?: Draft()
                                val newText = if (old.text.isBlank()) preset.text else old.text + "\n" + preset.text
                                onDraft(id, old.copy(text = newText))
                            }
                        },
                        enabled = activeSubject != null,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(preset.text, maxLines = 3) }
                }
                if (presets.isEmpty()) {
                    Text("Добавьте свои пресеты в настройках.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
