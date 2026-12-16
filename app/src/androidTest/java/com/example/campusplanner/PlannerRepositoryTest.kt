package com.example.campusplanner

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.campusplanner.data.Assignment
import com.example.campusplanner.data.PlannerDatabase
import com.example.campusplanner.data.PlannerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class PlannerRepositoryTest {
    private lateinit var database: PlannerDatabase
    private lateinit var repository: PlannerRepository

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, PlannerDatabase::class.java).build()
        repository = PlannerRepository(database.plannerDao())
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun managesAssignmentsAndProtectsReferencedModule() = runBlocking {
        assertTrue(repository.saveModule(null, "Databases"))
        val module = repository.modules.first().single()
        assertTrue(repository.saveModule(module.id, "Data management"))
        assertEquals("Data management", repository.modules.first().single().name)

        val draft = Assignment(
            moduleId = module.id,
            title = "Lab",
            description = null,
            dueEpochDay = 21_000,
            completed = false,
            photoPath = "note.jpg"
        )
        assertTrue(repository.saveAssignment(null, draft))
        val assignment = repository.assignments.first().single()
        assertFalse(repository.deleteModule(module.id))

        assertTrue(repository.saveAssignment(assignment.id, draft.copy(title = "Final lab", photoPath = null)))
        assertTrue(repository.setCompleted(assignment.id, true))
        val updated = repository.assignments.first().single()
        assertEquals("Final lab", updated.title)
        assertEquals("note.jpg", updated.photoPath)
        assertTrue(updated.completed)

        assertTrue(repository.deleteAssignment(assignment.id))
        assertTrue(repository.assignments.first().isEmpty())
        assertTrue(repository.deleteModule(module.id))
        assertTrue(repository.modules.first().isEmpty())
    }
}
