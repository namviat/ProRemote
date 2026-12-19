package com.proremote.app.updater

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.FileProvider
import com.proremote.app.BuildConfig
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class UpdateInfo(
    val downloadUrl: String,
    val updatedAt: String
)

data class UpdateState(
    val info: UpdateInfo? = null,
    val downloading: Boolean = false,
    val installing: Boolean = false,
    val progress: Float = 0f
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
 * Launch-only GitHub release checker and in-place APK installer.
 * Every network failure is silent: offline launches stay on the plain canvas.
 */
class AppUpdater(context: Context) {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow(UpdateState())
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    suspend fun launchCheck() = withContext(Dispatchers.IO) {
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
            _state.value = UpdateState(info = UpdateInfo(asset.browserDownloadUrl, updatedAt))
        }
    }

    fun dismiss() {
        _state.value = UpdateState()
    }

    suspend fun downloadAndInstall() = withContext(Dispatchers.IO) {
        val info = _state.value.info ?: return@withContext
        if (_state.value.downloading || _state.value.installing) return@withContext
        _state.update { it.copy(downloading = true, progress = 0f) }

        val directory = File(appContext.cacheDir, UPDATE_DIR).apply { mkdirs() }
        val apk = File(directory, APK_NAME)
        try {
            download(info.downloadUrl, apk) { fraction ->
                _state.update { it.copy(progress = fraction) }
            }
            if (!apk.exists() || apk.length() == 0L) {
                throw IOException("Empty update download")
            }
            _state.update { it.copy(downloading = false, installing = true, progress = 1f) }
            install(apk)
        } catch (error: Exception) {
            apk.delete()
            _state.value = UpdateState()
        }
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

    private fun download(url: String, target: File, onProgress: (Float) -> Unit) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = true
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = DOWNLOAD_TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/octet-stream")
            connection.setRequestProperty("User-Agent", "ProRemote-Android")
            if (connection.responseCode !in 200..299) {
                throw IOException("Update download failed: ${connection.responseCode}")
            }
            val total = connection.contentLengthLong
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var written = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        written += read
                        if (total > 0) {
                            onProgress((written.toFloat() / total).coerceIn(0f, 1f))
                        }
                    }
                }
            }
            onProgress(1f)
        } finally {
            connection.disconnect()
        }
    }

    private fun install(apk: File) {
        val installer = appContext.packageManager.packageInstaller
        try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(appContext.packageName)
            }
            val sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                session.openWrite(APK_NAME, 0L, apk.length()).use { output ->
                    apk.inputStream().use { input -> input.copyTo(output) }
                    session.fsync(output)
                }
                val callback = Intent(appContext, UpdateInstallReceiver::class.java)
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
                val pending = PendingIntent.getBroadcast(appContext, sessionId, callback, flags)
                session.commit(pending.intentSender)
            }
            // PackageInstaller owns the copied session data, so the cache file is
            // no longer needed the moment the session is committed.
            apk.delete()
            _state.value = UpdateState()
        } catch (error: Exception) {
            openInstallerFallback(apk)
        }
    }

    private fun openInstallerFallback(apk: File) {
        try {
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                apk
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
            appContext.startActivity(intent)
        } catch (error: Exception) {
            apk.delete()
        } finally {
            _state.value = UpdateState()
        }
    }

    private fun cleanupUpdates() {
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
        const val TIMEOUT_MS = 5_000
        const val DOWNLOAD_TIMEOUT_MS = 20_000
        const val SELF_TRIGGER_BUFFER_MS = 60_000L
    }
}
