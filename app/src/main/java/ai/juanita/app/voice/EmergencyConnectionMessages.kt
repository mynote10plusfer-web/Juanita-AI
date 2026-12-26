package ai.juanita.app.voice

import java.util.Locale

/** Short, factual emergency phrases. The active character's configured name is always supplied at runtime. */
internal object EmergencyConnectionMessages {
    fun forStatus(status: String, characterName: String, languageTag: String, masculine: Boolean = false): String? {
        val state = status.lowercase(Locale.ROOT)
        val name = characterName.trim().take(80).ifBlank { "Assistente" }
        val language = Locale.forLanguageTag(languageTag).language
        val restored = state.contains("connessione ripristinata")
        val reconnecting = state.contains("si sta rinnovando") ||
            state.contains("provo a riconnettermi") ||
            state.contains("risposta vocale sembra essersi bloccata")
        val failed = state.contains("connessione vocale interrotta")
        if (!restored && !reconnecting && !failed) return null
        return when (language) {
            "es" -> when {
                restored -> "$name: conexión restablecida. Ya estoy escuchando de nuevo."
                reconnecting -> "$name: se ha interrumpido la conexión. Estoy intentando reconectarme. Espera un momento."
                else -> "$name: no he podido restablecer la conexión. La conversación se ha interrumpido. Abre la aplicación y vuelve a iniciar la conversación."
            }
            "cs" -> when {
                restored -> "$name: spojení bylo obnoveno. Jsem znovu ${if (masculine) "připraven" else "připravena"} poslouchat."
                reconnecting -> "$name: spojení bylo přerušeno. Pokouším se znovu připojit. Chvíli prosím počkej."
                else -> "$name: spojení se nepodařilo obnovit. Konverzace byla přerušena. Otevři aplikaci a spusť konverzaci znovu."
            }
            "en" -> when {
                restored -> "$name: connection restored. I'm listening again."
                reconnecting -> "$name: the connection was interrupted. I'm trying to reconnect. Please wait a moment."
                else -> "$name: I couldn't restore the connection. The conversation has been interrupted. Open the app and restart the conversation."
            }
            else -> when {
                restored -> "$name: connessione ripristinata. Sono di nuovo in ascolto."
                reconnecting -> "$name: la connessione si è interrotta. Sto tentando di riconnettermi. Attendi qualche istante."
                else -> "$name: non sono ${if (masculine) "riuscito" else "riuscita"} a ripristinare la connessione. La conversazione è interrotta. Apri l'app e riavvia la conversazione."
            }
        }
    }
}
