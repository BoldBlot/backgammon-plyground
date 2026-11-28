package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.core.AnalysisSettings
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.Dice
import com.boldblot.backgammonplyground.core.DiceSource
import com.boldblot.backgammonplyground.core.MatchController
import com.boldblot.backgammonplyground.core.MoveFilter
import com.boldblot.backgammonplyground.core.PositionIds
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** A play valued alone (Deep dive, a play added later) gets the value and depth the full ranking gives it. */
class ValuePlayTest {
    private val s = PositionIds.parseXgid("a--BBdB-B---AB-AcbAcBb----:0:0:1:64:2:2:0:11:10")
    private val ctx = CubeContext(s.matchLength, s.score, s.crawford, s.jacoby, s.cube, s.onRoll)

    @Test
    fun `a play valued alone matches the ranking`() {
        val e = TestEngine.engine
        assumeTrue(e != null)
        e!!
        val dice = s.dice!!
        val worst = e.rankMoves(s.board, ctx, dice.d1, dice.d2, Depth(1).code, null).candidates.last().move
        for (depth in listOf(Depth(2).code, Depth(3, MoveFilter.NARROW).code, Depth(3, MoveFilter.FAST).code)) {
            val a = MatchController(e, DiceSource.secure(), AnalysisSettings(plies = depth, cubePlies = depth))
                .analyzeChecker(s.board, ctx, Dice(dice.d1, dice.d2), worst, depth)
            val ranked = a.candidates[a.playedIndex]
            val alone = e.valuePlay(s.board, ctx, worst, a.candidates[0].plies)!!
            assertEquals("equity at $depth", ranked.equity, alone.equity, 1e-5f)
            assertEquals("depth at $depth", ranked.plies, alone.plies)
        }
    }
}
