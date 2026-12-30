package ai.juanita.app.memory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualMemorySearchPolicyTest {
    private fun reference(
        id: String,
        name: String,
        category: String = "Animale",
        description: String = "",
        context: String = "",
        relationships: String = "",
        createdAt: Long = 1L
    ) = VisualMemoryReference(
        id = id,
        name = name,
        category = category,
        description = description,
        context = context,
        relationships = relationships,
        memoryScopeId = "shared:feminine",
        createdAtMillis = createdAt
    )

    @Test
    fun findsSavedPetByUserProvidedName() {
        val cat = reference("cat-1", "Milo", description = "Gatto tigrato")
        assertEquals(listOf("cat-1"), VisualMemorySearchPolicy.search("ti ricordi Milo?", listOf(cat)).map { it.id })
    }

    @Test
    fun findsReferenceThroughSavedContextAndRelationship() {
        val cat = reference(
            "cat-2",
            "Nerina",
            context = "Mi hai mostrato Nerina a casa",
            relationships = "È la sorella di Milo"
        )
        assertEquals(listOf("cat-2"), VisualMemorySearchPolicy.search("sorella di Milo", listOf(cat)).map { it.id })
    }

    @Test
    fun findsAnimalReferenceFromNaturalQuestionAboutCats() {
        val cat = reference("cat-question", "Milo", category = "Animale", description = "Gatto tigrato")
        assertEquals(
            listOf("cat-question"),
            VisualMemorySearchPolicy.search("come si chiamano i miei gatti?", listOf(cat)).map { it.id }
        )
    }

    @Test
    fun catQuestionDoesNotReturnDogReferences() {
        val cat = reference("cat", "Milo", description = "Gatto tigrato")
        val dog = reference("dog", "Rocky", description = "Cane marrone")
        assertEquals(
            listOf("cat"),
            VisualMemorySearchPolicy.search("ricordi i miei gatti?", listOf(cat, dog)).map { it.id }
        )
    }

    @Test
    fun findsVehicleByCommonSynonym() {
        val scooter = reference("vehicle-1", "Tricity 300", category = "Veicolo", description = "Scooter a tre ruote")
        assertEquals(listOf("vehicle-1"), VisualMemorySearchPolicy.search("ricordi la mia moto?", listOf(scooter)).map { it.id })
    }

    @Test
    fun findsPlaceByPluralSynonym() {
        val place = reference("place-1", "Casa", category = "Luogo", context = "Dove vive il soggetto")
        assertEquals(listOf("place-1"), VisualMemorySearchPolicy.search("show me the places", listOf(place)).map { it.id })
    }

    @Test
    fun visualFingerprintDistanceCountsDifferentBits() {
        assertEquals(0, VisualFingerprint.distance(0x55L, 0x55L))
        assertEquals(1, VisualFingerprint.distance(0x55L, 0x54L))
        assertEquals(8, VisualFingerprint.distance(0x0FL, 0xF0L))
    }

    @Test
    fun returnsNoReferenceForUnmatchedQuery() {
        val cat = reference("cat-3", "Milo", description = "Gatto tigrato")
        assertTrue(VisualMemorySearchPolicy.search("motocicletta rossa", listOf(cat)).isEmpty())
    }

    @Test
    fun ranksExactPhraseAheadOfSingleTermMatches() {
        val broad = reference("broad", "Milo", description = "Gatto")
        val exact = reference("exact", "Milo bianco", description = "Gatto bianco")
        val results = VisualMemorySearchPolicy.search("Milo bianco", listOf(broad, exact))
        assertEquals("exact", results.first().id)
    }

    @Test
    fun limitsReturnedReferencesToRequestedBound() {
        val references = (1..5).map { reference("ref-$it", "Gatto Milo $it", createdAt = it.toLong()) }
        assertEquals(2, VisualMemorySearchPolicy.search("gatto milo", references, limit = 2).size)
    }
}
