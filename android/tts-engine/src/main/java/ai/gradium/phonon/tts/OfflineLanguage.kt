package ai.gradium.phonon.tts

import java.text.Normalizer
import java.util.Locale

internal object LanguageFallback {

    const val DETECTION_KEY = "auto_detect"
    private val UNSPECIFIED_TAGS = setOf("und", "zxx", "unk")

    fun resolve(
        language: String?,
        installed: List<String>,
        system: String?,
        detectionEnabled: Boolean = true,
        detect: () -> String?
    ): String? {
        val trimmed = language?.trim()
        val lower = trimmed?.lowercase(Locale.ROOT)
        if (lower != null && lower.isNotEmpty() && lower !in UNSPECIFIED_TAGS) {
            return language
        }
        if (installed.isEmpty()) return null

        if (detectionEnabled) {
            findInstalled(detect(), installed)?.let { return it }
        }
        findInstalled(system, installed)?.let { return it }
        return installed.firstOrNull()
    }

    private fun findInstalled(candidate: String?, installed: List<String>): String? {
        val norm = candidate?.trim()?.replace('_', '-')?.lowercase(Locale.ROOT)
        if (norm.isNullOrEmpty()) return null

        installed.firstOrNull {
            it.trim().replace('_', '-').lowercase(Locale.ROOT) == norm
        }?.let { return it }

        val base = norm.substringBefore('-')
        return installed.firstOrNull {
            val tag = it.trim().replace('_', '-').lowercase(Locale.ROOT)
            tag.isNotEmpty() && tag.substringBefore('-') == base
        }
    }
}

internal object OfflineLanguage {

    private const val MAX_CHARS = 4096
    private const val MIN_SCRIPT_LETTERS = 3
    private const val MIN_LATIN_LETTERS = 5
    private const val MIN_DISTINCT_LATIN = 3
    private const val MIN_SCORE = 0.06
    private const val MIN_RELATIVE_MARGIN = 0.08
    private const val STOPWORD_WEIGHT = 0.25
    private const val MAX_DIACRITIC_BOOST = 0.25

    private val parsedProfiles: Map<String, Map<String, Double>> by lazy {
        val result = HashMap<String, Map<String, Double>>(TrigramData.profiles.size)
        for ((lang, raw) in TrigramData.profiles) {
            val weights = HashMap<String, Double>(300)
            val entries = raw.split('|')
            for (rank in entries.indices) {
                val trigram = entries[rank]
                if (trigram.length == 3) {
                    weights.putIfAbsent(trigram, 1.0 / (1.0 + 0.04 * rank))
                }
            }
            result[lang] = weights
        }
        result
    }

    private val DIACRITICS: Map<Char, Map<String, Double>> = mapOf(
        'ñ' to mapOf("es" to 1.5),
        '¡' to mapOf("es" to 1.5),
        '¿' to mapOf("es" to 1.5),
        'ã' to mapOf("pt" to 1.5),
        'õ' to mapOf("pt" to 1.5),
        'ß' to mapOf("de" to 1.5),
        'ü' to mapOf("de" to 1.0),
        'æ' to mapOf("no" to 1.5),
        'ø' to mapOf("no" to 1.5),
        'å' to mapOf("sv" to 0.8, "no" to 0.8),
        'ä' to mapOf("de" to 0.7, "fi" to 0.7, "sv" to 0.7),
        'ö' to mapOf("de" to 0.7, "fi" to 0.7, "sv" to 0.7),
        'ą' to mapOf("pl" to 1.5),
        'ć' to mapOf("pl" to 1.5),
        'ę' to mapOf("pl" to 1.5),
        'ł' to mapOf("pl" to 1.5),
        'ń' to mapOf("pl" to 1.5),
        'ś' to mapOf("pl" to 1.5),
        'ź' to mapOf("pl" to 1.5),
        'ż' to mapOf("pl" to 1.5),
        'œ' to mapOf("fr" to 1.5),
        'ç' to mapOf("fr" to 0.8, "pt" to 0.8),
        'è' to mapOf("fr" to 1.0),
        'ù' to mapOf("fr" to 1.2, "it" to 0.8),
        'î' to mapOf("fr" to 1.0),
        'û' to mapOf("fr" to 1.0),
        'ì' to mapOf("it" to 1.2),
        'ò' to mapOf("it" to 1.2),
        'à' to mapOf("fr" to 0.6, "pt" to 0.5, "it" to 0.6),
        'â' to mapOf("fr" to 0.6, "pt" to 0.6),
        'ê' to mapOf("fr" to 0.6, "pt" to 0.6),
        'ô' to mapOf("fr" to 0.6, "pt" to 0.6),
        'é' to mapOf("fr" to 0.5, "es" to 0.5, "pt" to 0.5, "it" to 0.3, "nl" to 0.2),
        'á' to mapOf("es" to 0.6, "pt" to 0.6),
        'í' to mapOf("es" to 0.6, "pt" to 0.6),
        'ó' to mapOf("es" to 0.5, "pt" to 0.5, "pl" to 0.5),
        'ú' to mapOf("es" to 0.6, "pt" to 0.6),
        'ë' to mapOf("nl" to 0.7, "fr" to 0.5),
        'ï' to mapOf("nl" to 0.7, "fr" to 0.5)
    )

