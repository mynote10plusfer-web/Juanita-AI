package ai.juanita.app.presence

import org.junit.Assert.assertEquals
import org.junit.Test

class AlarmLiveIdlePolicyTest {
    @Test
    fun allowsNinetySecondsAfterLastRecognizedVoiceActivity() {
        assertEquals(
            54_000L,
            AlarmLiveIdlePolicy.remainingTimeoutMillis(10_000L, 28_000L, 64_000L)
        )
    }

    @Test
    fun refreshesIdleWindowWhenAnotherTurnIsRecognized() {
        assertEquals(
            90_000L,
            AlarmLiveIdlePolicy.remainingTimeoutMillis(10_000L, 50_000L, 50_000L)
        )
    }

    @Test
    fun allowsLongMultiSectionBriefingBeyondFormerThreeMinuteCeiling() {
        assertEquals(
            90_000L,
            AlarmLiveIdlePolicy.remainingTimeoutMillis(1_000L, 241_000L, 241_000L)
        )
    }

    @Test
    fun tenMinuteSafetyCeilingWinsEvenWhenVoiceActivityContinues() {
        assertEquals(
            0L,
            AlarmLiveIdlePolicy.remainingTimeoutMillis(1_000L, 601_000L, 601_000L)
        )
    }

    @Test
    fun neverReturnsNegativeDelay() {
        assertEquals(
            0L,
            AlarmLiveIdlePolicy.remainingTimeoutMillis(0L, 0L, 120_000L)
        )
    }
}
