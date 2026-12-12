package com.anthony.teamtalkshield.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthony.teamtalkshield.detect.DeveloperKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperKeyScreen(
    viewModel: ShieldViewModel,
    onBack: () -> Unit,
    onUnlocked: () -> Unit
) {
    var key by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Developer key") },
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
            Text(
                "Some features stay locked until you enter the developer key. " +
                    "The app keeps only a fingerprint of the key, never the key.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = key,
                onValueChange = {
                    key = it
                    message = null
                },
                label = { Text("Developer key") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (viewModel.unlockDeveloper(key)) {
                        message = null
                        key = ""
                        onUnlocked()
                    } else {
                        message = "That key is not correct. Try again."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Unlock")
            }
            message?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Cancel")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperScreen(
    viewModel: ShieldViewModel,
    onBack: () -> Unit,
    onEnterKey: () -> Unit,
    onOpenRecording: () -> Unit
) {
    val developer by viewModel.developer.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val unlocked = developer.unlocked

    var showChangeKey by rememberSaveable { mutableStateOf(false) }
    var currentKey by rememberSaveable { mutableStateOf("") }
    var newKey by rememberSaveable { mutableStateOf("") }
    var repeatKey by rememberSaveable { mutableStateOf("") }
    var keyMessage by remember { mutableStateOf<String?>(null) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Developer") },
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
            SectionTitle("Developer key")
            Text(
                if (unlocked) {
                    "The developer key is unlocked. These features are on this screen."
                } else {
                    "Locked. Enter the developer key to open these features."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!unlocked) {
                Button(onClick = onEnterKey, modifier = Modifier.fillMaxWidth()) {
                    Text("Enter developer key")
                }
            } else {
                OutlinedButton(
                    onClick = {
                        showChangeKey = !showChangeKey
                        keyMessage = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (showChangeKey) "Close key change" else "Change developer key")
                }
                if (showChangeKey) {
                    OutlinedTextField(
                        value = currentKey,
                        onValueChange = { currentKey = it },
                        label = { Text("Current developer key") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newKey,
                        onValueChange = { newKey = it },
                        label = { Text("New developer key") },
                        supportingText = { Text("At least 6 characters") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = repeatKey,
                        onValueChange = { repeatKey = it },
                        label = { Text("Type the new key again") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            keyMessage = when (val result =
                                viewModel.changeDeveloperKey(currentKey, newKey, repeatKey)) {
                                is DeveloperKey.ChangeResult.Ok -> {
                                    currentKey = ""
                                    newKey = ""
                                    repeatKey = ""
                                    "New key saved."
                                }
                                DeveloperKey.ChangeResult.WrongCurrentKey ->
                                    "The current key is not correct."
                                DeveloperKey.ChangeResult.NewKeysDiffer ->
                                    "The two new keys are not the same."
                                DeveloperKey.ChangeResult.NewKeyTooShort ->
                                    "The new key needs at least 6 characters."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save new key")
                    }
                    keyMessage?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.lockDeveloper() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lock again")
                }

                SectionTitle("Voice recording")
                Text(
                    "Recording keeps one file for each recording in the app storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onOpenRecording, modifier = Modifier.fillMaxWidth()) {
                    Text("Open voice recording")
                }

                Text(
                    "Broadcast-on-login and private messages are now set per server, " +
                        "on that server's Edit server screen, so one server's settings " +
                        "never spill onto another server.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SectionTitle("Advanced auto-kick")
                SwitchRow(
                    title = "Also kick admin users",
                    subtitle = "Rules apply to admin accounts too",
                    checked = settings.kickAdmins,
                    onCheckedChange = { viewModel.setKickAdmins(it) }
                )
                SwitchRow(
                    title = "Check the rules again when a nickname changes",
                    subtitle = "A user who renames can be kicked after the wait",
                    checked = settings.kickOnRename,
                    onCheckedChange = { viewModel.setKickOnRename(it) }
                )

                SectionTitle("Diagnostic log")
                Text(
                    "Writes the last 500 log lines to a text file in the app storage.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = {
                        viewModel.exportDiagnosticLog { path -> exportMessage = path }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Export diagnostic log")
                }
                exportMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
