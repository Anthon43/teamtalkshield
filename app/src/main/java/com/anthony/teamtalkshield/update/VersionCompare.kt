package com.anthony.teamtalkshield.update

/**
 * Compares version names like "1.0.4" and tags like "v1.0.5".
 */
object VersionCompare {

    /** "v1.0.5" becomes [1, 0, 5]. Returns null when there is no number. */
    fun parts(version: String): List<Int>? {
        val cleaned = version.trim().removePrefix("v").removePrefix("V")
        if (cleaned.isEmpty()) return null
        val numbers = cleaned.split(".", "-", "+", "_")
            .mapNotNull { piece -> piece.takeWhile { it.isDigit() }.toIntOrNull() }
        return numbers.ifEmpty { null }
    }

    /** True when remote is strictly newer than installed. */
    fun isNewer(remote: String, installed: String): Boolean {
        val remoteParts = parts(remote) ?: return false
        val installedParts = parts(installed) ?: return false
        val size = maxOf(remoteParts.size, installedParts.size)
        for (index in 0 until size) {
            val left = remoteParts.getOrElse(index) { 0 }
            val right = installedParts.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    /** Reads the number out of a tag. Falls back to the tag itself. */
    fun versionFromTag(tag: String): String =
        tag.trim().removePrefix("v").removePrefix("V").substringBefore("-").ifEmpty { tag.trim() }
}
