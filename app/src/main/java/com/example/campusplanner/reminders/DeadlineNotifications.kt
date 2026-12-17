package com.example.campusplanner.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.campusplanner.MainActivity
import com.example.campusplanner.R
import com.example.campusplanner.data.Assignment

/** Owns the deadline channel and the notifications belonging to it. */
internal class DeadlineNotifications(private val context: Context) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val compat = NotificationManagerCompat.from(context)

    fun isEnabled(): Boolean {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.deadline_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        return compat.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun post(assignment: Assignment): Boolean {
        if (!isEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return false

        val openPlanner = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_deadline_reminder)
            .setContentTitle(context.getString(R.string.deadline_notification_title))
            .setContentText(assignment.title)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(openPlanner)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .build()

        return try {
            compat.notify(reminderName(assignment.id), NOTIFICATION_ID, notification)
            true
        } catch (_: SecurityException) {
            // Permission can change between the checks and the post.
            false
        }
    }

    fun cancel(assignmentId: Long) {
        compat.cancel(reminderName(assignmentId), NOTIFICATION_ID)
    }

    private companion object {
        const val CHANNEL_ID = "assignment_deadlines"
        const val NOTIFICATION_ID = 1
    }
}
