# Juanita AI — repository-wide engineering rules

All AI coding agents and human contributors must follow these rules.

## Protected project invariants
- The sole cumulative development lane is PR #58 on `integration/unified-rollup-2026-11-18`. Do not work on superseded PRs or branches.
- PR #58 must remain open/draft and must never be merged, released or published without explicit user approval.
- Protected production baseline v0.11.12 / versionCode 51 / application ID `ai.juanita.app` remains unchanged. The latest user-verified functional checkpoint on PR #58 is v0.11.25 / versionCode 64 (alarm and morning briefing tested on device 2026-12-06); distinguish this from later unverified candidates. Debug application ID remains `ai.juanita.app.debug`.
- Preserve production signing identity, upgrade compatibility, existing Android Keystore keys, encrypted schemas and all user data.
- Exactly one character identity is active per voice session. Shared durable user knowledge may be visible to all characters; transcript episodes and private memories remain scoped to the exact stable DigitalIdentity ID. Never infer ownership from display name or gender.
- Character voice, language, dialect and personality are independent configuration. Gemini Live native voice is the active speech path; separate cloud TTS remains disabled.
- Exactly five tabs: Home, Sveglia, Settaggi, Memoria, Altro. The former Avatar tab/studio/photo-avatar feature is removed; Live graphical expressions are part of Home/Live.
- No paid APIs, services, hosted databases, GPUs, subscriptions, usage-based billing or Firebase Blaze.
- No raw microphone audio retention. Never expose transcripts, personal memories, credentials or keys in logs.
- The approved Live graphical face is an active priority: local Compose face, state/emotion-driven expressions, no camera-based user-emotion inference. The separate Avatar/photo/studio feature is removed. Memory completion follows the first expressive Live pass; optional camera-based expression signals are a later, consent-only study.

## Required reading
Before substantial work, read `docs/PRODUCT_ROADMAP.md`, `docs/MEMORY_ARCHITECTURE.md`, `.github/agents/juanita-chief-engineer.agent.md`, then inspect current implementation, tests, manifest, Gradle configuration and the latest PR #58 diff.

## Approved execution order
1. **Immediate active sprint — OLED Live face:** complete Juanita and José as genuinely distinct, expressive, smoothly animated OLED rigs. Verify eye/lid/brow/mouth behavior, emotional overlays, speaking-state transitions, full-screen lifecycle, portrait/landscape, and the reported black-screen/no-response symptom. Keep camera viewing as a separate explicit opt-in feature. Do not alter Gemini Live audio, memory data, keys, package identity or signing during this face slice.
2. **After user acceptance of both faces — reliability/device safety:** audio lifecycle, confirmed microphone teardown, reconnect, audio routing, wake locks, thermal/battery, encrypted storage integrity, Main-thread I/O, diagnostic logging and archive scalability.
3. C3 controlled conversational presence with explicit consent and visible state; no hidden listening or unsolicited activation.
4. C4 character engine and learning: independent character settings, shared durable user knowledge, exact-identity private episodes, grounded retrieval and corrections.
5. C5 encrypted memory/archive: execute M1–M7, preserve existing user data and Keystore keys, provenance, corrections, deletion/index consistency, migration, export/restore and scale tests.
6. Personal Organizer and Agenda.
7. Optional camera-based expression signals are a later, separately approved feasibility phase; the photo-avatar and Avatar Studio remain removed.

## Definition of done
- Establish exact branch and HEAD before editing.
- Reproduce or isolate the issue; do not guess.
- Identify data-loss, privacy, lifecycle, concurrency, battery and compatibility risks.
- Add regression tests with the smallest safe fix.
- No disk/network/model work on Android Main or real-time audio callbacks.
- Run focused tests, JVM tests, instrumentation, static analysis and debug package identity checks as applicable.
- Review the full diff for scope, weakened tests, privacy leaks, migration hazards and unrelated changes.
- Report exact test outcomes, skipped checks and physical-device requirements.
- Emulator/CI success never proves Samsung microphone teardown, real routing, thermals, battery or upgrade compatibility.
- Never silently drop durable transcript events or claim unavailable encrypted memory is empty.
- Never replace a lost Keystore key while ciphertext exists.
- Never merge, release, publish, change signing or alter stable branch without explicit user approval.
