package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.data.AppJson
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Illegal plays in imported match files, and the luck an imported match is given. */
class IllegalPlayTest {

    /** A 3-point match of one game: Alice (left column) has [rows] after the header. */
    private fun mat(vararg rows: String, tags: String = "") = buildString {
        appendLine(tags)
        appendLine(" 3 point match")
        appendLine()
        appendLine(" Game 1")
        appendLine(" Alice : 0                      Bob : 0")
        rows.forEachIndexed { i, r -> appendLine(String.format("%3d) %s", i + 1, r)) }
        appendLine(" ".repeat(34) + "Wins 1 point")
    }

    /** Bob hits Alice's checker on the 24 point; Alice then plays [second] from the bar. */
    private fun hit(second: String, vararg more: String) =
        arrayOf("52: 24/22 13/8".padEnd(27) + " 54: 6/1* 13/9", second.padEnd(27) + " 31: 24/21 24/23", *more)

    private val testCase = mat(*hit("42: Bar/20 22/20", "61: 13/7 8/7".padEnd(27) + "  Doubles => 2", " Drops"))

    private fun import(text: String, you: Int = 0) = MatImport.replay(MatImport.parse(text), you)

    private fun checkers(g: GameState) = g.decisions.filter { it.kind == DecisionKind.CHECKER }

    @Test
    fun anIllegalPlayIsImportedAndFlagged() {
        val g = import(testCase).games.single().state
        val plays = checkers(g)
        // The turns after it replay.
        assertEquals(5, plays.size)
        val bad = plays[2]
        assertNull(bad.move)
        assertEquals(listOf(LooseStep(BAR, 19), LooseStep(21, 19)), bad.illegal!!.steps)
        assertEquals(2, bad.illegal!!.after.count(Player.HUMAN, 19))
        assertEquals(0, bad.illegal!!.after.bar(Player.HUMAN))
        assertEquals(bad.illegal!!.after, plays[3].board)
        assertTrue(plays.filter { it !== bad }.all { it.illegal == null && it.move != null })
    }

    @Test
    fun allCheckersOnTheLandingPointGoToTheBar() {
        val g = import(mat("43: 24/19 13/9".padEnd(27) + " 31: 8/5 8/7", " Doubles => 2".padEnd(27) + "  Drops")).games.single().state
        val after = checkers(g).first().illegal!!.after
        assertEquals(5, after.bar(Player.CPU))
        assertEquals(0, after.count(Player.CPU, 23 - 18))
        assertEquals(1, after.count(Player.HUMAN, 18))
    }

    @Test
    fun stepsWrittenWhenNothingWasLegalAreKept() {
        val g = import(mat(*hit("66: Bar/19 13/7", " Doubles => 2".padEnd(27) + "  Drops"))).games.single().state
        val bad = checkers(g)[2]
        assertNotNull(bad.illegal)
        assertEquals(1, bad.illegal!!.after.count(Player.HUMAN, 18))
    }

    @Test
    fun exportedAgainItReadsBackTheSame() {
        val m = import(testCase)
        val g = m.games.single().state
        val text = MatExport.write(MatExport.Info(m.rules, m.names, 0), listOf(MatExport.Game(1, listOf(0, 0), g)))
        assertTrue(text, text.contains("42: 25/20 22/20"))
        // PlyGround's files have the human in the right column.
        val back = import(text, you = 1).games.single().state
        assertEquals(g.board, back.board)
        assertEquals(checkers(g).map { it.illegal }, checkers(back).map { it.illegal })
    }

    @Test
    fun onlyIllegalPlaysWriteTheNewField() {
        val g = import(testCase).games.single().state
        val plays = checkers(g)
        assertFalse(AppJson.encodeToString(plays[0]).contains("illegal"))
        assertTrue(AppJson.encodeToString(plays[2]).contains("illegal"))
        assertEquals(g, AppJson.decodeFromString<GameState>(AppJson.encodeToString(g)))
    }

