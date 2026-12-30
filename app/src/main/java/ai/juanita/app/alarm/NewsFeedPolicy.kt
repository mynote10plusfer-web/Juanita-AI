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

/** Bounds the age and horizontal accuracy accepted for local-news geography. */
internal object NewsLocationFreshnessPolicy {
    private const val MAX_ACCURACY_METERS = 20_000f
    private const val MAX_FRESH_AGE_MILLIS = 30L * 60L * 1000L
    private const val MAX_SAVED_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val FUTURE_CLOCK_TOLERANCE_MILLIS = 30_000L

    fun isFresh(ageMillis: Long, accuracyMeters: Float): Boolean =
        ageMillis in -FUTURE_CLOCK_TOLERANCE_MILLIS..MAX_FRESH_AGE_MILLIS &&
            accuracyMeters.isFinite() && accuracyMeters in 0f..MAX_ACCURACY_METERS

    fun isSavedUsable(ageMillis: Long, accuracyMeters: Float): Boolean =
        ageMillis in 0L..MAX_SAVED_AGE_MILLIS &&
            accuracyMeters.isFinite() && accuracyMeters in 0f..MAX_ACCURACY_METERS
}
