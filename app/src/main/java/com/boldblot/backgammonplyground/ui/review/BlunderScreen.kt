package com.boldblot.backgammonplyground.ui.review

import com.boldblot.backgammonplyground.ui.components.dateText
import android.widget.Toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.boldblot.backgammonplyground.ui.components.CubeSituation
import com.boldblot.backgammonplyground.engine.Waiting
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.ui.positions.SaveToPositionsDialog
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DecisionRecord
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.core.Reanalysis
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.data.BlunderEntity
import com.boldblot.backgammonplyground.data.SavedBlunder
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.board.BoardView
import com.boldblot.backgammonplyground.ui.board.DiceView
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.CandidateList
import com.boldblot.backgammonplyground.ui.components.CubeTable
import com.boldblot.backgammonplyground.ui.components.PlayedBestBar
import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.ui.components.bestCubeLabel
import com.boldblot.backgammonplyground.ui.components.SeverityBadge
import com.boldblot.backgammonplyground.ui.components.decisionCube
import com.boldblot.backgammonplyground.ui.components.describeAction
import com.boldblot.backgammonplyground.ui.components.eq
import com.boldblot.backgammonplyground.ui.components.errText
import com.boldblot.backgammonplyground.ui.components.ErrorPill
import com.boldblot.backgammonplyground.ui.components.severityColor
import com.boldblot.backgammonplyground.ui.components.ScoreText
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * "5-pt match vs World Class · [o] 2–1 [o] · 11 Oct 2026" for a saved blunder, with a checker in each
 * player's [colors] by the score.
 */
