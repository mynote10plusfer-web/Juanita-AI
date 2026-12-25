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
    fun moodClipsChangeMouthShapeAndSpeakingClipMovesIt() {
        val instance = OpenBoneInstance(load("juanita"), null)
        try {
            fun mouth(animation: String, advance: Double = 0.0): String {
                instance.play(animation, false)
                instance.advance(advance)
                return instance.drawList().first { it.slot.name() == "mouth" }.attachment.name
            }
            val neutral = mouth("calm")
            assertEquals("neutral", neutral)
            assertEquals("round", mouth("surprised"))
            assertEquals("smile", mouth("delighted"))
            assertEquals("frown", mouth("sad"))
            assertNotEquals(neutral, mouth("calm_speaking", 0.20))
        } finally {
            instance.dispose()
        }
    }
}