    private val STOPWORDS: Map<String, Set<String>> = mapOf(
        "en" to setOf(
            "the", "and", "that", "have", "with", "this", "they", "from", "not", "but",
            "what", "which", "there", "their", "would", "about", "could", "should", "these",
            "those", "where", "when", "your", "you", "are", "were", "been", "has", "can",
            "she", "his", "him", "its", "our", "who", "how", "why", "because", "into",
            "more", "than", "then", "only", "also", "very", "just", "some", "them", "here", "must"
        ),
        "de" to setOf(
            "das", "und", "ich", "nicht", "ein", "eine", "einer", "einem", "einen", "eines",
            "ist", "sind", "wird", "werden", "haben", "wir", "ihr", "sie", "auch", "auf",
            "für", "mit", "sich", "zu", "zum", "zur", "aus", "bei", "nach", "über", "unter",
            "aber", "oder", "wenn", "weil", "dass", "noch", "schon", "sehr", "kann", "muss",
            "wer", "wo", "durch", "gegen", "ohne", "zwischen", "immer", "mehr",
            "dieser", "diese", "dieses"
        ),
        "fr" to setOf(
            "des", "une", "est", "sont", "dans", "pour", "pas", "avec", "sur", "qui",
            "quoi", "dont", "mais", "où", "donc", "nous", "vous", "ils", "elles", "elle",
            "ce", "cet", "cette", "ces", "notre", "votre", "leur", "leurs", "toute", "toutes",
            "être", "avoir", "fait", "faire", "très", "aussi", "même", "sans", "sous", "chez",
            "depuis", "pendant", "alors", "encore", "jamais", "toujours", "rien", "peu"
        ),
        "es" to setOf(
            "el", "los", "las", "del", "y", "pero", "muy", "hacia", "hasta", "según",
            "están", "estoy", "hay", "tiene", "tienen", "tengo", "soy", "eres", "yo", "tú",
            "él", "nosotros", "vosotros", "ellos", "ellas", "esto", "estos", "estas",
            "ese", "esa", "esos", "esas", "aquel", "aquella", "nuestro", "nuestra",
            "cuando", "donde", "dónde", "cómo", "quién", "cuál", "también", "tampoco",
            "alguien", "nadie", "siempre", "ahora", "después", "más", "sí", "aún"
        ),
        "pt" to setOf(
            "os", "um", "uma", "uns", "umas", "dos", "das", "nas", "em", "com", "sem",
            "pelo", "pela", "pelos", "pelas", "ao", "aos", "à", "às", "é", "são", "foi",
            "foram", "será", "estão", "estou", "tem", "têm", "tenho", "há", "sou", "eu",
            "você", "vocês", "nós", "eles", "elas", "isso", "isto", "esse", "essa",
            "meu", "minha", "meus", "minhas", "seu", "sua", "seus", "suas", "nosso", "nossa",
            "mas", "muito", "muita", "muitos", "muitas", "não", "sim", "onde", "quem",
            "também", "tudo", "alguém", "ninguém", "agora", "depois", "já", "ainda",
            "então", "assim", "até"
        ),
        "nl" to setOf(
            "het", "een", "van", "niet", "ook", "maar", "bij", "uit", "aan", "door",
            "naar", "tot", "tegen", "tussen", "zonder", "want", "omdat", "terwijl", "hoewel",
            "jij", "hij", "zij", "wij", "jullie", "mijn", "jouw", "onze", "waarom", "hoe",
            "deze", "heeft", "hebben", "heb", "bent", "wordt", "worden", "werd",
            "kunnen", "moeten", "zullen", "zouden", "veel", "geen", "iets", "niets",
            "altijd", "nooit", "daar", "zijn"
        ),
        "it" to setOf(
            "il", "gli", "uno", "della", "dei", "degli", "delle", "nel", "nella", "sul",
            "sulla", "che", "chi", "cui", "quale", "quali", "tra", "fra", "non", "più",
            "molto", "tutto", "tutti", "tutte", "questo", "questa", "questi", "queste",
            "quello", "quella", "quelli", "quelle", "lui", "lei", "noi", "voi", "loro",
            "mio", "mia", "tuo", "tua", "nostro", "nostra", "vostro", "vostra",
            "sono", "siamo", "siete", "hanno", "hai", "abbiamo", "avete", "stato", "stata",
            "essere", "avere", "dove", "perché", "anche", "così", "ogni",
            "altro", "altra", "altri", "altre", "niente", "qualcosa", "qualcuno"
        ),
        "pl" to setOf(
            "nie", "się", "że", "jest", "są", "był", "była", "było", "być", "będzie",
            "jak", "kto", "gdzie", "kiedy", "dlaczego", "ale", "lub", "czy", "albo", "oraz",
            "także", "też", "już", "jeszcze", "bardzo", "tylko", "wszystko", "wszyscy",
            "nic", "nikt", "nigdy", "zawsze", "teraz", "tutaj", "ona", "ono", "wy", "oni",
            "mój", "moja", "moje", "twój", "jego", "jej", "nasz", "nasza", "wasz",
            "tego", "tej", "tym", "przez", "dla", "przed", "nad", "pod", "między",
            "bez", "przy", "może", "można", "masz", "mamy", "mają"
        ),
        "fi" to setOf(
            "ei", "ole", "olen", "olet", "olemme", "olette", "ovat", "oli", "olisi",
            "mutta", "että", "jos", "kun", "niin", "kuin", "tai", "sekä", "myös", "vain",
            "nyt", "vielä", "aina", "koskaan", "kaikki", "mitään", "jotain", "kukaan",
            "mikä", "kuka", "missä", "milloin", "miksi", "miten", "kuinka", "tämä", "tuo",
            "nämä", "nuo", "minä", "sinä", "hän", "minun", "sinun", "hänen", "meidän",
            "teidän", "heidän", "kanssa", "ilman", "ennen", "jälkeen", "kohti", "hyvin",
            "paljon", "vähän", "tässä", "tuolla", "siellä", "tänne", "sinne", "sillä",
            "koska", "vaan", "kuitenkin", "siis"
        ),
        "sv" to setOf(
            "och", "att", "är", "jag", "för", "inte", "ett", "hon", "från", "ska",
            "också", "här", "där", "vad", "när", "hur", "mycket", "efter", "sig", "mig",
            "deras", "våra", "sitt", "sina", "denna", "detta", "dessa",
            "någon", "något", "några", "inget", "inga", "alla", "aldrig", "bara", "redan",
            "sedan", "mellan", "genom", "utan", "över", "blev", "vara", "hade", "gör",
            "göra", "säger", "säga", "finns", "varför", "eftersom"
        ),
        "no" to setOf(
            "og", "er", "jeg", "ikke", "hun", "fra", "skal", "også", "hva", "når",
            "hvordan", "mye", "etter", "seg", "meg", "deg", "deres", "våre", "sine",
            "denne", "dette", "disse", "noen", "noe", "aldri", "bare", "allerede",
            "siden", "mellom", "gjennom", "uten", "ble", "være", "hadde", "gjør", "gjøre",
            "sier", "finnes", "hvorfor", "fordi", "hvis", "hvor", "hvem", "hvilken",
            "hvilket", "hvilke", "kunne", "måtte", "må", "bør", "blitt", "fått", "gått",
            "kommer", "vært", "sammen", "både", "verken", "selv", "å"
        )
    )

