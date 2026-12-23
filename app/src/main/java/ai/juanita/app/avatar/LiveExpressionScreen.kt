package ai.juanita.app.avatar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.min

/**
 * Minimal, fully local expressive face. It does not open the camera, persist images,
 * or claim to infer the user's emotions. Voice-session status drives only neutral
 * UI states until a reliable assistant-speaking signal is exposed by the audio layer.
 */
@Composable
fun LiveExpressionScreen(
    characterName: String,
    isMasculine: Boolean,
    connectionStatus: String,
    voiceConnected: Boolean,
    onDismiss: () -> Unit,
    onEndCall: () -> Unit
) {
    val lowerStatus = connectionStatus.lowercase()
    val isStarting = lowerStatus.contains("connessione") || lowerStatus.contains("avvio")
    val isStopping = lowerStatus.contains("chiusura") || lowerStatus.contains("disattivato")
    val isConnected = voiceConnected && !isStopping
    val mood = when {
        isStarting -> FaceMood.THINKING
        isStopping -> FaceMood.CALM
        isConnected -> FaceMood.ATTENTIVE
        else -> FaceMood.CALM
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
                        when (mood) {
                            FaceMood.THINKING -> "STO PREPARANDO LA RISPOSTA"
                            FaceMood.ATTENTIVE -> "TI STO ASCOLTANDO"
                            FaceMood.CALM -> if (isStopping) "CHIUSURA DELLA CONVERSAZIONE" else "PRONTA QUANDO VUOI"
                        },
                        color = Color(0xFF9A9DA4),
                        fontSize = 10.sp,
                        letterSpacing = 1.4.sp
                    )
                }

                ExpressiveFace(
                    isMasculine = isMasculine,
                    mood = mood,
                    modifier = Modifier.fillMaxWidth()
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        connectionStatus,
                        color = Color(0xFFB9BBC1),
                        fontSize = 12.sp
                    )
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

private enum class FaceMood { CALM, ATTENTIVE, THINKING }

@Composable
private fun ExpressiveFace(
    isMasculine: Boolean,
    mood: FaceMood,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live-face")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 130, delayMillis = 2600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eye-blink"
    )
    val breathing by transition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "face-breathing"
    )
    val faceColor = if (isMasculine) Color(0xFF9CC7E8) else Color(0xFFE8B7C7)
    val eyeHeight = if (mood == FaceMood.THINKING) 0.12f else 0.19f
    val mouthCurve = when (mood) {
        FaceMood.ATTENTIVE -> 0.16f
        FaceMood.THINKING -> -0.07f
        FaceMood.CALM -> 0.03f
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .size(width = 320.dp, height = 300.dp)
        ) {
            val unit = min(size.width, size.height)
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val eyeSpacing = unit * 0.27f
            val eyeY = centerY - unit * 0.12f
            val eyeWidth = unit * 0.13f
            val eyeH = unit * eyeHeight * blink.coerceIn(0.06f, 1f)
            val stroke = unit * if (isMasculine) 0.018f else 0.015f

            listOf(-1f, 1f).forEach { side ->
                val eyeCenter = Offset(centerX + side * eyeSpacing, eyeY)
                drawOval(
                    color = faceColor,
                    topLeft = Offset(eyeCenter.x - eyeWidth / 2f, eyeCenter.y - eyeH / 2f),
                    size = Size(eyeWidth, eyeH),
                    style = Stroke(width = stroke)
                )
                if (blink > 0.35f) {
                    drawCircle(
                        color = faceColor,
                        radius = unit * 0.027f,
                        center = eyeCenter
                    )
                }
            }

            val mouthWidth = unit * 0.22f
            val mouthY = centerY + unit * 0.18f
            val smile = mouthCurve * unit
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(centerX - mouthWidth / 2f, mouthY)
                quadraticTo(centerX, mouthY + smile, centerX + mouthWidth / 2f, mouthY)
            }
            drawPath(path, color = faceColor, style = Stroke(width = stroke * 1.35f, cap = StrokeCap.Round))
        }
    }
}
