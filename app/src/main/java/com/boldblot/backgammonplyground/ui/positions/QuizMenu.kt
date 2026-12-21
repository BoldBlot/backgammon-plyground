package com.boldblot.backgammonplyground.ui.positions

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import java.time.ZoneId
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.Fsrs
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.QuizFilter
import com.boldblot.backgammonplyground.data.CategoryCount
import com.boldblot.backgammonplyground.data.PositionsRepository.Companion.UNCATEGORIZED
import com.boldblot.backgammonplyground.data.SavedPosition
import com.boldblot.backgammonplyground.data.Settings
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.LabelFilterButton
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove

/**
 * What a quiz asks: the positions of [folders] (empty = all positions; [UNCATEGORIZED] for those
 * in none) that pass [filter], at most [limit] of them (0 = all), in [order].
 */
data class QuizSpec(
    val folders: List<Long> = emptyList(),
    val filter: Set<String> = emptySet(),
    val limit: Int = 0,
    val order: QuizOrder = QuizOrder.RANDOM,
    /** Quiz a friend: the answers are judged and counted for the round, and nothing is written to the positions. */
    val friend: Boolean = false,
    /** A timed quiz: the seconds each position has (0 = no clock). */
    val seconds: Int = 0,
    /** A timed quiz whose results are not included: nothing is written, as with [friend]. */
    val record: Boolean = true,
    /** Spaced repetition (0.11.1): a missed position comes back a few cards later in the round, which asks more cards than [limit]. */
    val relearn: Boolean = false,
) {
    /** For the quiz route (and the saved quick quiz). */
    fun encode(): String = listOf(
        folders.joinToString(","), filter.joinToString("\n"), limit.toString(), order.code, if (friend) "1" else "",
        seconds.toString(), if (record) "1" else "0", if (relearn) "1" else "0",
    ).joinToString(";") { Uri.encode(it) }

    /** The positions [all] (already those of [folders]) that the quiz asks, before [limit] and order. */
    fun pick(all: List<SavedPosition>, s: Settings): List<SavedPosition> {
        return all.filter { passesFilter(it, filter, s) }
    }

    companion object {
        fun decode(text: String): QuizSpec {
            val p = text.split(';').map { Uri.decode(it) }
            return QuizSpec(
                folders = p.getOrNull(0).orEmpty().split(',').mapNotNull { it.toLongOrNull() },
                filter = p.getOrNull(1).orEmpty().split('\n').filter { it.isNotBlank() }.toSet(),
                limit = p.getOrNull(2)?.toIntOrNull() ?: 0,
                order = QuizOrder.entries.firstOrNull { it.code == p.getOrNull(3) } ?: QuizOrder.RANDOM,
                friend = p.getOrNull(4) == "1",
                seconds = p.getOrNull(5)?.toIntOrNull() ?: 0,
                record = p.getOrNull(6) != "0",
                relearn = p.getOrNull(7) == "1",
            )
        }

        /** Quick Quiz until one is saved: all positions, 10 of them, in random order. */
        val QUICK_DEFAULT = QuizSpec(limit = 10)

        /** The numbers of questions the quiz menu, Settings → FSRS Quiz and the quick quiz popup offer (0 = all). */
        val SIZES = listOf(10, 20, 30, 0)

        fun sizeLabel(n: Int): String = if (n == 0) "All" else n.toString()

        /**
         * The quick quiz while Align Quick Quiz is on (0.11.7): the Due order over all positions, 20 at most, missed ones
         * come back in the round, no clock, results recorded. The setting's size replaces the 20 ([alignedSpec]).
         */
        val ALIGNED = QuizSpec(
            folders = emptyList(), filter = emptySet(), limit = 20, order = QuizOrder.DUE,
            friend = false, seconds = 0, record = true, relearn = true,
        )

        /** Whether the quick quiz is [ALIGNED]: spaced repetition on and Align Quick Quiz on. */
        fun aligned(s: Settings): Boolean = s.srsEnabled && s.srsAlignQuick

        /** [ALIGNED] with the size set in Settings → FSRS Quiz ([Settings.srsQuickLimit]). */
        fun alignedSpec(s: Settings): QuizSpec = ALIGNED.copy(limit = s.srsQuickLimit)

        /** [alignedSpec] while aligned, else the saved quick quiz ([Settings.quickQuiz], kept as it is), or [QUICK_DEFAULT]. */
        fun quick(s: Settings): QuizSpec =
            if (aligned(s)) alignedSpec(s) else s.quickQuiz.takeIf { it.isNotBlank() }?.let(::decode) ?: QUICK_DEFAULT
    }
}

