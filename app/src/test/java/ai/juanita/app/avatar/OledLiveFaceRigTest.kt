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
        "delighted", "affectionate", "embarrassed", "annoyed", "sad", "concerned",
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
            val attachments = load(name).skeleton.skins.first().attachments.getValue("s_mouth")
            val neutral = attachments.getValue("neutral")
            val open = attachments.getValue("open")
            val round = attachments.getValue("round")
            val wide = attachments.getValue("wide")
            assertTrue("$name neutral mouth is too thin", neutral.height >= 6.0)
            assertTrue("$name neutral mouth is too short", neutral.width >= 60.0)
            assertTrue("$name open mouth is too small", open.width >= 44.0 && open.height >= 36.0)
            assertTrue("$name round mouth is too small", round.width >= 28.0 && round.height >= 38.0)
            assertTrue("$name wide mouth is too narrow", wide.width >= 74.0)
        }
    }

    @Test
    fun moodClipsChangeMouthShapeAndSpeakingClipMovesIt() {
        val instance = OpenBoneInstance(load("juanita"), null)
        try {
            fun mouthAttachments(animation: String, advance: Double = 0.0): Set<String> {
                instance.play(animation, false)
                instance.advance(advance)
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
        } finally {
            instance.dispose()
        }
    }
}
