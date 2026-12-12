package com.anthony.teamtalkshield.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ShieldViewModel,
    onBack: () -> Unit,
    onEditBadWords: () -> Unit,
    onOpenDeveloper: () -> Unit,
    onEnterDeveloperKey: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val developer by viewModel.developer.collectAsStateWithLifecycle()
    val update by viewModel.update.collectAsStateWithLifecycle()
    var rateText by remember(settings.messagesPerMinute) {
        mutableStateOf(settings.messagesPerMinute.toString())
    }
    var repeatText by remember(settings.repeatCount) {
        mutableStateOf(settings.repeatCount.toString())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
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
            SectionTitle("Spam detection")
            SwitchRow(
                title = "Detect spam",
                subtitle = "Flags a user who sends many messages or repeats the same text",
                checked = settings.spamEnabled,
                onCheckedChange = { viewModel.setSpamEnabled(it) }
            )
            OutlinedTextField(
                value = rateText,
                onValueChange = { text ->
                    rateText = text.filter { it.isDigit() }
                    rateText.toIntOrNull()?.let { viewModel.setMessagesPerMinute(it) }
                },
                label = { Text("Messages per minute") },
                supportingText = { Text("Default 8") },
                singleLine = true,
                enabled = settings.spamEnabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = repeatText,
                onValueChange = { text ->
                    repeatText = text.filter { it.isDigit() }
                    repeatText.toIntOrNull()?.let { viewModel.setRepeatCount(it) }
                },
                label = { Text("Same text repeated") },
                supportingText = { Text("Count in 60 seconds. Default 3") },
                singleLine = true,
                enabled = settings.spamEnabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("Bad words")
            SwitchRow(
                title = "Detect bad words",
                subtitle = "Flags chat that contains a word from your list",
                checked = settings.badWordsEnabled,
                onCheckedChange = { viewModel.setBadWordsEnabled(it) }
            )
            Text(
                text = "${settings.badWords.size} words in the list",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onEditBadWords,
                modifier = Modifier.fillMaxWidth(),
                enabled = settings.badWordsEnabled
            ) {
                Text("Edit bad word list")
            }

            SectionTitle("Alerts")
            Text(
                "Alerts are off by default. Turn them on for each server in the server settings. " +
                    "Android shows a small ongoing notification while the app watches servers.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SectionTitle("Updates")
            Button(
                onClick = { viewModel.checkForUpdates() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Check for updates")
            }
            update?.let { state ->
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                state.release?.let { release ->
                    Button(
                        onClick = { viewModel.downloadUpdate(release) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Update to ${release.version}")
                    }
                }
            }

            SectionTitle("Developer")
            if (developer.unlocked) {
                Text(
                    "Developer key is unlocked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Button(
                    onClick = onOpenDeveloper,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open developer features")
                }
                OutlinedButton(
                    onClick = { viewModel.lockDeveloper() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Lock again")
                }
            } else {
                Text(
                    "These features stay locked until you enter the developer key.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onEnterDeveloperKey,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Enter developer key")
                }
                LockedFeatureRow("Voice recording")
                LockedFeatureRow("Broadcast on login")
                LockedFeatureRow("Private messages")
                LockedFeatureRow("Advanced auto-kick")
                LockedFeatureRow("Export diagnostic log")
            }

            SectionTitle("About")
            Text(
                "This app is developed by Anthony Cadiente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Button(
                onClick = onOpenAbout,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("About TeamTalk Shield")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LockedFeatureRow(title: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        Text(
            "Requires developer key",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
