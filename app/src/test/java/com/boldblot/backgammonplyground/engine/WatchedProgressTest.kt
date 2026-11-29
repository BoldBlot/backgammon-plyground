package com.boldblot.backgammonplyground.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchedProgressTest {
    private fun search(id: Long) = SearchProgress(id, Waiting.ANALYSIS, "", 0, 0, 0, 15_000)

    /** Build 116: the ticker's write landed after the search's end, and "Searching" stayed up with nothing to stop. */
    @Test fun aWriteAfterTheEndIsIgnored() {
        val w = WatchedProgress()
        w.publish(search(1))
        w.end(1)
        w.publish(search(1))
        assertNull(w.flow.value)
    }

    @Test fun aSearchThatEndedBeforeItsFirstWriteNeverShows() {
        val w = WatchedProgress()
        w.end(1)
        w.publish(search(1))
        assertNull(w.flow.value)
    }

    @Test fun theNextSearchShowsAndAnOlderEndLeavesItAlone() {
        val w = WatchedProgress()
        w.end(1)
        w.publish(search(2))
        w.end(1)
        assertEquals(search(2), w.flow.value)
        w.end(2)
        assertNull(w.flow.value)
    }
}