@Composable
private fun BlunderContext(b: SavedBlunder, colors: BoardColors, style: androidx.compose.ui.text.TextStyle, maxLines: Int = Int.MAX_VALUE, threeLines: Boolean = false) {
    val e = b.entity
    val d = b.decision
    val versus = Opponent.versus(e.cpuLevel)
    // Neither player of a watched match is "the opponent".
    val theirs = e.opponent && !Opponent.isWatched(e.cpuLevel)
    if (threeLines) {
        // The lists: match and opponent; score and cube; date.
        val grey = MaterialTheme.colorScheme.onSurfaceVariant
        val isMatch = e.matchLength != 0
        Column {
            Text(
                (if (theirs) "Opponent's · " else "") + (if (isMatch) "${e.matchLength}-pt match" else "Unlimited") + " $versus",
                style = style, color = grey, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            ScoreText(
                "", d.score.takeIf { isMatch }, (if (isMatch && d.crawford) "Crawford · " else "") + "cube ${d.cube.value}", colors,
                style = style, color = grey, maxLines = 1, matchLength = e.matchLength,
            )
            Text(dateText(e.playedAt), style = style, color = grey, maxLines = 1)
        }
        return
    }
    val what = (if (theirs) "Opponent's · " else "") + if (e.matchLength == 0) "Unlimited" else "${e.matchLength}-pt match"
    val match = e.matchLength != 0
    val cube = if (d.cube.value > 1) " · cube ${d.cube.value}" else ""
    val after = (if (match && d.crawford) " Crawford" else "") + "$cube · ${dateText(e.playedAt)}"
    ScoreText(
        "$what $versus" + if (match) " · " else "", d.score.takeIf { match }, after, colors,
        style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = maxLines, matchLength = e.matchLength,
        awayBefore = (if (theirs) "Opponent's · " else "") + "$versus · ",
    )
}

/**
 * New errors as a list; a tap opens one. With [selection] (ids, null = not selecting) each row has a
 * check box and a tap selects; a long press starts selecting ([onLongClick]).
 */
@Composable
fun BlunderList(
    blunders: List<SavedBlunder>, onOpen: (Long) -> Unit, modifier: Modifier = Modifier, filtered: Boolean = false,
    selection: Set<Long>? = null, onLongClick: ((Long) -> Unit)? = null,
    /** The board's colours, for the checkers by the score. */
    colors: BoardColors = BoardColors.gray(),
    mirrored: Boolean = false,
    /** New Marked (for the empty list's line). */
    marked: Boolean = false,
    /** Keep and Delete in each row's bottom right corner (not while selecting). */
    onKeep: ((SavedBlunder) -> Unit)? = null,
    onDelete: ((SavedBlunder) -> Unit)? = null,
) {
    if (blunders.isEmpty()) {
        com.boldblot.backgammonplyground.ui.positions.EmptyListText(if (marked) "No marked positions." else "No new errors.", filtered, modifier)
        return
    }
    LazyColumn(modifier) {
        items(blunders, key = { it.entity.id }) { b ->
            val d = b.decision
            val id = b.entity.id
            // As in My positions: the player who decides at the bottom, with the dice.
            val sp = com.boldblot.backgammonplyground.core.StudyPosition.of(d, b.entity.matchLength, true)
            com.boldblot.backgammonplyground.ui.positions.ListRow(
                selected = selection?.let { id in it }, onClick = { onOpen(id) }, onLongClick = onLongClick?.let { { it(id) } },
                board = { m ->
                    if (sp != null) BoardView(
                        board = sp.board, modifier = m, colors = colors, mirrored = mirrored,
                        dice = listOfNotNull(sp.dice?.let { DiceView(Player.HUMAN, it.highFirst) }),
                        cube = sp.setup.cube, cubeOffered = sp.doubled, showNumbers = false,
                    ) else BoardView(
                        board = d.board, modifier = m, colors = colors, mirrored = mirrored,
                        dice = listOfNotNull(d.dice?.let { DiceView(d.player, it.highFirst) }),
                        cube = decisionCube(d).first, cubeOffered = decisionCube(d).second, showNumbers = false,
                    )
                },
                title = (d.dice?.let { "$it  " } ?: "") + describeAction(d.kind, d.board, d.player, d.move),
                pill = { ErrorPill(errText(-b.entity.error / XgRules.errorFactor(b.entity.matchLength)), XgRules.severity(b.entity.error), mono = true) },
                actions = if (onKeep == null && onDelete == null) null else {
                    {
                        onKeep?.let { com.boldblot.backgammonplyground.ui.positions.RowAction(Icons.Default.Check, "Keep") { it(b) } }
                        onDelete?.let { com.boldblot.backgammonplyground.ui.positions.RowAction(Icons.Default.Delete, "Delete") { it(b) } }
                    }
                },
            ) {
                BlunderContext(b, colors, MaterialTheme.typography.bodySmall, threeLines = true)
            }
        }
    }
}

data class BlunderState(
    val loading: Boolean = true,
    val blunders: List<SavedBlunder> = emptyList(),
    val index: Int = 0,
    /** Candidate whose arrow is shown; null = played and best together. */
    val candidate: Int? = null,
    /** Arrows, the bare position, or the position after the move (chosen in the list, or played). */
    val view: ReviewView = ReviewView.ARROWS,
    val settings: Settings = Settings(),
    /** Analyzing the shown blunder again. */
    val analyzing: Boolean = false,
    val message: String? = null,
    /** New Marked (positions marked while playing), not New errors. */
    val marked: Boolean = false,
) {
    val current: SavedBlunder? get() = blunders.getOrNull(index)
    /** The shown decision's size as last analyzed (analyzing again can change it). */
    val severity: Severity get() = XgRules.severity(current?.entity?.error ?: 0f)
    val factor: Float get() = XgRules.errorFactor(current?.entity?.matchLength ?: 0)
}

class BlunderViewModel(val app: PlyGroundApp, private val startId: Long, private val marked: Boolean = false) : ViewModel() {

    private val _state = MutableStateFlow(BlunderState(marked = marked))
    val state: StateFlow<BlunderState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val s = app.settings.settings.first()
            val list = app.repository.blunders(s.blunderSort, s.visible(s.blunderFilter), marked)
            val i = list.indexOfFirst { it.entity.id == startId }.coerceAtLeast(0)
            _state.update { it.copy(loading = false, blunders = list, index = i) }
        }
        viewModelScope.launch { app.settings.settings.collect { s -> _state.update { it.copy(settings = s) } } }
    }

    fun go(i: Int) = _state.update {
        it.copy(index = i.coerceIn(0, (it.blunders.size - 1).coerceAtLeast(0)), candidate = null)
    }

    fun selectCandidate(i: Int?) = _state.update { it.copy(candidate = i) }
    fun setView(v: ReviewView) = _state.update { it.copy(view = v) }

    /** Analyzes the shown blunder again; the new analysis replaces the saved one. */
    fun reanalyze(r: ReanalyzeRequest) {
        val b = _state.value.current ?: return
        if (_state.value.analyzing) return
        _state.update { it.copy(analyzing = true, message = null) }
        viewModelScope.launch {
            val result = runCatching {
                val jacoby = app.repository.match(b.entity.matchId)?.jacoby ?: true
                val re = Reanalysis(app.engine.of(r.engine), r.checker.code, r.cube.code)
                val d = app.engine.run(r.engine, Waiting.ANALYSIS) { re.decision(b.decision, b.entity.matchLength, jacoby) }
                SavedBlunder(app.repository.saveReanalyzedBlunder(b.entity, d), d)
            }
            _state.update { st ->
                result.fold(
                    onSuccess = { nb ->
                        st.copy(
                            analyzing = false, candidate = null,
                            blunders = st.blunders.map { if (it.entity.id == nb.entity.id) nb else it },
                            message = "Analyzed again: ${r.engine.label} ${r.checker.label()}, cube ${r.cube.label(cube = true)}.",
                        )
                    },
                    onFailure = { e -> st.copy(analyzing = false, message = "Analysis failed: ${e.message}") },
                )
            }
        }
    }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    /** Deletes the shown error from New errors; returns it for undo. */
    fun removeCurrent(): BlunderEntity? {
        val b = _state.value.current ?: return null
        _state.update {
            val list = it.blunders - b
            it.copy(blunders = list, index = it.index.coerceAtMost((list.size - 1).coerceAtLeast(0)), candidate = null)
        }
        viewModelScope.launch { app.repository.removeBlunder(b.entity.id) }
        return b.entity
    }

    /** Saved to My positions: off New errors (as "Add to My positions" does), the next one shown. */
    fun removeSaved(id: Long) {
        dropFromList(id)
        // The app's scope: the save may finish after the screen is closed.
        app.appScope.launch { app.repository.removeBlunder(id) }
    }

    /** Keep: the shown error goes into My positions by the automatic sorting rules (Settings → Sort into), off New errors. */
    fun keep() {
        val b = _state.value.current ?: return
        val split = _state.value.settings.errorsSort == com.boldblot.backgammonplyground.data.ErrorsSort.SPLIT
        // The app's scope: the filing may finish after the screen is closed.
        app.appScope.launch { if (keepBlunder(app, b, split)) dropFromList(b.entity.id) }
    }

    private fun dropFromList(id: Long) = _state.update {
        val list = it.blunders.filter { b -> b.entity.id != id }
        it.copy(blunders = list, index = it.index.coerceAtMost((list.size - 1).coerceAtLeast(0)), candidate = null)
    }

    fun undoRemove(e: BlunderEntity) {
        viewModelScope.launch {
            app.repository.restoreBlunder(e)
            val s = _state.value.settings
            val list = app.repository.blunders(s.blunderSort, s.visible(s.blunderFilter), marked)
            _state.update { s -> s.copy(blunders = list, index = list.indexOfFirst { it.entity.id == e.id }.coerceAtLeast(0)) }
        }
    }
}

