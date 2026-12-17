package com.example.campusplanner.reminders

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.await
import androidx.work.workDataOf
import com.example.campusplanner.data.PlannerDao
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Reconciles WorkManager with Room after an assignment changes or the app resumes. */
internal class DeadlineReminderScheduler(
    private val context: Context,
    private val dao: PlannerDao
) {
    private val work = WorkManager.getInstance(context)
    private val notifications = DeadlineNotifications(context)
    private val mutex = Mutex()

    suspend fun reconcile() = reportFailures {
        for (assignment in dao.observeAssignments().first()) {
            sync(assignment.id)
        }
    }

    suspend fun sync(assignmentId: Long) = reportFailures {
        mutex.withLock {
            val name = reminderName(assignmentId)
            val assignment = dao.findAssignment(assignmentId)
            val delay = assignment?.let {
                deadlineReminderDelay(LocalDate.ofEpochDay(it.dueEpochDay), it.completed, ZonedDateTime.now())
            }
            if (assignment == null || delay == null) {
                work.cancelUniqueWork(name).await()
                notifications.cancel(assignmentId)
                return@withLock
            }

            val dateTag = "due-day:${assignment.dueEpochDay}"
            val existing = work.getWorkInfosForUniqueWorkFlow(name).first()
            val alreadyHandled = existing.any { dateTag in it.tags && isHandled(it) }
            // Keep an unchanged request, including a reminder already delivered for that due day.
            if (alreadyHandled) return@withLock

            val request = OneTimeWorkRequestBuilder<DeadlineReminderWorker>()
                .setInputData(workDataOf(ASSIGNMENT_ID to assignmentId, DUE_DAY to assignment.dueEpochDay))
                .setInitialDelay(delay)
                .addTag(dateTag)
                .build()
            if (existing.any { !it.state.isFinished }) work.cancelUniqueWork(name).await()
            notifications.cancel(assignmentId)
            work.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request).await()
        }
    }

    private fun isHandled(info: WorkInfo): Boolean {
        if (!info.state.isFinished) return true
        if (info.state != WorkInfo.State.SUCCEEDED) return false
        return when (info.outputData.getString(OUTCOME)) {
            POSTED -> true
            NOTIFICATIONS_DISABLED -> !notifications.isEnabled()
            else -> false
        }
    }

    private suspend fun reportFailures(action: suspend () -> Unit) {
        try {
            action()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            // The assignment is already saved. Reconciliation can retry scheduling on resume.
            Log.w("DeadlineReminders", "Could not reconcile deadline reminders", error)
        }
    }
}

internal fun reminderName(assignmentId: Long) = "assignment-deadline-$assignmentId"

internal const val ASSIGNMENT_ID = "assignment_id"
internal const val DUE_DAY = "due_day"
internal const val OUTCOME = "outcome"
internal const val POSTED = "posted"
internal const val NOTIFICATIONS_DISABLED = "notifications_disabled"
