package com.boldblot.backgammonplyground.ui.position

import com.boldblot.backgammonplyground.core.ScoreSetup
import com.boldblot.backgammonplyground.core.QuickScore
import com.boldblot.backgammonplyground.core.FavouriteScores
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.widthIn
import com.boldblot.backgammonplyground.ui.learning.LearningTools
import com.boldblot.backgammonplyground.ui.learning.LearningToolsMenu
import com.boldblot.backgammonplyground.ui.learning.StudyBoard
import com.boldblot.backgammonplyground.ui.learning.TempMapPanel
import com.boldblot.backgammonplyground.ui.learning.TempMapState
import com.boldblot.backgammonplyground.ui.learning.TempRequest
import com.boldblot.backgammonplyground.ui.learning.afterScene
import com.boldblot.backgammonplyground.ui.learning.beforeScene
import androidx.compose.material.icons.automirrored.filled.MenuBook
import com.boldblot.backgammonplyground.ui.components.CubeSituation
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.platform.LocalClipboardManager
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.ui.positions.SaveToPositionsDialog
import com.boldblot.backgammonplyground.core.BAR
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.ui.board.ArrowColors
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.board.BoardView
import com.boldblot.backgammonplyground.ui.board.DiceView
import com.boldblot.backgammonplyground.ui.board.arrowsFor
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.AnalysisLevelPicker
import com.boldblot.backgammonplyground.ui.components.CandidateList
import com.boldblot.backgammonplyground.ui.components.CubeTable
import com.boldblot.backgammonplyground.ui.learning.TempMode

/**
 * Set up any position and analyze it: tap the board to place checkers, choose who is on
 * roll, the dice (none = cube decision), the score and the cube, or import one as an XGID or a
 * GNU Backgammon ID.
 */
