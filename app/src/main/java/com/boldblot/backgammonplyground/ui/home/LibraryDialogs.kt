package com.boldblot.backgammonplyground.ui.home

import kotlinx.coroutines.flow.first
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.boldblot.backgammonplyground.ui.components.AdaptiveOptionDialog
import com.boldblot.backgammonplyground.ui.components.DialogAction
import com.boldblot.backgammonplyground.ui.components.DialogTwoColumn
import com.boldblot.backgammonplyground.ui.components.LabeledChipGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp
import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.MatImport
import com.boldblot.backgammonplyground.data.SavedBlunder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** True if [text] looks like a .mat match file (rather than a positions file). */
fun looksLikeMatch(text: String): Boolean =
    Regex("""^\s*\d+\s+point\s+match""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).containsMatchIn(text) &&
        Regex("""^\s*Game\s+\d+""", setOf(RegexOption.IGNORE_CASE, RegexOption.MULTILINE)).containsMatchIn(text)

private const val NEITHER = "Neither (I'm watching)"

/** Whose mistakes an import puts in New errors; with [watched] there are no "my" mistakes. */
@Composable
private fun ErrorChoice(watched: Boolean, both: Boolean, onChange: (Boolean) -> Unit) {
    Text("Add to New errors", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = !both, onClick = { onChange(false) }, label = { Text(if (watched) "None" else "My mistakes") })
        FilterChip(selected = both, onClick = { onChange(true) }, label = { Text("Both players' mistakes") })
    }
}

/**
 * Importing a .mat file into the Match Library: which of the two players is "you", and whose
 * mistakes go to New errors. [onImport] gets the column chosen (0 = the first player) and
 * whether the opponent's mistakes go on the list too.
 */
@Composable
fun MatchImportDialog(
    match: MatImport.ParsedMatch, defaultYou: Int = 1,
    /** From an .xg file: the match comes with eXtreme Gammon's analysis. */
    analyzed: Boolean = false,
    /** Of several files picked whose players differ: the file's name, shown in the dialog (one dialog per file). */
    fileName: String? = null,
    onDismiss: () -> Unit, onImport: (you: Int, both: Boolean) -> Unit,
) {
    var you by remember(match) { mutableIntStateOf(defaultYou) }
    var both by remember(match) { mutableStateOf(false) }
    val r = match.rules
    AdaptiveOptionDialog(
        title = "Import match",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("Import", onClick = { onImport(you, both) }),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            left = {
                fileName?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                Text(
                    (if (r.isMoney) "Unlimited session" else "${r.length}-point match") +
                        " · ${match.games.size} game${if (match.games.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text("Which player are you?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
                (match.names.mapIndexed { i, name -> i to name } + (-1 to NEITHER)).forEach { (i, name) ->
                    // Switching to or from Neither changes what "not both" means, so the choice starts over.
                    fun pick() { if ((i < 0) != (you < 0)) both = false; you = i }
                    Row(Modifier.fillMaxWidth().clickable { pick() }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = you == i, onClick = { pick() })
                        Text(name)
                    }
                }
            },
            right = {
                ErrorChoice(watched = you < 0, both = both) { both = it }
                Text(
                    (if (analyzed) "The match comes with the analysis in the .xg file (eXtreme Gammon); decisions the file has none for " +
                        "are analyzed in the background. Analyze again replaces it, and the file's analysis can be restored. "
                    else "The match is analyzed in the background, at the depths in Settings → Analysis; its PR and mistakes fill in as it goes. ") +
                        if (you < 0) "It is kept out of your statistics and rating, and nothing in it counts as yours."
                        else "It is left out of your statistics and rating (its menu can count it). " +
                            "The opponent's mistakes are shown from their side and labelled Opponent's.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
            },
        )
    }
}

/**
 * Importing several match files at once whose players have [names] in common: which of them is "you" (in
 * every file), and whose mistakes go to New errors. [onImport] gets the name chosen.
 */
@Composable
fun MatchesImportDialog(
    files: List<com.boldblot.backgammonplyground.core.MatchFileRead>, names: List<String>, defaultYou: String,
    onDismiss: () -> Unit, onImport: (you: String, both: Boolean) -> Unit,
) {
    var you by remember { mutableStateOf(defaultYou) }
    var both by remember { mutableStateOf(false) }
    val games = files.sumOf { it.match.games.size }
    val xg = files.count { it.xg != null }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import ${files.size} matches") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("${files.size} matches · $games games", style = MaterialTheme.typography.bodyMedium)
                Text("Which player are you?", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
                (names + "").forEach { name ->
                    fun pick() { if (name.isEmpty() != you.isEmpty()) both = false; you = name }
                    Row(Modifier.fillMaxWidth().clickable { pick() }, verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = you == name, onClick = { pick() })
                        Text(name.ifEmpty { NEITHER })
                    }
                }
                ErrorChoice(watched = you.isEmpty(), both = both) { both = it }
                Text(
                    (if (xg > 0) "Matches from .xg files come with the analysis in the file (eXtreme Gammon); " +
                        "the rest, and decisions without one, are analyzed in the background. "
                    else "The matches are analyzed in the background, at the depths in Settings → Analysis. ") +
                        if (you.isEmpty()) "They are kept out of your statistics and rating, and nothing in them counts as yours."
                        else "They are left out of your statistics and rating (each match's menu can count it).",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    files.joinToString("\n") { it.name },
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = { TextButton(onClick = { onImport(you, both) }) { Text("Import") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/**
 * New errors' library button: [errors] (those the filter shows) are copied to My positions with
 * their labels, sorted into the Checker and Cube folders or into no folder, and leave
 * New errors. [onAdded] runs once they are gone from the list.
 */
@Composable
fun AddErrorsDialog(app: PlyGroundApp, errors: List<SavedBlunder>, onDismiss: () -> Unit, onAdded: () -> Unit) {
    val context = LocalContext.current
    val cube = errors.count { AutoLabel.CUBE.name in it.labels }
    val checker = errors.size - cube
    val n = errors.size
    fun add(split: Boolean) {
        onDismiss()
        app.appScope.launch {
            val jacoby: suspend (Long) -> Boolean = { m -> app.repository.match(m)?.jacoby ?: true }
            val filed = app.positions.fileErrors(errors, split, jacoby)
            val added = filed.added
            val max = app.settings.settings.first().positionsMax
            val text = when {
                filed.refused.isNotEmpty() ->
                    "Added $added. ${com.boldblot.backgammonplyground.data.PositionsRepository.fullText(max)} The other ${filed.refused.size} stay in New errors."

                added == 0 -> "All of them were already there."
                split -> "Added $added to Checker and Cube."
                else -> "Added $added to My positions."
            }
            app.repository.removeBlunders(errors.map { it.entity.id }.filterNot { it in filed.refused })
            withContext(Dispatchers.Main) {
                Toast.makeText(context, text, if (filed.refused.isEmpty()) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
                onAdded()
            }
        }
    }
    AdaptiveOptionDialog(
        title = "Add $n error${if (n == 1) "" else "s"} to My positions",
        onDismiss = onDismiss,
        tertiary = DialogAction("Cancel", onClick = onDismiss),
        secondary = DialogAction("No folder", onClick = { add(split = false) }),
        primary = DialogAction("Checker and Cube", onClick = { add(split = true) }),
    ) { _ ->
        Text(
            "Sort them into the Checker ($checker) and Cube ($cube) folders, or add them to no folder? " +
                "Missing folders are made. Positions already there are skipped; each one keeps its labels. " +
                "Added errors leave New errors.",
        )
    }
}

/**
 * The Match Library's filter: within a group any of the ticked values, across groups all of them. [all]: the
 * library's matches (their lengths and opponents are the ones offered). Changes apply at once.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LibraryFilterDialog(
    all: List<com.boldblot.backgammonplyground.data.MatchEntity>, filter: com.boldblot.backgammonplyground.data.LibraryFilter,
    onChange: (com.boldblot.backgammonplyground.data.LibraryFilter) -> Unit, onDismiss: () -> Unit,
) {
    // The dialog's own copy: Settings answers a moment later.
    var f by remember { mutableStateOf(filter) }
    fun set(n: com.boldblot.backgammonplyground.data.LibraryFilter) { f = n; onChange(n) }
    val lengths = remember(all) { all.map { it.length }.filter { it > 0 }.distinct().sorted() }
    val opponents = remember(all) { all.map { com.boldblot.backgammonplyground.core.Opponent.name(it.cpuLevel) }.distinct().sorted() }
    val matched = remember(all, f) {
        com.boldblot.backgammonplyground.data.LibraryView.list(all, f, com.boldblot.backgammonplyground.data.LibrarySort.NEWEST).size
    }
    fun <T> Set<T>.toggled(o: T): Set<T> = if (o in this) this - o else this + o
    @Composable
    fun <T> Group(isLandscape: Boolean, title: String, options: List<T>, ticked: Set<T>, name: (T) -> String, onToggle: (T) -> Unit) {
        if (options.isEmpty()) return
        LabeledChipGroup(isLandscape, title) {
            options.forEach { o -> FilterChip(selected = o in ticked, onClick = { onToggle(o) }, label = { Text(name(o)) }) }
        }
    }
    AdaptiveOptionDialog(
        title = "Filter",
        onDismiss = onDismiss,
        headerExtra = {
            Text(
                "$matched of ${all.size} matches",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 4.dp),
            )
        },
        secondary = DialogAction("Clear all", enabled = f.active) { set(com.boldblot.backgammonplyground.data.LibraryFilter.NONE) },
        primary = DialogAction("Done", onClick = onDismiss),
    ) { isLandscape ->
        DialogTwoColumn(
            isLandscape = isLandscape,
            left = {
                Group(isLandscape, "Result", com.boldblot.backgammonplyground.data.LibraryOutcome.entries, f.outcomes, { it.label }) { set(f.copy(outcomes = f.outcomes.toggled(it))) }
                Group(isLandscape, "Kind", com.boldblot.backgammonplyground.data.LibraryKind.entries, f.kinds, { it.label }) { set(f.copy(kinds = f.kinds.toggled(it))) }
                Group(isLandscape, "Match length", lengths, f.lengths, { "$it-pt" }) { set(f.copy(lengths = f.lengths.toggled(it))) }
                Group(isLandscape, "My PR grade", com.boldblot.backgammonplyground.data.LibraryView.GRADES, f.grades, { it }) { set(f.copy(grades = f.grades.toggled(it))) }
            },
            right = {
                Group(isLandscape, "Opponent", opponents, f.opponents, com.boldblot.backgammonplyground.core.Opponent::shown) { set(f.copy(opponents = f.opponents.toggled(it))) }
                Group(isLandscape, "Favourites", listOf(true), if (f.favourites) setOf(true) else emptySet(), { "★ Favourites only" }) { set(f.copy(favourites = !f.favourites)) }
                Group(isLandscape, "Analysis", listOf(true, false), setOfNotNull(f.analyzed), { if (it) "Analyzed" else "Not analyzed" }) { set(f.copy(analyzed = if (f.analyzed == it) null else it)) }
                Group(isLandscape, "Played", com.boldblot.backgammonplyground.data.LibraryPeriod.entries.toList(), setOf(f.period), { it.label }) { set(f.copy(period = it)) }
            },
        )
        Text(
            "Within a group any of the ticked, across groups all of them.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
