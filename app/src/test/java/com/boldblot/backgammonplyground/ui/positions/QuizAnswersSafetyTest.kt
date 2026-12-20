package com.boldblot.backgammonplyground.ui.positions

import com.boldblot.backgammonplyground.core.Candidate
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.core.MyAnswer
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Step
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.data.QuizAnswerEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizAnswersSafetyTest {
    private val card168 = StudyPosition.parse("XGID=-BCB-BBbB--B----aaaccbb---:1:-1:1:54:4:5:0:7:10")
    private val card298 = StudyPosition.parse("XGID=a-aBBbB-CB--bBb-AA-c-bb---:0:0:1:42:4:6:1:7:10")
    private val cardNeg2 = StudyPosition.parse("XGID=--A-AbD-G--Ba-aaaa-babba--:1:-1:1:51:0:0:0:5:10")
    private val move298 = Move(listOf(Step(16, 12), Step(12, 10)))
    private val illegalMove298 = Move(listOf(Step(16, 12), Step(16, 14)))
    private val moveNeg2Other = Move(listOf(Step(12, 10), Step(12, 10), Step(5, 3), Step(5, 3)))

    private fun row(id: Long, positionId: Long, move: Move) =
        QuizAnswerEntity(id = id, at = 0L, positionId = positionId, verdict = "WRONG", error = 0.1f, cube = false, match = true) to
            MyAnswer(move = move)

    @Test
    fun applyMoveOrNullValidatesStepsWithoutThrowing() {
        assertNotNull(card298.board.applyMoveOrNull(Player.HUMAN, move298))
        assertNull(card168.board.applyMoveOrNull(Player.HUMAN, move298))
        assertNull(card298.board.applyMoveOrNull(Player.HUMAN, illegalMove298))
    }

    @Test
    fun decisionTextDoesNotThrowWhenMoveBelongsToAnotherBoard() {
        val text = decisionText(card168, move298, null)
        assertTrue("Expected illegal marker, got: $text", text.contains("illegal"))
    }

    @Test
    fun decisionTextDoesNotThrowForIllegalMoveOnBoard() {
        val text = decisionText(card298, illegalMove298, null)
        assertTrue("Expected illegal marker, got: $text", text.contains("illegal"))
    }

    @Test
    fun answerGroupsIgnoresAnswersLoadedForAnotherCard() {
        val stale = 298L to listOf(row(1L, 298L, move298))
        assertTrue(answerGroups(card168, positionId = 168L, loaded = stale).isEmpty())
    }

    @Test
    fun answerGroupsMatchesCurrentCardAndFlagsIllegal() {
        val loaded = 298L to listOf(row(1L, 298L, move298))
        val groups = answerGroups(card298, positionId = 298L, loaded = loaded)
        assertEquals(1, groups.size)
        val key = groups.keys.first()!!
        assertFalse("Expected legal formatting, got: $key", key.contains("illegal"))
        assertEquals("17/11", key)
    }

    @Test
    fun negativeGameQuizIdsNeverLoadOrGroupEarlierAnswers() {
        assertFalse(shouldLoadEarlierAnswers(positionId = -2L, detached = true, setQuiz = false))
        assertFalse(shouldLoadEarlierAnswers(positionId = -2L, detached = false, setQuiz = false))
        assertFalse(shouldLoadEarlierAnswers(positionId = 10L, detached = true, setQuiz = true))
        assertTrue(shouldLoadEarlierAnswers(positionId = 10L, detached = false, setQuiz = false))

        val loaded = -2L to listOf(row(314L, -2L, moveNeg2Other))
        assertTrue(answerGroups(cardNeg2, positionId = -2L, loaded = loaded).isEmpty())
    }

    @Test
    fun candidateIndexForHandlesIllegalMovesSafely() {
        val candidates = listOf(Candidate(move298, 0.1f, emptyList(), 2))
        assertEquals(0, candidateIndexFor(card298.board, candidates, move298))
        assertNull(candidateIndexFor(card168.board, candidates, move298))
        assertNull(candidateIndexFor(card298.board, candidates, illegalMove298))
    }

    @Test
    fun illegalAnswerLogsReportsOnlyIllegalMoves() {
        val logs = illegalAnswerLogs(
            168L, card168,
            listOf(row(42L, 168L, move298)),
        )
        assertEquals(1, logs.size)
        assertTrue(logs[0].contains("Quiz: answer 42 of position 168 is not legal on ${card168.xgid}: steps"))
        assertTrue(illegalAnswerLogs(298L, card298, listOf(row(1L, 298L, move298))).isEmpty())
    }
}
