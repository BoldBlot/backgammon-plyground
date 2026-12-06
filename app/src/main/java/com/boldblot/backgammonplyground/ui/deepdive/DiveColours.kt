package com.boldblot.backgammonplyground.ui.deepdive

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.boldblot.backgammonplyground.core.DeepDive
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.data.DivePalette

/** Double, as against No double: a warm yellow (the standard palette's), with dark text on it. */
val DoubleYellow = Color(0xFFFFBE26)

/**
 * The colours of the deep dive: the four colour slots (chart lines, arrows, highlights, legend, grid), the fifth,
 * "too good to double" on the cube grid, and the sixth, Double (as against No double): a yellow in every palette,
 * a colour of its own in the sets for colour blindness and in Custom.
 */
data class DiveColours(val plays: List<Color>, val tooGood: Color, val double: Color = DoubleYellow) {
    /** Cube actions always in the same colours: no double = slot 1, (double,) take = slot 2, (double,) pass = slot 3, double = the sixth colour. */
    fun cube(kind: DecisionKind): Color = when (kind) {
        DecisionKind.NO_DOUBLE -> plays[0]
        DecisionKind.TAKE, DecisionKind.BEAVER -> plays[1]
        DecisionKind.PASS -> plays[2]
        DecisionKind.DOUBLE -> double
        else -> plays[3]
    }

    /** The cube actions' colours on the grid: the slots' colours, too good, beaver as slot 4. */
    fun cubeBest(b: DeepDive.CubeBest): Color = when (b) {
        DeepDive.CubeBest.NO_DOUBLE -> plays[0]
        DeepDive.CubeBest.DOUBLE_TAKE -> plays[1]
        DeepDive.CubeBest.DOUBLE_PASS -> plays[2]
        DeepDive.CubeBest.TOO_GOOD -> tooGood
        DeepDive.CubeBest.DOUBLE_BEAVER, DeepDive.CubeBest.BEAVER -> plays[3]
        DeepDive.CubeBest.DOUBLE -> double
        DeepDive.CubeBest.TAKE -> plays[1]
        DeepDive.CubeBest.PASS -> plays[2]
    }

    /** The six colours in the order they are stored: plays 1-4, too good, double. */
    val all: List<Color> get() = plays + tooGood + double

    companion object {
        val STANDARD = of(0xFF1E88E5, 0xFFF4511E, 0xFF8E24AA, 0xFF00897B, 0xFF43A047, 0xFFFFBE26)

        /** Okabe-Ito: told apart by people with protanopia or deuteranopia (red-green colour blindness). */
        val RED_GREEN = of(0xFF0072B2, 0xFFE69F00, 0xFFCC79A7, 0xFF56B4E9, 0xFF009E73, 0xFFF0E442)

        /** Paul Tol's bright and vibrant colours, picked for tritanopia (blue-yellow colour blindness): they differ in lightness too. */
        val BLUE_YELLOW = of(0xFFCC3311, 0xFF009988, 0xFF33BBEE, 0xFF882255, 0xFFEE7733, 0xFFCCBB44)

        private fun of(a: Long, b: Long, c: Long, d: Long, tooGood: Long, double: Long) =
            DiveColours(listOf(Color(a), Color(b), Color(c), Color(d)), Color(tooGood), Color(double))

        /** The palette's colours; with Custom, [custom] ("AARRGGBB" x5 separated by commas; a missing one is the standard colour). */
        fun of(palette: DivePalette, custom: String): DiveColours = when (palette) {
            DivePalette.STANDARD -> STANDARD
            DivePalette.RED_GREEN -> RED_GREEN
            DivePalette.BLUE_YELLOW -> BLUE_YELLOW
            DivePalette.CUSTOM -> parse(custom)
        }

        /** Texts saved with five colours (before Double had its own) get the standard yellow for the sixth. */
        fun parse(text: String): DiveColours {
            val got = text.split(',').map { it.trim().toLongOrNull(16)?.let { v -> Color((v or 0xFF000000L).toInt()) } }
            val std = STANDARD.all
            val all = List(6) { got.getOrNull(it) ?: std[it] }
            return DiveColours(all.take(4), all[4], all[5])
        }

        /** [colours] as the text [parse] reads. */
        fun encode(colours: List<Color>): String = colours.joinToString(",") { "%08X".format(it.toArgb()) }
    }
}
