package com.boldblot.backgammonplyground.data.sync

import java.net.InetAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The merge rules, and what a sync link and address may be. */
class SyncPlanTest {

    private fun row(kind: String, uid: String, vararg times: Pair<String, Long>, live: Boolean = true, key: String = "") =
        RowInfo(kind, uid, live, mapOf(*times), key)

    private fun plan(mine: List<RowInfo>, theirs: List<RowInfo>, offset: Long = 0) = SyncPlan.plan(Manifest(mine), Manifest(theirs), offset)

    @Test
    fun newRowsAndNewerPartsAreFetched() {
        val p = plan(
            mine = listOf(row(Kind.POSITION, "a", Field.NOTE to 10_000), row(Kind.POSITION, "b", Field.NOTE to 90_000)),
            theirs = listOf(row(Kind.POSITION, "a", Field.NOTE to 50_000), row(Kind.POSITION, "b", Field.NOTE to 50_000), row(Kind.MATCH, "m")),
        )
        assertEquals(listOf(Ref(Kind.POSITION, "a"), Ref(Kind.MATCH, "m")), p.fetch)
        assertTrue(p.delete.isEmpty())
    }

    @Test
    fun aNewerGradeOfAnAnswerIsFetched() {
        // The player changed the grade of a quiz answer (0.11.0) on the other device after it had been sent.
        val p = plan(
            mine = listOf(row(Kind.ANSWER, "q")),
            theirs = listOf(row(Kind.ANSWER, "q", Field.BODY to 50_000)),
        )
        assertEquals(listOf(Ref(Kind.ANSWER, "q")), p.fetch)
        assertTrue(plan(listOf(row(Kind.ANSWER, "q", Field.BODY to 90_000)), listOf(row(Kind.ANSWER, "q", Field.BODY to 50_000))).fetch.isEmpty())
    }

    @Test
    fun aClockThatRunsAheadIsAllowedFor() {
        // Their 50 000 is our 20 000: older than ours.
        val p = plan(listOf(row(Kind.POSITION, "a", Field.NOTE to 30_000)), listOf(row(Kind.POSITION, "a", Field.NOTE to 50_000)), offset = 30_000)
        assertTrue(p.fetch.isEmpty())
    }

    @Test
    fun aDeletionWinsUnlessTheRowChangedAfterIt() {
        val gone = row(Kind.POSITION, "a", Field.DELETED to 50_000, live = false)
        assertEquals(listOf(Deletion(gone.ref, 50_000)), plan(listOf(row(Kind.POSITION, "a", Field.NOTE to 10_000)), listOf(gone)).delete)
        assertTrue(plan(listOf(row(Kind.POSITION, "a", Field.NOTE to 90_000)), listOf(gone)).delete.isEmpty())
        // And the other end then takes it back.
        assertEquals(listOf(gone.ref), plan(listOf(gone), listOf(row(Kind.POSITION, "a", Field.NOTE to 90_000))).fetch)
        assertTrue(plan(listOf(gone), listOf(row(Kind.POSITION, "a", Field.NOTE to 10_000))).fetch.isEmpty())
    }

    @Test
    fun aDeletedMatchStaysDeleted() {
        val gone = row(Kind.MATCH, "m", Field.DELETED to 50_000, live = false)
        val changed = row(Kind.MATCH, "m", Field.FAVOURITE to 90_000)
        assertEquals(1, plan(listOf(changed), listOf(gone)).delete.size)
        assertTrue(plan(listOf(gone), listOf(changed)).fetch.isEmpty())
    }

    @Test
    fun whatALimitDroppedIsNeitherSentAsADeletionNorBroughtBack() {
        val dropped = row(Kind.MATCH, "m", Field.DROPPED to 50_000, live = false)
        assertTrue(plan(listOf(row(Kind.MATCH, "m")), listOf(dropped)).delete.isEmpty())
        assertTrue(plan(listOf(dropped), listOf(row(Kind.MATCH, "m", Field.FAVOURITE to 90_000))).fetch.isEmpty())
    }

    @Test
    fun theSameThingOnBothSidesGetsOneId() {
        val mine = Manifest(listOf(row(Kind.POSITION, "zz", key = "xgid"), row(Kind.CATEGORY, "c1", key = "Primes"), row(Kind.LINK, "zz/c1")))
        val theirs = Manifest(listOf(row(Kind.POSITION, "aa", key = "xgid"), row(Kind.CATEGORY, "c0", key = "Primes"), row(Kind.LINK, "aa/c0")))
        val pairs = SyncPlan.pairings(mine, theirs)
        assertEquals(setOf("aa", "c0"), pairs.map { it.uid }.toSet())
        val a = SyncPlan.renamed(mine, pairs.associate { Ref(it.kind, it.mine) to it.uid })
        val b = SyncPlan.renamed(theirs, pairs.associate { Ref(it.kind, it.theirs) to it.uid })
        assertEquals(a.rows.map { it.ref }, b.rows.map { it.ref })
    }

