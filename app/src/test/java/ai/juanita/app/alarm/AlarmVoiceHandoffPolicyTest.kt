package ai.juanita.app.alarm

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmVoiceHandoffPolicyTest {
    @Test
    fun schedulesVoiceOnlyForEnabledNonTestAlarmWithMicrophonePermission() {
        assertTrue(
            AlarmVoiceHandoffPolicy.shouldScheduleMorningVoice(
                testMode = false,
                voiceEnabled = true,
                microphoneGranted = true
            )
        )
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldScheduleMorningVoice(
                testMode = true,
                voiceEnabled = true,
                microphoneGranted = true
            )
        )
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldScheduleMorningVoice(
                testMode = false,
                voiceEnabled = false,
                microphoneGranted = true
            )
        )
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldScheduleMorningVoice(
                testMode = false,
                voiceEnabled = true,
                microphoneGranted = false
            )
        )
    }

    @Test
    fun firstFiveSecondsAreOnlyLeadInAndNotAnInstructionToStopTone() {
        assertEquals(5_000L, AlarmVoiceHandoffPolicy.RINGTONE_LEAD_IN_MS)
        assertEquals(700L, AlarmVoiceHandoffPolicy.OUTPUT_TRANSCRIPT_STOP_DELAY_MS)
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldStopRingingAfterAssistantTranscript(
                isAlarmSession = true,
                isAssistantTranscript = false,
                stopAlreadyScheduled = false
            )
        )
    }

    @Test
    fun stopsOnlyForFirstAssistantOutputOfAnActiveAlarmSession() {
        assertTrue(
            AlarmVoiceHandoffPolicy.shouldStopRingingAfterAssistantTranscript(
                isAlarmSession = true,
                isAssistantTranscript = true,
                stopAlreadyScheduled = false
            )
        )
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldStopRingingAfterAssistantTranscript(
                isAlarmSession = false,
                isAssistantTranscript = true,
                stopAlreadyScheduled = false
            )
        )
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldStopRingingAfterAssistantTranscript(
                isAlarmSession = true,
                isAssistantTranscript = false,
                stopAlreadyScheduled = false
            )
        )
        assertFalse(
            AlarmVoiceHandoffPolicy.shouldStopRingingAfterAssistantTranscript(
                isAlarmSession = true,
                isAssistantTranscript = true,
                stopAlreadyScheduled = true
            )
        )
    }
}
