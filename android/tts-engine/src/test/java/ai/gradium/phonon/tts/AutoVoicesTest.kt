package ai.gradium.phonon.tts

import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.CancellationException

class AutoVoicesTest {
    @Test fun skipsReadyAndDuplicatePacksAndContinuesAfterFailure() {
        val fetched = mutableListOf<String>()
        val missing = AutoVoices.fetch(listOf("de", "en", "de", "fr"), { it == "en" }, { false }) {
            fetched.add(it)
            if (it == "de") throw java.io.IOException()
        }
        assertEquals(listOf("de", "fr"), fetched)
        assertEquals(listOf("de"), missing)
    }
    @Test fun cancelledNetworkReadStopsSubsequentLanguages() {
        var stopped = false
        val fetched = mutableListOf<String>()
        try {
            AutoVoices.fetch(listOf("en", "fr"), { false }, { stopped }) {
                fetched.add(it); stopped = true; throw java.io.IOException()
            }
            fail("Expected cancellation")
        } catch (_: CancellationException) { assertEquals(listOf("en"), fetched) }
    }
}
