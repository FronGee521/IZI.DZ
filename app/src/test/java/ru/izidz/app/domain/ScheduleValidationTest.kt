package ru.izidz.app.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleValidationTest {
    @Test
    fun acceptsAdjacentLessons() {
        assertTrue(
            ScheduleValidation.hasNoOverlaps(
                listOf(
                    ScheduleValidation.TimeSlot("08:30", "09:15"),
                    ScheduleValidation.TimeSlot("09:15", "10:00")
                )
            )
        )
    }

    @Test
    fun rejectsOverlappingLessonsEvenWhenInputOrderIsDifferent() {
        assertFalse(
            ScheduleValidation.hasNoOverlaps(
                listOf(
                    ScheduleValidation.TimeSlot("09:00", "10:00"),
                    ScheduleValidation.TimeSlot("08:30", "09:30")
                )
            )
        )
    }

    @Test
    fun rejectsInvalidOrReversedRanges() {
        assertFalse(ScheduleValidation.isValidTimeRange("09:00", "09:00"))
        assertFalse(ScheduleValidation.isValidTimeRange("10:00", "09:00"))
        assertFalse(ScheduleValidation.isValidTimeRange("9:00", "10:00"))
        assertFalse(ScheduleValidation.hasNoOverlaps(listOf(ScheduleValidation.TimeSlot("08:30", "invalid"))))
    }

    @Test
    fun acceptsEmptySchedule() {
        assertTrue(ScheduleValidation.hasNoOverlaps(emptyList()))
    }
}
