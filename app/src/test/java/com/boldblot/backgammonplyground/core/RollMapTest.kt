package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Temperature map's figures (XG's Dice Distribution). */
class RollMapTest {
    /** 6-6 worth 1.0, 2-1 worth -0.6, every other roll 0.0. */
    private val map = RollMap(
        Rolls.ALL.associateWith { d -> RollPlay(Move.NONE, when (d) { Dice(6, 6) -> 1f; Dice(2, 1) -> -0.6f; else -> 0f }) },
    )

    @Test
    fun `the average weighs a double once and the other rolls twice`() {
        assertEquals(21, Rolls.ALL.size)
        assertEquals(36, Rolls.ALL.sumOf { Rolls.ways(it) })
        assertEquals((1f - 2 * 0.6f) / 36, map.average, 1e-6f)
    }

    @Test
    fun `jokers and anti-jokers are the throws beyond the swing`() {
        assertEquals(1, map.throws(1, 0.3f))
        assertEquals(2, map.throws(-1, 0.3f))
        assertEquals(0, map.throws(-1, 0.7f))
        assertEquals(Dice(6, 6), map.ranked().first())
        assertEquals(Dice(2, 1), map.ranked().last())
    }

    @Test
    fun `a die's average is over the eleven throws that show it`() {
        assertEquals(1f / 11, map.dieAverage(6), 1e-6f)
        assertEquals(-1.2f / 11, map.dieAverage(1), 1e-6f)
        assertEquals(-1.2f / 11, map.dieAverage(2), 1e-6f)
        assertEquals(0f, map.dieAverage(4), 1e-6f)
    }

    @Test
    fun `the practice scores marks against the swing rolls`() {
        assertNull(map.target(Dice(4, 3), 0.3f, everyRoll = false))
        val s = map.score(mapOf(Dice(6, 6) to true, Dice(4, 3) to false), 0.3f, everyRoll = false)
        assertEquals(1, s.found)
        assertEquals(2, s.total)
        assertEquals(listOf(Dice(2, 1)), s.missed)
        assertEquals(listOf(Dice(4, 3)), s.wrong)
        // The wrong way round is a wrong mark, not a miss as well.
        val other = map.score(mapOf(Dice(6, 6) to false), 0.3f, everyRoll = false)
        assertEquals(0, other.found)
        assertEquals(listOf(Dice(6, 6)), other.wrong)
        assertEquals(listOf(Dice(2, 1)), other.missed)
    }

    @Test
    fun `with every roll to mark, the average splits good from bad`() {
        assertEquals(true, map.target(Dice(6, 6), 0.3f, everyRoll = true))
        assertEquals(false, map.target(Dice(2, 1), 0.3f, everyRoll = true))
        assertEquals(21, map.score(emptyMap(), 0.3f, everyRoll = true).total)
    }

    @Test
    fun `the colour scale has up to three shades each way, jokers from the solid one`() {
        val s = HeatScale(steps = 3, pale = 0.1f, joker = 0.3f, dark = 0.6f)
        assertEquals(listOf(0, 1, 2, 3), listOf(0.05f, 0.2f, 0.4f, 0.7f).map { s.shade(it) })
        assertEquals(listOf(0, -1, -2, -3), listOf(-0.05f, -0.2f, -0.4f, -0.7f).map { s.shade(it) })
        assertEquals(listOf(-3, -2, -1, 0, 1, 2, 3), s.shades)
        // Two shades have no dark one; one shade colours the jokers only.
        assertEquals(2, s.copy(steps = 2).shade(0.7f))
        assertEquals(0, s.copy(steps = 1).shade(0.2f))
        assertEquals(2, s.copy(steps = 1).shade(0.7f))
        // Whatever the number of shades, solid or darker is exactly a joker.
        for (steps in 1..3) for (d in Rolls.ALL) {
            val scale = s.copy(steps = steps)
            assertEquals(map.swing(d, 0.3f) != 0, kotlin.math.abs(scale.shade(map.equity(d) - map.average)) >= 2)
        }
    }
}