    fun detect(text: String): String? {
        val bounded = if (text.length > MAX_CHARS) text.substring(0, MAX_CHARS) else text
        val normalized = Normalizer.normalize(bounded, Normalizer.Form.NFC).lowercase(Locale.ROOT)

        var totalLetters = 0
        var hiCount = 0
        var arCount = 0
        var koCount = 0
        var jaKanaCount = 0
        var jaCjkCount = 0
        var latinCount = 0

        val distinctLatin = HashSet<Char>()
        val diacriticSums = HashMap<String, Double>()
        val latinText = StringBuilder(normalized.length + 2).append(' ')
        val currentWord = StringBuilder()
        val words = ArrayList<String>()

        for (i in 0 until normalized.length) {
            val ch = normalized[i]
            DIACRITICS[ch]?.let { boosts ->
                for ((lang, weight) in boosts) {
                    diacriticSums[lang] = (diacriticSums[lang] ?: 0.0) + weight
                }
            }

            if (isLatinLetter(ch)) {
                totalLetters++
                latinCount++
                distinctLatin.add(ch)
                latinText.append(ch)
                currentWord.append(ch)
            } else {
                if (currentWord.isNotEmpty()) {
                    words.add(currentWord.toString())
                    currentWord.setLength(0)
                    latinText.append(' ')
                }
                when {
                    isDevanagari(ch) -> {
                        totalLetters++
                        hiCount++
                    }
                    isArabic(ch) -> {
                        totalLetters++
                        arCount++
                    }
                    isHangul(ch) -> {
                        totalLetters++
                        koCount++
                    }
                    isKana(ch) -> {
                        totalLetters++
                        jaKanaCount++
                    }
                    isCjk(ch) -> {
                        totalLetters++
                        jaCjkCount++
                    }
                    ch.isLetter() -> totalLetters++
                }
            }
        }
        if (currentWord.isNotEmpty()) {
            words.add(currentWord.toString())
        }
        if (latinText[latinText.length - 1] != ' ') {
            latinText.append(' ')
        }

        if (totalLetters == 0) return null

        val jaCount = if (jaKanaCount > 0) jaKanaCount + jaCjkCount else 0
        val scriptMatch = dominantScript(hiCount, arCount, koCount, jaCount, totalLetters)
        if (scriptMatch != null) return scriptMatch

        if (latinCount < MIN_LATIN_LETTERS ||
            latinCount * 2 <= totalLetters ||
            distinctLatin.size < MIN_DISTINCT_LATIN
        ) {
            return null
        }

        val trigramCounts = HashMap<String, Int>()
        val totalTrigrams = (latinText.length - 2).coerceAtLeast(0)
        if (totalTrigrams == 0) return null

        for (i in 0 until totalTrigrams) {
            val trigram = latinText.substring(i, i + 3)
            trigramCounts[trigram] = (trigramCounts[trigram] ?: 0) + 1
        }

        var bestLang: String? = null
        var bestScore = 0.0
        var secondScore = 0.0

        for ((lang, profile) in parsedProfiles) {
            var trigramScore = 0.0
            for ((trigram, count) in trigramCounts) {
                val weight = profile[trigram] ?: continue
                trigramScore += (count.toDouble() / totalTrigrams) * weight
            }

            val stopwordSet = STOPWORDS[lang]
            var stopHits = 0
            if (stopwordSet != null && words.isNotEmpty()) {
                for (word in words) {
                    if (word in stopwordSet) stopHits++
                }
            }
            val stopwordScore = if (words.isEmpty()) 0.0 else STOPWORD_WEIGHT * stopHits / words.size
            val diacriticScore = minOf(MAX_DIACRITIC_BOOST, (diacriticSums[lang] ?: 0.0) / latinCount)
            val totalScore = trigramScore + stopwordScore + diacriticScore

            if (totalScore > bestScore) {
                secondScore = bestScore
                bestScore = totalScore
                bestLang = lang
            } else if (totalScore > secondScore) {
                secondScore = totalScore
            }
        }

        if (bestLang == null ||
            bestScore < MIN_SCORE ||
            (bestScore - secondScore) < bestScore * MIN_RELATIVE_MARGIN
        ) {
            return null
        }
        return bestLang
    }

