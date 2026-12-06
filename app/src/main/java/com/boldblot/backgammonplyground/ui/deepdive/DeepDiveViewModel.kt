package com.boldblot.backgammonplyground.ui.deepdive

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DeepDive
import com.boldblot.backgammonplyground.core.DeepDive.Change
import com.boldblot.backgammonplyground.core.DeepDive.CubeScope
import com.boldblot.backgammonplyground.core.DeepDive.Slot
import com.boldblot.backgammonplyground.core.DeepDive.Tracked
import com.boldblot.backgammonplyground.core.DeepDive.Version
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MoveGenerator
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionAnalysis
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.PositionSeries
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.data.GridFill
import com.boldblot.backgammonplyground.data.PositionSetsRepository
import com.boldblot.backgammonplyground.ui.components.bestCubeLabel
import com.boldblot.backgammonplyground.ui.components.describeAction
import com.boldblot.backgammonplyground.ui.positions.positionAnalysis
import com.boldblot.backgammonplyground.ui.positions.deepenPlays
import com.boldblot.backgammonplyground.ui.positions.comparePlays
import com.boldblot.backgammonplyground.ui.positions.searchedDeeply
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * What a deep dive starts from: [base] (the player who decides at the bottom), the decision to follow first, the
 * plays offered for the other colours ([candidates], best first; empty: every legal play), and the engine and depths
 * (null: those of Settings → Analysis).
 */
data class DeepDiveRequest(
    val base: StudyPosition,
    val tracked: Tracked,
    val candidates: List<Move> = emptyList(),
    val engine: EngineKind? = null,
    val checker: Depth? = null,
    val cube: Depth? = null,
    /** More decisions for the other colour slots, in order (from My positions and the quiz). */
    val preset: List<Tracked> = emptyList(),
    /** The position's last analysis: the slots show their losses by it before the run. */
    val analysis: PositionAnalysis? = null,
    /** A deep dive kept with a set (Match Library → Sets → Deep dive): opens on its results. */
    val restore: DiveSave? = null,
    val id: Long = System.nanoTime(),
) {
    companion object {
        /** A cube answer as a followed decision (a beaver counts as the take; raccoons are not followed). */
        private fun tracked(a: com.boldblot.backgammonplyground.core.MyAnswer?): Tracked? = when {
            a == null -> null
            a.move != null -> a.move.takeIf { !it.isEmpty }?.let { Tracked.Play(it) }
            a.cube == DecisionKind.BEAVER -> Tracked.Cube(DecisionKind.TAKE)
            a.cube in setOf(DecisionKind.DOUBLE, DecisionKind.NO_DOUBLE, DecisionKind.TAKE, DecisionKind.PASS) -> Tracked.Cube(a.cube!!)
            else -> null
        }

        /**
         * From My positions and the quiz: the colour slots start with what was played in the game, the last quiz answer
         * and the best decision of [a] (the same decision once); null when there is none of them.
         */
        fun preset(p: StudyPosition, a: PositionAnalysis?, played: com.boldblot.backgammonplyground.core.MyAnswer?, last: com.boldblot.backgammonplyground.core.MyAnswer?): DeepDiveRequest? {
            val best = of(p, a)?.tracked
            val list = listOfNotNull(tracked(played), tracked(last), best)
            val first = list.firstOrNull() ?: return null
            return DeepDiveRequest(p, first, a?.checker?.candidates?.map { it.move }.orEmpty(), preset = list.drop(1), analysis = a)
        }

        /**
         * A deep dive of [p] following [move] or [cube] (an answer, a play made), else the best decision of [a];
         * null when there is nothing to follow (a checker play without a play or an analysis).
         */
        fun of(p: StudyPosition, a: PositionAnalysis?, move: Move? = null, cube: DecisionKind? = null): DeepDiveRequest? {
            val moves = a?.checker?.candidates?.map { it.move }.orEmpty()
            val e = a?.cube
            val tracked: Tracked = when {
                p.isChecker && move != null && !move.isEmpty -> Tracked.Play(move)
                p.isChecker -> moves.firstOrNull()?.takeIf { !it.isEmpty }?.let { Tracked.Play(it) } ?: return null
                cube != null -> Tracked.Cube(if (cube == DecisionKind.BEAVER) DecisionKind.TAKE else cube)
                e != null && p.doubled -> Tracked.Cube(if (e.doubleTake <= e.doublePass) DecisionKind.TAKE else DecisionKind.PASS)
                e != null -> Tracked.Cube(if (e.shouldDouble) DecisionKind.DOUBLE else DecisionKind.NO_DOUBLE)
                p.doubled -> Tracked.Cube(DecisionKind.TAKE)
                else -> Tracked.Cube(DecisionKind.NO_DOUBLE)
            }
            return DeepDiveRequest(p, tracked, moves, analysis = a)
        }
    }
}

/** What to change, as the chips name it. */
enum class DiveMode(val label: String) {
    /** One checker (0.9.14 to 0.9.20); now part of [CHECKERS]. */
    CHECKER("One checker"),
    CHECKERS("Checkers"), SCORE("Score"), CUBE("Cube");

    companion object {
        /** The choices offered ("Checkers" moves one checker, a stack or several). */
        val offered = listOf(CHECKERS, SCORE, CUBE)
    }
}

/** One change being set up: its kind, its checker slots, and for the score whose score moves. */
data class DimSetup(
    val mode: DiveMode,
    val slots: List<Slot> = emptyList(),
    val scorePlayer: Int = Player.CPU,
    /** The score's range: from [from]-away (0: the match length) down to [to]-away, and a money game. */
    val from: Int = 0,
    val to: Int = 1,
    val money: Boolean = true,
    /** Which scores: 2-away and more, 1-away in the Crawford game, 1-away post-Crawford. */
    val pre: Boolean = true,
    val crawford: Boolean = true,
    val post: Boolean = true,
) {
    val change: Change
        get() = when (mode) {
            DiveMode.CHECKER, DiveMode.CHECKERS -> Change.Checkers(slots)
            DiveMode.SCORE -> Change.Score(scorePlayer, from, to, money, pre, crawford, post)
            DiveMode.CUBE -> Change.Cube
        }
    val checkers: Boolean get() = mode == DiveMode.CHECKER || mode == DiveMode.CHECKERS
}

/** A version's analysis (null while not analyzed), the plays it was asked to keep, and whether it failed. */
data class VersionResult(
    val analysis: PositionAnalysis? = null,
    /** How many times each followed play was searched for this version (a play still shallow is tried again, [MAX_TRIES] at most). */
    val tries: Map<Tracked, Int> = emptyMap(),
    val failed: Boolean = false,
    /** The step-up pass it was made in ([FINAL]: at the analysis level). */
    val stage: Int = FINAL,
) {
    companion object {
        const val MAX_TRIES = 2; const val FINAL = Int.MAX_VALUE

        /**
         * The pass a version is analyzed in next: the first of [stages] initial passes, the next one, or [FINAL] (the
         * analysis level). [had]: the pass of its last analysis (null: none). Build 111 saved the full pass after an
         * initial one as pass 1, not FINAL, so its values kept their brackets.
         */
        /**
         * [todo] in the order it is analyzed: the lowest pass first ([pass]; -1: not analyzed yet), and within a pass the
         * closest decision first by the values it has ([gap]; none, as with one legal play: last). Ties keep their order.
         */
        fun order(todo: List<Int>, pass: (Int) -> Int, gap: (Int) -> Float?): List<Int> =
            todo.sortedWith(compareBy<Int> { pass(it) }.thenBy { gap(it) ?: Float.MAX_VALUE })

        fun nextStage(had: Int?, stages: Int, compare: Boolean): Int = when {
            compare -> FINAL
            had == null -> if (stages > 0) 0 else FINAL
            had < stages - 1 -> had + 1
            else -> FINAL
        }
    }
}