/** How the Quick quiz button on the main screen looks (0.11.7); see [quickQuizLook]. */
enum class QuickQuizLook {
    /** The usual inverse colours. */
    PLAIN,
    /** Aligned: something is due, or new and left under today's cap. Red background, white bolt. */
    DUE,
    /** Aligned: nothing to ask. White background, green bolt. */
    CLEAR,
}

/**
 * The look of the Quick quiz button: [QuickQuizLook.PLAIN] unless the quick quiz is [aligned] and the colours are
 * [colours] (Settings → FSRS Quiz); then [QuickQuizLook.DUE] when [toAsk] positions would be asked, else [QuickQuizLook.CLEAR].
 */
fun quickQuizLook(aligned: Boolean, colours: Boolean, toAsk: Int): QuickQuizLook = when {
    !aligned || !colours -> QuickQuizLook.PLAIN
    toAsk > 0 -> QuickQuizLook.DUE
    else -> QuickQuizLook.CLEAR
}

/** The times per position the quiz menu offers as chips; − and + step between [TIME_MIN] and [TIME_MAX]. */
private val TIMES = listOf(15, 30, 60, 90)
private const val TIME_STEP = 5
private const val TIME_MIN = 5
private const val TIME_MAX = 600

/** The order of a quiz's questions; [code] is stored in the quiz route and the saved quick quiz. */
enum class QuizOrder(val label: String, val code: String) {
    RANDOM("Random", "random"), NEWEST("Newest first", "new"), WORST("Worst blunders", "worst"),
    /** Spaced repetition (0.11.0): the positions that are due, then new ones; see [dueQueue]. */
    DUE("Due", "due");

    /** [ps] in this order. Worst blunders: the biggest error in the game first; positions without one last, in random order. Due is made by [dueQueue]; here it is random. */
    fun sort(ps: List<SavedPosition>): List<SavedPosition> = when (this) {
        RANDOM, DUE -> ps.shuffled()
        NEWEST -> ps.sortedByDescending { it.entity.savedAt }
        WORST -> {
            val err = ps.associate { sp -> sp.id to sp.played?.let { answerError(sp.position, sp.analysis, it) }?.takeIf { it > 0f } }
            val (known, unknown) = ps.partition { err[it.id] != null }
            known.sortedByDescending { err[it.id] } + unknown.shuffled()
        }
    }
}

/**
 * The Due order: the positions of [positions] that are due, the ones about to be forgotten first, then new ones (never
 * answered), the worst blunders first, up to what is left of today's cap ([Settings.srsNewPerDay]).
 */
suspend fun dueQueue(app: PlyGroundApp, positions: List<SavedPosition>, s: Settings, now: Long = System.currentTimeMillis()): Fsrs.Queue {
    val states = app.positions.srsStates()
    return Fsrs.queue(QuizOrder.WORST.sort(positions).map { it.id }, states, s.srsRetention, s.srsNewPerDay, now, ZoneId.systemDefault())
}

/** "3 due · 5 new today · 12 new waiting", for the quiz menu. */
fun dueText(q: Fsrs.Queue): String = buildString {
    append("${q.due.size} due · ${q.fresh.size} new")
    if (q.newAvailable > q.fresh.size) append(" today · ${q.newAvailable - q.fresh.size} more new tomorrow")
}

/** The positions of [folders] (empty = all of them). */
suspend fun quizPositions(app: PlyGroundApp, folders: List<Long>): List<SavedPosition> =
    if (folders.isEmpty()) app.positions.positions(null) else app.positions.positionsIn(folders)

