package com.boldblot.backgammonplyground.data.sync

import com.boldblot.backgammonplyground.core.GameState
import com.boldblot.backgammonplyground.data.AppJson
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.PositionCategoryEntity
import com.boldblot.backgammonplyground.data.PositionEntity
import java.security.MessageDigest

/** This device's side of a sync: what it holds, and the changes it takes. */
class SyncStore(private val dao: SyncDao) {

    // ---- what is here ------------------------------------------------------------

    suspend fun manifest(prefs: Prefs = Prefs()): Manifest {
        var out = emptyList<RowInfo>()
        dao.transaction { out = readRows() }
        return Manifest(out, prefs)
    }

    private suspend fun readRows(): List<RowInfo> {
        val uids = dao.rows().associate { (it.kind to it.localId) to it.uid }
        val times = dao.times().groupBy { Ref(it.kind, it.uid) }.mapValues { (_, l) -> l.associate { it.field to it.at } }
        fun uid(kind: String, id: Long) = uids[kind to id]

        val rows = ArrayList<RowInfo>()
        fun add(kind: String, uid: String?, key: String) {
            if (uid == null) return
            rows += RowInfo(kind, uid, true, times[Ref(kind, uid)].orEmpty(), key)
        }

        val matchKeys = HashMap<Long, String>()
        for (m in dao.matches()) {
            val games = dao.games(m.id)
            val key = matchKey(m, games)
            matchKeys[m.id] = key
            add(Kind.MATCH, uid(Kind.MATCH, m.id), key)
            games.forEach { add(Kind.GAME, uid(Kind.GAME, it.id), "$key#${it.number}") }
        }
        val playing = dao.matchesInProgress().mapTo(HashSet()) { it.id }
        for (b in dao.blunders()) {
            if (b.matchId in playing) continue
            val key = matchKeys[b.matchId]?.let { "$it#${b.gameNumber}#${b.decisionIndex}" } ?: ""
            add(Kind.BLUNDER, uid(Kind.BLUNDER, b.id), key)
        }
        dao.categories().forEach { add(Kind.CATEGORY, uid(Kind.CATEGORY, it.id), it.name) }
        dao.positions().forEach { add(Kind.POSITION, uid(Kind.POSITION, it.id), "${it.xgid}|${it.doubled}") }
        for (l in dao.links()) {
            val p = uid(Kind.POSITION, l.positionId) ?: continue
            val c = uid(Kind.CATEGORY, l.categoryId) ?: continue
            add(Kind.LINK, "$p/$c", "")
        }
        val setPositions = dao.setPositions().groupBy { it.setId }
        for (s in dao.sets()) {
            val positions = setPositions[s.id].orEmpty().sortedBy { it.number }
            val key = "${s.name}|${hash(positions.joinToString("\n") { it.xgid })}"
            add(Kind.SET, uid(Kind.SET, s.id), key)
            positions.forEach { add(Kind.SET_POSITION, uid(Kind.SET_POSITION, it.id), "$key#${it.number}") }
        }
        dao.answers().forEach { add(Kind.ANSWER, uid(Kind.ANSWER, it.id), "") }

        val live = rows.mapTo(HashSet()) { it.ref }
        for ((ref, t) in times) {
            if (ref !in live && (Field.DELETED in t || Field.DROPPED in t)) rows += RowInfo(ref.kind, ref.uid, false, t)
        }
        return rows
    }

    /** The players, the length and every game's moves, without analysis: the same file imported twice gives the same. */
    private fun matchKey(m: MatchEntity, games: List<GameEntity>): String {
        val moves = StringBuilder()
        for (g in games.sortedBy { it.number }) {
            val state = runCatching { AppJson.decodeFromString<GameState>(g.record) }.getOrNull()
                // Records cleared to save space: only when and how it ended can tell it apart.
                ?: return "${m.length}|${m.cpuLevel}|${m.startedAt}|${m.humanScore}-${m.cpuScore}"
            moves.append(g.number).append(',').append(g.winner).append(',').append(g.points).append(';')
            state.decisions.forEach {
                moves.append(it.player).append(it.kind).append(it.dice).append(it.move)
                // Only when there is one: every other match keeps the key it had.
                it.illegal?.let { p -> moves.append(p.steps) }
                moves.append(';')
            }
        }
        return "${m.length}|${m.cpuLevel}|${hash(moves.toString())}"
    }

