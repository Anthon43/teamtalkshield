package com.anthony.teamtalkshield.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log

/**
 * Downloads the new APK with the system download manager and opens the
 * Android install prompt. The app never installs anything by itself.
 */
object ApkDownloader {

    private const val PREFS = "teamtalkshield-update"
    private const val KEY_ID = "download_id"

    fun download(context: Context, release: ReleaseInfo): Boolean = runCatching {
        val request = DownloadManager.Request(Uri.parse(release.downloadUrl))
            .setTitle("TeamTalk Shield ${release.version}")
            .setDescription("Downloading the update")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setMimeType("application/vnd.android.package-archive")
            .setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                "TeamTalkShield-${release.version}.apk"
            )
        val manager = context.getSystemService(DownloadManager::class.java)
        val id = manager.enqueue(request)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_ID, id)
            .apply()
        true
    }.getOrElse { error ->
        Log.e("ApkDownloader", "Cannot start the download", error)
        false
    }

    /** Opens the install prompt when this download finished. Returns true when it did. */
    fun openInstallPrompt(context: Context, downloadId: Long): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getLong(KEY_ID, -1L) != downloadId) return false
        val manager = context.getSystemService(DownloadManager::class.java) ?: return false
        val cursor = manager.query(DownloadManager.Query().setFilterById(downloadId))
        val finished = cursor.use {
            if (!it.moveToFirst()) return false
            it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)) ==
                DownloadManager.STATUS_SUCCESSFUL
        }
        if (!finished) return false
        val uri = manager.getUriForDownloadedFile(downloadId) ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        prefs.edit().remove(KEY_ID).apply()
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
