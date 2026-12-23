package com.boldblot.backgammonplyground.ui.positions

import androidx.compose.material.icons.filled.PlayArrow
import com.boldblot.backgammonplyground.ui.components.dateText
import com.boldblot.backgammonplyground.ui.learning.LearningTools
import com.boldblot.backgammonplyground.ui.learning.LearningToolsButton
import com.boldblot.backgammonplyground.ui.learning.TempMapPanel
import com.boldblot.backgammonplyground.ui.learning.TempMapState
import com.boldblot.backgammonplyground.ui.learning.TempRequest
import com.boldblot.backgammonplyground.ui.learning.afterScene
import com.boldblot.backgammonplyground.ui.learning.beforeScene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.CubeSituation
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material.icons.filled.Remove
import androidx.compose.ui.graphics.Color
import com.boldblot.backgammonplyground.data.QuizVerdict
import com.boldblot.backgammonplyground.engine.Waiting
import androidx.compose.material.icons.filled.Refresh
import com.boldblot.backgammonplyground.ui.review.ReanalyzeDialog
import com.boldblot.backgammonplyground.ui.review.ReanalyzeRequest
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.boldblot.backgammonplyground.core.Fsrs
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.core.UNKNOWN_ENGINE
import com.boldblot.backgammonplyground.ui.position.PositionIdImportDialog
import com.boldblot.backgammonplyground.ui.components.LocalErrorUnit
import com.boldblot.backgammonplyground.ui.components.err
import com.boldblot.backgammonplyground.data.ErrorUnit
import com.boldblot.backgammonplyground.ui.components.errWithUnit
import com.boldblot.backgammonplyground.ui.review.BoardCapture
import com.boldblot.backgammonplyground.ui.review.ReviewView
import com.boldblot.backgammonplyground.ui.review.ReviewViewChips
import com.boldblot.backgammonplyground.ui.review.SharePositionItems
import com.boldblot.backgammonplyground.ui.review.rememberBoardCapture
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOff
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Label
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.Move
import com.boldblot.backgammonplyground.ui.components.LabelFilterButton
import com.boldblot.backgammonplyground.ui.components.LabelTags
import com.boldblot.backgammonplyground.ui.components.trendStyle
import com.boldblot.backgammonplyground.ui.components.scrollbar
import com.boldblot.backgammonplyground.ui.components.LabelsDialog
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.runtime.produceState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.DecisionKind
import com.boldblot.backgammonplyground.core.MoveGenerator
import com.boldblot.backgammonplyground.core.MoveNotation
import com.boldblot.backgammonplyground.core.MyAnswer
import com.boldblot.backgammonplyground.core.PositionIds
import com.boldblot.backgammonplyground.core.Player
import com.boldblot.backgammonplyground.core.Severity
import com.boldblot.backgammonplyground.core.StudyPosition
import com.boldblot.backgammonplyground.data.CategoryCount
import com.boldblot.backgammonplyground.data.ErrorsMode
import com.boldblot.backgammonplyground.data.ImportPreview
import com.boldblot.backgammonplyground.data.PositionsRepository.Companion.UNCATEGORIZED
import com.boldblot.backgammonplyground.data.SavedPosition
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.ui.board.ArrowColors
import com.boldblot.backgammonplyground.ui.board.BoardView
import com.boldblot.backgammonplyground.ui.board.DiceView
import com.boldblot.backgammonplyground.ui.board.arrowsFor
import com.boldblot.backgammonplyground.ui.board.boardColorsFor
import com.boldblot.backgammonplyground.ui.components.CandidateList
import com.boldblot.backgammonplyground.ui.components.CubeTable
import com.boldblot.backgammonplyground.ui.components.SeverityBadge
import com.boldblot.backgammonplyground.ui.components.eq
import com.boldblot.backgammonplyground.ui.components.fmt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import androidx.lifecycle.repeatOnLifecycle
import com.boldblot.backgammonplyground.ui.learning.TempMode

/** A My positions screen title (one line). */
@Composable
internal fun Title(text: String) {
    Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/** What My positions can import (⋮ → Import a file…, or a file opened or shared with PlyGround). */
private const val IMPORT_FORMATS =
    "Import (⋮ → Import a file…) reads a text file with one position per line (as ⋮ → Export… writes it), or a " +
        "positions file from PlyGround 0.9 (.plyground.json). Each line: an XGID (XGID=…) or a GNU Backgammon Position ID, with its Match ID " +
        "if it has one (4HPwATDgc/ABMA:cAkAAAAAAAAA). Lines that are not positions are skipped."

// ---- My positions: categories and quiz ------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MyPositionsScreen(
    app: PlyGroundApp, onBack: () -> Unit, onCategory: (Long?) -> Unit, onQuiz: (List<Long>) -> Unit, onNewErrors: () -> Unit, onNewMarked: () -> Unit,
    onLearned: () -> Unit = {}, onSettings: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var categories by remember { mutableStateOf<List<CategoryCount>?>(null) }
    var uncategorized by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var help by rememberSaveable { mutableStateOf(false) }
    var newCategory by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<CategoryCount?>(null) }
    var deleting by remember { mutableStateOf<CategoryCount?>(null) }
    var analyzingFolder by remember { mutableStateOf<CategoryCount?>(null) }
    val folderRun by FolderAnalysis.progress.collectAsState()
    val folderSettings by app.settings.settings.collectAsState(initial = Settings())
    var exporting by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf<ImportPreview?>(null) }
    // The text of a plain list of IDs being imported: it can become a set (Match Library → Sets) instead.
    var importingText by remember { mutableStateOf<String?>(null) }
    var importingId by remember { mutableStateOf(false) }
    var savingImported by remember { mutableStateOf<StudyPosition?>(null) }
    LaunchedEffect(refresh) {
        categories = app.positions.categories()
        uncategorized = app.positions.uncategorizedCount()
        total = app.positions.positions(null).size
    }
    // A file opened with PlyGround (from another app) or picked with Import.
    val pending by app.pendingImport.collectAsState()
    LaunchedEffect(pending) {
        val text = pending ?: return@LaunchedEffect
        app.pendingImport.value = null
        runCatching { app.positions.preview(text) }
            .onSuccess { importing = it; importingText = text.takeUnless { t -> t.trim().startsWith("{") } }
            .onFailure { Toast.makeText(context, (it.message ?: "Could not read that file.") + " " + IMPORT_FORMATS, Toast.LENGTH_LONG).show() }
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            app.pendingImport.value = runCatching { context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() }.getOrNull()
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Title("My positions") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = { help = !help }) { Icon(Icons.AutoMirrored.Filled.HelpOutline, "Help") }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("New folder") }, onClick = { menu = false; newCategory = true })
                            DropdownMenuItem(text = { Text("Import XGID…") }, onClick = { menu = false; importingId = true })
                            DropdownMenuItem(text = { Text("Import a file…") }, onClick = { menu = false; pick.launch(arrayOf("*/*")) })
                            DropdownMenuItem(text = { Text("Export…") }, enabled = total > 0, onClick = { menu = false; exporting = true })
                            DropdownMenuItem(
                                text = { Text("Settings") }, leadingIcon = { Icon(Icons.Default.Settings, null) },
                                onClick = { menu = false; onSettings() },
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        val cats = categories
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (cats == null) {
                CircularProgressIndicator()
                return@Column
            }
            if (help) {
                Text(
                    "Save positions from New errors, a game " +
                        "review or Analyze Position (\"Save to My positions\"), or import a file, then quiz yourself on them.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    IMPORT_FORMATS,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            val newErrors by produceState(0, refresh) { value = app.repository.blunderCount() }
            val newMarked by produceState(0, refresh) { value = app.repository.markedCount() }
            val learned by produceState(0, refresh) { value = app.positions.learned().size }
            FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onQuiz(emptyList()) }, enabled = total > 0) {
                    Icon(Icons.Default.School, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Quiz…")
                }
                // The errors from games, waiting to be added to a folder or deleted. With the automatic
                // methods: the errors they left out (the newest ones), to add by hand.
                val manual by produceState(true) { app.settings.settings.collect { value = it.errorsMode == ErrorsMode.MANUAL } }
                FilledTonalButton(onClick = onNewErrors) {
                    Icon(Icons.Default.Inbox, null)
                    Spacer(Modifier.width(6.dp))
                    Text("New errors ($newErrors)")
                }
                // The positions marked while playing, waiting to be added to a folder or deleted.
                if (newMarked > 0) FilledTonalButton(onClick = onNewMarked) {
                    Icon(com.boldblot.backgammonplyground.ui.components.BlotIcon, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Marked ($newMarked)", maxLines = 1, softWrap = false)
                }
                // The quiz's learned positions, a bin they can be put back from.
                if (learned > 0) OutlinedButton(onClick = onLearned) {
                    Icon(Icons.Default.TaskAlt, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Learned ($learned)", maxLines = 1, softWrap = false)
                }
            }
            if (folderSettings.positionsMax in 1..total) Surface(
                color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "My positions is full: $total of ${folderSettings.positionsMax}. New errors, saved positions and imports " +
                            "are not added until you delete some or raise the limit. Before you raise it, check the free space " +
                            "on your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onSettings) { Text("Raise the limit") }
                }
            }
            // The average of the errors the saved positions were played with (those from games, whose play is known).
            val average by produceState<Float?>(null, refresh, total) { value = libraryAverageError(app) }
            average?.let {
                Text(
                    "Average error of saved positions: ${errWithUnit(it.toDouble(), LocalErrorUnit.current)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            folderRun?.let { r ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        "  Analyzing \u201c${r.folder}\u201d again: ${r.done} of ${r.total}",
                        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { FolderAnalysis.stop() }) { Text("Stop") }
                }
            }
            CategoryRow("All positions", total, onClick = { onCategory(null) })
            cats.forEachIndexed { i, c ->
                CategoryRow(c.name, c.count, onClick = { onCategory(c.id) }) { close ->
                    val favourites = c.filter == com.boldblot.backgammonplyground.data.PositionsRepository.FAVOURITES
                    if (!favourites) DropdownMenuItem(text = { Text("Rename") }, onClick = { close(); renaming = c })
                    DropdownMenuItem(
                        text = { Text("Analyze again") }, enabled = folderRun == null && c.count > 0,
                        onClick = { close(); analyzingFolder = c },
                    )
                    if (i > 0) DropdownMenuItem(text = { Text("Move up") }, onClick = { close(); scope.launch { app.positions.moveCategory(c.id, -1); refresh++ } })
                    if (i < cats.lastIndex) DropdownMenuItem(text = { Text("Move down") }, onClick = { close(); scope.launch { app.positions.moveCategory(c.id, 1); refresh++ } })
                    if (!favourites) DropdownMenuItem(text = { Text("Delete") }, onClick = { close(); deleting = c })
                }
            }
            if (uncategorized > 0) CategoryRow("No folder", uncategorized, onClick = { onCategory(UNCATEGORIZED) })
            TextButton(onClick = { newCategory = true }) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("New folder")
            }
        }
    }
    analyzingFolder?.let { c ->
        ReanalyzeDialog(folderSettings, gameNumber = null, onDismiss = { analyzingFolder = null }, match = true, onStart = { r ->
            analyzingFolder = null
            FolderAnalysis.start(app, c.id, c.name, r.engine, r.checker, r.cube)
        })
    }
    if (newCategory) {
        NameDialog("New folder", "") { name ->
            newCategory = false
            if (!name.isNullOrBlank()) scope.launch { app.positions.createCategory(name); refresh++ }
        }
    }
    renaming?.let { c ->
        NameDialog("Rename folder", c.name) { name ->
            renaming = null
            if (!name.isNullOrBlank()) scope.launch { app.positions.renameCategory(c.id, name); refresh++ }
        }
    }
    deleting?.let { c ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \"${c.name}\"?") },
            text = { Text("Its positions stay in My positions (in their other folders, or in none).") },
            confirmButton = { TextButton(onClick = { deleting = null; scope.launch { app.positions.deleteCategory(c.id); refresh++ } }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
    if (exporting) {
        ExportDialog(categories.orEmpty(), uncategorized, onDismiss = { exporting = false }) { ids ->
            exporting = false
            scope.launch {
                val text = app.positions.export(ids)
                val names = categories.orEmpty().filter { it.id in ids }.map { it.name }
                sharePositions(context, if (names.size == 1) names.single() else "My positions", text)
            }
        }
    }
    // An XGID or GNU ID typed or pasted: saved like a position from Analyze Position (analyzed after saving).
    if (importingId) {
        PositionIdImportDialog(onDismiss = { importingId = false }) { text ->
            runCatching { StudyPosition.parse(text) }.fold(
                onSuccess = { savingImported = it; null },
                onFailure = { it.message ?: "Could not read that position." },
            )
        }
    }
    savingImported?.let { SaveToPositionsDialog(app, it, "Imported XGID", onSaved = { refresh++ }) { savingImported = null } }
    importing?.let { preview ->
        val asSet = importingText?.let { text -> { importing = null; app.pendingSet.value = com.boldblot.backgammonplyground.PendingSet(text) } }
        ImportDialog(preview, onDismiss = { importing = null }, onAsSet = asSet) { cats, other ->
            importing = null
            scope.launch {
                val (added, refused) = app.positions.import(preview, cats, other)
                val full = if (refused == 0) "" else
                    " $refused left out: ${com.boldblot.backgammonplyground.data.PositionsRepository.fullText(app.settings.settings.first().positionsMax)}"
                Toast.makeText(context, "Imported $added new position${if (added == 1) "" else "s"}.$full", Toast.LENGTH_LONG).show()
                refresh++
            }
        }
    }
}

@Composable
private fun CategoryRow(name: String, count: Int, onClick: () -> Unit, menu: (@Composable (close: () -> Unit) -> Unit)? = null) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text("$count", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (menu != null) {
            Box {
                IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, "Folder options") }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) { menu { open = false } }
            }
        } else {
            Spacer(Modifier.width(48.dp))
        }
    }
    HorizontalDivider()
}