    private fun hash(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).take(16).joinToString("") { "%02x".format(it) }

    /** Gives rows made independently on both devices their shared ID. */
    suspend fun rename(renames: Map<Ref, String>) {
        if (renames.isEmpty()) return
        dao.transaction {
            for ((ref, to) in renames) {
                dao.renameRows(ref.kind, ref.uid, to)
                dao.renameTimes(ref.kind, ref.uid, to)
                if (ref.kind == Kind.POSITION || ref.kind == Kind.CATEGORY) dao.renameInLinks(ref.uid, to)
            }
        }
    }

    // ---- sending -----------------------------------------------------------------

    suspend fun rows(refs: List<Ref>): List<RowData> {
        val out = ArrayList<RowData>()
        dao.transaction {
            val times = dao.times().groupBy { Ref(it.kind, it.uid) }.mapValues { (_, l) -> l.associate { it.field to it.at } }
            for (ref in refs) read(ref, times[ref].orEmpty())?.let(out::add)
        }
        return out
    }

    private suspend fun read(ref: Ref, times: Map<String, Long>): RowData? {
        val id = dao.localId(ref.kind, ref.uid) ?: return null
        val row = RowData(ref.kind, ref.uid, times)
        suspend fun uid(kind: String, localId: Long) = dao.uidOf(kind, localId).orEmpty()
        return when (ref.kind) {
            Kind.MATCH -> dao.match(id)?.let { row.copy(match = it.copy(id = 0)) }
            Kind.GAME -> dao.game(id)?.let { row.copy(parent = uid(Kind.MATCH, it.matchId), game = it.copy(id = 0, matchId = 0)) }
            Kind.BLUNDER -> dao.blunder(id)?.let { row.copy(parent = uid(Kind.MATCH, it.matchId), blunder = it.copy(id = 0, matchId = 0)) }
            Kind.CATEGORY -> dao.category(id)?.let { row.copy(category = it.copy(id = 0)) }
            Kind.POSITION -> dao.position(id)?.let { row.copy(position = it.copy(id = 0)) }
            Kind.SET -> dao.set(id)?.let { row.copy(set = it.copy(id = 0)) }
            Kind.SET_POSITION -> dao.setPosition(id)?.let { row.copy(parent = uid(Kind.SET, it.setId), setPosition = it.copy(id = 0, setId = 0)) }
            Kind.ANSWER -> dao.answers().firstOrNull { it.id == id }?.let { a ->
                val sent = row.copy(answer = a.copy(id = 0))
                when {
                    a.positionId > 0 -> sent.copy(parent = uid(Kind.POSITION, a.positionId))
                    // A set quiz's card: the negative of the set position's number.
                    else -> dao.uidOf(Kind.SET_POSITION, -a.positionId)?.let { sent.copy(parent = it, parentIsSetPosition = true) } ?: sent
                }
            }
            else -> null
        }
    }

    // ---- taking ------------------------------------------------------------------

    private class Counts {
        val added = HashMap<String, Int>()
        val changed = HashMap<String, Int>()
        val removed = HashMap<String, Int>()
        fun HashMap<String, Int>.one(kind: String) = put(kind, (get(kind) ?: 0) + 1)
    }

    /** Applies [plan] with the [rows] it asked for, in one transaction. [offset]: how far the other clock is ahead. */
    suspend fun apply(plan: Plan, rows: List<RowData>, offset: Long): SyncSummary {
        val counts = Counts()
        dao.transaction {
            dao.setQuiet(true)
            // Links first, so that no position or folder goes while a link still names it.
            plan.delete.sortedBy { if (it.ref.kind == Kind.LINK) 0 else 1 }.forEach { counts.delete(it) }
            val order = listOf(Kind.MATCH, Kind.GAME, Kind.BLUNDER, Kind.CATEGORY, Kind.POSITION, Kind.SET, Kind.SET_POSITION, Kind.ANSWER)
            for (row in rows.sortedBy { order.indexOf(it.kind) }) {
                counts.take(row.copy(times = SyncPlan.times(row.times, offset)))
            }
            for ((ref, at) in plan.link) counts.link(ref, at)
            dao.setQuiet(false)
        }
        return SyncSummary(counts.added, counts.changed, counts.removed)
    }

