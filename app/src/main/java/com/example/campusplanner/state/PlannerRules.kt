package com.example.campusplanner.state

import com.example.campusplanner.R
import com.example.campusplanner.data.Assignment
import java.time.LocalDate
import java.time.format.DateTimeParseException

internal data class AssignmentDraft(
    val title: String,
    val moduleId: Long?,
    val description: String,
    val dueDate: String,
    val completed: Boolean
)

internal data class AssignmentValidation(
    val assignment: Assignment? = null,
    val titleError: Int? = null,
    val moduleError: Int? = null,
    val dateError: Int? = null
)

internal fun validateAssignment(draft: AssignmentDraft, moduleIds: Set<Long>): AssignmentValidation {
    val title = draft.title.trim()
    val module = draft.moduleId?.takeIf { it in moduleIds }
    val date = try {
        LocalDate.parse(draft.dueDate.trim())
    } catch (_: DateTimeParseException) {
        null
    }
    return if (title.isNotEmpty() && module != null && date != null) {
        AssignmentValidation(
            assignment = Assignment(
                moduleId = module,
                title = title,
                description = draft.description.trim().takeIf { it.isNotEmpty() },
                dueEpochDay = date.toEpochDay(),
                completed = draft.completed
            )
        )
    } else {
        AssignmentValidation(
            titleError = R.string.error_title.takeIf { title.isEmpty() },
            moduleError = R.string.error_module.takeIf { module == null },
            dateError = R.string.error_date.takeIf { date == null }
        )
    }
}

internal fun isOverdue(assignment: Assignment, today: LocalDate): Boolean =
    !assignment.completed && assignment.dueEpochDay < today.toEpochDay()
