package ai.juanita.app.identity

import java.text.Normalizer
import java.util.Locale

/**
 * Resolves only an exact displayed character name after harmless case/diacritic/spacing
 * normalization. It deliberately does not guess by prefix, gender, region, or similarity.
 * Archived and ambiguous profiles are never selected.
 */
object CharacterNameMatcher {
    fun normalize(name: String): String =
        Normalizer.normalize(name.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
            .trim()

    fun findExact(requestedName: String, identities: List<DigitalIdentity>): DigitalIdentity? {
        val key = normalize(requestedName)
        if (key.isBlank()) return null
        return identities.asSequence()
            .filterNot { it.archived }
            .filter { normalize(it.displayName) == key }
            .singleOrNull()
    }
}
