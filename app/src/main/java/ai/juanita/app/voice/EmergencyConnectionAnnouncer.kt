package ai.juanita.app.voice

import android.content.Context
import android.media.AudioAttributes
import android.os.PowerManager
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * On-device-only fallback for connection announcements while the display is off.
 * Gemini Live remains the normal conversation voice; no cloud TTS is used here.
 */
class EmergencyConnectionAnnouncer(context: Context) {
    private val appContext = context.applicationContext
    @Volatile private var engine: TextToSpeech? = null
    @Volatile private var initialized = false
    @Volatile private var pending: PendingAnnouncement? = null
    @Volatile private var lastMessage = ""
    @Volatile private var lastSpokenAt = 0L

    private data class PendingAnnouncement(val text: String, val languageTag: String, val masculine: Boolean)

    @Synchronized
    fun announceIfDisplayOff(status: String, characterName: String, languageTag: String, masculine: Boolean = false) {
        val power = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
        if (power.isInteractive) return
        val message = EmergencyConnectionMessages.forStatus(status, characterName, languageTag, masculine) ?: return
        val now = SystemClock.elapsedRealtime()
        if (message == lastMessage && now - lastSpokenAt < DEDUPLICATION_WINDOW_MS) return
        lastMessage = message
        lastSpokenAt = now
        val announcement = PendingAnnouncement(message, languageTag, masculine)
        if (initialized) {
            speak(announcement)
            return
        }
        pending = announcement
        if (engine == null) {
            engine = TextToSpeech(appContext) { result ->
                val readyEngine = engine
                if (result != TextToSpeech.SUCCESS || readyEngine == null) {
                    Log.w(TAG, "Local emergency speech engine is unavailable")
                    pending = null
                    readyEngine?.shutdown()
                    engine = null
                    return@TextToSpeech
                }
                runCatching {
                    readyEngine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    val requested = Locale.forLanguageTag(pending?.languageTag.orEmpty())
                    val chosen = if (readyEngine.isLanguageAvailable(requested) >= TextToSpeech.LANG_AVAILABLE) {
                        requested
                    } else {
                        Locale.getDefault()
                    }
                    readyEngine.language = chosen
                    initialized = true
                    pending?.let(::speak)
                    pending = null
                }.onFailure {
                    Log.w(TAG, "Unable to initialize local emergency speech", it)
                    pending = null
                    initialized = false
                    engine?.shutdown()
                    engine = null
                }
            }
        }
    }

    private fun speak(announcement: PendingAnnouncement) {
        val current = engine ?: return
        if (!initialized) {
            pending = announcement
            return
        }
        runCatching {
            current.speak(
                announcement.text,
                TextToSpeech.QUEUE_FLUSH,
                null,
                "juanita_connection_${SystemClock.elapsedRealtime()}"
            )
        }.onFailure { Log.w(TAG, "Local emergency announcement failed", it) }
    }

    @Synchronized
    fun shutdown() {
        pending = null
        initialized = false
        engine?.stop()
        engine?.shutdown()
        engine = null
    }

    companion object {
        private const val TAG = "JuanitaEmergencyTTS"
        private const val DEDUPLICATION_WINDOW_MS = 8_000L
    }
}