    private fun dominantScript(
        hi: Int,
        ar: Int,
        ko: Int,
        ja: Int,
        totalLetters: Int
    ): String? {
        var bestLang: String? = null
        var bestCount = 0
        if (hi > bestCount) { bestCount = hi; bestLang = "hi" }
        if (ar > bestCount) { bestCount = ar; bestLang = "ar" }
        if (ko > bestCount) { bestCount = ko; bestLang = "ko" }
        if (ja > bestCount) { bestCount = ja; bestLang = "ja" }
        return if (bestCount >= MIN_SCRIPT_LETTERS && bestCount * 2 > totalLetters) bestLang else null
    }

    private fun isLatinLetter(ch: Char): Boolean =
        ch.isLetter() && (ch in 'a'..'z' || ch in '\u00C0'..'\u024F' || ch in '\u1E00'..'\u1EFF')

    private fun isDevanagari(ch: Char): Boolean =
        ch.isLetter() && ch in '\u0900'..'\u097F'

    private fun isArabic(ch: Char): Boolean =
        ch.isLetter() && (
            ch in '\u0600'..'\u06FF' ||
                ch in '\u0750'..'\u077F' ||
                ch in '\u08A0'..'\u08FF' ||
                ch in '\uFB50'..'\uFDFF' ||
                ch in '\uFE70'..'\uFEFF'
            )

    private fun isHangul(ch: Char): Boolean =
        ch.isLetter() && (ch in '\uAC00'..'\uD7AF' || ch in '\u1100'..'\u11FF' || ch in '\u3130'..'\u318F')

    private fun isKana(ch: Char): Boolean =
        ch in '\u3040'..'\u309F' || ch in '\u30A0'..'\u30FF'

    private fun isCjk(ch: Char): Boolean =
        ch in '\u4E00'..'\u9FFF' || ch in '\u3400'..'\u4DBF'
}
