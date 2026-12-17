package com.example.campusplanner.reminders

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.campusplanner.data.PlannerDatabase
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Delivers a reminder only if the stored assignment still matches this request. */
internal class DeadlineReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getLong(ASSIGNMENT_ID, 0L)
        val dueDay = inputData.getLong(DUE_DAY, Long.MIN_VALUE)
        if (id <= 0L || dueDay == Long.MIN_VALUE) {
            return Result.failure(workDataOf(OUTCOME to "invalid_input"))
        }
        return try {
            val assignment = PlannerDatabase.get(applicationContext).plannerDao().findAssignment(id)
            when {
                assignment == null || assignment.completed || assignment.dueEpochDay != dueDay ->
                    finished("assignment_changed")
                LocalDate.now().toEpochDay() != dueDay ->
                    finished("outside_due_day")
                else -> {
                    currentCoroutineContext().ensureActive()
                    val posted = DeadlineNotifications(applicationContext).post(assignment)
                    finished(if (posted) POSTED else NOTIFICATIONS_DISABLED)
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w("DeadlineReminders", "Deadline worker could not finish", error)
            if (runAttemptCount < 2) Result.retry() else Result.failure(workDataOf(OUTCOME to "worker_failed"))
        }
    }

    private fun finished(outcome: String) = Result.success(workDataOf(OUTCOME to outcome))
}