/** Asks for a name; null = cancelled. */
@Composable
private fun NameDialog(title: String, initial: String, onDone: (String?) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text(title) },
        text = { OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, singleLine = true, label = { Text("Name") }) },
        confirmButton = { TextButton(onClick = { onDone(name) }, enabled = name.isNotBlank()) { Text("OK") } },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel") } },
    )
}

@Composable
private fun ExportDialog(categories: List<CategoryCount>, uncategorized: Int, onDismiss: () -> Unit, onExport: (List<Long>) -> Unit) {
    var chosen by remember { mutableStateOf(categories.filter { it.count > 0 }.map { it.id }.toSet()) }
    val items = remember(categories, uncategorized) {
        buildList {
            if (uncategorized > 0) add(UNCATEGORIZED to "No folder ($uncategorized)")
            categories.filter { it.count > 0 }.forEach { c -> add(c.id to "${c.name} (${c.count})") }
        }
    }
    AdaptiveOptionDialog(
        title = "Export positions",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Export", enabled = chosen.isNotEmpty(), onClick = { onExport(chosen.toList()) }),
    ) { isLandscape ->
        Text(
            "A text file with the positions, one XGID per line (no analysis, notes or answers). Share it by " +
                "Bluetooth, Quick Share, email or any other app; PlyGround, XG and other programs read it.",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        if (isLandscape && items.size > 1) {
            val cols = if (items.size >= 3) 3 else 2
            items.chunked(cols).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (id, label) ->
                        Box(Modifier.weight(1f)) {
                            CheckRow(label, id in chosen) { chosen = if (id in chosen) chosen - id else chosen + id }
                        }
                    }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        } else {
            items.forEach { (id, label) ->
                CheckRow(label, id in chosen) { chosen = if (id in chosen) chosen - id else chosen + id }
            }
        }
    }
}

