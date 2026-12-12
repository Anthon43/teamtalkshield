package com.anthony.teamtalkshield.data

import android.content.Context
import com.anthony.teamtalkshield.detect.DeveloperKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class DeveloperState(val unlocked: Boolean = false)

/** Holds the developer key hash and the locked/unlocked state. */
class DeveloperStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "teamtalk-shield-developer",
        Context.MODE_PRIVATE
    )

    private val _state = MutableStateFlow(
        DeveloperState(unlocked = prefs.getBoolean(KEY_UNLOCKED, false))
    )
    val state: StateFlow<DeveloperState> = _state.asStateFlow()

    val storedHash: String
        get() = prefs.getString(KEY_HASH, DeveloperKey.DEFAULT_HASH) ?: DeveloperKey.DEFAULT_HASH

    fun unlock(key: String): Boolean {
        if (!DeveloperKey.isCorrect(key, storedHash)) return false
        prefs.edit().putBoolean(KEY_UNLOCKED, true).apply()
        _state.value = DeveloperState(true)
        return true
    }

    fun lock() {
        prefs.edit().putBoolean(KEY_UNLOCKED, false).apply()
        _state.value = DeveloperState(false)
    }

    fun changeKey(current: String, newKey: String, repeat: String): DeveloperKey.ChangeResult {
        val result = DeveloperKey.change(current, newKey, repeat, storedHash)
        if (result is DeveloperKey.ChangeResult.Ok) {
            prefs.edit().putString(KEY_HASH, result.newHash).apply()
        }
        return result
    }

    private companion object {
        const val KEY_UNLOCKED = "dev_unlocked"
        const val KEY_HASH = "dev_key_hash"
    }
}
