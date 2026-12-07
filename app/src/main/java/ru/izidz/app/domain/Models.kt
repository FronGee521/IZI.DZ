package ru.izidz.app.domain

data class LessonUi(
    val id: Int,
    val subjectId: Int?,
    val subjectName: String,
    val colorHex: String,
    val timeStart: String,
    val timeEnd: String
)

data class SubjectUi(val id: Int, val name: String, val colorHex: String)

data class HomeworkUi(val subjectId: Int, val text: String, val comment: String)

data class PresetUi(val id: Int, val text: String, val orderIndex: Int)

data class BaseLessonUi(
    val id: Int,
    val dayOfWeek: Int,
    val position: Int,
    val subjectId: Int?,
    val subjectName: String,
    val colorHex: String,
    val timeStart: String,
    val timeEnd: String
)
