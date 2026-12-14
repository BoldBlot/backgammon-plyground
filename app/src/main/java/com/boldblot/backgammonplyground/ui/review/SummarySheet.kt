package com.boldblot.backgammonplyground.ui.review

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.GameAnalytics
import com.boldblot.backgammonplyground.core.MatchAnalytics
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.WinType
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.components.fmt
import com.boldblot.backgammonplyground.ui.theme.BrandRed
import com.boldblot.backgammonplyground.ui.theme.Quality

data class SummaryActions(
    val primaryLabel: String,
    val onPrimary: () -> Unit,
    val reviewLabel: String? = null,
    val reviewEnabled: Boolean = true,
    val onReview: (() -> Unit)? = null,
    val reviewMarkedEnabled: Boolean = false,
    val onReviewMarked: (() -> Unit)? = null,
    val onEndSession: (() -> Unit)? = null,
    val quizEnabled: Boolean = true,
    val onQuiz: (() -> Unit)? = null,
    val onDelete: (() -> Unit)? = null,
)

internal data class GameMenuEntry(
    val gameNumber: Int,
    val title: String,
    val subtitle: String,
)

internal fun summaryTypeLabel(showMatch: Boolean, matchLength: Int, gameNumber: Int, totalGames: Int): String = when {
    showMatch && matchLength > 0 -> "MATCH · to $matchLength"
    showMatch -> "SESSION"
    totalGames > 1 -> "GAME $gameNumber/$totalGames"
    else -> "GAME $gameNumber"
}

internal fun formatGameMenuEntry(
    game: GameAnalytics,
    youLabel: String,
    cpuLabel: String,
): GameMenuEntry {
    val winner = if (game.result.winner == Player.HUMAN) youLabel else cpuLabel
    val s0 = game.scoreBefore.getOrElse(0) { 0 }
    val s1 = game.scoreBefore.getOrElse(1) { 0 }
    val youPr = game.playerStats.getOrNull(0)?.pr?.let { fmt(it, 2) } ?: "—"
    val cpuPr = game.playerStats.getOrNull(1)?.pr?.let { fmt(it, 2) } ?: "—"
    return GameMenuEntry(
        gameNumber = game.gameNumber,
        title = "Game ${game.gameNumber} · $s0-$s1 · $winner +${game.result.points}",
        subtitle = "PR $youLabel $youPr / $cpuLabel $cpuPr",
    )
}

internal data class BottomBarOverflow(
    val deleteInOverflow: Boolean = false,
    val quizInOverflow: Boolean = false,
    val reviewMarkedInOverflow: Boolean = false,
) {
    val hasOverflow: Boolean get() = deleteInOverflow || quizInOverflow || reviewMarkedInOverflow
}

/**
 * Decides which portrait bottom-bar actions move into the ⋮ overflow when they do not fit
 * [availableWidth]: Delete moves first, then Quiz this match, then Review marked if needed.
 */
internal fun decideBottomBarOverflow(
    availableWidth: Int,
    spacing: Int,
    overflowButtonWidth: Int,
    deleteWidth: Int?,
    quizWidth: Int?,
    reviewMarkedWidth: Int?,
    fixedWidths: List<Int>,
): BottomBarOverflow {
    fun rowWidth(widths: List<Int>): Int =
        if (widths.isEmpty()) 0 else widths.sum() + spacing * (widths.size - 1)

    val all = fixedWidths + listOfNotNull(deleteWidth, quizWidth, reviewMarkedWidth)
    if (rowWidth(all) <= availableWidth) return BottomBarOverflow()

    val delOut = deleteWidth != null
    val withDelOut = listOf(overflowButtonWidth) + fixedWidths + listOfNotNull(quizWidth, reviewMarkedWidth)
    if (delOut && rowWidth(withDelOut) <= availableWidth) {
        return BottomBarOverflow(deleteInOverflow = true)
    }

    val quizOut = quizWidth != null
    val withQuizOut = listOf(overflowButtonWidth) + fixedWidths + listOfNotNull(reviewMarkedWidth)
    if (quizOut && rowWidth(withQuizOut) <= availableWidth) {
        return BottomBarOverflow(deleteInOverflow = delOut, quizInOverflow = true)
    }

    val rmOut = reviewMarkedWidth != null
    return BottomBarOverflow(deleteInOverflow = delOut, quizInOverflow = quizOut, reviewMarkedInOverflow = rmOut)
}

