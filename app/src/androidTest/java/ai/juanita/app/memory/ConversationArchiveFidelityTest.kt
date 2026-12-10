package ai.juanita.app.memory

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ConversationArchiveFidelityTest {

    @Before
    fun enableArchiveForThisTest() {
        // clearAll() is a privacy reset and deliberately disables archiving;
        // each test opts back in explicitly before exercising archive behavior.
        EncryptedMemoryStore(InstrumentationRegistry.getInstrumentation().targetContext)
            .setConversationArchiveEnabled(true)
    }

    @Test
    fun preservesLongUnicodeTurnExactlyAcrossStoreInstances() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "fidelity-${UUID.randomUUID()}"
        val original = buildString {
            append("Riccardo — conversazione integrale. ")
            repeat(250) {
                append("Parole accentate: perché, città, più; español: mañana, corazón; čeština: příliš žluťoučký. ")
            }
        }
        assertTrue(original.length > 1_800)

        try {
            EncryptedMemoryStore(context).appendConversationTurn(
                sessionId = sessionId,
                role = "USER",
                text = original,
                timestampMillis = 1_800_000_000_000L
            )

            // A fresh store instance verifies that the assertion reads encrypted disk data,
            // rather than an in-memory copy retained by the writer.
            val restored = EncryptedMemoryStore(context).listConversationTurns(sessionId)
            assertEquals(1, restored.size)
            assertEquals(original.length, restored.single().text.length)
            assertEquals(original, restored.single().text)
        } finally {
            EncryptedMemoryStore(context).deleteConversation(sessionId)
        }
    }

    @Test
    fun preservesSeparateTurnsAndTheirOrder() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "order-${UUID.randomUUID()}"
        val first = "Prima battuta — " + "á".repeat(2_000)
        val second = "Seconda battuta — " + "β".repeat(2_100)

        try {
            val store = EncryptedMemoryStore(context)
            store.appendConversationTurn(sessionId, "USER", first, 1_800_000_000_000L)
            store.appendConversationTurn(sessionId, "ASSISTANT", second, 1_800_000_000_001L)

            val restored = EncryptedMemoryStore(context).listConversationTurns(sessionId)
            assertEquals(listOf(first, second), restored.map { it.text })
            assertEquals(listOf("USER", "ASSISTANT"), restored.map { it.role })
        } finally {
            EncryptedMemoryStore(context).deleteConversation(sessionId)
        }
    }
    @Test
    fun appendsTranscriptAsIndependentEncryptedFramesAcrossStoreInstances() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "journal-${UUID.randomUUID()}"
        val store = EncryptedMemoryStore(context)
        val expected = (0 until 160).map { index -> "Turno $index — contenuto unicode áβč ".repeat(8) }
        try {
            expected.forEachIndexed { index, value ->
                store.appendConversationTurn(sessionId, if (index % 2 == 0) "USER" else "ASSISTANT", value, 1_800_000_000_000L + index)
            }
            val journal = File(context.filesDir, "conversation_archive/$sessionId.journal")
            assertTrue("New turns must use an append-only encrypted journal", journal.isDirectory)
            assertEquals(expected.size, journal.listFiles { file -> file.isFile && file.name.endsWith(".enc") }?.size)
            val restored = EncryptedMemoryStore(context).listConversationTurns(sessionId)
            assertEquals(expected, restored.map { it.text })
            assertEquals(expected.size, restored.size)
        } finally {
            store.deleteConversation(sessionId)
        }
    }

    @Test
    fun compactsJournalWithoutLosingTurnsAndAllowsSubsequentAppend() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "compact-${UUID.randomUUID()}"
        val store = EncryptedMemoryStore(context)
        try {
            repeat(6) { index ->
                store.appendConversationTurn(sessionId, "USER", "messaggio-$index", 1_800_000_000_000L + index)
            }
            store.deleteConversationRange(sessionId, 1_800_000_000_002L, 1_800_000_000_004L)
            val directory = File(context.filesDir, "conversation_archive")
            assertTrue(File(directory, "$sessionId.enc").isFile)
            assertTrue(!File(directory, "$sessionId.journal").exists())
            store.appendConversationTurn(sessionId, "ASSISTANT", "dopo-compattazione", 1_800_000_000_006L)
            val restored = EncryptedMemoryStore(context).listConversationTurns(sessionId)
            assertEquals(listOf("messaggio-0", "messaggio-1", "messaggio-4", "messaggio-5", "dopo-compattazione"), restored.map { it.text })
        } finally {
            store.deleteConversation(sessionId)
        }
    }

    @Test
    fun carriesForwardLatestInterruptedSnapshotToNewSession() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val olderSession = "interrupted-old-" + UUID.randomUUID()
        val latestSession = "interrupted-latest-" + UUID.randomUUID()
        val nextSession = "interrupted-next-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        try {
            store.appendContinuityTurn(olderSession, "USER", "Argomento precedente non più attuale.", 1_800_000_000_000L)
            store.appendContinuityTurn(latestSession, "USER", "Stavamo correggendo la riconnessione vocale.", 1_800_000_000_100L)
            store.appendContinuityTurn(latestSession, "ASSISTANT", "Dobbiamo conservare il contesto dopo una caduta.", 1_800_000_000_200L)

            val recovered = EncryptedMemoryStore(context).carryForwardLatestContinuitySnapshot(nextSession)

            assertTrue(recovered.contains("riconnessione vocale"))
            assertTrue(recovered.contains("conservare il contesto"))
            assertTrue(EncryptedMemoryStore(context).buildContinuityContext(latestSession).isBlank())
            assertTrue(EncryptedMemoryStore(context).buildContinuityContext(olderSession).isBlank())

            store.appendContinuityTurn(nextSession, "USER", "Riprendiamo da dove eravamo rimasti.")
            val continued = EncryptedMemoryStore(context).buildContinuityContext(nextSession)
            assertTrue(continued.contains("riconnessione vocale"))
            assertTrue(continued.contains("Riprendiamo da dove eravamo rimasti"))
        } finally {
            store.clearContinuitySnapshots()
        }
    }

    @Test
    fun activeConversationContinuitySurvivesStoreRecreationAndIgnoresArchivePause() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "continuity-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        val archiveWasEnabled = store.isConversationArchiveEnabled
        try {
            store.setConversationArchiveEnabled(false)
            store.appendContinuityTurn(sessionId, "USER", "Stiamo progettando il promemoria locale cifrato.")
            store.appendContinuityTurn(sessionId, "ASSISTANT", "Prima completiamo il recupero della conversazione.")
            val restored = EncryptedMemoryStore(context).buildContinuityContext(sessionId)
            assertTrue(restored.contains("promemoria locale cifrato"))
            assertTrue(restored.contains("recupero della conversazione"))
            assertTrue(EncryptedMemoryStore(context).listConversationTurns(sessionId).isEmpty())
            EncryptedMemoryStore(context).clearContinuitySnapshot(sessionId)
            assertTrue(EncryptedMemoryStore(context).buildContinuityContext(sessionId).isBlank())
        } finally {
            store.clearContinuitySnapshot(sessionId)
            store.setConversationArchiveEnabled(archiveWasEnabled)
        }
    }

    @Test
    fun liveRecallReturnsRecentActiveSessionTurnsEvenWhenQueryHasNoMatchingKeywords() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "recent-recall-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        try {
            store.appendContinuityTurn(
                sessionId,
                "USER",
                "Ho appena detto che la riunione è alle diciotto e trenta."
            )
            store.appendContinuityTurn(
                sessionId,
                "ASSISTANT",
                "Va bene, terrò presente l'orario delle diciotto e trenta."
            )

            val recalled = EncryptedMemoryStore(context).buildRelevantRecallContext(
                query = "te l'ho appena detto",
                activeSessionId = sessionId
            )

            assertTrue("Recent user information must be returned without lexical matching",
                recalled.contains("la riunione è alle diciotto e trenta"))
            assertTrue("The immediate assistant context should be included as well",
                recalled.contains("terrò presente l'orario"))
            assertTrue(recalled.contains("RECENT ACTIVE CONVERSATION"))
        } finally {
            store.clearContinuitySnapshot(sessionId)
        }
    }

    @Test
    fun continuityWritesDoNotEnumerateOrDecryptIndependentMemoryFiles() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "continuity-isolation-" + UUID.randomUUID()
        val memoryDirectory = File(context.filesDir, "encrypted_memories").apply { mkdirs() }
        val unrelatedMemoryFile = File(memoryDirectory, "continuity-probe-" + UUID.randomUUID() + ".mem")
        val store = EncryptedMemoryStore(context)
        try {
            // A damaged unrelated memory file must not block short-lived continuity updates.
            // Full memory reads should still detect the damaged file through their normal path.
            unrelatedMemoryFile.writeBytes(byteArrayOf(1, 2, 3, 4))
            store.appendContinuityTurn(sessionId, "USER", "Continuità isolata dalle memorie permanenti.")
            val restored = EncryptedMemoryStore(context).buildContinuityContext(sessionId)
            assertTrue(restored.contains("Continuità isolata"))
            assertTrue("Continuity persistence must leave unrelated memory ciphertext untouched",
                unrelatedMemoryFile.isFile && unrelatedMemoryFile.readBytes().contentEquals(byteArrayOf(1, 2, 3, 4)))
        } finally {
            unrelatedMemoryFile.delete()
            store.clearContinuitySnapshot(sessionId)
        }
    }

    @Test
    fun recallReportsUnreadableArchiveInsteadOfTreatingItAsNoHistory() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "corrupt-" + UUID.randomUUID()
        val archiveDirectory = File(context.filesDir, "conversation_archive").apply { mkdirs() }
        val corruptArchive = File(archiveDirectory, "$sessionId.enc")

        try {
            // Simulate an unreadable encrypted archive without touching any user data.
            corruptArchive.writeBytes(byteArrayOf(1, 2, 3, 4))
            val failure = runCatching {
                EncryptedMemoryStore(context).buildRelevantRecallContext("ricordo conversazione")
            }.exceptionOrNull()

            assertNotNull("Recall must surface the unreadable archive instead of returning an empty result.", failure)
            assertTrue(failure is IllegalStateException)
            assertTrue(failure?.message.orEmpty().contains("retrieval is incomplete"))
        } finally {
            corruptArchive.delete()
        }
    }


    @Test
    fun storesMoreThanOneHundredMemoriesAndMoreThanThirtyTwoThousandCharacters() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = EncryptedMemoryStore(context)
        val ids = mutableSetOf<String>()
        val longText = "Ricordo esteso — " + "contenuto verificabile áβč. ".repeat(45)
        try {
            repeat(105) { index ->
                val item = store.addMemory(
                    text = "Memoria-$index — $longText",
                    category = "general",
                    source = "user_saved",
                    confirmedByUser = true
                )
                ids += item.id
            }
            val restored = EncryptedMemoryStore(context).listMemories().filter { it.id in ids }
            assertEquals("All 105 independent memory records must survive recreation", 105, restored.size)
            assertTrue("Aggregate memory text must exceed the removed 32 KB ceiling",
                restored.sumOf { it.text.length } > 32_000)
            assertTrue("A single memory must no longer be truncated to 500 characters",
                restored.all { it.text.length > 500 })
        } finally {
            store.deleteMemories(ids)
        }
    }

    @Test
    fun migratesLegacyTranscriptRecordsBeforeTheOldThreeHundredTurnLimitCanDropThem() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "legacy-migration-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        val legacyRecords = JSONArray()
        val expected = (0 until 301).map { index ->
            val id = "legacy-turn-" + index
            legacyRecords.put(JSONObject().apply {
                put("kind", "turn")
                put("id", id)
                put("sessionId", sessionId)
                put("role", if (index % 2 == 0) "USER" else "ASSISTANT")
                put("text", "Legacy transcript entry " + index)
                put("createdAt", 1_800_000_000_000L + index)
                put("personaId", "persona-legacy")
            })
            "Legacy transcript entry " + index
        }
        try {
            val writer = EncryptedMemoryStore::class.java.getDeclaredMethod(
                "writeRecords",
                JSONArray::class.java,
                Boolean::class.javaPrimitiveType
            ).apply { isAccessible = true }
            writer.invoke(store, legacyRecords, true)
            val restored = EncryptedMemoryStore(context).listConversationTurns(sessionId)
            assertEquals("Legacy turns must migrate before the old 300-turn ceiling is applied", 301, restored.size)
            assertEquals(expected, restored.map { it.text })
            assertTrue(restored.all { it.personaId == "persona-legacy" })
        } finally {
            store.deleteConversation(sessionId)
            store.clearAll()
        }
    }


    @Test
    fun readsEncryptedTranscriptInChronologicalPagesWithoutLosingOrRepeatingTurns() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "paged-journal-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        val expected = (0 until 47).map { index ->
            "Pagina archivio turno $index — contenuto áβč"
        }
        try {
            expected.forEachIndexed { index, value ->
                store.appendConversationTurn(
                    sessionId,
                    if (index % 2 == 0) "USER" else "ASSISTANT",
                    value,
                    1_800_000_000_000L + index
                )
            }

            val first = EncryptedMemoryStore(context).listConversationTurnsPage(sessionId, 0, 10)
            assertEquals(47, first.totalCount)
            assertEquals(10, first.turns.size)
            assertTrue(first.hasMore)
            assertEquals(expected.take(10), first.turns.map { it.text })

            val collected = mutableListOf<String>()
            for (pageIndex in 0..4) {
                val page = EncryptedMemoryStore(context).listConversationTurnsPage(sessionId, pageIndex, 10)
                assertEquals(47, page.totalCount)
                collected += page.turns.map { it.text }
                assertEquals(pageIndex < 4, page.hasMore)
            }
            assertEquals("Every archived turn must appear exactly once across pages", expected, collected)

            val beyondEnd = EncryptedMemoryStore(context).listConversationTurnsPage(sessionId, 99, 10)
            assertTrue(beyondEnd.turns.isEmpty())
            assertEquals(47, beyondEnd.totalCount)
            assertTrue(!beyondEnd.hasMore)
        } finally {
            store.deleteConversation(sessionId)
        }
    }


    @Test
    fun archiveIndexIsRebuiltOnDemandInsteadOfRewrittenForEveryNewTurn() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "lazy-index-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        val indexFile = File(context.filesDir, "conversation_recall_index.enc")
        val archiveWasEnabled = store.isConversationArchiveEnabled
        store.setConversationArchiveEnabled(true)
        try {
            store.appendConversationTurn(sessionId, "USER", "La riunione sul progetto Quercia è fissata per lunedì.")
            val firstSearch = store.buildRelevantRecallContext("progetto Quercia")
            assertTrue(firstSearch.contains("progetto Quercia"))
            assertTrue("A search should build the derived archive index", indexFile.isFile)

            store.appendConversationTurn(sessionId, "ASSISTANT", "Per il progetto Quercia, la scadenza concordata è venerdì.")
            assertFalse("Appending a turn should invalidate, not rewrite, the derived index", indexFile.exists())

            val refreshedSearch = EncryptedMemoryStore(context).buildRelevantRecallContext("progetto Quercia")
            assertTrue(refreshedSearch.contains("lunedì"))
            assertTrue(refreshedSearch.contains("venerdì"))
            assertTrue("The next search should rebuild the derived index", indexFile.isFile)
        } finally {
            store.deleteConversation(sessionId)
            store.setConversationArchiveEnabled(archiveWasEnabled)
        }
    }



    @Test
    fun retrievalPrefersRecentTurnWhenOlderTurnHasSameKeywords() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "recency-ranking-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        val query = "zebraverde progetto ricorrente"
        val olderText = "zebraverde progetto ricorrente — decisione precedente."
        val recentText = "zebraverde progetto ricorrente — decisione aggiornata."
        try {
            store.appendConversationTurn(
                sessionId, "USER", olderText,
                System.currentTimeMillis() - 120L * 24L * 60L * 60L * 1000L
            )
            store.appendConversationTurn(
                sessionId, "USER", recentText,
                System.currentTimeMillis()
            )

            val hits = EncryptedMemoryStore(context).searchArchivedTurns(
                query = query,
                limit = 2,
                personaId = null
            )

            assertEquals(2, hits.size)
            assertTrue(
                "Recent matching information should rank ahead of an older turn with identical keywords",
                hits.first().turn.text.contains("decisione aggiornata")
            )
        } finally {
            store.deleteConversation(sessionId)
        }
    }


    @Test
    fun archiveRecallPreservesExactCharacterOwnershipAndActiveSessionIsNotDuplicated() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sessionId = "persona-recall-" + UUID.randomUUID()
        val store = EncryptedMemoryStore(context)
        val personaA = "juanita-paisa-test"
        val personaB = "juanita-canaria-test"
        val now = System.currentTimeMillis()
        try {
            store.appendConversationTurn(
                sessionId, "USER", "quercia-ambra decisione privata Paisa",
                now, personaA
            )
            store.appendConversationTurn(
                sessionId, "USER", "quercia-cobalto decisione privata Canaria",
                now + 1L, personaB
            )

            val personaAHits = store.searchArchivedTurns(
                query = "quercia ambra decisione",
                limit = 10,
                personaId = personaA
            )
            assertEquals(1, personaAHits.size)
            assertEquals(personaA, personaAHits.single().turn.personaId)
            assertTrue(personaAHits.single().turn.text.contains("Paisa"))

            val personaBHits = store.searchArchivedTurns(
                query = "quercia cobalto decisione",
                limit = 10,
                personaId = personaB
            )
            assertEquals(1, personaBHits.size)
            assertEquals(personaB, personaBHits.single().turn.personaId)
            assertTrue(personaBHits.single().turn.text.contains("Canaria"))

            assertTrue(
                "A character must not retrieve another character's private episode",
                store.searchArchivedTurns("ambra paisa", 10, personaId = personaB).isEmpty()
            )

            val activeText = "stella violetta continuita corrente"
            store.appendConversationTurn(sessionId, "USER", activeText, now + 2L, personaA)
            store.appendContinuityTurn(sessionId, "USER", activeText, now + 2L, personaA)
            val packet = store.buildRelevantRecallContext(
                query = "stella violetta",
                // Match the production service call: activeSessionId alone must prevent
                // this same session from being re-added as a historical archive result.
                personaId = personaA,
                activeSessionId = sessionId
            )
            assertEquals(
                "The active-session turn must appear once, not again as a historical episode",
                1,
                Regex("stella violetta continuita corrente").findAll(packet).count()
            )
            assertFalse(packet.contains("decisione privata Canaria"))
        } finally {
            store.deleteConversation(sessionId)
            store.clearContinuitySnapshot(sessionId)
        }
    }

    @Test
    fun recalledContextIncludesExactSourceIdsDatesRolesAndMemoryRecordSource() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = EncryptedMemoryStore(context)
        val sessionId = "provenance-" + UUID.randomUUID()
        val personaScope = "juanita-female-shared-provenance-test"
        val timestamp = System.currentTimeMillis()
        val memory = store.addMemory(
            text = "Il progetto Cobalto Quercia ha una scadenza concordata a giugno.",
            category = "project",
            source = "user_corrected",
            confidence = 1f,
            confirmedByUser = true,
            sensitive = false,
            topic = "projects",
            personaId = personaScope
        )
        try {
            store.appendConversationTurn(
                sessionId = sessionId,
                role = "USER",
                text = "Nel progetto Cobalto Quercia la decisione registrata è venerdì.",
                timestampMillis = timestamp,
                personaId = personaScope
            )
            val episode = store.searchArchivedTurns(
                query = "Cobalto Quercia decisione registrata",
                limit = 1,
                personaId = personaScope
            ).single()
            val packet = EncryptedMemoryStore(context).buildRelevantRecallContext(
                query = "Cobalto Quercia decisione scadenza",
                personaId = personaScope,
                memoryScopeId = personaScope
            )
            val expectedDate = java.text.SimpleDateFormat(
                "yyyy-MM-dd HH:mm",
                java.util.Locale.ROOT
            ).format(java.util.Date(timestamp))
            val expectedMemoryDate = java.text.SimpleDateFormat(
                "yyyy-MM-dd",
                java.util.Locale.ROOT
            ).format(java.util.Date(memory.createdAtMillis))

            assertTrue("Curated memory output must identify its exact record ID",
                packet.contains("memory_id=${memory.id}"))
            assertTrue("Curated memory output must preserve its source classification",
                packet.contains("record_source=user_corrected"))
            assertTrue("Curated memory output must identify its shared/persona scope",
                packet.contains("scope=$personaScope"))
            assertTrue("Curated memory output must include its recorded date",
                packet.contains("recorded $expectedMemoryDate"))

            assertTrue("Episode output must identify the encrypted source archive",
                packet.contains("source=conversation_archive"))
            assertTrue("Episode output must identify the source session",
                packet.contains("session=$sessionId"))
            assertTrue("Episode output must identify the exact source turn",
                packet.contains("turn=${episode.turn.id}"))
            assertTrue("Episode output must preserve persona ownership",
                packet.contains("persona=$personaScope"))
            assertTrue("Episode output must preserve its timestamp and role",
                packet.contains("$expectedDate; role=USER"))
        } finally {
            store.deleteConversation(sessionId)
            store.deleteMemories(setOf(memory.id))
        }
    }

    @Test
    fun userCorrectionSupersedesOldFactAndPreservesCharacterScopeAndAuditTrail() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = EncryptedMemoryStore(context)
        val personaScope = "juanita-female-shared-test"
        val original = store.addMemory(
            text = "La preferenza di test era voce rapida",
            category = "communication",
            source = "user_saved",
            confidence = 0.9f,
            confirmedByUser = true,
            sensitive = false,
            personaId = personaScope
        )
        try {
            assertTrue(store.updateMemory(original.id, "La preferenza corretta è voce lenta e melodica"))

            val history = store.listAllMemories().associateBy { it.id }
            val superseded = history[original.id]
            assertNotNull(superseded)
            assertNotNull(superseded!!.supersededBy)

            val corrected = history[superseded.supersededBy]
            assertNotNull(corrected)
            assertEquals("La preferenza corretta è voce lenta e melodica", corrected!!.text)
            assertEquals("user_corrected", corrected.source)
            assertEquals("communication", corrected.category)
            assertEquals(personaScope, corrected.personaId)
            assertTrue(corrected.confirmedByUser)
            assertEquals(1.0f, corrected.confidence, 0.0001f)
            assertTrue(corrected.createdAtMillis >= original.createdAtMillis)

            val active = store.listMemories().associateBy { it.id }
            assertFalse(active.containsKey(original.id))
            assertTrue(active.containsKey(corrected.id))
            assertFalse(store.updateMemory(original.id, "Tentativo di riscrivere il fatto superato"))
            assertTrue(store.updateMemory(corrected.id, corrected.text))
        } finally {
            store.deleteMemories(setOf(original.id) + store.listAllMemories()
                .filter { it.personaId == personaScope }
                .map { it.id })
        }
    }

    @Test
    fun fullMemoryResetRemovesFactsPendingQueueContinuityArchiveAndIndexes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val store = EncryptedMemoryStore(context)
        val sessionId = "full-reset-" + UUID.randomUUID()
        val previousGeneration = store.memoryClearVersion

        store.setConversationArchiveEnabled(true)
        store.setAutomaticMemoryEnabled(true)
        val saved = store.addMemory("Fatto privato di test da cancellare")
        store.enqueuePendingAutomaticMemoryTurn("Turno in attesa da cancellare")
        store.appendContinuityTurn(sessionId, "USER", "Contesto temporaneo da cancellare")
        store.appendConversationTurn(sessionId, "USER", "Conversazione archiviata da cancellare")

        val memoryFile = File(context.filesDir, "encrypted_memories/${saved.id}.mem")
        val archiveDirectory = File(context.filesDir, "conversation_archive")
        assertTrue("The durable fact must exist before reset", memoryFile.isFile)
        assertTrue("The conversation archive must exist before reset", archiveDirectory.exists())
        assertTrue(store.buildContinuityContext(sessionId).contains("Contesto temporaneo"))

        store.clearAll()

        val reopened = EncryptedMemoryStore(context)
        assertTrue("The clear-generation fence must advance", reopened.memoryClearVersion > previousGeneration)
        assertTrue("Durable facts must be gone", reopened.listMemories().isEmpty())
        assertTrue("Archived turns must be gone", reopened.listConversationTurns(sessionId).isEmpty())
        assertTrue("Active-session continuity must be gone", reopened.buildContinuityContext(sessionId).isBlank())
        assertTrue("Pending automatic extraction must be disabled and empty",
            !reopened.isAutomaticMemoryEnabled && reopened.readPendingAutomaticMemoryTurns().isEmpty())
        assertFalse("Conversation archiving must remain disabled after reset", reopened.isConversationArchiveEnabled)
        assertFalse("The encrypted fact file must be deleted", memoryFile.exists())
        assertTrue("The private archive directory must contain no residual entries",
            archiveDirectory.listFiles().orEmpty().isEmpty())
        assertFalse("The derived memory index must be deleted",
            File(context.filesDir, "memory_recall_index.enc").exists())
        assertFalse("The derived conversation index must be deleted",
            File(context.filesDir, "conversation_recall_index.enc").exists())
    }

}
