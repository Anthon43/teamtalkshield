package com.anthony.teamtalkshield.detect

/**
 * Simple, predictable spam rules per user:
 *  - more than [messagesPerMinute] messages in one minute, or
 *  - the same text sent [repeatCount] times in one minute.
 *
 * After a user is flagged, no new spam event is made for that user for one
 * minute. Messages are still recorded, so a repeat offender is flagged again
 * on the next minute if the behaviour continues.
 */
class SpamDetector(
    private val messagesPerMinute: Int = 8,
    private val repeatCount: Int = 3,
    private val windowMs: Long = 60_000L
) {
    private data class Entry(val at: Long, val text: String)

    private val history = HashMap<Int, ArrayDeque<Entry>>()
    private val lastIncident = HashMap<Int, Long>()

    data class Verdict(
        val isSpam: Boolean,
        val reason: String = "",
        val newIncident: Boolean = false
    )

    @Synchronized
    fun check(userId: Int, text: String, now: Long): Verdict {
        val normalized = normalize(text)
        val queue = history.getOrPut(userId) { ArrayDeque() }
        queue.addLast(Entry(now, normalized))
        while (queue.isNotEmpty() && now - queue.first().at > 5 * windowMs) {
            queue.removeFirst()
        }

        val inWindow = queue.filter { now - it.at <= windowMs }
        val rate = inWindow.size
        val repeated = inWindow.count { it.text == normalized }

        val reason = when {
            messagesPerMinute > 0 && rate >= messagesPerMinute ->
                "$rate messages in 1 minute (limit $messagesPerMinute)"
            repeatCount > 0 && repeated >= repeatCount ->
                "same text sent $repeated times in 1 minute (limit $repeatCount)"
            else -> return Verdict(false)
        }

        val previous = lastIncident[userId]
        if (previous != null && now - previous < windowMs) {
            return Verdict(true, reason, newIncident = false)
        }
        lastIncident[userId] = now
        return Verdict(true, reason, newIncident = true)
    }

    @Synchronized
    fun reset() {
        history.clear()
        lastIncident.clear()
    }

    companion object {
        fun normalize(text: String): String =
            text.lowercase().trim().replace(Regex("\\s+"), " ")
    }
}
