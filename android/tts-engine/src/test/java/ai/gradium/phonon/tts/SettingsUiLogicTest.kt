package ai.gradium.phonon.tts

import org.junit.Assert.*
import org.junit.Test

class SettingsUiLogicTest {
    @Test fun exactAccessLinkIsBoundToCatalogAndNeverArbitraryInput() {
        assertEquals("https://huggingface.co/gradium/phonon-40m-ja", ModelCatalog.pageFor("phonon-40m-ja"))
        assertNull(ModelCatalog.pageFor(null))
        assertNull(ModelCatalog.pageFor("https://example.org/other"))
    }

    @Test fun filteredSelectionCannotDownload() {
        assertFalse(canDownloadSelection(2, listOf(0, 1)))
        assertTrue(canDownloadSelection(1, listOf(0, 1)))
        assertFalse(canDownloadSelection(1, emptyList()))
    }

    @Test fun accessFailureIsDetectedThroughCauses() {
        assertTrue(InstallDiagnostics.isAccessDenied(IllegalStateException("outer", IllegalStateException("401/403: denied"))))
        assertFalse(InstallDiagnostics.isAccessDenied(IllegalStateException("timeout")))
    }
}
