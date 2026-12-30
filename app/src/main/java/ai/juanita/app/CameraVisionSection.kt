package ai.juanita.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import ai.juanita.app.memory.VisualMemoryMatch
import java.util.concurrent.Executors

@Composable
fun CameraVisionSection(
    panel: androidx.compose.ui.graphics.Color,
    gold: androidx.compose.ui.graphics.Color,
    voiceConnected: Boolean,
    visionStatus: String,
    onVideoFrame: (Bitmap) -> Unit,
    onSaveVisualReference: suspend (Bitmap, String, String, String, String, String) -> Unit,
    onFindVisualMatches: suspend (Bitmap) -> List<VisualMemoryMatch>
) {
    val context = LocalContext.current
    var cameraEnabled by remember { mutableStateOf(false) }
    var liveVision by remember { mutableStateOf(false) }
    var snapshotPending by remember { mutableStateOf(false) }
    var compareCapturePending by remember { mutableStateOf(false) }
    var visualMatches by remember { mutableStateOf(emptyList<VisualMemoryMatch>()) }
    var showMatchesDialog by remember { mutableStateOf(false) }
    var saveCapturePending by remember { mutableStateOf(false) }
    var pendingSaveFrame by remember { mutableStateOf<Bitmap?>(null) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var referenceName by remember { mutableStateOf("") }
    var referenceCategory by remember { mutableStateOf("Animale") }
    var referenceDescription by remember { mutableStateOf("") }
    var referenceContext by remember { mutableStateOf("") }
    var referenceRelationships by remember { mutableStateOf("") }
    var saveStatus by remember { mutableStateOf("") }
    val saveScope = rememberCoroutineScope()
    var frontCamera by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var permissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        cameraEnabled = granted
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = panel)
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("VISIONE DI JUANITA", color = gold)
            Text(
                "La videocamera si attiva solo quando la apri. Le immagini vengono inviate a Gemini in tempo reale e non vengono salvate nell'app.",
                color = androidx.compose.ui.graphics.Color(0xFF9A9DA4)
            )
            if (cameraEnabled && permissionGranted) {
                JuanitaCameraPreview(
                    frontCamera = frontCamera,
                    onCameraError = { cameraError = it },
                    onFrame = { frame ->
                        if (saveCapturePending) {
                            saveCapturePending = false
                            pendingSaveFrame?.recycle()
                            pendingSaveFrame = frame
                            showSaveDialog = true
                        } else if (compareCapturePending) {
                            compareCapturePending = false
                            saveScope.launch {
                                try {
                                    val found = withContext(Dispatchers.IO) { onFindVisualMatches(frame) }
                                    visualMatches = found
                                    showMatchesDialog = true
                                    saveStatus = if (found.isEmpty()) {
                                        "Non ho trovato candidati sufficientemente simili. Puoi comunque salvare il soggetto come nuovo riferimento."
                                    } else {
                                        "Ho trovato " + found.size + " possibile/i corrispondenza/e: controlla i nomi prima di confermare."
                                    }
                                } catch (error: Exception) {
                                    saveStatus = error.message ?: "Confronto visivo non riuscito."
                                } finally {
                                    frame.recycle()
                                }
                            }
                        } else if (voiceConnected && liveVision) {
                            onVideoFrame(frame)
                        } else if (voiceConnected && snapshotPending) {
                            snapshotPending = false
                            onVideoFrame(frame)
                        } else {
                            frame.recycle()
                        }
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (frontCamera) "Fotocamera anteriore" else "Fotocamera posteriore", modifier = Modifier.weight(1f))
                    TextButton(onClick = { frontCamera = !frontCamera }) { Text("Inverti", color = gold) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = liveVision, onCheckedChange = {
                        liveVision = it
                        if (it) snapshotPending = false
                    })
                    Text("Visione Live · circa 1 fotogramma al secondo")
                }
                Button(
                    onClick = {
                        if (voiceConnected && !liveVision) snapshotPending = true
                    },
                    enabled = voiceConnected && !liveVision && !snapshotPending,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = androidx.compose.ui.graphics.Color.Black)
                ) {
                    Text(if (snapshotPending) "Acquisizione in corso…" else "Mostra questa immagine a Juanita")
                }
                TextButton(onClick = {
                    cameraEnabled = false
                    liveVision = false
                    snapshotPending = false
                    compareCapturePending = false
                    saveCapturePending = false
                    pendingSaveFrame?.recycle()
                    pendingSaveFrame = null
                }) { Text("Spegni videocamera", color = gold) }
                Button(
                    onClick = {
                        compareCapturePending = true
                        saveStatus = "Confronto locale con i riferimenti salvati…"
                    },
                    enabled = !liveVision && !compareCapturePending && !saveCapturePending,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = androidx.compose.ui.graphics.Color.Black)
                ) { Text(if (compareCapturePending) "Confronto in corso…" else "Confronta con la memoria visiva") }
                Button(
                    onClick = {
                        saveCapturePending = true
                        saveStatus = "Acquisizione di un'immagine per il salvataggio…"
                    },
                    enabled = !liveVision && !saveCapturePending,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = androidx.compose.ui.graphics.Color.Black)
                ) { Text(if (saveCapturePending) "Acquisizione…" else "Salva un riferimento nella memoria") }
                if (saveStatus.isNotBlank()) {
                    Text(saveStatus, color = androidx.compose.ui.graphics.Color(0xFFB9BBC1))
                }
                Text(
                    "Il salvataggio è locale e non richiede una connessione Live. Per mostrare l'immagine a Juanita in tempo reale, usa invece il pulsante dedicato.",
                    color = androidx.compose.ui.graphics.Color(0xFF777D87),
                    fontSize = 10.sp
                )
            } else {
                Button(
                    onClick = {
                        if (permissionGranted) cameraEnabled = true
                        else permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = androidx.compose.ui.graphics.Color.Black)
                ) { Text("Attiva videocamera") }
            }
            Text(
                cameraError ?: if (!voiceConnected) "Per inviare immagini, avvia prima la conversazione vocale Gemini Live." else visionStatus,
                color = if (cameraError != null) androidx.compose.ui.graphics.Color(0xFFE6A0A0) else androidx.compose.ui.graphics.Color(0xFFB9BBC1)
            )
        }
    }
    
    if (showMatchesDialog) {
        AlertDialog(
            onDismissRequest = { showMatchesDialog = false },
            title = { Text("Possibili corrispondenze visive") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Confronto locale indicativo: non è un riconoscimento certo. Verifica sempre che il soggetto sia quello giusto.")
                    if (visualMatches.isEmpty()) {
                        Text("Nessun candidato trovato.")
                    } else {
                        visualMatches.forEach { match ->
                            Text(
                                match.reference.name + " · " + match.reference.category + " · distanza " + match.hammingDistance + "/64",
                                color = gold
                            )
                            if (match.reference.description.isNotBlank()) {
                                Text(match.reference.description, color = androidx.compose.ui.graphics.Color(0xFFB9BBC1))
                            }
                            if (match.reference.context.isNotBlank()) {
                                Text(match.reference.context, color = androidx.compose.ui.graphics.Color(0xFF9A9DA4))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMatchesDialog = false }) { Text("Chiudi") }
            }
        )
    }

    if (showSaveDialog && pendingSaveFrame != null) {
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                pendingSaveFrame?.recycle()
                pendingSaveFrame = null
            },
            title = { Text("Salva nella memoria visiva") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Questa immagine verrà conservata solo dopo la tua conferma, in forma cifrata sul dispositivo.")
                    OutlinedTextField(
                        value = referenceName,
                        onValueChange = { referenceName = it },
                        label = { Text("Nome o identificativo *") },
                        placeholder = { Text("Es. gatto bianco, Tricity…") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = referenceCategory,
                        onValueChange = { referenceCategory = it },
                        label = { Text("Categoria") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = referenceDescription,
                        onValueChange = { referenceDescription = it },
                        label = { Text("Descrizione visiva") }
                    )
                    OutlinedTextField(
                        value = referenceContext,
                        onValueChange = { referenceContext = it },
                        label = { Text("Contesto: cosa devo ricordare?") }
                    )
                    OutlinedTextField(
                        value = referenceRelationships,
                        onValueChange = { referenceRelationships = it },
                        label = { Text("Collegamenti con persone, animali o cose") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = referenceName.isNotBlank(),
                    onClick = {
                        val image = pendingSaveFrame ?: return@TextButton
                        saveScope.launch {
                            saveStatus = "Salvataggio cifrato in corso…"
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    onSaveVisualReference(
                                        image,
                                        referenceName,
                                        referenceCategory,
                                        referenceDescription,
                                        referenceContext,
                                        referenceRelationships
                                    )
                                }
                            }.onSuccess {
                                saveStatus = "Riferimento salvato nella memoria visiva."
                                showSaveDialog = false
                                pendingSaveFrame?.recycle()
                                pendingSaveFrame = null
                                referenceName = ""
                                referenceDescription = ""
                                referenceContext = ""
                                referenceRelationships = ""
                            }.onFailure { error ->
                                saveStatus = error.message ?: "Impossibile salvare il riferimento."
                            }
                        }
                    }
                ) { Text("Conferma e salva") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    pendingSaveFrame?.recycle()
                    pendingSaveFrame = null
                }) { Text("Annulla") }
            }
        )
    }

}

