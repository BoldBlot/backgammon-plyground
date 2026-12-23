package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.ui.learning.LearningTools
import com.boldblot.backgammonplyground.ui.learning.LearningToolsButton
import com.boldblot.backgammonplyground.ui.learning.StudyBoard
import com.boldblot.backgammonplyground.ui.learning.TempMapPanel
import com.boldblot.backgammonplyground.ui.learning.TempMapState
import com.boldblot.backgammonplyground.ui.learning.TempRequest
import com.boldblot.backgammonplyground.ui.learning.afterScene
import com.boldblot.backgammonplyground.ui.learning.beforeScene
import androidx.compose.runtime.rememberCoroutineScope
import com.boldblot.backgammonplyground.ui.learning.decisionContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.GridOn
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.CubeSituation
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.LabeledChipGroup
import com.boldblot.backgammonplyground.engine.Waiting
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.data.GameKey
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.ui.positions.SaveToPositionsDialog
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.Reanalysis
import com.boldblot.backgammonplyground.core.GameState
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.PerformanceTotals
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.Summaries
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.ReviewStopLevel
import com.boldblot.backgammonplyground.data.ReviewStopPlayer
import com.boldblot.backgammonplyground.data.ReviewStopType
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.board.ArrowColors
import com.boldblot.backgammonplyground.ui.board.BoardView
import com.boldblot.backgammonplyground.ui.board.DiceView
import com.boldblot.backgammonplyground.ui.board.MoveArrow
import com.boldblot.backgammonplyground.ui.board.arrowsFor
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.CandidateList
import com.boldblot.backgammonplyground.ui.components.CubeTable
import com.boldblot.backgammonplyground.ui.components.Labelled
import com.boldblot.backgammonplyground.ui.components.PlayedBestBar
import com.boldblot.backgammonplyground.ui.components.SeverityBadge
import com.boldblot.backgammonplyground.ui.components.CheckerIcon
import com.boldblot.backgammonplyground.ui.components.ErrorPill
import com.boldblot.backgammonplyground.ui.components.errText
import com.boldblot.backgammonplyground.ui.components.decisionCube
import com.boldblot.backgammonplyground.ui.components.describeAction
import com.boldblot.backgammonplyground.ui.components.describePlayed
import com.boldblot.backgammonplyground.ui.components.bestCubeLabel
import com.boldblot.backgammonplyground.ui.components.fmt
import com.boldblot.backgammonplyground.ui.components.severityColor
import kotlinx.coroutines.Job
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.CubeContext
import kotlinx.coroutines.flow.first
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.filled.Folder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.boldblot.backgammonplyground.ui.learning.TempMode

enum class ReviewFilter(val label: String) { ALL("All"), MINE("Mine"), MISTAKES("My mistakes") }

/**
 * The cube decision before a checker play (the Cube chip): the recorded one ([record]), or one analyzed when
 * asked ([eval] alone); [available] false when the player couldn't double.
 */
data class TurnCube(val record: DecisionRecord?, val eval: CubeEval?, val available: Boolean, val busy: Boolean = false)

data class ReviewState(
    val loading: Boolean = true,
    val match: MatchEntity? = null,
    val games: List<Pair<GameEntity, GameState>> = emptyList(),
    val gameIndex: Int = 0,
    /** Null: Marked alone ([marked] is on). */
    val filter: ReviewFilter? = ReviewFilter.ALL,
    /** The match being finished has marked positions, so the Marked chip shows. */
    val hasMarks: Boolean = false,
    /**
     * The Marked chip. With All, every decision stays in the list and "Next" also stops at the marked
     * ones; with any other filter (or alone) the list holds only the marked ones and "Next" stops at those.
     */
    val marked: Boolean = false,
    /** Index into the filtered decision list. */
    val position: Int = 0,
    /** Candidate whose arrow is shown; null = played and best together. */
    val candidate: Int? = null,
    /** Arrows, the bare position, or the position after the move (chosen in the list, or played). */
    val view: ReviewView = ReviewView.ARROWS,
    /** The selected decision's analysis is closed (tapped again), so the whole list shows. */
    val collapsed: Boolean = false,
    val settings: Settings = Settings(),
    /** Keys (XGID, doubled) of My positions, for the folder marker on decisions filed there. */
    val library: Set<Pair<String, Boolean>> = emptySet(),
    /** Top X per match, before the match ends: the errors going to My positions at its end (game index, decision index). */
    val goingIn: Set<Pair<Int, Int>> = emptySet(),
    /** The Cube chip on a checker play: that turn's cube decision is shown instead ([turnCube] once known). */
    val cubeShown: Boolean = false,
    val turnCube: TurnCube? = null,
    /** Swap players: the opponent at the bottom. Only for this review; never saved. */
    val swapped: Boolean = false,
    /** Analyzing again: decisions done and in all; null = not running. */
    val progress: Pair<Int, Int>? = null,
    val message: String? = null,
) {
    val factor: Float get() = XgRules.errorFactor(match?.length ?: 0)
    val game: GameState? get() = games.getOrNull(gameIndex)?.second

    val decisions: List<IndexedValue<DecisionRecord>>
        get() {
            // Obvious, error-free "no double" decisions (not counted by XG) are left out of the list.
            val marks = game?.marked.orEmpty()
            val all = game?.decisions?.withIndex()?.filterNot { (i, d) ->
                i !in marks && d.kind == DecisionKind.NO_DOUBLE && !d.counted && (d.error ?: 0f) < 0.0005f
            } ?: return emptyList()
            if (onlyMarked) return all.filter { it.index in marks }
            return when (filter) {
                ReviewFilter.ALL, null -> all
                ReviewFilter.MINE -> all.filter { it.value.player == Player.HUMAN }
                ReviewFilter.MISTAKES -> all.filter {
                    (watched != null || it.value.player == Player.HUMAN) && severityOf(it.value).atLeast(Severity.ERROR)
                }
            }
        }

    val current: DecisionRecord? get() = decisions.getOrNull(position)?.value

    /** The game shown, by match and number. */
    val key: GameKey? get() = games.getOrNull(gameIndex)?.first?.let { GameKey(it.matchId, it.number) }

    /** Every error and blunder of the match that is the user's (either player's in a watched match), for the analysis queue. */
    val mistakes: List<Pair<GameKey, IndexedValue<DecisionRecord>>>
        get() = games.flatMap { (e, g) ->
            g.decisions.withIndex().filter { (_, d) -> !d.auto && (watched != null || d.player == Player.HUMAN) && severityOf(d).atLeast(Severity.ERROR) }
                .map { GameKey(e.matchId, e.number) to it }
        }

    /** Only the marked decisions are listed. */
    val onlyMarked: Boolean get() = hasMarks && marked && filter != ReviewFilter.ALL

    /** Whether the decision shown is marked (only while the match's marks count). */
    val currentMarked: Boolean get() = hasMarks && decisions.getOrNull(position)?.index?.let { it in game?.marked.orEmpty() } == true

    /** The user is neither player of this match ([Opponent.watched]): no decision is "mine". */
    val watched: Pair<String, String>? get() = match?.let { Opponent.watchedNames(it.cpuLevel) }

    /** A decision tried again is graded by its first try. */
    fun severityOf(d: DecisionRecord): Severity = XgRules.severity((d.scoredError ?: 0f) * factor)

    private fun isMistake(d: DecisionRecord): Boolean {
        val who = watched != null || when (settings.reviewStopPlayer) {
            ReviewStopPlayer.YOU -> d.player == Player.HUMAN
            ReviewStopPlayer.COMPUTER -> d.player == Player.CPU
            ReviewStopPlayer.BOTH -> true
        }
        val what = when (settings.reviewStopType) {
            ReviewStopType.CHECKER -> d.kind == DecisionKind.CHECKER
            ReviewStopType.CUBE -> d.kind != DecisionKind.CHECKER
            ReviewStopType.BOTH -> true
        }
        return who && what && severityOf(d).atLeast(settings.reviewStopLevel.severity)
    }

    /** Where "Next" stops in [g]: at mistakes, also at marked decisions with Marked on, and only at those when only they are listed. */
    private fun isStop(g: GameState?, d: IndexedValue<DecisionRecord>): Boolean {
        val isMarked = hasMarks && marked && d.index in g?.marked.orEmpty()
        return isMarked || (!onlyMarked && isMistake(d.value))
    }

    /** The next stop of "Next" (game index, list position): later in this game, or in a later game of the match. */
    val nextMistake: Pair<Int, Int>?
        get() {
            val list = decisions
            (position + 1 until list.size).firstOrNull { isStop(game, list[it]) }?.let { return gameIndex to it }
            for (gi in gameIndex + 1 until games.size) {
                val other = copy(gameIndex = gi, position = 0).decisions
                other.indices.firstOrNull { isStop(games[gi].second, other[it]) }?.let { return gi to it }
            }
            return null
        }

    /** The previous stop (game index, list position): earlier in this game, or in an earlier game of the match. */
    val previousMistake: Pair<Int, Int>?
        get() {
            val list = decisions
            (position - 1 downTo 0).firstOrNull { isStop(game, list[it]) }?.let { return gameIndex to it }
            for (gi in gameIndex - 1 downTo 0) {
                val other = copy(gameIndex = gi, position = 0).decisions
                other.indices.lastOrNull { isStop(games[gi].second, other[it]) }?.let { return gi to it }
            }
            return null
        }

    /**
     * True for a game played after the Crawford game. A .mat file cannot say that the
     * Crawford game is over, so on its own such a game is read as the Crawford game.
     */
    val isPostCrawford: Boolean
        get() {
            val m = match ?: return false
            val (e, g) = games.getOrNull(gameIndex) ?: return false
            return m.length > 0 && m.crawford && !g.crawford &&
                (e.scoreBeforeHuman == m.length - 1 || e.scoreBeforeCpu == m.length - 1)
        }
}

