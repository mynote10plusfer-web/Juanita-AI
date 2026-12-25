# Live expressive face — Juanita and José

Updated: 2026-12-25

## User-approved direction

The Live screen uses a simple, graphic, human-inspired face on a black OLED background. It must not look like a childish cartoon, emoji, static sticker, or photorealistic/3D avatar. Do not copy Lumo's artwork. Lumo is an architectural reference for contextual state-to-expression behavior, not a visual template.

Juanita and José remain distinct characters, not just recolours. Their facial proportions, styling, movement character and expression behavior must be independently tunable. Only one character is active in a Live session.

## Expression architecture

Keep three coordinated but independent signal groups:

1. **Conversation state:** idle/calm, listening/attentive, thinking, responding/speaking, interrupted and returning to listening. Use the Lumo-style state-to-motion principle; do not make every reply a fixed speaking pose.
2. **Character expression:** model-selected visual intent plus conservative local fallback. Supported expressive states include calm, attentive, thinking, curious, surprised, delighted, affectionate, embarrassed, perplexed, disappointed, sad, concerned, angry and furious. These are temporary presentation cues, not stored user-emotion labels. Never infer the user's emotion from the face.
3. **Facial motion:** independently animate brows, eyelids, eye shape, gaze, blink, cheeks and mouth, then blend them into one coherent expression. Transitions must be smooth, not abrupt swaps between static drawings. Speaking motion is separate from emotional mouth shape.

The model can issue the internal `setLiveExpression` signal when its own response tone meaningfully changes. The signal is visual-only and must never be spoken. A local classifier is a fallback, not a replacement for contextual model judgment. A model hint temporarily has priority over the fallback classifier.

## Speaking and mouth movement

The native Gemini Live SDK-managed audio path currently exposes output transcription but no reliable callback for the exact audio samples being played by the speaker. In that path, the app may use the assistant output timing as a speaking window and a smooth Lumo-inspired mouth waveform; this is animation, not phoneme-accurate lip sync.

The app-owned regional receive path exposes PCM chunks and can support an audio-energy envelope. That signal must only be described as available in that path; it must not be presented as a universal playback callback for standard Live. Do not add a second microphone, another cloud TTS service, or paid dependency to obtain mouth motion. If a future SDK callback exposes actual playback samples, it may replace the estimate after validation.

## Current implementation checkpoint — 2026-12-25

- The active Live renderer is now a self-contained native Jetpack Compose vector face, not the OpenBone renderer. This keeps the face visible even if rigged asset loading fails. The OpenBone prototype and assets remain inactive research material and are not the current visual output.
- The renderer has an almond-shaped eye design, irises/highlights, brows, nose, cheeks, mouth and distinct Juanita/José styling. It is not yet final user-accepted artwork.
- `LiveFaceMotionEngine` is now connected to the active renderer for timed blinks, subtle gaze shifts and a smooth Lumo-inspired mouth waveform while the assistant-speaking state is active.
- Emotional values animate independently for eye openness, brow lift and mouth curvature. Added contextual states include affectionate, perplexed, disappointed, sad and concerned, alongside attentive, thinking, curious, surprised, delighted, embarrassed, angry and furious.
- The model's `setLiveExpression` tool and local fallback classifier are updated to use the expanded states.
- The camera remains a separate opt-in panel. Hiding the face does not stop Live; terminating voice remains a separate action. No camera frames are used to infer emotion.
- Candidate version is 0.11.43 / versionCode 82. Package ID and permanent signing setup are unchanged. PR #58 remains draft/open/unmerged; do not merge or alter `main`/`stable` without explicit approval.
- These source changes still require exact-head CI and real-device visual testing. Do not claim final expressivity, accurate lip sync, or a ready APK until those checks pass on the Samsung Note10+ and S22 Ultra and the user accepts the result.

## Acceptance criteria

1. A face is always visibly rendered; renderer failure must not produce a blank black Live screen.
2. Expressions are immediately distinguishable by coordinated eyes, brows, lids, gaze and mouth—not merely a label changing above a static face.
3. Blinks, gaze shifts, subtle breathing and speaking motion look natural and do not become repetitive or distracting.
4. Contextual expressions change appropriately during a real conversation and return smoothly to attentive/calm after the moment passes.
5. Juanita and José are recognizably distinct in styling and expressive behavior.
6. Mouth animation begins and settles with assistant speech. Describe the signal honestly; do not claim phoneme-accurate synchronization without a verified playback callback.
7. Camera controls remain separate and opt-in. Hiding the face and ending the voice remain distinct actions.
8. Build/runtime tests and device validation pass on Note10+ (Android 12) and S22 Ultra before calling the feature complete.

## Next work

Improve the face's visual design and character-specific expression profiles, then validate actual expression changes during conversations on both phones. Once the Live face is accepted, return to the product roadmap's next substantive priority: memory reliability, including deterministic recent-context retrieval, historical search, corrections, provenance and anti-hallucination tests.
