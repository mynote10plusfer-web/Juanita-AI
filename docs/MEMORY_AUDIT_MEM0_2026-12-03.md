# MEM-0 — Memory implementation audit
Date: 2026-12-03
Repository: `mynote10plusfer-web/Juanita-AI`
Branch: `integration/unified-rollup-2026-11-18`
Audited HEAD: `c667d518fcc5bd4211d380c2d375a9a84bcbe32a`
Scope: read-only audit of current implementation and tests. This document does not claim MEM-1–MEM-7 are implemented.

## Executive result

The project already has substantial memory foundations. Do not replace them or restart the archive migration. The current implementation includes encrypted per-record durable memories, encrypted conversation archives, append-only AES-GCM journal frames, encrypted continuity snapshots, a durable automatic-extraction queue, personal-profile storage, scoped retrieval, correction history, and user-facing memory controls.

The largest remaining gaps are not a missing memory feature toggle. They are queue overflow/replay guarantees, per-turn storage work that scales with the number of saved memories, archive-index rebuild cost, limited paraphrase/semantic retrieval, and stronger end-to-end correction/provenance tests.

## Verified ownership and privacy model

- Durable user knowledge is shared within the selected presentation group: `shared:feminine` and `shared:masculine`, resolved by `DigitalIdentity.sharedMemoryScopeId()` / `effectiveMemoryScopeId`.
- Conversation episodes and transcript recall remain tied to the exact stable DigitalIdentity ID. Group sharing does not merge transcripts, biographies, voices or personalities.
- Personal-profile facts are a separate encrypted store and only user-confirmed values are included in profile context.
- Raw microphone audio is not part of the archive design; stored conversation evidence is text transcript data.

## Storage and pipeline findings

### Existing strengths

1. `EncryptedMemoryStore` stores curated long-term memory records as individually AES-GCM encrypted files under app-private storage.
2. Conversation turns are appended as independent encrypted journal frames, with compatibility paths for older packed archives and legacy metadata records.
3. Active-session continuity is stored separately from optional full transcript archiving, encrypted and bounded for recovery after interruption.
4. The automatic extraction queue is encrypted and persisted before model extraction. Failed/cancelled extraction does not acknowledge the batch; successful extraction removes only the processed prefix so newer queued turns survive.
5. Automatic extraction accepts only user turns, filters sensitive content, requires a confidence threshold, limits candidate count, and distinguishes automatically suggested memories from user-confirmed memories.
6. The UI supports reviewing/confirming provisional memories, editing/deleting memories, searching the transcript archive, browsing conversations, date-range deletion, and separate reset paths. Personal profile fields are editable and separately encrypted.
7. Encrypted-store read failures are generally surfaced rather than silently treated as an empty memory list. The personal profile editor is read-only when encrypted profile data cannot be read, avoiding destructive overwrite.

### Gaps and risks to address

1. **Automatic-memory queue overflow:** the pending queue is capped at eight turns (each truncated to 1,800 characters); the engine returns `-2` when full. The service reports that the eight queued turns are retained, but the additional turn is not added to the extraction queue. The transcript is separately written to the conversation archive when archiving is enabled and to the bounded continuity snapshot, so this is not necessarily loss of the transcript; however, that overflow turn is not guaranteed to be reconsidered by automatic extraction. There is no durable archive-to-extraction replay cursor yet.
2. **Queue I/O scales with curated memory count:** queue operations call the general `readRecords()` / `writeRecords()` path. `readRecords()` loads and decrypts all per-record memory files, while `writeRecords()` reconciles/persists those files. This means a routine transcript enqueue can do work proportional to the number of saved memories, even though the pending queue itself is small. Move queue metadata to a dedicated encrypted bounded store or journal without changing existing keys or source records.
3. **Archive index is not fully incremental:** appending a transcript turn invalidates the derived archive recall index; the next archive search may rebuild it from archived turns. The index is encrypted and rebuildable, and search can decrypt selected journal frames, but repeated append/search cycles and large archives need performance measurements and incremental maintenance.
4. **Semantic recall remains limited:** archive search is primarily lexical; curated-memory retrieval has a small deterministic multilingual concept map and conservative association links. This is not general semantic/paraphrase understanding, and no cloud embeddings or paid semantic service should be added.
5. **Correction precedence needs stronger coverage:** editing a memory creates a corrected replacement and marks the previous record as superseded, preserving history. The full pipeline still needs tests proving that the newest explicit correction wins across retrieval, session restart, group sharing, summaries and archive evidence, while uncertain contradictions remain unresolved.
6. **Consolidation lifecycle needs stronger guarantees:** add crash/restart, queue saturation, duplicate retry, concurrent append/acknowledgement, pause/resume, corrupt queue/index and Keystore failure tests. A queue failure must never be reported as a successful extraction or as proof that no memory exists.
7. **Profile and memory recall are distinct:** the personal profile gives deterministic retrieval for key fields such as birth date/place/time, but it does not replace episodic search or the future structured-memory layer.

## Existing test coverage observed

- Automatic memory curation tests cover explicit high-confidence facts, user confirmation and sensitive facts.
- Conversation archive instrumentation tests cover exact long Unicode turns, role/order preservation, independent encrypted journal frames, compaction/append, continuity recovery and archive pause behavior.
- Identity namespace tests and profile-store/context tests exist in the current branch.
- The exact audited HEAD passed Android API 31 instrumentation, JVM tests, debug test build, wake model/tokenizer validation and signed Release workflow. Detekt was skipped. CI does not replace physical Samsung testing.

## MEM-1 implementation sequence recommended from this audit

1. Add a durable overflow/replay design so every eligible archived user turn can eventually be considered for extraction, with stable source turn IDs, idempotency and no duplicate memory creation.
2. Separate automatic-extraction queue I/O from curated-memory file enumeration; queue append/acknowledgement must remain bounded and must not decrypt every saved memory.
3. Add deterministic tests for queue saturation, process death between append/extract/ack, concurrent new turns during extraction, pause/resume, retry idempotency and archive replay.
4. Strengthen correction precedence and provenance tests across feminine/masculine shared scopes and exact-identity private episodes.
5. Measure queue latency, memory recall latency, heap and CPU with small and large synthetic stores before adding more expensive retrieval.

## Explicit non-goals

- No archive rewrite or destructive migration.
- No new storage encryption key and no replacement of the existing Android Keystore key.
- No transcript sharing across character IDs.
- No paid API, hosted database, cloud embeddings or recurring service.
- No extra tab; preserve Home, Avatar, Sveglia, Settaggi, Memoria and Altro.
- Offline advanced mode remains deferred until the existing application is stable.
- Avatar generation/animation remains the final product phase.