class ReviewViewModel(
    val app: PlyGroundApp,
    private val matchId: Long,
    /** Game to open (its number); null = the last one. */
    private val startGame: Int? = null,
    /** Open on "My mistakes". */
    private val mistakesOnly: Boolean = false,
    /** Opened from the summary of a game or match just played: its marked positions still count. */
    private val marksCount: Boolean = false,
    /** "Review marked": open on the marked positions alone. */
    private val markedOnly: Boolean = false,
) : ViewModel() {

    private val _state = MutableStateFlow(ReviewState(filter = if (mistakesOnly) ReviewFilter.MISTAKES else ReviewFilter.ALL))
    val state: StateFlow<ReviewState> = _state.asStateFlow()

    /** The folder markers: what is in My positions, and with Top X what will go at the end of the match. */
    private suspend fun loadLibrary() {
        val keys = com.boldblot.backgammonplyground.ui.positions.libraryKeys(app)
        val st = _state.value
        val s = app.settings.settings.first()
        val m = st.match
        var going = emptySet<Pair<Int, Int>>()
        if (m != null && s.errorsMode == com.boldblot.backgammonplyground.data.ErrorsMode.TOP_X && m.status == com.boldblot.backgammonplyground.data.MatchStatus.IN_PROGRESS) {
            val factor = XgRules.errorFactor(m.length)
            val errors = st.games.flatMapIndexed { gi, (_, g) ->
                g.decisions.mapIndexedNotNull { di, d ->
                    val w = (d.scoredError ?: return@mapIndexedNotNull null) * factor
                    if (d.player == Player.HUMAN && !d.hinted && severityAtLeastError(w)) ((gi.toLong() shl 32) or di.toLong()) to w else null
                }
            }
            going = com.boldblot.backgammonplyground.core.NewErrors.topX(errors, s.topX, s.errorMin, s.topXFiledOf(m.id))
                .map { (it shr 32).toInt() to (it and 0xffffffffL).toInt() }.toSet()
        }
        _state.update { it.copy(library = keys, goingIn = going) }
    }

    private fun severityAtLeastError(w: Float) = XgRules.severity(w).atLeast(Severity.ERROR)

    fun toggleSwap() {
        val on = !_state.value.swapped
        _state.update { it.copy(swapped = on) }
        AppLog.i("Review: swap players ${if (on) "on" else "off"} (match $matchId)")
    }

    fun selectGame(i: Int) = _state.update { it.copy(gameIndex = i, position = 0, candidate = null, collapsed = false, cubeShown = false, turnCube = null) }
    fun setFilter(f: ReviewFilter) = _state.update {
        // Marked would hide what Mine or My mistakes are asked to show.
        it.copy(filter = f, marked = it.marked && f == ReviewFilter.ALL, position = 0, candidate = null, collapsed = false, cubeShown = false, turnCube = null)
    }

    /** The Marked chip. Turned off when it was alone, every decision shows again. */
    fun toggleMarked() = _state.update {
        it.copy(
            marked = !it.marked, filter = it.filter ?: ReviewFilter.ALL,
            position = 0, candidate = null, collapsed = false, cubeShown = false, turnCube = null,
        )
    }
    fun go(pos: Int) = _state.update {
        it.copy(position = pos.coerceIn(0, (it.decisions.size - 1).coerceAtLeast(0)), candidate = null, collapsed = false, cubeShown = false, turnCube = null)
    }

    /** The Cube chip: the selected checker play's cube decision (recorded, or analyzed now), or back to the play. */
    fun toggleCube() {
        val st = _state.value
        if (st.cubeShown) { _state.update { it.copy(cubeShown = false) }; return }
        val m = st.match ?: return
        val g = st.game ?: return
        val (index, d) = st.decisions.getOrNull(st.position) ?: return
        if (d.kind != DecisionKind.CHECKER) return
        // The doubling decision of the same turn comes just before it (an answer to a double may sit between).
        var k = index - 1
        var rec: DecisionRecord? = null
        while (k >= 0 && g.decisions[k].kind != DecisionKind.CHECKER) {
            val c = g.decisions[k]
            if (c.player == d.player && (c.kind == DecisionKind.DOUBLE || c.kind == DecisionKind.NO_DOUBLE)) { rec = c; break }
            k--
        }
        if (rec?.cubeEval != null) { _state.update { it.copy(cubeShown = true, turnCube = TurnCube(rec, rec.cubeEval, true)) }; return }
        val ctx = CubeContext(m.length, d.score, d.crawford, m.jacoby, d.cube, d.player)
        _state.update { it.copy(cubeShown = true, turnCube = TurnCube(rec, null, true, busy = true)) }
        viewModelScope.launch {
            val s = _state.value.settings
            val e = runCatching { app.engine.run(waiting = Waiting.ANALYSIS) { cubeDecision(d.board, ctx, s.cubeCode) } }.getOrNull()
            _state.update { st2 ->
                if (st2.decisions.getOrNull(st2.position)?.value !== d) st2
                else st2.copy(turnCube = TurnCube(rec, e, e?.cubeAvailable ?: false))
            }
        }
    }

    /** The next decision, or the first of the next game after the last one. */
    fun next() {
        val st = _state.value
        if (st.position < st.decisions.size - 1) go(st.position + 1)
        else if (st.gameIndex < st.games.size - 1) selectGame(st.gameIndex + 1)
    }

    /** The previous decision, or the last of the previous game before the first one. */
    fun previous() {
        val st = _state.value
        if (st.position > 0) go(st.position - 1)
        else if (st.gameIndex > 0) _state.update {
            val prev = it.copy(gameIndex = it.gameIndex - 1)
            prev.copy(position = (prev.decisions.size - 1).coerceAtLeast(0), candidate = null, collapsed = false, cubeShown = false, turnCube = null)
        }
    }

    /** A tap on a decision in the list: opens it, or closes its analysis when it is open already. */
    fun tapDecision(pos: Int) {
        if (pos == _state.value.position) _state.update { it.copy(collapsed = !it.collapsed) } else go(pos)
    }
    fun selectCandidate(i: Int?) = _state.update { it.copy(candidate = i) }
    fun setView(v: ReviewView) = _state.update { it.copy(view = v) }

    /**
     * The game being reviewed (or the whole match) in the .mat format read by eXtreme
     * Gammon and GNU Backgammon: file name and content.
     */
    fun exportMat(wholeMatch: Boolean): Pair<String, String>? {
        val s = _state.value
        val match = s.match ?: return null
        if (s.games.isEmpty()) return null
        return MatFiles.matchFile(
            match, s.games, only = if (wholeMatch) null else s.games.getOrNull(s.gameIndex) ?: return null,
            playerName = s.settings.playerName, humanFirst = s.settings.meFirstInFiles,
        )
    }

    private var reanalysis: Job? = null

    /** Analyzes the game shown (or the whole match) again; the results replace the stored analysis. */
    fun reanalyze(r: ReanalyzeRequest) {
        val s = _state.value
        val match = s.match ?: return
        if (reanalysis?.isActive == true) return
        val targets = if (r.wholeMatch) s.games.indices.toList() else listOf(s.gameIndex)
        val re = Reanalysis(app.engine.of(r.engine), r.checker.code, r.cube.code)
        val total = targets.sumOf { i -> s.games[i].second.decisions.count { re.wanted(it, r.cpu) } }
        reanalysis = viewModelScope.launch {
            kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion { app.work.remove("review") }
            var done = 0
            var games = 0
            _state.update { it.copy(progress = 0 to total, message = null) }
            try {
                for (i in targets) {
                    val (e, g) = _state.value.games[i]
                    val decisions = g.decisions.toMutableList()
                    for ((k, d) in g.decisions.withIndex()) {
                        if (!re.wanted(d, r.cpu)) continue
                        app.work.put(com.boldblot.backgammonplyground.engine.WorkItem("review", com.boldblot.backgammonplyground.engine.WorkKind.REANALYSIS, "Review: analyze again", total - done, total, stop = { com.boldblot.backgammonplyground.AppLog.i("Review: analyze again stopped from Data and help"); stopReanalysis() }))
                        decisions[k] = kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Review: game ${i + 1}, decision ${k + 1}", owned = true)) { app.engine.run(r.engine) { re.decision(d, match.length, match.jacoby) } }
                        done++
                        _state.update { it.copy(progress = done to total) }
                    }
                    val g2 = g.copy(decisions = decisions)
                    val e2 = app.repository.saveReanalyzedGame(e, g2, match.length)
                    games++
                    _state.update { st -> st.copy(games = st.games.toMutableList().also { it[i] = e2 to g2 }) }
                }
                // Done: the new analysis shows in the review itself, so no message.
                _state.update { it.copy(progress = null) }
            } catch (c: kotlinx.coroutines.CancellationException) {
                _state.update { it.copy(progress = null, message = "Stopped. $games of ${targets.size} games were analyzed again.") }
                throw c
            } catch (t: Throwable) {
                _state.update { it.copy(progress = null, message = "Analysis failed: ${t.message}") }
            }
        }
    }

    fun stopReanalysis() { reanalysis?.cancel() }

    /** Analyzes the decision shown again (with the Cube chip on, that turn's recorded cube decision) and keeps it with the game. */
    fun reanalyzeOne(r: ReanalyzeRequest) {
        val s = _state.value
        val match = s.match ?: return
        val (shown, checkerOrCube) = s.decisions.getOrNull(s.position) ?: return
        val gi = s.gameIndex
        if (reanalysis?.isActive == true) return
        val turn = s.turnCube?.record?.takeIf { s.cubeShown }?.let { rec -> s.games[gi].second.decisions.indexOfFirst { it === rec } }
        val idx = turn?.takeIf { it >= 0 } ?: shown
        val d = if (idx == shown) checkerOrCube else s.games[gi].second.decisions[idx]
        val re = Reanalysis(app.engine.of(r.engine), r.checker.code, r.cube.code)
        reanalysis = viewModelScope.launch {
            _state.update { it.copy(message = "Analyzing the decision…") }
            val t0 = System.currentTimeMillis()
            try {
                val d2 = kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Review: game ${gi + 1}, decision ${idx + 1}", owned = true)) {
                    app.engine.run(r.engine, com.boldblot.backgammonplyground.engine.Waiting.ANALYSIS) { re.decision(d, match.length, match.jacoby) }
                }
                com.boldblot.backgammonplyground.AppLog.i(
                    "Review: analyzed game ${gi + 1} decision ${idx + 1} (${d.kind}) again, ${r.engine} ${r.checker.label()} / ${r.cube.label(cube = true)}: " +
                        "error ${d.error} -> ${d2.error} in ${System.currentTimeMillis() - t0} ms",
                )
                val (e, g) = _state.value.games[gi]
                val g2 = g.copy(decisions = g.decisions.toMutableList().also { it[idx] = d2 })
                val e2 = app.repository.saveReanalyzedGame(e, g2, match.length)
                _state.update { st -> st.copy(games = st.games.toMutableList().also { it[gi] = e2 to g2 }, message = null, candidate = null, cubeShown = false, turnCube = null) }
            } catch (c: kotlinx.coroutines.CancellationException) {
                _state.update { it.copy(message = null) }
                throw c
            } catch (t: Throwable) {
                com.boldblot.backgammonplyground.AppLog.error("Review: analyzing one decision failed", t)
                _state.update { it.copy(message = "Analysis failed: ${t.message}") }
            }
        }
    }

    fun setStops(level: ReviewStopLevel, player: ReviewStopPlayer, type: ReviewStopType) {
        com.boldblot.backgammonplyground.AppLog.i("Review: Previous/Next stop at $level, $player, $type")
        viewModelScope.launch { app.settings.update { it.copy(reviewStopLevel = level, reviewStopPlayer = player, reviewStopType = type) } }
    }

    /** "Play out": the decision shown, stopped at the T-Roller gate in the background, analyzed with its games (kept with the game). */
    fun playOut() {
        val s = _state.value
        val match = s.match ?: return
        val (idx, d) = s.decisions.getOrNull(s.position) ?: return
        val gi = s.gameIndex
        if (reanalysis?.isActive == true) return
        val checker = s.settings.checkerDepth(true)
        val cube = s.settings.cubeDepth(true)
        reanalysis = viewModelScope.launch {
            _state.update { it.copy(message = "Playing out the games…") }
            val t0 = System.currentTimeMillis()
            val re = com.boldblot.backgammonplyground.core.Reanalysis(app.engine.of(s.settings.analysisEngine), checker.code, cube.code)
            val d2 = runCatching {
                kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Review: play out game ${gi + 1}, decision ${idx + 1}", owned = true)) {
                    app.engine.run(s.settings.analysisEngine, com.boldblot.backgammonplyground.engine.Waiting.ANALYSIS) { re.decision(d, match.length, match.jacoby) }
                }
            }.getOrElse { e ->
                if (e is kotlinx.coroutines.CancellationException) throw e
                com.boldblot.backgammonplyground.AppLog.error("Review: play out failed", e); _state.update { it.copy(message = "Analysis failed: ${e.message}") }; return@launch
            }
            com.boldblot.backgammonplyground.AppLog.i("Review: played out game ${gi + 1} decision ${idx + 1} (${checker.label()} / ${cube.label(cube = true)}) in ${System.currentTimeMillis() - t0} ms")
            val (e, g) = _state.value.games[gi]
            val g2 = g.copy(decisions = g.decisions.toMutableList().also { it[idx] = d2 })
            val e2 = app.repository.saveReanalyzedGame(e, g2, match.length)
            _state.update { st -> st.copy(games = st.games.toMutableList().also { it[gi] = e2 to g2 }, message = null) }
        }
    }

    /** A long press on play [i] of the decision shown: that play searched to the analysis's full depth, kept with the game. */
    fun deepenCandidate(i: Int) {
        val s = _state.value
        val match = s.match ?: return
        val (idx, d) = s.decisions.getOrNull(s.position) ?: return
        val gi = s.gameIndex
        val ch = d.checker ?: return
        val c = ch.candidates.getOrNull(i) ?: return
        val dice = d.dice ?: return
        if (c.plies == ch.candidates.first().plies) { _state.update { it.copy(message = "That play is already searched to full depth.") }; return }
        viewModelScope.launch {
            _state.update { it.copy(message = "Searching the play to full depth…") }
            val ctx = com.boldblot.backgammonplyground.core.CubeContext(match.length, d.score, d.crawford, match.jacoby, d.cube, d.player)
            val new = runCatching { com.boldblot.backgammonplyground.ui.positions.deepenMove(app, null, d.board, d.player, ctx, dice, ch, c.move, s.settings.cubeDepth(match.length > 0).code) }
                .getOrElse { e -> com.boldblot.backgammonplyground.AppLog.error("Review: deepening a play failed", e); _state.update { it.copy(message = "Analysis failed: ${e.message}") }; return@launch }
            // The error of the play made, by the analysis as it is now (the best may have changed).
            val played = d.move?.let { m -> d.board.applyMove(d.player, m) }?.let { t -> new.candidates.firstOrNull { d.board.applyMove(d.player, it.move) == t } }
            val d2 = d.copy(checker = new, error = played?.let { (new.candidates.first().equity - it.equity).coerceAtLeast(0f) } ?: d.error)
            val (e, g) = _state.value.games[gi]
            val g2 = g.copy(decisions = g.decisions.toMutableList().also { it[idx] = d2 })
            val e2 = app.repository.saveReanalyzedGame(e, g2, match.length)
            _state.update { st -> st.copy(games = st.games.toMutableList().also { it[gi] = e2 to g2 }, message = null) }
        }
    }

    /** Puts back the analysis the match came with from its .xg file, in every game analyzed again since. */
    fun restoreOriginal() {
        val s = _state.value
        val match = s.match ?: return
        if (reanalysis?.isActive == true) return
        viewModelScope.launch {
            val games = s.games.map { (e, g) ->
                if (app.repository.reanalyzedSinceImport(e, g)) app.repository.restoreOriginal(e, g, match.length) ?: (e to g) else e to g
            }
            _state.update { it.copy(games = games, candidate = null) }
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    /** A decision the analysis queue has finished: shown here too, so that nothing saved from this review puts the old one back. */
    private fun queued(q: com.boldblot.backgammonplyground.data.QueuedDecision, d: DecisionRecord) = _state.update { st ->
        val gi = st.games.indexOfFirst { (e, _) -> e.matchId == q.game.matchId && e.number == q.game.number }
        val (e, g) = st.games.getOrNull(gi) ?: return@update st
        if (q.index !in g.decisions.indices) return@update st
        st.copy(games = st.games.toMutableList().also { it[gi] = e to g.copy(decisions = g.decisions.toMutableList().also { l -> l[q.index] = d }) })
    }

    /** Puts [asked] (game and decision) in the analysis queue with the levels of [r]. */
    fun enqueue(asked: List<Pair<GameKey, IndexedValue<DecisionRecord>>>, r: ReanalyzeRequest) {
        val m = _state.value.match ?: return
        val name = (if (m.length > 0) "${m.length}-pt" else "Unlimited") + " " + Opponent.versus(m.cpuLevel)
        app.queue.add(asked.map { (key, d) ->
            com.boldblot.backgammonplyground.data.QueuedDecision(
                key, d.index, r.engine, r.checker, r.cube, "$name · game ${key.number}",
                listOfNotNull(d.value.dice?.toString(), describePlayed(d.value)).joinToString("  "), isCube = d.value.kind != DecisionKind.CHECKER,
            )
        })
    }

    /** Writes the note on decision [index] of the game shown; a blank one removes it. */
    fun setNote(index: Int, text: String) {
        val key = _state.value.key ?: return
        viewModelScope.launch {
            val saved = runCatching { app.repository.saveNote(key, index, text) }
                .onFailure { AppLog.error("Review: the note on match ${key.matchId} game ${key.number} decision ${index + 1} was not saved", it) }.getOrNull()
            AppLog.i("Review: note on match ${key.matchId} game ${key.number} decision ${index + 1}: ${if (saved == null) "not saved" else if (text.isBlank()) "removed" else "${text.trim().length} characters"}")
            if (saved == null) { _state.update { it.copy(message = "The note could not be saved.") }; return@launch }
            _state.update { st -> st.copy(games = st.games.map { (e, g) -> if (e.matchId == key.matchId && e.number == key.number) e to g.copy(notes = saved.notes) else e to g }) }
        }
    }

    fun toggleStrip() {
        val on = !_state.value.settings.errorStrip
        AppLog.i("Review: error strip ${if (on) "shown" else "hidden"}")
        viewModelScope.launch { app.settings.update { it.copy(errorStrip = on) } }
    }

    /** Next decision of the human with an error or blunder, in a later game of the match after this game's last. */
    fun nextMistake() {
        val (game, pos) = _state.value.nextMistake ?: return
        _state.update { it.copy(gameIndex = game, position = pos, candidate = null, collapsed = false) }
    }

    /** The decision of the human with an error or blunder (or a marked one) before this one, in an earlier game after this game's first. */
    fun previousMistake() {
        val (game, pos) = _state.value.previousMistake ?: return
        _state.update { it.copy(gameIndex = game, position = pos, candidate = null, collapsed = false) }
    }

    // Last, after every property: what it starts can run right here, before the constructor is done.
    init {
        viewModelScope.launch {
            val match = app.repository.match(matchId)
            val games = app.repository.games(matchId)
            val index = games.indexOfFirst { it.first.number == startGame }.takeIf { it >= 0 } ?: (games.size - 1).coerceAtLeast(0)
            AppLog.i("Review opened: match $matchId, game ${games.getOrNull(index)?.first?.number} of ${games.size}, " + if (startGame != null) "asked for game $startGame" else "no game asked (last game)")
            // Review opens with Marked on (Review my mistakes keeps to the mistakes; the chip can add them).
            val hasMarks = marksCount && games.any { it.second.marked.isNotEmpty() }
            _state.update {
                it.copy(
                    loading = false, match = match, games = games, gameIndex = index, hasMarks = hasMarks,
                    marked = hasMarks && !mistakesOnly, filter = if (hasMarks && markedOnly) null else it.filter,
                )
            }
            loadLibrary()
        }
        viewModelScope.launch { app.queue.analyzed.collect { (q, d) -> queued(q, d) } }
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
    }
}

@Composable
fun ReviewScreen(
    vm: ReviewViewModel, onBack: () -> Unit,
    /** "Quiz this match" in the ⋮ menu: the game quiz's menu for the match. */
    onQuiz: ((Long) -> Unit)? = null,
    /** Opens the analysis queue. */
    onQueue: () -> Unit = {},
) {
    val st by vm.state.collectAsState()
    Box(Modifier.fillMaxSize()) {
        when {
            st.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            st.games.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No finished games in this match yet.")
                TextButton(onClick = onBack) { Text("Back") }
            }
            else -> ReviewContent(st, vm, onBack, onQuiz, onQueue)
        }
    }
}

