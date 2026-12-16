package com.example.campusplanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.campusplanner.R

// This sample exists only to make the detail and edit routes reachable during development.
private const val SAMPLE_ASSIGNMENT_ID = 1L

@Composable
internal fun DashboardScreen(
    onAssignments: () -> Unit,
    onModules: () -> Unit,
    onStudyEnvironment: () -> Unit
) {
    PlannerScreen(
        title = stringResource(R.string.dashboard),
        message = stringResource(R.string.dashboard_pending)
    ) {
        Button(onClick = onAssignments, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.assignments))
        }
        Button(onClick = onModules, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.modules))
        }
        Button(onClick = onStudyEnvironment, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.study_environment))
        }
    }
}

@Composable
internal fun AssignmentsScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit, onBack: () -> Unit) {
    PlannerScreen(
        title = stringResource(R.string.assignments),
        message = stringResource(R.string.assignments_pending),
        onBack = onBack
    ) {
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.add_assignment))
        }
        Button(
            onClick = { onOpen(SAMPLE_ASSIGNMENT_ID) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.open_sample_assignment))
        }
    }
}

@Composable
internal fun AssignmentDetailScreen(assignmentId: Long, onEdit: () -> Unit, onBack: () -> Unit) {
    PlannerScreen(
        title = stringResource(R.string.assignment_detail),
        message = stringResource(R.string.assignment_detail_pending, assignmentId),
        onBack = onBack
    ) {
        Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.edit_assignment))
        }
    }
}

@Composable
internal fun AssignmentFormScreen(assignmentId: Long?, onCancel: () -> Unit) {
    val title = if (assignmentId == null) R.string.add_assignment else R.string.edit_assignment
    val message = if (assignmentId == null) {
        stringResource(R.string.add_assignment_pending)
    } else {
        stringResource(R.string.edit_assignment_pending, assignmentId)
    }
    PlannerScreen(title = stringResource(title), message = message) {
        TextButton(onClick = onCancel) {
            Text(stringResource(R.string.cancel))
        }
    }
}

/** Provides a heading, status text and scrollable space for each destination's actions. */
@Composable
internal fun PlannerScreen(
    title: String,
    message: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onBack != null) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.back))
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }
        )
        Text(message, style = MaterialTheme.typography.bodyLarge)
        content()
    }
}
