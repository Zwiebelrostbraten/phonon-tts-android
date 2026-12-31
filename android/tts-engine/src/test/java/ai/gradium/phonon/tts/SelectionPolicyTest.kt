package ai.gradium.phonon.tts

import org.junit.Assert.*
import org.junit.Test

class SelectionPolicyTest {
    private val installed = listOf(RouteModel("english", listOf("en")), RouteModel("multi", listOf("en", "de", "fr", "es", "pt")))
    private val current = ModelSelection("german", mapOf("de" to "german", "en" to "old"))

    @Test fun automaticUsesEnglishListeningWinnerAndHonorsExplicitChoice() {
        val en = RouteModel("phonon-40m-en", listOf("en"))
        val free = RouteModel("phonon-31m-en", listOf("en"))
        val models = listOf(installed.last(), free, en)
        assertEquals(en, Routing.choose(models, "en", null))
        assertEquals(en, Routing.choose(models.reversed(), "en", "removed"))
        assertEquals(free, Routing.choose(models, "en", free.id))
        assertEquals(free, Routing.choose(models - en, "en", null))
        assertEquals(installed.last(), Routing.choose(models, "de", null))
    }
    @Test fun previewDoesNotRewriteDefaults() {
        assertEquals(current.copy(selected = "multi"), SelectionPolicy.choose(installed, "multi", current))
    }
    @Test fun perLanguageManualChoiceSurvivesToggleAndNeverLeaksAcrossLanguages() {
        val manual = SelectionPolicy.assign(installed, "en", "multi", current.defaults)
        assertEquals(mapOf("en" to "multi", "de" to "german"), manual)
        assertEquals(manual, SelectionPolicy.assign(installed, "fr", "english", manual))
        assertEquals("english", Routing.choose(installed, "en", manual["en"], automatic = true)?.id)
        assertEquals("multi", Routing.choose(installed, "en", manual["en"], automatic = false)?.id)
    }
    @Test fun noFalseSystemLanguageBadge() {
        assertNull(Routing.matchLanguage(listOf("tr-TR"), listOf("en", "de")))
        assertEquals("no", Routing.matchLanguage(listOf("nb-NO"), listOf("en", "no")))
    }
    @Test fun unknownIdentityLeavesPreferencesUntouched() {
        assertSame(current, SelectionPolicy.choose(installed, "unknown", current))
    }
}
