package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.data.BadLuck
import com.boldblot.backgammonplyground.data.GoodLuck
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.theme.Quality
import androidx.compose.foundation.isSystemInDarkTheme

/** A small yellow horseshoe (open end down), for a lucky roll. */
val HorseshoeIcon: ImageVector = ImageVector.Builder("Horseshoe", 16.dp, 16.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color(0xFFF2B705)), strokeLineWidth = 4.2f, strokeLineCap = StrokeCap.Round) {
        moveTo(6f, 21f); lineTo(5f, 12f)
        arcTo(7f, 7f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 19f, y1 = 12f)
        lineTo(18f, 21f)
    }
    path(fill = SolidColor(Color(0xFF7A5B00))) {
        for ((x, y) in listOf(5.3f to 15f, 18.7f to 15f, 7.2f to 8f, 16.8f to 8f)) {
            moveTo(x - 0.8f, y); arcTo(0.8f, 0.8f, 0f, true, true, x + 0.8f, y); arcTo(0.8f, 0.8f, 0f, true, true, x - 0.8f, y); close()
        }
    }
}.build()

/** How a roll's luck is marked: [lucky] or not, once or twice; null for an ordinary roll. */
data class LuckSign(val lucky: Boolean, val times: Int)

/**
 * The sign of [luck], the roller's: one for at least [Labels.LUCKY] better or worse than an average roll, two from [Labels.VERY_LUCKY]
 * on. [turned]: the opponent's roll seen from my side, whose good luck is bad for me.
 */
fun luckSign(luck: Float?, turned: Boolean): LuckSign? {
    val l = luck ?: return null
    val n = when {
        l >= Labels.VERY_LUCKY || l <= -Labels.VERY_LUCKY -> 2
        l >= Labels.LUCKY || l <= -Labels.LUCKY -> 1
        else -> return null
    }
    return LuckSign((l > 0) != turned, n)
}

/**
 * The luck of a roll on a review row, with the icons chosen in Settings → Display.
 * [opponent]: the roll is the opponent's.
 */
@Composable
fun LuckMarker(luck: Float?, settings: Settings, opponent: Boolean, modifier: Modifier = Modifier) {
    val sign = luckSign(luck, turned = opponent && settings.luckFromMySide) ?: return
    // What it says is the roller's luck, whichever way the icon looks at it.
    val really = (luck ?: 0f) > 0
    val what = (if (sign.times == 2) "Very " else "") + (if (really) "lucky roll" else "unlucky roll")
    val text = if (sign.lucky) when (settings.goodLuck) {
        GoodLuck.HORSESHOE -> null
        GoodLuck.SMILEY -> "😊"
        GoodLuck.CLOVER -> "🍀"
        GoodLuck.TRIANGLE -> "▲"
        GoodLuck.NONE -> return
    } else when (settings.badLuck) {
        BadLuck.POOP -> "💩"
        BadLuck.SAD -> "😞"
        BadLuck.RAIN -> "🌧"
        BadLuck.TRIANGLE -> "▼"
        BadLuck.NONE -> return
    }
    val colour = if (sign.lucky) Quality.good(isSystemInDarkTheme()) else Quality.bad(isSystemInDarkTheme())
    Row(modifier.semantics { contentDescription = what }, verticalAlignment = Alignment.CenterVertically) {
        repeat(sign.times) {
            if (text == null) Image(HorseshoeIcon, null, Modifier.size(14.dp))
            else Text(text, fontSize = 11.sp, color = colour, maxLines = 1)
        }
    }
}
