package ai.juanita.app.profile

import java.time.LocalDate
import java.time.Period
import java.util.Locale

/**
 * Builds explicit, user-confirmed personal context for Gemini and local recall.
 * Birthplace and birth time are first-class fields; they must never disappear
 * merely because they are not needed for a horoscope.
 */
object PersonalProfileContextBuilder {
    private val labels = linkedMapOf(
        PersonalProfile.PREFERRED_NAME to "Nome preferito",
        PersonalProfile.BIRTH_DATE to "Data di nascita",
        PersonalProfile.BIRTH_PLACE to "Luogo di nascita",
        PersonalProfile.BIRTH_TIME to "Ora di nascita",
        PersonalProfile.HOME_LOCALITY to "Residenza dichiarata",
        PersonalProfile.LANGUAGES to "Lingue",
        PersonalProfile.AGE to "Età dichiarata",
        PersonalProfile.INTERESTS to "Interessi",
        PersonalProfile.LIFESTYLE to "Abitudini e stile di vita",
        PersonalProfile.GOALS to "Obiettivi",
        PersonalProfile.ASSISTANCE_PREFERENCES to "Preferenze di assistenza"
    )

    fun build(profile: PersonalProfile, includeBirthData: Boolean = true): String {
        if (profile.fields.isEmpty()) return ""
        val lines = labels.mapNotNull { (key, label) ->
            if (!includeBirthData && key in BIRTH_KEYS) return@mapNotNull null
            val field = profile.fields[key] ?: return@mapNotNull null
            if (!field.confirmedByUser || field.value.isBlank()) return@mapNotNull null
            "$label: ${field.value}"
        }.toMutableList()

        if (includeBirthData) {
            profile.value(PersonalProfile.BIRTH_DATE)?.let { raw ->
                runCatching {
                    val age = Period.between(LocalDate.parse(raw), LocalDate.now()).years
                    if (age in 0..120) lines += "Età calcolata dalla data di nascita confermata: $age"
                }
            }
        }
        if (lines.isEmpty()) return ""
        return "PROFILO PERSONALE CONFERMATO (dati forniti o confermati dall'utente; usa solo quando pertinenti):\n" +
            lines.joinToString("\n") +
            "\nQuesti dati sono fatti confermati, non inferenze. Rispetta sempre le correzioni più recenti e non chiedere di nuovo informazioni già presenti."
    }

    fun shouldIncludeBirthData(query: String): Boolean {
        val normalized = query.lowercase(Locale.ROOT)
        val phrases = listOf(
            "birth", "birthday", "born", "birth place", "birthplace",
            "data di nascita", "luogo di nascita", "ora di nascita",
            "luogo in cui sono nato", "luogo in cui sono nata", "dove sono originario", "dove sono originaria",
            "where was i born", "what is my birthplace",
            "sono nato", "sono nata", "dove sono nato", "dove sono nata",
            "compleanno", "nascita", "ascendente", "oroscop", "astrolog",
            "tema natale", "carta natale", "segno lunare"
        )
        if (phrases.any { it in normalized }) return true
        return Regex("""\b(nato|nata|nati|nate|nascere|nascita)\b""").containsMatchIn(normalized)
    }

    private val BIRTH_KEYS = setOf(
        PersonalProfile.BIRTH_DATE,
        PersonalProfile.BIRTH_PLACE,
        PersonalProfile.BIRTH_TIME
    )
}