private fun title(m: MatchEntity?): String = when {
    m == null -> "Review"
    m.length == 0 -> "Unlimited session"
    else -> "${m.length}-point match"
}

@Composable
private fun ReviewContent(st: ReviewState, vm: ReviewViewModel, onBack: () -> Unit, onQuiz: ((Long) -> Unit)? = null, onQueue: () -> Unit = {}) {
    val capture = rememberBoardCapture()
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val acts = decisionActs(st, vm, snackbar, onQueue)
    var summaryOpen by rememberSaveable { mutableStateOf(false) }
    // Learning tools: the Match equity table's dialog and the Temperature map beside the board.
    var table by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val temp = remember { TempMapState(vm.app, scope) }
    LaunchedEffect(st.gameIndex, st.position) { temp.close() }
    var racing by remember { mutableStateOf(false) }
    val tools = LearningTools(
        table = { table = true },
        map = reviewRequest(st, TempMode.MAP)?.let { r -> { temp.open(r, st.settings.tempDepth) } },
        practice = reviewRequest(st, TempMode.PRACTICE)?.let { r -> { temp.open(r, st.settings.tempDepth) } },
        hits = reviewRequest(st, TempMode.HITS)?.let { r -> { temp.open(r, st.settings.tempDepth) } },
        race = st.current?.board?.takeIf { com.boldblot.backgammonplyground.core.RaceCounts.of(it, (st.current?.let { if (it.kind.isResponse) Player.other(it.player) else it.player } ?: Player.HUMAN)) != null }?.let { { racing = true } },
    )
    if (racing) st.current?.board?.let { b -> com.boldblot.backgammonplyground.ui.components.RaceDialog(b, (st.current?.let { if (it.kind.isResponse) Player.other(it.player) else it.player } ?: Player.HUMAN), raceNames(st)[0], raceNames(st)) { racing = false } }
    if (table) {
        val length = st.match?.length ?: 0
        val d = st.current
        val away = if (length > 0 && d != null) (length - d.score[Player.HUMAN]) to (length - d.score[Player.CPU]) else null
        com.boldblot.backgammonplyground.ui.components.MetDialog(
            away, postCrawford = away != null && d != null && !d.crawford && minOf(away.first, away.second) == 1,
        ) { table = false }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Wide enough for the view chips in one row (Board, After, Save, Deep dive); the board and the played/best boxes give way.
        val sideWidth = minOf(440.dp, maxWidth * 0.48f)
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(6.dp)) {
                Column(Modifier.width(sideWidth).fillMaxHeight()) {
                    if (temp.isOpen) TempMapPanel(temp, st.settings, Modifier.fillMaxSize()) else {
                        Header(st, vm, onBack, capture, onQuiz, tools, acts, onOpenSummary = { summaryOpen = true })
                        ToolsOrStrip(st, vm, Modifier.fillMaxWidth().padding(bottom = 4.dp))
                        DecisionList(st, vm, acts, Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val (topStrip, bottomStrip) = reviewStrips(st)
                    com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                        top = topStrip, bottom = bottomStrip,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        capture = capture, showStrips = true,
                    ) { m -> ReviewBoard(st, m, temp.board()) }
                    BottomBar(st, vm, landscape = true)
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                Header(st, vm, onBack, capture, onQuiz, tools, acts, onOpenSummary = { summaryOpen = true })
                val (topStrip, bottomStrip) = reviewStrips(st)
                com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                    top = topStrip, bottom = bottomStrip,
                    modifier = Modifier.fillMaxWidth(),
                    capture = capture, showStrips = true,
                ) { m -> ReviewBoard(st, m, temp.board()) }
                if (temp.isOpen) TempMapPanel(temp, st.settings, Modifier.weight(1f).fillMaxWidth()) else {
                    BottomBar(st, vm, landscape = false)
                    DecisionList(st, vm, acts, Modifier.weight(1f))
                }
            }
        }
        androidx.compose.material3.SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    if (summaryOpen) {
        st.match?.let { m ->
            SavedSummaryDialog(
                vm.app, m.id, gameNumber = st.games.getOrNull(st.gameIndex)?.first?.number, startWithMatch = false,
                onDismiss = { summaryOpen = false },
                onDeleted = { summaryOpen = false; onBack() },
                onQuiz = onQuiz?.let { q -> { summaryOpen = false; q(m.id) } },
            )
        }
    }
}

