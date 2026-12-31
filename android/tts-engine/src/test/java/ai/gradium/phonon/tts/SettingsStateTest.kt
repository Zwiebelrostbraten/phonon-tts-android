package ai.gradium.phonon.tts
import org.junit.Assert.*
import org.junit.Test
class SettingsStateTest {
    @Test fun installedModelsFollowCatalogWithLocalEntriesLast() {
        fun entry(id: String) = Model.Entry(id, java.io.File(id), emptyList(), ModelCatalog.all.find { it.id == id })
        val input = listOf("custom-1", "phonon-40m-en", "phonon-40m-de", "custom-2", "phonon-31m-en").map(::entry)
        assertEquals(listOf("phonon-31m-en", "phonon-40m-en", "phonon-40m-de", "custom-1", "custom-2"),
            ModelCatalog.displayOrder(input).map { it.id })
    }

    @Test fun initialSelectionRequiresUniqueMatch() {
        assertEquals(0, initialModelSelection(listOf(false, false, false)))
        assertEquals(1, initialModelSelection(listOf(false, true, false)))
        assertEquals(0, initialModelSelection(listOf(true, true, false)))
    }

    @Test fun replacementCancelNeverInstalls() {
        val gate = ReplacementGate()
        var installs = 0
        gate.request(true, false) { installs++ }
        assertTrue(gate.pending)
        gate.cancel()
        gate.accept(false)
        assertEquals(0, installs)
    }
    @Test fun acceptanceConsumesActionOnce() {
        val gate = ReplacementGate()
        var installs = 0
        gate.request(true, false) { installs++ }
        gate.accept(false); gate.accept(false)
        assertEquals(1, installs)
    }
    @Test fun busyBlocksRequestAndAcceptance() {
        val gate = ReplacementGate()
        var installs = 0
        gate.request(false, true) { installs++ }
        gate.request(true, false) { installs++ }
        gate.accept(true)
        assertEquals(0, installs)
        assertFalse(gate.pending)
    }
    @Test fun newInstallRunsOnlyOnExplicitRequest() {
        val gate = ReplacementGate()
        var installs = 0
        gate.request(false, false) { installs++ }
        assertEquals(1, installs)
        gate.accept(false)
        assertEquals(1, installs)
    }
    @Test fun catalogFilterMatchesByNameCodeNativeScriptAndLicense() {
        val hindi = ModelCatalog.all.first { it.id == "phonon-40m-hi" }
        val japanese = ModelCatalog.all.first { it.id == "phonon-40m-ja" }
        val englishFree = ModelCatalog.all.first { it.id == "phonon-31m-en" }
        val en = java.util.Locale.ENGLISH
        assertTrue(CatalogFilter.matches(hindi, "Hindi · 40M", "", en))
        assertTrue(CatalogFilter.matches(hindi, "Hindi · 40M", "hindi", en))
        assertTrue(CatalogFilter.matches(hindi, "Hindi · 40M", "hi", en))
        assertTrue(CatalogFilter.matches(hindi, "Hindi · 40M", "हिन्दी", en))
        assertTrue(CatalogFilter.matches(hindi, "Hindi · 40M", "40m hi", en))
        assertFalse(CatalogFilter.matches(hindi, "Hindi · 40M", "apache", en))
        assertTrue(CatalogFilter.matches(japanese, "Japanese · 40M", "日本語", en))
        assertTrue(CatalogFilter.matches(englishFree, "English · 31M (Apache 2.0)", "apache", en))
        assertFalse(CatalogFilter.matches(hindi, "Hindi · 40M", "klingon", en))
    }
}
