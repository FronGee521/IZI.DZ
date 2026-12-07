package ru.izidz.app.ui.share

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val russianLocale = Locale.forLanguageTag("ru-RU")

fun formatHomeworkMessage(date: LocalDate, lessons: List<ShareLesson>): String {
    val dateText = date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", russianLocale))
        .replaceFirstChar { it.titlecase(russianLocale) }

    return buildString {
        append("📚 Домашнее задание\n")
        append("🗓 ").append(dateText).append("\n\n")
        if (lessons.isEmpty()) {
            append("На этот день уроки не добавлены.")
        } else {
            lessons.forEachIndexed { index, lesson ->
                val window = lesson.isWindow
                append(index + 1).append(". ").append(lesson.subject)
                append("  ·  ").append(lesson.start).append("–").append(lesson.end).append("\n")
                if (window) {
                    append("   ⏳ Окно\n")
                } else {
                    append("   ✏️ ").append(lesson.homework.ifBlank { "Не задано" }).append("\n")
                    if (lesson.comment.isNotBlank()) {
                        append("   💡 ").append(lesson.comment).append("\n")
                    }
                }
                if (index != lessons.lastIndex) append("\n")
            }
        }
    }.trim()
}