@Composable
fun PositionScreen(vm: PositionViewModel, onBack: () -> Unit) {
    val st by vm.state.collectAsState()
    val capture = com.boldblot.backgammonplyground.ui.review.rememberBoardCapture()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(st.message) {
        val m = st.message ?: return@LaunchedEffect
        snackbar.showSnackbar(m, withDismissAction = true)
        vm.dismissMessage()
    }
    val colors = boardColorsFor(st.settings)
    // Learning tools: the Match equity table's dialog and the Temperature map beside the board.
    var table by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val temp = remember { TempMapState(vm.app, scope) }
    LaunchedEffect(st.board, st.onRoll, st.dice, st.matchLength, st.score, st.cube) { temp.close() }
    var racing by remember { mutableStateOf(false) }
    val tools = LearningTools(
        table = { table = true },
        map = positionRequest(st, TempMode.MAP)?.let { r -> { temp.open(r, st.settings.tempDepth) } },
        practice = positionRequest(st, TempMode.PRACTICE)?.let { r -> { temp.open(r, st.settings.tempDepth) } },
        hits = positionRequest(st, TempMode.HITS)?.let { r -> { temp.open(r, st.settings.tempDepth) } },
        race = st.board.takeIf { true }?.takeIf { com.boldblot.backgammonplyground.core.RaceCounts.of(it, st.onRoll) != null }?.let { { racing = true } },
    )
    if (racing) st.board.takeIf { true }?.let { b -> com.boldblot.backgammonplyground.ui.components.RaceDialog(b, st.onRoll, if (st.onRoll == Player.HUMAN) "player 1" else "player 2", if (st.onRoll == Player.HUMAN) listOf("player 1", "player 2") else listOf("player 2", "player 1")) { racing = false } }
    if (table) {
        val away = if (st.matchLength > 0) (st.matchLength - st.score[Player.HUMAN]) to (st.matchLength - st.score[Player.CPU]) else null
        com.boldblot.backgammonplyground.ui.components.MetDialog(away, postCrawford = st.crawfordPossible && !st.isCrawford) { table = false }
    }
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                val side = minOf(400.dp, maxWidth * 0.42f)
                Row(Modifier.fillMaxSize().padding(6.dp)) {
                    Column(Modifier.width(side).fillMaxHeight()) {
                        if (temp.isOpen) TempMapPanel(temp, st.settings, Modifier.fillMaxSize()) else {
                            TopRow(vm, st, capture, onBack, tools)
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { Controls(st, vm, colors) }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            EditorBoard(st, vm, colors, capture, Modifier.aspectRatio(1.38f), temp.board())
                        }
                        if (!temp.isOpen) BrushRow(st, vm, colors)
                    }
                }
            } else {
                val scroll = rememberScrollState()
                var resultsTop by remember { mutableStateOf(0) }
                // scroll the results' first line to the top when they arrive
                LaunchedEffect(st.checker, st.cubeEval) {
                    if (st.checker != null || st.cubeEval != null) scroll.animateScrollTo(resultsTop)
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                    TopRow(vm, st, capture, onBack, tools)
                    EditorBoard(st, vm, colors, capture, Modifier.fillMaxWidth().aspectRatio(1.38f), temp.board())
                    if (temp.isOpen) TempMapPanel(temp, st.settings, Modifier.weight(1f).fillMaxWidth()) else {
                        BrushRow(st, vm, colors)
                        Column(Modifier.weight(1f).verticalScroll(scroll)) { Controls(st, vm, colors) { resultsTop = it } }
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun TopRow(vm: PositionViewModel, st: PositionState, capture: com.boldblot.backgammonplyground.ui.review.BoardCapture, onBack: () -> Unit, tools: LearningTools) {
    val canUndo = st.canUndo
    var menu by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var learning by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf<StudyPosition?>(null) }
    val clipboard = LocalClipboardManager.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
        Text("Analyze Position", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        IconButton(onClick = vm::undo, enabled = canUndo) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo") }
        IconButton(onClick = vm::deepDive) { com.boldblot.backgammonplyground.ui.components.DeepDiveIcon("Deep dive") }
        // Share, as in the review and the quiz: the XGID, the board, or the board with the top 5
        // (analyzed first when there is no analysis yet).
        val context = LocalContext.current
        val unit = com.boldblot.backgammonplyground.ui.components.LocalErrorUnit.current
        val shareChances = com.boldblot.backgammonplyground.ui.components.LocalShareChances.current
        val scope = rememberCoroutineScope()
        val away = com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current
        fun shareTitle() = vm.study()?.let { com.boldblot.backgammonplyground.ui.review.PositionShare.title(it, away) } ?: "Analyze Position"
        // The decision entered is marked in the picture, with its error level.
        fun shareLines(s: PositionState) = com.boldblot.backgammonplyground.ui.review.PositionShare.analysisLines(
            s.board, s.onRoll, s.checker, s.cubeEval, response = s.isOffered, beavers = false,
            playedIndex = s.playIndex, playedKind = s.cubeChoice?.kind, factor = XgRules.errorFactor(s.matchLength),
            playedAnswer = s.cubeChoice?.answer,
        )
        fun shareLabel(s: PositionState) = (s.checker?.label ?: s.cubeEval?.label)?.ifBlank { null }
        Box {
            IconButton(onClick = { sharing = true }) { Icon(Icons.Default.Share, "Share") }
            DropdownMenu(sharing, onDismissRequest = { sharing = false }) {
                com.boldblot.backgammonplyground.ui.review.SharePositionItems(
                    xgid = vm.exportId(xgid = true), title = shareTitle(), lines = shareLines(st), capture = capture,
                    analysisLabel = shareLabel(st), playedTag = "decision",
                    noAnalysis = {
                        val job = vm.analyze()
                        if (job != null) scope.launch {
                            job.join()
                            val s = vm.state.value
                            val lines = shareLines(s)
                            if (lines.isNotEmpty()) com.boldblot.backgammonplyground.ui.review.PositionShare.analysisImage(
                                context, capture, shareTitle(), lines, vm.exportId(xgid = true), unit, playedTag = "decision", analysisLabel = shareLabel(s), chances = shareChances,
                            )
                        }
                    },
                ) { sharing = false }
            }
        }
        Box {
            LearningToolsMenu(learning, { learning = false }, tools)
            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Play from here…") }, enabled = vm.state.value.problem == null,
                    onClick = { menu = false; vm.app.pendingPractice.value = vm.exportId(xgid = true) },
                )
                DropdownMenuItem(text = { Text("Deep dive…") }, onClick = { menu = false; vm.deepDive() })
                DropdownMenuItem(text = { Text("Learning tools…") }, onClick = { menu = false; learning = true })
                DropdownMenuItem(text = { Text("Import XGID…") }, onClick = { menu = false; importing = true })
                DropdownMenuItem(text = { Text("Starting position") }, onClick = { menu = false; vm.startPosition() })
                DropdownMenuItem(text = { Text("Clear board") }, onClick = { menu = false; vm.clear() })
                DropdownMenuItem(text = { Text("Swap sides") }, onClick = { menu = false; vm.swapSides() })
                DropdownMenuItem(text = { Text("Copy XGID") }, onClick = { menu = false; clipboard.setText(AnnotatedString(vm.exportId(xgid = true))) })
                DropdownMenuItem(text = { Text("Copy GNU ID") }, onClick = { menu = false; clipboard.setText(AnnotatedString(vm.exportId(xgid = false))) })
                DropdownMenuItem(
                    text = { Text("Save to My positions") }, enabled = vm.state.value.problem == null,
                    onClick = { menu = false; saving = vm.study() },
                )
            }
        }
    }
    saving?.let { SaveToPositionsDialog(vm.app, it, "Analyze Position") { saving = null } }
    if (importing) PositionIdImportDialog(onDismiss = { importing = false }, read = vm::import)
}

