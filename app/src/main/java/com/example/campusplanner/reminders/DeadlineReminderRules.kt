package com.example.campusplanner.reminders

import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

/** Returns the earliest delay for pending work in the device's current time zone. */
internal fun deadlineReminderDelay(
    dueDate: LocalDate,
    completed: Boolean,
    now: ZonedDateTime
): Duration? {
    if (completed) return null
    val today = now.toLocalDate()
    return when {
        dueDate.isBefore(today) -> null
        dueDate == today -> Duration.ZERO
        else -> Duration.between(now, dueDate.atTime(9, 0).atZone(now.zone))
    }
}
