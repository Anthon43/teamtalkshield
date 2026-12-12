package com.anthony.teamtalkshield.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.teamtalkshield.data.EventEntity
import com.anthony.teamtalkshield.data.EventType
import com.anthony.teamtalkshield.model.LinkState
import com.anthony.teamtalkshield.model.ServerLiveState
import com.anthony.teamtalkshield.ui.theme.ShieldOrange
import com.anthony.teamtalkshield.ui.theme.statusColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerDetailScreen(
    viewModel: ShieldViewModel,
    serverId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val server by viewModel.server(serverId).collectAsStateWithLifecycle(initialValue = null)
    val states by viewModel.states.collectAsStateWithLifecycle()
    val live = states[serverId]
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf("Users", "Chat", "Log")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            server?.label ?: "Server",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = server?.let { "${it.host}:${it.tcpPort}" } ?: "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(serverId) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit server")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            StatusBanner(
                live = live,
                onConnect = { viewModel.connect(serverId) },
                onDisconnect = { viewModel.disconnect(serverId) }
            )
            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                titles.forEachIndexed { index, title ->
                    Tab(
                        selected = tab == index,
                        onClick = { tab = index },
                        text = { Text(title) }
                    )
                }
            }
            when (tab) {
                0 -> UsersTab(live)
                1 -> ChatTab(viewModel, serverId)
                else -> LogTab(viewModel, serverId)
            }
        }
    }
}

@Composable
private fun StatusBanner(
    live: ServerLiveState?,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val status = live?.status ?: LinkState.DISCONNECTED
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusDot(status, size = 14)
                Spacer(Modifier.size(10.dp))
                Text(
                    text = status.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = statusColor(status)
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "${live?.onlineCount ?: 0} online",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = live?.detail ?: "Not connected",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            if (status == LinkState.CONNECTED || status == LinkState.CONNECTING) {
                OutlinedButton(onClick = onDisconnect) { Text("Disconnect from server") }
            } else {
                Button(onClick = onConnect) { Text("Connect to server") }
            }
        }
    }
}

@Composable
private fun UsersTab(live: ServerLiveState?) {
    val users = live?.users.orEmpty()
    if (users.isEmpty()) {
        EmptyTab(
            title = "No users",
            text = "Connect to the server to see who is online."
        )
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(users, key = { it.userId }) { user ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = user.nickname,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (user.isAdmin) {
                    FlagChip("ADMIN", MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.size(8.dp))
                }
                Text(
                    text = live?.channelNameOf(user.channelId).orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        }
    }
}

@Composable
private fun ChatTab(viewModel: ShieldViewModel, serverId: Long) {
    val chatFlow = remember(serverId) { viewModel.chat(serverId) }
    val chat by chatFlow.collectAsStateWithLifecycle(initialValue = emptyList<EventEntity>())
    val messages = chat.reversed()

    if (messages.isEmpty()) {
        EmptyTab(
            title = "No chat yet",
            text = "Channel chat and private messages to the account show here. " +
                "Spam and bad words are marked in orange."
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(messages, key = { it.id }) { message ->
            ChatBubble(message)
        }
    }
}

@Composable
private fun ChatBubble(message: EventEntity) {
    val flagged = message.flagList.isNotEmpty()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (flagged) {
                ShieldOrange.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = message.nickname.ifEmpty { "Unknown" },
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = message.channelName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatTime(message.timestamp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
            if (flagged) {
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (message.flagList.contains("SPAM")) FlagChip("SPAM")
                    if (message.flagList.contains("BAD_WORD")) FlagChip("BAD WORD")
                }
            }
        }
    }
}

@Composable
private fun LogTab(viewModel: ShieldViewModel, serverId: Long) {
    var selectedType by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }

    val eventsFlow = remember(serverId, selectedType, query) {
        viewModel.events(serverId, selectedType, query)
    }
    val events by eventsFlow.collectAsStateWithLifecycle(initialValue = emptyList<EventEntity>())

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            label = { Text("Search the log") },
            placeholder = { Text("Word or nickname") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true
        )

        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedType == null,
                    onClick = { selectedType = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
            items(EventType.entries) { type ->
                FilterChip(
                    selected = selectedType == type.name,
                    onClick = {
                        selectedType = if (selectedType == type.name) null else type.name
                    },
                    label = { Text(type.filterLabel) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (type == EventType.SPAM || type == EventType.BAD_WORD) {
                            ShieldOrange.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    )
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        if (events.isEmpty()) {
            EmptyTab(title = "No events", text = "Events show here and stay after a restart.")
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(events, key = { it.id }) { event ->
                    EventRow(event)
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun EmptyTab(title: String, text: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
