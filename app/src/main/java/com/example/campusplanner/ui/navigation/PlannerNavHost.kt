package com.example.campusplanner.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.campusplanner.photos.AssignmentPhotoStore
import com.example.campusplanner.ui.screens.AssignmentCameraScreen
import com.example.campusplanner.ui.screens.AssignmentDetailScreen
import com.example.campusplanner.ui.screens.AssignmentFormScreen
import com.example.campusplanner.ui.screens.AssignmentsScreen
import com.example.campusplanner.ui.screens.DashboardScreen
import com.example.campusplanner.ui.screens.ModulesScreen
import com.example.campusplanner.ui.screens.StudyEnvironmentScreen
import com.example.campusplanner.state.PlannerViewModel
import com.example.campusplanner.state.WriteState

private const val DASHBOARD = "dashboard"
private const val ASSIGNMENTS = "assignments"
private const val ASSIGNMENT_DETAIL = "assignment-detail"
private const val ASSIGNMENT_FORM = "assignment-form"
private const val ASSIGNMENT_CAMERA = "assignment-camera"
private const val MODULES = "modules"
private const val STUDY_ENVIRONMENT = "study-environment"
private const val ASSIGNMENT_ID = "assignmentId"
private const val CREATE_ASSIGNMENT_ID = 0L

/** Owns the planner back stack and translates screen actions into route changes. */
@Composable
internal fun PlannerNavHost(
    planner: PlannerViewModel,
    photos: AssignmentPhotoStore? = null,
    reminderControl: @Composable () -> Unit = {}
) {
    val navController = rememberNavController()
    val data by planner.data.collectAsStateWithLifecycle()
    val today by planner.today.collectAsStateWithLifecycle()
    val write by planner.write.collectAsStateWithLifecycle()
    val goBack: () -> Unit = {
        if (planner.write.value != WriteState.Saving) {
            planner.clearWrite()
            navController.popBackStack()
        }
    }

    fun open(route: String) {
        planner.clearWrite()
        navController.navigate(route) { launchSingleTop = true }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DASHBOARD,
            // The scroll viewport must end above the keyboard and system bars.
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        ) {
            composable(DASHBOARD) {
                DashboardScreen(
                    data = data,
                    today = today,
                    reminderControl = reminderControl,
                    onAssignments = { open(ASSIGNMENTS) },
                    onModules = { open(MODULES) },
                    onStudyEnvironment = { open(STUDY_ENVIRONMENT) }
                )
            }
            composable(ASSIGNMENTS) {
                AssignmentsScreen(
                    data = data,
                    onAdd = { open(ASSIGNMENT_FORM) },
                    onOpen = { id -> open("$ASSIGNMENT_DETAIL/$id") },
                    onBack = goBack
                )
            }
            composable(
                route = "$ASSIGNMENT_DETAIL/{$ASSIGNMENT_ID}",
                arguments = listOf(navArgument(ASSIGNMENT_ID) { type = NavType.LongType })
            ) { entry ->
                val id = requireNotNull(entry.arguments).getLong(ASSIGNMENT_ID)
                AssignmentDetailScreen(
                    assignmentId = id,
                    data = data,
                    write = write,
                    photos = photos,
                    onOpenCamera = { open("$ASSIGNMENT_CAMERA/$id") },
                    onRemovePhoto = { planner.replaceAssignmentPhoto(id, null) },
                    onEdit = { open("$ASSIGNMENT_FORM?$ASSIGNMENT_ID=$id") },
                    onSetCompleted = { completed -> planner.setCompleted(id, completed) },
                    onDelete = { planner.deleteAssignment(id) },
                    clearWrite = planner::clearWrite,
                    onBack = goBack
                )
            }
            if (photos != null) {
                composable(
                    route = "$ASSIGNMENT_CAMERA/{$ASSIGNMENT_ID}",
                    arguments = listOf(navArgument(ASSIGNMENT_ID) { type = NavType.LongType })
                ) { entry ->
                    val id = requireNotNull(entry.arguments).getLong(ASSIGNMENT_ID)
                    AssignmentCameraScreen(
                        store = photos,
                        write = write,
                        onCaptured = { name -> planner.replaceAssignmentPhoto(id, name) },
                        clearWrite = planner::clearWrite,
                        onBack = goBack
                    )
                }
            }
            composable(
                route = "$ASSIGNMENT_FORM?$ASSIGNMENT_ID={$ASSIGNMENT_ID}",
                arguments = listOf(navArgument(ASSIGNMENT_ID) {
                    type = NavType.LongType
                    // Room assigns positive IDs, so zero represents a new assignment.
                    defaultValue = CREATE_ASSIGNMENT_ID
                })
            ) { entry ->
                val id = requireNotNull(entry.arguments).getLong(ASSIGNMENT_ID)
                val assignmentId = id.takeUnless { it == CREATE_ASSIGNMENT_ID }
                AssignmentFormScreen(
                    assignmentId = assignmentId,
                    data = data,
                    today = today,
                    write = write,
                    onSave = { draft -> planner.saveAssignment(assignmentId, draft) },
                    onOpenModules = { open(MODULES) },
                    onDone = goBack
                )
            }
            composable(MODULES) {
                ModulesScreen(
                    data = data,
                    write = write,
                    onSave = planner::saveModule,
                    onDelete = planner::deleteModule,
                    clearWrite = planner::clearWrite,
                    onBack = goBack
                )
            }
            composable(STUDY_ENVIRONMENT) {
                StudyEnvironmentScreen(onBack = goBack)
            }
        }
    }
}
