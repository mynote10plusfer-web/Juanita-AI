package ai.juanita.app.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EmergencyConnectionMessagesTest {
    @Test fun reconnectingMessageUsesConfiguredCharacterName() {
        val message = EmergencyConnectionMessages.forStatus(
            "La risposta vocale sembra essersi bloccata. Ti avviso e provo a riconnettermi…",
            "Juanita Canaria",
            "it-IT"
        )
        assertTrue(message.orEmpty().contains("Juanita Canaria"))
        assertTrue(message.orEmpty().contains("riconnettermi"))
    }

    @Test fun restoredMessageUsesConfiguredMasculineCharacterName() {
        val message = EmergencyConnectionMessages.forStatus(
            "Connessione ripristinata: Assistente è di nuovo in ascolto.",
            "José Moravo",
            "it-IT",
            masculine = true
        )
        assertEquals("José Moravo: connessione ripristinata. Sono di nuovo in ascolto.", message)
    }

    @Test fun masculineItalianFailureUsesMasculineAgreement() {
        val message = EmergencyConnectionMessages.forStatus(
            "Connessione vocale interrotta: riprova.", "José", "it-IT", masculine = true
        )
        assertTrue(message.orEmpty().contains("non sono riuscito"))
    }

    @Test fun unrelatedStatusesAreNotSpoken() {
        assertNull(EmergencyConnectionMessages.forStatus("Gemini Live attivo", "Juanita", "it-IT"))
    }

    @Test fun languageFollowsActiveCharacterPreference() {
        val message = EmergencyConnectionMessages.forStatus("La connessione vocale si sta rinnovando…", "Juanita", "es-CO")
        assertTrue(message.orEmpty().contains("reconectarme"))
    }
}
