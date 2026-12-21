package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.Candidate
import com.boldblot.backgammonplyground.core.CheckerAnalysis
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.GameSearch
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MoveFilter
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.Step
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The shared picture: the network named in its footer, and the decision made marked at its error level. */
class PositionShareTest {

    @Test
    fun `the footer names PureTD's network either way`() {
        assertEquals("PureTD 5L 3-ply, pruned", PositionShare.netLabel("PureTD 3-ply, pruned"))
        assertEquals("PureTD 5L 3/36/7", PositionShare.netLabel("PureTD 3/36/7"))
        assertEquals("PureTD 4L 3/36/7", PositionShare.netLabel("PureTD 4L 3/36/7"))
        assertEquals("Open Sage 3-ply", PositionShare.netLabel("Open Sage 3-ply"))
        assertEquals("eXtreme Gammon XG Roller++", PositionShare.netLabel("eXtreme Gammon XG Roller++"))
    }

    @Test
    fun `the footer and its credit keep working with prefilter in the label`() {
        assertEquals("PureTD 5L 4-ply, fast, prefilter", PositionShare.netLabel("PureTD 4-ply, fast, prefilter"))
        assertEquals("PureTD 4L 4-ply, fast, prefilter", PositionShare.netLabel("PureTD 4L 4-ply, fast, prefilter"))
        assertEquals("Search by Bold Blot", PositionShare.creditLine("PureTD 4L 4-ply, fast, prefilter"))
        assertEquals("Search by Bold Blot", PositionShare.creditLine("PureTD 5L 3-ply, pruned, prefilter"))
        assertEquals("Search and roller by Bold Blot", PositionShare.creditLine("PureTD 5L T-Roller 48, prefilter"))
        assertEquals("Search and roller by Bold Blot", PositionShare.creditLine("PureTD 5L T-Roller 48, fast (approximate), prefilter (obsolete)"))
        assertNull(PositionShare.creditLine("PureTD 5L 1-ply"))
    }

    @Test
    fun `the footer label is drawn at full size when it fits and smaller when it would meet the site`() {
        // 1000 wide, the site 100 and a gap of 20 leave 880 for the label.
        assertEquals(1f, PositionShare.footerLabelScale(500f, 100f, 1000f, 20f), 0f)
        assertEquals(1f, PositionShare.footerLabelScale(880f, 100f, 1000f, 20f), 0f)
        assertEquals(0.5f, PositionShare.footerLabelScale(1760f, 100f, 1000f, 20f), 1e-6f)
        // Scaled, the label ends exactly one gap before the site.
        val w = 1234f
        assertEquals(880f, w * PositionShare.footerLabelScale(w * 2, 100f, 1000f, 20f) * 2, 0.01f)
        assertEquals(1f, PositionShare.footerLabelScale(0f, 100f, 1000f, 20f), 0f)
    }

    private val eval = CubeEval(
        0.80f, 1.20f, 1.00f, 1.00f, shouldDouble = true, shouldTake = false, optional = false, cubeAvailable = true, probs = emptyList(),
    )

    private fun lines(kind: DecisionKind?, answer: DecisionKind? = null, response: Boolean = false) = PositionShare.analysisLines(
        Board.INITIAL, Player.HUMAN, null, eval, response = response, beavers = false,
        playedIndex = null, playedKind = kind, factor = 1f, playedAnswer = answer,
    )

    @Test
    fun `a whole cube decision marks the answer chosen at the whole decision's level`() {
        // Double, take where it is a pass: the take row, an error of 0.20 (a blunder).
        val dt = lines(DecisionKind.DOUBLE, DecisionKind.TAKE)
        assertEquals(listOf(false, true, false), dt.map { it.played })
        assertEquals(Severity.BLUNDER, dt[1].severity)
        // Double, pass: right.
        val dp = lines(DecisionKind.DOUBLE, DecisionKind.PASS)
        assertEquals(listOf(false, false, true), dp.map { it.played })
        assertEquals(Severity.NONE, dp[2].severity)
        // A double without an answer goes on the row of the best answer, as in a review.
        assertEquals(listOf(false, false, true), lines(DecisionKind.DOUBLE).map { it.played })
        // No double: the doubler's error.
        assertEquals(Severity.BLUNDER, lines(DecisionKind.NO_DOUBLE)[0].severity)
        // With the double offered: XG's doubler rows, the answer's row at the taker's error, the gain beside it.
        val take = lines(DecisionKind.TAKE, response = true)
        assertEquals(listOf("No double", "Double, take", "Double, pass"), take.map { it.text })
        assertEquals(listOf(false, true, false), take.map { it.played })
        assertEquals(Severity.BLUNDER, take[1].severity)
        assertTrue(take.all { it.plies == null })
        assertEquals(Severity.NONE, lines(DecisionKind.PASS, response = true)[2].severity)
    }

