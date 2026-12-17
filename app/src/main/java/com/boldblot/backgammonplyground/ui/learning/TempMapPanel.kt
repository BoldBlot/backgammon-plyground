package com.boldblot.backgammonplyground.ui.learning

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.core.Dice
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.RollMap
import com.boldblot.backgammonplyground.core.Rolls
import com.boldblot.backgammonplyground.data.Settings
import java.util.Locale
import com.boldblot.backgammonplyground.core.HitRolls

private val CellInk = Color(0xFF1D1E20)
private fun full(v: Float) = "%+.3f".format(Locale.US, v)
private fun short(v: Float) = "%+.2f".format(Locale.US, v).replace("+0.", "+.").replace("-0.", "-.")
private fun percent(throws: Int) = "%.1f%%".format(Locale.US, throws / 0.36)

/** The play of [d] in the map's scene, as a list shows it. */
private fun TempMapState.playText(d: Dice): String {
    val s = scene ?: return ""
    val p = plays[d] ?: return ""
    return if (p.move.isEmpty) "no move" else MoveNotation.format(s.board, s.ctx.onRoll, p.move)
}

/**
 * The Temperature map or its practice, beside the board (under it in portrait, in the side column in landscape):
 * the board shows the position it is about, or the tapped roll's play. [modifier] gives its size; it scrolls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TempMapPanel(state: TempMapState, settings: Settings, modifier: Modifier = Modifier) {
    val request = state.request ?: return
    val scene = state.scene ?: return
    BackHandler { state.close() }
    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
        Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 4.dp, vertical = 2.dp)) {
            val title = if (state.hits) "Rolls that hit" else if (state.practice) "Practice" else "Temperature map"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = state::close, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, "Close") }
            }
            Text(scene.title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // Wraps in a narrow side column.
            FlowRow(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                FilterChip(selected = !state.after, onClick = { state.showAfter(false) }, enabled = request.before != null, label = { Text(request.beforeLabel, maxLines = 1) })
                FilterChip(selected = state.after, onClick = { state.showAfter(true) }, enabled = request.after != null, label = { Text("After move", maxLines = 1) })
                if (!state.hits) DepthChip(state.depth, state::changeDepth)
            }
            state.error?.let { e ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.weight(1f))
                    TextButton(onClick = state::searchAgain) { Text("Try again") }
                }
            }
            if (!state.hits && state.map == null && state.error == null) {
                Text("Working out the rolls… ${state.plays.size} of ${Rolls.ALL.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LinearProgressIndicator(progress = { state.plays.size / Rolls.ALL.size.toFloat() }, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
            }
            if (state.hits) Hits(state, settings) else if (state.practice) Practice(state, settings) else {
                Tabs(state)
                when (state.tab) {
                    TempTab.MAP -> MapTab(state, settings)
                    TempTab.LIST -> ListTab(state, settings)
                    TempTab.GRAPH -> GraphTab(state, settings)
                }
                SelectedLine(state)
            }
        }
    }
}

@Composable
private fun DepthChip(depth: Int, onDepth: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(selected = false, onClick = { open = true }, label = { Text("$depth-ply", maxLines = 1) }, trailingIcon = { Icon(Icons.Default.ArrowDropDown, null, Modifier.size(16.dp)) })
        DropdownMenu(open, { open = false }) {
            (1..3).forEach { n -> DropdownMenuItem(text = { Text("$n-ply") }, onClick = { open = false; onDepth(n) }) }
        }
    }
}

@Composable
private fun Tabs(state: TempMapState) {
    Row(Modifier.padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TempTab.entries.forEach { t ->
            val on = state.tab == t
            val colour = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Column(Modifier.clickable { state.tab = t }.padding(horizontal = 6.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t.label, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge, color = colour, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
                Box(Modifier.width(28.dp).height(2.dp).background(if (on) colour else Color.Transparent))
            }
        }
    }
}

/** The size of the 6×6 grid in a panel [width] wide: whether the figures fit beside it, and its squares. */
private class GridSize(val wide: Boolean, val cellW: Dp, val cellH: Dp)

private val LABEL = 14.dp
private val SIDE = 76.dp

