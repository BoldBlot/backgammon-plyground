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
}
