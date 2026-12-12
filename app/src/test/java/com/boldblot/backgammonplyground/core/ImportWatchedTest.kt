package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

/** A match imported as neither player, and the quiz's answers per day, week and month. */
class ImportWatchedTest {

    @Test
    fun watchedMatchKeepsBothNames() {
        val key = Opponent.watched("Ann", "Bo|b")
        assertTrue(Opponent.isWatched(key))
        assertEquals("Ann" to "Bo/b", Opponent.watchedNames(key))
        assertEquals("Ann vs Bo/b", Opponent.name(key))
        assertEquals("Ann vs Bo/b", Opponent.versus(key))
        assertEquals(EngineKind.PURETD, Opponent.engine(key))
        assertEquals(Elo.START, Opponent.rating(key), 0.0)
    }

    @Test
    fun otherMatchesAreNotWatched() {
        val key = Opponent.imported("Bob")
        assertFalse(Opponent.isWatched(key))
        assertNull(Opponent.watchedNames(key))
        assertEquals("vs Bob", Opponent.versus(key))
    }

    private val zone = ZoneOffset.UTC
    private fun at(day: String) = LocalDate.parse(day).atTime(12, 0).toInstant(zone).toEpochMilli()
    private fun answers(vararg days: String) = days.map { QuizAnswer(at(it), 1, QuizAnswer.Verdict.RIGHT, 0f, cube = false, match = false) }
    private fun buckets(unit: QuizBucket, count: Int, vararg days: String) =
        QuizStats.buckets(answers(*days), unit, count, now = at("2026-12-12"), zone = zone, weekStart = DayOfWeek.MONDAY)

    @Test
    fun daysWithoutAnswersAreShown() {
        val b = buckets(QuizBucket.DAY, 7, "2026-12-12", "2026-12-12", "2026-12-09", "2026-11-01")
        assertEquals(LocalDate.parse("2026-12-06") to 0, b.first())
        assertEquals(listOf(0, 0, 0, 1, 0, 0, 2), b.map { it.second })
    }

    @Test
    fun weeksAndMonths() {
        // 2026-12-12 is a Saturday: its week began on Monday the 7th.
        val weeks = buckets(QuizBucket.WEEK, 3, "2026-12-07", "2026-12-06", "2026-11-23")
        assertEquals(listOf("2026-11-23", "2026-11-30", "2026-12-07").map(LocalDate::parse), weeks.map { it.first })
        assertEquals(listOf(1, 1, 1), weeks.map { it.second })
        val months = buckets(QuizBucket.MONTH, 3, "2026-12-01", "2026-10-31", "2026-09-30")
        assertEquals(listOf("2026-10-01", "2026-11-01", "2026-12-01").map(LocalDate::parse), months.map { it.first })
        assertEquals(listOf(1, 0, 1), months.map { it.second })
    }
}