@Composable
fun BlunderScreen(vm: BlunderViewModel, onBack: () -> Unit, onSettings: () -> Unit = {}) {
    val st by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var removed by remember { mutableStateOf<BlunderEntity?>(null) }
    LaunchedEffect(removed) {
        val e = removed ?: return@LaunchedEffect
        // Undo stays up for 5 seconds (a snackbar with an action would otherwise wait for a tap).
        val r = kotlinx.coroutines.withTimeoutOrNull(5_000) {
            snackbar.showSnackbar("Deleted from New errors", actionLabel = "Undo", withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Indefinite)
        }
        if (r == SnackbarResult.ActionPerformed) vm.undoRemove(e)
        removed = null
    }
    val onRemove = { removed = vm.removeCurrent() }
    Box(Modifier.fillMaxSize()) {
        val b = st.current
        when {
            st.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            b == null -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No new errors left.")
                TextButton(onClick = onBack) { Text("Back") }
            }
            else -> BlunderContent(st, b, vm, onBack, onRemove, onSettings)
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun BlunderContent(st: BlunderState, b: SavedBlunder, vm: BlunderViewModel, onBack: () -> Unit, onRemove: () -> Unit, onSettings: () -> Unit) {
    var saving by remember { mutableStateOf(false) }
    var ask by remember { mutableStateOf(false) }
    if (ask) ReanalyzeDialog(st.settings, gameNumber = null, onDismiss = { ask = false }, match = (st.current?.entity?.matchLength ?: 0) > 0,
        showChecker = b.decision.kind == DecisionKind.CHECKER, showCube = b.decision.kind != DecisionKind.CHECKER, onStart = { ask = false; vm.reanalyze(it) })
    // The ⋯ menu: Analyze again and Settings (My positions, where Keep's sorting is set).
    val more: @Composable () -> Unit = {
        var open by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, "More") }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Analyze again") }, enabled = !st.analyzing, leadingIcon = { Icon(Icons.Default.Refresh, null) },
                    onClick = { open = false; ask = true },
                )
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("Settings") }, leadingIcon = { Icon(Icons.Default.Settings, null) },
                    onClick = { open = false; onSettings() },
                )
            }
        }
    }
    val jacoby by produceState(true, b.entity.matchId) { value = vm.app.repository.match(b.entity.matchId)?.jacoby ?: true }
    val study = remember(b, jacoby) { StudyPosition.of(b.decision, b.entity.matchLength, jacoby) }
    if (saving && study != null) SaveToPositionsDialog(
        vm.app, study, "Blunder list", b.labels, com.boldblot.backgammonplyground.core.MyAnswer.played(b.decision),
        onSaved = { vm.removeSaved(b.entity.id) },
    ) { saving = false }
    val onSave = { saving = true }.takeIf { study != null }
    val capture = rememberBoardCapture()
    val share: @Composable () -> Unit = {
        var open by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { open = true }) { Icon(Icons.Default.Share, "Share") }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                SharePositionItems(b.decision, b.entity.matchLength, jacoby, PositionShare.title(b.decision, b.entity.matchLength, com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current), capture, b.entity.cpuLevel) { open = false }
            }
        }
    }
    // Keep: filed into My positions, the next error shown.
    val onKeep = { vm.keep() }
    // Deep dive, as from a saved position: the play made first, then the best.
    val onDive: (() -> Unit)? = study?.let { p ->
        {
            val a = com.boldblot.backgammonplyground.core.PositionAnalysis(checker = b.decision.checker, cube = b.decision.cubeEval)
            com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest.preset(p, a, com.boldblot.backgammonplyground.core.MyAnswer.played(b.decision), null)
                ?.let { vm.app.pendingDeepDive.value = it }
        }
    }
    val title = if (st.marked) "New marked" else "New errors"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            // Landscape: the side panel holds the top row and the view chips (fixed), then played / best and the details
            // (they scroll); the board takes the rest, with the arrows, Keep and Delete under it.
            val sideWidth = minOf(440.dp, maxWidth * 0.48f)
            Row(Modifier.fillMaxSize().padding(6.dp)) {
                Column(Modifier.width(sideWidth).fillMaxHeight()) {
                    TopRow(onBack, share, more, title)
                    ReviewViewChips(st.view, b.decision.move != null, vm::setView, onSave, Modifier.fillMaxWidth().padding(bottom = 4.dp), onDeepDive = onDive)
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        PlayedBest(st, b.decision, vm)
                        Detail(st, b, vm)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    val (topStrip, bottomStrip) = blunderStrips(st, b)
                    com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                        top = topStrip, bottom = bottomStrip,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        capture = capture, showStrips = true,
                    ) { m -> Board(st, b.decision, m) }
                    NavRow(st, vm, onKeep, onRemove)
                }
            }
        } else {
            // Portrait: everything under the board scrolls together.
            Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                TopRow(onBack, share, more, title)
                val (topStrip, bottomStrip) = blunderStrips(st, b)
                com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                    top = topStrip, bottom = bottomStrip,
                    modifier = Modifier.fillMaxWidth(),
                    capture = capture, showStrips = true,
                ) { m -> Board(st, b.decision, m) }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    PlayedBest(st, b.decision, vm)
                    NavRow(st, vm, onKeep, onRemove)
                    ReviewViewChips(st.view, b.decision.move != null, vm::setView, onSave, Modifier.fillMaxWidth(), onDeepDive = onDive)
                    Detail(st, b, vm)
                }
            }
        }
    }
}

