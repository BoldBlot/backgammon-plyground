package com.boldblot.backgammonplyground.ui.sets

import com.boldblot.backgammonplyground.ui.components.dateTimeText
import com.boldblot.backgammonplyground.ui.components.dateText
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PendingSet
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.PositionSeries
import com.boldblot.backgammonplyground.data.PositionSetsRepository
import com.boldblot.backgammonplyground.ui.components.bestCubeLabel
import com.boldblot.backgammonplyground.ui.positions.SelectionActions
import com.boldblot.backgammonplyground.data.PositionSetEntity
import com.boldblot.backgammonplyground.data.SavedPosition
import com.boldblot.backgammonplyground.data.SetCount
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.positions.EmptyListText
import com.boldblot.backgammonplyground.ui.positions.FolderAction
import com.boldblot.backgammonplyground.ui.positions.FolderScaffold
import com.boldblot.backgammonplyground.ui.positions.ListLoading
import com.boldblot.backgammonplyground.ui.positions.PositionRow
import com.boldblot.backgammonplyground.ui.positions.RowAction
import com.boldblot.backgammonplyground.ui.positions.SaveAllToPositionsDialog
import com.boldblot.backgammonplyground.ui.positions.SaveToPositionsDialog
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** A set quiz: the positions of set [setId], in its order or [shuffle]d; with [friend] nothing is kept. */
data class SetQuizSpec(
    val setId: Long, val shuffle: Boolean = false, val friend: Boolean = false,
    /** How many positions (0: all); in the set's order from [start] (0-based, wrapping round), else at random. */
    val count: Int = 0, val start: Int = 0,
) {
    fun encode(): String = "$setId;${if (shuffle) 1 else 0};${if (friend) 1 else 0};$count;$start"

    companion object {
        fun decode(text: String): SetQuizSpec {
            val p = text.split(';')
            return SetQuizSpec(
                p.getOrNull(0)?.toLongOrNull() ?: 0L, p.getOrNull(1) == "1", p.getOrNull(2) == "1",
                p.getOrNull(3)?.toIntOrNull() ?: 0, p.getOrNull(4)?.toIntOrNull() ?: 0,
            )
        }
    }
}

/** What a set import reads, for the help text and errors. */
const val SET_IMPORT_FORMATS = "A set is text with one position per line, in order: an XGID (XGID=…) or a GNU Backgammon " +
    "Position ID with its Match ID. Lines that are not positions are skipped."

/** "12 positions · 7-pt match · Anna vs Bob · 2026-11-21": a set's line in the list. */
internal fun setSummary(s: SetCount): String = listOfNotNull(
    "${s.count} position${if (s.count == 1) "" else "s"}",
    if (!s.fromMatch) null else if (s.matchLength > 0) "${s.matchLength}-pt match" else "unlimited",
    if (s.fromMatch) "${s.bottomName.ifBlank { "Bottom" }} vs ${s.topName.ifBlank { "Top" }}" else null,
    dateText(s.createdAt),
).joinToString(" · ")

/**
 * The Match Library's Sets: series of positions imported together (pasted, from a text file, or sent by another
 * app), each opened like a folder. [importing] asks for the import menu (the library's top bar has the button).
 */
