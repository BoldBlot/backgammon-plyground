package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BearoffTest {
    private fun rolls(vararg c: Int) = Bearoff.rolls(c)

    @Test
    fun aFewCheckersOnTheAcePoint() {
        assertEquals(0.0, rolls(0, 0, 0, 0, 0, 0), 0.0)
        assertEquals("one or two: one roll", 1.0, rolls(1, 0, 0, 0, 0, 0), 1e-12)
        assertEquals(1.0, rolls(2, 0, 0, 0, 0, 0), 1e-12)
        // Three or four: a double finishes, any other roll leaves one or two.
        assertEquals(1 + 30.0 / 36, rolls(3, 0, 0, 0, 0, 0), 1e-12)
        assertEquals(1 + 30.0 / 36, rolls(4, 0, 0, 0, 0, 0), 1e-12)
        assertEquals(1 + 30.0 / 36 * rolls(3, 0, 0, 0, 0, 0) + 6.0 / 36 * rolls(1, 0, 0, 0, 0, 0), rolls(5, 0, 0, 0, 0, 0), 1e-12)
    }

    @Test
    fun knownChancesToBearOffInOneRoll() {
        // One checker on the six point: 27 of 36 rolls take it off.
        assertEquals(1 + 9.0 / 36, rolls(0, 0, 0, 0, 0, 1), 1e-12)
        // Two checkers: 5-2 are off with 19 rolls, 6-1 with 15 and 4-3 with 17. After 2-1 one is left that misses with another 2-1.
        val twice = 2.0 / 36 * 2 / 36
        assertEquals(1 + 17.0 / 36 + twice, rolls(0, 1, 0, 0, 1, 0), 1e-12)
        assertEquals(1 + 21.0 / 36 + twice, rolls(1, 0, 0, 0, 0, 1), 1e-12)
        assertEquals(1 + 19.0 / 36 + twice, rolls(0, 0, 1, 1, 0, 0), 1e-12)
    }

    @Test
    fun effectivePipCounts() {
        val one = Board.fromSides(IntArray(25).also { it[0] = 1 }, IntArray(25).also { it[0] = 1 })
        assertEquals(49.0 / 6, Bearoff.epc(one, Player.HUMAN)!!, 1e-9)
        assertNull("checkers outside", Bearoff.epc(Board.INITIAL, Player.HUMAN))
        // Ten on the ace point waste far more than ten spread over the low points; every position needs more than its pips.
        val stack = rolls(10, 0, 0, 0, 0, 0) * Bearoff.PIPS_A_ROLL
        assertTrue("$stack", stack in 35.0..37.0)
    }

    @Test
    fun aFullHomeBoardIsQuickEnough() {
        val t0 = System.nanoTime()
        val epc = rolls(2, 2, 2, 3, 3, 3) * Bearoff.PIPS_A_ROLL
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertTrue("$epc", epc in 64.0..72.0)
        assertTrue("$ms ms", ms < 15_000)
        println("Bearoff: 15 checkers, EPC $epc in $ms ms")
    }
}
