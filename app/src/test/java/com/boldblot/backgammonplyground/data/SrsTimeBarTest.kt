package com.boldblot.backgammonplyground.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Easy | Good | Hard time bar (0.11.4): Easy < Hard <= the bar's maximum, always. */
class SrsTimeBarTest {
    @Test
    fun defaults() {
        val d = Settings()
        assertEquals(10, d.srsEasyUnderSec)
        assertEquals(30, d.srsHardOverSec)
        assertEquals(60, d.srsTimeScaleSec)
    }

    @Test
    fun aValueThatFitsStays() {
        assertEquals(Triple(10, 30, 60), fitSrsTimes(10, 30, 60))
        assertEquals(Triple(1, 2, 30), fitSrsTimes(1, 2, 30))
    }

    @Test
    fun aStoredHardAboveTheBarRaisesTheBar() {
        assertEquals(Triple(10, 120, 120), fitSrsTimes(10, 120, 60))
        assertEquals(Triple(10, 65, 90), fitSrsTimes(10, 65, 60))
        assertEquals(Triple(10, 600, 600), fitSrsTimes(10, 900, 60)) // cut at the largest bar
    }

    @Test
    fun loweringTheBarCutsHardAndEasy() {
        assertEquals(Triple(10, 30, 30), fitSrsTimes(10, 60, 30, raiseScale = false))
        assertEquals(Triple(29, 30, 30), fitSrsTimes(40, 60, 30, raiseScale = false))
    }

    @Test
    fun easyIsAlwaysBelowHard() {
        for (e in listOf(-5, 0, 1, 10, 30, 31, 100)) for (h in listOf(-5, 0, 1, 2, 10, 30, 60, 999)) for (sc in listOf(0, 30, 60, 600, 5000)) for (raise in listOf(true, false)) {
            val (ee, hh, ss) = fitSrsTimes(e, h, sc, raise)
            assertTrue("$e $h $sc", ee >= SRS_TIME_MIN && ee < hh && hh <= ss && ss in SRS_SCALE_MIN..SRS_SCALE_MAX)
        }
    }
}
