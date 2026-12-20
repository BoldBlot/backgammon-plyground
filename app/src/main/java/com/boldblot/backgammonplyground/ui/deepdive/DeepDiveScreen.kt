package com.boldblot.backgammonplyground.ui.deepdive

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.luminance
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlinx.coroutines.launch
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boldblot.backgammonplyground.core.CubeEval
import com.boldblot.backgammonplyground.core.CubeState
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.DeepDive
import com.boldblot.backgammonplyground.core.DeepDive.CubeScope
import com.boldblot.backgammonplyground.core.DeepDive.Tracked
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.data.ErrorUnit
import com.boldblot.backgammonplyground.data.GridFill
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.board.BoardColors
import com.boldblot.backgammonplyground.ui.board.BoardView
import com.boldblot.backgammonplyground.ui.board.DiceView
import com.boldblot.backgammonplyground.ui.board.PointLabel
import com.boldblot.backgammonplyground.ui.board.arrowsFor
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.LocalErrorUnit
import com.boldblot.backgammonplyground.ui.components.eq
import com.boldblot.backgammonplyground.ui.components.err
import kotlin.math.ceil
import kotlin.math.roundToInt

private val BestFill = Color(0xFF1F7A4A)
private val SmallFill = Color(0xFFD9A925)
private val BigFill = Color(0xFFC0392B)
private val GreyFill = Color(0xFF5F5F5F)
private val ErrorRed = Color(0xFFD32F2F)

private fun fillOf(l: Loss?): Color = when {
    l !is Loss.Value -> GreyFill
    l.best -> BestFill
    l.v < com.boldblot.backgammonplyground.core.XgRules.ERROR_THRESHOLD -> SmallFill
    else -> BigFill
}

private fun inkOf(l: Loss?): Color = if (fillOf(l) == SmallFill) Color.Black else Color.White

/** Text and lines on [fill]: dark on the light colours (the warm yellow of Double, a light custom colour), else white. */
private fun inkOn(fill: Color): Color = if (fill.luminance() > 0.4f) Color(0xFF1A1A1A) else Color.White

/** The best play's equity on a grid square: "+.512", "-.034", "+1.250". */
private fun squareEq(v: Float): String = eq(v).replace("+0.", "+.").replace("-0.", "-.")

/** The loss as the pills show it: "best", "-0.041" (or "-41.0"), "[!]" where the decision cannot be made. */
private fun lossText(l: Loss?, unit: ErrorUnit): String = when (l) {
    null, Loss.Pending -> "…"
    Loss.Illegal -> "[!]"
    is Loss.Value -> if (l.best) "best" else err(-l.v, unit)
}

/** Shorter, for the board: "0", ".041" (or "41"). */
private fun boardText(l: Loss?, unit: ErrorUnit): String = when (l) {
    null, Loss.Pending -> "…"
    Loss.Illegal -> "[!]"
    is Loss.Value -> when {
        l.best -> "0"
        unit == ErrorUnit.MEQ -> (l.v * 1000).roundToInt().toString()
        else -> String.format(java.util.Locale.US, "%.3f", l.v).removePrefix("0")
    }
}

@Composable
fun DeepDiveScreen(vm: DeepDiveViewModel, onBack: () -> Unit, onSettings: () -> Unit = {}) {
    val st by vm.state.collectAsState()
    val settings by vm.app.settings.settings.collectAsState(initial = Settings())
    val colors = boardColorsFor(settings)
    val snackbar = remember { SnackbarHostState() }
    var saving by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var leaveAfterSave by remember { mutableStateOf(false) }
    // Hoisted above the orientation branch so menus and dialogs stay open across rotation.
    var topMenu by remember { mutableStateOf(false) }
    var legendOpen by remember { mutableStateOf<Int?>(null) }
    var analysisOpen by remember { mutableStateOf(false) }
    var versionSaving by remember { mutableStateOf<Int?>(null) }
    var versionSharing by remember { mutableStateOf<Int?>(null) }
    // The chart and the grid draw through these, for Share.
    val chartCapture = com.boldblot.backgammonplyground.ui.review.rememberBoardCapture()
    val boardCapture = com.boldblot.backgammonplyground.ui.review.rememberBoardCapture()
    val gridCapture = com.boldblot.backgammonplyground.ui.review.rememberBoardCapture()
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val unit0 = LocalErrorUnit.current
    fun share(c: com.boldblot.backgammonplyground.ui.review.BoardCapture, what: String, copy: Boolean = false) {
        scope.launch {
            com.boldblot.backgammonplyground.ui.review.PositionShare.runShare(context, "deep-dive-$what") {
                val title = "Deep dive: ${st.focusText} · " + st.dims.joinToString(" × ") { it.mode.label.lowercase() } +
                    " · " + com.boldblot.backgammonplyground.core.DeepDive.scoreLabel(st.base)
                com.boldblot.backgammonplyground.AppLog.i("Deep dive: ${if (copy) "copy" else "share"} $what")
                // One picture: the version shown (board, dice, arrows) with its plays, the followed plays in their colours,
                // then the chart or the grid.
                val v = st.versions.getOrNull(st.selected)
                val a = st.results.getOrNull(st.selected)?.analysis
                val lines = if (v != null && a != null) com.boldblot.backgammonplyground.ui.review.PositionShare.analysisLines(
                    v.position.board, Player.HUMAN, a.checker, a.cube, response = v.position.doubled, beavers = v.position.beavers,
                    playedIndex = null, playedKind = null, factor = com.boldblot.backgammonplyground.core.XgRules.errorFactor(v.position.setup.matchLength),
                ) else emptyList()
                val top = com.boldblot.backgammonplyground.ui.review.PositionShare.withAnalysis(
                    boardCapture.image().asAndroidBitmap(), title + (v?.let { " · ${it.label}" } ?: ""), lines, null, unit0, analysisLabel = a?.shownLabel?.ifBlank { null },
                )
                val legend = st.tracked.withIndex().mapNotNull { (k, t) -> t?.let { st.colorOf(k).toArgb() to st.text(it) } }
                val picture = stackShare(top, legend, c.image().asAndroidBitmap())
                if (copy) com.boldblot.backgammonplyground.ui.review.PositionShare.copyImage(context, picture, "deep-dive-$what")
                else com.boldblot.backgammonplyground.ui.review.PositionShare.image(context, picture, "deep-dive-$what")
            }
        }
    }
    LaunchedEffect(st.message) {
        val m = st.message ?: return@LaunchedEffect
        snackbar.showSnackbar(m, withDismissAction = true)
        vm.dismissMessage()
    }
    // Back from a run (going or done) returns to the setup with its changes and plays; back from the setup leaves.
    val back = {
        when {
            !st.hasResults -> { vm.stop(); onBack() }
            st.saved || st.results.none { it?.analysis != null } -> vm.reset()
            else -> leaving = true
        }
    }
    BackHandler(onBack = back)
    if (saving) SaveDialog(st, onDismiss = { saving = false; leaveAfterSave = false }) { name, which ->
        vm.save(name, which) { saving = false; if (leaveAfterSave) vm.reset() }
    }
    if (leaving) {
        AlertDialog(
            onDismissRequest = { leaving = false },
            title = { Text("Back to the setup: keep the results?") },
            text = { Text("The changes and plays stay set up. The results are not kept unless you save them to a set in the Match Library.") },
            confirmButton = { TextButton(onClick = { leaving = false; leaveAfterSave = true; saving = true }) { Text("Save to a set…") } },
            dismissButton = { TextButton(onClick = { leaving = false; vm.reset() }) { Text("Discard") } },
        )
    }
    if (analysisOpen) {
        val engine = st.engine
        val checker = st.checkerDepth
        val cube = st.cubeDepth
        if (engine != null && checker != null && cube != null) {
            var e by remember { mutableStateOf(engine) }
            var c by remember { mutableStateOf(checker) }
            var k by remember { mutableStateOf(cube) }
            AlertDialog(
                onDismissRequest = { analysisOpen = false },
                title = { Text("Analysis") },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        com.boldblot.backgammonplyground.ui.components.AnalysisLevelPicker(
                            engine = e, onEngine = { e = it }, checker = c, cube = k, onChange = { a, b -> c = a; k = b },
                            match = st.base.setup.matchLength > 0,
                        )
                        if (st.hasResults) Text(
                            "The ${st.versions.size} versions are analyzed again.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                confirmButton = { TextButton(onClick = { analysisOpen = false; vm.setAnalysis(e, c, k) }) { Text(if (st.hasResults) "Analyze again" else "OK") } },
                dismissButton = { TextButton(onClick = { analysisOpen = false }) { Text("Cancel") } },
            )
        }
    }
    versionSaving?.let { i ->
        st.versions.getOrNull(i)?.let { v ->
            com.boldblot.backgammonplyground.ui.positions.SaveToPositionsDialog(
                vm.app, v.position, "Deep dive", null, null,
                // A comparison of the followed plays only is not a full analysis: the saved position is analyzed afresh.
                analysis = st.results.getOrNull(i)?.analysis?.takeIf { !it.label.contains("followed plays only") },
            ) { versionSaving = null }
        }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalDiveCapture provides boardCapture,
        LocalDivePlayerName provides settings.playerName.ifBlank { "Player" },
    ) {
    Box(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val top: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                    Text("Deep dive", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (st.hasResults && !st.running) TextButton(onClick = { saving = true }) { Text("Save to set") }
                    Box {
                        IconButton(onClick = { topMenu = true }) { Icon(Icons.Default.MoreVert, "More") }
                        DropdownMenu(topMenu, onDismissRequest = { topMenu = false }) {
                            if (st.hasResults) com.boldblot.backgammonplyground.ui.review.ShareItem(
                                if (st.secondary != null) "Share the chart (one slice)…" else "Share the chart…",
                                onShare = { topMenu = false; share(chartCapture, "chart") }, onCopy = { topMenu = false; share(chartCapture, "chart", copy = true) },
                                leading = { Icon(Icons.Default.Share, null) },
                            )
                            if (st.hasResults && st.secondary != null) com.boldblot.backgammonplyground.ui.review.ShareItem(
                                "Share the grid…",
                                onShare = { topMenu = false; share(gridCapture, "grid") }, onCopy = { topMenu = false; share(gridCapture, "grid", copy = true) },
                                leading = { Icon(Icons.Default.Share, null) },
                            )
                            DropdownMenuItem(
                                text = { Text("Edit position") }, leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = { topMenu = false; vm.editPosition() },
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") }, leadingIcon = { Icon(Icons.Default.Settings, null) },
                                onClick = { topMenu = false; onSettings() },
                            )
                        }
                    }
                }
            }
            val shownPos = st.versions.getOrNull(st.selected)?.position ?: st.base
            val diveTopStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
                name = "Opponent",
                score = shownPos.setup.score.getOrElse(Player.CPU) { 0 },
                oppScore = shownPos.setup.score.getOrElse(Player.HUMAN) { 0 },
                matchLength = shownPos.setup.matchLength,
                scoreAway = settings.scoreAway,
                crawford = shownPos.setup.crawford,
                checker = colors.cpu,
                rim = colors.cpuRim,
                onRoll = false,
                detail = if (shownPos.setup.matchLength == 0) "Unlimited" else "${shownPos.setup.matchLength}-point match",
            )
            val diveBottomStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
                name = settings.playerName.ifBlank { "Player" },
                score = shownPos.setup.score.getOrElse(Player.HUMAN) { 0 },
                oppScore = shownPos.setup.score.getOrElse(Player.CPU) { 0 },
                matchLength = shownPos.setup.matchLength,
                scoreAway = settings.scoreAway,
                crawford = shownPos.setup.crawford,
                checker = colors.human,
                rim = colors.humanRim,
                onRoll = true,
                detail = "Deep dive",
            )
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize().padding(6.dp)) {
                    // The side panel holds everything but the play pickers, which stay under the board.
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        top()
                        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            LegendExtras(st, vm, Modifier.padding(bottom = 4.dp))
                            Panel(
                                st, vm, chartCapture, gridCapture,
                                onChangeAnalysis = { analysisOpen = true },
                                onSaveVersion = { versionSaving = it },
                                sharingVersion = versionSharing,
                                onShareVersion = { versionSharing = it },
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                        top = diveTopStrip, bottom = diveBottomStrip,
                        modifier = Modifier.weight(1.2f).fillMaxHeight(),
                        capture = boardCapture, showStrips = true,
                        extraHeight = 44.dp,
                        bottomExtra = { Legend(st, vm, legendOpen, { legendOpen = it }, Modifier.padding(top = 6.dp), singleRow = true) },
                    ) { m -> DiveBoard(st, vm, colors, settings.mirrorBoard, m) }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                    top()
                    com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                        top = diveTopStrip, bottom = diveBottomStrip,
                        modifier = Modifier.fillMaxWidth(),
                        capture = boardCapture, showStrips = true,
                    ) { m -> DiveBoard(st, vm, colors, settings.mirrorBoard, m) }
                    // Everything under the board scrolls together.
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        Legend(st, vm, legendOpen, { legendOpen = it }, Modifier.padding(vertical = 4.dp), singleRow = false)
                        LegendExtras(st, vm)
                        Panel(
                            st, vm, chartCapture, gridCapture,
                            onChangeAnalysis = { analysisOpen = true },
                            onSaveVersion = { versionSaving = it },
                            sharingVersion = versionSharing,
                            onShareVersion = { versionSharing = it },
                        )
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
    }
    }
}

