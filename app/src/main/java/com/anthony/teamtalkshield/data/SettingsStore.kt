package com.anthony.teamtalkshield.data

import android.content.Context
import com.anthony.teamtalkshield.detect.BadWordFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val spamEnabled: Boolean = true,
    val messagesPerMinute: Int = 8,
    val repeatCount: Int = 3,
    val badWordsEnabled: Boolean = true,
    val badWordText: String = "",
    val autoKickEnabled: Boolean = true,
    val kickAdmins: Boolean = false,
    val kickOnRename: Boolean = false
) {
    val badWords: List<String>
        get() = BadWordFilter.parseList(badWordText)
}

/** Non-secret settings. The bad word list is plain text and fully editable. */
class SettingsStore(context: Context) {

    private val appContext = context.applicationContext

    private val prefs = appContext.getSharedPreferences(
        "teamtalk-shield-settings",
        Context.MODE_PRIVATE
    )

    private val defaultBadWords: String = runCatching {
        appContext.assets.open("badwords.txt").bufferedReader().use { it.readText() }
    }.getOrElse { "idiot\nstupid\nmoron\njerk\n" }

    private val _state = MutableStateFlow(loadSettings())
    val state: StateFlow<AppSettings> = _state.asStateFlow()

    fun setSpamEnabled(enabled: Boolean) = write { it.copy(spamEnabled = enabled) }

    fun setMessagesPerMinute(value: Int) =
        write { it.copy(messagesPerMinute = value.coerceIn(1, 200)) }

    fun setRepeatCount(value: Int) =
        write { it.copy(repeatCount = value.coerceIn(2, 50)) }

    fun setBadWordsEnabled(enabled: Boolean) = write { it.copy(badWordsEnabled = enabled) }

    fun setBadWordText(text: String) = write { it.copy(badWordText = text) }

    fun setAutoKickEnabled(enabled: Boolean) = write { it.copy(autoKickEnabled = enabled) }

    fun setKickAdmins(enabled: Boolean) = write { it.copy(kickAdmins = enabled) }

    fun setKickOnRename(enabled: Boolean) = write { it.copy(kickOnRename = enabled) }

    fun resetBadWordText() = write { it.copy(badWordText = defaultBadWords) }

    val defaultBadWordText: String get() = defaultBadWords

    private fun loadSettings(): AppSettings {
        val text = prefs.getString(KEY_BAD_WORDS, defaultBadWords) ?: defaultBadWords
        return AppSettings(
            spamEnabled = prefs.getBoolean(KEY_SPAM_ENABLED, true),
            messagesPerMinute = prefs.getInt(KEY_MESSAGES_PER_MINUTE, 8),
            repeatCount = prefs.getInt(KEY_REPEAT_COUNT, 3),
            badWordsEnabled = prefs.getBoolean(KEY_BAD_WORDS_ENABLED, true),
            badWordText = text,
            autoKickEnabled = prefs.getBoolean(KEY_AUTO_KICK_ENABLED, true),
            kickAdmins = prefs.getBoolean(KEY_KICK_ADMINS, false),
            kickOnRename = prefs.getBoolean(KEY_KICK_ON_RENAME, false)
        )
    }

    private fun write(update: (AppSettings) -> AppSettings) {
        val next = update(_state.value)
        prefs.edit()
            .putBoolean(KEY_SPAM_ENABLED, next.spamEnabled)
            .putInt(KEY_MESSAGES_PER_MINUTE, next.messagesPerMinute)
            .putInt(KEY_REPEAT_COUNT, next.repeatCount)
            .putBoolean(KEY_BAD_WORDS_ENABLED, next.badWordsEnabled)
            .putString(KEY_BAD_WORDS, next.badWordText)
            .putBoolean(KEY_AUTO_KICK_ENABLED, next.autoKickEnabled)
            .putBoolean(KEY_KICK_ADMINS, next.kickAdmins)
            .putBoolean(KEY_KICK_ON_RENAME, next.kickOnRename)
            .apply()
        _state.value = next
    }

    private companion object {
        const val KEY_SPAM_ENABLED = "spam_enabled"
        const val KEY_MESSAGES_PER_MINUTE = "spam_messages_per_minute"
        const val KEY_REPEAT_COUNT = "spam_repeat_count"
        const val KEY_BAD_WORDS_ENABLED = "bad_words_enabled"
        const val KEY_BAD_WORDS = "bad_words"
        const val KEY_AUTO_KICK_ENABLED = "auto_kick_enabled"
        const val KEY_KICK_ADMINS = "kick_admins"
        const val KEY_KICK_ON_RENAME = "kick_on_rename"
    }
}
