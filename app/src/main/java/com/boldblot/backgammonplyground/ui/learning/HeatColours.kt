package com.boldblot.backgammonplyground.ui.learning

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.core.HeatScale
import com.boldblot.backgammonplyground.data.Settings
import java.util.Locale

val Settings.heatScale: HeatScale get() = HeatScale(tempSteps, tempPale, tempJoker, tempDark)

/** A pair of colours, each in three shades (pale, solid, dark): better and worse than the average. */
enum class HeatPalette(val label: String, private val good: List<Color>, private val bad: List<Color>) {
    GREEN_RED(
        "Green and red",
        listOf(Color(0xFFC3E5C6), Color(0xFF388E3C), Color(0xFF14501A)),
        listOf(Color(0xFFF7C9C5), Color(0xFFD93A30), Color(0xFF86120C)),
    ),
    BLUE_ORANGE(
        "Blue and orange",
        listOf(Color(0xFFC4DDF4), Color(0xFF2774C4), Color(0xFF0B3A7E)),
        listOf(Color(0xFFFBDCB0), Color(0xFFD96500), Color(0xFF7F3B00)),
    );

    /** The square of [shade] (-3..3). */
    fun fill(shade: Int): Color = when {
        shade > 0 -> good[shade - 1]
        shade < 0 -> bad[-shade - 1]
        else -> NEUTRAL
    }

    /** A bar of [shade]: the middle darker, to show on white. */
    fun bar(shade: Int): Color = if (shade == 0) Color(0xFFB4B3B0) else fill(shade)

    /** Text on [fill]. */
    fun ink(shade: Int): Color = if (kotlin.math.abs(shade) >= 2) Color.White else Color(0xFF1D1E20)

    companion object {
        private val NEUTRAL = Color(0xFFE9E8E5)
        fun of(s: Settings) = entries[s.tempPalette.coerceIn(0, entries.lastIndex)]
    }
}

/**
 * The scale in use, each shade with where it starts: with the map's [average], as the equity the squares show;
 * without (Settings), as the distance from the average.
 */
@Composable
fun HeatLegend(s: Settings, modifier: Modifier = Modifier, average: Float? = null) {
    val scale = s.heatScale
    val palette = HeatPalette.of(s)
    val size = with(LocalDensity.current) { 10.dp.toSp() }
    val spoken = "Colours against the average: jokers from %.3f".format(Locale.US, scale.joker)
    Row(
        modifier.fillMaxWidth().widthIn(max = 320.dp).clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        scale.shades.forEach { shade ->
            val starts = (average ?: 0f) + scale.from(shade) * (if (shade < 0) -1 else 1)
            val text = if (shade == 0) "avg" else "%+.2f".format(Locale.US, starts).replace("+0.", "+.").replace("-0.", "-.")
            Box(
                Modifier.weight(1f).height(18.dp).background(palette.fill(shade), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center,
            ) { Text(text, fontSize = size, lineHeight = size, fontWeight = FontWeight.Medium, color = palette.ink(shade), maxLines = 1, softWrap = false) }
        }
    }
}
