package com.boldblot.backgammonplyground.ui.review

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.core.GameAnalytics
import com.boldblot.backgammonplyground.core.MatchAnalytics
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.components.chanceShades
import com.boldblot.backgammonplyground.ui.theme.Quality
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

enum class ChartMetricUnit(val label: String) {
    COST("Cost"),
    EQUITY("Equity"),
    PER_MOVE("Per move"),
}

data class ChartLegendItem(val label: String, val color: Color, val rim: Color? = null)

data class YTick(val value: Double, val label: String)

internal fun niceStep(span: Double, targetTicks: Int = 5): Double {
    val safeSpan = span.coerceAtLeast(1e-6)
    val raw = safeSpan / (targetTicks - 1).coerceAtLeast(1)
    val mag = 10.0.pow(floor(log10(raw)))
    val norm = raw / mag
    val nice = when {
        norm <= 1.0 -> 1.0
        norm <= 2.0 -> 2.0
        norm <= 2.5 -> 2.5
        norm <= 5.0 -> 5.0
        else -> 10.0
    }
    return nice * mag
}

internal fun computeAxisTicks(
    minVal: Double,
    maxVal: Double,
    minSpan: Double = 0.01,
    includeZero: Boolean = true,
    targetTicks: Int = 5,
    format: (Double) -> String,
): Triple<Double, Double, List<YTick>> {
    val loRaw = if (includeZero) minOf(0.0, minVal) else minVal
    val hiRaw = if (includeZero) maxOf(0.0, maxVal) else maxVal
    val rawSpan = (hiRaw - loRaw).coerceAtLeast(minSpan)
    val step = niceStep(rawSpan, targetTicks)
    var yMin = floor(loRaw / step) * step
    var yMax = ceil(hiRaw / step) * step
    if (yMax - yMin < minSpan - step * 1e-6) yMax = yMin + ceil(minSpan / step - 1e-9) * step
    if (yMax - yMin < step * 0.5) yMax = yMin + step
    val ticks = mutableListOf<YTick>()
    var t = yMin
    var guard = 0
    while (t <= yMax + step * 0.001 && guard++ < 20) {
        val v = if (abs(t) < step * 1e-4) 0.0 else t
        ticks += YTick(v, format(v))
        t += step
    }
    return Triple(yMin, yMax, ticks)
}

