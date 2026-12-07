package ru.izidz.app.ui.screens

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import ru.izidz.app.domain.LessonUi
import ru.izidz.app.domain.SubjectUi
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditScheduleScreen(
    original: List<LessonUi>,
    subjects: List<SubjectUi>,
    onSave: (List<LessonUi>) -> Unit,
    onCancel: () -> Unit
) {
    val lessons = remember(original) { mutableStateListOf<LessonUi>().apply { addAll(original) } }
    var nextTemporaryId by remember(original) { mutableIntStateOf(-1) }
    var addDialog by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<LessonUi?>(null) }
    var expandedLessonId by remember { mutableIntStateOf(Int.MIN_VALUE) }

    Scaffold(topBar = { TopAppBar(title = { Text("Уроки на сегодня") }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(lessons, key = { _, item -> item.id }) { index, lesson ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.DragHandle,
                            contentDescription = "Перетащить для изменения порядка",
                            modifier = Modifier.size(28.dp).pointerInput(lesson.id, lessons.size) {
                                var dragY = 0f
                                var currentIndex = index
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        dragY = 0f
                                        currentIndex = lessons.indexOfFirst { it.id == lesson.id }
                                    },
                                    onDragEnd = { dragY = 0f },
                                    onDragCancel = { dragY = 0f },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragY += amount.y
                                        val threshold = 66.dp.toPx()
                                        if (dragY > threshold && currentIndex in 0 until lessons.lastIndex) {
                                            val moved = lessons.removeAt(currentIndex)
                                            currentIndex += 1
                                            lessons.add(currentIndex, moved)
                                            dragY = 0f
                                        } else if (dragY < -threshold && currentIndex > 0) {
                                            val moved = lessons.removeAt(currentIndex)
                                            currentIndex -= 1
                                            lessons.add(currentIndex, moved)
                                            dragY = 0f
                                        }
                                    }
                                )
                            }
                        )
                        Column(Modifier.weight(1f)) {
                            Text(lesson.subjectName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${lesson.timeStart}–${lesson.timeEnd}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { expandedLessonId = lesson.id }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Действия с уроком")
                        }
                        DropdownMenu(
                            expanded = expandedLessonId == lesson.id,
                            onDismissRequest = { expandedLessonId = Int.MIN_VALUE }
                        ) {
                            DropdownMenuItem(text = { Text("Изменить урок") }, onClick = {
                                editingLesson = lesson
                                expandedLessonId = Int.MIN_VALUE
                            })
                            DropdownMenuItem(text = { Text("Окно") }, onClick = {
                                lessons[index] = lesson.copy(subjectId = null, subjectName = "Окно", colorHex = "#8A8993")
                                expandedLessonId = Int.MIN_VALUE
                            })
                            subjects.forEach { subject ->
                                DropdownMenuItem(text = { Text(subject.name) }, onClick = {
                                    lessons[index] = lesson.copy(
                                        subjectId = subject.id,
                                        subjectName = subject.name,
                                        colorHex = subject.colorHex
                                    )
                                    expandedLessonId = Int.MIN_VALUE
                                })
                            }
                            DropdownMenuItem(text = { Text("Удалить") }, onClick = {
                                lessons.removeAt(index)
                                expandedLessonId = Int.MIN_VALUE
                            })
                        }
                    }
                    androidx.compose.material3.HorizontalDivider()
                }
            }
            OutlinedButton(onClick = { addDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Добавить урок")
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Отмена") }
                Button(onClick = { onSave(lessons.toList()) }, modifier = Modifier.weight(1f)) { Text("Сохранить") }
            }
        }
    }

    if (addDialog) {
        LessonEditorDialog(
            title = "Добавить урок",
            subjects = subjects,
            initialSubjectId = subjects.firstOrNull()?.id,
            initialStart = defaultStart(lessons.size),
            initialEnd = defaultEnd(lessons.size),
            onDismiss = { addDialog = false },
            onSave = { subjectId, start, end ->
                val subject = subjects.firstOrNull { it.id == subjectId }
                lessons.add(
                    LessonUi(
                        id = nextTemporaryId--,
                        subjectId = subjectId,
                        subjectName = subject?.name ?: "Окно",
                        colorHex = subject?.colorHex ?: "#8A8993",
                        timeStart = start,
                        timeEnd = end
                    )
                )
                addDialog = false
            }
        )
    }
    editingLesson?.let { lesson ->
        LessonEditorDialog(
            title = "Изменить урок",
            subjects = subjects,
            initialSubjectId = lesson.subjectId,
            initialStart = lesson.timeStart,
            initialEnd = lesson.timeEnd,
            onDismiss = { editingLesson = null },
            onSave = { subjectId, start, end ->
                val subject = subjects.firstOrNull { it.id == subjectId }
                val index = lessons.indexOfFirst { it.id == lesson.id }
                if (index >= 0) {
                    lessons[index] = lesson.copy(
                        subjectId = subjectId,
                        subjectName = subject?.name ?: "Окно",
                        colorHex = subject?.colorHex ?: "#8A8993",
                        timeStart = start,
                        timeEnd = end
                    )
                }
                editingLesson = null
            }
        )
    }
}

@Composable
private fun LessonEditorDialog(
    title: String,
    subjects: List<SubjectUi>,
    initialSubjectId: Int?,
    initialStart: String,
    initialEnd: String,
    onDismiss: () -> Unit,
    onSave: (Int?, String, String) -> Unit
) {
    var selectedSubjectId by remember(initialSubjectId, subjects) { mutableStateOf(initialSubjectId) }
    var expanded by remember { mutableStateOf(false) }
    var start by remember(initialStart) { mutableStateOf(initialStart) }
    var end by remember(initialEnd) { mutableStateOf(initialEnd) }
    var error by remember { mutableStateOf<String?>(null) }
    val selectedName = subjects.firstOrNull { it.id == selectedSubjectId }?.name ?: "Окно"
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) { Text(selectedName) }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text("Окно") }, onClick = { selectedSubjectId = null; expanded = false })
                    subjects.forEach { subject ->
                        DropdownMenuItem(text = { Text(subject.name) }, onClick = { selectedSubjectId = subject.id; expanded = false })
                    }
                }
                OutlinedTextField(value = start, onValueChange = { start = it.take(5); error = null }, label = { Text("Начало · ЧЧ:ММ") }, singleLine = true)
                OutlinedTextField(value = end, onValueChange = { end = it.take(5); error = null }, label = { Text("Конец · ЧЧ:ММ") }, singleLine = true)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (validRange(start, end)) onSave(selectedSubjectId, start, end)
                else error = "Конец урока должен быть позже начала. Формат времени: ЧЧ:ММ."
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun validRange(start: String, end: String): Boolean = try {
    LocalTime.parse(start).isBefore(LocalTime.parse(end))
} catch (_: Exception) {
    false
}

private fun defaultStart(index: Int): String {
    val minutes = (8 * 60 + 30 + index * 50).coerceAtMost(22 * 60)
    return "%02d:%02d".format(minutes / 60, minutes % 60)
}

private fun defaultEnd(index: Int): String {
    val minutes = (8 * 60 + 30 + index * 50 + 45).coerceAtMost(23 * 60)
    return "%02d:%02d".format(minutes / 60, minutes % 60)
}