private val HEADER_CHIP_HEIGHT = 32.dp
private val TYPE_CHIP_WIDTH = 108.dp
private val STEP_CHIP_WIDTH = 32.dp
private val SWITCH_CHIP_WIDTH = 72.dp
private val HeaderChipShape = RoundedCornerShape(8.dp)

@Composable
fun SummarySheet(
    match: MatchAnalytics?,
    games: List<GameAnalytics>,
    initialGameNumber: Int?,
    startWithMatch: Boolean,
    allowMatchSwitch: Boolean,
    matchLength: Int,
    colors: BoardColors,
    youLabel: String,
    cpuLabel: String,
    winnerName: String?,
    railRight: Boolean,
    actions: SummaryActions,
    summaryBanners: @Composable ColumnScope.(isMatchMode: Boolean) -> Unit = {},
    summaryFooter: @Composable ColumnScope.(isMatchMode: Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    initialView: SummaryViewKind = SummaryViewKind.SUMMARY,
    onModeChange: ((Boolean) -> Unit)? = null,
    onGameChange: ((Int) -> Unit)? = null,
    onViewChange: ((SummaryViewKind) -> Unit)? = null,
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showMatch by rememberSaveable(startWithMatch, allowMatchSwitch, match != null) {
        mutableStateOf(startWithMatch && allowMatchSwitch && match != null)
    }
    var gameNumber by rememberSaveable(initialGameNumber, games.size) {
        mutableIntStateOf(
            initialGameNumber?.takeIf { n -> games.any { it.gameNumber == n } }
                ?: games.lastOrNull()?.gameNumber
                ?: 1,
        )
    }
    var viewOrdinal by rememberSaveable(initialView) { mutableIntStateOf(initialView.ordinal) }

    val availableViews = if (showMatch) SummaryViewKind.matchViews else SummaryViewKind.gameViews
    val rawView = SummaryViewKind.entries.getOrElse(viewOrdinal) { SummaryViewKind.SUMMARY }
    val view = if (rawView in availableViews) rawView else SummaryViewKind.SUMMARY
    if (view.ordinal != viewOrdinal) {
        viewOrdinal = view.ordinal
    }

    val gameIndex = games.indexOfFirst { it.gameNumber == gameNumber }.coerceAtLeast(0)
    val currentGame = games.getOrNull(gameIndex)

    LaunchedEffect(showMatch, view, gameNumber) {
        AppLog.i(
            "Summary view: ${view.label} (${if (showMatch) "match" else "game $gameNumber"}, " +
                "games=${games.size}, landscape=$landscape)",
        )
    }

    fun selectView(next: SummaryViewKind) {
        viewOrdinal = next.ordinal
        onViewChange?.invoke(next)
    }

    fun selectGame(num: Int, toSummary: Boolean = false) {
        gameNumber = num
        onGameChange?.invoke(num)
        if (showMatch) {
            showMatch = false
            onModeChange?.invoke(false)
        }
        if (toSummary || view !in SummaryViewKind.gameViews) {
            selectView(SummaryViewKind.SUMMARY)
        }
        AppLog.i("Summary game selected: game $num (toSummary=$toSummary)")
    }

    fun switchMode() {
        showMatch = !showMatch
        onModeChange?.invoke(showMatch)
        val nextViews = if (showMatch) SummaryViewKind.matchViews else SummaryViewKind.gameViews
        if (view !in nextViews) selectView(SummaryViewKind.SUMMARY)
        AppLog.i("Summary mode switched: ${if (showMatch) "match" else "game $gameNumber"}")
    }

    val shape = RoundedCornerShape(if (landscape) 14.dp else 18.dp)
    Surface(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(if (landscape) 4.dp else 8.dp),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        val contentPane: @Composable (Modifier) -> Unit = { m ->
            Box(m.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                when (view) {
                    SummaryViewKind.SUMMARY -> SummaryTableView(
                        isMatchMode = showMatch,
                        match = match,
                        game = currentGame,
                        matchLength = matchLength,
                        colors = colors,
                        youLabel = youLabel,
                        cpuLabel = cpuLabel,
                        winnerName = winnerName,
                        compact = !landscape,
                        banners = { summaryBanners(showMatch) },
                        footerExtra = { summaryFooter(showMatch) },
                    )
                    SummaryViewKind.GAME_PER_GAME -> if (match != null) {
                        GamePerGameView(
                            match = match,
                            colors = colors,
                            youLabel = youLabel,
                            cpuLabel = cpuLabel,
                            onSelectGame = { num -> selectGame(num, toSummary = true) },
                        )
                    }
                    SummaryViewKind.PROGRESSION -> if (match != null) {
                        MatchProgressionChart(match, colors, youLabel, cpuLabel)
                    }
                    SummaryViewKind.WIN_CHANCES -> if (currentGame != null) {
                        GameWinningChancesChart(currentGame, colors, youLabel, cpuLabel)
                    }
                    SummaryViewKind.EQUITY -> if (currentGame != null) {
                        GameEquityChart(currentGame, colors, youLabel, cpuLabel)
                    }
                    SummaryViewKind.ERRORS -> if (showMatch && match != null) {
                        MatchErrorsChart(match, colors, youLabel, cpuLabel)
                    } else if (currentGame != null) {
                        GameErrorsChart(currentGame, colors, youLabel, cpuLabel)
                    }
                    SummaryViewKind.LUCK -> if (showMatch && match != null) {
                        MatchLuckChart(match, colors)
                    } else if (currentGame != null) {
                        GameLuckChart(currentGame, matchLength, colors, youLabel, cpuLabel)
                    }
                    SummaryViewKind.DICE -> {
                        val d = if (showMatch && match != null) Triple(match.dice[0], match.dice[1], match.totalDice)
                        else currentGame?.let { Triple(it.dice[0], it.dice[1], it.totalDice) }
                        if (d != null) DiceTableView(d.first, d.second, d.third, colors, youLabel, cpuLabel)
                    }
                }
            }
        }

        val dividerColor = if (showMatch) BrandRed else MaterialTheme.colorScheme.outlineVariant
        val dividerThickness = if (showMatch) 2.dp else 1.dp

        if (landscape) {
            Row(Modifier.fillMaxSize()) {
                val rail: @Composable () -> Unit = {
                    LandscapeSideRail(
                        showMatch = showMatch,
                        matchLength = matchLength,
                        gameNumber = currentGame?.gameNumber ?: gameNumber,
                        gameIndex = gameIndex,
                        totalGames = games.size,
                        allowMatchSwitch = allowMatchSwitch && match != null,
                        views = availableViews,
                        activeView = view,
                        match = match,
                        game = currentGame,
                        games = games,
                        youLabel = youLabel,
                        cpuLabel = cpuLabel,
                        actions = actions,
                        onSelectView = ::selectView,
                        onSelectGame = { num -> selectGame(num) },
                        onSwitchMode = ::switchMode,
                        onStepGame = { delta ->
                            val nextIdx = (gameIndex + delta).coerceIn(0, games.lastIndex.coerceAtLeast(0))
                            games.getOrNull(nextIdx)?.let { selectGame(it.gameNumber) }
                        },
                    )
                }
                val railDivider: @Composable () -> Unit = {
                    Box(Modifier.width(dividerThickness).fillMaxHeight().background(dividerColor))
                }
                if (!railRight) {
                    rail()
                    railDivider()
                    contentPane(Modifier.weight(1f).fillMaxHeight())
                } else {
                    contentPane(Modifier.weight(1f).fillMaxHeight())
                    railDivider()
                    rail()
                }
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                PortraitHeader(
                    showMatch = showMatch,
                    matchLength = matchLength,
                    gameNumber = currentGame?.gameNumber ?: gameNumber,
                    gameIndex = gameIndex,
                    totalGames = games.size,
                    games = games,
                    youLabel = youLabel,
                    cpuLabel = cpuLabel,
                    allowMatchSwitch = allowMatchSwitch && match != null,
                    views = availableViews,
                    activeView = view,
                    onSelectView = ::selectView,
                    onSelectGame = { num -> selectGame(num) },
                    onSwitchMode = ::switchMode,
                    onStepGame = { delta ->
                        val nextIdx = (gameIndex + delta).coerceIn(0, games.lastIndex.coerceAtLeast(0))
                        games.getOrNull(nextIdx)?.let { selectGame(it.gameNumber) }
                    },
                )
                HorizontalDivider(thickness = dividerThickness, color = dividerColor)
                contentPane(Modifier.weight(1f).fillMaxWidth())
                PortraitBottomBar(actions)
            }
        }
    }
}

@Composable
private fun SummaryTypeChip(
    showMatch: Boolean,
    matchLength: Int,
    gameNumber: Int,
    totalGames: Int,
    games: List<GameAnalytics>,
    youLabel: String,
    cpuLabel: String,
    onSelectGame: (Int) -> Unit,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    neutralBg: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    neutralInk: Color = MaterialTheme.colorScheme.onSurface,
) {
    var gameMenuOpen by remember { mutableStateOf(false) }
    val label = summaryTypeLabel(showMatch, matchLength, gameNumber, totalGames)
    val canPickGame = !showMatch && games.isNotEmpty()

    Box {
        if (showMatch) {
            Surface(
                modifier = Modifier.size(width = TYPE_CHIP_WIDTH, height = HEADER_CHIP_HEIGHT),
                shape = HeaderChipShape,
                color = BrandRed,
                contentColor = Color.White,
            ) {
                Box(Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier
                    .size(width = TYPE_CHIP_WIDTH, height = HEADER_CHIP_HEIGHT)
                    .clip(HeaderChipShape)
                    .clickable(enabled = canPickGame) { gameMenuOpen = true },
                shape = HeaderChipShape,
                color = neutralBg,
                contentColor = neutralInk,
                border = BorderStroke(1.dp, borderColor),
            ) {
                Row(
                    Modifier.fillMaxSize().padding(start = 7.dp, end = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (canPickGame) {
                        Spacer(Modifier.width(1.dp))
                        Icon(Icons.Default.ArrowDropDown, "Choose game", Modifier.size(16.dp))
                    }
                }
            }
            DropdownMenu(expanded = gameMenuOpen, onDismissRequest = { gameMenuOpen = false }) {
                games.forEach { g ->
                    val entry = formatGameMenuEntry(g, youLabel, cpuLabel)
                    val selected = g.gameNumber == gameNumber
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(entry.title, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                Text(
                                    entry.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        },
                        trailingIcon = if (selected) ({ Icon(Icons.Default.Check, null) }) else null,
                        onClick = {
                            gameMenuOpen = false
                            onSelectGame(g.gameNumber)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeSwitchChip(
    showMatch: Boolean,
    onClick: () -> Unit,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    containerColor: Color = Color.Transparent,
    contentColor: Color = LocalContentColor.current,
) {
    Surface(
        modifier = Modifier
            .size(width = SWITCH_CHIP_WIDTH, height = HEADER_CHIP_HEIGHT)
            .clip(HeaderChipShape)
            .clickable(onClick = onClick),
        shape = HeaderChipShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                if (showMatch) "Game" else "Match",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(3.dp))
            Icon(Icons.Default.SwapHoriz, "Switch summary mode", Modifier.size(15.dp))
        }
    }
}

@Composable
private fun PortraitHeader(
    showMatch: Boolean,
    matchLength: Int,
    gameNumber: Int,
    gameIndex: Int,
    totalGames: Int,
    games: List<GameAnalytics>,
    youLabel: String,
    cpuLabel: String,
    allowMatchSwitch: Boolean,
    views: List<SummaryViewKind>,
    activeView: SummaryViewKind,
    onSelectView: (SummaryViewKind) -> Unit,
    onSelectGame: (Int) -> Unit,
    onSwitchMode: () -> Unit,
    onStepGame: (Int) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .heightIn(min = 52.dp)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        SummaryTypeChip(
            showMatch = showMatch,
            matchLength = matchLength,
            gameNumber = gameNumber,
            totalGames = totalGames,
            games = games,
            youLabel = youLabel,
            cpuLabel = cpuLabel,
            onSelectGame = onSelectGame,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Box {
                Surface(
                    modifier = Modifier
                        .height(HEADER_CHIP_HEIGHT)
                        .clip(HeaderChipShape)
                        .clickable { menuOpen = true },
                    shape = HeaderChipShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        Modifier.padding(start = 10.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            activeView.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Icon(Icons.Default.ArrowDropDown, "Choose view", Modifier.size(18.dp))
                    }
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    views.forEach { v ->
                        DropdownMenuItem(
                            text = { Text(v.label, fontWeight = if (v == activeView) FontWeight.Bold else FontWeight.Normal) },
                            trailingIcon = if (v == activeView) ({ Icon(Icons.Default.Check, null) }) else null,
                            onClick = { menuOpen = false; onSelectView(v) },
                        )
                    }
                }
            }
        }
        if (!showMatch && totalGames > 1) {
            GameStepButton(enabled = gameIndex > 0, previous = true) { onStepGame(-1) }
            GameStepButton(enabled = gameIndex < totalGames - 1, previous = false) { onStepGame(1) }
        }
        if (allowMatchSwitch) {
            ModeSwitchChip(
                showMatch = showMatch,
                onClick = onSwitchMode,
                contentColor = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun GameStepButton(
    enabled: Boolean,
    previous: Boolean,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: () -> Unit,
) {
    val tint = if (enabled) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.35f)
    Surface(
        modifier = Modifier
            .size(width = STEP_CHIP_WIDTH, height = HEADER_CHIP_HEIGHT)
            .clip(HeaderChipShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = HeaderChipShape,
        color = Color.Transparent,
        contentColor = tint,
        border = BorderStroke(1.dp, borderColor.copy(alpha = if (enabled) 0.7f else 0.25f)),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                if (previous) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (previous) "Previous game" else "Next game",
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PortraitBottomBar(actions: SummaryActions) {
    var overflowOpen by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        SubcomposeLayout(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 4.dp),
        ) { constraints ->
            val maxW = constraints.maxWidth
            val minH = constraints.minHeight
            val spacingPx = 4.dp.roundToPx()
            val itemConstraints = Constraints(
                minWidth = 0,
                maxWidth = Constraints.Infinity,
                minHeight = 0,
                maxHeight = constraints.maxHeight,
            )

            fun measureSlot(id: String, content: @Composable () -> Unit): Placeable =
                subcompose(id, content).first().measure(itemConstraints)

            val deletePlaceable = actions.onDelete?.let { del ->
                measureSlot("delete") {
                    TextButton(
                        onClick = del,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("Delete", color = MaterialTheme.colorScheme.error, maxLines = 1, softWrap = false) }
                }
            }
            val quizPlaceable = actions.onQuiz?.let { quiz ->
                measureSlot("quiz") {
                    TextButton(
                        onClick = quiz,
                        enabled = actions.quizEnabled,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("Quiz this match", maxLines = 1, softWrap = false) }
                }
            }
            val reviewMarkedPlaceable = actions.onReviewMarked?.let { rm ->
                measureSlot("reviewMarked") {
                    TextButton(
                        onClick = rm,
                        enabled = actions.reviewMarkedEnabled,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("Review marked", maxLines = 1, softWrap = false) }
                }
            }
            val endPlaceable = actions.onEndSession?.let { end ->
                measureSlot("endSession") {
                    TextButton(
                        onClick = end,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text("End session", maxLines = 1, softWrap = false) }
                }
            }
            val reviewPlaceable = actions.onReview?.let { rev ->
                measureSlot("review") {
                    TextButton(
                        onClick = rev,
                        enabled = actions.reviewEnabled,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) { Text(actions.reviewLabel ?: "Review", maxLines = 1, softWrap = false) }
                }
            }
            val primaryPlaceable = measureSlot("primary") {
                Button(
                    onClick = actions.onPrimary,
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) { Text(actions.primaryLabel, maxLines = 1, softWrap = false) }
            }

            val fixedPlaceables = listOfNotNull(endPlaceable, reviewPlaceable, primaryPlaceable)
            val fixedWidths = fixedPlaceables.map { it.width }

            val fitAll = decideBottomBarOverflow(
                availableWidth = maxW,
                spacing = spacingPx,
                overflowButtonWidth = 0,
                deleteWidth = deletePlaceable?.width,
                quizWidth = quizPlaceable?.width,
                reviewMarkedWidth = reviewMarkedPlaceable?.width,
                fixedWidths = fixedWidths,
            )

            val overflowButtonPlaceable: Placeable?
            val decision: BottomBarOverflow
            if (!fitAll.hasOverflow) {
                overflowButtonPlaceable = null
                decision = fitAll
            } else {
                val btn = measureSlot("overflowBtn") {
                    IconButton(onClick = { overflowOpen = true }) {
                        Icon(Icons.Default.MoreVert, "More actions")
                    }
                }
                overflowButtonPlaceable = btn
                decision = decideBottomBarOverflow(
                    availableWidth = maxW,
                    spacing = spacingPx,
                    overflowButtonWidth = btn.width,
                    deleteWidth = deletePlaceable?.width,
                    quizWidth = quizPlaceable?.width,
                    reviewMarkedWidth = reviewMarkedPlaceable?.width,
                    fixedWidths = fixedWidths,
                )
            }

            val menuPlaceable = if (decision.hasOverflow && overflowButtonPlaceable != null) {
                val btnW = overflowButtonPlaceable.width.toDp()
                val btnH = overflowButtonPlaceable.height.toDp()
                measureSlot("overflowMenu") {
                    Box(Modifier.size(btnW, btnH)) {
                        DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                            if (decision.reviewMarkedInOverflow) {
                                actions.onReviewMarked?.let { rm ->
                                    DropdownMenuItem(
                                        text = { Text("Review marked") },
                                        enabled = actions.reviewMarkedEnabled,
                                        onClick = { overflowOpen = false; rm() },
                                    )
                                }
                            }
                            if (decision.quizInOverflow) {
                                actions.onQuiz?.let { quiz ->
                                    DropdownMenuItem(
                                        text = { Text("Quiz this match") },
                                        enabled = actions.quizEnabled,
                                        onClick = { overflowOpen = false; quiz() },
                                    )
                                }
                            }
                            if (decision.deleteInOverflow) {
                                actions.onDelete?.let { del ->
                                    DropdownMenuItem(
                                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                        onClick = { overflowOpen = false; del() },
                                    )
                                }
                            }
                        }
                    }
                }
            } else null

            val visibleRow = buildList {
                if (!decision.deleteInOverflow && deletePlaceable != null) add(deletePlaceable)
                if (!decision.quizInOverflow && quizPlaceable != null) add(quizPlaceable)
                if (!decision.reviewMarkedInOverflow && reviewMarkedPlaceable != null) add(reviewMarkedPlaceable)
                if (endPlaceable != null) add(endPlaceable)
                if (reviewPlaceable != null) add(reviewPlaceable)
                add(primaryPlaceable)
            }

            val maxItemH = (visibleRow + listOfNotNull(overflowButtonPlaceable)).maxOfOrNull { it.height } ?: 0
            val layoutH = maxOf(minH, maxItemH)

            layout(maxW, layoutH) {
                if (overflowButtonPlaceable != null) {
                    val oy = (layoutH - overflowButtonPlaceable.height) / 2
                    overflowButtonPlaceable.placeRelative(0, oy)
                    menuPlaceable?.placeRelative(0, oy)
                }
                val visibleTotal = if (visibleRow.isEmpty()) 0 else visibleRow.sumOf { it.width } + spacingPx * (visibleRow.size - 1)
                val minStart = if (overflowButtonPlaceable != null) overflowButtonPlaceable.width + spacingPx else 0
                var x = (maxW - visibleTotal).coerceAtLeast(minStart)
                for (p in visibleRow) {
                    val py = (layoutH - p.height) / 2
                    p.placeRelative(x, py)
                    x += p.width + spacingPx
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandscapeSideRail(
    showMatch: Boolean,
    matchLength: Int,
    gameNumber: Int,
    gameIndex: Int,
    totalGames: Int,
    allowMatchSwitch: Boolean,
    views: List<SummaryViewKind>,
    activeView: SummaryViewKind,
    match: MatchAnalytics?,
    game: GameAnalytics?,
    games: List<GameAnalytics>,
    youLabel: String,
    cpuLabel: String,
    actions: SummaryActions,
    onSelectView: (SummaryViewKind) -> Unit,
    onSelectGame: (Int) -> Unit,
    onSwitchMode: () -> Unit,
    onStepGame: (Int) -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val railBg = when {
        showMatch && dark -> MaterialTheme.colorScheme.surfaceContainerLowest
        showMatch -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val railInk = when {
        showMatch && dark -> MaterialTheme.colorScheme.onSurface
        showMatch -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }
    val activeBg = when {
        showMatch && dark -> MaterialTheme.colorScheme.primaryContainer
        showMatch -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
        else -> MaterialTheme.colorScheme.surface
    }
    val activeInk = when {
        showMatch && dark -> MaterialTheme.colorScheme.onPrimaryContainer
        showMatch -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurface
    }

    val scoreLine = if (showMatch && match != null) {
        "$youLabel ${match.scoreAfter[0]} – ${match.scoreAfter[1]} $cpuLabel · ${match.games.size} game${if (match.games.size == 1) "" else "s"}"
    } else if (game != null) {
        val who = if (game.result.winner == Player.HUMAN) youLabel else cpuLabel
        val kind = when (game.result.type) {
            WinType.SINGLE -> if (game.result.byPass) "pass" else "single"
            WinType.GAMMON -> "gammon"
            WinType.BACKGAMMON -> "backgammon"
        }
        "Before ${game.scoreBefore[0]}–${game.scoreBefore[1]} · $who +${game.result.points} ($kind)"
    } else ""

    CompositionLocalProvider(LocalContentColor provides railInk) {
        Column(
            Modifier.width(272.dp)
                .fillMaxHeight()
                .background(railBg)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val railBorder = railInk.copy(alpha = 0.65f)
            // Top row: chip, switch, optional game stepper
            Row(
                Modifier.fillMaxWidth().heightIn(min = 38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                SummaryTypeChip(
                    showMatch = showMatch,
                    matchLength = matchLength,
                    gameNumber = gameNumber,
                    totalGames = totalGames,
                    games = games,
                    youLabel = youLabel,
                    cpuLabel = cpuLabel,
                    onSelectGame = onSelectGame,
                    borderColor = railBorder,
                    neutralBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    neutralInk = MaterialTheme.colorScheme.onSurface,
                )
                if (allowMatchSwitch) {
                    ModeSwitchChip(
                        showMatch = showMatch,
                        onClick = onSwitchMode,
                        borderColor = railBorder,
                        contentColor = railInk,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!showMatch && totalGames > 1) {
                    GameStepButton(enabled = gameIndex > 0, previous = true, borderColor = railBorder) { onStepGame(-1) }
                    GameStepButton(enabled = gameIndex < totalGames - 1, previous = false, borderColor = railBorder) { onStepGame(1) }
                }
            }

            if (scoreLine.isNotEmpty()) {
                Text(
                    scoreLine,
                    fontSize = 12.sp,
                    color = railInk.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // View list (always leaves bottom actions visible without clipping at 412 dp)
            Column(
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                views.forEach { v ->
                    val selected = v == activeView
                    Row(
                        Modifier.fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) activeBg else Color.Transparent)
                            .clickable { onSelectView(v) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            v.label,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) activeInk else railInk.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selected) Text("▸", fontSize = 12.sp, color = activeInk)
                    }
                }
            }

            HorizontalDivider(color = railInk.copy(alpha = 0.25f))

            FlowRow(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                actions.onDelete?.let { del ->
                    val dangerInk = if (showMatch && !dark) Quality.color(Severity.BLUNDER, dark = true) else Quality.color(Severity.BLUNDER, dark)
                    val dangerBg = Quality.color(Severity.BLUNDER, dark = true).copy(alpha = 0.24f)
                    RailActionChip("Delete", dangerBg, dangerInk, enabled = true, onClick = del)
                }
                actions.onReview?.let { rev ->
                    RailActionChip(
                        actions.reviewLabel ?: "Review",
                        railInk.copy(alpha = 0.14f),
                        railInk,
                        enabled = actions.reviewEnabled,
                        onClick = rev,
                    )
                }
                actions.onReviewMarked?.let { rm ->
                    RailActionChip(
                        "Review marked",
                        railInk.copy(alpha = 0.14f),
                        railInk,
                        enabled = actions.reviewMarkedEnabled,
                        onClick = rm,
                    )
                }
                actions.onQuiz?.let { q ->
                    RailActionChip(
                        "Quiz this match",
                        railInk.copy(alpha = 0.14f),
                        railInk,
                        enabled = actions.quizEnabled,
                        onClick = q,
                    )
                }
                actions.onEndSession?.let { end ->
                    RailActionChip(
                        "End session",
                        railInk.copy(alpha = 0.14f),
                        railInk,
                        enabled = true,
                        onClick = end,
                    )
                }
                val primaryBg = if (showMatch && !dark) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                val primaryInk = if (showMatch && !dark) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary
                RailActionChip(actions.primaryLabel, primaryBg, primaryInk, enabled = true, onClick = actions.onPrimary)
            }
        }
    }
}

@Composable
private fun RailActionChip(label: String, bg: Color, ink: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) bg else bg.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) ink else ink.copy(alpha = 0.45f),
            maxLines = 1,
            softWrap = false,
        )
    }
}
