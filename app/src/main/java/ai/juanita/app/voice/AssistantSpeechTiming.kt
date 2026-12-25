package ai.juanita.app.voice

import kotlin.math.ceil

/**
 * Estimates how long a transcript segment is likely to be spoken.
 *
 * Gemini Live's native audio API currently exposes transcription callbacks but not
 * the rendered playback PCM timeline. This estimate keeps the visual speaking state
 * alive across longer utterances without opening a second audio capture/playback path.
 * It is an animation fallback, not audio-accurate lip synchronization.
 */
internal object AssistantSpeechTiming {
    private const val WORDS_PER_SECOND = 2.7
    private const val STARTUP_GRACE_MS = 350L
    private const val MIN_WINDOW_MS = 900L
    private const val MAX_WINDOW_MS = 12_000L

    fun estimateDurationMs(transcript: String): Long {
        val wordCount = Regex("""[\\p{L}\\p{N}]+(?:['’][\\p{L}]+)?""")
            .findAll(transcript)
            .count()
        if (wordCount == 0) return 0L

        val estimated = ceil(wordCount / WORDS_PER_SECOND * 1_000.0).toLong() + STARTUP_GRACE_MS
        return estimated.coerceIn(MIN_WINDOW_MS, MAX_WINDOW_MS)
    }
}
