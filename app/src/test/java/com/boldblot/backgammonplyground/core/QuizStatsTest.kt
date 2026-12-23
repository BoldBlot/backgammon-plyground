package com.boldblot.backgammonplyground.core

import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class QuizStatsTest {
    private val zone: ZoneId = ZoneOffset.UTC
    private val day = 86_400_000L
    private val t0 = 20_000L * day // midnight UTC, an epoch day

    private fun a(dayOffset: Int, id: Long, v: QuizAnswer.Verdict, cube: Boolean = false, match: Boolean = true, err: Float = 0f) =
        QuizAnswer(t0 + dayOffset * day + 1000, id, v, err, cube, match)

    private val R = QuizAnswer.Verdict.RIGHT
    private val W = QuizAnswer.Verdict.WRONG
    private val N = QuizAnswer.Verdict.NEUTRAL

    @Test fun tallies_and_rates() {
        val all = listOf(a(0, 1, R), a(0, 2, W, cube = true, err = 0.1f), a(1, 1, N, match = false), a(1, 3, R, match = false))
        val r = QuizStats.report(all, emptyList(), 0, now = t0 + 1 * day + 5000, zone = zone)
        assertEquals(4, r.total.answered)
        assertEquals(2, r.total.right)
        assertEquals(1, r.total.neutral)
        assertEquals(1, r.total.wrong)
        assertEquals(0.5, r.total.rate)
        assertEquals(1, r.cube.answered)
        assertEquals(2, r.money.answered)
        assertEquals(0.025, r.averageError!!, 1e-9)
        assertEquals(2, r.days.size)
    }

    @Test fun a_time_out_is_missed_but_not_in_the_average_error() {
        val out = a(0, 2, W).copy(timedOut = true)
        val r = QuizStats.report(listOf(a(0, 1, W, err = 0.2f), out), emptyList(), 0, now = t0 + 5000, zone = zone)
        assertEquals(2, r.total.wrong)
        assertEquals(0.2, r.averageError!!, 1e-7)
        assertNull(QuizStats.report(listOf(out), emptyList(), 0, now = t0 + 5000, zone = zone).averageError)
    }

    @Test fun empty_has_no_rate() {
        val r = QuizStats.report(emptyList(), emptyList(), 0, now = t0, zone = zone)
        assertNull(r.total.rate)
        assertNull(r.averageError)
        assertEquals(0 to 0, QuizStats.streaks(emptySet(), 5))
    }

    @Test fun since_filters_but_streak_counts_all() {
        val all = listOf(a(0, 1, R), a(1, 1, R), a(2, 1, W))
        val r = QuizStats.report(all, emptyList(), since = t0 + 2 * day, now = t0 + 2 * day + 5000, zone = zone)
        assertEquals(1, r.total.answered)
        assertEquals(3, r.streak)
        assertEquals(3, r.bestStreak)
    }

    @Test fun streak_runs_through_yesterday_and_breaks_on_a_gap() {
        assertEquals(2 to 3, QuizStats.streaks(setOf(1L, 2L, 3L, 7L, 8L), today = 9L))
        assertEquals(0 to 3, QuizStats.streaks(setOf(1L, 2L, 3L), today = 9L))
        assertEquals(1 to 1, QuizStats.streaks(setOf(9L), today = 9L))
    }

    @Test fun folders_need_three_answers_and_sort_worst_first() {
        val all = (1..3).map { a(0, 1, W) } + (1..3).map { a(0, 2, R) } + listOf(a(0, 3, W))
        val r = QuizStats.report(all, listOf(1L to "Hard", 2L to "Easy", 3L to "Few"), 0, now = t0 + 5000, zone = zone)
        assertEquals(listOf("Hard", "Easy"), r.folders.map { it.name })
    }

    @Test fun missed_most_first() {
        val all = listOf(a(0, 1, W), a(0, 1, W), a(0, 2, W), a(0, 2, R), a(0, 3, R))
        val r = QuizStats.report(all, emptyList(), 0, now = t0 + 5000, zone = zone)
        assertEquals(listOf(1L, 2L), r.missed.map { it.positionId })
        assertEquals(2, r.missed[0].missed)
    }

    @Test fun hardest_labels_count_the_library_and_the_quiz_separately() {
        // Position 1 and 2 carry "Race"; 3 carries "Cube". Race answers: 3 wrong, 1 right; Cube: 3 right.
        val labels = listOf(1L to setOf("RACE", "IMPROVED", "id:AB1"), 2L to setOf("RACE"), 3L to setOf("CUBE"), 4L to setOf("RACE"))
        val all = listOf(a(0, 1, W), a(0, 1, W), a(0, 2, W), a(0, 2, R)) + (1..3).map { a(0, 3, R) }
        val r = QuizStats.report(all, emptyList(), 0, now = t0 + 5000, zone = zone, labels = labels)
        assertEquals(listOf("RACE", "CUBE"), r.labels.map { it.label })
        assertEquals(3, r.labels[0].inLibrary)
        assertEquals(4, r.labels[0].tally.answered)
        assertEquals(1, r.labels[1].inLibrary)
        // Trend labels and ID tags are not listed.
        assertEquals(false, r.labels.any { it.label == "IMPROVED" || it.label.startsWith("id:") })
    }

    @Test fun folders_carry_their_id() {
        val all = (1..3).map { a(0, 1, W) }
        val r = QuizStats.report(all, listOf(1L to "Hard"), 0, now = t0 + 5000, zone = zone, folderIds = mapOf("Hard" to 7L))
        assertEquals(7L, r.folders.single().id)
    }

    @Test fun rolling_average_over_the_last_answers() {
        val R = QuizAnswer.Verdict.RIGHT; val W = QuizAnswer.Verdict.WRONG
        val list = listOf(R, W, R, R, W).mapIndexed { i, v -> QuizAnswer(i.toLong(), i.toLong(), v, 0f, false, false) }
        val r = QuizStats.rolling(list, 2)
        assertEquals(listOf(1, 2, 3, 4), r.map { it.first })
        assertEquals(listOf(0.5, 0.5, 1.0, 0.5), r.map { it.second })
        assertEquals(emptyList<Pair<Int, Double>>(), QuizStats.rolling(list, 6))
    }

    @Test fun rolling_error_over_the_last_answers() {
        val list = listOf(0.0f, 0.04f, 0.02f).mapIndexed { i, e -> QuizAnswer(i.toLong(), i.toLong(), QuizAnswer.Verdict.NEUTRAL, e, false, false) }
        val r = QuizStats.rollingError(list, 2)
        assertEquals(listOf(1, 2), r.map { it.first })
        assertEquals(0.02, r[0].second, 1e-6)
        assertEquals(0.03, r[1].second, 1e-6)
    }

    @Test fun forStats_skips_repeats_when_countRepeats_is_off() {
        val all = listOf(
            a(0, 1, W, err = 0.2f),
            a(0, 1, R, err = 0f).copy(repeat = true),
            a(0, 2, R, err = 0f),
        )
        val filteredOff = QuizStats.forStats(all, countRepeats = false)
        assertEquals(2, filteredOff.size)
        val reportOff = QuizStats.report(filteredOff, emptyList(), 0, now = t0 + 5000, zone = zone)
        assertEquals(2, reportOff.total.answered)
        assertEquals(1, reportOff.total.right)
        assertEquals(1, reportOff.total.wrong)
        assertEquals(0.1, reportOff.averageError!!, 1e-7)

        val filteredOn = QuizStats.forStats(all, countRepeats = true)
        assertEquals(3, filteredOn.size)
        val reportOn = QuizStats.report(filteredOn, emptyList(), 0, now = t0 + 5000, zone = zone)
        assertEquals(3, reportOn.total.answered)
        assertEquals(2, reportOn.total.right)
        assertEquals(1, reportOn.total.wrong)
    }

    // ---- the labels at the end of a quiz ----

    private val labels = mapOf(1L to setOf("RACE", "CUBE"), 2L to setOf("CONTACT", "CUBE"), 3L to setOf("RACE", "IMPROVED"))

    @Test fun a_quiz_moves_its_labels_shares() {
        // Before: race 1 of 2, contact 1 of 1. The quiz: race right, contact missed.
        val all = listOf(a(0, 1, R), a(0, 3, W), a(0, 2, R), a(5, 1, R), a(5, 2, W))
        val r = QuizStats.labelReport(all, since = t0 + 5 * day, labels = labels)
        val by = r.changes.associateBy { it.label }
        assertEquals(setOf("RACE", "CONTACT", "CUBE"), by.keys)
        assertEquals(QuizTally(1, 1), by.getValue("RACE").quiz)
        assertEquals(2.0 / 3 - 0.5, by.getValue("RACE").change!!, 1e-9)
        assertEquals(-0.5, by.getValue("CONTACT").change!!, 1e-9)
        // Cube: 2 of 2 before, 3 of 4 after.
        assertEquals(-0.25, by.getValue("CUBE").change!!, 1e-9)
    }

    @Test fun a_label_answered_for_the_first_time_has_no_change() {
        val r = QuizStats.labelReport(listOf(a(5, 1, R)), since = t0 + 5 * day, labels = labels)
        assertNull(r.changes.first { it.label == "RACE" }.change)
    }

    @Test fun labels_not_in_the_quiz_and_hidden_ones_are_left_out() {
        val all = listOf(a(0, 2, R), a(5, 1, R))
        val r = QuizStats.labelReport(all, since = t0 + 5 * day, labels = labels, shown = { it != "CUBE" })
        assertEquals(listOf("RACE"), r.changes.map { it.label })
    }

    @Test fun strong_and_weak_labels_stand_on_either_side_of_the_whole() {
        val all = (0..3).map { a(it, 1, R) } + (0..3).map { a(it, 2, W) }
        val r = QuizStats.labelReport(all, since = t0 + 3 * day, labels = labels)
        assertEquals(0.5, r.overall.rate!!, 1e-9)
        assertEquals(listOf("CONTACT"), r.weak.map { it.first })
        assertEquals(listOf("RACE"), r.strong.map { it.first })
    }

    @Test fun a_quiz_not_kept_shows_its_own_labels_and_changes_nothing() {
        val all = (0..3).map { a(it, 1, R) }
        val r = QuizStats.labelReport(all, since = Long.MAX_VALUE, labels = labels, apart = listOf(a(9, 0, W)), apartLabels = mapOf(0L to setOf("CONTACT")))
        assertEquals(listOf("CONTACT"), r.changes.map { it.label })
        assertEquals(1, r.changes.single().quiz.wrong)
        assertNull(r.changes.single().change)
        assertEquals(4, r.overall.answered)
    }
}
