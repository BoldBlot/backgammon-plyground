package com.boldblot.backgammonplyground.data

import androidx.room.withTransaction
import com.boldblot.backgammonplyground.data.sync.Kind
import com.boldblot.backgammonplyground.data.sync.SyncTimeEntity
import com.boldblot.backgammonplyground.data.sync.noteField
import com.boldblot.backgammonplyground.core.LuckFill
import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.core.Blunders
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.DiceTotals
import com.boldblot.backgammonplyground.core.Elo
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.MistakeRate
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.GameState
import com.boldblot.backgammonplyground.core.GameSummary
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.MatImport
import com.boldblot.backgammonplyground.core.turned
import com.boldblot.backgammonplyground.core.MatchRules
import com.boldblot.backgammonplyground.core.MatchState
import com.boldblot.backgammonplyground.core.PerformanceTotals
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.core.Summaries
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.WinType
import com.boldblot.backgammonplyground.core.XgRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

enum class MatchTypeFilter(val label: String) { ALL("All"), MATCHES("Matches"), MONEY("Unlimited") }

enum class PeriodFilter(val label: String, val days: Int?, val xp: Int? = null) {
    ALL("All time", null),
    DAYS_30("30 days", 30),
    DAYS_7("7 days", 7),
    LAST_100_XP("Last 100 XP", null, xp = 100),
    LAST_500_XP("Last 500 XP", null, xp = 500),
}

data class StatsFilter(
    val type: MatchTypeFilter = MatchTypeFilter.ALL,
    val period: PeriodFilter = PeriodFilter.ALL,
)

/** PR of one finished match / session: total, checker play and cube (null without such decisions). */
data class PrPoint(
    val time: Long,
    val pr: Double,
    val checkerPr: Double?,
    val cubePr: Double?,
    val length: Int,
    val totals: PerformanceTotals? = null,
)

data class StatsReport(
    val matchesPlayed: Int,
    val matchesWon: Int,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val gammonsWon: Int,
    val gammonsLost: Int,
    val backgammonsWon: Int,
    val backgammonsLost: Int,
    val moneyGames: Int,
    val moneyPointsWon: Int,
    val moneyPointsLost: Int,
    val human: PerformanceTotals,
    val cpu: PerformanceTotals,
    val humanDice: DiceTotals,
    val cpuDice: DiceTotals,
    /** Rating is global (not filtered). */
    val elo: Double,
    val eloHistory: List<Pair<Long, Double>>,
    val experience: Int,
    /** PR of each finished match/session in the filter, oldest first. */
    val prHistory: List<PrPoint>,
    /** Luck-adjusted results per game: match games (match-winning chance) and money games (points), over the games that have it. */
    val adjustedMatchGames: Int = 0,
    val adjustedMatchSum: Double = 0.0,
    val adjustedMoneyGames: Int = 0,
    val adjustedMoneySum: Double = 0.0,
) {
    /** NJ Backgammon / gnubg style error rate: millipoints lost per move of both players. */
    val njErrorRate: Double?
        get() {
            val moves = human.moves + cpu.moves
            return if (moves == 0) null else 1000.0 * human.totalError / moves
        }
}

/**
 * Totals of the games of one match (or money session) finished so far. [eloBefore] and
 * [eloAfter] are set once a match has been finished and rated.
 */
data class MatchReport(
    val games: Int,
    /** Games won: [human, computer]. */
    val gamesWon: List<Int>,
    val human: PerformanceTotals,
    val cpu: PerformanceTotals,
    val eloBefore: Double? = null,
    val eloAfter: Double? = null,
    /** [GameSummary.luckAdjusted] over all the games; null unless every game has it. */
    val luckAdjusted: Double? = null,
)

/** A saved blunder with its decision decoded. */
data class SavedBlunder(val entity: BlunderEntity, val decision: DecisionRecord) {
    /** Its labels' keys (all of them; Settings may hide some). */
    val labels: Set<String> by lazy {
        Labels.of(decision, entity.matchLength, entity.opponent.takeUnless { Opponent.isWatched(entity.cpuLevel) }).mapTo(HashSet()) { it.name }.also { if (entity.marked) it += AutoLabel.MARKED.name }
    }
}

class Repository(private val db: AppDatabase) {

    private val dao = db.matches()

    /** Called with each blunder newly added to the list (linked folders that add new blunders at once). */
    var onNewBlunder: (suspend (SavedBlunder) -> Unit)? = null

    /** Settings → My positions: marked decisions go through the automatic filing once analyzed. */
    var fileMarked: (suspend () -> Boolean)? = null

    suspend fun createMatch(rules: MatchRules, level: CpuLevel, mistakes: MistakeRate?, engine: EngineKind = EngineKind.PURETD): Long = dao.insertMatch(
        MatchEntity(
            startedAt = System.currentTimeMillis(), length = rules.length, cpuLevel = Opponent.key(level, mistakes, engine),
            useCube = rules.useCube, jacoby = rules.jacoby, crawford = rules.crawford,
        ),
    ).also { enforceLibraryLimit() }

    /** The most games the Match Library keeps (Settings → Data and help); 0 or none = no limit. */
    var libraryMax: (suspend () -> Int)? = null

    /**
     * Deletes the oldest finished matches beyond the Match Library's limit (a match in progress is never deleted).
     * Their saved positions and errors stay. Returns how many went.
     */
    suspend fun enforceLibraryLimit(): Int {
        val max = libraryMax?.invoke()?.takeIf { it > 0 } ?: return 0
        val old = matchesOverLimit(dao.history(), max)
        // This device's limit: not a deletion for a synced device.
        old.forEach { db.sync().dropMatch(it.id) }
        return old.size
    }

    // ---- match in progress -----------------------------------------------------

