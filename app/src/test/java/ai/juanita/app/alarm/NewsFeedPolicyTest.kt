package ai.juanita.app.alarm

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NewsFeedPolicyTest {
    private val tenerife = NewsRegion(
        locality = "Los Cristianos",
        adminArea = "Santa Cruz de Tenerife",
        country = "Spain",
        countryCode = "ES"
    )

    @Test
    fun geographyDoesNotChangeWhenPresentationLanguageChanges() {
        val spanish = NewsFeedPolicy.create(tenerife, Locale.forLanguageTag("es-CO"))
        val italian = NewsFeedPolicy.create(tenerife, Locale.ITALIAN)
        val czech = NewsFeedPolicy.create(tenerife, Locale.forLanguageTag("cs-CZ"))

        assertEquals("Los Cristianos Santa Cruz de Tenerife Spain", spanish.searchQuery)
        assertEquals(spanish.searchQuery, italian.searchQuery)
        assertEquals(spanish.searchQuery, czech.searchQuery)
        assertEquals("ES", italian.countryCode)
        assertEquals("ES", czech.countryCode)
    }

    @Test
    fun presentationLanguageChangesWithoutChangingGpsCountry() {
        val italian = NewsFeedPolicy.create(tenerife, Locale.ITALIAN)
        val czech = NewsFeedPolicy.create(tenerife, Locale.forLanguageTag("cs-CZ"))

        assertEquals("it", italian.language)
        assertEquals("cs", czech.language)
        assertEquals("ES", italian.countryCode)
        assertEquals("ES", czech.countryCode)
        assertNotEquals(italian.hl, czech.hl)
        assertNotEquals(italian.edition, czech.edition)
    }

    @Test
    fun freshLocationMustBeRecentAndAccurate() {
        assertTrue(NewsLocationFreshnessPolicy.isFresh(5 * 60 * 1000L, 80f))
        assertFalse(NewsLocationFreshnessPolicy.isFresh(31 * 60 * 1000L, 80f))
        assertEquals(false, NewsLocationFreshnessPolicy.isFresh(5 * 60 * 1000L, 20_001f))
        assertEquals(false, NewsLocationFreshnessPolicy.isFresh(5 * 60 * 1000L, Float.NaN))
    }

    @Test
    fun savedLocationIsFallbackOnlyWithinSevenDaysAndAccuracyLimit() {
        assertTrue(NewsLocationFreshnessPolicy.isSavedUsable(6 * 24 * 60 * 60 * 1000L, 500f))
        assertFalse(NewsLocationFreshnessPolicy.isSavedUsable(8 * 24 * 60 * 60 * 1000L, 500f))
        assertEquals(false, NewsLocationFreshnessPolicy.isSavedUsable(60_000L, 20_001f))
        assertEquals(false, NewsLocationFreshnessPolicy.isSavedUsable(-1L, 20f))
    }

    @Test
    fun geographyComesFromResolvedRegionRatherThanLocaleCountry() {
        val colombia = NewsFeedPolicy.create(
            NewsRegion("Medellín", "Antioquia", "Colombia", "CO"),
            Locale.ITALIAN
        )

        assertEquals("Medellín Antioquia Colombia", colombia.searchQuery)
        assertEquals("CO", colombia.countryCode)
        assertEquals("it-CO", colombia.hl)
        assertEquals("CO:it", colombia.edition)
    }
}