/**
 * Import a position as XG or GNU Backgammon write it: an XGID, or a Position ID with its Match ID.
 * [read] takes the text and returns an error message, or null when it was read (the dialog closes).
 */
@Composable
fun PositionIdImportDialog(onDismiss: () -> Unit, read: (String) -> String?) {
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    fun import() {
        error = read(text)
        if (error == null) onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import a position") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Paste an XGID from eXtreme Gammon, or a GNU Backgammon Position ID with its Match ID.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = text, onValueChange = { text = it; error = null },
                    label = { Text("XGID or GNU ID") }, minLines = 2, maxLines = 4,
                    isError = error != null,
                    supportingText = { Text(error ?: "XGID=-b----E-C---eE---c-e----B-:0:0:1:00:0:0:0:0:10  ·  4HPwATDgc/ABMA:cAkAAAAAAAAA") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(onClick = { clipboard.getText()?.text?.let { text = it; error = null } }) {
                    Icon(Icons.Default.ContentPaste, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Paste")
                }
            }
        },
        confirmButton = { TextButton(onClick = ::import, enabled = text.isNotBlank()) { Text("Import") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun EditorBoard(st: PositionState, vm: PositionViewModel, colors: BoardColors, capture: com.boldblot.backgammonplyground.ui.review.BoardCapture, modifier: Modifier, study: StudyBoard? = null) {
    val topStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = "Player 2",
        score = st.score[Player.CPU],
        oppScore = st.score[Player.HUMAN],
        matchLength = st.matchLength,
        scoreAway = st.settings.scoreAway,
        crawford = st.isCrawford,
        checker = colors.cpu,
        rim = colors.cpuRim,
        onRoll = st.onRoll == Player.CPU,
        detail = if (st.matchLength == 0) "Unlimited" else "${st.matchLength}-point match",
    )
    val bottomStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = "Player 1",
        score = st.score[Player.HUMAN],
        oppScore = st.score[Player.CPU],
        matchLength = st.matchLength,
        scoreAway = st.settings.scoreAway,
        crawford = st.isCrawford,
        checker = colors.human,
        rim = colors.humanRim,
        onRoll = st.onRoll == Player.HUMAN,
        detail = if (st.matchLength == 0) "Unlimited" else "${st.matchLength}-point match",
    )
    if (study != null) {
        com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
            top = topStrip, bottom = bottomStrip, modifier = modifier,
            capture = capture, showStrips = false,
        ) { m ->
            BoardView(
                board = study.board, modifier = m, colors = colors, mirrored = st.settings.mirrorBoard,
                dice = listOfNotNull(study.dice), cube = study.cube, crawford = study.crawford, crawfordSign = st.settings.crawfordSign,
                dmp = study.dmp, pips = listOf(study.board.pipCount(Player.HUMAN), study.board.pipCount(Player.CPU)),
            )
        }
        return
    }
    val a = st.checker
    val play = st.play?.takeIf { !it.isEmpty }
    val arrows = if (a != null && a.candidates.isNotEmpty()) {
        val i = st.selected.coerceIn(0, a.candidates.lastIndex)
        val c = a.candidates[i]
        val sev = XgRules.severity((a.bestEquity - c.equity) * XgRules.errorFactor(st.matchLength))
        arrowsFor(st.onRoll, c.move, if (i == 0) ArrowColors.best else ArrowColors.forSeverity(sev))
    } else if (play != null) arrowsFor(st.onRoll, play, ArrowColors.neutral)
    else emptyList()
    // "Your play" while a play is being entered: the board takes moves of the player on roll, not edits.
    val entering = st.playMode && st.hasDice && st.play == null
    val board = st.shownBoard
    // The cube decision is made on the board (chips over it, outside the shared picture); nothing is shown below it.
    Box(modifier) {
    com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
        top = topStrip, bottom = bottomStrip, modifier = Modifier.fillMaxSize(),
        capture = capture, showStrips = false,
    ) { m ->
        BoardView(
            board = board, modifier = m, colors = colors, mirrored = st.settings.mirrorBoard,
            dice = if (st.hasDice) listOf(DiceView(st.onRoll, listOf(st.dice[0]!!, st.dice[1]!!).sortedDescending())) else emptyList(),
            cube = if (st.isCrawford) com.boldblot.backgammonplyground.core.CubeState() else st.cube,
            cubeOffered = st.isOffered,
            pips = listOf(board.pipCount(Player.HUMAN), board.pipCount(Player.CPU)),
            arrows = if (entering) emptyList() else arrows,
            movable = if (entering) st.entry?.movable(st.steps).orEmpty() else emptySet(),
            onTap = if (entering) vm::tapPlay else null,
            onDrag = if (entering) vm::dragPlay else null,
            dragPlayer = st.onRoll,
            onEditTap = if (st.playMode) null else { target, slot, barPlayer -> if (target == BAR) vm.tapBar(barPlayer, slot) else vm.tapPoint(target, slot) },
            onEditSwipe = if (st.playMode) null else { target, delta, barPlayer -> if (target == BAR) vm.swipeBar(barPlayer, delta) else vm.swipePoint(target, delta) },
        )
    }
    if (st.playMode && st.entry == null) CubeChips(st, vm, Modifier.align(Alignment.Center))
    }
}

