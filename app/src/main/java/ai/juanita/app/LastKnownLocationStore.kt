package ai.juanita.app

import android.content.Context
import android.location.Location
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Stores a single, replace-only location snapshot for alarm weather fallback.
 * No location history, background tracking, or cloud sync.
 */
data class SavedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val capturedAtMillis: Long,
    val accuracyMeters: Float,
    val label: String
)

object LastKnownLocationStore {
    private const val PREFS = "juanita_last_location"
    private const val KEY_LATITUDE = "latitude"
    private const val KEY_LONGITUDE = "longitude"
    private const val KEY_CAPTURED_AT = "captured_at"
    private const val KEY_ACCURACY = "accuracy_meters"
    private const val KEY_LABEL = "label"
    private val MAX_AGE_MILLIS = TimeUnit.DAYS.toMillis(7)

    fun save(context: Context, location: Location, label: String = "") {
        if (!location.latitude.isFinite() || location.latitude !in -90.0..90.0 ||
            !location.longitude.isFinite() || location.longitude !in -180.0..180.0 ||
            !location.hasAccuracy() || !location.accuracy.isFinite() ||
            location.accuracy > 20_000f
        ) return
        val now = System.currentTimeMillis()
        if (location.time <= 0L || location.time > now + 30_000L ||
            now - location.time > TimeUnit.MINUTES.toMillis(30)
        ) return

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_LATITUDE, String.format(Locale.US, "%.4f", location.latitude))
            .putString(KEY_LONGITUDE, String.format(Locale.US, "%.4f", location.longitude))
            .putLong(KEY_CAPTURED_AT, location.time)
            .putFloat(KEY_ACCURACY, location.accuracy)
            .putString(KEY_LABEL, label.take(120))
            .apply()
    }

    fun load(context: Context): SavedDeviceLocation? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val latitude = prefs.getString(KEY_LATITUDE, null)?.toDoubleOrNull() ?: return null
        val longitude = prefs.getString(KEY_LONGITUDE, null)?.toDoubleOrNull() ?: return null
        val capturedAt = prefs.getLong(KEY_CAPTURED_AT, 0L)
        val accuracy = prefs.getFloat(KEY_ACCURACY, -1f)
        val now = System.currentTimeMillis()
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0 ||
            capturedAt <= 0L || capturedAt > now + 30_000L ||
            now - capturedAt > MAX_AGE_MILLIS ||
            !accuracy.isFinite() || accuracy < 0f || accuracy > 20_000f
        ) return null
        return SavedDeviceLocation(
            latitude = latitude,
            longitude = longitude,
            capturedAtMillis = capturedAt,
            accuracyMeters = accuracy,
            label = prefs.getString(KEY_LABEL, "").orEmpty()
        )
    }
}