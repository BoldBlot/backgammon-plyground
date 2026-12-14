package com.boldblot.backgammonplyground.ui.review

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.core.GameAnalytics
import com.boldblot.backgammonplyground.core.MatchAnalytics
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PlayerDiceStats
import com.boldblot.backgammonplyground.core.PlayerSummaryStats
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.WinType
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.components.CheckerIcon
import com.boldblot.backgammonplyground.ui.components.fmt
import com.boldblot.backgammonplyground.ui.components.scrollIndicator
import com.boldblot.backgammonplyground.ui.theme.Quality
import java.util.Locale
import kotlin.math.abs

enum class SummaryViewKind(val label: String) {
    SUMMARY("Summary"),
    GAME_PER_GAME("Game per Game"),
    PROGRESSION("Match progression"),
    WIN_CHANCES("Winning chances"),
    EQUITY("Equity"),
    ERRORS("Errors"),
    LUCK("Luck"),
    DICE("Dice");

    companion object {
        val matchViews = listOf(SUMMARY, GAME_PER_GAME, PROGRESSION, ERRORS, LUCK, DICE)
        val gameViews = listOf(SUMMARY, WIN_CHANCES, EQUITY, ERRORS, LUCK, DICE)
    }
}

private data class CellValue(val primary: String, val secondary: String? = null)

private enum class RowStyle { NORMAL, STRONG, INDENT, INDENT2 }

private data class XgTableRow(
    val label: String,
    val you: CellValue,
    val cpu: CellValue,
    val style: RowStyle = RowStyle.NORMAL,
    val sectionTop: Boolean = false,
)

private fun fmtSigned(v: Double, digits: Int): String =
    String.format(Locale.US, "%+.${digits}f", if (abs(v) < 0.5 * Math.pow(10.0, -digits.toDouble())) 0.0 else v)

private fun fmtCostCell(emg: Double, mwc: Double, isMatch: Boolean, hasDetailed: Boolean): CellValue {
    val emgStr = fmtSigned(emg, 3)
    if (!isMatch || !hasDetailed) return CellValue(emgStr)
    val pctStr = String.format(Locale.US, "(%+.2f%%)", if (abs(mwc) < 0.00005) 0.0 else mwc * 100.0)
    return CellValue(emgStr, pctStr)
}

private fun ratingCell(pr: Double?, avgError: Double?): CellValue {
    if (pr == null || avgError == null) return CellValue("—")
    return CellValue(XgRules.ratingName(pr), "(${fmtSigned(-avgError, 4)})")
}

private fun luckHeaderCell(luckEmg: Double, rolls: Int): CellValue {
    val label = XgRules.luckRating(luckEmg, rolls) ?: return CellValue("—")
    return CellValue(label, "(${fmtSigned(luckEmg / rolls, 4)})")
}

