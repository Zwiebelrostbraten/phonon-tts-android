package ai.gradium.phonon.tts

import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import javax.net.ssl.SSLException

/** Maps installation, download, and activation failures into concise, secret-free user diagnostics. */
object InstallDiagnostics {
    private val urlPattern = Regex("""https?://[^\s)\]"']+""", RegexOption.IGNORE_CASE)
    private val tokenPattern = Regex("""hf_[A-Za-z0-9_-]+""")
    private val bearerPattern = Regex("""Bearer\s+\S+""", RegexOption.IGNORE_CASE)

    internal fun isAccessDenied(throwable: Throwable): Boolean =
        generateSequence(throwable) { it.cause }.take(6).any { it.message?.contains("401/403") == true }

    fun format(throwable: Throwable): String {
        if (isAccessDenied(throwable)) return "Access denied (HTTP 401/403): accept the model terms on Hugging Face and save a valid read token."
        val chain = generateSequence(throwable) { it.cause }.take(6).toList()
        if (chain.any { it is UnsatisfiedLinkError || it is NoClassDefFoundError || it is ExceptionInInitializerError }) {
            return "Native speech engine (libptts_ffi.so) is missing from this APK build."
        }
        val firstMessage = chain.firstNotNullOfOrNull { it.message?.trim()?.takeIf { msg -> msg.isNotEmpty() } }
        val sanitized = firstMessage?.let(::sanitize)
        if (sanitized != null) {
            when {
                "401/403" in sanitized ->
                    return "Access denied (HTTP 401/403): accept the model terms on Hugging Face and save a valid read token."
                "Invalid HF read token format" in sanitized ->
                    return "Invalid Hugging Face token format. Tokens must start with hf_ and contain only letters and numbers."
                sanitized.startsWith("Unsafe download redirect") ->
                    return sanitized.replace("Unsafe download redirect", "Blocked download redirect")
                "Not enough storage" in sanitized ->
                    return "Not enough free storage on this device to install the model."
                "File integrity check failed" in sanitized ||
                    "Incomplete download" in sanitized ||
                    "Unexpected file length" in sanitized ||
                    "Download exceeds size limit" in sanitized ||
                    "Server returned HTML" in sanitized ||
                    "Too many redirects" in sanitized ||
                    "Missing redirect" in sanitized ||
                    "Download HTTP " in sanitized ||
                    "Import exceeds" in sanitized ||
                    "Incomplete checkpoint" in sanitized ||
                    "Invalid config.json" in sanitized ||
                    "Invalid tokenizer.json" in sanitized ->
                    return sanitized
            }
        }
        val ioCause = chain.firstOrNull { it is IOException }
        if (ioCause != null) {
            return when (ioCause) {
                is UnknownHostException -> {
                    val host = ioCause.message?.trim()?.substringBefore(':')?.takeIf { it.isNotEmpty() }?.let(::sanitize)
                    if (host != null) "Network error: could not resolve $host. Check internet access and retry."
                    else "Network error: host could not be resolved. Check internet access and retry."
                }
                is SocketTimeoutException ->
                    "Network timeout while downloading model files. Check your connection and retry."
                is SSLException ->
                    "Secure TLS connection failed while downloading. Check device date/time and network."
                else -> {
                    val detail = ioCause.message?.trim()?.takeIf { it.isNotEmpty() }?.let(::sanitize)
                    if (detail != null) "Network or storage I/O error: $detail"
                    else "Network or storage I/O error (${ioCause.javaClass.simpleName})."
                }
            }
        }
        return sanitized ?: "${throwable.javaClass.simpleName}: installation could not complete."
    }

    internal fun sanitize(raw: String): String {
        var text = raw.replace('\n', ' ').replace('\r', ' ').trim()
        text = bearerPattern.replace(text, "Bearer [redacted]")
        text = tokenPattern.replace(text, "[redacted-token]")
        text = urlPattern.replace(text) { match ->
            val candidate = match.value.trimEnd('.', ',', ';')
            val suffix = match.value.removePrefix(candidate)
            val safe = runCatching {
                val uri = URI(candidate)
                val scheme = uri.scheme?.lowercase() ?: "https"
                val host = uri.host?.takeIf { it.isNotBlank() } ?: "unknown"
                "$scheme://$host"
            }.getOrDefault("[url]")
            safe + suffix
        }
        return text.replace(Regex("\\s+"), " ").take(240)
    }
}
