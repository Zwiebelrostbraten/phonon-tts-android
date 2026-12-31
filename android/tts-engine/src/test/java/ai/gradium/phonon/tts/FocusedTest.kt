package ai.gradium.phonon.tts

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files
import kotlin.math.PI
import kotlin.math.sin

class FocusedTest {
    @Test fun tokenEncryptionRoundTripAndTamperRejection() {
        val key = javax.crypto.KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val encrypted = TokenEnvelope.seal("synthetic-test-token", key)
        assertEquals("synthetic-test-token", TokenEnvelope.open(encrypted, key))
        assertFalse(String(encrypted, Charsets.ISO_8859_1).contains("synthetic-test-token"))
        assertFalse(encrypted.contentEquals(TokenEnvelope.seal("synthetic-test-token", key)))
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        try { TokenEnvelope.open(encrypted, key); fail("Tampering accepted") } catch (_: javax.crypto.AEADBadTagException) {}
    }
    @Test fun failedTokenEncryptionPreservesPreviousCiphertext() {
        var stored = byteArrayOf(42)
        val writer = TokenWriter({ throw IllegalStateException("Unavailable key") }, { stored = it })
        try { writer.save("replacement"); fail("Must fail") } catch (_: IllegalStateException) {}
        assertArrayEquals(byteArrayOf(42), stored)
        TokenWriter({ byteArrayOf(7, 8) }, { stored = it }).save("replacement")
        assertArrayEquals(byteArrayOf(7, 8), stored)
    }

