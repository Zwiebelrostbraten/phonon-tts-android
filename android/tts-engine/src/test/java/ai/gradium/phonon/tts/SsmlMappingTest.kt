package ai.gradium.phonon.tts

import org.junit.Assert.assertEquals
import org.junit.Test

class SsmlMappingTest {
    private fun speech(text: String, spoken: MutableList<String>, ranges: MutableList<String>) =
        SentenceSpeech(
            100,
            4096,
            { false },
            { sentence, pcm ->
                spoken.add(sentence.trim())
                pcm(FloatArray(4096))
                Unit
            },
            { _, _ -> true },
            { _, start, end -> ranges.add(text.substring(start, end)) }
        )

    @Test
    fun speakStripsSsmlAndMapsRangesAcrossEntitiesAndNewline() {
        val text = "<speak>Tom &amp; Jerry.\nHi &#x1F600;!</speak>"
        val spoken = mutableListOf<String>()
        val ranges = mutableListOf<String>()

        speech(text, spoken, ranges).speak(text, java.util.Locale.US, stripSsml = true)

        assertEquals(listOf("Tom & Jerry.", "Hi \uD83D\uDE00!"), spoken)
        assertEquals(listOf("Tom &amp; Jerry.", "Hi &#x1F600;!"), ranges)
    }

    @Test
    fun speakDoesNotStripSsmlByDefault() {
        val text = "<speak>Hello &amp; world.</speak>"
        val spoken = mutableListOf<String>()
        val ranges = mutableListOf<String>()

        speech(text, spoken, ranges).speak(text, java.util.Locale.US)

        // BreakIterator may split before the closing tag even in plain-text mode.
        val original = SentenceSpans.split(text, java.util.Locale.US).map { text.substring(it.start, it.end) }
        assertEquals(original, spoken)
        assertEquals(original, ranges)
    }

    @Test
    fun ssmlStripHandlesQuotedGreaterThanAndMultilineComments() {
        assertEquals("hello", Ssml.strip("<speak><say-as interpret-as=\"a>b\">hello</say-as></speak>"))
        assertEquals("world", Ssml.strip("<mark name='x>y'/>world"))
        assertEquals("a b", Ssml.strip("<speak>a<!-- multi\nline\ncomment -->b</speak>"))
    }
}