    @Test
    fun labelsNewestListWinsAndFirstTimeBothAreKept() {
        assertEquals(listOf("A", "B"), SyncPlan.prefs(Prefs(listOf("A")), Prefs(listOf("B")), 0).labels)
        assertEquals(listOf("B"), SyncPlan.prefs(Prefs(listOf("A"), 10_000), Prefs(listOf("B"), 90_000), 0).labels)
        assertEquals(listOf("A"), SyncPlan.prefs(Prefs(listOf("A"), 90_000), Prefs(listOf("B"), 10_000), 0).labels)
    }

    @Test
    fun onlyLocalAddressesAndWholeLinksAreTaken() {
        assertTrue(isLocalAddress(InetAddress.getByName("192.168.1.5")))
        assertTrue(isLocalAddress(InetAddress.getByName("169.254.3.4")))
        assertFalse(isLocalAddress(InetAddress.getByName("8.8.8.8")))
        val link = SyncLink(listOf("192.168.1.5"), 47470, SyncLink.newKey(), "id", "A & B")
        assertEquals(link, SyncLink.parse(link.encode()))
        assertNull(SyncLink.parse("https://example.com"))
        assertNull(SyncLink.parse(link.encode().replace("192.168.1.5", "example.com")))
    }

    @Test
    fun profilePrefsMergeByIdAndRespectTimestampsAndSingleMe() {
        val p1 = com.boldblot.backgammonplyground.core.Profiles.encodeOne(
            com.boldblot.backgammonplyground.core.PlayerProfile("a", "Alice", aliases = listOf("ali"), isMe = true),
        )
        val p1Newer = com.boldblot.backgammonplyground.core.Profiles.encodeOne(
            com.boldblot.backgammonplyground.core.PlayerProfile("a", "Alice B", aliases = listOf("ali"), isMe = false),
        )
        val p2 = com.boldblot.backgammonplyground.core.Profiles.encodeOne(
            com.boldblot.backgammonplyground.core.PlayerProfile("b", "Bob", isMe = true),
        )
        val pTomb = com.boldblot.backgammonplyground.core.Profiles.encodeOne(
            com.boldblot.backgammonplyground.core.PlayerProfile("a", "", aliases = emptyList(), isMe = false),
        )

        // Old peer without profile fields keeps local list.
        val oldPeer = SyncPlan.prefs(Prefs(profiles = listOf(p1), profilesAt = 10_000), Prefs(), 0)
        assertEquals(1, oldPeer.profiles.size)

        // Two peers with different profiles keep both, single isMe from newer side.
        val both = SyncPlan.prefs(Prefs(profiles = listOf(p1), profilesAt = 10_000), Prefs(profiles = listOf(p2), profilesAt = 20_000), 0)
        val decodedBoth = both.profiles.mapNotNull { com.boldblot.backgammonplyground.core.Profiles.decodeOne(it) }.associateBy { it.id }
        assertEquals(setOf("a", "b"), decodedBoth.keys)
        assertFalse(decodedBoth["a"]!!.isMe)
        assertTrue(decodedBoth["b"]!!.isMe)

        // Same id edited on both: newer wins.
        val newerWins = SyncPlan.prefs(Prefs(profiles = listOf(p1), profilesAt = 10_000), Prefs(profiles = listOf(p1Newer), profilesAt = 20_000), 0)
        assertEquals("Alice B", com.boldblot.backgammonplyground.core.Profiles.decodeOne(newerWins.profiles.single())!!.name)

        // First sync with both at 0: union.
        val union = SyncPlan.prefs(Prefs(profiles = listOf(p1), profilesAt = 0), Prefs(profiles = listOf(p2), profilesAt = 0), 0)
        assertEquals(2, union.profiles.size)
        assertEquals(0L, union.profilesAt)

        // Newer tombstone beats older live entry.
        val tomb = SyncPlan.prefs(Prefs(profiles = listOf(p1), profilesAt = 10_000), Prefs(profiles = listOf(pTomb), profilesAt = 20_000), 0)
        assertTrue(com.boldblot.backgammonplyground.core.Profiles.decodeOne(tomb.profiles.single())!!.isRemoved)
    }
}
