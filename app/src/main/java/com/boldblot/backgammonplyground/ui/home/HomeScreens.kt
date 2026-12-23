package com.boldblot.backgammonplyground.ui.home

import com.boldblot.backgammonplyground.data.playedAtOn
import androidx.compose.material.icons.filled.DateRange
import com.boldblot.backgammonplyground.ui.components.dateTimeText
import com.boldblot.backgammonplyground.ui.components.dateText
import com.boldblot.backgammonplyground.data.BadLuck
import com.boldblot.backgammonplyground.data.GoodLuck
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.GAME_SEARCH_NOTE
import com.boldblot.backgammonplyground.ui.components.LabeledChipGroup
import androidx.compose.ui.platform.LocalFocusManager
import com.boldblot.backgammonplyground.ui.components.scrollbar
import com.boldblot.backgammonplyground.ui.components.CubeDepthPicker
import com.boldblot.backgammonplyground.ui.components.CheckerDepthPicker
import androidx.compose.runtime.produceState
import com.boldblot.backgammonplyground.ui.components.errWithUnit
import com.boldblot.backgammonplyground.ui.components.LocalErrorUnit
import com.boldblot.backgammonplyground.core.XgRules
import com.boldblot.backgammonplyground.core.MatchFileRead
import com.boldblot.backgammonplyground.ui.positions.libraryAverageError
import com.boldblot.backgammonplyground.core.NewErrors
import com.boldblot.backgammonplyground.AppLog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Surface
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Checkbox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Folder
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import com.boldblot.backgammonplyground.ui.review.MatFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AssistChip
import com.boldblot.backgammonplyground.data.SRS_SCALE_MAX
import com.boldblot.backgammonplyground.data.SRS_SCALE_MIN
import com.boldblot.backgammonplyground.data.SRS_SCALE_STEP
import com.boldblot.backgammonplyground.data.SRS_TIME_MIN
import com.boldblot.backgammonplyground.data.fitSrsTimes
import com.boldblot.backgammonplyground.data.SRS_RETENTION_MAX
import com.boldblot.backgammonplyground.data.SRS_RETENTION_MIN
import com.boldblot.backgammonplyground.data.LibraryFilter
import com.boldblot.backgammonplyground.data.LibrarySort
import com.boldblot.backgammonplyground.data.LibraryView
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.CpuLevel
import com.boldblot.backgammonplyground.core.EngineKind
import com.boldblot.backgammonplyground.core.MatchRules
import com.boldblot.backgammonplyground.core.MistakeRate
import com.boldblot.backgammonplyground.core.MoveFilter
import com.boldblot.backgammonplyground.core.PureTdNet
import com.boldblot.backgammonplyground.core.Opponent
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.core.LabelGroup
import com.boldblot.backgammonplyground.data.CategoryCount
import com.boldblot.backgammonplyground.core.MatImport
import com.boldblot.backgammonplyground.data.GameKey
import com.boldblot.backgammonplyground.ui.components.LabelFilterButton
import com.boldblot.backgammonplyground.core.Elo
import com.boldblot.backgammonplyground.core.PerformanceTotals
import com.boldblot.backgammonplyground.data.AnalysisTiming
import com.boldblot.backgammonplyground.core.Depth
import com.boldblot.backgammonplyground.data.AutoFinishDepth
import com.boldblot.backgammonplyground.data.ErrorsMode
import com.boldblot.backgammonplyground.data.ErrorsSort
import com.boldblot.backgammonplyground.data.IntuitionDepth
import com.boldblot.backgammonplyground.data.AnimationSpeed
import com.boldblot.backgammonplyground.data.AppJson
import com.boldblot.backgammonplyground.data.AutoFinishSpeed
import com.boldblot.backgammonplyground.data.BackgroundPriority
import com.boldblot.backgammonplyground.data.BlunderListLevel
import com.boldblot.backgammonplyground.data.BlunderSort
import com.boldblot.backgammonplyground.data.CpuArrows
import com.boldblot.backgammonplyground.data.FeedbackLevel
import com.boldblot.backgammonplyground.data.MatchEntity
import com.boldblot.backgammonplyground.data.MatchStatus
import com.boldblot.backgammonplyground.data.MeterMode
import com.boldblot.backgammonplyground.data.ErrorUnit
import com.boldblot.backgammonplyground.data.QuickCubeCheck
import com.boldblot.backgammonplyground.core.XgImport
import com.boldblot.backgammonplyground.data.QuizCorrect
import com.boldblot.backgammonplyground.data.QuizNeutral
import com.boldblot.backgammonplyground.data.SavedBlunder
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.data.gpuSetting
import com.boldblot.backgammonplyground.data.TrainingMode
import com.boldblot.backgammonplyground.engine.EngineService
import com.boldblot.backgammonplyground.ui.components.EngineChips
import com.boldblot.backgammonplyground.ui.components.engineChoice
import com.boldblot.backgammonplyground.ui.components.FOUR_PLY_CHECKER_NOTE
import com.boldblot.backgammonplyground.ui.components.PRUNING
import com.boldblot.backgammonplyground.ui.components.PRUNING_NOTE
import com.boldblot.backgammonplyground.ui.components.PlyChips
import com.boldblot.backgammonplyground.ui.components.fmt
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.boldblot.backgammonplyground.ui.review.BlunderList
import com.boldblot.backgammonplyground.ui.review.keepBlunder
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** The user manual on the website. */
const val MANUAL_URL = "https://boldblot.com/plyground/manual/"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    hasMatch: Boolean,
    onContinue: () -> Unit,
    onNewMatch: () -> Unit,
    onPosition: () -> Unit,
    onMyPositions: () -> Unit = {},
    /** The small Quick quiz button beside My positions, on its right ([quickQuizRight]) or left. */
    onQuickQuiz: () -> Unit = {},
    quickQuizRight: Boolean = true,
    /** Align Quick Quiz on: the Quick quiz button is red (something to ask), white with a green bolt (nothing due), or plain. */
    quickQuizLook: com.boldblot.backgammonplyground.ui.positions.QuickQuizLook = com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.PLAIN,
    /** How many positions the aligned quick quiz would ask now, for the button's description. */
    quickQuizToAsk: Int = 0,
    /** Positions waiting, shown instead of the bolt (the button widens to fit); null = the bolt. */
    quickQuizCount: Int? = null,
    /** A long press on the Quick quiz button (the sizes popup); null while the quick quiz is not aligned: holding it is then a plain tap, as on any button. */
    onQuickQuizLongPress: (() -> Unit)? = null,
    onStats: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onSync: () -> Unit,
    onAbout: () -> Unit,
    /** A notice under the version ("GPU games are off ..."), tapped: [onNotice]. */
    notice: String? = null,
    onNotice: () -> Unit = {},
) {
    Scaffold { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            val title: @Composable () -> Unit = {
                androidx.compose.foundation.Image(
                    androidx.compose.ui.res.painterResource(com.boldblot.backgammonplyground.R.drawable.plyground_logo),
                    contentDescription = null, modifier = Modifier.size(104.dp),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "Backgammon PlyGround", style = MaterialTheme.typography.headlineLarge, fontFamily = com.boldblot.backgammonplyground.ui.theme.Archivo,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Text(
                    "Play a world-class backgammon engine, review every game, learn from every mistake",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Version ${com.boldblot.backgammonplyground.BuildConfig.VERSION_NAME} (build ${com.boldblot.backgammonplyground.BuildConfig.BUILD_LABEL}) · by Bold Blot · boldblot.com",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                notice?.let { n ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        n, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.clickable(onClick = onNotice),
                    )
                }
            }
            val buttons: @Composable () -> Unit = {
                val w = Modifier.widthIn(max = 360.dp).fillMaxWidth()
                val main = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = com.boldblot.backgammonplyground.ui.theme.BrandRed, contentColor = androidx.compose.ui.graphics.Color.White,
                )
                if (hasMatch) {
                    Button(onClick = onContinue, modifier = w, colors = main) { Text("Continue match") }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(onClick = onNewMatch, modifier = w) { Text("New match") }
                } else {
                    Button(onClick = onNewMatch, modifier = w, colors = main) { Text("New match") }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onPosition, modifier = w) { Text("Analyze Position") }
                Spacer(Modifier.height(10.dp))
                Row(w, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val quick: @Composable () -> Unit = {
                        // In negative, as the Undo and Done chips: it stands out beside the outlined buttons.
                        val look = quickQuizLook
                        val scheme = MaterialTheme.colorScheme
                        val (container, content) = when (look) {
                            com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.PLAIN -> scheme.inverseSurface to scheme.inverseOnSurface
                            com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.DUE -> com.boldblot.backgammonplyground.ui.theme.BrandRed to androidx.compose.ui.graphics.Color.White
                            com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.CLEAR -> androidx.compose.ui.graphics.Color.White to androidx.compose.ui.graphics.Color(0xFF2E7D32)
                        }
                        // Material 3's Button has no long press: a Surface that looks the same. It is clipped to the shape before it is clickable, so the ripple stays inside.
                        Surface(
                            modifier = Modifier.minimumInteractiveComponentSize().clip(androidx.compose.material3.ButtonDefaults.shape).combinedClickable(
                                onClick = onQuickQuiz, role = Role.Button,
                                onLongClick = onQuickQuizLongPress, onLongClickLabel = if (onQuickQuizLongPress != null) "Choose how many positions" else null,
                            ),
                            shape = androidx.compose.material3.ButtonDefaults.shape, color = container, contentColor = content,
                            // White on the white page: a green outline keeps it a button.
                            border = if (look == com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.CLEAR) androidx.compose.foundation.BorderStroke(1.dp, content) else null,
                        ) {
                            ProvideTextStyle(MaterialTheme.typography.labelLarge) {
                                Row(
                                    Modifier.defaultMinSize(minWidth = androidx.compose.material3.ButtonDefaults.MinWidth, minHeight = androidx.compose.material3.ButtonDefaults.MinHeight)
                                        .padding(androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp)),
                                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (quickQuizCount != null) Text(
                                        quickQuizCount.toString(), fontWeight = FontWeight.Bold, maxLines = 1,
                                        modifier = Modifier.semantics { contentDescription = "Quick quiz: $quickQuizCount to review" },
                                    ) else Icon(
                                        Icons.Default.Bolt,
                                        when (look) {
                                            com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.PLAIN -> "Quick quiz"
                                            com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.DUE -> "Quick quiz: $quickQuizToAsk to review"
                                            com.boldblot.backgammonplyground.ui.positions.QuickQuizLook.CLEAR -> "Quick quiz: nothing due"
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (!quickQuizRight) quick()
                    OutlinedButton(onClick = onMyPositions, modifier = Modifier.weight(1f)) { Text("My positions") }
                    if (quickQuizRight) quick()
                }
                Spacer(Modifier.height(10.dp))

                OutlinedButton(onClick = onStats, modifier = w) { Text("Statistics") }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onHistory, modifier = w) { Text("Match Library") }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onSettings, modifier = w) { Text("Settings") }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onSync, modifier = w) { Text("Sync with desktop") }
                Spacer(Modifier.height(10.dp))
                val uri = LocalUriHandler.current
                OutlinedButton(onClick = { uri.openUri(MANUAL_URL) }, modifier = w) { Text("Manual") }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onAbout) { Text("About") }
            }
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize().padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { title() }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { buttons() }
                }
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    title()
                    Spacer(Modifier.height(32.dp))
                    buttons()
                }
            }
        }
    }
}

/** Match lengths offered as chips (any other length can be typed). */
private val LENGTHS = listOf(0, 1, 3, 5, 7, 9, 11, 13, 15, 17, 21, 25)

/** Longest match that can be typed in. */
private const val MAX_LENGTH = 99

