package ai.juanita.app.identity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CharacterNameMatcherTest {
    private fun identity(
        name: String,
        presentation: IdentityPresentation = IdentityPresentation.FEMININE,
        archived: Boolean = false
    ) = DigitalIdentity(
        displayName = name,
        presentation = presentation,
        origin = CulturalOrigin("ES", "España", "Canarias", "Tenerife"),
        preferredLanguageTag = "es-ES",
        archived = archived
    )

    @Test
    fun resolvesExactNameIgnoringCaseAndPunctuationOnly() {
        val canary = identity("Juanita Canaria")
        assertEquals(
            canary.id,
            CharacterNameMatcher.findExact("  JUANITA-canaria  ", listOf(canary))?.id
        )
    }

    @Test
    fun doesNotGuessFromPartialOrSimilarNames() {
        val colombian = identity("Juanita Colombiana")
        val canary = identity("Juanita Canaria")
        assertNull(CharacterNameMatcher.findExact("Juanita", listOf(colombian, canary)))
        assertNull(CharacterNameMatcher.findExact("Juanita Canari", listOf(canary)))
    }

    @Test
    fun archivedProfilesAreNotSelectable() {
        val archived = identity("José Moravo", IdentityPresentation.MASCULINE, archived = true)
        assertNull(CharacterNameMatcher.findExact("José Moravo", listOf(archived)))
    }

    @Test
    fun duplicateDisplayNamesAreAmbiguousAndNeverArbitrarilySelected() {
        val first = identity("Juanita Canaria")
        val second = identity("Juanita Canaria")
        assertNull(CharacterNameMatcher.findExact("Juanita Canaria", listOf(first, second)))
    }

    @Test
    fun blankNameNeverSelectsACharacter() {
        assertNull(CharacterNameMatcher.findExact("   ", listOf(identity("Juanita Canaria"))))
    }
}
