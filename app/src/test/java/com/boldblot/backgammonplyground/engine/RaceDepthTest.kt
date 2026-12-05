package com.boldblot.backgammonplyground.engine

import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.CubeContext
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.MoveFilter
import com.boldblot.backgammonplyground.core.PositionIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Pure races (0.10.1): checker plays without played-out games, and no deeper than the race setting. */
class RaceDepthTest {
    private val fast4 = Depth(4, MoveFilter.FAST).code

    @Test
    fun raceDepthCodes() {
        assertEquals(fast4, Depth.inRace(GameSearch.T48.code, 4, cube = false))
        assertEquals(fast4, Depth.inRace(GameSearch.T288G2.code, 4, cube = false))
        assertEquals(Depth(2, MoveFilter.FAST).code, Depth.inRace(GameSearch.T48.code, 2, cube = false))
        assertEquals(Depth(1).code, Depth.inRace(GameSearch.T48.code, 1, cube = false))
        assertEquals(Depth(3, MoveFilter.FAST).code, Depth.inRace(fast4, 3, cube = false))
        assertEquals(Depth(3, MoveFilter.WIDE).code, Depth.inRace(Depth(3, MoveFilter.WIDE).code, 4, cube = false))
        // Cube decisions keep their search at 3-ply and 4-ply (3 is the default since 0.10.3), and are capped below.
        assertEquals(3, Depth.RACE_DEFAULT)
        assertEquals(GameSearch.TC48.code, Depth.inRace(GameSearch.TC48.code, 4, cube = true))
        assertEquals(GameSearch.TC48.code, Depth.inRace(GameSearch.TC48.code, 3, cube = true))
        assertEquals(Depth(2, MoveFilter.WIDE).code, Depth.inRace(GameSearch.TC48.code, 2, cube = true))
        assertEquals(Depth(1).code, Depth.inRace(Depth(3, MoveFilter.FAST).code, 1, cube = true))
    }

    /** A close race from the late-game test (T-Roller 48 played games here: 16 s on the PC, 4-ply 1 s): now 4-ply, or the setting. */
    @Test
    fun raceRanksWithoutGames() {
        val e = TestEngine.engine
        assumeTrue(e != null)
        e!!
        val s = PositionIds.parseXgid("XGID=--AABCFB----------adecb---:0:0:1:31:16:24:1:25:10")
        val c = CubeContext(s.matchLength, s.score, s.crawford, s.jacoby, s.cube, s.onRoll)
        assertTrue(s.board.isRace())
        try {
            e.raceDepth = 4   // a game's search (EngineService sets it per call; 0 elsewhere)
            val r = e.rankMoves(s.board, c, 3, 1, GameSearch.T48.code, null)
            assertTrue(r.candidates.size > 1)
            assertTrue("no games: ${r.candidates.map { it.plies }}", r.candidates.all { it.plies <= fast4 && Depth.of(it.plies).search == null })
            assertEquals(fast4, r.candidates.first().plies)
            e.raceDepth = Depth.RACE_DEFAULT
            val three = e.rankMoves(s.board, c, 3, 1, GameSearch.T48.code, null)
            assertEquals(Depth(3, MoveFilter.FAST).code, three.candidates.first().plies)
            e.raceDepth = 2
            val two = e.rankMoves(s.board, c, 3, 1, GameSearch.T48.code, null)
            assertTrue("2-ply at most: ${two.candidates.map { it.plies }}", two.candidates.all { Depth.of(it.plies).plies <= 2 })
            // The computer's own play follows the same setting (Maximum would search 4-ply).
            e.raceDepth = 1
            val one = e.rankMoves(s.board, c, 3, 1, Depth(1).code, null)
            assertEquals(one.candidates.first().move, e.chooseMove(s.board, c, 3, 1, CpuLevel.MAXIMUM))
        } finally {
            e.raceDepth = 0
        }
    }

    /**
     * Race plays from a 5-point match (2026-12-05) that took 15-23 s each at 4-ply in the phone's background analysis: 3-ply
     * (the default since 0.10.3) picks the same plays, several times faster.
     */
    @Test
    fun threePlyPicksAsFourPlyInRaces() {
        val e = TestEngine.compact
        assumeTrue(e != null)
        e!!
        for (x in listOf(
            "---BBACGa---a-b--b-cb-bb--:0:0:1:51:0:2:0:5:10",
            "--ABBADEa---a-b--b-ba-bd--:0:0:1:21:0:2:0:5:10",
            "--ABBBECa---a-a--b-ca-bca-:0:0:1:42:0:2:0:5:10",
            "--B-AAD--B---AA---Cdafbb--:1:1:1:64:0:0:0:5:10",
        )) {
            val s = PositionIds.parseXgid(x)
            val c = CubeContext(s.matchLength, s.score, s.crawford, s.jacoby, s.cube, s.onRoll)
            assertTrue(x, s.board.isRace())
            val four = e.rankMoves(s.board, c, s.dice!!.d1, s.dice!!.d2, Depth(4, MoveFilter.FAST).code, null)
            val three = e.rankMoves(s.board, c, s.dice!!.d1, s.dice!!.d2, Depth(3, MoveFilter.FAST).code, null)
            assertEquals(x, four.candidates.first().move, three.candidates.first().move)
        }
    }
}
