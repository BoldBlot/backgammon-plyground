package com.boldblot.backgammonplyground.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MatchDeletionsTest {
    private val gone = ArrayList<Pair<Long, Boolean>>()

    @Test
    fun aMatchIsHiddenAtOnceAndDeletedOnceTheUndoHasRunOut() = runTest {
        val d = MatchDeletions(this, 10_000) { id, errors -> gone.add(id to errors) }
        d.add(listOf(4, 5), errors = true)
        assertEquals(setOf(4L, 5L), d.hidden)
        advanceTimeBy(9_000)
        assertTrue("still in the database", gone.isEmpty())
        advanceTimeBy(2_000)
        assertEquals(listOf(4L to true, 5L to true), gone)
        assertTrue(d.hidden.isEmpty())
        assertFalse("too late", d.undo())
    }

    @Test
    fun undoTouchesNothing() = runTest {
        val d = MatchDeletions(this, 10_000) { id, errors -> gone.add(id to errors) }
        d.add(listOf(4), errors = true)
        assertTrue(d.undo())
        assertTrue(d.hidden.isEmpty())
        advanceTimeBy(60_000)
        assertTrue(gone.isEmpty())
    }

    @Test
    fun severalDeletionsAreUndoneLastFirst() = runTest {
        val d = MatchDeletions(this, 10_000) { id, errors -> gone.add(id to errors) }
        d.add(listOf(1), errors = false)
        advanceTimeBy(4_000)
        d.add(listOf(2, 3), errors = true)
        d.add(listOf(1), errors = true)
        assertEquals("one that waits already isn't deleted twice", 2, d.waiting.value.size)
        assertTrue(d.undo())
        assertEquals(setOf(1L), d.hidden)
        advanceTimeBy(20_000)
        assertEquals(listOf(1L to false), gone)
    }

    @Test
    fun closingOrSyncingDeletesWhatWaitsNow() = runTest {
        val d = MatchDeletions(this, 10_000) { id, errors -> gone.add(id to errors) }
        d.add(listOf(1), errors = false)
        d.add(listOf(2), errors = true)
        d.finishAll()
        assertEquals(listOf(1L to false, 2L to true), gone)
        advanceTimeBy(20_000)
        assertEquals("not again", 2, gone.size)
    }
}
