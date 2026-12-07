package ru.izidz.app.ui.share

data class ShareLesson(
    val subject: String,
    val start: String,
    val end: String,
    val homework: String,
    val comment: String,
    val colorHex: String,
    val isWindow: Boolean = false
)