@Composable
private fun BrushRow(st: PositionState, vm: PositionViewModel, colors: BoardColors) {
    // Setting the position up, or entering the decision made in it.
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        listOf(false to "Set up", true to "Your decision").forEachIndexed { i, (on, label) ->
            SegmentedButton(selected = st.playMode == on, onClick = { vm.setPlayMode(on) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) {
                Text(label, maxLines = 1)
            }
        }
    }
}

/** Set up: whose checkers a tap places, the swipe option and the hint; in the scrolling part so the board can be bigger. */
@Composable
private fun PlacementRow(st: PositionState, vm: PositionViewModel, colors: BoardColors) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("Tap places ", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
            listOf(Player.HUMAN to "Yours", Player.CPU to "Opponent's").forEachIndexed { i, (p, label) ->
                SegmentedButton(
                    selected = st.brush == p, onClick = { vm.setBrush(p) },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                    icon = { Swatch(if (p == Player.HUMAN) colors.human else colors.cpu) },
                ) { Text(label, maxLines = 1) }
            }
        }
    }
    Row(Modifier.fillMaxWidth().toggleable(st.settings.oppositeSwipe, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = vm::setOppositeSwipe), verticalAlignment = Alignment.CenterVertically) {
        Text("Opposite swipe", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
        Switch(checked = st.settings.oppositeSwipe, onCheckedChange = null)
    }
    Text(
        "Opposite swipe: a swipe changes the checkers on the point across the board, so a hand low on the screen can reach the far points.",
        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    val off = listOf(st.board.off(Player.HUMAN), st.board.off(Player.CPU))
    Text(
        "Tap a checker slot to set the count, tap the top checker to remove it. Drag along a point towards the " +
            "middle to add checkers, back to remove them. Not on the board = borne off " +
            "(you ${off[0]}, opponent ${off[1]}).",
        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** The cube decision as chips over the board: No double / Double, or Take / Pass when the cube is offered. */
@Composable
private fun CubeChips(st: PositionState, vm: PositionViewModel, modifier: Modifier) {
    val choices = when {
        st.isOffered -> listOf(com.boldblot.backgammonplyground.core.CubeChoice.TAKE, com.boldblot.backgammonplyground.core.CubeChoice.PASS)
        st.canDouble -> listOf(com.boldblot.backgammonplyground.core.CubeChoice.NO_DOUBLE, com.boldblot.backgammonplyground.core.CubeChoice.DOUBLE)
        else -> return
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { c ->
            FilterChip(
                selected = st.cubeChoice == c, onClick = { vm.setCubeChoice(if (st.cubeChoice == c) null else c) }, label = { Text(c.label) },
                colors = FilterChipDefaults.filterChipColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
            )
        }
    }
}

/** "Your decision": the play being entered (with Undo and Clear), or the cube decision as chips. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DecisionRow(st: PositionState, vm: PositionViewModel) {
    val decider = if (st.isOffered) Player.other(st.onRoll) else st.onRoll
    val who = if (decider == Player.HUMAN) "Your" else "Your opponent's"
    val hint = MaterialTheme.typography.labelSmall
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val factor = XgRules.errorFactor(st.matchLength)
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        val e = st.entry
        if (e != null) {
            val shown = when {
                st.play?.isEmpty == true -> "no legal move"
                st.play != null -> com.boldblot.backgammonplyground.core.MoveNotation.format(st.board, st.onRoll, st.play)
                st.steps.isNotEmpty() -> com.boldblot.backgammonplyground.core.MoveNotation.format(st.board, st.onRoll, com.boldblot.backgammonplyground.core.Move(st.steps)) + " …"
                else -> "–"
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$who play: ", style = MaterialTheme.typography.labelLarge)
                Text(shown, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                // Its error, once the analysis has it.
                val a = st.checker
                val i = st.playIndex
                if (a != null && i != null) {
                    val diff = a.candidates[i].equity - a.bestEquity
                    val sev = XgRules.severity(-diff * factor)
                    if (diff < -0.0005f) com.boldblot.backgammonplyground.ui.components.ErrorPill(com.boldblot.backgammonplyground.ui.components.errText(diff), sev, style = MaterialTheme.typography.bodySmall, mono = true)
                    else Text(sev.label, style = MaterialTheme.typography.labelLarge, color = com.boldblot.backgammonplyground.ui.theme.Quality.color(sev, androidx.compose.foundation.isSystemInDarkTheme()))
                }
                TextButton(onClick = vm::undoPlayStep, enabled = st.steps.isNotEmpty() && !st.analyzing) { Text("Undo") }
                TextButton(onClick = vm::clearDecision, enabled = st.steps.isNotEmpty() && !st.analyzing) { Text("Clear") }
            }
            Text(
                if (st.play == null) "Tap a checker of the player on roll to move it (the higher die first), or drag it; tap an empty point to make it. " +
                    "Analyze then always includes this play, searched as deeply as the best plays."
                else "Analyze includes this play, searched as deeply as the best plays.",
                style = hint, color = grey,
            )
        } else {
            Text("$who cube decision", style = MaterialTheme.typography.labelLarge)
            val canChoose = st.isOffered || st.canDouble
            if (!canChoose) {
                Text("The player on roll can't double here.", style = hint, color = grey)
            } else {
                Text("Choose on the board" + if (st.isOffered) ": take or pass." else ": No double or Double.", style = hint, color = grey)
                st.cubeEval?.let { ev -> st.cubeChoice?.let { c ->
                    val err = c.error(ev)
                    val sev = XgRules.severity(err * factor)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${c.label}: ", style = MaterialTheme.typography.bodyMedium)
                        if (err > 0.0005f) com.boldblot.backgammonplyground.ui.components.ErrorPill(com.boldblot.backgammonplyground.ui.components.errText(-err), sev, style = MaterialTheme.typography.bodySmall, mono = true)
                        else Text(sev.label, style = MaterialTheme.typography.labelLarge, color = com.boldblot.backgammonplyground.ui.theme.Quality.color(sev, androidx.compose.foundation.isSystemInDarkTheme()))
                    }
                } }
            }
        }
    }
}

@Composable
private fun Swatch(c: Color) {
    Box(Modifier.size(14.dp).background(c, RoundedCornerShape(7.dp)).border(1.dp, Color(0x55000000), RoundedCornerShape(7.dp)))
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun Controls(st: PositionState, vm: PositionViewModel, colors: BoardColors, onResultsTop: (Int) -> Unit = {}) {
    Column(Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (st.playMode) DecisionRow(st, vm) else PlacementRow(st, vm, colors)
        Labelled("On roll") {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(Player.HUMAN to "Player 1", Player.CPU to "Player 2").forEachIndexed { i, (p, label) ->
                    SegmentedButton(selected = st.onRoll == p, onClick = { vm.setOnRoll(p) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                }
            }
        }
        Labelled("Dice") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DiePicker(st.dice[0]) { vm.setDie(0, it) }
                Spacer(Modifier.width(8.dp))
                DiePicker(st.dice[1]) { vm.setDie(1, it) }
                Spacer(Modifier.width(10.dp))
                if (st.dice.any { it != null }) {
                    TextButton(onClick = vm::clearDice) { Text("No dice") }
                } else {
                    Text("None: cube decision", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Labelled("Game") {
            Column {
                QuickScores(st, vm)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MatchPicker(st.matchLength, vm::setMatchLength)
                    Spacer(Modifier.width(8.dp))
                    if (st.matchLength == 0) {
                        Text("Jacoby", Modifier.weight(1f), textAlign = TextAlign.End)
                        Spacer(Modifier.width(6.dp))
                        Switch(st.jacoby, vm::setJacoby)
                    }
                }
                if (st.matchLength > 0) {
                    FlowRow(verticalArrangement = Arrangement.Center, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ScoreStepper("Player 1", st.score[0], st.matchLength) { vm.setScore(Player.HUMAN, it) }
                        ScoreStepper("Player 2", st.score[1], st.matchLength) { vm.setScore(Player.CPU, it) }
                    }
                    if (st.crawfordPossible) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Crawford game", Modifier.weight(1f))
                            Switch(st.crawford, vm::setCrawford)
                        }
                    }
                }
            }
        }
        if (!st.isCrawford) {
            Labelled("Cube") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CubePicker(st.cube.value) { v -> vm.setCube(v, st.cube.owner) }
                    Spacer(Modifier.width(8.dp))
                    if (st.cube.value > 1) {
                        SingleChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                            listOf(Player.HUMAN to "Player 1's", Player.CPU to "Player 2's").forEachIndexed { i, (p, label) ->
                                SegmentedButton(selected = st.cube.owner == p, onClick = { vm.setCube(st.cube.value, p) },
                                    shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                            }
                        }
                    } else {
                        Text("centred", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            // A cube decision: the whole decision of the player on roll, or a double already offered (take or pass).
            if (!st.hasDice) {
                Labelled("Cube decision") {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        listOf(false to "On roll decides", true to "Double offered").forEachIndexed { i, (on, label) ->
                            SegmentedButton(selected = st.offered == on, onClick = { vm.setOffered(on) }, shape = SegmentedButtonDefaults.itemShape(i, 2)) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
        // The analysis settings sit behind a button; the line under it states what Analyze will run with.
        var settingsOpen by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
        Column {
            TextButton(onClick = { settingsOpen = !settingsOpen }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)) {
                Icon(Icons.Default.Tune, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Analysis settings")
                Icon(if (settingsOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp))
            }
            Text(
                if (st.hasDice) "${st.engine.label} · checker play ${st.checkerDepth.label()}" else "${st.engine.label} · cube ${st.cubeDepth.label(cube = true)}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (settingsOpen) {
                Spacer(Modifier.height(4.dp))
                AnalysisLevelPicker(
                    engine = st.engine, onEngine = vm::setEngine,
                    checker = st.checkerDepth, cube = st.cubeDepth, onChange = vm::setLevel, match = st.matchLength > 0,
                )
            }
        }
        Button(onClick = vm::analyze, enabled = !st.analyzing, modifier = Modifier.fillMaxWidth()) {
            if (st.analyzing) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
                Text("Analyzing…")
            } else {
                Text(if (st.hasDice) "Best moves" else "Cube decision")
            }
        }
        Column(
            Modifier.onGloballyPositioned { onResultsTop(it.positionInParent().y.toInt()) },
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) { Results(st, vm, colors) }
    }
}

/** U, D, S and G as eXtreme Gammon has them, then the saved scores (hold one to remove it). */
@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun QuickScores(st: PositionState, vm: PositionViewModel) {
    val scope = rememberCoroutineScope()
    val away = com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current
    val saved = remember(st.settings.favouriteScores) { FavouriteScores.decode(st.settings.favouriteScores) }
    fun change(f: (List<ScoreSetup>) -> List<ScoreSetup>) {
        scope.launch { vm.app.settings.update { it.copy(favouriteScores = FavouriteScores.encode(f(FavouriteScores.decode(it.favouriteScores)))) } }
    }
    val now = ScoreSetup(st.matchLength, if (st.matchLength == 0) listOf(0, 0) else st.score, st.isCrawford)
    val quick = QuickScore.entries.firstOrNull { it.setup(st.matchLength, st.onRoll) == now }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        QuickScore.entries.forEach { q ->
            ScoreChip(q.letter, q.tooltip, selected = q == quick) { vm.setMatch(q.setup(st.matchLength, st.onRoll)) }
        }
        Text(quick?.tooltip?.substringBefore(':') ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        saved.forEach { m ->
            ScoreChip(m.label(away), "Saved score, hold to remove it", selected = quick == null && m == now, onHold = {
                com.boldblot.backgammonplyground.AppLog.i("Analyze Position: saved score ${m.label(false)} removed")
                change { it - m }
            }) { vm.setMatch(m) }
        }
        if (now !in saved && saved.size < FavouriteScores.MAX) TextButton(onClick = {
            com.boldblot.backgammonplyground.AppLog.i("Analyze Position: score ${now.label(false)} saved")
            change { FavouriteScores.add(it, now) }
        }) { Text("Save this score") }
    }
    if (saved.isNotEmpty()) Text("Hold a saved score to remove it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ScoreChip(text: String, description: String, selected: Boolean, onHold: (() -> Unit)? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.height(48.dp).padding(vertical = 8.dp).widthIn(min = 44.dp).clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant, shape)
            .combinedClickable(onClickLabel = description, onLongClick = onHold, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
}

@Composable
private fun Results(st: PositionState, vm: PositionViewModel, colors: BoardColors) {
    val factor = XgRules.errorFactor(st.matchLength)
    val who = if (st.onRoll == Player.HUMAN) "You are" else "Your opponent is"
    st.checker?.takeIf { it.candidates.isNotEmpty() }?.let { a ->
        HorizontalDivider()
        Text("$who on roll · ${listOf(st.dice[0]!!, st.dice[1]!!).sortedDescending().joinToString("")}", style = MaterialTheme.typography.titleSmall)
        CandidateList(
            board = st.board, player = st.onRoll, analysis = a, factor = factor, highlightIndex = st.playIndex, playedLabel = "decision",
            maxRows = 10, selectedIndex = st.selected.takeIf { it >= 0 }, detailed = true,
            moverColor = if (st.onRoll == Player.HUMAN) colors.human else colors.cpu,
            opponentColor = if (st.onRoll == Player.HUMAN) colors.cpu else colors.human,
            moverRim = if (st.onRoll == Player.HUMAN) colors.humanRim else colors.cpuRim,
            opponentRim = if (st.onRoll == Player.HUMAN) colors.cpuRim else colors.humanRim,
            onSelect = { i, _ -> vm.select(i) },
            onDeepen = { i, _ -> vm.deepen(i) },
        )
    }
    st.cubeEval?.let { e ->
        HorizontalDivider()
        val choice = st.cubeChoice
        val situation = vm.study()?.let { CubeSituation(it.board, it.ctx()) }
        if (st.isOffered) {
            Text(if (st.onRoll == Player.CPU) "Your opponent doubles: take or pass?" else "You double: does your opponent take or pass?", style = MaterialTheme.typography.titleSmall)
            CubeTable(
                e, DecisionKind.TAKE, factor, mine = choice?.takeIf { it.isResponse }?.kind, mineLabel = "decision",
                colors = boardColorsFor(st.settings), rollerHuman = st.onRoll == Player.HUMAN, situation = situation,
            )
            return
        }
        if (st.onRoll == Player.CPU) {
            Text("If your opponent doubles: take or pass?", style = MaterialTheme.typography.titleSmall)
            CubeTable(e, DecisionKind.TAKE, factor, colors = boardColorsFor(st.settings), rollerHuman = false, situation = situation)
            Text("Your opponent's cube decision", style = MaterialTheme.typography.titleSmall)
        } else {
            Text("Your cube decision", style = MaterialTheme.typography.titleSmall)
        }
        CubeTable(
            e, null, factor, mine = choice?.takeIf { !it.isResponse }?.kind, mineAnswer = choice?.answer, mineLabel = "decision",
            colors = boardColorsFor(st.settings), rollerHuman = st.onRoll == Player.HUMAN,
            // With the opponent on roll the two tables are the same position: one pair of buttons, on the first.
            situation = situation.takeIf { st.onRoll != Player.CPU },
        )
    }
}

@Composable
private fun Labelled(label: String, content: @Composable () -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(2.dp))
        content()
    }
}

@Composable
private fun DiePicker(value: Int?, onPick: (Int?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.size(44.dp)
                .background(if (value == null) MaterialTheme.colorScheme.surfaceContainerHigh else Color(0xFFF7F3EA), RoundedCornerShape(8.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                .clickable { open = true },
            contentAlignment = Alignment.Center,
        ) {
            Text(value?.toString() ?: "–", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                color = if (value == null) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF222222))
        }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            for (v in 1..6) DropdownMenuItem(text = { Text("$v") }, onClick = { open = false; onPick(v) })
            DropdownMenuItem(text = { Text("No die") }, onClick = { open = false; onPick(null) })
        }
    }
}

@Composable
private fun MatchPicker(length: Int, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text(if (length == 0) "Unlimited game" else "$length-point match") }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            DropdownMenuItem(text = { Text("Unlimited game") }, onClick = { open = false; onPick(0) })
            for (n in 1..25) DropdownMenuItem(text = { Text("$n-point match") }, onClick = { open = false; onPick(n) })
        }
    }
}

