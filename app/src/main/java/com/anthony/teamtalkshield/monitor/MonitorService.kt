package com.anthony.teamtalkshield.monitor

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import com.anthony.teamtalkshield.Graph
import com.anthony.teamtalkshield.model.LinkState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the connections alive when the screen is off and shows one low-priority
 * notification. Android requires this for long network work in the background.
 */
class MonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForeground(NOTIFICATION_ID, Graph.container.notifications.monitorNotification("Watching your servers"))
        scope.launch {
            Graph.container.engine.states.collectLatest { states ->
                val online = states.values.count { it.status == LinkState.CONNECTED }
                val total = states.size
                val text = when {
                    total == 0 -> "No servers yet"
                    online == 1 -> "Online: 1 of $total servers"
                    else -> "Online: $online of $total servers"
                }
                val manager = getSystemService(android.app.NotificationManager::class.java)
                manager.notify(
                    NOTIFICATION_ID,
                    Graph.container.notifications.monitorNotification(text)
                )
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            Graph.container.engine.stopAll()
            stopSelf()
            return START_NOT_STICKY
        }
        Graph.container.engine.startAll()
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.anthony.teamtalkshield.START_MONITOR"
        const val ACTION_STOP = "com.anthony.teamtalkshield.STOP_MONITOR"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, MonitorService::class.java).setAction(ACTION_START)
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, MonitorService::class.java).setAction(ACTION_STOP)
            context.startForegroundService(intent)
        }
    }
}
