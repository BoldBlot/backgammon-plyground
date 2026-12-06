package com.boldblot.backgammonplyground.ui.deepdive

import androidx.compose.ui.graphics.Color
import com.boldblot.backgammonplyground.core.DeepDive.CubeBest
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.data.DivePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DiveColoursTest {
    @Test fun everyPaletteHasSixColoursAndDoubleIsItsOwn() {
        for (p in DivePalette.entries) {
            val c = DiveColours.of(p, "")
            assertEquals("$p", 6, c.all.size)
            assertEquals("$p: Double is the sixth colour", c.double, c.cubeBest(CubeBest.DOUBLE))
            assertEquals("$p", c.double, c.cube(DecisionKind.DOUBLE))
            // Double must not be confused with the colours it appears beside.
            assertNotEquals("$p", c.plays[0], c.double)
        }
        assertEquals(DoubleYellow, DiveColours.STANDARD.double)
    }

    @Test fun customColoursSavedWithFiveColoursGetTheStandardYellow() {
        val five = DiveColours.encode(DiveColours.RED_GREEN.all.take(5))
        val c = DiveColours.parse(five)
        assertEquals(DiveColours.RED_GREEN.plays, c.plays)
        assertEquals(DiveColours.RED_GREEN.tooGood, c.tooGood)
        assertEquals(DoubleYellow, c.double)
    }

    @Test fun theSixthColourIsKeptByCustom() {
        val mine = DiveColours.STANDARD.all.toMutableList().also { it[5] = Color(0xFF123456) }
        val c = DiveColours.of(DivePalette.CUSTOM, DiveColours.encode(mine))
        assertEquals(Color(0xFF123456), c.double)
        assertEquals(Color(0xFF123456), c.cubeBest(CubeBest.DOUBLE))
    }
}