private fun gridSize(width: Dp): GridSize {
    val wide = width >= 320.dp
    val w = if (wide) ((width - LABEL - 48.dp - SIDE) / 6).coerceAtMost(40.dp) else ((width - LABEL) / 6).coerceAtMost(38.dp)
    return GridSize(wide, w, if (wide) (w - 2.dp) else (w - 4.dp))
}

/** The 6×6 grid of rolls (3-1 and 1-3 are one roll, shown twice); [cell] draws a square. */
@Composable
private fun RollGrid(size: GridSize, cell: @Composable (Dice) -> Unit) {
    Column {
        Row {
            Spacer(Modifier.width(LABEL))
            (1..6).forEach { Label("$it", Modifier.width(size.cellW)) }
        }
        (1..6).forEach { a ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label("$a", Modifier.width(LABEL))
                (1..6).forEach { b -> Box(Modifier.size(size.cellW, size.cellH).padding(1.dp)) { cell(Rolls.of(a, b)) } }
            }
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

@Composable
private fun Square(fill: Color, description: String, border: Color?, onClick: () -> Unit, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(5.dp)
    Box(
        Modifier.size(100.dp).background(fill, shape).then(if (border != null) Modifier.border(2.5.dp, border, shape) else Modifier)
            .clickable(onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** A number in a square, sized to the square whatever the font size setting. */
@Composable
private fun CellText(text: String, cellW: Dp, bold: Boolean = false, ink: Color = CellInk) {
    val size = with(LocalDensity.current) { (cellW * 0.3f).coerceAtMost(12.dp).toSp() }
    Text(
        text, fontSize = size, lineHeight = size, color = ink, maxLines = 1, softWrap = false,
        fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Medium,
        textDecoration = if (bold) TextDecoration.Underline else null,
    )
}

@Composable
private fun MapTab(state: TempMapState, settings: Settings) {
    val map = state.map
    val scale = settings.heatScale
    val palette = HeatPalette.of(settings)
    val average = map?.average ?: state.plays.values.map { it.equity }.average().toFloat()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = gridSize(maxWidth)
        val grid: @Composable () -> Unit = {
            RollGrid(size) { d ->
                val p = state.plays[d]
                val rolled = state.scene?.rolled?.let { Rolls.of(it.d1, it.d2) } == d
                Square(
                    if (p == null) Color.Transparent else palette.fill(scale.shade(p.equity - average)),
                    "$d ${p?.let { full(it.equity) }.orEmpty()}",
                    if (state.selected == d) Color(0xFF1A73E8) else null,
                    { state.tap(d) },
                ) {
                    if (p != null && (settings.tempNumbers || rolled)) CellText(
                        if (settings.tempNumbers) short(p.equity) else d.toString(), size.cellW, bold = rolled, ink = palette.ink(scale.shade(p.equity - average)),
                    )
                }
            }
        }
        if (size.wide) {
            Row {
                grid()
                if (map != null) {
                    Column(Modifier.padding(start = 6.dp).width(42.dp)) {
                        Label("Avg", Modifier.width(42.dp))
                        (1..6).forEach { die ->
                            Box(Modifier.size(42.dp, size.cellH).padding(1.dp)) {
                                Box(Modifier.size(100.dp).background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
                                    Text(short(map.dieAverage(die)), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                    Column(Modifier.padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Figures(map, settings) }
                }
            }
        } else {
            Column {
                grid()
                if (map != null) Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { Figures(map, settings) }
            }
        }
    }
    HeatLegend(settings, Modifier.padding(top = 6.dp), map?.average)
}

@Composable
private fun Figures(map: RollMap, settings: Settings) {
    Figure("Average", full(map.average))
    val jokers = map.throws(1, settings.tempJoker)
    val antiJokers = map.throws(-1, settings.tempJoker)
    // Under each percentage, the rolls out of 36 it stands for.
    Figure("Jokers", percent(jokers), "($jokers)")
    Figure("Anti-jokers", percent(antiJokers), "($antiJokers)")
}

@Composable
private fun Figure(name: String, value: String, under: String? = null) = Column {
    Text(name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1)
    if (under != null) Text(under, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
}

/** The tapped roll, or what a tap does. */
@Composable
private fun SelectedLine(state: TempMapState) {
    val d = state.selected
    val p = d?.let { state.plays[it] }
    if (p != null) {
        Text("$d:  ${state.playText(d)}    ${full(p.equity)}", style = MaterialTheme.typography.titleSmall, color = Color(0xFF1A73E8), modifier = Modifier.padding(top = 6.dp))
    } else if (state.plays.isNotEmpty()) {
        Text(
            "Tap a roll to see the play on the board. Colours are for the side rolling, against the average.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun ListTab(state: TempMapState, settings: Settings) {
    val map = state.map ?: return
    val scale = settings.heatScale
    val palette = HeatPalette.of(settings)
    val span = (map.highest - map.lowest).coerceAtLeast(0.001f)
    // The tapped roll's line stands above the list: the list is longer than the panel.
    SelectedLine(state)
    map.ranked().forEach { d ->
        val v = map.equity(d)
        val rolled = state.scene?.rolled?.let { Rolls.of(it.d1, it.d2) } == d
        Row(
            Modifier.fillMaxWidth().background(if (state.selected == d) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                .clickable { state.tap(d) }.padding(vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("$d", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, textDecoration = if (rolled) TextDecoration.Underline else null, modifier = Modifier.width(28.dp))
            Text(state.playText(d), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text(full(v), style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.padding(horizontal = 6.dp))
            Canvas(Modifier.width(56.dp).height(10.dp)) {
                drawRect(palette.bar(scale.shade(v - map.average)), size = Size(size.width * (0.04f + 0.96f * (v - map.lowest) / span), size.height))
            }
        }
    }
}

@Composable
private fun GraphTab(state: TempMapState, settings: Settings) {
    val map = state.map ?: return
    val scale = settings.heatScale
    val palette = HeatPalette.of(settings)
    val order = map.ranked()
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onSurface
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val small = TextStyle(fontSize = with(LocalDensity.current) { 9.dp.toSp() }, color = grey)
    val top = kotlin.math.ceil(maxOf(map.highest, 0f) * 5) / 5f
    val bottom = kotlin.math.floor(minOf(map.lowest, 0f) * 5) / 5f
    val range = (top - bottom).coerceAtLeast(0.2f)
    val left = 32.dp
    Canvas(
        Modifier.fillMaxWidth().height(210.dp).semantics { contentDescription = "Equity of each roll, best first" }
            .pointerInput(order) {
                detectTapGestures { o ->
                    val x = o.x - left.toPx()
                    if (x >= 0) state.tap(order[(x / ((size.width - left.toPx()) / order.size)).toInt().coerceIn(0, order.lastIndex)])
                }
            },
    ) {
        val x0 = left.toPx()
        val h = size.height - 30.dp.toPx()
        val y = { v: Float -> 6.dp.toPx() + (top - v) / range * h }
        // At most six grid lines.
        val step = if (range <= 1.2f) 0.2f else if (range <= 2.4f) 0.4f else 1f
        var t = kotlin.math.ceil(bottom / step) * step
        while (t <= top + 0.001f) {
            drawLine(if (kotlin.math.abs(t) < 0.001f) ink else grey.copy(alpha = 0.25f), Offset(x0, y(t)), Offset(size.width, y(t)))
            drawText(measurer, "%+.1f".format(Locale.US, t), Offset(0f, y(t) - 6.dp.toPx()), small)
            t += step
        }
        val w = (size.width - x0) / order.size
        order.forEachIndexed { i, d ->
            val v = map.equity(d)
            val a = minOf(y(v), y(0f))
            val b = maxOf(y(v), y(0f))
            drawRect(palette.bar(scale.shade(v - map.average)), Offset(x0 + i * w + 1.dp.toPx(), a), Size(w - 2.dp.toPx(), (b - a).coerceAtLeast(1f)))
            if (state.selected == d) drawRect(ink, Offset(x0 + i * w, 6.dp.toPx() + h), Size(w, 2.dp.toPx()))
            val label = measurer.measure("$d", small)
            drawText(label, topLeft = Offset(x0 + i * w + (w - label.size.width) / 2, 6.dp.toPx() + h + (if (i % 2 == 0) 3.dp else 13.dp).toPx()))
        }
        drawLine(
            Color(0xFF1A73E8), Offset(x0, y(map.average)), Offset(size.width, y(map.average)), strokeWidth = 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
        )
    }
    Text("Dashed line: average ${full(map.average)}", style = MaterialTheme.typography.labelSmall, color = Color(0xFF1A73E8))
}

@Composable
private fun Practice(state: TempMapState, settings: Settings) {
    val map = state.map
    val every = settings.practiceAllRolls
    val threshold = settings.tempJoker
    val scale = settings.heatScale
    val palette = HeatPalette.of(settings)
    val score = if (state.revealed) map?.score(state.marks, threshold, every) else null
    Text(
        when {
            score != null && score.total == 0 -> "No roll here swings by %.3f or more. %d wrong.".format(Locale.US, threshold, score.wrong.size)
            score != null -> "You found ${score.found} of ${score.total} ${if (every) "rolls" else "jokers and anti-jokers"} · ${score.wrong.size} wrong"
            every -> "Mark every roll good or bad for the side rolling, by the average of all rolls."
            else -> "Mark only the jokers (more than %.2f better than the average roll) and the anti-jokers (more than %.2f worse). Leave the rest.".format(Locale.US, threshold, threshold)
        },
        style = if (score != null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
        fontWeight = if (score != null) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier.padding(vertical = 4.dp),
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = gridSize(maxWidth)
        val grid: @Composable () -> Unit = {
            RollGrid(size) { d ->
                val mark = state.marks[d]
                val name = "$d" + (mark?.let { if (it) ", marked good" else ", marked bad" }.orEmpty())
                if (score == null || map == null) {
                    Square(if (mark == null) MaterialTheme.colorScheme.surfaceContainer else palette.fill(if (mark) 1 else -1), name, null, { state.mark(d) }) {
                        if (mark != null) Icon(if (mark) Icons.Default.Check else Icons.Default.Close, null, Modifier.size(size.cellH * 0.6f), tint = palette.fill(if (mark) 2 else -2))
                    }
                } else {
                    val right = mark != null && mark == map.target(d, threshold, every)
                    val shade = scale.shade(map.equity(d) - map.average)
                    Square(
                        palette.fill(shade), "$name, ${full(map.equity(d))}",
                        if (state.selected == d) Color(0xFF1A73E8) else if (d in score.missed) CellInk else null, { state.tap(d) },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (mark != null) Icon(if (right) Icons.Default.Check else Icons.Default.Close, null, Modifier.size(size.cellH * 0.38f), tint = palette.ink(shade))
                            CellText(short(map.equity(d)), size.cellW, ink = palette.ink(shade))
                        }
                    }
                }
            }
        }
        val rest: @Composable () -> Unit = {
            if (score == null) {
                Text("Tap once: good. Twice: bad. Three times: clear.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val good = state.marks.values.count { it }
                Text("$good good · ${state.marks.size - good} bad", style = MaterialTheme.typography.labelLarge)
                Button(onClick = { state.reveal(threshold, every) }, enabled = map != null, modifier = Modifier.height(40.dp)) { Text("Reveal", maxLines = 1) }
            } else if (map != null) {
                if (score.missed.isNotEmpty()) Result("Missed", score.missed, map)
                if (score.wrong.isNotEmpty()) Result("Wrong", score.wrong, map)
                OutlinedButton(onClick = state::retry, modifier = Modifier.height(40.dp)) { Text("Try again", maxLines = 1) }
            }
        }
        if (size.wide) {
            Row {
                grid()
                Column(Modifier.padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { rest() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { grid(); rest() }
        }
    }
    if (score != null && map != null) {
        HeatLegend(settings, Modifier.padding(top = 6.dp), map.average)
        Text(
            "Average of all rolls ${full(map.average)}: a joker is above ${full(map.average + threshold)}, an anti-joker below ${full(map.average - threshold)}" +
                when (scale.steps) { 1 -> " (the coloured squares)."; else -> " (the solid and darker squares; pale ones are only a little better or worse)." },
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
        )
        Text(
            "Tick: right mark. Cross: wrong mark. Thick border: missed.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
        )
        SelectedLine(state)
    }
}

/** "Mark the rolls that hit": the grid to mark, then what was found (by the rules alone, so there is nothing to wait for). */
@Composable
private fun Hits(state: TempMapState, settings: Settings) {
    val hits = state.hitPlays
    val palette = HeatPalette.of(settings)
    val score = if (state.revealed) HitRolls.score(state.marks.keys, hits.keys) else null
    Text(
        when {
            score == null -> "Mark every roll that can hit, for the side rolling."
            score.total == 0 -> "No roll hits here. ${score.wrong.size} wrong."
            else -> "You found ${score.found} of ${score.total} rolls that hit · ${score.wrong.size} wrong"
        },
        style = if (score != null) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
        fontWeight = if (score != null) FontWeight.Bold else FontWeight.Normal,
        modifier = Modifier.padding(vertical = 4.dp),
    )
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = gridSize(maxWidth)
        val grid: @Composable () -> Unit = {
            RollGrid(size) { d ->
                val marked = d in state.marks
                val hit = d in hits
                val name = "$d" + if (marked) ", marked" else ""
                if (score == null) {
                    Square(if (marked) palette.fill(1) else MaterialTheme.colorScheme.surfaceContainer, name, null, { state.mark(d) }) {
                        if (marked) Icon(Icons.Default.Check, null, Modifier.size(size.cellH * 0.6f), tint = palette.fill(2))
                    }
                } else {
                    Square(
                        if (hit) palette.fill(2) else MaterialTheme.colorScheme.surfaceContainer, name + if (hit) ", hits" else ", does not hit",
                        if (state.selected == d) Color(0xFF1A73E8) else if (d in score.missed) CellInk else null, { state.tap(d) },
                    ) {
                        if (marked) Icon(
                            if (hit) Icons.Default.Check else Icons.Default.Close, null, Modifier.size(size.cellH * 0.6f),
                            tint = if (hit) palette.ink(2) else palette.fill(-2),
                        )
                    }
                }
            }
        }
        val rest: @Composable () -> Unit = {
            if (score == null) {
                Text("Tap a roll to mark it, again to clear.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${HitRolls.throws(state.marks.keys)} of 36 marked", style = MaterialTheme.typography.labelLarge)
                Button(onClick = state::revealHits, modifier = Modifier.height(40.dp)) { Text("Reveal", maxLines = 1) }
            } else {
                val throws = HitRolls.throws(hits.keys)
                Text("Hits: $throws of 36 (${percent(throws)})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (score.missed.isNotEmpty()) Text("Missed: ${score.missed.joinToString()}", style = MaterialTheme.typography.labelLarge)
                if (score.wrong.isNotEmpty()) Text("Wrong: ${score.wrong.joinToString()}", style = MaterialTheme.typography.labelLarge)
                OutlinedButton(onClick = state::retry, modifier = Modifier.height(40.dp)) { Text("Try again", maxLines = 1) }
            }
        }
        if (size.wide) {
            Row {
                grid()
                Column(Modifier.padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { rest() }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { grid(); rest() }
        }
    }
    if (score != null) {
        val d = state.selected
        val play = d?.let { hits[it] }
        val scene = state.scene
        if (play != null && scene != null) Text(
            "$d:  ${MoveNotation.format(scene.board, scene.ctx.onRoll, play)}",
            style = MaterialTheme.typography.titleSmall, color = Color(0xFF1A73E8), modifier = Modifier.padding(top = 6.dp),
        ) else Text(
            "Coloured: the roll hits. Tick: right mark. Cross: wrong mark. Thick border: missed. Tap a coloured square to see a hit.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun Result(head: String, rolls: List<Dice>, map: RollMap) = Column {
    Text(head, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    // Long lists (every roll marked) run in one paragraph.
    if (rolls.size > 4) Text(rolls.joinToString { "$it ${short(map.equity(it))}" }, style = MaterialTheme.typography.labelMedium)
    else rolls.forEach { Text("$it  ${short(map.equity(it))}", style = MaterialTheme.typography.labelLarge) }
}
