package ai.juanita.app.avatar

import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.DocumentLoader
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.BasicStroke
import java.awt.Color
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/**
 * Headless visual simulation of the exact .obone assets through the OpenBone Java runtime.
 * The generated contact sheet is uploaded by CI so the rig can be inspected before APK integration.
 */
class OledLiveFacePreviewTest {
    private val previewMoods = listOf("calm", "delighted", "surprised", "thinking", "angry", "sad")

    @Test
    fun renderJuanitaAndJoseExpressionContactSheet() {
        val cellWidth = 360
        val cellHeight = 270
        val image = BufferedImage(cellWidth * 2, cellHeight * previewMoods.size, BufferedImage.TYPE_INT_ARGB)
        val graphics = image.createGraphics()
        try {
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            graphics.color = Color.BLACK
            graphics.fillRect(0, 0, image.width, image.height)

            previewMoods.forEachIndexed { row, mood ->
                renderCharacter("juanita", mood, graphics, 0, row * cellHeight, cellWidth, cellHeight)
                renderCharacter("jose", mood, graphics, cellWidth, row * cellHeight, cellWidth, cellHeight)
            }
        } finally {
            graphics.dispose()
        }

        val output = File("build/reports/live-face-preview")
        assertTrue("Preview output directory could not be created", output.mkdirs() || output.isDirectory)
        val preview = File(output, "oled-face-contact-sheet.png")
        assertTrue("PNG preview could not be written", ImageIO.write(image, "png", preview))
        assertTrue("PNG preview is unexpectedly small", preview.length() > 2_000L)
    }

    private fun renderCharacter(
        name: String,
        mood: String,
        graphics: java.awt.Graphics2D,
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
            instance.advance(0.0)
            val sx = width.toDouble() / document.width
            val sy = height.toDouble() / document.height

            instance.drawList().forEach { item ->
                if (item.attachment?.type != "shape") return@forEach
                val vertices = item.vertices
                val indices = item.indices
                val fill = color(item.color)
                var index = 0
                while (index + 2 < indices.size) {
                    val polygon = java.awt.Polygon()
                    for (corner in 0..2) {
                        val vertex = indices[index + corner] * 2
                        if (vertex + 1 < vertices.size) {
                            polygon.addPoint(
                                offsetX + ((vertices[vertex] + document.originX) * sx).toInt(),
                                offsetY + ((document.originY - vertices[vertex + 1]) * sy).toInt()
                            )
                        }
                    }
                    graphics.color = fill
                    graphics.fillPolygon(polygon)
                    index += 3
                }

                val stroke = item.stroke
                val outline = stroke?.outline
                if (stroke != null && outline != null && outline.size >= 4) {
                    val path = Path2D.Double()
                    var point = 0
                    while (point + 1 < outline.size) {
                        val x = offsetX + (outline[point] + document.originX) * sx
                        val y = offsetY + (document.originY - outline[point + 1]) * sy
                        if (point == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        point += 2
                    }
                    path.closePath()
                    graphics.color = color(stroke.color)
                    graphics.stroke = BasicStroke((stroke.width * sx).toFloat().coerceAtLeast(0.5f))
                    graphics.draw(path)
                }
            }

            graphics.color = if (name == "juanita") Color(98, 184, 255) else Color(85, 232, 255)
            graphics.drawString("$name — $mood", offsetX + 10, offsetY + 18)
        } finally {
            instance.dispose()
        }
    }

    private fun color(values: DoubleArray?): Color {
        if (values == null || values.size < 4) return Color.WHITE
        return Color(
            values[0].toFloat().coerceIn(0f, 1f),
            values[1].toFloat().coerceIn(0f, 1f),
            values[2].toFloat().coerceIn(0f, 1f),
            values[3].toFloat().coerceIn(0f, 1f)
        )
    }
}