    private fun waveform(rate: Int, pitch: Int): ShortArray {
        val samples = ArrayList<Short>()
        val audio = SpeechAudio(rate, pitch, 4095) { bytes, n ->
            assertTrue(n <= 4095 && n % 2 == 0)
            for (i in 0 until n step 2) samples.add(((bytes[i].toInt() and 255) or (bytes[i+1].toInt() shl 8)).toShort())
            true
        }
        val input = FloatArray(48000) { (0.5 * sin(2 * PI * 220 * it / 24000)).toFloat() }
        input.asList().chunked(997).forEach { assertTrue(audio.write(it.toFloatArray())) }
        assertTrue(audio.finish())
        return samples.toShortArray()
    }
    private fun frequency(samples: ShortArray): Double {
        val body = samples.sliceArray(2400 until samples.size - 2400)
        val crossings = (1 until body.size).count { body[it-1] <= 0 && body[it] > 0 }
        return crossings * 24000.0 / body.size
    }
    @Test fun independentTempo() {
        val out = waveform(200, 100)
        assertEquals(24000.0, out.size.toDouble(), 1000.0)
        assertEquals(220.0, frequency(out), 5.0)
    }
    @Test fun androidRateAndPitchAreIndependent() {
        for (rate in listOf(50, 100, 175, 300)) for (pitch in listOf(50, 100, 150, 200)) {
            val out = waveform(rate, pitch)
            assertEquals("duration rate=$rate pitch=$pitch", 48000.0 * 100 / rate, out.size.toDouble(), 1600.0)
            assertEquals("Hz rate=$rate pitch=$pitch", 220.0 * pitch / 100, frequency(out), 9.0)
        }
        val clipped = SpeechAudio(999, 999, 4096) { _, _ -> true }
        assertEquals(3f, clipped.effectiveRate, 0f)
        assertEquals(2f, clipped.effectivePitch, 0f)
        assertEquals(1f, SpeechAudio(0, 0, 4096) { _, _ -> true }.effectivePitch, 0f)
    }
    @Test fun mappingAndPassthrough() {
        assertEquals(0.5f, SpeechAudio.factor(1), 0f)
        assertEquals(2f, SpeechAudio.factor(900), 0f)
        assertEquals(1.25f, SpeechAudio.factor(125), 0f)
        val out = waveform(100,100)
        assertEquals(48000, out.size)
        assertEquals(220.0, frequency(out), 2.0)
        var calls = 0
        val audio = SpeechAudio(100,100,3) { _, n -> assertEquals(2,n); calls++; false }
        assertFalse(audio.write(floatArrayOf(1f, 0f)))
        assertEquals(1,calls)
        assertFalse(SpeechAudio(100,100,1) { _, _ -> true }.accepting)
    }
    @Test fun redirectsAndToken() {
        assertNotNull(DownloadPolicy.authorization("https://huggingface.co/a", "hf_test"))
        assertNull(DownloadPolicy.authorization("https://cas-bridge.xethub.hf.co/a", "hf_test"))
        for (url in listOf("http://huggingface.co/a", "https://evil.example/a", "https://huggingface.co@evil.example/a", "https://user@huggingface.co/a", "https://huggingface.co:8443/a", "https://huggingface.co.evil.example/a")) {
            try { DownloadPolicy.validate(url); fail(url) } catch (_: IllegalArgumentException) {}
        }
        val file = ModelFile("x",3,"unused")
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", DownloadPolicy.hex(DownloadPolicy.digest(file).digest("abc".toByteArray())))
        assertEquals("f2ba8f84ab5c1bce84a7b441cb1959cfc7093b7f", DownloadPolicy.hex(DownloadPolicy.digest(file.copy(gitBlob=true)).digest("abc".toByteArray())))
    }
    @Test fun pinnedWeightsCdnRequiresTlsAndNeverReceivesToken() {
        val cdn = "https://us.aws.cdn.hf.co/weights?signature=fixture"
        assertEquals("us.aws.cdn.hf.co", DownloadPolicy.validate(cdn).host)
        assertEquals(443, DownloadPolicy.validate("https://us.aws.cdn.hf.co:443/weights").port)
        assertNull(DownloadPolicy.authorization(cdn, "hf_test"))
        assertEquals("Bearer hf_test", DownloadPolicy.authorization("https://huggingface.co/weights", "hf_test"))
        for (url in listOf("http://us.aws.cdn.hf.co/weights", "https://us.aws.cdn.hf.co:8443/weights",
            "https://us.aws.cdn.hf.co.evil.example/weights", "https://other.aws.cdn.hf.co/weights",
            "https://user@us.aws.cdn.hf.co/weights", "$cdn#fragment")) {
            try { DownloadPolicy.validate(url); fail(url) } catch (_: IllegalArgumentException) {}
        }
    }
    @Test fun incompleteAndTamperedFilesRejected() {
        val expected = ModelFile("fixture", 3, "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad")
        DownloadPolicy.verify(expected, 3, DownloadPolicy.digest(expected).digest("abc".toByteArray()))
        for ((count, data) in listOf(2L to "ab", 4L to "abcd", 3L to "xyz")) {
            try { DownloadPolicy.verify(expected, count, DownloadPolicy.digest(expected).digest(data.toByteArray())); fail() }
            catch (_: IllegalArgumentException) {}
        }
    }
    @Test fun lfsPointerBlobVerificationMatchesCanonicalGitLfsPointer() {
        // Real phonon-40m-en model.q8.gguf SHA-256 and size map to its Hugging Face Git LFS pointer oid.
        assertEquals(
            "bf7b2b17c7111bbd84f41f99e0d858f0c5092602",
            DownloadPolicy.lfsPointerBlobHash("f6acc8f43cb296be31341b4428a6f01b6402659cd0039b624c4aea224936cf95", 74553568L),
        )
        val sha256OfAbc = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        val pointerHash = DownloadPolicy.lfsPointerBlobHash(sha256OfAbc, 3L)
        val expected = ModelFile("model.q8.gguf", 3L, pointerHash, gitBlob = false, lfsPointer = true)
        DownloadPolicy.verify(expected, 3L, DownloadPolicy.digest(expected).digest("abc".toByteArray()))
        try {
            DownloadPolicy.verify(expected, 3L, DownloadPolicy.digest(expected).digest("xyz".toByteArray()))
            fail("Tampered LFS payload accepted")
        } catch (_: IllegalArgumentException) {}
    }
    @Test fun rollbackAndRecovery() {
        val root = Files.createTempDirectory("checkpoint").toFile()
        try {
            val target = java.io.File(root,"model").apply { mkdir(); resolve("old").writeText("retained") }
            val staging = java.io.File(root,"model.staging").apply { mkdir(); resolve("new").writeText("candidate") }
            try { CheckpointSwap.replace(staging,target) { error("native load failed") }; fail() } catch (_: IllegalStateException) {}
            assertEquals("retained",target.resolve("old").readText())
            assertFalse(target.resolve("new").exists())
            assertTrue(target.renameTo(java.io.File(root,"model.backup")))
            target.mkdir(); target.resolve("new").writeText("interrupted")
            CheckpointSwap.recover(target)
            assertTrue(target.resolve("old").exists()); assertFalse(target.resolve("new").exists())
        } finally { root.deleteRecursively() }
    }

