package com.proremote.app.updater

import android.content.Context
import android.content.SharedPreferences

/**
 * Process-wide download lock plus the durable "in progress" marker.
 *
 * The service and the launch checker live in the same process, so the
 * in-memory flag stops duplicate taps instantly. SharedPreferences keeps the
 * marker across a process restart (app swiped away / reopened) so the launch
 * card is not offered again while the same update is still being handled.
 */
object UpdateDownloadState {

    private const val PREFS_NAME = "update_download_state"
    private const val KEY_TARGET = "in_progress_update_sha"
    private const val KEY_URL = "in_progress_update_url"

    private val lock = Any()

    @Volatile
    private var downloading = false

    @Volatile
    private var target: String? = null

    fun isDownloading(): Boolean = downloading

    fun hasActive(context: Context): Boolean =
        downloading || !prefs(context).getString(KEY_TARGET, null).isNullOrBlank()

    fun activeTarget(context: Context): String? =
        target ?: prefs(context).getString(KEY_TARGET, null)?.takeIf { it.isNotBlank() }

    fun activeUrl(context: Context): String? =
        prefs(context).getString(KEY_URL, null)?.takeIf { it.isNotBlank() }

    /**
     * Claims the singleton download slot. Returns false when another download
     * already owns it, or when a persisted marker must be resumed first.
     */
    fun tryBegin(context: Context, targetKey: String, url: String): Boolean =
        synchronized(lock) {
            if (downloading) return false
            downloading = true
            target = targetKey
            prefs(context).edit()
                .putString(KEY_TARGET, targetKey)
                .putString(KEY_URL, url)
                .commit()
            true
        }

    /**
     * Takes ownership after a process restart, reusing the persisted target and
     * URL. Returns false when a download is already active in this process.
     */
    fun adopt(context: Context, targetKey: String): Boolean =
        synchronized(lock) {
            if (downloading) return false
            downloading = true
            target = targetKey
            true
        }

    fun finish(context: Context) {
        synchronized(lock) {
            downloading = false
            target = null
            prefs(context).edit()
                .remove(KEY_TARGET)
                .remove(KEY_URL)
                .commit()
        }
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