    private suspend fun Counts.delete(d: Deletion) {
        val (kind, uid) = d.ref
        var was = false
        if (kind == Kind.LINK) {
            val (p, c) = uid.split('/', limit = 2)
            val position = dao.localId(Kind.POSITION, p)
            val category = dao.localId(Kind.CATEGORY, c)
            if (position != null && category != null) dao.unlink(position, category)
        } else dao.localId(kind, uid)?.let { id ->
            when (kind) {
                Kind.MATCH -> dao.match(id)?.let {
                    dao.deleteGamesOf(id)
                    dao.deleteMatch(id)
                    was = true
                }
                Kind.GAME -> dao.deleteGame(id)
                Kind.BLUNDER -> dao.blunder(id)?.let { dao.deleteBlunder(id); was = true }
                Kind.CATEGORY -> dao.category(id)?.let { dao.unlinkCategory(id); dao.deleteCategory(id); was = true }
                Kind.POSITION -> dao.position(id)?.let { dao.unlinkPosition(id); dao.deletePosition(id); was = true }
                Kind.SET -> dao.set(id)?.let { dao.deleteSet(id); was = true }
                Kind.SET_POSITION -> dao.deleteSetPosition(id)
            }
        }
        dao.deleteTime(kind, uid, Field.DROPPED)
        dao.putTime(SyncTimeEntity(kind, uid, Field.DELETED, d.at))
        if (was) removed.one(kind)
    }

    private suspend fun Counts.link(ref: Ref, at: Long) {
        val (p, c) = ref.uid.split('/', limit = 2)
        val position = dao.localId(Kind.POSITION, p)?.takeIf { dao.position(it) != null } ?: return
        val category = dao.localId(Kind.CATEGORY, c)?.takeIf { dao.category(it) != null } ?: return
        dao.link(PositionCategoryEntity(position, category))
        dao.deleteTime(Kind.LINK, ref.uid, Field.DELETED)
        if (at > 0) dao.putTime(SyncTimeEntity(Kind.LINK, ref.uid, Field.LINKED, at))
    }

