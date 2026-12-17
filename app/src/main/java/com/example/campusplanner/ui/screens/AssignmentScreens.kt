package com.example.campusplanner.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.campusplanner.R
import com.example.campusplanner.data.Assignment
import com.example.campusplanner.data.StudyModule
import com.example.campusplanner.photos.AssignmentPhotoStore
import com.example.campusplanner.state.AssignmentDraft
import com.example.campusplanner.state.AssignmentValidation
import com.example.campusplanner.state.PlannerData
import com.example.campusplanner.state.WriteState
import java.time.LocalDate

@Composable
internal fun AssignmentDetailScreen(
    assignmentId: Long,
    data: PlannerData,
    write: WriteState,
    photos: AssignmentPhotoStore?,
    onOpenCamera: () -> Unit,
    onRemovePhoto: () -> Unit,
    onEdit: () -> Unit,
    onSetCompleted: (Boolean) -> Unit,
    onDelete: () -> Unit,
    clearWrite: () -> Unit,
    onBack: () -> Unit
) {
    val assignment = (data as? PlannerData.Ready)?.assignments?.firstOrNull { it.id == assignmentId }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var confirmRemovePhoto by rememberSaveable { mutableStateOf(false) }
    var removingPhoto by rememberSaveable { mutableStateOf(false) }
    ObserveWrite(deleting || removingPhoto, write, onBack) {
        val goToList = deleting
        deleting = false
        confirmDelete = false
        removingPhoto = false
        confirmRemovePhoto = false
        clearWrite()
        if (goToList) onBack()
    }

    val saving = write == WriteState.Saving
    PlannerScreen(title = stringResource(R.string.assignment_detail), onBack = onBack) {
        PlannerContent(data) { planner ->
            if (assignment == null) {
                Text(stringResource(R.string.error_missing_item))
            } else {
                Text(assignment.title, style = MaterialTheme.typography.titleLarge)
                planner.modules.firstOrNull { it.id == assignment.moduleId }?.let {
                    Text(stringResource(R.string.module_value, it.name))
                }
                Text(stringResource(R.string.due_value, dateLabel(assignment.dueEpochDay)))
                Text(stringResource(if (assignment.completed) R.string.completed else R.string.pending))
                assignment.description?.let { Text(it) }
                Action(R.string.edit_assignment, onEdit, enabled = !saving)
                val completionLabel = if (assignment.completed) R.string.mark_pending else R.string.mark_complete
                Action(completionLabel, { onSetCompleted(!assignment.completed) }, enabled = !saving)
                if (photos != null) {
                    AssignmentPhotoContent(
                        photoName = assignment.photoPath,
                        store = photos,
                        saving = saving,
                        onOpenCamera = onOpenCamera,
                        onRemovePhoto = {
                            clearWrite()
                            confirmRemovePhoto = true
                        }
                    )
                }
                TextButton(enabled = !saving, onClick = {
                    clearWrite()
                    confirmDelete = true
                }) { Text(stringResource(R.string.delete_assignment)) }
            }
        }
        if (!confirmDelete && !confirmRemovePhoto) WriteFeedback(write)
    }

    if (confirmDelete) {
        ConfirmDelete(
            title = R.string.delete_assignment,
            message = if (assignment == null) {
                stringResource(R.string.confirm_delete_assignment)
            } else {
                stringResource(R.string.confirm_delete_named_assignment, assignment.title)
            },
            write = write,
            onCancel = {
                deleting = false
                confirmDelete = false
                clearWrite()
            },
            onDelete = {
                deleting = true
                onDelete()
            }
        )
    }
    if (confirmRemovePhoto) {
        ConfirmDelete(
            title = R.string.remove_assignment_photo,
            message = stringResource(R.string.confirm_remove_assignment_photo),
            write = write,
            onCancel = {
                removingPhoto = false
                confirmRemovePhoto = false
                clearWrite()
            },
            onDelete = {
                removingPhoto = true
                onRemovePhoto()
            },
            confirmLabel = R.string.remove
        )
    }
}

@Composable
internal fun AssignmentFormScreen(
    assignmentId: Long?,
    data: PlannerData,
    today: LocalDate,
    write: WriteState,
    onSave: (AssignmentDraft) -> AssignmentValidation,
    onOpenModules: () -> Unit,
    onDone: () -> Unit
) {
    var submitted by rememberSaveable { mutableStateOf(false) }
    ObserveWrite(submitted, write, onDone) {
        submitted = false
        onDone()
    }

    PlannerScreen(title = stringResource(if (assignmentId == null) R.string.add_assignment else R.string.edit_assignment)) {
        PlannerContent(data) { planner ->
            val assignment = planner.assignments.firstOrNull { it.id == assignmentId }
            if (assignmentId != null && assignment == null) {
                Text(stringResource(R.string.error_missing_item))
            } else if (planner.modules.isEmpty()) {
                Text(stringResource(R.string.assignment_needs_module))
                Action(R.string.open_modules, onOpenModules)
            } else {
                AssignmentFields(assignment, planner.modules, today, write) { draft ->
                    val result = onSave(draft)
                    submitted = result.assignment != null
                    result
                }
            }
        }
        WriteFeedback(write)
        TextButton(enabled = write != WriteState.Saving, onClick = onDone) {
            Text(stringResource(R.string.cancel))
        }
    }
}

