package com.anthony.teamtalkshield.detect

import java.security.MessageDigest

/**
 * Developer key checks. Only the SHA-256 hash is kept, never the key itself.
 */
object DeveloperKey {

    /** Hash of the factory key. The key itself is not in the app. */
    const val DEFAULT_HASH = "868e4bfe4aa095f490123dd9e7104eefb19b823e28861ea5f63b9dfc629e60f8"

    const val MIN_LENGTH = 6

    fun hash(key: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.trim().toByteArray(Charsets.UTF_8))
        val out = StringBuilder(digest.size * 2)
        for (byte in digest) {
            val value = byte.toInt() and 0xff
            if (value < 0x10) out.append('0')
            out.append(Integer.toHexString(value))
        }
        return out.toString()
    }

    fun isCorrect(key: String, storedHash: String): Boolean =
        key.isNotBlank() && storedHash.isNotBlank() &&
            hash(key).equals(storedHash.trim(), ignoreCase = true)

    sealed interface ChangeResult {
        data class Ok(val newHash: String) : ChangeResult
        data object WrongCurrentKey : ChangeResult
        data object NewKeysDiffer : ChangeResult
        data object NewKeyTooShort : ChangeResult
    }

    fun change(
        currentKey: String,
        newKey: String,
        repeatKey: String,
        storedHash: String
    ): ChangeResult = when {
        !isCorrect(currentKey, storedHash) -> ChangeResult.WrongCurrentKey
        newKey.trim().length < MIN_LENGTH -> ChangeResult.NewKeyTooShort
        newKey.trim() != repeatKey.trim() -> ChangeResult.NewKeysDiffer
        else -> ChangeResult.Ok(hash(newKey))
    }
}
