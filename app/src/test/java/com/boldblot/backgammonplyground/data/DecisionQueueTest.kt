package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.Player
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DecisionQueueTest {
    private fun d(index: Int, match: Long = 1, plies: Int = 3) =
        QueuedDecision(GameKey(match, 1), index, EngineKind.PURETD, Depth.of(plies), Depth.of(plies), "match $match", "decision $index")

    private val record = DecisionRecord(Player.HUMAN, DecisionKind.CHECKER, Board.INITIAL, CubeState(), listOf(0, 0), false)
    private fun QueueState.order() = waiting.map { it.index }

    @Test
    fun aDecisionWaitsOnceWithTheLevelAskedForLast() {
        val s = QueueState().add(listOf(d(1), d(2), d(3))).add(listOf(d(2, plies = 4), d(4)))
        assertEquals(listOf(1, 2, 3, 4), s.order())
        assertEquals(Depth.of(4), s.waiting[1].checker)
    }

    @Test
    fun theOrderCanBeChanged() {
        val s = QueueState().add(listOf(d(1), d(2), d(3), d(1, match = 2)))
        assertEquals(listOf(3, 1, 2, 1), s.toTop(d(3)).order())
        assertEquals(listOf(1, 3, 1), s.remove(d(2)).order())
        assertEquals("a deleted match", listOf(1), s.without(1).order())
    }

    @Test
    fun itWorksThroughInOrderAndCounts() = runTest {
        val seen = ArrayList<Int>()
        val q = DecisionQueue(this) { seen.add(it.index); if (it.index == 2) error("failed") else record }
        q.add(listOf(d(1), d(2), d(3)))
        advanceUntilIdle()
        assertEquals("one that fails doesn't stop the rest", listOf(1, 2, 3), seen)
        assertEquals(0, q.state.value.left)
        assertEquals(3, q.state.value.done)
        q.add(listOf(d(5)))
        assertEquals("a new round counts from the start", 1, q.state.value.total)
        advanceUntilIdle()
        assertEquals(listOf(1, 2, 3, 5), seen)
    }

    @Test
    fun whatIsAddedOrRemovedMeanwhileCounts() = runTest {
        val gate = CompletableDeferred<Unit>()
        val seen = ArrayList<Int>()
        val q = DecisionQueue(this) { seen.add(it.index); if (it.index == 1) gate.await(); record }
        q.add(listOf(d(1), d(2), d(3)))
        runCurrent()
        assertEquals(1, q.state.value.running?.index)
        q.remove(d(2))
        q.add(listOf(d(4)))
        q.toTop(d(4))
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(1, 4, 3), seen)
    }

    @Test
    fun stopEmptiesItAndALaterOneRunsAgain() = runTest {
        val gate = CompletableDeferred<Unit>()
        val seen = ArrayList<Int>()
        val q = DecisionQueue(this) { if (it.index == 1) gate.await(); seen.add(it.index); record }
        q.add(listOf(d(1), d(2)))
        runCurrent()
        q.stop()
        advanceUntilIdle()
        assertEquals(emptyList<Int>(), seen)
        assertNull(q.state.value.running)
        q.add(listOf(d(3)))
        advanceUntilIdle()
        assertEquals(listOf(3), seen)
        assertEquals(1, q.state.value.done)
    }
}