    @Test
    fun `every row is set against the best action, the gain of a wrong answer positive`() {
        // Pass case (D/T 1.20 beats D/P 1.00): No double -0.20, Double, take +0.20 (as XG's +0.160 on Redouble/Take).
        val pass = lines(null)
        assertEquals(listOf(-0.20f, 0.20f, 0f), pass.map { Math.round(it.diff * 100) / 100f })
        // Take case (GNU BG: ND +0.755, D/T +0.833, D/P +1.000): -0.078, 0, +0.167 on Double, pass.
        val takeEval = CubeEval(
            0.755f, 0.833f, 1.00f, 0.833f, shouldDouble = true, shouldTake = true, optional = false, cubeAvailable = true, probs = emptyList(),
        )
        val take = PositionShare.analysisLines(
            Board.INITIAL, Player.HUMAN, null, takeEval, response = false, beavers = false,
            playedIndex = null, playedKind = null, factor = 1f,
        )
        assertEquals(listOf(-0.078f, 0f, 0.167f), take.map { Math.round(it.diff * 1000) / 1000f })
    }

    @Test
    fun `checker lines carry per-candidate plies without separator notes`() {
        val probs = listOf(0.60f, 0.15f, 0.01f, 0.10f, 0.01f)
        val t48 = Depth(4, MoveFilter.WIDE, GameSearch.T48).code
        val ply2 = Depth(2, MoveFilter.WIDE).code
        val checker = CheckerAnalysis(
            candidates = listOf(
                Candidate(Move(listOf(Step(23, 20))), 0.30f, probs, plies = t48),
                Candidate(Move(listOf(Step(12, 7))), 0.20f, probs, plies = ply2),
            ),
            playedIndex = 1,
            playedEquity = 0.20f,
            bestEquity = 0.30f,
            worstEquity = 0.20f,
            legalMoves = 2,
            plies = t48,
        )
        val out = PositionShare.analysisLines(
            Board.INITIAL, Player.HUMAN, checker, null, response = false, beavers = false,
            playedIndex = 1, playedKind = null, factor = 1f,
        )
        assertEquals(2, out.size)
        assertEquals(listOf(t48, ply2), out.map { it.plies })
        assertTrue(out.none { it.note })
        assertNull(lines(DecisionKind.NO_DOUBLE).first().plies)
    }

    @Test
    fun `withSoftware copies hardware values and recycles temporaries`() {
        val events = mutableListOf<String>()
        val res = PositionShare.withSoftware(
            value = "hw",
            isHardware = { true },
            copy = { events += "copy:$it"; "sw-copy" },
            recycle = { events += "recycle:$it" },
            draw = { events += "draw:$it"; 42 },
        )
        assertEquals(42, res)
        assertEquals(listOf("copy:hw", "draw:sw-copy", "recycle:sw-copy"), events)
    }

    @Test
    fun `withSoftware leaves software values untouched`() {
        val events = mutableListOf<String>()
        val res = PositionShare.withSoftware(
            value = "sw",
            isHardware = { false },
            copy = { events += "copy:$it"; "unexpected" },
            recycle = { events += "recycle:$it" },
            draw = { events += "draw:$it"; "ok" },
        )
        assertEquals("ok", res)
        assertEquals(listOf("draw:sw"), events)
    }

    @Test
    fun `withSoftware recycles temporary copy even when drawing throws`() {
        val recycled = mutableListOf<String>()
        val failure = runCatching {
            PositionShare.withSoftware(
                value = "hw",
                isHardware = { true },
                copy = { "sw-copy" },
                recycle = { recycled += it },
                draw = { throw IllegalStateException("boom") },
            )
        }.exceptionOrNull()
        assertTrue(failure is IllegalStateException)
        assertEquals(listOf("sw-copy"), recycled)
    }

    @Test
    fun `withSoftware does not recycle when copy returns the original instance`() {
        val same = "buf"
        var recycled = false
        PositionShare.withSoftware(
            value = same,
            isHardware = { true },
            copy = { same },
            recycle = { recycled = true },
            draw = { it },
        )
        assertEquals(false, recycled)
    }
}