@Composable
private fun CubePicker(value: Int, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }) { Text(if (value == 1) "Cube 1" else "Cube $value") }
        DropdownMenu(open, onDismissRequest = { open = false }) {
            for (v in listOf(1, 2, 4, 8, 16, 32, 64)) DropdownMenuItem(text = { Text("$v") }, onClick = { open = false; onPick(v) })
        }
    }
}

@Composable
private fun ScoreStepper(label: String, value: Int, length: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { onChange(value - 1) }, enabled = value > 0) { Icon(Icons.Default.Remove, "Less") }
        Text("$value", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        IconButton(onClick = { onChange(value + 1) }, enabled = value < length - 1) { Icon(Icons.Default.Add, "More") }
        Text("(${length - value} away)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** What the Temperature map is about here: the position before its roll, and after the play entered or picked. */
private fun positionRequest(st: PositionState, mode: TempMode): TempRequest? {
    if (st.problem != null) return null
    val ctx = st.ctx()
    val rolled = if (st.hasDice) com.boldblot.backgammonplyground.core.Dice(st.dice[0]!!, st.dice[1]!!) else null
    val move = if (st.hasDice) st.play ?: st.checker?.candidates?.getOrNull(st.selected)?.move else null
    return TempRequest(
        beforeScene(st.board, ctx, rolled, names = false), move?.let { afterScene(st.board, ctx, it, names = false) }, "Before roll",
        "analyze position", startAfter = mode != TempMode.MAP || st.play != null, mode = mode,
    )
}
