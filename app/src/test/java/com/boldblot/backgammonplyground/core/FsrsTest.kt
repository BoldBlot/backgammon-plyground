package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.core.Fsrs.CardState
import com.boldblot.backgammonplyground.core.Fsrs.Rating
import com.boldblot.backgammonplyground.core.Fsrs.Review
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

class FsrsTest {
    private val utc = ZoneId.of("UTC")
    private val t0 = 1_767_268_800_000L // 2026-01-01 12:00 UTC
    private val hour = 3_600_000L

    private fun r(c: Char) = when (c) { 'A' -> Rating.AGAIN; 'H' -> Rating.HARD; 'G' -> Rating.GOOD; else -> Rating.EASY }

    /** Replays [seq] (rating, hours since the answer before), checking stability, difficulty and the interval at [retention] after each. */
    private fun check(seq: List<Triple<Char, Int, Triple<Double, Double, Int>>>, retention: Double) {
        var t = t0
        var st: CardState? = null
        seq.forEachIndexed { i, (rating, hours, want) ->
            t += hours * hour
            st = Fsrs.step(st, Review(t, "RIGHT", override = r(rating)), utc)
            assertEquals("stability $i", want.first, st.s, 1e-9)
            assertEquals("difficulty $i", want.second, st.d, 1e-9)
            assertEquals("interval $i", want.third, Fsrs.intervalDays(st.s, retention))
        }
    }

    // The reference numbers come from py-fsrs 6.3.4 (default weights, no learning steps, no fuzz).
    @Test
    fun matchesPyFsrsA() = check(listOf(
        Triple('G', 0, Triple(2.3065, 2.118103970459016, 3)),
        Triple('G', 48, Triple(10.964332335820698, 2.111214235785395, 14)),
        Triple('A', 120, Triple(1.4287531258277235, 7.392238132342694, 2)),
        Triple('G', 24, Triple(3.435901722221921, 7.38007426350719, 5)),
        Triple('E', 2, Triple(5.72612946660541, 6.489845540207452, 8)), // the same day: the short-term update
        Triple('H', 240, Triple(14.803182746864731, 7.655024265688718, 19)),
    ), 0.88)

    // A same-day Hard leaves the stability as it is (py-fsrs floors it at 1, like Good and Easy), then Again after a day.
    @Test
    fun matchesPyFsrsD() = check(listOf(
        Triple('G', 0, Triple(2.3065, 2.118103970459016, 3)),
        Triple('H', 2, Triple(2.3065, 4.752858488532557, 3)),
        Triple('G', 72, Triple(10.409453683368515, 4.743333999340863, 14)),
        Triple('H', 3, Triple(10.409453683368515, 6.4956085174236735, 14)),
        Triple('A', 1, Triple(3.167807770675076, 8.833358718836081, 4)),
    ), 0.88)

    @Test
    fun matchesPyFsrsB() = check(listOf(
        Triple('A', 0, Triple(0.212, 6.4133, 1)),
        Triple('G', 1, Triple(0.24668918777567272, 6.402115069296838, 1)),
        Triple('G', 72, Triple(3.0061438361503616, 6.3909413235243795, 4)),
        Triple('E', 480, Triple(36.32578643567275, 5.170190465277389, 48)),
    ), 0.88)

    @Test
    fun matchesPyFsrsCAtOtherRetentions() {
        val c = listOf(
            Triple('E', 0, Triple(8.2956, 1.0, 22)),
            Triple('E', 720, Triple(136.320499452849, 1.0, 365)),
            Triple('H', 2160, Triple(279.0905938023554, 4.010608969296839, 746)),
            Triple('A', 240, Triple(4.671487034452984, 8.016556265363716, 12)),
            Triple('G', 72, Triple(8.838042568412964, 8.00376807839519, 24)),
        )
        check(c, 0.82)
        val at93 = listOf(5, 84, 171, 3, 5)
        check(c.mapIndexed { i, (a, b, w) -> Triple(a, b, Triple(w.first, w.second, at93[i])) }, 0.93)
    }

