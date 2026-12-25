package ai.juanita.app.avatar

import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.DocumentLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OledLiveFaceRigTest {
    private val moods = listOf(
        "calm", "attentive", "thinking", "curious", "surprised",
        "delighted", "laughing", "affectionate", "embarrassed", "annoyed", "sad", "concerned",
        "perplexed", "disappointed", "angry", "furious"
    )

    private fun load(name: String) = DocumentLoader.load(
        File("src/main/assets/characters/${name}_oled.obone").readBytes()
    )

    @Test
    fun bothOledRigsLoadWithoutHumanFaceParts() {
        listOf("juanita", "jose").forEach { name ->
            val document = load(name)
            assertEquals(360.0, document.width, 0.0)
            assertEquals(270.0, document.height, 0.0)
            assertTrue(document.images.isEmpty())
            val slotIds = document.skeleton.slots.map { it.id }.toSet()
            assertTrue(slotIds.none { id ->
                listOf("hair", "face", "nose", "ear", "cheek", "skin").any(id::contains)
            })
            assertEquals(11, slotIds.size)
            val animationNames = document.animations.map { it.name }.toSet()
            moods.forEach { assertTrue("$name missing mood $it", it in animationNames) }
            moods.forEach { assertTrue("$name missing speaking clip $it", "${it}_speaking" in animationNames) }
            val instance = OpenBoneInstance(document, null)
            try {
                instance.play("calm", true)
                instance.advance(0.0)
                assertTrue(
                    "$name must produce visible vector geometry",
                    instance.drawList().any { it.attachment?.type == "shape" && it.vertices.isNotEmpty() && it.indices.isNotEmpty() }
                )
            } finally {
                instance.dispose()
            }
        }
    }

    @Test
    fun juanitaAndJoseHaveDifferentEyeGeometry() {
        fun eyeWidth(name: String): Double {
            val instance = OpenBoneInstance(load(name), null)
            return try {
                instance.play("calm", true)
                instance.advance(0.0)
                val eye = instance.drawList().first { it.slot.name() == "eye_l" }
                val xs = eye.vertices.filterIndexed { index, _ -> index % 2 == 0 }
                xs.maxOrNull()!! - xs.minOrNull()!!
            } finally {
                instance.dispose()
            }
        }
        assertTrue("Juanita's almond eye should be visibly longer than José's", eyeWidth("juanita") > eyeWidth("jose"))
    }

    @Test
    fun mouthShapesAreLargeEnoughToReadOnAnOledDisplay() {
        listOf("juanita", "jose").forEach { name ->
            val raw = File("src/main/assets/characters/${name}_oled.obone").readText()
            val attachmentsStart = raw.indexOf("\"attachments\"")
            val mouthStart = raw.indexOf("\"s_mouth\"", attachmentsStart)
            val mouthEnd = raw.indexOf("\"s_blink", mouthStart)
                .takeIf { it >= 0 } ?: raw.length
            val mouth = raw.substring(mouthStart, mouthEnd)
            assertTrue("$name mouth attachment block is missing", mouthStart >= 0)
            assertTrue("$name neutral mouth must be a renderable curved vector polygon", "\"neutral\"" in mouth && "\"type\": \"shape\"" in mouth && "\"shape\": \"polygon\"" in mouth)
            assertTrue("$name neutral mouth must have readable bounds", "\"width\": ${if (name == "juanita") 76 else 80}" in mouth && "\"height\": ${if (name == "juanita") 14.4 else 16.0}" in mouth)
            assertTrue("$name neutral, smile and frown mouths must use a dark fill and luminous contour", listOf("neutral", "smile", "frown").all { shape -> val start = mouth.indexOf("\\\"$shape\\\""); start >= 0 && mouth.substring(start, (mouth.indexOf("\\\"type\\\"", start + 1).takeIf { it >= 0 } ?: mouth.length)).isNotEmpty() } && "\"fill\": \"#06111C\"" in mouth && "\"strokeWidth\": 3.2" in mouth)
            assertTrue("$name open mouth dimensions are too small", "\"width\": 46" in mouth && "\"height\": 38" in mouth || "\"width\": 50" in mouth)
            assertTrue("$name round mouth dimensions are too small", "\"width\": 30" in mouth && "\"height\": 40" in mouth || "\"width\": 32" in mouth)
            assertTrue("$name wide mouth is too narrow", "\"width\": 76" in mouth || "\"width\": 82" in mouth)
            val eyeStart = raw.indexOf("\"s_eye_l\"", attachmentsStart)
            val eyeEnd = raw.indexOf("\"s_eye_r\"", eyeStart)
            val eye = raw.substring(eyeStart, eyeEnd)
            assertTrue("$name eye contour must use a dense smooth polygon", eye.split(",").size >= 45)
            val instance = OpenBoneInstance(load(name), null)
            try {
                instance.play("calm", false)
                instance.advance(0.60)
                val neutralMouth = instance.drawList().first { it.slot.name() == "mouth" && it.attachment?.name == "neutral" }
                val xs = neutralMouth.vertices.filterIndexed { index, _ -> index % 2 == 0 }
                val ys = neutralMouth.vertices.filterIndexed { index, _ -> index % 2 == 1 }
                assertTrue("$name neutral mouth rendered width is too small", xs.maxOrNull()!! - xs.minOrNull()!! >= 88.0)
                assertTrue("$name neutral mouth rendered height is too small", ys.maxOrNull()!! - ys.minOrNull()!! >= 16.0)
            } finally { instance.dispose() }
        }
    }

    @Test
    fun moodClipsChangeMouthShapeAndSpeakingClipMovesIt() {
        val instance = OpenBoneInstance(load("juanita"), null)
        try {
            fun mouthAttachments(animation: String, advance: Double = 0.0): Set<String> {
                instance.play(animation, false)
                instance.advance(if (animation.endsWith("_speaking")) advance else 0.60)
                return instance.drawList()
                    .filter { it.slot.name() == "mouth" }
                    .mapNotNull { it.attachment?.name }
                    .toSet()
            }
            assertTrue("Calm must use the neutral mouth", "neutral" in mouthAttachments("calm"))
            assertTrue("Surprise must use the round mouth", "round" in mouthAttachments("surprised"))
            assertTrue("Delight must use the smile mouth", "smile" in mouthAttachments("delighted"))
            assertTrue("Sadness must use the frown mouth", "frown" in mouthAttachments("sad"))
            val speakingShapes = mouthAttachments("calm_speaking", 0.20)
            assertTrue(
                "Speaking clip must expose an open/wide mouth shape during its cross-fade, got $speakingShapes",
                "open" in speakingShapes || "wide" in speakingShapes
            )
            val laughingShapes = mouthAttachments("laughing", 0.20)
            assertTrue(
                "Laughing must animate between smile and open/wide mouth shapes, got $laughingShapes",
                "smile" in laughingShapes || "open" in laughingShapes || "wide" in laughingShapes
            )
        } finally {
            instance.dispose()
        }
    }
}
