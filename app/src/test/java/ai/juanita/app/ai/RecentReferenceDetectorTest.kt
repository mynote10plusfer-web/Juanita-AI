package ai.juanita.app.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentReferenceDetectorTest {
    @Test
    fun detectsEllipticalItalianFollowUps() {
        assertTrue(RecentReferenceDetector.shouldRecall("E questa?"))
        assertTrue(RecentReferenceDetector.shouldRecall("E quella moto?"))
        assertTrue(RecentReferenceDetector.shouldRecall("E la batteria?"))
        assertTrue(RecentReferenceDetector.shouldRecall("E quanto costa?"))
        assertTrue(RecentReferenceDetector.shouldRecall("Come ti dicevo, la GSX-8TT"))
        assertTrue(RecentReferenceDetector.shouldRecall("Come si chiamava?"))
        assertTrue(RecentReferenceDetector.shouldRecall("Quale avevamo scelto?"))
        assertTrue(RecentReferenceDetector.shouldRecall("La volta scorsa cosa avevamo deciso?"))
    }

    @Test
    fun detectsEnglishAndSpanishFollowUps() {
        assertTrue(RecentReferenceDetector.shouldRecall("What about that?"))
        assertTrue(RecentReferenceDetector.shouldRecall("And this model?"))
        assertTrue(RecentReferenceDetector.shouldRecall("Y esa?"))
        assertTrue(RecentReferenceDetector.shouldRecall("En base a eso"))
        assertTrue(RecentReferenceDetector.shouldRecall("Which one did we choose?"))
        assertTrue(RecentReferenceDetector.shouldRecall("¿Cómo se llamaba?"))
        assertTrue(RecentReferenceDetector.shouldRecall("La otra vez, ¿qué te conté?"))
    }

    @Test
    fun detectsPresentTenseNameRecallAcrossLanguages() {
        assertTrue(RecentReferenceDetector.shouldRecall("Come si chiamano i miei gatti?"))
        assertTrue(RecentReferenceDetector.shouldRecall("Quali sono i nomi dei miei gatti?"))
        assertTrue(RecentReferenceDetector.shouldRecall("Come si chiama il gatto?"))
        assertTrue(RecentReferenceDetector.shouldRecall("What are their names?"))
        assertTrue(RecentReferenceDetector.shouldRecall("What are my cats called?"))
        assertTrue(RecentReferenceDetector.shouldRecall("¿Cómo se llaman mis gatos?"))
        assertFalse(RecentReferenceDetector.shouldRecall("Che nome posso dare al mio gatto?"))
    }

    @Test
    fun avoidsUnrelatedContinuationAndOrdinaryRequests() {
        assertFalse(RecentReferenceDetector.shouldRecall("E se piove domani?"))
        assertFalse(RecentReferenceDetector.shouldRecall("E poi raccontami una barzelletta"))
        assertFalse(RecentReferenceDetector.shouldRecall("Che tempo farà domani?"))
        assertFalse(RecentReferenceDetector.shouldRecall("Raccontami una barzelletta"))
        assertFalse(RecentReferenceDetector.shouldRecall(""))
    }

    @Test
    fun ordinaryRemindersDoNotTriggerHistoricalRecall() {
        assertFalse(RecentReferenceDetector.shouldRecall("Ricordati di comprare il latte"))
        assertFalse(RecentReferenceDetector.shouldRecall("Ricordami di chiamarti domani"))
        assertFalse(RecentReferenceDetector.shouldRecall("Remember to call me tomorrow"))
        assertFalse(RecentReferenceDetector.shouldRecall("Please remember to bring the keys"))
    }

    @Test
    fun explicitRecallCuesRemainSupported() {
        assertTrue(RecentReferenceDetector.shouldRecall("Te l'ho appena detto"))
        assertTrue(RecentReferenceDetector.shouldRecall("Cosa avevamo deciso pochi minuti fa?"))
        assertTrue(RecentReferenceDetector.shouldRecall("I just told you a few minutes ago"))
        assertTrue(RecentReferenceDetector.shouldRecall("¿Qué te dije hace un momento?"))
        assertTrue(RecentReferenceDetector.shouldRecall("Ti ricordi?"))
    }
}
