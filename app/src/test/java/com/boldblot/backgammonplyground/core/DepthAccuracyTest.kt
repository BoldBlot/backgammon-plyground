package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DepthAccuracyTest {
    @Test
    fun unlimitedComparesTo4PlyAndMatchComparesToTRoller() {
        val d4Wide = Depth(4, MoveFilter.WIDE)
        assertEquals(0.0, DepthAccuracy.gap(d4Wide, isCube = false, match = false)!!.mEq, 1e-6)
        assertEquals(0.0, DepthAccuracy.gap(d4Wide, isCube = true, match = false)!!.mEq, 1e-6)
        // Match mode compares 4-ply to T-Roller 288, so the gap is positive.
        assertTrue(DepthAccuracy.gap(d4Wide, isCube = false, match = true)!!.mEq > 0.4)
        assertTrue(DepthAccuracy.gap(d4Wide, isCube = true, match = true)!!.mEq > 0.5)

        val d2Wide = Depth(2, MoveFilter.WIDE)
        val unlimitedGap2 = DepthAccuracy.gap(d2Wide, isCube = false, match = false)!!.mEq
        val matchGap2 = DepthAccuracy.gap(d2Wide, isCube = false, match = true)!!.mEq
        assertEquals(1.54, unlimitedGap2, 1e-6)
        assertEquals(2.04, matchGap2, 1e-6)
    }
}
