package ai.juanita.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Divider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.juanita.app.memory.EncryptedMemoryStore
import ai.juanita.app.memory.MemoryItem
import java.text.DateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
internal fun MemoryPrivacySection(
    panel: Color,
    gold: Color,
    initialArchiveEnabled: Boolean,
    initialAutoMemoryEnabled: Boolean,
    memoryStatus: String,
    initialMemories: List<MemoryItem>,
    initialArchivedConversations: List<EncryptedMemoryStore.ArchivedConversation>,
    initialRetentionDays: Int,
    onArchiveEnabledChanged: (Boolean) -> Unit,
    onAutoMemoryEnabledChanged: (Boolean) -> Unit,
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
    onClearArchive: () -> Unit,
    onRetentionChanged: (Int) -> Unit,
    onRefreshMemories: () -> List<MemoryItem>,
    onSearchArchive: (String) -> List<EncryptedMemoryStore.ArchivedSearchHit>
) {
    var archiveEnabled by remember { mutableStateOf(initialArchiveEnabled) }
    var autoMemoryEnabled by remember { mutableStateOf(initialAutoMemoryEnabled) }
    var memories by remember { mutableStateOf(initialMemories) }
    var conversations by remember { mutableStateOf(initialArchivedConversations) }
    var retentionDays by remember { mutableStateOf(initialRetentionDays) }
    var memoryDraft by remember { mutableStateOf("") }
    var memorySaving by remember { mutableStateOf(false) }
    var storageError by remember { mutableStateOf<String?>(null) }
    var retentionMenu by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf<String?>(null) }
    var editingMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var editText by remember { mutableStateOf("") }
    var archiveRangeStart by remember { mutableStateOf("") }
    var archiveRangeEnd by remember { mutableStateOf("") }
    var selectedMemoryIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var memoryPage by remember { mutableStateOf(0) }
    var archiveSearchQuery by remember { mutableStateOf("") }
    var archiveSearchResults by remember { mutableStateOf<List<EncryptedMemoryStore.ArchivedSearchHit>>(emptyList()) }
    var archiveSearchPerformed by remember { mutableStateOf(false) }
    var archiveSearchLoading by remember { mutableStateOf(false) }
    var archiveSearchError by remember { mutableStateOf<String?>(null) }
    val ioScope = rememberCoroutineScope()
    // Refresh once when the Memory tab is opened, never on every streaming status update.
    LaunchedEffect(Unit) {
        runCatching { withContext(Dispatchers.IO) { onRefreshMemories() } }
            .onSuccess { memories = it; storageError = null }
            .onFailure { failure ->
                storageError = "Lettura ricordi non riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
            }
    }
    val rangeStartDate = runCatching { LocalDate.parse(archiveRangeStart.trim()) }.getOrNull()
    val rangeEndDate = runCatching { LocalDate.parse(archiveRangeEnd.trim()) }.getOrNull()
    val validArchiveRange = rangeStartDate != null && rangeEndDate != null && !rangeEndDate.isBefore(rangeStartDate)
    val retentionLabel = when (retentionDays) {
        7 -> "7 giorni"
        30 -> "30 giorni"
        90 -> "90 giorni"
        else -> "Mai (cancellazione manuale)"
    }
    val memoryPageSize = 25
    val memoryPageCount = ((memories.size + memoryPageSize - 1) / memoryPageSize).coerceAtLeast(1)
    val safeMemoryPage = memoryPage.coerceIn(0, memoryPageCount - 1)
    val visibleMemories = memories.drop(safeMemoryPage * memoryPageSize).take(memoryPageSize)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = panel),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Text("MEMORIA E PRIVACY", color = gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("I dati sono conservati in forma cifrata sul telefono. Puoi modificarli o cancellarli quando vuoi.",
                color = Color(0xFF9A9DA4), fontSize = 12.sp)

            // Keep destructive reset actions at the top, not below potentially long memory lists.
            Text("RIPRISTINO E CANCELLAZIONE", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Scegli con precisione cosa azzerare. Ogni operazione richiede una seconda conferma.",
                color = Color(0xFF9A9DA4), fontSize = 11.sp)
            OutlinedButton(
                onClick = { confirmAction = "memory_archive_reset" },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE6A0A0))
            ) { Text("CANCELLA MEMORIA E CONVERSAZIONI", color = Color(0xFFFF8A80), fontSize = 11.sp) }
            Text("Elimina ricordi, archivio completo, memoria temporanea e indici. Mantiene personaggi, voci e impostazioni.",
                color = Color(0xFF9A9DA4), fontSize = 10.sp)
            OutlinedButton(
                onClick = { confirmAction = "factory_reset_keep" },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE6A0A0))
            ) { Text("RESET COMPLETO · CONSERVA I PERSONAGGI", color = Color(0xFFFF8A80), fontSize = 11.sp) }
            OutlinedButton(
                onClick = { confirmAction = "factory_reset_all" },
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFFF6B6B))
            ) { Text("RESET DI FABBRICA · ELIMINA TUTTO", color = Color(0xFFFF8A80), fontSize = 11.sp) }
            Text("Il reset completo cancella anche profilo personale, sveglie e impostazioni. Il reset di fabbrica elimina inoltre tutti i personaggi e gli avatar.",
                color = Color(0xFF9A9DA4), fontSize = 10.sp)
            storageError?.let { Text(it, color = Color(0xFFFFCC80), fontSize = 11.sp) }

            Divider(color = Color(0xFF343941))
            Text("MEMORIA AUTOMATICA", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = autoMemoryEnabled, onCheckedChange = { enabled ->
                    ioScope.launch {
                        runCatching { withContext(Dispatchers.IO) { onAutoMemoryEnabledChanged(enabled) } }
                            .onSuccess { autoMemoryEnabled = enabled; storageError = null }
                            .onFailure { failure ->
                                storageError = "Modifica della memoria automatica non riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                            }
                    }
                })
                Column(modifier = Modifier.weight(1f)) {
                    Text("Ricorda automaticamente le informazioni importanti", color = Color.White, fontSize = 13.sp)
                    Text(if (autoMemoryEnabled) "Attiva: analizza brevi blocchi di testo delle conversazioni per estrarre ricordi utili." else "In pausa: nessun nuovo ricordo automatico verrà creato.",
                        color = Color(0xFF9A9DA4), fontSize = 11.sp)
                }
            }
            Text(if (autoMemoryEnabled) memoryStatus else "Memoria automatica in pausa.",
                color = if (autoMemoryEnabled) gold else Color(0xFF9A9DA4), fontSize = 11.sp)
            Text("MODALITÀ SAFE: questa funzione è disattivata nelle nuove installazioni. Se la attivi, brevi estratti testuali delle conversazioni vengono inviati a Google Gemini per selezionare i ricordi; si applicano le condizioni e le regole di trattamento dati di Google e l'uso può consumare quota o generare costi se il progetto è configurato con fatturazione. L'audio non viene salvato. Puoi continuare a inserire e modificare ricordi manualmente: il salvataggio non avvia richieste a Gemini. Durante una successiva conversazione Live, i ricordi pertinenti possono essere inclusi nel contesto inviato al modello per risponderti.",
                color = Color(0xFF9A9DA4), fontSize = 11.sp)
            Text("RICORDI PERSONALI", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${memories.size} ricordi · ${memories.sumOf { it.text.length }} caratteri · archivio locale senza soglia applicativa", color = Color(0xFF9A9DA4), fontSize = 11.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    ioScope.launch {
                        runCatching { withContext(Dispatchers.IO) { onRefreshMemories() } }
                            .onSuccess { memories = it; storageError = null }
                            .onFailure { failure ->
                                storageError = "Aggiornamento ricordi non riuscito: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                            }
                    }
                }) { Text("Aggiorna", color = gold, fontSize = 12.sp) }
            }
            OutlinedTextField(
                value = memoryDraft, onValueChange = { memoryDraft = it },
                label = { Text("Nuovo ricordo") },
                placeholder = { Text("Scrivi un'informazione da ricordare…") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val draft = memoryDraft.trim()
                    if (draft.isNotBlank() && !memorySaving) {
                        memorySaving = true
                        storageError = null
                        ioScope.launch {
                            runCatching { withContext(Dispatchers.IO) { onSaveMemory(draft) } }
                                .onSuccess { saved ->
                                    memories = listOf(saved) + memories
                                    memoryDraft = ""
                                }
                                .onFailure { failure ->
                                    storageError = "Salvataggio non riuscito: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                                }
                            memorySaving = false
                        }
                    }
                },
                enabled = memoryDraft.isNotBlank() && !memorySaving, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
            ) { Text(if (memorySaving) "Salvataggio…" else "Salva ricordo") }
            storageError?.let { Text(it, color = Color(0xFFE6A0A0), fontSize = 11.sp) }

            if (memories.isEmpty()) {
                Text("Non hai ancora salvato ricordi personali.", color = Color(0xFF9A9DA4), fontSize = 12.sp)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { selectedMemoryIds = if (selectedMemoryIds.size == memories.size) emptySet() else memories.map { it.id }.toSet() }) {
                        Text(if (selectedMemoryIds.size == memories.size) "Deseleziona tutti" else "Seleziona tutti", color = gold, fontSize = 12.sp)
                    }
                    TextButton(onClick = { confirmAction = "selected_memories" }, enabled = selectedMemoryIds.isNotEmpty()) {
                        Text("Elimina selezionati (${selectedMemoryIds.size})", color = Color(0xFFE6A0A0), fontSize = 12.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pagina ${safeMemoryPage + 1} di ${memoryPageCount}", color = Color(0xFF9A9DA4), fontSize = 11.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { memoryPage = (safeMemoryPage - 1).coerceAtLeast(0) }, enabled = safeMemoryPage > 0) {
                        Text("Precedente", color = gold, fontSize = 11.sp)
                    }
                    TextButton(onClick = { memoryPage = (safeMemoryPage + 1).coerceAtMost(memoryPageCount - 1) }, enabled = safeMemoryPage < memoryPageCount - 1) {
                        Text("Successiva", color = gold, fontSize = 11.sp)
                    }
                }
                visibleMemories.forEach { item ->
                    Row(verticalAlignment = Alignment.Top) {
                        Checkbox(checked = item.id in selectedMemoryIds, onCheckedChange = { checked -> selectedMemoryIds = if (checked) selectedMemoryIds + item.id else selectedMemoryIds - item.id })
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.text, color = Color.White, fontSize = 13.sp)
                            Text("${item.category} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.createdAtMillis))}", color = Color(0xFF9A9DA4), fontSize = 10.sp)
                            if (!item.confirmedByUser) {
                                Text("RICORDO AUTOMATICO · PROVVISORIO · NON ANCORA CONFERMATO", color = Color(0xFFE4BD69), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!item.confirmedByUser) {
                                    TextButton(onClick = {
                                        val memoryId = item.id
                                        ioScope.launch {
                                            storageError = null
                                            runCatching { withContext(Dispatchers.IO) { onConfirmMemory(memoryId) } }
                                                .onSuccess { confirmed ->
                                                    if (confirmed) memories = memories.map {
                                                        if (it.id == memoryId) it.copy(confirmedByUser = true, source = "user_confirmed") else it
                                                    } else storageError = "Il ricordo non è stato confermato."
                                                }
                                                .onFailure { failure ->
                                                    storageError = "Conferma non riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                                                }
                                        }
                                    }) { Text("Conferma", color = gold, fontSize = 12.sp) }
                                }
                                TextButton(onClick = { editingMemory = item; editText = item.text }) { Text("Modifica", color = gold, fontSize = 12.sp) }
                                TextButton(onClick = { confirmAction = "memory:${item.id}" }) { Text("Elimina", color = gold, fontSize = 12.sp) }
                            }
                        }
                    }
                }
                TextButton(onClick = { confirmAction = "clear_memories" }) {
                    Text("ELIMINA SOLO I RICORDI SALVATI", color = Color(0xFFE6A0A0), fontSize = 11.sp)
                }
                Text("Questa azione non elimina l'archivio delle conversazioni né la memoria temporanea. Per azzerare anche quelli usa il comando dedicato in alto.",
                    color = Color(0xFF9A9DA4), fontSize = 10.sp)
            }

            Divider(color = Color(0xFF343941))
            Text("CERCA NELLE CONVERSAZIONI", color = gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("Cerca un argomento o una frase nei messaggi archiviati. La ricerca usa l'indice cifrato locale e apre solo i passaggi pertinenti.",
                color = Color(0xFF9A9DA4), fontSize = 11.sp)
            OutlinedTextField(
                value = archiveSearchQuery,
                onValueChange = { archiveSearchQuery = it },
                label = { Text("Cosa vuoi ritrovare?") },
                placeholder = { Text("Es. decisioni sul progetto Juanita") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        val query = archiveSearchQuery.trim()
                        if (query.isNotBlank() && !archiveSearchLoading) {
                            archiveSearchLoading = true
                            archiveSearchPerformed = false
                            archiveSearchError = null
                            ioScope.launch {
                                val result = withContext(Dispatchers.IO) { runCatching { onSearchArchive(query) } }
                                archiveSearchResults = result.getOrDefault(emptyList())
                                archiveSearchError = result.exceptionOrNull()?.let {
                                    "Ricerca non riuscita: l’archivio potrebbe contenere dati temporaneamente non leggibili. I file originali non vengono cancellati."
                                }
                                archiveSearchPerformed = true
                                archiveSearchLoading = false
                            }
                        }
                    },
                    enabled = archiveSearchQuery.isNotBlank() && !archiveSearchLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF30343B), contentColor = gold)
                ) { Text(if (archiveSearchLoading) "Ricerca…" else "Cerca") }
                TextButton(onClick = {
                    archiveSearchQuery = ""
                    archiveSearchResults = emptyList()
                    archiveSearchPerformed = false
                    archiveSearchError = null
                }) { Text("Pulisci", color = gold) }
            }
            if (archiveSearchPerformed) {
                if (archiveSearchError != null) {
                    Text(archiveSearchError.orEmpty(), color = Color(0xFFFFCC80), fontSize = 12.sp)
                } else if (archiveSearchResults.isEmpty()) {
                    Text("Nessun passaggio pertinente trovato nell'archivio.", color = Color(0xFF9A9DA4), fontSize = 12.sp)
                } else {
                    Text("${archiveSearchResults.size} passaggi pertinenti trovati", color = gold, fontSize = 11.sp)
                    archiveSearchResults.forEach { hit ->
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(hit.turn.timestampMillis)) +
                                    " · " + hit.turn.role,
                                color = Color(0xFF9A9DA4), fontSize = 10.sp
                            )
                            Text(hit.turn.text, color = Color.White, fontSize = 12.sp)
                        }
                        Divider(color = Color(0xFF343941))
                    }
                }
            }

            ConversationArchiveCalendar(
                panel = panel, gold = gold, initialConversations = conversations,
                archiveEnabled = archiveEnabled, retentionLabel = retentionLabel,
                onArchiveEnabledChanged = { archiveEnabled = it; onArchiveEnabledChanged(it) },
                onRetentionChanged = { value ->
                    ioScope.launch {
                        runCatching { withContext(Dispatchers.IO) { onRetentionChanged(value) } }
                            .onSuccess { retentionDays = value; storageError = null }
                            .onFailure { failure ->
                                storageError = "Modifica della conservazione non riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                            }
                    }
                },
                onRefresh = onRefreshArchive,
                onDeleteConversation = { confirmAction = "conversation:" + it },
                onDeleteDay = { day ->
                    val zone = ZoneId.systemDefault()
                    onDeleteArchiveRange(day.atStartOfDay(zone).toInstant().toEpochMilli(),
                        day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
                },
                onListTurns = onListConversationTurns,
                onDeleteTimeRange = { id, from, until ->
                    onDeleteConversationRange(id, from, until)
                },
                onClearArchive = { confirmAction = "clear_archive" },
                onStorageError = { storageError = it }
            )
        }
    }


    confirmAction?.let { action ->
        val isMemory = action.startsWith("memory:")
        val isConversation = action.startsWith("conversation:")
        val isKeepReset = action == "factory_reset_keep" || action == "factory_reset_keep_final"
        val isFullReset = action == "factory_reset_all" || action == "factory_reset_all_final"
        val isFactoryReset = isKeepReset || isFullReset
        val isMemoryArchiveReset = action == "memory_archive_reset" || action == "memory_archive_reset_final"
        val title = when (action) {
            "archive_range" -> "Eliminare le conversazioni nel periodo?"
            "clear_memories" -> "Eliminare tutti i ricordi?"
            "clear_archive" -> "Svuotare l'archivio?"
            "factory_reset_keep" -> "Reset completo conservando i personaggi?"
            "factory_reset_all" -> "Reset di fabbrica: eliminare tutto?"
            "factory_reset_keep_final" -> "Conferma definitiva: personaggi conservati"
            "factory_reset_all_final" -> "Conferma definitiva: eliminare anche i personaggi"
            "memory_archive_reset" -> "Cancellare memoria e conversazioni?"
            "memory_archive_reset_final" -> "Conferma definitiva: cancellare memoria e archivio"
            "selected_memories" -> "Eliminare i ricordi selezionati?"
            else -> if (isMemory) "Eliminare questo ricordo?" else "Eliminare questa conversazione?"
        }
        val message = when (action) {
            "clear_memories" -> "Saranno cancellati solo i ricordi personali. L'archivio conversazioni resterà intatto."
            "clear_archive" -> "Saranno cancellate solo le conversazioni archiviate. I ricordi personali resteranno intatti."
            "factory_reset_keep" -> "Saranno cancellati tutti i dati personali e applicativi, incluse conversazioni, ricordi, profilo personale, sveglie, impostazioni, cache e stato iniziale. I personaggi (identità, biografie, personalità, voci e avatar) resteranno. La conversazione vocale verrà interrotta. Operazione irreversibile."
            "factory_reset_all" -> "Saranno cancellati tutti i dati dell'app, comprese tutte le identità, i personaggi, le biografie, le voci e gli avatar, oltre a ricordi, conversazioni, profilo personale, sveglie e impostazioni. Juanita ripartirà come appena installata."
            "factory_reset_keep_final" -> "ULTIMA CONFERMA: elimina definitivamente tutti i dati e ripristina l'app come appena installata, ma conserva i personaggi e i relativi profili vocali."
            "factory_reset_all_final" -> "ULTIMA CONFERMA: elimina definitivamente TUTTO, compresi Juanita, José, tutti i personaggi, avatar, biografie e voci. L'app ripartirà come appena installata."
            "memory_archive_reset" -> "Saranno eliminati tutti i ricordi salvati, i turni delle conversazioni archiviate, gli snapshot temporanei, le code di apprendimento e gli indici. Personaggi, voci e impostazioni resteranno."
            "memory_archive_reset_final" -> "ULTIMA CONFERMA: cancella definitivamente memoria personale, memoria temporanea e archivio conversazioni. L'operazione non elimina personaggi, voci o impostazioni."
            "selected_memories" -> "Saranno eliminati ${selectedMemoryIds.size} ricordi selezionati. Le conversazioni archiviate resteranno intatte."
            "archive_range" -> "Saranno eliminati tutti i messaggi archiviati dal ${rangeStartDate} al ${rangeEndDate}, estremi inclusi. I ricordi personali non verranno modificati. L'operazione è definitiva."
            else -> "Questa operazione è definitiva e non può essere annullata."
        }
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(title) }, text = { Text(message) },
            confirmButton = {
                TextButton(onClick = {
                    if (action == "factory_reset_keep") {
                        confirmAction = "factory_reset_keep_final"
                        return@TextButton
                    }
                    if (action == "factory_reset_all") {
                        confirmAction = "factory_reset_all_final"
                        return@TextButton
                    }
                    if (action == "memory_archive_reset") {
                        confirmAction = "memory_archive_reset_final"
                        return@TextButton
                    }
                    val selectedIds = selectedMemoryIds
                    val preserveCharacters = action == "factory_reset_keep_final"
                    val memoryId = action.takeIf { isMemory }?.removePrefix("memory:")
                    val conversationId = action.takeIf { isConversation }?.removePrefix("conversation:")
                    val archiveRange = if (action == "archive_range" && rangeStartDate != null && rangeEndDate != null && !rangeEndDate.isBefore(rangeStartDate)) {
                        val zone = ZoneId.systemDefault()
                        rangeStartDate.atStartOfDay(zone).toInstant().toEpochMilli() to
                            rangeEndDate.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                    } else null
                    confirmAction = null
                    storageError = null
                    ioScope.launch {
                        runCatching {
                            withContext(Dispatchers.IO) {
                                when {
                                    archiveRange != null -> onDeleteArchiveRange(archiveRange.first, archiveRange.second)
                                    action == "clear_memories" -> onClearMemories()
                                    action == "memory_archive_reset_final" -> onResetMemoryAndArchive()
                                    isFactoryReset -> onFactoryReset(preserveCharacters)
                                    action == "clear_archive" -> onClearArchive()
                                    action == "selected_memories" -> onDeleteMemories(selectedIds)
                                    memoryId != null -> onDeleteMemory(memoryId)
                                    conversationId != null -> onDeleteConversation(conversationId)
                                }
                            }
                        }.onSuccess {
                            when {
                                action == "clear_memories" -> memories = emptyList()
                                isFactoryReset || isMemoryArchiveReset -> {
                                    memories = emptyList()
                                    conversations = emptyList()
                                    archiveEnabled = false
                                    autoMemoryEnabled = false
                                    selectedMemoryIds = emptySet()
                                    archiveSearchResults = emptyList()
                                    archiveSearchPerformed = false
                                    archiveSearchQuery = ""
                                }
                                action == "selected_memories" -> {
                                    memories = memories.filterNot { it.id in selectedIds }
                                    selectedMemoryIds = emptySet()
                                }
                                memoryId != null -> memories = memories.filterNot { it.id == memoryId }
                                action == "clear_archive" -> conversations = emptyList()
                                conversationId != null -> conversations = conversations.filterNot { it.sessionId == conversationId }
                                archiveRange != null -> conversations = withContext(Dispatchers.IO) { onRefreshArchive() }
                            }
                        }.onFailure { failure ->
                            storageError = "Operazione non riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                        }
                    }
                }) {
                    Text(
                        if (action == "factory_reset_keep_final" || action == "factory_reset_all_final" || action == "memory_archive_reset_final") "Conferma reset irreversibile"
                        else if (isFactoryReset || action == "memory_archive_reset") "Continua"
                        else "Elimina",
                        color = Color(0xFFB94A48)
                    )
                }
            },
            dismissButton = { TextButton(onClick = { confirmAction = null }) { Text("Annulla") } }
        )
    }

    editingMemory?.let { item ->
        AlertDialog(
            onDismissRequest = { editingMemory = null },
            title = { Text("Modifica ricordo") },
            text = {
                OutlinedTextField(value = editText, onValueChange = { editText = it },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Testo del ricordo") })
            },
            confirmButton = {
                TextButton(onClick = {
                    val editedText = editText.trim()
                    val memoryId = item.id
                    editingMemory = null
                    if (editedText.isNotBlank()) {
                        ioScope.launch {
                            storageError = null
                            runCatching {
                                withContext(Dispatchers.IO) { onUpdateMemory(memoryId, editedText) }
                            }.onSuccess { updated ->
                                if (updated) {
                                    runCatching { withContext(Dispatchers.IO) { onRefreshMemories() } }
                                        .onSuccess { memories = it; memoryPage = 0 }
                                        .onFailure { failure ->
                                            storageError = "Ricordo aggiornato, ma la rilettura non è riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                                        }
                                } else {
                                    storageError = "Il ricordo non è stato aggiornato."
                                }
                            }.onFailure { failure ->
                                storageError = "Modifica non riuscita: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                            }
                        }
                    }
                }) { Text("Salva", color = gold) }
            },
            dismissButton = { TextButton(onClick = { editingMemory = null }) { Text("Annulla") } }
        )
    }
}

@Composable
private fun ConversationArchiveCalendar(
    panel: Color, gold: Color,
    initialConversations: List<EncryptedMemoryStore.ArchivedConversation>,
    archiveEnabled: Boolean, retentionLabel: String,
    onArchiveEnabledChanged: (Boolean) -> Unit, onRetentionChanged: (Int) -> Unit,
    onRefresh: () -> List<EncryptedMemoryStore.ArchivedConversation>, onDeleteConversation: (String) -> Unit,
    onDeleteDay: (LocalDate) -> Unit,
    onListTurns: (String, Int, Int) -> EncryptedMemoryStore.ArchivedTurnPage,
    onDeleteTimeRange: (String, Long, Long) -> Unit, onClearArchive: () -> Unit,
    onStorageError: (String) -> Unit
) {
    var month by remember { mutableStateOf(YearMonth.now()) }
    var day by remember { mutableStateOf(LocalDate.now()) }
    var opened by remember { mutableStateOf<EncryptedMemoryStore.ArchivedConversation?>(null) }
    var turns by remember { mutableStateOf(emptyList<EncryptedMemoryStore.ArchivedTurn>()) }
    var turnsPageInfo by remember { mutableStateOf<EncryptedMemoryStore.ArchivedTurnPage?>(null) }
    var turnsLoading by remember { mutableStateOf(false) }
    var fromText by remember { mutableStateOf("") }
    var toText by remember { mutableStateOf("") }
    var confirmDay by remember { mutableStateOf(false) }
    var retentionExpanded by remember { mutableStateOf(false) }
    var selectingDays by remember { mutableStateOf(false) }
    var selectedDays by remember { mutableStateOf<Set<LocalDate>>(emptySet()) }
    var confirmSelectedDays by remember { mutableStateOf(false) }
    var conversations by remember(initialConversations) { mutableStateOf(initialConversations) }
    var archiveError by remember { mutableStateOf<String?>(null) }
    val zone = remember { ZoneId.systemDefault() }
    val fmt = remember { DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm") }
    val lifecycleOwner = LocalLifecycleOwner.current
    val ioScope = rememberCoroutineScope()
    // Load once when the archive tab becomes visible. Repeated two-second scans
    // decrypted every archived session and could compete with the live transcript writer.
    // The user can refresh explicitly; disk work always stays off the UI thread.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            runCatching { withContext(Dispatchers.IO) { onRefresh() } }
                .onSuccess { conversations = it; archiveError = null }
                .onFailure { failure ->
                    archiveError = "Archivio non leggibile: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                    onStorageError(archiveError!!)
                }
        }
    }
    val byDay = remember(conversations) {
        conversations.flatMap { session ->
            val first = java.time.Instant.ofEpochMilli(session.startedAtMillis).atZone(zone).toLocalDate()
            val last = java.time.Instant.ofEpochMilli(session.updatedAtMillis).atZone(zone).toLocalDate()
            generateSequence(first) { current -> if (current < last) current.plusDays(1) else null }
                .map { it to session }.toList()
        }.groupBy({ it.first }, { it.second }).mapValues { it.value.distinctBy { session -> session.sessionId } }
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text("ARCHIVIO CONVERSAZIONI", color = gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("Calendario dello storico: scegli un giorno per vedere le conversazioni, poi aprine una per leggere i messaggi o cancellare una fascia oraria.", color = Color(0xFF9A9DA4), fontSize = 12.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = archiveEnabled, onCheckedChange = onArchiveEnabledChanged)
                Text(if (archiveEnabled) "Archiviazione attiva" else "Archiviazione in pausa", color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                TextButton(onClick = {
                    ioScope.launch {
                        runCatching { withContext(Dispatchers.IO) { onRefresh() } }
                            .onSuccess { conversations = it; archiveError = null }
                            .onFailure { failure ->
                                archiveError = "Aggiornamento archivio non riuscito: ${failure.localizedMessage ?: failure.javaClass.simpleName}"
                                onStorageError(archiveError!!)
                            }
                    }
                }) { Text("Aggiorna", color = gold) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Conservazione: " + retentionLabel, color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                Box {
                    TextButton(onClick = { retentionExpanded = true }) { Text("Modifica", color = gold) }
                    DropdownMenu(expanded = retentionExpanded, onDismissRequest = { retentionExpanded = false }) {
                        listOf(0 to "Mai (manuale)", 7 to "7 giorni", 30 to "30 giorni", 90 to "90 giorni").forEach { option ->
                            DropdownMenuItem(text = { Text(option.second) }, onClick = { onRetentionChanged(option.first); retentionExpanded = false })
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { month = month.minusMonths(1) }) { Text("‹", color = gold, fontSize = 22.sp) }
                Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN)), color = Color.White, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                TextButton(onClick = { month = month.plusMonths(1) }) { Text("›", color = gold, fontSize = 22.sp) }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("L","M","M","G","V","S","D").forEach { Text(it, color = Color(0xFF9A9DA4), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 10.sp) }
            }
            val blanks = month.atDay(1).dayOfWeek.value - 1
            val cells: List<LocalDate?> = List(blanks) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    week.forEach { date ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (date == null) Spacer(modifier = Modifier.padding(15.dp))
                            else {
                                val count = byDay[date]?.size ?: 0
                                Button(onClick = { if (selectingDays) selectedDays = if (date in selectedDays) selectedDays - date else selectedDays + date else day = date }, modifier = Modifier.fillMaxWidth(),
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (date in selectedDays) Color(0xFFB98D42) else if (date == day) gold else Color(0xFF292D34),
                                        contentColor = if (date == day || date in selectedDays) Color.Black else Color.White
                                    ), shape = RoundedCornerShape(8.dp)) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(date.dayOfMonth.toString(), fontSize = 11.sp)
                                        Text(if (count > 0) count.toString() else "·", fontSize = 8.sp)
                                    }
                                }
                            }
                        }
                    }
                    repeat(7-week.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { selectingDays = !selectingDays; selectedDays = emptySet() }) {
                    Text(if (selectingDays) "Annulla selezione giorni" else "Seleziona più giorni", color = gold, fontSize = 11.sp)
                }
                if (selectedDays.isNotEmpty()) TextButton(onClick = { confirmSelectedDays = true }) {
                    Text("Elimina ${selectedDays.size} giorni", color = Color(0xFFE6A0A0), fontSize = 11.sp)
                }
            }
            archiveError?.let { Text(it, color = Color(0xFFE6A0A0), fontSize = 11.sp) }
            Text("Conversazioni del " + day.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ITALIAN)), color = gold, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            val sessions = byDay[day].orEmpty().sortedByDescending { it.startedAtMillis }
            if (sessions.isEmpty()) Text("Nessuna conversazione archiviata in questo giorno.", color = Color(0xFF9A9DA4), fontSize = 12.sp)
            sessions.forEach { session ->
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF252930)), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(session.preview.ifBlank { "Conversazione senza anteprima" }, color = Color.White, fontSize = 12.sp, maxLines = 2)
                        Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(session.startedAtMillis)) +
                            " · " + session.turnCount + " messaggi", color = Color(0xFF9A9DA4), fontSize = 10.sp)
                        Row {
                            TextButton(onClick = {
                                opened = session
                                fromText = java.time.Instant.ofEpochMilli(session.startedAtMillis).atZone(zone).toLocalDateTime().format(fmt)
                                toText = java.time.Instant.ofEpochMilli(session.updatedAtMillis).atZone(zone).toLocalDateTime().format(fmt)
                                turns = emptyList()
                                turnsPageInfo = null
                                turnsLoading = true
                                ioScope.launch {
                                    runCatching {
                                        withContext(Dispatchers.IO) { onListTurns(session.sessionId, 0, 50) }
                                    }.onSuccess { page ->
                                        turns = page.turns
                                        turnsPageInfo = page
                                    }.onFailure { failure ->
                                        onStorageError("Conversazione non leggibile: ${failure.localizedMessage ?: failure.javaClass.simpleName}")
                                    }
                                    turnsLoading = false
                                }
                            }) { Text("Apri", color = gold) }
                            TextButton(onClick = { onDeleteConversation(session.sessionId) }) { Text("Elimina", color = Color(0xFFE6A0A0)) }
                        }
                    }
                }
            }
            if (sessions.isNotEmpty()) Button(onClick = { confirmDay = true }, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4A292B))) { Text("Elimina l'intera giornata") }
            if (conversations.isNotEmpty()) TextButton(onClick = onClearArchive) { Text("SVUOTA TUTTO L'ARCHIVIO", color = Color(0xFFE6A0A0)) }
        }
    }
    if (confirmSelectedDays) AlertDialog(onDismissRequest = { confirmSelectedDays = false },
        title = { Text("Eliminare i giorni selezionati?") },
        text = { Text("Saranno cancellate tutte le trascrizioni di ${selectedDays.size} giornate selezionate. I giorni non selezionati e i ricordi personali resteranno intatti.") },
        confirmButton = { TextButton(onClick = {
            val days = selectedDays.sorted()
            ioScope.launch {
                withContext(Dispatchers.IO) { days.forEach(onDeleteDay) }
                conversations = withContext(Dispatchers.IO) { onRefresh() }
                selectedDays = emptySet(); selectingDays = false; confirmSelectedDays = false
            }
        }) { Text("Elimina", color = Color(0xFFB94A48)) } },
        dismissButton = { TextButton(onClick = { confirmSelectedDays = false }) { Text("Annulla") } })
    if (confirmDay) AlertDialog(onDismissRequest = { confirmDay = false },
        title = { Text("Eliminare l'intera giornata?") },
        text = { Text("Saranno cancellate le trascrizioni del giorno " + day + ". I ricordi personali resteranno intatti.") },
        confirmButton = { TextButton(onClick = {
            ioScope.launch {
                withContext(Dispatchers.IO) { onDeleteDay(day) }
                conversations = withContext(Dispatchers.IO) { onRefresh() }
                confirmDay = false
            }
        }) { Text("Elimina", color = Color(0xFFB94A48)) } },
        dismissButton = { TextButton(onClick = { confirmDay = false }) { Text("Annulla") } })
    opened?.let { session ->
        val from = runCatching { LocalDateTime.parse(fromText, fmt).atZone(zone).toInstant().toEpochMilli() }.getOrNull()
        val until = runCatching { LocalDateTime.parse(toText, fmt).atZone(zone).toInstant().toEpochMilli() }.getOrNull()
        AlertDialog(onDismissRequest = { opened = null },
            title = { Text("Conversazione · " + session.turnCount + " messaggi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Leggi i messaggi e indica l'intervallo da cancellare. Formato: AAAA-MM-GG HH:MM.", color = Color(0xFF9A9DA4), fontSize = 10.sp)
                    OutlinedTextField(value = fromText, onValueChange = { fromText = it }, label = { Text("Dal") }, singleLine = true)
                    OutlinedTextField(value = toText, onValueChange = { toText = it }, label = { Text("Al") }, singleLine = true)
                    Column(modifier = Modifier.fillMaxWidth().heightIn(max = 250.dp).verticalScroll(rememberScrollState())) {
                        turns.forEach { turn ->
                            Text(java.time.Instant.ofEpochMilli(turn.timestampMillis).atZone(zone).format(DateTimeFormatter.ofPattern("dd/MM HH:mm")) +
                                " · " + turn.role + "\n" + turn.text, color = Color.White, fontSize = 11.sp)
                            Divider(color = Color(0xFF3B4049))
                        }
                    }
                    if (turnsLoading) {
                        Text("Caricamento messaggi…", color = Color(0xFF9A9DA4), fontSize = 10.sp)
                    } else if (turnsPageInfo?.hasMore == true) {
                        TextButton(onClick = {
                            val nextPage = (turnsPageInfo?.pageIndex ?: 0) + 1
                            turnsLoading = true
                            ioScope.launch {
                                runCatching {
                                    withContext(Dispatchers.IO) { onListTurns(session.sessionId, nextPage, 50) }
                                }.onSuccess { page ->
                                    turns = turns + page.turns
                                    turnsPageInfo = page
                                }
                                turnsLoading = false
                            }
                        }) { Text("Carica altri messaggi (" + ((turnsPageInfo?.totalCount ?: 0) - turns.size) + " rimanenti)", color = gold, fontSize = 10.sp) }
                    }
                }
            },
            confirmButton = { TextButton(enabled = from != null && until != null && until > from, onClick = {
                if (from != null && until != null && until > from) {
                    ioScope.launch {
                        withContext(Dispatchers.IO) {
                            onDeleteTimeRange(session.sessionId, from, until + 60_000L)
                        }
                        val refreshedPage = withContext(Dispatchers.IO) { onListTurns(session.sessionId, 0, 50) }
                        turns = refreshedPage.turns
                        turnsPageInfo = refreshedPage
                        conversations = withContext(Dispatchers.IO) { onRefresh() }
                        if (turns.isEmpty()) opened = null
                    }
                }
            }) { Text("Elimina intervallo", color = Color(0xFFB94A48)) } },
            dismissButton = { TextButton(onClick = { opened = null }) { Text("Chiudi", color = gold) } })
    }
}
