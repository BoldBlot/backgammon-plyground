package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.MyAnswer
import com.boldblot.backgammonplyground.core.PositionAnalysis
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.core.PositionSeries
import com.boldblot.backgammonplyground.AppLog
import kotlinx.serialization.Serializable

/** A saved position with its stored parts decoded. */
data class SavedPosition(
    val entity: PositionEntity,
    val position: StudyPosition,
    val analysis: PositionAnalysis?,
    val answer: MyAnswer?,
    /** Its labels' keys (all of them; Settings may hide some automatic ones). */
    val labels: Set<String>,
    /** What was played in the game it comes from; null = not known. */
    val played: MyAnswer? = null,
    /** The last quiz answer. */
    val lastAnswer: MyAnswer? = null,
) {
    val id: Long get() = entity.id
    /** Quiz answers right minus missed. */
    val quizBalance: Int get() = entity.quizRight - entity.quizWrong
}

/** A position deleted with Undo in reach: the row and the folders it was in. */
data class DeletedPosition(val entity: PositionEntity, val folders: List<Long>)

/**
 * The file My positions exported up to 0.9.40 (plain JSON with folders, notes, answers and analyses). Still imported;
 * since 0.10.0 the export is plain text, one XGID per line ([PositionsRepository.exportText]).
 */
@Serializable
data class PositionsFile(
    val format: String = FORMAT,
    val version: Int = 1,
    val categories: List<String> = emptyList(),
    val positions: List<PositionRecord> = emptyList(),
) {
    companion object {
        const val FORMAT = "plyground-positions"
    }
}

/** One position in a [PositionsFile]. */
@Serializable
data class PositionRecord(
    /** The player who decides is X; with [doubled] O has doubled them (the XGID is O's cube decision). */
    val xgid: String,
    val doubled: Boolean = false,
    val beavers: Boolean = false,
    val note: String = "",
    val source: String = "",
    val categories: List<String> = emptyList(),
    val myAnswer: MyAnswer? = null,
    val analysis: PositionAnalysis? = null,
    val labels: List<String> = emptyList(),
    /** What was played in the game it comes from. */
    val played: MyAnswer? = null,
)

/** What filing errors did: how many went in, and the ids of those refused because My positions is full. */
data class Filed(val added: Int = 0, val refused: Set<Long> = emptySet())

/** What an import did: new positions, and those left out because My positions is full. */
data class Imported(val added: Int, val refused: Int)

/** What an imported file holds, before the player picks the categories to bring in. */
data class ImportPreview(
    val positions: List<PositionRecord>,
    /** The file's categories; positions without one go to the category the player names. */
    val categories: List<String>,
    /** Lines that are not positions (plain text files). */
    val skipped: Int = 0,
) {
    val uncategorized: Int get() = positions.count { it.categories.isEmpty() }
}

/** My positions: saved positions in categories, their analyses, the player's own answers and quiz results. */
class PositionsRepository(private val db: AppDatabase) {

    private val dao = db.positions()

    /** The most positions My positions takes (Settings → My positions); 0 or none = no limit. */
    var maxPositions: (suspend () -> Int)? = null

    /** How the FSRS state labels are worked out (Settings → FSRS Quiz); null = FSRS is off: positions get a grade label only. */
    var srsRules: (suspend () -> Labels.SrsRules?)? = null

    // The grade and state of every answered position, replayed once and kept until a quiz answer is written (by us, or by a
    // sync: Room tells us of every write to the table). A rebuild started before a write must not be kept: [memoryGen].
    @Volatile private var memory: Map<Long, com.boldblot.backgammonplyground.core.Fsrs.Memory>? = null
    @Volatile private var memoryGen = 0

    init {
        db.invalidationTracker.addObserver(object : androidx.room.InvalidationTracker.Observer("quiz_answers") {
            override fun onInvalidated(tables: Set<String>) = forgetMemory()
        })
    }

    private fun forgetMemory() { memoryGen++; memory = null }

