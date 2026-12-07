package ru.izidz.app.ui.share

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ShareTextFormatterTest {
    @Test
    fun includesSubjectHomeworkAndComment() {
        val message = formatHomeworkMessage(
            LocalDate.of(2026, 12, 1),
            listOf(
                ShareLesson(
                    subject = "Математика",
                    start = "08:30",
                    end = "09:15",
                    homework = "Стр. 45 № 12",
                    comment = "Взять транспортир",
                    colorHex = "#6750A4"
                )
            )
        )

        assertTrue(message.contains("Домашнее задание"))
        assertTrue(message.contains("Математика"))
        assertTrue(message.contains("Стр. 45 № 12"))
        assertTrue(message.contains("Взять транспортир"))
        assertTrue(message.contains("08:30–09:15"))
    }

    @Test
    fun clearlyDescribesAnIntentionallyEmptyDay() {
        val message = formatHomeworkMessage(LocalDate.of(2026, 12, 1), emptyList())
        assertTrue(message.contains("уроки не добавлены"))
        assertFalse(message.contains("Не задано"))
    }

    @Test
    fun marksBlankHomeworkAsNotAssigned() {
        val message = formatHomeworkMessage(
            LocalDate.of(2026, 12, 1),
            listOf(ShareLesson("Физика", "09:20", "10:05", "", "", "#006493"))
        )
        assertTrue(message.contains("Не задано"))
    }

    @Test
    fun windowIsExplicitAndARealSubjectNamedWindowIsNotMistakenForOne() {
        val realSubjectMessage = formatHomeworkMessage(
            LocalDate.of(2026, 12, 1),
            listOf(ShareLesson("Окно", "09:20", "10:05", "стр. 4", "", "#006493"))
        )
        assertTrue(realSubjectMessage.contains("стр. 4"))

        val windowMessage = formatHomeworkMessage(
            LocalDate.of(2026, 12, 1),
            listOf(ShareLesson("Окно", "09:20", "10:05", "", "", "#8A8993", isWindow = true))
        )
        assertTrue(windowMessage.contains("⏳ Окно"))
        assertFalse(windowMessage.contains("✏️"))
    }
}
