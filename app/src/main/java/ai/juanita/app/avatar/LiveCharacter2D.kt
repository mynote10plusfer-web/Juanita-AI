package ai.juanita.app.avatar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import com.openbone.compose.OpenBone
import com.openbone.compose.rememberOpenBoneState

/**
 * Rigged 2D portrait driven by OpenBone. The artwork is a real layered skeleton:
 * head, eyes, irises, brows and mouth are separate bones/slots and are animated
 * by authored clips. No emoji, generated face glyph, or Canvas face drawing.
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
    val bytes = remember(assetName) {
        runCatching { context.assets.open(assetName).use { it.readBytes() } }.getOrNull()
    }
    val state = rememberOpenBoneState()
    val expression = when (mood.lowercase()) {
        "furious", "angry" -> "annoyed"
        "delighted", "happy" -> "delighted"
        "speaking" -> "calm"
        else -> mood.lowercase()
    }.let { if (it in setOf("calm", "attentive", "thinking", "curious", "surprised", "delighted", "embarrassed", "annoyed")) it else "calm" }
    val animation = if (isSpeaking) "${expression}_speaking" else expression

    LaunchedEffect(state, animation, bytes) {
        if (bytes != null) state.play(animation, loop = true)
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (bytes != null) {
            OpenBone(
                modifier = Modifier.fillMaxSize(),
                bytes = bytes,
                state = state,
                loop = true,
                audio = false
            )
        } else {
            Text("Personaggio 2D non disponibile", color = Color.LightGray, fontSize = 12.sp)
        }
    }
}
