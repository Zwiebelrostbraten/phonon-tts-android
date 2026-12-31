package ai.gradium.phonon.tts

/**
 * Strips raw SSML markup while keeping prose, paragraph breaks, comparisons, and UTF-16 offset
 * mappings back to the original input.
 */
object Ssml {
    class Cleaned internal constructor(
        val text: String,
        private val trimStart: Int,
        private val starts: IntArray?,
        private val ends: IntArray?,
    ) {
        fun start(index: Int): Int {
            checkBounds(index)
            if (text.isEmpty()) return 0
            return if (starts == null) trimStart + index
            else if (index == text.length) ends!![index - 1] else starts[index]
        }

        fun end(exclusive: Int): Int {
            checkBounds(exclusive)
            if (text.isEmpty()) return 0
            return if (ends == null) trimStart + exclusive
            else if (exclusive == 0) starts!![0] else ends[exclusive - 1]
        }

        private fun checkBounds(offset: Int) {
            if (offset < 0 || offset > text.length) {
                throw IndexOutOfBoundsException("offset=$offset, length=${text.length}")
            }
        }
    }

    private const val NO_SPACE = 0
    private const val TAG_SPACE = 1
    private const val LITERAL_SPACE = 2
    private const val LITERAL_THEN_TAG_SPACE = 3
    private const val PUNCTUATION = ",.!?;:"

    private val NAMED = mapOf(
        "amp" to '&',
        "lt" to '<',
        "gt" to '>',
        "quot" to '"',
        "apos" to '\'',
        "nbsp" to ' ',
    )

    fun strip(text: String): String = clean(text).text

    fun clean(text: String): Cleaned {
        val n = text.length
        if (text.indexOf('<') < 0 && text.indexOf('&') < 0) {
            var s = 0
            while (s < n && text[s] <= ' ') s++
            var e = n
            while (e > s && text[e - 1] <= ' ') e--
            return Cleaned(text.substring(s, e), s, null, null)
        }
        return Scanner(text).run()
    }

    private class Scanner(private val text: String) {
        private val n = text.length
        private val out = StringBuilder(n)
        private val starts = IntArray(n)
        private val ends = IntArray(n)
        private var lastNonBlankLen = 0

        private var spaceState = NO_SPACE
        private var spaceStart = 0
        private var spaceEnd = 0

        private var noMoreComments = false
        private var noMoreCdata = false
        private var deadTagMask: ByteArray? = null
        private var deadPiMask: ByteArray? = null

        fun run(): Cleaned {
            var i = 0
            while (i < n) {
                when (val ch = text[i]) {
                    '<' -> {
                        val next = scanMarkupEnd(i)
                        if (next > i) {
                            markTagSpace(i, next)
                            i = next
                            continue
                        }
                        emitChar(ch, i, i + 1)
                        i++
                    }
                    '&' -> {
                        val next = tryDecodeEntity(i)
                        if (next > i) {
                            i = next
                            continue
                        }
                        emitChar(ch, i, i + 1)
                        i++
                    }
                    else -> {
                        emitSourceChar(ch, i, i + 1)
                        i++
                    }
                }
            }
            val cleaned = out.substring(0, lastNonBlankLen)
            if (cleaned.isEmpty()) return Cleaned("", 0, null, null)
            return Cleaned(cleaned, 0, starts, ends)
        }

        private fun scanMarkupEnd(i: Int): Int {
            if (i + 1 >= n) return -1
            return when (text[i + 1]) {
                '!' -> when {
                    text.startsWith("<!--", i) -> {
                        if (noMoreComments) return -1
                        val close = text.indexOf("-->", i + 4)
                        if (close < 0) {
                            noMoreComments = true
                            -1
                        } else {
                            close + 3
                        }
                    }
                    text.startsWith("<![CDATA[", i) -> {
                        if (noMoreCdata) return -1
                        val close = text.indexOf("]]>", i + 9)
                        if (close < 0) {
                            noMoreCdata = true
                            -1
                        } else {
                            close + 3
                        }
                    }
                    i + 2 < n && isAsciiLetter(text[i + 2]) -> scanQuotedClose(i + 3, isPi = false)
                    else -> -1
                }
                '?' -> if (i + 2 < n && isAsciiLetter(text[i + 2])) scanQuotedClose(i + 3, isPi = true) else -1
                '/' -> if (i + 2 < n && isAsciiLetter(text[i + 2])) scanQuotedClose(i + 3, isPi = false) else -1
                else -> if (isAsciiLetter(text[i + 1])) scanQuotedClose(i + 2, isPi = false) else -1
            }
        }