@Composable
fun MatchProgressionChart(match: MatchAnalytics, colors: BoardColors, youLabel: String, cpuLabel: String, modifier: Modifier = Modifier) {
    if (match.matchLength <= 0) {
        EmptyChartNote("Match progression (MWC %) is available for match play.", modifier)
        return
    }
    val values = match.progression
    if (values.isEmpty() || values.all { it == null }) {
        EmptyChartNote("No analyzed moves available for Match progression.", modifier)
        return
    }
    val yTicks = listOf(100, 75, 50, 25, 0).map { YTick(it.toDouble(), "$it%") }
    val starts = match.gameStartIndices.associate { it.first to "G${it.second}" }
    val measurer = rememberTextMeasurer()
    val outline = MaterialTheme.colorScheme.outline
    val outlineVar = MaterialTheme.colorScheme.outlineVariant
    val inkVar = MaterialTheme.colorScheme.onSurfaceVariant
    val badgeBg = MaterialTheme.colorScheme.surfaceContainerLow

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem("$youLabel MWC ↑", colors.human, colors.humanRim),
            ChartLegendItem("$cpuLabel MWC ↓", colors.cpu, colors.cpuRim),
        ),
        totalItems = values.size,
        stepDp = 14.dp,
        unitLabel = "Moves",
        yMin = 0.0,
        yMax = 100.0,
        yTicks = yTicks,
        xTickLabel = { i -> if (i % 4 == 0) "${i + 1}" else null },
    ) { geom ->
        for (t in listOf(0.0, 25.0, 50.0, 75.0, 100.0)) {
            val yy = geom.yOf(t)
            drawLine(
                color = if (t == 50.0) inkVar else outlineVar,
                start = Offset(0f, yy),
                end = Offset(geom.plotWidthPx, yy),
                strokeWidth = if (t == 50.0) 1.5f else 1f,
                pathEffect = if (t == 50.0) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
        }
        for ((idx, label) in starts) {
            val xx = geom.xCenter(idx)
            drawLine(outlineVar, Offset(xx, geom.plotTop), Offset(xx, geom.plotBottom), strokeWidth = 1.2f)
            val txt = measurer.measure(label, TextStyle(color = inkVar, fontSize = 11.sp, fontWeight = FontWeight.Bold))
            val bx = (xx + 3.dp.toPx()).coerceAtMost(geom.plotWidthPx - txt.size.width - 8.dp.toPx())
            val by = geom.plotTop + 2.dp.toPx()
            drawRoundRect(
                badgeBg,
                topLeft = Offset(bx, by),
                size = Size(txt.size.width + 8.dp.toPx(), txt.size.height + 2.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            drawRoundRect(
                outlineVar,
                topLeft = Offset(bx, by),
                size = Size(txt.size.width + 8.dp.toPx(), txt.size.height + 2.dp.toPx()),
                cornerRadius = CornerRadius(4.dp.toPx()),
                style = Stroke(1f),
            )
            drawText(txt, topLeft = Offset(bx + 4.dp.toPx(), by + 1.dp.toPx()))
        }
        val strokePx = 2.6.dp.toPx()
        for (i in 0 until values.size - 1) {
            val v1 = values[i]?.times(100.0) ?: continue
            val v2 = values[i + 1]?.times(100.0) ?: continue
            val segColor = if (v2 >= v1) colors.human else colors.cpu
            drawLine(
                color = segColor,
                start = Offset(geom.xCenter(i), geom.yOf(v1)),
                end = Offset(geom.xCenter(i + 1), geom.yOf(v2)),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
        val dotR = 2.5.dp.toPx()
        for (i in values.indices) {
            val v = values[i]?.times(100.0) ?: continue
            val prev = values.getOrNull(i - 1)
            val next = values.getOrNull(i + 1)
            if (prev == null && next == null) {
                drawCircle(colors.human, dotR, Offset(geom.xCenter(i), geom.yOf(v)))
            }
        }
    }
}

@Composable
fun GameWinningChancesChart(game: GameAnalytics, colors: BoardColors, youLabel: String, cpuLabel: String, modifier: Modifier = Modifier) {
    val moves = game.halfMoves
    if (moves.isEmpty() || moves.all { it.probs == null }) {
        EmptyChartNote("No analyzed moves available for Winning chances.", modifier)
        return
    }
    val youShades = remember(colors.human) { chanceShades(colors.human) }
    val cpuShades = remember(colors.cpu) { chanceShades(colors.cpu) }
    val yTicks = listOf(100, 75, 50, 25, 0).map { YTick(it.toDouble(), "$it%") }
    val ink = MaterialTheme.colorScheme.onSurface
    val surface = MaterialTheme.colorScheme.surface
    val grid = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem("Single", youShades[0], colors.humanRim),
            ChartLegendItem("Gammon", youShades[1]),
            ChartLegendItem("BG", youShades[2]),
            ChartLegendItem(cpuLabel, cpuShades[0], colors.cpuRim),
        ),
        totalItems = moves.size,
        stepDp = 14.dp,
        unitLabel = "Moves",
        yMin = 0.0,
        yMax = 100.0,
        yTicks = yTicks,
        xTickLabel = { i -> if (i % 4 == 0) "${i + 1}" else null },
    ) { geom ->
        // Pass 1: stacked area polygons per contiguous analyzed segment
        var start = 0
        val winRuns = mutableListOf<IntRange>()
        while (start < moves.size) {
            while (start < moves.size && moves[start].probs == null) start++
            if (start >= moves.size) break
            var end = start
            while (end + 1 < moves.size && moves[end + 1].probs != null) end++
            winRuns += start..end

            fun clampedBoundaries(p: List<Float>): FloatArray {
                val bWin = (p[2] * 100f).coerceIn(0f, 100f)
                val gWin = (p[1] * 100f).coerceIn(bWin, 100f)
                val win = (p[0] * 100f).coerceIn(gWin, 100f)
                val loseBg = (100f - p[4] * 100f).coerceIn(win, 100f)
                val loseGam = (100f - p[3] * 100f).coerceIn(win, loseBg)
                return floatArrayOf(0f, bWin, gWin, win, loseGam, loseBg, 100f)
            }

            val layerColors = listOf(
                youShades[2],
                youShades[1],
                youShades[0],
                cpuShades[0],
                cpuShades[1],
                cpuShades[2],
            )
            if (start == end) {
                val bounds = clampedBoundaries(moves[start].probs!!)
                val w = (geom.stepPx * 0.65f).coerceAtLeast(3f)
                val left = geom.xCenter(start) - w / 2f
                for (layer in 0..5) {
                    val yTop = geom.yOf(bounds[layer + 1].toDouble())
                    val yBot = geom.yOf(bounds[layer].toDouble())
                    if (yBot > yTop) drawRect(layerColors[layer], Offset(left, yTop), Size(w, yBot - yTop))
                }
            } else {
                val allBounds = (start..end).map { clampedBoundaries(moves[it].probs!!) }
                for (layer in 0..5) {
                    val path = Path()
                    for (k in 0..allBounds.lastIndex) {
                        val x = geom.xCenter(start + k)
                        val y = geom.yOf(allBounds[k][layer + 1].toDouble())
                        if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    for (k in allBounds.lastIndex downTo 0) {
                        val x = geom.xCenter(start + k)
                        val y = geom.yOf(allBounds[k][layer].toDouble())
                        path.lineTo(x, y)
                    }
                    path.close()
                    drawPath(path, layerColors[layer])
                }
            }
            start = end + 1
        }

        // Grid lines over fills, underneath the win% line
        for (v in listOf(0.0, 25.0, 50.0, 75.0, 100.0)) {
            val yy = geom.yOf(v)
            drawLine(grid, Offset(0f, yy), Offset(geom.plotWidthPx, yy), strokeWidth = 1f)
        }

        // Pass 2: You win% polyline per contiguous segment
        for (run in winRuns) {
            if (run.last > run.first) {
                val winPath = Path()
                for (i in run) {
                    val p = moves[i].probs!!
                    val x = geom.xCenter(i)
                    val y = geom.yOf((p[0] * 100f).coerceIn(0f, 100f).toDouble())
                    if (i == run.first) winPath.moveTo(x, y) else winPath.lineTo(x, y)
                }
                drawPath(winPath, surface.copy(alpha = 0.7f), style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(winPath, ink, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            } else {
                val p = moves[run.first].probs!!
                drawCircle(ink, 2.5.dp.toPx(), Offset(geom.xCenter(run.first), geom.yOf((p[0] * 100f).coerceIn(0f, 100f).toDouble())))
            }
        }
    }
}

@Composable
fun GameEquityChart(game: GameAnalytics, colors: BoardColors, youLabel: String, cpuLabel: String, modifier: Modifier = Modifier) {
    val moves = game.halfMoves
    if (moves.isEmpty() || moves.all { it.equity == null }) {
        EmptyChartNote("No analyzed moves available for Equity.", modifier)
        return
    }
    val eqs = moves.mapNotNull { it.equity?.toDouble() }
    val (yMin, yMax, ticks) = computeAxisTicks(
        minVal = eqs.min(),
        maxVal = eqs.max(),
        minSpan = 0.2,
        includeZero = true,
        targetTicks = 6,
    ) { v -> String.format(Locale.US, "%.3f", v) }
    val ink = MaterialTheme.colorScheme.onSurface
    val outlineVar = MaterialTheme.colorScheme.outlineVariant

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem("$youLabel (+)", colors.human, colors.humanRim),
            ChartLegendItem("$cpuLabel (−)", colors.cpu, colors.cpuRim),
        ),
        totalItems = moves.size,
        stepDp = 14.dp,
        unitLabel = "Moves",
        yMin = yMin,
        yMax = yMax,
        yTicks = ticks,
        xTickLabel = { i -> if (i % 4 == 0) "${i + 1}" else null },
    ) { geom ->
        drawHorizontalGrid(geom, ticks, ink, outlineVar)
        val y0 = geom.yOf(0.0)
        val bw = (geom.stepPx * 0.72f).coerceAtLeast(3f)
        for (i in moves.indices) {
            val v = moves[i].equity?.toDouble() ?: continue
            val cx = geom.xCenter(i)
            val yVal = geom.yOf(v)
            val top = minOf(y0, yVal)
            val h = abs(yVal - y0).coerceAtLeast(1.5f)
            val fill = if (v >= 0.0) colors.human else colors.cpu
            val rim = if (v >= 0.0) colors.humanRim else colors.cpuRim
            drawRect(fill, Offset(cx - bw / 2f, top), Size(bw, h))
            drawRect(rim, Offset(cx - bw / 2f, top), Size(bw, h), style = Stroke(0.9f))
        }
    }
}

@Composable
fun MatchErrorsChart(
    match: MatchAnalytics,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    modifier: Modifier = Modifier,
) {
    var showYou by rememberSaveable { mutableStateOf(true) }
    var showCpu by rememberSaveable { mutableStateOf(true) }
    var showMoves by rememberSaveable { mutableStateOf(true) }
    var showDoubles by rememberSaveable { mutableStateOf(true) }
    var showTakes by rememberSaveable { mutableStateOf(true) }
    var unitOrdinal by rememberSaveable { mutableIntStateOf(ChartMetricUnit.PER_MOVE.ordinal) }
    val unit = ChartMetricUnit.entries.getOrElse(unitOrdinal) { ChartMetricUnit.PER_MOVE }

    val hasAny = match.games.any { it.hasRecords || it.playerStats.any { p -> p.decisions > 0 } }
    if (!hasAny) {
        EmptyChartNote("No analyzed decisions available for Errors.", modifier)
        return
    }

    fun valueFor(stats: com.boldblot.backgammonplyground.core.PlayerSummaryStats): Double {
        val eq = (if (showMoves) stats.checkerError else 0.0) +
            (if (showDoubles) stats.doubleError else 0.0) +
            (if (showTakes) stats.takeError else 0.0)
        val mwc = (if (showMoves) stats.checkerMwcCost else 0.0) +
            (if (showDoubles) stats.doubleMwcCost else 0.0) +
            (if (showTakes) stats.takeMwcCost else 0.0)
        val cnt = (if (showMoves) stats.checkerDecisions else 0) +
            (if (showDoubles) stats.doubleDecisions else 0) +
            (if (showTakes) stats.takeDecisions else 0)
        return when (unit) {
            ChartMetricUnit.COST -> if (match.matchLength > 0) mwc * 100.0 else eq
            ChartMetricUnit.EQUITY -> eq
            ChartMetricUnit.PER_MOVE -> if (cnt == 0) 0.0 else eq / cnt
        }
    }

    val groups = match.games.map { g ->
        Triple("Game ${g.gameNumber}", valueFor(g.playerStats[0]), valueFor(g.playerStats[1]))
    } + Triple("Total", valueFor(match.playerStats[0]), valueFor(match.playerStats[1]))

    val maxVal = groups.maxOfOrNull { (_, y, c) ->
        maxOf(if (showYou) y else 0.0, if (showCpu) c else 0.0)
    } ?: 0.0
    val minSpan = when (unit) {
        ChartMetricUnit.COST -> 0.5
        ChartMetricUnit.EQUITY -> 0.05
        ChartMetricUnit.PER_MOVE -> 0.01
    }
    val (yMin, yMax, ticks) = computeAxisTicks(0.0, maxVal, minSpan = minSpan, includeZero = true, targetTicks = 5) { v ->
        when (unit) {
            ChartMetricUnit.COST -> if (match.matchLength > 0) String.format(Locale.US, "%.1f%%", v) else String.format(Locale.US, "%.2f", v)
            ChartMetricUnit.EQUITY -> String.format(Locale.US, "%.2f", v)
            ChartMetricUnit.PER_MOVE -> String.format(Locale.US, "%.3f", v)
        }
    }
    val ink = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline
    val outlineVar = MaterialTheme.colorScheme.outlineVariant

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem(youLabel, colors.human, colors.humanRim),
            ChartLegendItem(cpuLabel, colors.cpu, colors.cpuRim),
        ),
        totalItems = groups.size,
        stepDp = 96.dp,
        unitLabel = "Games",
        groupLabels = groups.map { it.first },
        yMin = yMin,
        yMax = yMax,
        yTicks = ticks,
        xTickLabel = { i -> groups[i].first },
        controls = {
            ChartCheckbox(youLabel, showYou, colors.human) { showYou = it }
            ChartCheckbox(cpuLabel, showCpu, colors.cpu) { showCpu = it }
            ChartCheckbox("Moves", showMoves) { showMoves = it }
            ChartCheckbox("Doubles", showDoubles) { showDoubles = it }
            ChartCheckbox("Takes", showTakes) { showTakes = it }
            ChartMetricUnit.entries.forEach { u ->
                val label = if (u == ChartMetricUnit.COST && match.matchLength == 0) "Equity" else u.label
                if (!(u == ChartMetricUnit.COST && match.matchLength == 0)) {
                    ChartRadio(label, unit == u) { unitOrdinal = u.ordinal }
                }
            }
        },
    ) { geom ->
        drawHorizontalGrid(geom, ticks, ink, outlineVar)
        val y0 = geom.yOf(0.0)
        val bw = (geom.stepPx * 0.28f).coerceAtMost(32.dp.toPx())
        groups.forEachIndexed { i, (_, yVal, cVal) ->
            if (i == groups.lastIndex && groups.size > 1) {
                val sepX = i * geom.stepPx
                drawLine(outline, Offset(sepX, geom.plotTop), Offset(sepX, geom.plotBottom), strokeWidth = 1.4f)
            }
            val cx = geom.xCenter(i)
            if (showYou && yVal > 0.0) {
                val top = geom.yOf(yVal)
                val x = if (showCpu) cx - bw - 1.dp.toPx() else cx - bw / 2f
                drawRect(colors.human, Offset(x, top), Size(bw, (y0 - top).coerceAtLeast(2f)))
                drawRect(colors.humanRim, Offset(x, top), Size(bw, (y0 - top).coerceAtLeast(2f)), style = Stroke(1f))
            }
            if (showCpu && cVal > 0.0) {
                val top = geom.yOf(cVal)
                val x = if (showYou) cx + 1.dp.toPx() else cx - bw / 2f
                drawRect(colors.cpu, Offset(x, top), Size(bw, (y0 - top).coerceAtLeast(2f)))
                drawRect(colors.cpuRim, Offset(x, top), Size(bw, (y0 - top).coerceAtLeast(2f)), style = Stroke(1f))
            }
        }
    }
}

@Composable
fun GameErrorsChart(
    game: GameAnalytics,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    modifier: Modifier = Modifier,
) {
    var showMoves by rememberSaveable { mutableStateOf(true) }
    var showDoubles by rememberSaveable { mutableStateOf(true) }
    var showTakes by rememberSaveable { mutableStateOf(true) }

    val moves = game.halfMoves
    if (moves.isEmpty()) {
        EmptyChartNote("No move records available for Errors.", modifier)
        return
    }
    val dark = isSystemInDarkTheme()
    val posColor = Quality.color(Severity.NONE, dark)
    val negColor = Quality.color(Severity.BLUNDER, dark)

    val youErrs = DoubleArray(moves.size)
    val cpuErrs = DoubleArray(moves.size)
    val cumNet = DoubleArray(moves.size)
    var cum = 0.0
    for (i in moves.indices) {
        val m = moves[i]
        val y = (if (showMoves) m.checkerError[0] else 0.0) +
            (if (showDoubles) m.doubleError[0] else 0.0) +
            (if (showTakes) m.takeError[0] else 0.0)
        val c = (if (showMoves) m.checkerError[1] else 0.0) +
            (if (showDoubles) m.doubleError[1] else 0.0) +
            (if (showTakes) m.takeError[1] else 0.0)
        youErrs[i] = y
        cpuErrs[i] = c
        cum += (c - y)
        cumNet[i] = cum
    }

    val minVal = minOf(youErrs.maxOrNull()?.let { -it } ?: 0.0, cumNet.minOrNull() ?: 0.0)
    val maxVal = maxOf(cpuErrs.maxOrNull() ?: 0.0, cumNet.maxOrNull() ?: 0.0)
    val (yMin, yMax, ticks) = computeAxisTicks(minVal, maxVal, minSpan = 0.05, includeZero = true, targetTicks = 6) { v ->
        String.format(Locale.US, "%.2f", v)
    }
    val ink = MaterialTheme.colorScheme.onSurface
    val outlineVar = MaterialTheme.colorScheme.outlineVariant

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem("$cpuLabel err ↑", colors.cpu, colors.cpuRim),
            ChartLegendItem("$youLabel err ↓", colors.human, colors.humanRim),
            ChartLegendItem("Net line", posColor),
        ),
        totalItems = moves.size,
        stepDp = 14.dp,
        unitLabel = "Moves",
        yMin = yMin,
        yMax = yMax,
        yTicks = ticks,
        xTickLabel = { i -> if (i % 4 == 0) "${i + 1}" else null },
        controls = {
            ChartCheckbox("Moves", showMoves) { showMoves = it }
            ChartCheckbox("Doubles", showDoubles) { showDoubles = it }
            ChartCheckbox("Takes", showTakes) { showTakes = it }
        },
    ) { geom ->
        drawHorizontalGrid(geom, ticks, ink, outlineVar)
        val y0 = geom.yOf(0.0)
        val bw = (geom.stepPx * 0.72f).coerceAtLeast(3f)
        for (i in moves.indices) {
            val cx = geom.xCenter(i)
            val c = cpuErrs[i]
            if (c > 0.0005) {
                val top = geom.yOf(c)
                drawRect(colors.cpu, Offset(cx - bw / 2f, top), Size(bw, (y0 - top).coerceAtLeast(2f)))
                drawRect(colors.cpuRim, Offset(cx - bw / 2f, top), Size(bw, (y0 - top).coerceAtLeast(2f)), style = Stroke(0.9f))
            }
            val y = youErrs[i]
            if (y > 0.0005) {
                val bot = geom.yOf(-y)
                drawRect(colors.human, Offset(cx - bw / 2f, y0), Size(bw, (bot - y0).coerceAtLeast(2f)))
                drawRect(colors.humanRim, Offset(cx - bw / 2f, y0), Size(bw, (bot - y0).coerceAtLeast(2f)), style = Stroke(0.9f))
            }
        }
        val strokePx = 2.6.dp.toPx()
        for (i in 0 until moves.size - 1) {
            val v1 = cumNet[i]
            val v2 = cumNet[i + 1]
            val lineCol = if (v1 + v2 >= 0.0) posColor else negColor
            drawLine(
                color = lineCol,
                start = Offset(geom.xCenter(i), geom.yOf(v1)),
                end = Offset(geom.xCenter(i + 1), geom.yOf(v2)),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MatchLuckChart(match: MatchAnalytics, colors: BoardColors, modifier: Modifier = Modifier) {
    val isMatch = match.matchLength > 0
    var unitOrdinal by rememberSaveable(isMatch) { mutableIntStateOf(ChartMetricUnit.PER_MOVE.ordinal) }
    val unit = ChartMetricUnit.entries.getOrElse(unitOrdinal) { ChartMetricUnit.PER_MOVE }
    val hasLuck = match.games.any { it.luckRolls.any { r -> r.signedLuckEmg != null } || it.playerStats.any { p -> p.rolls > 0 } }
    if (!hasLuck) {
        EmptyChartNote("No luck data available.", modifier)
        return
    }

    fun gameValue(g: GameAnalytics): Double {
        return when (unit) {
            ChartMetricUnit.COST -> if (isMatch) {
                (g.playerStats[0].luckMwcCost - g.playerStats[1].luckMwcCost) * 100.0
            } else {
                g.playerStats[0].luckWeightedEmg - g.playerStats[1].luckWeightedEmg
            }
            ChartMetricUnit.EQUITY -> g.playerStats[0].luckWeightedEmg - g.playerStats[1].luckWeightedEmg
            ChartMetricUnit.PER_MOVE -> {
                val rolls = g.playerStats[0].rolls + g.playerStats[1].rolls
                if (rolls == 0) 0.0 else (g.playerStats[0].luckEmg - g.playerStats[1].luckEmg) / rolls
            }
        }
    }

    val totalVal = when (unit) {
        ChartMetricUnit.COST -> if (isMatch) (match.playerStats[0].luckMwcCost - match.playerStats[1].luckMwcCost) * 100.0
        else match.playerStats[0].luckWeightedEmg - match.playerStats[1].luckWeightedEmg
        ChartMetricUnit.EQUITY -> match.playerStats[0].luckWeightedEmg - match.playerStats[1].luckWeightedEmg
        ChartMetricUnit.PER_MOVE -> {
            val rolls = match.playerStats[0].rolls + match.playerStats[1].rolls
            if (rolls == 0) 0.0 else (match.playerStats[0].luckEmg - match.playerStats[1].luckEmg) / rolls
        }
    }

    val bars = match.games.map { "Game ${it.gameNumber}" to gameValue(it) } + ("Total" to totalVal)
    val minVal = bars.minOfOrNull { it.second } ?: 0.0
    val maxVal = bars.maxOfOrNull { it.second } ?: 0.0
    val minSpan = when (unit) {
        ChartMetricUnit.COST -> 1.0
        ChartMetricUnit.EQUITY -> 0.1
        ChartMetricUnit.PER_MOVE -> 0.02
    }
    val (yMin, yMax, ticks) = computeAxisTicks(minVal, maxVal, minSpan = minSpan, includeZero = true, targetTicks = 6) { v ->
        when (unit) {
            ChartMetricUnit.COST -> if (isMatch) String.format(Locale.US, "%.1f%%", v) else String.format(Locale.US, "%.2f", v)
            ChartMetricUnit.EQUITY -> String.format(Locale.US, "%.2f", v)
            ChartMetricUnit.PER_MOVE -> String.format(Locale.US, "%.3f", v)
        }
    }
    val ink = MaterialTheme.colorScheme.onSurface
    val outline = MaterialTheme.colorScheme.outline
    val outlineVar = MaterialTheme.colorScheme.outlineVariant

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem("Lucky (+)", colors.human, colors.humanRim),
            ChartLegendItem("Unlucky (−)", colors.cpu, colors.cpuRim),
        ),
        totalItems = bars.size,
        stepDp = 96.dp,
        unitLabel = "Games",
        groupLabels = bars.map { it.first },
        yMin = yMin,
        yMax = yMax,
        yTicks = ticks,
        xTickLabel = { i -> bars[i].first },
        controls = {
            if (isMatch) ChartRadio("Show as Cost", unit == ChartMetricUnit.COST) { unitOrdinal = ChartMetricUnit.COST.ordinal }
            ChartRadio("Show as Equity", unit == ChartMetricUnit.EQUITY) { unitOrdinal = ChartMetricUnit.EQUITY.ordinal }
            ChartRadio("Show as per move", unit == ChartMetricUnit.PER_MOVE) { unitOrdinal = ChartMetricUnit.PER_MOVE.ordinal }
        },
    ) { geom ->
        drawHorizontalGrid(geom, ticks, ink, outlineVar)
        val y0 = geom.yOf(0.0)
        val bw = (geom.stepPx * 0.44f).coerceAtMost(44.dp.toPx())
        bars.forEachIndexed { i, (_, v) ->
            if (i == bars.lastIndex && bars.size > 1) {
                val sepX = i * geom.stepPx
                drawLine(outline, Offset(sepX, geom.plotTop), Offset(sepX, geom.plotBottom), strokeWidth = 1.4f)
            }
            if (abs(v) < 1e-6) return@forEachIndexed
            val cx = geom.xCenter(i)
            val yVal = geom.yOf(v)
            val top = minOf(y0, yVal)
            val h = abs(yVal - y0).coerceAtLeast(3f)
            val fill = if (v >= 0.0) colors.human else colors.cpu
            val rim = if (v >= 0.0) colors.humanRim else colors.cpuRim
            drawRect(fill, Offset(cx - bw / 2f, top), Size(bw, h))
            drawRect(rim, Offset(cx - bw / 2f, top), Size(bw, h), style = Stroke(1f))
        }
    }
}

@Composable
fun GameLuckChart(
    game: GameAnalytics,
    matchLength: Int,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    modifier: Modifier = Modifier,
) {
    val isMatch = matchLength > 0
    var showAsCost by rememberSaveable(isMatch) { mutableStateOf(isMatch) }
    val rolls = game.luckRolls
    if (rolls.isEmpty() || rolls.all { it.signedLuckEmg == null }) {
        EmptyChartNote("No roll luck data available.", modifier)
        return
    }

    val vals = rolls.map { r ->
        if (showAsCost && isMatch) r.signedLuckMwc?.times(100.0)
        else r.signedLuckWeightedEmg
    }
    val cumArr = DoubleArray(vals.size)
    var cum = 0.0
    for (i in vals.indices) {
        cum += vals[i] ?: 0.0
        cumArr[i] = cum
    }
    val nonNull = vals.filterNotNull()
    val minVal = minOf(nonNull.minOrNull() ?: 0.0, cumArr.minOrNull() ?: 0.0)
    val maxVal = maxOf(nonNull.maxOrNull() ?: 0.0, cumArr.maxOrNull() ?: 0.0)
    val (yMin, yMax, ticks) = computeAxisTicks(
        minVal = minVal,
        maxVal = maxVal,
        minSpan = if (showAsCost && isMatch) 1.0 else 0.1,
        includeZero = true,
        targetTicks = 6,
    ) { v ->
        if (showAsCost && isMatch) String.format(Locale.US, "%.1f%%", v)
        else String.format(Locale.US, "%.2f", v)
    }
    val ink = MaterialTheme.colorScheme.onSurface
    val outlineVar = MaterialTheme.colorScheme.outlineVariant

    StickyYAxisChart(
        modifier = modifier,
        legend = listOf(
            ChartLegendItem(youLabel, colors.human, colors.humanRim),
            ChartLegendItem(cpuLabel, colors.cpu, colors.cpuRim),
        ),
        totalItems = rolls.size,
        stepDp = 14.dp,
        unitLabel = "Rolls",
        yMin = yMin,
        yMax = yMax,
        yTicks = ticks,
        xTickLabel = { i -> if (i % 4 == 0) "${i + 1}" else null },
        controls = if (isMatch) ({
            ChartCheckbox("Show as Cost", showAsCost) { showAsCost = it }
        }) else null,
    ) { geom ->
        drawHorizontalGrid(geom, ticks, ink, outlineVar)
        val y0 = geom.yOf(0.0)
        val bw = (geom.stepPx * 0.72f).coerceAtLeast(3f)
        for (i in vals.indices) {
            val v = vals[i] ?: continue
            val cx = geom.xCenter(i)
            val yVal = geom.yOf(v)
            val h = abs(yVal - y0)
            if (h > 1.5f) {
                val top = minOf(y0, yVal)
                val fill = if (v >= 0.0) colors.human else colors.cpu
                val rim = if (v >= 0.0) colors.humanRim else colors.cpuRim
                drawRect(fill, Offset(cx - bw / 2f, top), Size(bw, h))
                drawRect(rim, Offset(cx - bw / 2f, top), Size(bw, h), style = Stroke(0.8f))
            }
        }
        val strokePx = 2.6.dp.toPx()
        for (i in 0 until cumArr.size - 1) {
            if (vals[i] == null || vals[i + 1] == null) continue
            val v1 = cumArr[i]
            val v2 = cumArr[i + 1]
            val lineCol = if (v2 >= 0.0) colors.human else colors.cpu
            drawLine(
                color = lineCol,
                start = Offset(geom.xCenter(i), geom.yOf(v1)),
                end = Offset(geom.xCenter(i + 1), geom.yOf(v2)),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }
    }
}

private class ChartPlotGeometry(
    val plotTop: Float,
    val plotBottom: Float,
    val plotWidthPx: Float,
    val stepPx: Float,
    val yMin: Double,
    val yMax: Double,
) {
    fun xCenter(i: Int): Float = (i + 0.5f) * stepPx
    fun yOf(v: Double): Float {
        val span = (yMax - yMin).coerceAtLeast(1e-9)
        val frac = ((v - yMin) / span).coerceIn(-0.05, 1.05)
        return (plotBottom - frac * (plotBottom - plotTop)).toFloat()
    }
}

private fun DrawScope.drawHorizontalGrid(geom: ChartPlotGeometry, ticks: List<YTick>, ink: Color, outlineVar: Color) {
    for (t in ticks) {
        val yy = geom.yOf(t.value)
        val isZero = abs(t.value) < 1e-6
        drawLine(
            color = if (isZero) ink else outlineVar,
            start = Offset(0f, yy),
            end = Offset(geom.plotWidthPx, yy),
            strokeWidth = if (isZero) 1.5f else 1f,
            pathEffect = if (isZero) null else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StickyYAxisChart(
    modifier: Modifier = Modifier,
    legend: List<ChartLegendItem>,
    totalItems: Int,
    stepDp: Dp,
    unitLabel: String,
    groupLabels: List<String>? = null,
    yMin: Double,
    yMax: Double,
    yTicks: List<YTick>,
    xTickLabel: (Int) -> String?,
    controls: (@Composable () -> Unit)? = null,
    drawPlot: DrawScope.(ChartPlotGeometry) -> Unit,
) {
    val density = LocalDensity.current
    val measurer: TextMeasurer = rememberTextMeasurer()
    val scrollState = rememberScrollState()
    val yAxisWidth = 54.dp
    val topPadDp = 12.dp
    val xAxisHeightDp = 28.dp

    val surface = MaterialTheme.colorScheme.surface
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val surfaceCont = MaterialTheme.colorScheme.surfaceContainer
    val ink = MaterialTheme.colorScheme.onSurface
    val inkVar = MaterialTheme.colorScheme.onSurfaceVariant
    val outline = MaterialTheme.colorScheme.outline
    val outlineVar = MaterialTheme.colorScheme.outlineVariant

    Column(modifier.fillMaxSize().background(surface)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val viewportPlotPx = (with(density) { (maxWidth - yAxisWidth).toPx() }).coerceAtLeast(1f)
            val rawStepPx = with(density) { stepDp.toPx() }
            val minContentPx = totalItems.coerceAtLeast(1) * rawStepPx
            val stretches = minContentPx < viewportPlotPx
            val effectiveStepPx = if (stretches) viewportPlotPx / totalItems.coerceAtLeast(1) else rawStepPx
            val plotWidthDp = with(density) { maxOf(viewportPlotPx, minContentPx).toDp() }

            val first = (floor(scrollState.value / effectiveStepPx).toInt() + 1).coerceIn(1, totalItems.coerceAtLeast(1))
            val last = (ceil((scrollState.value + viewportPlotPx - 2f) / effectiveStepPx).toInt()).coerceIn(first, totalItems.coerceAtLeast(1))
            val rangeText = if (groupLabels != null && groupLabels.size == totalItems) {
                if (first == 1 && last == totalItems) "All ${groupLabels.size} cols"
                else "${groupLabels[first - 1]}–${groupLabels[last - 1]}"
            } else {
                "$unitLabel $first–$last of $totalItems"
            }

            Column(Modifier.fillMaxSize()) {
                // One-line legend + visible range overlay at top
                Row(
                    Modifier.fillMaxWidth().background(surfaceLow).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        legend.forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(10.dp)
                                        .background(item.color)
                                        .border(1.dp, item.rim ?: outline),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Text(
                        rangeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1,
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(outlineVar))

                if (controls != null) {
                    FlowRow(
                        Modifier.fillMaxWidth().background(surfaceCont).padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) { controls() }
                    Box(Modifier.fillMaxWidth().height(1.dp).background(outlineVar))
                }

                // Pinned Y-axis + horizontally scrolling plot
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    Canvas(Modifier.width(yAxisWidth).fillMaxHeight().background(surface)) {
                        val plotTop = topPadDp.toPx()
                        val plotBottom = (size.height - xAxisHeightDp.toPx()).coerceAtLeast(plotTop + 1f)
                        val span = (yMax - yMin).coerceAtLeast(1e-9)
                        drawLine(outline, Offset(size.width - 1f, 0f), Offset(size.width - 1f, size.height), strokeWidth = 1.2f)
                        drawLine(outline, Offset(0f, plotBottom), Offset(size.width, plotBottom), strokeWidth = 1f)
                        for (t in yTicks) {
                            val frac = ((t.value - yMin) / span).coerceIn(0.0, 1.0)
                            val yy = (plotBottom - frac * (plotBottom - plotTop)).toFloat()
                            val lbl = measurer.measure(
                                t.label,
                                TextStyle(color = inkVar, fontSize = 11.sp, fontFamily = FontFamily.Monospace),
                            )
                            val tx = (size.width - lbl.size.width - 6.dp.toPx()).coerceAtLeast(2f)
                            val ty = (yy - lbl.size.height / 2f).coerceIn(0f, (plotBottom - lbl.size.height).coerceAtLeast(0f))
                            drawText(lbl, topLeft = Offset(tx, ty))
                        }
                    }

                    Box(Modifier.weight(1f).fillMaxHeight().horizontalScroll(scrollState)) {
                        Canvas(Modifier.width(plotWidthDp).fillMaxHeight()) {
                            val plotTop = topPadDp.toPx()
                            val plotBottom = (size.height - xAxisHeightDp.toPx()).coerceAtLeast(plotTop + 1f)
                            val geom = ChartPlotGeometry(
                                plotTop = plotTop,
                                plotBottom = plotBottom,
                                plotWidthPx = size.width,
                                stepPx = effectiveStepPx,
                                yMin = yMin,
                                yMax = yMax,
                            )
                            drawPlot(geom)

                            // X-axis footer band
                            drawRect(surfaceLow, Offset(0f, plotBottom), Size(size.width, size.height - plotBottom))
                            drawLine(outline, Offset(0f, plotBottom), Offset(size.width, plotBottom), strokeWidth = 1.2f)
                            for (i in 0 until totalItems) {
                                val label = xTickLabel(i) ?: continue
                                val lbl = measurer.measure(label, TextStyle(color = ink, fontSize = 11.sp))
                                val tx = (geom.xCenter(i) - lbl.size.width / 2f).coerceIn(2f, (size.width - lbl.size.width - 2f).coerceAtLeast(2f))
                                val ty = plotBottom + (size.height - plotBottom - lbl.size.height) / 2f
                                drawText(lbl, topLeft = Offset(tx, ty))
                            }
                        }
                    }
                }

                // Bottom scroll hint & scrollbar thumb when horizontally scrollable
                val scrollable = scrollState.maxValue > 2 && scrollState.maxValue != Int.MAX_VALUE
                if (scrollable) {
                    val pct = (100f * scrollState.value / scrollState.maxValue).toInt().coerceIn(0, 100)
                    Column(Modifier.fillMaxWidth().background(surfaceLow)) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(outlineVar))
                        Canvas(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 3.dp).height(3.dp)) {
                            val w = size.width
                            val thumbW = (w * w / (w + scrollState.maxValue)).coerceAtLeast(24.dp.toPx())
                            val x = (w - thumbW) * scrollState.value / scrollState.maxValue
                            drawRoundRect(outlineVar.copy(alpha = 0.5f), cornerRadius = CornerRadius(size.height / 2))
                            drawRoundRect(outline, topLeft = Offset(x, 0f), size = Size(thumbW, size.height), cornerRadius = CornerRadius(size.height / 2))
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Swipe sideways ↔ (Y-axis pinned)", style = MaterialTheme.typography.labelSmall, color = inkVar)
                            Text("$rangeText ($pct%)", style = MaterialTheme.typography.labelSmall, color = inkVar)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCheckbox(label: String, checked: Boolean, swatch: Color? = null, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.heightIn(min = 44.dp)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (swatch != null) {
            Box(Modifier.size(10.dp).background(swatch).border(1.dp, MaterialTheme.colorScheme.outline))
            Spacer(Modifier.width(4.dp))
        }
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun ChartRadio(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.heightIn(min = 44.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun EmptyChartNote(message: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
