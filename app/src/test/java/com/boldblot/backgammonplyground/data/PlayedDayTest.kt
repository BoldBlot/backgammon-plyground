package com.boldblot.backgammonplyground.data

import com.boldblot.backgammonplyground.MAX_FONT_SCALE
import com.boldblot.backgammonplyground.cappedFontScale
import com.boldblot.backgammonplyground.data.sync.Field
import com.boldblot.backgammonplyground.data.sync.SyncSql
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class PlayedDayTest {
    private val zone = ZoneId.of("America/Vancouver")
    private val day = LocalDate.of(2025, 10, 9)

    @Test
    fun aDayPickedIsThatDayWhereTheUserIs() {
        val at = playedAtOn(day, null, zone)!!
        assertEquals(day, dayOf(at, zone))
        assertEquals("the same day keeps its time", at + 3_600_000, playedAtOn(day, at + 3_600_000, zone))
        assertEquals(day.plusDays(1), dayOf(playedAtOn(day.plusDays(1), at, zone)!!, zone))
        assertNull("not known", playedAtOn(null, at, zone))
    }

    @Test
    fun theDaySyncsByATimeOfItsOwn() {
        val trigger = SyncSql.onOpen.single { it.startsWith("CREATE TRIGGER sync_matches_${Field.PLAYED} ") }
        assertTrue(trigger, "UPDATE OF playedAt ON matches" in trigger)
        val body = SyncSql.onOpen.single { it.startsWith("CREATE TRIGGER sync_matches_${Field.BODY} ") }
        assertTrue("a new date is no newer analysis", "playedAt" !in body)
    }

    @Test
    fun largeFontsAreLimitedAndTheOthersLeftAlone() {
        assertNull(cappedFontScale(0.85f))
        assertNull(cappedFontScale(1f))
        assertNull(cappedFontScale(MAX_FONT_SCALE))
        assertEquals(MAX_FONT_SCALE, cappedFontScale(1.3f))
        assertEquals(MAX_FONT_SCALE, cappedFontScale(2f))
    }
}
