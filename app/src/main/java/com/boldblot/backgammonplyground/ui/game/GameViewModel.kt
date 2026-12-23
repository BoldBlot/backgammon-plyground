package com.boldblot.backgammonplyground.ui.game

import com.boldblot.backgammonplyground.engine.Waiting
import com.boldblot.backgammonplyground.AppLog
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boldblot.backgammonplyground.BuildConfig
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.LuckFill
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.AnalysisSettings
import com.boldblot.backgammonplyground.core.WinningChances
import com.boldblot.backgammonplyground.core.BAR
import com.boldblot.backgammonplyground.core.MaxBearOff
import com.boldblot.backgammonplyground.core.TapPlays
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CheckerAnalysis
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.Dice
import com.boldblot.backgammonplyground.core.DiceSource
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.Feedback
import com.boldblot.backgammonplyground.core.FirstTry
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.core.GameResult
import com.boldblot.backgammonplyground.core.MatchController
import com.boldblot.backgammonplyground.core.MatchRules
import com.boldblot.backgammonplyground.core.MatchState
import com.boldblot.backgammonplyground.core.MistakeRate
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MoveGenerator
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.MoveOptions
import com.boldblot.backgammonplyground.core.OFF
import com.boldblot.backgammonplyground.core.PerformanceTotals
import com.boldblot.backgammonplyground.core.Phase
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Reanalysis
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.Step
import com.boldblot.backgammonplyground.core.Summaries
import com.boldblot.backgammonplyground.core.WinType
import com.boldblot.backgammonplyground.data.AnalysisTiming
import com.boldblot.backgammonplyground.data.CpuArrows
import com.boldblot.backgammonplyground.data.GameKey
import com.boldblot.backgammonplyground.data.MatchReport
import com.boldblot.backgammonplyground.data.MeterMode
import com.boldblot.backgammonplyground.data.QuickCubeCheck
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.data.TrainingMode
import com.boldblot.backgammonplyground.ui.board.ArrowColors
import com.boldblot.backgammonplyground.ui.board.MoveArrow
import com.boldblot.backgammonplyground.ui.board.arrowsFor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the player sees at the end of a game. */
data class GameOverInfo(
    val result: GameResult,
    val gamePerformance: PerformanceTotals,
    val cpuPerformance: PerformanceTotals,
    val score: List<Int>,
    val matchOver: Boolean,
    val matchWinner: Int?,
    val isMoney: Boolean,
    val matchId: Long,
    val gameNumber: Int,
    /** Match length (0 = money session). */
    val matchLength: Int,
    /** This game's [com.boldblot.backgammonplyground.core.GameSummary.luckAdjusted]. */
    val luckAdjusted: Double? = null,
    /** All games of the match or session so far, this one included. */
    val match: MatchReport?,
    /** The human's errors and blunders: of the whole match with [afterMatch], otherwise of this game. */
    val mistakes: Int = 0,
    /** The match is over and its mistakes were held back for now ([TrainingMode.AFTER_GAME]). */
    val afterMatch: Boolean = false,
    /** The game the mistake review opens on (the first with a mistake). */
    val reviewGame: Int = gameNumber,
    /** Played without analysis ([AnalysisTiming.NONE]): the summary offers to analyze the match now. */
    val offerAnalysis: Boolean = false,
    /** Marked positions "Review marked" shows: in this game, or in the whole match when it is over. */
    val marked: Int = 0,
    /** The game "Review marked" opens on (the first with a marked position). */
    val markedGame: Int = gameNumber,
    /** Decisions left unanalyzed by Stop: PR and mistakes count only the analyzed ones. */
    val notAnalyzed: Int = 0,
    /** A practice game: one game from a position, no match. */
    val practice: Boolean = false,
)

/** "Try again" training: the prompt names the mistake; the answer shows only when asked ([revealed]). */
data class RetryUi(val revealed: Boolean = false)

/** A short notice drawn in the middle of the board for a turn without a choice. */
data class BoardNotice(val kind: Kind, val title: String, val detail: String? = null) {
    enum class Kind { NO_MOVE, FORCED }
}

/** A roll to enter (Settings → Play → Manual dice): the opening roll (one die each, no tie) or [player]'s roll. */
data class DiceRequest(
    val opening: Boolean, val player: Int,
    /** An opening tie may be entered: it doubles the stake (automatic doubles). */
    val tieDoubles: Boolean = false,
)

data class GameUiState(
    val loading: Boolean = true,
    /** Manual dice: the roll the player is asked to enter. */
    val diceRequest: DiceRequest? = null,
    val match: MatchState? = null,
    /** False if the player left this match out of the statistics. */
    val inStats: Boolean = true,
    /** Board as displayed (includes the human's partial move and CPU animation). */
    val board: Board = Board.INITIAL,
    val busy: Boolean = false,
    val busyText: String? = null,
    /** Human move input. */
    val steps: List<Step> = emptyList(),
    val movable: Set<Int> = emptySet(),
    /** The human's dice in display order; a tap on a checker uses the left die first. */
    val diceOrder: List<Int> = emptyList(),
    /** Per displayed die: 0 = available, 0.5 = half used (doubles), 1 = used. */
    val diceDim: List<Float> = emptyList(),
    /** Briefly true after a tap that cannot be played (red outline on the dice). */
    val diceError: Boolean = false,
    /** The computer's last roll, shown greyed until the human rolls or doubles. */
    val cpuLastDice: Dice? = null,
    val moveComplete: Boolean = false,
    val noLegalMove: Boolean = false,
    /** Practice mode prompt. */
    val feedback: Feedback? = null,
    /** Set while the prompt is a "Try again" one. */
    val retry: RetryUi? = null,
    /** Board shown instead of the live one while studying a move (with arrows). */
    val preview: Board? = null,
    val previewArrows: List<MoveArrow> = emptyList(),
    /** Candidate whose arrow is shown (index into the analysis list), -1 = played vs best. */
    val previewCandidate: Int? = null,
    val hint: CheckerAnalysis? = null,
    val cubeHint: CubeEval? = null,
    val hinted: Boolean = false,
    /** The mark is on: the player's next decision will be marked. */
    val marking: Boolean = false,
    /** Looking at the position of an earlier decision of this game (index into its decisions), with the arrows; null = the game. */
    val viewing: Int? = null,
    val message: String? = null,
    /** CPU's last move, drawn as markers (human orientation indices). */
    val lastCpuSteps: List<Step> = emptyList(),
    /** Points (CPU orientation) where [lastCpuSteps] hit. */
    val lastCpuHits: Set<Int> = emptySet(),
    val gameOver: GameOverInfo? = null,
    val settings: Settings = Settings(),
    val meter: List<Float>? = null,
    val error: String? = null,
    /** Autofinish is playing the human's side (a tap anywhere stops it). */
    val autoFinishing: Boolean = false,
    /** "No move" / "Forced move" sign in the middle of the board, shown for a moment. */
    val notice: BoardNotice? = null,
    /** Resignation chosen while it was not the human's turn; offered at their next turn. */
    val queuedResign: WinType? = null,
    /** Decisions of this match still waiting for the background analysis. */
    val analysisLeft: Int = 0,
    /** Roughly how long those will take (ms; null until a decision has been timed). */
    val analysisEta: Long? = null,
    /** "Keep rolling": roll for the human even when they could double (until the cube changes or the game ends). */
    val keepRolling: Boolean = false,
    /** Max Bearoff is on for this game (the chip): bear-offs without contact take off the most checkers. */
    val maxBearOff: Boolean = false,
    /** The meter in [MeterMode.BAR] shows its numbers after a tap, until the human's next decision. */
    val meterNumbers: Boolean = false,
)

/** The indices of the decisions the arrows to earlier positions step through: the player's own, not played by autofinish. */
fun viewableDecisions(m: MatchState): List<Int> =
    m.game.decisions.indices.filter { m.game.decisions[it].let { d -> d.player == Player.HUMAN && !d.auto } }

/**
 * The decision a mistake card is about (its index in the game), which the mark chip marks while the card shows;
 * null without a card. A decision tried again carries its first try, so that is left out of the match.
 */
val GameUiState.feedbackDecision: Int?
    get() {
        val d = feedback?.decision?.copy(firstTry = null) ?: return null
        return match?.game?.decisions?.indexOfLast { it.copy(firstTry = null) == d }?.takeIf { it >= 0 }
    }

/** The arrows to earlier positions can be used: nothing is being moved, asked or analyzed. */
val GameUiState.canView: Boolean
    get() {
        val g = match?.game ?: return false
        return settings.pastPositions && !busy && !autoFinishing && gameOver == null && feedback == null && steps.isEmpty() &&
            g.phase != Phase.OVER && diceRequest == null
    }

/** Autofinish can be started while a game is in progress and nothing else is pending. */
val GameUiState.canAutoFinish: Boolean
    get() {
        val g = match?.game ?: return false
        return !busy && !autoFinishing && gameOver == null && g.phase != Phase.OVER && g.phase != Phase.OPENING
    }

/** The human may resign on their own turn, before or after rolling (not in the middle of a prompt). */
val GameUiState.canResign: Boolean
    get() {
        val g = match?.game ?: return false
        return !busy && feedback == null && g.turn == Player.HUMAN && (g.phase == Phase.PRE_ROLL || g.phase == Phase.MOVING)
    }

/**
 * The human may choose a resignation now that is offered at their next turn: while the computer
 * plays, or while they are closed out and the turns cycle by themselves.
 */
val GameUiState.canQueueResign: Boolean
    get() {
        val g = match?.game ?: return false
        return !canResign && !autoFinishing && gameOver == null && queuedResign == null &&
            g.resignOffer == null && g.phase != Phase.OVER && g.phase != Phase.OPENING
    }

private enum class AutoMode { FINISH, DEBUG }

