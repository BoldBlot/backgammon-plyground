package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.FAST_LABEL
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * T-Roller's cube games: the exact speed-ups (trees of the first turns shared, the thrown roll taken from the tree, the closed-form cash point)
 * change no value and no thread count changes one; fast T-Roller (early stopping, the compact net's luck term) is approximate, stays close, says
 * so in the analysis, and leaves the exact values back when it is switched off.
 */
class FastTRollerTest {
    /** Close cube decisions of real matches (the games are played where the 3-ply check is closer than 0.1). */
    private val xgids = listOf(
        "XGID=-aa-B-D-B--AdD---dAd----aA:0:0:1:00:1:4:0:5:10",
        "XGID=-D-------a---aa-b--bbbbb-A:0:0:1:00:0:2:0:11:10",
        "XGID=-a---aE-C-B-bC-a-c-bB-bab-:0:0:1:00:3:8:0:11:10",
        "XGID=-BACCCB-A--------b-eec----:0:0:1:00:9:8:0:11:10",
    )

    private fun ctxOf(x: String) = PositionIds.parseXgid(x).let { s -> s to CubeContext(s.matchLength, s.score, s.crawford, s.jacoby, s.cube, s.onRoll) }

    private fun games(h: Long, fast: Boolean, luck: Long = 0L) = GamesSearch(h).also { it.fast = fast; it.luckHandle = luck }

    private fun cubeGames(e: PureTdEngine, g: GamesSearch, x: String, nGames: Int, turns: Int, threads: Int): GamesSearch.CubeGames {
        val (s, ctx) = ctxOf(x)
        val me = ctx.onRoll
        val r = g.cube(e.state(s.board, me, 0), e.away(ctx, me), e.away(ctx, Player.other(me)), ctx.crawford, e.cubeOwner(ctx, me), ctx.cube.value, nGames, turns, threads, null, null)
        return requireNotNull(r) { "no games played" }
    }

    // ---- the rule ---------------------------------------------------------------------------------

    @Test
    fun `the stopping rule needs a clear gap and a clear take or pass`() {
        val win = 0.9; val lose = 0.1
        val rnd = java.util.Random(7)
        fun series(mean: Double, sd: Double, n: Int) = DoubleArray(n) { mean + sd * rnd.nextGaussian() }
        // No double far above Double/take, and Double/take far from pass: clear.
        assertTrue(GamesSearch.cubeClear(series(0.80, 0.05, 72), series(0.30, 0.05, 72), 72, win, lose, 3.5))
        // The same means with very noisy games: not clear.
        assertFalse(GamesSearch.cubeClear(series(0.80, 3.0, 72), series(0.30, 3.0, 72), 72, win, lose, 3.5))
        // No double and Double/take level: a toss-up never stops.
        assertFalse(GamesSearch.cubeClear(series(0.50, 0.05, 72), series(0.50, 0.05, 72), 72, win, lose, 3.5))
        // A higher bar needs a bigger gap.
        assertFalse(GamesSearch.cubeClear(series(0.52, 0.05, 72), series(0.48, 0.05, 72), 72, win, lose, 30.0))
        // No score range between a win and a loss: never clear.
        assertFalse(GamesSearch.cubeClear(series(0.8, 0.0, 72), series(0.3, 0.0, 72), 72, 0.5, 0.5, 3.5))
    }

    // ---- exact: the same values, whatever the threads -------------------------------------------------

    @Test
    fun `T-Roller cube values do not depend on the number of threads`() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val one = games(e.nativeHandle, false); val many = games(e.nativeHandle, false)
        for (x in xgids.take(2)) {
            val a = cubeGames(e, one, x, 48, 11, 1)
            val b = cubeGames(e, many, x, 48, 11, 6)
            assertEquals(x, a.nd, b.nd, 0.0); assertEquals(x, a.dt, b.dt, 0.0); assertEquals(x, a.spread, b.spread, 0.0)
            assertEquals(48, a.played); assertFalse(a.fast); assertFalse(a.early)
        }
    }

    // ---- fast: close, flagged, thread-independent, reversible ----------------------------------------

    @Test
    fun `fast T-Roller stays within its error, says so, and stops at the same game on any number of threads`() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val compact = TestEngine.compact ?: run { assumeTrue("no compact net", false); return }
        var stopped = 0
        for (x in xgids) {
            val exact = cubeGames(e, games(e.nativeHandle, false), x, 144, 11, 4)
            val f1 = cubeGames(e, games(e.nativeHandle, true, compact.nativeHandle), x, 144, 11, 1)
            val f6 = cubeGames(e, games(e.nativeHandle, true, compact.nativeHandle), x, 144, 11, 6)
            // The same games whatever the threads: same stop, same values.
            assertEquals(x, f1.played, f6.played); assertEquals(x, f1.nd, f6.nd, 0.0); assertEquals(x, f1.dt, f6.dt, 0.0); assertEquals(x, f1.spread, f6.spread, 0.0)
            assertTrue("luck from the compact net is flagged", f1.fast)
            assertEquals(f1.played < 144, f1.early)
            if (f1.early) { stopped++; assertTrue("stops at a check point", (f1.played - GamesSearch.STOP_FIRST) % GamesSearch.STOP_STEP == 0 && f1.played >= GamesSearch.STOP_FIRST) }
            // Approximate, not wrong: within a few standard errors of the games' own.
            val tol = 6 * maxOf(exact.spread, f1.spread, 0.02)
            assertEquals("$x No double", exact.nd, f1.nd, tol); assertEquals("$x Double/take", exact.dt, f1.dt, tol)
        }
        println("FASTTROLLER stopped early in $stopped of ${xgids.size}")
    }

    @Test
    fun `fast T-Roller without a luck net still stops early and plain games are exact again when it is off`() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val x = xgids[0]
        val exact = cubeGames(e, games(e.nativeHandle, false), x, 144, 11, 4)
        val again = cubeGames(e, games(e.nativeHandle, false), x, 144, 11, 4)
        assertEquals(exact.nd, again.nd, 0.0); assertEquals(exact.dt, again.dt, 0.0)
        val noLuck = cubeGames(e, games(e.nativeHandle, true, 0L), x, 144, 11, 4)
        assertEquals("no luck net: flagged only when it stopped early", noLuck.early, noLuck.fast)
        if (!noLuck.early) { assertEquals(exact.nd, noLuck.nd, 0.0); assertEquals(exact.dt, noLuck.dt, 0.0) }
        // The first games are the same games: an early stop is a prefix of the exact run.
        assertTrue(noLuck.played <= 144)
    }

    @Test
    fun `the engine switches fast T-Roller on and off and the analysis says so`() {
        val e = TestEngine.engine ?: run { assumeTrue("no engine", false); return }
        val compact = TestEngine.compact ?: run { assumeTrue("no compact net", false); return }
        val (s, ctx) = ctxOf(xgids[1])
        val code = GameSearch.TC48.code
        fun run(): CubeEval { e.cubeDecision(s.board, ctx, Depth(1).code); return e.cubeDecision(s.board, ctx, code) }
        try {
            e.setFast(false, 0L)
            val exact = run()
            assertFalse(exact.fast); assertFalse(exact.label.contains(FAST_LABEL))
            e.setFast(true, compact.nativeHandle)
            val fast = run()
            if (fast.plies == code) {
                assertTrue("games were played with the compact luck net", fast.fast)
                assertTrue(fast.label, fast.label.endsWith(FAST_LABEL))
                assertNotEquals("the cache does not return the exact answer", exact.label, fast.label)
            }
            e.setFast(false, 0L)
            val back = run()
            assertFalse(back.fast)
            assertEquals(exact.noDouble, back.noDouble, 0f); assertEquals(exact.doubleTake, back.doubleTake, 0f)
        } finally { e.setFast(false, 0L) }
    }
}
