package ai.juanita.app.avatar

import com.openbone.runtime.OpenBoneInstance
import com.openbone.runtime.data.Curve
import com.openbone.runtime.data.DocumentLoader
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class OledLiveFaceTransitionTest {
    @Test
    fun smileToAngerUsesContinuousCrossFadeAndMouthAttachmentFade() {
        val bytes = File("src/main/assets/characters/juanita_oled.obone").readBytes()
        val instance = OpenBoneInstance(DocumentLoader.load(bytes), null)
        try {
            instance.animationState.setAnimation(0, "delighted", true, 0.46, Curve.bezier(0.22, 1.0, 0.36, 1.0))
            instance.advance(0.0)

            instance.advance(0.10)
            instance.animationState.setAnimation(0, "angry", true, 0.46, Curve.bezier(0.22, 1.0, 0.36, 1.0))

            instance.advance(0.12)
            val transitionWeight = instance.animationState.tracks[0].mixWeight()
            assertTrue("Expression transition must be in progress, not an instant switch", transitionWeight > 0.0 && transitionWeight < 1.0)

            instance.advance(0.20)
            val mouthSlot = instance.skeleton.slots.first { it.name() == "mouth" }
            assertTrue("Mouth attachment must fade instead of popping", mouthSlot.fadeProgress in 0.0..1.0 && mouthSlot.fadeProgress < 1.0)
            val mouthItems = instance.drawList().filter { it.slot.name() == "mouth" }
            assertTrue("Old and new mouth shapes should both be drawn during the transition", mouthItems.size >= 2)

            instance.advance(0.60)
            assertTrue("Expression cross-fade should finish cleanly", instance.animationState.tracks[0].mixWeight() == 1.0)
        } finally {
            instance.dispose()
        }
    }
}
