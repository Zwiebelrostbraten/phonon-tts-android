package ai.gradium.phonon.tts

import android.content.Context
import com.google.re2j.Pattern
import org.json.JSONArray
import org.json.JSONObject

internal data class PronunciationRule(val pattern: String, val replacement: String, val enabled: Boolean = true)

internal object PronunciationEngine {
    const val MAX_RULES = 100
    const val MAX_PATTERN = 512
    const val MAX_REPLACEMENT = 1024
    const val MAX_INPUT = 16384
    const val MAX_OUTPUT = MAX_INPUT
    private const val MAX_MATCHES = 4096
    private data class Compiled(val pattern: Pattern, val parts: List<Any>)

    private fun parse(pattern: String, replacement: String): Compiled {
        require(pattern.isNotEmpty() && pattern.length <= MAX_PATTERN && replacement.length <= MAX_REPLACEMENT)
        val compiled = Pattern.compile(pattern)
        // Reject common context-dependent zero-width matches as well as unconditional ones.
        // Every match is also checked at runtime because no finite set of probes is exhaustive.
        for (probe in listOf("", "a", " ", "a b", "a\nb", "0", "é")) {
            val matcher = compiled.matcher(probe)
            while (matcher.find()) require(matcher.start() != matcher.end())
        }
        val groups = compiled.matcher("").groupCount()
        val parts = mutableListOf<Any>()
        val literal = StringBuilder()
        var i = 0
        while (i < replacement.length) {
            when (val c = replacement[i++]) {
                '$' -> {
                    require(i < replacement.length && replacement[i] in '0'..'9')
                    if (literal.isNotEmpty()) { parts.add(literal.toString()); literal.setLength(0) }
                    var n = replacement[i++] - '0'
                    require(n <= groups)
                    while (i < replacement.length && replacement[i] in '0'..'9') {
                        val next = n * 10 + (replacement[i] - '0')
                        if (next > groups) break
                        n = next; i++
                    }
                    parts.add(n)
                }
                '\\' -> { require(i < replacement.length); literal.append(replacement[i++]) }
                else -> literal.append(c)
            }
        }
        if (literal.isNotEmpty()) parts.add(literal.toString())
        return Compiled(compiled, parts)
    }

    fun validate(pattern: String, replacement: String): String? = try {
        parse(pattern, replacement); null
    } catch (_: RuntimeException) { "invalid" }

    fun compile(rules: List<PronunciationRule>): (String) -> String {
        val compiled = rules.take(MAX_RULES).filter { it.enabled }.mapNotNull {
            try { parse(it.pattern, it.replacement) } catch (_: RuntimeException) { null }
        }
        return transform@{ input ->
            if (input.length > MAX_INPUT) return@transform input
            var text = input
            var budget = MAX_MATCHES
            for (rule in compiled) {
                try {
                    val matcher = rule.pattern.matcher(text)
                    val out = StringBuilder()
                    var end = 0
                    var valid = true
                    while (matcher.find()) {
                        if (matcher.start() == matcher.end() || --budget < 0) { valid = false; break }
                        out.append(text, end, matcher.start())
                        for (part in rule.parts) {
                            if (part is Int) out.append(matcher.group(part) ?: "") else out.append(part as String)
                            if (out.length > MAX_OUTPUT) { valid = false; break }
                        }
                        if (!valid) break
                        end = matcher.end()
                    }
                    if (!valid || out.length + text.length - end > MAX_OUTPUT) break
                    out.append(text, end, text.length)
                    text = out.toString()
                } catch (_: RuntimeException) { break }
            }
            text
        }
    }
}

internal object PronunciationRules {
    private val lock = Any()
    private data class Cache(val serialized: String?, val transform: (String) -> String)
    private val cache = mutableMapOf<String, Cache>()
    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("pronunciation_rules", Context.MODE_PRIVATE)

    private fun decode(raw: String?): List<PronunciationRule> = try {
        if (raw == null || raw.length > 200000) emptyList() else {
            val array = JSONArray(raw)
            (0 until minOf(array.length(), PronunciationEngine.MAX_RULES)).mapNotNull { i ->
                val item = array.optJSONObject(i) ?: return@mapNotNull null
                val pattern = item.optString("pattern", "")
                val replacement = item.optString("replacement", "")
                if (PronunciationEngine.validate(pattern, replacement) != null) null
                else PronunciationRule(pattern, replacement, item.optBoolean("enabled", true))
            }
        }
    } catch (_: Exception) { emptyList() }

    fun snapshot(context: Context, language: String): (String) -> String = synchronized(lock) {
        if (language !in Model.SUPPORTED) return@synchronized { text: String -> text }
        val raw = prefs(context).getString(language, null)
        val old = cache[language]
        if (old != null && old.serialized == raw) old.transform else {
            val transform = PronunciationEngine.compile(decode(raw))
            cache[language] = Cache(raw, transform)
            transform
        }
    }
    fun load(context: Context, language: String): List<PronunciationRule> = synchronized(lock) {
        if (language !in Model.SUPPORTED) emptyList() else decode(prefs(context).getString(language, null))
    }
    fun save(context: Context, language: String, rules: List<PronunciationRule>): Boolean = synchronized(lock) {
        if (language !in Model.SUPPORTED || rules.size > PronunciationEngine.MAX_RULES || rules.any { PronunciationEngine.validate(it.pattern, it.replacement) != null }) return@synchronized false
        val array = JSONArray()
        rules.forEach { array.put(JSONObject().put("pattern", it.pattern).put("replacement", it.replacement).put("enabled", it.enabled)) }
        val raw = array.toString()
        if (raw.length > 200000) return@synchronized false
        val saved = prefs(context).edit().putString(language, raw).commit()
        if (saved) cache.remove(language)
        saved
    }
}
