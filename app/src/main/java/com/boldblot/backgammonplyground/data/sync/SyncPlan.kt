package com.boldblot.backgammonplyground.data.sync

/*
 * What one device does with the other's manifest: pure functions, no database.
 *
 * Each device runs these on (its own manifest, the other's) and gets its own list of things to do. Times in the
 * other's manifest are first moved to this device's clock ([onClockOf]).
 */

/** Differences in time below this are the same moment (the clocks are only matched to the network's delay). */
const val SYNC_TOLERANCE_MS = 2000L

/** Two rows made independently that are the same thing: both devices give them [uid]. */
data class Pairing(val kind: String, val mine: String, val theirs: String) {
    val uid: String get() = minOf(mine, theirs)
}

data class Deletion(val ref: Ref, val at: Long)

data class Plan(
    /** Rows to ask the other device for. */
    val fetch: List<Ref> = emptyList(),
    /** Rows to delete here (or, if not here, to remember as deleted). */
    val delete: List<Deletion> = emptyList(),
    /** Folder links to make here, with when they were made. */
    val link: List<Pair<Ref, Long>> = emptyList(),
)

object SyncPlan {

    fun pairings(mine: Manifest, theirs: Manifest): List<Pairing> {
        val mineIds = mine.rows.mapTo(HashSet()) { it.ref }
        val theirIds = theirs.rows.mapTo(HashSet()) { it.ref }
        fun unknown(m: Manifest, other: Set<Ref>) =
            m.rows.filter { it.live && it.key.isNotEmpty() && it.ref !in other }.groupBy { it.kind to it.key }
        val a = unknown(mine, theirIds)
        val b = unknown(theirs, mineIds)
        return a.flatMap { (key, rows) ->
            val others = b[key] ?: return@flatMap emptyList()
            rows.map { it.uid }.sorted().zip(others.map { it.uid }.sorted()) { x, y -> Pairing(key.first, x, y) }
        }
    }

    /** [m] with the IDs of [renames] (kind and old ID to new) in place, in folder links too. */
    fun renamed(m: Manifest, renames: Map<Ref, String>): Manifest {
        if (renames.isEmpty()) return m
        fun name(kind: String, uid: String) = renames[Ref(kind, uid)] ?: uid
        return m.copy(
            rows = m.rows.map { r ->
                if (r.kind != Kind.LINK) r.copy(uid = name(r.kind, r.uid))
                else {
                    val (p, c) = r.uid.split('/', limit = 2)
                    r.copy(uid = "${name(Kind.POSITION, p)}/${name(Kind.CATEGORY, c)}")
                }
            },
        )
    }

    /** [t] (a time on a clock [offset] ms ahead of this one) on this device's clock; 0 stays "not known". */
    fun onClockOf(t: Long, offset: Long): Long = if (t == 0L) 0L else t - offset

    fun times(times: Map<String, Long>, offset: Long): Map<String, Long> = times.mapValues { onClockOf(it.value, offset) }

    /** [paired]: the rows just given a shared ID, which are fetched so that what is missing here can be filled in. */
    fun plan(mine: Manifest, theirs: Manifest, offset: Long, paired: Set<Ref> = emptySet()): Plan {
        val here = mine.rows.associateBy { it.ref }
        val fetch = ArrayList<Ref>()
        val delete = ArrayList<Deletion>()
        val link = ArrayList<Pair<Ref, Long>>()
        for (t in theirs.rows) {
            val m = here[t.ref]
            val times = times(t.times, offset)
            val latest = onClockOf(t.latest, offset)
            if (m != null && Field.DROPPED in m.times && !m.live) continue
            if (!t.live) {
                val at = times[Field.DELETED] ?: continue // dropped there: nothing for us to do
                val gone = m != null && !m.live
                if (gone) continue
                if (m == null || t.kind in Kind.FINAL || at >= m.latest) delete += Deletion(t.ref, at)
                continue
            }
            val wanted = when {
                m == null -> true
                m.live -> t.ref in paired || times.any { (field, at) ->
                    field != Field.RESTORED && field != Field.DELETED && field != Field.DROPPED && at > (m.times[field] ?: 0L) + SYNC_TOLERANCE_MS
                }
                // Deleted here: back only if changed there afterwards.
                else -> t.kind !in Kind.FINAL && latest > (m.times[Field.DELETED] ?: 0L) + SYNC_TOLERANCE_MS
            }
            if (!wanted) continue
            if (t.kind == Kind.LINK) {
                if (m == null || !m.live) link += t.ref to (times[Field.LINKED] ?: 0L)
            } else fetch += t.ref
        }
        return Plan(fetch, delete, link)
    }