@Composable
private fun AssignmentFields(
    assignment: Assignment?,
    modules: List<StudyModule>,
    today: LocalDate,
    write: WriteState,
    onSave: (AssignmentDraft) -> AssignmentValidation
) {
    var title by rememberSaveable { mutableStateOf(assignment?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(assignment?.description.orEmpty()) }
    var moduleId by rememberSaveable { mutableStateOf(assignment?.moduleId) }
    var date by rememberSaveable {
        mutableStateOf(assignment?.let { dateLabel(it.dueEpochDay) } ?: today.toString())
    }
    var completed by rememberSaveable { mutableStateOf(assignment?.completed ?: false) }
    var titleError by rememberSaveable { mutableStateOf<Int?>(null) }
    var dateError by rememberSaveable { mutableStateOf<Int?>(null) }
    var moduleError by rememberSaveable { mutableStateOf<Int?>(null) }
    val enabled = write != WriteState.Saving

    FormField(title, {
        title = it
        titleError = null
    }, R.string.assignment_title, enabled, titleError)
    Text(stringResource(R.string.module_label))
    ChoiceMenu(
        label = modules.firstOrNull { it.id == moduleId }?.name ?: stringResource(R.string.choose_module),
        choices = modules,
        choiceLabel = { it.name },
        enabled = enabled,
        onChoose = {
            moduleId = it.id
            moduleError = null
        }
    )
    moduleError?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
    FormField(description, { description = it }, R.string.assignment_description, enabled, singleLine = false)
    FormField(date, {
        date = it
        dateError = null
    }, R.string.assignment_due_date, enabled, dateError)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = completed,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { completed = it }
            )
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = completed,
            onCheckedChange = null,
            enabled = enabled
        )
        Text(stringResource(R.string.completed))
    }
    if (titleError != null || dateError != null || moduleError != null) {
        Text(
            stringResource(R.string.assignment_validation_summary),
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
    Action(
        R.string.save,
        onClick = {
            val result = onSave(AssignmentDraft(title, moduleId, description, date, completed))
            titleError = result.titleError
            moduleError = result.moduleError
            dateError = result.dateError
        },
        enabled = enabled
    )
}

@Composable
private fun FormField(
    value: String,
    onChange: (String) -> Unit,
    label: Int,
    enabled: Boolean,
    error: Int? = null,
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = singleLine,
        isError = error != null,
        supportingText = if (error == null) null else { { Text(stringResource(error)) } }
    )
}

@Composable
internal fun <T> ChoiceMenu(
    label: String,
    choices: List<T>,
    choiceLabel: @Composable (T) -> String,
    enabled: Boolean = true,
    onChoose: (T) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        OutlinedButton(enabled = enabled, onClick = { expanded = true }) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (choice in choices) {
                DropdownMenuItem(text = { Text(choiceLabel(choice)) }, onClick = {
                    expanded = false
                    onChoose(choice)
                })
            }
        }
    }
}

@Composable
internal fun ConfirmDelete(
    title: Int,
    message: String,
    write: WriteState,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    confirmLabel: Int = R.string.delete
) {
    val saving = write == WriteState.Saving
    AlertDialog(
        onDismissRequest = { if (!saving) onCancel() },
        title = { Text(stringResource(title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(message)
                WriteFeedback(write)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = onDelete,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text(stringResource(confirmLabel)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
internal fun ObserveWrite(
    submitted: Boolean,
    state: WriteState,
    onBack: () -> Unit,
    onSuccess: () -> Unit
) {
    BackHandler(onBack = onBack)
    // Observe the result from the current screen instance so rotation keeps the right back stack.
    LaunchedEffect(submitted, state) {
        if (submitted && state == WriteState.Saved) onSuccess()
    }
}

@Composable
internal fun WriteFeedback(state: WriteState) {
    val status = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
    when (state) {
        WriteState.Saving -> Text(stringResource(R.string.saving), modifier = status)
        is WriteState.Failed -> Text(
            stringResource(state.message),
            modifier = status,
            color = MaterialTheme.colorScheme.error
        )
        else -> Unit
    }
}

internal fun dateLabel(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()