private fun buildXgRows(
    you: PlayerSummaryStats,
    cpu: PlayerSummaryStats,
    isMatch: Boolean,
    showMatchRows: Boolean,
    luckBasedMwc: Pair<Double, Double>?,
    luckBasedElo: Pair<Int, Int>?,
): List<XgTableRow> {
    val rows = mutableListOf<XgTableRow>()
    rows += XgTableRow(
        "• Level of Play",
        ratingCell(you.pr, you.avgError),
        ratingCell(cpu.pr, cpu.avgError),
        RowStyle.STRONG,
    )
    rows += XgTableRow(
        "• Performance Rating",
        CellValue(you.pr?.let { fmt(it, 2) } ?: "—"),
        CellValue(cpu.pr?.let { fmt(it, 2) } ?: "—"),
        RowStyle.STRONG,
    )
    rows += XgTableRow(
        "• Checker Play",
        ratingCell(you.checkerPr, you.avgCheckerError),
        ratingCell(cpu.checkerPr, cpu.avgCheckerError),
        RowStyle.STRONG,
    )
    rows += XgTableRow(
        "• Cube Play",
        ratingCell(you.cubePr, you.avgCubeError),
        ratingCell(cpu.cubePr, cpu.avgCubeError),
        RowStyle.STRONG,
    )
    rows += XgTableRow(
        "• Luck",
        luckHeaderCell(you.luckEmg, you.rolls),
        luckHeaderCell(cpu.luckEmg, cpu.rolls),
        RowStyle.STRONG,
    )

    // Total Errors
    rows += XgTableRow(
        "• Total Errors (Blunders)",
        CellValue("${you.totalMistakes}", "(${you.totalBlunders})"),
        CellValue("${cpu.totalMistakes}", "(${cpu.totalBlunders})"),
        RowStyle.STRONG,
        sectionTop = true,
    )
    rows += XgTableRow(
        "Equity (Cost)",
        fmtCostCell(-you.totalError, -you.totalMwcCost, isMatch, you.hasDetailed),
        fmtCostCell(-cpu.totalError, -cpu.totalMwcCost, isMatch, cpu.hasDetailed),
        RowStyle.INDENT,
    )
    rows += XgTableRow(
        "Decisions",
        CellValue("${you.decisions}"),
        CellValue("${cpu.decisions}"),
        RowStyle.INDENT,
    )

    // Checker Errors
    rows += XgTableRow(
        "• Checker Errors (Blunders)",
        CellValue("${you.checkerMistakes}", "(${you.checkerBlunders})"),
        CellValue("${cpu.checkerMistakes}", "(${cpu.checkerBlunders})"),
        RowStyle.STRONG,
        sectionTop = true,
    )
    rows += XgTableRow(
        "Equity (Cost)",
        fmtCostCell(-you.checkerError, -you.checkerMwcCost, isMatch, you.hasDetailed),
        fmtCostCell(-cpu.checkerError, -cpu.checkerMwcCost, isMatch, cpu.hasDetailed),
        RowStyle.INDENT,
    )
    rows += XgTableRow(
        "Unforced Moves",
        CellValue("${you.checkerDecisions}"),
        CellValue("${cpu.checkerDecisions}"),
        RowStyle.INDENT,
    )

    // Doubles
    val showDoubleDetail = showMatchRows || you.doubleMistakes + cpu.doubleMistakes > 0 ||
        you.doubleError > 0.0005 || cpu.doubleError > 0.0005
    if (showDoubleDetail) {
        rows += XgTableRow(
            "• Doubles (Blunders)",
            CellValue("${you.doubleMistakes}", "(${you.doubleBlunders})"),
            CellValue("${cpu.doubleMistakes}", "(${cpu.doubleBlunders})"),
            RowStyle.STRONG,
            sectionTop = true,
        )
        rows += XgTableRow(
            "Equity (Cost)",
            fmtCostCell(-you.doubleError, -you.doubleMwcCost, isMatch, you.hasDetailed),
            fmtCostCell(-cpu.doubleError, -cpu.doubleMwcCost, isMatch, cpu.hasDetailed),
            RowStyle.INDENT,
        )
        rows += XgTableRow(
            "– Wrong Doubles",
            if (!you.hasDetailed) CellValue("—") else if (you.wrongDoubleError < 0.0005) CellValue("—") else fmtCostCell(-you.wrongDoubleError, -you.wrongDoubleMwcCost, isMatch, true),
            if (!cpu.hasDetailed) CellValue("—") else if (cpu.wrongDoubleError < 0.0005) CellValue("—") else fmtCostCell(-cpu.wrongDoubleError, -cpu.wrongDoubleMwcCost, isMatch, true),
            RowStyle.INDENT2,
        )
        rows += XgTableRow(
            "– Missed Doubles",
            if (!you.hasDetailed) CellValue("—") else if (you.missedDoubleError < 0.0005) CellValue("—") else fmtCostCell(-you.missedDoubleError, -you.missedDoubleMwcCost, isMatch, true),
            if (!cpu.hasDetailed) CellValue("—") else if (cpu.missedDoubleError < 0.0005) CellValue("—") else fmtCostCell(-cpu.missedDoubleError, -cpu.missedDoubleMwcCost, isMatch, true),
            RowStyle.INDENT2,
        )
        rows += XgTableRow(
            "Cube Decisions",
            CellValue(if (you.doubleDecisions == 0) "None" else "${you.doubleDecisions}"),
            CellValue(if (cpu.doubleDecisions == 0) "None" else "${cpu.doubleDecisions}"),
            RowStyle.INDENT,
        )
    } else {
        rows += XgTableRow(
            "• Cube Decisions",
            CellValue(if (you.doubleDecisions == 0) "None" else "${you.doubleDecisions}"),
            CellValue(if (cpu.doubleDecisions == 0) "None" else "${cpu.doubleDecisions}"),
            RowStyle.STRONG,
            sectionTop = true,
        )
    }

    // Takes
    val showTakeDetail = showMatchRows || you.takeMistakes + cpu.takeMistakes > 0 ||
        you.takeError > 0.0005 || cpu.takeError > 0.0005
    if (showTakeDetail) {
        rows += XgTableRow(
            "• Takes (Blunders)",
            CellValue("${you.takeMistakes}", "(${you.takeBlunders})"),
            CellValue("${cpu.takeMistakes}", "(${cpu.takeBlunders})"),
            RowStyle.STRONG,
            sectionTop = true,
        )
        rows += XgTableRow(
            "Equity (Cost)",
            fmtCostCell(-you.takeError, -you.takeMwcCost, isMatch, you.hasDetailed),
            fmtCostCell(-cpu.takeError, -cpu.takeMwcCost, isMatch, cpu.hasDetailed),
            RowStyle.INDENT,
        )
        rows += XgTableRow(
            "– Wrong Takes",
            if (!you.hasDetailed) CellValue("—") else if (you.wrongTakeError < 0.0005) CellValue("—") else fmtCostCell(-you.wrongTakeError, -you.wrongTakeMwcCost, isMatch, true),
            if (!cpu.hasDetailed) CellValue("—") else if (cpu.wrongTakeError < 0.0005) CellValue("—") else fmtCostCell(-cpu.wrongTakeError, -cpu.wrongTakeMwcCost, isMatch, true),
            RowStyle.INDENT2,
        )
        rows += XgTableRow(
            "– Wrong Passes",
            if (!you.hasDetailed) CellValue("—") else if (you.wrongPassError < 0.0005) CellValue("—") else fmtCostCell(-you.wrongPassError, -you.wrongPassMwcCost, isMatch, true),
            if (!cpu.hasDetailed) CellValue("—") else if (cpu.wrongPassError < 0.0005) CellValue("—") else fmtCostCell(-cpu.wrongPassError, -cpu.wrongPassMwcCost, isMatch, true),
            RowStyle.INDENT2,
        )
        rows += XgTableRow(
            "Take Decisions",
            CellValue(if (you.takeDecisions == 0) "None" else "${you.takeDecisions}"),
            CellValue(if (cpu.takeDecisions == 0) "None" else "${cpu.takeDecisions}"),
            RowStyle.INDENT,
        )
    } else {
        rows += XgTableRow(
            "• Take Decisions",
            CellValue(if (you.takeDecisions == 0) "None" else "${you.takeDecisions}"),
            CellValue(if (cpu.takeDecisions == 0) "None" else "${cpu.takeDecisions}"),
            RowStyle.STRONG,
            sectionTop = true,
        )
    }

    // Jokers / Luck
    rows += XgTableRow(
        "• Jokers",
        CellValue(if (you.hasDetailed) "${you.jokers}" else "—"),
        CellValue(if (cpu.hasDetailed) "${cpu.jokers}" else "—"),
        RowStyle.STRONG,
        sectionTop = true,
    )
    rows += XgTableRow(
        "Luck (Cost)",
        if (you.hasDetailed) fmtCostCell(you.luckWeightedEmg, you.luckMwcCost, isMatch, true)
        else CellValue(fmtSigned(you.luckEmg, 3)),
        if (cpu.hasDetailed) fmtCostCell(cpu.luckWeightedEmg, cpu.luckMwcCost, isMatch, true)
        else CellValue(fmtSigned(cpu.luckEmg, 3)),
        RowStyle.INDENT,
    )
    rows += XgTableRow(
        "Rolls",
        CellValue("${you.rolls}"),
        CellValue("${cpu.rolls}"),
        RowStyle.INDENT,
    )
    if (showMatchRows && isMatch) {
        rows += XgTableRow(
            "Luck based rating",
            CellValue(luckBasedMwc?.first?.let { "${fmt(it * 100.0, 2)}% favourite" } ?: "—"),
            CellValue(luckBasedMwc?.second?.let { "${fmt(it * 100.0, 2)}% favourite" } ?: "—"),
            RowStyle.INDENT,
        )
        rows += XgTableRow(
            "Luck based Elo",
            CellValue(luckBasedElo?.first?.toString() ?: "—"),
            CellValue(luckBasedElo?.second?.toString() ?: "—"),
            RowStyle.INDENT,
        )
    }
    return rows
}

