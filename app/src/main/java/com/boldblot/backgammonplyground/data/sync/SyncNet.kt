package com.boldblot.backgammonplyground.data.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.IOException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Why a sync stopped, in words for the player. */
class SyncException(val reason: Reason, detail: String = "") : IOException(detail.ifEmpty { reason.message }) {
    enum class Reason(val message: String) {
        WRONG_KEY("This QR code is out of date. Open the sync window on the computer again and scan the new code."),
        VERSION("The two apps speak different versions of sync. Update PlyGround on both and try again."),
        NOT_LOCAL("That address is not on a local network. Sync only works between devices on the same network."),
        BROKEN("The connection was lost. Nothing is damaged: sync again."),
        REFUSED("The computer turned the connection down. Is its sync window still open?"),
        UNREACHABLE(
            "The computer didn't answer. Check that its sync window is still open and that both are on the same Wi-Fi " +
                "(not a guest network). A firewall on the computer or a VPN on this phone can also block it.",
        ),
    }
}

/** Sync stays on the local network: private and link-local IPv4 addresses (and this device itself). */
fun isLocalAddress(a: InetAddress): Boolean = a is Inet4Address && (a.isSiteLocalAddress || a.isLinkLocalAddress || a.isLoopbackAddress)

/** One address of this device on a local network. */
data class LocalAddress(val ip: String, val prefix: Int)

/** This device's addresses on its networks, without those of containers, virtual machines and VPNs. */
fun localAddresses(): List<LocalAddress> {
    val virtual = Regex("^(docker|br-|veth|virbr|vnet|vbox|vmnet|tun|tap|wg|tailscale|zt|ppp|rmnet|ccmni).*")
    return NetworkInterface.getNetworkInterfaces().toList()
        .filter { runCatching { it.isUp && !it.isLoopback && !virtual.matches(it.name) }.getOrDefault(false) }
        .flatMap { it.interfaceAddresses }
        .mapNotNull { a ->
            val ip = a.address as? Inet4Address ?: return@mapNotNull null
            if (isLocalAddress(ip)) LocalAddress(ip.hostAddress.orEmpty(), a.networkPrefixLength.toInt()) else null
        }
        // A home network's address before a self-assigned one.
        .sortedBy { if (it.ip.startsWith("169.254.")) 1 else 0 }
}

/** What the computer's QR code says: where to connect, and the key that both ends must hold. */
data class SyncLink(val hosts: List<String>, val port: Int, val key: ByteArray, val deviceId: String, val name: String) {

    fun encode(): String = "$PREFIX?h=${hosts.joinToString(",")}&p=$port&k=${Base64.getUrlEncoder().withoutPadding().encodeToString(key)}" +
        "&id=$deviceId&n=${URLEncoder.encode(name, "UTF-8")}"

    override fun equals(other: Any?) = other is SyncLink && other.encode() == encode()
    override fun hashCode() = encode().hashCode()
    override fun toString() = "SyncLink($hosts:$port, $name)" // never the key

    companion object {
        const val SCHEME = "plyground-sync"
        private const val PREFIX = "$SCHEME:1"

        fun newKey(): ByteArray = ByteArray(32).also { SecureRandom().nextBytes(it) }

        /** The link in [text]; null if it is not one. */
        fun parse(text: String): SyncLink? = runCatching {
            if (!text.startsWith("$PREFIX?")) return null
            val q = text.substringAfter('?').split('&').associate { it.substringBefore('=') to it.substringAfter('=') }
            val key = Base64.getUrlDecoder().decode(q.getValue("k"))
            val hosts = q.getValue("h").split(',').filter { HOST.matches(it) }
            if (key.size != 32 || hosts.isEmpty()) return null
            SyncLink(hosts, q.getValue("p").toInt(), key, q.getValue("id"), URLDecoder.decode(q["n"].orEmpty(), "UTF-8"))
        }.getOrNull()

        // Numbers only: no names to look up, which could lead off the local network.
        private val HOST = Regex("""\d{1,3}(\.\d{1,3}){3}""")
    }
}

