package com.anthony.teamtalkshield.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores TeamTalk passwords, encrypted with a key from the Android Keystore.
 * Passwords are never written to the Room database and never logged.
 */
class SecretStore(context: Context) {

    private val appContext = context.applicationContext
    private val memoryFallback = HashMap<Long, String>()
    private val memoryAdminFallback = HashMap<Long, String>()

    private val prefs: SharedPreferences? by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                "teamtalk-shield-secrets",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.onFailure {
            Log.e(TAG, "Encrypted storage is not available; passwords stay in memory only")
        }.getOrNull()
    }

    fun savePassword(serverId: Long, password: String) {
        val store = prefs
        if (store == null) {
            memoryFallback[serverId] = password
            return
        }
        runCatching { store.edit().putString(key(serverId), password).apply() }
            .onFailure {
                Log.e(TAG, "Could not write password; keeping it in memory only")
                memoryFallback[serverId] = password
            }
    }

    fun password(serverId: Long): String {
        val store = prefs ?: return memoryFallback[serverId].orEmpty()
        return runCatching { store.getString(key(serverId), "") ?: "" }
            .getOrElse { memoryFallback[serverId].orEmpty() }
    }

    fun deletePassword(serverId: Long) {
        memoryFallback.remove(serverId)
        val store = prefs ?: return
        runCatching { store.edit().remove(key(serverId)).apply() }
    }

    fun saveAdminPassword(serverId: Long, password: String) {
        val store = prefs
        if (store == null) {
            memoryAdminFallback[serverId] = password
            return
        }
        runCatching { store.edit().putString(adminKey(serverId), password).apply() }
            .onFailure {
                Log.e(TAG, "Could not write admin password; keeping it in memory only")
                memoryAdminFallback[serverId] = password
            }
    }

    fun adminPassword(serverId: Long): String {
        val store = prefs ?: return memoryAdminFallback[serverId].orEmpty()
        return runCatching { store.getString(adminKey(serverId), "") ?: "" }
            .getOrElse { memoryAdminFallback[serverId].orEmpty() }
    }

    fun deleteAdminPassword(serverId: Long) {
        memoryAdminFallback.remove(serverId)
        val store = prefs ?: return
        runCatching { store.edit().remove(adminKey(serverId)).apply() }
    }

    private fun key(serverId: Long) = "server_password_$serverId"

    private fun adminKey(serverId: Long) = "server_admin_password_$serverId"

    private companion object {
        const val TAG = "SecretStore"
    }
}
