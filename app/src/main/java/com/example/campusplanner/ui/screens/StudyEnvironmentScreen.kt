package com.example.campusplanner.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.campusplanner.R
import com.example.campusplanner.sensors.LightFeedback
import com.example.campusplanner.sensors.MotionFeedback
import com.example.campusplanner.sensors.StudyEnvironmentSensors
import com.example.campusplanner.state.FocusSessionStatus
import com.example.campusplanner.state.SensorFeedback
import com.example.campusplanner.state.StudyEnvironmentViewModel

@Composable
internal fun StudyEnvironmentScreen(onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val model: StudyEnvironmentViewModel = viewModel {
        StudyEnvironmentViewModel(StudyEnvironmentSensors(context))
    }
    val state by model.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(model) {
        model.resume()
        onPauseOrDispose { model.pause() }
    }

    val running = state.session == FocusSessionStatus.Running
    PlannerScreen(title = stringResource(R.string.study_environment), onBack = onBack) {
        Text(stringResource(R.string.focus_session), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.focus_elapsed, state.elapsedSeconds / 60, state.elapsedSeconds % 60))
        if (state.session == FocusSessionStatus.Finished) {
            Text(stringResource(R.string.focus_session_finished))
        }
        if (running) {
            Action(R.string.stop_focus_session, model::stopSession)
        } else {
            Action(R.string.start_focus_session, model::startSession)
        }

        Text(stringResource(R.string.ambient_light), style = MaterialTheme.typography.titleMedium)
        LightStatus(state.light)

        Text(stringResource(R.string.device_movement), style = MaterialTheme.typography.titleMedium)
        MotionStatus(state.motion, running)
    }
}

@Composable
private fun LightStatus(feedback: SensorFeedback<LightFeedback>) {
    when (feedback) {
        SensorFeedback.Unavailable -> Text(stringResource(R.string.light_unavailable))
        SensorFeedback.Failed -> Text(stringResource(R.string.light_failed))
        SensorFeedback.Waiting -> Text(stringResource(R.string.light_waiting))
        is SensorFeedback.Live -> {
            Text(stringResource(R.string.light_lux, feedback.value.lux))
            Text(stringResource(if (feedback.value.isDim) R.string.light_dim else R.string.light_sufficient))
        }
    }
}

@Composable
private fun MotionStatus(feedback: SensorFeedback<MotionFeedback>, running: Boolean) {
    val message = if (!running && feedback != SensorFeedback.Unavailable) {
        R.string.motion_inactive
    } else when (feedback) {
        SensorFeedback.Unavailable -> R.string.motion_unavailable
        SensorFeedback.Failed -> R.string.motion_failed
        SensorFeedback.Waiting -> R.string.motion_waiting
        is SensorFeedback.Live -> when (feedback.value) {
            MotionFeedback.Moving -> R.string.motion_detected
            MotionFeedback.Still -> R.string.motion_still
        }
    }
    Text(stringResource(message))
}
