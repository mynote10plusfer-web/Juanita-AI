package ai.juanita.app.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.Curve
import com.openbone.runtime.data.DocumentLoader
import kotlin.math.min

/**
 * OLED face driven by the OpenBone animation runtime.
 *
 * OpenBone owns the rig, bones, clip interpolation and expression changes.
 * Compose Canvas is only the renderer for OpenBone's generic triangle draw-list;
 * it contains no hand-authored emotion geometry or expression-specific drawing.
 * The two character rigs are original, image-free vector assets.
 */
@Composable
fun LiveCharacter2D(
    isMasculine: Boolean,
    mood: String,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val assetName = if (isMasculine) "characters/jose_oled.obone" else "characters/juanita_oled.obone"
    val instance = remember(assetName) {
        val bytes = context.assets.open(assetName).use { it.readBytes() }
        OpenBoneInstance(DocumentLoader.load(bytes), null)
    }
    var drawItems by remember(instance) { mutableStateOf(instance.drawList().toList()) }
    val motionEngine = remember(instance) { LiveFaceMotionEngine() }
    val currentSpeaking by rememberUpdatedState(isSpeaking)
    var motion by remember(instance) { mutableStateOf(LiveFaceMotionEngine.State()) }

    DisposableEffect(instance) {
        onDispose { instance.dispose() }
    }

    val moodName = when (mood.lowercase()) {
        "happy", "felice" -> "delighted"
        "love", "tender", "affetto" -> "affectionate"
        "irritated", "irritata" -> "annoyed"
        "laugh", "laughter", "ridendo" -> "laughing"
        "confused", "confusa" -> "perplexed"
        "delusa", "deluso" -> "disappointed"
        "triste" -> "sad"
        "preoccupata", "preoccupato" -> "concerned"
        "speaking" -> "calm"
        else -> mood.lowercase()
    }.takeIf { candidate -> instance.doc.animations.any { it.name == candidate } } ?: "calm"

    LaunchedEffect(instance, moodName, isSpeaking) {
        val requested = if (isSpeaking) "${moodName}_speaking" else moodName
        val animation = requested.takeIf { name -> instance.doc.animations.any { it.name == name } }
            ?: if (isSpeaking) "calm_speaking" else "calm"
        // A 460 ms eased cross-fade blends the previous facial pose into the next one.
        instance.animationState.setAnimation(
            0,
            animation,
            true,
            0.46,
            Curve.bezier(0.22, 1.0, 0.36, 1.0)
        )
    }

    LaunchedEffect(instance, motionEngine) {
        var previousFrame = 0L
        var firstFrame = 0L
        while (true) {
            withFrameNanos { frame ->
                if (firstFrame == 0L) firstFrame = frame
                val delta = if (previousFrame == 0L) 0.0
                else ((frame - previousFrame) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                previousFrame = frame
                instance.advance(delta)
                val elapsedMs = (frame - firstFrame).coerceAtLeast(0L) / 1_000_000L
                // Blink and tiny gaze shifts are an independent layer; they never replace the mood clip.
                motion = motionEngine.step(elapsedMs, speaking = currentSpeaking)
                drawItems = instance.drawList().toList()
            }
        }
    }

    Canvas(modifier = modifier) {
        drawRect(Color.Black)
        val document = instance.doc
        val artboardWidth = document.width.toFloat().coerceAtLeast(1f)
        val artboardHeight = document.height.toFloat().coerceAtLeast(1f)
        val scale = min(size.width / artboardWidth, size.height / artboardHeight).coerceAtLeast(0.01f)
        val offsetX = (size.width - artboardWidth * scale) / 2f
        val offsetY = (size.height - artboardHeight * scale) / 2f

        fun mapPoint(x: Double, y: Double): Offset = Offset(
            offsetX + (x.toFloat() + document.originX.toFloat()) * scale,
            offsetY + (document.originY.toFloat() - y.toFloat()) * scale
        )

        drawItems.forEach { item ->
            if (item.attachment?.type != "shape" || item.vertices.isEmpty()) return@forEach
            val slotName = item.slot.name()
            val eyePart = slotName.startsWith("eye_") || slotName.startsWith("iris_") ||
                slotName.startsWith("pupil_") || slotName.startsWith("glint_")
            val gazePart = slotName.startsWith("iris_") || slotName.startsWith("pupil_") ||
                slotName.startsWith("glint_")
            val pivotY = item.slot.bone.worldY()
            fun mapAnimatedPoint(x: Double, y: Double): Offset {
                var adjustedX = x
                var adjustedY = y
                val isLeftEye = slotName.endsWith("_l")
                val eyeBlink = if (isLeftEye) motion.blinkLeft else motion.blinkRight
                if (eyePart) {
                    adjustedY = pivotY + (adjustedY - pivotY) * eyeBlink.toDouble()
                }
                if (slotName == "mouth") {
                    // Apply the Lumo-style smoothed mouth envelope to the authored mouth shape.
                    // Keep the pivot fixed so the jaw opens around its center instead of drifting.
                    val openScale = 1.0 + motion.mouthOpen * 1.65
                    adjustedY = pivotY + (adjustedY - pivotY) * openScale
                    adjustedX = item.slot.bone.worldX() + (adjustedX - item.slot.bone.worldX()) * (1.0 + motion.mouthOpen * 0.12)
                }
                if (gazePart) {
                    val gazeX = if (isLeftEye) motion.gazeLeftX else motion.gazeRightX
                    val gazeY = if (isLeftEye) motion.gazeLeftY else motion.gazeRightY
                    adjustedX += gazeX * 80.0
                    adjustedY += gazeY * 70.0
                }
                return mapPoint(adjustedX, adjustedY)
            }
            val vertices = item.vertices
            val indices = item.indices
            if (indices.isNotEmpty()) {
                val fill = rgba(item.color)
                val path = Path()
                var index = 0
                while (index + 2 < indices.size) {
                    val a = indices[index] * 2
                    val b = indices[index + 1] * 2
                    val c = indices[index + 2] * 2
                    if (a + 1 < vertices.size && b + 1 < vertices.size && c + 1 < vertices.size) {
                        val pa = mapAnimatedPoint(vertices[a], vertices[a + 1])
                        val pb = mapAnimatedPoint(vertices[b], vertices[b + 1])
                        val pc = mapAnimatedPoint(vertices[c], vertices[c + 1])
                        path.moveTo(pa.x, pa.y)
                        path.lineTo(pb.x, pb.y)
                        path.lineTo(pc.x, pc.y)
                        path.close()
                    }
                    index += 3
                }
                drawPath(path, fill)
            }

            val stroke = item.stroke
            val outline = stroke?.outline
            if (stroke != null && outline != null && outline.size >= 4) {
                val border = Path()
                var point = 0
                while (point + 1 < outline.size) {
                    val mapped = mapAnimatedPoint(outline[point], outline[point + 1])
                    if (point == 0) border.moveTo(mapped.x, mapped.y) else border.lineTo(mapped.x, mapped.y)
                    point += 2
                }
                border.close()
                drawPath(
                    border,
                    rgba(stroke.color),
                    style = Stroke(width = (stroke.width.toFloat() * scale).coerceAtLeast(0.5f))
                )
            }
        }

        // Separate upper/lower lid contours follow each eye's own blink channel.
        // They are additive overlays: the OpenBone eye, iris and pupil rig remains intact.
        val lidColor = if (isMasculine) Color(0xFF9AF4FF) else Color(0xFFB4DEFF)
        listOf(-64.0 to motion.blinkLeft, 64.0 to motion.blinkRight).forEach { (eyeX, blink) ->
            val upperStart = mapPoint(eyeX - 43.0, 32.0)
            val upperEnd = mapPoint(eyeX + 43.0, 32.0)
            val upperControl1 = mapPoint(eyeX - 23.0, 32.0 + 29.0 * blink)
            val upperControl2 = mapPoint(eyeX + 23.0, 32.0 + 29.0 * blink)
            val upperLid = Path().apply {
                moveTo(upperStart.x, upperStart.y)
                cubicTo(upperControl1.x, upperControl1.y, upperControl2.x, upperControl2.y, upperEnd.x, upperEnd.y)
            }
            drawPath(upperLid, lidColor.copy(alpha = 0.96f), style = Stroke(width = (2.5f * scale).coerceAtLeast(0.7f)))

            val lowerStart = mapPoint(eyeX - 38.0, 29.0)
            val lowerEnd = mapPoint(eyeX + 38.0, 29.0)
            val lowerControl1 = mapPoint(eyeX - 20.0, 29.0 - 17.0 * blink)
            val lowerControl2 = mapPoint(eyeX + 20.0, 29.0 - 17.0 * blink)
            val lowerLid = Path().apply {
                moveTo(lowerStart.x, lowerStart.y)
                cubicTo(lowerControl1.x, lowerControl1.y, lowerControl2.x, lowerControl2.y, lowerEnd.x, lowerEnd.y)
            }
            drawPath(lowerLid, lidColor.copy(alpha = 0.48f), style = Stroke(width = (1.5f * scale).coerceAtLeast(0.5f)))
        }

        // Small animated emotional symbols are independent of the mouth/eye rig.
        val effectAlpha = (0.62f + motion.effectPulse * 0.38f).coerceIn(0f, 1f)
        val effectColor = when (moodName) {
            "delighted", "affectionate", "laughing" -> Color(0xFFFF6B9A)
            "sad", "disappointed", "concerned" -> Color(0xFF69C9FF)
            "embarrassed" -> Color(0xFF8EDCFF)
            "annoyed", "angry", "furious" -> Color(0xFFFF665E)
            "curious", "perplexed" -> Color(0xFFFFD166)
            "surprised" -> Color(0xFFFFE08A)
            else -> Color.Transparent
        }
        if (effectColor != Color.Transparent) {
            val center = mapPoint(112.0, 94.0)
            val symbolSize = (18f * scale).coerceAtLeast(5f)
            when (moodName) {
                "delighted", "affectionate", "laughing" -> {
                    val heart = Path().apply {
                        val p0 = mapPoint(112.0, 56.0)
                        val p1 = mapPoint(92.0, 77.0)
                        val p2 = mapPoint(94.0, 103.0)
                        val p3 = mapPoint(112.0, 91.0)
                        val p4 = mapPoint(130.0, 103.0)
                        val p5 = mapPoint(132.0, 77.0)
                        moveTo(p0.x, p0.y)
                        cubicTo(mapPoint(91.0, 70.0).x, mapPoint(91.0, 70.0).y, p1.x, p1.y, p2.x, p2.y)
                        cubicTo(mapPoint(101.0, 112.0).x, mapPoint(101.0, 112.0).y, p3.x, p3.y, p3.x, p3.y)
                        cubicTo(mapPoint(121.0, 112.0).x, mapPoint(121.0, 112.0).y, p4.x, p4.y, p5.x, p5.y)
                        cubicTo(mapPoint(145.0, 60.0).x, mapPoint(145.0, 60.0).y, p0.x, p0.y, p0.x, p0.y)
                        close()
                    }
                    drawPath(heart, effectColor.copy(alpha = effectAlpha))
                    drawCircle(Color.White.copy(alpha = effectAlpha * 0.7f), radius = symbolSize * 0.13f, center = Offset(center.x - symbolSize * 0.25f, center.y - symbolSize * 0.35f))
                }
                "sad", "disappointed", "concerned" -> {
                    val tear = Path().apply {
                        val top = mapPoint(112.0, 32.0)
                        val left = mapPoint(101.0, 10.0)
                        val bottom = mapPoint(112.0, 2.0)
                        val right = mapPoint(123.0, 10.0)
                        moveTo(top.x, top.y)
                        cubicTo(left.x, left.y, left.x, left.y, bottom.x, bottom.y)
                        cubicTo(right.x, right.y, right.x, right.y, top.x, top.y)
                        close()
                    }
                    drawPath(tear, effectColor.copy(alpha = effectAlpha))
                }
                "embarrassed" -> {
                    drawCircle(effectColor.copy(alpha = effectAlpha), radius = symbolSize * 0.32f, center = center)
                    drawCircle(Color.White.copy(alpha = effectAlpha * 0.8f), radius = symbolSize * 0.10f, center = Offset(center.x - symbolSize * 0.10f, center.y - symbolSize * 0.12f))
                }
                "annoyed", "angry", "furious" -> {
                    val mark = Path().apply {
                        val points = listOf(Offset(center.x - symbolSize, center.y - symbolSize * 0.5f), Offset(center.x - symbolSize * 0.25f, center.y - symbolSize * 0.2f), Offset(center.x, center.y - symbolSize), Offset(center.x + symbolSize * 0.15f, center.y - symbolSize * 0.12f), Offset(center.x + symbolSize, center.y + symbolSize * 0.2f))
                        moveTo(points.first().x, points.first().y)
                        points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(mark, effectColor.copy(alpha = effectAlpha), style = Stroke(width = (3.2f * scale).coerceAtLeast(1f)))
                }
                "curious", "perplexed" -> {
                    val question = Path().apply {
                        moveTo(center.x - symbolSize * 0.55f, center.y - symbolSize * 0.35f)
                        cubicTo(center.x - symbolSize * 0.35f, center.y - symbolSize, center.x + symbolSize * 0.65f, center.y - symbolSize * 0.85f, center.x + symbolSize * 0.42f, center.y - symbolSize * 0.18f)
                        lineTo(center.x, center.y + symbolSize * 0.18f)
                    }
                    drawPath(question, effectColor.copy(alpha = effectAlpha), style = Stroke(width = (3f * scale).coerceAtLeast(1f)))
                    drawCircle(effectColor.copy(alpha = effectAlpha), radius = (2.2f * scale).coerceAtLeast(1f), center = Offset(center.x, center.y + symbolSize * 0.55f))
                }
                "surprised" -> {
                    drawLine(effectColor.copy(alpha = effectAlpha), Offset(center.x, center.y - symbolSize), Offset(center.x, center.y - symbolSize * 0.42f), strokeWidth = (3f * scale).coerceAtLeast(1f))
                    drawCircle(effectColor.copy(alpha = effectAlpha), radius = (2.2f * scale).coerceAtLeast(1f), center = Offset(center.x, center.y + symbolSize * 0.2f))
                }
            }
        }
    }
}

private fun rgba(values: DoubleArray?): Color {
    if (values == null || values.size < 4) return Color.White
    return Color(
        red = values[0].toFloat().coerceIn(0f, 1f),
        green = values[1].toFloat().coerceIn(0f, 1f),
        blue = values[2].toFloat().coerceIn(0f, 1f),
        alpha = values[3].toFloat().coerceIn(0f, 1f)
    )
}
