package com.example.campusplanner.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.campusplanner.R
import com.example.campusplanner.reminders.DeadlineNotifications

@Composable
internal fun DeadlineReminderControl(onPermissionGranted: () -> Unit) {
    val context = LocalContext.current
    val notifications = remember(context) { DeadlineNotifications(context) }
    var enabled by remember { mutableStateOf(notifications.isEnabled()) }
    var askedForPermission by rememberSaveable { mutableStateOf(false) }
    val requestPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        enabled = notifications.isEnabled()
        if (granted) onPermissionGranted()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        enabled = notifications.isEnabled()
    }
    if (enabled) return

    val canRequest = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        !askedForPermission &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

    Text(stringResource(R.string.deadline_notifications_off))
    TextButton(onClick = {
        if (canRequest) {
            askedForPermission = true
            requestPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            )
        }
    }) {
        Text(stringResource(
            if (canRequest) R.string.deadline_notifications_enable else R.string.deadline_notifications_settings
        ))
    }
}