/**
 * What the squares of the grid of two changes show: the fill of Settings → Deep dive (Colour), or the leading colour with
 * the lead, the best play's equity, or how many plays are close.
 */
enum class GridMode(val label: String) { COLOUR("Colour"), LEAD("Lead"), EQUITY("Equity"), CLOSE("Close plays") }

/** The loss of one followed decision in one version. */
sealed interface Loss {
    /** It cannot be decided there (not legal, no cube to turn). */
    data object Illegal : Loss
    data object Pending : Loss
    data class Value(val v: Float) : Loss {
        val best: Boolean get() = v <= DeepDive.TIE
    }
}

data class DeepDiveState(
    val base: StudyPosition,
    /** The base position's last analysis (from where the deep dive was opened): the slots' losses before a run. */
    val baseAnalysis: PositionAnalysis? = null,
    /** What the colour slots offer, best first. */
    val options: List<Tracked>,
    /** The followed decisions by colour slot ([DeepDive.MAX_TRACKED]); the first is always set. */
    val tracked: List<Tracked?>,
    val dims: List<DimSetup>,
    /** The change and the slot the board's taps edit (slot = its slots' size: the next tap picks new checkers). */
    val editDim: Int = 0,
    val editing: Int = 0,
    val versions: List<Version> = emptyList(),
    /** Each change's axis labels, for the chart and the grid. */
    val axes: List<List<String>> = emptyList(),
    val results: List<VersionResult?> = emptyList(),
    /** [version][colour slot] */
    val losses: List<List<Loss>> = emptyList(),
    val running: Boolean = false,
    val selected: Int = 0,
    /** Whether the selected version's details show under its row (a second tap on the row folds them). */
    val detailsOpen: Boolean = true,
    /** Which change runs along the chart (with two). */
    val primary: Int = 0,
    /** The analysis each version gets (null until Settings are read). */
    val engine: EngineKind? = null,
    val checkerDepth: Depth? = null,
    val cubeDepth: Depth? = null,
    val saved: Boolean = false,
    val message: String? = null,
    /** This pass of the analysis: versions done, and left (a play followed meanwhile starts a new pass). */
    val passDone: Int = 0,
    val passLeft: Int = 0,
    /** The step-up pass running ("2-ply"), or null. */
    val passLabel: String? = null,
    /** The followed decision the board's numbers, the band and "best in" are about (item: switch between them). */
    val focus: Int = 0,
    /** The chart's values: equities instead of losses. */
    val absolute: Boolean = false,
    val gridMode: GridMode = GridMode.COLOUR,
    /** The board: only the best play's arrows (of the version shown), not every followed play's. */
    val bestOnly: Boolean = false,
    /** Cube decisions in unlimited games: with beavers. */
    val beavers: Boolean = false,
    /** Cube decisions: the whole of it, or one decision's two choices, each against the other. */
    val cubeView: CubeScope = CubeScope.ALL,
    /** Plays within this of the best count as close (Settings → Deep dive). */
    val closeWithin: Float = 0.02f,
    /** Settings → Deep dive: how Colour mode fills a square, and the colours of the slots (read live). */
    val gridFill: GridFill = GridFill.SOLID,
    val colours: DiveColours = DiveColours.STANDARD,
) {
    /** The followed decision [focus] points at (the first when that slot is empty). */
    val focusSlot: Int get() = focus.takeIf { tracked.getOrNull(it) != null } ?: 0
    val focusText: String get() = text(tracked[focusSlot]!!)
    fun focusBest(i: Int): Boolean = (losses.getOrNull(i)?.getOrNull(focusSlot) as? Loss.Value)?.best == true

    /** Version [i]'s verdict in the cube view (cube decisions), from its analysis. */
    fun cubeBestOf(i: Int): DeepDive.CubeBest? {
        val e = results.getOrNull(i)?.analysis?.cube ?: return null
        val p = versions.getOrNull(i)?.position ?: return null
        return DeepDive.cubeVerdict(e, cubeView, beaversIn(p), p.doubled)
    }

    /** How far version [i]'s cube verdict is from the next one ([DeepDive.cubeLead]), or null. */
    fun cubeLeadOf(i: Int): Float? {
        val e = results.getOrNull(i)?.analysis?.cube ?: return null
        val p = versions.getOrNull(i)?.position ?: return null
        return DeepDive.cubeLead(e, cubeView, beaversIn(p), p.doubled)
    }

    /** The verdict next to version [i]'s, at [cubeLeadOf]'s distance ([DeepDive.cubeNeighbour]), or null. */
    fun cubeNeighbourOf(i: Int): DeepDive.CubeBest? {
        val e = results.getOrNull(i)?.analysis?.cube ?: return null
        val p = versions.getOrNull(i)?.position ?: return null
        return DeepDive.cubeNeighbour(e, cubeView, beaversIn(p), p.doubled)
    }

    /** The verdicts the cube grid's bars stand for: the view's, with beavers only where they are allowed. */
    val cubeColumns: List<DeepDive.CubeBest>
        get() = cubeView.verdicts.filter { beavers || (it != DeepDive.CubeBest.DOUBLE_BEAVER && it != DeepDive.CubeBest.BEAVER) }

    /** A cube decision in the full view: shown by its two verdicts, not by each followed action's loss. */
    val fullCube: Boolean get() = !base.isChecker && cubeView == CubeScope.ALL

    /** Version [i]'s two verdicts: whether to double (or too good), and the answer; null: not analyzed, or the cube is dead. */
    fun cubeVerdictsOf(i: Int): Pair<DeepDive.CubeBest, DeepDive.CubeBest>? {
        val e = results.getOrNull(i)?.analysis?.cube ?: return null
        val p = versions.getOrNull(i)?.position ?: return null
        return DeepDive.cubeVerdicts(e, beaversIn(p), p.doubled)
    }

    private fun beaversIn(p: StudyPosition): Boolean = p.setup.matchLength == 0 && beavers

    /**
     * How close version [i]'s decision is: the best play's lead over the second, or the cube verdict's distance to the next
     * in the view shown. Null: not analyzed, or nothing to choose.
     */
    fun gapOf(i: Int): Float? = if (base.isChecker) leadOf(i) else cubeLeadOf(i)

    /** The best play's lead over the second (version [i]'s analysis), or null. */
    fun leadOf(i: Int): Float? {
        val c = results.getOrNull(i)?.analysis?.checker?.candidates ?: return null
        if (c.size < 2) return null
        return c[0].equity - c[1].equity
    }

    /** How many plays are within [closeWithin] of the best (the best included). */
    fun closeOf(i: Int): Int? {
        val c = results.getOrNull(i)?.analysis?.checker?.candidates ?: return null
        if (c.isEmpty()) return null
        val top = c[0].plies
        return c.count { it.plies == top && c[0].equity - it.equity <= closeWithin }
    }

    val board: Board get() = base.board
    val changes: List<Change> get() = dims.map { it.change }
    val problem: String?
        get() = dims.firstNotNullOfOrNull { DeepDive.problem(base, it.change) }
            ?: if (dims.size == 2 && !dims[0].checkers && dims[0].mode == dims[1].mode &&
                !(dims[0].mode == DiveMode.SCORE && dims[0].scorePlayer != dims[1].scorePlayer)
            ) "Pick two different things to change (both scores: one each)." else null
    val planned: Int get() = if (problem != null) 0 else DeepDive.planned(base, changes)
    val hasResults: Boolean get() = versions.isNotEmpty()

    /** Whether followed play [k] in version [i] was searched less deeply than the best play there (out of the search's range). */
    /**
     * Version [i]'s analysis isn't final: the initial pass's, or a search stopped early. Its values are shown in brackets
     * on the chart and underlined (dashed) in the grid.
     */
    fun versionPartial(i: Int): Boolean {
        val r = results.getOrNull(i) ?: return false
        val a = r.analysis ?: return false
        if (r.stage < VersionResult.FINAL) return true
        val c = a.checker ?: return false
        return c.candidates.firstOrNull()?.let { it.plies >= com.boldblot.backgammonplyground.core.Depth.INCOMPLETE } == true
    }

    /** Followed play [k] of version [i] isn't fully analyzed there (less deeply than the best, or the version isn't final). */
    fun partial(i: Int, k: Int): Boolean = versionPartial(i) || shallow(i, k)

    /** The grid's lead of version [i] isn't final: the version isn't, or its two best plays are at different depths. */
    fun leadPartial(i: Int): Boolean {
        if (versionPartial(i)) return true
        val c = results.getOrNull(i)?.analysis?.checker?.candidates ?: return false
        return c.size >= 2 && c[0].plies != c[1].plies
    }

    fun shallow(i: Int, k: Int): Boolean {
        val t = tracked.getOrNull(k) as? Tracked.Play ?: return false
        val c = results.getOrNull(i)?.analysis?.checker ?: return false
        val p = versions.getOrNull(i)?.position ?: return false
        val target = runCatching { p.board.applyMove(Player.HUMAN, t.move) }.getOrNull() ?: return false
        val cand = c.candidates.firstOrNull { runCatching { p.board.applyMove(Player.HUMAN, it.move) }.getOrNull() == target } ?: return false
        return cand.plies != c.candidates[0].plies
    }

    /** [t]'s loss in the base position by its last analysis, or null (not in it, or no analysis). */
    fun baseLoss(t: Tracked): Float? {
        val a = baseAnalysis ?: return null
        return when (t) {
            is Tracked.Play -> a.checker?.let { DeepDive.playLoss(it, base.board, t.move) }
            is Tracked.Cube -> a.cube?.let { DeepDive.cubeLoss(it, t.kind, base.beavers, base.doubled) }
        }
    }

    /**
     * Best plays of the versions that no slot follows, with the number of versions where each is best, most often first
     * (the same play: the same move notation).
     */
    fun missingBest(): List<Pair<Move, Int>> {
        if (!base.isChecker) return emptyList()
        val followed = tracked.filterIsInstance<Tracked.Play>()
        val count = LinkedHashMap<String, Pair<Move, Int>>()
        versions.indices.forEach { i ->
            val best = results.getOrNull(i)?.analysis?.checker?.candidates?.firstOrNull()?.move ?: return@forEach
            if (best.isEmpty) return@forEach
            val board = versions[i].position.board
            val target = runCatching { board.applyMove(Player.HUMAN, best) }.getOrNull()
            if (followed.any { runCatching { board.applyMove(Player.HUMAN, it.move) }.getOrNull() == target }) return@forEach
            val key = MoveNotation.format(board, Player.HUMAN, best)
            count[key] = best to ((count[key]?.second ?: 0) + 1)
        }
        return count.values.sortedByDescending { it.second }
    }
    val secondary: Int? get() = if (dims.size == 2) 1 - primary else null

    /** The chart ranks bars (several checkers along it: no natural order) instead of drawing lines. */
    val ranked: Boolean get() = dims.getOrNull(primary)?.let { it.mode == DiveMode.CHECKERS && it.slots.size > 1 } == true

    /** The value of the second change the chart shows. */
    val slice: Int get() = secondary?.let { versions.getOrNull(selected)?.coords?.getOrNull(it) } ?: 0

    /** The versions along the chart: per step of the primary change, the version (at [slice]) or null. */
    val row: List<Int?>
        get() {
            val axis = axes.getOrNull(primary) ?: return emptyList()
            val sec = secondary
            return axis.indices.map { j ->
                versions.indices.firstOrNull { i -> versions[i].coords[primary] == j && (sec == null || versions[i].coords[sec] == slice) }
            }
        }

    /**
     * [m] written out: on the base position, or (a play only some versions can make, such as a best play found elsewhere)
     * on the first version that can make it.
     */
    fun playText(m: Move): String {
        val boards = listOf(base.board) + versions.map { it.position.board }
        for (b in boards) {
            val ok = runCatching { b.applyMove(Player.HUMAN, m) }.isSuccess
            if (ok) return runCatching { MoveNotation.format(b, Player.HUMAN, m) }.getOrNull() ?: continue
        }
        return m.steps.joinToString(" ") { "${it.from + 1}/${it.to + 1}" }
    }

    fun text(t: Tracked): String = when (t) {
        is Tracked.Play -> playText(t.move)
        is Tracked.Cube -> when {
            !base.doubled && t.kind == DecisionKind.TAKE -> "Double, take"
            !base.doubled && t.kind == DecisionKind.PASS -> "Double, pass"
            else -> describeAction(t.kind, base.board, Player.HUMAN, null)
        }
    }

    /** Slot [k]'s colour: cube actions by kind (the same colour every time), plays by slot. */
    fun colorOf(k: Int): Color = (tracked.getOrNull(k) as? Tracked.Cube)?.let { colours.cube(it.kind) } ?: colours.plays[k.coerceIn(0, colours.plays.lastIndex)]

    val firstText: String get() = text(tracked[0]!!)

    /** The first followed decision is (equal) best in version [i]. */
    fun firstBest(i: Int): Boolean = (losses.getOrNull(i)?.getOrNull(0) as? Loss.Value)?.best == true

    /**
     * The equity of followed decision [k] in version [i] (the bottom player's, normalized; for a take the taker's), or
     * null; [k] = -1: the best decision's.
     */
    fun equityOf(i: Int, k: Int): Float? {
        val v = versions.getOrNull(i) ?: return null
        val a = results.getOrNull(i)?.analysis ?: return null
        val t = if (k < 0) null else tracked.getOrNull(k) ?: return null
        a.checker?.let { c ->
            if (t == null) return c.candidates.firstOrNull()?.equity
            val m = (t as? Tracked.Play)?.move ?: return null
            val target = runCatching { v.position.board.applyMove(Player.HUMAN, m) }.getOrNull() ?: return null
            return c.candidates.firstOrNull { runCatching { v.position.board.applyMove(Player.HUMAN, it.move) }.getOrNull() == target }?.equity
        }
        val e = a.cube ?: return null
        val after = minOf(e.doubleTake, e.doublePass)
        val kind = (t as? Tracked.Cube)?.kind
        return when {
            v.position.doubled -> when (kind) {
                // The best of the view: in Double / No double the doubler's choice, else the taker's.
                null -> if (cubeView == CubeScope.DOUBLE) -maxOf(e.noDouble, after) else maxOf(-e.doubleTake, -e.doublePass)
                DecisionKind.NO_DOUBLE -> -e.noDouble
                DecisionKind.DOUBLE -> -after
                DecisionKind.TAKE -> -e.doubleTake
                DecisionKind.PASS -> -e.doublePass
                else -> null
            }
            kind == null -> if (e.cubeAvailable) maxOf(e.noDouble, after) else e.noDouble
            kind == DecisionKind.NO_DOUBLE -> e.noDouble
            kind == DecisionKind.DOUBLE -> if (e.cubeAvailable) after else null
            kind == DecisionKind.TAKE -> if (e.cubeAvailable) e.doubleTake else null
            kind == DecisionKind.PASS -> if (e.cubeAvailable) e.doublePass else null
            else -> null
        }
    }

    /** The best play or cube action of version [i], or "". */
    fun bestText(i: Int): String {
        val v = versions.getOrNull(i) ?: return ""
        val a = results.getOrNull(i)?.analysis ?: return ""
        a.checker?.candidates?.firstOrNull()?.let { return MoveNotation.format(v.position.board, Player.HUMAN, it.move) }
        a.cube?.let {
            return if (cubeView == CubeScope.ALL) bestCubeLabel(it, null, beaversIn(v.position)) else cubeBestOf(i)?.label.orEmpty()
        }
        return ""
    }
}

