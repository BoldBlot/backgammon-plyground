package com.boldblot.backgammonplyground.ui.review

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boldblot.backgammonplyground.AppLog
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.GameRecordInput
import com.boldblot.backgammonplyground.core.GameSummary
import com.boldblot.backgammonplyground.core.MatchAnalytics
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.SummaryAnalytics
import com.boldblot.backgammonplyground.data.GameEntity
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.MatchStatus
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Full-screen Match & Game summary for a saved match: game [gameNumber] (null: the last one) or
 * the whole match / session, with XG-style Summary, Game per Game, Match progression, Winning
 * chances, Equity, Errors, Luck and Dice views.
 */
@Composable
fun SavedSummaryDialog(
    app: PlyGroundApp,
    matchId: Long,
    gameNumber: Int?,
    startWithMatch: Boolean,
    onDismiss: () -> Unit,
    /** A money session just ended in "after the match" training: a review of its mistakes (from game n). */
    onReviewMistakes: ((Int) -> Unit)? = null,
    /** Offers Delete for a finished match; called once it is deleted. */
    onDeleted: (() -> Unit)? = null,
    /** Offers "Quiz this match" (the game quiz's menu). */
    onQuiz: (() -> Unit)? = null,
) {
    var deleting by rememberSaveable { mutableStateOf(false) }
    var savedMode by rememberSaveable(matchId, gameNumber, startWithMatch) { mutableIntStateOf(-1) }
    var savedGame by rememberSaveable(matchId, gameNumber) { mutableIntStateOf(-1) }
    var savedViewOrdinal by rememberSaveable(matchId) { mutableIntStateOf(SummaryViewKind.SUMMARY.ordinal) }
    if (deleting) {
        DeleteMatchDialog(app, matchId, onDismiss = { deleting = false }) {
            deleting = false
            onDeleted?.invoke()
        }
    }

    var loading by remember(matchId) { mutableStateOf(true) }
    var match by remember(matchId) { mutableStateOf<MatchEntity?>(null) }
    var summaries by remember(matchId) { mutableStateOf<List<Pair<GameEntity, GameSummary>>>(emptyList()) }
    var analytics by remember(matchId) { mutableStateOf<MatchAnalytics?>(null) }
    val settings by app.settings.settings.collectAsState(initial = null)

    LaunchedEffect(matchId) {
        loading = true
        val t0 = System.currentTimeMillis()
        runCatching {
            withContext(Dispatchers.IO) {
                val m = app.repository.match(matchId)
                val sums = app.repository.gameSummaries(matchId)
                val states = app.repository.games(matchId).associate { it.first.number to it.second }
                val inputs = sums.map { (e, s) -> GameRecordInput(e.number, listOf(e.scoreBeforeHuman, e.scoreBeforeCpu), s, states[e.number]) }
                val a = if (m != null && inputs.isNotEmpty()) {
                    withContext(Dispatchers.Default) {
                        SummaryAnalytics.analyzeMatch(m.length, inputs, m.eloBefore, m.eloAfter)
                    }
                } else null
                Triple(m, sums, a)
            }
        }.onSuccess { (m, sums, a) ->
            match = m
            summaries = sums
            analytics = a
            loading = false
            AppLog.i("Saved summary opened: match=$matchId, games=${sums.size}, computed in ${System.currentTimeMillis() - t0} ms")
        }.onFailure { e ->
            AppLog.error("Saved summary load failed for match $matchId", e)
            loading = false
        }
    }

    val m = match
    val a = analytics
    val colors = settings?.let { boardColorsFor(it) } ?: BoardColors.gray()
    val railRight = settings?.railRight ?: false

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Dialog
        }
        if (m == null || a == null || a.games.isEmpty()) {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Summary") },
                text = { Text("No finished games yet.") },
                confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
            )
            return@Dialog
        }

        val watched = Opponent.watchedNames(m.cpuLevel)
        val youLabel = watched?.first ?: settings?.chosenName ?: "You"
        val cpuLabel = watched?.second ?: Opponent.displayName(m.cpuLevel)
        val winnerName = m.winner?.let { if (it == Player.HUMAN) youLabel else cpuLabel }
        val allowMatchSwitch = a.games.size > 1 || m.status != MatchStatus.IN_PROGRESS

        val mistakeGame = onReviewMistakes?.let {
            summaries.firstOrNull { it.second.performance[0].mistakes > 0 }?.first?.number
        }
        val actions = SummaryActions(
            primaryLabel = if (onReviewMistakes != null) "Done" else "Close",
            onPrimary = onDismiss,
            reviewLabel = if (mistakeGame != null) "Review my mistakes" else null,
            onReview = mistakeGame?.let { gNum -> { onReviewMistakes.invoke(gNum) } },
            onQuiz = if (onQuiz != null && summaries.isNotEmpty()) onQuiz else null,
            onDelete = if (onDeleted != null && m.status != MatchStatus.IN_PROGRESS) ({ deleting = true }) else null,
        )

        val effectiveStartWithMatch = if (savedMode == -1) startWithMatch && allowMatchSwitch else (savedMode == 1 && allowMatchSwitch)
        val effectiveGameNumber = savedGame.takeIf { n -> a.games.any { it.gameNumber == n } } ?: gameNumber
        val effectiveView = SummaryViewKind.entries.getOrElse(savedViewOrdinal) { SummaryViewKind.SUMMARY }

        SummarySheet(
            match = a,
            games = a.games,
            initialGameNumber = effectiveGameNumber,
            startWithMatch = effectiveStartWithMatch,
            allowMatchSwitch = allowMatchSwitch,
            matchLength = m.length,
            colors = colors,
            youLabel = youLabel,
            cpuLabel = cpuLabel,
            winnerName = winnerName,
            railRight = railRight,
            actions = actions,
            initialView = effectiveView,
            onModeChange = { savedMode = if (it) 1 else 0 },
            onGameChange = { savedGame = it },
            onViewChange = { savedViewOrdinal = it.ordinal },
            summaryBanners = {
                if (onReviewMistakes != null) {
                    val n = summaries.sumOf { it.second.performance[0].mistakes }
                    Text(
                        when (n) {
                            0 -> "No errors or blunders this session. Well played!"
                            1 -> "You made 1 error or blunder this session."
                            else -> "You made $n errors and blunders this session."
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                if (m.recordsCleared || a.games.none { it.hasRecords }) {
                    Text(
                        "Move-by-move records were cleared; only summary and basic dice totals are kept.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
    }
}

/**
 * Deletes match [matchId]: it leaves history, statistics and the Match Library; with [errors] its errors also
 * leave New errors, and the positions filed from them leave My positions.
 */
suspend fun deleteMatchEverywhere(app: PlyGroundApp, matchId: Long, errors: Boolean) {
    app.queue.forget(matchId)
    if (errors) {
        // Every error that could have been filed (the New errors minimum is never below an error).
        app.positions.removeFiled(app.repository.errorPositions(matchId, com.boldblot.backgammonplyground.core.Severity.ERROR))
        app.repository.removeBlundersOf(matchId)
    }
    app.repository.deleteMatch(matchId)
}

/** "Delete this match?" with "Also delete its errors" (ticked); [onDeleted] once it is deleted, which the Match Library can undo for a few seconds; or [onConfirm] instead to do it elsewhere, for good. */
@Composable
fun DeleteMatchDialog(
    app: PlyGroundApp, matchId: Long, onDismiss: () -> Unit,
    onConfirm: ((errors: Boolean) -> Unit)? = null, onDeleted: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var errors by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        title = { Text("Delete this match?") },
        text = {
            Column {
                Text("Its games leave the Match Library, your history and your statistics." + if (onConfirm != null) " This cannot be undone." else "")
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).toggleable(errors, role = Role.Checkbox) { errors = it },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = errors, onCheckedChange = null)
                    Text("Also delete its errors: from New errors, and the positions they made in My positions", Modifier.padding(start = 8.dp))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !working, onClick = {
                if (onConfirm != null) { onConfirm(errors); return@TextButton }
                working = true
                // Gone from the lists and the statistics at once, from the database when it can't be undone any more.
                app.deletions.add(listOf(matchId), errors)
                onDeleted()
            }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !working) { Text("Cancel") } },
    )
}