/** New match options. Remembers the choices in settings. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewMatchScreen(app: PlyGroundApp, hasMatch: Boolean, onStart: (MatchRules, CpuLevel, MistakeRate?, EngineKind) -> Unit, onBack: () -> Unit) {
    val settings by app.settings.settings.collectAsState(initial = null)
    val s = settings ?: return
    var length by remember(s) { mutableStateOf(s.matchLength) }
    // The opponents are PR levels: PR <1 (Maximum), PR <2 (Strong), or the mistake-rate opponent.
    var level by remember(s) { mutableStateOf(if (s.cpuLevel == CpuLevel.MAXIMUM || s.cpuLevel == CpuLevel.STRONG || s.cpuLevel == CpuLevel.NEW_BEST) s.cpuLevel else CpuLevel.MISTAKES) }
    var cube by remember(s) { mutableStateOf(s.useCube) }
    var jacoby by remember(s) { mutableStateOf(s.jacoby) }
    var crawford by remember(s) { mutableStateOf(s.crawford) }
    var beavers by remember(s) { mutableStateOf(s.beavers) }
    var raccoons by remember(s) { mutableStateOf(s.raccoons) }
    var autoDoubles by remember(s) { mutableStateOf(s.autoDoubles) }
    var mistakes by remember(s) { mutableStateOf(s.mistakes) }
    var engine by remember(s) { mutableStateOf(s.opponentEngine) }
    var confirm by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun start() {
        scope.launch {
            app.settings.update {
                it.copy(
                    matchLength = length, cpuLevel = level, useCube = cube, jacoby = jacoby, crawford = crawford,
                    beavers = beavers, raccoons = raccoons, autoDoubles = autoDoubles, mistakes = mistakes, opponentEngine = engine,
                )
            }
            onStart(MatchRules(length = length, useCube = cube, jacoby = jacoby, crawford = crawford, beavers = beavers, raccoons = raccoons, autoDoubles = autoDoubles), level, mistakes, engine)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("New match") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                // Always visible (the options below scroll, especially in landscape).
                actions = {
                    Button(onClick = { if (hasMatch) confirm = true else start() }, modifier = Modifier.padding(end = 8.dp)) {
                        Icon(Icons.Default.PlayArrow, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Start")
                    }
                },
            )
        },
    ) { padding ->
        val lengthAndOptions: @Composable () -> Unit = {
            Text("Length", style = MaterialTheme.typography.titleMedium)
            // Any other length can be typed in below the chips.
            var typed by remember(s) { mutableStateOf(if (s.matchLength in LENGTHS) "" else s.matchLength.toString()) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(vertical = 6.dp),
            ) {
                LENGTHS.forEach { n ->
                    FilterChip(selected = length == n, onClick = { length = n; typed = "" }, label = { Text(if (n == 0) "Unlimited" else "$n pt") })
                }
            }
            OutlinedTextField(
                value = typed,
                onValueChange = { t ->
                    typed = t.filter(Char::isDigit).take(2)
                    typed.toIntOrNull()?.takeIf { it in 1..MAX_LENGTH }?.let { length = it }
                },
                label = { Text("Other length (points)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                supportingText = typed.toIntOrNull()?.takeIf { it !in 1..MAX_LENGTH }?.let { { Text("1 to $MAX_LENGTH points") } },
                modifier = Modifier.width(220.dp).padding(bottom = 4.dp),
            )
            Toggle("Doubling cube", cube) { cube = it }
            if (length == 0) {
                Toggle("Jacoby rule (gammons count only after a double)", jacoby, enabled = cube) { jacoby = it }
                Toggle("Beavers (take and redouble at once, keeping the cube)", beavers, enabled = cube) { beavers = it }
                Toggle("Raccoons (redouble a beaver once more)", raccoons, enabled = cube && beavers) { raccoons = it }
                Text("Automatic doubles (a tied opening roll doubles the stake), most in a game", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (n in listOf(0, 1, 2, 3, MatchRules.AUTO_DOUBLES_NO_LIMIT)) {
                        val label = when (n) { 0 -> "Off"; MatchRules.AUTO_DOUBLES_NO_LIMIT -> "No limit"; else -> "$n" }
                        FilterChip(selected = autoDoubles == n, onClick = { autoDoubles = n }, enabled = cube, label = { Text(label) })
                    }
                }
            } else Toggle("Crawford rule", crawford, enabled = cube) { crawford = it }
        }
        val strength: @Composable () -> Unit = {
            if (engineChoice) EngineChips(engine, { engine = it }, Modifier.padding(bottom = 4.dp))
            LevelRow(CpuLevel.NEW_BEST.label, "Matches with PureTD: T-Roller 48 · otherwise as PR <1", level == CpuLevel.NEW_BEST) { level = CpuLevel.NEW_BEST }
            LevelRow("PR <1 · World champion", "Checker 3-ply, all moves, cube 3-ply · no mistakes", level == CpuLevel.MAXIMUM) { level = CpuLevel.MAXIMUM }
            LevelRow("PR <2 · World class", "Checker 2-ply, all moves, cube 2-ply · no mistakes · faster", level == CpuLevel.STRONG) { level = CpuLevel.STRONG }
            val preset = MistakeRate.presets.firstOrNull { it.rate == mistakes }
            var custom by remember { mutableStateOf(preset == null) }
            MistakeRate.presets.forEach { p ->
                val r = p.rate
                LevelRow(
                    "${p.name} · ${p.description}",
                    r.settingsText,
                    level == CpuLevel.MISTAKES && mistakes == r && !custom,
                ) { level = CpuLevel.MISTAKES; mistakes = r; custom = false }
            }
            val customOn = level == CpuLevel.MISTAKES && (custom || preset == null)
            LevelRow("Custom", mistakes.settingsText, customOn) { level = CpuLevel.MISTAKES; custom = true }
            if (customOn) {
                Column(Modifier.padding(start = 48.dp, end = 8.dp)) {
                    Text("Errors: ${MistakeRate.pct(mistakes.errors)} of decisions", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = mistakes.errors * 100, valueRange = 0f..50f, steps = 49,
                        onValueChange = { mistakes = mistakes.copy(errors = Math.round(it) / 100f) },
                    )
                    Text("Blunders: ${MistakeRate.pct(mistakes.blunders)} of decisions", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = mistakes.blunders * 100, valueRange = 0f..25f, steps = 49,
                        onValueChange = { mistakes = mistakes.copy(blunders = Math.round(it * 2) / 200f) },
                    )
                    Text("Largest mistake: %.2f equity".format(mistakes.maxMistake), style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = mistakes.maxMistake, valueRange = 0.10f..0.60f, steps = 9,
                        onValueChange = { mistakes = mistakes.copy(maxMistake = Math.round(it * 20) / 20f) },
                    )
                    Text("Checker play depth", style = MaterialTheme.typography.bodySmall)
                    PlyChips(mistakes.checkerPlies, { mistakes = mistakes.copy(checkerPlies = it) })
                    if (mistakes.checkerPlies == 4) {
                        Text(FOUR_PLY_CHECKER_NOTE, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                    Text("Cube depth", style = MaterialTheme.typography.bodySmall)
                    PlyChips(mistakes.cubePlies, { mistakes = mistakes.copy(cubePlies = it) })
                    Text(
                        "It picks its mistakes from its own analysis at these depths: shallower is faster, " +
                            "and makes a few more small errors of its own.",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (level == CpuLevel.MISTAKES) {
                Text(
                    "About PR %.1f, rating about %.0f (estimates).".format(mistakes.estimatedPr, Elo.cpuRating(level, mistakes)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 48.dp),
                )
            }
        }
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { lengthAndOptions() }
                    Spacer(Modifier.width(24.dp))
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { strength() }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    strength()
                    Spacer(Modifier.height(10.dp))
                    lengthAndOptions()
                }
            }
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("Replace the current match?") },
            text = { Text("The match in progress will be abandoned. Its finished games stay in your statistics.") },
            confirmButton = { TextButton(onClick = { confirm = false; start() }) { Text("Start new") } },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } },
        )
    }
}

/** An opponent; its settings are shown only while it is selected. */
@Composable
private fun LevelRow(label: String, description: String, selected: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick)
        Column {
            Text(label)
            if (selected) Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    // The whole row switches (not only the switch itself).
    Row(
        Modifier.fillMaxWidth().toggleable(value, enabled = enabled, role = Role.Switch, onValueChange = onChange).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
        Switch(checked = value, onCheckedChange = null, enabled = enabled)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    app: PlyGroundApp, onReview: (Long) -> Unit, onBack: () -> Unit,
    /** An imported match's games, for the background analysis. */
    onImported: (List<GameKey>) -> Unit,
    /** Per match: decisions of its games still in the background analysis (a bar on its tile). */
    analysisProgress: Map<Long, com.boldblot.backgammonplyground.ui.game.AnalysisProgress> = emptyMap(),
    /** The cog: Settings → Data and help, where the library's limit is. */
    onSettings: () -> Unit = {},
    /** "Quiz this match" in a match's menu: the game quiz's menu. */
    onQuiz: (Long) -> Unit = {},
    /** A set (the Sets side of the library) to open. */
    onOpenSet: (Long) -> Unit = {},
) {
    // Matches or Sets (series of positions imported together); a set sent by another app opens Sets.
    var setsShown by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var importingSet by remember { mutableStateOf(false) }
    val pendingSet by app.pendingSet.collectAsState()
    LaunchedEffect(pendingSet != null) { if (pendingSet != null) setsShown = true }
    var matches by remember { mutableStateOf<List<MatchEntity>?>(null) }
    var filtering by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<MatchEntity?>(null) }
    var dating by remember { mutableStateOf<MatchEntity?>(null) }
    var summaryMatchId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }
    var clear by remember { mutableStateOf<ClearKind?>(null) }
    // Selecting matches for export (Matches tab).
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var exporting by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val settings by app.settings.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    // Importing match files (.mat or .xg): picked here (several at once), or opened with PlyGround from another app.
    // [queue]: files imported one by one, a dialog each; [batch]: several files with a player in common, one dialog.
    var queue by remember { mutableStateOf<List<MatchFileRead>>(emptyList()) }
    var batch by remember { mutableStateOf<List<MatchFileRead>?>(null) }
    var importError by remember { mutableStateOf<String?>(null) }
    var importDone by remember { mutableStateOf<String?>(null) }
    /** Files read for import: one goes to its own dialog, several with a player in common to one dialog. */
    fun startImport(files: List<MatchFileRead>, failed: List<String>) {
        if (failed.isNotEmpty()) {
            importError = if (files.isEmpty() && failed.size == 1) failed.single().substringAfter(": ")
            else "${failed.size} of ${files.size + failed.size} files could not be read:\n" + failed.joinToString("\n")
        }
        when {
            files.size > 1 && MatchFileRead.commonNames(files).isNotEmpty() -> batch = files
            else -> queue = files
        }
    }
    fun readMatchFile(name: String, bytes: ByteArray) = MatchFileRead.read(name, bytes).fold(
        onSuccess = { startImport(listOf(it), emptyList()) },
        onFailure = { startImport(emptyList(), listOf("$name: ${it.message ?: "The file could not be read."}")) },
    )
    val pendingXg by app.pendingMatchFile.collectAsState()
    LaunchedEffect(pendingXg) {
        pendingXg?.let { bytes ->
            app.pendingMatchFile.value = null
            readMatchFile("match", bytes)
        }
    }
    val pendingMatch by app.pendingMatch.collectAsState()
    LaunchedEffect(pendingMatch) {
        pendingMatch?.let { text ->
            app.pendingMatch.value = null
            readMatchFile("match", text.toByteArray())
        }
    }
    val matchPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        scope.launch {
            val read = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    val name = runCatching {
                        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
                    }.getOrNull() ?: uri.lastPathSegment ?: "file"
                    val bytes = runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
                    if (bytes == null) Result.failure(IllegalStateException("$name: The file could not be read."))
                    else MatchFileRead.read(name, bytes).recoverCatching { throw IllegalStateException("$name: ${it.message ?: "The file could not be read."}") }
                }
            }
            startImport(read.mapNotNull { it.getOrNull() }, read.mapNotNull { it.exceptionOrNull()?.message })
        }
    }
    var practice by remember { mutableStateOf<Set<Long>>(emptySet()) }
    suspend fun reload() {
        practice = app.repository.practiceMatches()
        matches = app.repository.history()
    }
    // Matches deleted here or in a summary, which can still be brought back.
    val deleted by app.deletions.waiting.collectAsState()
    LaunchedEffect(deleted) { reload() }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    LaunchedEffect(deleted.lastOrNull()) {
        val d = deleted.lastOrNull() ?: return@LaunchedEffect
        // Up for as long as it can be undone: once deleted for good, this effect starts again and takes the message away.
        val r = snackbar.showSnackbar(
            if (d.ids.size == 1) "Match deleted." else "${d.ids.size} matches deleted.", actionLabel = "Undo", duration = androidx.compose.material3.SnackbarDuration.Indefinite,
        )
        if (r == androidx.compose.material3.SnackbarResult.ActionPerformed) app.deletions.undo()
    }
    /** The selected matches as .mat files (matches whose records were cleared have none). */
    suspend fun selectedFiles(): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        MatFiles.unique(
            matches.orEmpty().filter { it.id in selected }.sortedBy { it.startedAt }.mapNotNull { m ->
                app.repository.games(m.id).takeIf { g -> g.isNotEmpty() && g.none { it.second.start != null } }?.let { MatFiles.matchFile(m, it, playerName = settings?.playerName ?: "Player", humanFirst = settings?.meFirstInFiles ?: true) }
            },
        )
    }
    fun export(action: suspend (List<Pair<String, String>>) -> Unit) {
        if (exporting) return
        exporting = true
        scope.launch {
            try {
                action(selectedFiles())
            } finally {
                exporting = false
            }
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) export { files ->
            val n = withContext(Dispatchers.IO) { MatFiles.saveToFolder(context, tree, files) }
            Toast.makeText(context, "Saved $n of ${files.size} matches.", Toast.LENGTH_SHORT).show()
            selecting = false
            selected = emptySet()
        }
    }
    val topBar: @Composable () -> Unit = {
        if (selecting) TopAppBar(
            title = { Text("${selected.size} selected") },
            navigationIcon = {
                IconButton(onClick = { selecting = false; selected = emptySet() }) { Icon(Icons.Default.Close, "Stop selecting") }
            },
            actions = {
                val all = LibraryView.list(matches.orEmpty(), LibraryFilter.decode(settings?.libraryFilter ?: ""), LibrarySort.NEWEST).map { it.id }.toSet()
                TextButton(onClick = { selected = if (selected == all) emptySet() else all }) {
                    Text(if (selected == all && all.isNotEmpty()) "None" else "All")
                }
                IconButton(onClick = { export { MatFiles.shareMany(context, it) } }, enabled = selected.isNotEmpty() && !exporting) {
                    Icon(Icons.Default.Share, "Share as .mat files")
                }
                IconButton(onClick = { folderPicker.launch(null) }, enabled = selected.isNotEmpty() && !exporting) {
                    Icon(Icons.Default.Folder, "Save .mat files to a folder")
                }
            },
        ) else TopAppBar(
            title = { Text("Match Library") },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            actions = {
                if (setsShown) {
                    IconButton(onClick = { importingSet = true }) { Icon(Icons.Default.FileOpen, "Import a set of positions") }
                    return@TopAppBar
                }
                IconButton(onClick = { matchPicker.launch(arrayOf("*/*")) }) { Icon(Icons.Default.FileOpen, "Import matches (.mat or .xg)") }
                if (!matches.isNullOrEmpty()) {
                    IconButton(onClick = { selecting = true }) { Icon(Icons.Default.Share, "Export matches") }
                }
                var menu by remember { mutableStateOf(false) }
                Box {
                    TextButton(onClick = { menu = true }, enabled = !matches.isNullOrEmpty()) {
                        Icon(Icons.Default.DeleteSweep, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Clear…")
                    }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        for (k in listOf(ClearKind.GAME_RECORDS, ClearKind.STATISTICS, ClearKind.MATCHES)) {
                            DropdownMenuItem(text = { Text(k.title) }, onClick = { menu = false; clear = k })
                        }
                    }
                }
            },
        )
    }
    val filter = LibraryFilter.decode(settings?.libraryFilter ?: "")
    val sort = settings?.librarySort ?: LibrarySort.NEWEST
    val list = matches
    val shown = list?.let { LibraryView.list(it, filter, sort) }
    val dates = remember(list) { LibraryView.dates(list.orEmpty(), ::dateText, ::dateTimeText) }
    val controls: @Composable (Boolean) -> Unit = { rail ->
        if (!selecting) androidx.compose.material3.SingleChoiceSegmentedButtonRow(
            Modifier.fillMaxWidth().padding(horizontal = if (rail) 8.dp else 12.dp, vertical = 4.dp),
        ) {
            listOf("Matches", "Sets").forEachIndexed { i, label ->
                SegmentedButton(
                    selected = setsShown == (i == 1), onClick = { setsShown = i == 1 },
                    shape = androidx.compose.material3.SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(label) }
            }
        }
        if (!setsShown) {
            if (list != null && !selecting) {
                val max = settings?.libraryMax ?: 100
                Row(Modifier.fillMaxWidth().padding(start = if (rail) 10.dp else 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Games in the library: ${list.size}" + if (max > 0) " of $max" else " (no limit)",
                        style = if (rail) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = if (max in 1 until list.size) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Library limit (Settings)") }
                }
            }
            if (!list.isNullOrEmpty()) {
                val chipModifier = if (rail) Modifier.fillMaxWidth().padding(horizontal = 8.dp) else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)
                val chipRow: @Composable () -> Unit = {
                    FilterChip(
                        selected = filter.active, onClick = { filtering = true },
                        leadingIcon = { Icon(Icons.Default.FilterList, null, Modifier.size(18.dp)) },
                        label = { Text(if (filter.active) "Filter: ${shown?.size ?: 0} of ${list.size}" else "Filter") },
                    )
                    var sorting by remember { mutableStateOf(false) }
                    Box {
                        FilterChip(
                            selected = sort != LibrarySort.NEWEST, onClick = { sorting = true },
                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Sort, null, Modifier.size(18.dp)) },
                            label = { Text(sort.label) },
                        )
                        DropdownMenu(sorting, onDismissRequest = { sorting = false }) {
                            LibrarySort.entries.forEach { o ->
                                DropdownMenuItem(
                                    text = { Text(o.label, fontWeight = if (o == sort) FontWeight.SemiBold else FontWeight.Normal) },
                                    onClick = { sorting = false; scope.launch { app.settings.update { it.copy(librarySort = o) } } },
                                )
                            }
                        }
                    }
                    if (filter.active) {
                        filter.parts().forEach { part -> AssistChip(onClick = { filtering = true }, label = { Text(part) }) }
                        TextButton(onClick = { scope.launch { app.settings.update { it.copy(libraryFilter = "") } } }) { Text("Clear") }
                    }
                }
                if (rail) Column(chipModifier, verticalArrangement = Arrangement.spacedBy(4.dp)) { chipRow() }
                else Row(chipModifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { chipRow() }
            }
        }
    }
    val bodyContent: @Composable (Modifier) -> Unit = { m ->
        if (setsShown) {
            com.boldblot.backgammonplyground.ui.sets.SetsPane(app, importingSet, onImportingDone = { importingSet = false }, onOpen = onOpenSet, modifier = m)
        } else when {
            list == null || shown == null -> Box(m)
            list.isEmpty() -> Text("No games played yet.", m.padding(24.dp))
            shown.isEmpty() -> Text("No matches pass the filter.", m.padding(24.dp))
            else -> LazyColumn(m.padding(horizontal = 12.dp)) {
                if (selecting) item {
                    Text(
                        "Tap matches to select them, then share them or save them to a folder as .mat files " +
                            "(one per match) for eXtreme Gammon or GNU Backgammon.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                items(shown, key = { it.id }) { mItem ->
                    val checked = mItem.id in selected
                    fun toggle() { selected = if (checked) selected - mItem.id else selected + mItem.id }
                    HistoryRow(
                        mItem, { if (selecting) toggle() else onReview(mItem.id) }, { toDelete = mItem }, dates[mItem.id].orEmpty(), practice = mItem.id in practice,
                        onSummary = {
                            AppLog.i("Match library summary opened: match=${mItem.id}")
                            summaryMatchId = mItem.id
                        },
                        onQuiz = { onQuiz(mItem.id) },
                        onPlayedOn = if (mItem.imported) ({ dating = mItem }) else null,
                        onFavourite = {
                            scope.launch {
                                app.repository.setFavourite(mItem.id, !mItem.favourite)
                                matches = app.repository.history()
                            }
                        },
                        progress = analysisProgress[mItem.id],
                        selection = if (selecting) checked else null,
                        onToggleStats = {
                            scope.launch {
                                app.repository.setInStats(mItem.id, !mItem.inStats)
                                matches = app.repository.history()
                            }
                        },
                    )
                }
            }
        }
    }
    val railRight = settings?.railRight ?: false
    Scaffold(snackbarHost = { androidx.compose.material3.SnackbarHost(snackbar) }) { padding ->
        BoxWithConstraints(Modifier.padding(padding).fillMaxSize()) {
            if (maxWidth > maxHeight) {
                val rail: @Composable () -> Unit = {
                    Column(
                        Modifier.width(204.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        controls(true)
                    }
                }
                Row(Modifier.fillMaxSize()) {
                    if (!railRight) {
                        rail()
                        androidx.compose.material3.VerticalDivider()
                    }
                    Column(Modifier.weight(1f).fillMaxHeight()) {
                        topBar()
                        bodyContent(Modifier.weight(1f).fillMaxWidth())
                    }
                    if (railRight) {
                        androidx.compose.material3.VerticalDivider()
                        rail()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    topBar()
                    controls(false)
                    bodyContent(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    }
    /** Replays and stores [f] with [you] as the player (-1: neither); the games' keys go to the background analysis. */
    suspend fun importFile(f: MatchFileRead, you: Int, both: Boolean): MatImport.ImportedMatch {
        // Neither: the first player takes the user's place on the board.
        val watched = you < 0
        val side = if (watched) 0 else you
        val im = withContext(Dispatchers.Default) {
            MatImport.replay(f.match, side, skipBad = f.xg != null).let { im -> if (f.xg != null) XgImport.withAnalysis(im, f.xg, side) else im }
        }
        f.xg?.let {
            val plays = im.games.flatMap { g -> g.state.decisions.mapNotNull { d -> d.checker } }
            val rollers = plays.sumOf { a -> a.candidates.count { c -> com.boldblot.backgammonplyground.core.XgImport.rollerDots(c, a) != null } }
            val book = plays.sumOf { a -> a.candidates.count { c -> com.boldblot.backgammonplyground.core.XgImport.isBook(c, a) } }
            val rolled = plays.sumOf { a -> a.candidates.count { c -> com.boldblot.backgammonplyground.core.XgImport.isRollout(c, a) } }
            AppLog.i("Import: .xg analysis, $rollers plays evaluated by XG's Rollers, $book from its opening book, $rolled rolled out")
        }
        if (watched) AppLog.i("Import: neither player (watched) ${im.names[0]} vs ${im.names[1]}, both players' mistakes: $both")
        onImported(app.repository.importMatch(im, both, withAnalysis = f.xg != null, minError = settings?.newErrorsMin ?: 0f, watched = watched))
        return im
    }
    if (importError == null) queue.firstOrNull()?.let { f ->
        val parsed = f.match
        val storedProfiles = remember(settings?.playerProfilesJson) {
            com.boldblot.backgammonplyground.core.Profiles.decode(settings?.playerProfilesJson.orEmpty())
        }
        val (defaultIdx, matchedMe) = remember(parsed.names, storedProfiles, settings?.playerName, settings?.meFirstInFiles) {
            com.boldblot.backgammonplyground.core.Profiles.pickDefaultIndex(
                parsed.names, storedProfiles, settings?.playerName ?: "Player",
                if (settings?.meFirstInFiles == true) 0 else 1,
            )
        }
        LaunchedEffect(f.name, defaultIdx) {
            AppLog.i("Import: single-file default side=$defaultIdx (me profile match=$matchedMe)")
        }
        MatchImportDialog(
            parsed, defaultYou = defaultIdx, analyzed = f.xg != null,
            fileName = f.name.takeIf { queue.size > 1 },
            onDismiss = { queue = queue.drop(1) },
        ) { you, both ->
            queue = queue.drop(1)
            scope.launch {
                runCatching { importFile(f, you, both) }
                    .onSuccess { im ->
                        reload()
                        val games = "${im.games.size} game${if (im.games.size == 1) "" else "s"}"
                        val waiting = im.games.sumOf { g -> g.state.decisions.count { it.pending } }
                        Toast.makeText(
                            context,
                            when {
                                f.xg == null -> "Imported $games; analyzing in the background."
                                waiting == 0 -> "Imported $games with eXtreme Gammon's analysis."
                                else -> "Imported $games with eXtreme Gammon's analysis; $waiting decision${if (waiting == 1) "" else "s"} without one ${if (waiting == 1) "is" else "are"} analyzed in the background."
                            } + im.skipped.joinToString("") { (n, why) -> " Game $n was left out: $why" },
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                    .onFailure { importError = it.message ?: "The match could not be read." }
            }
        }
    }
    if (importError == null) batch?.let { files ->
        val common = MatchFileRead.commonNames(files)
        val firstColumn = files.first().match.names.getOrNull(if (settings?.meFirstInFiles == true) 0 else 1)
        val storedProfiles = remember(settings?.playerProfilesJson) {
            com.boldblot.backgammonplyground.core.Profiles.decode(settings?.playerProfilesJson.orEmpty())
        }
        val (defaultName, matchedMe) = remember(common, firstColumn, storedProfiles, settings?.playerName) {
            com.boldblot.backgammonplyground.core.Profiles.pickDefaultName(
                common, firstColumn, storedProfiles, settings?.playerName ?: "Player",
            )
        }
        LaunchedEffect(files.size, defaultName) {
            AppLog.i("Import: multi-file (${files.size}) default picked (me profile match=$matchedMe)")
        }
        MatchesImportDialog(
            files, common,
            defaultYou = defaultName,
            onDismiss = { batch = null },
        ) { name, both ->
            batch = null
            scope.launch {
                val done = mutableListOf<Pair<MatchFileRead, MatImport.ImportedMatch>>()
                val failed = mutableListOf<String>()
                for (f in files) {
                    runCatching { importFile(f, f.match.names.indexOf(name), both) }
                        .onSuccess { done += f to it }
                        .onFailure { failed += "${f.name}: ${it.message ?: "The match could not be read."}" }
                }
                reload()
                importDone = MatchFileRead.summary(done, failed)
            }
        }
    }
    importDone?.let { msg ->
        AlertDialog(
            onDismissRequest = { importDone = null },
            title = { Text("Matches imported") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { importDone = null }) { Text("OK") } },
        )
    }
    importError?.let { msg ->
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text("Import failed") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { importError = null }) { Text("OK") } },
        )
    }
    clear?.let { kind ->
        ClearDialog(kind, onDismiss = { clear = null }) { days ->
            clear = null
            scope.launch {
                kind.run(app, days)
                reload()
            }
        }
    }
    if (filtering) LibraryFilterDialog(
        matches.orEmpty(), LibraryFilter.decode(settings?.libraryFilter ?: ""),
        onChange = { f -> scope.launch { app.settings.update { it.copy(libraryFilter = if (f.active) f.encode() else "") } } },
        onDismiss = { filtering = false },
    )
    summaryMatchId?.let { id ->
        com.boldblot.backgammonplyground.ui.review.SavedSummaryDialog(
            app, id, gameNumber = null, startWithMatch = true, onDismiss = { summaryMatchId = null },
            onDeleted = { summaryMatchId = null },
            onQuiz = { summaryMatchId = null; onQuiz(id) },
        )
    }
    dating?.let { m ->
        PlayedOnDialog(m.playedAt, onDismiss = { dating = null }) { day ->
            dating = null
            scope.launch {
                val at = playedAtOn(day, m.playedAt)
                AppLog.i("Match library: match ${m.id} played on ${at?.let(::dateText) ?: "an unknown day"} (was ${m.playedAt?.let(::dateText) ?: "unknown"})")
                app.repository.setPlayedAt(m.id, at)
                reload()
            }
        }
    }
    toDelete?.let { m ->
        com.boldblot.backgammonplyground.ui.review.DeleteMatchDialog(app, m.id, onDismiss = { toDelete = null }) { toDelete = null }
    }
}

/**
 * New errors (from My positions): the errors from games, to go through, delete the ones not worth
 * keeping and add the rest to My positions, which takes them off this list. Long-press selects
 * several to delete.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewErrorsScreen(app: PlyGroundApp, onOpen: (Long) -> Unit, onBack: () -> Unit, /** New Marked: the positions marked while playing. */ marked: Boolean = false) {
    var errors by remember { mutableStateOf<List<SavedBlunder>?>(null) }
    var selected by remember { mutableStateOf<Set<Long>?>(null) }
    var clear by remember { mutableStateOf<ClearKind?>(null) }
    var clearShown by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    // What Add to library files: the list shown, or the selection.
    var adding by remember { mutableStateOf<List<SavedBlunder>?>(null) }
    val snackbar = remember { androidx.compose.material3.SnackbarHostState() }
    androidx.activity.compose.BackHandler(enabled = selected != null) { selected = null }
    val settings by app.settings.settings.collectAsState(initial = null)
    val sort = settings?.blunderSort ?: BlunderSort.BIGGEST
    // The filter (labels turned off in Settings are left out) and what passes it.
    val filter = settings?.let { it.visible(it.blunderFilter) } ?: emptySet()
    var opponent by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val narrowed = filter.isNotEmpty() || opponent.isNotBlank()
    val shown = errors?.filter { (filter.isEmpty() || Labels.matches(it.labels, filter)) && Opponent.nameMatches(it.entity.cpuLevel, opponent) }
    val scope = rememberCoroutineScope()
    val setFilter: (Set<String>) -> Unit = { f -> scope.launch { app.settings.update { s -> s.copy(blunderFilter = f) } } }
    val filterKeys = settings?.labelKeys.orEmpty().filterNot { Labels.isMine(it) || Labels.isQuizDerived(it) }
    suspend fun reload() { errors = app.repository.blunders(sort, marked = marked) }
    LaunchedEffect(sort) { reload() }
    com.boldblot.backgammonplyground.ui.positions.FolderScaffold(
        title = (if (marked) "New Marked" else "New errors") + (shown?.let { " (${it.size})" } ?: ""),
        onBack = onBack, railRight = settings?.railRight ?: false, snackbar = snackbar,
        options = if (errors.isNullOrEmpty()) null else {
            {
                com.boldblot.backgammonplyground.ui.positions.SortChip(BlunderSort.entries, sort, { it.label }, chip = { it.short }, onSelect = { o ->
                    scope.launch { app.settings.update { s -> s.copy(blunderSort = o) } }
                })
                LabelFilterButton(filterKeys, filter, setFilter, count = { f -> errors.orEmpty().count { Labels.matches(it.labels, f) } }, total = errors.orEmpty().size)
                com.boldblot.backgammonplyground.ui.positions.OpponentField(opponent) { opponent = it }
            }
        },
        actions = selected?.let { sel ->
            {
                val all = shown.orEmpty().map { it.entity.id }.toSet()
                val allOn = sel.containsAll(all) && all.isNotEmpty()
                com.boldblot.backgammonplyground.ui.positions.SelectionActions(sel.size, allOn, onAll = { selected = if (allOn) emptySet() else all }, onDone = { selected = null }) {
                    com.boldblot.backgammonplyground.ui.positions.FolderAction("Add to library", Icons.Default.LibraryAdd, enabled = sel.isNotEmpty()) {
                        adding = shown.orEmpty().filter { it.entity.id in sel }
                    }
                    com.boldblot.backgammonplyground.ui.positions.FolderAction("Delete", Icons.Default.Delete, enabled = sel.isNotEmpty()) { deleting = true }
                }
            }
        } ?: if (shown.isNullOrEmpty()) null else {
            {
                com.boldblot.backgammonplyground.ui.positions.FolderAction("Add ${shown.size} to library", Icons.Default.LibraryAdd) { adding = shown }
                // Clears what the list shows (with a filter on, only the errors that pass it).
                com.boldblot.backgammonplyground.ui.positions.FolderAction(
                    if (!narrowed && !marked) ClearKind.BLUNDERS.button else "Clear ${shown.size}", Icons.Default.DeleteSweep,
                ) { if (!narrowed && !marked) clear = ClearKind.BLUNDERS else clearShown = true }
            }
        },
    ) { area ->
        val list = shown
        if (list == null) com.boldblot.backgammonplyground.ui.positions.ListLoading(area)
        else {
            val sel = selected
            BlunderList(
                list, filtered = narrowed, selection = sel, modifier = area, marked = marked,
                colors = settings?.let { com.boldblot.backgammonplyground.ui.board.boardColorsFor(it) } ?: com.boldblot.backgammonplyground.ui.board.BoardColors.gray(),
                mirrored = settings?.mirrorBoard ?: false,
                onKeep = { b -> scope.launch { keepBlunder(app, b, settings?.errorsSort == ErrorsSort.SPLIT); reload() } },
                onDelete = { b ->
                    scope.launch {
                        app.repository.removeBlunder(b.entity.id)
                        reload()
                        com.boldblot.backgammonplyground.ui.positions.offerUndo(scope, snackbar, if (marked) "Position deleted." else "Error deleted.") {
                            app.repository.restoreBlunder(b.entity); reload()
                        }
                    }
                },
                onLongClick = { id -> selected = (sel ?: emptySet()).let { if (id in it) it - id else it + id } },
                onOpen = { id -> if (sel != null) selected = if (id in sel) sel - id else sel + id else onOpen(id) },
            )
        }
    }
    if (clearShown || deleting) {
        val ids = if (deleting) selected.orEmpty().toList() else shown.orEmpty().map { it.entity.id }
        val n = ids.size
        AlertDialog(
            onDismissRequest = { clearShown = false; deleting = false },
            title = { Text("Delete $n error${if (n == 1) "" else "s"}?") },
            text = {
                Text(
                    if (marked) "The ${if (deleting) "selected" else "listed"} positions are removed from New Marked. This cannot be undone."
                    else if (deleting) "The selected errors are removed from New errors. This cannot be undone."
                    else "The errors the filter shows are removed from New errors; the others stay. This cannot be undone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    clearShown = false
                    deleting = false
                    selected = null
                    scope.launch {
                        app.repository.removeBlunders(ids)
                        reload()
                    }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { clearShown = false; deleting = false }) { Text("Cancel") } },
        )
    }
    clear?.let { kind ->
        ClearDialog(kind, onDismiss = { clear = null }) { days ->
            clear = null
            scope.launch {
                kind.run(app, days)
                reload()
            }
        }
    }
    adding?.let { add -> AddErrorsDialog(app, add, onDismiss = { adding = null }) { selected = null; scope.launch { reload() } } }
}

@Composable
private fun HistoryRow(
    m: MatchEntity, onClick: () -> Unit, onDelete: () -> Unit,
    /** When it was played and imported ([LibraryView.dates]). */
    dates: String,
    /** A practice game: it has no result as a match, and never counts. */
    practice: Boolean = false,
    /** Selecting for export: whether this match is selected (null = not selecting). */
    selection: Boolean? = null,
    onToggleStats: () -> Unit,
    onSummary: () -> Unit,
    onQuiz: () -> Unit = {},
    /** Sets the day an imported match was played; null where it is known (a match played here). */
    onPlayedOn: (() -> Unit)? = null,
    onFavourite: () -> Unit = {},
    progress: com.boldblot.backgammonplyground.ui.game.AnalysisProgress? = null,
) {
    val perf = m.humanPerformance?.let { runCatching { AppJson.decodeFromString<PerformanceTotals>(it) }.getOrNull() }
    val watched = Opponent.watchedNames(m.cpuLevel)
    val result = when {
        m.status == MatchStatus.IN_PROGRESS -> "in progress"
        m.status == MatchStatus.ABANDONED -> "abandoned"
        m.length == 0 -> "session ${if (m.humanScore >= m.cpuScore) "+" else ""}${m.humanScore - m.cpuScore}"
        watched != null && m.winner != null -> (if (m.winner == 0) watched.first else watched.second) + " won"
        m.winner == 0 -> "won"
        // Lost before the opponent reached the match length: the match was resigned.
        m.winner == 1 && !m.imported && m.cpuScore < m.length -> "resigned"
        else -> "lost"
    }
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selection != null) Checkbox(checked = selection, onCheckedChange = { onClick() })
            Column(Modifier.weight(1f)) {
                Text(
                    (if (m.favourite) "★ " else "") + (if (practice) "Practice · " else "") +
                        "${if (m.length == 0) "Unlimited" else "${m.length}-pt match"} ${Opponent.versus(m.cpuLevel)}" + if (practice) "" else " · $result",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "$dates · score ${m.humanScore}-${m.cpuScore} · ${m.games} game${if (m.games == 1) "" else "s"}" +
                        if (m.inStats) "" else " · not in statistics",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (progress != null) {
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { (progress.total - progress.left).toFloat() / progress.total },
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    )
                    Text(
                        "Analyzing: ${progress.total - progress.left} of ${progress.total} decisions",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            perf?.pr?.let { Text("PR ${fmt(it)}", style = MaterialTheme.typography.titleSmall) }
            var menu by remember { mutableStateOf(false) }
            if (selection == null) Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Match options") }
                DropdownMenu(menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Summary") }, leadingIcon = { Icon(Icons.Default.BarChart, null) },
                        onClick = { menu = false; onSummary() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (m.favourite) "Remove from favourites" else "Favourite") },
                        leadingIcon = { Icon(if (m.favourite) Icons.Default.Star else Icons.Default.StarBorder, null) },
                        onClick = { menu = false; onFavourite() },
                    )
                    DropdownMenuItem(
                        text = { Text("Quiz this match") }, leadingIcon = { Icon(Icons.Default.School, null) },
                        onClick = { menu = false; onQuiz() },
                    )
                    if (onPlayedOn != null) DropdownMenuItem(
                        text = { Text("Played on…") }, leadingIcon = { Icon(Icons.Default.DateRange, null) },
                        onClick = { menu = false; onPlayedOn() },
                    )
                    // A match between two others never counts in the user's statistics.
                    if (watched == null && !practice) DropdownMenuItem(
                        text = { Text(if (m.inStats) "Exclude from statistics" else "Count in statistics") },
                        onClick = { menu = false; onToggleStats() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") }, leadingIcon = { Icon(Icons.Default.Delete, null) },
                        onClick = { menu = false; onDelete() },
                    )
                }
            }
        }
    }
}

/** Settings → Deep dive. */
@Composable
private fun LearningSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    var table by remember { mutableStateOf(false) }
    Toggle("Book button on the game screen", s.learningButton) { v -> update { it.copy(learningButton = v) } }
    Note("The open book beside Share opens the learning tools. Off: they are under ⋮ → Learning tools.")
    Chips("Temperature map depth", listOf(1, 2, 3), s.tempDepth, { "$it-ply" }) { v -> update { it.copy(tempDepth = v) } }
    Chips("Joker: an equity swing of more than", listOf(0.2f, 0.3f, 0.4f), s.tempJoker, { "%.3f".format(java.util.Locale.US, it) }) { v -> update { it.copy(tempJoker = v) } }
    Note("A roll this far above the average is a joker, this far below it an anti-joker (eXtreme Gammon's default: 0.300).")
    Text("Temperature map colours", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    com.boldblot.backgammonplyground.ui.learning.HeatLegend(s, Modifier.padding(vertical = 4.dp))
    Chips("Shades each way", listOf(1, 2, 3), s.tempSteps, { "$it" }) { v -> update { it.copy(tempSteps = v) } }
    Note("1: only jokers are coloured. 2: also a pale shade for a little better or worse. 3: also a dark shade for the biggest swings. Jokers are always the solid colour or darker.")
    val three = { v: Float -> "%.2f".format(java.util.Locale.US, v) }
    if (s.tempSteps >= 2) Chips("Pale from", listOf(0.05f, 0.1f, 0.15f), s.tempPale, three) { v -> update { it.copy(tempPale = v) } }
    if (s.tempSteps >= 3) Chips("Dark from", listOf(0.5f, 0.6f, 0.8f), s.tempDark, three) { v -> update { it.copy(tempDark = v) } }
    Chips(
        "Colours", com.boldblot.backgammonplyground.ui.learning.HeatPalette.entries.toList(), com.boldblot.backgammonplyground.ui.learning.HeatPalette.of(s), { it.label },
    ) { v -> update { it.copy(tempPalette = v.ordinal) } }
    Toggle("Numbers on the Temperature map", s.tempNumbers) { v -> update { it.copy(tempNumbers = v) } }
    Chips("Practice: what you mark", listOf(false, true), s.practiceAllRolls, { if (it) "Every roll" else "Jokers and anti-jokers" }) { v -> update { it.copy(practiceAllRolls = v) } }
    Note("\"Every roll\": each roll is good or bad by the average.")
    TextButton(onClick = { table = true }) { Text("Match equity table") }
    if (table) com.boldblot.backgammonplyground.ui.components.MetDialog(null) { table = false }
}

@Composable
private fun DeepDiveSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    Toggle("Follow the best plays automatically", s.deepDiveAutoBest) { v -> update { it.copy(deepDiveAutoBest = v) } }
    Note(
        "After a run, the best plays of the versions that no colour slot follows go into the free slots (most often best " +
            "first) and are analyzed where needed. Off: they are listed under the legend as \"Best elsewhere\"; a tap follows one.",
    )
    Text("Initial pass", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(0 to "Off", 1 to "1-ply", 2 to "2-ply", 3 to "3-ply fast").forEach { (n, l) ->
            FilterChip(selected = s.deepDiveInitial == n, onClick = { update { it.copy(deepDiveInitial = n) } }, label = { Text(l) })
        }
    }
    Note(
        "Off: every version is analyzed at the analysis level, one after another. On: every version at this level first, so " +
            "the whole chart is there early, then each at the analysis level.",
    )
    Text("Close plays: within ${"%.3f".format(java.util.Locale.US, s.deepDiveClose)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    Slider(value = s.deepDiveClose, valueRange = 0.005f..0.1f, steps = 18, onValueChange = { v -> update { it.copy(deepDiveClose = (Math.round(v * 200) / 200f).coerceIn(0.005f, 0.1f)) } })
    Note(
        "The grid of two changes can show, in each square, how many plays are within this of the best. The bars and blocks " +
            "of the grid's Colour option use it too: a play at this distance is a thin sliver, the best play fills the square.",
    )
    com.boldblot.backgammonplyground.ui.deepdive.DiveColourSettings(s, update)
}

/** The pages of Settings, each opened from the Settings list. */
enum class SettingsGroup(val title: String) {
    TRAINING("Training"), ANALYSIS("Analysis"), ENGINE("Advanced engine settings"), PLAY("Play"), DISPLAY("Display"),
    QUIZ("Quiz"), FSRS_QUIZ("FSRS Quiz"), POSITIONS("My positions"), DEEP_DIVE("Deep dive"), LEARNING("Learning tools"), DATA("Data and help"),
}

/** One line under a group's name in the Settings list: its main values. */
private fun SettingsGroup.summary(s: Settings): String = when (this) {
    SettingsGroup.TRAINING -> listOf(
        s.trainingMode.label,
        if (s.quietPlay) "analysis ${s.analysisTiming.label.lowercase()}" else s.feedback.label.lowercase(),
    ).joinToString(" · ")
    SettingsGroup.ANALYSIS -> "${s.analysisEngine.label} · ${s.checkerDepth.label()} checker play · ${s.cubeDepth.label(cube = true)} cube" +
        if (s.matchChecker >= 0 || s.matchCube >= 0) " · matches ${s.checkerDepth(true).label()}, cube ${s.cubeDepth(true).label(cube = true)}" else ""
    SettingsGroup.ENGINE -> {
        val cores = Runtime.getRuntime().availableProcessors()
        "Game ${threadsOf(s.gameThreads, cores, false)} · analysis ${threadsOf(s.backgroundThreads, cores, true)}, " +
            "${s.backgroundPriority.label.lowercase()} priority" + if (s.analyzeDuringPlay) "" else ", between games"
    }
    SettingsGroup.PLAY -> listOfNotNull(
        "auto-roll".takeIf { s.autoRoll }, "forced moves".takeIf { s.autoForced }, "bear-off".takeIf { s.autoBearOff },
        when {
            s.confirmDouble && s.confirmPass -> "confirm double and pass"
            s.confirmDouble -> "confirm double"
            s.confirmPass -> "confirm pass"
            else -> null
        },
    ).joinToString(" · ").replaceFirstChar { it.uppercase() }.ifEmpty { "Nothing automatic" }
    SettingsGroup.DISPLAY -> listOfNotNull(
        s.boardTheme.label, "pip counts".takeIf { s.showPips }, "meter: ${s.meter.label.lowercase()}".takeIf { s.meter != MeterMode.OFF },
        "errors in mEq".takeIf { s.errorUnit == ErrorUnit.MEQ },
    ).joinToString(" · ")
    SettingsGroup.QUIZ -> "Right answers, cube questions, repeating, Learned"
    SettingsGroup.FSRS_QUIZ -> if (!s.srsEnabled) "Off" else
        "${s.srsRetentionPct}% remembered · ${if (s.srsUseTime) "Easy under ${s.srsEasyUnderSec} s, Hard over ${s.srsHardOverSec} s" else "time ignored"} · ${if (s.srsNewPerDay == 0) "no limit" else "${s.srsNewPerDay}"} new a day"
    SettingsGroup.POSITIONS -> "Limit ${if (s.positionsMax == 0) "No limit" else s.positionsMax.toString()}, new errors, labels (${s.labelKeys.size} in use), autofilters"
    SettingsGroup.DEEP_DIVE -> if (s.deepDiveAutoBest) "Best plays followed automatically" else "Best plays listed under the legend"
    SettingsGroup.LEARNING -> "Match equity table, Temperature map ${s.tempDepth}-ply, jokers from %.3f".format(java.util.Locale.US, s.tempJoker)
    SettingsGroup.DATA -> "Sync with desktop, your name in exported files, clearing data, error report"
}

/** Settings: the list of groups ([group] null) or one group's page. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    app: PlyGroundApp, onBack: () -> Unit, onSpeedTest: () -> Unit = {},
    group: SettingsGroup? = null, onGroup: (SettingsGroup) -> Unit = {},
) {
    val settings by app.settings.settings.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var clear by remember { mutableStateOf<ClearKind?>(null) }
    fun update(f: (Settings) -> Settings) = scope.launch { app.settings.update(f) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(group?.title ?: "Settings") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        val s = settings ?: return@Scaffold
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            when (group) {
                null -> SettingsGroup.entries.forEach { g ->
                    Column(Modifier.fillMaxWidth().clickable { onGroup(g) }.padding(vertical = 12.dp)) {
                        Text(g.title, style = MaterialTheme.typography.titleMedium)
                        Text(g.summary(s), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
                SettingsGroup.TRAINING -> TrainingSettings(s, ::update)
                SettingsGroup.ANALYSIS -> AnalysisSettings(app, s, ::update, onSpeedTest)
                SettingsGroup.ENGINE -> EngineSettings(s, ::update)
                SettingsGroup.PLAY -> PlaySettings(s, ::update)
                SettingsGroup.DISPLAY -> DisplaySettings(s, ::update)
                SettingsGroup.QUIZ -> QuizSettings(app, s, ::update)
                SettingsGroup.FSRS_QUIZ -> FsrsQuizSettings(s, ::update)
                SettingsGroup.POSITIONS -> PositionsSettings(app, s, ::update) { clear = it }
                SettingsGroup.DEEP_DIVE -> DeepDiveSettings(s, ::update)
                SettingsGroup.LEARNING -> LearningSettings(s, ::update)
                SettingsGroup.DATA -> DataSettings(app, s, ::update) { clear = it }
            }
        }
    }
    clear?.let { kind ->
        ClearDialog(kind, onDismiss = { clear = null }) { days ->
            clear = null
            scope.launch { kind.run(app, days) }
        }
    }
}

@Composable
private fun Note(text: String) =
    Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** A label and a row of chips, one per choice. */
/** [Chips] that show an icon each, on as many lines as they need; [name] is read out. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> IconChips(label: String, options: List<T>, selected: T, name: (T) -> String, icon: @Composable (T) -> Unit, onPick: (T) -> Unit) {
    Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { o -> FilterChip(selected = selected == o, onClick = { onPick(o) }, label = { icon(o) }, modifier = Modifier.semantics { contentDescription = name(o) }) }
    }
}

@Composable
private fun <T> Chips(label: String, options: List<T>, selected: T, name: (T) -> String, enabled: Boolean = true, onPick: (T) -> Unit) {
    Text(
        label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
        color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(options) { o -> FilterChip(selected = selected == o, onClick = { onPick(o) }, enabled = enabled, label = { Text(name(o)) }) }
    }
}

@Composable
private fun TrainingSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    Header("Training mode")
    TrainingMode.entries.forEach { t ->
        LevelRow(t.label, t.description, s.trainingMode == t) { update { it.copy(trainingMode = t) } }
    }
    Header("Which mistakes")
    val during = s.trainingMode != TrainingMode.AFTER_GAME
    FeedbackLevel.entries.forEach { f -> Radio(f.label, s.feedback == f, enabled = during) { update { it.copy(feedback = f) } } }
    if (during && s.feedback == FeedbackLevel.CUSTOM) {
        val mEq = Math.round(s.feedbackCustomError * 1000)
        Text("Minimum error: $mEq mEq", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        Slider(
            value = s.feedbackCustomError,
            valueRange = 0.005f..0.300f,
            steps = 58,
            onValueChange = { v ->
                val snapped = (Math.round(v * 200) / 200f).coerceIn(0.005f, 0.300f)
                update { it.copy(feedbackCustomError = snapped) }
            },
            onValueChangeFinished = { AppLog.i("Training: custom feedback threshold = ${Math.round(s.feedbackCustomError * 1000)} mEq") },
        )
        Text(
            "Inaccuracy > 0 · Error ≥ ${(XgRules.ERROR_THRESHOLD * 1000).toInt()} mEq · Blunder ≥ ${(XgRules.BLUNDER_THRESHOLD * 1000).toInt()} mEq",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (s.trainingMode == TrainingMode.IMMEDIATE) {
        Toggle("Wait for me before the computer continues", s.pauseOnMistake) { v -> update { it.copy(pauseOnMistake = v) } }
        Chips("Analysis depth in this mode", IntuitionDepth.entries, s.intuitionDepth, { it.label }) { v -> update { it.copy(intuitionDepth = v) } }
        Note(
            "Your checker plays and cube decisions are judged at this depth as you play (and kept for the review: " +
                "Analyze again there goes deeper). The engine starts on each decision while you think about it.",
        )
    }
    if (during && !s.quietPlay && Depth.of(s.playCubeCode).plies >= 3) {
        Chips("Quick cube check", QuickCubeCheck.entries, s.quickCubeCheck, { it.label }) { v -> update { it.copy(quickCubeCheck = v) } }
        Note(
            "Cube checks in the endgame are known to slow the game down. A quick check at a lower depth can stand in: " +
                "when it finds doubling a blunder, your roll is judged by it and the deeper check is skipped. To check such " +
                "a position more deeply, use Analyze again in the review.",
        )
    }
    if (during) {
        Toggle("Show the best move's arrows with my move", s.bestMoveArrows) { v -> update { it.copy(bestMoveArrows = v) } }
        Note("Otherwise the board shows only your move; pick the best move in the list to see it.")
    }
    if (!during) Note("After the match, the review lists your errors and blunders.")
    Note("Errors and blunders use eXtreme Gammon's thresholds: more than 0.020 and 0.080 equity (×1.5 in 1-point matches).")
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Analysis during play")
    if (s.quietPlay) {
        AnalysisTiming.entries.forEach { t ->
            LevelRow(t.label, t.description, s.analysisTiming == t) { update { it.copy(analysisTiming = t) } }
        }
    }
    Note(
        if (s.quietPlay) "Applies while nothing is shown during play: after the match, or immediately with Which mistakes set to Off."
        else "Your decisions are analyzed as you play, to show your mistakes. With \"Show mistakes after the match\", or " +
            "Which mistakes set to Off, the analysis can run in the background instead, or not at all.",
    )
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("After each game")
    Toggle("Show the summary after each game", s.gameSummary) { v -> update { it.copy(gameSummary = v) } }
    Note("PR, rating, luck and errors for both players. The end of a match always shows it, and the game's ⋮ menu has the last game's summary.")
}

/** The slider of a fixed quiz level (right or neutral answers). */
@Composable
private fun QuizFixedLevel(value: Float, note: String, unit: com.boldblot.backgammonplyground.data.ErrorUnit, onChange: (Float) -> Unit) {
    Text("Fixed level: ${errWithUnit(value.toDouble(), unit)}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    Slider(
        value = value, valueRange = NewErrors.MIN_ERROR..NewErrors.MAX_ERROR, steps = 95,
        onValueChange = { v -> onChange((Math.round(v * 200) / 200f).coerceIn(NewErrors.MIN_ERROR, NewErrors.MAX_ERROR)) },
    )
    Note(note)
}

/** The slider of an adaptive quiz level: a share of the library's average error; an answer up to it is [what] ("right", "neutral"). */
@Composable
private fun QuizAdaptiveLevel(app: PlyGroundApp, ratio: Float, what: String, unit: com.boldblot.backgammonplyground.data.ErrorUnit, onChange: (Float) -> Unit) {
    val average by produceState<Float?>(null) { value = libraryAverageError(app) }
    Text("Share of the library's average: ${Math.round(ratio * 100)}%", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
    Slider(
        value = ratio, valueRange = 0.1f..1.5f, steps = 27,
        onValueChange = { v -> onChange((Math.round(v * 20) / 20f).coerceIn(0.1f, 1.5f)) },
    )
    val now = NewErrors.adaptiveThreshold(NewErrors.MIN_ERROR, ratio, average)
    Note(
        "An answer is $what when it costs up to this share of the average error in My positions, and never less than " +
            "${errWithUnit(NewErrors.MIN_ERROR.toDouble(), unit)}. Library average now: " +
            (average?.let { errWithUnit(it.toDouble(), unit) } ?: "no errors yet") + " · level now: ${errWithUnit(now.toDouble(), unit)}.",
    )
}

/** A value with − and + buttons, for the FSRS Quiz page. */
@Composable
private fun SrsStepper(label: String, value: String, enabled: Boolean = true, canLess: Boolean, canMore: Boolean, onLess: () -> Unit, onMore: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
            color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = onLess, enabled = enabled && canLess) { Icon(Icons.Default.Remove, "Less") }
        Text(value, style = MaterialTheme.typography.titleMedium, color = if (enabled) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant)
        IconButton(onClick = onMore, enabled = enabled && canMore) { Icon(Icons.Default.Add, "More") }
    }
}

