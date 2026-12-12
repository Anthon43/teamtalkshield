package com.anthony.teamtalkshield.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.anthony.teamtalkshield.ShieldApp
import com.anthony.teamtalkshield.data.AppSettings
import com.anthony.teamtalkshield.data.DeveloperState
import com.anthony.teamtalkshield.data.EventEntity
import com.anthony.teamtalkshield.data.RecordingFile
import com.anthony.teamtalkshield.data.RunningRecording
import com.anthony.teamtalkshield.data.ServerEntity
import com.anthony.teamtalkshield.detect.DeveloperKey
import com.anthony.teamtalkshield.model.LinkState
import com.anthony.teamtalkshield.update.ApkDownloader
import com.anthony.teamtalkshield.update.ReleaseInfo
import com.anthony.teamtalkshield.update.UpdateChecker
import com.anthony.teamtalkshield.update.UpdateResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShieldViewModel(private val app: ShieldApp) : ViewModel() {

    private val container = app.container

    val servers: StateFlow<List<ServerEntity>> = container.db.serverDao()
        .observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val states = container.engine.states
    val settings: StateFlow<AppSettings> = container.settings.state
    val developer: StateFlow<DeveloperState> = container.developers.state
    val recording: StateFlow<RunningRecording?> = container.recorder.active
    val recordings: StateFlow<List<RecordingFile>> = container.recorder.files

    /** Words for the update dialog and for the Settings button. */
    data class UpdateUi(
        val message: String,
        val release: ReleaseInfo? = null,
        val showDialog: Boolean = false
    )

    private val _update = kotlinx.coroutines.flow.MutableStateFlow<UpdateUi?>(null)
    val update: StateFlow<UpdateUi?> = _update.asStateFlow()

    private var launchCheckDone = false

    fun server(id: Long): Flow<ServerEntity?> = container.db.serverDao().observeOne(id)

    fun events(serverId: Long, type: String?, query: String): Flow<List<EventEntity>> =
        container.db.eventDao().search(serverId, type, query)

    fun chat(serverId: Long): Flow<List<EventEntity>> =
        container.db.eventDao().observeChat(serverId)

    fun passwordOf(serverId: Long): String = container.secrets.password(serverId)

    fun saveServer(
        server: ServerEntity,
        password: String?,
        adminPassword: String? = null,
        onSaved: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = if (server.id == 0L) {
                container.db.serverDao().insert(server)
            } else {
                container.db.serverDao().update(server)
                server.id
            }
            if (password != null) container.secrets.savePassword(id, password)
            if (adminPassword != null) container.secrets.saveAdminPassword(id, adminPassword)
            if (container.engine.isRunning(id)) container.engine.restart(id)
            onSaved(id)
        }
    }

    fun deleteServer(serverId: Long) {
        viewModelScope.launch {
            container.engine.stop(serverId)
            container.db.eventDao().deleteForServer(serverId)
            container.db.serverDao().deleteById(serverId)
            container.secrets.deletePassword(serverId)
            container.secrets.deleteAdminPassword(serverId)
        }
    }

    fun connect(serverId: Long) = container.engine.start(serverId)

    fun disconnect(serverId: Long) = container.engine.stop(serverId)

    fun setSpamEnabled(enabled: Boolean) = container.settings.setSpamEnabled(enabled)

    fun setMessagesPerMinute(value: Int) = container.settings.setMessagesPerMinute(value)

    fun setRepeatCount(value: Int) = container.settings.setRepeatCount(value)

    fun setBadWordsEnabled(enabled: Boolean) = container.settings.setBadWordsEnabled(enabled)

    fun setAutoKickEnabled(enabled: Boolean) = container.settings.setAutoKickEnabled(enabled)

    fun adminPasswordOf(serverId: Long): String = container.secrets.adminPassword(serverId)

    fun setBadWordText(text: String) = container.settings.setBadWordText(text)

    fun resetBadWords() = container.settings.resetBadWordText()

    fun defaultBadWords(): String = container.settings.defaultBadWordText

    // Developer key

    fun unlockDeveloper(key: String): Boolean = container.developers.unlock(key)

    fun lockDeveloper() = container.developers.lock()

    fun changeDeveloperKey(current: String, newKey: String, repeat: String): DeveloperKey.ChangeResult =
        container.developers.changeKey(current, newKey, repeat)

    fun isDeveloperUnlocked(): Boolean = container.developers.state.value.unlocked

    // Developer settings
    // Broadcast-on-login and private-message settings moved onto each server
    // (ServerEntity, edited in ServerEditScreen) - they are no longer app-wide.

    fun setKickAdmins(enabled: Boolean) = container.settings.setKickAdmins(enabled)

    fun setKickOnRename(enabled: Boolean) = container.settings.setKickOnRename(enabled)

    // Updates

    fun checkForUpdatesOnLaunch() {
        if (launchCheckDone) return
        launchCheckDone = true
        checkForUpdates(showWhenNewest = false)
    }

    fun dismissUpdate() {
        _update.value = _update.value?.copy(showDialog = false)
    }

    fun checkForUpdates(showWhenNewest: Boolean = true) {
        viewModelScope.launch {
            _update.value = UpdateUi("Checking for updates. Please wait.")
            val installed = versionName()
            val result = UpdateChecker(installedVersion = installed).check()
            _update.value = when (result) {
                is UpdateResult.Newer -> UpdateUi(
                    message = "Version ${result.release.version} is ready. " +
                        "You have $installed. Size ${sizeLabel(result.release.sizeBytes)}.",
                    release = result.release,
                    showDialog = true
                )
                is UpdateResult.UpToDate -> UpdateUi(
                    message = if (showWhenNewest) {
                        "You have the newest version."
                    } else {
                        "You have the newest version. $installed."
                    }
                )
                UpdateResult.NoInternet -> UpdateUi(
                    message = "There is no internet. The app did not check for an update."
                )
                is UpdateResult.Failed -> UpdateUi(
                    message = "The update check failed: ${result.message}"
                )
            }
        }
    }

    fun downloadUpdate(release: ReleaseInfo): String {
        _update.value = _update.value?.copy(showDialog = false)
        val started = ApkDownloader.download(app, release)
        val message = if (started) {
            "Downloading version ${release.version}. Android asks you to install it when the file is ready."
        } else {
            "The download did not start."
        }
        _update.value = _update.value?.copy(message = message)
        return message
    }

    private fun versionName(): String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull() ?: "1.0.13"

    private fun sizeLabel(bytes: Long): String =
        if (bytes <= 0L) "unknown" else "${bytes / (1024 * 1024)} MB"

    // Recording

    fun refreshRecordings() = container.recorder.refresh()

    fun deleteRecording(file: RecordingFile) = container.recorder.delete(file)

    /** Starts recording for the first connected server, or returns a message. */
    fun startRecording(): String? {
        val live = states.value.values.firstOrNull { it.status == LinkState.CONNECTED }
            ?: return "Connect a server first."
        val server = servers.value.firstOrNull { it.id == live.serverId }
        val self = live.users.firstOrNull { it.userId == live.selfUserId }
        val channel = self?.let { live.channelNameOf(it.channelId) } ?: "No channel"
        val label = server?.label ?: server?.host ?: "Server"
        return if (container.recorder.start(label, channel)) null else "The phone did not start the recording."
    }

    fun stopRecording() = container.recorder.stop()

    /** Writes the recent log lines to a text file and returns the path. */
    fun exportDiagnosticLog(onDone: (String) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val events = container.db.eventDao().recentForExport()
                val folder = File(app.filesDir, "exports").apply { mkdirs() }
                val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
                val file = File(folder, "diagnostic-log-$stamp.txt")
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                file.writeText(
                    buildString {
                        appendLine("TeamTalk Shield diagnostic log")
                        appendLine("Lines: ${events.size}")
                        appendLine()
                        for (event in events) {
                            appendLine(
                                "${time.format(Date(event.timestamp))} | server ${event.serverId} | " +
                                    "${event.type} | ${event.nickname} | ${event.channelName} | ${event.text}"
                            )
                        }
                    }
                )
                file.absolutePath
            }
            val path = result.getOrElse { "Export failed: ${it.message ?: "unknown error"}" }
            if (result.isSuccess) {
                container.db.eventDao().insert(
                    EventEntity(
                        serverId = 0,
                        type = com.anthony.teamtalkshield.data.EventType.DIAGNOSTIC.name,
                        text = "Diagnostic log written to $path"
                    )
                )
            }
            onDone(path)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ShieldViewModel(this[APPLICATION_KEY] as ShieldApp)
            }
        }
    }
}
