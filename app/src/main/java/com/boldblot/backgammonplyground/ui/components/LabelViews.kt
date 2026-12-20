package com.boldblot.backgammonplyground.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.boldblot.backgammonplyground.core.AutoLabel
import com.boldblot.backgammonplyground.core.Labels
import com.boldblot.backgammonplyground.core.QuizFilter

/**
 * The Filter button of the blunder list, My positions and the quiz: a menu of [keys] (label keys
 * in use) by group, ticked when in [selected]. Within a group the ticks mean "any of them",
 * across groups "all of them".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelFilterButton(
    keys: List<String>, selected: Set<String>, onChange: (Set<String>) -> Unit, modifier: Modifier = Modifier,
    /** An icon (in a top bar) instead of a chip. */
    compact: Boolean = false,
    /** Also the quiz answers ([QuizFilter]), for saved positions. */
    quiz: Boolean = false,
    /**
     * How many of the [total] items in the list pass a filter: each option then shows how many would pass
     * with it ticked (with the ticks already made), and the button how many pass now ("12/40").
     */
    count: ((Set<String>) -> Int)? = null,
    total: Int = 0,
    /** Also ID tags ("ID#"), for saved positions: any of the IDs typed in. */
    ids: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf(false) }
    val quizKeys = if (quiz) QuizFilter.entries.map { it.key } else emptyList()
    val known = (keys + quizKeys).toSet()
    val on = selected.filterTo(HashSet()) { it in known || (ids && Labels.isId(it)) }
    val passing = if (count != null && on.isNotEmpty()) count(on) else null
    /** "Race (12)": the option's title and how many pass with it ticked. */
    fun title(text: String, key: String): String = if (count == null) text else "$text (${count(on + key)})"
    // The button and, while a filter is on, Clear beside it (under it where there is no room: the landscape side column).
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box {
            if (compact && passing != null) {
                TextButton(onClick = { open = true }) {
                    Icon(Icons.Default.FilterList, "Filter")
                    Text(" $passing of $total")
                }
            } else if (compact) {
                IconButton(onClick = { open = true }) {
                    Icon(
                        Icons.Default.FilterList, if (on.isEmpty()) "Filter" else "Filter (${on.size} on)",
                        tint = if (on.isEmpty()) LocalContentColor.current else MaterialTheme.colorScheme.primary,
                    )
                }
            } else FilterChip(
                selected = on.isNotEmpty(), onClick = { open = true },
                label = {
                    Text(
                        when {
                            on.isEmpty() -> "Filter"
                            passing != null -> "$passing/$total"
                            else -> "Filter (${on.size})"
                        },
                    )
                },
                leadingIcon = { Icon(Icons.Default.FilterList, null) },
            )
            val menuScroll = rememberScrollState()
            DropdownMenu(open, onDismissRequest = { open = false }, modifier = Modifier.scrollbar(menuScroll), scrollState = menuScroll) {
                if (on.isNotEmpty()) {
                    DropdownMenuItem(text = { Text("Clear filter") }, onClick = { onChange(emptySet()); open = false })
                    HorizontalDivider()
                }
                if (ids) {
                    Text(
                        "ID#", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                    on.filter { Labels.isId(it) }.sorted().forEach { k ->
                        DropdownMenuItem(
                            text = { Text(Labels.title(k)) },
                            leadingIcon = { Checkbox(checked = true, onCheckedChange = null) },
                            onClick = { onChange(on - k) },
                        )
                    }
                    DropdownMenuItem(text = { Text("Add an ID…") }, onClick = { open = false; typing = true })
                }
                keys.groupBy { Labels.group(it) }.forEach { (group, inGroup) ->
                    Text(
                        group.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                    inGroup.forEach { k ->
                        DropdownMenuItem(
                            text = { Text(title(Labels.title(k), k)) },
                            leadingIcon = { Checkbox(checked = k in on, onCheckedChange = null) },
                            onClick = { onChange(if (k in on) on - k else on + k) },
                        )
                    }
                }
                if (quiz) QuizFilter.entries.groupBy { it.group }.forEach { (group, inGroup) ->
                    Text(
                        group.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp),
                    )
                    inGroup.forEach { f ->
                        DropdownMenuItem(
                            text = { Text(title(f.title, f.key)) },
                            leadingIcon = { Checkbox(checked = f.key in on, onCheckedChange = null) },
                            onClick = { onChange(if (f.key in on) on - f.key else on + f.key) },
                        )
                    }
                }
            }
            if (typing) IdDialog(onDismiss = { typing = false }) { id -> typing = false; onChange(on + Labels.idKey(id)) }
        }
        // Filled like the action buttons (white in the dark theme), so it stands out from the other chips.
        if (!compact && on.isNotEmpty()) androidx.compose.material3.AssistChip(
            colors = negativeChipColors(), border = null,
            onClick = { com.boldblot.backgammonplyground.AppLog.i("Filter cleared (${on.size} on)"); onChange(emptySet()) },
            label = { Text("Clear") }, leadingIcon = { Icon(Icons.Default.FilterList, null) },
        )
    }
}

