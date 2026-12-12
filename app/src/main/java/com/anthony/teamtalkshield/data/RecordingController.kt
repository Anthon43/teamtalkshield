package com.anthony.teamtalkshield.data

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

data class RunningRecording(
    val server: String,
    val channel: String,
    val startedAt: Long
)

data class RecordingFile(
    val path: String,
    val server: String,
    val channel: String,
    val startedAt: Long,
    val lengthMs: Long
) {
    val lengthLabel: String
        get() {
            val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(lengthMs).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return if (minutes > 0) "$minutes minutes $seconds seconds" else "$seconds seconds"
        }

    val dateLabel: String
        get() = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(startedAt))
}

/**
 * Records the sound of the phone microphone into one file per recording.
 *
 * The text (TCP) connection of this app carries no TeamTalk voice stream, so the
 * app cannot pull the audio of a channel from the server. It records what the
 * phone hears while the app is connected.
 */
class RecordingController(private val context: Context) {

    private val _active = MutableStateFlow<RunningRecording?>(null)
    val active: StateFlow<RunningRecording?> = _active.asStateFlow()

    private val _files = MutableStateFlow<List<RecordingFile>>(emptyList())
    val files: StateFlow<List<RecordingFile>> = _files.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var currentFile: File? = null
    private var startedAt: Long = 0L

    private val folder: File
        get() = File(context.filesDir, "recordings").apply { if (!exists()) mkdirs() }

    fun refresh() {
        _files.value = folder.listFiles()
            .orEmpty()
            .mapNotNull { parse(it) }
            .sortedByDescending { it.startedAt }
    }

    fun start(server: String, channel: String): Boolean {
        if (_active.value != null) return true
        val target = File(folder, name(server, channel, System.currentTimeMillis(), 0L))
        val media = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        return runCatching {
            media.setAudioSource(MediaRecorder.AudioSource.MIC)
            media.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            media.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            media.setOutputFile(target.absolutePath)
            media.prepare()
            media.start()
            recorder = media
            currentFile = target
            startedAt = System.currentTimeMillis()
            _active.value = RunningRecording(server, channel, startedAt)
            true
        }.getOrElse { error ->
            Log.e(TAG, "Cannot start recording", error)
            runCatching { media.release() }
            runCatching { target.delete() }
            false
        }
    }

    fun stop() {
        val started = startedAt
        val target = currentFile
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        currentFile = null
        startedAt = 0L
        _active.value = null

        if (target != null) {
            val length = (System.currentTimeMillis() - started).coerceAtLeast(0L)
            val parts = parse(target) ?: run { refresh(); return }
            val renamed = File(folder, name(parts.server, parts.channel, parts.startedAt, length))
            runCatching { target.renameTo(renamed) }
        }
        refresh()
    }

    fun delete(recording: RecordingFile) {
        runCatching { File(recording.path).delete() }
        refresh()
    }

    private fun name(server: String, channel: String, startedAt: Long, lengthMs: Long): String =
        "rec__${startedAt}__${lengthMs}__${safe(server)}__${safe(channel)}.m4a"

    private fun safe(text: String): String =
        text.replace("__", "_").replace("/", "-").replace("\\", "-").take(40).ifBlank { "unknown" }

    private fun parse(file: File): RecordingFile? {
        if (!file.name.endsWith(".m4a")) return null
        val parts = file.nameWithoutExtension.split("__")
        if (parts.size < 5) return null
        val started = parts[1].toLongOrNull() ?: return null
        val length = parts[2].toLongOrNull() ?: 0L
        return RecordingFile(
            path = file.absolutePath,
            server = parts[3],
            channel = parts[4],
            startedAt = started,
            lengthMs = length
        )
    }

    private companion object {
        const val TAG = "RecordingController"
    }
}
