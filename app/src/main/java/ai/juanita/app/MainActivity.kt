package ai.juanita.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.ComponentName
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.IBinder
import android.os.Bundle
import android.view.WindowManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import ai.juanita.app.ai.GeminiLiveAssistant
import androidx.core.content.FileProvider
import android.widget.Toast
import java.io.File
import ai.juanita.app.ai.PersonaProfile
import ai.juanita.app.ai.colorfulLanguageInstruction
import ai.juanita.app.avatar.LiveExpressionScreen
import ai.juanita.app.data.AssistantPreferences
import ai.juanita.app.diagnostics.VoiceDiagnosticLog
import ai.juanita.app.alarm.AlarmSection
import ai.juanita.app.memory.EncryptedMemoryStore
import ai.juanita.app.memory.MemoryItem
import ai.juanita.app.memory.VisualMemoryStore
import ai.juanita.app.memory.VisualMemoryMatch
import ai.juanita.app.memory.VisualMemorySection
import ai.juanita.app.profile.PersonalProfileStore
import ai.juanita.app.profile.PersonalProfileSection
import ai.juanita.app.memory.ImprovementReport
import ai.juanita.app.identity.DigitalIdentitySection
import ai.juanita.app.identity.DigitalIdentity
import ai.juanita.app.identity.CulturalOrigin
import ai.juanita.app.identity.IdentityPresentation
import ai.juanita.app.identity.DigitalIdentityStore
import ai.juanita.app.identity.RegionalTtsTargetCatalog
import ai.juanita.app.identity.toSystemInstruction
import ai.juanita.app.voice.RegionalVoiceLabSection
import ai.juanita.app.vision.WebLinksSection
import ai.juanita.app.vision.VisualSearchResultDialog
import java.util.Locale
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class VoiceLanguage(val label: String, val tag: String) {
    val locale: Locale get() = Locale.forLanguageTag(tag)
}

private data class RegionalDialect(
    val id: String,
    val label: String,
    val languageTag: String,
    val sample: String,
    val note: String
)

private data class LiveVoice(
    val id: String,
    val label: String,
    val quality: String,
    val gender: String
)

private val liveVoices = listOf(
    // Voci femminili — catalogo Gemini Live
    LiveVoice("Kore", "Kore", "Ferma ed equilibrata", "FEMMINILE"),
    LiveVoice("Aoede", "Aoede", "Fresca e ariosa", "FEMMINILE"),
    LiveVoice("Sulafat", "Sulafat", "Calda e avvolgente", "FEMMINILE"),
    LiveVoice("Achernar", "Achernar", "Morbida e delicata", "FEMMINILE"),
    LiveVoice("Vindemiatrix", "Vindemiatrix", "Dolce e gentile", "FEMMINILE"),
    LiveVoice("Zephyr", "Zephyr", "Vivace e luminosa", "FEMMINILE"),
    LiveVoice("Pulcherrima", "Pulcherrima", "Decisa e presente", "FEMMINILE"),
    LiveVoice("Autonoe", "Autonoe", "Brillante", "FEMMINILE"),
    LiveVoice("Callirrhoe", "Callirrhoe", "Rilassata e naturale", "FEMMINILE"),
    LiveVoice("Despina", "Despina", "Morbida e fluida", "FEMMINILE"),
    LiveVoice("Erinome", "Erinome", "Chiara", "FEMMINILE"),
    LiveVoice("Gacrux", "Gacrux", "Matura", "FEMMINILE"),
    LiveVoice("Laomedeia", "Laomedeia", "Vivace ed energica", "FEMMINILE"),
    LiveVoice("Leda", "Leda", "Giovane e fresca", "FEMMINILE"),

    // Voci maschili — catalogo Gemini Live
    LiveVoice("Achird", "Achird", "Amichevole", "MASCHILE"),
    LiveVoice("Algenib", "Algenib", "Profonda e roca", "MASCHILE"),
    LiveVoice("Algieba", "Algieba", "Morbida e fluida", "MASCHILE"),
    LiveVoice("Alnilam", "Alnilam", "Ferma e decisa", "MASCHILE"),
    LiveVoice("Charon", "Charon", "Informativa e chiara", "MASCHILE"),
    LiveVoice("Enceladus", "Enceladus", "Bassa e ariosa", "MASCHILE"),
    LiveVoice("Fenrir", "Fenrir", "Energica", "MASCHILE"),
    LiveVoice("Iapetus", "Iapetus", "Chiara", "MASCHILE"),
    LiveVoice("Orus", "Orus", "Ferma e autorevole", "MASCHILE"),
    LiveVoice("Puck", "Puck", "Vivace", "MASCHILE"),
    LiveVoice("Rasalgethi", "Rasalgethi", "Informativa", "MASCHILE"),
    LiveVoice("Sadachbia", "Sadachbia", "Vivace e dinamica", "MASCHILE"),
    LiveVoice("Sadaltager", "Sadaltager", "Esperta e sicura", "MASCHILE"),
    LiveVoice("Schedar", "Schedar", "Neutra ed equilibrata", "MASCHILE"),
    LiveVoice("Umbriel", "Umbriel", "Rilassata e colloquiale", "MASCHILE"),
    LiveVoice("Zubenelgenubi", "Zubenelgenubi", "Disinvolta e naturale", "MASCHILE")
)

private val voiceLanguages = listOf(
    VoiceLanguage("Español (España)", "es-ES"),
    VoiceLanguage("Italiano", "it-IT"),
    VoiceLanguage("Čeština", "cs-CZ"),
    VoiceLanguage("English", "en-US"),
    VoiceLanguage("Español (Colombia)", "es-CO")
)

class MainActivity : ComponentActivity() {
    private lateinit var preferences: AssistantPreferences
    private val lifecycleDiagnostics by lazy { VoiceDiagnosticLog.shared(applicationContext) }
    private var keepScreenOnForCall = false
    private var pendingSharedWebLink: String? = null
    private var screenOffReceiverRegistered = false
    /** Requests the Compose call window to disappear without stopping an opted-in Live session. */
    var screenOffUiDismissRequested by mutableStateOf(false)
        private set

    fun consumeScreenOffUiDismissRequest() {
        lifecycleDiagnostics.event("activity.screen_off_ui_dismiss_consumed")
        screenOffUiDismissRequested = false
    }