    suspend fun saveCurrent(m: MatchState) = dao.saveCurrent(CurrentMatchEntity(json = AppJson.encodeToString(m)))

    suspend fun loadCurrent(): MatchState? = dao.current()?.let {
        runCatching { AppJson.decodeFromString<MatchState>(it.json) }.getOrNull()
    }?.let { m ->
        // A match against an engine no longer in the app (0.10.0) carries on against PureTD.
        if (!m.engine.retired) m
        else m.also { com.boldblot.backgammonplyground.AppLog.i("Match in progress against ${m.engine.label}: continues against PureTD") }
            .copy(engine = m.engine.current)
    }

    suspend fun clearCurrent() = dao.clearCurrent()

    // ---- results ---------------------------------------------------------------------

    /** Stores a finished game. [m] still contains the finished game and the score before it. */
    suspend fun saveFinishedGame(m: MatchState, summary: GameSummary) {
        val g = m.game
        val r = requireNotNull(g.result)
        dao.insertGame(
            GameEntity(
                matchId = m.id, number = m.gameNumber, finishedAt = System.currentTimeMillis(),
                winner = r.winner, winType = r.type.name, points = r.points,
                summary = AppJson.encodeToString(summary), record = AppJson.encodeToString(g),
                scoreBeforeHuman = m.score[0], scoreBeforeCpu = m.score[1],
            ),
        )
        val entity = dao.match(m.id) ?: return
        val newScore = m.score.toMutableList().also { it[r.winner] += r.points }
        dao.upsertMatch(entity.copy(humanScore = newScore[0], cpuScore = newScore[1], games = entity.games + 1))
    }

    /** Called when a match is finished or a money session ended (Top X per match files its errors then). */
    var onMatchFinished: (suspend (Long) -> Unit)? = null

    /** Marks the match as finished (or a money session as ended) and updates the rating. */
    /** [practice]: a practice game, whose errors aren't filed. */
    suspend fun finishMatch(m: MatchState, abandoned: Boolean = false, practice: Boolean = false) {
        val entity = dao.match(m.id) ?: return
        val games = dao.games(m.id).map { AppJson.decodeFromString<GameSummary>(it.summary) }
        if (games.isEmpty()) {
            dao.deleteMatch(m.id)
            return
        }
        val human = games.fold(PerformanceTotals()) { acc, s -> acc + s.performance[0] }
        val cpu = games.fold(PerformanceTotals()) { acc, s -> acc + s.performance[1] }
        var updated = entity.copy(
            finishedAt = System.currentTimeMillis(),
            status = if (abandoned) MatchStatus.ABANDONED else MatchStatus.FINISHED,
            winner = m.winner,
            humanPerformance = AppJson.encodeToString(human),
            cpuPerformance = AppJson.encodeToString(cpu),
            humanScore = m.score[0], cpuScore = m.score[1],
        )
        if (!abandoned && m.rules.length > 0 && m.winner != null && entity.inStats) {
            val previous = dao.ratedMatchesChronological()
            val rating = previous.lastOrNull()?.eloAfter ?: Elo.START
            val experience = previous.sumOf { it.length }
            val after = Elo.update(
                rating, experience, Elo.cpuRating(m.cpuLevel, m.mistakes), m.rules.length, won = m.winner == Player.HUMAN,
            )
            updated = updated.copy(eloBefore = rating, eloAfter = after)
        }
        dao.upsertMatch(updated)
        if (!practice) onMatchFinished?.invoke(m.id)
        enforceLibraryLimit()
    }

    /** Practice games left unfinished when the app closed: started, out of the statistics, without a game, and not the match in progress ([current]). */
    suspend fun dropUnfinishedPractice(current: Long?) =
        dao.allMatches().filter { it.status == MatchStatus.IN_PROGRESS && !it.inStats && it.games == 0 && it.id != current }.forEach { dao.deleteMatch(it.id) }

    /** Whether match [id] is over (finished, ended or abandoned). */
    suspend fun matchOver(id: Long): Boolean = dao.match(id)?.let { it.status != MatchStatus.IN_PROGRESS } ?: true

    /** The errors of match [matchId] waiting in New errors (the human's). */
    suspend fun blundersOf(matchId: Long, marked: Boolean = false): List<SavedBlunder> = dao.blundersOfMatch(matchId).filter { !it.opponent && (marked || !it.marked) }.mapNotNull { e ->
        runCatching { SavedBlunder(e, AppJson.decodeFromString<DecisionRecord>(e.record)) }.getOrNull()
    }

    /** Report of the games of match [matchId] finished so far. */
    suspend fun matchReport(matchId: Long): MatchReport {
        val games = dao.games(matchId)
        val summaries = games.mapNotNull { runCatching { AppJson.decodeFromString<GameSummary>(it.summary) }.getOrNull() }
        val entity = dao.match(matchId)
        return MatchReport(
            games = games.size,
            gamesWon = listOf(games.count { it.winner == Player.HUMAN }, games.count { it.winner == Player.CPU }),
            human = summaries.fold(PerformanceTotals()) { acc, s -> acc + s.performance[0] },
            cpu = summaries.fold(PerformanceTotals()) { acc, s -> acc + s.performance[1] },
            eloBefore = entity?.eloBefore,
            eloAfter = entity?.eloAfter,
            luckAdjusted = summaries.map { it.luckAdjusted }.takeIf { a -> a.size == games.size && a.isNotEmpty() && a.all { it != null } }?.sumOf { it!! },
        )
    }

    /** Deleted matches that can still be undone ([MatchDeletions.hidden]): in no list and no statistics. */
    var hidden: () -> Set<Long> = { emptySet() }

    private suspend fun allMatches(): List<MatchEntity> = hidden().let { h -> dao.allMatches().filter { it.id !in h } }

