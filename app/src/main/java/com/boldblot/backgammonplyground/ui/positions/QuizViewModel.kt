package com.boldblot.backgammonplyground.ui.positions

import com.boldblot.backgammonplyground.engine.Waiting
import com.boldblot.backgammonplyground.core.Fsrs
import com.boldblot.backgammonplyground.core.Relearn
import kotlinx.coroutines.sync.withLock
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.data.QuizTheirCube
import com.boldblot.backgammonplyground.data.QuizMyCube
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.AnalysisSettings
import com.boldblot.backgammonplyground.core.BAR
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.OFF
import com.boldblot.backgammonplyground.core.TapPlays
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DiceSource
import com.boldblot.backgammonplyground.core.MatchController
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MyAnswer
import com.boldblot.backgammonplyground.core.MoveOptions
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionAnalysis
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.Step
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.data.DeletedPosition
import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.data.QuizVerdict
import com.boldblot.backgammonplyground.ui.review.ReviewView
import com.boldblot.backgammonplyground.ui.review.ReanalyzeRequest
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.data.SavedPosition
import com.boldblot.backgammonplyground.data.Settings
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The answer to one quiz position. */
data class QuizResult(
    val right: Boolean,
    /** Not right, but within the neutral level (Settings → Quiz): it counts neither as right nor as missed. */
    val neutral: Boolean = false,
    /** How the answer compares with the last one to the same position; null = the first answer. */
    val trend: AutoLabel? = null,
    /** The engine's verdict on the answer: its cost after the 1-point factor, and its severity. */
    val error: Float,
    val severity: Severity,
    /** The answer: a play, or a cube action ([cubeAnswer] for a doubling decision, with the expected answer). */
    val move: Move? = null,
    val cube: DecisionKind? = null,
    val cubeAnswer: CubeAnswer? = null,
    /** The engine's best play or cube action. */
    val bestMove: Move? = null,
    val bestCube: DecisionKind? = null,
    val bestCubeAnswer: CubeAnswer? = null,
    /** The position's 1-point-match factor: [error] / [factor] is the plain equity lost. */
    val factor: Float = 1f,
    /** The player's own saved answer, when the position has one: it decides [right]. */
    val mine: String? = null,
    /** What was played in the game the position comes from, with its cost. */
    val played: String? = null,
    /** Equities of the answer and the best play (checker play). */
    val equity: Float? = null,
    val bestEquity: Float? = null,
    val analysis: PositionAnalysis,
    /** The position's quiz answers with this one: "3 right, 1 missed · balance +2". */
    val counts: String? = null,
    /** Its balance reached the threshold in Settings and it left My positions (into Learned, or deleted when Learned is off). */
    val deleted: Boolean = false,
    /** Moved to Learned with the Learned chip after the answer ([deleted] is on too). */
    val learnedByHand: Boolean = false,
    /** In Favourites: it can't move to Learned. */
    val favourite: Boolean = false,
    /** Deleted with the Delete button (Undo puts it back). */
    val removed: DeletedPosition? = null,
    /** The answer and the engine's as the quiz asked them ("Double" when the opponent's answer wasn't asked). */
    val youText: String? = null,
    val bestText: String? = null,
    /** Doubled with the follow-up question: the player's "the double was right", and the engine's. */
    val doubleClaim: Boolean? = null,
    val doubleRight: Boolean? = null,
    /** After "Analyze again": the saved answer is an error by the new analysis, and the card asks what to do with it. */
    val savedNote: SavedAnswerNote? = null,
    /** A timed quiz ran out: missed, with no answer to value ([error] is 0 and left out of the averages). */
    val timedOut: Boolean = false,
    /** When this position comes back (spaced repetition); null = not a recorded My positions answer, or the feature is off. */
    val srs: SrsLine? = null,
    /** True when this was a repeat answer treated as practice and excluded from the round score. */
    val practice: Boolean = false,
) {
    val verdict: QuizVerdict get() = if (right) QuizVerdict.RIGHT else if (neutral) QuizVerdict.NEUTRAL else QuizVerdict.WRONG
}

/** The player's saved answer ([text]) that the analysis now calls an error of [error] (plain equity). */
data class SavedAnswerNote(val text: String, val error: Float)

/** A card answered this round, for the arrows back through the quiz and the list at its end. */
data class QuizCard(val position: SavedPosition, val result: QuizResult, val flipped: Boolean = false, val token: Int = 0)

/**
 * Replaces only the history entry matching [token] with [analysis] and [result], keeping that entry's own
 * [QuizResult.practice] flag. Other entries (including repeats of the same position) stay unchanged.
 */
internal fun replaceRejudgedCard(
    history: List<QuizCard>,
    token: Int,
    analysis: PositionAnalysis,
    result: QuizResult,
): List<QuizCard> = history.map { c ->
    if (c.token == token) c.copy(position = c.position.copy(analysis = analysis), result = result.copy(practice = c.result.practice)) else c
}

data class QuizState(
    val loading: Boolean = true,
    val settings: Settings = Settings(),
    /** The positions still to answer this round, the current one first. */
    val queue: List<SavedPosition> = emptyList(),
    val total: Int = 0,
    /** Board as shown (with the move being entered). */
    val board: Board = Board.INITIAL,
    val steps: List<Step> = emptyList(),
    val movable: Set<Int> = emptySet(),
    val diceOrder: List<Int> = emptyList(),
    val diceDim: List<Float> = emptyList(),
    val diceError: Boolean = false,
    val moveComplete: Boolean = false,
    /** Analyzing the position or the answer. */
    val busy: Boolean = false,
    /** "Analyze again" on the result is running. */
    val reanalyzing: Boolean = false,
    /** [busy] or [reanalyzing] for over a minute: the card offers Stop. */
    val slow: Boolean = false,
    val result: QuizResult? = null,
    /** After an answer: the board with arrows, bare, or after a move; [candidate] is the play picked in the list. */
    val view: ReviewView = ReviewView.ARROWS,
    val candidate: Int? = null,
    /** Answers given, right ones, neutral ones, practice repeats excluded from the score, and total error (plain equity). */
    val answered: Int = 0,
    val right: Int = 0,
    val neutral: Int = 0,
    val repeats: Int = 0,
    val totalError: Float = 0f,
    /** Positions deleted during this round: with Delete or as learned ([learned] of them). */
    val deleted: Int = 0,
    val learned: Int = 0,
    /** The position deleted last with Delete, for the Undo snackbar. */
    val lastRemoved: DeletedPosition? = null,
    val finished: Boolean = false,
    /** Ended with Finish before the last card. */
    val stoppedEarly: Boolean = false,
    val message: String? = null,
    /** Cards answered this round, oldest first. */
    val history: List<QuizCard> = emptyList(),
    /** The answered card shown with the arrows (index into [history]); null = the current card. */
    val viewing: Int? = null,
    /** Doubled, with the follow-up question: the take or pass given, waiting for "was the double right?". */
    val firstCube: DecisionKind? = null,
    /** Quiz a friend: nothing is written to the positions, and no answer is kept for the statistics. */
    val friend: Boolean = false,
    /** A game quiz ([gameTitle]: its match): the cards are a match's decisions, not in My positions; nothing is saved. */
    val detached: Boolean = false,
    val gameTitle: String? = null,
    /** A set quiz ([gameTitle]: the set's name): the cards are a set's positions (Match Library → Sets), not in My positions. */
    val setQuiz: Boolean = false,
    /** Game quiz: the cards that are the opponent's decisions, and how they are shown. */
    val theirs: Set<Long> = emptySet(),
    val theirView: TheirView = TheirView.COLOUR,
    /** A timed quiz: each position's time (0 = no clock), what is left of the current one's, and the cards that ran out. */
    val timeLimitMs: Long = 0,
    /** The board of the card shown is mirrored left to right (Settings → FSRS Quiz, Flip), on top of the mirror setting. */
    val flipped: Boolean = false,
    val timeLeftMs: Long = 0,
    val timedOut: Int = 0,
    /** A timed quiz whose results are not included: nothing is saved. */
    val unrecorded: Boolean = false,
    /** Snapshot of Settings.srsCountRepeats when this round started, so mid-round changes cannot skew score/total. */
    val countRepeats: Boolean = false,
    /** When this round began: its answers are those kept from then on. */
    val startedAt: Long = 0,
) {
    /** Whether [sp] is shown as the opponent's decision, and how. */
    fun viewOf(sp: SavedPosition): TheirView? = theirView.takeIf { sp.id in theirs }

    val current: SavedPosition? get() = queue.firstOrNull()
}

