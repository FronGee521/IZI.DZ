package ru.izidz.app.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ScheduleShareCard(
    date: LocalDate,
    lessons: List<ShareLesson>,
    modifier: Modifier = Modifier
) {
    val russianLocale = Locale.forLanguageTag("ru-RU")
    val dateText = date.format(DateTimeFormatter.ofPattern("d MMMM, EEEE", russianLocale))
        .replaceFirstChar { it.titlecase(russianLocale) }
    Surface(
        modifier = modifier.widthIn(max = 420.dp).fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = Color(0xFFF7F4FC),
        shadowElevation = 8.dp
    ) {
        Column(Modifier.padding(24.dp)) {
            Text("Изи ДЗ", fontSize = 17.sp, color = Color(0xFF65558F), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "Домашнее задание",
                fontSize = 27.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF211B2C)
            )
            Text(dateText, fontSize = 15.sp, color = Color(0xFF625D6B))
            Spacer(Modifier.height(18.dp))
            if (lessons.isEmpty()) {
                Text("На этот день уроки не добавлены.", fontSize = 16.sp, color = Color(0xFF625D6B))
            } else {
                lessons.forEachIndexed { index, lesson ->
                    val isWindow = lesson.isWindow
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            Modifier.padding(top = 5.dp).size(12.dp)
                                .background(parseColor(lesson.colorHex), CircleShape)
                        )
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                lesson.subject,
                                fontSize = 17.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF282332)
                            )
                            Text(
                                "${lesson.start}–${lesson.end}",
                                fontSize = 12.sp,
                                color = Color(0xFF716C78)
                            )
                            if (isWindow) {
                                Text("Окно", fontSize = 14.sp, color = Color(0xFF716C78))
                            } else {
                                Text(
                                    lesson.homework.ifBlank { "Не задано" },
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp,
                                    color = Color(0xFF554477)
                                )
                                if (lesson.comment.isNotBlank()) {
                                    Text(
                                        "💡 ${lesson.comment}",
                                        fontSize = 13.sp,
                                        lineHeight = 18.sp,
                                        color = Color(0xFF66616E)
                                    )
                                }
                            }
                        }
                    }
                    if (index != lessons.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFFE7E0EE)))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Сделано в Изи ДЗ",
                fontSize = 11.sp,
                color = Color(0xFF8A8492),
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}

private fun parseColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    Color.Gray
}
