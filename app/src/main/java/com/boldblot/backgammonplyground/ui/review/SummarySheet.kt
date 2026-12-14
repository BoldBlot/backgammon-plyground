package com.boldblot.backgammonplyground.ui.review

import android.content.res.Configuration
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.core.GameAnalytics
import com.boldblot.backgammonplyground.core.MatchAnalytics
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.WinType
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.theme.BrandRed
import com.boldblot.backgammonplyground.ui.theme.Quality
import com.boldblot.backgammonplyground.core.Severity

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
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showMatch by remember(startWithMatch, allowMatchSwitch) {
        mutableStateOf(startWithMatch && allowMatchSwitch && match != null)
    }
    var gameNumber by remember(initialGameNumber, games.size) {
        mutableStateOf(
            initialGameNumber?.takeIf { n -> games.any { it.gameNumber == n } }
                ?: games.lastOrNull()?.gameNumber
                ?: 1,
        )
    }
    var view by remember { mutableStateOf(SummaryViewKind.SUMMARY) }

    val availableViews = if (showMatch) SummaryViewKind.matchViews else SummaryViewKind.gameViews
    if (view !in availableViews) view = SummaryViewKind.SUMMARY

    val gameIndex = games.indexOfFirst { it.gameNumber == gameNumber }.coerceAtLeast(0)
    val currentGame = games.getOrNull(gameIndex)

    LaunchedEffect(showMatch, view, gameNumber) {
        AppLog.i(
            "Summary view: ${view.label} (${if (showMatch) "match" else "game $gameNumber"}, " +
                "games=${games.size}, landscape=$landscape)",
        )
    }

    fun switchMode() {
        showMatch = !showMatch
        val nextViews = if (showMatch) SummaryViewKind.matchViews else SummaryViewKind.gameViews
        if (view !in nextViews) view = SummaryViewKind.SUMMARY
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
                            onSelectGame = { num ->
                                gameNumber = num
                                showMatch = false
                                view = SummaryViewKind.SUMMARY
                            },
                        )
                    }
                    SummaryViewKind.PROGRESSION -> if (match != null) {
                        MatchProgressionChart(match, colors)
                    }
                    SummaryViewKind.WIN_CHANCES -> if (currentGame != null) {
                        GameWinningChancesChart(currentGame, colors)
                    }
                    SummaryViewKind.EQUITY -> if (currentGame != null) {
                        GameEquityChart(currentGame, colors)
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
                        youLabel = youLabel,
                        cpuLabel = cpuLabel,
                        actions = actions,
                        onSelectView = { view = it },
                        onSwitchMode = ::switchMode,
                        onStepGame = { delta ->
                            val nextIdx = (gameIndex + delta).coerceIn(0, games.lastIndex.coerceAtLeast(0))
                            games.getOrNull(nextIdx)?.let { gameNumber = it.gameNumber }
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
                    allowMatchSwitch = allowMatchSwitch && match != null,
                    views = availableViews,
                    activeView = view,
                    onSelectView = { view = it },
                    onSwitchMode = ::switchMode,
                    onStepGame = { delta ->
                        val nextIdx = (gameIndex + delta).coerceIn(0, games.lastIndex.coerceAtLeast(0))
                        games.getOrNull(nextIdx)?.let { gameNumber = it.gameNumber }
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
private fun SummaryTypeChip(showMatch: Boolean, matchLength: Int, gameNumber: Int, totalGames: Int) {
    val label = when {
        showMatch && matchLength > 0 -> "MATCH · to $matchLength"
        showMatch -> "SESSION"
        totalGames > 1 -> "GAME $gameNumber/$totalGames"
        else -> "GAME $gameNumber"
    }
    if (showMatch) {
        Box(
            Modifier.clip(RoundedCornerShape(50))
                .background(BrandRed)
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.ExtraBold, color = Color.White, maxLines = 1, softWrap = false)
        }
    } else {
        // Game summary uses neutral surface/onSurface colours with outline (no red accent).
        Box(
            Modifier.clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Text(
                label,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
            )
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
    allowMatchSwitch: Boolean,
    views: List<SummaryViewKind>,
    activeView: SummaryViewKind,
    onSelectView: (SummaryViewKind) -> Unit,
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
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        SummaryTypeChip(showMatch, matchLength, gameNumber, totalGames)
        Box {
            Row(
                Modifier.heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .clickable { menuOpen = true }
                    .padding(start = 10.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    activeView.label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(Icons.Default.ArrowDropDown, "Choose view", Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface)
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
        Spacer(Modifier.weight(1f))
        if (!showMatch && totalGames > 1) {
            GameStepButton(enabled = gameIndex > 0, previous = true, compact = false) { onStepGame(-1) }
            GameStepButton(enabled = gameIndex < totalGames - 1, previous = false, compact = false) { onStepGame(1) }
        }
        if (allowMatchSwitch) {
            Row(
                Modifier.heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                    .clickable(onClick = onSwitchMode)
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(if (showMatch) "Game" else "Match", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                Icon(Icons.Default.SwapHoriz, "Switch summary mode", Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun GameStepButton(enabled: Boolean, previous: Boolean, compact: Boolean, onClick: () -> Unit) {
    val tint = if (enabled) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.35f)
    Box(
        Modifier
            .let { if (compact) it.size(width = 28.dp, height = 36.dp) else it.minimumInteractiveComponentSize().size(width = 34.dp, height = 44.dp) }
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 0.6f else 0.25f), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (previous) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (previous) "Previous game" else "Next game",
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun PortraitBottomBar(actions: SummaryActions) {
    val hasOverflow = actions.onDelete != null || actions.onQuiz != null || (actions.onEndSession != null && actions.onReviewMarked != null)
    var overflowOpen by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (hasOverflow) {
                Box {
                    IconButton(onClick = { overflowOpen = true }) {
                        Icon(Icons.Default.MoreVert, "More actions")
                    }
                    DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                        if (actions.onEndSession != null && actions.onReviewMarked != null) {
                            DropdownMenuItem(
                                text = { Text("Review marked") },
                                enabled = actions.reviewMarkedEnabled,
                                onClick = { overflowOpen = false; actions.onReviewMarked.invoke() },
                            )
                        }
                        actions.onQuiz?.let { quiz ->
                            DropdownMenuItem(
                                text = { Text("Quiz this match") },
                                enabled = actions.quizEnabled,
                                onClick = { overflowOpen = false; quiz() },
                            )
                        }
                        actions.onDelete?.let { del ->
                            DropdownMenuItem(
                                text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                onClick = { overflowOpen = false; del() },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (actions.onEndSession == null && actions.onReviewMarked != null) {
                TextButton(
                    onClick = actions.onReviewMarked,
                    enabled = actions.reviewMarkedEnabled,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) { Text("Review marked", maxLines = 1, softWrap = false) }
            }
            actions.onEndSession?.let { end ->
                TextButton(
                    onClick = end,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) { Text("End session", maxLines = 1, softWrap = false) }
            }
            actions.onReview?.let { rev ->
                TextButton(
                    onClick = rev,
                    enabled = actions.reviewEnabled,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) { Text(actions.reviewLabel ?: "Review", maxLines = 1, softWrap = false) }
            }
            Button(
                onClick = actions.onPrimary,
                contentPadding = PaddingValues(horizontal = 14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) { Text(actions.primaryLabel, maxLines = 1, softWrap = false) }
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
    youLabel: String,
    cpuLabel: String,
    actions: SummaryActions,
    onSelectView: (SummaryViewKind) -> Unit,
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
            Modifier.width(244.dp)
                .fillMaxHeight()
                .background(railBg)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // Top row: chip, switch, optional game stepper
            Row(
                Modifier.fillMaxWidth().heightIn(min = 38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SummaryTypeChip(showMatch, matchLength, gameNumber, totalGames)
                if (allowMatchSwitch) {
                    Row(
                        Modifier.weight(1f)
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, railInk.copy(alpha = 0.7f), RoundedCornerShape(50))
                            .clickable(onClick = onSwitchMode)
                            .padding(horizontal = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            if (showMatch) "Game $gameNumber" else "Match",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(Icons.Default.SwapHoriz, "Switch mode", Modifier.size(14.dp))
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (!showMatch && totalGames > 1) {
                    GameStepButton(enabled = gameIndex > 0, previous = true, compact = true) { onStepGame(-1) }
                    GameStepButton(enabled = gameIndex < totalGames - 1, previous = false, compact = true) { onStepGame(1) }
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