    @Test fun regionalHfCdnHostsAllowedWithoutTokenAndBlockedHostReportedSafely() {
        for (host in listOf("eu.aws.cdn.hf.co", "ap.aws.cdn.hf.co", "cdn-lfs-ap-1.hf.co")) {
            val url = "https://$host/weights?X-Amz-Signature=secret123"
            assertEquals(host, DownloadPolicy.validate(url).host)
            assertNull(DownloadPolicy.authorization(url, "hf_secret"))
        }
        try {
            DownloadPolicy.validate("https://other.aws.cdn.hf.co/private/path?token=hf_secret999")
            fail("Unexpected host accepted")
        } catch (e: IllegalArgumentException) {
            val formatted = InstallDiagnostics.format(e)
            assertTrue(formatted.contains("https://other.aws.cdn.hf.co"))
            assertFalse(formatted.contains("hf_secret999"))
            assertFalse(formatted.contains("private/path"))
        }
    }

    @Test fun installDiagnosticsFormatsCausesWithoutLeakingSecrets() {
        assertTrue(InstallDiagnostics.format(UnsatisfiedLinkError("dlopen failed: library \"libptts_ffi.so\" not found")).contains("libptts_ffi.so"))
        assertTrue(InstallDiagnostics.format(IllegalStateException("401/403: Accept the model terms")).contains("HTTP 401/403"))
        assertTrue(InstallDiagnostics.format(IllegalArgumentException("Invalid HF read token format")).contains("hf_"))
        assertTrue(InstallDiagnostics.format(IllegalArgumentException("Not enough storage")).contains("free storage"))
        assertEquals(
            "File integrity check failed: model.q8.gguf",
            InstallDiagnostics.format(IllegalArgumentException("File integrity check failed: model.q8.gguf")),
        )
        assertTrue(InstallDiagnostics.format(java.net.SocketTimeoutException("timeout")).contains("timeout"))
        assertTrue(InstallDiagnostics.format(java.net.UnknownHostException("huggingface.co")).contains("huggingface.co"))
        assertTrue(InstallDiagnostics.format(javax.net.ssl.SSLException("handshake")).contains("TLS"))
        val leaked = InstallDiagnostics.format(
            java.io.IOException("Failed GET https://huggingface.co/gradium/x?sig=abc Authorization: Bearer hf_secretToken123"),
        )
        assertFalse(leaked.contains("sig=abc"))
        assertFalse(leaked.contains("hf_secretToken123"))
        assertTrue(leaked.contains("https://huggingface.co"))
    }

    @Test fun offlineCheckpointVerificationRejectsMalformedFilesAndRespectsNativeOverride() {
        val root = Files.createTempDirectory("offline-verify").toFile()
        val previousOverride = NativeRuntime.overrideAvailable
        try {
            NativeRuntime.overrideAvailable = false
            assertFalse(NativeRuntime.isAvailable())
            NativeRuntime.overrideAvailable = true
            assertTrue(NativeRuntime.isAvailable())

            val valid = java.io.File(root, "valid").apply {
                mkdirs()
                resolve("config.json").writeText("""{"languages":["hi"]}""")
                resolve("tokenizer.json").writeText("""{"version":"1.0"}""")
                resolve("model.q8.gguf").writeText("weights")
            }
            Model.verifyCheckpointOffline(valid)

            val badConfig = java.io.File(root, "bad").apply {
                mkdirs()
                resolve("config.json").writeText("<html>error</html>")
                resolve("tokenizer.json").writeText("{}")
                resolve("model.q8.gguf").writeText("weights")
            }
            try {
                Model.verifyCheckpointOffline(badConfig)
                fail("Malformed config.json accepted")
            } catch (_: IllegalArgumentException) {}
        } finally {
            NativeRuntime.overrideAvailable = previousOverride
            root.deleteRecursively()
        }
    }
}
