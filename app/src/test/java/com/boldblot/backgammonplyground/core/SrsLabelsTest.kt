package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.core.Fsrs.CardState
import com.boldblot.backgammonplyground.core.Fsrs.Memory
import com.boldblot.backgammonplyground.core.Fsrs.Rating
import com.boldblot.backgammonplyground.core.Fsrs.Review
import com.boldblot.backgammonplyground.data.PositionsRepository
import com.boldblot.backgammonplyground.data.PositionsSort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** The grade and FSRS state labels (0.11.2): worked out from the quiz answers, never stored. */
class SrsLabelsTest {
    private val utc = ZoneId.of("UTC")
    private val t0 = 1_767_268_800_000L // 2026-01-01 12:00 UTC
    private val hour = 3_600_000L
    private val day = 24 * hour
    private val rules = Labels.SrsRules(retention = 0.88, masteredDays = 90, leechLapses = 4)

    @Test
    fun neverAnsweredIsNew() {
        assertEquals(setOf(AutoLabel.SRS_NEW), Labels.srs(null, rules, t0, utc))
        assertEquals(emptySet<AutoLabel>(), Labels.srs(null, null, t0, utc))
        // Quiz counts from before answers were kept: not new, and nothing FSRS can say.
        assertEquals(emptySet<AutoLabel>(), Labels.srs(null, rules, t0, utc, counted = true))
    }

    @Test
    fun gradeIsTheLastAnswersAndTheOverrideWins() {
        val reviews = listOf(
            Review(t0, "RIGHT", auto = Rating.GOOD),
            Review(t0 + 5 * day, "WRONG", auto = Rating.AGAIN),
        )
        assertEquals(Rating.AGAIN, Fsrs.memory(reviews, utc)!!.grade)
        // In any order: the last by time counts.
        assertEquals(Rating.AGAIN, Fsrs.memory(reviews.reversed(), utc)!!.grade)
        val overridden = reviews.dropLast(1) + reviews.last().copy(override = Rating.EASY)
        assertEquals(Rating.EASY, Fsrs.memory(overridden, utc)!!.grade)
        assertNull(Fsrs.memory(emptyList(), utc))
    }

    @Test
    fun againIsDueTheNextDay() {
        val m = Fsrs.memory(listOf(Review(t0, "WRONG", auto = Rating.AGAIN)), utc)!!
        val sameDay = Labels.srs(m, rules, t0 + 2 * hour, utc)
        assertEquals(setOf(AutoLabel.GRADE_AGAIN), sameDay)
        val later = Labels.srs(m, rules, t0 + 2 * day, utc)
        assertEquals(setOf(AutoLabel.GRADE_AGAIN, AutoLabel.SRS_DUE), later)
    }

    @Test
    fun masteredAndLeech() {
        val long = CardState(s = 200.0, d = 5.0, first = t0 - 300 * day, last = t0, reps = 6, lapses = 0)
        assertEquals(setOf(AutoLabel.GRADE_GOOD, AutoLabel.SRS_MASTERED), Labels.srs(Memory(long, Rating.GOOD), rules, t0 + hour, utc))
        val leech = CardState(s = 1.0, d = 8.0, first = t0 - 30 * day, last = t0, reps = 9, lapses = 4, lastLapse = t0)
        assertEquals(setOf(AutoLabel.GRADE_HARD, AutoLabel.SRS_LEECH), Labels.srs(Memory(leech, Rating.HARD), rules, t0 + hour, utc))
    }

    @Test
    fun fsrsOffGivesTheGradeOnly() {
        val m = Fsrs.memory(listOf(Review(t0, "RIGHT", auto = Rating.EASY)), utc)!!
        assertEquals(setOf(AutoLabel.GRADE_EASY), Labels.srs(m, null, t0 + 30 * day, utc))
    }

    @Test
    fun derivedLabelsAreNeverStored() {
        val keys = setOf(AutoLabel.RACE.name, AutoLabel.GRADE_EASY.name, AutoLabel.SRS_DUE.name, AutoLabel.IMPROVED.name)
        assertEquals(setOf(AutoLabel.RACE.name), PositionsRepository.storedLabels(PositionsRepository.encodeLabels(keys)))
        assertTrue(Labels.isQuizDerived(AutoLabel.SRS_LEECH.name))
        assertTrue(Labels.isSrs(AutoLabel.GRADE_HARD.name))
        assertFalse(Labels.isSrs(AutoLabel.IMPROVED.name))
        assertFalse(Labels.isQuizDerived(AutoLabel.RACE.name))
        assertEquals(Rating.HARD, Labels.grade(setOf(AutoLabel.RACE.name, AutoLabel.GRADE_HARD.name)))
        assertNull(Labels.grade(setOf(AutoLabel.RACE.name)))
    }

    @Test
    fun againFirstSortKeepsTheOrderWithinAGradeAndPutsUnansweredLast() {
        // Newest first, as stored: (name, grade).
        val all = listOf("a" to 4, "b" to null, "c" to 1, "d" to 3, "e" to 1, "f" to 2)
        val sorted = PositionsSort.GRADE_AGAIN.sort(all, error = { null }, balance = { 0 }, answered = { true }, grade = { it.second })
        assertEquals(listOf("c", "e", "f", "d", "a", "b"), sorted.map { it.first })
    }

    @Test
    fun tenThousandPositionsReplayQuickly() {
        val reviews = (1..10_000).map { id ->
            id to (0 until 10).map { k ->
                Review(t0 + (k * 3L + id % 5) * day, if ((id + k) % 4 == 0) "WRONG" else "RIGHT", auto = if ((id + k) % 4 == 0) Rating.AGAIN else Rating.GOOD)
            }
        }
        val start = System.nanoTime()
        val labels = reviews.associate { (id, l) -> id to Labels.srs(Fsrs.memory(l, utc), rules, t0 + 60 * day, utc) }
        val ms = (System.nanoTime() - start) / 1_000_000
        println("10,000 positions x 10 answers: grades and states in $ms ms")
        assertEquals(10_000, labels.size)
        assertTrue("took $ms ms", ms < 5_000)
    }
}
