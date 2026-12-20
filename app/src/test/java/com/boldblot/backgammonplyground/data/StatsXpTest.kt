package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.core.PerformanceTotals
import org.junit.Assert.assertEquals
import org.junit.Test

class StatsXpTest {
    private fun match(id: Long, length: Int, finishedAt: Long) = MatchEntity(
        id = id, startedAt = finishedAt - 1000, finishedAt = finishedAt,
        length = length, cpuLevel = "EXPERT", useCube = true, jacoby = false, crawford = true,
        status = MatchStatus.FINISHED,
    )

    @Test
    fun matchesInLastXpAccumulatesMostRecentMatchesAndSkipsUnlimited() {
        val list = listOf(
            match(1, 5, 1000),
            match(2, 0, 2000), // unlimited: skipped
            match(3, 7, 3000),
            match(4, 5, 4000),
        )
        assertEquals(setOf(4L, 3L), matchesInLastXp(list, 10))
        assertEquals(setOf(4L, 3L, 1L), matchesInLastXp(list, 15))
    }

    @Test
    fun rollingXpPrIsDecisionWeightedNotSimpleAverage() {
        // Match 1: 10 decisions, totalError = 0.20 (PR = 10.0), length 5
        // Match 2: 90 decisions, totalError = 0.36 (PR = 2.0), length 5
        // Weighted PR over 10 XP = 500 * (0.20 + 0.36) / (10 + 90) = 2.8 (NOT 6.0!)
        val p1 = PerformanceTotals(checkerDecisions = 10, checkerError = 0.20)
        val p2 = PerformanceTotals(checkerDecisions = 90, checkerError = 0.36)
        val points = listOf(
            PrPoint(1000, p1.pr!!, p1.checkerPr, p1.cubePr, length = 5, totals = p1),
            PrPoint(2000, 0.0, 0.0, null, length = 0, totals = PerformanceTotals(checkerDecisions = 5, checkerError = 1.0)), // unlimited skipped
            PrPoint(3000, p2.pr!!, p2.checkerPr, p2.cubePr, length = 5, totals = p2),
        )
        val rolled = rollingXpPr(points, windowXp = 10, kind = 0)
        assertEquals(2, rolled.size)
        assertEquals(10.0, rolled[0].second, 1e-6)
        assertEquals(2.8, rolled[1].second, 1e-6)
    }
}
