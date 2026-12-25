# Live 2D character prototype — Juanita and José

Date: 2026-12-25

## Purpose
Replace the rejected Canvas face with two expressive, original, rigged 2D characters: feminine Juanita and masculine José. This is a focused prototype before returning to the existing product roadmap.

## Candidate runtime
OpenBone 0.5.0 (MIT) is the first candidate. Its Java/Kotlin runtime supports skeletal rigs, weighted meshes, animation mixing, constraints, state machines, events and a Jetpack Compose wrapper. The published `openbone-compose:0.5.0` and `openbone-android:0.5.0` modules declare `compileSdk = 36` and `minSdk = 24`; the current Juanita app compiles against SDK 35. Therefore integration is blocked until CI installs Android platform 36 and validates the dependency against the app's Android Gradle Plugin, Kotlin/Compose versions and API-31 emulator. Do not silently bump compileSdk or add the library before that validation. Candidate runtime documentation: https://openbone.io/runtimes/java/ and https://openbone.io/engines/android-libgdx/.

Do not add it to the production app until an isolated Android prototype proves:
- minSdk 26 compatibility; OpenBone's published Compose/Android artifacts currently require compileSdk 36, so CI must explicitly install platform 36 before integration;
- smooth rendering on API 31 and current Android;
- correct lifecycle/disposal on screen hide, call end and rotation;
- acceptable memory, CPU, battery and APK-size impact;
- asset loading from app-private assets without network or paid service.

## Character requirements
Each character needs independently riggable layers: head/face base, hair, eye whites, irises/pupils/highlights, upper/lower eyelids, brows, nose, mouth shapes, optional cheek tint and optional effect layers (sweat drop, blush, surprise marks). The two identities must not be a recolour of one face; proportions, hair, styling and voice-linked expression mapping must remain distinct.

No emoji, static sticker, childish mascot, or Canvas fallback as the final result. Expression states must include idle/calm, attentive/listening, thinking, curious, surprised, delighted/smiling, embarrassed, annoyed/angry and speaking. Blend transitions rather than swapping still images. Mouth movement during Gemini Live must be honest about its source: rhythmic motion is not phoneme-accurate lip sync.

## Integration boundaries
Keep Gemini Live audio, identity selection, camera opt-in, call controls, black OLED background and existing memory/data formats unchanged. Camera stays separate from the character renderer. Hiding the face must not stop the voice; ending the voice must remain a separate action.

## Art pipeline
The first paired concept image is a style reference only. It is flattened and cannot be used as a rig. Create original layered artwork for Juanita and José, then rig and animate them in the OpenBone editor. Do not copy Lumo assets or any sample character as the final design.

## Acceptance gates
1. Both characters visibly animate with distinct expressions and natural eye movement.
2. Blinks, gaze, brows and mouth are independently controllable.
3. At least one contextual effect (e.g. sweat drop) can appear and disappear as a separate layer.
4. Speaking animation starts/stops with the actual assistant-speaking state and settles smoothly; do not claim true lip sync unless verified from audio.
5. Demo passes build/runtime tests and device validation on Samsung Note10+ and S22 Ultra.
6. User accepts both characters before replacing the current Live screen.

## Roadmap handoff
After the two-character prototype is tested and accepted, resume the existing roadmap. Memory reliability (C5, deterministic recent-context retrieval, historical search, correction/provenance and anti-hallucination tests) remains the next substantive product priority.

No production app dependency, APK version bump, release, merge, or changes to main/stable are authorized by this design note.
