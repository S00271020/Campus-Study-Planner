package com.example.campusplanner

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.pressBack
import org.junit.Rule
import org.junit.Test

class PlannerNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun assignmentRoutesReturnToTheirCaller() {
        expectText(R.string.dashboard)
        tap(R.string.assignments)
        tap(R.string.add_assignment)
        expectText(R.string.add_assignment_pending)
        tap(R.string.cancel)
        expectText(R.string.open_sample_assignment)

        tap(R.string.open_sample_assignment)
        expectText(R.string.assignment_detail)
        compose.onNodeWithText(
            compose.activity.getString(R.string.assignment_detail_pending, 1L)
        ).assertIsDisplayed()
        tap(R.string.edit_assignment)
        compose.onNodeWithText(
            compose.activity.getString(R.string.edit_assignment_pending, 1L)
        ).assertIsDisplayed()
        tap(R.string.cancel)
        expectText(R.string.assignment_detail)
        pressBack()
        expectText(R.string.open_sample_assignment)
        tap(R.string.back)
        expectText(R.string.dashboard)
    }

    @Test
    fun dashboardLinksOpenModulesAndStudyEnvironment() {
        tap(R.string.modules)
        expectText(R.string.modules_pending)
        tap(R.string.back)
        tap(R.string.study_environment)
        expectText(R.string.environment_pending)
        pressBack()
        expectText(R.string.dashboard)
    }

    private fun tap(label: Int) {
        compose.onNodeWithText(compose.activity.getString(label)).performClick()
    }

    private fun expectText(label: Int) {
        compose.onNodeWithText(compose.activity.getString(label)).assertIsDisplayed()
    }
}
