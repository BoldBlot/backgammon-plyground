package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/** Cube points, race counts, the text diagram, the luck-adjusted result and automatic doubles. */
class EasyFeaturesTest {

    private val start = "XGID=-b----E-C---eE---c-e----B-:0:0:1:00:0:0:0:0:10"

    private fun money(cube: CubeState = CubeState(), jacoby: Boolean = false) =
        CubeContext(0, listOf(0, 0), crawford = false, jacoby = jacoby, cube = cube, onRoll = Player.HUMAN)

    // ---- cube points ---------------------------------------------------------------------------

    private fun probs(win: Float, wg: Float = 0f, lg: Float = 0f) = listOf(win, wg, 0f, lg, 0f)

    @Test
    fun moneyTakePointsWithoutGammons() {
        val p = CubePoints.of(probs(0.7f), money(), Board.INITIAL, x = 1.0)!!
        // Dead cube: take with 25%; fully live cube: 20%.
        assertEquals(0.25, p.dead.take!!, 0.002)
        assertEquals(0.20, p.live.take!!, 0.002)
        // Dead cube: double as soon as you are the favourite; live cube: only at the cash point.
        assertEquals(0.5, p.dead.double!!, 0.002)
        assertEquals(p.live.cash!!, p.live.double!!, 0.002)
        assertNull(p.dead.tooGood)
        assertEquals(0.5, p.gammonNow.roller, 1e-9)
    }

    @Test
    fun gammonsRaiseTheTakePointAndAllowTooGood() {
        // A quarter of the wins are gammons.
        val p = CubePoints.of(probs(0.8f, wg = 0.2f), money(), Board.INITIAL, x = 0.68)!!
        assertTrue(p.dead.take!! > 0.25)
        assertNotNull(p.live.tooGood)
        assertTrue(p.live.tooGood!! >= p.live.cash!!)
    }

    @Test
    fun matchTakePointAtTwoAwayTwoAway() {
        // 2-away 2-away without gammons: the dead-cube take point is the value after passing (1-away 2-away, Crawford).
        val ctx = CubeContext(5, listOf(3, 3), crawford = false, jacoby = false, cube = CubeState(), onRoll = Player.HUMAN)
        val p = CubePoints.of(probs(0.7f), ctx, Board.INITIAL)!!
        assertEquals(1 - KazarossMet.mwc(1, 2, false), p.dead.take!!, 0.002)
    }

    @Test
    fun cubeInformationHasBothPlayersAndTheTakePointIsOneMinusTheOthersCash() {
        val p = listOf(0.7f, 0.2f, 0.01f, 0.1f, 0.005f)
        val info = CubeInformation.of(p, money(), Board.INITIAL)!!
        val mine = CubePoints.of(p, money(), Board.INITIAL)!!
        // The roller's own set is the plain cube points.
        assertEquals(mine.dead.cash!!, info.roller.dead!!.cash!!, 1e-9)
        assertEquals(mine.live.double!!, info.roller.live!!.double!!, 1e-9)
        // XG: black's take point is 1 minus white's cash point, and the other way round.
        assertEquals(1 - info.opponent.dead!!.cash!!, info.roller.takeDead!!, 1e-9)
        assertEquals(1 - info.roller.live!!.cash!!, info.opponent.takeLive!!, 1e-9)
        // Ratios: gammons (backgammons included) and backgammons as a share of the wins, 0.2/0.7 and 0.01/0.7.
        assertEquals(0.2 / 0.7, info.roller.gammonRatio, 1e-6)
        assertEquals(0.01 / 0.7, info.roller.bgRatio, 1e-6)
        assertEquals(0.1 / 0.3, info.opponent.gammonRatio, 1e-6)
    }