/** Deep dive: the set-up of the versions, their analysis one by one, the results (kept only when saved to a set). */
class DeepDiveViewModel(val app: PlyGroundApp, private val request: DeepDiveRequest) : ViewModel() {

    private val _state = MutableStateFlow(initial())
    val state: StateFlow<DeepDiveState> = _state.asStateFlow()
    private var job: Job? = null

    private fun initial(): DeepDiveState {
        val p = request.base
        val options: List<Tracked> = if (p.isChecker) {
            val d = p.dice!!
            val moves = request.candidates.ifEmpty { MoveGenerator.legalMoves(p.board, Player.HUMAN, d.d1, d.d2) }
            val all = (listOfNotNull((request.tracked as? Tracked.Play)?.move) + moves).filter { !it.isEmpty }
            all.distinctBy { runCatching { p.board.applyMove(Player.HUMAN, it) }.getOrNull() }.map { Tracked.Play(it) }
        } else if (p.doubled) listOf(Tracked.Cube(DecisionKind.TAKE), Tracked.Cube(DecisionKind.PASS))
        else listOf(Tracked.Cube(DecisionKind.NO_DOUBLE), Tracked.Cube(DecisionKind.TAKE), Tracked.Cube(DecisionKind.PASS))
        // Cube decisions: every action followed, always in the same order and colours.
        val wanted = if (!p.isChecker) options else (listOf(request.tracked) + request.preset).map { t -> options.firstOrNull { same(p, it, t) } ?: t }
        val slots = wanted.fold(emptyList<Tracked>()) { acc, t -> if (acc.any { same(p, it, t) }) acc else acc + t }.take(DeepDive.MAX_TRACKED)
        val fresh = DeepDiveState(
            base = p, options = (options + slots.filter { t -> options.none { same(p, it, t) } }), tracked = slots + List(DeepDive.MAX_TRACKED - slots.size) { null },
            engine = request.engine, checkerDepth = request.checker, cubeDepth = request.cube, baseAnalysis = request.analysis,
            dims = listOf(DimSetup(if (p.isChecker) DiveMode.CHECKERS else DiveMode.CUBE)),
            // A take decision opens on the answer to the double.
            cubeView = if (!p.isChecker && p.doubled) CubeScope.TAKE else CubeScope.ALL,
        )
        return request.restore?.let { restored(fresh, it) } ?: fresh
    }

