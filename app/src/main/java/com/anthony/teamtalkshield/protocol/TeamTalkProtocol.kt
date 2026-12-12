package com.anthony.teamtalkshield.protocol

/**
 * One line of the TeamTalk TCP text protocol.
 *
 * Wire form: `event key=value key="text with spaces"` and a CRLF line end.
 * This is the same format used by the public TeamTalk 5 PHP script and
 * the MIT-licensed PyTeamTalk text client.
 */
data class TeamTalkPacket(
    val event: String,
    val params: Map<String, String>
) {
    fun str(key: String, fallback: String = ""): String = params[key] ?: fallback

    fun int(key: String, fallback: Int = 0): Int = params[key]?.toIntOrNull() ?: fallback

    fun has(key: String): Boolean = params.containsKey(key)
}

object TeamTalkProtocol {

    /** Parses one line. Returns null for a blank line. */
    fun parse(line: String): TeamTalkPacket? {
        val trimmed = line.trim()
        if (trimmed.isEmpty()) return null
        val tokens = tokenize(trimmed)
        if (tokens.isEmpty()) return null
        val event = tokens.first().lowercase()
        val params = LinkedHashMap<String, String>()
        for (index in 1 until tokens.size) {
            val token = tokens[index]
            val eq = token.indexOf('=')
            if (eq <= 0) continue
            val key = token.substring(0, eq).lowercase()
            val raw = token.substring(eq + 1)
            params[key] = unquote(raw)
        }
        return TeamTalkPacket(event, params)
    }

    /** Builds one command line. The caller adds CRLF. */
    fun build(event: String, params: List<Pair<String, Any>>): String = buildString {
        append(event)
        for ((key, value) in params) {
            append(' ').append(key).append('=')
            when (value) {
                is Int -> append(value)
                is Long -> append(value)
                is Boolean -> append(if (value) 1 else 0)
                is List<*> -> append(
                    value.joinToString(",", "[", "]") { quote(it.toString()) }
                )
                else -> append(quote(value.toString()))
            }
        }
    }

    private fun tokenize(input: String): List<String> {
        val out = ArrayList<String>()
        val buffer = StringBuilder()
        var inQuotes = false
        var index = 0
        while (index < input.length) {
            val c = input[index]
            when {
                c == '\\' && index + 1 < input.length -> {
                    buffer.append(c).append(input[index + 1])
                    index++
                }
                c == '"' -> {
                    inQuotes = !inQuotes
                    buffer.append(c)
                }
                c.isWhitespace() && !inQuotes -> {
                    if (buffer.isNotEmpty()) {
                        out.add(buffer.toString())
                        buffer.setLength(0)
                    }
                }
                else -> buffer.append(c)
            }
            index++
        }
        if (buffer.isNotEmpty()) out.add(buffer.toString())
        return out
    }

    private fun unquote(raw: String): String {
        val text = if (raw.length >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
            raw.substring(1, raw.length - 1)
        } else {
            raw
        }
        val out = StringBuilder(text.length)
        var index = 0
        while (index < text.length) {
            val c = text[index]
            if (c == '\\' && index + 1 < text.length) {
                out.append(text[index + 1])
                index += 2
            } else {
                out.append(c)
                index++
            }
        }
        return out.toString()
    }

    private fun quote(value: String): String =
        "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
}
