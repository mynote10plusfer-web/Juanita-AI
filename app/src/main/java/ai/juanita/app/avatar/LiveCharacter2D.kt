package ai.juanita.app.avatar

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.min
import kotlin.math.sin

/**
 * Reliable native Compose renderer for the Live face.
 *
 * The OpenBone prototype remains in the project for later validation, but the
 * active call UI deliberately uses this self-contained renderer so a rig/asset
 * loading issue can never leave the user with a blank black call screen.
 */
@Composable
fun LiveCharacter2D(
    isMasculine: Boolean,
    mood: String,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live-face")
    val breath by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2100), RepeatMode.Reverse),
        label = "breath"
    )
    val motionEngine = remember { LiveFaceMotionEngine() }
    var motion by remember { mutableStateOf(LiveFaceMotionEngine.State()) }
    LaunchedEffect(motionEngine, isSpeaking) {
        var firstFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (firstFrameNanos == 0L) firstFrameNanos = frameNanos
                val elapsedMs = (frameNanos - firstFrameNanos).coerceAtLeast(0L) / 1_000_000L
                motion = motionEngine.step(elapsedMs, speaking = isSpeaking)
            }
        }
    }
    val m = mood.lowercase()
    val angry = m == "angry" || m == "furious"
    val delighted = m == "delighted" || m == "happy"
    val surprised = m == "surprised"
    val thinking = m == "thinking"
    val curious = m == "curious"
    val affectionate = m == "affectionate"
    val perplexed = m == "perplexed"
    val disappointed = m == "disappointed" || m == "sad"
    val concerned = m == "concerned"
    val embarrassed = m == "embarrassed"
    val eyeExpression by animateFloatAsState(
        targetValue = when {
            surprised -> 1.22f
            angry -> 0.78f
            thinking -> 0.88f
            curious -> 1.08f
            perplexed -> 0.96f
            concerned -> 0.92f
            else -> 1f
        },
        animationSpec = tween(260),
        label = "eye-expression"
    )
    val browLift by animateFloatAsState(
        targetValue = when {
            surprised -> -11f
            angry -> 7f
            thinking -> -4f
            curious -> -7f
            perplexed -> -5f
            concerned -> -7f
            disappointed -> 5f
            delighted || affectionate -> -3f
            else -> 0f
        },
        animationSpec = tween(280),
        label = "brow-expression"
    )
    val smile by animateFloatAsState(
        targetValue = when {
            delighted || affectionate -> 1f
            embarrassed -> 0.45f
            angry -> -0.75f
            disappointed -> -0.55f
            else -> 0f
        },
        animationSpec = tween(320),
        label = "mouth-expression"
    )
    Canvas(modifier = modifier) {
        val scale = min(size.width / 320f, size.height / 390f).coerceAtLeast(0.1f)
        val dx = (size.width - 320f * scale) / 2f
        val dy = (size.height - 390f * scale) / 2f
        withTransform({
            translate(dx, dy)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            val skin = if (isMasculine) Color(0xFFD6A783) else Color(0xFFE7B99E)
            val skinShadow = if (isMasculine) Color(0xFFB77F62) else Color(0xFFC98E79)
            val hair = if (isMasculine) Color(0xFF302820) else Color(0xFF34231F)
            val eyeWhite = Color(0xFFFFF8F1)
            val iris = if (isMasculine) Color(0xFF594638) else Color(0xFF684333)
            val ink = Color(0xFF29201F)
            val gold = Color(0xFFE4BD69)
            val eyeOpen = (motion.blink * eyeExpression).coerceIn(0.06f, 1.28f)
            val eyeY = 166f
            val eyeHeight = 24f * eyeOpen
            val mouthOpen = if (isSpeaking) (0.08f + motion.mouthOpen * 0.72f) else when {
                surprised -> 0.48f
                delighted -> 0.16f
                angry -> 0.06f
                else -> 0.025f
            }

            // Neck and shoulders keep the face grounded without making it cartoon-like.
            drawRoundRect(skinShadow, Offset(132f, 294f + breath * 1.2f), Size(56f, 72f), androidx.compose.ui.geometry.CornerRadius(18f))
            drawOval(Color(0xFF17191E), Offset(55f, 326f), Size(210f, 95f))
            val shoulderPath = Path().apply {
                moveTo(112f, 326f); quadraticTo(160f, 302f, 208f, 326f)
                lineTo(266f, 390f); lineTo(54f, 390f); close()
            }
            drawPath(shoulderPath, if (isMasculine) Color(0xFF343B46) else Color(0xFF3B3445))

            // Ears and face silhouette.
            drawOval(skinShadow, Offset(75f, 166f), Size(28f, 55f))
            drawOval(skinShadow, Offset(217f, 166f), Size(28f, 55f))
            drawOval(skin, Offset(84f, 62f + breath), Size(152f, 248f))
            drawOval(Color(0x14FFFFFF), Offset(96f, 76f), Size(128f, 218f))

            // Hair cap and side locks.
            val hairPath = Path().apply {
                moveTo(83f, 163f); cubicTo(68f, 76f, 104f, 35f, 160f, 36f)
                cubicTo(222f, 35f, 251f, 83f, 237f, 165f)
                cubicTo(222f, 130f, 218f, 103f, 203f, 91f)
                cubicTo(171f, 116f, 123f, 112f, 96f, 145f)
                close()
            }
            drawPath(hairPath, hair)
            drawOval(hair, Offset(78f, 122f), Size(20f, 112f))
            drawOval(hair, Offset(222f, 122f), Size(20f, 112f))
            if (!isMasculine) {
                val fringe = Path().apply {
                    moveTo(87f, 120f); cubicTo(104f, 48f, 185f, 42f, 229f, 105f)
                    cubicTo(194f, 91f, 168f, 118f, 137f, 105f)
                    cubicTo(118f, 101f, 104f, 111f, 87f, 120f); close()
                }
                drawPath(fringe, hair)
            }

            // Cheek warmth, subtle and only when appropriate.
            if (delighted || affectionate || embarrassed) {
                val blush = if (embarrassed) Color(0x66D86D72) else Color(0x44D97870)
                drawOval(blush, Offset(99f, 216f), Size(34f, 13f))
                drawOval(blush, Offset(187f, 216f), Size(34f, 13f))
            }

            // Brows: their angle and height carry most of the readable emotion.
            val browStroke = Stroke(width = 5.5f, cap = StrokeCap.Round)
            val leftBrow = Path().apply {
                if (angry) { moveTo(108f, 132f); quadraticTo(128f, 119f + browLift, 146f, 137f + browLift) }
                else if (surprised) { moveTo(108f, 119f); quadraticTo(128f, 108f + browLift, 146f, 119f + browLift) }
                else if (thinking || curious) { moveTo(108f, 128f); quadraticTo(126f, 113f + browLift, 146f, 127f + browLift) }
                else { moveTo(108f, 128f); quadraticTo(127f, 120f + browLift, 146f, 128f + browLift) }
            }
            val rightBrow = Path().apply {
                if (angry) { moveTo(174f, 137f); quadraticTo(193f, 119f + browLift, 212f, 132f + browLift) }
                else if (surprised) { moveTo(174f, 119f); quadraticTo(194f, 108f + browLift, 212f, 119f + browLift) }
                else if (curious) { moveTo(174f, 123f); quadraticTo(194f, 110f + browLift, 212f, 126f + browLift) }
                else { moveTo(174f, 128f); quadraticTo(193f, 120f + browLift, 212f, 128f + browLift) }
            }
            drawPath(leftBrow, ink, style = browStroke)
            drawPath(rightBrow, ink, style = browStroke)

            // Almond-shaped eyes, irises, pupils and catchlights.
            listOf(126f, 194f).forEachIndexed { index, cx ->
                val eye = Path().apply {
                    moveTo(cx - 23f, eyeY)
                    quadraticTo(cx, eyeY - eyeHeight, cx + 23f, eyeY)
                    quadraticTo(cx, eyeY + eyeHeight * 0.78f, cx - 23f, eyeY)
                    close()
                }
                drawPath(eye, eyeWhite)
                if (eyeOpen > 0.16f) {
                    val gaze = when {
                        thinking -> if (index == 0) -3f else -2f
                        curious -> if (index == 0) 3f else 4f
                        else -> 0f
                    }
                    drawCircle(iris, 9.5f * eyeOpen, Offset(cx + gaze + motion.gazeX * 190f, eyeY + 1f + motion.gazeY * 190f))
                    drawCircle(ink, 5f * eyeOpen, Offset(cx + gaze + motion.gazeX * 190f, eyeY + 1f + motion.gazeY * 190f))
                    drawCircle(Color.White, 2.8f * eyeOpen, Offset(cx + gaze + motion.gazeX * 190f - 3f, eyeY - 4f + motion.gazeY * 190f))
                }
                val lid = Path().apply {
                    moveTo(cx - 23f, eyeY); quadraticTo(cx, eyeY - eyeHeight, cx + 23f, eyeY)
                }
                drawPath(lid, ink, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
            }

            // Nose bridge and soft tip.
            val nose = Path().apply {
                moveTo(160f, 174f); quadraticTo(153f, 202f, 149f, 211f)
                quadraticTo(160f, 220f, 171f, 211f)
            }
            drawPath(nose, skinShadow.copy(alpha = 0.78f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
            drawLine(skinShadow.copy(alpha = 0.65f), Offset(153f, 214f), Offset(158f, 216f), strokeWidth = 1.8f)
            drawLine(skinShadow.copy(alpha = 0.65f), Offset(162f, 216f), Offset(167f, 214f), strokeWidth = 1.8f)

            // Mouth changes shape with mood and with the Live speaking signal.
            val mouth = Path().apply {
                if (mouthOpen > 0.12f) {
                    moveTo(137f, 250f)
                    quadraticTo(160f, 250f - mouthOpen * 12f, 183f, 250f)
                    quadraticTo(160f, 258f + mouthOpen * 25f, 137f, 250f)
                    close()
                } else if (angry) {
                    moveTo(139f, 257f); quadraticTo(160f, 249f, 181f, 257f)
                } else {
                    val smileDepth = 259f - (smile * 13f)
                    moveTo(139f, 254f)
                    quadraticTo(160f, smileDepth, 181f, 254f)
                }
            }
            if (mouthOpen > 0.12f) drawPath(mouth, Color(0xFF632F35))
            drawPath(mouth, if (mouthOpen > 0.12f) Color(0xFF8F4A4D) else ink, style = Stroke(width = 3f, cap = StrokeCap.Round))
            if (mouthOpen > 0.12f) {
                drawArc(Color(0xFFFFD8CF), 8f, 164f, false, Offset(143f, 251f), Size(34f, 8f), style = Stroke(width = 2f))
            }

            // Small gold glint gives the face a consistent visual anchor.
            drawCircle(gold.copy(alpha = 0.65f), 2.2f, Offset(160f, 288f))
        }
    }
}
