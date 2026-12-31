package ai.gradium.phonon.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeaturePolicyTest {

    @Test
    fun updatePolicyNewer_handlesVersionsAndInvalidTags() {
        assertTrue(UpdatePolicy.newer("1.9.9", "v1.10.0"))

        assertFalse(UpdatePolicy.newer("1.9.9", "1.9.9"))
        assertFalse(UpdatePolicy.newer("1.9.9", "v1.9.9"))

        assertFalse(UpdatePolicy.newer("1.10.0", "v1.9.9"))
        assertFalse(UpdatePolicy.newer("2.0.0", "v1.10.0"))

        assertFalse(UpdatePolicy.newer("1.9.9", ""))
        assertFalse(UpdatePolicy.newer("1.9.9", "invalid"))
        assertFalse(UpdatePolicy.newer("1.9.9", "v1.10"))
        assertFalse(UpdatePolicy.newer("1.9.9", "v1.10.0.1"))

        assertFalse(UpdatePolicy.newer("1.10.0", "v1.10.0-rc.1"))
        assertFalse(UpdatePolicy.newer("1.9.9", "v1.10.0-alpha.1"))

        assertFalse(UpdatePolicy.newer("1.9.9", "v1.10.0; rm -rf /"))
        assertFalse(UpdatePolicy.newer("1.9.9", "../../v2.0.0"))
        assertFalse(UpdatePolicy.newer("1.9.9", "v999999999999999999999.0.0"))
    }

    @Test
    fun languageFallbackResolve_selectsDetectedInstalledForUnspecifiedTags() {
        val installed = listOf("en", "fr", "de")
        val unspecifiedTags = listOf(null, "", "und", "UND", "zxx", "unk")

        for (tag in unspecifiedTags) {
            assertEquals(
                "Expected detected installed language for tag=$tag",
                "fr",
                LanguageFallback.resolve(tag, installed, "en") { "fr" }
            )
        }
    }

    @Test
    fun languageFallbackResolve_fallsBackToInstalledSystemWhenUncertainOrNotInstalled() {
        val installed = listOf("en", "de")

        assertEquals(
            "en",
            LanguageFallback.resolve("und", installed, "en") { null }
        )
        assertEquals(
            "en",
            LanguageFallback.resolve(null, installed, "en") { "es" }
        )
    }

    @Test
    fun languageFallbackResolve_returnsExplicitAndUnsupportedUntouchedWithoutDetecting() {
        val installed = listOf("en", "de")

        var detectorCalledForDe = false
        val resolvedDe = LanguageFallback.resolve("de", installed, "en") {
            detectorCalledForDe = true
            "en"
        }
        assertEquals("de", resolvedDe)
        assertFalse(detectorCalledForDe)

        var detectorCalledForRu = false
        val resolvedRu = LanguageFallback.resolve("ru", installed, "en") {
            detectorCalledForRu = true
            "en"
        }
        assertEquals("ru", resolvedRu)
        assertFalse(detectorCalledForRu)
    }

    @Test
    fun languageFallbackResolve_skipsDetectorWhenDisabledAndDefaultsOn() {
        val installed = listOf("en", "de")

        var detectorCalledWhenDisabled = false
        val resolvedDisabled = LanguageFallback.resolve("und", installed, "en", detectionEnabled = false) {
            detectorCalledWhenDisabled = true
            "de"
        }
        assertEquals("en", resolvedDisabled)
        assertFalse(detectorCalledWhenDisabled)

        var detectorCalledByDefault = false
        val resolvedDefault = LanguageFallback.resolve("und", installed, "en") {
            detectorCalledByDefault = true
            "de"
        }
        assertEquals("de", resolvedDefault)
        assertTrue(detectorCalledByDefault)
    }

    @Test
    fun offlineLanguageDetect_identifiesSupportedSentencesAndRejectsAmbiguousDigits() {
        val samples = listOf(
            "en" to "I am going to the library this afternoon because I need to finish my book.",
            "de" to "Ich gehe heute Nachmittag in die Stadt, weil ich noch etwas einkaufen muss.",
            "fr" to "Nous allons au marché ce matin pour acheter du pain frais et des pommes.",
            "es" to "Mañana por la tarde vamos a caminar por el parque con nuestros amigos.",
            "pt" to "Nós vamos ao mercado hoje de manhã para comprar pão fresco e café.",
            "nl" to "Ik ga vandaag met de trein naar het station om mijn vriend op te halen.",
            "it" to "Oggi pomeriggio voglio andare al mercato con gli amici per comprare la frutta.",
            "pl" to "Dzisiaj po południu pójdę do sklepu, żeby kupić świeży chleb i mleko.",
            "fi" to "Tänään haluan mennä kävelylle metsään, koska ilma on todella kaunis ja lämmin.",
            "sv" to "Jag ska gå till affären i eftermiddag för att köpa bröd och mjölk.",
            "no" to "Jeg skal gå en tur i parken etter middag fordi været er så fint i dag.",
            "hi" to "मैं आज शाम को अपने दोस्तों के साथ बाज़ार जा रहा हूँ।",
            "ar" to "أذهب اليوم مع أصدقائي إلى المكتبة لقراءة كتاب جديد.",
            "ko" to "오늘 오후에 친구와 함께 공원에서 산책을 하려고 합니다.",
            "ja" to "今日は天気がいいので、午後に公園を散歩しようと思います。"
        )

        for ((expectedCode, sentence) in samples) {
            assertEquals(
                "Expected $expectedCode for sentence: $sentence",
                expectedCode,
                OfflineLanguage.detect(sentence)
            )
        }

        assertNull(OfflineLanguage.detect("12345 67890 2026"))
    }
}
