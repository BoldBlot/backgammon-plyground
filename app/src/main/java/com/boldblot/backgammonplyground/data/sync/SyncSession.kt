package com.boldblot.backgammonplyground.data.sync

import com.boldblot.backgammonplyground.data.AppJson
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

/** What to do when a sync brings more matches than the Match Library keeps. */
enum class CapChoice { DELETE_OLDEST, RAISE_LIMIT, CANCEL }

/** What the app does around a sync. */
interface SyncHost {
    suspend fun deviceId(): String
    val deviceName: String
    val appVersion: String

    suspend fun prefs(): Prefs
    suspend fun savePrefs(prefs: Prefs)

    /** The most matches the Match Library keeps; 0 = no limit. */
    suspend fun libraryMax(): Int
    suspend fun libraryCount(): Int
    suspend fun setLibraryMax(max: Int)

    /** Asks the player: the library would hold [total] matches and keeps [max]. */
    suspend fun askCap(total: Int, max: Int): CapChoice

    /** After the changes are in: limits, ratings and the like. */
    suspend fun applied()

    fun stage(text: String) {}
    fun log(text: String) {}
}

@Serializable
private data class Done(val summary: SyncSummary)

/** Both devices run the same steps; the computer speaks first. */
class SyncSession(private val store: SyncStore, private val host: SyncHost) {

    data class Result(val peer: String, val summary: SyncSummary, val theirs: SyncSummary)

    /** [onPeer]: the other end showed it holds the key. */
    suspend fun run(channel: SyncChannel, computer: Boolean, onPeer: (String) -> Unit = {}): Result = withContext(Dispatchers.IO) {
        try {
            exchange(channel, computer, onPeer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SyncException) {
            throw e
        } catch (e: IOException) {
            throw SyncException(SyncException.Reason.BROKEN, "${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private suspend fun exchange(channel: SyncChannel, computer: Boolean, onPeer: (String) -> Unit): Result {
        /** Sends [mine] and returns the other end's, the computer first so that both never write at once. */
        fun swap(mine: String): String {
            if (computer) {
                channel.send(mine)
                return channel.receive()
            }
            val theirs = channel.receive()
            channel.send(mine)
            return theirs
        }
        val start = System.currentTimeMillis()
        val hello = Hello(deviceId = host.deviceId(), name = host.deviceName, appVersion = host.appVersion, now = start)
        val peer = AppJson.decodeFromString<Hello>(swap(AppJson.encodeToString(hello)))
        // How far the other clock is ahead, to within the network's delay.
        val offset = peer.now - System.currentTimeMillis()
        if (peer.protocol != SYNC_PROTOCOL) throw SyncException(SyncException.Reason.VERSION)
        channel.trusted()
        onPeer(peer.name)
        host.log("Sync with ${peer.name} (${peer.appVersion}), clock offset $offset ms")

        host.stage("Comparing libraries…")
        val mine = store.manifest(host.prefs())
        val theirs = AppJson.decodeFromString<Manifest>(swap(AppJson.encodeToString(mine)))
        val pairs = SyncPlan.pairings(mine, theirs)
        val myNames = pairs.filter { it.mine != it.uid }.associate { Ref(it.kind, it.mine) to it.uid }
        val theirNames = pairs.filter { it.theirs != it.uid }.associate { Ref(it.kind, it.theirs) to it.uid }
        store.rename(myNames)
        val here = SyncPlan.renamed(mine, myNames)
        val there = SyncPlan.renamed(theirs, theirNames)
        val plan = SyncPlan.plan(here, there, offset, pairs.mapTo(HashSet()) { Ref(it.kind, it.uid) })
        host.log(
            "Sync: ${mine.rows.size} rows here, ${theirs.rows.size} there, ${pairs.size} paired; " +
                "to fetch ${plan.fetch.size}, delete ${plan.delete.size}, link ${plan.link.size}",
        )

        val wanted = AppJson.decodeFromString<Wants>(swap(AppJson.encodeToString(Wants(plan.fetch))))
        host.stage("Copying…")
        fun sendRows(rows: List<RowData>) {
            var chunk = ArrayList<RowData>()
            var size = 0
            for (row in rows) {
                chunk += row
                size += weight(row)
                if (size > CHUNK) {
                    channel.send(AppJson.encodeToString(Chunk(chunk, false)))
                    chunk = ArrayList()
                    size = 0
                }
            }
            channel.send(AppJson.encodeToString(Chunk(chunk, true)))
        }
        fun receiveRows(): List<RowData> {
            val all = ArrayList<RowData>()
            while (true) {
                val chunk = AppJson.decodeFromString<Chunk>(channel.receive())
                all += chunk.rows
                if (chunk.last) return all
            }
        }
        val outgoing = store.rows(wanted.refs)
        val incoming = if (computer) {
            sendRows(outgoing)
            receiveRows()
        } else receiveRows().also { sendRows(outgoing) }
        host.log("Sync: sent ${outgoing.size} rows, got ${incoming.size}")

        // The Match Library's limit: ask before anything changes.
        val max = host.libraryMax()
        val have = here.rows.filter { it.live && it.kind == Kind.MATCH }.mapTo(HashSet()) { it.uid }
        val total = host.libraryCount() + incoming.count { it.kind == Kind.MATCH && it.uid !in have } -
            plan.delete.count { it.ref.kind == Kind.MATCH && it.ref.uid in have }
        var choice: CapChoice? = null
        if (max > 0 && total > max && incoming.any { it.kind == Kind.MATCH && it.uid !in have }) {
            choice = host.askCap(total, max)
            host.log("Sync: $total matches over the limit of $max: $choice")
            if (choice == CapChoice.RAISE_LIMIT) host.setLibraryMax(total)
        }

        val summary = if (choice == CapChoice.CANCEL) SyncSummary(cancelled = true) else {
            host.stage("Saving…")
            val s = store.apply(plan, incoming, offset)
            val prefs = SyncPlan.prefs(mine.prefs, theirs.prefs, offset)
            if (prefs != mine.prefs) host.savePrefs(prefs)
            host.applied()
            s
        }
        host.log("Sync done in ${System.currentTimeMillis() - start} ms: added ${summary.added}, changed ${summary.changed}, removed ${summary.removed}")
        host.stage("Waiting for ${peer.name}…")
        // This device's changes are in; losing the connection now loses only the other end's report.
        val other = runCatching { AppJson.decodeFromString<Done>(swap(AppJson.encodeToString(Done(summary)))).summary }
            .getOrElse { host.log("Sync: no report from the other end (${it.message})"); SyncSummary() }
        return Result(peer.name, summary, other)
    }

    private fun weight(r: RowData): Int =
        200 + (r.game?.let { it.record.length + it.summary.length + (it.originalRecord?.length ?: 0) } ?: 0) +
            (r.position?.analysis?.length ?: 0) + (r.blunder?.record?.length ?: 0) + (r.setPosition?.analysis?.length ?: 0)

    private companion object {
        const val CHUNK = 2_000_000
    }
}