@Composable
private fun ImportDialog(
    preview: ImportPreview, onDismiss: () -> Unit,
    /** A plain list of IDs: make a set of it in the Match Library instead (null: a positions file). */
    onAsSet: (() -> Unit)? = null,
    onImport: (Set<String>, String?) -> Unit,
) {
    var chosen by remember { mutableStateOf(preview.categories.toSet()) }
    var other by remember { mutableStateOf("Imported") }
    val focus = LocalFocusManager.current
    val nonEmpty = preview.positions.isNotEmpty()
    AdaptiveOptionDialog(
        title = "Import positions",
        onDismiss = onDismiss,
        tertiary = if (onAsSet != null) DialogAction("Cancel", onClick = onDismiss) else null,
        secondary = if (onAsSet != null) DialogAction("Make a set", enabled = nonEmpty, onClick = onAsSet) else DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Import", enabled = nonEmpty, onClick = { onImport(chosen, other.takeIf { it.isNotBlank() }) }),
    ) { isLandscape ->
        val left: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            Text(
                "${preview.positions.size} position${if (preview.positions.size == 1) "" else "s"}" +
                    (if (preview.skipped > 0) " (${preview.skipped} line${if (preview.skipped == 1) "" else "s"} could not be read)" else "") +
                    ". Positions you already have are not added again.",
                style = MaterialTheme.typography.bodySmall,
            )
            if (preview.categories.isNotEmpty()) {
                Text("Folders to import:", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                preview.categories.forEach { c ->
                    val n = preview.positions.count { c in it.categories }
                    CheckRow("$c ($n)", c in chosen) {
                        focus.clearFocus()
                        chosen = if (c in chosen) chosen - c else chosen + c
                    }
                }
            }
        }
        val right: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {
            if (preview.uncategorized > 0) {
                OutlinedTextField(
                    value = other, onValueChange = { other = it.take(40) }, singleLine = true,
                    label = { Text("Folder for the ${preview.uncategorized} without one") },
                    modifier = Modifier.fillMaxWidth().padding(top = if (isLandscape) 0.dp else 8.dp),
                )
            }
        }
        if (preview.uncategorized > 0) DialogTwoColumn(isLandscape, left = left, right = right) else left()
    }
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Checkbox) { onToggle() }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Text(label, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Opens the share sheet for exported positions ([text]: one XGID per line). */
fun sharePositions(context: Context, name: String, text: String) {
    val dir = File(context.cacheDir, "exports").also { it.mkdirs() }
    dir.listFiles()?.forEach { it.delete() }
    val clean = name.replace(Regex("[^A-Za-z0-9 _-]"), "").trim().ifEmpty { "Positions" }
    val file = File(dir, "$clean XGIDs.txt").also { it.writeText(text) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Backgammon PlyGround positions: $name")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, "Export $name"))
}

// ---- a category's positions --------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun CategoryPositionsScreen(
    app: PlyGroundApp, categoryId: Long?, onBack: () -> Unit, onOpen: (Long) -> Unit, onQuiz: (List<Long>, Set<String>) -> Unit,
    /** Labels the list starts filtered by (Quiz statistics → Hardest labels). */
    initialFilter: Set<String> = emptySet(),
    /** Opens another folder, from a position's folders. */
    onFolder: (Long) -> Unit = {},
) {
    var all by remember { mutableStateOf<List<SavedPosition>?>(null) }
    // The filter is one for all folders, kept between visits (Settings.positionsFilter); Hardest labels opens with its own.
    LaunchedEffect(Unit) { if (initialFilter.isNotEmpty()) app.settings.update { it.copy(positionsFilter = initialFilter) } }
    var name by remember { mutableStateOf("") }
    val settings by app.settings.settings.collectAsState(initial = Settings())
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    // Selecting positions (a long press starts it): null = not selecting.
    var selected by remember { mutableStateOf<Set<Long>?>(null) }
    // Positions to delete, waiting for the confirmation (Delete all of the list, or the selection).
    var deleteIds by remember { mutableStateOf<List<Long>?>(null) }
    // Positions waiting for the folder(s) to go to: (move, ids); move = out of this folder, otherwise a copy.
    var transfer by remember { mutableStateOf<Pair<Boolean, List<Long>>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    val filter = settings.positionsFilter
    // The folders each position is in, for its row.
    var folders by remember { mutableStateOf<Map<Long, List<Pair<Long, String>>>>(emptyMap()) }
    // The filter by the opponent's name; not kept.
    var opponent by rememberSaveable { mutableStateOf("") }
    var opponents by remember { mutableStateOf<Map<Pair<String, Boolean>, Set<String>>?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    // A real folder (not All positions or No folder) can let positions go.
    val folder = categoryId?.takeIf { it != UNCATEGORIZED }
    LaunchedEffect(categoryId, reload) {
        name = when (categoryId) {
            null -> "All positions"
            UNCATEGORIZED -> "No folder"
            else -> app.positions.categories().firstOrNull { it.id == categoryId }?.name ?: ""
        }
        folders = foldersByPosition(app.positions.folderLinks(), app.positions.categories().map { it.id })
        all = app.positions.positions(categoryId)
    }
    // Whom the positions were played against, looked up in the library's matches once a name is typed: a saved position doesn't say.
    val asked = opponent.isNotBlank()
    LaunchedEffect(asked, all) {
        val l = all
        if (!asked || l == null) return@LaunchedEffect
        val t0 = System.currentTimeMillis()
        val found = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { app.repository.opponentsOf(l.mapTo(HashSet()) { it.position.xgid to it.position.doubled }) }
        opponents = found
        com.boldblot.backgammonplyground.AppLog.i("My positions: opponents of ${found.size} of ${l.size} positions found in ${System.currentTimeMillis() - t0} ms")
    }
    val searching = asked && opponents == null
    val list = all.takeUnless { searching }?.filter { p ->
        passesFilter(p, filter, settings) && (!asked || opponents?.get(p.position.xgid to p.position.doubled).orEmpty().any { com.boldblot.backgammonplyground.core.Opponent.nameMatches(it, opponent) })
    }?.let { l ->
        // Newest is the stored order; Biggest puts the largest error made in the game first, positions without one last
        // (newest first); the balance orders go by quiz answers right minus missed, positions never answered last.
        settings.positionsSort.sort(
            l, error = { sp -> sp.played?.let { answerError(sp.position, sp.analysis, it) } }, balance = { it.quizBalance },
            answered = { it.entity.quizRight + it.entity.quizWrong + it.entity.quizNeutral > 0 },
            grade = { it.srsGrade?.n },
        )
    }
    FolderScaffold(
        title = name + (list?.let { " (${it.size})" } ?: ""), onBack = onBack, railRight = settings.railRight, snackbar = snackbar,
        options = all.takeUnless { it.isNullOrEmpty() }?.let { shown ->
            {
                SortChip(com.boldblot.backgammonplyground.data.PositionsSort.entries, settings.positionsSort, { it.label }, chip = { it.short }, onSelect = { o ->
                    scope.launch { app.settings.update { it.copy(positionsSort = o) } }
                })
                LabelFilterButton(
                    settings.labelKeys, filter, { f -> scope.launch { app.settings.update { it.copy(positionsFilter = f) } } }, quiz = true,
                    count = { f -> shown.count { passesFilter(it, f, settings) } }, total = shown.size, ids = true,
                )
                OpponentField(opponent) { opponent = it }
            }
        },
        actions = selected?.let { sel ->
            {
                val shown = list.orEmpty().map { it.id }.toSet()
                val allOn = sel.containsAll(shown) && shown.isNotEmpty()
                SelectionActions(sel.size, allOn, onAll = { selected = if (allOn) emptySet() else shown }, onDone = { selected = null }) {
                    if (folder != null) FolderAction("Remove", Icons.Default.FolderOff, enabled = sel.isNotEmpty()) {
                        val ids = sel
                        selected = null
                        scope.launch {
                            app.positions.removeFromFolder(ids, folder)
                            reload++
                            Toast.makeText(context, "Removed ${ids.size} from \u201c$name\u201d.", Toast.LENGTH_SHORT).show()
                        }
                    }
                    FolderAction("Move", Icons.AutoMirrored.Filled.DriveFileMove, enabled = sel.isNotEmpty()) { transfer = true to sel.toList() }
                    FolderAction("Copy", Icons.Default.FolderCopy, enabled = sel.isNotEmpty()) { transfer = false to sel.toList() }
                    FolderAction("Delete", Icons.Default.Delete, enabled = sel.isNotEmpty()) { deleteIds = sel.toList() }
                }
            }
        } ?: if (list.isNullOrEmpty()) null else {
            {
                // A quiz takes a folder and its labels: not the positions against one opponent.
                FolderAction("Quiz", Icons.Default.School, enabled = !asked) { onQuiz(listOfNotNull(categoryId), filter) }
                // Move, Copy and Delete take what the list shows: the folder's positions that pass the filter. One-word
                // labels keep the four on one row; the title has the count, and each dialog says how many.
                FolderAction("Move", Icons.AutoMirrored.Filled.DriveFileMove) { transfer = true to list.map { it.id } }
                FolderAction("Copy", Icons.Default.FolderCopy) { transfer = false to list.map { it.id } }
                FolderAction("Delete", Icons.Default.Delete) { deleteIds = list.map { it.id } }
            }
        },
    ) { area ->
        val l = list
        when {
            l == null -> ListLoading(area)
            l.isEmpty() && asked -> Text(
                "No positions here from a match in the library against \u201c${opponent.trim()}\u201d. A position whose match is gone, or that was never in one, isn't found.",
                area.padding(24.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            l.isEmpty() -> EmptyListText("No positions here yet.", filtered = !all.isNullOrEmpty(), modifier = area)
            else -> LazyColumn(area) {
                items(l, key = { it.id }) { p ->
                    val sel = selected
                    fun toggle() { selected = sel?.let { if (p.id in it) it - p.id else it + p.id } }
                    PositionRow(
                        p, settings, selection = sel?.let { p.id in it },
                        // The folder that is open goes without saying.
                        folders = folders[p.id].orEmpty().filter { it.first != categoryId }.takeIf { it.isNotEmpty() && sel == null }?.let { it to onFolder },
                        onLongClick = { if (sel == null) selected = setOf(p.id) else toggle() },
                        actions = {
                            RowAction(Icons.Default.Delete, "Delete") {
                                scope.launch {
                                    val d = app.positions.removeForUndo(p.id)
                                    reload++
                                    if (d != null) offerUndo(scope, snackbar, "Position deleted.") { app.positions.restore(d); reload++ }
                                }
                            }
                        },
                    ) {
                        if (sel != null) toggle() else { BrowseList.ids = l.map { it.id }; onOpen(p.id) }
                    }
                }
            }
        }
    }
    transfer?.let { (move, ids) ->
        CategoriesDialog(
            app, initial = emptySet(), positionId = null, exclude = folder,
            title = "${if (move) "Move" else "Copy"} ${ids.size} to folder", onDismiss = { transfer = null },
        ) { to, _ ->
            transfer = null
            if (to.isEmpty()) return@CategoriesDialog
            selected = null
            scope.launch {
                if (move) app.positions.moveToFolders(ids, folder, to) else app.positions.addToFolders(ids, to)
                reload++
                val names = app.positions.categories().filter { it.id in to }.joinToString { "\u201c${it.name}\u201d" }
                com.boldblot.backgammonplyground.AppLog.i("My positions: ${if (move) "moved" else "copied"} ${ids.size} from folder $folder to $to")
                Toast.makeText(context, "${if (move) "Moved" else "Copied"} ${ids.size} to $names.", Toast.LENGTH_SHORT).show()
            }
        }
    }
    deleteIds?.let { ids ->
        val n = ids.size
        AlertDialog(
            onDismissRequest = { deleteIds = null },
            title = { Text("Delete $n position${if (n == 1) "" else "s"}?") },
            text = { Text("They leave My positions and all their folders. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteIds = null
                    selected = null
                    scope.launch {
                        ids.forEach { app.positions.remove(it) }
                        reload++
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteIds = null }) { Text("Cancel") } },
        )
    }
}

/**
 * A saved position in a list (the template of every list of My positions, see [ListRow]): the play and its error,
 * the match and the opponent, the score and the cube, the date saved; then the note, my answer, the labels and the
 * quiz lines.
 */
@Composable
internal fun PositionRow(
    p: SavedPosition, settings: Settings,
    /** Selecting: whether this position is selected (null = not selecting). */
    selection: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    /** In a quiz's results: the verdict on the last answer to it (a green check, a grey dash or a red X on the right). */
    quizAnswer: QuizVerdict? = null,
    /** Small buttons in the bottom right corner (Learned: put back, delete; a folder: delete). */
    actions: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,
    /** A line after the note (a set's: the analysis's best answer). */
    extra: String? = null,
    /** The folders it is in, and how to open one. */
    folders: Pair<List<Pair<Long, String>>, (Long) -> Unit>? = null,
    onClick: () -> Unit,
) {
    val sp = p.position
    val s = sp.setup
    val unit = LocalErrorUnit.current
    val colors = boardColorsFor(settings)
    val grey = MaterialTheme.colorScheme.onSurfaceVariant
    val small = MaterialTheme.typography.bodySmall
    val played = p.played
    val error = played?.let { answerError(sp, p.analysis, it) }
    val title = (sp.dice?.let { "$it  " } ?: "") + when {
        played != null -> answerText(sp, played)
        sp.dice != null -> "To play"
        sp.doubled -> "You are doubled"
        else -> "Cube decision"
    }
    ListRow(
        selected = selection, onClick = onClick, onLongClick = onLongClick,
        board = { m ->
            BoardView(
                board = sp.board, modifier = m, colors = colors,
                mirrored = settings.mirrorBoard, dice = listOfNotNull(sp.dice?.let { DiceView(Player.HUMAN, it.highFirst) }),
                cube = s.cube, cubeOffered = sp.doubled, showNumbers = false,
            )
        },
        title = title,
        pill = error?.takeIf { it >= 0.0005f * factorOf(sp) }?.let { e ->
            { com.boldblot.backgammonplyground.ui.components.ErrorPill(err(-e / factorOf(sp), unit), XgRules.severity(e), mono = true) }
        },
        trailing = quizAnswer?.let { v ->
            {
                Icon(
                    when (v) { QuizVerdict.RIGHT -> Icons.Default.Check; QuizVerdict.NEUTRAL -> Icons.Default.Remove; QuizVerdict.WRONG -> Icons.Default.Close },
                    when (v) { QuizVerdict.RIGHT -> "Right"; QuizVerdict.NEUTRAL -> "Neutral"; QuizVerdict.WRONG -> "Missed" },
                    Modifier.padding(start = 6.dp).size(28.dp), tint = verdictColor(v),
                )
            }
        },
        actions = actions, folders = folders,
        // The tags under the board, across the row.
        footer = settings.visible(p.labels).takeIf { it.isNotEmpty() }?.let { tags -> { LabelTags(tags) } },
    ) {
        val match = s.matchLength != 0
        Text(
            if (match) "${s.matchLength}-pt match" else "Unlimited",
            style = small, color = grey, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        val cube = when {
            s.cube.value == 1 -> "cube 1"
            s.cube.centred -> "cube ${s.cube.value} in the middle"
            s.cube.owner == Player.HUMAN -> "you own the cube at ${s.cube.value}"
            else -> "the opponent owns the cube at ${s.cube.value}"
        }
        com.boldblot.backgammonplyground.ui.components.ScoreText(
            "", s.score.toList().takeIf { match }, (if (match && s.crawford) "Crawford · " else "") + cube, colors,
            style = small, color = grey, maxLines = 1, matchLength = s.matchLength,
        )
        if (p.entity.savedAt > 0) Text(dateText(p.entity.savedAt), style = small, color = grey, maxLines = 1)
        if (p.entity.note.isNotBlank()) {
            Text(p.entity.note, style = small, maxLines = 2, overflow = TextOverflow.Ellipsis, color = grey)
        }
        extra?.let { Text(it, style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        p.answer?.let { Text("My answer: ${answerText(sp, it)}", style = MaterialTheme.typography.labelSmall) }
        p.entity.lastRight?.let {
            Text(
                "Last quiz: " + (p.lastAnswer?.let { a -> "${answerText(sp, a)} · " } ?: "") + lastQuizText(p) + lastAnswerErrorText(p, unit),
                style = MaterialTheme.typography.labelSmall, color = verdictColor(lastVerdict(p)),
            )
        }
        if (p.entity.quizRight + p.entity.quizWrong + p.entity.quizNeutral > 0) {
            Text(quizRecord(p, balance = isLandscape()), style = MaterialTheme.typography.bodySmall, color = grey, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** "3 right · 0 neutral · 1 missed", each number in its answer's colour (grey at 0); with [balance] the balance after it. */
@Composable
internal fun quizRecord(p: SavedPosition, balance: Boolean): androidx.compose.ui.text.AnnotatedString {
    val e = p.entity
    val colours = listOf(QuizVerdict.RIGHT, QuizVerdict.NEUTRAL, QuizVerdict.WRONG).map { verdictColor(it) }
    return androidx.compose.ui.text.buildAnnotatedString {
        listOf(e.quizRight to "right", e.quizNeutral to "neutral", e.quizWrong to "missed").forEachIndexed { i, (n, name) ->
            if (i > 0) append(" · ")
            pushStyle(androidx.compose.ui.text.SpanStyle(color = if (n > 0) colours[i] else Color.Unspecified))
            append("$n $name")
            pop()
        }
        if (balance) append(" · balance ${if (p.quizBalance > 0) "+" else ""}${p.quizBalance}")
    }
}

// ---- one position --------------------------------------------------------------------------------

/**
 * What the Temperature map is about on a position's own screen: before its roll, and after the play selected in
 * the analysis (else the one played in the game). [p] is turned so that the player who decides is at the bottom.
 */
private fun detailRequest(p: SavedPosition, selected: Int?, source: String, mode: TempMode): TempRequest {
    val sp = p.position
    val move = sp.dice?.let { p.analysis?.checker?.candidates?.getOrNull(selected ?: -1)?.move ?: p.played?.move }
    return TempRequest(
        beforeScene(sp.board, sp.ctx(), sp.dice, names = false), move?.let { afterScene(sp.board, sp.ctx(), it, names = false) },
        "Before roll", source, startAfter = true, mode = mode,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PositionDetailScreen(
    app: PlyGroundApp, id: Long, onBack: () -> Unit, onSettings: () -> Unit = {},
    /** Opens another position of the list this one was opened from ([BrowseList]) in its place. */
    onStep: ((Long) -> Unit)? = null,
    /** A position of this set of the Match Library ([id] is its card id): no folders, labels or answers of My positions. */
    setId: Long? = null,
    /** Opens a folder the position is in. */
    onFolder: (Long) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val settings by app.settings.settings.collectAsState(initial = Settings())
    var refresh by remember { mutableIntStateOf(0) }
    var p by remember { mutableStateOf<SavedPosition?>(null) }
    var selected by remember { mutableStateOf<Int?>(0) }
    var analyzing by remember { mutableStateOf(false) }
    var noting by remember { mutableStateOf(false) }
    var answering by remember { mutableStateOf(false) }
    var settingPlayed by remember { mutableStateOf(false) }
    var filing by remember { mutableStateOf(false) }
    var puttingBack by remember { mutableStateOf(false) }
    var labelling by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    var reanalyzing by remember { mutableStateOf(false) }
    val capture = rememberBoardCapture()
    var savingToMine by remember { mutableStateOf(false) }
    val inSet = setId != null
    LaunchedEffect(id, refresh) { p = if (setId != null) app.sets.cards(setId).firstOrNull { it.id == id } else app.positions.position(id) }
    /** Analyzes the position with [r]'s engine and depths, or as in Settings → Analysis without [r]. */
    fun analyze(r: ReanalyzeRequest? = null) {
        val cur = p ?: return
        analyzing = true
        scope.launch {
            val s = app.settings.settings.first()
            runCatching {
                if (r == null) analyzePosition(app, cur.position, s, Waiting.ANALYSIS, keep = keepMoves(cur))
                else analyzePosition(app, cur.position, r.engine, r.checker, r.cube, Waiting.ANALYSIS, keep = keepMoves(cur))
            }
                .onSuccess { if (setId != null) app.sets.setAnalysis(cur.id, it) else app.positions.setAnalysis(cur.id, it); refresh++ }
                .onFailure { Toast.makeText(context, "Analysis failed: ${it.message}", Toast.LENGTH_LONG).show() }
            analyzing = false
        }
    }
    // The play marked (played in the game, else my answer) is the one selected, its arrows on the board.
    LaunchedEffect(p?.analysis, p?.played, p?.answer) {
        val cur = p ?: return@LaunchedEffect
        val ch = cur.analysis?.checker ?: return@LaunchedEffect
        val m = cur.played?.move ?: cur.answer?.move ?: return@LaunchedEffect
        val target = cur.position.board.applyMove(Player.HUMAN, m)
        ch.candidates.indexOfFirst { cur.position.board.applyMove(Player.HUMAN, it.move) == target }.takeIf { it >= 0 }?.let { selected = it }
    }
    /** A play just set (played or my answer) that the analysis has not searched as deeply as the best: analyze again with it. */
    fun deepen(ans: MyAnswer?) {
        val cur = p ?: return
        val m = ans?.move ?: return
        val ch = cur.analysis?.checker ?: return
        // [p] holds the answer just saved, so the new analysis keeps both plays.
        if (ch.candidates.isNotEmpty() && !searchedDeeply(cur.position, ch, m) && !analyzing) analyze()
    }
    /** Deep dive of this position, as from the bar. */
    fun dive() {
        p?.let { cur ->
            val req = com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest.preset(cur.position, cur.analysis, cur.played, cur.lastAnswer)
            if (req != null) app.pendingDeepDive.value = req
            else Toast.makeText(context, "Analyzing the position; try again when it is done.", Toast.LENGTH_SHORT).show()
        }
    }
    var view by remember { mutableStateOf(ReviewView.ARROWS) }
    // Learning tools: the Match equity table's dialog and the Temperature map beside the board.
    var table by remember { mutableStateOf(false) }
    val temp = remember { TempMapState(app, scope) }
    LaunchedEffect(id) { temp.close() }
    val source = if (setId != null) "set card $id" else "my positions, position $id"
    var racing by remember { mutableStateOf(false) }
    val tools = LearningTools(
        table = { table = true },
        map = p?.let { cur -> { temp.open(detailRequest(cur, selected, source, TempMode.MAP), settings.tempDepth) } },
        practice = p?.let { cur -> { temp.open(detailRequest(cur, selected, source, TempMode.PRACTICE), settings.tempDepth) } },
        hits = p?.let { cur -> { temp.open(detailRequest(cur, selected, source, TempMode.HITS), settings.tempDepth) } },
        race = p?.position?.board?.takeIf { com.boldblot.backgammonplyground.core.RaceCounts.of(it, (p?.position?.setup?.onRoll ?: Player.HUMAN)) != null }?.let { { racing = true } },
    )
    if (racing) p?.position?.board?.let { b -> com.boldblot.backgammonplyground.ui.components.RaceDialog(b, (p?.position?.setup?.onRoll ?: Player.HUMAN), if (p?.position?.setup?.onRoll == Player.CPU) "the opponent" else "you", if (p?.position?.setup?.onRoll == Player.CPU) listOf("the opponent", "you") else listOf("you", "the opponent")) { racing = false } }
    if (table) p?.position?.setup?.let { s ->
        val away = if (s.matchLength > 0) (s.matchLength - s.score[Player.HUMAN]) to (s.matchLength - s.score[Player.CPU]) else null
        com.boldblot.backgammonplyground.ui.components.MetDialog(
            away, postCrawford = away != null && !s.crawford && minOf(away.first, away.second) == 1,
        ) { table = false }
    }
    // A position saved without analysis (an import) is analyzed when opened.
    LaunchedEffect(p?.id, p?.analysis == null) { if (p != null && p?.analysis == null && !analyzing) analyze() }
    // The top row, as in New errors: back, the position's name, Share and ⋯ (part of the content, not an app bar).
    val topRow: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Text(
                p?.let { com.boldblot.backgammonplyground.ui.review.PositionShare.title(it.position, com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current) } ?: "Position",
                style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
                    // The learning tools, on the screen itself as in a game.
                    LearningToolsButton(tools)
                    // Share: the XGID, the board, or the board with the top 5 / the cube actions.
                    Box {
                        IconButton(onClick = { sharing = true }, enabled = p != null) { Icon(Icons.Default.Share, "Share") }
                        DropdownMenu(expanded = sharing, onDismissRequest = { sharing = false }) {
                            p?.let { cur ->
                                // What was played in the game and my answer, each marked at its error level.
                                SharePositionItems(
                                    PositionIds.toXgid(cur.position.setup.copy(doubled = cur.position.doubled)),
                                    com.boldblot.backgammonplyground.ui.review.PositionShare.title(cur.position, com.boldblot.backgammonplyground.ui.components.LocalScoreAway.current),
                                    cur.analysis?.let { com.boldblot.backgammonplyground.ui.review.PositionShare.marked(cur.position, it, cur.played, cur.answer) }.orEmpty(),
                                    capture,
                                    analysisLabel = cur.analysis?.shownLabel?.ifBlank { null },
                                    noAnalysis = {
                                        Toast.makeText(context, "Analyzing the position; share again when it is done.", Toast.LENGTH_SHORT).show()
                                        if (!analyzing) analyze()
                                    },
                                ) { sharing = false }
                            }
                        }
                    }
                    // The favourite state for the ⋯ menu's star.
                    val favourite by produceState(false, p?.id, refresh) { value = p?.let { if (inSet) false else app.positions.isFavourite(it.id) } ?: false }
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Play from here…") }, enabled = p != null, leadingIcon = { Icon(Icons.Default.PlayArrow, null) },
                            onClick = { menu = false; p?.position?.let { sp -> app.pendingPractice.value = com.boldblot.backgammonplyground.core.PositionIds.toXgid(sp.setup.copy(doubled = sp.doubled)) } },
                        )
                            if (!inSet) {
                                DropdownMenuItem(
                                    text = { Text("Set my answer") }, enabled = p?.analysis != null,
                                    leadingIcon = { Icon(Icons.Default.Check, null) }, onClick = { menu = false; answering = true },
                                )
                                DropdownMenuItem(text = { Text("Note") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menu = false; noting = true })
                                DropdownMenuItem(text = { Text("Folders") }, leadingIcon = { Icon(Icons.Default.Folder, null) }, onClick = { menu = false; filing = true })
                                DropdownMenuItem(text = { Text("Labels") }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, null) }, onClick = { menu = false; labelling = true })
                                // The star: in Favourites, which keeps it out of Learned.
                                DropdownMenuItem(
                                    text = { Text(if (favourite) "Favourite (on)" else "Favourite") },
                                    leadingIcon = { Icon(if (favourite) Icons.Default.Star else Icons.Default.StarBorder, null) },
                                    onClick = { menu = false; p?.let { cur -> scope.launch { app.positions.setFavourite(cur.id, !favourite); refresh++ } } },
                                )
                            } else DropdownMenuItem(
                                text = { Text("Save to My positions") }, enabled = p != null,
                                leadingIcon = { Icon(Icons.Default.Folder, null) },
                                onClick = { menu = false; savingToMine = true },
                            )
                            // A new position from this one: Analyze Position with it set up; this one stays as it is.
                            if (!inSet) DropdownMenuItem(
                                text = { Text("Modify position") }, enabled = p != null,
                                leadingIcon = { Icon(Icons.Default.Edit, null) },
                                onClick = {
                                    menu = false
                                    p?.let { cur ->
                                        val xgid = PositionIds.toXgid(cur.position.setup.copy(doubled = cur.position.doubled))
                                        com.boldblot.backgammonplyground.AppLog.i("My positions: modify position ${cur.id}, $xgid")
                                        app.pendingAnalyze.value = xgid
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Analyze again") }, enabled = p != null && !analyzing,
                                leadingIcon = { Icon(Icons.Default.Refresh, null) },
                                onClick = { menu = false; reanalyzing = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Settings") },
                                leadingIcon = { Icon(Icons.Default.Settings, null) },
                                onClick = { menu = false; onSettings() },
                            )
                        }
                    }
        }
    }
    Scaffold { padding ->
        val cur = p ?: return@Scaffold
        val sp = cur.position
        val a = cur.analysis
        val colors = boardColorsFor(settings)
        // The selected play's arrows take the colour of its error level, as in the review.
        val arrows = a?.checker?.let { ch ->
            ch.candidates.getOrNull(selected ?: -1)?.let {
                arrowsFor(Player.HUMAN, it.move, ArrowColors.forSeverity(XgRules.severity((ch.bestEquity - it.equity) * factorOf(sp))))
            }
        }.orEmpty()
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            // The play selected, for After (the board after it) and the played / best bar.
            val selMove = a?.checker?.candidates?.getOrNull(selected ?: -1)?.move
            val after = view.after && selMove != null
            val shown = if (after) sp.board.applyMove(Player.HUMAN, selMove!!) else sp.board
            val board: @Composable (Modifier) -> Unit = board@{ m ->
                // The Temperature map's position, or a roll's play, in place of the saved one.
                temp.board()?.let { study ->
                    BoardView(
                        board = study.board, modifier = m, colors = colors, mirrored = settings.mirrorBoard,
                        dice = listOfNotNull(study.dice), cube = study.cube, crawford = study.crawford, crawfordSign = settings.crawfordSign,
                        dmp = study.dmp, pips = listOf(study.board.pipCount(Player.HUMAN), study.board.pipCount(Player.CPU)),
                    )
                    return@board
                }
                BoardView(
                    board = shown, modifier = m, colors = colors, mirrored = settings.mirrorBoard,
                    dice = listOfNotNull(sp.dice?.takeIf { !after }?.let { DiceView(Player.HUMAN, it.highFirst) }),
                    cube = sp.setup.cube, cubeOffered = sp.doubled,
                    pips = listOf(shown.pipCount(Player.HUMAN), shown.pipCount(Player.CPU)),
                    arrows = if (view.arrows) arrows else emptyList(), arrowsAfter = after,
                )
            }
            val topStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
                name = "Opponent",
                score = sp.setup.score.getOrElse(Player.CPU) { 0 },
                oppScore = sp.setup.score.getOrElse(Player.HUMAN) { 0 },
                matchLength = sp.setup.matchLength,
                scoreAway = settings.scoreAway,
                crawford = sp.setup.crawford,
                checker = colors.cpu,
                rim = colors.cpuRim,
                onRoll = false,
                detail = if (sp.setup.matchLength == 0) "Unlimited" else "${sp.setup.matchLength}-point match",
            )
            val bottomStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
                name = settings.playerName.ifBlank { "Player" },
                score = sp.setup.score.getOrElse(Player.HUMAN) { 0 },
                oppScore = sp.setup.score.getOrElse(Player.CPU) { 0 },
                matchLength = sp.setup.matchLength,
                scoreAway = settings.scoreAway,
                crawford = sp.setup.crawford,
                checker = colors.human,
                rim = colors.humanRim,
                onRoll = true,
                detail = cur.entity.source.ifBlank { "Saved position" },
            )
            val favourite by produceState(false, cur.id, refresh) { value = if (inSet) false else app.positions.isFavourite(cur.id) }
            val learned = cur.entity.learnedAt != null
            // The played move and the best (side by side), as in New errors.
            val ch0 = a?.checker
            val playedIdx = cur.played?.move?.let { m -> ch0?.candidates?.indexOfFirst { runCatching { sp.board.applyMove(Player.HUMAN, it.move) == sp.board.applyMove(Player.HUMAN, m) }.getOrDefault(false) } }?.takeIf { it >= 0 }
            val playedErr = playedIdx?.let { i -> ch0?.let { ((it.candidates.first().equity - it.candidates[i].equity) * factorOf(sp)).toFloat() } }
            val playedBest: @Composable () -> Unit = {
                if (settings.showPlayedBest && ch0 != null && ch0.candidates.isNotEmpty()) {
                    val best = ch0.candidates.first()
                    val pc = playedIdx?.let { ch0.candidates[it] }
                    com.boldblot.backgammonplyground.ui.components.PlayedBestBar(
                        playedText = pc?.let { com.boldblot.backgammonplyground.core.MoveNotation.format(sp.board, Player.HUMAN, it.move) } ?: "not known",
                        playedError = playedErr, playedSeverity = playedErr?.let { XgRules.severity(it) } ?: com.boldblot.backgammonplyground.core.Severity.NONE,
                        bestText = com.boldblot.backgammonplyground.core.MoveNotation.format(sp.board, Player.HUMAN, best.move), bestEquity = best.equity.toFloat(),
                        modifier = Modifier.padding(top = 4.dp),
                        onPlayed = playedIdx?.let { i -> { selected = i } }, onBest = { selected = 0 },
                    )
                }
            }
            // ‹ n / N ›, Learned and Delete (a set's position: Save), as New errors' ‹ n / N ›, Keep and Delete.
            val navRow: @Composable () -> Unit = {
                FlowRow(
                    Modifier.fillMaxWidth(), itemVerticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                ) {
                    val at = BrowseList.ids.indexOf(id)
                    if (at >= 0 && onStep != null) Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onStep(BrowseList.ids[at - 1]) }, enabled = at > 0) { Icon(Icons.AutoMirrored.Filled.NavigateBefore, "Previous") }
                        Text("${at + 1} / ${BrowseList.ids.size}", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { onStep(BrowseList.ids[at + 1]) }, enabled = at < BrowseList.ids.size - 1) { Icon(Icons.AutoMirrored.Filled.NavigateNext, "Next") }
                    }
                    if (!inSet) {
                        // Learned: on for the positions in Learned. Turning it on sends the position there (out of the quiz and
                        // the folder counts); turning it off puts it back in My positions, in the folders it was in.
                        FilterChip(
                            selected = learned, enabled = !favourite,
                            onClick = {
                                if (learned) puttingBack = true else {
                                    scope.launch { app.positions.learn(cur.id, settings.learnedKeep); refresh++ }
                                    Toast.makeText(context, "Moved to Learned", Toast.LENGTH_SHORT).show()
                                }
                            },
                            leadingIcon = { Icon(Icons.Default.TaskAlt, null, Modifier.size(18.dp)) },
                            label = { Text("Learned", maxLines = 1, softWrap = false) },
                        )
                        // A bare trash bin (asked first), so the row stays on one line even with long counts.
                        IconButton(onClick = { removing = true }) { Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else androidx.compose.material3.AssistChip(
                        onClick = { savingToMine = true }, label = { Text("Save") },
                        leadingIcon = { Icon(Icons.Default.BookmarkAdd, null, Modifier.size(androidx.compose.material3.AssistChipDefaults.IconSize)) },
                    )
                }
            }
            val viewChips: @Composable () -> Unit = {
                ReviewViewChips(view, selMove != null, { view = it }, null, Modifier.fillMaxWidth().padding(bottom = 4.dp), onDeepDive = ::dive, extra = if (inSet) null else ({ FoldersButton(app, cur.id, refresh, onFolder) }))
            }
            // The details, in New errors' order: what was played, the context, the analysis; then what My positions adds.
            val details: @Composable () -> Unit = {
                // As New errors' "You: …": the move played and its error first.
                if (cur.played != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Played: ${answerText(sp, cur.played!!)}" + (sp.dice?.let { "  ($it)" } ?: ""), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (playedErr != null) com.boldblot.backgammonplyground.ui.components.SeverityBadge(XgRules.severity(playedErr), playedErr, factor = factorOf(sp))
                }
                ContextText(sp, colors, style = MaterialTheme.typography.labelMedium)
                Text(
                    listOfNotNull(cur.entity.source.ifBlank { null }, a?.label?.ifBlank { null }).joinToString(" · "),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                /** A tap on a play's line shows it on the board (selected in the analysis), as a tap in the list does. */
                fun show(m: Move?) {
                    val ch = a?.checker ?: return
                    val target = m?.let { sp.board.applyMove(Player.HUMAN, it) } ?: return
                    val i = ch.candidates.indexOfFirst { sp.board.applyMove(Player.HUMAN, it.move) == target }
                    if (i >= 0) selected = i else Toast.makeText(context, "That play is not in the analysis.", Toast.LENGTH_SHORT).show()
                }
                cur.entity.lastRight?.let {
                    Text(
                        "Last quiz answer: " + (cur.lastAnswer?.let { answerText(sp, it) + " · " } ?: "") + lastQuizText(cur) + lastAnswerErrorText(cur, LocalErrorUnit.current),
                        style = MaterialTheme.typography.bodyMedium, color = verdictColor(lastVerdict(cur)),
                        modifier = Modifier.padding(top = 2.dp).clickable(enabled = cur.lastAnswer?.move != null) { show(cur.lastAnswer?.move) },
                    )
                }
                if (cur.entity.quizRight + cur.entity.quizWrong + cur.entity.quizNeutral > 0) {
                    Text(androidx.compose.ui.text.buildAnnotatedString { append("Quiz answers: "); append(quizRecord(cur, balance = isLandscape())) }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (cur.entity.note.isNotBlank()) Text(cur.entity.note, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                if (favourite) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                    Icon(Icons.Default.Star, "Favourite", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(" Favourite", style = MaterialTheme.typography.labelMedium)
                }
                LabelTags(settings.visible(cur.labels), Modifier.padding(bottom = 4.dp)) { labelling = true }
                // Analyzing (opened unanalyzed, again, deeper): a small row; the analysis stays.
                if (analyzing) Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("  Analyzing…", style = MaterialTheme.typography.labelMedium)
                }
                when {
                    a?.checker != null -> {
                        if (a.checker.candidates.isEmpty()) Text("No legal move with this roll.")
                        fun indexOf(m: Move) = a.checker.candidates.indexOfFirst { sp.board.applyMove(Player.HUMAN, it.move) == sp.board.applyMove(Player.HUMAN, m) }
                        val mine = cur.answer?.move?.let(::indexOf)
                        val played = cur.played?.move?.let(::indexOf)
                        CandidateList(
                            board = sp.board, player = Player.HUMAN, analysis = a.checker, factor = factorOf(sp),
                            highlightIndex = played?.takeIf { it >= 0 }, maxRows = 10, selectedIndex = selected, detailed = true,
                            moverColor = colors.human, opponentColor = colors.cpu, moverRim = colors.humanRim, opponentRim = colors.cpuRim, onSelect = { i, _ -> selected = if (selected == i) null else i },
                            checkIndex = mine?.takeIf { it >= 0 }, playedLabel = "played",
                            onDeepen = { _, c ->
                                if (c.plies == a.checker.candidates.first().plies) Toast.makeText(context, "That play is already searched to full depth.", Toast.LENGTH_SHORT).show()
                                else if (!analyzing) {
                                    analyzing = true
                                    scope.launch {
                                        runCatching {
                                            val new = deepenMove(app, null, sp.board, Player.HUMAN, sp.ctx(), sp.dice!!, a.checker, c.move, settings.cubeDepth(sp.setup.matchLength > 0).code)
                                            val pa = a.copy(checker = new)
                                            if (setId != null) app.sets.setAnalysis(cur.id, pa) else app.positions.setAnalysis(cur.id, pa)
                                        }.onFailure { Toast.makeText(context, "Analysis failed: ${it.message}", Toast.LENGTH_LONG).show() }
                                        analyzing = false
                                        refresh++
                                    }
                                }
                            },
                        )
                    }
                    a?.cube != null -> CubeTable(a.cube, if (sp.doubled) DecisionKind.TAKE else null, factorOf(sp), sp.beavers, mine = cur.answer?.cube, played = cur.played?.cube, colors = colors, rollerHuman = !sp.doubled, mineAnswer = cur.answer?.expect, playedAnswer = cur.played?.expect, situation = CubeSituation(sp.board, sp.ctx()))
                }
                Spacer(Modifier.height(6.dp))
                // What was played in the game (set by hand when the position came without it).
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Played in the game: " + (cur.played?.let { answerWithError(sp, a, it, LocalErrorUnit.current) } ?: "not known"),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).clickable(enabled = cur.played?.move != null) { show(cur.played?.move) },
                    )
                    if (!inSet) TextButton(onClick = { settingPlayed = true }) { Text(if (cur.played == null) "Set" else "Change") }
                }
                cur.answer?.let { Text("★ My answer: ${answerText(sp, it)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp)) }
            }
            if (maxWidth > maxHeight) {
                // Landscape: the top row and the view chips stay; played / best and the details scroll; the board takes
                // the rest, with ‹ n / N ›, Learned and Delete under it.
                val sideWidth = minOf(440.dp, maxWidth * 0.48f)
                Row(Modifier.fillMaxSize().padding(6.dp)) {
                    Column(Modifier.width(sideWidth).fillMaxHeight()) {
                        if (temp.isOpen) TempMapPanel(temp, settings, Modifier.fillMaxSize()) else {
                            topRow()
                            viewChips()
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { playedBest(); details() }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                            top = topStrip, bottom = bottomStrip,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            capture = capture, showStrips = true, board = board,
                        )
                        navRow()
                    }
                }
            } else {
                // Portrait: everything under the board scrolls together.
                Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                    topRow()
                    com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                        top = topStrip, bottom = bottomStrip,
                        modifier = Modifier.fillMaxWidth(),
                        capture = capture, showStrips = true, board = board,
                    )
                    if (temp.isOpen) TempMapPanel(temp, settings, Modifier.weight(1f).fillMaxWidth())
                    else Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        playedBest(); navRow(); viewChips(); details()
                    }
                }
            }
        }
        if (noting) {
            NoteDialog(cur.entity.note) { note ->
                noting = false
                if (note != null) scope.launch { app.positions.setNote(cur.id, note); refresh++ }
            }
        }
        if (answering && a != null) {
            AnswerDialog(sp, a.checker, cur.answer, onDismiss = { answering = false }) { ans ->
                answering = false
                scope.launch { app.positions.setAnswer(cur.id, ans); p = app.positions.position(cur.id); refresh++; deepen(ans) }
            }
        }
        if (settingPlayed) {
            AnswerDialog(
                sp, a?.checker, cur.played, onDismiss = { settingPlayed = false },
                title = "Played in the game", help = "What was played in the game this position comes from, for reference.",
                clearLabel = "Not known",
            ) { ans ->
                settingPlayed = false
                scope.launch { app.positions.setPlayed(cur.id, ans); p = app.positions.position(cur.id); refresh++; deepen(ans) }
            }
        }
        if (puttingBack) {
            PutBackDialog(1, onDismiss = { puttingBack = false }) { reset ->
                puttingBack = false
                scope.launch { app.positions.unlearn(listOf(cur.id), reset); refresh++ }
                Toast.makeText(context, "Back in My positions", Toast.LENGTH_SHORT).show()
            }
        }
        if (filing) {
            CategoriesDialog(app, initial = null, positionId = cur.id, onDismiss = { filing = false }) { ids, _ ->
                filing = false
                scope.launch { app.positions.setCategories(cur.id, ids) }
            }
        }
        if (labelling) {
            LabelsDialog(settings.labelKeys, settings.visible(cur.labels), onDismiss = { labelling = false }) { chosen ->
                labelling = false
                // Labels turned off in Settings stay on the position, hidden.
                val hidden = cur.labels - settings.labelKeys.toSet()
                scope.launch { app.positions.setLabels(cur.id, chosen + hidden); refresh++ }
            }
        }
        if (reanalyzing) {
            ReanalyzeDialog(settings, gameNumber = null, onDismiss = { reanalyzing = false }, match = (p?.position?.ctx()?.matchLength ?: 0) > 0,
                showChecker = p?.position?.isChecker != false, showCube = p?.position?.isChecker != true, onStart = { reanalyzing = false; analyze(it) })
        }
        if (savingToMine) SaveToPositionsDialog(app, sp, "Set: ${cur.entity.source}", played = cur.played, analysis = cur.analysis) { savingToMine = false }
        if (removing) {
            AlertDialog(
                onDismissRequest = { removing = false },
                title = { Text("Remove this position?") },
                text = { Text("It leaves My positions and all its folders.") },
                confirmButton = { TextButton(onClick = { removing = false; scope.launch { app.positions.remove(cur.id); onBack() } }) { Text("Remove") } },
                dismissButton = { TextButton(onClick = { removing = false }) { Text("Cancel") } },
            )
        }
    }
}

@Composable
private fun NoteDialog(initial: String, onDone: (String?) -> Unit) {
    var note by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = { Text("Note") },
        text = {
            OutlinedTextField(
                value = note, onValueChange = { note = it.take(500) }, minLines = 3,
                label = { Text("Why you saved it, or where the answer comes from") }, modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = { TextButton(onClick = { onDone(note) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = { onDone(null) }) { Text("Cancel") } },
    )
}

/**
 * The player's own right answer: a cube action, or a play (the engine's candidates first, then
 * every other legal play). "Engine's best" clears it.
 */
@Composable
private fun AnswerDialog(
    p: StudyPosition, checker: com.boldblot.backgammonplyground.core.CheckerAnalysis?, current: MyAnswer?,
    onDismiss: () -> Unit,
    title: String = "My answer",
    help: String = "The quiz counts your answer as the right one. Add a note to say where it comes from.",
    /** The button that clears it. */
    clearLabel: String = "Engine's best",
    onSet: (MyAnswer?) -> Unit,
) {
    val plays = remember(p) {
        val dice = p.dice ?: return@remember emptyList()
        val listed = checker?.candidates?.map { it.move }.orEmpty()
        val seen = listed.map { p.board.applyMove(Player.HUMAN, it) }.toMutableSet()
        listed + MoveGenerator.legalMoves(p.board, Player.HUMAN, dice.d1, dice.d2).filter { seen.add(p.board.applyMove(Player.HUMAN, it)) }
    }
    var pickedMove by remember { mutableStateOf(current?.move) }
    var pickedCube by remember { mutableStateOf(current?.takeIf { it.cube != null }) }
    AdaptiveOptionDialog(
        title = title,
        onDismiss = onDismiss,
        tertiary = if (current != null) DialogAction("Cancel", onClick = onDismiss) else null,
        secondary = if (current != null) DialogAction(clearLabel, onClick = { onSet(null) }) else DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction(
            "Set",
            enabled = pickedMove != null || pickedCube != null,
            onClick = { onSet(if (p.dice != null) pickedMove?.let { MyAnswer(move = it) } else pickedCube) },
        ),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            leftWeight = 1.3f,
            rightWeight = 0.9f,
            left = {
                if (p.dice != null) {
                    plays.forEachIndexed { i, m ->
                        val picked = pickedMove?.let { p.board.applyMove(Player.HUMAN, it) == p.board.applyMove(Player.HUMAN, m) } == true
                        val eqText = checker?.candidates?.getOrNull(i)?.takeIf { i < (checker.candidates.size) }?.let { "  ${fmt(it.equity.toDouble(), 3)}" } ?: ""
                        Row(Modifier.fillMaxWidth().clickable { pickedMove = m }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = picked, onClick = { pickedMove = m })
                            Text(MoveNotation.format(p.board, Player.HUMAN, m) + eqText)
                        }
                        if (checker != null && i == checker.candidates.size - 1 && plays.size > checker.candidates.size) {
                            Text("Other plays", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                } else {
                    // The whole decision when on roll (No double, Double/take, Double/pass), as in Analyze Position.
                    cubeAnswerChoices(p).forEach { k ->
                        Row(Modifier.fillMaxWidth().clickable { pickedCube = k }, verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = pickedCube == k, onClick = { pickedCube = k })
                            Text(answerText(p, k))
                        }
                    }
                }
            },
            right = {
                Text(
                    help,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = if (isLandscape) 4.dp else 8.dp),
                )
            },
        )
    }
}

/**
 * Categories to tick (with "New category…"), for saving a position ([initial] ids) or changing a
 * saved one's ([positionId]); with [withNote] also a note. Gives the ticked ids and the note.
 */
@Composable
private fun CategoriesDialog(
    app: PlyGroundApp, initial: Set<Long>?, positionId: Long?, withNote: Boolean = false, title: String = "Folders",
    /** A folder not offered (the one the positions are moved or copied from). */
    exclude: Long? = null,
    onDismiss: () -> Unit, onDone: (Set<Long>, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var cats by remember { mutableStateOf<List<CategoryCount>>(emptyList()) }
    var chosen by remember { mutableStateOf(initial ?: emptySet()) }
    var newName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        cats = app.positions.categories()
        if (positionId != null) chosen = app.positions.categoriesOf(positionId).toSet()
    }
    val visibleCats = remember(cats, exclude) { cats.filter { it.id != exclude } }
    AdaptiveOptionDialog(
        title = title,
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction(if (withNote) "Save" else "OK") {
            // A name typed but not added with + is a folder wanted too.
            val n = newName.trim()
            if (n.isEmpty()) onDone(chosen, note) else scope.launch {
                val id = app.positions.categories().firstOrNull { it.name.equals(n, ignoreCase = true) }?.id ?: app.positions.createCategory(n)
                newName = ""
                onDone(chosen + id, note)
            }
        },
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            leftWeight = 1.1f,
            rightWeight = 0.9f,
            left = {
                if (isLandscape && visibleCats.size > 1) {
                    visibleCats.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { c ->
                                Box(Modifier.weight(1f)) {
                                    CheckRow(c.name, c.id in chosen) {
                                        focus.clearFocus()
                                        chosen = if (c.id in chosen) chosen - c.id else chosen + c.id
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else {
                    visibleCats.forEach { c ->
                        CheckRow(c.name, c.id in chosen) {
                            focus.clearFocus()
                            chosen = if (c.id in chosen) chosen - c.id else chosen + c.id
                        }
                    }
                }
            },
            right = {
                Row(
                    Modifier.fillMaxWidth().padding(top = if (isLandscape) 0.dp else 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = newName, onValueChange = { newName = it.take(40) }, singleLine = true,
                        label = { Text("New folder") }, modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = {
                        val n = newName.trim()
                        if (n.isNotEmpty()) scope.launch {
                            val id = cats.firstOrNull { it.name.equals(n, ignoreCase = true) }?.id ?: app.positions.createCategory(n)
                            cats = app.positions.categories()
                            chosen = chosen + id
                            newName = ""
                        }
                    }, enabled = newName.isNotBlank()) { Icon(Icons.Default.Add, "Add folder") }
                }
                if (withNote) {
                    OutlinedTextField(
                        value = note, onValueChange = { note = it.take(500) }, minLines = 2,
                        label = { Text("Note (optional)") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            },
        )
    }
}

/**
 * "Save to My positions" for [position] (null: nothing to save): pick categories and a note; the
 * position is analyzed at the depths in Settings once saved.
 */
@Composable
fun SaveToPositionsDialog(
    app: PlyGroundApp, position: StudyPosition, source: String,
    /** The decision's labels from its game (error size, whose it was); null = from the position. */
    labels: Set<String>? = null,
    /** What was played in the game. */
    played: MyAnswer? = null,
    /** Called once the position is saved (before its analysis). */
    onSaved: () -> Unit = {},
    /** The position's analysis when it has one (a set's): kept, instead of analyzing it again. */
    analysis: com.boldblot.backgammonplyground.core.PositionAnalysis? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    CategoriesDialog(app, initial = emptySet(), positionId = null, withNote = true, title = "Save to My positions", onDismiss = onDismiss) { ids, note ->
        onDismiss()
        app.appScope.launch {
            val id = app.positions.save(position, source, note, ids, analysis = analysis, labels = labels, played = played)
            val saved = id != com.boldblot.backgammonplyground.data.PositionsRepository.NOT_SAVED
            val text = if (saved) "Saved to My positions"
            else com.boldblot.backgammonplyground.data.PositionsRepository.fullText(app.settings.settings.first().positionsMax)
            withContext(Dispatchers.Main) { Toast.makeText(context, text, if (saved) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show() }
            if (!saved) return@launch
            onSaved()
            if (analysis != null) return@launch
            val s = app.settings.settings.first()
            runCatching { analyzePosition(app, position, s) }.onSuccess { app.positions.setAnalysis(id, it) }
        }
    }
}

/** Saves all of [positions] (a set's) to My positions, in the folders picked, with the analyses they have. */
@Composable
fun SaveAllToPositionsDialog(app: PlyGroundApp, positions: List<SavedPosition>, source: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    CategoriesDialog(app, initial = emptySet(), positionId = null, title = "Save ${positions.size} to My positions", onDismiss = onDismiss) { ids, _ ->
        onDismiss()
        app.appScope.launch {
            val refused = positions.count {
                app.positions.save(it.position, source, "", ids, analysis = it.analysis, played = it.played) ==
                    com.boldblot.backgammonplyground.data.PositionsRepository.NOT_SAVED
            }
            val text = if (refused == 0) "Saved ${positions.size} to My positions"
            else "Saved ${positions.size - refused}. " +
                com.boldblot.backgammonplyground.data.PositionsRepository.fullText(app.settings.settings.first().positionsMax)
            withContext(Dispatchers.Main) { Toast.makeText(context, text, if (refused == 0) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show() }
        }
    }
}

// ---- quiz --------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(vm: QuizViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit = {}, onSettings: () -> Unit = {}, /** Opens My positions filtered by a label. */ onLabel: (String) -> Unit = {}) {
    val st by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(st.lastRemoved) {
        val d = st.lastRemoved ?: return@LaunchedEffect
        // Undo stays up for 5 seconds (a snackbar with an action would otherwise wait for a tap).
        val r = kotlinx.coroutines.withTimeoutOrNull(5_000) {
            snackbar.showSnackbar("Deleted from My positions", actionLabel = "Undo", withDismissAction = true, duration = androidx.compose.material3.SnackbarDuration.Indefinite)
        }
        if (r == SnackbarResult.ActionPerformed) vm.undoDelete(d)
    }
    val name = if (st.setQuiz) (if (st.friend) "Set quiz · friend" else "Set quiz")
        else if (st.detached) (if (st.friend) "Game quiz · friend" else "Game quiz")
        else if (st.timeLimitMs > 0) (if (st.friend) "Timed quiz · friend" else "Timed quiz") else if (st.friend) "Quiz a friend" else "Quiz"
    val title = if (st.finished || st.total == 0) name else "$name · ${st.history.size + 1}"
    // In landscape the title goes into the side panel, so the board has the whole height and sits in the middle.
    val landscape = LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    val playing = !st.loading && st.total > 0 && !st.finished
    // Leaving a quiz under way (the system's back, or the arrow) asks first.
    var leaving by remember { mutableStateOf(false) }
    val asks = playing && st.answered > 0
    val back = { if (asks) leaving = true else onBack() }
    BackHandler(enabled = asks && !leaving) { leaving = true }
    // A timed quiz's clock runs while the card is on the screen to be answered: not with the app in the background, in
    // Settings (this screen is then gone), at "Leave the quiz?" or while an answered card is browsed.
    val ticking = playing && st.timeLimitMs > 0 && st.timeLeftMs > 0 && st.result == null && !st.busy && st.viewing == null && !leaving
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(ticking, st.current?.id) {
        if (ticking) lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            var last = android.os.SystemClock.elapsedRealtime()
            while (true) {
                kotlinx.coroutines.delay(100)
                val now = android.os.SystemClock.elapsedRealtime()
                vm.tick(now - last)
                last = now
            }
        }
    }
    // An untimed quiz keeps the time each answer took, for spaced repetition: the same conditions, and not in the background.
    val thinking = playing && st.timeLimitMs <= 0 && st.result == null && !st.busy && st.viewing == null && !leaving
    LaunchedEffect(thinking, st.current?.id) {
        if (thinking) lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            var last = android.os.SystemClock.elapsedRealtime()
            while (true) {
                kotlinx.coroutines.delay(200)
                val now = android.os.SystemClock.elapsedRealtime()
                vm.think(now - last)
                last = now
            }
        }
    }
    if (leaving) AlertDialog(
        onDismissRequest = { leaving = false },
        title = { Text("Leave the quiz?") },
        text = {
            Text(
                "${st.queue.size - if (st.result != null) 1 else 0} of ${st.total} positions are left. " +
                    if (st.friend || st.unrecorded) "Nothing is saved in this quiz." else if (st.setQuiz) "The set keeps the answers so far (they are not in the statistics)." else if (st.detached) "The answers count in the statistics; the positions are not changed." else "The answers so far are kept.",
            )
        },
        confirmButton = { TextButton(onClick = { leaving = false; onBack() }) { Text("Leave") } },
        dismissButton = { TextButton(onClick = { leaving = false }) { Text("Stay") } },
    )
    // Finish: ends the quiz early with its summary.
    val finish: @Composable () -> Unit = { if (playing && st.answered > 0) FilterChip(selected = false, onClick = vm::finish, label = { Text("Finish") }) }
    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
            Title(title)
            Spacer(Modifier.weight(1f))
            finish()
            IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
        }
    }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (!landscape) TopAppBar(
                title = { Title(title) },
                navigationIcon = { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = { finish(); IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") } },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (landscape && !playing) Box(Modifier.align(Alignment.TopStart)) { header() }
            Box(Modifier.fillMaxSize().padding(top = if (landscape && !playing) 48.dp else 0.dp)) {
                when {
                    st.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    st.total == 0 -> Text("No positions to ask.", Modifier.padding(24.dp))
                    st.finished -> QuizSummary(st, vm, onBack, onOpen, onLabel)
                    else -> QuizContent(st, vm, header.takeIf { landscape })
                }
            }
        }
    }
}

@Composable
private fun QuizSummary(st: QuizState, vm: QuizViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit, onLabel: (String) -> Unit) {
    // A learned position tapped in the list below, to put back.
    var puttingBack by remember { mutableStateOf<Long?>(null) }
    puttingBack?.let { id ->
        PutBackDialog(1, onDismiss = { puttingBack = null }) { reset -> puttingBack = null; vm.putBack(id, reset) }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Done", style = MaterialTheme.typography.titleLarge)
        if (st.setQuiz) Text("Set quiz${st.gameTitle?.let { ": $it" } ?: ""}. " + if (st.friend) "Nothing was saved." else "The set keeps the last answers; they are not in the statistics.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else if (st.detached) Text("Game quiz${st.gameTitle?.let { ": $it" } ?: ""}. " + if (st.friend) "Nothing was saved." else "The answers are in the statistics.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else if (st.friend) Text("Quiz a friend: nothing was saved.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else if (st.unrecorded) Text("Results not included: nothing was saved.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "${st.total} position${if (st.total == 1) "" else "s"}, ${st.answered} answer${if (st.answered == 1) "" else "s"}" +
                if (st.stoppedEarly) " (finished early)." else ".",
        )
        Text(
            "Right: ${st.right} of ${st.answered}" +
                (if (st.neutral > 0) " · neutral: ${st.neutral} · missed: ${st.answered - st.right - st.neutral}" else "") +
                (if (st.repeats > 0) " · ${st.repeats} repeat${if (st.repeats == 1) "" else "s"}" else ""),
        )
        if (st.timedOut > 0) Text("Timed out: ${st.timedOut}")
        // Cards that ran out have no play to value.
        val valued = st.answered - st.timedOut
        if (valued > 0) {
            // Beside it, what the original decisions (played in the game) lost on the same cards, where known.
            val original = st.history.filter { !it.result.practice }.mapNotNull { c -> c.position.played?.let { answerError(c.position.position, c.result.analysis, it) }?.div(factorOf(c.position.position)) }
            Text(
                "Average error: ${errWithUnit(st.totalError.toDouble() / valued, LocalErrorUnit.current)}" +
                    if (original.isNotEmpty()) " · original decisions: ${errWithUnit(original.average(), LocalErrorUnit.current)}" + (if (original.size < st.answered) " (${original.size} known)" else "") else "",
            )
        }
        val manual = st.deleted - st.learned
        // The Learned chip always moves a position to Learned; the balance threshold may delete it instead (Settings).
        val byHand = st.history.count { it.result.learnedByHand }
        val moved = if (st.settings.quizLearned) st.learned else byHand
        if (moved > 0) Text("Moved to Learned: $moved")
        if (st.learned - moved > 0) Text("Learned and deleted: ${st.learned - moved}")
        if (manual > 0) Text("Deleted: $manual")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Repeat: the same cards; Another: as many new ones with the same settings, while there are some.
            Button(onClick = vm::repeat) { Text("Repeat") }
            val more = remember(st.history) { vm.anotherCount() }
            if (more > 0) Button(onClick = vm::another) { Text("Another $more") }
            OutlinedButton(onClick = onBack) { Text("Done") }
        }
        QuizResults(st, vm.app, onOpen, onLabel)
        // The quiz's positions, as a folder lists them (the last answer to each; deleted ones left out).
        val cards = st.history.reversed().distinctBy { it.position.id }.reversed().filter { !it.result.deleted && it.result.removed == null }
        if (cards.isNotEmpty()) {
            Text("Positions in this quiz", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            cards.forEach { c -> PositionRow(c.position, st.settings, quizAnswer = c.result.verdict) { if (!st.detached) onOpen(c.position.id) } }
        }
        // The positions that went to Learned in this quiz: tap one to put it back in My positions.
        val learned = st.history.reversed().distinctBy { it.position.id }.reversed()
            .filter { it.result.deleted && it.result.removed == null && (it.result.learnedByHand || st.settings.quizLearned) }
        if (learned.isNotEmpty()) {
            Text("Learned", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            Text("Tap one to put it back in My positions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            learned.forEach { c -> PositionRow(c.position, st.settings, quizAnswer = c.result.verdict) { puttingBack = c.position.id } }
        }
    }
}

@Composable
private fun QuizContent(st: QuizState, vm: QuizViewModel, header: (@Composable () -> Unit)? = null) {
    // The arrows can show an answered card again (view only).
    val past = st.viewing?.let { st.history.getOrNull(it) }
    val sp = past?.position ?: st.current ?: return
    val p = sp.position
    val r = past?.result ?: st.result
    val own = boardColorsFor(st.settings)
    // Game quiz, the opponent's decision: turned with the game's colours, turned in mine, or from the top as in the
    // game (a take or pass is always turned: the board only offers the cube from its top half).
    val their = st.viewOf(sp)?.let { if (it == TheirView.TOP && p.doubled) TheirView.COLOUR else it }
    val top = their == TheirView.TOP
    val side = if (top) Player.CPU else Player.HUMAN
    val theirColors = own.copy(human = own.cpu, humanRim = own.cpuRim, cpu = own.human, cpuRim = own.humanRim, humanPip = own.cpuPip, cpuPip = own.humanPip)
    // The board's colours, and those of the decider's own view (the score line, the cube table).
    val colors = if (their == TheirView.COLOUR) theirColors else own
    val deciderColors = if (their == TheirView.COLOUR || top) theirColors else own
    fun turn(i: Int) = if (top && i in 0..23) 23 - i else i
    val capture = rememberBoardCapture()
    val checker = r?.analysis?.checker
    val picked = st.candidate?.let { checker?.candidates?.getOrNull(it) }
    // After an answer: the position after the play picked in the list (or the answer), or the position itself.
    val afterMove = if (r != null && st.view.after) (picked?.move ?: r.move) else null
    val arrows = if (r == null || !st.view.arrows) emptyList() else if (picked != null && checker != null) {
        arrowsFor(side, picked.move, ArrowColors.forSeverity(XgRules.severity((checker.bestEquity - picked.equity) * r.factor)))
    } else buildList {
        val right = when {
            r.mine != null -> sp.answer?.move
            else -> r.bestMove
        }
        right?.let { addAll(arrowsFor(side, it, ArrowColors.best)) }
        val played = r.move
        if (played != null) {
            val playedBoard = p.board.applyMoveOrNull(Player.HUMAN, played)
            val rightBoard = right?.let { p.board.applyMoveOrNull(Player.HUMAN, it) }
            if (right == null || playedBoard != rightBoard) {
                addAll(arrowsFor(side, played, ArrowColors.forSeverity(r.severity.takeIf { it != Severity.NONE } ?: Severity.INACCURACY)))
            }
        }
    }
    val interactive = r == null && !st.busy && p.dice != null
    val diceOrder = if (past != null) p.dice?.highFirst ?: emptyList() else st.diceOrder
    val board: @Composable (Modifier) -> Unit = { m ->
        val decider = when {
            afterMove != null -> p.board.applyMoveOrNull(Player.HUMAN, afterMove) ?: p.board
            r != null -> p.board
            else -> st.board
        }
        // From the top: the sides change places, and the decider's points count from the other end.
        val shown = if (top) com.boldblot.backgammonplyground.core.Board.fromSides(IntArray(25) { decider.count(Player.CPU, it) }, IntArray(25) { decider.count(Player.HUMAN, it) }) else decider
        val cube = p.setup.cube.let { c -> if (top && c.owner != -1) c.copy(owner = Player.other(c.owner)) else c }
        BoardView(
            board = shown, modifier = m, colors = colors, mirrored = st.settings.mirrorBoard != (past?.flipped ?: st.flipped),
            dice = listOfNotNull(p.dice?.takeIf { afterMove == null }?.let { DiceView(side, diceOrder, if (r != null) diceOrder.map { 0f } else st.diceDim, error = st.diceError) }),
            cube = cube, cubeOffered = p.doubled,
            crawford = p.setup.crawford, crawfordSign = st.settings.crawfordSign,
            dmp = com.boldblot.backgammonplyground.core.Scoring.isDmp(p.setup.matchLength, p.setup.score, p.setup.crawford),
            movable = if (interactive) st.movable.mapTo(LinkedHashSet()) { turn(it) } else emptySet(),
            pips = listOf(shown.pipCount(Player.HUMAN), shown.pipCount(Player.CPU)),
            arrows = arrows, arrowsAfter = afterMove != null, dragPlayer = side,
            onTap = if (interactive) { t -> vm.tap(turn(t)) } else null, onDrag = if (interactive) { f, t -> vm.drag(turn(f), turn(t)) } else null,
            // Once answered, a tap on the dice (or where they would be) goes to the next card.
            onDiceTap = if (interactive || (r != null && !st.busy)) vm::tapDice else null,
        )
    }
    // [wide]: landscape, beside the board (Undo and Done as chips there, as in a game).
    val panelImpl: @Composable (wide: Boolean) -> Unit = { wide ->
        if (st.timeLimitMs > 0 && r == null && past == null) TimeLeft(st.timeLeftMs, st.timeLimitMs)
        ContextText(p, deciderColors, style = MaterialTheme.typography.titleSmall)
        // A set's card: its line (number, who decides, score) is its note, shown below; here the set's name.
        if (st.setQuiz) Text(
            "Set: ${sp.entity.source}",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        else if (st.detached) Text(
            (if (sp.id in st.theirs) "The opponent's decision" else "My decision") + " · ${sp.entity.source}",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Back and forth through the cards answered this round (above the answer, so they stay in one place).
        if (st.history.isNotEmpty()) {
            val at = st.viewing ?: st.history.size
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = vm::back, enabled = at > 0) { Icon(Icons.AutoMirrored.Filled.NavigateBefore, "Previous card") }
                Text(
                    if (st.viewing != null) "Card ${at + 1} of ${st.history.size} answered" else "Answered cards: ${st.history.size}",
                    style = MaterialTheme.typography.labelMedium,
                )
                IconButton(onClick = vm::forward, enabled = st.viewing != null) { Icon(Icons.AutoMirrored.Filled.NavigateNext, "Next card") }
                if (st.viewing != null) androidx.compose.material3.AssistChip(
                    onClick = { repeat(st.history.size) { vm.forward() } }, label = { Text("Back to Quiz", maxLines = 1) },
                    colors = com.boldblot.backgammonplyground.ui.components.negativeChipColors(), border = null,
                )
            }
        }
        // The position's labels, after the answer (some, like Blunder, would give it away).
        if (r != null && st.settings.quizLabels) LabelTags(st.settings.visible(sp.labels), Modifier.padding(vertical = 4.dp))
        if (sp.entity.note.isNotBlank() && r != null) Text(sp.entity.note, style = MaterialTheme.typography.bodySmall)
        when {
            st.busy -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Text("  Analyzing…")
                if (st.slow) TextButton(onClick = vm::stopWaiting) { Text("Stop") }
            }
            r != null -> QuizResultCard(st, sp, r, vm, capture, readOnly = past != null, colors = deciderColors)
            // Undo and Done as chips in both orientations, as in a game, centred in the panel.
            p.dice != null -> Box(Modifier.fillMaxWidth().padding(vertical = if (wide) 2.dp else 6.dp), contentAlignment = Alignment.Center) {
                com.boldblot.backgammonplyground.ui.components.MoveChips(
                    canUndo = st.steps.isNotEmpty(), canDone = st.moveComplete, onUndo = vm::undo, onDone = vm::done,
                )
            }
            p.doubled && st.firstCube != null -> Column(Modifier.padding(vertical = 6.dp)) {
                Text("You: ${cubeLabel(st.firstCube)}. Was the opponent's double right?", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { vm.answerDoubleClaim(true) }) { Text("Yes, a double") }
                    FilledTonalButton(onClick = { vm.answerDoubleClaim(false) }) { Text("No, not a double") }
                }
            }
            p.doubled -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                cubeActions(p).forEach { k -> FilledTonalButton(onClick = { vm.answerCube(k) }) { Text(cubeLabel(k)) } }
            }
            else -> FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
                // Settings → Quiz: the full decision, or the cube action alone (with Too good).
                when (st.settings.quizMyCube) {
                    com.boldblot.backgammonplyground.data.QuizMyCube.FULL ->
                        CubeAnswer.entries.forEach { c -> FilledTonalButton(onClick = { vm.answerCube(c) }) { Text(c.label) } }
                    com.boldblot.backgammonplyground.data.QuizMyCube.THREE -> {
                        FilledTonalButton(onClick = { vm.answerCube(CubeAnswer.NO_DOUBLE) }) { Text("No double") }
                        FilledTonalButton(onClick = { vm.answerCube(CubeAnswer.DOUBLE_TAKE, partial = true) }) { Text("Double") }
                        FilledTonalButton(onClick = { vm.answerCube(CubeAnswer.TOO_GOOD) }) { Text("Too good") }
                    }
                    com.boldblot.backgammonplyground.data.QuizMyCube.TWO -> {
                        FilledTonalButton(onClick = { vm.answerCube(CubeAnswer.NO_DOUBLE, partial = true) }) { Text("No double") }
                        FilledTonalButton(onClick = { vm.answerCube(CubeAnswer.DOUBLE_TAKE, partial = true) }) { Text("Double") }
                    }
                }
            }
        }
        st.message?.let {
            Text(
                it, color = if (it.startsWith("Analysis failed")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.clickable(onClick = vm::dismissMessage),
            )
        }
        Text(
            "${st.queue.size - if (r != null) 1 else 0} left · right ${st.right} of ${st.answered}" +
                (if (st.neutral > 0) " · neutral ${st.neutral}" else "") +
                (if (!st.countRepeats && st.repeats > 0) " · ${st.repeats} repeat${if (st.repeats == 1) "" else "s"}" else ""),
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp),
        )
    }
    // Keep result-card dialogs and menus alive when the panel moves between landscape and portrait.
    val currentPanel by rememberUpdatedState(panelImpl)
    val panel = remember { movableContentOf { wide: Boolean -> currentPanel(wide) } }
    val quizBottomName = if (sp.id in st.theirs) "Opponent" else st.settings.playerName.ifBlank { "Player" }
    val quizTopName = if (sp.id in st.theirs) st.settings.playerName.ifBlank { "Player" } else "Opponent"
    val quizTopStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = if (top) quizBottomName else quizTopName,
        score = p.setup.score.getOrElse(if (top) Player.HUMAN else Player.CPU) { 0 },
        oppScore = p.setup.score.getOrElse(if (top) Player.CPU else Player.HUMAN) { 0 },
        matchLength = p.setup.matchLength,
        scoreAway = st.settings.scoreAway,
        crawford = p.setup.crawford,
        checker = colors.cpu,
        rim = colors.cpuRim,
        onRoll = top,
        detail = sp.entity.source.ifBlank { "Quiz" },
    )
    val quizBottomStrip = com.boldblot.backgammonplyground.ui.board.playerStripInfo(
        name = if (top) quizTopName else quizBottomName,
        score = p.setup.score.getOrElse(if (top) Player.CPU else Player.HUMAN) { 0 },
        oppScore = p.setup.score.getOrElse(if (top) Player.HUMAN else Player.CPU) { 0 },
        matchLength = p.setup.matchLength,
        scoreAway = st.settings.scoreAway,
        crawford = p.setup.crawford,
        checker = colors.human,
        rim = colors.humanRim,
        onRoll = !top,
        detail = if (p.setup.matchLength == 0) "Unlimited" else "${p.setup.matchLength}-point match",
    )
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(6.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    header?.invoke()
                    panel(true)
                }
                Spacer(Modifier.width(8.dp))
                com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                    top = quizTopStrip, bottom = quizBottomStrip,
                    modifier = Modifier.weight(1.4f).fillMaxHeight(),
                    capture = capture, showStrips = true, board = board,
                )
            }
        } else {
            Column(Modifier.fillMaxSize().padding(horizontal = 6.dp)) {
                com.boldblot.backgammonplyground.ui.board.BoardWithPlayers(
                    top = quizTopStrip, bottom = quizBottomStrip,
                    modifier = Modifier.fillMaxWidth(),
                    capture = capture, showStrips = true, board = board,
                )
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 6.dp)) { panel(false) }
            }
        }
    }
}

/** A timed quiz's countdown: "0:24" and a shrinking bar, red for the last 5 seconds. */
@Composable
private fun TimeLeft(left: Long, limit: Long) {
    val seconds = (left + 999) / 1000
    val colour = if (seconds <= 5) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("%d:%02d".format(seconds / 60, seconds % 60), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colour)
        androidx.compose.material3.LinearProgressIndicator(
            progress = { left.toFloat() / limit }, modifier = Modifier.weight(1f).padding(start = 10.dp), color = colour,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizResultCard(
    st: QuizState, sp: SavedPosition, r: QuizResult, vm: QuizViewModel, capture: BoardCapture, readOnly: Boolean = false,
    /** The colours as the decider sees them (a game quiz may show the opponent's decision in the game's colours). */
    colors: com.boldblot.backgammonplyground.ui.board.BoardColors = boardColorsFor(st.settings),
) {
    val p = sp.position
    var filing by remember(sp.id) { mutableStateOf(false) }
    var puttingBack by remember(sp.id) { mutableStateOf(false) }
    if (puttingBack) {
        PutBackDialog(1, onDismiss = { puttingBack = false }) { reset -> puttingBack = false; vm.toggleLearned(reset) }
    }
    // A game quiz's card is not in My positions: its folder button saves it there (with what was played in the game).
    if (filing && st.setQuiz) SaveToPositionsDialog(vm.app, p, "Set: ${sp.entity.source}", analysis = r.analysis) { filing = false }
    else if (filing && st.detached) SaveToPositionsDialog(vm.app, p, "Game quiz", played = sp.played) { filing = false }
    else if (filing) {
        CategoriesDialog(vm.app, initial = null, positionId = sp.id, title = "Move to folder", onDismiss = { filing = false }) { ids, _ ->
            filing = false
            vm.moveToFolders(sp.id, ids)
        }
    }
    val answerIndex = candidateIndexFor(p.board, r.analysis.checker?.candidates.orEmpty(), r.move)
    Card(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // The verdict, then the actions and Next. The verdict takes what is left after them, so it never squeezes Next.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    QuizChip(
                        if (r.timedOut) "Time's up" else when (r.verdict) { QuizVerdict.RIGHT -> "Right"; QuizVerdict.NEUTRAL -> "Neutral"; QuizVerdict.WRONG -> "Wrong" },
                        verdictChipColor(r.verdict), bold = true,
                    )
                }
                val icon = Modifier.size(40.dp)
                var sharing by remember(sp.id) { mutableStateOf(false) }
                Box {
                    IconButton(onClick = { sharing = true }, icon) { Icon(Icons.Default.Share, "Share") }
                    DropdownMenu(expanded = sharing, onDismissRequest = { sharing = false }) {
                        SharePositionItems(p, r.analysis, answerIndex, r.cube, capture, friend = st.friend) { sharing = false }
                    }
                }
                IconButton(onClick = {
                    com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest.preset(p, r.analysis, sp.played, sp.lastAnswer)?.let { vm.app.pendingDeepDive.value = it }
                }, icon) { com.boldblot.backgammonplyground.ui.components.DeepDiveIcon("Deep dive") }
                if (st.detached || (!r.deleted && r.removed == null)) IconButton(onClick = { filing = true }, icon) { Icon(Icons.Default.Folder, if (st.detached) "Save to My positions" else "Move to folder") }
                if (!readOnly) Button(onClick = vm::next, Modifier.padding(start = 4.dp), contentPadding = PaddingValues(horizontal = 18.dp)) { Text("Next", maxLines = 1, softWrap = false) }
            }
            // The trend against the last answer to this position (or the original play), then Learned and Favourite.
            // One line always (the narrow side column in landscape too): it scrolls sideways rather than wrap.
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                r.trend?.let { t -> trendStyle(t.name)?.let { (sign, colour) -> QuizChip(sign + t.title, colour) } }
                if (!st.detached && !readOnly && r.removed == null && (!r.deleted || r.learnedByHand)) {
                    FilterChip(
                        selected = r.learnedByHand, onClick = { if (r.learnedByHand) puttingBack = true else vm.toggleLearned() }, enabled = !r.favourite,
                        leadingIcon = { Icon(Icons.Default.TaskAlt, null, Modifier.size(18.dp)) },
                        label = { Text("Learned", maxLines = 1, softWrap = false) },
                    )
                    // Favourite as a bare star, the trash bin beside it: the row stays on one line.
                    IconButton(onClick = vm::toggleFavourite, Modifier.size(36.dp)) {
                        Icon(
                            if (r.favourite) Icons.Default.Star else Icons.Default.StarBorder, if (r.favourite) "Favourite (on)" else "Favourite",
                            tint = if (r.favourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!st.detached && !readOnly && !r.deleted && r.removed == null) IconButton(onClick = vm::deleteCurrent, Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, "Delete from My positions", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val you = r.youText ?: r.cubeAnswer?.label ?: decisionText(p, r.move, r.cube)
            Text("You: $you", style = MaterialTheme.typography.bodyMedium)
            if (r.doubleClaim != null) {
                fun yn(b: Boolean) = if (b) "yes" else "no"
                Text(
                    "Was the double right? You: ${yn(r.doubleClaim)}" + (r.doubleRight?.let { " · engine: ${yn(it)}" } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (r.doubleRight == null || r.doubleRight == r.doubleClaim) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                )
            }
            if (r.counts != null) Text("This position: ${r.counts}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (r.practice) Text("Repeat: practice, not in the score", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Spaced repetition: when it comes back, and the player's say in the grade (a lucky guess, a hard one).
            r.srs?.let { line ->
                val whenText = if (line.days == 1) "tomorrow" else "in ${line.days} days"
                Text(
                    "Next review $whenText (${line.rating.label}${if (line.overridden) ", your grade" else ""})",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!readOnly) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    listOf("I guessed" to Fsrs.Rating.AGAIN, "Felt hard" to Fsrs.Rating.HARD, "Easy" to Fsrs.Rating.EASY).forEach { (label, rating) ->
                        val on = line.overridden && line.rating == rating
                        androidx.compose.material3.FilterChip(
                            selected = on, onClick = { vm.grade(if (on) null else rating) },
                            label = { Text(label, style = MaterialTheme.typography.labelMedium) }, modifier = Modifier.height(30.dp),
                            // A clear outline, and filled (in negative, as Undo/Done and Quick quiz) once picked.
                            border = androidx.compose.material3.FilterChipDefaults.filterChipBorder(
                                enabled = true, selected = on,
                                borderColor = MaterialTheme.colorScheme.onSurfaceVariant, selectedBorderColor = MaterialTheme.colorScheme.inverseSurface,
                                borderWidth = 1.5.dp, selectedBorderWidth = 1.5.dp,
                            ),
                            colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.inverseSurface, selectedLabelColor = MaterialTheme.colorScheme.inverseOnSurface,
                            ),
                        )
                    }
                }
                // Mastered: its memory should last for months. With "Move to Learned" off the answer offers it (on, it moved already).
                if (line.mastered && r.verdict == QuizVerdict.RIGHT && !readOnly && !st.detached && !r.deleted && r.removed == null && !r.favourite) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Mastered: you will remember it for months.", style = MaterialTheme.typography.labelMedium,
                            color = ArrowColors.right, modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { vm.toggleLearned() }) { Text("Move to Learned") }
                    }
                }
                // Recurring trouble: forgotten again and again. A note, or a closer look in Deep dive, may break the pattern.
                if (line.leech && !(line.mastered && r.verdict == QuizVerdict.RIGHT)) {
                    var noting by remember(sp.id) { mutableStateOf(false) }
                    Text(
                        "Recurring trouble: forgotten ${line.lapses} times.", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    if (!readOnly) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                        if (!st.detached) androidx.compose.material3.AssistChip(
                            onClick = { noting = true }, modifier = Modifier.height(30.dp),
                            label = { Text(if (sp.entity.note.isBlank()) "Add a note" else "Edit the note", style = MaterialTheme.typography.labelMedium) },
                        )
                        androidx.compose.material3.AssistChip(
                            onClick = {
                                com.boldblot.backgammonplyground.ui.deepdive.DeepDiveRequest.preset(p, r.analysis, sp.played, sp.lastAnswer)?.let { vm.app.pendingDeepDive.value = it }
                            },
                            label = { Text("Tweak it", style = MaterialTheme.typography.labelMedium) }, modifier = Modifier.height(30.dp),
                        )
                    }
                    if (noting) NoteDialog(sp.entity.note) { text ->
                        noting = false
                        if (text != null) vm.saveNote(sp.id, text)
                    }
                }
            }
            // Every answer given to it before, with how often; a tap shows that play on the board and in the list.
            val earlier by produceState<Pair<Long, List<Pair<com.boldblot.backgammonplyground.data.QuizAnswerEntity, MyAnswer?>>>?>(null, sp.id, r) {
                val rows = if (!shouldLoadEarlierAnswers(sp.id, st.detached, st.setQuiz)) emptyList() else vm.app.positions.answersOf(sp.id)
                illegalAnswerLogs(sp.id, p, rows).forEach { com.boldblot.backgammonplyground.AppLog.w(it) }
                value = sp.id to rows
            }
            val groups = answerGroups(p, sp.id, earlier)
            if (groups.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Text("Your answers:", style = MaterialTheme.typography.labelMedium)
                    for ((text, list) in groups.entries.sortedByDescending { it.value.size }) {
                        val a = list.first().second
                        val v = runCatching { QuizVerdict.valueOf(list.last().first.verdict) }.getOrDefault(QuizVerdict.NEUTRAL)
                        val idx = candidateIndexFor(p.board, r.analysis.checker?.candidates.orEmpty(), a?.move)
                        androidx.compose.material3.AssistChip(
                            onClick = { idx?.let { vm.selectCandidate(it) } }, enabled = text != null && idx != null,
                            label = { Text((text ?: "earlier (not recorded)") + " ×${list.size}", style = MaterialTheme.typography.labelMedium, color = if (text != null) verdictColor(v) else MaterialTheme.colorScheme.onSurfaceVariant) },
                            modifier = Modifier.height(30.dp),
                        )
                    }
                }
            }
            if (r.learnedByHand) {
                Text("Moved to Learned.", style = MaterialTheme.typography.bodyMedium, color = ArrowColors.right)
            } else if (r.deleted) {
                Text(
                    if (st.settings.srsEnabled) {
                        if (st.settings.quizLearned) "Mastered: you will remember it for months, so it moved to Learned (My positions → Learned; Settings → FSRS Quiz)."
                        else "Mastered: you will remember it for months, so it was deleted from My positions (Settings → FSRS Quiz)."
                    } else if (st.settings.quizLearned) "Learned: its balance reached the threshold, so it moved to Learned (My positions → Learned; Settings → Quiz)."
                    else "Learned: its balance reached the threshold, so it was deleted from My positions (Settings → Quiz).",
                    style = MaterialTheme.typography.bodyMedium, color = ArrowColors.right,
                )
            }
            if (r.removed != null) Text("Deleted from My positions.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (r.mine != null) Text("★ Your saved answer: ${r.mine}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            // After "Analyze again": the saved answer decides the verdict, and the new analysis calls it an error.
            if (!readOnly) r.savedNote?.let { n ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Column(Modifier.padding(10.dp)) {
                        Text(
                            "By this analysis your saved answer ${n.text} is an error of ${errWithUnit(n.error.toDouble(), LocalErrorUnit.current)}. " +
                                "It decides Right and Wrong for this position. Keep it, change it to the best answer, or clear it?",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = vm::keepSavedAnswer) { Text("Keep") }
                            TextButton(onClick = { vm.changeSavedAnswer(toBest = true) }) { Text("Change to best") }
                            TextButton(onClick = { vm.changeSavedAnswer(toBest = false) }) { Text("Clear") }
                        }
                    }
                }
            }
            // What was played in the game, as a chip: a tap shows that play on the board and in the list.
            if (r.played != null) {
                val gameIndex = candidateIndexFor(p.board, r.analysis.checker?.candidates.orEmpty(), sp.played?.move)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("In the game: ", style = MaterialTheme.typography.bodyMedium)
                    androidx.compose.material3.AssistChip(
                        onClick = { gameIndex?.let { vm.selectCandidate(it) } }, enabled = gameIndex != null,
                        label = { Text(r.played, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)) },
                        modifier = Modifier.height(30.dp),
                    )
                }
            }
            val best = r.bestText ?: r.bestCubeAnswer?.label ?: decisionText(p, r.bestMove, r.bestCube)
            val checker = r.analysis.checker?.takeIf { it.candidates.isNotEmpty() }
            val playedMove = r.move
            if (checker != null && playedMove != null) {
                // The played and best plays as in the match review: a tap shows that play on the board and in the list.
                com.boldblot.backgammonplyground.ui.components.PlayedBestBar(
                    playedText = decisionText(p, playedMove, null),
                    playedError = r.error / r.factor, playedSeverity = r.severity,
                    bestText = decisionText(p, checker.candidates.first().move, null),
                    bestEquity = checker.candidates.first().equity,
                    onPlayed = { answerIndex?.let { vm.selectCandidate(it) } },
                    onBest = { vm.selectCandidate(0) },
                )
            } else if ((r.cubeAnswer ?: r.cube) != null) {
                com.boldblot.backgammonplyground.ui.components.PlayedBestBar(
                    playedText = r.cubeAnswer?.label ?: r.cube?.let { cubeLabel(it) } ?: "?",
                    playedError = r.error / r.factor, playedSeverity = r.severity,
                    bestText = best, bestEquity = null,
                )
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Engine: $best", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                if (!r.timedOut) SeverityBadge(r.severity, r.error, factor = r.factor)
            }
            if (r.equity != null && r.bestEquity != null) {
                Text("Equity: yours ${eq(r.equity)}, best ${eq(r.bestEquity)}", style = MaterialTheme.typography.labelMedium)
            }
            // The analysis behind the verdict, and another one at other depths or with another engine.
            var asking by remember(sp.id) { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Analysis: ${r.analysis.shownLabel.ifBlank { UNKNOWN_ENGINE }}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                if (st.reanalyzing) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    if (st.slow && !readOnly) TextButton(onClick = vm::stopWaiting) { Text("Stop") }
                } else if (!readOnly) TextButton(onClick = { asking = true }) {
                    Icon(Icons.Default.Refresh, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Analyze again")
                }
            }
            if (asking) ReanalyzeDialog(st.settings, gameNumber = null, onDismiss = { asking = false }, match = p.ctx().matchLength > 0, showChecker = p.isChecker, showCube = !p.isChecker, onStart = { asking = false; vm.reanalyze(it) })
            r.analysis.cube?.let { CubeTable(it, if (p.doubled) DecisionKind.TAKE else null, factorOf(p), p.beavers, colors = colors, rollerHuman = !p.doubled, situation = CubeSituation(p.board, p.ctx())) }
            r.analysis.checker?.let { c ->
                ReviewViewChips(st.view, true, vm::setView, null, Modifier.fillMaxWidth())
                CandidateList(
                    board = p.board, player = Player.HUMAN, analysis = c, factor = factorOf(p),
                    highlightIndex = answerIndex, maxRows = 5, selectedIndex = st.candidate,
                    detailed = true,
                    moverColor = colors.human, opponentColor = colors.cpu, moverRim = colors.humanRim, opponentRim = colors.cpuRim,
                    onSelect = { i, _ -> vm.selectCandidate(if (st.candidate == i) null else i) },
                    onDeepen = { i, _ -> vm.deepenCandidate(i) },
                )
            }
        }
    }
}