@Composable
private fun Header(
    st: ReviewState,
    vm: ReviewViewModel,
    onBack: () -> Unit,
    capture: BoardCapture,
    onQuiz: ((Long) -> Unit)? = null,
    tools: LearningTools,
    acts: DecisionActs,
    onOpenSummary: () -> Unit,
) {
    var ask by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(
            title(st.match), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f),
            maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        LearningToolsButton(tools)
        ShareMenu(st, vm, capture)
        MoreMenu(st, vm, acts, onQuiz, onAnalyze = { ask = true })
    }
    st.progress?.let { (done, total) ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Analyzing… $done / $total decisions", style = MaterialTheme.typography.labelMedium)
                LinearProgressIndicator(progress = { if (total == 0) 0f else done / total.toFloat() }, modifier = Modifier.fillMaxWidth())
            }
            TextButton(onClick = vm::stopReanalysis) { Text("Stop") }
        }
    }
    st.message?.let { msg ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(msg, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = vm::dismissMessage) { Text("OK") }
        }
    }
    if (ask) {
        ReanalyzeDialog(
            st.settings, gameNumber = st.games.getOrNull(st.gameIndex)?.first?.number,
            onDismiss = { ask = false },
            cpuDefault = st.settings.cpuAnalysis || st.games.any { (_, g) -> Reanalysis.unanalyzedCpu(g) },
            match = (st.match?.length ?: 0) > 0,
            onStart = { ask = false; vm.reanalyze(it) },
        )
    }
    // One row: the game picker (a menu, so a long match takes no extra row) and the filters.
    val chipsScroll = rememberScrollState()
    Row(Modifier.horizontalScroll(chipsScroll), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (st.games.size > 1) GamePicker(st, vm)
        // First, so a phone shows it without scrolling the row.
        if (st.hasMarks) FilterChip(
            selected = st.marked, onClick = vm::toggleMarked, label = { Text("Marked") },
            leadingIcon = { Icon(com.boldblot.backgammonplyground.ui.components.BlotIcon, null, Modifier.size(18.dp)) },
        )
        FilterChip(
            selected = false,
            onClick = {
                AppLog.i("Review summary opened: match=${st.match?.id}")
                onOpenSummary()
            },
            label = { Text("Summary") },
            leadingIcon = { Icon(Icons.Default.BarChart, null, Modifier.size(18.dp)) },
        )
        ReviewFilter.entries.forEach { f ->
            if (st.watched != null && f == ReviewFilter.MINE) return@forEach
            val label = if (st.watched != null && f == ReviewFilter.MISTAKES) "Mistakes" else f.label
            FilterChip(selected = st.filter == f, onClick = { vm.setFilter(f) }, label = { Text(label) })
        }
    }
    ScrollHint(chipsScroll)
}

