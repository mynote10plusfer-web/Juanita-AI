# Unified cumulative integration audit — 2026-11-18

## Purpose

This branch is the single cumulative development lane for the 0.11.12 code line. It is intentionally based on the most advanced battery/thermal/voice candidate (PR #49 head), not on the older default `main` source or on the narrower PR #57 branch.

## Verified baseline

- Baseline commit: `416be802e551e9b691ab8bbbdf57d90ac9e45106` (PR #49 head).
- App metadata: `versionName=0.11.12`, `versionCode=51`, `applicationId=ai.juanita.app`.
- Debug builds remain isolated with `.debug` suffix.
- This baseline already contains the earlier archive/journal, durable encrypted memory queue, memory association engine, reflection cues, C3 policy foundation, alarm system, vision/search, Avatar call foundation, voice/TTS routing, regional manual microphone ownership, VAD configuration, background Live idle safety and thermal/battery diagnostics.
- Code-level checks confirmed the regional TTS AudioRecord owner/receiver lifecycle and the server VAD configuration already exist in this baseline; those old branch patches are not copied over again.

## Ported into this lane

- PR #50 identity-group memory boundaries:
  - durable facts are shared within feminine or masculine presentation groups;
  - private archived episodes remain tied to the exact character ID;
  - automatic-memory queues and extraction are scoped by group;
  - session context and live recall receive the selected identity's group scope;
  - manually saved memories and voice previews bind to the selected identity;
  - identity language instructions and orderly service-stop handoff are retained.
- Standard Czech and a restrained Moravian Czech profile are restored in the language selector, global dialect guidance and digital-identity instructions; unit tests cover both without Slovak mixing or dialect caricature.
- PR #57 incremental memory work:
  - existing baseline already contains the continuity metadata-only write optimization, provisional automatic-memory recall, association engine and reflection cues;
  - added the provisional-memory association regression test and retained the richer scoped retrieval path without replacing the more complete encrypted archive/journal implementation.
- PR #56 offline wake-word foundation:
  - added the isolated Sherpa-ONNX detector, fail-closed runtime policy, tests, JitPack and the Android dependency;
  - model weights are not bundled; there is no always-on listener or microphone service connection yet.

## Explicitly not claimed complete

- Wake phrase recognition is not yet wired to `JuanitaVoiceService`; model provisioning/checksum verification, user opt-in UI, serialized microphone handoff and physical-device false-positive/battery testing remain required.
- Battery and thermal policies are code-level safeguards; no new overnight physical-device battery result is claimed.
- CI and physical validation must run on this exact unified head before any APK is offered for installation.

## Safety and release boundaries

- Draft PR only. Do not merge without explicit user approval.
- No changes to production signing identity, release key, package ID, encrypted data format or stable release.
- No destructive memory migration or data deletion.
- Six existing tabs remain unchanged; no new tab.
- No paid APIs, subscriptions or hosted audio processing are introduced.
- The photoreal avatar feasibility architecture is retained as documentation only; its free-only audit concludes no current option meets photorealism, exact live-audio synchronization and zero recurring cost together. Avatar animation remains deferred; the existing static portrait and voice path are preserved.


## 2026-11-18 — Reconciliation after full PR and runtime audit

**CURRENT SOURCE OF TRUTH — supersedes any older status statement below where they conflict.**

### Git topology and cumulative lane
- PR #58 is the sole cumulative development lane and remains draft/open/unmerged. Its head is based on PR #49 head `416be802e551e9b691ab8bbbdf57d90ac9e45106`; comparison confirms exactly 35 commits ahead of that baseline. GitHub reports 710 commits relative to `main` because that is the complete historical ancestry from the older default branch, not 710 new commits added by this integration.
- PR #58 contains 80 changed files. Do not restart from PR #57, #50, #56 or another sibling branch; their selected changes are already ported or their remaining work must be ported as reviewed slices onto this lane.
- Stable production release, signing identity, package ID, local user data and main remain untouched. No merge or release without explicit user approval.

### Voice and TTS — explicit cost decision
- **Conversation voice remains Firebase SDK-managed Gemini Live.** The separate Gemini Flash TTS generation experiment remains paused because its quota/cost behavior is unacceptable for the free-only project. Do not re-enable it, audition it, or make automatic TTS calls. No Android system TTS or third-party speech provider is a fallback.
- The repository still contains the experimental `GeminiTtsSpeechOutput` implementation and regional TTS lab metadata/UI. The regional cloud test button is disabled and the normal `JuanitaVoiceService` / Home conversation path does not reference the separate generator. Treat the class as dormant legacy experiment, not an enabled capability; remove or isolate it only after reference/dependency review.
- Continue fixing native Live microphone continuity, first audible output, repeated user/assistant turns, barge-in, routing, reconnect and deterministic shutdown without creating a second active audio path.

### Offline wake phrase — requested feature, not complete
- The Settings screen currently stores a custom phrase and explicitly tells the user automatic recognition is not implemented. `SherpaOfflineWakeWordDetector` and fail-closed policy/tests exist, but the detector is not connected to `JuanitaVoiceService`; no verified model provisioning/checksum, explicit enable/disable control, foreground notification, serialized mic handoff, or device battery/false-positive acceptance exists.
- The requested phrase (default `Hola Juanita`, identity-aware for José) is a priority implementation item, not a completed feature. It must be offline after model installation, disabled by default until the user opts in, visibly listening through Android's required foreground notification, and release AudioRecord before Gemini Live acquires the microphone. On Live stop, re-arm only when consent remains enabled. Never claim DSP-level low power; measure on both Samsung devices.

### Memory, contextual reasoning and learning
- Identity-group durable knowledge, exact-character private episodes, encrypted transcript archive, automatic-memory queue, provisional automatic-memory recall, topic routing and conservative one-hop associations are present in this candidate.
- Retrieval is currently lexical with a small curated multilingual alias map; the association graph is not a general semantic model. The character prompt includes contextual/social/psychological reasoning and uncertainty rules, but the quality of reasoning depends on retrieving the right memories and supplying the right context. Remaining work: broaden tested paraphrase/context retrieval, preserve provisional-vs-confirmed provenance, detect contradictions and corrections, rank relevant episodes, measure retrieval latency, and validate large archives without re-decrypting everything.
- Never present an inference, mood estimate or association as a confirmed fact. Never silently confirm provisional memories or merge private relationship episodes between identities.

### Internet research — distinguish image search from web research
- Anonymous Wikimedia Commons image search with Openverse fallback is implemented for image retrieval and Gemini visual analysis. This is **not** general text-web research.
- General web search/grounded research is not enabled. The roadmap records Google Search grounding's free quota and subsequent metering; it must not be enabled in a way that can incur charges or require Firebase Blaze. Research must use a verified no-billing source strategy (for example, open encyclopedic/catalogue APIs with source URLs, dates, attribution and rate limits) and clearly state that this does not cover the entire Web. Do not scrape search engines or imply comprehensive web coverage.
- Juanita must keep personal memories separate from externally sourced facts, cite sources in the answer, track freshness and ask before saving durable conclusions from research.

### Presence, battery and current CI
- C3 presence policies and reflection cues exist, but the complete user-visible controls, lifecycle integration and safe proactive behavior are not accepted as complete. Any always-listening wake phrase is a separate, explicit opt-in path; it must not silently activate C3 proactive speech.
- Background Live idle timeout, WakeLock safeguards, thermal stop policy and sparse privacy-safe power diagnostics exist in code. No physical battery improvement is claimed until measured on Note10+ Android 12 and S22 Ultra Android 15.
- CI on the prior PR #58 merge candidate built the debug APK, passed JVM tests and instrumentation compilation/package identity, but API 31 instrumentation had 1 failure among 70 tests: `DigitalIdentityStoreTest.systemInstructionTurnsCharacterTraitsIntoBehaviorAndRejectsStereotypes`. The percentage formatter truncated binary floating-point values (e.g. 0.9f could become 89); it is corrected on this lane using `roundToInt()` in commit `4ef742ee0026ddc1c8a4d942205188259ec488b3`. Exact-head CI is queued; do not call it fixed until the rerun passes.

### Ordered completion gates
1. Pass exact-head CI and finish native Gemini Live audio/microphone reliability; keep separate cloud TTS paused.
2. Complete the offline wake phrase end-to-end (model provisioning/checksum, opt-in UI, foreground service, serialized audio ownership, cancellation, tests and measured device power).
3. Complete memory/context reasoning: robust recall across accumulated conversations, provisional/confirmed provenance, contradiction/correction handling, performance and backup/restore.
4. Add free-only general web research with transparent source citations, freshness, quota/rate-limit controls and no billing path.
5. Finish C3 visible controls and C4/C5 acceptance; then Personal Organizer/Agenda; Avatar animation remains last.

The six existing tabs remain the product structure. Do not add a seventh tab or split these capabilities into another application.


### Additional wake-word model/API finding (2026-11-18)
- The Spanish sherpa-onnx candidate model card declares Apache-2.0 and approximately 3.3M parameters, but its published evaluation covers only five safety phrases on one 536.7-second clip; it warns about spontaneous, far-field, noisy and strongly accented speech. That does not validate “Hola Juanita” or “Hola José”.
- Source audit found a concrete defect in the isolated prototype: it sets `keywordsFile = ""` and passes the raw user phrase to `KeywordSpotter.createStream(phrase)`. The sherpa Kotlin API forwards that string directly to native code. For the selected BPE model, the API expects BPE pieces separated by spaces (and multiple phrases separated by `/`), not raw natural-language text. Implement a real SentencePiece BPE encoder or a verified bounded local keyword file before service integration. Never mark the wake phrase functional until this is corrected and acoustically tested.


## 2026-11-18 22:37 — Runtime source reconciliation after wake integration

This entry supersedes earlier statements in this audit that the wake detector is not connected to the service.

- Current PR #58 source now wires `ACTION_ENABLE_WAKE` and `ACTION_DISABLE_WAKE` into `JuanitaVoiceService`. The service starts the foreground microphone service only after the explicit user action and runtime microphone permission, provisions the pinned model, starts Sherpa while idle, and stops the detector before Gemini Live owns the microphone.
- After Gemini Live has confirmed both microphone capture teardown and session shutdown, the service re-arms Sherpa only if the opt-in is still enabled. Explicit OFF clears the saved wake start configuration and stops the idle detector. A failed detector setup disables wake listening and reports the error rather than silently retrying.
- The installer downloads the five pinned model/tokenizer assets and verifies byte size plus SHA-256, then writes a local phrase-specific keyword file. The canonical SentencePiece output for `Hola Juanita` and `Hola José` is pinned in `WakeWordPhraseCatalog`; the workflow regenerates both and checks their exact hashes and vocabulary coverage.
- Settings currently exposes only those two supported phrases; arbitrary custom phrases are not yet supported. Changing the phrase while listening first disables the existing detector so a stale keyword stream is not left active.
- CI evidence from prior head `0b020db6df51453238f2efc10e2e66238f517cb5`: debug APK build passed, JVM tests passed, wake model/tokenizer validation passed; API 31 instrumentation was cancelled when newer commits superseded that run. Current code head at this audit update is newer and has no completed exact-head CI result yet.
- No APK from the prior run is being offered as a test build. No physical Note10+ Android 12 or S22 Ultra Android 15 tests have been run; background/screen-off behavior, false accepts/misses, audio ownership, idle CPU/RAM, battery and thermal performance remain unverified.
- The Sherpa model's published evaluation is not evidence of accuracy for either user phrase in real environments. Do not claim a low-power DSP path, guaranteed screen wake, or reliable recognition before measured acceptance.


## 2026-11-18 22:41 — Identity-aware phrase and installer hardening

- Added canonical phrase catalog for `Hola Juanita` and `Hola José`, with exact BPE keyword-line SHA-256 values verified against the downloaded pinned model using SentencePiece 0.2.1.
- The active character's presentation now selects the default wake phrase. Editing the phrase or switching between the two supported defaults disables an already armed detector before the new phrase is selected.
- The installer no longer downloads a single hard-coded keyword file. It downloads the five model/tokenizer assets, verifies their pinned sizes and SHA-256 values, checks free storage before staging, then atomically writes the selected phrase's locally generated and hash-verified keyword/manifest files.
- The foreground notification now reports download progress; Settings displays the approximate first-install download size (14.5 MB).
- Added JVM tests for supported phrases, canonical BPE lines and hashes.
- Current code head before the documentation-only updates: `0c735ebe687422156ac5a17fac082afde2a8be68`. The associated run `44413621021` was cancelled during subsequent branch updates; no complete CI result exists for the current code. Do not offer an APK yet.
- Remaining: exact-head CI, acoustic false-accept/miss testing, microphone handoff and screen-off/background validation, 5–8 sample suitability flow, physical battery/thermal measurements on both Samsung devices, and localized wake feedback acceptance.

## 2026-12-02 — Eccezione vocale d'emergenza approvata dall'utente

- La regola storica «nessun Android system TTS fallback» resta valida per le conversazioni ordinarie: Gemini Live nativo è l'unica voce normale; il generatore cloud Gemini TTS resta sospeso.
- Nuova eccezione strettamente limitata: l'utente ha approvato Android TextToSpeech locale per annunciare interruzione/riconnessione/ripristino/fallimento Gemini Live quando il display è spento. Nome, lingua e presentazione vengono dalla persona attiva. Non è un secondo percorso di conversazione e non usa servizi cloud.
- Il fallback locale non cambia le decisioni su wake word, memoria, identità o costi; richiede collaudo hardware e resta non verificato finché le prove reali non sono completate.
