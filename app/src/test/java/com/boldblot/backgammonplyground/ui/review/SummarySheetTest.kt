package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.core.GameAnalytics
import com.boldblot.backgammonplyground.core.GameResult
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PlayerDiceStats
import com.boldblot.backgammonplyground.core.PlayerSummaryStats
import com.boldblot.backgammonplyground.core.WinType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SummarySheetTest {

    private fun game(
        number: Int,
        scoreBefore: List<Int>,
        winner: Int,
        points: Int,
        youDecisions: Int = 10,
        youError: Double = 0.10,
        cpuDecisions: Int = 10,
        cpuError: Double = 0.20,
    ) = GameAnalytics(
        gameNumber = number,
        scoreBefore = scoreBefore,
        result = GameResult(winner, if (points > 1) WinType.GAMMON else WinType.SINGLE, points),
        finalCube = 1,
        crawford = false,
        playerStats = listOf(
            PlayerSummaryStats(checkerDecisions = youDecisions, checkerError = youError),
            PlayerSummaryStats(checkerDecisions = cpuDecisions, checkerError = cpuError),
        ),
        dice = listOf(PlayerDiceStats(), PlayerDiceStats()),
        totalDice = PlayerDiceStats(),
        halfMoves = emptyList(),
        luckRolls = emptyList(),
        luckAdjusted = null,
        hasRecords = true,
    )

    @Test
    fun `bottom bar shows all actions when they fit`() {
        // Delete (70) + Quiz (130) + Review (80) + Done (90) + 3 gaps (12) = 382 <= 400.
        val res = decideBottomBarOverflow(
            availableWidth = 400,
            spacing = 4,
            overflowButtonWidth = 48,
            deleteWidth = 70,
            quizWidth = 130,
            reviewMarkedWidth = null,
            fixedWidths = listOf(80, 90),
        )
        assertFalse(res.hasOverflow)
        assertFalse(res.deleteInOverflow)
        assertFalse(res.quizInOverflow)
        assertFalse(res.reviewMarkedInOverflow)
    }

    @Test
    fun `bottom bar moves Delete to overflow first, keeping Quiz in the row`() {
        // Total with Delete = 382 > 370.
        // Without Delete, with overflow (48): 48 + 130 + 80 + 90 + 12 = 360 <= 370.
        val res = decideBottomBarOverflow(
            availableWidth = 370,
            spacing = 4,
            overflowButtonWidth = 48,
            deleteWidth = 70,
            quizWidth = 130,
            reviewMarkedWidth = null,
            fixedWidths = listOf(80, 90),
        )
        assertTrue(res.hasOverflow)
        assertTrue(res.deleteInOverflow)
        assertFalse(res.quizInOverflow)
        assertFalse(res.reviewMarkedInOverflow)
    }

    @Test
    fun `bottom bar moves Quiz to overflow second when Delete alone is not enough`() {
        // With Delete out: 360 > 300.
        // With Delete and Quiz out: 48 + 80 + 90 + 8 = 226 <= 300.
        val res = decideBottomBarOverflow(
            availableWidth = 300,
            spacing = 4,
            overflowButtonWidth = 48,
            deleteWidth = 70,
            quizWidth = 130,
            reviewMarkedWidth = null,
            fixedWidths = listOf(80, 90),
        )
        assertTrue(res.hasOverflow)
        assertTrue(res.deleteInOverflow)
        assertTrue(res.quizInOverflow)
        assertFalse(res.reviewMarkedInOverflow)
    }

    @Test
    fun `bottom bar moves Review marked only if Delete and Quiz out still do not fit`() {
        val res = decideBottomBarOverflow(
            availableWidth = 280,
            spacing = 4,
            overflowButtonWidth = 48,
            deleteWidth = 70,
            quizWidth = 130,
            reviewMarkedWidth = 110,
            fixedWidths = listOf(80, 90),
        )
        assertTrue(res.deleteInOverflow)
        assertTrue(res.quizInOverflow)
        assertTrue(res.reviewMarkedInOverflow)
    }

    @Test
    fun `bottom bar moves Quiz when Delete is absent and row does not fit`() {
        val res = decideBottomBarOverflow(
            availableWidth = 280,
            spacing = 4,
            overflowButtonWidth = 48,
            deleteWidth = null,
            quizWidth = 130,
            reviewMarkedWidth = null,
            fixedWidths = listOf(80, 90),
        )
        assertFalse(res.deleteInOverflow)
        assertTrue(res.quizInOverflow)
    }

    @Test
    fun `bottom bar has no overflow when no overflowable actions exist`() {
        val res = decideBottomBarOverflow(
            availableWidth = 150,
            spacing = 4,
            overflowButtonWidth = 48,
            deleteWidth = null,
            quizWidth = null,
            reviewMarkedWidth = null,
            fixedWidths = listOf(80, 90),
        )
        assertFalse(res.hasOverflow)
    }

    @Test
    fun `game menu labels format game number, score before, result and PRs`() {
        val entry = formatGameMenuEntry(
            game(number = 3, scoreBefore = listOf(2, 1), winner = Player.HUMAN, points = 2),
            youLabel = "You",
            cpuLabel = "Computer",
        )
        assertEquals(3, entry.gameNumber)
        assertEquals("Game 3 · 2-1 · You +2", entry.title)
        assertEquals("PR You 5.00 / Computer 10.00", entry.subtitle)

        val noDecisions = formatGameMenuEntry(
            game(number = 1, scoreBefore = listOf(0, 0), winner = Player.CPU, points = 1, youDecisions = 0, cpuDecisions = 0),
            youLabel = "Alice",
            cpuLabel = "Bob",
        )
        assertEquals("Game 1 · 0-0 · Bob +1", noDecisions.title)
        assertEquals("PR Alice — / Bob —", noDecisions.subtitle)
    }

    @Test
    fun `summary type label formats match, session and game counts`() {
        assertEquals("MATCH · to 7", summaryTypeLabel(showMatch = true, matchLength = 7, gameNumber = 2, totalGames = 4))
        assertEquals("SESSION", summaryTypeLabel(showMatch = true, matchLength = 0, gameNumber = 2, totalGames = 4))
        assertEquals("GAME 2/4", summaryTypeLabel(showMatch = false, matchLength = 7, gameNumber = 2, totalGames = 4))
        assertEquals("GAME 1", summaryTypeLabel(showMatch = false, matchLength = 7, gameNumber = 1, totalGames = 1))
    }
}