/** A thin bar under a sideways-scrolling row, showing that it scrolls and where it is; none when all fits. */
@Composable
private fun ScrollHint(scroll: ScrollState) {
    if (scroll.maxValue == 0 || scroll.maxValue == Int.MAX_VALUE) return
    val track = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    val thumb = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().padding(top = 2.dp).height(3.dp)) {
        val w = size.width
        val viewport = w * w / (w + scroll.maxValue)
        val x = (w - viewport) * scroll.value / scroll.maxValue
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        drawRoundRect(thumb, topLeft = Offset(x, 0f), size = Size(viewport, size.height), cornerRadius = r)
    }
}

@Composable
private fun GamePicker(st: ReviewState, vm: ReviewViewModel) {
    var open by remember { mutableStateOf(false) }
    fun label(e: GameEntity) = "Game ${e.number} (${e.scoreBeforeHuman}-${e.scoreBeforeCpu})"
    Box {
        FilterChip(
            selected = true, onClick = { open = true },
            label = { Text(st.games.getOrNull(st.gameIndex)?.first?.let(::label) ?: "Game") },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, "Choose game") },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            st.games.forEachIndexed { i, (e, _) ->
                DropdownMenuItem(
                    text = { Text(label(e), fontWeight = if (i == st.gameIndex) FontWeight.SemiBold else FontWeight.Normal) },
                    onClick = { open = false; vm.selectGame(i) },
                )
            }
        }
    }
}

/**
 * Sharing: the position shown (XGID, board picture, board with the top five plays), and the game or
 * match as a .mat file, shared or saved, for analysis in XG or gnubg.
 */
/** What Previous and Next stop at (and, with Marked on, the marked decisions). */
@Composable
private fun ReviewStopsDialog(s: Settings, onChange: (ReviewStopLevel, ReviewStopPlayer, ReviewStopType) -> Unit, onDismiss: () -> Unit) {
    @Composable
    fun <T> Choice(isLandscape: Boolean, title: String, all: List<T>, selected: T, label: (T) -> String, pick: (T) -> Unit) {
        LabeledChipGroup(isLandscape, title, labelWidth = 96.dp) {
            for (v in all) FilterChip(selected = v == selected, onClick = { pick(v) }, label = { Text(label(v)) })
        }
    }
    AdaptiveOptionDialog(
        title = "Previous/Next stop at",
        onDismiss = onDismiss,
        primary = DialogAction("OK", onClick = onDismiss),
    ) { isLandscape ->
        Choice(isLandscape, "Decisions that are at least", ReviewStopLevel.entries, s.reviewStopLevel, { it.label }) { onChange(it, s.reviewStopPlayer, s.reviewStopType) }
        Choice(isLandscape, "Made by", ReviewStopPlayer.entries, s.reviewStopPlayer, { it.label }) { onChange(s.reviewStopLevel, it, s.reviewStopType) }
        Choice(isLandscape, "Of the kind", ReviewStopType.entries, s.reviewStopType, { it.label }) { onChange(s.reviewStopLevel, s.reviewStopPlayer, it) }
    }
}

/** The player on roll in the decision shown, then the other, for the race counts. */
private fun raceNames(st: ReviewState): List<String> {
    val roller = st.current?.let { if (it.kind.isResponse) Player.other(it.player) else it.player } ?: Player.HUMAN
    val names = st.watched?.let { listOf(it.first, it.second) } ?: listOf("you", "the opponent")
    return listOf(names[roller], names[Player.other(roller)])
}

/** What can be done with the decision shown: in the menu of its row (a long press) and in the ⋮ menu. */
private class DecisionActs(
    val note: () -> Unit, val analyze: () -> Unit, val queue: () -> Unit, val play: (() -> Unit)?,
    /** The match's mistakes, all put in the queue at once. */
    val mistakes: Int, val queueMistakes: () -> Unit, val waiting: Int, val openQueue: () -> Unit,
)

/** The dialogs of [DecisionActs], and the calls that open them. */
@Composable
private fun decisionActs(st: ReviewState, vm: ReviewViewModel, snackbar: androidx.compose.material3.SnackbarHostState, onQueue: () -> Unit): DecisionActs {
    var one by remember { mutableStateOf(false) }
    var noting by remember { mutableStateOf<Int?>(null) }
    var asked by remember { mutableStateOf<List<Pair<GameKey, IndexedValue<DecisionRecord>>>>(emptyList()) }
    val scope = rememberCoroutineScope()
    val match = (st.match?.length ?: 0) > 0
    val shown = st.decisions.getOrNull(st.position)
    if (one && shown != null) {
        // With the Cube chip on, that turn's cube decision is the one analyzed.
        val checker = shown.value.kind == DecisionKind.CHECKER && !(st.cubeShown && st.turnCube?.record != null)
        ReanalyzeDialog(
            st.settings, gameNumber = null, onDismiss = { one = false }, match = match,
            title = "Analyze this decision", showChecker = checker, showCube = !checker, onStart = { one = false; vm.reanalyzeOne(it) },
        )
    }
    noting?.let { i ->
        val d = st.game?.decisions?.getOrNull(i)
        DecisionNoteDialog(
            st.game?.notes?.get(i).orEmpty(), "Game ${st.key?.number}, decision ${i + 1}" + (d?.let { " · " + listOfNotNull(it.dice?.toString(), describePlayed(it)).joinToString(" · ") } ?: ""),
            onDismiss = { noting = null },
        ) { text -> noting = null; vm.setNote(i, text) }
    }
    if (asked.isNotEmpty()) {
        val list = asked
        ReanalyzeDialog(
            st.settings, gameNumber = null, onDismiss = { asked = emptyList() }, match = match,
            title = if (list.size == 1) "Add to queue" else "Add ${list.size} mistakes to the queue", confirm = "Add",
            note = "Analyzed one after another in the background. The new analysis replaces the old one, in the review and in your statistics.",
            showChecker = list.any { it.second.value.kind == DecisionKind.CHECKER }, showCube = list.any { it.second.value.kind != DecisionKind.CHECKER },
            onStart = { r ->
                asked = emptyList()
                vm.enqueue(list, r)
                scope.launch {
                    val said = snackbar.showSnackbar(
                        if (list.size == 1) "Added to the queue." else "${list.size} decisions added to the queue.", actionLabel = "View",
                        duration = androidx.compose.material3.SnackbarDuration.Short,
                    )
                    if (said == androidx.compose.material3.SnackbarResult.ActionPerformed) onQueue()
                }
            },
        )
    }
    val waiting by vm.app.queue.state.collectAsState()
    val mistakes = remember(st.games, st.match) { st.mistakes }
    val from = remember(shown, st.match) {
        shown?.value?.let { d -> st.match?.let { m -> StudyPosition.of(d, m.length, m.jacoby) } }
            ?.let { p -> com.boldblot.backgammonplyground.core.PositionIds.toXgid(p.setup.copy(doubled = p.doubled)) }
    }
    return DecisionActs(
        note = { noting = shown?.index }, analyze = { one = true },
        queue = { val k = st.key; if (k != null && shown != null) asked = listOf(k to shown) },
        play = from?.let { xgid -> { vm.app.pendingPractice.value = xgid } },
        mistakes = mistakes.size, queueMistakes = { asked = mistakes }, waiting = waiting.left, openQueue = onQueue,
    )
}

/** The entries for the decision shown, the same in both menus. */
@Composable
private fun DecisionItems(st: ReviewState, acts: DecisionActs, close: () -> Unit) {
    val d = st.current
    DropdownMenuItem(
        text = { Text("Note…") }, enabled = d != null, leadingIcon = { Icon(Icons.AutoMirrored.Filled.StickyNote2, null) }, onClick = { close(); acts.note() },
    )
    DropdownMenuItem(
        text = { Text("Analyze this decision…") }, enabled = st.progress == null && d?.auto == false,
        leadingIcon = { Icon(Icons.Default.Refresh, null) }, onClick = { close(); acts.analyze() },
    )
    DropdownMenuItem(
        text = { Text("Add to queue…") }, enabled = d?.auto == false, leadingIcon = { Icon(Icons.Default.PlaylistAdd, null) }, onClick = { close(); acts.queue() },
    )
    DropdownMenuItem(
        text = { Text("Play from here…") }, enabled = acts.play != null, leadingIcon = { Icon(Icons.Default.PlayArrow, null) }, onClick = { close(); acts.play?.invoke() },
    )
}

