package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.ui.components.LuckSign
import com.boldblot.backgammonplyground.ui.components.luckSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPartsTest {
    @Test
    fun aTapGoesToTheNearestMistake() {
        val m = listOf(false, false, true, false, false, false, false, true)
        assertEquals("on it", 2, nearestMistake(m, 2, 2))
        assertEquals("beside it", 2, nearestMistake(m, 4, 2))
        assertEquals("the closer one", 7, nearestMistake(m, 6, 4))
        assertEquals("none in reach: the decision tapped", 0, nearestMistake(m, 0, 1))
        assertEquals("no mistakes", 3, nearestMistake(List(8) { false }, 3, 5))
        assertEquals("past the end", 7, nearestMistake(m, 9, 3))
        assertEquals("nothing listed", 0, nearestMistake(emptyList(), 0, 3))
    }

    @Test
    fun barsGrowWithTheErrorAndStop() {
        assertEquals(0f, errorHeight(0f), 0f)
        assertTrue(errorHeight(0.02f) > 0.25f)
        assertEquals(1f, errorHeight(0.2f), 1e-4f)
        assertEquals(1f, errorHeight(1.5f), 0f)
    }

    @Test
    fun theOpponentsLuckCanBeSeenFromMySide() {
        val lucky = Labels.LUCKY + 0.001f
        val very = Labels.VERY_LUCKY + 0.001f
        assertEquals(LuckSign(true, 1), luckSign(lucky, turned = false))
        assertEquals(LuckSign(false, 1), luckSign(lucky, turned = true))
        assertEquals(LuckSign(false, 2), luckSign(-very, turned = false))
        assertEquals(LuckSign(true, 2), luckSign(-very, turned = true))
        assertNull(luckSign(0.01f, turned = true))
        assertNull(luckSign(null, turned = false))
    }
}
