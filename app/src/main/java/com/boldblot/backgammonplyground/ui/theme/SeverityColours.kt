package com.boldblot.backgammonplyground.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.data.SeverityPalette

/** One level's colour: as text on a [light] or a [dark] background, and as an arrow or a sign on the [board]. */
data class LevelColour(val light: Color, val dark: Color, val board: Color)

/** The colours of the best play and of the three levels of mistakes, everywhere in the app and in shared pictures. */
data class SeverityColours(val best: LevelColour, val inaccuracy: LevelColour, val error: LevelColour, val blunder: LevelColour) {
    fun of(s: Severity): LevelColour = when (s) {
        Severity.NONE -> best
        Severity.INACCURACY -> inaccuracy
        Severity.ERROR -> error
        Severity.BLUNDER -> blunder
    }

    companion object {
        val PLYGROUND = SeverityColours(
            best = LevelColour(Color(0xFF2E7D32), Color(0xFF81C784), Color(0xFF2ECC71)),
            inaccuracy = LevelColour(Color(0xFF8D6E00), Color(0xFFFFE082), Color(0xFFFFE066)),
            error = LevelColour(Color(0xFFE65100), Color(0xFFFFB74D), Color(0xFFFFA43A)),
            blunder = LevelColour(Color(0xFFC62828), Color(0xFFFF6B5E), Color(0xFFFF4D4D)),
        )

        /** eXtreme Gammon's: green errors and red blunders; it leaves smaller errors uncoloured. The best play is blue, as green is taken. */
        val XG = SeverityColours(best = level(0xFF1E88E5), inaccuracy = level(0xFF8A8D90), error = level(0xFF008000), blunder = level(0xFFFF0000))

        /** GNU Backgammon's: green doubtful plays, blue errors ("bad") and red blunders ("very bad"). The best play is grey, as green is taken. */
        val GNU = SeverityColours(best = level(0xFFB4B7BA), inaccuracy = level(0xFF11A011), error = level(0xFF0000FF), blunder = level(0xFFFF0000))

        /** A level from one colour: made lighter or darker as text until it can be read; on the board as it is. */
        fun level(c: Color) = LevelColour(readable(c, dark = false), readable(c, dark = true), c)
        private fun level(argb: Long) = level(Color(argb))

        /** The palette's colours; with Custom, [custom] as [encode] writes it (a missing one is the app's own). */
        fun of(palette: SeverityPalette, custom: String): SeverityColours = when (palette) {
            SeverityPalette.PLYGROUND -> PLYGROUND
            SeverityPalette.XG -> XG
            SeverityPalette.GNU -> GNU
            SeverityPalette.CUSTOM -> {
                val got = custom.split(',').map { t -> t.trim().takeIf { it.length == 6 }?.toLongOrNull(16)?.let { level(it or 0xFF000000L) } }
                PLYGROUND.copy(
                    inaccuracy = got.getOrNull(0) ?: PLYGROUND.inaccuracy, error = got.getOrNull(1) ?: PLYGROUND.error, blunder = got.getOrNull(2) ?: PLYGROUND.blunder,
                )
            }
        }

        /** The three colours a user can choose, "RRGGBB" each: inaccuracy, error, blunder. */
        fun encode(three: List<Color>): String = three.joinToString(",") { "%06X".format(it.toArgb() and 0xFFFFFF) }
    }

    /** The three levels as they are chosen, for [encode]. */
    val chosen: List<Color> get() = listOf(inaccuracy.board, error.board, blunder.board)
}

/** The contrast of two opaque colours, 1 to 21 (WCAG). */
fun contrast(a: Color, b: Color): Float {
    val (hi, lo) = listOf(a.luminance(), b.luminance()).sortedDescending()
    return (hi + 0.05f) / (lo + 0.05f)
}

/** [c], moved towards white (on a [dark] background) or black until text in it can be read there. */
fun readable(c: Color, dark: Boolean): Color = readable(c, ground(dark))

/** What the app's text mostly stands on. */
private fun ground(dark: Boolean) = if (dark) Color(0xFF25282A) else Color(0xFFF7F6F3)

private fun readable(c: Color, ground: Color): Color {
    val toward = if (contrast(Color.White, ground) >= contrast(Color.Black, ground)) Color.White else Color.Black
    return (0..20).asSequence().map { lerp(c, toward, it / 20f) }.first { contrast(it, ground) >= 4.5f }
}

/** The text of level [s] in a pill of its own colour, [strength] of it over the dark theme's background. */
fun pillInk(s: Severity, strength: Float): Color {
    val c = Quality.colours
    if (c === SeverityColours.PLYGROUND) return c.of(s).dark
    // A row can be tinted with the colour too, under the pill.
    val under = lerp(ground(dark = true), c.of(s).board, strength)
    return readable(c.of(s).board, lerp(under, c.of(s).board, strength))
}

/** The same over the light theme's background: near-black, or white on a colour too dark for it. */
fun lightPillInk(s: Severity, strength: Float): Color =
    if (Quality.colours === SeverityColours.PLYGROUND) Color(0xFF141414) else inkOn(lerp(ground(dark = false), Quality.board(s), strength))

/** White or near-black, whichever reads better on [fill]. */
fun inkOn(fill: Color): Color = if (contrast(Color.White, fill) >= contrast(Color(0xFF141414), fill)) Color.White else Color(0xFF141414)

/** Colours for decision quality, consistent across the app: those chosen in Settings → Display. */
object Quality {
    /** Set as the settings are read; what is drawn follows at once. */
    var colours by mutableStateOf(SeverityColours.PLYGROUND)

    fun color(s: Severity, dark: Boolean): Color = colours.of(s).let { if (dark) it.dark else it.light }

    /** The colour itself, for pills, tinted rows, arrows and signs. */
    fun board(s: Severity): Color = colours.of(s).board

    /** The colour a shared picture's row is tinted from. */
    fun row(s: Severity): Color = if (colours === SeverityColours.PLYGROUND) color(s, dark = false) else board(s)

    /** The text of an error in a shared picture, [dark] or not (the app's own colours are the same in both). */
    fun picture(s: Severity, dark: Boolean): Color = color(s, dark && colours !== SeverityColours.PLYGROUND)

    /** Good and bad where no mistake is meant (luck, gains): the same with every choice of colours. */
    fun good(dark: Boolean): Color = SeverityColours.PLYGROUND.best.let { if (dark) it.dark else it.light }
    fun bad(dark: Boolean): Color = SeverityColours.PLYGROUND.blunder.let { if (dark) it.dark else it.light }
}
