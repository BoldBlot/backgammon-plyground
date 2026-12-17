package com.boldblot.backgammonplyground.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PositionsLimitTest {
    private val saved = PositionEntity(id = 1, xgid = "x", doubled = false, beavers = false, note = "", source = "", savedAt = 0L)

    @Test
    fun aNewPositionGoesInOnlyBelowTheLimit() {
        assertTrue(PositionsRepository.takes(null, 999, 1000))
        assertFalse(PositionsRepository.takes(null, 1000, 1000))
        assertFalse(PositionsRepository.takes(null, 1200, 1000))
        assertTrue(PositionsRepository.takes(null, 1200, 0))
    }

    @Test
    fun aPositionAlreadyThereCanStillBeSavedWhenFull() {
        assertTrue(PositionsRepository.takes(saved, 1000, 1000))
        // Back from Learned it would be one more.
        assertFalse(PositionsRepository.takes(saved.copy(learnedAt = 1L), 1000, 1000))
    }
}