/** [contextParts] as one line, with a checker by each player's score. */
@Composable
private fun ContextText(
    p: StudyPosition, colors: com.boldblot.backgammonplyground.ui.board.BoardColors,
    style: androidx.compose.ui.text.TextStyle, maxLines: Int = Int.MAX_VALUE,
) {
    val (before, score, after) = contextParts(p)
    com.boldblot.backgammonplyground.ui.components.ScoreText(before, score, after, colors, style = style, maxLines = maxLines, matchLength = p.setup.matchLength)
}

/** The verdict on the last quiz answer to [p] (answered at least once). */
internal fun lastVerdict(p: SavedPosition): QuizVerdict =
    if (p.entity.lastRight == true) QuizVerdict.RIGHT else if (p.entity.lastNeutral) QuizVerdict.NEUTRAL else QuizVerdict.WRONG

/** " (−0.123)": what the last quiz answer to [p] loses by the analysis it has, at the end of the "Last quiz" line; nothing for a best play. */
internal fun lastAnswerErrorText(p: SavedPosition, unit: ErrorUnit): String =
    p.lastAnswer?.let { a -> answerError(p.position, p.analysis, a)?.div(factorOf(p.position))?.takeIf { it >= 0.0005f }?.let { " (${err(-it, unit)})" } }.orEmpty()

