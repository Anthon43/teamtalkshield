package com.anthony.teamtalkshield.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.teamtalkshield.data.ServerEntity
import com.anthony.teamtalkshield.model.LinkState
import com.anthony.teamtalkshield.model.ServerLiveState
import com.anthony.teamtalkshield.ui.theme.statusColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: ShieldViewModel,
    onOpenServer: (Long) -> Unit,
    onAddServer: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val states by viewModel.states.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.checkForUpdatesOnLaunch() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TeamTalk Shield", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Watching for Anthony",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Add server") },
                                onClick = {
                                    menuOpen = false
                                    onAddServer()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                onClick = {
                                    menuOpen = false
                                    onOpenSettings()
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddServer,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Add server") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            recording?.let { live ->
                Text(
                    text = "Recording is on. Server ${live.server}, channel ${live.channel}.",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            SwitchRow(
                title = "Auto-kick on/off",
                subtitle = if (settings.autoKickEnabled) {
                    "Kicking is on for servers with rules"
                } else {
                    "Kicking is off on every server"
                },
                checked = settings.autoKickEnabled,
                onCheckedChange = { viewModel.setAutoKickEnabled(it) }
            )
            if (servers.isEmpty()) {
                EmptyHome(Modifier.weight(1f), onAddServer)
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(0.dp, 12.dp, 0.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedButton(
                            onClick = onAddServer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Add server")
                        }
                    }
                    items(servers, key = { it.id }) { server ->
                        ServerCard(
                            server = server,
                            live = states[server.id],
                            onClick = { onOpenServer(server.id) }
                        )
                    }
                }
            }
        }
    }

    val release = update?.release
    if (update?.showDialog == true && release != null) {
        UpdateDialog(
            message = update?.message.orEmpty(),
            version = release.version,
            onUpdate = { viewModel.downloadUpdate(release) },
            onLater = { viewModel.dismissUpdate() }
        )
    }
}

@Composable
private fun ServerCard(server: ServerEntity, live: ServerLiveState?, onClick: () -> Unit) {
    val status = live?.status ?: LinkState.DISCONNECTED
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = server.label.ifEmpty { server.host },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                StatusDot(status, size = 14)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor(status)
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "${server.host}:${server.tcpPort}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (server.watchChannel) {
                Spacer(Modifier.height(4.dp))
                val channelName = if (live != null && server.watchedChannelId > 0) {
                    live.channelNameOf(server.watchedChannelId)
                } else {
                    "No channel chosen"
                }
                Text(
                    text = "Watched channel: $channelName. ${live?.watchState ?: "Not connected"}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (live != null) {
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${live.onlineCount} online",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (live.adminCount > 0) {
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = "${live.adminCount} admin",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (server.encrypted) {
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = "TLS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (live.status == LinkState.ERROR) {
                    Text(
                        text = live.detail,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyHome(modifier: Modifier = Modifier, onAddServer: () -> Unit) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                "No servers yet",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap Add server and enter the host, ports and your TeamTalk login. " +
                    "The app then shows who is online, joins, leaves and chat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAddServer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add server")
            }
        }
    }
}

@Composable
internal fun UpdateDialog(
    message: String,
    version: String?,
    onUpdate: () -> Unit,
    onLater: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onLater,
        title = { Text("Update available") },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onUpdate) {
                Text(if (version != null) "Update to $version" else "Update")
            }
        },
        dismissButton = {
            TextButton(onClick = onLater) { Text("Later") }
        }
    )
}
