package ai.gradium.phonon.tts

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val LATEST_API_URL =
    "https://api.github.com/repos/Zwiebelrostbraten/phonon-tts-android/releases/latest"
private const val RELEASE_TAG_BASE_URL =
    "https://github.com/Zwiebelrostbraten/phonon-tts-android/releases/tag/"
private const val PREFS_NAME = "release_check"
private const val KEY_LAST_CHECKED = "last_checked_ms"
private const val KEY_CACHED_TAG = "cached_tag"
private const val KEY_IGNORED_TAG = "ignored_tag"
private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L
private const val TIMEOUT_MS = 4_000
private const val MAX_RESPONSE_BYTES = 512 * 1024

internal object UpdatePolicy {
    fun newer(current: String, tag: String): Boolean {
        val cur = parseTriplet(current) ?: return false
        val tgt = parseTriplet(tag.removePrefix("v")) ?: return false
        for (i in 0..2) {
            if (tgt[i] != cur[i]) return tgt[i] > cur[i]
        }
        return false
    }

    internal fun isValidTag(tag: String): Boolean =
        parseTriplet(tag.removePrefix("v")) != null

    private fun parseTriplet(s: String): LongArray? {
        val parts = s.split('.')
        if (parts.size != 3) return null
        val out = LongArray(3)
        for (i in 0..2) {
            val part = parts[i]
            if (part.isEmpty()) return null
            for (c in part) {
                if (c !in '0'..'9') return null
            }
            out[i] = part.toLongOrNull() ?: return null
        }
        return out
    }
}

@Composable
internal fun ReleaseCheck() {
    if (!BuildConfig.GITHUB_RELEASE_CHECK) return
    val context = LocalContext.current
    val currentVersion = remember(context) { readCheckableVersion(context) } ?: return
    var availableTag by remember { mutableStateOf<String?>(null) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(currentVersion) {
        availableTag = withContext(Dispatchers.IO) {
            checkForUpdate(context, currentVersion)
        }
    }

    val tag = availableTag
    if (tag != null && !dismissed) {
        AlertDialog(
            onDismissRequest = { dismissed = true },
            title = { Text(stringResource(R.string.update_title)) },
            text = { Text(stringResource(R.string.update_message, tag)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        dismissed = true
                        openReleasePage(context, tag)
                    }
                ) {
                    Text(stringResource(R.string.update_open))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            dismissed = true
                            ignoreVersion(context, tag)
                        }
                    ) {
                        Text(stringResource(R.string.update_skip))
                    }
                    TextButton(onClick = { dismissed = true }) {
                        Text(stringResource(R.string.update_later))
                    }
                }
            }
        )
    }
}

private fun readCheckableVersion(context: Context): String? {
    val pm = context.packageManager
    val pkg = context.packageName
    val installer = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pm.getInstallSourceInfo(pkg).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            pm.getInstallerPackageName(pkg)
        }
    } catch (_: Exception) {
        null
    }
    if (installer == "org.fdroid.fdroid" || installer == "org.fdroid.basic") {
        return null
    }
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0)).versionName
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(pkg, 0).versionName
        }
    } catch (_: Exception) {
        null
    }
}

private fun checkForUpdate(context: Context, currentVersion: String): String? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val ignoredTag = prefs.getString(KEY_IGNORED_TAG, null)
    val now = System.currentTimeMillis()
    val lastChecked = prefs.getLong(KEY_LAST_CHECKED, 0L)
    val cachedTag = prefs.getString(KEY_CACHED_TAG, null)
    if (lastChecked > 0L && now >= lastChecked && now - lastChecked < CACHE_TTL_MS) {
        return cachedTag?.takeIf { it != ignoredTag && UpdatePolicy.newer(currentVersion, it) }
    }
    val latestTag = fetchLatestTag() ?: return null
    prefs.edit()
        .putLong(KEY_LAST_CHECKED, System.currentTimeMillis())
        .putString(KEY_CACHED_TAG, latestTag)
        .apply()
    return latestTag.takeIf { it != ignoredTag && UpdatePolicy.newer(currentVersion, it) }
}

private fun fetchLatestTag(): String? {
    val conn = try {
        URL(LATEST_API_URL).openConnection() as? HttpsURLConnection
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    } ?: return null
    return try {
        conn.requestMethod = "GET"
        conn.instanceFollowRedirects = false
        conn.connectTimeout = TIMEOUT_MS
        conn.readTimeout = TIMEOUT_MS
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
        if (conn.contentLengthLong > MAX_RESPONSE_BYTES) return null
        val body = conn.inputStream.use { stream ->
            val buf = ByteArray(8192)
            val out = ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = stream.read(buf)
                if (read == -1) break
                total += read
                if (total > MAX_RESPONSE_BYTES) return null
                out.write(buf, 0, read)
            }
            String(out.toByteArray(), Charsets.UTF_8)
        }
        val json = JSONObject(body)
        if (json.opt("draft") != false || json.opt("prerelease") != false) return null
        val tag = json.opt("tag_name") as? String ?: return null
        if (!UpdatePolicy.isValidTag(tag)) return null
        tag
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    } finally {
        conn.disconnect()
    }
}

private fun ignoreVersion(context: Context, tag: String) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_IGNORED_TAG, tag)
        .apply()
}

private fun openReleasePage(context: Context, tag: String) {
    if (!UpdatePolicy.isValidTag(tag)) return
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("$RELEASE_TAG_BASE_URL$tag"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}
