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
                if (gazePart) {
                    val gazeX = if (isLeftEye) motion.gazeLeftX else motion.gazeRightX
                    val gazeY = if (isLeftEye) motion.gazeLeftY else motion.gazeRightY
                    adjustedX += gazeX * 80.0
                    adjustedY += gazeY * 70.0
                }
                // Blend the independent speech waveform into the rigged mouth shape.
                // OpenBone still chooses the expressive mouth attachment; this adds a
                // subtle continuous opening layer without touching Gemini's audio path.
                if (slotName == "mouth" && currentSpeaking) {
                    val mouthScale = 0.82 + motion.mouthOpen.toDouble() * 0.38
                    adjustedY = pivotY + (adjustedY - pivotY) * mouthScale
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