/** "Next review in 6 days (Good)": [answerId] is the quiz answer whose grade the player can change; [overridden] = they did. */
data class SrsLine(
    val answerId: Long, val days: Int, val rating: Fsrs.Rating, val overridden: Boolean = false,
    /** Recurring trouble: forgotten [lapses] times, at or over the limit in Settings → FSRS Quiz. */
    val lapses: Int = 0, val leech: Boolean = false,
    /** Its memory lasts (stability) and it has not been forgotten for months: ready for Learned. */
    val mastered: Boolean = false,
)

/**
 * The My positions quiz: the positions [spec] picks (folders, labels, how many, order), answered on the board.
 * With [game] it is a game quiz instead: the decisions of a saved match, which are not in My positions.
 */
class QuizViewModel(
    val app: PlyGroundApp, private val spec: QuizSpec, private val game: GameQuizSpec? = null,
    /** A set quiz instead: the positions of a set, which keeps their analyses and last answers (not with Quiz a friend). */
    private val set: com.boldblot.backgammonplyground.ui.sets.SetQuizSpec? = null,
) : ViewModel() {

    /** The cards are not in My positions (game quiz, set quiz): nothing about them is stored there. */
    private val detached = game != null || set != null
    /** Quiz a friend, in any of the quizzes. */
    private val friend = game?.friend ?: set?.friend ?: spec.friend
    /** The answers go to the positions' quiz counts, last answers and trends (not with Quiz a friend, a game quiz or a timed quiz without results). */
    private val keep = !spec.friend && !detached && spec.record
    private var theirs: Set<Long> = emptySet()
    private var gameTitle: String? = null

    private val _state = MutableStateFlow(QuizState())
    val state: StateFlow<QuizState> = _state.asStateFlow()
    private var options: MoveOptions? = null
    private var all: List<SavedPosition> = emptyList()
    /** Positions deleted during the quiz: "Again" leaves them out. */
    private val gone = mutableSetOf<Long>()

    /** The cards of the round asked last ([repeat] asks them again), and every card asked since the quiz opened ([another] leaves them out). */
    private var round: List<SavedPosition> = emptyList()
    private val seen = mutableSetOf<Long>()
    /** Cards answered since the quiz opened, as they are now: asked again, they compare with the latest answer. */
    private val latest = mutableMapOf<Long, SavedPosition>()

    /** Counts the cards moved on from: a slow analysis of an earlier card must not touch the card shown now. */
    private var cardToken = 0

    /**
     * Positions whose analysis is obsolete, or below the standard (Settings → Quiz): analyzed again while the card is shown, so the
     * answer rarely waits. Each position is tried once a round, so a search that falls short cannot repeat.
     */
    private val refreshed = mutableMapOf<Long, kotlinx.coroutines.Deferred<PositionAnalysis?>>()

    private fun staleAnalysis(sp: SavedPosition, s: Settings): Boolean =
        (!detached || set != null) && sp.id !in refreshed && sp.analysis?.let { it.obsolete || s.quizReanalyze && belowStandard(sp.position, it, s) } == true

    private fun refreshAnalysis(sp: SavedPosition, s: Settings) {
        if (!staleAnalysis(sp, s)) return
        AppLog.i("Quiz: position ${sp.id} is below the standard (${sp.analysis?.shownLabel}), analyzing it again")
        refreshed[sp.id] = viewModelScope.async {
            runCatching { kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Quiz: card ${sp.id} analyzed again")) { analyzeForQuiz(app, sp.position, s, keep = keepMoves(sp)) } }
                .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; AppLog.error("Quiz: analyzing again failed", it) }
                .getOrNull()
        }
    }

    /** A new round: the positions in [QuizSpec.order], at most [QuizSpec.limit] of them, none asked before when [fresh]. */
    fun start() = begin(fresh = false)

    /** "Another 10": a round with the same settings, of cards not asked yet since the quiz opened. */
    fun another() = begin(fresh = true)

    /** "Repeat": the same cards again (those deleted or learned left out). */
    fun repeat() = ask(round.filter { it.id !in gone })

    /** How many cards "Another" would ask (0 = none left, or the quiz asks them all). */
    fun anotherCount(): Int = if (spec.limit <= 0 || detached) 0 else minOf(spec.limit, all.count { it.id !in gone && it.id !in seen })

    private fun begin(fresh: Boolean) {
        val left = all.filter { it.id !in gone && !(fresh && it.id in seen) }
        val s = _state.value.settings
        // Due (spaced repetition) is worked out from the answers so far, so it waits for the database.
        if (!detached && spec.order == QuizOrder.DUE && s.srsEnabled) {
            _state.update { it.copy(loading = true) }
            dueJob?.cancel()
            dueJob = viewModelScope.launch {
                val q = gradeLock.withLock { dueQueue(app, left, s) }
                AppLog.i(
                    "Quiz: Due round, ${q.due.size} due, ${q.fresh.size} new (${if (q.capLeft < 0) "no limit" else "${q.capLeft} left of ${s.srsNewPerDay} today"}, " +
                        "${q.newAvailable} never answered), aiming at ${s.srsRetentionPct}% remembered",
                )
                val byId = left.associateBy { it.id }
                val ordered = q.ids.mapNotNull { byId[it] }
                round = if (spec.limit > 0) ordered.take(spec.limit) else ordered
                ask(round)
            }
            return
        }
        // A game quiz's cards come picked and in order.
        val ordered = if (detached) left else spec.order.sort(left)
        round = if (spec.limit > 0 && !detached) ordered.take(spec.limit) else ordered
        ask(round)
    }

    private fun ask(picked: List<SavedPosition>) {
        seen += picked.map { it.id }
        // Turned over, a double becomes the doubler's full decision (the player's own answer is about the take).
        val turn = _state.value.settings.quizTheirCube == QuizTheirCube.FLIP && !detached
        val list = picked.map { old ->
            val sp = latest[old.id]?.let { l -> old.copy(entity = l.entity, lastAnswer = l.lastAnswer, labels = l.labels) } ?: old
            if (turn && sp.position.doubled) sp.copy(position = turnedToDoubler(sp.position), answer = null, played = null) else sp
        }
        cardToken++
        val countRepeats = _state.value.settings.srsCountRepeats
        _state.update {
            QuizState(
                loading = false, startedAt = System.currentTimeMillis(), settings = it.settings, queue = list, total = list.size, finished = list.isEmpty(),
                friend = friend, detached = detached, setQuiz = set != null, gameTitle = gameTitle, theirs = theirs, theirView = game?.theirView ?: TheirView.COLOUR,
                timeLimitMs = spec.seconds * 1000L, unrecorded = !spec.record && !friend,
                countRepeats = countRepeats,
            )
        }
        if (spec.seconds > 0) AppLog.i("Quiz: timed, ${spec.seconds} s per position, ${list.size} positions, results ${if (keep) "included" else "not saved"}")
        show()
    }

    // ---- look-ahead: the next cards analyzed while this one is answered ---------------------

    /** An answer is being judged: the look-ahead starts no new card meanwhile. */
    private val judging = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val aheadQueue = ArrayDeque<Pair<SavedPosition, kotlinx.coroutines.CompletableDeferred<PositionAnalysis?>>>()
    private var aheadJob: kotlinx.coroutines.Job? = null
    private var aheadTotal = 0
    private var aheadMs = 0.0
    private var aheadTimed = 0

    /**
     * The current card and the next [Settings.quizLookAhead] that have no analysis, or one that is obsolete or below the standard: analyzed in the
     * background analysis slot, one at a time in quiz order, each kept as soon as it is done. The answer waits for its card's
     * analysis ([refreshed]) instead of starting another.
     */
    private fun lookAhead() {
        val st = _state.value
        if (st.finished) return
        val s = st.settings
        val limit = aheadLimit()
        if (limit == 0) return
        val next = st.queue.take(limit + 1)
        val need = next.filter { it.id !in refreshed && (it.analysis == null || staleAnalysis(it, s)) }
        if (need.isEmpty()) return
        for (sp in need) {
            val d = kotlinx.coroutines.CompletableDeferred<PositionAnalysis?>()
            refreshed[sp.id] = d
            aheadQueue.addLast(sp to d)
        }
        aheadTotal += need.size
        AppLog.i("Quiz look-ahead: ${need.size} of the next ${next.size} cards to analyze (${need.joinToString { "${it.id}" + if (it.analysis == null) " new" else " ${it.analysis.shownLabel}" }})")
        publishAhead()
        if (aheadJob?.isActive != true) aheadJob = viewModelScope.launch { runAhead() }
    }

    private suspend fun runAhead() {
        while (true) {
            // An answer being judged goes first: the next card waits for it (the card in progress finishes).
            judging.first { !it }
            val (sp, d) = aheadQueue.firstOrNull() ?: break
            val s = _state.value.settings
            // Outside a game the main slot is free while the player thinks: all cores and the GPU. In a game, the background slot.
            val main = !app.engine.inGame
            val t0 = android.os.SystemClock.elapsedRealtime()
            val label = com.boldblot.backgammonplyground.engine.EngineLabel("Quiz look-ahead: card ${sp.id}", owned = true, preemptible = main && s.quizAnswerFirst)
            val a = try {
                kotlinx.coroutines.withContext(label) {
                    if (main) analyzeForQuiz(app, sp.position, s, keep = keepMoves(sp)) else analyzeForQuizInBackground(app, sp.position, s, keep = keepMoves(sp))
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) { d.complete(null); throw e }
                AppLog.error("Quiz look-ahead: card ${sp.id} (${sp.position.xgid}) failed", e)
                null
            }
            val ms = android.os.SystemClock.elapsedRealtime() - t0
            if (label.preempted) {
                // Stopped for an answer: its result is incomplete. The card stays first in the queue and runs again after.
                AppLog.i("Quiz look-ahead: card ${sp.id} stopped after $ms ms for an answer, analyzed again after it")
                continue
            }
            if (a != null) {
                aheadMs = if (aheadTimed == 0) ms.toDouble() else aheadMs * 0.8 + ms * 0.2
                aheadTimed++
                runCatching { keepAnalysis(sp.id, a) }.onFailure { AppLog.error("Quiz look-ahead: keeping card ${sp.id}'s analysis failed", it) }
                AppLog.i("Quiz look-ahead: card ${sp.id} analyzed in $ms ms in the ${if (main) "main" else "background"} slot: ${a.label}")
            }
            d.complete(a)
            aheadQueue.removeFirstOrNull()
            publishAhead()
        }
        aheadTotal = 0
        publishAhead()
    }

    /** When the last card was shown, and the average time per card the player takes (ms; 0 = not known yet). */
    private var shownAt = 0L
    private var cardMs = 0.0
    private var limitLogged = -1

    /**
     * How many cards ahead to analyze: [Settings.quizLookAhead], at most [AHEAD_BEHIND] when each analysis takes longer than the player takes per card
     * (the look-ahead cannot keep up, so it stays close to the card shown).
     */
    private fun aheadLimit(): Int {
        val now = android.os.SystemClock.elapsedRealtime()
        if (shownAt > 0) { val ms = (now - shownAt).toDouble(); cardMs = if (cardMs == 0.0) ms else cardMs * 0.7 + ms * 0.3 }
        shownAt = now
        val behind = aheadTimed >= 2 && cardMs > 0 && aheadMs > cardMs
        val wanted = _state.value.settings.quizLookAhead.coerceAtLeast(0)
        val limit = if (behind) minOf(wanted, AHEAD_BEHIND) else wanted
        if (limit != limitLogged) {
            limitLogged = limit
            AppLog.i("Quiz look-ahead: ${if (behind) "behind" else "keeping up"} (analysis ${aheadMs.toLong()} ms a card, you ${cardMs.toLong()} ms): $limit cards ahead")
        }
        return limit
    }

    /**
     * The card shown is still waiting in the look-ahead's queue (not started): it is taken out and analyzed at once in the main
     * slot (all cores, the GPU), and the answer waits for that instead.
     */
    private fun promote(sp: SavedPosition) {
        val i = aheadQueue.indexOfFirst { it.first.id == sp.id }
        if (i < 0 || (i == 0 && aheadJob?.isActive == true)) return
        val (card, d) = aheadQueue.removeAt(i)
        publishAhead()
        AppLog.i("Quiz: card ${sp.id} taken from the look-ahead queue to the main analysis")
        viewModelScope.launch {
            val s = _state.value.settings
            val t0 = android.os.SystemClock.elapsedRealtime()
            val a = runCatching {
                kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Quiz: card ${card.id} (the card shown)")) { analyzeForQuiz(app, card.position, s, keep = keepMoves(card)) }
            }.onFailure { if (it is kotlinx.coroutines.CancellationException) { d.complete(null); throw it }; AppLog.error("Quiz: card ${card.id} failed", it) }.getOrNull()
            if (a != null) runCatching { keepAnalysis(card.id, a) }
            AppLog.i("Quiz: card ${card.id} analyzed in the main slot in ${android.os.SystemClock.elapsedRealtime() - t0} ms: ${a?.label}")
            d.complete(a)
        }
    }

    private fun publishAhead() {
        val left = aheadQueue.size
        if (left == 0) { app.work.remove(AHEAD_KEY); return }
        app.work.put(
            com.boldblot.backgammonplyground.engine.WorkItem(
                AHEAD_KEY, com.boldblot.backgammonplyground.engine.WorkKind.QUIZ, "Quiz look-ahead", left, maxOf(aheadTotal, left),
                etaMs = if (aheadTimed >= 3) (aheadMs * left).toLong() else null,
                stop = { stopAhead("stopped from Data and help") },
            ),
        )
    }

    /** Ends the look-ahead: the cards it did not reach are analyzed when answered, as before. */
    private fun stopAhead(why: String) {
        if (aheadQueue.isEmpty() && aheadJob?.isActive != true) return
        AppLog.i("Quiz look-ahead $why (${aheadQueue.size} cards not reached)")
        aheadJob?.cancel()
        aheadJob = null
        aheadQueue.forEach { (sp, d) -> d.complete(null); refreshed.remove(sp.id) }
        aheadQueue.clear()
        aheadTotal = 0
        publishAhead()
    }

    override fun onCleared() {
        stopAhead("ended: the quiz was closed")
        super.onCleared()
    }

    /** "Finish": ends the round now (an answered card counts) and shows the summary. */
    fun finish() {
        stopAhead("ended with the round")
        val st = _state.value
        val cur = st.current
        val r = st.result
        val cardTok = cardToken
        cardToken++
        _state.update {
            it.copy(
                finished = true, stoppedEarly = true, queue = emptyList(), result = null, viewing = null,
                history = if (cur != null && r != null) it.history + QuizCard(cur, r, it.flipped, token = cardTok) else it.history,
            )
        }
    }

    /** Sets up the board for the current position. */
    /** Milliseconds the card has been in front of the player with the app in front ([think]): the answer's time, for spaced repetition. */
    private var activeMs = 0L

    /** Time passing while the card waits for an answer (an untimed quiz; a timed one counts by its clock). Not with the app in the background. */
    fun think(ms: Long) { activeMs += ms }

    private fun show() {
        val p = _state.value.current?.position ?: return
        activeMs = 0L
        val d = p.dice
        options = d?.let { MoveOptions(p.board, Player.HUMAN, it.d1, it.d2) }
        val opts = options
        _state.value.current?.let { AppLog.i("Quiz: card ${it.id} shown, ${p.xgid}") }
        _state.value.current?.let { promote(it); refreshAnalysis(it, _state.value.settings) }
        lookAhead()
        // Due cards can be mirrored at random (Settings → FSRS Quiz): read the structure, not the screen layout.
        val flip = !detached && spec.order == QuizOrder.DUE && _state.value.settings.let { it.srsEnabled && it.srsFlip } && kotlin.random.Random.nextBoolean()
        if (flip) _state.value.current?.let { AppLog.i("Quiz: card ${it.id} shown mirrored") }
        _state.update {
            it.copy(
                flipped = flip,
                board = p.board, steps = emptyList(), movable = opts?.movableFrom(emptyList()) ?: emptySet(),
                diceOrder = d?.highFirst ?: emptyList(), diceDim = d?.highFirst?.map { 0f } ?: emptyList(),
                moveComplete = opts != null && !opts.canMove, result = null, message = null,
                view = ReviewView.ARROWS, candidate = null, firstCube = null, timeLeftMs = it.timeLimitMs,
            )
        }
    }

    // ---- the clock of a timed quiz ----------------------------------------------------------

    /** [ms] more of the current card's time has gone by (the screen counts only while the card is there to answer). */
    fun tick(ms: Long) {
        val st = _state.value
        val cur = st.current ?: return
        if (st.timeLimitMs <= 0 || st.timeLeftMs <= 0 || st.busy || st.result != null || st.finished) return
        val left = (st.timeLeftMs - ms).coerceAtLeast(0)
        _state.update { it.copy(timeLeftMs = left) }
        if (left > 0) return
        AppLog.i("Quiz: time up on position ${cur.id} after ${st.timeLimitMs / 1000} s, ${st.steps.size} steps on the board, ${cur.position.xgid}")
        _state.update { it.copy(board = cur.position.board, steps = emptyList(), movable = emptySet(), moveComplete = false, firstCube = null) }
        answer(move = null, cube = null)
    }

    // ---- move input (as in a game) ---------------------------------------------------------

    fun tap(target: Int) {
        val st = _state.value
        val opts = options ?: return
        if (st.busy || st.result != null || st.moveComplete) return
        val start = st.current?.position?.board ?: return
        // The bear-off tray: the play that bears off the most checkers. When several do, the first, never the
        // engine's pick: the quiz must not give the answer away.
        if (target == OFF) {
            val play = TapPlays.bearOffMost(start, Player.HUMAN, opts.distinctMoves).firstOrNull()
            if (play == null) flash() else apply(play.steps)
            return
        }
        // A point with none of the player's checkers (empty, or an opponent's blot): make it, on top of the steps made.
        if (target != BAR && st.board.count(Player.HUMAN, target) == 0) {
            val play = TapPlays.makePoint(start, Player.HUMAN, opts.distinctMoves, target, st.steps).firstOrNull()
            AppLog.i("Quiz: tap on point $target to make it: " + (play?.steps?.joinToString(" ") ?: "no play makes it"))
            if (play == null) flash() else apply(play.steps)
            return
        }
        val step = opts.tapStep(st.steps, target, st.diceOrder)
        if (step == null) flash() else apply(st.steps + step)
    }

    fun drag(from: Int, to: Int) {
        val st = _state.value
        val opts = options ?: return
        if (st.busy || st.result != null || st.moveComplete || from !in st.movable) return
        val chain = opts.destinations(st.steps, from)[to] ?: return
        apply(st.steps + chain)
    }

    /** Tap on the dice: answer when the move is complete, otherwise swap them; once answered, the next card. */
    fun tapDice() {
        val st = _state.value
        if (st.viewing != null) { forward(); return }
        if (st.result != null && !st.busy) { next(); return }
        val opts = options ?: return
        if (st.busy || st.result != null) return
        if (st.moveComplete) { done(); return }
        val order = st.diceOrder.reversed()
        _state.update { it.copy(diceOrder = order, diceDim = dim(opts, it.steps, order, false)) }
    }

    fun undo() {
        val st = _state.value
        if (st.steps.isEmpty() || st.busy || st.result != null) return
        apply(st.steps.dropLast(1))
    }

    private fun apply(steps: List<Step>) {
        val opts = options ?: return
        val p = _state.value.current?.position ?: return
        var b = p.board
        for (s in steps) b = b.applyStep(Player.HUMAN, s)
        val complete = opts.isComplete(steps)
        _state.update {
            it.copy(
                board = b, steps = steps, movable = if (complete) emptySet() else opts.movableFrom(steps),
                diceDim = dim(opts, steps, it.diceOrder, complete), moveComplete = complete,
            )
        }
    }

    private fun dim(opts: MoveOptions, steps: List<Step>, order: List<Int>, complete: Boolean): List<Float> {
        if (order.size < 2) return emptyList()
        if (!opts.canMove) return listOf(0f, 0f)
        if (complete) return listOf(1f, 1f)
        val used = opts.usedDice(steps)
        if (order[0] == order[1]) return listOf(minOf(used.size, 2) / 2f, maxOf(0, used.size - 2) / 2f)
        return order.map { if (it in used) 1f else 0f }
    }

    private fun flash() {
        _state.update { it.copy(diceError = true) }
        viewModelScope.launch {
            kotlinx.coroutines.delay(450)
            _state.update { it.copy(diceError = false) }
        }
    }

    // ---- answers ---------------------------------------------------------------------------

    /** The checker play entered on the board is the answer. */
    fun done() {
        val opts = options ?: return
        val st = _state.value
        if (!st.moveComplete || st.busy || st.result != null) return
        answer(move = if (opts.canMove) Move(st.steps) else Move.NONE, cube = null)
    }

    /**
     * A response to a double (take, pass, beaver) is the answer; or a cube action alone ("No double / Double",
     * Settings → Quiz). With the follow-up question it waits for [answerDoubleClaim].
     */
    fun answerCube(k: DecisionKind) {
        val st = _state.value
        if (st.busy || st.result != null || st.current?.position?.dice != null) return
        if (k.isResponse && st.settings.quizTheirCube == QuizTheirCube.THEN_DOUBLE) {
            _state.update { it.copy(firstCube = k) }
            return
        }
        answer(move = null, cube = k)
    }

    /** The follow-up to take or pass: whether the opponent's double was right. */
    fun answerDoubleClaim(right: Boolean) {
        val st = _state.value
        val k = st.firstCube ?: return
        if (st.busy || st.result != null) return
        answer(move = null, cube = k, claim = right)
    }

    /**
     * A doubling decision's answer, with the opponent's expected answer ("Double, pass"). [partial]: only the
     * cube action was asked, so the opponent's answer is taken as the right one.
     */
    fun answerCube(c: CubeAnswer, partial: Boolean = false) {
        val st = _state.value
        if (st.busy || st.result != null || st.current?.position?.dice != null) return
        answer(move = null, cube = c.kind, cubeAnswer = c, partial = partial)
    }

    /** Keeps a card's new analysis: in My positions, or in its set (a game quiz keeps none). */
    private suspend fun keepAnalysis(id: Long, a: PositionAnalysis) {
        if (set != null) app.sets.setAnalysis(id, a) else if (!detached) app.positions.setAnalysis(id, a)
    }

    private fun answer(move: Move?, cube: DecisionKind?, cubeAnswer: CubeAnswer? = null, partial: Boolean = false, claim: Boolean? = null) {
        val sp = _state.value.current ?: return
        val p = sp.position
        val s = _state.value.settings
        val limit = _state.value.timeLimitMs
        val timedOut = limit > 0 && _state.value.timeLeftMs <= 0
        // The time to answer, for spaced repetition: a timed quiz's clock stops in the background, the rest is the time since it was shown.
        val thinkMs = if (limit > 0) (limit - _state.value.timeLeftMs).coerceIn(0L, limit) else activeMs
        // Out of time (an answer tried after Stop, say): it is no answer.
        if (timedOut && (move != null || cube != null)) return answer(move = null, cube = null)
        if (limit > 0 && !timedOut) AppLog.i("Quiz: position ${sp.id} answered in ${"%.1f".format(java.util.Locale.US, (limit - _state.value.timeLeftMs) / 1000.0)} s of ${limit / 1000}")
        _state.update { it.copy(busy = true, slow = false) }
        judging.value = true
        work = viewModelScope.launch {
            kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion { judging.value = false }
            val t0 = android.os.SystemClock.elapsedRealtime()
            val dog = watchdog("answer to position ${sp.id} (${p.xgid})")
            AppLog.i("Quiz: answer to position ${sp.id}" + if (sp.analysis == null) ", analyzing it first" else ", saved analysis ${sp.analysis?.label}")
            try {
                // A position saved without analysis (or imported) is analyzed now, and keeps it.
                refreshAnalysis(sp, s)
                val fresh = refreshed[sp.id]?.await()?.also { keepAnalysis(sp.id, it) }
                val a = fresh ?: sp.analysis ?: kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Quiz: analyzing card ${sp.id} for your answer", preempts = true)) { analyzeForQuiz(app, p, s, keep = keepMoves(sp)) }.also { keepAnalysis(sp.id, it) }
                AppLog.i("Quiz: position ${sp.id} analyzed in ${android.os.SystemClock.elapsedRealtime() - t0} ms")
                val factor = factorOf(p)
                val asked = cubeAnswer?.let { if (partial) withBestResponse(p, a, it.double) else it }
                val judged = judge(sp, a, move, cube, asked, s, null)
                val given = MyAnswer(move = move, cube = cube, timedOut = timedOut)
                val asJudged = judged.withAsked(p, a, s, cubeAnswer.takeIf { partial }, claim)
                // The trend: this answer's cost against the last answer's (the first time, the original play's), both by
                // the analysis the position has now (a play outside the candidates is valued by the engine, as a new one is).
                // Not kept (Quiz a friend, game quiz): no trend, and nothing written.
                val trend = if (!keep || timedOut) null else Labels.trend(
                    (sp.lastAnswer ?: sp.played)?.let { answerCost(p, a, it, s) },
                    if (move != null) judged.error else answerError(p, a, given),
                    right = asJudged.right,
                )
                val result = asJudged.copy(trend = trend)
                var counted = (if (keep) app.positions.setResult(sp.id, result.verdict, given, trend) else null)?.let {
                    sp.copy(
                        entity = it, analysis = a, lastAnswer = given,
                        labels = sp.labels.filterNotTo(HashSet()) { k -> Labels.isTrend(k) } + listOfNotNull(trend?.name),
                    )
                }
                counted?.let { latest[sp.id] = it }
                val seenBeforeSave = _state.value.history.mapTo(HashSet()) { it.position.id }
                val answerToSave = if (sp.id in seenBeforeSave) given.copy(repeat = true) else given
                var answerId: Long? = null
                if (counted != null) answerId = app.positions.recordAnswer(sp.id, result.verdict, result.error / factor, cube = p.dice == null, match = p.setup.matchLength > 0, answer = answerToSave, thinkMs = thinkMs, autoRating = Fsrs.autoGrade(result.verdict.name, thinkMs, s.srsRules).let { g -> if (sp.id in answeredIds) Fsrs.capForRepeat(g) else g })
                // A game quiz's answers count in the statistics like any quiz's (its positions are not in My positions, so
                // they carry no counts, folders or labels), unless it is a quiz for a friend.
                else if (game != null && !game.friend) app.positions.recordAnswer(sp.id, result.verdict, result.error / factor, cube = p.dice == null, match = p.setup.matchLength > 0, answer = answerToSave)
                // The grade and FSRS state labels follow the answer just given: on this screen and in the rest of the session.
                val freshLabels = if (counted != null) app.positions.position(sp.id)?.labels else null
                if (counted != null && freshLabels != null) {
                    counted = withSrsLabels(counted, freshLabels)
                    latest[sp.id] = counted
                }
                // A set keeps the last answer to each of its positions (shown in its list), never in the statistics.
                if (set != null && !set.friend) {
                    app.sets.setLast(sp.id, result.verdict, given)
                    latest[sp.id] = sp.copy(
                        entity = sp.entity.copy(lastRight = result.verdict == QuizVerdict.RIGHT, lastNeutral = result.verdict == QuizVerdict.NEUTRAL),
                        analysis = a, lastAnswer = given,
                    )
                }
                if (counted != null) answeredIds += sp.id
                val favourite = !detached && app.positions.isFavourite(sp.id)
                // Spaced repetition on: the schedule after this answer, and Learned goes by it (mastered), not by the balance.
                val srsNow = if (answerId != null && s.srsEnabled) app.positions.srsOf(sp.id, answerId) else null
                val mastered = srsNow != null && Fsrs.isMastered(srsNow.first, s.srsMasteredDays, System.currentTimeMillis())
                // A neutral answer leaves the balance alone, so it never moves a position to Learned; with spaced repetition a missed one does not either.
                val reached = if (s.srsEnabled && counted != null) mastered && result.right else counted != null && counted.quizBalance >= s.quizDeleteAt
                val deleted = counted != null && !result.neutral && s.quizAutoDelete && reached && !favourite
                if (deleted) {
                    if (s.quizLearned) app.positions.learn(sp.id, s.learnedKeep) else app.positions.remove(sp.id)
                    gone += sp.id
                    if (s.srsEnabled) AppLog.i("Quiz: position ${sp.id} is mastered (stability ${"%.0f".format(java.util.Locale.US, srsNow?.first?.s ?: 0.0)} days), moved to ${if (s.quizLearned) "Learned" else "deleted"}")
                }
                val played = sp.played?.let { answerWithError(p, a, it, s.errorUnit) }
                // When it comes back: from all its answers, this one included. A position that went to Learned is not scheduled.
                val srs = if (answerId != null && srsNow != null && !deleted) srsLineOf(sp.id, answerId, srsNow.first, srsNow.second, s, thinkMs) else null
                val curState = _state.value
                val seenInRound = curState.history.mapTo(HashSet()) { it.position.id }
                val prevScore = Relearn.RoundScore(curState.answered, curState.right, curState.neutral, curState.repeats)
                val nextScore = Relearn.recordInScore(prevScore, seenInRound, sp.id, result.right, result.neutral, curState.countRepeats)
                val scoreIt = nextScore.answered > prevScore.answered
                if (!scoreIt) AppLog.i("Quiz: repeat answer to position ${sp.id} recorded as practice (not counted in round score)")
                else if (sp.id in seenInRound) AppLog.i("Quiz: repeat answer to position ${sp.id} counted in round score")
                _state.update {
                    it.copy(
                        busy = false,
                        result = result.copy(played = played, counts = counted?.let(::quizCountText), deleted = deleted, favourite = favourite, srs = srs, practice = !scoreIt),
                        answered = nextScore.answered, right = nextScore.right, neutral = nextScore.neutral, repeats = nextScore.repeats,
                        totalError = it.totalError + if (scoreIt) result.error / factor else 0f,
                        timedOut = it.timedOut + if (scoreIt && result.timedOut) 1 else 0,
                        deleted = it.deleted + if (deleted) 1 else 0, learned = it.learned + if (deleted) 1 else 0,
                        board = p.board,
                        // The card as it is now: a repeat compares with this answer, and the list after the quiz shows its trend.
                        queue = if (counted != null && it.queue.firstOrNull()?.id == sp.id) listOf(counted) + it.queue.drop(1) else it.queue,
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLog.error("Quiz analysis failed", e)
                _state.update { it.copy(busy = false, message = "Analysis failed: ${e.message}") }
            } finally {
                dog.cancel()
                _state.update { it.copy(slow = false) }
            }
        }
    }

    /** The line "Next review in N days (Good)" for position [id], whose latest answer is [answerId], from its state [st] and the grade [rating] of that answer. */
    private fun srsLineOf(id: Long, answerId: Long, st: Fsrs.CardState, rating: Fsrs.Rating, s: Settings, thinkMs: Long? = null, overridden: Boolean = false): SrsLine {
        val days = Fsrs.intervalDays(st.s, s.srsRetention)
        val leech = Fsrs.isLeech(st, s.srsLeechLapses)
        val mastered = Fsrs.isMastered(st, s.srsMasteredDays, System.currentTimeMillis())
        AppLog.i(
            "Quiz: spaced repetition, position $id ${rating.label}${if (overridden) " (by you)" else ""}" +
                (thinkMs?.let { ", answered in ${"%.1f".format(java.util.Locale.US, it / 1000.0)} s" } ?: "") +
                ", stability ${"%.2f".format(java.util.Locale.US, st.s)}, difficulty ${"%.2f".format(java.util.Locale.US, st.d)}, next review in $days days" +
                (if (leech) ", recurring trouble (${st.lapses} lapses)" else "") + (if (mastered) ", mastered" else ""),
        )
        return SrsLine(answerId, days, rating, overridden, st.lapses, leech, mastered)
    }

    /** The player's grade for the answer just given ("I guessed", "Felt hard", "Easy"); null goes back to the automatic one. */
    fun grade(rating: Fsrs.Rating?) {
        val st = _state.value
        val sp = st.current ?: return
        val line = st.result?.srs ?: return
        viewModelScope.launch {
            // One at a time, in the order tapped; the next round's Due order waits for it too.
            gradeLock.withLock {
                app.positions.setRating(line.answerId, rating)
                AppLog.i("Quiz: spaced repetition, position ${sp.id} graded ${rating?.label ?: "automatic"} by you")
                val now = app.positions.srsOf(sp.id, line.answerId)?.let { (state, graded) -> srsLineOf(sp.id, line.answerId, state, graded, st.settings, overridden = rating != null) }
                // The grade label follows the player's grade: on this screen (when the card is still here) and in the session's copy.
                val fresh = app.positions.position(sp.id)?.labels
                // The card may have moved on meanwhile: then only the database changes.
                _state.update { s ->
                    if (s.result?.srs?.answerId != line.answerId) s
                    else s.copy(
                        result = s.result.copy(srs = now),
                        queue = if (fresh != null && s.queue.firstOrNull()?.id == sp.id) listOf(withSrsLabels(s.queue.first(), fresh)) + s.queue.drop(1) else s.queue,
                    )
                }
                if (fresh != null) latest[sp.id]?.let { latest[sp.id] = withSrsLabels(it, fresh) }
            }
        }
    }

    /** [card] with the grade and FSRS state labels of [fresh] (a position's labels as they are now) in place of its own. */
    private fun withSrsLabels(card: SavedPosition, fresh: Set<String>): SavedPosition =
        card.copy(labels = card.labels.filterNotTo(HashSet()) { k -> Labels.isSrs(k) } + fresh.filter { k -> Labels.isSrs(k) })

    /** Positions answered since the quiz opened: a later answer to one is a repeat, graded at most Good. */
    private val answeredIds = mutableSetOf<Long>()

    /** How many times each missed position was brought back in this quiz ([QuizSpec.relearn]). */
    private val relearnTries = mutableMapOf<Long, Int>()

    private val gradeLock = kotlinx.coroutines.sync.Mutex()
    private var nextWaiting = false

    /** A note written on the answer (recurring trouble): saved here, and kept on the cards of this round, so a card that comes back shows it. */
    fun saveNote(id: Long, note: String) {
        val text = note.trim()
        viewModelScope.launch {
            app.positions.setNote(id, text)
            AppLog.i("Quiz: note on position $id saved")
            fun SavedPosition.withNote() = if (this.id == id) copy(entity = entity.copy(note = text)) else this
            _state.update { s ->
                s.copy(
                    queue = s.queue.map { it.withNote() },
                    history = s.history.map { it.copy(position = it.position.withNote()) },
                )
            }
        }
    }
    private var dueJob: kotlinx.coroutines.Job? = null

    /** The answer or "Analyze again" running now (Stop cancels it). */
    private var work: kotlinx.coroutines.Job? = null

    /** After a minute of [what]: the log says what the engine is busy with, and the card offers Stop. */
    private fun watchdog(what: String) = viewModelScope.launch {
        kotlinx.coroutines.delay(60_000)
        AppLog.i("Quiz: still waiting after 60 s: $what; engine calls running or queued: ${app.engine.activity.value.joinToString { it.kind.name }.ifEmpty { "none" }}")
        _state.update { it.copy(slow = true) }
    }

    /** Stop on a card that waits too long: the search is stopped and the card goes back to where it was. */
    fun stopWaiting() {
        AppLog.i("Quiz: stopped by the user after waiting")
        app.engine.stopSearch()
        work?.cancel()
        work = null
        _state.update { it.copy(busy = false, reanalyzing = false, slow = false, message = "Stopped.") }
    }

    /**
     * The verdict on the answer ([move], or [cube] / [cubeAnswer]) to [sp] by analysis [a]; a play outside its
     * candidates is analyzed with [engine] (the analysis engine when null).
     */
    private suspend fun judge(
        sp: SavedPosition, a: PositionAnalysis, move: Move?, cube: DecisionKind?, cubeAnswer: CubeAnswer?, s: Settings, engine: EngineKind?,
    ): QuizResult {
        val p = sp.position
        val factor = factorOf(p)
        // Neither a play nor a cube action: a timed quiz ran out. The engine's best is still shown.
        if (move == null && cube == null) return QuizResult(
            right = false, error = 0f, severity = Severity.NONE, timedOut = true, youText = answerText(p, MyAnswer(timedOut = true)),
            bestMove = a.checker?.candidates?.firstOrNull()?.move,
            bestCube = if (p.dice == null) bestCube(p, a) else null,
            bestCubeAnswer = if (p.dice == null && !p.doubled) bestCubeAnswer(p, a) else null,
            mine = sp.answer?.let { answerText(p, it) }, analysis = a, factor = factor,
        )
        val average = if (s.quizNeedsAverage) libraryAverageError(app) else null
        return if (move != null) {
            val c = a.checker!!
            val best = c.candidates.firstOrNull()
            val eq = playedEquity(p, c, move, s, engine)
            val err = if (eq == null) 0f else ((c.bestEquity - eq) * factor).coerceAtLeast(0f)
            val mine = sp.answer?.move
            val verdict = when {
                mine != null -> if (p.board.applyMove(Player.HUMAN, mine) == p.board.applyMove(Player.HUMAN, move)) QuizVerdict.RIGHT else QuizVerdict.WRONG
                else -> s.quizVerdict(err, average)
            }
            QuizResult(
                verdict == QuizVerdict.RIGHT, verdict == QuizVerdict.NEUTRAL, error = err, severity = XgRules.severity(err), move = move, bestMove = best?.move,
                mine = sp.answer?.let { answerText(p, it) }, equity = eq, bestEquity = best?.equity, analysis = a, factor = factor,
            )
        } else {
            val raw = if (cubeAnswer != null) cubeAnswerError(p, a, cubeAnswer) else cubeError(p, a, cube!!)
            val err = (raw ?: 0f) * factor
            val mine = sp.answer?.cube
            // My answer as a whole decision ("Double, take") is matched whole when the quiz asked for one.
            val mineWhole = sp.answer?.cubeAnswer()
            val verdict = when {
                mine != null && mineWhole != null && cubeAnswer != null -> if (mineWhole == cubeAnswer) QuizVerdict.RIGHT else QuizVerdict.WRONG
                mine != null -> if (mine == cube) QuizVerdict.RIGHT else QuizVerdict.WRONG
                else -> s.quizVerdict(err, average)
            }
            val bestAnswer = if (cubeAnswer != null) bestCubeAnswer(p, a) else null
            QuizResult(
                verdict == QuizVerdict.RIGHT, verdict == QuizVerdict.NEUTRAL, error = err, severity = XgRules.severity(err), cube = cube, cubeAnswer = cubeAnswer,
                bestCube = bestAnswer?.kind ?: bestCube(p, a), bestCubeAnswer = bestAnswer,
                mine = sp.answer?.let { answerText(p, it) }, analysis = a, factor = factor,
            )
        }
    }

    /** [move]'s equity by [c]: from its candidates, else analyzed now with [engine] at [c]'s depth (null without candidates). */
    private suspend fun playedEquity(p: StudyPosition, c: com.boldblot.backgammonplyground.core.CheckerAnalysis, move: Move, s: Settings, engine: EngineKind?): Float? =
        equityOf(p, c, move) ?: if (c.candidates.isEmpty()) null else app.engine.run(engine, Waiting.ANALYSIS) {
            MatchController(this, DiceSource.secure(), AnalysisSettings(plies = c.plies, cubePlies = s.cubeDepth.code))
                .analyzeChecker(p.board, p.ctx(), p.dice!!, move, c.plies).playedEquity
        }

    /** What [ans] costs by [a] after the 1-point factor, like [answerError], but a play outside the candidates is analyzed now. */
    private suspend fun answerCost(p: StudyPosition, a: PositionAnalysis, ans: MyAnswer, s: Settings): Float? {
        answerError(p, a, ans)?.let { return it }
        val move = ans.move ?: return null
        val c = a.checker ?: return null
        if (p.dice == null) return null
        val eq = runCatching { playedEquity(p, c, move, s, null) }
            .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it; AppLog.error("Quiz: the last answer could not be analyzed", it) }
            .getOrNull() ?: return null
        return ((c.bestEquity - eq) * factorOf(p)).coerceAtLeast(0f)
    }

    /**
     * [this] verdict as the quiz asked: [partialOf] (the cube action alone) names the answers without the
     * opponent's, and [claim] (the follow-up "was the double right?") must be right too.
     */
    private fun QuizResult.withAsked(p: StudyPosition, a: PositionAnalysis, s: Settings, partialOf: CubeAnswer?, claim: Boolean?): QuizResult {
        var r = this
        if (partialOf != null) {
            val best = bestCubeAnswer(p, a)
            val three = s.quizMyCube == QuizMyCube.THREE
            r = r.copy(
                youText = if (partialOf.double) "Double" else if (three) partialOf.label else "No double",
                bestText = best?.let { b -> if (b.double) "Double" else if (three) b.label else "No double" },
            )
        }
        if (claim != null) {
            val engine = doubleWasRight(p, a)
            val claimRight = engine == null || engine == claim
            r = r.copy(doubleClaim = claim, doubleRight = engine, right = r.right && claimRight, neutral = r.neutral && claimRight)
        }
        return r
    }

    /**
     * "Analyze again" on the result: analyzes the position with [r]'s engine and depths, keeps the new analysis
     * on the position and judges the answer again by it. If right / missed changes, the position's quiz counts
     * and this round's score change with it.
     */
    fun reanalyze(r: ReanalyzeRequest) {
        val st = _state.value
        val old = st.result ?: return
        val sp = st.current ?: return
        if (st.reanalyzing) return
        val s = st.settings
        val token = cardToken
        _state.update { it.copy(reanalyzing = true, slow = false, message = null) }
        work = viewModelScope.launch {
            val t0 = android.os.SystemClock.elapsedRealtime()
            val dog = watchdog("analyze again of position ${sp.id} (${sp.position.xgid})")
            AppLog.i("Quiz: analyze again, position ${sp.id}, ${r.engine.label} ${r.checker.label()} / ${r.cube.label(cube = true)}, ${sp.position.xgid}")
            try {
                val p = sp.position
                // The answer just given is searched with the rest, so judging it again needs no second search.
                val a = analyzePosition(app, p, r.engine, r.checker, r.cube, Waiting.ANALYSIS, keep = keepMoves(sp) + listOfNotNull(old.move))
                AppLog.i("Quiz: analyze again of position ${sp.id} done in ${android.os.SystemClock.elapsedRealtime() - t0} ms" + if (token != cardToken) " (the quiz had moved on)" else "")
                val kept = !old.deleted && old.removed == null && !detached
                if (kept) app.positions.setAnalysis(sp.id, a)
                // A set keeps the new analysis too (and the answer judged again by it, below).
                if (set != null) app.sets.setAnalysis(sp.id, a)
                // A saved answer that the new analysis calls an error: the card asks what to do with it.
                val note = sp.answer?.takeIf { kept }?.let { mine ->
                    val cost = answerCost(p, a, mine, s) ?: return@let null
                    if (s.quizVerdict(cost, if (s.quizNeedsAverage) libraryAverageError(app) else null) == QuizVerdict.RIGHT) null
                    else SavedAnswerNote(answerText(p, mine), cost / factorOf(p))
                }
                rejudge(sp, a, old, r.engine, "Analyzed again: ${a.label}.", note, token)
                AppLog.i("Quiz: position ${sp.id} judged again")
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLog.error("Quiz analysis failed", e)
                if (token == cardToken) _state.update { it.copy(reanalyzing = false, message = "Analysis failed: ${e.message}") }
            } finally {
                dog.cancel()
                _state.update { it.copy(slow = false) }
            }
        }
    }

    /**
     * The answer [old] to [sp] judged again by analysis [a] (after "Analyze again", or a change of the saved
     * answer). If right / missed changes, the position's quiz counts and this round's score change with it.
     */
    private suspend fun rejudge(sp: SavedPosition, a: PositionAnalysis, old: QuizResult, engine: EngineKind?, message: String, note: SavedAnswerNote?, token: Int) {
        val s = _state.value.settings
        val p = sp.position
        val kept = !old.deleted && old.removed == null && !detached
        // An answer of the cube action alone is judged again with the opponent's best answer by the new analysis.
        val partialOf = old.cubeAnswer.takeIf { old.youText != null }
        val asked = partialOf?.let { withBestResponse(p, a, it.double) } ?: old.cubeAnswer
        val fresh = judge(sp.copy(analysis = a), a, old.move, old.cube, asked, s, engine).withAsked(p, a, s, partialOf, old.doubleClaim)
        val flipped = fresh.verdict != old.verdict
        if (set != null && !set.friend && flipped) app.sets.setLast(sp.id, fresh.verdict, MyAnswer(move = old.move, cube = old.cube))
        val counted = if (kept && keep && flipped) app.positions.fixResult(sp.id, old.verdict, fresh.verdict)?.let { sp.copy(entity = it) } else null
        val result = fresh.copy(
            trend = old.trend,
            played = sp.played?.let { answerWithError(p, a, it, s.errorUnit) },
            counts = counted?.let(::quizCountText) ?: old.counts, deleted = old.deleted, removed = old.removed,
            favourite = old.favourite, learnedByHand = old.learnedByHand, savedNote = note, srs = old.srs,
            practice = old.practice,
        )
        val adjust = !old.practice
        if (token != cardToken) {
            // The quiz moved on while this ran: the position keeps its new analysis and the round its new score, and
            // only this card's entry in the history is updated (keeping its own practice flag), not what is on the screen.
            var matched: QuizCard? = null
            _state.update {
                val target = it.history.firstOrNull { c -> c.token == token } ?: return@update it
                matched = target
                val adjustScore = !target.result.practice
                it.copy(
                    history = replaceRejudgedCard(it.history, token, a, result),
                    queue = it.queue.map { q -> if (q.id == sp.id) q.copy(analysis = a, entity = counted?.entity ?: q.entity) else q },
                    right = it.right + if (adjustScore) (if (fresh.right) 1 else 0) - (if (old.right) 1 else 0) else 0,
                    neutral = it.neutral + if (adjustScore) (if (fresh.neutral) 1 else 0) - (if (old.neutral) 1 else 0) else 0,
                    totalError = it.totalError + if (adjustScore) fresh.error / fresh.factor - old.error / old.factor else 0f,
                )
            }
            val found = matched
            if (found != null) AppLog.i("Quiz: rejudged card ${sp.id} updated in history (token $token, practice=${found.result.practice})")
            else AppLog.i("Quiz: rejudged card ${sp.id} skipped (round moved on)")
            return
        }
        _state.update {
            it.copy(
                reanalyzing = false, result = result.copy(srs = it.result?.srs ?: result.srs), candidate = null,
                queue = it.queue.mapIndexed { i, q -> if (i == 0) sp.copy(analysis = a, entity = counted?.entity ?: q.entity) else q },
                right = it.right + if (adjust) (if (fresh.right) 1 else 0) - (if (old.right) 1 else 0) else 0,
                neutral = it.neutral + if (adjust) (if (fresh.neutral) 1 else 0) - (if (old.neutral) 1 else 0) else 0,
                totalError = it.totalError + if (adjust) fresh.error / fresh.factor - old.error / old.factor else 0f,
                message = message + if (flipped) " The verdict changed." else "",
            )
        }
    }

    /**
     * A long press on play [i] of the result's analysis: that play searched to the analysis's full depth; the position keeps the
     * new analysis and the answer is judged again by it.
     */
    fun deepenCandidate(i: Int) {
        val st = _state.value
        st.viewing?.let { deepenPast(it, i); return }
        val old = st.result ?: return
        val sp = st.current ?: return
        val ch = old.analysis.checker ?: return
        val c = ch.candidates.getOrNull(i) ?: return
        val dice = sp.position.dice ?: return
        if (st.reanalyzing) return
        if (c.plies == ch.candidates.first().plies) { _state.update { it.copy(message = "That play is already searched to full depth.") }; return }
        val token = cardToken
        _state.update { it.copy(reanalyzing = true, slow = false, message = null) }
        work = viewModelScope.launch {
            val dog = watchdog("deepening a play of position ${sp.id} (${sp.position.xgid})")
            try {
                val p = sp.position
                val new = deepenMove(app, null, p.board, Player.HUMAN, p.ctx(), dice, ch, c.move, st.settings.cubeDepth(p.setup.matchLength > 0).code)
                val a = old.analysis.copy(checker = new)
                val kept = !old.deleted && old.removed == null && !detached
                if (kept) app.positions.setAnalysis(sp.id, a)
                if (set != null) app.sets.setAnalysis(sp.id, a)
                rejudge(sp, a, old, null, "Play searched to full depth.", null, token)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLog.error("Quiz: deepening a play failed", e)
                if (token == cardToken) _state.update { it.copy(reanalyzing = false, message = "Analysis failed: ${e.message}") }
            } finally {
                dog.cancel()
                _state.update { it.copy(slow = false) }
            }
        }
    }

    /** The note after "Analyze again": the saved answer stays as it is. */
    fun keepSavedAnswer() = _state.update { it.copy(result = it.result?.copy(savedNote = null)) }

    /**
     * The note after "Analyze again": the saved answer becomes the analysis's best ([toBest]) or is cleared, and
     * the answer is judged again.
     */
    fun changeSavedAnswer(toBest: Boolean) {
        val st = _state.value
        val old = st.result ?: return
        val sp = st.current ?: return
        if (old.savedNote == null || st.reanalyzing || detached) return
        val a = old.analysis
        val p = sp.position
        val best = if (!toBest) null else a.checker?.candidates?.firstOrNull()?.let { MyAnswer(move = it.move) }
            ?: (if (p.doubled) bestCube(p, a)?.let { MyAnswer(cube = it) } else cubeAnswerChoices(p).minByOrNull { answerError(p, a, it) ?: Float.MAX_VALUE })
        if (toBest && best == null) return
        val token = cardToken
        _state.update { it.copy(reanalyzing = true, message = null) }
        viewModelScope.launch {
            try {
                app.positions.setAnswer(sp.id, best)
                rejudge(sp.copy(answer = best), a, old, null, if (best == null) "Saved answer cleared." else "Saved answer: ${answerText(p, best)}.", null, token)
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLog.error("Quiz: the saved answer could not be changed", e)
                if (token == cardToken) _state.update { it.copy(reanalyzing = false, message = "Analysis failed: ${e.message}") }
            }
        }
    }

    /** The next position; a missed one comes back at the end with "Repeat until all are right". */
    fun next() {
        // A grade tapped just before is still being saved (it may decide whether the card comes back): wait for it, once.
        if (gradeLock.isLocked) {
            if (nextWaiting) return
            nextWaiting = true
            viewModelScope.launch { gradeLock.withLock { }; nextWaiting = false; next() }
            return
        }
        val st = _state.value
        val r = st.result ?: return
        val cur = st.current ?: return
        // A missed position (or one you graded "I guessed") comes back a few cards later, up to three times, when the quiz asks for it;
        // otherwise the old setting puts it at the end of the round.
        val missed = r.verdict == QuizVerdict.WRONG || r.srs?.rating == Fsrs.Rating.AGAIN
        val tries = relearnTries[cur.id] ?: 0
        // A saved quick quiz can carry the switch after spaced repetition was turned off: then it does nothing.
        val useRelearn = spec.relearn && st.settings.srsEnabled
        val back = useRelearn && !detached && !friend && missed && tries < Relearn.MAX_TRIES && !r.deleted && r.removed == null
        val again = !useRelearn && r.verdict == QuizVerdict.WRONG && st.settings.quizRepeat && !r.deleted && r.removed == null
        val rest = if (back) Relearn.reinsert(st.queue.drop(1), cur) else st.queue.drop(1) + if (again) listOf(cur) else emptyList()
        if (back) {
            relearnTries[cur.id] = tries + 1
            AppLog.i("Quiz: position ${cur.id} comes back after ${minOf(Relearn.GAP, st.queue.size - 1)} cards (try ${tries + 1} of ${Relearn.MAX_TRIES})")
        }
        AppLog.i("Quiz: next after position ${cur.id}" + if (st.reanalyzing) " (analyze again still running)" else "")
        val cardTok = cardToken
        cardToken++
        _state.update { it.copy(queue = rest, total = if (back && it.countRepeats) it.total + 1 else it.total, result = null, finished = rest.isEmpty(), history = it.history + QuizCard(cur, r, st.flipped, token = cardTok), viewing = null, reanalyzing = false, slow = false) }
        if (rest.isNotEmpty()) show()
    }

    /** A long press on a play of an answered card browsed back to: that play searched to full depth (the verdict stays). */
    private fun deepenPast(at: Int, i: Int) {
        val st = _state.value
        val card = st.history.getOrNull(at) ?: return
        val ch = card.result.analysis.checker ?: return
        val c = ch.candidates.getOrNull(i) ?: return
        val p = card.position.position
        val dice = p.dice ?: return
        if (st.reanalyzing) return
        if (c.plies == ch.candidates.first().plies) { _state.update { it.copy(message = "That play is already searched to full depth.") }; return }
        _state.update { it.copy(reanalyzing = true, message = null) }
        viewModelScope.launch {
            try {
                AppLog.i("Quiz: deepening a play of answered card ${card.position.id} (${p.xgid})")
                val new = deepenMove(app, null, p.board, Player.HUMAN, p.ctx(), dice, ch, c.move, st.settings.cubeDepth(p.setup.matchLength > 0).code)
                val a = card.result.analysis.copy(checker = new)
                if (!detached && !card.result.deleted && card.result.removed == null) app.positions.setAnalysis(card.position.id, a)
                if (set != null) app.sets.setAnalysis(card.position.id, a)
                _state.update { s ->
                    s.copy(
                        history = s.history.toMutableList().also { l -> if (at < l.size) l[at] = card.copy(result = card.result.copy(analysis = a)) },
                        reanalyzing = false, message = "Play searched to full depth.",
                    )
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                AppLog.error("Quiz: deepening a play of an answered card failed", e)
                _state.update { it.copy(reanalyzing = false, message = "Analysis failed: ${e.message}") }
            }
        }
    }

    /** The arrow back: the card answered before the one shown (view only). */
    fun back() = _state.update {
        val at = it.viewing ?: it.history.size
        if (at <= 0) it else it.copy(viewing = at - 1, candidate = null, view = ReviewView.ARROWS)
    }

    /** The arrow forward: the next answered card, then the current one again. */
    fun forward() = _state.update {
        val at = it.viewing ?: return@update it
        it.copy(viewing = if (at + 1 < it.history.size) at + 1 else null, candidate = null, view = ReviewView.ARROWS)
    }

    /** Files the card shown (the current one, or an answered one) in [folders] instead of its folders now. */
    fun moveToFolders(id: Long, folders: Set<Long>) {
        if (detached) return
        viewModelScope.launch {
            app.positions.setCategories(id, folders)
            _state.update { it.copy(message = if (folders.isEmpty()) "Out of all folders." else "Moved.") }
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    fun setView(v: ReviewView) = _state.update { it.copy(view = v) }

    /** Shows play [i] of the analysis on the board (null: the best play and the answer). */
    fun selectCandidate(i: Int?) = _state.update { it.copy(candidate = i) }

    /** Deletes the answered position from My positions and all its folders (Undo: [undoDelete]). */
    fun deleteCurrent() {
        if (detached) return
        val st = _state.value
        val r = st.result ?: return
        val sp = st.current ?: return
        if (r.deleted || r.removed != null) return
        viewModelScope.launch {
            val d = app.positions.removeForUndo(sp.id) ?: return@launch
            gone += sp.id
            _state.update {
                it.copy(
                    result = if (it.current?.id == sp.id) it.result?.copy(removed = d) else it.result,
                    deleted = it.deleted + 1, lastRemoved = d,
                )
            }
        }
    }

    /** The Learned chip on the result: into Learned, or (tapped again) back. A favourite stays out of Learned. */
    fun toggleLearned(resetCounters: Boolean = false) {
        if (detached) return
        val st = _state.value
        val r = st.result ?: return
        val sp = st.current ?: return
        if (r.removed != null || r.favourite || (r.deleted && !r.learnedByHand)) return
        viewModelScope.launch {
            val back = r.learnedByHand
            if (back) {
                app.positions.unlearn(listOf(sp.id), resetCounters)
                gone -= sp.id
            } else {
                app.positions.learn(sp.id, st.settings.learnedKeep)
                gone += sp.id
            }
            val by = if (back) -1 else 1
            _state.update {
                it.copy(
                    result = it.result?.copy(deleted = !back, learnedByHand = !back),
                    deleted = it.deleted + by, learned = it.learned + by,
                )
            }
        }
    }

    /** A position that went to Learned in this round, put back from the summary. */
    fun putBack(id: Long, resetCounters: Boolean) {
        if (detached) return
        viewModelScope.launch {
            app.positions.unlearn(listOf(id), resetCounters)
            gone -= id
            _state.update { st ->
                st.copy(
                    history = st.history.map { c ->
                        if (c.position.id == id && c.result.deleted) c.copy(result = c.result.copy(deleted = false, learnedByHand = false)) else c
                    },
                    deleted = (st.deleted - 1).coerceAtLeast(0), learned = (st.learned - 1).coerceAtLeast(0),
                )
            }
        }
    }

    /** The star on the result: into Favourites (out of Learned, if the Learned chip just sent it there), or out. */
    fun toggleFavourite() {
        if (detached) return
        val st = _state.value
        val r = st.result ?: return
        val sp = st.current ?: return
        if (r.removed != null || (r.deleted && !r.learnedByHand)) return
        viewModelScope.launch {
            app.positions.setFavourite(sp.id, !r.favourite)
            val backFromLearned = r.learnedByHand
            if (backFromLearned) gone -= sp.id
            val by = if (backFromLearned) 1 else 0
            _state.update {
                it.copy(
                    result = it.result?.copy(favourite = !r.favourite, deleted = false, learnedByHand = false),
                    deleted = it.deleted - by, learned = it.learned - by,
                )
            }
        }
    }

    /** Puts back the position deleted last with Delete. */
    fun undoDelete(d: DeletedPosition) {
        viewModelScope.launch {
            app.positions.restore(d)
            gone -= d.entity.id
            _state.update {
                it.copy(
                    result = if (it.result?.removed == d) it.result.copy(removed = null) else it.result,
                    deleted = (it.deleted - 1).coerceAtLeast(0), lastRemoved = null,
                )
            }
        }
    }

    // Last, after every property: what it starts can run right here, before the constructor is done.
    init {
        viewModelScope.launch {
            val s = app.settings.settings.first()
            if (set != null) {
                val cards = app.sets.cards(set.setId)
                // A number of positions: that many at random, or in the set's order from where the last quiz stopped.
                all = when {
                    set.count <= 0 || set.count >= cards.size -> if (set.shuffle) cards.shuffled() else cards
                    set.shuffle -> cards.shuffled().take(set.count)
                    else -> (cards.drop(set.start) + cards.take(set.start)).take(set.count)
                }
                gameTitle = app.sets.set(set.setId)?.name
            } else if (game != null) {
                // The priority and the limit pick the decisions once; "Repeat" asks the same ones.
                gameQuizDecisions(app, game.matchId)?.let { (m, ds) ->
                    val (cards, their) = gameQuizCards(m, com.boldblot.backgammonplyground.core.GameQuiz.pick(ds, game.rules))
                    all = cards; theirs = their; gameTitle = matchTitle(m)
                }
            } else all = spec.pick(quizPositions(app, spec.folders), s)
            _state.update { it.copy(loading = false, settings = s) }
            start()
            // Settings opened from the quiz apply when it comes back (the round's cards stay as they are).
            app.settings.settings.collect { n -> _state.update { it.copy(settings = n) } }
        }
    }
}

/** Cards ahead while the look-ahead is slower than the player. */
private const val AHEAD_BEHIND = 3
private const val AHEAD_KEY = "quiz"
