package ai.juanita.app.avatar

import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.DocumentLoader
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToInt

/**
 * Headless SVG preview of the exact OLED .obone assets using the OpenBone Java runtime.
 * SVG keeps this test portable: Android's local unit-test environment has no java.awt.
 */
class OledLiveFacePreviewTest {
    private val previewMoods = listOf("calm", "delighted", "surprised", "thinking", "angry", "sad")

    @Test
    fun renderJuanitaAndJoseExpressionContactSheet() {
        val cellWidth = 360
        val cellHeight = 270
        val sheetWidth = cellWidth * 2
        val sheetHeight = cellHeight * previewMoods.size
        val svg = StringBuilder()
        svg.append("""<svg xmlns="http://www.w3.org/2000/svg" width="$sheetWidth" height="$sheetHeight" viewBox="0 0 $sheetWidth $sheetHeight">""")
        svg.append("""<rect width="100%" height="100%" fill="#000000"/>""")

        previewMoods.forEachIndexed { row, mood ->
            appendCharacter(svg, "juanita", mood, 0, row * cellHeight, cellWidth, cellHeight)
            appendCharacter(svg, "jose", mood, cellWidth, row * cellHeight, cellWidth, cellHeight)
        }
        svg.append("</svg>")

        val output = File("build/reports/live-face-preview")
        assertTrue("Preview output directory could not be created", output.mkdirs() || output.isDirectory)
        val preview = File(output, "oled-face-contact-sheet.svg")
        preview.writeText(svg.toString(), Charsets.UTF_8)
        assertTrue("SVG preview is unexpectedly small", preview.length() > 2_000L)
    }

    private fun appendCharacter(
        svg: StringBuilder,
        name: String,
        mood: String,
        offsetX: Int,
        offsetY: Int,
        width: Int,
        height: Int
    ) {
        val bytes = File("src/main/assets/characters/${name}_oled.obone").readBytes()
        val document = DocumentLoader.load(bytes)
        val instance = OpenBoneInstance(document, null)
        try {
            instance.play(mood, false)
            // Let the OpenBone state machine settle its initial pose and attachment cross-fade.
            instance.advance(0.60)
            val sx = width.toDouble() / document.width
            val sy = height.toDouble() / document.height
            svg.append("""<g data-character="$name" data-mood="$mood">""")

            instance.drawList().forEach { item ->
                if (item.attachment?.type != "shape") return@forEach
                val vertices = item.vertices
                val indices = item.indices
                val color = item.color
                val red = channel(color, 0)
                val green = channel(color, 1)
                val blue = channel(color, 2)
                val alpha = channel(color, 3) / 255.0
                var index = 0
                while (index + 2 < indices.size) {
                    val points = StringBuilder()
                    for (corner in 0..2) {
                        val vertex = indices[index + corner] * 2
                        if (vertex + 1 < vertices.size) {
                            val x = offsetX + (vertices[vertex] + document.originX) * sx
                            val y = offsetY + (document.originY - vertices[vertex + 1]) * sy
                            if (points.isNotEmpty()) points.append(' ')
                            points.append("%.2f,%.2f".format(java.util.Locale.US, x, y))
                        }
                    }
                    if (points.isNotEmpty()) {
                        svg.append("""<polygon points="$points" fill="#%02X%02X%02X" fill-opacity="%.3f"/>"""
                            .format(java.util.Locale.US, red, green, blue, alpha))
                    }
                    index += 3
                }
                val stroke = item.stroke
                val outline = stroke?.outline
                if (stroke != null && outline != null && outline.size >= 4) {
                    val points = StringBuilder()
                    var point = 0
                    while (point + 1 < outline.size) {
                        val x = offsetX + (outline[point] + document.originX) * sx
                        val y = offsetY + (document.originY - outline[point + 1]) * sy
                        if (points.isNotEmpty()) points.append(' ')
                        points.append("%.2f,%.2f".format(java.util.Locale.US, x, y))
                        point += 2
                    }
                    val sr = channel(stroke.color, 0)
                    val sg = channel(stroke.color, 1)
                    val sb = channel(stroke.color, 2)
                    val sa = channel(stroke.color, 3) / 255.0
                    svg.append("""<polyline points="$points" fill="none" stroke="#%02X%02X%02X" stroke-opacity="%.3f" stroke-width="${stroke.width * sx}" stroke-linejoin="round" stroke-linecap="round"/>"""
                        .format(java.util.Locale.US, sr, sg, sb, sa))
                }
            }

            val labelColor = if (name == "juanita") "#62B8FF" else "#55E8FF"
            svg.append("""<text x="${offsetX + 10}" y="${offsetY + 18}" fill="$labelColor" font-family="sans-serif" font-size="12">$name — $mood</text>""")
            svg.append("</g>")
        } finally {
            instance.dispose()
        }
    }

    private fun channel(values: DoubleArray?, index: Int): Int =
        ((values?.getOrNull(index) ?: if (index == 3) 1.0 else 1.0) * 255.0)
            .roundToInt().coerceIn(0, 255)
}