@Composable
private fun TopRow(onBack: () -> Unit, share: @Composable () -> Unit, more: @Composable () -> Unit, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        share()
        more()
    }
}

@Composable
private fun Board(st: BlunderState, d: DecisionRecord, modifier: Modifier) {
    val (board, after) = reviewBoard(d, st.view, st.candidate)
    val dice = d.dice?.takeIf { !after }?.let { DiceView(d.player, it.highFirst) }
    BoardView(
        board = board, modifier = modifier,
        colors = boardColorsFor(st.settings),
        mirrored = st.settings.mirrorBoard,
        dice = listOfNotNull(dice),
        cube = decisionCube(d).first,
        cubeOffered = decisionCube(d).second,
        crawford = d.crawford,
        crawfordSign = st.settings.crawfordSign,
        dmp = com.boldblot.backgammonplyground.core.Scoring.isDmp(st.current?.entity?.matchLength ?: 0, d.score, d.crawford),
        pips = listOf(board.pipCount(Player.HUMAN), board.pipCount(Player.CPU)),
        arrows = if (st.view.arrows) decisionArrows(d, st.candidate, st.factor) else emptyList(), arrowsAfter = after,
    )
}

/** The played / best line (a cube error or one not analyzed keeps it too, so nothing jumps). */
@Composable
private fun blunderStrips(st: BlunderState, b: SavedBlunder): Pair<com.boldblot.backgammonplyground.ui.board.PlayerStripInfo, com.boldblot.backgammonplyground.ui.board.PlayerStripInfo> {
    val d = b.decision
    val e = b.entity
    val colors = boardColorsFor(st.settings)
    val watched = Opponent.watchedNames(e.cpuLevel)
    val meName = st.settings.playerName.ifBlank { "Player" }
    val oppName = Opponent.displayName(e.cpuLevel).ifBlank { "Computer" }
    val bottomName = when {
        watched != null -> if (e.opponent) watched.second else watched.first
        e.opponent -> oppName
        else -> meName
    }
    val topName = when {
        watched != null -> if (e.opponent) watched.first else watched.second
        e.opponent -> meName
        else -> oppName
    }
    val detail = if (e.matchLength == 0) "Unlimited" else "${e.matchLength}-pt match"
    val top = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = topName,
        score = d.score.getOrElse(Player.CPU) { 0 },
        oppScore = d.score.getOrElse(Player.HUMAN) { 0 },
        matchLength = e.matchLength,
        scoreAway = st.settings.scoreAway,
        crawford = d.crawford,
        checker = colors.cpu,
        rim = colors.cpuRim,
        onRoll = false,
        detail = Opponent.displayName(e.cpuLevel),
    )
    val bottom = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = bottomName,
        score = d.score.getOrElse(Player.HUMAN) { 0 },
        oppScore = d.score.getOrElse(Player.CPU) { 0 },
        matchLength = e.matchLength,
        scoreAway = st.settings.scoreAway,
        crawford = d.crawford,
        checker = colors.human,
        rim = colors.humanRim,
        onRoll = true,
        detail = detail,
    )
    return top to bottom
}

