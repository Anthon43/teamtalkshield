package com.anthony.teamtalkshield

import android.app.Application
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.anthony.teamtalkshield.data.AppDatabase
import com.anthony.teamtalkshield.data.DeveloperStore
import com.anthony.teamtalkshield.data.RecordingController
import com.anthony.teamtalkshield.data.SecretStore
import com.anthony.teamtalkshield.data.SettingsStore
import com.anthony.teamtalkshield.monitor.MonitorEngine
import com.anthony.teamtalkshield.notify.NotificationHelper
import com.anthony.teamtalkshield.update.ApkDownloader

class ShieldApp : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Graph.container = container
        registerReceiver(
            object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    val id = intent?.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L) ?: return
                    if (id > 0L) ApkDownloader.openInstallPrompt(this@ShieldApp, id)
                }
            },
            IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
            ContextCompat.RECEIVER_EXPORTED
        )
    }
}

class AppContainer(context: Context) {
    val db: AppDatabase = AppDatabase.get(context)
    val secrets = SecretStore(context)
    val settings = SettingsStore(context)
    val developers = DeveloperStore(context)
    val recorder = RecordingController(context)
    val notifications = NotificationHelper(context)
    val engine = MonitorEngine(context, db, secrets, settings, developers, notifications)
}

/** Small service locator. One instance for the whole process. */
object Graph {
    lateinit var container: AppContainer
}
