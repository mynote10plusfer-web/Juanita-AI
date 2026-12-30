package ai.juanita.app.astrology

import android.content.Context
import ai.juanita.app.profile.PersonalProfile
import ai.juanita.app.profile.PersonalProfileStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** On-demand astrology data. Natal requests require explicit consent before any birth data leaves the device. */
object AstrologyContext {
    private const val HOROSCOPE_BASE = "https://freehoroscopeapi.com/api/v1/get-horoscope/"
    private const val COSMYDAY_CONTENT = "https://api.cosmyday.com/content/"
    private const val COSMYDAY_NATAL = "https://api.cosmyday.com/natal"
    private const val COSMYDAY_LOCATION = "https://api.cosmyday.com/search-location?q="
    private const val NOMINATIM_LOCATION = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q="
    private const val ASTROWAY_NATAL = "https://api.astroway.info/v1/public/chart"

    fun getReading(context: Context, readingType: String, privacyConsent: String): String {
        val profile = PersonalProfileStore(context).load()
        val type = readingType.lowercase(Locale.ROOT)
        if (type == "moon" || type == "transit") {
            val data = requestJson(COSMYDAY_CONTENT + type)
            return "Contenuto astrologico attuale ($type): ${data.toString(2).take(5000)}. Fonte: CosmyDay (cosmyday.com)."
        }
        val dateText = profile.value(PersonalProfile.BIRTH_DATE)
            ?: return "Nel profilo cifrato non trovo la data di nascita. Chiedi all'utente di comunicarla esplicitamente e salvarla."
        val date = runCatching { LocalDate.parse(dateText) }
            .getOrElse { return "La data di nascita salvata non è valida nel formato YYYY-MM-DD." }
        return when (type) {
            "daily", "weekly", "monthly" -> fetchHoroscope(type, sunSign(date))
            "natal" -> {
                if (privacyConsent != "confirmed") return "Tema natale non richiesto: consenso privacy mancante."
                val timeText = profile.value(PersonalProfile.BIRTH_TIME)
                    ?: return "Per calcolare Ascendente e case mi serve l'ora locale esatta di nascita (HH:mm). Chiedila e salvala nel profilo."
                val place = profile.value(PersonalProfile.BIRTH_PLACE)
                    ?: return "Per calcolare Ascendente e case mi serve la città/località di nascita con il Paese. Chiedila e salvala nel profilo."
                val time = runCatching { LocalTime.parse(timeText) }
                    .getOrElse { return "L'ora di nascita salvata non è valida; usa HH:mm." }
                fetchNatal(date, time, place)
            }
            else -> "Tipo di lettura astrologica non supportato."
        }
    }

    private fun fetchHoroscope(period: String, sign: String): String {
        // Prefer the documented no-key CosmyDay content endpoint. Keep the existing
        // FreeHoroscopeAPI endpoint as an independent fallback, not as the only source.
        val providers = listOf(
            "CosmyDay" to {
                val response = requestJson(
                    COSMYDAY_CONTENT + period + "/" + sign,
                    connectTimeoutMillis = 6_000,
                    readTimeoutMillis = 8_000
                )
                extractHoroscopeText(response)
            },
            "FreeHoroscopeAPI" to {
                val response = requestJson(
                    HOROSCOPE_BASE + period + "?sign=" + sign,
                    connectTimeoutMillis = 6_000,
                    readTimeoutMillis = 8_000
                )
                response.optJSONObject("data")?.optString("horoscope")?.takeIf { it.isNotBlank() }
            }
        )
        for ((provider, load) in providers) {
            val reading = runCatching { load() }.getOrNull()?.trim()?.takeIf { it.length >= 25 }
            if (reading != null) {
                val date = LocalDate.now().toString()
                val attribution = if (provider == "CosmyDay") {
                    "Fonte: CosmyDay (cosmyday.com; contenuto giornaliero aggiornato dal servizio)."
                } else {
                    "Fonte: FreeHoroscopeAPI (freehoroscopeapi.com), servizio di riserva."
                }
                return "Oroscopo $period ($date), segno solare $sign: $reading $attribution"
            }
        }
        return "Oroscopo non disponibile: non hanno risposto né CosmyDay né FreeHoroscopeAPI. Non ho inventato una previsione; riproverò al prossimo briefing."
    }

