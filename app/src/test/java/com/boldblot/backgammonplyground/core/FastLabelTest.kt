package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.data.AppJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A cube decision made with fast T-Roller's approximations says so in its engine description, and an analysis of 2 plies or more made with
 * Fast search says ", prefilter" (after it); older analyses read as before.
 */
class FastLabelTest {
    private val probs = listOf(0.6f, 0.2f, 0.01f, 0.1f, 0.005f)
    private fun cube(fast: Boolean, obsolete: Boolean = false, prefilter: Boolean = false, level: String? = null) =
        CubeEval(0.5f, 0.6f, 1f, 0.6f, shouldDouble = true, shouldTake = true, optional = false, cubeAvailable = true, probs = probs,
            engine = "PureTD", plies = GameSearch.TC144.code, level = level, obsolete = obsolete, fast = fast, prefilter = prefilter)

    private fun checker(prefilter: Boolean, obsolete: Boolean = false, level: String? = null, engine: String? = "PureTD 4L") =
        CheckerAnalysis(emptyList(), -1, 0f, 0f, 0f, legalMoves = 0, plies = Depth(4, MoveFilter.FAST).code, engine = engine, level = level, obsolete = obsolete, prefilter = prefilter)

    private val moves = MoveGenerator.legalMoves(Board.INITIAL, Player.HUMAN, 3, 1)

    /** Four plays at 4-ply (code 44) with [prefilter] on the analysis, the rest at 1-ply. */
    private fun plays(prefilter: Boolean): CheckerAnalysis {
        val cands = moves.mapIndexed { i, m -> Candidate(m, 0.2f - 0.05f * i, emptyList(), if (i < 4) 44 else 10) }
        return CheckerAnalysis(cands, 0, cands[0].equity, cands[0].equity, cands.last().equity, moves.size, 44, engine = "PureTD 4L", prefilter = prefilter)
    }

    @Test fun `the label says fast, approximate`() {
        val plain = cube(false).label
        assertFalse(plain, plain.contains("fast"))
        assertEquals(plain + FAST_LABEL, cube(true).label)
        assertTrue(cube(true).label.endsWith(", fast (approximate)"))
        // Obsolete goes last, as before.
        assertEquals(plain + FAST_LABEL + OBSOLETE, cube(true, obsolete = true).label)
    }

    @Test fun `fast is stored only when set, so older analyses read unchanged`() {
        val json = AppJson.encodeToString(cube(false))
        assertFalse(json, json.contains("fast"))
        assertFalse(AppJson.decodeFromString<CubeEval>(json).fast)
        val back = AppJson.decodeFromString<CubeEval>(AppJson.encodeToString(cube(true)))
        assertTrue(back.fast)
        assertEquals(cube(true).label, back.label)
    }

    @Test fun `marking an analysis obsolete keeps its fast flag`() {
        assertTrue(cube(true).markedObsolete().fast)
    }

    @Test fun `the label says prefilter after fast and before obsolete`() {
        val plain = cube(false).label
        assertFalse(plain, plain.contains("prefilter"))
        assertEquals(plain + PREFILTER_LABEL, cube(false, prefilter = true).label)
        assertEquals(plain + FAST_LABEL + PREFILTER_LABEL, cube(true, prefilter = true).label)
        assertEquals(plain + FAST_LABEL + PREFILTER_LABEL + OBSOLETE, cube(true, obsolete = true, prefilter = true).label)
        val c = checker(false).label
        assertEquals("PureTD 4L 4-ply, fast", c)
        assertEquals("PureTD 4L 4-ply, fast, prefilter", checker(true).label)
        assertEquals("PureTD 4L 4-ply, fast, prefilter (obsolete)", checker(true, obsolete = true).label)
        assertEquals("Engine unknown, 4-ply, fast, prefilter", checker(true, engine = null).label)
    }

    @Test fun `prefilter is stored only when set, so older analyses read as false`() {
        val json = AppJson.encodeToString(cube(true))
        assertFalse(json, json.contains("prefilter"))
        assertFalse(AppJson.decodeFromString<CubeEval>(json).prefilter)
        val back = AppJson.decodeFromString<CubeEval>(AppJson.encodeToString(cube(false, prefilter = true)))
        assertTrue(back.prefilter)
        assertEquals(cube(false, prefilter = true).label, back.label)
        val cjson = AppJson.encodeToString(checker(false))
        assertFalse(cjson, cjson.contains("prefilter"))
        assertFalse(AppJson.decodeFromString<CheckerAnalysis>(cjson).prefilter)
        val cback = AppJson.decodeFromString<CheckerAnalysis>(AppJson.encodeToString(checker(true)))
        assertTrue(cback.prefilter)
        assertEquals(checker(true).label, cback.label)
    }

    @Test fun `an imported analysis never shows prefilter`() {
        assertEquals("PureTD XG Roller++", cube(false, prefilter = true, level = "XG Roller++").label)
        assertEquals("PureTD 4L 3-ply", checker(true, level = "3-ply").label)
        assertFalse(checker(true, level = "3-ply").label.contains("prefilter"))
    }

    @Test fun `marking an analysis obsolete keeps its prefilter flag`() {
        assertTrue(cube(false, prefilter = true).markedObsolete().prefilter)
        assertTrue(checker(true).markedObsolete().prefilter)
    }

    @Test fun `the shown label adds prefilter once, before obsolete`() {
        val c = checker(true)
        // A stored label without it: added.
        assertEquals("PureTD 4L 4-ply, fast, prefilter", PositionAnalysis(checker = c, label = "PureTD 4L 4-ply, fast").shownLabel)
        // Already there: not twice.
        assertEquals("PureTD 4L 4-ply, fast, prefilter", PositionAnalysis(checker = c, label = "PureTD 4L 4-ply, fast, prefilter").shownLabel)
        // With obsolete: before it, whether the stored label has it or not.
        val o = checker(true, obsolete = true)
        assertEquals("PureTD 4L 4-ply, fast, prefilter (obsolete)", PositionAnalysis(checker = o, label = "PureTD 4L 4-ply, fast").shownLabel)
        assertEquals("PureTD 4L 4-ply, fast, prefilter (obsolete)", PositionAnalysis(checker = o, label = "PureTD 4L 4-ply, fast (obsolete)").shownLabel)
        assertEquals("PureTD 4L 4-ply, fast, prefilter (obsolete)", PositionAnalysis(checker = o, label = "PureTD 4L 4-ply, fast, prefilter (obsolete)").shownLabel)
        // A cube decision, and an analysis made without it.
        assertEquals("PureTD T-Roller 144, prefilter", PositionAnalysis(cube = cube(false, prefilter = true), label = "PureTD T-Roller 144").shownLabel)
        assertEquals("PureTD 4L 4-ply, fast", PositionAnalysis(checker = checker(false), label = "PureTD 4L 4-ply, fast").shownLabel)
        // Its own label when the stored one is blank.
        assertEquals(c.label, PositionAnalysis(checker = c).shownLabel)
    }

    @Test fun `a play added to an analysis marks it when either used the prefilter`() {
        val late = moves.last()
        val extra = Candidate(late, 0.08f, emptyList(), 44)
        assertFalse(plays(false).withCandidate(Board.INITIAL, Player.HUMAN, extra).prefilter)
        assertTrue(plays(false).withCandidate(Board.INITIAL, Player.HUMAN, extra, prefilter = true).prefilter)
        assertTrue(plays(true).withCandidate(Board.INITIAL, Player.HUMAN, extra).prefilter)
        assertTrue(plays(true).withCandidate(Board.INITIAL, Player.HUMAN, extra, prefilter = true).prefilter)
    }
}
