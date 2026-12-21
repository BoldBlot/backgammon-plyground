package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.Dice
import com.boldblot.backgammonplyground.core.DiceSource
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.AnalysisSettings
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.MatchController
import com.boldblot.backgammonplyground.core.MoveFilter
import com.boldblot.backgammonplyground.core.PREFILTER_LABEL
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Fast search (the small network picks 8 plays of each roll for the full network, and T-Roller's games use it with the fused multiply-add):
 * finds the right play in a position where it matters, re-ranks when it is switched, leaves the games exact while it is off and close to
 * exact, repeatable and thread-independent while it is on.
 */
class SmallNetTest {
    private val small: String get() = File(requireNotNull(System.getProperty("bg.datadir")), "prob5_small.ptw").path

    /** 25-point match, 13-22, 6-4: 8/2 7/3 is the best play at 4-ply (fast). */
    private val xgid = "XGID=----CBBBB---cB-a-c-bbb-bB-:0:0:1:64:13:22:0:25:10"
    private val best = "--AACBBAA---cB-a-c-bbb-bB-"

    /** Close cube decisions of real matches (as in [FastTRollerTest]). */
    private val xgids = listOf(
        "XGID=-aa-B-D-B--AdD---dAd----aA:0:0:1:00:1:4:0:5:10",
        "XGID=-D-------a---aa-b--bbbbb-A:0:0:1:00:0:2:0:11:10",
        "XGID=-a---aE-C-B-bC-a-c-bB-bab-:0:0:1:00:3:8:0:11:10",
    )

    private fun ctxOf(x: String) = PositionIds.parseXgid(x).let { s -> s to CubeContext(s.matchLength, s.score, s.crawford, s.jacoby, s.cube, s.onRoll) }

    private fun rank(e: PureTdEngine) = ctxOf(xgid).let { (s, c) -> e.rankMoves(s.board, c, 6, 4, 44, null) }

    private fun <T> withSmallNet(e: PureTdEngine, block: () -> T): T {
        assertTrue("the small network did not load", e.setSmallNet(small))
        try { return block() } finally { e.setSmallNet(null) }
    }

    @Test
    fun theBestPlayIsFoundWithTheSmallNetOn() {
        val e = TestEngine.compact ?: run { assumeTrue("no compact net", false); return }
        withSmallNet(e) {
            val (s, _) = ctxOf(xgid)
            // The plays searched deepest come first: the best of those is the engine's choice.
            val top = rank(e).candidates.sortedWith(compareByDescending<com.boldblot.backgammonplyground.core.Candidate> { it.plies }.thenByDescending { it.equity }).first()
            val want = PositionIds.parseXgid("XGID=$best" + xgid.substring(xgid.indexOf(':'))).board
            assertEquals(want, s.board.applyMove(s.onRoll, top.move))
        }
    }

    @Test
    fun switchingTheSettingRanksAgain() {
        val e = TestEngine.compact ?: run { assumeTrue("no compact net", false); return }
        assertFalse(e.smallNet)
        val off = rank(e).candidates.map { it.equity }
        val on = withSmallNet(e) { assertTrue(e.smallNet); rank(e).candidates.map { it.equity } }
        assertNotEquals("ranked on the old results", off, on)
        // Off again: the same values as before, not the fast search's.
        assertFalse(e.smallNet)
        assertEquals(off, rank(e).candidates.map { it.equity })
    }

    // ---- T-Roller's games ------------------------------------------------------------------------------

    private fun cubeGames(g: GamesSearch, e: PureTdEngine, x: String, threads: Int): GamesSearch.CubeGames {
        val (s, ctx) = ctxOf(x)
        val me = ctx.onRoll
        return requireNotNull(g.cube(e.state(s.board, me, 0), e.away(ctx, me), e.away(ctx, Player.other(me)), ctx.crawford, e.cubeOwner(ctx, me), ctx.cube.value, 48, 11, threads, null, null))
    }

    private fun same(a: GamesSearch.CubeGames, b: GamesSearch.CubeGames, what: String) {
        assertEquals(what, a.nd, b.nd, 0.0); assertEquals(what, a.dt, b.dt, 0.0); assertEquals(what, a.spread, b.spread, 0.0)
    }

    @Test
    fun theGamesAreExactWithTheOptionOffAndCloseToExactWithItOn() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val g = GamesSearch(e.nativeHandle)
        val off = xgids.map { cubeGames(g, e, it, 4) }                  // workers made now, exact
        g.setSmallNet(small)
        val on = xgids.map { cubeGames(g, e, it, 4) }
        for ((i, x) in xgids.withIndex()) {
            assertEquals(x, off[i].nd, on[i].nd, 0.02); assertEquals(x, off[i].dt, on[i].dt, 0.02)
            // Repeatable, and the same on any number of threads.
            same(on[i], cubeGames(g, e, x, 4), x); same(on[i], cubeGames(g, e, x, 1), x); same(on[i], cubeGames(g, e, x, 8), x)
        }
        g.setSmallNet(null)                                             // off again: the same workers, exact again
        for ((i, x) in xgids.withIndex()) same(off[i], cubeGames(g, e, x, 4), x)
        // An engine that never had it gives the same values.
        val never = GamesSearch(e.nativeHandle)
        for ((i, x) in xgids.withIndex()) same(off[i], cubeGames(never, e, x, 1), x)
    }

    @Test
    fun theEngineSaysSoAndGoesBackToExactValues() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val (s, ctx) = ctxOf(xgids[1])
        val code = GameSearch.TC48.code
        fun run(): CubeEval { e.cubeDecision(s.board, ctx, Depth(1).code); return e.cubeDecision(s.board, ctx, code) }
        val exact = run()
        assertFalse(exact.prefilter)
        val on = withSmallNet(e) { run() }
        assertEquals("the games were played", code, on.plies)
        run {
            assertTrue("not marked although the games ran with the option on", on.prefilter)
            assertFalse("Fast T-Roller is another option", on.fast)
            assertTrue(on.label, on.label.endsWith(PREFILTER_LABEL))
            assertEquals(exact.noDouble, on.noDouble, 0.02f); assertEquals(exact.doubleTake, on.doubleTake, 0.02f)
        }
        val back = run()
        assertFalse(back.prefilter)
        assertFalse(back.fast)
        assertEquals(exact.noDouble, back.noDouble, 0f); assertEquals(exact.doubleTake, back.doubleTake, 0f); assertEquals(exact.doublePass, back.doublePass, 0f)
    }

    // ---- what the analyses say -----------------------------------------------------------------------------

    private fun checkerAt(e: PureTdEngine, code: Int) = ctxOf(xgid).let { (s, c) ->
        MatchController(e, DiceSource.secure(), AnalysisSettings(plies = code, cubePlies = code)).analyzeChecker(s.board, c, Dice(6, 4), null, code)
    }

    private fun cubeAt(e: PureTdEngine, x: String, code: Int) = ctxOf(x).let { (s, c) -> e.cubeDecision(s.board, c, code) }

    @Test
    fun aFastCheckerPlayIsMarkedPrefilterAndNotFast() {
        val e = TestEngine.compact ?: run { assumeTrue("no compact net", false); return }
        val off = checkerAt(e, Depth(4, MoveFilter.FAST).code)
        assertFalse(off.label, off.prefilter)
        withSmallNet(e) {
            val on = checkerAt(e, Depth(4, MoveFilter.FAST).code)
            assertTrue(on.prefilter)
            assertTrue(on.label, on.label.endsWith(PREFILTER_LABEL))
            assertTrue(on.label, on.label.startsWith("PureTD 4L 4-ply, fast"))
            // Only searches of 2 plies or more are prefiltered.
            assertFalse(checkerAt(e, Depth(1).code).prefilter)
        }
        assertFalse(checkerAt(e, Depth(4, MoveFilter.FAST).code).prefilter)
    }

    @Test
    fun aPlainCubeDecisionIsMarkedFrom2PliesOn() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val x = xgids[1]
        withSmallNet(e) {
            val on = cubeAt(e, x, Depth(3).code)
            assertTrue(on.label, on.prefilter && on.label.endsWith(PREFILTER_LABEL))
            assertFalse(on.fast)
            assertTrue(cubeAt(e, x, Depth(2).code).prefilter)
            assertFalse("1-ply is never marked", cubeAt(e, x, Depth(1).code).prefilter)
        }
        val off = cubeAt(e, x, Depth(3).code)
        assertFalse(off.prefilter); assertFalse(off.fast)
        assertFalse(off.label, off.label.contains("prefilter"))
    }

    @Test
    fun aTRollerCubeIsMarkedWhetherItsGamesWerePlayedOrItsCheckSettledIt() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val code = GameSearch.TC48.code
        withSmallNet(e) {
            // A close decision: the games are played.
            val played = cubeAt(e, xgids[1], code)
            assertEquals(code, played.plies)
            assertTrue(played.prefilter); assertFalse(played.fast)
            // A clear one (the opening position of a match): the 3-ply check settles it, no games.
            val (s, ctx) = ctxOf(clearXgid)
            val check = e.cubeDecision(s.board, ctx, Depth(3).code)
            assertTrue("not clear enough for the test", minOf(Math.abs(check.afterDouble - check.noDouble), Math.abs(check.doubleTake - check.doublePass)) > GameSearch.CUBE_CLEAR)
            val settled = cubeAt(e, clearXgid, code)
            assertEquals(code, settled.plies)
            assertTrue(settled.prefilter); assertFalse(settled.fast)
            assertTrue(settled.label, settled.label.endsWith(PREFILTER_LABEL))
        }
        assertFalse(cubeAt(e, xgids[1], code).prefilter)
        assertFalse(cubeAt(e, clearXgid, code).prefilter)
    }

    /** The opening position of a 7-point match (games are played in matches only): no double, by more than [GameSearch.CUBE_CLEAR]. */
    private val clearXgid = "XGID=-b----E-C---eE---c-e----B-:0:0:1:00:0:0:0:7:10"
}