@Composable
fun SetsPane(app: PlyGroundApp, importing: Boolean, onImportingDone: () -> Unit, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var sets by remember { mutableStateOf<List<SetCount>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) { sets = app.sets.sets() }
    val progress by app.setAnalysis.progress.collectAsState()
    val pending by app.pendingSet.collectAsState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val text = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
            if (text == null) Toast.makeText(context, "The file could not be read.", Toast.LENGTH_SHORT).show()
            else app.pendingSet.value = PendingSet(text)
        }
    }
    if (importing) AlertDialog(
        onDismissRequest = onImportingDone,
        title = { Text("Import a set") },
        text = { Text(SET_IMPORT_FORMATS) },
        confirmButton = {
            TextButton(onClick = {
                onImportingDone()
                val text = clipboard.getText()?.text
                if (text.isNullOrBlank()) Toast.makeText(context, "The clipboard has no text.", Toast.LENGTH_SHORT).show()
                else app.pendingSet.value = PendingSet(text)
            }) { Text("Paste") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onImportingDone) { Text("Cancel") }
                TextButton(onClick = { onImportingDone(); picker.launch(arrayOf("text/*", "application/octet-stream")) }) { Text("Text file…") }
            }
        },
    )
    pending?.let { p ->
        SetImportDialog(app, p, onDismiss = { app.pendingSet.value = null }) { id ->
            app.pendingSet.value = null
            reload++
            onOpen(id)
        }
    }
    val list = sets
    when {
        list == null -> ListLoading(modifier)
        list.isEmpty() -> Text(
            "No sets yet. A set is a series of positions imported together, for example the positions of one match. " +
                "Import one with the button at the top. $SET_IMPORT_FORMATS",
            modifier.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else -> LazyColumn(modifier.fillMaxSize().padding(horizontal = 12.dp)) {
            items(list, key = { it.id }) { s ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onOpen(s.id) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(s.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(setSummary(s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        progress[s.id]?.let { pr -> AnalysisProgressLine(pr) }
                    }
                }
            }
        }
    }
}

/** A new set from [pending]: its name, and whether it is from one match (then the players' names and the length). */
@Composable
fun SetImportDialog(app: PlyGroundApp, pending: PendingSet, onDismiss: () -> Unit, onCreated: (Long) -> Unit) {
    val settings by app.settings.settings.collectAsState(initial = null)
    val preview = remember(pending) { PositionSeries.read(pending.text, played = pending.played) }
    val scope = rememberCoroutineScope()
    val length = preview.matchLength
    var name by remember(pending) { mutableStateOf(pending.name ?: "Set ${dateTimeText(System.currentTimeMillis())}") }
    var fromMatch by remember(pending) { mutableStateOf(length != null) }
    var bottom by remember(pending) { mutableStateOf(pending.bottomName.orEmpty()) }
    var top by remember(pending) { mutableStateOf(pending.topName ?: "Opponent") }
    var analyze by remember(pending) { mutableStateOf(true) }
    LaunchedEffect(settings == null) {
        if (settings == null) return@LaunchedEffect
        val s = settings!!
        val stored = com.boldblot.backgammonplyground.core.Profiles.decode(s.playerProfilesJson)
        val pName = s.playerName
        if (bottom.isEmpty()) {
            bottom = pName
        } else if (
            pending.topName != null &&
            com.boldblot.backgammonplyground.core.Profiles.isMeName(pending.topName, stored, pName) &&
            !com.boldblot.backgammonplyground.core.Profiles.isMeName(bottom, stored, pName)
        ) {
            val prev = bottom
            bottom = pending.topName
            top = prev
            com.boldblot.backgammonplyground.AppLog.i("Import set: swapped players to put me profile at the bottom")
        }
    }
    val focus = LocalFocusManager.current
    AdaptiveOptionDialog(
        title = "New set",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Create", enabled = preview.items.isNotEmpty()) {
            scope.launch {
                val match = fromMatch && length != null
                val id = app.sets.create(name, preview.items, match, bottom, top, length ?: 0)
                if (analyze) app.setAnalysis.add(id, app.sets.positionIds(id))
                onCreated(id)
            }
        },
    ) { isLandscape ->
        val n = preview.items.size
        Text(
            "$n position${if (n == 1) "" else "s"}" + (if (preview.withPlayed > 0) ", ${preview.withPlayed} with the move played" else "") + ", in the order given" +
                (if (preview.skipped > 0) " (${preview.skipped} line${if (preview.skipped == 1) "" else "s"} could not be read)" else "") +
                ". A set is not part of My positions, and its quiz answers are not in the statistics.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (n == 0) Text(SET_IMPORT_FORMATS, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 6.dp))
        DialogTwoColumn(
            isLandscape = isLandscape,
            leftWeight = 1.1f,
            rightWeight = 0.9f,
            left = {
                OutlinedTextField(name, { name = it.take(60) }, singleLine = true, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                if (fromMatch && length != null) {
                    if (isLandscape) {
                        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(bottom, { bottom = it.take(40) }, singleLine = true, label = { Text("Player at the bottom") }, modifier = Modifier.weight(1f))
                            OutlinedTextField(top, { top = it.take(40) }, singleLine = true, label = { Text("Player at the top") }, modifier = Modifier.weight(1f))
                        }
                    } else {
                        OutlinedTextField(bottom, { bottom = it.take(40) }, singleLine = true, label = { Text("Player at the bottom") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                        OutlinedTextField(top, { top = it.take(40) }, singleLine = true, label = { Text("Player at the top") }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                    }
                }
            },
            right = {
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = length != null) {
                        focus.clearFocus()
                        fromMatch = !fromMatch
                    }.padding(top = if (isLandscape) 0.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("From one match", style = MaterialTheme.typography.titleSmall)
                        Text(
                            when (length) {
                                null -> "The positions have different match lengths."
                                0 -> "Unlimited game: names who decides in each position."
                                else -> "$length-pt match: names who decides and the score in each position."
                            },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = fromMatch && length != null, onCheckedChange = { focus.clearFocus(); fromMatch = it }, enabled = length != null)
                }
                Row(
                    Modifier.fillMaxWidth().clickable {
                        focus.clearFocus()
                        analyze = !analyze
                    }.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Analyze the positions", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "In the background, one by one, at the depths of Settings → Analysis.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = analyze, onCheckedChange = { focus.clearFocus(); analyze = it })
                }
            },
        )
    }
}

/**
 * A set, listed like a folder of My positions: its positions in order (the number, and in a set from one match who
 * decides and the score), with the quiz on top. A position opens in Analyze Position; its folder button saves it
 * to My positions (it stays in the set too).
 */
@Composable
fun SetScreen(app: PlyGroundApp, setId: Long, onBack: () -> Unit, onOpen: (Long) -> Unit, onQuiz: (SetQuizSpec) -> Unit) {
    // A set saved from a deep dive keeps it: its Deep dive button opens it again with its analysis.
    val diveKept = remember(setId) { com.boldblot.backgammonplyground.ui.deepdive.DiveSave.exists(app, setId) }
    val settings by app.settings.settings.collectAsState(initial = Settings())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var set by remember { mutableStateOf<PositionSetEntity?>(null) }
    var cards by remember { mutableStateOf<List<SavedPosition>?>(null) }
    val settingsNow by app.settings.settings.collectAsState(initial = null)
    var reload by remember { mutableIntStateOf(0) }
    // Each finished background analysis reloads the list (the rows show the analyses).
    val analyzed by app.setAnalysis.done.collectAsState()
    val progress = app.setAnalysis.progress.collectAsState().value[setId]
    LaunchedEffect(setId, reload, analyzed) {
        set = app.sets.set(setId)
        cards = app.sets.cards(setId)
    }
    // Selecting positions (a long press starts it): null = not selecting.
    var selected by remember { mutableStateOf<Set<Long>?>(null) }
    androidx.activity.compose.BackHandler(enabled = selected != null) { selected = null }
    var savingSelected by remember { mutableStateOf<List<SavedPosition>?>(null) }
    fun analyze(cardIds: Collection<Long>) {
        app.setAnalysis.add(setId, cardIds.map { PositionSetsRepository.positionId(it) })
        Toast.makeText(context, "Analyzing ${cardIds.size} in the background.", Toast.LENGTH_SHORT).show()
    }
    var quizzing by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var savingAll by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf<SavedPosition?>(null) }
    val list = cards
    FolderScaffold(
        title = (set?.name ?: "") + (list?.let { " (${it.size})" } ?: ""), onBack = onBack, railRight = settings.railRight,
        topActions = {
            var menu by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Name and players…") }, onClick = { menu = false; editing = true })
                    DropdownMenuItem(text = { Text("Delete the set") }, onClick = { menu = false; deleting = true })
                }
            }
        },
        // The quiz on top, as asked for a set (a folder has it at the bottom).
        options = list.takeUnless { it.isNullOrEmpty() }?.let {
            {
                Button(onClick = { quizzing = true }, modifier = Modifier.padding(vertical = 4.dp)) {
                    Icon(Icons.Default.School, null)
                    Text("Quiz", Modifier.padding(start = 6.dp))
                }
                progress?.let { AnalysisProgressLine(it) }
                set?.let { s ->
                    Text(
                        if (s.fromMatch) "${s.bottomName.ifBlank { "Bottom" }} vs ${s.topName.ifBlank { "Top" }}" + if (s.matchLength > 0) " · ${s.matchLength}-pt match" else " · unlimited"
                        else "Not from one match",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        actions = selected?.let { sel ->
            {
                val all = list.orEmpty().map { it.id }.toSet()
                val allOn = sel.containsAll(all) && all.isNotEmpty()
                SelectionActions(sel.size, allOn, onAll = { selected = if (allOn) emptySet() else all }, onDone = { selected = null }) {
                    FolderAction("Analyze", Icons.Default.Refresh, enabled = sel.isNotEmpty()) { analyze(sel); selected = null }
                    FolderAction("Save to My positions", Icons.Default.Folder, enabled = sel.isNotEmpty()) {
                        savingSelected = list.orEmpty().filter { it.id in sel }
                    }
                }
            }
        } ?: list.takeUnless { it.isNullOrEmpty() }?.let { l ->
            {
                val rest = l.count { it.analysis == null }
                if (progress != null) FolderAction("Stop analysis", Icons.Default.Stop) { app.setAnalysis.stop(setId) }
                else if (rest > 0) FolderAction("Analyze the rest ($rest)", Icons.Default.Refresh) { analyze(l.filter { it.analysis == null }.map { it.id }) }
                FolderAction("Save all to My positions", Icons.Default.Folder) { savingAll = true }
                if (diveKept) FolderAction("Deep dive", null, iconContent = { com.boldblot.backgammonplyground.ui.components.DeepDiveIcon(null, Modifier.size(androidx.compose.material3.AssistChipDefaults.IconSize)) }) {
                    val r = com.boldblot.backgammonplyground.ui.deepdive.DiveSave.read(app, setId)
                    val t = r?.tracked?.firstNotNullOfOrNull { it?.tracked() }
                    if (r != null && t != null) app.pendingDeepDive.value = com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest(r.base(), t, restore = r)
                }
                FolderAction("Delete set", Icons.Default.Delete) { deleting = true }
            }
        },
    ) { area ->
        when {
            list == null -> ListLoading(area)
            list.isEmpty() -> EmptyListText("This set has no positions.", filtered = false, modifier = area)
            else -> LazyColumn(area) {
                items(list, key = { it.id }) { p ->
                    val sel = selected
                    fun toggle() { selected = sel?.let { if (p.id in it) it - p.id else it + p.id } }
                    PositionRow(
                        p, settings, selection = sel?.let { p.id in it },
                        onLongClick = { if (sel == null) selected = setOf(p.id) else toggle() },
                        actions = { RowAction(Icons.Default.Folder, "Save to My positions") { saving = p } },
                        extra = analysisLine(p),
                    ) {
                        // The position's page, as from a folder, with Previous / Next through the set.
                        if (sel != null) toggle() else {
                            com.boldblot.backgammonplyground.ui.positions.BrowseList.ids = list.map { it.id }
                            onOpen(p.id)
                        }
                    }
                }
            }
        }
    }
    saving?.let { p -> SaveToPositionsDialog(app, p.position, "Set: ${p.entity.source}", played = p.played, analysis = p.analysis) { saving = null } }
    savingSelected?.let { l ->
        SaveAllToPositionsDialog(app, l, "Set: ${set?.name.orEmpty()}") { savingSelected = null; selected = null }
    }
    if (savingAll) list?.let { l ->
        SaveAllToPositionsDialog(app, l, "Set: ${set?.name.orEmpty()}") { savingAll = false }
    }
    if (quizzing) {
        val size = cards?.size ?: 0
        val (nextAt, lastCount) = settingsNow?.setQuizNextOf(setId) ?: (0 to 0)
        val next = nextAt.takeIf { it in 0 until size } ?: 0
        SetQuizDialog(size, next, lastCount.takeIf { it in 1 until size } ?: 0, onDismiss = { quizzing = false }) { shuffle, friend, count, start ->
            quizzing = false
            // The number is remembered; in order, the next quiz carries on after these.
            scope.launch {
                app.settings.update {
                    val at = if (!shuffle && count in 1 until size) (start + count) % size else it.setQuizNextOf(setId).first
                    it.copy(setQuizNext = it.withSetQuizNext(setId, at, count))
                }
            }
            onQuiz(SetQuizSpec(setId, shuffle, friend, if (count >= size) 0 else count, start))
        }
    }
    if (editing) set?.let { s ->
        SetDetailsDialog(s, length = list?.mapNotNull { it.position.setup.matchLength }?.distinct()?.singleOrNull(), onDismiss = { editing = false }) { changed ->
            editing = false
            scope.launch { app.sets.update(changed); reload++ }
        }
    }
    if (deleting) AlertDialog(
        onDismissRequest = { deleting = false },
        title = { Text("Delete the set?") },
        text = { Text("“${set?.name.orEmpty()}” and its ${list?.size ?: 0} positions go. Positions saved to My positions stay there. This cannot be undone.") },
        confirmButton = {
            TextButton(onClick = {
                deleting = false
                scope.launch {
                    app.setAnalysis.stop(setId)
                    app.sets.delete(setId)
                    com.boldblot.backgammonplyground.ui.deepdive.DiveSave.delete(app, setId)
                    Toast.makeText(context, "Set deleted.", Toast.LENGTH_SHORT).show()
                    onBack()
                }
            }) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
    )
}

/** "Analyzing: 3 of 12 left" under a set being analyzed in the background. */
@Composable
private fun AnalysisProgressLine(p: SetProgress) {
    Column(Modifier.padding(vertical = 2.dp)) {
        Text("Analyzing: ${p.left} of ${p.total} left", style = MaterialTheme.typography.labelMedium)
        androidx.compose.material3.LinearProgressIndicator(
            progress = { if (p.total == 0) 0f else (p.total - p.left).toFloat() / p.total }, modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
    }
}

/** A set row's analysis line: the best play or cube action and the depth, or that it has none yet. */
// The move played (when the set has it) is the row's title, with its error once analyzed, as in My positions.
internal fun analysisLine(p: SavedPosition): String {
    val a = p.analysis ?: return "Not analyzed yet"
    val sp = p.position
    val best = a.checker?.candidates?.firstOrNull()?.let { MoveNotation.format(sp.board, Player.HUMAN, it.move) }
        ?: a.cube?.let { bestCubeLabel(it, if (sp.doubled) DecisionKind.TAKE else null, sp.beavers) }
        ?: return "Not analyzed yet"
    return "Best: $best · ${a.shownLabel}"
}

/** The set quiz's choices: in the set's order or shuffled, and Quiz a friend (nothing kept). */
@Composable
private fun SetQuizDialog(size: Int, next: Int, lastCount: Int, onDismiss: () -> Unit, onStart: (shuffle: Boolean, friend: Boolean, count: Int, start: Int) -> Unit) {
    var shuffle by remember { mutableStateOf(false) }
    var friend by remember { mutableStateOf(false) }
    // How many: 0 = all.
    var count by remember { mutableStateOf(lastCount) }
    var start by remember { mutableStateOf(next) }
    val n = if (count <= 0 || count >= size) size else count
    AdaptiveOptionDialog(
        title = "Quiz this set",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Start", onClick = { onStart(shuffle, friend, if (n >= size) 0 else n, if (shuffle) 0 else start) }),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            left = {
                Row(Modifier.fillMaxWidth().clickable { shuffle = false }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(!shuffle, { shuffle = false }); Text("In the set's order")
                }
                Row(Modifier.fillMaxWidth().clickable { shuffle = true }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(shuffle, { shuffle = true }); Text("Shuffled")
                }
            },
            right = {
                Text("How many", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = if (isLandscape) 0.dp else 8.dp))
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(selected = n == size, onClick = { count = 0 }, label = { Text("All $size") })
                    for (c in listOf(5, 10, 20).filter { it < size }) FilterChip(selected = count == c, onClick = { count = c }, label = { Text("$c") })
                    IconButton(onClick = { count = (n - 1).coerceAtLeast(1) }, enabled = n > 1) { Icon(Icons.Default.Remove, "Fewer") }
                    Text("$n", style = MaterialTheme.typography.titleSmall)
                    IconButton(onClick = { count = (n + 1).coerceAtMost(size) }, enabled = n < size) { Icon(Icons.Default.Add, "More") }
                }
                if (!shuffle && n < size) {
                    val last = (start + n - 1) % size + 1
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Positions ${start + 1}–$last" + (if (start > 0) ", where the last quiz stopped" else ""),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                        )
                        if (start > 0) TextButton(onClick = { start = 0 }) { Text("From 1") }
                    }
                } else if (shuffle && n < size) {
                    Text("$n positions of the $size at random.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().clickable { friend = !friend }.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Quiz a friend", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (friend) "Nothing is kept: the set's positions keep the answers they had."
                            else "The set keeps the last answer to each position. Set quizzes are never in the statistics.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = friend, onCheckedChange = { friend = it })
                }
            },
        )
    }
}

/** A set's name, and whether it is from one match with whose names. */
@Composable
private fun SetDetailsDialog(s: PositionSetEntity, length: Int?, onDismiss: () -> Unit, onSave: (PositionSetEntity) -> Unit) {
    var name by remember { mutableStateOf(s.name) }
    var fromMatch by remember { mutableStateOf(s.fromMatch) }
    var bottom by remember { mutableStateOf(s.bottomName) }
    var top by remember { mutableStateOf(s.topName) }
    val canMatch = s.fromMatch || length != null
    val focus = LocalFocusManager.current
    AdaptiveOptionDialog(
        title = "Name and players",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Save") {
            onSave(
                s.copy(
                    name = name.trim().ifBlank { s.name }, fromMatch = fromMatch,
                    bottomName = if (fromMatch) bottom.trim() else "", topName = if (fromMatch) top.trim() else "",
                    matchLength = if (fromMatch) (length ?: s.matchLength) else 0,
                ),
            )
        },
    ) { isLandscape ->
        if (isLandscape) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(name, { name = it.take(60) }, singleLine = true, label = { Text("Name") }, modifier = Modifier.weight(1.4f))
                Row(
                    Modifier.weight(0.6f).clickable(enabled = canMatch) {
                        focus.clearFocus()
                        fromMatch = !fromMatch
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("From one match", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Switch(checked = fromMatch, onCheckedChange = { focus.clearFocus(); fromMatch = it }, enabled = canMatch)
                }
            }
            if (!canMatch) Text("The positions have different match lengths.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            if (fromMatch) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(bottom, { bottom = it.take(40) }, singleLine = true, label = { Text("Player at the bottom") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(top, { top = it.take(40) }, singleLine = true, label = { Text("Player at the top") }, modifier = Modifier.weight(1f))
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(name, { name = it.take(60) }, singleLine = true, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().clickable(enabled = canMatch) { focus.clearFocus(); fromMatch = !fromMatch }, verticalAlignment = Alignment.CenterVertically) {
                    Text("From one match", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Switch(checked = fromMatch, onCheckedChange = { focus.clearFocus(); fromMatch = it }, enabled = canMatch)
                }
                if (!canMatch) Text("The positions have different match lengths.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (fromMatch) {
                    OutlinedTextField(bottom, { bottom = it.take(40) }, singleLine = true, label = { Text("Player at the bottom") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(top, { top = it.take(40) }, singleLine = true, label = { Text("Player at the top") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