@Composable
fun SummaryTableView(
    isMatchMode: Boolean,
    match: MatchAnalytics?,
    game: GameAnalytics?,
    matchLength: Int,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    winnerName: String?,
    compact: Boolean,
    modifier: Modifier = Modifier,
    banners: @Composable ColumnScope.() -> Unit = {},
    footerExtra: @Composable ColumnScope.() -> Unit = {},
) {
    val scroll = rememberScrollState()
    val isMatchPlay = matchLength > 0
    val youStats: PlayerSummaryStats
    val cpuStats: PlayerSummaryStats
    val rows: List<XgTableRow>

    if (isMatchMode && match != null) {
        youStats = match.playerStats[0]
        cpuStats = match.playerStats[1]
        val mwcPair = if (match.humanLuckBasedMwc != null && match.cpuLuckBasedMwc != null) {
            match.humanLuckBasedMwc to match.cpuLuckBasedMwc
        } else null
        val eloPair = if (match.humanLuckBasedElo != null && match.cpuLuckBasedElo != null) {
            match.humanLuckBasedElo to match.cpuLuckBasedElo
        } else null
        rows = buildXgRows(youStats, cpuStats, isMatchPlay, showMatchRows = true, mwcPair, eloPair)
    } else if (game != null) {
        youStats = game.playerStats[0]
        cpuStats = game.playerStats[1]
        rows = buildXgRows(youStats, cpuStats, isMatchPlay, showMatchRows = false, null, null)
    } else {
        Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("No finished games yet.", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    Column(
        modifier.fillMaxSize()
            .scrollIndicator(scroll, MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceContainerHigh)
            .verticalScroll(scroll)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        banners()

        // Score / result banner
        SummaryBannerCard(
            isMatchMode = isMatchMode,
            match = match,
            game = game,
            matchLength = matchLength,
            colors = colors,
            youLabel = youLabel,
            cpuLabel = cpuLabel,
            winnerName = winnerName,
        )

        // Plain continuous XG table
        Column(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
            // Table header
            Row(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(Modifier.weight(0.44f))
                PlayerHeaderCell(youLabel, colors.human, colors.humanRim, Modifier.weight(0.28f))
                PlayerHeaderCell(cpuLabel, colors.cpu, colors.cpuRim, Modifier.weight(0.28f))
            }
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

            rows.forEachIndexed { idx, row ->
                if (row.sectionTop) {
                    HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                } else if (idx > 0) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
                val bold = row.style == RowStyle.STRONG
                val startPad = when (row.style) {
                    RowStyle.INDENT -> 14.dp
                    RowStyle.INDENT2 -> 22.dp
                    else -> 8.dp
                }
                val labelColor = if (row.style == RowStyle.INDENT || row.style == RowStyle.INDENT2) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 34.dp)
                        .padding(start = startPad, end = 8.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        row.label,
                        Modifier.weight(0.44f).padding(end = 4.dp),
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                        color = labelColor,
                        lineHeight = 15.sp,
                    )
                    SummaryValueCell(row.you, bold, compact, Modifier.weight(0.28f))
                    SummaryValueCell(row.cpu, bold, compact, Modifier.weight(0.28f))
                }
            }
        }

        Text(
            "Luck: each player's rolls compared with the average roll in the same position, so both " +
                "players can be lucky; the net luck shows who was luckier.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        footerExtra()
    }
}

@Composable
private fun SummaryBannerCard(
    isMatchMode: Boolean,
    match: MatchAnalytics?,
    game: GameAnalytics?,
    matchLength: Int,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    winnerName: String?,
) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (isMatchMode && match != null) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                CheckerIcon(colors.human, rim = colors.humanRim)
                Text(
                    "$youLabel ${match.scoreAfter[0]} – ${match.scoreAfter[1]} $cpuLabel",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                CheckerIcon(colors.cpu, rim = colors.cpuRim)
            }
            val head = if (matchLength > 0) "${matchLength}-pt match" else "Unlimited session"
            val gamesText = "${match.games.size} game${if (match.games.size == 1) "" else "s"}"
            val wonText = winnerName?.let { " · Winner: $it" } ?: ""
            val eloText = if (match.eloBefore != null && match.eloAfter != null) {
                val delta = match.eloAfter - match.eloBefore
                val sign = if (delta >= 0) "+" else "−"
                " · FIBS: ${fmt(match.eloBefore, 1)} → ${fmt(match.eloAfter, 1)} ($sign${fmt(abs(delta), 1)})"
            } else ""
            Text(
                "$head · $gamesText$wonText$eloText",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (game != null) {
            val res = game.result
            val winnerColor = if (res.winner == Player.HUMAN) colors.human else colors.cpu
            val winnerRim = if (res.winner == Player.HUMAN) colors.humanRim else colors.cpuRim
            val who = if (res.winner == Player.HUMAN) youLabel else cpuLabel
            val kind = when (res.type) {
                WinType.SINGLE -> if (res.byPass) "by a pass" else "single"
                WinType.GAMMON -> "gammon"
                WinType.BACKGAMMON -> "backgammon"
            }
            val resigned = if (res.resigned) ", resigned" else ""
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                CheckerIcon(winnerColor, rim = winnerRim)
                Text(
                    "$who +${res.points} ($kind$resigned) · before ${game.scoreBefore[0]}–${game.scoreBefore[1]}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            val countText = match?.let { "Game ${game.gameNumber} of ${it.games.size}" } ?: "Game ${game.gameNumber}"
            val rollsTotal = game.playerStats[0].rolls + game.playerStats[1].rolls
            Text(
                "$countText · Cube ${game.finalCube}× · $rollsTotal rolls" + if (game.crawford) " · Crawford" else "",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PlayerHeaderCell(name: String, color: Color, rim: Color, modifier: Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        CheckerIcon(color, rim = rim)
        Spacer(Modifier.width(4.dp))
        Text(
            name,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SummaryValueCell(cell: CellValue, bold: Boolean, compact: Boolean, modifier: Modifier) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    val primarySize = if (compact) 12.sp else 12.5.sp
    if (cell.secondary == null) {
        Text(
            cell.primary,
            modifier = modifier.padding(start = 4.dp),
            fontSize = primarySize,
            fontWeight = weight,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 15.sp,
        )
    } else if (compact) {
        Column(modifier.padding(start = 4.dp), horizontalAlignment = Alignment.End) {
            Text(
                cell.primary,
                fontSize = primarySize,
                fontWeight = weight,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 14.sp,
            )
            Text(
                cell.secondary,
                fontSize = 11.sp,
                fontWeight = weight,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 13.sp,
            )
        }
    } else {
        Text(
            "${cell.primary} ${cell.secondary}",
            modifier = modifier.padding(start = 4.dp),
            fontSize = primarySize,
            fontWeight = weight,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.onSurface,
            lineHeight = 15.sp,
        )
    }
}

@Composable
fun GamePerGameView(
    match: MatchAnalytics,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    onSelectGame: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dark = isSystemInDarkTheme()
    val scrollV = rememberScrollState()
    val scrollH = rememberScrollState()

    @Composable
    fun PrCell(pr: Double?, modifier: Modifier) {
        if (pr == null) {
            Text("—", modifier, fontSize = 12.sp, textAlign = TextAlign.End, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return
        }
        val rating = XgRules.ratingName(pr)
        val color = when {
            pr < 7.5 -> MaterialTheme.colorScheme.onSurface
            pr < 17.5 -> Quality.color(Severity.NONE, dark)
            pr < 22.5 -> Quality.color(Severity.ERROR, dark)
            else -> Quality.color(Severity.BLUNDER, dark)
        }
        val deco = if (pr < 2.5) TextDecoration.Underline else TextDecoration.None
        Text(
            "$rating ${fmt(pr, 2)}",
            modifier,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            textDecoration = deco,
            textAlign = TextAlign.End,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    Column(
        modifier.fillMaxSize()
            .scrollIndicator(scrollV, MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceContainerHigh)
            .verticalScroll(scrollV)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
            val wide = maxWidth >= 560.dp
            val firstColW = 92.dp
            val scoreW = 68.dp
            val prW = 154.dp
            val luckW = 112.dp

            if (wide) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Game", Modifier.weight(0.16f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Score", Modifier.weight(0.14f), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        PlayerHeaderCell(youLabel, colors.human, colors.humanRim, Modifier.weight(0.26f))
                        PlayerHeaderCell(cpuLabel, colors.cpu, colors.cpuRim, Modifier.weight(0.26f))
                        Text("$youLabel luck", Modifier.weight(0.18f), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    }
                    HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    match.gamePerGame.forEach { r ->
                        Row(
                            Modifier.fillMaxWidth()
                                .heightIn(min = 38.dp)
                                .clickable { onSelectGame(r.gameNumber) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Game ${r.gameNumber}", Modifier.weight(0.16f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${r.scoreBefore[0]} - ${r.scoreBefore[1]}", Modifier.weight(0.14f), fontSize = 12.sp, textAlign = TextAlign.End)
                            PrCell(r.youPr, Modifier.weight(0.26f).padding(start = 6.dp))
                            PrCell(r.cpuPr, Modifier.weight(0.26f).padding(start = 6.dp))
                            Text(r.youLuckLabel ?: "—", Modifier.weight(0.18f).padding(start = 6.dp), fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).heightIn(min = 38.dp).padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Overall", Modifier.weight(0.16f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("${match.scoreAfter[0]} - ${match.scoreAfter[1]}", Modifier.weight(0.14f), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        PrCell(match.playerStats[0].pr, Modifier.weight(0.26f).padding(start = 6.dp))
                        PrCell(match.playerStats[1].pr, Modifier.weight(0.26f).padding(start = 6.dp))
                        Text(
                            XgRules.luckRating(match.playerStats[0].luckEmg, match.playerStats[0].rolls) ?: "—",
                            Modifier.weight(0.18f).padding(start = 6.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1,
                        )
                    }
                }
            } else {
                // Portrait: frozen first column + horizontal scroll for player columns
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.width(firstColW)
                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(38.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text("Game", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            match.gamePerGame.forEach { r ->
                                Box(
                                    Modifier.fillMaxWidth().height(40.dp).clickable { onSelectGame(r.gameNumber) }.padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text("Game ${r.gameNumber}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)
                            Box(
                                Modifier.fillMaxWidth().height(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text("Overall", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Column(Modifier.weight(1f).horizontalScroll(scrollH)) {
                            Row(
                                Modifier.height(38.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Score", Modifier.width(scoreW), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                                PlayerHeaderCell(youLabel, colors.human, colors.humanRim, Modifier.width(prW))
                                PlayerHeaderCell(cpuLabel, colors.cpu, colors.cpuRim, Modifier.width(prW))
                                Text("$youLabel luck", Modifier.width(luckW), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            match.gamePerGame.forEach { r ->
                                Row(
                                    Modifier.height(40.dp).clickable { onSelectGame(r.gameNumber) }.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("${r.scoreBefore[0]} - ${r.scoreBefore[1]}", Modifier.width(scoreW), fontSize = 12.sp, textAlign = TextAlign.End)
                                    PrCell(r.youPr, Modifier.width(prW).padding(start = 6.dp))
                                    PrCell(r.cpuPr, Modifier.width(prW).padding(start = 6.dp))
                                    Text(r.youLuckLabel ?: "—", Modifier.width(luckW).padding(start = 6.dp), fontSize = 12.sp, textAlign = TextAlign.End, maxLines = 1)
                                }
                                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outline)
                            Row(
                                Modifier.height(40.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("${match.scoreAfter[0]} - ${match.scoreAfter[1]}", Modifier.width(scoreW), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                                PrCell(match.playerStats[0].pr, Modifier.width(prW).padding(start = 6.dp))
                                PrCell(match.playerStats[1].pr, Modifier.width(prW).padding(start = 6.dp))
                                Text(
                                    XgRules.luckRating(match.playerStats[0].luckEmg, match.playerStats[0].rolls) ?: "—",
                                    Modifier.width(luckW).padding(start = 6.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, maxLines = 1,
                                )
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Tap a game to open it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Swipe columns ↔", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

private data class DiceTableRow(
    val label: String,
    val you: String,
    val cpu: String,
    val total: String,
    val sectionTop: Boolean = false,
)

private fun buildDiceRows(you: PlayerDiceStats, cpu: PlayerDiceStats, total: PlayerDiceStats): List<DiceTableRow> {
    fun pct2(v: Double?): String = v?.let { String.format(Locale.US, "%.2f%%", it * 100.0) } ?: "—"
    fun pct3(v: Double?): String = v?.let { String.format(Locale.US, "%.3f%%", it * 100.0) } ?: "—"
    fun dec3(v: Double?): String = v?.let { String.format(Locale.US, "%.3f", it) } ?: "—"
    fun detailInt(v: Int, ok: Boolean): String = if (ok) v.toString() else "—"
    fun detailPct2(v: Double?, ok: Boolean): String = if (ok) pct2(v) else "—"
    fun detailPct3(v: Double?, ok: Boolean): String = if (ok) pct3(v) else "—"
    fun detailDec3(v: Double?, ok: Boolean): String = if (ok) dec3(v) else "—"

    return listOf(
        DiceTableRow("Total Dice", "${you.rolls}", "${cpu.rolls}", "${total.rolls}"),
        DiceTableRow("Doubles", "${you.doubles}", "${cpu.doubles}", "${total.doubles}"),
        DiceTableRow("Doubles ratio", pct2(you.doublesRatio), pct2(cpu.doublesRatio), pct2(total.doublesRatio)),
        DiceTableRow("Longest streak of double", detailInt(you.longestDoubleStreak, you.hasDetailed), detailInt(cpu.longestDoubleStreak, cpu.hasDetailed), detailInt(total.longestDoubleStreak, total.hasDetailed)),
        DiceTableRow("Average Pip", dec3(you.averagePip), dec3(cpu.averagePip), dec3(total.averagePip)),
        DiceTableRow("Entering from the bar", detailPct2(you.barEntryRate, you.hasDetailed), detailPct2(cpu.barEntryRate, cpu.hasDetailed), detailPct2(total.barEntryRate, total.hasDetailed), sectionTop = true),
        DiceTableRow("Expected value", detailPct2(you.barExpectedRate, you.hasDetailed), detailPct2(cpu.barExpectedRate, cpu.hasDetailed), detailPct2(total.barExpectedRate, total.hasDetailed)),
        DiceTableRow("Attempts", detailInt(you.barAttempts, you.hasDetailed), detailInt(cpu.barAttempts, cpu.hasDetailed), detailInt(total.barAttempts, total.hasDetailed)),
        DiceTableRow("Race Dice", detailInt(you.raceRolls, you.hasDetailed), detailInt(cpu.raceRolls, cpu.hasDetailed), detailInt(total.raceRolls, total.hasDetailed), sectionTop = true),
        DiceTableRow("Average Race Pip", detailDec3(you.raceAveragePip, you.hasDetailed), detailDec3(cpu.raceAveragePip, cpu.hasDetailed), detailDec3(total.raceAveragePip, total.hasDetailed)),
        DiceTableRow("Race Doubles", detailInt(you.raceDoubles, you.hasDetailed), detailInt(cpu.raceDoubles, cpu.hasDetailed), detailInt(total.raceDoubles, total.hasDetailed)),
        DiceTableRow("Race Doubles Ratio", detailPct3(you.raceDoublesRatio, you.hasDetailed), detailPct3(cpu.raceDoublesRatio, cpu.hasDetailed), detailPct3(total.raceDoublesRatio, total.hasDetailed)),
    )
}

@Composable
fun DiceTableView(
    you: PlayerDiceStats,
    cpu: PlayerDiceStats,
    total: PlayerDiceStats,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    modifier: Modifier = Modifier,
) {
    val rows = buildDiceRows(you, cpu, total)
    val scrollV = rememberScrollState()
    val scrollH = rememberScrollState()

    Column(
        modifier.fillMaxSize()
            .scrollIndicator(scrollV, MaterialTheme.colorScheme.outline, MaterialTheme.colorScheme.surfaceContainerHigh)
            .verticalScroll(scrollV)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        ) {
            val wide = maxWidth >= 430.dp
            if (wide) {
                Column(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Statistic", Modifier.weight(0.42f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        PlayerHeaderCell(youLabel, colors.human, colors.humanRim, Modifier.weight(0.19f))
                        PlayerHeaderCell(cpuLabel, colors.cpu, colors.cpuRim, Modifier.weight(0.19f))
                        Text("Total", Modifier.weight(0.20f), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                    }
                    HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    rows.forEachIndexed { idx, r ->
                        if (r.sectionTop) HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        else if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 34.dp).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(r.label, Modifier.weight(0.42f), fontSize = 12.5.sp)
                            Text(r.you, Modifier.weight(0.19f), fontSize = 12.5.sp, textAlign = TextAlign.End)
                            Text(r.cpu, Modifier.weight(0.19f), fontSize = 12.5.sp, textAlign = TextAlign.End)
                            Text(r.total, Modifier.weight(0.20f), fontSize = 12.5.sp, textAlign = TextAlign.End)
                        }
                    }
                }
            } else {
                val statW = 160.dp
                val valW = 82.dp
                Column(Modifier.fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.width(statW).border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Box(
                                Modifier.fillMaxWidth().height(36.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text("Statistic", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            rows.forEachIndexed { idx, r ->
                                if (r.sectionTop) HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                else if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Box(
                                    Modifier.fillMaxWidth().height(34.dp).padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Text(r.label, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Column(Modifier.weight(1f).horizontalScroll(scrollH)) {
                            Row(
                                Modifier.height(36.dp).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PlayerHeaderCell(youLabel, colors.human, colors.humanRim, Modifier.width(valW))
                                PlayerHeaderCell(cpuLabel, colors.cpu, colors.cpuRim, Modifier.width(valW))
                                Text("Total", Modifier.width(valW), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                            }
                            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            rows.forEachIndexed { idx, r ->
                                if (r.sectionTop) HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                else if (idx > 0) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    Modifier.height(34.dp).padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(r.you, Modifier.width(valW), fontSize = 12.sp, textAlign = TextAlign.End)
                                    Text(r.cpu, Modifier.width(valW), fontSize = 12.sp, textAlign = TextAlign.End)
                                    Text(r.total, Modifier.width(valW), fontSize = 12.sp, textAlign = TextAlign.End)
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text("Swipe columns ↔", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