    /** The matches that are practice games ("Play from here"). */
    suspend fun practiceMatches(): Set<Long> = dao.practiceMatches().toSet()

    suspend fun history(): List<MatchEntity> = hidden().let { h -> dao.history().filter { it.id !in h } }

    suspend fun games(matchId: Long): List<Pair<GameEntity, GameState>> =
        dao.games(matchId).mapNotNull { e ->
            runCatching { e to AppJson.decodeFromString<GameState>(e.record) }.getOrNull()
        }

    suspend fun match(id: Long): MatchEntity? = dao.match(id)

    /** Game [number] of match [matchId] with its record, or null (records cleared). */
    suspend fun savedGame(matchId: Long, number: Int): Pair<GameEntity, GameState>? =
        dao.game(matchId, number)?.let { e -> runCatching { e to AppJson.decodeFromString<GameState>(e.record) }.getOrNull() }

    /** Finished games with decisions waiting for the background analysis, oldest first. */
    suspend fun gamesWithPending(): List<GameKey> = dao.gamesWithPending()

    /**
     * Marks match [matchId]'s decisions that were not analyzed (the human's, and the computer's too
     * with [cpu]; not autofinish's) for the background analysis. Returns the games that have some.
     */
    suspend fun markForAnalysis(matchId: Long, cpu: Boolean): List<GameKey> = games(matchId).mapNotNull { (e, g) ->
        var marked = false
        val decisions = g.decisions.map { d ->
            if (!d.auto && !d.pending && d.checker == null && d.cubeEval == null && (cpu || d.player == Player.HUMAN)) {
                marked = true
                d.copy(pending = true)
            } else d
        }
        if (!marked) return@mapNotNull null
        dao.updateGame(e.copy(record = AppJson.encodeToString(g.copy(decisions = decisions))))
        GameKey(matchId, e.number)
    }

    /** Match [matchId]'s decisions waiting for the background analysis are no longer waiting. Returns how many. */
    suspend fun dropPending(matchId: Long): Int = games(matchId).sumOf { (e, g) ->
        val n = g.decisions.count { it.pending }
        if (n > 0) dao.updateGame(e.copy(record = AppJson.encodeToString(g.copy(decisions = g.decisions.map { it.copy(pending = false) }))))
        n
    }

    /** The human's errors and blunders in match [matchId]'s finished games, and the first game that has any. */
    suspend fun humanMistakes(matchId: Long): Pair<Int, Int?> {
        val games = gameSummaries(matchId)
        return games.sumOf { it.second.performance[0].mistakes } to games.firstOrNull { it.second.performance[0].mistakes > 0 }?.first?.number
    }

    /** Each finished game of match [matchId] with its stored summary (also for games whose records were cleared). */
    suspend fun gameSummaries(matchId: Long): List<Pair<GameEntity, GameSummary>> =
        dao.games(matchId).mapNotNull { e -> runCatching { e to AppJson.decodeFromString<GameSummary>(e.summary) }.getOrNull() }

    /**
     * Stores game [e] analyzed again ([g]): its record and summary, and the match's totals if the
     * match is over (statistics and PR history read both).
     */
    suspend fun saveReanalyzedGame(e: GameEntity, g: GameState, matchLength: Int): GameEntity = db.withTransaction {
        val stored = savedGame(e.matchId, e.number)?.second
        // The notes are those of the game as it is stored now: one may have been written while the search ran.
        saveGame(e, (if (stored != null && LuckFill.missing(g)) LuckFill.keep(g, stored) else g).copy(notes = stored?.notes ?: g.notes), matchLength)
    }

    /**
     * Writes [text] as the note on decision [index] of game [key] (blank removes it). For the sync a note has a time of its own
     * ([noteField]): the game doesn't count as analyzed again, so a better analysis on another device isn't replaced. Null when the game is gone.
     */
    suspend fun saveNote(key: GameKey, index: Int, text: String): GameState? = db.withTransaction {
        val (e, g) = savedGame(key.matchId, key.number) ?: return@withTransaction null
        val new = g.withNote(index, text)
        if (new.notes == g.notes) return@withTransaction g
        val sync = db.sync()
        sync.setQuiet(true)
        try {
            dao.updateGame(e.copy(record = AppJson.encodeToString(new)))
        } finally {
            sync.setQuiet(false)
        }
        sync.uidOf(Kind.GAME, e.id)?.let { sync.putTime(SyncTimeEntity(Kind.GAME, it, noteField(index), System.currentTimeMillis())) }
        new
    }

    private suspend fun saveGame(e: GameEntity, g: GameState, matchLength: Int): GameEntity {
        val updated = e.copy(record = AppJson.encodeToString(g), summary = AppJson.encodeToString(Summaries.of(g, matchLength)))
        dao.updateGame(updated)
        val m = dao.match(e.matchId) ?: return updated
        if (m.status != MatchStatus.IN_PROGRESS) {
            val summaries = dao.games(m.id).map { AppJson.decodeFromString<GameSummary>(it.summary) }
            dao.upsertMatch(
                m.copy(
                    humanPerformance = AppJson.encodeToString(summaries.fold(PerformanceTotals()) { acc, s -> acc + s.performance[0] }),
                    cpuPerformance = AppJson.encodeToString(summaries.fold(PerformanceTotals()) { acc, s -> acc + s.performance[1] }),
                ),
            )
        }
        return updated
    }

