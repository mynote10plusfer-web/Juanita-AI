package ai.juanita.app.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantSpeechTimingTest {
    @Test
    fun blankOrPunctuationOnlyTranscriptHasNoSpeakingWindow() {
        assertEquals(0L, AssistantSpeechTiming.estimateDurationMs(""))
        assertEquals(0L, AssistantSpeechTiming.estimateDurationMs("... !!!"))
    }

    @Test
    fun speakingWindowHasMinimumGraceForShortUtterances() {
        assertEquals(900L, AssistantSpeechTiming.estimateDurationMs("Ciao"))
    }

    @Test
    fun longerTranscriptGetsLongerSpeakingWindow() {
        val short = AssistantSpeechTiming.estimateDurationMs("Ciao, come stai?")
        val long = AssistantSpeechTiming.estimateDurationMs(
            "Ciao, come stai? Oggi volevo raccontarti una cosa importante che abbiamo deciso insieme."
        )
        assertTrue(long > short)
    }

    @Test
    fun speakingWindowIsBoundedForVeryLongTranscripts() {
        val veryLong = (1..500).joinToString(" ") { "parola" }
        assertEquals(12_000L, AssistantSpeechTiming.estimateDurationMs(veryLong))
    }
}
