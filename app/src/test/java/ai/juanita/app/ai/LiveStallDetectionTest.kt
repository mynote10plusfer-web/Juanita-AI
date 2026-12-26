package ai.juanita.app.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveStallDetectionTest {
    @Test
    fun doesNotRecoverWhenThereHasBeenNoUserInput() {
        assertFalse(
            GeminiLiveAssistant.shouldRecoverForMissingResponse(
                lastInputAtElapsedMs = 0L,
                lastOutputAtElapsedMs = 0L,
                nowElapsedMs = 120_000L
            )
        )
    }

    @Test
    fun doesNotRecoverWhileTheUserTurnIsStillWithinGracePeriod() {
        assertFalse(
            GeminiLiveAssistant.shouldRecoverForMissingResponse(
                lastInputAtElapsedMs = 10_000L,
                lastOutputAtElapsedMs = 0L,
                nowElapsedMs = 10_000L + GeminiLiveAssistant.LIVE_NO_RESPONSE_TIMEOUT_MS - 1L
            )
        )
    }

    @Test
    fun recoversWhenAUserTurnHasNoAssistantTranscriptionForTheFullTimeout() {
        assertTrue(
            GeminiLiveAssistant.shouldRecoverForMissingResponse(
                lastInputAtElapsedMs = 10_000L,
                lastOutputAtElapsedMs = 0L,
                nowElapsedMs = 10_000L + GeminiLiveAssistant.LIVE_NO_RESPONSE_TIMEOUT_MS
            )
        )
    }

    @Test
    fun doesNotRecoverAfterAssistantHasStartedResponding() {
        assertFalse(
            GeminiLiveAssistant.shouldRecoverForMissingResponse(
                lastInputAtElapsedMs = 10_000L,
                lastOutputAtElapsedMs = 10_001L,
                nowElapsedMs = 120_000L
            )
        )
    }

    @Test
    fun doesNotRecoverIfClockValuePrecedesTheInputTimestamp() {
        assertFalse(
            GeminiLiveAssistant.shouldRecoverForMissingResponse(
                lastInputAtElapsedMs = 20_000L,
                lastOutputAtElapsedMs = 0L,
                nowElapsedMs = 19_000L
            )
        )
    }
}