    /**
     * Stores [new] in place of decision [index] of game [key], as the game is stored now (other decisions may have been analyzed meanwhile).
     * False when that decision is no longer the one that was analyzed ([old]).
     */
    suspend fun saveDecision(key: GameKey, index: Int, old: DecisionRecord, new: DecisionRecord): Boolean = db.withTransaction {
        val (e, g) = savedGame(key.matchId, key.number) ?: return@withTransaction false
        val now = g.decisions.getOrNull(index)
        if (now == null || now.kind != old.kind || now.player != old.player || now.board != old.board || now.dice != old.dice || now.move != old.move) return@withTransaction false
        val length = dao.match(key.matchId)?.length ?: return@withTransaction false
        saveReanalyzedGame(e, g.copy(decisions = g.decisions.toMutableList().also { it[index] = new }), length)
        true
    }

    /**
     * Whom the positions [wanted] (XGID, and whether it is the answer to a double) were played against, as far as the matches in the
     * library tell: a saved position doesn't say. The opponents' keys, for [Opponent.nameMatches].
     */
    suspend fun opponentsOf(wanted: Set<Pair<String, Boolean>>): Map<Pair<String, Boolean>, Set<String>> {
        val found = HashMap<Pair<String, Boolean>, MutableSet<String>>()
        if (wanted.isEmpty()) return found
        for (m in history()) for ((_, g) in games(m.id)) for (d in g.decisions) {
            val p = StudyPosition.of(d, m.length, m.jacoby) ?: continue
            val key = p.xgid to p.doubled
            if (key in wanted) found.getOrPut(key) { HashSet() } += m.cpuLevel
        }
        return found
    }

    /** Games with rolls still without their luck (see [LuckFill]), oldest first; not those whose record was cleared. */
    suspend fun gamesMissingLuck(): List<GameKey> = dao.gamesWithoutLuckAdjusted().filter { k ->
        savedGame(k.matchId, k.number)?.let { LuckFill.missing(it.second) } == true
    }

    /**
     * Stores the luck [filled] has on game [key] as it is stored now (analysis may have gone on meanwhile), with the
     * summary and match totals. [quiet]: not a newer version for sync (older games: another device works out its own).
     */
    suspend fun saveLuck(key: GameKey, filled: GameState, matchLength: Int, quiet: Boolean) = db.withTransaction {
        val (e, stored) = savedGame(key.matchId, key.number) ?: return@withTransaction
        if (quiet) db.sync().setQuiet(true)
        try {
            saveReanalyzedGame(e, LuckFill.keep(stored, filled), matchLength)
        } finally {
            if (quiet) db.sync().setQuiet(false)
        }
    }

    /**
     * Gives the games stored before the luck-adjusted result was kept theirs, where their record has the luck of every
     * roll. Quietly for sync: another device works out its own, and this must not count as a newer version of the game.
     * Returns how many games got one.
     */
    suspend fun backfillLuckAdjusted(): Int = db.withTransaction {
        db.sync().setQuiet(true)
        var n = 0
        try {
            val lengths = HashMap<Long, Int?>()
            for (s in dao.allGameSummaries()) {
                val summary = runCatching { AppJson.decodeFromString<GameSummary>(s.summary) }.getOrNull() ?: continue
                if (summary.luckAdjusted != null) continue
                val length = lengths.getOrPut(s.matchId) { dao.match(s.matchId)?.length } ?: continue
                val e = dao.game(s.matchId, s.number) ?: continue
                val g = runCatching { AppJson.decodeFromString<GameState>(e.record) }.getOrNull() ?: continue
                val v = Summaries.luckAdjusted(g, length) ?: continue
                dao.updateGame(e.copy(summary = AppJson.encodeToString(summary.copy(luckAdjusted = v))))
                n++
            }
        } finally {
            db.sync().setQuiet(false)
        }
        n
    }

    /** Stores a saved blunder analyzed again ([d]); its error is the new one. */
    suspend fun saveReanalyzedBlunder(b: BlunderEntity, d: DecisionRecord): BlunderEntity {
        val updated = b.copy(error = (d.error ?: 0f) * XgRules.errorFactor(b.matchLength), record = AppJson.encodeToString(d))
        dao.updateBlunder(updated)
        return updated
    }

    suspend fun deleteMatch(id: Long) = dao.deleteMatchWithGames(id)

    /** Deletes all finished matches and games, and with them the statistics and rating (not the blunder list). */
    suspend fun clearMatchHistory() {
        dao.deleteAllGames()
        dao.deleteFinishedMatches()
    }

    /**
     * Deletes the move-by-move records (review, export) of the finished matches started more
     * than [olderThanDays] days ago (null = all); their results and statistics are kept and
     * they leave the History list. The blunder list keeps its own copies.
     */
    suspend fun clearGameRecords(olderThanDays: Int?) {
        val before = olderThanDays?.let { System.currentTimeMillis() - it * 86_400_000L } ?: Long.MAX_VALUE
        dao.clearRecords(before)
        withContext(Dispatchers.IO) { db.openHelper.writableDatabase.execSQL("VACUUM") }
    }

    /** Statistics and rating start again: every finished match is left out (they stay in the Match Library). */
    suspend fun clearStatistics() {
        dao.excludeFinishedFromStats()
        recomputeRatings()
    }

    /** When imported match [id] was played (null: not known); synced on its own, so its analysis doesn't count as newer. */
    suspend fun setPlayedAt(id: Long, at: Long?) = dao.setPlayedAt(id, at)

    /** The star on match [id] in the Match Library. */
    suspend fun setFavourite(id: Long, favourite: Boolean) = dao.setFavourite(id, favourite)

    /** Counts match [id] in the statistics and rating, or leaves it out. */
    suspend fun setInStats(id: Long, inStats: Boolean) {
        dao.setInStats(id, inStats)
        recomputeRatings()
    }