    /** The labels and board designs to keep here. */
    fun prefs(mine: Prefs, theirs: Prefs, offset: Long): Prefs {
        val labelsAt = onClockOf(theirs.labelsAt, offset)
        val boardsAt = onClockOf(theirs.boardsAt, offset)
        val labels = when {
            labelsAt > mine.labelsAt + SYNC_TOLERANCE_MS -> theirs.labels to labelsAt
            // Never changed since sync began on either side: keep both lists.
            labelsAt == 0L && mine.labelsAt == 0L -> (mine.labels + theirs.labels).distinct() to 0L
            else -> mine.labels to mine.labelsAt
        }
        val boards = when {
            boardsAt > mine.boardsAt + SYNC_TOLERANCE_MS -> theirs.boards to boardsAt
            boardsAt == 0L && mine.boardsAt == 0L ->
                List(maxOf(mine.boards.size, theirs.boards.size)) { mine.boards.getOrNull(it) ?: theirs.boards.getOrNull(it) } to 0L
            else -> mine.boards to mine.boardsAt
        }
        val profiles = mergeProfiles(mine.profiles, mine.profilesAt, theirs.profiles, onClockOf(theirs.profilesAt, offset))
        return Prefs(labels.first, labels.second, boards.first, boards.second, profiles.first, profiles.second)
    }

    /**
     * Merges player profiles by id: entries on one side only are kept; same id on both picks the side with the newer
     * timestamp (or unions when both are 0). Ensures at most one profile has `isMe = true`.
     */
    private fun mergeProfiles(
        mineRaw: List<String>,
        mineAt: Long,
        theirsRaw: List<String>,
        theirsAt: Long,
    ): Pair<List<String>, Long> {
        val mine = mineRaw.mapNotNull { com.boldblot.backgammonplyground.core.Profiles.decodeOne(it) }.associateBy { it.id }
        val theirs = theirsRaw.mapNotNull { com.boldblot.backgammonplyground.core.Profiles.decodeOne(it) }.associateBy { it.id }
        val theirsNewer = theirsAt > mineAt + SYNC_TOLERANCE_MS
        val mineNewer = mineAt > theirsAt + SYNC_TOLERANCE_MS
        val bothZero = theirsAt == 0L && mineAt == 0L
        val ids = LinkedHashSet<String>().apply { addAll(mine.keys); addAll(theirs.keys) }
        val merged = LinkedHashMap<String, com.boldblot.backgammonplyground.core.PlayerProfile>()
        for (id in ids) {
            val a = mine[id]
            val b = theirs[id]
            merged[id] = when {
                a == null -> b!!
                b == null -> a
                theirsNewer -> b
                mineNewer -> a
                bothZero -> com.boldblot.backgammonplyground.core.PlayerProfile(
                    id = id,
                    name = a.name.ifBlank { b.name },
                    aliases = (a.aliases + b.aliases).distinctBy { com.boldblot.backgammonplyground.core.Profiles.normalize(it) },
                    isMe = a.isMe || b.isMe,
                )
                else -> a
            }
        }
        // Keep only one `isMe`: prefer the newer side (or mine on a tie).
        val mes = merged.values.filter { !it.isRemoved && it.isMe }
        if (mes.size > 1) {
            val keepId = (if (theirsNewer) theirs.values.firstOrNull { !it.isRemoved && it.isMe }?.id else mine.values.firstOrNull { !it.isRemoved && it.isMe }?.id)
                ?: mes.first().id
            for (p in mes) {
                if (p.id != keepId) merged[p.id] = p.copy(isMe = false)
            }
        }
        val outAt = when {
            bothZero -> 0L
            theirsNewer -> theirsAt
            else -> maxOf(mineAt, theirsAt)
        }
        return merged.values.map { com.boldblot.backgammonplyground.core.Profiles.encodeOne(it) } to outAt
    }
}
