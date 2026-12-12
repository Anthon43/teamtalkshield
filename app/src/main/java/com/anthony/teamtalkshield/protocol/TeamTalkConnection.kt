package com.anthony.teamtalkshield.protocol

import com.anthony.teamtalkshield.model.LinkState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLException
import javax.net.ssl.X509TrustManager

data class ServerConfig(
    val host: String,
    val tcpPort: Int,
    val encrypted: Boolean,
    val nickname: String,
    val username: String,
    val password: String
)

/**
 * A small, read-only TeamTalk 5 client. It speaks the text (TCP) protocol only:
 * login, the events we need for monitoring, and ping. It does not use the
 * binary UDP protocol (voice/video), so the server sees a "packet protocol 0"
 * text client, like TTCom.
 */
class TeamTalkConnection(
    private val config: ServerConfig,
    private val appName: String = "TeamTalk Shield 1.0"
) {

    /** Commands to write on the open socket. Filled by the monitor, sent by the read loop. */
    private val outbox = Channel<String>(Channel.UNLIMITED)

    fun sendCommand(line: String) {
        outbox.trySend(line)
    }

    sealed interface Message {
        data class Status(val state: LinkState, val detail: String) : Message
        data class Packet(val packet: TeamTalkPacket) : Message
    }

    fun messages(): Flow<Message> = channelFlow {
        withContext(Dispatchers.IO) {
            var socket: Socket? = null
            try {
                send(
                    Message.Status(
                        LinkState.CONNECTING,
                        "Opening ${config.host}:${config.tcpPort}"
                    )
                )

                var tls = config.encrypted
                socket = openSocket(tls)
                var reader = LineReader(socket)
                var welcome = reader.read(WELCOME_TIMEOUT_MS)

                if (welcome != null && !welcome.startsWith("teamtalk", ignoreCase = true) && !config.encrypted) {
                    // Some servers need TLS on the TCP port. Try once over TLS.
                    send(Message.Status(LinkState.CONNECTING, "Server may need TLS, retrying"))
                    closeQuietly(socket)
                    tls = true
                    socket = openSocket(true)
                    reader = LineReader(socket)
                    welcome = reader.read(WELCOME_TIMEOUT_MS)
                }

                if (welcome == null) {
                    throw SocketTimeoutException("No welcome line from server")
                }
                if (!welcome.startsWith("teamtalk", ignoreCase = true)) {
                    throw ProtocolException("This does not look like a TeamTalk server")
                }

                val welcomePacket = TeamTalkProtocol.parse(welcome)
                if (welcomePacket != null) send(Message.Packet(welcomePacket))

                val userTimeout = welcomePacket?.int("usertimeout", 300)?.coerceAtLeast(10) ?: 300
                val pingIntervalMs = (userTimeout * 750L).coerceIn(5_000L, 45_000L)

                val output = socket.getOutputStream()
                sendLine(
                    output,
                    TeamTalkProtocol.build(
                        "login",
                        listOf(
                            "nickname" to config.nickname,
                            "username" to config.username,
                            "password" to config.password,
                            "clientname" to appName,
                            "protocol" to "5.9",
                            "version" to "1.0",
                            "id" to 1
                        )
                    )
                )

                var loggedIn = false
                var lastPing = System.currentTimeMillis()

                while (currentCoroutineContext().isActive) {
                    drainOutbox(output)
                    val line = reader.read(1_000L)
                    val now = System.currentTimeMillis()

                    if (line == null) {
                        if (now - lastPing >= pingIntervalMs) {
                            sendLine(output, "ping")
                            lastPing = now
                        }
                        continue
                    }

                    val packet = TeamTalkProtocol.parse(line) ?: continue
                    lastPing = now

                    when (packet.event) {
                        "ping" -> sendLine(output, "pong")

                        "accepted" -> {
                            loggedIn = true
                            send(Message.Status(LinkState.CONNECTED, "Logged in"))
                            send(Message.Packet(packet))
                        }

                        "end" -> {
                            send(Message.Packet(packet))
                        }

                        "error" -> {
                            val number = packet.int("number", 0)
                            val text = packet.str("message", "Unknown server error")
                            if (number != 0 && number != -1) {
                                if (!loggedIn) {
                                    throw ProtocolException(loginErrorText(number, text))
                                }
                                send(Message.Packet(packet))
                            }
                        }

                        "loggedout" -> {
                            val selfId = packet.int("userid", 0)
                            send(Message.Packet(packet))
                            if (selfId == 0) {
                                throw ProtocolException("Server logged us out")
                            }
                        }

                        else -> send(Message.Packet(packet))
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                send(Message.Status(LinkState.ERROR, friendlyError(error)))
            } finally {
                closeQuietly(socket)
            }
        }
    }

    private fun openSocket(tls: Boolean): Socket {
        val raw = Socket()
        raw.tcpNoDelay = true
        raw.connect(InetSocketAddress(config.host, config.tcpPort), CONNECT_TIMEOUT_MS)
        raw.soTimeout = 1_000
        if (!tls) return raw

        val trustAll = arrayOf<X509TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) = Unit
            override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
        })
        val context = SSLContext.getInstance("TLS")
        context.init(null, arrayOf<javax.net.ssl.TrustManager>(trustAll[0]), SecureRandom())
        return context.socketFactory.createSocket(raw, config.host, config.tcpPort, true)
    }

    private fun sendLine(output: OutputStream, line: String) {
        output.write((line + "\r\n").toByteArray(Charsets.UTF_8))
        output.flush()
    }

    private fun drainOutbox(output: OutputStream) {
        while (true) {
            val command = outbox.tryReceive().getOrNull() ?: return
            sendLine(output, command)
        }
    }

    private fun friendlyError(error: Throwable): String = when (error) {
        is UnknownHostException -> "Host not found: ${config.host}"
        is ConnectException -> "Cannot reach ${config.host}:${config.tcpPort} (${error.message ?: "refused"})"
        is SocketTimeoutException -> "Timed out: ${error.message ?: "no answer from server"}"
        is SSLException -> "TLS failed: ${error.message ?: "handshake error"}"
        is ProtocolException -> error.message ?: "Protocol error"
        else -> error.message ?: error.javaClass.simpleName
    }

    private fun loginErrorText(number: Int, serverText: String): String = when (number) {
        2002 -> "Invalid account: $serverText"
        2005 -> "This device is banned from the server"
        2006 -> "Not allowed: $serverText"
        2012 -> "Too many logins from this IP address"
        3016 -> "The server login service is not available"
        else -> "Server refused login: $serverText ($number)"
    }

    private fun closeQuietly(socket: Socket?) {
        runCatching { socket?.close() }
    }

    private class ProtocolException(message: String) : Exception(message)

    private class LineReader(private val socket: Socket) {
        private val input = InputStreamReader(socket.getInputStream(), Charsets.UTF_8)
        private val pending = StringBuilder()

        /** Reads one line. Returns null when the timeout expires. */
        fun read(timeoutMs: Long): String? {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (true) {
                val newline = pending.indexOf("\n")
                if (newline >= 0) {
                    val line = pending.substring(0, newline).trimEnd('\r')
                    pending.delete(0, newline + 1)
                    return line
                }
                val remaining = deadline - System.currentTimeMillis()
                if (remaining <= 0) return null
                socket.soTimeout = remaining.coerceIn(1L, 1_000L).toInt()
                try {
                    val value = input.read()
                    if (value < 0) throw ProtocolException("The server closed the connection")
                    pending.append(value.toChar())
                } catch (timeout: SocketTimeoutException) {
                    // Loop around so the caller can send a ping or stop.
                }
            }
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 8_000
        const val WELCOME_TIMEOUT_MS = 8_000L
    }
}