    /** Extract only an actual text reading from the provider response; never stringify raw JSON as speech. */
    private fun extractHoroscopeText(value: Any?): String? {
        val preferredKeys = listOf("horoscope", "reading", "prediction", "content", "text", "description", "forecast", "result")
        return when (value) {
            is JSONObject -> {
                for (key in preferredKeys) {
                    if (value.has(key)) {
                        val found = extractHoroscopeText(value.opt(key))
                        if (!found.isNullOrBlank()) return found
                    }
                }
                // Some API versions wrap the payload in a structural "data" or
                // "daily" object. Do not scan arbitrary metadata fields such as dates.
                for (key in listOf("data", "daily", "horoscopes", "signs", "result")) {
                    if (value.has(key)) {
                        val found = extractHoroscopeText(value.opt(key))
                        if (!found.isNullOrBlank()) return found
                    }
                }
                null
            }
            is JSONArray -> {
                for (index in 0 until value.length()) {
                    val found = extractHoroscopeText(value.opt(index))
                    if (!found.isNullOrBlank()) return found
                }
                null
            }
            is String -> value.trim().takeIf {
                it.length >= 25 && !it.startsWith("http", ignoreCase = true)
            }
            else -> null
        }
    }

    private fun fetchNatal(date: LocalDate, time: LocalTime, place: String): String {
        val (lat, lon) = resolveBirthCoordinates(place)
        val primaryPayload = JSONObject().apply {
            put("year", date.year)
            put("month", date.monthValue)
            put("day", date.dayOfMonth)
            put("hour", time.hour)
            put("minute", time.minute)
            put("lat", lat)
            put("lon", lon)
        }

        val primary = runCatching {
            requestJson(COSMYDAY_NATAL, "POST", primaryPayload.toString())
        }.getOrNull()?.takeIf(::isUsableChart)
        if (primary != null) {
            return natalResult(date, time, place, primary, "CosmyDay (cosmyday.com)")
        }

        // Automatic failover: AstroWay is a separate public endpoint with no API key.
        // "auto" resolves the IANA time zone from the supplied birth coordinates,
        // including the historical daylight-saving offset for the birth date.
        val backupPayload = JSONObject().apply {
            put("date", date.toString())
            put("time", time.format(DateTimeFormatter.ofPattern("HH:mm")))
            put("latitude", lat)
            put("longitude", lon)
            put("timezone", "auto")
            put("houseSystem", "P")
        }
        val backup = runCatching {
            requestJson(ASTROWAY_NATAL, "POST", backupPayload.toString())
        }.getOrNull()?.takeIf(::isUsableChart)
            ?: return "Non sono riuscita a calcolare il tema natale: né il servizio principale CosmyDay né quello di riserva AstroWay hanno restituito un grafico valido. I dati di nascita non sono stati modificati; riprova più tardi."
        return natalResult(date, time, place, backup, "AstroWay (api.astroway.info), servizio di riserva")
    }

    private fun resolveBirthCoordinates(place: String): Pair<Double, Double> {
        val encoded = URLEncoder.encode(place, Charsets.UTF_8.name())
        val primary = runCatching { requestJson(COSMYDAY_LOCATION + encoded) }.getOrNull()
        primary?.let { coordinatePair(it, "lat", "lon", "lng", "latitude", "longitude") }
            ?.let { return it }

        // If CosmyDay's geocoding proxy is unavailable, query the public Nominatim
        // endpoint directly. This is only done for an explicit, consented natal request.
        val fallback = runCatching {
            requestJsonArray(NOMINATIM_LOCATION + encoded)
        }.getOrNull()?.optJSONObject(0)
            ?: throw IllegalStateException("La località di nascita non è stata risolta dai servizi geografici.")
        return coordinatePair(fallback, "lat", "lon")
            ?: throw IllegalStateException("Le coordinate della località di nascita non sono valide.")
    }