/** Asks for an ID tag ("AB012", with or without the #) to show only that position. */
@Composable
private fun IdDialog(onDismiss: () -> Unit, onDone: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val id = text.trim().removePrefix("#").uppercase()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Show a position by its ID") },
        text = {
            androidx.compose.material3.OutlinedTextField(
                value = text, onValueChange = { text = it.take(12) }, singleLine = true, label = { Text("ID, e.g. #AB012") },
            )
        },
        confirmButton = { TextButton(onClick = { onDone(id) }, enabled = id.isNotEmpty()) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** A position's labels as small tags. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LabelTags(labels: Collection<String>, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    if (labels.isEmpty()) return
    FlowRow(
        modifier.let { if (onClick != null) it.clickable(onClick = onClick) else it },
        horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Labels.sorted(labels).forEach { k ->
            val trend = trendStyle(k)
            Surface(shape = RoundedCornerShape(6.dp), color = trend?.second ?: MaterialTheme.colorScheme.secondaryContainer) {
                Text(
                    // Line height as the text's own size: the tags' lines no wider apart than the text around them.
                    (trend?.first ?: "") + Labels.title(k),
                    style = MaterialTheme.typography.labelSmall.let { it.copy(lineHeight = it.fontSize * 1.15f) },
                    color = if (trend != null) Color.Black else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
    }
}

/** The quiz trend labels have an arrow and a colour of their own: green up (and a tick for "Well done"), grey level, red down. */
internal fun trendStyle(key: String): Pair<String, Color>? = when (Labels.auto(key)) {
    AutoLabel.IMPROVED -> "↑ " to Color(0xFF2ECC71)
    AutoLabel.SAME -> "→ " to Color(0xFFB8BCC2)
    AutoLabel.WORSE -> "↓ " to Color(0xFFFF6B6B)
    AutoLabel.WELL_DONE -> "✓ " to Color(0xFF2ECC71)
    else -> null
}

/** Ticks a position's labels: [keys] are the labels in use, [initial] the position's. */
@Composable
fun LabelsDialog(keys: List<String>, initial: Set<String>, onDismiss: () -> Unit, onDone: (Set<String>) -> Unit) {
    var chosen by remember { mutableStateOf(initial) }
    // The quiz sets the trend, grade and FSRS state labels: they are not ticked by hand.
    val groups = remember(keys) {
        keys.filterNot { Labels.isQuizDerived(it) }.groupBy { Labels.group(it) }.entries.toList()
    }
    @Composable
    fun GroupBlock(group: com.boldblot.backgammonplyground.core.LabelGroup, inGroup: List<String>) {
        Text(
            group.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = 8.dp),
        )
        inGroup.forEach { k ->
            Row(
                Modifier.fillMaxWidth().clickable { chosen = if (k in chosen) chosen - k else chosen + k },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = k in chosen, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                Text(Labels.title(k))
            }
        }
    }
    AdaptiveOptionDialog(
        title = "Labels",
        onDismiss = onDismiss,
        secondary = DialogAction("Cancel", onClick = onDismiss),
        primary = DialogAction("OK", onClick = { onDone(chosen) }),
    ) { isLandscape ->
        if (isLandscape && groups.size > 1) {
            val colCount = if (groups.size >= 3) 3 else 2
            val columns = remember(groups, colCount) {
                val buckets = List(colCount) { mutableListOf<Map.Entry<com.boldblot.backgammonplyground.core.LabelGroup, List<String>>>() }
                val heights = IntArray(colCount)
                groups.forEach { entry ->
                    val idx = heights.indices.minByOrNull { heights[it] } ?: 0
                    buckets[idx].add(entry)
                    heights[idx] += entry.value.size + 1
                }
                buckets
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                columns.forEach { bucket ->
                    Column(Modifier.weight(1f)) {
                        bucket.forEach { (group, inGroup) -> GroupBlock(group, inGroup) }
                    }
                }
            }
        } else {
            groups.forEach { (group, inGroup) -> GroupBlock(group, inGroup) }
        }
    }
}
