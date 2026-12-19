package com.proremote.app.updater

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.proremote.app.MainActivity
import com.proremote.app.R
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * Foreground data-sync downloader for the rolling GitHub release.
 *
 * The UI only asks for a download; all network, notification and installer work
 * happens here so the remote stays responsive and the download survives the
 * activity/task being dismissed from Recent Tabs.
 */
class UpdateDownloadService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var downloadJob: Job? = null

    @Volatile
    private var activeConnection: HttpURLConnection? = null

    private var foregroundStarted = false
    private var lastNotificationAt = 0L

    private val notifications: NotificationManagerCompat by lazy {
        NotificationManagerCompat.from(this)
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            cancelDownload()
            return START_NOT_STICKY
        }

        // Satisfy the startForegroundService contract immediately, before any
        // persisted-state validation can bail out.
        startForegroundNotification()

        val target = intent?.getStringExtra(EXTRA_TARGET)
            ?: UpdateDownloadState.activeTarget(this)
        val url = intent?.getStringExtra(EXTRA_URL)
            ?: UpdateDownloadState.activeUrl(this)

        if (target.isNullOrBlank() || url.isNullOrBlank()) {
            UpdateDownloadState.finish(this)
            stopForegroundNotification()
            stopSelf(startId)
            return START_NOT_STICKY
        }

        if (downloadJob?.isActive == true) return START_STICKY

        if (!UpdateDownloadState.isDownloading() && !UpdateDownloadState.adopt(this, target)) {
            // A different download already owns the singleton slot.
            stopForegroundNotification()
            stopSelf(startId)
            return START_NOT_STICKY
        }

        lastNotificationAt = 0L
        downloadJob = scope.launch { runDownload(url, target) }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        activeConnection?.disconnect()
        super.onDestroy()
    }

    private suspend fun runDownload(url: String, targetKey: String) {
        var apk: File? = null
        try {
            val directory = File(cacheDir, UPDATE_DIR).apply { mkdirs() }
            apk = File(directory, APK_NAME)
            if (apk.exists()) apk.delete()

            download(url, apk) { fraction, downloaded, total ->
                updateProgressNotification(fraction, downloaded, total)
            }

            if (!apk.exists() || apk.length() == 0L) {
                throw IOException("Empty update download")
            }

            // The download is complete. Drop the progress notification before
            // the system installer prompt appears so SystemUI never shows a
            // stale 100% download.
            stopForegroundNotification()
            install(apk)
            UpdateDownloadState.finish(this)
        } catch (error: CancellationException) {
            apk?.delete()
            UpdateDownloadState.finish(this)
            stopForegroundNotification()
            throw error
        } catch (error: Exception) {
            apk?.delete()
            UpdateDownloadState.finish(this)
            stopForegroundNotification()
        } finally {
            downloadJob = null
            stopSelf()
        }
    }

    private suspend fun download(
        url: String,
        target: File,
        onProgress: (Float?, Long, Long) -> Unit
    ) {
        val connection = openFollowingRedirects(url)
        activeConnection = connection
        try {
            val total = connection.contentLengthLong
            BufferedInputStream(connection.inputStream, BUFFER_SIZE).use { input ->
                BufferedOutputStream(target.outputStream(), BUFFER_SIZE).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var written = 0L
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        output.write(buffer, 0, read)
                        written += read
                        onProgress(
                            if (total > 0) {
                                (written.toFloat() / total).coerceIn(0f, 1f)
                            } else {
                                null
                            },
                            written,
                            total
                        )
                    }
                    output.flush()
                }
            }
            onProgress(1f, target.length(), target.length())
        } finally {
            activeConnection = null
            connection.disconnect()
        }
    }

    /**
     * GitHub Releases answer with 302s that hop to a different host
     * (objects.githubusercontent.com). Follow those explicitly so both the
     * status code and the final host are handled deterministically.
     */
    private fun openFollowingRedirects(url: String): HttpURLConnection {
        var current = URL(url)
        var redirects = 0
        while (true) {
            val connection = current.openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("Accept", "application/octet-stream")
            connection.setRequestProperty("User-Agent", "ProRemote-Android")

            val code = try {
                connection.responseCode
            } catch (error: Exception) {
                connection.disconnect()
                throw error
            }

            if (code in REDIRECT_CODES) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank() || redirects >= MAX_REDIRECTS) {
                    throw IOException("Update redirect failed: $code")
                }
                redirects += 1
                current = URL(current, location)
                continue
            }

            if (code !in 200..299) {
                connection.disconnect()
                throw IOException("Update download failed: $code")
            }
            return connection
        }
    }

    private fun startForegroundNotification() {
        if (foregroundStarted) return
        val notification = buildNotification(
            percent = null,
            indeterminate = true,
            content = "Preparing download..."
        )
        val type = if (Build.VERSION.SDK_INT >= 29) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
        foregroundStarted = true
    }

    private fun updateProgressNotification(
        fraction: Float?,
        downloaded: Long,
        total: Long,
        force: Boolean = false
    ) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastNotificationAt < PROGRESS_INTERVAL_MS) return
        lastNotificationAt = now

        val percent = fraction?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
        val content = when {
            percent == null -> "${formatBytes(downloaded)} downloaded"
            total > 0L -> "$percent% · ${formatBytes(downloaded)} of ${formatBytes(total)}"
            else -> "$percent%"
        }
        val notification = buildNotification(
            percent = percent,
            indeterminate = percent == null,
            content = content
        )
        runCatching { notifications.notify(NOTIFICATION_ID, notification) }
    }

    private fun buildNotification(
        percent: Int?,
        indeterminate: Boolean,
        content: String
    ): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            pendingIntentFlags()
        )
        val cancel = PendingIntent.getService(
            this,
            1,
            Intent(this, UpdateDownloadService::class.java).setAction(ACTION_CANCEL),
            pendingIntentFlags()
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_update_download)
            .setColor(0xFFF0542B.toInt())
            .setContentTitle("Downloading ProRemote update...")
            .setContentText(content)
            .setContentIntent(openApp)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setProgress(100, percent ?: 0, indeterminate)
            .addAction(R.drawable.ic_update_download, "CANCEL", cancel)
            .build()
    }

    private fun stopForegroundNotification() {
        if (foregroundStarted) {
            stopForeground(Service.STOP_FOREGROUND_REMOVE)
            foregroundStarted = false
        }
        runCatching { notifications.cancel(NOTIFICATION_ID) }
    }

    private fun cancelDownload() {
        downloadJob?.cancel()
        activeConnection?.disconnect()
        downloadJob = null
        UpdateDownloadState.finish(this)
        stopForegroundNotification()
        stopSelf()
    }

    private fun install(apk: File) {
        val installer = packageManager.packageInstaller
        var sessionId: Int? = null
        try {
            val params = PackageInstaller.SessionParams(
                PackageInstaller.SessionParams.MODE_FULL_INSTALL
            ).apply {
                setAppPackageName(packageName)
            }
            val id = installer.createSession(params)
            sessionId = id
            installer.openSession(id).use { session ->
                session.openWrite(APK_NAME, 0L, apk.length()).use { output ->
                    BufferedInputStream(apk.inputStream(), BUFFER_SIZE).use { input ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            if (read == 0) continue
                            output.write(buffer, 0, read)
                        }
                    }
                    session.fsync(output)
                }
                val callback = Intent(this, UpdateInstallReceiver::class.java)
                val pending = PendingIntent.getBroadcast(
                    this,
                    id,
                    callback,
                    installerPendingIntentFlags()
                )
                session.commit(pending.intentSender)
            }
            // PackageInstaller owns the copied bytes after commit.
            apk.delete()
        } catch (error: Exception) {
            sessionId?.let { id -> runCatching { installer.abandonSession(id) } }
            openInstallerFallback(apk)
        }
    }

    private fun openInstallerFallback(apk: File) {
        try {
            val uri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                apk
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
                )
            }
            startActivity(intent)
        } catch (error: Exception) {
            apk.delete()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "App updates",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Background ProRemote update downloads"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun pendingIntentFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_IMMUTABLE else 0)

    /**
     * PackageInstaller fills the status extras into this PendingIntent, so it
     * must stay mutable on Android 12+ (same requirement as the previous
     * in-process installer path).
     */
    private fun installerPendingIntentFlags(): Int =
        PendingIntent.FLAG_UPDATE_CURRENT or
            (if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    companion object {
        private const val CHANNEL_ID = "proremote_updates"
        private const val NOTIFICATION_ID = 4102
        private const val APK_NAME = "ProRemote-latest.apk"
        private const val UPDATE_DIR = "updates"
        private const val BUFFER_SIZE = 64 * 1024
        private const val TIMEOUT_MS = 15_000
        private const val MAX_REDIRECTS = 6
        private const val PROGRESS_INTERVAL_MS = 250L
        private const val ACTION_START = "com.proremote.app.action.START_UPDATE"
        private const val ACTION_CANCEL = "com.proremote.app.action.CANCEL_UPDATE"
        private const val EXTRA_URL = "update_url"
        private const val EXTRA_TARGET = "update_target"
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun start(context: Context, info: UpdateInfo) {
            val target = info.targetKey
            if (!UpdateDownloadState.tryBegin(context, target, info.downloadUrl)) {
                resumeIfNeeded(context)
                return
            }
            launch(context, target, info.downloadUrl)
        }

        /**
         * Called from the launch check. If a download was running before the
         * process died, hand it back to the service instead of showing the
         * Update Available card or starting a second copy.
         */
        fun resumeIfNeeded(context: Context) {
            if (UpdateDownloadState.isDownloading()) return
            val target = UpdateDownloadState.activeTarget(context) ?: return
            val url = UpdateDownloadState.activeUrl(context)
            if (url.isNullOrBlank()) {
                UpdateDownloadState.finish(context)
                return
            }
            if (!UpdateDownloadState.adopt(context, target)) return
            launch(context, target, url)
        }

        private fun launch(context: Context, target: String, url: String) {
            val intent = Intent(context, UpdateDownloadService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_TARGET, target)
                putExtra(EXTRA_URL, url)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }.onFailure {
                UpdateDownloadState.finish(context)
            }
        }
    }
}
