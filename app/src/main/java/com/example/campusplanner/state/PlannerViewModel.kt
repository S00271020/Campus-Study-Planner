package com.example.campusplanner.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusplanner.R
import com.example.campusplanner.data.Assignment
import com.example.campusplanner.data.PlannerRepository
import com.example.campusplanner.data.StudyModule
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal sealed interface PlannerData {
    data object Loading : PlannerData
    data object ReadError : PlannerData
    data class Ready(val modules: List<StudyModule>, val assignments: List<Assignment>) : PlannerData
}

internal sealed interface WriteState {
    data object Idle : WriteState
    data object Saving : WriteState
    data object Saved : WriteState
    data class Failed(val message: Int) : WriteState
}

/** Exposes observable planner data and serialises user-initiated writes. */
internal class PlannerViewModel(private val repository: PlannerRepository) : ViewModel() {
    private val observedData: Flow<PlannerData> = combine(repository.modules, repository.assignments) {
        modules, assignments -> PlannerData.Ready(modules, assignments)
    }

    val data: StateFlow<PlannerData> = observedData.catch { error ->
            Log.e("Planner", "Unable to read planner data", error)
            emit(PlannerData.ReadError)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlannerData.Loading)

    val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDate.now())

    private val mutableWrite = MutableStateFlow<WriteState>(WriteState.Idle)
    val write = mutableWrite.asStateFlow()

    fun clearWrite() {
        if (mutableWrite.value != WriteState.Saving) mutableWrite.value = WriteState.Idle
    }

    fun saveModule(id: Long?, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || mutableWrite.value == WriteState.Saving) return
        write(R.string.error_missing_item) { repository.saveModule(id, trimmed) }
    }

    fun deleteModule(id: Long) =
        write(R.string.error_delete_module) { repository.deleteModule(id) }

    fun saveAssignment(id: Long?, draft: AssignmentDraft): AssignmentValidation {
        val modules = (data.value as? PlannerData.Ready)?.modules.orEmpty()
        val result = validateAssignment(draft, modules.map { it.id }.toSet())
        result.assignment?.let { assignment ->
            write(R.string.error_missing_item) { repository.saveAssignment(id, assignment) }
        }
        return result
    }

    fun setCompleted(id: Long, completed: Boolean) =
        write(R.string.error_missing_item) { repository.setCompleted(id, completed) }

    fun deleteAssignment(id: Long) =
        write(R.string.error_missing_item) { repository.deleteAssignment(id) }

    fun replaceAssignmentPhoto(id: Long, name: String?) =
        write(
            unsuccessfulMessage = R.string.error_photo_save,
            failureMessage = R.string.error_photo_save
        ) { repository.replaceAssignmentPhoto(id, name) }

    private fun write(
        unsuccessfulMessage: Int,
        failureMessage: Int = R.string.error_write,
        action: suspend () -> Boolean
    ) {
        if (mutableWrite.value == WriteState.Saving) return
        mutableWrite.value = WriteState.Saving
        viewModelScope.launch {
            mutableWrite.value = try {
                if (action()) WriteState.Saved else WriteState.Failed(unsuccessfulMessage)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Log.e("Planner", "Unable to save planner changes", error)
                WriteState.Failed(failureMessage)
            }
        }
    }
}
