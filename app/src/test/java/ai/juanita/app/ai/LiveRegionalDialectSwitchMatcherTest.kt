package ai.juanita.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveRegionalDialectSwitchMatcherTest {
    @Test
    fun recognizesSicilianRequestsIncludingSpokenVariant() {
        assertEquals("Sicilian", LiveRegionalDialectSwitchMatcher.match("Parla in dialetto siciliano")?.variety)
        assertEquals("Sicilian", LiveRegionalDialectSwitchMatcher.match("Parrami in sicilianu")?.variety)
        assertEquals("Catanese", LiveRegionalDialectSwitchMatcher.match("Parla nel dialetto catanese")?.variety)
        assertEquals("X", LiveRegionalDialectSwitchMatcher.match("Speak in the X dialect")?.variety)
    }

    @Test
    fun recognizesOtherItalianRegionalVarieties() {
        assertEquals("Neapolitan", LiveRegionalDialectSwitchMatcher.match("Parla napoletano")?.variety)
        assertEquals("Ligurian / Genovese", LiveRegionalDialectSwitchMatcher.match("Parla in dialetto ligure")?.variety)
        assertEquals("Venetian", LiveRegionalDialectSwitchMatcher.match("Speak Venetian")?.variety)
    }

    @Test
    fun recognizesMoravianAndInternationalRegionalVarieties() {
        assertEquals("Moravian Czech", LiveRegionalDialectSwitchMatcher.match("Parla ceco moravo")?.variety)
        assertEquals("Moravian Czech", LiveRegionalDialectSwitchMatcher.match("Mluv moravsky")?.variety)
        assertEquals("Bavarian German", LiveRegionalDialectSwitchMatcher.match("Speak Bavarian German")?.variety)
        assertEquals("Andalusian Spanish", LiveRegionalDialectSwitchMatcher.match("Speak Andalusian Spanish")?.variety)
        assertEquals("Quebec French", LiveRegionalDialectSwitchMatcher.match("Use Quebec French")?.variety)
    }

    @Test
    fun doesNotSwitchForMereMentionOrNegatedRequest() {
        assertNull(LiveRegionalDialectSwitchMatcher.match("I watched a film in Sicilian"))
        assertNull(LiveRegionalDialectSwitchMatcher.match("Non parlare in siciliano"))
        assertNull(LiveRegionalDialectSwitchMatcher.match("I do not want you to speak Bavarian"))
    }
}