    @Test
    fun theAutomaticGradeFollowsTheRules() {
        fun g(v: String, ms: Long? = null, rules: Fsrs.GradeRules = Fsrs.GradeRules()) = Fsrs.autoGrade(v, ms, rules)
        assertEquals(Rating.AGAIN, g("WRONG"))
        assertEquals(Rating.AGAIN, g("WRONG", 2_000)) // fast but missed: still Again
        assertEquals(Rating.HARD, g("NEUTRAL", 3_000))
        assertEquals(Rating.GOOD, g("RIGHT")) // no time
        assertEquals(Rating.EASY, g("RIGHT", 9_999))
        assertEquals(Rating.GOOD, g("RIGHT", 10_000))
        assertEquals(Rating.GOOD, g("RIGHT", 30_000))
        assertEquals(Rating.HARD, g("RIGHT", 30_001))
        // Other rules.
        val quick = Fsrs.GradeRules(easyUnderMs = 5_000, hardOverMs = 20_000)
        assertEquals(Rating.GOOD, g("RIGHT", 9_000, quick))
        assertEquals(Rating.HARD, g("RIGHT", 21_000, quick))
        assertEquals(Rating.GOOD, g("RIGHT", 1_000, Fsrs.GradeRules(useTime = false))) // time ignored
        assertEquals(Rating.GOOD, g("NEUTRAL", 1_000, Fsrs.GradeRules(neutral = Rating.GOOD)))
        assertEquals(Rating.AGAIN, g("NEUTRAL", 1_000, Fsrs.GradeRules(neutral = Rating.AGAIN)))
        assertEquals(Rating.AGAIN, g("WRONG", 1_000, Fsrs.GradeRules(useTime = false, neutral = Rating.GOOD)))
    }

    @Test
    fun theKeptGradeWinsOverTheRulesOfToday() {
        // An answer keeps the grade it got when given: the player's own first, then that one, then (before 0.11.0) the defaults.
        assertEquals(Rating.EASY, Fsrs.rate(Review(0, "RIGHT", auto = Rating.EASY)))
        assertEquals(Rating.AGAIN, Fsrs.rate(Review(0, "RIGHT", override = Rating.AGAIN, auto = Rating.EASY)))
        assertEquals(Rating.GOOD, Fsrs.rate(Review(0, "RIGHT")))
        assertEquals(Rating.HARD, Fsrs.rate(Review(0, "NEUTRAL")))
        assertEquals(Rating.AGAIN, Fsrs.rate(Review(0, "WRONG")))
        // So the same answers replay to the same state whatever the rules say now.
        val a = Review(t0, "RIGHT", auto = Rating.EASY)
        val b = Review(t0 + 3 * 24 * hour, "RIGHT", auto = Rating.GOOD)
        assertEquals(Fsrs.replay(listOf(a, b), utc), Fsrs.replay(listOf(a, b), utc))
        assertEquals(Fsrs.step(null, a, utc).s, Fsrs.W[3], 1e-12)
    }

    @Test
    fun replayIgnoresTheOrderTheRowsComeIn() {
        val a = Review(t0, "RIGHT"); val b = Review(t0 + 3 * 24 * hour, "WRONG"); val c = Review(t0 + 5 * 24 * hour, "RIGHT")
        assertEquals(Fsrs.replay(listOf(a, b, c), utc), Fsrs.replay(listOf(c, a, b), utc))
        assertNull(Fsrs.replay(emptyList(), utc))
        val st = Fsrs.replay(listOf(a, b, c), utc)!!
        assertEquals(3, st.reps); assertEquals(1, st.lapses); assertEquals(t0, st.first); assertEquals(c.at, st.last)
    }

    @Test
    fun dueByTheCalendarDay() {
        val st = Fsrs.step(null, Review(t0 + 10 * hour, "RIGHT"), utc) // 22:00 UTC; Good, so 3 days at 88 %
        assertEquals(3, Fsrs.intervalDays(st.s, 0.88))
        assertFalse(Fsrs.isDue(st, 0.88, t0 + 2 * 24 * hour, utc))
        assertTrue(Fsrs.isDue(st, 0.88, t0 + 3 * 24 * hour - 11 * hour, utc)) // 01:00 of the third day: due, not at 22:00
        assertTrue(Fsrs.isDue(st, 0.88, t0 + 30 * 24 * hour, utc))
    }

