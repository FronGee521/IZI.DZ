package ru.izidz.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import ru.izidz.app.data.preferences.AppPreferences
import ru.izidz.app.domain.BaseLessonUi
import ru.izidz.app.domain.PresetUi
import ru.izidz.app.domain.SubjectUi
import java.time.LocalTime

private val dayNames = listOf("", "Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота")
private val subjectColors = listOf(
    "#6750A4", "#006B5E", "#8C4A60", "#805600", "#405D9B", "#386A20", "#006493", "#B14A18"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    presets: List<PresetUi>,
    baseSchedule: List<BaseLessonUi>,
    subjects: List<SubjectUi>,
    onTheme: (String) -> Unit,
    onReminder: (Boolean, Int, Int) -> Unit,
    onAddPreset: (String) -> Unit,
    onUpdatePreset: (Int, String) -> Unit,
    onDeletePreset: (Int) -> Unit,
    onSaveSubject: (Int?, String, String) -> Unit,
    onDeleteSubject: (Int) -> Unit,
    onAddBase: (Int, Int?, String, String) -> Unit,
    onSaveBaseDay: (Int, List<BaseLessonUi>) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var newPreset by remember { mutableStateOf("") }
    var reminderTime by remember(preferences.reminderHour, preferences.reminderMinute) {
        mutableStateOf("%02d:%02d".format(preferences.reminderHour, preferences.reminderMinute))
    }
    var addDay by remember { mutableStateOf<Int?>(null) }
    var editingSubject by remember { mutableStateOf<SubjectUi?>(null) }
    var addSubject by remember { mutableStateOf(false) }
    var deletingSubject by remember { mutableStateOf<SubjectUi?>(null) }
    var editingPreset by remember { mutableStateOf<PresetUi?>(null) }
    var editingBase by remember { mutableStateOf<Pair<Int, BaseLessonUi>?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            parseTime(reminderTime)?.let { (hour, minute) -> onReminder(true, hour, minute) }
        } else {
            Toast.makeText(context, "Разрешение на уведомления не выдано", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Настройки") },
                navigationIcon = { IconButton(onClick = onBack) { Text("‹", style = MaterialTheme.typography.headlineMedium) } }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Тема", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "Системная", "light" to "Светлая", "dark" to "Тёмная").forEach { (key, label) ->
                            if (preferences.theme == key) Button(onClick = { onTheme(key) }) { Text(label) }
                            else OutlinedButton(onClick = { onTheme(key) }) { Text(label) }
                        }
                    }
                }
            }
            item { HorizontalDivider() }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Напоминание", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Напоминать заполнить ДЗ", modifier = Modifier.weight(1f))
                        Switch(checked = preferences.reminderEnabled, onCheckedChange = { enabled ->
                            val needsPermission = enabled && Build.VERSION.SDK_INT >= 33 &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            if (needsPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val time = parseTime(reminderTime)
                                if (time == null) Toast.makeText(context, "Введите время в формате ЧЧ:ММ", Toast.LENGTH_SHORT).show()
                                else onReminder(enabled, time.first, time.second)
                            }
                        })
                    }
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it.filter { ch -> ch.isDigit() || ch == ':' }.take(5) },
                        label = { Text("Время, ЧЧ:ММ") },
                        supportingText = { Text("WorkManager доставляет напоминание приблизительно к заданному времени.") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedButton(onClick = {
                        parseTime(reminderTime)?.let { (hour, minute) -> onReminder(preferences.reminderEnabled, hour, minute) }
                            ?: Toast.makeText(context, "Введите корректное время", Toast.LENGTH_SHORT).show()
                    }) { Text("Сохранить время") }
                }
            }
            item { HorizontalDivider() }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Предметы", style = MaterialTheme.typography.titleMedium)
                        Text("Названия и цвета уроков", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    OutlinedButton(onClick = { addSubject = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text("Добавить")
                    }
                }
            }
            items(subjects, key = { "subject_${it.id}" }) { subject ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).background(parseColor(subject.colorHex), CircleShape))
                    Text(subject.name, Modifier.weight(1f).padding(start = 10.dp))
                    IconButton(onClick = { editingSubject = subject }) {
                        Icon(Icons.Default.Edit, contentDescription = "Изменить предмет")
                    }
                    IconButton(onClick = { deletingSubject = subject }) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить предмет")
                    }
                }
            }
            item { HorizontalDivider() }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Базовое расписание · Пн–Сб", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Это шаблон для обычных недель. Изменения уроков на конкретную дату его не меняют.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            items((1..6).toList(), key = { "day_$it" }) { day ->
                val dayLessons = baseSchedule.filter { it.dayOfWeek == day }.sortedBy { it.position }
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(dayNames[day], style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { addDay = day }) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text("Урок")
                        }
                    }
                    if (dayLessons.isEmpty()) {
                        Text("Нет уроков", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    }
                    dayLessons.forEachIndexed { index, lesson ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(lesson.subjectName, style = MaterialTheme.typography.bodyMedium)
                                Text("${lesson.timeStart}–${lesson.timeEnd}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = {
                                if (index > 0) {
                                    val reordered = dayLessons.toMutableList()
                                    val item = reordered.removeAt(index)
                                    reordered.add(index - 1, item)
                                    onSaveBaseDay(day, reordered)
                                }
                            }, enabled = index > 0) { Icon(Icons.Default.ArrowUpward, contentDescription = "Выше") }
                            IconButton(onClick = {
                                if (index < dayLessons.lastIndex) {
                                    val reordered = dayLessons.toMutableList()
                                    val item = reordered.removeAt(index)
                                    reordered.add(index + 1, item)
                                    onSaveBaseDay(day, reordered)
                                }
                            }, enabled = index < dayLessons.lastIndex) { Icon(Icons.Default.ArrowDownward, contentDescription = "Ниже") }
                            IconButton(onClick = { editingBase = day to lesson }) {
                                Icon(Icons.Default.Edit, contentDescription = "Изменить урок")
                            }
                            IconButton(onClick = { onSaveBaseDay(day, dayLessons.filterNot { it.id == lesson.id }) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Удалить урок")
                            }
                        }
                    }
                }
            }
            item { HorizontalDivider() }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Пресеты быстрого ввода", style = MaterialTheme.typography.titleMedium)
                    Text("Эти кнопки вставляют готовый текст в активное поле ДЗ.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPreset,
                            onValueChange = { newPreset = it.take(120) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Текст пресета") },
                            singleLine = true
                        )
                        IconButton(onClick = { onAddPreset(newPreset); newPreset = "" }, enabled = newPreset.isNotBlank()) {
                            Icon(Icons.Default.Add, contentDescription = "Добавить пресет")
                        }
                    }
                }
            }
            items(presets, key = { "preset_${it.id}" }) { preset ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(preset.text, modifier = Modifier.weight(1f))
                    IconButton(onClick = { editingPreset = preset }) {
                        Icon(Icons.Default.Edit, contentDescription = "Изменить пресет")
                    }
                    IconButton(onClick = { onDeletePreset(preset.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Удалить пресет")
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (addSubject) {
        SubjectDialog(
            title = "Добавить предмет",
            initialName = "",
            initialColor = subjectColors.first(),
            onDismiss = { addSubject = false },
            onSave = { name, color -> onSaveSubject(null, name, color); addSubject = false }
        )
    }
    editingSubject?.let { subject ->
        SubjectDialog(
            title = "Изменить предмет",
            initialName = subject.name,
            initialColor = subject.colorHex,
            onDismiss = { editingSubject = null },
            onSave = { name, color -> onSaveSubject(subject.id, name, color); editingSubject = null }
        )
    }
    deletingSubject?.let { subject ->
        AlertDialog(
            onDismissRequest = { deletingSubject = null },
            title = { Text("Удалить предмет «${subject.name}»?") },
            text = { Text("Домашние задания этого предмета будут удалены. Уроки в расписании останутся как «Окно».") },
            confirmButton = {
                Button(onClick = { onDeleteSubject(subject.id); deletingSubject = null }) { Text("Удалить") }
            },
            dismissButton = { TextButton(onClick = { deletingSubject = null }) { Text("Отмена") } }
        )
    }
    addDay?.let { day ->
        BaseLessonDialog(
            title = "Добавить урок · ${dayNames[day]}",
            subjects = subjects,
            initialSubjectId = subjects.firstOrNull()?.id,
            initialStart = defaultStart(baseSchedule.count { it.dayOfWeek == day }),
            initialEnd = defaultEnd(baseSchedule.count { it.dayOfWeek == day }),
            onDismiss = { addDay = null },
            onSave = { subjectId, start, end -> onAddBase(day, subjectId, start, end); addDay = null }
        )
    }
    editingBase?.let { (day, lesson) ->
        BaseLessonDialog(
            title = "Изменить урок · ${dayNames[day]}",
            subjects = subjects,
            initialSubjectId = lesson.subjectId,
            initialStart = lesson.timeStart,
            initialEnd = lesson.timeEnd,
            onDismiss = { editingBase = null },
            onSave = { subjectId, start, end ->
                val dayLessons = baseSchedule.filter { it.dayOfWeek == day }.sortedBy { it.position }
                onSaveBaseDay(day, dayLessons.map { current ->
                    if (current.id == lesson.id) current.copy(
                        subjectId = subjectId,
                        subjectName = subjects.firstOrNull { it.id == subjectId }?.name ?: "Окно",
                        colorHex = subjects.firstOrNull { it.id == subjectId }?.colorHex ?: "#8A8993",
                        timeStart = start,
                        timeEnd = end
                    ) else current
                })
                editingBase = null
            }
        )
    }
    editingPreset?.let { preset ->
        var text by remember(preset.id) { mutableStateOf(preset.text) }
        AlertDialog(
            onDismissRequest = { editingPreset = null },
            title = { Text("Изменить пресет") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.take(120) }, label = { Text("Текст") }) },
            confirmButton = {
                Button(onClick = { onUpdatePreset(preset.id, text); editingPreset = null }, enabled = text.isNotBlank()) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editingPreset = null }) { Text("Отмена") } }
        )
    }
}

