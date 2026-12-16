package com.example.campusplanner.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.campusplanner.R
import com.example.campusplanner.ui.screens.AssignmentDetailScreen
import com.example.campusplanner.ui.screens.AssignmentFormScreen
import com.example.campusplanner.ui.screens.AssignmentsScreen
import com.example.campusplanner.ui.screens.DashboardScreen
import com.example.campusplanner.ui.screens.PlannerScreen

private const val DASHBOARD = "dashboard"
private const val ASSIGNMENTS = "assignments"
private const val ASSIGNMENT_DETAIL = "assignment-detail"
private const val ASSIGNMENT_FORM = "assignment-form"
private const val MODULES = "modules"
private const val STUDY_ENVIRONMENT = "study-environment"
private const val ASSIGNMENT_ID = "assignmentId"
private const val CREATE_ASSIGNMENT_ID = 0L

/** Owns the planner back stack and translates screen actions into route changes. */
@Composable
internal fun PlannerNavHost() {
    val navController = rememberNavController()
    val goBack: () -> Unit = { navController.popBackStack() }

    fun open(route: String) {
        navController.navigate(route) { launchSingleTop = true }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DASHBOARD,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(DASHBOARD) {
                DashboardScreen(
                    onAssignments = { open(ASSIGNMENTS) },
                    onModules = { open(MODULES) },
                    onStudyEnvironment = { open(STUDY_ENVIRONMENT) }
                )
            }
            composable(ASSIGNMENTS) {
                AssignmentsScreen(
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
                    onEdit = { open("$ASSIGNMENT_FORM?$ASSIGNMENT_ID=$id") },
                    onBack = goBack
                )
            }
            composable(
                route = "$ASSIGNMENT_FORM?$ASSIGNMENT_ID={$ASSIGNMENT_ID}",
                arguments = listOf(navArgument(ASSIGNMENT_ID) {
                    type = NavType.LongType
                    // Room will assign positive IDs, so zero can represent a new assignment.
                    defaultValue = CREATE_ASSIGNMENT_ID
                })
            ) { entry ->
                val id = requireNotNull(entry.arguments).getLong(ASSIGNMENT_ID)
                AssignmentFormScreen(
                    assignmentId = id.takeUnless { it == CREATE_ASSIGNMENT_ID },
                    onCancel = goBack
                )
            }
            composable(MODULES) {
                PlannerScreen(
                    title = stringResource(R.string.modules),
                    message = stringResource(R.string.modules_pending),
                    onBack = goBack
                )
            }
            composable(STUDY_ENVIRONMENT) {
                PlannerScreen(
                    title = stringResource(R.string.study_environment),
                    message = stringResource(R.string.environment_pending),
                    onBack = goBack
                )
            }
        }
    }
}