/** The note on a decision; [onSave] gets the text, blank to remove it. */
@Composable
private fun DecisionNoteDialog(initial: String, what: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog(
        "Note on this decision", onDismiss,
        primary = com.boldblot.backgammonplyground.ui.components.DialogAction("Save") { onSave(text) },
        secondary = com.boldblot.backgammonplyground.ui.components.DialogAction("Cancel", onClick = onDismiss),
    ) { land ->
        if (!land) Text(what, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.material3.OutlinedTextField(
            value = text, onValueChange = { text = it.take(1000) }, minLines = if (land) 2 else 4, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        if (initial.isNotEmpty()) Text("An empty note removes it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** The ⋮ menu: Analyze again, and for a match from an .xg file, Restore original analysis (once analyzed again). */
@Composable
private fun MoreMenu(st: ReviewState, vm: ReviewViewModel, acts: DecisionActs, onQuiz: ((Long) -> Unit)? = null, onAnalyze: () -> Unit) {
    var stops by remember { mutableStateOf(false) }
    if (stops) ReviewStopsDialog(st.settings, onChange = vm::setStops, onDismiss = { stops = false })
    var open by remember { mutableStateOf(false) }
    val fromXg = st.games.any { (e, _) -> e.originalRecord != null }
    // The file's own analysis is kept: it can be put back once some game was analyzed again.
    val restorable by androidx.compose.runtime.produceState(false, st.games) {
        value = fromXg && kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            st.games.any { (e, g) -> e.originalRecord != null && vm.app.repository.reanalyzedSinceImport(e, g) }
        }
    }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, "More") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Analyze again") }, enabled = st.progress == null,
                leadingIcon = { Icon(Icons.Default.Refresh, null) },
                onClick = { open = false; onAnalyze() },
            )
            DecisionItems(st, acts) { open = false }
            DropdownMenuItem(
                text = { Text("Add my mistakes to the queue") }, enabled = acts.mistakes > 0,
                leadingIcon = { Icon(Icons.Default.PlaylistAdd, null) },
                onClick = { open = false; acts.queueMistakes() },
            )
            DropdownMenuItem(
                text = { Text(if (acts.waiting > 0) "Analysis queue (${acts.waiting})" else "Analysis queue") },
                leadingIcon = { Icon(Icons.Default.Checklist, null) },
                onClick = { open = false; acts.openQueue() },
            )
            DropdownMenuItem(
                text = { Text("Previous/Next stop at…") },
                leadingIcon = { Icon(Icons.Default.SkipNext, null) },
                onClick = { open = false; stops = true },
            )
            val matchId = st.match?.id
            if (onQuiz != null && matchId != null) DropdownMenuItem(
                text = { Text("Quiz this match") },
                leadingIcon = { Icon(Icons.Default.School, null) },
                onClick = { open = false; onQuiz(matchId) },
            )
            DropdownMenuItem(
                text = { Text("Swap players") },
                leadingIcon = { Icon(if (st.swapped) Icons.Default.Check else Icons.Default.SwapVert, null) },
                onClick = { open = false; vm.toggleSwap() },
            )
            if (fromXg) DropdownMenuItem(
                text = { Text("Restore original analysis") }, enabled = restorable && st.progress == null,
                leadingIcon = { Icon(Icons.Default.Restore, null) },
                onClick = { open = false; vm.restoreOriginal() },
            )
        }
    }
}

@Composable
private fun ShareMenu(st: ReviewState, vm: ReviewViewModel, capture: BoardCapture) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MatFiles.MIME)) { uri ->
        val content = pending
        pending = null
        if (uri != null && content != null) MatFiles.save(context, uri, content)
    }
    val gameNumber = st.games.getOrNull(st.gameIndex)?.first?.number
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.Share, "Share") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val d = st.current
            val m = st.match
            if (d != null && m != null) {
                SharePositionItems(d, m.length, m.jacoby, PositionShare.title(d, m.length, com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current), capture, m.cpuLevel) { open = false }
                HorizontalDivider()
            }
            // A .mat file can't say where a practice game started.
            if (st.games.any { it.second.start != null }) {
                Text(
                    "A practice game has no .mat file: the format has no start position.", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).width(260.dp),
                )
                return@DropdownMenu
            }
            Text(
                "Export (.mat, for eXtreme Gammon / GNU Backgammon)",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
            for (whole in listOf(false, true)) {
                val what = if (whole) "whole match" else "game $gameNumber"
                DropdownMenuItem(
                    text = { Text("Share $what…") },
                    onClick = { open = false; vm.exportMat(whole)?.let { (name, text) -> MatFiles.share(context, name, text) } },
                )
                DropdownMenuItem(
                    text = { Text("Save $what…") },
                    onClick = {
                        open = false
                        vm.exportMat(whole)?.let { (name, text) -> pending = text; saver.launch(name) }
                    },
                )
            }
            if (st.isPostCrawford) {
                Text(
                    "This game was played after the Crawford game. Export the whole match so that XG and gnubg know that.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp).width(260.dp),
                )
            }
        }
    }
}

/** Arrows for the current decision: the chosen candidate, or played (severity colour) + best (green). */
private fun arrowsOf(st: ReviewState): List<MoveArrow> = st.current?.let { decisionArrows(it, st.candidate, st.factor) } ?: emptyList()

/** Arrows for [d]: candidate [selected], or (null) the played move in its severity colour plus the best in green. */
internal fun decisionArrows(d: DecisionRecord, selected: Int?, factor: Float): List<MoveArrow> {
    // An illegal play's arrows are its steps as written.
    val illegal = d.illegal?.steps?.map { MoveArrow(d.player, it.from, it.to, ArrowColors.neutral, emptyList()) }.orEmpty()
    val a = d.checker ?: return d.move?.let { arrowsFor(d.player, it, ArrowColors.neutral) } ?: illegal
    if (a.candidates.isEmpty()) return illegal
    if (selected != null) {
        val c = a.candidates.getOrNull(selected) ?: return emptyList()
        val sev = XgRules.severity((a.bestEquity - c.equity) * factor)
        return arrowsFor(d.player, c.move, ArrowColors.forSeverity(sev))
    }
    // Tried again: the first try is the play shown (what PR counts).
    val best = a.candidates.first()
    val index = d.reviewIndex
    val played = d.reviewMove ?: index?.let { a.candidates.getOrNull(it)?.move }
    val bestArrows = arrowsFor(d.player, best.move, ArrowColors.best)
    if (played == null || index == 0) return bestArrows + illegal
    return bestArrows + arrowsFor(d.player, played, ArrowColors.forSeverity(XgRules.severity((d.scoredError ?: 0f) * factor)))
}

@Composable
private fun reviewStrips(st: ReviewState): Pair<com.boldblot.backgammonplyground.ui.board.PlayerStripInfo, com.boldblot.backgammonplyground.ui.board.PlayerStripInfo> {
    val sw = st.swapped
    val m = st.match
    val d = st.current
    val length = m?.length ?: 0
    val crawford = d?.crawford ?: st.game?.crawford ?: false
    val score = d?.score ?: listOf(0, 0)
    val baseColors = boardColorsFor(st.settings)
    val watched = m?.let { Opponent.watchedNames(it.cpuLevel) }
    val rawBottomName = watched?.first ?: st.settings.playerName.ifBlank { "Player" }
    val rawTopName = watched?.second ?: m?.let { Opponent.displayName(it.cpuLevel).ifBlank { "Computer" } } ?: "Computer"
    val bottomIdx = if (sw) Player.CPU else Player.HUMAN
    val topIdx = if (sw) Player.HUMAN else Player.CPU
    val humanPr = remember(m?.humanPerformance) {
        m?.humanPerformance?.let { runCatching { com.boldblot.backgammonplyground.data.AppJson.decodeFromString<com.boldblot.backgammonplyground.core.PerformanceTotals>(it).pr }.getOrNull() }
    }
    val detail = if (watched != null) "imported" else m?.let {
        if (it.imported) "imported" else humanPr?.let { pr -> "PR ${"%.1f".format(java.util.Locale.US, pr)}" } ?: ""
    }.orEmpty()
    val oppDetail = if (watched != null) "imported" else m?.let { if (it.imported) "imported" else Opponent.displayName(it.cpuLevel) }.orEmpty()
    val top = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = if (sw) rawBottomName else rawTopName,
        score = score.getOrElse(topIdx) { 0 },
        oppScore = score.getOrElse(bottomIdx) { 0 },
        matchLength = length,
        scoreAway = st.settings.scoreAway,
        crawford = crawford,
        checker = if (sw) baseColors.human else baseColors.cpu,
        rim = if (sw) baseColors.humanRim else baseColors.cpuRim,
        onRoll = d?.player == topIdx,
        detail = if (sw) detail else oppDetail,
    )
    val bottom = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = if (sw) rawTopName else rawBottomName,
        score = score.getOrElse(bottomIdx) { 0 },
        oppScore = score.getOrElse(topIdx) { 0 },
        matchLength = length,
        scoreAway = st.settings.scoreAway,
        crawford = crawford,
        checker = if (sw) baseColors.cpu else baseColors.human,
        rim = if (sw) baseColors.cpuRim else baseColors.humanRim,
        onRoll = d?.player == bottomIdx,
        detail = if (sw) oppDetail else detail,
    )
    return top to bottom
}

