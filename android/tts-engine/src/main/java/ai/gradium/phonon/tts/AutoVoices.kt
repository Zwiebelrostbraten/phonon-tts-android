package ai.gradium.phonon.tts

import java.util.concurrent.CancellationException

internal object AutoVoices {
    fun fetch(
        languages: List<String>,
        ready: (String) -> Boolean,
        cancelled: () -> Boolean,
        download: (String) -> Unit,
    ): List<String> {
        val failed = mutableListOf<String>()
        for (language in languages.distinct()) {
            if (cancelled()) throw CancellationException()
            try {
                if (ready(language)) continue
                if (cancelled()) throw CancellationException()
                download(language)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (cancelled()) throw CancellationException()
                failed.add(language)
            }
        }
        return failed
    }
}