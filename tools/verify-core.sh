#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

kotlinc \
  "$ROOT/app/src/main/java/ru/izidz/app/domain/ScheduleValidation.kt" \
  "$ROOT/app/src/main/java/ru/izidz/app/ui/share/ShareModels.kt" \
  "$ROOT/app/src/main/java/ru/izidz/app/ui/share/ShareTextFormatter.kt" \
  -d "$TMP/core.jar"

cat > "$TMP/CoreSmoke.kt" <<'KOTLIN'
import ru.izidz.app.domain.ScheduleValidation
import ru.izidz.app.ui.share.ShareLesson
import ru.izidz.app.ui.share.formatHomeworkMessage
import java.time.LocalDate

fun main() {
    check(ScheduleValidation.hasNoOverlaps(listOf(
        ScheduleValidation.TimeSlot("08:30", "09:15"),
        ScheduleValidation.TimeSlot("09:15", "10:00")
    )))
    check(!ScheduleValidation.hasNoOverlaps(listOf(
        ScheduleValidation.TimeSlot("08:30", "09:30"),
        ScheduleValidation.TimeSlot("09:00", "10:00")
    )))
    check(!ScheduleValidation.isValidTimeRange("10:00", "09:00"))

    val date = LocalDate.of(2026, 12, 1)
    val realSubjectNamedWindow = formatHomeworkMessage(date, listOf(
        ShareLesson("Окно", "09:20", "10:05", "стр. 4", "", "#006493")
    ))
    check(realSubjectNamedWindow.contains("стр. 4"))

    val actualWindow = formatHomeworkMessage(date, listOf(
        ShareLesson("Окно", "09:20", "10:05", "", "", "#8A8993", isWindow = true)
    ))
    check(actualWindow.contains("⏳ Окно"))
    check(!actualWindow.contains("✏️"))

    val emptyDay = formatHomeworkMessage(date, emptyList())
    check(emptyDay.contains("уроки не добавлены"))
    check(!emptyDay.contains("Не задано"))
    println("CORE_SMOKE_TESTS_OK")
}
KOTLIN

kotlinc -classpath "$TMP/core.jar" "$TMP/CoreSmoke.kt" -include-runtime -d "$TMP/smoke.jar"
java -cp "$TMP/smoke.jar:$TMP/core.jar" CoreSmokeKt
