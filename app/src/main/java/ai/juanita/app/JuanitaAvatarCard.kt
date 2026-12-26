package ai.juanita.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * Local portrait slot for Juanita. Images are validated and downsampled before
 * they replace the private portrait file. A failed import never destroys the
 * previous working portrait and never uploads anything.
 */
@Composable
fun JuanitaAvatarCard() {
    val context = LocalContext.current
    val portraitFile = remember { File(context.filesDir, PORTRAIT_FILE_NAME) }
    var portrait by remember {
        mutableStateOf(runCatching { decodeSampledPortrait(portraitFile) }.getOrNull())
    }
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val imported = runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Impossibile aprire la fotografia.")
                input.use { stream ->
                    val tempFile = File(context.filesDir, "$PORTRAIT_FILE_NAME.tmp")
                    try {
                        tempFile.outputStream().use { output -> stream.copyTo(output) }
                        val decoded = decodeSampledPortrait(tempFile)
                            ?: error("Formato immagine non valido o non supportato.")
                        replacePortraitFile(tempFile, portraitFile)
                        decoded
                    } finally {
                        tempFile.delete()
                    }
                }
            }
            imported.onSuccess {
                portrait = it
                status = "Nuovo ritratto salvato."
            }.onFailure {
                status = "Non sono riuscita a usare questa fotografia. Il ritratto precedente è rimasto invariato."
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF17191D))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("IL VOLTO DI JUANITA", color = Color(0xFFE4BD69), fontWeight = FontWeight.Bold)
        if (portrait != null) {
            Image(
                bitmap = portrait!!.asImageBitmap(),
                contentDescription = "Ritratto di Juanita",
                modifier = Modifier.size(width = 224.dp, height = 276.dp)
                    .clip(RoundedCornerShape(18.dp)),
                contentScale = ContentScale.Crop
            )
            Text("Ritratto salvato in modo privato sul telefono", color = Color(0xFF9A9DA4))
        } else {
            Box(
                modifier = Modifier.size(width = 224.dp, height = 276.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF242830)),
                contentAlignment = Alignment.Center
            ) {
                Text("Nessun ritratto selezionato", color = Color(0xFFB9BBC1))
            }
        }
        Button(
            onClick = { imagePicker.launch("image/*") },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFE4BD69),
                contentColor = Color.Black
            )
        ) {
            Text(if (portrait == null) "IMPORTA IL VOLTO DI JUANITA" else "CAMBIA RITRATTO")
        }
        if (portrait != null) {
            TextButton(onClick = { showDeleteConfirmation = true }) {
                Text("RIMUOVI RITRATTO", color = Color(0xFFE58A82))
            }
        }
        status?.let { Text(it, color = Color(0xFFB9BBC1)) }
        Text(
            "La foto resta sul dispositivo: non viene caricata su Firebase né inviata a Gemini.",
            color = Color(0xFF9A9DA4)
        )
    }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Rimuovere il ritratto?") },
            text = { Text("Juanita tornerà a mostrare l'immagine predefinita. Potrai importare un'altra fotografia in qualsiasi momento.") },
            confirmButton = {
                TextButton(onClick = {
                    val removed = !portraitFile.exists() || portraitFile.delete()
                    if (removed) {
                        portrait = null
                        status = "Ritratto rimosso."
                    } else {
                        status = "Non è stato possibile rimuovere il ritratto."
                    }
                    showDeleteConfirmation = false
                }) { Text("Rimuovi", color = Color(0xFFE58A82)) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Annulla")
                }
            }
        )
    }
}

private const val PORTRAIT_FILE_NAME = "juanita_portrait.jpg"
private const val MAX_PORTRAIT_DIMENSION = 1600

/** Reads image bounds first and limits the decoded bitmap to a safe size. */
internal fun decodeSampledPortrait(file: File): Bitmap? {
    if (!file.isFile || file.length() <= 0L) return null

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (
        bounds.outWidth / sampleSize > MAX_PORTRAIT_DIMENSION ||
        bounds.outHeight / sampleSize > MAX_PORTRAIT_DIMENSION
    ) {
        sampleSize *= 2
    }

    return BitmapFactory.decodeFile(
        file.absolutePath,
        BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
    )
}

/** Replace the old portrait only after the new file has decoded successfully. */
private fun replacePortraitFile(tempFile: File, portraitFile: File) {
    val backupFile = File(portraitFile.parentFile, "$PORTRAIT_FILE_NAME.bak")
    if (backupFile.exists() && !backupFile.delete()) {
        error("Impossibile preparare il salvataggio del ritratto.")
    }

    val hadPreviousPortrait = portraitFile.exists()
    if (hadPreviousPortrait && !portraitFile.renameTo(backupFile)) {
        error("Impossibile proteggere il ritratto precedente.")
    }

    if (!tempFile.renameTo(portraitFile)) {
        if (hadPreviousPortrait) backupFile.renameTo(portraitFile)
        error("Impossibile salvare il nuovo ritratto.")
    }

    backupFile.delete()
}
