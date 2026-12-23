package com.boldblot.backgammonplyground.core

import com.boldblot.backgammonplyground.data.AppJson
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeStartTest {
    private fun start(xgid: String, player: Int? = null): MatchState {
        val p = PositionIds.parseXgid(xgid)
        return PracticeStart(PracticeStart.seenBy(p, player ?: PracticeStart.decider(p)), CpuLevel.STRONG, null, EngineKind.PURETD).match(7)
    }

    private val board = "-b----E-C---eE---c-e----B-"

    @Test
    fun withoutDiceItStartsBeforeTheRoll() {
        val m = start("XGID=$board:0:0:1:00:3:2:0:7:10")
        assertEquals(Phase.PRE_ROLL, m.game.phase)
        assertEquals(Player.HUMAN, m.game.turn)
        assertEquals(listOf(3, 2), m.score)
        assertEquals(7, m.rules.length)
        assertFalse(m.crawfordDone)
        assertTrue(m.game.rolls.isEmpty())
        assertEquals("the cube can be turned", true, m.game.mayDouble(m.rules, m.score))
    }

    @Test
    fun theDiceAreRolledAlready() {
        val m = start("XGID=$board:1:1:1:64:0:0:1:0:10")
        assertEquals(Phase.MOVING, m.game.phase)
        assertEquals(Dice(6, 4), m.game.dice)
        assertEquals(1, m.game.rolls.size)
        assertEquals(CubeState(2, Player.HUMAN), m.game.cube)
        assertTrue(m.rules.isMoney && m.rules.jacoby)
    }

    @Test
    fun theOtherPlayersPositionIsTurnedRound() {
        // O to play, with the cube on X's side: O comes to the bottom.
        val p = PositionIds.parseXgid("XGID=-a----E-C---eE---c-e----B-:1:1:-1:31:3:2:0:7:10")
        val m = start("XGID=-a----E-C---eE---c-e----B-:1:1:-1:31:3:2:0:7:10")
        assertEquals(Player.HUMAN, m.game.turn)
        assertEquals(p.board.swapped(), m.game.board)
        assertEquals(CubeState(2, Player.CPU), m.game.cube)
        assertEquals(listOf(2, 3), m.score)
        // As X, waiting for the computer's move.
        val x = start("XGID=-a----E-C---eE---c-e----B-:1:1:-1:31:3:2:0:7:10", Player.HUMAN)
        assertEquals(Player.CPU, x.game.turn)
        assertEquals(p.board, x.game.board)
    }

    @Test
    fun aDoubleOnOfferIsAnsweredOrTakenBack() {
        val taker = start("XGID=$board:0:0:-1:D:0:0:0:5:10")
        assertEquals(Phase.DOUBLED, taker.game.phase)
        assertEquals(Player.CPU, taker.game.turn)
        assertEquals(Player.HUMAN, taker.game.responder)
        val doubler = start("XGID=$board:0:0:-1:D:0:0:0:5:10", Player.CPU)
        assertEquals("the double is the player's to make", Phase.PRE_ROLL, doubler.game.phase)
        assertEquals(Player.HUMAN, doubler.game.turn)
    }

    @Test
    fun theCrawfordGameAndAfter() {
        val c = start("XGID=$board:0:0:1:00:6:2:1:7:10")
        assertTrue(c.game.crawford)
        assertFalse(c.game.mayDouble(c.rules, c.score))
        val after = start("XGID=$board:0:0:1:00:2:6:0:7:10")
        assertFalse(after.game.crawford)
        assertTrue("no second Crawford game", after.crawfordDone)
        assertTrue(after.game.mayDouble(after.rules, after.score))
    }

    @Test
    fun aRaceAndCheckersOnTheBar() {
        val m = start("XGID=aCCBBA------------abcbca--:0:0:1:52:0:0:0:0:10")
        assertEquals(1, m.game.board.bar(Player.CPU))
        assertEquals(Phase.MOVING, m.game.phase)
        assertNull(PracticeStart.problem(PositionIds.parseXgid("XGID=aCCBBA------------abcbca--:0:0:1:52:0:0:0:0:10")))
        assertNotNull(PracticeStart.problem(PositionIds.parseXgid("XGID=-----------------------a--:0:0:1:00:0:0:0:0:10")))
    }

    @Test
    fun theRecordSaysWhereItStartedAndOthersDoNot() {
        val m = start("XGID=-a----E-C---eE---c-e----B-:1:1:1:31:0:0:0:0:10")
        val back = AppJson.decodeFromString<GameState>(AppJson.encodeToString(m.game))
        assertEquals(m.game.board, back.start)
        assertFalse("an ordinary game's record is as before", "\"start\"" in AppJson.encodeToString(GameState()))
        assertNull(AppJson.decodeFromString<GameState>("{}").start)
    }
}
