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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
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

/** A red sad face, for an unlucky roll (the emoji of it are yellow). */
val SadFaceIcon: ImageVector = ImageVector.Builder("SadFace", 16.dp, 16.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color(0xFFE53935))) {
        moveTo(1f, 12f); arcTo(11f, 11f, 0f, true, true, 23f, 12f); arcTo(11f, 11f, 0f, true, true, 1f, 12f); close()
    }
    path(fill = SolidColor(Color(0xFF3B0A08))) {
        for (x in listOf(8f, 16f)) { moveTo(x - 1.7f, 9.5f); arcTo(1.7f, 1.7f, 0f, true, true, x + 1.7f, 9.5f); arcTo(1.7f, 1.7f, 0f, true, true, x - 1.7f, 9.5f); close() }
    }
    path(stroke = SolidColor(Color(0xFF3B0A08)), strokeLineWidth = 2.2f, strokeLineCap = StrokeCap.Round) {
        moveTo(7f, 18f); arcTo(6f, 6f, 0f, isMoreThanHalf = false, isPositiveArc = true, x1 = 17f, y1 = 18f)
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
    Row(modifier.semantics { contentDescription = what }, verticalAlignment = Alignment.CenterVertically) {
        repeat(sign.times) { if (sign.lucky) GoodLuckIcon(settings.goodLuck) else BadLuckIcon(settings.badLuck) }
    }
}

/** The icon of a lucky roll, [size] high; nothing for None. */
@Composable
fun GoodLuckIcon(icon: GoodLuck, size: Dp = 14.dp) = when (icon) {
    GoodLuck.HORSESHOE -> Image(HorseshoeIcon, null, Modifier.size(size))
    GoodLuck.SMILEY -> Sign("😊", size)
    GoodLuck.CLOVER -> Sign("🍀", size)
    GoodLuck.STAR -> Sign("⭐", size)
    GoodLuck.PARTY -> Sign("🎉", size)
    GoodLuck.THUMB_UP -> Sign("👍", size)
    GoodLuck.TRIANGLE -> Sign("▲", size, Quality.good(isSystemInDarkTheme()))
    GoodLuck.NONE -> {}
}

/** The icon of an unlucky roll, [size] high; nothing for None. */
@Composable
fun BadLuckIcon(icon: BadLuck, size: Dp = 14.dp) = when (icon) {
    BadLuck.POOP -> Sign("💩", size)
    BadLuck.SAD -> Image(SadFaceIcon, null, Modifier.size(size))
    BadLuck.RAIN -> Sign("🌧", size)
    BadLuck.SKULL -> Sign("💀", size)
    BadLuck.BROKEN_HEART -> Sign("💔", size)
    BadLuck.THUMB_DOWN -> Sign("👎", size)
    BadLuck.TRIANGLE -> Sign("▼", size, Quality.bad(isSystemInDarkTheme()))
    BadLuck.NONE -> {}
}

/** An emoji or a triangle, as large as the drawn icons whatever the phone's font size. */
@Composable
private fun Sign(text: String, size: Dp, colour: Color = Color.Unspecified) =
    Text(text, fontSize = with(LocalDensity.current) { (size * 0.8f).toSp() }, color = colour, maxLines = 1)