    /** Takes the other device's [row] (its times already on this clock): a new one whole, otherwise the newer parts. */
    private suspend fun Counts.take(row: RowData) {
        val kind = row.kind
        val id = dao.localId(kind, row.uid)
        val mine = dao.times().filter { it.kind == kind && it.uid == row.uid }.associate { it.field to it.at }

        /** Whether the part [field] comes over: it is newer there, or neither side knows and here it is [blank]. */
        fun newer(field: String, blank: Boolean = false): Boolean {
            val theirs = row.times[field] ?: 0L
            val ours = mine[field] ?: 0L
            return theirs > ours + SYNC_TOLERANCE_MS || (blank && theirs == 0L && ours == 0L)
        }

        suspend fun updated(vararg fields: String) {
            changed.one(kind)
            fields.forEach { f -> row.times[f]?.let { dao.putTime(SyncTimeEntity(kind, row.uid, f, it)) } }
        }

        when (kind) {
            Kind.MATCH -> {
                val t = row.match ?: return
                val m = id?.let { dao.match(it) }
                if (m == null) inserted(row) { dao.insert(t.copy(id = 0)) }
                else {
                    var out = m
                    val taken = ArrayList<String>()
                    if (newer(Field.STATS)) { out = out.copy(inStats = t.inStats); taken += Field.STATS }
                    if (newer(Field.FAVOURITE, blank = !m.favourite && t.favourite)) { out = out.copy(favourite = t.favourite); taken += Field.FAVOURITE }
                    if (newer(Field.PLAYED, blank = m.playedAt == null && t.playedAt != null)) { out = out.copy(playedAt = t.playedAt); taken += Field.PLAYED }
                    if (newer(Field.BODY, blank = m.humanPerformance == null && t.humanPerformance != null)) {
                        out = out.copy(
                            finishedAt = t.finishedAt, status = t.status, humanScore = t.humanScore, cpuScore = t.cpuScore, winner = t.winner,
                            games = t.games, humanPerformance = t.humanPerformance, cpuPerformance = t.cpuPerformance, blundersBoth = t.blundersBoth,
                        )
                        taken += Field.BODY
                    }
                    if (out != m) { dao.update(out); updated(*taken.toTypedArray()) }
                }
            }
            Kind.GAME -> {
                val t = row.game ?: return
                val matchId = dao.localId(Kind.MATCH, row.parent)?.takeIf { dao.match(it) != null } ?: return
                val g = id?.let { dao.game(it) }
                if (g == null) inserted(row) { dao.insert(t.copy(id = 0, matchId = matchId)) }
                else if (t.record.isNotEmpty()) {
                    // The analysis goes by its own time, and so does every note: neither replaces the other.
                    val noted = row.times.keys.filter { f -> notedDecision(f) != null && newer(f) }
                    val body = newer(Field.BODY, blank = g.record.isEmpty())
                    if (body || (noted.isNotEmpty() && g.record.isNotEmpty())) {
                        val from = if (body) t else g
                        val record = withNotes(from.record, if (g.record.isEmpty()) null else g.record, t.record, noted.mapNotNullTo(HashSet(), ::notedDecision))
                        dao.update(from.copy(id = g.id, matchId = g.matchId, number = g.number, finishedAt = g.finishedAt, record = record))
                        updated(*(noted + listOfNotNull(Field.BODY.takeIf { body })).toTypedArray())
                    }
                }
            }
            Kind.BLUNDER -> {
                val t = row.blunder ?: return
                val b = id?.let { dao.blunder(it) }
                if (b == null) {
                    val matchId = dao.localId(Kind.MATCH, row.parent) ?: placeholderMatch(row.parent)
                    inserted(row) { dao.insert(t.copy(id = 0, matchId = matchId)) }
                } else if (newer(Field.BODY)) {
                    dao.update(b.copy(error = t.error, record = t.record, marked = t.marked, opponent = t.opponent))
                    updated(Field.BODY)
                }
            }
            Kind.CATEGORY -> {
                val t = row.category ?: return
                val c = id?.let { dao.category(it) }
                if (c == null) inserted(row) { dao.insert(t.copy(id = 0)) }
                else if (newer(Field.BODY)) {
                    dao.update(t.copy(id = c.id))
                    updated(Field.BODY)
                }
            }
            Kind.POSITION -> {
                val t = row.position ?: return
                val p = id?.let { dao.position(it) }
                if (p == null) inserted(row) { dao.insert(t.copy(id = 0)) }
                else {
                    val (out, taken) = merged(p, t, ::newer)
                    if (out != p) { dao.update(out); updated(*taken.toTypedArray()) }
                }
            }
            Kind.SET -> {
                val t = row.set ?: return
                val s = id?.let { dao.set(it) }
                if (s == null) inserted(row) { dao.insert(t.copy(id = 0)) }
                else if (newer(Field.BODY)) {
                    dao.update(t.copy(id = s.id, createdAt = s.createdAt))
                    updated(Field.BODY)
                }
            }
            Kind.SET_POSITION -> {
                val t = row.setPosition ?: return
                val setId = dao.localId(Kind.SET, row.parent)?.takeIf { dao.set(it) != null } ?: return
                val p = id?.let { dao.setPosition(it) }
                if (p == null) inserted(row) { dao.insert(t.copy(id = 0, setId = setId)) }
                else if (newer(Field.BODY, blank = p.analysis == null && t.analysis != null)) {
                    val out = p.copy(
                        analysis = t.analysis ?: p.analysis, lastRight = t.lastRight, lastNeutral = t.lastNeutral,
                        lastAnswer = t.lastAnswer, played = t.played ?: p.played,
                    )
                    if (out != p) { dao.update(out); updated(Field.BODY) }
                }
            }
            Kind.ANSWER -> {
                val t = row.answer ?: return
                if (id != null) {
                    // The row is here; only the player's grade can differ (0.11.0).
                    val a = dao.answer(id)
                    if (a != null && newer(Field.BODY)) {
                        if (a.rating != t.rating) { dao.setAnswerRating(id, t.rating); updated(Field.BODY) }
                        // Same grade on both sides (changed and changed back, say): take the time too, or it is fetched at every sync.
                        else row.times[Field.BODY]?.let { dao.putTime(SyncTimeEntity(kind, row.uid, Field.BODY, it)) }
                    }
                    return
                }
                val positionId = when {
                    row.parent.isEmpty() -> t.positionId
                    row.parentIsSetPosition -> -(dao.localId(Kind.SET_POSITION, row.parent) ?: return)
                    else -> dao.localId(Kind.POSITION, row.parent) ?: return
                }
                inserted(row) { dao.insert(t.copy(id = 0, positionId = positionId)) }
            }
        }
    }

