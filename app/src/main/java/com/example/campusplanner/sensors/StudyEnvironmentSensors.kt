package com.example.campusplanner.sensors

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.Log

/** Registers each sensor independently and delivers its readings on the main thread. */
internal class StudyEnvironmentSensors(context: Context) {
    private val manager = context.getSystemService(SensorManager::class.java)
    private val light = manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val acceleration = manager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val handler = Handler(Looper.getMainLooper())

    val hasLight: Boolean get() = light != null
    val hasAccelerometer: Boolean get() = acceleration != null

    fun observeLight(onLux: (Float) -> Unit): AutoCloseable? = observe(light) { event ->
        onLux(event.values[0])
    }

    fun observeMotion(onAcceleration: (Acceleration) -> Unit): AutoCloseable? =
        observe(acceleration) { event ->
            val values = event.values
            onAcceleration(Acceleration(values[0], values[1], values[2], event.timestamp))
        }

    private fun observe(sensor: Sensor?, onEvent: (SensorEvent) -> Unit): AutoCloseable? {
        val sensorManager = manager ?: return null
        if (sensor == null) return null

        var active = true
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (active) onEvent(event)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        val registered = try {
            sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI, handler)
        } catch (error: RuntimeException) {
            Log.w("StudyEnvironment", "Could not register sensor ${sensor.type}", error)
            false
        }
        if (!registered) return null

        return AutoCloseable {
            active = false
            sensorManager.unregisterListener(listener)
        }
    }
}