@Composable
private fun SubjectDialog(
    title: String,
    initialName: String,
    initialColor: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var color by remember(initialColor) { mutableStateOf(initialColor) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("Название") }, singleLine = true)
                Text("Цвет предмета", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    subjectColors.forEach { option ->
                        Box(
                            Modifier
                                .size(30.dp)
                                .background(parseColor(option), CircleShape)
                                .clickable { color = option }
                                .padding(3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (color == option) Text("✓", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(name, color) }, enabled = name.isNotBlank()) { Text("Сохранить") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun BaseLessonDialog(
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
    var validationError by remember { mutableStateOf<String?>(null) }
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
                OutlinedTextField(value = start, onValueChange = { start = it.take(5); validationError = null }, label = { Text("Начало · ЧЧ:ММ") }, singleLine = true)
                OutlinedTextField(value = end, onValueChange = { end = it.take(5); validationError = null }, label = { Text("Конец · ЧЧ:ММ") }, singleLine = true)
                validationError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (isValidTimeRange(start, end)) onSave(selectedSubjectId, start, end)
                else validationError = "Проверьте время: конец должен быть позже начала"
            }) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

private fun parseTime(value: String): Pair<Int, Int>? {
    val parts = value.split(":")
    if (parts.size != 2) return null
    val hour = parts[0].toIntOrNull() ?: return null
    val minute = parts[1].toIntOrNull() ?: return null
    return if (hour in 0..23 && minute in 0..59) hour to minute else null
}

private fun isValidTimeRange(start: String, end: String): Boolean = try {
    LocalTime.parse(start).isBefore(LocalTime.parse(end))
} catch (_: Exception) {
    false
}

private fun defaultStart(index: Int): String {
    val minutes = 8 * 60 + 30 + index * 50
    return "%02d:%02d".format(minutes / 60, minutes % 60)
}

private fun defaultEnd(index: Int): String {
    val minutes = 8 * 60 + 30 + index * 50 + 45
    return "%02d:%02d".format(minutes / 60, minutes % 60)
}

private fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    Color.Gray
}
