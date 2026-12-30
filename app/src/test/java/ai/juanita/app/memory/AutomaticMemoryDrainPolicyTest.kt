package ai.juanita.app.memory

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomaticMemoryDrainPolicyTest {
    @Test
    fun continuesWhenSuccessfulBatchLeavesMorePendingTurns() {
        assertTrue(shouldContinueAutomaticMemoryDrain(8, 5, 2))
        assertTrue(shouldContinueAutomaticMemoryDrain(5, 2, 0))
    }

    @Test
    fun stopsWhenQueueIsEmptyOrDidNotShrink() {
        assertFalse(shouldContinueAutomaticMemoryDrain(3, 0, 1))
        assertFalse(shouldContinueAutomaticMemoryDrain(8, 8, 0))
        assertFalse(shouldContinueAutomaticMemoryDrain(2, 2, 0))
    }

    @Test
    fun stopsAfterFailedBatchEvenWhenQueueStillContainsTurns() {
        assertFalse(shouldContinueAutomaticMemoryDrain(8, 5, -1))
    }
}
