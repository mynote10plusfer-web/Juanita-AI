package ai.juanita.app.avatar

import androidx.activity.compose.BackHandler
import android.graphics.Bitmap
import ai.juanita.app.CameraVisionSection
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.min
import kotlin.math.sin

/**
 * Local animated expression face. Expression is supplied by the conversation layer;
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
    onVideoFrame: (Bitmap) -> Unit = {}
) {
    var showCameraPanel by remember { mutableStateOf(false) }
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
        "delighted", "happy", "felice", "affectionate", "love" -> FaceMood.DELIGHTED
        "angry", "arrabbiata", "anger" -> FaceMood.ANGRY
        "furious", "furiosa", "rage" -> FaceMood.FURIOUS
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
                            mood == FaceMood.ANGRY -> "SONO IRRITATA"
                            mood == FaceMood.FURIOUS -> "SONO MOLTO ARRABBIATA"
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
                    TextButton(onClick = { showCameraPanel = !showCameraPanel }) {
                        Text(
                            if (showCameraPanel) "Torna al volto" else "Mostra qualcosa a Juanita",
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

private enum class FaceMood { CALM, ATTENTIVE, THINKING, SPEAKING, CURIOUS, SURPRISED, DELIGHTED, ANGRY, FURIOUS }

@Composable
private fun ExpressiveFace(
    isMasculine: Boolean,
    mood: FaceMood,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live-face")
    val blink by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 125, delayMillis = 2800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eye-blink"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(1900), RepeatMode.Reverse),
        label = "face-breathing"
    )
    val talk by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(260), RepeatMode.Reverse),
        label = "mouth-speaking"
    )
    val flame by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
        label = "anger-flame"
    )
    val gazeX by transition.animateFloat(
        initialValue = -0.035f,
        targetValue = 0.035f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "eye-gaze"
    )
    val gazeY by transition.animateFloat(
        initialValue = 0.018f,
        targetValue = -0.018f,
        animationSpec = infiniteRepeatable(tween(1700), RepeatMode.Reverse),
        label = "eye-gaze-vertical"
    )

    val baseColor = if (isMasculine) Color(0xFF9CC7E8) else Color(0xFFE8B7C7)
    val targetFaceColor = when (mood) {
        FaceMood.DELIGHTED -> Color(0xFFFF78B7)
        FaceMood.ANGRY -> Color(0xFFFF875C)
        FaceMood.FURIOUS -> Color(0xFFFF542E)
        else -> baseColor
    }
    val faceColor by animateColorAsState(
        targetValue = targetFaceColor,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "face-expression-color"
    )
    val targetEyeScale = when (mood) {
        FaceMood.THINKING -> 0.62f
        FaceMood.SURPRISED -> 1.28f
        FaceMood.CURIOUS -> 0.92f
        FaceMood.ATTENTIVE -> 1.08f
        FaceMood.DELIGHTED -> 0.78f
        FaceMood.ANGRY, FaceMood.FURIOUS -> 0.62f
        else -> 1f
    }
    val eyeScale by animateFloatAsState(
        targetValue = targetEyeScale,
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "face-eye-expression"
    )
    val speakingAmount by animateFloatAsState(
        targetValue = if (isSpeaking) 1f else 0f,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "face-speaking-transition"
    )
    val mouthDropTarget = when (mood) {
        FaceMood.DELIGHTED -> -0.13f
        FaceMood.ANGRY, FaceMood.FURIOUS -> 0.08f
        FaceMood.THINKING -> -0.012f
        FaceMood.CURIOUS -> 0.012f
        FaceMood.SURPRISED -> 0f
        else -> -0.025f
    }
    val animatedMouthDrop by animateFloatAsState(
        targetValue = mouthDropTarget,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "face-mouth-expression"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val unit = min(size.width, size.height)
            val cx = size.width / 2f
            val cy = size.height / 2f
            val spacing = unit * 0.27f
            val eyeY = cy - unit * 0.12f
            val eyeW = unit * 0.14f * breathe
            val eyeH = unit * 0.18f * eyeScale * blink.coerceIn(0.06f, 1f)
            val pupilShiftY = when (mood) {
                FaceMood.THINKING -> -unit * 0.035f
                FaceMood.ATTENTIVE -> unit * 0.012f
                FaceMood.SURPRISED -> -unit * 0.012f
                else -> unit * gazeY
            }
            val stroke = unit * if (isMasculine) 0.018f else 0.015f

            if (mood == FaceMood.DELIGHTED) {
                // Hearts are continuously drawn and gently pulse instead of flashing on/off.
                listOf(-1f, 1f).forEach { side ->
                    val center = Offset(cx + side * spacing, eyeY)
                    drawHeart(center, unit * 0.115f * breathe, faceColor, stroke)
                }
            } else {
                listOf(-1f, 1f).forEach { side ->
                    val center = Offset(cx + side * spacing, eyeY)
                    if (mood == FaceMood.ANGRY || mood == FaceMood.FURIOUS) {
                        val slant = if (side < 0f) 1f else -1f
                        drawLine(
                            faceColor,
                            Offset(center.x - eyeW * 0.62f, center.y - eyeH * 0.55f * slant),
                            Offset(center.x + eyeW * 0.62f, center.y + eyeH * 0.45f * slant),
                            stroke * 1.7f,
                            cap = StrokeCap.Round
                        )
                        drawArc(
                            color = faceColor,
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(center.x - eyeW / 2f, center.y - eyeH / 2f),
                            size = Size(eyeW, eyeH),
                            style = Stroke(stroke * 1.4f, cap = StrokeCap.Round)
                        )
                    } else {
                        // Lumo-inspired expressive eye rig: almond-shaped lids, brows,
                        // irises and highlights instead of two plain oval outlines.
                        val eyePath = Path().apply {
                            moveTo(center.x - eyeW / 2f, center.y)
                            cubicTo(
                                center.x - eyeW * 0.20f, center.y - eyeH * 0.68f,
                                center.x + eyeW * 0.20f, center.y - eyeH * 0.68f,
                                center.x + eyeW / 2f, center.y
                            )
                            cubicTo(
                                center.x + eyeW * 0.20f, center.y + eyeH * 0.62f,
                                center.x - eyeW * 0.20f, center.y + eyeH * 0.62f,
                                center.x - eyeW / 2f, center.y
                            )
                            close()
                        }
                        drawPath(eyePath, faceColor, style = Stroke(width = stroke, cap = StrokeCap.Round))

                        val brow = Path().apply {
                            val outerX = center.x - side * eyeW * 0.56f
                            val innerX = center.x + side * eyeW * 0.48f
                            val browY = center.y - eyeH * 0.78f
                            when (mood) {
                                FaceMood.ANGRY, FaceMood.FURIOUS -> {
                                    moveTo(outerX, browY - eyeH * 0.12f)
                                    quadraticTo(center.x, browY + eyeH * 0.16f, innerX, browY + eyeH * 0.32f)
                                }
                                FaceMood.SURPRISED -> {
                                    moveTo(outerX, browY - eyeH * 0.34f)
                                    quadraticTo(center.x, browY - eyeH * 0.48f, innerX, browY - eyeH * 0.30f)
                                }
                                FaceMood.CURIOUS -> {
                                    val lift = if (side > 0f) eyeH * 0.28f else 0f
                                    moveTo(outerX, browY - lift)
                                    quadraticTo(center.x, browY - eyeH * 0.18f - lift, innerX, browY)
                                }
                                FaceMood.THINKING -> {
                                    moveTo(outerX, browY + eyeH * 0.08f)
                                    quadraticTo(center.x, browY - eyeH * 0.20f, innerX, browY + eyeH * 0.05f)
                                }
                                else -> {
                                    moveTo(outerX, browY)
                                    quadraticTo(center.x, browY - eyeH * 0.18f, innerX, browY)
                                }
                            }
                        }
                        drawPath(brow, faceColor, style = Stroke(stroke * 1.65f, cap = StrokeCap.Round))

                        if (blink > 0.35f) {
                            val pupil = Offset(
                                center.x + unit * gazeX * if (mood == FaceMood.THINKING) 1.8f else 1f,
                                center.y + pupilShiftY
                            )
                            val irisRadius = unit * 0.030f
                            drawCircle(faceColor, irisRadius, pupil)
                            drawCircle(Color.Black, irisRadius * 0.48f, pupil)
                            drawCircle(Color.White, irisRadius * 0.28f,
                                Offset(pupil.x - irisRadius * 0.30f, pupil.y - irisRadius * 0.32f))
                        }
                        // Upper eyelid crease and lower lash accents make the eyes read
                        // as expressive features rather than static outlined circles.
                        if (mood == FaceMood.DELIGHTED || mood == FaceMood.THINKING) {
                            val lid = Path().apply {
                                moveTo(center.x - eyeW * 0.46f, center.y - eyeH * 0.02f)
                                quadraticTo(center.x, center.y + eyeH * 0.34f, center.x + eyeW * 0.46f, center.y - eyeH * 0.02f)
                            }
                            drawPath(lid, faceColor, style = Stroke(stroke * 1.25f, cap = StrokeCap.Round))
                        }
                        if (mood == FaceMood.ATTENTIVE || mood == FaceMood.SURPRISED) {
                            val lowerLash = Path().apply {
                                moveTo(center.x - eyeW * 0.34f, center.y + eyeH * 0.38f)
                                quadraticTo(center.x, center.y + eyeH * 0.68f, center.x + eyeW * 0.34f, center.y + eyeH * 0.38f)
                            }
                            drawPath(lowerLash, faceColor, style = Stroke(stroke * 0.8f, cap = StrokeCap.Round))
                        }
                    }
                }
            }

            if (mood == FaceMood.FURIOUS) {
                // Stylised animated flame tongues above the eyes; decorative, not a fire effect.
                listOf(-1f, 1f).forEach { side ->
                    val x = cx + side * spacing
                    val top = eyeY - unit * 0.20f * flame
                    val flamePath = Path().apply {
                        moveTo(x - unit * 0.055f, eyeY - unit * 0.03f)
                        quadraticTo(x - unit * 0.10f, top, x, top - unit * 0.045f)
                        quadraticTo(x + unit * 0.09f, top, x + unit * 0.055f, eyeY - unit * 0.03f)
                    }
                    drawPath(flamePath, faceColor, style = Stroke(stroke * 1.8f, cap = StrokeCap.Round))
                }
            }

            val mouthWidth = unit * 0.22f
            val mouthY = cy + unit * 0.18f
            if (mood == FaceMood.DELIGHTED || mood == FaceMood.ATTENTIVE) {
                val cheekColor = Color(0x66FF86A8)
                drawCircle(cheekColor, unit * 0.035f, Offset(cx - unit * 0.29f, cy + unit * 0.10f))
                drawCircle(cheekColor, unit * 0.035f, Offset(cx + unit * 0.29f, cy + unit * 0.10f))
            }
            val mouth = Path()
            // Blend mouth opening and curve across mood changes instead of snapping
            // between unrelated shapes. The speaking pulse is transcript-timed, not phoneme sync.
            val openHeight = unit * (0.025f + 0.075f * talk) * speakingAmount
            if (speakingAmount > 0.015f) {
                drawOval(
                    color = faceColor,
                    topLeft = Offset(cx - mouthWidth * 0.34f, mouthY - openHeight / 2f),
                    size = Size(mouthWidth * 0.68f, openHeight.coerceAtLeast(unit * 0.008f)),
                    style = Stroke(stroke * 1.5f)
                )
            }
            if (speakingAmount < 0.985f) {
                val curveAlpha = (1f - speakingAmount).coerceIn(0f, 1f)
                mouth.moveTo(cx - mouthWidth / 2f, mouthY)
                mouth.quadraticTo(
                    cx,
                    mouthY + unit * animatedMouthDrop * curveAlpha,
                    cx + mouthWidth / 2f,
                    mouthY
                )
                drawPath(mouth, faceColor, style = Stroke(stroke * 1.5f, cap = StrokeCap.Round))
                if (mood == FaceMood.SURPRISED) {
                    drawOval(
                        color = faceColor,
                        topLeft = Offset(cx - mouthWidth * 0.16f, mouthY - unit * 0.035f),
                        size = Size(mouthWidth * 0.32f, unit * 0.075f),
                        style = Stroke(stroke * 1.5f)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeart(
    center: Offset,
    radius: Float,
    color: Color,
    stroke: Float
) {
    val path = Path().apply {
        moveTo(center.x, center.y + radius * 0.82f)
        cubicTo(
            center.x - radius * 1.45f, center.y - radius * 0.05f,
            center.x - radius * 0.72f, center.y - radius * 1.15f,
            center.x, center.y - radius * 0.48f
        )
        cubicTo(
            center.x + radius * 0.72f, center.y - radius * 1.15f,
            center.x + radius * 1.45f, center.y - radius * 0.05f,
            center.x, center.y + radius * 0.82f
        )
    }
    drawPath(path, color, style = Stroke(stroke * 1.7f, cap = StrokeCap.Round))
}