/**
 * The Easy | Good | Hard time bar of Settings → FSRS Quiz (0.11.4): two thumbs on one scale, 1 s up to [Settings.srsTimeScaleSec] (a ± row sets
 * that maximum). The values are saved when a thumb is let go.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SrsTimeBar(s: Settings, enabled: Boolean, update: (f: (Settings) -> Settings) -> Unit) {
    val scale = s.srsTimeScaleSec
    var easy by remember(s.srsEasyUnderSec, scale) { mutableIntStateOf(s.srsEasyUnderSec) }
    var hard by remember(s.srsHardOverSec, scale) { mutableIntStateOf(s.srsHardOverSec) }
    val dim = MaterialTheme.colorScheme.onSurfaceVariant
    SrsStepper(
        "Bar goes up to", "$scale s", enabled, scale > SRS_SCALE_MIN, scale < SRS_SCALE_MAX,
        { setScale(s, scale - SRS_SCALE_STEP, update) },
        { setScale(s, scale + SRS_SCALE_STEP, update) },
    )
    Text(
        "Right in under $easy s: Easy  ·  $easy–$hard s: Good  ·  over $hard s: Hard", Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.bodyMedium, color = if (enabled) Color.Unspecified else dim,
    )
    RangeSlider(
        value = easy.toFloat()..hard.toFloat(),
        onValueChange = { r ->
            var e = Math.round(r.start); var h = Math.round(r.endInclusive)
            if (h <= e) { if (e != easy) e = h - 1 else h = e + 1 }
            if (e < SRS_TIME_MIN) { e = SRS_TIME_MIN; h = e + 1 }
            if (h > scale) { h = scale; e = h - 1 }
            easy = e; hard = h
        },
        onValueChangeFinished = {
            val (e, h, sc) = fitSrsTimes(easy, hard, scale)
            if (e != s.srsEasyUnderSec || h != s.srsHardOverSec) {
                AppLog.i("FSRS time bar: Easy under ${s.srsEasyUnderSec} s -> $e s, Hard over ${s.srsHardOverSec} s -> $h s (bar to $sc s)")
                update { it.copy(srsEasyUnderSec = e, srsHardOverSec = h, srsTimeScaleSec = sc) }
            }
        },
        valueRange = SRS_TIME_MIN.toFloat()..scale.toFloat(), steps = scale - SRS_TIME_MIN - 1, enabled = enabled,
    )
    // The three bands under the bar, sized like the bar (the thumbs sit 10 dp in from each end).
    val span = (scale - SRS_TIME_MIN).toFloat()
    val bands = listOf(
        Triple("Easy", (easy - SRS_TIME_MIN) / span, MaterialTheme.colorScheme.tertiaryContainer),
        Triple("Good", (hard - easy) / span, MaterialTheme.colorScheme.secondaryContainer),
        Triple("Hard", (scale - hard) / span, MaterialTheme.colorScheme.errorContainer),
    )
    Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        bands.forEach { (name, share, colour) ->
            if (share > 0f) Box(
                Modifier.weight(share).height(24.dp).background(if (enabled) colour else colour.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) { if (share >= 0.12f) Text(name, style = MaterialTheme.typography.labelSmall, color = if (enabled) Color.Unspecified else dim, maxLines = 1) }
        }
    }
}

/** Sets the bar's maximum (a lower one cuts Hard, and Easy with it, to fit). */
private fun setScale(s: Settings, scale: Int, update: (f: (Settings) -> Settings) -> Unit) {
    val (e, h, sc) = fitSrsTimes(s.srsEasyUnderSec, s.srsHardOverSec, scale.coerceIn(SRS_SCALE_MIN, SRS_SCALE_MAX), raiseScale = false)
    AppLog.i("FSRS time bar: bar to ${s.srsTimeScaleSec} s -> $sc s, Easy $e s, Hard $h s")
    update { it.copy(srsEasyUnderSec = e, srsHardOverSec = h, srsTimeScaleSec = sc) }
}

