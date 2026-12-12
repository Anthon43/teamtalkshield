package com.anthony.teamtalkshield.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** The newest release of the public install repository. */
data class ReleaseInfo(
    val version: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val notes: String = ""
)

sealed interface UpdateResult {
    data class Newer(val release: ReleaseInfo, val installed: String) : UpdateResult
    data class UpToDate(val installed: String) : UpdateResult
    data object NoInternet : UpdateResult
    data class Failed(val message: String) : UpdateResult
}

/**
 * Reads the newest release from the public GitHub repository.
 * The app never installs by itself: it only offers the download.
 */
class UpdateChecker(
    private val repository: String = "Anthon43/teamtalkshield",
    private val installedVersion: String
) {

    suspend fun check(): UpdateResult = withContext(Dispatchers.IO) {
        val url = "https://api.github.com/repos/$repository/releases/latest"
        val connection = try {
            (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15_000
                readTimeout = 15_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "TeamTalkShield")
            }
        } catch (error: Exception) {
            return@withContext UpdateResult.NoInternet
        }

        try {
            val code = connection.responseCode
            if (code != 200) {
                return@withContext UpdateResult.Failed("GitHub answered $code")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            val version = VersionCompare.versionFromTag(tag)
            val assets = json.optJSONArray("assets")
            val asset = assets?.let { list ->
                (0 until list.length())
                    .map { list.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk") }
            }
            if (version.isEmpty() || asset == null) {
                return@withContext UpdateResult.Failed("The release has no APK file")
            }
            val release = ReleaseInfo(
                version = version,
                downloadUrl = asset.optString("browser_download_url"),
                sizeBytes = asset.optLong("size", 0L),
                notes = json.optString("name", "")
            )
            if (VersionCompare.isNewer(version, installedVersion)) {
                UpdateResult.Newer(release, installedVersion)
            } else {
                UpdateResult.UpToDate(installedVersion)
            }
        } catch (error: Exception) {
            UpdateResult.Failed(error.message ?: "The check failed")
        } finally {
            runCatching { connection.disconnect() }
        }
    }
}