    /**
     * Recomputes the FIBS-formula rating along the finished matches that count, oldest first
     * (the same formula as when each match finished); matches left out get no rating.
     */
    suspend fun recomputeRatings() {
        var rating = Elo.START
        var experience = 0
        for (m in dao.finishedMatchesChronological()) {
            if (!m.inStats || m.winner == null) {
                if (m.eloBefore != null || m.eloAfter != null) dao.setRating(m.id, null, null)
                continue
            }
            val after = Elo.update(rating, experience, Opponent.rating(m.cpuLevel), m.length, won = m.winner == Player.HUMAN)
            if (m.eloBefore != rating || m.eloAfter != after) dao.setRating(m.id, rating, after)
            rating = after
            experience += m.length
        }
    }

    suspend fun clearBlunders() = dao.deleteAllBlunders()

    /** Marks the analyses of New errors and New Marked obsolete (not those read from other programs' files); returns how many changed. */
    suspend fun markBlundersObsolete(): Int {
        var n = 0
        for (e in dao.blunders(false) + dao.blunders(true)) {
            val d = runCatching { AppJson.decodeFromString<DecisionRecord>(e.record) }.getOrNull() ?: continue
            val marked = d.copy(checker = d.checker?.markedObsolete(), cubeEval = d.cubeEval?.markedObsolete())
            if (marked == d) continue
            dao.updateBlunder(e.copy(record = AppJson.encodeToString(marked)))
            n++
        }
        return n
    }

    // ---- blunder list ----------------------------------------------------------------

    /** Puts the decision the player marked (at [index] of [m]'s current game) in New Marked; analyzed later, if it isn't yet. */
    suspend fun saveMarked(m: MatchState, index: Int) {
        val rec = m.game.decisions.getOrNull(index)?.turned() ?: return
        val error = (rec.error ?: 0f) * XgRules.errorFactor(m.rules.length)
        val record = AppJson.encodeToString(rec)
        val id = dao.insertBlunder(
            BlunderEntity(
                matchId = m.id, gameNumber = m.gameNumber, decisionIndex = index, playedAt = System.currentTimeMillis(),
                matchLength = m.rules.length, cpuLevel = m.opponentKey, error = error, record = record, marked = true,
            ),
        )
        if (id <= 0) dao.blunderAt(m.id, m.gameNumber, index)?.let { dao.setMarkedBlunder(it.id, error, record) }
    }

    /** Takes the mark off the decision at [index]: it leaves New Marked, and returns to New errors if it was a mistake of at least [minError]. */
    suspend fun unmarkDecision(m: MatchState, index: Int, minError: Float) {
        dao.blunderAt(m.id, m.gameNumber, index)?.takeIf { it.marked }?.let { dao.deleteBlunder(it.id) }
        saveIfBlunder(m, index, Severity.ERROR, minError)
    }

    /** Saves the decision at [index] of [m]'s current game if it is one of the human's mistakes of at least [min]. */
    suspend fun saveIfBlunder(m: MatchState, index: Int, min: Severity = Severity.BLUNDER, minError: Float = 0f) {
        val d = m.game.decisions.getOrNull(index) ?: return
        saveIfBlunder(d, m.id, m.gameNumber, index, m.rules.length, m.opponentKey, min, minError = minError)
    }

    /**
     * Saves [d] (decision [index] of game [gameNumber] of match [matchId]) if it is one of the human's
     * mistakes of at least [min]; with [opponent], the opponent's (saved from the opponent's side).
     */
    suspend fun saveIfBlunder(
        d: DecisionRecord, matchId: Long, gameNumber: Int, index: Int, matchLength: Int, opponentKey: String, min: Severity,
        opponent: Boolean = false,
        /** The weighted error it must cost at least (Settings → My positions → New errors). */
        minError: Float = 0f,
    ) {
        if (opponent == (d.player == Player.HUMAN)) return
        val rec = d.turned()
        // Marked: it waits in New Marked whatever it cost, now with its analysis.
        dao.blunderAt(matchId, gameNumber, index)?.takeIf { it.marked }?.let { e ->
            val err = rec.error ?: return
            val record = AppJson.encodeToString(rec)
            dao.setMarkedBlunder(e.id, err * XgRules.errorFactor(matchLength), record)
            // With "Include marked positions" the automatic filing sees it now it is analyzed (filed: it leaves New Marked).
            if (fileMarked?.invoke() == true) onNewBlunder?.invoke(SavedBlunder(e.copy(error = err * XgRules.errorFactor(matchLength), record = record), rec))
            return
        }
        val error = (rec.error ?: return) * XgRules.errorFactor(matchLength)
        if (!Blunders.isBlunder(rec, error, min) || error < minError) return
        val e = BlunderEntity(
            matchId = matchId, gameNumber = gameNumber, decisionIndex = index,
            playedAt = System.currentTimeMillis(), matchLength = matchLength, cpuLevel = opponentKey,
            error = error, record = AppJson.encodeToString(rec), opponent = opponent,
        )
        val id = dao.insertBlunder(e)
        if (id > 0) onNewBlunder?.invoke(SavedBlunder(e.copy(id = id), rec))
    }

    /** Removes the blunders [ids] (Clear with a filter on). */
    /** Removes errors beyond this device's limit: a synced device keeps its own. */
    suspend fun trimBlunders(ids: Collection<Long>) = ids.forEach { db.sync().dropBlunder(it) }

    suspend fun removeBlunders(ids: Collection<Long>) = ids.chunked(500).forEach { dao.deleteBlunders(it) }

    // ---- imported matches ------------------------------------------------------------

