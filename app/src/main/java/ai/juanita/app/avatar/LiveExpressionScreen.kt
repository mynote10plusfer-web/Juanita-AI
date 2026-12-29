package ai.juanita.app.avatar

import android.graphics.Bitmap
import ai.juanita.app.CameraVisionSection
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Full-screen Live character view. Conversation state and expression hints drive a native animated face;
 * no camera, image storage, biometric identification, or user-emotion inference is used.
 */
@Composable
fun LiveExpressionScreen(
    characterName: String,
    isMasculine: Boolean,
    connectionStatus: String,
    voiceConnected: Boolean,
    onDismiss: () -> Unit,
    onEndCall: () -> Unit,
    expressionHint: String? = null,
    assistantSpeaking: Boolean = false,
    cameraPanel: Color = Color(0xFF101010),
    cameraAccent: Color = Color(0xFFE4BD69),
    visionStatus: String = "",
    onVideoFrame: (Bitmap) -> Unit = {},
    onSubmitWebLink: (String) -> Boolean = { false }
) {
    var showCameraPanel by remember { mutableStateOf(false) }
    var webLink by remember { mutableStateOf("") }
    var webLinkStatus by remember { mutableStateOf("") }
    val lowerStatus = connectionStatus.lowercase()
    val isStarting = lowerStatus.contains("connessione") || lowerStatus.contains("avvio")
    val isStopping = lowerStatus.contains("chiusura") || lowerStatus.contains("disattivato")
    val isConnected = voiceConnected && !isStopping
    val mood = when (expressionHint?.lowercase()) {
        "calm" -> FaceMood.CALM
        "attentive" -> FaceMood.ATTENTIVE
        "thinking" -> FaceMood.THINKING
        "curious" -> FaceMood.CURIOUS
        "surprised" -> FaceMood.SURPRISED
        "speaking" -> FaceMood.SPEAKING
        "delighted", "happy", "felice", "love" -> FaceMood.DELIGHTED
        "laughing", "laughter", "ridendo" -> FaceMood.LAUGHING
        "embarrassed", "imbarazzata", "shy" -> FaceMood.EMBARRASSED
        "annoyed", "irritated", "infastidita", "infastidito" -> FaceMood.ANNOYED
        "angry", "arrabbiata", "arrabbiato", "anger" -> FaceMood.ANGRY
        "furious", "furiosa", "rage" -> FaceMood.FURIOUS
        "affectionate", "affetto", "tender" -> FaceMood.AFFECTIONATE
        "perplexed", "confused", "perplessa", "confusa" -> FaceMood.PERPLEXED
        "disappointed", "delusa", "deluso" -> FaceMood.DISAPPOINTED
        "sad", "triste" -> FaceMood.SAD
        "concerned", "preoccupata", "preoccupato" -> FaceMood.CONCERNED
        else -> when {
            isStarting -> FaceMood.THINKING
            isStopping -> FaceMood.CALM
            isConnected -> FaceMood.ATTENTIVE
            else -> FaceMood.CALM
        }
    }

    BackHandler(onBack = onDismiss)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(characterName.uppercase(), color = Color(0xFFE4BD69), fontSize = 14.sp)
                    Text(
                        when {
                            assistantSpeaking || mood == FaceMood.SPEAKING -> "TI STO PARLANDO"
                            mood == FaceMood.THINKING -> "STO PREPARANDO LA RISPOSTA"
                            mood == FaceMood.CURIOUS -> "SONO CURIOSA"
                            mood == FaceMood.SURPRISED -> "OH, NON ME L'ASPETTAVO"
                            mood == FaceMood.ATTENTIVE -> "TI STO ASCOLTANDO"
                            mood == FaceMood.DELIGHTED -> "MI PIACE QUELLO CHE DICI"
                            mood == FaceMood.LAUGHING -> "STO RIDENDO"
                            mood == FaceMood.EMBARRASSED -> "MI FAI ARROSSIRE"
                            mood == FaceMood.ANNOYED -> "SONO INFRASTITA"
                            mood == FaceMood.ANGRY -> "SONO ARRABBIATA"
                            mood == FaceMood.FURIOUS -> "SONO MOLTO ARRABBIATA"
                            mood == FaceMood.AFFECTIONATE -> "TI SONO VICINA"
                            mood == FaceMood.PERPLEXED -> "STO CERCANDO DI CAPIRE"
                            mood == FaceMood.DISAPPOINTED -> "SONO DELUSA"
                            mood == FaceMood.SAD -> "MI DISPIACE"
                            mood == FaceMood.CONCERNED -> "SONO PREOCCUPATA"
                            mood == FaceMood.CALM -> if (isStopping) "CHIUSURA DELLA CONVERSAZIONE" else "PRONTA QUANDO VUOI"
                            else -> "PRONTA QUANDO VUOI"
                        },
                        color = Color(0xFF9A9DA4),
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp
                    )
                }

                if (showCameraPanel) {
                    // The Live face is a full-screen dialog. The Home camera panel sits
                    // behind it and was therefore unreachable during an active call.
                    // Mount the same opt-in camera controls here, beside the conversation.
                    CameraVisionSection(
                        panel = cameraPanel,
                        gold = cameraAccent,
                        voiceConnected = isConnected,
                        visionStatus = visionStatus,
                        onVideoFrame = onVideoFrame
                    )
                } else {
                    ExpressiveFace(
                        isMasculine = isMasculine,
                        mood = mood,
                        isSpeaking = assistantSpeaking || mood == FaceMood.SPEAKING,
                        modifier = Modifier.fillMaxWidth().weight(1f)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(connectionStatus, color = Color(0xFFB9BBC1), fontSize = 12.sp)
                    OutlinedTextField(
                        value = webLink,
                        onValueChange = { webLink = it; webLinkStatus = "" },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Incolla qui il link da analizzare") },
                        placeholder = { Text("https://…") },
                        singleLine = true,
                        enabled = isConnected
                    )
                    Button(
                        onClick = {
                            val accepted = onSubmitWebLink(webLink)
                            webLinkStatus = if (accepted) {
                                webLink = ""
                                "Richiesta inviata: Juanita leggerà la pagina e ti risponderà qui."
                            } else {
                                "Non c'è una conversazione Live attiva. Avvia prima la conversazione."
                            }
                        },
                        enabled = isConnected && webLink.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF30343B),
                            contentColor = Color(0xFFE4BD69)
                        )
                    ) { Text("Analizza link") }
                    if (webLinkStatus.isNotBlank()) {
                        Text(webLinkStatus, color = Color(0xFFB9BBC1), fontSize = 11.sp)
                    }
                    TextButton(onClick = { showCameraPanel = !showCameraPanel }) {
                        Text(
                            if (showCameraPanel) "Torna al volto" else "Mostra qualcosa a $characterName",
                            color = Color(0xFFE4BD69)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Nascondi volto", color = Color.White)
                        }
                        Button(
                            onClick = onEndCall,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF30343B),
                                contentColor = Color(0xFFE4BD69)
                            )
                        ) { Text("Termina voce") }
                    }
                }
            }
        }
    }
}

private enum class FaceMood { CALM, ATTENTIVE, THINKING, SPEAKING, CURIOUS, SURPRISED, DELIGHTED, LAUGHING, AFFECTIONATE, EMBARRASSED, PERPLEXED, DISAPPOINTED, SAD, CONCERNED, ANNOYED, ANGRY, FURIOUS }

@Composable
private fun ExpressiveFace(
    isMasculine: Boolean,
    mood: FaceMood,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    LiveCharacter2D(
        isMasculine = isMasculine,
        mood = mood.name.lowercase(),
        isSpeaking = isSpeaking,
        modifier = modifier
    )
}
