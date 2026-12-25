package ai.juanita.app.avatar

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Small deterministic face rig inspired by BotSim's independent motion state and
 * Lumo's speech waveform. It is presentation-only: it does not infer user emotion
 * and it does not claim phoneme-accurate lip sync.
 */
internal class LiveFaceMotionEngine(seed: Int = 0x4A55414E) {
    data class State(
        val blink: Float = 1f,
        val gazeX: Float = 0f,
        val gazeY: Float = 0f,
        val mouthOpen: Float = 0f
    )

    private val random = Random(seed)
    private var nextBlinkAtMs = 1_700L
    private var blinkStartedAtMs = -1L
    private var nextGazeAtMs = 0L
    private var gazeX = 0f
    private var gazeY = 0f
    private var targetGazeX = 0f
    private var targetGazeY = 0f
    private var speechStartedAtMs = -1L
    private var smoothedMouth = 0f
    private var lastFrameAtMs = -1L

    fun step(nowMs: Long, speaking: Boolean): State {
        val safeNow = nowMs.coerceAtLeast(0L)
        val deltaMs = if (lastFrameAtMs < 0L) 16L else (safeNow - lastFrameAtMs).coerceIn(0L, 80L)
        lastFrameAtMs = safeNow

        if (blinkStartedAtMs < 0L && safeNow >= nextBlinkAtMs) {
            blinkStartedAtMs = safeNow
        }
        var blink = 1f
        if (blinkStartedAtMs >= 0L) {
            val elapsed = safeNow - blinkStartedAtMs
            val duration = 142L
            if (elapsed >= duration) {
                blinkStartedAtMs = -1L
                nextBlinkAtMs = safeNow + random.nextLong(2_100L, 5_200L)
            } else {
                val progress = elapsed.toFloat() / duration
                blink = if (progress < 0.46f) {
                    1f - (progress / 0.46f) * 0.94f
                } else {
                    0.06f + ((progress - 0.46f) / 0.54f) * 0.94f
                }
            }
        }

        if (safeNow >= nextGazeAtMs) {
            targetGazeX = random.nextFloat() * 0.07f - 0.035f
            targetGazeY = random.nextFloat() * 0.045f - 0.0225f
            nextGazeAtMs = safeNow + random.nextLong(1_250L, 3_100L)
        }
        val gazeBlend = (1.0 - exp(-deltaMs / 210.0)).toFloat()
        gazeX += (targetGazeX - gazeX) * gazeBlend
        gazeY += (targetGazeY - gazeY) * gazeBlend

        if (speaking) {
            if (speechStartedAtMs < 0L) speechStartedAtMs = safeNow
            val seconds = (safeNow - speechStartedAtMs).coerceAtLeast(0L) / 1_000.0
            // Lumo-style 3.5 Hz fundamental + 7 Hz secondary component.
            // Half-wave rectification keeps the mouth from inverting.
            val wave = max(
                0.0,
                sin(2.0 * PI * 3.5 * seconds) +
                    0.4 * sin(2.0 * PI * 7.0 * seconds + 0.35)
            ) / 1.4
            smoothedMouth = smoothedMouth * 0.5f + wave.toFloat() * 0.5f
        } else {
            speechStartedAtMs = -1L
            // Close smoothly, but do not leave a mouth pulse running after speech stops.
            smoothedMouth *= 0.5f
            if (smoothedMouth < 0.004f) smoothedMouth = 0f
        }

        return State(
            blink = blink.coerceIn(0.06f, 1f),
            gazeX = gazeX,
            gazeY = gazeY,
            mouthOpen = smoothedMouth.coerceIn(0f, 1f)
        )
    }
}