    @Test
    fun daysAreCalendarDaysNotBlocksOf24Hours() {
        // Answered at 22:00, again at 09:00 the next day: 11 hours later, but a day apart (not a same-day review).
        val first = Review(t0 + 10 * hour, "RIGHT") // 22:00
        val next = Review(t0 + 21 * hour, "RIGHT") // 09:00 the next day
        val a = Fsrs.step(Fsrs.step(null, first, utc), next, utc)
        val sameDay = Fsrs.step(Fsrs.step(null, first, utc), Review(t0 + 11 * hour, "RIGHT"), utc) // 23:00
        assertTrue(a.s > sameDay.s * 1.5) // a real recall after a day, not the short-term update
        // And the true-retention count agrees: those two answers are a test, the 22:00 and 23:00 ones are not.
        val q = SrsStats.report(mapOf(1L to listOf(first, next), 2L to listOf(first, Review(t0 + 11 * hour, "RIGHT"))), setOf(1L, 2L), 0.88, t0 + 2 * 24 * hour, utc)
        assertEquals(1, q.reviews)
        // The interval never passes 100 years.
        assertEquals(Fsrs.MAX_INTERVAL_DAYS, Fsrs.intervalDays(1e12, 0.88))
    }

    @Test
    fun theQueueServesDueByRecallThenNewUnderTheCap() {
        val day = 24 * hour
        // 1: answered 10 days ago, due and nearly forgotten; 2: yesterday, not due; 3: 4 days ago, due; 4 and 5, 6: new.
        val now = t0 + 100 * day
        val states = mapOf(
            1L to Fsrs.step(null, Review(now - 10 * day, "RIGHT"), utc),
            2L to Fsrs.step(null, Review(now - day, "RIGHT"), utc),
            3L to Fsrs.step(null, Review(now - 4 * day, "RIGHT"), utc),
        )
        val q = Fsrs.queue(listOf(1, 2, 3, 4, 5, 6), states, 0.88, newPerDay = 2, now = now, zone = utc)
        assertEquals(listOf(1L, 3L), q.due)
        assertEquals(listOf(4L, 5L), q.fresh)
        assertEquals(3, q.newAvailable)
        assertEquals(listOf(1L, 3L, 4L, 5L), q.ids)
        // A position first answered today uses up the cap.
        val today = states + (4L to Fsrs.step(null, Review(now - hour, "WRONG"), utc))
        val q2 = Fsrs.queue(listOf(1, 2, 3, 4, 5, 6), today, 0.88, newPerDay = 2, now = now, zone = utc)
        assertEquals(listOf(5L), q2.fresh)
        assertEquals(1, q2.capLeft)
        // No cap.
        assertEquals(listOf(4L, 5L, 6L), Fsrs.queue(listOf(4, 5, 6), emptyMap(), 0.88, newPerDay = 0, now = now, zone = utc).fresh)
    }

    @Test
    fun theStatisticsCountRetentionAndTheForecast() {
        val day = 24 * hour
        val now = t0 + 100 * day
        fun rv(ago: Long, v: String) = Review(now - ago * day, v)
        val byPosition = mapOf(
            1L to listOf(rv(25, "RIGHT"), rv(15, "RIGHT"), rv(9, "WRONG")), // two tests: kept, forgotten; due long ago
            2L to listOf(rv(5, "RIGHT"), Review(now - 5 * day + 2 * hour, "WRONG")), // the same day: not a test
            3L to listOf(rv(0, "RIGHT")), // answered today for the first time; due in 3 days
            4L to listOf(rv(60, "RIGHT"), rv(40, "RIGHT")), // out of the window; due long ago, but Learned
        )
        val q = SrsStats.report(byPosition, active = setOf(1L, 2L, 3L), target = 0.88, now = now, zone = utc)
        assertEquals(2, q.reviews)
        assertEquals(0.5, q.retention!!, 1e-9)
        assertEquals(1, q.newToday)
        assertEquals(3, q.scheduled)
        assertEquals(2, q.dueNow) // positions 1 and 2; 3 is not due yet
        assertEquals(7, q.forecast.size)
        assertEquals(2, q.forecast[0].second) // today holds the overdue ones
        assertEquals(1, q.forecast.sumOf { it.second } - q.forecast[0].second) // position 3, in 3 days
        assertEquals(1, q.forecast[3].second)
        assertNull(SrsStats.report(emptyMap(), emptySet(), 0.88, now, utc).retention)
    }

    private val day = 24 * hour