    @Test
    fun cubeInformationIgnoresWhoOwnsTheCubeButNotTheCrawfordGame() {
        val p = listOf(0.7f, 0f, 0f, 0f, 0f)
        // The opponent holds the cube: XG still lists the roller's points as for a player who may double.
        val owned = CubeInformation.of(p, money(CubeState(2, Player.CPU)), Board.INITIAL)!!
        assertNotNull(owned.roller.dead)
        assertNotNull(owned.opponent.dead)
        // Crawford game: nobody can double, so no points; the ratios stay.
        val crawford = CubeContext(5, listOf(4, 2), crawford = true, jacoby = false, cube = CubeState(), onRoll = Player.HUMAN)
        val c = CubeInformation.of(p, crawford, Board.INITIAL)!!
        assertNull(c.roller.dead)
        assertNull(c.opponent.live)
        assertNull(c.roller.takeDead)
        assertNull(CubeInformation.of(p.take(3), money(), Board.INITIAL))
    }

    @Test
    fun noCubePointsWhenTheRollerCannotDouble() {
        assertNull(CubePoints.of(probs(0.7f), money(CubeState(2, Player.CPU)), Board.INITIAL))
        val crawford = CubeContext(5, listOf(4, 2), crawford = true, jacoby = false, cube = CubeState(), onRoll = Player.HUMAN)
        assertNull(CubePoints.of(probs(0.7f), crawford, Board.INITIAL))
    }

    // ---- race counts ---------------------------------------------------------------------------

    private fun side(vararg points: Pair<Int, Int>) = IntArray(25).also { a -> for ((p, n) in points) a[p - 1] = n }

    @Test
    fun noRaceCountsWithContact() {
        assertNull(RaceCounts.of(Board.INITIAL, Player.HUMAN))
    }

    @Test
    fun raceCounts() {
        // Me: 3 on the ace, 2 on the deuce, 4 on the three, 6 on the six = 55 pips. Opponent: 5 each on 4, 5, 6 = 75 pips.
        val board = Board.fromSides(side(1 to 3, 2 to 2, 3 to 4, 6 to 6), side(4 to 5, 5 to 5, 6 to 5))
        val keith = RaceCounts.keith(board, Player.HUMAN)
        // 55 + 2*2 (ace) + 1 (deuce) + 1 (three) + 1 (four empty) + 1 (five empty) = 63, plus a seventh = 72.
        assertEquals(72, keith.roller)
        assertEquals(75, keith.opponent)
        assertTrue(keith.double && keith.redouble)
        val thorp = RaceCounts.thorp(board, Player.HUMAN)
        // 55 + 2*15 + 3 (ace) - 4 (points held) = 84, plus 10% = 92; opponent 75 + 30 - 3 = 102.
        assertEquals(92, thorp.roller)
        assertEquals(102, thorp.opponent)
        assertTrue(thorp.double && !thorp.take)
    }

    @Test
    fun tricePointOfLastTake() {
        // Walter Trice's examples: at 76 pips the last take is 9 behind, at 56 it is 7.
        assertEquals(9, RaceCounts.triceLastTake(76))
        assertEquals(7, RaceCounts.triceLastTake(56))
    }

    // ---- text diagram --------------------------------------------------------------------------

    @Test
    fun textDiagramOfTheStart() {
        val t = TextDiagram.of(start)
        val lines = t.lines()
        assertEquals(" +13-14-15-16-17-18------19-20-21-22-23-24-+", lines[0])
        assertEquals(" | X           O    |   | O              X |", lines[1])
        assertEquals(" | O           X    |   | X              O |", lines[11])
        assertTrue(t, "X: 167 pips    O: 167 pips" in t)
        assertTrue(t, "Money game · Cube 1" in t)
        assertTrue(t, t.endsWith(PositionIds.toXgid(PositionIds.parse(start))))
    }

    // ---- luck-adjusted result ------------------------------------------------------------------

    private fun over(rolls: List<RollRecord>, result: GameResult) = GameState(phase = Phase.OVER, rolls = rolls, result = result)