    /**
     * Stores a match read from a .mat file ([MatImport]) as a finished match, left out of the
     * statistics, with all its decisions waiting for the background analysis. [blundersBoth]:
     * the opponent's mistakes go on the blunder list too. Returns the games to analyze.
     *
     * [watched]: the user is neither player ([Opponent.watched]); the blunder list gets both players' mistakes
     * ([blundersBoth]) or none.
     *
     * [withAnalysis]: the match came from an .xg file with its own analysis ([com.boldblot.backgammonplyground.core.XgImport]).
     * Each game is kept a second time as it came, so that the file's analysis can be restored after the game
     * is analyzed again, and the mistakes it shows of at least [minError] go on the blunder list now.
     */
    suspend fun importMatch(
        im: MatImport.ImportedMatch, blundersBoth: Boolean, withAnalysis: Boolean = false, minError: Float = 0f, watched: Boolean = false,
    ): List<GameKey> {
        // Listed by when it joined the library (the Match Library is newest first).
        val started = System.currentTimeMillis()
        val opponentKey = if (watched) Opponent.watched(im.names[Player.HUMAN], im.names[Player.CPU]) else Opponent.imported(im.names[Player.CPU])
        val id = dao.insertMatch(
            MatchEntity(
                startedAt = started, finishedAt = started, length = im.rules.length, cpuLevel = opponentKey,
                useCube = im.rules.useCube, jacoby = im.rules.jacoby, crawford = im.rules.crawford,
                humanScore = im.score[0], cpuScore = im.score[1], winner = im.winner,
                status = if (im.rules.isMoney || im.winner != null) MatchStatus.FINISHED else MatchStatus.ABANDONED,
                games = im.games.size, inStats = false, imported = true, blundersBoth = blundersBoth,
                playedAt = im.startedAt,
            ),
        )
        val keys = im.games.map { g ->
            val r = requireNotNull(g.state.result)
            val summary = AppJson.encodeToString(Summaries.of(g.state, im.rules.length))
            val record = AppJson.encodeToString(g.state)
            dao.insertGame(
                GameEntity(
                    matchId = id, number = g.number, finishedAt = started, winner = r.winner, winType = r.type.name, points = r.points,
                    summary = summary, record = record, scoreBeforeHuman = g.score[0], scoreBeforeCpu = g.score[1],
                    originalRecord = record.takeIf { withAnalysis }, originalSummary = summary.takeIf { withAnalysis },
                ),
            )
            if (withAnalysis) for ((i, d) in g.state.decisions.withIndex()) {
                if (d.pending || d.error == null || !(blundersBoth || (d.player == Player.HUMAN && !watched))) continue
                saveIfBlunder(d, id, g.number, i, im.rules.length, opponentKey, Severity.ERROR, opponent = d.player != Player.HUMAN, minError = minError)
            }
            GameKey(id, g.number)
        }
        if (withAnalysis) {
            // The match's totals, which a .mat import only gets as the background analysis goes.
            val summaries = dao.games(id).map { AppJson.decodeFromString<GameSummary>(it.summary) }
            dao.match(id)?.let { m ->
                dao.upsertMatch(
                    m.copy(
                        humanPerformance = AppJson.encodeToString(summaries.fold(PerformanceTotals()) { acc, s -> acc + s.performance[0] }),
                        cpuPerformance = AppJson.encodeToString(summaries.fold(PerformanceTotals()) { acc, s -> acc + s.performance[1] }),
                    ),
                )
            }
        }
        enforceLibraryLimit()
        return keys
    }

    /** The game as it came from its .xg file; null for a game that came with no analysis of its own. */
    private fun original(e: GameEntity): GameState? =
        e.originalRecord?.let { runCatching { AppJson.decodeFromString<GameState>(it) }.getOrNull() }

    /**
     * Whether game [e] (now [g]) was analyzed again after it came from an .xg file: some decision the file
     * had analyzed carries another analysis now. Decisions the file left out do not count: PlyGround analyzes those itself.
     */
    fun reanalyzedSinceImport(e: GameEntity, g: GameState): Boolean {
        val o = original(e) ?: return false
        return com.boldblot.backgammonplyground.core.XgImport.reanalyzed(o, g)
    }

    /**
     * Puts back the analysis game [e] (now [g]) came with from its .xg file; decisions the file had not
     * analyzed keep the analysis they have now. Null when the game has no original.
     */
    suspend fun restoreOriginal(e: GameEntity, g: GameState, matchLength: Int): Pair<GameEntity, GameState>? {
        val o = original(e) ?: return null
        val restored = com.boldblot.backgammonplyground.core.XgImport.restored(o, g)
        return saveReanalyzedGame(e, restored, matchLength) to restored
    }

    /** The saved blunders that pass [filter] (label keys), in [sort] order (newest first within equal errors). */
    suspend fun blunders(sort: BlunderSort, filter: Set<String> = emptySet(), marked: Boolean = false): List<SavedBlunder> {
        val list = dao.blunders(marked).mapNotNull { e ->
            runCatching { SavedBlunder(e, AppJson.decodeFromString<DecisionRecord>(e.record)) }.getOrNull()
        }.filter { filter.isEmpty() || Labels.matches(it.labels, filter) }.let { if (marked) notInLibrary(it) else it }
        return when (sort) {
            BlunderSort.NEWEST -> list
            BlunderSort.BIGGEST -> list.sortedByDescending { it.entity.error }
        }
    }

    suspend fun removeBlunder(id: Long) = dao.deleteBlunder(id)

    /**
     * The positions of match [matchId]'s errors: its decisions of at least [min] (either player's, for
     * imported matches with both players' errors) and the errors of it still in New errors.
     */
    suspend fun errorPositions(matchId: Long, min: Severity): List<StudyPosition> {
        val m = dao.match(matchId) ?: return emptyList()
        val factor = XgRules.errorFactor(m.length)
        val fromGames = games(matchId).flatMap { (_, g) ->
            g.decisions.filter { d -> XgRules.severity((d.scoredError ?: 0f) * factor).atLeast(min) }
                .mapNotNull { d -> StudyPosition.of(d, m.length, m.jacoby) }
        }
        val waiting = dao.blundersOfMatch(matchId).filter { !it.marked }.mapNotNull { e ->
            runCatching { AppJson.decodeFromString<DecisionRecord>(e.record) }.getOrNull()?.let { StudyPosition.of(it, e.matchLength, m.jacoby) }
        }
        return (fromGames + waiting).distinctBy { it.xgid to it.doubled }
    }

