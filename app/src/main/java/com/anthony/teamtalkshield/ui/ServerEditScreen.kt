package com.anthony.teamtalkshield.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.teamtalkshield.data.ServerEntity
import com.anthony.teamtalkshield.detect.BroadcastTarget

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerEditScreen(
    viewModel: ShieldViewModel,
    serverId: Long,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val editing = serverId > 0L
    val existing by viewModel.server(serverId).collectAsStateWithLifecycle(initialValue = null)

    var loaded by rememberSaveable(serverId) { mutableStateOf(false) }
    var label by rememberSaveable(serverId) { mutableStateOf("") }
    var host by rememberSaveable(serverId) { mutableStateOf("") }
    var tcpPort by rememberSaveable(serverId) { mutableStateOf("10333") }
    var udpPort by rememberSaveable(serverId) { mutableStateOf("10333") }
    var nickname by rememberSaveable(serverId) { mutableStateOf("") }
    var username by rememberSaveable(serverId) { mutableStateOf("") }
    var password by rememberSaveable(serverId) { mutableStateOf("") }
    var passwordTouched by rememberSaveable(serverId) { mutableStateOf(false) }
    var encrypted by rememberSaveable(serverId) { mutableStateOf(false) }
    var autoConnect by rememberSaveable(serverId) { mutableStateOf(true) }
    var alertServerDown by rememberSaveable(serverId) { mutableStateOf(false) }
    var alertUserLogin by rememberSaveable(serverId) { mutableStateOf(false) }
    var alertKeyword by rememberSaveable(serverId) { mutableStateOf(false) }
    var alertSpam by rememberSaveable(serverId) { mutableStateOf(false) }
    var alertBadWord by rememberSaveable(serverId) { mutableStateOf(false) }
    var watchedUsers by rememberSaveable(serverId) { mutableStateOf("") }
    var keywords by rememberSaveable(serverId) { mutableStateOf("") }
    var adminUsername by rememberSaveable(serverId) { mutableStateOf("") }
    var adminPassword by rememberSaveable(serverId) { mutableStateOf("") }
    var adminPasswordTouched by rememberSaveable(serverId) { mutableStateOf(false) }
    var useAdminLogin by rememberSaveable(serverId) { mutableStateOf(false) }
    var kickEmptyName by rememberSaveable(serverId) { mutableStateOf(false) }
    var kickNameWords by rememberSaveable(serverId) { mutableStateOf("") }
    var kickExactNames by rememberSaveable(serverId) { mutableStateOf("") }
    var kickDoNotTouch by rememberSaveable(serverId) { mutableStateOf("") }
    var kickWaitSeconds by rememberSaveable(serverId) { mutableStateOf(5) }
    var kickOncePerUser by rememberSaveable(serverId) { mutableStateOf(true) }
    var watchChannel by rememberSaveable(serverId) { mutableStateOf(false) }
    var watchedChannelId by rememberSaveable(serverId) { mutableStateOf(0) }
    var broadcastOnLogin by rememberSaveable(serverId) { mutableStateOf(false) }
    var broadcastMessage by rememberSaveable(serverId) { mutableStateOf("") }
    var broadcastTarget by rememberSaveable(serverId) { mutableStateOf("SERVER") }
    var pmOnLogin by rememberSaveable(serverId) { mutableStateOf(false) }
    var pmLoginText by rememberSaveable(serverId) { mutableStateOf("") }
    var pmOnJoin by rememberSaveable(serverId) { mutableStateOf(false) }
    var pmJoinText by rememberSaveable(serverId) { mutableStateOf("") }
    var pmDoNotMessage by rememberSaveable(serverId) { mutableStateOf("") }
    var pmOncePerUser by rememberSaveable(serverId) { mutableStateOf(true) }
    var channelMenuOpen by remember { mutableStateOf(false) }
    val allStates by viewModel.states.collectAsStateWithLifecycle()
    val liveChannels = allStates[serverId]?.channelNames.orEmpty()

    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(existing, editing) {
        if (!loaded && (existing != null || !editing)) {
            existing?.let { s ->
                label = s.label
                host = s.host
                tcpPort = s.tcpPort.toString()
                udpPort = s.udpPort.toString()
                nickname = s.nickname
                username = s.username
                encrypted = s.encrypted
                autoConnect = s.autoConnect
                alertServerDown = s.alertServerDown
                alertUserLogin = s.alertUserLogin
                alertKeyword = s.alertKeyword
                alertSpam = s.alertSpam
                alertBadWord = s.alertBadWord
                watchedUsers = s.watchedUsers
                keywords = s.keywords
                adminUsername = s.adminUsername
                useAdminLogin = s.useAdminLogin
                kickEmptyName = s.kickEmptyName
                kickNameWords = s.kickNameWords
                kickExactNames = s.kickExactNames
                kickDoNotTouch = s.kickDoNotTouch
                kickWaitSeconds = s.kickWaitSeconds
                kickOncePerUser = s.kickOncePerUser
                watchChannel = s.watchChannel
                watchedChannelId = s.watchedChannelId
                broadcastOnLogin = s.broadcastOnLogin
                broadcastMessage = s.broadcastMessage
                broadcastTarget = s.broadcastTarget
                pmOnLogin = s.pmOnLogin
                pmLoginText = s.pmLoginText
                pmOnJoin = s.pmOnJoin
                pmJoinText = s.pmJoinText
                pmDoNotMessage = s.pmDoNotMessage
                pmOncePerUser = s.pmOncePerUser
            }
            loaded = true
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (editing) "Edit server" else "Add server") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Server")
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Name (for example My home server)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host or IP address") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = tcpPort,
                    onValueChange = { tcpPort = it.filter { c -> c.isDigit() } },
                    label = { Text("TCP port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = udpPort,
                    onValueChange = { udpPort = it.filter { c -> c.isDigit() } },
                    label = { Text("UDP port") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "UDP is saved for reference. v1 uses the TCP port only.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = "Encrypted server (TLS)",
                subtitle = "Turn on for TeamTalk Professional servers that require SSL",
                checked = encrypted,
                onCheckedChange = { encrypted = it }
            )

            SectionTitle("Login")
            OutlinedTextField(
                value = nickname,
                onValueChange = { nickname = it },
                label = { Text("Nickname") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it },
                label = { Text("Username (leave empty for guest)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    passwordTouched = true
                },
                label = { Text("Password") },
                supportingText = {
                    Text(
                        if (editing && !passwordTouched) {
                            "The saved password is kept. Type here only to change it."
                        } else {
                            "Stored encrypted with the Android Keystore."
                        }
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow(
                title = "Connect at app start",
                subtitle = "Watch this server while the app runs",
                checked = autoConnect,
                onCheckedChange = { autoConnect = it }
            )

            SectionTitle("Watched channel")
            SwitchRow(
                title = "Watch a channel",
                subtitle = "Join one channel and stay in it quietly",
                checked = watchChannel,
                onCheckedChange = { watchChannel = it }
            )
            Text(
                "The app can only see the channel it is in. Other channels are not " +
                    "sent to it. The microphone stays off.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box {
                OutlinedButton(
                    onClick = { channelMenuOpen = true },
                    enabled = watchChannel,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Channel to watch: " +
                            (liveChannels[watchedChannelId]
                                ?: if (watchedChannelId > 0) "Channel $watchedChannelId" else "none chosen")
                    )
                }
                DropdownMenu(
                    expanded = channelMenuOpen,
                    onDismissRequest = { channelMenuOpen = false }
                ) {
                    liveChannels.entries.sortedBy { it.key }.forEach { entry ->
                        DropdownMenuItem(
                            text = { Text(entry.value) },
                            onClick = {
                                watchedChannelId = entry.key
                                channelMenuOpen = false
                            }
                        )
                    }
                }
            }
            if (liveChannels.isEmpty()) {
                Text(
                    "Connect this server to load its channel list.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            SectionTitle("Admin login")
            Text(
                "The app can kick unwanted logins, but only when it logs in with an " +
                    "admin account. These details are stored like the other fields, and " +
                    "the admin password uses the Android Keystore.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = "Use admin login",
                subtitle = "Log in and kick with this admin account",
                checked = useAdminLogin,
                onCheckedChange = { useAdminLogin = it }
            )
            OutlinedTextField(
                value = adminUsername,
                onValueChange = { adminUsername = it },
                label = { Text("Admin username") },
                singleLine = true,
                enabled = useAdminLogin,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = adminPassword,
                onValueChange = {
                    adminPassword = it
                    adminPasswordTouched = true
                },
                label = { Text("Admin password") },
                supportingText = {
                    Text(
                        if (editing && !adminPasswordTouched) {
                            "The saved admin password is kept. Type here only to change it."
                        } else {
                            "Stored encrypted with the Android Keystore."
                        }
                    )
                },
                singleLine = true,
                enabled = useAdminLogin,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            if (!useAdminLogin || adminUsername.isBlank()) {
                Text(
                    "Auto-kick stays off for this server until you turn on the admin " +
                        "login and enter the admin username and password.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            SectionTitle("Auto-kick rules")
            Text(
                "The app checks the nickname a few seconds after a user logs in, then " +
                    "kicks. The Do not touch list is checked before every other rule.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = "No name or nickname",
                subtitle = "Kick a user that logs in with an empty nickname",
                checked = kickEmptyName,
                onCheckedChange = { kickEmptyName = it }
            )
            OutlinedTextField(
                value = kickNameWords,
                onValueChange = { kickNameWords = it },
                label = { Text("Name contains a word (comma separated)") },
                supportingText = { Text("Upper and lower case do not matter") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = kickExactNames,
                onValueChange = { kickExactNames = it },
                label = { Text("Name is exactly (comma separated)") },
                supportingText = { Text("Full nicknames to kick") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = kickDoNotTouch,
                onValueChange = { kickDoNotTouch = it },
                label = { Text("Do not touch (comma separated)") },
                supportingText = { Text("These nicknames are never kicked") },
                modifier = Modifier.fillMaxWidth()
            )
            NumberStepper(
                label = "Wait before kick, seconds",
                value = kickWaitSeconds,
                onChange = { kickWaitSeconds = it },
                range = 0..300
            )
            SwitchRow(
                title = "Kick only once per user",
                subtitle = "Do not kick the same nickname again in this session",
                checked = kickOncePerUser,
                onCheckedChange = { kickOncePerUser = it }
            )

            SectionTitle("Alerts")
            Text(
                "All alerts are off by default. They use Android notifications.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            SwitchRow(
                title = "Server goes down or comes back",
                checked = alertServerDown,
                onCheckedChange = { alertServerDown = it }
            )
            SwitchRow(
                title = "Watched user logs in or out",
                checked = alertUserLogin,
                onCheckedChange = { alertUserLogin = it }
            )
            OutlinedTextField(
                value = watchedUsers,
                onValueChange = { watchedUsers = it },
                label = { Text("Watched users (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow(
                title = "Keyword in chat",
                checked = alertKeyword,
                onCheckedChange = { alertKeyword = it }
            )
            OutlinedTextField(
                value = keywords,
                onValueChange = { keywords = it },
                label = { Text("Keywords (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )
            SwitchRow(
                title = "Spam detected",
                checked = alertSpam,
                onCheckedChange = { alertSpam = it }
            )
            SwitchRow(
                title = "Bad word detected",
                checked = alertBadWord,
                onCheckedChange = { alertBadWord = it }
            )

            if (viewModel.isDeveloperUnlocked()) {
                SectionTitle("Broadcast on login")
                Text(
                    "These settings apply to this server only. Another server you " +
                        "monitor keeps its own switch and message.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SwitchRow(
                    title = "Broadcast on login",
                    subtitle = "Send one message on this server when a user logs in",
                    checked = broadcastOnLogin,
                    onCheckedChange = { broadcastOnLogin = it }
                )
                OutlinedTextField(
                    value = broadcastMessage,
                    onValueChange = { broadcastMessage = it },
                    label = { Text("Broadcast message") },
                    supportingText = { Text("Use {nickname}, {username}, {server}, {time}") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Send to",
                    style = MaterialTheme.typography.bodyLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val target = BroadcastTarget.from(broadcastTarget)
                    BroadcastTarget.entries.forEach { option ->
                        FilterChip(
                            selected = target == option,
                            onClick = { broadcastTarget = option.name },
                            label = { Text(option.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
                if (BroadcastTarget.from(broadcastTarget) == BroadcastTarget.CHANNEL) {
                    Text(
                        "A user who has just logged in may not have joined a channel " +
                            "yet. When that happens the app sends a whole-server " +
                            "broadcast instead, just for that one message.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SectionTitle("Private messages")
                Text(
                    "Also per server, like the broadcast above.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SwitchRow(
                    title = "Send a private message when a user logs in",
                    checked = pmOnLogin,
                    onCheckedChange = { pmOnLogin = it }
                )
                OutlinedTextField(
                    value = pmLoginText,
                    onValueChange = { pmLoginText = it },
                    label = { Text("Login message") },
                    supportingText = { Text("Use {nickname}, {username}, {server}, {time}") },
                    modifier = Modifier.fillMaxWidth()
                )
                SwitchRow(
                    title = "Send a private message when a user joins a channel",
                    checked = pmOnJoin,
                    onCheckedChange = { pmOnJoin = it }
                )
                OutlinedTextField(
                    value = pmJoinText,
                    onValueChange = { pmJoinText = it },
                    label = { Text("Channel join message") },
                    supportingText = { Text("Use {nickname}, {username}, {server}, {time}") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pmDoNotMessage,
                    onValueChange = { pmDoNotMessage = it },
                    label = { Text("Do not message (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                SwitchRow(
                    title = "Send only once per user per session",
                    checked = pmOncePerUser,
                    onCheckedChange = { pmOncePerUser = it }
                )
            }

            error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(8.dp))
            val saveAction = {
                    val tcp = tcpPort.toIntOrNull()
                    val udp = udpPort.toIntOrNull()
                    error = when {
                        host.isBlank() -> "Enter the host or IP address."
                        nickname.isBlank() -> "Enter a nickname."
                        tcp == null || tcp !in 1..65535 -> "TCP port must be 1 to 65535."
                        udp == null || udp !in 1..65535 -> "UDP port must be 1 to 65535."
                        else -> null
                    }
                    if (error == null) {
                        val entity = (existing ?: ServerEntity(
                            label = label,
                            host = host,
                            nickname = nickname
                        )).copy(
                            id = if (editing) serverId else 0L,
                            label = label.ifBlank { host },
                            host = host.trim(),
                            tcpPort = tcp ?: 10333,
                            udpPort = udp ?: 10333,
                            nickname = nickname.trim(),
                            username = username.trim(),
                            encrypted = encrypted,
                            autoConnect = autoConnect,
                            alertServerDown = alertServerDown,
                            alertUserLogin = alertUserLogin,
                            alertKeyword = alertKeyword,
                            alertSpam = alertSpam,
                            alertBadWord = alertBadWord,
                            watchedUsers = watchedUsers.trim(),
                            keywords = keywords.trim(),
                            adminUsername = adminUsername.trim(),
                            useAdminLogin = useAdminLogin,
                            kickEmptyName = kickEmptyName,
                            kickNameWords = kickNameWords.trim(),
                            kickExactNames = kickExactNames.trim(),
                            kickDoNotTouch = kickDoNotTouch.trim(),
                            kickWaitSeconds = kickWaitSeconds,
                            kickOncePerUser = kickOncePerUser,
                            watchChannel = watchChannel,
                            watchedChannelId = watchedChannelId,
                            broadcastOnLogin = broadcastOnLogin,
                            broadcastMessage = broadcastMessage.trim(),
                            broadcastTarget = broadcastTarget,
                            pmOnLogin = pmOnLogin,
                            pmLoginText = pmLoginText.trim(),
                            pmOnJoin = pmOnJoin,
                            pmJoinText = pmJoinText.trim(),
                            pmDoNotMessage = pmDoNotMessage.trim(),
                            pmOncePerUser = pmOncePerUser
                        )
                        viewModel.saveServer(
                            server = entity,
                            password = if (passwordTouched) password else null,
                            adminPassword = if (adminPasswordTouched) adminPassword else null,
                            onSaved = { onSaved() }
                        )
                    }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = saveAction,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save")
                }
                OutlinedButton(
                    onClick = onBack,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
            }

            if (editing) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Delete server", color = MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this server?") },
            text = { Text("The saved server and its local event log are removed.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.deleteServer(serverId)
                    onSaved()
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Composable
internal fun NumberStepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    range: IntRange
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "$value seconds",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(
            onClick = { onChange((value - 1).coerceIn(range)) },
            enabled = value > range.first
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Less, $label")
        }
        IconButton(
            onClick = { onChange((value + 1).coerceIn(range)) },
            enabled = value < range.last
        ) {
            Icon(Icons.Filled.Add, contentDescription = "More, $label")
        }
    }
}

@Composable
internal fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch
            )
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
