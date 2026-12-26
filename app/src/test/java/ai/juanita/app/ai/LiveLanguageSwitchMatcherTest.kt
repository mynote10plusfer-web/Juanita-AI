package ai.juanita.app.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveLanguageSwitchMatcherTest {
    @Test
    fun recognizesItalianRequestToSwitchToCzech() {
        assertEquals(
            LiveLanguageSwitchMatcher.Request("Czech", "cs"),
            LiveLanguageSwitchMatcher.match("Juanita, parla in ceco per favore")
        )
    }

    @Test
    fun recognizesEnglishAndSpanishLanguageRequests() {
        assertEquals("de", LiveLanguageSwitchMatcher.match("Please switch to German")?.code)
        assertEquals("es", LiveLanguageSwitchMatcher.match("Habla en español")?.code)
    }

    @Test
    fun recognizesExplicitChangeLanguageWording() {
        assertEquals("cs", LiveLanguageSwitchMatcher.match("Change the language to Czech")?.code)
        assertEquals("cs", LiveLanguageSwitchMatcher.match("Cambia la lingua al ceco")?.code)
    }

    @Test
    fun recognizesCzechNativeLanguageNameAndAccentlessTranscript() {
        assertEquals("cs", LiveLanguageSwitchMatcher.match("Mluv cesky")?.code)
    }

    @Test
    fun doesNotSwitchWhenLanguageIsOnlyMentionedOrRequestIsNegated() {
        assertNull(LiveLanguageSwitchMatcher.match("Parla di un film ceco"))
        assertNull(LiveLanguageSwitchMatcher.match("Non parlare in ceco"))
        assertNull(LiveLanguageSwitchMatcher.match("I do not want you to speak Czech"))
    }
}
