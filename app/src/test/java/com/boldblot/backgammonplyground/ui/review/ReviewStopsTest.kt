package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.core.Board
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.GameState
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.ReviewStopLevel
import com.boldblot.backgammonplyground.data.ReviewStopPlayer
import com.boldblot.backgammonplyground.data.ReviewStopType
import com.boldblot.backgammonplyground.data.Settings
import org.junit.Assert.assertEquals
import org.junit.Test

/** What Previous and Next stop at in the review. */
class ReviewStopsTest {

    private fun d(player: Int, kind: DecisionKind, error: Float) =
        DecisionRecord(player = player, kind = kind, board = Board.INITIAL, cube = CubeState(), score = listOf(0, 0), crawford = false, error = error, counted = true)

    private val game = GameState(
        decisions = listOf(
            d(Player.HUMAN, DecisionKind.CHECKER, 0f),
            d(Player.HUMAN, DecisionKind.CHECKER, 0.03f), // 1: my checker error
            d(Player.CPU, DecisionKind.CHECKER, 0.2f), // 2: the computer's blunder
            d(Player.HUMAN, DecisionKind.DOUBLE, 0.2f), // 3: my cube blunder
        ),
    )

    private fun stops(settings: Settings): List<Int> {
        val entity = GameEntity(matchId = 1, number = 1, finishedAt = 0, winner = 0, winType = "SINGLE", points = 1, summary = "", record = "", scoreBeforeHuman = 0, scoreBeforeCpu = 0)
        var st = ReviewState(loading = false, games = listOf(entity to game), settings = settings)
        val out = ArrayList<Int>()
        while (true) {
            val (_, pos) = st.nextMistake ?: return out
            out += st.decisions[pos].index
            st = st.copy(position = pos)
        }
    }

    @Test
    fun defaultsAreMyErrorsAndBlunders() = assertEquals(listOf(1, 3), stops(Settings()))

    @Test
    fun levelPlayerAndType() {
        assertEquals(listOf(3), stops(Settings(reviewStopLevel = ReviewStopLevel.BLUNDER)))
        assertEquals(listOf(2), stops(Settings(reviewStopPlayer = ReviewStopPlayer.COMPUTER)))
        assertEquals(listOf(1, 2, 3), stops(Settings(reviewStopPlayer = ReviewStopPlayer.BOTH)))
        assertEquals(listOf(1), stops(Settings(reviewStopType = ReviewStopType.CHECKER)))
        assertEquals(listOf(3), stops(Settings(reviewStopType = ReviewStopType.CUBE)))
    }
}
