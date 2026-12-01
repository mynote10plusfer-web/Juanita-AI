package ai.juanita.app.ai

import java.text.Normalizer
import java.util.Locale

/**
 * Detects explicit spoken requests to change regional speech during Gemini Live.
 * It consumes the existing Live transcription and never opens another microphone.
 */
internal object LiveRegionalDialectSwitchMatcher {
    data class Request(val variety: String, val key: String)

    private data class Variety(val name: String, val aliases: List<String>)

    private val varieties = listOf(
        Variety("Sicilian", listOf("siciliano", "siciliana", "sicilianu", "sicilian")),
        Variety("Neapolitan", listOf("napoletano", "napoletana", "napulitano", "napulitano")),
        Variety("Ligurian / Genovese", listOf("ligure", "genovese", "zeneize", "ligurian", "genovese")),
        Variety("Venetian", listOf("veneto", "veneziano", "veneziana", "venetian")),
        Variety("Romanesco", listOf("romanesco", "romanesca")),
        Variety("Sardinian", listOf("sardo", "sarda", "sardu", "sardinian")),
        Variety("Piedmontese", listOf("piemontese", "piemontèis", "piedmontese")),
        Variety("Emilian / Romagnol", listOf("emiliano", "romagnolo", "romagnola", "romagnol")),
        Variety("Apulian", listOf("pugliese", "apulian")),
        Variety("Calabrian", listOf("calabrese", "calabrian")),
        Variety("Moravian Czech", listOf("ceco moravo", "moravo", "morava", "moravsky", "moravský", "moravian")),
        Variety("Bavarian German", listOf("bavarese", "bavarian", "bairisch")),
        Variety("Swiss German", listOf("tedesco svizzero", "svizzero tedesco", "swiss german", "schweizerdeutsch")),
        Variety("Andalusian Spanish", listOf("andaluso", "andalusa", "andalusian", "andaluz")),
        Variety("Canarian Spanish", listOf("canario", "canaria", "canarian")),
        Variety("Paisa Spanish", listOf("paisa", "antioqueno", "antioqueño")),
        Variety("Quebec French", listOf("quebec", "quebecois", "québécois", "quebec french"))
    )

    private val switchVerbs = setOf(
        "parla", "parlami", "parrami", "parlare", "rispondi", "rispondimi", "continua", "passa", "cambia",
        "switch", "speak", "talk", "use", "answer", "respond", "continue", "change",
        "habla", "hablame", "hablar", "responde", "contestame",
        "mluv", "mluvte", "odpovidej", "hovor", "hovorte",
        "sprich", "spreche", "parle", "parlez"
    )

    private val allowedBetween = setOf(
        "in", "il", "lo", "la", "le", "un", "una", "dialetto", "dialect", "varieta", "variety",
        "accento", "accent", "regionale", "regional", "lingua", "language", "me", "please", "to", "the", "auf", "v", "na"
    )
    private val negations = setOf("non", "not", "dont", "no", "never", "nechci", "nemluv")

    fun match(transcript: String): Request? {
        val tokens = normalize(transcript).split(Regex("[^\\p{L}\\p{N}]+")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return null
        val verbIndex = tokens.indexOfFirst { it in switchVerbs }
        if (verbIndex < 0 || tokens.take(verbIndex).any { it in negations }) return null
        val tail = tokens.drop(verbIndex + 1)
        if (tail.isEmpty()) return null

        return varieties.firstNotNullOfOrNull { variety ->
            variety.aliases.asSequence()
                .map { normalize(it).split(Regex("[^\\p{L}\\p{N}]+")).filter(String::isNotBlank) }
                .filter { it.isNotEmpty() }
                .firstOrNull { alias ->
                    val index = tail.windowed(alias.size).indexOfFirst { it == alias }
                    if (index < 0) false
                    else {
                        val between = tail.take(index)
                        between.size <= 3 && between.all { it in allowedBetween }
                    }
                }?.let { Request(variety.name, normalize(variety.name).replace(' ', '-')) }
        }
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .trim()
}