class GameViewModel(
    val app: PlyGroundApp,
    /** One game from a position, on a screen of its own: the match in progress stays as it is, and nothing here counts or is filed. */
    val practice: com.boldblot.backgammonplyground.core.PracticeStart? = null,
) : ViewModel() {

    private val repo = app.repository
    private val engineService = app.engine
    private val secureDice = DiceSource.secure()
    /** Debug builds only: dice values queued for the next rolls. */
    private val forcedDice = ArrayDeque<Int>()
    /** Dice values queued for the next rolls: debug builds' forced dice, and the dice entered with manual dice. */
    private val queuedDice = object : DiceSource {
        override fun die() = forcedDice.removeFirstOrNull() ?: secureDice.die()
        override fun ready() = !settings.manualDice || forcedDice.size >= 2
    }
    private val controller = MatchController(app.engine.analysis, queuedDice, opponents = { app.engine.of(it) })
    /** The answer to [GameUiState.diceRequest] (null: the player cancelled their roll). */
    private var diceAnswer: CompletableDeferred<Pair<Int, Int>?>? = null

    private val _state = MutableStateFlow(GameUiState())
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    private var options: MoveOptions? = null
    /**
     * Who plays the human's side: [AutoMode.FINISH] = autofinish (the engine at World Class, to the end of the
     * game, not analyzed or counted); [AutoMode.DEBUG] = debug builds' auto-play (with random
     * mistakes, analyzed as usual, across games); null = the human.
     */
    private var autoMode: AutoMode? = null
    private var autoJob: Job? = null
    /** State the running [autoJob] acts on (a step starts the next one before it ends). */
    private var autoFor: MatchState? = null
    private var cpuJob: Job? = null
    /** Plays the human's turn when there is no choice (no legal move, or a forced move). */
    private var humanAutoJob: Job? = null
    /** State the running [humanAutoJob] acts on. */
    private var humanAutoFor: MatchState? = null
    /** Match to continue with after the game-over panel is dismissed. */
    private var pendingNext: MatchState? = null
    private var noticeJob: Job? = null

    private val settings: Settings get() = _state.value.settings

    // ---- lifecycle of a match ----------------------------------------------------------

    /** Keeps the match in progress; a practice game lives only on its screen until it ends. */
    private suspend fun saveCurrent(m: MatchState) { if (practice == null) repo.saveCurrent(m) }
    private suspend fun clearCurrent() { if (practice == null) repo.clearCurrent() }

    private suspend fun startPractice(p: com.boldblot.backgammonplyground.core.PracticeStart) {
        val id = repo.createMatch(p.rules, p.level, p.mistakes?.takeIf { p.level == CpuLevel.MISTAKES }, p.engine)
        repo.setInStats(id, false)
        val m = p.match(id)
        AppLog.i("Practice game $id from ${com.boldblot.backgammonplyground.core.PositionIds.toXgid(p.position)} against ${m.opponentLabel}")
        _state.update { it.copy(loading = false, inStats = false) }
        resume(m)
    }

    /** The practice screen closes: an unfinished game leaves nothing behind. */
    override fun onCleared() {
        val m = _state.value.match ?: return
        if (practice != null && m.game.phase != Phase.OVER) {
            AppLog.i("Practice game ${m.id} left unfinished")
            app.appScope.launch { repo.finishMatch(m, practice = true) }
        }
    }

    fun newMatch(rules: MatchRules, level: CpuLevel, mistakes: MistakeRate?, engine: EngineKind) {
        cpuJob?.cancel()
        stopAutoFinish()
        viewModelScope.launch {
            _state.value.match?.let { old -> if (!old.isOver) repo.finishMatch(old, abandoned = true) }
            val rate = mistakes?.takeIf { level == CpuLevel.MISTAKES }
            val id = repo.createMatch(rules, level, rate, engine)
            val m = MatchState(id = id, rules = rules, cpuLevel = level, mistakes = rate, engine = engine)
            pendingNext = null
            analyzedNow.clear()
            _state.update { GameUiState(loading = false, settings = it.settings) }
            startGame(m)
        }
    }

    /** Leaves the current match out of the statistics and rating, or counts it again. */
    fun toggleInStats() {
        val m = _state.value.match ?: return
        val on = !_state.value.inStats
        _state.update { it.copy(inStats = on) }
        viewModelScope.launch { repo.setInStats(m.id, on) }
    }

    /** Abandons the current match (statistics of finished games are kept). */
    fun abandonMatch() {
        cpuJob?.cancel()
        stopAutoFinish()
        val m = _state.value.match ?: return
        viewModelScope.launch {
            repo.finishMatch(m, abandoned = !m.rules.isMoney, practice = practice != null)
            clearCurrent()
            pendingNext = null
            _state.update { GameUiState(loading = false, settings = it.settings) }
        }
    }

    /**
     * Gives up the whole match: it counts as lost, in the statistics and the rating. The game in progress is dropped,
     * unless it is the only one (a match with no games would not be kept): then it is stored as resigned.
     */
    fun resignMatch() {
        cpuJob?.cancel()
        stopAutoFinish()
        val current = pendingNext ?: _state.value.match ?: return
        if (current.rules.isMoney || current.isOver) return
        viewModelScope.launch {
            var lost = current.copy(winner = Player.CPU)
            if (repo.games(current.id).isEmpty()) {
                val m = withAnalyzed(current)
                val game = m.game.copy(
                    phase = Phase.OVER, dice = null, resignOffer = null,
                    result = GameResult(Player.CPU, WinType.SINGLE, m.game.cube.value, resigned = true),
                )
                repo.saveFinishedGame(m.copy(game = game), Summaries.of(game, m.rules.length))
                if (game.decisions.any { it.pending }) {
                    pendingGames += GameKey(m.id, m.gameNumber)
                    startBackgroundAnalysis()
                }
                lost = lost.copy(score = listOf(m.score[Player.HUMAN], m.score[Player.CPU] + game.cube.value))
            }
            AppLog.i("Match ${current.id} resigned at ${lost.score[Player.HUMAN]}-${lost.score[Player.CPU]} to ${current.rules.length}")
            repo.finishMatch(lost)
            clearCurrent()
            pendingNext = null
            _state.update { GameUiState(loading = false, settings = it.settings) }
        }
    }

    /**
     * Manual dice: asks the player for a roll and queues it for the controller. False if they
     * cancelled (only their own roll can be cancelled). With manual dice off, or a roll already
     * queued, nothing is asked.
     */
    private suspend fun enterDice(opening: Boolean, player: Int, tieDoubles: Boolean = false): Boolean {
        if (!settings.manualDice || forcedDice.size >= 2) return true
        val answer = CompletableDeferred<Pair<Int, Int>?>()
        diceAnswer = answer
        _state.update { it.copy(diceRequest = DiceRequest(opening, player, tieDoubles)) }
        val dice = try { answer.await() } finally {
            diceAnswer = null
            _state.update { it.copy(diceRequest = null) }
        }
        if (dice == null) return false
        forcedDice.clear()
        forcedDice += listOf(dice.first, dice.second)
        // Entered dice leave the match out of the statistics unless the player counts them (Settings).
        val m = _state.value.match
        if (m != null && !settings.manualDiceStats && _state.value.inStats) {
            _state.update { it.copy(inStats = false) }
            repo.setInStats(m.id, false)
        }
        return true
    }

    /** The player entered the dice asked for (null: cancelled their own roll). */
    fun answerDice(dice: Pair<Int, Int>?) {
        diceAnswer?.complete(dice)
    }

    private suspend fun startGame(start: MatchState) {
        var m = start
        // Entering the dice: the board shows while they are asked for.
        if (settings.manualDice) {
            setMatch(m, message = null)
            saveCurrent(m)
        }
        while (true) {
            forcedDice.clear()
            enterDice(opening = true, player = Player.HUMAN, tieDoubles = controller.autoDoubleDue(m))
            // A tie entered by hand with automatic doubles: the stake doubles, then the roll is asked for again.
            if (forcedDice.size != 2 || forcedDice[0] != forcedDice[1] || !controller.autoDoubleDue(m)) break
            m = controller.openingTie(m, forcedDice[0])
            setMatch(m, message = "Automatic double (${forcedDice[0]}-${forcedDice[0]}): the cube is at ${m.game.cube.value}. Enter the roll again.")
            saveCurrent(m)
        }
        val opened = engine { controller.openingRoll(m) }
        val g = opened.game
        val opening = g.rolls.last().dice
        val starter = if (g.turn == Player.HUMAN) "You start" else "Computer starts"
        _state.update { it.copy(keepRolling = false, maxBearOff = false) }
        val ties = g.autoTies
        val doubles = if (ties.isEmpty()) "" else {
            val rolls = ties.joinToString { "$it-$it" }
            AppLog.i("Automatic doubles (limit ${opened.rules.autoDoubles}): ties $rolls, cube ${g.cube.value}")
            (if (ties.size == 1) "Automatic double" else "${ties.size} automatic doubles") + " ($rolls): the cube is at ${g.cube.value}. "
        }
        setMatch(opened, message = doubles + "Opening roll: you ${opening.d1}, computer ${opening.d2}. $starter.")
        continueFlow()
    }

    private fun resume(m: MatchState) {
        setMatch(m, message = null)
        if (m.game.phase == Phase.PRE_ROLL) _state.update { it.copy(cpuLastDice = m.game.opponentLastRoll(Player.HUMAN)) }
        if (m.game.phase == Phase.OVER) {
            viewModelScope.launch { handleGameOver(m) }
        } else if (m.game.phase == Phase.OPENING) {
            viewModelScope.launch { startGame(m) }
        } else {
            continueFlow()
        }
    }

    private suspend fun <T> engine(text: String? = null, block: () -> T): T {
        _state.update { it.copy(busy = true, busyText = text) }
        try {
            return kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.GameRun()) { engineService.run(waiting = Waiting.PLAY) { block() } }
        } catch (e: Throwable) {
            if (e !is kotlinx.coroutines.CancellationException) AppLog.error("Engine call failed (${text ?: "no text"})", e)
            throw e
        } finally {
            _state.update { it.copy(busy = false, busyText = null) }
        }
    }

    /** Installs a new match state and recomputes the move input helpers. */
    private fun setMatch(m: MatchState, message: String? = _state.value.message, keepCpuMarkers: Boolean = true) {
        val g = m.game
        if (message != null && message != _state.value.message) {
            AppLog.i("score ${m.score[Player.HUMAN]}-${m.score[Player.CPU]} cube ${g.cube.value} ${g.phase}: $message")
        }
        options = if (g.phase == Phase.MOVING && g.turn == Player.HUMAN && g.dice != null) {
            MoveOptions(g.board, Player.HUMAN, g.dice.d1, g.dice.d2)
        } else null
        val opts = options
        _state.update {
            it.copy(
                match = m, board = g.board, steps = emptyList(),
                movable = opts?.movableFrom(emptyList()) ?: emptySet(),
                diceOrder = g.dice?.highFirst ?: emptyList(),
                diceDim = if (opts != null && g.dice != null) diceDim(opts, emptyList(), g.dice.highFirst, false) else emptyList(),
                diceError = false,
                // The computer's last roll is shown until the human rolls or doubles.
                cpuLastDice = if (g.turn == Player.HUMAN && g.phase == Phase.PRE_ROLL) it.cpuLastDice else null,
                moveComplete = false, noLegalMove = opts != null && !opts.canMove,
                hint = null, cubeHint = null, preview = null, previewArrows = emptyList(), previewCandidate = null, viewing = null,
                hinted = if (g.phase == Phase.MOVING || g.phase == Phase.PRE_ROLL) it.hinted else false,
                message = if (opts != null && !opts.canMove) "You rolled ${g.dice}: no legal move." else message,
                lastCpuSteps = if (keepCpuMarkers) it.lastCpuSteps else emptyList(),
                // "Keep rolling" ends when the cube changes hands.
                keepRolling = it.keepRolling && keepRollingCube == g.cube,
            )
        }
        viewModelScope.launch { saveCurrent(withAnalyzed(m)) }
        if (settings.meter != MeterMode.OFF) updateMeter(m)
    }

    private var meterJob: kotlinx.coroutines.Job? = null

    private fun updateMeter(m: MatchState) {
        meterJob?.cancel()
        if (m.game.phase == Phase.OVER) return
        meterJob = viewModelScope.launch {
            val probs = kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.GameRun()) { engineService.run { WinningChances.forHuman(this, m) } }
            _state.update { it.copy(meter = probs) }
        }
    }

    // ---- flow control ---------------------------------------------------------------

    /** Decides what happens next after any state change. */
    private fun continueFlow() {
        val st = _state.value
        val m = st.match ?: return
        val g = m.game
        // A "Try again" prompt always waits for the player; meanwhile the computer works out its reply.
        if (st.feedback != null && (settings.pauseOnMistake || st.retry != null) && autoMode == null) {
            if (g.turn == Player.CPU && g.resignOffer == null) cpuAhead(m)
            return
        }
        if (g.phase == Phase.OVER && autoMode == AutoMode.FINISH) stopAutoFinish()
        if (g.phase == Phase.OVER && st.queuedResign != null) _state.update { it.copy(queuedResign = null) }
        val queued = st.queuedResign
        if (queued != null && autoMode == null && st.canResign) {
            _state.update { it.copy(queuedResign = null) }
            resign(queued)
            return
        }
        val mode = autoMode
        if (mode != null && g.phase != Phase.OVER && (g.turn == Player.HUMAN || g.phase == Phase.DOUBLED || g.resignOffer != null)) {
            autoStep(m, mode)
            return
        }
        when {
            g.phase == Phase.OVER -> viewModelScope.launch { handleGameOver(m) }
            g.turn == Player.CPU && g.resignOffer != null -> Unit // waiting for the human's answer
            g.turn == Player.CPU && g.phase != Phase.DOUBLED -> runCpu()
            // A roll held back behind a missed double's card: rolled once the card is closed (or on resuming).
            rollHeld(m) -> if (st.feedback == null) roll()
            // Rolls by themselves when there is no cube decision to make, or with "Keep rolling" on.
            g.turn == Player.HUMAN && g.phase == Phase.PRE_ROLL &&
                ((settings.autoRoll && !g.mayDouble(m.rules, m.score)) || st.keepRolling) -> roll()
            g.turn == Player.HUMAN && g.phase == Phase.MOVING -> {
                playIfNoChoice(m)
                thinkAhead(m)
            }
            else -> thinkAhead(m) // waiting for the human
        }
    }

    /**
     * While the player thinks, the engine analyzes their decision ahead (their roll, or their cube
     * decision), so the verdict on what they do is ready sooner: the analysis of their decision then
     * finds it in the engine's cache. Only when decisions are analyzed during play.
     */
    private fun thinkAhead(m: MatchState) {
        val s = controller.settings
        val g = m.game
        if (s.deferred || s.none || autoMode != null || g.turn != Player.HUMAN || g.resignOffer != null) return
        val work: (() -> Unit) = when {
            g.phase == Phase.MOVING && options?.let { it.canMove && !it.isForced } == true -> { { controller.hintMoves(m) } }
            g.phase == Phase.PRE_ROLL && g.mayDouble(m.rules, m.score) -> { { controller.rollCubeEval(m) } }
            else -> return
        }
        if (aheadFor == m) return
        aheadFor = m
        viewModelScope.launch {
            runCatching { kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.GameRun()) { engineService.run { work() } } }.onFailure {
                if (it !is kotlinx.coroutines.CancellationException) AppLog.error("Analysis ahead failed", it)
            }
        }
    }

    /** The state [thinkAhead] last worked on. */
    private var aheadFor: MatchState? = null

    /**
     * The computer's steps worked out ahead ([cpuAhead]), in order: each step's state, the state after it and the
     * action (null: no such step). Separate jobs, so that its roll is shown as soon as it is made.
     */
    private var cpuSteps: List<Deferred<Triple<MatchState, MatchState, MatchController.CpuAction>?>> = emptyList()
    private var cpuStepsFor: MatchState? = null

    /**
     * While the player reads the feedback on their move, the computer works out its next steps (its
     * cube decision and roll, then its move); [runCpu] takes them instead of thinking again.
     */
    private fun cpuAhead(m: MatchState) {
        // Not after the game's end (a passed double leaves the computer "on turn" in a game that is over).
        if (m.game.turn != Player.CPU || m.game.phase !in setOf(Phase.PRE_ROLL, Phase.MOVING)) return
        if (cpuStepsFor == m) return
        cpuStepsFor = m
        val first = viewModelScope.async {
            kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.GameRun()) { engineService.run(waiting = Waiting.PLAY) { controller.cpuStep(m).let { Triple(m, it.first, it.second) } } }
        }
        val second = viewModelScope.async {
            val f = first.await()
            if (f.third != MatchController.CpuAction.Rolled) null
            else kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.GameRun()) { engineService.run(waiting = Waiting.PLAY) { controller.cpuStep(f.second).let { Triple(f.second, it.first, it.second) } } }
        }
        cpuSteps = listOf(first, second)
    }

    /** The step [cpuAhead] worked out for [m], if any (waiting for it if it is still being worked out). */
    private suspend fun aheadStep(m: MatchState): Pair<MatchState, MatchController.CpuAction>? {
        val jobs = cpuSteps
        for (job in jobs) {
            if (!job.isCompleted) _state.update { it.copy(busy = true, busyText = "Computer is thinking…") }
            val step = try { job.await() } catch (e: Exception) {
                if (e !is kotlinx.coroutines.CancellationException) AppLog.error("Computer's steps ahead failed", e)
                // Failed jobs are dropped, not awaited again at every later step.
                if (cpuSteps === jobs) { cpuSteps = emptyList(); cpuStepsFor = null }
                null
            } finally {
                _state.update { it.copy(busy = false, busyText = null) }
            } ?: return null
            if (step.first == m) return step.second to step.third
            // The next step starts where this one ended: not from [m], so nothing ahead is for it.
            if (step.second != m) return null
        }
        return null
    }

    private fun runCpu() {
        if (cpuJob?.isActive == true) return
        cpuJob = viewModelScope.launch {
            var m = _state.value.match ?: return@launch
            delay(250)
            while (m.game.turn == Player.CPU && m.game.phase in setOf(Phase.PRE_ROLL, Phase.MOVING)) {
                val before = m
                val (next, action) = aheadStep(m) ?: engine("Computer is thinking…") { controller.cpuStep(m) }
                when (action) {
                    is MatchController.CpuAction.Doubled -> {
                        setMatch(next, message = "Computer doubles to ${before.game.cube.value * 2}.")
                        // Autofinish (and debug auto-play) answer the double themselves.
                        if (autoMode != null) continueFlow()
                        return@launch
                    }
                    is MatchController.CpuAction.OffersResign -> {
                        setMatch(next, message = "Computer offers to resign ${resignText(action.type, next)}.")
                        if (autoMode != null) continueFlow()
                        return@launch
                    }
                    is MatchController.CpuAction.Rolled -> {
                        setMatch(next, message = "Computer rolls ${next.game.dice}.", keepCpuMarkers = false)
                        delay(settings.animation.stepMillis.coerceAtLeast(150) + 250)
                    }
                    is MatchController.CpuAction.NeedsDice -> {
                        // Manual dice: the computer has decided not to double; its roll is entered, then made.
                        enterDice(opening = false, player = Player.CPU)
                        val rolled = engine { controller.cpuRoll(next) }
                        setMatch(rolled, message = "Computer rolls ${rolled.game.dice}.", keepCpuMarkers = false)
                        delay(settings.animation.stepMillis.coerceAtLeast(150) + 250)
                        m = rolled
                        continue
                    }
                    is MatchController.CpuAction.Moved -> {
                        // The player's cube decision is analyzed during the animation.
                        thinkAhead(next)
                        animateCpuMove(before.game.board, action.move)
                        val text = if (action.move.isEmpty) "Computer cannot move." else
                            "Computer plays ${MoveNotation.format(before.game.board, Player.CPU, action.move)}."
                        if (action.move.isEmpty && autoMode == null) {
                            showNotice(BoardNotice(BoardNotice.Kind.NO_MOVE, "Computer can't move", "Rolled ${before.game.dice}"))
                        }
                        setMatch(next, message = text)
                        _state.update { it.copy(cpuLastDice = before.game.dice) }
                    }
                }
                m = next
            }
            continueFlow()
        }
    }

    private var arrowsJob: Job? = null

    /** The computer's move checker by checker, leaving its arrows on the board as [Settings.cpuArrows] says. */
    private suspend fun animateCpuMove(start: Board, move: Move) {
        val stepDelay = settings.animation.stepMillis
        val arrows = settings.cpuArrows
        arrowsJob?.cancel()
        var b = start
        val shown = mutableListOf<Step>()
        val hits = mutableSetOf<Int>()
        for (s in move.steps) {
            if (b.isHit(Player.CPU, s)) hits += s.to
            b = b.applyStep(Player.CPU, s)
            shown += s
            if (stepDelay > 0) {
                _state.update { it.copy(board = b, lastCpuSteps = if (arrows == CpuArrows.OFF) emptyList() else shown.toList(), lastCpuHits = hits.toSet()) }
                delay(stepDelay)
            }
        }
        _state.update { it.copy(lastCpuSteps = if (arrows == CpuArrows.OFF) emptyList() else move.steps, lastCpuHits = hits.toSet()) }
        if (arrows == CpuArrows.ONE_SECOND && move.steps.isNotEmpty()) {
            arrowsJob = viewModelScope.launch {
                delay(1000)
                _state.update { if (it.lastCpuSteps == move.steps) it.copy(lastCpuSteps = emptyList()) else it }
            }
        }
    }

    /**
     * The human's turn with no choice to make: with no legal move the turn passes after 0.5 s
     * (the roll stays visible); a forced move (only one resulting position) is played for them
     * when [Settings.autoForced] is on, and with [Settings.autoBearOff] a bear-off once contact is
     * broken (the analysis engine's best play; not analyzed or counted). Not while a practice prompt
     * is open or a move is being entered.
     */
    private fun playIfNoChoice(m: MatchState) {
        val opts = options ?: return
        if (opts.canMove && _state.value.maxBearOff && MaxBearOff.applies(m.game.board, Player.HUMAN)) {
            maxBearOff(m)
            return
        }
        val forced = opts.canMove && opts.isForced && settings.autoForced
        val bearOff = opts.canMove && !forced && settings.autoBearOff && m.game.board.isRace() && m.game.board.allHome(Player.HUMAN)
        if (opts.canMove && !forced && !bearOff) {
            return
        }
        if (bearOff) {
            bearOff(m)
            return
        }
        if (humanAutoJob?.isActive == true && humanAutoFor === m) return
        humanAutoFor = m
        humanAutoJob = viewModelScope.launch {
            fun blocked(st: GameUiState) =
                st.match !== m || st.busy || st.feedback != null || st.steps.isNotEmpty() || autoMode != null
            val move = opts.distinctMoves.firstOrNull()
            val notation = move?.let { MoveNotation.format(m.game.board, Player.HUMAN, it) }
            if (!blocked(_state.value)) {
                showNotice(
                    if (forced) BoardNotice(BoardNotice.Kind.FORCED, "Forced move", notation)
                    else BoardNotice(BoardNotice.Kind.NO_MOVE, "You can't move", "Rolled ${m.game.dice}"),
                )
            }
            delay(if (forced) 300 else 500)
            val st = _state.value
            if (blocked(st)) return@launch
            if (!forced || move == null) {
                confirmMove()
                return@launch
            }
            _state.update {
                it.copy(busy = true, hint = null, message = "Forced move: $notation.")
            }
            try {
                animateHumanMove(m.game.board, move)
            } finally {
                _state.update { it.copy(busy = false) }
            }
            applyHuman(engine { controller.humanMove(m, move, st.hinted) }, before = m)
        }
    }

    /** Auto-bear-off: the analysis engine's best play for the human, played after a moment. */
    private fun bearOff(m: MatchState) {
        if (humanAutoJob?.isActive == true && humanAutoFor === m) return
        humanAutoFor = m
        humanAutoJob = viewModelScope.launch {
            fun blocked(st: GameUiState) =
                st.match !== m || st.busy || st.feedback != null || st.steps.isNotEmpty() || autoMode != null
            delay(300)
            if (blocked(_state.value)) return@launch
            val move = engine("Bearing off…") { controller.hintMoves(m) }.candidates.firstOrNull()?.move ?: return@launch
            if (blocked(_state.value)) return@launch
            val notation = MoveNotation.format(m.game.board, Player.HUMAN, move)
            showNotice(BoardNotice(BoardNotice.Kind.FORCED, "Bear-off", notation))
            _state.update { it.copy(busy = true, message = "Bear-off: $notation.") }
            try {
                animateHumanMove(m.game.board, move)
            } finally {
                _state.update { it.copy(busy = false) }
            }
            applyHuman(engine { controller.humanMove(m, move, hinted = false, auto = true) }, before = m)
        }
    }

    /** Max Bearoff on: switches it on or off for the rest of this game, and plays now if it applies. */
    fun toggleMaxBearOff() {
        _state.update { it.copy(maxBearOff = !it.maxBearOff) }
        val m = _state.value.match ?: return
        if (_state.value.maxBearOff && m.game.phase == Phase.MOVING && m.game.turn == Player.HUMAN && _state.value.steps.isEmpty()) playIfNoChoice(m)
    }

    /**
     * The human's turn played by Max Bearoff: the play that bears off the most checkers (1-ply picks
     * between several), analyzed and counted in PR like a play of their own.
     */
    private fun maxBearOff(m: MatchState) {
        if (humanAutoJob?.isActive == true && humanAutoFor === m) return
        humanAutoFor = m
        humanAutoJob = viewModelScope.launch {
            fun blocked(st: GameUiState) =
                st.match !== m || st.busy || st.feedback != null || st.steps.isNotEmpty() || autoMode != null || !st.maxBearOff
            delay(300)
            if (blocked(_state.value)) return@launch
            val d = m.game.dice ?: return@launch
            val plays = MaxBearOff.plays(m.game.board, Player.HUMAN, d.d1, d.d2)
            val move = plays.singleOrNull() ?: engine("Bearing off…") { controller.bestAmong(m, plays, Depth(1).code) } ?: return@launch
            if (blocked(_state.value)) return@launch
            val notation = MoveNotation.format(m.game.board, Player.HUMAN, move)
            showNotice(BoardNotice(BoardNotice.Kind.FORCED, "Max Bearoff", notation))
            _state.update { it.copy(busy = true, message = "Max Bearoff: $notation.") }
            try {
                animateHumanMove(m.game.board, move)
            } finally {
                _state.update { it.copy(busy = false) }
            }
            applyHuman(engine("Analyzing your move…") { controller.humanMove(m, move, hinted = false) }, before = m)
        }
    }

    /** Shows [n] in the middle of the board for [millis] (or until another notice replaces it). */
    private fun showNotice(n: BoardNotice, millis: Long = NOTICE_MILLIS) {
        noticeJob?.cancel()
        _state.update { it.copy(notice = n) }
        noticeJob = viewModelScope.launch {
            delay(millis)
            _state.update { if (it.notice === n) it.copy(notice = null) else it }
        }
    }

    private suspend fun handleGameOver(played: MatchState) {
        retry = null
        // Decisions the background analysis finished during the game go into its record.
        val m = withAnalyzed(played)
        analyzedNow.keys.removeAll { it.first == m.gameNumber }
        val summary = Summaries.of(m.game, m.rules.length)
        val factor = XgRules.errorFactor(m.rules.length)
        val mistakes = m.game.decisions.count { d ->
            d.player == Player.HUMAN && !d.auto && XgRules.severity((d.scoredError ?: 0f) * factor).atLeast(Severity.ERROR)
        }
        repo.saveFinishedGame(m, summary)
        if (m.id == stoppedLive && m.game.decisions.any { it.pending }) {
            // Stopped from Data and help: the game's decisions stay unanalyzed (Analyze again in the review finishes them).
            val dropped = repo.dropPending(m.id)
            AppLog.i("Background analysis: game ${m.gameNumber} of the stopped match saved with $dropped decisions unanalyzed")
        } else if (m.game.decisions.any { it.pending }) {
            pendingGames += GameKey(m.id, m.gameNumber)
            startBackgroundAnalysis()
        }
        val next = m.finishGame()
        // A practice game is one game, whatever the match length.
        val ended = next.isOver || practice != null
        if (ended) {
            repo.finishMatch(next, practice = practice != null)
            clearCurrent()
        } else {
            saveCurrent(next)
        }
        pendingNext = next
        if (!ended && !settings.gameSummary) {
            _state.update { it.copy(notice = null) }
            nextGame()
            return
        }
        val afterMatch = settings.trainingMode == TrainingMode.AFTER_GAME && ended
        val (matchMistakes, firstMistake) = if (afterMatch) repo.humanMistakes(m.id) else 0 to null
        val report = runCatching { repo.matchReport(m.id) }.getOrNull()
        // The game's marked positions; at the end of the match, those of all its games.
        val markedGames = if (ended) repo.games(m.id).filter { it.second.marked.isNotEmpty() }.map { it.first.number to it.second.marked.size }
            else listOf(m.gameNumber to m.game.marked.size).filter { it.second > 0 }
        _state.update {
            it.copy(
                notice = null,
                gameOver = GameOverInfo(
                    result = m.game.result!!, gamePerformance = summary.performance[0],
                    cpuPerformance = summary.performance[1], score = next.score,
                    practice = practice != null,
                    matchOver = ended, matchWinner = next.winner, isMoney = m.rules.isMoney,
                    matchId = m.id, gameNumber = m.gameNumber, matchLength = m.rules.length, match = report, luckAdjusted = summary.luckAdjusted,
                    mistakes = if (afterMatch) matchMistakes else mistakes, afterMatch = afterMatch,
                    reviewGame = firstMistake ?: m.gameNumber,
                    offerAnalysis = settings.quietPlay && settings.analysisTiming == AnalysisTiming.NONE,
                    marked = markedGames.sumOf { g -> g.second }, markedGame = markedGames.firstOrNull()?.first ?: m.gameNumber,
                ),
            )
        }
        updateAnalysisLeft()
    }

    fun nextGame() {
        val next = pendingNext ?: return
        pendingNext = null
        _state.update { it.copy(gameOver = null, lastCpuSteps = emptyList(), hinted = false, marking = false) }
        if (next.isOver || practice != null) {
            _state.update { GameUiState(loading = false, settings = it.settings) }
            return
        }
        viewModelScope.launch { startGame(next) }
    }

    /** Shows or hides the summary after each game (Settings, or the box on the summary). */
    fun setGameSummary(on: Boolean) {
        viewModelScope.launch { app.settings.update { it.copy(gameSummary = on) } }
    }

    /** Ends a money session after a game (or closes a finished match). */
    fun endSession() {
        val next = pendingNext ?: _state.value.match ?: return
        pendingNext = null
        viewModelScope.launch {
            if (!next.isOver && practice == null) repo.finishMatch(next)
            clearCurrent()
            _state.update { GameUiState(loading = false, settings = it.settings) }
        }
    }

    // ---- human actions -------------------------------------------------------------

    /** Adds the human's decision behind [fb] to New errors if it is a big enough mistake ([Settings.newErrorsMin]). */
    private fun saveBlunder(next: MatchState, fb: Feedback?) {
        if (practice != null || fb == null || !fb.severity.atLeast(Severity.ERROR) || fb.weightedError < settings.newErrorsMin) return
        val index = next.game.indexOfRecorded(fb.decision)
        AppLog.i("New error: ${fb.decision.kind}, ${"%.3f".format(java.util.Locale.US, fb.weightedError)}, game ${next.gameNumber} decision $index")
        if (index >= 0) viewModelScope.launch { repo.saveIfBlunder(next, index, Severity.ERROR, settings.newErrorsMin) }
    }

    /** Whether the practice prompt opens for [fb] now (not in [TrainingMode.AFTER_GAME]). */
    private fun shouldShow(fb: Feedback?): Boolean {
        if (settings.trainingMode == TrainingMode.AFTER_GAME || fb == null) return false
        return if (settings.feedback == com.boldblot.backgammonplyground.data.FeedbackLevel.CUSTOM) {
            fb.weightedError >= settings.feedbackCustomError - 0.0001f
        } else {
            val threshold = settings.feedback.minSeverity
            threshold != null && fb.severity.atLeast(threshold)
        }
    }

    /** A decision being tried again: the position before it, its first try and the tries since. */
    private data class Retry(val base: MatchState, val first: FirstTry, val retries: Int = 0, val tried: List<Move> = emptyList(), val marked: Boolean = false)

    private var retry: Retry? = null

    /**
     * Applies the human's decision, made in [before]. In "Try again" training a mistake opens a
     * prompt that can return to [before]; a decision made again from there keeps its first try,
     * which is what PR counts and the blunder list keeps.
     */
    private fun applyHuman(result: Pair<MatchState, Feedback?>, message: String? = null, before: MatchState) {
        var (next, fb) = result
        var r = retry?.takeIf { it.base === before }
        // The mark goes on the first decision the player made here (a decision tried again keeps it).
        val markAt = if (_state.value.marking || r?.marked == true) {
            (before.game.decisions.size until next.game.decisions.size).firstOrNull { i ->
                next.game.decisions[i].let { it.player == Player.HUMAN && !it.auto }
            }
        } else null
        if (markAt != null) next = next.copy(game = next.game.copy(marked = next.game.marked + markAt))
        if (r != null) {
            // The record of this decision follows the decisions made before it.
            val i = before.game.decisions.size
            val d = next.game.decisions.getOrNull(i)
            if (d != null && d.player == Player.HUMAN) {
                next = next.copy(game = next.game.copy(decisions = next.game.decisions.toMutableList().also {
                    it[i] = d.copy(firstTry = r.first.copy(retries = r.retries, tried = r.tried))
                }))
                // If this try is taken back too, it joins the tries in between.
                d.move?.let { m -> r = r!!.copy(tried = r!!.tried + m) }
            }
        } else if (markAt == null) {
            saveBlunder(next, fb)
        }
        if (markAt != null) {
            val marked = next
            viewModelScope.launch { repo.saveMarked(marked, markAt) }
            _state.update { it.copy(marking = false) }
        }
        val show = shouldShow(fb)
        val tryAgain = show && settings.trainingMode == TrainingMode.TRY_AGAIN && autoMode == null
        retry = when {
            !tryAgain -> null
            r != null -> r
            else -> fb!!.decision.let { d -> Retry(before, FirstTry(d.kind, d.move, d.error, d.counted), marked = markAt != null) }
        }
        val text = when {
            r == null || show -> message
            (fb?.weightedError ?: 0f) < 0.0005f -> listOfNotNull("Right this time.", message).joinToString(" ")
            else -> listOfNotNull("Better this time.", message).joinToString(" ")
        }
        setMatch(next, message = text, keepCpuMarkers = false)
        _state.update { it.copy(feedback = if (show) fb else null, retry = if (tryAgain) RetryUi() else null, hinted = false, meterNumbers = false) }
        if (next.game.decisions.any { it.pending }) startBackgroundAnalysis()
        if (show && !tryAgain && settings.pauseOnMistake) showPlayedVsBest(fb!!)
        continueFlow()
    }

    /** "Try again": back to the position before the mistake. */
    fun tryAgain() {
        val r = retry ?: return
        if (_state.value.busy) return
        retry = r.copy(retries = r.retries + 1)
        _state.update { it.copy(feedback = null, retry = null, preview = null, previewArrows = emptyList(), previewCandidate = null) }
        setMatch(r.base, message = "Try again.", keepCpuMarkers = false)
        continueFlow()
    }

    /** "Show answer" on a "Try again" prompt: the full analysis, as in immediate training. */
    fun showAnswer() {
        val fb = _state.value.feedback ?: return
        retry = null
        _state.update { it.copy(retry = RetryUi(revealed = true)) }
        showPlayedVsBest(fb)
    }

    /**
     * Shows the position before the decision with the played move's arrows in its severity's colour,
     * and the best move's too with [Settings.bestMoveArrows] (otherwise it is picked from the list).
     */
    private fun showPlayedVsBest(fb: Feedback) {
        val d = fb.decision
        val a = d.checker ?: return
        val played = a.candidates.getOrNull(a.playedIndex)?.move ?: d.move ?: return
        val best = a.candidates.firstOrNull()?.move ?: return
        val mine = arrowsFor(Player.HUMAN, played, ArrowColors.forSeverity(fb.severity))
        if (settings.bestMoveArrows) preview(d.board, arrowsFor(Player.HUMAN, best, ArrowColors.best) + mine, -1)
        else preview(d.board, mine, a.playedIndex)
    }

    fun roll() {
        val m = _state.value.match ?: return
        if (m.game.phase != Phase.PRE_ROLL || m.game.turn != Player.HUMAN || _state.value.busy || diceAnswer != null) return
        val hinted = _state.value.hinted
        // The roll held back behind a missed double's card waits for Continue (or Try again).
        if (rollHeld(m) && _state.value.feedback != null) return
        viewModelScope.launch {
            if (!enterDice(opening = false, player = Player.HUMAN)) return@launch
            if (rollHeld(m)) {
                applyHuman(engine { controller.rollForHuman(m) } to null, before = m)
                return@launch
            }
            val (decided, fb) = engine { controller.humanNoDouble(m, hinted) }
            // A missed double shown to the player: the dice are rolled only after Continue, so the
            // player can't start a move under the card (where Undo is off).
            if (shouldShow(fb) && autoMode == null) applyHuman(decided to fb, before = m)
            else applyHuman(engine { controller.rollForHuman(decided) } to fb, before = m)
        }
    }

    /** The human has chosen to roll (the no-double decision is recorded) but the dice are not rolled yet. */
    private fun rollHeld(m: MatchState): Boolean {
        val g = m.game
        if (g.phase != Phase.PRE_ROLL || g.turn != Player.HUMAN) return false
        val last = g.decisions.lastOrNull() ?: return false
        return last.player == Player.HUMAN && last.kind == DecisionKind.NO_DOUBLE
    }

    fun double() {
        val m = _state.value.match ?: return
        if (!m.game.mayDouble(m.rules, m.score) || m.game.turn != Player.HUMAN || _state.value.busy) return
        val hinted = _state.value.hinted
        viewModelScope.launch { doDouble(m, hinted, auto = false) }
    }

    private suspend fun doDouble(m: MatchState, hinted: Boolean, auto: Boolean) {
        val result = engine("Computer is considering your double…") { controller.humanDouble(m, hinted, auto) }
        applyHuman(result, message = cpuCubeMessage(result.first), before = m)
    }

    /** The computer's answer to the human's double or beaver (its last decision in [next]), or null. */
    private fun cpuCubeMessage(next: MatchState): String? {
        val g = next.game
        val last = g.decisions.lastOrNull()?.takeIf { it.player == Player.CPU } ?: return null
        return when (last.kind) {
            DecisionKind.TAKE -> "Computer takes."
            DecisionKind.PASS -> "Computer passes."
            DecisionKind.BEAVER ->
                if (g.phase == Phase.BEAVERED) "Computer beavers to ${g.offeredCube}. Play on, or raccoon?"
                else "Computer beavers: the cube is at ${g.cube.value}."
            DecisionKind.RACCOON -> "Computer raccoons: the cube is at ${g.cube.value}."
            DecisionKind.NO_RACCOON -> "Computer plays on at ${g.cube.value}."
            else -> null
        }
    }

    /** The human answers the computer's double: take, pass, or beaver ([beaver] with [take]). */
    fun respond(take: Boolean, beaver: Boolean = false) {
        val m = _state.value.match ?: return
        if (m.game.phase != Phase.DOUBLED || m.game.responder != Player.HUMAN || _state.value.busy) return
        val hinted = _state.value.hinted
        viewModelScope.launch {
            val result = engine { controller.humanRespond(m, take, hinted, beaver = beaver) }
            applyHuman(result, message = cpuCubeMessage(result.first), before = m)
        }
    }

    /** The human answers the computer's beaver: play on at 4×, or raccoon to 8×. */
    fun answerBeaver(raccoon: Boolean) {
        val m = _state.value.match ?: return
        if (m.game.phase != Phase.BEAVERED || m.game.turn != Player.HUMAN || _state.value.busy) return
        val hinted = _state.value.hinted
        viewModelScope.launch { applyHuman(engine { controller.humanAnswerBeaver(m, raccoon, hinted) }, before = m) }
    }

    /** The human offers to resign [type]; the computer accepts or rejects. */
    fun resign(type: WinType) {
        val st = _state.value
        val m = st.match ?: return
        if (!st.canResign) {
            if (st.canQueueResign) {
                _state.update {
                    it.copy(queuedResign = type, message = "You will offer to resign ${resignText(type, m)} at your next turn.")
                }
            }
            return
        }
        viewModelScope.launch {
            val (next, accepted) = engine("Computer is considering your resignation…") { controller.humanResign(m, type) }
            if (accepted) {
                setMatch(next, message = "Computer accepts your resignation.", keepCpuMarkers = false)
                continueFlow()
            } else {
                // Keep a partly entered move on the board.
                _state.update { it.copy(match = next, message = "Computer rejects your resignation of ${resignText(type, next)}.") }
                saveCurrent(next)
                continueFlow()
            }
        }
    }

    /** Withdraws a resignation queued for the human's next turn. */
    fun cancelQueuedResign() {
        _state.update { it.copy(queuedResign = null, message = "Resignation withdrawn.") }
    }

    /** The human accepts or rejects the computer's resignation. */
    fun answerResign(accept: Boolean) {
        val m = _state.value.match ?: return
        if (m.game.resignOffer == null || m.game.turn != Player.CPU || _state.value.busy) return
        val next = controller.humanAnswerResign(m, accept)
        setMatch(next, message = if (accept) "You accept the computer's resignation." else "You reject the computer's resignation.")
        continueFlow()
    }

    /**
     * Tap on a point (human orientation index 0..23) or the bar ([BAR]): the checker there moves
     * by the left die, or by the other die if the left one is used or cannot be played from there.
     * If neither works the dice flash red.
     */
    fun tap(target: Int) {
        val st = _state.value
        val opts = options ?: return
        if (st.busy || st.preview != null) return
        if (target == OFF) { tapTray(); return }
        // A point with none of the player's checkers (empty, or an opponent's blot): make it.
        if (target != BAR && st.board.count(Player.HUMAN, target) == 0) { makePoint(target); return }
        val ownChecker = if (target == BAR) st.board.bar(Player.HUMAN) > 0 else st.board.count(Player.HUMAN, target) > 0
        if (!ownChecker) return
        val step = if (st.moveComplete) null else opts.tapStep(st.steps, target, st.diceOrder)
        if (step == null) flashDice() else applySteps(st.steps + step)
    }

    /** Tap on the bear-off tray: sets up the play that bears off the most checkers (the engine's 1-ply best when several do, as Max Bearoff chooses). */
    private fun tapTray() {
        val st = _state.value
        val m = st.match ?: return
        val opts = options ?: return
        if (m.game.phase != Phase.MOVING || m.game.turn != Player.HUMAN || st.moveComplete) return
        choosePlay(m, TapPlays.bearOffMost(m.game.board, Player.HUMAN, opts.distinctMoves))
    }

    /**
     * Tap on an empty point or an opponent's blot: adds the steps that make the point (two checkers there) to
     * the moves already made, leaving other checkers alone; the dice flash when it cannot be made.
     */
    private fun makePoint(target: Int) {
        val st = _state.value
        val m = st.match ?: return
        val opts = options ?: return
        if (st.busy || st.preview != null || st.moveComplete) return
        if (m.game.phase != Phase.MOVING || m.game.turn != Player.HUMAN) return
        val plays = TapPlays.makePoint(m.game.board, Player.HUMAN, opts.distinctMoves, target, st.steps)
        if (plays.isEmpty()) { flashDice(); return }
        viewModelScope.launch {
            val best = plays.singleOrNull()?.move ?: engine { controller.bestAmong(m, plays.map { it.move }, Depth(1).code) }
            if (best == null || _state.value.match !== m || _state.value.busy) return@launch
            val play = plays.firstOrNull { it.move == best } ?: plays.first()
            applySteps(play.steps)
        }
    }

    /** Puts the best of [plays] (1-ply; the only one when single) on the board as the move being made; the dice flash when there is none. */
    private fun choosePlay(m: MatchState, plays: List<Move>) {
        if (plays.isEmpty()) { flashDice(); return }
        viewModelScope.launch {
            val move = plays.singleOrNull() ?: engine { controller.bestAmong(m, plays, Depth(1).code) }
            if (move == null || _state.value.match !== m || _state.value.busy) return@launch
            applySteps(move.steps)
        }
    }

    /** Tap on the dice: finish the move when it is complete, otherwise swap the dice. */
    fun tapDice() {
        val st = _state.value
        val m = st.match ?: return
        val opts = options ?: return
        if (st.busy || st.preview != null || m.game.phase != Phase.MOVING || m.game.turn != Player.HUMAN) return
        if (st.moveComplete || st.noLegalMove) {
            confirmMove()
            return
        }
        val order = st.diceOrder.reversed()
        _state.update { it.copy(diceOrder = order, diceDim = diceDim(opts, it.steps, order, false)) }
    }

    private var flashJob: Job? = null

    private fun flashDice() {
        flashJob?.cancel()
        _state.update { it.copy(diceError = true) }
        flashJob = viewModelScope.launch {
            delay(450)
            _state.update { it.copy(diceError = false) }
        }
    }

    /** Drag-and-drop: move the checker on [from] to [to] if that is legal. */
    fun drag(from: Int, to: Int) {
        val st = _state.value
        val opts = options ?: return
        if (st.busy || st.moveComplete || from !in st.movable) return
        val chain = opts.destinations(st.steps, from)[to] ?: return
        applySteps(st.steps + chain)
    }

    private fun applySteps(steps: List<Step>) {
        val opts = options ?: return
        val m = _state.value.match ?: return
        var b = m.game.board
        for (s in steps) b = b.applyStep(Player.HUMAN, s)
        val complete = opts.isComplete(steps)
        _state.update {
            it.copy(
                board = b, steps = steps,
                // A hint play's arrows start from the position before the move: gone once a checker moves.
                previewArrows = if (it.preview == null && steps.isNotEmpty()) emptyList() else it.previewArrows,
                previewCandidate = if (it.preview == null && steps.isNotEmpty()) null else it.previewCandidate,
                movable = if (complete) emptySet() else opts.movableFrom(steps),
                diceDim = diceDim(opts, steps, it.diceOrder, complete), moveComplete = complete,
            )
        }
        if (complete && settings.autoConfirm) confirmMove()
    }

    fun undo() {
        val st = _state.value
        if (st.steps.isEmpty() || st.busy) return
        val m = st.match ?: return
        val opts = options ?: return
        val steps = st.steps.dropLast(1)
        var b = m.game.board
        for (s in steps) b = b.applyStep(Player.HUMAN, s)
        _state.update {
            it.copy(
                board = b, steps = steps,
                previewArrows = if (it.preview == null) emptyList() else it.previewArrows,
                previewCandidate = if (it.preview == null) null else it.previewCandidate,
                movable = opts.movableFrom(steps), diceDim = diceDim(opts, steps, it.diceOrder, false), moveComplete = false,
            )
        }
    }

    /**
     * How dimmed each displayed die is. For doubles each die stands for two moves, so every
     * move dims half a die (left die first). A finished move dims both; no legal move dims neither.
     */
    private fun diceDim(opts: MoveOptions, steps: List<Step>, order: List<Int>, complete: Boolean): List<Float> {
        if (order.size < 2) return emptyList()
        // With no legal move the roll stays bright, so it can be read.
        if (!opts.canMove) return listOf(0f, 0f)
        if (complete) return listOf(1f, 1f)
        val used = opts.usedDice(steps)
        if (order[0] == order[1]) {
            val u = used.size
            return listOf(minOf(u, 2) / 2f, maxOf(0, u - 2) / 2f)
        }
        return order.map { if (it in used) 1f else 0f }
    }

    fun confirmMove() {
        val st = _state.value
        val m = st.match ?: return
        val opts = options ?: return
        if (st.busy || m.game.phase != Phase.MOVING || m.game.turn != Player.HUMAN) return
        val move = when {
            !opts.canMove -> Move.NONE
            opts.isComplete(st.steps) -> Move(st.steps)
            else -> return
        }
        val hinted = st.hinted
        viewModelScope.launch { applyHuman(engine("Analyzing your move…") { controller.humanMove(m, move, hinted) }, before = m) }
    }

    fun hint() {
        val st = _state.value
        val m = st.match ?: return
        if (st.busy) return
        viewModelScope.launch {
            when {
                m.game.phase == Phase.MOVING && m.game.turn == Player.HUMAN -> {
                    val h = engine("Thinking…") { controller.hintMoves(m) }
                    _state.update { it.copy(hint = h, hinted = true) }
                }
                m.game.phase == Phase.PRE_ROLL && m.game.turn == Player.HUMAN -> {
                    val c = engine("Thinking…") { controller.analyzeCube(m) }
                    _state.update { it.copy(cubeHint = c, hinted = true) }
                }
                m.game.phase == Phase.DOUBLED && m.game.responder == Player.HUMAN ||
                    m.game.phase == Phase.BEAVERED && m.game.turn == Player.HUMAN -> {
                    val c = engine("Thinking…") { controller.analyzeCube(m) }
                    _state.update { it.copy(cubeHint = c, hinted = true) }
                }
            }
        }
    }

    /** The learning tools showed the values of the decision the player is on: a hint, as far as the record goes. */
    fun markHinted() {
        if (_state.value.hinted) return
        AppLog.i("Decision marked as hinted: the Temperature map showed its position")
        _state.update { it.copy(hinted = true) }
    }

    /** The cube when "Keep rolling" was switched on: it switches off when the cube changes hands. */
    private var keepRollingCube: CubeState? = null

    /** "Keep rolling" on or off: rolls for the human even when they could double. */
    fun toggleKeepRolling() {
        val m = _state.value.match ?: return
        val on = !_state.value.keepRolling
        keepRollingCube = m.game.cube
        _state.update { it.copy(keepRolling = on) }
        if (on) continueFlow()
    }

    /** The mark: on, it goes on the player's next decision; tapped again, it comes off. */
    fun toggleMark() {
        val st = _state.value
        // Looking at an earlier position, or at a mistake's card: the blot marks that decision (or takes its mark off).
        val at = st.viewing ?: st.feedbackDecision ?: return _state.update { it.copy(marking = !it.marking) }
        val m = st.match ?: return
        val g = m.game
        if (at !in g.decisions.indices) return
        val next = m.copy(game = g.copy(marked = if (at in g.marked) g.marked - at else g.marked + at))
        // Marked under a "Try again" card: the decision made again keeps the mark.
        if (st.viewing == null) retry = retry?.copy(marked = at in next.game.marked)
        _state.update { it.copy(match = next) }
        viewModelScope.launch {
            saveCurrent(withAnalyzed(next))
            if (at in next.game.marked) repo.saveMarked(next, at) else repo.unmarkDecision(next, at, settings.newErrorsMin)
        }
    }

    /** The decisions the arrows step through: the player's own, not played by autofinish. */
    private fun viewable(m: MatchState) = viewableDecisions(m)

    /** Back: the position of the player's previous decision. */
    fun viewBack() {
        val st = _state.value
        val m = st.match ?: return
        if (!st.canView) return
        val list = viewable(m)
        val to = if (st.viewing == null) list.lastOrNull() else list.lastOrNull { it < st.viewing }
        if (to != null) _state.update { it.copy(viewing = to, hint = null, cubeHint = null, preview = null, previewArrows = emptyList(), previewCandidate = null) }
    }

    /** Forward: the next decision, or the game itself after the last. */
    fun viewForward() {
        val st = _state.value
        val m = st.match ?: return
        val at = st.viewing ?: return
        _state.update { it.copy(viewing = viewable(m).firstOrNull { i -> i > at }) }
    }

    fun backToGame() = _state.update { it.copy(viewing = null) }

    /** The meter's numbers in [MeterMode.BAR], until the human's next decision. */
    fun toggleMeterNumbers() = _state.update { it.copy(meterNumbers = !it.meterNumbers) }

    /** "Don't ask again" on the Double or Pass confirmation. */
    fun stopConfirming(double: Boolean) {
        viewModelScope.launch { app.settings.update { if (double) it.copy(confirmDouble = false) else it.copy(confirmPass = false) } }
    }

    // ---- background analysis ----------------------------------------------------------

    /** Finished games with decisions waiting for the background analysis. */
    private val pendingGames = LinkedHashSet<GameKey>()

    /** Games whose rolls have no luck yet (imported), for the background: game → whether it is saved quietly for sync. */
    private val luckGames = LinkedHashMap<GameKey, Boolean>()

    private val _analysisProgress = MutableStateFlow<Map<Long, AnalysisProgress>>(emptyMap())
    /** Per match of the library whose saved games are in the background analysis: decisions left and in all (the library tile's bar). */
    val analysisProgress: StateFlow<Map<Long, AnalysisProgress>> = _analysisProgress

    /** Queues [keys] for the background analysis and starts counting their decisions per match for the library. */
    private suspend fun enqueue(keys: Collection<GameKey>) {
        for ((matchId, games) in keys.groupBy { it.matchId }) {
            if (matchId in _analysisProgress.value) continue
            val n = games.sumOf { k -> repo.savedGame(k.matchId, k.number)?.second?.decisions?.count { it.pending } ?: 0 }
            if (n > 0) _analysisProgress.update { it + (matchId to AnalysisProgress(n, n)) }
        }
        pendingGames += keys
    }

    private fun analysisDone(matchId: Long) = _analysisProgress.update { m ->
        val p = m[matchId] ?: return@update m
        if (p.left <= 1) m - matchId else m + (matchId to p.copy(left = p.left - 1))
    }

    private fun analysisDropped(matchId: Long) = _analysisProgress.update { it - matchId }
    /** The current match's decisions analyzed in the background during their game: (game, index) → record. */
    private val analyzedNow = HashMap<Pair<Int, Int>, DecisionRecord>()
    private var analysisJob: Job? = null

    /** A decision waiting for the background analysis, with what it needs from its match. */
    private class PendingDecision(
        val matchId: Long, val gameNumber: Int, val index: Int, val decision: DecisionRecord,
        val matchLength: Int, val jacoby: Boolean, val opponentKey: String, val saved: Boolean,
        /** The opponent's mistakes go on the blunder list too (imported matches). */
        val blundersBoth: Boolean = false,
    )

    /** [m] with the decisions of its game that the background analysis has finished. */
    private fun withAnalyzed(m: MatchState): MatchState {
        if (analyzedNow.keys.none { it.first == m.gameNumber }) return m
        val decisions = m.game.decisions.mapIndexed { i, d -> if (d.pending) analyzedNow[m.gameNumber to i] ?: d else d }
        return m.copy(game = m.game.copy(decisions = decisions))
    }

    /**
     * When the background analysis may take its next decision. In its own slot (PureTD analyzes,
     * Analyze during play on) at any time: the game never waits for it. Otherwise it shares the
     * game's engine, so only while no game is being played (a summary is open, or the match is over).
     */
    private fun idleForAnalysis(st: GameUiState): Boolean {
        if (engineService.twoSlots && st.settings.analyzeDuringPlay) return true
        if (st.gameOver != null) return true
        val g = st.match?.game ?: return true
        return g.phase == Phase.OVER
    }

    /** Average time per decision of the background analysis (ms; 0 = none timed yet). */
    private var analysisMillis = 0.0

    private fun startBackgroundAnalysis() {
        if (analysisJob?.isActive == true) return
        analysisJob = viewModelScope.launch {
            while (true) {
                updateAnalysisLeft()
                state.first { idleForAnalysis(it) }
                // Luck first: it takes a moment a game.
                val luck = luckGames.entries.firstOrNull()?.toPair()
                if (luck != null) {
                    fillLuck(luck.first, luck.second)
                    luckGames.remove(luck.first)
                    continue
                }
                val next = nextPending()
                if (next == null) { if (luckGames.isEmpty()) break else continue }
                analyze(next)
            }
            _analysisProgress.value = emptyMap()
            updateAnalysisLeft()
        }
    }

    /** Works out the luck of the rolls of game [key] (an imported one) and saves it with the game. */
    private suspend fun fillLuck(key: GameKey, quiet: Boolean) {
        try {
            val game = repo.savedGame(key.matchId, key.number)?.second ?: return
            val match = repo.match(key.matchId) ?: return
            if (!LuckFill.missing(game)) return
            val started = android.os.SystemClock.elapsedRealtime()
            val work: com.boldblot.backgammonplyground.engine.SearchEngine.() -> com.boldblot.backgammonplyground.core.GameState = {
                LuckFill.fill(this, game, match.length, match.jacoby)
            }
            val filled = kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Match analysis: luck of game ${key.number}", owned = true)) {
                if (engineService.twoSlots) engineService.runBackground(work) else engineService.run(block = work)
            }
            repo.saveLuck(key, filled, match.length, quiet)
            AppLog.i("Luck worked out for game ${key.number} of match ${key.matchId}: ${game.rolls.size} rolls in ${android.os.SystemClock.elapsedRealtime() - started} ms")
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            AppLog.error("Luck of game ${key.number} of match ${key.matchId} failed", e)
        }
    }

    /** The oldest decision waiting: in finished games first, then in the game being played. */
    private suspend fun nextPending(): PendingDecision? {
        while (pendingGames.isNotEmpty()) {
            val key = pendingGames.first()
            val saved = repo.savedGame(key.matchId, key.number)
            val i = saved?.second?.decisions?.indexOfFirst { it.pending } ?: -1
            val match = if (i >= 0) repo.match(key.matchId) else null
            if (saved == null || match == null || i < 0) {
                pendingGames.remove(key)
                continue
            }
            return PendingDecision(
                key.matchId, key.number, i, saved.second.decisions[i], match.length, match.jacoby, match.cpuLevel, saved = true,
                blundersBoth = match.blundersBoth,
            )
        }
        val m = _state.value.match ?: return null
        if (m.id == stoppedLive) return null
        // A finished game's decisions are taken from its saved record (handleGameOver).
        if (m.game.phase == Phase.OVER) return null
        val i = m.game.decisions.indices.firstOrNull { m.game.decisions[it].pending && (m.gameNumber to it) !in analyzedNow } ?: return null
        return PendingDecision(m.id, m.gameNumber, i, m.game.decisions[i], m.rules.length, m.rules.jacoby, m.opponentKey, saved = false)
    }

    /** What a background analysis searched, for the log: the engine and depth, and how many plays went to the games. */
    private fun analysisSummary(d: DecisionRecord): String {
        val c = d.checker
        if (c != null) {
            val top = c.candidates.maxOfOrNull { it.plies } ?: c.plies
            return "${c.label}, ${c.candidates.count { it.plies == top }} of ${c.legalMoves} plays at the top depth, gap to the second ${
                c.candidates.sortedByDescending { it.equity }.let { l -> if (l.size > 1) "%.4f".format(java.util.Locale.US, l[0].equity - l[1].equity) else "-" }
            }, gap setting ${settings.gamesGap}, only close: ${settings.gamesOnErrorsOnly}"
        }
        return d.cubeEval?.label ?: "no analysis"
    }

    private suspend fun analyze(p: PendingDecision) {
        val s = settings
        val started = android.os.SystemClock.elapsedRealtime()
        val done = try {
            val work: com.boldblot.backgammonplyground.engine.SearchEngine.() -> DecisionRecord = {
                Reanalysis(this, s.checkerCode, s.cubeCode, shortcut = true).decision(p.decision, p.matchLength, p.jacoby)
            }
            kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Match analysis: game ${p.gameNumber}, decision ${p.index}", owned = true)) {
                kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.BackgroundRun() + com.boldblot.backgammonplyground.engine.GameRun()) { if (engineService.twoSlots) engineService.runBackground(work) else engineService.run(block = work) }
            }.also {
                val ms = (android.os.SystemClock.elapsedRealtime() - started).toDouble()
                analysisMillis = if (analysisMillis == 0.0) ms else analysisMillis * 0.8 + ms * 0.2
                analysisTimed++
                AppLog.i("Analyzed ${p.decision.kind} in ${ms.toLong()} ms (game ${p.gameNumber}, decision ${p.index}): ${analysisSummary(it)}")
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            AppLog.error("Background analysis failed", e)
            p.decision
        }.copy(pending = false)
        var practiceGame = practice != null
        if (p.saved) {
            val (e, g) = repo.savedGame(p.matchId, p.gameNumber) ?: return
            if (g.start != null) practiceGame = true
            if (g.decisions.getOrNull(p.index)?.pending != true) return
            val game = g.copy(decisions = g.decisions.toMutableList().also { it[p.index] = done })
            repo.saveReanalyzedGame(e, game, p.matchLength)
            analysisDone(p.matchId)
            refreshGameOver(p.matchId, p.gameNumber, game, p.matchLength)
        } else {
            // Kept aside while the game goes on (the game's state is not touched mid-play) and saved with it.
            analyzedNow[p.gameNumber to p.index] = done
            _state.value.match?.takeIf { it.id == p.matchId }?.let { saveCurrent(withAnalyzed(it)) }
        }
        if (!practiceGame && (p.blundersBoth || (done.player == Player.HUMAN && !Opponent.isWatched(p.opponentKey)))) {
            repo.saveIfBlunder(
                done, p.matchId, p.gameNumber, p.index, p.matchLength, p.opponentKey, Severity.ERROR,
                opponent = done.player != Player.HUMAN, minError = s.newErrorsMin,
            )
        }
    }

    /** The end-of-game summary of [matchId] with game [number] analyzed further ([game]). */
    private suspend fun refreshGameOver(matchId: Long, number: Int, game: com.boldblot.backgammonplyground.core.GameState, matchLength: Int) {
        val info = _state.value.gameOver?.takeIf { it.matchId == matchId } ?: return
        val summary = if (info.gameNumber == number) Summaries.of(game, matchLength) else null
        val factor = XgRules.errorFactor(matchLength)
        val gameMistakes = if (summary != null) game.decisions.count { d ->
            d.player == Player.HUMAN && !d.auto && XgRules.severity((d.scoredError ?: 0f) * factor).atLeast(Severity.ERROR)
        } else info.mistakes
        val (matchMistakes, firstMistake) = if (info.afterMatch) repo.humanMistakes(matchId) else 0 to null
        val report = runCatching { repo.matchReport(matchId) }.getOrNull()
        _state.update { st ->
            val cur = st.gameOver?.takeIf { it.matchId == matchId } ?: return@update st
            st.copy(
                gameOver = cur.copy(
                    gamePerformance = summary?.performance?.get(0) ?: cur.gamePerformance,
                    cpuPerformance = summary?.performance?.get(1) ?: cur.cpuPerformance,
                    match = report ?: cur.match,
                    mistakes = if (cur.afterMatch) matchMistakes else gameMistakes,
                    reviewGame = if (cur.afterMatch) firstMistake ?: cur.reviewGame else cur.reviewGame,
                ),
            )
        }
    }

    /** Counts the decisions of the current match (or the one whose summary is open) still to analyze. */
    private suspend fun updateAnalysisLeft() {
        val st = _state.value
        val id = st.gameOver?.matchId ?: st.match?.id
        var n = 0
        if (id != null) {
            for (key in pendingGames.filter { it.matchId == id }) {
                n += repo.savedGame(key.matchId, key.number)?.second?.decisions?.count { it.pending } ?: 0
            }
            st.match?.takeIf { it.id == id && it.id != stoppedLive && it.game.phase != Phase.OVER }?.let { m ->
                n += m.game.decisions.indices.count { m.game.decisions[it].pending && (m.gameNumber to it) !in analyzedNow }
            }
        }
        _state.update { it.copy(analysisLeft = n, analysisEta = if (n > 0 && analysisMillis > 0) (analysisMillis * n).toLong() else null) }
        publishWork()
    }

    /** The match whose analysis during play was stopped from Data and help: its games' decisions are left unanalyzed. */
    private var stoppedLive: Long? = null
    /** Decisions timed by the background analysis (the time left is shown from the third on). */
    private var analysisTimed = 0
    /** The most decisions each match had waiting while it was in [PlyGroundApp.work] (its "of N"). */
    private val workTotals = HashMap<Long, Int>()

    /** Each match in the background analysis as a line of [PlyGroundApp.work] (Data and help, the top label). */
    private fun publishWork() {
        val st = _state.value
        val cur = st.gameOver?.matchId ?: st.match?.id
        val left = HashMap<Long, Int>()
        _analysisProgress.value.forEach { (id, p) -> left[id] = p.left }
        if (cur != null && st.analysisLeft > 0) left[cur] = st.analysisLeft
        left.values.removeAll { it <= 0 }
        app.work.items.value.keys.filter { it.startsWith("match-") && it.removePrefix("match-").toLongOrNull() !in left.keys }.forEach {
            app.work.remove(it)
            it.removePrefix("match-").toLongOrNull()?.let { id -> workTotals.remove(id) }
        }
        for ((id, n) in left) {
            val total = maxOf(workTotals[id] ?: 0, n, _analysisProgress.value[id]?.total ?: 0).also { workTotals[id] = it }
            app.work.put(
                com.boldblot.backgammonplyground.engine.WorkItem(
                    "match-$id", com.boldblot.backgammonplyground.engine.WorkKind.MATCH,
                    if (id == cur) "Your match" else "A match from the library", n, total,
                    etaMs = if (analysisTimed >= 3 && analysisMillis > 0) (analysisMillis * n).toLong() else null,
                    stop = { stopFromDataAndHelp(id) },
                ),
            )
        }
    }

    /** Stop in Data and help: match [matchId]'s analysis ends, including the decisions of the game being played. */
    private fun stopFromDataAndHelp(matchId: Long) {
        AppLog.i("Background analysis of match $matchId stopped from Data and help")
        if (_state.value.match?.id == matchId) stoppedLive = matchId
        stopAnalysis(matchId)
    }

    /**
     * Stop on the summary: match [matchId]'s decisions still waiting stay unanalyzed (not counted
     * in PR or statistics; Analyze again in the review finishes them).
     */
    fun stopAnalysis(matchId: Long) {
        // The search running now returns at once; what it finds is not kept (the decision is no longer waiting).
        engineService.stopBackground()
        viewModelScope.launch {
            pendingGames.removeAll { it.matchId == matchId }
            analysisDropped(matchId)
            val dropped = repo.dropPending(matchId)
            _state.update { st -> st.copy(gameOver = st.gameOver?.takeIf { it.matchId == matchId }?.let { it.copy(notAnalyzed = it.notAnalyzed + dropped) } ?: st.gameOver) }
            updateAnalysisLeft()
        }
    }

    /**
     * Delete on the summary at the end of match [matchId]: its analysis stops, it leaves history, statistics
     * and the Match Library (with [errors] its errors too, see deleteMatchEverywhere), and the game screen is cleared.
     */
    fun deleteMatch(matchId: Long, errors: Boolean, then: () -> Unit) {
        viewModelScope.launch {
            pendingGames.removeAll { it.matchId == matchId }
            analysisDropped(matchId)
            com.boldblot.backgammonplyground.ui.review.deleteMatchEverywhere(app, matchId, errors)
            pendingNext = null
            clearCurrent()
            _state.update { GameUiState(loading = false, settings = it.settings) }
            updateAnalysisLeft()
            then()
        }
    }

    /** Games of an imported match: their decisions go to the background analysis. */
    fun queueAnalysis(games: List<GameKey>) {
        viewModelScope.launch {
            if (games.any { it.matchId == stoppedLive }) stoppedLive = null
            games.forEach { luckGames[it] = false }
            enqueue(games)
            startBackgroundAnalysis()
        }
    }

    /** "Analyze now" after a match played without analysis: its decisions go to the background analysis. */
    fun analyzeMatchNow(matchId: Long) {
        viewModelScope.launch {
            if (matchId == stoppedLive) stoppedLive = null
            enqueue(repo.markForAnalysis(matchId, cpu = settings.cpuAnalysis))
            _state.update { st -> st.copy(gameOver = st.gameOver?.copy(offerAnalysis = false)) }
            startBackgroundAnalysis()
        }
    }

    /** Debug builds only: the next roll will be a double of [value]. */
    fun forceDouble(value: Int) {
        if (!BuildConfig.DEBUG) return
        forcedDice.addLast(value)
        forcedDice.addLast(value)
    }

    fun setAutoPlay(on: Boolean) {
        if (!BuildConfig.DEBUG) return
        autoMode = if (on) AutoMode.DEBUG else null
        if (on) continueFlow()
    }

    /** Autofinish: the engine plays the human's side to the end of the game. */
    fun startAutoFinish() {
        val st = _state.value
        val m = st.match ?: return
        if (!st.canAutoFinish) return
        autoMode = AutoMode.FINISH
        // Drop a partly entered move, hints and an open practice prompt.
        setMatch(m)
        retry = null
        _state.update { it.copy(autoFinishing = true, feedback = null, retry = null, hinted = false) }
        continueFlow()
    }

    /** The player taps to stop autofinish and plays on (a forced move or no move is still played for them). */
    fun stopAutoFinishAndPlay() {
        if (autoMode != AutoMode.FINISH) return
        stopAutoFinish()
        continueFlow()
    }

    /** Stops autofinish; the human plays on from the current position. */
    fun stopAutoFinish() {
        if (autoMode != AutoMode.FINISH) return
        autoMode = null
        autoJob?.cancel()
        _state.update { it.copy(autoFinishing = false, board = it.match?.game?.board ?: it.board) }
    }

    private fun autoStep(m: MatchState, mode: AutoMode) {
        if (autoJob?.isActive == true && autoFor === m) return
        autoFor = m
        val g = m.game
        val auto = mode == AutoMode.FINISH
        autoJob = viewModelScope.launch {
            delay(if (auto) settings.autoFinishSpeed.pauseMillis else 300)
            if (autoMode != mode || _state.value.match !== m) return@launch
            when {
                g.resignOffer != null && g.turn == Player.CPU -> answerResign(accept = true)
                g.phase == Phase.DOUBLED && g.responder == Player.HUMAN -> {
                    val view = engine { if (auto) controller.autoCube(m) else controller.analyzeCube(m) }
                    val result = engine { controller.humanRespond(m, view.shouldTake, hinted = false, auto = auto, beaver = view.doubleTake < 0f) }
                    applyHuman(result, message = cpuCubeMessage(result.first), before = m)
                }
                g.phase == Phase.BEAVERED && g.turn == Player.HUMAN -> {
                    val view = engine { if (auto) controller.autoCube(m) else controller.analyzeCube(m) }
                    applyHuman(engine { controller.humanAnswerBeaver(m, raccoon = view.doubleTake > 0f, hinted = false, auto = auto) }, before = m)
                }
                g.phase == Phase.PRE_ROLL && g.turn == Player.HUMAN && rollHeld(m) -> {
                    if (enterDice(opening = false, player = Player.HUMAN)) applyHuman(engine { controller.rollForHuman(m) } to null, before = m)
                    else stopAutoFinish()
                }
                g.phase == Phase.PRE_ROLL && g.turn == Player.HUMAN -> {
                    val wantDouble = g.mayDouble(m.rules, m.score) &&
                        engine { if (auto) controller.autoCube(m) else controller.analyzeCube(m) }.let { it.cubeAvailable && it.shouldDouble }
                    if (wantDouble) doDouble(m, hinted = false, auto = auto)
                    else if (enterDice(opening = false, player = Player.HUMAN)) {
                        applyHuman(engine { controller.humanRoll(m, hinted = false, auto = auto) }, before = m)
                    } else stopAutoFinish()
                }
                g.phase == Phase.MOVING && g.turn == Player.HUMAN -> {
                    val d = g.dice!!
                    val rnd = kotlin.random.Random
                    val move = when {
                        auto -> engine { controller.autoMove(m) }
                        rnd.nextFloat() < 0.25f -> MoveGenerator.legalMoves(g.board, Player.HUMAN, d.d1, d.d2).random(rnd)
                        else -> engine { app.engine.analysis.chooseMove(g.board, m.ctx(), d.d1, d.d2, CpuLevel.EXPERT) }
                    }
                    if (auto) animateHumanMove(g.board, move)
                    applyHuman(engine { controller.humanMove(m, move, hinted = false, auto = auto) }, before = m)
                }
            }
        }
    }

    /** Shows an automatic move of the human checker by checker (at the animation speed). */
    private suspend fun animateHumanMove(start: Board, move: Move) {
        val stepDelay = settings.animation.stepMillis
        if (stepDelay == 0L) return
        var b = start
        for (s in move.steps) {
            b = b.applyStep(Player.HUMAN, s)
            _state.update { it.copy(board = b) }
            delay(stepDelay)
        }
    }

    /**
     * Shows hint play [candidate]'s [arrows] on the board, which stays playable. The arrows start from
     * the position before the move, so a partly entered move is taken back first.
     */
    fun showHintPlay(candidate: Int, arrows: List<MoveArrow>) {
        if (_state.value.steps.isNotEmpty()) applySteps(emptyList())
        _state.update { it.copy(preview = null, previewArrows = arrows, previewCandidate = candidate) }
    }

    /** A second tap on the play shown: its details close and the board shows the position again. */
    fun clearHintPlay() = _state.update { it.copy(preview = null, previewArrows = emptyList(), previewCandidate = null) }

    fun closeHint() = _state.update { it.copy(hint = null, cubeHint = null, preview = null, previewArrows = emptyList(), previewCandidate = null) }

    fun dismissFeedback() {
        retry = null
        _state.update { it.copy(feedback = null, retry = null, preview = null, previewArrows = emptyList(), previewCandidate = null) }
        continueFlow()
    }

    /** Shows [board] instead of the live position (null = back to live). */
    fun preview(board: Board?, arrows: List<MoveArrow> = emptyList(), candidate: Int? = null) =
        _state.update { it.copy(preview = board, previewArrows = arrows, previewCandidate = candidate) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    companion object {
        /** "a gammon (4 points)" for a resignation of [type] at the current cube. */
        fun resignText(type: WinType, m: MatchState): String {
            val points = com.boldblot.backgammonplyground.core.Resignation.result(Player.HUMAN, type, m.game.cube, m.rules).points
            val what = when (type) {
                WinType.SINGLE -> "a single game"
                WinType.GAMMON -> "a gammon"
                WinType.BACKGAMMON -> "a backgammon"
            }
            return "$what ($points point${if (points > 1) "s" else ""})"
        }

        /** How long a "No move" / "Forced move" notice stays on the board. */
        const val NOTICE_MILLIS = 1800L

        const val OFF_TARGET = -1
        const val BAR_TARGET = BAR
    }

    // Last, after every property: what it starts can run right here, before the constructor is done.
    init {
        viewModelScope.launch {
            app.settings.settings.collect { s ->
                val checker = s.playCheckerCode
                controller.settings = AnalysisSettings(
                    plies = checker, cubePlies = s.playCubeCode, cpuPlies = if (s.cpuAnalysis) checker else null,
                    deferred = s.quietPlay && s.analysisTiming == AnalysisTiming.BACKGROUND,
                    none = s.quietPlay && s.analysisTiming == AnalysisTiming.NONE,
                    autoPlies = s.autoFinishDepth.plies, autoChecker = s.autoCheckerCode, autoCube = s.autoCubeCode,
                    quickCubePlies = if (s.quietPlay || s.quickCubeCheck == QuickCubeCheck.OFF) 0 else Depth(s.quickCubeCheck.plies).code,
                )
                val meterOn = s.meter != MeterMode.OFF && _state.value.settings.meter == MeterMode.OFF
                _state.update { it.copy(settings = s) }
                // The meter switched on (in Settings during a match): show it now, not after the next move.
                if (meterOn) _state.value.match?.let { updateMeter(it) }
            }
        }
        viewModelScope.launch {
            if (practice != null) {
                startPractice(practice)
                return@launch
            }
            val current = repo.loadCurrent()
            repo.dropUnfinishedPractice(current?.id)
            val inStats = current?.let { repo.match(it.id)?.inStats } ?: true
            _state.update { it.copy(loading = false, inStats = inStats) }
            if (current != null) resume(current)
            // Decisions left for the background analysis when the app was closed.
            enqueue(repo.gamesWithPending())
            // Games imported without luck (before 0.10.12, or closed before it was worked out).
            repo.gamesMissingLuck().forEach { luckGames.putIfAbsent(it, true) }
            startBackgroundAnalysis()
        }
    }
}

/** Decisions of an imported or finished match still waiting for the background analysis, and how many it started with. */
data class AnalysisProgress(val left: Int, val total: Int)
