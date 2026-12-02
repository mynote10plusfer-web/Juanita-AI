package ai.juanita.app.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class PersonalProfileFieldLabel(val key: String, val label: String, val hint: String = "")

/** Readable, editable view of the exact confirmed personal profile stored on-device. */
@Composable
fun PersonalProfileSection(panel: Color, gold: Color) {
    val context = LocalContext.current
    val store = remember(context) { PersonalProfileStore(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val definitions = remember {
        listOf(
            PersonalProfileFieldLabel(PersonalProfile.PREFERRED_NAME, "Nome preferito"),
            PersonalProfileFieldLabel(PersonalProfile.BIRTH_DATE, "Data di nascita", "AAAA-MM-GG"),
            PersonalProfileFieldLabel(PersonalProfile.BIRTH_PLACE, "Luogo di nascita"),
            PersonalProfileFieldLabel(PersonalProfile.BIRTH_TIME, "Ora di nascita", "HH:mm"),
            PersonalProfileFieldLabel(PersonalProfile.HOME_LOCALITY, "Residenza dichiarata"),
            PersonalProfileFieldLabel(PersonalProfile.CURRENT_LOCALITY, "Ultima località indicata", "Non equivale alla residenza"),
            PersonalProfileFieldLabel(PersonalProfile.LANGUAGES, "Lingue"),
            PersonalProfileFieldLabel(PersonalProfile.AGE, "Età dichiarata"),
            PersonalProfileFieldLabel(PersonalProfile.INTERESTS, "Interessi"),
            PersonalProfileFieldLabel(PersonalProfile.LIFESTYLE, "Abitudini e stile di vita"),
            PersonalProfileFieldLabel(PersonalProfile.GOALS, "Obiettivi"),
            PersonalProfileFieldLabel(PersonalProfile.ASSISTANCE_PREFERENCES, "Preferenze di assistenza")
        )
    }
    var values by remember { mutableStateOf(definitions.associate { it.key to "" }) }
    var storedKeys by remember { mutableStateOf(emptySet<String>()) }
    var loading by remember { mutableStateOf(true) }
    var profileReadable by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Caricamento del profilo cifrato…") }

    LaunchedEffect(store) {
        runCatching { withContext(Dispatchers.IO) { store.load() } }
            .onSuccess { profile ->
                values = definitions.associate { it.key to profile.value(it.key).orEmpty() }
                storedKeys = profile.fields.keys
                profileReadable = true
                message = "Mostro esclusivamente i dati realmente presenti nel profilo cifrato."
            }
            .onFailure { message = "Profilo non leggibile: ${it.localizedMessage ?: it.javaClass.simpleName}" }
        loading = false
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = panel),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("I MIEI DATI PERSONALI", color = gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(
                "Questa scheda mostra ciò che è davvero salvato nell'archivio cifrato del telefono. Un campo vuoto non viene considerato conosciuto.",
                color = Color(0xFF9A9DA4), fontSize = 11.sp
            )
            definitions.forEach { field ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(field.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        Text(
                            if (field.key in storedKeys) "MEMORIZZATO" else "NON REGISTRATO",
                            color = if (field.key in storedKeys) Color(0xFF8FD3A8) else Color(0xFFFFCC80),
                            fontSize = 9.sp
                        )
                    }
                    OutlinedTextField(
                        value = values[field.key].orEmpty(),
                        onValueChange = { next -> values = values + (field.key to next) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = field.key !in setOf(PersonalProfile.INTERESTS, PersonalProfile.LIFESTYLE,
                            PersonalProfile.GOALS, PersonalProfile.ASSISTANCE_PREFERENCES),
                        label = { Text(field.hint.ifBlank { field.label }) },
                        enabled = profileReadable && !loading && !saving
                    )
                }
            }
            Text("Per cancellare un singolo dato, svuota il relativo campo e salva. Le modifiche vengono registrate come confermate dall'utente.",
                color = Color(0xFF9A9DA4), fontSize = 10.sp)
            Button(
                onClick = {
                    scope.launch {
                        saving = true
                        message = "Salvataggio del profilo…"
                        runCatching {
                            withContext(Dispatchers.IO) {
                                val birthDate = values[PersonalProfile.BIRTH_DATE].orEmpty().trim()
                                if (birthDate.isNotEmpty()) {
                                    val parsed = runCatching { LocalDate.parse(birthDate) }.getOrNull()
                                    require(parsed != null && !parsed.isAfter(LocalDate.now())) {
                                        "La data di nascita deve essere valida nel formato AAAA-MM-GG."
                                    }
                                }
                                val birthTime = values[PersonalProfile.BIRTH_TIME].orEmpty().trim()
                                if (birthTime.isNotEmpty()) require(
                                    birthTime.matches(Regex("\\d{2}:\\d{2}")) &&
                                        birthTime.substring(0, 2).toInt() in 0..23 &&
                                        birthTime.substring(3, 5).toInt() in 0..59
                                ) { "L'ora di nascita deve essere valida nel formato HH:mm." }

                                val current = store.load()
                                val updated = current.fields.toMutableMap()
                                definitions.forEach { field ->
                                    val value = values[field.key].orEmpty().trim()
                                    if (value.isBlank()) updated.remove(field.key)
                                    else updated[field.key] = PersonalProfileField(
                                        value = value,
                                        source = PersonalProfileField.SOURCE_USER_CONFIRMED,
                                        confirmedByUser = true
                                    )
                                }
                                store.save(current.copy(fields = updated))
                                store.load()
                            }
                        }.onSuccess { saved ->
                            values = definitions.associate { it.key to saved.value(it.key).orEmpty() }
                            storedKeys = saved.fields.keys
                            message = "Profilo salvato e verificato."
                        }.onFailure { message = "Salvataggio non riuscito: ${it.localizedMessage ?: it.javaClass.simpleName}" }
                        saving = false
                    }
                },
                enabled = profileReadable && !loading && !saving,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (saving) "SALVATAGGIO…" else "SALVA I MIEI DATI") }
            Text(message, color = Color(0xFFB9BBC1), fontSize = 10.sp)
        }
    }
}