    /** XG's cells of [board]: the mover's points positive, the opponent's negative, the bars at 25 and 0. */
    private fun cells(board: Board, mover: Int) = IntArray(26).also { c ->
        val other = Player.other(mover)
        for (i in 0..23) {
            c[i + 1] += board.count(mover, i)
            c[24 - i] -= board.count(other, i)
        }
        c[25] = board.bar(mover)
        c[0] = -board.bar(other)
    }

    @Test
    fun xgsIllegalCandidateIsLeftOutAndTheTurnNotScored() {
        val parsed = MatImport.parse(testCase)
        val plain = MatImport.replay(parsed, 0)
        val bad = checkers(plain.games.single().state)[2]
        val legal = MoveGenerator.legalMoves(bad.board, bad.player, 4, 2).first()
        fun play(after: Board) = XgImport.Play(cells(after, bad.player), 2, FloatArray(7) { 0.1f })
        val move = XgImport.MoveRec(1, intArrayOf(4, 2), emptyList(), true, listOf(play(bad.illegal!!.after), play(bad.board.applyMove(bad.player, legal))))
        // XG's records of the two turns before it have no analysis.
        fun skip(actif: Int, a: Int, b: Int) = XgImport.Turn(null, XgImport.MoveRec(actif, intArrayOf(a, b), emptyList(), false, emptyList()))
        // XG marks the left column 1 and the right one -1.
        val alice = 1
        val bob = -1
        val turns = listOf(skip(alice, 5, 2), skip(bob, 5, 4), XgImport.Turn(null, XgImport.MoveRec(alice, move.dice, emptyList(), true, move.plays)))
        val d = checkers(XgImport.withAnalysis(plain, XgImport.Parsed(parsed, mapOf(1 to turns)), 0).games.single().state)[2]
        assertEquals(listOf(legal), d.checker!!.candidates.map { it.move })
        assertEquals(-1, d.checker!!.playedIndex)
        assertNull(d.error)
        assertFalse(d.counted)
        assertFalse(d.pending)
    }

    @Test
    fun namesComeFromTheScoreLine() {
        val swapped = mat(*hit("42: 25/23 13/9"), tags = "; [Player 1 \"Bob\"]\n; [Player 2 \"Alice\"]")
        assertEquals(listOf("Alice", "Bob"), MatImport.parse(swapped).names)
    }

    @Test
    fun anImportedGameGetsItsLuckAdjustedResult() {
        val engine = java.lang.reflect.Proxy.newProxyInstance(
            AnalysisEngine::class.java.classLoader, arrayOf(AnalysisEngine::class.java),
        ) { _, method, _ -> if (method.name == "luck") 0.25f else error(method.name) } as AnalysisEngine
        val g = import(testCase).games.single().state
        assertTrue(LuckFill.missing(g))
        assertNull(Summaries.of(g, 3).luckAdjusted)
        val filled = LuckFill.fill(engine, g, 3, jacoby = false)
        assertTrue(filled.rolls.all { it.luck == 0.25f })
        assertTrue(checkers(filled).all { it.luck == 0.25f })
        assertNotNull(Summaries.of(filled, 3).luckAdjusted)
        // A copy from before the fill does not take the luck away.
        assertEquals(filled, LuckFill.keep(g, filled))
    }

    @Test
    fun theRollOfAResignedTurnGetsLuckToo() {
        val g = import(mat("31: 8/5 6/5".padEnd(27) + " 54: 24/15", "62:")).games.single().state
        val engine = java.lang.reflect.Proxy.newProxyInstance(
            AnalysisEngine::class.java.classLoader, arrayOf(AnalysisEngine::class.java),
        ) { _, _, _ -> -0.5f } as AnalysisEngine
        assertEquals(3, g.rolls.size)
        assertFalse(LuckFill.missing(LuckFill.fill(engine, g, 3, jacoby = false)))
    }
}
