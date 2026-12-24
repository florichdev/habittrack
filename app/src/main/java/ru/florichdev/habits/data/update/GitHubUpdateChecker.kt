package ru.florichdev.habits.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.florichdev.habits.BuildConfig
import ru.florichdev.habits.domain.logic.VersionComparator
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class GitHubReleaseInfo(
    val tagName: String,
    val title: String,
    val changelog: String,
    val releasePageUrl: String,
    val apkDownloadUrl: String?,
    val apkSizeBytes: Long?,
    val publishedAt: String
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class UpdateAvailable(val release: GitHubReleaseInfo) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Lightweight zero-dependency GitHub Releases update checker.
 */
object GitHubUpdateChecker {

    suspend fun checkLatestRelease(
        repo: String = BuildConfig.GITHUB_REPO,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult {
        if (!BuildConfig.ENABLE_UPDATER) return UpdateCheckResult.Idle
        return withContext(Dispatchers.IO) {
            runCatching {
                val apiUrl = "https://api.github.com/repos/$repo/releases/latest"
                val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "HabitTrack-Android/${BuildConfig.VERSION_NAME}")
                }
                try {
                    val code = conn.responseCode
                    if (code == HttpURLConnection.HTTP_NOT_FOUND) {
                        return@runCatching UpdateCheckResult.UpToDate(currentVersion)
                    }
                    require(code in 200..299) { "HTTP $code" }

                    val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use {
                        it.readText()
                    }
                    val json = JSONObject(body)
                    val tag = json.optString("tag_name", "").trim()
                    if (tag.isEmpty()) {
                        return@runCatching UpdateCheckResult.UpToDate(currentVersion)
                    }

                    if (!VersionComparator.isNewer(tag, currentVersion)) {
                        return@runCatching UpdateCheckResult.UpToDate(currentVersion)
                    }

                    var apkUrl: String? = null
                    var apkSize: Long? = null
                    val assets = json.optJSONArray("assets")
                    if (assets != null) {
                        var fallbackUrl: String? = null
                        var fallbackSize: Long? = null
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            val name = asset.optString("name", "")
                            if (name.endsWith(".apk", ignoreCase = true)) {
                                val url = asset.optString("browser_download_url", "").ifBlank { null }
                                val sz = asset.optLong("size", 0L).takeIf { it > 0L }
                                if (fallbackUrl == null) {
                                    fallbackUrl = url
                                    fallbackSize = sz
                                }
                                if (!name.contains("offline", ignoreCase = true)) {
                                    apkUrl = url
                                    apkSize = sz
                                    break
                                }
                            }
                        }
                        if (apkUrl == null) {
                            apkUrl = fallbackUrl
                            apkSize = fallbackSize
                        }
                    }

                    val release = GitHubReleaseInfo(
                        tagName = tag,
                        title = json.optString("name", tag).ifBlank { tag },
                        changelog = json.optString("body", "").trim().take(2000),
                        releasePageUrl = json.optString(
                            "html_url",
                            "https://github.com/$repo/releases/latest"
                        ),
                        apkDownloadUrl = apkUrl,
                        apkSizeBytes = apkSize,
                        publishedAt = json.optString("published_at", "").take(10)
                    )
                    UpdateCheckResult.UpdateAvailable(release)
                } finally {
                    conn.disconnect()
                }
            }.getOrElse { err ->
                UpdateCheckResult.Error(err.message ?: "Network error")
            }
        }
    }
}
