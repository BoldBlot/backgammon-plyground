package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickScoresTest {
    @Test
    fun unlimitedAndDoubleMatchPoint() {
        for (p in listOf(Player.HUMAN, Player.CPU)) {
            assertEquals(ScoreSetup(), QuickScore.UNLIMITED.setup(11, p))
            assertEquals(ScoreSetup(11, listOf(10, 10)), QuickScore.DMP.setup(11, p))
            assertEquals(ScoreSetup(7, listOf(6, 6)), QuickScore.DMP.setup(0, p))
        }
    }

    @Test
    fun gammonGoIsTwoAwayForThePlayerOnRoll() {
        assertEquals(ScoreSetup(7, listOf(5, 6)), QuickScore.GAMMON_GO.setup(0, Player.HUMAN))
        assertEquals(ScoreSetup(7, listOf(6, 5)), QuickScore.GAMMON_GO.setup(1, Player.CPU))
        assertEquals(ScoreSetup(5, listOf(3, 4)), QuickScore.GAMMON_GO.setup(5, Player.HUMAN))
    }

    @Test
    fun gammonSaveIsOneAwayForThePlayerOnRoll() {
        assertEquals(ScoreSetup(7, listOf(6, 5)), QuickScore.GAMMON_SAVE.setup(0, Player.HUMAN))
        assertEquals(ScoreSetup(3, listOf(1, 2)), QuickScore.GAMMON_SAVE.setup(3, Player.CPU))
        assertEquals(ScoreSetup(2, listOf(1, 0)), QuickScore.GAMMON_SAVE.setup(2, Player.HUMAN))
    }

    @Test
    fun labels() {
        assertEquals("3-away 5-away", ScoreSetup(7, listOf(4, 2)).label(away = true))
        assertEquals("7: 4-2 Cr", ScoreSetup(7, listOf(4, 2), crawford = true).label(away = false))
        assertEquals("Unlimited", ScoreSetup().label(away = true))
    }

    @Test
    fun favouritesKeepAtMostEightAndSurviveBadText() {
        assertEquals(emptyList<ScoreSetup>(), FavouriteScores.decode(""))
        assertEquals(emptyList<ScoreSetup>(), FavouriteScores.decode("not json"))
        assertEquals(listOf(ScoreSetup(5, listOf(1, 2))), FavouriteScores.decode("""[{"length":5,"score":[1,2]},{"length":5,"score":[9,0]},{"length":5,"score":[1]}]"""))
        var list = emptyList<ScoreSetup>()
        for (i in 0 until 10) list = FavouriteScores.add(list, ScoreSetup(15, listOf(i, 0)))
        assertEquals(FavouriteScores.MAX, list.size)
        assertEquals(list, FavouriteScores.add(list, list.first()))
        assertEquals(list, FavouriteScores.decode(FavouriteScores.encode(list)))
    }
}
