package com.boldblot.backgammonplyground.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilesTest {
    @Test
    fun normalizeAndAliasMatching() {
        assertEquals("mat tunkiel", Profiles.normalize("  Mat   Tunkiel  "))
        val p = PlayerProfile(id = "u1", name = "Mat", aliases = listOf("mtunkiel"), isMe = true)
        assertEquals(p, Profiles.profileOf("MTUNKIEL", listOf(p)))
        assertEquals("name:alice", Profiles.profileOf("Alice", listOf(p)).id)
        assertTrue(Profiles.isMeName("mtunkiel", listOf(p), "Other"))
        assertFalse(Profiles.isMeName("Other", listOf(p), "Other"))
        assertTrue(Profiles.isMeName("alice", emptyList(), "Alice"))
    }

    @Test
    fun sidesForComputerImportedAndWatchedMatches() {
        val (c0, c1) = Profiles.sides(Opponent.key(CpuLevel.EXPERT, null), imported = false, me = "Mat")
        assertEquals("Mat", c0)
        assertNull(c1)

        val (i0, i1) = Profiles.sides(Opponent.imported("Bob"), imported = true, me = "Mat")
        assertEquals("Mat", i0)
        assertEquals("Bob", i1)

        val (w0, w1) = Profiles.sides(Opponent.watched("Alice", "Bob"), imported = true, me = "Mat")
        assertEquals("Alice", w0)
        assertEquals("Bob", w1)
    }

    @Test
    fun editMergeAndTombstoneRemove() {
        var list = listOf(
            PlayerProfile("p1", "Mat", aliases = listOf("m"), isMe = true),
            PlayerProfile("p2", "mtunkiel"),
        )
        list = Profiles.merge(list, "p1", "Mat", list[1])
        val p1 = list.first { it.id == "p1" }
        val p2 = list.first { it.id == "p2" }
        assertTrue(p1.aliases.contains("mtunkiel"))
        assertTrue(p2.isRemoved)
        assertTrue(p1.isMe)

        list = Profiles.remove(list, "p1")
        assertTrue(list.first { it.id == "p1" }.isRemoved)
    }

    @Test
    fun importDefaultRecognizesMeAlias() {
        val stored = listOf(PlayerProfile("u1", "Mat", aliases = listOf("mtunkiel"), isMe = true))
        assertEquals(1 to true, Profiles.pickDefaultIndex(listOf("Bob", "mtunkiel"), stored, "Player", 0))
        assertEquals(0 to false, Profiles.pickDefaultIndex(listOf("Bob", "Carol"), stored, "Player", 0))
        assertEquals("mtunkiel" to true, Profiles.pickDefaultName(listOf("Bob", "mtunkiel"), "Bob", stored, "Player"))
    }

    @Test
    fun ratingsReplayTogetherAndSkipMoneyAndSelfMatches() {
        val stored = listOf(PlayerProfile("me", "Mat", aliases = listOf("mtunkiel"), isMe = true))
        val matches = listOf(
            // Played vs computer (fixed rating)
            RatingMatch(1, playedAt = 100, length = 7, winner = Player.HUMAN, cpuLevel = Opponent.key(CpuLevel.EXPERT, null), imported = false),
            // Watched: Bob beats Carol (both start at 1500, move oppositely)
            RatingMatch(2, playedAt = 200, length = 5, winner = Player.HUMAN, cpuLevel = Opponent.watched("Bob", "Carol"), imported = true),
            // Money session: skipped
            RatingMatch(3, playedAt = 300, length = 0, winner = Player.HUMAN, cpuLevel = Opponent.watched("Bob", "Carol"), imported = true),
            // Self match via alias: skipped
            RatingMatch(4, playedAt = 400, length = 5, winner = Player.HUMAN, cpuLevel = Opponent.watched("Mat", "mtunkiel"), imported = true),
            // Carol beats Bob after Bob gained rating
            RatingMatch(5, playedAt = 500, length = 5, winner = Player.CPU, cpuLevel = Opponent.watched("Bob", "Carol"), imported = true),
        )
        val ratings = ProfileRatings.replay(matches, stored, "Mat")
        assertNotNull(ratings["me"])
        assertEquals(1, ratings["me"]!!.history.size) // self-match skipped
        assertEquals(7, ratings["me"]!!.experience)
        assertTrue(ratings["me"]!!.rating > Elo.START)

        val bob = ratings["name:bob"]!!
        val carol = ratings["name:carol"]!!
        assertEquals(2, bob.history.size)
        assertEquals(10, bob.experience)
        assertEquals(2, carol.history.size)
        // After Bob won #2 and Carol won #5, Carol's win against higher-rated Bob gives her > 1500.
        assertTrue(carol.rating > Elo.START)
        assertTrue(bob.rating < Elo.START)
    }
}
