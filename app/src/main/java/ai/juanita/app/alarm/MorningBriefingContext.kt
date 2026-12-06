package ai.juanita.app.alarm

import ai.juanita.app.LastKnownLocationStore

import android.Manifest
import android.util.Xml
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.TimeUnit
import com.google.android.gms.location.Priority
import com.google.android.gms.location.LocationServices
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Tasks

/** Builds factual device-local morning context. Missing access is never reported as an empty day. */
object MorningBriefingContext {
    const val DEFAULT_WEATHER_LOCALITY = "Adeje, Tenerife, Spain"
    fun build(
        context: Context,
        languageTag: String = Locale.getDefault().toLanguageTag(),
        options: MorningBriefingOptions = MorningBriefingOptions.load(context),
        alarmId: String? = null
    ): String {
        val now = ZonedDateTime.now()
        val locale = Locale.forLanguageTag(languageTag).takeIf { it.language.isNotBlank() } ?: Locale.getDefault()
        val date = now.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale))
        val time = now.format(DateTimeFormatter.ofPattern("HH:mm", locale))
        val zone = now.zone.id
        val nextAlarm = runCatching { context.getSystemService(AlarmManager::class.java).nextAlarmClock }.getOrNull()
        val systemAlarmText = nextAlarm?.let {
            val alarmTime = java.time.Instant.ofEpochMilli(it.triggerTime).atZone(ZoneId.systemDefault())
            "Next Android alarm reported by the system: " +
                alarmTime.format(DateTimeFormatter.ofPattern("EEEE d MMMM 'at' HH:mm", locale)) + "."
        } ?: "Android reports no upcoming external alarm."
        val calendarText = if (options.calendar) readCalendar(context, now, locale) else "Not requested by the user."
        val alarmWeatherLocality = alarmId?.let { JuanitaAlarmStore(context).find(it)?.weatherLocality }.orEmpty()
        val configuredDefaultLocality = context.getSharedPreferences("juanita_alarm", Context.MODE_PRIVATE)
            .getString("weather_fallback_locality", DEFAULT_WEATHER_LOCALITY)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_WEATHER_LOCALITY
        val explicitAlarmLocality = alarmWeatherLocality.trim().takeIf { it.isNotBlank() }
        val weatherText = if (!options.weather) {
            "Not requested by the user."
        } else if (explicitAlarmLocality != null) {
            readWeather(context, locale, locality = explicitAlarmLocality)
        } else {
            readWeather(context, locale, fallbackLocality = configuredDefaultLocality)
        }
        val horoscopeText = if (options.horoscope) {
            runCatching { ai.juanita.app.astrology.AstrologyContext.getReading(context, "daily", "") }
                .getOrElse { "Horoscope unavailable (${it.javaClass.simpleName}); do not invent a reading." }
        } else "Not requested by the user."
        val newsText = if (options.news) readNews(context, locale) else "Not requested by the user."
        return """
            MORNING BRIEFING CONTEXT — verified data:
            LOCAL DATE: $date. LOCAL TIME: $time. TIME ZONE: $zone.
            $systemAlarmText
            REQUESTED SECTIONS: weather=${options.weather}; horoscope=${options.horoscope}; news=${options.news}; calendar=${options.calendar}.
            CALENDAR: $calendarText
            WEATHER: $weatherText
            HOROSCOPE: $horoscopeText
            NEWS: $newsText

            REQUIRED WAKE-UP LANGUAGE: $languageTag. Use this language consistently.
            The Gemini Live voice is selected from the user's active identity profile.
            Open with a warm, reassuring and uplifting good morning greeting; avoid robotic phrasing.
            Say the weekday, date and local time. Read only the sections explicitly requested above.
            Keep each selected section brief and practical. If a selected source is unavailable, say so briefly;
            never invent weather, horoscope text, headlines or appointments.
            Distinguish the Android alarm from Juanita's alarm. Do not read emoji aloud.
            End naturally and leave room for the user's reply without asking a string of questions.
        """.trimIndent()
    }

    private fun readCalendar(context: Context, now: ZonedDateTime, locale: Locale): String {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            return "Calendar unavailable: permission not granted. Do not assume there are no events."
        }
        val start = now.toLocalDate().atStartOfDay(now.zone).toInstant().toEpochMilli()
        val end = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).toInstant().toEpochMilli()
        return runCatching {
            val projection = arrayOf(
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.ALL_DAY
            )
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            android.content.ContentUris.appendId(builder, start)
            android.content.ContentUris.appendId(builder, end)
            val events = mutableListOf<String>()
            context.contentResolver.query(builder.build(), projection, null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { cursor ->
                val titleIndex = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val beginIndex = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val endIndex = cursor.getColumnIndex(CalendarContract.Instances.END)
                val locationIndex = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val allDayIndex = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                while (cursor.moveToNext() && events.size < 12) {
                    if (titleIndex < 0 || beginIndex < 0 || endIndex < 0) continue
                    val beginMillis = cursor.getLong(beginIndex)
                    val endMillis = cursor.getLong(endIndex)

                    // Instances can include a previous-day all-day item when its end
                    // boundary is midnight. Include only events that truly overlap today.
                    // An event ending exactly at today's start belongs to yesterday.
                    if (beginMillis >= end || endMillis <= start || endMillis <= beginMillis) continue

                    val title = cursor.getString(titleIndex)?.takeIf { it.isNotBlank() } ?: "Calendar event"
                    val allDay = allDayIndex >= 0 && cursor.getInt(allDayIndex) != 0
                    val beginInstant = java.time.Instant.ofEpochMilli(beginMillis).atZone(now.zone)
                    val timeLabel = when {
                        allDay -> "All day"
                        beginMillis < start -> "In corso"
                        else -> beginInstant.format(DateTimeFormatter.ofPattern("HH:mm", locale))
                    }
                    val place = if (locationIndex >= 0) cursor.getString(locationIndex)?.takeIf { it.isNotBlank() } else null
                    events += if (place == null) "$timeLabel — $title" else "$timeLabel — $title, $place"
                }
            }
            if (events.isEmpty()) "No events found today in the authorized calendar."
            else events.joinToString("; ")
        }.getOrElse { "Calendar temporarily unreadable (${it.javaClass.simpleName}); do not assume it is empty." }
    }

    private data class NewsLocality(
        val label: String,
        val locality: String,
        val adminArea: String,
        val country: String,
        val countryCode: String,
        val capturedAtMillis: Long,
        val accuracyMeters: Float,
        val isCurrent: Boolean
    )

    /**
     * Resolve news geography from a validated device position.
     * The selected language controls presentation only, never the geographic edition.
     */
    private fun resolveNewsLocality(context: Context, locale: Locale): NewsLocality? {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val now = System.currentTimeMillis()
        val client = LocationServices.getFusedLocationProviderClient(context)

        val fresh = if (fine || coarse) {
            runCatching {
                val cancellation = com.google.android.gms.tasks.CancellationTokenSource()
                try {
                    val priority = if (fine) Priority.PRIORITY_HIGH_ACCURACY else Priority.PRIORITY_BALANCED_POWER_ACCURACY
                    val current = runCatching {
                        com.google.android.gms.tasks.Tasks.await(client.getCurrentLocation(priority, cancellation.token), 8, TimeUnit.SECONDS)
                    }.getOrNull()
                    current ?: runCatching { com.google.android.gms.tasks.Tasks.await(client.lastLocation, 2, TimeUnit.SECONDS) }.getOrNull()
                } finally {
                    cancellation.cancel()
                }
            }.getOrNull()?.takeIf { location ->
                val age = now - location.time
                location.latitude.isFinite() && location.latitude in -90.0..90.0 &&
                    location.longitude.isFinite() && location.longitude in -180.0..180.0 &&
                    location.time > 0L && age in -30_000L..TimeUnit.MINUTES.toMillis(30) &&
                    location.hasAccuracy() && location.accuracy.isFinite() && location.accuracy <= 20_000f
            }
        } else null

        val saved = if (fresh == null) {
            LastKnownLocationStore.load(context)?.takeIf { cached ->
                val age = now - cached.capturedAtMillis
                age in 0L..TimeUnit.DAYS.toMillis(7) &&
                    cached.accuracyMeters.isFinite() && cached.accuracyMeters <= 20_000f
            }
        } else null

        val coordinates = fresh?.let { it.latitude to it.longitude }
            ?: saved?.let { it.latitude to it.longitude }
            ?: return null
        val capturedAt = fresh?.time ?: saved!!.capturedAtMillis
        val accuracy = fresh?.accuracy ?: saved!!.accuracyMeters
        val isCurrent = fresh != null

        val address = runCatching {
            @Suppress("DEPRECATION")
            Geocoder(context, locale).getFromLocation(coordinates.first, coordinates.second, 1)?.firstOrNull()
        }.getOrNull() ?: return null

        val locality = address.locality?.takeIf { it.isNotBlank() }
            ?: address.subAdminArea?.takeIf { it.isNotBlank() }
            ?: address.adminArea?.takeIf { it.isNotBlank() }
            ?: return null
        val countryName = address.countryName?.takeIf { it.isNotBlank() } ?: return null
        val countryCode = address.countryCode?.takeIf { it.length == 2 }?.uppercase(Locale.ROOT) ?: return null
        val label = listOf(locality, address.adminArea, countryName).filterNotNull().filter { it.isNotBlank() }.distinct().joinToString(", ")

        if (fresh != null) LastKnownLocationStore.save(context, fresh, label)
        return NewsLocality(
            label = label,
            locality = locality,
            adminArea = address.adminArea.orEmpty(),
            country = countryName,
            countryCode = countryCode,
            capturedAtMillis = capturedAt,
            accuracyMeters = accuracy,
            isCurrent = isCurrent
        )
    }

    /**
     * Reads local headlines from the public Google News RSS search feed.
     * Geography comes from the current/last valid GPS position, never persona or language region.
     * This is an observed, undocumented feed, not an official API; failure is non-fatal.
     * Headlines are spoken for the user's personal briefing and are not persisted.
     */
    private fun readNews(context: Context, locale: Locale): String {
        val locality = resolveNewsLocality(context, locale)
            ?: return "Local news unavailable: no sufficiently recent and accurate device location could be resolved. No regional feed was guessed."
        val region = NewsRegion(
            locality = locality.locality,
            adminArea = locality.adminArea,
            country = locality.country,
            countryCode = locality.countryCode
        )
        val feed = NewsFeedPolicy.create(region, locale)
        val ageMinutes = ((System.currentTimeMillis() - locality.capturedAtMillis).coerceAtLeast(0L)) / 60_000L
        val positionStatus = if (locality.isCurrent) "current device position" else "last valid saved device position, $ageMinutes minutes old"
        val url = URL(
            "https://news.google.com/rss/search?q=${URLEncoder.encode(feed.searchQuery, "UTF-8")}" +
                "&hl=${URLEncoder.encode(feed.hl, "UTF-8")}" +
                "&gl=${URLEncoder.encode(feed.countryCode, "UTF-8")}" +
                "&ceid=${URLEncoder.encode(feed.edition, "UTF-8")}"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 5_000
            readTimeout = 5_000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml")
            setRequestProperty("User-Agent", "JuanitaAI personal RSS reader")
        }
        return try {
            val parser = Xml.newPullParser()
            connection.inputStream.use { input ->
                parser.setInput(input, "UTF-8")
                val headlines = mutableListOf<String>()
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT && headlines.size < 4) {
                    if (event == XmlPullParser.START_TAG && parser.name == "item") {
                        var title = ""
                        var source = ""
                        while (true) {
                            val itemEvent = parser.next()
                            if (itemEvent == XmlPullParser.END_DOCUMENT ||
                                (itemEvent == XmlPullParser.END_TAG && parser.name == "item")
                            ) break
                            if (itemEvent == XmlPullParser.START_TAG) {
                                when (parser.name) {
                                    "title" -> title = parser.nextText().trim().take(180)
                                    "source" -> source = parser.nextText().trim().take(80)
                                }
                            }
                        }
                        if (title.isNotBlank()) {
                            headlines += if (source.isNotBlank()) "$title — $source" else title
                        }
                        event = parser.eventType
                    } else {
                        event = parser.next()
                    }
                }
                if (headlines.isEmpty()) {
                    "News unavailable: the RSS feed returned no headlines."
                } else {
                    "Latest local headlines for ${locality.label} (Google News RSS search, presentation language ${feed.language}, geographic country ${feed.countryCode}). " +
                        "Geography resolved from $positionStatus with estimated accuracy ${locality.accuracyMeters.toInt()} metres. " +
                        headlines.joinToString("; ") +
                        ". Source: Google News RSS and the publishers named beside each headline. Feed is unofficial and may change."
                }
            }
        } catch (failure: Exception) {
            "News unavailable: RSS request failed (${failure.javaClass.simpleName})."
        } finally {
            connection.disconnect()
        }
    }

    private data class ModelWeather(
        val model: String,
        val temperature: Double,
        val feelsLike: Double,
        val wind: Double,
        val precipitation: Double,
        val minimum: Double,
        val maximum: Double,
        val rainChance: Double
    )

    fun readWeather(
        context: Context,
        locale: Locale = Locale.getDefault(),
        locality: String = "",
        fallbackLocality: String = "",
        savedLocationOnly: Boolean = false
    ): String {
        val requestedLocality = locality.trim().take(120)
        val coordinates: Pair<Double, Double>
        val placeLabel: String
        if (requestedLocality.isNotBlank()) {
            val encoded = java.net.URLEncoder.encode(requestedLocality, "UTF-8")
            val geocodeConnection = (URL("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json").openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "JuanitaAI-Android")
            }
            val resolved = try {
                val json = JSONObject(geocodeConnection.inputStream.bufferedReader().use { it.readText() })
                val result = json.optJSONArray("results")?.optJSONObject(0)
                    ?: return "Weather unavailable: could not resolve the locality '$requestedLocality'. Ask the user to specify a nearby city or region."
                val lat = result.optDouble("latitude", Double.NaN)
                val lon = result.optDouble("longitude", Double.NaN)
                if (!lat.isFinite() || !lon.isFinite()) return "Weather unavailable: geocoding returned no valid coordinates for '$requestedLocality'."
                Triple(lat, lon, listOf(result.optString("name"), result.optString("admin1"), result.optString("country")).filter { it.isNotBlank() }.distinct().joinToString(", "))
            } catch (failure: Exception) {
                return "Weather unavailable: locality lookup failed (${failure.javaClass.simpleName})."
            } finally {
                geocodeConnection.disconnect()
            }
            coordinates = resolved.first to resolved.second
            placeLabel = resolved.third
        } else {
            fun useSavedLocality(reason: String): String {
                val cached = LastKnownLocationStore.load(context)
                if (cached != null && !savedLocationOnly) {
                    val savedPositionWeather = readWeather(context, locale, savedLocationOnly = true)
                    if (savedPositionWeather.startsWith("Weather for ")) {
                        val ageMinutes = ((System.currentTimeMillis() - cached.capturedAtMillis).coerceAtLeast(0L)) / 60_000L
                        return "Fresh GPS unavailable ($reason). Using the last valid device position, captured $ageMinutes minutes ago; this is not claimed to be live. $savedPositionWeather"
                    }
                }
                if (fallbackLocality.isBlank()) return reason
                val saved = readWeather(context, locale, locality = fallbackLocality)
                return if (saved.startsWith("Weather for ")) {
                    "No usable current or saved GPS position ($reason). Using the configured emergency fallback locality, not claiming it is the current location. $saved"
                } else {
                    "$reason Configured fallback locality also unavailable: $saved"
                }
            }
            if (savedLocationOnly) {
                val cached = LastKnownLocationStore.load(context)
                    ?: return "Weather unavailable: no saved device position is available."
                coordinates = cached.latitude to cached.longitude
                placeLabel = cached.label.ifBlank { "last saved device location" }
            } else {
            val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!fine && !coarse) return useSavedLocality("Weather unavailable: location permission is missing. Ask the user for a town or city; a locality can be checked without GPS.")
            // Use the same fused location source as the main assistant. LocationManager's
            // provider cache can be empty even when the phone has a usable fused fix.
            // Balanced accuracy is sufficient for local weather and avoids forcing GPS.
            val location = runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cancellation = CancellationTokenSource()
                try {
                    runCatching {
                        Tasks.await(
                            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token),
                            8,
                            TimeUnit.SECONDS
                        )
                    }.getOrNull() ?: runCatching {
                        Tasks.await(client.lastLocation, 2, TimeUnit.SECONDS)
                    }.getOrNull()
                } finally {
                    cancellation.cancel()
                }
            }.getOrNull() ?: return useSavedLocality("Weather unavailable: the phone has no recent fused location fix. Ask the user for a town or city.")
            val rawFixAgeMs = System.currentTimeMillis() - location.time
            if (rawFixAgeMs < -30_000L) {
                return useSavedLocality("Weather unavailable: the phone location timestamp is in the future. Ask the user for a town or city.")
            }
            val fixAgeMs = rawFixAgeMs.coerceAtLeast(0L)
            if (fixAgeMs > 30 * 60 * 1000L) {
                return useSavedLocality("Weather unavailable: the last phone location is stale (${fixAgeMs / 60_000L} minutes old). Ask the user for a locality.")
            }
            if (!location.latitude.isFinite() || location.latitude !in -90.0..90.0 ||
                !location.longitude.isFinite() || location.longitude !in -180.0..180.0
            ) {
                return useSavedLocality("Weather unavailable: the phone returned invalid coordinates. Ask the user for a town or city.")
            }
            if (!location.hasAccuracy() || !location.accuracy.isFinite() || location.accuracy > 20_000f) {
                val accuracy = if (location.hasAccuracy() && location.accuracy.isFinite()) location.accuracy.toInt() else -1
                return useSavedLocality("Weather unavailable: the phone location is not accurate enough (accuracy ${accuracy}m). Ask the user for a town or city.")
            }
            LastKnownLocationStore.save(context, location, "Posizione del dispositivo")
            coordinates = location.latitude to location.longitude
            placeLabel = "current phone location (fresh fused fix, accuracy ${location.accuracy.toInt()}m)"
            }
        }

        val models = listOf(
            "ecmwf_ifs025" to "ECMWF",
            "icon_seamless" to "DWD ICON",
            "ncep_gfs_seamless" to "NOAA GFS"
        )
        val results = models.mapNotNull { (modelId, label) ->
            runCatching {
                // Open-Meteo coordinates are rounded to four decimals to avoid unnecessary precision.
                val lat = String.format(Locale.US, "%.4f", coordinates.first)
                val lon = String.format(Locale.US, "%.4f", coordinates.second)
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&models=$modelId" +
                        "&current=temperature_2m,apparent_temperature,precipitation,wind_speed_10m" +
                        "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1"
                )
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4000
                    readTimeout = 4000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "JuanitaAI-Android")
                }
                try {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val current = json.getJSONObject("current")
                    val daily = json.getJSONObject("daily")
                    ModelWeather(
                        model = label,
                        temperature = current.optDouble("temperature_2m", Double.NaN),
                        feelsLike = current.optDouble("apparent_temperature", Double.NaN),
                        wind = current.optDouble("wind_speed_10m", Double.NaN),
                        precipitation = current.optDouble("precipitation", Double.NaN),
                        minimum = daily.getJSONArray("temperature_2m_min").optDouble(0, Double.NaN),
                        maximum = daily.getJSONArray("temperature_2m_max").optDouble(0, Double.NaN),
                        rainChance = daily.getJSONArray("precipitation_probability_max").optDouble(0, Double.NaN)
                    )
                } finally { connection.disconnect() }
            }.getOrNull()
        }
        if (results.isEmpty()) return "Weather unavailable: none of the weather models responded."

        fun average(selector: (ModelWeather) -> Double): Double {
            val values = results.map(selector).filter { it.isFinite() }
            return if (values.isEmpty()) Double.NaN else values.average()
        }
        val temperatures = results.map { it.temperature }.filter { it.isFinite() }
        val spread = if (temperatures.size > 1) temperatures.maxOrNull()!! - temperatures.minOrNull()!! else 0.0
        val sources = results.joinToString(", ") { it.model }
        val confidenceNote = if (results.size >= 2 && spread <= 3.0) {
            "The models broadly agree on the current temperature."
        } else if (results.size >= 2) {
            "The models differ by about ${String.format(locale, "%.1f", spread)} degrees: report the range and do not present the average as certain."
        } else {
            "Only one model is available; the result has not been cross-checked."
        }
        val checkedAt = java.time.ZonedDateTime.now().format(java.time.format.DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        return "Weather for $placeLabel. Open-Meteo, comparison of ${results.size} models ($sources), checked at $checkedAt; current average temperature ${String.format(locale, "%.1f", average { it.temperature })}°C; " +
            "average feels-like temperature ${String.format(locale, "%.1f", average { it.feelsLike })}°C; average wind ${String.format(locale, "%.0f", average { it.wind })} km/h; " +
            "average low ${String.format(locale, "%.1f", average { it.minimum })}°C, average high ${String.format(locale, "%.1f", average { it.maximum })}°C; " +
            "average precipitation probability ${String.format(locale, "%.0f", average { it.rainChance })}%. $confidenceNote"
    }

}