@Composable
private fun PlayedBest(st: BlunderState, d: DecisionRecord, vm: BlunderViewModel) {
    if (!st.settings.showPlayedBest) return
    val a = d.checker
    if (a != null && a.candidates.isNotEmpty()) {
        val played = a.candidates.getOrNull(a.playedIndex)
        val best = a.candidates.first()
        PlayedBestBar(
            playedText = played?.let { MoveNotation.format(d.board, d.player, it.move) } ?: "?",
            playedError = d.error, playedSeverity = st.severity,
            bestText = MoveNotation.format(d.board, d.player, best.move), bestEquity = best.equity,
            modifier = Modifier.padding(top = 4.dp),
            onPlayed = { vm.selectCandidate(a.playedIndex) },
            onBest = { vm.selectCandidate(0) },
        )
    } else {
        // Cube errors and errors not analyzed keep the bar too, so the board and the buttons don't jump.
        PlayedBestBar(
            playedText = describeAction(d.kind, d.board, d.player, d.move),
            playedError = d.error, playedSeverity = st.severity,
            bestText = d.cubeEval?.let { bestCubeLabel(it, d.kind, d.beavers) } ?: "[n/a]", bestEquity = null,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** ‹ n / N ›, Keep (filed into My positions as Settings → Sort into says) and Delete. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NavRow(st: BlunderState, vm: BlunderViewModel, onKeep: () -> Unit, onRemove: () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.go(st.index - 1) }, enabled = st.index > 0) { Icon(Icons.AutoMirrored.Filled.NavigateBefore, "Previous") }
            Text("${st.index + 1} / ${st.blunders.size}", style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { vm.go(st.index + 1) }, enabled = st.index < st.blunders.size - 1) {
                Icon(Icons.AutoMirrored.Filled.NavigateNext, "Next")
            }
        }
        val colors = com.boldblot.backgammonplyground.ui.components.negativeChipColors()
        AssistChip(
            onClick = onKeep, label = { Text("Keep") }, colors = colors, border = null,
            leadingIcon = { Icon(Icons.Default.Check, null, Modifier.size(AssistChipDefaults.IconSize)) },
        )
        AssistChip(
            onClick = onRemove, label = { Text("Delete") }, colors = colors, border = null,
            leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(AssistChipDefaults.IconSize)) },
        )
    }
}

