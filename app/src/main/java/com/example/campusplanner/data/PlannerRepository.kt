package com.example.campusplanner.data

/** Keeps database operations in one place for the ViewModel and integration tests. */
internal class PlannerRepository(private val dao: PlannerDao) {
    val modules = dao.observeModules()
    val assignments = dao.observeAssignments()

    suspend fun saveModule(id: Long?, name: String): Boolean {
        return if (id == null) {
            dao.insertModule(StudyModule(name = name))
            true
        } else {
            dao.renameModule(id, name) == 1
        }
    }

    suspend fun deleteModule(id: Long): Boolean = dao.deleteUnusedModule(id) == 1

    suspend fun saveAssignment(id: Long?, assignment: Assignment): Boolean {
        return if (id == null) {
            dao.insertAssignment(assignment)
            true
        } else {
            // Edit updates only form columns, leaving the photo reference intact.
            dao.editAssignment(
                id, assignment.moduleId, assignment.title, assignment.description,
                assignment.dueEpochDay, assignment.completed
            ) == 1
        }
    }

    suspend fun setCompleted(id: Long, completed: Boolean): Boolean =
        dao.setCompleted(id, completed) == 1

    suspend fun deleteAssignment(id: Long): Boolean = dao.deleteAssignment(id) == 1
}
