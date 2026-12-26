package ai.juanita.app.ai

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PersonaProfileBehaviorTest {
    @Test
    fun colorfulLanguagePolicyIsExplicitAndCanBeSwitchedOff() {
        val enabled = colorfulLanguageInstruction(true)
        val disabled = colorfulLanguageInstruction(false)
        assertTrue(enabled.contains("ACTIVE language and selected regional variety"))
        assertTrue(enabled.contains("slurs, discriminatory abuse, threats"))
        assertTrue(disabled.contains("Use clean, respectful language"))
        assertTrue(disabled.contains("Avoid profanity"))
    }

    @Test
    fun systemInstructionHonorsRegionalVarietyRequestsAcrossLanguages() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano")

        assertTrue(instruction.contains("parla napoletano"))
        assertTrue(instruction.contains("dialetto ligure"))
        assertTrue(instruction.contains("parla ceco moravo"))
        assertTrue(instruction.contains("Moravian Czech"))
        assertTrue(instruction.contains("Bavarian"))
        assertTrue(instruction.contains("Andalusian Spanish"))
        assertTrue(instruction.contains("Quebec French"))
        assertTrue(instruction.contains("whether or not a dedicated preset exists in the app"))
        assertTrue(instruction.contains("make a good-faith attempt immediately"))
        assertTrue(instruction.contains("Do not refuse merely because the dialect is not listed as a preset"))
        assertTrue(instruction.contains("spoken request overrides the currently selected regional profile"))
        assertTrue(instruction.contains("does not guarantee a native accent"))
        assertTrue(instruction.contains("A later explicit request for another dialect, variety or standard language overrides"))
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
