package ai.juanita.app.avatar

import androidx.compose.animation.core.animateFloatAsState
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

/**
 * Lumo-inspired digital display face: pure black screen, luminous eyes and a
 * separately expressive mouth. No human head, skin, hair, nose or body.
 * Motion is visual-only; mouth movement is approximate, not phoneme-synchronised.
 */
@Composable
fun LiveCharacter2D(
    isMasculine: Boolean,
    mood: String,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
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
    val happy = m == "delighted" || m == "happy" || m == "affectionate"
    val angry = m == "angry" || m == "furious"
    val sad = m == "sad" || m == "disappointed" || m == "concerned"
    val surprised = m == "surprised"
    val curious = m == "curious" || m == "perplexed"
    val thinking = m == "thinking"
    val embarrassed = m == "embarrassed"
    val attentive = m == "attentive" || m == "calm"

    val eyeScale by animateFloatAsState(
        targetValue = when {
            surprised -> 1.28f
            happy -> 0.72f
            angry -> 0.68f
            sad -> 0.82f
            thinking -> 0.88f
            curious -> 1.12f
            embarrassed -> 0.78f
            else -> 1f
        },
        animationSpec = tween(220),
        label = "digital-eye-scale"
    )
    val eyeTilt by animateFloatAsState(
        targetValue = when {
            angry -> 0.22f
            sad -> -0.10f
            curious -> 0.08f
            else -> 0f
        },
        animationSpec = tween(240),
        label = "digital-eye-tilt"
    )
    val mouthSmile by animateFloatAsState(
        targetValue = when {
            happy -> 1f
            embarrassed -> 0.45f
            sad -> -0.85f
            angry -> -1f
            curious -> 0.1f
            else -> 0f
        },
        animationSpec = tween(260),
        label = "digital-mouth-expression"
    )

    // Juanita uses a vivid ice-blue glow; José a slightly cooler cyan.
    val glow = if (isMasculine) Color(0xFF55E8FF) else Color(0xFF62B8FF)
    val bright = if (isMasculine) Color(0xFFB7F8FF) else Color(0xFFD8F0FF)
    val dark = Color(0xFF02050B)

    Canvas(modifier = modifier) {
        val scale = min(size.width / 360f, size.height / 270f).coerceAtLeast(0.1f)
        val dx = (size.width - 360f * scale) / 2f
        val dy = (size.height - 270f * scale) / 2f
        withTransform({
            translate(dx, dy)
            scale(scale, scale, pivot = Offset.Zero)
        }) {
            // The whole component is a black digital display, not a human face.
            drawRoundRect(
                color = Color(0xFF010207),
                topLeft = Offset(5f, 5f),
                size = Size(350f, 260f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(34f)
            )
            drawRoundRect(
                color = glow.copy(alpha = 0.10f),
                topLeft = Offset(6f, 6f),
                size = Size(348f, 258f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(33f),
                style = Stroke(width = 1.2f)
            )

            val blink = motion.blink.coerceIn(0.06f, 1f)
            val leftX = 112f + motion.gazeX * 100f
            val rightX = 248f + motion.gazeX * 100f
            val eyeY = 108f + motion.gazeY * 55f
            val radiusX = 39f * eyeScale
            val radiusY = 43f * eyeScale * blink

            fun drawRoundEye(cx: Float, tilt: Float) {
                val center = Offset(cx, eyeY)
                // Soft neon halo, layered to avoid requiring bitmap blur effects.
                drawCircle(glow.copy(alpha = 0.07f), radiusX * 1.55f, center)
                drawCircle(glow.copy(alpha = 0.13f), radiusX * 1.30f, center)
                val eyePath = Path().apply {
                    moveTo(cx - radiusX, eyeY)
                    quadraticTo(cx - radiusX * 0.82f, eyeY - radiusY * (1f - tilt), cx, eyeY - radiusY)
                    quadraticTo(cx + radiusX * 0.88f, eyeY - radiusY * (1f + tilt), cx + radiusX, eyeY)
                    quadraticTo(cx + radiusX * 0.78f, eyeY + radiusY, cx, eyeY + radiusY)
                    quadraticTo(cx - radiusX * 0.82f, eyeY + radiusY * (1f - tilt), cx - radiusX, eyeY)
                    close()
                }
                drawPath(eyePath, glow)
                drawPath(eyePath, bright.copy(alpha = 0.82f), style = Stroke(width = 2.2f))
                // Dark pupil with a strong catchlight, like the supplied Lumo reference.
                val pupil = radiusX * 0.58f
                drawCircle(dark, pupil, center)
                drawCircle(Color(0xFF07111D), pupil * 0.82f, Offset(cx + 2f, eyeY + 2f))
                drawCircle(Color.White.copy(alpha = 0.94f), radiusX * 0.105f, Offset(cx - pupil * 0.42f, eyeY - pupil * 0.48f))
                drawCircle(bright.copy(alpha = 0.72f), radiusX * 0.045f, Offset(cx + pupil * 0.42f, eyeY + pupil * 0.30f))
            }

            if (happy && !isSpeaking) {
                // Happy closed crescent eyes.
                listOf(leftX, rightX).forEach { cx ->
                    drawCircle(glow.copy(alpha = 0.07f), 44f, Offset(cx, eyeY))
                    val arc = Path().apply {
                        moveTo(cx - 34f, eyeY + 8f)
                        quadraticTo(cx, eyeY - 37f, cx + 34f, eyeY + 8f)
                    }
                    drawPath(arc, glow, style = Stroke(width = 11f, cap = StrokeCap.Round))
                    drawPath(arc, bright.copy(alpha = 0.9f), style = Stroke(width = 2f, cap = StrokeCap.Round))
                }
            } else if (angry) {
                // Narrow, inward-slanting eyes; the shape itself carries the anger.
                listOf(leftX, rightX).forEachIndexed { index, cx ->
                    val sign = if (index == 0) 1f else -1f
                    val path = Path().apply {
                        moveTo(cx - 38f, eyeY - 3f * sign)
                        quadraticTo(cx, eyeY - 29f, cx + 38f, eyeY + 3f * sign)
                        quadraticTo(cx, eyeY + 18f, cx - 38f, eyeY - 3f * sign)
                        close()
                    }
                    drawCircle(glow.copy(alpha = 0.10f), 48f, Offset(cx, eyeY))
                    drawPath(path, glow)
                    drawCircle(dark, 13f, Offset(cx, eyeY))
                    drawCircle(Color.White.copy(alpha = 0.9f), 3f, Offset(cx - 7f, eyeY - 7f))
                }
            } else if (sad) {
                listOf(leftX, rightX).forEachIndexed { index, cx ->
                    val arc = Path().apply {
                        moveTo(cx - 34f, eyeY - 12f)
                        quadraticTo(cx, eyeY + 34f, cx + 34f, eyeY - 12f)
                    }
                    drawCircle(glow.copy(alpha = 0.06f), 45f, Offset(cx, eyeY))
                    drawPath(arc, glow, style = Stroke(width = 10f, cap = StrokeCap.Round))
                }
            } else {
                drawRoundEye(leftX, eyeTilt)
                drawRoundEye(rightX, -eyeTilt)
            }

            // Expressive mouth: smile, frown, surprise, concern or live speech.
            val mouthCenter = Offset(180f, 202f)
            val speechOpen = if (isSpeaking) (0.10f + motion.mouthOpen * 0.82f).coerceIn(0.10f, 0.92f) else 0f
            when {
                isSpeaking || surprised -> {
                    val open = if (surprised && !isSpeaking) 0.78f else speechOpen
                    val w = if (surprised) 17f else 12f + open * 13f
                    val h = if (surprised) 24f else 4f + open * 22f
                    drawOval(glow.copy(alpha = 0.10f), Offset(180f - w * 1.8f, 202f - h * 1.8f), Size(w * 3.6f, h * 3.6f))
                    drawOval(glow, Offset(180f - w, 202f - h), Size(w * 2f, h * 2f))
                    drawOval(dark, Offset(180f - w * 0.55f, 202f - h * 0.62f), Size(w * 1.1f, h * 1.25f))
                    drawArc(bright.copy(alpha = 0.9f), 195f, 150f, false, Offset(180f - w * 0.72f, 202f - h * 0.70f), Size(w * 1.44f, h * 0.72f), style = Stroke(width = 1.8f))
                }
                angry -> {
                    val frown = Path().apply {
                        moveTo(143f, 205f); quadraticTo(180f, 181f, 217f, 205f)
                    }
                    drawPath(frown, glow, style = Stroke(width = 8f, cap = StrokeCap.Round))
                    drawPath(frown, bright.copy(alpha = 0.85f), style = Stroke(width = 2f, cap = StrokeCap.Round))
                }
                sad -> {
                    val frown = Path().apply {
                        moveTo(145f, 207f); quadraticTo(180f, 177f, 215f, 207f)
                    }
                    drawPath(frown, glow, style = Stroke(width = 8f, cap = StrokeCap.Round))
                }
                happy || embarrassed -> {
                    val smile = Path().apply {
                        moveTo(139f, 190f); quadraticTo(180f, 229f, 221f, 190f)
                    }
                    drawPath(smile, glow.copy(alpha = 0.14f), style = Stroke(width = 15f, cap = StrokeCap.Round))
                    drawPath(smile, glow, style = Stroke(width = 8f, cap = StrokeCap.Round))
                    drawPath(smile, bright.copy(alpha = 0.85f), style = Stroke(width = 2f, cap = StrokeCap.Round))
                }
                curious || thinking -> {
                    drawLine(glow, Offset(158f, 202f), Offset(202f, 202f), strokeWidth = 7f, cap = StrokeCap.Round)
                    drawCircle(bright, 2.5f, Offset(180f, 202f))
                }
                else -> {
                    val neutral = Path().apply {
                        moveTo(151f, 202f); quadraticTo(180f, 207f + mouthSmile * 5f, 209f, 202f)
                    }
                    drawPath(neutral, glow, style = Stroke(width = 7f, cap = StrokeCap.Round))
                    drawPath(neutral, bright.copy(alpha = 0.8f), style = Stroke(width = 1.8f, cap = StrokeCap.Round))
                }
            }

            // Tiny status glint under the mouth; no text is baked into the face.
            drawCircle(glow.copy(alpha = if (attentive) 0.65f else 0.30f), 2f, Offset(180f, 239f))
        }
    }
}