    /** [record] with the notes of [mine] (null: none are here) and [theirs] put together; as it is when they are the same or a record can't be read. */
    private fun withNotes(record: String, mine: String?, theirs: String, newer: Set<Int>): String = runCatching {
        fun game(r: String) = AppJson.decodeFromString<GameState>(r)
        val other = game(theirs).notes
        val notes = if (mine == null) other else mergedNotes(game(mine).notes, other, newer)
        val g = game(record)
        if (g.notes == notes) record else AppJson.encodeToString(g.copy(notes = notes))
    }.getOrDefault(record)

    private fun merged(p: PositionEntity, t: PositionEntity, newer: (String, Boolean) -> Boolean): Pair<PositionEntity, List<String>> {
        var out = p
        val taken = ArrayList<String>()
        fun part(field: String, blank: Boolean, change: (PositionEntity) -> PositionEntity) {
            if (newer(field, blank)) {
                out = change(out)
                taken += field
            }
        }
        part(Field.NOTE, p.note.isBlank() && t.note.isNotBlank()) { it.copy(note = t.note) }
        part(Field.ANSWER, p.myAnswer == null && t.myAnswer != null) { it.copy(myAnswer = t.myAnswer) }
        part(Field.PLAYED, p.played == null && t.played != null) { it.copy(played = t.played) }
        part(Field.LABELS, p.labels.isEmpty() && t.labels.isNotEmpty()) { it.copy(labels = t.labels) }
        part(Field.LEARNED, false) { it.copy(learnedAt = t.learnedAt) }
        part(Field.ANALYSIS, p.analysis == null && t.analysis != null) { it.copy(analysis = t.analysis) }
        val answered = { e: PositionEntity -> e.quizRight + e.quizWrong + e.quizNeutral }
        part(Field.QUIZ, answered(t) > answered(p)) {
            it.copy(
                lastRight = t.lastRight, lastNeutral = t.lastNeutral, lastTrend = t.lastTrend, lastAnswer = t.lastAnswer,
                quizRight = t.quizRight, quizWrong = t.quizWrong, quizNeutral = t.quizNeutral,
            )
        }
        return out to taken
    }

    /** Inserts a row new to this device and gives it the ID and times it has on the other. */
    private suspend fun Counts.inserted(row: RowData, insert: suspend () -> Long) {
        val old = dao.localId(row.kind, row.uid)
        val id = insert()
        if (id <= 0) return // an error already listed for that decision
        dao.forgetUid(row.kind, row.uid)
        dao.putRow(SyncRowEntity(row.kind, id, row.uid))
        // Errors and quiz answers that named it before it was here.
        if (old != null && old != id) {
            if (row.kind == Kind.MATCH) dao.moveBlunders(old, id)
            if (row.kind == Kind.POSITION) dao.moveAnswers(old, id)
        }
        dao.deleteTime(row.kind, row.uid, Field.DELETED)
        dao.deleteTime(row.kind, row.uid, Field.DROPPED)
        row.times.forEach { (field, at) -> if (field != Field.DELETED && field != Field.DROPPED) dao.putTime(SyncTimeEntity(row.kind, row.uid, field, at)) }
        added.one(row.kind)
    }

    /** A number for a match that is not here, so that its errors can still name it (as when a match is deleted). */
    private suspend fun placeholderMatch(uid: String): Long {
        val id = minOf(dao.lowestId(Kind.MATCH) ?: 0L, 0L) - 1
        dao.putRow(SyncRowEntity(Kind.MATCH, id, uid))
        return id
    }
}