/** HKDF-SHA256 (RFC 5869). */
internal fun hkdf(key: ByteArray, salt: ByteArray, info: String, length: Int = 32): ByteArray {
    fun hmac(k: ByteArray, data: ByteArray) = Mac.getInstance("HmacSHA256").apply { init(SecretKeySpec(k, "HmacSHA256")) }.doFinal(data)
    val prk = hmac(salt, key)
    var block = ByteArray(0)
    val out = ByteArrayOutputStream()
    var i = 1
    while (out.size() < length) {
        block = hmac(prk, block + info.toByteArray() + i.toByte())
        out.write(block)
        i++
    }
    return out.toByteArray().copyOf(length)
}

/**
 * Encrypted messages over [socket]: AES-256-GCM with a key of this session for each direction, made from the QR
 * code's key and a random number from each end. A message that does not decrypt means the other end has another key.
 * [computer]: this end is the computer (whichever end made the connection).
 */
class SyncChannel(private val socket: Socket, key: ByteArray, computer: Boolean) : AutoCloseable {
    private val input: DataInputStream
    private val output: DataOutputStream
    private val sendKey: SecretKeySpec
    private val receiveKey: SecretKeySpec
    private var sent = 0L
    private var received = 0L

    init {
        socket.soTimeout = HANDSHAKE_TIMEOUT_MS
        socket.tcpNoDelay = true
        input = DataInputStream(socket.getInputStream().buffered())
        output = DataOutputStream(socket.getOutputStream().buffered())
        val mine = ByteArray(NONCE).also { SecureRandom().nextBytes(it) }
        output.write(mine)
        output.flush()
        val theirs = ByteArray(NONCE).also { input.readFully(it) }
        val salt = if (computer) mine + theirs else theirs + mine
        val fromComputer = SecretKeySpec(hkdf(key, salt, "computer to phone"), "AES")
        val fromPhone = SecretKeySpec(hkdf(key, salt, "phone to computer"), "AES")
        sendKey = if (computer) fromComputer else fromPhone
        receiveKey = if (computer) fromPhone else fromComputer
    }

    /** After the other end has shown it holds the key: it may take as long as the player takes to answer a question. */
    fun trusted() {
        socket.soTimeout = SESSION_TIMEOUT_MS
    }

    private fun cipher(mode: Int, key: SecretKeySpec, counter: Long): Cipher {
        val iv = ByteArray(12)
        for (i in 0..7) iv[11 - i] = (counter ushr (8 * i)).toByte()
        return Cipher.getInstance("AES/GCM/NoPadding").apply { init(mode, key, GCMParameterSpec(128, iv)) }
    }

    fun send(message: String) {
        val packed = ByteArrayOutputStream().also { b -> GZIPOutputStream(b).use { it.write(message.toByteArray()) } }.toByteArray()
        val sealed = cipher(Cipher.ENCRYPT_MODE, sendKey, sent++).doFinal(packed)
        output.writeInt(sealed.size)
        output.write(sealed)
        output.flush()
    }

    fun receive(): String {
        val size = input.readInt()
        // Before the other end is trusted, only a greeting is expected.
        val limit = if (received == 0L) FIRST_LIMIT else LIMIT
        if (size !in 1..limit) throw SyncException(if (received == 0L) SyncException.Reason.WRONG_KEY else SyncException.Reason.BROKEN, "frame of $size bytes")
        val sealed = ByteArray(size).also { input.readFully(it) }
        val packed = try {
            cipher(Cipher.DECRYPT_MODE, receiveKey, received++).doFinal(sealed)
        } catch (e: AEADBadTagException) {
            throw SyncException(SyncException.Reason.WRONG_KEY)
        }
        return String(GZIPInputStream(ByteArrayInputStream(packed)).readBytes())
    }

    override fun close() = socket.close()

    companion object {
        private const val NONCE = 16
        private const val FIRST_LIMIT = 4096
        private const val LIMIT = 64 * 1024 * 1024
        private const val HANDSHAKE_TIMEOUT_MS = 15_000
        private const val SESSION_TIMEOUT_MS = 10 * 60_000

        /** A connection to [host]; refuses anything off the local network. */
        fun connect(host: String, port: Int, timeoutMs: Int): Socket {
            val address = InetAddress.getByName(host)
            if (!isLocalAddress(address)) throw SyncException(SyncException.Reason.NOT_LOCAL)
            val socket = Socket()
            try {
                socket.connect(InetSocketAddress(address, port), timeoutMs)
            } catch (e: IOException) {
                socket.close()
                throw e
            }
            return socket
        }
    }
}
