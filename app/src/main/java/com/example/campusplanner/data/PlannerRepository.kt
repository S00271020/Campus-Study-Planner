package com.example.campusplanner.data

import com.example.campusplanner.photos.AssignmentPhotoStore
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Keeps database operations in one place for the ViewModel and integration tests. */
internal class PlannerRepository(
    private val dao: PlannerDao,
    private val photos: AssignmentPhotoStore? = null,
    private val onAssignmentChanged: suspend (Long) -> Unit = {}
) {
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
        val savedId = if (id == null) {
            dao.insertAssignment(assignment)
        } else {
            // Edit updates only form columns, leaving the photo reference intact.
            val edited = dao.editAssignment(
                id, assignment.moduleId, assignment.title, assignment.description,
                assignment.dueEpochDay, assignment.completed
            )
            if (edited != 1) return false
            id
        }
        onAssignmentChanged(savedId)
        return true
    }

    suspend fun setCompleted(id: Long, completed: Boolean): Boolean {
        if (dao.setCompleted(id, completed) != 1) return false
        onAssignmentChanged(id)
        return true
    }

    suspend fun deleteAssignment(id: Long): Boolean {
        val removed = withContext(NonCancellable) {
            val assignment = dao.removeAssignment(id) ?: return@withContext false
            photos?.discard(assignment.photoPath)
            true
        }
        if (!removed) return false
        onAssignmentChanged(id)
        return true
    }

    /** Takes ownership of a captured file and retires the old photo after the write commits. */
    suspend fun replaceAssignmentPhoto(id: Long, name: String?): Boolean = withContext(NonCancellable) {
        val store = photos ?: return@withContext false
        val previous = try {
            if (name == null || store.hasCapture(name)) dao.replaceAssignmentPhoto(id, name) else null
        } catch (error: Exception) {
            store.discard(name)
            throw error
        }
        if (previous == null) {
            store.discard(name)
            return@withContext false
        }
        if (previous.photoPath != name) store.discard(previous.photoPath)
        true
    }
}
