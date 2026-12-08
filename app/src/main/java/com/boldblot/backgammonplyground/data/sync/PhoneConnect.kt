package com.boldblot.backgammonplyground.data.sync

import java.io.IOException
import java.net.ConnectException
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/**
 * The phone's side of reaching the computer: it connects to the addresses in the QR code, and if none answers (a
 * firewall on the computer, usually) it waits for the computer to connect to it instead.
 */
class PhoneConnect(
    private val link: SyncLink,
    private val session: SyncSession,
    private val log: (String) -> Unit = {},
) : AutoCloseable {

    @Volatile
    private var open: AutoCloseable? = null

    /**
     * [onWaiting]: the other way round, with this phone's addresses for the player to type on the computer.
     * [onPeer]: connected.
     */
    suspend fun run(onWaiting: (List<String>) -> Unit, onPeer: (String) -> Unit, waitMs: Long = 90_000): SyncSession.Result =
        withContext(Dispatchers.IO) {
            val mine = runCatching { localAddresses() }.getOrDefault(emptyList())
            // The computer's address on this phone's own network first.
            val hosts = link.hosts.sortedBy { host -> if (mine.any { it.ip.substringBeforeLast('.') == host.substringBeforeLast('.') }) 0 else 1 }
            log("Sync: this phone ${mine.map { it.ip }}, trying $hosts port ${link.port}")
            val (socket, refused) = connectFirst(hosts)
            if (socket != null) {
                log("Sync: connected to ${socket.inetAddress?.hostAddress}")
                open = socket
                val channel = try {
                    SyncChannel(socket, link.key, computer = false)
                } catch (e: IOException) {
                    socket.close()
                    throw SyncException(SyncException.Reason.BROKEN, "no answer: ${e.message}")
                }
                return@withContext channel.use { session.run(it, computer = false, onPeer) }
            }
            log("Sync: no connection (${if (refused) "refused" else "no answer"}), waiting for the computer")
            onWaiting(mine.map { it.ip })
            val reason = if (refused) SyncException.Reason.REFUSED else SyncException.Reason.UNREACHABLE
            val server = runCatching { ServerSocket(link.port) }.getOrElse { throw SyncException(reason, reason.message) }
            open = server
            server.use { await(it, waitMs, onPeer) ?: throw SyncException(reason) }
        }

    /** The first address that answers, and whether any of the others said no outright. */
    private suspend fun connectFirst(hosts: List<String>): Pair<Socket?, Boolean> = coroutineScope {
        val tries = hosts.map { host ->
            async(Dispatchers.IO) {
                runCatching { SyncChannel.connect(host, link.port, CONNECT_MS) }
            }
        }.awaitAll()
        val sockets = tries.mapNotNull { it.getOrNull() }
        sockets.drop(1).forEach { it.close() }
        sockets.firstOrNull() to tries.any { it.exceptionOrNull() is ConnectException }
    }

    private suspend fun await(server: ServerSocket, waitMs: Long, onPeer: (String) -> Unit): SyncSession.Result? {
        server.soTimeout = 500
        val until = System.currentTimeMillis() + waitMs
        while (System.currentTimeMillis() < until) {
            kotlin.coroutines.coroutineContext.ensureActive()
            val socket = try {
                server.accept()
            } catch (e: SocketTimeoutException) {
                continue
            }
            if (!isLocalAddress(socket.inetAddress)) {
                socket.close()
                continue
            }
            var trusted = false
            open = socket
            try {
                return SyncChannel(socket, link.key, computer = false).use { channel ->
                    session.run(channel, computer = false) { trusted = true; onPeer(it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: IOException) {
                socket.close()
                // Something else on the network knocking is turned away; the computer's own failure is reported.
                if (trusted) throw e
                log("Sync: turned away ${socket.inetAddress?.hostAddress}: ${e.message}")
            }
        }
        return null
    }

    /** Stops a sync under way (the screen was left). */
    override fun close() {
        runCatching { open?.close() }
    }

    private companion object {
        const val CONNECT_MS = 4000
    }
}