internal fun lastQuizText(p: SavedPosition): String = when (lastVerdict(p)) {
    QuizVerdict.RIGHT -> "right"
    QuizVerdict.NEUTRAL -> "neutral"
    QuizVerdict.WRONG -> "missed"
}

/** Green for a right answer, yellow for a neutral one, red for a missed one. */
@Composable
internal fun verdictColor(v: QuizVerdict): Color = when (v) {
    QuizVerdict.RIGHT -> ArrowColors.right
    QuizVerdict.NEUTRAL -> NEUTRAL_YELLOW
    QuizVerdict.WRONG -> MaterialTheme.colorScheme.error
}

private val NEUTRAL_YELLOW = Color(0xFFE6B800)

/** The verdict chip's colour: as the trend chips, green, yellow or red. */
internal fun verdictChipColor(v: QuizVerdict): Color = when (v) {
    QuizVerdict.RIGHT -> Color(0xFF2ECC71)
    QuizVerdict.NEUTRAL -> Color(0xFFF1C40F)
    QuizVerdict.WRONG -> Color(0xFFFF6B6B)
}

/** A coloured chip on the quiz result, as tall as the Learned and Favourite chips. */
@Composable
private fun QuizChip(text: String, colour: Color, bold: Boolean = false) {
    Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp), color = colour) {
        Box(Modifier.heightIn(min = 32.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
            Text(
                text, style = MaterialTheme.typography.labelLarge, fontWeight = if (bold) FontWeight.Bold else null,
                color = Color.Black, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}
