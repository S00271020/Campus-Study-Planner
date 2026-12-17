package com.example.campusplanner

import com.example.campusplanner.sensors.Acceleration
import com.example.campusplanner.sensors.LightFeedback
import com.example.campusplanner.sensors.MotionFeedback
import com.example.campusplanner.sensors.MotionFeedbackFilter
import com.example.campusplanner.sensors.lightFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyEnvironmentRulesTest {
    @Test
    fun lightUsesRoundedLuxAndKeepsZeroAsAReading() {
        assertEquals(LightFeedback(0, isDim = true), lightFeedback(0f))
        assertEquals(LightFeedback(149, isDim = true), lightFeedback(149.4f))
        assertEquals(LightFeedback(150, isDim = false), lightFeedback(149.8f))
        assertNull(lightFeedback(Float.NaN))
        assertNull(lightFeedback(-1f))
    }

    @Test
    fun gravityAndAShortJoltDoNotTriggerMovement() {
        val filter = MotionFeedbackFilter()
        assertNull(filter.update(sampleAt(0)))
        val readings = (1..25).map { tick ->
            filter.update(sampleAt(tick, x = if (tick == 5) 10f else 0f))
        }
        assertTrue(readings.all { it == MotionFeedback.Still })
    }

    @Test
    fun sustainedMovementPromptsThenSettlesAfterStillness() {
        val filter = MotionFeedbackFilter()
        filter.update(sampleAt(0))
        val movingReadings = (1..28).map { tick ->
            filter.update(sampleAt(tick, x = if (tick % 2 == 0) 3.5f else -3.5f))
        }
        assertEquals(MotionFeedback.Still, movingReadings[4])
        assertEquals(MotionFeedback.Moving, movingReadings.last())

        val recoveryReadings = (29..68).map { tick -> filter.update(sampleAt(tick)) }
        assertEquals(MotionFeedback.Moving, recoveryReadings.first())
        assertEquals(MotionFeedback.Still, recoveryReadings.last())
    }

    @Test
    fun gapResetsTheFilterAndSamplesOutOfOrderAreIgnored() {
        val filter = MotionFeedbackFilter()
        filter.update(sampleAt(0))
        for (tick in 1..28) filter.update(sampleAt(tick, x = if (tick % 2 == 0) 4f else -4f))
        assertNull(filter.update(sampleAt(27)))
        assertNull(filter.update(sampleAt(28)))
        assertNull(filter.update(sampleAt(70)))
        assertEquals(MotionFeedback.Still, filter.update(sampleAt(71)))
    }

    private fun sampleAt(tick: Int, x: Float = 0f) = Acceleration(
        x = x,
        y = 0f,
        z = 9.81f,
        timestampNanos = tick * 50_000_000L
    )
}
