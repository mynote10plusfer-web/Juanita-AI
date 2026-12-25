package ai.juanita.app.avatar

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.DocumentLoader
import com.openbone.runtime.data.OpenBoneDocument
import kotlin.math.min

/**
 * Plays a layered OpenBone skeleton. Canvas is only the generic renderer for the
 * rig's draw-list geometry; facial features, bones, expression poses and animation
 * clips live in the two .obone character assets, not in drawing code here.
 */
@Composable
fun LiveCharacter2D(
    isMasculine: Boolean,
    mood: String,
    isSpeaking: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val assetName = if (isMasculine) "characters/jose.obone" else "characters/juanita.obone"
    val document = remember(context, assetName) {
        runCatching { context.assets.open(assetName).use { DocumentLoader.load(it.readBytes()) } }.getOrNull()
    }
    val instance = remember(document) { document?.let { OpenBoneInstance(it, null) } }
    val expression = when (mood.lowercase()) {
        "furious", "angry" -> "annoyed"
        "delighted", "happy" -> "delighted"
        "speaking" -> "calm"
        else -> mood.lowercase()
    }.let {
        if (it in setOf("calm", "attentive", "thinking", "curious", "surprised", "delighted", "embarrassed", "annoyed")) it
        else "calm"
    }
    val animation = if (isSpeaking) "${expression}_speaking" else expression

    LaunchedEffect(instance, animation) {
        instance?.play(animation, true)
        instance?.advance(0.0)
    }
    DisposableEffect(instance) {
        onDispose { instance?.dispose() }
    }

    var frameTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(instance) {
        val player = instance ?: return@LaunchedEffect
        var previousFrame = 0L
        while (true) {
            withFrameNanos { now ->
                if (previousFrame != 0L) {
                    val delta = ((now - previousFrame) / 1_000_000_000.0).coerceIn(0.0, 0.1)
                    player.advance(delta)
                }
                previousFrame = now
                frameTick++
            }
        }
    }

    if (document == null || instance == null) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Personaggio 2D non disponibile", color = Color.LightGray, fontSize = 12.sp)
        }
    } else {
        RigDrawSurface(
            document = document,
            instance = instance,
            frameTick = frameTick,
            modifier = modifier
        )
    }
}

@Composable
private fun RigDrawSurface(
    document: OpenBoneDocument,
    instance: OpenBoneInstance,
    frameTick: Int,
    modifier: Modifier
) {
    val fill = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL } }
    val stroke = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND } }
    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_EXPRESSION")
        frameTick
        val canvas = drawContext.canvas.nativeCanvas
        val save = canvas.save()
        val artWidth = document.width.toFloat().coerceAtLeast(1f)
        val artHeight = document.height.toFloat().coerceAtLeast(1f)
        val scale = min(size.width / artWidth, size.height / artHeight)
        canvas.translate(size.width / 2f, size.height / 2f)
        canvas.scale(scale, -scale)
        canvas.translate(-document.originX.toFloat(), -document.originY.toFloat())

        instance.drawList().forEach { item ->
            if (item.attachment?.type != "shape" || item.vertices.isEmpty() || item.indices.isEmpty()) return@forEach
            val vertices = FloatArray(item.vertices.size) { item.vertices[it].toFloat() }
            val indices = ShortArray(item.indices.size) { item.indices[it].toShort() }
            fill.color = item.color.toAndroidColor()
            fill.xfermode = null
            canvas.drawVertices(
                AndroidCanvas.VertexMode.TRIANGLES,
                vertices.size / 2,
                vertices,
                0,
                null,
                0,
                null,
                0,
                indices,
                0,
                indices.size,
                fill
            )
            item.stroke?.let { outline ->
                val points = outline.outline
                if (points.size >= 4) {
                    val path = Path()
                    path.moveTo(points[0].toFloat(), points[1].toFloat())
                    var index = 2
                    while (index + 1 < points.size) {
                        path.lineTo(points[index].toFloat(), points[index + 1].toFloat())
                        index += 2
                    }
                    path.close()
                    stroke.color = outline.color.toAndroidColor()
                    stroke.strokeWidth = outline.width.toFloat()
                    stroke.xfermode = null
                    canvas.drawPath(path, stroke)
                }
            }
        }
        canvas.restoreToCount(save)
    }
}

private fun DoubleArray.toAndroidColor(): Int {
    val red = (getOrElse(0) { 0.0 }.coerceIn(0.0, 1.0) * 255).toInt()
    val green = (getOrElse(1) { 0.0 }.coerceIn(0.0, 1.0) * 255).toInt()
    val blue = (getOrElse(2) { 0.0 }.coerceIn(0.0, 1.0) * 255).toInt()
    val alpha = (getOrElse(3) { 1.0 }.coerceIn(0.0, 1.0) * 255).toInt()
    return android.graphics.Color.argb(alpha, red, green, blue)
}
