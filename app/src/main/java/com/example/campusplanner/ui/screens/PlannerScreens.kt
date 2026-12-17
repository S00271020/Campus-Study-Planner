package com.example.campusplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.campusplanner.R
import com.example.campusplanner.state.PlannerData
import com.example.campusplanner.state.WriteState
import com.example.campusplanner.state.isOverdue
import java.time.LocalDate

@Composable
internal fun DashboardScreen(
    data: PlannerData,
    today: LocalDate,
    reminderControl: @Composable () -> Unit,
    onAssignments: () -> Unit,
    onModules: () -> Unit,
    onStudyEnvironment: () -> Unit
) {
    PlannerScreen(title = stringResource(R.string.dashboard)) {
        PlannerContent(data) { planner ->
            val pending = planner.assignments.filterNot { it.completed }
            val overdue = pending.count { isOverdue(it, today) }
            Text(stringResource(R.string.dashboard_totals, pending.size, planner.assignments.size - pending.size, overdue))
            Text(stringResource(R.string.upcoming_deadlines), style = MaterialTheme.typography.titleMedium)
            val upcoming = pending.filterNot { isOverdue(it, today) }.take(5)
            if (upcoming.isEmpty()) Text(stringResource(R.string.no_upcoming))
            upcoming.forEach { assignment ->
                Text(stringResource(R.string.assignment_with_date, assignment.title, dateLabel(assignment.dueEpochDay)))
            }
        }
        Action(R.string.assignments, onAssignments)
        Action(R.string.modules, onModules)
        Action(R.string.study_environment, onStudyEnvironment)
        reminderControl()
    }
}

private enum class AssignmentFilter(val label: Int) {
    All(R.string.filter_all), Pending(R.string.filter_pending), Completed(R.string.filter_completed)
}

@Composable
internal fun AssignmentsScreen(
    data: PlannerData,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onBack: () -> Unit
) {
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(AssignmentFilter.All) }
    var moduleId by rememberSaveable { mutableStateOf<Long?>(null) }

    PlannerScreen(title = stringResource(R.string.assignments), onBack = onBack) {
        Action(R.string.add_assignment, onAdd)
        PlannerContent(data) { planner ->
            if (planner.assignments.isEmpty()) {
                Text(stringResource(R.string.no_assignments))
            } else {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text(stringResource(R.string.search_assignments)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(stringResource(R.string.completion_filter))
                ChoiceMenu(
                    label = stringResource(filter.label),
                    choices = AssignmentFilter.entries,
                    choiceLabel = { stringResource(it.label) },
                    onChoose = { filter = it }
                )
                Text(stringResource(R.string.module_filter))
                val selected = planner.modules.firstOrNull { it.id == moduleId }
                ChoiceMenu(
                    label = selected?.name ?: stringResource(R.string.all_modules),
                    choices = listOf(null) + planner.modules,
                    choiceLabel = { it?.name ?: stringResource(R.string.all_modules) },
                    onChoose = { moduleId = it?.id }
                )

                val results = planner.assignments.filter { assignment ->
                    val matchesStatus = when (filter) {
                        AssignmentFilter.All -> true
                        AssignmentFilter.Pending -> !assignment.completed
                        AssignmentFilter.Completed -> assignment.completed
                    }
                    matchesStatus && (selected == null || assignment.moduleId == selected.id) &&
                        assignment.title.contains(search.trim(), ignoreCase = true)
                }
                if (results.isEmpty()) Text(stringResource(R.string.no_matching_assignments))
                results.forEach { assignment ->
                    OutlinedButton(
                        onClick = { onOpen(assignment.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(assignment.title)
                            Text(
                                stringResource(
                                    R.string.date_and_status, dateLabel(assignment.dueEpochDay),
                                    stringResource(if (assignment.completed) R.string.completed else R.string.pending)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun ModulesScreen(
    data: PlannerData,
    write: WriteState,
    onSave: (Long?, String) -> Unit,
    onDelete: (Long) -> Unit,
    clearWrite: () -> Unit,
    onBack: () -> Unit
) {
    var editDialog by rememberSaveable { mutableStateOf(false) }
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var showNameError by rememberSaveable { mutableStateOf(false) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    ObserveWrite(submitted, write, onBack) {
        submitted = false
        editDialog = false
        deleteId = null
        clearWrite()
    }

    PlannerScreen(title = stringResource(R.string.modules), onBack = onBack) {
        PlannerContent(data) { planner ->
            Action(R.string.add_module, {
                clearWrite()
                selectedId = null
                name = ""
                showNameError = false
                editDialog = true
            })
            if (planner.modules.isEmpty()) Text(stringResource(R.string.no_modules))
            planner.modules.forEach { module ->
                Text(module.name, style = MaterialTheme.typography.titleMedium)
                val inUse = planner.assignments.any { it.moduleId == module.id }
                val renameLabel = stringResource(R.string.rename_module_accessibility, module.name)
                val deleteLabel = stringResource(R.string.delete_module_accessibility, module.name)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        modifier = Modifier.semantics { contentDescription = renameLabel },
                        onClick = {
                            clearWrite()
                            selectedId = module.id
                            name = module.name
                            showNameError = false
                            editDialog = true
                        }
                    ) { Text(stringResource(R.string.rename_module)) }
                    TextButton(
                        modifier = Modifier.semantics { contentDescription = deleteLabel },
                        enabled = !inUse,
                        onClick = {
                            clearWrite()
                            deleteId = module.id
                        }
                    ) { Text(stringResource(R.string.delete)) }
                }
                if (inUse) Text(stringResource(R.string.module_in_use))
            }
        }
    }

    val saving = write == WriteState.Saving
    if (editDialog) {
        fun dismiss() {
            if (!saving) {
                editDialog = false
                submitted = false
                clearWrite()
            }
        }
        AlertDialog(
            onDismissRequest = ::dismiss,
            title = { Text(stringResource(if (selectedId == null) R.string.add_module else R.string.rename_module)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            showNameError = false
                        },
                        label = { Text(stringResource(R.string.module_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving,
                        isError = showNameError,
                        supportingText = if (showNameError) {
                            { Text(stringResource(R.string.error_module_name)) }
                        } else null
                    )
                    WriteFeedback(write)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    showNameError = name.isBlank()
                    if (!showNameError) {
                        submitted = true
                        onSave(selectedId, name)
                    }
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = ::dismiss) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    deleteId?.let { id ->
        val moduleName = (data as? PlannerData.Ready)?.modules?.firstOrNull { it.id == id }?.name
        ConfirmDelete(
            title = R.string.delete_module,
            message = if (moduleName == null) {
                stringResource(R.string.confirm_delete_module)
            } else {
                stringResource(R.string.confirm_delete_named_module, moduleName)
            },
            write = write,
            onCancel = {
                deleteId = null
                submitted = false
                clearWrite()
            },
            onDelete = {
                submitted = true
                onDelete(id)
            }
        )
    }
}

@Composable
internal fun PlannerContent(data: PlannerData, content: @Composable (PlannerData.Ready) -> Unit) {
    when (data) {
        PlannerData.Loading -> Text(stringResource(R.string.loading_planner))
        PlannerData.ReadError -> Text(stringResource(R.string.error_read))
        is PlannerData.Ready -> content(data)
    }
}

@Composable
internal fun Action(label: Int, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label))
    }
}

/** Gives each destination a semantic heading and scrollable space for actions. */
@Composable
internal fun PlannerScreen(
    title: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val verticalPadding = if (maxHeight < 480.dp) 12.dp else 24.dp
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onBack != null) {
                TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.semantics { heading() }
            )
            content()
        }
    }
}
