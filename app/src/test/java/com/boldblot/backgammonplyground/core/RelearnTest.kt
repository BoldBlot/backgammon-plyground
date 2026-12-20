package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Test

class RelearnTest {
    @Test
    fun aMissedCardReturnsAfterThreeOthers() {
        assertEquals(listOf(1, 2, 3, 9, 4, 5), Relearn.reinsert(listOf(1, 2, 3, 4, 5), 9))
    }

    @Test
    fun aShortQueueTakesItLast() {
        assertEquals(listOf(1, 2, 9), Relearn.reinsert(listOf(1, 2), 9))
        assertEquals(listOf(9), Relearn.reinsert(emptyList<Int>(), 9))
    }

    @Test
    fun theGapCanBeChanged() {
        assertEquals(listOf(1, 9, 2, 3), Relearn.reinsert(listOf(1, 2, 3), 9, gap = 1))
        assertEquals(listOf(9, 1, 2), Relearn.reinsert(listOf(1, 2), 9, gap = 0))
    }

    @Test
    fun firstAnswerRightThenRepeatExcludesRepeat() {
        val first = Relearn.recordInScore(Relearn.RoundScore(), emptySet(), 1L, right = true, neutral = false, countRepeats = false)
        assertEquals(Relearn.RoundScore(answered = 1, right = 1, neutral = 0, repeats = 0), first)
        assertEquals(0, first.missed)

        val second = Relearn.recordInScore(first, setOf(1L), 1L, right = false, neutral = false, countRepeats = false)
        assertEquals(Relearn.RoundScore(answered = 1, right = 1, neutral = 0, repeats = 1), second)
        assertEquals(0, second.missed)
    }

    @Test
    fun firstAnswerMissedThenRepeatRightKeepsFirstTryScore() {
        val first = Relearn.recordInScore(Relearn.RoundScore(), emptySet(), 1L, right = false, neutral = false, countRepeats = false)
        assertEquals(Relearn.RoundScore(answered = 1, right = 0, neutral = 0, repeats = 0), first)
        assertEquals(1, first.missed)

        val second = Relearn.recordInScore(first, setOf(1L), 1L, right = true, neutral = false, countRepeats = false)
        assertEquals(Relearn.RoundScore(answered = 1, right = 0, neutral = 0, repeats = 1), second)
        assertEquals(1, second.missed)

        val other = Relearn.recordInScore(second, setOf(1L), 2L, right = true, neutral = false, countRepeats = false)
        assertEquals(Relearn.RoundScore(answered = 2, right = 1, neutral = 0, repeats = 1), other)
        assertEquals(1, other.missed)
    }

    @Test
    fun countRepeatsOnKeepsOldCounts() {
        val first = Relearn.recordInScore(Relearn.RoundScore(), emptySet(), 1L, right = false, neutral = false, countRepeats = true)
        val second = Relearn.recordInScore(first, setOf(1L), 1L, right = true, neutral = false, countRepeats = true)
        val third = Relearn.recordInScore(second, setOf(1L), 1L, right = false, neutral = true, countRepeats = true)
        assertEquals(Relearn.RoundScore(answered = 3, right = 1, neutral = 1, repeats = 0), third)
        assertEquals(1, third.missed)
    }
}
