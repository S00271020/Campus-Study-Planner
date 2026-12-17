package com.example.campusplanner

import com.example.campusplanner.reminders.deadlineReminderDelay
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeadlineReminderRulesTest {
    private val now = ZonedDateTime.of(2026, 3, 28, 12, 0, 0, 0, ZoneId.of("Europe/Dublin"))

    @Test
    fun completedAndOverdueAssignmentsHaveNoReminder() {
        assertNull(deadlineReminderDelay(now.toLocalDate(), completed = true, now))
        assertNull(deadlineReminderDelay(now.toLocalDate().minusDays(1), completed = false, now))
    }

    @Test
    fun assignmentDueTodayIsEligibleImmediately() {
        assertEquals(Duration.ZERO, deadlineReminderDelay(now.toLocalDate(), completed = false, now))
    }

    @Test
    fun futureDeadlineUsesNineLocalTimeAcrossDaylightSavingChange() {
        val tomorrow = now.toLocalDate().plusDays(1)
        assertEquals(Duration.ofHours(20), deadlineReminderDelay(tomorrow, completed = false, now))
    }
}
