package ai.juanita.app.avatar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveFaceMotionEngineTest {
    @Test
    fun sameSeedAndTimelineProduceSameMotion() {
        val first = LiveFaceMotionEngine(seed = 42)
        val second = LiveFaceMotionEngine(seed = 42)
        for (time in 0L..8_000L step 40L) {
            assertEquals(first.step(time, speaking = time in 2_000L..5_000L),
                second.step(time, speaking = time in 2_000L..5_000L))
        }
    }

    @Test
    fun idleMouthRemainsClosed() {
        val engine = LiveFaceMotionEngine(seed = 7)
        val states = (0L..4_000L step 40L).map { engine.step(it, speaking = false) }
        assertTrue(states.all { it.mouthOpen == 0f })
    }

    @Test
    fun speechCreatesChangingSmoothedMouthMovement() {
        val engine = LiveFaceMotionEngine(seed = 9)
        val states = (0L..2_000L step 40L).map { engine.step(it, speaking = true) }
        val values = states.map { it.mouthOpen }
        assertTrue(values.any { it > 0.05f })
        assertTrue(values.distinct().size > 8)
        assertTrue(values.all { it in 0f..1f })
    }

    @Test
    fun mouthClosesAfterSpeechStops() {
        val engine = LiveFaceMotionEngine(seed = 11)
        (0L..1_200L step 40L).forEach { engine.step(it, speaking = true) }
        val closing = (1_240L..1_800L step 40L).map { engine.step(it, speaking = false).mouthOpen }
        assertTrue(closing.last() < 0.01f)
        assertEquals(0f, closing.last(), 0.01f)
    }

    @Test
    fun blinkAndGazeStayWithinSafeRanges() {
        val engine = LiveFaceMotionEngine(seed = 17)
        val states = (0L..12_000L step 20L).map { engine.step(it, speaking = false) }
        assertTrue(states.all { it.blink in 0.06f..1f })
        assertTrue(states.all { it.blinkLeft in 0.06f..1f && it.blinkRight in 0.06f..1f })
        assertTrue(states.all { it.gazeX in -0.035f..0.035f })
        assertTrue(states.all { it.gazeY in -0.0225f..0.0225f })
        assertTrue(states.all { it.gazeLeftX in -0.035f..0.035f && it.gazeRightX in -0.035f..0.035f })
        assertTrue(states.all { it.gazeLeftY in -0.0225f..0.0225f && it.gazeRightY in -0.0225f..0.0225f })
        assertTrue(states.any { it.blinkLeft < 0.2f || it.blinkRight < 0.2f })
    }
}

    @Test
    fun eyesBlinkAndLookIndependently() {
        val engine = LiveFaceMotionEngine(seed = 2026)
        val states = (0L..12_000L step 20L).map { engine.step(it, speaking = false) }
        assertTrue("Left and right blinks must not be locked together", states.any {
            kotlin.math.abs(it.blinkLeft - it.blinkRight) > 0.15f
        })
        assertTrue("Left and right gaze must have independent targets", states.any {
            kotlin.math.abs(it.gazeLeftX - it.gazeRightX) > 0.004f ||
                kotlin.math.abs(it.gazeLeftY - it.gazeRightY) > 0.004f
        })
    }
