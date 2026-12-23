package com.boldblot.backgammonplyground.ui.theme

import androidx.compose.ui.graphics.Color
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.data.SeverityPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SeverityColoursTest {
    private val dark = Color(0xFF25282A)
    private val light = Color(0xFFF7F6F3)

    @Test
    fun everyChosenColourCanBeReadAsText() {
        val hard = SeverityColours.of(SeverityPalette.CUSTOM, "FFFFFF,000000,0000FF")
        for (c in listOf(SeverityColours.XG, SeverityColours.GNU, hard)) for (s in Severity.entries) {
            assertTrue("$s on light", contrast(c.of(s).light, light) >= 4.5f)
            assertTrue("$s on dark", contrast(c.of(s).dark, dark) >= 4.5f)
        }
    }

    @Test
    fun theTextInAPillCanBeReadOnIt() {
        val before = Quality.colours
        try {
            for (c in listOf(SeverityColours.XG, SeverityColours.GNU, SeverityColours.of(SeverityPalette.CUSTOM, "FFFFFF,000000,00FF00"))) {
                Quality.colours = c
                for (s in Severity.entries) {
                    val pill = androidx.compose.ui.graphics.lerp(dark, c.of(s).board, 0.51f)
                    assertTrue("$s", contrast(pillInk(s, 0.30f), pill) >= 4.4f)
                }
            }
        } finally {
            Quality.colours = before
        }
    }

    @Test
    fun noPresetGivesTwoLevelsTheSameColour() {
        for (c in listOf(SeverityColours.PLYGROUND, SeverityColours.XG, SeverityColours.GNU)) assertEquals(4, Severity.entries.map { c.of(it).board }.toSet().size)
    }

    @Test
    fun customColoursAreKeptAndMissingOnesAreTheAppsOwn() {
        val mine = listOf(Color(0xFF112233), Color(0xFF445566), Color(0xFFABCDEF))
        val text = SeverityColours.encode(mine)
        assertEquals("112233,445566,ABCDEF", text)
        assertEquals(mine, SeverityColours.of(SeverityPalette.CUSTOM, text).chosen)
        assertEquals(SeverityColours.PLYGROUND, SeverityColours.of(SeverityPalette.CUSTOM, ""))
        assertEquals(SeverityColours.PLYGROUND.blunder, SeverityColours.of(SeverityPalette.CUSTOM, "112233,445566").blunder)
    }
}