        private fun scanQuotedClose(start: Int, isPi: Boolean): Int {
            var quote = '\u0000'
            var p = start
            val mask = if (isPi) deadPiMask else deadTagMask
            while (p < n) {
                val bit = stateBit(quote)
                if (mask != null && (mask[p].toInt() and bit) != 0) break
                val c = text[p]
                if (quote == '\u0000') {
                    if (isPi) {
                        if (c == '?' && p + 1 < n && text[p + 1] == '>') return p + 2
                    } else {
                        if (c == '>') return p + 1
                        if (c == '<') return -1
                    }
                    if (c == '"' || c == '\'') quote = c
                } else if (c == quote) {
                    quote = '\u0000'
                }
                p++
            }
            if (p <= start) return -1
            val failedMask = mask ?: ByteArray(n).also {
                if (isPi) deadPiMask = it else deadTagMask = it
            }
            var q = '\u0000'
            for (k in start until p) {
                failedMask[k] = (failedMask[k].toInt() or stateBit(q)).toByte()
                val c = text[k]
                if (q == '\u0000') {
                    if (c == '"' || c == '\'') q = c
                } else if (c == q) {
                    q = '\u0000'
                }
            }
            return -1
        }

        private fun tryDecodeEntity(i: Int): Int {
            if (i + 1 >= n) return -1
            if (text[i + 1] == '#') {
                var j = i + 2
                val hex = j < n && (text[j] == 'x' || text[j] == 'X')
                if (hex) j++
                val digitStart = j
                var code = 0
                var overflow = false
                while (j < n) {
                    val d = digitValue(text[j], hex)
                    if (d < 0) break
                    if (code <= 0x10FFFF) {
                        code = (if (hex) code shl 4 else code * 10) + d
                    } else {
                        overflow = true
                    }
                    j++
                }
                if (j == digitStart || j >= n || text[j] != ';' || overflow || !isValidXmlCodePoint(code)) {
                    return -1
                }
                if (code <= 0xFFFF) {
                    emitSourceChar(code.toChar(), i, j + 1)
                } else {
                    emitChar(Character.highSurrogate(code), i, j + 1)
                    emitChar(Character.lowSurrogate(code), i, j + 1)
                }
                return j + 1
            }
            var j = i + 1
            while (j < n && isAsciiAlnum(text[j]) && j - i <= 5) j++
            if (j == i + 1 || j >= n || text[j] != ';') return -1
            val ch = NAMED[text.substring(i + 1, j).lowercase()] ?: return -1
            emitSourceChar(ch, i, j + 1)
            return j + 1
        }

        private fun emitSourceChar(ch: Char, origStart: Int, origEnd: Int) {
            when {
                ch == '\n' || ch == '\r' -> {
                    if (out.isEmpty()) return
                    spaceState = NO_SPACE
                    appendRaw(ch, origStart, origEnd)
                }
                isHorizontalSpace(ch) -> markLiteralSpace(origStart, origEnd)
                else -> emitChar(ch, origStart, origEnd)
            }
        }

        private fun emitChar(ch: Char, origStart: Int, origEnd: Int) {
            if (out.isEmpty() && ch <= ' ') return
            if (spaceState != NO_SPACE && ch !in PUNCTUATION) {
                appendRaw(' ', spaceStart, spaceEnd)
            }
            spaceState = NO_SPACE
            appendRaw(ch, origStart, origEnd)
            if (ch > ' ') lastNonBlankLen = out.length
        }

        private fun markLiteralSpace(origStart: Int, origEnd: Int) {
            if (atBoundary()) return
            when (spaceState) {
                NO_SPACE, TAG_SPACE -> {
                    spaceState = LITERAL_SPACE
                    spaceStart = origStart
                    spaceEnd = origEnd
                }
                LITERAL_SPACE -> spaceEnd = origEnd
            }
        }

        private fun markTagSpace(origStart: Int, origEnd: Int) {
            if (atBoundary()) return
            when (spaceState) {
                NO_SPACE -> {
                    spaceState = TAG_SPACE
                    spaceStart = origStart
                    spaceEnd = origEnd
                }
                TAG_SPACE -> spaceEnd = origEnd
                LITERAL_SPACE -> spaceState = LITERAL_THEN_TAG_SPACE
            }
        }

        private fun atBoundary(): Boolean {
            if (out.isEmpty()) return true
            val prev = out[out.length - 1]
            return prev == '\n' || prev == '\r'
        }

        private fun appendRaw(ch: Char, origStart: Int, origEnd: Int) {
            val idx = out.length
            out.append(ch)
            starts[idx] = origStart
            ends[idx] = origEnd
        }
    }

    private fun stateBit(quote: Char): Int = when (quote) {
        '"' -> 2
        '\'' -> 4
        else -> 1
    }

    private fun isAsciiLetter(c: Char): Boolean = c in 'a'..'z' || c in 'A'..'Z'

    private fun isAsciiAlnum(c: Char): Boolean = isAsciiLetter(c) || c in '0'..'9'

    private fun isHorizontalSpace(c: Char): Boolean =
        c == ' ' || c == '\t' || c == '\u000B' || c == '\u000C'

    private fun digitValue(c: Char, hex: Boolean): Int = when (c) {
        in '0'..'9' -> c - '0'
        in 'a'..'f' -> if (hex) c - 'a' + 10 else -1
        in 'A'..'F' -> if (hex) c - 'A' + 10 else -1
        else -> -1
    }

    private fun isValidXmlCodePoint(cp: Int): Boolean =
        cp == 0x9 || cp == 0xA || cp == 0xD ||
            cp in 0x20..0xD7FF ||
            cp in 0xE000..0xFFFD ||
            cp in 0x10000..0x10FFFF
}