@Composable
private fun ReviewBoard(st: ReviewState, modifier: Modifier, study: StudyBoard? = null) {
    val sw = st.swapped
    fun Board.sw() = if (sw) swapped() else this
    fun CubeState.sw() = if (sw && owner >= 0) copy(owner = Player.other(owner)) else this
    fun DiceView.sw() = if (sw) copy(owner = Player.other(owner)) else this
    val colors = boardColorsFor(st.settings).let { if (sw) it.swapped() else it }
    if (study != null) {
        val b = study.board.sw()
        BoardView(
            board = b, modifier = modifier, colors = colors, mirrored = st.settings.mirrorBoard,
            dice = listOfNotNull(study.dice?.sw()), cube = study.cube.sw(), crawford = study.crawford, crawfordSign = st.settings.crawfordSign,
            dmp = study.dmp, pips = listOf(b.pipCount(Player.HUMAN), b.pipCount(Player.CPU)),
        )
        return
    }
    val d = st.current
    val (board, after) = d?.let { reviewBoard(it, st.view, st.candidate) } ?: ((st.game?.board ?: Board.INITIAL) to false)
    val dice = d?.dice?.takeIf { !after }?.let { DiceView(d.player, it.highFirst) }
    val shown = board.sw()
    BoardView(
        board = shown, modifier = modifier,
        colors = colors,
        mirrored = st.settings.mirrorBoard,
        dice = listOfNotNull(dice?.sw()),
        cube = (d?.let { decisionCube(it).first } ?: CubeState()).sw(),
        cubeOffered = d?.let { decisionCube(it).second } ?: false,
        crawford = d?.crawford ?: st.game?.crawford ?: false,
        crawfordSign = st.settings.crawfordSign,
        dmp = d != null && com.boldblot.backgammonplyground.core.Scoring.isDmp(st.match?.length ?: 0, d.score, d.crawford),
        pips = listOf(shown.pipCount(Player.HUMAN), shown.pipCount(Player.CPU)),
        arrows = if (st.view.arrows) arrowsOf(st).map { if (sw) it.copy(player = Player.other(it.player)) else it } else emptyList(), arrowsAfter = after,
    )
}

/** The view chips and Save for the decision shown. */
@Composable
private fun ReviewTools(st: ReviewState, vm: ReviewViewModel, modifier: Modifier = Modifier) {
    val d = st.current ?: return
    var saving by remember { mutableStateOf(false) }
    val study = remember(d, st.match) { st.match?.let { m -> StudyPosition.of(d, m.length, m.jacoby) } }
    if (saving && study != null) {
        val labels = com.boldblot.backgammonplyground.core.Labels.of(d, st.match?.length ?: 0, opponent = (d.player != Player.HUMAN).takeIf { st.watched == null }).mapTo(HashSet()) { it.name }
        // A marked position keeps the mark as a label.
        if (st.currentMarked) labels += com.boldblot.backgammonplyground.core.AutoLabel.MARKED.name
        SaveToPositionsDialog(vm.app, study, "Game review", labels, com.boldblot.backgammonplyground.core.MyAnswer.played(d)) { saving = false }
    }
    // Deep dive: follows the play (or cube action) made, at the depths of Settings → Analysis.
    val tracked = when (d.reviewKind) {
        DecisionKind.CHECKER -> d.reviewMove?.takeIf { !it.isEmpty }?.let { com.boldblot.backgammonplyground.core.DeepDive.Tracked.Play(it) }
        DecisionKind.DOUBLE, DecisionKind.NO_DOUBLE, DecisionKind.TAKE, DecisionKind.PASS -> com.boldblot.backgammonplyground.core.DeepDive.Tracked.Cube(d.reviewKind)
        DecisionKind.BEAVER -> com.boldblot.backgammonplyground.core.DeepDive.Tracked.Cube(DecisionKind.TAKE)
        else -> null
    }
    val dive = if (study != null && tracked != null) {
        { vm.app.pendingDeepDive.value = com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest(study, tracked, candidates = d.checker?.candidates?.map { it.move }.orEmpty(), analysis = com.boldblot.backgammonplyground.core.PositionAnalysis(checker = d.checker, cube = d.cubeEval)) }
    } else null
    ReviewViewChips(st.view, d.move != null || d.illegal != null, vm::setView, { saving = true }.takeIf { study != null }, modifier, onDeepDive = dive)
}

/** The view buttons, or in their place the strip of the game's errors (the button in the row under the board switches). */
@Composable
private fun ToolsOrStrip(st: ReviewState, vm: ReviewViewModel, modifier: Modifier = Modifier) {
    if (st.settings.errorStrip) ErrorStrip(remember(st.decisions) { st.decisions.map { it.value } }, st.factor, st.position, boardColorsFor(st.settings), vm::go, modifier)
    else ReviewTools(st, vm, modifier)
}