    private fun coordinatePair(json: JSONObject, latKey: String, lonKey: String, vararg alternateKeys: String): Pair<Double, Double>? {
        val lat = firstNumber(json, latKey, "latitude")
        val lon = firstNumber(json, lonKey, *alternateKeys)
        if (!lat.isFinite() || !lon.isFinite() || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return lat to lon
    }

    private fun isUsableChart(response: JSONObject): Boolean {
        if (response.length() == 0) return false
        if (response.has("error") && response.opt("error") != JSONObject.NULL) return false
        if (response.has("success") && !response.optBoolean("success", true)) return false
        if (response.has("ok") && !response.optBoolean("ok", true)) return false
        return response.toString().length > 20
    }

    private fun natalResult(date: LocalDate, time: LocalTime, place: String, response: JSONObject, provider: String): String {
        return "Tema natale per $date alle ${time.format(DateTimeFormatter.ofPattern("HH:mm"))}, ora locale, località $place. Dati astrologici restituiti (posizioni planetarie, Luna, Ascendente, case e aspetti secondo il provider): ${response.toString(2).take(6000)}. Fonte: $provider. Il calcolo usa le coordinate della località e l'ora locale; l'interpretazione astrologica non è una previsione scientifica."
    }

    private fun firstNumber(json: JSONObject, vararg keys: String): Double {
        for (key in keys) {
            val value = json.opt(key)
            val number = when (value) {
                is Number -> value.toDouble()
                is String -> value.toDoubleOrNull()
                else -> null
            }
            if (number != null && number.isFinite()) return number
        }
        return Double.NaN
    }

    private fun requestJson(
        url: String,
        method: String = "GET",
        body: String? = null,
        connectTimeoutMillis: Int = 12_000,
        readTimeoutMillis: Int = 15_000
    ): JSONObject = JSONObject(requestBody(url, method, body, connectTimeoutMillis, readTimeoutMillis))

    private fun requestJsonArray(url: String): JSONArray = JSONArray(requestBody(url, "GET", null))

    private fun requestBody(
        url: String,
        method: String,
        body: String?,
        connectTimeoutMillis: Int = 12_000,
        readTimeoutMillis: Int = 15_000
    ): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = connectTimeoutMillis
            connection.readTimeout = readTimeoutMillis
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("User-Agent", "Juanita-AI/0.11.20 (Android astrology client)")
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("Provider HTTP $code")
            return response
        } finally {
            connection.disconnect()
        }
    }

    internal fun sunSign(date: LocalDate): String {
        val m = date.monthValue
        val d = date.dayOfMonth
        return when {
            (m == 3 && d >= 21) || (m == 4 && d <= 19) -> "aries"
            (m == 4 && d >= 20) || (m == 5 && d <= 20) -> "taurus"
            (m == 5 && d >= 21) || (m == 6 && d <= 20) -> "gemini"
            (m == 6 && d >= 21) || (m == 7 && d <= 22) -> "cancer"
            (m == 7 && d >= 23) || (m == 8 && d <= 22) -> "leo"
            (m == 8 && d >= 23) || (m == 9 && d <= 22) -> "virgo"
            (m == 9 && d >= 23) || (m == 10 && d <= 22) -> "libra"
            (m == 10 && d >= 23) || (m == 11 && d <= 21) -> "scorpio"
            (m == 11 && d >= 22) || (m == 12 && d <= 21) -> "sagittarius"
            (m == 12 && d >= 22) || (m == 1 && d <= 19) -> "capricorn"
            (m == 1 && d >= 20) || (m == 2 && d <= 18) -> "aquarius"
            else -> "pisces"
        }
    }
}
