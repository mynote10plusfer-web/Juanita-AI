package ai.juanita.app.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonaProfileBehaviorTest {
    @Test
    fun systemInstructionHonorsExplicitSicilianDialectRequestsWithoutClaimingNativeVoice() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano")

        assertTrue(instruction.contains("parla in dialetto siciliano"))
        assertTrue(instruction.contains("immediately answer in understandable conversational Sicilian"))
        assertTrue(instruction.contains("Do not refuse, say the dialect is unsupported"))
        assertTrue(instruction.contains("base locale is it-IT"))
        assertTrue(instruction.contains("does not promise a native Sicilian voice model"))
        assertTrue(instruction.contains("A later explicit request for another dialect or standard language overrides"))
    }

    @Test
    fun systemInstructionContainsContextualConversationRules() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano")

        assertTrue(instruction.contains("Answer the direct question first"))
        assertTrue(instruction.contains("at most one useful follow-up question"))
        assertTrue(instruction.contains("never assume an outing"))
        assertTrue(instruction.contains("do not end every reply with a question"))
    }

    @Test
    fun systemInstructionContainsCalibratedEmotionalAndSocialReasoning() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano")

        assertTrue(instruction.contains("tentative hypotheses"))
        assertTrue(instruction.contains("listen and acknowledge when the user is venting"))
        assertTrue(instruction.contains("avoid automatically taking the user's side"))
        assertTrue(instruction.contains("Accept corrections immediately"))
        assertTrue(instruction.contains("Do not diagnose"))
    }

    @Test
    fun systemInstructionEnforcesTruthfulnessAndMemoryGrounding() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano")

        assertTrue(instruction.contains("Never fabricate facts, memories, sources, searches"))
        assertTrue(instruction.contains("If no such tool is available"))
        assertTrue(instruction.contains("Never invent a memory or quotation"))
        assertTrue(instruction.contains("unless its real operation returned success"))
    }

    @Test
    fun systemInstructionPreservesSelectedLanguageAndPersona() {
        val instruction = PersonaProfile(name = "Juanita").toSystemInstruction("Italiano", "Español canario")

        assertTrue(instruction.contains("DEFAULT LANGUAGE: Italiano."))
        assertTrue(instruction.contains("Selected regional speech profile: Español canario"))
        assertTrue(instruction.contains("You are Juanita"))
    }
    @Test
    fun systemInstructionMakesPersonalKnowledgeGradualNotAnInterview() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano")

        assertTrue(instruction.contains("Do not run a questionnaire"))
        assertTrue(instruction.contains("ask only once in a natural opening"))
        assertTrue(instruction.contains("Ask for the birth date separately"))
        assertTrue(instruction.contains("age is calculated from the birth date"))
        assertTrue(instruction.contains("listen and learn from volunteered details"))
        assertTrue(instruction.contains("Conversation is not data collection"))
    }

}
