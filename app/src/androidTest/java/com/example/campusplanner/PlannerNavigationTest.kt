package com.example.campusplanner

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.campusplanner.data.PlannerDatabase
import com.example.campusplanner.data.PlannerRepository
import com.example.campusplanner.data.StudyModule
import com.example.campusplanner.state.PlannerViewModel
import com.example.campusplanner.ui.navigation.PlannerNavHost
import com.example.campusplanner.ui.theme.CampusPlannerTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class PlannerNavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var database: PlannerDatabase

    @Before
    fun openPlanner() {
        database = Room.inMemoryDatabaseBuilder(context, PlannerDatabase::class.java).build()
        runBlocking { database.plannerDao().insertModule(StudyModule(name = "Databases")) }
        compose.setContent {
            CampusPlannerTheme {
                val model: PlannerViewModel = viewModel { PlannerViewModel(PlannerRepository(database.plannerDao())) }
                PlannerNavHost(model)
            }
        }
        awaitText(context.getString(R.string.no_upcoming))
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun createsAssignmentAndCancelsEditBackToDetail() {
        tap(R.string.assignments)
        tap(R.string.add_assignment)
        tap(R.string.cancel)
        expectText(R.string.no_assignments)
        tap(R.string.add_assignment)
        compose.onNode(hasText(context.getString(R.string.assignment_title))).performTextInput("Database lab")
        tap(R.string.choose_module)
        compose.onNodeWithText("Databases").performClick()
        tap(R.string.save)
        awaitText("Database lab")
        compose.onNodeWithText("Database lab").performClick()
        expectText(R.string.assignment_detail)
        tap(R.string.edit_assignment)
        tap(R.string.cancel)
        expectText(R.string.assignment_detail)
        dispatchBack()
        compose.onNodeWithText("Database lab").assertIsDisplayed()
    }

    @Test
    fun dashboardLinksOpenModulesAndStudyEnvironment() {
        tap(R.string.modules)
        compose.onNodeWithText("Databases").assertIsDisplayed()
        tap(R.string.back)
        tap(R.string.study_environment)
        tap(R.string.start_focus_session)
        tap(R.string.stop_focus_session)
        expectText(R.string.focus_session_finished)
        dispatchBack()
        expectText(R.string.dashboard)
    }

    private fun dispatchBack() {
        val dispatcher = compose.activity.onBackPressedDispatcher
        compose.runOnIdle { dispatcher.onBackPressed() }
    }

    private fun tap(label: Int) {
        compose.onNodeWithText(context.getString(label)).performScrollTo().performClick()
    }

    private fun expectText(label: Int) {
        compose.onNodeWithText(context.getString(label)).assertIsDisplayed()
    }

    private fun awaitText(text: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