/**
 * Settings → FSRS Quiz (0.11.0): the Due order of the quiz, how often positions come back, and how an answer is graded.
 * The grade is worked out when the answer is given and kept with it, so a change here affects only the answers to come.
 */
@Composable
private fun FsrsQuizSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    val on = s.srsEnabled
    Toggle("Spaced repetition", on) { v -> update { it.copy(srsEnabled = v) } }
    Note(
        "The quiz order Due asks the positions that are about to slip from your memory, then new ones, with the FSRS scheduler. " +
            "Each answer you give to a position in My positions moves its next review: a missed one comes back soon, " +
            "an easy one after longer and longer. Learned positions are never asked.",
    )
    Header("How often positions come back")
    Chips(
        "Preset", com.boldblot.backgammonplyground.data.ReviewIntensity.entries,
        com.boldblot.backgammonplyground.data.ReviewIntensity.entries.firstOrNull { it.percent == s.srsRetentionPct }, { it?.label ?: "" }, enabled = on,
    ) { v -> update { it.copy(srsRetentionPct = v?.percent ?: it.srsRetentionPct) } }
    SrsStepper(
        "Remembered when it comes back", "${s.srsRetentionPct}%", on,
        s.srsRetentionPct > SRS_RETENTION_MIN, s.srsRetentionPct < SRS_RETENTION_MAX,
        { update { it.copy(srsRetentionPct = (it.srsRetentionPct - 1).coerceAtLeast(SRS_RETENTION_MIN)) } },
        { update { it.copy(srsRetentionPct = (it.srsRetentionPct + 1).coerceAtMost(SRS_RETENTION_MAX)) } },
    )
    Note(
        "How sure you want to be of a position when it returns. Higher: it comes back sooner and you review more (Intensive, 93%, is for a " +
            "tournament); lower: later and fewer (Light, 82%). Balanced is 88%.",
    )
    Chips("New positions per day", listOf(5, 10, 20, 0), s.srsNewPerDay, { if (it == 0) "No limit" else it.toString() }, enabled = on) { v -> update { it.copy(srsNewPerDay = v) } }
    Note("How many positions you have never answered the Due quiz serves in a day, so that five matches in a weekend do not pile up.")
    Header("Quick quiz")
    Toggle("Align Quick Quiz", s.srsAlignQuick, enabled = on) { v -> update { it.copy(srsAlignQuick = v) } }
    Note(
        "The ⚡ quick quiz asks the Due order: all positions, the number set below at most, missed ones come back in the round, no clock. " +
            "Saving another quick quiz in the quiz menu turns this off.",
    )
    Chips(
        "Positions per quick quiz", com.boldblot.backgammonplyground.ui.positions.QuizSpec.SIZES, s.srsQuickLimit,
        { com.boldblot.backgammonplyground.ui.positions.QuizSpec.sizeLabel(it) }, enabled = on && s.srsAlignQuick,
    ) { v ->
        AppLog.i("Setting: positions per quick quiz = ${com.boldblot.backgammonplyground.ui.positions.QuizSpec.sizeLabel(v)}")
        update { it.copy(srsQuickLimit = v) }
    }
    Note("All asks everything that is due, then today's new positions. Hold the ⚡ button to pick a number for one quiz.")
    Toggle("Quick quiz colours", s.srsQuickColours, enabled = on && s.srsAlignQuick) { v -> update { it.copy(srsQuickColours = v) } }
    Note("Red with a white ⚡ while positions are due or new ones are left today; white with a green ⚡ when nothing is due.")
    Toggle("Show the number waiting", s.srsQuickCount, enabled = on && s.srsAlignQuick) { v -> update { it.copy(srsQuickCount = v) } }
    Note("The button shows how many positions are due or new today instead of the ⚡, and widens to fit. With nothing waiting it shows the ⚡.")
    Header("Score")
    Toggle("Count repeats in the score", s.srsCountRepeats) { v ->
        AppLog.i("Setting: count repeats in the quiz score = $v")
        update { it.copy(srsCountRepeats = v) }
    }
    Note("Off: only your first answer to each card counts in the quiz score and the statistics; the cards brought back are practice.")
    Header("Grading an answer")
    Note(
        "Each answer is graded Again, Hard, Good or Easy, and the grade is kept with the answer: changing the rules below affects only the " +
            "answers you give from now on, and the schedule on your phone and desktop stays the same. A missed answer is always Again. " +
            "On the answer you can still say I guessed (Again), Felt hard or Easy.",
    )
    Toggle("The time you take decides Easy and Hard", s.srsUseTime, enabled = on) { v -> update { it.copy(srsUseTime = v) } }
    val timed = on && s.srsUseTime
    SrsTimeBar(s, timed, update)
    Note(
        "The two thumbs are the borders: a right answer before the first is Easy, after the second Hard, and in between Good. " +
            "The time counts only while the quiz is in front of you. Off: every right answer is Good. " +
            "A timed quiz counts the time on its clock.",
    )
    Chips(
        "A neutral answer counts as", listOf(com.boldblot.backgammonplyground.core.Fsrs.Rating.AGAIN, com.boldblot.backgammonplyground.core.Fsrs.Rating.HARD, com.boldblot.backgammonplyground.core.Fsrs.Rating.GOOD),
        s.srsNeutralGrade, { it.label }, enabled = on,
    ) { v -> update { it.copy(srsNeutralGrade = v) } }
    Note("A neutral answer is not right but within the level set in Settings → Quiz. Hard (the default) brings it back sooner than Good.")
    Header("Mastered")
    Chips("Mastered when it lasts", listOf(60, 90, 120, 180), s.srsMasteredDays, { "$it days" }, enabled = on) { v -> update { it.copy(srsMasteredDays = v) } }
    Note(
        "A position is mastered when your memory of it is set to last this many days (its stability) and you have not forgotten it for 180 days. " +
            "With spaced repetition on, this replaces the balance rule of Settings → Quiz: Move to Learned (there) moves a mastered position to Learned; " +
            "with that off, the answer offers it. The right and missed counts are still kept.",
    )
    Header("Recurring trouble")
    Chips("Forgotten", listOf(3, 4, 5, 6, 0), s.srsLeechLapses, { if (it == 0) "Off" else "$it times" }, enabled = on) { v -> update { it.copy(srsLeechLapses = v) } }
    Note("A position you answered wrong again after you had learned it, this many times, is marked on its answer and in the statistics, with shortcuts to add a note or to tweak it in Deep dive.")
    Header("Board")
    Toggle("Flip the board at random", s.srsFlip, enabled = on) { v -> update { it.copy(srsFlip = v) } }
    Note("In the Due order each card is shown mirrored left to right half of the time, so you read the structure and not the screen layout. Moves and arrows follow the flip.")
    TextButton(onClick = {
        val d = Settings()
        update {
            it.copy(
                srsRetentionPct = d.srsRetentionPct, srsNewPerDay = d.srsNewPerDay, srsUseTime = d.srsUseTime,
                srsEasyUnderSec = d.srsEasyUnderSec, srsHardOverSec = d.srsHardOverSec, srsTimeScaleSec = d.srsTimeScaleSec, srsNeutralGrade = d.srsNeutralGrade,
                srsMasteredDays = d.srsMasteredDays, srsLeechLapses = d.srsLeechLapses, srsFlip = d.srsFlip,
            )
        }
    }, enabled = on) { Text("Reset to the defaults") }
}

