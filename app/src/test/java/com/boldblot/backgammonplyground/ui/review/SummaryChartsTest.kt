package com.boldblot.backgammonplyground.ui.review

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SummaryChartsTest {

    @Test
    fun niceStepSelectsCleanMultipliers() {
        assertEquals(0.2, niceStep(0.8, targetTicks = 5), 1e-9)
        assertEquals(0.25, niceStep(1.0, targetTicks = 5), 1e-9)
        assertEquals(0.5, niceStep(2.0, targetTicks = 5), 1e-9)
        assertEquals(1.0, niceStep(4.0, targetTicks = 5), 1e-9)
        assertEquals(20.0, niceStep(80.0, targetTicks = 5), 1e-9)
    }

    @Test
    fun computeAxisTicksCoversDivergingPositiveAndZeroRanges() {
        val (min1, max1, ticks1) = computeAxisTicks(-0.18, 0.32, minSpan = 0.05) { "%.2f".format(it) }
        assertTrue(min1 <= -0.18)
        assertTrue(max1 >= 0.32)
        assertTrue(ticks1.any { it.value == 0.0 })

        val (min2, max2, ticks2) = computeAxisTicks(0.05, 0.23, includeZero = true) { "%.2f".format(it) }
        assertEquals(0.0, min2, 1e-9)
        assertTrue(max2 >= 0.23)
        assertTrue(ticks2.size >= 2)

        val (min3, max3, ticks3) = computeAxisTicks(0.0, 0.0, minSpan = 0.1, includeZero = true) { "%.2f".format(it) }
        assertEquals(0.0, min3, 1e-9)
        assertTrue(max3 >= 0.1)
        assertTrue(ticks3.first().value == 0.0)
    }
}