    private suspend fun srsMemory(): Map<Long, com.boldblot.backgammonplyground.core.Fsrs.Memory> {
        memory?.let { return it }
        val gen = memoryGen
        val t0 = System.nanoTime()
        val rows = dao.srsAnswers()
        val built = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            rows.groupBy { it.positionId }.mapNotNull { (id, l) -> com.boldblot.backgammonplyground.core.Fsrs.memory(l.map { it.srsReview() })?.let { id to it } }.toMap()
        }
        com.boldblot.backgammonplyground.AppLog.i("Quiz grades and FSRS states: ${rows.size} answers, ${built.size} positions, ${(System.nanoTime() - t0) / 1_000_000} ms")
        if (gen == memoryGen) memory = built
        return built
    }

    /** [list] with the grade and FSRS state labels its positions have now (never stored: see [Labels.isQuizDerived]). */
    private suspend fun withSrs(list: List<SavedPosition>): List<SavedPosition> {
        if (list.isEmpty()) return list
        val m = srsMemory()
        val rules = srsRules?.invoke()
        val now = System.currentTimeMillis()
        return list.map { sp -> sp.copy(labels = sp.labels + Labels.srs(m[sp.id], rules, now, counted = sp.entity.quizRight + sp.entity.quizWrong + sp.entity.quizNeutral > 0).map { it.name }) }
    }

    private suspend fun withSrs(sp: SavedPosition?): SavedPosition? {
        sp ?: return null
        val rules = srsRules?.invoke()
        val m = srsOf(sp.id)?.let { com.boldblot.backgammonplyground.core.Fsrs.Memory(it.first, it.second) }
        return sp.copy(labels = sp.labels + Labels.srs(m, rules, System.currentTimeMillis(), counted = sp.entity.quizRight + sp.entity.quizWrong + sp.entity.quizNeutral > 0).map { it.name })
    }

    suspend fun activeCount(): Int = dao.activeCount()

    /** Whether a position not yet in My positions would be refused. */
    suspend fun isFull(): Boolean = !takes(null, dao.activeCount(), maxPositions?.invoke() ?: 0)

    private fun decode(e: PositionEntity): SavedPosition? = runCatching {
        val p = StudyPosition.stored(e.xgid, e.doubled, e.beavers)
        val a = e.analysis?.let { AppJson.decodeFromString<PositionAnalysis>(it).withRecordedEngine() }
        SavedPosition(
            e, p, a, e.myAnswer?.let { AppJson.decodeFromString<MyAnswer>(it) },
            (storedLabels(e.labels)?.let { Labels.withDmp(it, p.setup.matchLength, p.setup.score, p.setup.crawford) } ?: autoLabels(p, a)) +
                Labels.idKey(com.boldblot.backgammonplyground.core.PositionTags.of(e.id)) +
                listOfNotNull(e.lastTrend?.takeIf { Labels.isTrend(it) }),
            played = e.played?.let { AppJson.decodeFromString<MyAnswer>(it) } ?: playedFromAnalysis(a),
            lastAnswer = e.lastAnswer?.let { runCatching { AppJson.decodeFromString<MyAnswer>(it) }.getOrNull() },
        )
    }.getOrNull()

    /** Positions added from the blunder list before schema 4: the game's analysis knows the play made. */
    private fun playedFromAnalysis(a: PositionAnalysis?): MyAnswer? {
        val c = a?.checker?.takeIf { a.label == GAME_ANALYSIS } ?: return null
        return c.candidates.getOrNull(c.playedIndex)?.let { MyAnswer(move = it.move) }
    }

    suspend fun setPlayed(id: Long, played: MyAnswer?) {
        val e = dao.position(id) ?: return
        dao.update(e.copy(played = played?.let { AppJson.encodeToString(it) }))
    }

    /** The labels a position gets from what it is: [p] and its analysis [a] (no error size, no owner). */
    fun autoLabels(p: StudyPosition, a: PositionAnalysis?): Set<String> {
        val best = a?.checker?.candidates?.firstOrNull()
        return Labels.of(
            p.board, cubeDecision = !p.isChecker, doubled = p.doubled, matchLength = p.setup.matchLength, score = p.setup.score,
            crawford = p.setup.crawford, moves = listOfNotNull(best?.move), probs = best?.probs ?: a?.cube?.probs,
        ).mapTo(HashSet()) { it.name }
    }

    suspend fun setLabels(id: Long, labels: Set<String>) = dao.setLabels(id, encodeLabels(labels))

    /** Renames the player's own label [from] to [to] on every position. */
    suspend fun renameLabel(from: String, to: String) = editLabels { it.map { k -> if (k == Labels.myKey(from)) Labels.myKey(to) else k }.toSet() }

    /** Removes the player's own label [name] from every position. */
    suspend fun deleteLabel(name: String) = editLabels { it - Labels.myKey(name) }

    private suspend fun editLabels(change: (Set<String>) -> Set<String>) {
        for (r in dao.allLabels()) {
            val old = storedLabels(r.labels) ?: continue
            val new = change(old)
            if (new != old) dao.setLabels(r.id, encodeLabels(new))
        }
    }

    // ---- folders linked to the blunder list ------------------------------------------------------

    /** The folder linked to [filter], created (named after it) if [create] and there is none. */
    suspend fun linkedFolder(filter: Set<String>, create: Boolean): Long? {
        val key = Labels.encode(filter)
        dao.categories().firstOrNull { it.filter == key }?.let { return it.id }
        if (!create) return null
        val sort = (dao.categories().maxOfOrNull { it.sort } ?: 0) + 1
        return dao.insertCategory(CategoryEntity(name = Labels.folderName(filter), sort = sort, filter = key))
    }

    suspend fun setAutoAdd(id: Long, on: Boolean) = dao.setAutoAdd(id, on)

    /**
     * The Favourites folder, which the star puts positions in: an ordinary folder that the player can't rename
     * or delete. One of that name without a filter (a restored backup, the player's own) becomes it.
     */
    suspend fun favouritesFolder(create: Boolean): Long? {
        val cats = dao.categories()
        cats.firstOrNull { it.filter == FAVOURITES }?.let { return it.id }
        cats.firstOrNull { it.filter == null && it.name.equals(FAVOURITES_NAME, ignoreCase = true) }?.let {
            dao.setCategoryFilter(it.id, FAVOURITES)
            return it.id
        }
        if (!create) return null
        val sort = (cats.maxOfOrNull { it.sort } ?: 0) + 1
        return dao.insertCategory(CategoryEntity(name = FAVOURITES_NAME, sort = sort, filter = FAVOURITES))
    }

    suspend fun isFavourite(id: Long): Boolean = favouritesFolder(create = false)?.let { it in dao.categoriesOf(id) } == true

    /** Stars position [id] or takes the star off. A starred position never stays in Learned. */
    suspend fun setFavourite(id: Long, on: Boolean) {
        if (on) {
            dao.link(PositionCategoryEntity(id, favouritesFolder(create = true)!!))
            dao.setLearned(id, null)
        } else {
            favouritesFolder(create = false)?.let { dao.unlink(id, it) }
        }
    }

    /** The Checker and Cube folders new errors are sorted into ([fileErrors]): not autofilters. */
    fun isSortFolder(filter: String?): Boolean =
        filter == Labels.encode(setOf(AutoLabel.CHECKER.name)) || filter == Labels.encode(setOf(AutoLabel.CUBE.name))

    /** A new autofilter: folder [name] that takes every new error passing [filter] ([Labels.matches]). */
    suspend fun addAutofilter(name: String, filter: Set<String>): Long {
        val sort = (dao.categories().maxOfOrNull { it.sort } ?: 0) + 1
        return dao.insertCategory(CategoryEntity(name = name.trim(), sort = sort, filter = Labels.encode(filter), autoAdd = true))
    }

    /** Ends autofilter [id]: its folder stays, as an ordinary folder. */
    suspend fun removeAutofilter(id: Long) = dao.unlinkFolder(id)

    /**
     * Files [errors] in My positions: in no folder, or ([split]) checker plays in Checker and cube
     * decisions in Cube (each folder made if missing). Returns how many were added.
     */
    suspend fun fileErrors(errors: List<SavedBlunder>, split: Boolean, jacoby: suspend (Long) -> Boolean): Filed {
        if (!split) return addBlunders(errors, UNCATEGORIZED, jacoby)
        var added = 0
        val refused = mutableSetOf<Long>()
        for (kind in listOf(AutoLabel.CHECKER, AutoLabel.CUBE)) {
            val list = errors.filter { kind.name in it.labels }
            if (list.isEmpty()) continue
            val id = linkedFolder(setOf(kind.name), create = true) ?: continue
            val filed = addBlunders(list, id, jacoby)
            added += filed.added
            refused += filed.refused
        }
        return Filed(added, refused)
    }

    /**
     * 0.7.4, for the testers' phones; remove before the production release. Renames "Checker
     * blunders" and "Cube blunders" to "Checker" and "Cube" (only names the player left as they
     * were), and ends their collecting switches. Returns whether one of them was collecting (the
     * player then gets automatic filing into them).
     */
    suspend fun migrateFolders074(): Boolean {
        var collecting = false
        for (c in dao.categories()) {
            if (!isSortFolder(c.filter)) continue
            when (c.name) {
                "Checker blunders" -> dao.renameCategory(c.id, "Checker")
                "Cube blunders" -> dao.renameCategory(c.id, "Cube")
            }
            if (c.autoAdd) {
                collecting = true
                dao.setAutoAdd(c.id, false)
            }
        }
        return collecting
    }

    /**
     * Adds [blunders] to folder [folderId] with their labels and the game's analysis; those already
     * there are left as they are. Returns how many were added to the folder, and which were refused (My positions full).
     */
    suspend fun addBlunders(blunders: List<SavedBlunder>, folderId: Long, jacoby: suspend (Long) -> Boolean): Filed {
        // [UNCATEGORIZED]: no folder; then a position already anywhere in My positions is skipped.
        val inFolder = (if (folderId == UNCATEGORIZED) dao.all() else dao.inCategory(folderId)).map { it.xgid to it.doubled }.toHashSet()
        var added = 0
        val refused = mutableSetOf<Long>()
        for (b in blunders) {
            val p = StudyPosition.of(b.decision, b.entity.matchLength, jacoby(b.entity.matchId)) ?: continue
            if ((p.xgid to p.doubled) in inFolder) continue
            val d = b.decision
            val analysis = if (d.checker != null || d.cubeEval != null) {
                PositionAnalysis(checker = d.checker, cube = d.cubeEval, label = GAME_ANALYSIS)
            } else null
            if (save(p, "Blunder list", "", listOf(folderId), analysis, labels = b.labels, played = MyAnswer.played(d)) == NOT_SAVED) {
                refused += b.entity.id
                continue
            }
            inFolder += p.xgid to p.doubled
            added++
        }
        return Filed(added, refused)
    }

    suspend fun categories(): List<CategoryCount> = dao.categories()

    suspend fun uncategorizedCount(): Int = dao.uncategorized()

    /** Positions of category [categoryId]; null = all, -1 = those in no category. */
    suspend fun positions(categoryId: Long?): List<SavedPosition> = when (categoryId) {
        null -> dao.all()
        UNCATEGORIZED -> dao.uncategorizedPositions()
        else -> dao.inCategory(categoryId)
    }.mapNotNull(::decode).let { withSrs(it) }

    /** The positions of [categoryIds] (each once; [UNCATEGORIZED] for those in none). */
    suspend fun positionsIn(categoryIds: Collection<Long>): List<SavedPosition> {
        val list = dao.inCategories(categoryIds.filter { it != UNCATEGORIZED }).toMutableList()
        if (UNCATEGORIZED in categoryIds) list += dao.uncategorizedPositions()
        return withSrs(list.distinctBy { it.id }.mapNotNull(::decode))
    }

    suspend fun position(id: Long): SavedPosition? = withSrs(dao.position(id)?.let(::decode))

    suspend fun categoriesOf(id: Long): List<Long> = dao.categoriesOf(id)

    suspend fun createCategory(name: String): Long {
        val sort = (dao.categories().maxOfOrNull { it.sort } ?: 0) + 1
        return dao.insertCategory(CategoryEntity(name = name.trim(), sort = sort))
    }

    suspend fun renameCategory(id: Long, name: String) = dao.renameCategory(id, name.trim())

    /** Deletes a category; its positions stay (in their other categories, or in none). */
    suspend fun deleteCategory(id: Long) {
        dao.unlinkCategory(id)
        dao.deleteCategory(id)
    }

    /** Moves a category one place up ([by] -1) or down (+1). */
    suspend fun moveCategory(id: Long, by: Int) {
        val list = dao.categories().toMutableList()
        val i = list.indexOfFirst { it.id == id }
        val j = i + by
        if (i < 0 || j !in list.indices) return
        list.add(j, list.removeAt(i))
        list.forEachIndexed { k, c -> if (c.sort != k) dao.setSort(c.id, k) }
    }

    /**
     * Saves [p] in [categoryIds]; a position already saved (same XGID and decision) gets the
     * categories added (and [note] if it had none) instead of a copy. Returns its id, or [NOT_SAVED] when My
     * positions is full and it would be one more (a new one, or one back from Learned).
     */
    suspend fun save(
        p: StudyPosition, source: String, note: String, categoryIds: Collection<Long>, analysis: PositionAnalysis? = null, answer: MyAnswer? = null,
        /** Labels from the game (with the error's size and whose it was); null = from the position. */
        labels: Set<String>? = null,
        /** What was played in the game it comes from. */
        played: MyAnswer? = null,
    ): Long {
        val existing = dao.find(p.xgid, p.doubled)
        if (refuses(existing)) {
            AppLog.i("My positions is full (${dao.activeCount()}/${maxPositions?.invoke()}), not saved: ${p.xgid} ($source)")
            return NOT_SAVED
        }
        val id = if (existing != null) {
            val had = storedLabels(existing.labels)
            dao.update(
                existing.copy(
                    note = existing.note.ifBlank { note.trim() },
                    analysis = existing.analysis ?: analysis?.let { AppJson.encodeToString(it) },
                    myAnswer = existing.myAnswer ?: answer?.let { AppJson.encodeToString(it) },
                    labels = if (had == null && labels != null) encodeLabels(labels) else existing.labels,
                    played = existing.played ?: played?.let { AppJson.encodeToString(it) },
                    // Saved again: back out of Learned.
                    learnedAt = null,
                ),
            )
            existing.id
        } else dao.insert(
            PositionEntity(
                xgid = p.xgid, doubled = p.doubled, beavers = p.beavers, note = note.trim(), source = source,
                savedAt = System.currentTimeMillis(),
                analysis = analysis?.let { AppJson.encodeToString(it) }, myAnswer = answer?.let { AppJson.encodeToString(it) },
                labels = labels?.let { encodeLabels(it) } ?: "",
                played = played?.let { AppJson.encodeToString(it) },
            ),
        )
        categoryIds.filter { it != UNCATEGORIZED }.forEach { dao.link(PositionCategoryEntity(id, it)) }
        return id
    }

    private suspend fun refuses(existing: PositionEntity?): Boolean =
        !takes(existing, dao.activeCount(), maxPositions?.invoke() ?: 0)

    /** Marks every analysis in My positions obsolete (not those read from other programs' files); returns how many changed. */
    suspend fun markAllObsolete(): Int {
        var n = 0
        for (e in dao.all()) {
            val a = e.analysis?.let { runCatching { AppJson.decodeFromString<PositionAnalysis>(it) }.getOrNull() } ?: continue
            val marked = a.markedObsolete() ?: continue
            dao.update(e.copy(analysis = AppJson.encodeToString(marked)))
            n++
        }
        return n
    }

    suspend fun setAnalysis(id: Long, a: PositionAnalysis) {
        val e = dao.position(id) ?: return
        dao.update(e.copy(analysis = AppJson.encodeToString(a)))
    }

    suspend fun setAnswer(id: Long, a: MyAnswer?) {
        val e = dao.position(id) ?: return
        dao.update(e.copy(myAnswer = a?.let { AppJson.encodeToString(it) }))
    }

    suspend fun setNote(id: Long, note: String) {
        val e = dao.position(id) ?: return
        dao.update(e.copy(note = note.trim()))
    }

    /**
     * The quiz answer [answer] to position [id] with its [verdict], counted (a neutral one moves neither the right
     * nor the missed count); [trend] is how it compares with the answer before. The position as it is now.
     */
    suspend fun setResult(id: Long, verdict: QuizVerdict, answer: MyAnswer? = null, trend: AutoLabel? = null): PositionEntity? {
        val e = dao.position(id) ?: return null
        val updated = counted(e, verdict, 1).copy(
            lastRight = verdict == QuizVerdict.RIGHT, lastNeutral = verdict == QuizVerdict.NEUTRAL,
            lastAnswer = answer?.let { AppJson.encodeToString(it) } ?: e.lastAnswer, lastTrend = trend?.name,
        )
        dao.update(updated)
        return updated
    }

    /** Keeps a quiz answer for the quiz statistics; returns its row, which an override of the grade names. */
    suspend fun recordAnswer(
        id: Long, verdict: QuizVerdict, error: Float, cube: Boolean, match: Boolean, at: Long = System.currentTimeMillis(),
        answer: com.boldblot.backgammonplyground.core.MyAnswer? = null, thinkMs: Long? = null,
        autoRating: com.boldblot.backgammonplyground.core.Fsrs.Rating? = null,
    ): Long =
        dao.insertAnswer(QuizAnswerEntity(at = at, positionId = id, verdict = verdict.name, error = error, cube = cube, match = match, answer = answer?.let { AppJson.encodeToString(it) }, thinkMs = thinkMs, autoRating = autoRating?.name))
            .also { forgetMemory() }

    /** The player's grade for answer [answerId] (null = back to the automatic one). */
    suspend fun setRating(answerId: Long, rating: com.boldblot.backgammonplyground.core.Fsrs.Rating?) {
        dao.setAnswerRating(answerId, rating?.name)
        forgetMemory()
    }

    /** The quiz answers kept for position [id], oldest first, each with the answer when it was recorded (0.9.27 on). */
    suspend fun answersOf(id: Long): List<Pair<QuizAnswerEntity, com.boldblot.backgammonplyground.core.MyAnswer?>> =
        dao.quizAnswersOf(id).map { e -> e to e.answer?.let { runCatching { AppJson.decodeFromString<com.boldblot.backgammonplyground.core.MyAnswer>(it) }.getOrNull() } }

    suspend fun quizAnswers(): List<QuizAnswerEntity> = dao.quizAnswers()

    /**
     * The spaced repetition state of every position with quiz answers, replayed from the answers (0.11.0): nothing is
     * stored but the answers, so the phone and the desktop agree, and a position put back from Learned goes on where it was.
     */
    suspend fun srsStates(): Map<Long, com.boldblot.backgammonplyground.core.Fsrs.CardState> = srsMemory().mapValues { it.value.state }

    /** Every position's quiz answers as the scheduler sees them (not the answers themselves), for the states and the statistics. */
    suspend fun srsReviews(): Map<Long, List<com.boldblot.backgammonplyground.core.Fsrs.Review>> {
        val rows = dao.srsAnswers()
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { rows.groupBy({ it.positionId }) { it.srsReview() } }
    }

    /** The ids of the positions in My positions (not Learned). */
    suspend fun activeIds(): Set<Long> = dao.activePositionIds().toSet()

    /** The state of position [id] after its answers, and the grade of answer [answerId] (the last one when it is not found). */
    suspend fun srsOf(id: Long, answerId: Long? = null): Pair<com.boldblot.backgammonplyground.core.Fsrs.CardState, com.boldblot.backgammonplyground.core.Fsrs.Rating>? {
        val rows = dao.quizAnswersOf(id)
        val state = com.boldblot.backgammonplyground.core.Fsrs.replay(rows.map { it.srsReview() }) ?: return null
        val row = rows.firstOrNull { it.id == answerId } ?: rows.last()
        return state to com.boldblot.backgammonplyground.core.Fsrs.rate(row.srsReview())
    }

    suspend fun folderLinks(): List<FolderLink> = dao.folderLinks()

    /** A saved position by id (null when it is gone). */
    suspend fun savedPosition(id: Long): SavedPosition? = withSrs(dao.position(id)?.let(::decode))

    /** The last quiz answer to position [id] turned out [to] instead of [from] (analyzed again): one count moves over. */
    suspend fun fixResult(id: Long, from: QuizVerdict, to: QuizVerdict): PositionEntity? {
        val e = dao.position(id) ?: return null
        val updated = counted(counted(e, from, -1), to, 1).copy(
            lastRight = to == QuizVerdict.RIGHT, lastNeutral = to == QuizVerdict.NEUTRAL,
        )
        dao.update(updated)
        return updated
    }

    private fun counted(e: PositionEntity, verdict: QuizVerdict, by: Int): PositionEntity = e.withQuizCount(verdict, by)

    suspend fun setCategories(id: Long, categoryIds: Collection<Long>) {
        dao.unlinkPosition(id)
        categoryIds.filter { it != UNCATEGORIZED }.forEach { dao.link(PositionCategoryEntity(id, it)) }
    }

    /** Puts positions [ids] in the folders [folderIds] too (copy to folder); the folders they are in stay. */
    suspend fun addToFolders(ids: Collection<Long>, folderIds: Collection<Long>) {
        val to = folderIds.filter { it != UNCATEGORIZED }
        ids.forEach { id -> to.forEach { dao.link(PositionCategoryEntity(id, it)) } }
    }

    /** [addToFolders], then out of folder [from] (null: not looking at one folder); their other folders stay. */
    suspend fun moveToFolders(ids: Collection<Long>, from: Long?, folderIds: Collection<Long>) {
        val to = folderIds.filter { it != UNCATEGORIZED }
        if (to.isEmpty()) return
        addToFolders(ids, to)
        if (from != null && from != UNCATEGORIZED && from !in to) removeFromFolder(ids, from)
    }

    /** Takes positions [ids] out of folder [folderId]; they stay in My positions. */
    suspend fun removeFromFolder(ids: Collection<Long>, folderId: Long) = ids.forEach { dao.unlink(it, folderId) }

    suspend fun remove(id: Long) {
        dao.unlinkPosition(id)
        dao.deletePosition(id)
    }

    /**
     * Moves position [id] into Learned (out of the quiz and the folders, which it keeps for [unlearn]);
     * Learned keeps the newest [keep], the older ones are deleted.
     */
    suspend fun learn(id: Long, keep: Int) {
        dao.setLearned(id, System.currentTimeMillis())
        trimLearned(keep)
    }

    /** My positions (not in Learned, not favourites) whose quiz balance is at least [min]: the ones a lower threshold would have moved. */
    suspend fun atBalance(min: Int): List<SavedPosition> {
        val favourites = favouritesFolder(create = false)
        return positions(null).filter { it.quizBalance >= min && (favourites == null || favourites !in dao.categoriesOf(it.id)) }
    }

    /** Moves the positions [atBalance] to Learned (or deletes them when [toLearned] is off); returns how many. */
    suspend fun settleAtBalance(min: Int, toLearned: Boolean, keep: Int): Int {
        val list = atBalance(min)
        list.forEach { if (toLearned) learn(it.id, keep) else remove(it.id) }
        return list.size
    }

    /** Learned positions, the newest first. */
    suspend fun learned(): List<SavedPosition> = withSrs(dao.learned().mapNotNull(::decode))

    /** Puts Learned positions [ids] back in My positions, in the folders they were in. */
    suspend fun unlearn(ids: Collection<Long>, resetCounters: Boolean = false) = ids.forEach { id ->
        dao.setLearned(id, null)
        if (resetCounters) dao.position(id)?.let { dao.update(it.copy(quizRight = 0, quizWrong = 0, quizNeutral = 0)) }
    }

    /** Trims Learned to its newest [keep] (after the setting changes); returns how many were deleted. */
    suspend fun trimLearned(keep: Int): Int {
        val old = dao.learned().drop(keep.coerceAtLeast(0))
        // This device's limit: not a deletion for a synced device.
        old.forEach { db.sync().dropPosition(it.id) }
        return old.size
    }

    /** Deletes position [id] (from My positions and all its folders) and returns what [restore] needs to undo it. */
    suspend fun removeForUndo(id: Long): DeletedPosition? {
        val e = dao.position(id) ?: return null
        val folders = dao.categoriesOf(id)
        remove(id)
        return DeletedPosition(e, folders)
    }

    /** Puts back a position deleted by [removeForUndo], with its folders that still exist. */
    suspend fun restore(d: DeletedPosition) {
        if (dao.position(d.entity.id) != null) return
        dao.insert(d.entity)
        val existing = dao.categories().map { it.id }.toSet()
        d.folders.filter { it in existing }.forEach { dao.link(PositionCategoryEntity(d.entity.id, it)) }
    }

    /** Deletes the positions [ps] that came from New errors (source "Blunder list"); returns how many. */
    suspend fun removeFiled(ps: Collection<StudyPosition>): Int {
        var n = 0
        for (p in ps) {
            val e = dao.find(p.xgid, p.doubled) ?: continue
            if (e.source != "Blunder list") continue
            remove(e.id)
            n++
        }
        return n
    }

    /** Deletes every position; folders, autofilters and labels stay. */
    suspend fun removeAll() {
        dao.unlinkAll()
        dao.deleteAllPositions()
    }

    // ---- files --------------------------------------------------------------------------------

    /**
     * The positions of [categoryIds] (or just [positionIds]) as plain text, one XGID per line ([exportText]): the
     * positions only, no analysis, notes or answers. PlyGround, XG and other programs read the lines back.
     */
    suspend fun export(categoryIds: Collection<Long>, positionIds: Collection<Long> = emptyList()): String {
        val list = if (positionIds.isNotEmpty()) positionIds.mapNotNull { dao.position(it) } else {
            val l = dao.inCategories(categoryIds.filter { it != UNCATEGORIZED }).toMutableList()
            if (UNCATEGORIZED in categoryIds) l += dao.uncategorizedPositions()
            l.distinctBy { it.id }
        }
        return exportText(list.map { Triple(it.xgid, it.doubled, it.beavers) }).also {
            AppLog.i("My positions export: ${list.size} positions as XGIDs (${it.length} characters)")
        }
    }

    /** Reads a [PositionsFile], or plain text with one XGID or GNU ID per line. */
    fun preview(text: String): ImportPreview {
        val t = text.trim()
        if (t.startsWith("{")) {
            val f = AppJson.decodeFromString<PositionsFile>(t)
            require(f.format == PositionsFile.FORMAT) { "This is not a Backgammon PlyGround positions file." }
            val ok = f.positions.filter { runCatching { StudyPosition.stored(it.xgid, it.doubled, it.beavers) }.isSuccess }
            return ImportPreview(ok, (f.categories + ok.flatMap { it.categories }).distinct(), f.positions.size - ok.size)
        }
        var skipped = 0
        val list = t.lines().filter { it.isNotBlank() }.mapNotNull { line ->
            runCatching { StudyPosition.parse(line) }.getOrNull()?.let { PositionRecord(xgid = it.xgid, doubled = it.doubled) }
                ?: run { skipped++; null }
        }
        return ImportPreview(list, emptyList(), skipped)
    }

    /**
     * Imports [preview]'s positions in [categories] (the file's names to bring in); positions in
     * none of the file's categories go to [otherCategory] (created if needed; null = none).
     * Returns how many positions were new, and how many were left out because My positions is full.
     */
    suspend fun import(preview: ImportPreview, categories: Set<String>, otherCategory: String?): Imported {
        val ids = HashMap<String, Long>()
        dao.categories().forEach { ids[it.name] = it.id }
        suspend fun categoryId(name: String): Long = ids.getOrPut(name) { createCategory(name) }
        var added = 0
        var refused = 0
        for (r in preview.positions) {
            val inFile = r.categories.filter { it in categories }
            if (r.categories.isNotEmpty() && inFile.isEmpty()) continue
            val target = if (r.categories.isEmpty()) listOfNotNull(otherCategory?.takeIf { it.isNotBlank() }) else inFile
            val p = runCatching { StudyPosition.stored(r.xgid, r.doubled, r.beavers) }.getOrNull() ?: continue
            val existing = dao.find(p.xgid, p.doubled)
            // Checked before the folders are made, so a refused position leaves none behind.
            if (refuses(existing)) { refused++; continue }
            if (existing == null) added++
            save(p, r.source.ifBlank { "Imported" }, r.note, target.map { categoryId(it) }, r.analysis, r.myAnswer, r.labels.toSet().takeIf { it.isNotEmpty() }, r.played)
        }
        if (refused > 0) AppLog.i("Import: $refused positions left out, My positions is full (limit ${maxPositions?.invoke()})")
        return Imported(added, refused)
    }

    companion object {
        /** [save]'s answer when My positions is full. */
        const val NOT_SAVED = -2L

        /**
         * Whether My positions with [count] positions and a limit of [max] (0 = none) takes a save of [existing]
         * (the stored row, null = not saved yet): one already counted always, a new or Learned one only below the limit.
         */
        fun takes(existing: PositionEntity?, count: Int, max: Int): Boolean =
            existing != null && existing.learnedAt == null || max <= 0 || count < max

        /** What the player is told when a save is refused. */
        fun fullText(max: Int): String = "My positions is full ($max). Raise the limit in Settings → My positions."

        /** Stands for "in no category" in lists and quizzes. */
        const val UNCATEGORIZED = -1L

        /** [CategoryEntity.filter] of the Favourites folder ([favouritesFolder]). */
        const val FAVOURITES = "favourites"
        private const val FAVOURITES_NAME = "Favourites"

        /** The analysis label of positions added from the blunder list (the game's own analysis). */
        const val GAME_ANALYSIS = com.boldblot.backgammonplyground.core.GAME_ANALYSIS_LABEL

        /**
         * The export's text: one XGID per line for each stored (xgid, doubled, beavers), with the double on offer for
         * a take or pass (as Analyze Position gets it). Positions only: evaluations never leave the app in bulk.
         */
        fun exportText(positions: List<Triple<String, Boolean, Boolean>>): String =
            positions.mapNotNull { (xgid, doubled, beavers) ->
                runCatching { PositionSeries.analyzeId(StudyPosition.stored(xgid, doubled, beavers)) }.getOrNull()
            }.joinToString("\n", postfix = "\n")

        /** Stored when the player took every label off ("" = never set: the labels come from the position). */
        private const val NO_LABELS = "-"

        fun encodeLabels(labels: Set<String>): String =
            labels.filterNot { Labels.isId(it) || Labels.isQuizDerived(it) }.toSet().let { if (it.isEmpty()) NO_LABELS else Labels.encode(it) }

        /** The stored labels, or null if they were never set. */
        fun storedLabels(text: String): Set<String>? = when (text) {
            "" -> null
            NO_LABELS -> emptySet()
            else -> Labels.decode(text)
        }

    }
}

