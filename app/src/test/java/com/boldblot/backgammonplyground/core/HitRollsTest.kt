package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.data.AppJson
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HitRollsTest {
    /**
     * A board with the mover's checkers on [mine] and the other side's on [theirs], both by the mover's point index
     * (0 = the ace point, 24 = the mover's bar).
     */
    private fun board(mine: Map<Int, Int>, theirs: Map<Int, Int>): Board {
        val human = IntArray(25)
        val cpu = IntArray(25)
        for ((i, n) in mine) human[i] = n
        for ((i, n) in theirs) cpu[23 - i] = n
        return Board.fromSides(human, cpu)
    }

    private fun throws(b: Board) = HitRolls.throws(HitRolls.of(b, Player.HUMAN).keys)

    @Test fun the_shot_table_for_one_checker() {
        val expected = listOf(11, 12, 14, 15, 15, 17, 6, 6, 5, 3, 2, 3)
        val got = (1..12).map { d -> throws(board(mapOf(18 to 1), mapOf(18 - d to 1))) }
        assertEquals(expected, got)
    }

    @Test fun a_made_point_in_the_way_blocks_the_doubles_through_it() {
        // A blot 8 pips away with a point made 4 pips away: 4-4 and 2-2 are stopped there, 6-2 and 5-3 go around.
        val hits = HitRolls.of(board(mapOf(18 to 1), mapOf(10 to 1, 14 to 2)), Player.HUMAN)
        assertEquals(setOf(Dice(6, 2), Dice(5, 3)), hits.keys)
    }

    @Test fun entering_from_the_bar_hits() {
        assertEquals(15, throws(board(mapOf(24 to 1), mapOf(20 to 1))))
    }

    @Test fun no_blot_no_hit() {
        assertTrue(HitRolls.of(board(mapOf(18 to 2), mapOf(12 to 2)), Player.HUMAN).isEmpty())
    }

    @Test fun the_play_shown_hits_the_most() {
        val b = board(mapOf(18 to 1), mapOf(15 to 1, 12 to 1))
        val move = HitRolls.of(b, Player.HUMAN).getValue(Dice(3, 3))
        assertEquals(2, b.applyMove(Player.HUMAN, move).bar(Player.CPU))
    }

    @Test fun marks_against_the_hits() {
        val s = HitRolls.score(marked = setOf(Dice(3, 1), Dice(6, 6)), hits = setOf(Dice(3, 1), Dice(2, 1)))
        assertEquals(1, s.found)
        assertEquals(2, s.total)
        assertEquals(listOf(Dice(2, 1)), s.missed)
        assertEquals(listOf(Dice(6, 6)), s.wrong)
    }

    @Test fun answers_stored_before_the_timed_quiz_still_read() {
        val old = AppJson.decodeFromString<MyAnswer>("""{"move":null,"cube":"TAKE","expect":null}""")
        assertEquals(DecisionKind.TAKE, old.cube)
        assertEquals(false, old.timedOut)
        assertEquals(false, old.repeat)
    }

    @Test fun repeat_flag_omitted_when_false_and_round_trips_when_true() {
        val plain = MyAnswer(cube = DecisionKind.TAKE)
        val encodedPlain = AppJson.encodeToString(plain)
        assertEquals(false, encodedPlain.contains("repeat"))
        assertEquals(false, AppJson.decodeFromString<MyAnswer>(encodedPlain).repeat)

        val repeat = MyAnswer(cube = DecisionKind.TAKE, repeat = true)
        val encodedRepeat = AppJson.encodeToString(repeat)
        assertEquals(true, encodedRepeat.contains(""""repeat":true"""))
        assertEquals(true, AppJson.decodeFromString<MyAnswer>(encodedRepeat).repeat)
    }
}
