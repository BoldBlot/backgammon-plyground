package com.boldblot.backgammonplyground.ui.positions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.boldblot.backgammonplyground.PlyGroundApp

/**
 * The folders of a row ([folders]: id and name) on one line: the first by its name, cut where there is no room, the others as "+2", which lists
 * them. A tap opens the folder.
 */
@Composable
internal fun FolderLine(folders: List<Pair<Long, String>>, onOpen: (Long) -> Unit, modifier: Modifier = Modifier, end: Boolean = false) {
    if (folders.isEmpty()) return
    var more by remember { mutableStateOf(false) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp, if (end) Alignment.End else Alignment.Start), verticalAlignment = Alignment.CenterVertically) {
        val (id, name) = folders.first()
        FolderTag(name, Modifier.weight(1f, fill = false), icon = true) { onOpen(id) }
        if (folders.size > 1) Box {
            FolderTag("+${folders.size - 1}", icon = false) { more = true }
            DropdownMenu(more, onDismissRequest = { more = false }) { FolderItems(folders.drop(1)) { more = false; onOpen(it) } }
        }
    }
}

/** The folder button beside an open position's view buttons: lists the folders position [id] is in, and opens one. Read again when [refresh] changes. */
@Composable
internal fun FoldersButton(app: PlyGroundApp, id: Long, refresh: Any?, onOpen: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val folders by produceState<List<Pair<Long, String>>>(emptyList(), id, refresh, open) {
        val ids = app.positions.categoriesOf(id).toSet()
        value = app.positions.categories().filter { it.id in ids }.map { it.id to it.name }
    }
    Box {
        AssistChip(onClick = { open = true }, label = { Icon(Icons.Default.Folder, "Its folders", Modifier.size(AssistChipDefaults.IconSize)) })
        DropdownMenu(open, onDismissRequest = { open = false }) {
            if (folders.isEmpty()) DropdownMenuItem(text = { Text("In no folder") }, enabled = false, onClick = {})
            FolderItems(folders) { open = false; onOpen(it) }
        }
    }
}

/** Folders as the entries of a menu. */
@Composable
internal fun FolderItems(folders: List<Pair<Long, String>>, onOpen: (Long) -> Unit) = folders.forEach { (id, name) ->
    DropdownMenuItem(text = { Text(name) }, leadingIcon = { Icon(Icons.Default.Folder, null) }, onClick = { onOpen(id) })
}

@Composable
private fun FolderTag(text: String, modifier: Modifier = Modifier, icon: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(5.dp)
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    // Drawn small; a tap up to 24 dp from its middle still counts, as for every small button.
    Surface(modifier.clip(shape).clickable(onClickLabel = if (icon) "Open the folder $text" else "More folders", onClick = onClick), shape = shape, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)) {
        Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (icon) Icon(Icons.Default.Folder, null, Modifier.size(13.dp), tint = quiet)
            Text(text, style = MaterialTheme.typography.bodySmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A row's first line: the [title], its error [pill], and at the end [folders], which only get the room these two leave (none under 56 dp). */
@Composable
internal fun TitleLine(title: @Composable () -> Unit, pill: @Composable () -> Unit, folders: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Layout(listOf(title, pill, folders), modifier.fillMaxWidth()) { (titles, pills, lines), c ->
        val gap = 6.dp.roundToPx()
        val loose = Constraints(maxWidth = c.maxWidth, maxHeight = c.maxHeight)
        val p = pills.map { it.measure(loose) }
        val pillW = p.sumOf { it.width }
        val t = titles.map { it.measure(loose.copy(maxWidth = (c.maxWidth - pillW - gap).coerceAtLeast(0))) }
        val used = t.sumOf { it.width } + pillW + gap * 2
        val room = c.maxWidth - used
        val f = if (room >= 56.dp.roundToPx()) lines.map { it.measure(loose.copy(maxWidth = room)) } else emptyList()
        val all = t + p + f
        val h = all.maxOfOrNull { it.height } ?: 0
        layout(c.maxWidth, h) {
            var x = 0
            t.forEach { it.placeRelative(x, (h - it.height) / 2); x += it.width + gap }
            p.forEach { it.placeRelative(x, (h - it.height) / 2); x += it.width }
            f.forEach { it.placeRelative(c.maxWidth - it.width, (h - it.height) / 2) }
        }
    }
}

/** The filter by the opponent's name: part of it is enough. */
@Composable
internal fun OpponentField(text: String, onText: (String) -> Unit) {
    val focus = LocalFocusManager.current
    val shape = RoundedCornerShape(8.dp)
    val on = text.isNotEmpty()
    Surface(
        Modifier.padding(vertical = 4.dp).width(142.dp).height(40.dp), shape = shape, color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(if (on) 2.dp else 1.dp, if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
    ) {
        Row(Modifier.padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!on) Icon(Icons.Default.Search, null, Modifier.padding(end = 6.dp).size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Box(Modifier.weight(1f)) {
                if (!on) Text("Opponent", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                BasicTextField(
                    text, { onText(it.take(40)) }, Modifier.fillMaxWidth(), singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
            }
            if (on) IconButton(onClick = { onText(""); focus.clearFocus() }, Modifier.size(36.dp)) { Icon(Icons.Default.Close, "Clear the opponent's name", Modifier.size(18.dp)) }
        }
    }
}