@Composable
private fun JuanitaCameraPreview(
    frontCamera: Boolean,
    onCameraError: (String?) -> Unit,
    onFrame: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnFrame by rememberUpdatedState(onFrame)
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, frontCamera, previewView) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = Executors.newSingleThreadExecutor()
        var cameraProvider: ProcessCameraProvider? = null
        var previewUseCase: Preview? = null
        var analysisUseCase: ImageAnalysis? = null
        var disposed = false
        providerFuture.addListener({
            if (!disposed) {
                try {
                    val provider = providerFuture.get()
                    cameraProvider = provider
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    previewUseCase = preview
                    analysisUseCase = analysis
                    var lastFrameAt = 0L
                    analysis.setAnalyzer(executor) { image: ImageProxy ->
                        try {
                            val now = System.currentTimeMillis()
                            if (now - lastFrameAt >= 1000L) {
                                lastFrameAt = now
                                val bitmap = runCatching { image.toBitmap() }.getOrNull()
                                if (bitmap != null) {
                                    ContextCompat.getMainExecutor(context).execute {
                                        if (!disposed) currentOnFrame(bitmap) else bitmap.recycle()
                                    }
                                }
                            }
                        } finally {
                            image.close()
                        }
                    }
                    val selector = if (frontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                    // Unbind only the use cases owned by this preview.
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                    if (!disposed) onCameraError(null)
                } catch (error: Exception) {
                    if (!disposed) onCameraError(error.localizedMessage ?: "Impossibile avviare la fotocamera")
                }
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            disposed = true
            runCatching {
                val preview = previewUseCase
                val analysis = analysisUseCase
                if (preview != null && analysis != null) cameraProvider?.unbind(preview, analysis)
            }
            executor.shutdownNow()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxWidth().height(250.dp)
    )
}