/**
 * Under the board: the played and best moves, the decision stepper and (in portrait) the view chips.
 * In landscape the played/best bar keeps its room on cube decisions, so the board keeps its size.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BottomBar(st: ReviewState, vm: ReviewViewModel, landscape: Boolean) {
    val d = st.current
    val a = d?.checker
    if (st.settings.showPlayedBest) {
        if (d != null && a != null && a.candidates.isNotEmpty()) {
            // Tried again: the first try (what PR counts) is the play shown.
            val played = d.reviewMove
            val best = a.candidates.first()
            PlayedBestBar(
                playedText = played?.let { MoveNotation.format(d.board, d.player, it) } ?: if (d.illegal != null) describePlayed(d) else "?",
                playedError = d.scoredError, playedSeverity = st.severityOf(d),
                bestText = MoveNotation.format(d.board, d.player, best.move), bestEquity = best.equity,
                modifier = Modifier.padding(top = 4.dp),
                // An illegal play is not among the listed ones: tapping it goes back to the play made.
                onPlayed = { if (d.illegal != null) vm.selectCandidate(null) else d.reviewIndex?.let { vm.selectCandidate(it) } },
                onBest = { vm.selectCandidate(0) },
            )
        } else if (d != null) {
            PlayedBestBar(
                playedText = describePlayed(d),
                playedError = d.scoredError, playedSeverity = st.severityOf(d),
                bestText = d.cubeEval?.let { bestCubeLabel(it, d.kind, d.beavers) } ?: "[n/a]", bestEquity = null,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
    val n = st.decisions.size
    FlowRow(
        Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        // Previous and Next: the mistakes (and marked positions); the arrows step through every decision, at either end of a game on
        // into the previous or next game.
        StepRow(
            if (n == 0) "0 / 0" else "${st.position + 1} / $n",
            onPreviousMistake = vm::previousMistake.takeIf { st.previousMistake != null },
            onPrevious = vm::previous.takeIf { st.position > 0 || st.gameIndex > 0 },
            onNext = vm::next.takeIf { st.position < n - 1 || st.gameIndex < st.games.size - 1 },
            onNextMistake = vm::nextMistake.takeIf { st.nextMistake != null },
            strip = st.settings.errorStrip, onStrip = vm::toggleStrip,
        )
        if (!landscape) ToolsOrStrip(st, vm)
    }
}

/**
 * All decisions of the game in one scrolling list (Galaxy style). The selected decision opens in place
 * with its analysis, so list and analysis share the whole height (no tabs, no second small window).
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun DecisionList(st: ReviewState, vm: ReviewViewModel, acts: DecisionActs, modifier: Modifier) {
    val colors = boardColorsFor(st.settings)
    // The row whose menu is open (a long press).
    var menuAt by remember(st.gameIndex, st.filter) { mutableStateOf<Int?>(null) }
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val listState = rememberLazyListState()
    // keep one decision of context above the selected one, its analysis right below
    LaunchedEffect(st.position, st.gameIndex, st.filter) {
        if (st.decisions.isNotEmpty()) listState.animateScrollToItem((st.position - 1).coerceAtLeast(0))
    }
    LazyColumn(
        modifier.fillMaxWidth().padding(vertical = 4.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp)),
        state = listState,
    ) {
        if (st.decisions.isEmpty()) {
            item {
                Text(
                    when {
                        st.onlyMarked -> "No marked positions in this game."
                        st.filter == ReviewFilter.MISTAKES -> "No errors or blunders in this game. Well played!"
                        else -> "No decisions."
                    },
                    Modifier.padding(10.dp),
                )
            }
        }
        itemsIndexed(st.decisions) { pos, (_, d) ->
            val luck = remember(st.game) { st.game?.luckOf().orEmpty() }
            val sev = st.severityOf(d)
            val selected = pos == st.position
            // A mistake can colour its whole row; the row chosen is then outlined, as its shade would not show.
            val rows = st.settings.severityRows
            val tint = if (rows && d.scoredError != null && sev != Severity.NONE) com.boldblot.backgammonplyground.ui.components.severityFill(sev).copy(alpha = if (dark) 0.28f else 0.42f) else null
            val outline = if (rows && selected) Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp)) else Modifier
            Column(outline.background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)) {
                if (menuAt == pos) Box {
                    DropdownMenu(expanded = true, onDismissRequest = { menuAt = null }) { DecisionItems(st, acts) { menuAt = null } }
                }
                Row(
                    Modifier.fillMaxWidth()
                        .background(tint ?: if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent)
                        .combinedClickable(onLongClick = { if (!selected) vm.go(pos); menuAt = pos }) { vm.tapDecision(pos) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CheckerIcon(if (d.player == Player.HUMAN) colors.human else colors.cpu, rim = if (d.player == Player.HUMAN) colors.humanRim else colors.cpuRim)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        d.dice?.toString() ?: "",
                        Modifier.width(26.dp), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        describePlayed(d),
                        Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    // The roll's luck: horseshoes for lucky, 💩 for unlucky (either player's roll).
                    com.boldblot.backgammonplyground.ui.components.LuckMarker(
                        luck.getOrNull(st.decisions[pos].index), st.settings,
                        // Between two others nobody is "me".
                        opponent = st.watched == null && d.player == Player.CPU, Modifier.padding(horizontal = 2.dp),
                    )
                    if (st.decisions[pos].index in st.game?.notes.orEmpty()) Icon(
                        Icons.AutoMirrored.Filled.StickyNote2, "Note", Modifier.padding(horizontal = 3.dp).size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (st.hasMarks && st.decisions[pos].index in st.game?.marked.orEmpty()) {
                        Icon(com.boldblot.backgammonplyground.ui.components.BlotIcon, "Marked", Modifier.padding(horizontal = 4.dp).size(16.dp))
                    }
                    val scored = d.scoredError
                    // In My positions (filled folder), or going there at the end of the match with Top X (outlined).
                    val inLibrary = d.player == Player.HUMAN && st.match != null && sev.atLeast(Severity.ERROR) &&
                        com.boldblot.backgammonplyground.core.StudyPosition.of(d, st.match.length, st.match.jacoby)?.let { (it.xgid to it.doubled) in st.library } == true
                    val going = !inLibrary && (st.gameIndex to st.decisions[pos].index) in st.goingIn
                    if (inLibrary || going) {
                        Icon(
                            if (inLibrary) Icons.Default.Folder else Icons.Outlined.Folder,
                            if (inLibrary) "In My positions" else "Goes to My positions at the end of the match",
                            Modifier.size(16.dp).padding(end = 2.dp), tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (scored != null && sev != Severity.NONE && !selected) ErrorPill(errText(-scored), sev, style = MaterialTheme.typography.bodySmall, mono = true)
                    if (scored != null && selected) SeverityBadge(sev, scored * st.factor, factor = st.factor)
                }
                if (selected && !st.collapsed) {
                    DecisionAnalysis(st, vm, d, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp))
                    st.game?.notes?.get(st.decisions[pos].index)?.let { note ->
                        Row(
                            Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp).fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp)).clickable(onClick = acts.note).padding(10.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.StickyNote2, null, Modifier.size(18.dp))
                            Text(note, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        item { GameSummary(st, Modifier.padding(6.dp)) }
    }
}

/** The selected decision's analysis, shown under its row in [DecisionList]. */
@Composable
private fun DecisionAnalysis(st: ReviewState, vm: ReviewViewModel, d: DecisionRecord, modifier: Modifier) {
    val colors = boardColorsFor(st.settings)
    Column(modifier) {
        val notes = buildList {
            if (d.hinted) add("hint used, not counted")
            if (d.auto) add("played by autofinish, not counted")
            if (d.illegal != null) add("illegal play, as the match file has it: not counted")
            val quick = d.player == Player.CPU && (d.checker?.plies ?: d.cubeEval?.plies) == com.boldblot.backgammonplyground.core.MatchController.LIGHT_PLIES
            if (quick && !d.counted) add("quick 1-ply analysis, not in the computer's PR (its analysis is off)")
            else if (d.error != null && !d.counted && !d.hinted) add("obvious decision, not counted in PR")
            if (d.kind == DecisionKind.CHECKER && d.checker?.legalMoves == 1) add("forced move")
            d.firstTry?.let { t ->
                val last = describeAction(d.kind, d.board, d.player, d.move)
                val tries = if (t.retries == 1) "tried again" else "tried ${t.retries} more times"
                add("first try shown and counted in PR; $tries, played at last: $last (final)")
            }
        }
        if (notes.isNotEmpty()) {
            Text(notes.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(4.dp))
        // A checker play's Cube chip shows the cube decision of the same turn (no doubles are often left out of the list).
        if (d.kind == DecisionKind.CHECKER) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = !st.cubeShown, onClick = { if (st.cubeShown) vm.toggleCube() }, label = { Text("Checker") })
                FilterChip(selected = st.cubeShown, onClick = { if (!st.cubeShown) vm.toggleCube() }, label = { Text("Cube") })
            }
        }
        val tc = st.turnCube
        if (st.cubeShown && tc != null) {
            val played = tc.record?.let { describeAction(it.kind, it.board, it.player, null) }
            when {
                tc.busy -> Text("Analyzing the cube decision…", style = MaterialTheme.typography.bodyMedium)
                tc.eval == null -> Text("The cube decision could not be analyzed.")
                !tc.eval.cubeAvailable -> Text("No cube decision: the cube wasn't available to ${st.watched?.let { w -> if (d.player == Player.HUMAN) w.first else w.second } ?: if (d.player == Player.HUMAN) "you" else "the computer"}.")
                else -> {
                    val sev = tc.record?.scoredError?.let { st.severityOf(tc.record) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Before this roll: " + (played ?: "rolled (not recorded)"),
                            style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f),
                        )
                        val e = tc.record?.scoredError
                        if (e != null && sev != null && sev != Severity.NONE) ErrorPill(errText(-e), sev, style = MaterialTheme.typography.bodySmall, mono = true)
                    }
                    CubeTable(tc.eval, tc.record?.kind, st.factor, d.beavers || tc.record?.beavers == true, colors = colors, rollerHuman = d.player == Player.HUMAN,
                        situation = st.match?.let { m -> CubeSituation(d.board, com.boldblot.backgammonplyground.core.CubeContext(m.length, d.score, d.crawford, m.jacoby, d.cube, d.player), st.watched) })
                }
            }
            return@Column
        }
        when {
            d.checker != null && d.checker.candidates.isNotEmpty() -> CandidateList(
                board = d.board, player = d.player, analysis = d.checker, factor = st.factor,
                highlightIndex = d.reviewIndex, maxRows = 8, selectedIndex = st.candidate, detailed = true,
                playedLabel = if (st.watched != null) "played" else "you",
                triedIndices = d.triedIndices, finalIndex = d.checker.playedIndex.takeIf { d.firstTry != null },
                moverColor = if (d.player == Player.HUMAN) colors.human else colors.cpu,
                moverRim = if (d.player == Player.HUMAN) colors.humanRim else colors.cpuRim,
                opponentRim = if (d.player == Player.HUMAN) colors.cpuRim else colors.humanRim,
                opponentColor = if (d.player == Player.HUMAN) colors.cpu else colors.human,
                onSelect = { i, _ -> vm.selectCandidate(if (st.candidate == i) null else i) },
                onDeepen = { i, _ -> vm.deepenCandidate(i) },
            )
            d.cubeEval != null -> CubeTable(d.cubeEval, d.kind, st.factor, d.beavers, colors = colors, rollerHuman = (d.player == Player.HUMAN) != d.kind.isResponse,
                situation = st.match?.let { CubeSituation.of(d, it.length, it.jacoby)?.copy(names = st.watched) })
            d.kind == DecisionKind.CHECKER && d.checker != null -> Text("No legal move.")
            d.auto -> Text("Not analyzed (played by autofinish).")
            d.pending -> Text("Not analyzed yet: waiting for the background analysis. Analyze again does it now.")
            d.player == Player.CPU -> Text("Not analyzed. Analyze again, with \"The computer's decisions too\" on, analyzes it.")
            else -> Text("Not analyzed. Analyze again analyzes it.")
        }
    }
}

@Composable
private fun GameSummary(st: ReviewState, modifier: Modifier = Modifier) {
    val g = st.game ?: return
    if (g.result == null) return
    val s = Summaries.of(g, st.match?.length ?: 0)
    Column(
        modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(10.dp),
    ) {
        Text("Game summary", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        val r = g.result
        val how = when {
            r.byPass -> "double passed"
            r.resigned -> "${r.type.name.lowercase().replace("single", "single game")} resigned"
            else -> r.type.name.lowercase().replace("single", "single game")
        }
        Labelled("Result", "${st.watched?.let { if (r.winner == Player.HUMAN) it.first else it.second } ?: if (r.winner == Player.HUMAN) "You" else "Computer"} +${r.points} ($how)")
        PerfRows(st.watched?.first ?: "You", s.performance[0])
        PerfRows(st.watched?.second ?: "Computer", s.performance[1])
    }
}

@Composable
private fun PerfRows(who: String, p: PerformanceTotals) {
    Labelled(
        "$who PR (checker / cube)",
        "${p.pr?.let { fmt(it) } ?: "–"}  (${p.checkerPr?.let { fmt(it) } ?: "–"} / ${p.cubePr?.let { fmt(it) } ?: "–"})",
    )
    Labelled(
        "$who errors / blunders",
        "${p.checkerErrors + p.doubleErrors + p.takeErrors} / ${p.checkerBlunders + p.doubleBlunders + p.takeBlunders}",
    )
}

/** What the Temperature map is about in the review: the decision shown, before its roll and after the move picked or made. */
private fun reviewRequest(st: ReviewState, mode: TempMode): TempRequest? {
    val match = st.match ?: return null
    val d = st.current ?: return null
    val names = st.watched == null
    val ctx = decisionContext(d, match.length, match.jacoby)
    val move = st.candidate?.let { d.checker?.candidates?.getOrNull(it)?.move } ?: d.reviewMove
    val after = if (d.dice != null && move != null) afterScene(d.board, ctx, move, names = names) else null
    return TempRequest(
        beforeScene(d.board, ctx, d.dice, names = names), after, if (names && ctx.onRoll == Player.HUMAN) "My roll" else "Before roll",
        "review, match ${match.id}", startAfter = true, mode = mode,
    )
}
