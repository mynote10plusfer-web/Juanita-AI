package ai.juanita.app.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.openbone.runtime.DrawItem
import com.openbone.runtime.OpenBoneInstance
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

    DisposableEffect(instance) {
        onDispose { instance.dispose() }
    }

    val moodName = when (mood.lowercase()) {
        "happy", "felice" -> "delighted"
        "love", "tender", "affetto" -> "affectionate"
        "annoyed", "irritated", "irritata" -> "angry"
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
        instance.play(animation, true)
    }

    LaunchedEffect(instance) {
        var previousFrame = 0L
        while (true) {
            withFrameNanos { frame ->
                val delta = if (previousFrame == 0L) 0.0
                else ((frame - previousFrame) / 1_000_000_000.0).coerceIn(0.0, 0.05)
                previousFrame = frame
                instance.advance(delta)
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
                        val pa = mapPoint(vertices[a], vertices[a + 1])
                        val pb = mapPoint(vertices[b], vertices[b + 1])
                        val pc = mapPoint(vertices[c], vertices[c + 1])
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
                    val mapped = mapPoint(outline[point], outline[point + 1])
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
