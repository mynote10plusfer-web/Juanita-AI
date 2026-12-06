package ai.juanita.app.alarm

/**
 * Pure policy for the morning alarm-to-Live handoff.
 *
 * The initial tone duration is a minimum audible lead-in, not a deadline for
 * Gemini connectivity. The alarm stays active until the first assistant output.
 */
internal object AlarmVoiceHandoffPolicy {
    const val RINGTONE_LEAD_IN_MS = 5_000L
    const val OUTPUT_TRANSCRIPT_STOP_DELAY_MS = 700L

    fun shouldScheduleMorningVoice(
        testMode: Boolean,
        voiceEnabled: Boolean,
        microphoneGranted: Boolean
    ): Boolean = !testMode && voiceEnabled && microphoneGranted

    fun shouldStopRingingAfterAssistantTranscript(
        isAlarmSession: Boolean,
        isAssistantTranscript: Boolean,
        stopAlreadyScheduled: Boolean
    ): Boolean = isAlarmSession && isAssistantTranscript && !stopAlreadyScheduled
}
