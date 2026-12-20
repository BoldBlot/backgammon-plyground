package com.boldblot.backgammonplyground.ui.board

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoardWithPlayersTest {
    @Test
    fun stripScorePartsFormatsMatchAndUnlimited() {
        assertEquals("3/5" to "2-away", stripScoreParts(3, 1, 5, scoreAway = false))
        assertEquals("" to "2-away", stripScoreParts(3, 1, 5, scoreAway = true))
        assertEquals("+2" to "", stripScoreParts(5, 3, 0, scoreAway = false))
        assertEquals("-2" to "", stripScoreParts(3, 5, 0, scoreAway = true))
        assertEquals("0" to "", stripScoreParts(2, 2, 0, scoreAway = false))
    }

    @Test
    fun stripMatchTagIdentifiesCrawfordAndPostCrawford() {
        assertNull(stripMatchTag(0, 0, 0, crawford = false))
        assertNull(stripMatchTag(5, 2, 2, crawford = false))
        assertEquals("Crawford", stripMatchTag(5, 4, 2, crawford = true))
        assertEquals("Post-Crawford", stripMatchTag(5, 4, 2, crawford = false))
    }

    @Test
    fun shortPlayerNameTruncatesLongNames() {
        assertEquals("Alice", shortPlayerName("Alice", 10))
        assertEquals("1234567890", shortPlayerName("1234567890", 10))
        assertEquals("123456789…", shortPlayerName("12345678901234567890", 10))
        assertEquals("Player", shortPlayerName("   ", 10))
    }
}
