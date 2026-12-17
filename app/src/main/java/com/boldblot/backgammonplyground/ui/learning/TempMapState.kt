package com.boldblot.backgammonplyground.ui.learning

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.Dice
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.PositionSetup
import com.boldblot.backgammonplyground.core.RollMap
import com.boldblot.backgammonplyground.core.RollPlay
import com.boldblot.backgammonplyground.core.Rolls
import com.boldblot.backgammonplyground.core.Scoring
import com.boldblot.backgammonplyground.engine.EngineLabel
import com.boldblot.backgammonplyground.ui.board.DiceView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.boldblot.backgammonplyground.core.HitRolls
import com.boldblot.backgammonplyground.core.Move

/** A position the Temperature map is about: [ctx].onRoll is about to roll on [board]. */
data class TempScene(
    val board: Board,
    val ctx: CubeContext,
    /** "after 8/5 6/5 · Computer rolls". */
    val title: String,
    /** The roll that was (or is) rolled here, if known: shown on the board and in bold in the map. */
    val rolled: Dice? = null,
    /** The position of a decision the player has yet to finish: looking at its values is a hint. */
    val current: Boolean = false,
)

/** Which learning tool is open beside the board: the Temperature map, its practice, or "Mark the rolls that hit". */
enum class TempMode { MAP, PRACTICE, HITS }

/** What the map was opened on: the position before the roll, and after a move (either may be missing). */
data class TempRequest(
    val before: TempScene?,
    val after: TempScene?,
    /** "My roll" or "Before roll". */
    val beforeLabel: String,
    val source: String,
    val startAfter: Boolean,
    val mode: TempMode = TempMode.MAP,
    /** A [TempScene.current] position's values were shown. */
    val onValuesShown: () -> Unit = {},
)

/** What the board shows while the map is open. */
data class StudyBoard(val board: Board, val dice: DiceView?, val cube: CubeState, val crawford: Boolean, val dmp: Boolean)

enum class TempTab(val label: String) { MAP("Map"), LIST("List"), GRAPH("Graph") }

/**
 * The Temperature map (or its practice) on one screen: what it is about, the rolls worked out so far, the tapped
 * roll and the practice's marks. The 21 rolls are searched one at a time, so the map fills in and closing stops it.
 * "Mark the rolls that hit" shares the scene and the marks, but goes by the rules alone ([hitPlays]).
 */
class TempMapState(private val app: PlyGroundApp, private val scope: CoroutineScope) {
    var request by mutableStateOf<TempRequest?>(null)
        private set
    var after by mutableStateOf(false)
        private set
    var tab by mutableStateOf(TempTab.MAP)
    var selected by mutableStateOf<Dice?>(null)
        private set
    var plays by mutableStateOf<Map<Dice, RollPlay>>(emptyMap())
        private set
    var marks by mutableStateOf<Map<Dice, Boolean>>(emptyMap())
        private set
    var revealed by mutableStateOf(false)
        private set
    /** "Mark the rolls that hit": the rolls that do, each with a play that hits. */
    var hitPlays by mutableStateOf<Map<Dice, Move>>(emptyMap())
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var depth by mutableStateOf(2)
        private set
    private var job: Job? = null
    private val done = mutableMapOf<Pair<TempScene, Int>, Map<Dice, RollPlay>>()

    val isOpen: Boolean get() = request != null
    val practice: Boolean get() = request?.mode == TempMode.PRACTICE
    val hits: Boolean get() = request?.mode == TempMode.HITS
    val scene: TempScene? get() = request?.let { if (after) it.after else it.before }
    val map: RollMap? get() = if (plays.size == Rolls.ALL.size) RollMap(plays) else null

    /** The answers may be seen: always in the map, in the practice and the hits once revealed. */
    val showsValues: Boolean get() = request?.mode == TempMode.MAP || revealed

    fun open(r: TempRequest, plies: Int) {
        val startAfter = if (r.startAfter) r.after != null else r.before == null
        if (r.before == null && r.after == null) return
        request = r
        after = startAfter
        depth = plies
        tab = TempTab.MAP
        fresh()
        AppLog.i(
            if (r.mode == TempMode.HITS) "Rolls that hit opened (${r.source}): ${side()}, ${xgid(scene!!)}"
            else "Temperature map opened (${r.source}): ${if (r.mode == TempMode.PRACTICE) "practice" else "map"}, ${side()}, $plies-ply, ${xgid(scene!!)}",
        )
        compute()
    }

    fun close() {
        if (request == null) return
        AppLog.i(if (hits) "Rolls that hit closed" else "Temperature map closed: ${plays.size} of ${Rolls.ALL.size} rolls")
        job?.cancel()
        request = null
        done.clear()
        fresh()
    }

    fun showAfter(v: Boolean) {
        val r = request ?: return
        if (v == after || (if (v) r.after else r.before) == null) return
        after = v
        fresh()
        AppLog.i("Temperature map: ${side()}, ${xgid(scene!!)}")
        compute()
    }

    fun changeDepth(plies: Int) {
        if (plies == depth || request == null) return
        depth = plies
        selected = null
        AppLog.i("Temperature map: depth $plies-ply")
        compute()
        scope.launch { app.settings.update { it.copy(tempDepth = plies) } }
    }

