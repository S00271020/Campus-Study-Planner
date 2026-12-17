package com.example.campusplanner

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.example.campusplanner.data.Assignment
import com.example.campusplanner.data.StudyModule
import com.example.campusplanner.state.AssignmentDraft
import com.example.campusplanner.state.AssignmentValidation
import com.example.campusplanner.state.PlannerData
import com.example.campusplanner.state.WriteState
import com.example.campusplanner.ui.screens.AssignmentDetailScreen
import com.example.campusplanner.ui.screens.AssignmentFormScreen
import com.example.campusplanner.ui.theme.CampusPlannerTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class PlannerUiQualityTest {
    @get:Rule
    val compose = createComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val module = StudyModule(id = 1L, name = "Databases")
    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun draftRestoresAndActionsRemainReachableInShortViewport() {
        var saved: AssignmentDraft? = null
        var cancelled = false
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            CampusPlannerTheme(darkTheme = true, dynamicColor = false) {
                Box(Modifier.height(260.dp)) {
                    AssignmentFormScreen(
                        assignmentId = null,
                        data = PlannerData.Ready(listOf(module), emptyList()),
                        today = today,
                        write = WriteState.Idle,
                        onSave = {
                            saved = it
                            AssignmentValidation()
                        },
                        onOpenModules = {},
                        onDone = { cancelled = true }
                    )
                }
            }
        }

        replaceField(R.string.assignment_title, "Room exercise")
        compose.onNodeWithText(context.getString(R.string.choose_module)).performScrollTo().performClick()
        compose.onNodeWithText(module.name).performClick()
        replaceField(R.string.assignment_description, "Keep this draft")
        replaceField(R.string.assignment_due_date, "2026-12-22")
        compose.onNodeWithText(context.getString(R.string.completed)).performScrollTo().performClick()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText(context.getString(R.string.save)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.cancel)).performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(AssignmentDraft("Room exercise", module.id, "Keep this draft", "2026-12-22", true), saved)
            assertEquals(true, cancelled)
        }
    }

    @Test
    fun cancellingNamedDeleteLeavesTheAssignmentAlone() {
        var deleted = false
        val assignment = Assignment(1L, module.id, "Room exercise", null, today.toEpochDay(), false)
        compose.setContent {
            CampusPlannerTheme(darkTheme = false, dynamicColor = false) {
                AssignmentDetailScreen(
                    assignmentId = assignment.id,
                    data = PlannerData.Ready(listOf(module), listOf(assignment)),
                    write = WriteState.Idle,
                    photos = null,
                    onOpenCamera = {},
                    onRemovePhoto = {},
                    onEdit = {},
                    onSetCompleted = {},
                    onDelete = { deleted = true },
                    clearWrite = {},
                    onBack = {}
                )
            }
        }
        compose.onNodeWithText(context.getString(R.string.delete_assignment)).performScrollTo().performClick()
        compose.onNodeWithText(
            context.getString(R.string.confirm_delete_named_assignment, assignment.title)
        ).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.cancel)).performClick()
        compose.onNodeWithText(assignment.title).performScrollTo().assertIsDisplayed()
        compose.runOnIdle { assertEquals(false, deleted) }
    }

    private fun replaceField(label: Int, value: String) {
        compose.onNode(hasSetTextAction() and hasText(context.getString(label)))
            .performScrollTo()
            .performTextReplacement(value)
    }
}
