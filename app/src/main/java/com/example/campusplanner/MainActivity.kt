package com.example.campusplanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusplanner.data.PlannerDatabase
import com.example.campusplanner.data.PlannerRepository
import com.example.campusplanner.state.PlannerViewModel
import com.example.campusplanner.ui.navigation.PlannerNavHost
import com.example.campusplanner.ui.theme.CampusPlannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CampusPlannerTheme {
                val planner: PlannerViewModel = viewModel {
                    PlannerViewModel(PlannerRepository(PlannerDatabase.get(applicationContext).plannerDao()))
                }
                PlannerNavHost(planner)
            }
        }
    }
}