/** The board's picture (the version shown), for a version's Share. */
private val LocalDiveCapture = androidx.compose.runtime.staticCompositionLocalOf<com.boldblot.backgammonplyground.ui.review.BoardCapture?> { null }
private val LocalDivePlayerName = androidx.compose.runtime.staticCompositionLocalOf { "Player" }

/** The colour slots: the decisions followed. A tap opens the plays (or cube actions) to pick from. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Legend(
    st: DeepDiveState, vm: DeepDiveViewModel, openSlot: Int?, onOpenSlot: (Int?) -> Unit,
    modifier: Modifier = Modifier, singleRow: Boolean = false,
) {
    val unit = LocalErrorUnit.current
    val slots = (0 until DeepDive.MAX_TRACKED).filter { k -> k == 0 || st.tracked[k] != null || st.tracked[k - 1] != null }
        .take(maxOf(1, st.options.size))
    val content: @Composable () -> Unit = {
        for (k in slots) {
            val t = st.tracked[k]
            Box {
                Row(
                    Modifier.border(2.dp, st.colorOf(k), RoundedCornerShape(10.dp)).clickable { onOpenSlot(k) }.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.size(12.dp).background(st.colorOf(k), CircleShape))
                    Text(
                        t?.let { st.text(it) } ?: "+ Add",
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = if (t is Tracked.Play) FontFamily.Monospace else FontFamily.Default),
                        maxLines = 1,
                    )
                    if (t != null && st.hasResults) {
                        val l = st.losses.getOrNull(st.selected)?.getOrNull(k)
                        Text(lossText(l, unit), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (t != null) st.baseLoss(t)?.let { x ->
                        // Before the run: its loss by the position's last analysis.
                        Text(lossText(Loss.Value(x), unit), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                DropdownMenu(openSlot == k, onDismissRequest = { if (openSlot == k) onOpenSlot(null) }) {
                    for (o in st.options) DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(st.text(o), fontFamily = if (o is Tracked.Play) FontFamily.Monospace else FontFamily.Default, modifier = Modifier.weight(1f, fill = false))
                                // The last analysis's verdict on each choice.
                                st.baseLoss(o)?.let { x ->
                                    Text("  " + lossText(Loss.Value(x), unit), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        },
                        onClick = { onOpenSlot(null); vm.setTracked(k, o) },
                    )
                    if (k > 0 && t != null) DropdownMenuItem(text = { Text("Remove") }, onClick = { onOpenSlot(null); vm.setTracked(k, null) })
                }
            }
        }
    }
    if (singleRow) {
        Row(
            modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) { content() }
    } else {
        FlowRow(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) { content() }
    }
}

/** Show all / Show best and Best elsewhere: under the legend in portrait, at the top of the side panel in landscape. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LegendExtras(st: DeepDiveState, vm: DeepDiveViewModel, modifier: Modifier = Modifier) {
    // Every followed play's arrows on the board, or only the best play of the version shown.
    if (st.hasResults && st.base.isChecker) Row(modifier.padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = !st.bestOnly, onClick = { vm.setBestOnly(false) }, label = { Text("Show all") })
        FilterChip(selected = st.bestOnly, onClick = { vm.setBestOnly(true) }, label = { Text("Show best") })
    }
    // Best plays of the versions that no slot follows: a tap follows one (in the next free slot).
    // Shown once every version has a value: after the initial pass too, while the full pass runs.
    val missing = if (st.hasResults && (!st.running || st.results.size == st.versions.size && st.results.all { it?.analysis != null })) st.missingBest() else emptyList()
    val free = st.tracked.indexOfFirst { it == null }
    if (missing.isNotEmpty()) FlowRow(modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Best elsewhere:", style = MaterialTheme.typography.labelMedium, modifier = Modifier.align(Alignment.CenterVertically))
        for ((m, n) in missing.take(4)) androidx.compose.material3.AssistChip(
            enabled = free >= 0,
            onClick = { if (free >= 0) vm.setTracked(free, Tracked.Play(m)) },
            label = { Text("${st.playText(m)} ($n)", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelMedium) },
        )
    }
}

@Composable
private fun DiveBoard(st: DeepDiveState, vm: DeepDiveViewModel, colors: BoardColors, mirrored: Boolean, modifier: Modifier) {
    val unit = LocalErrorUnit.current
    val v = st.versions.getOrNull(st.selected)
    val p = v?.position ?: st.base
    val s = p.setup
    val crawford = s.matchLength > 0 && s.crawford
    val setup = !st.hasResults
    val editDim = st.dims.getOrNull(st.editDim)
    val slot = if (setup && editDim?.checkers == true) editDim.slots.getOrNull(st.editing) else null
    fun human(player: Int, i: Int) = if (player == Player.HUMAN) i else 23 - i
    // Spots of the versions: the checker changes' slots in order; the primary change's start at [offset].
    val checkerDims = st.dims.withIndex().filter { it.value.checkers }
    val offset = checkerDims.takeWhile { it.index != st.primary }.sumOf { it.value.slots.size }
    val primaryDim = st.dims.getOrNull(st.primary)
    val labels: Map<Int, PointLabel> = when {
        setup || checkerDims.isEmpty() -> emptyMap()
        primaryDim?.checkers == true && primaryDim.slots.size == 1 -> st.row.mapNotNull { i ->
            if (i == null) return@mapNotNull null
            val spot = st.versions[i].spots.getOrNull(offset) ?: return@mapNotNull null
            val l = st.losses.getOrNull(i)?.getOrNull(st.focusSlot)
            spot to PointLabel(boardText(l, unit), fillOf(l), inkOf(l), ring = i == st.selected)
        }.toMap()
        // Otherwise each slot's letter where its checkers stand (letters sharing a point together).
        else -> v?.spots?.withIndex()?.groupBy({ it.value }, { "ABCDEFGH"[it.index] })
            ?.mapValues { (_, letters) -> PointLabel(letters.joinToString(""), Color(0xFFF1EFE9), Color.Black, ring = true) }.orEmpty()
    }
    // The followed plays as arrows in their colours, where they can be played.
    val bestMove = if (st.bestOnly && v != null) st.results.getOrNull(st.selected)?.analysis?.checker?.candidates?.firstOrNull()?.move else null
    val arrows = if (bestMove != null) {
        // Best only: the version's best play, in the colour of the slot that follows it (white when none does).
        val target = runCatching { p.board.applyMove(Player.HUMAN, bestMove) }.getOrNull()
        val k = st.tracked.indexOfFirst { t -> t is Tracked.Play && runCatching { p.board.applyMove(Player.HUMAN, t.move) }.getOrNull() == target }
        arrowsFor(Player.HUMAN, bestMove, if (k >= 0) st.colorOf(k) else Color.White)
    } else st.tracked.withIndex().flatMap { (k, t) ->
        if (t is Tracked.Play && DeepDive.isLegal(p, t)) arrowsFor(Player.HUMAN, t.move, st.colorOf(k)) else emptyList()
    }
    BoardView(
        board = p.board, modifier = modifier, colors = colors, mirrored = mirrored,
        dice = p.dice?.let { listOf(DiceView(Player.HUMAN, it.highFirst)) } ?: emptyList(),
        cube = if (crawford) CubeState() else s.cube, cubeOffered = p.doubled, crawford = crawford,
        pips = listOf(p.board.pipCount(Player.HUMAN), p.board.pipCount(Player.CPU)),
        arrows = if (slot != null) emptyList() else arrows,
        movable = slot?.let { setOf(human(it.player, it.from)) } ?: emptySet(),
        selected = slot?.let { human(it.player, it.from) },
        selectedCount = slot?.count ?: 1,
        destinations = slot?.let { sl -> sl.targets.filter { it != sl.from }.map { human(sl.player, it) }.toSet() } ?: emptySet(),
        dragPlayer = slot?.player ?: Player.HUMAN,
        onTap = if (setup && editDim?.checkers == true) vm::tapPoint else null,
        pointLabels = labels,
    )
}

@Composable
private fun Panel(
    st: DeepDiveState, vm: DeepDiveViewModel,
    chartCapture: com.boldblot.backgammonplyground.ui.review.BoardCapture,
    gridCapture: com.boldblot.backgammonplyground.ui.review.BoardCapture,
    onChangeAnalysis: () -> Unit,
    onSaveVersion: (Int) -> Unit,
    sharingVersion: Int?,
    onShareVersion: (Int?) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AnalysisLine(st, onChangeAnalysis)
        if (!st.hasResults) Setup(st, vm) else Results(st, vm, chartCapture, gridCapture, onSaveVersion, sharingVersion, onShareVersion)
    }
}

/** The analysis every version gets, and Change (after a run: every version analyzed again, asked first). */
@Composable
private fun AnalysisLine(st: DeepDiveState, onChange: () -> Unit) {
    val engine = st.engine ?: return
    val checker = st.checkerDepth ?: return
    val cube = st.cubeDepth ?: return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Analysis: ${engine.label} · checker ${checker.label()} · cube ${cube.label(cube = true)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onChange) { Text("Change") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Setup(st: DeepDiveState, vm: DeepDiveViewModel) {
    Text(
        "The decisions followed are under the board: tap a colour to pick another, + Add to follow more.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    // The two changes on tabs: one at a time, and the board's taps edit the one open.
    val two = st.dims.size == 2
    val d = if (two) st.editDim.coerceIn(0, 1) else 0
    val dim = st.dims[d]
    androidx.compose.material3.SecondaryTabRow(selectedTabIndex = d) {
        st.dims.forEachIndexed { i, x ->
            androidx.compose.material3.Tab(selected = d == i, onClick = { vm.selectDim(i) }, text = { Text("Change ${i + 1}: ${x.mode.label}", maxLines = 1) })
        }
        if (!two) androidx.compose.material3.Tab(selected = false, onClick = vm::addDim, text = { Text("+ Change 2", maxLines = 1) })
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (m in DiveMode.offered) FilterChip(selected = dim.mode == m || (m == DiveMode.CHECKERS && dim.checkers), onClick = { vm.setMode(d, m) }, label = { Text(m.label) })
        // One tap: your score along one change, the opponent's along the other.
        if (d == 0 && st.base.setup.matchLength > 0) androidx.compose.material3.AssistChip(onClick = vm::bothScores, label = { Text("Your score × opponent's") })
        if (two && d == 1) androidx.compose.material3.AssistChip(
            onClick = vm::removeDim, label = { Text("Remove") },
            leadingIcon = { Icon(Icons.Default.Delete, null, Modifier.size(androidx.compose.material3.AssistChipDefaults.IconSize)) },
        )
    }
    when (dim.mode) {
        DiveMode.CHECKER, DiveMode.CHECKERS -> SlotsEditor(st, vm, d)
        DiveMode.SCORE -> {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = dim.scorePlayer == Player.CPU, onClick = { vm.setScorePlayer(d, Player.CPU) }, label = { Text("Opponent's score") })
                FilterChip(selected = dim.scorePlayer == Player.HUMAN, onClick = { vm.setScorePlayer(d, Player.HUMAN) }, label = { Text("Your score") })
            }
            ScoreRange(st, vm, d)
        }
        DiveMode.CUBE -> Text(
            "The cube centred, then owned at 2, 4 and 8 by " + when {
                st.base.doubled -> "the doubler."
                st.base.dice == null -> "you."
                else -> "you and by your opponent."
            },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // Compare only the followed plays (moved here from Settings → Deep dive; the setting is the same).
    if (st.base.isChecker) {
        val s by vm.app.settings.settings.collectAsState(initial = com.boldblot.backgammonplyground.data.Settings())
        val scope = rememberCoroutineScope()
        fun update(f: (com.boldblot.backgammonplyground.data.Settings) -> com.boldblot.backgammonplyground.data.Settings) { scope.launch { vm.app.settings.update(f) } }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Text("Compare only the followed plays", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            androidx.compose.material3.Switch(checked = s.deepDiveCompare, onCheckedChange = { v -> update { it.copy(deepDiveCompare = v) } })
        }
        if (s.deepDiveCompare) {
            Text("Deepest level: ${s.deepDiveCompareMax}-ply", style = MaterialTheme.typography.bodySmall)
            androidx.compose.material3.Slider(value = s.deepDiveCompareMax.toFloat(), valueRange = 1f..4f, steps = 2, onValueChange = { v -> update { it.copy(deepDiveCompareMax = Math.round(v).coerceIn(1, 4)) } })
            Text("Not deepened once it loses ${"%.3f".format(java.util.Locale.US, s.deepDiveCompareCut)}", style = MaterialTheme.typography.bodySmall)
            androidx.compose.material3.Slider(value = s.deepDiveCompareCut, valueRange = 0.01f..0.3f, steps = 28, onValueChange = { v -> update { it.copy(deepDiveCompareCut = (Math.round(v * 100) / 100f).coerceIn(0.01f, 0.3f)) } })
            Text(
                "No other plays are searched: the followed plays go one ply deeper at a time up to the deepest level; a play that " +
                    "loses more than this stops there. Much faster; the best play overall may be one you do not follow.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val problem = st.problem
    val tapHint = st.dims.any { it.checkers && it.slots.isEmpty() }
    if (problem != null && !tapHint) Text(problem, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    val n = st.planned
    if (n > DeepDive.MAX_VERSIONS) Text("Only the first ${DeepDive.MAX_VERSIONS} are analyzed.", style = MaterialTheme.typography.bodySmall)
    Button(onClick = vm::start, enabled = problem == null && n >= 2, modifier = Modifier.fillMaxWidth()) {
        Text(if (problem == null && n >= 2) "Analyze ${minOf(n, DeepDive.MAX_VERSIONS)} versions" else "Analyze")
    }
}

/** The score's range: from n-away down to m-away (1-away: Crawford and post-Crawford), and a money game. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScoreRange(st: DeepDiveState, vm: DeepDiveViewModel, d: Int) {
    val dim = st.dims[d]
    val len = st.base.setup.matchLength
    if (len == 0) return
    // Any score up to MAX_AWAY-away, whatever the match length (a longer match is made where needed).
    val n = DeepDive.MAX_AWAY
    val from = if (dim.from <= 0) len else dim.from.coerceIn(1, n)
    val to = dim.to.coerceIn(1, from)
    val twoScores = st.dims.count { it.mode == DiveMode.SCORE } == 2
    FlowRow(verticalArrangement = Arrangement.Center, itemVerticalAlignment = Alignment.CenterVertically) {
        Text("From", style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { vm.setScoreRange(d, from - 1, to, dim.money) }, enabled = from > to) { Icon(Icons.Default.Remove, "Fewer") }
        Text("$from-away", style = MaterialTheme.typography.titleSmall)
        IconButton(onClick = { vm.setScoreRange(d, from + 1, to, dim.money) }, enabled = from < n) { Icon(Icons.Default.Add, "More") }
        Spacer(Modifier.width(8.dp))
        Text("to", style = MaterialTheme.typography.bodyMedium)
        IconButton(onClick = { vm.setScoreRange(d, from, to - 1, dim.money) }, enabled = to > 1) { Icon(Icons.Default.Remove, "Fewer") }
        Text("$to-away", style = MaterialTheme.typography.titleSmall)
        IconButton(onClick = { vm.setScoreRange(d, from, to + 1, dim.money) }, enabled = to < from) { Icon(Icons.Default.Add, "More") }
    }
    // A cube decision has no Crawford game, and the doubler's cube is dead at 1-away.
    val crawfordSteps = DeepDive.hasCrawfordSteps(st.base)
    val dead = DeepDive.deadAtOne(st.base, dim.scorePlayer)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = dim.pre, onClick = { vm.setScoreKinds(d, !dim.pre, dim.crawford, dim.post) }, label = { Text("Pre-Crawford") })
        FilterChip(selected = dim.crawford && crawfordSteps && !dead, enabled = to == 1 && crawfordSteps && !dead, onClick = { vm.setScoreKinds(d, dim.pre, !dim.crawford, dim.post) }, label = { Text("Crawford game") })
        FilterChip(selected = dim.post && !dead, enabled = to == 1 && !dead, onClick = { vm.setScoreKinds(d, dim.pre, dim.crawford, !dim.post) }, label = { Text("Post-Crawford") })
    }
    if (!crawfordSteps) Text(
        if (dead) "A cube decision: the doubler has no cube at 1-away, so this score stops at 2-away."
        else "A cube decision: no Crawford game, which is played without the cube.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (!twoScores) Row(verticalAlignment = Alignment.CenterVertically) {
        Text("And an unlimited game", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        androidx.compose.material3.Switch(checked = dim.money, onCheckedChange = { vm.setScoreRange(d, from, to, it) })
    }
    Text(
        "Pre-Crawford: 2-away and more. The Crawford game and post-Crawford: 1-away (the range must reach it). " +
            "The other score stays as it is" + (if (twoScores) ", except where both change; both 1-away is always post-Crawford." else "."),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotsEditor(st: DeepDiveState, vm: DeepDiveViewModel, d: Int) {
    val dim = st.dims[d]
    val several = dim.slots.size > 1
    val editingHere = st.editDim == d
    dim.slots.forEachIndexed { i, s ->
        val who = if (s.player == Player.HUMAN) "Your" else "Opponent's"
        val what = if (s.count == 1) "$who checker" else "$who ${s.count} checkers"
        val points = s.targets.sortedDescending().joinToString(", ") { DeepDive.shown(s.player, it).toString() }
        Row(
            Modifier.fillMaxWidth()
                .background(if (editingHere && i == st.editing) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(10.dp))
                .clickable { vm.editSlotAt(d, i) }.padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                (if (several) "${"ABCDEF"[i]}  " else "") + "$what on ${DeepDive.shown(s.player, s.from)} → $points",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            )
            // How many checkers move together (a stack).
            IconButton(onClick = { vm.setCount(d, i, s.count - 1) }, enabled = s.count > 1) { Icon(Icons.Default.Remove, "Fewer checkers") }
            Text("${s.count}", style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { vm.setCount(d, i, s.count + 1) }, enabled = s.count < st.board.count(s.player, s.from)) { Icon(Icons.Default.Add, "More checkers") }
            IconButton(onClick = { vm.removeSlot(d, i) }) { Icon(Icons.Default.Close, "Remove") }
        }
    }
    val current = if (editingHere) dim.slots.getOrNull(st.editing) else null
    when {
        dim.slots.isEmpty() || (editingHere && st.editing == dim.slots.size) -> Text(
            "Tap a checker on the board: yours or your opponent's. Tap the stack again to move more of its checkers together " +
                "(each tap one more; after all of them, back to one).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.clickable { vm.addSlot(d) },
        )
        current != null -> {
            Text(
                "Tap the points the checkers may stand on. A tap on the stack moves one more checker with it (with all of them, back " +
                    "to one); − and + do the same.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = vm::allOpenPoints) { Text("All open points") }
                TextButton(onClick = vm::clearPoints) { Text("Clear") }
                if (dim.slots.size < 3) TextButton(onClick = { vm.addSlot(d) }) { Text("Add other checkers") }
            }
        }
        else -> TextButton(onClick = { vm.editSlotAt(d, maxOf(0, dim.slots.lastIndex)) }) { Text("Edit on the board") }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Results(
    st: DeepDiveState, vm: DeepDiveViewModel,
    chartCapture: com.boldblot.backgammonplyground.ui.review.BoardCapture,
    gridCapture: com.boldblot.backgammonplyground.ui.review.BoardCapture,
    onSaveVersion: (Int) -> Unit,
    sharingVersion: Int?,
    onShareVersion: (Int?) -> Unit,
) {
    val unit = LocalErrorUnit.current
    val n = st.versions.size
    Row(verticalAlignment = Alignment.CenterVertically) {
        val legal = st.losses.count { it.getOrNull(0) != Loss.Illegal }
        val best = st.versions.indices.count { st.focusBest(it) }
        Text(
            if (st.running) (st.passLabel?.let { "Initial pass ($it)" } ?: "Analyzing") + ": ${minOf(st.passDone + 1, st.passDone + st.passLeft)} of ${st.passDone + st.passLeft}"
            else "${st.focusText} is best in $best of $legal versions" + if (legal < n) " (not legal in ${n - legal})" else "",
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
        )
        if (st.running) TextButton(onClick = vm::stop) { Text("Stop") } else TextButton(onClick = vm::reset) { Text("Change") }
    }
    val sec = st.secondary
    if (sec != null) {
        // Two changes: which one runs along the chart, and the value of the other it shows.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Along the chart: ${st.dims[st.primary].mode.label.lowercase()}",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
            )
            TextButton(onClick = vm::swapAxes) { Icon(Icons.Default.SwapHoriz, null, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Swap") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            st.axes[sec].forEachIndexed { j, label ->
                FilterChip(selected = st.slice == j, onClick = { vm.selectSlice(j) }, label = { Text(label, style = MaterialTheme.typography.labelSmall) })
            }
        }
    }
    ViewChips(st, vm)
    if (st.ranked) RankedBars(st, vm, unit, onSaveVersion, sharingVersion, onShareVersion) else LossChart(st, vm::select, unit)
    if (sec != null) {
        GridOptions(st, vm)
        BestGrid(st, vm::select)
    }
    // Hidden copies in the colours of shared pictures (Display, "Shared pictures"), recorded for Share and never drawn:
    // zero height and clipped, so they take no room and no taps. Square corners: no rounded shape around them.
    androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(0.dp).clipToBounds()) {
        com.boldblot.backgammonplyground.ui.theme.ShareTheme(com.boldblot.backgammonplyground.ui.components.LocalShareDark.current) {
            val bg = MaterialTheme.colorScheme.surface
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)) {
                    Column(Modifier.then(chartCapture.recordOnly).background(bg)) {
                        if (st.ranked) RankedBars(st, vm, unit, onSaveVersion, sharingVersion, onShareVersion) else LossChart(st, vm::select, unit)
                    }
                    if (sec != null) Column(Modifier.then(gridCapture.recordOnly).background(bg)) { BestGrid(st, vm::select) }
                }
            }
        }
    }
    if (!st.ranked) {
        HorizontalDivider()
        for (i in st.row.filterNotNull()) {
            val ver = st.versions[i]
            Row(
                Modifier.fillMaxWidth()
                    .background(if (i == st.selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable { vm.tapRow(i) }.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(ver.label + if (ver.isBase) " (as it is)" else "", style = MaterialTheme.typography.bodySmall)
                    Text(st.bestText(i) + (st.cubeLeadOf(i)?.let { " · ${leadText(it, unit)} to the next" } ?: ""), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TrackedPills(st, i, unit)
            }
            if (i == st.selected && st.detailsOpen) VersionDetails(st, vm, i, unit, onSave = { onSaveVersion(i) }, sharing = sharingVersion == i, onSharing = { onShareVersion(if (it) i else if (sharingVersion == i) null else sharingVersion) })
        }
    }
}

/** A cube verdict's distance to the next ([DeepDive.cubeLead]): ".034", or "34" in mEq. */
private fun leadText(v: Float, unit: ErrorUnit): String = when (unit) {
    ErrorUnit.MEQ -> (v * 1000).roundToInt().toString()
    else -> String.format(java.util.Locale.US, "%.3f", v).removePrefix("0")
}

private fun pctText(v: Double) = String.format(java.util.Locale.US, "%.1f%%", v * 100)

/**
 * Under the version tapped: the best decision and each followed one with its equity, loss and match winning chances
 * (match play), the cube actions for a cube decision, and Open in analysis.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VersionDetails(st: DeepDiveState, vm: DeepDiveViewModel, i: Int, unit: ErrorUnit, onSave: () -> Unit, sharing: Boolean, onSharing: (Boolean) -> Unit) {
    val v = st.versions[i]
    val mono = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val match = v.position.setup.matchLength > 0
            @Composable
            fun line(dot: Color?, text: String, equity: Float?, loss: Loss?, k: Int = -1) {
                // A followed play searched less deeply than the best: its depth, and Deepen (or a long press on the line).
                val shallow = if (k >= 0 && !st.running) vm.shallowDepth(i, k) else null
                Row(
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = if (k >= 0) Modifier.combinedClickable(onClick = {}, onLongClick = { vm.deepen(i, k) }) else Modifier,
                ) {
                    if (dot != null) Box(Modifier.size(8.dp).background(dot, CircleShape)) else Spacer(Modifier.width(8.dp))
                    Text(text, style = mono, modifier = Modifier.weight(1f), maxLines = 1)
                    if (shallow != null) {
                        Text(com.boldblot.backgammonplyground.core.Depth.of(shallow).label(), style = mono, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
                        TextButton(onClick = { vm.deepen(i, k) }, contentPadding = PaddingValues(horizontal = 6.dp), modifier = Modifier.height(28.dp)) { Text("Deepen") }
                    }
                    if (equity != null) Text(eq(equity), style = mono)
                    if (match && equity != null) DeepDive.mwc(v.position, equity)?.let { Text("MWC ${pctText(it)}", style = mono) }
                    if (loss != null) Surface(shape = RoundedCornerShape(50), color = fillOf(loss)) {
                        Text(lossText(loss, unit), color = inkOf(loss), style = mono, modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp))
                    }
                }
            }
            /** Win / gammon / backgammon for each side under a play's line (checker play). */
            @Composable
            fun chances(probs: List<Float>?) {
                if (probs == null || probs.size < 5) return
                val w = probs[0]; val wg = probs[1]; val wb = probs[2]; val lg = probs[3]; val lb = probs[4]
                Text(
                    "      You ${pctText(w.toDouble())} / ${pctText(wg.toDouble())} / ${pctText(wb.toDouble())} · Opp ${pctText((1 - w).toDouble())} / ${pctText(lg.toDouble())} / ${pctText(lb.toDouble())}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                )
            }
            val best = st.bestText(i)
            val checkerA = st.results.getOrNull(i)?.analysis?.checker
            fun probsOf(m: com.boldblot.backgammonplyground.core.Move?): List<Float>? {
                val c = checkerA ?: return null
                val target = m?.let { runCatching { v.position.board.applyMove(Player.HUMAN, it) }.getOrNull() } ?: return c.candidates.firstOrNull()?.probs
                return c.candidates.firstOrNull { runCatching { v.position.board.applyMove(Player.HUMAN, it.move) }.getOrNull() == target }?.probs
            }
            if (st.fullCube) VerdictPills(st, i)
            if (best.isEmpty()) Text("Not analyzed yet", style = MaterialTheme.typography.bodySmall)
            else { line(null, "Best: $best", st.equityOf(i, -1), null); chances(probsOf(null)) }
            st.tracked.forEachIndexed { k, t ->
                if (t != null) {
                    // The full cube view says it with the two verdicts above: no losses on the lines.
                    line(st.colorOf(k), st.text(t), st.equityOf(i, k), st.losses.getOrNull(i)?.getOrNull(k)?.takeUnless { st.fullCube }, k)
                    if (t is Tracked.Play) chances(probsOf(t.move))
                }
            }
            st.results.getOrNull(i)?.analysis?.cube?.let { CubeRows(st, it, v, i, unit) }
            // The board shows this version (it is the one selected): its picture for Share.
            val capture = LocalDiveCapture.current
            // Save as the review's chip, Share as its icon.
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.AssistChip(
                    onClick = onSave, label = { Text("Save") },
                    leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, Modifier.size(androidx.compose.material3.AssistChipDefaults.IconSize)) },
                )
                Box {
                    IconButton(onClick = { onSharing(true) }) { Icon(Icons.Default.Share, "Share") }
                    DropdownMenu(sharing, onDismissRequest = { onSharing(false) }) {
                        if (capture != null) com.boldblot.backgammonplyground.ui.review.SharePositionItems(v.position, st.results.getOrNull(i)?.analysis, null, null, capture) { onSharing(false) }
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { vm.reanalyzeVersion(i) }, enabled = !st.running) { Text("Analyze again") }
                TextButton(onClick = { vm.openInAnalysis(i) }) { Text("Open in analysis") }
            }
        }
    }
}

/**
 * A cube decision in the full view: its two verdicts stacked, whether to double and the answer. One grey pill while it is
 * not analyzed ("…") or where the cube cannot be turned ("[!]").
 */
@Composable
private fun VerdictPills(st: DeepDiveState, i: Int) {
    @Composable
    fun pill(text: String, fill: Color) = Surface(shape = RoundedCornerShape(50), color = fill, modifier = Modifier.width(92.dp)) {
        Text(
            text, color = inkOn(fill), maxLines = 1, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
    val verdicts = st.cubeVerdictsOf(i)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (verdicts != null) for (v in verdicts.toList()) pill(v.label, st.colours.cubeBest(v))
        else {
            val r = st.results.getOrNull(i)
            pill(if (r?.analysis != null || r?.failed == true) "[!]" else "…", GreyFill)
        }
    }
}

/** One pill per followed decision, each after a dot of its colour. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrackedPills(st: DeepDiveState, i: Int, unit: ErrorUnit) {
    if (st.fullCube) { VerdictPills(st, i); return }
    // Two per line (a 2 x 2 block for four), so that the row's name keeps its room.
    val ks = st.tracked.indices.filter { st.tracked[it] != null }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (pair in ks.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (k in pair) {
                val l = st.losses.getOrNull(i)?.getOrNull(k)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(st.colorOf(k), CircleShape))
                    Spacer(Modifier.width(3.dp))
                    Surface(shape = RoundedCornerShape(50), color = fillOf(l)) {
                        Text(
                            lossText(l, unit) + if (st.shallow(i, k)) "*" else "", color = inkOf(l), modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** The cube actions of the version shown, each followed one marked in its colour. */
@Composable
private fun CubeRows(st: DeepDiveState, e: CubeEval, v: com.boldblot.backgammonplyground.core.DeepDive.Version, i: Int, unit: ErrorUnit) {
    val doubled = v.position.doubled
    // As in XG, the doubler's rows and values, also on a take decision. Only the match winning chance is the bottom
    // player's, who is the taker there: [sign] turns a row's equity into that.
    val sign = if (doubled) -1f else 1f
    val takes = e.doubleTake <= e.doublePass
    val after = minOf(e.doubleTake, e.doublePass)
    val noDouble = Triple("No double", e.noDouble, listOf(DecisionKind.NO_DOUBLE))
    val rows: List<Triple<String, Float, List<DecisionKind>>> = when (st.cubeView) {
        CubeScope.ALL -> listOf(
            noDouble,
            Triple("Double, take", e.doubleTake, listOf(DecisionKind.TAKE)),
            Triple("Double, pass", e.doublePass, listOf(DecisionKind.PASS)),
        )
        CubeScope.DOUBLE -> listOf(
            noDouble,
            Triple(if (takes) "Double, take" else "Double, pass", after, listOf(DecisionKind.DOUBLE)),
        )
        CubeScope.TAKE -> listOf(
            Triple("Double, take", e.doubleTake, listOf(DecisionKind.TAKE)),
            Triple("Double, pass", e.doublePass, listOf(DecisionKind.PASS)),
        )
    }
    // Each row against the best action of the view, as XG's bracketed column: the loss of a worse row, and the gain of one the opponent would wrongly allow.
    val ref = when (st.cubeView) {
        CubeScope.ALL -> if (e.cubeAvailable) maxOf(e.noDouble, after) else after
        CubeScope.DOUBLE -> maxOf(e.noDouble, after)
        CubeScope.TAKE -> after
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for ((label, value, kinds) in rows) {
            val k = st.tracked.indexOfFirst { it is Tracked.Cube && it.kind in kinds }
            val c = if (k >= 0) st.colorOf(k) else Color.Transparent
            val diff = value - ref
            Row(
                Modifier.fillMaxWidth().background(c.copy(alpha = if (k >= 0) 0.18f else 0f), RoundedCornerShape(6.dp))
                    .border(if (k >= 0) 2.dp else 0.dp, c, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text(eq(value), style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                if (kotlin.math.abs(diff) > 0.0005f) Text(
                    "  ${err(diff, unit)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                DeepDive.mwc(v.position, sign * value)?.let {
                    Text("  MWC ${pctText(it)}", style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace))
                }
            }
        }
        st.cubeLeadOf(i)?.let {
            Text(
                "${st.cubeBestOf(i)?.label}: ${leadText(it, unit)} to the next decision",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

/**
 * Above the chart: which followed decision the board's numbers, the red band and "best in" are about; losses or equities;
 * what the grid's squares show; beavers for unlimited cube decisions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ViewChips(st: DeepDiveState, vm: DeepDiveViewModel) {
    val ks = st.tracked.indices.filter { st.tracked[it] != null }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        if (ks.size > 1) {
            Text("Error of ", style = MaterialTheme.typography.labelMedium)
            for (k in ks) FilterChip(
                selected = st.focusSlot == k, onClick = { vm.setFocus(k) },
                leadingIcon = { Box(Modifier.size(10.dp).background(st.colorOf(k), CircleShape)) },
                label = { Text(st.text(st.tracked[k]!!), style = MaterialTheme.typography.labelSmall.copy(fontFamily = if (st.tracked[k] is Tracked.Play) FontFamily.Monospace else FontFamily.Default), maxLines = 1) },
            )
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        FilterChip(selected = !st.absolute, onClick = { vm.setAbsolute(false) }, label = { Text("Loss to best") })
        FilterChip(selected = st.absolute, onClick = { vm.setAbsolute(true) }, label = { Text("Equity") })
        // A cube decision: the whole of it, or one decision's two choices, each against the other.
        if (!st.base.isChecker) for (cv in CubeScope.entries) FilterChip(
            selected = st.cubeView == cv, onClick = { vm.setCubeView(cv) }, label = { Text(cv.label) },
        )
        if (!st.base.isChecker && st.versions.any { it.position.setup.matchLength == 0 }) FilterChip(
            selected = st.beavers, onClick = { vm.setBeavers(!st.beavers) }, label = { Text("Beavers (unlimited)") },
        )
    }
}

/**
 * Below the chart, over the grid of two changes: what its squares show. Colour fills them as Settings → Deep dive says
 * (solid, bars or blocks); the others fill with the leading colour and write the lead, the best play's equity, or how
 * many plays are within the limit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GridOptions(st: DeepDiveState, vm: DeepDiveViewModel) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (m in GridMode.entries.filter { st.base.isChecker || it != GridMode.CLOSE }) FilterChip(
            selected = st.gridMode == m, onClick = { vm.setGridMode(m) },
            label = { Text(if (m == GridMode.CLOSE) "Within ${String.format(java.util.Locale.US, "%.3f", st.closeWithin).removePrefix("0")}" else m.label) },
        )
    }
}

/** A change's axis title: the player's name / "Opp" for a score, the checkers' letters (A, B…) and whose, "Cube". */
private fun axisTitle(st: DeepDiveState, d: Int, playerName: String): String {
    val dim = st.dims.getOrNull(d) ?: return ""
    val me = com.boldblot.backgammonplyground.ui.board.shortPlayerName(playerName, 10)
    return when (dim.mode) {
        DiveMode.SCORE -> if (dim.scorePlayer == Player.HUMAN) me else "Opp"
        DiveMode.CUBE -> "Cube"
        DiveMode.CHECKER, DiveMode.CHECKERS -> {
            val before = st.dims.take(d).filter { it.checkers }.sumOf { it.slots.size }
            val letters = dim.slots.indices.joinToString("+") { "ABCDEFGH"[before + it].toString() }
            val who = dim.slots.map { it.player }.distinct().singleOrNull()?.let { if (it == Player.HUMAN) " ($me)" else " (opp)" } ?: ""
            "Checkers $letters$who"
        }
    }
}

/** An axis label as shown: a score gets the player's name / "Opp" in front ("Opp 5a"), checkers their letter ("A 13"). */
private fun axisLabel(st: DeepDiveState, d: Int, label: String, playerName: String): String {
    val dim = st.dims.getOrNull(d) ?: return label
    val me = com.boldblot.backgammonplyground.ui.board.shortPlayerName(playerName, 10)
    return when {
        dim.mode == DiveMode.SCORE && label != "$" -> (if (dim.scorePlayer == Player.HUMAN) "$me " else "Opp ") + label
        dim.checkers && dim.slots.size == 1 -> {
            val before = st.dims.take(d).filter { it.checkers }.sumOf { it.slots.size }
            "${"ABCDEFGH"[before]} $label"
        }
        else -> label
    }
}

/** A step for the loss axis: 0.01 up to 0.1, 0.05 above. */
private fun axisMax(max: Float): Float {
    val step = if (max > 0.1f) 0.05f else 0.01f
    return maxOf(step, ceil(max / step - 1e-4f) * step)
}

/**
 * The loss of each followed decision across the primary change (at the slice of the second): 0 (best) at the top, a
 * line per decision in its colour, broken where it cannot be decided ([!]); with one decision a red band where it is
 * not best. A tap picks the nearest version.
 */
@Composable
private fun LossChart(st: DeepDiveState, onSelect: (Int) -> Unit, unit: ErrorUnit) {
    val row = st.row
    val n = row.size
    val playerName = LocalDivePlayerName.current
    val axis = st.axes.getOrNull(st.primary).orEmpty().map { axisLabel(st, st.primary, it, playerName) }
    val measurer = rememberTextMeasurer()
    val ink = MaterialTheme.colorScheme.onSurface
    val faint = MaterialTheme.colorScheme.outlineVariant
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val accent = MaterialTheme.colorScheme.primary
    val ks = st.tracked.indices.filter { st.tracked[it] != null }
    val abs = st.absolute
    fun loss(j: Int, k: Int): Loss? = row[j]?.let { st.losses.getOrNull(it)?.getOrNull(k) }
    // The value drawn: the loss (0 at the top), or the equity (highest at the top).
    fun value(j: Int, k: Int): Float? = if (abs) row[j]?.let { st.equityOf(it, k) }?.takeIf { loss(j, k) is Loss.Value } else (loss(j, k) as? Loss.Value)?.v
    val values = ks.flatMap { k -> (0 until n).mapNotNull { j -> value(j, k) } }
    val yMax = if (abs) (values.maxOrNull() ?: 0f) else axisMax(values.maxOrNull() ?: 0f)
    val yMin = if (abs) (values.minOrNull() ?: 0f).let { if (it >= yMax) it - 0.01f else it } else 0f
    val selJ = row.indexOf(st.selected)
    val single = ks.size == 1
    Text(
        when {
            abs && single -> "Equity of ${st.firstText}"
            abs -> "Equity of each play, in its colour"
            single -> "Loss of ${st.firstText}"
            else -> "Loss of each play, in its colour"
        } + " · along: ${axisTitle(st, st.primary, playerName)}",
        style = MaterialTheme.typography.labelMedium, color = muted,
    )
    Canvas(
        Modifier.fillMaxWidth().height(208.dp).pointerInput(row) {
            detectTapGestures { pos ->
                val left = 56.dp.toPx(); val right = size.width - 12.dp.toPx()
                val step = if (n > 1) (right - left) / (n - 1) else 0f
                val j = if (step == 0f) 0 else ((pos.x - left) / step).roundToInt().coerceIn(0, n - 1)
                row.getOrNull(j)?.let(onSelect)
            }
        },
    ) {
        if (n == 0) return@Canvas
        val left = 56.dp.toPx(); val right = size.width - 12.dp.toPx()
        val top = 18.dp.toPx(); val bottom = size.height - 32.dp.toPx()
        val step = if (n > 1) (right - left) / (n - 1) else 0f
        fun x(j: Int) = left + j * step
        fun y(v: Float) = if (abs) top + ((yMax - v) / (yMax - yMin)).coerceIn(0f, 1f) * (bottom - top)
            else top + (v.coerceAtMost(yMax) / yMax) * (bottom - top)
        val small = TextStyle(color = muted, fontSize = 10.sp)
        for (g in 0..2) {
            val v = if (abs) yMax - (yMax - yMin) * g / 2 else yMax * g / 2
            drawLine(if (g == 0 && !abs) muted else faint, Offset(left, y(v)), Offset(right, y(v)), strokeWidth = 1f)
            val label = measurer.measure(if (abs) eq(v) else if (g == 0) "0" else err(-v, unit), small)
            drawText(label, topLeft = Offset(left - label.size.width - 12.dp.toPx(), y(v) - label.size.height / 2))
        }
        // One decision: a red band where it is not best.
        if (single) {
            var j = 0
            while (j < n) {
                val l = loss(j, ks[0])
                if (l is Loss.Value && !l.best) {
                    var e = j
                    while (e + 1 < n && (loss(e + 1, ks[0]) as? Loss.Value)?.best == false) e++
                    val a = if (j == 0) left else x(j) - step / 2
                    val b = if (e == n - 1) right else x(e) + step / 2
                    drawRect(BigFill.copy(alpha = 0.14f), Offset(a, top), Size(b - a, bottom - top))
                    j = e + 1
                } else j++
            }
        }
        if (selJ >= 0) drawLine(muted.copy(alpha = 0.6f), Offset(x(selJ), top), Offset(x(selJ), bottom), strokeWidth = 1.5f)
        for ((slot, k) in ks.withIndex()) {
            val c = if (single) ink.copy(alpha = 0.8f) else st.colorOf(k)
            for (j in 0 until n - 1) {
                val a = value(j, k) ?: continue
                val b = value(j + 1, k) ?: continue
                drawLine(c, Offset(x(j), y(a)), Offset(x(j + 1), y(b)), strokeWidth = 2.dp.toPx())
            }
            for (j in 0 until n) {
                when (val l = loss(j, k)) {
                    Loss.Illegal -> {
                        val t = measurer.measure("[!]", TextStyle(color = if (single) ErrorRed else st.colorOf(k), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                        drawText(t, topLeft = Offset(x(j) - t.size.width / 2, top + 2.dp.toPx() + slot * 13.dp.toPx()))
                    }
                    is Loss.Value -> {
                        val yy = y(value(j, k) ?: continue)
                        val r = (if (row[j] == st.selected) 5f else 3.5f).dp.toPx()
                        drawCircle(if (single) fillOf(l) else st.colorOf(k), r, Offset(x(j), yy))
                        // [•]: not fully analyzed there (searched less deeply than the best, the initial pass, or stopped early).
                        if (row[j]?.let { st.partial(it, k) } == true) {
                            val br = measurer.measure("[   ]", TextStyle(color = if (single) ink else st.colorOf(k), fontSize = 11.sp, fontWeight = FontWeight.Bold))
                            drawText(br, topLeft = Offset(x(j) - br.size.width / 2, yy - br.size.height / 2))
                        }
                        if (row[j] == st.selected) drawCircle(accent, r + 2.dp.toPx(), Offset(x(j), yy), style = Stroke(width = 1.5f.dp.toPx()))
                    }
                    else -> {}
                }
            }
        }
        val every = maxOf(1, ceil(n / 12f).toInt())
        for (j in 0 until n) {
            if (j % every != 0 && j != selJ) continue
            val base = row[j]?.let { st.versions[it].isBase } == true
            val t = measurer.measure(axis.getOrElse(j) { "" }.replace(" ", "\n"), TextStyle(color = if (j == selJ || base) ink else muted, fontSize = 10.sp, fontWeight = if (base) FontWeight.Bold else FontWeight.Normal))
            drawText(t, topLeft = Offset(x(j) - t.size.width / 2, bottom + 4.dp.toPx()))
        }
    }
}

/**
 * Two changes at a glance: the primary across, the second down, each cell in the colour of the followed decision that
 * is best there (the first such), grey where none is, empty where the version cannot be. A tap shows it.
 */
@Composable
private fun BestGrid(st: DeepDiveState, onSelect: (Int) -> Unit) {
    val sec = st.secondary ?: return
    val playerName = LocalDivePlayerName.current
    val cols = st.axes[st.primary].map { axisLabel(st, st.primary, it, playerName) }
    val rows = st.axes[sec].map { axisLabel(st, sec, it, playerName) }
    val at = HashMap<Pair<Int, Int>, Int>()
    st.versions.forEachIndexed { i, v -> at[v.coords[st.primary] to v.coords[sec]] = i }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    // The empty part of a bar square: a shade over the panel.
    val emptyFill = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val cube = !st.base.isChecker
    val cubeCols = st.cubeColumns
    val unit = LocalErrorUnit.current
    Text(
        if (cube) when (st.cubeView) {
            DeepDive.CubeScope.ALL -> "The best cube action (the doubler's view)"
            DeepDive.CubeScope.DOUBLE -> "Double or not (the doubler's view)"
            DeepDive.CubeScope.TAKE -> "The answer to a double"
        } + when (st.gridMode) {
            GridMode.LEAD -> ", with the distance to the next decision"
            GridMode.EQUITY -> ", with its equity"
            else -> if (st.gridMode == GridMode.COLOUR && st.gridFill != GridFill.SOLID) ", the nearest other action as big as it is close" else ""
        } else {
            val within = String.format(java.util.Locale.US, "%.3f", st.closeWithin).removePrefix("0")
            when (st.gridMode) {
                GridMode.COLOUR ->
                    if (st.gridFill != GridFill.SOLID) "Followed plays within $within of the best, as big as they are close (grey: another play is best)"
                    else "Which followed play is best (grey: none of them)"
                GridMode.LEAD -> "Which followed play is best (grey: none of them), with the best play's lead over the second"
                GridMode.EQUITY -> "Which followed play is best (grey: none of them), with the best play's equity"
                GridMode.CLOSE -> "How many followed plays are within $within of the best (grey: another play is best)"
            }
        },
        style = MaterialTheme.typography.labelMedium, color = muted,
    )
    // The axes named: across, then down.
    Text("Across: ${axisTitle(st, st.primary, playerName)} · down: ${axisTitle(st, sec, playerName)}", style = MaterialTheme.typography.labelSmall, color = muted)
    // The whole grid fits the panel: the cells share the width left by the row labels.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val labelW = 64.dp
        val cell = ((maxWidth - labelW - 2.dp * cols.size) / cols.size).coerceIn(12.dp, 44.dp)
        val measurer = rememberTextMeasurer()
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
                Spacer(Modifier.width(labelW))
                for (c in cols) Text(
                    c.replace(" ", "\n"), style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp), color = muted,
                    maxLines = 3, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.width(cell),
                )
            }
            rows.forEachIndexed { r, label ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = muted, maxLines = 1, modifier = Modifier.width(labelW))
                    cols.indices.forEach { c ->
                        val i = at[c to r]
                        val pending = i != null && st.losses.getOrNull(i).orEmpty().let { ls -> ls.indices.any { st.tracked[it] != null && ls[it] == Loss.Pending } }
                        // Colour mode with bars or blocks: the parts of the square (null: one solid colour).
                        var parts: GridParts? = null
                        val fill = when {
                            i == null -> Color.Transparent
                            // Cube decisions: the best action's own colour (four of them, five with beavers).
                            cube -> {
                                val verdict = st.cubeBestOf(i)
                                val near = if (verdict != null && st.gridMode == GridMode.COLOUR && st.gridFill != GridFill.SOLID) st.cubeNeighbourOf(i) else null
                                if (verdict != null && near != null) {
                                    // The verdict fills; the nearest other verdict gets a part as big as it is close (its distance, [cubeLeadOf]).
                                    val gap = st.cubeLeadOf(i)
                                    val entries = cubeCols.mapIndexed { k, b -> GridEntry(k, when (b) { verdict -> 0f; near -> gap; else -> null }) }
                                    parts = gridParts(st.gridFill, entries, st.closeWithin, bestUnselected = false, aspect = cell.value / 24f)
                                    emptyFill
                                } else verdict?.let { st.colours.cubeBest(it) } ?: if (pending) MaterialTheme.colorScheme.surfaceVariant else GreyFill
                            }
                            else -> {
                                val ls = st.losses.getOrNull(i).orEmpty()
                                val k = ls.indices.firstOrNull { st.tracked[it] != null && (ls[it] as? Loss.Value)?.best == true }
                                if (st.gridMode == GridMode.COLOUR && st.gridFill != GridFill.SOLID && !(pending && k == null)) {
                                    // The best play is not followed (no followed play is best): grey says so, the parts show how close the followed ones are.
                                    val entries = ls.indices.filter { st.tracked[it] != null }.map { GridEntry(it, (ls[it] as? Loss.Value)?.v) }
                                    val g = gridParts(st.gridFill, entries, st.closeWithin, bestUnselected = k == null, aspect = cell.value / 24f)
                                    parts = g
                                    if (g.greyBackground) GreyFill else emptyFill
                                } else when {
                                    k != null -> st.colorOf(k)
                                    pending -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> GreyFill
                                }
                            }
                        }
                        // What the square says: the best play's lead over the next ("+.034"), its equity, or how many plays are close.
                        val text = if (i == null) null else if (cube) when (st.gridMode) {
                            GridMode.LEAD -> st.cubeLeadOf(i)?.let { leadText(it, unit) }
                            GridMode.EQUITY -> st.equityOf(i, -1)?.let { squareEq(it) }
                            else -> null
                        } else when (st.gridMode) {
                            GridMode.COLOUR -> null
                            GridMode.LEAD -> st.leadOf(i)?.let { "+" + String.format(java.util.Locale.US, "%.3f", it).removePrefix("0") }
                            GridMode.EQUITY -> st.equityOf(i, -1)?.let { squareEq(it) }
                            GridMode.CLOSE -> st.closeOf(i)?.toString()
                        }
                        val shown = parts
                        Box(
                            Modifier.size(width = cell, height = 24.dp).clip(RoundedCornerShape(4.dp)).background(fill, RoundedCornerShape(4.dp))
                                .then(if (shown == null) Modifier else Modifier.drawBehind {
                                    for (p in shown.parts) drawRect(
                                        if (p.slot == GREY_SLOT) GreyFill else if (cube) st.colours.cubeBest(cubeCols[p.slot]) else st.colorOf(p.slot),
                                        Offset(p.x * size.width, p.y * size.height), androidx.compose.ui.geometry.Size(p.w * size.width, p.h * size.height),
                                    )
                                })
                                .then(if (i == st.selected) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(4.dp)) else Modifier)
                                .then(if (i != null) Modifier.clickable { onSelect(i) } else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            // Not fully analyzed: a dashed line, under the number or alone in a square without one.
                            val dashed = i != null && if (st.gridMode == GridMode.LEAD) st.leadPartial(i) else st.versionPartial(i)
                            val line = if (!dashed) Modifier else Modifier.drawBehind {
                                val y = size.height - 0.5.dp.toPx()
                                drawLine(
                                    inkOn(fill), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx(),
                                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())),
                                )
                            }
                            if (text != null) Text(
                                text, color = inkOn(fill), fontSize = if (cell < 30.dp) 7.sp else 9.sp, maxLines = 1, fontFamily = FontFamily.Monospace,
                                modifier = line,
                            ) else if (dashed) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).fillMaxWidth(0.7f).height(2.dp).then(line))
                        }
                    }
                }
            }
        }
    }
    if (cube) {
        // The colours' key.
        val shown = st.versions.indices.mapNotNull { st.cubeBestOf(it) }.toSet()
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Beavers only where one shows.
            for (b in st.cubeView.verdicts) if (b in shown || (b != DeepDive.CubeBest.DOUBLE_BEAVER && b != DeepDive.CubeBest.BEAVER)) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).background(st.colours.cubeBest(b), RoundedCornerShape(2.dp)))
                Spacer(Modifier.width(4.dp))
                Text(b.label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Several checkers along the chart: no natural order, so the versions ranked by the first decision's loss. */
@Composable
private fun RankedBars(
    st: DeepDiveState, vm: DeepDiveViewModel, unit: ErrorUnit,
    onSaveVersion: (Int) -> Unit,
    sharingVersion: Int?,
    onShareVersion: (Int?) -> Unit,
) {
    val ids = st.row.filterNotNull()
    fun first(i: Int) = st.losses.getOrNull(i)?.getOrNull(0)
    val order = ids.sortedWith(compareBy({ first(it) !is Loss.Value }, { (first(it) as? Loss.Value)?.v ?: Float.MAX_VALUE }))
    val max = axisMax(ids.mapNotNull { (first(it) as? Loss.Value)?.v }.maxOrNull() ?: 0f)
    Text("Loss of ${st.firstText}, smallest first", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (i in order) {
            val l = first(i)
            val v = st.versions[i]
            Column(
                Modifier.fillMaxWidth()
                    .background(if (i == st.selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent, RoundedCornerShape(10.dp))
                    .clickable { vm.tapRow(i) }.padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        st.axes[st.primary].getOrElse(v.coords[st.primary]) { v.short } + if (v.isBase) " (now)" else "",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), modifier = Modifier.width(130.dp),
                    )
                    Box(Modifier.weight(1f).height(10.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(5.dp))) {
                        if (l is Loss.Value) Box(Modifier.fillMaxWidth((l.v / max).coerceIn(0.03f, 1f)).fillMaxHeight().background(fillOf(l), RoundedCornerShape(5.dp)))
                    }
                }
                TrackedPills(st, i, unit)
            }
            if (i == st.selected && st.detailsOpen) VersionDetails(st, vm, i, unit, onSave = { onSaveVersion(i) }, sharing = sharingVersion == i, onSharing = { onShareVersion(if (it) i else if (sharingVersion == i) null else sharingVersion) })
        }
    }
}

