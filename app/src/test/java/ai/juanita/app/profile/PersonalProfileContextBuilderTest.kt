package ai.juanita.app.profile

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalProfileContextBuilderTest {
    @Test fun startupContextIncludesBirthDatePlaceAndTime() {
        val profile = PersonalProfile(fields = mapOf(
            PersonalProfile.BIRTH_DATE to PersonalProfileField("1975-10-16"),
            PersonalProfile.BIRTH_PLACE to PersonalProfileField("Palermo"),
            PersonalProfile.BIRTH_TIME to PersonalProfileField("08:30")
        ))
        val context = PersonalProfileContextBuilder.build(profile)
        assertTrue(context.contains("Data di nascita: 1975-10-16"))
        assertTrue(context.contains("Luogo di nascita: Palermo"))
        assertTrue(context.contains("Ora di nascita: 08:30"))
    }

    @Test fun birthFieldsCanBeExcludedFromUnrelatedQueries() {
        val profile = PersonalProfile(fields = mapOf(
            PersonalProfile.PREFERRED_NAME to PersonalProfileField("Ric"),
            PersonalProfile.BIRTH_PLACE to PersonalProfileField("Palermo")
        ))
        val context = PersonalProfileContextBuilder.build(profile, includeBirthData = false)
        assertTrue(context.contains("Nome preferito: Ric"))
        assertFalse(context.contains("Palermo"))
    }

    @Test fun italianBornQuestionsRequestBirthData() {
        listOf("Dove sono nato?", "Sono nato a Palermo", "Dove sei nata?", "la mia data di nascita", "Qual è il luogo in cui sono nato?", "Where was I born?")
            .forEach { assertTrue(it, PersonalProfileContextBuilder.shouldIncludeBirthData(it)) }
    }

    @Test fun unrelatedQueriesDoNotRequestBirthData() {
        listOf("Come va il meteo?", "Parliamo della Yamaha", "Ricordi il progetto?")
            .forEach { assertFalse(it, PersonalProfileContextBuilder.shouldIncludeBirthData(it)) }
    }
}
