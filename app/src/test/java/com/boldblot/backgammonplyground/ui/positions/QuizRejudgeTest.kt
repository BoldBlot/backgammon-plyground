package com.boldblot.backgammonplyground.ui.positions

import com.boldblot.backgammonplyground.core.PositionAnalysis
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.data.PositionEntity
import com.boldblot.backgammonplyground.data.SavedPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizRejudgeTest {
    private val xgid = "XGID=-BCB-BBbB--B----aaaccbb---:1:-1:1:54:4:5:0:7:10"
    private val oldAnalysis = PositionAnalysis(label = "old")
    private val newAnalysis = PositionAnalysis(label = "new")

    private fun card(id: Long, token: Int, right: Boolean, error: Float, practice: Boolean, analysis: PositionAnalysis = oldAnalysis): QuizCard {
        val sp = SavedPosition(
            entity = PositionEntity(id = id, xgid = xgid, savedAt = 0L),
            position = StudyPosition.parse(xgid),
            analysis = analysis,
            answer = null,
            labels = emptySet(),
        )
        val res = QuizResult(
            right = right,
            error = error,
            severity = if (right) Severity.NONE else Severity.ERROR,
            analysis = analysis,
            practice = practice,
        )
        return QuizCard(position = sp, result = res, token = token)
    }

    @Test
    fun rejudgeFirstTryLeavesRepeatUntouchedAndPreservesPracticeFalse() {
        val first = card(id = 1L, token = 10, right = false, error = 0.08f, practice = false)
        val other = card(id = 2L, token = 11, right = true, error = 0.0f, practice = false)
        val repeat = card(id = 1L, token = 12, right = true, error = 0.0f, practice = true)
        val history = listOf(first, other, repeat)

        // Caller passes practice = true deliberately to prove the entry's own flag wins.
        val replacement = QuizResult(right = true, error = 0.0f, severity = Severity.NONE, analysis = newAnalysis, practice = true)
        val updated = replaceRejudgedCard(history, token = 10, analysis = newAnalysis, result = replacement)

        assertEquals(3, updated.size)
        assertTrue(updated[0].result.right)
        assertFalse(updated[0].result.practice)
        assertEquals(newAnalysis, updated[0].position.analysis)
        assertEquals(newAnalysis, updated[0].result.analysis)

        assertEquals(other, updated[1])
        assertEquals(repeat, updated[2])
        assertTrue(updated[2].result.practice)
        assertEquals(oldAnalysis, updated[2].position.analysis)
    }

    @Test
    fun rejudgeRepeatLeavesFirstTryUntouchedAndPreservesPracticeTrue() {
        val first = card(id = 1L, token = 10, right = false, error = 0.08f, practice = false)
        val repeat = card(id = 1L, token = 12, right = false, error = 0.05f, practice = true)
        val history = listOf(first, repeat)

        // Caller passes practice = false deliberately to prove the repeat entry stays practice = true.
        val replacement = QuizResult(right = true, error = 0.0f, severity = Severity.NONE, analysis = newAnalysis, practice = false)
        val updated = replaceRejudgedCard(history, token = 12, analysis = newAnalysis, result = replacement)

        assertEquals(first, updated[0])
        assertFalse(updated[0].result.right)
        assertFalse(updated[0].result.practice)
        assertEquals(oldAnalysis, updated[0].position.analysis)

        assertTrue(updated[1].result.right)
        assertTrue(updated[1].result.practice)
        assertEquals(newAnalysis, updated[1].position.analysis)
        assertEquals(newAnalysis, updated[1].result.analysis)
    }

    @Test
    fun unmatchedTokenLeavesHistoryUnchanged() {
        val history = listOf(
            card(id = 1L, token = 10, right = false, error = 0.08f, practice = false),
            card(id = 1L, token = 12, right = true, error = 0.0f, practice = true),
        )
        val replacement = QuizResult(right = true, error = 0.0f, severity = Severity.NONE, analysis = newAnalysis, practice = false)

        val updated = replaceRejudgedCard(history, token = 99, analysis = newAnalysis, result = replacement)

        assertEquals(history, updated)
    }
}
