package ai.gradium.phonon.tts

import org.junit.Assert.*
import org.junit.Test

class PronunciationTest {
    @Test fun orderedRulesAndCaptures() {
        val rules = listOf(PronunciationRule("(cat)", "${'$'}1s"), PronunciationRule("cats", "dogs"), PronunciationRule("dogs", "bad", false))
        assertEquals("dogs!", PronunciationEngine.compile(rules)("cat!"))
    }
    @Test fun invalidRulesAreRejected() {
        assertNotNull(PronunciationEngine.validate("[", "x"))
        assertNotNull(PronunciationEngine.validate("a*", "x"))
        assertNotNull(PronunciationEngine.validate("\\b", "x"))
        assertNotNull(PronunciationEngine.validate("(a)", "${'$'}2"))
        assertNotNull(PronunciationEngine.validate("a", "${'$'}"))
        assertNull(PronunciationEngine.validate("(a)", "${'$'}1"))
    }
    @Test fun snapshotIsIndependentAndGrowthIsBounded() {
        val rules = mutableListOf(PronunciationRule("a", "aa"))
        val snapshot = PronunciationEngine.compile(rules)
        rules.clear()
        assertEquals("aa", snapshot("a"))
        assertTrue(snapshot("a".repeat(10000)).length <= PronunciationEngine.MAX_OUTPUT)
    }
    @Test fun zeroWidthMatchesNeverChangeText() {
        val snapshot = PronunciationEngine.compile(listOf(PronunciationRule("\\b", "x")))
        assertEquals("word", snapshot("word"))
    }
}
