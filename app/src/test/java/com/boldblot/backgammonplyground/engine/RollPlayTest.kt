package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MoveGenerator
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.RollMap
import com.boldblot.backgammonplyground.core.Rolls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** One roll of the Temperature map with the real engine. */
class RollPlayTest {
    @Test
    fun `the map at 1-ply agrees with the luck of a roll, and every play is legal`() {
        val e = TestEngine.engine
        assumeTrue(e != null)
        e!!
        // Money and match play, after an opening 3-1 (8/5 6/5): the other side rolls.
        val open = PositionIds.parseXgid("XGID=-b----E-C---eE---c-e----B-:0:0:1:31:0:0:0:0:10")
        val mover = open.onRoll
        val after = open.board.applyMove(mover, e.rankMoves(open.board, CubeContext(0, listOf(0, 0), false, true, CubeState(), mover), 3, 1, 1, null).candidates.first().move)
        val roller = Player.other(mover)
        for (ctx in listOf(CubeContext(0, listOf(0, 0), false, true, CubeState(), roller), CubeContext(5, listOf(0, 3), false, false, CubeState(), roller))) {
            for (plies in 1..2) {
                val plays = Rolls.ALL.associateWith { e.rollPlay(after, ctx, it.d1, it.d2, plies)!! }
                for ((d, p) in plays) {
                    val legal = MoveGenerator.legalMoves(after, roller, d.d1, d.d2).map { after.applyMove(roller, it) }
                    if (p.move == Move.NONE) assertTrue("$d", legal.isEmpty()) else assertTrue("$d", after.applyMove(roller, p.move) in legal)
                }
                if (plies == 1) {
                    val map = RollMap(plays)
                    for (d in Rolls.ALL) assertEquals("$d", map.equity(d) - map.average, e.luck(after, ctx, d.d1, d.d2, firstRoll = false), 1e-4f)
                }
            }
        }
    }

    @Test
    fun `against a closed board every roll dances`() {
        val e = TestEngine.engine
        assumeTrue(e != null)
        e!!
        val s = PositionIds.parseXgid("XGID=aBBBBBB------------cccbb--:0:0:-1:00:0:0:0:0:10")
        val ctx = CubeContext(0, s.score, false, true, s.cube, s.onRoll)
        val board: Board = s.board
        val plays = Rolls.ALL.associateWith { e.rollPlay(board, ctx, it.d1, it.d2, 2)!! }
        assertTrue(plays.values.all { it.move == Move.NONE })
        val map = RollMap(plays)
        assertEquals(map.lowest, map.highest, 1e-5f)
    }
}