    /** [s] as the deep dive [r] kept with a set: its changes, followed decisions, analysis, versions and results. */
    private fun restored(s: DeepDiveState, r: DiveSave): DeepDiveState? = runCatching {
        val tracked = r.tracked.map { it?.tracked() }.take(DeepDive.MAX_TRACKED)
        val dims = r.dims.map { it.dim() }
        val s1 = s.copy(
            tracked = tracked + List(DeepDive.MAX_TRACKED - tracked.size) { null },
            options = s.options + tracked.filterNotNull().filter { t -> s.options.none { same(s.base, it, t) } },
            dims = dims, engine = r.engineKind() ?: s.engine,
            cubeView = tracked.filterIsInstance<Tracked.Cube>().map { it.kind }.toSet().let { kinds ->
                CubeScope.entries.firstOrNull { it.kinds.toSet() == kinds } ?: s.cubeView
            },
            checkerDepth = r.checker?.let { Depth.of(it) } ?: s.checkerDepth, cubeDepth = r.cube?.let { Depth.of(it) } ?: s.cubeDepth,
        )
        val (versions, axes) = DeepDive.plan(s1.base, s1.changes)
        val results = r.resultsFor(s1.base, s1.changes, versions)
        AppLog.i("Deep dive: opened from a set, ${versions.size} versions, ${results.count { it?.analysis != null }} analyzed")
        withLosses(s1.copy(versions = versions, axes = axes, results = results, selected = versions.indexOfFirst { it.isBase }.coerceAtLeast(0), primary = r.primary.coerceIn(0, (dims.size - 1).coerceAtLeast(0)), saved = true))
    }.onFailure { AppLog.error("Deep dive: could not open the one kept with a set", it) }.getOrNull()

    /** Two plays are the same when they leave the same position. */
    private fun same(p: StudyPosition, a: Tracked, b: Tracked): Boolean = when {
        a is Tracked.Play && b is Tracked.Play ->
            runCatching { p.board.applyMove(Player.HUMAN, a.move) }.getOrNull() == runCatching { p.board.applyMove(Player.HUMAN, b.move) }.getOrNull()
        else -> a == b
    }

    init {
        // The analysis: the one the deep dive came from, else Settings → Analysis.
        viewModelScope.launch {
            val s = app.settings.settings.first()
            val match = request.base.setup.matchLength > 0
            _state.update {
                it.copy(
                    engine = it.engine ?: s.analysisEngine,
                    checkerDepth = it.checkerDepth ?: s.checkerDepth(match),
                    cubeDepth = it.cubeDepth ?: s.cubeDepth(match),
                    closeWithin = s.deepDiveClose,
                    beavers = request.base.beavers,
                )
            }
        }
        // The grid's fill, the colours and the close limit follow Settings → Deep dive live (also from the ⋯ menu's Settings).
        viewModelScope.launch {
            app.settings.settings
                .map { Triple(it.deepDiveGridFill, DiveColours.of(it.deepDivePalette, it.deepDiveCustomColours), it.deepDiveClose) }
                .distinctUntilChanged()
                .collect { (fill, colours, close) -> _state.update { it.copy(gridFill = fill, colours = colours, closeWithin = close) } }
        }
    }

