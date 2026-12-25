package ai.juanita.app.avatar

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Deterministic additive motion for the OLED face.
 *
 * Each eye has its own blink envelope and gaze target. This is presentation-only:
 * it does not infer user emotion and does not claim phoneme-accurate lip sync.
 */
internal class LiveFaceMotionEngine(seed: Int = 0x4A55414E) {
    data class State(
        val blink: Float = 1f,
        val gazeX: Float = 0f,
        val gazeY: Float = 0f,
        val mouthOpen: Float = 0f,
        val blinkLeft: Float = 1f,
        val blinkRight: Float = 1f,
        val gazeLeftX: Float = 0f,
        val gazeLeftY: Float = 0f,
        val gazeRightX: Float = 0f,
        val gazeRightY: Float = 0f,
        val effectPulse: Float = 0.85f
    )

    private class BlinkChannel(initialDelayMs: Long) {
        private var nextAtMs = initialDelayMs
        private var startedAtMs = -1L
        private var durationMs = 142L

        fun step(nowMs: Long, random: Random): Float {
            if (startedAtMs < 0L && nowMs >= nextAtMs) {
                startedAtMs = nowMs
                durationMs = random.nextLong(118L, 166L)
            }
            if (startedAtMs < 0L) return 1f

            val elapsed = nowMs - startedAtMs
            if (elapsed >= durationMs) {
                startedAtMs = -1L
                // Occasional short follow-up blink gives a natural double-blink.
                nextAtMs = nowMs + if (random.nextInt(5) == 0) 190L else random.nextLong(2_100L, 5_200L)
                return 1f
            }
            val progress = (elapsed.toFloat() / durationMs).coerceIn(0f, 1f)
            return (1f - 0.94f * sin(PI * progress).toFloat()).coerceIn(0.06f, 1f)
        }
    }

    private val random = Random(seed)
    private val leftBlink = BlinkChannel(1_650L)
    private val rightBlink = BlinkChannel(2_080L)
    private var nextGazeAtMs = 0L
    private var gazeLeftX = 0f
    private var gazeLeftY = 0f
    private var gazeRightX = 0f
    private var gazeRightY = 0f
    private var targetLeftX = 0f
    private var targetLeftY = 0f
    private var targetRightX = 0f
    private var targetRightY = 0f
    private var speechStartedAtMs = -1L
    private var smoothedMouth = 0f
    private var lastFrameAtMs = -1L

    fun step(nowMs: Long, speaking: Boolean): State {
        val safeNow = nowMs.coerceAtLeast(0L)
        val deltaMs = if (lastFrameAtMs < 0L) 16L else (safeNow - lastFrameAtMs).coerceIn(0L, 80L)
        lastFrameAtMs = safeNow

        val blinkLeft = leftBlink.step(safeNow, random)
        val blinkRight = rightBlink.step(safeNow, random)

        if (safeNow >= nextGazeAtMs) {
            targetLeftX = random.nextFloat() * 0.064f - 0.032f
            targetLeftY = random.nextFloat() * 0.042f - 0.021f
            targetRightX = random.nextFloat() * 0.064f - 0.032f
            targetRightY = random.nextFloat() * 0.042f - 0.021f
            nextGazeAtMs = safeNow + random.nextLong(950L, 2_450L)
        }
        val gazeBlend = (1.0 - exp(-deltaMs / 185.0)).toFloat()
        gazeLeftX += (targetLeftX - gazeLeftX) * gazeBlend
        gazeLeftY += (targetLeftY - gazeLeftY) * gazeBlend
        gazeRightX += (targetRightX - gazeRightX) * gazeBlend
        gazeRightY += (targetRightY - gazeRightY) * gazeBlend

        if (speaking) {
            if (speechStartedAtMs < 0L) speechStartedAtMs = safeNow
            val seconds = (safeNow - speechStartedAtMs).coerceAtLeast(0L) / 1_000.0
            // A soft 3.5 Hz / 7 Hz movement layer; not an audio/phoneme synchronizer.
            val wave = max(
                0.0,
                sin(2.0 * PI * 3.5 * seconds) +
                    0.4 * sin(2.0 * PI * 7.0 * seconds + 0.35)
            ) / 1.4
            smoothedMouth = smoothedMouth * 0.5f + wave.toFloat() * 0.5f
        } else {
            speechStartedAtMs = -1L
            smoothedMouth *= 0.5f
            if (smoothedMouth < 0.004f) smoothedMouth = 0f
        }

        return State(
            blink = ((blinkLeft + blinkRight) * 0.5f).coerceIn(0.06f, 1f),
            gazeX = ((gazeLeftX + gazeRightX) * 0.5f).coerceIn(-0.035f, 0.035f),
            gazeY = ((gazeLeftY + gazeRightY) * 0.5f).coerceIn(-0.0225f, 0.0225f),
            mouthOpen = smoothedMouth.coerceIn(0f, 1f),
            blinkLeft = blinkLeft,
            blinkRight = blinkRight,
            gazeLeftX = gazeLeftX,
            gazeLeftY = gazeLeftY,
            gazeRightX = gazeRightX,
            gazeRightY = gazeRightY,
            effectPulse = (0.72 + 0.28 * sin(2.0 * PI * 0.8 * safeNow / 1_000.0)).toFloat().coerceIn(0.44f, 1f)
        )
    }
}