/** [this] with [by] more (or fewer) quiz answers of [verdict]: a neutral one moves neither the right nor the missed count. */
internal fun PositionEntity.withQuizCount(verdict: QuizVerdict, by: Int): PositionEntity = when (verdict) {
    QuizVerdict.RIGHT -> copy(quizRight = (quizRight + by).coerceAtLeast(0))
    QuizVerdict.NEUTRAL -> copy(quizNeutral = (quizNeutral + by).coerceAtLeast(0))
    QuizVerdict.WRONG -> copy(quizWrong = (quizWrong + by).coerceAtLeast(0))
}

/** A quiz answer as the spaced repetition scheduler sees it (0.11.0). */
fun QuizAnswerEntity.srsReview() =
    com.boldblot.backgammonplyground.core.Fsrs.Review(
        at, verdict, com.boldblot.backgammonplyground.core.Fsrs.Rating.of(rating), com.boldblot.backgammonplyground.core.Fsrs.Rating.of(autoRating),
    )

fun SrsAnswer.srsReview() =
    com.boldblot.backgammonplyground.core.Fsrs.Review(
        at, verdict, com.boldblot.backgammonplyground.core.Fsrs.Rating.of(rating), com.boldblot.backgammonplyground.core.Fsrs.Rating.of(autoRating),
    )
