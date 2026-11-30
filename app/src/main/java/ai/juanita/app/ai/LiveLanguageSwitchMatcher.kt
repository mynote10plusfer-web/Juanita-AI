package ai.juanita.app.ai

import java.text.Normalizer
import java.util.Locale

/**
 * Detects only explicit spoken language-change commands from Gemini Live's
 * existing input transcript. It never opens a second recognizer or microphone.
 */
internal object LiveLanguageSwitchMatcher {
    data class Request(val language: String, val code: String)

    private data class Language(val name: String, val code: String, val aliases: List<String>)

    private val languages = listOf(
        Language("Italian", "it", listOf("italiano", "italian", "italy", "italiano")),
        Language("Spanish", "es", listOf("spagnolo", "spagnola", "espanol", "spanish", "castellano", "castellano")),
        Language("English", "en", listOf("inglese", "ingles", "english")),
        Language("German", "de", listOf("tedesco", "tedesca", "deutsch", "german")),
        Language("French", "fr", listOf("francese", "frances", "french")),
        Language("Czech", "cs", listOf("ceco", "ceca", "czech", "cestina", "cesky", "czech language")),
        Language("Slovak", "sk", listOf("slovacco", "slovacca", "slovak", "slovencina", "slovensky")),
        Language("Polish", "pl", listOf("polacco", "polacca", "polish", "polski", "polski jezyk")),
        Language("Portuguese", "pt", listOf("portoghese", "portugues", "portuguese")),
        Language("Dutch", "nl", listOf("olandese", "neerlandese", "dutch", "nederlands")),
        Language("Russian", "ru", listOf("russo", "russa", "russian", "russkiy")),
        Language("Ukrainian", "uk", listOf("ucraino", "ucraina", "ukrainian", "ukrayinska")),
        Language("Romanian", "ro", listOf("rumeno", "rumena", "romanian", "romana")),
        Language("Bulgarian", "bg", listOf("bulgaro", "bulgara", "bulgarian")),
        Language("Croatian", "hr", listOf("croato", "croata", "croatian", "hrvatski")),
        Language("Serbian", "sr", listOf("serbo", "serba", "serbian", "srpski")),
        Language("Slovenian", "sl", listOf("sloveno", "slovena", "slovenian", "slovenscina")),
        Language("Hungarian", "hu", listOf("ungherese", "hungarian", "magyar")),
        Language("Greek", "el", listOf("greco", "greca", "greek", "ellinika")),
        Language("Turkish", "tr", listOf("turco", "turca", "turkish", "turkce")),
        Language("Arabic", "ar", listOf("arabo", "araba", "arabic")),
        Language("Japanese", "ja", listOf("giapponese", "japanese", "nihongo")),
        Language("Korean", "ko", listOf("coreano", "coreana", "korean", "hangugeo")),
        Language("Chinese", "zh", listOf("cinese", "mandarino", "chinese", "mandarin")),
        Language("Hindi", "hi", listOf("hindi")),
        Language("Bengali", "bn", listOf("bengalese", "bengali", "bangla")),
        Language("Indonesian", "id", listOf("indonesiano", "indonesian", "bahasa indonesia")),
        Language("Thai", "th", listOf("thailandese", "thai")),
        Language("Vietnamese", "vi", listOf("vietnamita", "vietnamese", "tieng viet")),
        Language("Swedish", "sv", listOf("svedese", "swedish", "svenska")),
        Language("Danish", "da", listOf("danese", "danish", "dansk")),
        Language("Norwegian", "no", listOf("norvegese", "norwegian", "norsk")),
        Language("Finnish", "fi", listOf("finlandese", "finnish", "suomi")),
        Language("Icelandic", "is", listOf("islandese", "icelandic", "islenska")),
        Language("Catalan", "ca", listOf("catalano", "catalana", "catalan", "catala")),
        Language("Basque", "eu", listOf("basco", "basca", "basque", "euskara")),
        Language("Galician", "gl", listOf("galiziano", "galician", "galego")),
        Language("Albanian", "sq", listOf("albanese", "albanian", "shqip")),
        Language("Afrikaans", "af", listOf("afrikaans")),
        Language("Finnish", "fi", listOf("finlandese", "finnish", "suomi")),
        Language("Estonian", "et", listOf("estone", "estonian", "eesti")),
        Language("Latvian", "lv", listOf("lettone", "latvian", "latviesu")),
        Language("Lithuanian", "lt", listOf("lituano", "lithuanian", "lietuviu")),
        Language("Hebrew", "he", listOf("ebraico", "hebrew", "ivrit")),
        Language("Persian", "fa", listOf("persiano", "farsi", "persian")),
        Language("Urdu", "ur", listOf("urdu")),
        Language("Swahili", "sw", listOf("swahili", "kiswahili")),
        Language("Filipino", "fil", listOf("filippino", "filipino", "tagalog")),
        Language("Mongolian", "mn", listOf("mongolo", "mongolian")),
        Language("Nepali", "ne", listOf("nepalese", "nepali")),
        Language("Serbian", "sr", listOf("serbo", "serbian", "srpski"))
    )

    private val switchVerbs = setOf(
        "parla", "parlami", "parlare", "rispondi", "rispondimi", "continua", "passa", "cambia",
        "switch", "speak", "talk", "answer", "respond", "continue", "change",
        "habla", "hablame", "hablar", "responde", "contestame", "cambia",
        "mluv", "mluvte", "odpovidej", "hovor", "hovorte"
    )
    private val allowedConnectors = setOf("in", "al", "alla", "allo", "a", "en", "to", "into", "the", "auf", "auf", "v", "na")
    private val negations = setOf("non", "not", "dont", "do", "no", "never", "nechci", "nemluv")

    fun match(transcript: String): Request? {
        val tokens = normalize(transcript).split(Regex("[^\\p{L}\\p{N}]+")).filter(String::isNotBlank)
        if (tokens.isEmpty()) return null
        val verbIndex = tokens.indexOfFirst { it in switchVerbs }
        if (verbIndex < 0) return null
        if (tokens.take(verbIndex).takeLast(3).any { it in negations }) return null

        val tail = tokens.drop(verbIndex + 1)
        if (tail.isEmpty()) return null
        return languages.firstNotNullOfOrNull { language ->
            language.aliases.asSequence()
                .map { normalize(it).split(Regex("[^\\p{L}\\p{N}]+")).filter(String::isNotBlank) }
                .filter { it.isNotEmpty() }
                .firstOrNull { alias ->
                    val index = tail.windowed(alias.size).indexOfFirst { it == alias }
                    if (index < 0) false
                    else {
                        val between = tail.take(index)
                        between.size <= 2 && between.all { it in allowedConnectors || it in setOf("me", "you", "please", "per", "favor", "prosim") }
                    }
                }?.let { Request(language.name, language.code) }
        }
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .trim()
}
