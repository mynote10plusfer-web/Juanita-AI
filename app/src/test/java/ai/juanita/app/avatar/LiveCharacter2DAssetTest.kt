package ai.juanita.app.avatar

import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.DocumentLoader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LiveCharacter2DAssetTest {
    @Test
    fun bothCharactersLoadAsRiggedOpenBoneDocuments() {
        val names = listOf("juanita", "jose")
        names.forEach { name ->
            val file = File("src/main/assets/characters/$name.obone")
            require(file.isFile) { "Missing character asset: ${file.path}" }
            val document = DocumentLoader.load(file.readBytes())
            assertTrue(document.skeleton.bones.size >= 8)
            assertTrue(document.skeleton.slots.size >= 12)
            val animations = document.animations.map { it.name }.toSet()
            listOf(
                "calm", "attentive", "thinking", "curious", "surprised",
                "delighted", "embarrassed", "annoyed", "calm_speaking",
                "surprised_speaking", "delighted_speaking"
            ).forEach { expression -> assertTrue("$name missing $expression", expression in animations) }
            assertEquals(0, document.images.size)
            val player = OpenBoneInstance(document, null)
            player.play("calm", true)
            player.advance(0.0)
            assertTrue("$name rig produced no drawable face geometry", player.drawList().any {
                it.attachment?.type == "shape" && it.vertices.isNotEmpty() && it.indices.isNotEmpty()
            })
            player.dispose()
        }
    }

    @Test
    fun speakingClipsAnimateMouthAndEyesBlink() {
        val file = File("src/main/assets/characters/juanita.obone")
        val document = DocumentLoader.load(file.readBytes())
        val speaking = document.animations.first { it.name == "calm_speaking" }
        assertTrue(speaking.timelines.any { it.target == "slot" && it.id == "s_mouth" && it.property == "attachment" })
        assertTrue(speaking.timelines.any { it.target == "bone" && it.id == "b_eye_l" && it.property == "scaleY" })
    }
}
