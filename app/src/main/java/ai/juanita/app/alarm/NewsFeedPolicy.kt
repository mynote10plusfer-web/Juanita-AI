package ai.juanita.app.alarm

import java.util.Locale

/** Geographic source and presentation language are deliberately separate. */
internal data class NewsRegion(
    val locality: String,
    val adminArea: String,
    val country: String,
    val countryCode: String
)

internal data class NewsFeedRequest(
    val searchQuery: String,
    val language: String,
    val countryCode: String,
    val hl: String,
    val edition: String
)

internal object NewsFeedPolicy {
    fun create(region: NewsRegion, presentationLocale: Locale): NewsFeedRequest {
        val language = presentationLocale.language.takeIf { it.isNotBlank() } ?: "es"
        val countryCode = region.countryCode.uppercase(Locale.ROOT)
        val query = listOf(region.locality, region.adminArea, region.country)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")
        return NewsFeedRequest(
            searchQuery = query,
            language = language,
            countryCode = countryCode,
            hl = "$language-$countryCode",
            edition = "$countryCode:$language"
        )
    }
}