@Composable
private fun Detail(st: BlunderState, b: SavedBlunder, vm: BlunderViewModel) {
    val d = b.decision
    // The match's Jacoby rule, for the cube points of a money game.
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.boldblot.backgammonplyground.PlyGroundApp
    val jacoby by androidx.compose.runtime.produceState(true, b.entity.matchId) { value = app.repository.match(b.entity.matchId)?.jacoby ?: true }
    val colors = boardColorsFor(st.settings)
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "You: ${describeAction(d.kind, d.board, d.player, d.move)}" + (d.dice?.let { "  ($it)" } ?: ""),
                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f),
            )
            SeverityBadge(st.severity, b.entity.error, factor = st.factor)
        }
        BlunderContext(b, colors, MaterialTheme.typography.labelMedium)
        // Analyze again is in the ⋯ menu; its progress and message show here.
        if (st.analyzing || st.message != null) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            if (st.analyzing) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            st.message?.let {
                Text("  $it", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f).clickable(onClick = vm::dismissMessage))
            }
        }
        Spacer(Modifier.height(4.dp))
        when {
            d.checker != null && d.checker.candidates.isNotEmpty() -> CandidateList(
                board = d.board, player = d.player, analysis = d.checker, factor = st.factor,
                highlightIndex = d.checker.playedIndex, maxRows = 8, selectedIndex = st.candidate, detailed = true,
                moverColor = colors.human, opponentColor = colors.cpu, moverRim = colors.humanRim, opponentRim = colors.cpuRim,
                onSelect = { i, _ -> vm.selectCandidate(if (st.candidate == i) null else i) },
            )
            d.cubeEval != null -> CubeTable(d.cubeEval, d.kind, st.factor, d.beavers, colors = colors, rollerHuman = (d.player == Player.HUMAN) != d.kind.isResponse,
                situation = CubeSituation.of(d, b.entity.matchLength, jacoby))
        }
    }
}

/**
 * Keep: [b] goes into My positions by the automatic sorting rules (Settings → Sort into), and off the list.
 * False, with a message, when My positions is full: [b] stays.
 */
suspend fun keepBlunder(app: PlyGroundApp, b: SavedBlunder, split: Boolean): Boolean {
    val jacoby: suspend (Long) -> Boolean = { id -> app.repository.match(id)?.jacoby ?: true }
    val sortable = AutoLabel.CHECKER.name in b.labels || AutoLabel.CUBE.name in b.labels
    val filed = if (split && !sortable) app.positions.addBlunders(listOf(b), com.boldblot.backgammonplyground.data.PositionsRepository.UNCATEGORIZED, jacoby)
    else app.positions.fileErrors(listOf(b), split, jacoby)
    if (filed.refused.isNotEmpty()) {
        val max = app.settings.settings.first().positionsMax
        withContext(Dispatchers.Main) {
            Toast.makeText(app, com.boldblot.backgammonplyground.data.PositionsRepository.fullText(max), Toast.LENGTH_LONG).show()
        }
        return false
    }
    app.repository.removeBlunder(b.entity.id)
    return true
}
