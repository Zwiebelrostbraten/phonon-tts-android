package ai.gradium.phonon.tts

import java.net.SocketException
import java.util.concurrent.CancellationException
import org.junit.Assert.*
import org.junit.Test

class TransferRetryTest {
    @Test fun reconnectsButNeverRetriesInvalidContent() {
        var attempts = 0
        retryTransfer({}, {}) { if (++attempts < 3) throw SocketException() }
        assertEquals(3, attempts)
        attempts = 0
        try { retryTransfer({}, {}) { attempts++; error("integrity") }; fail() }
        catch (_: IllegalStateException) { assertEquals(1, attempts) }
    }
    @Test fun boundsRetriesAndStopsOnCancellation() {
        var attempts = 0
        try { retryTransfer({}, {}) { attempts++; throw SocketException() }; fail() }
        catch (_: SocketException) { assertEquals(3, attempts) }
        attempts = 0
        try {
            retryTransfer({ if (attempts > 0) throw CancellationException() }, {}) {
                attempts++; throw SocketException()
            }
            fail()
        } catch (_: CancellationException) { assertEquals(1, attempts) }
    }
}
