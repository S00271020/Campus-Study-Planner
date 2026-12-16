package com.example.campusplanner

import com.example.campusplanner.data.Assignment
import com.example.campusplanner.state.AssignmentDraft
import com.example.campusplanner.state.isOverdue
import com.example.campusplanner.state.validateAssignment
import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class PlannerRulesTest {
    @Test
    fun rejectsBlankTitleMissingModuleAndImpossibleDate() {
        val result = validateAssignment(
            AssignmentDraft("   ", 99L, "", "2026-02-29", false),
            setOf(1L)
        )
        assertNull(result.assignment)
        assertEquals(R.string.error_title, result.titleError)
        assertEquals(R.string.error_module, result.moduleError)
        assertEquals(R.string.error_date, result.dateError)
    }

    @Test
    fun normalisesValidAssignment() {
        val result = validateAssignment(
            AssignmentDraft("  Lab  ", 2L, "   ", "2028-02-29", true),
            setOf(2L)
        )
        val assignment = requireNotNull(result.assignment)
        assertEquals("Lab", assignment.title)
        assertEquals(2L, assignment.moduleId)
        assertNull(assignment.description)
        assertEquals(LocalDate.of(2028, 2, 29).toEpochDay(), assignment.dueEpochDay)
        assertTrue(assignment.completed)
    }

    @Test
    fun yesterdayIsOverdueOnlyWhenIncomplete() {
        val today = LocalDate.of(2026, 12, 16)
        val dueToday = Assignment(
            moduleId = 1L,
            title = "Lab",
            description = null,
            dueEpochDay = today.toEpochDay(),
            completed = false
        )
        val dueYesterday = dueToday.copy(dueEpochDay = today.minusDays(1).toEpochDay())
        assertFalse(isOverdue(dueToday, today))
        assertTrue(isOverdue(dueYesterday, today))
        assertFalse(isOverdue(dueYesterday.copy(completed = true), today))
    }
}