    @Test
    fun aSameDayAgainIsNotALapseButOneALaterDayIs() {
        // First seen, then missed again 20 minutes later (a repeat in the same round): no lapse.
        val same = Fsrs.replay(listOf(Review(t0, "RIGHT"), Review(t0 + 20 * 60_000, "WRONG")), utc)!!
        assertEquals(0, same.lapses)
        // ...but the miss is remembered: a position missed today is not mastered, however long its memory was set to last.
        assertEquals(t0 + 20 * 60_000, same.lastLapse)
        // Known, then forgotten four days later: one lapse, stamped.
        val later = Fsrs.replay(listOf(Review(t0, "RIGHT"), Review(t0 + 4 * day, "WRONG")), utc)!!
        assertEquals(1, later.lapses)
        assertEquals(t0 + 4 * day, later.lastLapse)
        // The very first answer is never a lapse, even when missed.
        assertEquals(0, Fsrs.replay(listOf(Review(t0, "WRONG")), utc)!!.lapses)
    }

    @Test
    fun masteredNeedsStabilityAndQuietMonths() {
        val st = CardState(s = 95.0, d = 5.0, first = t0, last = t0, reps = 6, lapses = 1, lastLapse = t0 - 100 * day)
        assertFalse(Fsrs.isMastered(st.copy(s = 80.0, lastLapse = null), 90, t0, utc))
        assertTrue(Fsrs.isMastered(st.copy(lastLapse = null), 90, t0, utc))
        assertFalse("a lapse 100 days ago is too recent", Fsrs.isMastered(st, 90, t0, utc))
        assertTrue(Fsrs.isMastered(st.copy(lastLapse = t0 - 181 * day), 90, t0, utc))
        assertFalse(Fsrs.isMastered(st.copy(lastLapse = null), 0, t0, utc))
    }

    @Test
    fun aPositionMissedTodayIsNotMasteredEvenWithALongMemory() {
        // Known well (answered right at 90 and 45 days ago), then answered right in the morning and missed in the afternoon.
        val rv = listOf(Review(t0 - 90 * day, "RIGHT"), Review(t0 - 45 * day, "RIGHT"), Review(t0, "RIGHT"), Review(t0 + 4 * hour, "WRONG"))
        val st = Fsrs.replay(rv, utc)!!
        assertTrue("the memory is still long", st.s >= 90 || Fsrs.replay(rv.take(3), utc)!!.s >= 90)
        assertFalse(Fsrs.isMastered(st, 90, t0 + 5 * hour, utc))
        assertEquals(0, st.lapses)
    }

    @Test
    fun recurringTroubleFromTheLapseLimit() {
        val st = CardState(s = 3.0, d = 8.0, first = t0, last = t0, reps = 9, lapses = 4)
        assertTrue(Fsrs.isLeech(st, 4))
        assertFalse(Fsrs.isLeech(st, 5))
        assertFalse("0 = off", Fsrs.isLeech(st, 0))
    }

    @Test
    fun aRepeatInTheSameSessionIsNeverEasy() {
        assertEquals(Rating.GOOD, Fsrs.capForRepeat(Rating.EASY))
        assertEquals(Rating.GOOD, Fsrs.capForRepeat(Rating.GOOD))
        assertEquals(Rating.AGAIN, Fsrs.capForRepeat(Rating.AGAIN))
    }

    @Test
    fun theStatisticsCountRecurringTrouble() {
        // Position 1: right, then missed on three later days and recalled once: three lapses.
        val a = listOf(Review(t0, "RIGHT"), Review(t0 + 3 * day, "WRONG"), Review(t0 + 6 * day, "WRONG"), Review(t0 + 9 * day, "WRONG"))
        val b = listOf(Review(t0, "RIGHT"), Review(t0 + 3 * day, "RIGHT"))
        val q = SrsStats.report(mapOf(1L to a, 2L to b), setOf(1L, 2L), 0.88, t0 + 10 * day, utc, leechLapses = 3)
        assertEquals(1, q.leeches)
        assertEquals(0, SrsStats.report(mapOf(1L to a, 2L to b), setOf(1L, 2L), 0.88, t0 + 10 * day, utc, leechLapses = 0).leeches)
        // A Learned position (not active) is not counted.
        assertEquals(0, SrsStats.report(mapOf(1L to a), emptySet(), 0.88, t0 + 10 * day, utc, leechLapses = 3).leeches)
    }
}
