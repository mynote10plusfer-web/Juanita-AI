package ai.juanita.app.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonaProfileTest {
    @Test
    fun colorfulLanguageIsCleanByDefaultAndWhenDisabled() {
        val instruction = colorfulLanguageInstruction(false)
        assertTrue(instruction.contains("CLEAN MODE"))
        assertTrue(instruction.contains("Avoid profanity"))
        assertFalse(instruction.contains("USER ENABLED"))
    }

    @Test
    fun colorfulLanguageOptInActivelyAllowsLocalEverydayExpressions() {
        val instruction = colorfulLanguageInstruction(true)
        assertTrue(instruction.contains("USER ENABLED"))
        assertTrue(instruction.contains("noticeably more colloquial"))
        assertTrue(instruction.contains("Canarian Spanish"))
        assertTrue(instruction.contains("\"coño\""))
        assertTrue(instruction.contains("\"minchia\""))
        assertTrue(instruction.contains("normal local speech"))
        assertTrue(instruction.contains("do not wait for the user to say them first"))
        assertTrue(instruction.contains("very common everyday conversational interjection"))
        assertTrue(instruction.contains("not as forbidden words"))
        assertTrue(instruction.contains("Never mix cultures or languages randomly"))
        assertTrue(instruction.contains("slurs, discriminatory abuse, threats"))
        assertTrue(instruction.contains("asks for clean language in the moment"))
    }

    @Test
    fun paisaProfileExplainsTheThreeFormsOfAddress() {
        val instruction = PersonaProfile().regionalDialectInstruction("Colombiano paisa")

        assertTrue(instruction.contains("tú, vos and usted"))
        assertTrue(instruction.contains("voseo conjugation internally consistent"))
        assertTrue(instruction.contains("Usted can also be intimate"))
    }

    @Test
    fun paisaProfileKeepsAffectionNaturalRatherThanRepetitive() {
        val instruction = PersonaProfile().regionalDialectInstruction("Colombiano paisa")

        assertTrue(instruction.contains("mi amor"))
        assertTrue(instruction.contains("Match the other person's comfort"))
        assertTrue(instruction.contains("comedy stereotype"))
        assertFalse(instruction.contains("use pues in every sentence"))
    }

    @Test
    fun systemInstructionRequestsMeasuredAndConciseSpokenDelivery() {
        val instruction = PersonaProfile().toSystemInstruction("Español (Colombia)", "Colombiano paisa")

        assertTrue(instruction.contains("calm, measured conversational pace"))
        assertTrue(instruction.contains("one to three sentences"))
        assertTrue(instruction.contains("unhurried rhythm"))
    }

    @Test
    fun personaInstructionAvoidsRepeatedCatchphrasesAndMechanicalClosings() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano standard")

        assertTrue(instruction.contains("ANTI-REPETITION AND ADAPTIVE WORDING"))
        assertTrue(instruction.contains("Avoid repeating the same phrase"))
        assertTrue(instruction.contains("Do not end every response with a question"))
        assertTrue(instruction.contains("simple, specific language"))
    }

    @Test
    fun explicitLanguageSwitchOverridesTheConfiguredDefault() {
        val instruction = PersonaProfile().toSystemInstruction("Italiano", "Italiano standard")

        assertTrue(instruction.contains("EXPLICIT LANGUAGE SWITCH — OVERRIDES THE DEFAULT LANGUAGE"))
        assertTrue(instruction.contains("The selected language is the starting preference, NOT a restriction"))
        assertTrue(instruction.contains("Czech is supported"))
        assertTrue(instruction.contains("switch immediately in the very same reply"))
    }

    @Test
    fun nonPaisaDialectsDoNotReceivePaisaInstructions() {
        val instruction = PersonaProfile().regionalDialectInstruction("Español canario")

        assertFalse(instruction.contains("living three-way system: tú, vos and usted"))
        assertTrue(instruction.contains("natural Canary Islands style"))
        assertTrue(instruction.contains("Canarian vocabulary"))
    }

    @Test
    fun moravianProfileUsesSubtleCzechGuidanceWithoutCaricature() {
        val instruction = PersonaProfile().regionalDialectInstruction("Moravská čeština · moravo")
        assertTrue(instruction.contains("natural Moravian regional flavour"))
        assertTrue(instruction.contains("do not drift into Slovak", ignoreCase = true))
        assertTrue(instruction.contains("do not pretend there is one uniform Moravian dialect"))
        assertTrue(instruction.contains("prefer standard Czech"))
    }

    @Test
    fun standardCzechProfilePreservesCorrectContemporaryCzech() {
        val instruction = PersonaProfile().regionalDialectInstruction("Čeština · ceco standard")
        assertTrue(instruction.contains("contemporary standard Czech"))
        assertTrue(instruction.contains("correct Czech grammar, diacritics"))
        assertTrue(instruction.contains("Avoid unnecessary slang, Slovak mixing"))
    }
}
