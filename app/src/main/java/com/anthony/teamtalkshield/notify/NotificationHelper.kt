package com.anthony.teamtalkshield.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.anthony.teamtalkshield.MainActivity
import com.anthony.teamtalkshield.R
import com.anthony.teamtalkshield.data.ServerEntity

class NotificationHelper(private val context: Context) {

    init {
        createChannels()
    }

    private fun createChannels() {
        val manager = context.getSystemService(NotificationManager::class.java)
        val monitor = NotificationChannel(
            CHANNEL_MONITOR,
            "Monitoring",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shows that TeamTalk Shield is watching your servers" }

        val status = NotificationChannel(
            CHANNEL_STATUS,
            "Server alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "A server goes down or comes back" }

        val activity = NotificationChannel(
            CHANNEL_ACTIVITY,
            "Activity alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "Watched users, keywords, spam and bad words" }

        manager.createNotificationChannels(listOf(monitor, status, activity))
    }

    fun monitorNotification(text: String): Notification =
        NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent())
            .build()

    fun alert(server: ServerEntity, title: String, text: String, statusAlert: Boolean) {
        val channel = if (statusAlert) CHANNEL_STATUS else CHANNEL_ACTIVITY
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_shield)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent(server.id))
            .build()

        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) {
            val id = (server.id * 100).toInt() + (System.currentTimeMillis() % 100).toInt()
            runCatching { manager.notify(id, notification) }
        }
    }

    private fun openAppIntent(serverId: Long = 0): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_SERVER_ID, serverId)
        }
        return PendingIntent.getActivity(
            context,
            serverId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_MONITOR = "monitor"
        const val CHANNEL_STATUS = "server_alerts"
        const val CHANNEL_ACTIVITY = "activity_alerts"
    }
}