/** The popup of a long press on the Quick quiz button while it is aligned: what is due, and a number of positions for this quiz only ([onPick]; 0 = all). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickQuizSizeDialog(app: PlyGroundApp, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val due by produceState<String?>(null) {
        val q = dueQueue(app, quizPositions(app, emptyList()), app.settings.settings.first())
        value = if (q.ids.isEmpty()) "Nothing is due." else dueText(q)
    }
    AdaptiveOptionDialog(title = "Quick quiz", onDismiss = onDismiss) {
        Text(due ?: "…", style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
            QuizSpec.SIZES.forEach { n -> AssistChip(onClick = { onPick(n) }, label = { Text(QuizSpec.sizeLabel(n)) }) }
        }
    }
}

/** The quiz menu: folders, a label filter, how many questions and in what order. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuizMenuScreen(
    app: PlyGroundApp, preselected: List<Long>, onBack: () -> Unit, preFilter: Set<String> = emptySet(),
    /** "From a match": the game quiz's menu. */
    onGameQuiz: () -> Unit = {},
    onStats: () -> Unit = {},
    onStart: (QuizSpec) -> Unit,
) {
    val settings by app.settings.settings.collectAsState(initial = null)
    var categories by remember { mutableStateOf<List<CategoryCount>?>(null) }
    var uncategorized by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var folders by rememberSaveable { mutableStateOf(preselected.toSet()) }
    var filter by rememberSaveable { mutableStateOf(preFilter) }
    var limit by rememberSaveable { mutableIntStateOf(10) }
    var order by rememberSaveable { mutableStateOf(QuizOrder.RANDOM) }
    var friend by rememberSaveable { mutableStateOf(false) }
    var timed by rememberSaveable { mutableStateOf(false) }
    var relearn by rememberSaveable { mutableStateOf(false) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var matching by remember { mutableStateOf<Int?>(null) }
    // The positions of the ticked folders, before the filter.
    var pool by remember { mutableStateOf<List<SavedPosition>>(emptyList()) }
    LaunchedEffect(Unit) {
        categories = app.positions.categories()
        uncategorized = app.positions.uncategorizedCount()
        total = app.positions.positions(null).size
    }
    val s = settings
    LaunchedEffect(folders) { pool = quizPositions(app, folders.toList()) }
    // The Due order: what is due and new for the ticked folders and labels.
    var due by remember { mutableStateOf<Fsrs.Queue?>(null) }
    LaunchedEffect(pool, filter, s, order) {
        due = null
        // A saved quick quiz can carry the Due order after spaced repetition was turned off: it falls back to random.
        if (s != null && !s.srsEnabled && order == QuizOrder.DUE) order = QuizOrder.RANDOM
        if (s != null) matching = QuizSpec(folders.toList(), filter).pick(pool, s).size
        due = if (s != null && s.srsEnabled && order == QuizOrder.DUE) dueQueue(app, QuizSpec(folders.toList(), filter).pick(pool, s), s) else null
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Title("Quiz") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") } },
                actions = {
                    IconButton(onClick = onStats) { Icon(Icons.Default.BarChart, "Quiz statistics") }
                    Button(
                        onClick = {
                            s?.let {
                                onStart(QuizSpec(folders.toList(), filter, limit, order, friend, if (timed) it.quizTimeSeconds else 0, !timed || it.quizTimedRecord, relearn && it.srsEnabled && !friend))
                            }
                        },
                        enabled = s != null && (matching ?: 0) > 0 && (order != QuizOrder.DUE || !s.srsEnabled || (due?.ids?.size ?: 0) > 0), modifier = Modifier.padding(end = 8.dp),
                    ) { Text("Start") }
                },
            )
        },
    ) { padding ->
        val cats = categories
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (cats == null || s == null) {
                CircularProgressIndicator()
                return@Column
            }
            Text("Folders", style = MaterialTheme.typography.titleMedium)
            FolderRow("All positions", total, folders.isEmpty()) { folders = emptySet() }
            cats.filter { it.count > 0 }.forEach { c ->
                FolderRow(c.name, c.count, c.id in folders) { folders = if (c.id in folders) folders - c.id else folders + c.id }
            }
            if (uncategorized > 0) {
                FolderRow("No folder", uncategorized, UNCATEGORIZED in folders) {
                    folders = if (UNCATEGORIZED in folders) folders - UNCATEGORIZED else folders + UNCATEGORIZED
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("Labels", style = MaterialTheme.typography.titleMedium)
            Text(
                "Only the positions with these labels and quiz answers: within a group any of them, across groups all of them.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LabelFilterButton(
                s.labelKeys, filter, { filter = it }, Modifier.padding(top = 4.dp), quiz = true,
                count = { f -> pool.count { passesFilter(it, f, s) } }, total = pool.size, ids = true,
            )
            if (s.visible(filter).isNotEmpty()) Text(Labels.folderName(s.visible(filter)), style = MaterialTheme.typography.bodySmall)
            QuizFilter.text(filter).takeIf { it.isNotEmpty() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(12.dp))
            Text("Questions", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuizSpec.SIZES.forEach { n ->
                    FilterChip(selected = limit == n, onClick = { limit = n }, label = { Text(QuizSpec.sizeLabel(n)) })
                }
            }
            Text("Order", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                QuizOrder.entries.filter { it != QuizOrder.DUE || s.srsEnabled }.forEach { o ->
                    FilterChip(selected = order == o, onClick = { order = o }, label = { Text(o.label) })
                }
            }
            if (order == QuizOrder.DUE && s.srsEnabled) {
                Text(
                    due?.let { q -> if (q.ids.isEmpty()) "Nothing is due" + (if (q.newAvailable > 0) " and today's new positions are done" else "") + "." else dueText(q) } ?: "…",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(Modifier.fillMaxWidth().clickable { friend = !friend }.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Quiz a friend", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Nothing is saved: no right or missed counts, last answers, trends or moves to Learned.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = friend, onCheckedChange = { friend = it })
            }
            if (s.srsEnabled && !friend) Row(Modifier.fillMaxWidth().clickable { relearn = !relearn }.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Bring missed positions back", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "A missed position (or one you grade \"I guessed\") returns after 3 cards, up to 3 times, so the round asks more cards than the number above.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = relearn, onCheckedChange = { relearn = it })
            }
            Row(Modifier.fillMaxWidth().clickable { timed = !timed }.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Timed quiz", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "A countdown on every position. Out of time, it counts as missed.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = timed, onCheckedChange = { timed = it })
            }
            if (timed) {
                fun time(seconds: Int) = scope.launch { app.settings.update { it.copy(quizTimeSeconds = seconds.coerceIn(TIME_MIN, TIME_MAX)) } }
                Text("Time per position", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    TIMES.forEach { n -> FilterChip(selected = s.quizTimeSeconds == n, onClick = { time(n) }, label = { Text("$n s") }) }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { time(s.quizTimeSeconds - TIME_STEP) }, enabled = s.quizTimeSeconds > TIME_MIN) { Icon(Icons.Default.Remove, "Less time") }
                        Text("${s.quizTimeSeconds} s", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { time(s.quizTimeSeconds + TIME_STEP) }, enabled = s.quizTimeSeconds < TIME_MAX) { Icon(Icons.Default.Add, "More time") }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !friend) { scope.launch { app.settings.update { it.copy(quizTimedRecord = !it.quizTimedRecord) } } },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = s.quizTimedRecord && !friend, onCheckedChange = null, enabled = !friend, modifier = Modifier.padding(8.dp))
                    Column {
                        Text("Include the results")
                        Text(
                            if (friend) "Quiz a friend saves nothing." else "Right and missed counts, last answers, Learned and the quiz statistics.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Text("Game quiz", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            Text(
                "The decisions of a saved match instead of My positions: its errors, its close decisions, either player's.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AssistChip(onClick = onGameQuiz, label = { Text("From a match…") })
            Text("Quick quiz", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            Text(
                "The Quick quiz button on the main screen starts the quiz saved here (until you save one: all positions, 10, random).",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = {
                    val spec = QuizSpec(folders.toList(), filter, limit, order, seconds = if (timed) s.quizTimeSeconds else 0, record = !timed || s.quizTimedRecord, relearn = relearn && s.srsEnabled)
                    // A quick quiz that differs from the aligned one replaces it: Align Quick Quiz goes off.
                    val leavesAligned = QuizSpec.aligned(s) && spec != QuizSpec.alignedSpec(s)
                    scope.launch { app.settings.update { it.copy(quickQuiz = spec.encode(), srsAlignQuick = if (leavesAligned) false else it.srsAlignQuick) } }
                    savedNote = if (leavesAligned) "Saved as the quick quiz. Align Quick Quiz is now off." else "Saved as the quick quiz."
                }, label = { Text("Save as quick quiz") })
                AssistChip(onClick = {
                    val q = QuizSpec.quick(s)
                    // Folders deleted since it was saved are left out.
                    val known = cats.map { it.id }.toSet() + UNCATEGORIZED
                    folders = q.folders.filter { it in known }.toSet(); filter = q.filter; limit = q.limit; order = q.order
                    timed = q.seconds > 0
                    relearn = q.relearn
                    if (q.seconds > 0) scope.launch { app.settings.update { it.copy(quizTimeSeconds = q.seconds, quizTimedRecord = q.record) } }
                    savedNote = when {
                        QuizSpec.aligned(s) -> "Align Quick Quiz is on: the aligned quick quiz is loaded."
                        s.quickQuiz.isBlank() -> "No quick quiz saved yet: the default is loaded."
                        else -> "Quick quiz loaded."
                    }
                }, label = { Text("Load quick quiz") })
            }
            savedNote?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            Spacer(Modifier.height(12.dp))
            val n = matching
            val asked = if (n == null) null else if (limit > 0) minOf(limit, n) else n
            Text(
                when {
                    n == null -> ""
                    n == 0 -> "No positions match."
                    asked != n -> "$n positions match; the quiz asks $asked."
                    else -> if (n == 1) "1 position matches." else "$n positions match."
                },
                style = MaterialTheme.typography.bodyMedium,
            )

        }
    }
}

@Composable
private fun FolderRow(name: String, count: Int, checked: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick), verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
        Text("$name ($count)")
    }
}