    @Test
    fun luckAdjustedMoneyGame() {
        val rolls = listOf(
            RollRecord(Player.HUMAN, Dice(3, 1), luck = 0.5f, opening = true, cube = 1),
            RollRecord(Player.CPU, Dice(6, 6), luck = 0.25f, cube = 2),
        )
        // Won 2 points; my luck 0.5 at cube 1, the opponent's 0.25 at cube 2: 2 - (0.5 - 0.5) = 2.
        val g = over(rolls, GameResult(Player.HUMAN, WinType.SINGLE, 2))
        assertEquals(2.0, Summaries.luckAdjusted(g, 0)!!, 1e-6)
        // A roll without luck: not known.
        assertNull(Summaries.luckAdjusted(over(listOf(RollRecord(Player.HUMAN, Dice(3, 1))), g.result!!), 0))
    }

    @Test
    fun luckAdjustedWithoutTheCubeInTheRolls() {
        // Games saved before the cube was kept with the roll: it comes from the checker play made with that roll.
        fun play(player: Int, dice: Dice, cube: CubeState) =
            DecisionRecord(player, DecisionKind.CHECKER, Board.INITIAL, cube, listOf(0, 0), false, dice = dice, move = Move(emptyList()))
        val result = GameResult(Player.HUMAN, WinType.SINGLE, 2)
        val old = over(
            listOf(RollRecord(Player.HUMAN, Dice(3, 1), luck = 0.5f, opening = true), RollRecord(Player.CPU, Dice(6, 6), luck = 0.25f), RollRecord(Player.HUMAN, Dice(5, 2), luck = 0.1f)),
            result,
        ).copy(decisions = listOf(play(Player.HUMAN, Dice(3, 1), CubeState()), play(Player.CPU, Dice(6, 6), CubeState(2, Player.CPU))))
        // The last roll has no play: the cube before it.
        assertEquals(listOf(1, 2, 2), old.rollCubes())
        assertEquals(2.0 - (0.5 - 0.5 + 0.2), Summaries.luckAdjusted(old, 0)!!, 1e-6)
    }

    // ---- automatic doubles ---------------------------------------------------------------------

    private fun controller(vararg dice: Int): MatchController {
        val engine = Proxy.newProxyInstance(AnalysisEngine::class.java.classLoader, arrayOf(AnalysisEngine::class.java)) { _, m, _ ->
            error("The engine is not needed: ${m.name}")
        } as AnalysisEngine
        val queue = ArrayDeque(dice.toList())
        return MatchController(engine, DiceSource { queue.removeFirst() }, AnalysisSettings(luck = false))
    }

    private fun session(limit: Int, jacoby: Boolean = true) =
        MatchState(rules = MatchRules(length = 0, jacoby = jacoby, autoDoubles = limit), cpuLevel = CpuLevel.MAXIMUM)

    @Test
    fun tiedOpeningRollsDoubleUpToTheLimit() {
        val off = controller(4, 4, 2, 2, 3, 1).openingRoll(session(0))
        assertEquals(1, off.game.cube.value)
        val one = controller(4, 4, 2, 2, 3, 1).openingRoll(session(1))
        assertEquals(CubeState(2), one.game.cube)
        assertEquals(listOf(4), one.game.autoTies)
        val all = controller(4, 4, 2, 2, 3, 1).openingRoll(session(MatchRules.AUTO_DOUBLES_NO_LIMIT))
        assertEquals(CubeState(4), all.game.cube)
        assertEquals(4, all.game.rolls.last().cube)
    }

    @Test
    fun automaticDoubleKeepsTheJacobyRule() {
        val gammon = Board.fromSides(IntArray(25), side(12 to 15))
        val rules = MatchRules(length = 0, jacoby = true, autoDoubles = 1)
        // The cube in the middle at 2: a gammon still counts as a single game, at 2 points.
        assertEquals(GameResult(Player.HUMAN, WinType.SINGLE, 2), Scoring.result(gammon, Player.HUMAN, CubeState(2), rules))
        assertEquals(GameResult(Player.HUMAN, WinType.GAMMON, 4), Scoring.result(gammon, Player.HUMAN, CubeState(2, Player.CPU), rules))
    }
}