    // Keep the full-screen Compose Live expression window
    // behind Samsung/Android keyguard as soon as the physical display turns off.
    // The foreground voice service is independent and continues only under its
    // existing explicit background-consent policy.
    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    lifecycleDiagnostics.event("activity.screen_off", "action=move_task_to_back")
                    // Dismiss the full-screen expression window independently from the
                    // voice service. onDismiss would stop Live, which is not what screen-off
                    // means when the user explicitly authorized background continuation.
                    screenOffUiDismissRequested = true
                    moveTaskToBack(true)
                }
                Intent.ACTION_SCREEN_ON -> lifecycleDiagnostics.event("activity.screen_on")
            }
        }
    }

    private fun captureSharedWebLink(incoming: Intent?) {
        if (incoming?.action != Intent.ACTION_SEND || incoming.type?.startsWith("text/") != true) return
        val sharedText = incoming.getStringExtra(Intent.EXTRA_TEXT).orEmpty().trim()
        val match = sharedText.split(Regex("\\s+")).firstOrNull { it.startsWith("https://", true) || it.startsWith("http://", true) }
        if (!match.isNullOrBlank()) {
            pendingSharedWebLink = match.trimEnd('.', ',', ';')
            Toast.makeText(this, "Link ricevuto. Avvia Juanita per analizzarlo.", Toast.LENGTH_LONG).show()
            lifecycleDiagnostics.event("web_page.share_received", "urlLength=" + (pendingSharedWebLink?.length ?: 0))
        }
    }

    fun takePendingSharedWebLink(): String? {
        val link = pendingSharedWebLink
        pendingSharedWebLink = null
        return link
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureSharedWebLink(intent)
    }

    override fun onResume() {
        super.onResume()
        lifecycleDiagnostics.event("activity.on_resume")
        if (keepScreenOnForCall) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        runCatching {
            startService(Intent(this, JuanitaVoiceService::class.java).setAction(JuanitaVoiceService.ACTION_ACTIVITY_FOREGROUND))
        }.onFailure { Log.w("MainActivity", "Unable to notify voice service that UI returned to foreground", it) }
    }

    override fun onPause() {
        lifecycleDiagnostics.event("activity.on_pause")
        // Never let an active call keep the display awake after Juanita leaves the foreground.
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        super.onPause()
    }

    override fun onStop() {
        lifecycleDiagnostics.event("activity.on_stop", "finishing=$isFinishing; changingConfig=$isChangingConfigurations")
        // A task moved behind the lock screen/Home may keep an explicitly authorized
        // Live session in the foreground service. A task that is actually finishing
        // must never enqueue a background-continuation command: explicit app exit wins.
        if (!isFinishing && !isChangingConfigurations) {
            runCatching {
                startService(Intent(this, JuanitaVoiceService::class.java)
                    .setAction(JuanitaVoiceService.ACTION_ACTIVITY_BACKGROUND))
            }.onFailure {
                Log.w("MainActivity", "Unable to notify voice service that UI moved to background", it)
            }
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (screenOffReceiverRegistered) {
            runCatching { unregisterReceiver(screenOffReceiver) }
            screenOffReceiverRegistered = false
        }
        super.onDestroy()
    }

    fun setCallScreenKeepAwake(enabled: Boolean) {
        keepScreenOnForCall = enabled
        if (enabled) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureSharedWebLink(intent)
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        screenOffReceiverRegistered = true
        preferences = AssistantPreferences(applicationContext)
        val memoryStore = EncryptedMemoryStore.getInstance(applicationContext)
        val visualMemoryStore = VisualMemoryStore.getInstance(applicationContext)
        val personalProfileStore = PersonalProfileStore(applicationContext)
        val digitalIdentityStore = DigitalIdentityStore(applicationContext)
        val initialDigitalIdentities = runCatching { digitalIdentityStore.list() }.getOrDefault(emptyList())
        // Encrypted memory/report records are loaded by their Compose sections on Dispatchers.IO.
        // Do not decrypt the archive while Activity.onCreate is running on the Main thread.
        val initialActiveDigitalIdentityId = preferences.activeDigitalIdentityId
            ?.takeIf { selectedId -> initialDigitalIdentities.any { it.id == selectedId && !it.archived } }
            .also { validId ->
                if (preferences.activeDigitalIdentityId != validId) preferences.activeDigitalIdentityId = validId
            }

        val savedPersona = PersonaProfile(
            name = preferences.assistantName,
            gender = preferences.assistantGender,
            irony = preferences.irony,
            sweetness = preferences.sweetness,
            sensuality = preferences.sensuality,
            seriousness = preferences.seriousness,
            friendliness = preferences.friendliness,
            curiosity = preferences.curiosity,
            expressiveness = preferences.expressiveness,
            formality = preferences.formality,
            empathy = preferences.empathy
        )

        setContent {
            JuanitaApp(
                initialLanguageTag = preferences.languageTag,
                initialOnboardingCompleted = preferences.hasCompletedOnboarding && initialDigitalIdentities.any { !it.archived },
                initialDialectId = preferences.dialectId,
                initialName = preferences.assistantName,
                initialAssistantGender = preferences.assistantGender,
                initialLiveVoiceName = preferences.liveVoiceName,
                initialWakePhrase = preferences.wakePhrase,
                initialAllowColorfulLanguage = preferences.allowColorfulLanguage,
                initialPersona = savedPersona,
                initialDigitalIdentities = initialDigitalIdentities,
                initialActiveDigitalIdentityId = initialActiveDigitalIdentityId,
                onActiveDigitalIdentityChanged = { preferences.activeDigitalIdentityId = it },
                onCompleteInitialSetup = { preferences.hasCompletedOnboarding = true },
                initialArchiveEnabled = memoryStore.isConversationArchiveEnabled,
                initialAutoMemoryEnabled = memoryStore.isAutomaticMemoryEnabled,
                initialMemories = emptyList(),
                initialMemoryLoadError = null,
                // The archive is loaded asynchronously only when its tab is opened; do not scan/decrypt it during Activity composition.
                initialArchivedConversations = emptyList(),
                initialImprovementReports = emptyList(),
                onSaveImprovementReport = { title, type, area, observed, evidence, expected, acceptance ->
                    memoryStore.addImprovementReport(title, type, area, observed, evidence, expected, acceptance)
                },
                onRefreshImprovementReports = { memoryStore.listImprovementReports() },
                onDeleteImprovementReports = { memoryStore.deleteImprovementReports(it) },
                initialRetentionDays = memoryStore.archiveRetentionDays,
                onArchiveEnabledChanged = { memoryStore.setConversationArchiveEnabled(it) },
                onAutoMemoryEnabledChanged = { memoryStore.setAutomaticMemoryEnabled(it) },
                onRefreshMemories = { memoryStore.listMemories() },
                onSaveVisualReference = { bitmap, name, category, description, contextText, relationships, scope ->
                    visualMemoryStore.saveReference(bitmap, name, category, description, contextText, relationships, scope)
                },
                onFindVisualMatches = { bitmap, scope ->
                    visualMemoryStore.findSimilarReferences(bitmap, scope, maxHammingDistance = 10, limit = 3)
                },
                onLoadVisualReferences = { scope -> visualMemoryStore.listReferences(scope) },
                onLoadVisualImage = { id -> visualMemoryStore.loadReferenceBitmap(id) },
                onDeleteVisualReference = { id -> visualMemoryStore.deleteReference(id) },
                onSaveMemory = { text ->
                    val selectedScope = preferences.activeDigitalIdentityId?.let { selectedId ->
                        runCatching { digitalIdentityStore.get(selectedId)?.effectiveMemoryScopeId }.getOrNull()
                    }
                    memoryStore.addMemory(text, personaId = selectedScope)
                },
                onDeleteMemory = { memoryStore.deleteMemory(it) },
                onDeleteMemories = { memoryStore.deleteMemories(it) },
                onUpdateMemory = { id, text -> memoryStore.updateMemory(id, text) },
                 onConfirmMemory = { id -> memoryStore.confirmMemory(id) },
                onClearMemories = { memoryStore.clearPersonalMemories() },
                onResetMemoryAndArchive = {
                    check(JuanitaVoiceService.stopAndAwait(applicationContext)) {
                        "Il servizio vocale non ha confermato la chiusura: memoria e archivio non sono stati cancellati."
                    }
                    memoryStore.clearAll()
                    // The encrypted personal profile is a separate store from memories/archive.
                    // A memory+archive reset must erase it too, otherwise Live can still recall
                    // facts such as the user's name, birthday or home locality.
                    personalProfileStore.clear()
                },
                onFactoryReset = { preserveCharacters ->
                    // Reset app-owned state without touching Android permissions or app signing.
                    // Preserve persona definitions only when explicitly requested.
                    check(JuanitaVoiceService.stopAndAwait(applicationContext)) {
                        "Il servizio vocale non ha confermato la chiusura: nessun dato è stato cancellato. Riprova dopo aver terminato la conversazione."
                    }
                    ai.juanita.app.alarm.JuanitaAlarmScheduler.cancel(applicationContext)
                    memoryStore.clearAll()
                    personalProfileStore.clear()
                    val savedCharacter = if (preserveCharacters) {
                        listOf(
                            preferences.languageTag, preferences.dialectId, preferences.liveVoiceName,
                            preferences.wakePhrase, preferences.assistantName, preferences.assistantGender,
                            preferences.irony, preferences.sweetness, preferences.sensuality,
                            preferences.seriousness, preferences.friendliness, preferences.curiosity,
                            preferences.expressiveness, preferences.formality, preferences.empathy,
                            preferences.activeDigitalIdentityId, preferences.allowColorfulLanguage
                        )
                    } else null
                    if (!preserveCharacters) {
                        // Delete the whole encrypted identity directory, including interrupted writes,
                        // without needing to decrypt profiles that are about to be erased.
                        check(File(applicationContext.filesDir, "juanita_digital_identities").deleteRecursively() ||
                            !File(applicationContext.filesDir, "juanita_digital_identities").exists()) {
                            "Impossibile eliminare i personaggi salvati"
                        }
                    }
                    // Clear every Juanita-owned preference file, including stores added by
                    // later features. Keep the memory generation fence and preserved identities.
                    val sharedPreferencesDirectory = File(applicationContext.applicationInfo.dataDir, "shared_prefs")
                    sharedPreferencesDirectory.listFiles().orEmpty()
                        .filter { it.isFile && it.name.endsWith(".xml") }
                        .forEach { preferenceFile ->
                            val name = preferenceFile.name.removeSuffix(".xml")
                            if (name.startsWith("juanita_") && name != "juanita_encrypted_memory") {
                                check(applicationContext.getSharedPreferences(name, android.content.Context.MODE_PRIVATE)
                                    .edit().clear().commit()) { "Impossibile azzerare le preferenze $name" }
                            }
                        }
                    // Remove every other app-private persistent file. In character-preserving
                    // mode retain only the encrypted identity collection.
                    val preservedCharacterFiles = if (preserveCharacters) {
                        setOf("juanita_digital_identities")
                    } else emptySet()
                    applicationContext.filesDir.listFiles().orEmpty()
                        .filterNot { it.name in preservedCharacterFiles }
                        .forEach { file ->
                            check(file.deleteRecursively()) { "Impossibile eliminare i dati locali: ${file.name}" }
                        }
                    applicationContext.noBackupFilesDir.listFiles().orEmpty().forEach { file ->
                        check(file.deleteRecursively()) { "Impossibile eliminare il backup locale: ${file.name}" }
                    }
                    applicationContext.getExternalFilesDir(null)?.listFiles().orEmpty().forEach { file ->
                        check(file.deleteRecursively()) { "Impossibile eliminare il file esterno dell'app: ${file.name}" }
                    }
                    savedCharacter?.let { values ->
                        preferences.languageTag = values[0] as String
                        preferences.dialectId = values[1] as String
                        preferences.liveVoiceName = values[2] as String
                        preferences.wakePhrase = values[3] as String
                        preferences.assistantName = values[4] as String
                        preferences.assistantGender = values[5] as String
                        preferences.irony = values[6] as Float
                        preferences.sweetness = values[7] as Float
                        preferences.sensuality = values[8] as Float
                        preferences.seriousness = values[9] as Float
                        preferences.friendliness = values[10] as Float
                        preferences.curiosity = values[11] as Float
                        preferences.expressiveness = values[12] as Float
                        preferences.formality = values[13] as Float
                        preferences.empathy = values[14] as Float
                        preferences.activeDigitalIdentityId = values[15] as String?
                        preferences.allowColorfulLanguage = values[16] as Boolean
                    }
                    check(applicationContext.cacheDir.deleteRecursively() || !applicationContext.cacheDir.exists()) {
                        "Impossibile eliminare la cache dell'app"
                    }
                    check(applicationContext.codeCacheDir.deleteRecursively() || !applicationContext.codeCacheDir.exists()) {
                        "Impossibile eliminare la cache di compilazione"
                    }
                    applicationContext.externalCacheDir?.let { directory ->
                        check(directory.deleteRecursively() || !directory.exists()) {
                            "Impossibile eliminare la cache esterna dell'app"
                        }
                    }
                    preferences.hasCompletedOnboarding = preserveCharacters
                    runOnUiThread {
                        val restart = Intent(applicationContext, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                        startActivity(restart)
                        finish()
                    }
                },
                onDeleteConversation = { memoryStore.deleteConversation(it) },
                onDeleteArchiveRange = { start, end -> memoryStore.deleteArchiveRange(start, end) },
                onListConversationTurns = { sessionId, pageIndex, pageSize -> memoryStore.listConversationTurnsPage(sessionId, pageIndex, pageSize) },
                onDeleteConversationRange = { id, start, end -> memoryStore.deleteConversationRange(id, start, end) },
                onRefreshArchive = { memoryStore.listArchivedConversations() },
                 onSearchArchive = { query -> memoryStore.searchArchivedTurns(query, limit = 12) },
                onClearArchive = { memoryStore.clearConversationArchive() },
                onRetentionChanged = { memoryStore.archiveRetentionDays = it },
                onLanguageSelected = { preferences.languageTag = it },
                onDialectSelected = { dialectId, languageTag ->
                    preferences.dialectId = dialectId
                    preferences.languageTag = languageTag
                },
                onNameChanged = { preferences.assistantName = it },
                onIdentityChanged = { preferences.assistantGender = it },
                onLiveVoiceChanged = { preferences.liveVoiceName = it },
                onWakePhraseChanged = { preferences.wakePhrase = it },
                onPersonaChanged = { profile ->
                    preferences.irony = profile.irony
                    preferences.sweetness = profile.sweetness
                    preferences.sensuality = profile.sensuality
                    preferences.seriousness = profile.seriousness
                    preferences.friendliness = profile.friendliness
                    preferences.curiosity = profile.curiosity
                    preferences.expressiveness = profile.expressiveness
                    preferences.formality = profile.formality
                    preferences.empathy = profile.empathy
                },
            )
        }
    }

}

@Composable
private fun JuanitaApp(
    initialLanguageTag: String,
    initialOnboardingCompleted: Boolean,
    initialDialectId: String,
    initialName: String,
    initialAssistantGender: String,
    initialLiveVoiceName: String,
    initialWakePhrase: String,
    initialAllowColorfulLanguage: Boolean,
    initialPersona: PersonaProfile,
    initialDigitalIdentities: List<DigitalIdentity>,
    initialActiveDigitalIdentityId: String?,
    onActiveDigitalIdentityChanged: (String?) -> Unit,
    onCompleteInitialSetup: (String) -> Unit,
    initialArchiveEnabled: Boolean,
    initialAutoMemoryEnabled: Boolean,
    initialMemories: List<MemoryItem>,
    initialMemoryLoadError: String?,
    initialArchivedConversations: List<EncryptedMemoryStore.ArchivedConversation>,
    initialImprovementReports: List<ImprovementReport>,
    onSaveImprovementReport: (String, String, String, String, String, String, String) -> ImprovementReport,
    onRefreshImprovementReports: () -> List<ImprovementReport>,
    onDeleteImprovementReports: (Set<String>) -> Unit,
    initialRetentionDays: Int,
    onArchiveEnabledChanged: (Boolean) -> Unit,
    onAutoMemoryEnabledChanged: (Boolean) -> Unit,
    onRefreshMemories: () -> List<MemoryItem>,
    onSaveVisualReference: suspend (Bitmap, String, String, String, String, String, String) -> Unit,
    onFindVisualMatches: suspend (Bitmap, String) -> List<VisualMemoryMatch>,
    onLoadVisualReferences: (String) -> List<ai.juanita.app.memory.VisualMemoryReference>,
    onLoadVisualImage: (String) -> Bitmap?,
    onDeleteVisualReference: (String) -> Unit,
    onSaveMemory: (String) -> MemoryItem,
    onDeleteMemory: (String) -> Unit,
    onDeleteMemories: (Set<String>) -> Unit,
    onUpdateMemory: (String, String) -> Boolean,
    onConfirmMemory: (String) -> Boolean,
     onClearMemories: () -> Unit,
    onResetMemoryAndArchive: suspend () -> Unit,
    onFactoryReset: suspend (preserveCharacters: Boolean) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onDeleteArchiveRange: (Long, Long) -> Unit,
    onListConversationTurns: (String, Int, Int) -> EncryptedMemoryStore.ArchivedTurnPage,
    onDeleteConversationRange: (String, Long, Long) -> Unit,
    onRefreshArchive: () -> List<EncryptedMemoryStore.ArchivedConversation>,
    onSearchArchive: (String) -> List<EncryptedMemoryStore.ArchivedSearchHit>,
    onClearArchive: () -> Unit,
    onRetentionChanged: (Int) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onDialectSelected: (String, String) -> Unit,
    onNameChanged: (String) -> Unit,
    onIdentityChanged: (String) -> Unit,
    onLiveVoiceChanged: (String) -> Unit,
    onWakePhraseChanged: (String) -> Unit,
    onPersonaChanged: (PersonaProfile) -> Unit,
) {
    val context = LocalContext.current
    val background = Color(0xFF090A0C)
    val panel = Color(0xFF17191D)
    val gold = Color(0xFFE4BD69)
    val initialLanguage = voiceLanguages.firstOrNull { it.tag == initialLanguageTag } ?: voiceLanguages.first()
    var selectedLanguage by remember { mutableStateOf(initialLanguage) }
    var digitalIdentities by remember { mutableStateOf(initialDigitalIdentities) }
    var identityRefreshSignal by remember { mutableStateOf(0) }
    var activeDigitalIdentityId by remember { mutableStateOf(initialActiveDigitalIdentityId) }
    val activeDigitalIdentity = digitalIdentities.firstOrNull { it.id == activeDigitalIdentityId }
    var selectedLiveVoice by remember {
        mutableStateOf(liveVoices.firstOrNull { it.id == initialLiveVoiceName } ?: liveVoices.first())
    }
    var liveVoiceMenuExpanded by remember { mutableStateOf(false) }
    val dialects = listOf(
        RegionalDialect("sicilian-palermo", "Siciliano · area palermitana", "it-IT",
            "Chi bedda jurnata! Nni facemu 'na passiata?",
            "Profilo sperimentale: siciliano palermitano colloquiale; lessico e pronuncia da perfezionare con parlanti nativi."),
        RegionalDialect("canarian", "Español canario", "es-ES",
            "¡Qué día más bueno! ¿Nos damos una vueltita por la isla?",
            "Profilo sperimentale: spagnolo canario colloquiale, ritmo rilassato e lessico delle isole; timbro nativo non garantito."),
        RegionalDialect("paisa", "Colombiano paisa", "es-CO",
            "¿Qué más pues, mi amor? ¿Cómo te fue hoy? Ven, cuéntame, que quiero escucharte.",
            "Profilo sperimentale: spagnolo paisa di Antioquia/Medellín, espressioni locali e tono cordiale; timbro nativo non garantito."),
        RegionalDialect("czech-standard", "Čeština · ceco standard", "cs-CZ",
            "Ahoj, jak se dnes máš? Můžeme si v klidu popovídat.",
            "Ceco standard contemporaneo: grammatica, lessico e formulazioni naturali e chiare. La pronuncia dipende dalla voce Gemini selezionata."),
        RegionalDialect("czech-moravian", "Moravská čeština · moravo", "cs-CZ",
            "Ahoj, jak sa máš? Dneska je pěkně, tož by stálo za to vyrazit ven.",
            "Profilo moravo sperimentale: sfumature lessicali e colloquiali morave con moderazione. La Moravia ha varianti locali diverse; nessuna caricatura né promessa di accento nativo.")
    )
    var selectedDialect by remember {
        mutableStateOf(dialects.firstOrNull { it.id == initialDialectId } ?: dialects[1])
    }
    var dialectMenuExpanded by remember { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Impostazioni salvate sul dispositivo") }
    var assistantName by remember { mutableStateOf(initialName) }
    var assistantGender by remember { mutableStateOf(if (initialAssistantGender == "MASCHILE") "MASCHILE" else "FEMMINILE") }
    var assistantGenderMenuExpanded by remember { mutableStateOf(false) }
    var wakePhrase by remember { mutableStateOf(initialWakePhrase) }
    var allowColorfulLanguage by remember { mutableStateOf(initialAllowColorfulLanguage) }
    var persona by remember { mutableStateOf(initialPersona.copy(name = initialName, gender = assistantGender)) }

    fun syncWakePhraseForIdentity(identityId: String?) {
        val selectedIdentity = digitalIdentities.firstOrNull { it.id == identityId }
        val nextPhrase = when {
            selectedIdentity?.presentation == ai.juanita.app.identity.IdentityPresentation.MASCULINE -> "Hola José"
            selectedIdentity?.presentation == ai.juanita.app.identity.IdentityPresentation.FEMININE -> "Hola Juanita"
            assistantGender == "MASCHILE" -> "Hola José"
            else -> "Hola Juanita"
        }
        val currentPhrase = wakePhrase.trim()
        if (currentPhrase.equals("Hola Juanita", ignoreCase = true) ||
            currentPhrase.equals("Hola José", ignoreCase = true)
        ) {
            if (!currentPhrase.equals(nextPhrase, ignoreCase = true) &&
                JuanitaVoiceService.wakeWordEnabled.value
            ) {
                JuanitaVoiceService.disableWakeWord(context)
            }
            if (!currentPhrase.equals(nextPhrase, ignoreCase = true)) {
                wakePhrase = nextPhrase
                onWakePhraseChanged(nextPhrase)
            }
        }
    }

    val applyAssistantIdentity: (String) -> Unit = { requestedGender ->
        val nextGender = if (requestedGender == "MASCHILE") "MASCHILE" else "FEMMINILE"
        if (nextGender != assistantGender) {
            val oldDefaultWakePhrase = if (assistantGender == "MASCHILE") "Hola José" else "Hola Juanita"
            val nextName = if (nextGender == "MASCHILE") "José" else "Juanita"
            val nextDefaultWakePhrase = "Hola $nextName"
            if (wakePhrase.trim().equals(oldDefaultWakePhrase, ignoreCase = true)) {
                if (JuanitaVoiceService.wakeWordEnabled.value) {
                    JuanitaVoiceService.disableWakeWord(context)
                }
                wakePhrase = nextDefaultWakePhrase
                onWakePhraseChanged(nextDefaultWakePhrase)
            }
            assistantGender = nextGender
            onIdentityChanged(nextGender)
            assistantName = nextName
            onNameChanged(nextName)
            persona = persona.copy(name = nextName, gender = nextGender)
            onPersonaChanged(persona)
            if (selectedLiveVoice.gender != nextGender) {
                val nextVoice = liveVoices.first { it.gender == nextGender }
                selectedLiveVoice = nextVoice
                onLiveVoiceChanged(nextVoice.id)
            }
            status = "Identità $nextName salvata. Memorie e sveglie non sono state modificate."
        }
    }
    var archiveEnabled by remember { mutableStateOf(initialArchiveEnabled) }
    var memoryDraft by remember { mutableStateOf("") }
    var memories by remember { mutableStateOf(initialMemories) }
    var memoryLoadError by remember { mutableStateOf(initialMemoryLoadError) }
    var improvementReports by remember { mutableStateOf(initialImprovementReports) }
    val profileStore = remember(context) { DigitalIdentityStore(context.applicationContext) }
    val profileScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var selectedSection by remember { mutableStateOf("HOME") }
    val presencePreferences = remember(context) {
        context.getSharedPreferences("juanita_presence_preferences", android.content.Context.MODE_PRIVATE)
    }
    var backgroundContinuationAuthorized by remember {
        mutableStateOf(presencePreferences.getBoolean("background_continuation_authorized", false))
    }
    var deviceDateTime by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                deviceDateTime = ZonedDateTime.now()
                delay(1_000L)
            }
        }
    }
    var cameraServiceBinder by remember { mutableStateOf<JuanitaVoiceService.LocalBinder?>(null) }
    val cameraServiceConnection = remember(context) {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                cameraServiceBinder = service as? JuanitaVoiceService.LocalBinder
            }
            override fun onServiceDisconnected(name: ComponentName?) {
                cameraServiceBinder = null
            }
        }
    }
    DisposableEffect(context, cameraServiceConnection) {
        val bound = context.bindService(
            Intent(context, JuanitaVoiceService::class.java),
            cameraServiceConnection,
            android.content.Context.BIND_AUTO_CREATE
        )
        onDispose {
            if (bound) runCatching { context.unbindService(cameraServiceConnection) }
        }
    }
    val liveState by JuanitaVoiceService.state.collectAsState()
    val liveExpressionHint by JuanitaVoiceService.expressionHint.collectAsState()
    val liveAssistantSpeaking by JuanitaVoiceService.assistantSpeaking.collectAsState()
    val voiceSessionLabelVisible = listOf("in ascolto", "connessione a gemini live", "anteprima", "rinnovando", "chiusura", "non confermata")
        .any { liveState.contains(it, ignoreCase = true) }
    var liveSessionIdentityName by remember { mutableStateOf(activeDigitalIdentity?.displayName ?: assistantName) }
    val visionState by JuanitaVoiceService.visionState.collectAsState()
    val visualSearchResult by JuanitaVoiceService.visualSearchResult.collectAsState()
    val visualSearchStatus by JuanitaVoiceService.visualSearchStatus.collectAsState()
    var showVisualSearchDialog by remember { mutableStateOf(false) }
    LaunchedEffect(visualSearchResult) {
        if (visualSearchResult != null) showVisualSearchDialog = true
    }
    val memoryState by JuanitaVoiceService.memoryState.collectAsState()
    var liveStartError by remember { mutableStateOf<String?>(null) }
    var callScreenVisible by remember { mutableStateOf(false) }
    val screenOffHostActivity = context as? MainActivity
    val dismissCallUiOnScreenOff = screenOffHostActivity?.screenOffUiDismissRequested == true
    LaunchedEffect(dismissCallUiOnScreenOff) {
        if (dismissCallUiOnScreenOff) {
            // Hide only the separate UI window; the foreground service owns the
            // Live session and independently applies the user's background consent.
            callScreenVisible = false
            screenOffHostActivity?.consumeScreenOffUiDismissRequest()
        }
    }
    var showExitConfirmation by remember { mutableStateOf(false) }
    var exitInProgress by remember { mutableStateOf(false) }
    val hostActivity = context as? Activity
    DisposableEffect(hostActivity, callScreenVisible) {
        val window = hostActivity?.window
        (hostActivity as? MainActivity)?.setCallScreenKeepAwake(callScreenVisible)
        onDispose { (hostActivity as? MainActivity)?.setCallScreenKeepAwake(false) }
    }
    var showFirstMeeting by remember { mutableStateOf(!initialOnboardingCompleted) }
    var showPermissionOnboarding by remember {
        mutableStateOf(!context.getSharedPreferences("juanita_permission_state", android.content.Context.MODE_PRIVATE)
            .getBoolean("onboarding_completed", false))
    }
    var locationContext by remember { mutableStateOf("") }
    var locationStatus by remember { mutableStateOf("Posizione non ancora letta") }
    val uiScope = rememberCoroutineScope()
    val wakeWordListeningEnabled by JuanitaVoiceService.wakeWordEnabled.collectAsState()
    val wakeWordStatus by JuanitaVoiceService.wakeWordStatus.collectAsState()

    fun startOfflineWakeWord() {
        val baseInstruction = activeDigitalIdentity?.toSystemInstruction()
            ?: persona.toSystemInstruction(selectedLanguage.label, selectedDialect.label)
        val instruction = baseInstruction + "\n\n" + colorfulLanguageInstruction(allowColorfulLanguage)
        JuanitaVoiceService.enableWakeWord(
            context = context,
            instruction = instruction,
            voiceName = activeDigitalIdentity?.voiceName ?: selectedLiveVoice.id,
            identityId = activeDigitalIdentity?.id,
            backgroundContinuationAuthorized = backgroundContinuationAuthorized
        )
    }

    val wakeWordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startOfflineWakeWord()
        } else {
            status = "Per attivare Hola Juanita serve il permesso microfono."
        }
    }

    fun performSafeExit() {
        if (exitInProgress) return
        exitInProgress = true
        uiScope.launch {
            val stopped = JuanitaVoiceService.stopAndAwait(context)
            exitInProgress = false
            if (stopped) {
                showExitConfirmation = false
                callScreenVisible = false
                hostActivity?.finishAndRemoveTask()
            } else {
                showExitConfirmation = false
                liveStartError = "Non posso confermare la chiusura completa del microfono e della sessione. Juanita resta aperta: riprova Termina e non avviare un'altra conversazione."
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val allowed = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (allowed) {
            locationStatus = "Posizione autorizzata · acquisizione in corso"
            uiScope.launch {
                val result = runCatching { readDeviceLocationContext(context) }.getOrNull()
                locationContext = result.orEmpty()
                locationStatus = if (result.isNullOrBlank()) "Permesso attivo · posizione non ancora disponibile" else "Posizione disponibile per Juanita"
            }
        } else {
            locationStatus = "Posizione non autorizzata · Juanita continuerà a funzionare senza GPS"
        }
    }
    LaunchedEffect(Unit) {
        val fineGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val coarseGranted = androidx.core.content.ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (fineGranted || coarseGranted) {
            locationStatus = "Posizione autorizzata · acquisizione in corso"
            val result = runCatching { readDeviceLocationContext(context) }.getOrNull()
            locationContext = result.orEmpty()
            locationStatus = if (result.isNullOrBlank()) "Permesso attivo · posizione non ancora disponibile" else "Posizione disponibile per Juanita"
        } else {
            locationStatus = "Posizione facoltativa non autorizzata · puoi abilitarla in Permessi e accessi"
        }
    }
    val livePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            liveStartError = null
            uiScope.launch {
                val hasLocationPermission =
                    androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
                    androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (hasLocationPermission) {
                    locationStatus = "Aggiornamento della posizione per la nuova conversazione…"
                    locationContext = runCatching { readDeviceLocationContext(context) }.getOrNull().orEmpty()
                    locationStatus = if (locationContext.isBlank()) "GPS autorizzato ma posizione non disponibile" else "Posizione aggiornata per la conversazione"
                }
                try {
                    val instruction = buildString {
                        append(activeDigitalIdentity?.toSystemInstruction() ?: persona.toSystemInstruction(selectedLanguage.label, selectedDialect.label))
                        append("\n\n")
                        append(colorfulLanguageInstruction(allowColorfulLanguage))
                        if (activeDigitalIdentity != null) {
                            val origin = activeDigitalIdentity.origin
                            val hasIdentityDialect = activeDigitalIdentity.preferredLanguageTag.startsWith("cs", ignoreCase = true) ||
                                origin.countryCode.equals("CZ", ignoreCase = true) ||
                                origin.community.contains("paisa", ignoreCase = true) ||
                                origin.community.contains("canario", ignoreCase = true) ||
                                origin.region.contains("antioquia", ignoreCase = true) ||
                                origin.region.contains("canarias", ignoreCase = true) ||
                                origin.locality.contains("medell", ignoreCase = true) ||
                                origin.locality.contains("tenerife", ignoreCase = true)
                            if (!hasIdentityDialect) {
                                append("\n\n")
                                append(persona.regionalDialectInstruction(selectedDialect.label))
                            }
                            activeDigitalIdentity?.regionalTtsTargetId?.let { targetId ->
                                RegionalTtsTargetCatalog.byId(targetId)?.let { target ->
                                    append("\n\nSELECTED REGIONAL SPEECH DELIVERY — this is the user's explicit voice-region preference. Apply it to pronunciation, rhythm and idiomatic spoken language. It takes precedence over conflicting generic regional delivery hints, but never changes the character's identity, personality or biography.\n")
                                    append(target.delivery)
                                }
                            }
                        }
                        val sessionNow = ZonedDateTime.now()
                        append("\n\nOROLOGIO LOCALE DEL DISPOSITIVO — riferimento temporale attuale: ${sessionNow.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)}; fuso orario: ${sessionNow.zone.id}. Usa questo riferimento per distinguere passato, presente e futuro. Non inventare orari. Se l’utente chiede l’ora o la data attuale, usa lo strumento getCurrentDateTime per aggiornare il valore prima di rispondere.")
                        if (locationContext.isNotBlank()) {
                            append("\n\n")
                            append(locationContext)
                        } else {
                            append("\n\n")
                            append("La posizione GPS non è disponibile in questa sessione. Non fingere di conoscere la posizione attuale dell'utente; chiedi la località solo se serve.")
                        }
                    }
                    liveSessionIdentityName = activeDigitalIdentity?.displayName ?: assistantName
                    JuanitaVoiceService.start(
                        context,
                        instruction,
                        activeDigitalIdentity?.voiceName ?: selectedLiveVoice.id,
                        identityId = activeDigitalIdentity?.id,
                        initialPrompt = (context as? MainActivity)?.takePendingSharedWebLink()?.let { url ->
                            "The user shared this webpage and wants to discuss it. Call readAndAnalyzeWebPage with this exact URL, then summarize what the page says and wait for follow-up questions: $url"
                        }.orEmpty(),
                        backgroundContinuationAuthorized = backgroundContinuationAuthorized
                    )
                } catch (error: Exception) {
                    liveStartError = "Avvio non riuscito: ${error.localizedMessage ?: "controlla i permessi"}"
                }
            }
        } else liveStartError = "Permesso microfono negato"
    }

    val persistSelectedVoice: (LiveVoice) -> Unit = { voice ->
        val selectedIdentity = activeDigitalIdentity
        if (selectedIdentity == null) {
            selectedLiveVoice = voice
            onLiveVoiceChanged(voice.id)
            liveStartError = "Voce ${voice.label} salvata. Sarà usata alla prossima connessione."
        } else {
            profileScope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        profileStore.update(selectedIdentity.copy(voiceName = voice.id))
                    }
                }.onSuccess { updated ->
                    digitalIdentities = digitalIdentities.map { if (it.id == updated.id) updated else it }
                    identityRefreshSignal += 1
                    liveStartError = "Voce ${voice.label} salvata nel profilo ${updated.displayName}. Sarà usata dalla prossima conversazione."
                }.onFailure { error ->
                    liveStartError = "Non sono riuscita a salvare la voce: ${error.localizedMessage ?: "errore"}"
                }
            }
        }
        liveVoiceMenuExpanded = false
    }

    var pendingVoicePreview by remember { mutableStateOf<DigitalIdentity?>(null) }

    fun startIdentityVoicePreview(identity: DigitalIdentity) {
        val busyStates = listOf("in ascolto", "connessione a gemini live", "anteprima", "rinnovando", "chiusura", "non confermata")
        if (busyStates.any { liveState.contains(it, ignoreCase = true) }) {
            liveStartError = "Prima termina la conversazione o attendi la chiusura completa; poi potrai provare questa voce."
            return
        }
        val languageTag = identity.preferredLanguageTag
        val sample = if (activeDigitalIdentity == null && selectedDialect.languageTag.equals(languageTag, ignoreCase = true)) {
            selectedDialect.sample
        } else when {
            languageTag.startsWith("es", ignoreCase = true) ->
                "Hola, soy ${identity.displayName}. Esta es una breve prueba de mi voz. ¿Qué tal? Me alegra saludarte."
            languageTag.startsWith("it", ignoreCase = true) ->
                "Ciao, sono ${identity.displayName}. Questa è una breve prova della mia voce. È un piacere conoscerti."
            languageTag.startsWith("cs", ignoreCase = true) ->
                "Ahoj, jmenuji se ${identity.displayName}. Tohle je krátká ukázka mého hlasu. Těší mě."
            else -> "Hello, I'm ${identity.displayName}. This is a short sample of my voice. It's lovely to meet you."
        }
        val regionalDelivery = RegionalTtsTargetCatalog.byId(identity.regionalTtsTargetId)?.delivery
        val standardDialectInstruction = if (
            activeDigitalIdentity == null && selectedDialect.languageTag.equals(languageTag, ignoreCase = true)
        ) {
            "\n\n" + persona.regionalDialectInstruction(selectedDialect.label)
        } else ""
        val instruction = identity.toSystemInstruction() + "\n\n" + colorfulLanguageInstruction(allowColorfulLanguage) +
            (regionalDelivery?.let { "\n\nREGIONAL SPEECH DELIVERY PREFERENCE:\n$it" } ?: "") +
            standardDialectInstruction +
            "\nANTEPRIMA VOCALE: pronuncia soltanto il breve testo iniziale fornito. Usa la voce Gemini Live selezionata e le indicazioni linguistiche di questo profilo. Non avviare una conversazione, non chiedere informazioni e poi resta in silenzio."
        liveSessionIdentityName = identity.displayName
        JuanitaVoiceService.start(
            context = context,
            instruction = instruction,
            voiceName = identity.voiceName,
            identityId = identity.id,
            initialPrompt = sample,
            previewDurationMillis = 25_000L,
        )
        liveStartError = "Anteprima di ${identity.displayName}: voce nativa Gemini Live ${identity.voiceName}. Si chiuderà automaticamente."
    }

    val voicePreviewPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val identity = pendingVoicePreview
        pendingVoicePreview = null
        if (granted && identity != null) {
            startIdentityVoicePreview(identity)
        } else if (!granted) {
            liveStartError = "Per ascoltare la voce Gemini è necessario autorizzare il microfono."
        }
    }
    val previewIdentityVoice: (DigitalIdentity) -> Unit = { identity ->
        val busyStates = listOf("in ascolto", "connessione a gemini live", "anteprima", "rinnovando", "chiusura", "non confermata")
        if (busyStates.any { liveState.contains(it, ignoreCase = true) }) {
            liveStartError = "Prima termina la conversazione o attendi la chiusura completa; poi potrai provare questa voce."
        } else {
            pendingVoicePreview = identity
            if (androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
                pendingVoicePreview = null
                startIdentityVoicePreview(identity)
            } else {
                voicePreviewPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val previewSelectedLiveVoice: () -> Unit = {
        val previewIdentity = activeDigitalIdentity?.copy(voiceName = activeDigitalIdentity.voiceName)
            ?: DigitalIdentity(
                displayName = assistantName,
                presentation = if (selectedLiveVoice.gender == "MASCHILE") IdentityPresentation.MASCULINE else IdentityPresentation.FEMININE,
                origin = when (selectedLanguage.tag) {
                    "es-CO" -> CulturalOrigin(countryCode = "CO", countryName = "Colombia")
                    "es-ES" -> CulturalOrigin(countryCode = "ES", countryName = "España")
                    "cs-CZ" -> CulturalOrigin(countryCode = "CZ", countryName = "Česko")
                    else -> CulturalOrigin(countryCode = "IT", countryName = "Italia")
                },
                preferredLanguageTag = selectedLanguage.tag,
                voiceName = selectedLiveVoice.id
            )
        previewIdentityVoice(previewIdentity)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = gold,
            onPrimary = Color.Black,
            secondary = gold,
            onSecondary = Color.Black,
            background = background,
            onBackground = Color.White,
            surface = panel,
            onSurface = Color.White,
            surfaceVariant = Color(0xFF242830),
            onSurfaceVariant = Color(0xFFE1E3E8),
            outline = Color(0xFF8C929C)
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = background) {
            Column(modifier = Modifier.fillMaxSize()) {
              val mainScrollState = rememberScrollState()
              Column(
                modifier = Modifier.weight(1f).verticalScroll(mainScrollState).padding(horizontal = 22.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showFirstMeeting) {
                    Text("CONFIGURA IL TUO PERSONAGGIO", color = gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Prima di iniziare, crea Juanita o José: scegli la voce, ascoltane un campione, scrivi la biografia e definisci il carattere. Potrai modificare tutto in seguito.", color = Color(0xFFB9BBC1), fontSize = 13.sp)
                    DigitalIdentitySection(
                        panel = panel,
                        gold = gold,
                        activeIdentityId = activeDigitalIdentityId,
                        refreshSignal = identityRefreshSignal,
                        firstRunMode = true,
                        onFirstIdentityCreated = { id ->
                            syncWakePhraseForIdentity(id)
                            activeDigitalIdentityId = id
                            onActiveDigitalIdentityChanged(id)
                            onCompleteInitialSetup(id)
                            showFirstMeeting = false
                        },
                        onActiveIdentityChanged = { id ->
                            syncWakePhraseForIdentity(id)
                            activeDigitalIdentityId = id
                            onActiveDigitalIdentityChanged(id)
                        },
                        onIdentitiesChanged = { digitalIdentities = it },
                        onPreviewVoice = previewIdentityVoice
                    )
                } else {
                Text(text = assistantName.uppercase(), color = gold, fontSize = 25.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                Text("PERSONAL VOICE ASSISTANT", color = Color(0xFF9A9DA4), fontSize = 11.sp, letterSpacing = 2.sp)
                Text(deviceDateTime.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy · HH:mm:ss", Locale.getDefault())) + " · " + deviceDateTime.zone.id, color = gold, fontSize = 12.sp)
                Text("Usa il menu in basso per passare da una sezione all'altra.", color = Color(0xFF9A9DA4), fontSize = 11.sp)

                if (selectedSection == "SETTINGS") {
                var astrologyNatalConsent by remember {
                    mutableStateOf(AssistantPreferences(context).astrologyNatalDataConsent)
                }
                SettingsCard(panel, gold, "PERMESSI E ACCESSI") {
                    fun permissionState(permission: String): String =
                        if (androidx.core.content.ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED) "Autorizzato" else "Non autorizzato"
                    Text("Microfono: ${permissionState(Manifest.permission.RECORD_AUDIO)}", color = Color.White, fontSize = 12.sp)
                    Text("Posizione: ${if (permissionState(Manifest.permission.ACCESS_FINE_LOCATION) == "Autorizzato" || permissionState(Manifest.permission.ACCESS_COARSE_LOCATION) == "Autorizzato") "Autorizzata" else "Facoltativa · non autorizzata"}", color = Color.White, fontSize = 12.sp)
                    Text("Calendario: ${permissionState(Manifest.permission.READ_CALENDAR)}", color = Color.White, fontSize = 12.sp)
                    Text("Fotocamera: ${permissionState(Manifest.permission.CAMERA)}", color = Color.White, fontSize = 12.sp)
                    Text("Notifiche: ${if (android.os.Build.VERSION.SDK_INT < 33 || permissionState(Manifest.permission.POST_NOTIFICATIONS) == "Autorizzato") "Autorizzate" else "Non autorizzate"}", color = Color.White, fontSize = 12.sp)
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        Text("Orari esatti: ${if (context.getSystemService(android.app.AlarmManager::class.java).canScheduleExactAlarms()) "Autorizzati" else "Da autorizzare"}", color = Color.White, fontSize = 12.sp)
                    }
                    if (android.os.Build.VERSION.SDK_INT >= 34) {
                        Text("Sveglia a schermo intero: ${if (context.getSystemService(android.app.NotificationManager::class.java).canUseFullScreenIntent()) "Autorizzata" else "Da autorizzare"}", color = Color.White, fontSize = 12.sp)
                    }
                    Button(onClick = { showPermissionOnboarding = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
                    ) { Text("Rivedi guida permessi") }
                    Button(onClick = {
                        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = android.net.Uri.parse("package:${context.packageName}")
                        }
                        runCatching { context.startActivity(intent) }
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
                    ) { Text("Apri impostazioni permessi") }
                    Text("Puoi revocare o modificare gli accessi in qualsiasi momento. Le funzioni facoltative non bloccano il resto dell'app.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp)
                }
                SettingsCard(panel, gold, "LINGUAGGIO COLORITO") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Consenti espressioni colloquiali e imprecazioni leggere", color = Color.White, fontSize = 13.sp)
                            Text(
                                if (allowColorfulLanguage)
                                    "Attivo per Juanita e José: possono usare con naturalezza e regolarità intercalari ed espressioni tipiche della lingua e del dialetto correnti, anche nelle chiacchiere e nelle battute, senza inserirle meccanicamente."
                                else
                                    "Disattivato: linguaggio pulito. La preferenza vale per tutti i personaggi e resta salvata sul dispositivo.",
                                color = Color(0xFF9A9DA4), fontSize = 11.sp
                            )
                        }
                        Switch(checked = allowColorfulLanguage, onCheckedChange = { enabled ->
                            AssistantPreferences(context).allowColorfulLanguage = enabled
                            allowColorfulLanguage = enabled
                            status = if (enabled) "Espressioni colloquiali abilitate" else "Linguaggio pulito attivato"
                        })
                    }
                    Text(
                        "È un permesso, non un obbligo di imprecare. Le espressioni devono essere appropriate alla lingua e alla variante attive; sono sempre esclusi insulti mirati, slur, minacce e linguaggio discriminatorio. In situazioni delicate o professionali resta un tono rispettoso.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp
                    )
                }
                SettingsCard(panel, gold, "PRIVACY ASTROLOGICA") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Consenti uso permanente dei dati astrologici", color = Color.White, fontSize = 13.sp)
                            Text(
                                if (astrologyNatalConsent)
                                    "Attivo: data, ora e luogo di nascita salvati potranno essere inviati a CosmyDay quando chiedi un tema natale, senza chiederti ogni volta un nuovo consenso."
                                else
                                    "Disattivato: prima di inviare data, ora e luogo di nascita a CosmyDay, Juanita dovrà chiederti il consenso per quella richiesta.",
                                color = Color(0xFF9A9DA4), fontSize = 11.sp
                            )
                        }
                        Switch(checked = astrologyNatalConsent, onCheckedChange = { enabled ->
                            AssistantPreferences(context).astrologyNatalDataConsent = enabled
                            astrologyNatalConsent = enabled
                            status = if (enabled) "Consenso astrologico permanente attivato" else "Consenso astrologico permanente revocato"
                        })
                    }
                    Text(
                        "Il consenso riguarda soltanto l'invio dei dati di nascita al servizio esterno CosmyDay per il calcolo del tema natale. Non modifica né cancella i dati già salvati nel profilo cifrato. Puoi revocarlo qui in qualsiasi momento; la revoca blocca le nuove richieste.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp
                    )
                }
                SettingsCard(panel, gold, "IDENTITÀ E ATTIVAZIONE") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Identità dell'assistente", color = Color.White)
                            Text(
                                if (assistantGender == "MASCHILE") "José · maschile" else "Juanita · femminile",
                                color = Color(0xFF9A9DA4), fontSize = 12.sp
                            )
                        }
                        TextButton(onClick = { assistantGenderMenuExpanded = true }) {
                            Text("Cambia", color = gold)
                        }
                        DropdownMenu(
                            expanded = assistantGenderMenuExpanded,
                            onDismissRequest = { assistantGenderMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Juanita · femminile") },
                                onClick = { applyAssistantIdentity("FEMMINILE"); assistantGenderMenuExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("José · maschile") },
                                onClick = { applyAssistantIdentity("MASCHILE"); assistantGenderMenuExpanded = false }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = assistantName,
                        onValueChange = {
                            assistantName = it
                            persona = persona.copy(name = it)
                            onNameChanged(it)
                        },
                        label = { Text("Nome dell'assistente") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = wakePhrase,
                        onValueChange = {
                            if (JuanitaVoiceService.wakeWordEnabled.value) {
                                JuanitaVoiceService.disableWakeWord(context)
                            }
                            wakePhrase = it
                            onWakePhraseChanged(it)
                        },
                        label = { Text("Frase di attivazione") },
                        supportingText = { Text("Frasi verificate: «Hola Juanita» e «Hola José», in base all'identità selezionata. Prima installazione: circa 14,5 MB.") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Attivazione vocale offline", color = Color.White)
                            Text(
                                if (wakeWordListeningEnabled) "Microfono in ascolto locale" else "Disattivata · nessun ascolto in standby",
                                color = Color(0xFF9A9DA4), fontSize = 12.sp
                            )
                        }
                        Switch(
                            checked = wakeWordListeningEnabled,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    JuanitaVoiceService.disableWakeWord(context)
                                } else if (!ai.juanita.app.presence.WakeWordPhraseCatalog.isSupported(wakePhrase)) {
                                    status = "Usa una delle frasi supportate: «Hola Juanita» oppure «Hola José»."
                                } else if (
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                    android.content.pm.PackageManager.PERMISSION_GRANTED
                                ) {
                                    startOfflineWakeWord()
                                } else {
                                    wakeWordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        )
                    }
                    Text(
                        wakeWordStatus,
                        color = if (wakeWordListeningEnabled) gold else Color(0xFF9A9DA4),
                        fontSize = 12.sp
                    )
                    Text(
                        "Quando è attiva, Sherpa ascolta offline. Dopo il rilevamento rilascia il microfono e avvia Gemini Live. Disattivala qui o con Termina.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp
                    )
                }

                DigitalIdentitySection(
                    panel = panel,
                    gold = gold,
                    activeIdentityId = activeDigitalIdentityId,
                    refreshSignal = identityRefreshSignal,
                    onActiveIdentityChanged = { id ->
                        syncWakePhraseForIdentity(id)
                        val previousId = activeDigitalIdentityId
                        val voiceMayBeRunning = listOf(
                            "in ascolto", "connessione", "rinnovando", "anteprima",
                            "chiusura sessione", "chiusura audio non confermata"
                        ).any { liveState.contains(it, ignoreCase = true) }
                        if (id != previousId && voiceMayBeRunning) {
                            // A Live session keeps the persona/system prompt it was created with.
                            // Stop it immediately when the selected identity changes; the next
                            // explicit Parla action will start a fresh session with the new profile.
                            JuanitaVoiceService.stop(context)
                            liveStartError = "Personaggio cambiato: sto chiudendo la vecchia sessione Gemini Live. Quando premi Parla si aprirà una nuova connessione con lingua, accento e voce del profilo selezionato."
                        }
                        activeDigitalIdentityId = id
                        onActiveDigitalIdentityChanged(id)
                    },
                    onIdentitiesChanged = { digitalIdentities = it },
                    onPreviewVoice = previewIdentityVoice
                )

                RegionalVoiceLabSection(
                    panel = panel,
                    gold = gold,
                    profiles = digitalIdentities,
                    activeProfileId = activeDigitalIdentityId,
                    onSaveVoice = { identityId, voiceName, targetId ->
                        val updated = withContext(Dispatchers.IO) {
                            val existing = profileStore.get(identityId)
                                ?: error("Il personaggio selezionato non esiste più.")
                            profileStore.update(existing.copy(
                                regionalTtsVoiceName = voiceName,
                                regionalTtsTargetId = targetId
                            ))
                        }
                        digitalIdentities = digitalIdentities.map { if (it.id == updated.id) updated else it }
                        identityRefreshSignal += 1
                        updated
                    }
                )

                SettingsCard(panel, gold, if (activeDigitalIdentity == null) "CARATTERE E PERSONALITÀ · STANDARD" else "CARATTERE DI ${activeDigitalIdentity?.displayName ?: "profilo"}") {
                    if (activeDigitalIdentity == null) {
                        Text("Questi cursori configurano l'assistente standard. Ogni personaggio salvato ha percentuali indipendenti nel proprio editor.", color = Color(0xFF9A9DA4), fontSize = 12.sp)
                        TraitSlider("Ironia", persona.irony) { persona = persona.copy(irony = it); onPersonaChanged(persona) }
                        TraitSlider("Dolcezza", persona.sweetness) { persona = persona.copy(sweetness = it); onPersonaChanged(persona) }
                        TraitSlider("Sensualità", persona.sensuality) { persona = persona.copy(sensuality = it); onPersonaChanged(persona) }
                        TraitSlider("Serietà", persona.seriousness) { persona = persona.copy(seriousness = it); onPersonaChanged(persona) }
                        TraitSlider("Simpatia", persona.friendliness) { persona = persona.copy(friendliness = it); onPersonaChanged(persona) }
                        TraitSlider("Intelligenza e curiosità", persona.curiosity) { persona = persona.copy(curiosity = it); onPersonaChanged(persona) }
                        TraitSlider("Espressività", persona.expressiveness) { persona = persona.copy(expressiveness = it); onPersonaChanged(persona) }
                        TraitSlider("Formalità", persona.formality) { persona = persona.copy(formality = it); onPersonaChanged(persona) }
                        TraitSlider("Empatia", persona.empathy) { persona = persona.copy(empathy = it); onPersonaChanged(persona) }
                    } else {
                        Text("Le percentuali di questo personaggio si modificano aprendo il suo profilo e premendo Modifica. Il salvataggio è indipendente per ogni Juanita e José.", color = Color(0xFFB9BBC1), fontSize = 12.sp)
                    }
                }

                SettingsCard(panel, gold, if (activeDigitalIdentity == null) "LINGUA DELLA VOCE · STANDARD" else "LINGUA DI ${activeDigitalIdentity?.displayName ?: "profilo"}") {
                    if (activeDigitalIdentity == null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(selectedLanguage.label, color = Color.White, modifier = Modifier.weight(1f))
                            TextButton(onClick = { languageMenuExpanded = true }) { Text("Cambia", color = gold) }
                            DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                                voiceLanguages.forEach { language ->
                                    DropdownMenuItem(text = { Text(language.label) }, onClick = {
                                        selectedLanguage = language
                                        onLanguageSelected(language.tag)
                                        languageMenuExpanded = false
                                        status = "Lingua ${language.label} salvata"
                                    })
                                }
                            }
                        }
                    } else {
                        Text("Lingua principale: ${activeDigitalIdentity?.preferredLanguageTag.orEmpty()}. Altre lingue: ${activeDigitalIdentity?.languages?.joinToString(", ")?.ifBlank { "non specificate" } ?: "non specificate"}. Per modificarle, usa Modifica nel profilo.", color = Color(0xFFB9BBC1), fontSize = 12.sp)
                    }
                }

                if (activeDigitalIdentity == null) {
                    SettingsCard(panel, gold, "ACCENTO E VARIANTE REGIONALE") {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(selectedDialect.label, color = Color.White, modifier = Modifier.weight(1f))
                                            TextButton(onClick = { dialectMenuExpanded = true }) { Text("Scegli", color = gold) }
                                            DropdownMenu(expanded = dialectMenuExpanded, onDismissRequest = { dialectMenuExpanded = false }) {
                                                dialects.forEach { dialect ->
                                                    DropdownMenuItem(text = { Text(dialect.label) }, onClick = {
                                                        selectedDialect = dialect
                                                        val language = voiceLanguages.firstOrNull { it.tag == dialect.languageTag } ?: selectedLanguage
                                                        selectedLanguage = language
                                                        onLanguageSelected(language.tag)
                                                        onDialectSelected(dialect.id, dialect.languageTag)
                                                        dialectMenuExpanded = false
                                                        status = "Profilo ${dialect.label} selezionato"
                                                    })
                                                }
                                            }
                                        }
                                        Text(selectedDialect.note, color = Color(0xFF9A9DA4), fontSize = 12.sp)
                                        Text("Esempio: ${selectedDialect.sample}", color = Color.White, fontSize = 14.sp)
                                        Text(
                                            "Puoi ascoltare la voce Gemini Live selezionata nella scheda qui sotto, senza usare una voce TTS diversa.",
                                            color = Color(0xFF9A9DA4),
                                            fontSize = 12.sp
                                        )
                                    }
                    

                }

                SettingsCard(panel, gold, if (activeDigitalIdentity == null) "VOCE DI $assistantName · GEMINI LIVE" else "VOCE DI ${activeDigitalIdentity?.displayName ?: "profilo"}") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeDigitalIdentity?.voiceName ?: selectedLiveVoice.label, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(liveVoices.firstOrNull { it.id == (activeDigitalIdentity?.voiceName ?: selectedLiveVoice.id) }?.quality ?: "Voce Gemini Live", color = Color(0xFF9A9DA4), fontSize = 12.sp)
                        }
                        TextButton(onClick = { liveVoiceMenuExpanded = true }) { Text("Cambia voce", color = gold) }
                        DropdownMenu(expanded = liveVoiceMenuExpanded, onDismissRequest = { liveVoiceMenuExpanded = false }) {
                            Text(
                                if (activeDigitalIdentity == null) "VOCI FEMMINILI" else "VOCI DISPONIBILI PER ${activeDigitalIdentity.displayName}",
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                color = gold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            liveVoices.filter { voice -> if (activeDigitalIdentity == null) voice.gender == "FEMMINILE" else voice.id in ai.juanita.app.identity.DigitalIdentityVoiceCatalog.forPresentation(activeDigitalIdentity.presentation) }.forEach { voice ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(voice.label)
                                            Text(voice.quality, fontSize = 11.sp, color = Color(0xFF777B83))
                                        }
                                    },
                                    onClick = { persistSelectedVoice(voice) }
                                )
                            }
                            if (activeDigitalIdentity == null) {
                                Text(
                                    "VOCI MASCHILI",
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    color = gold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                liveVoices.filter { it.gender == "MASCHILE" }.forEach { voice ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(voice.label)
                                                Text(voice.quality, fontSize = 11.sp, color = Color(0xFF777B83))
                                            }
                                        },
                                        onClick = { persistSelectedVoice(voice) }
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = previewSelectedLiveVoice,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color.Black)
                    ) { Text("▶  Prova questa voce") }
                    if (activeDigitalIdentity != null) Text("Questa voce appartiene a ${activeDigitalIdentity.displayName}. Puoi cambiarla qui oppure nell’editor del personaggio; il salvataggio aggiorna soltanto questo profilo.", color = Color(0xFF9A9DA4), fontSize = 11.sp)
                    Text("La prova usa Gemini Live con la voce e la lingua selezionate, richiede il permesso microfono e si chiude automaticamente dopo il campione.", color = Color(0xFF9A9DA4), fontSize = 11.sp)
                    Text(liveStartError ?: liveState, color = Color(0xFF9A9DA4), fontSize = 11.sp)
                    Text("La scelta viene salvata sul telefono. Per applicarla alle conversazioni, termina e riavvia la sessione vocale.", color = Color(0xFF9A9DA4), fontSize = 11.sp)
                }

                }

                if (selectedSection == "HOME") {
                SettingsCard(panel, gold, "CONVERSAZIONE VOCALE LIVE") {
                    Text("Motore Gemini Live · ${GeminiLiveAssistant.MODEL_NAME}", color = Color(0xFF9A9DA4), fontSize = 12.sp)
                    Text(
                        if (voiceSessionLabelVisible) "PERSONAGGIO DELLA SESSIONE: $liveSessionIdentityName"
                        else "PROSSIMO PERSONAGGIO: ${activeDigitalIdentity?.displayName ?: assistantName}",
                        color = gold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(liveStartError ?: liveState, color = Color.White, fontSize = 14.sp)
                    SettingsCard(panel, gold, "CONTINUAZIONE IN BACKGROUND") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Consenti a Juanita di continuare con lo schermo spento", color = Color.White, fontSize = 13.sp)
                                Text(
                                    "Disattivato per impostazione predefinita. Se lo abiliti, la sessione avviata da te può continuare tramite il servizio Android e la notifica permanente. Senza consenso, quando lasci l'app il microfono viene chiuso.",
                                    color = Color(0xFF9A9DA4), fontSize = 11.sp
                                )
                            }
                            Switch(
                                checked = backgroundContinuationAuthorized,
                                onCheckedChange = { enabled ->
                                    backgroundContinuationAuthorized = enabled
                                    presencePreferences.edit()
                                        .putBoolean("background_continuation_authorized", enabled)
                                        .apply()
                                    context.startService(
                                        Intent(context, JuanitaVoiceService::class.java)
                                            .setAction(JuanitaVoiceService.ACTION_UPDATE_BACKGROUND_CONSENT)
                                            .putExtra(JuanitaVoiceService.EXTRA_BACKGROUND_CONTINUATION_AUTHORIZED, enabled)
                                    )
                                }
                            )
                        }
                    }
                    Text(locationStatus, color = Color(0xFF9A9DA4), fontSize = 11.sp)
                    Text("La posizione viene letta soltanto quando serve, con il tuo permesso; nessun tracciamento in background.", color = Color(0xFF777D87), fontSize = 11.sp)
                    Button(
                        onClick = {
                            val fineGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            val coarseGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            if (fineGranted || coarseGranted) {
                                locationStatus = "Posizione autorizzata · nuova lettura in corso"
                                uiScope.launch {
                                    val result = runCatching { readDeviceLocationContext(context) }
                                    locationContext = result.getOrNull().orEmpty()
                                    locationStatus = when {
                                        result.isFailure -> "Errore GPS: ${result.exceptionOrNull()?.javaClass?.simpleName ?: "lettura non riuscita"}"
                                        locationContext.isBlank() -> "Permesso attivo · nessuna posizione recente; controlla GPS e precisione della posizione"
                                        else -> "Posizione aggiornata per Juanita"
                                    }
                                }
                            } else {
                                locationPermissionLauncher.launch(arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ))
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
                    ) { Text("Autorizza / riprova posizione") }
                    Button(
                        onClick = { livePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null)
                        Text("  Avvia conversazione")
                    }
                    Button(
                        onClick = {
                            liveStartError = null
                            JuanitaVoiceService.stop(context)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
                    ) { Text("Termina conversazione") }

                    Button(
                        onClick = { callScreenVisible = true },
                        enabled = liveState.contains("in ascolto", ignoreCase = true),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color.Black)
                    ) { Text("Apri Espressioni Live") }
                    Text(
                        "Mostra il volto animato del personaggio durante la conversazione. La schermata può essere chiusa senza interrompere la voce; la fotocamera non viene attivata.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp
                    )
                    Text("La conversazione continua con schermo spento tramite un servizio Android visibile nella notifica. Il microfono si attiva solo dopo il tuo consenso e quando premi Avvia. Audio in streaming verso Gemini; non viene archiviato nell'app.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp)
                    Button(
                        onClick = { showExitConfirmation = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
                    ) { Text("Esci e chiudi completamente") }
                }
                // Restore the camera vision panel in Home. The camera remains off until
                // the user explicitly grants permission and taps "Attiva videocamera".
                CameraVisionSection(
                    panel = panel,
                    gold = gold,
                    voiceConnected = liveState.contains("in ascolto", ignoreCase = true),
                    visionStatus = visionState,
                    onVideoFrame = { frame -> if (cameraServiceBinder != null) cameraServiceBinder?.sendVideoFrame(frame) else frame.recycle() },
                    onSaveVisualReference = { bitmap, name, category, description, contextText, relationships ->
                        onSaveVisualReference(
                            bitmap, name, category, description, contextText, relationships,
                            activeDigitalIdentity?.effectiveMemoryScopeId ?: "shared"
                        )
                    },
                    onFindVisualMatches = { bitmap ->
                        onFindVisualMatches(bitmap, activeDigitalIdentity?.effectiveMemoryScopeId ?: "shared")
                    }
                )
                WebLinksSection(
                    panel = panel,
                    accent = gold,
                    voiceConnected = liveState.contains("in ascolto", ignoreCase = true),
                    onSubmitWebLinks = { urls -> cameraServiceBinder?.submitWebPageUrls(urls) == true }
                )
                if (visualSearchResult == null && visualSearchStatus.isNotBlank()) {
                    Text(visualSearchStatus, color = Color(0xFFB9BBC1), fontSize = 12.sp)
                }
                if (visualSearchResult != null) {
                    TextButton(onClick = { showVisualSearchDialog = true }) {
                        Text("Rivedi l'ultima immagine trovata", color = gold)
                    }
                }
                }

                if (selectedSection == "MEMORY") {
                if (memoryLoadError != null) {
                    SettingsCard(panel, gold, "ARCHIVIO CIFRATO NON DISPONIBILE") {
                        Text(
                            "Non sono riuscita a leggere alcuni dati cifrati. Non ho cancellato né sostituito i file. Non disinstallare l'app e non cancellare i dati: serve prima una procedura di recupero.",
                            color = Color(0xFFFFCC80), fontSize = 12.sp
                        )
                        Text(memoryLoadError.orEmpty(), color = Color(0xFF9A9DA4), fontSize = 11.sp)
                    }
                }
                PersonalProfileSection(panel = panel, gold = gold)
                VisualMemorySection(
                    panel = panel,
                    accent = gold,
                    memoryScopeId = activeDigitalIdentity?.effectiveMemoryScopeId ?: "shared",
                    onLoadReferences = onLoadVisualReferences,
                    onLoadImage = onLoadVisualImage,
                    onDeleteReference = onDeleteVisualReference
                )
                MemoryPrivacySection(
                    panel = panel,
                    gold = gold,
                    initialArchiveEnabled = archiveEnabled,
                    initialAutoMemoryEnabled = initialAutoMemoryEnabled,
                    memoryStatus = memoryState,
                    onAutoMemoryEnabledChanged = onAutoMemoryEnabledChanged,
                    onRefreshMemories = onRefreshMemories,
                    initialMemories = memories,
                    initialArchivedConversations = initialArchivedConversations,
                    initialRetentionDays = initialRetentionDays,
                    onArchiveEnabledChanged = { enabled ->
                        archiveEnabled = enabled
                        onArchiveEnabledChanged(enabled)
                        status = if (enabled) "Consenso archivio conversazioni attivato" else "Archivio conversazioni in pausa"
                    },
                    onSaveMemory = { text -> onSaveMemory(text) },
                    onDeleteMemory = onDeleteMemory,
                    onDeleteMemories = onDeleteMemories,
                    onUpdateMemory = onUpdateMemory,
                    onConfirmMemory = onConfirmMemory,
                     onClearMemories = onClearMemories,
                    onResetMemoryAndArchive = onResetMemoryAndArchive,
                    onFactoryReset = onFactoryReset,
                    onDeleteConversation = onDeleteConversation,
                    onDeleteArchiveRange = onDeleteArchiveRange,
                    onListConversationTurns = onListConversationTurns,
                    onDeleteConversationRange = onDeleteConversationRange,
                    onRefreshArchive = onRefreshArchive,
                    onClearArchive = onClearArchive,
                    onRetentionChanged = onRetentionChanged,
                     onSearchArchive = onSearchArchive
                )

                }

                if (selectedSection == "ALARM") {
                    SettingsCard(panel, gold, "SVEGLIA") {
                        AlarmSection(panel = panel, gold = gold, assistantName = assistantName)
                    }
                }

                if (selectedSection == "MORE") {
                DeviceDiagnosticsSection(
                    panel = panel,
                    gold = gold,
                    liveState = liveState,
                    wakeWordEnabled = wakeWordListeningEnabled,
                    wakeWordStatus = wakeWordStatus,
                    serviceBound = cameraServiceBinder != null,
                    serviceLifecycle = cameraServiceBinder?.diagnosticLifecycleState() ?: "NON COLLEGATO",
                    wakeLockHeld = cameraServiceBinder?.isCpuWakeLockHeld() ?: false,
                    liveSessionDurationMillis = { cameraServiceBinder?.diagnosticSessionDurationMillis() ?: 0L }
                )
                SettingsCard(panel, gold, "RAPPORTO DIAGNOSTICO COMPLETO") {
                    Text(
                        "Crea su richiesta un unico file TXT con versione app, dispositivo, istantanea energia/audio e registro eventi vocali. Nessun monitoraggio aggiuntivo, nessun cloud e nessun contenuto delle conversazioni.",
                        color = Color(0xFF9A9DA4), fontSize = 12.sp
                    )
                    Button(
                        onClick = {
                            runCatching {
                                val diagnosticText = DiagnosticReportBuilder.build(
                                    context = context,
                                    liveState = liveState,
                                    wakeWordEnabled = wakeWordListeningEnabled,
                                    wakeWordStatus = wakeWordStatus,
                                    serviceBound = cameraServiceBinder != null,
                                    serviceLifecycle = cameraServiceBinder?.diagnosticLifecycleState() ?: "NON COLLEGATO",
                                    wakeLockHeld = cameraServiceBinder?.isCpuWakeLockHeld() ?: false,
                                    liveSessionDurationMillis = cameraServiceBinder?.diagnosticSessionDurationMillis() ?: 0L
                                )
                                val exportDirectory = File(context.cacheDir, "diagnostics").apply { mkdirs() }
                                val exportFile = File(exportDirectory, "juanita-diagnostic-report.txt")
                                exportFile.writeText(diagnosticText)
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    "${context.packageName}.diagnostics",
                                    exportFile
                                )
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Juanita AI - Rapporto diagnostico completo")
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Condividi rapporto diagnostico"))
                            }.onFailure {
                                Toast.makeText(context, "Esportazione rapporto non riuscita: ${it.javaClass.simpleName}", Toast.LENGTH_LONG).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color.Black)
                    ) {
                        Text("Genera e condividi rapporto (.txt)")
                    }
                }
                if (BuildConfig.DEBUG) AppCheckDebugPanel()

                ImprovementLabSection(
                    panel = panel,
                    gold = gold,
                    initialReports = improvementReports,
                    onRefresh = { onRefreshImprovementReports().also { improvementReports = it } },
                    onSave = { title, type, area, observed, evidence, expected, acceptance ->
                        onSaveImprovementReport(title, type, area, observed, evidence, expected, acceptance).also {
                            improvementReports = listOf(it) + improvementReports
                        }
                    },
                    onDelete = { ids ->
                        onDeleteImprovementReports(ids)
                        improvementReports = improvementReports.filterNot { it.id in ids }
                    }
                )

                SettingsCard(panel, gold, "STATO DEL PROGETTO") {
                    Text(status, color = Color(0xFFB9BBC1), fontSize = 13.sp)
                    Text("Gemini Live e la wake word offline sono integrati nel candidato cumulativo. La wake word e il percorso audio richiedono ancora verifica fisica su Note10+ e S22 Ultra (falsi positivi, background, handoff microfono, batteria e termica). Lo stato di build e test può cambiare: verifica la GitHub Actions sull'HEAD esatto della PR #58; questo pannello non certifica una build. La TTS cloud separata resta sospesa.",
                        color = Color(0xFF9A9DA4), fontSize = 12.sp)
                }
                Text("Juanita AI • Versione ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                    color = Color(0xFF686C74), fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
                }

                if (!showFirstMeeting && callScreenVisible) {
                    LiveExpressionScreen(
                        characterName = if (voiceSessionLabelVisible) liveSessionIdentityName else activeDigitalIdentity?.displayName ?: assistantName,
                        isMasculine = activeDigitalIdentity?.presentation == IdentityPresentation.MASCULINE ||
                            (activeDigitalIdentity == null && assistantGender == "MASCHILE"),
                        connectionStatus = liveState,
                        voiceConnected = liveState.contains("in ascolto", ignoreCase = true),
                        expressionHint = liveExpressionHint,
                        assistantSpeaking = liveAssistantSpeaking,
                        cameraPanel = panel,
                        cameraAccent = gold,
                        visionStatus = visionState,
                        onVideoFrame = { frame -> cameraServiceBinder?.sendVideoFrame(frame) },
                        onSaveVisualReference = { bitmap, name, category, description, contextText, relationships ->
                            onSaveVisualReference(bitmap, name, category, description, contextText, relationships,
                                activeDigitalIdentity?.effectiveMemoryScopeId ?: "shared")
                        },
                        onFindVisualMatches = { bitmap ->
                            onFindVisualMatches(bitmap, activeDigitalIdentity?.effectiveMemoryScopeId ?: "shared")
                        },
                        onDismiss = { callScreenVisible = false },
                        onEndCall = {
                            JuanitaVoiceService.stop(context)
                            callScreenVisible = false
                        }
                    )
                }
                }
              }
              if (showVisualSearchDialog) {
                  visualSearchResult?.let { result ->
                      VisualSearchResultDialog(
                          result = result,
                          accent = gold,
                          onDismiss = { showVisualSearchDialog = false }
                      )
                  }
              }
              if (!showFirstMeeting && showPermissionOnboarding) {
                  PermissionOnboarding {
                      context.getSharedPreferences("juanita_permission_state", android.content.Context.MODE_PRIVATE)
                          .edit().putBoolean("onboarding_completed", true).apply()
                      showPermissionOnboarding = false
                  }
              }
              if (!showFirstMeeting && showExitConfirmation) {
                  AlertDialog(
                      onDismissRequest = { if (!exitInProgress) showExitConfirmation = false },
                      title = { Text(if (exitInProgress) "Chiusura in corso…" else "Uscire da Juanita AI?") },
                      text = {
                          Text(
                              if (exitInProgress) "Sto attendendo la conferma del servizio vocale. Non chiuderò la schermata finché il microfono non risulterà disattivato."
                              else "La conversazione vocale verrà interrotta e il servizio dovrà confermare la chiusura. Le sveglie programmate e i dati salvati resteranno intatti."
                          )
                      },
                      confirmButton = {
                          TextButton(onClick = { performSafeExit() }, enabled = !exitInProgress) {
                              Text(if (exitInProgress) "Attendi…" else "Esci e chiudi", color = Color(0xFFFF8A80))
                          }
                      },
                      dismissButton = {
                          if (!exitInProgress) {
                              TextButton(onClick = { showExitConfirmation = false }) { Text("Annulla", color = gold) }
                          }
                      },
                      containerColor = panel,
                      titleContentColor = Color.White,
                      textContentColor = Color(0xFFB9BBC1)
                  )
              }
              if (!showFirstMeeting) NavigationBar(containerColor = panel, contentColor = gold) {
                  listOf("HOME" to "Home", "ALARM" to "Sveglia", "SETTINGS" to "Settaggi", "MEMORY" to "Memoria", "MORE" to "Altro").forEach { (key, label) ->
                      NavigationBarItem(
                          selected = selectedSection == key,
                          onClick = { selectedSection = key },
                          icon = { Text(when (key) { "HOME" -> "🏠"; "SETTINGS" -> "⚙️"; "MEMORY" -> "🧠"; "ALARM" -> "⏰"; else -> "⋯" }, fontSize = 16.sp) },
                          label = {
                              Text(
                                  label,
                                  fontSize = 9.sp,
                                  maxLines = 1,
                                  softWrap = false
                              )
                          }
                      )
                  }
              }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    panel: Color,
    gold: Color,
    title: String,
    content: @Composable () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = panel),
        shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun TraitSlider(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White, modifier = Modifier.weight(1f), fontSize = 13.sp)
            Text("${(value * 100).toInt()}%", color = Color(0xFFE4BD69), fontSize = 12.sp)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = 0f..1f)
    }
}
