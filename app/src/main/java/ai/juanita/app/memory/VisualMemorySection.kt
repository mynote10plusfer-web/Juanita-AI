package ai.juanita.app.memory

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun VisualMemorySection(
    panel: Color,
    accent: Color,
    memoryScopeId: String,
    onLoadReferences: (String) -> List<VisualMemoryReference>,
    onLoadImage: (String) -> Bitmap?,
    onDeleteReference: (String) -> Unit
) {
    var references by remember { mutableStateOf(emptyList<VisualMemoryReference>()) }
    var status by remember { mutableStateOf("") }

    LaunchedEffect(memoryScopeId) {
        runCatching { withContext(Dispatchers.IO) { onLoadReferences(memoryScopeId) } }
            .onSuccess {
                references = it
                status = ""
            }
            .onFailure {
                status = "Non riesco a leggere la memoria visiva cifrata. I dati non sono stati modificati."
            }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = panel)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("MEMORIA VISIVA PERMANENTE", color = accent, fontSize = 13.sp)
            Text(
                "Qui trovi solo immagini che hai scelto esplicitamente di salvare. Nome, descrizione e contesto restano cifrati sul dispositivo.",
                color = Color(0xFFB9BBC1),
                fontSize = 12.sp
            )
            if (status.isNotBlank()) Text(status, color = Color(0xFFFFCC80), fontSize = 12.sp)
            if (references.isEmpty() && status.isBlank()) {
                Text("Nessun riferimento visivo salvato.", color = Color(0xFF9A9DA4), fontSize = 12.sp)
            }
            references.forEach { reference ->
                val bitmap by produceState<Bitmap?>(initialValue = null, key1 = reference.id) {
                    value = withContext(Dispatchers.IO) { runCatching { onLoadImage(reference.id) }.getOrNull() }
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF202329)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(reference.name, color = Color.White, fontSize = 15.sp)
                        Text(
                            "${reference.category} · ${DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(reference.createdAtMillis))}",
                            color = Color(0xFF9A9DA4),
                            fontSize = 10.sp
                        )
                        bitmap?.let {
                            Image(
                                bitmap = it.asImageBitmap(),
                                contentDescription = "Riferimento visivo salvato: ${reference.name}",
                                modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        if (reference.description.isNotBlank()) Text(reference.description, color = Color.White, fontSize = 12.sp)
                        if (reference.context.isNotBlank()) Text("Contesto: ${reference.context}", color = Color(0xFFB9BBC1), fontSize = 11.sp)
                        if (reference.relationships.isNotBlank()) Text("Collegamenti: ${reference.relationships}", color = Color(0xFFB9BBC1), fontSize = 11.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                runCatching {
                                    onDeleteReference(reference.id)
                                    references = references.filterNot { it.id == reference.id }
                                }.onFailure { status = "Non sono riuscita a eliminare il riferimento." }
                            }) { Text("Elimina riferimento", color = Color(0xFFFF8A80), fontSize = 11.sp) }
                        }
                    }
                }
            }
            Text("Limite attuale: 20 riferimenti; immagini ridimensionate e cifrate. Il riconoscimento automatico per confronto tra nuove immagini è una fase successiva e non viene ancora promesso.", color = Color(0xFF777D87), fontSize = 10.sp)
        }
    }
}