@Composable
private fun SaveDialog(st: DeepDiveState, onDismiss: () -> Unit, onSave: (String, DeepDiveViewModel.Which) -> Unit) {
    var name by remember { mutableStateOf("Deep dive: ${st.firstText} (${st.dims.joinToString(" × ") { it.mode.label.lowercase() }})") }
    var which by remember { mutableStateOf(DeepDiveViewModel.Which.ALL) }
    val notBest = st.versions.indices.count { !st.firstBest(it) }
    val focus = LocalFocusManager.current
    AdaptiveOptionDialog(
        title = "Save to a set",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Save", onClick = { onSave(name, which) }),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            left = {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text(
                    "A new set in the Match Library, with the analyses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            },
            right = {
                for ((w, label) in listOf(
                    DeepDiveViewModel.Which.ALL to "All ${st.versions.size} versions",
                    DeepDiveViewModel.Which.NOT_BEST to "Where ${st.firstText} is not best ($notBest)",
                    DeepDiveViewModel.Which.SHOWN to "Only the one shown",
                )) {
                    Row(
                        Modifier.fillMaxWidth().selectable(which == w, role = Role.RadioButton) {
                            focus.clearFocus()
                            which = w
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = which == w, onClick = null, modifier = Modifier.padding(8.dp).size(20.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
        )
    }
}


/** [top] (the board card), a legend of the followed plays (colour, text), and [chart] scaled to the same width, on white. */
private fun stackShare(top: android.graphics.Bitmap, legend: List<Pair<Int, String>>, chartIn: android.graphics.Bitmap): android.graphics.Bitmap =
    com.boldblot.backgammonplyground.ui.review.PositionShare.withSoftwareBitmap(chartIn) { chart ->
        val w = top.width
        val text = w / 30f
        val pad = w / 30f
        val row = text * 1.5f
        val legendH = if (legend.isEmpty()) 0f else pad + legend.size * row
        val scale = w.toFloat() / chart.width
        val chartH = chart.height * scale
        val out = android.graphics.Bitmap.createBitmap(w, (top.height + legendH + chartH + pad).toInt(), android.graphics.Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        c.drawColor(com.boldblot.backgammonplyground.ui.review.PositionShare.background)
        c.drawBitmap(top, 0f, 0f, null)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = text; color = com.boldblot.backgammonplyground.ui.review.PositionShare.ink }
        val dot = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        legend.forEachIndexed { i, (colour, label) ->
            val y = top.height + pad + i * row + text
            dot.color = colour
            c.drawCircle(pad + text * 0.4f, y - text * 0.35f, text * 0.4f, dot)
            c.drawText(label, pad + text * 1.3f, y, paint)
        }
        c.drawBitmap(chart, null, android.graphics.RectF(0f, top.height + legendH, w.toFloat(), top.height + legendH + chartH), null)
        out
    }
