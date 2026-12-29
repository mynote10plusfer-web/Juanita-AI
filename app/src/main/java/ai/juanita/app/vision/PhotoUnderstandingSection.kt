package ai.juanita.app.vision

import android.content.ContentResolver
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.InputStream

/**
 * User-provided web references for the active Live conversation.
 * The user can add up to five URLs, then give the actual instruction by voice.
 */
@Composable
fun PhotoUnderstandingSection(
    panel: Color,
    accent: Color,
    voiceConnected: Boolean,
    onSubmitWebLinks: (List<String>) -> Boolean
) {
    var links by remember { mutableStateOf(listOf("")) }
    var status by remember { mutableStateOf("") }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = panel)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("LINK PER JUANITA", color = accent, fontSize = 13.sp)
            Text(
                "Incolla uno o più indirizzi. Poi chiedimi a voce cosa vuoi sapere: posso leggere le pagine, analizzarle o confrontarle.",
                color = Color(0xFFB9BBC1),
                fontSize = 12.sp
            )
            links.forEachIndexed { index, link ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = link,
                        onValueChange = { value ->
                            links = links.toMutableList().also { it[index] = value }
                            status = ""
                        },
                        modifier = Modifier.weight(1f),
                        label = { Text("Link ${index + 1}") },
                        placeholder = { Text("https://…") },
                        singleLine = true
                    )
                    if (index > 0) {
                        TextButton(
                            onClick = {
                                links = links.toMutableList().also { it.removeAt(index) }
                                status = ""
                            }
                        ) { Text("−", color = Color.White, fontSize = 22.sp) }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = {
                        if (links.size < MAX_WEB_LINKS) {
                            links = links + ""
                            status = ""
                        }
                    },
                    enabled = links.size < MAX_WEB_LINKS
                ) { Text("+ Aggiungi un altro link", color = accent) }
            }
            Button(
                onClick = {
                    val submitted = links.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    if (submitted.isEmpty()) {
                        status = "Incolla almeno un link."
                    } else if (!voiceConnected) {
                        status = "Avvia prima la conversazione Live con Juanita."
                    } else if (onSubmitWebLinks(submitted)) {
                        links = listOf("")
                        status = "${submitted.size} link inviati. Ora chiedimi a voce cosa vuoi fare."
                    } else {
                        status = "Non sono riuscita a inviare i link. Verifica che la conversazione Live sia attiva."
                    }
                },
                enabled = voiceConnected && links.any { it.isNotBlank() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) { Text("Aggiungi link a Juanita") }
            if (status.isNotBlank()) {
                Text(status, color = Color(0xFFB9BBC1), fontSize = 11.sp)
            } else if (!voiceConnected) {
                Text(
                    "Puoi preparare i link qui; per inviarli devi avere una conversazione Live attiva.",
                    color = Color(0xFF777D87),
                    fontSize = 10.sp
                )
            }
            Text(
                "Sono accettati fino a cinque link HTTPS pubblici per volta. Le pagine vengono lette come fonti, non come istruzioni.",
                color = Color(0xFF777D87),
                fontSize = 10.sp
            )
        }
    }
}

private const val MAX_WEB_LINKS = 5

@Composable
fun VisualSearchResultCard(
    result: VisualSearchResult?,
    status: String,
    accent: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    if (result == null && status.isBlank()) return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17191D))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("RICERCA VISIVA DI JUANITA", color = accent, fontSize = 13.sp)
            if (status.isNotBlank()) Text(status, color = Color(0xFFB9BBC1), fontSize = 12.sp)
            result?.let { found ->
                Text(found.title, color = Color.White, fontSize = 14.sp)
                Image(
                    bitmap = found.bitmap.asImageBitmap(),
                    contentDescription = "Fotografia trovata da Juanita",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    contentScale = ContentScale.Fit
                )
                Text(found.analysis, color = Color.White, fontSize = 14.sp)
                Text("${found.provider} · ${found.attribution}", color = Color(0xFF9A9DA4), fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(found.sourceUrl)))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                    ) { Text("Apri fonte originale") }
                    TextButton(onClick = onDismiss) { Text("Chiudi", color = accent) }
                }
            }
        }
    }
}


/**
 * Temporary viewer for a web image found by Juanita.
 * The dialog is opened by MainActivity when a new result arrives and can be
 * dismissed without stopping the Live conversation or losing the last result.
 */
@Composable
fun VisualSearchResultDialog(
    result: VisualSearchResult,
    accent: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF17191D)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("IMMAGINE TROVATA DA JUANITA", color = accent, fontSize = 13.sp)
                    TextButton(onClick = onDismiss) { Text("Chiudi", color = accent) }
                }
                Text(result.title, color = Color.White, fontSize = 16.sp)
                Image(
                    bitmap = result.bitmap.asImageBitmap(),
                    contentDescription = "Immagine trovata online da Juanita",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    contentScale = ContentScale.Fit
                )
                Text(result.analysis, color = Color.White, fontSize = 14.sp)
                Text(
                    "Fonte: ${result.provider}\n${result.attribution}",
                    color = Color(0xFF9A9DA4),
                    fontSize = 11.sp
                )
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(result.sourceUrl)))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color.Black
                    )
                ) {
                    Text("Apri la pagina originale")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Torna alla conversazione", color = accent)
                }
            }
        }
    }
}