    /** Deletes match [matchId]'s errors from New errors; returns how many. */
    suspend fun removeBlundersOf(matchId: Long): Int = dao.deleteBlundersOfMatch(matchId)

    /** How many errors wait in New errors. */
    suspend fun blunderCount(): Int = dao.blunderCount()

    /** How many marked positions wait in New Marked. */
    suspend fun markedCount(): Int = notInLibrary(
        dao.blunders(marked = true).mapNotNull { e -> runCatching { SavedBlunder(e, AppJson.decodeFromString<DecisionRecord>(e.record)) }.getOrNull() },
    ).size

    /** The marked decisions whose position is not in My positions yet: one a rule or a folder filed there has no business in New Marked. */
    private suspend fun notInLibrary(marked: List<SavedBlunder>): List<SavedBlunder> {
        if (marked.isEmpty()) return marked
        val keys = db.positions().all().mapTo(HashSet()) { it.xgid to it.doubled }
        val jacoby = HashMap<Long, Boolean>()
        return marked.filter { b ->
            val j = jacoby.getOrPut(b.entity.matchId) { dao.match(b.entity.matchId)?.jacoby ?: false }
            val p = com.boldblot.backgammonplyground.core.StudyPosition.of(b.decision, b.entity.matchLength, j)
            p == null || (p.xgid to p.doubled) !in keys
        }
    }

    /** Puts back a removed blunder (undo). */
    suspend fun restoreBlunder(e: BlunderEntity) {
        dao.insertBlunder(e)
    }

    // ---- statistics ------------------------------------------------------------------

    suspend fun stats(filter: StatsFilter): StatsReport {
        val since = filter.period.days?.let { System.currentTimeMillis() - it * 86_400_000L }
        val matches = allMatches().associateBy { it.id }
        val xpIds = filter.period.xp?.let { xp ->
            matchesInLastXp(matches.values.filter { it.inStats }, xp)
        }
        fun included(m: MatchEntity): Boolean {
            if (!m.inStats) return false
            if (filter.type == MatchTypeFilter.MATCHES && m.length == 0) return false
            if (filter.type == MatchTypeFilter.MONEY && m.length != 0) return false
            if (xpIds != null && m.id !in xpIds) return false
            return true
        }

        val summaries = dao.allGameSummaries()
        val agg = aggregateStats(
            matches = matches,
            summaries = summaries,
            included = ::included,
            sideOf = { Player.HUMAN },
            since = since,
            usePlayedAt = false,
        )

        val finished = matches.values.filter {
            it.status == MatchStatus.FINISHED && included(it) && (since == null || (it.finishedAt ?: 0) >= since)
        }.sortedBy { it.finishedAt }
        val realMatches = finished.filter { it.length > 0 }
        val prHistory = finished.mapNotNull { m ->
            val p = m.humanPerformance?.let { runCatching { AppJson.decodeFromString<PerformanceTotals>(it) }.getOrNull() }
            val pr = p?.pr ?: return@mapNotNull null
            PrPoint(m.finishedAt ?: m.startedAt, pr, p.checkerPr, p.cubePr, m.length, totals = p)
        }

        val rated = dao.ratedMatchesChronological().filter { it.eloAfter != null && it.id !in hidden() }
        val eloHistory = rated.map { (it.finishedAt ?: it.startedAt) to it.eloAfter!! }

        return StatsReport(
            matchesPlayed = realMatches.size,
            matchesWon = realMatches.count { it.winner == Player.HUMAN },
            gamesPlayed = agg.gamesPlayed, gamesWon = agg.gamesWon,
            gammonsWon = agg.gammonsWon, gammonsLost = agg.gammonsLost,
            backgammonsWon = agg.backgammonsWon, backgammonsLost = agg.backgammonsLost,
            moneyGames = agg.moneyGames, moneyPointsWon = agg.moneyPointsWon, moneyPointsLost = agg.moneyPointsLost,
            human = agg.player, cpu = agg.opponent, humanDice = agg.playerDice, cpuDice = agg.opponentDice,
            elo = eloHistory.lastOrNull()?.second ?: Elo.START,
            eloHistory = eloHistory,
            experience = rated.sumOf { it.length },
            prHistory = prHistory,
            adjustedMatchGames = agg.adjustedMatchGames, adjustedMatchSum = agg.adjustedMatchSum,
            adjustedMoneyGames = agg.adjustedMoneyGames, adjustedMoneySum = agg.adjustedMoneySum,
        )
    }

    /** Raw match and game summary rows for player profile statistics and rating replay. */
    suspend fun profileRawData(): Triple<List<MatchEntity>, List<GameEntity>, Pair<Double, Int>> {
        val matches = allMatches()
        val summaries = dao.allGameSummaries()
        val rated = dao.ratedMatchesChronological().filter { it.eloAfter != null && it.id !in hidden() }
        val elo = rated.lastOrNull()?.eloAfter ?: Elo.START
        val exp = rated.sumOf { it.length }
        return Triple(matches, summaries, elo to exp)
    }
}

