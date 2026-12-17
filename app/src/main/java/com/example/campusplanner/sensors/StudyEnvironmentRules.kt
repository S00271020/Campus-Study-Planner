package com.example.campusplanner.sensors

import kotlin.math.roundToInt
import kotlin.math.sqrt

internal data class LightFeedback(val lux: Int, val isDim: Boolean)

internal fun lightFeedback(lux: Float): LightFeedback? {
    if (!lux.isFinite() || lux < 0f) return null
    val roundedLux = lux.roundToInt()
    return LightFeedback(roundedLux, isDim = roundedLux < 150)
}

internal data class Acceleration(val x: Float, val y: Float, val z: Float, val timestampNanos: Long)

internal enum class MotionFeedback { Still, Moving }

/** Filters gravity and briefly changing acceleration before changing the focus prompt. */
internal class MotionFeedbackFilter {
    private var lastTimestamp: Long? = null
    private var gravityX = 0.0
    private var gravityY = 0.0
    private var gravityZ = 0.0
    private var motion = 0.0
    private var transitionStarted: Long? = null
    private var feedback = MotionFeedback.Still

    fun update(sample: Acceleration): MotionFeedback? {
        val (x, y, z, timestamp) = sample
        if (!x.isFinite() || !y.isFinite() || !z.isFinite()) return null
        val previous = lastTimestamp
        if (previous != null && timestamp <= previous) return null
        lastTimestamp = timestamp
        if (previous == null || timestamp - previous > MAX_SAMPLE_GAP_NANOS) {
            // Seed from the live vector so gravity alone does not count as a jolt at startup.
            gravityX = x.toDouble()
            gravityY = y.toDouble()
            gravityZ = z.toDouble()
            motion = 0.0
            transitionStarted = null
            feedback = MotionFeedback.Still
            return null
        }

        val seconds = (timestamp - previous) / 1_000_000_000.0
        val gravityWeight = seconds / (0.65 + seconds)
        gravityX += (x - gravityX) * gravityWeight
        gravityY += (y - gravityY) * gravityWeight
        gravityZ += (z - gravityZ) * gravityWeight
        val dx = x - gravityX
        val dy = y - gravityY
        val dz = z - gravityZ
        val acceleration = sqrt(dx * dx + dy * dy + dz * dz)
        motion += (acceleration - motion) * (seconds / (0.25 + seconds))

        val moving = feedback == MotionFeedback.Moving
        val crossesThreshold = if (moving) motion <= 0.45 else motion >= 1.2
        if (crossesThreshold) {
            val since = transitionStarted ?: timestamp.also { transitionStarted = it }
            val holdNanos = if (moving) 800_000_000L else 500_000_000L
            if (timestamp - since >= holdNanos) {
                feedback = if (moving) MotionFeedback.Still else MotionFeedback.Moving
                transitionStarted = null
            }
        } else {
            transitionStarted = null
        }
        return feedback
    }

    private companion object {
        const val MAX_SAMPLE_GAP_NANOS = 500_000_000L
    }
}