    /** Another engine or depths: after a run, every version is analyzed again. */
    fun setAnalysis(engine: EngineKind, checker: Depth, cube: Depth) {
        val st = _state.value
        if (st.engine == engine && st.checkerDepth == checker && st.cubeDepth == cube) return
        stop()
        viewModelScope.launch {
            // With an initial pass: its values stay (versions done at the old level count as initial, shown in brackets)
            // and only the full pass runs again. Without one: every version again.
            val initial = app.settings.settings.first().deepDiveInitial > 0
            _state.update {
                val kept = if (initial) it.results.map { r -> r?.takeIf { x -> x.analysis != null }?.copy(stage = 0) } else List(it.versions.size) { null }
                withLosses(it.copy(engine = engine, checkerDepth = checker, cubeDepth = cube, results = kept, passDone = 0))
            }
            if (_state.value.hasResults) ensure()
        }
    }

    /** The score change [d]'s range: from [from]-away down to [to]-away, and the money game. */
    fun setScoreRange(d: Int, from: Int, to: Int, money: Boolean) = updateDim(d) { it.copy(from = from, to = to, money = money) }

    /** Which kinds of score change [d] takes: pre-Crawford, the Crawford game, post-Crawford. */
    fun setScoreKinds(d: Int, pre: Boolean, crawford: Boolean, post: Boolean) = updateDim(d) { it.copy(pre = pre, crawford = crawford, post = post) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    fun setFocus(k: Int) = _state.update { it.copy(focus = k) }

    /** Which part of a cube decision is looked at (the whole of it, Double / No double, or Take / Pass): its actions are followed. */
    fun setCubeView(v: CubeScope) = _state.update { st ->
        if (st.base.isChecker) return@update st
        val followed = v.kinds.map { Tracked.Cube(it) }
        val tracked: List<Tracked?> = List(DeepDive.MAX_TRACKED) { i -> followed.getOrNull(i) }
        AppLog.i("Deep dive: cube view ${v.name}, ${if (st.base.doubled) "take" else "double"} decision, ${PositionIds.toXgid(st.base.setup)}")
        withLosses(st.copy(cubeView = v, tracked = tracked, options = followed, focus = 0))
    }
    fun setAbsolute(v: Boolean) = _state.update { it.copy(absolute = v) }
    fun setGridMode(m: GridMode) = _state.update { it.copy(gridMode = m) }
    fun setBestOnly(v: Boolean) = _state.update { it.copy(bestOnly = v) }
    fun setBeavers(v: Boolean) = _state.update { it.copy(beavers = v) }

    // ---- the followed decisions ----

    /** Sets colour slot [k] to [t] (null: empty; the first slot is always set). Missing analyses follow. */
    fun setTracked(k: Int, t: Tracked?) {
        if (k == 0 && t == null) return
        _state.update { st ->
            val list = st.tracked.toMutableList()
            // A decision already in another slot moves here.
            if (t != null) list.indices.forEach { j -> if (j != k && list[j]?.let { same(st.base, it, t) } == true) list[j] = null }
            list[k] = t
            if (list[0] == null) list[0] = t ?: st.tracked[0]
            withLosses(st.copy(tracked = list, passDone = 0))
        }
        if (_state.value.hasResults) ensure()
    }

    // ---- the set-up ----

    fun setMode(d: Int, m: DiveMode) = _state.update { st ->
        val dim = st.dims.getOrNull(d) ?: return@update st
        val slots = if (m == DiveMode.CHECKER) dim.slots.take(1) else dim.slots
        // Two scores: one each.
        val other = st.dims.getOrNull(1 - d)
        val player = if (m == DiveMode.SCORE && other?.mode == DiveMode.SCORE) Player.other(other.scorePlayer) else dim.scorePlayer
        val dims = st.dims.toMutableList().also { it[d] = dim.copy(mode = m, scorePlayer = player, slots = if (m == DiveMode.CHECKER || m == DiveMode.CHECKERS) slots else dim.slots) }
        st.copy(dims = dims, editDim = d, editing = if (slots.isEmpty()) 0 else slots.lastIndex)
    }

    fun setScorePlayer(d: Int, p: Int) = updateDim(d) { it.copy(scorePlayer = p) }

    /** The two-score shortcut: your score along the first change, the opponent's along the second (full ranges). */
    fun bothScores() = _state.update { st ->
        if (st.base.setup.matchLength == 0) return@update st
        st.copy(dims = listOf(DimSetup(DiveMode.SCORE, scorePlayer = Player.HUMAN), DimSetup(DiveMode.SCORE, scorePlayer = Player.CPU)), editDim = 0, editing = 0, primary = 0)
    }

    /** "Analyze again" under a version: its analysis is made again from scratch, with the followed plays. */
    fun reanalyzeVersion(i: Int) {
        val st = _state.value
        if (st.running || i !in st.versions.indices) return
        AppLog.i("Deep dive: analyze again version ${st.versions[i].label}, ${PositionIds.toXgid(st.versions[i].position.setup)}")
        _state.update { s -> withLosses(s.copy(results = s.results.toMutableList().also { l -> if (i < l.size) l[i] = VersionResult() }, passDone = 0)) }
        ensure()
    }

    /** A second change: the first kind the first change is not. */
    fun addDim() = _state.update { st ->
        if (st.dims.size >= 2) return@update st
        val used = st.dims[0].mode
        val mode = when {
            used != DiveMode.SCORE && st.base.setup.matchLength > 0 -> DiveMode.SCORE
            used != DiveMode.CUBE -> DiveMode.CUBE
            else -> DiveMode.CHECKERS
        }
        st.copy(dims = st.dims + DimSetup(mode), editDim = 1, editing = 0, primary = 0)
    }

    /** The change's tab opened in the setup: the board's taps edit it. */
    fun selectDim(d: Int) = _state.update { st ->
        val dim = st.dims.getOrNull(d) ?: return@update st
        if (st.editDim == d) st else st.copy(editDim = d, editing = maxOf(0, dim.slots.lastIndex))
    }

    fun removeDim() = _state.update { it.copy(dims = it.dims.take(1), editDim = 0, editing = it.dims[0].slots.size.coerceAtMost(maxOf(0, it.dims[0].slots.lastIndex)), primary = 0) }

    private fun updateDim(d: Int, f: (DimSetup) -> DimSetup) = _state.update { st ->
        val dim = st.dims.getOrNull(d) ?: return@update st
        st.copy(dims = st.dims.toMutableList().also { it[d] = f(dim) })
    }

    /** How many of [player]'s checkers on [from] the slots already move (all changes). */
    private fun used(st: DeepDiveState, player: Int, from: Int, except: Pair<Int, Int>? = null): Int =
        st.dims.withIndex().sumOf { (d, dim) -> dim.slots.withIndex().filter { (i, s) -> s.player == player && s.from == from && (d to i) != except }.sumOf { it.value.count } }

    /** A tap on the board (bottom player's numbering) while setting up checker changes. */
    fun tapPoint(t: Int) {
        if (t !in 0..23) return
        _state.update { st ->
            val d = st.editDim
            val dim = st.dims.getOrNull(d)?.takeIf { it.checkers } ?: return@update st
            val b = st.board
            val slot = dim.slots.getOrNull(st.editing)
            if (slot == null) {
                if (dim.mode == DiveMode.CHECKER && dim.slots.isNotEmpty()) return@update st
                val s = when {
                    b.count(Player.HUMAN, t) > 0 -> Slot(Player.HUMAN, t, listOf(t))
                    b.count(Player.CPU, 23 - t) > 0 -> Slot(Player.CPU, 23 - t, listOf(23 - t))
                    else -> return@update st.copy(message = "Tap a checker first: yours or your opponent's.")
                }
                if (used(st, s.player, s.from) >= b.count(s.player, s.from)) return@update st.copy(message = "Every checker on that point is already moving.")
                val dims = st.dims.toMutableList().also { it[d] = dim.copy(slots = dim.slots + s) }
                return@update st.copy(dims = dims, editing = dim.slots.size)
            }
            val i = if (slot.player == Player.HUMAN) t else 23 - t
            if (i == slot.from) {
                val max = b.count(slot.player, slot.from) - used(st, slot.player, slot.from, except = d to st.editing)
                // A tap on the stack: one more checker moves with it; with all of them picked, the stack is let go, so
                // another checker or stack can be picked.
                if (slot.count >= max) {
                    val left = dim.slots.toMutableList().also { it.removeAt(st.editing) }
                    return@update st.copy(dims = st.dims.toMutableList().also { it[d] = dim.copy(slots = left) }, editing = left.size)
                }
                return@update st.copy(dims = st.dims.toMutableList().also { it[d] = dim.copy(slots = dim.slots.toMutableList().also { l -> l[st.editing] = slot.copy(count = slot.count + 1) }) })
            }
            if (b.count(Player.other(slot.player), 23 - i) > 0) {
                return@update st.copy(message = if (slot.player == Player.HUMAN) "Your opponent has checkers there." else "You have checkers there.")
            }
            val targets = if (i in slot.targets) slot.targets - i else slot.targets + i
            st.copy(dims = st.dims.toMutableList().also { it[d] = dim.copy(slots = dim.slots.toMutableList().also { l -> l[st.editing] = slot.copy(targets = targets) }) })
        }
    }

    private fun editSlot(f: (Slot) -> Slot) = _state.update { st ->
        val dim = st.dims.getOrNull(st.editDim) ?: return@update st
        val s = dim.slots.getOrNull(st.editing) ?: return@update st
        st.copy(dims = st.dims.toMutableList().also { it[st.editDim] = dim.copy(slots = dim.slots.toMutableList().also { l -> l[st.editing] = f(s) }) })
    }

    fun allOpenPoints() = editSlot { s -> s.copy(targets = DeepDive.openPoints(_state.value.board, s.player)) }
    fun clearPoints() = editSlot { s -> s.copy(targets = listOf(s.from)) }

    /** How many checkers slot [i] of change [d] moves together: 1 up to the checkers on its point not otherwise moving. */
    fun setCount(d: Int, i: Int, n: Int) = _state.update { st ->
        val dim = st.dims.getOrNull(d) ?: return@update st
        val s = dim.slots.getOrNull(i) ?: return@update st
        val max = st.board.count(s.player, s.from) - used(st, s.player, s.from, except = d to i)
        val c = n.coerceIn(1, maxOf(1, max))
        st.copy(dims = st.dims.toMutableList().also { it[d] = dim.copy(slots = dim.slots.toMutableList().also { l -> l[i] = s.copy(count = c) }) })
    }

    /** Picks the slot the board edits; [i] = its slots' size: the next tap picks other checkers. */
    fun editSlotAt(d: Int, i: Int) = _state.update { it.copy(editDim = d, editing = i.coerceIn(0, it.dims.getOrNull(d)?.slots?.size ?: 0)) }

    fun removeSlot(d: Int, i: Int) = _state.update { st ->
        val dim = st.dims.getOrNull(d) ?: return@update st
        val slots = dim.slots.filterIndexed { k, _ -> k != i }
        st.copy(dims = st.dims.toMutableList().also { it[d] = dim.copy(slots = slots) }, editDim = d, editing = if (slots.isEmpty()) 0 else slots.lastIndex)
    }

    /** Several checkers: the next tap on the board picks more checkers. */
    fun addSlot(d: Int) = _state.update { it.copy(editDim = d, editing = it.dims.getOrNull(d)?.slots?.size ?: 0) }

    // ---- the analysis ----

    /** Makes the versions and analyzes them one by one. */
    fun start() {
        // One change with two groups of checkers becomes two changes (A across, B down), so the grid shows them; the
        // versions are the same.
        _state.update { s0 ->
            val d0 = s0.dims.singleOrNull()
            if (d0 != null && d0.checkers && d0.slots.size == 2) s0.copy(dims = d0.slots.map { d0.copy(slots = listOf(it)) }, primary = 0, editDim = 0, editing = 0) else s0
        }
        val st = _state.value
        if (st.running) return
        st.problem?.let { msg -> _state.update { it.copy(message = msg) }; return }
        val (versions, axes) = DeepDive.plan(st.base, st.changes)
        if (versions.size < 2) { _state.update { it.copy(message = "That makes fewer than two versions to compare.") }; return }
        AppLog.i(
            "Deep dive started: ${PositionIds.toXgid(st.base.setup)}, ${versions.size} versions, changes " +
                st.dims.joinToString { it.mode.name + (if (it.mode == DiveMode.SCORE) "(${it.scorePlayer},${it.from}-${it.to},money ${it.money})" else "") + (if (it.checkers) it.slots.joinToString(prefix = "(", postfix = ")") { s -> "${s.player}:${s.from}x${s.count}->${s.targets}" } else "") } +
                ", following ${st.tracked.filterNotNull().joinToString { st.text(it) }}, analysis ${st.engine ?: "default"} ${st.checkerDepth?.label() ?: ""} / ${st.cubeDepth?.label(cube = true) ?: ""}",
        )
        val first = versions.indexOfFirst { it.isBase }.coerceAtLeast(0)
        _state.update { withLosses(it.copy(versions = versions, axes = axes, results = List(versions.size) { null }, selected = first, primary = 0, saved = false, passDone = 0)) }
        ensure()
    }

    /** The followed decisions legal in version [i]. */
    private fun legalIn(st: DeepDiveState, i: Int): List<Tracked> = st.tracked.filterNotNull().filter { DeepDive.isLegal(st.versions[i].position, it) }

    /** Version [i] needs (more) analysis: none yet, or a legal play it does not have and was not asked to keep. */
    private fun needsWork(st: DeepDiveState, i: Int, mode: Mode = Mode()): Boolean {
        val r = st.results.getOrNull(i)
        if (r?.failed == true) return false
        val legal = legalIn(st, i)
        if (legal.isEmpty()) return false
        val a = r?.analysis ?: return true
        // Compare: the followed plays all valued (a play followed later: the version again, cheap).
        if (mode.compare) return a.checker?.let { c -> legal.any { t -> t is Tracked.Play && DeepDive.playLoss(c, st.versions[i].position.board, t.move) == null } } ?: false
        if (r.stage < mode.stages) return true
        val c = a.checker ?: return false
        // A followed play missing from the analysis, or in it from a shallower pass than the best (it came up among the
        // first pass's plays before it was followed), is searched as deeply as the best; each once.
        return legal.any { t -> t is Tracked.Play && (r.tries[t] ?: 0) < VersionResult.MAX_TRIES && !searchedDeeply(st.versions[i].position, c, t.move) }
    }

    /** How a run analyzes: [compare] (followed plays only), or [stages] step-up passes before the analysis level. */
    private data class Mode(val compare: Boolean = false, val stages: Int = 0, val checker: List<Depth> = emptyList(), val cube: List<Depth> = emptyList())

    /** The initial pass (Settings → Deep dive): one level below [checker] / [cube], or none when it isn't lower. */
    private fun stagesFor(initial: Int, checker: Depth, cube: Depth, isChecker: Boolean): Pair<List<Depth>, List<Depth>> {
        val d = when (initial) { 1 -> Depth(1); 2 -> Depth(2); 3 -> Depth(3, com.boldblot.backgammonplyground.core.MoveFilter.FAST); else -> return emptyList<Depth>() to emptyList() }
        val top = if (isChecker) checker else cube
        if (d.plies > top.plies || d == top || (d.plies == top.plies && top.filter == com.boldblot.backgammonplyground.core.MoveFilter.FAST)) return emptyList<Depth>() to emptyList()
        val k = if (d.plies >= cube.plies) cube else d
        return listOf(d) to listOf(k)
    }

    /** Analyzes, one by one, what the versions still need (a play added to the legend later is filled in). */
    private fun ensure() {
        if (job?.isActive == true) return
        _state.update { it.copy(running = true) }
        job = viewModelScope.launch {
            val s = app.settings.settings.first()
            var bestAfterInitial = false
            while (true) {
                // The initial pass over: the best plays nobody follows are followed now (Settings → Deep dive), so the full
                // pass covers them too.
                if (s.deepDiveAutoBest && s.deepDiveInitial > 0 && !bestAfterInitial) {
                    val st0 = _state.value
                    if (st0.versions.isNotEmpty() && st0.results.size == st0.versions.size && st0.results.all { it?.analysis != null } &&
                        st0.results.any { (it?.stage ?: VersionResult.FINAL) < VersionResult.FINAL }) {
                        bestAfterInitial = true
                        val add = st0.missingBest()
                        val free = st0.tracked.indices.filter { st0.tracked[it] == null }
                        if (add.isNotEmpty() && free.isNotEmpty()) {
                            AppLog.i("Deep dive: after the initial pass, following ${add.take(free.size).joinToString { st0.playText(it.first) }}")
                            _state.update { st -> withLosses(st.copy(tracked = st.tracked.toMutableList().also { l -> free.zip(add).forEach { (k, m) -> l[k] = Tracked.Play(m.first) } })) }
                        }
                    }
                }
                val st = _state.value
                val engine = st.engine ?: s.analysisEngine
                val match = st.base.setup.matchLength > 0
                val checker = st.checkerDepth ?: s.checkerDepth(match)
                val cube = st.cubeDepth ?: s.cubeDepth(match)
                val mode = when {
                    s.deepDiveCompare && st.base.isChecker -> Mode(compare = true)
                    s.deepDiveInitial > 0 -> stagesFor(s.deepDiveInitial, checker, cube, st.base.isChecker).let { (c, k) -> Mode(stages = c.size, checker = c, cube = k) }
                    else -> Mode()
                }
                // The lowest pass first (every version at 1-ply before any at 2-ply), then the closest decisions by the pass
                // before, in the cube view shown now.
                val i = VersionResult.order(
                    st.versions.indices.filter { needsWork(st, it, mode) },
                    pass = { st.results.getOrNull(it)?.takeIf { r -> r.analysis != null }?.stage ?: -1 }, gap = st::gapOf,
                ).firstOrNull() ?: break
                if (st.results.getOrNull(i)?.analysis != null) AppLog.i(
                    "Deep dive: next ${st.versions[i].label}, closeness ${st.gapOf(i)?.let { "%.3f".format(java.util.Locale.US, it) } ?: "none"}" +
                        if (st.base.isChecker) "" else " (${st.cubeView.name})",
                )
                val v = st.versions[i]
                val legal = legalIn(st, i)
                val todo = st.versions.indices.count { needsWork(st, it, mode) }
                val had = st.results.getOrNull(i)
                val stage = VersionResult.nextStage(had?.takeIf { it.analysis != null }?.stage, mode.stages, mode.compare)
                val stageIdx = stage.takeIf { it < mode.stages }
                val label = stageIdx?.let { k -> mode.checker[k].label() }
                // In the initial pass, only the versions it still has to analyze count.
                val left = if (stageIdx == null) todo else st.versions.indices.count { j -> needsWork(st, j, mode) && (st.results.getOrNull(j)?.analysis == null || st.results[j]!!.stage < stageIdx) }
                // A new pass (initial → full) counts from 1 again.
                _state.update { it.copy(passLeft = left, passLabel = label, passDone = if (it.passLabel != label) 0 else it.passDone) }
                app.work.put(com.boldblot.backgammonplyground.engine.WorkItem("deepdive", com.boldblot.backgammonplyground.engine.WorkKind.DEEP_DIVE, "Deep dive", todo, maxOf(todo, st.versions.size), stop = { AppLog.i("Deep dive stopped from Data and help"); stop() }))
                val r = try {
                    val keep = legal.filterIsInstance<Tracked.Play>().map { it.move }
                    // Analyzed already at the level: only the followed plays not searched deeply are searched again.
                    val a = kotlinx.coroutines.withContext(com.boldblot.backgammonplyground.engine.EngineLabel("Deep dive: version ${v.label}", owned = true)) {
                        when {
                            mode.compare -> app.engine.run(engine, null, comparePlays(v.position, engine, keep, s.deepDiveCompareMax, s.deepDiveCompareCut))
                            stageIdx != null -> app.engine.run(engine, null, positionAnalysis(v.position, engine, mode.checker[stageIdx], mode.cube[stageIdx], keep))
                            had?.analysis?.checker != null && had.stage == VersionResult.FINAL -> app.engine.run(engine, null, deepenPlays(v.position, had.analysis, checker, cube, keep))
                            else -> app.engine.run(engine, null, positionAnalysis(v.position, engine, checker, cube, keep))
                        }
                    }
                    val final = stage == VersionResult.FINAL && !mode.compare
                    val tries = (had?.tries ?: emptyMap()).toMutableMap().also { m -> if (final) legal.forEach { t -> m[t] = (m[t] ?: 0) + 1 } }
                    if (final) a.checker?.let { c ->
                        val still = legal.filterIsInstance<Tracked.Play>().filter { !searchedDeeply(v.position, c, it.move) }
                        if (still.isNotEmpty()) AppLog.i("Deep dive: version ${v.label} still shallow after ${tries[still[0]]} tries: ${still.joinToString { MoveNotation.format(v.position.board, Player.HUMAN, it.move) }} (${PositionIds.toXgid(v.position.setup)}, ${a.label})")
                    }
                    VersionResult(a, tries, stage = stage)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    AppLog.error("Deep dive: version ${v.label} failed", e)
                    VersionResult(failed = true)
                }
                _state.update { withLosses(it.copy(results = it.results.toMutableList().also { l -> if (i < l.size) l[i] = r }, passDone = it.passDone + 1)) }
            }
            _state.update { it.copy(passLabel = null) }
            app.work.remove("deepdive")
            AppLog.i("Deep dive: ${_state.value.versions.size} versions done")
            // Settings → Deep dive: the best plays nobody follows go into the free slots (then analyzed where needed).
            if (app.settings.settings.first().deepDiveAutoBest) {
                val add = _state.value.missingBest()
                val free = _state.value.tracked.indices.filter { _state.value.tracked[it] == null }
                if (add.isNotEmpty() && free.isNotEmpty()) {
                    AppLog.i("Deep dive: following the best plays not followed: ${add.take(free.size).joinToString { "${_state.value.playText(it.first)} (${it.second})" }}")
                    _state.update { st -> withLosses(st.copy(tracked = st.tracked.toMutableList().also { l -> free.zip(add).forEach { (k, m) -> l[k] = Tracked.Play(m.first) } }, passDone = 0)) }
                    _state.update { it.copy(running = false) }
                    job = null
                    ensure()
                    return@launch
                }
            }
            _state.update { it.copy(running = false) }
        }
    }

    /** [st] with the losses of every followed decision in every version worked out. */
    private fun withLosses(st: DeepDiveState): DeepDiveState = st.copy(
        losses = st.versions.indices.map { i ->
            val v = st.versions[i]
            val r = st.results.getOrNull(i)
            st.tracked.map { t ->
                when {
                    t == null -> Loss.Pending
                    !DeepDive.isLegal(v.position, t) -> Loss.Illegal
                    r == null || r.analysis == null -> if (r?.failed == true) Loss.Illegal else Loss.Pending
                    t is Tracked.Play -> r.analysis.checker?.let { DeepDive.playLoss(it, v.position.board, t.move) }?.let { Loss.Value(it) } ?: Loss.Pending
                    // Take / Pass on roll: the responder's error, against the other choice (not against the doubler's best).
                    t is Tracked.Cube && st.cubeView == CubeScope.TAKE && !v.position.doubled && (t.kind == DecisionKind.TAKE || t.kind == DecisionKind.PASS) ->
                        r.analysis.cube?.let { e -> if (!e.cubeAvailable) Loss.Illegal else Loss.Value(com.boldblot.backgammonplyground.core.DecisionMath.takeError(e, t.kind, v.position.beavers)) } ?: Loss.Pending
                    t is Tracked.Cube -> r.analysis.cube?.let { e -> DeepDive.cubeLoss(e, t.kind, v.position.beavers, v.position.doubled)?.let { Loss.Value(it) } ?: Loss.Illegal } ?: Loss.Pending
                    else -> Loss.Pending
                }
            }
        },
    )

    /** Whether followed play [k] in version [i] was searched less deeply than the best play (its depth, else null). */
    fun shallowDepth(i: Int, k: Int): Int? {
        val st = _state.value
        val t = st.tracked.getOrNull(k) as? Tracked.Play ?: return null
        val c = st.results.getOrNull(i)?.analysis?.checker ?: return null
        val p = st.versions[i].position
        if (searchedDeeply(p, c, t.move)) return null
        val target = runCatching { p.board.applyMove(Player.HUMAN, t.move) }.getOrNull() ?: return null
        return c.candidates.firstOrNull { runCatching { p.board.applyMove(Player.HUMAN, it.move) }.getOrNull() == target }?.plies
    }

    /** "Deepen": searches followed play [k] of version [i] as deeply as the best play. */
    fun deepen(i: Int, k: Int) {
        val t = _state.value.tracked.getOrNull(k) ?: return
        _state.update { st ->
            st.copy(results = st.results.toMutableList().also { l -> l.getOrNull(i)?.let { r -> l[i] = r.copy(tries = r.tries - t) } }, passDone = 0)
        }
        ensure()
    }

    fun stop() {
        job?.cancel()
        job = null
        app.work.remove("deepdive")
        _state.update { it.copy(running = false) }
    }

    /** Back to the set-up: the results are dropped. */
    fun reset() {
        stop()
        _state.update { it.copy(versions = emptyList(), axes = emptyList(), results = emptyList(), losses = emptyList(), selected = 0, saved = false) }
    }

    fun select(i: Int) = _state.update { it.copy(selected = i.coerceIn(0, maxOf(0, it.versions.lastIndex)), detailsOpen = true) }

    /** A tap on a version's row: selects it, or (already selected) folds / unfolds its details. */
    fun tapRow(i: Int) = _state.update { if (i == it.selected) it.copy(detailsOpen = !it.detailsOpen) else it.copy(selected = i.coerceIn(0, maxOf(0, it.versions.lastIndex)), detailsOpen = true) }

    /** Shows value [j] of the second change: the version there at the same step of the first, or its nearest. */
    fun selectSlice(j: Int) = _state.update { st ->
        val sec = st.secondary ?: return@update st
        val at = st.versions.getOrNull(st.selected)?.coords?.get(st.primary) ?: 0
        val here = st.versions.indices.filter { st.versions[it].coords[sec] == j }
        val pick = here.minByOrNull { kotlin.math.abs(st.versions[it].coords[st.primary] - at) } ?: return@update st
        st.copy(selected = pick)
    }

    /** The second change runs along the chart, the first picks the slice. */
    fun swapAxes() = _state.update { st -> if (st.dims.size < 2) st else st.copy(primary = 1 - st.primary) }

    /** The version's position as an XGID for Analyze Position (a double on offer included). */
    fun openInAnalysis(i: Int) {
        val v = _state.value.versions.getOrNull(i) ?: return
        val p = v.position
        app.pendingAnalyze.value = PositionIds.toXgid(p.setup.copy(doubled = p.doubled))
    }

    /** "Edit position" in the menu: Analyze Position with the version shown, or before a run the position the dive starts from. */
    fun editPosition() {
        val st = _state.value
        val p = st.versions.getOrNull(st.selected)?.position ?: st.base
        val xgid = PositionIds.toXgid(p.setup.copy(doubled = p.doubled))
        AppLog.i("Deep dive: edit position (${if (st.hasResults) "version " + st.versions[st.selected].label else "the setup's"}), $xgid")
        app.pendingAnalyze.value = xgid
    }

    /** Which versions Save keeps. */
    enum class Which { ALL, NOT_BEST, SHOWN }

    /** Saves the chosen versions with their analyses as a new set of the Match Library. */
    fun save(name: String, which: Which, done: () -> Unit) {
        val st = _state.value
        val picked = st.versions.indices.filter { i ->
            when (which) {
                Which.ALL -> true
                Which.NOT_BEST -> !st.firstBest(i)
                Which.SHOWN -> i == st.selected
            }
        }
        if (picked.isEmpty()) { _state.update { it.copy(message = "No versions to save.") }; return }
        viewModelScope.launch {
            val items = picked.map { PositionSeries.Item(st.versions[it].position, bottomDecides = true) }
            val setId = app.sets.create(name, items, fromMatch = false, bottomName = "", topName = "", matchLength = 0)
            DiveSave.write(app, setId, DiveSave.of(st))
            val ids = app.sets.positionIds(setId)
            picked.forEachIndexed { k, i ->
                val a = st.results.getOrNull(i)?.analysis ?: return@forEachIndexed
                ids.getOrNull(k)?.let { app.sets.setAnalysis(PositionSetsRepository.cardId(it), a) }
            }
            AppLog.i("Deep dive: saved ${picked.size} versions as set $setId")
            _state.update { it.copy(saved = true, message = "Saved ${picked.size} positions: Match Library → Sets.") }
            done()
        }
    }

    override fun onCleared() {
        app.work.remove("deepdive")
        job?.cancel()
    }
}
