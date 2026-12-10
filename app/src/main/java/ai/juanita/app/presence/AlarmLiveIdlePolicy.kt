package ai.juanita.app.presence

/**
 * Battery guard for the optional Gemini Live conversation after an alarm briefing.
 * It is deliberately separate from the persistent offline wake-word listener.
 *
 * Live output transcription can arrive before the corresponding audio has finished
 * playing. These deliberately generous limits avoid treating a transcript callback
 * as proof that the user has heard the complete spoken briefing.
 */
object AlarmLiveIdlePolicy {
    /** Grace period after the last recognized turn before closing alarm Live. */
    const val IDLE_TIMEOUT_MS = 90_000L

    /** Safety ceiling: long multi-section briefings must not be cut off after 3 minutes. */
    const val MAX_SESSION_MS = 10 * 60 * 1_000L

    fun remainingTimeoutMillis(
        startedAtElapsedRealtime: Long,
        lastVoiceActivityElapsedRealtime: Long,
        nowElapsedRealtime: Long
    ): Long {
        val idleDeadline = lastVoiceActivityElapsedRealtime + IDLE_TIMEOUT_MS
        val absoluteDeadline = startedAtElapsedRealtime + MAX_SESSION_MS
        return (minOf(idleDeadline, absoluteDeadline) - nowElapsedRealtime).coerceAtLeast(0L)
    }
}
