package ru.izidz.app.domain

import java.time.LocalTime

/** Pure schedule validation kept outside Room/Compose so it can be unit tested. */
object ScheduleValidation {
    data class TimeSlot(val start: String, val end: String)

    fun isValidTimeRange(start: String, end: String): Boolean = try {
        LocalTime.parse(start).isBefore(LocalTime.parse(end))
    } catch (_: Exception) {
        false
    }

    /** Prevents overlapping lessons even when the visible order has been manually rearranged. */
    fun hasNoOverlaps(slots: List<TimeSlot>): Boolean {
        if (slots.any { !isValidTimeRange(it.start, it.end) }) return false
        val sorted = slots.map { LocalTime.parse(it.start) to LocalTime.parse(it.end) }
            .sortedBy { it.first }
        return sorted.zipWithNext().all { (previous, next) ->
            !previous.second.isAfter(next.first)
        }
    }
}
