package com.boldblot.backgammonplyground.ui.review

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.components.CheckerIcon

/** How high an error's bar is, 0 to 1: a blunder of 0.200 fills it. Small errors stay visible. */
fun errorHeight(error: Float): Float = kotlin.math.sqrt((error / 0.2f).coerceIn(0f, 1f))

/**
 * Where a tap at decision [at] of the strip goes: to the nearest mistake up to [reach] decisions away (a finger covers several bars),
 * otherwise to the decision itself. [mistakes]: per decision, whether it is one.
 */
fun nearestMistake(mistakes: List<Boolean>, at: Int, reach: Int): Int {
    for (d in 0..reach) for (i in listOf(at - d, at + d)) if (mistakes.getOrNull(i) == true) return i
    return at.coerceIn(0, (mistakes.size - 1).coerceAtLeast(0))
}

/** The strip's own height is that of the view buttons it takes the place of. */
private val STRIP_HEIGHT = 48.dp

/**
 * The errors of the game shown, a bar for each decision of [list]: the bottom player's up, the other's down, in the checkers' colours;
 * a gap where nothing was analyzed. The decision [position] is framed. A tap goes to the nearest mistake, sliding along it steps through
 * the decisions.
 */
@Composable
fun ErrorStrip(list: List<DecisionRecord>, factor: Float, position: Int, colors: BoardColors, onGo: (Int) -> Unit, modifier: Modifier = Modifier) {
    val go by rememberUpdatedState(onGo)
    val axis = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    val mark = MaterialTheme.colorScheme.onSurface
    val mistakes by rememberUpdatedState(list.map { d -> XgRules.severity((d.scoredError ?: 0f) * factor) != Severity.NONE })
    Row(modifier.fillMaxWidth().height(STRIP_HEIGHT).semantics { contentDescription = "Errors of this game" }, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.fillMaxHeight().padding(vertical = 4.dp, horizontal = 2.dp), verticalArrangement = Arrangement.SpaceAround) {
            CheckerIcon(colors.human, rim = colors.humanRim)
            CheckerIcon(colors.cpu, rim = colors.cpuRim)
        }
        if (list.isEmpty()) return@Row
        Canvas(
            Modifier.weight(1f).fillMaxHeight().padding(vertical = 2.dp)
                .pointerInput(list.size) {
                    fun at(x: Float) = (x / size.width * list.size).toInt().coerceIn(0, list.size - 1)
                    detectTapGestures { o -> go(nearestMistake(mistakes, at(o.x), (24.dp.toPx() / size.width * list.size).toInt())) }
                }
                .pointerInput(list.size) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        go((change.position.x / size.width * list.size).toInt().coerceIn(0, list.size - 1))
                    }
                },
        ) {
            val step = size.width / list.size
            val mid = size.height / 2
            val bar = (step - 1.dp.toPx()).coerceIn(1.5.dp.toPx(), 10.dp.toPx())
            list.forEachIndexed { i, d ->
                val e = d.scoredError ?: return@forEachIndexed
                drawLine(axis, Offset(step * i, mid), Offset(step * (i + 1), mid), 1.dp.toPx())
                val h = errorHeight(e * factor) * (mid - 1.dp.toPx())
                if (h < 1f) return@forEachIndexed
                val mine = d.player == Player.HUMAN
                drawRect(if (mine) colors.human else colors.cpu, Offset(step * i + (step - bar) / 2, if (mine) mid - h else mid), Size(bar, h))
            }
            if (position in list.indices) {
                val w = step.coerceAtLeast(5.dp.toPx())
                drawRect(mark, Offset((step * (position + 0.5f) - w / 2).coerceIn(0f, size.width - w), 0f), Size(w, size.height), style = Stroke(1.2.dp.toPx()))
            }
        }
    }
}

/** Bars above and below a line: the error strip. */
val ErrorStripIcon: ImageVector = ImageVector.Builder("ErrorStrip", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.Black)) {
        for ((x, y, w, h) in listOf(listOf(2f, 11.2f, 20f, 1.6f), listOf(4f, 6f, 3f, 5f), listOf(9.5f, 13f, 3f, 7f), listOf(15f, 3f, 3f, 8f), listOf(19f, 13f, 2.5f, 3f))) {
            moveTo(x, y); lineTo(x + w, y); lineTo(x + w, y + h); lineTo(x, y + h); close()
        }
    }
}.build()

/** The largest font scale the row under the board follows. */
private const val STEP_ROW_FONT = 1.3f

/**
 * Under the board: Previous and Next (the mistakes), the arrows (every decision), and the button of the error strip. Always one line, whatever
 * the phone's font size: in landscape the board takes the height this row leaves.
 */
@Composable
fun StepRow(
    count: String, onPreviousMistake: (() -> Unit)?, onPrevious: (() -> Unit)?, onNext: (() -> Unit)?, onNextMistake: (() -> Unit)?,
    strip: Boolean, onStrip: () -> Unit, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(STEP_ROW_FONT))) {
        Row(modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            StepText("Previous", onPreviousMistake)
            StepIcon(Icons.AutoMirrored.Filled.NavigateBefore, "Previous decision", onPrevious)
            Text(count, style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false)
            StepIcon(Icons.AutoMirrored.Filled.NavigateNext, "Next decision", onNext)
            StepText("Next", onNextMistake)
            Box(
                Modifier.padding(start = 4.dp).width(40.dp).fillMaxHeight().clickable(role = Role.Switch, onClick = onStrip)
                    .semantics { contentDescription = if (strip) "Hide the error strip" else "Show the error strip" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(if (strip) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Icon(ErrorStripIcon, null, tint = if (strip) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface) }
            }
        }
    }
}

@Composable
private fun StepText(text: String, onClick: (() -> Unit)?) {
    Box(Modifier.fillMaxHeight().clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
        Text(
            text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
            color = if (onClick != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        )
    }
}

@Composable
private fun StepIcon(icon: ImageVector, name: String, onClick: (() -> Unit)?) {
    Box(Modifier.width(40.dp).fillMaxHeight().clickable(enabled = onClick != null, role = Role.Button) { onClick?.invoke() }, contentAlignment = Alignment.Center) {
        Icon(icon, name, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (onClick != null) 1f else 0.38f))
    }
}
