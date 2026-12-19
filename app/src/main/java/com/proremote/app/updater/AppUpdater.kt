package com.proremote.app.updater

import android.content.Context
import com.proremote.app.BuildConfig
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class UpdateInfo(
    val downloadUrl: String,
    val updatedAt: String,
    val sha: String = ""
) {
    /** Stable identity for the update, used by the singleton download lock. */
    val targetKey: String get() = sha.ifBlank { updatedAt }
}

data class UpdateState(
    val info: UpdateInfo? = null
)

@Serializable
private data class GithubRelease(
    @SerialName("updated_at") val updatedAt: String = "",
    val body: String = "",
    val assets: List<GithubAsset> = emptyList()
)

@Serializable
private data class GithubAsset(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

/**
 * Launch-only GitHub release checker.
 *
 * Checking only decides whether the Update Available card should appear.
 * Downloading, progress notifications and installer handoff are delegated to
 * [UpdateDownloadService] so dismissing the card never cancels the update.
 * Every network failure is silent: offline launches stay on the plain canvas.
 */
class AppUpdater(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    suspend fun launchCheck() = withContext(Dispatchers.IO) {
        // Reopening from Recent Tabs while an update is active must not show
        // the card again or start a second download.
        if (UpdateDownloadState.hasActive(appContext)) {
            UpdateDownloadService.resumeIfNeeded(appContext)
            return@withContext
        }

        cleanupUpdates()
        val release = fetchRelease() ?: return@withContext
        // The workflow stamps the commit SHA into the release body. When the
        // published APK was built from the commit this app was built from,
        // never offer it as an update even if the upload happened minutes
        // after the embedded build timestamp.
        val currentSha = BuildConfig.GIT_SHA.trim()
        if (currentSha.isNotEmpty() && currentSha != "unknown" &&
            release.body.contains(currentSha, ignoreCase = true)
        ) {
            return@withContext
        }
        val asset = release.assets.firstOrNull { it.name == APK_NAME } ?: return@withContext
        if (asset.browserDownloadUrl.isBlank()) return@withContext
        val updatedAt = asset.updatedAt.ifBlank { release.updatedAt }
        val releaseTime = parseTimestamp(updatedAt) ?: return@withContext
        val buildTime = parseTimestamp(BuildConfig.BUILD_TIMESTAMP) ?: return@withContext
        if (releaseTime > buildTime + SELF_TRIGGER_BUFFER_MS) {
            val sha = COMMIT_SHA.find(release.body)?.groupValues?.getOrNull(1).orEmpty()
            _state.value = UpdateState(
                UpdateInfo(
                    downloadUrl = asset.browserDownloadUrl,
                    updatedAt = updatedAt,
                    sha = sha
                )
            )
        }
    }

    fun dismiss() {
        _state.value = UpdateState()
    }

    /**
     * Dismisses the card immediately and hands the download to the foreground
     * service. The service owns every failure path from here on.
     */
    fun startUpdate() {
        val info = _state.value.info ?: return
        _state.value = UpdateState()
        UpdateDownloadService.start(appContext, info)
    }

    private fun fetchRelease(): GithubRelease? {
        val connection = URL(RELEASE_API).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "ProRemote-Android")
            if (connection.responseCode !in 200..299) return null
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            json.decodeFromString<GithubRelease>(body)
        } catch (error: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun cleanupUpdates() {
        // Only sweep stale files when no download owns the updates directory.
        if (UpdateDownloadState.hasActive(appContext)) return
        val directory = File(appContext.cacheDir, UPDATE_DIR)
        if (!directory.exists()) return
        directory.listFiles()?.forEach { file ->
            runCatching {
                if (file.isDirectory) file.deleteRecursively() else file.delete()
            }
        }
    }

    private fun parseTimestamp(value: String): Long? =
        runCatching { Instant.parse(value).toEpochMilli() }.getOrNull()

    private companion object {
        const val APK_NAME = "ProRemote-latest.apk"
        const val UPDATE_DIR = "updates"
        const val RELEASE_API =
            "https://api.github.com/repos/namviat/ProRemote/releases/tags/latest-dev"
        const val TIMEOUT_MS = 15_000
        const val SELF_TRIGGER_BUFFER_MS = 60_000L
        val COMMIT_SHA = Regex("(?i)\\bcommit\\s+([0-9a-f]{7,40})\\b")
    }
}