    /** A tap on a roll: its play goes on the board (a second tap takes it off). */
    fun tap(d: Dice) {
        if (!showsValues || (if (hits) d !in hitPlays else d !in plays)) return
        selected = if (selected == d) null else d
        AppLog.i("${if (hits) "Rolls that hit" else "Temperature map"}: roll $d ${if (selected == null) "off" else "on"} the board")
    }

    /** The mark on [d]: in the practice good, then bad, then none; for the hits on or off. */
    fun mark(d: Dice) {
        if (showsValues) return
        marks = when (marks[d]) {
            null -> marks + (d to true)
            true -> if (hits) marks - d else marks + (d to false)
            false -> marks - d
        }
    }

    fun revealHits() {
        if (!hits || revealed) return
        revealed = true
        val s = HitRolls.score(marks.keys, hitPlays.keys)
        AppLog.i(
            "Rolls that hit: found ${s.found} of ${s.total}, wrong ${s.wrong.size} (${s.wrong.joinToString()}), " +
                "missed ${s.missed.joinToString()}; ${HitRolls.throws(hitPlays.keys)} of 36, ${scene?.let { xgid(it) }}",
        )
        valuesShown()
    }

    fun reveal(threshold: Float, everyRoll: Boolean) {
        val m = map ?: return
        revealed = true
        val s = m.score(marks, threshold, everyRoll)
        AppLog.i(
            "Temperature practice: found ${s.found} of ${s.total}, wrong ${s.wrong.size} (${s.wrong.joinToString()}), " +
                "missed ${s.missed.joinToString()}; ${if (everyRoll) "every roll" else "swing $threshold"}, $depth-ply, ${scene?.let { xgid(it) }}",
        )
        valuesShown()
    }

    fun retry() {
        revealed = false
        selected = null
        marks = emptyMap()
    }

    fun searchAgain() = compute()

    fun board(): StudyBoard? {
        val s = scene ?: return null
        val roller = s.ctx.onRoll
        val d = selected
        val play = d?.let { if (hits) hitPlays[it] else plays[it]?.move }
        return StudyBoard(
            board = if (play == null) s.board else s.board.applyMove(roller, play),
            dice = (if (play != null) d else s.rolled)?.let { DiceView(roller, it.highFirst) },
            cube = s.ctx.cube,
            crawford = s.ctx.crawford,
            dmp = Scoring.isDmp(s.ctx.matchLength, s.ctx.score, s.ctx.crawford),
        )
    }

    private fun fresh() {
        selected = null
        marks = emptyMap()
        revealed = false
        error = null
        plays = emptyMap()
        hitPlays = emptyMap()
    }

    private fun side() = if (after) "after the move" else "before the roll"

    private fun valuesShown() {
        if (scene?.current == true) request?.onValuesShown?.invoke()
    }

    private fun compute() {
        job?.cancel()
        val s = scene ?: return
        val plies = depth
        error = null
        if (hits) {
            val start = SystemClock.elapsedRealtime()
            hitPlays = HitRolls.of(s.board, s.ctx.onRoll)
            AppLog.i("Rolls that hit: ${HitRolls.throws(hitPlays.keys)} of 36 (${hitPlays.keys.joinToString()}) in ${SystemClock.elapsedRealtime() - start} ms")
            return
        }
        done[s to plies]?.let { plays = it; if (showsValues) valuesShown(); return }
        plays = emptyMap()
        job = scope.launch {
            val start = SystemClock.elapsedRealtime()
            try {
                for (d in Rolls.ALL) {
                    val p = withContext(EngineLabel("Temperature map", preempts = true)) {
                        app.engine.run { rollPlay(s.board, s.ctx, d.d1, d.d2, plies) }
                    }
                    if (p == null) {
                        error = "The search was stopped."
                        AppLog.i("Temperature map: stopped at roll $d, $plies-ply, ${xgid(s)}")
                        return@launch
                    }
                    plays = plays + (d to p)
                    if (showsValues && plays.size == 1) valuesShown()
                }
                done[s to plies] = plays
                val m = RollMap(plays)
                AppLog.i(
                    "Temperature map: 21 rolls at $plies-ply in ${SystemClock.elapsedRealtime() - start} ms, " +
                        "average %.3f, lowest %.3f, highest %.3f, ${xgid(s)}".format(java.util.Locale.US, m.average, m.lowest, m.highest),
                )
            } catch (e: CancellationException) {
                AppLog.i("Temperature map: search left after ${plays.size} rolls, ${SystemClock.elapsedRealtime() - start} ms")
                throw e
            } catch (e: Exception) {
                AppLog.error("Temperature map failed, $plies-ply, ${xgid(s)}", e)
                error = "The search failed."
            }
        }
    }

    private fun xgid(s: TempScene): String = runCatching {
        PositionIds.toXgid(
            PositionSetup(
                s.board, s.ctx.onRoll, dice = s.rolled, cube = s.ctx.cube, matchLength = s.ctx.matchLength, score = s.ctx.score,
                crawford = s.ctx.crawford, jacoby = s.ctx.jacoby, format = "XGID",
            ),
        )
    }.getOrDefault("?")
}
