package com.example.campusplanner.state

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusplanner.sensors.LightFeedback
import com.example.campusplanner.sensors.MotionFeedback
import com.example.campusplanner.sensors.MotionFeedbackFilter
import com.example.campusplanner.sensors.StudyEnvironmentSensors
import com.example.campusplanner.sensors.lightFeedback
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal sealed interface SensorFeedback<out T> {
    data object Unavailable : SensorFeedback<Nothing>
    data object Failed : SensorFeedback<Nothing>
    data object Waiting : SensorFeedback<Nothing>
    data class Live<T>(val value: T) : SensorFeedback<T>
}

internal enum class FocusSessionStatus { Idle, Running, Finished }

internal data class StudyEnvironmentState(
    val light: SensorFeedback<LightFeedback>,
    val motion: SensorFeedback<MotionFeedback>,
    val session: FocusSessionStatus = FocusSessionStatus.Idle,
    val elapsedSeconds: Long = 0
)

/** Keeps session state across rotation and owns subscriptions while the screen is resumed. */
internal class StudyEnvironmentViewModel(private val sensors: StudyEnvironmentSensors) : ViewModel() {
    private val initialLight = if (sensors.hasLight) SensorFeedback.Waiting else SensorFeedback.Unavailable
    private val initialMotion = if (sensors.hasAccelerometer) SensorFeedback.Waiting else SensorFeedback.Unavailable
    private val mutableState = MutableStateFlow(StudyEnvironmentState(initialLight, initialMotion))
    val state = mutableState.asStateFlow()

    private var resumed = false
    private var lightListener: AutoCloseable? = null
    private var motionListener: AutoCloseable? = null
    private var sessionStartedAt: Long? = null
    private var timer: Job? = null

    fun resume() {
        if (resumed) return
        resumed = true
        if (sensors.hasLight) {
            lightListener = sensors.observeLight { lux ->
                lightFeedback(lux)?.let { feedback ->
                    mutableState.update { it.copy(light = SensorFeedback.Live(feedback)) }
                }
            }
            if (lightListener == null) mutableState.update { it.copy(light = SensorFeedback.Failed) }
        }
        if (sessionStartedAt != null) resumeSession()
    }

    fun pause() {
        resumed = false
        lightListener?.close()
        lightListener = null
        stopSessionMonitoring()
        mutableState.update { it.copy(light = initialLight) }
    }

    fun startSession() {
        if (sessionStartedAt != null) return
        sessionStartedAt = SystemClock.elapsedRealtime()
        mutableState.update { it.copy(session = FocusSessionStatus.Running, elapsedSeconds = 0) }
        if (resumed) resumeSession()
    }

    fun stopSession() {
        val startedAt = sessionStartedAt ?: return
        sessionStartedAt = null
        stopSessionMonitoring()
        mutableState.update {
            it.copy(session = FocusSessionStatus.Finished, elapsedSeconds = elapsedSeconds(startedAt))
        }
    }

    private fun resumeSession() {
        val startedAt = sessionStartedAt ?: return
        if (sensors.hasAccelerometer) {
            // A new subscription must establish a new gravity baseline.
            val filter = MotionFeedbackFilter()
            motionListener = sensors.observeMotion { sample ->
                val feedback = filter.update(sample) ?: return@observeMotion
                mutableState.update { it.copy(motion = SensorFeedback.Live(feedback)) }
            }
            if (motionListener == null) mutableState.update { it.copy(motion = SensorFeedback.Failed) }
        }
        timer = viewModelScope.launch {
            while (isActive) {
                mutableState.update { it.copy(elapsedSeconds = elapsedSeconds(startedAt)) }
                delay(1_000)
            }
        }
    }

    private fun stopSessionMonitoring() {
        motionListener?.close()
        motionListener = null
        timer?.cancel()
        timer = null
        mutableState.update { it.copy(motion = initialMotion) }
    }

    private fun elapsedSeconds(startedAt: Long) = (SystemClock.elapsedRealtime() - startedAt) / 1_000

    override fun onCleared() = pause()
}
