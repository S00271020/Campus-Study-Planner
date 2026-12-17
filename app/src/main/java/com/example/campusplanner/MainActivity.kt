package com.example.campusplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusplanner.data.PlannerDatabase
import com.example.campusplanner.data.PlannerRepository
import com.example.campusplanner.photos.AssignmentPhotoStore
import com.example.campusplanner.reminders.DeadlineReminderScheduler
import com.example.campusplanner.state.PlannerViewModel
import com.example.campusplanner.ui.navigation.PlannerNavHost
import com.example.campusplanner.ui.screens.DeadlineReminderControl
import com.example.campusplanner.ui.theme.CampusPlannerTheme
import java.io.File
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val dao by lazy { PlannerDatabase.get(applicationContext).plannerDao() }
    private val reminders by lazy { DeadlineReminderScheduler(applicationContext, dao) }
    private val photos by lazy { AssignmentPhotoStore(File(noBackupFilesDir, "assignment-photos")) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusPlannerTheme {
                val planner: PlannerViewModel = viewModel {
                    PlannerViewModel(PlannerRepository(dao, photos, reminders::sync))
                }
                PlannerNavHost(planner, photos) {
                    DeadlineReminderControl(onPermissionGranted = ::reconcileReminders)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        reconcileReminders()
    }

    private fun reconcileReminders() {
        lifecycleScope.launch { reminders.reconcile() }
    }
}