/** Aggregated game totals from a chosen player side (0 = human fields, 1 = cpu fields). */
data class AggregatedStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val gammonsWon: Int = 0,
    val gammonsLost: Int = 0,
    val backgammonsWon: Int = 0,
    val backgammonsLost: Int = 0,
    val moneyGames: Int = 0,
    val moneyPointsWon: Int = 0,
    val moneyPointsLost: Int = 0,
    val player: PerformanceTotals = PerformanceTotals(),
    val opponent: PerformanceTotals = PerformanceTotals(),
    val playerDice: DiceTotals = DiceTotals(),
    val opponentDice: DiceTotals = DiceTotals(),
    val adjustedMatchGames: Int = 0,
    val adjustedMatchSum: Double = 0.0,
    val adjustedMoneyGames: Int = 0,
    val adjustedMoneySum: Double = 0.0,
)

/** Shared aggregation over game summaries for either side (used by global Statistics and player profiles). */
fun aggregateStats(
    matches: Map<Long, MatchEntity>,
    summaries: List<GameEntity>,
    included: (MatchEntity) -> Boolean,
    sideOf: (MatchEntity) -> Int?,
    since: Long? = null,
    usePlayedAt: Boolean = false,
): AggregatedStats {
    var gamesPlayed = 0
    var gamesWon = 0
    var gammonsWon = 0
    var gammonsLost = 0
    var bgWon = 0
    var bgLost = 0
    var moneyGames = 0
    var moneyWon = 0
    var moneyLost = 0
    var player = PerformanceTotals()
    var opponent = PerformanceTotals()
    var playerDice = DiceTotals()
    var opponentDice = DiceTotals()
    var adjustedMatchGames = 0
    var adjustedMatchSum = 0.0
    var adjustedMoneyGames = 0
    var adjustedMoneySum = 0.0

    for (g in summaries) {
        val m = matches[g.matchId] ?: continue
        if (!included(m)) continue
        val side = sideOf(m) ?: continue
        val time = if (usePlayedAt) (m.finishedAt ?: m.startedAt) else g.finishedAt
        if (since != null && time < since) continue
        val s = runCatching { AppJson.decodeFromString<GameSummary>(g.summary) }.getOrNull() ?: continue
        val opp = Player.other(side)
        gamesPlayed++
        val won = s.result.winner == side
        if (won) gamesWon++
        when (s.result.type) {
            WinType.GAMMON -> if (won) gammonsWon++ else gammonsLost++
            WinType.BACKGAMMON -> if (won) bgWon++ else bgLost++
            WinType.SINGLE -> Unit
        }
        if (m.length == 0) {
            moneyGames++
            if (won) moneyWon += s.result.points else moneyLost += s.result.points
        }
        s.luckAdjusted?.let { raw ->
            val v = if (side == Player.HUMAN) raw else -raw
            if (m.length == 0) { adjustedMoneyGames++; adjustedMoneySum += v }
            else { adjustedMatchGames++; adjustedMatchSum += v }
        }
        player += s.performance[side]
        opponent += s.performance[opp]
        playerDice += s.dice[side]
        opponentDice += s.dice[opp]
    }
    return AggregatedStats(
        gamesPlayed = gamesPlayed, gamesWon = gamesWon,
        gammonsWon = gammonsWon, gammonsLost = gammonsLost,
        backgammonsWon = bgWon, backgammonsLost = bgLost,
        moneyGames = moneyGames, moneyPointsWon = moneyWon, moneyPointsLost = moneyLost,
        player = player, opponent = opponent, playerDice = playerDice, opponentDice = opponentDice,
        adjustedMatchGames = adjustedMatchGames, adjustedMatchSum = adjustedMatchSum,
        adjustedMoneyGames = adjustedMoneyGames, adjustedMoneySum = adjustedMoneySum,
    )
}

/**
 * Most recent finished matches (unlimited sessions skipped) whose match lengths sum to at least [xp].
 */
fun matchesInLastXp(matches: Collection<MatchEntity>, xp: Int, timeOf: (MatchEntity) -> Long = { it.finishedAt ?: it.startedAt }): Set<Long> {
    if (xp <= 0) return matches.filter { it.status == MatchStatus.FINISHED && it.length > 0 }.mapTo(HashSet()) { it.id }
    val sorted = matches.filter { it.status == MatchStatus.FINISHED && it.length > 0 }
        .sortedWith(compareByDescending<MatchEntity> { timeOf(it) }.thenByDescending { it.id })
    val keep = HashSet<Long>()
    var total = 0
    for (m in sorted) {
        keep += m.id
        total += m.length
        if (total >= xp) break
    }
    return keep
}

/**
 * Decision-weighted rolling PR over the last [windowXp] match points up to each match (unlimited sessions skipped).
 * [kind] selects Total (0), Checker (1), or Cube (2).
 */
fun rollingXpPr(points: List<PrPoint>, windowXp: Int, kind: Int = 0): List<Pair<Long, Double>> {
    val matches = points.filter { it.length > 0 && it.totals != null }
    val out = ArrayList<Pair<Long, Double>>(matches.size)
    for (i in matches.indices) {
        var xp = 0
        var error = 0.0
        var decisions = 0
        for (j in i downTo 0) {
            val pt = matches[j]
            val t = pt.totals ?: continue
            when (kind) {
                1 -> { error += t.checkerError; decisions += t.checkerDecisions }
                2 -> { error += t.cubeError; decisions += t.cubeDecisions }
                else -> { error += t.totalError; decisions += t.decisions }
            }
            xp += pt.length
            if (xp >= windowXp) break
        }
        if (decisions > 0) out += matches[i].time to (XgRules.PR_SCALE * error / decisions)
    }
    return out
}

/** The oldest finished matches of [all] that go to bring the Match Library down to [max] (none while it is within the limit). */
fun matchesOverLimit(all: List<MatchEntity>, max: Int): List<MatchEntity> =
    all.filter { it.status != MatchStatus.IN_PROGRESS }.sortedBy { it.startedAt }.take((all.size - max).coerceAtLeast(0))