/** Settings → Quiz: what counts as a right answer, the cube questions, repeating missed positions, Learned. */
@Composable
private fun QuizSettings(app: PlyGroundApp, s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    val scope = rememberCoroutineScope()
    val unit = LocalErrorUnit.current
    val custom = s.trainingPlan == com.boldblot.backgammonplyground.data.TrainingPlan.CUSTOM
    Header("Right answers")
    if (!custom) Note("The level for a right answer follows the training plan (Settings → My positions → New errors). Choose Custom there to set it here.")
    if (custom) {
        Chips("A right answer is", QuizCorrect.entries, s.quizCorrect, { it.label }) { v -> update { it.copy(quizCorrect = v) } }
        when (s.quizCorrect) {
            QuizCorrect.NOT_ERROR -> Note("Anything within ${errWithUnit(XgRules.ERROR_THRESHOLD.toDouble(), unit)} of the best play.")
            QuizCorrect.BEST_ONLY -> Note("Only the best play.")
            QuizCorrect.FIXED -> QuizFixedLevel(s.quizFixedError, "An answer costing up to this much is right.", unit) { v -> update { it.copy(quizFixedError = v) } }
            QuizCorrect.ADAPTIVE -> QuizAdaptiveLevel(app, s.quizAdaptiveRatio, "right", unit) { v -> update { it.copy(quizAdaptiveRatio = v) } }
        }
    }
    // The neutral level stays free under a training plan: the plan sets the right level only.
    Chips("A neutral answer is", QuizNeutral.entries, s.quizNeutral, { it.label }) { v -> update { it.copy(quizNeutral = v) } }
    when (s.quizNeutral) {
        QuizNeutral.NOT_ERROR -> Note("Not right, but within ${errWithUnit(XgRules.ERROR_THRESHOLD.toDouble(), unit)} of the best play.")
        QuizNeutral.NOT_BLUNDER -> Note("Not right, but within ${errWithUnit(XgRules.BLUNDER_THRESHOLD.toDouble(), unit)} of the best play: only a blunder is missed.")
        QuizNeutral.FIXED -> QuizFixedLevel(s.quizNeutralFixedError, "An answer that is not right and costs up to this much is neutral.", unit) { v -> update { it.copy(quizNeutralFixedError = v) } }
        QuizNeutral.ADAPTIVE -> QuizAdaptiveLevel(app, s.quizNeutralAdaptiveRatio, "neutral", unit) { v -> update { it.copy(quizNeutralAdaptiveRatio = v) } }
    }
    Note(
        "A neutral answer counts neither as right nor as missed, so the position's balance stays as it is. " +
            "With the neutral level at or below the level for a right answer, no answer is neutral.",
    )
    Note("Your own saved answer, when you set one, decides instead.")
    Chips("My cube decisions", com.boldblot.backgammonplyground.data.QuizMyCube.entries, s.quizMyCube, { it.label }) { v -> update { it.copy(quizMyCube = v) } }
    Note("Full decision: no double, too good, double/take or double/pass. With fewer answers the opponent's answer to the double isn't asked.")
    Chips("When I'm doubled", com.boldblot.backgammonplyground.data.QuizTheirCube.entries, s.quizTheirCube, { it.label }) { v -> update { it.copy(quizTheirCube = v) } }
    Note(
        when (s.quizTheirCube) {
            com.boldblot.backgammonplyground.data.QuizTheirCube.TAKE_PASS -> "Take or pass (or beaver)."
            com.boldblot.backgammonplyground.data.QuizTheirCube.THEN_DOUBLE -> "After take or pass: was the opponent's double right? The answer is right only when both parts are."
            com.boldblot.backgammonplyground.data.QuizTheirCube.FLIP -> "The board turns: you are the doubler and give the full decision (no double, too good, double/take, double/pass)."
        },
    )
    Toggle("Show the position's labels after answering", s.quizLabels) { v -> update { it.copy(quizLabels = v) } }
    Toggle("Repeat missed positions until all are right", s.quizRepeat) { v -> update { it.copy(quizRepeat = v) } }
    Note("Each position counts its right, neutral and missed answers; its balance is right minus missed. The Filter menus can pick positions by them, and by the trend of the last answer against the one before (Improved, Same, Worse).")
    Toggle("Move to Learned", s.quizAutoDelete) { v -> update { it.copy(quizAutoDelete = v) } }
    // A lower threshold: offer to go through the positions now (otherwise each is checked at its next answer).
    var lowerTo by remember { mutableStateOf<Int?>(null) }
    Chips("When the balance reaches", listOf(2, 3, 4, 5, 10), s.quizDeleteAt, { "+$it" }, enabled = s.quizAutoDelete && !s.srsEnabled) { v ->
        if (v < s.quizDeleteAt) lowerTo = v
        update { it.copy(quizDeleteAt = v) }
    }
    lowerTo?.let { v ->
        val waiting by produceState<Int?>(null, v) { value = app.positions.atBalance(v).size }
        AlertDialog(
            onDismissRequest = { lowerTo = null },
            title = { Text("Go through My positions now?") },
            text = {
                Text(
                    (waiting?.let { n -> if (n == 0) "No position is at +$v or more yet. " else "$n position${if (n == 1) " is" else "s are"} at +$v or more. " } ?: "") +
                        (if (s.quizLearned) "Move them to Learned now? " else "Learned is off, so they would be deleted from My positions. Delete them now? ") +
                        "If not, each one is checked after the next time you answer it.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    lowerTo = null
                    scope.launch { app.positions.settleAtBalance(v, s.quizLearned, s.learnedKeep) }
                }, enabled = (waiting ?: 0) > 0) { Text(if (s.quizLearned) "Move to Learned" else "Delete them") }
            },
            dismissButton = { TextButton(onClick = { lowerTo = null }) { Text("Not now") } },
        )
    }
    Note(
        when {
            s.srsEnabled && s.quizAutoDelete -> "FSRS Quiz decides: a position " + (if (s.quizLearned) "moves to Learned" else "is deleted from My positions") + " when it is mastered (Settings → FSRS Quiz), not by its balance."
            !s.quizAutoDelete -> "Off: positions stay in My positions however often you answer them right."
            s.quizLearned -> "A position whose balance reaches +${s.quizDeleteAt} after a right answer moves to Learned (My positions → Learned): " +
                "out of the quiz and the folders, until you put it back."
            else -> "A position whose balance reaches +${s.quizDeleteAt} after a right answer is deleted from My positions and all its folders."
        },
    )
    Toggle("Learned", s.quizLearned, enabled = s.quizAutoDelete) { v -> update { it.copy(quizLearned = v) } }
    Chips("Learned keeps", listOf(20, 50, 100, 200, 500), s.learnedKeep, { it.toString() }, enabled = s.quizAutoDelete && s.quizLearned) { v ->
        update { it.copy(learnedKeep = v) }
        scope.launch { app.positions.trimLearned(v) }
    }
    Note(
        "Learned is a bin for the positions the quiz has taught you: you can still put them back. It keeps the newest ${s.learnedKeep}; " +
            "older ones are deleted. Off: learned positions are deleted at once.",
    )
    Header("Analysis in the quiz")
    Toggle("Analyze again what is below the standard", s.quizReanalyze) { v -> update { it.copy(quizReanalyze = v) } }
    Note(
        "When a position comes up, its analysis is made again if it is shallower than the quiz standard below " +
            "(or was stopped early). An analysis by another engine (one read from an XG or GNU file, or one made by an " +
            "engine the app no longer has) is left alone. The new analysis replaces the saved one and the answer is " +
            "judged by it.",
    )
    Toggle("Own quiz standard", s.quizOwnDepths) { v -> update { it.copy(quizOwnDepths = v) } }
    Note(
        "Off: the quiz standard is the depths of Settings → Analysis. On: the depths below, for the quiz only (a position " +
            "without analysis is analyzed at them too); games, Analyze Position and My positions keep Settings → Analysis.",
    )
    if (s.quizOwnDepths) {
        Text("Unlimited games", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        Text("Checker play depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        CheckerDepthPicker(s.quizCheckerDepth(false), false) { d -> update { it.copy(quizChecker = d.code) } }
        Text("Cube decision depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        CubeDepthPicker(s.quizCubeDepth(false), false) { d -> update { it.copy(quizCube = d.code) } }
        Text("Match play", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
        val games = s.analysisEngine == EngineKind.PURETD
        Text("Checker play depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        CheckerDepthPicker(s.quizCheckerDepth(true), games) { d -> update { it.copy(quizMatchChecker = d.code) } }
        Text("Cube decision depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        CubeDepthPicker(s.quizCubeDepth(true), games) { d -> update { it.copy(quizMatchCube = d.code) } }
        if (games) Note(GAME_SEARCH_NOTE)
    }
    Toggle("Keep analyses from other programs", s.quizKeepForeign, enabled = s.quizReanalyze) { v -> update { it.copy(quizKeepForeign = v) } }
    Note("On: an analysis read from an XG or GNU file is never replaced. Off: it counts as below the standard.")
    Chips("Analyze ahead", listOf(0, 1, 2, 3, 5, 10), s.quizLookAhead, { if (it == 0) "Off" else "$it" }) { v ->
        com.boldblot.backgammonplyground.AppLog.i("Setting: quiz look-ahead = $v cards")
        update { it.copy(quizLookAhead = v) }
    }
    Note(
        "While you answer, the next cards that need it (no analysis, or one below the standard) are analyzed, so their answers " +
            "rarely wait. Outside a game this uses all cores and the GPU; during a game, the background analysis's threads. " +
            "More cards ahead means more searches you may never reach. Default: 2.",
    )
    if (s.quizLookAhead > 0) {
        Toggle("My answer goes first", s.quizAnswerFirst) { v ->
            com.boldblot.backgammonplyground.AppLog.i("Setting: quiz answer goes first = $v")
            update { it.copy(quizAnswerFirst = v) }
        }
        Note(
            "On: when judging your answer needs a search (a play the analysis did not include), the card being analyzed ahead " +
                "stops at once and is analyzed again afterwards. Off: your answer waits for that card to finish.",
        )
    }
    Header("Quick quiz")
    Chips("Button beside My positions", listOf(false, true), s.quickQuizRight, { if (it) "Right" else "Left" }) { v -> update { it.copy(quickQuizRight = v) } }
    Note("The ⚡ button on the main screen starts the quick quiz: all positions, 10, random, or what you saved with \"Save as quick quiz\" in the quiz menu. While Align Quick Quiz (Settings → FSRS Quiz) is on, it asks the Due order instead and your saved quick quiz waits.")
}

/** Settings → My positions: New errors (with the training plan), the labels (automatic ones on or off, the player's own) and the autofilters. */
@Composable
private fun PositionsSettings(app: PlyGroundApp, s: Settings, update: (f: (Settings) -> Settings) -> Unit, onClear: (ClearKind) -> Unit) {
    val scope = rememberCoroutineScope()
    val unit = LocalErrorUnit.current
    val custom = s.trainingPlan == com.boldblot.backgammonplyground.data.TrainingPlan.CUSTOM
    Header("Limit")
    val presets = listOf(500, 1000, 2000, 5000, 10000, 0)
    var customLimitDialog by remember { mutableStateOf(false) }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(presets) { v ->
            FilterChip(
                selected = s.positionsMax == v,
                onClick = {
                    com.boldblot.backgammonplyground.AppLog.i("Setting: My positions limit = $v")
                    update { it.copy(positionsMax = v) }
                },
                label = { Text(if (v == 0) "Unlimited" else v.toString()) },
            )
        }
        item {
            FilterChip(
                selected = s.positionsMax !in presets,
                onClick = { customLimitDialog = true },
                label = { Text(if (s.positionsMax !in presets) "Custom (${s.positionsMax})…" else "Custom…") },
            )
        }
    }
    if (customLimitDialog) {
        var text by remember { mutableStateOf(if (s.positionsMax >= 100) s.positionsMax.toString() else "1000") }
        val parsed = text.toIntOrNull()
        val valid = parsed != null && parsed >= 100
        AlertDialog(
            onDismissRequest = { customLimitDialog = false },
            title = { Text("Custom positions limit") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter(Char::isDigit).take(7) },
                    label = { Text("Maximum positions (at least 100)") },
                    isError = !valid,
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = valid,
                    onClick = {
                        customLimitDialog = false
                        val v = parsed!!
                        AppLog.i("Setting: My positions custom limit = $v")
                        update { it.copy(positionsMax = v) }
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { customLimitDialog = false }) { Text("Cancel") } },
        )
    }
    Note(
        "My positions takes no new positions past this number (Learned ones do not count); errors then wait in New errors. " +
            "Before you raise it, check the free space on your phone (Android Settings → Storage).",
    )
    Header("New errors")
    Text("Training plan", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
    Chips("Plan", com.boldblot.backgammonplyground.data.TrainingPlan.entries, s.trainingPlan, { it.label }) { v -> update { it.withPlan(v) } }
    Note(
        s.trainingPlan.level?.let { level ->
            val l = errWithUnit(level.toDouble(), unit)
            "Mistakes of at least $l are kept for My positions, and a quiz answer costing up to $l counts as right."
        } ?: "Set the level for New errors and the level for the quiz separately, below.",
    )
    // A plan fixes the level: only the methods that use it as it is.
    val methods = if (custom) ErrorsMode.entries else listOf(ErrorsMode.MANUAL, ErrorsMode.AUTOMATIC)
    Chips("Method", methods, s.errorsMode, { it.label }) { v -> update { it.copy(errorsMode = v) } }
    // The minimum, in the error unit of Settings → Display: up to 0.5, only enormous blunders.
    if (custom) Text(
        "Minimum error: ${errWithUnit(s.errorMin.toDouble(), unit)}" + when {
            s.errorMin <= XgRules.ERROR_THRESHOLD + 0.0001f -> " (every error)"
            s.errorMin <= XgRules.BLUNDER_THRESHOLD + 0.0001f && s.errorMin >= XgRules.BLUNDER_THRESHOLD - 0.0001f -> " (blunders)"
            else -> ""
        },
        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
    )
    if (custom) Slider(
        value = s.errorMin, valueRange = NewErrors.MIN_ERROR..NewErrors.MAX_ERROR, steps = 95,
        onValueChange = { v -> update { it.copy(errorMin = (Math.round(v * 200) / 200f).coerceIn(NewErrors.MIN_ERROR, NewErrors.MAX_ERROR)) } },
    )
    when (s.errorsMode) {
        ErrorsMode.MANUAL -> Note(
            "Manual: errors of at least the minimum go to New errors (the button next to Quiz). Go through them there " +
                "and add the ones you keep to My positions.",
        )
        ErrorsMode.AUTOMATIC -> Note("Errors of at least the minimum go straight to My positions, sorted as set below.")
        ErrorsMode.ADAPTIVE -> {
            val average by produceState<Float?>(null, s.errorsMode, s.averageBasis) { value = libraryAverageError(app) }
            Text(
                "Share of the library's average: ${Math.round(s.adaptiveRatio * 100)}%",
                style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
            )
            Slider(
                value = s.adaptiveRatio, valueRange = 0.5f..1.5f, steps = 19,
                onValueChange = { v -> update { it.copy(adaptiveRatio = Math.round(v * 20) / 20f) } },
            )
            val now = NewErrors.adaptiveThreshold(s.errorMin, s.adaptiveRatio, average)
            Note(
                "Experimental. An error goes straight to My positions when it costs more than ${Math.round(s.adaptiveRatio * 100)}% " +
                    "of the average error in My positions, and at least the minimum. As the library fills with bigger " +
                    "errors, the bar rises. Library average now: " +
                    (average?.let { errWithUnit(it.toDouble(), unit) } ?: "no errors yet") + " · bar now: ${errWithUnit(now.toDouble(), unit)}.",
            )
        }
        ErrorsMode.TOP_X -> {
            Chips("Errors per match", listOf(1, 2, 3, 5, 10), s.topX, { "$it" }) { v -> update { it.copy(topX = v) } }
            Note(
                "At the end of each match (an unlimited session: when you end it) its ${s.topX} biggest errors of at least the " +
                    "minimum go to My positions, checker and cube together.",
            )
        }
    }
    Toggle("Include marked positions", s.fileMarked) { v -> update { it.copy(fileMarked = v) } }
    Note(
        if (s.fileMarked) "A position you mark while playing goes through the automatic filing too once it is analyzed (your " +
            "automatic folders and the method above); one that is filed leaves New Marked, keeping its Marked label."
        else "Positions you mark while playing wait in New Marked until you add them.",
    )
    if (s.errorsMode != ErrorsMode.MANUAL) {
        Chips("Sort into", ErrorsSort.entries, s.errorsSort, { it.label }) { v -> update { it.copy(errorsSort = v) } }
        Note("The Checker and Cube folders are made when needed.")
        Chips("New errors keeps the newest", listOf(20, 50, 100, 200), s.excludedKeep, { "$it" }) { v -> update { it.copy(excludedKeep = v) } }
        Note(
            "The errors the method leaves out wait in New errors (next to Quiz in My positions), so you can still add " +
                "one by hand. The oldest go when there are more.",
        )
    }
    Note("Your autofilters (below) take the errors they match in both cases.")
    Text("Average error is based on", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    Chips("Average error", com.boldblot.backgammonplyground.core.AverageBasis.entries, s.averageBasis, { it.label }) { v -> update { it.copy(averageBasis = v) } }
    Note(
        "The average error in My positions feeds the Adaptive levels (New errors and the quiz). Original error: what " +
            "was played in the game. Original error and last answer: the two averaged per position, so a position " +
            "you now answer well weighs less. Last answer only: the quiz answer. A position without a last answer " +
            "(or without a game play) counts the one it has.",
    )
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Automatic labels")
    Note(
        "Every error and saved position gets labels from what it is, for the Filter menus of New errors, My positions " +
            "and the quiz. A position's labels can be changed on it. Turn off the ones you don't use: they leave the menus " +
            "and the positions' tags, and come back if you turn them on again. The themes are guesses by rule of thumb.",
    )
    AutoLabel.entries.groupBy { it.group }.forEach { (group, labels) ->
        Text(group.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
        labels.forEach { l ->
            val on = l.name !in s.labelsOff
            Row(
                Modifier.fillMaxWidth().toggleable(on, role = Role.Switch) { v ->
                    update { it.copy(labelsOff = if (v) it.labelsOff - l.name else it.labelsOff + l.name) }
                }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(l.title)
                    Text(l.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = on, onCheckedChange = null)
            }
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("My labels")
    Note("Your own labels: put them on a saved position with its Labels button. They are in the Filter menus of My positions and the quiz.")
    var renaming by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<String?>(null) }
    s.myLabels.forEach { name ->
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f))
            IconButton(onClick = { renaming = name }) { Icon(Icons.Default.Edit, "Rename $name") }
            IconButton(onClick = { deleting = name }) { Icon(Icons.Default.Delete, "Delete $name") }
        }
    }
    var newLabel by remember { mutableStateOf("") }
    fun taken(n: String) = s.myLabels.any { it.equals(n, ignoreCase = true) } || AutoLabel.entries.any { it.title.equals(n, ignoreCase = true) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newLabel, onValueChange = { newLabel = it.replace("\n", "").take(30) }, singleLine = true,
            label = { Text("New label") }, modifier = Modifier.weight(1f),
        )
        IconButton(onClick = {
            val n = newLabel.trim()
            if (n.isNotEmpty() && !taken(n)) update { it.copy(myLabels = it.myLabels + n) }
            newLabel = ""
        }, enabled = newLabel.isNotBlank() && !taken(newLabel.trim())) { Icon(Icons.Default.Add, "Add label") }
    }
    renaming?.let { old ->
        var text by remember(old) { mutableStateOf(old) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename label") },
            text = { OutlinedTextField(value = text, onValueChange = { text = it.replace("\n", "").take(30) }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val n = text.trim()
                    renaming = null
                    if (n.isNotEmpty() && n != old && !taken(n)) {
                        update { it.copy(myLabels = it.myLabels.map { l -> if (l == old) n else l }) }
                        scope.launch { app.positions.renameLabel(old, n) }
                    }
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancel") } },
        )
    }
    deleting?.let { name ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete \u201c$name\u201d?") },
            text = { Text("The label is taken off every position that has it. The positions stay.") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    update { it.copy(myLabels = it.myLabels - name) }
                    scope.launch { app.positions.deleteLabel(name) }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("My autofilters")
    Note(
        "An autofilter puts every new error that matches all its conditions straight into its own folder, and the " +
            "error skips New errors. Labels that can't both be true (Checker or Cube, Contact or Race, Unlimited or Match…) " +
            "count as either.",
    )
    var filters by remember { mutableStateOf<List<CategoryCount>>(emptyList()) }
    suspend fun reload() { filters = app.positions.categories().filter { it.filter != null && !app.positions.isSortFolder(it.filter) && it.filter != com.boldblot.backgammonplyground.data.PositionsRepository.FAVOURITES } }
    LaunchedEffect(Unit) { reload() }
    var ending by remember { mutableStateOf<CategoryCount?>(null) }
    filters.forEach { c ->
        Row(
            Modifier.fillMaxWidth().toggleable(c.autoAdd, role = Role.Switch) { v ->
                scope.launch { app.positions.setAutoAdd(c.id, v); reload() }
            }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(c.name)
                Text(
                    "${autofilterText(Labels.decode(c.filter.orEmpty()))} · ${c.count} position${if (c.count == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { ending = c }) { Icon(Icons.Default.Delete, "Delete autofilter ${c.name}") }
            Switch(checked = c.autoAdd, onCheckedChange = null)
        }
    }
    var adding by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { adding = true }, modifier = Modifier.padding(top = 4.dp)) {
        Icon(Icons.Default.Add, null)
        Spacer(Modifier.width(6.dp))
        Text("New autofilter")
    }
    if (adding) {
        NewAutofilterDialog(s, onDismiss = { adding = false }) { name, filter ->
            adding = false
            scope.launch { app.positions.addAutofilter(name, filter); reload() }
        }
    }
    ending?.let { c ->
        AlertDialog(
            onDismissRequest = { ending = null },
            title = { Text("Delete autofilter \u201c${c.name}\u201d?") },
            text = { Text("The folder and its positions stay; it just stops collecting new errors.") },
            confirmButton = {
                TextButton(onClick = {
                    ending = null
                    scope.launch { app.positions.removeAutofilter(c.id); reload() }
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { ending = null }) { Text("Cancel") } },
        )
    }
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Delete")
    OutlinedButton(onClick = { onClear(ClearKind.POSITIONS) }) { Text(ClearKind.POSITIONS.button) }
    Note("Deletes every position; folders, autofilters and labels stay. Also in Data and help.")
}

/** "Blunders · Checker · Contact or Race · Hit", what an autofilter asks for; "Every new error" without conditions. */
private fun autofilterText(filter: Set<String>): String {
    if (filter.isEmpty()) return "Every new error"
    return Labels.sorted(filter).groupBy { Labels.group(it) }.entries.joinToString(" · ") { (g, keys) ->
        when {
            g == LabelGroup.SIZE && keys.size > 1 -> "Errors and blunders"
            g == LabelGroup.SIZE -> if (keys.single() == AutoLabel.BLUNDER.name) "Blunders" else "Errors"
            else -> keys.joinToString(if (g.allOf) " and " else " or ") { Labels.title(it) }
        }
    }
}

/** Error levels an autofilter can ask for (the Size labels it gets). */
private enum class AutofilterLevel(val label: String, val keys: Set<String>) {
    ANY("Any", emptySet()),
    ERRORS("Errors and blunders", setOf(AutoLabel.ERROR.name, AutoLabel.BLUNDER.name)),
    BLUNDERS("Blunders only", setOf(AutoLabel.BLUNDER.name)),
}

/** Name, error level and labels of a new autofilter; every condition must be met. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewAutofilterDialog(s: Settings, onDismiss: () -> Unit, onAdd: (name: String, filter: Set<String>) -> Unit) {
    var name by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(AutofilterLevel.ANY) }
    var picked by remember { mutableStateOf(emptySet<String>()) }
    val filter = level.keys + picked
    val focus = LocalFocusManager.current
    val chipColors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    )
    val groups = remember(s.labelKeys) {
        s.labelKeys.filter { Labels.group(it) != LabelGroup.SIZE && !Labels.isQuizDerived(it) }.groupBy { Labels.group(it) }.entries.toList()
    }
    @Composable
    fun GroupCard(g: LabelGroup, keys: List<String>, boxed: Boolean) {
        val body: @Composable () -> Unit = {
            Text(g.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                keys.forEach { k ->
                    FilterChip(
                        selected = k in picked, colors = chipColors, label = { Text(Labels.title(k)) },
                        onClick = {
                            focus.clearFocus()
                            picked = if (k in picked) picked - k else picked + k
                        },
                    )
                }
            }
        }
        if (boxed) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                Column(Modifier.padding(horizontal = 9.dp, vertical = 7.dp)) { body() }
            }
        } else {
            Column(Modifier.padding(top = 8.dp)) { body() }
        }
    }
    AdaptiveOptionDialog(
        title = "New autofilter",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Add", enabled = name.isNotBlank(), onClick = { onAdd(name.trim(), filter) }),
    ) { isLandscape ->
        if (isLandscape) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it.replace("\n", "").take(40) }, singleLine = true,
                    label = { Text("Folder name") }, modifier = Modifier.weight(1f),
                )
                LabeledChipGroup(isLandscape = true, label = "Error level", labelWidth = 74.dp, modifier = Modifier.weight(1.4f)) {
                    AutofilterLevel.entries.forEach { l ->
                        FilterChip(
                            selected = level == l,
                            onClick = {
                                focus.clearFocus()
                                level = l
                            },
                            colors = chipColors,
                            label = { Text(l.label) },
                        )
                    }
                }
            }
            if (groups.isNotEmpty()) {
                val left = mutableListOf<Map.Entry<LabelGroup, List<String>>>()
                val right = mutableListOf<Map.Entry<LabelGroup, List<String>>>()
                var lh = 0
                var rh = 0
                groups.forEach { entry ->
                    if (lh <= rh) {
                        left.add(entry); lh += entry.value.size + 1
                    } else {
                        right.add(entry); rh += entry.value.size + 1
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) { left.forEach { (g, keys) -> GroupCard(g, keys, boxed = true) } }
                    Column(Modifier.weight(1f)) { right.forEach { (g, keys) -> GroupCard(g, keys, boxed = true) } }
                }
            }
        } else {
            OutlinedTextField(
                value = name, onValueChange = { name = it.replace("\n", "").take(40) }, singleLine = true,
                label = { Text("Folder name") }, modifier = Modifier.fillMaxWidth(),
            )
            LabeledChipGroup(isLandscape = false, label = "Error level") {
                AutofilterLevel.entries.forEach { l ->
                    FilterChip(
                        selected = level == l,
                        onClick = {
                            focus.clearFocus()
                            level = l
                        },
                        colors = chipColors,
                        label = { Text(l.label) },
                    )
                }
            }
            groups.forEach { (g, keys) -> GroupCard(g, keys, boxed = false) }
        }
        Text(
            "Takes: ${autofilterText(filter)}. Only errors that reach New errors count (Add to New errors, above).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun AnalysisSettings(app: PlyGroundApp, s: Settings, update: (f: (Settings) -> Settings) -> Unit, onSpeedTest: () -> Unit) {
    if (engineChoice) {
        Text("Engine", style = MaterialTheme.typography.bodyMedium)
        EngineChips(s.analysisEngine, { e -> update { it.copy(analysisEngine = e) } }, Modifier.padding(vertical = 4.dp))
    }
    Note(
        "PureTD analyzes your games, hints and positions, and gives PR, errors and luck. The computer plays with " +
            "PureTD too, at the strength chosen in New match.",
    )
    Text("Unlimited games", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    Text("Checker play depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    CheckerDepthPicker(s.checkerDepth, false) { d -> update { it.copy(checkerPlies = d.plies, moveFilter = d.filter) } }
    DepthEstimateBox(app, s, s.checkerDepth, cube = false, match = false)
    Text("Cube decision depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    CubeDepthPicker(s.cubeDepth, false) { d -> update { it.copy(cubePlies = d.plies, cubeFast = d.filter == MoveFilter.FAST) } }
    DepthEstimateBox(app, s, s.cubeDepth, cube = true, match = false)
    Note(
        "XG's ply numbering: 1-ply is the network alone, each further ply looks one roll deeper. Deeper is " +
            "stronger but slower; the speed test times each depth on this phone and recommends one.",
    )
    Text("Match play", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    val games = s.analysisEngine == EngineKind.PURETD
    Text("Checker play depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    CheckerDepthPicker(s.checkerDepth(true), games) { d -> update { it.copy(matchChecker = d.code) } }
    DepthEstimateBox(app, s, s.checkerDepth(true), cube = false, match = true)
    Text("Cube decision depth", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
    CubeDepthPicker(s.cubeDepth(true), games) { d -> update { it.copy(matchCube = d.code) } }
    DepthEstimateBox(app, s, s.cubeDepth(true), cube = true, match = true)
    if (games) Note(GAME_SEARCH_NOTE)
    Toggle("Played-out games only for close decisions", s.gamesOnErrorsOnly) { v -> update { it.copy(gamesOnErrorsOnly = v) } }
    if (s.gamesOnErrorsOnly) {
        Text(
            "Only if the second play is within ${"%.3f".format(java.util.Locale.US, s.gamesGap)}",
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp),
        )
        Slider(
            value = s.gamesGap, valueRange = 0.001f..0.1f, steps = 98,
            onValueChange = { v -> update { it.copy(gamesGap = (Math.round(v * 1000) / 1000f).coerceIn(0.001f, 0.1f)) } },
        )
    }
    Note(
        "When whole games are analyzed (during play, in the background, Analyze again), games are played out only " +
            "for the checker plays where the plies before them leave the second play within this equity of the best. " +
            "The other decisions stay at 3-ply, and their analysis says so. Off: for every decision, which takes " +
            "far longer. An analysis of one position always plays them out.",
    )
    Toggle("± beside cube decisions from played-out games", s.showCubeSpread) { v -> update { it.copy(showCubeSpread = v) } }
    Note("Tap the ± for the standard error of the games: a decision closer than that is a toss-up.")
    Text("Races", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    Chips("Deepest search once contact is broken", Depth.RACE_DEPTHS, s.raceDepth, { "$it-ply" }) { n -> update { it.copy(raceDepth = n) } }
    Note(
        "In a pure race checker plays are never played out. 3-ply ranks them almost always as 4-ply does, several " +
            "times faster, so the analysis keeps up with quick plays at the end of a game. " +
            "Games only: the computer's play and the analysis during a game (not the quiz, Analyze Position or Analyze " +
            "again). Below 3-ply, cube decisions too.",
    )
    Text("Long searches", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    LimitPicker("An analysis offers to stop after", s.analysisLimit) { n -> update { it.copy(analysisLimit = n) } }
    LimitPicker("During play, a search offers to stop after", s.playLimit) { n -> update { it.copy(playLimit = n) } }
    Note(
        "A search you wait for shows what it is doing. Past this time it offers to stop and show what it has so far " +
            "(marked incomplete); it never stops by itself. Play covers the computer's decisions, Intuition training " +
            "and autofinish.",
    )
    OutlinedButton(onClick = onSpeedTest, modifier = Modifier.padding(top = 4.dp)) { Text("Speed test and recommendation") }
    speedTestLine(s)?.let { Note(it) }
    Toggle("Analyze the computer's decisions too", s.cpuAnalysis) { v -> update { it.copy(cpuAnalysis = v) } }
    Note(
        "Used for the computer's PR and its moves in review. Off (the default) makes the computer move " +
            "sooner and the phone stay cooler; it then has no PR. Analyze again in the review can still " +
            "analyze its moves later.",
    )
}

/** Seconds before a long search offers to stop: 5, 10, 15 or 30, or any other number typed in. */
@Composable
private fun LimitPicker(label: String, value: Int, onPick: (Int) -> Unit) {
    val choices = listOf(5, 10, 15, 30)
    Chips(label, choices, value, { "$it s" }, onPick = onPick)
    var text by remember(value) { mutableStateOf(if (value in choices) "" else value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { t ->
            text = t.filter { it.isDigit() }.take(4)
            text.toIntOrNull()?.takeIf { it in 1..3600 }?.let(onPick)
        },
        label = { Text("Other (seconds)") }, singleLine = true,
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
        modifier = Modifier.padding(bottom = 4.dp),
    )
}

/** "8 threads (all)", "2 threads": a thread setting (0 = its default) on a phone with [cores] cores. */
private fun threadsOf(n: Int, cores: Int, background: Boolean): String {
    val v = if (n > 0) n.coerceAtMost(cores) else if (background) EngineService.defaultBackgroundThreads(cores) else cores
    return "$v thread${if (v == 1) "" else "s"}" + if (v == cores) " (all)" else ""
}

/** 1, 2, 4, … up to [cores], and [cores] itself. */
private fun threadChoices(cores: Int): List<Int> =
    (generateSequence(1) { it * 2 }.takeWhile { it < cores }.toList() + cores).distinct()

/** Background analysis threads when it has the GPU during a game: the largest choice up to half the cores. */
internal fun recommendedBackgroundThreads(cores: Int): Int = threadChoices(cores).filter { it <= (cores / 2).coerceAtLeast(1) }.max()

/**
 * The phone's cores by top speed, fastest first ("2 at 4.5 GHz, 6 at 3.5 GHz"), read from the
 * kernel's cpufreq files (any app may read them); null where the phone hides them.
 */
private fun coreSpeeds(cores: Int): String? = runCatching<String?> {
    val khz = (0 until cores).map { i ->
        java.io.File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toLong()
    }
    if (khz.any { it <= 0 }) return null
    khz.groupingBy { it }.eachCount().entries.sortedByDescending { it.key }
        .joinToString(", ") { (f, n) -> "$n at ${"%.1f".format(java.util.Locale.ROOT, f / 1_000_000.0)} GHz" }
}.getOrNull()

/**
 * Advanced engine settings: how the game's searches and the background analysis (a second copy of
 * PureTD) share the phone's cores.
 */
@Composable
private fun EngineSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    val cores = remember { Runtime.getRuntime().availableProcessors() }
    val speeds = remember { coreSpeeds(cores) }
    Text(
        "What this does: when nothing about your decisions is shown during play, they are analyzed in the background. " +
            "That analysis runs on a second copy of PureTD on threads of its own, " +
            "so the computer's moves, your rolls and hints never wait for it. These settings decide how many of the " +
            "phone's cores each side may use, and how much the analysis gives way to the game.",
        style = MaterialTheme.typography.bodySmall,
    )
    Text(
        "Why it is here: phones differ. The defaults suit most of them; if the game feels slow while the analysis " +
            "runs, or the phone gets warm, give the analysis fewer threads or a lower priority.",
        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp),
    )
    Text(
        "This phone: $cores cores" + (speeds?.let { " ($it)" } ?: "") + ".",
        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 10.dp),
    )
    val unlocked = s.analysisEngine.current == EngineKind.PURETD
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Toggle("Slow analysis modes", s.slowModes) { v ->
        com.boldblot.backgammonplyground.AppLog.i("Setting: slow analysis modes ${if (v) "on" else "off"}")
        update { it.copy(slowModes = v) }
    }
    Note(
        "Off (the default): 2-ply and deeper always run Fast, which searches deeper only the plays and cube decisions that " +
            "are close. On: the depth pickers also offer Standard and Pruned, and the choices saved before are used again.",
    )
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Chips("PureTD network", PureTdNet.entries, s.puretdNet, { it.label }) { v -> update { it.copy(puretdNet = v) } }
    Note(s.puretdNet.note + " Applies to play, hints and every analysis, and is recorded with each analysis.")
    Toggle("Cubeful checker play (unlimited games)", s.cubefulCheckers) { v -> update { it.copy(cubefulCheckers = v) } }
    Note(
        "On: checker plays in unlimited games are scored by the opponent's cube-aware search with the cubeful network, so the cube " +
            "is part of the choice (about 25% slower). Off: the cubeless network with a Janowski cube adjustment. Matches always use the latter.",
    )
    val choices = threadChoices(cores)
    fun shown(n: Int, background: Boolean) =
        if (n > 0) n.coerceAtMost(cores) else if (background) EngineService.defaultBackgroundThreads(cores) else cores
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Chips("Threads during a game", choices, shown(s.gameThreads, false), { if (it == cores) "$it (all)" else "$it" }, enabled = unlocked) { n ->
        com.boldblot.backgammonplyground.AppLog.i("Setting: threads during a game = $n of $cores")
        update { it.copy(gameThreads = if (n == cores) 0 else n) }
    }
    Note(
        "While a game is in play: the computer's moves, hints and every analysis. Outside a game (Analyze Position, quizzes, " +
            "deep dive, reviews) they use all cores. Default: all cores.",
    )
    Chips("Background analysis threads", choices, shown(s.backgroundThreads, true), { if (it == cores) "$it (all)" else "$it" }, enabled = unlocked) { n ->
        update { it.copy(backgroundThreads = if (n == EngineService.defaultBackgroundThreads(cores)) 0 else n) }
    }
    Note(
        "Default: ${EngineService.defaultBackgroundThreads(cores)}. More threads finish the queue sooner. Together the two may ask " +
            "for more threads than there are cores; the game still comes first with Low priority.",
    )
    Toggle("Analyze during play", s.analyzeDuringPlay, enabled = unlocked) { v -> update { it.copy(analyzeDuringPlay = v) } }
    Note("Off: the analysis waits for the end of each game and runs while the summary is open.")
    Chips("Background analysis priority", BackgroundPriority.entries, s.backgroundPriority, { it.label }, enabled = unlocked) { v ->
        update { it.copy(backgroundPriority = v) }
    }
    Note(
        "Low (the default): Android gives the game's searches the cores first, and may keep the analysis on the " +
            "slower cores. Normal: the analysis finishes sooner but competes with the game. Android always keeps the " +
            "phone itself responsive.",
    )
    Text("Fast search (approximate)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
    Toggle("Faster 2-, 3- and 4-ply searches with a small network", s.smallNet) { v ->
        com.boldblot.backgammonplyground.AppLog.i("Setting: fast search (small network) = $v")
        update { it.copy(smallNet = v) }
    }
    Note(
        "Inside the search, a small network picks the 8 most promising plays of each roll and the full network chooses among those. " +
            "About 1.5 times faster checker plays on a Galaxy S25 (cube decisions 1.1 to 1.5 times), with a different choice in about 1 of " +
            "50 checker plays and no measurable loss on average. T-Roller's games run about 2 to 3 times faster with it, on the processor (the GPU " +
            "is not used while this is on). Analyses made this way say \"prefilter\" in their engine description. Off by default.",
    )
    Text("Fast T-Roller (approximate)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
    Toggle("Faster cube decisions with T-Roller", s.fastTRoller) { v ->
        com.boldblot.backgammonplyground.AppLog.i("Setting: fast T-Roller = $v")
        update { it.copy(fastTRoller = v) }
    }
    Note(
        "T-Roller's cube games stop as soon as the decision is clear (No double and Double/take, or take and pass, several standard errors apart), " +
            "and each turn's luck is valued with the compact network. Same on the processor and the GPU. Tested on cube decisions only: about 20 to 40% " +
            "faster, with a different answer in about 1 of 30 close decisions (loss under 0.1 mEq on average). Analyses made this way say so in their " +
            "engine description.",
    )
    GpuGamesSettings(s, update)
}

/**
 * T-Roller's games on the GPU (experimental): the GPU check, its report, and the switch (only after a passing check for this
 * app version, net, Android build and phone).
 */
@Composable
private fun GpuGamesSettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    val app = LocalContext.current.applicationContext as com.boldblot.backgammonplyground.PlyGroundApp
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<String?>(null) }
    val setting = s.gpuSetting()
    val checked = com.boldblot.backgammonplyground.data.gpuCheckValid(s.gpuCheck.substringAfter('|', ""), s.puretdNet, s.gpuCheck.substringBefore('|'))
    Text("GPU games (experimental)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 16.dp))
    Note(
        "T-Roller's played-out games can run the network on the phone's graphics processor (GPU), with the same values as on the " +
            "processor, faster on some phones. Tested only on a Samsung Galaxy S25 so far. The GPU check (up to a minute) tries " +
            "every setting against the processor's results and keeps the fastest exact one; it is never run by itself. Run it " +
            "again after an app update, a change of PureTD's network or an Android update.",
    )
    Text(
        when {
            setting != null -> "Last check: passed (fma ${if (setting.fma) "on" else "off"}, tile ${setting.tile})."
            checked -> "Last check: no exact or faster setting on this phone; the games stay on the processor."
            s.gpuCheck.isNotEmpty() -> "The last check was for another app version, network or Android build: run it again."
            else -> "Not checked yet."
        },
        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp),
    )
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(enabled = !running, onClick = {
            running = true
            scope.launch {
                com.boldblot.backgammonplyground.AppLog.i("GPU check started (net ${s.puretdNet.name})")
                val t0 = android.os.SystemClock.elapsedRealtime()
                val r = app.engine.gpuCheck()
                val last = r.trim().lines().lastOrNull().orEmpty()
                val best = Regex("BEST fma=(\\d) tile=(\\d+)").find(last)
                val result = (if (best != null) "${best.groupValues[1]} ${best.groupValues[2]}" else "none") + "|" + com.boldblot.backgammonplyground.data.gpuCheckKey(s.puretdNet)
                runCatching { app.gpuCheckFile.writeText(r) }
                com.boldblot.backgammonplyground.AppLog.i("GPU check done in ${android.os.SystemClock.elapsedRealtime() - t0} ms: $last")
                update { it.copy(gpuCheck = result, gpuGames = it.gpuGames && best != null) }
                report = r
                running = false
            }
        }) { Text(if (running) "Checking…" else "Run GPU check") }
        if (running) androidx.compose.material3.CircularProgressIndicator(Modifier.padding(start = 12.dp).size(20.dp), strokeWidth = 2.dp)
        else if (app.gpuCheckFile.exists()) TextButton(onClick = { report = runCatching { app.gpuCheckFile.readText() }.getOrNull() }) { Text("Show report") }
    }
    Toggle("Use the GPU for T-Roller games", s.gpuGames && setting != null, enabled = setting != null) { v -> update { it.copy(gpuGames = v) } }
    Note("Off, or without a passing check: the processor plays the games (same values, slower on phones where the GPU helps).")
    if (s.smallNet) Note("Not used while Fast search is on.")
    if (s.gpuGames && setting != null) {
        Text("GPU load limit: ${s.gpuLoad}%", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        Slider(
            value = s.gpuLoad.toFloat(), valueRange = 30f..100f, steps = 13,
            onValueChange = { v -> update { it.copy(gpuLoad = (Math.round(v / 5) * 5).coerceIn(30, 100)) } },
            onValueChangeFinished = { com.boldblot.backgammonplyground.AppLog.i("Setting: GPU load limit ${s.gpuLoad}%") },
        )
        Note("Below 100%, the GPU pauses after each step of the games, so the screen does not stutter while it works. The games take longer in proportion.")
        Toggle("During a game, give the GPU to the background analysis", s.gpuBackground) { v ->
            com.boldblot.backgammonplyground.AppLog.i("Setting: GPU to the background analysis during a game = $v")
            update { it.copy(gpuBackground = v) }
        }
        Note(
            "For playing with a 3- or 4-ply fast level, which needs no GPU: the background analysis (with T-Roller) plays its games " +
                "on the GPU while the game's own searches use the processor. When you leave the game, the GPU goes back to the " +
                "analysis you open, once the position the background analysis is on is done.",
        )
        if (s.gpuBackground) {
            val cores = app.engine.cores
            val rec = recommendedBackgroundThreads(cores)
            val now = if (s.backgroundThreads > 0) s.backgroundThreads.coerceAtMost(cores) else EngineService.defaultBackgroundThreads(cores)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Text(
                    "Recommended background analysis threads with the GPU: $rec of $cores (now $now).",
                    style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
                )
                TextButton(enabled = now != rec, onClick = {
                    com.boldblot.backgammonplyground.AppLog.i("Setting: background analysis threads set to the GPU recommendation $rec of $cores")
                    update { it.copy(backgroundThreads = if (rec == EngineService.defaultBackgroundThreads(cores)) 0 else rec) }
                }) { Text("Use it") }
            }
            Note("Half the cores: the GPU plays the games, so the background analysis needs fewer threads, and the game keeps the rest.")
        }
    }
    report?.let { r ->
        AlertDialog(
            onDismissRequest = { report = null },
            title = { Text("GPU check") },
            text = { Text(r, style = MaterialTheme.typography.bodySmall.copy(fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace), modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { report = null }) { Text("Close") } },
        )
    }
}

@Composable
private fun PlaySettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    Toggle("Roll automatically when I can't double", s.autoRoll) { v -> update { it.copy(autoRoll = v) } }
    Note("In a game, the \"Keep rolling\" button beside the board also rolls when you could double, until you turn it off, the cube changes hands or the game ends.")
    Toggle("Submit my move as soon as it is complete", s.autoConfirm) { v -> update { it.copy(autoConfirm = v) } }
    Toggle("Play forced moves automatically", s.autoForced) { v -> update { it.copy(autoForced = v) } }
    Toggle("Bear off automatically when contact is broken", s.autoBearOff) { v -> update { it.copy(autoBearOff = v) } }
    Note("Plays the analysis engine's best bear-off for you; these moves are not counted in your PR. Cube decisions stay yours.")
    Toggle("Confirm before I double", s.confirmDouble) { v -> update { it.copy(confirmDouble = v) } }
    Toggle("Confirm before I pass", s.confirmPass) { v -> update { it.copy(confirmPass = v) } }
    Note("A bar across the board asks (\"Double to 2?\", \"Pass and lose 1 point?\") with Cancel and Double or Pass.")
    Toggle("Manual dice", s.manualDice) { v -> update { it.copy(manualDice = v) } }
    Note("You enter every roll, yours, the computer's and the opening roll, for example to play out a game from a real board.")
    if (s.manualDice) {
        Toggle("Count matches with manual dice in statistics", s.manualDiceStats) { v -> update { it.copy(manualDiceStats = v) } }
        Note("Off: a match is left out of the statistics and rating once a roll is entered.")
    }
    Chips("Autofinish: strength", AutoFinishDepth.entries, s.autoFinishDepth, { it.label }) { v -> update { it.copy(autoFinishDepth = v) } }
    Chips("Autofinish: pause after each move", AutoFinishSpeed.entries, s.autoFinishSpeed, { it.label }) { a -> update { it.copy(autoFinishSpeed = a) } }
    Note(
        "Autofinish (in the game) lets the engine play your side to the end of the game, without noise; " +
            "tap the screen to stop. Its moves are not counted in your statistics. 1-ply is the quickest and plays " +
            "endgames and bear-offs almost perfectly.",
    )
}

@Composable
private fun DisplaySettings(s: Settings, update: (f: (Settings) -> Settings) -> Unit) {
    Toggle("Arrows to past positions", s.pastPositions) { v -> update { it.copy(pastPositions = v) } }
    Note("In a game, back and forward arrows beside the chips show the positions of your earlier turns, to mark one with the blot. Off: no arrows.")
    Toggle("Show Played/Best buttons", s.showPlayedBest) { v ->
        AppLog.i("Display: showPlayedBest=$v")
        update { it.copy(showPlayedBest = v) }
    }
    Note("Show the Played and Best buttons in games, reviews, New errors and My positions. Quiz results always keep them.")
    Toggle("Match score as away", s.scoreAway) { v -> update { it.copy(scoreAway = v) } }
    Note("In My positions, the quiz and exports, a match position reads \"2-away, 3-away\" instead of the score and the length of the match.")
    Toggle("Show pip counts", s.showPips) { v -> update { it.copy(showPips = v) } }
    Chips("Shared pictures", listOf(false, true), s.shareDark, { if (it) "Dark" else "Light" }) { v -> update { it.copy(shareDark = v) } }
    Note("The background of the pictures you share: Light (white, dark text) or Dark (dark grey, light text). The board keeps its colours.")
    Chips("Winning chances meter (a hint!)", MeterMode.entries, s.meter, { it.label }) { v -> update { it.copy(meter = v) } }
    Note("Your chances on the left, the computer's on the right; the darker parts are gammons and backgammons. With Bar, tap it to see the numbers.")
    Chips("Arrows for the computer's move", CpuArrows.entries, s.cpuArrows, { it.label }) { v -> update { it.copy(cpuArrows = v) } }
    Chips("Computer move animation", AnimationSpeed.entries, s.animation, { it.label }) { a -> update { it.copy(animation = a) } }
    Toggle("Crawford and DMP sign", s.crawfordSign) { v -> update { it.copy(crawfordSign = v) } }
    Note("In the Crawford game and at double match point nobody can double, so a CRAWFORD or DMP sign stands on the bar instead of the cube. Off: the bar is left empty.")
    Chips("Errors in", ErrorUnit.entries, s.errorUnit, { it.label }) { v -> update { it.copy(errorUnit = v) } }
    Note("How much equity a play or cube action loses, everywhere in the app: in equity (Eq) or in thousandths of it (mEq, as some programs show).")
    Toggle("Chances in shared pictures", s.shareChances) { v -> update { it.copy(shareChances = v) } }
    Note("A shared board with its top plays or cube actions prints win, gammon and backgammon chances for both sides under each row. Off: equities only.")
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Colours of mistakes")
    SeverityColourSettings(s, update)
    Toggle("Colour the whole row of a mistake", s.severityRows) { v -> AppLog.i("Display: severityRows=$v"); update { it.copy(severityRows = v) } }
    Note("In a review's list of moves. Off: only the error itself is coloured.")
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Luck")
    IconChips("Lucky rolls", GoodLuck.entries, s.goodLuck, { it.label }, { if (it == GoodLuck.NONE) Text("None") else com.boldblot.backgammonplyground.ui.components.GoodLuckIcon(it, 20.dp) }) { v -> AppLog.i("Display: goodLuck=$v"); update { it.copy(goodLuck = v) } }
    IconChips("Unlucky rolls", BadLuck.entries, s.badLuck, { it.label }, { if (it == BadLuck.NONE) Text("None") else com.boldblot.backgammonplyground.ui.components.BadLuckIcon(it, 20.dp) }) { v -> AppLog.i("Display: badLuck=$v"); update { it.copy(badLuck = v) } }
    Note("In a review's list of moves: one icon for a lucky or unlucky roll, two for a very lucky or unlucky one.")
    Toggle("Show the opponent's luck from my side", s.luckFromMySide) { v -> AppLog.i("Display: luckFromMySide=$v"); update { it.copy(luckFromMySide = v) } }
    Note("Their good roll then gets your unlucky icon. Only the icons change, never the luck values.")
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Board")
    BoardSettings(s) { f -> update(f) }
}

@Composable
private fun DataSettings(app: PlyGroundApp, s: Settings, update: (f: (Settings) -> Settings) -> Unit, onClear: (ClearKind) -> Unit) {
    Header("Name and exported files")
    var name by remember { mutableStateOf(s.playerName) }
    OutlinedTextField(
        value = name,
        onValueChange = { v -> name = v.take(30); update { it.copy(playerName = name) } },
        label = { Text("Your name") },
        supportingText = { Text("Shown in summaries, shared pictures and .mat files for eXtreme Gammon and GNU Backgammon. In .mat files the computer is named after its engine and PR, e.g. \"PureTD PR 4\" or \"PureTD PR <1\".") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Toggle("Me first in .mat files", s.meFirstInFiles) { v -> update { it.copy(meFirstInFiles = v) } }
    Note(
        "Exporting: you are Player 1 (the left column) and the computer Player 2. Importing: \"Which player are you?\" " +
            "starts on the first player. Off (the default): the computer is first in exports and you start as the second player.",
    )
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Sync with desktop")
    Note("Brings this phone and PlyGround desktop up to date with each other, over your own Wi-Fi.")
    OutlinedButton(onClick = { app.pendingSync.value = "" }, modifier = Modifier.padding(top = 4.dp)) { Text("Sync with desktop") }
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Match Library")
    var limit by remember { mutableStateOf(s.libraryMax.toString()) }
    val count by produceState(0, s.libraryMax) { value = app.repository.history().size }
    OutlinedTextField(
        value = limit,
        onValueChange = { v ->
            limit = v.filter { it.isDigit() }.take(6)
            update { it.copy(libraryMax = limit.toIntOrNull() ?: 0) }
        },
        label = { Text("Most games kept (0 = no limit)") },
        supportingText = { Text("Now ${count} game${if (count == 1) "" else "s"} in the library.") },
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    val max = limit.toIntOrNull() ?: 0
    if (limit.isNotEmpty() && (max == 0 || max > 1000)) {
        Text(
            "Storing too many games may cause unexpected phone behaviour if it runs out of memory space.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
        )
    }
    if (max in 1 until count) {
        Note("The library holds $count games, more than this limit: the oldest ${count - max} are deleted when the next game is saved.")
    }
    Note(
        "When the library is full, the oldest game is deleted to make room for a new one. Deleting a match from the library " +
            "doesn't delete the positions you saved from it: they stay in My positions.",
    )
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Data")
    ClearKind.entries.forEach { k ->
        OutlinedButton(onClick = { onClear(k) }, modifier = Modifier.padding(vertical = 2.dp)) {
            Icon(if (k == ClearKind.OBSOLETE) Icons.Default.Refresh else Icons.Default.DeleteSweep, null)
            Spacer(Modifier.width(6.dp))
            Text(k.title)
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Problems")
    val context = LocalContext.current
    OutlinedButton(onClick = { AppLog.sendReport(context) }) { Text("Send error report") }
    Note(
        "Opens your email app with a message to ${AppLog.SUPPORT_EMAIL}, with your settings and the app's log attached " +
            "(recent game events, engine problems and crashes, kept only on this phone). " +
            "Nothing is sent until you send the email.",
    )
    HorizontalDivider(Modifier.padding(vertical = 12.dp))
    Header("Debug")
    Toggle("Analysis indicator", s.analysisIndicator) { v -> update { it.copy(analysisIndicator = v) } }
    Note(
        "A small spinning wheel in the top left corner for each call into the engine that is running or waiting: the " +
            "computer's decisions (one colour), analyses you wait for, and background work. The number inside is how " +
            "many decisions wait in the analysis queue.",
    )
    com.boldblot.backgammonplyground.ui.components.AnalysisNowSection(app)
}

/** The "clear" actions, offered in Settings and in the Match Library. */
private enum class ClearKind(val title: String, val button: String, val question: String, val text: String) {
    GAME_RECORDS(
        "Clear game records (keep statistics)", "Clear game records", "Clear game records?",
        "The move-by-move records of finished matches are deleted, with your notes on them: those matches leave the Match Library and can no longer " +
            "be reviewed or exported. Their results, your statistics and rating, and your blunder list are kept. " +
            "This cannot be undone.",
    ),
    STATISTICS(
        "Clear statistics (keep games)", "Clear statistics", "Clear statistics?",
        "Statistics and rating start again from zero. Finished matches stay in the Match Library for review, marked " +
            "\"not in statistics\"; a match can be counted again from its menu there. The match in progress still counts.",
    ),
    MATCHES(
        "Delete all matches (games and statistics)", "Delete all matches", "Delete all matches?",
        "All finished matches and games will be deleted, and with them your statistics and rating. " +
            "The match in progress and New errors are kept. This cannot be undone.",
    ),
    BLUNDERS(
        "Clear New errors", "Clear all", "Clear New errors?",
        "All new errors will be removed. Positions you added to My positions, your matches and statistics are kept. This cannot be undone.",
    ),
    POSITIONS(
        "Delete all positions (My positions)", "Delete all positions", "Delete all positions?",
        "Every position in My positions will be deleted, with its analysis, notes, your answers and quiz counts. Folders, " +
            "autofilters and labels stay, empty; your matches, statistics and New errors are kept. This cannot be undone.",
    ),
    OBSOLETE(
        "Mark all analyses obsolete", "Mark all obsolete", "Mark all analyses obsolete?",
        "Every analysis in My positions, New errors and New Marked gets \"(obsolete)\" after its label. Nothing is analyzed " +
            "now: the quiz analyzes a position again the next time it shows it, at the quiz standard, and you can analyze one " +
            "again from its screen. Analyses read from XG or GNU files stay as they are. The app does this by itself after " +
            "an update that changes the searches.",
    );

    /** [olderThanDays]: for game records, null = all. */
    suspend fun run(app: PlyGroundApp, olderThanDays: Int?) = when (this) {
        GAME_RECORDS -> app.repository.clearGameRecords(olderThanDays)
        STATISTICS -> app.repository.clearStatistics()
        MATCHES -> app.repository.clearMatchHistory()
        BLUNDERS -> app.repository.clearBlunders()
        POSITIONS -> app.positions.removeAll()
        OBSOLETE -> app.positions.markAllObsolete() + app.repository.markBlundersObsolete()
    }
}

@Composable
private fun ClearDialog(kind: ClearKind, onDismiss: () -> Unit, onConfirm: (olderThanDays: Int?) -> Unit) {
    var days by remember { mutableStateOf<Int?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(kind.question) },
        text = {
            Column {
                Text(kind.text)
                if (kind == ClearKind.GAME_RECORDS) {
                    Spacer(Modifier.height(8.dp))
                    listOf(null to "All finished matches", 30 to "Matches older than 30 days", 90 to "Matches older than 90 days")
                        .forEach { (d, label) -> Radio(label, days == d) { days = d } }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(days) }) { Text(kind.button.substringBefore(' ').let { if (it == "Delete" || it == "Mark") it else "Clear" }) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Header(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 4.dp))

@Composable
private fun Radio(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        RadioButton(selected = selected, onClick = onClick, enabled = enabled)
        Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit, onSpeedTest: () -> Unit = {}, onWelcome: () -> Unit = {},
    /** The last speed test ([speedTestLine]), if one was run. */
    speedTest: String? = null,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            // The company logo, in the version made for the theme's background (brand kit), with clear space around it.
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(
                    if (androidx.compose.foundation.isSystemInDarkTheme()) com.boldblot.backgammonplyground.R.drawable.bold_blot_logo_dark
                    else com.boldblot.backgammonplyground.R.drawable.bold_blot_logo_light,
                ),
                contentDescription = "Bold Blot Software",
                modifier = Modifier.padding(vertical = 16.dp).width(240.dp),
            )
            Text("Backgammon PlyGround", style = MaterialTheme.typography.titleLarge)
            Text(
                "Version ${com.boldblot.backgammonplyground.BuildConfig.VERSION_NAME}, build ${com.boldblot.backgammonplyground.BuildConfig.BUILD_LABEL} · " +
                    "PureTD ${com.boldblot.backgammonplyground.BuildConfig.PURETD_VERSION}",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onWelcome) { Text("Welcome screen") }
            val uri = LocalUriHandler.current
            OutlinedButton(onClick = { uri.openUri(MANUAL_URL) }) { Text("Manual (boldblot.com)") }
            val context = LocalContext.current
            OutlinedButton(onClick = { AppLog.sendReport(context) }) { Text("Send error report") }
            Text(
                "Opens your email app with a message to ${AppLog.SUPPORT_EMAIL}, your settings and the app's log attached. " +
                    "Nothing is sent until you send the email.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "PureTD by Alexander Strehl plays and analyzes: its neural networks and move generator, with Bold Blot's " +
                    "own search, bear-off database and cube handling, and the Kazaross XG2 match equity table. " +
                    "Licences and notices below.",
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Performance Rating (PR) and the error/blunder categories follow the definitions published in the " +
                    "eXtreme Gammon 2 documentation. eXtreme Gammon is a trademark of GameSite 2000 Ltd.; this app is " +
                    "not affiliated with it.",
            )
            Spacer(Modifier.height(8.dp))
            Text("Dice are generated with Java's SecureRandom.")
            Spacer(Modifier.height(16.dp))
            Text("PureTD", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "PureTD backgammon engine by Alexander Strehl (github.com/alexstrehl/puretd). " +
                    "Copyright © 2026 Alex Strehl, MIT licence: permission is hereby " +
                    "granted, free of charge, to any person obtaining a copy of this software and associated " +
                    "documentation files (the \"Software\"), to deal in the Software without restriction, including " +
                    "without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, " +
                    "and/or sell copies of the Software, and to permit persons to whom the Software is furnished to " +
                    "do so, subject to the following conditions: the above copyright notice and this permission " +
                    "notice shall be included in all copies or substantial portions of the Software. THE SOFTWARE IS " +
                    "PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED " +
                    "TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO " +
                    "EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER " +
                    "LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN " +
                    "CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(16.dp))
            Text("Match equity table", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                "The Kazaross XG2 match equity table, as distributed with GNU Backgammon:\n" +
                    "Copyright (C) 2011 Neil Kazaross\n" +
                    "Table rolled up to 9 point match by eXtreme Gammon. Then uses R/K MET which was rolled up to 15 " +
                    "and extrapolated to 25 points\n" +
                    "Transcribed for use by GNUbg by Michael Petch <mpetch@capp-sysware.com>\n" +
                    "Copying and distribution of this file, with or without modification, are permitted in any medium " +
                    "without royalty provided the copyright notice and this notice are preserved. This file is offered " +
                    "as-is, without any warranty.",
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onSpeedTest) { Text("Engine speed test") }
            speedTest?.let { Text(it, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp)) }
            Spacer(Modifier.height(16.dp))
            Text(
                "Backgammon PlyGround is made by Bold Blot (boldblot.com, support@boldblot.com), free software under " +
                    "the GNU Affero General Public License, version 3 or later, with an additional term under its " +
                    "section 7(b): modified versions and works based on it must show \"Based on Backgammon PlyGround " +
                    "by Bold Blot (boldblot.com)\" in their About screen or wherever their credits are shown. Source " +
                    "code at github.com/BoldBlot/backgammon-plyground. Titles use the Archivo " +
                    "typeface, copyright The Archivo Project Authors, under the SIL Open Font License 1.1 (included " +
                    "in the app as licenses/archivo-OFL.txt). QR codes are read with ZXing and ZXing Android " +
                    "Embedded (Apache License 2.0).",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * Beside a depth picker: the time of one analysis at [depth] on this phone (best to worst reference position) from the speed
 * test, or a tap to run it; and the average gap to the top search (T-Roller 288) on the real-match benchmark, in mEq.
 */
@Composable
private fun DepthEstimateBox(app: PlyGroundApp, s: Settings, depth: com.boldblot.backgammonplyground.core.Depth, cube: Boolean, match: Boolean) {
    val t = estimateTime(s, depth, cube, match)
    val gap = com.boldblot.backgammonplyground.core.DepthAccuracy.gap(depth, cube, match)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var timing by androidx.compose.runtime.remember(depth.code, cube, match) { androidx.compose.runtime.mutableStateOf(false) }
    var failed by androidx.compose.runtime.remember(depth.code, cube, match) { androidx.compose.runtime.mutableStateOf(false) }
    // A tap times this level alone (the three reference positions) and keeps the result.
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable(enabled = !timing) {
            timing = true; failed = false
            scope.launch {
                try { timeDepth(app, depth, cube, match) }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (e: Exception) { failed = true; AppLog.error("Speed test, one level failed", e) }
                finally { timing = false }
            }
        },
    ) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                when {
                    timing -> "Timing this level on this phone…"
                    failed -> "The timing failed: tap to try again"
                    t != null && !t.estimated -> "${formatMs(t.bestMs)} – ${formatMs(t.worstMs)} per analysis on this phone (tap to time again)"
                    t != null -> "≈ ${formatMs(t.bestMs)} – ${formatMs(t.worstMs)} per analysis (estimated): tap to time this level"
                    else -> "Time per analysis: tap to time this level"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (t == null || t.estimated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            if (timing) androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 2.dp))
            if (gap != null) Text(
                when {
                    !match && gap.mEq < 0.005 -> "Reference depth (4-ply)"
                    !match -> (if (gap.estimated) "≈ " else "") + "+%.2f mEq per decision vs 4-ply".format(java.util.Locale.US, gap.mEq)
                    gap.mEq < 0.005 -> "The top search (benchmark of real-match positions)"
                    else -> (if (gap.estimated) "≈ " else "") + "+%.2f mEq per decision against the top search (T-Roller 288) on hard real-match positions".format(java.util.Locale.US, gap.mEq)
                },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
